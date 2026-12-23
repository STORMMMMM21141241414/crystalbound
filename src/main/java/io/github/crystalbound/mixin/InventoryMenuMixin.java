package io.github.crystalbound.mixin;

import io.github.crystalbound.gear.Accessories;
import io.github.crystalbound.gear.AccessoryItem;
import io.github.crystalbound.pack.BackpackItem;
import io.github.crystalbound.pack.Backpacks;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InventoryMenu.class)
abstract class InventoryMenuMixin extends AbstractContainerMenu {
	private InventoryMenuMixin() {
		super(null, 0);
	}

	@Inject(method = "<init>", at = @At("TAIL"))
	private void crystalbound$slots(Inventory inventory, boolean active, Player owner, CallbackInfo info) {
		for (int i = 0; i < Accessories.SLOTS; i++) {
			addSlot(new Accessories.AccessorySlot(owner, i));
		}
		addSlot(new Backpacks.BackpackSlot(owner));
	}

	/** Shift puts an accessory or a backpack on. Taking it off works like for everything else. */
	@Inject(method = "quickMoveStack", at = @At("HEAD"), cancellable = true)
	private void crystalbound$wear(Player player, int index, CallbackInfoReturnable<ItemStack> info) {
		Slot slot = slots.get(index);
		if (index < 9 || index >= Accessories.FIRST_SLOT) {
			return;
		}
		if (slot.getItem().getItem() instanceof BackpackItem && !slots.get(Backpacks.SLOT).hasItem()) {
			slots.get(Backpacks.SLOT).setByPlayer(slot.getItem());
			slot.setByPlayer(ItemStack.EMPTY);
			info.setReturnValue(ItemStack.EMPTY);
			return;
		}
		if (!(slot.getItem().getItem() instanceof AccessoryItem)) {
			return;
		}
		for (int i = 0; i < Accessories.open(player); i++) {
			Slot target = slots.get(Accessories.FIRST_SLOT + i);
			if (!target.hasItem() && target.mayPlace(slot.getItem())) {
				target.set(slot.getItem().copyWithCount(1));
				slot.setByPlayer(ItemStack.EMPTY);
				info.setReturnValue(ItemStack.EMPTY);
				return;
			}
		}
	}
}
