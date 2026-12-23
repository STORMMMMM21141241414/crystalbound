package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Never stand still while it looks. From half health it changes places: then its strike waits where the shadow stood. */
public final class NihilexFight extends BeastFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(110),
		/** Whoever it looks at. */
		GAZE(88),
		/** Its four hands vanish and fall from above, one after the other. */
		HANDS(96),
		/** Pulls everybody in, then near and far. */
		GRAVITY(100),
		/** Changes the place of its target with that of its shadow. */
		SWAP(72),
		/** Its eye opens: nobody may look into it. */
		OPENEYE(110),
		/** Its eye is shut, and it only comes closer while nobody watches it. */
		CLOSEDEYE(170),
		ECLIPSE(170),
		DAZED(DAZED_TICKS);

		private final int length;

		Move(int length) {
			this.length = length;
		}

		@Override
		public int length(BossKind kind) {
			return length;
		}
	}

	private static final int ECLIPSE_START = 30;
	private static final int ECLIPSE_TICKS = 114;

	static final List<Attack> CALM = List.of(from(Move.GAZE, 4, 6), everywhere(Move.HANDS, 4), everywhere(Move.GRAVITY, 3), from(Move.OPENEYE, 4, 0), from(Move.CLOSEDEYE, 4, 5));
	static final List<Attack> ANGRY = List.of(from(Move.GAZE, 4, 6), everywhere(Move.HANDS, 4), everywhere(Move.GRAVITY, 3), everywhere(Move.SWAP, 4), from(Move.OPENEYE, 4, 0), from(Move.CLOSEDEYE, 4, 5));
	private static final int OPEN = 34;
	private static final int SHUT = 90;
	private static final int CREEP = 30;
	private static final int CAUGHT = 156;

	/** Ticks for which somebody kept it in sight. */
	private int watched;

	private LivingEntity swapped;

	NihilexFight(Beast boss) {
		super(boss);
	}

	@Override
	protected BossMove big() {
		return Move.ECLIPSE;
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
		return 4;
	}

	@Override
	protected List<Attack> attacks() {
		return boss.enraged() ? ANGRY : CALM;
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.SWAP;
	}

	@Override
	protected boolean mirrors(BossMove move) {
		return move == Move.GAZE;
	}

	@Override
	protected double stride() {
		return 0;
	}

	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case GAZE -> {
				if (age < 8) {
					face(14);
				}
				if (age == 8) {
					BossEffect.jet(boss, ground(boss.position()), boss.getYRot(), 22, 38, heavy());
					boss.sound(ModSounds.LANCE_CHARGE, 0.6F);
				}
			}
			case OPENEYE -> openEye(level, age);
			case CLOSEDEYE -> closedEye(level, age);
			case HANDS -> hands(level, age);
			case GRAVITY -> gravity(level, age);
			case SWAP -> swap(level, age);
			case ECLIPSE -> eclipse(level, age);
			default -> { }
		}
	}

	/** Whether somebody looks at its eye. */
	private boolean looks(LivingEntity who) {
		Vec3 way = boss.position().add(0, headHeight(), 0).subtract(who.getEyePosition());
		return way.lengthSqr() < 0.1 || who.getViewVector(1).dot(way.normalize()) > 0.72;
	}

	private void openEye(ServerLevel level, int age) {
		face(6);
		if (age == 4) {
			boss.sound(ModSounds.LANCE_CHARGE, 0.5F);
			hint(level, "nihilex.open");
		}
		Vec3 eye = boss.position().add(0, headHeight(), 0);
		if (age > 6 && age < OPEN && age % 3 == 0) {
			puff(level, ParticleTypes.REVERSE_PORTAL, eye, 20, 1.5, 0.1);
		}
		if (age == OPEN) {
			boss.sound(ModSounds.VOID_STRIKE, 0.6F);
		}
		if (age >= OPEN && age <= SHUT) {
			puff(level, ParticleTypes.END_ROD, eye, 5, 0.8, 0.25);
			if ((age - OPEN) % 9 == 0) {
				for (LivingEntity victim : victims(level)) {
					if (looks(victim)) {
						boss.strike(level, victim, medium(), 0, true);
						victim.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 80, 0, false, false));
						puff(level, ParticleTypes.SQUID_INK, victim.getEyePosition(), 12, 0.3, 0.02);
					}
				}
			}
			if (boss.enraged() && (age - OPEN) % 18 == 9) {
				// They have to hear what comes from behind.
				victims(level).forEach(v -> BossEffect.circle(boss, ground(v.position()), 3, 20, light()).tell(Tell.SOUND));
			}
		}
	}

	private void closedEye(ServerLevel level, int age) {
		if (age == 4) {
			watched = 0;
			boss.sound(ModSounds.VOID_WARNING, 0.5F);
			hint(level, "nihilex.closed");
		}
		if (age < CREEP || age >= CAUGHT || target == null) {
			return;
		}
		boolean seen = victims(level).stream().anyMatch(this::looks);
		if (seen) {
			watched++;
			if (age % 10 == 0) {
				puff(level, ParticleTypes.ASH, boss.position().add(0, 3, 0), 30, 1.6, 0);
			}
			return;
		}
		face(30);
		step(spot().subtract(boss.position()), boss.enraged() ? 0.75 : 0.55);
		if (age % 5 == 0) {
			boss.sound(SoundEvents.SCULK_CLICKING, 0.6F);
		}
		if (distance() < 3.6) {
			for (LivingEntity victim : victims(level)) {
				if (flat(victim.position().subtract(boss.position())) < 4.4) {
					boss.strike(level, victim, heavy(), 2.4, true);
				}
			}
			boss.sound(ModSounds.VOID_STRIKE, 0.8F);
			rest();
		}
	}

	/** Watched for so long that it gives up. */
	@Override
	protected void finish(BossMove move) {
		if (move == Move.CLOSEDEYE && watched > (CAUGHT - CREEP) * 0.55) {
			watched = 0;
			chip(0.03);
			overwhelm();
			return;
		}
		super.finish(move);
	}

	private void hands(ServerLevel level, int age) {
		face(3);
		if (age < 22 || age > 64 || (age - 22) % 14 != 0) {
			return;
		}
		boss.sound(ModSounds.VOID_WARNING, 1.3F);
		for (LivingEntity victim : victims(level)) {
			BossEffect.circle(boss, ground(victim.position()), 3.4F, 20, light());
			if (boss.enraged()) {
				BossEffect.circle(boss, ground(inside(around(victim.position(), 6.5, 9), CHARGE_RADIUS)), 3.4F, 24, light());
			}
		}
	}

	private void gravity(ServerLevel level, int age) {
		if (age == 18) {
			boss.sound(ModSounds.OVERLOAD_CHARGE, 0.7F);
		}
		if (age == 26) {
			BossEffect.circle(boss, ground(boss.position()), 8.5F, 36, heavy(), true);
		}
		if (age >= 18 && age < 54) {
			for (LivingEntity victim : victims(level)) {
				Vec3 way = boss.position().subtract(victim.position()).multiply(1, 0, 1);
				if (boss.canHit(victim) && way.length() > 3 && way.length() < 40) {
					// A sprint is faster than this, a walk is not.
					victim.setDeltaMovement(victim.getDeltaMovement().add(way.normalize().scale(0.05)));
					victim.hurtMarked = true;
				}
			}
			level.sendParticles(ParticleTypes.REVERSE_PORTAL, true, true, boss.getX(), boss.getY() + 1, boss.getZ(), 40, 9, 0.4, 9, -0.3);
		}
		if (age == 56) {
			// Long enough to run back in.
			BossEffect.donut(boss, ground(boss.position()), 8, 24, 26, medium(), true);
		}
	}

	private void swap(ServerLevel level, int age) {
		if (age == 8 && target != null) {
			swapped = target;
			// On the other side of the arena.
			Vec3 way = target.position().subtract(home).multiply(1, 0, 1);
			to = ground(inside(way.length() < 7 ? home.add(forward(boss.getYRot() + 90).scale(18)) : home.subtract(way.normalize().scale(Math.max(14, way.length()))), WALK_RADIUS));
			BossEffect.prop(boss, to, 1, 23);
			BossEffect.circle(boss, to, 4.5F, 44, heavy());
			boss.sound(ModSounds.VOID_WARNING, 0.7F);
		}
		if (age == 31 && swapped != null && boss.canHit(swapped) && near(swapped)) {
			for (Vec3 at : new Vec3[] {swapped.position(), to}) {
				level.sendParticles(ParticleTypes.REVERSE_PORTAL, true, true, at.x, at.y + 1, at.z, 70, 0.4, 0.8, 0.4, 0.2);
			}
			swapped.teleportTo(to.x, to.y + 0.1, to.z);
			boss.sound(ModSounds.VOID_STRIKE, 1.4F);
		}
	}

	private void eclipse(ServerLevel level, int age) {
		if (age == ECLIPSE_START) {
			boss.roar(0.8F);
			BossEffect.tempest(boss, ground(home), 42, ECLIPSE_TICKS, light());
		}
		if (age > 50 && age < 140 && age % 24 == 0) {
			victims(level).forEach(v -> BossEffect.circle(boss, ground(v.position()), 3.4F, 20, medium()));
		}
	}
}
