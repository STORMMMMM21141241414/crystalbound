package io.github.crystalbound.village.town;

import io.github.crystalbound.city.plan.VillagePlans;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/**
 * The places that a village keeps free for later. They are pieces of the village like its houses.
 * If one found no room when the village was made, a flat place beside the village is used.
 */
final class Lots {
	private static final int LAST = VillagePlans.LOT - 1;
	/** Blocks above the ground that have to be free. */
	private static final int HIGH = 16;

	/** @param corner the left corner of the front, in the ground */
	record Lot(BlockPos corner, Direction front) {
		BlockPos at(int u, int w) {
			Direction right = front.getClockWise();
			return corner.relative(right, u).relative(front.getOpposite(), w);
		}

		BlockPos sign() {
			return at(2, 0).above();
		}
	}

	private Lots() {
	}

	/** Null if there is no place for it at all. */
	static Lot find(ServerLevel level, Hamlet hamlet, Building building) {
		Hamlet.Post known = hamlet.post("lot_" + building.id());
		if (known != null) {
			return new Lot(known.pos(), Direction.fromYRot(known.yaw()));
		}
		StructureStart start = Hamlets.structure(level, hamlet);
		if (start == null) {
			return null;
		}
		for (StructurePiece piece : start.getPieces()) {
			if (piece instanceof PoolElementStructurePiece part && part.getElement().toString().contains("/lot_" + building.id())) {
				Direction front = piece.getRotation().rotate(Direction.WEST);
				BoundingBox box = piece.getBoundingBox();
				for (int x : new int[] {box.minX(), box.maxX()}) {
					for (int z : new int[] {box.minZ(), box.maxZ()}) {
						Lot lot = new Lot(new BlockPos(x, box.minY(), z), front);
						if (box.isInside(lot.at(LAST, LAST))) {
							// A hill or giant mushrooms have grown over it: nobody has to dig, there are other places.
							Lot other = isOnlyLand(level, lot, true) ? beside(level, hamlet, start) : null;
							return other != null ? other : lot;
						}
					}
				}
			}
		}
		return beside(level, hamlet, start);
	}

	/** Rings around the square, the nearest flat place that belongs to nobody. */
	private static Lot beside(ServerLevel level, Hamlet hamlet, StructureStart start) {
		Lot flat = beside(level, hamlet, start, 3, 14);
		// In the hills nothing is flat. The ground is made level anyway.
		return flat != null ? flat : beside(level, hamlet, start, 8, 24);
	}

	private static Lot beside(ServerLevel level, Hamlet hamlet, StructureStart start, int slope, int climb) {
		for (int ring = 24; ring < 110; ring += 6) {
			for (int i = 0; i < ring; i += 4) {
				double angle = Math.PI * 2 * i / ring;
				int x = hamlet.center().getX() + (int) (Math.cos(angle) * ring);
				int z = hamlet.center().getZ() + (int) (Math.sin(angle) * ring);
				Direction front = Direction.getApproximateNearest(hamlet.center().getX() - x, 0, hamlet.center().getZ() - z);
				Lot flat = new Lot(new BlockPos(x, 0, z), front);
				if (!level.hasChunkAt(flat.corner) || !level.hasChunkAt(flat.at(LAST, LAST)) || isTaken(hamlet, start, flat)) {
					continue;
				}
				int low = Integer.MAX_VALUE;
				int high = Integer.MIN_VALUE;
				for (int u = 0; u <= LAST; u += 2) {
					for (int w = 0; w <= LAST; w += 2) {
						int y = ground(level, flat.at(u, w).getX(), flat.at(u, w).getZ());
						low = Math.min(low, y);
						high = Math.max(high, y);
					}
				}
				if (high - low <= slope && Math.abs(high - hamlet.center().getY()) <= climb) {
					Lot lot = new Lot(new BlockPos(x, high, z), front);
					if (isClear(level, lot)) {
						return lot;
					}
				}
			}
		}
		return null;
	}

	private static boolean isTaken(Hamlet hamlet, StructureStart start, Lot lot) {
		BlockPos end = lot.at(LAST, LAST);
		BoundingBox own = new BoundingBox(Math.min(lot.corner.getX(), end.getX()) - 2, 0, Math.min(lot.corner.getZ(), end.getZ()) - 2, Math.max(lot.corner.getX(), end.getX()) + 2, 0, Math.max(lot.corner.getZ(), end.getZ()) + 2);
		return start.getPieces().stream().anyMatch(piece -> own.intersects(piece.getBoundingBox().minX(), piece.getBoundingBox().minZ(), piece.getBoundingBox().maxX(), piece.getBoundingBox().maxZ()))
				|| hamlet.state().posts().stream().filter(post -> post.what().startsWith("lot_")).anyMatch(post -> {
					Lot other = new Lot(post.pos(), Direction.fromYRot(post.yaw()));
					BlockPos last = other.at(LAST, LAST);
					return own.intersects(Math.min(other.corner.getX(), last.getX()), Math.min(other.corner.getZ(), last.getZ()), Math.max(other.corner.getX(), last.getX()), Math.max(other.corner.getZ(), last.getZ()));
				});
	}

