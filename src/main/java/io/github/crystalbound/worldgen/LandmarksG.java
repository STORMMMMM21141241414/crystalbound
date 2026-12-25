package io.github.crystalbound.worldgen;

import io.github.crystalbound.worldgen.LandmarkFeature.Brush;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Landmarks of Thunder Steps, Shattered Moor and Starfall Crater. */
record LandmarksG(Brush brush, LandmarkFeature.Config config, RandomSource random) {
	LandmarksG(Brush brush) {
		this(brush, brush.config(), brush.random());
	}

	void place(int size) {
		switch (config.shape()) {
			case FLIGHT -> flight(size);
			case FORK -> fork(size);
			case CAUSEWAY -> causeway(size);
			case SLABS -> slabs(size);
			case RIFT -> rift(size);
			case HALVES -> halves(size);
			case CRATER -> crater(size);
			case COMET -> comet(size);
			case ORRERY -> orrery(size);
			default -> throw new IllegalStateException(config.shape() + " is not one of these");
		}
	}

	private static BlockState of(Block block) {
		return block.defaultBlockState();
	}

	private void put(double x, double y, double z, BlockState state) {
		brush.put(x, y, z, state, false);
	}

	/** Stairs for somebody forty feet tall. A flash is still on its way up. */
	private void flight(int height) {
		double angle = random.nextInt(4) * Math.PI / 2;
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		int steps = height / 3;
		double deep = 24.0 / steps;
		int half = 4 + height / 8;
		int lit = random.nextInt(steps);
		for (int n = 0; n < steps; n++) {
			int high = (n + 1) * 3;
			for (double t = n * deep; t < (n + 1) * deep; t++) {
				for (double w = -half; w <= half; w++) {
					double x = cos * (t - 12) - sin * w;
					double z = sin * (t - 12) + cos * w;
					int low = Math.max(-6, brush.ground(x, z) - 2);
					boolean front = t - n * deep < 1;
					for (int y = low; y < high; y++) {
						boolean top = y == high - 1;
						// Six-sided columns, seen from the side they are stripes
						boolean joint = Math.floorMod((int) w + (y / 3 % 2), 3) == 0;
						BlockState state = top ? front ? of(Blocks.POLISHED_BASALT) : config.second() : joint ? config.second() : config.main();
						if (n == lit && front && !top && Math.floorMod((int) w * 2 + y, 5) == 0) {
							state = config.light();
						}
						put(x, y, z, state);
					}
				}
			}
			// Broken corners
			if (random.nextInt(3) == 0) {
				double w = random.nextBoolean() ? half : -half;
				for (int i = 0; i < 6; i++) {
					double x = cos * (n * deep - 12) - sin * (w - Math.signum(w) * (i % 3));
					double z = sin * (n * deep - 12) + cos * (w - Math.signum(w) * (i % 3));
					brush.put(x, high - 1 - i / 3, z, of(Blocks.AIR), true);
				}
			}
		}
		double x = 0;
		for (int n = lit; n < steps; n++) {
			// The flash jumps from step to step
			double next = Math.clamp(x + random.nextInt(5) - 2, -half + 1.0, half - 1.0);
			for (double t = 0; t < 1; t += 0.1) {
				double along = (n + t) * deep - 12 + 0.5;
				double w = x + (next - x) * t;
				put(cos * along - sin * w, (n + 1) * 3 + (t > 0.8 ? (t - 0.8) * 15 : 0), sin * along + cos * w, of(Blocks.YELLOW_STAINED_GLASS));
			}
			x = next;
		}
	}

