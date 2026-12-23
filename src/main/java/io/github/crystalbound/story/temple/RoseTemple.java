package io.github.crystalbound.story.temple;

import static net.minecraft.world.level.block.Blocks.*;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Curve;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.world.level.block.state.BlockState;

/** Rosmarrow: a cathedral with two spires. A rose of glass shines between them, and thorns climb up the stones. */
final class RoseTemple implements TempleDesign {
	private static final Paint ROSE = Shapes.blend(RED_NETHER_BRICKS, NETHER_WART_BLOCK);
	private static final Paint THORN = Shapes.blend(DARK_OAK_WOOD, STRIPPED_DARK_OAK_WOOD);
	private static final Paint GLASS = Shapes.blend(RED_STAINED_GLASS, PINK_STAINED_GLASS, MAGENTA_STAINED_GLASS);
	private static final Paint RED = Shapes.blend(RED_NETHER_BRICKS, NETHER_BRICKS);
	/** Half the width between the pillars, and of the aisles beside them. */
	private static final int NAVE = 7;
	private static final int AISLE = 11;
	private static final int BACK = 10;
	private static final int WALL = 21;
	private static final int[] PILLARS = {-5, 2, 9};

	@Override
	public void build(TemplePlan plan, TemplePalette look) {
		Forms f = new Forms(plan);
		Paint stone = look.stone();
		Paint gold = TemplePlan.only(TemplePalette.GOLD);
		f.ground(stone);
		f.box(-14, 1, -13, 14, 1, 13, stone);
		plan.ring(-15, -14, 15, 14, 1, look.edge(), false);
		f.box(-13, 2, -12, 13, 2, 13, stone);
		// Aisles
		f.box(-AISLE, 3, -9, AISLE, 10, BACK, stone);
		for (int side : new int[] {-1, 1}) {
			for (int i = 0; i <= 4; i++) {
				f.box(side * (AISLE - i + 1), 10 + i, -9, side * (AISLE - i + 1), 10 + i, BACK, (x, y, z) -> Forms.stairs(look.edge(), x < 0 ? net.minecraft.core.Direction.EAST : net.minecraft.core.Direction.WEST, false));
				f.box(side * (AISLE - i), 10 + i, -9, side * (NAVE + 1), 10 + i, BACK, RED);
			}
		}
		// Nave
		f.box(-NAVE - 1, 3, -9, NAVE + 1, WALL, BACK, stone);
		for (int i = 0; i <= NAVE + 2; i++) {
			int y = WALL + 1 + i + i / 4;
			int x = NAVE + 2 - i;
			for (int side : new int[] {-1, 1}) {
				f.box(side * x, y - 1, -10, side * x, y + (i % 4 == 3 ? 1 : 0), BACK + 1, RED);
			}
			f.box(-x, y - 1, -9, x, y, BACK, (px, py, pz) -> Math.abs(px) == x ? null : pz == -9 || pz == BACK || Math.abs(px) == x - 1 ? stone.at(px, py, pz) : TemplePlan.AIR);
			if (i == NAVE + 2) {
				for (int z = -9; z <= BACK; z += 2) {
					f.set(0, y + 2, z, TemplePalette.GOLD);
				}
				f.box(0, y + 1, -10, 0, y + 1, BACK + 1, gold);
			}
		}
		f.box(-NAVE - 2, WALL, -9, NAVE + 2, WALL, BACK, (x, y, z) -> Math.abs(x) == NAVE + 2 ? TemplePalette.GOLD.defaultBlockState() : null);
		// Rounded end of the choir
		f.oval(0, BACK, 0.8, 3, 17, y -> 5.6, 99, stone);
		for (int i = 0; i < 6; i++) {
			double r = 6.4 - i * 1.2;
			f.oval(0, BACK, 0.8, 18 + i, 18 + i, y -> r, 99, RED);
		}
		inside(f, look);
		buttresses(f, look);
		towers(f, look);
		front(f, look);
		thorns(f, look);
		f.entry(3, -10, look.edge(), look.floor());
		f.clear();
		plan.beam = WALL - 4;
	}

	/** Pointed, like all windows and doors here: how wide an opening is at a height above its foot. */
	private static boolean pointed(double x, double y, double wide, double straight, double high) {
		if (y <= straight) {
			return Math.abs(x) <= wide;
		}
		double t = (y - straight) / (high - straight);
		return t <= 1 && Math.abs(x) <= wide * Math.sqrt(1 - t * t * (0.55 + 0.45 * t));
	}

