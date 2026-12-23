package io.github.crystalbound.story.arena;

import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Curve;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/** The part of a story arena in one chunk. Coordinates start in the middle of the arena, on the block of its floor. */
public final class Land {
	final int minX;
	final int maxX;
	final int minZ;
	final int maxZ;
	private final ChunkAccess chunk;
	private final int left;
	private final int front;
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

	/** @param x and {@code z}: the corner of the chunk as seen from the middle of the arena */
	public Land(ChunkAccess chunk, int x, int z) {
		this.chunk = chunk;
		minX = x;
		minZ = z;
		maxX = x + 15;
		maxZ = z + 15;
		left = chunk.getPos().getMinBlockX() - x;
		front = chunk.getPos().getMinBlockZ() - z;
	}

	boolean has(int x, int z) {
		return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
	}

	void set(int x, int y, int z, BlockState state) {
		int height = Cosmos.FLOOR - 1 + y;
		if (state != null && has(x, z) && height > 0 && height < 255) {
			chunk.setBlockState(pos.set(left + x, height, front + z), state, 0);
		}
	}

	void set(int x, int y, int z, Block block) {
		set(x, y, z, block.defaultBlockState());
	}

	BlockState get(int x, int y, int z) {
		return has(x, z) ? chunk.getBlockState(pos.set(left + x, Cosmos.FLOOR - 1 + y, front + z)) : Blocks.AIR.defaultBlockState();
	}

	// ---- forms ----
	void column(int x, int z, int from, int to, Paint paint) {
		if (has(x, z)) {
			for (int y = from; y <= to; y++) {
				set(x, y, z, paint.at(x, y, z));
			}
		}
	}

	void box(int x0, int y0, int z0, int x1, int y1, int z1, Paint paint) {
		for (int x = Math.max(minX, x0); x <= Math.min(maxX, x1); x++) {
			for (int z = Math.max(minZ, z0); z <= Math.min(maxZ, z1); z++) {
				column(x, z, y0, y1, paint);
			}
		}
	}

	/** A round lump. {@code rough}: how uneven its surface is, from 0 to 1. */
	void blob(Vec at, double rx, double ry, double rz, double rough, Paint paint) {
		for (int x = Math.max(minX, (int) Math.floor(at.x() - rx * 1.3)); x <= Math.min(maxX, at.x() + rx * 1.3); x++) {
			for (int z = Math.max(minZ, (int) Math.floor(at.z() - rz * 1.3)); z <= Math.min(maxZ, at.z() + rz * 1.3); z++) {
				for (int y = (int) Math.floor(at.y() - ry * 1.3); y <= at.y() + ry * 1.3; y++) {
					double r = Math.sqrt(Math.pow((x - at.x()) / rx, 2) + Math.pow((y - at.y()) / ry, 2) + Math.pow((z - at.z()) / rz, 2));
					if (r < 1 + rough * (Shapes.noise(x / 2.5, y / 2.5, z / 2.5) - 0.6)) {
						set(x, y, z, paint.at(x, y, z));
					}
				}
			}
		}
	}

	/** Something long and round along a curve. */
	void tube(Curve curve, DoubleUnaryOperator radius, int steps, Paint paint) {
		for (int i = 0; i <= steps; i++) {
			double t = i / (double) steps;
			Vec at = curve.at(t);
			double r = radius.applyAsDouble(t);
			if (at.x() + r + 1 < minX || at.x() - r - 1 > maxX || at.z() + r + 1 < minZ || at.z() - r - 1 > maxZ) {
				continue;
			}
			if (r < 0.7) {
				int x = (int) Math.round(at.x());
				int y = (int) Math.round(at.y());
				int z = (int) Math.round(at.z());
				set(x, y, z, paint.at(x, y, z));
			} else {
				blob(at, r, r, r, 0, paint);
			}
		}
	}
}
