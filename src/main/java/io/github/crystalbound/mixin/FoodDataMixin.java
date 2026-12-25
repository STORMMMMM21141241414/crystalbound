package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.crystalbound.gear.GearEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Spring Prayer: food gives back more health. */
@Mixin(FoodData.class)
abstract class FoodDataMixin {
	@WrapOperation(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;heal(F)V"))
	private void crystalbound$heal(ServerPlayer player, float amount, Operation<Void> heal) {
		heal.call(player, amount * GearEffects.meal(player));
	}
}
