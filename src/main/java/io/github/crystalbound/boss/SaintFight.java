package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import io.github.crystalbound.story.last.Faithful;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The human in front of the last gate. He fights as fast as another player and calls others to help him. From half of his health on the
 * power is too much for him: his attacks are stronger, miss more often, and some of them hurt himself.
 */
public final class SaintFight extends BeastFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(150),
		/** Three quick cuts with a blade of light. */
		STRIKE(50),
		/** Two fans of star shards. */
		SHARDS(56),
		/** Is suddenly beside its target. */
		STEP(44),
		/** Pulls somebody towards him who does not leave the lane, and strikes. */
		PULL(64),
		/** Nothing gets through the light, and then it bursts. */
		SHIELD(70),
		CALL(60),
		/** Stars fall everywhere, on him as well. */
		OVERLOAD(140),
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
			return this == STRIKE || this == STEP;
		}
	}

	private static final Attack STRIKE = close(Move.STRIKE, 5, 6);
	private static final Attack SHARDS = from(Move.SHARDS, 4, 3);
	private static final Attack STEP = everywhere(Move.STEP, 3);
	private static final Attack PULL = new Attack(Move.PULL, 4, 5, 15, false);
	private static final Attack SHIELD = close(Move.SHIELD, 2, 7);
	private static final Attack CALL = new Attack(Move.CALL, 5, 0, FAR, false);
	static final List<Attack> ATTACKS = List.of(STRIKE, SHARDS, STEP, PULL, SHIELD);
	private static final int CALLS = 3;
	/** The forecourt before the gate, from the place where he waits. */
	private static final double WIDE = 27;
	private static final double DEEP = 4.5;
	private static final int PULL_TICK = 30;
	private static final double LANE = 1.4;
	/** What the starlight takes from him. */
	private static final float BURN = 9;

	private int calls;
	private int quiet;
	private Vec3 lane = Vec3.ZERO;

	SaintFight(Beast boss) {
		super(boss);
	}

	@Override
	protected BossMove big() {
		return Move.OVERLOAD;
	}

	@Override
	protected BossMove dazed() {
		return Move.DAZED;
	}

	@Override
	protected double wantedDistance() {
		return 2.4;
	}

	@Override
	protected double headHeight() {
		return 1.6;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.33 : 0.28;
	}

	@Override
	protected double stride() {
		return 0;
	}

	@Override
	protected double steps(double radius) {
		return 0;
	}

	@Override
	protected Vec3 inside(Vec3 spot, double radius) {
		if (!arena) {
			return super.inside(spot, radius);
		}
		double x = Math.clamp(spot.x, home.x - WIDE, home.x + WIDE);
		double z = Math.clamp(spot.z, home.z - DEEP, home.z + DEEP);
		return x == spot.x && z == spot.z ? spot : new Vec3(x, spot.y, z);
	}

	@Override
	protected List<Attack> attacks() {
		if (calls >= CALLS || boss.level() instanceof ServerLevel level && Faithful.helpers(level) > 0) {
			return ATTACKS;
		}
		List<Attack> all = new ArrayList<>(ATTACKS);
		all.add(CALL);
		return all;
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.STEP;
	}

	private boolean shielded() {
		return boss.move() == Move.SHIELD && boss.moveTime(0) >= 6 && boss.moveTime(0) < 52;
	}

	@Override
	protected double damageFactor(DamageSource source) {
		if (!shielded()) {
			return 1;
		}
		boss.sound(SoundEvents.SHIELD_BLOCK.value(), 1.6F);
		return 0.1;
	}

	@Override
	protected float weight(BossMove move, int age) {
		return move == Move.SHIELD && age == 54 ? 0.9F : move == Move.PULL && age == 46 ? 0.5F : move == Move.OVERLOAD && age == 118 ? 1.4F : 0;
	}

	/** He is weaker than a true boss of his level until the starlight takes over. */
	private float strength(float damage) {
		return damage * (boss.enraged() ? 1 : 0.8F);
	}

	/** Whoever wakes up at the Rest Stone finds him as he was in the beginning. */
	@Override
	protected void always(ServerLevel level) {
		quiet = level.players().stream().anyMatch(player -> boss.canHit(player) && near(player)) ? 0 : quiet + 1;
		// More than once, because an attack that has begun may still call somebody.
		if (quiet >= 40 && quiet % 10 == 0) {
			boss.setHealth(boss.getMaxHealth());
			boss.setEnraged(false);
			signatures = 0;
			calls = 0;
			Faithful.dismiss(level);
		}
	}

	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		if (age == 0 && boss.enraged() && move != Move.OVERLOAD && random().nextInt(3) == 0) {
			burn(level);
		}
		switch ((Move) move) {
			case STRIKE -> strike(age);
			case SHARDS -> shards(age);
			case STEP -> step(level, age);
			case PULL -> pull(level, age);
			case SHIELD -> shield(age);
			case CALL -> call(level, age);
			case OVERLOAD -> overload(level, age);
			default -> { }
		}
	}

	/** Never kills him. */
	private void burn(ServerLevel level) {
		if (boss.getHealth() > BURN * 2) {
			boss.setHealth(boss.getHealth() - BURN);
			boss.sound(ModSounds.SAINT_HURT, 1.1F);
			level.sendParticles(ParticleTypes.END_ROD, true, true, boss.getX(), boss.getY() + 1.1, boss.getZ(), 30, 0.3, 0.5, 0.3, 0.12);
		}
	}

	private void strike(int age) {
		if (age < 10 || age > 13 && age < 20 || age > 22 && age < 31) {
			face(10);
			if (distance() > 1.9) {
				step(spot().subtract(boss.position()), 0.3);
			}
		}
		if (age == 3 || age == 12) {
			BossEffect.blow(boss, ground(ahead(2.1, 0)), 2.7F, 9, strength(light()));
		}
		if (age == 22) {
			BossEffect.circle(boss, ground(ahead(2.4, 0)), 3, 11, strength(medium()));
		}
	}

	private void shards(int age) {
		if (age < 14 || age > 18 && age < 30) {
			face(8);
		}
		if (age == 2 || age == 18) {
			// More of them, but nobody knows where they go.
			boolean wild = boss.enraged();
			lanes(boss.position().add(0, 1.4, 0), wild ? 5 : 3, wild ? 15 + random().nextInt(7) : 11, 14);
		}
		if (age == 16 || age == 32) {
			shoot(1.1F, strength(light()));
		}
	}

	private void step(ServerLevel level, int age) {
		if (age == 10) {
			glimmer(level);
			Vec3 spot = inside(around(spot(), 2, boss.enraged() ? 4 : 2.6), WALK_RADIUS);
			boss.setPos(spot.x, boss.getY(), spot.z);
			turn(yawTo(spot()), 360);
		}
		if (age == 14) {
			glimmer(level);
			BossEffect.blow(boss, ground(ahead(2, 0)), 2.7F, 14, strength(medium()));
		}
		if (age > 10 && age < 22) {
			face(12);
		}
	}

	private void glimmer(ServerLevel level) {
		level.sendParticles(ParticleTypes.END_ROD, true, true, boss.getX(), boss.getY() + 1, boss.getZ(), 40, 0.3, 0.8, 0.3, 0.08);
		level.playSound(null, boss.getX(), boss.getY(), boss.getZ(), SoundEvents.ENDERMAN_TELEPORT, boss.getSoundSource(), 2, 1.7F);
	}

	private void pull(ServerLevel level, int age) {
		if (age < 12) {
			face(10);
		}
		if (age == 12) {
			lane = forward(boss.getYRot());
			BossEffect.line(boss, ground(boss.position()), boss.getYRot(), 16, (float) LANE * 2, PULL_TICK - 12, 0);
		}
		if (age == PULL_TICK) {
			for (LivingEntity victim : victims(level)) {
				Vec3 way = victim.position().subtract(boss.position()).multiply(1, 0, 1);
				double along = way.dot(lane);
				if (boss.canHit(victim) && along > 0 && along < 16 && way.subtract(lane.scale(along)).length() < LANE + victim.getBbWidth() / 2) {
					double pull = Math.min(2.6, Math.max(0, along - 2) * 0.24);
					victim.setDeltaMovement(-lane.x * pull, 0.32, -lane.z * pull);
					victim.hurtMarked = true;
					level.sendParticles(ParticleTypes.REVERSE_PORTAL, true, true, victim.getX(), victim.getY() + 1, victim.getZ(), 40, 0.3, 0.6, 0.3, 0.2);
				}
			}
			boss.sound(ModSounds.COSMOS_WARNING, 1.6F);
		}
		if (age == PULL_TICK + 1) {
			BossEffect.circle(boss, ground(ahead(1.6, 0)), 3.4F, 15, strength(medium()));
		}
	}

	private void shield(int age) {
		if (age < 38) {
			face(5);
		}
		if (age == 34) {
			BossEffect.circle(boss, ground(boss.position()), boss.enraged() ? 6 : 5, 20, strength(medium()), true);
		}
	}

	private void call(ServerLevel level, int age) {
		if (age == 20) {
			boss.sound(ModSounds.SAINT_ROAR, 1.2F);
			calls++;
			Faithful.help(level, boss.position(), target, calls);
		}
	}

	private void overload(ServerLevel level, int age) {
		if (age < 28 && flat(boss.position().subtract(home)) > 1) {
			step(home.subtract(boss.position()), Math.max(0.35, flat(boss.position().subtract(home)) / 20));
		}
		if (age == 30) {
			boss.sound(ModSounds.SAINT_ROAR, 0.8F);
		}
		if (age >= 34 && age <= 100 && age % 6 == 0) {
			victims(level).forEach(victim -> {
				lob(boss.position(), age % 12 == 0 ? victim.position() : around(victim.position(), 2, 9), 2.6F, 30, 0, light());
				lob(boss.position(), around(home, 3, 20), 2.6F, 30, 0, light());
			});
		}
		if (age == 40 || age == 80) {
			boolean near = age == 40;
			BossEffect.donut(boss, ground(boss.position()), near ? 0 : 6, near ? 6 : 15, 30, medium(), true);
		}
		if (age > 40 && age % 24 == 0) {
			burn(level);
		}
	}
}
