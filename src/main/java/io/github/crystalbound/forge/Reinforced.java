package io.github.crystalbound.forge;

import io.github.crystalbound.ModComponents;
import io.github.crystalbound.core.Reinforcing;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** Weapons, armour and shields with steps from the Reinforcing Forge. */
public final class Reinforced {
	private Reinforced() {
	}

	public static int steps(ItemStack stack) {
		return stack.getOrDefault(ModComponents.STEPS, 0);
	}

	public static boolean possible(ItemStack stack) {
		return stack.has(ModComponents.WEAPON) || stack.has(ModComponents.SHIELD) || armor(stack)
				|| stack.is(ItemTags.SHARP_WEAPON_ENCHANTABLE) || stack.is(ItemTags.MACE_ENCHANTABLE) || stack.is(ItemTags.TRIDENT_ENCHANTABLE);
	}

	private static boolean armor(ItemStack stack) {
		return modifiers(stack).modifiers().stream().anyMatch(e -> e.attribute().is(Attributes.ARMOR));
	}

	private static ItemAttributeModifiers modifiers(ItemStack stack) {
		return stack.getItem().components().getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
	}

	/** Also after the item itself has changed, for example to netherite. */
	public static void set(ItemStack stack, int steps) {
		stack.set(ModComponents.STEPS, steps);
		stack.set(DataComponents.ITEM_NAME, Component.translatable("item.crystalbound.reinforced", stack.getItem().components().getOrDefault(DataComponents.ITEM_NAME, Component.empty()), steps));
		ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder();
		for (ItemAttributeModifiers.Entry entry : modifiers(stack).modifiers()) {
			AttributeModifier modifier = entry.modifier();
			double amount = modifier.amount();
			if (modifier.is(net.minecraft.world.item.Item.BASE_ATTACK_DAMAGE_ID)) {
				// Everybody has 1 damage on their own.
				amount = (amount + 1) * Reinforcing.damage(steps) - 1;
			} else if (entry.attribute().is(Attributes.ARMOR)) {
				amount *= Reinforcing.armor(steps);
			}
			// Without float noise in the tooltip.
			builder.add(entry.attribute(), new AttributeModifier(modifier.id(), Math.round(amount * 1000) / 1000.0, modifier.operation()), entry.slot(), entry.display());
		}
		stack.set(DataComponents.ATTRIBUTE_MODIFIERS, builder.build());
	}

	/** For arrows, whose damage does not come from the attributes. */
	public static double damage(ItemStack bow) {
		return bow == null ? 1 : Reinforcing.damage(steps(bow));
	}
}
