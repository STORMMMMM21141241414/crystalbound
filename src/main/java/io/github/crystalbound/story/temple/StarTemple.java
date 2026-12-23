package io.github.crystalbound.story.temple;

import static net.minecraft.world.level.block.Blocks.*;

import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Curve;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import net.minecraft.world.level.block.state.BlockState;

/** Orrevane: an observatory that found its star too late. It hangs in the broken dome and still burns. */
final class StarTemple implements TempleDesign {
	private static final Paint DOME = Shapes.blend(WAXED_OXIDIZED_CUT_COPPER, WAXED_WEATHERED_CUT_COPPER);
	private static final Paint SKY = Shapes.speck(Shapes.blend(BLUE_CONCRETE, BLUE_TERRACOTTA), SEA_LANTERN, 31);
	private static final Paint CRUST = Shapes.blend(BLACKSTONE, SMOOTH_BASALT, MAGMA_BLOCK);
	private static final Paint EMBER = Shapes.blend(MAGMA_BLOCK, SHROOMLIGHT, ORANGE_STAINED_GLASS);
	private static final double OUTER = 13.4;
	private static final double INNER = 11.4;
	private static final int DRUM = 13;
	/** Where it came to rest. */
	private static final Vec STAR = new Vec(9.5, 21, 5);

	@Override
	public void build(TemplePlan plan, TemplePalette look) {
		Forms f = new Forms(plan);
		Paint stone = look.stone();
		f.ground(look.path());
		f.round(0, 0, 1, 1, y -> 14.4, 99, stone);
		f.round(0, 0, 2, 2, y -> 13.6, 99, stone);
		// The drum with pilasters and high windows
		f.round(0, 0, 3, DRUM, y -> OUTER, OUTER - INNER, (x, y, z) -> {
			double part = Math.atan2(x, z) / (Math.PI * 2) * 16;
			boolean pier = Math.abs(part - Math.rint(part)) < 0.16;
			return Math.hypot(x, z) <= INNER + 1 ? look.inner().at(x, y, z) : y == 3 || y == DRUM ? TemplePalette.GOLD.defaultBlockState() : pier ? look.pillar().defaultBlockState() : stone.at(x, y, z);
		});
		f.round(0, 0, DRUM + 1, DRUM + 1, y -> 14.3, 3, TemplePlan.only(TemplePalette.GOLD));
		// The dome, open along the middle
		f.blob(0, DRUM + 1, 0, 13, 13.4, 13, (x, y, z) -> {
			if (y <= DRUM + 1) {
				return null;
			}
			double far = Math.sqrt(x * x + Math.pow(y - DRUM - 1, 2) + z * z);
			double part = Math.atan2(x, z) / (Math.PI * 2) * 12;
			boolean rib = Math.abs(part - Math.rint(part)) * Math.PI * 2 / 12 * Math.hypot(x, z) < 0.6;
			if (far < 11) {
				return null;
			}
			boolean slit = Math.abs(x) <= 2 && z < 6 && y > DRUM + 3;
			boolean frame = Math.abs(x) == 3 && z < 6 || Math.abs(x) <= 2 && z == 6;
			return slit ? null : far < 11.9 ? SKY.at(x, y, z) : frame || rib ? TemplePalette.GOLD.defaultBlockState() : DOME.at(x, y, z);
		});
		wings(f, look);
		inside(f, look);
		telescope(f, look);
		star(f, look);
		door(f, look);
		f.clear();
		f.box(-1, 3, 1, 1, TemplePlan.HEIGHT, 3, AIR);
		plan.beam = 60;
	}

	/** Two small domes, one of them broken as well, and instruments beside the way. */
	private static void wings(Forms f, TemplePalette look) {
		for (int side : new int[] {-1, 1}) {
			int x = side * 15;
			f.round(x, -7, 0, 10 + side, y -> 3.6, 99, (px, y, z) -> y == 10 + side ? TemplePalette.GOLD.defaultBlockState() : Math.hypot(px - x, z + 7) > 3 && (px == x || z == -7) ? look.pillar().defaultBlockState() : look.stone().at(px, y, z));
			f.blob(x, 11 + side, -7, 3.4, 4, 3.4, (px, y, z) -> y < 11 + side ? null : DOME.at(px, y, z));
			f.box(x, 15 + side, -7, x, 17 + side, -7, TemplePalette.GOLD);
			f.set(x, 18 + side, -7, look.light());
			f.box(x, 4, -11, x, 7, -11, look.light());
			f.box(x, 4, -10, x, 7, -10, look.light());
			f.round(x, 8, 0, 6 - side, y -> 3, 99, look.stone());
			f.round(x, 8, 7 - side, 7 - side, y -> 3.4, 99, TemplePlan.only(TemplePalette.GOLD));
			f.hang(x, 7 - side, 8, 7 - side, look.light());
			// A globe in rings
			int gx = side * 8;
			f.box(gx - 1, 0, -19, gx + 1, 0, -17, look.stone());
			f.box(gx, 1, -18, gx, 3, -18, look.plain());
			for (int n = 0; n < 60; n++) {
				double angle = n * Math.PI / 30;
				ring(f, gx + Math.cos(angle) * 3.4, 7 + Math.sin(angle) * 3.4, -18);
				ring(f, gx + Math.cos(angle) * 2.6, 7 + Math.sin(angle) * 1.2, -18 + Math.sin(angle) * 2.4);
			}
			f.blob(gx, 7, -18, 1.2, 1.2, 1.2, TemplePlan.only(look.light()));
		}
	}

