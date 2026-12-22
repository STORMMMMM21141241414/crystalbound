package io.github.crystalbound.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Landmarks of Sunken Library, Ember Orchard and Bloodrose Thicket. */
record LandmarksE(WorldGenLevel level, BlockPos origin, LandmarkFeature.Config config, RandomSource random) {
	private static final int REACH = 15;

	void place(int size) {
		switch (config.shape()) {
			case SHELVES -> shelves(size);
			case TOME -> tome(size);
			case SCROLL -> scroll(size);
			case ORCHARD -> orchard(size);
			case HEAP -> heap(size);
			case ROSE -> rose(size);
			case BRIARS -> briars(size);
			case HEDGE -> hedge(size);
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
		// The library is sunken, nothing of it may look out of the sea.
		if (sunken() && pos.getY() >= level.getSeaLevel() - 2) {
			return;
		}
		if (!level.isOutsideBuildHeight(pos) && (replaceSolid || !level.getBlockState(pos).isSolidRender())) {
			level.setBlock(pos, state, Block.UPDATE_CLIENTS);
		}
	}

	private boolean sunken() {
		return config.shape() == LandmarkFeature.Shape.SHELVES || config.shape() == LandmarkFeature.Shape.TOME || config.shape() == LandmarkFeature.Shape.SCROLL;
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

	private int ground(double x, double z) {
		int dx = Math.clamp(Math.round(x), -REACH, REACH);
		int dz = Math.clamp(Math.round(z), -REACH, REACH);
		return level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX() + dx, origin.getZ() + dz) - origin.getY();
	}

	/** Bookcases as long as reefs. Somebody has built them in a curve, and the sea has taken pieces out. */
	private void shelves(int height) {
		double angle = random.nextDouble() * Math.PI;
		double phase = random.nextDouble() * 6;
		double hole = random.nextDouble() * 12 - 6;
		Block[] books = {Blocks.RED_TERRACOTTA, Blocks.BLUE_TERRACOTTA, Blocks.GREEN_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.PURPLE_TERRACOTTA, Blocks.CYAN_TERRACOTTA, Blocks.BROWN_TERRACOTTA};
		for (double along = -13; along <= 13; along += 0.5) {
			double aside = Math.sin(along * 0.22 + phase) * 3.5;
			double x = Math.cos(angle) * along - Math.sin(angle) * aside;
			double z = Math.sin(angle) * along + Math.cos(angle) * aside;
			int bottom = ground(x, z);
			double top = height * (0.75 + 0.25 * Math.sin(along * 0.5 + phase * 2)) * (Math.abs(along) > 11 ? 0.6 : 1);
			int column = (int) Math.floor(along + 0.5);
			for (int y = -2; y <= top; y++) {
				if (Math.hypot(along - hole, (y - top * 0.55) * 1.2) < 2.6) {
					continue;
				}
				boolean frame = y <= 0 || y % 4 == 0 || Math.floorMod(column, 6) == 0 || y + 1 > top;
				Block book = books[Math.floorMod(column * 7 + y / 4 * 3 + column / 6, books.length)];
				boolean gap = !frame && random.nextInt(7) == 0;
				for (int deep = -1; deep <= 1; deep++) {
					BlockState state = frame || deep == 0 ? config.main() : gap ? null : of(random.nextInt(4) == 0 ? Blocks.BOOKSHELF : book);
					if (state != null) {
						put(x - Math.sin(angle) * deep, bottom + y, z + Math.cos(angle) * deep, y % 8 == 0 && Math.floorMod(column, 6) == 3 && deep != 0 ? config.light() : state, false);
					}
				}
			}
		}
	}

	/** An open book as big as a house, its pages curved up by the water. */
	private void tome(int half) {
		double angle = random.nextDouble() * Math.PI;
		double lean = random.nextDouble() * 0.3;
		double deepest = 0;
		for (int side = -half; side <= half; side += half) {
			deepest = Math.max(deepest, ground(Math.cos(angle) * side, Math.sin(angle) * side));
		}
		for (double side = -half; side <= half; side += 0.5) {
			double far = Math.abs(side) / half;
			double page = Math.sin(Math.min(1, far * 1.05) * Math.PI) * 2.4 + 1.2;
			for (double along = -half * 0.75; along <= half * 0.75; along += 0.5) {
				double x = Math.cos(angle) * side - Math.sin(angle) * along;
				double z = Math.sin(angle) * side + Math.cos(angle) * along;
				double base = deepest + far * 1.6 + along * lean * 0.4;
				for (double y = -3; y <= 0; y++) {
					put(x, base + y, z, config.main(), false);
				}
				if (far > 0.96 || Math.abs(along) > half * 0.7) {
					continue;
				}
				for (double y = 1; y <= page; y++) {
					boolean top = y + 1 > page;
					boolean line = top && Math.floorMod((int) Math.floor(along + 0.5), 3) == 0 && far > 0.18 && far < 0.8 && Math.floorMod((int) Math.floor(side * 1.3), 7) != 0;
					put(x, base + y, z, line ? of(Blocks.GRAY_CONCRETE) : config.second(), false);
				}
			}
		}
		// Pages that come loose and stand in the water
		for (int n = 0; n < 3; n++) {
			double way = random.nextBoolean() ? 1 : -1;
			for (double t = 0; t < half * 0.8; t += 0.4) {
				double side = way * (t * 0.35 + Math.sin(t * 0.5 + n) * 0.8);
				for (double along = -half * 0.45; along <= half * 0.45; along += 0.5) {
					put(Math.cos(angle) * side - Math.sin(angle) * along, deepest + 2 + t, Math.sin(angle) * side + Math.cos(angle) * along, config.second(), false);
				}
			}
		}
		for (double along = -half * 0.75; along <= half * 0.75; along += 1.5) {
			put(-Math.sin(angle) * along, deepest + 1.5, Math.cos(angle) * along, config.light(), true);
		}
	}

	/** A scroll that stands on its end, half unrolled. */
	private void scroll(int wanted) {
		int bottom = ground(0, 0);
		int height = Math.min(wanted, level.getSeaLevel() - origin.getY() - bottom - 6);
		double turn = random.nextDouble() * Math.PI * 2;
		for (int y = -2; y <= height; y++) {
			for (double a = 0; a < Math.PI * 7; a += 0.14) {
				// Wound up in the middle, and the end of it flies out into the sea
				double radius = a < Math.PI * 4 ? 1.2 + a * 0.14 : 2.96 + (a - Math.PI * 4) * 0.75;
				if (a > Math.PI * 4 && (y < 1 || y > height - 1 - Math.sin(a) * 1.5)) {
					continue;
				}
				boolean edge = y <= 0 || y >= height - 1;
				put(Math.cos(turn + a) * radius, bottom + y, Math.sin(turn + a) * radius, edge && a < Math.PI * 4 ? config.second() : y % 3 == 0 && a > Math.PI * 3 && Math.floorMod((int) (a * 5), 5) > 0 ? of(Blocks.LIGHT_GRAY_CONCRETE) : config.main(), false);
			}
			put(0, bottom + y, 0, y % 4 == 0 ? config.light() : of(Blocks.DARK_OAK_PLANKS), false);
		}
		ball(0, bottom + height + 1.5, 0, 1.4, config.second());
	}

	/** A fruit tree of charcoal. The fruits glow and hang on chains. */
	private void orchard(int height) {
		boolean elder = height > 15;
		double trunk = elder ? 1.9 : 0.9;
		double x = 0;
		double z = 0;
		double lean = random.nextDouble() * Math.PI * 2;
		double fork = height * 0.42;
		for (double y = -2; y < fork; y += 0.5) {
			double wide = trunk * (1.25 - 0.4 * Math.max(0, y) / fork) + (y < 1 ? 0.7 : 0);
			x = Math.cos(lean) * y * 0.12;
			z = Math.sin(lean) * y * 0.12;
			for (double i = -Math.ceil(wide); i <= wide; i++) {
				for (double k = -Math.ceil(wide); k <= wide; k++) {
					if (i * i + k * k <= wide * wide + 0.2) {
						put(x + i, y, z + k, random.nextInt(16) == 0 ? of(Blocks.MAGMA_BLOCK) : config.main(), false);
					}
				}
			}
		}
		int branches = elder ? 9 : 5;
		for (int n = 0; n < branches; n++) {
			double angle = n * 2.4 + lean;
			double length = height * (0.4 + random.nextDouble() * 0.16);
			double px = x;
			double py = fork - 1;
			double pz = z;
			for (double t = 0; t < length; t += 0.5) {
				double s = t / length;
				px = x + Math.cos(angle) * t * (0.55 + n % 3 * 0.15);
				py = fork - 1 + t * (0.95 - s * 0.45) * (0.7 + n % 3 * 0.2);
				pz = z + Math.sin(angle) * t * (0.55 + n % 3 * 0.15);
				put(px, py, pz, config.main(), false);
				if (elder && s < 0.6) {
					put(px, py - 1, pz, config.main(), false);
				}
			}
			// A flat crown whose leaves have turned to cinders
			double wide = height * 0.17 + 1.2;
			for (double i = -Math.ceil(wide); i <= wide; i++) {
				for (double k = -Math.ceil(wide); k <= wide; k++) {
					double far = Math.hypot(i, k) / wide;
					if (far > 1) {
						continue;
					}
					for (double j = 0; j <= (1 - far * far) * (elder ? 3 : 2); j++) {
						if (random.nextInt(9) > 0) {
							put(px + i, py + j, pz + k, random.nextInt(5) == 0 ? config.second() : random.nextInt(3) == 0 ? of(Blocks.BROWN_TERRACOTTA) : of(Blocks.GRAY_TERRACOTTA), false);
						}
					}
					if (random.nextInt(elder ? 15 : 13) == 0) {
						int chain = 1 + random.nextInt(elder ? 5 : 2);
						for (int j = 1; j <= chain; j++) {
							put(px + i, py - j, pz + k, of(Blocks.IRON_CHAIN), false);
						}
						put(px + i, py - chain - 1, pz + k, config.light(), false);
						if (elder && random.nextInt(3) == 0) {
							ball(px + i, py - chain - 2, pz + k, 1, config.light());
						}
					}
				}
			}
		}
	}

	/** Fallen fruits, swept together by somebody who has not come back. */
	private void heap(int radius) {
		for (int n = 0; n < radius * 5; n++) {
			double angle = n * 2.4;
			double far = radius * Math.sqrt((n + 0.5) / (radius * 5.0)) * 1.3;
			double x = Math.cos(angle) * far;
			double z = Math.sin(angle) * far;
			double y = ground(x, z) + Math.max(0, radius * 0.9 - far * 0.8);
			ball(x, y, z, 1 + random.nextDouble() * 0.6, random.nextInt(5) == 0 ? config.light() : random.nextInt(3) == 0 ? of(Blocks.ORANGE_TERRACOTTA) : random.nextInt(2) == 0 ? config.second() : config.main());
		}
		// The ladder he used leans on it
		double turn = random.nextDouble() * Math.PI * 2;
		for (double t = 0; t < radius * 2.2; t += 0.5) {
			for (int side = -1; side <= 1; side += 2) {
				put(Math.cos(turn) * (radius * 1.7 - t * 0.6) - Math.sin(turn) * side, t, Math.sin(turn) * (radius * 1.7 - t * 0.6) + Math.cos(turn) * side, of(Blocks.STRIPPED_DARK_OAK_WOOD), false);
			}
			if (Math.floorMod((int) (t * 2), 4) == 0) {
				put(Math.cos(turn) * (radius * 1.7 - t * 0.6), t, Math.sin(turn) * (radius * 1.7 - t * 0.6), of(Blocks.STRIPPED_DARK_OAK_WOOD), false);
			}
		}
	}

	/** Goes along a line and lets thorns stand out of it. */
	private void stem(double x, double y, double z, double wide, int n) {
		ball(x, y, z, wide, config.main());
		if (n % 7 == 0) {
			double angle = n * 1.7;
			for (int t = 1; t <= 2; t++) {
				put(x + Math.cos(angle) * (wide + t - 0.4), y + t * 0.5, z + Math.sin(angle) * (wide + t - 0.4), of(Blocks.STRIPPED_MANGROVE_WOOD), false);
			}
		}
	}

	/** A rose as high as a house. */
	private void rose(int height) {
		double angle = random.nextDouble() * Math.PI * 2;
		double bend = random.nextDouble() * 0.3;
		double x = 0;
		double z = 0;
		int n = 0;
		for (double y = -2; y < height; y += 0.5, n++) {
			double far = Math.sin(y * 0.18) * 2 + y * y / height * bend;
			x = Math.cos(angle) * far;
			z = Math.sin(angle) * far;
			stem(x, y, z, height > 16 ? 1 : 0.6, n);
			if (n % 12 == 9 && y < height * 0.75) {
				double side = n * 2.1;
				for (double t = 1; t < 6; t += 0.5) {
					double leaf = Math.sin(t / 6 * Math.PI) * 1.8;
					for (double w = -leaf; w <= leaf; w += 0.5) {
						put(x + Math.cos(side) * t - Math.sin(side) * w, y + t * 0.3 - t * t * 0.05, z + Math.sin(side) * t + Math.cos(side) * w, of(Math.abs(w) < 0.4 ? Blocks.LIME_TERRACOTTA : Blocks.GREEN_TERRACOTTA), false);
					}
				}
			}
		}
		// Petals in rows, the inner ones closed, the outer ones bent back
		double wide = 2.6 + height * 0.14;
		for (int row = 0; row < 4; row++) {
			double open = 0.25 + row * 0.28;
			double long1 = wide * (0.75 + row * 0.12);
			for (double a = 0; a < Math.PI * 2; a += 0.09) {
				double edge = 0.8 + 0.2 * Math.abs(Math.sin(a * 2.5 + row * 0.9));
				for (double t = 0; t < long1 * edge; t += 0.45) {
					double out = 0.6 + row * 0.5 + Math.sin(Math.min(1.5, t / long1 * 1.5)) * wide * open;
					double up = t * (1.05 - row * 0.2) - (row == 3 ? t * t * 0.08 : 0);
					Block petal = row % 2 == 0 ? Blocks.RED_CONCRETE : t > long1 * edge - 0.9 ? Blocks.PINK_TERRACOTTA : Blocks.RED_TERRACOTTA;
					put(x + Math.cos(a) * out, height + up, z + Math.sin(a) * out, of(petal), false);
				}
			}
		}
		ball(x, height + 1, z, 1.2, config.light());
	}

	/** Thick briars that crawl over the ground in high arches. */
	private void briars(int height) {
		int count = 2 + random.nextInt(2);
		for (int c = 0; c < count; c++) {
			double angle = c * Math.PI / count + random.nextDouble() * 0.6;
			double phase = random.nextDouble() * 6;
			double high = height * (0.6 + random.nextDouble() * 0.4);
			int n = 0;
			for (double along = -14; along <= 14; along += 0.35, n++) {
				double aside = Math.sin(along * 0.3 + phase) * 3;
				double x = Math.cos(angle) * along - Math.sin(angle) * aside;
				double z = Math.sin(angle) * along + Math.cos(angle) * aside;
				double y = high * Math.abs(Math.cos(along * Math.PI / 14 + phase * 0.2)) - 1;
				stem(x, y, z, 1.1, n);
				if (n % 17 == 5) {
					ball(x, y + 2, z, 1.4, of(random.nextInt(3) == 0 ? Blocks.PINK_TERRACOTTA : Blocks.RED_CONCRETE));
					put(x, y + 3.5, z, config.light(), true);
				} else if (n % 11 == 3) {
					ball(x + 1, y - 1, z, 1, of(Blocks.AZALEA_LEAVES).setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
				}
			}
		}
	}

	/** A piece of a maze. The way through is always there, but not always the same. */
	private void hedge(int half) {
		int cells = (half * 2 + 1) / 4;
		int size = cells * 2 + 1;
		boolean[][] open = new boolean[size][size];
		carve(open, 1, 1);
		open[1][0] = true;
		open[size - 2][size - 1] = true;
		int heart = cells / 2 * 2 + 1;
		int low = ground(0, 0);
		for (int x = 0; x < size * 2; x++) {
			for (int z = 0; z < size * 2; z++) {
				int dx = x - size;
				int dz = z - size;
				int bottom = ground(dx, dz);
				if (Math.abs(bottom - low) > 6 || open[x / 2][z / 2]) {
					continue;
				}
				for (int y = -1; y < 4; y++) {
					put(dx, bottom + y, dz, random.nextInt(9) == 0 ? config.second() : random.nextInt(24) == 0 ? of(Blocks.RED_CONCRETE) : config.main(), false);
				}
			}
		}
		double x = heart * 2 + 0.5 - size;
		double z = heart * 2 + 0.5 - size;
		int bottom = ground(x, z);
		for (int y = 0; y < 6; y++) {
			put(x, bottom + y, z, y == 5 ? config.light() : of(Blocks.POLISHED_BLACKSTONE), true);
		}
	}

	private void carve(boolean[][] open, int x, int z) {
		open[x][z] = true;
		int first = random.nextInt(4);
		int way = random.nextBoolean() ? 1 : 3;
		for (int n = 0; n < 4; n++) {
			int d = (first + n * way) % 4;
			int nx = x + (d == 0 ? 2 : d == 2 ? -2 : 0);
			int nz = z + (d == 1 ? 2 : d == 3 ? -2 : 0);
			if (nx > 0 && nz > 0 && nx < open.length && nz < open.length && !open[nx][nz]) {
				open[(x + nx) / 2][(z + nz) / 2] = true;
				carve(open, nx, nz);
			}
		}
	}
}
