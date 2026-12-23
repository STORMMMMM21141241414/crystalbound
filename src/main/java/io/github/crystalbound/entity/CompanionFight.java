package io.github.crystalbound.entity;

import io.github.crystalbound.Network;
import io.github.crystalbound.combat.Bolt;
import io.github.crystalbound.boss.BossDamage;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.Role;
import io.github.crystalbound.entity.PalAbility.Shape;
import io.github.crystalbound.gear.RealmEffectsH;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * How companions fight. Each attack is announced first: the ground is marked, then it hits whoever is still there.
 * The role decides how they move and which attack of their own they have besides the abilities of the species.
 */
final class CompanionFight extends Goal {
	private enum Phase { MOVE, WINDUP, ACT, REST }

	/** Attacks of the roles. {@code ABILITY} is one of the species. */
	private enum Move { BITE, SHOT, CHARGE, AMBUSH, SLAM, DIVE, CURSE, ABILITY }

	private static final double MARK_RANGE = 40;
	private static final double CHARGE_LENGTH = 9;
	private static final double CHARGE_WIDTH = 2;
	private static final int CHARGE_TICKS = 14;
	private static final double HOVER = 5;

	private final PalEntity pal;
	private Phase phase = Phase.MOVE;
	private Move move;
	private PalAbility ability;
	/** Ticks left in the phase. */
	private int left;
	private Vec3 at = Vec3.ZERO;
	private Vec3 way = Vec3.ZERO;
	private int bite;
	private int special;
	private int heal;
	private final int[] cooldowns = new int[3];
	private int sinceHit = 1000;
	private boolean hidden;
	private double orbit;
	private final Set<LivingEntity> struck = new HashSet<>();

	CompanionFight(PalEntity pal) {
		this.pal = pal;
		setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
	}

	private Role role() {
		return pal.species().role();
	}

	boolean diving() {
		return phase == Phase.ACT && move == Move.DIVE;
	}

	boolean guarding() {
		return phase == Phase.MOVE && !Combat.staggered(pal);
	}

	void noticeHit() {
		sinceHit = 0;
		show();
	}

	void interrupt() {
		show();
		pal.setNoGravity(false);
		if (phase != Phase.MOVE) {
			phase = Phase.REST;
			left = 10;
		}
	}

	private void show() {
		if (hidden) {
			hidden = false;
			pal.setInvisible(false);
		}
	}

	@Override
	public boolean canUse() {
		LivingEntity target = pal.getTarget();
		return target != null && target.isAlive() && pal.canAttack(target);
	}

	@Override
	public boolean canContinueToUse() {
		return canUse() && pal.isWithinHome();
	}

	@Override
	public boolean requiresUpdateEveryTick() {
		return true;
	}

	@Override
	public void start() {
		phase = Phase.MOVE;
		pal.setAggressive(true);
		special = 20;
		orbit = pal.getRandom().nextDouble() * Math.PI * 2;
	}

	@Override
	public void stop() {
		show();
		phase = Phase.MOVE;
		pal.setNoGravity(false);
		pal.setAggressive(false);
		pal.getNavigation().stop();
	}

	@Override
	public void tick() {
		LivingEntity target = pal.getTarget();
		if (target == null || !(pal.level() instanceof ServerLevel level)) {
			return;
		}
		bite--;
		special--;
		heal--;
		sinceHit++;
		for (int i = 0; i < cooldowns.length; i++) {
			cooldowns[i]--;
		}
		switch (phase) {
			case MOVE -> {
				pal.getLookControl().setLookAt(target, 30, 30);
				if (!choose(level, target)) {
					walk(level, target);
				}
			}
			case WINDUP -> {
				hold();
				pal.getLookControl().setLookAt(at.x, at.y + 0.5, at.z, 60, 30);
				if (left == 5) {
					pal.showAttack(level);
				}
				if (--left <= 0) {
					land(level, target);
				}
			}
			case ACT -> act(level);
			case REST -> {
				hold();
				if (--left <= 0) {
					phase = Phase.MOVE;
				}
			}
		}
	}

	private void hold() {
		pal.getNavigation().stop();
		if (pal.isNoGravity()) {
			pal.setDeltaMovement(pal.getDeltaMovement().scale(0.7));
		}
	}

	private void rest(int ticks) {
		phase = Phase.REST;
		left = ticks;
	}

	// ---- moving ----

