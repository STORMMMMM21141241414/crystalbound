package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * A star that fell. It comes down where the marks are, calls others down in rings and pulls everybody in before it bursts.
 * From half health its arena lies in the dark (see Blackness on the client), and only marks and stars shine.
 */
public final class OrrevaneFight extends StoryFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(160), ROAR(60), DEATH(110),
		/** Its lower arms strike the ground in front of it, twice. */
		SMASH(72),
		/** Turns like a wheel while its light runs over the ground. */
		WHEEL(110),
		/** Rays of light out of its core. */
		LANCES(92),
		/** Rises and comes down as a comet, twice. */
		DIVE(142),
		/** Stars fall in rings. */
		STARS(112),
		/** Pulls everybody in, and then it bursts. */
		PULL(122),
		/** Broken pieces circle around it, higher and higher up to its core. */
		ORBIT(260),
		/** Pulls everything in. Only behind a cooled star somebody survives the burst. */
		COLLAPSE(170),
		/** Every star there is, and then its own fire. */
		ZENITH(250),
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
			return this == SMASH;
		}
	}

	private static final List<Attack> ATTACKS = List.of(close(Move.SMASH, 6, 14), close(Move.WHEEL, 4, 18), from(Move.LANCES, 5, 8), everywhere(Move.DIVE, 5), everywhere(Move.STARS, 4), everywhere(Move.PULL, 4), everywhere(Move.ORBIT, 4), everywhere(Move.COLLAPSE, 4));
	private static final List<String> LIMBS = List.of("core", "head", "head_fore", "root", "root_fore", "root_foot",
			"ray0_r", "ray1_r", "ray2_r", "ray0_r_fore", "ray1_r_fore", "ray2_r_fore", "ray0_l", "ray1_l", "ray2_l", "ray0_l_fore", "ray1_l_fore", "ray2_l_fore");

	/** When it leaves the ground and when it is back, for each dive. */
	private static final int[][] DIVES = {{16, 50}, {60, 94}};
	private static final int BURST = 84;
	private static final double HEIGHT = 16;
	private static final int[] QUAKES = {70, 122, 174, 226};
	private static final int PIECES = 10;
	private static final int CRUSHED = 142;

	private Vec3 from = Vec3.ZERO;
	private Vec3 to = Vec3.ZERO;

	OrrevaneFight(Beast boss) {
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
		return Move.ZENITH;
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
		return boss.enraged() ? 0.2 : 0.15;
	}

	/** It floats. */
	@Override
	protected double stride() {
		return 0;
	}

	@Override
	protected void always(ServerLevel level) {
		if (boss.tickCount % 3 == 0 && boss.move() != Move.DEATH && boss.move() != Move.AWAKEN) {
			Vec3 at = part("core", 0, 0, 0);
			level.sendParticles(ParticleTypes.FLAME, at.x, at.y, at.z, 3, 1.8, 1.8, 1.8, 0.03);
		}
	}

	/** Falls out of the sky onto a mark. */
	private void star(Vec3 goal, float radius, int flight, float damage) {
		Vec3 ground = ground(inside(goal, CHARGE_RADIUS));
		BossEffect.spit(boss, ground.add(random().nextDouble() * 12 - 6, 32, random().nextDouble() * 12 - 6), ground, radius, flight, 0, damage);
	}

	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		boolean enraged = boss.enraged();
		switch ((Move) move) {
			case SMASH -> {
				if (age < 8 || age > 28 && age < 32) {
					face(7);
				}
				if (age == 8 || age == 32) {
					BossEffect.circle(boss, ground(ahead(7, 0)), 5.5F, 18, medium() * 0.9F);
					if (enraged || age == 32) {
						BossEffect.ring(boss, waveGround(ahead(7, 0)), 0.55F, 26, 18, light());
					}
				}
			}
			case WHEEL -> {
				if (age < 8) {
					face(6);
				}
				if (age >= 8 && age <= 72 && (age - 8) % 16 == 0) {
					int beat = (age - 8) / 16;
					int rays = enraged ? 8 : 6;
					for (int i = 0; i < rays; i++) {
						BossEffect.line(boss, ground(boss.position()), boss.getYRot() + i * 360F / rays + beat * 180F / rays * 0.7F, 34, 3, 18, light());
					}
				}
			}
			case LANCES -> {
				face(5);
				if (age == 4 || age == 22 || age == 40) {
					int count = age == 40 || enraged ? 5 : 3;
					for (int i = 0; i < count; i++) {
						BossEffect.line(boss, ground(boss.position()), yawTo(spot()) + (i - (count - 1) / 2F) * (age == 22 ? 24 : 17), 42, 2.8F, 20, light() * 1.2F);
					}
				}
				if (age == 24 || age == 42 || age == 60) {
					boss.sound(ModSounds.STAR_LANCE, 1);
				}
			}
			case DIVE -> dive(level, age);
			case STARS -> {
				face(4);
				if (age >= 16 && age <= 76 && (age - 16) % 20 == 0) {
					int beat = (age - 16) / 20;
					// Around somebody, further in each time, and one in the middle at the end.
					Vec3 middle = spot();
					double far = 11 - beat * 2.5;
					int count = 9 - beat;
					for (int i = 0; i < count; i++) {
						double angle = Math.PI * 2 * i / count + beat * 0.5;
						star(middle.add(Math.cos(angle) * far, 0, Math.sin(angle) * far), 2.5F, 26, light() * 0.8F);
					}
					star(middle, 2.6F, 26, light() * 0.8F);
					if (enraged) {
						double angle = random().nextDouble() * Math.PI;
						for (int i = 0; i < 6; i++) {
							star(home.add(Math.cos(angle + i * Math.PI / 3) * 24, 0, Math.sin(angle + i * Math.PI / 3) * 24), 3, 26, light() * 0.8F);
						}
					}
				}
			}
			case PULL -> pull(level, age);
			case ORBIT -> orbit(level, age);
			case COLLAPSE -> collapse(level, age);
			case ZENITH -> zenith(level, age);
			default -> { }
		}
	}

	// ---- gravity ----
	/** Whoever fights from above hits harder. */
	@Override
	protected double damageFactor(DamageSource source) {
		return source.getEntity() instanceof ServerPlayer player && player.getY() > boss.getY() + 4 ? 1.5 : 1;
	}

	private void orbit(ServerLevel level, int age) {
		if (age == 18) {
			hint(level, "orrevane.orbit");
			boss.sound(ModSounds.STAR_PULL, 1.4F);
			clear(level, ArenaThing.Look.SHARD);
			double angle = Math.toRadians(yawTo(spot())) + 0.8;
			for (int i = 0; i < PIECES; i++) {
				double far = 14.5 - i * 1.0;
				double high = 0.15 + i * 0.95;
				double start = angle;
				angle += 4.1 / far;
				thing(ArenaThing.Look.SHARD, boss.position().add(-Math.sin(start) * far, -1.5, Math.cos(start) * far), 0, 236).numbered(i, 0).onTick(shard -> {
					double turn = start + Math.max(0, shard.tickCount - 24) * (boss.enraged() ? 0.022 : 0.014);
					double up = Math.min(1, shard.tickCount / 24.0);
					Vec3 middle = ground(boss.position());
					shard.go(middle.add(-Math.sin(turn) * far, high * up - 0.9 * (1 - up), Math.cos(turn) * far));
					if (shard.number == PIECES - 1 && boss.move() == Move.ORBIT && victims(level).stream().anyMatch(shard::holds)) {
						Vec3 core = part("core", 0, 0, 0);
						puff(level, ParticleTypes.END_ROD, core, 120, 1, 0.4);
						hint(level, "orrevane.core");
						for (LivingEntity victim : victims(level)) {
							victim.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0, false, false));
						}
						clear(level, ArenaThing.Look.SHARD);
						chip(0.06);
						overwhelm();
					}
				});
			}
		}
		// The ground is no place to stay.
		for (int quake : QUAKES) {
			if (age > quake - 24 && age < quake && age % 2 == 0) {
				for (int i = 0; i < 12; i++) {
					Vec3 at = around(boss.position(), 4, 30);
					level.sendParticles(ParticleTypes.END_ROD, true, true, at.x, at.y + 0.2, at.z, 0, 0, 1, 0, 0.12);
				}
			}
			if (age == quake) {
				boss.sound(ModSounds.STAR_BURST, 1.5F);
				for (LivingEntity victim : victims(level)) {
					if (victim.onGround() && things(ArenaThing.Look.SHARD).stream().noneMatch(shard -> shard.holds(victim)) && victim.getY() < boss.getY() + 0.9) {
						boss.strike(level, victim, light(), 0);
						if (boss.canHit(victim)) {
							victim.setDeltaMovement(0, 0.75, 0);
							victim.hurtMarked = true;
						}
					}
				}
			}
		}
		if (age == 252) {
			for (LivingEntity victim : victims(level)) {
				victim.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 60, 0, false, false));
			}
		}
	}

	private void collapse(ServerLevel level, int age) {
		face(2);
		if (age == 10) {
			hint(level, "orrevane.collapse");
			int stars = boss.enraged() ? 1 : 2;
			double first = Math.toRadians(yawTo(spot())) + (random().nextBoolean() ? 0.9 : -0.9);
			for (int i = 0; i < stars; i++) {
				double angle = first + i * Math.PI;
				Vec3 at = ground(inside(boss.position().add(-Math.sin(angle) * 13, 0, Math.cos(angle) * 13), CHARGE_RADIUS));
				// Falls, burns, and is only a stone in the end.
				thing(ArenaThing.Look.STAR, at.add(0, 34, 0), random().nextInt(360), 150).onTick(star -> {
					if (star.getY() > at.y) {
						star.go(new Vec3(at.x, Math.max(at.y, star.getY() - 1.5), at.z));
						puff(level, ParticleTypes.FLAME, star.position().add(0, 2, 0), 8, 1, 0.05);
						if (star.getY() <= at.y) {
							star.sound(ModSounds.STAR_BURST, 1.6F, 1.4F);
							puff(level, ParticleTypes.LAVA, at.add(0, 1, 0), 40, 1.6, 0.2);
							for (LivingEntity victim : victims(level)) {
								if (flat(victim.position().subtract(at)) < 3.4) {
									boss.strike(level, victim, light(), 1.6);
								}
							}
						}
					} else if (star.tickCount == 56) {
						star.mood(1);
						star.sound(SoundEvents.FIRE_EXTINGUISH, 1.6F, 0.7F);
						puff(level, ParticleTypes.LARGE_SMOKE, at.add(0, 2.4, 0), 60, 1.6, 0.03);
					}
				});
			}
		}
		if (age == 40) {
			boss.sound(ModSounds.STAR_PULL, 0.7F);
		}
		if (age > 44 && age < CRUSHED) {
			for (LivingEntity victim : victims(level)) {
				Vec3 way = boss.position().subtract(victim.position()).multiply(1, 0, 1);
				if (boss.canHit(victim) && way.length() > 5 && !behindThing(ArenaThing.Look.STAR, boss.position(), victim)) {
					Vec3 pull = way.normalize().scale(0.045);
					victim.push(pull.x, 0, pull.z);
					victim.hurtMarked = true;
				}
			}
			// What was built comes along.
			double reach = 34 * (age - 44) / (CRUSHED - 44.0);
			placed(level).smash(block -> flat(block.subtract(boss.position())) < reach);
			if (age % 2 == 0) {
				for (int i = 0; i < 12; i++) {
					Vec3 at = around(boss.position(), 8, 26).add(0, random().nextDouble() * 4, 0);
					Vec3 way = boss.position().add(0, 4, 0).subtract(at).normalize();
					level.sendParticles(ParticleTypes.END_ROD, true, true, at.x, at.y, at.z, 0, way.x, way.y, way.z, 0.8);
				}
			}
		}
		if (age == CRUSHED) {
			boss.sound(ModSounds.STAR_BURST, 0.6F);
			puff(level, ParticleTypes.EXPLOSION_EMITTER, part("core", 0, 0, 0), 6, 3, 0);
			boolean caught = false;
			for (LivingEntity victim : victims(level)) {
				if (!behindThing(ArenaThing.Look.STAR, boss.position(), victim)) {
					caught |= boss.strike(level, victim, heavy() * 1.2F, 1.6, true);
				}
			}
			things(ArenaThing.Look.STAR).forEach(star -> star.vanish(level, true));
			if (!caught && boss.canHit(target)) {
				hint(level, "orrevane.spent");
				chip(0.03);
				overwhelm();
			}
		}
	}

	private void dive(ServerLevel level, int age) {
		for (int[] dive : DIVES) {
			if (age < dive[0] && age > dive[0] - 12) {
				face(8);
			}
			if (age == dive[0]) {
				from = boss.position();
				to = inside(spot(), WALK_RADIUS);
				BossEffect.circle(boss, ground(to), 6.5F, dive[1] - dive[0], heavy() * 0.85F);
				BossEffect.ring(boss, waveGround(to), 0.55F, 32, dive[1] - dive[0], light());
				boss.sound(ModSounds.COMET, 1);
			}
			if (age > dive[0] && age <= dive[1]) {
				double t = (age - dive[0]) / (double) (dive[1] - dive[0]);
				double way = t * t * (3 - 2 * t);
				boss.setPos(from.x + (to.x - from.x) * way, boss.getY(), from.z + (to.z - from.z) * way);
				Vec3 core = part("core", 0, 0, 0);
				level.sendParticles(ParticleTypes.FLAME, true, true, core.x, core.y, core.z, 14, 1.5, 1.5, 1.5, 0.05);
				jumping(age, dive[0], dive[1], HEIGHT);
			}
		}
	}

	private void pull(ServerLevel level, int age) {
		face(3);
		if (age == 26) {
			boss.sound(ModSounds.STAR_PULL, 1);
		}
		if (age >= 28 && age < 72) {
			for (LivingEntity victim : victims(level)) {
				Vec3 way = boss.position().subtract(victim.position()).multiply(1, 0, 1);
				if (boss.canHit(victim) && way.length() > 3) {
					// Slower than somebody who runs.
					Vec3 pull = way.normalize().scale(boss.enraged() ? 0.05 : 0.04);
					victim.push(pull.x, 0, pull.z);
					victim.hurtMarked = true;
				}
			}
			if (age % 2 == 0) {
				for (int i = 0; i < 10; i++) {
					Vec3 at = around(boss.position(), 8, 22).add(0, 0.6, 0);
					Vec3 way = boss.position().subtract(at).normalize();
					level.sendParticles(ParticleTypes.END_ROD, true, true, at.x, at.y, at.z, 0, way.x, 0.12, way.z, 0.7);
				}
			}
		}
		if (age == 40) {
			BossEffect.circle(boss, ground(boss.position()), 12, BURST - 40, heavy());
		}
		if (age == BURST) {
			boss.sound(ModSounds.STAR_BURST, 1.1F);
			if (boss.enraged()) {
				for (int i = 0; i < 10; i++) {
					double angle = i * Math.PI / 5;
					star(boss.position().add(Math.cos(angle) * 17, 0, Math.sin(angle) * 17), 3, 24, light());
				}
			}
		}
	}

	private void zenith(ServerLevel level, int age) {
		if (age < 24 && flat(boss.position().subtract(home)) > 1) {
			step(home.subtract(boss.position()), Math.max(0.35, flat(boss.position().subtract(home)) / 18));
		}
		if (age >= 24 && age <= 144 && age % 12 == 0) {
			for (LivingEntity victim : victims(level)) {
				star(victim.position(), 2.6F, 28, light() * 0.25F);
			}
			for (int i = 0; i < (boss.enraged() ? 7 : 5); i++) {
				star(around(home, 6, 40), 3.2F, 28, light() * 0.45F);
			}
		}
		if (age == 60 || age == 104) {
			for (int i = 0; i < 6; i++) {
				BossEffect.line(boss, ground(boss.position()), i * 60 + (age == 60 ? 0 : 30), 44, 3, 26, light());
			}
		}
		if (age == 150) {
			BossEffect.circle(boss, ground(boss.position()), 15, 56, heavy(), true);
			boss.sound(ModSounds.STAR_PULL, 0.7F);
		}
		if (age == 206) {
			boss.sound(ModSounds.STAR_BURST, 0.8F);
			BossEffect.ring(boss, waveGround(boss.position()), 0.7F, 44, 8, light());
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case SMASH -> age == 26 || age == 50 ? 1.4F : 0;
			case WHEEL -> age >= 26 && age <= 90 && (age - 26) % 16 == 0 ? 0.6F : 0;
			case LANCES -> age == 24 || age == 42 || age == 60 ? 0.8F : 0;
			case DIVE -> age == 50 || age == 94 ? 2.4F : 0;
			case STARS -> age >= 42 && age <= 102 && (age - 42) % 20 == 0 ? 0.7F : 0;
			case PULL -> age == BURST ? 2.4F : age > 30 && age < 72 && age % 8 == 0 ? 0.3F : 0;
			case COLLAPSE -> age == CRUSHED ? 2.6F : 0;
			case ZENITH -> age == 206 ? 3.4F : age > 50 && age < 175 && age % 12 == 4 ? 0.5F : 0;
			default -> 0;
		};
	}
}
