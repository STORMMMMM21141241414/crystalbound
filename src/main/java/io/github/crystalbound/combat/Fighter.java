package io.github.crystalbound.combat;

import io.github.crystalbound.core.CombatMath;

/** What the server remembers about a player in a fight. */
public final class Fighter {
	/** Hits of the running combo. */
	int combo;
	int lastHit = -1000;
	int lastCast = -1000;
	/** Whether the blow on its way has the full strength of the weapon. */
	boolean full;
	/** Set while a heavy hit is dealt. */
	boolean heavy;
	int chargeStart = -1000;

	double posture = CombatMath.MAX_POSTURE;
	int lastBlock = -1000;
	boolean raised;
	int raisedAt = -1000;
	int loweredAt = -1000;
	/** Whether raising the shield this time can be perfect. */
	boolean fresh;
}
