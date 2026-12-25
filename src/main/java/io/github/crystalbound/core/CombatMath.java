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

	/** What an ordinary hit of a boss does, before the armor. Two times this is one of its strongest. */
	public static double bossHit(int level) {
		return 3 + 0.3 * level;
	}

	/** Damage of a hit of a boss, compared to one of its strongest, and which share of the health it takes from {@link #health}. */
	private static final double[][] BLOWS = {{0, 0}, {0.15, 0.03}, {0.3, 0.11}, {0.48, 0.34}, {0.73, 0.42}, {1, 0.52}, {1.35, 0.7}};
	// The small ones are those of rays and fires that come many times.
	/** Nobody loses more than this share of the full health to a single hit. */
	private static final double WORST = 0.9;

	/** The health somebody has who fights a boss of this level: twenty hearts at level 50. */
	public static double health(int level) {
		return 20 + 0.4 * level;
	}

	/** Armor of that player: the tier and the steps of the forge count as well. */
	public static double fullArmor(int level) {
		return Math.min(30, armor(level) * gear(level) * Reinforcing.armor(level / 5));
	}

	public static double fullToughness(int level) {
		return Math.min(20, toughness(level) * gear(level) * Reinforcing.armor(level / 5));
	}

	/** What the tier of the gear adds that belongs to this level. */
	private static double gear(int level) {
		return level <= 16 ? 1 : level <= 30 ? 1.1 : level <= 40 ? 1.2 : 1.35;
	}

	/** What a hit takes from that player: two of the great ones or three of the others defeat them, as with the last bosses of Elden Ring. The first bosses are a little kinder. */
	public static double blowTaken(double damage, int level) {
		double strength = Math.min(damage / (bossHit(level) * 2.1), BLOWS[BLOWS.length - 1][0]);
		int i = 1;
		while (strength > BLOWS[i][0]) {
			i++;
		}
		double part = (strength - BLOWS[i - 1][0]) / (BLOWS[i][0] - BLOWS[i - 1][0]);
		double share = BLOWS[i - 1][1] + part * (BLOWS[i][1] - BLOWS[i - 1][1]);
		return share * health(level) * Math.clamp(0.8 + 0.008 * (level - 5), 0.8, 1);
	}

	/** The damage of a hit of a boss before the armor. */
	public static float blow(float damage, int level) {
		return damage <= 0 ? damage : (float) before(blowTaken(damage, level), fullArmor(level), fullToughness(level));
	}

	/** The same for somebody with this armor and health. Even without any armor one hit does not kill from full health. */
	public static float blow(float damage, int level, double armor, double toughness, double most) {
		return (float) Math.min(blow(damage, level), before(most * WORST, armor, toughness));
	}

	/** How strong a hit has to be so that this much gets through the armor. */
	private static double before(double wanted, double armor, double toughness) {
		double low = 0;
		double high = 400;
		for (int i = 0; i < 30; i++) {
			double middle = (low + high) / 2;
			if (afterArmor(middle, armor, toughness) < wanted) {
				low = middle;
			} else {
				high = middle;
			}
		}
		return high;
	}

	// ---- what a boss withstands ----
	/** The hit of somebody with the best weapon of this level and some points in strength. */
	public static double fullHit(int level) {
		return weaponDamage(level) * gear(level) * Reinforcing.damage(level / 5) * (1 + 0.04 * Math.min(30, 0.3 * level));
	}

	/** So many of those hits a boss would take without its armor, with it about a quarter more. The great bosses of Elden Ring fall after 30 to 60. */
	public static double bossHits(int level) {
		return 30 + 1.1 * level;
	}

	/**
	 * What is left of a hit against a boss with this much health. The health of an entity ends at 1024, so the bosses of high levels
	 * take less of every hit instead. Hits beyond {@link #fullHit} count less and less, so that strength still helps, but does not end
	 * a fight in a few blows.
	 */
	public static float withstood(float damage, int level, double maxHealth) {
		double full = fullHit(level);
		double worth = maxHealth / bossHits(level);
		double strength = damage / full;
		return (float) Math.min(damage, worth * (strength <= 1 ? strength : Math.pow(strength, 0.65)));
	}

	/** The formula of the game. */
	public static double afterArmor(double damage, double armor, double toughness) {
		return damage * (1 - Math.clamp(armor - damage / (2 + toughness / 4), armor * 0.2, 20) / 25);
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
