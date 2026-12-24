package io.github.crystalbound.city.plan;

import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/** Winding streets that lie smoothly on the ground, and the lots for houses on both sides. */
public final class Streets {
	private final Canvas canvas;
	private final Random random;
	public final List<Street> all = new ArrayList<>();

	/** The middle of a street, about one point per block. */
	public record Street(List<double[]> line, double half) {
	}

	public Streets(Canvas canvas, Random random) {
		this.canvas = canvas;
		this.random = random;
	}

	/** A soft curve through these points (x, z, x, z ...). */
	public static List<double[]> curve(double... points) {
		List<double[]> line = new ArrayList<>();
		int n = points.length / 2;
		for (int i = 0; i < n - 1; i++) {
			double[] a = {points[Math.max(0, i - 1) * 2], points[Math.max(0, i - 1) * 2 + 1]};
			double[] b = {points[i * 2], points[i * 2 + 1]};
			double[] c = {points[i * 2 + 2], points[i * 2 + 3]};
			double[] d = {points[Math.min(n - 1, i + 2) * 2], points[Math.min(n - 1, i + 2) * 2 + 1]};
			int steps = (int) Math.max(1, Math.hypot(c[0] - b[0], c[1] - b[1]));
			for (int s = 0; s < steps; s++) {
				double t = (double) s / steps;
				double[] p = new double[2];
				for (int k = 0; k < 2; k++) {
					p[k] = 0.5 * (2 * b[k] + (c[k] - a[k]) * t + (2 * a[k] - 5 * b[k] + 4 * c[k] - d[k]) * t * t + (3 * b[k] - a[k] - 3 * c[k] + d[k]) * t * t * t);
				}
				line.add(p);
			}
		}
		line.add(new double[] {points[n * 2 - 2], points[n * 2 - 1]});
		return line;
	}

	/** @param slab lies on every step of the street, null for a sandy road */
	public Street street(double width, Paint paint, Block slab, double... points) {
		Street street = new Street(curve(points), width / 2);
		List<double[]> line = street.line;
		// The height follows the ground, but softly.
		double[] heights = new double[line.size()];
		for (int i = 0; i < heights.length; i++) {
			double sum = 0;
			int count = 0;
			for (int j = Math.max(0, i - 7); j <= Math.min(heights.length - 1, i + 7); j++) {
				sum += canvas.ground((int) Math.floor(line.get(j)[0]), (int) Math.floor(line.get(j)[1]));
				count++;
			}
			heights[i] = sum / count;
		}
		java.util.Map<Long, double[]> cells = new java.util.HashMap<>();
		int reach = (int) Math.ceil(street.half + 5);
		for (int i = 0; i < heights.length; i++) {
			int cx = (int) Math.floor(line.get(i)[0]);
			int cz = (int) Math.floor(line.get(i)[1]);
			for (int x = cx - reach; x <= cx + reach; x++) {
				for (int z = cz - reach; z <= cz + reach; z++) {
					double d = Math.hypot(x + 0.5 - line.get(i)[0], z + 0.5 - line.get(i)[1]);
					double[] best = cells.get(BlockPos.asLong(x, 0, z));
					if (d <= reach && (best == null || d < best[0])) {
						cells.put(BlockPos.asLong(x, 0, z), new double[] {d, heights[i]});
					}
				}
			}
		}
		List<BlockPos> steps = new ArrayList<>();
		cells.forEach((key, cell) -> {
			int x = BlockPos.getX(key);
			int z = BlockPos.getZ(key);
			byte use = canvas.use(x, z);
			int h = (int) Math.round(cell[1]);
			double out = cell[0] - street.half - (io.github.crystalbound.worldgen.arena.Shapes.chance(x, 7, z) - 0.5) * 0.9;
			if (out <= 0) {
				if (use == Canvas.FREE) {
					canvas.ground(x, z, h);
					canvas.top(x, z, paint.at(x, h, z));
					canvas.use(x, z, Canvas.STREET);
					steps.add(new BlockPos(x, h, z));
				}
			} else if (use == Canvas.FREE && canvas.water(x, z) == Canvas.DRY) {
				int soft = (int) Math.ceil(out);
				canvas.ground(x, z, Math.clamp(canvas.ground(x, z), h - soft, h + soft));
			}
		});
		if (slab != null) {
			for (BlockPos step : steps) {
				for (Direction side : Direction.Plane.HORIZONTAL) {
					int x = step.getX() + side.getStepX();
					int z = step.getZ() + side.getStepZ();
					if (canvas.use(x, z) == Canvas.STREET && canvas.ground(x, z) == step.getY() + 1) {
						canvas.add(step.getX(), step.getY() + 1, step.getZ(), slab.defaultBlockState());
					}
				}
			}
		}
		for (int i = 3; i < line.size(); i += 6) {
			int x = (int) Math.floor(line.get(i)[0]);
			int z = (int) Math.floor(line.get(i)[1]);
			if (Math.hypot(x, z) < 196) {
				canvas.walks.add(new BlockPos(x, canvas.ground(x, z) + 1, z));
			}
		}
		all.add(street);
		return street;
	}

