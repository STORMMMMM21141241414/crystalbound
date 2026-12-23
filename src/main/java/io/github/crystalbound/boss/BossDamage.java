package io.github.crystalbound.boss;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Mob;

/** A hit by a boss or a Brute of the cult. {@link #unblockable()}: its mark was red, so a shield does not help. */
public final class BossDamage extends DamageSource {
	private final boolean unblockable;

	public BossDamage(Mob boss, boolean unblockable) {
		super(boss.damageSources().mobAttack(boss).typeHolder(), boss);
		this.unblockable = unblockable;
	}

	public boolean unblockable() {
		return unblockable;
	}
}
