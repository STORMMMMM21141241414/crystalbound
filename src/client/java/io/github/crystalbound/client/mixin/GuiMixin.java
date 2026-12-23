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

	/** After everything else, and also if the player has hidden the rest. */
	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void crystalbound$story(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo info) {
		StoryHud.draw(graphics, delta);
	}
}
