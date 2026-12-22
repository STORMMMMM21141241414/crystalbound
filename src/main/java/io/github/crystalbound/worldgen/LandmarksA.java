package io.github.crystalbound.worldgen;

import io.github.crystalbound.worldgen.LandmarkFeature.Brush;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Landmarks of Kiln Barrens, Mirage Sea, Kite Highlands and Rootlight Caverns. */
final class LandmarksA {
	/** How high a cave is searched for its ceiling. */
	private static final int CEILING = 26;

	private LandmarksA() {
	}

	/** Returns whether there was room. */
	static boolean place(Brush brush, int size) {
		switch (brush.config().shape()) {
			case KILN -> kiln(brush, size);
			case URN -> urn(brush, size);
			case WAVE -> wave(brush, size);
			case SHIP -> ship(brush, size);
			case KITE -> kite(brush, size);
			case PINWHEEL -> pinwheel(brush, size);
			case VEIN -> vein(brush, size);
			case ROOT_PILLAR -> {
				return rootPillar(brush, size);
			}
			case BULB -> {
				return bulb(brush, size);
			}
			default -> throw new IllegalArgumentException(brush.config().shape().name());
		}
		return true;
	}

	/** A round kiln that still glows, with a mouth, a ring of holes and a chimney that smokes. */
	private static void kiln(Brush brush, int radius) {
		var config = brush.config();
		int turn = brush.random().nextInt(4);
		double high = radius * 1.35;
		for (int x = -radius; x <= radius; x++) {
			for (int z = -radius; z <= radius; z++) {
				double flat = Math.hypot(x, z);
				if (flat > radius + 0.3) {
					continue;
				}
				for (int y = -5; y < 0; y++) {
					brush.put(x, y, z, config.second(), false);
				}
				// Seen from the mouth
				int ahead = turn == 0 ? x : turn == 1 ? -x : turn == 2 ? z : -z;
				int aside = Math.abs(turn < 2 ? z : x);
				for (int y = 0; y <= high; y++) {
					double far = Math.sqrt(flat * flat + Math.pow(y / 1.35, 2));
					if (far > radius + 0.3) {
						continue;
					}
					boolean mouth = ahead > 0 && aside <= radius / 3 && y < radius * 0.7 - Math.max(0, aside - 1);
					boolean frame = ahead > 0 && aside <= radius / 3 + 1 && y < radius * 0.7 + 1;
					if (far > radius - 1.5 && !mouth) {
						boolean hole = y == Math.round(radius * 0.8) && Math.floorMod(Math.round(Math.atan2(z, x) * 12 / Math.PI), 4) == 0;
						brush.put(x, y, z, hole ? config.light() : frame || y % 4 == 3 ? config.second() : config.main(), true);
					} else {
						brush.put(x, y, z, y == 0 ? flat < radius - 2.5 ? brush.random().nextInt(3) == 0 ? config.light() : Blocks.MAGMA_BLOCK.defaultBlockState() : config.second()
								: Blocks.AIR.defaultBlockState(), true);
					}
				}
			}
		}
		int top = (int) high + radius / 2 + 1;
		for (int y = (int) high - 1; y <= top; y++) {
			for (int x = -2; x <= 2; x++) {
				for (int z = -2; z <= 2; z++) {
					double wide = y == top ? 2.3 : 1.6;
					if (Math.hypot(x, z) <= wide && (x != 0 || z != 0)) {
						brush.put(x, y, z, y == top ? config.second() : config.main(), true);
					}
				}
			}
		}
		brush.put(0, top - 1, 0, config.second(), true);
		brush.put(0, top, 0, Blocks.CAMPFIRE.defaultBlockState(), true);
	}

