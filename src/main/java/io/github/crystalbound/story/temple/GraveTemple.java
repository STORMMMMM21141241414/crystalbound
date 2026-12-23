package io.github.crystalbound.story.temple;

import static net.minecraft.world.level.block.Blocks.*;

import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.state.properties.BellAttachType;

/** Mournhild's temple: an old church in the shape of a cross, with a high tower on one side, a broken roof on the other and graves all around. */
final class GraveTemple implements TempleDesign {
	private static final int Z = TemplePlan.MIDDLE.getZ();
	/** Half as wide as the nave, and where its roof begins. */
	private static final int NAVE = 8;
	private static final int EAVES = 14;
	private static final int FRONT = -10;
	private static final int BACK = 11;
	private static final int ARM = 15;
	private static final int TOWER_X = -13;
	private static final int TOWER_Z = -9;
	private static final Paint SLATE = Shapes.blend(DEEPSLATE_TILES, DEEPSLATE_TILES, CRACKED_DEEPSLATE_TILES);
	private static final Paint GLASS = (x, y, z) -> (switch (Shapes.hash(x, y, z) % 5) {
		case 0 -> BLUE_STAINED_GLASS;
		case 1 -> PURPLE_STAINED_GLASS;
		case 2 -> LIGHT_BLUE_STAINED_GLASS;
		default -> CYAN_STAINED_GLASS;
	}).defaultBlockState();

	/** Of the roof above something as far from the middle of its ridge. */
	private static double roof(double off) {
		return EAVES + 1 + (NAVE + 1 - off) * 1.6;
	}

	@Override
	public void build(TemplePlan plan, TemplePalette look) {
		Mason mason = new Mason(plan, look);
		mason.ground();
		mason.box(-10, 1, -12, 10, 2, 13, look.stone());
		mason.box(-17, 1, -7, 17, 2, 11, look.stone());
		mason.entrance(4, -14);
		mason.box(-4, 1, -13, 4, 1, -12, look.stone());
		body(mason, look);
		windows(mason, look);
		roofs(mason, look);
		front(mason, look);
		tower(mason, look);
		apse(mason, look);
		candles(mason, look);
		inside(mason, look);
		broken(mason, look);
		graves(mason, look);
		mason.vines(6, 20, 5, 0.015, (x, y, z) -> Math.abs(x) > NAVE && Math.abs(z - Z) > 5 || Math.abs(x) >= ARM);
		mason.join();
		plan.beam = 18;
	}

	private void body(Mason mason, TemplePalette look) {
		// The arms first, so that the nave opens into them
		mason.box(-ARM, 3, Z - 6, ARM, EAVES, Z + 6, look.stone());
		mason.box(-NAVE, 3, FRONT, NAVE, EAVES, BACK, look.stone());
		mason.box(-ARM, 3, Z - 6, ARM, 3, Z + 6, look.plain());
		mason.box(-NAVE, 3, FRONT, NAVE, 3, BACK, look.plain());
		mason.box(-ARM + 1, 3, Z - 5, ARM - 1, EAVES, Z + 5, AIR);
		mason.box(-NAVE + 1, 3, FRONT + 1, NAVE - 1, EAVES, BACK - 1, AIR);
		mason.form(5, 5, (x, y, z) -> !mason.free(x, y, z), TemplePlan.only(look.plain()));
		// Buttresses with little towers
		Paint dark = Shapes.blend(DEEPSLATE_BRICKS, COBBLED_DEEPSLATE, CRACKED_DEEPSLATE_BRICKS);
		int[][] places = {{NAVE + 1, FRONT}, {NAVE + 1, -6}, {-NAVE - 1, -5}, {ARM + 1, Z - 6}, {ARM + 1, Z + 6}, {-ARM - 1, Z - 6}, {-ARM - 1, Z + 6}, {NAVE + 1, BACK}, {-NAVE - 1, BACK}};
		for (int[] at : places) {
			mason.box(at[0], 1, at[1], at[0], EAVES + 2, at[1], dark);
			mason.box(at[0] + (at[0] > 0 ? 1 : -1), 1, at[1], at[0] + (at[0] > 0 ? 1 : -1), 7, at[1], dark);
			mason.set(at[0] + (at[0] > 0 ? 1 : -1), 8, at[1], Mason.stairs(DEEPSLATE_BRICK_STAIRS, at[0] > 0 ? Direction.WEST : Direction.EAST, false));
			mason.set(at[0], EAVES + 3, at[1], look.plain());
			mason.box(at[0], EAVES + 4, at[1], at[0], EAVES + 5, at[1], STONE_BRICK_WALL);
		}
	}

