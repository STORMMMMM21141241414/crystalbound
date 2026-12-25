package io.github.crystalbound.boss;

import java.util.Locale;

/**
 * Something a boss can do. Every boss has an enum of its own that begins with IDLE, AWAKEN, ROAR and DEATH in this order, because
 * {@link Boss} and {@link BossFight} play those on their own. At most 32 moves.
 */
public interface BossMove {
	int IDLE = 0;
	int AWAKEN = 1;
	int ROAR = 2;
	int DEATH = 3;

	String name();

	int ordinal();

	/** In ticks, the same as in tools/boss_anims.py. */
	int length(BossKind kind);

	/** Name of the animation in assets/crystalbound/boss_anims. */
	default String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** Goes on until the fight starts the next move. */
	default boolean loops() {
		return ordinal() == IDLE;
	}

	/** Exhausted: takes more damage, and what it has announced no longer strikes. */
	default boolean helpless() {
		return name().equals("DAZED");
	}

	/** What helps against it is not to dodge, but what the rule of this boss says. */
	default boolean rule() {
		return Rules.has(this);
	}

	/** The boss hits with its own body, nothing comes from the sky. */
	default boolean blow() {
		return false;
	}

	/** How it is announced. */
	default Tell tell() {
		return Tells.of(this);
	}

	/** Moves above or below the ground. In all others the boss stands on it. */
	default boolean airborne() {
		return false;
	}

	default boolean belongsTo(BossKind kind) {
		return true;
	}
}
