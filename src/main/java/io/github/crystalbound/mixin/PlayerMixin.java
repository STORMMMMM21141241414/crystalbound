package io.github.crystalbound.mixin;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.gear.GearEffects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class PlayerMixin {
	@ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
	private float crystalbound$hunger(float amount) {
		return (Object) this instanceof ServerPlayer player ? amount * GearEffects.hunger(player) : amount;
	}

	@Inject(method = "getDesiredPose", at = @At("HEAD"), cancellable = true)
	private void crystalbound$slide(CallbackInfoReturnable<Pose> info) {
		if (((Player) (Object) this).hasAttached(ModAttachments.SLIDING)) {
			info.setReturnValue(Pose.SWIMMING);
		}
	}
}
