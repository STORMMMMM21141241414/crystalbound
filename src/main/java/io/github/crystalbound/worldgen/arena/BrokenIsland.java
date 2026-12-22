package io.github.crystalbound.worldgen.arena;

import static io.github.crystalbound.worldgen.arena.Shapes.*;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Void Rift: a broken island over an abyss. The pieces of its wall drift apart, and debris winds upwards around the arena. */
public final class BrokenIsland extends Exterior {
	private static final double EDGE = 101;
	private static final int BOTTOM = -38;
	private static final int WALLS = 16;
	private final Paint island = stains(5, Blocks.END_STONE, Blocks.END_STONE_BRICKS, Blocks.END_STONE, Blocks.OBSIDIAN);
	private final Paint brick = blend(Blocks.PURPUR_BLOCK, Blocks.END_STONE_BRICKS, Blocks.PURPUR_BLOCK);
	private final Paint dark = speck(blend(Blocks.OBSIDIAN, Blocks.BLACKSTONE, Blocks.CRYING_OBSIDIAN), Blocks.CRYING_OBSIDIAN, 5);
	private final Paint deep = speck(stains(5, Blocks.BLACK_CONCRETE, Blocks.OBSIDIAN, Blocks.BLACK_CONCRETE, Blocks.CRYING_OBSIDIAN), Blocks.PEARLESCENT_FROGLIGHT, 90);

	public BrokenIsland(ArenaSite site) {
		super(site, EDGE);
		for (int i = 0; i < WALLS; i++) {
			wall(i);
		}
		for (int gate = 0; gate < 4; gate++) {
			bridge(gate);
		}
		for (int i = 0; i < 46; i++) {
			debris(i);
		}
		halo();
		for (int i = 0; i < 26; i++) {
			// Spikes that grow out of the dark.
			double a = Math.PI * 2 * (i + chance(i, 1, seed)) / 26;
			if (Math.abs(Math.sin(2 * a)) > 0.25) {
				double r = 84 + 7 * chance(i, 2, seed);
				crystal(Vec.polar(r, a, BOTTOM), Vec.polar(r + 4 * (chance(i, 3, seed) - 0.5), a + 0.04, BOTTOM + 14 + 22 * chance(i, 4, seed)), 2.4, 12, dark);
			}
		}
	}

	/** A piece of the wall. The further around, the further it has drifted away. */
	private void wall(int i) {
		double a = Math.PI * 2 * (i + 0.5) / WALLS;
		// The parts beside the gates stay in place, the others fly.
		double loose = i % 2 == 0 ? (i % 4 == 0 ? 0.25 : 0.45) + 0.5 * chance(i, 5, seed) : 0.5 + 0.5 * chance(i, 5, seed);
		boolean firm = i % 4 == 0 && i != 8;
		double lift = firm ? 0 : 5 + 17 * loose;
		Frame f = Frame.out(69 + (firm ? 0 : 13 * loose), a, 3 + lift);
		double tilt = firm ? 0 : 0.5 * (chance(i, 6, seed) - 0.5);
		Frame wall = f.pitch(tilt).roll(firm ? 0 : 0.55 * (chance(i, 7, seed) - 0.5));
		double wide = 11.5;
		double high = 27 + 7 * chance(i, 8, seed);
		part(wall, -4, -12, -wide - 1, 4, high + 3, wide + 1, (u, v, w) -> {
			double ragged = 5 * noise(w / 3, i, v / 3);
			double side = Math.abs(w);
			if (side > wide - ragged * 0.6 || v > high - (i % 3 == 0 ? ragged * 2 : 0)) {
				return null;
			}
			Vec p = wall.point(u, v, w);
			int x = (int) Math.rint(p.x());
			int y = (int) Math.rint(p.y());
			int z = (int) Math.rint(p.z());
			if (v < 0) {
				// Torn off rock below.
				return firm || Math.abs(u) > 4 + v * 0.3 + ragged * 0.2 || side > wide * (1 + v / 13) ? null : island.at(x, y, z);
			}
			double window = Math.abs(Math.abs(w) - 4.6);
			double arch = v < 7 ? 9 : Math.max(0, v - 17) * 0.5;
			if (window + arch < 2.4) {
				return AIR;
			}
			if (window + arch < 3.6) {
				return Blocks.CRYING_OBSIDIAN.defaultBlockState();
			}
			boolean band = v < 2 || v > 23 && v < 25 || v > high - 2;
			boolean post = side < 1.4 || side > wide - 2.6;
			if (Math.abs(u) > (band || post ? 3 : 2)) {
				return null;
			}
			return band ? Blocks.OBSIDIAN.defaultBlockState() : post ? Blocks.PURPUR_PILLAR.defaultBlockState() : brick.at(x, y, z);
		});
	}

