package io.github.crystalbound.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.random.RandomGenerator;

/** A task from a quest board. {@code what} is an element for HUNT, an item of this mod for BRING and empty for SLAY. */
public record Quest(Kind kind, String what, int needed, int have, boolean done) {
	public enum Kind {
		/** Defeat companions of an element. */
		HUNT,
		/** Hand in materials. */
		BRING,
		/** Defeat other monsters. */
		SLAY;

		public String id() {
			return name().toLowerCase(Locale.ROOT);
		}

		public static Kind parse(String id) {
			for (Kind kind : values()) {
				if (kind.id().equals(id)) {
					return kind;
				}
			}
			return SLAY;
		}
	}

	public static final List<String> MATERIALS = List.of("hide", "claw", "shell", "feather", "silk", "bone", "sap", "core_dust");

	/** One of each kind, the same for a player for a whole day. */
	public static List<Quest> roll(int level, RandomGenerator random) {
		List<Quest> quests = new ArrayList<>();
		quests.add(new Quest(Kind.HUNT, Element.values()[random.nextInt(Element.NEUTRAL.ordinal())].id(), 4 + level / 10, 0, false));
		quests.add(new Quest(Kind.BRING, MATERIALS.get(random.nextInt(MATERIALS.size())), 5 + level / 8, 0, false));
		quests.add(new Quest(Kind.SLAY, "", 8 + level / 5, 0, false));
		return List.copyOf(quests);
	}

	public Quest advance(int amount) {
		return done ? this : new Quest(kind, what, needed, Math.min(needed, have + amount), false);
	}

	public Quest finish() {
		return new Quest(kind, what, needed, needed, true);
	}

	public boolean ready() {
		return !done && have >= needed;
	}

	/** About a quarter of a level. */
	public static int experience(int level) {
		return 20 + Leveling.needed(level) / 4;
	}

	public static int emeralds(int level) {
		return 2 + level / 10;
	}

	public static int essences(int level) {
		return 3 + level / 10;
	}
}
