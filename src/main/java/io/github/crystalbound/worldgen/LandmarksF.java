package io.github.crystalbound.worldgen;

import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Landmarks of Twilight Reach, Frostglass Spires and Soulwillow Valley. */
record LandmarksF(WorldGenLevel level, BlockPos origin, LandmarkFeature.Config config, RandomSource random) {
	private static final int REACH = 15;

	void place(int size) {
		switch (config.shape()) {
			case DIAL -> dial(size);
			case SUNSET -> sunset(size);
			case SHADE -> shade(size);
			case KEEP -> keep(size);
			case FROZEN -> frozen(size);
			case PANES -> panes(size);
			case WILLOW -> willow(size);
			case FERRY -> ferry(size);
			case FRAME -> frame(size);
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
		return level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, origin.getX() + dx, origin.getZ() + dz) - origin.getY();
	}

	/** Colours the ground itself, where it is not too far from the height of the landmark. */
	private void shadow(double x, double z) {
		int y = ground(x, z) - 1;
		if (Math.abs(y) < 7) {
			put(x, y, z, of(random.nextInt(4) == 0 ? Blocks.GRAY_CONCRETE_POWDER : Blocks.BLACK_CONCRETE_POWDER), true);
		}
	}

	/** A sundial for giants. Its shadow is longer than it should be. */
	private void dial(int radius) {
		double angle = random.nextDouble() * Math.PI * 2;
		for (int x = -radius; x <= radius; x++) {
			for (int z = -radius; z <= radius; z++) {
				double far = Math.hypot(x, z);
				if (far > radius + 0.3) {
					continue;
				}
				double turn = Math.atan2(z, x) / (Math.PI * 2) * 12;
				boolean mark = far > radius * 0.7 && far < radius - 1 && Math.abs(turn - Math.round(turn)) < 0.6 / far * 2;
				int low = Math.max(-5, ground(x, z) - 1);
				for (int y = low; y <= 1; y++) {
					put(x, y, z, y < 1 ? config.main() : far > radius - 1 ? config.second() : mark ? config.light() : config.main(), y == 1);
				}
				put(x, 2, z, of(Blocks.AIR), true);
			}
		}
		double long1 = radius * 0.95;
		for (double t = 0; t <= long1; t += 0.4) {
			// The hand is a triangle that stands on the disc
			for (double y = 1; y < 1 + t * 0.85; y += 0.8) {
				boolean edge = y + 1.4 > 1 + t * 0.85;
				put(Math.cos(angle) * (long1 * 0.6 - t), 1 + y, Math.sin(angle) * (long1 * 0.6 - t), edge ? config.second() : config.main(), false);
			}
		}
		for (double t = 0; t <= radius + 6; t += 0.4) {
			for (double w = -1 - t * 0.08; w <= 1 + t * 0.08; w += 0.5) {
				double x = -Math.cos(angle) * (long1 * 0.4 + t) - Math.sin(angle) * w;
				double z = -Math.sin(angle) * (long1 * 0.4 + t) + Math.cos(angle) * w;
				if (Math.hypot(x, z) < radius - 1) {
					put(x, 1, z, of(Blocks.BLACK_CONCRETE), true);
				} else if (Math.hypot(x, z) > radius + 0.5) {
					shadow(x, z);
				}
			}
		}
	}

