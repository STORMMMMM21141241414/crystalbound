package io.github.crystalbound.item;

import io.github.crystalbound.entity.ThrownCatchItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

public class NetTrapItem extends Item {
	public NetTrapItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		return ThrownCatchItem.throwFrom(level, player, player.getItemInHand(hand));
	}
}