	/** A painted vase as high as a house, sunken a little, with a piece broken out of it. */
	private static void urn(Brush brush, int height) {
		var config = brush.config();
		double broken = brush.random().nextDouble() * Math.PI * 2;
		double belly = height * 0.42;
		for (int y = -2; y <= height; y++) {
			double t = Math.clamp((double) y / height, 0, 1);
			double radius = t < 0.72 ? belly * (0.5 + 0.5 * Math.sin(Math.PI * Math.min(1, t / 0.72 * 0.85 + 0.12))) * (t > 0.6 ? 1 - (t - 0.6) * 1.9 : 1) : t < 0.88 ? belly * 0.52 : belly * 0.78;
			for (int x = (int) -belly - 1; x <= belly + 1; x++) {
				for (int z = (int) -belly - 1; z <= belly + 1; z++) {
					double flat = Math.hypot(x, z);
					if (flat > radius + 0.2 || flat < radius - 1.3 && y > 0) {
						continue;
					}
					double angle = Math.atan2(z, x);
					double off = Math.abs(Math.IEEEremainder(angle - broken, Math.PI * 2));
					if (t > 0.45 + off * 0.7) {
						continue;
					}
					int along = (int) Math.floor((angle + Math.PI) * belly);
					BlockState state = y == (int) (height * 0.2) || y == (int) (height * 0.62) ? config.second()
							: y > height * 0.32 && y < height * 0.5 && Math.floorMod(along + y - (int) (height * 0.32), 5) < 2 ? config.light() : config.main();
					brush.put(x, y, z, state, true);
				}
			}
		}
		// The pieces lie around
		for (int n = 0; n < 5; n++) {
			double way = broken + (brush.random().nextDouble() - 0.5) * 1.6;
			double far = belly + 2 + brush.random().nextInt(5);
			double x = Math.cos(way) * far;
			double z = Math.sin(way) * far;
			brush.ball(x, brush.ground(x, z), z, 0.8, n % 2 == 0 ? config.main() : config.second());
		}
	}

	/** A dune that has the shape of a breaking wave. */
	private static void wave(Brush brush, int height) {
		var config = brush.config();
		double angle = brush.random().nextDouble() * Math.PI * 2;
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		for (double s = -15; s <= 15; s += 0.7) {
			double high = height * (1 - s * s / 270) + Math.sin(s * 0.5) * 0.6;
			double shift = Math.sin(s * 0.22) * 2;
			for (double y = -3; y <= high; y += 0.7) {
				double t = Math.max(0, y) / high;
				double back = 11 * Math.pow(t, 0.6) - 11;
				double front = 2.2 - 3.4 * Math.sin(Math.PI * Math.min(1, t * 1.15)) + 6 * Math.pow(t, 5);
				for (double u = back; u <= front; u += 0.7) {
					boolean crest = t > 0.9 || t > 0.72 && u > front - 1;
					put(brush, cos, sin, u + shift, y, s, crest ? config.light() : Math.floorMod((int) Math.floor(y + u * 0.35), 4) == 0 ? config.second() : config.main());
				}
			}
			// The lip hangs over
			for (double y = 0; y < height * 0.22; y += 0.7) {
				put(brush, cos, sin, 8.4 + shift + y * 0.15, high - y, s, config.light());
				put(brush, cos, sin, 7.7 + shift, high - y * 0.6, s, config.light());
			}
		}
	}

	private static void put(Brush brush, double cos, double sin, double across, double y, double along, BlockState state) {
		brush.put(cos * across - sin * along, y, sin * across + cos * along, state, false);
	}

