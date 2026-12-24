package io.github.crystalbound.city.plan;

import io.github.crystalbound.worldgen.arena.Shapes;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.block.state.properties.WallSide;

/**
 * The drawing board of a city: its ground and everything that stands on it, in coordinates around its middle (y 0 is the ground at the gate).
 * It is filled once and then only read, so all threads of the world generation can use it.
 */
public final class Canvas {
	/** How far the board reaches from the middle, with the edge that blends into the land. */
	public static final int HALF = 256;
	public static final int LOW = -48;
	public static final int HIGH = 208;
	private static final int SIDE = HALF * 2;
	private static final int CELLS = SIDE / 16;
	private static final int LAYERS = (HIGH - LOW) / 16;
	public static final int DRY = Short.MIN_VALUE;

	/** What a place on the ground is already used for. */
	public static final byte FREE = 0;
	public static final byte STREET = 1;
	public static final byte HOUSE = 2;
	public static final byte WALL = 3;
	public static final byte WATER = 4;
	public static final byte FIELD = 5;
	public static final byte KEPT = 6;

	private final short[][] sections = new short[CELLS * CELLS * LAYERS][];
	private final List<BlockState> palette = new ArrayList<>();
	private final Map<BlockState, Integer> index = new IdentityHashMap<>();
	private final short[] ground = new short[SIDE * SIDE];
	private final short[] water = new short[SIDE * SIDE];
	private final short[] top = new short[SIDE * SIDE];
	private final byte[] use = new byte[SIDE * SIDE];
	private final boolean[] rock = new boolean[SIDE * SIDE];
	/** What the rock of mountains and cliffs is made of. */
	public Shapes.Paint stone = (x, y, z) -> Blocks.STONE.defaultBlockState();

	public final List<Spot> spots = new ArrayList<>();
	public final List<Home> homes = new ArrayList<>();
	/** Places on the streets where people walk. */
	public final List<BlockPos> walks = new ArrayList<>();
	/** Words for the signs, up to four lines each. */
	public final Map<BlockPos, String[]> signs = new java.util.HashMap<>();
	/** Blocks of this mod, which are only put in when the city is built. */
	public final Map<BlockPos, Thing> things = new java.util.HashMap<>();
	/** Special places by name, such as the gate or the bank. */
	public final Map<String, BlockPos> places = new java.util.HashMap<>();

	/** Somebody or something with a fixed place. {@code yaw} is where it looks. */
	public record Spot(String what, BlockPos pos, float yaw) {
	}

	/** @param number which boss a trophy stand shows */
	public record Thing(String what, Direction front, int number) {
	}

	/** Where a citizen sleeps, and the place in front of the door. */
	public record Home(BlockPos bed, BlockPos door) {
	}

	private java.util.Set<Long> columns;

	/** Whether one of the {@link #things} stands above this place. Only asked when the plan is complete. */
	public boolean hasThing(int x, int z) {
		java.util.Set<Long> known = columns;
		if (known == null) {
			known = new java.util.HashSet<>();
			for (BlockPos pos : things.keySet()) {
				known.add((long) pos.getX() << 32 | pos.getZ() & 0xFFFFFFFFL);
			}
			columns = known;
		}
		return known.contains((long) x << 32 | z & 0xFFFFFFFFL);
	}

	public Canvas() {
		palette.add(null);
		palette.add(Blocks.AIR.defaultBlockState());
		index.put(palette.get(1), 1);
		Arrays.fill(water, (short) DRY);
	}

	public static boolean inside(int x, int z) {
		return x >= -HALF && z >= -HALF && x < HALF && z < HALF;
	}

	private static int column(int x, int z) {
		return (z + HALF) * SIDE + x + HALF;
	}

	private int id(BlockState state) {
		Integer id = index.get(state);
		if (id == null) {
			id = palette.size();
			palette.add(state);
			index.put(state, id);
		}
		return id;
	}

	// ---- the ground ----
	public int ground(int x, int z) {
		return inside(x, z) ? ground[column(x, z)] : 0;
	}

	public void ground(int x, int z, int y) {
		if (inside(x, z)) {
			ground[column(x, z)] = (short) y;
		}
	}

	/** The level of the water here, or {@link #DRY}. */
	public int water(int x, int z) {
		return inside(x, z) ? water[column(x, z)] : DRY;
	}

