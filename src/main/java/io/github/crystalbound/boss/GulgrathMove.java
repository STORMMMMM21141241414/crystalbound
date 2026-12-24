package io.github.crystalbound.boss;

/** Everything Gulgrath can do. The lengths in ticks are the same as in tools/boss_anims.py. */
public enum GulgrathMove implements BossMove {
	/** Crouches, crawls and looks around, without a keyframe animation. */
	IDLE(0),
	AWAKEN(110),
	ROAR(60),
	DEATH(120),
	/** Snaps at whoever is right in front of its maw, or was pulled there. */
	CHOMP(38),
	/** The tongue shoots out along a line and pulls back whoever it hits. */
	TONGUE(58),
	/** Jumps onto its target and lands on its belly, which sends out a wave. */
	SLAM(68),
	/** Inflates its throat and spits three times. */
	SPIT(82),
	/** Breathes in. Whoever ends up in its maw has to strike its heart from the inside. */
	SWALLOW(236),
	/** Mud that holds on, and bubbles of gas that its tongue should not touch. */
	MUD(92),
	// From half health
	BURROW(36),
	/** Only shrine and lantern stick out of the ground and run after the target. */
	TUNNEL(20),
	ERUPT(66),
	/** Out of breath after the big attack. */
	DAZED(90);

	private final int length;

	GulgrathMove(int length) {
		this.length = length;
	}

	@Override
	public int length(BossKind kind) {
		return length;
	}

	@Override
	public boolean loops() {
		return this == IDLE || this == TUNNEL;
	}

	@Override
	public boolean helpless() {
		return this == DAZED;
	}

	@Override
	public boolean blow() {
		return this == CHOMP || this == SLAM || this == ERUPT || this == TUNNEL;
	}

	@Override
	public boolean airborne() {
		return this == AWAKEN || this == SLAM || this == BURROW || this == TUNNEL || this == ERUPT;
	}
}
