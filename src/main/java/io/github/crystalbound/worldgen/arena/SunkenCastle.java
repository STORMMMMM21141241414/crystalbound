package io.github.crystalbound.worldgen.arena;

import static io.github.crystalbound.worldgen.arena.Shapes.*;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Sunken Kingdom: the ruin of a castle that half sticks out of the sea. Stairs like shells lead out of the water. */
public final class SunkenCastle extends Exterior {
	private static final double EDGE = 77;
	private static final double PALACE = Math.PI / 4;
	private static final int DEEP = -32;
	private static final Block[] CORALS = {Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK};
	private static final Block[] FANS = {Blocks.TUBE_CORAL_FAN, Blocks.BRAIN_CORAL, Blocks.BUBBLE_CORAL, Blocks.FIRE_CORAL_FAN, Blocks.HORN_CORAL, Blocks.FIRE_CORAL, Blocks.TUBE_CORAL};
	private final Paint wall = stains(6, Blocks.PRISMARINE_BRICKS, Blocks.PRISMARINE, Blocks.PRISMARINE_BRICKS, Blocks.PRISMARINE_BRICKS, Blocks.DARK_PRISMARINE);
	private final Paint pale = stains(5, Blocks.SMOOTH_QUARTZ, Blocks.CALCITE, Blocks.DIORITE, Blocks.SMOOTH_QUARTZ, Blocks.PRISMARINE);
	private final Paint roof = blend(Blocks.DARK_PRISMARINE, Blocks.WAXED_OXIDIZED_COPPER);
	private final BlockState gold = Blocks.GOLD_BLOCK.defaultBlockState();

	public SunkenCastle(ArenaSite site) {
		super(site, EDGE);
		arcade();
		double[] heights = {50, 54, 40, 30, 17, 24, 36, 46};
		for (int i = 0; i < 8; i++) {
			if (heights[i] > 0) {
				double a = Math.PI / 4 * (i + 0.5);
				tower(Vec.polar(78, a, 0), 6.5, heights[i], i != 4 && i != 3, i);
			}
		}
		palace();
		for (int gate = 0; gate < 4; gate++) {
			shell(Frame.out(78, gate * Math.PI / 2, 0));
		}
		statue(Frame.out(91, -Math.PI * 0.75 - 0.1, -14).pitch(0.15).roll(0.5), 1);
		statue(Frame.out(90, -Math.PI / 4 + 0.05, -9).pitch(-0.9).roll(-0.35), 0.8);
		statue(Frame.out(92, Math.PI * 0.75, -8).roll(1.25), 0.8);
		for (int i = 0; i < 60; i++) {
			double a = Math.PI * 2 * chance(i, 31, seed);
			double r = 81 + 24 * chance(i, 32, seed);
			if (Math.abs(Math.sin(2 * a)) * r > 24) {
				coral(Vec.polar(r, a, ground(r, a)), i);
			}
		}
	}

	/** Up to here the wall still stands. */
	private static double ruin(double a, double x, double z) {
		return 13 + 10 * Math.cos(a - PALACE) + 20 * noise(x / 8, 5, z / 8);
	}

	/** Two storeys of arches behind the stands. */
	private void arcade() {
		around(65, EDGE, 8, 38, (r, a, x, y, z) -> {
			if (y > Math.min(33, ruin(a, x, z) + chance(x, y, z) * 2)) {
				return null;
			}
			double turn = a / (Math.PI * 2) * 48;
			double across = Math.abs(turn - Math.floor(turn) - 0.5) / 48 * Math.PI * 2 * r;
			double low = Math.floorMod(y - 9, 12);
			boolean open = low < 9 && Math.hypot(across, Math.max(0, low - 5.5)) < 3.1;
			if (r > 74.5) {
				return open && y > 20 ? AIR : y == 20 || y == 32 ? gold : y == 33 && Math.floorMod((int) Math.floor(turn * 4), 2) == 0 ? null : wall.at(x, y, z);
			}
			if (low >= 10) {
				return r < 66 && low < 11 ? gold : wall.at(x, y, z);
			}
			return r < 67 && !open ? pale.at(x, y, z) : null;
		});
	}

