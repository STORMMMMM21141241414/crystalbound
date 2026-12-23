package io.github.crystalbound.story.temple;

import static net.minecraft.world.level.block.Blocks.*;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.core.Direction;

/** Morrowick's temple: a lighthouse in the wood. Its head is one huge lantern, and smaller ones hang from crooked arms and down through the hollow tower. */
final class LanternTemple implements TempleDesign {
	private static final int Z = TemplePlan.MIDDLE.getZ();
	private static final int GALLERY = 33;
	private static final Paint GLASS = Shapes.blend(ORANGE_STAINED_GLASS, YELLOW_STAINED_GLASS);

	/** Of the outside of the tower. */
	private static double radius(int y) {
		return 7 + 5 * Math.pow(Math.max(0, GALLERY - y) / 30.0, 1.3);
	}

	@Override
	public void build(TemplePlan plan, TemplePalette look) {
		Mason mason = new Mason(plan, look);
		mason.ground();
		mason.disc(0, Z, 14.4, 1, 1, look.stone());
		mason.rim(0, Z, 14.4, 1, look.edge(), false);
		mason.disc(0, Z, 13.4, 2, 2, look.stone());
		mason.rim(0, Z, 13.4, 2, look.edge(), false);
		tower(mason, look);
		porch(mason, look);
		inside(mason, look);
		head(mason, look);
		arm(mason, look, -1, 25, 17, 3);
		arm(mason, look, 1, 19, 17, 2);
		posts(mason, look);
		mason.join();
		plan.beam = GALLERY + 3;
	}

	private void tower(Mason mason, TemplePalette look) {
		Paint light = look.stone();
		Paint dark = look.inner();
		mason.form(3, GALLERY, (x, y, z) -> Math.hypot(x, z - Z) <= radius(y), (x, y, z) -> {
			double far = Math.hypot(x, z - Z);
			if (far < radius(y) - 1.7) {
				return TemplePlan.AIR;
			}
			if (y == 3 || y == 14 || y == 15) {
				return (y == 14 ? look.plain() : TemplePalette.GOLD).defaultBlockState();
			}
			// The stripe of a lighthouse winds up twice.
			double turn = (Math.atan2(x, -(z - Z)) / (Math.PI * 2) + 2 + (y - 15) / 13.0) % 1;
			return y > 15 && turn < 0.42 ? dark.at(x, y, z) : light.at(x, y, z);
		});
		mason.rim(0, Z, radius(14) + 1, 14, look.edge(), true);
		mason.rim(0, Z, radius(14) + 1, 15, look.edge(), false);
		// Ribs of pale wood with lamps on them
		for (int i = 0; i < 12; i++) {
			double angle = (i + 0.5) * Math.PI / 6;
			for (int y = 3; y <= 13; y++) {
				int x = (int) Math.rint(Math.sin(angle) * (radius(y) + 0.6));
				int z = Z - (int) Math.rint(Math.cos(angle) * (radius(y) + 0.6));
				mason.set(x, y, z, y == 3 ? look.plain() : look.pillar());
			}
		}
		// Windows follow the stripe
		for (int i = 0; i < 12; i++) {
			double angle = i * Math.PI / 3 + (i > 5 ? 0.5 : 0);
			int low = i > 5 ? 23 : 18;
			window(mason, angle, low, low + 3);
		}
		for (int i = 1; i < 6; i++) {
			if (i != 3) {
				window(mason, i * Math.PI / 3, 6, 11);
			}
		}
		// A round window behind the middle
		mason.form(-4, 4, Z + 7, 4, 13, 14, (x, y, z) -> !mason.free(x, y, z) && Math.hypot(x, y - 8.5) < 4.4, (x, y, z) -> {
			double far = Math.hypot(x, y - 8.5);
			return far > 3.4 ? TemplePalette.GOLD.defaultBlockState() : x == 0 || y == 8 ? look.plain().defaultBlockState() : GLASS.at(x, y, z);
		});
	}

	private void window(Mason mason, double angle, int low, int high) {
		for (int y = low; y <= high; y++) {
			for (double far = radius(y) - 2.5; far <= radius(y) + 0.5; far += 0.5) {
				for (double side = y == high ? 0 : -0.7; side <= 0.7; side += 0.35) {
					int x = (int) Math.rint(Math.sin(angle) * far + Math.cos(angle) * side);
					int z = Z - (int) Math.rint(Math.cos(angle) * far - Math.sin(angle) * side);
					if (!mason.free(x, y, z)) {
						mason.set(x, y, z, GLASS.at(x, y, z));
					}
					if (y == high) {
						break;
					}
				}
			}
		}
	}

