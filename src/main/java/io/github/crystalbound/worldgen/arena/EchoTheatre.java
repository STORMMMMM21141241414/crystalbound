package io.github.crystalbound.worldgen.arena;

import static io.github.crystalbound.worldgen.arena.Shapes.*;

import net.minecraft.world.level.block.BellBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BellAttachType;

/** Echo Canyon: an amphitheatre carved out of red cliffs. Eight giant horns reach over the rock, and bells hang in the arches. */
public final class EchoTheatre extends Exterior {
	private static final double SEATS = 71;
	private static final double EDGE = 96;
	private static final int HORNS = 8;
	private final Paint rock = layers(2, Blocks.RED_SANDSTONE, Blocks.TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.ORANGE_TERRACOTTA,
			Blocks.WHITE_TERRACOTTA, Blocks.TERRACOTTA, Blocks.BROWN_TERRACOTTA);
	private final Paint seats = blend(Blocks.CUT_RED_SANDSTONE, Blocks.SMOOTH_RED_SANDSTONE, Blocks.RED_SANDSTONE);
	private final Paint patina = stains(5, Blocks.WAXED_OXIDIZED_COPPER, Blocks.WAXED_OXIDIZED_CUT_COPPER, Blocks.WAXED_WEATHERED_COPPER);
	private final Paint gold = blend(Blocks.WAXED_COPPER_BLOCK, Blocks.WAXED_CUT_COPPER);

	public EchoTheatre(ArenaSite site) {
		super(site, EDGE);
		for (int gate = 0; gate < 4; gate++) {
			arches(gate);
		}
		for (int i = 0; i < HORNS; i++) {
			horn(Math.PI * 2 * (i + 0.5) / HORNS, i);
		}
	}

	/** Height of the cliff: wide mesas with a few towers. */
	private double cliff(double a, double x, double z) {
		return 26 + 9 * Math.sin(2 * a + seed % 7) + 16 * noise(x / 15, 4, z / 15);
	}

	@Override
	protected int ring(int x, int z, double r, double a) {
		if (r < SEATS) {
			return 2 + (int) ((r - MOAT) / 1.7);
		}
		double inner = 72 + 2.5 * noise(x / 4.0, 8, z / 4.0);
		double outer = 91 + 8 * noise(x / 9.0, 9, z / 9.0) - 4;
		double low = r > 80 ? site.join(0, r, a) : 14;
		double depth = Math.min((r - inner) * 9, (outer - r) * 6);
		if (depth < 0) {
			return (int) Math.floor(low + 0.5);
		}
		// Ledges, as harder layers leave them.
		double height = Math.min(cliff(a, x, z), 14 + depth);
		return (int) Math.max(low, Math.floor(height / 6) * 6 + Math.min(5, height % 6 * 1.6));
	}

	@Override
	protected BlockState ringBlock(int x, int y, int z, int depth, double r, double a) {
		if (r >= SEATS) {
			return rock.at(x, y, z);
		}
		double aisle = a / (Math.PI * 2) * 16 - 0.5;
		boolean stairs = Math.abs(aisle - Math.rint(aisle)) / 16 * Math.PI * 2 * r < 1.3;
		int row = (int) ((r - MOAT) / 1.7);
		return stairs || depth == 0 && row % 4 == 0 ? Blocks.CALCITE.defaultBlockState() : seats.at(x, y, z);
	}

