package io.github.crystalbound.combat;

/** Posture of an enemy. Lives only as long as the enemy is loaded. */
public final class EnemyState {
	final double max;
	double posture;
	int staggered;
	int sinceHit;

	EnemyState(double max) {
		this.max = max;
		posture = max;
	}

	/** Percent for the bar, negative while staggered. */
	int shown() {
		return staggered > 0 ? -staggered : (int) Math.ceil(posture / max * 100);
	}
}
