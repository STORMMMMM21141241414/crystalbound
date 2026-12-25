package io.github.crystalbound.core;

import java.util.Locale;

/** How a companion fights. */
public enum Role {
	CHARGER, SHOOTER, STALKER, SWARM, BREAKER, FLYER, DISRUPTOR, ALPHA;

	public static Role parse(String name) {
		return valueOf(name.toUpperCase(Locale.ROOT));
	}
}
