package io.github.crystalbound.place;

import static io.github.crystalbound.place.PlacePlan.barrel;
import static io.github.crystalbound.place.PlacePlan.facing;
import static io.github.crystalbound.place.PlacePlan.hanging;
import static io.github.crystalbound.place.PlacePlan.ladder;
import static io.github.crystalbound.place.PlacePlan.lying;
import static io.github.crystalbound.place.PlacePlan.stairs;
import static io.github.crystalbound.place.PlacePlan.top;
import static io.github.crystalbound.place.PlacePlan.wallBanner;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.RailShape;

/** Wreck, bridge, mine and den: the places in the water and below the ground. */
final class OddPlans {
	private OddPlans() {
	}

	// ---- Sunken Caravan ----
	/** Two wagons and the ferry that went down with them. Null means water. */
	static void caravan(PlacePlan p) {
		// The ferry, broken in the middle
		for (int half = -1; half <= 1; half += 2) {
			for (int i = 0; i <= 8; i++) {
				int z = half * (2 + i);
				int lift = half > 0 ? i / 4 : i / 3;
				int wide = i > 6 ? 5 - i / 2 : 4;
				if (i > 0 || Shapes.chance(half, 1, p.variant) > 0.3) {
					for (int x = -wide; x <= wide; x++) {
						if (Shapes.chance(x, z, p.variant + 3) > (i < 2 ? 0.55 : 0.1)) {
							p.set(x, lift, z, Math.abs(x) == wide ? p.wood.log : i % 3 == 0 ? p.wood.beam : p.wood.planks);
						}
					}
					for (int s = -1; s <= 1; s += 2) {
						if (Shapes.chance(s, z, p.variant + 9) > 0.25) {
							p.set(s * wide, lift + 1, z, p.wood.planks);
							if (i % 2 == 0) {
								p.set(s * wide, lift + 2, z, p.wood.fence);
							}
						}
					}
				}
			}
		}
		// The mast lies over the side.
		for (int i = 0; i < 9; i++) {
			p.set(2 + i, 2 + (i < 4 ? 1 : 0) - i / 6, 1 + i / 4, lying(p.wood.log, Direction.Axis.X));
			if (i > 2 && i < 8) {
				p.set(2 + i, 1, 2 + i / 4, i % 2 == 0 ? Blocks.WHITE_WOOL : Blocks.LIGHT_GRAY_WOOL);
			}
		}
		// One wagon stands on the ferry, one has rolled away and lies on its side.
		wagon(p, 0, 2, -6, Blocks.RED_WOOL);
		p.at(-9, 0, 5, Rotation.CLOCKWISE_90);
		for (int x = -2; x <= 2; x++) {
			p.fill(x, 1, 2, x, 3, 2, p.wood.planks);
			p.set(x, 0, 1, p.wood.planks);
			p.set(x, 1, 0, x % 2 == 0 ? Blocks.ORANGE_WOOL : Blocks.YELLOW_WOOL);
			p.set(x, 3, 1, x % 2 == 0 ? Blocks.ORANGE_WOOL : Blocks.YELLOW_WOOL);
		}
		wheel(p, -2, 2, 3);
		wheel(p, 2, 2, 3);
		p.set(0, 1, 1, barrel(Direction.UP));
		p.home();
		// The cargo, spread over the sand
		p.set(0, 3, -6, facing(PlaceBlocks.CARGO, Direction.NORTH));
		p.mark("cargo", 0, 3, -6);
		for (int[] crate : new int[][] {{5, 1, -8}, {6, 1, -7}, {-6, 1, -3}, {-5, 1, 9}, {7, 1, 6}, {-3, 2, 5}, {2, 2, 7}}) {
			p.set(crate[0], crate[1], crate[2], Shapes.hash(crate[0], 1, crate[2]) % 2 == 0 ? barrel(Direction.UP) : barrel(Direction.EAST));
			if (crate[1] == 1) {
				p.set(crate[0], 0, crate[2], Blocks.SAND);
			}
		}
		for (int[] pot : new int[][] {{6, 9}, {-8, -7}, {9, -2}, {-11, 0}}) {
			p.set(pot[0], 0, pot[1], Blocks.GRAVEL);
			p.set(pot[0], 1, pot[1], Blocks.DECORATED_POT);
		}
		// Bones of the oxen that pulled the wagons
		p.set(9, 0, 9, Blocks.SAND);
		for (int i = 0; i < 4; i++) {
			p.set(8, 1, 7 + i, lying(Blocks.BONE_BLOCK, Direction.Axis.Z));
			if (i % 2 == 0) {
				p.set(7, 1, 7 + i, lying(Blocks.BONE_BLOCK, Direction.Axis.X));
				p.set(9, 1, 7 + i, lying(Blocks.BONE_BLOCK, Direction.Axis.X));
				p.set(9, 2, 7 + i, Blocks.BONE_BLOCK);
				p.set(7, 2, 7 + i, Blocks.BONE_BLOCK);
			}
		}
		// Lamps of the sea so that one finds the way
		for (int[] lamp : new int[][] {{3, 1, -10}, {-4, 1, 1}, {4, 2, 9}}) {
			p.set(lamp[0], lamp[1], lamp[2], Blocks.SEA_LANTERN);
			p.set(lamp[0], lamp[1] - 1, lamp[2], Blocks.PRISMARINE_BRICKS);
		}
		for (int x = -12; x <= 12; x++) {
			for (int z = -12; z <= 12; z++) {
				if (Math.hypot(x, z) < 12 && p.seen(x, 0, z) == null && Shapes.noise(x / 3.0, 9, z / 3.0) > 0.52) {
					p.set(x, 0, z, Shapes.chance(x, 2, z) > 0.4 ? Blocks.SAND : Blocks.GRAVEL);
					p.set(x, -1, z, Blocks.SANDSTONE);
					p.set(x, -2, z, Blocks.SANDSTONE);
				}
			}
		}
		p.mark("buoy", 3, 3, 0);
		for (int[] guard : new int[][] {{5, 3, 3}, {-5, 3, -4}, {0, 4, 9}}) {
			p.mark("drowned", guard[0], guard[1], guard[2]);
		}
	}

