package io.github.crystalbound.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AnvilMenu.class)
abstract class AnvilMenuMixin extends ItemCombinerMenu {
	@Shadow
	@Final
	private DataSlot cost;

	private AnvilMenuMixin() {
		super(null, 0, null, null, null);
	}

	/** Enchanted books have no use. */
	@Inject(method = "createResult", at = @At("HEAD"), cancellable = true)
	private void crystalbound$noBooks(CallbackInfo info) {
		if (inputSlots.getItem(1).has(DataComponents.STORED_ENCHANTMENTS)) {
			resultSlots.setItem(0, ItemStack.EMPTY);
			cost.set(0);
			info.cancel();
		}
	}
}
