package io.github.crystalbound.city.plan;

import static io.github.crystalbound.city.plan.Style.beam;
import static io.github.crystalbound.city.plan.Style.hung;
import static io.github.crystalbound.city.plan.Style.stairs;

import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * A house of one or more parts that grow together: walls with posts and beams, floors, stairs, roofs that cut into each other, windows and furniture.
 * The front is at w 0 and looks to the street, v 0 is the floor.
 */
public final class House {
	/** From one floor to the next. */
	public static final int STOREY = 4;

	/** Which way the ridge of the roof runs. NONE: another part stands on top. */
	public enum Ridge {
		NONE, ALONG, DEEP
	}

	/** A part of the house. The walls stand on its border from v1 to v2, the roof sits on top. */
	private record Part(int u1, int w1, int u2, int w2, int v1, int v2, Ridge ridge) {
		boolean holds(int u, int w, int more) {
			return u >= u1 - more && u <= u2 + more && w >= w1 - more && w <= w2 + more;
		}

		/** From the nearer eave: 0 above the wall, -1 outside. */
		int up(int u, int w) {
			return ridge == Ridge.DEEP ? Math.min(u - u1, u2 - u) : Math.min(w - w1, w2 - w);
		}

		/** The height of the roof above this place. */
		int roof(int u, int w, int slope) {
			return ridge == Ridge.NONE ? v2 + 1 : v2 + 1 + up(u, w) * slope;
		}
	}

	public final Canvas.Turned at;
	public final Style style;
	private final Random random;
	private final Paint wall;
	private final Style.Roof roof;
	private final List<Part> parts = new ArrayList<>();
	private int doorU;
	private int floors;
	/** Cells of the lowest part that furniture keeps free, one bit per floor. */
	private final java.util.Set<Long> taken = new java.util.HashSet<>();
	private int stairU;

	public House(Canvas.Turned at, Style style, Random random) {
		this.at = at;
		this.style = style;
		this.random = random;
		wall = style.walls().get(random.nextInt(style.walls().size()));
		roof = style.roofs().get(random.nextInt(style.roofs().size()));
	}

	public House part(int u1, int w1, int u2, int w2, int v1, int v2, Ridge ridge) {
		parts.add(new Part(u1, w1, u2, w2, v1, v2, ridge));
		return this;
	}

	// ---- the shell ----
	/** Builds everything but the furniture. */
	public House build(int doorU) {
		this.doorU = doorU;
		int u1 = parts.stream().mapToInt(Part::u1).min().orElseThrow() - 1;
		int u2 = parts.stream().mapToInt(Part::u2).max().orElseThrow() + 1;
		int w1 = parts.stream().mapToInt(Part::w1).min().orElseThrow() - 1;
		int w2 = parts.stream().mapToInt(Part::w2).max().orElseThrow() + 1;
		floors = (parts.stream().mapToInt(Part::v2).max().orElseThrow() + 1) / STOREY;
		for (int u = u1; u <= u2; u++) {
			for (int w = w1; w <= w2; w++) {
				column(u, w);
			}
		}
		for (Part part : parts) {
			windows(part);
			brackets(part);
		}
		door();
		for (int floor = 1; floor < floors; floor++) {
			climb(floor);
		}
		return this;
	}

	private void column(int u, int w) {
		Part winner = null;
		int high = Integer.MIN_VALUE;
		for (Part part : parts) {
			if (part.ridge != Ridge.NONE && part.holds(u, w, 1)) {
				int h = part.roof(u, w, style.slope());
				if (h > high) {
					high = h;
					winner = part;
				}
			}
		}
		int top = winner == null ? parts.stream().mapToInt(p -> p.v2).max().orElse(0) + 1 : high;
		boolean ground = false;
		for (Part part : parts) {
			ground |= part.v1 == 0 && part.holds(u, w, 0);
		}
		if (ground) {
			at.foot(u, -1, w, style.base());
		}
		for (int v = 0; v < top; v++) {
			boolean in = false;
			Part side = null;
			for (Part part : parts) {
				if (v >= part.v1 && v < part.roof(u, w, style.slope())) {
					if (part.holds(u, w, -1)) {
						in = true;
					} else if (part.holds(u, w, 0)) {
						side = part;
					}
				}
			}
			if (in) {
				boolean planks = v % STOREY == 0 && v / STOREY < floors;
				at.set(u, v, w, planks ? style.wood().planks.defaultBlockState() : Blocks.AIR.defaultBlockState());
			} else if (side != null) {
				at.set(u, v, w, wall(side, u, v, w));
			}
		}
		if (winner != null) {
			cover(winner, u, w, high);
		}
	}

