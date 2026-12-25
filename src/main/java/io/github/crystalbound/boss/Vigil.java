package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * What a boss does against whoever looks for an easy way: towers, holes, staying in the air, hiding behind walls, places it cannot reach
 * and shooting from far away. It happens beside its usual attacks, but always with a warning.
 */
final class Vigil {
	/** After so many ticks without ground below the feet, something pulls the player down. */
	static final int AIR = 100;
	/** So long somebody may stand far above or below the ground. */
	private static final int PERCH = 50;
	/** A wall between the boss and a player stands so long. */
	static final int WALL = 80;
	/** So long nobody may come closer than {@link #NEAR}. */
	static final int LONELY = 200;
	private static final double NEAR = 12;
	/** So long it looks for a way to somebody. */
	private static final int LOST = 60;
	private static final int WARNING = 18;
	private static final int PULL = 16;
	private static final int PAUSE = 60;

	/** A blow that follows its victim until it strikes. {@code up}: from the air down, else out of the ground. */
	private record Reach(LivingEntity victim, int at, boolean down) {
	}

	private static final class Watch {
		int air;
		int perch;
		int wall;
		int quiet;
	}

	private final BossFight fight;
	private final Boss boss;
	private final Map<UUID, Watch> watched = new HashMap<>();
	private final List<Reach> reaches = new ArrayList<>();
	private int lonely;
	private int lost;
	private int pulls;
	private boolean leapt;

	Vigil(BossFight fight, Boss boss) {
		this.fight = fight;
		this.boss = boss;
	}

	void tick(ServerLevel level, List<ServerPlayer> here) {
		strikes(level);
		boolean busy = boss.move().ordinal() == BossMove.AWAKEN || boss.move().ordinal() == BossMove.ROAR || boss.move().ordinal() == BossMove.DEATH || boss.move().helpless();
		if (busy || here.isEmpty()) {
			lonely = 0;
			lost = 0;
			return;
		}
		for (ServerPlayer player : here) {
			watch(level, player, watched.computeIfAbsent(player.getUUID(), id -> new Watch()));
		}
		if (fight.gathers()) {
			alone(level, here);
			unreachable(level);
		}
	}

	private void watch(ServerLevel level, ServerPlayer player, Watch watch) {
		double up = player.getY() - fight.home().y;
		boolean carried = fight.carries(player);
		watch.air = player.onGround() || player.isInWater() || carried ? 0 : watch.air + 1;
		boolean high = up > fight.reachable();
		boolean low = up < -2.6 || up < -0.6 && !level.getBlockState(player.blockPosition().above(2)).getCollisionShape(level, player.blockPosition().above(2)).isEmpty();
		watch.perch = (high || low) && player.onGround() && !carried ? watch.perch + 1 : 0;
		if (watch.quiet > 0) {
			watch.quiet--;
			return;
		}
		if (watch.air >= AIR || watch.perch >= PERCH) {
			reach(level, player, high || watch.air >= AIR);
			watch.quiet = PAUSE;
			watch.air = 0;
			watch.perch = 0;
			return;
		}
		wall(level, player, watch);
	}

