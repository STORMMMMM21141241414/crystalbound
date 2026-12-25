package io.github.crystalbound.boss;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * What players have built in an arena during a fight. Every attack of the boss breaks it, whatever it is made of and whatever the game
 * rule for damage by mobs says, and after the fight nothing of it is left.
 */
public final class PlacedBlocks {
	private static final int SILENT = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS;
	private static final double REACH = 62;

	private final ServerLevel level;
	private final Boss boss;

	PlacedBlocks(ServerLevel level, Boss boss) {
		this.level = level;
		this.boss = boss;
	}

	/** The boss whose arena this place belongs to, while it fights. */
	public static Boss builtAgainst(ServerLevel level, BlockPos pos) {
		return level.getEntitiesOfClass(Boss.class, new net.minecraft.world.phys.AABB(pos).inflate(110), boss -> boss.fight().building(pos)).stream().findFirst().orElse(null);
	}

	/** Whether this block may be put there or taken away, although everything else in an arena is protected. */
	public static boolean allows(ServerLevel level, Player player, BlockPos pos) {
		if (BattleScars.placed(level).before.containsKey(pos)) {
			return true;
		}
		return (player.getMainHandItem().getItem() instanceof net.minecraft.world.item.BlockItem || player.getOffhandItem().getItem() instanceof net.minecraft.world.item.BlockItem)
				&& builtAgainst(level, pos) != null;
	}

	/** Whether players have put this block there. */
	public static boolean isBuilt(ServerLevel level, BlockPos pos) {
		return BattleScars.placed(level).before.containsKey(pos);
	}

	/** Remembers what was there before a player built something. */
	public static void remember(ServerLevel level, BlockPos pos, BlockState before) {
		BattleScars placed = BattleScars.placed(level);
		if (placed.before.putIfAbsent(pos.immutable(), before) == null) {
			placed.setDirty();
		}
	}

	private BattleScars saved() {
		return BattleScars.placed(level);
	}

	public boolean isPlaced(BlockPos pos) {
		return saved().before.containsKey(pos) && !level.getBlockState(pos).isAir();
	}

	private List<BlockPos> here() {
		if (saved().before.isEmpty()) {
			return List.of();
		}
		Vec3 home = boss.fight().home();
		return saved().before.keySet().stream().filter(pos -> pos.closerToCenterThan(home, REACH)).toList();
	}

	/** How many of them stand in this arena. */
	public int count() {
		return (int) here().stream().filter(this::isPlaced).count();
	}

	/** Breaks everything that players have built where the condition holds for the middle of a block. */
	public int smash(Predicate<Vec3> hit) {
		int broken = 0;
		for (BlockPos pos : here()) {
			if (hit.test(Vec3.atCenterOf(pos)) && isPlaced(pos)) {
				shatter(pos, broken++ < 6);
				restore(pos);
			}
		}
		return broken;
	}

	/** What stood there before, or nothing if that has been changed by the fight. */
	private void restore(BlockPos pos) {
		BlockState before = saved().before.remove(pos);
		saved().setDirty();
		if (before != null && level.getBlockState(pos) != before) {
			level.setBlock(pos, before, SILENT);
		}
	}

	/** After the fight. */
	void clear() {
		here().forEach(this::restore);
	}

	/** Every boss does it in its own way. */
	private void shatter(BlockPos pos, boolean loud) {
		BlockState state = level.getBlockState(pos);
		Vec3 at = Vec3.atCenterOf(pos);
		ParticleOptions bits = new BlockParticleOption(ParticleTypes.BLOCK, state);
		SoundEvent sound = state.getSoundType().getBreakSound();
		float pitch = 0.7F;
		switch (boss.bossKind()) {
			case CINDRAK, SOLARETH -> {
				// Melted.
				level.sendParticles(ParticleTypes.LAVA, true, true, at.x, at.y, at.z, 5, 0.3, 0.3, 0.3, 0);
				level.sendParticles(ParticleTypes.FALLING_LAVA, true, true, at.x, at.y, at.z, 8, 0.4, 0.3, 0.4, 0);
				sound = SoundEvents.LAVA_EXTINGUISH;
			}
			case VHOOR -> {
				// Pressed together in its hand, without a sound.
				level.sendParticles(ParticleTypes.DUST_PLUME, true, true, at.x, at.y, at.z, 12, 0.1, 0.1, 0.1, 0.01);
				level.sendParticles(bits, true, true, at.x, at.y, at.z, 20, 0.05, 0.05, 0.05, 0);
				sound = null;
			}
			case ORREVANE, HERALD, NIHILEX -> {
				Vec3 way = boss.position().add(0, boss.fight().headHeight() * 0.6, 0).subtract(at);
				for (int i = 0; i < 8; i++) {
					Vec3 spot = at.add(way.scale(i / 14.0));
					level.sendParticles(bits, true, true, spot.x, spot.y, spot.z, 3, 0.2, 0.2, 0.2, 0);
				}
				pitch = 0.5F;
			}
			case HRIMGARD -> {
				level.sendParticles(ParticleTypes.SNOWFLAKE, true, true, at.x, at.y, at.z, 14, 0.4, 0.4, 0.4, 0.05);
				sound = SoundEvents.GLASS_BREAK;
			}
			case KARKATHEL, LETHEWYN -> {
				level.sendParticles(ParticleTypes.SPLASH, true, true, at.x, at.y, at.z, 24, 0.4, 0.4, 0.4, 0.2);
				sound = SoundEvents.PLAYER_SPLASH_HIGH_SPEED;
			}
			case MYCELIA -> level.sendParticles(ParticleTypes.WARPED_SPORE, true, true, at.x, at.y, at.z, 24, 0.4, 0.4, 0.4, 0.05);
			case CALLIGRAVE -> level.sendParticles(ParticleTypes.SQUID_INK, true, true, at.x, at.y, at.z, 8, 0.3, 0.3, 0.3, 0.03);
			case GULGRATH, VIPRESSA -> level.sendParticles(ParticleTypes.ITEM_SLIME, true, true, at.x, at.y, at.z, 16, 0.4, 0.4, 0.4, 0.05);
			default -> { }
		}
		level.sendParticles(bits, true, true, at.x, at.y, at.z, 14, 0.3, 0.3, 0.3, 0.1);
		if (sound != null && loud) {
			level.playSound(null, pos, sound, SoundSource.HOSTILE, 1.4F, pitch);
		}
	}
}
