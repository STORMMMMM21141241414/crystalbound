package io.github.crystalbound.skill;

import io.github.crystalbound.Progression;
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

/** Opens the fourth key for abilities, once for every player. */
public class BogCoreItem extends Item {
	public BogCoreItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!(player instanceof ServerPlayer server)) {
			return InteractionResult.SUCCESS;
		}
		PlayerProgress progress = Progression.get(server);
		if (progress.skills().lastSlot()) {
			server.sendOverlayMessage(Component.translatable("message.crystalbound.slot_open"));
			return InteractionResult.FAIL;
		}
		Progression.set(server, progress.withSkills(progress.skills().openLastSlot()));
		player.getItemInHand(hand).consume(1, player);
		server.sendOverlayMessage(Component.translatable("message.crystalbound.slot_opened"));
		level.playSound(null, player, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.6F, 1.3F);
		return InteractionResult.SUCCESS_SERVER;
	}
}
