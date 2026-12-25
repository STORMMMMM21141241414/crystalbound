package io.github.crystalbound.guild.contract;

import com.mojang.serialization.Codec;
import java.util.Locale;

/** How much a hunter means to the guild. A higher rank opens doors, it never makes anybody stronger. */
public enum Rank {
	NOVICE(0, 0, 1, 0), TRACKER(50, 10, 2, 5), HUNTER(150, 20, 2, 5), VETERAN(350, 32, 3, 10), MASTER(700, 45, 3, 10);

	/** What is needed before the test. */
	public final int renown;
	public final int level;
	/** Contracts at the same time. */
	public final int contracts;
	/** Percent less in the shops of the guild. */
	public final int discount;

	public static final Codec<Rank> CODEC = Codec.STRING.xmap(id -> valueOf(id.toUpperCase(Locale.ROOT)), Rank::id);

	Rank(int renown, int level, int contracts, int discount) {
		this.renown = renown;
		this.level = level;
		this.contracts = contracts;
		this.discount = discount;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** Null after the last one. */
	public Rank next() {
		return this == MASTER ? null : values()[ordinal() + 1];
	}

	public boolean isAtLeast(Rank other) {
		return ordinal() >= other.ordinal();
	}
}
