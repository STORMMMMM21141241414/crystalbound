package io.github.crystalbound.story;

/** The form of the great hall around an arena below its temple. Coordinates start in the middle of the arena, on the block of its floor. */
public final class Chamber {
	public static final int RADIUS = 60;
	public static final int UP = 46;
	/** A little more than the hall, for who stands close to its wall. */
	public static final double NEAR = 1;
	/** So thick is the wall. */
	public static final double WALL = 4.6;
	/** The round opening in the middle of the dome. The black sun can be seen through it. */
	public static final int EYE = 14;
	/** Behind this height there is nothing but sky in it. */
	public static final int EYE_UP = UP + 2;
	/** Nothing of it is further out. */
	public static final int REACH = RADIUS + 5;
	private static final int DEEPEST = 34;
	/** Above the bedrock. */
	private static final int LOWEST = -58;

	private Chamber() {
	}

	/** How deep it goes below the floor. Deep down in the world there is less room. */
	public static int depth(int centerY) {
		return Math.min(DEEPEST, centerY - LOWEST);
	}

	/** Half the width at a height, or a negative number above and below. */
	public static double radius(double y, int depth, double margin) {
		double share = y >= 0 ? y / (UP + margin) : -y / (depth + margin);
		return share >= 1 ? -1 : (RADIUS + margin) * Math.sqrt(Math.sqrt(1 - share * share * share * share));
	}

	public static boolean inside(double x, double y, double z, int depth, double margin) {
		double radius = radius(y, depth, margin);
		return radius > 0 && x * x + z * z < radius * radius;
	}
}
