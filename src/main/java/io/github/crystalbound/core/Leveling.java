package io.github.crystalbound.core;

public final class Leveling {
	public static final int MAX_LEVEL = 50;

	private Leveling() {
	}

	/** Experience needed to go from {@code level} to the next one. The first is short: without it there are not even planks. */
	public static int needed(int level) {
		return level <= 1 ? 40 : 80 + 40 * level;
	}

	/** For the first victory over a species, on top. Little for the easy ones around the origin: there every monster is a new one. */
	public static int newSpecies(int monsterLevel) {
		return Math.min(80, 20 + 2 * Math.max(0, monsterLevel));
	}

	public record Result(int level, int experience, int gained) {
	}

	public static Result add(int level, int experience, int amount) {
		int start = level;
		long xp = (long) experience + Math.max(0, amount);
		while (level < MAX_LEVEL && xp >= needed(level)) {
			xp -= needed(level);
			level++;
		}
		return new Result(level, level >= MAX_LEVEL ? 0 : (int) xp, level - start);
	}

	/** Companion health and attack grow by 5 % per level above 1. */
	public static double companionScale(int level) {
		return 1 + 0.05 * (Math.max(1, level) - 1);
	}
}