	/** Pointed and as high as the wall. */
	private void lancet(Mason mason, int x, int z, boolean along, int half, int low, int high) {
		for (int side = -half - 1; side <= half + 1; side++) {
			int top = high - Math.abs(side) * 2 + (Math.abs(side) == half + 1 ? 1 : 0);
			for (int y = low - 1; y <= top; y++) {
				boolean frame = Math.abs(side) == half + 1 || y == low - 1 || y == top;
				mason.set(along ? x : x + side, y, along ? z + side : z, frame ? POLISHED_ANDESITE.defaultBlockState() : GLASS.at(side + x, y, z));
			}
		}
	}

	private void windows(Mason mason, TemplePalette look) {
		for (int side = -1; side <= 1; side += 2) {
			lancet(mason, side * ARM, Z, true, 1, 6, 16);
			lancet(mason, side * ARM, Z - 4, true, 0, 6, 12);
			lancet(mason, side * ARM, Z + 4, true, 0, 6, 12);
			lancet(mason, side * 12, Z + 6, false, 1, 5, 13);
			lancet(mason, side * 12, Z - 6, false, 1, 5, 13);
			lancet(mason, side * NAVE, -7, true, 1, 5, 13);
		}
	}

	private void roofs(Mason mason, TemplePalette look) {
		mason.form(EAVES, 32, (x, y, z) -> z >= FRONT - 1 && z <= BACK + 1 && Math.abs(x) <= NAVE + 1, (x, y, z) -> gable(x, z, y, z < FRONT || z > BACK, z == FRONT || z == BACK, look));
		mason.form(EAVES, 32, (x, y, z) -> Math.abs(x) <= ARM + 1 && Math.abs(z - Z) <= NAVE - 1 && Math.abs(x) > (y - EAVES - 1) * -0.62 + NAVE - 1, (x, y, z) -> gable((z - Z) * 9 / 7.0, x, y, Math.abs(x) > ARM, Math.abs(x) == ARM, look));
		mason.box(0, 30, FRONT - 1, 0, 31, BACK + 1, (x, y, z) -> y == 30 ? POLISHED_DEEPSLATE.defaultBlockState() : z % 2 == 0 ? POLISHED_DEEPSLATE_WALL.defaultBlockState() : DEEPSLATE_TILE_SLAB.defaultBlockState());
		// A light for the dead above the door
		mason.box(0, 32, FRONT - 1, 0, 33, FRONT - 1, POLISHED_DEEPSLATE);
		mason.set(0, 34, FRONT - 1, look.light());
		mason.set(0, 35, FRONT - 1, DEEPSLATE_TILE_SLAB);
	}

	private static net.minecraft.world.level.block.state.BlockState gable(double off, int along, int y, boolean over, boolean wall, TemplePalette look) {
		double top = roof(Math.abs(off));
		if (y > top) {
			return null;
		}
		if (y > top - 2.2) {
			return over ? POLISHED_DEEPSLATE.defaultBlockState() : SLATE.at((int) off, y, along);
		}
		return over ? null : wall ? look.stone().at((int) off, y, along) : AIR.defaultBlockState();
	}

