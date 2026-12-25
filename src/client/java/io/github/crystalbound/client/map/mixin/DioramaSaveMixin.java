package io.github.crystalbound.client.map.mixin;

import io.github.crystalbound.client.map.DioramaMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Diorama fills its map in from the world's save, with land that was only loaded or made in advance. It takes null for a save
 * that is not there.
 */
@Pseudo
@Mixin(targets = "dev.diorama.render.SavedChunkImport", remap = false)
public class DioramaSaveMixin {
	@Inject(method = {"start(Ldev/diorama/render/MapLevel;Lnet/minecraft/client/multiplayer/ClientLevel;Ljava/util/function/Consumer;)Ldev/diorama/render/SavedChunkImport;",
			"startShared(Ldev/diorama/render/MapLevel;Lnet/minecraft/client/multiplayer/ClientLevel;Ljava/util/function/Consumer;)Ldev/diorama/render/SavedChunkImport;"}, at = @At("HEAD"), cancellable = true)
	private static void crystalbound$notFromTheSave(CallbackInfoReturnable<Object> result) {
		if (DioramaMap.walkedOnly()) {
			result.setReturnValue(null);
		}
	}
}
