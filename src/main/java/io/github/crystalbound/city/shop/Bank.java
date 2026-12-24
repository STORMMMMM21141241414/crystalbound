package io.github.crystalbound.city.shop;

import io.github.crystalbound.Crystalbound;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/** 27 slots for every player, the same in all three cities. Death does not empty them. */
public final class Bank {
	private static final int SLOTS = 27;
	private static final AttachmentType<ItemContainerContents> VAULT = AttachmentRegistry.create(Crystalbound.id("bank"), b -> b.persistent(ItemContainerContents.CODEC).copyOnDeath());

	private Bank() {
	}

	public static void register() {
	}

	static void open(ServerPlayer player, LivingEntity keeper) {
		SimpleContainer vault = new SimpleContainer(SLOTS) {
			@Override
			public boolean stillValid(Player visitor) {
				return keeper.isAlive() && keeper.distanceTo(visitor) < 9;
			}

			@Override
			public void setChanged() {
				super.setChanged();
				player.setAttached(VAULT, ItemContainerContents.fromItems(getItems().stream().map(ItemStack::copy).toList()));
			}
		};
		NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
		player.getAttachedOrElse(VAULT, ItemContainerContents.EMPTY).copyInto(items);
		for (int i = 0; i < SLOTS; i++) {
			vault.getItems().set(i, items.get(i));
		}
		player.openMenu(new SimpleMenuProvider((id, inventory, who) -> ChestMenu.threeRows(id, inventory, vault), Component.translatable("screen.crystalbound.shop.bank")));
		player.level().playSound(null, keeper, SoundEvents.IRON_DOOR_OPEN, SoundSource.NEUTRAL, 0.6F, 0.8F);
	}

	/** For the tests. */
	public static List<ItemStack> content(ServerPlayer player) {
		return player.getAttachedOrElse(VAULT, ItemContainerContents.EMPTY).nonEmptyItemCopyStream().toList();
	}
}
