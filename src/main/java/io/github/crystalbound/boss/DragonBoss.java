package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** One of the two dragons. {@link DragonFight} decides what it does. */
public final class DragonBoss extends Boss {
	private final DragonKind kind;

	public DragonBoss(EntityType<? extends DragonBoss> type, Level level, DragonKind kind) {
		super(type, level, kind.boss());
		this.kind = kind;
	}

	@Override
	protected BossFight createFight() {
		return new DragonFight(this);
	}

	public DragonKind kind() {
		return kind;
	}

	@Override
	public DragonMove move() {
		return (DragonMove) super.move();
	}

	private boolean sun() {
		return kind == DragonKind.SOLARETH;
	}

	@Override
	protected int fallTick() {
		return sun() ? 73 : 83;
	}

	@Override
	protected void vanish(ServerLevel level) {
		sound(sun() ? ModSounds.NOVA : ModSounds.OVERLOAD, 0.9F);
		level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, true, true, getX(), getY() + 3, getZ(), 6, 3, 2, 3, 0);
		level.sendParticles(ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, true, true, getX(), getY() + 1, getZ(), 60, 3, 1, 3, 0.03);
		fight().wreckage(level).crater(position(), 8, 2, 45);
	}

	@Override
	protected double stride(BossMove move) {
		return move == DragonMove.CHARGE ? 7 : super.stride(move);
	}

	@Override
	protected void feelMove(BossMove move, int age) {
		if (move == DragonMove.ROAR && age >= 24 && age < 48 && age % 3 == 0) {
			quake(1.4F, 16, 0.45);
		} else if (move == DragonMove.AWAKEN && (age == (sun() ? 62 : 40) || age == 68)) {
			quake(2.2F, 60, 0.5);
		} else if (move == DragonMove.TAKEOFF && age == 15) {
			dust(60, 0.55);
		} else if (move == DragonMove.DEATH && (age == fallTick() || age == DragonMove.DEATH.length(kind) - 2)) {
			quake(4, 90, 0.6);
		}
	}

	@Override
	protected void roar(float pitch) {
		sound(sun() ? ModSounds.SOLARETH_ROAR : ModSounds.NOCTYRR_ROAR, pitch);
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return ModSounds.DRAGON_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return ModSounds.DRAGON_DEATH;
	}
}
