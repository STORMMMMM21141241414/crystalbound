package io.github.crystalbound.boss;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Sheds her skin and comes out of the ground somewhere else. The skin bursts into poison. From half health two of them fight beside her. */
public final class VipressaFight extends StoryFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(160), ROAR(60), DEATH(110),
		/** The snake at one side bites. */
		BITE(54),
		/** All four snakes one after another, then together. */
		SNAP(98),
		/** The coils strike everything around her. */
		LASH(66),
		/** Poison in high arcs that stays on the ground. */
		SPIT(84),
		/** A stream of poison from one side to the other. */
		SPRAY(104),
		/** Leaves her skin and comes out elsewhere. */
		SHED(100) {
			@Override
			public boolean airborne() {
				return true;
			}
		},
		/** Four skins stand beside her, and only one of the five breathes. */
		FIVE(190),
		/** Her body closes around somebody like a wall. */
		COIL(170),
		/** Poison everywhere, and all snakes at once. */
		NEST(214),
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
			return this == BITE;
		}
	}

	private static final List<Attack> ATTACKS = List.of(close(Move.BITE, 6, 16), everywhere(Move.SNAP, 4), new Attack(Move.LASH, 5, 0, 10, true), from(Move.SPIT, 4, 6), from(Move.SPRAY, 4, 0), everywhere(Move.FIVE, 4), everywhere(Move.COIL, 4));
	private static final Attack SHED = everywhere(Move.SHED, 5);

	/** She is below the ground between these ticks. */
	private static final int UNDER = 32;
	private static final int OUT = 60;
	private static final int SKINS = 2;
	private static final int POOL = 130;

	private static final List<String> LIMBS = List.of("coil0_0", "coil0_2", "coil0_4", "coil0_6", "coil1_0", "coil1_2", "coil1_4", "coil1_6", "neck0", "neck1", "chest", "head", "hood", "arm_r", "arm_l", "snake1_r", "snake3_r", "jaw_r", "snake1_l", "snake3_l", "jaw_l");

	private static final int SHOWN = 34;
	private static final int SPITS = 164;
	private Vec3 way = Vec3.ZERO;

	VipressaFight(Beast boss) {
		super(boss);
	}

	@Override
	protected List<String> limbs() {
		return LIMBS;
	}

	@Override
	protected List<Attack> attacks() {
		return varied(skins().size() < SKINS ? Stream.concat(ATTACKS.stream(), Stream.of(SHED)).toList() : ATTACKS);
	}

	@Override
	protected BossMove big() {
		return Move.NEST;
	}

	@Override
	protected BossMove dazed() {
		return Move.DAZED;
	}

	@Override
	protected double wantedDistance() {
		return 10;
	}

	@Override
	protected double headHeight() {
		return 9;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.2 : 0.15;
	}

	/** She glides. */
	@Override
	protected double stride() {
		return 0;
	}

	@Override
	protected boolean mirrors(BossMove move) {
		return move == Move.BITE || move == Move.SPRAY;
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.BITE;
	}

	@Override
	boolean untouchable() {
		return boss.form() == Boss.UNSEEN || boss.move() == Move.SHED && boss.moveTime(0) > UNDER && boss.moveTime(0) < OUT;
	}

	// ---- skins ----
	List<ShedSkin> skins() {
		return boss.level().getEntitiesOfClass(ShedSkin.class, boss.getBoundingBox().inflate(80), skin -> skin.isAlive() && !skin.disguised() && skin.isSkinOf(boss));
	}

	private void leaveSkin(ServerLevel level) {
		ShedSkin skin = ModEntities.SHED_SKIN.create(level, EntitySpawnReason.MOB_SUMMONED);
		skin.snapTo(boss.getX(), ground(boss.position()).y, boss.getZ(), boss.getYRot(), 0);
		skin.setYBodyRot(boss.getYRot());
		skin.setYHeadRot(boss.getYRot());
		skin.belongTo(boss, boss.enraged(), 60 + 40 * skins().size());
		level.addFreshEntity(skin);
	}

	void burst(ShedSkin skin, int delay) {
		BossEffect.circle(boss, ground(skin.position()), 6, delay, medium());
		for (int i = 0; i < 3; i++) {
			lob(skin.position(), i == 0 ? skin.position() : around(skin.position(), 3, 7), i == 0 ? 3.4F : 2.6F, delay + 6 * i, POOL, light());
		}
	}

	/** One that moves bites or spits, but always weaker than she does. */
	void skinAttack(ShedSkin skin, LivingEntity victim, boolean near) {
		boss.sound(ModSounds.HISS, 1.3F);
		if (near) {
			Vec3 toward = victim.position().subtract(skin.position()).multiply(1, 0, 1).normalize();
			BossEffect.line(boss, ground(skin.position()), yaw(toward), 17, 3, 28, light());
		} else {
			lob(skin.position(), victim.position(), 3, 34, POOL / 2, light());
		}
	}

	// ---- attacks ----
	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case BITE -> {
				if (age < 8) {
					face(9);
				}
				if (age == 6) {
					boss.sound(ModSounds.HISS, 1.1F);
					double side = boss.mirrored() ? -2 : 2;
					BossEffect.circle(boss, ground(ahead(Math.clamp(distance(), 6, 13), side)), 4, 22, medium());
				}
			}
			case SNAP -> {
				face(age < 78 ? 4 : 0);
				if (age == 2 || age == 14 || age == 26 || age == 38) {
					if (age == 2) {
						boss.sound(ModSounds.HISS, 0.9F);
					}
					for (LivingEntity victim : victims(level)) {
						BossEffect.circle(boss, ground(inside(victim.position(), CHARGE_RADIUS)), 3.4F, 24, medium());
					}
				}
				if (age == 52) {
					for (int i = 0; i < 4; i++) {
						BossEffect.line(boss, ground(ahead(3, 0)), yawTo(spot()) + (i - 1.5F) * 22, 24, 3, 26, medium());
					}
				}
			}
			case LASH -> {
				if (age == 6) {
					BossEffect.circle(boss, ground(boss.position()), 11, 26, medium());
					BossEffect.ring(boss, waveGround(boss.position()), 0.55F, 34, 26, light());
				}
				if (age == 28) {
					boss.sound(ModSounds.SWIPE, 0.6F);
				}
			}
			case SPIT -> {
				face(4);
				if (age == 14 || age == 28 || age == 42) {
					boss.sound(ModSounds.SPIT, 1);
					for (LivingEntity victim : victims(level)) {
						lob(boss.position(), victim.position(), 3.4F, 28, POOL, light());
					}
					lob(boss.position(), around(spot(), 7, 12), 3.4F, 28, POOL, light());
					if (boss.enraged()) {
						lob(boss.position(), around(spot(), 7, 14), 3.4F, 30, POOL, light());
					}
				}
			}
			case SPRAY -> {
				if (age < 14) {
					face(6);
				}
				if (age == 8) {
					BossEffect.jet(boss, ground(boss.position()), boss.getYRot(), 20, 50, light() * 0.8F);
				}
				if (age == 26) {
					boss.sound(ModSounds.VENOM, 1);
				}
			}
			case SHED -> shed(level, age);
			case FIVE -> five(level, age);
			case COIL -> coil(level, age);
			case NEST -> nest(level, age);
			default -> { }
		}
	}

	// ---- only one of her is real ----
	@Override
	protected void always(ServerLevel level) {
		if (boss.move() != Move.FIVE && boss.form() == Boss.UNSEEN) {
			boss.setForm(0);
		}
	}

	private void five(ServerLevel level, int age) {
		if (age == 14) {
			boss.sound(ModSounds.HISS, 0.6F);
			hint(level, "vipressa.five");
		}
		if (age == SHOWN) {
			puff(level, ParticleTypes.ITEM_SLIME, boss.position().add(0, 4, 0), 160, 2, 0.1);
			boss.setForm(Boss.UNSEEN);
			Vec3 middle = inside(spot(), WALK_RADIUS - 8);
			int real = random().nextInt(5);
			double first = random().nextDouble() * Math.PI * 2;
			for (int i = 0; i < 5; i++) {
				double angle = first + i * Math.PI * 2 / 5;
				Vec3 at = ground(middle.add(Math.cos(angle) * 13, 0, Math.sin(angle) * 13));
				ShedSkin queen = ModEntities.SHED_SKIN.create(level, EntitySpawnReason.MOB_SUMMONED);
				queen.snapTo(at.x, at.y, at.z, yaw(middle.subtract(at)), 0);
				queen.pretend(boss, i == real);
				level.addFreshEntity(queen);
				if (i == real) {
					boss.setPos(at.x, boss.getY(), at.z);
				}
			}
			boss.sound(ModSounds.SKIN_BREAK, 0.6F);
		}
		// All of them hiss, one after the other. Only her own hiss is deep.
		if (age > SHOWN && age < SPITS && age % 22 == 0) {
			boss.sound(ModSounds.HISS, 0.75F);
		}
		if (age == SPITS && boss.form() == Boss.UNSEEN) {
			boss.setForm(0);
			boss.sound(ModSounds.VENOM, 0.7F);
			for (LivingEntity victim : victims(level)) {
				puff(level, ParticleTypes.ITEM_SLIME, victim.position().add(0, 1, 0), 80, 0.8, 0.2);
				boss.strike(level, victim, heavy(), 0.4, true);
				if (boss.canHit(victim)) {
					victim.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
				}
			}
			disguises().forEach(skin -> skin.discard());
		}
	}

	private List<ShedSkin> disguises() {
		return boss.level().getEntitiesOfClass(ShedSkin.class, boss.getBoundingBox().inflate(90), skin -> skin.isAlive() && skin.disguised() && skin.isSkinOf(boss));
	}

	/** Somebody has struck the one that breathes. */
	void found() {
		if (boss.move() != Move.FIVE || !(boss.level() instanceof ServerLevel level)) {
			return;
		}
		boss.setForm(0);
		disguises().stream().filter(ShedSkin::real).forEach(skin -> skin.discard());
		hint(level, "vipressa.found");
		chip(0.05);
		overwhelm();
	}

	private void coil(ServerLevel level, int age) {
		face(3);
		if (age == 10) {
			boss.sound(ModSounds.BURROW, 0.8F);
			hint(level, "vipressa.coil");
		}
		if (age != 20) {
			return;
		}
		Vec3 middle = ground(inside(spot(), WALK_RADIUS - 6));
		way = middle;
		double wide = 16;
		int closes = boss.enraged() ? 84 : 108;
		int pieces = 30;
		java.util.Set<LivingEntity> caught = new java.util.HashSet<>();
		for (int i = 0; i < pieces; i++) {
			double first = i * Math.PI * 2 / pieces;
			boolean every = i % 2 == 0;
			thing(ArenaThing.Look.COIL, middle.add(Math.cos(first) * wide, 0, Math.sin(first) * wide), (float) Math.toDegrees(first), closes + 24).numbered(i, 0).onTick(self -> {
				double t = Math.clamp((self.tickCount - 24) / (double) closes, 0, 1);
				double radius = wide + (3.2 - wide) * t;
				double angle = first + self.tickCount * 0.012;
				if (radius < 8 && !every) {
					// There is no room for all of her any more.
					self.vanish(level, false);
					return;
				}
				self.go(middle.add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius));
				self.face((float) Math.toDegrees(angle));
				if (self.number == 0 && self.tickCount % 10 == 0) {
					self.sound(ModSounds.BURROW, 1.5F, 0.7F + (float) t * 0.5F);
				}
				if (t >= 1 && self.number == 0) {
					boss.sound(ModSounds.SHOCKWAVE, 0.7F);
					for (LivingEntity victim : victims(level)) {
						if (flat(victim.position().subtract(middle)) < 4.6 && victim.getY() < middle.y + 2.4 && caught.add(victim)) {
							boss.strike(level, victim, heavy(), 0, true);
						}
					}
					clear(level, ArenaThing.Look.COIL);
				}
			});
		}
	}

	private void shed(ServerLevel level, int age) {
		if (age == 10) {
			boss.sound(ModSounds.HISS, 0.7F);
		}
		if (age == 20) {
			leaveSkin(level);
			boss.sound(ModSounds.SKIN_BREAK, 0.7F);
		}
		if (age == UNDER) {
			way = ground(inside(around(spot(), 3, 5), WALK_RADIUS));
			BossEffect.circle(boss, way, 6.5F, OUT - UNDER + 2, heavy());
			boss.sound(ModSounds.BURROW, 1);
		}
		if (age > UNDER + 4 && age < OUT) {
			// The ground bulges where she comes out.
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState()), true, true, way.x, way.y + 0.3, way.z, 14, 1.8, 0.2, 1.8, 0.2);
		}
		if (age == UNDER + 6) {
			boss.setPos(way.x, boss.getY(), way.z);
			turn(yawTo(spot()), 360);
		}
		if (age > OUT) {
			face(4);
		}
	}

	private void nest(ServerLevel level, int age) {
		face(2);
		if (age == 14) {
			boss.sound(ModSounds.VENOM, 0.7F);
		}
		// Pools that come closer from the edge, with gaps between them.
		if (age >= 20 && age <= 100 && (age - 20) % 20 == 0) {
			int beat = (age - 20) / 20;
			int count = boss.enraged() ? 9 : 7;
			double radius = 34 - beat * 4.5;
			for (int i = 0; i < count; i++) {
				double angle = i * Math.PI * 2 / count + beat * 0.42;
				lob(boss.position(), boss.position().add(Math.cos(angle) * radius, 0, Math.sin(angle) * radius), 3.6F, 34, 50, light());
			}
			for (LivingEntity victim : victims(level)) {
				BossEffect.circle(boss, ground(inside(victim.position(), CHARGE_RADIUS)), 3.4F, 26, medium());
			}
		}
		if (age == 138) {
			BossEffect.circle(boss, ground(boss.position()), 12.5F, 40, heavy(), true);
			for (int i = 0; i < 8; i++) {
				BossEffect.line(boss, ground(boss.position()), boss.getYRot() + i * 45, 40, 3.4F, 40, medium());
			}
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case BITE -> age == 28 ? 0.9F : 0;
			case SNAP -> age == 78 ? 1.4F : 0;
			case LASH -> age == 32 ? 1.6F : 0;
			case SHED -> age > UNDER && age < OUT && age % 5 == 0 ? 0.5F : age == 62 ? 1.8F : 0;
			case NEST -> age == 178 ? 2.6F : 0;
			default -> 0;
		};
	}
}
