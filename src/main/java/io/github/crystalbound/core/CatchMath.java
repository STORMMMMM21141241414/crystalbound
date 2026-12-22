package io.github.crystalbound.core;

public final class CatchMath {
	public static final double MAX_CHANCE = 0.95;
	/** Companions more than this many levels above the player cannot be caught. */
	public static final int MAX_LEVEL_GAP = 10;

	private CatchMath() {
	}

	/** Bonuses are fractions: 0.15 means +15 percentage points. */
	public static double chance(double catchRate, double health, double maxHealth, double crystalBonus, double playerBonus) {
		double missing = maxHealth <= 0 ? 0 : Math.clamp(1 - health / maxHealth, 0.0, 1.0);
		return Math.clamp(catchRate * (0.2 + 0.8 * missing) + crystalBonus + playerBonus, 0.0, MAX_CHANCE);
	}

	public static boolean levelAllowed(int playerLevel, int companionLevel) {
		return companionLevel <= playerLevel + MAX_LEVEL_GAP;
	}
}
