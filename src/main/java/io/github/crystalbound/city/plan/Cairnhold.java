package io.github.crystalbound.city.plan;

import static io.github.crystalbound.city.plan.Style.hung;
import static io.github.crystalbound.city.plan.Style.stairs;
import static io.github.crystalbound.city.plan.Style.topSlab;
import static io.github.crystalbound.worldgen.arena.Shapes.blend;
import static io.github.crystalbound.worldgen.arena.Shapes.chance;
import static io.github.crystalbound.worldgen.arena.Shapes.mix;
import static io.github.crystalbound.worldgen.arena.Shapes.noise;
import static io.github.crystalbound.worldgen.arena.Shapes.smooth;
import static io.github.crystalbound.worldgen.arena.Shapes.stains;

import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import java.util.List;
import java.util.Random;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The city of the smiths. A citadel is built into a mountain in the north, a stone ring wall lies around the old town at its foot, a black aqueduct brings water from the west.
 * Farmers live outside in the south, and a river runs around the east.
 */
final class Cairnhold {
	private static final int PEAK_Z = -98;
	/** The middle and the size of the ring wall. */
	private static final int RING_Z = -50;
	private static final double RING = 90;
	private static final int RING_TOP = 17;
	private static final int GATE_Z = 40;
	/** Where the round gate stands and how high the old town is there. */
	private static final int MOON_Z = -27;
	private static final int MOON_Y = 12;
	/** The floor of the great hall in the mountain. */
	private static final int HALL_Y = 22;
	private static final int FRONT = -47;

	private static final Paint PALE = stains(5, Blocks.STONE_BRICKS, Blocks.ANDESITE, Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE, Blocks.STONE_BRICKS);
	private static final Paint PILLAR = blend(Blocks.POLISHED_DIORITE, Blocks.DIORITE, Blocks.POLISHED_ANDESITE);
	private static final Paint COLUMN = blend(Blocks.CALCITE, Blocks.POLISHED_DIORITE);
	private static final Paint DARK = blend(Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_BRICKS, Blocks.POLISHED_DEEPSLATE);
	private static final Paint GRAVEL_ROAD = blend(Blocks.GRAVEL, Blocks.GRAVEL, Blocks.ANDESITE, Blocks.DIRT_PATH);
	private static final Paint CITY_ROAD = blend(Blocks.STONE_BRICKS, Blocks.COBBLESTONE, Blocks.ANDESITE, Blocks.POLISHED_ANDESITE);
	private static final Masonry.Look WALL = new Masonry.Look(PALE, PILLAR, Style.plain(Blocks.DARK_OAK_PLANKS), Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB);
	private static final Masonry.Look CROWN = new Masonry.Look(PALE, PILLAR, null, Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB);
	private static final Style.Roof SLATE = new Style.Roof(Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_SLAB, Blocks.DARK_OAK_STAIRS);
	private static final Style.Roof ORANGE = new Style.Roof(Blocks.ACACIA_STAIRS, Blocks.ACACIA_PLANKS, Blocks.ACACIA_SLAB, Blocks.SPRUCE_STAIRS);

	private final Canvas canvas = new Canvas();
	private final Random random = new Random(1201);
	private final Masonry masonry = new Masonry(canvas);
	private final Nature nature = new Nature(canvas, random);
	private final Streets streets = new Streets(canvas, random);
	private Streets.Street main;
	private Streets.Street avenue;

	Canvas draw() {
		land();
		green();
		river();
		ringWall();
		citadel();
		moonGate();
		streets();
		aqueduct();
		shops();
		houses();
		pave();
		outerWall();
		fields();
		trees();
		canvas.join();
		return canvas;
	}

	// ---- the land ----
	/** How high the mountain is here above the plain, below 0 outside. */
	private static double mountain(int x, int z) {
		double dx = x;
		double dz = (z - PEAK_Z) * 1.02;
		double angle = Math.atan2(dz, dx);
		double far = Math.hypot(dx, dz);
		double wide = 88 + 22 * (noise(Math.cos(angle) * 2.5 + 9, 1, Math.sin(angle) * 2.5 + 9) - 0.5);
		double t = 1 - far / wide;
		if (t <= 0) {
			return t * 20;
		}
		// Ribs run down from the peak, small steps break them.
		double rib = Math.abs(noise(Math.cos(angle) * 7 + 20, far / 34, Math.sin(angle) * 7 + 20) - 0.5) * 2;
		double crag = noise(x / 7.0, 3, z / 7.0) - 0.5;
		double h = Math.min(134 * Math.pow(t, 1.12), 96 + 40 * t) + (rib - 0.45) * 46 * t * (1.25 - t) + crag * 18 * Math.min(1, t * 4);
		double step = 5;
		double in = h / step - Math.floor(h / step);
		return mix(h, (Math.floor(h / step) + smooth(in * 1.8 - 0.4)) * step, 0.7);
	}

	private static double fromRing(int x, int z) {
		return Math.hypot(x, z - RING_Z);
	}

	private void land() {
		Paint grey = stains(6, Blocks.STONE, Blocks.ANDESITE, Blocks.STONE, Blocks.TUFF, Blocks.STONE);
		Paint high = stains(5, Blocks.ANDESITE, Blocks.DIORITE, Blocks.CALCITE, Blocks.DIORITE);
		canvas.stone = (x, y, z) -> {
			double line = 62 + noise(x / 9.0, 1, z / 9.0) * 26;
			if (y > line + 26) {
				return (chance(x, y, z) < 0.3 ? Blocks.CALCITE : Blocks.SNOW_BLOCK).defaultBlockState();
			}
			return (y > line ? high : grey).at(x, y, z);
		};
		for (int x = -Canvas.HALF; x < Canvas.HALF; x++) {
			for (int z = -Canvas.HALF; z < Canvas.HALF; z++) {
				double plain = (noise(x / 38.0, 2, z / 38.0) - 0.5) * 5 + smooth((Math.hypot(x, z) - 120) / 90) * (noise(x / 60.0 + 5, 7, z / 60.0) * 6 - 2);
				double ring = fromRing(x, z);
				double town = 1 + (MOON_Y - 1) * smooth((GATE_Z - 8 - z) / 58.0);
				double g = mix(town, plain, smooth((ring - RING + 6) / 22));
				double m = Math.min(mountain(x, z), shelf(x, z));
				boolean rock = m > g + 0.5;
				canvas.ground(x, z, (int) Math.round(Math.max(g, m)));
				canvas.rock(x, z, rock && (m > g + 4 || chance(x, 5, z) < 0.6));
				if (rock) {
					canvas.use(x, z, Canvas.KEPT);
				}
			}
		}
	}

	/** The rock makes room for the steps of the citadel. */
	private static double shelf(int x, int z) {
		int back = FRONT - z;
		double front = back < 0 ? MOON_Y + 1 : back <= 9 ? 46 : back <= 17 ? 66 : back <= 27 ? 84 : 1000;
		return front + Math.max(0, Math.abs(x) - 29 + noise(x / 5.0, 21, z / 5.0) * 4) * (back < 0 ? 2.2 : 4);
	}

	/** Grass grows on the flat places of the mountain. */
	private void green() {
		for (int x = -120; x < 120; x++) {
			for (int z = -200; z < 0; z++) {
				int g = canvas.ground(x, z);
				if (canvas.rock(x, z) && g < 62 && noise(x / 9.0, 6, z / 9.0) > 0.4) {
					int steep = 0;
					for (Direction side : Direction.Plane.HORIZONTAL) {
						steep = Math.max(steep, g - canvas.ground(x + side.getStepX(), z + side.getStepZ()));
					}
					canvas.rock(x, z, steep > 1);
				}
			}
		}
	}