	private void bolt(double x, double y, double z, double angle, double down, int pieces, double wide) {
		for (int n = 0; n < pieces; n++) {
			double way = angle + (n % 2 == 0 ? 0.9 : -0.9) + random.nextDouble() * 0.4;
			double long1 = 3 + random.nextDouble() * 2;
			for (double t = 0; t < long1; t += 0.4) {
				double bx = x + Math.cos(way) * t * 0.75;
				double bz = z + Math.sin(way) * t * 0.75;
				double by = y - t * down;
				brush.ball(bx, by, bz, wide * (1 - 0.5 * n / pieces), n % 3 == 1 ? config.second() : config.main());
				if (wide > 0.6 && random.nextInt(4) == 0) {
					brush.put(bx, by, bz, config.light(), true);
				}
			}
			x += Math.cos(way) * long1 * 0.75;
			z += Math.sin(way) * long1 * 0.75;
			y -= long1 * down;
			if (wide > 0.6 && n > 0) {
				bolt(x, y, z, way + (random.nextBoolean() ? 1.2 : -1.2), 0.6, 2, 0.4);
			}
		}
	}

	/** A flash that froze on the way down. */
	private void fork(int height) {
		double angle = random.nextDouble() * Math.PI * 2;
		int pieces = height / 4;
		// It has to arrive at the ground right here
		bolt(-Math.cos(angle) * pieces * 1.7, height, -Math.sin(angle) * pieces * 1.7, angle, 1.05, pieces, 1);
		for (int y = -2; y < 5; y++) {
			brush.ball(0, y, 0, 1.1 - Math.max(0, y) * 0.12, y % 2 == 0 ? config.main() : config.light());
		}
		for (int n = 0; n < 7; n++) {
			double a = n * Math.PI * 2 / 7;
			for (double t = 1.5; t < 5 + n % 3; t += 0.5) {
				double x = Math.cos(a + t * 0.12) * t;
				double z = Math.sin(a + t * 0.12) * t;
				int y = brush.ground(x, z) - 1;
				if (Math.abs(y) < 6) {
					brush.put(x, y, z, t < 3 ? of(Blocks.MAGMA_BLOCK) : of(Blocks.BLACKSTONE), true);
				}
			}
		}
	}

	/** Columns with six sides, close together and all of different height. */
	private void causeway(int radius) {
		int far = Math.min(radius, 12);
		double turn = random.nextDouble() * Math.PI * 2;
		for (int q = -6; q <= 6; q++) {
			for (int r = -6; r <= 6; r++) {
				double cx = q * 2.6 + (r % 2 == 0 ? 0 : 1.3);
				double cz = r * 2.3;
				double away = Math.hypot(cx, cz);
				if (away > far) {
					continue;
				}
				// Higher towards one side
				double slope = (Math.cos(turn) * cx + Math.sin(turn) * cz) / far;
				int bottom = brush.ground(cx, cz);
				int high = (int) Math.max(1, (1 - away / far) * radius * 0.5 + slope * radius * 0.45 + random.nextInt(4));
				boolean lit = random.nextInt(11) == 0;
				for (int y = -3; y <= high; y++) {
					for (double x = -1; x <= 1; x++) {
						for (double z = -1; z <= 1; z++) {
							if (Math.abs(x) + Math.abs(z) < 2 || (q + r) % 2 == 0) {
								BlockState state = y == high ? lit && x == 0 && z == 0 ? config.light() : config.second() : config.main();
								put(cx + x, bottom + y, cz + z, state);
							}
						}
					}
				}
			}
		}
	}