	private static void inside(Forms f, TemplePalette look) {
		// A star with sixteen points on the floor
		f.round(0, 0, 2, 2, y -> INNER + 0.3, 99, (x, y, z) -> {
			int k = z - TemplePlan.MIDDLE.getZ();
			double far = Math.hypot(x, k);
			double part = Math.atan2(x, k) / (Math.PI * 2) * 16;
			double off = Math.abs(part - Math.rint(part));
			boolean large = Math.floorMod((int) Math.rint(part), 2) == 0;
			double reach = large ? 12 : 8.5;
			return off < 0.5 * (1 - far / reach) + 0.04 && far < reach ? (large ? TemplePalette.GOLD : ORANGE_TERRACOTTA).defaultBlockState() : look.inner().at(x, y, z);
		});
		// Pilasters, shelves and charts between them
		for (int i = 0; i < 12; i++) {
			double angle = (i + 0.5) * Math.PI / 6;
			int x = (int) Math.round(Math.sin(angle) * 11);
			int z = (int) Math.round(Math.cos(angle) * 11);
			f.box(x, 3, z, x, DRUM, z, look.pillar());
			f.set(x, 9, z, look.light());
			double middle = i * Math.PI / 6;
			boolean shelf = i % 2 == 1;
			for (double off = -0.17; off <= 0.17; off += 0.04) {
				int px = (int) Math.round(Math.sin(middle + off) * 11.7);
				int pz = (int) Math.round(Math.cos(middle + off) * 11.7);
				if (i == 6) {
					continue;
				}
				for (int y = 3; y <= 11; y++) {
					f.set(px, y, pz, shelf ? (y % 4 == 3 ? look.pillar() : BOOKSHELF).defaultBlockState() : y == 3 || y == 11 ? TemplePalette.GOLD.defaultBlockState() : SKY.at(px, y, pz));
				}
			}
		}
		f.round(0, 0, DRUM, DRUM + 1, y -> INNER + 0.2, 1.6, TemplePlan.only(TemplePalette.GOLD));
		// Rings of an old model of the sky hang around the light.
		for (int n = 0; n < 240; n++) {
			double angle = n * Math.PI / 120;
			double c = Math.cos(angle);
			double s = Math.sin(angle);
			ring(f, c * 6, 17 + s * 2.6, 2 + s * 5.4);
			ring(f, c * 4.6 + s * 0.6, 17 + s * 4.6, 2 - s * 1.4 + c * 2);
		}
		f.set(-6, 17, 2, look.light());
		f.set(4, 20, 5, look.light());
		f.set(3, 14, -1, look.light());
	}

	private static void ring(Forms f, double x, double y, double z) {
		f.set((int) Math.round(x), (int) Math.round(y), (int) Math.round(z), TemplePalette.GOLD);
	}

	private static void telescope(Forms f, TemplePalette look) {
		// The bridge it stands on
		f.box(-10, 12, -6, 10, 12, -5, look.pillar());
		f.box(-2, 13, -6, 2, 14, -5, look.plain());
		Vec from = new Vec(0, 15, -4);
		Vec to = new Vec(0, 33, -14);
		f.line(from, new Vec(0, 25, -9.6), 1.7, Shapes.blend(WAXED_COPPER_BLOCK, WAXED_CUT_COPPER));
		f.line(new Vec(0, 25, -9.6), to, 2.4, Shapes.blend(WAXED_CUT_COPPER, WAXED_COPPER_BLOCK));
		for (double t : new double[] {0.05, 0.5, 0.97}) {
			f.blob(0, Shapes.mix(15, 33, t), Shapes.mix(-4, -14, t), t < 0.1 ? 2 : 3, 1, t < 0.1 ? 2 : 3, TemplePlan.only(TemplePalette.GOLD));
		}
		f.blob(0, 34, -14.6, 1.8, 1, 1.8, TemplePlan.only(LIGHT_BLUE_STAINED_GLASS));
	}

