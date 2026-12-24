package io.github.crystalbound.village.town;

import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.plan.Canvas;
import io.github.crystalbound.city.plan.VillagePlans;
import io.github.crystalbound.city.plan.VillageWall;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Builds the wall of a Protected town around all of its houses, a few columns in each tick. What a player has built stays, the wall has a gap there. */
final class TownWall {
	private static final int AROUND = 6;
	private static final int COLUMNS = 24;
	private static final int LOW = -40;
	private static final int HIGH = 70;

	private TownWall() {
	}

	static void plan(ServerLevel level, Hamlet hamlet, Deque<Runnable> work) {
		StructureStart start = hamlet == null ? null : Hamlets.structure(level, hamlet);
		if (start == null) {
			return;
		}
		BlockPos center = hamlet.center();
		List<int[]> points = new ArrayList<>();
		for (StructurePiece piece : start.getPieces()) {
			add(points, center, piece.getBoundingBox());
		}
		for (Hamlet.Post post : hamlet.state().posts()) {
			if (post.what().startsWith("lot_")) {
				Lots.Lot lot = new Lots.Lot(post.pos(), Direction.fromYRot(post.yaw()));
				add(points, center, BoundingBox.fromCorners(lot.corner(), lot.at(VillagePlans.LOT - 1, VillagePlans.LOT - 1)));
			}
		}
		List<int[]> corners = VillageWall.hull(points);
		// All of the land has to be there before its height is measured, one chunk at a time.
		Set<ChunkPos> chunks = new LinkedHashSet<>();
		for (int i = 0; i < corners.size(); i++) {
			int[] a = corners.get(i);
			int[] b = corners.get((i + 1) % corners.size());
			int steps = (int) Math.hypot(b[0] - a[0], b[1] - a[1]) / 4 + 1;
			for (int s = 0; s <= steps; s++) {
				BlockPos at = center.offset(a[0] + (b[0] - a[0]) * s / steps, 0, a[1] + (b[1] - a[1]) * s / steps);
				for (int d = -8; d <= 8; d += 8) {
					chunks.add(ChunkPos.containing(at.offset(d, 0, 0)));
					chunks.add(ChunkPos.containing(at.offset(0, 0, d)));
				}
			}
		}
		for (ChunkPos chunk : chunks) {
			work.add(() -> {
				level.getChunkSource().addTicketWithRadius(TicketType.PORTAL, chunk, 1);
				level.getChunk(chunk.x(), chunk.z());
			});
		}
		work.add(() -> draw(level, hamlet, corners, work));
	}

	private static void add(List<int[]> points, BlockPos center, BoundingBox box) {
		for (int x : new int[] {box.minX() - AROUND, box.maxX() + AROUND}) {
			for (int z : new int[] {box.minZ() - AROUND, box.maxZ() + AROUND}) {
				points.add(new int[] {x - center.getX(), z - center.getZ()});
			}
		}
	}

