package io.github.crystalbound.worldgen.arena;

import static io.github.crystalbound.worldgen.arena.Shapes.*;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Crystal Forest: a giant geode that broke open. Its crystals point inwards, and splinters float over the broken edge. */
public final class OpenGeode extends Exterior {
	private static final double EDGE = 90;
	private static final double SHELL = 89;
	private static final double CENTER = 12;
	/** Here the shell is lowest, so one can look inside. */
	private static final double BROKEN = -Math.PI * 0.75;
	private final Paint outside = stains(6, Blocks.SMOOTH_BASALT, Blocks.DEEPSLATE, Blocks.SMOOTH_BASALT, Blocks.TUFF);
	private final Paint inside = stains(4, Blocks.AMETHYST_BLOCK, Blocks.BUDDING_AMETHYST, Blocks.AMETHYST_BLOCK, Blocks.PURPLE_CONCRETE);
	private final Paint[] crystals = {
			speck(blend(Blocks.AMETHYST_BLOCK, Blocks.BUDDING_AMETHYST), Blocks.PEARLESCENT_FROGLIGHT, 40),
			speck(blend(Blocks.PURPLE_STAINED_GLASS, Blocks.AMETHYST_BLOCK), Blocks.PEARLESCENT_FROGLIGHT, 14),
			speck(blend(Blocks.MAGENTA_STAINED_GLASS, Blocks.PINK_STAINED_GLASS), Blocks.PEARLESCENT_FROGLIGHT, 12),
			speck(blend(Blocks.SMOOTH_QUARTZ, Blocks.CALCITE), Blocks.PEARLESCENT_FROGLIGHT, 50)};

	public OpenGeode(ArenaSite site) {
		super(site, EDGE);
		around(60, SHELL + 1, 0, 80, (r, a, x, y, z) -> {
			double depth = SHELL + 1.5 * noise(x / 6.0, y / 6.0, z / 6.0) - Math.sqrt(r * r + (y - CENTER) * (y - CENTER));
			if (depth < 0 || depth > 9 || y > broken(a, y)) {
				return null;
			}
			return depth < 3.4 ? outside.at(x, y, z) : depth < 5 ? Blocks.CALCITE.defaultBlockState() : inside.at(x, y, z);
		});
		for (int gate = 0; gate < 4; gate++) {
			crack(gate);
		}
		grow();
		for (int i = 0; i < 34; i++) {
			splinter(i);
		}
	}

	/** The edge of the shell: long teeth, as broken stone has them. */
	private double broken(double a, double y) {
		double teeth = 0;
		for (int[] wave : new int[][] {{9, 17}, {23, 9}, {61, 4}}) {
			double turn = a / (Math.PI * 2) * wave[0] + 0.02 * y;
			int index = (int) Math.floor(turn);
			teeth += wave[1] * chance(Math.floorMod(index, wave[0]), wave[0], seed) * (1 - Math.abs(turn - index - 0.4) * 1.2);
		}
		return 34 + teeth + 14 * smooth((Math.abs(turn(a, BROKEN)) - 0.5) / 1.2) - 12 * (1 - smooth((Math.abs(turn(a, BROKEN)) - 0.2) / 0.6));
	}

	/** A gap in the shell, wide at the ground and jagged up to its top. */
	private void crack(int gate) {
		double a = gate * Math.PI / 2;
		Frame f = Frame.out(0, a, 0);
		part(f, 70, 1, -9, 93, 37, 9, (u, v, w) -> {
			double middle = 1.6 * Math.sin(v / 4 + gate) * Math.min(1, v / 9) + v * 0.05 * (gate % 2 == 0 ? 1 : -1);
			double wide = 5.4 * Math.pow(Math.max(0, 1 - v / 37), 0.7) + (Math.floorMod((int) (v / 3), 2) == 0 ? 0.8 : 0);
			return Math.abs(w - middle) < wide ? AIR : null;
		});
		for (int side = -1; side <= 1; side += 2) {
			// Crystals burst out of the crack and lean against each other.
			for (int i = 0; i < 4; i++) {
				Vec from = f.point(91 - i * 2, -2, side * (8.5 + i * 2.2));
				Vec to = f.point(100 - i * 5, 17 + i * 7, side * (6.5 + i * 3.5));
				crystal(from, to, 2.4 + i * 0.3, 6, crystals[(i + gate) % 4]);
			}
		}
	}

