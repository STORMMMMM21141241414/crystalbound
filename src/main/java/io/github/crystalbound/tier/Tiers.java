package io.github.crystalbound.tier;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.core.BossTrophy;
import io.github.crystalbound.forge.Reinforced;
import io.github.crystalbound.gear.AccessoryItem;
import io.github.crystalbound.gear.Gear;
import io.github.crystalbound.realm.Realms;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.fabric.api.item.v1.DefaultItemComponentEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The tier as a part of items, and what it costs to raise it. */
public final class Tiers {
	public static final DataComponentType<Tier> TIER = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Crystalbound.id("tier"),
			DataComponentType.<Tier>builder().persistent(Tier.CODEC).networkSynchronized(ByteBufCodecs.STRING_UTF8.map(Tier::parse, Tier::id).cast()).build());
	private static final String ANY_CORE = "screen.crystalbound.tier.any_core";
	private static final String TWO_CORES = "screen.crystalbound.tier.two_cores";
	private static final String ANY_PRISTINE = "screen.crystalbound.tier.any_pristine";

	private Tiers() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.RECIPE_TYPE, Crystalbound.id("gear"), GearRecipe.TYPE);
		Registry.register(BuiltInRegistries.RECIPE_SERIALIZER, Crystalbound.id("gear"), GearRecipe.SERIALIZER);
		DefaultItemComponentEvents.MODIFY.register(context -> Gear.origins().forEach((item, origin) ->
				context.modify(item, builder -> builder.set(DataComponents.ITEM_NAME, origin.tier().paint(Component.translatable(item.getDescriptionId()))))));
		Wins.register();
		MasterSmith.register();
		TierEffects.register();
		ChestLoot.register();
	}

	/** Everything that can have a tier: weapons, armor, shields and accessories, those of Minecraft as well. */
	public static boolean isGear(ItemStack stack) {
		return Reinforced.possible(stack) || stack.getItem() instanceof AccessoryItem;
	}

	/** Keeps the look, the effect and the steps of the forge. */
	public static void set(ItemStack stack, Tier tier) {
		stack.set(TIER, tier);
		if (Reinforced.possible(stack)) {
			Reinforced.set(stack, Reinforced.steps(stack));
		} else {
			stack.set(DataComponents.ITEM_NAME, tier.paint(Component.translatable(stack.getItem().getDescriptionId())));
		}
	}

	private static List<Item> cores() {
		return Arrays.stream(BossTrophy.values()).map(trophy -> ModItems.byName(trophy.core)).toList();
	}

	private static List<Item> pristine(Realms.Realm realm) {
		return realm.parts().stream().map(part -> ModItems.byName("pristine_" + part)).toList();
	}

	/** What the smith asks for to bring a piece to this tier. Gear of a biome wants parts from there. */
	public static List<Cost> raising(ItemStack stack, Tier to) {
		Gear.Origin origin = Gear.origin(stack.getItem());
		boolean own = origin != null && origin.realm() != null;
		Item crown = ModItems.byName("crown_fragment");
		List<Item> parts = own ? pristine(Realms.byId(origin.realm())) : Realms.ALL.stream().flatMap(realm -> pristine(realm).stream()).toList();
		String label = own ? "biome.crystalbound." + origin.realm() : ANY_PRISTINE;
		return switch (to) {
			case COMMON -> List.of();
			case RARE -> List.of(new Cost(parts, 2, label, false));
			case EPIC -> List.of(new Cost(cores(), 1, ANY_CORE, false), new Cost(parts, 4, label, false));
			case LEGENDARY -> List.of(new Cost(List.of(crown), 1, "", false), new Cost(cores(), 2, TWO_CORES, true), new Cost(parts, 6, label, false));
		};
	}

	/** What several kinds of items are called together. */
	static String label(List<Item> items) {
		if (items.containsAll(cores())) {
			return ANY_CORE;
		}
		for (Realms.Realm realm : Realms.ALL) {
			if (pristine(realm).equals(items)) {
				return "biome.crystalbound." + realm.id();
			}
		}
		return ANY_PRISTINE;
	}

	/** The text of a cost with a label. */
	public static Component describe(Cost cost) {
		return cost.label().startsWith("biome.") ? Component.translatable("screen.crystalbound.tier.own_pristine", Component.translatable(cost.label()))
				: cost.label().isEmpty() ? new ItemStack(cost.any().getFirst()).getHoverName() : Component.translatable(cost.label());
	}
}