	/** A place beside a street where a building of this size fits, its front to the street. Null if there is none. */
	private Canvas.Turned lot(Street street, int i, int side, int wide, int deep, int gap, int steep) {
		double[] at = street.line.get(i);
		double[] next = street.line.get(Math.min(street.line.size() - 1, i + 2));
		double[] last = street.line.get(Math.max(0, i - 2));
		double dx = -(next[1] - last[1]) * side;
		double dz = (next[0] - last[0]) * side;
		Direction out = Direction.getApproximateNearest(dx, 0, dz);
		int px = (int) Math.floor(at[0]);
		int pz = (int) Math.floor(at[1]);
		for (int d = (int) street.half + 1; d < street.half + 7; d++) {
			// The middle of the front, one block behind the street.
			int fx = px + out.getStepX() * d;
			int fz = pz + out.getStepZ() * d;
			Canvas.Turned lot = canvas.at(fx, 0, fz, out.getOpposite()).move(-wide / 2, 0, 0);
			if (canvas.free(lot.x(-gap, -1), lot.z(-gap, -1), lot.x(wide - 1 + gap, deep - 1 + gap), lot.z(wide - 1 + gap, deep - 1 + gap))) {
				int low = Integer.MAX_VALUE;
				int high = Integer.MIN_VALUE;
				for (int u = 0; u < wide; u += 2) {
					for (int w = 0; w < deep; w += 2) {
						int g = canvas.ground(lot.x(u, w), lot.z(u, w));
						low = Math.min(low, g);
						high = Math.max(high, g);
						if (canvas.water(lot.x(u, w), lot.z(u, w)) != Canvas.DRY) {
							return null;
						}
					}
				}
				int y = canvas.ground(px, pz);
				if (high - low > steep || y - low > steep || high - y > steep) {
					return null;
				}
				Canvas.Turned house = canvas.at(lot.x, y, lot.z, out.getOpposite());
				prepare(house, wide, deep);
				path(house, wide / 2, d - (int) street.half + 1);
				return house;
			}
		}
		return null;
	}

	/** Makes the ground even under a house and soft around it. */
	public void prepare(Canvas.Turned lot, int wide, int deep) {
		for (int u = -4; u < wide + 4; u++) {
			for (int w = -4; w < deep + 4; w++) {
				int x = lot.x(u, w);
				int z = lot.z(u, w);
				int out = Math.max(Math.max(-u, u - wide + 1), Math.max(-w, w - deep + 1));
				if (canvas.use(x, z) == Canvas.FREE) {
					canvas.ground(x, z, out <= 0 ? Math.min(canvas.ground(x, z), lot.y - 1) : out == 1 ? Math.clamp(canvas.ground(x, z), lot.y - 1, lot.y) : Math.clamp(canvas.ground(x, z), lot.y - out, lot.y + out - 1));
				}
				if (out <= 0) {
					canvas.use(x, z, Canvas.HOUSE);
				}
			}
		}
	}

	private void path(Canvas.Turned house, int door, int length) {
		for (int w = 1; w <= length; w++) {
			for (int u = 0; u <= 1; u++) {
				int x = house.x(door + u, -w);
				int z = house.z(door + u, -w);
				if (canvas.use(x, z) == Canvas.FREE) {
					canvas.use(x, z, Canvas.STREET);
					canvas.ground(x, z, house.y);
					canvas.top(x, z, Blocks.DIRT_PATH.defaultBlockState());
				}
			}
		}
	}

