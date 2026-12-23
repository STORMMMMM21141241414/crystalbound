package io.github.crystalbound.gear;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.tier.Tier;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** What a player wears in the two slots for accessories. The relic of Nihilex opens a third. */
public final class Accessories {
	private static final Set<String> GROWING = Set.of("khans_tooth", "moon_locket", "sixth_eye", "hex_charm", "echo_bell", "pearl_diadem", "spring_prayer", "wish_locket", "living_slag", "northern_tiara", "bubble_ring",
			"ember_seal", "royal_seal", "oasis_eye", "wind_knot", "glowvein_pin", "spirit_bell", "heartwood_sigil", "quiet_collar", "pocket_hour", "coil_bracelet", "maelstrom_band", "giants_thimble", "summit_medal",
			"orbit_ring", "keepers_light", "herd_charm", "verdict_bead", "knights_oath", "small_sun");
	public static final int SLOTS = 3;
	/** The first of our slots in the menu of the inventory. */
	public static final int FIRST_SLOT = 46;
	private static final String THIRD = "fifth_hand";

	private Accessories() {
	}

	public static ItemStack get(Player player, int slot) {
		List<ItemStack> worn = player.getAttachedOrElse(ModAttachments.ACCESSORIES, List.of());
		return slot < worn.size() ? worn.get(slot) : ItemStack.EMPTY;
	}

	public static void set(Player player, int slot, ItemStack stack) {
		List<ItemStack> worn = new ArrayList<>(player.getAttachedOrElse(ModAttachments.ACCESSORIES, List.of()));
		while (worn.size() < SLOTS) {
			worn.add(ItemStack.EMPTY);
		}
		worn.set(slot, stack);
		player.setAttached(ModAttachments.ACCESSORIES, List.copyOf(worn));
	}

	public static int open(Player player) {
		return Gear.is(get(player, 0), THIRD) || Gear.is(get(player, 1), THIRD) ? 3 : 2;
	}

	public static boolean wears(Player player, String id) {
		for (int i = 0; i < SLOTS; i++) {
			if (Gear.is(get(player, i), id)) {
				return true;
			}
		}
		return false;
	}

	/** How strong the effect is: 0 if nobody wears it, 1 for a Common one, more with every tier. */
	public static double power(Player player, String id) {
		double best = 0;
		for (int i = 0; i < SLOTS; i++) {
			ItemStack worn = get(player, i);
			if (Gear.is(worn, id)) {
				best = Math.max(best, 1 + Tier.of(worn).bonus);
			}
		}
		return best;
	}

	/** Whether a higher tier makes the effect itself stronger. The others only work or do not, so they give health instead. */
	public static boolean grows(ItemStack stack) {
		return GROWING.contains(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
	}

	/** The same accessory does not work twice, so it cannot be worn twice. */
	static boolean wears(Player player, ItemStack stack) {
		for (int i = 0; i < SLOTS; i++) {
			if (!stack.isEmpty() && get(player, i).is(stack.getItem())) {
				return true;
			}
		}
		return false;
	}

	/** Gives back what lies in the third slot when it closes. */
	static void tick(Player player) {
		ItemStack last = get(player, 2);
		if (!last.isEmpty() && open(player) < 3) {
			set(player, 2, ItemStack.EMPTY);
			player.getInventory().placeItemBackInInventory(last.copy());
		}
	}

	/** Between the picture of the player and the crafting grid. */
	public static class AccessorySlot extends Slot {
		private final Player player;
		private final int number;

		public AccessorySlot(Player player, int number) {
			super(new SimpleContainer(0), number, 77, 8 + number * 18);
			this.player = player;
			this.number = number;
		}

		@Override
		public ItemStack getItem() {
			return get(player, number);
		}

		@Override
		public void set(ItemStack stack) {
			Accessories.set(player, number, stack.copy());
			setChanged();
		}

		@Override
		public ItemStack remove(int amount) {
			ItemStack stack = getItem().copy();
			ItemStack taken = stack.split(amount);
			set(stack);
			return taken;
		}

		@Override
		public boolean mayPlace(ItemStack stack) {
			return stack.getItem() instanceof AccessoryItem && !wears(player, stack);
		}

		@Override
		public int getMaxStackSize() {
			return 1;
		}

		@Override
		public boolean isActive() {
			return number < open(player);
		}
	}
}
