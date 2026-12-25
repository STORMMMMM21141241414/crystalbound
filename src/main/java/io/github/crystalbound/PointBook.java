package io.github.crystalbound;

import io.github.crystalbound.core.BossBook;
import io.github.crystalbound.core.PlayerProgress;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Bosses leave them. Gives points when it is read. */
final class PointBook extends Item {
	private final BossBook book;

	PointBook(BossBook book, Properties properties) {
		super(properties);
		this.book = book;
	}

	@Override
	public InteractionResult use(Level level, Player user, InteractionHand hand) {
		if (user instanceof ServerPlayer player) {
			PlayerProgress progress = Progression.get(player);
			PlayerProgress next = book.read(progress);
			if (next.equals(progress)) {
				player.sendOverlayMessage(Component.translatable("message.crystalbound.book.full"));
				return InteractionResult.FAIL;
			}
			player.getItemInHand(hand).consume(1, player);
			Progression.set(player, next);
			player.sendOverlayMessage(Component.translatable("message.crystalbound." + book.id, book.points));
			level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1, 0.7F);
			level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.4F, 1.4F);
		}
		return InteractionResult.SUCCESS;
	}
}
