package io.github.crystalbound.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.crystalbound.client.StoryHud;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Neither the hand nor the outline of a block is seen while the narrator speaks. */
@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
	@ModifyExpressionValue(method = {"extractOptions", "shouldRenderBlockOutline"}, at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;hideGui:Z"))
	private boolean crystalbound$alone(boolean hidden) {
		return hidden || StoryHud.alone();
	}
}
