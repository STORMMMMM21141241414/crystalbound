package io.github.crystalbound.gear;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Goes into one of the slots for accessories, see {@link Accessories}. */
public class AccessoryItem extends Item {
	public AccessoryItem(Properties properties) {
		super(properties);
	}

	/** Puts it on, in exchange for the first one if there is no room. */
	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack held = player.getItemInHand(hand);
		if (Accessories.wears(player, held)) {
			return InteractionResult.FAIL;
		}
		if (!level.isClientSide()) {
			int slot = 0;
			for (int i = Accessories.open(player) - 1; i >= 0; i--) {
				if (Accessories.get(player, i).isEmpty()) {
					slot = i;
				}
			}
			ItemStack before = Accessories.get(player, slot);
			Accessories.set(player, slot, held.copyWithCount(1));
			player.setItemInHand(hand, before);
			level.playSound(null, player, SoundEvents.ARMOR_EQUIP_GOLD.value(), player.getSoundSource(), 1, 1.2F);
		}
		return InteractionResult.SUCCESS;
	}
}
