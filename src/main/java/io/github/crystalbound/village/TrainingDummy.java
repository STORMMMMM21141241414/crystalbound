package io.github.crystalbound.village;

import io.github.crystalbound.ModAttachments;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.Level;

/** Takes every blow and says how strong it was. Its posture can be broken like that of an enemy. */
public class TrainingDummy extends PathfinderMob implements Enemy {
	private static final int REST = 100;
	private float last;
	private float sum;
	private int began;
	private int hitAt = -REST;

	public TrainingDummy(EntityType<? extends TrainingDummy> type, Level level) {
		super(type, level);
		setPersistenceRequired();
	}

	public static AttributeSupplier.Builder createAttributes() {
		return createMobAttributes().add(Attributes.MAX_HEALTH, 1024).add(Attributes.KNOCKBACK_RESISTANCE, 1).add(Attributes.MOVEMENT_SPEED, 0);
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			return super.hurtServer(level, source, damage);
		}
		setHealth(getMaxHealth());
		boolean hurt = super.hurtServer(level, source, Math.min(damage, 1000));
		float taken = getMaxHealth() - getHealth();
		setHealth(getMaxHealth());
		if (taken > 0) {
			if (tickCount - hitAt >= REST) {
				sum = 0;
				began = tickCount;
			}
			hitAt = tickCount;
			last = taken;
			sum += taken;
			show();
		}
		return hurt;
	}

	/** Damage of the last blow, damage per second since the first one and what is left of its posture. */
	private void show() {
		double seconds = Math.max(1, (hitAt - began) / 20.0);
		int posture = Math.max(0, getAttachedOrElse(ModAttachments.POSTURE, 100));
		setCustomName(Component.translatable("entity.crystalbound.training_dummy.damage", number(last), number(sum / seconds), posture));
		setCustomNameVisible(true);
	}

	private static String number(double value) {
		return String.format(Locale.ROOT, "%.1f", value);
	}

	public float lastDamage() {
		return last;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide() || !hasCustomName()) {
			return;
		}
		if (tickCount - hitAt >= REST) {
			setCustomName(null);
			setCustomNameVisible(false);
		} else if (tickCount % 2 == 0) {
			show();
		}
	}

	@Override
	protected void registerGoals() {
	}

	/** Golems and guards leave it alone. */
	@Override
	public boolean canBeSeenAsEnemy() {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean canBeLeashed() {
		return false;
	}

	@Override
	public boolean removeWhenFarAway(double distance) {
		return false;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return SoundEvents.ARMOR_STAND_HIT;
	}
}
