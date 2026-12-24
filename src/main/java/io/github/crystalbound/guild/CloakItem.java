package io.github.crystalbound.guild;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/** Only for the looks, so it takes no slot from armour or accessories: it hangs on its owner's back while it is put on and in the inventory. */
public final class CloakItem extends Item {
	public CloakItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (!level.isClientSide()) {
			ItemStack stack = player.getItemInHand(hand);
			if (stack.has(Guild.WORN)) {
				stack.remove(Guild.WORN);
			} else {
				stack.set(Guild.WORN, true);
			}
			level.playSound(null, player, SoundEvents.ARMOR_EQUIP_LEATHER.value(), player.getSoundSource(), 1, 1);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> text, TooltipFlag flag) {
		text.accept(Component.translatable("item.crystalbound.hunters_cloak." + (stack.has(Guild.WORN) ? "on" : "off")).withStyle(stack.has(Guild.WORN) ? ChatFormatting.GREEN : ChatFormatting.GRAY));
	}
}