	private void river() {
		// A fall comes out of the mountain into a pool, from there the river runs around the city to a lake.
		nature.river(Streets.curve(82, -122, 112, -128, 146, -100, 150, -58, 137, -14, 146, 34, 168, 72, 160, 112, 150, 138), 7, -2, 5, (x, z) -> z > 120 ? (int) Math.min(12, (z - 120) * 0.7) : 0);
		for (int x = 40; x < 90; x++) {
			for (int z = -126; z <= -119; z++) {
				int g = canvas.ground(x, z);
				if (canvas.water(x, z) != Canvas.DRY || g > 46 || Math.abs(z + 122.5) > 1.5 + chance(x, 2, z) * 1.6) {
					continue;
				}
				// The bed of the fall is cut into the slope and falls block by block.
				int y = Math.max(-2, Math.min(g, 44));
				canvas.set(x, y, z, Blocks.WATER);
				canvas.box(x, y + 1, z, x, y + 3, z, Blocks.AIR);
				for (int i = y - 1; i > y - 7 && i > canvas.ground(x + 1, z); i--) {
					canvas.set(x, i, z, x % 5 == 0 ? Blocks.TUFF : Blocks.STONE);
				}
				canvas.use(x, z, Canvas.KEPT);
			}
		}
	}

	// ---- walls ----
	private void ringWall() {
		int corners = 18;
		double[][] at = new double[corners + 1][];
		for (int i = 0; i <= corners; i++) {
			// The gate lies in the middle of a side.
			double angle = Math.PI / 2 + (i - 0.5) * Math.PI * 2 / corners;
			at[i] = new double[] {Math.cos(angle) * RING, RING_Z + Math.sin(angle) * RING};
		}
		for (int i = 0; i < corners; i++) {
			double[] a = at[i];
			double[] b = at[i + 1];
			if (mountain((int) a[0], (int) a[1]) < RING_TOP || mountain((int) b[0], (int) b[1]) < RING_TOP) {
				masonry.wall(a[0], a[1], b[0], b[1], RING_TOP, 2.6, 1, WALL);
			}
		}
		for (int i = 0; i < corners; i++) {
			int x = (int) Math.floor(at[i][0]);
			int z = (int) Math.floor(at[i][1]);
			if (mountain(x, z) >= RING_TOP) {
				continue;
			}
			boolean gate = i < 2;
			boolean tall = i % 3 == 0 && !gate;
			int top = RING_TOP + (tall ? 13 : gate ? 9 : 6);
			masonry.tower(x, z, gate ? 5 : 4, top, tall, CROWN, Math.abs(z - RING_Z) > Math.abs(x) ? Direction.Axis.X : Direction.Axis.Z, RING_TOP);
			if (tall) {
				masonry.hat(x, z, 4, top, true, 1.6, SLATE, Blocks.STRIPPED_DARK_OAK_LOG);
			} else {
				canvas.spots.add(new Canvas.Spot("archer", new net.minecraft.core.BlockPos(x + 1, top + 1, z), 0));
			}
			if (gate) {
				masonry.flag(x, top + 1, z, 9, Blocks.BLUE_WOOL, Blocks.DARK_OAK_FENCE);
			}
		}
		// The gatehouse between the two towers.
		canvas.box(-11, canvas.ground(0, GATE_Z), GATE_Z - 5, 10, RING_TOP + 5, GATE_Z + 3, (x, y, z) -> PALE.at(x, y, z));
		for (int x = -11; x <= 10; x++) {
			for (int z = GATE_Z - 5; z <= GATE_Z + 3; z++) {
				canvas.use(x, z, Canvas.WALL);
				boolean edge = z == GATE_Z - 5 || z == GATE_Z + 3;
				if (edge) {
					canvas.set(x, RING_TOP + 6, z, PALE.at(x, 1, z));
					if (Math.floorMod(x, 4) < 2) {
						canvas.set(x, RING_TOP + 7, z, Blocks.STONE_BRICK_SLAB);
					}
				}
				canvas.ground(x, z, 0);
				if (Math.abs(x) <= 5) {
					canvas.set(x, 0, z, CITY_ROAD.at(x, 0, z));
				}
			}
		}
		masonry.passage(0, 0, GATE_Z, 4, 11, -5, 3, Direction.Axis.Z, PILLAR);
		gateFront();
		canvas.box(-11, RING_TOP + 1, GATE_Z - 2, 10, RING_TOP + 3, GATE_Z - 1, Blocks.AIR);
		for (int x = -4; x <= 4; x++) {
			// The raised iron gate shows its points.
			for (int y = 9; y <= 12; y++) {
				canvas.add(x, y, GATE_Z - 1, Blocks.IRON_BARS.defaultBlockState());
			}
			if (x % 2 == 0) {
				canvas.add(x, 8, GATE_Z - 1, Blocks.IRON_BARS.defaultBlockState());
			}
		}
		for (int s = -1; s <= 1; s += 2) {
		}
		canvas.places.put("gate", new net.minecraft.core.BlockPos(0, 1, GATE_Z + 8));
		canvas.spots.add(new Canvas.Spot("captain", new net.minecraft.core.BlockPos(-7, canvas.ground(-7, GATE_Z + 6) + 1, GATE_Z + 6), 0));
		canvas.spots.add(new Canvas.Spot("guard", new net.minecraft.core.BlockPos(7, canvas.ground(7, GATE_Z + 6) + 1, GATE_Z + 6), 0));
		for (int s = -1; s <= 1; s += 2) {
			for (int z = GATE_Z + 5; z < GATE_Z + 8; z++) {
				canvas.use(s * 7, z, Canvas.KEPT);
			}
		}
	}

	/** The face of the gate: a deep bow between pillars, long banners, a gallery of dark timber and the hammer of the city in gold. */
	private void gateFront() {
		int z = GATE_Z + 4;
		for (int x = -10; x <= 10; x++) {
			int a = Math.abs(x);
			boolean pillar = a == 6 || a == 7 || a == 10;
			if (pillar) {
				canvas.box(x, -1, z, x, 18, z, COLUMN);
				canvas.box(x, -1, z + 1, x, 3, z + 1, PALE);
				canvas.set(x, 4, z + 1, stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH));
			} else if (a <= 5) {
				int bow = 8 + (int) Math.round(Math.sqrt(Math.max(0, 5.5 * 5.5 - x * x)));
				for (int y = bow; y <= 14; y++) {
					canvas.set(x, y, z, y == bow ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : PALE.at(x, y, z));
				}
			} else {
				canvas.box(x, 7, z - 1, x, 11, z - 1, Blocks.BLUE_WOOL);
				canvas.box(x, 9, z - 1, x, 9, z - 1, Blocks.YELLOW_WOOL);
				canvas.set(x, 12, z, hung(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
			}
			// The gallery.
			canvas.set(x, 15, z, Style.beam(Blocks.DARK_OAK_LOG, Direction.Axis.X));
			canvas.set(x, 15, z + 1, hung(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
			for (int y = 16; y <= 19; y++) {
				boolean post = Math.floorMod(x, 5) == 0;
				canvas.set(x, y, z + 1, post ? Blocks.DARK_OAK_LOG.defaultBlockState() : y == 16 || y == 19 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : Blocks.SPRUCE_TRAPDOOR.defaultBlockState()
						.setValue(net.minecraft.world.level.block.TrapDoorBlock.FACING, Direction.SOUTH).setValue(net.minecraft.world.level.block.TrapDoorBlock.OPEN, true));
				canvas.set(x, y, z, y == 19 ? Blocks.SPRUCE_PLANKS : Blocks.AIR);
			}
			canvas.set(x, 20, z + 2, stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.NORTH));
			canvas.set(x, 21, z + 1, stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.NORTH));
			canvas.set(x, 20, z + 1, Blocks.DEEPSLATE_TILES);
			canvas.box(x, 20, z, x, 21, z, Blocks.DEEPSLATE_TILES);
			canvas.set(x, 22, z, stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.NORTH));
		}
		for (int s = -1; s <= 1; s += 2) {
			canvas.set(s * 5, 6, z, hung(Blocks.STONE_BRICK_STAIRS, s > 0 ? Direction.EAST : Direction.WEST));
			canvas.set(s * 5, 5, z, Style.LAMP);
		}
		canvas.box(-2, 13, z + 1, 2, 13, z + 1, Blocks.GOLD_BLOCK);
		canvas.box(0, 10, z + 1, 0, 12, z + 1, Blocks.GOLD_BLOCK);
		canvas.box(-2, 14, z + 1, 2, 14, z + 1, Blocks.GOLD_BLOCK);
	}

