package io.github.crystalbound.city.plan;

import static io.github.crystalbound.city.plan.Style.hung;
import static io.github.crystalbound.city.plan.Style.stairs;
import static io.github.crystalbound.worldgen.arena.Shapes.blend;
import static io.github.crystalbound.worldgen.arena.Shapes.chance;
import static io.github.crystalbound.worldgen.arena.Shapes.mix;
import static io.github.crystalbound.worldgen.arena.Shapes.noise;
import static io.github.crystalbound.worldgen.arena.Shapes.smooth;
import static io.github.crystalbound.worldgen.arena.Shapes.stains;

import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The city of trade and books. It fills a valley between steep grey peaks: red roofs in dense rows, winding streets full of lamps, and a dark bell tower over all of them.
 * The Hall of Records stands at the end of the main street, under the highest peak. The only way in is the gate in the south.
 */
final class Bellmere {
	private static final int GATE_Z = 134;
	private static final int SQUARE_Z = 24;
	private static final int WALL_TOP = 14;
	/** The Hall of Records: its front, its back, its floor and half its width. */
	private static final int FRONT = -76;
	private static final int BACK = -110;
	private static final int HALL_Y = 13;
	private static final int HALL = 15;

	/** Every peak: where it stands, how high and how wide it is. */
	private static final int[][] PEAKS = {{-166, 78, 62, 46}, {-176, 26, 96, 56}, {-152, -30, 84, 48}, {-166, -84, 116, 58}, {-122, -128, 128, 60}, {-66, -160, 104, 52}, {-4, -178, 150, 66}, {56, -162, 108, 52},
			{108, -132, 132, 60}, {154, -84, 100, 54}, {176, -28, 122, 58}, {164, 26, 88, 50}, {170, 78, 72, 46}, {138, 124, 44, 40}, {-138, 122, 48, 40}, {-116, -72, 42, 30}, {108, -72, 46, 32}, {-74, -118, 56, 34}, {42, -128, 52, 30},
			{128, -6, 36, 24}, {-126, -4, 34, 24}};

	private static final Paint GREY = stains(4, Blocks.STONE_BRICKS, Blocks.ANDESITE, Blocks.STONE_BRICKS, Blocks.COBBLESTONE);
	private static final Paint PALE = blend(Blocks.CALCITE, Blocks.MUSHROOM_STEM, Blocks.CALCITE);
	private static final Paint DARK = stains(3, Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_BRICKS, Blocks.COBBLED_DEEPSLATE);
	private static final Paint COBBLES = blend(Blocks.ANDESITE, Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.DIORITE, Blocks.POLISHED_ANDESITE, Blocks.ANDESITE);
	private static final Paint GRAVEL_ROAD = blend(Blocks.GRAVEL, Blocks.DIRT_PATH, Blocks.GRAVEL, Blocks.ANDESITE);
	private static final Masonry.Look WALL = new Masonry.Look(GREY, blend(Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE), Style.plain(Blocks.BRICKS), Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB);
	private static final Masonry.Look TURRET = new Masonry.Look(GREY, Style.plain(Blocks.STONE_BRICKS), Style.plain(Blocks.BRICKS), Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB);
	private static final Style.Roof RED = new Style.Roof(Blocks.MANGROVE_STAIRS, Blocks.MANGROVE_PLANKS, Blocks.MANGROVE_SLAB, Blocks.DARK_OAK_STAIRS);
	private static final double[][] CORNERS = {{-134, 84}, {-96, 112}, {-46, 128}, {0, GATE_Z}, {46, 128}, {96, 112}, {136, 84}};

	private final Canvas canvas = new Canvas();
	private final Random random = new Random(1301);
	private final Masonry masonry = new Masonry(canvas);
	private final Nature nature = new Nature(canvas, random);
	private final Streets streets = new Streets(canvas, random);

	Canvas draw() {
		land();
		nature.fall(-110, 46, 12, -176, 26, 58);
		wall();
		church();
		hall();
		roads();
		square();
		shops();
		houses();
		gardens();
		trees();
		canvas.join();
		return canvas;
	}

	// ---- the land ----
	private static double floor(int x, int z) {
		double plain = 10 * smooth((60 - z) / 130.0) + (noise(x / 36.0, 2, z / 36.0) - 0.5) * 5 * smooth(Math.hypot(x, z - GATE_Z) / 40);
		// Before the gate the land is gentle.
		return z > 150 ? plain + smooth((z - 150) / 60.0) * (noise(x / 50.0, 7, z / 50.0) * 6 - 2) : plain;
	}

	/** How high the rock stands here, 0 or less in the valley. */
	private static double peaks(int x, int z) {
		double best = 0;
		double wx = x + (noise(x / 13.0, 1, z / 13.0) - 0.5) * 12;
		double wz = z + (noise(x / 13.0, 5, z / 13.0) - 0.5) * 12;
		for (int[] peak : PEAKS) {
			double dx = wx - peak[0];
			double dz = wz - peak[1];
			double far = Math.hypot(dx, dz);
			if (far >= peak[3] * 1.3) {
				continue;
			}
			// Sharp ribs run down from the top.
			double angle = Math.atan2(dz, dx);
			double rib = Math.abs(noise(Math.cos(angle) * 5 + peak[0], far / 40, Math.sin(angle) * 5 + peak[1]) - 0.5) * 2;
			double t = 1 - far / (peak[3] * (0.82 + 0.44 * rib));
			if (t > 0) {
				best = Math.max(best, peak[2] * (0.35 * t + 0.65 * Math.pow(t, 1.9)) + (rib - 0.4) * 26 * t * (1 - t) * 2);
			}
		}
		if (best <= 0) {
			return 0;
		}
		// Ledges of about six blocks, with a rough edge.
		double step = 6 + noise(x / 20.0, 3, z / 20.0) * 3;
		double h = best + (noise(x / 5.0, 9, z / 5.0) - 0.5) * 7 * Math.min(1, best / 12);
		double in = h / step - Math.floor(h / step);
		return mix(h, (Math.floor(h / step) + smooth(in * 2 - 0.5)) * step, 0.6);
	}

