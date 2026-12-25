package io.github.crystalbound.place;

import static io.github.crystalbound.place.PlacePlan.lying;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;

/**
 * What is left of the room of a giant. The way up: over the heads of pins onto a pile of books, along a pencil to the chair,
 * around a candle on the wax that ran down, over a spoon to the table, and over sugar onto the cake.
 */
final class GiantPlan {
	private static final int SEAT = 12;
	private static final int TABLE = 22;
	/** The candle on the chair. */
	private static final int CX = -15;
	private static final int CZ = 5;

	private GiantPlan() {
	}

	static void build(PlacePlan p) {
		p.clear(21.4, null);
		floor(p);
		walls(p);
		// Pins that fell off the table
		pin(p, -2, 1, -15, Blocks.RED_CONCRETE);
		pin(p, -6, 2, -13, Blocks.YELLOW_CONCRETE);
		pin(p, -10, 3, -15, Blocks.LIGHT_BLUE_CONCRETE);
		pin(p, -14, 4, -13, Blocks.LIME_CONCRETE);
		books(p);
		pencil(p);
		chair(p);
		candle(p);
		table(p);
	}

	/** Every board of the floor is three blocks wide. A few are gone. */
	private static void floor(PlacePlan p) {
		for (int x = -20; x <= 20; x++) {
			for (int z = -20; z <= 20; z++) {
				int board = Math.floorDiv(x, 4);
				boolean seam = Math.floorMod(x, 4) == 3 || Math.floorMod(z + board * 11, 19) == 0;
				boolean rotten = Shapes.noise(x / 4.0, 3 + p.variant * 5, z / 4.0) > 0.72 && z < 8;
				if (Math.hypot(x, z) > 21 && (x < 14 && z < 14) || rotten) {
					continue;
				}
				p.set(x, 0, z, lying(seam ? Blocks.SPRUCE_WOOD : (board & 1) == 0 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.STRIPPED_OAK_WOOD, Direction.Axis.Z));
			}
		}
		// A round carpet with a pattern as large as a house
		for (int x = -9; x <= 12; x++) {
			for (int z = -12; z <= 12; z++) {
				double r = Math.hypot(x - 3, z);
				if (r < 9.3) {
					Block wool = r > 8.2 ? Blocks.YELLOW_WOOL : r > 6.8 ? Blocks.RED_WOOL : r > 5.6 ? Blocks.WHITE_WOOL : (Math.abs(x - 3) + Math.abs(z)) % 5 == 0 ? Blocks.YELLOW_WOOL : Blocks.RED_WOOL;
					p.set(x, 0, z, wool);
				}
			}
		}
	}