	/** Pieces of the ground that do not know they are broken. They hang just above where they belong. */
	private void slabs(int radius) {
		int count = 3 + random.nextInt(4);
		for (int n = 0; n < count; n++) {
			double a = n * 2.4 + random.nextDouble();
			double far = n == 0 ? 0 : 5 + random.nextDouble() * 5;
			double cx = Math.cos(a) * far;
			double cz = Math.sin(a) * far;
			double wide = n == 0 ? radius * 0.75 : radius * (0.3 + random.nextDouble() * 0.25);
			double high = brush.ground(cx, cz) + 2 + n % 3 * 2.4 + random.nextDouble() * 2;
			double tiltX = random.nextDouble() * 0.3 - 0.15;
			double tiltZ = random.nextDouble() * 0.3 - 0.15;
			double turn = random.nextDouble() * Math.PI;
			int corners = 4 + random.nextInt(3);
			for (double x = -wide; x <= wide; x++) {
				for (double z = -wide; z <= wide; z++) {
					double angle = Math.atan2(z, x) + turn;
					double part = Math.PI * 2 / corners;
					double edge = Math.hypot(x, z) * Math.cos((angle % part + part) % part - part / 2);
					if (edge > wide * 0.8) {
						continue;
					}
					double y = high + x * tiltX + z * tiltZ;
					int thick = (int) (1 + (1 - edge / wide) * wide * 0.5);
					put(cx + x, y, cz + z, config.main());
					for (int d = 1; d <= thick; d++) {
						boolean cut = edge > wide * 0.8 - 1.2;
						put(cx + x, y - d, cz + z, cut ? of(Blocks.LIGHT_BLUE_STAINED_GLASS) : d == thick && random.nextInt(12) == 0 ? config.light() : config.second());
					}
				}
			}
			if (n == 0) {
				// A little tree went up with it and stands as before
				for (int y = 1; y < 5; y++) {
					put(cx, high + y, cz, of(Blocks.DARK_OAK_LOG));
				}
				brush.ball(cx, high + 6, cz, 2, of(Blocks.PURPLE_STAINED_GLASS));
				brush.ball(cx, high + 6, cz, 0.6, config.light());
			}
		}
	}

	/** A crack through everything. What was above it now floats. */
	private void rift(int half) {
		double angle = random.nextDouble() * Math.PI;
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		double bend = random.nextDouble() * 6;
		for (double t = -half; t <= half; t += 0.5) {
			// Zigzag instead of a curve
			double aside = Math.abs((t + bend + 40) % 8 - 4) - 2;
			double wide = 2.6 * (1 - Math.abs(t) / half) + 0.6;
			for (double w = -wide - 1; w <= wide + 1; w += 0.5) {
				double x = cos * t - sin * (w + aside);
				double z = sin * t + cos * (w + aside);
				int top = brush.ground(x, z) - 1;
				int depth = (int) (5 * (1 - Math.abs(t) / half) + 2);
				boolean wall = Math.abs(w) > wide;
				if (Math.abs(top) > 8) {
					continue;
				}
				for (int y = top; y > top - depth; y--) {
					brush.put(x, y, z, wall ? random.nextInt(3) == 0 ? config.second() : config.main() : of(Blocks.AIR), true);
				}
				brush.put(x, top - depth, z, !wall && Math.abs(w) < wide * 0.5 ? config.light() : config.second(), true);
				if (!wall) {
					brush.put(x, top + 1, z, of(Blocks.AIR), true);
				}
			}
		}
		for (int n = 0; n < half; n++) {
			double t = random.nextDouble() * half * 1.6 - half * 0.8;
			double high = brush.ground(cos * t, sin * t) + 3 + random.nextInt(9);
			double size = 0.5 + random.nextDouble() * 1.3;
			double x = cos * t + random.nextDouble() * 4 - 2;
			double z = sin * t + random.nextDouble() * 4 - 2;
			brush.ball(x, high, z, size, random.nextInt(3) == 0 ? config.second() : of(Blocks.PURPLE_STAINED_GLASS));
			if (size > 1) {
				put(x, high + Math.ceil(size), z, of(Blocks.MOSS_BLOCK));
			}
		}
	}

