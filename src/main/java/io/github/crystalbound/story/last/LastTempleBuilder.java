package io.github.crystalbound.story.last;

import static net.minecraft.world.level.block.Blocks.*;

import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.temple.TemplePalette;
import io.github.crystalbound.story.temple.TempleStatue;
import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import it.unimi.dsi.fastutil.objects.Reference2IntOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StairsShape;

/** Builds the blocks of the {@link LastTemplePlan}. Heights called {@code top} are where feet stand, all others are blocks. */
final class LastTempleBuilder {
	private static final int FLOOR = LastTemplePlan.FLOOR;
	private static final int WIDE = LastTemplePlan.WIDE;
	private static final int NORTH = LastTemplePlan.NORTH;
	private static final int LONG = LastTemplePlan.SOUTH - NORTH + 1;
	private static final int HIGH = LastTemplePlan.HEIGHT + 1;
	/** Half of the width of the building below the tower, and the floor of its roof. */
	private static final int BODY = 28;
	private static final int ROOF = 33;
	/** Middle of the two stairs to the roof. */
	private static final int WELL_X = 21;
	private static final int WELL_Z = -22;
	/** Floors of the two broken tiers above the roof. */
	private static final int SECOND = 43;
	private static final int THIRD = 52;
	private static final int PIECES = 10;

	private static final BlockState AIR_STATE = AIR.defaultBlockState();
	private static final Paint GOLD = Shapes.blend(TemplePalette.GOLD);
	private static final Paint STONE = Shapes.blend(DEEPSLATE_BRICKS, DEEPSLATE_TILES, CRACKED_DEEPSLATE_BRICKS, POLISHED_DEEPSLATE);
	private static final Paint DARK = Shapes.blend(DEEPSLATE_TILES, POLISHED_DEEPSLATE, CRACKED_DEEPSLATE_TILES);
	private static final Paint RIB = Shapes.blend(POLISHED_DEEPSLATE, DEEPSLATE_BRICKS);
	private static final Paint STATUE = Shapes.blend(STONE_BRICKS, POLISHED_ANDESITE, COBBLESTONE, CRACKED_STONE_BRICKS);
	private static final Paint ROAD = Shapes.blend(COBBLED_DEEPSLATE, DEEPSLATE_BRICKS, POLISHED_DEEPSLATE, COBBLESTONE);
	private static final Paint GROUND = Shapes.stains(7, COBBLED_DEEPSLATE, GRAVEL, COBBLED_DEEPSLATE, DEEPSLATE_TILES, PACKED_MUD);
	private static final Paint STARS = Shapes.speck(Shapes.blend(BLUE_CONCRETE, SCULK, LAPIS_BLOCK, BLACK_CONCRETE), SEA_LANTERN, 11);
	/** The colours of the bosses, in their order. */
	private static final Block[] GEMS = {ORANGE_STAINED_GLASS, WHITE_STAINED_GLASS, BLUE_STAINED_GLASS, LIGHT_GRAY_STAINED_GLASS, GREEN_STAINED_GLASS, YELLOW_STAINED_GLASS, LIGHT_BLUE_STAINED_GLASS,
			LIME_STAINED_GLASS, RED_STAINED_GLASS, CYAN_STAINED_GLASS, PURPLE_STAINED_GLASS, PINK_STAINED_GLASS};

	/** 0 stands for the landscape. */
	private final short[] blocks = new short[(WIDE * 2 + 1) * LONG * HIGH];
	private final List<BlockState> states = new ArrayList<>();
	private final Reference2IntOpenHashMap<BlockState> numbers = new Reference2IntOpenHashMap<>();

	LastTempleBuilder() {
		states.add(null);
		ground();
		pillars();
		podium();
		body();
		tower();
		upper();
		pieces();
		debris();
		ring(57, 23, 0.2, 0.1, 2.2, 5.6);
		ring(95, 12, -0.22, 0.12, -0.6, 4.0);
		road();
		stair();
		camp();
		hall();
		climb();
	}

	// ---- blocks ----
	private static int index(int x, int y, int z) {
		return ((x + WIDE) * LONG + z - NORTH) * HIGH + y;
	}

	private static boolean isInside(int x, int y, int z) {
		return Math.abs(x) <= WIDE && z >= NORTH && z < NORTH + LONG && y >= 0 && y < HIGH;
	}

	BlockState get(int x, int y, int z) {
		return isInside(x, y, z) ? states.get(blocks[index(x, y, z)]) : null;
	}

	private void set(int x, int y, int z, BlockState state) {
		if (isInside(x, y, z)) {
			int number = numbers.getInt(state);
			if (number == 0) {
				number = states.size();
				numbers.put(state, number);
				states.add(state);
			}
			blocks[index(x, y, z)] = (short) number;
		}
	}

	private void set(int x, int y, int z, Paint paint) {
		set(x, y, z, paint.at(x, y, z));
	}

	private void set(int x, int y, int z, Block block) {
		set(x, y, z, block.defaultBlockState());
	}

	private boolean isSolid(int x, int y, int z) {
		BlockState state = get(x, y, z);
		return state != null && !state.isAir();
	}

	private void fill(int x1, int y1, int z1, int x2, int y2, int z2, Paint paint) {
		for (int x = x1; x <= x2; x++) {
			for (int z = z1; z <= z2; z++) {
				for (int y = y1; y <= y2; y++) {
					set(x, y, z, paint);
				}
			}
		}
	}

