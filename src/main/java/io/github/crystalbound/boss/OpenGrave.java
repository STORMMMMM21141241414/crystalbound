package io.github.crystalbound.boss;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModSounds;
import java.util.UUID;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * A grave that Mournhild has opened. A fallen knight comes out of it, from half of her health on again and again, until somebody closes
 * it: three blows or three touches.
 */
public final class OpenGrave extends Monster {
	private static final int BLOWS = 3;
	/** Between the fall of a knight and the next time it rises. */
	private static final int REST = 160;
	/** Ticks between two blows that count. */
	private static final int PAUSE = 6;

	private Boss warden;
	private UUID knight;
	/** Ticks until its knight rises, or -1. */
	private int rises = -1;
	private int blows;
	private int lastBlow;

	public OpenGrave(EntityType<? extends OpenGrave> type, Level level) {
		super(type, level);
		xpReward = 0;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMonsterAttributes().add(Attributes.MAX_HEALTH, BLOWS).add(Attributes.KNOCKBACK_RESISTANCE, 1);
	}

	void belongTo(Boss warden) {
		this.warden = warden;
	}

	boolean isGraveOf(Boss boss) {
		return warden == boss;
	}

	/** Lets a knight rise after this many ticks, if none of this grave is there. */
	void call(int ticks) {
		if (isFree()) {
			rises = ticks;
		}
	}

	/** Neither is its knight up, nor is it on its way. */
	boolean isFree() {
		return rises < 0 && !isUp();
	}

	private boolean isUp() {
		return knight != null && level() instanceof ServerLevel level && level.getEntity(knight) instanceof FallenKnight up && up.isAlive();
	}

	@Override
	protected void registerGoals() {
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	protected void doPush(net.minecraft.world.entity.Entity other) {
	}

	@Override
	public void tick() {
		super.tick();
		setYBodyRot(getYRot());
		setYHeadRot(getYRot());
		if (!(level() instanceof ServerLevel level) || isRemoved()) {
			return;
		}
		if (warden == null || warden.isRemoved() || warden.isDeadOrDying()) {
			close(level);
			return;
		}
		if (tickCount % 5 == 0) {
			level.sendParticles(ParticleTypes.SOUL, getX(), getY() + 0.3, getZ(), 1, 0.4, 0.1, 0.6, 0.02);
		}
		if (rises >= 0 && rises-- == 0) {
			rise(level);
		} else if (rises < 0 && knight != null && !isUp()) {
			knight = null;
			if (warden.enraged()) {
				rises = REST;
			} else {
				// Its rest is peaceful.
				close(level);
			}
		}
		if (rises > 0 && rises < 30) {
			dust(level, 4);
		}
	}

	private void rise(ServerLevel level) {
		FallenKnight up = ModEntities.FALLEN_KNIGHT.create(level, EntitySpawnReason.MOB_SUMMONED);
		up.snapTo(getX(), getY(), getZ(), getYRot(), 0);
		up.belongTo(warden, warden.fight().target);
		level.addFreshEntity(up);
		knight = up.getUUID();
		dust(level, 40);
		level.playSound(null, blockPosition(), ModSounds.GRAVE_OPEN, getSoundSource(), 1.6F, 1);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (source.getEntity() instanceof Player) {
			blow(level);
			return true;
		}
		return false;
	}

	@Override
	public InteractionResult mobInteract(Player player, InteractionHand hand) {
		if (level() instanceof ServerLevel level) {
			blow(level);
		}
		return InteractionResult.SUCCESS;
	}

	private void blow(ServerLevel level) {
		if (tickCount - lastBlow < PAUSE) {
			return;
		}
		lastBlow = tickCount;
		dust(level, 16);
		level.playSound(null, blockPosition(), ModSounds.GRAVE_STRIKE, getSoundSource(), 0.8F, 1.3F + 0.15F * blows);
		if (++blows >= BLOWS) {
			close(level);
		}
	}

	void close(ServerLevel level) {
		dust(level, 50);
		level.sendParticles(ParticleTypes.SCULK_SOUL, getX(), getY() + 0.6, getZ(), 6, 0.4, 0.3, 0.6, 0.03);
		level.playSound(null, blockPosition(), ModSounds.GRAVE_STRIKE, getSoundSource(), 1.4F, 0.8F);
		discard();
	}

	private void dust(ServerLevel level, int count) {
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.COARSE_DIRT.defaultBlockState()), getX(), getY() + 0.4, getZ(), count, 0.6, 0.25, 0.9, 0.08);
	}

	/** Players walk over it. */
	@Override
	public boolean canBeCollidedWith(net.minecraft.world.entity.Entity other) {
		return false;
	}

	@Override
	public void knockback(double strength, double x, double z) {
	}

	@Override
	public Vec3 getDeltaMovement() {
		return super.getDeltaMovement().multiply(0, 1, 0);
	}

	@Override
	public void setTarget(LivingEntity target) {
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}
}
