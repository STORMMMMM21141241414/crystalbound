package io.github.crystalbound.boss;

import java.util.Locale;

public enum DragonKind {
	SOLARETH,
	NOCTYRR;

	public BossKind boss() {
		return this == SOLARETH ? BossKind.SOLARETH : BossKind.NOCTYRR;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