	/** The uppermost block of the land itself, under trees and flowers. */
	static int ground(ServerLevel level, int x, int z) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), z);
		while (pos.getY() > level.getMinY() && (level.getBlockState(pos).isAir() || !level.getBlockState(pos).getFluidState().isEmpty() || isPlant(level, pos))) {
			pos.move(Direction.DOWN);
		}
		return pos.getY();
	}

	/** The land under everything that stands or grows on it, giant mushrooms and houses as well. */
	static int land(ServerLevel level, int x, int z) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, ground(level, x, z), z);
		int first = pos.getY();
		while (pos.getY() > first - 60 && !isLand(level.getBlockState(pos))) {
			pos.move(Direction.DOWN);
		}
		return pos.getY() > first - 60 ? pos.getY() : first;
	}

	/** Whether something grows here by itself. Trunks only count with leaves that nobody has put there. */
	static boolean isPlant(ServerLevel level, BlockPos pos) {
		BlockState state = level.getBlockState(pos);
		if (state.getBlock() instanceof LeavesBlock) {
			return !state.getValue(LeavesBlock.PERSISTENT);
		}
		if (state.is(BlockTags.LOGS)) {
			for (BlockPos near : BlockPos.betweenClosed(pos.offset(-2, 0, -2), pos.offset(2, 28, 2))) {
				BlockState leaves = level.getBlockState(near);
				if (leaves.getBlock() instanceof LeavesBlock && !leaves.getValue(LeavesBlock.PERSISTENT)) {
					return true;
				}
			}
			return false;
		}
		return state.canBeReplaced() || state.is(BlockTags.FLOWERS) || state.is(net.minecraft.world.level.block.Blocks.CACTUS);
	}

	/** Land that nobody has worked on. */
	static boolean isLand(BlockState state) {
		return state.is(BlockTags.DIRT) || state.is(BlockTags.GRASS_BLOCKS) || state.is(BlockTags.SAND) || state.is(BlockTags.BASE_STONE_OVERWORLD) || state.is(BlockTags.TERRACOTTA) || state.is(BlockTags.SNOW)
				|| LAND.contains(state.getBlock());
	}

	private static final List<net.minecraft.world.level.block.Block> LAND = Arrays.asList(net.minecraft.world.level.block.Blocks.GRAVEL, net.minecraft.world.level.block.Blocks.SANDSTONE, net.minecraft.world.level.block.Blocks.RED_SANDSTONE,
			net.minecraft.world.level.block.Blocks.CLAY, net.minecraft.world.level.block.Blocks.DIRT_PATH, net.minecraft.world.level.block.Blocks.ICE, net.minecraft.world.level.block.Blocks.PACKED_ICE, net.minecraft.world.level.block.Blocks.MOSS_BLOCK);

	/** What villages pave their streets with. In the ground of a lot it is no work of a player. */
	private static final List<net.minecraft.world.level.block.Block> STREET = List.of(net.minecraft.world.level.block.Blocks.SMOOTH_SANDSTONE, net.minecraft.world.level.block.Blocks.COBBLESTONE, net.minecraft.world.level.block.Blocks.MOSSY_COBBLESTONE,
			net.minecraft.world.level.block.Blocks.OAK_PLANKS, net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS, net.minecraft.world.level.block.Blocks.ACACIA_PLANKS);

	/** Whether only a solid piece of a hill is in the way, which can be cut off. A hut of earth has air under its roof and is not one. */
	static boolean isHill(ServerLevel level, Lot lot) {
		if (!isOnlyLand(level, lot, false)) {
			return false;
		}
		for (int u = 0; u <= LAST; u++) {
			for (int w = 0; w <= LAST; w++) {
				BlockPos pos = lot.at(u, w);
				boolean open = false;
				for (int y = 1; y <= HIGH; y++) {
					boolean land = isLand(level.getBlockState(pos.above(y)));
					if (land && open) {
						return false;
					}
					open |= !land;
				}
			}
		}
		return true;
	}

	/** Whether nothing stands on a lot that somebody has built. */
	static boolean isClear(ServerLevel level, Lot lot) {
		return obstacles(level, lot).isEmpty();
	}

	/**
	 * Whether there is something in the way, but nothing except the land itself.
	 * @param mushrooms whether giant mushrooms count as land
	 */
	private static boolean isOnlyLand(ServerLevel level, Lot lot, boolean mushrooms) {
		List<BlockPos> found = obstacles(level, lot);
		return !found.isEmpty() && found.stream().allMatch(pos -> isLand(level.getBlockState(pos)) || mushrooms && level.getBlockState(pos).getBlock() instanceof net.minecraft.world.level.block.HugeMushroomBlock || !level.getBlockState(pos).getFluidState().isEmpty());
	}

	/** Everything in the way of a building. */
	static List<BlockPos> obstacles(ServerLevel level, Lot lot) {
		List<BlockPos> found = new ArrayList<>();
		for (int u = 0; u <= LAST; u++) {
			for (int w = 0; w <= LAST; w++) {
				BlockPos pos = lot.at(u, w);
				BlockState ground = level.getBlockState(pos);
				if (!ground.isAir() && !isLand(ground) && !STREET.contains(ground.getBlock()) && !isPlant(level, pos)) {
					found.add(pos);
				}
				for (int y = 1; y <= HIGH; y++) {
					BlockPos up = pos.above(y);
					BlockState state = level.getBlockState(up);
					// The stakes of the lot and the sign that asks to clear it.
					boolean own = y == 1 && ((u == 0 || u == LAST) && (w == 1 || w == LAST) && state.getBlock() instanceof FenceBlock || u == 2 && w == 0 && state.getBlock() instanceof SignBlock);
					if (!state.isAir() && !own && !isPlant(level, up)) {
						found.add(up);
					}
				}
			}
		}
		return found;
	}
}
