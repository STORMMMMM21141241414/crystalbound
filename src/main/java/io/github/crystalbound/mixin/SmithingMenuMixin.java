package io.github.crystalbound.mixin;

import io.github.crystalbound.RecipeLock;
import io.github.crystalbound.forge.Reinforced;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SmithingMenu.class)
abstract class SmithingMenuMixin extends ItemCombinerMenu {
	private SmithingMenuMixin() {
		super(null, 0, null, null, null);
	}

	@Inject(method = "createResult", at = @At("TAIL"))
	private void crystalbound$lock(CallbackInfo info) {
		if (resultSlots.getRecipeUsed() != null && !RecipeLock.allowed(player, resultSlots.getRecipeUsed())) {
			resultSlots.setRecipeUsed(null);
			resultSlots.setItem(0, ItemStack.EMPTY);
		}
		ItemStack result = resultSlots.getItem(0);
		if (Reinforced.steps(result) > 0) {
			Reinforced.set(result, Reinforced.steps(result));
		}
	}
}
