package io.github.crystalbound.entity;

import java.util.Comparator;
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
	EMBER_SPIT(80, 3, 12) {
		@Override
		public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			beam(level, ParticleTypes.FLAME, pal, target);
			if (pal.strike(level, target, 1.2)) {
				target.igniteForSeconds(3);
			}
		}
	},
	HEAT_WAVE(200, 0, 4) {
		@Override
		public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			level.sendParticles(ParticleTypes.FLAME, pal.getX(), pal.getY(0.5), pal.getZ(), 60, 1.8, 0.3, 1.8, 0.05);
			for (LivingEntity enemy : pal.enemiesAround(pal.position(), 4)) {
				pal.strike(level, enemy, 1.0);
				enemy.igniteForSeconds(4);
			}
		}
	},
	RAM(120, 0, 5) {
		@Override
		public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			Vec3 push = target.position().subtract(pal.position()).normalize();
			pal.setDeltaMovement(push.x, 0.25, push.z);
			if (pal.strike(level, target, 1.6)) {
				target.knockback(1.4, -push.x, -push.z);
			}
		}
	},
	ROOT_SNARE(220, 3, 10) {
		@Override
		public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY(0.2), target.getZ(), 25, 0.5, 0.2, 0.5, 0);
			pal.strike(level, target, 0.6);
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 5), pal);
		}
	},
	LIGHTNING_LEAP(100, 3, 9) {
		@Override
		public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			beam(level, ParticleTypes.ELECTRIC_SPARK, pal, target);
			Vec3 leap = target.position().subtract(pal.position()).scale(0.25);
			pal.setDeltaMovement(leap.x, 0.35, leap.z);
			pal.strike(level, target, 1.4);
		}
	},
	CHAIN_SPARK(180, 0, 8) {
		@Override
		public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			LivingEntity from = pal;
			List<LivingEntity> hits = pal.enemiesAround(target.position(), 5).stream()
					.sorted(Comparator.comparingDouble(target::distanceToSqr)).limit(3).toList();
			for (LivingEntity enemy : hits) {
				beam(level, ParticleTypes.ELECTRIC_SPARK, from, enemy);
				pal.strike(level, enemy, 0.9);
				from = enemy;
			}
		}
	},
	WATER_JET(90, 2, 12) {
		@Override
		public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			beam(level, ParticleTypes.SPLASH, pal, target);
			beam(level, ParticleTypes.BUBBLE_POP, pal, target);
			target.clearFire();
			if (pal.strike(level, target, 1.1)) {
				push(pal, target, 0.8);
			}
		}
	},
	TIDAL_WAVE(220, 0, 5) {
		@Override
		public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			ring(level, ParticleTypes.SPLASH, pal, 5);
			for (LivingEntity enemy : pal.enemiesAround(pal.position(), 5)) {
				enemy.clearFire();
				if (pal.strike(level, enemy, 1.1)) {
					push(pal, enemy, 1.2);
				}
			}
		}
	},
	ROCK_THROW(110, 3, 12) {
		@Override
		public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			beam(level, stone(), pal, target);
			level.sendParticles(stone(), target.getX(), target.getY(0.6), target.getZ(), 20, 0.3, 0.3, 0.3, 0.1);
			pal.strike(level, target, 1.5);
		}
	},
	GROUND_SLAM(200, 0, 4) {
		@Override
		public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			ring(level, stone(), pal, 4);
			for (LivingEntity enemy : pal.enemiesAround(pal.position(), 4)) {
				pal.strike(level, enemy, 1.2);
				enemy.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 1), pal);
			}
		}
	},
	POUNCE(90, 2, 7) {
		@Override
		public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			Vec3 leap = target.position().subtract(pal.position()).scale(0.22);
			pal.setDeltaMovement(leap.x, 0.3, leap.z);
			level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY(0.6), target.getZ(), 10, 0.3, 0.3, 0.3, 0.1);
			pal.strike(level, target, 1.4);
		}
	},
	SPORE_CLOUD(220, 0, 8) {
		@Override
		public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			level.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, target.getX(), target.getY(0.5), target.getZ(), 50, 1.4, 0.7, 1.4, 0);
			for (LivingEntity enemy : pal.enemiesAround(target.position(), 2.5)) {
				pal.strike(level, enemy, 0.6);
				enemy.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0), pal);
			}
		}
	},
	FROST_BREATH(160, 0, 7) {
		@Override
		public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			beam(level, ParticleTypes.SNOWFLAKE, pal, target);
			if (pal.strike(level, target, 1.1)) {
				target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2), pal);
				if (target.canFreeze()) {
					target.setTicksFrozen(target.getTicksRequiredToFreeze() + 80);
				}
			}
		}
	},
	STATIC_BURST(190, 0, 4) {
		@Override
		public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			ring(level, ParticleTypes.ELECTRIC_SPARK, pal, 4);
			for (LivingEntity enemy : pal.enemiesAround(pal.position(), 4)) {
				pal.strike(level, enemy, 1.2);
			}
		}
	},
	SONIC_PULSE(240, 2, 12) {
		@Override
		public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			level.sendParticles(ParticleTypes.SONIC_BOOM, target.getX(), target.getY(0.5), target.getZ(), 1, 0, 0, 0, 0);
			if (pal.strike(level, target, 1.8)) {
				push(pal, target, 1);
			}
		}
	},
	GALE(170, 0, 8) {
		@Override
		public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			level.sendParticles(ParticleTypes.GUST, target.getX(), target.getY(0.5), target.getZ(), 1, 0, 0, 0, 0);
			for (LivingEntity enemy : pal.enemiesAround(target.position(), 2.5)) {
				if (pal.strike(level, enemy, 0.9)) {
					push(pal, enemy, 1.5);
				}
			}
		}
	},
	/** Appears behind the target. */
	VOID_BLINK(140, 3, 14) {
		@Override
		public void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			level.sendParticles(ParticleTypes.PORTAL, pal.getX(), pal.getY(0.5), pal.getZ(), 30, 0.4, 0.4, 0.4, 0.3);
			Vec3 behind = target.position().subtract(Vec3.directionFromRotation(0, target.getYRot()).scale(1.5));
			// Not over an edge.
			if (!level.noCollision(pal, pal.getBoundingBox().move(behind.subtract(pal.position())).expandTowards(0, -3, 0))) {
				pal.randomTeleport(behind.x, behind.y, behind.z, false);
			}
			level.sendParticles(ParticleTypes.PORTAL, pal.getX(), pal.getY(0.5), pal.getZ(), 30, 0.4, 0.4, 0.4, 0.3);
			pal.strike(level, target, 1.3);
		}
	};

	public final int cooldown;
	public final double minRange;
	public final double maxRange;

	PalAbility(int cooldown, double minRange, double maxRange) {
		this.cooldown = cooldown;
		this.minRange = minRange;
		this.maxRange = maxRange;
	}

	public abstract void use(PalEntity pal, ServerLevel level, LivingEntity target);

	public static PalAbility parse(String id) {
		return valueOf(id.toUpperCase(Locale.ROOT));
	}

	private static ParticleOptions stone() {
		return new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COBBLESTONE.defaultBlockState());
	}

	private static void push(PalEntity pal, LivingEntity target, double strength) {
		target.knockback(strength, pal.getX() - target.getX(), pal.getZ() - target.getZ());
	}

	private static void ring(ServerLevel level, ParticleOptions particle, PalEntity pal, double radius) {
		for (int i = 0; i < 40; i++) {
			double angle = Math.PI * 2 * i / 40;
			double distance = radius * (i % 2 == 0 ? 0.9 : 0.5);
			level.sendParticles(particle, pal.getX() + Math.cos(angle) * distance, pal.getY() + 0.2, pal.getZ() + Math.sin(angle) * distance, 2, 0.1, 0.1, 0.1, 0.05);
		}
	}

	private static void beam(ServerLevel level, ParticleOptions particle, LivingEntity from, LivingEntity to) {
		Vec3 start = from.position().add(0, from.getBbHeight() * 0.6, 0);
		Vec3 path = to.position().add(0, to.getBbHeight() * 0.6, 0).subtract(start);
		int steps = Math.max(4, (int) (path.length() * 3));
		for (int i = 0; i <= steps; i++) {
			Vec3 p = start.add(path.scale((double) i / steps));
			level.sendParticles(particle, p.x, p.y, p.z, 1, 0.03, 0.03, 0.03, 0);
		}
	}
}
