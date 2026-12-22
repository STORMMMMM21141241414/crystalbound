package io.github.crystalbound.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Landmarks of Mirror Lakes, Aurora Shelf and Saffron Mesas. */
record LandmarksC(WorldGenLevel level, BlockPos origin, LandmarkFeature.Config config, RandomSource random) {
	private static final int REACH = 15;
	private static final Block[] LAYERS = {Blocks.YELLOW_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.MAGENTA_TERRACOTTA, Blocks.ORANGE_TERRACOTTA,
			Blocks.LIGHT_BLUE_TERRACOTTA};
	private static final Block[] DYES = {Blocks.MAGENTA_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.PURPLE_CONCRETE};
	private static final Block[] LIGHTS = {Blocks.LIME_STAINED_GLASS, Blocks.CYAN_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.BLUE_STAINED_GLASS, Blocks.PURPLE_STAINED_GLASS, Blocks.MAGENTA_STAINED_GLASS};

	void place(int size) {
		switch (config.shape()) {
			case LAKE -> lake(size);
			case MIRROR -> mirror(size);
			case CURTAIN -> curtain(size);
			case BLOCK -> block(size);
			case MESA -> mesa(size);
			case DYE -> dye(size);
			case SKULLS -> skulls(size);
			default -> throw new IllegalStateException(config.shape() + " is not one of these");
		}
	}

	private static BlockState of(Block block) {
		return block.defaultBlockState();
	}

	private void put(double x, double y, double z, BlockState state, boolean replaceSolid) {
		int dx = (int) Math.floor(x + 0.5);
		int dy = (int) Math.floor(y + 0.5);
		int dz = (int) Math.floor(z + 0.5);
		if (Math.max(Math.abs(dx), Math.abs(dz)) > REACH) {
			return;
		}
		BlockPos pos = origin.offset(dx, dy, dz);
		if (!level.isOutsideBuildHeight(pos) && (replaceSolid || !level.getBlockState(pos).isSolidRender())) {
			level.setBlock(pos, state, Block.UPDATE_CLIENTS);
		}
	}

