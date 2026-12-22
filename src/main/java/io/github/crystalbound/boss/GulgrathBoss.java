package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** The giant toad of the mist marsh. {@link GulgrathFight} decides what it does. */
public final class GulgrathBoss extends Boss {
	public GulgrathBoss(EntityType<? extends GulgrathBoss> type, Level level) {
		super(type, level, BossKind.GULGRATH);
	}

	@Override
	protected BossFight createFight() {
		return new GulgrathFight(this);
	}

	@Override
	protected int fallTick() {
		return GulgrathFight.DEATH_FALL;
	}

	/** Sinks into the mud, only bubbles are left. */
	@Override
	protected void vanish(ServerLevel level) {
		sound(ModSounds.DIG, 0.7F);
		sound(ModSounds.SPLAT, 0.6F);
		level.sendParticles(ParticleTypes.EXPLOSION, true, true, getX(), getY() + 0.5, getZ(), 14, 2.5, 0.4, 2.5, 0);
		level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, true, true, getX(), getY() + 0.5, getZ(), 40, 2.5, 0.4, 2.5, 0.03);
		fight().wreckage(level).crater(position(), 6, 2, 40);
	}

	@Override
	protected double stride(BossMove move) {
		return move == GulgrathMove.IDLE ? 3.2 : 0;
	}

	@Override
	protected void feelMove(BossMove move, int age) {
		switch ((GulgrathMove) move) {
			case AWAKEN -> {
				if (age > 8 && age < GulgrathFight.AWAKEN_BURST && age % 6 == 0) {
					quake(0.5F, 14, 0.2);
				} else if (age == GulgrathFight.AWAKEN_BURST) {
					quake(2.6F, 110, 0.7);
				} else if (age == GulgrathFight.AWAKEN_LAND) {
					quake(2.4F, 80, 0.5);
				}
			}
			case ROAR -> {
				if (age >= 24 && age < 48 && age % 3 == 0) {
					quake(1.2F, 14, 0.4);
				}
			}
			case SLAM -> {
				if (age == GulgrathFight.SLAM_JUMP) {
					quake(0.9F, 50, 0.4);
				}
			}
			case BURROW -> {
				if (age >= 6 && age < 34 && age % 3 == 0) {
					quake(0.6F, 26, 0.45);
				}
			}
			case TUNNEL -> {
				if (age % 4 == 0) {
					quake(0.45F, 16, 0.25);
				}
			}
			case ERUPT -> {
				if (age < GulgrathFight.ERUPT_HIT && age % 4 == 0) {
					quake(0.3F + age * 0.04F, 10 + age, 0.2);
				} else if (age == GulgrathFight.ERUPT_HIT) {
					quake(3, 140, 0.8);
				}
			}
			case DEATH -> {
				if (age == fallTick()) {
					quake(2.8F, 90, 0.5);
				} else if (age > fallTick() && age % 6 == 0) {
					quake(0.4F, 12, 0.15);
				}
			}
			default -> { }
		}
	}

	/** Nothing burns in a swamp: only mud flies. */
	@Override
	protected ParticleOptions cloud() {
		return new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MUD.defaultBlockState());
	}

	@Override
	protected void roar(float pitch) {
		sound(ModSounds.GULGRATH_ROAR, pitch);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return move().ordinal() == BossMove.IDLE ? ModSounds.CROAK : null;
	}

	@Override
	protected float getSoundVolume() {
		return 3;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.GULGRATH_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.GULGRATH_DEATH;
	}

	/** Under the ground it is as bright as right above it, or what sticks out would be black. */
	@Override
	public Vec3 getLightProbePosition(float partialTick) {
		Vec3 eyes = super.getLightProbePosition(partialTick);
		BlockPos.MutableBlockPos pos = BlockPos.containing(eyes).mutable();
		for (int i = 0; i < 16 && level().getBlockState(pos).isSolidRender(); i++) {
			pos.move(0, 1, 0);
		}
		return new Vec3(eyes.x, Math.max(eyes.y, pos.getY() + 0.5), eyes.z);
	}
}