	private void land() {
		Paint low = stains(6, Blocks.STONE, Blocks.ANDESITE, Blocks.STONE, Blocks.TUFF);
		Paint high = stains(5, Blocks.ANDESITE, Blocks.STONE, Blocks.DIORITE, Blocks.ANDESITE);
		canvas.stone = (x, y, z) -> {
			double line = noise(x / 9.0, 1, z / 9.0) * 24;
			if (y > 84 + line) {
				return (chance(x, y, z) < 0.25 ? Blocks.CALCITE : Blocks.SNOW_BLOCK).defaultBlockState();
			}
			return (y > 44 + line ? high : low).at(x, y, z);
		};
		for (int x = -Canvas.HALF; x < Canvas.HALF; x++) {
			for (int z = -Canvas.HALF; z < Canvas.HALF; z++) {
				double g = floor(x, z);
				double rock = peaks(x, z);
				canvas.ground(x, z, (int) Math.round(g + Math.max(0, rock)));
				if (rock > 3) {
					double steep = 0;
					for (Direction side : Direction.Plane.HORIZONTAL) {
						steep = Math.max(steep, Math.abs(peaks(x + side.getStepX() * 2, z + side.getStepZ() * 2) - rock));
					}
					// Grass stays on flat ledges that are not too high.
					canvas.rock(x, z, steep > 2.4 || rock > 58);
				}
			}
		}
	}

	// ---- the wall in the south ----
	private void wall() {
		for (int i = 0; i < CORNERS.length - 1; i++) {
			masonry.wall(CORNERS[i][0], CORNERS[i][1], CORNERS[i + 1][0], CORNERS[i + 1][1], WALL_TOP, 2.6, -1, WALL);
		}
		for (int i = 0; i < CORNERS.length; i++) {
			int x = (int) CORNERS[i][0];
			int z = (int) CORNERS[i][1];
			if (i == 3 || canvas.ground(x, z) >= WALL_TOP) {
				continue;
			}
			masonry.tower(x, z, 5, WALL_TOP + 7, true, TURRET, Direction.Axis.X, WALL_TOP);
			masonry.hat(x, z, 5, WALL_TOP + 7, true, 1.9, RED, Blocks.DARK_OAK_LOG);
			canvas.spots.add(new Canvas.Spot("archer", new BlockPos(x + 1, WALL_TOP + 8, z + 3), 0));
		}
		canvas.box(-11, -1, GATE_Z - 5, 11, WALL_TOP + 1, GATE_Z + 4, GREY);
		for (int x = -11; x <= 11; x++) {
			for (int z = GATE_Z - 5; z <= GATE_Z + 4; z++) {
				canvas.use(x, z, Canvas.WALL);
				if (Math.abs(x) <= 4) {
					canvas.ground(x, z, 0);
					canvas.set(x, 0, z, COBBLES.at(x, 0, z));
				}
			}
		}
		// A half-timbered gate house sits on the arch.
		int y = WALL_TOP + 1;
		for (int x = -11; x <= 11; x++) {
			for (int z = GATE_Z - 5; z <= GATE_Z + 4; z++) {
				boolean front = z == GATE_Z - 5 || z == GATE_Z + 4;
				boolean side = Math.abs(x) == 11;
				canvas.set(x, y, z, Blocks.DARK_OAK_PLANKS);
				for (int v = 1; v <= 5; v++) {
					int n = front ? x + 11 : z - GATE_Z + 5;
					boolean post = side && front || front && n % 4 == 3;
					canvas.set(x, y + v, z, !front && !side ? Blocks.AIR.defaultBlockState() : post ? Blocks.DARK_OAK_LOG.defaultBlockState()
							: v == 5 ? Style.beam(Blocks.DARK_OAK_LOG, front ? Direction.Axis.X : Direction.Axis.Z) : front && (v == 2 || v == 3) && n % 4 == 1 ? Blocks.GLASS_PANE.defaultBlockState() : PALE.at(x, y + v, z));
				}
			}
			for (int i = -1; i <= 4; i++) {
				canvas.set(x, y + 6 + i, GATE_Z - 5 + i, stairs(i < 0 ? RED.edge() : RED.stairs(), Direction.SOUTH));
				canvas.set(x, y + 6 + i, GATE_Z + 4 - i, stairs(i < 0 ? RED.edge() : RED.stairs(), Direction.NORTH));
				canvas.box(x, y + 6 + i, GATE_Z - 4 + i, x, y + 6 + i, GATE_Z + 3 - i, Math.abs(x) == 11 ? PALE : Style.plain(Blocks.AIR));
			}
		}
		for (int s = -1; s <= 1; s += 2) {
			canvas.box(s * 11, y + 1, GATE_Z - 2, s * 11, y + 2, GATE_Z - 1, Blocks.AIR);
			canvas.set(s * 5, y + 4, GATE_Z, Style.LAMP);
			masonry.tower(s * 13, GATE_Z, 4, WALL_TOP + 10, true, TURRET, Direction.Axis.X, WALL_TOP + 1);
			masonry.hat(s * 13, GATE_Z, 4, WALL_TOP + 10, true, 2.1, RED, Blocks.DARK_OAK_LOG);
			for (int v = 0; v < 6; v++) {
				canvas.box(s * 7 - 1, 6 + v, GATE_Z + 5, s * 7 + 1, 6 + v, GATE_Z + 5, v == 0 ? Style.plain(Blocks.AIR) : v == 3 ? Style.plain(Blocks.YELLOW_WOOL) : Style.plain(Blocks.GREEN_WOOL));
			}
			canvas.set(s * 5, 6, GATE_Z + 5, Style.LAMP);
			for (int z = GATE_Z + 6; z < GATE_Z + 9; z++) {
				canvas.use(s * 6, z, Canvas.KEPT);
				canvas.ground(s * 6, z, 0);
			}
			canvas.spots.add(new Canvas.Spot(s < 0 ? "captain" : "guard", new BlockPos(s * 6, 1, GATE_Z + 7), 0));
		}
		masonry.passage(0, 0, GATE_Z, 4, 10, -5, 5, Direction.Axis.Z, blend(Blocks.BRICKS, Blocks.STONE_BRICKS));
		canvas.places.put("gate", new BlockPos(0, 1, GATE_Z + 10));
	}