	/** The door in three frames, and a round window as large as a wheel above it. */
	private void front(Mason mason, TemplePalette look) {
		for (int ring = 0; ring < 3; ring++) {
			int half = 4 - ring;
			for (int x = -half; x <= half; x++) {
				int top = 7 + half - Math.abs(x) * (Math.abs(x) == half ? 1 : 1);
				for (int y = 3; y <= top + 1; y++) {
					mason.set(x, y, FRONT - 2 + ring, y >= top || Math.abs(x) == half ? (ring == 1 ? TemplePalette.GOLD : look.plain()).defaultBlockState() : AIR.defaultBlockState());
				}
			}
		}
		for (int y = 7; y <= 9; y++) {
			for (int x = -1; x <= 1; x++) {
				mason.set(x, y, FRONT, GLASS.at(x, y, FRONT));
			}
		}
		mason.form(12, 26, (x, y, z) -> z == FRONT && Math.hypot(x, y - 18) < 5.3, (x, y, z) -> {
			double far = Math.hypot(x, y - 18);
			double angle = Math.atan2(y - 18, x) / (Math.PI / 4);
			return far > 4.4 || far < 1.2 ? (far < 1.2 ? look.light() : POLISHED_ANDESITE).defaultBlockState() : Math.abs(angle - Math.rint(angle)) * far < 0.42 ? look.plain().defaultBlockState() : GLASS.at(x, y, z);
		});
		mason.form(12, 26, (x, y, z) -> z == FRONT - 1 && Math.abs(Math.hypot(x, y - 18) - 5.5) < 0.6, TemplePlan.only(look.plain()));
		mason.door(FRONT - 2, FRONT);
	}

