package io.github.crystalbound.boss;

/** How an attack announces itself. At most one attack in three of a boss may use {@link #MARK}, see the test of the same name. */
public enum Tell {
	/** The place is drawn on the ground. */
	MARK,
	/** Only the body shows it: the boss winds up, and its eyes flash shortly before the blow. */
	BODY,
	/** A sound at the place that gets faster and higher. */
	SOUND,
	/** Light falls onto the place from above. */
	LIGHT,
	/** The ground itself trembles there, and bits of it rise. */
	ARENA
}
