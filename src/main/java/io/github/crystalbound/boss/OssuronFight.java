package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.List;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

/** Slow and heavy: every blow shows itself long before. From half health its bones are hard, but its chest opens. */
public final class OssuronFight extends BeastFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(110),
		CLUB(60),
		SWEEP(50),
		/** Left foot, right foot, a wave each. */
		STOMP(70),
		/** Throws a bone in a high arc. */
		THROW(58),
		/** The chest opens, and with every beat of the heart the ground breaks near or far. */
		HEART(140),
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
			return this == CLUB || this == SWEEP || this == STOMP;
		}
	}

	private static final int[] BEATS = {40, 62, 84, 106};

	static final List<Attack> ATTACKS = List.of(close(Move.CLUB, 4, 11), close(Move.SWEEP, 4, 8), everywhere(Move.STOMP, 3), from(Move.THROW, 4, 8));

	OssuronFight(Beast boss) {
		super(boss);
	}

	@Override
	protected BossMove big() {
		return Move.HEART;
	}

	@Override
	protected BossMove dazed() {
		return Move.DAZED;
	}

	@Override
	protected double wantedDistance() {
		return 7;
	}

	@Override
	protected double headHeight() {
		return 11;
	}

	@Override
	protected List<Attack> attacks() {
		return ATTACKS;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.27 : 0.2;
	}

	@Override
	protected double stride() {
		return 5;
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.CLUB || move == Move.THROW;
	}

	/** From half health its bones are hard, and only the open heart is weak. */
	@Override
	protected double damageFactor(DamageSource source) {
		if (!boss.enraged() || boss.move() == Move.DAZED) {
			return 1;
		}
		return boss.move() == Move.HEART ? 1.6 : 0.65;
	}

	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case CLUB -> {
				if (age < 8) {
					face(12);
				}
				if (age == 8) {
					BossEffect.blow(boss, waveGround(ahead(6.4, 1)), 4, 18, heavy());
				}
				if (age == 23) {
					boss.sound(ModSounds.SWIPE, 0.5F);
				}
			}
			case SWEEP -> {
				if (age < 5) {
					face(12);
				}
				if (age == 5) {
					BossEffect.circle(boss, ground(ahead(3.4, 0)), 6.4F, 19, medium());
				}
				if (age == 21) {
					boss.sound(ModSounds.SWIPE, 0.6F);
				}
			}
			case STOMP -> {
				if (age == 6 || age == 28) {
					BossEffect.blow(boss, waveGround(ahead(1, age == 6 ? -1.7 : 1.7)), 4, 14, medium());
				}
				if (age == 20 || age == 42) {
					BossEffect.wave(boss, waveGround(boss.position()), 0.6F, 30, 0, light());
				}
			}
			case THROW -> {
				if (age < 24) {
					face(8);
				}
				if (age == 25) {
					boss.sound(ModSounds.SWIPE, 0.5F);
					for (LivingEntity victim : victims(level)) {
						lob(ahead(4.3, -0.5), victim.position(), 3.8F, 22, 1, medium());
						if (boss.enraged()) {
							lob(ahead(4.3, -0.5), around(victim.position(), 7, 10), 3.8F, 26, 1, medium());
							lob(ahead(4.3, -0.5), around(victim.position(), 7, 10), 3.8F, 30, 1, medium());
						}
					}
				}
			}
			case HEART -> heart(age);
			default -> { }
		}
	}

	private void heart(int age) {
		if (age == 26) {
			boss.roar(0.9F);
		}
		for (int i = 0; i < BEATS.length; i++) {
			if (age == BEATS[i] - 24) {
				// Near, far, near, far.
				BossEffect.donut(boss, ground(boss.position()), i % 2 == 0 ? 0 : 9, i % 2 == 0 ? 11 : 34, 24, medium(), true);
			}
			if (age == BEATS[i] - 4) {
				boss.sound(ModSounds.HEARTBEAT, 1);
			}
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return move == Move.STOMP && (age == 20 || age == 42) ? 1.6F : 0;
	}
}