	private void tower(Mason mason, TemplePalette look) {
		Paint dark = Shapes.blend(DEEPSLATE_BRICKS, COBBLED_DEEPSLATE, CRACKED_DEEPSLATE_BRICKS);
		int x = TOWER_X;
		int z = TOWER_Z;
		mason.box(x - 5, 1, z - 5, x + 5, 1, z + 5, look.stone());
		mason.trim(1, (px, y, pz) -> Math.max(Math.abs(px - x), Math.abs(pz - z)) == 5 && px < -7, x, z, look.edge(), false);
		mason.box(x - 4, 1, z - 4, x + 4, 35, z + 4, look.stone());
		mason.box(x - 3, 4, z - 3, x + 3, 34, z + 3, AIR);
		// Its corners step back on the way up.
		for (int side = -1; side <= 1; side += 2) {
			for (int k = -1; k <= 1; k += 2) {
				mason.box(x + side * 5, 1, z + k * 4, x + side * 5, 22, z + k * 4, dark);
				mason.box(x + side * 4, 23, z + k * 4, x + side * 4, 35, z + k * 4, dark);
				mason.box(x + side * 4, 1, z + k * 5, x + side * 4, 22, z + k * 5, dark);
				mason.set(x + side * 5, 23, z + k * 4, Mason.stairs(DEEPSLATE_BRICK_STAIRS, side > 0 ? Direction.WEST : Direction.EAST, false));
				mason.set(x + side * 4, 23, z + k * 5, Mason.stairs(DEEPSLATE_BRICK_STAIRS, k > 0 ? Direction.NORTH : Direction.SOUTH, false));
				mason.set(x + side * 4, 36, z + k * 4, look.plain());
				mason.box(x + side * 4, 37, z + k * 4, x + side * 4, 39, z + k * 4, STONE_BRICK_WALL);
			}
		}
		for (int y : new int[] {13, 24, 35}) {
			mason.trim(y, (px, h, pz) -> Math.max(Math.abs(px - x), Math.abs(pz - z)) == 5 && mason.free(px, y, pz), x, z, look.edge(), true);
		}
		for (int low : new int[] {5, 15}) {
			lancet(mason, x, z - 4, false, 0, low, low + 6);
			lancet(mason, x - 4, z, true, 0, low, low + 6);
			lancet(mason, x + 4, z, true, 0, low + 10, low + 10);
		}
		// Where the bell hangs
		for (int side = -2; side <= 2; side++) {
			int top = 34 - Math.abs(side);
			mason.box(x + side, 26, z - 4, x + side, top, z + 4, AIR);
			mason.box(x - 4, 26, z + side, x + 4, top, z + side, AIR);
		}
		mason.box(x - 3, 25, z - 3, x + 3, 25, z + 3, look.floor());
		mason.box(x - 2, 26, z - 4, x + 2, 26, z + 4, (px, y, pz) -> Math.abs(pz - z) == 4 ? STONE_BRICK_WALL.defaultBlockState() : null);
		mason.box(x - 4, 26, z - 2, x + 4, 26, z + 2, (px, y, pz) -> Math.abs(px - x) == 4 ? STONE_BRICK_WALL.defaultBlockState() : null);
		mason.box(x - 3, 35, z, x + 3, 35, z, look.plain());
		mason.set(x, 34, z, BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING));
		for (int side = -1; side <= 1; side += 2) {
			mason.box(x + side * 2, 31, z, x + side * 2, 34, z, IRON_CHAIN);
			mason.lantern(x + side * 2, 30, z, SOUL_LANTERN, true);
			mason.set(x + side * 3, 26, z + side * 3, look.light());
		}
		// The spire
		for (int y = 36; y <= TemplePlan.HEIGHT; y++) {
			double half = 4.4 * (1 - (y - 36) / 16.5);
			mason.form(x - 5, y, z - 5, x + 5, y, z + 5, (px, h, pz) -> Math.max(Math.abs(px - x), Math.abs(pz - z)) <= half && Math.abs(px - x) + Math.abs(pz - z) <= half * 1.6, SLATE);
		}
	}

	/** Round, with high windows behind the one who mourns. */
	private void apse(Mason mason, TemplePalette look) {
		mason.form(1, 2, (x, y, z) -> z > BACK - 1 && Math.hypot(x, z - BACK) < 8.4, look.stone());
		mason.form(3, 17, (x, y, z) -> z >= BACK && Math.hypot(x, z - BACK) < 7.6, (x, y, z) -> {
			double far = Math.hypot(x, z - BACK);
			if (far < 6.4) {
				return AIR.defaultBlockState();
			}
			double part = Math.atan2(x, z - BACK) / (Math.PI / 5);
			return y > 5 && y < 15 && Math.abs(part - Math.rint(part)) < 0.26 ? GLASS.at(x, y, z) : y == 3 || y == 17 ? look.plain().defaultBlockState() : look.stone().at(x, y, z);
		});
		mason.form(18, 27, (x, y, z) -> z > BACK && Math.hypot(x, z - BACK) < 8.4 - (y - 18) * 1.0, SLATE);
		mason.box(-6, 4, BACK, 6, 13, BACK, AIR);
		mason.form(3, 13, (x, y, z) -> z == BACK && Math.abs(x) <= 6 && y <= 13, TemplePlan.only(AIR));
		mason.form(3, 3, (x, y, z) -> z >= BACK - 1 && Math.hypot(x, z - BACK) < 6.4, TemplePlan.only(look.plain()));
		mason.trim(3, (x, y, z) -> z == BACK - 2 && Math.abs(x) <= 6, 0, 30, look.edge(), false);
		for (BlockPos pos : TempleStatue.stone(StoryBoss.MOURNHILD, 9, 4, 0, -1)) {
			mason.set(pos.getX(), pos.getY() + 4, pos.getZ() + BACK + 2, look.statue().at(pos.getX(), pos.getY(), pos.getZ()));
		}
	}

	/** Candles of the dead at the feet of the statue. */
	private void candles(Mason mason, TemplePalette look) {
		for (int side = -1; side <= 1; side += 2) {
			mason.box(side * 5, 4, BACK, side * 5, 5, BACK, look.plain());
			mason.set(side * 5, 6, BACK, look.light());
			mason.set(side * 4, 4, BACK + 3, look.light());
			mason.set(side * 2, 4, BACK - 1, SOUL_LANTERN);
			mason.set(side * 3, 4, BACK - 1, SOUL_LANTERN);
			mason.set(side * 5, 16, BACK + 3, look.light());
		}
	}

	private void inside(Mason mason, TemplePalette look) {
		mason.box(-ARM + 1, 2, Z - 5, ARM - 1, 2, Z + 5, look.floor());
		mason.box(-NAVE + 1, 2, FRONT, NAVE - 1, 2, BACK - 1, (x, y, z) -> Math.abs(x) <= 1 ? BLUE_TERRACOTTA.defaultBlockState() : Math.abs(x) == 2 ? TemplePalette.GOLD.defaultBlockState() : look.floor().at(x, y, z));
		mason.box(-6, 2, Z - 6, 6, 2, Z + 6, look.floor());
		mason.middle();
		// Ribs that meet high above
		for (int z : new int[] {-9, -5, 9}) {
			for (int side = -1; side <= 1; side += 2) {
				mason.box(side * 7, 3, z, side * 7, 12, z, look.pillar());
				mason.branch(Shapes.bend(new Vec(side * 7, 12, z), new Vec(side * 6, 20, z), new Vec(0, 25, z)), t -> 0, TemplePlan.only(look.plain()));
			}
		}
		for (int side = -1; side <= 1; side += 2) {
			for (int z : new int[] {Z - 5, Z + 5}) {
				mason.box(side * 8, 3, z, side * 8, 13, z, look.pillar());
			}
			for (int x : new int[] {8, 12}) {
				int px = side * x;
				mason.branch(Shapes.bend(new Vec(px, 13, Z - 5), new Vec(px, 21, Z - 5), new Vec(px, 23, Z)), t -> 0, TemplePlan.only(look.plain()));
				mason.branch(Shapes.bend(new Vec(px, 13, Z + 5), new Vec(px, 21, Z + 5), new Vec(px, 23, Z)), t -> 0, TemplePlan.only(look.plain()));
			}
			// Coffins of stone in the arms, with candles
			for (int z : new int[] {Z - 3, Z + 2}) {
				int x = side > 0 ? 11 : -13;
				mason.box(x, 3, z, x + 2, 3, z + 1, look.plain());
				mason.box(x, 4, z, x + 2, 4, z + 1, DEEPSLATE_TILE_SLAB);
				mason.set(side * 14, 3, z, look.plain());
				mason.set(side * 14, 4, z, SOUL_LANTERN);
			}
			// Benches beside the way in
			for (int z = -9; z <= -5; z += 2) {
				mason.box(side * 3 + (side < 0 ? -2 : 0), 3, z, side * 3 + (side < 0 ? 0 : 2), 3, z, (x, y, k) -> Mason.stairs(DARK_OAK_STAIRS, Direction.NORTH, false));
			}
		}
		for (int side = -1; side <= 1; side += 2) {
			hanging(mason, side * 4, -3);
			hanging(mason, side * 4, 7);
			hanging(mason, side * 11, Z);
		}
	}

	/** From the roof, wherever it is. */
	private void hanging(Mason mason, int x, int z) {
		int top = EAVES;
		while (top < 32 && mason.free(x, top, z)) {
			top++;
		}
		mason.box(x, 13, z, x, top - 1, z, IRON_CHAIN);
		mason.lantern(x, 12, z, SOUL_LANTERN, true);
	}

	/** The east has lost a part of its roof, and a tree looks in. */
	private void broken(Mason mason, TemplePalette look) {
		mason.form(9, 6, -10, 20, 34, 12, (x, y, z) -> {
			double edge = (x - 9) * 1.1 + (y - 12) * 0.75 - (z - 2) * 0.55 + Shapes.noise(x / 2.0, y / 2.0, z / 2.0) * 5;
			return edge > 12.5 && !mason.free(x, y, z);
		}, TemplePlan.only(AIR));
		int[][] rubble = {{16, -6, 2}, {18, -3, 1}, {17, -1, 1}, {19, 1, 2}};
		for (int[] at : rubble) {
			mason.ball(at[0], 1, at[1], at[2], at[2], at[2], look.stone());
		}
	}

	private void graves(Mason mason, TemplePalette look) {
		int[][] stones = {{-6, -17, 0}, {-10, -17, 1}, {-15, -17, 2}, {-19, -17, 0}, {-19, -20, 1}, {-13, -20, 0}, {-8, -20, 2}, {6, -16, 2}, {10, -17, 0}, {14, -17, 1}, {18, -17, 2},
				{8, -20, 1}, {12, -20, 2}, {17, -20, 0}, {12, -12, 0}, {16, -12, 2}, {13, -9, 1}, {19, -10, 0}, {-19, 14, 1}, {-15, 16, 0}, {-11, 17, 2}, {12, 17, 0}, {16, 16, 1}, {19, 13, 2}};
		for (int[] at : stones) {
			int x = at[0];
			int z = at[1];
			mason.set(x, 0, z, look.plain());
			switch (at[2]) {
				case 0 -> {
					mason.box(x, 1, z, x, 2, z, look.stone());
					mason.set(x, 3, z, look.slab());
				}
				case 1 -> {
					// A cross
					mason.box(x, 1, z, x, 4, z, COBBLED_DEEPSLATE_WALL);
					mason.box(x - 1, 3, z, x + 1, 3, z, COBBLED_DEEPSLATE_WALL);
				}
				default -> {
					mason.box(x, 1, z, x + 1, 2, z, DEEPSLATE_BRICKS);
					mason.set(x, 3, z, Mason.stairs(DEEPSLATE_BRICK_STAIRS, Direction.EAST, false));
					mason.set(x + 1, 3, z, Mason.stairs(DEEPSLATE_BRICK_STAIRS, Direction.WEST, false));
				}
			}
			mason.box(x, 0, z + 1, x, 0, z + 2, COARSE_DIRT);
			if (Shapes.hash(x, 2, z) % 3 == 0) {
				mason.set(x, 1, z + 1, SOUL_LANTERN);
			}
		}
		tree(mason, 14, -14, 13, 1);
		tree(mason, -18, 12, 11, -1);
		// Lamps at the way
		for (int side = -1; side <= 1; side += 2) {
			mason.box(side * 4, 0, -19, side * 4, 1, -19, look.plain());
			mason.box(side * 4, 2, -19, side * 4, 4, -19, COBBLED_DEEPSLATE_WALL);
			mason.set(side * 4, 5, -19, look.light());
			mason.set(side * 4, 6, -19, look.slab());
		}
	}

	private void tree(Mason mason, int x, int z, int high, int lean) {
		Paint bark = TemplePlan.only(DARK_OAK_WOOD);
		Vec top = new Vec(x + lean * 2, high, z - 1);
		mason.branch(Shapes.bend(new Vec(x, 0, z), new Vec(x - lean, high * 0.5, z), top), Shapes.taper(1.2, 0.8), bark);
		double[][] boughs = {{4, 6, 2}, {-4, 7, -1}, {2, 5, -4}, {-2, 4, 3}, {5, 2, -2}};
		for (double[] to : boughs) {
			mason.branch(Shapes.bend(new Vec(x, high * 0.65, z), new Vec(x + to[0] * 0.8, high * 0.75, z + to[2] * 0.8), new Vec(x + to[0], high * 0.7 + to[1], z + to[2])), t -> 0.6, bark);
		}
	}
}
