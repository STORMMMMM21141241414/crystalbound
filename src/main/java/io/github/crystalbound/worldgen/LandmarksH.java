package io.github.crystalbound.worldgen;

import io.github.crystalbound.worldgen.LandmarkFeature.Brush;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Landmarks of Clockwork Caves, Serpent Mangroves, Silent Deep, Worldroot and Tempest Crown. */
record LandmarksH(Brush brush, LandmarkFeature.Config config, RandomSource random) {
	private static final int CEILING = 34;

	LandmarksH(Brush brush) {
		this(brush, brush.config(), brush.random());
	}

	/** Returns whether there was room for it. */
	boolean place(int size) {
		switch (config.shape()) {
			case COG -> cog(size);
			case CLOCKWORK -> {
				return clockwork(size);
			}
			case PENDULUM -> {
				return pendulum(size);
			}
			case SERPENT -> serpent(size);
			case STILTS -> stilts(size);
			case COILED -> coiled(size);
			case CRYPT -> crypt(size);
			case MUTE_BELL -> {
				return bell(size);
			}
			case MONOLITHS -> monoliths(size);
			case WORLDROOT -> worldroot(size);
			case GIANT_LEAF -> leaf(size);
			case HOLLOW_ROOT -> hollowRoot(size);
			case BREAKER -> breaker(size);
			case WRECK -> wreck(size);
			case WATERSPOUT -> waterspout(size);
			default -> throw new IllegalStateException(config.shape() + " is not one of these");
		}
		return true;
	}

	private static BlockState of(Block block) {
		return block.defaultBlockState();
	}

	private void put(double x, double y, double z, BlockState state) {
		brush.put(x, y, z, state, false);
	}

	/** Free blocks above the origin, or zero if the ceiling is too far away to be seen. */
	private int room() {
		for (int y = 0; y <= CEILING; y++) {
			BlockPos pos = brush.origin().above(y);
			if (brush.level().getBlockState(pos).isSolidRender()) {
				return y;
			}
		}
		return 0;
	}

	/** A toothed wheel. Its flat side points along the way that {@code u} and {@code v} do not. */
	private void wheel(double cx, double cy, double cz, double[] u, double[] v, double radius, int thick, BlockState main, BlockState second, BlockState light) {
		double[] n = {u[1] * v[2] - u[2] * v[1], u[2] * v[0] - u[0] * v[2], u[0] * v[1] - u[1] * v[0]};
		int teeth = (int) Math.round(radius * 1.6);
		double reach = radius + 1.6;
		for (double a = -reach; a <= reach; a += 0.7) {
			for (double b = -reach; b <= reach; b += 0.7) {
				double far = Math.hypot(a, b);
				double turn = Math.atan2(b, a);
				boolean tooth = far > radius && far < reach && Math.cos(turn * teeth) > 0.1;
				boolean rim = far <= radius && far > radius - Math.max(1.4, radius * 0.25);
				boolean spoke = far <= radius && Math.abs(Math.sin(turn * 2)) * far < 0.9;
				boolean hub = far < radius * 0.25 + 0.5;
				if (!tooth && !rim && !spoke && !hub) {
					continue;
				}
				BlockState state = far < 0.8 ? light : hub || tooth ? second : main;
				for (double t = 0; t < thick; t += 0.7) {
					double w = t - thick / 2.0;
					put(cx + a * u[0] + b * v[0] + w * n[0], cy + a * u[1] + b * v[1] + w * n[1], cz + a * u[2] + b * v[2] + w * n[2], state);
				}
			}
		}
	}

	// ---- Clockwork Caves ----

	/** A wheel out of a clock that nobody could lift. Half of it is stuck in the floor. */
	private void cog(int radius) {
		double way = random.nextDouble() * Math.PI;
		double lean = (random.nextDouble() - 0.5) * 0.7;
		double[] u = {Math.cos(way), 0, Math.sin(way)};
		double[] v = {-Math.sin(way) * Math.sin(lean), Math.cos(lean), Math.cos(way) * Math.sin(lean)};
		wheel(0, radius * (random.nextDouble() * 0.5), 0, u, v, radius, 2, config.main(), config.second(), config.light());
	}

