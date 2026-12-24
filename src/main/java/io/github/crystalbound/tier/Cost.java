package io.github.crystalbound.tier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * One line of what something costs: so many of any of these items. Client and server count in the same way.
 *
 * @param label key of a text for several kinds of items, or empty
 * @param different whether no kind counts twice
 */
public record Cost(List<Item> any, int count, String label, boolean different) {
	static final StreamCodec<RegistryFriendlyByteBuf, Cost> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.registry(Registries.ITEM).apply(ByteBufCodecs.list()), Cost::any,
			ByteBufCodecs.VAR_INT, Cost::count, ByteBufCodecs.STRING_UTF8, Cost::label, ByteBufCodecs.BOOL, Cost::different, Cost::new);

	private static Map<Item, Integer> owned(Inventory inventory) {
		Map<Item, Integer> owned = new HashMap<>();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			if (!stack.isEmpty() && pays(stack)) {
				owned.merge(stack.getItem(), stack.getCount(), Integer::sum);
			}
		}
		return owned;
	}

	/** Nobody wants to lose a piece they have worked on. */
	private static boolean pays(ItemStack stack) {
		return !stack.has(io.github.crystalbound.ModComponents.STEPS) && Tier.of(stack) == Tier.usual(stack) && !stack.isEnchanted();
	}

	/** How many of these somebody has. */
	public int have(Inventory inventory) {
		Map<Item, Integer> owned = owned(inventory);
		return any.stream().mapToInt(item -> different ? Math.min(1, owned.getOrDefault(item, 0)) : owned.getOrDefault(item, 0)).sum();
	}

	/** What each line takes, or null if something is missing. Lines with fewer choices go first, so that none takes away what only another one can use. */
	private static Map<Item, Integer> plan(Inventory inventory, List<Cost> costs) {
		Map<Item, Integer> left = owned(inventory);
		Map<Item, Integer> taken = new HashMap<>();
		List<Cost> order = new ArrayList<>(costs);
		order.sort(Comparator.comparingInt(cost -> cost.any.size()));
		for (Cost cost : order) {
			int open = cost.count;
			// From the largest pile, so the rare ones stay.
			List<Item> kinds = new ArrayList<>(cost.any);
			kinds.sort(Comparator.comparingInt((Item item) -> left.getOrDefault(item, 0)).reversed());
			for (Item item : kinds) {
				int now = Math.min(open, Math.min(left.getOrDefault(item, 0), cost.different ? 1 : 64));
				if (now > 0) {
					left.merge(item, -now, Integer::sum);
					taken.merge(item, now, Integer::sum);
					open -= now;
				}
			}
			if (open > 0) {
				return null;
			}
		}
		return taken;
	}

	public static boolean payable(Inventory inventory, List<Cost> costs) {
		return plan(inventory, costs) != null;
	}

	/** Returns whether everything was there. Otherwise nothing is taken. */
	static boolean pay(Inventory inventory, List<Cost> costs) {
		Map<Item, Integer> taken = plan(inventory, costs);
		if (taken == null) {
			return false;
		}
		taken.forEach((item, count) -> inventory.clearOrCountMatchingItems(stack -> stack.is(item) && pays(stack), count, inventory.player.inventoryMenu.getCraftSlots()));
		inventory.setChanged();
		return true;
	}
}
