package io.github.crystalbound.core;

import java.util.function.DoubleSupplier;

/** Chances and amounts of what a defeated companion leaves behind. Every kind of loot is rolled on its own. */
public enum LootRules {
	ESSENCE(0.4, 1, 1, 1, 2, 3, 1),
	SECONDARY(0.5, 1, 2, 1, 3, 4, 1),
	MEMORY_SHARD(0.05, 1, 1, 0.5, 1, 1, 15),
	/** From here on only companions of the new biomes. */
	PART(0.7, 1, 2, 1, 2, 3, 1),
	MATERIAL(0.3, 1, 1, 1, 2, 2, 1),
	PRISTINE(0.08, 1, 1, 0.35, 1, 1, 1),
	SCROLL(0.02, 1, 1, 0.1, 1, 1, 1);

	private final double chance;
	private final int min;
	private final int max;
	private final double alphaChance;
	private final int alphaMin;
	private final int alphaMax;
	private final int fromLevel;

	LootRules(double chance, int min, int max, double alphaChance, int alphaMin, int alphaMax, int fromLevel) {
		this.chance = chance;
		this.min = min;
		this.max = max;
		this.alphaChance = alphaChance;
		this.alphaMin = alphaMin;
		this.alphaMax = alphaMax;
		this.fromLevel = fromLevel;
	}

	/** Essences of one element that every player gets for a win against a boss: enough for a step or two at the forge. {@code random} from 0 up to 1. */
	public static int bossEssences(int level, double random) {
		return 3 + level / 15 + (int) (random * 2);
	}

	/** @param luck 0.3 raises every chance by 30 percent */
	public double chance(boolean alpha, int level, double luck) {
		return level < fromLevel ? 0 : Math.min(1, (alpha ? alphaChance : chance) * (1 + luck));
	}

	/** How many drop, 0 for none. {@code random} gives values from 0 up to 1. */
	public int roll(boolean alpha, int level, double luck, DoubleSupplier random) {
		if (random.getAsDouble() >= chance(alpha, level, luck)) {
			return 0;
		}
		int from = alpha ? alphaMin : min;
		return from + (int) (random.getAsDouble() * ((alpha ? alphaMax : max) - from + 1));
	}
}
