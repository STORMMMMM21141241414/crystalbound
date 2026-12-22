package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.List;

import net.minecraft.world.phys.Vec3;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;

/** Straight lines and cold. In its blizzard only a pillar protects. */
public final class HrimgardFight extends BeastFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(110),
		CHARGE(96),
		/** Frost out of its trunk. */
		BREATH(84),
		/** Throws up whoever stands in front of it. */
		TUSKS(52),
		/** Three times splinters of ivory. */
		SHARDS(76),
		STOMP(62),
		/** A snowstorm that only a pillar keeps off. */
		BLIZZARD(180),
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
			return this == TUSKS || this == STOMP || this == CHARGE;
		}
	}

	private static final int CHARGE_START = 30;
	private static final int CHARGE_END = 68;
	private static final int BURST = 140;

	/** Blocks between two shards where the target stands. */
	private static final double GAP = 4.6;
	static final List<Attack> ATTACKS = List.of(close(Move.TUSKS, 4, 9), everywhere(Move.STOMP, 3), new Attack(Move.BREATH, 4, 6, 26, false), from(Move.SHARDS, 3, 8), from(Move.CHARGE, 4, 10));

	HrimgardFight(Beast boss) {
		super(boss);
	}

	@Override
	protected BossMove big() {
		return Move.BLIZZARD;
	}

	@Override
	protected BossMove dazed() {
		return Move.DAZED;
	}

	@Override
	protected double wantedDistance() {
		return 9;
	}

	@Override
	protected double headHeight() {
		return 8;
	}

	@Override
	protected List<Attack> attacks() {
		return ATTACKS;
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.CHARGE || move == Move.TUSKS;
	}

	@Override
	protected boolean mirrors(BossMove move) {
		return move == Move.BREATH;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.24 : 0.17;
	}

	@Override
	protected void afterHit(LivingEntity victim) {
		victim.setTicksFrozen(Math.max(victim.getTicksFrozen(), 200));
		victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1));
	}

	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case CHARGE -> {
				if (age < 8) {
					face(12);
				}
				if (age == 8) {
					aim(14, 6.5F, 24);
				}
				if (age == 24) {
					boss.sound(ModSounds.HRIMGARD_ROAR, 1.3F);
				}
				if (rushing(age, CHARGE_START, CHARGE_END)) {
					rush(level, 3.5, 3.5, heavy());
				}
			}
			case BREATH -> {
				if (age < 8) {
					face(12);
				}
				if (age == 8) {
					BossEffect.jet(boss, ground(ahead(EffectMath.jet(boss.bossKind()).pivot(), 0)), boss.getYRot(), 19, 37, medium());
					boss.sound(ModSounds.BREATH_CHARGE, 1.3F);
				}
			}
			case TUSKS -> tusks(level, age);
			case SHARDS -> {
				if (age < 6 || age == 25 || age == 45) {
					face(20);
				}
				// The next marks wait until the last shards have passed.
				if (age == 6 || age == 26 || age == 46) {
					boss.sound(ModSounds.FROST_WARNING, 1.2F);
					Vec3 trunk = ahead(6, 0).add(0, 4.2, 0);
					// Close to the boss the shards spread more, so that there is always a gap to stand in.
					double angle = 2 * Math.toDegrees(Math.asin(Math.min(0.5, GAP / 2 / Math.max(1, flat(spot().subtract(trunk))))));
					lanes(trunk, boss.enraged() ? 5 : 3, Math.max(16, angle), 14);
				}
				if (age == 20 || age == 40 || age == 60) {
					boss.sound(ModSounds.FROST_STRIKE, 1.3F);
					shoot(1.6F, light());
				}
			}
			case STOMP -> {
				if (age == 6) {
					BossEffect.circle(boss, ground(ahead(1.5, 0)), 5.5F, 20, medium());
				}
				if (age == 26) {
					BossEffect.ring(boss, waveGround(boss.position()), 0.6F, 28, 0, light());
				}
			}
			case BLIZZARD -> {
				if (age == 4) {
					BossEffect.nova(boss, ground(boss.position()).add(0, BossEffect.NOVA_UP, 0), 75, BURST - 4, heavy() * 1.4F);
				}
				if (age == 26) {
					boss.roar(0.8F);
				}
			}
			default -> { }
		}
	}

	private void tusks(ServerLevel level, int age) {
		if (age < 6) {
			face(12);
		}
		if (age == 6) {
			to = ground(ahead(6.4, 0));
			BossEffect.blow(boss, waveGround(to), 4, 18, medium());
		}
		if (age == 24) {
			for (LivingEntity victim : victims(level)) {
				if (boss.canHit(victim) && !victim.isBlocking() && flat(victim.position().subtract(to)) <= 4 + victim.getBbWidth() / 2) {
					victim.push(0, 0.6, 0);
					victim.hurtMarked = true;
				}
			}
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		if (move == Move.CHARGE) {
			return age > 6 && age < 28 && age % 6 == 0 ? 0.5F : age >= CHARGE_START && age < CHARGE_END && age % 5 == 0 ? 1.3F : 0;
		}
		return move == Move.BLIZZARD && age == BURST ? 2 : move == Move.STOMP && age == 26 ? 1.5F : 0;
	}
}
