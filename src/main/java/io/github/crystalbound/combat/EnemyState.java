package io.github.crystalbound.combat;

import net.minecraft.server.level.ServerPlayer;

/** Posture of an enemy. Lives only as long as the enemy is loaded. */
public final class EnemyState {
	final double max;
	double posture;
	int staggered;
	int sinceHit;
	int bleeding;
	/** Damage each second while it bleeds. */
	double wound;
	ServerPlayer woundedBy;
	/** Until this tick of its life it takes more damage. */
	int marked;

	/** Until this tick of its life it sees nobody. */
	int blind;
	/** Ticks it can do nothing, but is not hurt more. */
	int held;
	/** From this tick of its life a bubble can catch it again. */
	int bubble;

	EnemyState(double max) {
		this.max = max;
		posture = max;
	}

	/** Percent for the bar, negative while staggered. */
	int shown() {
		return staggered > 0 ? -staggered : (int) Math.ceil(posture / max * 100);
	}
}
