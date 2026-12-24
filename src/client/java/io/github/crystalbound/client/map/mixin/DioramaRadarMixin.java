package io.github.crystalbound.client.map.mixin;

import io.github.crystalbound.client.map.DioramaMap;
import java.util.ArrayList;
import java.util.List;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Everybody Diorama draws on the full map and the minimap comes from here. The player's own arrow and the waypoints do not. */
@Pseudo
@Mixin(targets = "dev.diorama.render.Radar", remap = false)
public class DioramaRadarMixin {
	@Inject(method = "collect", at = @At("HEAD"), cancellable = true)
	private static void crystalbound$nobody(CallbackInfoReturnable<List<?>> result) {
		if (DioramaMap.noIcons()) {
			result.setReturnValue(new ArrayList<>());
		}
	}
}