	private BlockState wall(Part part, int u, int v, int w) {
		boolean cornerU = u == part.u1 || u == part.u2;
		boolean cornerW = w == part.w1 || w == part.w2;
		int x = at.x(u, w);
		int z = at.z(u, w);
		Direction.Axis along = cornerU ? Direction.Axis.Z : Direction.Axis.X;
		if (v == 0) {
			return style.base().at(x, at.y, z);
		}
		if (cornerU && cornerW) {
			return beam(style.frame(), Direction.Axis.Y);
		}
		if (v % STOREY == 0 || v == part.v2 + 1 && part.ridge != Ridge.NONE) {
			return beam(style.frame(), along);
		}
		if (v < STOREY) {
			return style.ground().at(x, at.y + v, z);
		}
		int n = cornerU ? w - part.w1 : u - part.u1;
		int length = cornerU ? part.w2 - part.w1 : part.u2 - part.u1;
		if (post(n, length)) {
			return beam(style.frame(), Direction.Axis.Y);
		}
		return wall.at(x, at.y + v, z);
	}

	/** Posts stand every three to four blocks, the same from both ends. */
	private static boolean post(int n, int length) {
		int m = Math.min(n, length - n);
		return length > 5 && (length % 2 == 0 && length <= 8 ? n == length / 2 && length == 8 : m % 4 == 0);
	}

	private void cover(Part part, int u, int w, int h) {
		int up = part.up(u, w);
		int wide = part.ridge == Ridge.DEEP ? part.u2 - part.u1 : part.w2 - part.w1;
		boolean first = part.ridge == Ridge.DEEP ? u - part.u1 < part.u2 - u : w - part.w1 < part.w2 - w;
		boolean ridge = wide % 2 == 0 && up == wide / 2;
		boolean edge = part.ridge == Ridge.DEEP ? w < part.w1 || w > part.w2 : u < part.u1 || u > part.u2;
		Block block = edge ? roof.edge() : roof.stairs();
		if (ridge) {
			at.set(u, h, w, edge ? roof.edge() == roof.stairs() ? roof.slab() : style.wood().slab : roof.slab());
			if (!edge) {
				at.set(u, h - 1, w, roof.full());
			}
			return;
		}
		Direction rises = part.ridge == Ridge.DEEP ? first ? Direction.EAST : Direction.WEST : first ? Direction.SOUTH : Direction.NORTH;
		for (int i = 0; i < style.slope() - 1; i++) {
			if (up >= 0) {
				at.set(u, h + i, w, roof.full());
			}
		}
		at.set(u, h + style.slope() - 1, w, stairs(block, rises));
		if (edge && up >= 0 && at.isFree(u, h - 1, w)) {
			at.set(u, h - 1, w, hung(block, rises.getOpposite()));
		}
	}

	// ---- windows and doors ----
	private boolean isWall(int u, int w) {
		boolean border = false;
		for (Part part : parts) {
			if (part.holds(u, w, -1)) {
				return false;
			}
			border |= part.holds(u, w, 0);
		}
		return border;
	}

