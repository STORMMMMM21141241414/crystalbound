package io.github.crystalbound.core;

/** What the Reinforcing Forge asks for and gives. */
public final class Reinforcing {
	public static final int MAX = 10;
	/** From this step on it takes a rare part, too. */
	public static final int PART_FROM = 6;
	/** Share of the durability that one essence repairs. */
	public static final double REPAIR = 0.2;

	private Reinforcing() {
	}

	public static int essences(int step) {
		return step + 1;
	}

	public static int parts(int step) {
		return step >= PART_FROM ? 1 : 0;
	}

	public static int level(int step) {
		return 5 * step;
	}

	/** Damage of a weapon with this many steps, compared to a new one. */
	public static double damage(int steps) {
		return 1 + 0.04 * steps;
	}

	public static double armor(int steps) {
		return 1 + 0.03 * steps;
	}

	/** Posture that blocking costs. */
	public static double posture(int steps) {
		return 1 - 0.03 * steps;
	}
}
