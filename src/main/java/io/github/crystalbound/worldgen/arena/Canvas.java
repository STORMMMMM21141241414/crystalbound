package io.github.crystalbound.worldgen.arena;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jspecify.annotations.Nullable;

/** The part of an arena that lies in one chunk. Coordinates start in the middle of the arena, on the block of its floor. */
final class Canvas {
	/** Nothing is ever built outside these heights. */
	static final int LOWEST = -48;
	static final int HIGHEST = 104;
	/** Dragons fly up to 12 blocks high and are about as tall. Below this height nothing may reach over the fighting ground. */
	static final int AIRSPACE = 38;
	private static final int SEA_LEVEL = 62;
	private static final BlockState AIR = Blocks.AIR.defaultBlockState();
	private static final BlockState WATER = Blocks.WATER.defaultBlockState();

	final int minX;
	final int maxX;
	final int minZ;
	final int maxZ;
	/** The highest layer of water of the sea. */
	final int sea;
	private final WorldGenLevel level;
	private final ArenaSite site;
	/** Only for a finished chunk: there the game no longer knows how high the ground was without trees. */
	private int @Nullable [] grounds;
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

	Canvas(WorldGenLevel level, ArenaSite site, BoundingBox box) {
		this.level = level;
		this.site = site;
		minX = Math.max(box.minX() - site.x(), -ArenaSite.REACH);
		maxX = Math.min(box.maxX() - site.x(), ArenaSite.REACH);
		minZ = Math.max(box.minZ() - site.z(), -ArenaSite.REACH);
		maxZ = Math.min(box.maxZ() - site.z(), ArenaSite.REACH);
		sea = SEA_LEVEL - site.floor();
	}

	/** The ground of the landscape before the arena, without water. */
	int ground(int x, int z) {
		if (grounds != null) {
			return grounds[(x - minX) * 16 + z - minZ];
		}
		return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, site.x() + x, site.z() + z) - 1 - site.floor();
	}

	void rememberGround() {
		int[] all = new int[16 * 16];
		for (int x = minX; x <= maxX; x++) {
			for (int z = minZ; z <= maxZ; z++) {
				int y = top(x, z);
				while (y > LOWEST && !isGround(get(x, y, z))) {
					y--;
				}
				all[(x - minX) * 16 + z - minZ] = y;
			}
		}
		grounds = all;
	}

	private static boolean isGround(BlockState state) {
		return state.blocksMotion() && state.getFluidState().isEmpty() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES) && !state.is(Blocks.MANGROVE_ROOTS)
				&& !state.is(Blocks.BAMBOO) && !state.is(Blocks.CACTUS) && !state.is(Blocks.MUSHROOM_STEM) && !state.is(Blocks.RED_MUSHROOM_BLOCK) && !state.is(Blocks.BROWN_MUSHROOM_BLOCK);
	}

	/** The highest block that is there now, also from trees of neighbouring chunks. */
	int top(int x, int z) {
		return level.getHeight(Heightmap.Types.WORLD_SURFACE, site.x() + x, site.z() + z) - 1 - site.floor();
	}

	BlockState get(int x, int y, int z) {
		return level.getBlockState(pos.set(site.x() + x, site.floor() + y, site.z() + z));
	}

	void set(int x, int y, int z, BlockState state) {
		level.setBlock(pos.set(site.x() + x, site.floor() + y, site.z() + z), state, Block.UPDATE_CLIENTS);
	}

	void set(int x, int y, int z, Block block) {
		set(x, y, z, block.defaultBlockState());
	}

	/** Takes a block away. In the sea there is water instead. */
	void empty(int x, int y, int z, boolean wet) {
		BlockState wanted = wet && y <= sea ? WATER : AIR;
		if (get(x, y, z) != wanted) {
			set(x, y, z, wanted);
		}
	}
}
