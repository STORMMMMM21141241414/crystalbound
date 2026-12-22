package io.github.crystalbound.worldgen.arena;

import static io.github.crystalbound.worldgen.arena.Shapes.*;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Glacier Crown: a crown of ice with twelve points on top of a glacier. Tunnels of blue ice lead through it. */
public final class IceCrown extends Exterior {
	private static final int POINTS = 12;
	private static final double EDGE = 101;
	/** Here a frozen waterfall drops over the edge of the glacier. */
	private static final double FALL = -Math.PI * 0.75;
	private final Paint ice = stains(6, Blocks.PACKED_ICE, Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.PACKED_ICE);
	private final Paint blue = stains(5, Blocks.BLUE_ICE, Blocks.BLUE_ICE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.BLUE_ICE);
	private final Paint strata = layers(3, Blocks.PACKED_ICE, Blocks.SNOW_BLOCK, Blocks.PACKED_ICE, Blocks.BLUE_ICE);

	public IceCrown(ArenaSite site) {
		super(site, EDGE);
		for (int gate = 0; gate < 4; gate++) {
			tunnel(gate * Math.PI / 2);
		}
		crown();
		waterfall();
	}

	/** The band of the crown with its jewels, and the points on top. */
	private void crown() {
		around(67, 77, 0, 23, (r, a, x, y, z) -> {
			double bulge = y < 3 || y > 19 ? 4.6 : 3.4;
			if (Math.abs(r - 72) > bulge) {
				return null;
			}
			if (y == 3 || y == 19 || y > 21) {
				return Blocks.SNOW_BLOCK.defaultBlockState();
			}
			double turn = a / (Math.PI * 2) * POINTS * 2;
			double across = Math.abs(turn - Math.rint(turn)) / POINTS / 2 * Math.PI * 2 * r;
			boolean large = Math.floorMod((int) Math.rint(turn), 2) == 1;
			double jewel = across + Math.abs(y - 11) * 0.8;
			if (Math.abs(r - 72) > 2.4 && jewel < (large ? 5.6 : 3.4)) {
				return (jewel < (large ? 2.6 : 1.4) ? Blocks.SEA_LANTERN : jewel < (large ? 4.4 : 2.4) ? Blocks.LIGHT_BLUE_STAINED_GLASS : Blocks.SNOW_BLOCK).defaultBlockState();
			}
			return blue.at(x, y, z);
		});
		for (int i = 0; i < POINTS; i++) {
			double a = Math.PI * 2 * (i + 0.5) / POINTS;
			boolean tall = i % 2 == 0;
			double high = (tall ? 66 : 48) + 5 * chance(i, 1, seed);
			double base = 17.5;
			Frame leaning = Frame.out(72, a, 21).pitch(-0.11);
			part(leaning, -7, 0, -base, 7, high, base, (u, v, w) -> {
				double t = Math.min(1, v / high);
				// Curved sides like on a royal crown.
				double wide = base * Math.pow(1 - t, 1.5) + 2.6 * (1 - t) * t * 4 + 0.4;
				double side = Math.abs(w) / wide;
				if (side > 1) {
					return null;
				}
				double thick = 0.8 + (1 - side) * (5.2 - 3.6 * t);
				if (Math.abs(u) > thick) {
					return null;
				}
				Vec p = leaning.point(u, v, w);
				int x = (int) Math.rint(p.x());
				int y = (int) Math.rint(p.y());
				int z = (int) Math.rint(p.z());
				double cold = t + 0.16 * (noise(x / 4.0, y / 4.0, z / 4.0) - 0.5);
				if (side > 0.86 && t < 0.9) {
					return Blocks.SNOW_BLOCK.defaultBlockState();
				}
				return cold < 0.32 ? blue.at(x, y, z) : cold < 0.66 ? ice.at(x, y, z) : cold < 0.8 ? Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState() : Blocks.SNOW_BLOCK.defaultBlockState();
			});
			Vec tip = leaning.point(0, high + 1, 0);
			ball(tip, 3.4, 3.4, 3.4, (x, y, z) -> (Math.hypot(Math.hypot(x - tip.x(), z - tip.z()), y - tip.y()) < 2 ? Blocks.SEA_LANTERN : Blocks.LIGHT_BLUE_STAINED_GLASS).defaultBlockState());
		}
	}

	/** Thickness of the glacier above the floor of the arena. */
	private double glacier(double x, double z, double r, double a) {
		double high = 13 + 4 * noise(x / 13, 2, z / 13);
		double near = Math.abs(turn(a, FALL));
		return high + 13 * (1 - smooth((near * r - 9) / 16));
	}

	private double outline(double x, double z, double a) {
		return 93 + 7 * noise(x / 9, 6, z / 9) - 2 * smooth(1 - Math.abs(turn(a, FALL)) * 6);
	}

	@Override
	protected int ring(int x, int z, double r, double a) {
		if (r < 68) {
			int row = (int) ((r - MOAT) / 4.4);
			return 2 + row * 2 + (noise(x / 3.0, 4, z / 3.0) > 0.6 ? 1 : 0);
		}
		int land = ground(r, a);
		double out = outline(x, z, a);
		if (r > out) {
			return land;
		}
		double high = Math.min(glacier(x, z, r, a), 8 + (out - r) * 5);
		// Crevasses.
		double crack = Math.abs(noise(x / 11.0, 9, z / 11.0) - 0.5);
		if (crack < 0.02 && r > 80 && r < out - 2) {
			high -= 6;
		}
		return Math.max(land, (int) high);
	}

