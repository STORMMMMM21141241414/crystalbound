package io.github.crystalbound.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.client.DangerHud;
import io.github.crystalbound.client.EnemyBars;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shows the level above nearby scaled mobs that have no name of their own. */
@Mixin(EntityRenderer.class)
abstract class EntityRendererMixin {
	private static final double RANGE_SQUARED = 12 * 12;

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void crystalbound$level(Entity entity, EntityRenderState state, float partialTick, CallbackInfo info) {
		EnemyBars.extract(entity, state);
		Integer danger = entity.getAttached(ModAttachments.DANGER);
		if (danger != null && !(entity instanceof io.github.crystalbound.city.life.CityPerson) && state.nameTag == null && state.distanceToCameraSq < RANGE_SQUARED && !entity.isInvisible()
				&& Minecraft.renderNames()) {
			state.nameTag = Component.translatable("hud.crystalbound.level", danger).withStyle(DangerHud.color(danger));
			state.nameTagAttachment = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getYRot(partialTick));
		}
	}

	@Inject(method = "submit", at = @At("TAIL"))
	private void crystalbound$bars(EntityRenderState state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera, CallbackInfo info) {
		EnemyBars.submit(state, pose, collector, camera);
	}
}
