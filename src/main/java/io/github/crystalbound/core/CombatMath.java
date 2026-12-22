package io.github.crystalbound.core;

/** The numbers of the combat system. */
public final class CombatMath {
	public static final int MAX_FOCUS = 100;
	public static final int FOCUS_HIT = 6;
	public static final int FOCUS_DODGE = 20;
	public static final int FOCUS_PERFECT_BLOCK = 10;

	/** The third hit of a combo. */
	public static final int COMBO = 3;
	public static final double FINISHER = 1.5;
	/** So long after a hit the next one still belongs to the combo. */
	public static final int COMBO_TICKS = 30;
	/** Hits with less than this share of the full damage were too hasty to count. */
	public static final double FULL_HIT = 0.8;

	public static final int CHARGE_TICKS = 14;

	public static final double STAGGERED = 1.5;
	public static final int STAGGER_TICKS = 60;
	/** Enemies recover after this long without a hit. */
	public static final int ENEMY_REST = 100;
	public static final double ENEMY_RECOVERY = 0.5;
	/** A guarding enemy lets this share of a light hit through. */
	public static final double GUARDED = 0.2;

	public static final double MAX_POSTURE = 100;
	public static final int GUARD_BREAK_TICKS = 60;
	public static final int GUARD_REST = 40;
	/** Per tick, 25 in a second. */
	public static final double GUARD_RECOVERY = 1.25;
	/** Ticks a buckler rests after a parry that hit nothing. */
	public static final int PARRY_PAUSE = 20;
	/** The same after one that worked. */
	public static final int PARRY_AGAIN = 5;
	/** Without this pause, raising the shield again and again would make every block perfect. */
	public static final int PERFECT_PAUSE = 15;

	private CombatMath() {
	}

	/** About six hits defeat a normal enemy of the same level. */
	/** Armour of a full set. Between copper, iron, diamond and netherite of the levels where they belong, and a little better. */
	public static double armor(int level) {
		return level <= 30 ? 9 + 0.4 * level : 21 + 0.15 * (level - 30);
	}

	public static double toughness(int level) {
		return level <= 10 ? 0 : 0.3 * (level - 10);
	}

	public static double weaponDamage(int level) {
		return 5 + 0.22 * level;
	}

	public static double enemyPosture(Role role) {
		return switch (role) {
			case BREAKER -> 180;
			case ALPHA -> 200;
			case SWARM -> 40;
			case STALKER, FLYER -> 70;
			default -> 100;
		};
	}

	/** Is the point in front of somebody who looks in this direction (degrees)? */
	public static boolean inFront(double yaw, double dx, double dz, double halfAngle) {
		double length = Math.hypot(dx, dz);
		if (length < 1e-6) {
			return true;
		}
		double radians = Math.toRadians(yaw);
		double cos = (-Math.sin(radians) * dx + Math.cos(radians) * dz) / length;
		return cos >= Math.cos(Math.toRadians(halfAngle)) - 1e-9;
	}
}