	private static void wheel(PlacePlan p, int x, int y, int z) {
		p.set(x, y, z, p.wood.trapdoor.defaultBlockState().setValue(TrapDoorBlock.OPEN, true).setValue(TrapDoorBlock.FACING, Direction.SOUTH));
	}

	/** A covered wagon with its opening to the north. */
	private static void wagon(PlacePlan p, int x, int y, int z, Block cloth) {
		p.at(x, y, z, Rotation.NONE);
		p.fill(-2, 0, -2, 2, 0, 2, p.wood.planks);
		for (int s = -1; s <= 1; s += 2) {
			p.fill(s * 2, 1, -2, s * 2, 2, 2, cloth);
			p.fill(s, 3, -2, s, 3, 2, cloth);
			p.set(s * 3, 0, -1, PlacePlan.shutter(p.wood.trapdoor, s > 0 ? Direction.EAST : Direction.WEST));
			p.set(s * 3, 0, 2, PlacePlan.shutter(p.wood.trapdoor, s > 0 ? Direction.EAST : Direction.WEST));
		}
		p.fill(0, 3, -1, 0, 3, 2, Blocks.WHITE_WOOL);
		p.fill(-1, 1, 2, 1, 2, 2, cloth);
		p.set(1, 1, 1, barrel(Direction.UP));
		p.set(-1, 1, 1, Blocks.SEA_LANTERN);
		p.home();
	}

	// ---- Toll Bridge ----
	private static final int BANK = 17;

	/** Blocks between a column and the leveled ground on one of the two banks. */
	static double bank(int x, int z) {
		double across = Math.max(0, Math.abs(x) - 9);
		double along = Math.abs(z) < BANK ? (BANK - Math.abs(z)) * 3 : Math.max(0, Math.abs(z) - 20) * 1.5;
		return Math.hypot(across, along);
	}

	private static double deck(int z) {
		return Math.abs(z) >= BANK ? 0 : 4.4 * (1 - z * z / (double) (BANK * BANK));
	}

