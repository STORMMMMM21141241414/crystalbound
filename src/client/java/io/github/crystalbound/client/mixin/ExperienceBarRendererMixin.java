package io.github.crystalbound.client.mixin;

import io.github.crystalbound.client.LevelBar;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.contextualbar.ContextualBarRenderer;
import net.minecraft.client.gui.contextualbar.ExperienceBarRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Only the experience bar is replaced; the jump bar and the locator bar in the same place stay. */
@Mixin(ExperienceBarRenderer.class)
abstract class ExperienceBarRendererMixin {
	@Inject(method = "extractBackground", at = @At("HEAD"), cancellable = true)
	private void crystalbound$level(GuiGraphicsExtractor graphics, DeltaTracker delta, CallbackInfo info) {
		if (!LevelBar.showsVanilla()) {
			LevelBar.bar(graphics, (graphics.guiWidth() - ContextualBarRenderer.WIDTH) / 2,
					graphics.guiHeight() - ContextualBarRenderer.MARGIN_BOTTOM - ContextualBarRenderer.HEIGHT);
			info.cancel();
		}
	}
}