	private void bridge(int gate) {
		Frame f = Frame.out(0, gate * Math.PI / 2, 0);
		part(f, 72, -16, -5, 100, 3, 5, (u, v, w) -> {
			double side = Math.abs(w);
			double t = (u - 86) / 12;
			double low = -13 * Math.pow(Math.abs(t), 2.2) - 1.6;
			int top = roadAt(gate, (int) Math.rint(u));
			Vec p = f.point(u, v, w);
			int x = (int) Math.rint(p.x());
			int y = (int) Math.rint(p.y());
			int z = (int) Math.rint(p.z());
			if (y > top) {
				// What is left of the railing.
				return side > 3.6 && side < 4.5 && noise(u / 3, 2, w + gate * 9) > 0.35 && y <= top + 1 + (Math.floorMod((int) Math.rint(u), 4) == 0 ? 1 : 0) ? Blocks.PURPUR_BLOCK.defaultBlockState() : null;
			}
			return y > top + low - ragged(u, w) && side < 4.6 ? (y == top && side > 3.5 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : brick.at(x, y, z)) : null;
		});
		for (int along = 76; along <= 98; along += 22) {
			for (int side = -1; side <= 1; side += 2) {
				int low = roadAt(gate, along);
				Vec foot = f.point(along, low, 7 * side);
				Frame post = Frame.at(foot, 0);
				part(post, -2, -9, -2, 2, 17, 2, (u, v, w) -> {
					double size = v > 14 ? 1 : v > 12 || v < 2 ? 2 : 1.4;
					return Math.max(Math.abs(u), Math.abs(w)) > size ? null : (v > 14 ? Blocks.PEARLESCENT_FROGLIGHT : v > 12 ? Blocks.CRYING_OBSIDIAN : Blocks.OBSIDIAN).defaultBlockState();
				});
			}
		}
	}

	private static double ragged(double u, double w) {
		return 2.5 * noise(u / 2, 7, w / 2);
	}

	private void debris(int i) {
		double a = 0.6 + i * 0.47;
		double r = 87 + 9 * chance(i, 11, seed) - i * 0.25;
		double y = -8 + i * 1.95;
		double size = 6.2 - i * 0.075 + 2 * chance(i, 12, seed);
		Vec at = Vec.polar(r, a, y);
		if (i % 5 == 4) {
			// A lost piece of a column.
			Frame f = Frame.at(at, a + i).pitch(0.7 * chance(i, 13, seed)).roll(0.9 * chance(i, 14, seed));
			part(f, -7, -2.4, -2.4, 7, 2.4, 2.4, (u, v, w) -> Math.max(Math.abs(v), Math.abs(w)) > (Math.abs(u) > 5 ? 2.4 : 1.6) ? null : (Math.abs(u) > 5 ? Blocks.OBSIDIAN : Blocks.PURPUR_PILLAR).defaultBlockState());
			return;
		}
		part(at.x() - size, at.y() - size * 1.5, at.z() - size, at.x() + size, at.y() + size * 0.5, at.z() + size, (x, h, z) -> {
			double v = h - at.y();
			double top = 1 + 1.6 * noise(x / 3.0, i, z / 3.0);
			double wide = v > 0 ? size : size * (1 + v / (size * 1.5));
			double far = Math.hypot(x - at.x(), z - at.z()) + 2.2 * noise(x / 2.5, h / 2.5, z / 2.5) - 0.8;
			return v > top || far > wide ? null : v > top - 1 ? (i % 3 == 0 ? Blocks.PURPUR_BLOCK : Blocks.END_STONE).defaultBlockState() : hash(x, h, z) % 40 == 0 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : island.at(x, h, z);
		});
	}

