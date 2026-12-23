package io.github.crystalbound.story.temple;

import static net.minecraft.world.level.block.Blocks.*;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Curve;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;

/** Calligrave's temple: a huge book that someone laid down open. One walks in between its pages. A feather stands in its ink beside it. */
final class PaperTemple implements TempleDesign {
	private static final int LOW = 1;
	private static final int TOP = 34;
	private static final double HALF = 17.6;
	private static final int FRONT = -11;
	private static final int BACK = 12;
	private static final Paint COVER = Shapes.speck(TemplePlan.only(BLUE_CONCRETE), LAPIS_BLOCK, 9);
	private static final Paint INK = Shapes.blend(BLACK_CONCRETE, BLACK_CONCRETE, BLACK_TERRACOTTA);
	private static final Paint PAPER = Shapes.blend(SMOOTH_QUARTZ, CALCITE);

	/** The outside of the cover. */
	private static double height(double x) {
		return LOW + (TOP - LOW) * (1 - Math.pow(Math.min(1, Math.abs(x) / HALF), 1.4));
	}

	/** How deep a place lies below the cover, less than 0 outside. */
	private static double depth(int x, int y) {
		double side = HALF * Math.pow(Math.max(0, 1 - (y - LOW) / (double) (TOP - LOW)), 1 / 1.4) - Math.abs(x);
		return Math.min(side * 0.9, (height(x) - y) * 0.75);
	}

	@Override
	public void build(TemplePlan plan, TemplePalette look) {
		Mason mason = new Mason(plan, look);
		mason.ground();
		mason.box(-16, 1, -12, 16, 2, 13, look.stone());
		mason.box(-6, 1, -13, 6, 1, -13, look.stone());
		mason.entrance(5, -14);
		book(mason, look);
		front(mason, look);
		back(mason, look);
		inside(mason, look);
		feather(mason, look);
		sheets(mason, look);
		mason.join();
		plan.beam = 24;
	}

	private void book(Mason mason, TemplePalette look) {
		mason.form(LOW, TOP + 1, (x, y, z) -> z >= -14 && z <= 14 && depth(x, y) >= -0.4, (x, y, z) -> {
			double depth = depth(x, y);
			if (depth < 1) {
				boolean edge = z <= -13 || z >= 13 || y <= 2;
				boolean corner = (z < -8 || z > 8) && y < 12 && y - 2 < 9 - Math.min(z + 14, 14 - z) * 1.3;
				boolean line = (Math.abs(z) == 10 || y == 7 || y == 24) && Math.abs(z) <= 10 && y >= 7 && y <= 24;
				return edge || corner || line ? TemplePalette.GOLD.defaultBlockState() : COVER.at(x, y, z);
			}
			if (z < -12 || z > 12) {
				return null;
			}
			// Bundles of sheets
			return depth < 3.8 ? ((int) (depth * 1.6) % 3 == 2 ? LIGHT_GRAY_CONCRETE.defaultBlockState() : PAPER.at(x, y, z)) : null;
		});
		// The spine with its bands
		mason.form(TOP - 2, TOP + 1, (x, y, z) -> Math.abs(z) <= 14 && Math.abs(x) <= 2 && y <= TOP + 1 - Math.abs(x) / 2, (x, y, z) -> Math.floorMod(z, 7) == 0 || Math.abs(z) == 14 ? TemplePalette.GOLD.defaultBlockState() : COVER.at(x, y, z));
		// A red seal on each cover
		for (int side = -1; side <= 1; side += 2) {
			int s = side;
			mason.form(8, 24, (x, y, z) -> x * s > 0 && Math.hypot(z, (y - 15.5) * 1.1) < 5.4 && depth(x, y) < 1 && depth(x, y) >= -0.4, (x, y, z) -> {
				double far = Math.hypot(z, (y - 15.5) * 1.1);
				boolean sign = Math.abs(z) <= 0 && Math.abs(y - 15.5) < 3.4 || Math.abs(y - 15.5) < 1 && Math.abs(z) < 3.4 || Math.abs(Math.abs(z) - 2) < 1 && y > 12 && y < 15;
				return far > 4.4 ? TemplePalette.GOLD.defaultBlockState() : (sign ? SMOOTH_QUARTZ : RED_CONCRETE).defaultBlockState();
			});
		}
		// The ribbon hangs out over the door.
		for (int y = 21; y <= TOP - 1; y++) {
			int x = 2 + (int) Math.rint(Math.sin(y * 0.55) * 1.2);
			mason.box(x, y, -14, x + 1, y, -14, RED_CONCRETE);
		}
	}