	private void windows(Part part) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			boolean along = side.getAxis() == Direction.Axis.Z;
			int length = along ? part.u2 - part.u1 : part.w2 - part.w1;
			boolean gable = part.ridge != Ridge.NONE && along == (part.ridge == Ridge.DEEP);
			for (int n = 1; n < length; n++) {
				int u = along ? part.u1 + n : side == Direction.WEST ? part.u1 : part.u2;
				int w = along ? side == Direction.NORTH ? part.w1 : part.w2 : part.w1 + n;
				boolean here = length <= 5 ? n * 2 == length || length % 2 == 1 && n == length / 2 : length == 6 ? n == 2 || n == 4 : length == 8 ? n == 2 || n == 6 : Math.min(n, length - n) % 4 == 2;
				for (int floor = part.v1 / STOREY; floor * STOREY + 2 <= part.v2 + 1; floor++) {
					if (here && !(floor == 0 && w == 0 && Math.abs(u - doorU) < 2)) {
						window(u, floor * STOREY + 2, w, side);
					}
				}
				if (gable && n * 2 == length && part.roof(u, w, style.slope()) - part.v2 > 3) {
					window(u, (part.v2 + 1) / STOREY * STOREY + 2, w, side);
				}
			}
		}
	}

	private void window(int u, int v, int w, Direction side) {
		int du = side.getStepX();
		int dw = side.getStepZ();
		if (!isWall(u, w) || !at.isFree(u + du, v, w + dw) || !at.isFree(u - du, v, w - dw)) {
			return;
		}
		at.set(u, v, w, Blocks.GLASS_PANE);
		if (at.isFree(u + du, v + 1, w + dw) && at.isFree(u - du, v + 1, w - dw)) {
			at.set(u, v + 1, w, Blocks.GLASS_PANE);
		}
		for (int s = -1; s <= 1; s += 2) {
			int u2 = u + (dw == 0 ? 0 : s) + du;
			int w2 = w + (du == 0 ? 0 : s) + dw;
			for (int i = 0; i < 2; i++) {
				if (at.isFree(u2, v + i, w2) && isWall(u2 - du, w2 - dw)) {
					at.set(u2, v + i, w2, Style.shutter(style.wood().trapdoor, side));
				}
			}
		}
		if (v > STOREY && random.nextInt(3) == 0 && at.isFree(u + du, v - 1, w + dw)) {
			at.set(u + du, v - 1, w + dw, Style.topSlab(style.wood().slab));
			at.set(u + du, v, w + dw, FLOWERS[random.nextInt(FLOWERS.length)]);
		}
	}

	private static final Block[] FLOWERS = {Blocks.POTTED_POPPY, Blocks.POTTED_DANDELION, Blocks.POTTED_CORNFLOWER, Blocks.POTTED_OXEYE_DAISY, Blocks.POTTED_FERN, Blocks.POTTED_AZURE_BLUET,
			Blocks.POTTED_RED_TULIP};

	/** Where an upper floor stands out over the street, stairs hold it. */
	private void brackets(Part part) {
		if (part.v1 == 0) {
			return;
		}
		for (int u = part.u1; u <= part.u2; u++) {
			for (int end = 0; end < 2; end++) {
				int w = end == 0 ? part.w1 : part.w2;
				int in = end == 0 ? 1 : -1;
				boolean post = u == part.u1 || u == part.u2 || post(u - part.u1, part.u2 - part.u1);
				if (post && at.isFree(u, part.v1 - 1, w) && !at.isFree(u, part.v1 - 1, w + in)) {
					at.set(u, part.v1 - 1, w, hung(style.wood().stairs, end == 0 ? Direction.SOUTH : Direction.NORTH));
				}
			}
		}
	}

	private void door() {
		int side = random.nextBoolean() ? 1 : -1;
		doorAt(style.wood().door, doorU, 0, Direction.SOUTH);
		at.set(doorU, 3, 0, beam(style.frame(), Direction.Axis.X));
		if (at.isFree(doorU + side, 3, -1)) {
			at.set(doorU + side, 3, -1, Style.topSlab(style.wood().slab));
			at.set(doorU + side, 2, -1, Style.LAMP);
		}
		taken.add(key(0, doorU, 1));
		taken.add(key(0, doorU, 2));
		// Steps down to the street.
		for (int i = 1; i < 5; i++) {
			int x = at.x(doorU, -i);
			int z = at.z(doorU, -i);
			int g = at.canvas().ground(x, z);
			if (g > at.y) {
				at.canvas().ground(x, z, at.y);
				at.canvas().top(x, z, null);
				break;
			}
			if (g >= at.y + 1 - i || !at.isFree(doorU, 1 - i, -i)) {
				break;
			}
			at.foot(doorU, -i, -i, style.base());
			at.set(doorU, 1 - i, -i, stairs(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH));
		}
	}

	/** @param in where somebody walks who comes in */
	public void doorAt(Block door, int u, int w, Direction in) {
		BlockState state = door.defaultBlockState().setValue(DoorBlock.FACING, in).setValue(DoorBlock.HINGE, DoorHingeSide.LEFT);
		at.set(u, 1, w, state);
		at.set(u, 2, w, state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
	}

	// ---- inside ----
	private static long key(int floor, int u, int w) {
		return (long) floor << 40 | (u + 100L) << 20 | w + 100L;
	}

	private Part room(int floor) {
		for (Part part : parts) {
			if (part.v1 <= floor * STOREY && part.v2 >= floor * STOREY + 2) {
				return part;
			}
		}
		return parts.getFirst();
	}

	/** Stairs along the back wall to this floor. Small houses have a ladder. */
	private void climb(int floor) {
		Part room = parts.getFirst();
		int v = (floor - 1) * STOREY;
		int w = room.w2 - 1;
		int inner = room.u2 - room.u1 - 1;
		if (inner < 7) {
			int u = room.u2 - 1;
			for (int i = 1; i <= STOREY; i++) {
				at.set(u, v + i, w, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, Direction.WEST));
			}
			taken.add(key(floor - 1, u, w));
			taken.add(key(floor - 1, u - 1, w));
			taken.add(key(floor, u, w));
			taken.add(key(floor, u - 1, w));
			return;
		}
		// The next flight starts where this one began, so there is always room to turn.
		int from = room.u2 - 2;
		for (int i = 0; i < STOREY; i++) {
			int u = from - i;
			at.set(u, v + 1 + i, w, stairs(style.wood().stairs, Direction.WEST));
			if (i > 0) {
				at.set(u, v + i, w, hung(style.wood().stairs, Direction.EAST));
			}
			if (i < STOREY - 1) {
				at.set(u, v + STOREY, w, Blocks.AIR);
				at.set(u, v + STOREY + 1, w - 1, style.wood().fence);
				taken.add(key(floor, u, w - 1));
			}
			taken.add(key(floor - 1, u, w));
			taken.add(key(floor, u, w));
		}
		taken.add(key(floor - 1, from + 1, w));
		taken.add(key(floor, from - STOREY, w));
		at.set(from + 1, v + STOREY + 1, w, style.wood().fence);
		taken.add(key(floor, from + 1, w));
	}

	/** A cell beside a wall, and the side the wall is on. */
	private record Cell(int u, int w, Direction wall) {
	}

	private List<Cell> cells(int floor) {
		Part room = room(floor);
		List<Cell> cells = new ArrayList<>();
		for (int u = room.u1 + 1; u < room.u2; u++) {
			cells.add(new Cell(u, room.w1 + 1, Direction.NORTH));
			cells.add(new Cell(u, room.w2 - 1, Direction.SOUTH));
		}
		for (int w = room.w1 + 2; w < room.w2 - 1; w++) {
			cells.add(new Cell(room.u1 + 1, w, Direction.WEST));
			cells.add(new Cell(room.u2 - 1, w, Direction.EAST));
		}
		Collections.shuffle(cells, random);
		return cells;
	}

	private boolean open(int floor, int u, int w) {
		int v = floor * STOREY + 1;
		return !taken.contains(key(floor, u, w)) && at.isFree(u, v, w) && at.isFree(u, v + 1, w) && !at.isFree(u, v - 1, w);
	}

	private void take(int floor, int u, int w) {
		taken.add(key(floor, u, w));
	}

	/** Puts something against a free wall. {@code high}: it is two blocks high, so it must not stand before a window. */
	public BlockPos put(int floor, boolean high, java.util.function.BiConsumer<BlockPos, Direction> thing) {
		int v = floor * STOREY + 1;
		for (Cell cell : cells(floor)) {
			int wu = cell.u + cell.wall.getStepX();
			int ww = cell.w + cell.wall.getStepZ();
			if (open(floor, cell.u, cell.w) && !(high && at.get(wu, v + 1, ww) != null && at.get(wu, v + 1, ww).is(Blocks.GLASS_PANE)) && !(at.get(wu, v, ww) != null && at.get(wu, v, ww).getBlock() instanceof DoorBlock)
					&& !at.isFree(wu, v, ww)) {
				take(floor, cell.u, cell.w);
				thing.accept(new BlockPos(cell.u, v, cell.w), cell.wall.getOpposite());
				return at.pos(cell.u, v, cell.w);
			}
		}
		return null;
	}

	public void put(int floor, boolean high, BlockState low, BlockState up) {
		put(floor, high, (p, looks) -> {
			at.set(p.getX(), p.getY(), p.getZ(), face(low, looks));
			if (up != null) {
				at.set(p.getX(), p.getY() + 1, p.getZ(), face(up, looks));
			}
		});
	}

	private static BlockState face(BlockState state, Direction looks) {
		if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
			return state.setValue(BlockStateProperties.HORIZONTAL_FACING, looks);
		}
		return state.hasProperty(BlockStateProperties.FACING) ? state.setValue(BlockStateProperties.FACING, looks) : state;
	}

	/** A bed with its head to the wall. The place counts as the home of a citizen. */
	public BlockPos bed(int floor, Block color) {
		int v = floor * STOREY + 1;
		for (Cell cell : cells(floor)) {
			int u2 = cell.u - cell.wall.getStepX();
			int w2 = cell.w - cell.wall.getStepZ();
			if (open(floor, cell.u, cell.w) && open(floor, u2, w2)) {
				take(floor, cell.u, cell.w);
				take(floor, u2, w2);
				BlockState bed = color.defaultBlockState().setValue(HorizontalDirectionalBlock.FACING, cell.wall);
				at.set(cell.u, v, cell.w, bed.setValue(BedBlock.PART, BedPart.HEAD));
				at.set(u2, v, w2, bed.setValue(BedBlock.PART, BedPart.FOOT));
				return at.pos(u2, v, w2);
			}
		}
		return null;
	}

	/** A table with chairs somewhere in the middle of the room. */
	public void table(int floor) {
		Part room = room(floor);
		int v = floor * STOREY + 1;
		for (int i = 0; i < 12; i++) {
			int u = room.u1 + 2 + random.nextInt(Math.max(1, room.u2 - room.u1 - 3));
			int w = room.w1 + 2 + random.nextInt(Math.max(1, room.w2 - room.w1 - 3));
			if (open(floor, u, w) && open(floor, u + 1, w) && open(floor, u - 1, w)) {
				at.set(u, v, w, style.wood().fence);
				at.set(u, v + 1, w, style.carpet());
				at.set(u + 1, v, w, stairs(style.wood().stairs, Direction.EAST));
				at.set(u - 1, v, w, stairs(style.wood().stairs, Direction.WEST));
				take(floor, u, w);
				take(floor, u + 1, w);
				take(floor, u - 1, w);
				return;
			}
		}
	}

	/** A lamp under the ceiling or, in the uppermost floor, on a beam. */
	public void light(int floor) {
		light(floor, 0);
	}

	/** @param beside blocks from the middle, so that no lamp hangs before the face of somebody */
	private void light(int floor, int beside) {
		Part room = room(floor);
		int v = floor * STOREY + 3;
		for (int w = room.w1 + 2; w < room.w2; w += 4) {
			int u = (room.u1 + room.u2) / 2 + beside;
			if (floor == floors - 1) {
				for (int i = room.u1 + 1; i < room.u2; i++) {
					if (at.isFree(i, v + 1, w)) {
						at.set(i, v + 1, w, beam(style.wood().stripped, Direction.Axis.X));
					}
				}
			}
			at.add(u, v, w, Style.LAMP);
		}
	}

	/** A fireplace at the wall and its chimney through the roof. */
	public void chimney() {
		Part room = parts.getFirst();
		int u = random.nextBoolean() ? room.u1 + 1 : room.u2 - 1;
		int w = Math.min(room.w1 + 3, room.w2 - 3);
		if (!open(0, u, w)) {
			return;
		}
		for (int floor = 0; floor < floors; floor++) {
			take(floor, u, w);
		}
		int top = 0;
		for (Part part : parts) {
			if (part.ridge != Ridge.NONE && part.holds(u, w, 0)) {
				int half = (part.ridge == Ridge.DEEP ? part.u2 - part.u1 : part.w2 - part.w1) / 2;
				top = Math.max(top, part.v2 + 1 + Math.max(part.up(u, w) + 3, half * style.slope() - 1));
			}
		}
		for (int v = 3; v <= top; v++) {
			at.set(u, v, w, style.chimney());
		}
		at.set(u, 2, w, Blocks.IRON_BARS);
		at.set(u, 1, w, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.FACING, Direction.NORTH));
		at.set(u, top + 1, w, style.chimneyTop());
	}

	/** What stands in a usual home: something to cook, to work and to sleep. */
	public House live(int beds) {
		chimney();
		for (int floor = 0; floor < floors; floor++) {
			light(floor);
		}
		List<BlockPos> sleep = new ArrayList<>();
		for (int i = 0; i < beds; i++) {
			BlockPos bed = bed(Math.max(0, floors - 1 - i / 2), style.bed());
			if (bed != null) {
				sleep.add(bed);
			}
		}
		table(0);
		put(0, false, Blocks.CRAFTING_TABLE.defaultBlockState(), null);
		put(0, true, Blocks.BARREL.defaultBlockState(), Blocks.BARREL.defaultBlockState());
		put(0, false, Blocks.SMOKER.defaultBlockState(), null);
		put(0, false, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3), null);
		for (int floor = 0; floor < floors; floor++) {
			extra(floor);
			extra(floor);
			if (floor > 0) {
				table(floor);
			}
		}
		for (BlockPos bed : sleep) {
			at.canvas().homes.add(new Canvas.Home(bed, at.pos(doorU, 1, -2)));
		}
		return this;
	}

	private void extra(int floor) {
		switch (random.nextInt(9)) {
			case 0 -> put(floor, true, Blocks.BOOKSHELF.defaultBlockState(), Blocks.BOOKSHELF.defaultBlockState());
			case 1 -> put(floor, false, Blocks.LOOM.defaultBlockState(), null);
			case 2 -> put(floor, false, style.wood().planks.defaultBlockState(), FLOWERS[random.nextInt(FLOWERS.length)].defaultBlockState());
			case 3 -> put(floor, false, Blocks.CARTOGRAPHY_TABLE.defaultBlockState(), null);
			case 4 -> put(floor, false, Blocks.DECORATED_POT.defaultBlockState(), null);
			case 5 -> put(floor, false, style.wood().stairs.defaultBlockState(), null);
			case 6 -> put(floor, true, Blocks.HAY_BLOCK.defaultBlockState(), Blocks.BARREL.defaultBlockState());
			case 7 -> put(floor, false, Blocks.BARREL.defaultBlockState(), Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
			default -> put(floor, true, Blocks.BOOKSHELF.defaultBlockState(), style.wood().slab.defaultBlockState());
		}
	}

	/** A counter across the room with somebody behind it, and goods along the walls. */
	public House shop(String who, Block... goods) {
		Part room = parts.getFirst();
		int w = room.w1 + (room.w2 - room.w1) / 2;
		int gate = room.u1 + 1;
		light(0, 2);
		for (int floor = 1; floor < floors; floor++) {
			light(floor);
		}
		for (int u = gate; u < room.u2; u++) {
			if (u == gate) {
				at.set(u, 1, w, style.wood().gate.defaultBlockState());
			} else {
				at.set(u, 1, w, hung(style.wood().stairs, Direction.SOUTH));
			}
			take(0, u, w);
			take(0, u, w + 1);
		}
		int mid = (room.u1 + room.u2) / 2;
		at.spot(who, mid, 1, w + 1, Direction.NORTH);
		at.canvas().places.put(who, at.pos(doorU, 1, -2));
		at.set(mid + 2, 2, w, Blocks.LANTERN);
		at.box(mid - 1, 1, room.w1 + 2, mid + 1, 1, w - 1, style.carpet());
		for (int i = 0; i < goods.length * 2; i++) {
			Block good = goods[i % goods.length];
			Block upper = goods[(i + 1) % goods.length];
			boolean stack = good.defaultBlockState().isSolidRender() && upper != Blocks.ANVIL;
			put(0, stack, good.defaultBlockState(), stack ? upper.defaultBlockState() : null);
		}
		for (int floor = 1; floor < floors; floor++) {
			BlockPos bed = bed(floor, style.bed());
			if (bed != null) {
				at.canvas().homes.add(new Canvas.Home(bed, at.pos(doorU, 1, -2)));
			}
			table(floor);
			extra(floor);
			extra(floor);
		}
		return this;
	}

	/** A sign over the door that hangs out into the street. */
	public House sign(String... lines) {
		int v = 3;
		int w = at.isFree(doorU, v, -1) ? -1 : 0;
		if (w == 0) {
			return this;
		}
		at.set(doorU, v, w, style.wood().sign.defaultBlockState().setValue(WallSignBlock.FACING, Direction.NORTH));
		at.canvas().signs.put(at.pos(doorU, v, w), lines);
		return this;
	}

	/** Colored cloth over the front of a shop. */
	public House awning(Block one, Block two) {
		Part room = parts.getFirst();
		for (int u = room.u1; u <= room.u2; u++) {
			Block block = (u - room.u1) % 2 == 0 ? one : two;
			if (Math.abs(u - doorU) > 1) {
				at.add(u, 3, -1, block.defaultBlockState());
				if (at.isFree(u, 3, -2)) {
					at.add(u, 3, -2, Style.topSlab(style.wood().slab));
				}
			}
		}
		return this;
	}

	public BlockState trapdoor(Direction looks) {
		return style.wood().trapdoor.defaultBlockState().setValue(TrapDoorBlock.FACING, looks).setValue(TrapDoorBlock.HALF, Half.TOP);
	}

	// ---- whole houses ----
	/** The forms a house can have. */
	public enum Form {
		COTTAGE, LONG, TALL, CORNER, MERCHANT
	}

	/** Builds the parts of a form in a lot of this size, with the door near the middle of the front. */
	public static House of(Canvas.Turned at, Style style, Random random, Form form, int wide, int deep) {
		House house = new House(at, style, random);
		int u = wide - 1;
		int w = deep - 1;
		int door = wide / 2;
		switch (form) {
			case COTTAGE -> {
				Ridge ridge = random.nextBoolean() ? Ridge.ALONG : Ridge.DEEP;
				house.part(0, 0, u, w, 0, 3, ridge);
				if (ridge == Ridge.ALONG && random.nextBoolean()) {
					// A small roof over the door.
					house.part(door - 2, 0, door + 2, w / 2, 0, 4, Ridge.DEEP);
				}
			}
			case LONG -> {
				house.part(0, 0, u, w, 0, 3, Ridge.NONE);
				house.part(0, -1, u, w, 4, 7, Ridge.ALONG);
				for (int d = 2; d + 4 <= u; d += 6) {
					house.part(d, -1, d + 4, w / 2, 4, 9, Ridge.DEEP);
				}
			}
			case TALL -> {
				house.part(0, 0, u, w, 0, 3, Ridge.NONE);
				house.part(0, -1, u, w, 4, 7, Ridge.DEEP);
			}
			case CORNER -> {
				house.part(0, 0, u, Math.min(w, 7), 0, 3, Ridge.NONE);
				house.part(0, -1, u, Math.min(w, 7), 4, 7, Ridge.ALONG);
				house.part(u - 6, 3, u, w, 0, 6, Ridge.DEEP);
				door = 2 + random.nextInt(Math.max(1, wide - 9));
			}
			default -> {
				house.part(0, 0, u, w, 0, 3, Ridge.NONE);
				house.part(0, -1, u, w, 4, 7, Ridge.NONE);
				house.part(0, -2, u, w, 8, 11, Ridge.DEEP);
			}
		}
		return house.build(door);
	}
}
