package io.github.crystalbound.cult;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * The fortress of the cult: walls with towers and a gate in the north, a yard, two halls and the ritual hall in the south.
 * Every way is at least 3 wide and 4 high, because of the Brutes.
 */
final class FortressPlan extends CampPlan {
	static final int HEIGHT = 40;
	/** The middle of the outer walls. */
	private static final int WALL = 29;
	private static final int WALL_TOP = 9;
	private static final int TOWER_TOP = 17;

	private static final Paint WALLS = Shapes.speck(Shapes.blend(Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_BRICKS), Blocks.CRACKED_DEEPSLATE_BRICKS, 9);
	private static final Paint FLOOR = Shapes.blend(Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE);
	private static final Paint YARD = Shapes.stains(4, Blocks.COBBLED_DEEPSLATE, Blocks.GRAVEL, Blocks.TUFF, Blocks.COBBLED_DEEPSLATE);
	private static final Paint ROOF = Shapes.blend(Blocks.BLUE_TERRACOTTA, Blocks.BLUE_TERRACOTTA, Blocks.BLUE_CONCRETE);
	private static final Paint NIGHT = Shapes.speck(Shapes.blend(Blocks.LAPIS_BLOCK, Blocks.SCULK, Blocks.BLUE_TERRACOTTA, Blocks.BLUE_CONCRETE), Blocks.SEA_LANTERN, 11);

	FortressPlan(Wood wood, int variant) {
		super(CampKind.FORTRESS, wood, variant, HEIGHT);
	}

	void build() {
		at(0, 0, Rotation.NONE);
		ground(kind.reach);
		fill(-WALL, 0, -WALL, WALL, 0, WALL, YARD);
		for (int side = 0; side < 4; side++) {
			at(0, 0, Rotation.values()[side]);
			wall(side == 0);
		}
		at(0, 0, Rotation.NONE);
		gate();
		for (int sx = -1; sx <= 1; sx += 2) {
			for (int sz = -1; sz <= 1; sz += 2) {
				at(sx * WALL, sz * WALL, Rotation.NONE);
				tower(5, TOWER_TOP);
				at(0, 0, Rotation.NONE);
				archer(sx * WALL, TOWER_TOP + 1, sz * WALL);
			}
		}
		at(-21, 0, Rotation.CLOCKWISE_90);
		hall(true);
		at(21, 0, Rotation.COUNTERCLOCKWISE_90);
		hall(false);
		at(0, 13, Rotation.NONE);
		ritual();
		at(0, 0, Rotation.NONE);
		yard();
		people();
		join();
	}

