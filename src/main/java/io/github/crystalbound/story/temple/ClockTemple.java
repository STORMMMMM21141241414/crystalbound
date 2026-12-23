package io.github.crystalbound.story.temple;

import static net.minecraft.world.level.block.Blocks.*;

import io.github.crystalbound.story.temple.Forms.Axle;
import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;

/** Horolith: a clock as high as its cavern. Its works stand beside it, and one walks in below the dial. */
final class ClockTemple implements TempleDesign {
	private static final Paint COPPER = Shapes.blend(WAXED_CUT_COPPER, WAXED_COPPER_BLOCK);
	private static final Paint OLD = Shapes.blend(WAXED_OXIDIZED_CUT_COPPER, WAXED_WEATHERED_CUT_COPPER);
	private static final Paint FACE = Shapes.blend(SMOOTH_SANDSTONE, CUT_SANDSTONE);
	/** Half the width of the hall and of the shaft above it. */
	private static final int HALL = 11;
	private static final int SHAFT = 7;
	private static final int BACK = TemplePlan.HALL_Z;
	private static final int LOW = 13;
	private static final int HIGH = 27;

	@Override
	public void build(TemplePlan plan, TemplePalette look) {
		Forms f = new Forms(plan);
		Paint gold = TemplePlan.only(TemplePalette.GOLD);
		f.ground(look.stone());
		f.box(-17, 1, -13, 17, 1, 13, look.stone());
		plan.ring(-18, -14, 18, 14, 1, look.edge(), false);
		f.box(-14, 2, -12, 14, 2, 12, look.stone());
		plan.ring(-15, -13, 15, 13, 2, look.edge(), false);

		// The hall
		f.box(-HALL, 2, -9, HALL, LOW, BACK, look.stone());
		f.box(-HALL, 3, -9, HALL, LOW - 1, -9, (x, y, z) -> Math.abs(x) > 3 && (x + 30) % 5 == 0 ? look.pillar().defaultBlockState() : look.stone().at(x, y, z));
		f.box(-HALL + 1, 3, -8, HALL - 1, LOW - 1, BACK - 1, look.inner());
		f.box(-HALL + 2, 3, -7, HALL - 2, LOW - 1, BACK - 1, AIR);
		f.box(-HALL, 3, BACK, HALL, LOW - 1, BACK, look.inner());
		for (int side : new int[] {-1, 1}) {
			for (int z : new int[] {-10, BACK + 1}) {
				f.box(side * 10, 2, z, side * 12, LOW, z, look.stone());
				f.box(side * 5, 2, z, side * 6, LOW, z, look.stone());
				f.box(side * 12, 2, z, side * 12, LOW, z > 0 ? z - 2 : z + 2, look.stone());
				f.box(side * 11, 3, z + Integer.signum(z), side * 11, LOW - 1, z + Integer.signum(z), look.pillar());
			}
			f.box(side * 12, 2, -2, side * 12, LOW, 2, look.stone());
		}
		f.box(-13, LOW, -11, 13, LOW, BACK + 2, gold);
		f.box(-12, LOW + 1, -10, 12, LOW + 1, BACK + 1, look.stone());
		plan.ring(-13, -11, 13, BACK + 2, LOW + 1, look.edge(), false);
		// A slope up to the shaft
		for (int i = 0; i < 4; i++) {
			plan.ring(-12 + i, -10 + Math.min(i, 1), 12 - i, BACK + 1 - i, LOW + 2 + i, look.edge(), false);
			f.box(-11 + i, LOW + 2 + i, -9 + Math.min(i, 1), 11 - i, LOW + 2 + i, BACK - i, look.stone());
		}

		// The shaft with a dial on all sides
		f.box(-SHAFT, LOW + 2, -8, SHAFT, HIGH, 6, look.stone());
		for (int x : new int[] {-SHAFT, SHAFT}) {
			for (int z : new int[] {-8, 6}) {
				f.box(x, LOW + 4, z, x + Integer.signum(x), HIGH, z + Integer.signum(z), look.pillar());
			}
		}
		f.box(-SHAFT - 2, HIGH, -10, SHAFT + 2, HIGH, 8, gold);
		plan.ring(-SHAFT - 2, -10, SHAFT + 2, 8, HIGH + 1, look.edge(), false);
		f.box(-SHAFT - 1, HIGH + 1, -9, SHAFT + 1, HIGH + 1, 7, look.stone());
		// The roof, and a cage for the bell below its tip
		for (int i = 0; i < 3; i++) {
			plan.ring(-6 + i, -7 + i, 6 - i, 5 - i, HIGH + 2 + i, WAXED_OXIDIZED_CUT_COPPER_STAIRS, false);
			f.box(-5 + i, HIGH + 2 + i, -6 + i, 5 - i, HIGH + 2 + i, 4 - i, OLD);
		}
		f.box(-2, HIGH + 5, -3, 2, HIGH + 5, 1, OLD);
		f.box(-1, HIGH + 6, -2, 1, HIGH + 6, 0, gold);
		f.box(0, HIGH + 7, -1, 0, HIGH + 7, -1, look.light());
		for (int x : new int[] {-8, 8}) {
			for (int z : new int[] {-9, 7}) {
				f.box(x, HIGH + 2, z, x, HIGH + 3, z, look.plain());
				f.set(x, HIGH + 4, z, look.light());
			}
		}
		dial(f, look, 0, 20, -9, 7, false, 8, 0);
		dial(f, look, 0, 20, 7, 6, false, 4, 1);
		dial(f, look, -SHAFT - 1, 20, -1, 5, true, 7, 11);
		dial(f, look, SHAFT + 1, 20, -1, 5, true, 1, 7);
		// Works inside, all the way up
		f.box(-SHAFT + 1, LOW, -7, SHAFT - 1, HIGH - 1, 5, AIR);
		f.wheel(-6, 21, 0, Axle.X, 5, 1, 12, 0, COPPER, OLD);
		f.wheel(6, 17, 2, Axle.X, 4, 1, 10, 0.3, COPPER, OLD);
		f.wheel(0, 21, -6, Axle.Z, 4, 1, 10, 0.2, OLD, COPPER);
		f.box(-5, 24, -1, 5, 24, -1, look.pillar());
		f.box(-SHAFT + 1, LOW, -7, SHAFT - 1, LOW + 1, -5, gold);
		f.box(-SHAFT + 1, LOW + 1, -7, SHAFT - 1, LOW + 1, -6, look.stone());

		works(f, look);
		door(f, plan, look);
		inside(f, look);
		f.clear();
		f.box(-1, 3, 1, 1, HIGH - 1, 3, AIR);
		plan.beam = HIGH - 3;
	}

