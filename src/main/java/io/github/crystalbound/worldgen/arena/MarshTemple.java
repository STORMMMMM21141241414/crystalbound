package io.github.crystalbound.worldgen.arena;

import static io.github.crystalbound.worldgen.arena.Shapes.*;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Mist Marsh: a temple that sinks into a swamp. One side has collapsed, and walkways of mud bricks lead through the water. */
public final class MarshTemple extends Exterior {
	private static final double EDGE = 77;
	private static final int WATER = -2;
	/** The middle of the collapsed side. */
	private static final double FALLEN = -Math.PI * 0.75;
	private static final int COLUMNS = 40;
	private final Paint stone = stains(6, Blocks.MOSSY_STONE_BRICKS, Blocks.STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.MUD_BRICKS, Blocks.MOSSY_COBBLESTONE);
	private final Paint carved = blend(Blocks.CHISELED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS);
	private final Paint mud = blend(Blocks.MUD_BRICKS, Blocks.PACKED_MUD, Blocks.MUD_BRICKS);

	public MarshTemple(ArenaSite site) {
		super(site, EDGE);
		gallery();
		tower(Math.PI / 4, 83, 76, -3, 0.03);
		tower(Math.PI * 3 / 4, 83, 62, -9, -0.12);
		tower(-Math.PI / 4, 83, 66, -6, 0.1);
		// The fourth tower broke off and lies in the water.
		Frame stump = Frame.out(80, FALLEN, -5).pitch(0.08);
		part(stump, -13, 0, -13, 13, 19, 13, (u, v, w) -> v > 11 + 7 * noise(u / 3, 1, w / 3) ? null : tier(u, v, w, 60));
		Frame lying = Frame.out(95, FALLEN + 0.12, -4).pitch(-0.1).roll(1.25);
		part(lying, -13, 16, -13, 13, 60, 13, (u, v, w) -> v < 19 + 4 * noise(u / 3, 2, w / 3) ? null : tier(u, v, w, 60));
		for (int gate = 0; gate < 4; gate++) {
			gate(Frame.out(72, gate * Math.PI / 2, 0));
			walkway(gate);
		}
		for (int i = 0; i < 34; i++) {
			double a = Math.PI * 2 * (i + chance(i, 1, seed)) / 34;
			double r = 81 + 14 * chance(i, 2, seed);
			if (Math.abs(Math.sin(a * 2)) * r > 14) {
				post(Vec.polar(r, a, 0), 3 + (int) (6 * chance(i, 3, seed)), (i & 3) * Math.PI / 2);
			}
		}
	}

	/** 1 where the temple still stands, 0 in the middle of the collapse. */
	private static double whole(double a) {
		return smooth((Math.abs(turn(a, FALLEN)) - 0.2) / 0.6);
	}

	@Override
	protected int ring(int x, int z, double r, double a) {
		int height = r < 55 ? 3 : r < 60 ? 6 : r < 65 ? 9 : 11;
		double whole = whole(a);
		double rubble = 1 + 5 * noise(x / 3.0, 7, z / 3.0) - (r - 60) * 0.25;
		return (int) Math.round(mix(rubble, height, whole));
	}

	@Override
	protected BlockState ringBlock(int x, int y, int z, int depth, double r, double a) {
		boolean edge = r < 51.5 || r >= 55 && r < 56 || r >= 60 && r < 61 || r >= 65 && r < 66;
		if (depth == 0 && edge && whole(a) == 1) {
			return look.trim().defaultBlockState();
		}
		return depth == 0 && noise(x / 5.0, 1, z / 5.0) > 0.68 ? Blocks.MOSS_BLOCK.defaultBlockState() : stone.at(x, y, z);
	}

	/** Two rows of columns under a heavy roof, open towards the inside. */
	private void gallery() {
		around(65, EDGE, 9, 34, (r, a, x, y, z) -> {
			double whole = whole(a);
			double top = 11 + whole * (16 + 22 * noise(x / 7.0, 5, z / 7.0));
			if (y > top - chance(x, y, z) * 2) {
				return null;
			}
			double turn = a / (Math.PI * 2) * COLUMNS;
			double across = (turn - Math.floor(turn) - 0.5) / COLUMNS * Math.PI * 2 * r;
			if (y < 24) {
				boolean column = Math.abs(across) < 1.5 && Math.abs(r - 67) < 1.5;
				if (column) {
					return (y == 11 || y >= 22 ? look.trim().defaultBlockState() : stone.at(x, y, z));
				}
				if (y >= 22 && Math.abs(across) < 2.6 && r < 69.4) {
					return stone.at(x, y, z);
				}
				if (r > 74) {
					double window = Math.max(Math.abs(across), Math.abs(y - 16) * 0.6);
					return window < 2 ? AIR : stone.at(x, y, z);
				}
				return null;
			}
			double arch = 24 + 9 * Math.sqrt(Math.max(0, 1 - Math.pow((r - 71) / 6.2, 2)));
			return y > arch || y < arch - 5 && y > 25 ? null : y == 25 && r < 66.5 ? look.trim().defaultBlockState() : y % 3 == 0 ? carved.at(x, y, z) : stone.at(x, y, z);
		});
	}

