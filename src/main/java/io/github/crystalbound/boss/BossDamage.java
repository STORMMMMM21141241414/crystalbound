package io.github.crystalbound.boss;

import net.minecraft.world.damagesource.DamageSource;

/** A hit by a boss. {@link #unblockable()}: its mark was red, so a shield does not help. */
public final class BossDamage extends DamageSource {
	private final boolean unblockable;

	BossDamage(Boss boss, boolean unblockable) {
		super(boss.damageSources().mobAttack(boss).typeHolder(), boss);
		this.unblockable = unblockable;
	}

	public boolean unblockable() {
		return unblockable;
	}
}