	/** A ship of glass that has run aground: it leans and its bow points up. */
	private static void ship(Brush brush, int half) {
		var config = brush.config();
		double angle = brush.random().nextDouble() * Math.PI * 2;
		double cos = Math.cos(angle);
		double sin = Math.sin(angle);
		double pitch = 0.22;
		double roll = brush.random().nextBoolean() ? 0.24 : -0.24;
		for (double s = -half; s <= half; s += 0.6) {
			double wide = 4.8 * (1 - Math.pow(Math.abs(s) / half, 2.4)) + 0.4;
			for (double y = 0; y <= 6 + (Math.abs(s) > half - 4 ? 1.6 : 0); y += 0.6) {
				double out = wide * Math.pow(Math.min(1, (y + 0.4) / 5), 0.55);
				boolean rib = Math.floorMod((int) Math.floor(s), 5) == 0 || y > 5.4;
				for (double u = -out; u <= out; u += 0.6) {
					boolean deck = y > 4.2 && y < 4.9;
					if (Math.abs(u) > out - 0.9 || y < 0.6 || deck) {
						put(brush, cos, sin, u + y * roll, y - 1.5 + s * pitch - u * roll, s, rib ? config.second() : config.main());
					}
				}
			}
		}
		for (int mast = -1; mast <= 1; mast += 2) {
			double s = mast * half * 0.38;
			double top = 17 + mast * 2;
			for (double y = 1; y <= top; y += 0.6) {
				put(brush, cos, sin, y * roll, y - 1.5 + s * pitch, s - y * pitch, Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState());
			}
			for (int sail = 0; sail < 2; sail++) {
				double from = sail == 0 ? 7 : 13;
				double width = sail == 0 ? 5 : 3.4;
				for (double y = from; y < from + 4.6 && y < top; y += 0.6) {
					double bulge = 1.6 * Math.sin((y - from) / 4.6 * Math.PI);
					for (double u = -width; u <= width; u += 0.6) {
						// One of the sails is torn
						if (mast < 0 && sail == 1 && u > 0.6 + (y - from) * 0.4) {
							continue;
						}
						put(brush, cos, sin, u + y * roll, y - 1.5 + s * pitch - u * roll, s - y * pitch + 0.8 + bulge, config.second());
					}
				}
			}
			put(brush, cos, sin, (top + 1) * roll, top - 0.5 + s * pitch, s - top * pitch, config.light());
		}
		for (int n = -2; n <= 2; n++) {
			put(brush, cos, sin, 2 * roll, 0.5 + n * 4 * pitch, n * 4, config.light());
		}
	}

