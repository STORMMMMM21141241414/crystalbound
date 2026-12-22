package io.github.crystalbound.worldgen.arena;

import static io.github.crystalbound.worldgen.arena.Shapes.*;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Elder Grove: twelve ancient trees that have grown together, with houses in their branches. Roots form the gates. */
public final class ElderTrees extends Exterior {
	private static final int TREES = 12;
	private static final double EDGE = 76;
	private final Paint bark = speck(stains(4, Blocks.DARK_OAK_WOOD, Blocks.DARK_OAK_WOOD, Blocks.SPRUCE_WOOD, Blocks.DARK_OAK_WOOD), Blocks.MOSS_BLOCK, 23);
	private final Paint root = speck(blend(Blocks.DARK_OAK_WOOD, Blocks.SPRUCE_WOOD), Blocks.MOSS_BLOCK, 7);
	private final Paint planks = blend(Blocks.SPRUCE_PLANKS, Blocks.STRIPPED_SPRUCE_WOOD);
	private final BlockState leaf = Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
	private final BlockState bright = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
	private final BlockState light = Blocks.SHROOMLIGHT.defaultBlockState();

	public ElderTrees(ArenaSite site) {
		super(site, EDGE);
		for (int i = 0; i < TREES; i++) {
			tree(i);
		}
		for (int i = 0; i < TREES; i++) {
			braid(i);
		}
		for (int gate = 0; gate < 4; gate++) {
			rootGate(gate * Math.PI / 2);
		}
		for (int i = 0; i < TREES; i++) {
			house(i);
		}
	}

	private static double angle(double i) {
		return Math.PI * 2 * (i + 0.5) / TREES;
	}

	private double height(int i) {
		return 60 + hash(Math.floorMod(i, TREES), 3, seed) % 12;
	}

	/** The trunk leans outwards first and then back over the arena. */
	private Curve trunk(int i) {
		double a = angle(i);
		return bend(Vec.polar(74, a, -3), Vec.polar(84, a + 0.05, 30), Vec.polar(68, a, height(i)));
	}

	private void tree(int i) {
		double a = angle(i);
		Curve trunk = trunk(i);
		curve(trunk, t -> 7.2 * (1 - 0.55 * t) + 3 * Math.pow(1 - t, 8), 16, bark);
		// Roots.
		for (int k = 0; k < 9; k++) {
			double way = a + Math.PI * 2 * (k + 0.5) / 9;
			double length = 11 + 5 * chance(i, k, seed);
			Vec from = Vec.polar(74, a, 7);
			Vec to = from.add(Math.cos(way) * length, 0, Math.sin(way) * length);
			double r = Math.hypot(to.x(), to.z());
			if (r < MOAT + 2) {
				continue;
			}
			double down = r > EDGE ? ground(r, Math.atan2(to.z(), to.x())) - 2 : 2;
			curve(bend(from, new Vec(mix(from.x(), to.x(), 0.7), 6, mix(from.z(), to.z(), 0.7)), new Vec(to.x(), down, to.z())), taper(3.4, 1), 7, root);
		}
		// Branches with their leaves. Some reach over the arena.
		double top = height(i);
		Vec end = trunk.at(1);
		for (int k = 0; k < 7; k++) {
			double way = a + Math.PI * 2 * k / 7 + chance(i, k, 9);
			double length = k == 0 ? 0 : 11 + 5 * chance(i, k, 11);
			double y = top - 2 + 9 * chance(i, k, 12) - (k > 0 ? 3 : 0);
			Vec tip = end.add(Math.cos(way) * length, y - top, Math.sin(way) * length);
			if (k > 0) {
				rod(trunk.at(0.72 + 0.04 * k), 2, tip, 1.1, bark);
			}
			crown(tip, 10 + 3 * chance(i, k, 13), 5.5);
		}
		Vec over = Vec.polar(47, a, top - 3);
		rod(trunk.at(0.85), 2.2, over, 1, bark);
		crown(over, 11, 5);
	}

	/** A cloud of leaves with holes that let the sun through. */
	private void crown(Vec at, double wide, double high) {
		behind(at.x() - wide, at.y() - high, at.z() - wide, at.x() + wide, at.y() + high, at.z() + wide, (x, y, z) -> {
			double flat = Math.hypot(x - at.x(), z - at.z()) / wide;
			double up = (y - at.y()) / high;
			double shape = flat * flat + up * up * (up < 0 ? 2.5 : 1);
			if (shape > 1 - 0.35 * noise(x / 2.5, y / 2.5, z / 2.5) || shape < 0.3) {
				return null;
			}
			if (Math.hypot(x, z) < 64 && noise(x / 5.0, 31, z / 5.0) < 0.36) {
				return null;
			}
			int n = hash(x, y, z);
			return n % 83 == 0 ? light : noise(x / 6.0, y / 4.0, z / 6.0) > 0.66 ? bright : leaf;
		});
	}

