package io.github.crystalbound.client.mixin;

import io.github.crystalbound.client.UpsideView;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Rolls the picture for whoever walks on the ceiling. */
@Mixin(Camera.class)
abstract class UpsideCameraMixin {
	@Shadow
	@Final
	private Quaternionf rotation;
	@Shadow
	@Final
	private Vector3f up;
	@Shadow
	@Final
	private Vector3f left;

	@Inject(method = "setRotation", at = @At("TAIL"))
	private void crystalbound$roll(float yaw, float pitch, CallbackInfo info) {
		float roll = UpsideView.roll(Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false));
		if (roll > 0) {
			rotation.rotateZ(roll);
			up.set(0, 1, 0).rotate(rotation);
			left.set(-1, 0, 0).rotate(rotation);
		}
	}
}
