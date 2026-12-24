package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import io.github.crystalbound.nether.Halls;
import io.github.crystalbound.nether.NetherBlocks;
import io.github.crystalbound.nether.NetherCreatures;
import io.github.crystalbound.nether.NetherHelper;
import io.github.crystalbound.nether.NetherPlaces;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;

/**
 * A hunter in the fog. Between his attacks nobody sees him, only the footprints he leaves. Whoever follows them and strikes him from behind
 * brings him down, and so do his own traps.
 */
public final class MorthaneFight extends NetherFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(110),
		/** An arrow from the other end of the forest, after a short glint. */
		SHOT(84),
		/** Steps out of the fog and stabs. */
		STAB(62),
		/** Throws traps onto the paths. */
		TRAPS(66),
		/** Whistles for his hounds. */
		HOUNDS(62),
		/** Arrows rain through the dead trees. */
		RAIN(96),
		/** Four shots from four sides, then he comes himself. */
		HUNT(230),
		DAZED(DAZED_TICKS);

		private final int length;

		Move(int length) {
			this.length = length;
		}

		@Override
		public int length(BossKind kind) {
			return length;
		}

		@Override
		public boolean blow() {
			return this == STAB;
		}
	}

	/** {@link Boss#form()} while nobody sees him. */
	public static final int HIDDEN = 1;

	private static final List<Attack> ATTACKS = List.of(from(Move.SHOT, 6, 7), close(Move.STAB, 7, 9), from(Move.TRAPS, 3, 0), from(Move.RAIN, 3, 0));
	private static final Attack HOUNDS = everywhere(Move.HOUNDS, 7);
	private static final List<String> LIMBS = List.of("leg_r", "leg_r_shin", "leg_l", "leg_l_shin", "waist", "chest", "head", "arm_r", "arm_r_fore", "arm_l", "arm_l_fore");
	/** His ring around the prey, and how many footprints stay. */
	private static final double RING = 13;
	private static final int PRINTS = 16;
	private static final int MOST_TRAPS = 9;

	private final Deque<BlockPos> prints = new ArrayDeque<>();
	private Vec3 lastPrint = Vec3.ZERO;
	private int turning = 1;
	private float shotYaw;

	MorthaneFight(Beast boss) {
		super(boss);
	}

	@Override
	protected List<String> limbs() {
		return LIMBS;
	}

	@Override
	protected List<Attack> attacks() {
		if (helpers(NetherCreatures.ROOT_HOUND).isEmpty()) {
			List<Attack> attacks = new java.util.ArrayList<>(ATTACKS);
			attacks.add(HOUNDS);
			return attacks;
		}
		return ATTACKS;
	}

	@Override
	protected BossMove big() {
		return Move.HUNT;
	}

	@Override
	protected BossMove dazed() {
		return Move.DAZED;
	}

	/** He never walks up to anybody on the straight way, see {@link #prowl}. */
	@Override
	protected double wantedDistance() {
		return 60;
	}

	@Override
	protected double headHeight() {
		return 10;
	}

	@Override
	protected double stride() {
		return 0;
	}

	public boolean hidden() {
		return boss.form() == HIDDEN;
	}

	@Override
	protected double damageFactor(DamageSource source) {
		return source.getEntity() instanceof LivingEntity attacker && behind(attacker) ? 1.6 : 0.8;
	}

	/** Found: whoever strikes the back of somebody who hides brings him down. */
	@Override
	protected void struck(io.github.crystalbound.core.Element element) {
		if (hidden() && !manual && target != null && boss.getLastHurtByMob() instanceof LivingEntity attacker && behind(attacker)) {
			caught((ServerLevel) boss.level());
		}
	}

	private void caught(ServerLevel level) {
		show(level, true);
		boss.sound(ModSounds.MORTHANE_HURT, 0.7F);
		start(Move.DAZED);
	}

	// ---- in the fog ----
	@Override
	protected void always(ServerLevel level) {
		boolean prowls = boss.move() == Move.IDLE && boss.moveTime(0) > 8 || boss.move() == Move.HUNT && boss.moveTime(0) > 20 && boss.moveTime(0) < 150 && !glints((int) boss.moveTime(0));
		show(level, !prowls);
		// To strike he stops and turns to his prey, otherwise he would only ever look along his ring.
		if (boss.move() == Move.IDLE && target != null && (pausing() || !boss.canHit(target))) {
			prowl(0.3);
		}
		if (prowls) {
			footprint(level);
		}
		if (!boss.move().helpless() && !boss.isDeadOrDying()) {
			own(level);
		}
		if (boss.tickCount % 3 == 0) {
			traps(level);
		}
		if (boss.tickCount % 4 == 0) {
			for (LivingEntity victim : victims(level)) {
				level.sendParticles(ParticleTypes.WHITE_ASH, victim.getX(), victim.getY() + 2, victim.getZ(), 30, 9, 3, 9, 0);
			}
		}
	}

	private void show(ServerLevel level, boolean seen) {
		if (seen != hidden()) {
			return;
		}
		boss.setForm(seen ? 0 : HIDDEN);
		level.sendParticles(ParticleTypes.PALE_OAK_LEAVES, boss.getX(), boss.getY() + 5, boss.getZ(), 90, 1, 3, 1, 0.05);
		level.playSound(null, boss.blockPosition(), SoundEvents.AZALEA_LEAVES_BREAK, boss.getSoundSource(), 2, 0.6F);
	}

	/** Goes around his prey in a ring and looks where he goes, so his back can be reached. */
	private void prowl(double speed) {
		Vec3 out = boss.position().subtract(target.position()).multiply(1, 0, 1);
		if (out.lengthSqr() < 0.01) {
			out = new Vec3(1, 0, 0);
		}
		double wanted = out.length() < RING ? 0.7 : out.length() > RING + 3 ? -0.7 : 0;
		Vec3 around = new Vec3(-out.z, 0, out.x).normalize().scale(turning);
		Vec3 way = around.add(out.normalize().scale(wanted)).normalize();
		Vec3 next = boss.position().add(way.scale(speed));
		if (flat(next.subtract(home)) > HALL - 0.5) {
			turning = -turning;
			next = boss.position().add(home.subtract(boss.position()).multiply(1, 0, 1).normalize().scale(speed));
		}
		way = next.subtract(boss.position());
		boss.setPos(next.x, boss.getY(), next.z);
		turn(yaw(way), 14);
	}

	private void footprint(ServerLevel level) {
		if (flat(boss.position().subtract(lastPrint)) < 1.7) {
			return;
		}
		lastPrint = boss.position();
		Vec3 side = forward(boss.getYRot() + 90).scale(prints.size() % 2 == 0 ? 0.6 : -0.6);
		BlockPos at = BlockPos.containing(boss.position().add(side).add(0, 0.2, 0));
		BlockState print = NetherPlaces.FOOTPRINT.defaultBlockState().setValue(NetherBlocks.FACING, Direction.fromYRot(boss.getYRot())).setValue(NetherBlocks.OPEN, true);
		if (level.getBlockState(at).isAir() && solid(level, at.below())) {
			level.setBlockAndUpdate(at, print);
			level.scheduleTick(at, NetherPlaces.FOOTPRINT, 140);
			level.playSound(null, at, SoundEvents.SOUL_SOIL_STEP, boss.getSoundSource(), 1.2F, 0.6F);
			prints.add(at);
		}
		if (prints.size() > PRINTS) {
			BlockPos old = prints.removeFirst();
			if (level.getBlockState(old).is(NetherPlaces.FOOTPRINT)) {
				level.removeBlock(old, false);
			}
		}
	}

	// ---- traps ----
	/** They snap for every player, and for the one who laid them. */
	private void traps(ServerLevel level) {
		for (LivingEntity victim : victims(level)) {
			BlockPos at = victim.blockPosition();
			if (level.getBlockState(at).is(NetherPlaces.TRAP)) {
				snap(level, at);
				boss.strike(level, victim, medium(), 0);
				victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 6));
			}
		}
	}

	private void own(ServerLevel level) {
		if (boss.move() == Move.TRAPS || boss.move().ordinal() <= BossMove.DEATH && boss.move() != Move.IDLE) {
			return;
		}
		for (BlockPos at : BlockPos.betweenClosed(BlockPos.containing(boss.position().add(-1, 0.1, -1)), BlockPos.containing(boss.position().add(1, 0.1, 1)))) {
			if (level.getBlockState(at).is(NetherPlaces.TRAP)) {
				snap(level, at);
				boss.hurtServer(level, level.damageSources().generic(), boss.getMaxHealth() * 0.03F);
				caught(level);
				return;
			}
		}
	}

	private static void snap(ServerLevel level, BlockPos at) {
		level.playSound(null, at, ModSounds.TRAP, net.minecraft.sounds.SoundSource.HOSTILE, 1.5F, 1);
		level.sendParticles(ParticleTypes.CRIT, at.getX() + 0.5, at.getY() + 0.4, at.getZ() + 0.5, 20, 0.4, 0.3, 0.4, 0.3);
		level.removeBlock(at, false);
	}

	private void lay(ServerLevel level, Vec3 spot) {
		BlockPos at = BlockPos.containing(ground(inside(spot, HALL)).add(0, 0.2, 0));
		if (level.getBlockState(at).isAir() && solid(level, at.below())) {
			level.setBlockAndUpdate(at, NetherPlaces.TRAP.defaultBlockState());
			level.playSound(null, at, SoundEvents.CHAIN_PLACE, boss.getSoundSource(), 1.5F, 0.7F);
			level.sendParticles(ParticleTypes.CRIT, at.getX() + 0.5, at.getY() + 0.3, at.getZ() + 0.5, 10, 0.3, 0.2, 0.3, 0.1);
		}
	}

	// ---- attacks ----
	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case SHOT -> {
				if (age < 30) {
					face(9);
				}
				if (age == 30) {
					glint(level, heavy() * 0.8F);
				}
				if (age == 48) {
					loose(level);
				}
			}
			case STAB -> {
				if (age < 14) {
					face(12);
				}
				if (age == 14) {
					BossEffect.line(boss, ground(boss.position()), boss.getYRot(), 10, 3.4F, 14, medium());
				}
				if (age == 36) {
					arc(5, 70, 5, 2.8F, 10, 0, light());
				}
			}
			case TRAPS -> {
				face(6);
				if (age == 26) {
					int there = Halls.blocks(level, middle(), 22, state -> state.is(NetherPlaces.TRAP)).size();
					for (LivingEntity victim : victims(level)) {
						for (int i = 0; i < (boss.enraged() ? 5 : 3) && there < MOST_TRAPS; i++, there++) {
							lay(level, around(victim.position(), 2.5, 8));
						}
					}
				}
			}
			case HOUNDS -> {
				face(6);
				if (age == 24) {
					boss.sound(ModSounds.WHISTLE, 1);
				}
				if (age == 34) {
					// On the far side of the prey, so they drive it towards him.
					Vec3 way = spot().subtract(boss.position()).multiply(1, 0, 1).normalize();
					for (int side = -1; side <= 1; side += 2) {
						Vec3 at = spot().add(way.scale(7)).add(-way.z * side * 3, 0, way.x * side * 3);
						NetherHelper.of(NetherCreatures.ROOT_HOUND, boss, ground(inside(at, HALL)));
					}
				}
			}
			case RAIN -> {
				if (age < 20) {
					face(8);
				}
				if (age >= 24 && age <= 60 && age % 6 == 0) {
					for (LivingEntity victim : victims(level)) {
						BossEffect.circle(boss, ground(age % 12 == 0 ? victim.position() : around(victim.position(), 2, 7)), 2.2F, 24, light());
					}
				}
				if (age == 24) {
					boss.sound(ModSounds.THORN_STRIKE, 1.3F);
				}
			}
			case HUNT -> hunt(level, age);
			default -> { }
		}
	}

	private static boolean glints(int age) {
		return age % 32 > 6;
	}

	/** Shows the way of the arrow. */
	private void glint(ServerLevel level, float damage) {
		Vec3 eye = boss.position().add(0, 8, 0).add(forward(boss.getYRot()).scale(1.5));
		level.sendParticles(ParticleTypes.END_ROD, true, true, eye.x, eye.y, eye.z, 14, 0.1, 0.1, 0.1, 0.08);
		boss.sound(ModSounds.GLINT, 1);
		shotYaw = boss.getYRot();
		BossEffect.line(boss, ground(boss.position()), shotYaw, 40, 1.8F, 18, damage);
	}

	private void loose(ServerLevel level) {
		boss.sound(ModSounds.THORN_STRIKE, 0.8F);
		Vec3 from = boss.position().add(0, 7, 0).add(forward(shotYaw).scale(2));
		Vec3 to = boss.position().add(forward(shotYaw).scale(30)).add(0, 0.6, 0);
		for (int i = 0; i <= 40; i++) {
			Vec3 at = from.lerp(to, i / 40.0);
			level.sendParticles(ParticleTypes.CRIT, true, true, at.x, at.y, at.z, 2, 0.05, 0.05, 0.05, 0);
		}
		wreckage(level).trench(ground(boss.position()), forward(shotYaw), 4, 30, 1);
	}

	/** He shoots from four sides, each time from another place, and at last rushes through. */
	private void hunt(ServerLevel level, int age) {
		if (age > 20 && age < 150) {
			int beat = age % 32;
			if (beat == 0) {
				Vec3 out = around(home, HALL - 2, HALL - 1);
				boss.setPos(out.x, boss.getY(), out.z);
				turn(yawTo(spot()), 360);
			}
			if (beat == 8) {
				turn(yawTo(spot()), 360);
				// Four of them and then himself.
				glint(level, heavy() * 0.55F);
			}
			if (beat == 26) {
				loose(level);
			}
		}
		if (age == 154) {
			turn(yawTo(spot()), 360);
			aim(8, 5, 26);
			to = inside(to, HALL);
			boss.sound(ModSounds.MORTHANE_ROAR, 1.2F);
		}
		if (rushing(age, 180, 198)) {
			rush(level, 1, 3, heavy());
		}
		if (age == 198) {
			BossEffect.circle(boss, ground(boss.position()), 5, 12, medium());
		}
	}

	@Override
	protected void ended(ServerLevel level) {
		super.ended(level);
		show(level, true);
		Halls.blocks(level, middle(), 24, state -> state.is(NetherPlaces.TRAP)).forEach(at -> level.removeBlock(at, false));
	}

	@Override
	protected float weight(BossMove move, int age) {
		return move == Move.STAB && age == 28 || move == Move.HUNT && age == 210 ? 1.4F : 0;
	}
}
