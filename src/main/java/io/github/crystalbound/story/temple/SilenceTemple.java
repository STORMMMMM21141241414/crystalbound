package io.github.crystalbound.story.temple;

import static net.minecraft.world.level.block.Blocks.*;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.world.level.block.state.BlockState;

/** Vhoor: a city of black pillars around one pale face. Its hands cover its mouth, and one walks in below them. */
final class SilenceTemple implements TempleDesign {
	private static final Paint PALE = Shapes.blend(CALCITE, POLISHED_DIORITE, SMOOTH_QUARTZ);
	private static final Paint SHADE = Shapes.blend(LIGHT_GRAY_CONCRETE, POLISHED_ANDESITE);
	private static final Paint[] TOWERS = {Shapes.blend(POLISHED_BLACKSTONE, BLACKSTONE), Shapes.blend(DEEPSLATE_TILES, POLISHED_DEEPSLATE), Shapes.blend(GRAY_CONCRETE, CYAN_TERRACOTTA), Shapes.blend(POLISHED_DEEPSLATE, DEEPSLATE_BRICKS)};
	private static final int WALL = 11;
	private static final int CEILING = 22;
	private static final int BACK = TemplePlan.HALL_Z;

	@Override
	public void build(TemplePlan plan, TemplePalette look) {
		Forms f = new Forms(plan);
		f.ground(look.stone());
		f.box(-17, 1, -13, 17, 1, 13, look.plain());
		f.box(-16, 2, -12, 16, 2, 12, look.stone());
		city(f, look);
		f.box(-WALL, 3, -9, WALL, CEILING + 2, BACK, look.inner());
		f.box(-WALL + 1, 3, -8, WALL - 1, CEILING, BACK - 1, AIR);
		inside(f, look);
		face(f, look);
		door(f, look);
		f.clear();
		f.box(-1, 3, 1, 1, CEILING, 3, AIR);
		plan.beam = CEILING - 2;
	}

	/** Towers without doors, the highest at the back. */
	private static void city(Forms f, TemplePalette look) {
		int[][] towers = {
				// x, z, half width, half depth, height
				{-14, -6, 2, 2, 17}, {14, -6, 2, 2, 20}, {-15, 0, 2, 2, 24}, {15, 1, 2, 3, 15}, {-14, 6, 3, 2, 14}, {15, 8, 2, 2, 26}, {-15, 11, 2, 2, 21}, {-10, 11, 2, 1, 30}, {-5, 11, 2, 1, 27}, {0, 11, 2, 2, 34},
				{5, 11, 2, 1, 31}, {10, 11, 2, 1, 24}, {13, 12, 1, 1, 12}, {-9, 3, 2, 3, 28}, {-9, -4, 2, 3, 25}, {9, 4, 2, 3, 32}, {9, -3, 2, 3, 27}, {-3, 4, 3, 4, 29}, {4, 5, 3, 3, 26}, {0, -3, 5, 4, 28},
				{-17, -11, 1, 1, 9}, {17, -11, 1, 1, 7}, {-17, 7, 1, 1, 8}, {17, 5, 1, 1, 11}};
		for (int i = 0; i < towers.length; i++) {
			int[] t = towers[i];
			Paint paint = TOWERS[i % TOWERS.length];
			int from = Math.abs(t[0]) < WALL && Math.abs(t[1]) <= BACK ? CEILING + 2 : 1;
			f.box(t[0] - t[2], from, t[1] - t[3], t[0] + t[2], t[4], t[1] + t[3], paint);
			// A cut below the top, and here and there a lonely light
			for (int dx = -t[2]; dx <= t[2]; dx++) {
				for (int dz = -t[3]; dz <= t[3]; dz++) {
					if (t[4] > 13 && (Math.abs(dx) == t[2] || Math.abs(dz) == t[3])) {
						f.set(t[0] + dx, t[4] - 3, t[1] + dz, TemplePlan.AIR);
					}
				}
			}
			for (int y = Math.max(from, 5); y < t[4] - 5; y += 4) {
				if (Shapes.chance(i, y, 3) < 0.45) {
					int side = Shapes.hash(i, y, 5) % 2 == 0 ? 1 : -1;
					f.set(t[0] + side * t[2], y, t[1] - t[3], look.light());
				}
			}
		}
	}

