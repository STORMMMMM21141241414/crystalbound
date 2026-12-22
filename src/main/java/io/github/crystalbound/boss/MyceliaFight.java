package io.github.crystalbound.boss;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Fills the ground with spores and calls her children. From half health they heal her until somebody defeats them. */
public final class MyceliaFight extends BeastFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(110),
		/** Three clouds of spores that stay on the ground. */
		SPORES(72),
		/** Roots break out of the ground in a line. */
		ROOTS(72),
		CHILDREN(60),
		/** Bows down with its heavy cap. */
		SLAM(54),
		BLOOM(110),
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
			return this == SLAM;
		}
	}

	private static final int MOST_CHILDREN = 3;
	private static final int[] PUFFS = {22, 34, 46};

	static final List<Attack> ATTACKS = List.of(close(Move.SLAM, 5, 8), from(Move.SPORES, 4, 0), from(Move.ROOTS, 4, 0));
	private static final Attack CHILDREN = everywhere(Move.CHILDREN, 3);

	MyceliaFight(Beast boss) {
		super(boss);
	}

	@Override
	protected BossMove big() {
		return Move.BLOOM;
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
		return 5;
	}

	@Override
	protected List<Attack> attacks() {
		return children() < MOST_CHILDREN ? Stream.concat(ATTACKS.stream(), Stream.of(CHILDREN)).toList() : ATTACKS;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.17 : 0.12;
	}

	@Override
	protected double stride() {
		return 1.6;
	}

	@Override
	protected void afterHit(LivingEntity victim) {
		victim.addEffect(new MobEffectInstance(MobEffects.POISON, 50, 0));
	}

	private List<Sporeling> all() {
		return boss.level().getEntitiesOfClass(Sporeling.class, boss.getBoundingBox().inflate(60), child -> child.isAlive() && child.isChildOf(boss));
	}

	private int children() {
		return all().size();
	}

	/** From half health the children heal her until somebody defeats them. */
	@Override
	protected void always(ServerLevel level) {
		if (!boss.enraged() || boss.tickCount % 20 != 0 || boss.getHealth() >= boss.getMaxHealth()) {
			return;
		}
		for (Sporeling child : all()) {
			boss.heal(1.5F);
			Vec3 start = child.getBoundingBox().getCenter();
			Vec3 way = boss.position().add(0, 5, 0).subtract(start);
			for (int i = 0; i < 12; i++) {
				Vec3 p = start.add(way.scale(i / 12.0));
				level.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.x, p.y, p.z, 1, 0.1, 0.1, 0.1, 0);
			}
		}
	}

	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case SPORES -> spores(level, age);
			case ROOTS -> roots(age);
			case CHILDREN -> {
				if (age == 24) {
					boss.sound(ModSounds.MYCELIA_ROAR, 1.5F);
					birth(level, boss.enraged() ? 3 : 2);
				}
			}
			case SLAM -> {
				if (age < 5) {
					face(12);
				}
				if (age == 6) {
					BossEffect.blow(boss, waveGround(ahead(4.2, 0)), 3.8F, 18, medium());
				}
			}
			case BLOOM -> bloom(level, age);
			default -> { }
		}
	}

	private void birth(ServerLevel level, int count) {
		for (int i = children(); i < MOST_CHILDREN + 1 && count > 0; i++, count--) {
			Sporeling child = ModEntities.SPORELING.create(level, EntitySpawnReason.MOB_SUMMONED);
			Vec3 spot = ground(around(boss.position(), 5, 8));
			child.snapTo(spot.x, spot.y + 0.2, spot.z, random().nextFloat() * 360, 0);
			child.belongTo(boss, target);
			level.addFreshEntity(child);
			level.sendParticles(ParticleTypes.WARPED_SPORE, spot.x, spot.y + 1, spot.z, 40, 0.6, 0.8, 0.6, 0.1);
		}
	}

	private void spores(ServerLevel level, int age) {
		face(4);
		for (int puff : PUFFS) {
			if (age != puff) {
				continue;
			}
			boss.sound(ModSounds.SPORE_STRIKE, 1.2F);
			for (LivingEntity victim : victims(level)) {
				lob(boss.position(), victim.position(), 3, 25, 100, light());
				for (int i = boss.enraged() ? 3 : 2; i > 0; i--) {
					lob(boss.position(), around(victim.position(), 7, 14), 3, 28, 100, light());
				}
			}
		}
	}

	private void roots(int age) {
		face(5);
		if (age != 4 && age != 16 && age != 28) {
			return;
		}
		float length = (float) Math.min(44, Math.max(20, distance() + 8));
		int side = boss.enraged() ? 1 : 0;
		for (int i = -side; i <= side; i++) {
			BossEffect.line(boss, ground(boss.position()), yawTo(spot()) + i * 32, length, 2.8F, 18, medium());
		}
	}

	private void bloom(ServerLevel level, int age) {
		if (age == 14) {
			BossEffect.circle(boss, ground(boss.position()), 12, 46, heavy(), true);
		}
		if (age == 60) {
			boss.roar(1);
			birth(level, MOST_CHILDREN + 1);
		}
		if (age >= 60 && age <= 84 && age % 6 == 0) {
			for (int i = 0; i < 5; i++) {
				double angle = Math.toRadians(age * 13 + i * 72);
				double radius = 10 + (age - 60) * 0.7;
				lob(boss.position(), boss.position().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius), 3, 30, 120, light());
			}
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return move == Move.ROOTS && age == 20 ? 1 : move == Move.BLOOM && age > 22 && age < 60 && age % 5 == 0 ? 0.6F : 0;
	}
}