	/** A sun that sinks into the ground and never quite gets there. */
	private void sunset(int radius) {
		double angle = random.nextDouble() * Math.PI;
		double sink = radius * 0.15;
		for (double side = -radius; side <= radius; side += 0.5) {
			for (double y = -3; y <= radius - sink; y++) {
				double far = Math.hypot(side, y + sink);
				if (far > radius) {
					continue;
				}
				for (double deep = -1.5; deep <= 1.5; deep += 0.75) {
					BlockState state = far > radius - 1.3 ? config.light() : far > radius * 0.55 ? config.main() : (int) (y + 40) % 3 == 0 ? of(Blocks.YELLOW_TERRACOTTA) : config.second();
					put(Math.cos(angle) * side - Math.sin(angle) * deep, y, Math.sin(angle) * side + Math.cos(angle) * deep, state, false);
				}
			}
		}
		for (int n = 0; n < 9; n++) {
			double a = Math.PI * n / 8;
			double long1 = radius * (n % 2 == 0 ? 0.42 : 0.24);
			for (double t = radius + 1.5; t < radius + 1.5 + long1; t += 0.4) {
				double side = Math.cos(a) * t;
				double thick = 0.8 - (t - radius) / long1 * 0.5;
				for (double w = -thick; w <= thick; w += 0.5) {
					put(Math.cos(angle) * side - Math.sin(angle) * w, Math.sin(a) * t - sink, Math.sin(angle) * side + Math.cos(angle) * w, n % 2 == 0 ? config.light() : config.main(), false);
				}
			}
		}
	}

	/** A leaning tree. What is really there is only half as big as its shadow. */
	private void shade(int height) {
		double angle = random.nextDouble() * Math.PI * 2;
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		for (double t = -2; t < height; t += 0.5) {
			double out = t * t / height * 0.35;
			ball(cos * out, t, sin * out, t < 3 ? 1.4 : 0.8, config.main());
		}
		double top = height * 0.35;
		for (int layer = 0; layer < 3; layer++) {
			double wide = height * (0.42 - layer * 0.09);
			for (double x = -wide; x <= wide; x++) {
				for (double z = -wide; z <= wide; z++) {
					if (Math.hypot(x, z) <= wide && random.nextInt(8) > 0) {
						BlockState leaf = random.nextInt(18) == 0 ? config.light() : random.nextInt(3) == 0 ? of(Blocks.RED_TERRACOTTA) : random.nextInt(4) == 0 ? of(Blocks.PURPLE_TERRACOTTA) : config.second();
						put(cos * top + x + layer, height - 2 + layer * 2, sin * top + z, leaf, false);
					}
				}
			}
		}
		// It falls towards the other side
		for (double t = 1; t < 14; t += 0.4) {
			double wide = t < 7 ? 0.8 : Math.sqrt(Math.max(0, 16 - (t - 10.5) * (t - 10.5)));
			for (double w = -wide; w <= wide; w += 0.5) {
				shadow(-cos * t - sin * w, -sin * t + cos * w);
			}
		}
	}

	/** A tower of thin glass. It gets narrower with every floor, and a light goes up in it. */
	private void keep(int height) {
		double turn = random.nextDouble() * Math.PI;
		for (int y = -4; y < height; y++) {
			double part = Math.max(0, y) / (double) height;
			double wide = height * 0.17 * (1 - part * 0.85) + 0.6;
			int floor = Math.floorMod(y, 6);
			for (double x = -Math.ceil(wide) - 1; x <= wide + 1; x++) {
				for (double z = -Math.ceil(wide) - 1; z <= wide + 1; z++) {
					double a = Math.atan2(z, x) + turn;
					// Six corners
					double edge = Math.hypot(x, z) * Math.cos((a % (Math.PI / 3) + Math.PI / 3) % (Math.PI / 3) - Math.PI / 6);
					if (edge > wide + (floor == 0 ? 0.9 : 0)) {
						continue;
					}
					boolean wall = edge > wide - 1.1;
					boolean corner = Math.hypot(x, z) > wide * 1.02;
					if (y <= 0 || floor == 0) {
						put(x, y, z, config.second(), false);
					} else if (wall) {
						put(x, y, z, corner ? of(Blocks.BLUE_ICE) : config.main(), false);
					} else if (Math.hypot(x, z) < 0.8 && floor == 3) {
						put(x, y, z, config.light(), false);
					}
				}
			}
		}
		for (double y = height; y < height * 1.25; y++) {
			put(0, y, 0, of(Blocks.BLUE_ICE), false);
		}
		for (int n = 0; n < 7; n++) {
			double a = n * Math.PI * 2 / 7 + turn;
			double far = height * 0.2 + 2 + n % 2;
			int high = height / 5 + random.nextInt(Math.max(1, height / 4));
			for (int y = -3; y < high; y++) {
				double lean = 1 + Math.max(0, y) * 0.03;
				ball(Math.cos(a) * far * lean, y, Math.sin(a) * far * lean, y < high * 0.5 ? 1 : 0.4, n % 2 == 0 ? config.main() : config.second());
			}
		}
	}

