package io.github.crystalbound.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.crystalbound.client.StoryHud;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Nothing but the narrator is on the screen while the story is told. */
@Mixin(Gui.class)
abstract class GuiMixin {
	@ModifyExpressionValue(method = "extractRenderState", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;hideGui:Z"))
	private boolean crystalbound$alone(boolean hidden) {
		return hidden || StoryHud.alone();
	}

	/** Lethewyn can take it away. */
	@Inject(method = "extractPlayerHealth", at = @At("HEAD"), cancellable = true)
	private void crystalbound$forgotten(GuiGraphicsExtractor graphics, CallbackInfo info) {
		net.minecraft.client.player.LocalPlayer player = net.minecraft.client.Minecraft.getInstance().player;
		if (player != null && (player.getAttachedOrElse(io.github.crystalbound.ModAttachments.LOST_SCREEN, 0) & 1) != 0) {
			info.cancel();
		}
	}

	/** Also if the player has hidden the rest. */
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void crystalbound$story(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo info) {
		StoryHud.below(graphics);
	}
}
