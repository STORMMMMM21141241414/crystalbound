package io.github.crystalbound.forge;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.ModComponents;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.Reinforcing;
import io.github.crystalbound.gear.Gear;
import io.github.crystalbound.gear.RealmEffectsA;
import io.github.crystalbound.trophy.Trophies;
import java.util.function.Predicate;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.DataSlot;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.ItemEnchantments;

/** The item stays in its slot while the buttons work on it. Client and server decide with the same rules. */
public class ForgeMenu extends AbstractContainerMenu {
	public enum Action {
		REINFORCE,
		REPAIR,
		MOUNT
	}

	/** What an action costs, or why it cannot be done. Text is null if everything is there. */
	public record Offer(int essences, int parts, Component problem) {
	}

	public static final int ITEM = 0;
	public static final int ESSENCE = 1;
	public static final int PART = 2;
	/** From this step on the Starfire Brazier helps. */
	private static final int STARFIRE_STEP = 6;

	private final ContainerLevelAccess access;
	private final Player player;
	private final Container container = new SimpleContainer(3);
	/** 1 while a Starfire Brazier burns near the forge. */
	private final DataSlot starfire = DataSlot.standalone();

	public ForgeMenu(int id, Inventory inventory) {
		this(id, inventory, ContainerLevelAccess.NULL);
	}

	ForgeMenu(int id, Inventory inventory, ContainerLevelAccess access) {
		super(ModBlocks.FORGE_MENU, id);
		this.access = access;
		player = inventory.player;
		addSlot(slot(ITEM, 26, 38, 1, stack -> Reinforced.possible(stack) || stack.isDamageableItem()));
		addSlot(slot(ESSENCE, 17, 62, 64, stack -> stack.is(ModItems.ESSENCE_TAG)));
		addSlot(slot(PART, 35, 62, 64, stack -> stack.is(ModItems.RARE_PARTS_TAG) || fitting(stack) != null));
		addStandardInventorySlots(inventory, 8, 94);
		addDataSlot(starfire);
		access.execute((level, pos) -> starfire.set(Trophies.starfire(level, pos) ? 1 : 0));
	}

	private Slot slot(int index, int x, int y, int limit, Predicate<ItemStack> allowed) {
		return new Slot(container, index, x, y) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return allowed.test(stack);
			}

