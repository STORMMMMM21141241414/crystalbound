package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.boss.AttackChoice.Attack;
import io.github.crystalbound.nether.Songs;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * A choir of quartz pipes. All her attacks strike on a beat of {@link #BEAT} ticks of her animations, and from half health on they are played
 * faster. Every now and then the four pillars play a melody. Whoever plays it back in the right order cracks her shell.
 */
public final class AchromaFight extends NetherFight {
	/** Of the animations, like everything in tools/boss_achroma.py. */
	public static final int BEAT = 16;

	public enum Move implements BossMove {
		IDLE(0), AWAKEN(100), ROAR(60), DEATH(110),
		/** Swings both arms of pipes, one beat each. */
		SWING(80),
		/** Three high notes, and the floor breaks where players stand. */
		HIGH(96),
		/** Low notes push everybody away. */
		LOW(96),
		/** Five lines like those of a sheet of music. */
		STAVE(96),
		/** Rings of sound with a way between them. */
		SCALE(112),
		/** All six mouths. Only one spot in the hall is quiet, and it moves. */
		CHOIR(208),
		DAZED(120);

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
			return this == SWING;
		}
	}

	private static final List<Attack> ATTACKS = List.of(close(Move.SWING, 6, 12), everywhere(Move.HIGH, 4), everywhere(Move.LOW, 3), from(Move.STAVE, 4, 4), everywhere(Move.SCALE, 3));
	private static final List<String> LIMBS = List.of("skirt", "body", "chest", "crown", "arm_r", "arm_r_fore", "arm_l", "arm_l_fore");
	/** Between two melodies, and how long there is time for the answer. */
	private static final int SILENCE = 420;
	private static final int PATIENCE = 420;

	private List<Integer> melody = List.of();
	private int played;
	private int next = 200;
	private int until;

	AchromaFight(Beast boss) {
		super(boss);
	}

	@Override
	protected List<String> limbs() {
		return LIMBS;
	}

	@Override
	protected List<Attack> attacks() {
		return ATTACKS;
	}

	@Override
	protected BossMove big() {
		return Move.CHOIR;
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
		return 10;
	}

	@Override
	protected double walkSpeed() {
		return boss.enraged() ? 0.15 : 0.11;
	}

	/** She glides. */
	@Override
	protected double stride() {
		return 0;
	}

	/** The beat gets faster. */
	@Override
	protected boolean quick(BossMove move) {
		return boss.getHealth() < boss.getMaxHealth() * 0.5F && move.ordinal() > BossMove.DEATH && !move.helpless();
	}

	/** Quartz is hard as long as it has no cracks. */
	@Override
	protected double damageFactor(DamageSource source) {
		return boss.move().helpless() ? 1.25 : 0.85;
	}

	// ---- the melody ----
	/** What the pillars have played and what has to be played back, or nothing. */
	public List<Integer> melody() {
		return melody;
	}

	@Override
	protected void always(ServerLevel level) {
		int beat = Math.round(BEAT / boss.pace());
		if (boss.move().ordinal() > BossMove.DEATH && !boss.move().helpless() && (int) boss.moveTime(0) % BEAT < boss.pace()) {
			boss.sound(ModSounds.BEAT, 1);
			// Whoever plays without sound sees it.
			level.sendParticles(ParticleTypes.NOTE, boss.getX(), boss.getY() + 13, boss.getZ(), 0, (boss.tickCount / beat % 4) / 4.0, 0, 0, 1);
		}
		if (melody.isEmpty()) {
			if (--next <= 0 && !boss.move().helpless() && boss.move() != Move.CHOIR) {
				List<Integer> tones = new ArrayList<>();
				int last = -1;
				for (int i = boss.enraged() ? 5 : 4; i > 0; i--) {
					int tone = random().nextInt(3);
					last = tone >= last && last >= 0 ? tone + 1 : tone;
					tones.add(last);
				}
				melody = List.copyOf(tones);
				repeatMelody(level, 10);
			}
		} else if (boss.tickCount > until || boss.move().helpless()) {
			silence();
		}
	}

	private void repeatMelody(ServerLevel level, int delay) {
		played = 0;
		Songs.play(level, middle(), melody, true, delay, 12);
		until = boss.tickCount + delay + melody.size() * 12 + PATIENCE;
	}

	private void silence() {
		melody = List.of();
		next = SILENCE;
	}

	/** Somebody has struck a pillar. */
	public void played(ServerLevel level, int tone) {
		if (melody.isEmpty() || boss.move().helpless() || boss.isDeadOrDying()) {
			return;
		}
		if (melody.get(played) != tone) {
			level.playSound(null, middle(), ModSounds.CRYSTAL_WARNING, boss.getSoundSource(), 2, 0.6F);
			repeatMelody(level, 24);
			return;
		}
		if (++played < melody.size()) {
			return;
		}
		silence();
		boss.sound(ModSounds.QUARTZ_CRACK, 0.8F);
		level.sendParticles(ParticleTypes.FIREWORK, boss.getX(), boss.getY() + 7, boss.getZ(), 120, 1.4, 4, 1.4, 0.25);
		start(Move.DAZED);
	}

	// ---- attacks ----
	@Override
	protected void attack(ServerLevel level, BossMove move, int age) {
		boolean enraged = boss.enraged();
		switch ((Move) move) {
			case SWING -> {
				if (age < 14 || age > 34 && age < 40) {
					face(8);
				}
				if (age == 12) {
					arc(7, 75, 6, 3.6F, until(age, 32), 0, medium());
				}
				if (age == 40) {
					BossEffect.circle(boss, ground(ahead(6.5, 0)), 5.4F, until(age, 64), medium());
				}
			}
			case HIGH -> {
				face(4);
				if (age >= 12 && age <= 44 && (age - 12) % BEAT == 0) {
					boss.sound(ModSounds.CHOIR_HIGH, 1 + (age - 12) / 160F);
					for (LivingEntity victim : victims(level)) {
						BossEffect.circle(boss, ground(victim.position()), 3.2F, until(age, age + 36), medium());
						if (enraged) {
							BossEffect.circle(boss, ground(inside(around(victim.position(), 5, 8), HALL)), 3.2F, until(age, age + 36), medium());
						}
					}
				}
				if (age == 48) {
					wreckage(level).crater(ground(spot()), 3, 2, 20);
				}
			}
			case LOW -> {
				face(4);
				if (age >= 32 && age <= 64 && age % BEAT == 0) {
					boss.sound(ModSounds.CHOIR_LOW, 1);
					BossEffect.wave(boss, waveGround(boss.position()), 0.62F, 26, 0, light());
					for (LivingEntity victim : victims(level)) {
						if (victim.onGround()) {
							boss.push(victim, 1.1);
						}
					}
				}
			}
			case STAVE -> {
				if (age < 12) {
					face(9);
				}
				if (age == 12 || age == 44 && enraged) {
					Vec3 way = forward(boss.getYRot() + (age == 44 ? 90 : 0));
					Vec3 middle = age == 44 ? home : boss.position();
					Vec3 side = new Vec3(-way.z, 0, way.x);
					for (int i = -2; i <= 2; i++) {
						Vec3 start = middle.add(side.scale(i * 5.2)).subtract(way.scale(24));
						// One line after the other within the beat.
						BossEffect.line(boss, ground(start), yaw(way), 48, 2.1F, until(age, age + 36 + (i + 2) * 4), medium());
					}
					boss.sound(ModSounds.CHOIR_HIGH, 0.8F);
				}
			}
			case SCALE -> {
				if (age == 12) {
					for (int i = 0; i < 4; i++) {
						BossEffect.donut(boss, ground(boss.position()), i * 5.5F + 0.5F, i * 5.5F + 4.6F, until(age, 48 + i * BEAT), medium(), false);
					}
				}
				if (age >= 48 && age <= 96 && age % BEAT == 0) {
					level.playSound(null, boss.blockPosition(), ModSounds.QUARTZ_CHIME, boss.getSoundSource(), 4, Songs.pitch(age / BEAT - 3));
				}
			}
			case CHOIR -> choir(level, age);
			default -> { }
		}
	}

	/** One spot is quiet. All else in the hall is struck, four times. */
	private void choir(ServerLevel level, int age) {
		if (age < 16) {
			face(5);
		}
		if (age >= 16 && age <= 160 && (age - 16) % 48 == 0) {
			Vec3 quiet = ground(inside(age == 16 ? around(home, 6, 14) : around(quietSpot, 6, 10), 15));
			quietSpot = quiet;
			BossEffect.donut(boss, quiet, 3.2F, 44, until(age, age + 48), heavy(), true);
			boss.sound(ModSounds.CHOIR_LOW, 0.7F);
		}
		if (age >= 16 && age < 208 && age % 3 == 0) {
			for (int i = 0; i < 12; i++) {
				double angle = i * Math.PI / 6;
				level.sendParticles(ParticleTypes.END_ROD, true, true, quietSpot.x + Math.cos(angle) * 3, quietSpot.y + 0.2, quietSpot.z + Math.sin(angle) * 3, 0, 0, 0.12, 0, 1);
			}
		}
		if (age >= 64 && (age - 64) % 48 == 0 && age <= 208) {
			boss.sound(ModSounds.ACHROMA_ROAR, 1 + (age - 64) / 400F);
		}
	}

	/** Where nothing is heard in the big attack. */
	private Vec3 quietSpot = Vec3.ZERO;

	@Override
	protected float weight(BossMove move, int age) {
		return switch ((Move) move) {
			case SWING -> age == 32 || age == 64 ? 1.2F : 0;
			case LOW -> age >= 32 && age <= 64 && age % BEAT == 0 ? 1 : 0;
			case CHOIR -> age >= 64 && (age - 64) % 48 == 0 ? 2.2F : 0;
			default -> 0;
		};
	}
}
