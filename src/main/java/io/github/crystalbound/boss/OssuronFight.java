package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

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
		/** Takes another bone, and fights in another way with it. */
		NEWARM(76),
		/** Its arm lies on the ground like a stair to its heart, until it shakes everybody off. */
		SHAKE(170),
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

	static final List<Attack> ATTACKS = List.of(close(Move.CLUB, 4, 11), close(Move.SWEEP, 4, 8), everywhere(Move.STOMP, 3), from(Move.THROW, 4, 8), everywhere(Move.NEWARM, 3), new Attack(Move.SHAKE, 4, 4, 24, false));

	/** What it holds in its left hand, see {@link Boss#form()}. */
	public static final int SCYTHE = 1;
	public static final int MAUL = 2;
	private static final int STEPS = 6;
	private static final int LAID = 30;
	private static final int HEART_HITS = 3;

	/** How long the arm lies still. */
	private int still() {
		return boss.enraged() ? 104 : 136;
	}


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

	/** The bones of its arm rise to the chest, one after the other. */
	private Vec3 stair(int i) {
		return ahead(10.2 - i * 1.55, 1.2).add(0, 0.2 + i * 0.95, 0);
	}

	private void shake(ServerLevel level, int age) {
		if (age < 12) {
			face(12);
		}
		if (age == 12) {
			BossEffect.circle(boss, ground(ahead(8.6, 1.2)), 3.4F, LAID - 12, medium());
		}
		if (age == LAID) {
			boss.sound(ModSounds.SHOCKWAVE, 1);
			hint(level, "ossuron.climb");
			for (int i = 0; i < STEPS; i++) {
				thing(ArenaThing.Look.BONE, stair(i), boss.getYRot(), 160).numbered(i, 0);
			}
			ArenaThing heart = thing(ArenaThing.Look.HEART, ahead(1.9, 0.6).add(0, 5.9, 0), boss.getYRot(), 160).numbered(0, HEART_HITS);
			heart.onHit((player, source, damage) -> {
				if (source.getDirectEntity() != player) {
					// The ribs keep arrows off.
					heart.sound(SoundEvents.BONE_BLOCK_HIT, 1, 0.8F);
					return false;
				}
				boss.sound(ModSounds.HEARTBEAT, 1.4F);
				chip(0.03);
				if (--heart.hits <= 0) {
					clear(level, ArenaThing.Look.BONE);
					heart.vanish(level, true);
					overwhelm();
				}
				return true;
			});
		}
		int end = still();
		if (age >= end - 24 && age < end && age % 4 == 0) {
			// Trembles before it throws them off.
			boss.sound(SoundEvents.BONE_BLOCK_BREAK, 0.5F + (age - end + 24) / 40F);
			things(ArenaThing.Look.BONE).forEach(bone -> puff(level, bits(Blocks.BONE_BLOCK), bone.position().add(0, 0.9, 0), 4, 0.8, 0.05));
		}
		if (age == end) {
			List<ArenaThing> bones = things(ArenaThing.Look.BONE);
			for (LivingEntity victim : victims(level)) {
				if (bones.stream().anyMatch(bone -> bone.holds(victim)) || victim.getY() > home.y + 1.5 && flat(victim.position().subtract(boss.position())) < 11) {
					boss.strike(level, victim, medium(), 2.6, true);
				}
			}
			boss.sound(ModSounds.SWIPE, 0.4F);
			clear(level, ArenaThing.Look.HEART);
			bones.forEach(bone -> bone.vanish(level, true));
			BossEffect.ring(boss, waveGround(boss.position()), 0.6F, 26, 4, light());
		}
	}

	private void pick(ServerLevel level, int age) {
		if (age == 20) {
			puff(level, bits(Blocks.BONE_BLOCK), ahead(4, -1).add(0, 1, 0), 60, 0.8, 0.15);
			boss.sound(SoundEvents.BONE_BLOCK_BREAK, 0.5F);
			boss.setForm(boss.form() == SCYTHE ? MAUL : boss.form() == MAUL ? SCYTHE : 1 + random().nextInt(2));
			hint(level, boss.form() == SCYTHE ? "ossuron.scythe" : "ossuron.maul");
		}
		if (age == 26) {
			// Tries it out at once.
			BossEffect.circle(boss, ground(ahead(5.5, -1)), 4.4F, 22, medium());
		}
		if (age == 48) {
			boss.sound(ModSounds.SWIPE, 0.5F);
			extra(level);
		}
	}

	/** What the bone in its left hand adds to a blow. */
	private void extra(ServerLevel level) {
		if (boss.form() == SCYTHE) {
			// Reaches far around it, and has to be jumped over.
			BossEffect.wave(boss, waveGround(boss.position()), 0.9F, boss.enraged() ? 20 : 15, 6, light());
		} else if (boss.form() == MAUL) {
			// Breaks the ground in a line.
			for (int i = 0; i < (boss.enraged() ? 5 : 3); i++) {
				BossEffect.circle(boss, ground(ahead(10 + i * 4, 0)), 2.7F, 12 + i * 5, light()).tell(Tell.ARENA);
			}
		}
	}

	@Override
	protected void always(ServerLevel level) {
		if (boss.move() != Move.SHAKE) {
			clear(level, ArenaThing.Look.BONE);
			clear(level, ArenaThing.Look.HEART);
		}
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
				if (age == 26) {
					extra(level);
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
				if (age == 24) {
					extra(level);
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
			case NEWARM -> pick(level, age);
			case SHAKE -> shake(level, age);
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
