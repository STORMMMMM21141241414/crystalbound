package io.github.crystalbound.boss;

/** Everything a dragon can do. The lengths in ticks are the same as in tools/boss_anims.py; loops repeat until the next move. */
public enum DragonMove implements BossMove {
	/** Stands, walks and looks around, without a keyframe animation. */
	IDLE(0),
	AWAKEN(100, 104),
	ROAR(60),
	DEATH(120),
	STAGGER(90),
	// Solareth
	BREATH(84),
	FEATHERS(80),
	TAIL_WHIP(40),
	PILLARS(122),
	BITE(30),
	TAKEOFF(26),
	FLY(24),
	DIVE(16),
	LAND(26),
	/** The sun stands at its highest. Only in the shade nobody burns. */
	NOON(190),
	/** The sky burns, until dusk ends it. */
	BURNING_SKY(216),
	NOVA(150),
	// Noctyrr
	CLAWS(66),
	LEAP(68),
	CHARGE_START(30),
	CHARGE(14),
	SKID(28),
	STUNNED(100),
	STORM(98),
	LANCE(82),
	TAIL_SWEEP(40),
	/** Current runs through the wet ground. */
	SURGE(170),
	/** Hunts from the clouds. Its own broken prongs catch the lightning. */
	HUNT(210),
	OVERLOAD(200);

	private final int solareth;
	private final int noctyrr;

	DragonMove(int length) {
		this(length, length);
	}

	DragonMove(int solareth, int noctyrr) {
		this.solareth = solareth;
		this.noctyrr = noctyrr;
	}

	public int length(DragonKind kind) {
		return kind == DragonKind.SOLARETH ? solareth : noctyrr;
	}

	/** Moves before BREATH belong to both, except that Noctyrr has STUNNED in place of STAGGER. */
	public boolean belongsTo(DragonKind kind) {
		boolean sun = kind == DragonKind.SOLARETH;
		return this == STAGGER ? sun : ordinal() < STAGGER.ordinal() || ordinal() <= NOVA.ordinal() == sun;
	}

	private static DragonKind dragon(BossKind kind) {
		return kind == BossKind.SOLARETH ? DragonKind.SOLARETH : DragonKind.NOCTYRR;
	}

	@Override
	public int length(BossKind kind) {
		return length(dragon(kind));
	}

	@Override
	public boolean belongsTo(BossKind kind) {
		return belongsTo(dragon(kind));
	}

	@Override
	public boolean loops() {
		return this == IDLE || this == FLY || this == DIVE || this == CHARGE;
	}

	@Override
	public boolean helpless() {
		return this == STAGGER || this == STUNNED;
	}

	@Override
	public boolean blow() {
		return this == BITE || this == TAIL_WHIP || this == CLAWS || this == LEAP || this == TAIL_SWEEP;
	}

	@Override
	public boolean airborne() {
		return this == TAKEOFF || this == FLY || this == DIVE || this == LAND || this == NOVA || this == LEAP || this == HUNT;
	}
}
