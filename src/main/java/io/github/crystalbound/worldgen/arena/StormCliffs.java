package io.github.crystalbound.worldgen.arena;

import static io.github.crystalbound.worldgen.arena.Shapes.*;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Storm Reef: needles of rock with lightning rods, the ruin of a lighthouse and wrecks at the cliffs. Hanging bridges cross the surf. */
public final class StormCliffs extends Exterior {
	private static final double EDGE = 92;
	private static final int DEEP = -34;
	private static final int NEEDLES = 18;
	private static final double LIGHTHOUSE = Math.PI / 4 + 0.05;
	/** The bridges hang between these distances. */
	private static final double NEAR = 78;
	private static final double FAR = 97;
	private final Paint rock = stains(6, Blocks.DEEPSLATE, Blocks.TUFF, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE, Blocks.STONE);
	private final Paint band = layers(3, Blocks.DEEPSLATE, Blocks.DEEPSLATE, Blocks.TUFF, Blocks.COBBLED_DEEPSLATE);
	private final Paint tiles = blend(Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_BRICKS);
	private final Paint hull = blend(Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.STRIPPED_SPRUCE_WOOD);

	public StormCliffs(ArenaSite site) {
		super(site, EDGE);
		for (int i = 0; i < NEEDLES; i++) {
			double a = Math.PI * 2 * (i + 0.5) / NEEDLES;
			if (Math.abs(turn(a, LIGHTHOUSE)) > 0.25 && Math.abs(Math.IEEEremainder(a, Math.PI / 2)) > 0.12) {
				needle(a + 0.1 * (chance(i, 1, seed) - 0.5), 78 + 5 * chance(i, 2, seed), 34 + 50 * chance(i, 3, seed), i);
			}
		}
		lighthouse();
		wreck(Frame.out(99, -Math.PI * 0.75, -7).pitch(0).roll(0), 1);
		wreck(Frame.out(98, Math.PI * 0.75, -6), 2);
		wreck(Frame.out(97, -Math.PI / 4, -8), 3);
		for (int gate = 0; gate < 4; gate++) {
			bridge(gate);
		}
		for (int i = 0; i < 26; i++) {
			// Rocks in the surf.
			double a = Math.PI * 2 * (i + chance(i, 21, seed)) / 26;
			double r = 95 + 10 * chance(i, 22, seed);
			if (Math.abs(Math.sin(2 * a)) * r > 40 && Math.abs(Math.sin(2 * a)) < 0.93) {
				rod(Vec.polar(r, a, DEEP), 5, Vec.polar(r - 1, a, -5 + 11 * chance(i, 23, seed)), 1, rock);
			}
		}
	}

	private void needle(double a, double r, double high, int index) {
		double lean = 0.12 * (chance(index, 4, seed) - 0.5);
		Vec top = Vec.polar(r + 3, a + lean, high);
		double thick = 6.2 + 1.6 * chance(index, 5, seed);
		int steps = 14;
		for (int i = 0; i < steps; i++) {
			double t = (double) i / steps;
			double u = (i + 1.0) / steps;
			// Every piece is a little wider at its foot than the end of the one below, which looks like broken rock.
			double shift = 1.6 * (chance(index, i, 6) - 0.5);
			Vec from = Vec.polar(mix(r, r + 3, t) + shift, a + lean * t, mix(-8, high, t));
			Vec to = Vec.polar(mix(r, r + 3, u) + shift, a + lean * u, mix(-8, high, u));
			rod(from, thick * (1 - 0.86 * t) + 0.7, to, thick * (1 - 0.86 * u) + 0.2, band);
		}
		for (int k = 0; k < 2; k++) {
			double b = a + (k == 0 ? 0.09 : -0.09);
			rod(Vec.polar(r - 1 + 5 * k, b, -8), 4.6, Vec.polar(r + 3 * k, b, high * (0.35 + 0.25 * chance(index, k, 7))), 0.8, rock);
		}
		// Copper around the tip, and a rod that calls the lightning.
		int x = (int) Math.rint(top.x());
		int y = (int) Math.rint(top.y());
		int z = (int) Math.rint(top.z());
		part(x - 1, y - 4, z - 1, x + 1, y + 1, z + 1, (i, h, k) -> h > y - 1 && (i != x || k != z) ? null : (h % 2 == 0 ? Blocks.WAXED_CUT_COPPER : Blocks.WAXED_COPPER_BLOCK).defaultBlockState());
		part(x, y + 2, z, x, y + 8, z, (i, h, k) -> (h == y + 8 ? Blocks.WAXED_LIGHTNING_ROD : h == y + 2 ? Blocks.SEA_LANTERN : Blocks.WAXED_COPPER_BLOCK).defaultBlockState());
	}