	private void horn(double a, int index) {
		double lift = 4 * chance(index, 4, seed);
		Vec foot = Vec.polar(103, a, ground(103, a));
		Vec back = Vec.polar(96, a, 56 + lift);
		Vec neck = Vec.polar(80, a, 53 + lift);
		Paint banded = (x, y, z) -> patina.at(x, y, z);
		curve(bend(foot, Vec.polar(110, a, 50 + lift), back), t -> 1.6 + 1.2 * t, 14, banded);
		curve(bend(back, Vec.polar(90, a, 60 + lift), neck), t -> 2.8 + 0.8 * t, 8, banded);
		// The bell of the horn opens towards the arena.
		Frame f = Frame.at(neck, a + Math.PI).pitch(-0.22);
		int steps = 9;
		double length = 24;
		for (int i = 0; i < steps; i++) {
			double t = (double) i / steps;
			double u = (i + 1.0) / steps;
			double ra = 3.4 + 8.6 * Math.pow(t, 2.6);
			double rb = 3.4 + 8.6 * Math.pow(u, 2.6);
			boolean dark = u < 0.5;
			pipe(f.point(length * t, 0, 0), ra, f.point(length * u, 0, 0), rb, 1.5, i % 3 == 0 || i == steps - 1 ? gold : patina, dark ? blend(Blocks.BLACK_TERRACOTTA) : (x, y, z) -> AIR);
		}
		ball(foot.add(0, 1, 0), 3.4, 3, 3.4, gold);
		ball(back, 3.9, 3.9, 3.9, gold);
		// Two posts of rock carry it.
		rod(Vec.polar(84, a - 0.05, 20), 2.6, Vec.polar(82, a, 50 + lift), 1.6, rock);
	}

	private void arches(int gate) {
		double a = gate * Math.PI / 2;
		Frame f = Frame.out(0, a, 0);
		// Through the cliff.
		part(f, 71, 1, -8, 97, 17, 8, (u, v, w) -> {
			double wide = 6.5 + 1.2 * Math.sin(u / 4 + gate);
			return Math.pow(w / wide, 2) + Math.pow(v / 15.5, 2) < 1 ? AIR : null;
		});
		// Free arches in front of it, one behind the other.
		for (int i = 0; i < 2; i++) {
			double along = 98 + i * 7;
			double wide = 13 - i;
			double high = 21 - i * 5;
			int low = roadAt(gate, along);
			curve(t -> {
				double turn = Math.PI * t;
				return f.point(along + Math.sin(turn * 2) * 1.2, low - 4 + Math.sin(turn) * (high + 4), Math.cos(turn) * wide);
			}, t -> 3.4 - 1.5 * Math.sin(Math.PI * t), 18, rock);
			for (int side = -4; side <= 4; side += 8) {
				hang(f, along, low + (int) (high * Math.sqrt(1 - Math.pow(side / wide, 2))), low + 6, side);
			}
			if (i == 0) {
				greatBell(f.point(along, low + 10, 0), low + high);
			}
		}
		for (int along = 74; along <= 90; along += 4) {
			for (int side = -4; side <= 4; side += 8) {
				hang(f, along, 13, 5 + along % 3, side);
			}
		}
	}

	/** A bell as large as a house. */
	private void greatBell(Vec at, double top) {
		part(at.x() - 4, at.y(), at.z() - 4, at.x() + 4, top, at.z() + 4, (x, y, z) -> {
			double far = Math.hypot(x - at.x(), z - at.z());
			double v = y - at.y();
			double wide = v < 1 ? 3.8 : v < 5 ? 3 - v * 0.15 : v < 6 ? 1.6 : 0.5;
			return far > wide || v < 5 && far < wide - 1.2 && far > 0.8 ? null : (v < 1 ? Blocks.RAW_GOLD_BLOCK : v < 6 ? Blocks.GOLD_BLOCK : Blocks.IRON_CHAIN).defaultBlockState();
		});
	}

	/** A bell on a chain. */
	private void hang(Frame f, double u, int from, int to, double w) {
		Vec at = f.point(u, 0, w);
		int bx = (int) Math.rint(at.x());
		int bz = (int) Math.rint(at.z());
		BlockState bell = Blocks.BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT, BellAttachType.CEILING);
		behind(bx, to, bz, bx, from, bz, (x, y, z) -> y == to ? bell : Blocks.IRON_CHAIN.defaultBlockState());
	}

	@Override
	protected int headroom(double along, int across) {
		return along < 72 ? 14 : 4;
	}

	@Override
	protected Block stairs() {
		return Blocks.SMOOTH_RED_SANDSTONE_STAIRS;
	}

	@Override
	protected BlockState soil(int x, int y, int z, int depth) {
		return depth > 0 ? rock.at(x, y, z) : (noise(x / 5.0, 1, z / 5.0) > 0.6 ? Blocks.RED_SANDSTONE : Blocks.ORANGE_TERRACOTTA).defaultBlockState();
	}
}