	private static void star(Forms f, TemplePalette look) {
		// What it has broken
		f.blob(STAR, 8, (x, y, z) -> y > DRUM - 3 && Math.sqrt(Math.pow(x - STAR.x(), 2) + Math.pow(y - STAR.y(), 2) + Math.pow(z - STAR.z(), 2)) < 5.6 + Shapes.noise(x / 2.2, y / 2.2, z / 2.2) * 3 ? TemplePlan.AIR : null);
		// The wall below it is split and glows.
		for (int y = 3; y <= DRUM + 2; y++) {
			double angle = 1.05 + Math.sin(y * 1.1) * 0.06 + (DRUM - y) * 0.012;
			for (double r = INNER - 0.6; r <= 14.6; r += 0.5) {
				int x = (int) Math.round(Math.sin(angle) * r);
				int z = (int) Math.round(Math.cos(angle) * r);
				f.set(x, y, z, r < 12.6 ? EMBER.at(x, y, z) : TemplePlan.AIR);
				if (y > 8) {
					f.set(x, y, z + 1, r < 12.6 ? EMBER.at(x, y, z + 1) : TemplePlan.AIR);
				}
			}
		}
		f.blob(STAR, 5.6, (x, y, z) -> {
			double far = Math.sqrt(Math.pow(x - STAR.x(), 2) + Math.pow(y - STAR.y(), 2) + Math.pow(z - STAR.z(), 2));
			double rough = Shapes.noise(x / 2.0, y / 2.0, z / 2.0);
			return far > 4.6 + rough ? null : far < 3.7 || rough > 0.6 ? EMBER.at(x, y, z) : CRUST.at(x, y, z);
		});
		// Its tail
		Curve tail = t -> new Vec(STAR.x() + t * 9, STAR.y() + 3 + t * 27, STAR.z() + t * 11);
		for (int i = 0; i < 90; i++) {
			double t = Math.pow(Shapes.chance(i, 1, 5), 0.8);
			Vec at = tail.at(t);
			double wide = 4.2 * (1 - t) + 0.8;
			double x = at.x() + (Shapes.chance(i, 2, 5) - 0.5) * wide * 2;
			double z = at.z() + (Shapes.chance(i, 3, 5) - 0.5) * wide * 2;
			f.blob(x, at.y(), z, t < 0.4 ? 1.1 : 0.6, t < 0.6 ? 1.5 : 0.8, t < 0.4 ? 1 : 0.6, i % 4 == 0 ? CRUST : i % 4 == 1 ? TemplePlan.only(ORANGE_STAINED_GLASS) : i % 4 == 2 ? TemplePlan.only(YELLOW_STAINED_GLASS) : EMBER);
		}
		// Pieces of the dome lie on the steps.
		for (int i = 0; i < 9; i++) {
			double angle = 0.7 + i * 0.12;
			double far = 15 + i % 3 * 1.3;
			f.blob(Math.sin(angle) * far, 1.5, Math.cos(angle) * far * 0.85, 1 + i % 2 * 0.5, 1, 1.1, i % 3 == 0 ? CRUST : DOME);
		}
	}

	private static void door(Forms f, TemplePalette look) {
		f.box(-5, 3, -13, 5, 10, -10, look.stone());
		f.box(-4, 3, -14, 4, 9, -12, AIR);
		f.entry(4, -10, look.edge(), look.floor());
		f.box(-4, 3, -10, 4, 8, -10, look.inner());
		f.box(-2, 3, -10, 2, 7, -10, TemplePalette.GOLD);
		for (int side : new int[] {-1, 1}) {
			f.box(side * 5, 1, -14, side * 5, 9, -13, look.stone());
			f.box(side * 3, 3, -13, side * 3, 8, -13, look.pillar());
			f.set(side * 4, 6, -11, look.light());
		}
		f.box(-6, 9, -15, 6, 9, -11, TemplePalette.GOLD);
		f.box(-6, 10, -15, 6, 10, -11, look.stone());
		// A half sun above
		for (int x = -5; x <= 5; x++) {
			for (int y = 0; y <= 6; y++) {
				double far = Math.hypot(x, y);
				double part = Math.atan2(x, y) / Math.PI * 8;
				if (far < 3.4 || far < 6 && Math.abs(part - Math.rint(part)) < 0.25) {
					f.set(x, 11 + y, -14, far < 2.4 ? look.light().defaultBlockState() : TemplePalette.GOLD.defaultBlockState());
				}
			}
		}
		f.box(-1, 3, -14, 1, 6, -9, AIR);
	}
}