	/** The works of a clock between floor and ceiling: a shaft, and wheels that lie on it. */
	private boolean clockwork(int most) {
		int room = room();
		if (room < 6 || room > most + 8) {
			return false;
		}
		for (int y = -1; y <= room; y++) {
			put(0, y, 0, config.second());
			if (y % 3 == 0) {
				for (int n = 0; n < 4; n++) {
					put(n % 2 * (n - 2), y, (n + 1) % 2 * (n - 1), config.main());
				}
			}
		}
		double[] u = {1, 0, 0};
		double[] v = {0, 0, 1};
		for (int y = 2, n = 0; y < room - 1; y += 3 + random.nextInt(2), n++) {
			double radius = 2.5 + random.nextInt(4);
			double side = n % 2 == 0 ? 0 : radius + 2;
			double turn = random.nextDouble() * Math.PI * 2;
			wheel(Math.cos(turn) * side, y, Math.sin(turn) * side, u, v, radius, 1, n % 3 == 1 ? of(Blocks.WAXED_OXIDIZED_CUT_COPPER) : config.main(), config.second(), config.light());
		}
		return true;
	}

	/** It hangs from the ceiling and stopped at some time. */
	private boolean pendulum(int most) {
		int room = room();
		if (room < 8 || room > most + 10) {
			return false;
		}
		double angle = random.nextDouble() * Math.PI;
		double swing = (random.nextDouble() - 0.5) * 0.9;
		double length = room - 3;
		for (double t = -1; t < length; t += 0.5) {
			double aside = Math.sin(swing) * t;
			put(Math.cos(angle) * aside, room - Math.cos(swing) * t, Math.sin(angle) * aside, config.second());
		}
		double aside = Math.sin(swing) * length;
		double[] u = {Math.cos(angle), 0, Math.sin(angle)};
		double[] v = {0, 1, 0};
		double y = Math.max(3, room - Math.cos(swing) * length);
		for (double a = -3; a <= 3; a += 0.7) {
			for (double b = -3; b <= 3; b += 0.7) {
				double far = Math.hypot(a, b);
				if (far <= 3) {
					for (int t = -1; t <= (far < 2.2 ? 1 : 0); t++) {
						put(Math.cos(angle) * (aside + a) - Math.sin(angle) * t, y + b, Math.sin(angle) * (aside + a) + Math.cos(angle) * t, far < 1 ? config.light() : config.main());
					}
				}
			}
		}
		wheel(0, room - 1, 0, u, v, 2.5, 1, config.main(), config.second(), config.light());
		return true;
	}

	// ---- Serpent Mangroves ----

	private void scale(double x, double y, double z, double radius, double along) {
		boolean band = Math.floorMod((int) (along * 1.3), 5) == 0;
		for (double i = -Math.ceil(radius); i <= radius; i++) {
			for (double j = -Math.ceil(radius); j <= radius; j++) {
				for (double k = -Math.ceil(radius); k <= radius; k++) {
					double far = i * i + j * j + k * k;
					if (far <= radius * radius + 0.3) {
						BlockState state = j < -radius * 0.4 ? of(Blocks.MUDDY_MANGROVE_ROOTS) : band ? config.second() : random.nextInt(9) == 0 ? of(Blocks.MOSSY_COBBLESTONE) : config.main();
						put(x + i, y + j, z + k, state);
					}
				}
			}
		}
	}

	private void snakeHead(double x, double y, double z, double way, double size) {
		double cos = Math.cos(way);
		double sin = Math.sin(way);
		for (double t = -1; t < size * 1.7; t += 0.6) {
			double wide = size * (t < size * 0.6 ? 0.95 : 0.95 - (t - size * 0.6) / size * 0.45);
			for (double w = -wide; w <= wide; w += 0.7) {
				for (double h = -size * 0.55; h <= size * 0.6; h += 0.7) {
					if (Math.pow(w / wide, 2) + Math.pow(h / (size * 0.65), 2) > 1.1) {
						continue;
					}
					// The mouth is open and red
					boolean mouth = t > size * 0.4 && h < 0 && h > -size * 0.35 && Math.abs(w) < wide - 0.6;
					put(x + cos * t - sin * w, y + h, z + sin * t + cos * w, mouth ? of(Blocks.RED_TERRACOTTA) : config.main());
				}
			}
		}
		for (int s = -1; s <= 1; s += 2) {
			double w = s * size * 0.8;
			brush.put(x + cos * size * 0.5 - sin * w, y + size * 0.4, z + sin * size * 0.5 + cos * w, config.light(), true);
			for (int n = 0; n < Math.max(2, size * 0.7); n++) {
				put(x + cos * size * 1.5 - sin * s * size * 0.35, y - n, z + sin * size * 1.5 + cos * s * size * 0.35, of(Blocks.BONE_BLOCK));
			}
		}
	}

