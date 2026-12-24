package io.github.crystalbound.client.mixin;

import io.github.crystalbound.herald.Pieces;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Whoever stands on a piece of the island moves with it, before they take their own step. */
@Mixin(LocalPlayer.class)
abstract class LocalPlayerMixin {
	@Inject(method = "tick", at = @At("HEAD"))
	private void crystalbound$carried(CallbackInfo info) {
		Pieces.carry((LocalPlayer) (Object) this);
	}
}
