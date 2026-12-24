package io.github.crystalbound.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.crystalbound.client.HeraldView;
import io.github.crystalbound.client.StoryHud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Neither the hand nor the outline of a block is seen while the narrator speaks. */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	/** On a heavy hit the last picture stays for a moment. */
	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void crystalbound$stand(CallbackInfo info) {
		if (HeraldView.stands()) {
			info.cancel();
		}
	}

	@ModifyExpressionValue(method = {"extractOptions", "shouldRenderBlockOutline"}, at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;hideGui:Z"))
	private boolean crystalbound$alone(boolean hidden) {
		return hidden || StoryHud.alone();
	}

	/** The subtitles are the last thing of a frame, and Fabric draws the bars of this mod together with them. */
	@Inject(method = "extractGui", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Gui;extractDeferredSubtitles()V", shift = At.Shift.AFTER))
	private void crystalbound$story(CallbackInfo info, @Local GuiGraphicsExtractor graphics) {
		StoryHud.above(graphics);
	}
}
