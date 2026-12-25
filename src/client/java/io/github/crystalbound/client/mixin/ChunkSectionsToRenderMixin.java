package io.github.crystalbound.client.mixin;

import io.github.crystalbound.client.EndSky;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After the end of all things there is nothing but the pieces. What still lies further away would hide the eyes below. */
@Mixin(ChunkSectionsToRender.class)
abstract class ChunkSectionsToRenderMixin {
	@Inject(method = "renderGroup", at = @At("HEAD"), cancellable = true)
	private void crystalbound$nothing(CallbackInfo info) {
		if (EndSky.hollow()) {
			info.cancel();
		}
	}
}
