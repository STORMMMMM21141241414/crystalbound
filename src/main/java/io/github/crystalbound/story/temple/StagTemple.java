package io.github.crystalbound.story.temple;

import static net.minecraft.world.level.block.Blocks.*;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;

/** Cervane's temple: twelve old trees that have grown together into a hall. The skull of a stag with huge antlers looks down from them on whoever comes. */
final class StagTemple implements TempleDesign {
	private static final int Z = TemplePlan.MIDDLE.getZ();
	private static final double WIDE = 13.5;
	private static final double DEEP = 11;
	private static final Paint BONE = Shapes.blend(BONE_BLOCK, BONE_BLOCK, SMOOTH_QUARTZ);
	private static final Paint BARK = Shapes.blend(SPRUCE_WOOD, SPRUCE_WOOD, DARK_OAK_WOOD);

	/** 1 at the wall. */
	private static double far(double x, double z) {
		return Math.hypot(x / WIDE, (z - Z) / DEEP);
	}

	@Override
	public void build(TemplePlan plan, TemplePalette look) {
		Mason mason = new Mason(plan, look);
		mason.ground();
		Paint moss = Shapes.blend(MOSSY_COBBLESTONE, MOSSY_STONE_BRICKS, STONE_BRICKS);
		mason.form(1, 1, (x, y, z) -> far(x, z) <= 1.2 || Math.abs(x) <= 6 && z >= -14 && z < 0, moss);
		mason.form(2, 2, (x, y, z) -> far(x, z) <= 1.1 || Math.abs(x) <= 5 && z >= -13 && z < 0, moss);
		mason.entrance(4, -14);
		walls(mason, look, moss);
		crown(mason);
		trees(mason);
		inside(mason, look);
		skull(mason, look);
		antlers(mason, look);
		stones(mason, look);
		mason.vines(5, 26, 6, 0.035, (x, y, z) -> far(x, z) > 1.02 && z > -12);
		mason.box(-6, 3, Z - 6, 6, 10, Z + 6, AIR);
		mason.join();
		plan.beam = 19;
	}

	/** Low walls between the trees, with open arches above. */
	private void walls(Mason mason, TemplePalette look, Paint moss) {
		mason.form(3, 13, (x, y, z) -> far(x, z) <= 1.02 && far(x, z) > 0.92, (x, y, z) -> {
			double part = Math.atan2(x, -(z - Z)) / (Math.PI / 6) - 0.5;
			double side = Math.abs(part - Math.rint(part));
			// Pointed windows of blue glass
			double arch = 11.5 - Math.pow((0.5 - side) * 2, 2) * 7;
			return y == 3 ? look.plain().defaultBlockState() : y == 13 ? TemplePalette.GOLD.defaultBlockState()
					: y > 5 && y < arch && side > 0.2 ? (Shapes.hash(x, y, z) % 4 == 0 ? CYAN_STAINED_GLASS : LIGHT_BLUE_STAINED_GLASS).defaultBlockState() : moss.at(x, y, z);
		});
		mason.form(4, 12, (x, y, z) -> far(x, z) <= 1.02 && far(x, z) > 0.96 && !(mason.full(x, y, z) && !mason.get(x, y, z).isSolidRender()), look.inner());
	}

	/** The leaves of all twelve, with gaps where one sees the sky. */
	private void crown(Mason mason) {
		Paint leaves = Mason.leaves(SPRUCE_LEAVES, DARK_OAK_LEAVES, AZALEA_LEAVES);
		mason.form(13, 34, (x, y, z) -> {
			double lump = Shapes.noise(x / 3.5, y / 3.5, z / 3.5) * 0.34;
			double flat = far(x, z) / 1.22;
			double high = (y - 14) / 13.0;
			double out = Math.sqrt(flat * flat + high * high);
			return out < 0.86 + lump && out > 0.74 + lump * 0.3 && !(z < -7 && y < 24 && Math.abs(x) < 6);
		}, leaves);
	}

