package io.github.crystalbound.mixin;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.ItemCombinerMenu;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AnvilMenu.class)
abstract class AnvilMenuMixin extends ItemCombinerMenu {
	@Shadow
	@Final
	private DataSlot cost;

	private AnvilMenuMixin() {
		super(null, 0, null, null, null);
	}

	/** Store-bought enchanted books can be applied without charging Minecraft XP levels. */
	@Inject(method = "createResult", at = @At("TAIL"))
	private void crystalbound$freeBooks(CallbackInfo info) {
		if (inputSlots.getItem(1).has(DataComponents.STORED_ENCHANTMENTS)) {
			cost.set(0);
		}
	}

	/** Vanilla rejects zero-cost anvil results; allow pickup for enchanted-book applications only. */
	@Inject(method = "mayPickup", at = @At("HEAD"), cancellable = true)
	private void crystalbound$allowFreeBookPickup(Player player, boolean hasItem, CallbackInfoReturnable<Boolean> info) {
		if (inputSlots.getItem(1).has(DataComponents.STORED_ENCHANTMENTS)) {
			info.setReturnValue(hasItem);
		}
	}
}
