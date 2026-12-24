package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * Gulgrath teaches to read the ground: step out of the line of the tongue, leave the circle of its belly and jump over the wave, keep
 * moving under the mud. From half health it dives into the ground and comes up under its target. That mark is red.
 */
public final class GulgrathFight extends BossFight {
	static final int AWAKEN_BURST = 44;
	static final int AWAKEN_LAND = 62;
	static final int SLAM_JUMP = 16;
	private static final int SLAM_LAND = 36;
	static final int ERUPT_HIT = 30;
	private static final int ERUPT_LAND = 47;
	static final int DEATH_FALL = 74;
	private static final int TONGUE_OUT = 24;
	private static final int TONGUE_BACK = 40;
	private static final int[] SHOTS = {28, 42, 56};

	public static final float TONGUE_LENGTH = 20;
	public static final float TONGUE_WIDTH = 2.4F;
	/** Where the mouth is: ahead of the feet, and where somebody it has pulled in ends up. */
	private static final double MOUTH = 4;
	private static final double CAUGHT = 6;
	/** Only shrine and lantern stick out of the ground. */
	private static final double TUNNEL_DEPTH = -3.9;
	/** Every client shows the place of the boss this much later than its animation, so jumps begin and end earlier. */
	private static final int LAG = 3;
	private static final double HIDDEN = -11;
	private static final int TUNNEL_LEAST = 36;
	private static final int TUNNEL_MOST = 90;

	private static final float TONGUE_DAMAGE = 4;
	private static final float CHOMP_DAMAGE = 6;
	private static final float SLAM_DAMAGE = 7;
	private static final float WAVE_DAMAGE = 4;
	private static final float SPIT_DAMAGE = 4;
	private static final float ERUPT_DAMAGE = 9;
	private static final double FAR = AttackChoice.FAR;

	/** Two for every distance, and the leap also reaches somebody behind it. */
	static final List<Attack> CALM = List.of(
			new Attack(GulgrathMove.CHOMP, 4, 0, 9, false),
			new Attack(GulgrathMove.TONGUE, 4, 7, 20, false),
			new Attack(GulgrathMove.SLAM, 4, 0, FAR, true),
			new Attack(GulgrathMove.SPIT, 3, 7, FAR, false),
			new Attack(GulgrathMove.SWALLOW, 3, 0, 20, false),
			new Attack(GulgrathMove.MUD, 3, 0, FAR, true));
	static final List<Attack> ANGRY = List.of(
			new Attack(GulgrathMove.CHOMP, 3, 0, 9, false),
			new Attack(GulgrathMove.TONGUE, 4, 7, 20, false),
			new Attack(GulgrathMove.SLAM, 4, 0, FAR, true),
			new Attack(GulgrathMove.SPIT, 3, 7, FAR, false),
			new Attack(GulgrathMove.SWALLOW, 3, 0, 20, false),
			new Attack(GulgrathMove.MUD, 3, 0, FAR, true),
			new Attack(GulgrathMove.BURROW, 3, 0, FAR, true));

	private static final int GULPS = 56;
	/** So long somebody stays in its belly if they do nothing. */
	private static final int DIGESTS = 160;
	/** Its belly lies high above everything, where nobody else gets. */
	private static final double INSIDE = 40;
	private static final int DEEP_MUD = 420;
	private static final double PATCH = 4.2;

	private LivingEntity eaten;
	private final java.util.List<Vec3> mud = new java.util.ArrayList<>();
	private int muddy;

	/** The current dive is the big attack: afterwards it is out of breath. */
	private boolean exhausting;
	private boolean waited;
	private LivingEntity caught;
	private Vec3 from = Vec3.ZERO;
	private Vec3 to = Vec3.ZERO;

	GulgrathFight(GulgrathBoss boss) {
		super(boss);
	}

	@Override
	public void order(BossMove move) {
		exhausting = false;
		super.order(move);
	}

	@Override
	protected List<Attack> attacks() {
		return boss.enraged() ? ANGRY : CALM;
	}

	@Override
	protected double wantedDistance() {
		return 7;
	}

	@Override
	protected double headHeight() {
		return 4;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.2 : 0.14;
	}