	private static void face(Forms f, TemplePalette look) {
		// A smooth head that comes out of the wall
		f.blob(0, 18, -8, 7.6, 10.4, 5.4, (x, y, z) -> z > -9 ? null : PALE.at(x, y, z));
		// Its edge is cut off like a mask.
		for (int side : new int[] {-1, 1}) {
			// Closed eyes, a tear of light below each
			for (int x = 2; x <= 5; x++) {
				int y = x == 2 || x == 5 ? 21 : 20;
				dent(f, side * x, y, BLACK_CONCRETE.defaultBlockState());
				dent(f, side * x, y + 3, SHADE.at(x, y, 0));
			}
			dent(f, side * 3, 19, look.light().defaultBlockState());
			dent(f, side * 3, 18, look.light().defaultBlockState());
			// The arm comes out of the ground, the hand lies over the mouth.
			f.tube(Shapes.bend(new Vec(side * 12, 0, -14), new Vec(side * 12.5, 9, -16), new Vec(side * 7.5, 13, -15)), t -> 1.9 - t * 0.3, 60, PALE);
			f.blob(side * 6.2, 13.2, -15, 2.4, 2.7, 1.5, PALE);
			for (int n = 0; n < 4; n++) {
				double y = 11.2 + n * 1.45;
				double end = (n == 0 || n == 3 ? 1.6 : 0.4) + (side < 0 ? 0 : 0.4);
				int row = (int) Math.round(y + (side < 0 ? 0 : 0.4));
				for (int x = 6; x >= end; x--) {
					f.set(side * x, row + n / 2, -15, x <= end + 1 ? SHADE.at(x, n, 0) : (row + n / 2) % 2 == 0 ? PALE.at(x, n, 0) : SMOOTH_QUARTZ.defaultBlockState());
					f.set(side * x, row + n / 2, -14, SHADE.at(x, n, 1));
				}
			}
			f.tube(Shapes.bend(new Vec(side * 7, 15, -15), new Vec(side * 6.5, 18, -15), new Vec(side * 5, 18, -14)), t -> 0.8, 20, PALE);
			// More hands reach up behind it.
			for (int n = 0; n < 3; n++) {
				Vec foot = new Vec(side * (7 + n * 2.5), 20 - n * 4, -7);
				Vec wrist = new Vec(side * (8 + n * 4), 30 - n * 6, -9);
				f.tube(Shapes.bend(foot, new Vec(wrist.x() + side * 1.5, foot.y() + 3, -9), wrist), t -> 1.1, 30, PALE);
				f.blob(wrist.x(), wrist.y() + 1, wrist.z(), 1.6, 1.4, 1, PALE);
				for (int k = -1; k <= 1; k++) {
					f.line(wrist.add(k * 1.3, 1, 0), wrist.add(k * 1.9, 4 - Math.abs(k), -0.6), 0.55, SHADE);
				}
			}
		}
		// The nose
		f.box(0, 17, -14, 0, 21, -14, PALE);
		f.box(0, 16, -15, 0, 17, -15, PALE);
	}

	/** Paints the foremost block of the face. */
	private static void dent(Forms f, int x, int y, BlockState state) {
		for (int z = -15; z <= -8; z++) {
			if (!f.empty(x, y, z)) {
				f.set(x, y, z, state);
				return;
			}
		}
	}