	/** A tower that was cut in two. One half stands a step beside the other, and higher. */
	private void halves(int height) {
		double angle = random.nextInt(4) * Math.PI / 2;
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		double wide = 3.4 + height / 10.0;
		for (int side = -1; side <= 1; side += 2) {
			int lift = side > 0 ? 3 : 0;
			double shift = side * 1.6;
			for (int y = side > 0 ? 2 : -5; y < height; y++) {
				for (double u = 0; u <= wide; u++) {
					for (double v = -wide; v <= wide; v++) {
						double far = Math.hypot(u, v);
						if (far > wide || side > 0 && y < 5 && random.nextInt(4) > y - 2) {
							continue;
						}
						// The cut runs right through the rooms
						boolean wall = far > wide - 1.4;
						boolean floor = Math.floorMod(y, 6) == 0;
						boolean cut = u < 1 && (wall || floor);
						if (!wall && !floor) {
							if (y % 6 == 3 && u >= 1 && u < 2 && Math.abs(v) < 1) {
								place(cos, sin, side * u + shift, y + lift, v + side * 1.8, config.light());
							}
							continue;
						}
						boolean window = wall && y % 6 > 1 && y % 6 < 5 && Math.abs(Math.atan2(v, u)) < 0.25;
						BlockState state = window ? of(Blocks.PURPLE_STAINED_GLASS) : cut ? of(Blocks.AMETHYST_BLOCK) : floor || random.nextInt(5) == 0 ? config.second() : config.main();
						place(cos, sin, side * u + shift, y + lift, v + side * 1.8, state);
					}
				}
			}
			// Battlements
			for (int n = 0; n < 7; n++) {
				double a = -Math.PI / 2 + n * Math.PI / 6;
				if (n % 2 == 0) {
					place(cos, sin, side * Math.cos(a) * (wide - 0.6) + shift, height + lift, Math.sin(a) * (wide - 0.6) + side * 1.8, config.main());
					place(cos, sin, side * Math.cos(a) * (wide - 0.6) + shift, height + lift + 1, Math.sin(a) * (wide - 0.6) + side * 1.8, config.second());
				}
			}
		}
	}

	private void place(double cos, double sin, double u, double y, double v, BlockState state) {
		put(cos * u - sin * v, y, sin * u + cos * v, state);
	}

	/** Where a star came down. The rim is thrown up, and in the middle something still glows. */
	private void crater(int radius) {
		double rim = radius;
		for (double x = -radius - 5; x <= radius + 5; x++) {
			for (double z = -radius - 5; z <= radius + 5; z++) {
				double far = Math.hypot(x, z) + Math.sin(Math.atan2(z, x) * 5) * 0.5;
				if (far > rim + 4.5) {
					continue;
				}
				int top = brush.ground(x, z) - 1;
				if (Math.abs(top) > 7) {
					continue;
				}
				// A bowl inside of the rim, a slope outside of it
				double want = far < rim ? -radius * 0.55 * (1 - far * far / (rim * rim)) + 1.6 * Math.max(0, far / rim - 0.6) * 2.5 : 1.6 * (1 - (far - rim) / 4.5);
				int goal = (int) Math.round(want);
				for (int y = Math.max(top, goal); y > Math.min(top, goal) - 2; y--) {
					BlockState ground = far < rim * 0.45 && random.nextInt(3) == 0 ? config.second() : far < rim ? config.main() : random.nextInt(4) == 0 ? config.main() : of(Blocks.TUFF);
					brush.put(x, y, z, y > goal ? of(Blocks.AIR) : ground, true);
				}
				for (int y = 1; far < rim && y < 4; y++) {
					brush.put(x, Math.max(top, goal) + y, z, of(Blocks.AIR), true);
				}
			}
		}
		double floor = -radius * 0.55;
		brush.ball(0, floor + 0.6, 0, radius > 6 ? 1.6 : 1, config.light());
		brush.put(0, floor + (radius > 6 ? 2 : 1), 0, of(Blocks.HONEYCOMB_BLOCK), true);
	}

