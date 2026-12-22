package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.crystalbound.combat.Combat;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
	@ModifyVariable(method = "hurtServer", at = @At("HEAD"), argsOnly = true)
	private float crystalbound$damage(float damage, @Local(argsOnly = true) DamageSource source) {
		return Combat.incoming((LivingEntity) (Object) this, source, damage);
	}

	@ModifyReturnValue(method = "applyItemBlocking", at = @At("RETURN"))
	private float crystalbound$block(float blocked, ServerLevel level, DamageSource source, float damage) {
		return (Object) this instanceof ServerPlayer player ? Combat.blocked(player, source, damage, blocked) : blocked;
	}
}
