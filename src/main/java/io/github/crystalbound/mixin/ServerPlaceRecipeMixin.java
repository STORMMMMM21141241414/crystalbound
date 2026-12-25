package io.github.crystalbound.mixin;

import io.github.crystalbound.realm.PileRecipe;
import java.util.List;
import net.minecraft.recipebook.ServerPlaceRecipe;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.StackedItemContents;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Lets the recipe book lay out recipes that need stacks. */
@Mixin(ServerPlaceRecipe.class)
abstract class ServerPlaceRecipeMixin {
	@Shadow
	@Final
	private Inventory inventory;
	@Shadow
	@Final
	private boolean useMaxItems;
	@Shadow
	@Final
	private List<Slot> inputGridSlots;

	@Shadow
	private void clearGrid() {
	}

	@Inject(method = "tryPlaceRecipe", at = @At("HEAD"), cancellable = true)
	private void crystalbound$placePiles(RecipeHolder<?> recipe, StackedItemContents available, CallbackInfoReturnable<RecipeBookMenu.PostPlaceAction> info) {
		if (!(recipe.value() instanceof PileRecipe pile)) {
			return;
		}
		clearGrid();
		boolean placed = false;
		if (inputGridSlots.size() >= pile.piles().size()) {
			int times = useMaxItems ? 64 : 1;
			while (times > 0 && !(placed = crystalbound$place(pile, times))) {
				times--;
			}
		}
		inventory.setChanged();
		info.setReturnValue(placed ? RecipeBookMenu.PostPlaceAction.NOTHING : RecipeBookMenu.PostPlaceAction.PLACE_GHOST_RECIPE);
	}

	/** Every pile must be of one kind of item, because it lies in one slot. */
	@Unique
	private boolean crystalbound$place(PileRecipe recipe, int times) {
		Item[] items = new Item[recipe.piles().size()];
		for (int i = 0; i < items.length; i++) {
			PileRecipe.Pile pile = recipe.piles().get(i);
			int needed = pile.count() * times;
			for (ItemStack stack : inventory.getNonEquipmentItems()) {
				if (pile.item().test(stack) && needed <= stack.getMaxStackSize() && crystalbound$usable(stack, stack.getItem()) && crystalbound$count(stack.getItem()) >= needed) {
					items[i] = stack.getItem();
					break;
				}
			}
			if (items[i] == null) {
				return false;
			}
		}
		for (int i = 0; i < items.length; i++) {
			int needed = recipe.piles().get(i).count() * times;
			ItemStack laid = ItemStack.EMPTY;
			for (int slot = 0; slot < inventory.getNonEquipmentItems().size() && needed > 0; slot++) {
				if (crystalbound$usable(inventory.getItem(slot), items[i])) {
					ItemStack taken = inventory.removeItem(slot, needed);
					needed -= taken.getCount();
					if (laid.isEmpty()) {
						laid = taken;
					} else {
						laid.grow(taken.getCount());
					}
				}
			}
			inputGridSlots.get(i).set(laid);
		}
		return true;
	}

	/** As usual, damaged or renamed things are never taken by the recipe book. */
	@Unique
	private static boolean crystalbound$usable(ItemStack stack, Item item) {
		return stack.is(item) && Inventory.isUsableForCrafting(stack);
	}

	@Unique
	private int crystalbound$count(Item item) {
		return inventory.getNonEquipmentItems().stream().filter(stack -> crystalbound$usable(stack, item)).mapToInt(ItemStack::getCount).sum();
	}
}
