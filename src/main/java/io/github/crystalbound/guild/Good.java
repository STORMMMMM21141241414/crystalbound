package io.github.crystalbound.guild;

import java.util.Locale;

/** What the guild sells. A price of 0 means that this kind of money is not taken, a limit of 0 that there is always more. */
public enum Good {
	HUNTERS_COMPASS(1, 8, 5, 0), RATIONS(4, 3, 0, 4), BOSS_NOTES(1, 4, 0, 0), CAMP_MAP(1, 4, 0, 2), FOCUS_TONIC(1, 4, 0, 3),
	REPAIR_KIT(1, 5, 0, 3), RETURN_SCROLL(1, 6, 0, 2), HUNTERS_CAMPFIRE(1, 10, 0, 1), HUNTERS_CLOAK(1, 0, 20, 0), ALPHA_TRAIL(1, 6, 0, 4),
	NETHER_MAP(1, 14, 0, 2);

	public final int count;
	public final int emeralds;
	public final int medallions;
	/** For each player and day. */
	public final int limit;

	Good(int count, int emeralds, int medallions, int limit) {
		this.count = count;
		this.emeralds = emeralds;
		this.medallions = medallions;
		this.limit = limit;
	}

	/** Also the name of the item. */
	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public int price(boolean inMedallions) {
		return inMedallions ? medallions : emeralds;
	}

	/** Only sold while there is a boss for it. */
	public boolean needsBoss() {
		return this == HUNTERS_COMPASS || this == BOSS_NOTES;
	}

	static Good parse(String id) {
		for (Good good : values()) {
			if (good.id().equals(id)) {
				return good;
			}
		}
		return null;
	}
}