	public void water(int x, int z, int y) {
		if (inside(x, z)) {
			water[column(x, z)] = (short) y;
		}
	}

	/** The uppermost block of the ground. Null means grass, or rock where the ground is rock. */
	public BlockState top(int x, int z) {
		return inside(x, z) ? palette.get(top[column(x, z)] & 0xFFFF) : null;
	}

	public void top(int x, int z, BlockState state) {
		if (inside(x, z)) {
			top[column(x, z)] = (short) id(state);
		}
	}

	public boolean rock(int x, int z) {
		return inside(x, z) && rock[column(x, z)];
	}

	public void rock(int x, int z, boolean is) {
		if (inside(x, z)) {
			rock[column(x, z)] = is;
		}
	}

	public byte use(int x, int z) {
		return inside(x, z) ? use[column(x, z)] : KEPT;
	}

	public void use(int x, int z, byte what) {
		if (inside(x, z)) {
			use[column(x, z)] = what;
		}
	}

	/** Whether nothing stands in this area yet. */
	public boolean free(int x1, int z1, int x2, int z2) {
		for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
			for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
				if (use(x, z) != FREE) {
					return false;
				}
			}
		}
		return true;
	}

	public void use(int x1, int z1, int x2, int z2, byte what) {
		for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
			for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
				use(x, z, what);
			}
		}
	}

	/** The block of the ground itself, without what was drawn on top. Null above it. */
	public BlockState earth(int x, int y, int z) {
		int g = ground(x, z);
		if (y > g) {
			return y <= water(x, z) ? Blocks.WATER.defaultBlockState() : null;
		}
		BlockState up = y == g ? top(x, z) : null;
		if (up != null) {
			return up;
		}
		if (rock(x, z)) {
			return stone.at(x, y, z);
		}
		if (y == g) {
			return (g < water(x, z) ? Blocks.DIRT : Blocks.GRASS_BLOCK).defaultBlockState();
		}
		return y > g - 4 ? Blocks.DIRT.defaultBlockState() : stone.at(x, y, z);
	}

	// ---- the blocks ----
	/** What was drawn here: null for nothing, air where something was cut out. */
	public BlockState get(int x, int y, int z) {
		if (!inside(x, z) || y < LOW || y >= HIGH) {
			return null;
		}
		short[] section = sections[section(x, y, z)];
		return section == null ? null : palette.get(section[cell(x, y, z)] & 0xFFFF);
	}

	/** What will stand here in the end, never null. */
	public BlockState look(int x, int y, int z) {
		BlockState state = get(x, y, z);
		if (state == null) {
			state = earth(x, y, z);
		}
		return state == null ? Blocks.AIR.defaultBlockState() : state;
	}

	public boolean isFree(int x, int y, int z) {
		return look(x, y, z).isAir();
	}

	private static int section(int x, int y, int z) {
		return ((y - LOW >> 4) * CELLS + (z + HALF >> 4)) * CELLS + (x + HALF >> 4);
	}

	private static int cell(int x, int y, int z) {
		return (y & 15) << 8 | (z & 15) << 4 | x & 15;
	}

	public void set(int x, int y, int z, BlockState state) {
		if (inside(x, z) && y >= LOW && y < HIGH) {
			int at = section(x, y, z);
			if (sections[at] == null) {
				sections[at] = new short[4096];
			}
			sections[at][cell(x, y, z)] = (short) id(state);
		}
	}

	public void set(int x, int y, int z, Block block) {
		set(x, y, z, block.defaultBlockState());
	}

	/** Only where nothing stands. */
	public void add(int x, int y, int z, BlockState state) {
		if (isFree(x, y, z)) {
			set(x, y, z, state);
		}
	}

	public void box(int x1, int y1, int z1, int x2, int y2, int z2, Shapes.Paint paint) {
		for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++) {
			for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) {
				for (int y = y1; y <= y2; y++) {
					BlockState state = paint.at(x, y, z);
					if (state != null) {
						set(x, y, z, state);
					}
				}
			}
		}
	}

	public void box(int x1, int y1, int z1, int x2, int y2, int z2, Block block) {
		BlockState state = block.defaultBlockState();
		box(x1, y1, z1, x2, y2, z2, (x, y, z) -> state);
	}

	/** From the ground up to this height. Things that stand on a slope get their feet with it. */
	public void foot(int x, int y, int z, Shapes.Paint paint) {
		for (int i = Math.min(ground(x, z), y); i <= y; i++) {
			set(x, i, z, paint.at(x, i, z));
		}
	}

	/** A drawing board that is moved and turned: u to the right, v up, w away from the viewer. Without a turn u is east and w is south. */
	public final class Turned {
		public final int x;
		public final int y;
		public final int z;
		public final Rotation turn;

		private Turned(int x, int y, int z, Rotation turn) {
			this.x = x;
			this.y = y;
			this.z = z;
			this.turn = turn;
		}

		public int x(int u, int w) {
			return x + switch (turn) {
				case NONE -> u;
				case CLOCKWISE_90 -> -w;
				case CLOCKWISE_180 -> -u;
				case COUNTERCLOCKWISE_90 -> w;
			};
		}

		public int z(int u, int w) {
			return z + switch (turn) {
				case NONE -> w;
				case CLOCKWISE_90 -> u;
				case CLOCKWISE_180 -> -w;
				case COUNTERCLOCKWISE_90 -> -u;
			};
		}

		public BlockPos pos(int u, int v, int w) {
			return new BlockPos(x(u, w), y + v, z(u, w));
		}

		public Direction side(Direction local) {
			return turn.rotate(local);
		}

		public float yaw(Direction local) {
			return side(local).toYRot();
		}

		public Canvas canvas() {
			return Canvas.this;
		}

		public void set(int u, int v, int w, BlockState state) {
			Canvas.this.set(x(u, w), y + v, z(u, w), state.rotate(turn));
		}

		public void set(int u, int v, int w, Block block) {
			set(u, v, w, block.defaultBlockState());
		}

		public void add(int u, int v, int w, BlockState state) {
			Canvas.this.add(x(u, w), y + v, z(u, w), state.rotate(turn));
		}

		public BlockState get(int u, int v, int w) {
			return Canvas.this.get(x(u, w), y + v, z(u, w));
		}

		public boolean isFree(int u, int v, int w) {
			return Canvas.this.isFree(x(u, w), y + v, z(u, w));
		}

		public void box(int u1, int v1, int w1, int u2, int v2, int w2, Block block) {
			BlockState state = block.defaultBlockState();
			box(u1, v1, w1, u2, v2, w2, (x, y, z) -> state);
		}

		/** The paint gets the coordinates of the whole city. */
		public void box(int u1, int v1, int w1, int u2, int v2, int w2, Shapes.Paint paint) {
			for (int u = u1; u <= u2; u++) {
				for (int w = w1; w <= w2; w++) {
					for (int v = v1; v <= v2; v++) {
						set(u, v, w, paint);
					}
				}
			}
		}

		public void set(int u, int v, int w, Shapes.Paint paint) {
			BlockState state = paint.at(x(u, w), y + v, z(u, w));
			if (state != null) {
				set(u, v, w, state);
			}
		}

		public void foot(int u, int v, int w, Shapes.Paint paint) {
			Canvas.this.foot(x(u, w), y + v, z(u, w), paint);
		}

		public void spot(String what, int u, int v, int w, Direction looks) {
			spots.add(new Spot(what, pos(u, v, w), yaw(looks)));
		}

		public Turned move(int u, int v, int w) {
			return new Turned(x(u, w), y + v, z(u, w), turn);
		}

		public Turned turn(Rotation more) {
			return new Turned(x, y, z, turn.getRotated(more));
		}
	}

	public Turned at(int x, int y, int z, Rotation turn) {
		return new Turned(x, y, z, turn);
	}

	/** The front looks to this side. */
	public Turned at(int x, int y, int z, Direction front) {
		return new Turned(x, y, z, switch (front) {
			case EAST -> Rotation.CLOCKWISE_90;
			case SOUTH -> Rotation.CLOCKWISE_180;
			case WEST -> Rotation.COUNTERCLOCKWISE_90;
			default -> Rotation.NONE;
		});
	}

	// ---- the last step ----
	/** Joins fences, walls, panes and stairs with what stands beside them. */
	public void join() {
		for (int i = 0; i < sections.length; i++) {
			short[] section = sections[i];
			if (section == null) {
				continue;
			}
			int x0 = (i % CELLS << 4) - HALF;
			int z0 = (i / CELLS % CELLS << 4) - HALF;
			int y0 = (i / CELLS / CELLS << 4) + LOW;
			for (int c = 0; c < 4096; c++) {
				if (section[c] == 0) {
					continue;
				}
				BlockState state = palette.get(section[c] & 0xFFFF);
				int x = x0 + (c & 15);
				int y = y0 + (c >> 8);
				int z = z0 + (c >> 4 & 15);
				BlockState joined = switch (state.getBlock()) {
					case CrossCollisionBlock block -> cross(state, block, x, y, z);
					case WallBlock block -> wall(state, x, y, z);
					case StairBlock block -> state.setValue(StairBlock.SHAPE, shape(state, x, y, z));
					default -> state;
				};
				if (joined != state) {
					section[c] = (short) id(joined);
				}
			}
		}
	}

	private BlockState beside(int x, int y, int z, Direction side) {
		return look(x + side.getStepX(), y, z + side.getStepZ());
	}

	private static boolean isFull(BlockState state, Direction side) {
		return !(state.getBlock() instanceof LeavesBlock) && state.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, side.getOpposite());
	}

	private BlockState cross(BlockState state, CrossCollisionBlock block, int x, int y, int z) {
		boolean fence = block instanceof FenceBlock;
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockState other = beside(x, y, z, side);
			Block next = other.getBlock();
			boolean joins = isFull(other, side) || (fence ? next instanceof FenceBlock || next instanceof FenceGateBlock && FenceGateBlock.connectsToDirection(other, side)
					: next instanceof IronBarsBlock || next instanceof WallBlock);
			state = state.setValue(CrossCollisionBlock.PROPERTY_BY_DIRECTION.get(side), joins);
		}
		return state;
	}

	private BlockState wall(BlockState state, int x, int y, int z) {
		BlockState above = look(x, y + 1, z);
		boolean covered = above.isFaceSturdy(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, Direction.DOWN);
		int sides = 0;
		boolean[] joins = new boolean[4];
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockState other = beside(x, y, z, side);
			Block next = other.getBlock();
			boolean join = isFull(other, side) || next instanceof WallBlock || next instanceof IronBarsBlock || next instanceof FenceGateBlock && FenceGateBlock.connectsToDirection(other, side);
			joins[side.get2DDataValue()] = join;
			sides += join ? 1 : 0;
			boolean tall = covered || above.getBlock() instanceof WallBlock && look(x + side.getStepX(), y + 1, z + side.getStepZ()).getBlock() instanceof WallBlock;
			state = state.setValue(WallBlock.PROPERTY_BY_DIRECTION.get(side), !join ? WallSide.NONE : tall ? WallSide.TALL : WallSide.LOW);
		}
		boolean straight = sides == 2 && joins[0] == joins[2] || sides == 4;
		return state.setValue(WallBlock.UP, !straight || !above.isAir() && !covered);
	}

	private StairsShape shape(BlockState state, int x, int y, int z) {
		Direction facing = state.getValue(StairBlock.FACING);
		BlockState behind = beside(x, y, z, facing);
		if (StairBlock.isStairs(behind) && behind.getValue(StairBlock.HALF) == state.getValue(StairBlock.HALF)) {
			Direction other = behind.getValue(StairBlock.FACING);
			if (other.getAxis() != facing.getAxis() && turns(state, x, y, z, other.getOpposite())) {
				return other == facing.getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
			}
		}
		BlockState front = beside(x, y, z, facing.getOpposite());
		if (StairBlock.isStairs(front) && front.getValue(StairBlock.HALF) == state.getValue(StairBlock.HALF)) {
			Direction other = front.getValue(StairBlock.FACING);
			if (other.getAxis() != facing.getAxis() && turns(state, x, y, z, other)) {
				return other == facing.getCounterClockWise() ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
			}
		}
		return StairsShape.STRAIGHT;
	}

	private boolean turns(BlockState state, int x, int y, int z, Direction side) {
		BlockState other = beside(x, y, z, side);
		return !StairBlock.isStairs(other) || other.getValue(StairBlock.FACING) != state.getValue(StairBlock.FACING) || other.getValue(StairBlock.HALF) != state.getValue(StairBlock.HALF);
	}
}