	private void tower(Vec at, double wide, double high, boolean whole, int index) {
		part(at.x() - wide - 3, at.y() + DEEP, at.z() - wide - 3, at.x() + wide + 3, at.y() + high + 28, at.z() + wide + 3, (x, y, z) -> {
			double dx = x - at.x();
			double dz = z - at.z();
			double far = Math.sqrt(dx * dx + dz * dz);
			double v = y - at.y();
			double foot = v < 0 ? -v * 0.12 : 0;
			if (v > high) {
				// The roof is a tall cone with a golden tip.
				double size = (wide + 2) * Math.pow(Math.max(0, 1 - (v - high) / (wide * 2.9)), 1.25);
				return !whole || far > size + 0.3 ? null : v > high + wide * 2.5 ? gold : far > size - 1.6 ? roof.at(x, y, z) : null;
			}
			if (!whole && v > high - 3 - 9 * noise(dx / 4, index, dz / 4)) {
				return null;
			}
			double thick = wide + foot + (v > high - 4 ? 1.4 : v > high - 5 ? 0.7 : 0);
			if (far > thick) {
				return null;
			}
			double angle = Math.atan2(dz, dx);
			if (far < thick - 2.2 && v > 0) {
				return null;
			}
			double slit = Math.abs(Math.IEEEremainder(angle, Math.PI / 3)) * far;
			double storey = Math.floorMod((int) v, 11);
			if (v > 6 && slit < 0.8 && storey > 4 && storey < 9) {
				return far < thick - 1.1 ? look.light().defaultBlockState() : AIR;
			}
			return storey == 0 && v > 4 ? (v > high - 12 ? gold : Blocks.DARK_PRISMARINE.defaultBlockState()) : v > high - 5 ? pale.at(x, y, z) : wall.at(x, y, z);
		});
	}

	/** The rest of the royal palace towers above everything. */
	private void palace() {
		Frame f = Frame.out(86, PALACE, 0);
		tower(f.point(2, 0, 0), 9.5, 66, true, 1);
		tower(f.point(-2, 0, 19), 6, 48, true, 2);
		tower(f.point(-2, 0, -19), 6, 43, true, 3);
		tower(f.point(8, 0, 11), 4.5, 58, true, 4);
		tower(f.point(8, 0, -11), 4.5, 54, true, 5);
		tower(f.point(-9, 0, 8), 3.2, 40, true, 6);
		tower(f.point(-9, 0, -8), 3.2, 40, true, 7);
		// A hall with high windows between them.
		part(f, -9, DEEP, -19, 7, 46, 19, (u, v, w) -> {
			double side = Math.abs(w);
			double top = 28 + (8 - Math.abs(u + 1)) * 1.7;
			if (v > top) {
				return null;
			}
			Vec p = f.point(u, v, w);
			int x = (int) Math.rint(p.x());
			int y = (int) Math.rint(p.y());
			int z = (int) Math.rint(p.z());
			if (v > 28) {
				return v > top - 2.5 ? roof.at(x, y, z) : null;
			}
			boolean front = u < -7.4 || u > 5.4;
			if (!front && v > 1) {
				return null;
			}
			double window = Math.abs(Math.IEEEremainder(side - 2.5, 5));
			double low = v - 11;
			if (low > 0 && Math.hypot(window, Math.max(0, low - 9)) < 1.7) {
				return (v % 5 < 1 ? Blocks.PRISMARINE_BRICKS : Blocks.LIGHT_BLUE_STAINED_GLASS).defaultBlockState();
			}
			return v > 26 ? gold : pale.at(x, y, z);
		});
		// Buttresses towards the arena.
		for (int side = -1; side <= 1; side += 2) {
			curve(bend(f.point(-8, 30, 13 * side), f.point(-16, 30, 14 * side), f.point(-19, 12, 15 * side)), taper(1.5, 1.8), 8, pale);
		}
	}