	// ---- the citadel ----
	/** One step of the citadel: a front of tall columns with windows that glow, a cornice and a railing. */
	private void tier(int half, int front, int back, int y1, int y2, boolean lit) {
		int windowTop = y2 - 5;
		for (int x = -half; x <= half; x++) {
			for (int z = back; z <= front; z++) {
				canvas.use(x, z, Canvas.WALL);
				for (int y = Math.min(y1, canvas.ground(x, z)); y <= y2; y++) {
					canvas.set(x, y, z, PALE.at(x, y, z));
				}
				canvas.box(x, y2 + 1, z, x, y2 + 4, z, (px, py, pz) -> canvas.ground(px, pz) >= py && pz < front - 6 ? null : Blocks.AIR.defaultBlockState());
			}
		}
		for (int side = 0; side < 3; side++) {
			// The front, then both ends.
			int length = side == 0 ? half * 2 + 1 : front - back + 1;
			for (int n = 0; n < length; n++) {
				int x = side == 0 ? n - half : side == 1 ? half : -half;
				int z = side == 0 ? front : front - n;
				Direction out = side == 0 ? Direction.SOUTH : side == 1 ? Direction.EAST : Direction.WEST;
				int m = side == 0 ? Math.floorMod(x + 3, 6) : Math.floorMod(n + 3, 6);
				int ox = x + out.getStepX();
				int oz = z + out.getStepZ();
				if (m == 0 || m == 1 && side == 0 && Math.abs(x) > 3 && false) {
					canvas.foot(ox, y2 - 2, oz, COLUMN);
					canvas.set(ox, y1 + 1, oz, Blocks.CHISELED_STONE_BRICKS);
					canvas.set(ox + out.getStepX(), y1, oz + out.getStepZ(), stairs(Blocks.STONE_BRICK_STAIRS, out.getOpposite()));
					canvas.foot(ox + out.getStepX(), y1 - 1, oz + out.getStepZ(), PALE);
				} else if (m >= 2 && m <= 4) {
					int top = m == 3 ? windowTop + 1 : windowTop;
					for (int y = y1 + 4; y <= top; y++) {
						boolean cross = (y - y1) % 5 == 3;
						canvas.set(x, y, z, cross ? Blocks.STRIPPED_DARK_OAK_WOOD.defaultBlockState() : (lit ? Blocks.ORANGE_STAINED_GLASS : Blocks.YELLOW_STAINED_GLASS).defaultBlockState());
						if (!cross && !lit) {
							canvas.set(x - out.getStepX(), y, z - out.getStepZ(), (y + x + z) % 3 == 0 ? Blocks.SHROOMLIGHT : Blocks.OCHRE_FROGLIGHT);
						}
					}
				} else {
					canvas.set(ox, y2 - 3, oz, hung(Blocks.STONE_BRICK_STAIRS, out.getOpposite()));
				}
				// The cornice.
				canvas.set(ox, y2 - 1, oz, hung(Blocks.POLISHED_DIORITE_STAIRS, out.getOpposite()));
				canvas.set(ox, y2 - 2, oz, m == 0 ? COLUMN.at(ox, y2, oz) : Blocks.DARK_OAK_PLANKS.defaultBlockState());
				canvas.set(ox, y2, oz, PALE.at(ox, y2, oz));
				canvas.set(ox + out.getStepX(), y2, oz + out.getStepZ(), hung(Blocks.STONE_BRICK_STAIRS, out.getOpposite()));
				canvas.set(ox + out.getStepX(), y2 + 1, oz + out.getStepZ(), m == 0 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICK_WALL);
				if (m == 0) {
					canvas.set(ox + out.getStepX(), y2 + 2, oz + out.getStepZ(), Blocks.LANTERN);
				}
			}
		}
	}

	/** A slim round tower at the mountain with rings, bow windows and a tall black hat. */
	private void spire(int x, int z, int r, int from, int top, double slope) {
		for (int dx = -r - 1; dx <= r + 1; dx++) {
			for (int dz = -r - 1; dz <= r + 1; dz++) {
				double d = Math.hypot(dx, dz);
				for (int y = from; y <= top; y++) {
					boolean ring = Math.floorMod(top - y, 13) < 2;
					if (d <= r + (ring ? 1.3 : 0.3)) {
						canvas.set(x + dx, y, z + dz, ring ? Blocks.POLISHED_ANDESITE.defaultBlockState() : PALE.at(x + dx, y, z + dz));
					}
				}
			}
		}
		for (Direction side : Direction.Plane.HORIZONTAL) {
			for (int y = top - 5; y > from + 6; y -= 13) {
				for (int i = 0; i < 4; i++) {
					canvas.set(x + side.getStepX() * r, y - i, z + side.getStepZ() * r, Blocks.ORANGE_STAINED_GLASS);
					canvas.set(x + side.getStepX() * (r - 1), y - i, z + side.getStepZ() * (r - 1), Blocks.OCHRE_FROGLIGHT);
				}
			}
		}
		masonry.hat(x, z, r, top, true, slope, SLATE, Blocks.STRIPPED_DARK_OAK_LOG);
	}

