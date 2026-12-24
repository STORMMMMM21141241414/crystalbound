package io.github.crystalbound;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Every boss leaves one for everybody who fought it. Gives points for the recipe book. */
final class RecipeTome extends Item {
	static final int POINTS = 2;

	RecipeTome(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player user, InteractionHand hand) {
		if (user instanceof ServerPlayer player) {
			player.getItemInHand(hand).consume(1, player);
			Progression.set(player, Progression.get(player).addRecipePoints(POINTS));
			player.sendOverlayMessage(Component.translatable("message.crystalbound.recipe_tome", POINTS));
			level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 0.7F);
			level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.4F, 1.4F);
		}
		return InteractionResult.SUCCESS;
	}
}
