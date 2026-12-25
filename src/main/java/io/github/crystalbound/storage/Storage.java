package io.github.crystalbound.storage;

import com.mojang.serialization.Codec;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.Network;
import io.github.crystalbound.pack.BackpackMenu;
import io.github.crystalbound.pack.Backpacks;
import io.github.crystalbound.village.town.HamletRules;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.chunk.LevelChunk;

/** Puts things away into the chests around, sorts them and tells where they are. */
public final class Storage {
	/** How far things may fly into a chest, and how far somebody may look for them. */
	public static final int STASH = 16;
	public static final int FIND = 32;
	/** Slots of the backpack are counted from here on, those of the inventory from 0. */
	public static final int PACK = 100;
	private static final int HOTBAR = Inventory.getSelectionSize();
	private static final int MAIN = Inventory.INVENTORY_SIZE;
	/** Of the answer to a search. The nearest chests come first. */
	private static final int MOST = 8000;

	/** Slots that neither stashing nor sorting touches. */
	private static final AttachmentType<Set<Integer>> LOCKED = AttachmentRegistry.create(Crystalbound.id("locked_slots"), b -> b
			.persistent(Codec.INT.listOf().xmap(Set::copyOf, List::copyOf)).copyOnDeath()
			.syncWith(ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).map(Set::copyOf, List::copyOf), AttachmentSyncPredicate.targetOnly()));

	/** One chest, a double one with both of its places. */
	public record Chest(List<BlockPos> places, Container box) {
	}

	/** So many of an item in one chest. */
	public record Pile(Holder<Item> item, Component name, int count) {
		private static final StreamCodec<RegistryFriendlyByteBuf, Pile> CODEC = StreamCodec.composite(Item.STREAM_CODEC, Pile::item,
				ComponentSerialization.STREAM_CODEC, Pile::name, ByteBufCodecs.VAR_INT, Pile::count, Pile::new);
	}

	public record Found(List<BlockPos> places, List<Pile> piles) {
		private static final StreamCodec<RegistryFriendlyByteBuf, Found> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()).cast(), Found::places,
				Pile.CODEC.apply(ByteBufCodecs.list()), Found::piles, Found::new);
	}

	/** Everything in the chests around, and what the player carries. */
	public record FoundPayload(List<Found> chests, List<Pile> carried) implements CustomPacketPayload {
		public static final Type<FoundPayload> TYPE = new Type<>(Crystalbound.id("found"));
		private static final StreamCodec<RegistryFriendlyByteBuf, FoundPayload> CODEC = StreamCodec.composite(Found.CODEC.apply(ByteBufCodecs.list()), FoundPayload::chests,
				Pile.CODEC.apply(ByteBufCodecs.list()), FoundPayload::carried, FoundPayload::new);

		@Override
		public Type<FoundPayload> type() {
			return TYPE;
		}
	}

	/** The chests that have just taken something. */
	public record StashedPayload(List<BlockPos> places) implements CustomPacketPayload {
		public static final Type<StashedPayload> TYPE = new Type<>(Crystalbound.id("stashed"));
		private static final StreamCodec<RegistryFriendlyByteBuf, StashedPayload> CODEC = StreamCodec.composite(BlockPos.STREAM_CODEC.apply(ByteBufCodecs.list()).cast(), StashedPayload::places, StashedPayload::new);

		@Override
		public Type<StashedPayload> type() {
			return TYPE;
		}
	}

	private Storage() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(FoundPayload.TYPE, FoundPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(StashedPayload.TYPE, StashedPayload.CODEC);
	}

	// ---- locks ----
	public static boolean isLocked(Player player, int slot) {
		return player.getAttachedOrElse(LOCKED, Set.<Integer>of()).contains(slot);
	}

	/** The number of a slot that can be locked, or -1. The hotbar never moves anyway. */
	public static int number(AbstractContainerMenu menu, Slot slot) {
		if (slot.container instanceof Inventory) {
			return slot.getContainerSlot() >= HOTBAR && slot.getContainerSlot() < MAIN ? slot.getContainerSlot() : -1;
		}
		return menu instanceof BackpackMenu pack && slot.index < pack.kind().slots() ? PACK + slot.index : -1;
	}

	public static void lock(ServerPlayer player, String argument) {
		int slot;
		try {
			slot = Integer.parseInt(argument);
		} catch (NumberFormatException e) {
			return;
		}
		if ((slot < HOTBAR || slot >= MAIN) && (slot < PACK || slot >= PACK + 54)) {
			return;
		}
		Set<Integer> locked = new HashSet<>(player.getAttachedOrElse(LOCKED, Set.of()));
		if (!locked.remove(slot)) {
			locked.add(slot);
		}
		player.setAttached(LOCKED, Set.copyOf(locked));
	}

	// ---- chests ----
	/** Those this player may open, the nearest first. Chests with loot that nobody has seen yet stay a secret, and full of it. */
	public static List<Chest> near(ServerPlayer player, int radius) {
		ServerLevel level = player.level();
		BlockPos here = player.blockPosition();
		List<BlockEntity> all = new ArrayList<>();
		for (int x = here.getX() - radius >> 4; x <= here.getX() + radius >> 4; x++) {
			for (int z = here.getZ() - radius >> 4; z <= here.getZ() + radius >> 4; z++) {
				LevelChunk chunk = level.getChunkSource().getChunkNow(x, z);
				if (chunk != null) {
					chunk.getBlockEntities().values().stream().filter(box -> box.getBlockPos().closerThan(here, radius)).forEach(all::add);
				}
			}
		}
		all.sort(Comparator.comparingDouble(box -> box.getBlockPos().distSqr(here)));
		List<Chest> chests = new ArrayList<>();
		Set<BlockPos> seen = new HashSet<>();
		for (BlockEntity entity : all) {
			if (seen.contains(entity.getBlockPos()) || !opens(player, entity)) {
				continue;
			}
			List<BlockPos> places = List.of(entity.getBlockPos());
			Container box = (Container) entity;
			BlockState state = entity.getBlockState();
			if (entity instanceof ChestBlockEntity && state.getBlock() instanceof ChestBlock block && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
				BlockPos other = ChestBlock.getConnectedBlockPos(entity.getBlockPos(), state);
				if (level.isLoaded(other) && level.getBlockEntity(other) instanceof ChestBlockEntity half) {
					if (!opens(player, half)) {
						continue;
					}
					Container both = ChestBlock.getContainer(block, state, level, entity.getBlockPos(), true);
					if (both != null && both.getContainerSize() > box.getContainerSize()) {
						box = both;
						places = List.of(entity.getBlockPos(), other);
					}
				}
			}
			seen.addAll(places);
			chests.add(new Chest(places, box));
		}
		return chests;
	}

	private static boolean opens(ServerPlayer player, BlockEntity entity) {
		return (entity instanceof ChestBlockEntity || entity instanceof BarrelBlockEntity || entity instanceof ShulkerBoxBlockEntity)
				&& entity instanceof RandomizableContainerBlockEntity box && box.getLootTable() == null && !box.isLocked() && !entity.isRemoved()
				&& player.level().mayInteract(player, entity.getBlockPos()) && !HamletRules.isForeign(player, entity.getBlockPos());
	}

	// ---- stash ----
	/** Everything that some chest already has more of goes there. The hotbar, worn things and locked slots stay. */
	public static void stash(ServerPlayer player) {
		if (!player.isAlive() || player.isSpectator()) {
			return;
		}
		List<Chest> chests = near(player, STASH);
		Container pack = Backpacks.content(player);
		Set<BlockPos> glowing = new LinkedHashSet<>();
		int[] moved = new int[2];
		int full = 0;
		for (int i = HOTBAR; i < MAIN; i++) {
			full += isLocked(player, i) ? 0 : stash(player.getInventory(), i, chests, glowing, moved);
		}
		for (int i = 0; pack != null && i < pack.getContainerSize(); i++) {
			full += isLocked(player, PACK + i) ? 0 : stash(pack, i, chests, glowing, moved);
		}
		if (moved[0] == 0) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.stash." + (chests.isEmpty() ? "no_chest" : full > 0 ? "full" : "nothing")));
			return;
		}
		player.sendOverlayMessage(Component.translatable("message.crystalbound.stash." + (full > 0 ? "some" : "done"), moved[0], (int) chests.stream().filter(chest -> glowing.contains(chest.places().getFirst())).count()));
		player.level().playSound(null, player.blockPosition(), SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.PLAYERS, 0.8F, 1.1F);
		Network.send(player, new StashedPayload(List.copyOf(glowing)));
	}

	/** Returns 1 if something had to stay because the chests are full. */
	private static int stash(Container from, int slot, List<Chest> chests, Set<BlockPos> glowing, int[] moved) {
		ItemStack stack = from.getItem(slot);
		if (stack.isEmpty()) {
			return 0;
		}
		List<Chest> fitting = chests.stream().filter(chest -> chest.box().hasAnyMatching(there -> there.is(stack.getItem()))).toList();
		if (fitting.isEmpty()) {
			return 0;
		}
		ItemStack rest = stack.copy();
		for (int round = 0; round < 2 && !rest.isEmpty(); round++) {
			for (Chest chest : fitting) {
				int before = rest.getCount();
				fill(chest.box(), rest, round == 1);
				if (rest.getCount() < before) {
					moved[0] += before - rest.getCount();
					glowing.addAll(chest.places());
				}
				if (rest.isEmpty()) {
					break;
				}
			}
		}
		if (rest.getCount() < stack.getCount()) {
			from.setItem(slot, rest);
			from.setChanged();
		}
		return rest.isEmpty() ? 0 : 1;
	}

	/** First onto stacks of the same, then with {@code empty} into free slots. */
	private static void fill(Container box, ItemStack rest, boolean empty) {
		boolean changed = false;
		for (int i = 0; i < box.getContainerSize() && !rest.isEmpty(); i++) {
			ItemStack there = box.getItem(i);
			if (empty != there.isEmpty() || !box.canPlaceItem(i, rest) || !empty && !ItemStack.isSameItemSameComponents(there, rest)) {
				continue;
			}
			int fits = Math.min(rest.getCount(), box.getMaxStackSize(rest) - there.getCount());
			if (fits > 0) {
				box.setItem(i, rest.copyWithCount(there.getCount() + fits));
				rest.shrink(fits);
				changed = true;
			}
		}
		if (changed) {
			box.setChanged();
		}
	}

	// ---- sort ----
	/** {@code what}: "inventory" or everything else, the open chest or backpack. */
	public static void sort(ServerPlayer player, String what) {
		AbstractContainerMenu menu = player.containerMenu;
		boolean own = what.equals("inventory");
		if (player.isSpectator() || !own && !(menu instanceof ChestMenu || menu instanceof ShulkerBoxMenu || menu instanceof BackpackMenu)) {
			return;
		}
		List<Slot> slots = new ArrayList<>();
		for (Slot slot : menu.slots) {
			int number = number(menu, slot);
			if (own ? number >= 0 && number < PACK && !isLocked(player, number) : !(slot.container instanceof Inventory) && (number < 0 || !isLocked(player, number))) {
				slots.add(slot);
			}
		}
		if (slots.isEmpty() || slots.stream().anyMatch(slot -> slot.hasItem() && (!slot.mayPickup(player) || !slot.mayPlace(slot.getItem())))) {
			return;
		}
		Slot any = slots.getFirst();
		List<ItemStack> sorted = Sorting.sort(slots.stream().map(Slot::getItem).toList(), any::getMaxStackSize);
		if (sorted.size() > slots.size()) {
			return;
		}
		for (int i = 0; i < slots.size(); i++) {
			ItemStack next = i < sorted.size() ? sorted.get(i) : ItemStack.EMPTY;
			if (!ItemStack.matches(slots.get(i).getItem(), next)) {
				slots.get(i).set(next);
			}
		}
		menu.broadcastChanges();
	}

	// ---- find ----
	public static void find(ServerPlayer player) {
		List<Found> found = new ArrayList<>();
		int sum = 0;
		for (Chest chest : near(player, FIND)) {
			List<ItemStack> content = new ArrayList<>();
			chest.box().forEach(content::add);
			List<Pile> piles = piles(content);
			sum += piles.size();
			if (sum > MOST) {
				break;
			}
			if (!piles.isEmpty()) {
				found.add(new Found(chest.places(), piles));
			}
		}
		List<ItemStack> carried = new ArrayList<>();
		player.getInventory().forEach(carried::add);
		Container pack = Backpacks.content(player);
		if (pack != null) {
			pack.forEach(carried::add);
		}
		Network.send(player, new FoundPayload(found, piles(carried)));
	}

	private record Kind(Item item, String name) {
	}

	/** Also counts what lies in a shulker box or a backpack within. */
	private static List<Pile> piles(List<ItemStack> stacks) {
		Map<Kind, Pile> piles = new LinkedHashMap<>();
		stacks.forEach(stack -> count(stack, piles, 0));
		return List.copyOf(piles.values());
	}

	private static void count(ItemStack stack, Map<Kind, Pile> piles, int depth) {
		if (stack.isEmpty()) {
			return;
		}
		Component name = stack.getStyledHoverName();
		piles.merge(new Kind(stack.getItem(), name.getString()), new Pile(BuiltInRegistries.ITEM.wrapAsHolder(stack.getItem()), name, stack.getCount()),
				(a, b) -> new Pile(a.item, a.name, a.count + b.count));
		var inside = stack.get(DataComponents.CONTAINER);
		if (inside != null && depth < 3) {
			inside.nonEmptyItemCopyStream().forEach(thing -> count(thing, piles, depth + 1));
		}
	}

	/** Tools first, then blocks, then everything else. */
	static int group(ItemStack stack) {
		return stack.isDamageableItem() || stack.getMaxStackSize() == 1 ? 0 : stack.getItem() instanceof BlockItem ? 1 : 2;
	}
}
