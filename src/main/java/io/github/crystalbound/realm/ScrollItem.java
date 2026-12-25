package io.github.crystalbound.realm;

import io.github.crystalbound.Progression;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Teaches the recipes of a biome without costing points. */
final class ScrollItem extends Item {
	private final String realm;

	ScrollItem(Properties properties, String realm) {
		super(properties);
		this.realm = realm;
	}

	@Override
	public InteractionResult use(Level level, Player user, InteractionHand hand) {
		if (user instanceof ServerPlayer player) {
			ItemStack stack = player.getItemInHand(hand);
			Component name = Component.translatable("pack.crystalbound." + realm);
			if (!Progression.learn(player, realm)) {
				player.sendOverlayMessage(Component.translatable("message.crystalbound.scroll_known", name));
				return InteractionResult.FAIL;
			}
			stack.consume(1, player);
			player.sendSystemMessage(Component.translatable("message.crystalbound.scroll_learned", name));
			level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 0.8F);
		}
		return InteractionResult.SUCCESS;
	}
}
