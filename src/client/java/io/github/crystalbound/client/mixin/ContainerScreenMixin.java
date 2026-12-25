package io.github.crystalbound.client.mixin;

import io.github.crystalbound.client.StorageButtons;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Locks on slots, and shade over everything the search does not mean. */
@Mixin(AbstractContainerScreen.class)
abstract class ContainerScreenMixin {
	@Inject(method = "extractSlot", at = @At("TAIL"))
	private void crystalbound$mark(GuiGraphicsExtractor graphics, Slot slot, int mouseX, int mouseY, CallbackInfo info) {
		StorageButtons.mark(graphics, (AbstractContainerScreen<?>) (Object) this, slot);
	}
}