			@Override
			public int getMaxStackSize() {
				return limit;
			}
		};
	}

	private static Fitting fitting(ItemStack stack) {
		for (Fitting fitting : Fitting.values()) {
			if (stack.is(ModItems.byName(fitting.item()))) {
				return fitting;
			}
		}
		return null;
	}

	public ItemStack item() {
		return container.getItem(ITEM);
	}

	private int playerLevel() {
		return player.getAttachedOrElse(ModAttachments.PROGRESS, PlayerProgress.EMPTY).level();
	}

	/** Null if the action makes no sense for what lies in the forge. */
	public Offer offer(Action action) {
		ItemStack item = item();
		if (item.isEmpty()) {
			return null;
		}
		return switch (action) {
			case REINFORCE -> {
				int step = Reinforced.steps(item) + 1;
				if (!Reinforced.possible(item) || step > Reinforcing.MAX) {
					yield null;
				}
				int essences = RealmEffectsA.essences(player, Reinforcing.essences(step));
				yield offer(item, starfire.get() == 1 && step >= STARFIRE_STEP ? (essences + 1) / 2 : essences, Reinforcing.parts(step), Reinforcing.level(step));
			}
			case REPAIR -> {
				if (!item.isDamaged()) {
					yield null;
				}
				double each = item.getMaxDamage() * Reinforcing.REPAIR;
				int needed = (int) Math.ceil(item.getDamageValue() / each);
				ItemStack essence = container.getItem(ESSENCE);
				// With fewer essences it is repaired in part.
				yield offer(item, essence.isEmpty() ? needed : Math.min(needed, essence.getCount()), 0, 0);
			}
			case MOUNT -> {
				Fitting fitting = fitting(container.getItem(PART));
				if (fitting == null) {
					yield null;
				}
				if (!item.is(ItemTags.MINING_LOOT_ENCHANTABLE)) {
					yield new Offer(0, 1, Component.translatable("screen.crystalbound.forge.only_tools"));
				}
				yield new Offer(0, 1, playerLevel() < fitting.level && !player.isCreative() ? Component.translatable("screen.crystalbound.needs_level", fitting.level) : null);
			}
		};
	}

	private Offer offer(ItemStack item, int essences, int parts, int level) {
		Component problem = null;
		ItemStack essence = container.getItem(ESSENCE);
		ModComponents.Weapon weapon = item.get(ModComponents.WEAPON);
		Element element = weapon == null ? Element.NEUTRAL : weapon.element();
		if (playerLevel() < level && !player.isCreative()) {
			problem = Component.translatable("screen.crystalbound.needs_level", level);
		} else if (element != Element.NEUTRAL && !essence.is(ModItems.essence(element))) {
			problem = Component.translatable("screen.crystalbound.forge.needs_essence", essences, new ItemStack(ModItems.essence(element)).getHoverName());
		} else if (essence.getCount() < essences) {
			problem = Component.translatable("screen.crystalbound.forge.needs_essences", essences);
		} else if (parts > 0 && !Gear.fits(container.getItem(PART), item)) {
			problem = Component.translatable(Gear.anyPart(item) ? "screen.crystalbound.forge.needs_part" : "screen.crystalbound.forge.needs_own_part");
		}
		return new Offer(essences, parts, problem);
	}

	@Override
	public boolean clickMenuButton(Player player, int button) {
		if (button < 0 || button >= Action.values().length) {
			return false;
		}
		Action action = Action.values()[button];
		Offer offer = offer(action);
		if (offer == null || offer.problem() != null) {
			return false;
		}
		access.execute((level, pos) -> {
			ItemStack item = item().copy();
			switch (action) {
				case REINFORCE -> Reinforced.set(item, Reinforced.steps(item) + 1);
				case REPAIR -> item.setDamageValue(Math.max(0, item.getDamageValue() - (int) Math.ceil(offer.essences() * item.getMaxDamage() * Reinforcing.REPAIR)));
				case MOUNT -> {
					Fitting fitting = fitting(container.getItem(PART));
					var enchantmentRegistry = level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
					ItemEnchantments.Mutable effect = new ItemEnchantments.Mutable(item.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY));
					// A fitting replaces only another forge fitting. Keep every other enchantment.
					for (Fitting previous : Fitting.values()) {
						effect.set(enchantmentRegistry.getOrThrow(previous.effect), 0);
					}
					boolean hasOtherEnchantments = !effect.toImmutable().isEmpty();
					effect.set(enchantmentRegistry.getOrThrow(fitting.effect), fitting.strength);
					item.set(DataComponents.ENCHANTMENTS, effect.toImmutable());
					if (hasOtherEnchantments) {
						item.remove(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
					} else {
						item.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
					}
				}
			}
			container.setItem(ITEM, item);
			container.removeItem(ESSENCE, offer.essences());
			container.removeItem(PART, offer.parts());
			level.playSound(null, pos, action == Action.REPAIR ? SoundEvents.ANVIL_USE : SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.7F, 1 + 0.05F * Reinforced.steps(item));
		});
		return true;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);
		if (!slot.hasItem()) {
			return ItemStack.EMPTY;
		}
		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		if (!moveItemStackTo(stack, index <= PART ? PART + 1 : 0, index <= PART ? slots.size() : PART + 1, index <= PART)) {
			return ItemStack.EMPTY;
		}
		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}
		slot.onTake(player, stack);
		return before;
	}

	@Override
	public void removed(Player player) {
		super.removed(player);
		access.execute((level, pos) -> clearContainer(player, container));
	}

	@Override
	public boolean stillValid(Player player) {
		return stillValid(access, player, ModBlocks.REINFORCING_FORGE);
	}
}