	private void trees(Mason mason) {
		for (int i = 0; i < 12; i++) {
			double angle = (i + 0.5) * Math.PI / 6;
			double sin = Math.sin(angle);
			double cos = -Math.cos(angle);
			double bow = i % 2 == 0 ? 0.25 : -0.25;
			// Up and over to the middle
			mason.branch(Shapes.bend(new Vec(sin * WIDE * 1.02, 1, Z + cos * DEEP * 1.02), new Vec(Math.sin(angle + bow) * WIDE * 1.25, 22, Z - Math.cos(angle + bow) * DEEP * 1.1),
					new Vec(sin * 3, 25, Z + cos * 3)), Shapes.taper(1.75, 0.85), BARK);
			// Roots
			for (int side = -1; side <= 1; side++) {
				double to = angle + side * 0.16;
				if (Math.abs(Math.sin(to) * WIDE * 1.3) > 5 || cos > 0) {
					mason.branch(Shapes.bend(new Vec(sin * WIDE, 5, Z + cos * DEEP), new Vec(Math.sin(to) * WIDE * 1.2, 3, Z - Math.cos(to) * DEEP * 1.2), new Vec(Math.sin(to) * WIDE * 1.36, 0, Z - Math.cos(to) * DEEP * 1.42)),
							Shapes.taper(1.1, 0.5), BARK);
				}
			}
			// Boughs that carry the leaves
			mason.branch(Shapes.bend(new Vec(sin * WIDE * 1.05, 14, Z + cos * DEEP * 1.05), new Vec(sin * WIDE * 1.3, 17, Z + cos * DEEP * 1.3), new Vec(Math.sin(angle + bow) * WIDE * 1.35, 22, Z - Math.cos(angle + bow) * DEEP * 1.35)),
					Shapes.taper(1, 0.4), BARK);
		}
	}

	private void inside(Mason mason, TemplePalette look) {
		mason.form(2, 2, (x, y, z) -> far(x, z) < 0.92, (x, y, z) -> {
			double ring = Math.hypot(x, z - Z);
			return ring > 6.6 && ring < 7.6 ? DARK_PRISMARINE.defaultBlockState() : ring > 9.5 ? MOSSY_COBBLESTONE.defaultBlockState() : look.floor().at(x, y, z);
		});
		mason.middle();
		mason.form(3, 3, (x, y, z) -> far(x, z) < 0.9 && Math.hypot(x, z - Z) > 7.6 && Math.abs(x) > 2 && mason.free(x, y, z) && Shapes.noise(x / 2.5, 1, z / 2.5) > 0.5, TemplePlan.only(MOSS_CARPET));
		// Small stones that glow, and ferns of crystal between them
		for (int side = -1; side <= 1; side += 2) {
			for (int z = -2; z <= 6; z += 8) {
				mason.box(side * 10, 3, z, side * 10, 6, z, look.stone());
				mason.set(side * 10, 5, z, look.light());
				mason.set(side * 10, 7, z, look.slab());
				mason.set(side * 9, 3, z + 4, look.light());
			}
		}
		// Antlers full of lights hang from the crown.
		int[][] lamps = {{-6, 17, 2}, {6, 17, 2}, {0, 18, -3}, {0, 18, 8}};
		for (int[] at : lamps) {
			mason.box(at[0], at[1], at[2], at[0], 25, at[2], (x, y, z) -> mason.free(x, y, z) ? IRON_CHAIN.defaultBlockState() : null);
			for (int side = -1; side <= 1; side += 2) {
				int s = side;
				mason.branch(Shapes.bend(new Vec(at[0], at[1], at[2]), new Vec(at[0] + s * 3, at[1] - 1, at[2]), new Vec(at[0] + s * 3, at[1] + 3, at[2] + s)), t -> 0, BONE);
				mason.lantern(at[0] + s * 2, at[1] - 1, at[2], SOUL_LANTERN, true);
				mason.set(at[0] + s * 2, at[1], at[2], BONE_BLOCK);
			}
			mason.set(at[0], at[1] - 1, at[2], look.light());
		}
	}

