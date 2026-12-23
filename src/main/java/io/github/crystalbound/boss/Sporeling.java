package io.github.crystalbound.boss;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** One of Mycelia's children. Runs after players, and is gone together with her. */
public final class Sporeling extends Monster {
	private static final int VISIT = 200;

	private Boss mother;
	/** Whoever wears a Spore Child: then it only draws enemies away. */
	private LivingEntity friend;

	public Sporeling(EntityType<? extends Sporeling> type, Level level) {
		super(type, level);
		xpReward = 0;
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMonsterAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.ATTACK_DAMAGE, 5).add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.FOLLOW_RANGE, 48);
	}

	/** Only dreamt: it casts no shadow. */
	private static final EntityDataAccessor<Boolean> DREAM = SynchedEntityData.defineId(Sporeling.class, EntityDataSerializers.BOOLEAN);
	/** The only real one in a dream. */
	private boolean awake;

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		super.defineSynchedData(data);
		data.define(DREAM, false);
	}

	public boolean dream() {
		return entityData.get(DREAM);
	}

	/** Whether hitting this one ends the dream. */
	public boolean real() {
		return awake;
	}

	void dreamt() {
		entityData.set(DREAM, true);
	}

	void wake() {
		awake = true;
	}

	void settle() {
		awake = false;
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if ((dream() || awake) && mother != null && mother.fight() instanceof MyceliaFight fight && source.getEntity() instanceof Player player) {
			boolean real = awake;
			fight.touched(level, this, player);
			awake = false;
			return !real || super.hurtServer(level, source, damage);
		}
		return super.hurtServer(level, source, damage);
	}

	void belongTo(Boss mother, LivingEntity target) {
		this.mother = mother;
		setTarget(target);
	}

	boolean isChildOf(Boss boss) {
		return mother == boss;
	}

	public void protect(LivingEntity friend) {
		this.friend = friend;
		goalSelector.removeAllGoals(goal -> true);
		targetSelector.removeAllGoals(goal -> true);
	}

	/** Its friend cannot hit it. */
	@Override
	public boolean isAttackable() {
		return friend == null;
	}

	@Override
	protected void registerGoals() {
		goalSelector.addGoal(1, new MeleeAttackGoal(this, 1, true));
		targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, false));
	}

	@Override
	public void tick() {
		super.tick();
		if (friend != null) {
			if (tickCount % 10 == 1) {
				level().getEntitiesOfClass(Mob.class, getBoundingBox().inflate(14), mob -> mob instanceof Enemy && !(mob instanceof Boss) && mob.getTarget() == friend).forEach(mob -> mob.setTarget(this));
			}
			if (tickCount > VISIT) {
				kill((ServerLevel) level());
			}
			return;
		}
		if (!level().isClientSide() && tickCount > 5 && isAlive() && (mother == null || mother.isRemoved() || mother.isDeadOrDying())) {
			kill((ServerLevel) level());
		}
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.FUNGUS_BREAK;
	}

	@Override
	protected SoundEvent getDeathSound() {
		return SoundEvents.MOOSHROOM_CONVERT;
	}
}
