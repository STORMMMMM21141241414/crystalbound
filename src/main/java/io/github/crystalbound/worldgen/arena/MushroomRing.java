package io.github.crystalbound.worldgen.arena;

import static io.github.crystalbound.worldgen.arena.Shapes.*;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Glowshroom Hollow: giant mushrooms whose caps form a roof with a hole in the middle. The gates are hollow stems. */
public final class MushroomRing extends Exterior {
	private static final double EDGE = 77;
	private static final BlockState LIGHT = Blocks.SHROOMLIGHT.defaultBlockState();
	private static final BlockState STEM = Blocks.MUSHROOM_STEM.defaultBlockState();
	private static final BlockState VINE = Blocks.CAVE_VINES_PLANT.defaultBlockState().setValue(net.minecraft.world.level.block.CaveVines.BERRIES, true);
	private static final Block[][] CAPS = {{Blocks.WARPED_WART_BLOCK, Blocks.CYAN_WOOL, Blocks.PEARLESCENT_FROGLIGHT}, {Blocks.PURPLE_WOOL, Blocks.PURPLE_CONCRETE, Blocks.OCHRE_FROGLIGHT},
			{Blocks.RED_MUSHROOM_BLOCK, Blocks.RED_WOOL, Blocks.WHITE_WOOL}, {Blocks.WARPED_WART_BLOCK, Blocks.WARPED_WART_BLOCK, Blocks.SHROOMLIGHT}};
	private final Paint stem = speck(blend(Blocks.MUSHROOM_STEM, Blocks.WHITE_WOOL, Blocks.MUSHROOM_STEM), Blocks.PEARLESCENT_FROGLIGHT, 61);

	public MushroomRing(ArenaSite site) {
		super(site, EDGE);
		// Small ones around it, then the four gates, and the roof last.
		for (int i = 0; i < 22; i++) {
			double a = Math.PI * 2 * (i + 0.8 * chance(i, 1, seed)) / 22;
			double r = 90 + 9 * chance(i, 2, seed);
			if (Math.abs(Math.sin(2 * a)) * r > 34) {
				double high = 9 + 22 * chance(i, 3, seed);
				mushroom(Vec.polar(r, a, ground(r, a) - 2), Vec.polar(r + 2, a + 0.02, ground(r, a) + high), 1.2 + high / 16, 4 + high / 3.2, i % 4, i);
			}
		}
		for (int gate = 0; gate < 4; gate++) {
			gate(gate * Math.PI / 2, gate);
		}
		for (int i = 0; i < 8; i++) {
			double a = Math.PI / 4 * i + Math.PI / 8 + (i % 2 == 0 ? 0.1 : -0.1);
			double high = 47 + (i % 2) * 8 + 4 * chance(i, 7, seed);
			mushroom(Vec.polar(75, a, 0), Vec.polar(56, a, high), 4.6, 20, i % 2 == 0 ? 0 : i % 4 == 1 ? 1 : 2, i + 40);
		}
	}

	private void mushroom(Vec foot, Vec top, double thick, double wide, int kind, int index) {
		curve(bend(foot, new Vec(mix(foot.x(), top.x(), 0.15), mix(foot.y(), top.y(), 0.6), mix(foot.z(), top.z(), 0.15)), top), t -> thick * (1.25 - 0.45 * Math.sin(Math.PI * Math.min(1, t * 1.2)) + 0.6 * Math.pow(1 - t, 6)), 12, stem);
		cap(top, wide, wide * 0.52, kind, index);
	}

	/** A dome with a drooping rim, glowing gills on its underside and bright spots on top. */
	private void cap(Vec at, double wide, double high, int kind, int index) {
		BlockState[] states = states(CAPS[kind]);
		double droop = wide * 0.24;
		part(at.x() - wide, at.y() - droop - 2, at.z() - wide, at.x() + wide, at.y() + high, at.z() + wide, (x, y, z) -> {
			double dx = x - at.x();
			double dz = z - at.z();
			double q = Math.sqrt(dx * dx + dz * dz) / wide;
			if (q > 1) {
				return null;
			}
			double upper = high * Math.pow(1 - Math.pow(q, 2.2), 0.6) - droop * q * q * q;
			double lower = 1.5 - (droop + 1.5) * q * q * q;
			double v = y - at.y();
			if (v > upper || v < lower) {
				return null;
			}
			if (v < lower + 1.4 && q < 0.95) {
				int gills = (int) Math.max(12, wide * 2.2);
				int gill = Math.floorMod((int) Math.floor(Math.atan2(dz, dx) / (Math.PI * 2) * gills), 2);
				return gill == 0 ? (q > 0.3 && hash(x, 1, z) % 4 == 0 ? LIGHT : STEM) : v < lower + 0.7 ? null : STEM;
			}
			if (v < upper - 2.6 && q < 0.9) {
				return null;
			}
			double spot = noise(dx / 4.6 + index * 13, v / 5, dz / 4.6);
			return spot > 0.73 ? states[2] : spot < 0.3 ? states[1] : states[0];
		});
		// Threads that glow, hanging from the gills.
		for (int i = 0; i < wide * 0.9; i++) {
			double way = Math.PI * 2 * chance(index, i, 21);
			double q = 0.35 + 0.5 * chance(index, i, 22);
			int bx = (int) Math.rint(at.x() + Math.cos(way) * q * wide);
			int bz = (int) Math.rint(at.z() + Math.sin(way) * q * wide);
			int from = (int) Math.floor(at.y() + 1.5 - (droop + 1.5) * q * q * q);
			int length = 2 + (int) (7 * chance(index, i, 23));
			boolean blossom = i % 5 == 0;
			behind(bx, from - (blossom ? 0 : length), bz, bx, from, bz, (x, y, z) -> blossom ? Blocks.SPORE_BLOSSOM.defaultBlockState()
					: y == from - length ? Blocks.CAVE_VINES.defaultBlockState().setValue(net.minecraft.world.level.block.CaveVines.BERRIES, true) : VINE);
		}
	}