	private void skull(Mason mason, TemplePalette look) {
		mason.door(-14, -6);
		// Forehead, cheeks and the long nose that hangs over the door
		mason.ball(0, 19.5, -10, 4.4, 4.2, 4, BONE);
		mason.branch(Shapes.bend(new Vec(0, 18, -12), new Vec(0, 15, -15.5), new Vec(0, 9.5, -17)), Shapes.taper(3.4, 1.5), BONE);
		mason.ball(-3.2, 16.8, -12, 1.8, 2, 2.4, BONE);
		mason.ball(3.2, 16.8, -12, 1.8, 2, 2.4, BONE);
		// The eyes glow deep in their holes.
		for (int side = -1; side <= 1; side += 2) {
			int s = side;
			mason.form(-6, 15, -18, 6, 23, -11, (x, y, z) -> Math.hypot(x - s * 3, (y - 19) * 0.9) < 1.6, TemplePlan.only(AIR));
			mason.form(-6, 15, -11, 6, 23, -11, (x, y, z) -> Math.hypot(x - s * 3, (y - 19) * 0.9) < 2, TemplePlan.only(BLACK_CONCRETE));
			mason.box(s * 3, 19, -11, s * 3, 19, -11, look.light());
			mason.set(side, 9, -19, BLACK_CONCRETE);
			mason.set(side, 10, -19, BLACK_CONCRETE);
			mason.box(side, 9, -18, side, 10, -18, BLACK_CONCRETE);
			// Ears
			mason.branch(Shapes.bend(new Vec(s * 4, 20, -9), new Vec(s * 7, 21, -10), new Vec(s * 9, 18, -11)), Shapes.taper(1.2, 0.5), BONE);
		}
		// A mark on the forehead
		mason.form(-3, 19, -16, 3, 25, -8, (x, y, z) -> !mason.free(x, y, z) && mason.free(x, y, z - 1) && Math.abs(x) + Math.abs(y - 21) == 2, TemplePlan.only(TemplePalette.GOLD));
		mason.form(-3, 19, -16, 3, 25, -8, (x, y, z) -> !mason.free(x, y, z) && mason.free(x, y, z - 1) && Math.abs(x) + Math.abs(y - 21) < 2, TemplePlan.only(look.light()));
		mason.door(-14, -6);
		// Two trunks as door posts with roots over the way
		for (int side = -1; side <= 1; side += 2) {
			mason.branch(Shapes.bend(new Vec(side * 4, 1, -12), new Vec(side * 4.5, 8, -12), new Vec(0, 9.5, -11)), Shapes.taper(1.2, 1), BARK);
		}
		mason.door(-14, -6);
	}

	private void antlers(Mason mason, TemplePalette look) {
		for (int side = -1; side <= 1; side += 2) {
			int s = side;
			var beam = Shapes.bend(new Vec(s * 2.5, 22, -9), new Vec(s * 26, 27, -11), new Vec(s * 13, 50, -5));
			mason.branch(beam, Shapes.taper(1.7, 0.7), BONE);
			// The tines, each with a glowing tip
			double[][] tines = {{0.12, 5, 30, -19}, {0.3, 9, 37, -14}, {0.48, 12, 41, -13}, {0.62, 20, 44, -3}, {0.75, 8, 47, -10}, {0.42, 21, 33, -2}, {0.88, 20, 51, -4}};
			for (double[] tine : tines) {
				Vec from = beam.at(tine[0]);
				Vec to = new Vec(s * tine[1], tine[2], tine[3]);
				Vec pull = new Vec((from.x() + to.x()) / 2 + s * 2, from.y() * 0.6 + to.y() * 0.4, (from.z() + to.z()) / 2);
				mason.branch(Shapes.bend(from, pull, to), Shapes.taper(1.15, 0.5), BONE);
				tip(mason, look, to);
			}
			tip(mason, look, beam.at(1));
			// Moss hangs from them.
			for (int i = 3; i < 8; i++) {
				Vec at = beam.at(i / 10.0);
				int x = (int) Math.rint(at.x());
				int z = (int) Math.rint(at.z());
				int y = (int) Math.rint(at.y());
				while (y > 20 && !mason.free(x, y, z)) {
					y--;
				}
				for (int k = 0; k < 2 + Shapes.hash(i, side, 5) % 3 && mason.free(x, y - k, z); k++) {
					mason.set(x, y - k, z, Mason.leaves(SPRUCE_LEAVES).at(x, y - k, z));
				}
			}
		}
	}

	private void tip(Mason mason, TemplePalette look, Vec at) {
		int x = (int) Math.rint(at.x());
		int y = (int) Math.rint(at.y());
		int z = (int) Math.rint(at.z());
		mason.box(x, y, z, x, y + 1, z, look.light());
	}

	/** Standing stones on both sides of the way. */
	private void stones(Mason mason, TemplePalette look) {
		int[][] stones = {{-9, -18, 7}, {9, -18, 6}, {-15, -16, 5}, {15, -15, 8}, {-7, -15, 4}, {7, -15, 5}};
		for (int[] at : stones) {
			mason.box(at[0], 0, at[1], at[0] + 1, at[2], at[1] + 1, look.stone());
			mason.set(at[0] + (at[2] & 1), at[2] + 1, at[1], look.slab());
			if (at[2] > 4) {
				mason.set(at[0], at[2] - 2, at[1], look.light());
			}
		}
	}
}
