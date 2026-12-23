package io.github.crystalbound.cult;

import com.mojang.serialization.Codec;
import java.util.Locale;

/** {@code reach}: half the size of the flat ground. {@code steepest}: hills up to this height are cut and filled. */
public enum CampKind {
	SHRINE(4, 4, false), SMALL(10, 6, false), LARGE(23, 11, true), FORTRESS(44, 20, true);

	public static final Codec<CampKind> CODEC = Codec.STRING.xmap(s -> valueOf(s.toUpperCase(Locale.ROOT)), CampKind::id);

	public final int reach;
	public final int steepest;
	/** Shows a title, and the cult returns to it after some days. */
	public final boolean large;

	CampKind(int reach, int steepest, boolean large) {
		this.reach = reach;
		this.steepest = steepest;
		this.large = large;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