	private int ground(double x, double z) {
		int dx = Math.clamp(Math.round(x), -REACH, REACH);
		int dz = Math.clamp(Math.round(z), -REACH, REACH);
		return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX() + dx, origin.getZ() + dz) - origin.getY();
	}

	/** A lake like a pane of glass. Below it the forest goes on, upside down. */
	private void lake(int radius) {
		int low = 0;
		for (int n = 0; n < 16; n++) {
			double angle = n * Math.PI / 8;
			low = Math.min(low, ground(Math.cos(angle) * radius, Math.sin(angle) * radius));
		}
		if (low < -5) {
			return;
		}
		int surface = low - 1;
		double phase = random.nextDouble() * 6;
		int depth = radius * 3 / 4 + 2;
		for (int x = -REACH; x <= REACH; x++) {
			for (int z = -REACH; z <= REACH; z++) {
				double angle = Math.atan2(z, x);
				double far = Math.hypot(x, z) / (radius * (0.88 + 0.12 * Math.sin(angle * 3 + phase)));
				if (far > 1.12) {
					continue;
				}
				// A shore that slopes down to it
				for (int y = ground(x, z) + 1; y > surface; y--) {
					put(x, y, z, of(Blocks.AIR), true);
				}
				if (far > 1) {
					put(x, surface, z, of(Blocks.CALCITE), true);
					put(x, surface - 1, z, of(Blocks.CALCITE), true);
					continue;
				}
				put(x, surface, z, of(random.nextInt(70) == 0 ? Blocks.WHITE_STAINED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS), true);
				int bottom = (int) Math.round(Math.sqrt(1 - far * far) * depth);
				for (int y = 1; y <= bottom; y++) {
					put(x, surface - y, z, of(Blocks.AIR), true);
				}
				put(x, surface - bottom - 1, z, random.nextInt(12) == 0 ? config.light() : of(random.nextInt(3) == 0 ? Blocks.CALCITE : Blocks.DIORITE), true);
			}
		}
		for (int n = 0; n < radius / 2; n++) {
			double angle = n * 2.4 + phase;
			double far = radius * Math.sqrt((n + 0.4) / (radius / 2.0)) * 0.72;
			double x = Math.cos(angle) * far;
			double z = Math.sin(angle) * far;
			int height = (int) (depth * (0.55 + random.nextDouble() * 0.2) * (1 - far / radius * 0.45));
			for (int y = 1; y <= height; y++) {
				put(x, surface - y, z, config.main(), true);
			}
			for (int i = -2; i <= 2; i++) {
				for (int j = -1; j <= 2; j++) {
					for (int k = -2; k <= 2; k++) {
						if (i * i + j * j + k * k < 6 && level.isEmptyBlock(origin.offset((int) Math.floor(x + i + 0.5), surface - height - j, (int) Math.floor(z + k + 0.5)))) {
							put(x + i, surface - height - j, z + k, config.second(), false);
						}
					}
				}
			}
		}
	}

	/** A splinter of a huge mirror in a silver frame that stands askew in the ground. */
	private void mirror(int height) {
		double angle = random.nextDouble() * Math.PI;
		double lean = (random.nextDouble() - 0.5) * 0.5;
		double wide = height * 0.36;
		double cut = random.nextDouble() * 0.6 + 0.3;
		for (double side = -wide; side <= wide; side += 0.5) {
			double top = height * (1 - cut * (side + wide) / (2 * wide));
			for (double y = -3; y <= top; y += 0.5) {
				boolean frame = Math.abs(side) > wide - 1 || y > top - 1;
				double x = Math.cos(angle) * side - Math.sin(angle) * lean * y;
				double z = Math.sin(angle) * side + Math.cos(angle) * lean * y;
				put(x, y, z, frame ? config.main() : random.nextInt(90) == 0 ? config.light() : config.second(), false);
			}
		}
		for (int n = 0; n < 7; n++) {
			double x = (random.nextDouble() - 0.5) * height;
			double z = (random.nextDouble() - 0.5) * height;
			for (int y = 0; y < 1 + random.nextInt(2); y++) {
				put(x, ground(x, z) + y, z, config.second(), false);
			}
		}
	}

	/** Northern lights that have frozen: a curtain with folds that hangs in the air and touches the ground here and there. */
	private void curtain(int height) {
		double angle = random.nextDouble() * Math.PI;
		double phase = random.nextDouble() * 6;
		double fold = 1.6 + random.nextDouble() * 1.4;
		int first = random.nextInt(2);
		for (double along = -14; along <= 14; along += 0.35) {
			double aside = Math.sin(along * 0.42 + phase) * fold * 1.7 + Math.sin(along * 0.17 + phase * 2) * 2;
			double x = Math.cos(angle) * along - Math.sin(angle) * aside;
			double z = Math.sin(angle) * along + Math.cos(angle) * aside;
			double edge = 1 - Math.pow(Math.abs(along) / 14.5, 4);
			double bottom = 5 + Math.sin(along * 0.9 + phase) * 3.4 - Math.sin(along * 0.31) * 2;
			double top = height * (0.7 + 0.3 * edge) + Math.sin(along * 0.55 + phase) * 2;
			for (double y = Math.max(bottom, ground(x, z)); y < top; y++) {
				double t = (y - bottom) / (top - bottom) * (LIGHTS.length - first) + first + Math.sin(along * 0.6) * 0.4;
				put(x, y, z, y < bottom + 1 && random.nextInt(4) == 0 ? config.light() : of(LIGHTS[Math.clamp((int) t, 0, LIGHTS.length - 1)]), false);
			}
		}
	}

	/** A block of clear ice with somebody in it. */
	private void block(int size) {
		double angle = random.nextInt(4) * Math.PI / 2;
		double cos = Math.round(Math.cos(angle));
		double sin = Math.round(Math.sin(angle));
		int half = size * 3 / 4;
		int height = size * 2;
		for (int side = -half; side <= half; side++) {
			for (int deep = -half + 1; deep <= half - 1; deep++) {
				for (int y = -3; y <= height; y++) {
					boolean corner = Math.abs(side) == half && (Math.abs(deep) == half - 1 || y == height) || Math.abs(deep) == half - 1 && y == height;
					if (corner) {
						continue;
					}
					double a = Math.abs(side) / (double) size;
					double t = y / (double) height;
					boolean front = deep >= -half + 2 && deep <= half - 3;
					boolean body = front && (t > 0.72 && t < 0.92 && a < 0.28 || t > 0.36 && t <= 0.72 && a < 0.46 || t > 0.42 && t <= 0.7 && a < 0.62 || t >= 0 && t <= 0.36 && a > 0.1 && a < 0.42);
					boolean eye = deep == half - 3 && y == Math.round(height * 0.83) && Math.abs(side) == 1;
					boolean shell = Math.abs(side) >= half - 1 || Math.abs(deep) >= half - 2 || y >= height - 1;
					BlockState state = eye ? config.light() : body ? config.second() : shell || y < 1 ? of(random.nextInt(5) == 0 ? Blocks.WHITE_STAINED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS) : of(Blocks.AIR);
					put(cos * side - sin * deep, y, sin * side + cos * deep, y < 1 && !body ? config.main() : state, true);
				}
			}
		}
	}

	/** A table mountain of coloured slices, some of them pushed out of place. */
	private void mesa(int height) {
		double radius = 6 + height * 0.22;
		double x = 0;
		double z = 0;
		int shift = random.nextInt(LAYERS.length);
		int slice = 0;
		for (int y = -5; y < height; ) {
			int thick = 1 + random.nextInt(3);
			double wide = Math.min(12, radius * (0.72 + random.nextDouble() * 0.42) * (y + thick >= height ? 1.12 : 1));
			if (y > 2) {
				x = Math.clamp(x + (random.nextDouble() - 0.5) * 2.4, -2.5, 2.5);
				z = Math.clamp(z + (random.nextDouble() - 0.5) * 2.4, -2.5, 2.5);
			}
			BlockState state = of(LAYERS[Math.floorMod(shift + slice++, LAYERS.length)]);
			for (int layer = 0; layer < thick; layer++, y++) {
				for (double i = -Math.ceil(wide); i <= wide; i++) {
					for (double k = -Math.ceil(wide); k <= wide; k++) {
						if (i * i + k * k < wide * wide) {
							put(x + i, y, z + k, random.nextInt(500) == 0 ? config.light() : state, false);
						}
					}
				}
			}
		}
	}

	/** A piece of a river of dye: clear water over a bed in stripes of colour. */
	private void dye(int half) {
		double angle = random.nextDouble() * Math.PI;
		double phase = random.nextDouble() * 6;
		int shift = random.nextInt(DYES.length);
		int level = 0;
		for (int n = -14; n <= 14; n += 2) {
			double aside = Math.sin(n * 0.3 + phase) * 3.5;
			level = Math.min(level, ground(Math.cos(angle) * n - Math.sin(angle) * aside, Math.sin(angle) * n + Math.cos(angle) * aside));
		}
		if (level < -5) {
			return;
		}
		for (int pass = 0; pass < 2; pass++) {
			for (double along = -14; along <= 14; along += 0.4) {
				double bend = Math.sin(along * 0.3 + phase) * 3.5;
				double wide = (half + 0.5) * (1 - Math.pow(Math.abs(along) / 14.6, 6));
				for (double side = -wide - 1.5; side <= wide + 1.5; side += 0.4) {
					double aside = bend + side;
					double x = Math.cos(angle) * along - Math.sin(angle) * aside;
					double z = Math.sin(angle) * along + Math.cos(angle) * aside;
					boolean shore = Math.abs(side) > wide;
					if (shore && pass == 0) {
						put(x, level - 1, z, config.main(), true);
						put(x, level - 2, z, config.second(), true);
					} else if (!shore && pass == 1) {
						for (int y = ground(x, z) + 1; y >= level; y--) {
							put(x, y, z, of(Blocks.AIR), true);
						}
						put(x, level - 1, z, of(Blocks.WATER), true);
						int stripe = (int) Math.floor((side + wide) / (2 * wide + 0.01) * 4 + Math.sin(along * 0.7) * 0.6);
						put(x, level - 2, z, random.nextInt(40) == 0 ? config.light() : of(DYES[Math.floorMod(stripe + shift, DYES.length)]), true);
					}
				}
			}
		}
	}

	/** Skulls as big as huts, one on top of the other. */
	private void skulls(int count) {
		int y = -1;
		double turn = random.nextInt(4) * Math.PI / 2;
		double cos = Math.round(Math.cos(turn));
		double sin = Math.round(Math.sin(turn));
		for (int n = 0; n < count; n++) {
			int half = Math.max(2, 5 - n);
			int high = half * 2 - (half > 3 ? 1 : 0);
			int x = random.nextInt(3) - 1;
			for (int side = -half; side <= half; side++) {
				for (int deep = -half; deep <= half; deep++) {
					for (int up = 0; up < high; up++) {
						if (Math.abs(side) == half && Math.abs(deep) == half || up < 2 && Math.abs(side) == half) {
							continue;
						}
						boolean face = deep == half;
						double eye = Math.abs(Math.abs(side) - half * 0.5);
						boolean socket = eye < half * 0.3 + 0.2 && Math.abs(up - high * 0.58) < half * 0.3 + 0.2;
						boolean tooth = up == 0 && Math.floorMod(side, 2) == 0;
						if (face && tooth) {
							continue;
						}
						BlockState state = face && socket || face && side == 0 && up == Math.round(high * 0.3) ? config.second() : deep == half - 1 && socket && eye < 0.6 && Math.abs(up - high * 0.58) < 0.6 ? config.light() : config.main();
						if (face && socket && eye < 0.6 && Math.abs(up - high * 0.58) < 0.6) {
							state = of(Blocks.AIR);
						}
						put(cos * (side + x) - sin * deep, y + up, sin * (side + x) + cos * deep, state, true);
					}
				}
			}
			y += high;
		}
	}
}
