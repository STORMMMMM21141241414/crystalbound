package io.github.crystalbound.core;

import java.util.Locale;

/** Light shields are fast and good for perfect blocks, heavy ones stop nearly everything. */
public enum ShieldKind {
	BUCKLER(0.6, 3, 0.8, 7),
	KITE(0.8, 2.5, 0.6, 5),
	TOWER(0.95, 2, 0.4, 3);

	/** Share of the damage that is stopped. */
	public final double blocked;
	/** Posture lost for each point of damage stopped. */
	public final double posture;
	/** Walking speed while blocking. */
	public final double speed;
	/** Ticks after raising the shield in which a block is perfect. */
	public final int perfectTicks;

	ShieldKind(double blocked, double posture, double speed, int perfectTicks) {
		this.blocked = blocked;
		this.posture = posture;
		this.speed = speed;
		this.perfectTicks = perfectTicks;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static ShieldKind parse(String id) {
		return valueOf(id.toUpperCase(Locale.ROOT));
	}
}