	private static void inside(Forms f, TemplePalette look) {
		Paint wall = look.inner();
		// Air, with a pointed vault above the nave and flat aisles
		for (int z = -8; z <= BACK - 1; z++) {
			for (int x = -AISLE + 1; x < AISLE; x++) {
				for (int y = 3; y <= WALL + 2; y++) {
					boolean nave = pointed(x, y - 3, NAVE + 0.4, 11, WALL - 2);
					boolean aisle = Math.abs(x) > NAVE && y <= 9 && pointed(Math.abs(x) - 9, y - 3, 1.6, 4, 7);
					if (nave || aisle) {
						f.set(x, y, z, TemplePlan.AIR);
					} else if (y > 13 && Math.abs(x) < NAVE + 1) {
						f.set(x, y, z, wall.at(x, y, z));
					}
				}
			}
		}
		for (int side : new int[] {-1, 1}) {
			// Arcades between nave and aisles
			for (int z = -8; z < BACK; z++) {
				int from = z < 2 ? -5 : 2;
				double middle = from + 3.5;
				for (int y = 3; y <= 14; y++) {
					boolean open = z > -5 && pointed(z - middle, y - 3, 2.6, 4, 8);
					if (!open) {
						f.set(side * NAVE, y, z, y == 13 ? TemplePalette.GOLD.defaultBlockState() : wall.at(side, y, z));
					}
				}
			}
			for (int z : PILLARS) {
				f.box(side * (NAVE - 1), 3, z, side * (NAVE + 1), 3, z, look.plain());
				f.box(side * NAVE, 3, z, side * NAVE, 12, z, look.pillar());
				f.box(side * (NAVE - 1), 11, z, side * (NAVE - 1), 16, z, look.pillar());
				// Ribs of the vault
				for (int y = 14; y <= WALL + 1; y++) {
					for (int x = NAVE; x >= 0; x--) {
						if (pointed(x, y - 3, NAVE + 0.4, 11, WALL - 2) && !(pointed(x + 1, y - 3, NAVE + 0.4, 11, WALL - 2) && pointed(x, y - 2, NAVE + 0.4, 11, WALL - 2))) {
							f.set(side * x, y, z, look.plain());
						}
					}
				}
			}
			for (int middle : new int[] {-1, 6}) {
				// Windows above and below
				for (int z = middle - 2; z <= middle + 2; z++) {
					for (int y = 14; y <= 20; y++) {
						if (pointed(z - middle, y - 14, 2.1, 3, 6.2) && z < BACK - 1) {
							f.box(side * NAVE, y, z, side * (NAVE + 1), y, z, AIR);
							f.set(side * (NAVE + 1), y, z, z == middle ? look.plain().defaultBlockState() : GLASS.at(1, y, z));
						}
					}
					for (int y = 4; y <= 9; y++) {
						if (pointed(z - middle, y - 4, 1.4, 3, 5)) {
							f.set(side * AISLE, y, z, GLASS.at(2, y, z));
						}
					}
				}
				f.hang(side * 9, 9, middle, 7, LANTERN);
				f.set(side * 4, 11, middle, look.light());
				f.box(side * 4, 12, middle, side * 4, 17, middle, IRON_CHAIN);
			}
		}
		// The floor: a carpet, and a rose around the stairs
		for (int x = -AISLE + 1; x < AISLE; x++) {
			for (int z = -8; z < BACK; z++) {
				int k = z - TemplePlan.MIDDLE.getZ();
				double far = Math.hypot(x, k);
				double petal = Math.abs(Math.sin(Math.atan2(x, k) * 4));
				f.set(x, 2, z, far < 4.5 + petal * 2.2 ? RED_CONCRETE.defaultBlockState() : far < 5.5 + petal * 2.2 ? TemplePalette.GOLD.defaultBlockState()
						: Math.abs(x) <= 1 && z < 0 ? RED_WOOL.defaultBlockState() : Math.abs(x) == 2 && z < 0 ? TemplePalette.GOLD.defaultBlockState() : look.floor().at(x, 2, z));
			}
		}
		// The choir: three windows, and the last rose before them
		f.box(-4, 3, BACK, 4, 13, BACK, wall);
		f.oval(0, BACK - 1, 0.8, 3, 14, y -> y < 12 ? 4.6 : 4.6 - (y - 11), 99, (x, y, z) -> z >= BACK ? TemplePlan.AIR : null);
		f.oval(0, BACK, 0.8, 5, 12, y -> 5.6, 1.6, (x, y, z) -> z > BACK && Math.floorMod(x, 3) != 2 ? GLASS.at(x, y, 3) : null);
		f.box(-4, 2, BACK, 4, 2, BACK + 3, look.plain());
		f.tube(Shapes.bend(new Vec(0, 2, 10.5), new Vec(-1.5, 5, 10.5), new Vec(0, 8, 10.4)), t -> 0.6, 24, THORN);
		rose(f, look, new Vec(0, 9.3, 10), 2.7);
	}

