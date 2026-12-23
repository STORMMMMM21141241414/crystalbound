package io.github.crystalbound.client.mixin;

import io.github.crystalbound.client.Blackness;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
public abstract class LightmapMixin {
	@Inject(method = "extract", at = @At("TAIL"))
	private void crystalbound$darken(LightmapRenderState state, float partialTicks, CallbackInfo info) {
		float light = Blackness.light(partialTicks);
		if (light < 1 && state.needsUpdate) {
			state.blockFactor *= light;
			state.skyFactor *= light;
			state.ambientColor = new org.joml.Vector3f(state.ambientColor).mul(light);
			state.brightness *= light;
		}
	}
}
