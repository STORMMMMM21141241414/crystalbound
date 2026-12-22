package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.List;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** Fire on the ground takes the room to stand. From half health its crust breaks: it is faster then, but takes more damage. */
public final class CindrakFight extends BeastFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(110),
		/** Fire over everything in front of it. */
		BREATH(76),
		/** Turns around once with its tail stretched out. */
		TAIL(48),
		/** Spits lava into the sky. */
		RAIN(84),
		LUNGE(64),
		/** Its crust bursts. */
		MELTDOWN(120),
		DAZED(DAZED_TICKS);

		private final int length;

		Move(int length) {
			this.length = length;
		}

		@Override
		public int length(BossKind kind) {
			return length;
		}

		@Override
		public boolean blow() {
			return this == TAIL || this == LUNGE;
		}
	}

	static final List<Attack> ATTACKS = List.of(new Attack(Move.TAIL, 5, 0, 9, true), new Attack(Move.BREATH, 4, 4, 22, false), from(Move.RAIN, 3, 0), from(Move.LUNGE, 4, 6),
			new Attack(Move.LUNGE, 1, 0, 6, false));

	CindrakFight(Beast boss) {
		super(boss);
	}

	@Override
	protected BossMove big() {
		return Move.MELTDOWN;
	}

	@Override
	protected BossMove dazed() {
		return Move.DAZED;
	}

	@Override
	protected double wantedDistance() {
		return 8;
	}

	@Override
	protected double headHeight() {
		return 3;
	}

	@Override
	protected List<Attack> attacks() {
		return ATTACKS;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.3 : 0.15;
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.LUNGE || move == Move.TAIL;
	}

	@Override
	protected boolean mirrors(BossMove move) {
		return move == Move.BREATH;
	}

	/** Without its crust it is faster, but also softer. */
	@Override
	protected double damageFactor(DamageSource source) {
		return boss.enraged() ? 1.25 : 1;
	}

	@Override
	protected void afterHit(LivingEntity victim) {
		victim.igniteForSeconds(3);
	}

	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case BREATH -> {
				if (age < 7) {
					face(14);
				}
				if (age == 7) {
					BossEffect.jet(boss, ground(ahead(EffectMath.jet(boss.bossKind()).pivot(), 0)), boss.getYRot(), 19, 30, medium());
					boss.sound(ModSounds.BREATH_CHARGE, 0.9F);
				}
			}
			case TAIL -> {
				if (age == 4) {
					BossEffect.circle(boss, ground(boss.position()), 8, 20, medium());
				}
				if (age == 20) {
					boss.sound(ModSounds.SWIPE, 0.6F);
				}
			}
			case RAIN -> rain(level, age);
			case LUNGE -> lunge(level, age);
			case MELTDOWN -> meltdown(age);
			default -> { }
		}
	}

	private void rain(ServerLevel level, int age) {
		face(3);
		if (age == 22) {
			boss.roar(1.2F);
		}
		if (age < 24 || age > 62 || age % (boss.enraged() ? 5 : 7) != 0) {
			return;
		}
		for (LivingEntity victim : victims(level)) {
			lob(ahead(3.4, 0), victim.position(), 2.5F, 26, 70, light());
			lob(ahead(3.4, 0), around(victim.position(), 6, 13), 2.5F, 30, 70, light());
		}
	}

	private void lunge(ServerLevel level, int age) {
		if (age < 12) {
			face(14);
		}
		if (age == 12) {
			aim(5, 5.5F, 15);
		}
		if (age == 26) {
			boss.sound(ModSounds.CINDRAK_ROAR, 1.5F);
		}
		if (rushing(age, 27, 42)) {
			rush(level, 3, 2.9, medium());
		}
		if (age == 41) {
			boss.sound(ModSounds.BITE, 0.8F);
		}
	}

	private void meltdown(int age) {
		if (age == 16) {
			BossEffect.circle(boss, ground(boss.position()), 11, 44, heavy(), true);
			boss.sound(ModSounds.BREATH_CHARGE, 0.6F);
		}
		if (age == 60) {
			boss.roar(0.8F);
			BossEffect.ring(boss, waveGround(boss.position()), 0.6F, 36, 0, light());
		}
		if (age >= 64 && age <= 96 && age % 4 == 0) {
			// Rains down in a spiral with room to walk between the arms.
			for (int arm = 0; arm < 3; arm++) {
				double angle = age * 0.11 + arm * Math.PI * 2 / 3;
				double radius = 7 + (age - 64) * 0.75;
				lob(boss.position(), boss.position().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius), 2.6F, 28, 80, light());
			}
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return move == Move.MELTDOWN && age > 20 && age < 60 && age % 4 == 0 ? age / 60F : 0;
	}
}
