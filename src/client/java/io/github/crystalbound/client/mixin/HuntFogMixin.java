package io.github.crystalbound.client.mixin;

import io.github.crystalbound.client.NetherView;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.fog.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Fog in the forest of the hunter. */
@Mixin(FogRenderer.class)
abstract class HuntFogMixin {
	@Inject(method = "setupFog", at = @At("RETURN"))
	private void crystalbound$hunt(CallbackInfoReturnable<FogData> info) {
		NetherView.fog(info.getReturnValue(), Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
	}
}