	/** A snake of stone that dives in and out of the mud. One could think it moved. */
	private void serpent(int length) {
		double way = random.nextDouble() * Math.PI * 2;
		double wind = random.nextDouble() * Math.PI * 2;
		double half = Math.min(length, 13);
		double high = 3 + length * 0.25;
		double x = 0;
		double z = 0;
		for (double t = -half; t <= half; t += 0.6) {
			double aside = Math.sin(t * 0.38 + wind) * 3.2;
			x = Math.cos(way) * t - Math.sin(way) * aside;
			z = Math.sin(way) * t + Math.cos(way) * aside;
			double part = (t + half) / (2 * half);
			double y = Math.sin(part * Math.PI * 2.5) * high * (0.6 + part * 0.4);
			scale(x, y, z, 1 + part * 1.3, t + half);
		}
		snakeHead(x, high, z, way + Math.cos(half * 0.38 + wind) * 0.6, 3.2);
	}

	/** A mangrove that stands on snakes. */
	private void stilts(int height) {
		double foot = height * 0.45;
		int legs = 5 + random.nextInt(3);
		for (int n = 0; n < legs; n++) {
			double way = n * Math.PI * 2 / legs + random.nextDouble() * 0.5;
			double far = 5 + random.nextDouble() * 4;
			for (double t = 0; t <= 1; t += 0.04) {
				double out = far * Math.pow(t, 0.7);
				double x = Math.cos(way + t * 0.5) * out;
				double z = Math.sin(way + t * 0.5) * out;
				double y = foot * Math.sqrt(Math.max(0, 1 - t * t)) - (t > 0.95 ? 2 : 0);
				double wide = 0.7 + t * 0.4;
				brush.ball(x, y, z, wide, Math.floorMod((int) (t * 20), 4) == 0 ? config.second() : of(n % 2 == 0 ? Blocks.MOSSY_COBBLESTONE : Blocks.MANGROVE_ROOTS));
			}
		}
		for (double y = foot - 1; y <= height; y += 0.6) {
			brush.ball(Math.sin(y * 0.4) * 0.7, y, Math.cos(y * 0.4) * 0.7, 1.4, of(Blocks.MANGROVE_WOOD));
		}
		BlockState leaves = of(Blocks.MANGROVE_LEAVES).setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true);
		for (int n = 0; n < 6; n++) {
			double way = n * Math.PI / 3 + random.nextDouble();
			double out = n == 0 ? 0 : 3 + random.nextDouble() * 3;
			double x = Math.cos(way) * out;
			double z = Math.sin(way) * out;
			double y = height + random.nextInt(4) - 1;
			for (double i = -4; i <= 4; i++) {
				for (double k = -4; k <= 4; k++) {
					for (int j = -1; j <= 2; j++) {
						if (i * i + k * k + j * j * 5 < 15 - random.nextInt(4)) {
							put(x + i, y + j, z + k, leaves);
						}
					}
				}
			}
			// What hangs down has eyes
			int drop = 2 + random.nextInt((int) Math.max(2, height * 0.35));
			for (int j = 0; j < drop; j++) {
				put(x + Math.sin(j * 0.8), y - 2 - j, z, config.main());
			}
			put(x + Math.sin(drop * 0.8), y - 2 - drop, z, config.light());
		}
	}

	/** A broken pillar, and what holds it together. */
	private void coiled(int height) {
		for (int y = -3; y <= height; y++) {
			for (int x = -2; x <= 2; x++) {
				for (int z = -2; z <= 2; z++) {
					if (Math.abs(x) + Math.abs(z) < 4 && y < height - random.nextInt(3)) {
						put(x, y, z, y % 6 == 0 ? of(Blocks.CHISELED_STONE_BRICKS) : of(random.nextInt(3) == 0 ? Blocks.MOSSY_STONE_BRICKS : Blocks.STONE_BRICKS));
					}
				}
			}
		}
		double phase = random.nextDouble() * Math.PI * 2;
		double way = phase;
		for (double t = 0; t <= 1; t += 0.008) {
			way = phase + t * height * 0.45;
			double wide = 4.6 - t * 0.6;
			scale(Math.cos(way) * wide, t * (height + 1), Math.sin(way) * wide, 0.8 + t * 0.7, t * 60);
		}
		snakeHead(Math.cos(way) * 3.4, height + 2, Math.sin(way) * 3.4, way + Math.PI / 2, 2.6);
	}

	// ---- Silent Deep ----

	/** A house for somebody who wanted no noise. */
	private void crypt(int size) {
		int half = size / 2 + 1;
		int high = size;
		int turn = random.nextInt(4);
		for (int x = -half - 1; x <= half + 1; x++) {
			for (int z = -half - 1; z <= half + 1; z++) {
				int ahead = turn == 0 ? x : turn == 1 ? -x : turn == 2 ? z : -z;
				int aside = Math.abs(turn < 2 ? z : x);
				boolean base = Math.abs(x) > half || Math.abs(z) > half;
				for (int y = -3; y < 1; y++) {
					put(x, y, z, config.second());
				}
				for (int y = 1; y < high && !base; y++) {
					boolean corner = Math.abs(x) == half && Math.abs(z) == half;
					boolean wall = Math.abs(x) == half || Math.abs(z) == half;
					boolean lid = ahead == half && aside <= 1 && y < high - 2;
					if (corner || wall) {
						put(x, y, z, corner ? config.second() : lid ? aside == 0 && y == 2 ? config.light() : of(Blocks.CHISELED_DEEPSLATE) : config.main());
					}
				}
				int roof = Math.max(Math.abs(x), Math.abs(z));
				put(x, high + (half + 1 - roof) / 2.0, z, roof % 2 == 0 ? config.main() : config.second());
			}
		}
		for (int y = 0; y < 4; y++) {
			put(0, high + (half + 1) / 2.0 + y, 0, config.second());
		}
		put(1, high + (half + 1) / 2.0 + 2, 0, config.second());
		put(-1, high + (half + 1) / 2.0 + 2, 0, config.second());
	}

	/** A bell without a clapper, as big as a house. */
	private boolean bell(int radius) {
		int room = room();
		if (room < radius * 2 + 4) {
			return false;
		}
		int top = Math.min(room, radius * 2 + 4 + random.nextInt(4));
		for (int y = top; y <= room + 1; y++) {
			put(y % 2 == 0 ? 0.6 : -0.6, y, 0, of(Blocks.POLISHED_DEEPSLATE));
			put(0, y, 0, of(Blocks.POLISHED_DEEPSLATE));
		}
		for (int d = 0; d <= radius * 2; d++) {
			double part = d / (radius * 2.0);
			double wide = part < 0.3 ? radius * Math.sqrt(part / 0.3) * 0.7 : radius * (0.7 + Math.pow((part - 0.3) / 0.7, 3) * 0.35);
			for (double x = -Math.ceil(wide); x <= wide; x++) {
				for (double z = -Math.ceil(wide); z <= wide; z++) {
					double far = Math.hypot(x, z);
					if (far > wide + 0.2 || far < wide - 1.3 && d > 1) {
						continue;
					}
					boolean band = d == radius || d == radius * 2 - 1;
					put(x, top - d, z, band ? config.second() : config.main());
				}
			}
		}
		// Where it should hit something there is only a light.
		brush.ball(0, top - radius, 0, 1, config.light());
		return true;
	}

	/** Stones that lean towards each other as if they listened. */
	private void monoliths(int height) {
		int count = 4 + random.nextInt(4);
		for (int n = 0; n < count; n++) {
			double way = n * Math.PI * 2 / count;
			double far = 5 + random.nextInt(3);
			double cx = Math.cos(way) * far;
			double cz = Math.sin(way) * far;
			int high = height - random.nextInt(4);
			for (int y = -4; y < high; y++) {
				double lean = Math.max(0, y) * 0.2;
				for (double a = -1.5; a <= 1.5; a += 0.7) {
					for (double b = -0.7; b <= 0.7; b += 0.7) {
						if (y == high - 1 && Math.abs(a) > 1) {
							continue;
						}
						double x = cx - Math.cos(way) * (lean + b) - Math.sin(way) * a;
						double z = cz - Math.sin(way) * (lean + b) + Math.cos(way) * a;
						boolean rune = b > 0.3 && Math.abs(a) < 0.5 && y > 1 && y % 3 == 0;
						put(x, y, z, rune ? config.light() : random.nextInt(5) == 0 ? config.second() : config.main());
					}
				}
			}
		}
	}

	// ---- Worldroot ----

	/** One piece of the roots of the world. It comes out of the ground and goes back in, higher than any tree. */
	private void worldroot(int height) {
		double way = random.nextDouble() * Math.PI * 2;
		double cos = Math.cos(way);
		double sin = Math.sin(way);
		double wind = random.nextDouble() * Math.PI * 2;
		for (double t = -1; t <= 1; t += 0.03) {
			double along = t * 12;
			double aside = Math.sin(t * 2.4 + wind) * 3;
			double x = cos * along - sin * aside;
			double z = sin * along + cos * aside;
			double y = height * (1 - t * t) - 3;
			double wide = 2.4 + (1 - Math.abs(t)) * 0.4 + Math.pow(Math.abs(t), 4) * 1.6;
			for (double i = -Math.ceil(wide); i <= wide; i++) {
				for (double j = -Math.ceil(wide); j <= wide; j++) {
					for (double k = -Math.ceil(wide); k <= wide; k++) {
						double far = Math.sqrt(i * i + j * j + k * k);
						if (far > wide + 0.2 || far < wide - 1.7) {
							continue;
						}
						// Bark runs along, gold sap shows where it is torn
						double turn = Math.atan2(j, -sin * i + cos * k);
						boolean crack = Math.abs(Math.sin(turn * 1.5 + t * 5 + wind)) < 0.12;
						BlockState state = j > wide * 0.55 ? of(Blocks.MOSS_BLOCK) : crack ? config.light() : Math.sin(turn * 5) > 0.5 ? config.second() : config.main();
						put(x + i, y + j, z + k, state);
					}
				}
			}
			if (random.nextInt(4) == 0) {
				int long1 = 2 + random.nextInt(Math.max(3, height / 2));
				for (int d = 0; d < long1; d++) {
					put(x, y - wide - d, z, d == long1 - 1 && long1 > 4 ? config.light() : of(Blocks.OAK_FENCE));
				}
			}
		}
	}

	/** A leaf of the tree of the world came down. A family could live below it. */
	private void leaf(int length) {
		double way = random.nextDouble() * Math.PI * 2;
		double cos = Math.cos(way);
		double sin = Math.sin(way);
		BlockState blade = of(new Block[] {Blocks.ORANGE_CONCRETE, Blocks.RED_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE}[random.nextInt(4)]);
		for (double t = 0; t <= 1; t += 0.03) {
			double wide = length * 0.42 * Math.sin(Math.PI * Math.pow(t, 0.75));
			for (double w = -wide; w <= wide; w += 0.6) {
				double along = (t - 0.5) * length * 1.5;
				double x = cos * along - sin * w;
				double z = sin * along + cos * w;
				double y = 1 + Math.sin(t * Math.PI) * length * 0.3 + Math.pow(Math.abs(w) / (length * 0.42), 2) * 4;
				boolean vein = Math.abs(w) < 0.7 || Math.floorMod((int) (along - Math.abs(w) * 0.8), 5) == 0;
				put(x, y, z, vein ? config.second() : blade);
				if (Math.abs(w) < 0.7 && (int) (t * 33) % 8 == 4) {
					put(x, y - 1, z, config.light());
				}
			}
		}
	}

	/** The end of a root, hollow, with a door and lights inside. */
	private void hollowRoot(int height) {
		double phase = random.nextDouble() * Math.PI * 2;
		double wide = 3.4 + height / 12.0;
		double door = random.nextInt(4) * Math.PI / 2;
		for (int y = -4; y <= height; y++) {
			double part = Math.max(0, (double) y / height);
			double radius = y < 0 ? wide + 0.6 : wide * (1 - part * 0.75);
			double x = Math.sin(part * 2.6) * 3 * Math.cos(phase);
			double z = Math.sin(part * 2.6) * 3 * Math.sin(phase);
			for (double i = -Math.ceil(radius); i <= radius; i++) {
				for (double k = -Math.ceil(radius); k <= radius; k++) {
					double far = Math.hypot(i, k);
					double turn = Math.atan2(k, i);
					boolean open = y > 0 && y < 4 && Math.cos(turn - door) > 0.93;
					if (far > radius || y > 0 && y < height - 3 && far < radius - 1.4 || open) {
						continue;
					}
					boolean window = y > 5 && y % 6 == 0 && Math.cos((turn - door) * 3) > 0.9;
					put(x + i, y, z + k, window ? config.light() : Math.sin(turn * 7 + y * 0.35) > 0.4 ? config.second() : config.main());
				}
			}
		}
		put(0, 4, 0, config.light());
		int roots = 6;
		for (int n = 0; n < roots; n++) {
			double way = door + (n + 0.5) * Math.PI * 2 / roots;
			for (double t = 0; t < 7; t += 0.6) {
				double x = Math.cos(way + t * 0.06) * (wide + t);
				double z = Math.sin(way + t * 0.06) * (wide + t);
				brush.ball(x, Math.max(brush.ground(x, z), 3 - t * 0.7) - 0.4, z, 1.1 - t * 0.08, config.main());
			}
		}
		for (int n = 0; n < 3; n++) {
			double way = n * 2.1 + phase;
			brush.ball(Math.sin(2.6) * 3 * Math.cos(phase) + Math.cos(way) * 1.6, height + 1, Math.sin(2.6) * 3 * Math.sin(phase) + Math.sin(way) * 1.6, 1.8, of(Blocks.MOSS_BLOCK));
		}
	}

	// ---- Tempest Crown ----

	private int surface() {
		return brush.level().getSeaLevel() - brush.origin().getY();
	}

	/** A wave that never comes down. */
	private void breaker(int height) {
		int sea = surface();
		if (sea < 2 || sea > 45) {
			return;
		}
		double way = random.nextDouble() * Math.PI * 2;
		double cos = Math.cos(way);
		double sin = Math.sin(way);
		for (double w = -14; w <= 14; w += 0.7) {
			double high = height * (1 - Math.pow(Math.abs(w) / 16, 2.4));
			double bend = Math.pow(w / 9, 2);
			// Up the back, over the top and down again in front
			for (double t = 0; t <= 1; t += 0.025) {
				double along = t < 0.45 ? -high * 0.25 + t * high * 0.25 : -high * 0.14 + (1 - Math.cos((t - 0.45) / 0.55 * Math.PI * 0.8)) * high * 0.3;
				double y = t < 0.45 ? t / 0.45 * high * 0.72 : high * 0.72 + Math.sin((t - 0.45) / 0.55 * Math.PI) * high * 0.28;
				double thick = 2.6 - t * 1.6;
				for (double d = 0; d < thick; d += 0.7) {
					double x = cos * (along - d + bend) - sin * w;
					double z = sin * (along - d + bend) + cos * w;
					BlockState state = t > 0.86 || random.nextInt(14) == 0 ? of(Blocks.WHITE_STAINED_GLASS) : d > thick - 1 || Math.floorMod((int) (y + w * 0.4), 5) == 0 ? config.second() : config.main();
					put(x, sea - 2 + y, z, state);
				}
			}
			if (Math.floorMod((int) (w * 10), 37) == 0) {
				put(cos * bend - sin * w, sea + high * 0.5, sin * bend + cos * w, config.light());
			}
			for (int y = brush.ground(-sin * w, cos * w); y < sea - 1; y++) {
				put(cos * (bend - high * 0.25) - sin * w, y, sin * (bend - high * 0.25) + cos * w, config.second());
			}
		}
	}

	/** A ship on its way down for a hundred years. */
	private void wreck(int length) {
		int sea = surface();
		if (sea < 2 || sea > 45) {
			return;
		}
		double way = random.nextDouble() * Math.PI * 2;
		double cos = Math.cos(way);
		double sin = Math.sin(way);
		double tilt = 0.55 + random.nextDouble() * 0.3;
		double half = Math.min(13, length * 0.6);
		for (double t = -half; t <= half; t += 0.6) {
			double part = (t + half) / (2 * half);
			double wide = 3.8 * Math.sqrt(Math.max(0.05, 1 - Math.pow(Math.max(0, part - 0.35) / 0.68, 2)));
			for (double w = -wide; w <= wide; w += 0.6) {
				double keel = -3.4 * Math.sqrt(Math.max(0, 1 - Math.pow(w / (wide + 0.3), 2)));
				for (double h = keel; h <= 1.6; h += 0.6) {
					boolean hull = h < keel + 1 || Math.abs(w) > wide - 0.8;
					boolean deck = Math.abs(h) < 0.31;
					if (!hull && !deck || h > 0.5 && Math.abs(w) < wide - 0.8 || random.nextInt(11) == 0) {
						continue;
					}
					double along = Math.cos(tilt) * t - Math.sin(tilt) * h;
					double y = Math.sin(tilt) * t + Math.cos(tilt) * h;
					put(cos * along - sin * w, sea + 1 + y, sin * along + cos * w, deck ? config.second() : config.main());
				}
			}
		}
		for (int m = 0; m < 2; m++) {
			double foot = m == 0 ? 1 : half * 0.65;
			double long1 = m == 0 ? 13 : 9;
			for (double h = 0; h < long1; h += 0.6) {
				double along = Math.cos(tilt) * foot - Math.sin(tilt) * h;
				double y = Math.sin(tilt) * foot + Math.cos(tilt) * h;
				put(cos * along, sea + 1 + y, sin * along, config.second());
				double bar = (h > long1 * 0.45 && h < long1 * 0.85) ? 3.6 : 0;
				for (double w = -bar; w < bar; w += 0.7) {
					if (random.nextInt(5) > 0) {
						put(cos * (along + 1) - sin * w, sea + 1 + y, sin * (along + 1) + cos * w, of(random.nextInt(4) == 0 ? Blocks.LIGHT_GRAY_WOOL : Blocks.WHITE_WOOL));
					}
				}
			}
			double along = Math.cos(tilt) * foot - Math.sin(tilt) * long1;
			put(cos * along, sea + 2 + Math.sin(tilt) * foot + Math.cos(tilt) * long1, sin * along, config.light());
		}
	}

	/** Where the storm drinks. */
	private void waterspout(int height) {
		int sea = surface();
		if (sea < 2 || sea > 45) {
			return;
		}
		double phase = random.nextDouble() * Math.PI * 2;
		for (double y = -Math.min(sea, 8); y <= height; y += 0.3) {
			double part = Math.max(0, y / height);
			double wide = 1.6 + Math.pow(part, 1.8) * 7 + (y < 2 ? (2 - y) * 0.35 : 0);
			double cx = Math.sin(part * 4 + phase) * 2.2 * (1 - part * 0.4);
			double cz = Math.cos(part * 3 + phase) * 2.2 * (1 - part * 0.4);
			for (int n = 0; n < 5; n++) {
				double turn = phase + y * 0.55 + n * Math.PI * 2 / 5;
				for (double d = 0; d < 0.75; d += 0.15) {
					double x = cx + Math.cos(turn + d) * wide;
					double z = cz + Math.sin(turn + d) * wide;
					put(x, sea + y, z, n == 0 ? of(Blocks.WHITE_STAINED_GLASS) : n % 2 == 0 ? config.second() : config.main());
				}
			}
			if (random.nextInt(7) == 0) {
				put(cx, sea + y, cz, config.light());
			}
		}
		// A flash that goes right through the middle
		double x = 0;
		for (int y = (int) (height * 0.2); y < height + 3; y++) {
			x += random.nextInt(3) - 1;
			put(Math.clamp(x, -2, 2), sea + y, 0, of(Blocks.YELLOW_STAINED_GLASS));
		}
	}
}
