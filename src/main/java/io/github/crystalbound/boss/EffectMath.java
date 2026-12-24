package io.github.crystalbound.boss;

/** Where the attacks hit. Plain numbers, so that the server, the drawing and the tests share the same shapes. Angles are Minecraft yaw degrees. */
public final class EffectMath {
	/** Height of Solareth's mouth while it breathes. */
	public static final double MOUTH_UP = 2.8;
	/** Lengths from the mouth: here the breath meets the floor, and here it ends. */
	public static final double BREATH_FLOOR = 9.5;
	public static final double BREATH_LENGTH = 26;
	public static final double BREATH_WIDTH = 1.8;
	/** Low enough for pillars to stop the breath, high enough to pass the altar. */
	public static final double BREATH_COVER = 5.2;
	private static final double BREATH_HEIGHT = 5;

	/** Height of Gulgrath's mouth while it spits, and the highest point of the way of the mud, for a flight of this many blocks. */
	public static final double SPIT_UP = 3.2;

	public static double spitHeight(double t, double length) {
		return spitHeight(t, length, SPIT_UP);
	}

	/** {@code up}: height at which the ball starts. */
	public static double spitHeight(double t, double length, double up) {
		return up * (1 - t) + 4 * (3 + length * 0.22) * t * (1 - t);
	}

	/** Height of what throws or spits, while it does. */
	public static double spitUp(BossKind kind) {
		return switch (kind) {
			case CINDRAK -> 5.2;
			case MYCELIA -> 8.4;
			case PRISMARA -> 5.4;
			case OSSURON -> 6.4;
			case KARKATHEL -> 2.3;
			case MORROWICK, CALLIGRAVE -> 10;
			case MOURNHILD -> 12;
			case HOROLITH -> 9;
			case CERVANE -> 15;
			case VIPRESSA -> 12;
			case SAINT, HERALD -> 24;
			case VATMOTHER -> 7;
			case PYRRHEX -> 7.5;
			default -> SPIT_UP;
		};
	}

	/**
	 * Something that streams out of a mouth, a trunk or an eye and turns from one side to the other.
	 *
	 * @param pivot where the neck turns, ahead of the feet
	 * @param near from there to the opening, {@code up} is its height
	 * @param reach from the pivot to the end
	 * @param half half its width at the pivot, {@code spread} is what it gains with each block
	 * @param side how far it turns to each side, in degrees
	 */
	public record Jet(double pivot, double near, double up, double reach, double half, double spread, float side) {
	}

	private static final Jet FIRE = new Jet(1.6, 1.6, 1.9, 19, 0.6, 0.17, 34);
	private static final Jet WATER = new Jet(0.8, 2.1, 1.8, 27, 0.8, 0.03, 31);
	private static final Jet ICE = new Jet(4, 5.8, 4.9, 22, 0.4, 0.13, 34);
	private static final Jet GAZE = new Jet(0, 2.1, 3.9, 44, 0.9, 0, 46);
	private static final Jet SOULS = new Jet(0, 3.6, 5, 21, 0.9, 0.16, 38);
	private static final Jet VENOM = new Jet(0, 3.8, 9, 23, 0.8, 0.14, 42);
	/** So far from its opening it meets the ground. */
	public static final double JET_FLOOR = 7;

	public static Jet jet(BossKind kind) {
		return switch (kind) {
			case KARKATHEL -> WATER;
			case HRIMGARD -> ICE;
			case NIHILEX -> GAZE;
			case MOURNHILD -> SOULS;
			case VIPRESSA -> VENOM;
			default -> FIRE;
		};
	}

	/** {@code reach}: from the pivot to where a pillar stops it. */
	public static boolean jet(Jet jet, double dx, double dy, double dz, double half, double yaw, double reach) {
		double along = along(dx, dz, yaw);
		return dy > BELOW && dy < BREATH_HEIGHT && along >= jet.near - half && along <= reach + half && Math.abs(across(dx, dz, yaw)) <= jet.half + jet.spread * along + half;
	}

	public static final double WAVE_HEIGHT = 1;
	/** A jump gets 1.25 high and stays above this for eight ticks. A wave passes in three or four. */
	public static final double WAVE_JUMP = 0.6;
	public static final double WAVE_THICKNESS = 0.8;
	/** Strikes from the sky reach this high, so that small jumps or steps do not help. */
	private static final double STRIKE_HEIGHT = 14;
	private static final double BELOW = -3;

	/** The thunderstorm of the overload: every bolt shows its mark this long before it strikes. */
	public static final int TEMPEST_WARNING = 14;
	public static final int TEMPEST_BOLTS = 300;
	public static final double TEMPEST_HIT = 1.7;
	/** Whoever stands on the altar is only threatened by the dragon itself. */
	private static final double TEMPEST_INNER = 10;

	private EffectMath() {
	}

