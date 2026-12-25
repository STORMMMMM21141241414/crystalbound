package io.github.crystalbound.pack;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;

/** Keeps its content in itself and is worn in a slot of its own, see {@link Backpacks}. */
public final class BackpackItem extends Item {
	private final Backpack kind;

	public BackpackItem(Backpack kind, Properties properties) {
		super(properties.stacksTo(1).fireResistant().component(DataComponents.CONTAINER, ItemContainerContents.EMPTY)
				.component(DataComponents.LORE, new ItemLore(List.of(line(Component.translatable("item.crystalbound.backpack.slots", kind.slots())),
						line(Component.translatable("item.crystalbound.backpack.info", Component.keybind("key.crystalbound.backpack"))),
						line(Component.translatable("item.crystalbound.backpack.click"))))));
		this.kind = kind;
	}

	private static Component line(net.minecraft.network.chat.MutableComponent text) {
		return text.withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false));
	}

	public Backpack kind() {
		return kind;
	}

	/** Not into another backpack, a shulker box or a bundle. */
	@Override
	public boolean canFitInsideContainerItems() {
		return false;
	}

	@Override
	public void onDestroyed(ItemEntity entity) {
		ItemContainerContents content = entity.getItem().set(DataComponents.CONTAINER, ItemContainerContents.EMPTY);
		if (content != null) {
			ItemUtils.onContainerDestroyed(entity, content.nonEmptyItemCopyStream());
		}
	}

	/** Puts it on, in exchange for the one that is worn. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!level.isClientSide()) {
			ItemStack before = Backpacks.worn(player);
			Backpacks.wear(player, player.getItemInHand(hand).copy());
			player.setItemInHand(hand, before);
			level.playSound(null, player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), player.getSoundSource(), 1, 0.9F);
		}
		return InteractionResult.SUCCESS;
	}
}
