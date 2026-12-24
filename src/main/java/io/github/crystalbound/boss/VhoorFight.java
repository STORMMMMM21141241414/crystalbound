package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Nothing it does makes a sound. Only dust on the ground shows where its hands come down.
 * From half health it cannot be seen between its attacks, but its steps still raise dust.
 */
public final class VhoorFight extends StoryFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(160), ROAR(60), DEATH(110),
		/** Its highest hands meet in front of it, twice. */
		CLAP(76),
		/** One hand after the other comes down on somebody. */
		REACH(106),
		/** All arms of one side sweep over the ground, then those of the other. */
		RAKE(84),
		/** Hands all around somebody, then one in the middle. */
		CAGE(96),
		/** Is gone and stands behind somebody. */
		VANISH(92),
		/** A cry that nobody hears. */
		CRY(96),
		/** A hand hangs over whoever is loudest, and falls. */
		LOUD(196),
		/** Hands search the ground for everything that moves. */
		BREATH(200),
		/** The ground of the whole arena belongs to its hands. */
		SILENCE(220),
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
			return this == CLAP || this == RAKE;
		}
	}

	private static final List<Attack> ATTACKS = List.of(close(Move.CLAP, 6, 14), from(Move.REACH, 5, 0), close(Move.RAKE, 5, 15), everywhere(Move.CAGE, 4), everywhere(Move.VANISH, 4), everywhere(Move.CRY, 4), everywhere(Move.LOUD, 5), everywhere(Move.BREATH, 4));

	/** {@link Boss#form()} while nobody sees it. */
	public static final int HIDDEN = 1;
	/** Ticks between two of its hands in {@link Move#REACH}, and when the first one comes down. */
	private static final int HAND = 9;
	private static final int FIRST = 26;

	private static final List<String> LIMBS = List.of("hips", "leg_r", "leg_r_shin", "leg_r_foot", "leg_l", "leg_l_shin", "leg_l_foot", "waist", "chest", "head", "mask_r", "mask_l",
			"limb0_r", "limb1_r", "limb2_r", "limb3_r", "limb4_r", "limb3_r_fore", "limb4_r_fore", "limb0_l", "limb1_l", "limb2_l", "limb3_l", "limb4_l", "limb3_l_fore", "limb4_l_fore");

	private static final int[] FALLS = {74, 124, 174};
	/** How loud somebody may be. */
	private static final double QUIET = 0.35;

	private Vec3 way = Vec3.ZERO;
	private final Map<LivingEntity, Vec3> before = new HashMap<>();
	private final Map<LivingEntity, Double> noise = new HashMap<>();
	/** Shots in the air, and where they were last. */
	private final Map<Projectile, Vec3> shots = new HashMap<>();
	private Vec3 lure;
	private double lureNoise;
	private int fooled;
	private int passed;

	VhoorFight(Beast boss) {
		super(boss);
	}

	@Override
	protected List<String> limbs() {
		return LIMBS;
	}

	@Override
	protected List<Attack> attacks() {
		return varied(ATTACKS);
	}

	@Override
	protected BossMove big() {
		return Move.SILENCE;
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
		return 12;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.21 : 0.16;
	}

	@Override
	protected double stride() {
		return 4.8;
	}

	// ---- seen and not seen ----
	@Override
	protected void always(ServerLevel level) {
		// Nothing of it is heard, not even its steps.
		boss.setSilent(true);
		listen(level);
		int age = (int) boss.moveTime(0);
		boolean between = boss.enraged() && boss.move() == Move.IDLE && age > 6;
		boolean gone = boss.move() == Move.VANISH && age > 20 && age < 54;
		hide(level, between || gone);
		if (boss.form() == HIDDEN && boss.tickCount % 7 == 0) {
			Vec3 side = forward(boss.getYRot() + 90).scale(boss.tickCount / 7 % 2 == 0 ? 0.8 : -0.8);
			puff(level, boss.position().add(side), 14, 0.35);
		}
	}

	private void hide(ServerLevel level, boolean hidden) {
		if (hidden == (boss.form() == HIDDEN)) {
			return;
		}
		boss.setForm(hidden ? HIDDEN : 0);
		level.sendParticles(ParticleTypes.WHITE_ASH, true, true, boss.getX(), boss.getY() + 6, boss.getZ(), 220, 2, 4, 2, 0.02);
		puff(level, boss.position(), 40, 1.6);
	}

	private static void puff(ServerLevel level, Vec3 at, int count, double wide) {
		level.sendParticles(ParticleTypes.DUST_PLUME, true, true, at.x, at.y + 0.15, at.z, count, wide, 0.05, wide, 0.02);
	}

	// ---- it hears you ----
	/** Steps, blows and shots that hit something. */
	private void listen(ServerLevel level) {
		for (LivingEntity victim : victims(level)) {
			Vec3 last = before.put(victim, victim.position());
			double way = last == null ? 0 : flat(victim.position().subtract(last));
			double now = victim.isCrouching() ? 0 : way > 0.23 ? 0.3 : way > 0.05 ? 0.14 : 0;
			if (victim.swinging) {
				now += 0.12;
			}
			noise.merge(victim, now, (a, b) -> Math.min(3, a * 0.93 + b));
		}
		lureNoise *= 0.97;
		for (Projectile shot : level.getEntitiesOfClass(Projectile.class, new AABB(home, home).inflate(50, 40, 50), shot -> !(shot.getOwner() instanceof Boss))) {
			Vec3 last = shots.put(shot, shot.position());
			if (last != null && last.distanceToSqr(shot.position()) < 1.0E-4 && shot.tickCount < 200 && !shot.entityTags().contains("crystalbound.heard")) {
				shot.addTag("crystalbound.heard");
				heard(shot.position());
			}
		}
		shots.entrySet().removeIf(entry -> {
			if (entry.getKey().isRemoved()) {
				if (!entry.getKey().entityTags().contains("crystalbound.heard")) {
					heard(entry.getValue());
				}
				return true;
			}
			return false;
		});
	}

	private void heard(Vec3 at) {
		if (flat(at.subtract(home)) < 45) {
			lure = ground(inside(at, CHARGE_RADIUS));
			lureNoise = 4;
		}
	}

	/** How loud a player is right now. */
	public double noise(LivingEntity victim) {
		return noise.getOrDefault(victim, 0.0);
	}

	private Vec3 loudest(ServerLevel level) {
		LivingEntity loud = victims(level).stream().max(Comparator.comparingDouble(this::noise)).orElse(null);
		if (lureNoise > 0.5 && (loud == null || lureNoise > noise(loud))) {
			return lure;
		}
		return loud != null && noise(loud) > QUIET ? loud.position() : null;
	}

	/** Where the hand gropes as long as it hears nothing: beside everybody. */
	private Vec3 astray() {
		double angle = random().nextDouble() * Math.PI * 2;
		Vec3 at = inside(spot().add(Math.cos(angle) * 13, 0, Math.sin(angle) * 13), CHARGE_RADIUS);
		return ground(flat(at.subtract(spot())) < 9 ? home : at);
	}

	private void loud(ServerLevel level, int age) {
		face(2);
		if (age == 0) {
			noise.clear();
			lureNoise = 0;
			fooled = 0;
			way = astray();
		}
		if (age == 14) {
			hint(level, "vhoor.loud");
			thing(ArenaThing.Look.PALM, way.add(0, 11, 0), 0, 176).size(2.6F).onTick(hand -> {
				// Hangs over the loudest place, and shakes before it falls.
				double low = hand.hits > 0 ? 0.4 : 9;
				Vec3 goal = way.add(0, low, 0);
				Vec3 step = goal.subtract(hand.position());
				double speed = hand.hits > 0 ? 2.6 : 0.55;
				hand.go(hand.position().add(step.length() < speed ? step : step.normalize().scale(speed)));
				hand.hits = Math.max(0, hand.hits - 1);
				if (hand.tickCount % 3 == 0) {
					puff(level, way, 6, 1.6);
				}
			});
		}
		for (int fall : FALLS) {
			if (age > fall - 46 && age < fall - 6) {
				Vec3 at = loudest(level);
				if (at != null) {
					way = ground(inside(at, CHARGE_RADIUS));
				}
			}
			if (age == fall - 5) {
				things(ArenaThing.Look.PALM).forEach(hand -> hand.numbered(0, 12));
			}
			if (age == fall) {
				Vec3 at = loudest(level);
				if (at != null && flat(at.subtract(way)) < 7) {
					// Who still makes noise does not get away.
					way = ground(inside(at, CHARGE_RADIUS));
				}
				boss.sound(ModSounds.SHOCKWAVE, 0.6F);
				puff(level, way, 160, 3);
				boolean caught = false;
				for (LivingEntity victim : victims(level)) {
					if (flat(victim.position().subtract(way)) < 4.4) {
						caught |= boss.strike(level, victim, heavy(), 0.8, true);
					}
				}
				boolean lured = lureNoise > 0.5 && lure != null && flat(lure.subtract(way)) < 2;
				if (!caught && (lured || at == null)) {
					fooled++;
				}
				lureNoise = 0;
				// It has forgotten where that was.
				way = astray();
				if (fooled == FALLS.length) {
					hint(level, "vhoor.fooled");
					chip(0.04);
					overwhelm();
				}
			}
		}
	}

	private void breath(ServerLevel level, int age) {
		face(2);
		if (age == 14) {
			hint(level, "vhoor.breath");
			passed = 0;
			int hands = boss.enraged() ? 5 : 3;
			double first = random().nextDouble() * Math.PI * 2;
			for (int i = 0; i < hands; i++) {
				double angle = first + i * Math.PI * 2 / hands;
				hand(level, ground(inside(spot().add(Math.cos(angle) * 17, 0, Math.sin(angle) * 17), CHARGE_RADIUS)), hands);
			}
		}
	}

	/** Feels its way to somebody. Whoever does not move while it lies on them is not found. */
	private void hand(ServerLevel level, Vec3 at, int hands) {
		// hits: ticks it has lain on somebody. number: 1 once it goes away again.
		thing(ArenaThing.Look.PALM, at, 0, 182).onTick(hand -> {
			LivingEntity near = victims(level).stream().min(Comparator.comparingDouble(hand::distanceToSqr)).orElse(null);
			if (near == null || boss.move() != Move.BREATH) {
				hand.vanish(level, false);
				return;
			}
			Vec3 out = near.position().subtract(hand.position()).multiply(1, 0, 1);
			if (hand.tickCount % 6 == 0) {
				puff(level, hand.position(), 8, 0.7);
			}
			if (hand.number == 1) {
				hand.go(ground(hand.position().subtract(out.normalize().scale(0.3))));
				if (out.length() > 14) {
					hand.vanish(level, false);
				}
				return;
			}
			if (out.length() > 1.6) {
				hand.face(yaw(out));
				hand.go(ground(hand.position().add(out.normalize().scale(boss.enraged() ? 0.21 : 0.16))));
			}
			if (out.length() < 2.6) {
				hand.hits++;
				if (noise(near) > QUIET) {
					puff(level, hand.position(), 60, 1);
					hand.sound(ModSounds.SHOCKWAVE, 1.4F, 0.8F);
					boss.strike(level, near, medium(), 0, true);
					near.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 2, false, false));
					noise.put(near, 0.0);
					hand.numbered(1, 0);
				} else if (hand.hits > 34) {
					hand.numbered(1, 0);
					if (++passed == hands) {
						hint(level, "vhoor.passed");
						chip(0.04);
						overwhelm();
					}
				}
			}
		});
	}

	// ---- attacks ----
	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		boolean enraged = boss.enraged();
		switch ((Move) move) {
			case CLAP -> {
				if (age < 10 || age > 28 && age < 34) {
					face(7);
				}
				if (age == 8 || age == 34) {
					Vec3 at = ground(ahead(8, 0));
					BossEffect.circle(boss, at, 5.5F, 18, medium());
					if (enraged) {
						for (int side = -1; side <= 1; side += 2) {
							BossEffect.line(boss, at, boss.getYRot() + side * 90, 16, 3.4F, 18, light());
						}
					}
				}
			}
			case REACH -> {
				face(4);
				int hand = age - FIRST + 18;
				if (hand >= 0 && hand % HAND == 0 && hand / HAND < 6) {
					for (LivingEntity victim : victims(level)) {
						BossEffect.circle(boss, ground(inside(victim.position(), CHARGE_RADIUS)), 3, 18, light());
						if (enraged) {
							BossEffect.circle(boss, ground(inside(around(victim.position(), 6, 9), CHARGE_RADIUS)), 3, 18, light());
						}
					}
				}
			}
			case RAKE -> {
				if (age < 12 || age > 30 && age < 38) {
					face(7);
				}
				if (age == 11 || age == 38) {
					// Five stripes, one for each arm.
					for (int i = 0; i < 5; i++) {
						BossEffect.line(boss, ground(boss.position()), boss.getYRot() + (i - 2) * 22 + (age == 11 ? 0 : 11), 17, 3, 17, light());
					}
				}
			}
			case CAGE -> {
				face(4);
				if (age == 8) {
					way = ground(inside(spot(), WALK_RADIUS));
					for (int i = 0; i < 8; i++) {
						double angle = i * Math.PI / 4;
						BossEffect.circle(boss, way.add(Math.cos(angle) * 8.5, 0, Math.sin(angle) * 8.5), 2.6F, 22, light());
					}
				}
				if (age == 34) {
					BossEffect.circle(boss, way, 6, 28, heavy());
				}
			}
			case VANISH -> {
				if (age < 14) {
					face(4);
				}
				if (age == 26) {
					// Behind somebody, seen from where it was.
					Vec3 from = spot().subtract(boss.position()).multiply(1, 0, 1);
					way = ground(inside(spot().add((from.lengthSqr() < 0.1 ? forward(boss.getYRot()) : from.normalize()).scale(8)), WALK_RADIUS));
				}
				if (age > 26 && age <= 50) {
					Vec3 left = way.subtract(boss.position()).multiply(1, 0, 1);
					if (left.length() > 0.3) {
						step(left, Math.min(1.1, left.length() / Math.max(1, 51 - age)));
					}
					face(20);
				}
				if (age == 38) {
					BossEffect.circle(boss, way, 5, 18, light());
				}
				if (age == 44) {
					arc(level, 8.5, 40, 3, 4, 19, 0, medium());
				}
			}
			case CRY -> {
				face(3);
				if (age == 4 || age == 22 || age == 40) {
					BossEffect.wave(boss, waveGround(boss.position()), enraged ? 0.65F : 0.55F, 44, 16, light());
				}
			}
			case LOUD -> loud(level, age);
			case BREATH -> breath(level, age);
			case SILENCE -> silence(level, age);
			default -> { }
		}
	}

	private void silence(ServerLevel level, int age) {
		face(2);
		// Stripes across the whole arena. What was safe is not safe the next time.
		if (age >= 8 && age <= 128 && (age - 8) % 24 == 0) {
			int beat = (age - 8) / 24;
			float yaw = beat % 2 == 0 ? 0 : 90;
			Vec3 along = forward(yaw);
			Vec3 across = forward(yaw + 90);
			double shift = beat / 2 % 2 == 0 ? 0 : 5.5;
			for (int i = -4; i <= 4; i++) {
				double off = i * 11 + shift;
				double half = Math.sqrt(Math.max(0, 44 * 44 - off * off));
				if (half > 6) {
					BossEffect.line(boss, ground(home.add(across.scale(off)).subtract(along.scale(half))), yaw, (float) half * 2, 5.2F, 22, light());
				}
			}
			if (boss.enraged()) {
				for (LivingEntity victim : victims(level)) {
					BossEffect.circle(boss, ground(inside(victim.position(), CHARGE_RADIUS)), 2, 22, light());
				}
			}
		}
		if (age == 144) {
			BossEffect.circle(boss, ground(boss.position()), 15, 36, heavy(), true);
			BossEffect.wave(boss, waveGround(boss.position()), 0.6F, 44, 36, medium());
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case CLAP -> age == 26 || age == 52 ? 1.3F : 0;
			case REACH -> age >= FIRST && (age - FIRST) % HAND == 0 && age < FIRST + 6 * HAND ? 0.6F : 0;
			case RAKE -> age == 28 || age == 55 ? 0.9F : 0;
			case CAGE -> age == 30 ? 0.8F : age == 62 ? 2 : 0;
			case VANISH -> age == 63 ? 1.5F : 0;
			case CRY -> age == 20 || age == 38 || age == 56 ? 1.2F : 0;
			case SILENCE -> age == 180 ? 2.6F : age >= 30 && age <= 150 && (age - 30) % 24 == 0 ? 0.9F : 0;
			default -> 0;
		};
	}
}