	/** One of two in a block of ice, in the middle of a blow. */
	private void soldier(double x, double y, double z, double way, Block cloth, boolean strikes) {
		double cos = Math.cos(way);
		double sin = Math.sin(way);
		for (int s = -1; s <= 1; s += 2) {
			put(x - sin * s * 0.6 + cos * s * 0.7, y, z + cos * s * 0.6 + sin * s * 0.7, config.second(), true);
			put(x - sin * s * 0.6, y + 1, z + cos * s * 0.6, config.second(), true);
			put(x - sin * s * 1.4, y + (strikes ? 4 : 3), z + cos * s * 1.4, of(cloth), true);
		}
		for (int j = 2; j < 4; j++) {
			put(x, y + j, z, of(cloth), true);
			put(x - sin * 0.8, y + j, z + cos * 0.8, of(cloth), true);
		}
		put(x, y + 4, z, of(Blocks.SMOOTH_QUARTZ), true);
		put(x, y + 5, z, of(Blocks.IRON_BLOCK), true);
		for (double t = 1; t < 4; t += 0.5) {
			put(x - sin * 1.4 + cos * t, y + 3 + (strikes ? t * 0.7 : 0), z + cos * 1.4 + sin * t, of(Blocks.IRON_BLOCK), true);
		}
	}

	/** A battle that has not gone on for a thousand years. */
	private void frozen(int half) {
		double angle = random.nextDouble() * Math.PI;
		double tilt = random.nextDouble() * 0.3 - 0.15;
		int high = 8;
		for (double x = -half; x <= half; x++) {
			for (double z = -half * 0.55; z <= half * 0.55; z++) {
				double cut = Math.sin(x * 1.3) * 0.5 + Math.cos(z * 1.7) * 0.5;
				for (double y = -3; y <= high + cut; y++) {
					double rx = Math.cos(angle) * x - Math.sin(angle) * z;
					double rz = Math.sin(angle) * x + Math.cos(angle) * z;
					boolean corner = Math.abs(x) > half - 1 && Math.abs(z) > half * 0.55 - 1.2;
					if (Math.abs(x) > half - 0.8 && random.nextInt(6) == 0 && y > 4) {
						continue;
					}
					put(rx + y * tilt, y, rz, corner || y < 0 ? of(Blocks.PACKED_ICE) : config.main(), false);
				}
			}
		}
		for (int n = 0; n < (half > 7 ? 2 : 1); n++) {
			double aside = half > 7 ? n * 4.4 - 2.2 : 0;
			soldier(Math.cos(angle) * -2.6 - Math.sin(angle) * aside, 0, Math.sin(angle) * -2.6 + Math.cos(angle) * aside, angle, Blocks.RED_TERRACOTTA, n == 0);
			soldier(Math.cos(angle) * 2.8 - Math.sin(angle) * aside, 0, Math.sin(angle) * 2.8 + Math.cos(angle) * aside, angle + Math.PI, Blocks.BLUE_TERRACOTTA, n == 1);
		}
		put(0, 1, 0, config.light(), true);
	}