	/** Three arches of old stone. The bandits have built a gate on the middle one and a hut on the northern bank. */
	static void bridge(PlacePlan p) {
		Paint stone = Shapes.stains(3, Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.ANDESITE, Blocks.CRACKED_STONE_BRICKS);
		Paint road = Shapes.blend(Blocks.COBBLESTONE, Blocks.GRAVEL, Blocks.MOSSY_COBBLESTONE, Blocks.STONE);
		for (int z = -24; z <= 24; z++) {
			double height = deck(z);
			int full = (int) Math.floor(height);
			boolean half = height - full >= 0.5;
			for (int x = -4; x <= 4; x++) {
				if (Math.abs(z) > 20) {
					if (Math.abs(x) < 3 && Shapes.chance(x, 1, z) > 0.25) {
						p.set(x, 0, z, Blocks.DIRT_PATH);
					}
					continue;
				}
				boolean side = Math.abs(x) == 4;
				// Below the road the arches stay open.
				double arch = Math.abs(Math.abs(z) - 8.5);
				int under = Math.abs(z) >= BANK ? -3 : arch <= 1.5 ? -3 : Math.abs(z) < 8 ? Math.min(full, 2 - z * z / 16) : Math.min(full, 1 - (int) Math.round((Math.abs(z) - 13) * (Math.abs(z) - 13) / 6.0));
				p.fill(x, Math.min(under, full), z, x, full, z, side ? stone : (px, py, pz) -> py == full ? road.at(px, py, pz) : stone.at(px, py, pz));
				for (int y = full + 1; y <= full + 6 && y <= p.kind.height; y++) {
					p.set(x, y, z, Blocks.AIR);
				}
				if (side) {
					p.set(x, full + 1, z, stone.at(x, full + 1, z));
					if (z % 4 == 0) {
						p.set(x, full + 2, z, Blocks.STONE_BRICK_SLAB);
					}
				} else if (half) {
					p.set(x, full + 1, z, Blocks.COBBLESTONE_SLAB);
				}
				if (Math.abs(z) < BANK && arch <= 1.5) {
					p.root(x, z, Shapes.chance(x, 5, z) > 0.4 ? Blocks.STONE_BRICKS : Blocks.MOSSY_STONE_BRICKS);
				}
			}
		}
		for (int s = -1; s <= 1; s += 2) {
			for (int z = -16; z <= 16; z += 32) {
				p.fill(s * 4, 1, z, s * 4, 3, z, Blocks.STONE_BRICKS);
				p.set(s * 4, 4, z, Blocks.LANTERN);
			}
		}
		gate(p);
		// The hut
		p.at(7, 0, -19, Rotation.CLOCKWISE_90);
		p.fill(-3, 0, -2, 3, 0, 2, p.wood.planks);
		for (int x = -3; x <= 3; x++) {
			for (int z = -2; z <= 2; z++) {
				boolean edge = Math.abs(x) == 3 || Math.abs(z) == 2;
				for (int y = 1; y <= 3; y++) {
					p.set(x, y, z, !edge ? Blocks.AIR : Math.abs(x) == 3 && Math.abs(z) == 2 ? p.wood.log : p.wood.planks);
				}
			}
		}
		for (int x = -4; x <= 4; x++) {
			for (int i = 0; i <= 3; i++) {
				p.set(x, 4 + (i + 1) / 2, -3 + i, (i & 1) == 0 ? top(p.wood.slab) : p.wood.slab.defaultBlockState());
				p.set(x, 4 + (i + 1) / 2, 3 - i, (i & 1) == 0 ? top(p.wood.slab) : p.wood.slab.defaultBlockState());
			}
			p.set(x, 5, 0, p.wood.planks);
		}
		for (int s = -1; s <= 1; s += 2) {
			p.fill(s * 3, 4, -1, s * 3, 4, 1, p.wood.planks);
		}
		p.fill(0, 1, 2, 0, 2, 2, Blocks.AIR);
		p.set(-3, 2, 0, Blocks.GLASS_PANE);
		p.set(3, 2, 0, Blocks.GLASS_PANE);
		p.set(0, 3, 0, hanging(Blocks.LANTERN));
		p.set(0, 4, 0, p.wood.planks);
		p.lastChest(0, 1, -1, Direction.SOUTH);
		p.set(-2, 1, -1, barrel(Direction.UP));
		p.set(-2, 2, -1, Blocks.LANTERN);
		p.set(2, 1, -1, barrel(Direction.SOUTH));
		p.set(2, 1, 0, Blocks.CRAFTING_TABLE);
		p.mark("bandit", 2, 1, 4);
		p.home();
		p.set(-6, 0, -19, Blocks.COBBLESTONE);
		p.set(-6, 1, -19, Blocks.CAMPFIRE);
		p.set(-8, 1, -19, lying(p.wood.log, Direction.Axis.Z));
		p.set(-6, 1, -17, lying(p.wood.log, Direction.Axis.X));
		p.mark("bandit", -7, 1, -20);
		p.mark("archer", -2, 5, 2);
		p.mark("archer", 2, 5, -2);
		p.mark("captain", 1, 5, -3);
	}