	/** Tick at which bolt {@code n} strikes. They follow each other faster and faster. */
	public static int tempestTick(int n, double duration) {
		return TEMPEST_WARNING + (int) ((duration - TEMPEST_WARNING) * Math.pow((n + 0.5) / TEMPEST_BOLTS, 0.65));
	}

	public static double tempestX(int seed, int n, double radius) {
		return Math.cos(chance(seed, n * 2) * Math.PI * 2) * tempestDistance(seed, n, radius);
	}

	public static double tempestZ(int seed, int n, double radius) {
		return Math.sin(chance(seed, n * 2) * Math.PI * 2) * tempestDistance(seed, n, radius);
	}

	private static double tempestDistance(int seed, int n, double radius) {
		double inner = TEMPEST_INNER * TEMPEST_INNER;
		return Math.sqrt(inner + (radius * radius - inner) * chance(seed, n * 2 + 1));
	}

	/** The same on server and client: 0 to 1. */
	private static double chance(int seed, int n) {
		int h = seed * 374761393 + n * 668265263;
		h = (h ^ h >>> 13) * 1274126177;
		h = (h ^ h >>> 15) * 1103515245;
		return ((h ^ h >>> 16) & 0xFFFFFF) / (double) 0x1000000;
	}

	public static double directionX(double yaw) {
		return -Math.sin(Math.toRadians(yaw));
	}

	public static double directionZ(double yaw) {
		return Math.cos(Math.toRadians(yaw));
	}

	/** dx, dy, dz: feet of the target relative to the effect; half: half its width. */
	public static boolean circle(double dx, double dy, double dz, double half, double radius) {
		return reaches(dy) && Math.hypot(dx, dz) <= radius + half;
	}

	public static boolean donut(double dx, double dy, double dz, double inner, double outer) {
		double distance = Math.hypot(dx, dz);
		return reaches(dy) && distance >= inner && distance <= outer;
	}

	public static boolean line(double dx, double dy, double dz, double half, double yaw, double length, double width) {
		double along = along(dx, dz, yaw);
		return reaches(dy) && along >= -half && along <= length + half && Math.abs(across(dx, dz, yaw)) <= width / 2 + half;
	}

	/**
	 * Only feet near the ground are hit, so a jump at the right time clears the wave.
	 * {@code jump}: how far the feet are above their own floor, so that a jump also helps inside a crater.
	 */
	public static boolean wave(double dx, double dy, double dz, double half, double radius, double jump) {
		return dy > BELOW && dy < WAVE_HEIGHT && jump < WAVE_JUMP && Math.abs(Math.hypot(dx, dz) - radius) <= WAVE_THICKNESS + half;
	}

	/** The neck turns half as far as the breath: direction of the mouth as seen from the feet. {@code middle}: middle of the sweep. */
	public static double mouthYaw(double yaw, double middle) {
		return middle + (yaw - middle) / 2;
	}

	/** Distance of the mouth from the feet, a little less at the ends of the sweep. */
	public static double mouthDistance(double yaw, double middle) {
		double side = Math.clamp((yaw - middle) / 57.4, -1, 1);
		return 8.7 - 0.6 * side * side;
	}

	public static double mouthX(double yaw, double middle) {
		return directionX(mouthYaw(yaw, middle)) * mouthDistance(yaw, middle);
	}

	public static double mouthZ(double yaw, double middle) {
		return directionZ(mouthYaw(yaw, middle)) * mouthDistance(yaw, middle);
	}

	/** {@code reach}: from the mouth to where a pillar stops it. */
	public static boolean breath(double dx, double dy, double dz, double half, double yaw, double middle, double reach) {
		double x = dx - mouthX(yaw, middle);
		double z = dz - mouthZ(yaw, middle);
		double along = along(x, z, yaw);
		return dy > BELOW && dy < BREATH_HEIGHT && along >= 0 && along <= reach + half && Math.abs(across(x, z, yaw)) <= BREATH_WIDTH + half;
	}

	/** Shortest distance from a point to a piece of a flight path. */
	public static double toSegment(double px, double py, double pz, double ax, double ay, double az, double bx, double by, double bz) {
		double x = bx - ax;
		double y = by - ay;
		double z = bz - az;
		double square = x * x + y * y + z * z;
		double t = square == 0 ? 0 : Math.clamp(((px - ax) * x + (py - ay) * y + (pz - az) * z) / square, 0, 1);
		double ex = px - ax - x * t;
		double ey = py - ay - y * t;
		double ez = pz - az - z * t;
		return Math.sqrt(ex * ex + ey * ey + ez * ez);
	}

	private static double along(double dx, double dz, double yaw) {
		return dx * directionX(yaw) + dz * directionZ(yaw);
	}

	private static double across(double dx, double dz, double yaw) {
		return dx * directionZ(yaw) - dz * directionX(yaw);
	}

	private static boolean reaches(double dy) {
		return dy > BELOW && dy < STRIKE_HEIGHT;
	}
}
