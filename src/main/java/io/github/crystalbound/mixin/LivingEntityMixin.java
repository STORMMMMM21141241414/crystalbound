package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.gear.RealmEffectsA;
import io.github.crystalbound.gear.RealmEffectsB;
import io.github.crystalbound.gear.RealmEffectsF;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
	private float crystalbound$damage(float damage, @Local(argsOnly = true) DamageSource source) {
		return Combat.incoming((LivingEntity) (Object) this, source, damage);
	}

	/** Smoke Bomb: nobody finds a hidden player. */
	@ModifyReturnValue(method = "canAttack", at = @At("RETURN"))
	private boolean crystalbound$hidden(boolean can, LivingEntity target) {
		if (can && (Object) this instanceof PalEntity pal && target instanceof ServerPlayer player && GearEffects.frightens(player, pal)) {
			return false;
		}
		return can && !Combat.blinded((LivingEntity) (Object) this) && (!Combat.hidden(target) || Combat.isBoss((LivingEntity) (Object) this));
	}

	@ModifyReturnValue(method = "getVisibilityPercent", at = @At("RETURN"))
	private double crystalbound$noticedLater(double visibility) {
		return (Object) this instanceof ServerPlayer player ? visibility * GearEffects.visibility(player) : visibility;
	}

	/** Steadfast: no knockback while a heavy hit is charged or lands, or behind the Keystone Shield. */
	@Inject(method = "knockback(DDD)V", at = @At("HEAD"), cancellable = true)
	private void crystalbound$steadfast(double power, double x, double z, CallbackInfo info) {
		if ((Object) this instanceof ServerPlayer player && (Combat.steadfast(player) || GearEffects.rooted(player))) {
			info.cancel();
		}
	}

	/** Twilight Set. */
	@ModifyReturnValue(method = "isPushable", at = @At("RETURN"))
	private boolean crystalbound$slips(boolean pushable) {
		return pushable && !((Object) this instanceof Player player && RealmEffectsF.slips(player));
	}

	/** Soulwillow Set and Glowvein Pin. */
	@ModifyVariable(method = "heal", at = @At("HEAD"), argsOnly = true)
	private float crystalbound$healing(float amount) {
		return (Object) this instanceof ServerPlayer player ? amount * RealmEffectsF.healing(player) * RealmEffectsA.healing(player) : amount;
	}

	/** Hexbound Set. */
	@ModifyVariable(method = "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z", at = @At("HEAD"), argsOnly = true)
	private MobEffectInstance crystalbound$effect(MobEffectInstance effect) {
		return (Object) this instanceof ServerPlayer player ? GearEffects.effect(player, effect) : effect;
	}

	/** Dreamer Set. */
	@ModifyReturnValue(method = "canBeAffected", at = @At("RETURN"))
	private boolean crystalbound$immune(boolean can, MobEffectInstance effect) {
		return can && !RealmEffectsB.immune((LivingEntity) (Object) this, effect);
	}

	/** Tidesong Set. The client moves its own player, so both sides ask. */
	@ModifyExpressionValue(method = "travelInWater", at = @At(value = "CONSTANT", args = "floatValue=0.02F"))
	private float crystalbound$swim(float speed) {
		return (Object) this instanceof Player player ? speed * GearEffects.swimming(player) : speed;
	}

	@ModifyReturnValue(method = "applyItemBlocking", at = @At("RETURN"))
	private float crystalbound$block(float blocked, ServerLevel level, DamageSource source, float damage) {
		return (Object) this instanceof ServerPlayer player ? Combat.blocked(player, source, damage, blocked) : blocked;
	}
}
