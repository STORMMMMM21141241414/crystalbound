package io.github.crystalbound.entity;

import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.gear.RealmEffectsH;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Abilities are resolved on the server; particles and animation are display only. */
public enum PalAbility {
	EMBER_SPIT(80, 3, 12, Shape.LINE, 1.6, 16) {
		@Override
		protected void land(Strike s, PalEntity pal, ServerLevel level) {
			beam(level, ParticleTypes.FLAME, s);
			for (LivingEntity enemy : s.hits()) {
				if (pal.strike(level, enemy, 1.2)) {
					enemy.igniteForSeconds(3);
				}
			}
		}
	},
	HEAT_WAVE(200, 0, 4, Shape.AROUND, 4, 20) {
		@Override
		protected void land(Strike s, PalEntity pal, ServerLevel level) {
			level.sendParticles(ParticleTypes.FLAME, pal.getX(), pal.getY(0.5), pal.getZ(), 60, 1.8, 0.3, 1.8, 0.05);
			for (LivingEntity enemy : s.hits()) {
				pal.strike(level, enemy, 1.0);
				enemy.igniteForSeconds(4);
			}
		}
	},
	RAM(120, 0, 5, Shape.LINE, 2, 18) {
		@Override
		protected void land(Strike s, PalEntity pal, ServerLevel level) {
			pal.setDeltaMovement(s.way().x * 1.1, 0.25, s.way().z * 1.1);
			for (LivingEntity enemy : s.hits()) {
				if (pal.strike(level, enemy, 1.6)) {
					enemy.knockback(1.4, -s.way().x, -s.way().z);
				}
			}
		}
	},
	ROOT_SNARE(220, 3, 10, Shape.SPOT, 1.8, 18) {
		@Override
		protected void land(Strike s, PalEntity pal, ServerLevel level) {
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, s.x(), s.y(0.3), s.z(), 25, 0.8, 0.2, 0.8, 0);
			for (LivingEntity enemy : s.hits()) {
				pal.strike(level, enemy, 0.6);
				enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 5), pal);
			}
		}
	},
	LIGHTNING_LEAP(100, 3, 9, Shape.SPOT, 1.8, 16) {
		@Override
		protected void land(Strike s, PalEntity pal, ServerLevel level) {
			beam(level, ParticleTypes.ELECTRIC_SPARK, s);
			leap(s);
			s.hits().forEach(enemy -> pal.strike(level, enemy, 1.4));
		}
	},
	CHAIN_SPARK(180, 0, 8, Shape.SPOT, 2.2, 16) {
		@Override
		protected void land(Strike s, PalEntity pal, ServerLevel level) {
			beam(level, ParticleTypes.ELECTRIC_SPARK, s);
			ring(level, ParticleTypes.ELECTRIC_SPARK, s.at(), 2.2);
			s.hits().forEach(enemy -> pal.strike(level, enemy, 0.9));
		}
	},
	WATER_JET(90, 2, 12, Shape.LINE, 1.6, 16) {
		@Override
		protected void land(Strike s, PalEntity pal, ServerLevel level) {
			beam(level, ParticleTypes.SPLASH, s);
			beam(level, ParticleTypes.BUBBLE_POP, s);
			for (LivingEntity enemy : s.hits()) {
				enemy.clearFire();
				if (pal.strike(level, enemy, 1.1)) {
					push(pal, enemy, 0.8);
				}
			}
		}
	},
	TIDAL_WAVE(220, 0, 5, Shape.AROUND, 5, 24) {
		@Override
		protected void land(Strike s, PalEntity pal, ServerLevel level) {
			ring(level, ParticleTypes.SPLASH, pal.position(), 5);
			for (LivingEntity enemy : s.hits()) {
				enemy.clearFire();
				if (pal.strike(level, enemy, 1.1)) {
					push(pal, enemy, 1.2);
				}
			}
		}
	},
	ROCK_THROW(110, 3, 12, Shape.SPOT, 1.6, 18) {
		@Override
		protected void land(Strike s, PalEntity pal, ServerLevel level) {
			beam(level, stone(), s);
			level.sendParticles(stone(), s.x(), s.y(0.5), s.z(), 30, 0.7, 0.3, 0.7, 0.1);
			s.hits().forEach(enemy -> pal.strike(level, enemy, 1.5));
		}
	},
	GROUND_SLAM(200, 0, 4, Shape.AROUND, 4, 22) {
		@Override
		protected void land(Strike s, PalEntity pal, ServerLevel level) {
			ring(level, stone(), pal.position(), 4);
			for (LivingEntity enemy : s.hits()) {
				pal.strike(level, enemy, 1.2);
				enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), pal);
			}
		}
	},
	POUNCE(90, 2, 7, Shape.SPOT, 1.8, 16) {
		@Override
		protected void land(Strike s, PalEntity pal, ServerLevel level) {
			leap(s);
			level.sendParticles(ParticleTypes.CRIT, s.x(), s.y(0.6), s.z(), 10, 0.3, 0.3, 0.3, 0.1);
			s.hits().forEach(enemy -> pal.strike(level, enemy, 1.4));
		}
	},
	SPORE_CLOUD(220, 0, 8, Shape.SPOT, 2.5, 18) {
		@Override
		protected void land(Strike s, PalEntity pal, ServerLevel level) {
			level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, s.x(), s.y(0.5), s.z(), 50, 1.4, 0.7, 1.4, 0);
			for (LivingEntity enemy : s.hits()) {
				pal.strike(level, enemy, 0.6);
				enemy.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0), pal);
			}
		}
	},
	FROST_BREATH(160, 0, 7, Shape.LINE, 2.4, 18) {
		@Override
		protected void land(Strike s, PalEntity pal, ServerLevel level) {
			beam(level, ParticleTypes.SNOWFLAKE, s);
			for (LivingEntity enemy : s.hits()) {
				if (pal.strike(level, enemy, 1.1)) {
					enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2), pal);
					if (enemy.canFreeze()) {
						enemy.setTicksFrozen(enemy.getTicksRequiredToFreeze() + 80);
					}
				}
			}
		}
	},
	STATIC_BURST(190, 0, 4, Shape.AROUND, 4, 20) {
		@Override
		protected void land(Strike s, PalEntity pal, ServerLevel level) {
			ring(level, ParticleTypes.ELECTRIC_SPARK, pal.position(), 4);
			for (LivingEntity enemy : s.hits()) {
				if (pal.strike(level, enemy, 1.2)) {
					RealmEffectsH.stun(enemy, pal);
				}
			}
		}
	},
	SONIC_PULSE(240, 2, 12, Shape.LINE, 1.8, 22) {
		@Override
		protected void land(Strike s, PalEntity pal, ServerLevel level) {
			for (double d = 1; d < maxRange; d += 2.5) {
				level.sendParticles(ParticleTypes.SONIC_BOOM, s.pal().getX() + s.way().x * d, s.pal().getY(0.6), s.pal().getZ() + s.way().z * d, 1, 0, 0, 0, 0);
			}
			for (LivingEntity enemy : s.hits()) {
				if (pal.strike(level, enemy, 1.8) && !GearEffects.deaf(enemy)) {
					push(pal, enemy, 1);
				}
			}
		}
	},
	GALE(170, 0, 8, Shape.SPOT, 2.5, 16) {
		@Override
		protected void land(Strike s, PalEntity pal, ServerLevel level) {
			level.sendParticles(ParticleTypes.GUST, s.x(), s.y(0.5), s.z(), 1, 0, 0, 0, 0);
			for (LivingEntity enemy : s.hits()) {
				if (pal.strike(level, enemy, 0.9)) {
					push(pal, enemy, 1.5);
				}
			}
		}
	},
	/** Appears behind the target. */
	VOID_BLINK(140, 3, 14, Shape.SPOT, 2.2, 18) {
		@Override
		protected void land(Strike s, PalEntity pal, ServerLevel level) {
			level.sendParticles(ParticleTypes.PORTAL, pal.getX(), pal.getY(0.5), pal.getZ(), 30, 0.4, 0.4, 0.4, 0.3);
			Vec3 behind = s.at().subtract(Vec3.directionFromRotation(0, s.target().getYRot()).scale(1.5));
			// Not over an edge.
			if (!level.noCollision(pal, pal.getBoundingBox().move(behind.subtract(pal.position())).expandTowards(0, -3, 0))) {
				pal.randomTeleport(behind.x, behind.y, behind.z, false);
			}
			level.sendParticles(ParticleTypes.PORTAL, pal.getX(), pal.getY(0.5), pal.getZ(), 30, 0.4, 0.4, 0.4, 0.3);
			s.hits().forEach(enemy -> pal.strike(level, enemy, 1.3));
		}
	};

	/** The ground an attack covers: around the companion, a spot under its target, or a line towards it. */
	public enum Shape { AROUND, SPOT, LINE }

	public final int cooldown;
	public final double minRange;
	public final double maxRange;
	public final Shape shape;
	/** Radius or width. */
	public final double size;
	/** Ticks between the warning and the strike. */
	public final int windup;

	PalAbility(int cooldown, double minRange, double maxRange, Shape shape, double size, int windup) {
		this.cooldown = cooldown;
		this.minRange = minRange;
		this.maxRange = maxRange;
		this.shape = shape;
		this.size = size;
		this.windup = windup;
	}

	/** Hits {@link Strike#hits} and shows it. */
	protected abstract void land(Strike s, PalEntity pal, ServerLevel level);

	public void land(Strike strike) {
		strike.pal().casting = true;
		try {
			land(strike, strike.pal(), strike.level());
		} finally {
			strike.pal().casting = false;
		}
	}

	/** Without a warning. */
	public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
		land(new Strike(pal, level, target, target.position(), way(pal, target), List.of(target)));
	}

	static Vec3 way(PalEntity pal, LivingEntity target) {
		Vec3 way = target.position().subtract(pal.position()).horizontal();
		return way.lengthSqr() < 1e-6 ? Vec3.directionFromRotation(0, pal.getYRot()) : way.normalize();
	}

	/** Who stands on the marked ground. */
	List<LivingEntity> victims(PalEntity pal, LivingEntity target, Vec3 at, Vec3 way) {
		return pal.enemiesAround(shape == Shape.AROUND ? pal.position() : shape == Shape.SPOT ? at : pal.position().add(way.scale(maxRange / 2)), Math.max(size, maxRange) + 2).stream()
				.filter(e -> inside(pal.position(), at, way, e.position(), e.getBbWidth() / 2)).toList();
	}

	private boolean inside(Vec3 from, Vec3 at, Vec3 way, Vec3 enemy, double half) {
		Vec3 middle = shape == Shape.SPOT ? at : from;
		Vec3 to = enemy.subtract(middle);
		if (Math.abs(to.y) > 3.5) {
			return false;
		}
		if (shape == Shape.LINE) {
			double along = to.x * way.x + to.z * way.z;
			return along > -1 && along < maxRange + half && Math.abs(to.x * way.z - to.z * way.x) < size / 2 + half;
		}
		return Math.hypot(to.x, to.z) < size + half;
	}

	public static PalAbility parse(String id) {
		return valueOf(id.toUpperCase(Locale.ROOT));
	}

	private static ParticleOptions stone() {
		return new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState());
	}

	private static void push(PalEntity pal, LivingEntity target, double strength) {
		target.knockback(strength, pal.getX() - target.getX(), pal.getZ() - target.getZ());
	}

	private static void leap(Strike s) {
		Vec3 leap = s.at().subtract(s.pal().position()).scale(0.22);
		s.pal().setDeltaMovement(leap.x, 0.32, leap.z);
	}

	private static void ring(ServerLevel level, ParticleOptions particle, Vec3 at, double radius) {
		for (int i = 0; i < 40; i++) {
			double angle = Math.PI * 2 * i / 40;
			double distance = radius * (i % 2 == 0 ? 0.9 : 0.5);
			level.sendParticles(particle, at.x + Math.cos(angle) * distance, at.y + 0.2, at.z + Math.sin(angle) * distance, 2, 0.1, 0.1, 0.1, 0.05);
		}
	}

	private static void beam(ServerLevel level, ParticleOptions particle, Strike s) {
		Vec3 start = s.pal().position().add(0, s.pal().getBbHeight() * 0.6, 0);
		Vec3 path = s.at().add(0, s.target().getBbHeight() * 0.6, 0).subtract(start);
		int steps = Math.max(4, (int) (path.length() * 3));
		for (int i = 0; i <= steps; i++) {
			Vec3 p = start.add(path.scale((double) i / steps));
			level.sendParticles(particle, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0);
		}
	}
}