	/** A rock that floats high over the ground like a kite. Its line has bows. */
	private static void kite(Brush brush, int height) {
		var config = brush.config();
		double angle = brush.random().nextDouble() * Math.PI * 2;
		int rocks = brush.random().nextInt(3) == 0 ? 2 : 1;
		BlockState[] bows = {Blocks.RED_WOOL.defaultBlockState(), Blocks.LIGHT_BLUE_WOOL.defaultBlockState(), Blocks.YELLOW_WOOL.defaultBlockState()};
		brush.ball(0, 0, 0, 1, config.main());
		for (int n = 0; n < rocks; n++) {
			double way = angle + n * 2.2;
			double high = height * (1 - n * 0.3);
			double radius = 3.4 + brush.random().nextDouble() * 2.2 - n;
			double far = 9;
			// The line sags a little.
			for (int y = 1; y < high; y++) {
				double t = y / high;
				double out = far * Math.pow(t, 1.5);
				double x = Math.cos(way) * out;
				double z = Math.sin(way) * out;
				brush.put(x, y, z, config.light(), false);
				if (y % 5 == 3) {
					BlockState bow = bows[y / 5 % 3];
					brush.put(x - Math.sin(way), y, z + Math.cos(way), bow, false);
					brush.put(x + Math.sin(way), y, z - Math.cos(way), bow, false);
				}
			}
			double mx = Math.cos(way) * far;
			double mz = Math.sin(way) * far;
			for (double x = -radius - 1; x <= radius + 1; x++) {
				for (double z = -radius - 1; z <= radius + 1; z++) {
					double flat = Math.hypot(x, z);
					double edge = radius + Math.sin(Math.atan2(z, x) * 3 + way) * 0.8;
					if (flat > edge) {
						continue;
					}
					int deep = (int) Math.round((1 - flat / edge) * radius * 1.5 + brush.random().nextInt(2));
					for (int y = -deep; y <= 1; y++) {
						brush.put(mx + x, high + 2 + y, mz + z, y == 1 ? config.second() : y == 0 ? Blocks.DIRT.defaultBlockState()
								: brush.random().nextInt(6) == 0 ? Blocks.MOSSY_COBBLESTONE.defaultBlockState() : config.main(), false);
					}
				}
			}
			// A bush so that the wind has something to play with
			brush.ball(mx + 1, high + 5, mz, 1.2, Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
			brush.put(mx + 1, high + 4, mz, Blocks.OAK_LOG.defaultBlockState(), true);
		}
	}

	/** A pinwheel on a pole, a child of giants has left it. */
	private static void pinwheel(Brush brush, int height) {
		var config = brush.config();
		boolean along = brush.random().nextBoolean();
		double radius = height * 0.52;
		for (int y = -3; y <= height; y++) {
			brush.put(0, y, 0, Blocks.STRIPPED_BIRCH_WOOD.defaultBlockState(), true);
		}
		for (double a = -radius; a <= radius; a++) {
			for (double b = -radius; b <= radius; b++) {
				double far = Math.hypot(a, b);
				double angle = (Math.atan2(b, a) + Math.PI * 2.1) % (Math.PI * 2);
				double turn = angle % (Math.PI / 2) / (Math.PI / 2);
				int blade = (int) (angle / (Math.PI / 2));
				if (far < 1.5 || turn > 0.72 || far > radius * (1 - turn * 0.55)) {
					continue;
				}
				BlockState state = blade % 2 == 0 ? config.main() : config.second();
				// The corner of the paper is folded forward to the middle.
				boolean folded = turn > 0.36;
				brush.put(along ? a : 1, height + b, along ? 1 : a, state, false);
				if (folded) {
					brush.put(along ? a : 2, height + b, along ? 2 : a, blade % 2 == 0 ? Blocks.PINK_WOOL.defaultBlockState() : Blocks.LIGHT_BLUE_WOOL.defaultBlockState(), false);
				}
			}
		}
		for (int out = 0; out <= 3; out++) {
			brush.put(along ? 0 : out, height, along ? out : 0, config.light(), true);
		}
		brush.ball(along ? 0 : 2, height, along ? 2 : 0, 1, config.light());
	}

	// ---- caves ----

	private static boolean open(Brush brush, double x, double y, double z) {
		return !brush.level().getBlockState(at(brush, x, y, z)).isSolidRender();
	}

	private static BlockPos at(Brush brush, double x, double y, double z) {
		return brush.origin().offset((int) Math.floor(Math.clamp(x, -LandmarkFeature.REACH, LandmarkFeature.REACH) + 0.5), (int) Math.floor(y + 0.5),
				(int) Math.floor(Math.clamp(z, -LandmarkFeature.REACH, LandmarkFeature.REACH) + 0.5));
	}

	/** Height of the first free block above the floor near {@code y}, at most five blocks away, or {@code Integer.MIN_VALUE}. */
	private static int floor(Brush brush, double x, int y, double z) {
		for (int step = 0; step <= 5; step++) {
			for (int side = -1; side <= 1; side += 2) {
				int here = y + step * side;
				if (open(brush, x, here, z) && !open(brush, x, here - 1, z)) {
					return here;
				}
			}
		}
		return Integer.MIN_VALUE;
	}

	/** Free blocks above the origin, or zero if the ceiling is too far away to be seen. */
	private static int room(Brush brush) {
		for (int y = 0; y <= CEILING; y++) {
			if (!open(brush, 0, y, 0)) {
				return y;
			}
		}
		return 0;
	}

	/** Roots that run over the floor and up the walls like veins, with lights in them. */
	private static void vein(Brush brush, int length) {
		int arms = 2 + brush.random().nextInt(3);
		double angle = brush.random().nextDouble() * Math.PI * 2;
		for (int n = 0; n < arms; n++) {
			arm(brush, 0, 0, 0, angle + n * Math.PI * 2 / arms + brush.random().nextDouble() * 0.6, length, true);
		}
	}

	private static void arm(Brush brush, double x, int y, double z, double way, int length, boolean forks) {
		var config = brush.config();
		int light = brush.random().nextInt(4);
		for (int i = 0; i < length; i++) {
			way += (brush.random().nextDouble() - 0.5) * 0.7;
			x += Math.cos(way) * 0.9;
			z += Math.sin(way) * 0.9;
			int next = floor(brush, x, y, z);
			if (next == Integer.MIN_VALUE) {
				// A wall: up along it.
				for (int up = 0; up < 6 && open(brush, x - Math.cos(way), y + up, z - Math.sin(way)); up++) {
					brush.put(x, y + up, z, up % 4 == 2 ? config.light() : config.main(), true);
				}
				return;
			}
			for (int step = Math.min(y, next); step < Math.max(y, next); step++) {
				brush.put(x, step, z, config.main(), true);
			}
			y = next;
			brush.put(x, y - 1, z, i % 4 == light ? config.light() : brush.random().nextInt(3) == 0 ? config.second() : config.main(), true);
			if (forks && i == length / 2) {
				arm(brush, x, y, z, way + (brush.random().nextBoolean() ? 1 : -1), length / 2, false);
			}
		}
	}

	/** Two roots wound around each other from the floor to the ceiling. */
	private static boolean rootPillar(Brush brush, int most) {
		int room = room(brush);
		if (room < 5 || room > most + 6) {
			return false;
		}
		var config = brush.config();
		double phase = brush.random().nextDouble() * Math.PI * 2;
		for (double y = -2; y <= room + 1; y += 0.5) {
			double t = Math.clamp(y / room, 0, 1);
			double wide = 1 + Math.pow(Math.abs(t - 0.5) * 2, 3) * 1.6;
			for (int n = 0; n < 2; n++) {
				double turn = phase + n * Math.PI + y * 0.42;
				double x = Math.cos(turn) * wide;
				double z = Math.sin(turn) * wide;
				brush.ball(x, y, z, 0.6 + Math.abs(t - 0.5), n == 0 ? config.main() : config.second());
			}
			if (Math.floorMod((int) (y * 2), 5) == 0) {
				double turn = phase + Math.PI / 2 + y * 0.42;
				brush.put(Math.cos(turn) * wide, y, Math.sin(turn) * wide, config.light(), true);
			}
		}
		for (int n = 0; n < 4; n++) {
			arm(brush, Math.cos(phase + n * 1.6) * 2, 0, Math.sin(phase + n * 1.6) * 2, phase + n * 1.6, 5, false);
		}
		return true;
	}

	/** A heart that hangs in the middle of a cave, held by roots above and below. */
	private static boolean bulb(Brush brush, int radius) {
		int room = room(brush);
		if (room < radius * 2 + 3) {
			return false;
		}
		var config = brush.config();
		double middle = Math.min(room - radius - 1, radius + 2 + (room - radius * 2 - 3) * 0.5);
		for (int x = -radius; x <= radius; x++) {
			for (int y = -radius - 1; y <= radius; y++) {
				for (int z = -radius; z <= radius; z++) {
					double wide = radius * (y < 0 ? 1 + y / (radius + 1.6) * 0.55 : 1);
					double far = Math.sqrt(x * x + z * z) / wide;
					if (far * far + Math.pow((double) y / (radius + (y < 0 ? 1 : 0)), 2) * 0.8 > 1) {
						continue;
					}
					boolean vein = Math.abs(Math.sin(Math.atan2(z, x) * 2 + y * 0.6)) < 0.28;
					brush.put(x, middle + y, z, vein ? config.light() : config.second(), true);
				}
			}
		}
		for (int n = 0; n < 6; n++) {
			double way = n * Math.PI / 3 + brush.random().nextDouble() * 0.5;
			for (double t = 0; t <= 1; t += 0.04) {
				double out = radius * 0.5 + t * radius * 0.9;
				double x = Math.cos(way) * out;
				double z = Math.sin(way) * out;
				if (n % 2 == 0) {
					brush.put(x, middle + radius * 0.7 + t * (room - middle - radius * 0.7 + 1), z, config.main(), false);
				} else {
					brush.put(x, middle - radius * 0.5 - t * (middle - radius * 0.5 + 1), z, config.main(), false);
				}
			}
		}
		return true;
	}
}