	/** Palisade towers on both sides, a beam with the colors of the bandits, and a gate of iron. */
	private static void gate(PlacePlan p) {
		for (int s = -1; s <= 1; s += 2) {
			for (int z = -1; z <= 1; z += 2) {
				p.fill(s * 4, 5, z, s * 4, 10, z, p.wood.log);
			}
			p.fill(s * 4, 5, 0, s * 4, 9, 0, p.wood.planks);
			p.set(s * 3, 5, 0, p.wood.log);
			p.fill(s * 3, 6, 0, s * 3, 8, 0, p.wood.log);
			p.set(s * 3, 7, -1, wallBanner(Blocks.BLACK_WALL_BANNER, Direction.NORTH));
			p.set(s * 3, 7, 1, wallBanner(Blocks.BLACK_WALL_BANNER, Direction.SOUTH));
			p.set(s * 4, 11, 0, Blocks.LANTERN);
			p.set(s * 4, 10, 0, p.wood.planks);
		}
		for (int x = -3; x <= 3; x++) {
			p.set(x, 9, 0, lying(p.wood.beam, Direction.Axis.X));
			p.set(x, 10, -1, stairs(p.wood.stairs, Direction.SOUTH));
			p.set(x, 10, 1, stairs(p.wood.stairs, Direction.NORTH));
			p.set(x, 10, 0, p.wood.planks);
			p.set(x, 11, 0, x == 0 ? Blocks.SKELETON_SKULL.defaultBlockState() : p.wood.fence.defaultBlockState());
		}
		for (int x = -2; x <= 2; x++) {
			for (int y = 5; y <= 8; y++) {
				p.set(x, y, 0, Blocks.IRON_BARS);
				p.mark("gate", x, y, 0);
			}
		}
	}

	// ---- Forgotten Mine ----
	/** The floor of the tunnels. */
	private static final int DEEP = -28;

	/** A winding tower over a shaft. Below, a tunnel leads past side galleries into a cave. */
	static void mine(PlacePlan p) {
		Paint rock = Shapes.stains(4, Blocks.DEEPSLATE, Blocks.STONE, Blocks.TUFF, Blocks.STONE, Blocks.ANDESITE);
		Paint ore = (x, y, z) -> {
			int n = Shapes.hash(x, y, z) % 100;
			return n < 5 ? Blocks.IRON_ORE.defaultBlockState() : n < 9 ? Blocks.COPPER_ORE.defaultBlockState() : n < 13 ? Blocks.COAL_ORE.defaultBlockState()
					: n < 15 ? Blocks.GOLD_ORE.defaultBlockState() : n < 16 ? Blocks.EMERALD_ORE.defaultBlockState() : rock.at(x, y, z);
		};
		p.clear(6, Shapes.stains(2, Blocks.GRAVEL, Blocks.COARSE_DIRT, Blocks.COBBLESTONE, Blocks.DIRT_PATH));
		// The cave of the old digger first, because the tunnels lead into it.
		for (int x = -11; x <= 11; x++) {
			for (int y = -3; y <= 11; y++) {
				for (int z = 0; z <= 20; z++) {
					double r = Math.sqrt(x * x / 90.0 + (y - 2) * (y - 2) / 70.0 + (z - 10) * (z - 10) / 80.0) + Shapes.noise(x / 3.0, y / 3.0, z / 3.0) * 0.14;
					if (r < 1.18) {
						p.set(x, DEEP + y, z, r < 1 && y > 0 ? Blocks.AIR.defaultBlockState() : y == 0 && r < 1 ? Shapes.chance(x, 3, z) > 0.7 ? Blocks.GRAVEL.defaultBlockState() : rock.at(x, y, z) : ore.at(x, y, z));
					}
				}
			}
		}
		for (int[] spike : new int[][] {{-6, 6, 3}, {6, 14, 4}, {-5, 15, 2}, {7, 7, 2}}) {
			p.fill(spike[0], DEEP + 1, spike[1], spike[0], DEEP + spike[2], spike[1], Blocks.POLISHED_TUFF);
			p.set(spike[0], DEEP + spike[2] + 1, spike[1], Blocks.POINTED_DRIPSTONE);
			p.set(spike[0] + 1, DEEP + 1, spike[1], Blocks.AMETHYST_BLOCK);
			p.set(spike[0] + 1, DEEP + 2, spike[1], Blocks.AMETHYST_CLUSTER);
		}
		for (int[] glow : new int[][] {{0, 9, 10}, {-5, 8, 8}, {5, 8, 13}, {-8, 3, 11}, {8, 3, 9}, {0, 8, 4}}) {
			p.set(glow[0], DEEP + glow[1], glow[2], Blocks.SHROOMLIGHT);
			p.set(glow[0], DEEP + glow[1] + 1, glow[2], Blocks.DEEPSLATE);
		}
		// The tunnel from the shaft, and three galleries
		tunnel(p, ore, 0, -15, 2, false);
		tunnel(p, ore, -11, -20, 0, true);
		tunnel(p, ore, -11, 0, 19, true);
		tunnel(p, ore, -4, 0, 16, true);
		// The shaft
		for (int y = DEEP; y <= -8; y++) {
			for (int x = -2; x <= 2; x++) {
				for (int z = -2; z <= 2; z++) {
					boolean edge = Math.max(Math.abs(x), Math.abs(z)) == 2;
					if (edge && (y > DEEP + 4 || z < 0 && y >= DEEP)) {
						p.set(x, y, z - 15, y % 6 == 0 ? p.wood.log.defaultBlockState() : y > -13 ? PlacePlan.STONE.at(x, y, z) : rock.at(x, y, z));
					} else if (!edge && y > DEEP) {
						p.set(x, y, z - 15, y == -8 ? PlacePlan.STONE.at(x, y, z) : Blocks.AIR.defaultBlockState());
					}
				}
			}
			if (y > DEEP && y <= -12) {
				p.set(-1, y, -16, ladder(Direction.EAST));
				p.set(-2, y, -16, p.wood.log);
				if (y > DEEP + 3 && y < -13) {
					p.set(1, y, -14, Blocks.IRON_CHAIN);
				}
			}
		}
		p.set(1, DEEP + 3, -14, barrel(Direction.UP));
		p.fill(-1, DEEP, -16, 1, DEEP, -14, rock);
		headframe(p);
		p.lastChest(0, DEEP + 1, 18, Direction.NORTH);
		p.set(0, DEEP, 18, Blocks.POLISHED_TUFF);
		p.set(-1, DEEP + 1, 18, Blocks.RAW_GOLD_BLOCK);
		p.set(1, DEEP + 1, 18, Blocks.RAW_IRON_BLOCK);
		p.set(1, DEEP + 2, 18, Blocks.LANTERN);
		p.fill(-1, DEEP + 2, 18, 0, DEEP + 3, 18, Blocks.AIR);
		p.mark("boss", 0, DEEP + 1, 11);
		p.mark("cave", 0, DEEP + 3, 10);
	}