	private void citadel() {
		// The stairs from the round gate up to the portal.
		for (int z = MOON_Z - 3; z >= FRONT; z--) {
			int up = Math.min(HALL_Y, MOON_Y + Math.max(0, MOON_Z - 6 - z));
			for (int x = -9; x <= 9; x++) {
				canvas.use(x, z, Canvas.STREET);
				if (Math.abs(x) <= 7) {
					boolean step = up > MOON_Y && up < HALL_Y || up == HALL_Y && MOON_Y + MOON_Z - 6 - z == HALL_Y;
					canvas.foot(x, up - 1, z, CITY_ROAD);
					canvas.set(x, up, z, step ? stairs(Math.abs(x) == 2 ? Blocks.DEEPSLATE_TILE_STAIRS : Blocks.STONE_BRICK_STAIRS, Direction.NORTH) : CITY_ROAD.at(x, up, z));
					canvas.box(x, up + 1, z, x, up + 14, z, Blocks.AIR);
				} else {
					canvas.foot(x, up + 1, z, PALE);
					canvas.set(x, up + 2, z, Math.floorMod(z, 5) == 0 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICK_SLAB);
					if (Math.floorMod(z, 5) == 0) {
						canvas.set(x, up + 3, z, Blocks.LANTERN);
					}
				}
			}
		}
		tier(27, FRONT, FRONT - 16, HALL_Y - 4, 46, true);
		tier(20, FRONT - 9, FRONT - 26, 46, 66, false);
		tier(14, FRONT - 17, FRONT - 34, 66, 84, false);
		// A bow window and a balcony in the middle of the second step.
		for (int s = -1; s <= 1; s += 2) {
			spire(s * 27, FRONT - 3, 4, HALL_Y - 14, 58, 2.2);
			spire(s * 19, FRONT - 14, 3, 40, 80, 2.4);
		}
		spire(-44, -84, 5, 20, 98, 1.4);
		spire(38, -92, 5, 24, 84, 2.6);
		spire(-13, -78, 3, 60, 108, 2.4);
		// The great crane of the smiths on the eastern shoulder of the mountain.
		int cy = canvas.ground(56, -86);
		canvas.box(55, cy - 3, -87, 57, cy + 34, -85, (x, y, z) -> (x == 56 || z == -86 ? Blocks.DARK_OAK_LOG : Blocks.SPRUCE_LOG).defaultBlockState());
		canvas.box(42, cy + 28, -86, 80, cy + 29, -86, (x, y, z) -> Style.beam(Blocks.DARK_OAK_LOG, Direction.Axis.X));
		canvas.box(54, cy + 35, -88, 58, cy + 36, -84, Blocks.DEEPSLATE_TILES);
		canvas.set(56, cy + 37, -86, Blocks.GOLD_BLOCK);
		for (int i = 0; i < 9; i++) {
			canvas.set(56 - i, cy + 19 + i, -86, Blocks.DARK_OAK_WOOD);
			canvas.set(56 + i, cy + 19 + i, -86, Blocks.DARK_OAK_WOOD);
		}
		canvas.box(78, cy + 14, -86, 78, cy + 27, -86, Blocks.IRON_CHAIN);
		canvas.box(77, cy + 11, -87, 79, cy + 13, -85, Blocks.IRON_BLOCK);
		hall();
	}

