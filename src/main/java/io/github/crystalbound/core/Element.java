package io.github.crystalbound.core;

import java.util.Locale;

/** Strength cycle: fire > plant > earth > lightning > water > fire. */
public enum Element {
	FIRE, PLANT, EARTH, LIGHTNING, WATER, NEUTRAL;

	public static final double STRONG = 1.5;
	public static final double WEAK = 0.67;

	public static Element parse(String name) {
		return valueOf(name.toUpperCase(Locale.ROOT));
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public boolean beats(Element other) {
		return switch (this) {
			case FIRE -> other == PLANT;
			case PLANT -> other == EARTH;
			case EARTH -> other == LIGHTNING;
			case LIGHTNING -> other == WATER;
			case WATER -> other == FIRE;
			case NEUTRAL -> false;
		};
	}

	public double multiplierAgainst(Element target) {
		return beats(target) ? STRONG : target.beats(this) ? WEAK : 1.0;
	}
}
