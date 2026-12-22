package io.github.crystalbound.worldgen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** The big things that make a rare biome recognizable from afar. */
public final class LandmarkFeature extends Feature<LandmarkFeature.Config> {
	/** A feature may only touch the neighbouring chunks. */
	private static final int REACH = 15;
	private static final int ARENA_RADIUS = 118;

	public enum Shape implements StringRepresentable {
		SPIRE, ARCH, TREE, MUSHROOM, RIBS, FISSURE, COLUMNS, REEDS;

		static final Codec<Shape> CODEC = StringRepresentable.fromEnum(Shape::values);

		@Override
		public String getSerializedName() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}
	}

	/** {@code second} is the leaves, the cap, the filling or simply a second kind of block. */
	public record Config(Shape shape, BlockState main, BlockState second, BlockState light, int min, int max) implements FeatureConfiguration {
		static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
				Shape.CODEC.fieldOf("shape").forGetter(Config::shape),
				BlockState.CODEC.fieldOf("main").forGetter(Config::main),
				BlockState.CODEC.fieldOf("second").forGetter(Config::second),
				BlockState.CODEC.fieldOf("light").forGetter(Config::light),
				Codec.INT.fieldOf("min").forGetter(Config::min),
				Codec.INT.fieldOf("max").forGetter(Config::max)).apply(i, Config::new));
	}

	LandmarkFeature() {
		super(Config.CODEC);
	}

	@Override
	public boolean place(FeaturePlaceContext<Config> context) {
		WorldGenLevel level = context.level();
		BlockPos origin = context.origin();
		if (!level.getBlockState(origin.below()).isSolidRender()
				|| RareBiomeMap.distanceToCenter(level.getSeed(), origin.getX(), origin.getZ()) < ARENA_RADIUS) {
			return false;
		}
		Config config = context.config();
		RandomSource random = context.random();
		int size = config.min + random.nextInt(config.max - config.min + 1);
		Brush brush = new Brush(level, origin, config, random);
		switch (config.shape) {
			case SPIRE -> brush.spire(size);
			case ARCH -> brush.arch(size);
			case TREE -> brush.tree(size);
			case MUSHROOM -> brush.mushroom(size);
			case RIBS -> brush.ribs(size);
			case FISSURE -> brush.fissure(size);
			case COLUMNS -> brush.columns(size);
			case REEDS -> brush.reeds(size);
		}
		return true;
	}

	private record Brush(WorldGenLevel level, BlockPos origin, Config config, RandomSource random) {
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

		private void ball(double x, double y, double z, double radius, BlockState state) {
			for (double i = -Math.ceil(radius); i <= radius; i++) {
				for (double j = -Math.ceil(radius); j <= radius; j++) {
					for (double k = -Math.ceil(radius); k <= radius; k++) {
						if (i * i + j * j + k * k <= radius * radius + 0.3) {
							put(x + i, y + j, z + k, state, false);
						}
					}
				}
			}
		}

		private BlockState rock() {
			int n = random.nextInt(40);
			return n == 0 ? config.light : n < 9 ? config.second : config.main;
		}

		/** Height of the ground below a spot next to the origin. */
		private int ground(double x, double z) {
			int dx = Math.clamp(Math.round(x), -REACH, REACH);
			int dz = Math.clamp(Math.round(z), -REACH, REACH);
			return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX() + dx, origin.getZ() + dz) - origin.getY();
		}

		private void spire(int height) {
			double base = 1.5 + height / 9.0;
			double leanX = (random.nextDouble() - 0.5) * 0.5;
			double leanZ = (random.nextDouble() - 0.5) * 0.5;
			for (int y = -4; y <= height; y++) {
				double t = Math.max(0, (double) y / height);
				double radius = base * Math.pow(1 - t, 0.8) + 0.3;
				for (double x = -Math.ceil(radius); x <= radius; x++) {
					for (double z = -Math.ceil(radius); z <= radius; z++) {
						if (x * x + z * z <= radius * radius) {
							put(x + leanX * y, y, z + leanZ * y, rock(), false);
						}
					}
				}
			}
		}

		private void arch(int height) {
			double angle = random.nextDouble() * Math.PI;
			double span = 8 + random.nextDouble() * 4;
			double thick = 1.8 + random.nextDouble();
			for (double t = 0; t <= Math.PI; t += 0.05) {
				double along = Math.cos(t) * span;
				double radius = thick * (1.35 - 0.35 * Math.sin(t));
				for (double i = -radius; i <= radius; i += 0.9) {
					for (double j = -radius; j <= radius; j += 0.9) {
						for (double k = -radius; k <= radius; k += 0.9) {
							if (i * i + j * j + k * k <= radius * radius) {
								put(Math.cos(angle) * along + i, Math.sin(t) * height - 3 + j, Math.sin(angle) * along + k, layer(Math.sin(t) * height + j), false);
							}
						}
					}
				}
			}
		}

		/** Horizontal bands, like in layered rock. */
		private BlockState layer(double y) {
			return Math.floorMod((int) Math.floor(y), 4) == 0 ? config.second : config.main;
		}

		private void tree(int height) {
			boolean leaves = config.second.getBlock() != config.main.getBlock();
			BlockState leaf = config.second.hasProperty(LeavesBlock.PERSISTENT) ? config.second.setValue(LeavesBlock.PERSISTENT, true) : config.second;
			double phase = random.nextDouble() * 6;
			for (int y = -3; y <= height; y++) {
				double radius = height / 11.0 * (1 - 0.6 * y / height) + (y < 3 ? (3 - y) * 0.4 : 0);
				double sway = Math.sin(y * 0.15 + phase) - Math.sin(phase);
				for (double x = -Math.ceil(radius); x <= radius; x++) {
					for (double z = -Math.ceil(radius); z <= radius; z++) {
						if (x * x + z * z <= radius * radius + 0.4) {
							put(x + sway, y, z, random.nextInt(60) == 0 ? config.light : config.main, false);
						}
					}
				}
			}
			double topX = Math.sin(height * 0.15 + phase) - Math.sin(phase);
			int branches = 5 + random.nextInt(3);
			for (int n = 0; n < branches; n++) {
				double angle = Math.PI * 2 * n / branches + random.nextDouble();
				double from = height * (0.5 + 0.45 * n / branches);
				double length = height * 0.28 + 2;
				double x = topX * 0.7;
				double y = from;
				double z = 0;
				for (double t = 0; t < length; t += 0.7) {
					x += Math.cos(angle) * 0.6;
					z += Math.sin(angle) * 0.6;
					y += 0.35;
					put(x, y, z, config.main, false);
					put(x, y + 1, z, config.main, false);
				}
				if (leaves) {
					crown(x, y + 1, z, 3 + height / 14.0, leaf);
				}
			}
			if (leaves) {
				crown(topX, height, 0, 4 + height / 12.0, leaf);
			}
		}

		private void crown(double x, double y, double z, double radius, BlockState leaf) {
			for (double i = -Math.ceil(radius); i <= radius; i++) {
				for (double j = -Math.ceil(radius); j <= radius; j++) {
					for (double k = -Math.ceil(radius); k <= radius; k++) {
						if (i * i + j * j * 2.4 + k * k <= radius * radius * (0.75 + random.nextDouble() * 0.25)) {
							put(x + i, y + j, z + k, random.nextInt(70) == 0 ? config.light : leaf, false);
						}
					}
				}
			}
		}

		private void mushroom(int height) {
			double wide = 3.5 + height * 0.3;
			double lean = (random.nextDouble() - 0.5) * 3;
			double stem = height > 12 ? 1.5 : 0.7;
			for (int y = -2; y <= height; y++) {
				ball(lean * y * y / height / height, y, 0, stem, config.main);
			}
			double high = wide * 0.55;
			for (double i = -Math.ceil(wide); i <= wide; i++) {
				for (double k = -Math.ceil(wide); k <= wide; k++) {
					for (int j = -1; j <= high; j++) {
						double shape = (i * i + k * k) / (wide * wide) + j * j / (high * high);
						boolean rim = j == -1 && i * i + k * k > (wide - 1.6) * (wide - 1.6);
						if (shape < 1 && (j >= 0 && shape > 0.5 || rim)) {
							put(lean + i, height + j, k, random.nextInt(14) == 0 ? config.light : config.second, false);
						}
					}
				}
			}
			ball(lean, height - 0.5, 0, 1.6, config.light);
		}

		private void ribs(int height) {
			double angle = random.nextDouble() * Math.PI;
			double cos = Math.cos(angle);
			double sin = Math.sin(angle);
			for (double along = -13; along <= 13; along += 0.5) {
				double size = 1 - Math.abs(along) / 22;
				double top = height * size;
				ball(cos * along, top, sin * along, 1, config.main);
				if (Math.floorMod((int) Math.floor(along), 4) == 0) {
					for (double t = 0; t <= Math.PI * 0.62; t += 0.06) {
						double out = Math.sin(t) * height * 0.62 * size;
						double y = top - (1 - Math.cos(t)) * top * 0.85;
						for (int side = -1; side <= 1; side += 2) {
							put(cos * along - sin * out * side, y, sin * along + cos * out * side, config.main, false);
							put(cos * along - sin * out * side, y - 1, sin * along + cos * out * side, config.main, false);
						}
					}
				}
			}
		}

		private void fissure(int length) {
			double angle = random.nextDouble() * Math.PI * 2;
			double x = -Math.cos(angle) * length / 2;
			double z = -Math.sin(angle) * length / 2;
			for (int n = 0; n < length * 2; n++) {
				angle += (random.nextDouble() - 0.5) * 0.35;
				x += Math.cos(angle) * 0.5;
				z += Math.sin(angle) * 0.5;
				double wide = 1.6 * Math.sin(Math.PI * (n + 1) / (length * 2 + 1)) + 0.5;
				for (int i = -3; i <= 3; i++) {
					for (int k = -3; k <= 3; k++) {
						double distance = Math.hypot(i, k);
						int y = ground(x + i, z + k) - 1;
						if (Math.abs(y) > 5) {
							continue;
						}
						if (distance <= wide) {
							put(x + i, y, z + k, Blocks.AIR.defaultBlockState(), true);
							put(x + i, y - 1, z + k, Blocks.AIR.defaultBlockState(), true);
							put(x + i, y - 2, z + k, config.second, true);
							put(x + i, y - 3, z + k, config.light, true);
						} else if (distance <= wide + 1.2) {
							for (int depth = 1; depth <= 3; depth++) {
								BlockPos pos = origin.offset((int) Math.floor(x + i + 0.5), y - depth, (int) Math.floor(z + k + 0.5));
								if (level.getBlockState(pos).getFluidState().isEmpty() && !level.getBlockState(pos).isAir()) {
									put(x + i, y - depth, z + k, config.main, true);
								}
							}
						}
					}
				}
			}
		}

		private void columns(int height) {
			int count = 4 + random.nextInt(4);
			double radius = 6 + random.nextDouble() * 5;
			for (int n = 0; n < count; n++) {
				double angle = Math.PI * 2 * n / count;
				double x = Math.cos(angle) * radius;
				double z = Math.sin(angle) * radius;
				int bottom = ground(x, z);
				int top = 3 + random.nextInt(height);
				for (int y = bottom - 2; y <= bottom + top; y++) {
					boolean cap = y == bottom || y == bottom + top && top > height / 2;
					for (int i = -2; i <= 2; i++) {
						for (int k = -2; k <= 2; k++) {
							int far = Math.max(Math.abs(i), Math.abs(k));
							if (far <= 1 || cap && Math.abs(i) + Math.abs(k) < 4) {
								put(x + i, y, z + k, cap ? config.second : config.main, false);
							}
						}
					}
				}
				if (top > height / 2) {
					put(x, bottom + top + 1, z, config.light, false);
				}
			}
		}

		private void reeds(int height) {
			for (int n = 0; n < 12; n++) {
				int x = random.nextInt(11) - 5;
				int z = random.nextInt(11) - 5;
				int bottom = ground(x, z);
				if (Math.abs(bottom) < 6) {
					int top = 2 + random.nextInt(height);
					for (int y = 0; y < top; y++) {
						put(x, bottom + y, z, config.main, false);
					}
					put(x, bottom + top, z, config.light, false);
				}
			}
		}
	}
}