	/** A scallop stands over the gate, and its ribs run on in the stairs. */
	private void shell(Frame f) {
		part(f, -5, 0, -16, 5, 25, 16, (u, v, w) -> {
			double side = Math.abs(w);
			if (side < 4.2 && Math.hypot(side, Math.max(0, v - 6)) < 4.3) {
				return v < 0.5 ? null : AIR;
			}
			double far = Math.hypot(w, (v - 2) * 0.9);
			double angle = Math.atan2(w, v - 2);
			double wave = Math.cos(angle * 15);
			double edge = 16 + 1.6 * wave - 3.5 * Math.pow(Math.abs(angle) / 1.6, 4);
			double bowl = 3.4 - far * far / 48 + 0.7 * wave;
			if (far > edge || Math.abs(angle) > 1.75 || Math.abs(u - bowl) > 1.5) {
				return null;
			}
			return (far > edge - 1.4 ? Blocks.GOLD_BLOCK : wave < -0.35 ? Blocks.PINK_CONCRETE : far % 5 < 1.3 ? Blocks.PINK_TERRACOTTA : Blocks.SMOOTH_QUARTZ).defaultBlockState();
		});
		ball(f.point(0.5, 20, 0), 1.6, 1.6, 1.6, blend(Blocks.SEA_LANTERN));
	}

	/** A king with crown and trident. His feet are at the origin. */
	private void statue(Frame f, double size) {
		double s = size * 1.25;
		part(f, -7 * s, -3, -9 * s, 7 * s, 31 * s, 10 * s, (uu, vv, ww) -> {
			double u = uu / s;
			double v = vv / s;
			double w = ww / s;
			double side = Math.abs(w);
			boolean body = v < 0 ? Math.max(Math.abs(u), side) < 6
					: v < 11 ? Math.hypot(u / (4.6 - v * 0.14), w / (5 - v * 0.16)) < 1 + 0.06 * Math.sin(Math.atan2(u, w) * 9)
					: v < 19 ? Math.hypot(u / 3, w / (3.4 + (v - 11) * 0.22)) < 1
					: v < 20.5 ? Math.hypot(u, w) < 1.6 : false;
			boolean head = Math.hypot(Math.hypot(u, w), v - 22.7) < 2.8 || u > 0 && u < 3.2 && side < 2.2 - (22 - v) * 0.4 && v > 18.4 && v < 22;
			boolean crown = v > 24.4 && v < 26.4 + 1.4 * Math.cos(Math.atan2(u, w) * 5) && Math.abs(Math.hypot(u, w) - 2.5) < 0.7;
			boolean arms = Math.hypot(u - Math.max(0, 15 - v) * 0.5, side - 5.2) < 1.4 && v > 11 && v < 18.4;
			boolean staff = Math.hypot(u - 2.4, w - 6.6) < 0.8 && v < 29 || v > 25 && v < 26.4 && Math.abs(w - 6.6) < 3 && Math.abs(u - 2.4) < 0.8
					|| v > 25 && v < 30 && Math.abs(Math.abs(w - 6.6) - 2.6) < 0.7 && Math.abs(u - 2.4) < 0.8;
			if (crown || staff) {
				return staff && !crown ? Blocks.WAXED_OXIDIZED_COPPER.defaultBlockState() : gold;
			}
			Vec p = f.point(uu, vv, ww);
			return body || head || arms ? pale.at((int) Math.rint(p.x()), (int) Math.rint(p.y()), (int) Math.rint(p.z())) : null;
		});
	}

