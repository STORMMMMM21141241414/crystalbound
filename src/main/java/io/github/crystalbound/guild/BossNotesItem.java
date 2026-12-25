package io.github.crystalbound.guild;

import io.github.crystalbound.Network;
import io.github.crystalbound.story.StoryBoss;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** What the hunters know about one boss. */
final class BossNotesItem extends Item {
	BossNotesItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		StoryBoss boss = player.getItemInHand(hand).get(Guild.SUBJECT);
		if (boss == null) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer server) {
			Network.send(server, new Guild.NotesPayload(boss.id()));
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> text, TooltipFlag flag) {
		StoryBoss boss = stack.get(Guild.SUBJECT);
		if (boss != null) {
			text.accept(Guild.name(boss).copy().withColor(boss.color & 0xFFFFFF));
			text.accept(Guild.whereabouts(boss).copy().withStyle(ChatFormatting.GRAY));
		}
	}
}