	/** Three wide and three high, with a frame of wood every fourth block and rails in the middle. */
	private static void tunnel(PlacePlan p, Paint wall, int fixed, int from, int to, boolean across) {
		for (int i = Math.min(from, to); i <= Math.max(from, to); i++) {
			for (int w = -2; w <= 2; w++) {
				for (int y = 0; y <= 4; y++) {
					int x = across ? i : fixed + w;
					int z = across ? fixed + w : i;
					BlockState there = p.seen(x, DEEP + y, z);
					boolean shell = Math.abs(w) == 2 || y == 0 || y == 4;
					if (shell) {
						if (there == null) {
							p.set(x, DEEP + y, z, y == 0 && Shapes.chance(x, 1, z) > 0.6 ? Blocks.GRAVEL.defaultBlockState() : wall.at(x, DEEP + y, z));
							if (y == 0 && p.seen(x, DEEP - 1, z) == null) {
								// Otherwise the gravel falls into a cave below.
								p.set(x, DEEP - 1, z, wall.at(x, DEEP - 1, z));
							}
						}
						continue;
					}
					boolean frame = Math.floorMod(i, 4) == 2 && Math.abs(i) > 2;
					boolean broken = Shapes.chance(i, fixed, 4) < 0.2;
					BlockState state = Blocks.AIR.defaultBlockState();
					if (frame && Math.abs(w) == 1 && !(broken && w > 0)) {
						state = p.wood.fence.defaultBlockState();
						if (y == 3) {
							state = p.wood.planks.defaultBlockState();
						}
					} else if (frame && y == 3 && !broken) {
						state = lying(p.wood.beam, across ? Direction.Axis.Z : Direction.Axis.X);
					} else if (w == 0 && y == 1 && Shapes.chance(i, fixed, 9) > 0.18) {
						state = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, across ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH);
					} else if (y == 3 && Shapes.chance(x, 2, z) < 0.12) {
						state = Blocks.COBWEB.defaultBlockState();
					}
					p.set(x, DEEP + y, z, state);
				}
			}
			if (Math.floorMod(i, 8) == 4) {
				p.set(across ? i : fixed, DEEP + 3, across ? fixed : i, hanging(Blocks.LANTERN));
			}
		}
		// The end of a gallery: a rock face with a rich vein, or fallen stones
		if (across) {
			int end = Math.abs(from) > Math.abs(to) ? from : to;
			for (int y = 1; y <= 3; y++) {
				for (int w = -1; w <= 1; w++) {
					p.set(end, DEEP + y, fixed + w, Shapes.hash(end, y, w) % 3 == 0 ? (end > 0 ? Blocks.GOLD_ORE : Blocks.IRON_ORE) : Blocks.STONE);
				}
			}
			int step = end > 0 ? -1 : 1;
			p.set(end + step, DEEP + 1, fixed + 1, Blocks.COBBLESTONE);
			p.set(end + step, DEEP + 1, fixed - 1, end > 0 ? barrel(Direction.UP) : Blocks.COBBLESTONE.defaultBlockState());
		}
	}

	/** Stairs down to the shaft, and above them four slanted legs with a wheel. */
	private static void headframe(PlacePlan p) {
		// The entrance stands in the middle of the leveled ground, stairs lead down to the shaft in the north.
		for (int i = 0; i <= 13; i++) {
			for (int x = -2; x <= 2; x++) {
				for (int y = 0; y <= 4; y++) {
					int py = -i + y;
					int pz = -i;
					if (Math.abs(x) == 2 || y == 0) {
						if (py <= 0) {
							p.set(x, py, pz, y == 0 && Math.abs(x) < 2 ? stairs(Blocks.COBBLESTONE_STAIRS, Direction.SOUTH) : PlacePlan.STONE.at(x, py, pz));
						}
						if (y == 0) {
							p.set(x, py - 1, pz, Blocks.COBBLESTONE);
						}
					} else if (py <= 0 || pz > -4) {
						p.set(x, py, pz, Blocks.AIR);
					}
				}
				if (i > 4 && -i + 5 <= 0) {
					p.set(x, -i + 5, -i, x == 0 || i % 4 != 0 ? PlacePlan.STONE.at(x, i, 3) : p.wood.beam.defaultBlockState());
				}
			}
			if (i % 5 == 3) {
				p.set(1, -i + 3, -i, i > 4 ? facing(Blocks.WALL_TORCH, Direction.WEST) : Blocks.AIR.defaultBlockState());
			}
		}
		// The landing in front of the shaft, with a hole for the ladder
		p.fill(-1, -13, -16, 1, -13, -14, p.wood.planks);
		p.set(-1, -13, -16, ladder(Direction.EAST));
		p.set(1, -9, -15, PlacePlan.hanging(Blocks.LANTERN));
		// The winding tower
		for (int s = -1; s <= 1; s += 2) {
			for (int y = 1; y <= 7; y++) {
				p.set(s * 3, y, 1 - y / 3, p.wood.log);
				p.set(s * 3, y, -5 + y / 3, p.wood.log);
			}
			p.fill(s * 3, 8, -4, s * 3, 8, 0, lying(p.wood.beam, Direction.Axis.Z));
			p.fill(s * 3, 4, -3, s * 3, 4, -1, lying(p.wood.beam, Direction.Axis.Z));
		}
		p.fill(-3, 8, -2, 3, 8, -2, lying(p.wood.log, Direction.Axis.X));
		p.fill(-2, 8, 0, 2, 8, 0, lying(p.wood.beam, Direction.Axis.X));
		p.fill(-2, 8, -4, 2, 8, -4, lying(p.wood.beam, Direction.Axis.X));
		for (int y = -2; y <= 2; y++) {
			for (int z = -2; z <= 2; z++) {
				double r = Math.hypot(y, z);
				if (r > 1.6 && r < 2.6) {
					p.set(0, 8 + y, -2 + z, Blocks.IRON_BLOCK);
				}
			}
		}
		p.fill(0, 3, -2, 0, 5, -2, Blocks.IRON_CHAIN);
		p.set(0, 2, -2, hanging(Blocks.LANTERN));
		// Ore that nobody has carried away
		p.set(4, 1, 3, Blocks.RAW_IRON_BLOCK);
		p.set(5, 1, 2, Blocks.COBBLESTONE);
		p.set(4, 1, 2, Blocks.RAW_COPPER_BLOCK);
		p.set(4, 2, 2, Blocks.COBBLESTONE);
		p.set(-4, 1, 2, barrel(Direction.UP));
		p.set(-5, 1, 2, barrel(Direction.NORTH));
		p.fill(-2, 1, 5, -2, 1, 5, p.wood.fence);
		p.set(-2, 2, 5, Blocks.LANTERN);
	}

	// ---- Smuggler's Den ----
	private static final int CELLAR = -12;

	/** A shed that nobody looks at twice. Below its barrels a ladder goes down to a vaulted market. */
	static void den(PlacePlan p) {
		Paint wall = Shapes.stains(2.5, Blocks.MUD_BRICKS, Blocks.BRICKS, Blocks.MUD_BRICKS, Blocks.PACKED_MUD);
		Paint floor = Shapes.blend(Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.PACKED_MUD);
		p.clear(4.5, Shapes.stains(2, Blocks.COARSE_DIRT, Blocks.GRAVEL, Blocks.DIRT_PATH));
		// The cellar: a barrel vault from west to east
		for (int x = -10; x <= 10; x++) {
			for (int z = -6; z <= 8; z++) {
				int from = z - 1;
				double r = Math.hypot(from * 0.92, 0);
				int ceiling = (int) Math.round(5.6 - from * from / 14.0);
				boolean edge = Math.abs(x) == 10 || z == -6 || z == 8;
				for (int y = -2; y <= 7; y++) {
					if (y <= 0) {
						p.set(x, CELLAR + y, z, y == 0 && !edge ? floor.at(x, y, z) : wall.at(x, y, z));
					} else if (edge || y > ceiling) {
						p.set(x, CELLAR + y, z, y > ceiling + 1 ? Blocks.MUD_BRICKS.defaultBlockState() : wall.at(x, y, z));
					} else {
						p.set(x, CELLAR + y, z, Blocks.AIR);
					}
				}
				if (Math.floorMod(x, 5) == 0 && !edge && r < 8) {
					p.set(x, CELLAR + ceiling, z, Blocks.STRIPPED_DARK_OAK_LOG);
					if (z == -5 || z == 7) {
						p.fill(x, CELLAR + 1, z, x, CELLAR + ceiling, z, Blocks.STRIPPED_DARK_OAK_LOG);
					}
				}
			}
		}
		// The way down
		for (int y = CELLAR + 1; y <= 0; y++) {
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) {
					if (y > CELLAR + 6 && (x != 0 || z != 0)) {
						p.set(x, y, z, wall.at(x, y, z));
					}
				}
			}
			p.set(0, y, 0, ladder(Direction.NORTH));
			p.set(0, y, 1, Blocks.DARK_OAK_LOG);
		}
		p.set(0, 0, 0, Blocks.DARK_OAK_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.HALF, Half.TOP).setValue(TrapDoorBlock.FACING, Direction.NORTH));
		market(p);
		shed(p);
		// Behind bars: what the smuggler only shows to customers
		p.fill(6, CELLAR + 1, -5, 6, CELLAR + 5, 7, (x, y, z) -> p.seen(x, y, z) == null || !p.seen(x, y, z).isAir() ? null : z == 1 ? Blocks.AIR.defaultBlockState() : Blocks.IRON_BARS.defaultBlockState());
		p.fill(6, CELLAR + 3, 1, 6, CELLAR + 5, 1, Blocks.IRON_BARS);
		p.lastChest(9, CELLAR + 1, 1, Direction.WEST);
		p.set(9, CELLAR + 1, 3, Blocks.RAW_GOLD_BLOCK);
		p.set(9, CELLAR + 1, 4, barrel(Direction.WEST));
		p.set(9, CELLAR + 2, 4, barrel(Direction.UP));
		p.set(9, CELLAR + 1, -1, barrel(Direction.WEST));
		p.set(9, CELLAR + 1, -2, Blocks.DECORATED_POT);
		p.set(8, CELLAR + 1, -4, facing(PlaceBlocks.treasure(PlaceKind.SMUGGLERS_DEN), Direction.WEST));
		p.fill(7, CELLAR + 1, 0, 8, CELLAR + 1, 2, Blocks.PURPLE_CARPET);
	}

	private static void market(PlacePlan p) {
		// The counter with its awning
		for (int z = -2; z <= 4; z++) {
			p.set(3, CELLAR + 1, z, z == -2 || z == 4 ? Blocks.DARK_OAK_LOG.defaultBlockState() : stairs(Blocks.DARK_OAK_STAIRS, Direction.WEST, Half.TOP));
			p.set(3, CELLAR + 4, z, (z & 1) == 0 ? Blocks.PURPLE_WOOL : Blocks.YELLOW_WOOL);
			p.set(2, CELLAR + 4, z, (z & 1) == 0 ? Blocks.PURPLE_CARPET : Blocks.YELLOW_CARPET);
			p.set(2, CELLAR + 4, z, Blocks.AIR);
		}
		p.fill(3, CELLAR + 2, -2, 3, CELLAR + 3, -2, Blocks.DARK_OAK_FENCE);
		p.fill(3, CELLAR + 2, 4, 3, CELLAR + 3, 4, Blocks.DARK_OAK_FENCE);
		p.set(3, CELLAR + 2, 0, Blocks.YELLOW_CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
		p.set(3, CELLAR + 2, 3, Blocks.DECORATED_POT);
		p.mark("smuggler", 4, CELLAR + 1, 1);
		// Goods, hammocks and lamps
		p.crates(-9, CELLAR + 1, 5);
		p.set(-9, CELLAR + 1, 7, barrel(Direction.UP));
		p.set(-8, CELLAR + 1, 6, barrel(Direction.EAST));
		p.crates(-4, CELLAR + 1, -5);
		p.set(1, CELLAR + 1, -5, barrel(Direction.UP));
		p.set(1, CELLAR + 2, -5, Blocks.LANTERN);
		for (int[] bed : new int[][] {{-9, -4}, {-9, -1}}) {
			p.fill(bed[0], CELLAR + 2, bed[1], bed[0] + 2, CELLAR + 2, bed[1], top(Blocks.DARK_OAK_SLAB));
			p.fill(bed[0], CELLAR + 3, bed[1], bed[0] + 2, CELLAR + 3, bed[1], Blocks.RED_CARPET);
			p.set(bed[0], CELLAR + 3, bed[1], Blocks.WHITE_CARPET);
			p.set(bed[0] + 2, CELLAR + 1, bed[1], Blocks.DARK_OAK_FENCE);
		}
		p.fill(-4, CELLAR + 1, 3, -3, CELLAR + 1, 4, top(Blocks.DARK_OAK_SLAB));
		p.set(-4, CELLAR + 2, 3, Blocks.RED_CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
		p.set(-5, CELLAR + 1, 3, stairs(Blocks.DARK_OAK_STAIRS, Direction.WEST));
		p.set(-2, CELLAR + 1, 4, stairs(Blocks.DARK_OAK_STAIRS, Direction.EAST));
		p.fill(-6, CELLAR + 1, 0, -1, CELLAR + 1, 1, Blocks.PURPLE_CARPET);
		for (int[] lamp : new int[][] {{-5, 1}, {5, -3}, {-5, 5}, {5, 5}, {0, -3}}) {
			for (int y = 7; y > 2; y--) {
				BlockState there = p.seen(lamp[0], CELLAR + y, lamp[1]);
				if (there != null && there.isAir()) {
					p.set(lamp[0], CELLAR + y, lamp[1], hanging(Blocks.LANTERN));
					break;
				}
			}
		}
		p.set(-5, CELLAR + 3, 7, wallBanner(Blocks.PURPLE_WALL_BANNER, Direction.NORTH));
		p.set(0, CELLAR + 3, 7, wallBanner(Blocks.PURPLE_WALL_BANNER, Direction.NORTH));
	}

	private static void shed(PlacePlan p) {
		for (int x = -3; x <= 3; x++) {
			for (int z = -2; z <= 3; z++) {
				boolean edge = Math.abs(x) == 3 || z == -2 || z == 3;
				if (x != 0 || z != 0) {
					p.set(x, 0, z, p.wood.planks);
				}
				for (int y = 1; y <= 3; y++) {
					boolean corner = Math.abs(x) == 3 && (z == -2 || z == 3);
					if (corner) {
						p.set(x, y, z, p.wood.log);
					} else if (edge && Shapes.chance(x * 3, y, z * 5 + p.variant) > 0.16) {
						p.set(x, y, z, p.wood.planks);
					}
				}
			}
		}
		for (int z = -3; z <= 4; z++) {
			for (int i = 0; i <= 3; i++) {
				if (Shapes.chance(z, i, 21 + p.variant) > 0.1) {
					p.set(-4 + i, 3 + i, z, stairs(p.wood.stairs, Direction.EAST));
					p.set(4 - i, 3 + i, z, stairs(p.wood.stairs, Direction.WEST));
				}
				if (z == -2 || z == 3) {
					p.fill(-3 + i, 3 + i, z, 3 - i, 3 + i, z, p.wood.planks);
				}
			}
			p.set(0, 7, z, p.wood.slab);
		}
		p.fill(0, 1, -2, 0, 2, -2, Blocks.AIR);
		p.set(-2, 1, 1, barrel(Direction.UP));
		p.set(-2, 1, 2, barrel(Direction.EAST));
		p.set(-2, 2, 2, barrel(Direction.UP));
		p.set(2, 1, 2, Blocks.HAY_BLOCK);
		p.set(2, 1, 1, Blocks.COBWEB);
		p.set(1, 1, 0, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, true));
		// A net to dry and a small boat house look
		p.set(-4, 1, 0, p.wood.fence);
		p.set(-4, 2, 0, Blocks.COBWEB);
		p.set(4, 1, -1, barrel(Direction.UP));
	}
}
