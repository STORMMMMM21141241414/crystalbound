package io.github.crystalbound.client.mixin;

import io.github.crystalbound.client.CameraShake;
import io.github.crystalbound.client.HeraldScene;
import net.minecraft.client.Camera;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Only the view shakes, never the aim of the player. */
@Mixin(Camera.class)
abstract class CameraMixin {
	@Shadow
	private Vec3 position;
	@Shadow
	private boolean detached;
	@Shadow
	private float xRot;
	@Shadow
	private float yRot;

	@Shadow
	protected abstract void setRotation(float yRot, float xRot);

	@Shadow
	protected abstract void setPosition(Vec3 position);

	/** Scenes of the last fight, and what shakes. */
	@Inject(method = "alignWithEntity", at = @At("TAIL"))
	private void crystalbound$shake(float partialTicks, CallbackInfo info) {
		Vec3[] scene = HeraldScene.camera(position, Vec3.directionFromRotation(xRot, yRot), partialTicks);
		if (scene != null) {
			Vec3 way = scene[1].subtract(scene[0]);
			setPosition(scene[0]);
			setRotation((float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())));
			detached = true;
		}
		float yaw = CameraShake.offset(0);
		float pitch = CameraShake.offset(1);
		if (yaw != 0 || pitch != 0) {
			setRotation(yRot + yaw, xRot + pitch);
		}
	}
}
