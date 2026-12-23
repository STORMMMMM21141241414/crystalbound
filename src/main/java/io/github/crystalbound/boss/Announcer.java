package io.github.crystalbound.boss;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Shows what is coming without drawing on the ground, see {@link Tell}. */
final class Announcer {
	/** The eyes flash so long before a blow. */
	private static final int FLASH = 12;
	/** Red wherever no shield helps, the same for every boss. */
	private static final DustParticleOptions RED = new DustParticleOptions(0xFF1E1E, 2);

	private final Boss boss;
	private int flashed;
	private int heard;

	Announcer(Boss boss) {
		this.boss = boss;
	}

	/** Called in every tick until something strikes. */
	void tick(ServerLevel level, BossEffect effect) {
		Tell tell = effect.tell();
		int left = effect.delay() - effect.tickCount;
		if (tell == Tell.MARK || left <= 0) {
			return;
		}
		RandomSource random = boss.getRandom();
		Theme theme = Theme.of(effect.style());
		double t = (double) effect.tickCount / effect.delay();
		if (effect.unblockable()) {
			for (int i = 0; i < 6; i++) {
				Vec3 at = effect.sample(random);
				level.sendParticles(RED, true, true, at.x, at.y + 0.4, at.z, 1, 0.2, 0.3, 0.2, 0);
			}
		}
		switch (tell) {
			case BODY -> {
				if (left == Math.min(FLASH, effect.delay() - 1) && boss.tickCount != flashed) {
					flashed = boss.tickCount;
					flash(level, theme);
				}
			}
			case SOUND -> sound(level, effect, theme, left, t);
			case LIGHT -> {
				// Falls lower and lower until it strikes.
				for (int i = 0; i < 5; i++) {
					Vec3 at = effect.sample(random);
					double high = (1 - t) * 9;
					level.sendParticles(ParticleTypes.END_ROD, true, true, at.x, at.y + high + random.nextDouble() * 2, at.z, 0, 0, -0.35, 0, 1);
					level.sendParticles(theme.spark(), true, true, at.x, at.y + random.nextDouble() * Math.max(0.5, high), at.z, 1, 0.05, 0.4, 0.05, 0);
				}
			}
			case ARENA -> {
				for (int i = 0; i < 4 + 4 * t; i++) {
					Vec3 at = effect.sample(random);
					BlockState ground = level.getBlockState(BlockPos.containing(at.x, at.y - 0.5, at.z));
					if (!ground.isAir()) {
						level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), true, true, at.x, at.y + 0.15, at.z, 5, 0.25, 0.05 + 0.4 * t, 0.25, 0.15 * t);
					}
				}
				if (left % 10 == 4 && boss.tickCount != heard && !silent()) {
					heard = boss.tickCount;
					level.playSound(null, BlockPos.containing(effect.position()), net.minecraft.sounds.SoundEvents.ROOTED_DIRT_BREAK, boss.getSoundSource(), 1.6F, 0.5F);
				}
			}
			default -> { }
		}
	}

	private boolean silent() {
		return boss.fight().look() == BossKind.VHOOR;
	}

	/** Its eyes, and steel or claws that are drawn back. */
	private void flash(ServerLevel level, Theme theme) {
		Vec3 way = Vec3.directionFromRotation(0, boss.getYHeadRot());
		Vec3 eyes = boss.position().add(0, boss.fight().headHeight(), 0).add(way.scale(boss.getBbWidth() * 0.5));
		level.sendParticles(ParticleTypes.END_ROD, true, true, eyes.x, eyes.y, eyes.z, 10, 0.4, 0.2, 0.4, 0.12);
		level.sendParticles(theme.spark(), true, true, eyes.x, eyes.y, eyes.z, 8, 0.5, 0.3, 0.5, 0.05);
		if (!silent()) {
			boss.sound(net.minecraft.sounds.SoundEvents.TRIDENT_RETURN, 0.6F);
		}
	}

	/** Beats faster and higher the closer it comes, from where it will be. */
	private void sound(ServerLevel level, BossEffect effect, Theme theme, int left, double t) {
		int gap = left > 20 ? 8 : left > 9 ? 5 : 3;
		Vec3 at = effect.sample(boss.getRandom());
		if (left % 3 == 0) {
			level.sendParticles(ParticleTypes.NOTE, true, false, at.x, at.y + 1.5, at.z, 1, 0, 0, 0, 0);
		}
		if (effect.tickCount % gap == 1 && boss.tickCount != heard) {
			heard = boss.tickCount;
			level.playSound(null, at.x, at.y, at.z, theme.warning(), boss.getSoundSource(), 3, (float) Mth.lerp(t, 0.7, 1.9));
		}
	}
}
