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
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The city of the hunters. Houses climb a red cliff on a road that winds around it like a screw, up to a castle with the Hall of the Hunt.
 * The lower town lies at its foot behind a thick wall full of wooden watchtowers with red flags. Pines and fog are all around.
 */
final class Thornwall {
	/** The middle of the cliff and its size. */
	private static final int HILL_X = -40;
	private static final int HILL_Z = -62;
	private static final double HILL = 108;
	/** From one turn of the road to the next: blocks to the middle, and up. */
	private static final double LEDGE = 24;
	private static final double RISE = 17;
	private static final int PLATEAU = 31;
	private static final int TOP_Y = 60;
	private static final int WALL_TOP = 20;
	private static final int GATE_X = 28;
	private static final int GATE_Z = 134;
	private static final int SQUARE_X = -4;
	private static final int SQUARE_Z = 70;

	private static final Paint GREY = stains(4, Blocks.STONE_BRICKS, Blocks.ANDESITE, Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE);
	private static final Paint WHITE = stains(3, Blocks.DIORITE, Blocks.CALCITE, Blocks.POLISHED_DIORITE, Blocks.ANDESITE);
	private static final Paint RED_ROCK = stains(5, Blocks.TERRACOTTA, Blocks.GRANITE, Blocks.WHITE_TERRACOTTA, Blocks.TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.BROWN_TERRACOTTA);
	private static final Paint ROAD = blend(Blocks.COBBLESTONE, Blocks.GRAVEL, Blocks.ANDESITE, Blocks.DIRT_PATH, Blocks.STONE_BRICKS);
	private static final Paint MUD_ROAD = blend(Blocks.DIRT_PATH, Blocks.DIRT_PATH, Blocks.COARSE_DIRT, Blocks.GRAVEL);
	private static final Paint PLANKS = blend(Blocks.OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.OAK_PLANKS);
	/** Dark blue niches between the pillars of the wall. */
	private static final Paint CURTAIN = (x, y, z) -> y == 10 || y == 11 || y == 15 ? Blocks.BLUE_TERRACOTTA.defaultBlockState() : GREY.at(x, y, z);
	private static final Masonry.Look WALL = new Masonry.Look(CURTAIN, blend(Blocks.POLISHED_ANDESITE, Blocks.STONE_BRICKS), Style.plain(Blocks.OAK_PLANKS), Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB);
	private static final Masonry.Look KEEP = new Masonry.Look(WHITE, Style.plain(Blocks.POLISHED_DIORITE), Style.plain(Blocks.SPRUCE_PLANKS), Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB);
	private static final Style.Roof GOLDEN = new Style.Roof(Blocks.OAK_STAIRS, Blocks.OAK_PLANKS, Blocks.OAK_SLAB, Blocks.SPRUCE_STAIRS);
	private static final double[][] CORNERS = {{-112, -34}, {-142, 10}, {-128, 62}, {-92, 104}, {-42, 126}, {8, GATE_Z}, {48, GATE_Z}, {94, 118}, {132, 80}, {150, 30}, {148, -24}, {124, -72}, {84, -106}, {26, -112}};

	private final Canvas canvas = new Canvas();
	private final Random random = new Random(1207);
	private final Masonry masonry = new Masonry(canvas);
	private final Nature nature = new Nature(canvas, random);
	private final Streets streets = new Streets(canvas, random);
	private Streets.Street spiral;

	Canvas draw() {
		land();
		fall();
		wall();
		castle();
		roads();
		arena();
		shops();
		houses();
		cliffs();
		trees();
		canvas.join();
		return canvas;
	}

	// ---- the land ----
	/** Part of a full turn around the cliff. It grows against the clock, so the road climbs with it. */
	private static double turn(double x, double z) {
		double turn = Math.atan2(z - HILL_Z, x - HILL_X) / (Math.PI * 2) + 0.1;
		return turn - Math.floor(turn);
	}

	/** The cliff is not quite round. */
	private static double bulge(double angle) {
		return 1 + 0.13 * (noise(Math.cos(angle) * 1.6 + 4, 2, Math.sin(angle) * 1.6 + 4) - 0.5);
	}

	/** The height of the cliff, 0 or less outside. */
	private static double hill(int x, int z) {
		double angle = Math.atan2(z - HILL_Z, x - HILL_X);
		double r = Math.hypot(x - HILL_X, z - HILL_Z) * bulge(angle);
		double turns = (HILL - r) / LEDGE;
		double at = turns + turn(x, z);
		double ledge = Math.floor(at);
		double in = at - ledge;
		double rough = (noise(x / 5.0, 3, z / 5.0) - 0.5) * 0.12;
		double h = RISE * (ledge - turn(x, z)) + RISE * smooth((in + rough - 0.8) / 0.19);
		if (r < PLATEAU + 5) {
			h = mix(TOP_Y, Math.min(h, TOP_Y), smooth((r - PLATEAU) / 5));
		}
		return turns <= -1 ? 0 : Math.min(h, TOP_Y);
	}

	private void land() {
		canvas.stone = (x, y, z) -> {
			// Bands of red clay, grey stone at the foot and at the top.
			double grey = noise(x / 14.0, y / 9.0, z / 14.0);
			return (grey > 0.66 || y < 3 ? GREY : RED_ROCK).at(x, y, z);
		};
		for (int x = -Canvas.HALF; x < Canvas.HALF; x++) {
			for (int z = -Canvas.HALF; z < Canvas.HALF; z++) {
				double far = Math.hypot(x, z);
				double plain = (noise(x / 34.0, 2, z / 34.0) - 0.5) * 5 + smooth((far - 130) / 80) * (noise(x / 50.0 + 5, 7, z / 50.0) * 10 - 3);
				// Even ground at the gate and on the square.
				plain *= smooth(Math.hypot(x - GATE_X, z - GATE_Z) / 40) * smooth(Math.hypot(x - SQUARE_X, z - SQUARE_Z) / 30);
				double h = hill(x, z);
				boolean high = h > plain + 0.5;
				canvas.ground(x, z, (int) Math.round(Math.max(plain, h)));
				if (high) {
					int steep = 0;
					for (Direction side : Direction.Plane.HORIZONTAL) {
						steep = Math.max(steep, (int) Math.abs(h - hill(x + side.getStepX(), z + side.getStepZ())));
					}
					canvas.rock(x, z, steep > 1);
				}
			}
		}
	}

