package io.github.crystalbound.item;

import io.github.crystalbound.ModItems;
import io.github.crystalbound.PalData;
import io.github.crystalbound.Teams;
import io.github.crystalbound.entity.ThrownCatchItem;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Empty crystals are thrown to catch. A filled one puts its companion into the team. */
public class CaptureCrystalItem extends Item {
	public final double bonus;

	public CaptureCrystalItem(Properties properties, double bonus) {
		super(properties);
		this.bonus = bonus;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		PalData stored = stack.get(ModItems.STORED_PAL);
		if (stored == null) {
			return ThrownCatchItem.throwFrom(level, player, stack);
		}
		if (player instanceof ServerPlayer serverPlayer) {
			if (!Teams.join(serverPlayer, stored)) {
				serverPlayer.sendOverlayMessage(Component.translatable("message.crystalbound.team_full"));
				return InteractionResult.FAIL;
			}
			// The crystal is used up either way, so creative mode cannot duplicate a companion.
			stack.shrink(1);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public Component getName(ItemStack stack) {
		PalData stored = stack.get(ModItems.STORED_PAL);
		return stored == null ? super.getName(stack)
				: Component.translatable("item.crystalbound.filled_crystal", stored.displayName(), stored.level());
	}

	@Override
	public boolean isFoil(ItemStack stack) {
		return stack.has(ModItems.STORED_PAL) || super.isFoil(stack);
	}
}