	/** Twelve hours, two hands and a light behind them. {@code side}: faces along x instead of z. */
	private static void dial(Forms f, TemplePalette look, int cx, int cy, int cz, int radius, boolean side, double hour, double minute) {
		for (int u = -radius - 1; u <= radius + 1; u++) {
			for (int v = -radius - 1; v <= radius + 1; v++) {
				double far = Math.hypot(u, v);
				if (far > radius + 0.6) {
					continue;
				}
				double angle = Math.atan2(u, v) / (Math.PI * 2) * 12;
				boolean mark = Math.abs(angle - Math.rint(angle)) / 12 * Math.PI * 2 * far < 0.55 && far > radius - 2.4;
				var state = far > radius - 0.6 ? TemplePalette.GOLD.defaultBlockState() : hand(u, v, hour, radius * 0.5) || hand(u, v, minute, radius * 0.8) || far < 1.2 ? POLISHED_BLACKSTONE.defaultBlockState()
						: mark ? DARK_OAK_PLANKS.defaultBlockState() : far > radius - 3.2 ? FACE.at(u, v, cz) : (u + v & 1) == 0 && far > 2 ? look.light().defaultBlockState() : FACE.at(u, v, cz);
				f.set(side ? cx : cx + u, cy + v, side ? cz + u : cz, state);
			}
		}
	}