	/** Only what players have built counts, the pillars of the arena are there to hide behind. */
	private void wall(ServerLevel level, ServerPlayer player, Watch watch) {
		if (boss.tickCount % 5 != 0) {
			return;
		}
		Vec3 eye = player.getEyePosition();
		Vec3 body = boss.position().add(0, Math.min(fight.headHeight() * 0.5, 4), 0);
		HitResult hit = level.clip(new ClipContext(eye, body, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		BlockPos pos = hit instanceof BlockHitResult block && hit.getType() != HitResult.Type.MISS ? block.getBlockPos() : null;
		watch.wall = pos != null && fight.placed(level).isPlaced(pos) ? watch.wall + 5 : Math.max(0, watch.wall - 1);
		if (watch.wall >= WALL) {
			watch.wall = 0;
			watch.quiet = 20;
			Vec3 at = Vec3.atCenterOf(pos);
			boss.sound(Theme.of(fight.look()).strike(), 0.8F);
			fight.placed(level).smash(block -> block.distanceTo(at) < 3.6);
			level.sendParticles(ParticleTypes.EXPLOSION, true, true, at.x, at.y, at.z, 3, 0.8, 0.8, 0.8, 0);
			level.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(2.4), boss::canHit).forEach(e -> boss.strike(level, e, fight.small(), 0.8));
		}
	}

	// ---- up and down ----
	private void reach(ServerLevel level, LivingEntity victim, boolean down) {
		reaches.add(new Reach(victim, boss.tickCount + WARNING, down));
		level.playSound(null, victim, boss.isSilent() ? net.minecraft.sounds.SoundEvents.EMPTY : Theme.of(fight.look()).warning(), boss.getSoundSource(), 3, 1.4F);
	}

	private void strikes(ServerLevel level) {
		for (Iterator<Reach> i = reaches.iterator(); i.hasNext();) {
			Reach reach = i.next();
			LivingEntity victim = reach.victim;
			if (victim.isRemoved() || !fight.within(victim.position()) || boss.isDeadOrDying()) {
				i.remove();
				continue;
			}
			double floor = Math.min(fight.home().y, victim.getY()) - 0.5;
			double high = victim.getY() + 1 - floor;
			Theme theme = Theme.of(fight.look());
			if (boss.tickCount < reach.at) {
				// It climbs from the ground to the feet of whoever it is meant for.
				double t = 1 - (reach.at - boss.tickCount) / (double) WARNING;
				for (int n = 0; n < 6; n++) {
					double y = floor + high * t * n / 5;
					level.sendParticles(theme.spark(), true, true, victim.getX(), y, victim.getZ(), 3, 0.25, 0.2, 0.25, 0.01);
				}
				continue;
			}
			i.remove();
			Vec3 at = victim.position();
			fight.placed(level).smash(block -> Math.hypot(block.x - at.x, block.z - at.z) < 2.6);
			for (int n = 0; n < 12; n++) {
				level.sendParticles(n % 3 == 0 ? theme.other() : theme.spark(), true, true, at.x, floor + high * n / 11, at.z, 10, 0.5, 0.3, 0.5, 0.05);
			}
			level.playSound(null, victim, boss.isSilent() ? net.minecraft.sounds.SoundEvents.EMPTY : theme.strike(), boss.getSoundSource(), 4, 1);
			boss.strike(level, victim, fight.small() * 1.5F, 0, true);
			victim.setDeltaMovement(victim.getDeltaMovement().x * 0.2, reach.down ? -1.7 : 0.9, victim.getDeltaMovement().z * 0.2);
			victim.resetFallDistance();
			victim.hurtMarked = true;
			victim.setAttached(io.github.crystalbound.ModAttachments.GROUNDED, true);
		}
	}

	// ---- too far away ----
	private void alone(ServerLevel level, List<ServerPlayer> here) {
		if (pulls > 0) {
			pulls--;
			for (ServerPlayer player : here) {
				Vec3 way = boss.position().subtract(player.position()).multiply(1, 0, 1);
				if (way.length() > 7) {
					player.setDeltaMovement(way.normalize().scale(0.85).add(0, 0.05, 0));
					player.hurtMarked = true;
					Vec3 at = player.position().add(way.scale(boss.getRandom().nextDouble())).add(0, 1, 0);
					level.sendParticles(Theme.of(fight.look()).spark(), true, true, at.x, at.y, at.z, 6, 0.4, 0.4, 0.4, 0.02);
				}
			}
			return;
		}
		double near = here.stream().mapToDouble(p -> Math.hypot(p.getX() - boss.getX(), p.getZ() - boss.getZ()) - boss.getBbWidth() / 2).min().orElse(0);
		lonely = near > NEAR ? lonely + 1 : 0;
		if (lonely < LONELY || boss.move().ordinal() != BossMove.IDLE) {
			return;
		}
		lonely = LONELY - 80;
		leapt = !leapt;
		if (leapt && !fight.rooted()) {
			fight.leapTo(level);
		} else {
			pulls = PULL;
			boss.sound(ModSounds.SHOCKWAVE, 1.5F);
		}
	}

	private void unreachable(ServerLevel level) {
		boolean far = boss.move().ordinal() == BossMove.IDLE && fight.target != null && BossFight.flat(fight.target.position().subtract(boss.position())) > fight.wantedDistance() + 4;
		lost = far ? lost + 1 : 0;
		if (lost > LOST && !fight.rooted()) {
			lost = 0;
			fight.leapTo(level);
		}
	}
}