	private void walk(ServerLevel level, LivingEntity target) {
		double distance = pal.distanceTo(target);
		boolean sees = pal.hasLineOfSight(target);
		switch (role()) {
			case SHOOTER, DISRUPTOR -> {
				if (role() == Role.DISRUPTOR && heal <= 0) {
					mend(level);
				}
				if (distance < 6) {
					if (pal.getNavigation().isDone()) {
						Vec3 away = DefaultRandomPos.getPosAway(pal, 10, 5, target.position());
						if (away != null) {
							pal.getNavigation().moveTo(away.x, away.y, away.z, 1.15);
						}
					}
				} else if (distance > 11 || !sees) {
					pal.getNavigation().moveTo(target, 1.1);
				} else if (pal.getNavigation().isDone()) {
					pal.getMoveControl().strafe(0, (pal.tickCount / 40 & 1) == 0 ? 0.4F : -0.4F);
				}
			}
			case STALKER -> {
				if (hidden) {
					trail(level);
				}
				pal.getNavigation().moveTo(target, hidden ? 1 : 1.25);
			}
			case FLYER -> hover(target, sees);
			case BREAKER -> pal.getNavigation().moveTo(target, 1);
			default -> pal.getNavigation().moveTo(target, 1.2);
		}
	}

	/** Dust and rustling give a hidden one away. */
	private void trail(ServerLevel level) {
		if (pal.tickCount % 3 == 0) {
			BlockState ground = level.getBlockState(pal.getOnPos());
			if (!ground.isAir()) {
				level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), pal.getX(), pal.getY() + 0.1, pal.getZ(), 5, 0.25, 0.05, 0.25, 0.05);
			}
		}
		if (pal.tickCount % 14 == 0) {
			level.playSound(null, pal, SoundEvents.SWEET_BERRY_BUSH_BREAK, SoundSource.HOSTILE, 0.7F, 0.7F);
		}
	}

	/** Circles above the target. */
	private void hover(LivingEntity target, boolean sees) {
		if (!sees && !pal.isNoGravity()) {
			pal.getNavigation().moveTo(target, 1.1);
			return;
		}
		pal.getNavigation().stop();
		pal.setNoGravity(true);
		orbit += 0.05;
		Vec3 goal = target.position().add(Math.cos(orbit) * 5, HOVER, Math.sin(orbit) * 5);
		Vec3 to = goal.subtract(pal.position());
		double speed = Math.min(0.42, to.length() * 0.15);
		pal.setDeltaMovement(pal.getDeltaMovement().scale(0.8).add(to.normalize().scale(speed * 0.2)));
		pal.fallDistance = 0;
	}

	private void mend(ServerLevel level) {
		for (PalEntity other : level.getEntitiesOfClass(PalEntity.class, pal.getBoundingBox().inflate(9), e -> e != pal && e.isAlive() && e.getHealth() < e.getMaxHealth() * 0.7)) {
			other.heal(other.getMaxHealth() * 0.15F);
			level.sendParticles(ParticleTypes.HEART, other.getX(), other.getY(1), other.getZ(), 5, 0.3, 0.2, 0.3, 0);
			heal = 140;
		}
		if (heal > 0) {
			pal.showAttack(level);
			level.playSound(null, pal, SoundEvents.ILLUSIONER_CAST_SPELL, SoundSource.HOSTILE, 0.7F, 1.4F);
		} else {
			heal = 20;
		}
	}

	// ---- attacks ----

	private boolean choose(ServerLevel level, LivingEntity target) {
		if (!pal.hasLineOfSight(target)) {
			return false;
		}
		// The nearest point counts, otherwise nobody would reach somebody large.
		double reach = Math.sqrt(target.getBoundingBox().distanceToSqr(pal.position()));
		Role role = role();
		// Before anything else, or its other attacks would always come first.
		if (role == Role.STALKER && !hidden && pal.distanceTo(target) > 6.5 && sinceHit > 60 && !pal.isInWater()) {
			hidden = true;
			pal.setInvisible(true);
			level.playSound(null, pal, SoundEvents.SAND_BREAK, SoundSource.HOSTILE, 0.8F, 0.6F);
		}
		if (hidden) {
			// Nothing gives it away before it jumps.
			return reach < 6 && begin(level, target, Move.AMBUSH, null, 14);
		}
		if (special <= 0) {
			boolean begun = switch (role) {
				case CHARGER -> reach > 3.5 && reach < CHARGE_LENGTH && pal.onGround() && begin(level, target, Move.CHARGE, null, 20);
				case BREAKER, ALPHA -> reach < 3 && begin(level, target, Move.SLAM, null, 26);
				case FLYER -> pal.isNoGravity() && pal.getY() - target.getY() > 2.5 && begin(level, target, Move.DIVE, null, 18);
				case DISRUPTOR -> reach < 12 && begin(level, target, Move.CURSE, null, 22);
				default -> false;
			};
			if (begun) {
				special = switch (role) {
					case CHARGER -> 110;
					case FLYER -> 75;
					case DISRUPTOR -> 130;
					default -> 120;
				};
				return true;
			}
		}
		List<String> abilities = pal.species().abilities();
		for (int i = 0; i < Math.min(cooldowns.length, abilities.size()); i++) {
			PalAbility next = PalAbility.parse(abilities.get(i));
			// From the air everything would come from an unexpected side.
			if (cooldowns[i] <= 0 && !RealmEffectsH.muted(pal) && !pal.isNoGravity() && reach >= next.minRange && reach <= (next.shape == Shape.AROUND ? next.size - 0.5 : next.maxRange)) {
				cooldowns[i] = next.cooldown;
				return begin(level, target, Move.ABILITY, next, next.windup);
			}
		}
		if (bite <= 0) {
			if (role == Role.SHOOTER && reach > 2 && reach < 14) {
				bite = 50;
				return begin(level, target, Move.SHOT, null, 14);
			}
			if (reach < biteReach() && !pal.isNoGravity()) {
				bite = 24;
				return begin(level, target, Move.BITE, null, 9);
			}
		}
		return false;
	}

	private double biteReach() {
		return pal.getBbWidth() / 2 + 1.4;
	}

	private boolean begin(ServerLevel level, LivingEntity target, Move next, PalAbility nextAbility, int windup) {
		show();
		move = next;
		ability = nextAbility;
		phase = Phase.WINDUP;
		left = windup;
		at = floor(level, target.position());
		way = PalAbility.way(pal, target);
		struck.clear();
		switch (next) {
			case CHARGE -> line(level, CHARGE_WIDTH, CHARGE_LENGTH, windup);
			case AMBUSH -> circle(level, at, 1.9, windup);
			case SLAM -> circle(level, floor(level, pal.position()), slam(), windup);
			case DIVE -> circle(level, at, 2.2, windup + 6);
			case CURSE -> circle(level, at, 2.5, windup);
			case ABILITY -> {
				switch (ability.shape) {
					case AROUND -> circle(level, floor(level, pal.position()), ability.size, windup);
					case SPOT -> circle(level, at, ability.size, windup);
					case LINE -> line(level, ability.size, ability.maxRange, windup);
				}
			}
			default -> { }
		}
		if (next != Move.BITE) {
			level.playSound(null, pal, SoundEvents.TRIDENT_RIPTIDE_1.value(), SoundSource.HOSTILE, 0.35F, 1.7F);
		}
		return true;
	}

	private double slam() {
		return 2.8 + pal.getBbWidth() / 2;
	}

	private void land(ServerLevel level, LivingEntity target) {
		switch (move) {
			case BITE -> {
				if (Math.sqrt(target.getBoundingBox().distanceToSqr(pal.position())) < biteReach() + 0.4 && pal.hasLineOfSight(target)) {
					pal.doHurtTarget(level, target);
				}
				rest(4);
			}
			case SHOT -> {
				Bolt.shoot(pal, pal.species().element(), target.getEyePosition().add(0, -0.4, 0), pal.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE));
				rest(6);
			}
			case AMBUSH -> {
				Vec3 leap = at.subtract(pal.position()).scale(0.24);
				pal.setDeltaMovement(leap.x, 0.34, leap.z);
				around(at, 1.9).forEach(e -> pal.strike(level, e, 1.6));
				level.sendParticles(ParticleTypes.CRIT, at.x, at.y + 0.6, at.z, 14, 0.5, 0.4, 0.5, 0.1);
				rest(22);
			}
			case SLAM -> {
				for (LivingEntity e : around(pal.position(), slam())) {
					if (pal.strike(level, e, 1.6, pal.breaksShields() ? new BossDamage(pal, true) : pal.damageSources().mobAttack(pal))) {
						e.knockback(1.1, pal.getX() - e.getX(), pal.getZ() - e.getZ());
					}
				}
				BlockState ground = level.getBlockState(pal.getOnPos());
				for (int i = 0; i < 24 && !ground.isAir(); i++) {
					double angle = Math.PI * 2 * i / 24;
					level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), pal.getX() + Math.cos(angle) * slam() * 0.8, pal.getY() + 0.2,
							pal.getZ() + Math.sin(angle) * slam() * 0.8, 4, 0.2, 0.2, 0.2, 0.1);
				}
				level.playSound(null, pal, SoundEvents.MACE_SMASH_GROUND, SoundSource.HOSTILE, 0.9F, 0.8F);
				rest(26);
			}
			case CURSE -> {
				for (LivingEntity e : around(at, 2.5)) {
					if (pal.strike(level, e, 0.7)) {
						e.addEffect(new MobEffectInstance(MobEffects.POISON, 80), pal);
						e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), pal);
					}
				}
				level.sendParticles(ParticleTypes.WITCH, at.x, at.y + 0.6, at.z, 40, 1.2, 0.4, 1.2, 0);
				rest(10);
			}
			case ABILITY -> {
				ability.land(new Strike(pal, level, target, at, way, ability.victims(pal, target, at, way)));
				rest(12);
			}
			case CHARGE, DIVE -> {
				phase = Phase.ACT;
				left = move == Move.CHARGE ? CHARGE_TICKS : 24;
			}
		}
	}

	/** Attacks that take a while. */
	private void act(ServerLevel level) {
		left--;
		if (move == Move.CHARGE) {
			pal.setDeltaMovement(way.x * 0.72, pal.getDeltaMovement().y, way.z * 0.72);
			pal.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
			hitTouched(level, 0.35, 1.5, 1.3);
			level.sendParticles(ParticleTypes.CLOUD, pal.getX(), pal.getY() + 0.1, pal.getZ(), 2, 0.2, 0.05, 0.2, 0.01);
			// The first ticks may still touch what it stood at. One block high steps do not stop it.
			if (pal.horizontalCollision && left < CHARGE_TICKS - 2) {
				if (level.noCollision(pal, pal.getBoundingBox().move(way.x * 0.6, 1.05, way.z * 0.6))) {
					pal.setDeltaMovement(way.x * 0.5, 0.45, way.z * 0.5);
				} else {
					rest(5);
					Combat.stagger(pal, 40);
				}
			} else if (left <= 0) {
				rest(16);
			}
			return;
		}
		Vec3 to = at.subtract(pal.position());
		if (to.length() > 0.8) {
			pal.setDeltaMovement(to.normalize().scale(Math.min(0.95, to.length())));
		}
		hitTouched(level, 0.6, 1.5, 0.7);
		if (left <= 0 || pal.onGround() || to.length() <= 0.8) {
			pal.setNoGravity(false);
			pal.setDeltaMovement(Vec3.ZERO);
			level.sendParticles(ParticleTypes.POOF, pal.getX(), pal.getY() + 0.1, pal.getZ(), 12, 0.6, 0.1, 0.6, 0.03);
			// On the ground it can be reached for a moment.
			rest(32);
		}
	}

	private void hitTouched(ServerLevel level, double margin, double factor, double push) {
		AABB box = pal.getBoundingBox().inflate(margin);
		for (LivingEntity e : pal.enemiesAround(pal.position(), 4)) {
			if (e.getBoundingBox().intersects(box) && struck.add(e) && pal.strike(level, e, factor)) {
				e.knockback(push, pal.getX() - e.getX(), pal.getZ() - e.getZ());
			}
		}
	}

	private List<LivingEntity> around(Vec3 center, double radius) {
		return pal.enemiesAround(center, radius + 1).stream().filter(e -> Math.abs(e.getY() - center.y) < 3
				&& Math.hypot(e.getX() - center.x, e.getZ() - center.z) < radius + e.getBbWidth() / 2).toList();
	}

	// ---- warnings ----

	/** The floor below, so that jumping does not lift the mark. */
	private static Vec3 floor(ServerLevel level, Vec3 pos) {
		for (int i = 0; i < 5; i++) {
			var below = net.minecraft.core.BlockPos.containing(pos.x, pos.y - i - 0.01, pos.z);
			var shape = level.getBlockState(below).getCollisionShape(level, below);
			if (!shape.isEmpty()) {
				return new Vec3(pos.x, Math.min(pos.y, below.getY() + shape.max(net.minecraft.core.Direction.Axis.Y)), pos.z);
			}
		}
		return pos;
	}

	private void circle(ServerLevel level, Vec3 center, double radius, int ticks) {
		send(level, center, radius, 0, ticks);
	}

	private void line(ServerLevel level, double width, double length, int ticks) {
		send(level, floor(level, pal.position()), width, length, ticks);
	}

	private void send(ServerLevel level, Vec3 center, double size, double length, int ticks) {
		Element element = pal.species().element();
		Network.MarkPayload mark = new Network.MarkPayload(center, (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) size, (float) length, ticks,
				move == Move.SLAM && pal.breaksShields() ? Network.MarkPayload.UNBLOCKABLE : element.ordinal());
		for (ServerPlayer player : level.players()) {
			if (player.distanceToSqr(center) < MARK_RANGE * MARK_RANGE) {
				Network.send(player, mark);
			}
		}
	}
}