	/** One of the four sides, looking north: a wall with a walk behind the battlements. */
	private void wall(boolean gate) {
		for (int x = -WALL + 4; x <= WALL - 4; x++) {
			for (int y = 0; y <= WALL_TOP - 1; y++) {
				for (int z = -WALL - 1; z <= -WALL + 1; z++) {
					set(x, y, z, WALLS.at(x, y, z));
				}
			}
			// A band of gold, and buttresses every few blocks
			set(x, WALL_TOP - 1, -WALL - 1, GOLD);
			if (Math.floorMod(x, 6) == 0) {
				fill(x, 0, -WALL - 2, x, 5, -WALL - 2, Blocks.POLISHED_DEEPSLATE);
				set(x, 6, -WALL - 2, stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.SOUTH, Half.BOTTOM));
			} else if (Math.floorMod(x, 6) == 3 && !(gate && Math.abs(x) < 8)) {
				banner(x, 6, -WALL - 2, Direction.NORTH);
			}
			set(x, WALL_TOP, -WALL - 1, WALLS.at(x, WALL_TOP, 0));
			if (Math.floorMod(x, 3) != 0) {
				set(x, WALL_TOP + 1, -WALL - 1, Blocks.DEEPSLATE_BRICK_SLAB);
			}
			for (int z = -WALL; z <= -WALL + 1; z++) {
				set(x, WALL_TOP - 1, z, wood.planks);
			}
			set(x, WALL_TOP - 1, -WALL + 2, wood.planks);
			set(x, WALL_TOP - 2, -WALL + 2, stairs(wood.stairs, Direction.NORTH, Half.TOP));
		}
	}

	/** Round, with a pointed roof of blue tiles. */
	private void tower(int radius, int top) {
		for (int x = -radius - 1; x <= radius + 1; x++) {
			for (int z = -radius - 1; z <= radius + 1; z++) {
				double r = Math.hypot(x, z);
				if (r <= radius + 0.4) {
					boolean shell = r > radius - 1.2;
					for (int y = 0; y <= top; y++) {
						set(x, y, z, shell || y == 0 || y == top ? y == WALL_TOP + 2 && shell ? GOLD.defaultBlockState() : WALLS.at(x + 40, y, z) : Blocks.AIR.defaultBlockState());
					}
					for (int y = top + 1; y <= top + 4; y++) {
						set(x, y, z, Blocks.AIR);
					}
					if (shell) {
						set(x, top + 1, z, Math.floorMod(x + z, 2) == 0 ? WALLS.at(x, top, z) : Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState());
					}
				} else if (r <= radius + 1.3) {
					// A crown that stands out
					set(x, top, z, GOLD);
					set(x, top - 1, z, stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.getApproximateNearest(-x, 0, -z), Half.TOP));
				}
			}
		}
		for (int[] post : new int[][] {{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
			fill(post[0], top + 1, post[1], post[0], top + 4, post[1], wood.beam);
		}
		for (int y = 0; y <= 10; y++) {
			double r = (radius + 1.4) * (1 - y / 10.5);
			for (int x = -radius - 1; x <= radius + 1; x++) {
				for (int z = -radius - 1; z <= radius + 1; z++) {
					double at = Math.hypot(x, z);
					if (at <= r && at > r - 1.7) {
						set(x, top + 5 + y, z, y == 0 && at > r - 0.9 ? GOLD.defaultBlockState() : ROOF.at(x, y, z));
					}
				}
			}
		}
		set(0, top + 16, 0, GOLD);
		set(0, top + 17, 0, Blocks.SEA_LANTERN);
		set(0, top + 4, 0, wood.beam);
		set(1, top + 4, 0, wood.beam);
		set(-1, top + 4, 0, wood.beam);
		set(2, top + 4, 0, wood.beam);
		set(-2, top + 4, 0, wood.beam);
		set(0, top + 3, 0, hanging());
	}

	/** Two towers with an arch, 5 wide and 6 high. */
	private void gate() {
		for (int s = -1; s <= 1; s += 2) {
			at(s * 7, -WALL, Rotation.NONE);
			tower(3, TOWER_TOP - 4);
			at(0, 0, Rotation.NONE);
			banner(s * 7, 9, -WALL - 4, Direction.NORTH);
			banner(s * 7, 6, -WALL - 4, Direction.NORTH);
			set(s * 7, 3, -WALL - 4, Blocks.SOUL_LANTERN.defaultBlockState());
			set(s * 7, 2, -WALL - 4, Blocks.POLISHED_DEEPSLATE);
			set(s * 7, 1, -WALL - 4, Blocks.POLISHED_DEEPSLATE);
		}
		fill(-3, 1, -WALL - 2, 3, 12, -WALL + 2, WALLS);
		for (int z = -WALL - 2; z <= -WALL + 2; z++) {
			fill(-2, 1, z, 2, 6, z, Blocks.AIR);
			set(-2, 6, z, stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.WEST, Half.TOP));
			set(2, 6, z, stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.EAST, Half.TOP));
			fill(-2, 0, z, 2, 0, z, FLOOR);
		}
		fill(-3, 7, -WALL - 2, 3, 7, -WALL - 2, GOLD);
		// The sky above the way in
		fill(-2, 8, -WALL - 2, 2, 11, -WALL - 2, NIGHT);
		fill(-3, 12, -WALL - 2, 3, 12, -WALL - 2, GOLD);
		for (int x = -3; x <= 3; x += 2) {
			set(x, 13, -WALL - 2, WALLS.at(x, 13, 0));
			set(x, 13, -WALL + 2, WALLS.at(x, 13, 1));
		}
		set(0, 6, -WALL, hanging());
		// The walk goes on through the towers of the gate.
		for (int s = -1; s <= 1; s += 2) {
			for (int x = 4; x <= 10; x++) {
				fill(s * x, WALL_TOP, -WALL, s * x, WALL_TOP + 2, -WALL + 1, Blocks.AIR);
				fill(s * x, WALL_TOP - 1, -WALL, s * x, WALL_TOP - 1, -WALL + 1, wood.planks);
			}
			for (int x = 1; x <= 9; x++) {
				// Up to the walk, along the wall
				for (int z = -WALL + 3; z <= -WALL + 5; z++) {
					fill(s * (11 + x), 1, z, s * (11 + x), 9 - x, z, x == 9 ? Blocks.AIR : Blocks.DEEPSLATE_BRICKS);
					set(s * (11 + x), 9 - x, z, x == 9 ? Blocks.AIR.defaultBlockState() : stairs(Blocks.DEEPSLATE_BRICK_STAIRS, s < 0 ? Direction.EAST : Direction.WEST, Half.BOTTOM));
				}
			}
			for (int z = -WALL + 3; z <= -WALL + 5; z++) {
				set(s * 11, WALL_TOP - 1, z, wood.planks);
				set(s * 10, WALL_TOP - 1, z, wood.planks);
			}
		}
	}

	/** A long house whose door looks to the yard. One is for sleeping, the other one for eating. */
	private void hall(boolean beds) {
		int wide = 12;
		int deep = 5;
		for (int x = -wide; x <= wide; x++) {
			for (int z = -deep; z <= deep; z++) {
				boolean edge = Math.abs(x) == wide || Math.abs(z) == deep;
				boolean post = Math.abs(z) == deep && Math.floorMod(x, 6) == 0 || Math.abs(x) == wide && Math.abs(z) == deep;
				set(x, 0, z, edge ? WALLS.at(x, 0, z) : wood.planks.defaultBlockState());
				for (int y = 1; y <= 6; y++) {
					set(x, y, z, post ? wood.log.defaultBlockState() : edge ? y == 6 ? GOLD.defaultBlockState() : WALLS.at(x, y, z) : Blocks.AIR.defaultBlockState());
				}
				if (Math.abs(z) == deep && Math.floorMod(x, 6) == 3) {
					set(x, 3, z, Blocks.BLUE_STAINED_GLASS);
					set(x, 4, z, Blocks.BLUE_STAINED_GLASS);
				}
			}
			for (int step = 0; step <= deep + 1; step++) {
				int z = deep + 1 - step;
				BlockState tile = ROOF.at(x, 7 + step, step);
				boolean gable = Math.abs(x) == wide;
				set(x, 7 + step, z, gable ? GOLD.defaultBlockState() : tile);
				set(x, 7 + step, -z, gable ? GOLD.defaultBlockState() : tile);
				for (int inner = -z + 1; inner < z; inner++) {
					set(x, 7 + step, inner, gable ? WALLS.at(x, step, inner) : Blocks.AIR.defaultBlockState());
				}
			}
		}
		// The door looks north in the plan of the hall.
		fill(-1, 1, -deep, 1, 4, -deep, Blocks.AIR);
		set(-2, 4, -deep - 1, Blocks.AIR);
		banner(-3, 5, -deep - 1, Direction.NORTH);
		banner(3, 5, -deep - 1, Direction.NORTH);
		for (int x = -9; x <= 9; x += 6) {
			fill(x, 7, -deep + 1, x, 7, deep - 1, lying(wood.beam, Direction.Axis.Z));
			set(x, 6, 0, hanging());
		}
		if (beds) {
			for (int x = -11; x <= 11; x += 2) {
				if (Math.abs(x) > 2) {
					set(x, 1, deep - 1, Blocks.BLUE_WOOL);
					set(x, 1, deep - 2, Blocks.BLUE_CARPET);
				}
			}
			chest(-wide + 1, 1, 0, Direction.EAST);
			chest(wide - 1, 1, 0, Direction.WEST);
		} else {
			for (int x = -9; x <= 9; x++) {
				if (Math.abs(x) > 2) {
					set(x, 1, 1, stairs(wood.stairs, Direction.NORTH, Half.TOP));
					set(x, 1, 3, stairs(wood.stairs, Direction.SOUTH, Half.BOTTOM));
					if (Math.floorMod(x, 3) == 0) {
						set(x, 2, 1, candles(Blocks.WHITE_CANDLE, 2));
					}
				}
			}
			fill(-wide + 1, 1, -2, -wide + 1, 4, 2, Blocks.BOOKSHELF);
			set(wide - 1, 1, 0, Blocks.SMOKER);
			set(wide - 1, 1, 1, Blocks.BARREL);
			set(wide - 1, 1, -1, Blocks.BARREL);
			chest(-wide + 2, 1, 3, Direction.EAST);
		}
	}

	/** The highest building: a nave with columns, a circle in its floor and an altar below a window full of stars. */
	private void ritual() {
		int wide = 12;
		int front = -10;
		int back = 11;
		int top = 13;
		for (int x = -wide; x <= wide; x++) {
			for (int z = front; z <= back; z++) {
				boolean edge = Math.abs(x) == wide || z == front || z == back;
				set(x, 0, z, edge ? WALLS.at(x, 0, z) : FLOOR.at(x, 0, z));
				for (int y = 1; y <= top; y++) {
					set(x, y, z, edge ? y == top || y == 7 ? GOLD.defaultBlockState() : WALLS.at(x, y, z) : Blocks.AIR.defaultBlockState());
				}
				// Tall windows on both sides
				if (Math.abs(x) == wide && Math.floorMod(z, 5) == 0 && z > front + 1 && z < back - 1) {
					for (int y = 3; y <= 11; y++) {
						set(x, y, z, y == 7 ? GOLD : Blocks.BLUE_STAINED_GLASS);
					}
				}
			}
		}
		for (int z = front - 1; z <= back + 1; z++) {
			boolean gable = z == front - 1 || z == back + 1;
			for (int step = 0; step <= wide + 1; step++) {
				int x = wide + 1 - step;
				int y = top + 1 + step;
				set(x, y, z, gable ? GOLD.defaultBlockState() : ROOF.at(x, y, z));
				set(-x, y, z, gable ? GOLD.defaultBlockState() : ROOF.at(-x, y, z));
				if (!gable) {
					for (int inner = -x + 1; inner < x; inner++) {
						set(inner, y, z, z == front || z == back ? WALLS.at(inner, y, z) : Blocks.AIR.defaultBlockState());
					}
				}
			}
		}
		// Two steps, then the door: 5 wide and 7 high
		fill(-2, 1, front, 2, 7, front, Blocks.AIR);
		set(-2, 7, front, stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.WEST, Half.TOP));
		set(2, 7, front, stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.EAST, Half.TOP));
		for (int s = -1; s <= 1; s += 2) {
			fill(s * 3, 1, front - 1, s * 3, 8, front - 1, Blocks.POLISHED_DEEPSLATE);
			set(s * 3, 9, front - 1, GOLD);
			banner(s * 6, 9, front - 1, Direction.NORTH);
			banner(s * 9, 9, front - 1, Direction.NORTH);
			set(s * 4, 1, front - 1, Blocks.SOUL_LANTERN);
		}
		round(0, 14, front, 5);
		round(0, 9, back, 4);
		// Columns
		for (int z = front + 4; z <= back - 4; z += 5) {
			for (int s = -1; s <= 1; s += 2) {
				fill(s * 7, 1, z, s * 7, top, z, Blocks.POLISHED_DEEPSLATE);
				set(s * 7, 1, z, Blocks.CHISELED_DEEPSLATE);
				set(s * 7, 5, z, GOLD);
				set(s * 7, top, z, GOLD);
				banner(s * 6, 9, z, s < 0 ? Direction.EAST : Direction.WEST);
				for (int x = 0; x < 7; x++) {
					set(s * x, top + 1, z, lying(wood.beam, Direction.Axis.X));
				}
				set(s * 4, top, z, hanging());
			}
		}
		// The circle of the ritual
		for (int x = -5; x <= 5; x++) {
			for (int z = -5; z <= 5; z++) {
				double r = Math.hypot(x, z);
				if (r <= 5.3) {
					boolean star = (x == 0 || z == 0 || Math.abs(x) == Math.abs(z)) && r > 1.5;
					set(x, 0, z, r > 4.4 ? GOLD.defaultBlockState() : star ? Blocks.CALCITE.defaultBlockState() : NIGHT.at(x, 0, z));
				}
			}
		}
		for (int i = 0; i < 8; i++) {
			double angle = Math.PI / 4 * i + Math.PI / 8;
			set((int) Math.rint(Math.cos(angle) * 5.6), 1, (int) Math.rint(Math.sin(angle) * 5.6), candles(i % 2 == 0 ? Blocks.BLUE_CANDLE : Blocks.WHITE_CANDLE, 4));
		}
		// The altar
		fill(-4, 1, back - 3, 4, 1, back - 1, FLOOR);
		for (int x = -4; x <= 4; x++) {
			set(x, 1, back - 4, stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.SOUTH, Half.BOTTOM));
		}
		fill(-1, 2, back - 2, 1, 2, back - 2, GOLD);
		set(0, 3, back - 2, Blocks.SEA_LANTERN);
		set(-1, 3, back - 2, candles(Blocks.WHITE_CANDLE, 4));
		set(1, 3, back - 2, candles(Blocks.WHITE_CANDLE, 4));
		chest(-3, 2, back - 1, Direction.NORTH);
		chest(3, 2, back - 1, Direction.NORTH);
	}

	/** A round window with the night in it, in a wall that looks north. */
	private void round(int x, int y, int z, int radius) {
		for (int i = -radius; i <= radius; i++) {
			for (int j = -radius; j <= radius; j++) {
				double r = Math.hypot(i, j);
				if (r <= radius + 0.3) {
					set(x + i, y + j, z, r > radius - 0.8 ? GOLD.defaultBlockState() : NIGHT.at(i, j, 3));
				}
			}
		}
	}

	private void yard() {
		// A way from the gate to the ritual hall
		for (int z = -WALL + 3; z <= 1; z++) {
			for (int x = -3; x <= 3; x++) {
				set(x, 0, z, Math.abs(x) == 3 ? GOLD.defaultBlockState() : FLOOR.at(x, 0, z));
			}
		}
		for (int z = -20; z <= -2; z += 6) {
			for (int s = -1; s <= 1; s += 2) {
				fill(s * 5, 1, z, s * 5, 2, z, Blocks.POLISHED_DEEPSLATE);
				set(s * 5, 3, z, Blocks.SOUL_CAMPFIRE);
			}
		}
		for (int s = -1; s <= 1; s += 2) {
			dummy(s * 10, -15);
			dummy(s * 13, -16);
			crates(s * 9, -21);
			pole(s * 9, -9, 7);
		}
		at(-20, -19, Rotation.CLOCKWISE_90);
		tent(2, false);
		at(20, -19, Rotation.COUNTERCLOCKWISE_90);
		tent(2, false);
		at(-20, 20, Rotation.CLOCKWISE_90);
		tent(3, true);
		at(20, 20, Rotation.COUNTERCLOCKWISE_90);
		altar(false);
		at(0, 0, Rotation.NONE);
	}

	/** 31 to 34. */
	private void people() {
		brute(-4, -23);
		brute(4, -23);
		brute(-5, 0);
		brute(5, 0);
		for (int s = -1; s <= 1; s += 2) {
			archer(s * 15, WALL_TOP, -WALL);
			archer(s * 18, 1, 11);
			archer(s * 8, 1, -12);
			cultist(s * 2, -18);
			cultist(s * 11, -13);
			cultist(s * 6, -6);
			cultist(s * 20, -6);
			cultist(s * 20, 5);
			cultist(s * 4, 9);
			cultist(s * 4, 17);
			cultist(s * 9, 13);
		}
		person(0, 1, 20, ModEntities.CULT_BRUTE, Cultist.Rank.MASTER);
		for (int i = 0; i < variant; i++) {
			cultist(-14 + i * 14, -8);
		}
	}

	private void brute(int x, int z) {
		person(x, 1, z, ModEntities.CULT_BRUTE, Cultist.Rank.MEMBER);
	}
}
