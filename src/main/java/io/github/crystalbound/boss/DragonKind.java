package io.github.crystalbound.boss;

import java.util.Locale;

public enum DragonKind {
	SOLARETH,
	NOCTYRR;

	/** Models are drawn this much larger than companions. */
	public static final float SCALE = 2.5F;

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