	/** Pieces of a huge ring hang in the sky over the arena. */
	private void halo() {
		int pieces = 9;
		for (int i = 0; i < pieces; i++) {
			double from = Math.PI * 2 * i / pieces;
			double wide = 0.42 + 0.14 * chance(i, 15, seed);
			double lift = 74 + 7 * Math.sin(from + 1) + 5 * chance(i, 16, seed);
			double far = 52 + 3 * chance(i, 17, seed);
			curve(t -> Vec.polar(far, from + wide * t, lift + 14 * 0.42 * t * Math.cos(from + 1)), t -> 2.9, 7, dark);
			for (int k = 1; k < 4; k++) {
				Vec at = Vec.polar(far, from + wide * k / 4, lift + 14 * 0.42 * k / 4 * Math.cos(from + 1) + 2.5);
				ball(at, 1.2, 1.2, 1.2, blend(Blocks.PEARLESCENT_FROGLIGHT));
			}
		}
	}

	// ---- ground ----
	private static double inner(double x, double z) {
		return 75 + 4 * noise(x / 5, 1, z / 5);
	}

	private static double outer(double x, double z) {
		return 93 + 7 * noise(x / 7, 2, z / 7);
	}

	@Override
	protected int ring(int x, int z, double r, double a) {
		if (r < inner(x, z)) {
			int row = 2 + (int) ((r - MOAT) / 2.8);
			double broken = noise(x / 6.0, 12, z / 6.0);
			return r < 67 ? (broken > 0.72 ? 1 : row) : (int) (2 + 5 * noise(x / 4.0, 3, z / 4.0) * (r < 72 ? 1 : 0.4));
		}
		if (r > outer(x, z)) {
			return ground(r, a);
		}
		// Steep walls with ledges.
		double wall = Math.min(r - inner(x, z), outer(x, z) - r);
		return (int) Math.max(BOTTOM + 2 * noise(x / 4.0, 4, z / 4.0), -4 - Math.pow(wall, 0.9) * 14 + 9 * noise(x / 3.0, 5, z / 3.0));
	}

	/** Water and caves around the abyss stay closed. */
	@Override
	protected int foot(double r, double a) {
		return r > 68 ? BOTTOM - 3 : 0;
	}

	@Override
	protected BlockState ringBlock(int x, int y, int z, int depth, double r, double a) {
		if (y < BOTTOM + 16 * noise(x / 6.0, 8, z / 6.0) && r > 72) {
			return deep.at(x, y, z);
		}
		if (r < 67) {
			int row = 2 + (int) ((r - MOAT) / 2.8);
			return row % 3 == 0 && depth == 0 ? Blocks.PURPUR_BLOCK.defaultBlockState() : hash(x, y, z) % 43 == 0 ? look.light().defaultBlockState() : brick.at(x, y, z);
		}
		return depth < 2 ? Blocks.END_STONE.defaultBlockState() : island.at(x, y, z);
	}

	@Override
	protected boolean bridge(double along) {
		return along > 74 && along < 97;
	}

	@Override
	protected int headroom(double along, int across) {
		return along < 72 ? 13 : 7;
	}

	@Override
	protected Block stairs() {
		return Blocks.PURPUR_STAIRS;
	}

	@Override
	protected BlockState roadBlock(int x, int y, int z, int along, int across) {
		return along > 72 ? (across == 0 && along % 4 == 0 ? Blocks.CRYING_OBSIDIAN.defaultBlockState() : brick.at(x, y, z)) : super.roadBlock(x, y, z, along, across);
	}
}