	private static void draw(ServerLevel level, Hamlet hamlet, List<int[]> corners, Deque<Runnable> work) {
		BlockPos center = hamlet.center();
		Map<Long, Integer> heights = new HashMap<>();
		BlockPos city = Cities.nearest(center).center();
		Canvas plan = VillageWall.draw(hamlet.city(), corners, (x, z) -> heights.computeIfAbsent(ChunkPos.pack(x, z), key -> Lots.land(level, center.getX() + x, center.getZ() + z) - center.getY()),
				city.getX() - center.getX(), city.getZ() - center.getZ());
		// All columns that were measured, and those around them where a roof hangs over.
		Set<Long> columns = new LinkedHashSet<>();
		heights.keySet().forEach(key -> {
			for (int dx = -5; dx <= 5; dx += 1) {
				columns.add(ChunkPos.pack(ChunkPos.getX(key) + dx, ChunkPos.getZ(key)));
			}
		});
		List<Long> all = new ArrayList<>(columns);
		// Columns that stand on the land and cannot be built. Nothing may hang in the air beside them.
		Set<Long> gaps = new HashSet<>();
		for (int i = 0; i < all.size(); i += COLUMNS * 4) {
			List<Long> some = all.subList(i, Math.min(all.size(), i + COLUMNS * 4));
			work.add(() -> some.forEach(key -> {
				if (stands(plan, heights, key) && !isFree(level, plan, center, ChunkPos.getX(key), ChunkPos.getZ(key))) {
					gaps.add(key);
				}
			}));
		}
		for (int i = 0; i < all.size(); i += COLUMNS) {
			List<Long> some = all.subList(i, Math.min(all.size(), i + COLUMNS));
			work.add(() -> some.forEach(key -> {
				if (!gaps.contains(key) && (stands(plan, heights, key) || isHeld(plan, heights, gaps, key))) {
					column(level, plan, center, ChunkPos.getX(key), ChunkPos.getZ(key));
				}
			}));
		}
		work.add(() -> {
			Hamlet now = Hamlets.byKey(level, hamlet.key());
			List<Hamlet.Post> gates = new ArrayList<>();
			plan.places.forEach((what, pos) -> gates.add(new Hamlet.Post("gate", center.offset(pos), 0)));
			Hamlets.save(level, now.built(Growth.WALL, gates));
			level.players().stream().filter(player -> player.blockPosition().closerThan(center, 160))
					.forEach(player -> player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("message.crystalbound.village.wall", now.name())));
		});
	}

	/** Whether a column of the plan begins at the land and not in the air. */
	private static boolean stands(Canvas plan, Map<Long, Integer> heights, long key) {
		Integer land = heights.get(key);
		if (land == null) {
			return false;
		}
		for (int y = land - 3; y <= land + 2; y++) {
			if (plan.get(ChunkPos.getX(key), y, ChunkPos.getZ(key)) != null) {
				return true;
			}
		}
		return false;
	}

	/** A roof or an arch needs a wall beside it, and no gap. */
	private static boolean isHeld(Canvas plan, Map<Long, Integer> heights, Set<Long> gaps, long key) {
		boolean held = false;
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				long near = ChunkPos.pack(ChunkPos.getX(key) + dx, ChunkPos.getZ(key) + dz);
				if (gaps.contains(near)) {
					return false;
				}
				held |= stands(plan, heights, near);
			}
		}
		return held;
	}

	private static boolean isFree(ServerLevel level, Canvas plan, BlockPos center, int x, int z) {
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = LOW; y < HIGH; y++) {
			if (plan.get(x, y, z) == null) {
				continue;
			}
			pos.set(center.getX() + x, center.getY() + y, center.getZ() + z);
			BlockState there = level.getBlockState(pos);
			if (!there.isAir() && !Lots.isLand(there) && !Lots.isPlant(level, pos) && there.getFluidState().isEmpty()) {
				return false;
			}
		}
		return true;
	}

	private static void column(ServerLevel level, Canvas plan, BlockPos center, int x, int z) {
		int top = Integer.MIN_VALUE;
		for (int y = LOW; y < HIGH; y++) {
			if (plan.get(x, y, z) != null) {
				top = y;
			}
		}
		if (top == Integer.MIN_VALUE) {
			return;
		}
		if (!isFree(level, plan, center, x, z)) {
			return;
		}
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
		for (int y = LOW; y < HIGH + 20; y++) {
			pos.set(center.getX() + x, center.getY() + y, center.getZ() + z);
			BlockState state = plan.get(x, y, z);
			if (state != null) {
				level.setBlock(pos, state, Growth.SILENT);
			} else if (y > top && level.getBlockState(pos).getBlock() instanceof LeavesBlock && Lots.isPlant(level, pos)) {
				// The rest of a tree that stood here.
				level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), Growth.SILENT);
			}
		}
	}
}