	private void grow() {
		// The big ones stand on the ground in front of the shell.
		for (int i = 0; i < 28; i++) {
			double a = Math.PI * 2 * (i + 0.6 * chance(i, 2, seed)) / 28;
			if (Math.abs(Math.sin(2 * a)) < 0.3) {
				continue;
			}
			double length = 24 + 20 * chance(i, 3, seed);
			double steep = 0.95 + 0.35 * chance(i, 4, seed);
			Vec from = Vec.polar(80, a, 0);
			// Tips that hang low stay outside the fighting ground.
			double reach = Math.min(length * Math.cos(steep), 80 - 54);
			crystal(from, Vec.polar(80 - reach, a + 0.12 * (chance(i, 5, seed) - 0.5), length * Math.sin(steep)), 3.2 + 2.8 * chance(i, 6, seed), 10, crystals[i % 4]);
			for (int k = 0; k < 4; k++) {
				double b = a + 0.09 * (k - 1.5);
				double r = 70 + 6 * chance(i, k, 7);
				crystal(Vec.polar(r, b, 2), Vec.polar(r - 4 + 3 * chance(i, k, 8), b + 0.05 * (k - 1.5), 9 + 7 * chance(i, k, 9)), 1.1, 3, crystals[(i + k) % 4]);
			}
		}
		// The others grow out of the shell, high above the ground.
		for (int i = 0; i < 40; i++) {
			double a = Math.PI * 2 * (i + 0.7 * chance(i, 12, seed)) / 40;
			double y = 24 + 26 * chance(i, 13, seed);
			if (y > broken(a, y) - 3) {
				continue;
			}
			double r = Math.sqrt(Math.max(0, (SHELL - 6) * (SHELL - 6) - (y - CENTER) * (y - CENTER)));
			double length = 12 + 14 * chance(i, 14, seed);
			double in = y < 38 ? Math.min(length, r - 54) : length;
			crystal(Vec.polar(r, a, y), Vec.polar(r - in, a, y + length * (0.35 + 0.3 * chance(i, 15, seed))), 1.5 + 1.8 * chance(i, 16, seed), 6, crystals[(i * 7) % 4]);
		}
	}

	/** Splinters float in a spiral, the higher the smaller. Some still have a piece of the shell. */
	private void splinter(int i) {
		double a = BROKEN - 0.7 + i * 0.55;
		double r = 84 + 16 * chance(i, 21, seed) - i * 0.5;
		double y = 34 + i * 1.5 + 10 * chance(i, 22, seed) + 10 * smooth((Math.abs(turn(a, BROKEN)) - 0.5) / 1.2);
		double size = 7 - i * 0.09;
		Vec at = Vec.polar(r, a, y);
		double lean = 0.8 * (chance(i, 23, seed) - 0.5);
		Paint paint = crystals[i % 4];
		Vec up = at.add(size * lean, size * 1.3, size * (chance(i, 24, seed) - 0.5));
		Vec down = at.add(-size * lean, -size * 1.1, 0);
		crystal(at, up, size * 0.36, size, paint);
		crystal(at, down, size * 0.36, size, paint);
		if (i % 3 == 0) {
			ball(at.add(0, -1, 0), size * 0.75, 2, size * 0.6, outside);
		}
	}

	// ---- ground ----
	@Override
	protected int ring(int x, int z, double r, double a) {
		if (r > 86) {
			return Math.max((int) (1 + 3 * noise(x / 4.0, 1, z / 4.0)), ground(r, a));
		}
		return (int) (1 + (r - MOAT) * 0.13 + 2.6 * noise(x / 3.0, 1, z / 3.0));
	}

	@Override
	protected BlockState ringBlock(int x, int y, int z, int depth, double r, double a) {
		if (r > 82) {
			return outside.at(x, y, z);
		}
		double n = noise(x / 3.0, 1, z / 3.0);
		return n > 0.62 ? inside.at(x, y, z) : n > 0.5 ? Blocks.CALCITE.defaultBlockState() : hash(x, y, z) % 31 == 0 ? look.light().defaultBlockState()
				: (hash(x, y, z) % 3 == 0 ? Blocks.QUARTZ_BRICKS : Blocks.SMOOTH_QUARTZ).defaultBlockState();
	}

	@Override
	protected double land(double r, double a) {
		return 5 * (1 - smooth((r - EDGE) / 8)) * noise(Math.cos(a) * r / 5, 4, Math.sin(a) * r / 5) * Math.min(1, Math.abs(Math.sin(2 * a)) * 3);
	}

	@Override
	protected BlockState soil(int x, int y, int z, int depth) {
		return depth == 0 && noise(x / 4.0, 5, z / 4.0) > 0.55 ? outside.at(x, y, z) : super.soil(x, y, z, depth);
	}

	@Override
	protected int headroom(double along, int across) {
		return along < 72 ? 12 : 4;
	}

	@Override
	protected Block stairs() {
		return Blocks.SMOOTH_QUARTZ_STAIRS;
	}

	@Override
	protected void decorate(Canvas c, int x, int z, double r, double a) {
		if (r < 82 && hash(x, 9, z) % 11 == 0 && Math.min(Math.abs(x), Math.abs(z)) > ROAD) {
			int y = ring(x, z, r, a) + 1;
			if (c.get(x, y, z).isAir() && c.get(x, y - 1, z).isSolidRender()) {
				c.set(x, y, z, hash(x, 2, z) % 3 == 0 ? Blocks.MEDIUM_AMETHYST_BUD : Blocks.AMETHYST_CLUSTER);
			}
		}
	}
}
