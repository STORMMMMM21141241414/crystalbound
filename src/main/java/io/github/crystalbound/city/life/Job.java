package io.github.crystalbound.city.life;

import java.util.Locale;

/** What somebody in a city does. The names are used by the plans of the cities, the texts and the pictures. */
public enum Job {
	CITIZEN, GENERAL, BAKERY, INN, ESSENCE, BANK, CARAVAN, SMITH, DYER, FLETCHER, ARENA, LIBRARY, STALL, GUILD_MASTER, GUILD_SMITH, EXAMINER,
	/** Takes the fines at the gate. */
	CAPTAIN,
	/** These six work in the new buildings of the villages. */
	TAVERN, TRAVELER, TRAPPER, TRADER, CRAFTSMAN, GARDENER,
	GUARD,
	/** A guard with a bow on the walls. */
	ARCHER,
	/** Plays where most people come by. */
	BARD,
	CHILD;

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public boolean fights() {
		return this == GUARD || this == ARCHER;
	}

	/** Stands at a fixed place all day. */
	public boolean stays() {
		return this != CITIZEN && this != GUARD && this != CHILD;
	}

	public static Job parse(String id) {
		for (Job job : values()) {
			if (job.id().equals(id)) {
				return job;
			}
		}
		return null;
	}
}
