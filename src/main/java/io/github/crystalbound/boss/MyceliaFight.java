package io.github.crystalbound.boss;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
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
		/** Mushrooms grow over the floor and heal her. */
		BED(74),
		/** Many children, and only one of them is real. */
		DREAM(80),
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

	static final List<Attack> ATTACKS = List.of(close(Move.SLAM, 5, 8), from(Move.SPORES, 4, 0), from(Move.ROOTS, 4, 0), everywhere(Move.BED, 4));
	private static final Attack DREAM = everywhere(Move.DREAM, 4);
	private static final int MOST_SHROOMS = 14;
	private static final int DREAMED = 5;
	private static final int DREAM_TICKS = 420;

	private int dreaming;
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
		return children() == 0 && dreaming == 0 ? Stream.concat(ATTACKS.stream(), Stream.of(CHILDREN, DREAM)).toList() : children() < MOST_CHILDREN && dreaming == 0 ? Stream.concat(ATTACKS.stream(), Stream.of(CHILDREN)).toList() : ATTACKS;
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
		return family().stream().filter(child -> !child.dream()).toList();
	}

	private List<Sporeling> family() {
		return boss.level().getEntitiesOfClass(Sporeling.class, boss.getBoundingBox().inflate(60), child -> child.isAlive() && child.isChildOf(boss));
	}

	// ---- the ground belongs to her ----
	private void sprout(ServerLevel level, Vec3 at) {
		if (things(ArenaThing.Look.SHROOM).size() >= MOST_SHROOMS) {
			return;
		}
		Vec3 spot = ground(inside(at, CHARGE_RADIUS - 2));
		ArenaThing shroom = thing(ArenaThing.Look.SHROOM, spot, random().nextFloat() * 360, 1600);
		shroom.sound(SoundEvents.FUNGUS_PLACE, 1.5F, 0.7F);
		shroom.onHit((player, source, damage) -> {
			boolean fire = Combat.element(player, source) == Element.FIRE || source.getDirectEntity() != null && source.getDirectEntity().isOnFire();
			if (fire) {
				burn(level, shroom);
			} else {
				shroom.sound(SoundEvents.FUNGUS_BREAK, 1.5F, 0.8F);
				shroom.vanish(level, true);
				if (boss.enraged()) {
					// What was only cut off grows again.
					after(220, () -> sprout(level, spot));
				}
			}
			return true;
		});
	}

	/** Fire jumps from one to the next. If it frees the whole floor, she loses her strength. */
	private void burn(ServerLevel level, ArenaThing shroom) {
		if (shroom.isRemoved()) {
			return;
		}
		puff(level, ParticleTypes.FLAME, shroom.position().add(0, 0.8, 0), 40, 0.6, 0.06);
		shroom.sound(SoundEvents.FIRECHARGE_USE, 1, 0.8F);
		shroom.vanish(level, false);
		chip(0.005);
		List<ArenaThing> rest = things(ArenaThing.Look.SHROOM);
		if (rest.isEmpty()) {
			hint(level, "mycelia.burnt");
			overwhelm();
		}
		rest.stream().filter(other -> flat(other.position().subtract(shroom.position())) < 9).forEach(other -> after(6 + random().nextInt(6), () -> burn(level, other)));
	}

	// ---- the dream ----
	private void dream(ServerLevel level) {
		dreaming = DREAM_TICKS;
		hint(level, "mycelia.dream");
		int real = random().nextInt(DREAMED + 1);
		for (int i = 0; i <= DREAMED; i++) {
			Sporeling child = child(level, ground(around(boss.position(), 6, 10)));
			if (i == real) {
				child.wake();
			} else {
				child.dreamt();
			}
		}
	}

	/** One of them was struck. */
	void touched(ServerLevel level, Sporeling child, LivingEntity by) {
		if (child.dream()) {
			puff(level, ParticleTypes.WARPED_SPORE, child.position().add(0, 0.8, 0), 60, 0.6, 0.1);
			BossEffect.circle(boss, ground(by.position()), 2.8F, boss.enraged() ? 10 : 16, medium()).tell(Tell.SOUND);
			child.discard();
			return;
		}
		family().stream().filter(other -> other != child && other.dream()).forEach(other -> {
			puff(level, ParticleTypes.WARPED_SPORE, other.position().add(0, 0.8, 0), 30, 0.5, 0.05);
			other.discard();
		});
		dreaming = 0;
		chip(0.04);
		overwhelm();
	}

	private int children() {
		return all().size();
	}

	/** From half health the children heal her until somebody defeats them. */
	@Override
	protected void always(ServerLevel level) {
		if (dreaming > 0 && --dreaming == 0) {
			family().stream().filter(Sporeling::dream).forEach(Sporeling::discard);
			family().forEach(Sporeling::settle);
		}
		if (boss.tickCount % 20 == 0 && boss.getHealth() < boss.getMaxHealth() && !boss.move().helpless()) {
			for (ArenaThing shroom : things(ArenaThing.Look.SHROOM)) {
				boss.heal(0.7F);
				Vec3 way = boss.position().add(0, 3, 0).subtract(shroom.position());
				level.sendParticles(ParticleTypes.HAPPY_VILLAGER, true, true, shroom.getX(), shroom.getY() + 1, shroom.getZ(), 3, 0.4, 0.2, 0.4, 0);
				level.sendParticles(ParticleTypes.SCULK_CHARGE_POP, true, true, shroom.getX(), shroom.getY() + 1, shroom.getZ(), 0, way.x, way.y, way.z, 0.05);
			}
		}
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
			case BED -> {
				if (age == 6 || age == 20 || age == 34) {
					boss.sound(ModSounds.SPORE_STRIKE, 0.8F);
				}
				if (age >= 20 && age <= 44 && age % 4 == 0) {
					sprout(level, around(age % 8 == 0 ? spot() : boss.position(), 2, 12));
				}
				if (age == 24) {
					hint(level, "mycelia.bed");
				}
			}
			case DREAM -> {
				if (age == 24) {
					boss.sound(ModSounds.MYCELIA_ROAR, 1.9F);
					dream(level);
				}
			}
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
			child(level, ground(around(boss.position(), 5, 8)));
		}
	}

	private Sporeling child(ServerLevel level, Vec3 spot) {
		Sporeling child = ModEntities.SPORELING.create(level, EntitySpawnReason.MOB_SUMMONED);
		child.snapTo(spot.x, spot.y + 0.2, spot.z, random().nextFloat() * 360, 0);
		child.belongTo(boss, target);
		level.addFreshEntity(child);
		level.sendParticles(ParticleTypes.WARPED_SPORE, spot.x, spot.y + 1, spot.z, 40, 0.6, 0.8, 0.6, 0.1);
		return child;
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
