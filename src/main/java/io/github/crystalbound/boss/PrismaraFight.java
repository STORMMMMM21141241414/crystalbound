package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Nets take away the room, then the legs come. From half health its light jumps between mirrors. */
public final class PrismaraFight extends BeastFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(110),
		/** Nets that hold whoever steps on them. */
		WEB(68),
		/** Six stabs of its front legs while it walks forward. */
		STABS(66),
		/** A fan of shards. */
		FAN(54),
		LEAP(66),
		/** Runs over everybody on a thread, until somebody cuts it. */
		ROPE(170),
		/** Beams between mirrors that can be turned. */
		LIGHTNET(170),
		/** Light that jumps from mirror to mirror. */
		MIRRORS(140),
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
			return this == STABS || this == LEAP;
		}

		@Override
		public boolean airborne() {
			return this == LEAP || this == ROPE;
		}
	}

	static final List<Attack> ATTACKS = List.of(new Attack(Move.STABS, 5, 0, 16, false), everywhere(Move.LEAP, 3), from(Move.WEB, 3, 6), from(Move.FAN, 4, 6), everywhere(Move.ROPE, 4), everywhere(Move.LIGHTNET, 3));

	/** The threads she can run on, and how high they hang. */
	private static final int THREADS = 3;
	private static final double THREAD = 7.5;
	private static final int UP = 24;
	private static final int DOWN = 156;
	private static final int[] LIGHTS = {66, 104, 142};

	private final List<Vec3> ends = new ArrayList<>();
	private int thread;
	private int turned;


	private final List<Vec3> mirrors = new ArrayList<>();

	PrismaraFight(Beast boss) {
		super(boss);
	}

	@Override
	protected BossMove big() {
		return Move.MIRRORS;
	}

	@Override
	protected BossMove dazed() {
		return Move.DAZED;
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
	protected List<Attack> attacks() {
		return ATTACKS;
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.LEAP || move == Move.FAN;
	}

	@Override
	protected double stride() {
		return 1.8;
	}

	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case WEB -> {
				face(6);
				if (age == 18 || age == 30 || age == 42) {
					boss.sound(ModSounds.WEB, 1.2F);
					for (LivingEntity victim : victims(level)) {
						lob(boss.position(), victim.position(), 3, 24, 140, light());
						if (boss.enraged()) {
							lob(boss.position(), around(victim.position(), 6, 10), 3, 26, 140, light());
						}
					}
				}
			}
			case STABS -> stabs(age);
			case FAN -> {
				if (age < 14) {
					face(12);
				}
				if (age == 26 || age == 38 && boss.enraged()) {
					boss.sound(ModSounds.CRYSTAL_STRIKE, 1.4F);
					shoot(0.75F, medium());
				}
				if (age == 14 || age == 26 && boss.enraged()) {
					boss.sound(ModSounds.CRYSTAL_WARNING, 0.8F);
					// Gaps wide enough to stand in, and the second fan flies through those of the first one.
					lanes(boss.position().add(0, 1.4, 0).add(forward(boss.getYRot()).scale(2.5)), age == 14 ? 7 : 6, 16, 12);
				}
			}
			case ROPE -> rope(level, age);
			case LIGHTNET -> lightnet(level, age);
			case LEAP -> leap(age);
			case MIRRORS -> mirrors(age);
			default -> { }
		}
	}

	private void stabs(int age) {
		if (age < 2) {
			face(20);
		}
		if (age == 2) {
			from = boss.position();
			boss.sound(ModSounds.PRISMARA_HURT, 0.7F);
		}
		int stab = (age - 2) / 6;
		if (age >= 2 && (age - 2) % 6 == 0 && stab < 6) {
			Vec3 way = forward(boss.getYRot());
			double side = stab % 2 == 0 ? 1.2 : -1.2;
			Vec3 spot = from.add(way.scale(4.4 + stab * 2.1)).add(-way.z * side, 0, way.x * side);
			BossEffect.circle(boss, ground(spot), 2.3F, 16, medium());
		}
		if (age > 16 && age < 48 && flat(boss.position().subtract(home)) < WALK_RADIUS + 4) {
			step(forward(boss.getYRot()), 0.33);
		}
	}

	private void leap(int age) {
		if (age == 3) {
			from = boss.position();
			to = inside(spot(), WALK_RADIUS);
			BossEffect.circle(boss, ground(to), 4.6F, 33, medium());
		}
		if (age > 3 && age < 16 && flat(to.subtract(from)) > 1) {
			turn(yaw(to.subtract(from)), 20);
		}
		if (age == 17) {
			boss.sound(ModSounds.WEB, 0.7F);
		}
		jumping(age, 16, 36, 7);
		if (age == 36) {
			BossEffect.ring(boss, waveGround(boss.position()), 0.6F, 18, 0, light());
		}
	}

	// ---- threads ----
	private void rope(ServerLevel level, int age) {
		if (age == 2) {
			ends.clear();
			clear(level, ArenaThing.Look.KNOT);
			thread = random().nextInt(THREADS);
			double turn = random().nextDouble() * Math.PI;
			for (int i = 0; i < THREADS * 2; i++) {
				// Three threads that cross, each from one end to the other.
				double angle = turn + (i / 2) * Math.PI / THREADS + (i % 2) * Math.PI;
				Vec3 at = ground(home.add(Math.cos(angle) * 21, 0, Math.sin(angle) * 21));
				ends.add(at);
				int number = i / 2;
				ArenaThing knot = thing(ArenaThing.Look.KNOT, at, 0, DOWN).numbered(number, 2);
				knot.onHit((player, source, damage) -> cut(level, knot, player));
			}
			hint(level, "prismara.rope");
			boss.sound(ModSounds.WEB, 0.8F);
		}
		if (ends.isEmpty()) {
			return;
		}
		Vec3 a = ends.get(thread * 2);
		Vec3 b = ends.get(thread * 2 + 1);
		if (age % 3 == 0 && age < DOWN) {
			for (int n = 0; n < THREADS; n++) {
				strand(level, ends.get(n * 2), ends.get(n * 2 + 1), n == thread);
			}
		}
		altitude = age < 10 ? 0 : age < UP ? THREAD * smooth((age - 10) / (double) (UP - 10)) : age < DOWN ? THREAD : THREAD * (1 - smooth((age - DOWN) / 10.0));
		if (age >= UP && age < DOWN) {
			// Runs to and fro. Whoever watches sees which thread shakes.
			double way = (age - UP) / 44.0;
			double t = way % 2 < 1 ? way % 1 : 1 - way % 1;
			Vec3 at = a.lerp(b, 0.08 + 0.84 * t);
			Vec3 old = boss.position();
			Vec3 step = at.subtract(old).multiply(1, 0, 1);
			Vec3 next = step.length() > 1.2 ? old.add(step.normalize().scale(1.2)) : new Vec3(at.x, old.y, at.z);
			boss.setPos(next.x, boss.getY(), next.z);
			turn(yaw(way % 2 < 1 ? b.subtract(a) : a.subtract(b)), 25);
			if (age % (boss.enraged() ? 14 : 20) == 0) {
				for (LivingEntity victim : victims(level)) {
					BossEffect.circle(boss, ground(victim.position()), 2.6F, 20, medium()).tell(Tell.SOUND);
				}
				BossEffect.circle(boss, ground(boss.position()), 3.4F, 16, medium()).tell(Tell.LIGHT);
				boss.sound(ModSounds.CRYSTAL_WARNING, 1.2F);
			}
		}
	}

	private void strand(ServerLevel level, Vec3 a, Vec3 b, boolean hers) {
		for (int i = 0; i <= 30; i++) {
			Vec3 at = a.add(0, 2.4, 0).lerp(b.add(0, 2.4, 0), i / 30.0).add(0, (THREAD - 2.4) * Math.min(1, Math.min(i, 30 - i) / 4.0), 0);
			double shake = hers ? Math.sin(boss.tickCount * 1.3 + i) * 0.25 : 0;
			level.sendParticles(hers ? ParticleTypes.END_ROD : ParticleTypes.WHITE_ASH, true, true, at.x, at.y + shake, at.z, 1, 0.02, 0.02, 0.02, 0);
		}
	}

	private boolean cut(ServerLevel level, ArenaThing knot, LivingEntity by) {
		knot.sound(SoundEvents.WOOL_BREAK, 1.5F, 1.3F);
		if (--knot.hits > 0) {
			return true;
		}
		int number = knot.number;
		things(ArenaThing.Look.KNOT).stream().filter(other -> other.number == number).forEach(other -> other.vanish(level, true));
		if (number == thread && altitude > 3) {
			hint(level, "prismara.cut");
			BossEffect.ring(boss, waveGround(boss.position()), 0.6F, 14, 8, 0);
			chip(0.05);
			overwhelm();
		} else {
			// It snaps back.
			BossEffect.circle(boss, ground(by.position()), 3, 14, medium()).tell(Tell.SOUND);
		}
		return true;
	}

	// ---- the net of light ----
	private void lightnet(ServerLevel level, int age) {
		face(3);
		if (age == 14) {
			turned = 0;
			clear(level, ArenaThing.Look.MIRROR);
			double turn = random().nextDouble() * Math.PI * 2;
			for (int i = 0; i < 5; i++) {
				double angle = turn + i * Math.PI * 2 / 5;
				Vec3 at = ground(home.add(Math.cos(angle) * 16, 0, Math.sin(angle) * 16));
				ArenaThing mirror = thing(ArenaThing.Look.MIRROR, at, yaw(home.subtract(at)), 152).numbered(i, 0);
				mirror.onHit((player, source, damage) -> {
					if (mirror.mood() == 1) {
						return false;
					}
					mirror.mood(1);
					mirror.face(yawTo(mirror.position()) + 180);
					mirror.sound(SoundEvents.AMETHYST_BLOCK_CHIME, 2, 1.4F);
					if (boss.enraged()) {
						after(70, () -> mirror.mood(0));
					}
					return true;
				});
			}
			hint(level, "prismara.net");
			boss.sound(ModSounds.CRYSTAL_STRIKE, 0.7F);
		}
		List<ArenaThing> mirrors = things(ArenaThing.Look.MIRROR);
		for (int light : LIGHTS) {
			if (age == light - 22) {
				for (ArenaThing mirror : mirrors) {
					if (mirror.mood() == 0) {
						Vec3 at = mirror.position();
						Vec3 next = home.add(at.subtract(home).yRot((float) Math.toRadians(144)));
						BossEffect.line(boss, ground(at), yaw(next.subtract(at)), (float) flat(next.subtract(at)), 1.9F, 22, medium()).tell(Tell.LIGHT);
						// The last one always goes through whoever she fights.
						if (light == LIGHTS[2] || mirror.number % 2 == 0) {
							Vec3 through = spot().subtract(at).multiply(1, 0, 1);
							BossEffect.line(boss, ground(at), yaw(through), (float) Math.min(40, through.length() + 10), 1.9F, 22, medium()).tell(Tell.LIGHT);
						}
					}
				}
			}
			if (age == light) {
				boss.sound(ModSounds.CRYSTAL_STRIKE, 1.2F);
				for (ArenaThing mirror : mirrors) {
					if (mirror.mood() == 1) {
						mirror.face(yaw(boss.position().subtract(mirror.position())));
						Vec3 a = mirror.position().add(0, 2.4, 0);
						Vec3 b = boss.position().add(0, 2.6, 0);
						for (int i = 0; i < 26; i++) {
							puff(level, ParticleTypes.END_ROD, a.lerp(b, i / 26.0), 2, 0.06, 0);
						}
						chip(0.015);
						turned++;
					}
				}
				if (turned >= 3) {
					turned = 0;
					hint(level, "prismara.turned");
					overwhelm();
					return;
				}
			}
		}
	}

	private void mirrors(int age) {
		face(2);
		if (age == 22) {
			mirrors.clear();
			double turn = random().nextDouble() * Math.PI * 2;
			for (int i = 0; i < 5; i++) {
				double angle = turn + i * Math.PI * 2 / 5;
				Vec3 spot = ground(inside(home.add(Math.cos(angle) * 19, 0, Math.sin(angle) * 19), WALK_RADIUS));
				mirrors.add(spot);
				BossEffect.prop(boss, spot, 0, 104);
			}
			boss.sound(ModSounds.CRYSTAL_STRIKE, 0.7F);
		}
		if (age < 34 || age > 100 || (age - 34) % 16 != 0) {
			return;
		}
		// From the boss to a mirror, on through its target and then to two more.
		List<Vec3> way = new ArrayList<>(mirrors);
		Collections.shuffle(way, new Random(random().nextLong()));
		Vec3 last = boss.position();
		for (int i = 0; i < 4; i++) {
			Vec3 next = way.get(i);
			ray(last, next);
			last = next;
		}
		Vec3 through = spot().subtract(last).multiply(1, 0, 1);
		if (through.lengthSqr() > 1) {
			ray(last, last.add(through.normalize().scale(Math.min(40, through.length() + 12))));
		}
	}

	private void ray(Vec3 a, Vec3 b) {
		BossEffect.line(boss, ground(a), yaw(b.subtract(a)), (float) flat(b.subtract(a)), 1.8F, 20, medium());
	}
}