	private void lighthouse() {
		double high = 74;
		Vec at = Vec.polar(84, LIGHTHOUSE, 0);
		Vec inner = Vec.polar(1, LIGHTHOUSE + Math.PI, 0);
		rod(at.add(0, DEEP, 0), 17, at.add(0, 10, 0), 11, rock);
		part(at.x() - 12, 6, at.z() - 12, at.x() + 12, high + 20, at.z() + 12, (x, y, z) -> {
			double dx = x - at.x();
			double dz = z - at.z();
			double far = Math.sqrt(dx * dx + dz * dz);
			double v = y;
			double wide = 9 - 3.4 * v / high;
			// The side towards the arena has fallen down in the upper half.
			double open = (dx * inner.x() + dz * inner.z()) / Math.max(1, far);
			double hole = 0.62 + 0.5 * noise(x / 3.0, y / 3.0, z / 3.0) - 0.5 * smooth((v - 30) / 25);
			boolean gone = v > 30 && v < high - 3 && open > hole;
			if (v > high) {
				double w = v - high;
				if (w < 1.5) {
					return far < 9.4 ? (far > 8.4 ? Blocks.WAXED_OXIDIZED_COPPER : Blocks.POLISHED_DEEPSLATE).defaultBlockState() : null;
				}
				if (w < 9) {
					return far < 2.6 ? Blocks.SEA_LANTERN.defaultBlockState() : far > 4.2 && far < 5.4 && open < 0.5
							? (Math.abs(Math.IEEEremainder(Math.atan2(dz, dx), Math.PI / 4)) < 0.16 ? Blocks.WAXED_OXIDIZED_COPPER : Blocks.YELLOW_STAINED_GLASS).defaultBlockState() : null;
				}
				double dome = 6.4 * Math.sqrt(Math.max(0, 1 - Math.pow((w - 9) / 7, 2)));
				return far < dome && far > dome - 1.8 && open < 0.55 ? Blocks.WAXED_OXIDIZED_COPPER.defaultBlockState() : w > 15 && far < 0.8 ? Blocks.WAXED_COPPER_BLOCK.defaultBlockState() : null;
			}
			if (far > wide || gone && far > wide - 2) {
				return null;
			}
			if (far < wide - 2) {
				// A winding stair.
				double stair = Math.floorMod((int) Math.floor(v - Math.atan2(dz, dx) / (Math.PI * 2) * 9), 9);
				return far < 1 ? tiles.at(x, y, z) : stair < 1.2 ? Blocks.SPRUCE_PLANKS.defaultBlockState() : null;
			}
			double window = Math.abs(Math.IEEEremainder(Math.atan2(dz, dx) + Math.floor(v / 16) * 0.8, Math.PI / 2)) * far;
			if (window < 0.9 && v % 16 > 8 && v % 16 < 12) {
				return Blocks.YELLOW_STAINED_GLASS.defaultBlockState();
			}
			return Math.floor(v / 12) % 2 == 0 ? (hash(x, y, z) % 6 == 0 ? Blocks.DIORITE : Blocks.CALCITE).defaultBlockState() : (hash(x, y, z) % 5 == 0 ? Blocks.TERRACOTTA : Blocks.RED_TERRACOTTA).defaultBlockState();
		});
		// Its fallen stones lie on the wall.
		for (int i = 0; i < 9; i++) {
			Vec stone = Vec.polar(70 + 6 * chance(i, 31, seed), LIGHTHOUSE + 0.35 * (chance(i, 32, seed) - 0.5), 11 + 4 * chance(i, 33, seed));
			ball(stone, 2.2, 1.8, 2.2, blend(Blocks.CALCITE, Blocks.RED_TERRACOTTA));
		}
	}