	/** Thinner trunks wind from every tree to its neighbours. */
	private void braid(int i) {
		for (int way = -1; way <= 1; way += 2) {
			double a = angle(i);
			double b = angle(i + way);
			double mid = (a + b) / 2;
			Vec from = Vec.polar(74, a, 6);
			Vec to = Vec.polar(73, b, 46);
			curve(bend(from, Vec.polar(way > 0 ? 80 : 70, mid, 24), to), t -> 2.4 - 0.6 * t, 14, root);
		}
	}

	private void rootGate(double a) {
		for (int i = 0; i < 4; i++) {
			double r = 66 + i * 8.5;
			double wide = 14 - i * 1.6;
			double high = 17 - i * 2.2;
			double low = r > EDGE ? ground(r, a) : 0;
			Frame f = Frame.out(r, a, low);
			curve(t -> f.point(3 * Math.sin(t * Math.PI * 2), Math.sin(Math.PI * t) * high - 2, Math.cos(Math.PI * t) * wide), t -> 2.7 - 0.9 * Math.sin(Math.PI * t), 16, root);
			curve(t -> f.point(-3 * Math.sin(t * Math.PI * 2), Math.sin(Math.PI * t) * (high + 3) - 2, Math.cos(Math.PI * t) * (wide + 1)), t -> 1.6, 16, root);
			Vec lamp = f.point(0, high - 4.5, 0);
			hang(lamp, 3);
		}
	}

	private void hang(Vec at, int chain) {
		int bx = (int) Math.rint(at.x());
		int by = (int) Math.rint(at.y());
		int bz = (int) Math.rint(at.z());
		BlockState lamp = Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
		behind(bx, by, bz, bx, by + chain, bz, (x, y, z) -> y == by ? lamp : Blocks.IRON_CHAIN.defaultBlockState());
	}

	private static int deck(int i) {
		return 25 + (Math.floorMod(i, TREES) * 5 % 3) * 3;
	}

	/** A round platform with a hut, and a bridge to the next tree. */
	private void house(int i) {
		int y = deck(i);
		Vec stem = trunk(i).at(y / height(i) * 0.98);
		double a = Math.atan2(stem.z(), stem.x());
		double r = Math.hypot(stem.x(), stem.z());
		double wide = 11;
		behind(stem.x() - wide, y - 1, stem.z() - wide, stem.x() + wide, y + 1, stem.z() + wide, (x, h, z) -> {
			double far = Math.hypot(x - stem.x(), z - stem.z());
			if (far > wide || h < y && far > wide - 2 && far < wide - 1) {
				return null;
			}
			return h < y ? (far < wide - 4 ? null : Blocks.STRIPPED_SPRUCE_WOOD.defaultBlockState()) : h == y ? planks.at(x, h, z)
					: far > wide - 1.1 && Math.abs(turn(Math.atan2(z - stem.z(), x - stem.x()), a + Math.PI / 2)) > 0.25
					&& Math.abs(turn(Math.atan2(z - stem.z(), x - stem.x()), a - Math.PI / 2)) > 0.25 ? Blocks.SPRUCE_FENCE.defaultBlockState() : null;
		});
		for (int k = 0; k < 6; k++) {
			double way = Math.PI * 2 * k / 6;
			rod(stem.add(0, y - 9 - stem.y(), 0), 1.2, stem.add(Math.cos(way) * (wide - 2), y - 1 - stem.y(), Math.sin(way) * (wide - 2)), 0.7, planks);
		}
		// The hut leans against the trunk, sometimes on the inside, sometimes on the outside.
		boolean inside = i % 2 == 0;
		Frame hut = Frame.at(Vec.polar(r + (inside ? -6.5 : 6.5), a, y + 1), a);
		part(hut, -4.5, 0, -5.5, 4.5, 11, 5.5, (u, v, w) -> {
			double roof = 5.5 + (5.2 - Math.abs(w)) * 0.95;
			if (v > roof) {
				return null;
			}
			if (v > roof - 1.3 && v > 4) {
				return Blocks.DARK_OAK_PLANKS.defaultBlockState();
			}
			if (Math.abs(w) > 4.3 || Math.abs(u) > 4) {
				return null;
			}
			boolean wall = Math.abs(w) > 3.3 || Math.abs(u) > 3;
			if (!wall) {
				return AIR;
			}
			if (Math.abs(w) > 3.3 && Math.abs(u) > 3) {
				return Blocks.DARK_OAK_LOG.defaultBlockState();
			}
			if (Math.abs(w) < 1 && v < 2.5 && (inside ? u > 0 : u < 0)) {
				return AIR;
			}
			return v > 2.5 && Math.abs(w) < 1 && (inside ? u < 0 : u > 0) ? light : v > 1 && v < 3.5 && Math.min(Math.abs(w), Math.abs(u)) < 1.6 ? Blocks.YELLOW_STAINED_GLASS.defaultBlockState() : Blocks.SPRUCE_PLANKS.defaultBlockState();
		});
		Vec porch = Vec.polar(r + (inside ? -10 : 10), a, y - 4);
		hang(porch, 3);
		bridge(stem, y, trunk(i + 1).at(deck(i + 1) / height(i + 1) * 0.98), deck(i + 1), wide);
	}