	/** A stem so thick that one walks through it. */
	private void gate(double a, int gate) {
		double r = 79;
		int low = 0;
		Vec foot = Vec.polar(r, a, low);
		double top = 62 + 5 * chance(gate, 8, seed);
		cap(Vec.polar(r, a, top), 25, 14, gate % 2 == 0 ? 3 : 1, gate + 70);
		part(foot.x() - 16, low - 10, foot.z() - 16, foot.x() + 16, top + 2, foot.z() + 16, (x, y, z) -> {
			double far = Math.hypot(x - foot.x(), z - foot.z());
			double v = Math.max(0, y - low);
			double fold = 0.5 * Math.sin(Math.atan2(z - foot.z(), x - foot.x()) * 14);
			double thick = 8.6 + 6 * Math.exp(-v / 4) - 2 * Math.sin(Math.PI * Math.min(1, v / top)) + fold;
			if (far > thick) {
				return null;
			}
			double hall = y < 1 || y > 24 ? 0 : 6.6 * Math.sqrt(Math.max(0, 1 - Math.pow(y / 24.0, 3)));
			if (far < hall) {
				return AIR;
			}
			return far < hall + 1.1 && y > 3 && Math.floorMod(y, 6) == 3 && hash(x, y, z) % 2 == 0 ? LIGHT : far < thick - 4 && y > 25 ? null : stem.at(x, y, z);
		});
		Frame f = Frame.out(0, a, low);
		part(f, 62, 1, -6, 97, 12, 6, (u, v, w) -> Math.hypot(w, Math.max(0, v - 5) * 0.8) < 4.8 ? AIR : null);
		// Shelves on the stem, like steps for giants.
		for (int i = 0; i < 7; i++) {
			double way = a + 2.1 * i + 1;
			double y = 17 + i * 5.5;
			Vec at = foot.add(Math.cos(way) * 7, y, Math.sin(way) * 7);
			part(at.x() - 6, y - 1, at.z() - 6, at.x() + 6, y + 1, at.z() + 6, (x, h, z) -> {
				double far = Math.hypot(x - at.x(), z - at.z());
				return far > 6 - (y - h) * 1.5 ? null : h > y ? CAPS[2][1].defaultBlockState() : h > y - 1 ? Blocks.ORANGE_WOOL.defaultBlockState() : LIGHT;
			});
		}
	}

	// ---- ground ----
	/** Stands like the shelves of a tree fungus. */
	@Override
	protected int ring(int x, int z, double r, double a) {
		return 2 + 3 * (int) Math.floor((r - MOAT) / 6.5 + 1.1 * noise(x / 7.0, 5, z / 7.0));
	}

	@Override
	protected BlockState ringBlock(int x, int y, int z, int depth, double r, double a) {
		double level = (r - MOAT) / 6.5 + 1.1 * noise(x / 7.0, 5, z / 7.0);
		double inside = level - Math.floor(level);
		if (depth == 0) {
			return inside < 0.14 ? (hash(x, 3, z) % 4 == 0 ? LIGHT : STEM) : noise(x / 3.0, 8, z / 3.0) > 0.62 ? Blocks.WARPED_NYLIUM.defaultBlockState() : Blocks.MYCELIUM.defaultBlockState();
		}
		return depth == 1 ? STEM : (depth < 4 ? Blocks.WARPED_HYPHAE : Blocks.DIRT).defaultBlockState();
	}

	@Override
	protected double land(double r, double a) {
		return 9 * (1 - smooth((r - EDGE) / 13)) * Math.min(1, Math.abs(Math.sin(2 * a)) * 2.5);
	}

	@Override
	protected BlockState soil(int x, int y, int z, int depth) {
		if (depth > 0) {
			return Blocks.DIRT.defaultBlockState();
		}
		// White threads branch out over the ground.
		double thread = Math.abs(noise(x / 9.0, 12, z / 9.0) - 0.5);
		return thread < 0.022 ? (hash(x, 5, z) % 9 == 0 ? LIGHT : STEM) : noise(x / 4.0, 8, z / 4.0) > 0.64 ? Blocks.WARPED_NYLIUM.defaultBlockState() : Blocks.MYCELIUM.defaultBlockState();
	}

	@Override
	protected BlockState roadBlock(int x, int y, int z, int along, int across) {
		boolean thread = Math.abs(across - 1.5 - 1.5 * Math.sin(along / 3.0 + (x > z ? 1 : 0))) < 0.8;
		return thread ? (along % 5 == 0 ? LIGHT : STEM) : Blocks.MYCELIUM.defaultBlockState();
	}
}