	/** A sailing ship that ran onto the rocks. {@code index} decides how it lies there. */
	private void wreck(Frame place, int index) {
		double yaw = Math.atan2(place.z(), place.x()) + Math.PI / 2 + (index - 2) * 0.35;
		Frame f = Frame.at(new Vec(place.x(), place.y(), place.z()), yaw).pitch(index == 1 ? 0.2 : index == 2 ? -0.32 : 0.1).roll(index == 1 ? -0.3 : index == 2 ? 0.25 : -0.65);
		double half = 17;
		part(f, -half, -5, -7, half + 3, 9, 7, (u, v, w) -> {
			double t = u / half;
			double side = Math.abs(w);
			double beam = 6.2 * Math.pow(Math.max(0, 1 - Math.pow(Math.abs(Math.max(t, -0.9 + 0.2 * t)), 2.6)), 0.7);
			double deck = 4 + 2.4 * t * t + (u < -9 ? 3 : 0) + (u > 12 ? 1.5 : 0);
			double wide = beam * Math.pow(Math.clamp((v + 5) / 6.5, 0, 1), 0.55);
			if (v > deck + 1 || side > wide) {
				return null;
			}
			// A large hole in the side.
			if (Math.hypot(u - 3, (v - 1) * 1.2) < 4.2 + noise(u, v, 3) * 1.6 && w > 0 || noise(u / 2.5, v / 2.5, w / 2.5 + index) > 0.79) {
				return null;
			}
			boolean skin = side > wide - 1.3 || v < -3.8;
			Vec p = f.point(u, v, w);
			if (skin) {
				return Math.floorMod((int) Math.rint(u), 5) == 0 ? Blocks.DARK_OAK_WOOD.defaultBlockState() : hull.at((int) Math.rint(p.x()), (int) Math.rint(p.y()), (int) Math.rint(p.z()));
			}
			return v > deck - 1 && v <= deck ? Blocks.SPRUCE_PLANKS.defaultBlockState() : null;
		});
		rod(f.point(half - 1, 6, 0), 0.9, f.point(half + 8, 11, 0), 0.5, blend(Blocks.DARK_OAK_WOOD));
		for (int i = 0; i < 2; i++) {
			double u = -6 + 12 * i;
			double high = i == index % 2 ? 26 : 13;
			rod(f.point(u, 0, 0), 1.1, f.point(u, high, 0), 0.7, blend(Blocks.STRIPPED_SPRUCE_WOOD));
			if (high > 20) {
				rod(f.point(u, 22, -8), 0.7, f.point(u, 22, 8), 0.7, blend(Blocks.DARK_OAK_WOOD));
				rod(f.point(u, 12, -9), 0.7, f.point(u, 12, 9), 0.7, blend(Blocks.DARK_OAK_WOOD));
				int which = index;
				part(f, u - 1, 12, -8, u + 3, 22, 8, (a, v, w) -> {
					double belly = u + 2 * Math.sin(Math.PI * (v - 12) / 10);
					return Math.abs(a - belly) < 0.8 && noise(v / 2.5, which, w / 2.5) < 0.62 ? Blocks.WHITE_WOOL.defaultBlockState() : null;
				});
			}
		}
	}

