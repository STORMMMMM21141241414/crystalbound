package io.github.crystalbound.city.plan;

import io.github.crystalbound.worldgen.arena.Shapes;
import java.util.Random;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Trees, fields, flowers and rivers of a city. */
public final class Nature {
	private final Canvas canvas;
	private final Random random;

	public Nature(Canvas canvas, Random random) {
		this.canvas = canvas;
		this.random = random;
	}

	private static BlockState leaves(Block block) {
		return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
	}

	private void blob(double cx, double cy, double cz, double r, double high, BlockState leaves) {
		int n = (int) Math.ceil(r);
		for (int x = -n; x <= n; x++) {
			for (int z = -n; z <= n; z++) {
				for (int y = -n; y <= n; y++) {
					double d = Math.sqrt(x * x + z * z + y * y / (high * high)) / r;
					int px = (int) Math.floor(cx + x);
					int py = (int) Math.floor(cy + y);
					int pz = (int) Math.floor(cz + z);
					if (d < 0.85 + 0.3 * Shapes.chance(px, py, pz)) {
						canvas.add(px, py, pz, leaves);
					}
				}
			}
		}
	}

	private void branch(double x, double y, double z, double tx, double ty, double tz, Block log) {
		int steps = (int) Math.ceil(Math.max(Math.abs(tx - x), Math.max(Math.abs(ty - y), Math.abs(tz - z))));
		Direction.Axis axis = Math.abs(ty - y) > Math.hypot(tx - x, tz - z) ? Direction.Axis.Y : Math.abs(tx - x) > Math.abs(tz - z) ? Direction.Axis.X : Direction.Axis.Z;
		for (int i = 0; i <= steps; i++) {
			double t = (double) i / Math.max(1, steps);
			int px = (int) Math.floor(Shapes.mix(x, tx, t));
			int py = (int) Math.floor(Shapes.mix(y, ty, t));
			int pz = (int) Math.floor(Shapes.mix(z, tz, t));
			if (canvas.isFree(px, py, pz) || canvas.look(px, py, pz).getBlock() instanceof LeavesBlock) {
				canvas.set(px, py, pz, Style.beam(log, axis));
			}
		}
	}

	/** A broad tree with several crowns. Size 1 is a small one, 2 is very large. */
	public void broad(int x, int z, double size, Block log, Block leaf) {
		int y = canvas.ground(x, z);
		int high = (int) (5 + size * 3 + random.nextInt(3));
		BlockState leaves = leaves(leaf);
		canvas.box(x, y + 1, z, x, y + high, z, log);
		if (size > 1.4) {
			for (int i = 0; i < 4; i++) {
				Direction side = Direction.from2DDataValue(i);
				canvas.box(x + side.getStepX(), y, z + side.getStepZ(), x + side.getStepX(), y + 1 + random.nextInt(3), z + side.getStepZ(), log);
			}
		}
		int arms = (int) (2 + size * 2);
		double turn = random.nextDouble() * 6;
		for (int i = 0; i < arms; i++) {
			double angle = turn + i * Math.PI * 2 / arms;
			double far = 1.5 + size * (1 + random.nextDouble());
			double ex = x + 0.5 + Math.cos(angle) * far;
			double ez = z + 0.5 + Math.sin(angle) * far;
			double ey = y + high - 1 + random.nextInt(3);
			branch(x + 0.5, ey - 2 - random.nextInt(2), z + 0.5, ex, ey, ez, log);
			blob(ex, ey + 0.5, ez, 1.6 + size * 0.8, 0.75, leaves);
		}
		blob(x + 0.5, y + high + 1.5, z + 0.5, 1.8 + size, 0.8, leaves);
		canvas.use(x, z, Canvas.KEPT);
	}

