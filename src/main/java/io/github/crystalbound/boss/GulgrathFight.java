package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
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
			new Attack(GulgrathMove.SPIT, 3, 7, FAR, false));
	static final List<Attack> ANGRY = List.of(
			new Attack(GulgrathMove.CHOMP, 3, 0, 9, false),
			new Attack(GulgrathMove.TONGUE, 4, 7, 20, false),
			new Attack(GulgrathMove.SLAM, 4, 0, FAR, true),
			new Attack(GulgrathMove.SPIT, 3, 7, FAR, false),
			new Attack(GulgrathMove.BURROW, 3, 0, FAR, true));

	/** The current dive is the big attack: afterwards it is out of breath. */
	private boolean exhausting;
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

	private void awaken(ServerLevel level, int age) {
		if (age == 0) {
			altitude = TUNNEL_DEPTH - 1.2;
		}
		if (age == 10 || age == 26) {
			boss.sound(ModSounds.BURROW, 0.8F);
		}
		if (age < AWAKEN_BURST - LAG) {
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
