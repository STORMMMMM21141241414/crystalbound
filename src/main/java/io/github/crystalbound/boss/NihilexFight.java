package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.List;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.core.particles.ParticleTypes;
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

	static final List<Attack> CALM = List.of(from(Move.GAZE, 4, 6), everywhere(Move.HANDS, 4), everywhere(Move.GRAVITY, 3));
	static final List<Attack> ANGRY = List.of(from(Move.GAZE, 4, 6), everywhere(Move.HANDS, 4), everywhere(Move.GRAVITY, 3), everywhere(Move.SWAP, 4));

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
			case HANDS -> hands(level, age);
			case GRAVITY -> gravity(level, age);
			case SWAP -> swap(level, age);
			case ECLIPSE -> eclipse(level, age);
			default -> { }
		}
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