	/** Logs of a giant hut in the south and the east, lower and lower towards the open side. */
	private static void walls(PlacePlan p) {
		for (int i = -20; i <= 21; i++) {
			int broken = (int) (Shapes.noise(i / 4.0, p.variant * 3, 1) * 9);
			wall(p, i, 34 - Math.max(0, -i - 4) - broken, true);
			wall(p, i, 34 - Math.max(0, -i - 1) * 3 / 2 - broken, false);
		}
		// The window: a bar as thick as a tree in the middle
		for (int x = -9; x <= 9; x++) {
			for (int y = 13; y <= 25; y++) {
				boolean frame = Math.abs(x) >= 8 || y <= 14 || y >= 24;
				boolean cross = Math.abs(x) <= 1 || Math.abs(y - 19) <= 1;
				boolean glass = Shapes.noise(x / 3.0, y / 3.0, 4 + p.variant) < 0.6;
				for (int z = 20; z <= 21; z++) {
					p.set(x, y, z, frame || cross ? Blocks.STRIPPED_DARK_OAK_WOOD : z == 20 && glass ? Blocks.LIGHT_BLUE_STAINED_GLASS : Blocks.AIR);
				}
			}
		}
		p.fill(-10, 12, 18, 10, 12, 19, Blocks.DARK_OAK_PLANKS);
		// A flower pot on the sill
		for (int x = -2; x <= 2; x++) {
			p.fill(6 + x, 13, 18, 6 + x, Math.abs(x) == 2 ? 15 : 14, 19, Blocks.TERRACOTTA);
		}
		p.fill(6, 15, 18, 6, 19, 18, Blocks.GREEN_CONCRETE);
		for (int[] leaf : new int[][] {{-2, 0}, {-1, 1}, {1, 1}, {2, 0}, {-1, -1}, {1, -1}, {0, 2}, {0, -2}}) {
			p.set(6 + leaf[0], 20 + leaf[1], 18, Blocks.PINK_CONCRETE);
		}
		p.fill(5, 20, 18, 7, 20, 18, Blocks.YELLOW_CONCRETE);
		p.set(6, 19, 18, Blocks.YELLOW_CONCRETE);
		p.set(6, 21, 18, Blocks.YELLOW_CONCRETE);
		// The hearth in the east
		Paint stone = Shapes.stains(3, Blocks.COBBLESTONE, Blocks.STONE_BRICKS, Blocks.ANDESITE, Blocks.COBBLESTONE);
		for (int z = -13; z <= -1; z++) {
			for (int y = 1; y <= 13; y++) {
				double arch = Math.hypot((z + 7) / 4.6, Math.max(0, y - 4) / 4.6);
				for (int x = 17; x <= 21; x++) {
					p.set(x, y, z, arch < 1 && x < 21 ? Blocks.AIR.defaultBlockState() : stone.at(x, y, z));
				}
			}
		}
		p.fill(16, 14, -14, 20, 14, 0, Blocks.POLISHED_ANDESITE);
		p.fill(17, 0, -11, 20, 0, -3, Blocks.BLACKSTONE);
		p.fill(18, 1, -10, 19, 2, -4, lying(Blocks.OAK_LOG, Direction.Axis.Z));
		p.fill(18, 3, -8, 19, 3, -5, lying(Blocks.SPRUCE_LOG, Direction.Axis.Z));
		for (int z = -10; z <= -4; z += 2) {
			p.set(17, 1, z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, z != -4));
			p.set(18, z < -7 ? 3 : 4, z, z < -7 ? Blocks.CAMPFIRE : Blocks.AIR);
		}
		// A mouse lives in the wall.
		for (int x = 12; x <= 16; x++) {
			for (int y = 1; y <= 5; y++) {
				if (Math.hypot(x - 14, Math.max(0, y - 3)) < 2.3) {
					p.set(x, y, 20, Blocks.AIR);
					p.set(x, y, 21, Blocks.BLACK_CONCRETE);
				}
			}
		}
		p.set(13, 1, 18, Blocks.YELLOW_CONCRETE);
		p.set(14, 1, 18, Blocks.YELLOW_CONCRETE);
		p.set(13, 2, 18, Blocks.YELLOW_TERRACOTTA);
	}

	private static void wall(PlacePlan p, int i, int top, boolean south) {
		for (int y = 1; y <= top; y++) {
			int row = Math.floorMod(y, 5);
			boolean seam = row == 0;
			boolean corner = i >= 18;
			for (int t = seam ? 21 : 20; t <= 21; t++) {
				Block block = corner ? Blocks.DARK_OAK_WOOD : seam ? Blocks.PACKED_MUD : row == 4 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.SPRUCE_WOOD;
				p.set(south ? i : t, y, south ? t : i, corner ? block.defaultBlockState() : seam ? block.defaultBlockState() : lying(block, south ? Direction.Axis.X : Direction.Axis.Z));
			}
		}
	}

	/** Stuck in the floor. The head is as wide as three blocks. */
	private static void pin(PlacePlan p, int x, int top, int z, Block head) {
		p.fill(x, 1, z, x, top, z, Blocks.IRON_BLOCK);
		for (int dx = -1; dx <= 1; dx++) {
			for (int dz = -1; dz <= 1; dz++) {
				p.set(x + dx, top, z + dz, head);
			}
		}
		p.mark("path", x, top, z);
	}

	private static void books(PlacePlan p) {
		book(p, -20, 1, -11, -11, 3, -2, Blocks.BLUE_TERRACOTTA);
		book(p, -19, 4, -10, -12, 5, -3, Blocks.RED_TERRACOTTA);
		p.mark("path", -15, 5, -8);
	}

	/** Lies on its back: covers above and below, pages between them, and the spine in the west. */
	private static void book(PlacePlan p, int x1, int y1, int z1, int x2, int y2, int z2, Block cover) {
		p.fill(x1, y1, z1, x2, y2, z2, cover);
		if (y2 - y1 > 1) {
			p.fill(x1 + 1, y1 + 1, z1, x2, y2 - 1, z2, Blocks.BONE_BLOCK);
			p.fill(x1 + 1, y1 + 1, z1, x2, y2 - 1, z1, Blocks.SMOOTH_SANDSTONE);
		}
		p.fill(x1 + 3, y2, z1 + 2, x2 - 3, y2, z1 + 2, Blocks.GOLD_BLOCK);
	}

	/** Leans against the seat of the chair. */
	private static void pencil(PlacePlan p) {
		for (int i = 0; i <= 6; i++) {
			for (int x = -16; x <= -14; x++) {
				Block paint = i == 0 ? Blocks.BLACK_CONCRETE : i == 1 ? Blocks.STRIPPED_BIRCH_WOOD : i == 6 ? Blocks.PINK_CONCRETE : x == -15 ? Blocks.YELLOW_CONCRETE : Blocks.ORANGE_CONCRETE;
				p.set(x, 6 + i, -6 + i, paint);
				p.set(x, 5 + i, -6 + i, paint);
			}
		}
		p.mark("path", -15, SEAT, 0);
	}

	private static void chair(PlacePlan p) {
		for (int[] leg : new int[][] {{-20, 1}, {-11, 1}, {-20, 10}, {-11, 10}}) {
			p.fill(leg[0], 1, leg[1], leg[0] + 1, SEAT, leg[1] + 1, Blocks.STRIPPED_DARK_OAK_WOOD);
		}
		p.fill(-20, SEAT - 1, 1, -10, SEAT, 11, Blocks.DARK_OAK_PLANKS);
		p.fill(-20, 5, 3, -20, 5, 9, lying(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Z));
		p.fill(-10, 5, 3, -10, 5, 9, lying(Blocks.STRIPPED_DARK_OAK_LOG, Direction.Axis.Z));
		// The cushion
		p.fill(-18, SEAT + 1, 2, -11, SEAT + 1, 10, Blocks.GREEN_WOOL);
		for (int x = -18; x <= -11; x += 7) {
			p.set(x, SEAT + 1, 2, Blocks.LIME_WOOL);
			p.set(x, SEAT + 1, 10, Blocks.LIME_WOOL);
		}
		// The back in the west
		for (int z = 1; z <= 11; z += 10) {
			p.fill(-20, SEAT + 1, z, -20, 30, z, Blocks.STRIPPED_DARK_OAK_WOOD);
			p.fill(-20, 31, z, -20, 32, z, Blocks.DARK_OAK_WOOD);
		}
		p.fill(-20, 18, 2, -20, 19, 10, Blocks.DARK_OAK_PLANKS);
		p.fill(-20, 24, 2, -20, 28, 10, Blocks.DARK_OAK_PLANKS);
		p.fill(-20, 25, 4, -20, 27, 8, Blocks.AIR);
		p.mark("path", -13, SEAT + 1, 3);
	}

	private static void candle(PlacePlan p) {
		for (int y = SEAT + 2; y <= 26; y++) {
			for (int x = -2; x <= 2; x++) {
				for (int z = -2; z <= 2; z++) {
					double r = Math.hypot(x, z);
					if (r < 2.1) {
						p.set(CX + x, y, CZ + z, y > 24 && r > 1.3 && Shapes.chance(x, y, z) > 0.5 ? Blocks.AIR : Shapes.chance(x, y / 3, z) > 0.7 ? Blocks.CALCITE : Blocks.SMOOTH_QUARTZ);
					}
				}
			}
		}
		p.fill(CX, 27, CZ, CX, 28, CZ, Blocks.BLACK_CONCRETE);
		p.fill(CX - 1, 29, CZ - 1, CX + 1, 31, CZ + 1, Blocks.ORANGE_STAINED_GLASS);
		p.fill(CX, 29, CZ, CX, 33, CZ, Blocks.SHROOMLIGHT);
		p.set(CX, 32, CZ, Blocks.OCHRE_FROGLIGHT);
		p.set(CX, 33, CZ, Blocks.YELLOW_STAINED_GLASS);
		// Wax in steps around it, the last one looks at the table in the east.
		for (int i = 0; i <= 7; i++) {
			double angle = Math.toRadians(-(7 - i) * 58);
			int x = CX + (int) Math.rint(Math.cos(angle) * 3.6);
			int z = CZ + (int) Math.rint(Math.sin(angle) * 3.6);
			int y = SEAT + 2 + i;
			int ax = Math.cos(angle) > 0 ? -1 : 0;
			int az = Math.sin(angle) > 0 ? -1 : 0;
			p.fill(x + ax, y, z + az, x + ax + 1, y, z + az + 1, i % 2 == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.CALCITE);
			// What is still dripping
			p.set(x, y - 1, z, i > 2 ? Blocks.CALCITE : null);
			p.mark("path", x, y, z);
		}
		// The spoon leans from the wax to the table.
		for (int i = 0; i <= 5; i++) {
			if (i != 3) {
				p.set(-10 + i, SEAT + 9 + (i > 2 ? 1 : 0), CZ, Blocks.IRON_BLOCK);
				p.set(-10 + i, SEAT + 9 + (i > 2 ? 1 : 0), CZ + 1, Blocks.IRON_BLOCK);
			}
		}
		p.mark("path", -9, SEAT + 9, CZ);
	}

	private static void table(PlacePlan p) {
		for (int[] leg : new int[][] {{-5, -4}, {11, -4}, {-5, 11}, {11, 11}}) {
			p.fill(leg[0], 1, leg[1], leg[0] + 2, TABLE - 2, leg[1] + 2, Blocks.STRIPPED_SPRUCE_WOOD);
			p.fill(leg[0] - 1, 1, leg[1] - 1, leg[0] + 3, 2, leg[1] + 3, Blocks.SPRUCE_WOOD);
		}
		for (int x = -6; x <= 14; x++) {
			for (int z = -5; z <= 14; z++) {
				boolean edge = x == -6 || x == 14 || z == -5 || z == 14;
				p.set(x, TABLE - 1, z, Blocks.SPRUCE_PLANKS);
				p.set(x, TABLE, z, edge ? Blocks.STRIPPED_DARK_OAK_WOOD : Math.floorMod(z, 4) == 0 ? Blocks.SPRUCE_WOOD : Blocks.STRIPPED_SPRUCE_WOOD);
			}
		}
		p.set(4, TABLE - 2, 4, PlacePlan.hanging(Blocks.LANTERN));
		// The plate and the cake that was never eaten
		for (int x = -7; x <= 7; x++) {
			for (int z = -7; z <= 7; z++) {
				double r = Math.hypot(x, z);
				if (r < 6.4) {
					p.set(5 + x, TABLE + 1, 7 + z, r > 5.4 ? Blocks.LIGHT_BLUE_CONCRETE : Blocks.WHITE_CONCRETE);
				}
				if (r < 4.2 && !(x < -1 && z > 1)) {
					p.fill(5 + x, TABLE + 2, 7 + z, 5 + x, TABLE + 4, 7 + z, (px, y, pz) -> (y == TABLE + 3 ? Blocks.PINK_TERRACOTTA : y == TABLE + 4 ? Blocks.WHITE_WOOL : Blocks.BROWN_TERRACOTTA).defaultBlockState());
					if (r > 3.2 && (x + z) % 3 == 0) {
						p.set(5 + x, TABLE + 5, 7 + z, Blocks.RED_CONCRETE);
					}
				}
			}
		}
		p.mark("path", 1, TABLE, 0);
		sugar(p, 1, TABLE + 2, 1);
		sugar(p, 5, TABLE + 3, 1);
		p.mark("path", 5, TABLE + 4, 5);
		p.lastChest(6, TABLE + 5, 8, Direction.NORTH);
		p.set(4, TABLE + 5, 9, Blocks.CANDLE.defaultBlockState().setValue(net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT, true));
		// A mug
		for (int x = -3; x <= 3; x++) {
			for (int z = -3; z <= 3; z++) {
				double r = Math.hypot(x, z);
				if (r < 2.7) {
					p.fill(10 + x, TABLE + 1, -1 + z, 10 + x, TABLE + 6, -1 + z, r > 1.7 ? Blocks.CYAN_TERRACOTTA : Blocks.BROWN_CONCRETE);
					if (r <= 1.7) {
						p.set(10 + x, TABLE + 6, -1 + z, Blocks.AIR);
						p.set(10 + x, TABLE + 5, -1 + z, Blocks.HONEY_BLOCK);
					}
				}
			}
		}
		p.fill(6, TABLE + 2, -1, 7, TABLE + 2, -1, Blocks.CYAN_TERRACOTTA);
		p.fill(6, TABLE + 3, -1, 6, TABLE + 4, -1, Blocks.CYAN_TERRACOTTA);
		p.fill(6, TABLE + 5, -1, 7, TABLE + 5, -1, Blocks.CYAN_TERRACOTTA);
		// An open book with writing too large to read from here
		p.fill(-5, TABLE + 1, 8, -2, TABLE + 1, 13, Blocks.SMOOTH_SANDSTONE);
		for (int z = 9; z <= 12; z++) {
			p.set(-4, TABLE + 1, z, z % 3 == 0 ? Blocks.SMOOTH_SANDSTONE : Blocks.GRAY_TERRACOTTA);
			p.set(-3, TABLE + 1, z, z % 4 == 1 ? Blocks.SMOOTH_SANDSTONE : Blocks.GRAY_TERRACOTTA);
		}
	}

	/** Lumps of sugar, one on the other. */
	private static void sugar(PlacePlan p, int x, int top, int z) {
		p.fill(x, TABLE + 1, z - 1, x + 1, top, z, Blocks.QUARTZ_BRICKS);
		p.fill(x, top, z - 1, x + 1, top, z, Blocks.QUARTZ_BLOCK);
		p.mark("path", x, top, z);
	}
}