	private void clear(int x1, int y1, int z1, int x2, int y2, int z2) {
		fill(x1, y1, z1, x2, y2, z2, (x, y, z) -> AIR_STATE);
	}

	/** The same on the left and on the right. */
	private void both(int x1, int y1, int z1, int x2, int y2, int z2, Paint paint) {
		fill(x1, y1, z1, x2, y2, z2, paint);
		fill(-x2, y1, z1, -x1, y2, z2, paint);
	}

	private void bothClear(int x1, int y1, int z1, int x2, int y2, int z2) {
		both(x1, y1, z1, x2, y2, z2, (x, y, z) -> AIR_STATE);
	}

	/** The outline of a rectangle. */
	private void frame(int x1, int z1, int x2, int z2, int y, Paint paint) {
		fill(x1, y, z1, x2, y, z1, paint);
		fill(x1, y, z2, x2, y, z2, paint);
		fill(x1, y, z1, x1, y, z2, paint);
		fill(x2, y, z1, x2, y, z2, paint);
	}

	/** An outline of stairs that lead up to the middle. */
	private void steps(int half, int y, Block stairs) {
		BlockState state = stairs.defaultBlockState();
		for (int i = -half; i <= half; i++) {
			set(i, y, -half, state.setValue(StairBlock.FACING, Direction.SOUTH));
			set(half, y, i, state.setValue(StairBlock.FACING, Direction.WEST));
			set(i, y, half, state.setValue(StairBlock.FACING, Direction.NORTH));
			set(-half, y, i, state.setValue(StairBlock.FACING, Direction.EAST));
		}
		BlockState corner = state.setValue(StairBlock.SHAPE, StairsShape.OUTER_RIGHT);
		set(-half, y, -half, corner.setValue(StairBlock.FACING, Direction.EAST));
		set(half, y, -half, corner.setValue(StairBlock.FACING, Direction.SOUTH));
		set(half, y, half, corner.setValue(StairBlock.FACING, Direction.WEST));
		set(-half, y, half, corner.setValue(StairBlock.FACING, Direction.NORTH));
	}

	/** Something to stand on that ends at a height with halves. */
	private void step(int x, double top, int z, Paint paint, Block slab) {
		int y = (int) Math.floor(top);
		if (top - y >= 0.5) {
			set(x, y, z, slab);
		}
		set(x, y - 1, z, paint);
	}

	// ---- in front of the temple ----
	private void ground() {
		for (int x = -WIDE; x <= WIDE; x++) {
			for (int z = NORTH; z <= LastTemplePlan.SOUTH; z++) {
				if (LastTemplePlan.outside(x, z) <= 0) {
					set(x, 0, z, GROUND);
				}
			}
		}
	}

	private void road() {
		both(0, 0, NORTH + 2, 6, 0, -66, ROAD);
		both(7, 0, NORTH + 2, 7, 0, -66, DARK);
		both(11, 1, -92, 19, 2, -63, STONE);
		frame(11, -92, 19, -63, 2, GOLD);
		frame(-19, -92, -11, -63, 2, GOLD);
		for (int row = 0; row < LastTemplePlan.ROWS.length; row++) {
			int z = LastTemplePlan.ROWS[row];
			int top = LastTemplePlan.stair(z);
			if (top > 0) {
				both(10, 1, z - 4, 20, top, z + 4, STONE);
				both(10, 1, z - 4, 10, top - 1, z - 4, RIB);
				both(20, 1, z - 4, 20, top - 1, z - 4, RIB);
				frame(10, z - 4, 20, z + 4, top, GOLD);
				frame(-20, z - 4, -10, z + 4, top, GOLD);
			}
			for (int side = -1; side <= 1; side += 2) {
				StoryBoss boss = StoryBoss.values()[row * 2 + (side + 1) / 2];
				int base = Math.max(top, 2) + 1;
				for (BlockPos pos : TempleStatue.stone(boss, 12, 4, -side, 0)) {
					if (Math.abs(pos.getZ()) <= 3 && Math.abs(pos.getX()) <= 4) {
						set(15 * side + pos.getX(), base + pos.getY(), z + pos.getZ(), STATUE);
					}
				}
				BlockPos lamp = LastTemplePlan.lamp(row, side);
				if (top == 0) {
					set(lamp.getX(), 1, z, GOLD);
					set(lamp.getX(), 2, z, POLISHED_BASALT);
					set(lamp.getX(), 3, z, GOLD);
				} else {
					set(lamp.getX(), lamp.getY() - 1, z, GOLD);
				}
				set(lamp.getX(), lamp.getY(), z, ModBlocks.STORY_LAMP);
			}
		}
		for (int z : new int[] {-91, -84, -77, -70}) {
			banner(9, z);
			banner(-9, z);
		}
	}

	/** Cloth in blue and gold, which hangs from a pole over the edge of the road. */
	private void banner(int x, int z) {
		fill(x, 1, z, x, 7, z, Shapes.blend(DARK_OAK_FENCE));
		int in = x > 0 ? -1 : 1;
		for (int i = 0; i <= 2; i++) {
			set(x + in * i, 7, z, DARK_OAK_PLANKS);
			for (int y = i == 0 ? 7 : 4; y <= 6; y++) {
				set(x + in * i, y, z, (i + y) % 2 == 0 && y == 5 ? TemplePalette.GOLD : BLUE_WOOL);
			}
		}
	}