	/** The free lot that is nearest to this place, on any street. */
	public Canvas.Turned nearest(int x, int z, int wide, int deep) {
		record Try(Street street, int i, int side, double d) {
		}
		List<Try> tries = new ArrayList<>();
		for (Street street : all) {
			for (int i = 0; i < street.line.size(); i += 2) {
				double d = Math.hypot(street.line.get(i)[0] - x, street.line.get(i)[1] - z);
				tries.add(new Try(street, i, 1, d));
				tries.add(new Try(street, i, -1, d));
			}
		}
		tries.sort(java.util.Comparator.comparingDouble(Try::d));
		for (int steep = 3; steep < 9; steep += 3) {
			for (Try t : tries) {
				Canvas.Turned lot = t.d < 90 ? lot(t.street, t.i, t.side, wide, deep, 1, steep) : null;
				if (lot != null) {
					return lot;
				}
			}
		}
		throw new IllegalStateException("no room for a building at " + x + " " + z);
	}

	/** A form of house and its size. */
	public record Choice(House.Form form, int wide, int deep) {
	}

	private static final Choice[] CHOICES = {new Choice(House.Form.COTTAGE, 9, 8), new Choice(House.Form.COTTAGE, 8, 9), new Choice(House.Form.TALL, 9, 11), new Choice(House.Form.TALL, 7, 10),
			new Choice(House.Form.TALL, 9, 9), new Choice(House.Form.LONG, 13, 9), new Choice(House.Form.LONG, 15, 9), new Choice(House.Form.CORNER, 13, 13), new Choice(House.Form.MERCHANT, 9, 11),
			new Choice(House.Form.TALL, 7, 9)};

	/**
	 * Fills both sides of a street with houses, as many as fit.
	 *
	 * @param gap blocks between the houses
	 * @param tall only houses of two and more floors
	 * @param style by the place of the house, null for no house there
	 */
	public void houses(Street street, int gap, int beds, boolean tall, Function<BlockPos, Style> style) {
		houses(street, gap, beds, tall, tall ? 8 : 5, style);
	}

	/** @param steep how uneven the ground may be under a house, high for houses that are cut into a cliff */
	public void houses(Street street, int gap, int beds, boolean tall, int steep, Function<BlockPos, Style> style) {
		for (int side = -1; side <= 1; side += 2) {
			for (int i = 2; i < street.line.size() - 2; i++) {
				BlockPos at = BlockPos.containing(street.line.get(i)[0], 0, street.line.get(i)[1]);
				Style chosen = style.apply(at);
				if (chosen == null) {
					continue;
				}
				Choice choice = CHOICES[tall ? 2 + random.nextInt(CHOICES.length - 2) : random.nextInt(CHOICES.length)];
				Canvas.Turned lot = lot(street, i, side, choice.wide, choice.deep, gap, steep);
				if (lot != null) {
					House.of(lot, chosen, random, choice.form, choice.wide, choice.deep).live(beds);
				}
			}
		}
	}

	/** Lamps along a street, now on one side and now on the other. */
	public void lamps(Street street, int every, Wood wood) {
		for (int i = every / 2; i < street.line.size(); i += every) {
			int side = i / every % 2 == 0 ? 1 : -1;
			double[] at = street.line.get(i);
			double[] next = street.line.get(Math.min(street.line.size() - 1, i + 1));
			double[] last = street.line.get(Math.max(0, i - 1));
			double length = Math.max(0.1, Math.hypot(next[0] - last[0], next[1] - last[1]));
			int x = (int) Math.floor(at[0] - (next[1] - last[1]) / length * side * (street.half + 0.6));
			int z = (int) Math.floor(at[1] + (next[0] - last[0]) / length * side * (street.half + 0.6));
			byte use = canvas.use(x, z);
			int y = canvas.ground(x, z);
			if ((use == Canvas.FREE || use == Canvas.STREET) && canvas.isFree(x, y + 1, z) && canvas.isFree(x, y + 4, z) && Math.hypot(x, z) < 205) {
				lamp(x, y, z, wood);
			}
		}
	}

	public void lamp(int x, int y, int z, Wood wood) {
		canvas.set(x, y + 1, z, Blocks.COBBLESTONE_WALL);
		canvas.set(x, y + 2, z, wood.fence);
		canvas.set(x, y + 3, z, wood.fence);
		canvas.set(x, y + 4, z, Blocks.LANTERN);
		canvas.use(x, z, Canvas.KEPT);
	}
}
