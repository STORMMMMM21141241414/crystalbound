package io.github.crystalbound.client;

import io.github.crystalbound.ModComponents;
import io.github.crystalbound.gear.Accessories;
import io.github.crystalbound.gear.AccessoryItem;
import io.github.crystalbound.tier.Tier;
import io.github.crystalbound.tier.TierEffects;
import io.github.crystalbound.tier.Tiers;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Under the name: the tier and what it does. */
final class TierTooltip {
	private TierTooltip() {
	}

	static void register() {
		ItemTooltipCallback.EVENT.register((stack, context, flag, lines) -> {
			if (Tiers.isGear(stack)) {
				lines.addAll(Math.min(1, lines.size()), lines(stack));
			}
		});
	}

	private static List<Component> lines(ItemStack stack) {
		Tier tier = Tier.of(stack);
		boolean accessory = stack.getItem() instanceof AccessoryItem;
		Component first = tier == Tier.COMMON ? tier.title() : accessory && !Accessories.grows(stack)
				? tier.paint(Component.translatable("tier.crystalbound.tooltip.health", tier.title(), TierEffects.health(stack)))
				: tier.paint(Component.translatable("tier.crystalbound.tooltip.bonus", tier.title(), Math.round(tier.bonus * 100)));
		return tier == Tier.LEGENDARY ? List.of(first, tier.paint(Component.translatable("move.crystalbound." + kind(stack)))) : List.of(first);
	}

	/** Which of the Legendary moves it has. */
	static String kind(ItemStack stack) {
		ModComponents.Weapon weapon = stack.get(ModComponents.WEAPON);
		if (stack.getItem() instanceof AccessoryItem) {
			return "accessory";
		}
		return weapon != null ? weapon.kind().name().toLowerCase(Locale.ROOT) : stack.has(DataComponents.BLOCKS_ATTACKS) ? "shield" : stack.getItem() instanceof net.minecraft.world.item.BowItem ? "bow" : "armor";
	}
}