	/** A wall of paper with a circle that was drawn with one stroke. */
	private void front(Mason mason, TemplePalette look) {
		mason.form(3, TOP, (x, y, z) -> z == FRONT && depth(x, y) >= 3.6, (x, y, z) -> {
			double far = Math.hypot(x, y - 15);
			double angle = Math.atan2(y - 15, x);
			double wide = 0.7 + 0.8 * Math.abs(Math.sin(angle / 2 + 0.9));
			if (Math.abs(far - 5.6) < wide && !(angle > 0.75 && angle < 1.15)) {
				return INK.at(x, y, z);
			}
			if (far < 4.6) {
				return (Shapes.hash(x, y, z) % 3 == 0 ? CALCITE : SMOOTH_QUARTZ).defaultBlockState();
			}
			return Math.abs(x) % 4 == 3 || y % 5 == 3 ? STRIPPED_BIRCH_LOG.defaultBlockState() : WHITE_STAINED_GLASS.defaultBlockState();
		});
		// The sign in the circle
		int[][] strokes = {{-3, 17, 3, 17}, {0, 12, 0, 19}, {-2, 14, 2, 14}, {-3, 12, -2, 13}, {2, 13, 3, 12}};
		for (int[] s : strokes) {
			mason.branch(t -> new Vec(Shapes.mix(s[0], s[2], t), Shapes.mix(s[1], s[3], t), FRONT), t -> 0, INK);
		}
		for (int side = -1; side <= 1; side += 2) {
			mason.box(side * 2, 3, FRONT - 1, side * 2, 7, FRONT, TemplePalette.GOLD);
			mason.box(side * 4, 3, FRONT - 1, side * 4, 4, FRONT - 1, look.plain());
			mason.set(side * 4, 5, FRONT - 1, look.light());
			mason.set(side * 4, 6, FRONT - 1, BIRCH_SLAB);
		}
		mason.box(-3, 7, FRONT - 1, 3, 7, FRONT, TemplePalette.GOLD);
		mason.door(FRONT - 1, FRONT);
	}

	private void back(Mason mason, TemplePalette look) {
		mason.form(3, TOP, (x, y, z) -> z == BACK - 1 && depth(x, y) >= 3.6, (x, y, z) -> {
			// Written from top to bottom
			boolean column = Math.floorMod(x, 3) == 1 && y > 5 && y < height(x) - 7 && Shapes.hash(x, y, 4) % 4 != 0;
			return column ? INK.at(x, y, z) : Math.floorMod(x, 3) == 2 && y % 6 == 2 ? look.light().defaultBlockState() : PAPER.at(x, y, z);
		});
	}

	private void inside(Mason mason, TemplePalette look) {
		mason.box(-12, 2, FRONT + 1, 12, 2, BACK - 2, (x, y, z) -> Math.max(Math.abs(x), Math.abs(z - 2) - 1) == 7 ? TemplePalette.GOLD.defaultBlockState()
				: Math.max(Math.abs(x), Math.abs(z - 2) - 1) == 9 ? INK.at(x, y, z) : look.floor().at(x, y, z));
		mason.middle();
		for (int side = -1; side <= 1; side += 2) {
			// Shelves between the pages and the middle
			for (int z = -9; z <= 9; z += 6) {
				int s = side;
				int row = z;
				mason.form(3, 14, (x, y, k) -> x * s >= 9 && depth(x, y) >= 3.6 && (k == row || k == row + 1 && y < 11), (x, y, k) -> y % 4 == 2 ? BIRCH_PLANKS.defaultBlockState() : x * s == 9 ? STRIPPED_BIRCH_LOG.defaultBlockState() : BOOKSHELF.defaultBlockState());
				mason.set(side * 9, 15, z, look.light());
				mason.set(side * 9, 7, z, look.light());
				mason.set(side * 12, 3, z + 3, look.light());
			}
			mason.set(side * 8, 3, -8, LECTERN.defaultBlockState());
			// Written scrolls that hang from above
			for (int z = -7; z <= 9; z += 4) {
				int x = side * (z % 8 == 1 ? 4 : 6);
				int low = 14 + Shapes.hash(x, 1, z) % 4;
				for (int y = low; depth(x, y) >= 3.6 && y < low + 10; y++) {
					for (int k = z; k <= z + 1; k++) {
						mason.set(x, y, k, y == low ? TemplePalette.GOLD.defaultBlockState() : Shapes.hash(x, y, k) % 3 == 0 ? INK.at(x, y, k) : SMOOTH_QUARTZ.defaultBlockState());
					}
				}
			}
		}
		// Lamps of paper
		for (int z = -4; z <= 8; z += 6) {
			for (int side = -1; side <= 1; side += 2) {
				int x = side * 2;
				int low = 12 + (z + 4) / 3;
				mason.box(x, low + 3, z, x, 26, z, IRON_CHAIN);
				mason.box(x, low, z, x, low + 2, z, look.light());
				mason.set(x, low + 3, z, BIRCH_SLAB);
			}
		}
	}