	/** One of the towers: many storeys that become smaller, like a bud. */
	private BlockState tier(double u, double v, double w, double height) {
		double storey = Math.floor(v / 6);
		double low = v - storey * 6;
		double t = storey * 6 / height;
		double size = 12 * Math.pow(Math.max(0, 1 - t * t), 0.75);
		size = low < 1 ? size + 0.8 : low > 4.6 ? size + 0.3 : size - 0.6;
		double far = Math.max(Math.abs(u), Math.abs(w));
		double corner = Math.abs(u) + Math.abs(w);
		if (far > size || corner > size * 1.5) {
			return null;
		}
		boolean niche = Math.min(Math.abs(u), Math.abs(w)) < Math.max(0.6, size * 0.2) && low > 1 && low < 4.2 && far > size - 1.2;
		int x = (int) Math.rint(u);
		int y = (int) Math.rint(v);
		int z = (int) Math.rint(w);
		if (niche) {
			return storey % 2 == 1 && low < 2.2 ? Blocks.VERDANT_FROGLIGHT.defaultBlockState() : Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
		}
		if (low < 1) {
			return hash(x, y, z) % 3 == 0 ? Blocks.MOSS_BLOCK.defaultBlockState() : carved.at(x, y, z);
		}
		return far < size - 3 ? Blocks.STONE_BRICKS.defaultBlockState() : stone.at(x, y, z);
	}

	private void tower(double a, double r, double height, double sunk, double tilt) {
		Frame f = Frame.out(r, a, sunk).pitch(tilt).roll(tilt * 0.6);
		part(f, -13, -6, -13, 13, height, 13, (u, v, w) -> tier(u, Math.max(0, v), w, height));
		rod(f.point(0, height - 2, 0), 1.6, f.point(0, height + 6, 0), 0.4, carved);
	}

	private void gate(Frame f) {
		part(f, -7, 1, -16, 12, 52, 16, (u, v, w) -> {
			double side = Math.abs(w);
			// A pointed opening, as builders without real arches make it.
			if (v < 13 && side < 4.6 - Math.max(0, v - 6) * 0.7) {
				return AIR;
			}
			double storey = Math.floor(v / 5);
			double low = v - storey * 5;
			double wide = storey < 3 ? 12 : 13 - (storey - 2) * 1.7;
			if (side > wide + (low < 1 ? 1 : 0) || u < -6 + storey * 0.4 || u > 11 - storey * 0.8) {
				return null;
			}
			double face = Math.hypot(w / 4.4, (v - 21) / 5.6);
			if (u > 5 && face < 1 && storey < 6) {
				return (Math.abs(side - 1.9) < 0.9 && Math.abs(v - 22.5) < 0.6 || side < 1.6 && Math.abs(v - 18) < 0.6 ? Blocks.VERDANT_FROGLIGHT : Blocks.CHISELED_STONE_BRICKS).defaultBlockState();
			}
			return low < 1 ? carved.at((int) Math.rint(u), (int) v, (int) Math.rint(w)) : stone.at((int) Math.rint(f.point(u, v, w).x()), (int) v, (int) Math.rint(f.point(u, v, w).z()));
		});
	}

	// ---- swamp ----
	/** Where the water ends, because the landscape is lower from there on. */
	private double shore(double a) {
		return Math.min(94, REACH + Math.min(0, site.rim(a) - 2));
	}

	@Override
	protected double land(double r, double a) {
		double shore = shore(a);
		if (r > shore - 3) {
			return -1;
		}
		double hill = noise(Math.cos(a) * r / 6, 3, Math.sin(a) * r / 6);
		return hill > 0.66 ? -1 : -3 - 4 * Math.min(1, (0.66 - hill) * 6);
	}

	@Override
	protected int pool(double r, double a) {
		return r > EDGE && r <= shore(a) - 1 ? WATER : super.pool(r, a);
	}

	@Override
	protected BlockState soil(int x, int y, int z, int depth) {
		return (depth > 0 ? Blocks.MUD : noise(x / 4.0, 2, z / 4.0) > 0.6 ? Blocks.MOSS_BLOCK : Blocks.MUD).defaultBlockState();
	}

	@Override
	protected Block stairs() {
		return Blocks.MUD_BRICK_STAIRS;
	}

	@Override
	protected BlockState roadBlock(int x, int y, int z, int along, int across) {
		return across == ROAD ? Blocks.MUD_BRICKS.defaultBlockState() : mud.at(x, y, z);
	}

	private void walkway(int gate) {
		double a = gate * Math.PI / 2;
		Frame f = Frame.out(0, a, 0);
		for (int along = 80; along <= 104; along += 6) {
			for (int side = -1; side <= 1; side += 2) {
				Vec foot = f.point(along, roadAt(gate, along), 4 * side);
				rod(foot.add(0, -7, 0), 0.6, foot.add(0, 1, 0), 0.6, blend(Blocks.MUD_BRICKS));
				rod(foot.add(0, 2, 0), 0.4, foot.add(0, 4, 0), 0.4, blend(Blocks.MUD_BRICK_WALL));
				single(foot.add(0, 5, 0), Blocks.LANTERN.defaultBlockState());
			}
		}
	}

	private void single(Vec at, BlockState state) {
		part(Math.rint(at.x()), Math.rint(at.y()), Math.rint(at.z()), Math.rint(at.x()), Math.rint(at.y()), Math.rint(at.z()), (x, y, z) -> state);
	}

	/** A crooked post in the water with a lantern on its arm. */
	private void post(Vec at, int height, double way) {
		Vec foot = new Vec(Math.rint(at.x()), WATER, Math.rint(at.z()));
		int dx = (int) Math.rint(Math.cos(way));
		int dz = (int) Math.rint(Math.sin(way));
		rod(foot.add(0, -6, 0), 0.4, foot.add(0, height, 0), 0.4, blend(Blocks.MANGROVE_LOG));
		rod(foot.add(dx, height, dz), 0.4, foot.add(2 * dx, height, 2 * dz), 0.4, blend(Blocks.MANGROVE_WOOD));
		single(foot.add(2 * dx, height - 1, 2 * dz), Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
		single(foot.add(0, height + 1, 0), Blocks.VERDANT_FROGLIGHT.defaultBlockState());
	}
}
