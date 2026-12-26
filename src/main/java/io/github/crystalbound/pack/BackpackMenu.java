package io.github.crystalbound.pack;

import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** The open backpack. Every change goes into the worn item at once, so nothing waits for the screen to close. */
public final class BackpackMenu extends AbstractContainerMenu {
	private final Backpack kind;
	/** Null on the client. */
	private final ItemStack worn;

	BackpackMenu(Backpack kind, int id, Inventory inventory) {
		this(kind, id, inventory, null, new SimpleContainer(kind.slots()));
	}

	BackpackMenu(Backpack kind, int id, Inventory inventory, ItemStack worn) {
		this(kind, id, inventory, worn, new Content(kind, inventory.player, worn));
	}

	private BackpackMenu(Backpack kind, int id, Inventory inventory, ItemStack worn, Container content) {
		super(Backpacks.menu(kind), id);
		this.kind = kind;
		this.worn = worn;
		for (int i = 0; i < kind.slots(); i++) {
			addSlot(new Slot(content, i, 8 + i % 9 * 18, 18 + i / 9 * 18) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return canStore(stack);
				}
			});
		}
		addStandardInventorySlots(inventory, 8, 18 + kind.rows() * 18 + 13);
	}

	private static boolean canStore(ItemStack stack) {
		return stack.getItem().canFitInsideContainerItems() || stack.is(ItemTags.SHULKER_BOXES);
	}

	public Backpack kind() {
		return kind;
	}

	Container content() {
		return slots.getFirst().container;
	}

	/** Closes as soon as another backpack is worn, or none. */
	@Override
	public boolean stillValid(Player player) {
		return worn == null || player.isAlive() && Backpacks.worn(player) == worn;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		int size = kind.slots();
		if (!(index < size ? moveItemStackTo(stack, size, slots.size(), true) : moveItemStackTo(stack, 0, size, false))) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		return before;
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		if (!player.level().isClientSide()) {
			player.level().playSound(null, player, SoundEvents.BUNDLE_INSERT, player.getSoundSource(), 0.7F, 0.8F);
		}
	}

	static final class Content extends SimpleContainer {
		private final Player player;
		private final ItemStack worn;

		Content(Backpack kind, Player player, ItemStack worn) {
			super(load(kind, worn));
			this.player = player;
			this.worn = worn;
		}

		private static ItemStack[] load(Backpack kind, ItemStack worn) {
			NonNullList<ItemStack> items = NonNullList.withSize(kind.slots(), ItemStack.EMPTY);
			worn.getOrDefault(DataComponents.CONTAINER, ItemContainerContents.EMPTY).copyInto(items);
			return items.toArray(ItemStack[]::new);
		}

		/** Backpacks stay un-nestable; shulker boxes are an explicit exception. */
		@Override
		public boolean canPlaceItem(int slot, ItemStack stack) {
			return canStore(stack);
		}

		@Override
		public void setChanged() {
			super.setChanged();
			if (Backpacks.worn(player) == worn) {
				worn.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(getItems()));
			}
		}
	}
}
