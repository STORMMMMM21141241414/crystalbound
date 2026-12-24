package io.github.crystalbound.client.map.mixin;

import io.github.crystalbound.client.map.DioramaMap;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Diorama's fog has a soft edge that reaches far over uncovered land. That is lovely around a wide map, but a single chunk
 * disappears below it. While only walked chunks are uncovered, the fog ends where they begin.
 */
@Pseudo
@Mixin(targets = "dev.diorama.render.MapViewport", remap = false)
public class DioramaFogMixin {
	/** How much is known, in the lowest byte. */
	@Shadow
	@Final
	private int[] maskPixels;

	/** The same with a soft edge. */
	@Shadow
	@Final
	private byte[] softBytes;

	@Inject(method = "roundOff", at = @At("HEAD"), cancellable = true)
	private void crystalbound$keepCorners(CallbackInfo info) {
		if (DioramaMap.walkedOnly()) {
			info.cancel();
		}
	}

	@Inject(method = "writeSoft", at = @At("RETURN"))
	private void crystalbound$nothingOverKnownLand(CallbackInfo info) {
		if (DioramaMap.walkedOnly()) {
			for (int i = 0; i < softBytes.length; i++) {
				softBytes[i] = (byte) Math.max(softBytes[i] & 0xFF, maskPixels[i] & 0xFF);
			}
		}
	}
}