	/** Petals around a light. */
	private static void rose(Forms f, TemplePalette look, Vec at, double size) {
		f.blob(at, size, (x, y, z) -> {
			double far = Math.sqrt(Math.pow(x - at.x(), 2) + Math.pow(y - at.y(), 2) + Math.pow(z - at.z(), 2));
			double turn = far * 1.1 - Math.atan2(x - at.x(), y - at.y()) / Math.PI;
			return far < size * 0.3 ? look.light().defaultBlockState() : Math.floorMod((int) Math.floor(turn), 2) == 0 ? RED_CONCRETE.defaultBlockState() : ROSE.at(x, y, z);
		});
	}

	private static void buttresses(Forms f, TemplePalette look) {
		for (int side : new int[] {-1, 1}) {
			for (int z : PILLARS) {
				f.box(side * 15, 0, z - 1, side * 16, 4, z + 1, look.stone());
				f.box(side * 14, 0, z, side * 17, 7, z, look.stone());
				f.box(side * 15, 5, z, side * 16, 15, z, look.stone());
				f.box(side * 15, 16, z, side * 16, 17, z, look.stone());
				f.box(side * 15, 18, z, side * 15, 20, z, look.pillar());
				f.set(side * 15, 21, z, look.light());
				f.tube(Shapes.bend(new Vec(side * 15, 13, z), new Vec(side * 12.5, 19.5, z), new Vec(side * 8.5, 19.5, z)), t -> 0.8, 40, look.stone());
				f.tube(Shapes.bend(new Vec(side * 15, 6, z), new Vec(side * 14, 11, z), new Vec(side * 11.5, 10, z)), t -> 0.7, 30, look.stone());
			}
		}
	}

	private static void towers(Forms f, TemplePalette look) {
		Paint stone = look.stone();
		for (int side : new int[] {-1, 1}) {
			int x = side * 11;
			f.box(x - 3, 2, -13, x + 3, 30, -7, (px, py, pz) -> {
				boolean corner = Math.abs(px - x) == 3 && Math.abs(pz + 10) == 3;
				return corner ? look.pillar().defaultBlockState() : py % 9 == 3 ? TemplePalette.GOLD.defaultBlockState() : stone.at(px, py, pz);
			});
			for (int dx = -1; dx <= 1; dx++) {
				for (int y = 0; y <= 6; y++) {
					if (!pointed(dx, y, 1, 4, 6.4)) {
						continue;
					}
					for (int foot : new int[] {5, 14, 23}) {
						for (int way = -1; way <= 1; way += 2) {
							BlockState pane = foot == 23 ? TemplePlan.AIR : dx == 0 && y > 0 && y < 5 ? look.light().defaultBlockState() : GLASS.at(dx, y, foot);
							f.set(x + dx, foot + y, -10 + 3 * way, pane);
							if (foot > 5) {
								f.set(x + 3 * way, foot + y, -10 + dx, pane);
							}
						}
					}
				}
			}
			// Bells hang behind the highest windows.
			f.box(x - 2, 22, -12, x + 2, 29, -8, AIR);
			f.box(x, 27, -10, x, 29, -10, IRON_CHAIN);
			f.round(x, -10, 24, 26, y -> 26.6 - y, 9, TemplePlan.only(TemplePalette.GOLD));
			f.box(x - 4, 31, -14, x + 4, 31, -6, stone);
			for (int dx = -4; dx <= 4; dx += 8) {
				for (int dz = -4; dz <= 4; dz += 8) {
					f.box(x + dx, 31, -10 + dz, x + dx, 34, -10 + dz, look.pillar());
					f.set(x + dx, 35, -10 + dz, look.light());
				}
			}
			f.round(x, -10, 32, 50, y -> 3.9 * (1 - (y - 32) / 20.0), 99, (px, py, pz) -> py % 6 == 1 ? TemplePalette.GOLD.defaultBlockState() : RED.at(px, py, pz));
			rose(f, look, new Vec(x, 50, -10), 1.5);
		}
	}

