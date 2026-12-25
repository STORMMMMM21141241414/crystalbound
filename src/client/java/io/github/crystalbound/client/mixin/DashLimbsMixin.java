package io.github.crystalbound.client.mixin;

import io.github.crystalbound.client.DashLook;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Arms and legs of a dodge, for the body and for the armour on it. */
@Mixin(HumanoidModel.class)
abstract class DashLimbsMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
	private void crystalbound$dash(HumanoidRenderState state, CallbackInfo info) {
		DashLook.limbs(state, state.bodyRot, (HumanoidModel<?>) (Object) this);
	}
}
