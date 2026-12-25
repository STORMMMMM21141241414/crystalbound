package io.github.crystalbound.storage;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.ToIntFunction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** The order of things in a sorted chest. */
final class Sorting {
	/** Items stand in the order in which the game knows them, so relatives stay together. */
	private static final Comparator<ItemStack> ORDER = Comparator.<ItemStack>comparingInt(Storage::group)
			.thenComparingInt(stack -> BuiltInRegistries.ITEM.getId(stack.getItem())).thenComparing(stack -> stack.getHoverName().getString())
			.thenComparingInt(ItemStack::getDamageValue).thenComparing(Comparator.comparingInt(ItemStack::getCount).reversed());

	private Sorting() {
	}

	/** New stacks, as full as {@code most} allows. The given ones stay as they are. */
	static List<ItemStack> sort(List<ItemStack> stacks, ToIntFunction<ItemStack> most) {
		List<ItemStack> all = new ArrayList<>();
		for (ItemStack stack : stacks) {
			ItemStack rest = stack.copy();
			int limit = most.applyAsInt(rest);
			for (ItemStack there : all) {
				if (!rest.isEmpty() && there.getCount() < limit && ItemStack.isSameItemSameComponents(there, rest)) {
					int fits = Math.min(rest.getCount(), limit - there.getCount());
					there.grow(fits);
					rest.shrink(fits);
				}
			}
			if (!rest.isEmpty()) {
				all.add(rest);
			}
		}
		all.sort(ORDER);
		return all;
	}
}