	private void bridge(Vec from, int y0, Vec to, int y1, double wide) {
		double yaw = Math.atan2(to.z() - from.z(), to.x() - from.x());
		double length = Math.hypot(to.x() - from.x(), to.z() - from.z());
		Frame f = Frame.at(new Vec(from.x(), 0, from.z()), yaw);
		int low = Math.min(y0, y1) - 4;
		behind(Math.min(from.x(), to.x()) - 2, low, Math.min(from.z(), to.z()) - 2, Math.max(from.x(), to.x()) + 2, Math.max(y0, y1) + 2, Math.max(from.z(), to.z()) + 2, (x, y, z) -> {
			double u = (x - from.x()) * f.m()[0] + (z - from.z()) * f.m()[2];
			double w = Math.abs((x - from.x()) * f.m()[6] + (z - from.z()) * f.m()[8]);
			if (u < wide - 1 || u > length - wide + 1 || w > 1.9) {
				return null;
			}
			double t = (u - wide + 1) / (length - wide * 2 + 2);
			int deck = (int) Math.rint(mix(y0, y1, t) - 2.6 * Math.sin(Math.PI * t));
			return y == deck ? Blocks.SPRUCE_PLANKS.defaultBlockState() : w > 1 && y == deck + 1 ? Blocks.SPRUCE_FENCE.defaultBlockState() : null;
		});
	}

	// ---- ground ----
	@Override
	protected int ring(int x, int z, double r, double a) {
		double wave = noise(x / 5.0, 2, z / 5.0);
		return (int) (2 + Math.floor((r - MOAT + wave * 3) / 5) * 2 + (r > 70 ? 1 : 0));
	}

	@Override
	protected BlockState ringBlock(int x, int y, int z, int depth, double r, double a) {
		double wave = noise(x / 5.0, 2, z / 5.0);
		double step = (r - MOAT + wave * 3) / 5;
		if (step - Math.floor(step) < 0.24) {
			return root.at(x, y, z);
		}
		return depth == 0 ? (noise(x / 4.0, 6, z / 4.0) > 0.4 ? Blocks.MOSS_BLOCK : Blocks.MOSSY_COBBLESTONE).defaultBlockState() : (depth < 3 ? Blocks.ROOTED_DIRT : Blocks.MOSSY_STONE_BRICKS).defaultBlockState();
	}

	@Override
	protected double land(double r, double a) {
		return 7 * (1 - smooth((r - EDGE) / 14)) * Math.min(1, Math.abs(Math.sin(2 * a)) * 3);
	}

	@Override
	protected BlockState soil(int x, int y, int z, int depth) {
		return depth > 0 ? Blocks.DIRT.defaultBlockState() : (noise(x / 5.0, 3, z / 5.0) > 0.5 ? Blocks.MOSS_BLOCK : Blocks.PODZOL).defaultBlockState();
	}

	@Override
	protected BlockState roadBlock(int x, int y, int z, int along, int across) {
		return (hash(x, y, z) % 5 == 0 ? Blocks.STRIPPED_DARK_OAK_WOOD : hash(x, y, z) % 3 == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.MOSSY_COBBLESTONE).defaultBlockState();
	}

	@Override
	protected Block stairs() {
		return Blocks.MOSSY_COBBLESTONE_STAIRS;
	}

	@Override
	protected void decorate(Canvas c, int x, int z, double r, double a) {
		int n = hash(x, 77, z);
		if (r < EDGE || r > 94 || n % 5 != 0 || Math.min(Math.abs(x), Math.abs(z)) < 6) {
			return;
		}
		int y = ground(r, a) + 1;
		if (c.get(x, y, z).isAir() && c.get(x, y - 1, z).is(Blocks.MOSS_BLOCK)) {
			c.set(x, y, z, n % 7 == 0 ? Blocks.FLOWERING_AZALEA : n % 3 == 0 ? Blocks.MOSS_CARPET : Blocks.FERN);
		}
	}
}
