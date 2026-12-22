package io.github.crystalbound.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.recipebook.GhostSlots;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Shows how many are needed where the recipe book hints at a recipe with stacks. */
@Mixin(GhostSlots.class)
abstract class GhostSlotsMixin {
	@WrapOperation(method = "lambda$extractRenderState$0", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;fakeItem(Lnet/minecraft/world/item/ItemStack;II)V"))
	private void crystalbound$showCount(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, Operation<Void> original) {
		original.call(graphics, stack, x, y);
		if (stack.getCount() > 1) {
			graphics.itemDecorations(Minecraft.getInstance().font, stack, x, y);
		}
	}
}