	@Override
	protected BlockState ringBlock(int x, int y, int z, int depth, double r, double a) {
		if (r < 68) {
			double row = (r - MOAT) / 4.4;
			return row - Math.floor(row) < 0.25 ? blue.at(x, y, z) : depth == 0 ? Blocks.SNOW_BLOCK.defaultBlockState() : ice.at(x, y, z);
		}
		return depth < 2 ? Blocks.SNOW_BLOCK.defaultBlockState() : strata.at(x, y, z);
	}

	private void tunnel(double a) {
		Frame f = Frame.out(0, a, 0);
		part(f, 66, -2, -9, 103, 17, 9, (u, v, w) -> {
			double wave = 0.6 * Math.sin(u / 3) + 0.4 * Math.sin(u / 1.7 + a);
			double far = Math.hypot(w, (v - 3) * 0.85);
			double hole = 5.6 + wave;
			if (far < hole) {
				return v < 0.5 ? null : AIR;
			}
			if (far > hole + 2.6 + (u > 97 ? 1.2 : 0) || v < 0) {
				return null;
			}
			Vec p = f.point(u, v, w);
			int x = (int) Math.rint(p.x());
			int y = (int) Math.rint(p.y());
			int z = (int) Math.rint(p.z());
			return Math.floorMod((int) Math.rint(u), 7) == 0 && far < hole + 1.2 && Math.abs(Math.abs(w) - v) < 1.4 ? Blocks.SEA_LANTERN.defaultBlockState() : blue.at(x, y, z);
		});
		// Icicles over the mouth.
		for (int i = -4; i <= 4; i++) {
			double top = 3 + 6.4 * Math.sqrt(1 - Math.pow(i / 6.4, 2)) / 0.85;
			double length = 2 + 2.5 * chance(i + 9, 5, (int) (a * 10));
			rod(f.point(102, top + 1.5, i), 1, f.point(102, Math.max(5, top - length), i), 0.2, ice);
		}
		for (int side = -1; side <= 1; side += 2) {
			double r = 104;
			double low = ground(r, a + side * 0.08);
			crystal(f.point(r, low - 2, 8.5 * side), f.point(r + 1, low + 17, 10.5 * side), 2, 7, blue);
			crystal(f.point(r - 2, low - 2, 12 * side), f.point(r - 1, low + 11, 15 * side), 1.6, 5, ice);
		}
	}

	/** Ice that once was a river: it leaves the crown, runs over the glacier and falls in thick curtains. */
	private void waterfall() {
		Frame f = Frame.out(0, FALL, 0);
		part(f, 74, 14, -9, 96, 36, 9, (u, v, w) -> {
			double top = 26 + 5 * (1 - smooth((u - 74) / 12)) - w * w * 0.03;
			double wide = 6.5 + 1.2 * Math.sin(u / 3);
			return Math.abs(w) > wide || v > top || v < top - 3 ? null : (Math.floorMod((int) Math.rint(w * 1.3 + Math.sin(u / 4) * 2), 4) == 0 ? Blocks.LIGHT_BLUE_STAINED_GLASS : Blocks.BLUE_ICE).defaultBlockState();
		});
		for (int layer = 0; layer < 3; layer++) {
			int count = 11 - layer * 2;
			for (int i = 0; i < count; i++) {
				double w = (i - (count - 1) / 2.0) * 1.75;
				double u = 94.5 + layer * 2.2 + 1.2 * Math.cos(w / 3) - Math.abs(w) * 0.15;
				double low = ground(Math.min(REACH, u), FALL) - 2;
				double top = 27 - layer * 7 - 4 * chance(i, layer, 7) - Math.abs(w) * 0.3;
				double thick = 1.1 + 0.8 * chance(i, layer, 8);
				Paint paint = (i + layer) % 3 == 0 ? blend(Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.PACKED_ICE) : (i + layer) % 3 == 1 ? blue : ice;
				curve(bend(f.point(u - 3, top, w), f.point(u + 0.4, top + 1, w), f.point(u + 0.4, top - 5, w)), taper(thick, thick), 4, paint);
				rod(f.point(u + 0.4, top - 5, w), thick, f.point(u + 1, low, w * 1.15), thick * 1.5, paint);
			}
		}
		double low = ground(101, FALL);
		ball(f.point(101, low, 0), 7, 1.6, 13, blend(Blocks.PACKED_ICE, Blocks.SNOW_BLOCK, Blocks.BLUE_ICE));
	}

	@Override
	protected BlockState soil(int x, int y, int z, int depth) {
		return depth == 0 ? (noise(x / 6.0, 3, z / 6.0) > 0.66 ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK).defaultBlockState() : Blocks.PACKED_ICE.defaultBlockState();
	}

	@Override
	protected int headroom(double along, int across) {
		return along > 100 ? 12 : 6 - Math.max(0, across - 2);
	}

	@Override
	protected Block stairs() {
		return Blocks.POLISHED_DIORITE_STAIRS;
	}

	@Override
	protected BlockState roadBlock(int x, int y, int z, int along, int across) {
		return (across == ROAD ? Blocks.BLUE_ICE : hash(x, y, z) % 4 == 0 ? Blocks.SNOW_BLOCK : Blocks.POLISHED_DIORITE).defaultBlockState();
	}
}
