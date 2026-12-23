package io.github.crystalbound.guild;

import io.github.crystalbound.combat.Combat;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Fills the focus up to one half. Focus stays until it is spent, so the next fight begins with it. */
final class FocusTonicItem extends Item {
	private static final int FOCUS = 50;

	FocusTonicItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (Combat.focus(player) >= FOCUS) {
			if (player instanceof ServerPlayer server) {
				server.sendOverlayMessage(Component.translatable("message.crystalbound.guild.focused"));
			}
			return InteractionResult.FAIL;
		}
		return super.use(level, player, hand);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
		if (entity instanceof ServerPlayer player) {
			Combat.addFocus(player, Math.max(0, FOCUS - Combat.focus(player)));
		}
		return super.finishUsingItem(stack, level, entity);
	}
}
