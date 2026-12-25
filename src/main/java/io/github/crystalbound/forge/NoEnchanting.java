package io.github.crystalbound.forge;

import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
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

	/** What chests, fishing, piglins and villagers give in place of an enchanted item: the same without the magic. */
	public static ItemStack instead(ItemStack stack) {
		return stack.is(Items.ENCHANTED_BOOK) ? new ItemStack(Items.BOOK) : stack;
	}
}