	/** A small house before the door, with a steep roof. */
	private void porch(Mason mason, TemplePalette look) {
		mason.box(-4, 1, -13, 4, 2, -8, look.stone());
		mason.entrance(4, -14);
		mason.box(-4, 3, -12, 4, 9, -8, TemplePlan.AIR.getBlock());
		mason.box(-3, 3, -9, 3, 12, -8, look.inner());
		for (int side = -1; side <= 1; side += 2) {
			for (int z = -12; z <= -9; z += 3) {
				mason.box(side * 4, 3, z, side * 4, 8, z, look.pillar());
				mason.set(side * 4, 3, z, look.plain());
			}
			mason.box(side * 2, 3, -10, side * 2, 7, -9, TemplePalette.GOLD);
			mason.lantern(side * 3, 7, -12, LANTERN, true);
			mason.set(side * 3, 8, -12, look.pillar());
		}
		mason.box(-2, 7, -10, 2, 7, -9, TemplePalette.GOLD);
		mason.form(8, 14, (x, y, z) -> z >= -14 && z <= -8 && y == 14 - (int) (Math.abs(x) * 1.2) && Math.abs(x) <= 5, TemplePlan.only(DARK_OAK_PLANKS));
		mason.form(8, 13, (x, y, z) -> z >= -14 && z <= -8 && y == 13 - (int) (Math.abs(x) * 1.2) && Math.abs(x) <= 5, (x, y, z) -> (z == -14 ? TemplePalette.GOLD : DARK_OAK_PLANKS).defaultBlockState());
		mason.form(8, 13, (x, y, z) -> z == -12 && y < 13 - (int) (Math.abs(x) * 1.2) && Math.abs(x) <= 4, (x, y, z) -> x == 0 && y > 9 && y < 12 ? look.light().defaultBlockState() : look.pillar().defaultBlockState());
		mason.set(0, 15, -14, look.light());
		mason.door(-10, -5);
	}

	private void inside(Mason mason, TemplePalette look) {
		mason.disc(0, Z, 10, 2, 2, (x, y, z) -> {
			double far = Math.hypot(x, z - Z);
			return far > 6.6 && far <= 7.5 ? TemplePalette.GOLD.defaultBlockState() : far > 8.6 ? look.inner().at(x, y, z) : look.floor().at(x, y, z);
		});
		mason.middle();
		// Shelves full of candles and lanterns along the wall
		for (int i = 0; i < 10; i++) {
			double angle = (i + 1) * Math.PI / 5.5;
			int x = (int) Math.rint(Math.sin(angle) * 9);
			int z = Z - (int) Math.rint(Math.cos(angle) * 9);
			if (i == 4 || i == 5) {
				continue;
			}
			mason.set(x, 3, z, look.plain());
			mason.set(x, 4, z, i % 2 == 0 ? look.light() : TemplePalette.GOLD);
			mason.set(x, 5, z, i % 2 == 0 ? AIR : LANTERN);
		}
		// A ledge that winds up to the great light
		for (int step = 0; step < 260; step++) {
			double angle = Math.PI * 0.75 + step * 0.09;
			double y = 11 + step * 0.085;
			if (y > GALLERY - 2) {
				break;
			}
			for (double far = radius((int) y) - 3.1; far < radius((int) y) - 1; far += 0.5) {
				int x = (int) Math.rint(Math.sin(angle) * far);
				int z = Z - (int) Math.rint(Math.cos(angle) * far);
				if (mason.free(x, (int) y, z)) {
					mason.set(x, (int) y, z, y % 1 < 0.5 ? DARK_OAK_SLAB.defaultBlockState() : TemplePlan.upper(DARK_OAK_SLAB));
				}
			}
		}
		// Lanterns at the ends of long chains
		int[][] lights = {{3, 0, 20}, {-3, 1, 17}, {2, 5, 13}, {-2, 5, 21}, {0, -2, 15}, {-4, 4, 9}, {4, 3, 9}, {-6, -1, 19}, {6, 5, 18}, {6, -1, 20}, {-6, 5, 21}};
		for (int[] at : lights) {
			mason.hang(at[0], GALLERY - 1, at[1], at[2], LANTERN);
		}
	}