	public void oak(int x, int z, double size) {
		broad(x, z, size, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
	}

	/** A slim tree of the mountains. */
	public void spruce(int x, int z, int high) {
		int y = canvas.ground(x, z);
		BlockState leaves = leaves(Blocks.SPRUCE_LEAVES);
		canvas.box(x, y + 1, z, x, y + high, z, Blocks.SPRUCE_LOG);
		double wide = 1.6 + high * 0.11;
		for (int i = 3; i <= high + 2; i++) {
			double t = (double) (high + 2 - i) / (high - 1);
			double r = wide * t * (i % 3 == 0 ? 1.15 : i % 3 == 1 ? 0.8 : 0.5) + 0.4;
			int n = (int) Math.ceil(r);
			for (int dx = -n; dx <= n; dx++) {
				for (int dz = -n; dz <= n; dz++) {
					if (Math.hypot(dx, dz) <= r + (Shapes.chance(x + dx, i, z + dz) - 0.5) * 0.7) {
						canvas.add(x + dx, y + i, z + dz, leaves);
					}
				}
			}
		}
		canvas.use(x, z, Canvas.KEPT);
	}

	/** Whether a tree has room here. */
	public boolean room(int x, int z, int around) {
		return canvas.water(x, z) == Canvas.DRY && canvas.free(x - around, z - around, x + around, z + around);
	}

	public void flower(int x, int z, Block block) {
		int y = canvas.ground(x, z) + 1;
		if (canvas.use(x, z) != Canvas.FREE || canvas.rock(x, z) || canvas.top(x, z) != null || canvas.water(x, z) != Canvas.DRY || !canvas.isFree(x, y, z)) {
			return;
		}
		BlockState state = block.defaultBlockState();
		if (block instanceof DoublePlantBlock) {
			if (!canvas.isFree(x, y + 1, z)) {
				return;
			}
			canvas.set(x, y + 1, z, state.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
		}
		canvas.set(x, y, z, state);
	}

	/** Grass and flowers on all ground that is still free. */
	public void meadow(double thick, Block... flowers) {
		for (int x = -Canvas.HALF; x < Canvas.HALF; x++) {
			for (int z = -Canvas.HALF; z < Canvas.HALF; z++) {
				double c = Shapes.chance(x, 31, z);
				if (Math.hypot(x, z) < 246 && c < thick) {
					double patch = Shapes.noise(x / 14.0, 5, z / 14.0);
					flower(x, z, c < thick * 0.2 && patch > 0.5 ? flowers[(int) (Shapes.noise(x / 9.0, 11, z / 9.0) * flowers.length * 0.999)] : c < thick * 0.28 ? Blocks.TALL_GRASS : Blocks.SHORT_GRASS);
				}
			}
		}
	}

	/** One column of a field. Every ninth row is a ditch, so the ground stays wet. */
	public void crop(int x, int z, Block crop, boolean ditch) {
		if (canvas.use(x, z) != Canvas.FREE || canvas.water(x, z) != Canvas.DRY) {
			return;
		}
		int y = canvas.ground(x, z);
		canvas.use(x, z, Canvas.FIELD);
		boolean closed = true;
		for (Direction side : Direction.Plane.HORIZONTAL) {
			closed &= canvas.ground(x + side.getStepX(), z + side.getStepZ()) >= y;
		}
		if (ditch && closed) {
			canvas.set(x, y, z, Blocks.WATER);
			return;
		}
		canvas.top(x, z, Blocks.FARMLAND.defaultBlockState().setValue(FarmlandBlock.MOISTURE, 7));
		if (crop != null) {
			canvas.add(x, y + 1, z, crop.defaultBlockState().setValue(((CropBlock) crop).getStateForAge(0).getProperties().stream().filter(p -> p.getName().equals("age"))
					.map(p -> (net.minecraft.world.level.block.state.properties.IntegerProperty) p).findFirst().orElseThrow(), ((CropBlock) crop).getMaxAge()));
		}
	}

	/** A field with soft borders. The ground is made even in terraces of one block. */
	public void field(int x1, int z1, int x2, int z2, Block crop) {
		for (int x = x1; x <= x2; x++) {
			for (int z = z1; z <= z2; z++) {
				crop(x, z, crop, Math.floorMod(x - x1, 9) == 4);
			}
		}
	}

	/** A river or lake along this line: a bed below the water and banks of sand. */
	public void river(java.util.List<double[]> line, double half, int level, int deep, IntBinaryOperator wider) {
		int reach = (int) half + 16;
		int x1 = (int) line.stream().mapToDouble(p -> p[0]).min().orElse(0) - reach;
		int x2 = (int) line.stream().mapToDouble(p -> p[0]).max().orElse(0) + reach;
		int z1 = (int) line.stream().mapToDouble(p -> p[1]).min().orElse(0) - reach;
		int z2 = (int) line.stream().mapToDouble(p -> p[1]).max().orElse(0) + reach;
		for (int x = x1; x <= x2; x++) {
			for (int z = z1; z <= z2; z++) {
				double d = 1e9;
				for (double[] p : line) {
					d = Math.min(d, Math.hypot(p[0] - x, p[1] - z));
				}
				double out = d - half - wider.applyAsInt(x, z) - (Shapes.noise(x / 11.0, 9, z / 11.0) - 0.5) * 7;
				if (out > 14 || canvas.use(x, z) == Canvas.WATER) {
					continue;
				}
				if (out <= 0) {
					canvas.ground(x, z, level - 1 - (int) Math.min(deep, -out * 0.8));
					canvas.water(x, z, level);
					canvas.rock(x, z, false);
					canvas.top(x, z, (Shapes.chance(x, 3, z) < 0.3 ? Blocks.GRAVEL : Shapes.noise(x / 6.0, 2, z / 6.0) > 0.6 ? Blocks.CLAY : Blocks.SAND).defaultBlockState());
					canvas.use(x, z, Canvas.WATER);
				} else {
					int bank = level + (int) (out * 0.45);
					canvas.ground(x, z, out < 2 ? level + (out > 1 && Shapes.chance(x, 1, z) < 0.3 ? 1 : 0) : (int) Math.round(Shapes.mix(bank, canvas.ground(x, z), Shapes.smooth(out / 14))));
					if (canvas.use(x, z) == Canvas.FREE && out < 3 + Shapes.noise(x / 8.0, 4, z / 8.0) * 7 && !canvas.rock(x, z)) {
						canvas.top(x, z, (Shapes.chance(x, 8, z) < 0.12 ? Blocks.GRAVEL : Blocks.SAND).defaultBlockState());
					}
				}
			}
		}
	}

	/**
	 * A pool, and a waterfall that comes down the slope behind it.
	 *
	 * @param r the size of the pool
	 * @param tx where the water comes from, seen from the pool
	 * @param length how far the water runs down the slope
	 */
	public void fall(int px, int pz, double r, int tx, int tz, int length) {
		int reach = (int) (r * 1.25) + 6;
		int level = canvas.ground(px, pz);
		for (int x = px - reach; x <= px + reach; x++) {
			for (int z = pz - reach; z <= pz + reach; z++) {
				level = Math.min(level, Math.hypot((x - px) / 1.25, z - pz) < r + 2 ? canvas.ground(x, z) : level);
			}
		}
		for (int x = px - reach; x <= px + reach; x++) {
			for (int z = pz - reach; z <= pz + reach; z++) {
				double d = Math.hypot((x - px) / 1.25, z - pz) + (Shapes.noise(x / 4.0, 2, z / 4.0) - 0.5) * 3;
				if (d < r + 1.5) {
					canvas.ground(x, z, level - (d < r - 0.5 ? 4 : 2));
					canvas.water(x, z, level - 1);
					canvas.use(x, z, Canvas.WATER);
					canvas.rock(x, z, false);
					canvas.top(x, z, (Shapes.chance(x, 1, z) < 0.5 ? Blocks.GRAVEL : Blocks.CLAY).defaultBlockState());
				} else if (d < r + 4 && !canvas.rock(x, z)) {
					canvas.ground(x, z, level);
				}
			}
		}
		double ex = tx - px;
		double ez = tz - pz;
		double far = Math.hypot(ex, ez);
		int last = level - 1;
		for (double s = r - 2; s < length; s += 0.5) {
			int x = (int) Math.floor(px + ex / far * s);
			int z = (int) Math.floor(pz + ez / far * s);
			int y = Math.max(last, canvas.ground(x, z));
			for (int dx = -1; dx <= 1; dx++) {
				for (int dz = -1; dz <= 1; dz++) {
					if (canvas.use(x + dx, z + dz) == Canvas.WATER) {
						continue;
					}
					for (int v = Math.min(last, canvas.ground(x + dx, z + dz)); v <= y; v++) {
						canvas.set(x + dx, v, z + dz, Blocks.WATER);
					}
					canvas.set(x + dx, y + 1, z + dz, Blocks.AIR);
					canvas.use(x + dx, z + dz, Canvas.KEPT);
				}
			}
			last = y;
		}
	}
}
