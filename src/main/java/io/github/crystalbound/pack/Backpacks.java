package io.github.crystalbound.pack;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.gamerules.GameRules;

/** The one backpack that a player wears. Only that one can be opened. */
public final class Backpacks {
	/** Our slot in the menu of the inventory, after those for accessories. */
	public static final int SLOT = 49;
	/** Right of the shield. */
	public static final int SLOT_X = 98;
	public static final int SLOT_Y = 62;

	/** The server sends it with the slots of the inventory, like the accessories. */
	private static final AttachmentType<ItemStack> WORN = AttachmentRegistry.create(Crystalbound.id("backpack"), b -> b
			.persistent(ItemStack.OPTIONAL_CODEC).copyOnDeath());

	private static final Map<Backpack, MenuType<BackpackMenu>> MENUS = new EnumMap<>(Backpack.class);

	private Backpacks() {
	}

	public static void register() {
		for (Backpack kind : Backpack.values()) {
			MENUS.put(kind, Registry.register(BuiltInRegistries.MENU, Crystalbound.id(kind.id()),
					new MenuType<>((id, inventory) -> new BackpackMenu(kind, id, inventory), FeatureFlags.VANILLA_SET)));
		}
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Crystalbound.id("backpack"), BackpackRecipe.SERIALIZER);
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer player && !player.level().getGameRules().get(GameRules.KEEP_INVENTORY)) {
				ItemStack worn = worn(player);
				if (!worn.isEmpty()) {
					wear(player, ItemStack.EMPTY);
					player.drop(worn.copy(), true, false);
				}
			}
		});
	}

	public static MenuType<BackpackMenu> menu(Backpack kind) {
		return MENUS.get(kind);
	}

	public static ItemStack item(Backpack kind) {
		return new ItemStack(ModItems.byName(kind.id()));
	}

	/** The stack itself, not a copy: an open backpack writes into it. */
	public static ItemStack worn(Player player) {
		return player.getAttachedOrElse(WORN, ItemStack.EMPTY);
	}

	public static void wear(Player player, ItemStack stack) {
		player.setAttached(WORN, stack);
	}

	/** What lies in the worn backpack, also while it is open. Null without one. Changes go into the backpack at once. */
	public static Container content(ServerPlayer player) {
		ItemStack worn = worn(player);
		if (player.containerMenu instanceof BackpackMenu menu && menu.stillValid(player)) {
			return menu.content();
		}
		return worn.getItem() instanceof BackpackItem item ? new BackpackMenu.Content(item.kind(), player, worn) : null;
	}

	public static void open(ServerPlayer player) {
		ItemStack worn = worn(player);
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}
		if (!(worn.getItem() instanceof BackpackItem item)) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.no_backpack"));
			return;
		}
		player.openMenu(new SimpleMenuProvider((id, inventory, p) -> new BackpackMenu(item.kind(), id, inventory, worn), worn.getHoverName()));
		player.level().playSound(null, player, SoundEvents.BUNDLE_DROP_CONTENTS, player.getSoundSource(), 0.7F, 0.9F);
	}

	/** In the inventory. */
	public static final class BackpackSlot extends Slot {
		private final Player player;

		public BackpackSlot(Player player) {
			super(new SimpleContainer(0), 0, SLOT_X, SLOT_Y);
			this.player = player;
		}

		@Override
		public ItemStack getItem() {
			return worn(player);
		}

		@Override
		public void set(ItemStack stack) {
			wear(player, stack.copy());
			setChanged();
		}

		@Override
		public ItemStack remove(int amount) {
			ItemStack stack = getItem().copy();
			ItemStack taken = stack.split(amount);
			set(stack);
			return taken;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return stack.getItem() instanceof BackpackItem;
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}
	}
}
