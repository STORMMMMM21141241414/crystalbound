package io.github.crystalbound.client.map.mixin;

import io.github.crystalbound.client.map.DioramaMap;
import java.nio.file.Path;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The walked map gets its own folder, for the map that is open and for the other dimensions alike. */
@Pseudo
@Mixin(targets = "dev.diorama.Maps", remap = false)
public class DioramaMapsMixin {
	@Inject(method = "tileFolder", at = @At("RETURN"), cancellable = true)
	private void crystalbound$folder(CallbackInfoReturnable<Path> result) {
		result.setReturnValue(DioramaMap.folder(result.getReturnValue()));
	}
}
