package io.github.crystalbound.client.mixin;

import io.github.crystalbound.client.UpsideView;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Left stays left on the screen while the picture is upside down. */
@Mixin(KeyboardInput.class)
abstract class UpsideInputMixin extends ClientInput {
	@Inject(method = "tick", at = @At("TAIL"))
	private void crystalbound$mirror(CallbackInfo info) {
		if (UpsideView.mirrored()) {
			moveVector = new Vec2(-moveVector.x, moveVector.y);
		}
	}
}