	@Override
	protected void prepare() {
		super.prepare();
		exhausting = false;
	}

	@Override
	protected void signature() {
		exhausting = true;
		repeats = 1;
		start(GulgrathMove.BURROW);
	}

	@Override
	protected void act(ServerLevel level, BossMove move, int age) {
		switch ((GulgrathMove) move) {
			case AWAKEN -> awaken(level, age);
			case CHOMP -> chomp(age);
			case TONGUE -> tongue(level, age);
			case SLAM -> slam(age);
			case SPIT -> spit(age);
			case SWALLOW -> swallow(level, age);
			case MUD -> mud(level, age);
			case BURROW -> burrow(level, age);
			case TUNNEL -> tunnel(level, age);
			case ERUPT -> erupt(level, age);
			case IDLE, ROAR, DAZED, DEATH -> { }
		}
	}

	@Override
	protected void finish(BossMove move) {
		switch ((GulgrathMove) move) {
			case TONGUE -> {
				if (caught != null) {
					caught = null;
					start(GulgrathMove.CHOMP);
				} else {
					rest();
				}
			}
			case SLAM -> again(GulgrathMove.SLAM);
			case BURROW -> start(GulgrathMove.TUNNEL);
			case ERUPT -> {
				if (exhausting && repeats > 0) {
					repeats--;
					start(GulgrathMove.BURROW);
				} else if (exhausting) {
					exhausting = false;
					start(GulgrathMove.DAZED);
				} else {
					rest();
				}
			}
			default -> rest();
		}
	}

