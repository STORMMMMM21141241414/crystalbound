package io.github.crystalbound.core;

import java.util.Locale;

/** What a weapon does best. Posture is what a full hit takes from the posture of an enemy. */
public enum WeaponKind {
	SWORD(9, 40, 1.8),
	SPEAR(14, 60, 1.6),
	BOW(7, 28, 1.6),
	STAFF(8, 32, 1.8);

	public final double posture;
	public final double heavyPosture;
	/** Damage of the heavy hit compared to a normal one. */
	public final double heavy;

	WeaponKind(double posture, double heavyPosture, double heavy) {
		this.posture = posture;
		this.heavyPosture = heavyPosture;
		this.heavy = heavy;
	}

	/** The others need both hands. */
	public boolean allowsShield() {
		return this == SWORD || this == SPEAR;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static WeaponKind parse(String id) {
		return valueOf(id.toUpperCase(Locale.ROOT));
	}
}
