package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import java.util.List;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The temple on its back stops hits from behind. At half health it loses this house and becomes small and very fast. */
public final class KarkathelFight extends BeastFight {
	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(110),
		CLAW(54),
		/** Water that throws back. */
		JET(80),
		/** Follows its target as a spinning shell. */
		SPIN(90),
		BUBBLES(64),
		/** Only without its house. */
		DASH(48),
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
			return this == CLAW || this == SPIN || this == DASH;
		}
	}

	private static final int SPIN_START = 26;
	private static final int SPIN_END = 62;

	static final List<Attack> CALM = List.of(close(Move.CLAW, 5, 8), new Attack(Move.JET, 4, 5, 28, false), from(Move.BUBBLES, 3, 0), everywhere(Move.SPIN, 3));
	static final List<Attack> ANGRY = List.of(close(Move.CLAW, 3, 7), everywhere(Move.DASH, 6), new Attack(Move.JET, 2, 5, 28, false), from(Move.BUBBLES, 3, 0));

	private Vec3 drift = Vec3.ZERO;

	KarkathelFight(Beast boss) {
		super(boss);
	}

	@Override
	protected BossMove big() {
		return Move.SPIN;
	}

	@Override
	protected BossMove dazed() {
		return Move.DAZED;
	}

	@Override
	protected double wantedDistance() {
		return 5;
	}

	@Override
	protected double headHeight() {
		return 3;
	}

	@Override
	protected List<Attack> attacks() {
		return boss.enraged() ? ANGRY : CALM;
	}

	@Override
	protected void prepare() {
		// Small and fast: it darts three times in a row.
		repeats = boss.enraged() ? 2 : 0;
	}

	@Override
	protected boolean twice(BossMove move) {
		return move == Move.DASH;
	}

	@Override
	protected boolean mirrors(BossMove move) {
		return move == Move.JET || move == Move.CLAW;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.42 : 0.16;
	}

	@Override
	protected double stride() {
		return 1.8;
	}

	/** The temple on its back stops most of a hit, until it falls off. */
	@Override
	protected double damageFactor(DamageSource source) {
		if (boss.enraged()) {
			return 1.15;
		}
		if (source.getEntity() instanceof LivingEntity attacker && behind(attacker) && !boss.move().helpless()) {
			boss.sound(ModSounds.SHELL, 1);
			if (boss.level() instanceof ServerLevel level) {
				level.sendParticles(ParticleTypes.CRIT, boss.getX(), boss.getY() + 4, boss.getZ(), 20, 1.6, 1.6, 1.6, 0.3);
			}
			return 0.4;
		}
		return 1;
	}

	@Override
	protected void always(ServerLevel level) {
		if (boss.move() == Move.ROAR && boss.moveTime(0) == 25) {
			// Its house breaks off.
			boss.sound(ModSounds.COLLAPSE, 1);
			level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.PRISMARINE_BRICKS.defaultBlockState()), true, true, boss.getX(), boss.getY() + 5, boss.getZ(), 260, 2, 2, 2, 0.3);
			level.sendParticles(ParticleTypes.EXPLOSION, true, true, boss.getX(), boss.getY() + 5, boss.getZ(), 8, 1.5, 1.5, 1.5, 0);
		}
	}

	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		switch ((Move) move) {
			case CLAW -> {
				int side = boss.mirrored() ? -1 : 1;
				if (age < 5 || age > 24 && age < 27) {
					face(12);
				}
				if (age == 5) {
					BossEffect.blow(boss, waveGround(ahead(4.4, side)), 3.2F, 17, medium());
				}
				if (age == 27) {
					BossEffect.circle(boss, ground(ahead(4.8, -side * 0.6)), 3, 9, light());
				}
				if (age == 35) {
					boss.sound(ModSounds.BITE, 1);
				}
			}
			case JET -> {
				if (age < 7) {
					face(12);
				}
				if (age == 7) {
					BossEffect.jet(boss, ground(ahead(EffectMath.jet(boss.bossKind()).pivot(), 0)), boss.getYRot(), 19, 34, medium());
					boss.sound(ModSounds.INFLATE, 1.1F);
				}
			}
			case SPIN -> spin(level, age);
			case BUBBLES -> bubbles(level, age);
			case DASH -> {
				if (age < 3) {
					face(40);
				}
				if (age == 3) {
					aim(5, 4, 13);
				}
				if (age == 14) {
					boss.sound(ModSounds.SWIPE, 1.2F);
				}
				if (rushing(age, 15, 29)) {
					rush(level, 2, 2.4, medium());
				}
				if (age == 28) {
					boss.sound(ModSounds.BITE, 1.3F);
				}
			}
			default -> { }
		}
	}

	/** Turns towards its target only slowly, so a sharp turn gets out of its way. */
	private void spin(ServerLevel level, int age) {
		if (age == 0) {
			drift = forward(yawTo(spot()));
			BossEffect.circle(boss, ground(boss.position()), 4.4F, SPIN_START, medium());
		}
		if (age >= SPIN_START && age < SPIN_END) {
			Vec3 way = spot().subtract(boss.position()).multiply(1, 0, 1);
			if (way.length() > 1) {
				drift = drift.add(way.normalize().scale(0.09)).normalize();
			}
			if (flat(boss.position().add(drift.scale(2)).subtract(home)) > CHARGE_RADIUS - 4) {
				// Bounces off the edge.
				drift = home.subtract(boss.position()).multiply(1, 0, 1).normalize();
			}
			step(drift, 0.35);
			rush(level, 0, 3.8, medium());
			if (age % 8 == 2) {
				boss.sound(ModSounds.SWIPE, 0.7F);
			}
			if (boss.enraged() && (age - SPIN_START) % 16 == 0) {
				BossEffect.wave(boss, waveGround(boss.position()), 0.6F, 24, 0, light());
			}
		}
	}

	private void bubbles(ServerLevel level, int age) {
		face(8);
		if (age != 22 && age != 32 && age != 42) {
			return;
		}
		boss.sound(ModSounds.SPIT, 1.5F);
		for (LivingEntity victim : victims(level)) {
			Vec3 way = victim.position().subtract(boss.position()).multiply(1, 0, 1);
			for (int i = -1; i <= 1; i++) {
				lob(ahead(2.7, 0), boss.position().add(way.yRot((float) (i * 7 / Math.max(7, way.length())))), 2.4F, 26, 60, light());
			}
		}
	}

	@Override
	protected float weight(BossMove move, int age) {
		return move == Move.SPIN && age > SPIN_START && age < SPIN_END && age % 6 == 0 ? 0.6F : 0;
	}
}
