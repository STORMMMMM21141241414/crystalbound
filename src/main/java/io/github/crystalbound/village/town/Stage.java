package io.github.crystalbound.village.town;

import java.util.Locale;

/** How far a village has grown. */
public enum Stage {
	VILLAGE(0), MARKET(5), TOWN(15);

	/** Finished contracts. */
	public final int needs;

	Stage(int needs) {
		this.needs = needs;
	}

	public static Stage of(int done) {
		return done >= TOWN.needs ? TOWN : done >= MARKET.needs ? MARKET : VILLAGE;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
