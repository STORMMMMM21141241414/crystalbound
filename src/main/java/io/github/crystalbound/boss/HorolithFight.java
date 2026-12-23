package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A clock that turns its hands back: after three attacks it does the same three again, in the same order. The lamps on its roof count them.
 * From half health it repeats them faster and without a pause.
 */
public final class HorolithFight extends StoryFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(160), ROAR(60), DEATH(110),
		/** One arm goes round like a hand of a clock. */
		SWEEP(60),
		/** The weight of its pendulum comes down in front of it. */
		TOLL(66),
		/** Two hands of light turn around it on the ground. */
		HANDS(108),
		/** Wheels fly out of its works. */
		COGS(84),
		/** Strikes three times, and every sound is a wave. */
		CHIME(96),
		/** Is gone, and comes down on somebody else. */
		SKIP(70),
		/** Turns its hands back: the last three attacks come again. */
		REWIND(64),
		/** Strikes twelve. */
		TWELVE(236),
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
			return this == SWEEP || this == TOLL;
		}
	}

	static final List<Attack> ATTACKS = List.of(close(Move.SWEEP, 6, 16), close(Move.TOLL, 5, 16), from(Move.HANDS, 4, 0), from(Move.COGS, 4, 6), from(Move.CHIME, 4, 0), from(Move.SKIP, 4, 9));
	/** So many attacks come again. */
	public static final int REPEATED = 3;

	private static final List<String> LIMBS = List.of("dial", "crown", "pendulum", "bob", "arm_r", "arm_r_fore", "arm_r_foot", "arm_l", "arm_l_fore", "arm_l_foot");

	/** Between two places where the hands strike, in ticks and in degrees. */
	private static final int STEP = 6;
	private static final float TURN = 24;
	private static final int STEPS = 10;
	private static final int[] THROWS = {22, 40, 58};
	private static final int[] CHIMES = {26, 46, 66};
	private static final float[] SPEEDS = {0.45F, 0.5F, 0.55F};

	/** What it has done since it turned its hands back. */
	private final List<BossMove> past = new ArrayList<>();
	/** What still comes again. */
	private final List<BossMove> echo = new ArrayList<>();
	private boolean echoing;
	/** The only one it may do next, or null. */
	private BossMove due;
	/** Where the hands begin. */
	private float first;

	HorolithFight(Beast boss) {
		super(boss);
	}

	@Override
	protected List<String> limbs() {
		return LIMBS;
	}

	@Override
	protected BossMove big() {
		return Move.TWELVE;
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
		return 9;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.2 : 0.15;
	}

	/** It floats. */
	@Override
	protected double stride() {
		return 0;
	}

	@Override
	protected boolean mirrors(BossMove move) {
		return move == Move.SWEEP;
	}

	// ---- time ----
	@Override
	protected void prepare() {
		super.prepare();
		echoing = !echo.isEmpty();
		if (echoing) {
			due = echo.removeFirst();
		} else if (past.size() >= REPEATED) {
			due = Move.REWIND;
		} else {
			due = null;
		}
	}

	@Override
	protected List<Attack> attacks() {
		return due == null ? varied(ATTACKS) : List.of(everywhere(due, 1));
	}

	/** The faster ones can also be seen with an order. */
	@Override
	protected boolean quick(BossMove move) {
		return boss.enraged() && (echoing || manual) && ATTACKS.stream().anyMatch(attack -> attack.move() == move);
	}

	@Override
	public void order(BossMove move) {
		past.clear();
		echo.clear();
		echoing = false;
		due = null;
		boss.setForm(0);
		super.order(move);
	}

	@Override
	protected void finish(BossMove move) {
		if (!manual && boss.enraged() && !echo.isEmpty() && (echoing || move == Move.REWIND)) {
			echoing = true;
			start(echo.removeFirst());
		} else {
			super.finish(move);
		}
	}

	private void remember(Move move) {
		due = null;
		if (manual) {
			return;
		}
		if (move == Move.TWELVE) {
			past.clear();
			echo.clear();
		} else if (move == Move.REWIND) {
			echo.clear();
			echo.addAll(past);
			past.clear();
		} else if (!echoing) {
			past.add(move);
		}
		// While they come again, the lamps go out one after another.
		boss.setForm(past.isEmpty() ? echo.size() + (echoing ? 1 : 0) : past.size());
	}

	/** Ticks of the current move in ticks of the world. */
	private int in(int ticks) {
		return Math.round(ticks / boss.pace());
	}

	// ---- attacks ----
	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		if (age == 0) {
			remember((Move) move);
		}
		switch ((Move) move) {
			case SWEEP -> {
				if (age < 8) {
					face(10);
				}
				if (age == 8) {
					arc(level, 7.8, 66, 6, 3.6F, in(20), boss.mirrored() ? 1 : -1, medium());
				}
				if (age == 25) {
					boss.sound(ModSounds.SWIPE, 0.6F);
				}
			}
			case TOLL -> {
				if (age < 8) {
					face(9);
				}
				if (age == 8) {
					BossEffect.circle(boss, ground(ahead(6.4, 0)), 5.2F, in(22), medium());
					BossEffect.ring(boss, waveGround(ahead(6.4, 0)), 0.5F, 28, in(26), light());
				}
				if (age == 30) {
					boss.sound(ModSounds.CLOCK_CHIME, 0.7F);
				}
			}
			case HANDS -> hands(age);
			case COGS -> {
				face(4);
				for (int n = 0; n < THROWS.length; n++) {
					if (age == THROWS[n]) {
						cogs(level, n);
					}
				}
			}
			case CHIME -> {
				face(3);
				for (int n = 0; n < CHIMES.length; n++) {
					if (age == CHIMES[n] - 20) {
						BossEffect.ring(boss, waveGround(boss.position()), SPEEDS[n], 44, in(20), n == 2 ? light() : medium());
					}
					if (age == CHIMES[n]) {
						boss.sound(ModSounds.CLOCK_CHIME, 1 + 0.12F * n);
					}
				}
			}
			case SKIP -> skip(age);
			case REWIND -> {
				face(3);
				if (age == 6) {
					boss.sound(ModSounds.REWIND, 1);
				}
				if (age == 22) {
					BossEffect.ring(boss, waveGround(boss.position()), 0.5F, 26, 24, light());
				}
			}
			case TWELVE -> twelve(level, age);
			default -> { }
		}
	}

	/** The hands strike one place after another, always the same way round. Whoever has let one pass is safe behind it. */
	private void hands(int age) {
		if (age < 8) {
			face(8);
		}
		if (age == 8) {
			first = yawTo(spot()) - 66;
		}
		int step = (age - 8) / STEP;
		if (age < 8 || (age - 8) % STEP != 0 || step >= STEPS) {
			return;
		}
		for (int hand = 0; hand < 2; hand++) {
			BossEffect.line(boss, ground(boss.position()), first + step * TURN + hand * 180, hand == 0 ? 44 : 30, 3, in(26), medium());
		}
		boss.sound(ModSounds.CLOCK_TICK, step % 2 == 0 ? 1 : 0.8F);
	}

	private void cogs(ServerLevel level, int n) {
		boss.sound(ModSounds.CLOCK_STRIKE, 1.3F);
		for (LivingEntity victim : victims(level)) {
			lob(ahead(2, 0), victim.position(), 2.8F, in(28), 16, light());
			int others = 3 + n;
			double from = random().nextDouble() * Math.PI * 2;
			for (int i = 0; i < others; i++) {
				double angle = from + i * Math.PI * 2 / others;
				lob(ahead(2, 0), victim.position().add(Math.cos(angle) * 7.5, 0, Math.sin(angle) * 7.5), 2.4F, in(30), 16, light());
			}
		}
	}

	private void skip(int age) {
		if (age < 4) {
			face(10);
		}
		if (age == 4) {
			from = boss.position();
			to = inside(spot(), WALK_RADIUS);
			BossEffect.circle(boss, ground(to), 5.4F, in(34), medium());
			BossEffect.ring(boss, waveGround(to), 0.5F, 24, in(36), light());
		}
		if (age == 20) {
			boss.sound(ModSounds.REWIND, 1.5F);
		}
		// Too small to be seen on its way.
		rushing(age, 28, 32);
	}

	/** Twelve strikes: the hours light up in turn, every third strike looks for the players, and with the last one everything around it is hit. */
	private void twelve(ServerLevel level, int age) {
		if (age < 14) {
			face(5);
		}
		int strike = (age - 20) / 14;
		if (age >= 20 && (age - 20) % 14 == 0 && strike < 12) {
			boss.sound(ModSounds.CLOCK_CHIME, 0.8F + 0.03F * strike);
			if (strike == 0) {
				first = boss.getYRot();
			}
			if (strike % 3 == 2 && strike < 11) {
				for (LivingEntity victim : victims(level)) {
					BossEffect.circle(boss, ground(inside(victim.position(), CHARGE_RADIUS)), 3.2F, 26, light());
				}
			} else if (strike < 11) {
				// Even hours, then odd ones.
				for (int i = 0; i < 6; i++) {
					BossEffect.line(boss, ground(boss.position()), first + i * 60 + (strike % 3 == 0 ? 0 : 30), 44, 3.4F, 26, light());
				}
			} else {
				BossEffect.circle(boss, ground(boss.position()), 13, 36, heavy(), true);
			}
		}
		if (age == 210) {
			boss.roar(0.8F);
			BossEffect.ring(boss, waveGround(boss.position()), 0.6F, 44, 0, light());
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case TOLL -> age == 30 ? 1.6F : 0;
			case HANDS -> age >= 34 && age < 92 && (age - 34) % STEP == 0 ? 0.35F : 0;
			case CHIME -> age == CHIMES[0] || age == CHIMES[1] || age == CHIMES[2] ? 0.8F : 0;
			case SKIP -> age == 38 ? 1.8F : 0;
			case REWIND -> age == 46 ? 1 : 0;
			case TWELVE -> age == 210 ? 2.8F : age >= 20 && age < 180 && (age - 20) % 14 == 0 ? 0.6F : 0;
			default -> 0;
		};
	}
}
