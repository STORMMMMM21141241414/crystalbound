package io.github.crystalbound.story.end;

import io.github.crystalbound.worldgen.arena.Shapes;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The pale round floor on which the Herald waits. It replaces the hills in the middle of the island. */
final class HeraldStage {
	private static final int FLOOR = 62;
	/** The black pillars of the island stand from 37 blocks on. */
	static final int RADIUS = 34;
	private static final int SLOPE = 6;
	private static final int ABOVE = 24;
	private static final int BELOW = 8;

	private HeraldStage() {
	}

	/** Height of the highest block of the floor. */
	static int floor() {
		return FLOOR;
	}

	static void build(ServerLevel end) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		int most = RADIUS + SLOPE;
		for (int x = -most; x <= most; x++) {
			for (int z = -most; z <= most; z++) {
				double radius = Math.hypot(x, z);
				if (radius > most) {
					continue;
				}
				double out = Math.max(0, radius - RADIUS);
				// Towards the edge it follows the ground more and more.
				int ground = top(end, pos, x, z);
				int height = out == 0 ? FLOOR : (int) Math.rint(Shapes.mix(FLOOR, ground, Shapes.smooth(out / SLOPE)));
				for (int y = height + 1; y <= FLOOR + ABOVE; y++) {
					set(end, pos.set(x, y, z), Blocks.AIR.defaultBlockState());
				}
				for (int y = height; y >= height - BELOW; y--) {
					if (y == height || end.getBlockState(pos.set(x, y, z)).isAir()) {
						set(end, pos.set(x, y, z), y == height && out == 0 ? tile(x, z, radius) : Blocks.END_STONE.defaultBlockState());
					}
				}
			}
		}
	}

	private static int top(ServerLevel end, BlockPos.MutableBlockPos pos, int x, int z) {
		for (int y = FLOOR + ABOVE; y > FLOOR - ABOVE; y--) {
			if (end.getBlockState(pos.set(x, y, z)).is(Blocks.END_STONE)) {
				return y;
			}
		}
		return FLOOR;
	}

	static BlockState tile(int x, int z) {
		return tile(x, z, Math.hypot(x, z));
	}

	/** Large pale slabs, rings of gold and rays like those of a sun. */
	private static BlockState tile(int x, int z, double radius) {
		double ray = Math.atan2(z, x) / Math.PI * 12;
		if (Math.abs(radius - 32) < 0.8 || Math.abs(radius - 12) < 0.6) {
			return Blocks.BAMBOO_MOSAIC.defaultBlockState();
		}
		if (radius > 13 && radius < 31 && Math.abs(ray - Math.rint(ray)) * radius < 1.6) {
			return Blocks.SMOOTH_QUARTZ.defaultBlockState();
		}
		boolean light = (Math.floorDiv(x, 4) + Math.floorDiv(z, 4) & 1) == 0;
		return (light ? Blocks.END_STONE_BRICKS : Shapes.hash(x, 0, z) % 5 == 0 ? Blocks.SANDSTONE : Blocks.SMOOTH_SANDSTONE).defaultBlockState();
	}

	/** Height of an exit portal that was already there. */
	static int podium(ServerLevel end) {
		for (BlockPos pos : BlockPos.betweenClosed(-3, 40, -3, 3, 110, 3)) {
			if (end.getBlockState(pos).is(Blocks.END_PORTAL)) {
				return pos.getY();
			}
		}
		return FLOOR + 1;
	}

	private static void set(ServerLevel end, BlockPos pos, BlockState state) {
		if (end.getBlockState(pos) != state) {
			end.setBlock(pos, state, Block.UPDATE_CLIENTS);
		}
	}
}
