package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import io.github.crystalbound.combat.Combat;
import java.util.List;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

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
		/** The heat it has gathered bursts out, unless it cools down in a steam vent before. */
		BOIL(140),
		/** Slag falls and stays as walls of stone. */
		SLAG(84),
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
			new Attack(Move.LUNGE, 1, 0, 6, false), everywhere(Move.SLAG, 2));
	private static final List<Attack> HOT = List.of(everywhere(Move.BOIL, 1));

	/** Steam vents, and how far they stand from the middle. */
	private static final int VENTS = 4;
	private static final double AWAY = 19;
	private static final int BURST = 92;
	private static final float BLAST = 16;
	/** So many heavy hits break the crust, and so long it stays. */
	private static final int CRUST = 3;
	private static final int HARD = 360;

	/** From 0 to 1. Then it boils over. */
	private double heat;
	private int crust;
	private int hard;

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
		return heat >= 1 ? HOT : ATTACKS;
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
		if (crust > 0) {
			return source.getEntity() instanceof ServerPlayer player && Combat.heavy(player, source) ? 1 : 0.35;
		}
		return boss.enraged() ? 1.25 : 1;
	}

	// ---- heat ----
	/** For tests: how hot it is, and how many heavy hits its crust still takes. */
	public double heat() {
		return heat;
	}

	public int crust() {
		return crust;
	}

	@Override
	protected void hitBy(ServerPlayer player, DamageSource source) {
		if (crust == 0 || !(boss.level() instanceof ServerLevel level)) {
			return;
		}
		if (!Combat.heavy(player, source)) {
			level.playSound(null, boss.blockPosition(), SoundEvents.DEEPSLATE_HIT, boss.getSoundSource(), 2, 0.7F);
			return;
		}
		puff(level, bits(Blocks.BLACKSTONE), boss.position().add(0, 2.5, 0), 120, 1.6, 0.2);
		boss.sound(SoundEvents.DEEPSLATE_BREAK, 0.6F);
		if (--crust == 0) {
			chip(0.04);
			overwhelm();
		}
	}

	private static boolean steaming(ArenaThing vent, int now) {
		return vent.hits <= now;
	}

	@Override
	protected void always(ServerLevel level) {
		List<ArenaThing> vents = things(ArenaThing.Look.VENT);
		if (vents.isEmpty()) {
			for (int i = 0; i < VENTS; i++) {
				double angle = Math.PI / 4 + i * Math.PI * 2 / VENTS;
				thing(ArenaThing.Look.VENT, ground(home.add(Math.cos(angle) * AWAY, 0, Math.sin(angle) * AWAY)), 0, Integer.MAX_VALUE).numbered(i, 0);
			}
		}
		if (boss.enraged() && vents.size() > 2) {
			// The heat has closed two of them.
			vents.stream().filter(vent -> vent.number % 2 == 1).forEach(vent -> vent.vanish(level, true));
		}
		if (hard > 0 && --hard == 0) {
			crust = 0;
		}
		boolean busy = boss.move().ordinal() <= BossMove.DEATH && boss.move().ordinal() != BossMove.IDLE || boss.move().helpless() || boss.move() == Move.MELTDOWN;
		if (!manual && !busy && crust == 0) {
			heat = Math.min(1, heat + (boss.enraged() ? 1 / 520.0 : 1 / 700.0));
		}
		if (heat > 0.5 && crust == 0 && boss.tickCount % (heat > 0.85 ? 2 : 6) == 0) {
			puff(level, heat > 0.85 ? ParticleTypes.LAVA : ParticleTypes.FLAME, boss.position().add(0, 2.5, 0), heat > 0.85 ? 3 : 5, 1.5, 0.02);
		}
		if (crust > 0 && boss.tickCount % 6 == 0) {
			puff(level, ParticleTypes.WHITE_SMOKE, boss.position().add(0, 3, 0), 5, 1.4, 0.01);
		}
		for (ArenaThing vent : things(ArenaThing.Look.VENT)) {
			if (!steaming(vent, boss.tickCount)) {
				continue;
			}
			if (boss.tickCount % 3 == 0) {
				level.sendParticles(ParticleTypes.CLOUD, true, true, vent.getX(), vent.getY() + 0.4, vent.getZ(), 0, 0, 1, 0, 0.28);
				level.sendParticles(ParticleTypes.WHITE_SMOKE, true, false, vent.getX(), vent.getY() + 0.6, vent.getZ(), 4, 0.5, 0.4, 0.5, 0.03);
			}
			if (!busy && heat > 0.35 && crust == 0 && flat(vent.position().subtract(boss.position())) < 4.6) {
				quench(level, vent);
				break;
			}
		}
	}

	/** Steam makes its skin hard and brittle. */
	private void quench(ServerLevel level, ArenaThing vent) {
		heat = 0;
		crust = CRUST;
		hard = HARD;
		vent.hits = boss.tickCount + 500;
		puff(level, ParticleTypes.CLOUD, vent.position().add(0, 2, 0), 160, 2, 0.12);
		boss.sound(SoundEvents.FIRE_EXTINGUISH, 0.5F);
		hint(level, "cindrak.crust");
		rest();
	}

	private void boil(ServerLevel level, int age) {
		if (age == 0) {
			heat = 1;
			boss.sound(ModSounds.BREATH_CHARGE, 0.5F);
			hint(level, "cindrak.boil");
		}
		if (age < BURST - 12) {
			// Comes closer, so that somebody can lead it.
			face(5);
			if (distance() > 3.5) {
				Vec3 before = boss.position();
				step(spot().subtract(before), 0.21);
				if (inside(boss.position(), WALK_RADIUS) != boss.position()) {
					boss.setPos(before);
				}
			}
			if (age % Math.max(3, 14 - age / 8) == 0) {
				boss.sound(SoundEvents.LAVA_POP, 0.6F + age / 90F);
				puff(level, ParticleTypes.LAVA, boss.position().add(0, 2.5, 0), 3 + age / 8, 1.5, 0);
			}
		}
		if (age == BURST) {
			heat = 0;
			puff(level, ParticleTypes.FLAME, boss.position().add(0, 2, 0), 400, 3, 0.55);
			puff(level, ParticleTypes.EXPLOSION, boss.position().add(0, 2, 0), 24, 6, 0);
			BossEffect.ring(boss, waveGround(boss.position()), 0.7F, 34, 0, light());
			boss.sound(ModSounds.SHOCKWAVE, 0.6F);
			for (LivingEntity victim : victims(level)) {
				if (flat(victim.position().subtract(boss.position())) < BLAST && !behindThing(ArenaThing.Look.SLAG, boss.position(), victim)) {
					boss.strike(level, victim, heavy(), 2.2, true);
				}
			}
		}
	}

	private void slag(ServerLevel level, int age) {
		face(3);
		if (age == 22) {
			boss.roar(0.9F);
		}
		if (age < 26 || age > 56 || age % 10 != 6) {
			return;
		}
		for (LivingEntity victim : victims(level)) {
			for (Vec3 goal : List.of(inside(around(victim.position(), 0, 2), CHARGE_RADIUS), inside(around(victim.position(), 5, 11), CHARGE_RADIUS))) {
				lob(ahead(3.4, 0), goal, 2.3F, 30, 1, medium());
				after(32, () -> wall(level, ground(goal)));
			}
		}
	}

	private void wall(ServerLevel level, Vec3 at) {
		if (things(ArenaThing.Look.SLAG).size() >= 10) {
			things(ArenaThing.Look.SLAG).getFirst().vanish(level, true);
		}
		ArenaThing slag = thing(ArenaThing.Look.SLAG, at, random().nextFloat() * 360, 700).numbered(0, 3);
		slag.onHit((player, source, damage) -> {
			slag.sound(SoundEvents.DEEPSLATE_HIT, 1, 0.8F);
			if (--slag.hits <= 0 || Combat.heavy(player, source)) {
				slag.sound(SoundEvents.DEEPSLATE_BREAK, 1.5F, 0.6F);
				slag.vanish(level, true);
			}
			return true;
		});
		slag.onTick(thing -> {
			if (flat(thing.position().subtract(boss.position())) < 3) {
				// Its body goes through them.
				thing.vanish(level, true);
			}
		});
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
			case BOIL -> boil(level, age);
			case SLAG -> slag(level, age);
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
		return move == Move.MELTDOWN && age > 20 && age < 60 && age % 4 == 0 ? age / 60F : move == Move.BOIL ? age == BURST ? 2.5F : age < BURST && age % 6 == 0 ? age / 120F : 0 : 0;
	}
}