	private static void front(Forms f, TemplePalette look) {
		f.box(-7, 3, -11, 7, 22, -9, look.stone());
		// Three arches, each within the other
		for (int x = -7; x <= 7; x++) {
			for (int y = 0; y <= 11; y++) {
				for (int i = 0; i < 4; i++) {
					if (pointed(x, y, 5.4 - i * 1.2, 4, 10.4 - i * 1.5)) {
						f.set(x, 3 + y, -12 + i, TemplePlan.AIR);
						f.set(x, 3 + y, -11 + i, i == 3 ? look.inner().at(x, y, 0) : i == 1 ? TemplePalette.GOLD.defaultBlockState() : look.pillar().defaultBlockState());
					}
				}
			}
		}
		f.box(-1, 3, -13, 1, 6, -8, AIR);
		f.box(-1, 7, -9, 1, 7, -9, TemplePalette.GOLD);
		f.box(0, 8, -9, 0, 9, -9, look.light());
		// The gable
		for (int i = 0; i <= 9; i++) {
			f.box(-8 + i, 22 + i, -11, 8 - i, 22 + i, -10, (x, y, z) -> Math.abs(x) >= 7 - (y - 22) ? TemplePalette.GOLD.defaultBlockState() : look.stone().at(x, y, z));
		}
		rose(f, look, new Vec(0, 26, -11), 2.2);
		// The rose of glass: light between two panes
		for (int x = -6; x <= 6; x++) {
			for (int v = -6; v <= 6; v++) {
				double far = Math.hypot(x, v);
				double angle = Math.atan2(x, v);
				if (far > 6.2) {
					continue;
				}
				double petal = Math.abs(Math.sin(angle * 4));
				boolean frame = far > 5.2;
				boolean stone = !frame && far > 1.6 && Math.abs(far - 1.8 - petal * 2.6) < 0.45;
				for (int z = -11; z <= -9; z++) {
					int y = 17 + v;
					f.set(x, y, z, frame ? TemplePalette.GOLD.defaultBlockState() : z == -10 ? look.light().defaultBlockState() : stone ? look.plain().defaultBlockState()
							: (far < 1.6 ? PINK_STAINED_GLASS : far < 1.8 + petal * 2.6 ? RED_STAINED_GLASS : MAGENTA_STAINED_GLASS).defaultBlockState());
				}
				f.set(x, 17 + v, -8, TemplePlan.AIR);
			}
		}
	}

	private static void thorns(Forms f, TemplePalette look) {
		Paint outside = (x, y, z) -> f.empty(x, y, z) ? THORN.at(x, y, z) : null;
		for (int side : new int[] {-1, 1}) {
			Curve vine = t -> new Vec(side * 11 + Math.cos(t * 11 + side) * 4.6, t * 33, -10 + Math.sin(t * 11 + side) * 4.6);
			f.tube(vine, t -> 0.9 - t * 0.35, 260, outside);
			for (int i = 1; i < 9; i++) {
				Vec at = vine.at(i / 9.0 + 0.02);
				rose(f, look, at, 1.3 + i % 3 * 0.35);
			}
			for (int i = 0; i < 3; i++) {
				double z = -1.5 + i * 7;
				f.tube(Shapes.bend(new Vec(side * 13, 0, z), new Vec(side * 14, 15, z - 2), new Vec(side * 9, 15.5, z + 1)), t -> 0.7, 50, outside);
				rose(f, look, new Vec(side * 12.6, 8 + i, z - 0.5), 1.7);
			}
			// Hedges along the foot, and a sword of the defeated beside the way
			f.box(side * 12, 3, -5, side * 13, 4, BACK + 1, (x, y, z) -> !f.empty(x, y, z) || Shapes.hash(x, y, z) % 5 == 0 && y == 4 ? null : Shapes.hash(z, x, y) % 4 == 0 ? RED_WOOL.defaultBlockState() : Forms.leaves(DARK_OAK_LEAVES));
			int x = side * 7;
			f.box(x - 1, 0, -19, x + 1, 0, -17, look.stone());
			f.box(x, 1, -18, x, 7, -18, SMOOTH_QUARTZ);
			f.box(x - 2, 8, -18, x + 2, 8, -18, TemplePalette.GOLD);
			f.box(x, 9, -18, x, 10, -18, DARK_OAK_WOOD);
			f.set(x, 11, -18, look.light());
			rose(f, look, new Vec(x - side, 1, -18), 1.3);
		}
	}
}
