package io.github.crystalbound.client.mixin;

import io.github.crystalbound.client.ArenaView;
import io.github.crystalbound.client.CosmosSky;
import io.github.crystalbound.client.EndSky;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.SkyRenderer;
import net.minecraft.client.renderer.state.level.SkyRenderState;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The arenas of the story have the kind of sky of the End, but one of their own. That of the End itself is black around the main island, and eyes can open in it. */
@Mixin(SkyRenderer.class)
abstract class SkyRendererMixin {
	@Inject(method = "renderEndSky", at = @At("HEAD"), cancellable = true)
	private void crystalbound$cosmos(CallbackInfo info) {
		if (CosmosSky.render()) {
			info.cancel();
		} else if (EndSky.black()) {
			EndSky.render();
			info.cancel();
		}
	}

	/** They have it although they lie in the Overworld. */
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void crystalbound$below(ClientLevel level, float partialTicks, Camera camera, SkyRenderState state, CallbackInfo info) {
		if (ArenaView.site() != null) {
			state.skybox = DimensionType.Skybox.END;
			state.endFlashIntensity = 0;
		}
		if (EndSky.black()) {
			state.endFlashIntensity = 0;
		}
	}
}
