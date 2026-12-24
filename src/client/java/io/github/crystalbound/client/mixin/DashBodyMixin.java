package io.github.crystalbound.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.crystalbound.client.DashLook;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Leans a player who dodges and draws the pictures left behind, see {@link DashLook}. */
@Mixin(LivingEntityRenderer.class)
abstract class DashBodyMixin<S extends LivingEntityRenderState, M extends EntityModel<? super S>> {
	@Shadow
	protected M model;

	@Shadow
	protected abstract void setupRotations(S state, PoseStack pose, float bodyRot, float scale);

	@Shadow
	protected abstract void scale(S state, PoseStack pose);

	@Shadow
	public abstract Identifier getTextureLocation(S state);

	@Inject(method = "setupRotations", at = @At("HEAD"))
	private void crystalbound$lean(S state, PoseStack pose, float bodyRot, float scale, CallbackInfo info) {
		DashLook.lean(state, pose);
	}

	@Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V", at = @At("HEAD"))
	private void crystalbound$shades(S state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo info) {
		DashLook.Look look = DashLook.of(state);
		if (look == null || state.isInvisible) {
			return;
		}
		for (DashLook.Shade shade : look.shades()) {
			pose.pushPose();
			pose.translate(shade.offset());
			pose.scale(state.scale, state.scale, state.scale);
			setupRotations(state, pose, state.bodyRot, state.scale);
			pose.scale(-1, -1, 1);
			scale(state, pose);
			pose.translate(0, -1.501F, 0);
			collector.submitModel(model, state, pose, RenderTypes.entityTranslucentEmissive(getTextureLocation(state)), LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, shade.colour(), null, 0, null);
			pose.popPose();
		}
	}
}