	private void bridge(int gate) {
		Frame f = Frame.out(0, gate * Math.PI / 2, 0);
		// The rock at the far end, with steps down to the water.
		part(f, FAR - 3, DEEP, -13, REACH, 1, 13, (u, v, w) -> {
			Vec p = f.point(u, v, w);
			int x = (int) Math.rint(p.x());
			int y = (int) Math.rint(p.y());
			int z = (int) Math.rint(p.z());
			double wide = 7.5 + 2.5 * noise(x / 3.0, y / 4.0, z / 3.0) - v * 0.08;
			double far = Math.hypot(Math.max(0, FAR + 3 - u) * 1.6, w);
			return far < wide && y <= Math.min(0, roadAt(gate, (int) Math.rint(u)) + Math.max(0, (int) (Math.abs(w) - 4))) ? rock.at(x, y, z) : null;
		});
		for (int side = -1; side <= 1; side += 2) {
			for (double along : new double[] {NEAR - 1, FAR + 1}) {
				Vec foot = f.point(along, -1, 5 * side);
				Frame post = Frame.at(foot, 0);
				part(post, -1, 0, -1, 1, 13, 1, (u, v, w) -> v > 12 ? Blocks.SEA_LANTERN.defaultBlockState() : v > 10 && Math.abs(u) + Math.abs(w) > 1 ? null : (v > 9 ? Blocks.WAXED_CUT_COPPER : Blocks.DARK_OAK_WOOD).defaultBlockState());
			}
			double across = 4.6 * side;
			// Ropes, with chains down to the planks.
			curve(t -> f.point(mix(NEAR - 1, FAR + 1, t), 11 - 8.4 * 4 * t * (1 - t), across), t -> 0.75, 24, blend(Blocks.DARK_OAK_WOOD));
			for (int along = (int) NEAR + 1; along < FAR; along += 2) {
				Vec at = f.point(along, 0, 4 * side);
				double t = (along - NEAR + 1) / (FAR - NEAR + 2);
				int deck = roadAt(gate, along);
				int bx = (int) Math.rint(at.x());
				int bz = (int) Math.rint(at.z());
				int top = (int) (11 - 8.4 * 4 * t * (1 - t));
				behind(bx, deck, bz, bx, Math.max(deck + 1, top), bz, (x, y, z) -> (y == deck ? Blocks.DARK_OAK_WOOD : y == deck + 1 ? Blocks.DARK_OAK_FENCE : Blocks.IRON_CHAIN).defaultBlockState());
			}
		}
		// A gate of driftwood and copper in the cliff.
		curve(t -> f.point(75, Math.sin(Math.PI * t) * 13, Math.cos(Math.PI * t) * 8), t -> 2.2, 12, tiles);
		Vec lamp = f.point(75, 8, 0);
		behind(lamp.x(), 8, lamp.z(), lamp.x(), 11, lamp.z(), (x, y, z) -> y == 8 ? Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true) : Blocks.IRON_CHAIN.defaultBlockState());
	}

	// ---- ground ----
	private static double cliff(double x, double z) {
		return 80 + 6 * noise(x / 6, 2, z / 6);
	}

	@Override
	protected int ring(int x, int z, double r, double a) {
		if (r < 67) {
			return 2 + (int) ((r - MOAT) / 2.2);
		}
		double depth = cliff(x, z) - r;
		int gate = Math.min(Math.abs(x), Math.abs(z));
		if (r > 76 && gate < 6) {
			depth = NEAR - r;
		}
		if (depth < 0) {
			return (int) Math.max(ground(r, a), -7 + depth * 5);
		}
		double top = 12 + 10 * noise(x / 6.0, 5, z / 6.0) * smooth((r - 66) / 5);
		return (int) Math.min(gate < 9 && r > 72 ? Math.max(0, gate - 4) * 3 : top, 2 + depth * 5);
	}

	@Override
	protected int foot(double r, double a) {
		return r > 70 ? -14 : 0;
	}

	@Override
	protected BlockState ringBlock(int x, int y, int z, int depth, double r, double a) {
		if (r < 67) {
			int row = 2 + (int) ((r - MOAT) / 2.2);
			return depth == 0 && row % 3 == 0 ? Blocks.POLISHED_DEEPSLATE.defaultBlockState() : depth == 0 && hash(x, y, z) % 47 == 0 ? look.light().defaultBlockState() : tiles.at(x, y, z);
		}
		return depth == 0 && y > c(x, z) ? Blocks.TUFF.defaultBlockState() : rock.at(x, y, z);
	}

	private static double c(int x, int z) {
		return 16 * noise(x / 3.0, 9, z / 3.0);
	}

	@Override
	protected double land(double r, double a) {
		return -20 - (r - EDGE) * 0.5;
	}

	/** The way starts in the water behind the last rock. */
	@Override
	protected int roadAt(int gate, double along) {
		if (along <= NEAR || along >= FAR && along < FAR + 3) {
			return 0;
		}
		return along < FAR ? (int) Math.rint(-3 * Math.sin(Math.PI * (along - NEAR) / (FAR - NEAR))) : (int) (FAR + 2 - along);
	}

	@Override
	protected boolean bridge(double along) {
		return along > NEAR && along < FAR;
	}

	@Override
	protected int headroom(double along, int across) {
		return along < 72 ? 9 - Math.max(0, across - 1) : 7 - Math.max(0, across - 2);
	}

	@Override
	protected Block stairs() {
		return Blocks.DARK_OAK_STAIRS;
	}

	@Override
	protected BlockState roadBlock(int x, int y, int z, int along, int across) {
		return along > NEAR && along < FAR ? (along % 3 == 0 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS).defaultBlockState() : tiles.at(x, y, z);
	}
}