	// ---- the church ----
	private static final int NAVE_X1 = -46;
	private static final int NAVE_X2 = -22;
	private static final int NAVE_Z1 = -16;
	private static final int NAVE_Z2 = 0;
	private static final int TOWER_X = -17;
	private static final int TOWER_Z = -8;

	/** A long church and the dark tower with the great bell: one can see it from every street. */
	private void church() {
		int y = canvas.ground(-24, 0);
		for (int x = NAVE_X1 - 4; x <= TOWER_X + 10; x++) {
			for (int z = NAVE_Z1 - 4; z <= NAVE_Z2 + 7; z++) {
				canvas.ground(x, z, y);
				canvas.top(x, z, noise(x / 5.0, 3, z / 5.0) > 0.58 ? null : COBBLES.at(x, 0, z));
			}
		}
		for (int x = NAVE_X1; x <= NAVE_X2; x++) {
			for (int z = NAVE_Z1; z <= NAVE_Z2; z++) {
				canvas.use(x, z, Canvas.HOUSE);
				boolean long1 = z == NAVE_Z1 || z == NAVE_Z2;
				boolean end = x == NAVE_X1 || x == NAVE_X2;
				canvas.set(x, y, z, (x + z & 1) == 0 ? Blocks.POLISHED_ANDESITE : Blocks.POLISHED_DIORITE);
				for (int v = 1; v <= 10; v++) {
					int n = long1 ? x - NAVE_X1 : z - NAVE_Z1;
					boolean post = n % 4 == 0;
					boolean glass = !post && n % 4 == 2 && v >= 3 && v <= 8;
					canvas.set(x, y + v, z, !long1 && !end ? Blocks.AIR.defaultBlockState() : post ? GREY.at(x, y + v, z) : glass ? (v % 3 == 0 ? Blocks.RED_STAINED_GLASS_PANE : v % 3 == 1 ? Blocks.YELLOW_STAINED_GLASS_PANE : Blocks.BLUE_STAINED_GLASS_PANE).defaultBlockState()
							: v < 3 || v == 10 ? GREY.at(x, y + v, z) : PALE.at(x, y + v, z));
				}
			}
		}
		for (int x = NAVE_X1; x <= NAVE_X2; x += 4) {
			for (int s = 0; s <= 1; s++) {
				int z = s == 0 ? NAVE_Z1 - 1 : NAVE_Z2 + 1;
				canvas.box(x, y + 1, z, x, y + 6, z, GREY);
				canvas.set(x, y + 7, z, stairs(Blocks.STONE_BRICK_STAIRS, s == 0 ? Direction.SOUTH : Direction.NORTH));
				canvas.use(x, z, Canvas.HOUSE);
			}
		}
		roof(NAVE_X1 - 1, NAVE_X2 + 1, NAVE_Z1, NAVE_Z2, y + 11, 1);
		// Benches, an altar in the west, the way in is in the south.
		for (int x = NAVE_X1 + 7; x < NAVE_X2 - 3; x += 3) {
			for (int z = NAVE_Z1 + 2; z <= NAVE_Z2 - 2; z++) {
				if (Math.abs(z - TOWER_Z) > 1) {
					canvas.set(x, y + 1, z, stairs(Blocks.DARK_OAK_STAIRS, Direction.EAST));
				}
			}
		}
		canvas.box(NAVE_X1 + 1, y + 1, TOWER_Z, NAVE_X2 - 1, y + 1, TOWER_Z, Blocks.RED_CARPET);
		canvas.box(NAVE_X1 + 1, y + 1, NAVE_Z1 + 3, NAVE_X1 + 3, y + 1, NAVE_Z2 - 3, Blocks.POLISHED_DIORITE);
		canvas.box(NAVE_X1 + 2, y + 2, TOWER_Z - 1, NAVE_X1 + 2, y + 2, TOWER_Z + 1, Blocks.QUARTZ_BLOCK);
		canvas.set(NAVE_X1 + 2, y + 3, TOWER_Z - 1, Blocks.LANTERN);
		canvas.set(NAVE_X1 + 2, y + 3, TOWER_Z + 1, Blocks.LANTERN);
		for (int x = NAVE_X1 + 6; x < NAVE_X2; x += 6) {
			lampAt(x, y + 10, TOWER_Z, 3);
		}
		masonry.passage(NAVE_X2 - 6, y, NAVE_Z2, 1, 4, -1, 1, Direction.Axis.Z, GREY);
		canvas.places.put("church", new BlockPos(NAVE_X2 - 6, y + 1, NAVE_Z2 + 4));
		tower(y);
	}