	/** Splinters of a window as big as a tower. They stick in the snow. */
	private void panes(int height) {
		int count = 4 + random.nextInt(3);
		Block[] colors = {Blocks.WHITE_STAINED_GLASS, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.PURPLE_STAINED_GLASS, Blocks.CYAN_STAINED_GLASS};
		for (int n = 0; n < count; n++) {
			double a = n * 2.4 + random.nextDouble();
			double far = n == 0 ? 0 : 4 + random.nextDouble() * 5;
			double cx = Math.cos(a) * far;
			double cz = Math.sin(a) * far;
			double turn = random.nextDouble() * Math.PI;
			double lean = random.nextDouble() * 0.7 - 0.35;
			double high = height * (n == 0 ? 1 : 0.4 + random.nextDouble() * 0.4);
			int bottom = ground(cx, cz);
			Block color = colors[(n + random.nextInt(2)) % colors.length];
			for (double y = -3; y < high; y += 0.5) {
				double left = -high * 0.3 * (1 - Math.max(0, y) / high * 0.6);
				double right = high * 0.3 * (1 - Math.max(0, y) / high);
				for (double w = left; w <= right; w += 0.5) {
					boolean edge = w - left < 0.9 || right - w < 0.9;
					put(cx + Math.cos(turn) * w - Math.sin(turn) * y * lean, bottom + y, cz + Math.sin(turn) * w + Math.cos(turn) * y * lean, edge ? config.second() : of(color), false);
				}
			}
			if (n < 2) {
				put(cx, bottom, cz, config.light(), true);
			}
		}
	}

	/** A willow whose leaves are only light. */
	private void willow(int height) {
		boolean elder = height > 17;
		double bend = random.nextDouble() * Math.PI * 2;
		double x = 0;
		double z = 0;
		for (double y = -3; y < height * 0.62; y += 0.5) {
			double wide = (elder ? 2.2 : 1.4) * (1.2 - 0.5 * Math.max(0, y) / height) + (y < 1.5 ? 0.8 : 0);
			x = Math.cos(bend) * Math.sin(y * 0.22) * 1.4;
			z = Math.sin(bend) * Math.sin(y * 0.22) * 1.4;
			ball(x, y, z, wide, config.main());
		}
		int branches = elder ? 13 : 9;
		for (int n = 0; n < branches; n++) {
			double a = n * Math.PI * 2 / branches + random.nextDouble() * 0.3;
			double out = height * (0.36 + random.nextDouble() * 0.16);
			for (double t = 0; t <= 1; t += 0.04) {
				double bx = x + Math.cos(a) * out * t;
				double bz = z + Math.sin(a) * out * t;
				double by = height * (0.58 + 0.38 * Math.sin(t * 2.2));
				ball(bx, by, bz, t < 0.4 ? 1 : 0.5, config.main());
				if (t < 0.25) {
					continue;
				}
				for (int strand = -1; strand <= 1; strand++) {
					if (random.nextInt(3) > 0) {
						continue;
					}
					double sx = bx - Math.sin(a) * strand * 1.6 * t;
					double sz = bz + Math.cos(a) * strand * 1.6 * t;
					double low = Math.max(ground(sx, sz) + 1 + random.nextInt(4), by - height * (0.35 + t * 0.4));
					for (double y = by + 0.5; y > low; y--) {
						boolean last = y - 1 <= low;
						put(sx + Math.sin(y * 0.5 + n) * 0.4, y, sz, last && random.nextInt(3) == 0 ? config.light() : random.nextInt(4) == 0 ? of(Blocks.BLUE_STAINED_GLASS) : random.nextInt(5) == 0 ? of(Blocks.CYAN_STAINED_GLASS) : config.second(), false);
					}
				}
			}
		}
	}

