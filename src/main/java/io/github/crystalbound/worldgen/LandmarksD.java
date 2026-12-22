package io.github.crystalbound.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Landmarks of Giant's Garden, Cloudstep Peaks and Abyss Gardens. */
record LandmarksD(WorldGenLevel level, BlockPos origin, LandmarkFeature.Config config, RandomSource random) {
	private static final int REACH = 15;
	private static final Block[] FLOWERS = {Blocks.PINK_CONCRETE, Blocks.MAGENTA_CONCRETE, Blocks.LIGHT_BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.PURPLE_CONCRETE};

	void place(int size) {
		switch (config.shape()) {
			case CARROT -> carrot(size);
			case GOURD -> gourd(size);
			case BLADES -> blades(size);
			case TOOL -> tool(size);
			case STEPS -> steps(size);
			case PAVILION -> pavilion(size);
			case BED -> bed(size);
			case JELLY -> jelly(size);
			case BLOOM -> bloom(size);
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

	private void ball(double x, double y, double z, double wide, double high, BlockState state) {
		for (double i = -Math.ceil(wide); i <= wide; i++) {
			for (double j = -Math.ceil(high); j <= high; j++) {
				for (double k = -Math.ceil(wide); k <= wide; k++) {
					if ((i * i + k * k) / (wide * wide) + j * j / (high * high) <= 1.05) {
						put(x + i, y + j, z + k, state, false);
					}
				}
			}
		}
	}

	private int ground(double x, double z) {
		int dx = Math.clamp(Math.round(x), -REACH, REACH);
		int dz = Math.clamp(Math.round(z), -REACH, REACH);
		return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX() + dx, origin.getZ() + dz) - origin.getY();
	}

	/** A carrot as thick as a tower that looks out of the ground, a little askew. */
	private void carrot(int height) {
		double lean = (random.nextDouble() - 0.5) * 0.5;
		double angle = random.nextDouble() * Math.PI * 2;
		double wide = height * 0.32;
		for (double y = -height * 0.5; y <= height * 0.55; y += 0.5) {
			double t = (y + height * 0.5) / (height * 1.05);
			double radius = wide * Math.sqrt(t) * (t > 0.92 ? 0.85 : 1);
			double x = Math.cos(angle) * lean * y;
			double z = Math.sin(angle) * lean * y;
			for (double i = -Math.ceil(radius); i <= radius; i++) {
				for (double k = -Math.ceil(radius); k <= radius; k++) {
					double far = Math.hypot(i, k);
					if (far <= radius) {
						// Rings, as on a real one
						boolean ring = far > radius - 1.2 && Math.floorMod((int) (y + Math.atan2(k, i)), 5) == 0 && random.nextInt(3) > 0;
						put(x + i, y, z + k, ring ? of(Blocks.ORANGE_TERRACOTTA) : random.nextInt(160) == 0 ? config.light() : config.main(), y < 0);
					}
				}
			}
		}
		double top = height * 0.55;
		double x = Math.cos(angle) * lean * top;
		double z = Math.sin(angle) * lean * top;
		for (int n = 0; n < 7; n++) {
			double turn = n * 2.4;
			double out = 0.25 + random.nextDouble() * 0.35;
			double length = height * (0.55 + random.nextDouble() * 0.35);
			for (double t = 0; t < length; t += 0.5) {
				double far = t * out + t * t * 0.02;
				double px = x + Math.cos(turn) * far;
				double pz = z + Math.sin(turn) * far;
				put(px, top + t, pz, of(Blocks.LIME_CONCRETE), false);
				if (t > length * 0.3) {
					for (int k = 0; k < 4; k++) {
						put(px + random.nextInt(3) - 1, top + t + random.nextInt(2), pz + random.nextInt(3) - 1, config.second(), false);
					}
				}
			}
		}
	}

	/** A pumpkin with ribs, hollow and with light inside. */
	private void gourd(int radius) {
		double high = radius * 0.78;
		double phase = random.nextDouble();
		for (int i = -radius - 1; i <= radius + 1; i++) {
			for (int k = -radius - 1; k <= radius + 1; k++) {
				double angle = Math.atan2(k, i);
				double rib = Math.abs(Math.sin(angle * 5 + phase));
				double wide = radius * (0.88 + 0.14 * rib);
				for (int y = -3; y <= radius * 2; y++) {
					double far = (i * i + k * k) / (wide * wide) + Math.pow((y - high + 2) / high, 2);
					double dent = Math.hypot(i, k) < 2 && y > high * 1.6 ? 0.25 : 0;
					if (far + dent <= 1) {
						boolean shell = (i * i + k * k) / Math.pow(wide - 1.3, 2) + Math.pow((y - high + 2) / (high - 1.3), 2) > 1;
						put(i, y, k, !shell ? of(Blocks.AIR) : rib < 0.3 ? of(Blocks.ORANGE_TERRACOTTA) : random.nextInt(60) == 0 ? config.light() : config.main(), true);
					}
				}
			}
		}
		double x = 0;
		double turn = random.nextDouble() * Math.PI * 2;
		for (int y = 0; y < 5; y++) {
			x += y * 0.25;
			for (int n = 0; n < 4; n++) {
				put(Math.cos(turn) * x + n % 2, high * 2 - 3 + y, Math.sin(turn) * x + n / 2, config.second(), false);
			}
		}
		// A way in, for somebody who feels small
		for (int far = radius - 3; far <= radius + 2; far++) {
			for (int side = -1; side <= 1; side++) {
				for (int y = 0; y < 3; y++) {
					put(Math.cos(turn + 2) * far - Math.sin(turn + 2) * side, y, Math.sin(turn + 2) * far + Math.cos(turn + 2) * side, of(Blocks.AIR), true);
				}
			}
		}
		// A vine over the ground
		for (double t = radius; t < 14; t += 0.5) {
			double angle = turn + Math.sin(t * 0.5) * 0.4;
			double px = Math.cos(angle) * t;
			double pz = Math.sin(angle) * t;
			put(px, ground(px, pz), pz, of(Blocks.GREEN_CONCRETE), false);
			if (random.nextInt(5) == 0) {
				ball(px, ground(px, pz) + 1, pz, 2, 1, of(Blocks.AZALEA_LEAVES).setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
			}
		}
	}

	/** Blades of grass as high as trees that bend under their own weight. */
	private void blades(int height) {
		int count = 3 + random.nextInt(3);
		for (int n = 0; n < count; n++) {
			double angle = n * 2.4 + random.nextDouble();
			double x = (random.nextDouble() - 0.5) * 7;
			double z = (random.nextDouble() - 0.5) * 7;
			double length = height * (0.6 + random.nextDouble() * 0.4);
			int bottom = ground(x, z);
			for (double t = -1; t < length; t += 0.4) {
				double s = t / length;
				double out = s * s * length * 0.45;
				double y = bottom + t - s * s * s * length * 0.35;
				double wide = 1.3 * (1 - s * s);
				for (double side = -wide; side <= wide; side += 0.5) {
					put(x + Math.cos(angle) * out - Math.sin(angle) * side, y, z + Math.sin(angle) * out + Math.cos(angle) * side, Math.abs(side) < 0.4 ? config.second() : config.main(), false);
				}
			}
			if (random.nextInt(3) == 0) {
				double out = length * 0.45;
				put(x + Math.cos(angle) * out, bottom + length * 0.65 - 1, z + Math.sin(angle) * out, config.light(), false);
			}
		}
	}

	/** A trowel or a fork that somebody has left in the ground, long ago. */
	private void tool(int height) {
		boolean fork = random.nextBoolean();
		double angle = random.nextDouble() * Math.PI;
		double lean = 0.15 + random.nextDouble() * 0.25;
		double across = Math.cos(angle);
		double along = Math.sin(angle);
		double metal = height * 0.42;
		for (double y = -4; y < height; y += 0.5) {
			double wide = y < metal ? fork ? 3.4 : 3.6 * Math.sqrt(Math.max(0, Math.min(1, (y + 5) / 5))) * (y > metal - 2 ? 0.6 : 1) : y < height * 0.58 ? 0.6 : y > height - 1.5 ? 1.7 : 1.4;
			for (double side = -wide; side <= wide; side += 0.5) {
				if (fork && y < metal - 2 && Math.abs(Math.abs(side) - 1.7) < 0.9) {
					continue;
				}
				double thick = y < height * 0.58 ? 0.5 : 1.4;
				for (double deep = -thick; deep <= thick; deep += 0.5) {
					if (thick > 1 && Math.hypot(side, deep) > 1.8) {
						continue;
					}
					BlockState state = y < height * 0.58 ? random.nextInt(9) == 0 ? of(Blocks.EXPOSED_COPPER) : config.main() : y > height * 0.62 && y < height * 0.66 ? config.light() : config.second();
					put(across * side - along * (deep + lean * y), y, along * side + across * (deep + lean * y), state, y < 0);
				}
			}
		}
		// Ivy has found it by now
		for (int n = 0; n < 26; n++) {
			double y = random.nextDouble() * height * 0.5;
			double side = (random.nextDouble() - 0.5) * 6;
			ball(across * side - along * lean * y, y, along * side + across * lean * y, 1, 1, of(Blocks.AZALEA_LEAVES).setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
		}
	}

	private void cloud(double x, double y, double z, double radius) {
		int puffs = 3 + (int) radius;
		for (int n = 0; n < puffs; n++) {
			double angle = n * 2.4;
			double far = radius * 0.55 * Math.sqrt((n + 0.3) / puffs);
			double wide = radius * (0.5 + random.nextDouble() * 0.25);
			for (double i = -Math.ceil(wide); i <= wide; i++) {
				for (double k = -Math.ceil(wide); k <= wide; k++) {
					double left = 1 - (i * i + k * k) / (wide * wide);
					if (left > 0) {
						// Flat on top, so that one can walk on it
						double deep = Math.sqrt(left) * wide * 0.7;
						for (double j = 0; j <= deep; j++) {
							put(x + Math.cos(angle) * far + i, y - j, z + Math.sin(angle) * far + k, j > deep - 1 && deep > 1 ? config.second() : config.main(), false);
						}
					}
				}
			}
		}
	}

	/** Solid clouds that lead up in a wide curve to a big one. */
	private void steps(int height) {
		double angle = random.nextDouble() * Math.PI * 2;
		double way = random.nextBoolean() ? 1 : -1;
		int bottom = ground(Math.cos(angle) * 10, Math.sin(angle) * 10);
		for (int y = 1; y < height; y++) {
			double x = Math.cos(angle) * 10;
			double z = Math.sin(angle) * 10;
			cloud(x, bottom + y, z, 2 + random.nextDouble() * 0.8);
			if (y % 6 == 0) {
				put(x, bottom + y - 1, z, config.light(), true);
			}
			angle += way * 0.27;
		}
		cloud(Math.cos(angle) * 4, bottom + height, Math.sin(angle) * 4, 8);
		put(Math.cos(angle) * 4, bottom + height, Math.sin(angle) * 4, config.light(), true);
	}

	/** A small open temple with a green roof whose corners bend upwards. */
	private void pavilion(int height) {
		int half = 4;
		int low = 0;
		int high = 0;
		for (int x = -half; x <= half; x += half) {
			for (int z = -half; z <= half; z += half) {
				low = Math.min(low, ground(x, z));
				high = Math.max(high, ground(x, z));
			}
		}
		if (high - low > 7) {
			return;
		}
		for (int x = -half - 1; x <= half + 1; x++) {
			for (int z = -half - 1; z <= half + 1; z++) {
				for (int y = low - 1; y <= high; y++) {
					put(x, y, z, of(y == high ? Blocks.SMOOTH_STONE : Blocks.STONE_BRICKS), true);
				}
				for (int y = high + 1; y < high + height; y++) {
					put(x, y, z, of(Blocks.AIR), true);
				}
				if (Math.abs(x) == half && Math.abs(z) == half) {
					for (int y = high + 1; y <= high + height - 4; y++) {
						put(x, y, z, config.main(), true);
					}
				}
			}
		}
		for (int tier = 0; tier < 2; tier++) {
			int roof = high + height - 4 + tier * 3;
			int wide = tier == 0 ? 7 : 4;
			for (int x = -wide; x <= wide; x++) {
				for (int z = -wide; z <= wide; z++) {
					int far = Math.max(Math.abs(x), Math.abs(z));
					int near = Math.min(Math.abs(x), Math.abs(z));
					double y = roof + (wide - far) * 0.6 + (far > wide - 2 && near > wide - 3 ? (near + far - 2 * wide + 4) * 0.5 : 0);
					put(x, y, z, far == wide && near == wide ? of(Blocks.GOLD_BLOCK) : config.second(), true);
				}
			}
		}
		for (int y = 0; y < 3; y++) {
			put(0, high + height + 1 + y, 0, of(Blocks.GOLD_BLOCK), true);
		}
		put(0, high + height - 4, 0, of(Blocks.IRON_CHAIN), true);
		put(0, high + height - 5, 0, config.light(), true);
	}

	/** A flower bed on the ground of the sea, laid in rings and kept in order by somebody. */
	private void bed(int radius) {
		for (int x = -radius; x <= radius; x++) {
			for (int z = -radius; z <= radius; z++) {
				double far = Math.hypot(x, z);
				if (far > radius + 0.4) {
					continue;
				}
				int bottom = ground(x, z);
				int ring = (int) Math.round(radius - far);
				if (ring == 0 || ring == 4) {
					put(x, bottom, z, config.main(), true);
					if (Math.floorMod((int) (Math.atan2(z, x) * radius / 2), 4) == 0) {
						put(x, bottom + 1, z, config.light(), true);
					}
				} else {
					put(x, bottom - 1, z, config.second(), true);
					if (ring % 4 == 2 && Math.floorMod((int) Math.floor(Math.atan2(z, x) * far / 2 + 0.5), 2) == 0) {
						Block flower = FLOWERS[Math.floorMod(ring / 4 * 2 + (int) (Math.atan2(z, x) * 3), FLOWERS.length)];
						int stem = 1 + random.nextInt(3);
						for (int y = 0; y < stem; y++) {
							put(x, bottom + y, z, of(Blocks.WARPED_WART_BLOCK), true);
						}
						put(x, bottom + stem, z, random.nextInt(4) == 0 ? config.light() : of(flower), true);
					}
				}
			}
		}
	}

	/** A jellyfish of glass that stands still in the water. */
	private void jelly(int radius) {
		int room = level.getSeaLevel() - origin.getY();
		if (room < radius * 3) {
			return;
		}
		int y = radius * 2 + random.nextInt(Math.max(1, room - radius * 3 + 1));
		for (int i = -radius; i <= radius; i++) {
			for (int k = -radius; k <= radius; k++) {
				for (int j = 0; j <= radius; j++) {
					double far = Math.sqrt(i * i + k * k + j * j * 1.5);
					if (far <= radius && far > radius - 1.2) {
						put(i, y + j, k, j == 0 && (i + k) % 2 == 0 ? config.second() : config.main(), false);
					}
				}
			}
		}
		ball(0, y + 1, 0, 1.4, 1.4, config.light());
		for (int n = 0; n < radius * 2; n++) {
			double angle = n * Math.PI / radius;
			double phase = random.nextDouble() * 6;
			int length = radius + random.nextInt(radius);
			for (int t = 1; t < length; t++) {
				double far = (radius - 0.6) * (1 - t * 0.02) + Math.sin(t * 0.7 + phase) * 0.7;
				put(Math.cos(angle) * far, y - t, Math.sin(angle) * far, n % 2 == 0 ? config.second() : config.main(), false);
			}
		}
	}

	/** A flower with a bell that glows, on a long stem that follows the current. */
	private void bloom(int height) {
		int room = level.getSeaLevel() - origin.getY() - 4;
		if (room < 6) {
			return;
		}
		int high = Math.min(height, room);
		double angle = random.nextDouble() * Math.PI * 2;
		double phase = random.nextDouble() * 6;
		Block petal = FLOWERS[random.nextInt(FLOWERS.length)];
		double x = 0;
		double z = 0;
		for (double y = -1; y <= high; y += 0.5) {
			double far = Math.sin(y * 0.35 + phase) * 1.2 + y * 0.15;
			x = Math.cos(angle) * far;
			z = Math.sin(angle) * far;
			put(x, y, z, config.main(), false);
			if (y > 2 && random.nextInt(7) == 0) {
				double side = random.nextDouble() * Math.PI * 2;
				for (int t = 1; t < 4; t++) {
					put(x + Math.cos(side) * t, y + t * 0.4, z + Math.sin(side) * t, config.main(), false);
				}
			}
		}
		for (double turn = 0; turn < Math.PI * 2; turn += 0.12) {
			double wave = Math.abs(Math.sin(turn * 2.5));
			for (double t = 0.6; t < 3 + wave * 1.6; t += 0.5) {
				put(x + Math.cos(turn) * t, high + 1 + t * t * 0.16, z + Math.sin(turn) * t, t > 2.4 + wave ? config.second() : of(petal), false);
			}
		}
		ball(x, high + 2, z, 1, 1, config.light());
	}
}