	private void feather(Mason mason, TemplePalette look) {
		int px = 16;
		int pz = -17;
		mason.disc(px, pz, 4.3, 0, 0, look.stone());
		mason.ball(px, 2.5, pz, 3.7, 3, 3.7, COVER);
		mason.disc(px, pz, 2.2, 5, 6, COVER);
		mason.disc(px, pz, 2.9, 7, 7, TemplePlan.only(TemplePalette.GOLD));
		mason.disc(px, pz, 1.7, 7, 7, INK);
		mason.form(3, 3, (x, y, z) -> !mason.free(x, y, z) && Math.hypot(x - px, z - pz) > 2.8 && Math.hypot(x - px, z - pz) < 5, TemplePlan.only(TemplePalette.GOLD));
		Curve shaft = Shapes.bend(new Vec(px, 6, pz), new Vec(px + 4, 28, pz + 3), new Vec(px - 9, 51, pz + 7));
		// The vane, wide in the middle and torn at the edges
		for (int i = 0; i <= 260; i++) {
			double t = i / 260.0;
			if (t < 0.24) {
				continue;
			}
			Vec at = shaft.at(t);
			Vec next = shaft.at(t + 0.01);
			double dx = next.x() - at.x();
			double dy = next.y() - at.y();
			double length = Math.hypot(dx, dy);
			double wide = 4.4 * Math.pow(Math.sin(Math.PI * Math.min(1, (t - 0.24) / 0.76 * 0.86 + 0.1)), 0.7);
			for (double off = -wide; off <= wide * 0.75; off += 0.4) {
				// The barbs point to the tip.
				int x = (int) Math.rint(at.x() - dy / length * off + dx / length * Math.abs(off) * 0.8);
				int y = (int) Math.rint(at.y() + dx / length * off + dy / length * Math.abs(off) * 0.8);
				int z = (int) Math.rint(at.z());
				boolean gap = Math.abs(off) > 1.4 && Math.floorMod(y - (int) (Math.abs(off) * 0.5), 9) == 0;
				if (!gap && Mason.fits(x, y, z)) {
					mason.set(x, y, z, t > 0.86 ? BLUE_CONCRETE : Math.abs(off) > wide * 0.6 ? LIGHT_GRAY_CONCRETE : SMOOTH_QUARTZ);
				}
			}
		}
		mason.branch(shaft, t -> 0, (x, y, z) -> (y < 14 ? BONE_BLOCK : TemplePalette.GOLD).defaultBlockState());
	}

	/** Stacks of paper, and folded cranes that fly away. */
	private void sheets(Mason mason, TemplePalette look) {
		int[][] stacks = {{-17, -17, 6}, {-12, -18, 3}, {-19, -11, 0}};
		for (int[] stack : stacks) {
			for (int y = 0; y < stack[2]; y++) {
				int slip = Shapes.hash(stack[0], y, 3) % 3 == 0 ? 1 : 0;
				mason.box(stack[0] - 2 + slip, y + 1, stack[1] - 2, stack[0] + 1 + slip, y + 1, stack[1] + 2, y % 3 == 2 ? TemplePlan.only(LIGHT_GRAY_CONCRETE) : PAPER);
			}
		}
		mason.box(-18, 7, -18, -18, 8, -18, look.light());
		mason.set(-12, 4, -18, LECTERN.defaultBlockState());
		crane(mason, -13, 33, -5, 1);
		crane(mason, -7, 42, 5, 1);
		crane(mason, 11, 38, 9, -1);
	}

	private void crane(Mason mason, int x, int y, int z, int way) {
		Paint paper = TemplePlan.only(SMOOTH_QUARTZ);
		// Neck and tail, then the wings
		mason.branch(t -> new Vec(x + way * t * 3, y + t * 3, z), t -> 0, paper);
		mason.set(x + way * 4, y + 3, z, RED_CONCRETE);
		mason.branch(t -> new Vec(x - way * t * 4, y + t * 2, z), t -> 0, paper);
		mason.box(Math.min(x, x + way), y - 1, z, Math.max(x, x + way), y, z, paper);
		for (int side = -1; side <= 1; side += 2) {
			for (int i = 1; i <= 4; i++) {
				int from = x - (i < 3 ? 1 : 0);
				mason.box(from, y + i, z + side * i, from + (i < 4 ? 1 : 0), y + i, z + side * i, i == 4 ? TemplePlan.only(LIGHT_GRAY_CONCRETE) : paper);
			}
		}
	}
}
