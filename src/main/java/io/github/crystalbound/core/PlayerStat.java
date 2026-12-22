package io.github.crystalbound.core;

import java.util.Locale;

public enum PlayerStat {
	/** Half a heart is one health point. */
	HEALTH(1.0),
	ATTACK(0.02),
	SPEED(0.005),
	WORK_SPEED(0.02),
	/** Share by which every loot chance grows. */
	LOOT_LUCK(0.01);

	public static final int MAX_POINTS = 30;

	public final double perPoint;

	PlayerStat(double perPoint) {
		this.perPoint = perPoint;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
