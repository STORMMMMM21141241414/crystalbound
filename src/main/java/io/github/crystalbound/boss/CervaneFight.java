package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A stag with a herd of ghosts. They run through the whole arena in marked lanes, and there is only room between them.
 * From half health Cervane runs along in the lane of whoever it fights.
 */
public final class CervaneFight extends StoryFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(160), ROAR(60), DEATH(110),
		/** Swings its antlers low above the ground. */
		GORE(58),
		/** Rears up and comes down with both hooves. */
		STOMP(66),
		/** For whoever stands behind it. */
		KICK(50),
		CHARGE(98),
		/** Its antler goes into the ground, and others grow out of it in lines. */
		ANTLERS(84),
		/** The antler of light throws three times. */
		WISPS(88),
		/** Calls the herd: once along its look, once across. */
		HERD(140),
		/** Runs with the herd. Only from half health. */
		RUN(118),
		/** Three times with the herd through the arena. */
		STAMPEDE(274),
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
			return this == GORE || this == STOMP || this == KICK;
		}
	}

	private static final List<Attack> OTHERS = List.of(close(Move.GORE, 5, 13), close(Move.STOMP, 4, 11), new Attack(Move.KICK, 4, 0, 9, true), from(Move.CHARGE, 4, 8),
			from(Move.ANTLERS, 4, 6), from(Move.WISPS, 3, 7));
	static final List<Attack> ATTACKS = with(from(Move.HERD, 6, 0));
	private static final List<Attack> ENRAGED = with(from(Move.RUN, 5, 0));

	private static final List<String> LIMBS = List.of("chest", "rump", "neck", "neck2", "head", "antler_r0", "antler_r1", "antler_r2", "ghost0", "ghost1", "ghost2",
			"foreleg_r", "foreleg_r_shin", "foreleg_r_foot", "foreleg_l", "foreleg_l_shin", "foreleg_l_foot", "hindleg_r", "hindleg_r_shin", "hindleg_r_foot", "hindleg_l", "hindleg_l_shin", "hindleg_l_foot");

	/** From the middle of one lane to the next. Between two of them there is room for a player and a mistake. */
	private static final double LANES = 10;
	private static final float LANE = 5.2F;
	/** The lane of the stag itself. */
	private static final float OWN = 7;
	/** From its middle to its antlers when it runs. */
	private static final double HEAD = 6;
	private static final double HERD_RADIUS = 45;
	private static final int[] THROWS = {26, 46, 66};
	/** Ticks of the big attack at which it starts to run. */
	private static final int[] RUNS = {58, 136, 214};

	CervaneFight(Beast boss) {
		super(boss);
	}

	private static List<Attack> with(Attack herd) {
		List<Attack> attacks = new ArrayList<>(OTHERS);
		attacks.add(herd);
		return List.copyOf(attacks);
	}

	@Override
	protected List<String> limbs() {
		return LIMBS;
	}

	@Override
	protected BossMove big() {
		return Move.STAMPEDE;
	}

	@Override
	protected BossMove dazed() {
		return Move.DAZED;
	}

	@Override
	protected double wantedDistance() {
		return 9;
	}

	@Override
	protected double headHeight() {
		return 13;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.24 : 0.18;
	}

	@Override
	protected double stride() {
		return 4.2;
	}

	@Override
	protected List<Attack> attacks() {
		return varied(boss.enraged() ? ENRAGED : ATTACKS);
	}

	@Override
	protected boolean mirrors(BossMove move) {
		return move == Move.GORE;
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.CHARGE || move == Move.GORE;
	}

	// ---- the herd ----
	/**
	 * Ghosts in parallel lanes over the whole arena, one of them through {@code through}.
	 *
	 * @param back how far behind that point they start, for the whole arena {@link #FAR}
	 * @param own whether the lane through the point stays free, because the stag runs there itself
	 */
	private void herd(Vec3 through, float yaw, double back, boolean own, double speed, int delay) {
		Vec3 way = forward(yaw);
		Vec3 side = new Vec3(-way.z, 0, way.x);
		Vec3 out = through.subtract(home);
		double across = out.dot(side);
		double along = out.dot(way);
		List<double[]> lanes = new ArrayList<>();
		for (int i = -9; i <= 9; i++) {
			double off = across + i * LANES;
			if (Math.abs(off) > HERD_RADIUS - 6 || own && i == 0) {
				continue;
			}
			double half = Math.sqrt(HERD_RADIUS * HERD_RADIUS - off * off);
			double start = Math.max(-half, along - back);
			if (half - start > 6) {
				lanes.add(new double[] {off, start, half});
			}
		}
		// All of them run side by side, so whoever has a longer way starts earlier.
		double first = lanes.stream().mapToDouble(lane -> lane[1]).min().orElse(0);
		for (double[] lane : lanes) {
			Vec3 start = home.add(side.scale(lane[0])).add(way.scale(lane[1]));
			double length = lane[2] - lane[1];
			BossEffect.herd(boss, ground(start), yaw, (float) length, LANE, delay + (int) Math.round((lane[1] - first) / speed), (int) Math.ceil((length + BossEffect.HERD_DEPTH) / speed), light());
		}
		boss.sound(ModSounds.ANTLER_WARNING, 0.8F);
	}

	/** Marks its own lane through whoever it fights, and those of the herd beside it. */
	private void gather(int warning, int run, float damage) {
		from = boss.position();
		Vec3 way = forward(yawTo(spot()));
		double length = Math.max(6, exit(from, way, CHARGE_RADIUS));
		to = from.add(way.scale(length));
		boss.setYRot(yaw(way));
		double speed = length / run;
		// The first ghost of its own lane runs right before its antlers, so the lane hurts exactly where the stag is.
		BossEffect.herd(boss, ground(from), yaw(way), (float) length + 5, OWN, warning - (int) Math.round(HEAD / speed), (int) Math.ceil((length + 5 + BossEffect.HERD_DEPTH) / speed), damage);
		herd(from, yaw(way), 10, true, Math.max(1.1, speed), warning);
	}

	/** Runs in its lane between these ticks. */
	private boolean gallop(int age, int start, int run) {
		if (age == start - 8) {
			boss.sound(ModSounds.HERD, 1);
		}
		return rushing(age, start, start + run);
	}

	// ---- attacks ----
	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case GORE -> {
				if (age < 5) {
					face(12);
				}
				if (age == 5) {
					arc(level, 8.6, 60, 6, 3.7F, 19, boss.mirrored() ? 2 : -2, medium());
				}
				if (age == 23) {
					boss.sound(ModSounds.SWIPE, 0.5F);
				}
			}
			case STOMP -> {
				if (age < 10) {
					face(8);
				}
				if (age == 10) {
					BossEffect.circle(boss, ground(ahead(4.6, 0)), 5.4F, 24, medium());
					BossEffect.ring(boss, waveGround(ahead(4.6, 0)), 0.5F, 28, 24, light());
				}
			}
			case KICK -> {
				if (age == 3) {
					BossEffect.circle(boss, ground(ahead(-7, 0)), 4.6F, 20, medium());
					BossEffect.ring(boss, waveGround(ahead(-7, 0)), 0.5F, 24, 20, light());
				}
			}
			case CHARGE -> {
				if (age < 12) {
					face(10);
				}
				if (age == 12) {
					aim(10, OWN, 28);
				}
				if (gallop(age, 40, 22)) {
					rush(level, 3, 3, medium());
				}
			}
			case ANTLERS -> antlers(age);
			case WISPS -> wisps(level, age);
			case HERD -> {
				if (age < 20) {
					face(6);
				}
				if (age == 22) {
					boss.roar(1.1F);
					herd(spot(), yawTo(spot()), FAR, false, 1.5, 42);
				}
				if (age == 84) {
					boss.roar(1.2F);
					herd(spot(), yawTo(spot()) + 90, FAR, false, 1.5, 44);
				}
				if (age == 58 || age == 122) {
					boss.sound(ModSounds.HERD, 1);
				}
			}
			case RUN -> {
				if (age < 14) {
					face(10);
				}
				if (age == 14) {
					boss.roar(1.1F);
					gather(36, 44, medium());
				}
				gallop(age, 50, 44);
			}
			case STAMPEDE -> stampede(age);
			default -> { }
		}
	}

	private void antlers(int age) {
		face(age < 20 ? 8 : 2);
		if (age != 22 && age != 42) {
			return;
		}
		boss.sound(ModSounds.ANTLER_STRIKE, 0.8F);
		int count = boss.enraged() ? 5 : 3;
		// The second time between the lines of the first.
		double shift = age == 22 ? 0 : 13;
		float length = (float) Math.min(44, Math.max(24, distance() + 10));
		for (int i = 0; i < count; i++) {
			BossEffect.line(boss, ground(ahead(3, 0)), yawTo(spot()) + (float) ((i - (count - 1) / 2.0) * 27 + shift), length, 2.8F, 22, medium());
		}
	}

	private void wisps(ServerLevel level, int age) {
		face(4);
		for (int i = 0; i < THROWS.length; i++) {
			if (age != THROWS[i]) {
				continue;
			}
			boss.sound(ModSounds.WISP, 0.7F);
			for (LivingEntity victim : victims(level)) {
				lob(ahead(4, -4), victim.position(), 2.8F, 28, 40, light());
				// The last time in a circle around it.
				int others = i == 2 ? 6 : boss.enraged() ? 4 : 2;
				double first = random().nextDouble() * Math.PI * 2;
				for (int n = 0; n < others; n++) {
					double angle = first + n * Math.PI * 2 / others;
					double far = i == 2 ? 9 : 6 + random().nextDouble() * 5;
					lob(ahead(4, -4), victim.position().add(Math.cos(angle) * far, 0, Math.sin(angle) * far), 2.8F, 30, 40, light());
				}
			}
		}
	}

	private void stampede(int age) {
		if (age == 18) {
			boss.roar(0.8F);
		}
		for (int start : RUNS) {
			if (age > start - 40 && age < start - 30) {
				face(20);
			}
			if (age == start - 30) {
				gather(30, 40, heavy());
			}
			gallop(age, start, 40);
		}
	}

	private static boolean hoof(int age, int start, int run) {
		return age >= start && age < start + run && (age - start) % 5 == 0;
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case STOMP -> age == 34 ? 1.7F : 0;
			case KICK -> age == 23 ? 0.9F : 0;
			case CHARGE -> hoof(age, 40, 22) ? 0.6F : 0;
			case ANTLERS -> age == 22 ? 1 : age > 22 && age < 60 && age % 6 == 0 ? 0.3F : 0;
			case HERD -> age > 64 && age < 138 && age % 5 == 0 ? 0.35F : 0;
			case RUN -> hoof(age, 50, 44) ? 0.7F : 0;
			case STAMPEDE -> hoof(age, RUNS[0], 40) || hoof(age, RUNS[1], 40) || hoof(age, RUNS[2], 40) ? 0.9F : 0;
			default -> 0;
		};
	}
}