	private void tower(int y) {
		int r = 5;
		int top = y + 58;
		for (int dx = -r; dx <= r; dx++) {
			for (int dz = -r; dz <= r; dz++) {
				int x = TOWER_X + dx;
				int z = TOWER_Z + dz;
				canvas.use(x, z, Canvas.HOUSE);
				boolean edge = Math.max(Math.abs(dx), Math.abs(dz)) == r;
				boolean corner = Math.abs(dx) >= r - 1 && Math.abs(dz) >= r - 1;
				int side = Math.abs(dx) == r ? dz : dx;
				for (int v = y; v <= top; v++) {
					int h = v - y;
					BlockState state = Blocks.AIR.defaultBlockState();
					if (h == 0 || h % 12 == 0 || v == top) {
						state = Blocks.DARK_OAK_PLANKS.defaultBlockState();
					}
					if (corner) {
						state = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
					} else if (edge) {
						int in = h % 12;
						boolean bell = h > 46;
						boolean window = h > 12 && !bell && in >= 4 && in <= 8 && Math.abs(side) >= 1 && Math.abs(side) <= 2;
						state = bell && h < 56 ? Math.abs(side) == 3 || h == 47 ? DARK.at(x, v, z) : Blocks.AIR.defaultBlockState() : window ? Blocks.YELLOW_STAINED_GLASS.defaultBlockState() : in == 0 ? Blocks.CHISELED_DEEPSLATE.defaultBlockState() : DARK.at(x, v, z);
					}
					canvas.set(x, v, z, state);
				}
			}
		}
		for (int h = 12; h <= 48; h += 12) {
			for (int i = -r - 1; i <= r + 1; i++) {
				canvas.set(TOWER_X + i, y + h, TOWER_Z - r - 1, hung(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.SOUTH));
				canvas.set(TOWER_X + i, y + h, TOWER_Z + r + 1, hung(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.NORTH));
				canvas.set(TOWER_X - r - 1, y + h, TOWER_Z + i, hung(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.EAST));
				canvas.set(TOWER_X + r + 1, y + h, TOWER_Z + i, hung(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.WEST));
			}
			canvas.set(TOWER_X, y + h - 1, TOWER_Z, Style.LAMP);
		}
		// The light behind the windows and the ladder to the bell.
		for (int h = 18; h < 47; h += 12) {
			for (Direction side : Direction.Plane.HORIZONTAL) {
				canvas.set(TOWER_X + side.getStepX() * 3, y + h, TOWER_Z + side.getStepZ() * 3, Blocks.GLOWSTONE);
			}
		}
		for (int v = y + 1; v <= y + 48; v++) {
			canvas.set(TOWER_X + 3, v, TOWER_Z + 3, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.NORTH));
			canvas.set(TOWER_X + 3, v, TOWER_Z + 4, DARK.at(TOWER_X, v, TOWER_Z));
		}
		// The great bell of gold.
		canvas.box(TOWER_X, y + 55, TOWER_Z, TOWER_X, y + 57, TOWER_Z, Blocks.IRON_CHAIN);
		canvas.box(TOWER_X - 1, y + 53, TOWER_Z - 1, TOWER_X + 1, y + 54, TOWER_Z + 1, Blocks.GOLD_BLOCK);
		canvas.box(TOWER_X - 2, y + 52, TOWER_Z - 2, TOWER_X + 2, y + 52, TOWER_Z + 2, (x, v, z) -> Math.abs(x - TOWER_X) + Math.abs(z - TOWER_Z) > 3 ? null : Blocks.GOLD_BLOCK.defaultBlockState());
		canvas.set(TOWER_X, y + 51, TOWER_Z, Blocks.IRON_BLOCK);
		masonry.cone(TOWER_X, TOWER_Z, r + 1, top + 1, false, 3.2, RED);
		int tip = top + 1 + (int) Math.ceil((r + 2) * 3.2);
		canvas.box(TOWER_X, tip - 1, TOWER_Z, TOWER_X, tip + 6, TOWER_Z, Blocks.GOLD_BLOCK);
		canvas.box(TOWER_X - 2, tip + 4, TOWER_Z, TOWER_X + 2, tip + 4, TOWER_Z, Blocks.GOLD_BLOCK);
		masonry.passage(TOWER_X, y, TOWER_Z + r, 1, 4, -1, 1, Direction.Axis.Z, Style.plain(Blocks.POLISHED_DEEPSLATE));
		canvas.places.put("bell", new BlockPos(TOWER_X, y + 52, TOWER_Z));
	}

	/** A steep roof with its ridge along x over walls from z1 to z2, closed at both ends. */
	private void roof(int x1, int x2, int z1, int z2, int y, int over) {
		int half = (z2 - z1) / 2;
		for (int i = -over; i <= half; i++) {
			int v = y + i;
			for (int x = x1; x <= x2; x++) {
				boolean edge = x == x1 || x == x2 || i < 0;
				canvas.set(x, v, z1 + i, i == half ? RED.full().defaultBlockState() : stairs(edge ? RED.edge() : RED.stairs(), Direction.SOUTH));
				canvas.set(x, v, z2 - i, i == half ? RED.full().defaultBlockState() : stairs(edge ? RED.edge() : RED.stairs(), Direction.NORTH));
				if (i >= 0) {
					for (int z = z1 + i + 1; z < z2 - i; z++) {
						boolean gable = x == x1 + 1 || x == x2 - 1;
						if (x == x1 || x == x2) {
							continue;
						}
						canvas.set(x, v, z, gable ? (Math.abs(z - (z1 + z2) / 2) <= 1 && i > 1 && i < half - 2 ? Blocks.YELLOW_STAINED_GLASS_PANE.defaultBlockState() : z == (z1 + z2) / 2 || i == 0 ? Blocks.DARK_OAK_LOG.defaultBlockState() : PALE.at(x, v, z))
								: Blocks.AIR.defaultBlockState());
					}
				}
			}
		}
	}

	private void lampAt(int x, int y, int z, int chains) {
		for (int i = 0; i < chains; i++) {
			canvas.set(x, y - i, z, Blocks.IRON_CHAIN);
		}
		canvas.set(x, y - chains, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
	}

	// ---- the Hall of Records ----
	/** A palace of books: a high middle hall with galleries, two towers beside the front. */
	private void hall() {
		int y = HALL_Y;
		for (int x = -36; x <= 36; x++) {
			for (int z = BACK - 8; z <= FRONT + 14; z++) {
				boolean kept = Math.abs(x) <= HALL + 9 && z >= BACK - 2 && z <= FRONT + 9;
				if (kept) {
					canvas.ground(x, z, y);
					canvas.rock(x, z, false);
					canvas.top(x, z, COBBLES.at(x, y, z));
					if (z <= FRONT + 4 && Math.abs(x) <= HALL + 6) {
						canvas.use(x, z, Canvas.HOUSE);
					}
				}
			}
		}
		int walls = 15;
		for (int x = -HALL; x <= HALL; x++) {
			for (int z = BACK; z <= FRONT; z++) {
				boolean side = Math.abs(x) == HALL;
				boolean front = z == BACK || z == FRONT;
				canvas.set(x, y, z, Math.abs(x) <= 1 ? Blocks.POLISHED_ANDESITE : Math.floorMod(x + z, 6) == 0 ? Blocks.STRIPPED_DARK_OAK_WOOD : Blocks.DARK_OAK_PLANKS);
				for (int v = 1; v <= walls; v++) {
					BlockState state = Blocks.AIR.defaultBlockState();
					if (side || front) {
						int n = side ? z - BACK : x + HALL;
						boolean post = side ? n % 5 == 2 || n == 0 || z == FRONT : n % 5 == 0;
						boolean glass = !post && (side ? n % 5 == 4 || n % 5 == 0 : n % 5 == 2 || n % 5 == 3) && (v >= 9 && v <= 13 || v >= 3 && v <= 6);
						state = post ? Blocks.DARK_OAK_LOG.defaultBlockState() : v <= 2 ? GREY.at(x, y + v, z) : v == 7 || v == walls ? Style.beam(Blocks.DARK_OAK_LOG, side ? Direction.Axis.Z : Direction.Axis.X)
								: glass ? Blocks.GLASS_PANE.defaultBlockState() : PALE.at(x, y + v, z);
					} else if (v == 7 && Math.abs(x) >= 8) {
						// The galleries.
						state = Math.abs(x) == 8 ? Style.beam(Blocks.DARK_OAK_LOG, Direction.Axis.Z) : Blocks.SPRUCE_PLANKS.defaultBlockState();
					} else if (v == 8 && Math.abs(x) == 8) {
						state = Blocks.DARK_OAK_FENCE.defaultBlockState();
					}
					canvas.set(x, y + v, z, state);
				}
			}
		}
		// The ridge runs from the front to the back.
		for (int i = -1; i <= HALL; i++) {
			int v = y + walls + 1 + i;
			for (int z = BACK - 1; z <= FRONT + 1; z++) {
				boolean edge = z < BACK || z > FRONT || i < 0;
				canvas.set(-HALL + i, v, z, i == HALL ? RED.full().defaultBlockState() : stairs(edge ? RED.edge() : RED.stairs(), Direction.EAST));
				canvas.set(HALL - i, v, z, i == HALL ? RED.full().defaultBlockState() : stairs(edge ? RED.edge() : RED.stairs(), Direction.WEST));
				if (i < 0 || z < BACK || z > FRONT) {
					continue;
				}
				for (int x = -HALL + i + 1; x < HALL - i; x++) {
					boolean gable = z == BACK || z == FRONT;
					double rose = Math.hypot(x, i - 5);
					canvas.set(x, v, z, !gable ? Blocks.AIR.defaultBlockState() : rose < 3.6 ? (rose < 1.2 ? Blocks.YELLOW_STAINED_GLASS : Math.abs(x) == Math.abs(i - 5) ? Blocks.ORANGE_STAINED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS).defaultBlockState()
							: rose < 4.6 ? Blocks.STONE_BRICKS.defaultBlockState() : Math.floorMod(x, 5) == 0 || i == 0 ? Blocks.DARK_OAK_LOG.defaultBlockState() : PALE.at(x, v, z));
				}
			}
		}
		for (int z = BACK + 7; z < FRONT; z += 5) {
			for (int x = -HALL + 1; x < HALL; x++) {
				canvas.set(x, y + walls, z, Style.beam(Blocks.DARK_OAK_LOG, Direction.Axis.X));
			}
			for (int s = -1; s <= 1; s += 2) {
				canvas.box(s * 8, y + 1, z, s * 8, y + walls - 1, z, Blocks.DARK_OAK_LOG);
				for (int i = 1; i <= 4; i++) {
					canvas.set(s * (8 - i), y + walls - 5 + i, z, hung(Blocks.DARK_OAK_STAIRS, s > 0 ? Direction.EAST : Direction.WEST));
				}
			}
			lampAt(0, y + walls - 1, z, 4);
			lampAt(-11, y + 6, z + 2, 0);
			lampAt(11, y + 6, z + 2, 0);
		}
		for (int s = -1; s <= 1; s += 2) {
			masonry.tower(s * (HALL + 1), FRONT + 1, 4, y + 30, true, TURRET, Direction.Axis.X);
			masonry.hat(s * (HALL + 1), FRONT + 1, 4, y + 30, true, 2.3, RED, Blocks.DARK_OAK_LOG);
			for (int v = 0; v < 7; v++) {
				canvas.box(s * 7 - 1, y + 7 + v, FRONT + 1, s * 7 + 1, y + 7 + v, FRONT + 1, v == 3 ? Style.plain(Blocks.YELLOW_WOOL) : Style.plain(Blocks.GREEN_WOOL));
			}
			canvas.spots.add(new Canvas.Spot("guard", new BlockPos(s * 5, y + 1, FRONT + 4), 0));
			streets.lamp(s * 8, y, FRONT + 6, Wood.DARK_OAK);
		}
		masonry.passage(0, y, FRONT, 2, 6, -1, 1, Direction.Axis.Z, Style.plain(Blocks.CHISELED_STONE_BRICKS));
		canvas.places.put("hall", new BlockPos(0, y + 1, FRONT + 6));
		books();
	}

	private void books() {
		int y = HALL_Y;
		// Shelves stand along the walls below and on the galleries, others reach into the room between the posts.
		for (int s = -1; s <= 1; s += 2) {
			for (int z = BACK + 1; z < FRONT - 6; z++) {
				int n = Math.floorMod(z - BACK, 5);
				boolean window = n == 4 || n == 0;
				for (int v = 1; v <= 6; v++) {
					if (!window || v < 3) {
						canvas.set(s * (HALL - 1), y + v, z, Blocks.BOOKSHELF);
						canvas.set(s * (HALL - 1), y + 7 + v, z, Blocks.BOOKSHELF);
					}
				}
			}
			for (int z = BACK + 7; z < FRONT - 8; z += 5) {
				canvas.box(s * 10, y + 1, z, s * 12, y + 3, z, Blocks.BOOKSHELF);
				canvas.box(s * 10, y + 8, z, s * 12, y + 10, z, Blocks.BOOKSHELF);
				canvas.box(s * 10, y + 4, z, s * 12, y + 4, z, Blocks.DARK_OAK_SLAB);
			}
			// Stairs up to the gallery beside the front.
			for (int i = 0; i < 7; i++) {
				int z = FRONT - 9 + i;
				int v = 7 - i;
				canvas.box(s * 9, y + 8, z, s * 10, y + 10, z, Blocks.AIR);
				canvas.box(s * 9, y + v, z, s * 10, y + 7, z, Blocks.AIR);
				canvas.set(s * 9, y + v, z, stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
				canvas.set(s * 10, y + v, z, stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
				canvas.box(s * 9, y + 1, z, s * 10, y + v - 1, z, v > 1 ? Style.plain(Blocks.DARK_OAK_PLANKS) : (px, py, pz) -> null);
			}
		}
		// Long tables with candles, and the desk of Boss Notes at the end.
		for (int s = -1; s <= 1; s += 2) {
			for (int z = BACK + 11; z < FRONT - 8; z++) {
				boolean gap = Math.floorMod(z - BACK, 7) == 3;
				if (!gap) {
					canvas.set(s * 4, y + 1, z, Style.topSlab(Blocks.DARK_OAK_SLAB));
					canvas.set(s * 5, y + 1, z, stairs(Blocks.SPRUCE_STAIRS, s > 0 ? Direction.EAST : Direction.WEST));
					if (Math.floorMod(z, 3) == 0) {
						canvas.set(s * 4, y + 2, z, Math.floorMod(z, 2) == 0 ? Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.CandleBlock.LIT, true) : Blocks.LANTERN.defaultBlockState());
					}
				}
			}
		}
		canvas.box(-1, y + 1, BACK + 6, 1, y + 1, FRONT - 2, Blocks.GREEN_CARPET);
		canvas.box(-5, y + 1, BACK + 1, 5, y + 1, BACK + 4, Blocks.POLISHED_ANDESITE);
		canvas.box(-5, y + 1, BACK + 5, 5, y + 1, BACK + 5, (x, v, z) -> stairs(Blocks.POLISHED_ANDESITE_STAIRS, Direction.NORTH));
		canvas.box(-3, y + 2, BACK + 1, 3, y + 7, BACK + 1, Blocks.BOOKSHELF);
		for (int x = -2; x <= 2; x += 2) {
			canvas.set(x, y + 2, BACK + 3, Blocks.LECTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LecternBlock.FACING, Direction.SOUTH));
		}
		canvas.places.put("notes", new BlockPos(0, y + 2, BACK + 3));
		// The desk of the guild on the left, the board beside it, trophies on the right.
		for (int z = FRONT - 7; z <= FRONT - 2; z++) {
			canvas.set(-5, y + 1, z, hung(Blocks.DARK_OAK_STAIRS, Direction.WEST));
		}
		canvas.set(-5, y + 2, FRONT - 7, Blocks.LANTERN);
		canvas.spots.add(new Canvas.Spot("guild_master", new BlockPos(-6, y + 1, FRONT - 5), -90));
		canvas.spots.add(new Canvas.Spot("examiner", new BlockPos(-6, y + 1, FRONT - 3), -90));
		for (int x = -7; x <= -6; x++) {
			canvas.set(x, y + 1, FRONT - 8, Blocks.DARK_OAK_PLANKS);
			canvas.things.put(new BlockPos(x, y + 2, FRONT - 8), new Canvas.Thing("board", Direction.NORTH, 0));
		}
		canvas.places.put("board", new BlockPos(-6, y + 2, FRONT - 8));
		for (int i = 0; i < 12; i++) {
			// On the right gallery, before the shelves.
			int x = i < 6 ? 9 : -9;
			int z = BACK + 2 + i % 6 * 4;
			canvas.set(x, y + 8, z, Blocks.STRIPPED_DARK_OAK_LOG);
			canvas.things.put(new BlockPos(x, y + 9, z), new Canvas.Thing("trophy", i < 6 ? Direction.WEST : Direction.EAST, 1 + i));
		}
		canvas.places.put("trophies", new BlockPos(9, y + 8, BACK + 4));
		canvas.places.put("statue", new BlockPos(6, y + 1, FRONT - 4));
	}

	// ---- streets ----
	private void roads() {
		streets.street(8, COBBLES, Blocks.STONE_BRICK_SLAB, 0, GATE_Z - 4, -6, 112, 8, 88, -4, 64, 2, 40, 0, SQUARE_Z);
		streets.street(8, COBBLES, Blocks.STONE_BRICK_SLAB, 0, SQUARE_Z, 8, 2, 2, -24, -4, -46, 0, FRONT + 8);
		streets.street(6, COBBLES, Blocks.STONE_BRICK_SLAB, -4, 64, 28, 66, 54, 54, 62, 26, 52, -4, 32, -26, 2, -34, -28, -32, -54, -18, -60, 6, -54, 40, -30, 62, -4, 64);
		streets.street(6, COBBLES, Blocks.STONE_BRICK_SLAB, 0, SQUARE_Z, 32, 18, 62, 26, 90, 14, 108, 18);
		streets.street(6, COBBLES, Blocks.STONE_BRICK_SLAB, 0, SQUARE_Z, -28, 30, -56, 24, -84, 8, -106, 10);
		streets.street(5, COBBLES, Blocks.STONE_BRICK_SLAB, 2, 100, 40, 102, 76, 88, 98, 56, 90, 14, 92, -26, 72, -54, 40, -66, 0, -56, -40, -66, -72, -52, -90, -26, -84, 8, -80, 44, -74, 76, -42, 98, 2, 100);
		streets.street(4, COBBLES, Blocks.STONE_BRICK_SLAB, 52, -4, 72, -22, 92, -26);
		streets.street(4, COBBLES, Blocks.STONE_BRICK_SLAB, -54, -18, -72, -28, -90, -26);
		streets.street(4, COBBLES, Blocks.STONE_BRICK_SLAB, 54, 54, 74, 58, 98, 56);
		streets.street(4, COBBLES, Blocks.STONE_BRICK_SLAB, 28, 66, 36, 84, 40, 102);
		streets.street(4, COBBLES, Blocks.STONE_BRICK_SLAB, -30, 62, -40, 80, -42, 98);
		streets.street(4, COBBLES, Blocks.STONE_BRICK_SLAB, 32, -26, 44, -46, 40, -66);
		streets.street(4, COBBLES, Blocks.STONE_BRICK_SLAB, -28, -32, -44, -48, -40, -66);
		streets.street(7, GRAVEL_ROAD, null, 0, GATE_Z + 5, -4, 160, 10, 186, 4, 214, 12, 253);
		streets.street(4, GRAVEL_ROAD, null, 2, 170, 48, 172, 88, 160, 120, 164, 150, 190);
		streets.street(4, GRAVEL_ROAD, null, 2, 170, -46, 168, -92, 158, -130, 166, -156, 192);
	}

	/** The market: a fountain in the middle and six stalls around it. */
	private void square() {
		int y = canvas.ground(0, SQUARE_Z);
		for (int x = -21; x <= 21; x++) {
			for (int z = SQUARE_Z - 19; z <= SQUARE_Z + 19; z++) {
				double d = Math.hypot(x, (z - SQUARE_Z) * 1.1);
				if (d > 19.5 || canvas.use(x, z) == Canvas.HOUSE) {
					continue;
				}
				canvas.ground(x, z, y);
				canvas.set(x, y + 1, z, Blocks.AIR);
				canvas.top(x, z, Math.abs(d - 9) < 0.6 || Math.abs(d - 18) < 0.6 ? Blocks.BRICKS.defaultBlockState() : COBBLES.at(x, 0, z));
				canvas.use(x, z, Canvas.STREET);
			}
		}
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				double d = Math.hypot(dx, dz);
				int x = dx;
				int z = SQUARE_Z + dz;
				if (d < 4.4) {
					canvas.use(x, z, Canvas.KEPT);
					canvas.set(x, y, z, Blocks.STONE_BRICKS);
					canvas.set(x, y + 1, z, d > 3.3 ? Blocks.STONE_BRICK_SLAB.defaultBlockState() : Blocks.WATER.defaultBlockState());
					if (d > 3.3) {
						canvas.set(x, y + 1, z, Blocks.STONE_BRICKS);
						canvas.set(x, y + 2, z, Blocks.STONE_BRICK_SLAB);
					}
				}
			}
		}
		// A small bell on a pillar in the fountain, like the great one.
		canvas.box(0, y + 1, SQUARE_Z, 0, y + 5, SQUARE_Z, Blocks.CHISELED_STONE_BRICKS);
		canvas.box(-1, y + 6, SQUARE_Z - 1, 1, y + 6, SQUARE_Z + 1, Blocks.STONE_BRICK_SLAB);
		canvas.box(0, y + 6, SQUARE_Z, 0, y + 7, SQUARE_Z, Blocks.GOLD_BLOCK);
		for (Direction side : Direction.Plane.HORIZONTAL) {
			canvas.set(side.getStepX(), y + 5, SQUARE_Z + side.getStepZ(), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
		}
		Block[][] cloths = {{Blocks.WHITE_WOOL, Blocks.RED_WOOL}, {Blocks.WHITE_WOOL, Blocks.GREEN_WOOL}, {Blocks.YELLOW_WOOL, Blocks.ORANGE_WOOL}, {Blocks.WHITE_WOOL, Blocks.BLUE_WOOL}, {Blocks.WHITE_WOOL, Blocks.PURPLE_WOOL}, {Blocks.YELLOW_WOOL, Blocks.RED_WOOL}};
		Block[][] goods = {{Blocks.MELON, Blocks.PUMPKIN}, {Blocks.HAY_BLOCK, Blocks.BARREL}, {Blocks.BOOKSHELF, Blocks.DECORATED_POT}, {Blocks.BARREL, Blocks.HONEYCOMB_BLOCK}, {Blocks.AMETHYST_BLOCK, Blocks.BARREL}, {Blocks.BARREL, Blocks.COPPER_BLOCK}};
		int[][] places = {{-12, -8}, {-14, 0}, {-12, 8}, {12, -8}, {14, 0}, {12, 8}};
		for (int i = 0; i < 6; i++) {
			boolean west = places[i][0] < 0;
			stall(canvas.at(places[i][0], y, SQUARE_Z + places[i][1], west ? Direction.EAST : Direction.WEST), cloths[i], goods[i]);
		}
	}

	/** Five blocks wide, its middle at the front of the given place. */
	private void stall(Canvas.Turned middle, Block[] cloth, Block[] goods) {
		Canvas.Turned at = middle.move(-2, 0, 0);
		for (int u = 0; u <= 4; u++) {
			for (int w = 0; w <= 3; w++) {
				canvas.use(at.x(u, w), at.z(u, w), Canvas.KEPT);
			}
			at.set(u, 1, 0, u == 0 || u == 4 ? Blocks.BARREL.defaultBlockState() : hung(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
			at.set(u, 4, -1, u % 2 == 0 ? cloth[0] : cloth[1]);
			at.box(u, 5, 0, u, 5, 3, u % 2 == 0 ? cloth[0] : cloth[1]);
			if (u > 0 && u < 4) {
				at.set(u, 1, 3, goods[u % 2]);
			}
		}
		for (int u = 0; u <= 4; u += 4) {
			for (int w = 0; w <= 3; w += 3) {
				at.box(u, w == 0 ? 2 : 1, w, u, 4, w, Blocks.SPRUCE_FENCE);
			}
		}
		at.set(2, 2, 3, goods[1]);
		at.set(2, 4, 1, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
		at.spot("stall", 2, 1, 1, Direction.NORTH);
	}

	// ---- houses ----
	private House special(int x, int z, int wide, int deep, House.Form form) {
		return House.of(streets.nearest(x, z, wide, deep), Styles.TRADERS, random, form, wide, deep);
	}

	private void shops() {
		special(-20, 40, 13, 11, House.Form.LONG).shop("general", Blocks.BARREL, Blocks.BOOKSHELF, Blocks.HAY_BLOCK, Blocks.LOOM, Blocks.DECORATED_POT).awning(Blocks.WHITE_WOOL, Blocks.GREEN_WOOL).sign("", "General Store", "", "");
		special(22, 4, 13, 13, House.Form.CORNER).shop("library", Blocks.BOOKSHELF, Blocks.LECTERN, Blocks.BOOKSHELF, Blocks.CARTOGRAPHY_TABLE).sign("", "Library", "Books and maps", "");
		special(20, 34, 11, 11, House.Form.MERCHANT).shop("bank", Blocks.IRON_BLOCK, Blocks.BARREL, Blocks.GOLD_BLOCK, Blocks.BOOKSHELF).sign("", "Bank", "27 slots, the same", "in every city");
		special(34, 10, 9, 11, House.Form.TALL).shop("essence", Blocks.BOOKSHELF, Blocks.ENCHANTING_TABLE, Blocks.AMETHYST_BLOCK, Blocks.BREWING_STAND).sign("", "Essence", "Exchange", "");
		special(10, 48, 9, 11, House.Form.TALL).shop("bakery", Blocks.SMOKER, Blocks.HAY_BLOCK, Blocks.BARREL, Blocks.SMOKER).awning(Blocks.WHITE_WOOL, Blocks.ORANGE_WOOL).sign("", "Bakery", "", "");
		Cairnhold.inn(special(-12, 78, 17, 13, House.Form.LONG));
		Cairnhold.caravan(streets.nearest(14, 116, 19, 13));
	}

	private void houses() {
		for (int i = 0; i < streets.all.size(); i++) {
			Streets.Street street = streets.all.get(i);
			streets.houses(street, 0, 2, true, at -> at.getZ() > GATE_Z ? null : Styles.TRADERS);
			streets.lamps(street, 9, Wood.DARK_OAK);
		}
		// A few farms before the gate.
		for (Streets.Street street : streets.all) {
			streets.houses(street, 2, 2, false, at -> at.getZ() < GATE_Z + 18 || random.nextInt(9) > 0 || Math.hypot(at.getX(), at.getZ()) > 180 ? null : Styles.TRADERS);
		}
	}

	private void gardens() {
		Block[] crops = {Blocks.WHEAT, Blocks.CARROTS, Blocks.WHEAT, Blocks.POTATOES, Blocks.BEETROOTS};
		for (int x = -190; x < 190; x++) {
			for (int z = -60; z < 197; z++) {
				boolean outside = z > GATE_Z + 9 && Math.hypot(x, z) < 196;
				boolean slope = z < 100 && Math.abs(x) > 84 && !canvas.rock(x, z) && canvas.ground(x, z) < 26;
				if ((outside || slope) && noise(x / 20.0 + 3, 4, z / 20.0) > (outside ? 0.42 : 0.5) && Math.floorMod(x, 24) > 1 && Math.floorMod(z, 19) > 1) {
					nature.crop(x, z, crops[Math.floorMod(Math.floorDiv(x, 24) * 7 + Math.floorDiv(z, 19) * 3, crops.length)], false);
				}
			}
		}
	}

	private void trees() {
		for (int i = 0; i < 4200; i++) {
			int x = random.nextInt(490) - 245;
			int z = random.nextInt(490) - 245;
			if (Math.hypot(x, z) > 243 || canvas.rock(x, z)) {
				continue;
			}
			int g = canvas.ground(x, z);
			boolean town = Math.hypot(x, z - 10) < 108;
			if (g > 20) {
				if (nature.room(x, z, 1)) {
					nature.spruce(x, z, 7 + random.nextInt(9));
				}
			} else if (town) {
				if (random.nextInt(5) == 0 && nature.room(x, z, 2)) {
					nature.oak(x, z, 0.5 + random.nextDouble() * 0.5);
				}
			} else if (random.nextInt(4) == 0 && nature.room(x, z, 4)) {
				if (random.nextBoolean()) {
					nature.oak(x, z, 0.8 + random.nextDouble());
				} else {
					nature.spruce(x, z, 9 + random.nextInt(10));
				}
			}
		}
		nature.meadow(0.4, Blocks.POPPY, Blocks.CORNFLOWER, Blocks.OXEYE_DAISY, Blocks.DANDELION, Blocks.AZURE_BLUET);
	}
}
