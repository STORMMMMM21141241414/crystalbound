package io.github.crystalbound.boss;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Rises from an {@link OpenGrave} and fights for Mournhild. */
public final class FallenKnight extends Monster {
	/** So long it climbs out of the ground. */
	public static final int CLIMB = 24;

	private Boss warden;

	public FallenKnight(EntityType<? extends FallenKnight> type, Level level) {
		super(type, level);
		xpReward = 0;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMonsterAttributes().add(Attributes.MAX_HEALTH, 36).add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.ARMOR, 4).add(Attributes.MOVEMENT_SPEED, 0.25)
				.add(Attributes.KNOCKBACK_RESISTANCE, 0.4).add(Attributes.FOLLOW_RANGE, 64);
	}

	void belongTo(Boss warden, LivingEntity target) {
		this.warden = warden;
		setTarget(target);
	}

	public boolean serves(Boss boss) {
		return warden == boss;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, true));
		targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, false));
	}

	/** Whoever still climbs neither walks nor strikes. */
	@Override
	protected boolean isImmobile() {
		return super.isImmobile() || tickCount < CLIMB;
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level && tickCount > 5 && isAlive() && (warden == null || warden.isRemoved() || warden.isDeadOrDying())) {
			kill(level);
		}
	}

	/** The attacks of its warden go through it. */
	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		Entity attacker = source.getEntity();
		return !(attacker instanceof Boss) && super.hurtServer(level, source, damage);
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return SoundEvents.STRAY_AMBIENT;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.SKELETON_HURT;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.SKELETON_DEATH;
	}
}
