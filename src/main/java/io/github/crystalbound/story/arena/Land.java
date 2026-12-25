package io.github.crystalbound.story.arena;

import io.github.crystalbound.story.Chamber;
import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Curve;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** The part of a story arena in one chunk. Coordinates start in the middle of the arena, on the block of its floor. */
public final class Land {
	final int minX;
	final int maxX;
	final int minZ;
	final int maxZ;
	/** Nobody is told, and nothing begins to flow or to fall. */
	public static final int QUIET = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SKIP_ON_PLACE;
	private final WorldGenLevel level;
	private final BlockPos center;
	private final int depth;
	private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();

	/** @param center where the feet of the boss stand in the middle */
	public Land(WorldGenLevel level, BoundingBox chunk, BlockPos center) {
		this.level = level;
		this.center = center;
		depth = Chamber.depth(center.getY());
		minX = chunk.minX() - center.getX();
		minZ = chunk.minZ() - center.getZ();
		maxX = chunk.maxX() - center.getX();
		maxZ = chunk.maxZ() - center.getZ();
	}

	boolean has(int x, int z) {
		return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
	}

	void set(int x, int y, int z, BlockState state) {
		if (state != null && has(x, z) && Chamber.inside(x, y, z, depth, 0)) {
			level.setBlock(at(x, y, z), state, QUIET);
		}
	}

	private BlockPos at(int x, int y, int z) {
		return pos.set(center.getX() + x, center.getY() - 1 + y, center.getZ() + z);
	}

	void set(int x, int y, int z, Block block) {
		set(x, y, z, block.defaultBlockState());
	}

	BlockState get(int x, int y, int z) {
		return has(x, z) && Chamber.inside(x, y, z, depth, 0) ? level.getBlockState(at(x, y, z)) : Blocks.AIR.defaultBlockState();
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
