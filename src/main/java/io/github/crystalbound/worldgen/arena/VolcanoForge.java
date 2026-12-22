package io.github.crystalbound.worldgen.arena;

import static io.github.crystalbound.worldgen.arena.Shapes.*;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Ash Basin: the arena lies in the crater of a volcano. Lava falls down its inner wall, and four forge gates lead through the mountain. */
public final class VolcanoForge extends Exterior {
	private static final double CREST = 80;
	private static final double FOOT = 104;
	private static final int FALLS = 8;
	private final Paint rock = stains(7, Blocks.BASALT, Blocks.SMOOTH_BASALT, Blocks.BLACKSTONE, Blocks.SMOOTH_BASALT);
	private final Paint slope = stains(9, Blocks.TUFF, Blocks.COBBLED_DEEPSLATE, Blocks.TUFF, Blocks.SMOOTH_BASALT);
	private final Paint brick = blend(Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE);

	public VolcanoForge(ArenaSite site) {
		super(site, FOOT);
		for (int gate = 0; gate < 4; gate++) {
			gate(gate * Math.PI / 2);
		}
		for (int i = 0; i < 5; i++) {
			double a = Math.PI * 2 * (i + 0.7 * chance(i, seed, 1)) / 5;
			Vec top = Vec.polar(CREST, a, crest(a));
			part(top.x() - 1, top.y() - 3, top.z() - 1, top.x() + 1, top.y() + 1, top.z() + 1, (x, y, z) -> Blocks.MAGMA_BLOCK.defaultBlockState());
			part(top.x(), top.y() + 2, top.z(), top.x(), top.y() + 2, top.z(), (x, y, z) -> Blocks.CAMPFIRE.defaultBlockState()
					.setValue(net.minecraft.world.level.block.CampfireBlock.SIGNAL_FIRE, true));
		}
	}

	private double crest(double a) {
		return 47 + 7 * Math.sin(3 * a + seed % 7) + 5 * Math.sin(7 * a + seed % 5) + 3 * Math.sin(17 * a);
	}

	/** Distance along the circle to the closest lava fall. */
	private static double fall(double r, double a) {
		double turn = a / (Math.PI * 2) * FALLS - 0.5;
		return Math.abs(turn - Math.rint(turn)) / FALLS * Math.PI * 2 * r;
	}

	private int plain(int x, int z, double r, double a) {
		// Basalt columns, two blocks thick.
		double step = chance(Math.floorDiv(x + Math.floorMod(Math.floorDiv(z, 2), 2), 2), 5, Math.floorDiv(z, 2));
		if (r < 66) {
			return (int) (2 + (r - MOAT) * 0.55 + step * 3.2);
		}
		if (r < CREST) {
			double t = (r - 66) / (CREST - 66);
			return (int) (mix(11, crest(a), Math.pow(t, 0.8)) + step * 4);
		}
		double t = (r - CREST) / (FOOT - CREST);
		double low = site.join(0, FOOT, a);
		double height = mix(crest(a), low, Math.pow(t, 0.72)) + step * 1.5 * (1 - t);
		if (stream(r, a) > 0) {
			height += 1.6 * (1 - t) + 0.6;
		}
		// A square in front of every gate.
		int gate = (int) Math.min(Math.abs(x), Math.abs(z));
		if (r > 96 && gate < 17) {
			height = Math.min(height, site.join(0, r, a) + Math.max(0, gate - 9) * 3);
		}
		return (int) height;
	}

	/** Lava that ran down the slope and went cold. */
	private double stream(double r, double a) {
		return Math.sin(11 * a + 0.9 * Math.sin(r / 6.0 + 3 * a) + seed % 9) - 0.55 + (r - CREST) * 0.008;
	}

	@Override
	protected int ring(int x, int z, double r, double a) {
		int height = plain(x, z, r, a);
		return r < CREST - 1 && fall(r, a) < 2.3 ? height - 4 : height;
	}

	@Override
	protected BlockState ringBlock(int x, int y, int z, int depth, double r, double a) {
		if (r < CREST - 1 && fall(r, a) < 2.3 && depth == 0) {
			return Blocks.MAGMA_BLOCK.defaultBlockState();
		}
		if (r > CREST + 1) {
			double stream = stream(r, a);
			if (stream > 0) {
				return (stream > 0.2 && depth < 2 && noise(x / 2.5, y / 2.5, z / 2.5) > 0.62 ? Blocks.MAGMA_BLOCK : depth == 0 && stream < 0.12 ? Blocks.BASALT : Blocks.BLACKSTONE).defaultBlockState();
			}
			return slope.at(x, y, z);
		}
		if (depth < 3 && r > CREST - 5 && hash(x, y, z) % 3 == 0 || r < CREST - 5 && hash(x, y, z) % 37 == 0) {
			return Blocks.MAGMA_BLOCK.defaultBlockState();
		}
		return rock.at(x, y, z);
	}