	/** A boat in the air above the river it came on. Its lamp still burns. */
	private void ferry(int half) {
		double angle = random.nextDouble() * Math.PI * 2;
		double high = 5 + random.nextInt(5);
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		for (double t = -half; t <= half; t += 0.5) {
			double end = Math.abs(t) / half;
			double wide = half * 0.36 * Math.sqrt(Math.max(0, 1 - end * end * 0.85));
			double keel = high + end * end * end * 3;
			for (double w = -wide; w <= wide; w += 0.5) {
				put(cos * t - sin * w, keel, sin * t + cos * w, config.main(), false);
			}
			for (int s = -1; s <= 1; s += 2) {
				for (int y = 0; y <= 2; y++) {
					put(cos * t - sin * (wide + 0.6) * s, keel + y, sin * t + cos * (wide + 0.6) * s, y == 2 ? config.second() : config.main(), false);
				}
			}
		}
		for (int s = -1; s <= 1; s += 2) {
			for (int y = 0; y < 6; y++) {
				double t = s * (half + 0.4 - Math.max(0, y - 3) * 0.4);
				put(cos * t, high + 3 + y, sin * t, config.second(), false);
			}
		}
		double lamp = half - 1.6;
		put(cos * lamp, high + 8, sin * lamp, of(Blocks.IRON_CHAIN), false);
		put(cos * lamp, high + 7, sin * lamp, of(Blocks.IRON_CHAIN), false);
		ball(cos * lamp, high + 5.6, sin * lamp, 0.9, config.light());
		// Long water that drips from it and does not arrive
		for (int n = 0; n < half * 2; n++) {
			double t = random.nextDouble() * half * 1.6 - half * 0.8;
			double w = random.nextDouble() * 3 - 1.5;
			int long1 = 1 + random.nextInt(4);
			for (int y = 1; y <= long1; y++) {
				put(cos * t - sin * w, high - y, sin * t + cos * w, of(Blocks.LIGHT_BLUE_STAINED_GLASS), false);
			}
		}
		// The oar stands in the ground, as if somebody wanted to come back
		double ox = -sin * half * 0.8;
		double oz = cos * half * 0.8;
		int bottom = ground(ox, oz);
		for (int y = -1; y < half; y++) {
			put(ox + y * 0.15, bottom + y, oz, config.second(), false);
			if (y >= half - 3) {
				put(ox + y * 0.15 + 1, bottom + y, oz, config.second(), false);
				put(ox + y * 0.15 - 1, bottom + y, oz, config.second(), false);
			}
		}
	}

	/** A memory in a golden frame. Some of it has already faded. */
	private void frame(int height) {
		double angle = random.nextDouble() * Math.PI;
		double lean = random.nextDouble() * 0.3 - 0.15;
		double half = height * 0.62;
		int fading = random.nextInt(3);
		double sun = random.nextDouble() * half - half / 2;
		for (double side = -half; side <= half; side += 0.5) {
			for (double y = -2; y <= height; y++) {
				double x = Math.cos(angle) * side - Math.sin(angle) * y * lean;
				double z = Math.sin(angle) * side + Math.cos(angle) * y * lean;
				boolean edge = Math.abs(side) > half - 1.2 || y < 2 || y > height - 1.2;
				if (edge) {
					put(x, y, z, y < 0 ? of(Blocks.STONE) : config.main(), false);
					put(x - Math.sin(angle), y, z + Math.cos(angle), y < 0 ? of(Blocks.STONE) : config.main(), false);
					continue;
				}
				// Holes grow from one corner
				double hole = Math.hypot(side - half * (fading - 1), y - height) - height * 0.25;
				if (hole < 0 || hole < height * 0.3 && random.nextInt(3) == 0) {
					continue;
				}
				double hill = height * 0.38 + Math.sin(side * 0.5 + sun) * height * 0.09;
				double tree = Math.abs(side + sun);
				BlockState state = Math.hypot(side - sun, y - height * 0.72) < 1.5 ? config.light()
						: y < hill ? of(y + 1.5 > hill ? Blocks.GREEN_TERRACOTTA : Blocks.CYAN_TERRACOTTA)
						: tree < 0.6 && y < hill + 3 ? of(Blocks.BROWN_TERRACOTTA)
						: Math.hypot(side + sun, y - hill - 3.5) < 1.7 ? of(Blocks.BLUE_TERRACOTTA)
						: y > height * 0.8 ? of(Blocks.LIGHT_BLUE_CONCRETE) : config.second();
				put(x, y, z, state, false);
			}
		}
	}
}