	// ---- it eats everything ----
	@Override
	protected void always(ServerLevel level) {
		if (eaten != null && boss.move() != GulgrathMove.SWALLOW) {
			free(level, false);
		}
		if (muddy > 0 && --muddy == 0) {
			mud.clear();
			clear(level, ArenaThing.Look.BUBBLE);
		}
		for (Vec3 patch : mud) {
			if (boss.tickCount % 4 == 0) {
				for (int i = 0; i < 5; i++) {
					double angle = random().nextDouble() * Math.PI * 2;
					double far = Math.sqrt(random().nextDouble()) * PATCH;
					level.sendParticles(bits(Blocks.MUD), true, true, patch.x + Math.cos(angle) * far, patch.y + 0.1, patch.z + Math.sin(angle) * far, 3, 0.4, 0.02, 0.4, 0);
				}
			}
			for (LivingEntity victim : victims(level)) {
				if (boss.canHit(victim) && victim.onGround() && flat(victim.position().subtract(patch)) < PATCH) {
					// Holds on to feet, but not to somebody who jumps.
					victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 12, boss.enraged() ? 4 : 3, false, false));
				}
			}
		}
	}

	private void mud(ServerLevel level, int age) {
		face(4);
		if (age == 4) {
			hint(level, "gulgrath.mud");
			boss.sound(ModSounds.INFLATE, 0.8F);
		}
		if (age != 34) {
			return;
		}
		boss.sound(ModSounds.SPLAT, 0.6F);
		mud.clear();
		clear(level, ArenaThing.Look.BUBBLE);
		muddy = DEEP_MUD;
		Vec3 middle = target == null ? home : target.position();
		double first = random().nextDouble() * Math.PI * 2;
		int count = boss.enraged() ? 6 : 4;
		for (int i = 0; i < count; i++) {
			double angle = first + i * Math.PI * 2 / count;
			double far = i % 2 == 0 ? 7 : 11;
			Vec3 at = ground(inside(middle.add(Math.cos(angle) * far, 0, Math.sin(angle) * far), WALK_RADIUS));
			mud.add(at);
			if (i % 2 == 0) {
				ArenaThing bubble = thing(ArenaThing.Look.BUBBLE, at.add(0, 0.2, 0), 0, DEEP_MUD);
				bubble.onHit((player, source, damage) -> {
					// Whoever pricks it themselves stands in the gas.
					bubble.sound(ModSounds.SPLAT, 1.5F, 1.5F);
					puff(level, ParticleTypes.ITEM_SLIME, bubble.position().add(0, 1, 0), 60, 1, 0.1);
					bubble.vanish(level, true);
					if (player.distanceTo(bubble) < 5) {
						player.addEffect(new MobEffectInstance(MobEffects.POISON, 60, 0));
					}
					return true;
				}).onTick(self -> self.go(at.add(0, 0.35 + 0.25 * Math.sin(self.tickCount * 0.1), 0)));
			}
		}
	}

	/** The first bubble on the way of the tongue. */
	private ArenaThing bubble() {
		Vec3 mouth = boss.position();
		return things(ArenaThing.Look.BUBBLE).stream().filter(thing -> {
			Vec3 way = thing.position().subtract(mouth);
			return EffectMath.line(way.x, 0, way.z, 1.2, boss.getYRot(), TONGUE_LENGTH, TONGUE_WIDTH);
		}).min(java.util.Comparator.comparingDouble(boss::distanceToSqr)).orElse(null);
	}

	private void swallow(ServerLevel level, int age) {
		if (age == 2) {
			hint(level, "gulgrath.inhale");
			boss.sound(ModSounds.INFLATE, 0.6F);
		}
		if (age < GULPS) {
			face(1.6F);
			Vec3 way = forward(boss.getYRot());
			if (age > 16) {
				for (LivingEntity victim : victims(level)) {
					Vec3 off = victim.position().subtract(boss.position()).multiply(1, 0, 1);
					double before = off.length();
					if (boss.canHit(victim) && before > 3.5 && before < 24 && off.normalize().dot(way) > 0.75) {
						// Whoever crouches holds on.
						Vec3 pull = off.normalize().scale(victim.isCrouching() ? -0.035 : -0.105);
						victim.push(pull.x, 0, pull.z);
						victim.hurtMarked = true;
					}
				}
				for (int i = 0; i < 6; i++) {
					Vec3 at = boss.position().add(way.yRot((random().nextFloat() - 0.5F) * 1.2F).scale(8 + random().nextDouble() * 12)).add(0, 0.5 + random().nextDouble() * 2.5, 0);
					Vec3 in = boss.position().add(way.scale(MOUTH)).add(0, 1.5, 0).subtract(at).normalize();
					level.sendParticles(ParticleTypes.CLOUD, true, true, at.x, at.y, at.z, 0, in.x, in.y, in.z, 0.9);
				}
			}
		}
		if (age == GULPS) {
			boss.sound(ModSounds.GULP, 0.8F);
			eaten = victims(level).stream().filter(boss::canHit).filter(victim -> {
				Vec3 off = victim.position().subtract(boss.position()).multiply(1, 0, 1);
				return off.length() < 7.5 && off.normalize().dot(forward(boss.getYRot())) > 0.5;
			}).min(java.util.Comparator.comparingDouble(boss::distanceToSqr)).orElse(null);
			if (eaten == null) {
				rest();
				return;
			}
			hint(level, "gulgrath.swallowed");
			Vec3 inside = home.add(0, INSIDE, 0);
			ArenaThing belly = thing(ArenaThing.Look.BELLY, inside, 0, DIGESTS + 30);
			eaten.stopRiding();
			if (eaten instanceof ServerPlayer player) {
				player.teleportTo(level, inside.x, inside.y + 0.2, inside.z - 1.6, java.util.Set.of(), 0, 10, true);
			}
			ArenaThing heart = thing(ArenaThing.Look.HEART, inside.add(0, 0.9, 1.5), 180, DIGESTS + 30).numbered(0, boss.enraged() ? 6 : 4);
			heart.onHit((player, source, damage) -> {
				heart.sound(SoundEvents.SLIME_BLOCK_HIT, 1.6F, 0.6F);
				chip(0.008);
				if (--heart.hits <= 0) {
					free(level, true);
				}
				return true;
			});
			heart.onTick(self -> self.size(1 + 0.08F * (float) Math.sin(self.tickCount * 0.35)));
			belly.onTick(self -> {
				if (eaten != null && eaten.getVehicle() != self) {
					eaten.startRiding(self, true, true);
				}
			});
		}
		if (age > GULPS && eaten != null) {
			int time = age - GULPS;
			if (!boss.canHit(eaten)) {
				free(level, false);
				return;
			}
			if (time % 20 == 0) {
				boss.level().playSound(null, eaten.blockPosition(), SoundEvents.WARDEN_HEARTBEAT, boss.getSoundSource(), 2, 0.8F);
				boss.strike(level, eaten, TONGUE_DAMAGE * 0.4F, 0, true);
			}
			if (time >= DIGESTS) {
				LivingEntity out = eaten;
				free(level, false);
				boss.strike(level, out, CHOMP_DAMAGE, 1.6, true);
				rest();
			}
		}
	}

	/** Back into the arena, right before its maw. */
	private void free(ServerLevel level, boolean won) {
		LivingEntity out = eaten;
		eaten = null;
		clear(level, ArenaThing.Look.HEART);
		clear(level, ArenaThing.Look.BELLY);
		if (out != null && out.isAlive() && out.level() == level) {
			out.stopRiding();
			Vec3 at = ground(inside(ahead(CAUGHT + 1, 0), CHARGE_RADIUS));
			out.teleportTo(at.x, at.y + 0.1, at.z);
			out.resetFallDistance();
			out.setDeltaMovement(Vec3.ZERO);
		}
		boss.sound(ModSounds.SPLAT, 0.8F);
		if (won) {
			hint(level, "gulgrath.freed");
			chip(0.04);
			start(GulgrathMove.DAZED);
		}
	}

	private void awaken(ServerLevel level, int age) {
		if (age == 0) {
			// Whoever has seen him sit there sees him dive first.
			waited = boss.previousMove() == GulgrathMove.IDLE && Math.abs(boss.getY() - floorAt(boss.position())) < 0.5;
			altitude = waited ? 0 : TUNNEL_DEPTH - 1.2;
			if (waited) {
				boss.sound(ModSounds.SPLAT, 0.8F);
			}
		}
		if (age == 10 || age == 26) {
			boss.sound(ModSounds.BURROW, 0.8F);
		}
		if (age < 8 && waited) {
			altitude = (TUNNEL_DEPTH - 1.2) * smooth(age / 8.0);
		} else if (age < AWAKEN_BURST - LAG) {
			// Rises a little with every breath, like something that turns over in its sleep.
			altitude = TUNNEL_DEPTH - 1.2 + 0.7 * smooth((age - 8) / 26.0);
		} else if (age <= AWAKEN_LAND - LAG) {
			altitude = hop(TUNNEL_DEPTH - 0.5, 5, (age + LAG - AWAKEN_BURST) / (double) (AWAKEN_LAND - AWAKEN_BURST));
		} else {
			altitude = 0;
		}
		if (age == AWAKEN_BURST) {
			boss.sound(ModSounds.ERUPT, 0.9F);
			wreckage(level).crater(ground(boss.position()), 6, 2, 50);
			shove(level, 9, 1.4);
		}
		if (age == AWAKEN_LAND) {
			boss.sound(ModSounds.BELLY, 0.9F);
		}
		if (age == 76) {
			boss.roar(1);
		}
	}

	/** From one height over a peak down to the ground. {@code t} from 0 to 1. */
	private static double hop(double start, double peak, double t) {
		return start * (1 - t) * (1 - t) + 4 * peak * t * (1 - t) * (1 - 0.15 * t);
	}

	private void chomp(int age) {
		if (age <= 2) {
			face(14);
		}
		if (age == 2) {
			double distance = target == null ? CAUGHT : Math.clamp(flat(target.position().subtract(boss.position())), 4.5, 7);
			BossEffect.circle(boss, ground(ahead(distance, 0)), 2.8F, 18, CHOMP_DAMAGE);
			boss.sound(ModSounds.CROAK, 0.8F);
		}
		if (age > 15 && age <= 20) {
			step(forward(boss.getYRot()), 0.25);
		}
		if (age == 19) {
			boss.sound(ModSounds.GULP, 1);
		}
	}

	private void tongue(ServerLevel level, int age) {
		if (age < 5) {
			face(14);
		}
		if (age == 5) {
			BossEffect.line(boss, ground(ahead(2, 0)), boss.getYRot(), TONGUE_LENGTH - 2, TONGUE_WIDTH, TONGUE_OUT - 5, 0);
			boss.sound(ModSounds.CROAK, 1.2F);
		}
		if (age == TONGUE_OUT - 3) {
			boss.sound(ModSounds.TONGUE, 1);
		}
		if (age == TONGUE_OUT) {
			caught = null;
			ArenaThing bubble = bubble();
			if (bubble != null) {
				puff(level, ParticleTypes.ITEM_SLIME, bubble.position().add(0, 1, 0), 120, 1.4, 0.2);
				bubble.sound(ModSounds.SPLAT, 3, 0.7F);
				bubble.vanish(level, true);
				hint(level, "gulgrath.bubble");
				chip(0.04);
				start(GulgrathMove.DAZED);
				return;
			}
			Vec3 mouth = boss.position();
			for (LivingEntity victim : victims(level)) {
				Vec3 way = victim.position().subtract(mouth);
				if (boss.canHit(victim) && EffectMath.line(way.x, way.y - floorAt(mouth) + mouth.y, way.z, victim.getBbWidth() / 2, boss.getYRot(), TONGUE_LENGTH, TONGUE_WIDTH)
						&& boss.strike(level, victim, TONGUE_DAMAGE, 0) && (caught == null || victim.distanceToSqr(boss) < caught.distanceToSqr(boss))) {
					// One is enough for its mouth: the first one on the way.
					caught = victim;
				}
			}
			if (caught == null) {
				Vec3 end = ahead(TONGUE_LENGTH - 1, 0);
				wreckage(level).crater(end, 1.6, 1, 40);
			} else {
				target = caught;
			}
			boss.level().playSound(null, caught != null ? caught.blockPosition() : net.minecraft.core.BlockPos.containing(ahead(TONGUE_LENGTH - 1, 0)),
					caught != null ? ModSounds.TONGUE_HIT : ModSounds.SPLAT, boss.getSoundSource(), 3, 1);
		}
		if (caught != null && age > TONGUE_OUT && age <= TONGUE_BACK) {
			if (!boss.canHit(caught)) {
				caught = null;
				return;
			}
			// Reels its catch in along the floor, always so fast that it arrives together with the tongue.
			Vec3 way = ahead(CAUGHT, 0).subtract(caught.position()).multiply(1, 0, 1);
			double speed = Math.min(1.6, way.length() / Math.max(2, TONGUE_BACK - age));
			Vec3 pull = way.length() < 0.6 ? Vec3.ZERO : way.normalize().scale(speed);
			caught.setDeltaMovement(pull.x, age < TONGUE_OUT + 4 ? 0.22 : Math.min(0.05, caught.getDeltaMovement().y), pull.z);
			caught.fallDistance = 0;
			caught.hurtMarked = true;
		}
	}

	private void slam(int age) {
		if (age < 8) {
			face(16);
		}
		if (age == 8) {
			from = boss.position();
			to = target == null ? boss.position() : inside(target.position(), WALK_RADIUS);
			BossEffect.circle(boss, ground(to), 4.8F, SLAM_LAND - 8, SLAM_DAMAGE);
		}
		if (age > 8 && age < SLAM_JUMP && flat(to.subtract(from)) > 1) {
			turn(yaw(to.subtract(from)), 24);
		}
		if (age == SLAM_JUMP) {
			boss.sound(ModSounds.CROAK, 0.6F);
			boss.sound(ModSounds.SPLAT, 0.8F);
		}
		if (age > SLAM_JUMP - LAG && age <= SLAM_LAND - LAG) {
			double t = (age + LAG - SLAM_JUMP) / (double) (SLAM_LAND - SLAM_JUMP);
			Vec3 spot = from.lerp(to, t);
			boss.setPos(spot.x, boss.getY(), spot.z);
			altitude = 4 * 8 * t * (1 - t);
		}
		if (age == SLAM_LAND) {
			altitude = 0;
			boss.sound(ModSounds.BELLY, 0.9F);
			BossEffect.ring(boss, waveGround(boss.position()), 0.55F, 17, 0, WAVE_DAMAGE);
		}
	}

	private void spit(int age) {
		if (age < SHOTS[2]) {
			face(6);
		}
		if (age == 3) {
			boss.sound(ModSounds.INFLATE, 1);
		}
		for (int shot : SHOTS) {
			if (age != shot || target == null) {
				continue;
			}
			boss.sound(ModSounds.SPIT, 1);
			Vec3 mouth = ahead(MOUTH, 0).add(0, EffectMath.SPIT_UP, 0);
			Vec3 way = target.position().subtract(boss.position()).multiply(1, 0, 1);
			double distance = Math.clamp(way.length(), 7, 40);
			Vec3 aim = way.length() < 1 ? forward(boss.getYRot()) : way.normalize();
			int fan = boss.enraged() ? 1 : 0;
			for (int i = -fan; i <= fan; i++) {
				// The balls of a fan land next to each other with room to stand between them.
				Vec3 spot = boss.position().add(aim.yRot((float) (i * 7.5 / distance)).scale(distance));
				BossEffect.spit(boss, mouth, ground(inside(spot, CHARGE_RADIUS)), 2.6F, 24, 110, SPIT_DAMAGE);
			}
		}
	}

	private void burrow(ServerLevel level, int age) {
		if (age == 2) {
			boss.sound(ModSounds.CROAK, 0.7F);
		}
		if (age == 8) {
			boss.sound(ModSounds.DIG, 0.9F);
			wreckage(level).crater(boss.position(), 5, 2, 45);
		}
		altitude = TUNNEL_DEPTH * smooth((age - 10) / 24.0);
	}

	private void tunnel(ServerLevel level, int age) {
		altitude += (TUNNEL_DEPTH - altitude) * 0.3;
		if (age % 22 == 0) {
			boss.sound(ModSounds.BURROW, 1);
		}
		double distance = 0;
		if (target != null) {
			Vec3 way = target.position().subtract(boss.position());
			distance = flat(way);
			turn(yawTo(target.position()), 9);
			if (distance > 0.8) {
				step(way, Math.min(boss.enraged() ? 0.42 : 0.36, distance * 0.3));
			}
		}
		if (age % 5 == 0) {
			// Leaves a furrow behind.
			wreckage(level).crater(ground(boss.position()), 2.2, age % 10 == 0 ? 1.1 : 0, 12);
		}
		if (age >= TUNNEL_LEAST && (distance < 2 || age >= TUNNEL_MOST) || target == null) {
			start(GulgrathMove.ERUPT);
		}
	}

	private void erupt(ServerLevel level, int age) {
		if (age == 0) {
			Vec3 under = target == null ? boss.position() : inside(target.position(), WALK_RADIUS);
			// Never far away from where its shrine has just been seen.
			Vec3 way = under.subtract(boss.position()).multiply(1, 0, 1);
			to = way.length() > 5 ? boss.position().add(way.normalize().scale(5)) : boss.position().add(way);
			from = boss.position();
			BossEffect.circle(boss, ground(to), 5, ERUPT_HIT, ERUPT_DAMAGE, true);
			boss.sound(ModSounds.BURROW, 0.7F);
		}
		if (age < ERUPT_HIT - LAG) {
			altitude = Mth.lerp(smooth(age / 9.0), TUNNEL_DEPTH, HIDDEN);
			Vec3 spot = from.lerp(to, smooth((age - 8) / 10.0));
			boss.setPos(spot.x, boss.getY(), spot.z);
		} else if (age <= ERUPT_LAND - LAG) {
			altitude = age == ERUPT_HIT - LAG ? -3 : hop(0, 7, (age + LAG - ERUPT_HIT + 2) / (double) (ERUPT_LAND - ERUPT_HIT + 2));
		} else {
			altitude = 0;
		}
		if (age == ERUPT_HIT) {
			boss.sound(ModSounds.ERUPT, 1);
			for (LivingEntity victim : victims(level)) {
				if (boss.canHit(victim) && flat(victim.position().subtract(to)) <= 5 + victim.getBbWidth() / 2) {
					victim.push(0, 0.55, 0);
					victim.hurtMarked = true;
				}
			}
		}
		if (age == ERUPT_LAND) {
			boss.sound(ModSounds.BELLY, 0.8F);
			BossEffect.ring(boss, waveGround(boss.position()), 0.55F, 17, 0, WAVE_DAMAGE);
		}
	}
}
