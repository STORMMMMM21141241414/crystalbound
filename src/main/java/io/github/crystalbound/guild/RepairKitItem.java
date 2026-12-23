package io.github.crystalbound.guild;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Repairs a quarter of an item: the one it is right-clicked on in the inventory, or the one in the other hand. */
final class RepairKitItem extends Item {
	private static final double PART = 0.25;

	RepairKitItem(Properties properties) {
		super(properties);
	}

	private static boolean repair(ItemStack kit, ItemStack item, Player player) {
		if (!item.isDamaged()) {
			return false;
		}
		item.setDamageValue(item.getDamageValue() - (int) Math.ceil(item.getMaxDamage() * PART));
		kit.consume(1, player);
		player.playSound(SoundEvents.SMITHING_TABLE_USE, 0.8F, 1.2F);
		return true;
	}

	@Override
	public boolean overrideStackedOnOther(ItemStack kit, Slot slot, ClickAction click, Player player) {
		if (click != ClickAction.SECONDARY || !slot.allowModification(player)) {
			return false;
		}
		// A copy, because some slots only notice a new one.
		ItemStack item = slot.getItem().copy();
		if (!repair(kit, item, player)) {
			return false;
		}
		slot.set(item);
		return true;
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
		if (!repair(player.getItemInHand(hand), other, player)) {
			if (player instanceof ServerPlayer server) {
				server.sendOverlayMessage(Component.translatable("message.crystalbound.guild.nothing_to_repair"));
			}
			return InteractionResult.FAIL;
		}
		if (player instanceof ServerPlayer server) {
			server.level().sendParticles(ParticleTypes.WAX_OFF, player.getX(), player.getY() + 1.1, player.getZ(), 10, 0.4, 0.3, 0.4, 0.5);
		}
		return InteractionResult.SUCCESS;
	}
}