	private static void door(Forms f, TemplePalette look) {
		f.box(-4, 3, -12, 4, 8, -9, TOWERS[0]);
		f.entry(3, -13, look.edge(), look.floor());
		f.box(-1, 2, -12, 1, 2, -9, look.floor());
		f.box(-2, 3, -13, 2, 7, -12, AIR);
		f.box(-1, 3, -11, 1, 7, -8, AIR);
		for (int side : new int[] {-1, 1}) {
			f.box(side * 2, 3, -11, side * 2, 7, -11, look.plain());
			f.box(side * 4, 3, -13, side * 4, 7, -13, TOWERS[0]);
			f.set(side * 3, 3, -12, look.light());
			// Kneeling stones without faces beside the way
			f.box(side * 8 - 1, 0, -19, side * 8 + 1, 0, -16, look.stone());
			f.box(side * 8 - 1, 1, -18, side * 8 + 1, 3, -16, TOWERS[1]);
			f.box(side * 8, 4, -18, side * 8, 5, -17, PALE);
			f.box(side * 8, 4, -16, side * 8, 6, -16, TOWERS[1]);
			f.box(side * 8 - 1, 1, -19, side * 8 + 1, 1, -19, TOWERS[1]);
			f.set(side * 8, 1, -19, look.light());
		}
		f.box(-1, 8, -12, 1, 8, -9, look.plain());
	}

	/** Dark and far too high. Slits of light, and stones that hang from above without a sound. */
	private static void inside(Forms f, TemplePalette look) {
		for (int x = -WALL + 1; x < WALL; x++) {
			for (int z = -8; z < BACK; z++) {
				int far = Math.max(Math.abs(x), Math.abs(z));
				f.set(x, 2, z, Math.abs(x) == 2 && z < -4 ? SHADE.at(x, 2, z) : far % 3 == 0 ? BLACK_WOOL.defaultBlockState() : far % 3 == 1 ? GRAY_WOOL.defaultBlockState() : look.floor().at(x, 2, z));
			}
		}
		for (int side : new int[] {-1, 1}) {
			for (int z = -6; z <= 7; z += 4) {
				f.box(side * WALL, 4, z, side * WALL, 18 - Math.floorMod(z, 3) * 3, z, look.light());
				f.box(side * WALL, 3, z + 1, side * WALL, CEILING, z + 3, TOWERS[2]);
			}
			// Faces look out of the wall between the slits.
			for (int z = -4; z <= 4; z += 4) {
				int y = 8 + (z + 4) / 4 % 2 * 5;
				f.blob(side * 10.4, y, z, 1.4, 2.4, 1.6, PALE);
				f.set(side * 10, y + 1, z - 1, BLACK_CONCRETE);
				f.set(side * 10, y + 1, z + 1, BLACK_CONCRETE);
			}
		}
		for (int i = 0; i < 26; i++) {
			int x = Shapes.hash(i, 1, 7) % 19 - 9;
			int z = Shapes.hash(i, 2, 7) % 15 - 7;
			int wide = Shapes.hash(i, 3, 7) % 2;
			double far = Math.hypot(x, z - 2);
			if (far < 3.5) {
				continue;
			}
			int low = 12 + Shapes.hash(i, 4, 7) % 7;
			f.box(x, low, z, Math.min(10, x + wide), CEILING, Math.min(8, z + wide), TOWERS[i % 4]);
			if (i % 3 == 0) {
				f.set(x, low, z, look.light());
			}
		}
		// The last wall: one line of light between two hands
		f.box(-5, 3, BACK - 1, 5, CEILING, BACK - 1, AIR);
		f.box(-6, 3, BACK, 6, CEILING, BACK, TOWERS[0]);
		f.box(0, 4, BACK, 0, 18, BACK, look.light());
		for (int side : new int[] {-1, 1}) {
			f.box(side * 7, 3, BACK - 1, side * 8, CEILING, BACK - 1, TOWERS[3]);
			f.box(side * 3, 8, BACK, side * 4, 11, BACK, PALE);
			for (int n = 0; n < 4; n++) {
				f.box(side * (2 + n), 12, BACK, side * (2 + n), 14 + (n == 1 || n == 2 ? 1 : 0), BACK, n % 2 == 0 ? PALE : SHADE);
			}
			f.box(side * 2, 9, BACK, side * 2, 10, BACK, SHADE);
			f.box(side * 3, 4, BACK, side * 4, 7, BACK, SHADE);
		}
	}
}