	private static boolean hand(int u, int v, double hour, double length) {
		double angle = hour / 12 * Math.PI * 2;
		double along = u * Math.sin(angle) + v * Math.cos(angle);
		return along > 0 && along < length && Math.abs(u * Math.cos(angle) - v * Math.sin(angle)) < 0.75;
	}

	/** Wheels on both sides that reach into each other, weights on chains and pipes. */
	private static void works(Forms f, TemplePalette look) {
		for (int side : new int[] {-1, 1}) {
			f.wheel(side * 15, 8, -7, Axle.Z, 5, 2, 14, side * 0.25, COPPER, OLD);
			f.wheel(side * 13, 18, -5, Axle.Z, 4, 2, 11, side * 0.1 + 0.3, OLD, COPPER);
			f.wheel(side * 16, 9, 3, Axle.X, 6, 2, 16, 0.4, OLD, COPPER);
			f.box(side * 12, 8, -7, side * 15, 8, -5, look.pillar());
			f.box(side * 8, 18, -5, side * 13, 18, -4, look.pillar());
			f.box(side * 11, 9, 3, side * 17, 9, 3, look.pillar());
			f.box(side * 12, 2, 11, side * 13, 22, 12, COPPER);
			f.box(side * 8, 21, 6, side * 13, 22, 7, COPPER);
			f.box(side * 12, 21, 6, side * 13, 22, 12, COPPER);
			for (int y = 5; y <= 20; y += 5) {
				f.box(side * 11, y, 10, side * 14, y, 13, WAXED_COPPER_GRATE);
				f.box(side * 12, y, 11, side * 13, y, 12, COPPER);
			}
			// A weight before each corner of the shaft
			int x = side * 10;
			f.box(x, 25, -10, x, HIGH - 1, -10, IRON_CHAIN);
			f.box(side * 9, HIGH, -11, side * 11, HIGH, -9, TemplePalette.GOLD);
			f.box(x, side < 0 ? 21 : 23, -10, x, HIGH - 1, -10, IRON_CHAIN);
			f.box(x, side < 0 ? 17 : 19, -10, x, side < 0 ? 20 : 22, -10, look.pillar());
			// Lamps like small clocks beside the way
			f.box(side * 7 - 1, 0, -18, side * 7 + 1, 0, -16, look.stone());
			f.box(side * 7, 1, -17, side * 7, 4, -17, look.pillar());
			f.box(side * 7 - 1, 5, -17, side * 7 + 1, 7, -17, TemplePalette.GOLD);
			f.set(side * 7, 6, -17, look.light());
			f.set(side * 7, 8, -17, TemplePalette.GOLD_SLAB);
		}
	}

	private static void door(Forms f, TemplePlan plan, TemplePalette look) {
		f.entry(3, -10, look.edge(), look.floor());
		f.box(-4, 3, -10, 4, 10, -9, look.stone());
		// Half a wheel stands over the door.
		for (int x = -6; x <= 6; x++) {
			for (int y = 0; y <= 6; y++) {
				double far = Math.hypot(x, y);
				double angle = Math.atan2(y, x) / Math.PI * 9;
				if (far > 3.4 && far <= 5.4 || far > 5.4 && far < 6.6 && (int) angle % 2 == 0) {
					f.set(x, 5 + y, -11, COPPER.at(x, y, 1));
					f.set(x, 5 + y, -10, look.stone().at(x, y, 1));
				}
			}
		}
		for (int side : new int[] {-1, 1}) {
			f.box(side * 4, 3, -11, side * 5, 4, -11, COPPER);
			f.box(side * 2, 3, -10, side * 2, 7, -10, TemplePalette.GOLD);
		}
		f.box(-2, 7, -10, 2, 8, -10, TemplePalette.GOLD);
		f.box(-1, 3, -13, 1, 6, -8, AIR);
		f.set(0, 7, -10, look.light());
	}

