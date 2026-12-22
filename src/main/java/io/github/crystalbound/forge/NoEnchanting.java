package io.github.crystalbound.forge;

import io.github.crystalbound.ModItems;
import io.github.crystalbound.core.Element;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.EnchantingTableBlock;

/** Items get better at the Reinforcing Forge only. What is enchanted already stays so. */
public final class NoEnchanting {
	private NoEnchanting() {
	}

	public static void register() {
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (player.isSpectator() || player.isSecondaryUseActive() || !(level.getBlockState(hit.getBlockPos()).getBlock() instanceof EnchantingTableBlock)) {
				return InteractionResult.PASS;
			}
			if (player instanceof ServerPlayer serverPlayer) {
				serverPlayer.sendOverlayMessage(Component.translatable("message.crystalbound.no_enchanting"));
			}
			return InteractionResult.SUCCESS;
		});
	}

	/** What chests, fishing, piglins and villagers give in place of an enchanted item. */
	public static ItemStack instead(ItemStack stack, RandomSource random) {
		if (!stack.is(Items.BOOK) && !stack.is(Items.ENCHANTED_BOOK)) {
			return stack;
		}
		ItemStack essence = new ItemStack(ModItems.essence(Element.values()[random.nextInt(Element.NEUTRAL.ordinal())]), 2 + random.nextInt(3));
		// Only looked at by villagers.
		essence.set(DataComponents.ADDITIONAL_TRADE_COST, 4 * essence.getCount());
		return essence;
	}
}
