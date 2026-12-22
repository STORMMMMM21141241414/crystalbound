package io.github.crystalbound.mixin;

import io.github.crystalbound.ModAttachments;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class PlayerMixin {
	@Inject(method = "getDesiredPose", at = @At("HEAD"), cancellable = true)
	private void crystalbound$slide(CallbackInfoReturnable<Pose> info) {
		if (((Player) (Object) this).hasAttached(ModAttachments.SLIDING)) {
			info.setReturnValue(Pose.SWIMMING);
		}
	}
}
