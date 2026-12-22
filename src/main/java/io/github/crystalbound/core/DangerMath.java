package io.github.crystalbound.core;

public final class DangerMath {
	public static final int DEFAULT_DANGER = 10;
	public static final int DARK_BONUS = 5;

	public enum Warning { GREEN, YELLOW, RED }

	private DangerMath() {
	}

	public static double health(int danger) {
		return 1 + 0.04 * danger;
	}

	public static double damage(int danger) {
		return 1 + 0.02 * danger;
	}

	public static double experience(int danger) {
		return 1 + 0.02 * danger;
	}

	public static Warning warning(int danger, int playerLevel) {
		int gap = danger - playerLevel;
		return gap <= 3 ? Warning.GREEN : gap <= 10 ? Warning.YELLOW : Warning.RED;
	}
}