	private static void inside(Forms f, TemplePalette look) {
		// The floor is a dial as well.
		for (int x = -HALL + 1; x < HALL; x++) {
			for (int z = -8; z < BACK; z++) {
				int k = z - TemplePlan.MIDDLE.getZ();
				double far = Math.hypot(x, k);
				double angle = Math.atan2(x, k) / (Math.PI * 2) * 12;
				double off = Math.abs(angle - Math.rint(angle)) / 12 * Math.PI * 2 * far;
				boolean gold = far > 5.9 && far < 6.9 || far > 9.4 && far < 10.2;
				boolean mark = far >= 6.9 && far <= 9.4 && off < 0.6;
				f.set(x, 2, z, gold ? TemplePalette.GOLD.defaultBlockState() : mark ? POLISHED_BLACKSTONE.defaultBlockState()
						: hand(x, k, 8, 5) || hand(x, k, 11, 4) || far < 1 ? POLISHED_BLACKSTONE.defaultBlockState() : far < 9.4 ? FACE.at(x, 2, z) : look.floor().at(x, 2, z));
			}
		}
		// The wall to the passage: the largest dial of all
		dial(f, look, 0, 7, BACK - 1, 5, false, 12, 12);
		f.box(-5, 3, BACK - 1, 5, 11, BACK - 1, AIR);
		dial(f, look, 0, 7, BACK, 5, false, 11, 4);
		for (int side : new int[] {-1, 1}) {
			f.box(side * 6, 3, BACK - 1, side * 6, LOW - 1, BACK - 1, look.pillar());
			f.wheel(side * 9, 8, BACK - 1, Axle.Z, 2, 1, 8, 0.2, COPPER, OLD);
			// Wheels turn in the walls.
			f.wheel(side * 9, 8, -2, Axle.X, 4, 1, 12, 0.3 * side, COPPER, OLD);
			f.wheel(side * 9, 7, 5, Axle.X, 3, 1, 9, 0.6 * side, OLD, COPPER);
						f.box(side * 9, 3, -7, side * 9, LOW - 1, -7, look.pillar());
			f.box(side * 3, 3, -7, side * 3, LOW - 1, -7, look.pillar());
			f.set(side * 9, 12, 2, look.light());
			f.set(side * 6, 6, -7, look.light());
			f.box(side * 5, 7, -7, side * 7, 7, -7, TemplePalette.GOLD);
			f.box(side * 5, 5, -7, side * 7, 5, -7, TemplePalette.GOLD);
			// Weights hang from the ceiling.
			f.box(side * 8, 11, -5, side * 8, LOW - 1, -5, IRON_CHAIN);
			f.box(side * 8, 9, -5, side * 8, 10, -5, look.pillar());
			f.set(side * 8, 8, -5, look.light());
			f.box(side * 8, 10, 7, side * 8, LOW - 1, 7, IRON_CHAIN);
			f.box(side * 8, 8, 7, side * 8, 9, 7, look.pillar());
			f.set(side * 8, 7, 7, look.light());
			f.box(side * 8, 3, 7, side * 9, 3, 7, TemplePalette.GOLD);
			f.box(side * 8, 4, 7, side * 9, 4, 7, look.light());
		}
		// Beams below the ceiling
		for (int z : new int[] {-4, 8}) {
			f.box(-HALL + 1, LOW - 1, z, HALL - 1, LOW - 1, z, look.pillar());
		}
		// The pendulum swings behind the light.
		Vec top = new Vec(0, 25, 5);
		Vec low = new Vec(3, 14, 5);
		f.line(top, low, 0.5, TemplePlan.only(TemplePalette.GOLD));
		f.blob(3.4, 13, 5, 2.2, 2.2, 0.7, (x, y, z) -> Math.hypot(x - 3.4, y - 13) < 1.1 ? look.light().defaultBlockState() : TemplePalette.GOLD.defaultBlockState());
	}
}
