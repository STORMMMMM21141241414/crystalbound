package io.github.crystalbound.mixin;

import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.TransientCraftingContainer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Minecraft looks for a recipe only when the kind of an item in the grid changes. For recipes that need stacks the amount counts too. */
@Mixin(TransientCraftingContainer.class)
abstract class CraftingContainerMixin {
	@Shadow
	@Final
	private AbstractContainerMenu menu;

	@Inject(method = "setChanged", at = @At("TAIL"))
	private void crystalbound$amountChanged(CallbackInfo info) {
		menu.slotsChanged((TransientCraftingContainer) (Object) this);
	}
}
