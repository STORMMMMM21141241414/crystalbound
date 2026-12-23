package io.github.crystalbound.client.mixin;

import io.github.crystalbound.client.CosmosSky;
import io.github.crystalbound.client.EndSky;
import net.minecraft.client.renderer.SkyRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The arenas of the story have the kind of sky of the End, but one of their own. Eyes can open in that of the End itself. */
@Mixin(SkyRenderer.class)
abstract class SkyRendererMixin {
	@Inject(method = "renderEndSky", at = @At("HEAD"), cancellable = true)
	private void crystalbound$cosmos(CallbackInfo info) {
		if (CosmosSky.render()) {
			info.cancel();
		}
	}

	@Inject(method = "renderEndSky", at = @At("TAIL"))
	private void crystalbound$eyes(CallbackInfo info) {
		EndSky.render();
	}
}