	private void stair() {
		BlockState step = DEEPSLATE_TILE_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
		for (int z = -65; z <= -44; z++) {
			int top = LastTemplePlan.stair(z);
			boolean rises = top > LastTemplePlan.stair(z - 1);
			for (int x = -9; x <= 9; x++) {
				boolean wall = Math.abs(x) >= 8;
				fill(x, 0, z, x, wall ? top : top - 1, z, STONE);
				if (wall) {
					set(x, top + 1, z, GOLD);
				} else if (rises) {
					set(x, top, z, step);
				} else {
					set(x, top, z, Math.abs(x) == 7 ? GOLD : DARK);
				}
			}
		}
		for (int row = 4; row < 6; row++) {
			for (int side = -1; side <= 1; side += 2) {
				set(LastTemplePlan.lamp(row, side).getX(), LastTemplePlan.lamp(row, side).getY(), LastTemplePlan.ROWS[row], ModBlocks.STORY_LAMP);
			}
		}
		// Great lamps at the lower end
		both(8, 1, -66, 9, 4, -65, RIB);
		both(8, 5, -66, 9, 5, -65, GOLD);
		both(8, 6, -66, 9, 7, -65, Shapes.blend(SEA_LANTERN));
	}

	private void camp() {
		// Middle, whether the ridge leads to the south, and the height
		int[][] tents = {{14, -96, 0}, {24, -96, 1}, {33, -95, 1}, {27, -87, 0}, {33, -80, 1}, {25, -78, 1}, {31, -70, 0}, {24, -68, 1}};
		for (int[] tent : tents) {
			tent(tent[0], tent[1], tent[2] == 1);
			tent(-tent[0], tent[1], tent[2] == 1);
		}
		int[][] fires = {{19, -92}, {27, -82}, {8, -96}, {28, -74}};
		for (int[] fire : fires) {
			for (int side = -1; side <= 1; side += 2) {
				int x = fire[0] * side;
				frame(x - 1, fire[1] - 1, x + 1, fire[1] + 1, 0, DARK);
				set(x, 1, fire[1], CAMPFIRE);
				set(x + 2, 1, fire[1], STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.Z));
			}
		}
		// Mats for those who kneel before the temple
		for (int z : new int[] {-97, -94}) {
			for (int x = -4; x <= 4; x += 2) {
				set(x, 1, z, x % 4 == 0 ? BLUE_CARPET : YELLOW_CARPET);
			}
		}
		int[][] stores = {{18, -97}, {29, -93}, {29, -77}, {22, -73}, {34, -74}};
		for (int[] store : stores) {
			for (int side = -1; side <= 1; side += 2) {
				set(store[0] * side, 1, store[1], BARREL);
				set(store[0] * side + 1, 1, store[1], side > 0 ? BARREL : BOOKSHELF);
				set(store[0] * side, 2, store[1], side > 0 ? LANTERN : SOUL_LANTERN);
			}
		}
	}

	/** Two sloping sides, open at both ends. */
	private void tent(int x, int z, boolean toSouth) {
		boolean blue = Shapes.hash(x, 5, z) % 5 < 3;
		for (int along = -3; along <= 3; along++) {
			for (int side = -3; side <= 3; side++) {
				int px = x + (toSouth ? side : along);
				int pz = z + (toSouth ? along : side);
				int y = 4 - Math.abs(side);
				boolean edge = Math.abs(along) == 3;
				set(px, y, pz, side == 0 || edge ? TemplePalette.GOLD : blue ? BLUE_WOOL : BIRCH_PLANKS);
				if (Math.abs(side) == 1 && along == 2) {
					set(px, 1, pz, blue ? LIGHT_GRAY_CARPET : BLUE_CARPET);
				}
			}
			if (Math.abs(along) == 3) {
				fill(toSouth ? x : x + along, 1, toSouth ? z + along : z, toSouth ? x : x + along, 3, toSouth ? z + along : z, Shapes.blend(DARK_OAK_FENCE));
			}
		}
	}

	/** Dark rocks like the pipes of an organ on both sides of the temple. */
	private void pillars() {
		for (int i = 0; i < 26; i++) {
			int side = i % 2 == 0 ? 1 : -1;
			int x = side * (38 + Shapes.hash(i, 1, 0) % 9);
			int z = -32 + i / 2 * 5 + Shapes.hash(i, 2, 0) % 4 - 1;
			int half = 1 + Shapes.hash(i, 3, 0) % 2;
			int high = 16 + Shapes.hash(i, 4, 0) % 20 + (Math.abs(x) > 41 ? 18 : 0) - half * 2;
			for (int dx = -half - 2; dx <= half + 2; dx++) {
				for (int dz = -half - 2; dz <= half + 2; dz++) {
					int far = Math.max(Math.abs(dx), Math.abs(dz));
					int top = far > half ? (int) (high * (far == half + 1 ? 0.45 : 0.2) * (0.6 + Shapes.chance(x + dx, i, z + dz))) : high - (dx + dz + half * 2 & 1) - (far == half ? 3 : 0);
					if (Math.abs(x + dx) >= 36 && Math.abs(x + dx) <= 49) {
						fill(x + dx, 1, z + dz, x + dx, top, z + dz, STONE);
					}
				}
			}
		}
	}

	// ---- the building below the tower ----
	private void podium() {
		int half = BODY + 5;
		fill(-half, 0, -43, half, FLOOR, half, STONE);
		// The lower part stands a little further out.
		for (int y : new int[] {1, 7, FLOOR}) {
			Paint paint = y == 1 ? DARK : GOLD;
			frame(-half - 1, -44, half + 1, half + 1, y, paint);
		}
		for (int i = -half - 1; i <= half + 1; i++) {
			if (Math.floorMod(i, 6) < 2) {
				fill(i, 1, -44, i, FLOOR, -44, RIB);
				fill(i, 1, half + 1, i, FLOOR, half + 1, RIB);
			}
		}
		for (int z = -44; z <= half + 1; z++) {
			if (Math.floorMod(z, 6) < 2) {
				both(half + 1, 1, z, half + 1, FLOOR, z, RIB);
			}
		}
		frame(-half - 1, -44, half + 1, half + 1, FLOOR, GOLD);
		// The forecourt and the way around the building
		for (int x = -half; x <= half; x++) {
			for (int z = -43; z <= half; z++) {
				boolean line = Math.abs(x) == 8 || Math.abs(x) == 24 || z == -42 || z == -33;
				set(x, FLOOR, z, line ? DARK : ROAD);
			}
		}
		fill(-7, FLOOR, -43, 7, FLOOR, -29, Shapes.blend(LIGHT_BLUE_TERRACOTTA, POLISHED_ANDESITE, STONE_BRICKS));
		// Balustrade, open towards the stair
		frame(-half - 1, -44, half + 1, half + 1, FLOOR + 1, RIB);
		clear(-7, FLOOR + 1, -44, 7, FLOOR + 1, -44);
		fill(-7, FLOOR, -44, 7, FLOOR, -44, DARK);
		for (int[] post : new int[][] {{half + 1, -44}, {22, -44}, {9, -44}, {half + 1, -10}, {half + 1, 12}, {half + 1, half + 1}, {12, half + 1}}) {
			for (int side = -1; side <= 1; side += 2) {
				fill(post[0] * side, FLOOR + 1, post[1], post[0] * side, FLOOR + 3, post[1], RIB);
				set(post[0] * side, FLOOR + 4, post[1], GOLD);
				set(post[0] * side, FLOOR + 5, post[1], SEA_LANTERN);
			}
		}
		// A round place of its own for the stone
		BlockPos rest = LastTemplePlan.REST_STONE;
		for (int x = -2; x <= 2; x++) {
			for (int z = -2; z <= 2; z++) {
				set(rest.getX() + x, FLOOR, rest.getZ() + z, Math.max(Math.abs(x), Math.abs(z)) == 2 ? GOLD : STARS);
			}
		}
		set(rest.getX(), rest.getY(), rest.getZ(), ModBlocks.REST_STONE);
	}

	/** A block of ribs with a golden edge. The ribs stand out by one block. */
	private void tier(int half, int low, int high) {
		for (int x = -half; x <= half; x++) {
			for (int z = -half; z <= half; z++) {
				int out = Math.max(Math.abs(x), Math.abs(z));
				int along = Math.abs(x) == half ? z : x;
				boolean deep = out == half && Math.floorMod(along + 1, 5) > 2 && Math.abs(along) < half - 1;
				for (int y = low; y <= high; y++) {
					if (!deep || y == low || y >= high - 1) {
						set(x, y, z, out == half ? RIB : out == half - 1 ? DARK : STONE);
					}
				}
			}
		}
		frame(-half - 1, -half - 1, half + 1, half + 1, high, GOLD);
	}

	private void body() {
		tier(BODY, FLOOR + 1, ROOF);
		frame(-BODY - 1, -BODY - 1, BODY + 1, BODY + 1, ROOF - 3, GOLD);
		// Columns in front, with a beam on them
		for (int x : new int[] {6, 11, 16, 21, 26}) {
			both(x, FLOOR + 1, -32, x + 1, ROOF - 3, -31, RIB);
			both(x - 1, FLOOR + 1, -33, x + 2, FLOOR + 1, -30, DARK);
			both(x, FLOOR + 2, -32, x + 1, FLOOR + 2, -31, GOLD);
			both(x, ROOF - 4, -32, x + 1, ROOF - 4, -31, GOLD);
		}
		fill(-BODY - 1, ROOF - 2, -33, BODY + 1, ROOF, -29, STONE);
		fill(-BODY - 1, ROOF, -34, BODY + 1, ROOF, -34, GOLD);
		both(BODY + 2, ROOF, -34, BODY + 2, ROOF, -29, GOLD);
		fill(-BODY - 1, ROOF - 2, -33, BODY + 1, ROOF - 2, -33, GOLD);
		for (int x = -BODY; x <= BODY; x++) {
			set(x, ROOF - 1, -33, Math.floorMod(x, 4) < 2 ? STARS : DARK);
		}
		// Low walls around the roof
		frame(-BODY - 1, -33, BODY + 1, BODY + 1, ROOF + 1, RIB);
		fill(-BODY, ROOF, -BODY, BODY, ROOF, BODY, ROAD);
		for (int[] post : new int[][] {{BODY + 1, BODY + 1}, {BODY + 1, 0}, {10, BODY + 1}, {BODY + 1, -33}, {9, -33}}) {
			both(post[0], ROOF + 1, post[1], post[0], ROOF + 2, post[1], RIB);
			both(post[0], ROOF + 3, post[1], post[0], ROOF + 3, post[1], Shapes.blend(SEA_LANTERN));
		}
		// The gate with its frame, and the room behind it
		fill(-5, FLOOR + 1, -30, 5, FLOOR + 16, -27, DARK);
		both(4, FLOOR + 1, -30, 4, FLOOR + 15, -30, GOLD);
		fill(-4, FLOOR + 15, -30, 4, FLOOR + 15, -30, GOLD);
		clear(-3, FLOOR + 1, -30, 3, FLOOR + 14, -27);
		clear(-4, FLOOR + 1, -26, 4, FLOOR + 13, -23);
		LastTemplePlan.gate().forEach(pos -> set(pos.getX(), pos.getY(), pos.getZ(), ModBlocks.STAR_GATE));
		bothClear(0, FLOOR + 1, -26, 17, FLOOR + 5, -24);
		both(0, FLOOR, -26, 17, FLOOR, -24, Shapes.blend(LIGHT_BLUE_TERRACOTTA, POLISHED_ANDESITE));
		for (int x : new int[] {6, 11, 16}) {
			both(x, FLOOR + 3, -27, x, FLOOR + 3, -27, Shapes.blend(SEA_LANTERN));
			both(x, FLOOR + 2, -27, x, FLOOR + 2, -27, GOLD);
		}
		fill(-3, FLOOR + 1, -22, 3, FLOOR + 7, -22, STARS);
		both(2, FLOOR + 1, -22, 2, FLOOR + 5, -22, GOLD);
		fill(-2, FLOOR + 5, -22, 2, FLOOR + 5, -22, GOLD);
	}

	// ---- the way up ----
	private void climb() {
		for (int side = -1; side <= 1; side += 2) {
			well(side);
		}
		lane(14, 17, ROOF + 1, SECOND + 1, 1, SECOND);
		lane(8, 11, SECOND + 1, THIRD + 1, -1, THIRD);
		// Into the second tier from the south, and into the third from the north
		clear(-3, ROOF + 1, 18, 3, ROOF + 4, 20);
		clear(-1, ROOF + 5, 18, 2, ROOF + 6, 20);
		clear(-2, SECOND + 1, -14, 2, SECOND + 4, -12);
		both(3, SECOND + 1, -14, 3, SECOND + 5, -14, GOLD);
		fill(-3, SECOND + 5, -14, 3, SECOND + 5, -14, GOLD);
		clear(-4, THIRD + 1, 8, 4, THIRD + 5, 14);
	}

	/** A winding stair in one of the front corners, three times around. */
	private void well(int side) {
		int low = FLOOR + 1;
		int high = ROOF + 1;
		int steps = (high - low) * 2;
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				int x = (WELL_X + dx) * side;
				int z = WELL_Z + dz;
				boolean wall = Math.max(Math.abs(dx), Math.abs(dz)) == 4;
				if (wall || dx == 0 && dz == 0) {
					fill(x, wall ? high : low, z, x, high + 5, z, RIB);
				} else {
					clear(x, low, z, x, high + 4, z);
				}
				set(x, high + 5, z, wall ? GOLD : DARK);
			}
		}
		fill(WELL_X * side, high + 6, WELL_Z, WELL_X * side, high + 7, WELL_Z, RIB);
		set(WELL_X * side, high + 8, WELL_Z, SEA_LANTERN);
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				if (dx == 0 && dz == 0) {
					continue;
				}
				// From the inner side over the north
				double angle = Math.toDegrees(Math.atan2(-dz, -dx));
				angle = angle < 0 ? angle + 360 : angle;
				for (int turn = 0; turn <= 3; turn++) {
					double top = low + Math.min(steps, Math.floor((angle + 360 * turn) / 1080 * (steps + 1))) * 0.5;
					if (turn < 3 || angle < 62) {
						step((WELL_X + dx) * side, top, WELL_Z + dz, DARK, DEEPSLATE_TILE_SLAB);
					}
				}
			}
		}
		for (int y = low + 3; y < high + 3; y += 5) {
			set(WELL_X * side, y, WELL_Z, SEA_LANTERN);
		}
		int door = (WELL_X - 4) * side;
		clear(door, low, WELL_Z - 3, door, low + 3, WELL_Z - 2);
		clear(door, high, WELL_Z - 3, door, high + 3, WELL_Z - 1);
	}

	/**
	 * A way that leads up on both sides around the light, from one end of the tower to the other. Where it comes near the floor above, that floor is torn open.
	 *
	 * @param to 1 if it begins in the south
	 */
	private void lane(int in, int out, int low, int high, int to, int ceiling) {
		double middle = (in + out) / 2.0;
		double length = middle * 4;
		int steps = (high - low) * 2;
		for (int x = -out; x <= out; x++) {
			for (int z = -out; z <= out; z++) {
				int a = Math.abs(x);
				int b = z * to;
				if (Math.max(a, Math.abs(b)) < in) {
					continue;
				}
				double way = a >= Math.abs(b) ? middle * 2 - b : b > 0 ? a : length - a;
				double share = Math.clamp((way - 4) / (length - 8), 0, 1);
				double top = low + Math.round(share * steps) * 0.5;
				step(x, top, z, ROAD, COBBLED_DEEPSLATE_SLAB);
				boolean open = top > ceiling - 3.6;
				for (int y = (int) Math.ceil(top); y <= (open ? ceiling + 4 : ceiling - 1); y++) {
					set(x, y, z, AIR_STATE);
				}
				boolean lamp = Math.max(a, Math.abs(b)) == in && (a >= Math.abs(b) ? Math.abs(z) == 5 : a == 7);
				if (lamp) {
					int lx = a >= Math.abs(b) ? (a - 1) * Integer.signum(x) : x;
					int lz = a >= Math.abs(b) ? z : (Math.abs(z) - 1) * Integer.signum(z);
					set(lx, (int) Math.ceil(top) + 1, lz, SEA_LANTERN);
				}
			}
		}
	}

	private void tower() {
		tier(19, ROOF + 1, SECOND);
		fill(-18, SECOND, -18, 18, SECOND, 18, ROAD);
		tier(13, SECOND + 1, THIRD);
		fill(-12, THIRD, -12, 12, THIRD, 12, ROAD);
		// What is left of the walls above
		for (int x = -13; x <= 13; x++) {
			for (int z = -13; z <= 13; z++) {
				int out = Math.max(Math.abs(x), Math.abs(z));
				double far = Math.hypot(x, z);
				double wave = Shapes.noise(x / 3.0, 9, z / 3.0);
				if (out == 13) {
					fill(x, THIRD + 1, z, x, THIRD + (int) (wave * 7 - 1.5), z, RIB);
				} else if (far <= 7.6 && far > 6) {
					fill(x, THIRD + 1, z, x, THIRD + 4 + (int) (wave * 5), z, STONE);
				}
			}
		}
		// Broken places in the second tier
		for (int x = -20; x <= 20; x++) {
			for (int z = -20; z <= 20; z++) {
				int out = Math.max(Math.abs(x), Math.abs(z));
				for (int y = ROOF + 4; y <= SECOND && out >= 18; y++) {
					if (Shapes.noise(x / 4.0 + 7, y / 3.0, z / 4.0) > 0.74) {
						set(x, y, z, AIR_STATE);
					}
				}
			}
		}
	}

	/** The half that floats. */
	private void upper() {
		int base = LastTemplePlan.UPPER - 1;
		for (int x = -13; x <= 13; x++) {
			for (int z = -13; z <= 13; z++) {
				int out = Math.max(Math.abs(x), Math.abs(z));
				int around = Math.abs(x) + Math.abs(z);
				double far = Math.hypot(x, z);
				if (out > 13 || around > 19) {
					continue;
				}
				if (out == 13 || around == 19) {
					set(x, base, z, GOLD);
					set(x, base + 7, z, GOLD);
					continue;
				}
				boolean wall = out == 12 || around >= 17;
				boolean deep = wall && Math.floorMod((Math.abs(x) == 12 ? z : x) + 1, 5) > 2 && out == 12;
				for (int y = base; y <= base + 7; y++) {
					boolean hollow = y > base && y < base + 7 && out <= 9 && around <= 13;
					if (hollow || y == base && far <= 4.6) {
						set(x, y, z, AIR_STATE);
					} else if (!deep || y == base || y >= base + 6) {
						set(x, y, z, y == base && far <= 5.8 ? GOLD : y == base && out <= 9 ? ROAD : wall ? RIB : STONE);
					}
				}
				// Torn stones hang from it.
				if (far > 5.2) {
					int hang = (int) (Shapes.noise(x / 2.5, 21, z / 2.5) * 8 - Math.max(0, far - 8) * 0.7);
					fill(x, base - hang, z, x, base - 1, z, STONE);
				}
			}
		}
		for (int side = -1; side <= 1; side += 2) {
			for (int z = -8; z <= 8; z += 16) {
				set(4 * side, base + 3, z + Integer.signum(z), SEA_LANTERN);
				set(9 * side, base + 3, z / 2, SEA_LANTERN);
			}
		}
		// The way in, above the front of the temple
		fill(-2, base, -16, 2, base, -12, ROAD);
		fill(-1, base - 1, -15, 1, base - 1, -12, STONE);
		clear(-1, base + 1, -13, 1, base + 4, -10);
		tier(10, 71, 76);
		tier(8, 77, 82);
		tier(6, 83, 87);
		tier(4, 88, 92);
		tier(2, 93, 97);
		// Two corners have broken off.
		for (int x = -13; x <= 13; x++) {
			for (int z = -13; z <= 13; z++) {
				for (int y = 72; y <= 92; y++) {
					int out = Math.max(Math.abs(x), Math.abs(z));
					double hit = Math.min(Math.hypot(Math.hypot(x - 10, z + 9), (y - 75) * 0.9), Math.hypot(Math.hypot(x + 7, z - 6), (y - 85) * 0.8));
					if (out >= 3 && hit < 4 + Shapes.noise(x / 2.0, y / 2.0, z / 2.0) * 3 && isSolid(x, y, z)) {
						set(x, y, z, AIR_STATE);
					}
				}
			}
		}
		// The beacon makes a light that is seen from much further away than the one in the tower.
		fill(-1, 98, -1, 1, 98, 1, Shapes.blend(IRON_BLOCK));
		set(0, 99, 0, BEACON);
		set(0, 100, 0, LIGHT_BLUE_STAINED_GLASS);
		for (int i = 0; i < 4; i++) {
			fill(i < 2 ? 1 : -1, 99, i % 2 == 0 ? 1 : -1, i < 2 ? 1 : -1, 103, i % 2 == 0 ? 1 : -1, GOLD);
		}
		frame(-2, -2, 2, 2, 98, GOLD);
	}

	/** The middle of the top of one of the floating pieces, from the third tier in the south over the east to the way in. */
	static BlockPos piece(int i) {
		double angle = Math.toRadians(17 + i * (158.0 - 17) / (PIECES - 1));
		double far = 16.8 + (i % 3 - 1) * 0.6;
		return new BlockPos((int) Math.round(Math.sin(angle) * far), THIRD + 1 + i, (int) Math.round(Math.cos(angle) * far));
	}

	private void pieces() {
		for (int i = 0; i < PIECES; i++) {
			BlockPos at = piece(i);
			for (int x = -2; x <= 2; x++) {
				for (int z = -2; z <= 2; z++) {
					int out = Math.max(Math.abs(x), Math.abs(z));
					if (out == 2 && (i % 2 == 0 || Math.abs(x) + Math.abs(z) > 2 || Shapes.hash(x, i, z) % 3 > 0)) {
						continue;
					}
					set(at.getX() + x, at.getY(), at.getZ() + z, i % 4 == 1 && x == 0 ? GOLD : ROAD);
					int deep = Shapes.hash(at.getX() + x, i, at.getZ() + z) % 3 - out / 2;
					fill(at.getX() + x, at.getY() - deep, at.getZ() + z, at.getX() + x, at.getY() - 1, at.getZ() + z, STONE);
				}
			}
		}
	}

	private void debris() {
		for (int i = 0; i < 95; i++) {
			double angle = Shapes.chance(i, 1, 7) * Math.PI * 2;
			double far = 12 + Shapes.chance(i, 2, 7) * 15;
			int x = (int) Math.round(Math.sin(angle) * far);
			int z = (int) Math.round(Math.cos(angle) * far);
			int y = 47 + (int) (Shapes.chance(i, 3, 7) * 26);
			int size = Shapes.hash(i, 4, 7) % 4 == 0 ? 2 : Shapes.hash(i, 4, 7) % 4 == 1 ? 0 : 1;
			boolean free = Math.abs(x) + size > 5 || z > 0;
			for (int p = 0; p < PIECES; p++) {
				BlockPos at = piece(p);
				free &= Math.max(Math.abs(at.getX() - x), Math.abs(at.getZ() - z)) > 4 + size || y + size < at.getY() - 3 || y - size > at.getY() + 6;
			}
			for (int dx = -size - 1; dx <= size + 1 && free; dx++) {
				for (int dy = -size - 1; dy <= size + 1; dy++) {
					for (int dz = -size - 1; dz <= size + 1; dz++) {
						free &= !isSolid(x + dx, y + dy, z + dz);
					}
				}
			}
			if (free) {
				Paint paint = i % 9 == 0 ? GOLD : STONE;
				int more = size == 1 && i % 2 == 0 ? 0 : size;
				fill(x - size, y - more, z - more, x + size - (i % 3 == 0 && size > 0 ? 1 : 0), y + size, z + size, paint);
			}
		}
	}

	/** A tilted golden ring of which a part is missing. */
	private void ring(int y, double radius, double tiltX, double tiltZ, double from, double to) {
		for (double angle = from; angle < to; angle += 0.4 / radius) {
			for (double out = -0.5; out <= 0.6; out += 1) {
				double x = Math.sin(angle) * (radius + out);
				double z = Math.cos(angle) * (radius + out);
				set((int) Math.round(x), (int) Math.round(y + z * tiltX + x * tiltZ), (int) Math.round(z), GOLD);
			}
		}
	}

	// ---- the hall ----
	private void hall() {
		double wide = LastTemplePlan.HALL;
		for (int x = -20; x <= 20; x++) {
			for (int z = -20; z <= 20; z++) {
				double far = Math.hypot(x, z);
				if (far >= wide) {
					continue;
				}
				double torn = Shapes.noise(x / 2.5, 3, z / 2.5);
				double open = 8.6 + torn;
				int ceiling = far < 12 ? ROOF - 1 : far < 15 ? ROOF - 2 : ROOF - 3;
				for (int y = FLOOR + 1; y <= ceiling; y++) {
					set(x, y, z, AIR_STATE);
				}
				double shaft = LastTemplePlan.SHAFT;
				for (int y = ROOF - 2; y <= LastTemplePlan.UPPER - 1; y++) {
					if (far < (y <= ROOF ? open : y <= SECOND ? shaft + 0.8 : shaft - 0.3)) {
						if (y < 57 || far <= 4.6) {
							set(x, y, z, AIR_STATE);
						}
					}
				}
				boolean light = (Math.floorDiv(x + 2, 4) + Math.floorDiv(z + 2, 4)) % 2 == 0;
				set(x, FLOOR, z, far > wide - 1 ? GOLD : light ? Shapes.blend(LIGHT_BLUE_TERRACOTTA) : DARK);
			}
		}
		for (int i = 0; i < 12; i++) {
			alcove(StoryBoss.values()[i], Math.toRadians(26 + 28 * i));
		}
		// Bands of gold and the ribs between the alcoves
		for (int i = 0; i < 720; i++) {
			double angle = Math.PI / 360 * i;
			int x = (int) Math.round(Math.sin(angle) * wide);
			int z = (int) Math.round(-Math.cos(angle) * wide);
			set(x, FLOOR + 11, z, GOLD);
			set(x, FLOOR + 16, z, GOLD);
		}
		for (int i = 0; i <= 12; i++) {
			double angle = Math.toRadians(12 + 28 * i);
			for (double u = 18.2; u < 20.5; u += 0.4) {
				for (double v = -1; v <= 1; v += 0.5) {
					int x = (int) Math.round(Math.sin(angle) * u + Math.cos(angle) * v);
					int z = (int) Math.round(-Math.cos(angle) * u + Math.sin(angle) * v);
					if (Math.abs(x) > 1) {
						fill(x, FLOOR + 1, z, x, FLOOR + 17, z, RIB);
						set(x, FLOOR + 1, z, GOLD);
						set(x, FLOOR + 9, z, GOLD);
						set(x, FLOOR + 16, z, GOLD);
					}
				}
			}
			// Broken beams that point to the light
			for (double u = 9.5 + Shapes.chance(i, 6, 1) * 4; u < 19; u += 0.4) {
				int x = (int) Math.round(Math.sin(angle) * u);
				int z = (int) Math.round(-Math.cos(angle) * u);
				set(x, FLOOR + 17, z, STONE);
				set(x, FLOOR + 18, z, STONE);
			}
		}
		// The way out
		clear(-1, FLOOR + 1, -23, 1, FLOOR + 4, -18);
		fill(-1, FLOOR, -23, 1, FLOOR, -18, DARK);
		both(2, FLOOR + 1, -19, 2, FLOOR + 5, -19, GOLD);
		fill(-2, FLOOR + 5, -19, 2, FLOOR + 5, -19, GOLD);
		LastTemplePlan.door().forEach(pos -> set(pos.getX(), pos.getY(), pos.getZ(), ModBlocks.STAR_DOOR));
		portal();
		// Pieces of the ceiling that never came down
		for (int i = 0; i < 26; i++) {
			double angle = Shapes.chance(i, 11, 3) * Math.PI * 2;
			double far = 6 + Shapes.chance(i, 12, 3) * 9;
			int x = (int) Math.round(Math.sin(angle) * far);
			int z = (int) Math.round(Math.cos(angle) * far);
			int y = FLOOR + 11 + Shapes.hash(i, 13, 3) % 6;
			int size = Shapes.hash(i, 14, 3) % 3 == 0 ? 1 : 0;
			fill(x - size, y - size, z - size, x + size, y, z, i % 5 == 0 ? GOLD : STONE);
		}
	}

	private void alcove(StoryBoss boss, double angle) {
		TemplePalette look = TemplePalette.of(boss);
		double sin = Math.sin(angle);
		double cos = Math.cos(angle);
		for (int x = -27; x <= 27; x++) {
			for (int z = -26; z <= 26; z++) {
				double u = x * sin - z * cos;
				double v = Math.abs(x * cos + z * sin);
				if (u < 17 || u > 24.4 || v > 4.2 || z < -23 || Math.hypot(x, z) < LastTemplePlan.HALL && u < 19) {
					continue;
				}
				for (int y = FLOOR; y <= FLOOR + 10; y++) {
					boolean room = y > FLOOR && u < 23.4 && v < 3.4 && (y <= FLOOR + 8 || v < 5.4 - (y - FLOOR - 7));
					if (room) {
						set(x, y, z, AIR_STATE);
					} else if (y > FLOOR ? u > 20 : v < 3.6) {
						set(x, y, z, y == FLOOR ? look.floor() : look.inner());
					}
				}
				if (v < 2.7 && u > 19.4 && u < 23.4) {
					// The base of the statue
					set(x, FLOOR + 1, z, look.stone());
				}
			}
		}
		double middle = 21;
		int mx = (int) Math.round(sin * middle);
		int mz = (int) Math.round(-cos * middle);
		for (BlockPos pos : TempleStatue.stone(boss, 8.6F, 3.4F, -sin, cos)) {
			int x = mx + pos.getX();
			int z = mz + pos.getZ();
			BlockState there = get(x, FLOOR + 2 + pos.getY(), z);
			if (there != null && there.isAir()) {
				set(x, FLOOR + 2 + pos.getY(), z, STATUE);
			}
		}
		// Its stone above and its lamps on both sides
		for (int h = -2; h <= 2; h++) {
			for (int w = -2; w <= 2; w++) {
				if (Math.abs(h) + Math.abs(w) <= 2) {
					for (double u = 18.6; u <= 20.6; u += 0.5) {
						set((int) Math.round(sin * u + cos * w), FLOOR + 13 + h, (int) Math.round(-cos * u + sin * w), u < 19.5 ? GEMS[boss.ordinal()] : SEA_LANTERN);
					}
				}
			}
		}
		for (int side = -1; side <= 1; side += 2) {
			int x = (int) Math.round(sin * 17.6 + cos * 3.4 * side);
			int z = (int) Math.round(-cos * 17.6 + sin * 3.4 * side);
			set(x, FLOOR + 1, z, GOLD);
			set(x, FLOOR + 2, z, look.light());
		}
	}

	private void portal() {
		fill(-5, FLOOR + 1, -5, 5, FLOOR + 1, 5, Shapes.blend(POLISHED_DIORITE));
		steps(6, FLOOR + 1, POLISHED_DIORITE_STAIRS);
		fill(-3, FLOOR + 2, -3, 3, FLOOR + 2, 3, Shapes.blend(POLISHED_DIORITE));
		steps(4, FLOOR + 2, POLISHED_DIORITE_STAIRS);
		fill(-1, FLOOR + 2, -1, 1, FLOOR + 2, 1, Shapes.blend(LastTemplePlan.UNDER_PORTAL));
		clear(-1, LastTemplePlan.PORTAL, -1, 1, LastTemplePlan.PORTAL, 1);
		for (StoryBoss boss : StoryBoss.values()) {
			BlockPos at = LastTemplePlan.frame(boss);
			set(at.getX(), at.getY(), at.getZ(), ModBlocks.KEYSTONE_FRAME.of(boss));
		}
		both(2, LastTemplePlan.PORTAL, -2, 2, LastTemplePlan.PORTAL, -2, GOLD);
		both(2, LastTemplePlan.PORTAL, 2, 2, LastTemplePlan.PORTAL, 2, GOLD);
	}
}
