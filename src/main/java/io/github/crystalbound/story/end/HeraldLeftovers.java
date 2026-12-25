package io.github.crystalbound.story.end;

import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Until version 0.15 the last phase built ribs and flesh on the island. If a world was closed in the middle of such a fight, they are still there. */
final class HeraldLeftovers {
	private static final Set<Block> FLESH = Set.of(Blocks.BLACK_CONCRETE, Blocks.NETHER_WART_BLOCK, Blocks.RED_TERRACOTTA, Blocks.CRIMSON_HYPHAE);
	private static final Set<Block> BUILT = Set.of(Blocks.BONE_BLOCK, Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.NETHER_WART_BLOCK, Blocks.RED_TERRACOTTA, Blocks.CRIMSON_HYPHAE,
			Blocks.RED_CONCRETE, Blocks.PINK_TERRACOTTA, Blocks.SMOOTH_QUARTZ);
	private static final int REACH = 50;
	private static final int HIGH = 52;

	private HeraldLeftovers() {
	}

	static void clear(ServerLevel end, Vec3 middle) {
		if (Math.hypot(middle.x, middle.z) > 2 || (int) middle.y != HeraldStage.floor() + 1) {
			return;
		}
		boolean found = false;
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int x = -HeraldStage.RADIUS; x <= HeraldStage.RADIUS; x++) {
			for (int z = -HeraldStage.RADIUS; z <= HeraldStage.RADIUS; z++) {
				if (Math.hypot(x, z) <= HeraldStage.RADIUS && FLESH.contains(end.getBlockState(pos.set(x, HeraldStage.floor(), z)).getBlock())) {
					end.setBlock(pos, HeraldStage.tile(x, z), Block.UPDATE_CLIENTS);
					found = true;
				}
			}
		}
		if (!found) {
			return;
		}
		for (BlockPos at : BlockPos.betweenClosed(-REACH, HeraldStage.floor() + 1, -REACH, REACH, HeraldStage.floor() + HIGH, REACH)) {
			if (BUILT.contains(end.getBlockState(at).getBlock())) {
				end.setBlock(at, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
			}
		}
	}
}