	/** Formed like the lanterns one can carry. */
	private void head(Mason mason, TemplePalette look) {
		Paint iron = Shapes.blend(POLISHED_DEEPSLATE, DEEPSLATE_TILES);
		mason.disc(0, Z, 10.4, GALLERY + 1, GALLERY + 1, look.stone());
		mason.rim(0, Z, 9.4, GALLERY, look.edge(), true);
		mason.rim(0, Z, 8.4, GALLERY - 1, look.edge(), true);
		mason.form(GALLERY + 1, GALLERY + 1, (x, y, z) -> Math.hypot(x, z - Z) <= 10.4 && Math.hypot(x, z - Z) > 9.4, TemplePlan.only(TemplePalette.GOLD));
		mason.form(GALLERY + 2, GALLERY + 2, (x, y, z) -> Math.hypot(x, z - Z) <= 10.4 && Math.hypot(x, z - Z) > 9.4, TemplePlan.only(DARK_OAK_FENCE));
		int low = GALLERY + 2;
		mason.box(-6, low, Z - 6, 6, low, Z + 6, iron);
		mason.box(-5, low + 1, Z - 5, 5, low + 9, Z + 5, GLASS);
		mason.box(-4, low + 1, Z - 4, 4, low + 9, Z + 4, AIR);
		mason.ball(0, low + 5, Z, 2.6, 4.3, 2.6, TemplePlan.only(look.light()));
		mason.box(-1, low - 1, Z - 1, 1, low, Z + 1, look.light());
		for (int side = -1; side <= 1; side += 2) {
			for (int k = -1; k <= 1; k += 2) {
				mason.box(side * 5, low + 1, Z + k * 5, side * 5, low + 9, Z + k * 5, iron);
			}
			for (int i = -1; i <= 1; i += 2) {
				mason.box(side * 5, low + 1, Z + i * 2, side * 5, low + 9, Z + i * 2, iron);
				mason.box(i * 2, low + 1, Z + side * 5, i * 2, low + 9, Z + side * 5, iron);
			}
		}
		for (int i = 0; i < 4; i++) {
			int half = 7 - i * 2 + (i > 2 ? 0 : 0);
			mason.box(-half, low + 10 + i, Z - half, half, low + 10 + i, Z + half, i == 0 ? iron : look.inner());
			mason.trim(low + 10 + i, (x, y, z) -> Math.max(Math.abs(x), Math.abs(z - Z)) == half, 0, Z, DEEPSLATE_TILE_STAIRS, false);
		}
		mason.box(-6, low + 9, Z - 6, 6, low + 9, Z + 6, (x, y, z) -> Math.max(Math.abs(x), Math.abs(z - Z)) == 6 ? TemplePalette.GOLD.defaultBlockState() : null);
		// The ring one would hang it up by
		mason.form(-4, low + 13, Z, 4, TemplePlan.HEIGHT, Z, (x, y, z) -> Math.abs(Math.hypot(x, y - low - 15) - 2.2) < 0.6, iron);
	}

	/** A crooked arm with a lantern of its own. */
	private void arm(Mason mason, TemplePalette look, int side, int y, int far, int size) {
		double from = radius(y) - 1;
		mason.branch(Shapes.bend(new Vec(side * from, y - 3, Z), new Vec(side * (far - 4), y + 6, Z), new Vec(side * far, y + 1, Z)), t -> 0.9 - t * 0.3, TemplePlan.only(STRIPPED_PALE_OAK_WOOD));
		mason.branch(Shapes.bend(new Vec(side * from, y - 8, Z), new Vec(side * (from + 2), y - 3, Z), new Vec(side * (far - 5), y + 2, Z)), t -> 0.5, TemplePlan.only(STRIPPED_PALE_OAK_WOOD));
		int x = side * far;
		int top = y - 3;
		mason.box(x, top, Z, x, y, Z, IRON_CHAIN);
		int half = 1;
		mason.box(x - half - 1, top - 1, Z - half - 1, x + half + 1, top - 1, Z + half + 1, DEEPSLATE_TILE_SLAB);
		mason.box(x - half, top - 1, Z - half, x + half, top - 1, Z + half, DEEPSLATE_TILES);
		mason.box(x - half, top - 2 - size, Z - half, x + half, top - 2, Z + half, GLASS);
		mason.box(x, top - 2 - size, Z, x, top - 2, Z, look.light());
		mason.box(x - half, top - 3 - size, Z - half, x + half, top - 3 - size, Z + half, DEEPSLATE_TILES);
	}

	private void posts(Mason mason, TemplePalette look) {
		for (int side = -1; side <= 1; side += 2) {
			for (int z = -20; z <= -14; z += 6) {
				int x = side * (z == -20 ? 9 : 10);
				mason.set(x, 0, z, look.plain());
				mason.set(x, 1, z, look.plain());
				mason.box(x, 2, z, x, 6, z, DARK_OAK_FENCE);
				mason.set(x, 7, z, look.pillar());
				mason.set(x - side, 7, z, Mason.stairs(PALE_OAK_STAIRS, side > 0 ? Direction.EAST : Direction.WEST, true));
				mason.lantern(x - side, 6, z, LANTERN, true);
			}
		}
	}
}
