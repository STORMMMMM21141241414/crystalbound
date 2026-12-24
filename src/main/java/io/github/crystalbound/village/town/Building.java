package io.github.crystalbound.village.town;

import java.util.Locale;

/** What can appear in a village overnight, in the order in which it is built. The names are used by the lots in tools/villages.py and by the texts. */
public enum Building {
	CARAVAN_STOP(Stage.MARKET), TAVERN(Stage.MARKET), SHOP(Stage.MARKET), WORKSHOP(Stage.MARKET), GUARD_HOUSE(Stage.TOWN), GARDEN(Stage.TOWN), HOME(Stage.TOWN);

	public final Stage stage;

	Building(Stage stage) {
		this.stage = stage;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
