package io.github.crystalbound.entity;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Abilities are resolved on the server; particles and animation are display only. */
public enum PalAbility {
	EMBER_SPIT(80, 3, 12) {
		@Override
		void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			beam(level, ParticleTypes.FLAME, pal, target);
			if (pal.strike(level, target, 1.2)) {
				target.igniteForSeconds(3);
			}
		}
	},
	HEAT_WAVE(200, 0, 4) {
		@Override
		void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			level.sendParticles(ParticleTypes.FLAME, pal.getX(), pal.getY(0.5), pal.getZ(), 60, 1.8, 0.3, 1.8, 0.05);
			for (LivingEntity enemy : pal.enemiesAround(pal.position(), 4)) {
				pal.strike(level, enemy, 1.0);
				enemy.igniteForSeconds(4);
			}
		}
	},
	RAM(120, 0, 5) {
		@Override
		void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			Vec3 push = target.position().subtract(pal.position()).normalize();
			pal.setDeltaMovement(push.x, 0.25, push.z);
			if (pal.strike(level, target, 1.6)) {
				target.knockback(1.4, -push.x, -push.z);
			}
		}
	},
	ROOT_SNARE(220, 3, 10) {
		@Override
		void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			level.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY(0.2), target.getZ(), 25, 0.5, 0.2, 0.5, 0);
			pal.strike(level, target, 0.6);
			target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 5), pal);
		}
	},
	LIGHTNING_LEAP(100, 3, 9) {
		@Override
		void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			beam(level, ParticleTypes.ELECTRIC_SPARK, pal, target);
			Vec3 leap = target.position().subtract(pal.position()).scale(0.25);
			pal.setDeltaMovement(leap.x, 0.35, leap.z);
			pal.strike(level, target, 1.4);
		}
	},
	CHAIN_SPARK(180, 0, 8) {
		@Override
		void use(PalEntity pal, ServerLevel level, LivingEntity target) {
			LivingEntity from = pal;
			List<LivingEntity> hits = pal.enemiesAround(target.position(), 5).stream()
					.sorted(Comparator.comparingDouble(target::distanceToSqr)).limit(3).toList();
			for (LivingEntity enemy : hits) {
				beam(level, ParticleTypes.ELECTRIC_SPARK, from, enemy);
				pal.strike(level, enemy, 0.9);
				from = enemy;
			}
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

	abstract void use(PalEntity pal, ServerLevel level, LivingEntity target);

	public static PalAbility parse(String id) {
		return valueOf(id.toUpperCase(Locale.ROOT));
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
