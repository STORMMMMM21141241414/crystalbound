package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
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
		/** Time stands still: darts hang in the air, and all of them fly when it goes on. */
		FROZEN(150),
		/** The long hand sweeps the arena. Whoever climbs it reaches the works. */
		LONGHAND(236),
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

	static final List<Attack> ATTACKS = List.of(close(Move.SWEEP, 6, 16), close(Move.TOLL, 5, 16), from(Move.HANDS, 4, 0), from(Move.COGS, 4, 6), from(Move.CHIME, 4, 0), from(Move.SKIP, 4, 9), everywhere(Move.FROZEN, 4), everywhere(Move.LONGHAND, 3));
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

	/** When time goes on. */
	private static final int GOES_ON = 104;
	private static final double DARTS = 2.2;
	private static final int HAND_PIECES = 11;
	private final Map<LivingEntity, Integer> climbed = new HashMap<>();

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
					arc(level, 7.8, 66, 6, 3.6F, 20, boss.mirrored() ? 1 : -1, medium());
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
					BossEffect.circle(boss, ground(ahead(6.4, 0)), 5.2F, 22, medium());
					BossEffect.ring(boss, waveGround(ahead(6.4, 0)), 0.5F, 28, 26, light());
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
						BossEffect.ring(boss, waveGround(boss.position()), SPEEDS[n], 44, 20, n == 2 ? light() : medium());
					}
					if (age == CHIMES[n]) {
						boss.sound(ModSounds.CLOCK_CHIME, 1 + 0.12F * n);
					}
				}
			}
			case SKIP -> skip(age);
			case FROZEN -> frozen(level, age);
			case LONGHAND -> longHand(level, age);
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
			BossEffect.line(boss, ground(boss.position()), first + step * TURN + hand * 180, hand == 0 ? 44 : 30, 3, 26, medium());
		}
		boss.sound(ModSounds.CLOCK_TICK, step % 2 == 0 ? 1 : 0.8F);
	}

	private void frozen(ServerLevel level, int age) {
		face(3);
		if (age == 20) {
			boss.sound(ModSounds.CLOCK_STRIKE, 0.5F);
			hint(level, "horolith.frozen");
			volley(level, yawTo(spot()));
		}
		if (age == 44 && boss.enraged()) {
			boss.sound(ModSounds.CLOCK_STRIKE, 0.6F);
			volley(level, yawTo(spot()) + 90);
		}
		// Every tick of the clock is a little louder, until it runs again.
		if (age > 30 && age < GOES_ON && age % 12 == 0) {
			boss.sound(ModSounds.CLOCK_TICK, 0.6F + age / 130F);
		}
		if (age == GOES_ON) {
			boss.sound(ModSounds.CLOCK_CHIME, 1.4F);
			things(ArenaThing.Look.DART).forEach(dart -> dart.numbered(1, 0));
		}
	}

	/** A wall of darts with one gap that is not where anybody stands. */
	private void volley(ServerLevel level, float yaw) {
		Vec3 way = forward(yaw);
		Vec3 side = new Vec3(-way.z, 0, way.x);
		Vec3 middle = spot();
		int gap = (random().nextBoolean() ? 1 : -1) * (4 + random().nextInt(3));
		for (int i = -10; i <= 10; i++) {
			if (Math.abs(i - gap) <= 1) {
				continue;
			}
			Vec3 at = ground(middle).add(side.scale(i * DARTS)).subtract(way.scale(12 + random().nextInt(3))).add(0, 0.8, 0);
			java.util.Set<LivingEntity> hit = new java.util.HashSet<>();
			thing(ArenaThing.Look.DART, at, yaw, 200).size(1.4F).onTick(dart -> {
				if (dart.number == 0) {
					return;
				}
				dart.hits++;
				for (int part = 0; part < 2; part++) {
					dart.go(dart.position().add(way.scale(0.7)));
					for (LivingEntity victim : victims(level)) {
						if (dart.getBoundingBox().inflate(0.55).intersects(victim.getBoundingBox()) && hit.add(victim)) {
							boss.strike(level, victim, medium(), 0.5);
						}
					}
				}
				if (dart.hits > 26) {
					dart.vanish(level, false);
				}
			});
		}
	}

	private void longHand(ServerLevel level, int age) {
		if (age < 18) {
			// It is the middle of its own dial.
			step(home.subtract(boss.position()), Math.max(0.3, flat(home.subtract(boss.position())) / 14));
		}
		if (age == 0) {
			climbed.clear();
		}
		if (age != 20) {
			return;
		}
		hint(level, "horolith.hand");
		boss.sound(ModSounds.CLOCK_CHIME, 0.5F);
		float start = yawTo(spot()) + 140;
		float speed = boss.enraged() ? -2.3F : -1.7F;
		java.util.Map<LivingEntity, Integer> swept = new HashMap<>();
		for (int i = 0; i < HAND_PIECES; i++) {
			double far = 4.6 + i * 3.05;
			Vec3 middle = boss.position();
			ArenaThing piece = thing(ArenaThing.Look.CLOCKHAND, ground(middle.add(forward(start).scale(far))), start, 210).numbered(i, 0);
			piece.onTick(self -> {
				// Moves off slowly, so that everybody sees which way it goes.
				double turned = self.tickCount < 30 ? 0 : speed * (self.tickCount - 30);
				float yaw = (float) (start + turned);
				Vec3 at = middle.add(forward(yaw).scale(far));
				self.go(new Vec3(at.x, self.getY(), at.z));
				self.face(yaw);
				if (self.number == 5 && self.tickCount % 12 == 0) {
					self.sound(ModSounds.CLOCK_TICK, 1.5F, 0.8F);
				}
				for (LivingEntity victim : victims(level)) {
					if (self.holds(victim)) {
						// Up the hand, from the outside to the works.
						if (self.number >= 3) {
							climbed.put(victim, self.number);
						} else if (self.number == 0 && climbed.containsKey(victim) && boss.move() == Move.LONGHAND) {
							puff(level, ParticleTypes.ELECTRIC_SPARK, part("dial", 0, 0, -4), 120, 1.4, 0.5);
							hint(level, "horolith.works");
							clear(level, ArenaThing.Look.CLOCKHAND);
							chip(0.06);
							overwhelm();
							return;
						}
					} else if (self.tickCount > 30 && self.touches(victim) && victim.getY() < self.getBoundingBox().maxY - 0.35 && boss.tickCount - swept.getOrDefault(victim, -100) > 25) {
						swept.put(victim, boss.tickCount);
						boss.strike(level, victim, medium(), 0);
						if (boss.canHit(victim)) {
							Vec3 along = forward(yaw + (speed < 0 ? -90 : 90)).scale(0.9);
							victim.setDeltaMovement(along.x, 0.62, along.z);
							victim.hurtMarked = true;
						}
					}
				}
			});
		}
	}

	private void cogs(ServerLevel level, int n) {
		boss.sound(ModSounds.CLOCK_STRIKE, 1.3F);
		for (LivingEntity victim : victims(level)) {
			lob(ahead(2, 0), victim.position(), 2.8F, 28, 16, light());
			int others = 3 + n;
			double from = random().nextDouble() * Math.PI * 2;
			for (int i = 0; i < others; i++) {
				double angle = from + i * Math.PI * 2 / others;
				lob(ahead(2, 0), victim.position().add(Math.cos(angle) * 7.5, 0, Math.sin(angle) * 7.5), 2.4F, 30, 16, light());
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
			BossEffect.circle(boss, ground(to), 5.4F, 34, medium());
			BossEffect.ring(boss, waveGround(to), 0.5F, 24, 36, light());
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