	@Override
	protected void decorate(Canvas c, int x, int z, double r, double a) {
		if (r >= CREST - 1 || fall(r, a) >= 2.3) {
			return;
		}
		int height = ring(x, z, r, a);
		int higher = height;
		// The face of every step is covered too, so the lava runs down without a gap.
		for (int i = -1; i <= 1; i++) {
			for (int k = -1; k <= 1; k++) {
				double far = Math.hypot(x + i, z + k);
				if (far > MOAT && far < CREST - 1 && fall(far, Math.atan2(z + k, x + i)) < 2.3) {
					higher = Math.max(higher, ring(x + i, z + k, far, Math.atan2(z + k, x + i)));
				}
			}
		}
		for (int y = height + 1; y <= higher + 1; y++) {
			c.set(x, y, z, Blocks.LAVA);
		}
	}

	@Override
	protected int headroom(double along, int across) {
		return along > 98 ? 40 : 9 - Math.max(0, across - 1);
	}

	@Override
	protected Block stairs() {
		return Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS;
	}

	@Override
	protected BlockState roadBlock(int x, int y, int z, int along, int across) {
		return across == ROAD && along % 4 == 0 ? Blocks.SHROOMLIGHT.defaultBlockState() : brick.at(x, y, z);
	}

	private void gate(double a) {
		// The way through the mountain, with ribs of black stone.
		Frame f = Frame.out(0, a, 0);
		part(f, 64, 0, -6, 99, 13, 6, (u, v, w) -> {
			double arch = Math.max(Math.abs(w), Math.hypot(w, Math.max(0, v - 6)));
			boolean rib = Math.floorMod((int) Math.rint(u), 6) < 2;
			return arch > 6.2 ? null : arch > (rib ? 4.2 : 5.2) ? brick.at((int) u, (int) v, (int) w) : v < 0.5 ? null : AIR;
		});
		// The front: a wall with a gate, two chimneys and an anvil on top.
		part(f, 93, -6, -16, 99, 36, 16, (u, v, w) -> {
			double side = Math.abs(w);
			double wide = 15 - Math.max(0, v) * 0.18;
			double hole = Math.max(side, Math.hypot(side, Math.max(0, v - 6)));
			if (v > 0.5 && hole < 4.6) {
				return AIR;
			}
			if (side > wide || v > 21 && !(side > 7.5 && side < 12.5)) {
				return null;
			}
			boolean chimney = side > 7.5 && side < 12.5;
			if (chimney) {
				double ring = Math.hypot(side - 10, u - 96);
				if (v > 21 && ring > 2.9) {
					return null;
				}
				if (v > 30 && ring < 1.6) {
					return v < 33 ? Blocks.MAGMA_BLOCK.defaultBlockState() : AIR;
				}
				if (Math.floorMod((int) Math.rint(v), 9) == 4) {
					return Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
				}
				if (u > 97.4 && (v > 3 && v < 10 && Math.abs(side - 10) < 2.2 - Math.max(0, v - 7) * 0.6 || v > 13 && v < 28 && Math.abs(side - 10) < 0.6)) {
					return (v < 5 ? Blocks.MAGMA_BLOCK : Blocks.SHROOMLIGHT).defaultBlockState();
				}
			} else if (u > 98.4) {
				return null;
			}
			if (hole < 6) {
				return (Math.floorMod((int) Math.rint(v + side), 3) == 0 ? Blocks.GILDED_BLACKSTONE : Blocks.CHISELED_POLISHED_BLACKSTONE).defaultBlockState();
			}
			return v > 20 ? Blocks.POLISHED_BLACKSTONE.defaultBlockState() : brick.at((int) Math.rint(u), (int) Math.rint(v), (int) Math.rint(w));
		});
		part(f, 93, 21, -7, 99, 31, 7, (u, v, w) -> {
			double side = Math.abs(w);
			double wide = v < 23.5 ? 5 : v < 26.5 ? 2.2 : v < 28 ? 4.5 : 6.6 - (w > 0 ? Math.max(0, w - 3) * 0.2 : 0);
			double deep = v < 23.5 || v > 26.5 ? 2.6 : 1.6;
			return side <= wide && Math.abs(u - 96) <= deep ? (v > 30 ? Blocks.IRON_BLOCK : Blocks.LIGHT_GRAY_CONCRETE).defaultBlockState() : null;
		});
		for (int side = -1; side <= 1; side += 2) {
			// A bowl of embers beside the road.
			Vec bowl = f.point(103, ground(103, a) + 1, 8 * side);
			rod(bowl.add(0, -3, 0), 1.6, bowl.add(0, 3, 0), 1, brick);
			ball(bowl.add(0, 5, 0), 2.8, 2, 2.8, (x, y, z) -> (y >= bowl.y() + 5 ? Math.hypot(x - bowl.x(), z - bowl.z()) < 2 ? Blocks.MAGMA_BLOCK : Blocks.POLISHED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE).defaultBlockState());
		}
	}
}
