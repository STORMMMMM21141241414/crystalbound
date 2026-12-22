package io.github.crystalbound.core;

/**
 * The level of every place of one world, made of nothing but the seed and the position. A smooth wave rises and falls between 1 and 50,
 * and a limit keeps the surroundings of the origin easy. See {@link io.github.crystalbound.PlaceLevel} for caves, villages and old areas.
 */
public final class WorldLevel {
	public static final int MAX = 50;
	public static final int CAVE_BONUS = 5;
	/** The limit at the origin. It reaches the highest level at {@link #LIMIT_ENDS} blocks. */
	public static final int START = 3;
	public static final int LIMIT_ENDS = 10_000;
	/** So far from the origin the level of the first boss is always close enough. */
	private static final int FIRST_BOSS = 2500;
	/** Blocks from wave to wave. */
	public static final int WAVE = 18_000;

	private final Waves surface;
	private final Waves nether;
	private final Waves end;

	public WorldLevel(long seed) {
		surface = new Waves(mix(seed, 1), WAVE);
		// One block in the Nether is eight in the overworld.
		nether = new Waves(mix(seed, 2), WAVE / 8.0);
		end = new Waves(mix(seed, 3), WAVE / 3.0);
	}

	/** With its fraction, for smooth borders. */
	public double exact(double x, double z) {
		double distance = Math.sqrt(x * x + z * z);
		double limit = START + (MAX - START) * Math.min(1, distance / LIMIT_ENDS);
		// Around the origin never below 2, because the first boss needs a place there.
		double least = 2 - Math.max(0, distance - FIRST_BOSS) / 500;
		return Math.min(limit, Math.max(least, 0.5 + MAX * surface.at(x, z)));
	}

	/** On the surface of the overworld. */
	public int surface(double x, double z) {
		return round(exact(x, z));
	}

	public static int round(double exact) {
		return Math.clamp(Math.round(exact), 1, MAX);
	}

	public static int cave(int surface) {
		return Math.min(MAX, surface + CAVE_BONUS);
	}

	/** 35 to 44. */
	public int nether(double x, double z) {
		return 35 + (int) (10 * nether.at(x, z));
	}

	/** 45 to 50. */
	public int end(double x, double z) {
		return 45 + (int) (6 * end.at(x, z));
	}

	/** A well mixed number for a seed and a few coordinates. */
	public static long mix(long seed, long... values) {
		long h = seed;
		for (long v : values) {
			h = (h ^ v * 0x9E3779B97F4A7C15L) * 0xBF58476D1CE4E5B9L;
			h = (h ^ h >>> 30) * 0x94D049BB133111EBL;
			h ^= h >>> 31;
		}
		return h;
	}

	/** Between 0 and 1. */
	public static double unit(long mixed) {
		return (mixed >>> 11) * 0x1p-53;
	}

	/** Plane waves in all directions. Added up they look like hills without any direction or grid, and every height is equally common. */
	private static final class Waves {
		private static final int COUNT = 14;
		private final double[] byX = new double[COUNT];
		private final double[] byZ = new double[COUNT];
		private final double[] phase = new double[COUNT];

		Waves(long seed, double length) {
			for (int i = 0; i < COUNT; i++) {
				double angle = Math.PI * 2 * (i + unit(mix(seed, i, 1))) / COUNT;
				double k = Math.PI * 2 / (length * (0.75 + 0.5 * unit(mix(seed, i, 2))));
				byX[i] = Math.cos(angle) * k;
				byZ[i] = Math.sin(angle) * k;
				phase[i] = Math.PI * 2 * unit(mix(seed, i, 3));
			}
		}

		/** From 0 to just below 1. */
		double at(double x, double z) {
			double sum = 0;
			for (int i = 0; i < COUNT; i++) {
				sum += Math.cos(x * byX[i] + z * byZ[i] + phase[i]);
			}
			// The sum is normally distributed; this turns it into an even one.
			double n = sum / Math.sqrt(COUNT / 2.0);
			return Math.min(1 / (1 + Math.exp(-n * (1.5976 + 0.07056 * n * n))), 0.999999);
		}
	}
}
