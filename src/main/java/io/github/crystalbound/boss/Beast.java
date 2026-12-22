package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** The bosses between Gulgrath and the dragons. All that differs between them is in their {@link BeastFight}. */
public final class Beast extends Boss {
	public Beast(EntityType<? extends Beast> type, Level level, BossKind kind) {
		super(type, level, kind);
	}

	@Override
	protected BossFight createFight() {
		return switch (bossKind()) {
			case VESPERGONG -> new VespergongFight(this);
			case CINDRAK -> new CindrakFight(this);
			case MYCELIA -> new MyceliaFight(this);
			case PRISMARA -> new PrismaraFight(this);
			case OSSURON -> new OssuronFight(this);
			case KARKATHEL -> new KarkathelFight(this);
			case HRIMGARD -> new HrimgardFight(this);
			case NIHILEX -> new NihilexFight(this);
			case SOLARETH, NOCTYRR, GULGRATH -> throw new IllegalArgumentException("No beast: " + bossKind());
		};
	}

	private record Voice(SoundEvent roar, SoundEvent hurt, SoundEvent death) {
	}

	private Voice voice() {
		return switch (bossKind()) {
			case VESPERGONG -> new Voice(ModSounds.VESPERGONG_ROAR, ModSounds.VESPERGONG_HURT, ModSounds.VESPERGONG_DEATH);
			case MYCELIA -> new Voice(ModSounds.MYCELIA_ROAR, ModSounds.MYCELIA_HURT, ModSounds.MYCELIA_DEATH);
			case PRISMARA -> new Voice(ModSounds.PRISMARA_ROAR, ModSounds.PRISMARA_HURT, ModSounds.PRISMARA_DEATH);
			case OSSURON -> new Voice(ModSounds.OSSURON_ROAR, ModSounds.OSSURON_HURT, ModSounds.OSSURON_DEATH);
			case KARKATHEL -> new Voice(ModSounds.KARKATHEL_ROAR, ModSounds.KARKATHEL_HURT, ModSounds.KARKATHEL_DEATH);
			case HRIMGARD -> new Voice(ModSounds.HRIMGARD_ROAR, ModSounds.HRIMGARD_HURT, ModSounds.HRIMGARD_DEATH);
			case NIHILEX -> new Voice(ModSounds.NIHILEX_ROAR, ModSounds.NIHILEX_HURT, ModSounds.NIHILEX_DEATH);
			default -> new Voice(ModSounds.CINDRAK_ROAR, ModSounds.CINDRAK_HURT, ModSounds.CINDRAK_DEATH);
		};
	}

	@Override
	protected int fallTick() {
		return BeastFight.FALL;
	}

	@Override
	protected void vanish(ServerLevel level) {
		Theme theme = Theme.of(bossKind());
		sound(theme.strike(), 0.7F);
		sound(ModSounds.COLLAPSE, 1.1F);
		level.sendParticles(ParticleTypes.EXPLOSION, true, true, getX(), getY() + 1.5, getZ(), 14, 2.5, 1, 2.5, 0);
		level.sendParticles(theme.spark(), true, true, getX(), getY() + 1.5, getZ(), 160, 2.5, 1.2, 2.5, 0.2);
		level.sendParticles(theme.other(), true, true, getX(), getY() + 1.5, getZ(), 60, 2.5, 1.2, 2.5, 0.2);
		fight().wreckage(level).crater(position(), 6, 1, 40);
	}

	@Override
	protected double stride(BossMove move) {
		return move.ordinal() == BossMove.IDLE ? ((BeastFight) fight()).stride() : 0;
	}

	@Override
	protected void feelMove(BossMove move, int age) {
		switch (move.ordinal()) {
			case BossMove.AWAKEN -> {
				if (age == BeastFight.RISE) {
					quake(2.6F, 90, 0.6);
				} else if (age > 30 && age < 62 && age % 5 == 0 || age > BeastFight.RISE && age < 92 && age % 3 == 0) {
					quake(0.6F, 12, 0.25);
				}
			}
			case BossMove.ROAR -> {
				if (age >= 24 && age < 48 && age % 3 == 0) {
					quake(1.2F, 14, 0.4);
				}
			}
			case BossMove.DEATH -> {
				if (age == BeastFight.FALL) {
					quake(2.8F, 90, 0.5);
				}
			}
			default -> {
				float strength = ((BeastFight) fight()).weight(move, age);
				if (strength > 0) {
					quake(strength, (int) (strength * 30), 0.15 + strength * 0.2);
				}
			}
		}
	}

	@Override
	protected ParticleOptions cloud() {
		return bossKind() == BossKind.CINDRAK || bossKind() == BossKind.OSSURON || bossKind() == BossKind.VESPERGONG ? ParticleTypes.CAMPFIRE_COSY_SMOKE : Theme.of(bossKind()).spark();
	}

	@Override
	protected void roar(float pitch) {
		sound(voice().roar(), pitch);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected float getSoundVolume() {
		return 3;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return voice().hurt();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return voice().death();
	}
}