	/** Water falls over the western cliff into a pool at the edge of the lower town. */
	private void fall() {
		int px = -98;
		int pz = 40;
		for (int x = px - 10; x <= px + 10; x++) {
			for (int z = pz - 8; z <= pz + 10; z++) {
				double d = Math.hypot((x - px) / 1.25, z - pz) + (noise(x / 4.0, 2, z / 4.0) - 0.5) * 3;
				if (d < 7.5) {
					canvas.ground(x, z, d < 5.5 ? -4 : -2);
					canvas.water(x, z, -1);
					canvas.use(x, z, Canvas.WATER);
					canvas.top(x, z, (chance(x, 1, z) < 0.5 ? Blocks.GRAVEL : Blocks.CLAY).defaultBlockState());
				} else if (d < 10) {
					canvas.ground(x, z, Math.min(canvas.ground(x, z), 0));
				}
			}
		}
		// Straight up the slope from the pool to the middle of the cliff.
		double ex = HILL_X - px;
		double ez = HILL_Z - pz;
		double length = Math.hypot(ex, ez);
		int last = -1;
		for (double s = 4; s < 62; s += 0.5) {
			int x = (int) Math.floor(px + ex / length * s);
			int z = (int) Math.floor(pz + ez / length * s);
			int y = Math.max(last, canvas.ground(x, z));
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					if (canvas.use(x + dx, z + dz) == Canvas.WATER) {
						continue;
					}
					for (int v = Math.min(last, canvas.ground(x + dx, z + dz)); v <= y; v++) {
						canvas.set(x + dx, v, z + dz, Blocks.WATER);
					}
					canvas.set(x + dx, y + 1, z + dz, Blocks.AIR);
					canvas.use(x + dx, z + dz, Canvas.KEPT);
				}
			}
			last = y;
		}
	}

	// ---- the wall ----
	private void wall() {
		for (int i = 0; i < CORNERS.length - 1; i++) {
			masonry.wall(CORNERS[i][0], CORNERS[i][1], CORNERS[i + 1][0], CORNERS[i + 1][1], WALL_TOP, 3, -1, WALL);
		}
		for (int i = 0; i < CORNERS.length - 1; i++) {
			double[] a = CORNERS[i];
			double[] b = CORNERS[i + 1];
			if (i > 0) {
				int x = (int) a[0];
				int z = (int) a[1];
				if (canvas.ground(x, z) < WALL_TOP - 4) {
					masonry.tower(x, z, 5, WALL_TOP + 4, false, WALL, Math.abs(x) > Math.abs(z) ? Direction.Axis.Z : Direction.Axis.X, WALL_TOP);
					watchtower(x, z, 3, WALL_TOP + 4, 9 + i % 3 * 3, i % 2 == 0);
					canvas.spots.add(new Canvas.Spot("archer", new BlockPos(x + 1, WALL_TOP + 5, z + 4), 0));
				}
			}
			if (i != 5) {
				double length = Math.hypot(b[0] - a[0], b[1] - a[1]);
				int more = length > 45 ? 2 : 1;
				for (int k = 1; k <= more; k++) {
					double t = k / (more + 1.0);
					int x = (int) mix(a[0], b[0], t);
					int z = (int) mix(a[1], b[1], t);
					if (canvas.ground(x, z) < WALL_TOP - 2) {
						watchtower(x, z, 2, WALL_TOP, 11 + (i + k) % 3 * 3, true);
					}
				}
			}
		}
		gate();
	}

	/** Four posts with crossed beams, a room of planks under a pointed roof, and maybe a red flag. */
	private void watchtower(int cx, int cz, int r, int y, int high, boolean flag) {
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sz = -1; sz <= 1; sz += 2) {
				canvas.box(cx + sx * r, y + 1, cz + sz * r, cx + sx * r, y + high + 4, cz + sz * r, Blocks.SPRUCE_LOG);
			}
		}
		for (int v = y + 3; v < y + high; v += 3) {
			for (int i = -r + 1; i < r; i++) {
				canvas.set(cx + i, v, cz - r, Blocks.SPRUCE_FENCE);
				canvas.set(cx + i, v, cz + r, Blocks.SPRUCE_FENCE);
				canvas.set(cx - r, v, cz + i, Blocks.SPRUCE_FENCE);
				canvas.set(cx + r, v, cz + i, Blocks.SPRUCE_FENCE);
			}
		}
		int floor = y + high;
		canvas.box(cx - r - 1, floor, cz - r - 1, cx + r + 1, floor, cz + r + 1, PLANKS);
		for (int i = -r - 1; i <= r + 1; i++) {
			for (int s = -1; s <= 1; s += 2) {
				canvas.set(cx + i, floor - 1, cz + s * (r + 1), hung(Blocks.SPRUCE_STAIRS, s > 0 ? Direction.NORTH : Direction.SOUTH));
				canvas.set(cx + s * (r + 1), floor - 1, cz + i, hung(Blocks.SPRUCE_STAIRS, s > 0 ? Direction.WEST : Direction.EAST));
				canvas.set(cx + i, floor + 1, cz + s * (r + 1), Blocks.SPRUCE_FENCE);
				canvas.set(cx + s * (r + 1), floor + 1, cz + i, Blocks.SPRUCE_FENCE);
			}
		}
		for (int v = y + 1; v <= floor; v++) {
			canvas.set(cx, v, cz, Blocks.LADDER.defaultBlockState().setValue(net.minecraft.world.level.block.LadderBlock.FACING, Direction.SOUTH));
			canvas.set(cx, v, cz - 1, Blocks.SPRUCE_LOG);
		}
		masonry.cone(cx, cz, r + 2, floor + 5, false, 1.5, GOLDEN);
		canvas.set(cx, floor + 4, cz, Style.LAMP);
		canvas.set(cx, floor + 5, cz, Blocks.OAK_PLANKS);
		if (flag) {
			int top = floor + 5 + (int) Math.ceil((r + 3) * 1.5);
			masonry.flag(cx, top, cz, 6, Blocks.RED_WOOL, Blocks.SPRUCE_FENCE);
		}
	}

	private void gate() {
		canvas.box(GATE_X - 12, -1, GATE_Z - 5, GATE_X + 12, WALL_TOP + 5, GATE_Z + 4, GREY);
		for (int x = GATE_X - 12; x <= GATE_X + 12; x++) {
			for (int z = GATE_Z - 5; z <= GATE_Z + 4; z++) {
				canvas.use(x, z, Canvas.WALL);
				if (Math.abs(x - GATE_X) <= 5) {
					canvas.ground(x, z, 0);
					canvas.set(x, 0, z, ROAD.at(x, 0, z));
				}
				boolean edge = z == GATE_Z - 5 || z == GATE_Z + 4;
				if (edge) {
					canvas.set(x, WALL_TOP + 6, z, GREY.at(x, 1, z));
					if (Math.floorMod(x, 4) < 2) {
						canvas.set(x, WALL_TOP + 7, z, Blocks.STONE_BRICK_SLAB);
					}
				}
			}
			int a = Math.abs(x - GATE_X);
			int z = GATE_Z + 5;
			if (a == 7 || a == 12) {
				canvas.box(x, -1, z, x, WALL_TOP + 3, z, Blocks.POLISHED_ANDESITE);
				canvas.box(x, -1, z + 1, x, 4, z + 1, Blocks.STONE_BRICKS);
				canvas.set(x, 5, z + 1, stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH));
			} else if (a > 7) {
				canvas.box(x, 6, z - 1, x, 14, z - 1, Blocks.RED_WOOL);
				canvas.box(x, 8, z - 1, x, 8, z - 1, Blocks.YELLOW_WOOL);
				canvas.set(x, 15, z, hung(Blocks.SPRUCE_STAIRS, Direction.NORTH));
			}
			// A gallery of wood over the gate, with its own roof.
			canvas.set(x, 16, z, Style.beam(Blocks.SPRUCE_LOG, Direction.Axis.X));
			canvas.set(x, 16, z + 1, hung(Blocks.SPRUCE_STAIRS, Direction.NORTH));
			for (int y = 17; y <= 20; y++) {
				canvas.set(x, y, z + 1, Math.floorMod(x - GATE_X, 4) == 0 ? Blocks.SPRUCE_LOG : y == 18 || y == 19 ? Blocks.SPRUCE_FENCE : Blocks.OAK_PLANKS);
				canvas.set(x, y, z, Blocks.AIR);
			}
			for (int i = 0; i < 4; i++) {
				canvas.set(x, 21 + i, z + 2 - i, stairs(i == 0 ? Blocks.SPRUCE_STAIRS : Blocks.OAK_STAIRS, Direction.NORTH));
				canvas.box(x, 21, z + 1 - i, x, 20 + i, z + 1 - i, Blocks.OAK_PLANKS);
			}
		}
		masonry.passage(GATE_X, 0, GATE_Z, 4, 11, -5, 5, Direction.Axis.Z, blend(Blocks.POLISHED_ANDESITE, Blocks.POLISHED_DIORITE));
		canvas.box(GATE_X - 10, WALL_TOP + 1, GATE_Z - 2, GATE_X + 10, WALL_TOP + 3, GATE_Z - 1, Blocks.AIR);
		for (int x = -4; x <= 4; x++) {
			for (int y = 9; y <= 12; y++) {
				canvas.add(GATE_X + x, y, GATE_Z, Blocks.IRON_BARS.defaultBlockState());
			}
		}
		for (int s = -1; s <= 1; s += 2) {
			int x = GATE_X + s * 14;
			masonry.tower(x, GATE_Z, 5, WALL_TOP + 10, false, WALL, Direction.Axis.X, WALL_TOP);
			watchtower(x, GATE_Z, 3, WALL_TOP + 10, 7, true);
			canvas.set(GATE_X + s * 5, 7, GATE_Z + 5, hung(Blocks.STONE_BRICK_STAIRS, s > 0 ? Direction.EAST : Direction.WEST));
			canvas.set(GATE_X + s * 5, 6, GATE_Z + 5, Style.LAMP);
			for (int z = GATE_Z + 7; z < GATE_Z + 10; z++) {
				canvas.use(GATE_X + s * 7, z, Canvas.KEPT);
				canvas.ground(GATE_X + s * 7, z, 0);
			}
			canvas.spots.add(new Canvas.Spot(s < 0 ? "captain" : "guard", new BlockPos(GATE_X + s * 7, 1, GATE_Z + 8), 0));
			canvas.spots.add(new Canvas.Spot("archer", new BlockPos(GATE_X + s * 4, WALL_TOP + 6, GATE_Z + 2), 0));
		}
		canvas.places.put("gate", new BlockPos(GATE_X, 1, GATE_Z + 11));
	}

	// ---- the castle ----
	private void castle() {
		int y = TOP_Y;
		int cx = HILL_X;
		for (int x = cx - 40; x <= cx + 40; x++) {
			for (int z = HILL_Z - 40; z <= HILL_Z + 40; z++) {
				if (Math.hypot(x - cx, z - HILL_Z) < PLATEAU - 1 && canvas.ground(x, z) >= y - 1) {
					canvas.ground(x, z, y);
					canvas.rock(x, z, false);
					canvas.top(x, z, ROAD.at(x, y, z));
					canvas.use(x, z, Canvas.WALL);
				}
			}
		}
		// A low curtain wall between round towers, open where the stairs arrive.
		double[][] towers = {{-24, 6}, {-26, -14}, {-11, -27}, {12, -27}, {26, -13}, {24, 7}};
		for (int i = 0; i < towers.length - 1; i++) {
			masonry.wall(cx + towers[i][0], HILL_Z + towers[i][1], cx + towers[i + 1][0], HILL_Z + towers[i + 1][1], y + 7, 1.6, 1, KEEP);
		}
		int[] highs = {13, 22, 17, 26, 15, 19};
		for (int i = 0; i < towers.length; i++) {
			int tx = cx + (int) towers[i][0];
			int tz = HILL_Z + (int) towers[i][1];
			masonry.tower(tx, tz, 3, y + highs[i], i % 2 == 0, KEEP, Direction.Axis.X);
			masonry.hat(tx, tz, 3, y + highs[i], i % 2 == 0, 1.6, GOLDEN, Blocks.SPRUCE_LOG);
		}
		// The keep, tower on tower.
		int kz = HILL_Z - 15;
		masonry.tower(cx, kz, 7, y + 27, false, KEEP, Direction.Axis.X);
		masonry.tower(cx - 2, kz - 1, 4, y + 42, false, KEEP, Direction.Axis.X);
		masonry.hat(cx - 2, kz - 1, 4, y + 42, false, 1.7, GOLDEN, Blocks.SPRUCE_LOG);
		masonry.flag(cx - 2, y + 56, kz - 1, 7, Blocks.RED_WOOL, Blocks.SPRUCE_FENCE);
		watchtower(cx + 9, kz + 1, 2, y + 20, 8, true);
		canvas.box(cx + 6, y + 19, kz - 2, cx + 12, y + 20, kz + 4, PLANKS);
		hall();
	}

	/** The Hall of the Hunt: a long house of heavy timber before the keep. */
	private void hall() {
		int y = TOP_Y;
		int x1 = HILL_X - 15;
		int x2 = HILL_X + 15;
		int z1 = HILL_Z - 7;
		int z2 = HILL_Z + 11;
		int walls = 9;
		for (int x = x1; x <= x2; x++) {
			for (int z = z1; z <= z2; z++) {
				boolean side = x == x1 || x == x2;
				boolean front = z == z1 || z == z2;
				canvas.set(x, y, z, Math.floorMod(x + z, 7) == 0 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_PLANKS);
				for (int v = 1; v <= walls; v++) {
					BlockState state = Blocks.AIR.defaultBlockState();
					if (side || front) {
						int n = side ? z - z1 : x - x1;
						boolean post = n % 5 == 0;
						boolean glass = !post && v >= 4 && v <= 6 && n % 5 != 1 && n % 5 != 4;
						state = post ? Blocks.SPRUCE_LOG.defaultBlockState() : v <= 2 ? WHITE.at(x, y + v, z) : v == walls ? Style.beam(Blocks.SPRUCE_LOG, side ? Direction.Axis.Z : Direction.Axis.X)
								: glass ? Blocks.ORANGE_STAINED_GLASS_PANE.defaultBlockState() : v == 3 ? Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState() : PLANKS.at(x, y + v, z);
					}
					canvas.set(x, y + v, z, state);
				}
			}
		}
		// The roof with its ridge along x.
		int half = (z2 - z1) / 2;
		for (int i = -1; i <= half; i++) {
			int v = y + walls + 1 + i;
			for (int x = x1 - 2; x <= x2 + 2; x++) {
				boolean edge = x < x1 - 1 || x > x2 + 1;
				Block block = edge || i < 0 ? Blocks.SPRUCE_STAIRS : Blocks.OAK_STAIRS;
				canvas.set(x, v, z1 + i, i == half ? Blocks.SPRUCE_PLANKS.defaultBlockState() : stairs(block, Direction.SOUTH));
				canvas.set(x, v, z2 - i, i == half ? Blocks.SPRUCE_PLANKS.defaultBlockState() : stairs(block, Direction.NORTH));
				for (int z = z1 + i + 1; z < z2 - i; z++) {
					canvas.set(x, v, z, x == x1 || x == x2 ? (Math.abs(z - (z1 + z2) / 2) < 3 && i > 1 && i < 5 ? Blocks.ORANGE_STAINED_GLASS_PANE.defaultBlockState() : PLANKS.at(x, v, z)) : Blocks.AIR.defaultBlockState());
				}
				if (i == half && x % 3 == 0) {
					canvas.set(x, v + 1, z1 + i, Blocks.SPRUCE_FENCE);
				}
			}
		}
		for (int x = x1 + 5; x < x2; x += 5) {
			canvas.box(x, y + walls, z1 + 1, x, y + walls, z2 - 1, (px, py, pz) -> Style.beam(Blocks.SPRUCE_LOG, Direction.Axis.Z));
			canvas.box(x, y + walls + 1, (z1 + z2) / 2, x, y + walls + half, (z1 + z2) / 2, Blocks.SPRUCE_LOG);
			for (int z = z1 + 4; z < z2; z += 10) {
				canvas.set(x, y + walls - 1, z, Blocks.IRON_CHAIN);
				canvas.set(x, y + walls - 2, z, Style.LAMP);
			}
		}
		// The porch with great horns of bone.
		canvas.box(HILL_X - 3, y + 1, z2, HILL_X + 3, y + 7, z2, WHITE);
		masonry.passage(HILL_X, y, z2, 2, 5, 0, 0, Direction.Axis.Z, Style.plain(Blocks.STRIPPED_SPRUCE_LOG));
		for (int s = -1; s <= 1; s += 2) {
			canvas.box(HILL_X + s * 4, y + 1, z2 + 3, HILL_X + s * 4, y + 7, z2 + 3, Blocks.SPRUCE_LOG);
			int[][] horn = {{2, 9}, {3, 9}, {4, 10}, {5, 11}, {5, 12}, {4, 13}, {6, 12}, {7, 13}, {7, 14}};
			for (int[] bit : horn) {
				canvas.set(HILL_X + s * bit[0], y + bit[1], z2 + 3, Blocks.BONE_BLOCK);
			}
			canvas.set(HILL_X + s * 4, y + 4, z2 + 4, Blocks.SPRUCE_FENCE);
			canvas.set(HILL_X + s * 4, y + 3, z2 + 4, Blocks.LANTERN);
			canvas.spots.add(new Canvas.Spot("guard", new BlockPos(HILL_X + s * 6, y + 1, z2 + 3), 0));
			for (int v = 0; v < 5; v++) {
				canvas.set(HILL_X + s * 9, y + 4 + v, z2 + 1, v == 1 ? Blocks.YELLOW_WOOL : Blocks.RED_WOOL);
				canvas.set(HILL_X + s * 10, y + 4 + v, z2 + 1, v == 1 ? Blocks.YELLOW_WOOL : Blocks.RED_WOOL);
			}
		}
		for (int i = 0; i <= 5; i++) {
			for (int z = z2 + 1; z <= z2 + 4; z++) {
				for (int s = -1; s <= 1; s += 2) {
					canvas.set(HILL_X + s * i, y + 8 + (5 - i) * 2 / 3, z, i == 0 ? Blocks.OAK_PLANKS.defaultBlockState() : stairs(z == z2 + 4 ? Blocks.SPRUCE_STAIRS : Blocks.OAK_STAIRS, s > 0 ? Direction.WEST : Direction.EAST));
				}
			}
		}
		canvas.box(HILL_X - 1, y + 9, z2 + 3, HILL_X + 1, y + 10, z2 + 3, Blocks.BONE_BLOCK);
		inside(x1, x2, z1, z2);
	}

	private void inside(int x1, int x2, int z1, int z2) {
		int y = TOP_Y;
		int cx = HILL_X;
		// A long fire in the middle, seats around it.
		for (int x = cx - 3; x <= cx + 3; x++) {
			for (int z = z1 + 7; z <= z1 + 10; z++) {
				boolean rim = Math.abs(x - cx) == 3 || z == z1 + 7 || z == z1 + 10;
				canvas.set(x, y + 1, z, rim ? Blocks.COBBLESTONE_SLAB : Blocks.CAMPFIRE);
			}
		}
		for (int s = -1; s <= 1; s += 2) {
			for (int z = z1 + 7; z <= z1 + 10; z++) {
				canvas.set(cx + s * 5, y + 1, z, stairs(Blocks.SPRUCE_STAIRS, s > 0 ? Direction.EAST : Direction.WEST));
			}
		}
		canvas.box(cx - 1, y + 1, z1 + 11, cx + 1, y + 1, z2 - 1, Blocks.RED_CARPET);
		// The great map fills the back wall: sea, forests, sand and snow in a frame of dark wood.
		for (int x = cx - 5; x <= cx + 5; x++) {
			for (int v = 2; v <= 8; v++) {
				boolean frame = Math.abs(x - cx) == 5 || v == 2 || v == 8;
				double height = noise(x / 3.0, v / 2.4, 4);
				canvas.set(x, y + v, z1, frame ? Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState() : (height < 0.38 ? Blocks.CYAN_TERRACOTTA : height < 0.52 ? Blocks.GREEN_TERRACOTTA : height < 0.64 ? Blocks.LIME_TERRACOTTA
						: height < 0.72 ? Blocks.YELLOW_TERRACOTTA : Blocks.WHITE_TERRACOTTA).defaultBlockState());
			}
		}
		canvas.places.put("map", new BlockPos(cx, y + 4, z1));
		canvas.set(cx - 5, y + 9, z1 + 1, Blocks.LANTERN);
		canvas.set(cx + 5, y + 9, z1 + 1, Blocks.LANTERN);
		// The shop in the west.
		for (int z = z1 + 2; z <= z1 + 10; z++) {
			canvas.set(x1 + 4, y + 1, z, z == z1 + 6 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : hung(Blocks.SPRUCE_STAIRS, Direction.WEST));
			canvas.box(x1 + 1, y + 1, z, x1 + 1, y + 3, z, (px, py, pz) -> ((py + pz) % 3 == 0 ? Blocks.BARREL : py % 2 == 0 ? Blocks.TARGET : Blocks.HAY_BLOCK).defaultBlockState());
		}
		canvas.set(x1 + 4, y + 2, z1 + 6, Blocks.LANTERN);
		canvas.spots.add(new Canvas.Spot("guild_master", new BlockPos(x1 + 3, y + 1, z1 + 4), -90));
		canvas.spots.add(new Canvas.Spot("examiner", new BlockPos(x1 + 3, y + 1, z1 + 8), -90));
		for (int x = cx + 5; x <= cx + 6; x++) {
			canvas.set(x, y + 1, z2 - 1, Blocks.SPRUCE_PLANKS);
			canvas.things.put(new BlockPos(x, y + 2, z2 - 1), new Canvas.Thing("board", Direction.NORTH, 0));
		}
		canvas.places.put("board", new BlockPos(cx + 5, y + 2, z2 - 1));
		// Trophies in the east.
		for (int i = 0; i < 12; i++) {
			int x = i % 2 == 0 ? x2 - 1 : x2 - 5;
			int z = z1 + 2 + i / 2 * 3;
			if (z >= z2) {
				continue;
			}
			canvas.set(x, y + 1, z, Blocks.STRIPPED_DARK_OAK_LOG);
			canvas.things.put(new BlockPos(x, y + 2, z), new Canvas.Thing("trophy", Direction.WEST, 1 + i));
		}
		canvas.places.put("statue", new BlockPos(x2 - 3, y + 1, z1 + 2));
		canvas.places.put("trophies", new BlockPos(x2 - 3, y + 1, z1 + 9));
		canvas.places.put("hall", new BlockPos(cx, y + 1, z2 + 6));
	}

	// ---- roads ----
	private void roads() {
		// Around the cliff up to the castle: always near the outer edge of the ledge.
		int steps = 120;
		double from = 0.02;
		double to = 3.2;
		double[] points = new double[steps * 2 + 2];
		for (int i = 0; i <= steps; i++) {
			double a = mix(from, to, (double) i / steps);
			double angle = (-a - 0.1) * Math.PI * 2;
			double r = (HILL - LEDGE * (a + 0.17)) / bulge(angle);
			points[i * 2] = HILL_X + Math.cos(angle) * r;
			points[i * 2 + 1] = HILL_Z + Math.sin(angle) * r;
		}
		stair();
		spiral = streets.street(4.5, ROAD, Blocks.COBBLESTONE_SLAB, points);
		streets.street(9, ROAD, Blocks.COBBLESTONE_SLAB, GATE_X, GATE_Z - 4, GATE_X - 2, 112, 10, 92, SQUARE_X, SQUARE_Z);
		streets.street(7, ROAD, Blocks.COBBLESTONE_SLAB, SQUARE_X, SQUARE_Z, -24, 60, HILL_X, 50);
		square();
		streets.street(6, ROAD, Blocks.COBBLESTONE_SLAB, SQUARE_X, SQUARE_Z, 34, 52, 72, 40, 104, 6, 116, -34, 96, -72, 62, -84);
		streets.street(5, ROAD, Blocks.COBBLESTONE_SLAB, 10, 96, 50, 98, 90, 88, 116, 56, 126, 14);
		streets.street(5, ROAD, Blocks.COBBLESTONE_SLAB, 10, 96, -30, 98, -70, 82, -84, 62);
		streets.street(5, ROAD, Blocks.COBBLESTONE_SLAB, SQUARE_X, SQUARE_Z, 40, 76, 78, 64, 104, 6);
		streets.street(5, ROAD, Blocks.COBBLESTONE_SLAB, 34, 52, 62, 12, 84, -20, 116, -34);
		streets.street(4, ROAD, Blocks.COBBLESTONE_SLAB, 72, 40, 62, 12);
		streets.street(4, ROAD, Blocks.COBBLESTONE_SLAB, HILL_X, 52, -66, 62, -70, 82);
		// Out into the woods.
		streets.street(7, MUD_ROAD, null, GATE_X, GATE_Z + 5, 30, 160, 12, 186, 18, 214, 8, 253);
		streets.street(4, MUD_ROAD, null, 26, 172, 70, 180, 118, 158, 160, 120, 210, 108, 253, 96);
		streets.street(4, MUD_ROAD, null, 14, 184, -50, 176, -110, 152, -160, 100, -206, 88, -253, 70);
	}

	/** One straight flight of steps cut into the rock, from the lower town to the castle. */
	private void stair() {
		int foot = HILL_Z + (int) HILL + 6;
		int end = HILL_Z + PLATEAU - 4;
		int up = Math.max(0, canvas.ground(HILL_X, foot));
		int[] heights = new int[foot - end + 1];
		// From above: never more than one block per step, with landings on the ledges.
		int y = TOP_Y;
		for (int z = end; z <= foot; z++) {
			int ground = canvas.ground(HILL_X, z);
			y = Math.max(up, Math.max(y - 1, Math.min(y, ground)));
			heights[z - end] = y;
		}
		for (int z = end; z <= foot; z++) {
			int h = heights[z - end];
			boolean step = z > end && heights[z - end - 1] > h;
			for (int dx = -5; dx <= 5; dx++) {
				int x = HILL_X + dx;
				canvas.use(x, z, Canvas.STREET);
				if (Math.abs(dx) <= 3) {
					canvas.foot(x, h, z, GREY);
					canvas.set(x, h, z, ROAD.at(x, 1, z).is(Blocks.DIRT_PATH) || ROAD.at(x, 1, z).is(Blocks.GRAVEL) ? Blocks.STONE_BRICKS.defaultBlockState() : ROAD.at(x, 1, z));
					canvas.box(x, h + 1, z, x, h + 12, z, Blocks.AIR);
					if (step) {
						canvas.set(x, h + 1, z, stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH));
					}
					canvas.ground(x, z, Math.min(canvas.ground(x, z), h));
				} else if (Math.abs(dx) == 4) {
					// Open where the road crosses.
					boolean landing = !step && z > end && z < foot && heights[z - end - 1] == h && heights[z - end + 1] == h;
					canvas.foot(x, landing ? h : h + 1, z, GREY);
					canvas.box(x, h + 2, z, x, h + 12, z, Blocks.AIR);
					if (!landing) {
						canvas.set(x, h + 2, z, Blocks.STONE_BRICK_SLAB);
						if (z % 6 == 0) {
							canvas.set(x, h + 2, z, Blocks.STONE_BRICK_WALL);
							canvas.set(x, h + 3, z, Blocks.LANTERN);
						}
					} else {
						canvas.set(x, h + 1, z, Blocks.AIR);
					}
				} else {
					canvas.use(x, z, Canvas.FREE);
				}
			}
			if (z % 4 == 0) {
				canvas.walks.add(new BlockPos(HILL_X, h + (step ? 2 : 1), z));
			}
		}
	}

	private void square() {
		for (int x = SQUARE_X - 17; x <= SQUARE_X + 17; x++) {
			for (int z = SQUARE_Z - 15; z <= SQUARE_Z + 15; z++) {
				double d = Math.hypot((x - SQUARE_X) / 1.15, z - SQUARE_Z);
				if (d > 13 || canvas.use(x, z) == Canvas.WALL) {
					continue;
				}
				canvas.ground(x, z, 0);
				canvas.top(x, z, ROAD.at(x, 0, z));
				canvas.box(x, 1, z, x, 2, z, Blocks.AIR);
				canvas.use(x, z, Canvas.STREET);
			}
		}
		// A hunter's spear with a skull: the sign of the city.
		for (int dx = -3; dx <= 3; dx++) {
			for (int dz = -3; dz <= 3; dz++) {
				int far = Math.max(Math.abs(dx), Math.abs(dz));
				canvas.use(SQUARE_X + dx, SQUARE_Z + dz, Canvas.KEPT);
				canvas.set(SQUARE_X + dx, 1, SQUARE_Z + dz, far == 3 ? Blocks.STONE_BRICK_SLAB.defaultBlockState() : GREY.at(dx, 1, dz));
				if (far < 2) {
					canvas.set(SQUARE_X + dx, 2, SQUARE_Z + dz, WHITE.at(dx, 2, dz));
				}
			}
		}
		canvas.box(SQUARE_X, 3, SQUARE_Z, SQUARE_X, 12, SQUARE_Z, Blocks.STRIPPED_SPRUCE_LOG);
		canvas.box(SQUARE_X - 1, 8, SQUARE_Z, SQUARE_X + 1, 9, SQUARE_Z + 1, Blocks.BONE_BLOCK);
		for (int s = -1; s <= 1; s += 2) {
			canvas.set(SQUARE_X + s * 2, 10, SQUARE_Z, Blocks.BONE_BLOCK);
			canvas.set(SQUARE_X + s * 3, 11, SQUARE_Z, Blocks.BONE_BLOCK);
			canvas.set(SQUARE_X + s * 3, 12, SQUARE_Z, Blocks.BONE_BLOCK);
		}
		canvas.box(SQUARE_X, 13, SQUARE_Z, SQUARE_X, 14, SQUARE_Z, Blocks.IRON_BLOCK);
		canvas.set(SQUARE_X, 15, SQUARE_Z, Blocks.LIGHTNING_ROD);
	}

	// ---- the arena ----
	/** A ring of sand with rows of seats behind wooden walls. */
	private void arena() {
		int cx = 32;
		int cz = 14;
		// Where most of the ground around it lies.
		int y = Math.max(0, canvas.ground(cx, cz));
		for (int x = cx - 24; x <= cx + 24; x++) {
			for (int z = cz - 24; z <= cz + 24; z++) {
				double d = Math.hypot(x - cx, z - cz);
				if (d > 22.5 || canvas.use(x, z) != Canvas.FREE && d > 19) {
					continue;
				}
				boolean door = Math.abs(x - cx) <= 2 && z > cz;
				canvas.use(x, z, Canvas.HOUSE);
				canvas.ground(x, z, y);
				canvas.rock(x, z, false);
				canvas.box(x, y + 1, z, x, y + 16, z, Blocks.AIR);
				if (d < 11.5) {
					canvas.top(x, z, (chance(x, 3, z) < 0.7 ? Blocks.SAND : Blocks.COARSE_DIRT).defaultBlockState());
				} else if (door) {
					canvas.top(x, z, ROAD.at(x, 2, z));
				} else if (d < 12.7) {
					canvas.box(x, y + 1, z, x, y + 3, z, (px, py, pz) -> py == y + 3 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : GREY.at(px, py, pz));
				} else if (d < 20.5) {
					int row = (int) ((d - 12.7) / 1.95);
					canvas.box(x, y + 1, z, x, y + 1 + row, z, GREY);
					boolean seat = (d - 12.7) % 1.95 > 0.9;
					canvas.set(x, y + 2 + row, z, seat ? stairs(Blocks.SPRUCE_STAIRS, Masonry.side(x - cx, z - cz)) : Blocks.SPRUCE_SLAB.defaultBlockState());
				} else {
					int part = Math.floorMod((int) Math.round(Math.atan2(z - cz, x - cx) * 40 / Math.PI), 5);
					canvas.box(x, y + 1, z, x, y + (part == 0 ? 11 : 9), z, part == 0 ? Style.plain(Blocks.SPRUCE_LOG) : (px, py, pz) -> py - y < 4 ? GREY.at(px, py, pz) : py - y == 7 ? Blocks.RED_WOOL.defaultBlockState() : PLANKS.at(px, py, pz));
				}
			}
		}
		for (int i = 0; i < 8; i++) {
			double angle = (i + 0.5) * Math.PI / 4;
			int x = cx + (int) Math.round(Math.cos(angle) * 21);
			int z = cz + (int) Math.round(Math.sin(angle) * 21);
			masonry.flag(x, y + 10, z, 6, i % 2 == 0 ? Blocks.RED_WOOL : Blocks.YELLOW_WOOL, Blocks.SPRUCE_FENCE);
		}
		for (int s = -1; s <= 1; s += 2) {
			canvas.box(cx + s * 3, y + 1, cz + 22, cx + s * 3, y + 9, cz + 23, Blocks.SPRUCE_LOG);
			canvas.set(cx + s * 3, y + 5, cz + 24, Blocks.LANTERN.defaultBlockState());
			canvas.set(cx + s * 3, y + 6, cz + 24, Blocks.SPRUCE_FENCE);
		}
		canvas.box(cx - 3, y + 9, cz + 22, cx + 3, y + 10, cz + 23, Blocks.SPRUCE_PLANKS);
		canvas.box(cx - 1, y + 10, cz + 24, cx + 1, y + 11, cz + 24, Blocks.BONE_BLOCK);
		for (int z = cz + 23; z < cz + 34; z++) {
			for (int x = cx - 2; x <= cx + 2; x++) {
				if (canvas.use(x, z) == Canvas.FREE) {
					canvas.use(x, z, Canvas.STREET);
					canvas.top(x, z, ROAD.at(x, 2, z));
				}
			}
		}
		canvas.spots.add(new Canvas.Spot("arena", new BlockPos(cx, y + 1, cz + 9), 0));
		canvas.places.put("arena", new BlockPos(cx, y + 1, cz + 13));
	}

	// ---- houses ----
	private House special(int x, int z, int wide, int deep, House.Form form) {
		return House.of(streets.nearest(x, z, wide, deep), Styles.HUNTERS, random, form, wide, deep);
	}

	private void shops() {
		special(-22, 74, 13, 11, House.Form.LONG).shop("general", Blocks.BARREL, Blocks.BOOKSHELF, Blocks.HAY_BLOCK, Blocks.LOOM, Blocks.DECORATED_POT).awning(Blocks.WHITE_WOOL, Blocks.RED_WOOL).sign("", "General Store", "", "");
		special(14, 74, 13, 11, House.Form.LONG).shop("fletcher", Blocks.FLETCHING_TABLE, Blocks.TARGET, Blocks.BARREL, Blocks.HAY_BLOCK, Blocks.FLETCHING_TABLE).awning(Blocks.GREEN_WOOL, Blocks.BROWN_WOOL).sign("", "Fletcher", "and Trapper", "");
		special(-24, 56, 11, 11, House.Form.MERCHANT).shop("bank", Blocks.IRON_BLOCK, Blocks.BARREL, Blocks.GOLD_BLOCK, Blocks.BOOKSHELF).sign("", "Bank", "27 slots, the same", "in every city");
		special(10, 90, 9, 11, House.Form.TALL).shop("essence", Blocks.BOOKSHELF, Blocks.ENCHANTING_TABLE, Blocks.AMETHYST_BLOCK, Blocks.BREWING_STAND).sign("", "Essence", "Exchange", "");
		special(14, 60, 9, 11, House.Form.TALL).shop("bakery", Blocks.SMOKER, Blocks.HAY_BLOCK, Blocks.BARREL, Blocks.SMOKER).awning(Blocks.WHITE_WOOL, Blocks.ORANGE_WOOL).sign("", "Bakery", "", "");
		Cairnhold.inn(special(-10, 92, 17, 13, House.Form.LONG));
		Cairnhold.caravan(streets.nearest(38, 112, 19, 13));
	}

	private void houses() {
		for (Streets.Street street : streets.all) {
			boolean up = street == spiral;
			streets.houses(street, up ? 0 : 1, 2, up, up ? 15 : 6, at -> {
				boolean inside = isInside(at.getX(), at.getZ());
				// The back of the cliff belongs to the pines.
				boolean back = up && at.getZ() < HILL_Z - 40;
				return !inside && !up || back && random.nextInt(3) > 0 ? null : Styles.HUNTERS;
			});
			streets.lamps(street, up ? 13 : 15, Wood.SPRUCE);
		}
	}

	/** Behind the city wall. */
	private static boolean isInside(int x, int z) {
		boolean inside = false;
		for (int i = 0, j = CORNERS.length - 1; i < CORNERS.length; j = i++) {
			double[] a = CORNERS[i];
			double[] b = CORNERS[j];
			if (a[1] > z != b[1] > z && x < (b[0] - a[0]) * (z - a[1]) / (b[1] - a[1]) + a[0]) {
				inside = !inside;
			}
		}
		return inside;
	}

	/** White needles of rock lean on the cliff, a rail runs along the road, green hangs over the edges. */
	private void cliffs() {
		for (double a = 0.1; a < 3.9; a += 0.028 / Math.max(0.25, 1 - a / 4.6)) {
			if (random.nextInt(5) < 2) {
				continue;
			}
			double angle = (-a - 0.1) * Math.PI * 2;
			double r = (HILL - LEDGE * (a - 0.06)) / bulge(angle);
			int x = HILL_X + (int) Math.round(Math.cos(angle) * r);
			int z = HILL_Z + (int) Math.round(Math.sin(angle) * r);
			if (Math.abs(x - HILL_X) < 9 && z > HILL_Z) {
				continue;
			}
			needle(x, z, 1.4 + random.nextDouble() * 1.7, 1 + random.nextInt(8));
		}
		for (int x = -Canvas.HALF; x < Canvas.HALF; x++) {
			for (int z = -Canvas.HALF; z < Canvas.HALF; z++) {
				int g = canvas.ground(x, z);
				if (g < 5 || canvas.use(x, z) != Canvas.FREE || !canvas.isFree(x, g + 1, z)) {
					continue;
				}
				for (Direction side : Direction.Plane.HORIZONTAL) {
					int nx = x + side.getStepX();
					int nz = z + side.getStepZ();
					int down = canvas.ground(nx, nz);
					if (g - down > 4 && canvas.isFree(nx, g, nz)) {
						if (noise(x / 6.0, 9, z / 6.0) > 0.45) {
							canvas.set(x, g + 1, z, (chance(x, 9, z) < 0.25 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.SPRUCE_LEAVES).defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
							int hang = 1 + random.nextInt(4);
							for (int i = 0; i < hang && canvas.isFree(nx, g - i, nz); i++) {
								canvas.set(nx, g - i, nz, (chance(nx, i, nz) < 0.3 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.AZALEA_LEAVES).defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
							}
						} else {
							canvas.set(x, g + 1, z, Blocks.SPRUCE_FENCE);
						}
						break;
					}
				}
			}
		}
	}

	/** @param more blocks above the edge it leans on */
	private void needle(int cx, int cz, double r, int more) {
		int foot = Integer.MAX_VALUE;
		int top = Integer.MIN_VALUE;
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				foot = Math.min(foot, canvas.ground(cx + dx, cz + dz));
				top = Math.max(top, canvas.ground(cx + dx, cz + dz));
			}
		}
		if (top - foot < 9) {
			return;
		}
		top += more;
		for (int dx = -4; dx <= 4; dx++) {
			for (int dz = -4; dz <= 4; dz++) {
				int x = cx + dx;
				int z = cz + dz;
				byte use = canvas.use(x, z);
				if (use != Canvas.FREE) {
					continue;
				}
				double d = Math.hypot(dx, dz);
				for (int y = canvas.ground(x, z); y <= top; y++) {
					double t = (double) (y - foot) / (top - foot);
					if (d <= r * (1.35 - t) + (chance(x, y / 3, z) - 0.5) * 0.7) {
						canvas.set(x, y, z, WHITE.at(x, y / 2, z));
						canvas.use(x, z, Canvas.KEPT);
					}
				}
			}
		}
	}

	private void trees() {
		for (int i = 0; i < 5200; i++) {
			int x = random.nextInt(490) - 245;
			int z = random.nextInt(490) - 245;
			double far = Math.hypot(x, z);
			boolean hill = Math.hypot(x - HILL_X, z - HILL_Z) < HILL;
			boolean town = isInside(x, z);
			if (far > 243 || canvas.rock(x, z)) {
				continue;
			}
			double wood = noise(x / 26.0, 12, z / 26.0);
			if (hill) {
				if (random.nextInt(z < HILL_Z - 20 ? 2 : 5) == 0 && nature.room(x, z, 2)) {
					nature.spruce(x, z, 7 + random.nextInt(9));
				}
			} else if (town) {
				if (random.nextInt(8) == 0 && nature.room(x, z, 3)) {
					nature.spruce(x, z, 8 + random.nextInt(6));
				}
			} else if (wood > 0.42 && nature.room(x, z, 3) || random.nextInt(9) == 0 && nature.room(x, z, 3)) {
				if (random.nextInt(9) == 0) {
					nature.oak(x, z, 0.7 + random.nextDouble());
				} else {
					nature.spruce(x, z, 12 + random.nextInt(15));
				}
			}
		}
		nature.meadow(0.4, Blocks.FERN, Blocks.FERN, Blocks.POPPY, Blocks.OXEYE_DAISY, Blocks.SWEET_BERRY_BUSH);
	}
}
