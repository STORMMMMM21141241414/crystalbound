package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import io.github.crystalbound.story.ArenaLanternBlock;
import io.github.crystalbound.story.arena.LanternArena;
import java.util.Comparator;
import java.util.List;
import java.util.stream.IntStream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * A fight for light: hits only count fully next to a burning lantern, and the boss puts them out one by one. Players light them again.
 * From half health it steals all light at once and carries it. As long as it does, it shines itself and hits harder.
 */
public final class MorrowickFight extends StoryFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(160), ROAR(60), DEATH(110),
		/** Reaches for a lantern and puts it out, or for whoever it fights if none burns. */
		SNUFF(60),
		/** Both arms into the ground, with a wave. */
		SLAM(64),
		/** One arm sweeps the ground in front of it. */
		SWIPE(52),
		/** Shakes burning lanterns out of its branches. */
		EMBERS(80),
		STOMP(48),
		/** All light flies into its chest. */
		STEAL(130),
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
			return this == SLAM || this == SWIPE || this == STOMP;
		}
	}

	static final List<Attack> ATTACKS = List.of(close(Move.SLAM, 4, 13), close(Move.SWIPE, 5, 11), new Attack(Move.STOMP, 4, 0, 8, true), from(Move.EMBERS, 3, 6),
			from(Move.SNUFF, 5, 0), new Attack(Move.EMBERS, 1, 0, 6, false));

	private static final List<String> LIMBS = List.of("leg_r", "leg_r_shin", "leg_r_foot", "leg_l", "leg_l_shin", "leg_l_foot", "cage", "head",
			"arm_r", "arm_r_fore", "hand_r", "arm_l", "arm_l_fore", "hand_l");

	/** How far the light of a lantern reaches. */
	public static final double LIGHT = 12;
	/** What is left of a hit in the dark. */
	public static final double DARK = 0.35;
	private static final int CARRY = 260;
	private static final double CARRYING = 1.25;

	/** Lantern that is being put out, or -1. */
	private int aimed = -1;
	/** Ticks for which it still carries the light. */
	private int carries;

	MorrowickFight(Beast boss) {
		super(boss);
	}

	@Override
	protected List<String> limbs() {
		return LIMBS;
	}

	@Override
	protected BossMove big() {
		return Move.STEAL;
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
		return 9.5;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.2 : 0.15;
	}

	@Override
	protected double stride() {
		return 3.8;
	}

	@Override
	protected List<Attack> attacks() {
		return ATTACKS;
	}

	@Override
	protected boolean mirrors(BossMove move) {
		return move == Move.SWIPE || move == Move.SNUFF;
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.SWIPE || move == Move.STOMP;
	}

	// ---- light ----
	private Vec3 lantern(int i) {
		return LanternArena.lantern(home, i);
	}

	private boolean isLit(int i) {
		BlockState state = boss.level().getBlockState(BlockPos.containing(lantern(i)));
		return state.getBlock() instanceof ArenaLanternBlock && state.getValue(ArenaLanternBlock.LIT);
	}

	private IntStream lit() {
		return IntStream.range(0, LanternArena.LANTERNS).filter(this::isLit);
	}

	/** Whether this place is in the light of a lantern. */
	private boolean bright(Vec3 spot) {
		return lit().anyMatch(i -> flat(lantern(i).subtract(spot)) < LIGHT);
	}

	/** Carrying the light, it can be seen everywhere. Otherwise it or whoever hits it has to be in the light. */
	@Override
	protected double damageFactor(DamageSource source) {
		Entity attacker = source.getEntity();
		if (!staged() || carries > 0 || boss.move().helpless() || bright(boss.position()) || attacker != null && bright(attacker.position())) {
			return 1;
		}
		if (attacker != null && boss.level() instanceof ServerLevel level) {
			level.sendParticles(ParticleTypes.LARGE_SMOKE, boss.getX(), boss.getY() + 4, boss.getZ(), 6, 1.2, 1.5, 1.2, 0.01);
			level.playSound(null, attacker, SoundEvents.CANDLE_EXTINGUISH, boss.getSoundSource(), 1, 0.6F);
		}
		return DARK;
	}

	private float stronger(float damage) {
		return carries > 0 ? (float) (damage * CARRYING) : damage;
	}

	@Override
	protected void always(ServerLevel level) {
		if (!staged()) {
			return;
		}
		if (carries > 0 && --carries % 3 == 0) {
			Vec3 chest = part("cage", 0, -12, 0);
			level.sendParticles(ParticleTypes.END_ROD, chest.x, chest.y, chest.z, 3, 2, 2.5, 2, 0.02);
		}
		if (boss.tickCount % 8 == 0) {
			// Shows how far the light reaches.
			lit().forEach(i -> {
				Vec3 middle = lantern(i);
				for (int n = 0; n < 5; n++) {
					double angle = random().nextDouble() * Math.PI * 2;
					level.sendParticles(ParticleTypes.SMALL_FLAME, true, false, middle.x + Math.cos(angle) * LIGHT, home.y + 0.15, middle.z + Math.sin(angle) * LIGHT, 1, 0, 0, 0, 0.004);
				}
			});
		}
	}

	private void putOut(ServerLevel level, int i) {
		Vec3 at = lantern(i);
		ArenaLanternBlock.set(level, BlockPos.containing(at), false);
		level.sendParticles(ParticleTypes.LARGE_SMOKE, true, true, at.x, at.y, at.z, 40, 1, 1, 1, 0.02);
		level.playSound(null, BlockPos.containing(at), SoundEvents.FIRE_EXTINGUISH, boss.getSoundSource(), 3, 0.6F);
	}

	// ---- attacks ----
	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case SNUFF -> snuff(level, age);
			case SLAM -> {
				if (age < 10) {
					face(8);
				}
				if (age == 6) {
					BossEffect.circle(boss, ground(ahead(6.4, 0)), 4.6F, 24, stronger(medium()));
					BossEffect.ring(boss, waveGround(ahead(6.4, 0)), 0.5F, 24, 24, stronger(light()));
				}
			}
			case SWIPE -> {
				if (age < 8) {
					face(8);
				}
				if (age == 6) {
					arc(level, 6.8, 62, 6, 3.3F, 18, boss.mirrored() ? 1 : -1, stronger(medium()));
				}
				if (age == 22) {
					boss.sound(ModSounds.SWIPE, 0.5F);
				}
			}
			case EMBERS -> embers(level, age);
			case STOMP -> {
				if (age == 3) {
					BossEffect.circle(boss, ground(boss.position()), 7.6F, 19, stronger(medium()));
				}
			}
			case STEAL -> steal(level, age);
			default -> { }
		}
	}

	private void snuff(ServerLevel level, int age) {
		if (age == 0) {
			// The one next to whoever it fights.
			aimed = staged() ? lit().boxed().min(Comparator.comparingDouble(i -> lantern(i).distanceToSqr(spot()))).orElse(-1) : -1;
		}
		Vec3 at = aimed < 0 ? spot() : lantern(aimed);
		if (age < 14) {
			turn(yawTo(at), 14);
		}
		if (age == 6) {
			BossEffect.circle(boss, ground(at), 4.5F, 28, stronger(medium()));
		}
		if (age > 8 && age < 34) {
			Vec3 hand = part(boss.mirrored() ? "hand_l" : "hand_r", 0, 6, 0);
			Vec3 between = hand.lerp(at, random().nextDouble());
			level.sendParticles(ParticleTypes.SQUID_INK, true, false, between.x, between.y, between.z, 3, 0.2, 0.2, 0.2, 0.01);
		}
		if (age == 34 && aimed >= 0) {
			putOut(level, aimed);
		}
	}

	private void embers(ServerLevel level, int age) {
		face(2);
		if (age < 20 || age > 56 || age % (boss.enraged() ? 6 : 9) != 0) {
			return;
		}
		boss.sound(SoundEvents.FIRECHARGE_USE, 0.7F);
		for (LivingEntity victim : victims(level)) {
			lob(ahead(1, random().nextInt(9) - 4), victim.position(), 2.3F, 28, 60, stronger(light()));
			lob(ahead(1, random().nextInt(9) - 4), around(victim.position(), 5, 12), 2.3F, 30, 60, stronger(light()));
		}
	}

	private void steal(ServerLevel level, int age) {
		Vec3 chest = part("cage", 0, -12, 0);
		if (age == 20) {
			boss.sound(ModSounds.BREATH_CHARGE, 0.5F);
			BossEffect.circle(boss, ground(boss.position()), 12, 48, stronger(heavy()), true);
		}
		if (staged() && age >= 20 && age < 68) {
			lit().forEach(i -> {
				// The light runs to it in long threads.
				Vec3 way = chest.subtract(lantern(i));
				for (int n = 0; n < 3; n++) {
					Vec3 at = lantern(i).add(way.scale(random().nextDouble()));
					level.sendParticles(ParticleTypes.END_ROD, true, true, at.x, at.y, at.z, 0, way.x * 0.02, way.y * 0.02, way.z * 0.02, 1);
				}
			});
		}
		if (age == 68) {
			if (staged()) {
				lit().boxed().toList().forEach(i -> putOut(level, i));
			}
			carries = CARRY;
			boss.roar(0.7F);
			BossEffect.ring(boss, waveGround(boss.position()), 0.5F, 38, 0, light());
		}
		if (age == 86 || age == 104) {
			BossEffect.ring(boss, waveGround(boss.position()), 0.6F, 38, 0, light());
			boss.sound(ModSounds.SHOCKWAVE, 1.1F);
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case SLAM -> age == 30 ? 1.6F : 0;
			case STOMP -> age == 22 ? 1.2F : 0;
			case STEAL -> age > 24 && age < 68 && age % 4 == 0 ? age / 70F : 0;
			default -> 0;
		};
	}
}
