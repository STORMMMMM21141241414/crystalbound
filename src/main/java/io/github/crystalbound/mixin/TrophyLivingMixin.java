package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.crystalbound.trophy.Trophies;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Serpent Antidote. */
@Mixin(LivingEntity.class)
abstract class TrophyLivingMixin {
	@ModifyReturnValue(method = "canBeAffected", at = @At("RETURN"))
	private boolean crystalbound$cured(boolean can, MobEffectInstance effect) {
		return can && !Trophies.immune((LivingEntity) (Object) this, effect);
	}
}