	/** A star that got stuck. Its tail points to where it came from. */
	private void comet(int height) {
		double angle = random.nextDouble() * Math.PI * 2;
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		double core = height * 0.2 + 1;
		double mid = core * 1.1;
		brush.ball(0, mid, 0, core * 0.75, config.second());
		// Points to all sides, longer ones above
		double[][] ways = {{0, 1, 0}, {1, 0.2, 0}, {-1, 0.2, 0}, {0, 0.2, 1}, {0, 0.2, -1}, {0.7, 0.7, 0.7}, {-0.7, 0.7, 0.7}, {0.7, 0.7, -0.7}, {-0.7, 0.7, -0.7}, {0.7, -0.5, 0.7}, {-0.7, -0.5, -0.7}};
		for (double[] way : ways) {
			double long1 = core * (way[1] == 1 ? 2.4 : 1.7);
			for (double t = core * 0.5; t < long1; t += 0.5) {
				double wide = (1 - t / long1) * core * 0.6 + 0.3;
				brush.ball(way[0] * t, mid + way[1] * t, way[2] * t, wide, t > long1 * 0.75 ? config.light() : config.main());
			}
		}
		for (double t = 0; t < height * 1.3; t += 0.5) {
			double part = t / (height * 1.3);
			int pieces = 3;
			for (int n = 0; n < pieces; n++) {
				double a = n * Math.PI * 2 / pieces + t * 0.35;
				double wide = core * 0.8 * (1 - part * 0.5);
				BlockState state = part > 0.6 ? of(Blocks.LIGHT_BLUE_STAINED_GLASS) : part > 0.3 ? of(Blocks.WHITE_STAINED_GLASS) : config.main();
				if (random.nextDouble() > part * 0.7) {
					double x = cos * t * 0.75 - sin * Math.cos(a) * wide;
					double z = sin * t * 0.75 + cos * Math.cos(a) * wide;
					put(x, mid + t * 0.75 + Math.sin(a) * wide, z, state);
				}
			}
		}
	}

	private void ring(double radius, double y, double lean, double turn, BlockState state) {
		int count = (int) (radius * 9);
		for (int n = 0; n < count; n++) {
			double a = n * Math.PI * 2 / count;
			double u = Math.cos(a) * radius;
			double v = Math.sin(a) * radius;
			put(Math.cos(turn) * u - Math.sin(turn) * v * Math.cos(lean), y + v * Math.sin(lean), Math.sin(turn) * u + Math.cos(turn) * v * Math.cos(lean), state);
		}
	}

	/** Somebody built the sky here, out of gold. */
	private void orrery(int radius) {
		double y = radius + 4;
		for (int i = -4; i < 4; i++) {
			brush.ball(0, i, 0, i < 1 ? 2.4 : 1.4, i == 0 ? config.main() : config.second());
		}
		for (double t = 3; t < y; t++) {
			put(0, t, 0, config.main());
		}
		brush.ball(0, y, 0, radius * 0.24 + 0.4, config.light());
		double turn = random.nextDouble() * Math.PI;
		Block[] colors = {Blocks.ORANGE_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.RED_TERRACOTTA, Blocks.GREEN_TERRACOTTA};
		for (int n = 0; n < 3; n++) {
			double far = radius * (0.5 + n * 0.25);
			double lean = 0.25 + n * 0.35;
			double way = turn + n * 1.1;
			ring(far, y, lean, way, config.main());
			double a = random.nextDouble() * Math.PI * 2;
			double u = Math.cos(a) * far;
			double v = Math.sin(a) * far;
			double x = Math.cos(way) * u - Math.sin(way) * v * Math.cos(lean);
			double z = Math.sin(way) * u + Math.cos(way) * v * Math.cos(lean);
			double high = y + v * Math.sin(lean);
			brush.ball(x, high, z, 1 + n * 0.4, of(colors[(n + random.nextInt(2)) % colors.length]));
			if (n == 2) {
				for (double b = 0; b < Math.PI * 2; b += 0.25) {
					put(x + Math.cos(b) * 3, high, z + Math.sin(b) * 3, config.main());
				}
			}
		}
	}
}
