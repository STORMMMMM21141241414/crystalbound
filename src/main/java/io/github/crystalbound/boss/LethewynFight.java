package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import io.github.crystalbound.skill.Skills;
import io.github.crystalbound.story.arena.SoulArena;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * The water rises, and whoever she reaches forgets an ability for a few seconds. From half health the water becomes deep:
 * only large leaves stay dry, and those who swim too long forget as well.
 */
public final class LethewynFight extends StoryFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(160), ROAR(60), DEATH(110),
		/** The branches of one side and then of the other. */
		WILLOW(74),
		/** Reaches for a memory. */
		FORGET(96),
		TIDE(90),
		WAVES(92),
		/** The portraits look at somebody. */
		GAZE(100),
		/** Hands out of the water. */
		GRASP(88),
		/** Everything comes back at once. */
		REMEMBER(216),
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
			return this == WILLOW;
		}
	}

	private static final List<Attack> DRY = List.of(close(Move.WILLOW, 6, 14), everywhere(Move.FORGET, 5), everywhere(Move.WAVES, 4), from(Move.GAZE, 4, 0), from(Move.GRASP, 4, 0));
	private static final Attack TIDE = everywhere(Move.TIDE, 6);

	/** Ticks one layer of water needs, and how long it stays. */
	private static final int RISING = 44;
	private static final int SHALLOW = 300;
	private static final int DEEP = 420;
	/** So long somebody can swim before the water takes something. */
	private static final int BREATH = 60;
	private static final int FORGOTTEN = 140;

	private static final List<String> LIMBS = List.of("gown", "gown_foot", "chest", "head", "crown", "arm_r", "arm_r_fore", "arm_l", "arm_l_fore", "branch0_2", "branch1_2", "branch2_2", "branch5_2", "branch6_2", "branch7_2");

	/** Tick since which each layer rises or sinks, 0 if it does neither. */
	private final int[] rising = new int[2];
	private final int[] sinking = new int[2];
	/** Whole layers of water. */
	private int water;
	private int ebb;
	private final Map<UUID, Integer> swimming = new HashMap<>();

	LethewynFight(Beast boss) {
		super(boss);
	}

	@Override
	protected List<String> limbs() {
		return LIMBS;
	}

	@Override
	protected List<Attack> attacks() {
		return varied(staged() && !flooded() ? java.util.stream.Stream.concat(DRY.stream(), java.util.stream.Stream.of(TIDE)).toList() : DRY);
	}

	@Override
	protected BossMove big() {
		return Move.REMEMBER;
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
		return 10;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.18 : 0.14;
	}

	@Override
	protected double stride() {
		return 0;
	}

	/** Marks lie on the water, not below it. */
	@Override
	protected double surface() {
		return water;
	}

	// ---- the water ----
	public boolean flooded() {
		return water > 0 || rising[0] > 0;
	}

	@Override
	protected void always(ServerLevel level) {
		if (!staged()) {
			return;
		}
		for (int layer = 0; layer < 2; layer++) {
			if (rising[layer] > 0) {
				int part = boss.tickCount - rising[layer];
				if (part >= 0 && part < SoulArena.SPREAD) {
					SoulArena.flood(level, home, layer, part, true);
				}
				if (part == SoulArena.SPREAD - 1) {
					rising[layer] = 0;
					water = layer + 1;
					if (layer == 1) {
						SoulArena.leaves(level, home, true);
					}
				}
			}
			if (sinking[layer] > 0) {
				int part = boss.tickCount - sinking[layer];
				if (part == 0 && layer == 1) {
					SoulArena.leaves(level, home, false);
				}
				if (part >= 0 && part < SoulArena.SPREAD) {
					SoulArena.flood(level, home, layer, SoulArena.SPREAD - 1 - part, false);
				}
				if (part == SoulArena.SPREAD - 1) {
					sinking[layer] = 0;
					water = layer;
				}
			}
		}
		if (water > 0 && boss.tickCount == ebb) {
			boss.sound(ModSounds.SOUL_TIDE, 0.8F);
			sinking[water - 1] = boss.tickCount + 1;
			if (water == 2) {
				sinking[0] = boss.tickCount + 1 + SoulArena.SPREAD + 4;
			}
		}
		if (!flooded() && boss.tickCount % 200 == 0) {
			SoulArena.dry(level, home);
		}
		for (LivingEntity victim : victims(level)) {
			int time = water == 2 && victim.isInWater() ? swimming.merge(victim.getUUID(), 1, Integer::sum) : 0;
			if (time == 0) {
				swimming.remove(victim.getUUID());
			} else if (time > BREATH && time % 40 == 0) {
				boss.strike(level, victim, light() * 0.35F, 0);
				forget(level, victim);
			}
		}
	}

	private void forget(ServerLevel level, LivingEntity victim) {
		if (victim instanceof ServerPlayer player && Skills.forget(player, FORGOTTEN) != null) {
			level.playSound(null, player.blockPosition(), ModSounds.FORGET, boss.getSoundSource(), 1.4F, 1);
			Vec3 at = player.position().add(0, 1.4, 0);
			for (int i = 0; i < 30; i++) {
				Vec3 way = part("head", 0, -4, -5).subtract(at).scale(i / 30.0);
				level.sendParticles(ParticleTypes.SCULK_SOUL, true, true, at.x + way.x, at.y + way.y, at.z + way.z, 1, 0.1, 0.1, 0.1, 0.01);
			}
		}
	}

	@Override
	protected void afterHit(LivingEntity victim) {
		if (boss.level() instanceof ServerLevel level && boss.move() == Move.FORGET) {
			forget(level, victim);
		}
		if (boss.move() == Move.GRASP) {
			victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 2, false, false, true));
		}
	}

	// ---- attacks ----
	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		boolean enraged = boss.enraged();
		switch ((Move) move) {
			case WILLOW -> {
				if (age < 12 || age > 27 && age < 34) {
					face(7);
				}
				if (age == 10 || age == 33) {
					arc(level, 8.5, 48, 4, 3.4F, 15, age == 10 ? 1 : -1, light());
				}
				if (age == 25 || age == 48) {
					boss.sound(ModSounds.SWIPE, 0.6F);
				}
			}
			case FORGET -> {
				face(4);
				if (age == 18) {
					for (LivingEntity victim : victims(level)) {
						Vec3 at = inside(victim.position(), CHARGE_RADIUS);
						BossEffect.circle(boss, ground(at), 4.5F, 38, light());
						for (int i = 0; i < (enraged ? 5 : 3); i++) {
							BossEffect.circle(boss, ground(inside(around(at, 9, 15), CHARGE_RADIUS)), 3.2F, 38, light());
						}
					}
				}
			}
			case TIDE -> tide(level, age);
			case WAVES -> {
				face(3);
				for (int i = 0; i < 3; i++) {
					if (age == 22 + 18 * i) {
						boss.sound(ModSounds.SOUL_TIDE, 1.2F);
					}
					// Waves run over dry ground. In the water, the whole direction is hit.
					if (age == 4 + 18 * i) {
						if (surface() == 0) {
							BossEffect.wave(boss, waveGround(boss.position()), 0.55F, 44, 18, light());
						} else {
							BossEffect.line(boss, ground(boss.position()), yawTo(spot()), 44, 6, 20, medium());
						}
					}
				}
			}
			case GAZE -> {
				face(2);
				if (age == 20) {
					boss.sound(ModSounds.FORGET, 0.8F);
				}
				if (age >= 12 && age <= 60 && (age - 12) % 16 == 0) {
					int beat = (age - 12) / 16;
					int rays = enraged ? 7 : 5;
					float first = yawTo(spot()) + (beat % 2 == 0 ? 0 : 180F / rays);
					for (int i = 0; i < rays; i++) {
						BossEffect.line(boss, ground(boss.position()), first + i * 360F / rays, 40, 3, 24, medium());
					}
				}
			}
			case GRASP -> {
				if (age < 20) {
					face(4);
				}
				if (age >= 16 && age <= (enraged ? 58 : 48) && (age - 16) % 10 == 0) {
					for (LivingEntity victim : victims(level)) {
						BossEffect.circle(boss, ground(inside(victim.position(), CHARGE_RADIUS)), 2.8F, 20, light());
					}
				}
			}
			case REMEMBER -> remember(level, age);
			default -> { }
		}
	}

	private void tide(ServerLevel level, int age) {
		face(4);
		if (age == 18) {
			boss.sound(ModSounds.SOUL_TIDE, 1);
			for (LivingEntity victim : victims(level)) {
				BossEffect.circle(boss, ground(inside(victim.position(), CHARGE_RADIUS)), 4, 30, medium());
			}
		}
		if (age == RISING && staged() && !flooded()) {
			rising[0] = boss.tickCount + 1;
			ebb = boss.tickCount + (boss.enraged() ? DEEP : SHALLOW);
			if (boss.enraged()) {
				rising[1] = boss.tickCount + 1 + SoulArena.SPREAD + 6;
			}
		}
	}

	private void remember(ServerLevel level, int age) {
		face(2);
		if (age == 44) {
			boss.sound(ModSounds.FORGET, 0.6F);
		}
		// Close to her and far from her by turns.
		if (age >= 30 && age <= 120 && (age - 30) % 30 == 0) {
			if ((age - 30) / 30 % 2 == 0) {
				BossEffect.circle(boss, ground(boss.position()), 12, 30, medium());
			} else {
				BossEffect.donut(boss, ground(boss.position()), 12, 46, 34, medium(), false);
			}
			if (boss.enraged()) {
				for (LivingEntity victim : victims(level)) {
					BossEffect.circle(boss, ground(inside(victim.position(), CHARGE_RADIUS)), 2.6F, 24, light());
				}
			}
		}
		if (age == 142) {
			BossEffect.circle(boss, ground(boss.position()), 16, 36, heavy(), true);
			for (int i = 0; i < 6; i++) {
				BossEffect.line(boss, ground(boss.position()), boss.getYRot() + 30 + i * 60, 44, 5, 36, medium());
			}
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case WILLOW -> age == 25 || age == 48 ? 0.9F : 0;
			case TIDE -> age >= RISING && age < RISING + 24 && age % 4 == 0 ? 0.5F : 0;
			case WAVES -> age == 22 || age == 40 || age == 58 ? 1 : 0;
			case REMEMBER -> age == 178 ? 2.6F : 0;
			default -> 0;
		};
	}
}
