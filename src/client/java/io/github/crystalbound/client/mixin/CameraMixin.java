package io.github.crystalbound.client.mixin;

import io.github.crystalbound.client.CameraShake;
import net.minecraft.client.Camera;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Only the view shakes, never the aim of the player. */
@Mixin(Camera.class)
abstract class CameraMixin {
	@Shadow
	private float xRot;
	@Shadow
	private float yRot;

	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Inject(method = "alignWithEntity", at = @At("TAIL"))
	private void crystalbound$shake(float partialTicks, CallbackInfo info) {
		float yaw = CameraShake.offset(0);
		float pitch = CameraShake.offset(1);
		if (yaw != 0 || pitch != 0) {
			setRotation(yRot + yaw, xRot + pitch);
		}
	}
}