	/** The Hall of the Forge, deep in the mountain: the seat of the Hunter Guild in this city. */
	private void hall() {
		int y = HALL_Y;
		int back = -96;
		Paint lining = stains(4, Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE);
		for (int x = -25; x <= 25; x++) {
			for (int z = back - 1; z <= FRONT - 1; z++) {
				boolean wing = Math.abs(x) > 15;
				int vault = wing ? 9 : (int) Math.round(12 + Math.sqrt(Math.max(0, 15.5 * 15.5 - x * x)) * 0.62);
				if (wing && z < -84) {
					continue;
				}
				for (int v = 0; v <= vault + 1; v++) {
					boolean shell = Math.abs(x) == 25 || z == back - 1 || z == FRONT - 1 && v > 0 && !isWindow(x, y + v) || v == vault + 1 || wing && z == -84 || Math.abs(x) == 16 && v > 9 || Math.abs(x) == 16 && z < -84;
					BlockState state = v == 0 ? floor(x, z) : shell ? lining.at(x, y + v, z) : Blocks.AIR.defaultBlockState();
					canvas.set(x, y + v, z, state);
				}
				if (!wing && Math.floorMod(z, 8) == 0) {
					canvas.set(x, y + vault, z, Blocks.POLISHED_BLACKSTONE);
				}
			}
		}
		// The portal.
		canvas.box(-5, y + 1, FRONT, 5, y + 14, FRONT + 2, (x, py, z) -> COLUMN.at(x, py, z));
		masonry.passage(0, y, FRONT, 3, 11, -1, 2, Direction.Axis.Z, Style.plain(Blocks.POLISHED_DEEPSLATE));
		for (int x = -6; x <= 6; x++) {
			canvas.set(x, y + 15, FRONT + 2, Math.abs(x) == 6 ? Blocks.POLISHED_DIORITE_SLAB : Blocks.POLISHED_DIORITE);
			canvas.set(x, y + 16 + Math.max(0, 3 - Math.abs(x) / 2), FRONT + 2, Blocks.POLISHED_DIORITE_SLAB);
			canvas.box(x, y + 16, FRONT + 2, x, y + 15 + Math.max(0, 3 - Math.abs(x) / 2), FRONT + 2, Blocks.CALCITE);
		}
		canvas.box(-1, y + 13, FRONT + 3, 1, y + 15, FRONT + 3, Blocks.GOLD_BLOCK);
		canvas.set(0, y + 14, FRONT + 4, Blocks.ANVIL);
		// Two rows of pillars with banners.
		for (int z = -56; z > back + 4; z -= 8) {
			for (int s = -1; s <= 1; s += 2) {
				canvas.box(s * 11 - 1, y + 1, z - 1, s * 11 + 1, y + 1, z + 1, Blocks.POLISHED_BLACKSTONE_BRICKS);
				canvas.box(s * 11, y + 2, z, s * 11, y + 17, z, Blocks.POLISHED_BASALT);
				for (Direction side : Direction.Plane.HORIZONTAL) {
					canvas.box(s * 11 + side.getStepX(), y + 2, z + side.getStepZ(), s * 11 + side.getStepX(), y + 12, z + side.getStepZ(), Blocks.POLISHED_BLACKSTONE_WALL);
					canvas.set(s * 11 + side.getStepX(), y + 13, z + side.getStepZ(), hung(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, side.getOpposite()));
				}
				masonry.banner(s * 10 - s * 0 - s, y + 9, z, s > 0 ? Direction.WEST : Direction.EAST, Blocks.BLUE_WALL_BANNER);
				canvas.set(s * 9, y + 9, z, Blocks.AIR);
				canvas.box(s * 5, y + 11, z, s * 5, y + 17, z, Blocks.IRON_CHAIN);
				canvas.set(s * 5, y + 10, z, Style.LAMP);
			}
		}
		// The great forge: a mouth of blackstone over a pool of lava, its smoke leaves through the peak.
		canvas.box(-9, y + 1, back, 9, y + 9, back + 5, (x, py, z) -> blend(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.GILDED_BLACKSTONE).at(x, py, z));
		for (int i = 0; i < 6; i++) {
			int step = i;
			canvas.box(-8 + i, y + 10 + i, back, 8 - i, y + 10 + i, back + 4 - i / 2, (x, py, z) -> (step % 2 == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.BLACKSTONE).defaultBlockState());
		}
		canvas.box(-5, y + 1, back + 1, 5, y + 5, back + 5, Blocks.AIR);
		canvas.box(-5, y, back + 1, 5, y, back + 4, Blocks.LAVA);
		canvas.box(-5, y + 1, back + 5, 5, y + 1, back + 5, Blocks.POLISHED_BLACKSTONE_BRICK_WALL);
		canvas.box(-4, y + 5, back, 4, y + 6, back, Blocks.MAGMA_BLOCK);
		for (int s = -1; s <= 1; s += 2) {
			canvas.set(s * 7, y + 3, back + 6, Blocks.BLAST_FURNACE.defaultBlockState().setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.FACING, Direction.SOUTH)
					.setValue(net.minecraft.world.level.block.AbstractFurnaceBlock.LIT, true));
			canvas.set(s * 7, y + 2, back + 6, Blocks.POLISHED_BLACKSTONE);
			canvas.set(s * 7, y + 1, back + 6, Blocks.POLISHED_BLACKSTONE);
			canvas.set(s * 5, y + 1, back + 9, Blocks.ANVIL);
			canvas.set(s * 8, y + 1, back + 9, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
			canvas.set(s * 3, y + 1, back + 9, Blocks.SMITHING_TABLE);
		}
		canvas.box(-1, y + 1, -54, 1, y + 1, back + 13, Blocks.BLUE_CARPET);
		canvas.spots.add(new Canvas.Spot("guild_smith", new net.minecraft.core.BlockPos(4, y + 1, back + 8), 0));
		// The western wing is the shop, the eastern one the trophy hall.
		for (int s = -1; s <= 1; s += 2) {
			for (int z = -52; z > -84; z -= 8) {
				canvas.box(s * 20, y + 9, z, s * 20, y + 9, z, Blocks.CHISELED_DEEPSLATE);
				canvas.set(s * 20, y + 8, z, Blocks.IRON_CHAIN);
				canvas.set(s * 20, y + 7, z, Style.LAMP);
			}
		}
		for (int z = -78; z <= -58; z++) {
			canvas.set(-21, y + 1, z, z == -68 ? Blocks.LANTERN.defaultBlockState() : hung(Blocks.DARK_OAK_STAIRS, Direction.WEST));
			if (z == -68) {
				canvas.set(-21, y + 1, z, Blocks.DARK_OAK_PLANKS);
				canvas.set(-21, y + 2, z, Blocks.LANTERN);
			}
			canvas.box(-24, y + 1, z, -24, y + 4, z, (x, py, pz) -> (py % 2 == 0 ? Blocks.BARREL : (pz + py) % 3 == 0 ? Blocks.BOOKSHELF : Blocks.DARK_OAK_PLANKS).defaultBlockState());
		}
		canvas.spots.add(new Canvas.Spot("guild_master", new net.minecraft.core.BlockPos(-22, y + 1, -66), -90));
		canvas.spots.add(new Canvas.Spot("examiner", new net.minecraft.core.BlockPos(-22, y + 1, -74), -90));
		for (int z = -60; z <= -57; z++) {
			canvas.set(-15, y + 1, z, Blocks.AIR);
		}
		canvas.places.put("board", new net.minecraft.core.BlockPos(-8, y + 2, -52));
		for (int x = -8; x <= -7; x++) {
			canvas.set(x, y + 1, -52, Blocks.DARK_OAK_PLANKS);
			canvas.things.put(new net.minecraft.core.BlockPos(x, y + 2, -52), new Canvas.Thing("board", Direction.SOUTH, 0));
		}
		canvas.set(-9, y + 1, -52, Blocks.DARK_OAK_FENCE);
		canvas.set(-6, y + 1, -52, Blocks.DARK_OAK_FENCE);
		canvas.places.put("trophies", new net.minecraft.core.BlockPos(20, y + 1, -68));
		canvas.places.put("statue", new net.minecraft.core.BlockPos(20, y + 1, -80));
		for (int z = -78; z <= -54; z += 4) {
			for (int s = 0; s < 2; s++) {
				int x = s == 0 ? 17 : 24;
				canvas.set(x, y + 1, z, Blocks.POLISHED_BLACKSTONE_BRICKS);
				canvas.things.put(new net.minecraft.core.BlockPos(x, y + 2, z), new Canvas.Thing("trophy", s == 0 ? Direction.EAST : Direction.WEST, 1 + (z + 78) / 4 * 2 + s));
				canvas.set(x, y + 1, z + 1, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.NORTH));
				canvas.set(x, y + 1, z - 1, Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS.defaultBlockState().setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.SOUTH));
			}
		}
		canvas.places.put("hall", new net.minecraft.core.BlockPos(0, y + 1, FRONT + 4));
		for (int s = -1; s <= 1; s += 2) {
			canvas.spots.add(new Canvas.Spot("guard", new net.minecraft.core.BlockPos(s * 6, y + 1, FRONT + 4), 0));
		}
	}

	private static BlockState floor(int x, int z) {
		boolean line = Math.abs(x) == 3 || Math.abs(x) == 14 || Math.floorMod(z, 8) == 0;
		return (line ? Blocks.POLISHED_DEEPSLATE : Math.floorMod(x + z, 2) == 0 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS).defaultBlockState();
	}

	/** Whether the front of the first step has glass here, so light comes into the hall. */
	private boolean isWindow(int x, int y) {
		int m = Math.floorMod(x + 3, 6);
		return m >= 2 && m <= 4 && y >= HALL_Y && y <= 42;
	}

	/** The great round gate before the citadel. One walks through its lower part. */
	private void moonGate() {
		int cy = MOON_Y + 12;
		for (int x = -17; x <= 17; x++) {
			for (int y = MOON_Y - 6; y <= cy + 17; y++) {
				double d = Math.hypot(x, y - cy);
				for (int z = MOON_Z - 2; z <= MOON_Z + 2; z++) {
					int deep = Math.abs(z - MOON_Z);
					boolean path = Math.abs(x) <= 5 && y > MOON_Y && y < cy;
					if (d <= 12.4 && y > MOON_Y || path) {
						canvas.set(x, y, z, Blocks.AIR);
					} else if (d <= 16.4 && y > MOON_Y - 6 && (deep < 2 || d > 13.4 && d <= 15.6)) {
						boolean rim = d > 15.4 || d <= 13.4;
						int part = Math.floorMod((int) Math.round(Math.atan2(y - cy, x) * 24 / Math.PI), 6);
						canvas.set(x, y, z, deep == 2 ? (part == 0 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.POLISHED_DEEPSLATE.defaultBlockState()) : rim ? DARK.at(x, y, z) : part < 2 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
								: COLUMN.at(x, y, z));
					} else if (y <= MOON_Y && Math.abs(x) <= 15) {
						canvas.set(x, y, z, CITY_ROAD.at(x, y, z));
					}
				}
			}
			for (int z = MOON_Z - 2; z <= MOON_Z + 2; z++) {
				canvas.use(x, z, Math.abs(x) <= 6 ? Canvas.STREET : Canvas.WALL);
			}
		}
		// Broad feet with braziers.
		for (int s = -1; s <= 1; s += 2) {
			for (int x = 11; x <= 18; x++) {
				for (int z = MOON_Z - 3; z <= MOON_Z + 3; z++) {
					int up = MOON_Y + 7 - Math.max(0, x - 14) - (Math.abs(z - MOON_Z) == 3 ? 2 : 0);
					canvas.use(s * x, z, Canvas.WALL);
					if (Math.hypot(x, up - 2 - cy) > 13) {
						canvas.foot(s * x, up, z, PALE);
					}
				}
			}
			canvas.set(s * 16, MOON_Y + 6, MOON_Z, Blocks.CAMPFIRE);
		}
		for (int i = -2; i <= 2; i++) {
			canvas.set(i, cy + 17, MOON_Z, i == 0 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICKS);
			canvas.set(i, cy + 18, MOON_Z, i == 0 ? Blocks.GOLD_BLOCK.defaultBlockState() : Blocks.STONE_BRICK_SLAB.defaultBlockState());
		}
		canvas.set(0, cy + 19, MOON_Z, Blocks.LIGHTNING_ROD);
	}

	// ---- streets ----
	private void streets() {
		avenue = streets.street(9, CITY_ROAD, Blocks.STONE_BRICK_SLAB, 0, 36, 0, 12, 0, MOON_Z + 2);
		main = streets.street(8, GRAVEL_ROAD, null, 0, 42, -3, 58, -24, 86, -46, 118, -44, 158, -52, 204, -50, 253);
	}

	private void moreStreets() {
		streets.street(5, CITY_ROAD, Blocks.STONE_BRICK_SLAB, 0, 18, 26, 17, 50, 4, 68, -20, 74, -44);
		streets.street(5, CITY_ROAD, Blocks.STONE_BRICK_SLAB, 0, 18, -26, 17, -50, 4, -68, -20, -74, -44);
		streets.street(5, CITY_ROAD, Blocks.STONE_BRICK_SLAB, 0, -8, 24, -8, 46, -24);
		streets.street(5, CITY_ROAD, Blocks.STONE_BRICK_SLAB, 0, -8, -24, -8, -46, -24);
		for (int s = -1; s <= 1; s += 2) {
			streets.street(4, CITY_ROAD, Blocks.STONE_BRICK_SLAB, s * 68, -20, s * 60, -34, s * 46, -24, s * 36, 0, s * 26, 17);
		}
		streets.street(7, GRAVEL_ROAD, null, -2, 54, 40, 66, 74, 100, 94, 146, 104, 190, 116, 253);
		streets.street(5, GRAVEL_ROAD, null, 40, 66, 76, 56, 106, 30, 118, -8);
		streets.street(5, GRAVEL_ROAD, null, -2, 54, -46, 62, -92, 40, -116, 0, -122, -44);
		streets.street(5, GRAVEL_ROAD, null, -92, 40, -140, 58, -192, 56, -253, 60);
		streets.street(5, GRAVEL_ROAD, null, -44, 116, -8, 104, 32, 104, 72, 98);
		streets.street(5, GRAVEL_ROAD, null, -46, 118, -88, 104, -118, 76, -112, 50);
		streets.street(4, GRAVEL_ROAD, null, -24, 86, -60, 84, -88, 104);
	}

	/** The road to the east crosses the river on a bow of stone. */
	private void bridge() {
		for (int x = 112; x <= 200; x++) {
			double t = (x - 147) / 16.0;
			int up = (int) Math.round(1 + 4 * Math.max(0, 1 - t * t));
			boolean over = Math.abs(x - 147) <= 17;
			for (int z = 28; z <= 34; z++) {
				boolean rail = z == 28 || z == 34;
				if (over) {
					canvas.box(x, 0, z, x, 9, z, (px, py, pz) -> py > up ? Blocks.AIR.defaultBlockState() : null);
					canvas.set(x, up, z, CITY_ROAD.at(x, up, z));
					canvas.set(x, up - 1, z, PALE.at(x, up, z));
					if (rail) {
						canvas.set(x, up + 1, z, x % 6 == 0 ? Blocks.CHISELED_STONE_BRICKS : Blocks.STONE_BRICK_WALL);
						if (x % 6 == 0) {
							canvas.set(x, up + 2, z, Blocks.LANTERN);
						}
					}
					if (Math.floorMod(x - 143, 9) < 2) {
						canvas.foot(x, up - 1, z, PALE);
					}
					canvas.use(x, z, Canvas.STREET);
				}
			}
		}
	}

	/** From a spring tower in the west over the roofs of the lower town into the mountain. */
	private void aqueduct() {
		double ax = -192;
		double az = 6;
		double bx = -40;
		double bz = -86;
		double length = Math.hypot(bx - ax, bz - az);
		double ex = (bx - ax) / length;
		double ez = (bz - az) / length;
		int deck = 31;
		for (int x = -205; x < -30; x++) {
			for (int z = -100; z < 20; z++) {
				double s = (x + 0.5 - ax) * ex + (z + 0.5 - az) * ez;
				double d = Math.abs((x + 0.5 - ax) * ez - (z + 0.5 - az) * ex);
				if (s < 0 || s > length || d > 4.2 || canvas.ground(x, z) >= deck + 1) {
					continue;
				}
				double m = s % 16;
				double bow = Math.min(m, 16 - m);
				int g = canvas.ground(x, z);
				if (d <= 2.6) {
					for (int y = g; y <= deck; y++) {
						// Two rows of bows: wide ones on top, narrow braces below.
						double open = bow - 2.2;
						boolean pier = open <= 0;
						boolean arch = !pier && y > deck - 2 - Math.max(0, 6 - Math.sqrt(Math.max(0, 5.8 * 5.8 - (5.8 - open) * (5.8 - open))));
						boolean brace = y == 13 || y == 14 && open < 2;
						if (pier || arch || brace && d <= 1.7) {
							canvas.set(x, y, z, pier && y < deck - 9 ? (d > 1.6 && y % 7 != 0 ? DARK : blend(Blocks.TUFF_BRICKS, Blocks.STONE_BRICKS)).at(x, y, z) : DARK.at(x, y, z));
							canvas.use(x, z, y < 9 ? Canvas.WALL : canvas.use(x, z));
						}
					}
					if (d <= 1.2) {
						canvas.set(x, deck, z, Blocks.WATER);
						canvas.set(x, deck - 1, z, Blocks.DEEPSLATE_TILES);
					} else {
						canvas.set(x, deck + 1, z, DARK.at(x, deck, z));
						canvas.set(x, deck + 2, z, bow < 1.2 ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_TILE_SLAB);
					}
				} else if (d <= 3.6) {
					canvas.set(x, deck, z, hung(Blocks.DEEPSLATE_TILE_STAIRS, Masonry.side(((x + 0.5 - ax) * ez - (z + 0.5 - az) * ex) > 0 ? -ez : ez, ((x + 0.5 - ax) * ez - (z + 0.5 - az) * ex) > 0 ? ex : -ex)));
					if (bow < 2.2) {
						for (int y = g; y <= g + 6; y++) {
							canvas.set(x, y, z, DARK.at(x, y, z));
							canvas.use(x, z, Canvas.WALL);
						}
						canvas.set(x, g + 7, z, Blocks.DEEPSLATE_TILE_SLAB);
					}
				}
			}
		}
		// Where the water goes into the mountain, and the tower with the spring.
		masonry.tower(-194, 7, 6, deck + 5, true, new Masonry.Look(DARK, DARK, null, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB), Direction.Axis.X);
		masonry.hat(-194, 7, 5, deck + 5, true, 1.3, SLATE, Blocks.STRIPPED_DARK_OAK_LOG);
		canvas.box(-190, deck, 3, -184, deck, 6, (x, y, z) -> canvas.get(x, y, z) != null && Math.abs((x + 0.5 - ax) * ez - (z + 0.5 - az) * ex) <= 1.2 ? Blocks.WATER.defaultBlockState() : null);
	}

	// ---- houses ----
	private House special(int x, int z, int wide, int deep, Style style, House.Form form) {
		return House.of(streets.nearest(x, z, wide, deep), style, random, form, wide, deep);
	}

	private void shops() {
		moreStreets();
		bridge();
		square();
		Style in = Styles.SMITHS;
		Style out = Styles.FARMERS;
		special(-14, 24, 13, 11, in, House.Form.LONG).shop("general", Blocks.BARREL, Blocks.BOOKSHELF, Blocks.HAY_BLOCK, Blocks.LOOM, Blocks.DECORATED_POT).awning(Blocks.WHITE_WOOL, Blocks.BLUE_WOOL).sign("", "General Store", "", "");
		special(16, 24, 13, 11, in, House.Form.LONG).shop("smith", Blocks.BLAST_FURNACE, Blocks.SMITHING_TABLE, Blocks.ANVIL, Blocks.GRINDSTONE, Blocks.IRON_BLOCK).awning(Blocks.GRAY_WOOL, Blocks.BLUE_WOOL).sign("", "Master Smith", "", "");
		special(16, 4, 11, 11, in, House.Form.MERCHANT).shop("bank", Blocks.IRON_BLOCK, Blocks.BARREL, Blocks.GOLD_BLOCK, Blocks.BOOKSHELF).sign("", "Bank", "27 slots, the same", "in every city");
		special(-16, 4, 11, 11, in, House.Form.TALL).shop("dyer", Blocks.LOOM, Blocks.WATER_CAULDRON, Blocks.BLUE_WOOL, Blocks.RED_WOOL, Blocks.YELLOW_WOOL).awning(Blocks.YELLOW_WOOL, Blocks.RED_WOOL).sign("", "Armor Dyer", "", "");
		special(28, 12, 9, 11, in, House.Form.TALL).shop("essence", Blocks.BOOKSHELF, Blocks.ENCHANTING_TABLE, Blocks.AMETHYST_BLOCK, Blocks.BREWING_STAND).sign("", "Essence", "Exchange", "");
		special(-28, 12, 9, 11, in, House.Form.TALL).shop("bakery", Blocks.SMOKER, Blocks.HAY_BLOCK, Blocks.BARREL, Blocks.SMOKER).awning(Blocks.WHITE_WOOL, Blocks.ORANGE_WOOL).sign("", "Bakery", "", "");
		inn(special(-20, 70, 17, 13, out, House.Form.LONG));
		caravan(streets.nearest(22, 60, 19, 13));
	}

	/** Rooms upstairs, a long bar and tables below. */
	static void inn(House house) {
		house.shop("inn", Blocks.BARREL, Blocks.SMOKER, Blocks.BARREL, Blocks.BOOKSHELF).sign("", "The Inn", "Beds and dishes", "");
		house.table(0);
		house.table(0);
		net.minecraft.core.BlockPos bed = house.bed(1, Blocks.LIME_BED);
		house.bed(1, Blocks.LIME_BED);
		house.at.canvas().places.put("inn_bed", bed);
		house.chimney();
	}

	/** An open hall with wagons, hay and llamas' pens: the caravan station. */
	void caravan(Canvas.Turned at) {
		for (int u = 0; u <= 18; u++) {
			for (int w = 0; w <= 12; w++) {
				at.set(u, 0, w, stains(3, Blocks.COARSE_DIRT, Blocks.DIRT_PATH, Blocks.GRAVEL));
				at.foot(u, -1, w, Styles.COBBLE);
			}
		}
		// The roof over the back half.
		for (int u = 0; u <= 18; u += 6) {
			at.box(u, 1, 5, u, 5, 5, Blocks.SPRUCE_LOG);
			at.box(u, 1, 12, u, 5, 12, Blocks.SPRUCE_LOG);
		}
		for (int u = -1; u <= 19; u++) {
			for (int i = 0; i < 5; i++) {
				at.set(u, 5 + i, 4 + i, stairs(u < 0 || u > 18 ? Blocks.SPRUCE_STAIRS : Blocks.ACACIA_STAIRS, Direction.SOUTH));
				at.set(u, 5 + i, 13 - i, stairs(u < 0 || u > 18 ? Blocks.SPRUCE_STAIRS : Blocks.ACACIA_STAIRS, Direction.NORTH));
			}
			if (u >= 0 && u <= 18) {
				at.set(u, 5, 5, Style.beam(Blocks.SPRUCE_LOG, Direction.Axis.X));
				at.set(u, 5, 12, Style.beam(Blocks.SPRUCE_LOG, Direction.Axis.X));
				at.box(u, 1, 12, u, 4, 12, Blocks.SPRUCE_PLANKS);
			}
		}
		for (int end = 0; end <= 18; end += 18) {
			for (int w = 6; w <= 11; w++) {
				at.box(end, 1, w, end, 4 + Math.min(w - 4, 13 - w), w, Blocks.SPRUCE_PLANKS);
			}
		}
		for (int u = 3; u < 18; u += 6) {
			at.set(u, 5, 8, Style.beam(Blocks.SPRUCE_LOG, Direction.Axis.Z));
			at.set(u, 4, 8, Style.LAMP);
			at.box(u - 1, 1, 10, u + 1, 1, 11, Blocks.HAY_BLOCK);
			at.set(u, 2, 11, Blocks.HAY_BLOCK);
		}
		wagon(at.move(2, 0, 1), Blocks.WHITE_WOOL, Blocks.BLUE_WOOL);
		wagon(at.move(12, 0, 1), Blocks.WHITE_WOOL, Blocks.ORANGE_WOOL);
		at.set(9, 1, 4, Blocks.SPRUCE_FENCE);
		at.set(9, 2, 4, Blocks.SPRUCE_FENCE);
		at.set(9, 3, 4, Blocks.LANTERN);
		at.spot("caravan", 9, 1, 5, Direction.NORTH);
		canvas.places.put("caravan", at.pos(9, 1, 2));
		canvas.places.put("arrive", at.pos(9, 1, 1));
	}

	/** A covered wagon, five blocks long. */
	static void wagon(Canvas.Turned at, Block cloth, Block stripe) {
		at.box(0, 1, 0, 4, 1, 2, Blocks.SPRUCE_PLANKS);
		for (int u = 0; u <= 4; u += 4) {
			for (int w = -1; w <= 3; w += 4) {
				at.set(u == 0 ? 1 : 3, 1, w, Style.shutter(Blocks.DARK_OAK_TRAPDOOR, w < 0 ? Direction.NORTH : Direction.SOUTH));
			}
		}
		for (int u = 0; u <= 4; u++) {
			Block block = u % 2 == 0 ? cloth : stripe;
			at.set(u, 2, 0, block);
			at.set(u, 2, 2, block);
			at.set(u, 3, 0, block);
			at.set(u, 3, 2, block);
			at.set(u, 4, 1, block);
			at.set(u, 2, 1, Blocks.AIR);
		}
		at.set(2, 2, 1, Blocks.BARREL);
		at.set(3, 2, 1, Blocks.HAY_BLOCK);
		at.set(5, 1, 1, Blocks.SPRUCE_FENCE);
	}

	/** The market square before the round gate, with a fountain in the shape of an anvil. */
	private void square() {
		int cz = 14;
		for (int x = -12; x <= 12; x++) {
			for (int z = cz - 9; z <= cz + 9; z++) {
				if (Math.hypot(x, z - cz) > 11 || canvas.use(x, z) != Canvas.FREE) {
					continue;
				}
				canvas.ground(x, z, canvas.ground(0, z));
				canvas.top(x, z, CITY_ROAD.at(x, 0, z));
				canvas.use(x, z, Canvas.STREET);
			}
		}
	}

	private void houses() {
		for (Streets.Street street : streets.all) {
			boolean old = street.line().stream().allMatch(p -> fromRing((int) p[0], (int) p[1]) < RING);
			streets.houses(street, old ? 0 : 1, 2, old, at -> {
				double ring = fromRing(at.getX(), at.getZ());
				if (ring < RING - 4) {
					return Styles.SMITHS;
				}
				// The lower town thins out to the fields.
				double thin = (Math.hypot(at.getX(), at.getZ()) - 60) / 90;
				return at.getX() > 112 || at.getX() < -150 || random.nextDouble() < thin ? null : Styles.FARMERS;
			});
			streets.lamps(street, old ? 11 : 17, old ? Wood.DARK_OAK : Wood.SPRUCE);
		}
	}

	/** Between the houses of the old town lies stone, only small gardens are left. */
	private void pave() {
		for (int x = -90; x <= 90; x++) {
			for (int z = -60; z <= 40; z++) {
				if (fromRing(x, z) < RING - 2 && canvas.use(x, z) == Canvas.FREE && !canvas.rock(x, z) && noise(x / 7.0, 14, z / 7.0) < 0.66) {
					canvas.top(x, z, CITY_ROAD.at(x, 5, z));
				}
			}
		}
		for (int x = -30; x <= 30; x++) {
			for (int z = FRONT + 1; z < MOON_Z + 12; z++) {
				if (canvas.top(x, z) == null && canvas.ground(x, z) <= MOON_Y + 3) {
					canvas.rock(x, z, false);
					canvas.top(x, z, CITY_ROAD.at(x, 5, z));
				}
			}
		}
	}

	// ---- outside ----
	/** A low wall of field stones with small round towers. */
	private void lowWall(double... points) {
		List<double[]> line = Streets.curve(points);
		for (double[] p : line) {
			for (int dx = 0; dx <= 1; dx++) {
				for (int dz = 0; dz <= 1; dz++) {
					int x = (int) Math.floor(p[0]) + dx;
					int z = (int) Math.floor(p[1]) + dz;
					if (canvas.use(x, z) == Canvas.FREE && canvas.water(x, z) == Canvas.DRY) {
						int g = canvas.ground(x, z);
						canvas.box(x, g, z, x, g + 2, z, Styles.COBBLE);
						canvas.set(x, g + 3, z, chance(x, 1, z) < 0.6 ? Blocks.COBBLESTONE_SLAB : Blocks.COBBLESTONE_WALL);
						canvas.use(x, z, Canvas.WALL);
					}
				}
			}
		}
		for (int i = 0; i < points.length; i += 2) {
			int x = (int) points[i];
			int z = (int) points[i + 1];
			if (canvas.water(x, z) == Canvas.DRY && canvas.use(x + 5, z) != Canvas.STREET && canvas.use(x - 5, z) != Canvas.STREET) {
				int top = canvas.ground(x, z) + 8;
				masonry.tower(x, z, 3, top, true, new Masonry.Look(Styles.COBBLE, Styles.COBBLE, null, Blocks.COBBLESTONE_STAIRS, Blocks.COBBLESTONE_SLAB), Direction.Axis.X);
				masonry.cone(x, z, 3, top + 1, true, 1.2, ORANGE);
			}
		}
	}

	private void outerWall() {
		lowWall(-186, 72, -178, 112, -152, 148, -112, 176, -60, 190);
		lowWall(-40, 192, 10, 194, 60, 186, 96, 172);
		lowWall(112, 168, 128, 158);
		lowWall(-186, 44, -184, 24);
	}

	private void fields() {
		// The round field with its old tree.
		int cx = 24;
		int cz = 148;
		for (int x = cx - 26; x <= cx + 26; x++) {
			for (int z = cz - 26; z <= cz + 26; z++) {
				double d = Math.hypot(x - cx, z - cz);
				if (d > 25.5 || canvas.use(x, z) != Canvas.FREE) {
					continue;
				}
				canvas.ground(x, z, canvas.ground(cx, cz));
				if (d < 3) {
					canvas.use(x, z, Canvas.KEPT);
				} else if (Math.abs(d % 7.5 - 0.5) < 0.6) {
					canvas.top(x, z, Blocks.COARSE_DIRT.defaultBlockState());
					canvas.use(x, z, Canvas.FIELD);
				} else {
					nature.crop(x, z, null, false);
				}
			}
		}
		for (int x = cx - 24; x <= cx + 24; x++) {
			for (int z = cz - 24; z <= cz + 24; z++) {
				double d = Math.hypot(x - cx, z - cz);
				BlockState top = canvas.top(x, z);
				if (d > 9 && d < 16 && top != null && top.is(Blocks.FARMLAND)) {
					int y = canvas.ground(x, z) + 1;
					canvas.set(x, y, z, Blocks.CARROTS.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 7));
				}
			}
		}
		nature.oak(cx, cz, 2);
		Block[] crops = {Blocks.WHEAT, Blocks.WHEAT, Blocks.WHEAT, Blocks.WHEAT, Blocks.POTATOES, Blocks.WHEAT};
		for (int x = -200; x < 200; x++) {
			for (int z = -30; z < 200; z++) {
				boolean west = x < -52 && z > 66 && x + 190 > (z - 72) * 0.55 && (x + 60) * 0.3 + z < 186 && z - x * 0.4 < 232;
				boolean south = x > -42 && x < 94 && z > 116 && z < 184 - Math.abs(x - 26) * 0.1;
				boolean east = x > 96 && x < 138 && z > 54 && z < 160 || x > 176 && x < 194 && z > 44 && z < 110 || x > 160 && x < 192 && z > -60 && z < 20;
				boolean far = x < -128 && x > -186 && z > 14 && z < 50;
				if (!west && !south && !east && !far || Math.hypot(x, z) > 197) {
					continue;
				}
				// Large patches with soft borders, meadows in between.
				double patch = noise(x / 22.0 + 3, 4, z / 22.0);
				if (patch > 0.34 && Math.floorMod(x + (int) (noise(x / 20.0, 8, z / 20.0) * 4), 40) > 1 && Math.floorMod(z, 34) > 1) {
					nature.crop(x, z, crops[Math.floorMod(Math.floorDiv(x, 40) * 7 + Math.floorDiv(z, 34) * 3, crops.length)], false);
				}
			}
		}
		// Hay on the fields.
		for (int i = 0; i < 60; i++) {
			int x = random.nextInt(360) - 180;
			int z = random.nextInt(150) + 50;
			if (canvas.use(x, z) == Canvas.FIELD && canvas.use(x + 1, z) == Canvas.FIELD && canvas.get(x, canvas.ground(x, z), z) == null && canvas.ground(x, z) == canvas.ground(x + 1, z)) {
				int y = canvas.ground(x, z) + 1;
				canvas.set(x, y, z, Style.beam(Blocks.HAY_BLOCK, Direction.Axis.X));
				canvas.set(x + 1, y, z, Style.beam(Blocks.HAY_BLOCK, Direction.Axis.X));
				canvas.top(x, z, Blocks.COARSE_DIRT.defaultBlockState());
				canvas.top(x + 1, z, Blocks.COARSE_DIRT.defaultBlockState());
			}
		}
	}

	private void trees() {
		for (int i = 0; i < 2600; i++) {
			int x = random.nextInt(480) - 240;
			int z = random.nextInt(480) - 240;
			double far = Math.hypot(x, z);
			double wood = noise(x / 30.0, 12, z / 30.0) + smooth((far - 150) / 60) * 0.35;
			if (far > 238 || fromRing(x, z) < RING + 12 && mountain(x, z) < 2) {
				continue;
			}
			if (mountain(x, z) > 3) {
				if (mountain(x, z) < 52 && canvas.water(x, z) == Canvas.DRY && canvas.use(x, z) == Canvas.KEPT && !canvas.rock(x, z) && canvas.isFree(x, canvas.ground(x, z) + 1, z) && random.nextInt(3) == 0) {
					nature.spruce(x, z, 7 + random.nextInt(8));
				}
			} else if (wood > 0.72 && nature.room(x, z, 4) || wood > 0.35 && random.nextInt(12) == 0 && nature.room(x, z, 3)) {
				if (random.nextInt(7) == 0) {
					nature.spruce(x, z, 10 + random.nextInt(7));
				} else {
					nature.oak(x, z, 0.7 + random.nextDouble() * 1.1);
				}
			}
		}
		// Small ones between the houses.
		for (int i = 0; i < 700; i++) {
			int x = random.nextInt(300) - 150;
			int z = random.nextInt(260) - 60;
			if (nature.room(x, z, 2) && mountain(x, z) < 0) {
				nature.oak(x, z, 0.35 + random.nextDouble() * 0.5);
			}
		}
		nature.meadow(0.3, Blocks.POPPY, Blocks.OXEYE_DAISY, Blocks.DANDELION, Blocks.CORNFLOWER, Blocks.AZURE_BLUET);
	}
}