	private void coral(Vec foot, int index) {
		Paint paint = blend(CORALS[index % CORALS.length]);
		double room = Math.min(7, -7 - foot.y());
		if (room < 2) {
			return;
		}
		int arms = 3 + index % 3;
		for (int i = 0; i < arms; i++) {
			double way = Math.PI * 2 * i / arms + index;
			double high = room * (0.5 + 0.5 * chance(index, i, 33));
			curve(bend(foot, foot.add(Math.cos(way) * 1, high * 0.7, Math.sin(way)), foot.add(Math.cos(way) * 3.4, high, Math.sin(way) * 3.4)), taper(1.1, 0.6), 5, paint);
		}
	}

	// ---- ground ----
	@Override
	protected int ring(int x, int z, double r, double a) {
		int row = 2 + (int) ((r - MOAT) / 2.4);
		return r < 65 ? row : 8;
	}

	@Override
	protected BlockState ringBlock(int x, int y, int z, int depth, double r, double a) {
		int row = 2 + (int) ((r - MOAT) / 2.4);
		return depth == 0 && r < 65 && row % 3 == 0 ? pale.at(x, y, z) : depth == 0 && (int) r == 58 && hash(x, y, z) % 6 == 0 ? look.light().defaultBlockState() : wall.at(x, y, z);
	}

	@Override
	protected double land(double r, double a) {
		double fan = Math.abs(Math.IEEEremainder(a, Math.PI / 2)) * r;
		if (fan < width(r)) {
			return road(r);
		}
		return -11 - 4 * noise(Math.cos(a) * r / 6, 3, Math.sin(a) * r / 6) - Math.max(0, r - 92);
	}

	@Override
	protected BlockState soil(int x, int y, int z, int depth) {
		if (Math.min(Math.abs(x), Math.abs(z)) < width(Math.max(Math.abs(x), Math.abs(z)))) {
			return roadBlock(x, y, z, Math.max(Math.abs(x), Math.abs(z)), Math.min(Math.abs(x), Math.abs(z)));
		}
		return depth == 0 && noise(x / 4.0, 6, z / 4.0) > 0.6 ? CORALS[hash(x / 5, 1, z / 5) % CORALS.length].defaultBlockState() : super.soil(x, y, z, depth);
	}

	/** The stairs become wider towards the bottom, like a fan. */
	private static double width(double r) {
		return 4 + Math.max(0, r - 80) * 0.55;
	}

	@Override
	protected double road(double along) {
		return Math.min(0, 81 - along);
	}

	@Override
	protected int roadWidth(double along) {
		return (int) width(along);
	}

	@Override
	protected int headroom(double along, int across) {
		return along < 74 ? 9 - Math.max(0, across - 1) : along < 83 ? 6 : 12;
	}

	@Override
	protected BlockState roadBlock(int x, int y, int z, int along, int across) {
		if (along < 78) {
			return super.roadBlock(x, y, z, along, across);
		}
		int rib = (int) (across / width(along) * 5);
		return (rib % 2 == 0 ? Blocks.SMOOTH_QUARTZ : along % 3 == 0 ? Blocks.PINK_CONCRETE : Blocks.PINK_TERRACOTTA).defaultBlockState();
	}

	@Override
	protected void decorate(Canvas c, int x, int z, double r, double a) {
		int n = hash(x, 41, z);
		if (r < EDGE || n % 3 != 0 || Math.min(Math.abs(x), Math.abs(z)) < width(r) + 1) {
			return;
		}
		int y = c.ground(x, z);
		int own = r > 94 ? y : ground(r, a);
		for (int up = 1; up < 4; up++) {
			if (own + up < c.sea - 1 && c.get(x, own + up, z).is(Blocks.WATER) && c.get(x, own + up - 1, z).isSolidRender()) {
				BlockState plant = (n % 11 == 0 ? Blocks.SEA_PICKLE : FANS[n / 5 % FANS.length]).defaultBlockState();
				c.set(x, own + up, z, plant.setValue(BlockStateProperties.WATERLOGGED, true));
				return;
			}
		}
	}
}
