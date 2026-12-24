package io.github.crystalbound.city.shop;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.Network;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * One screen for everybody who sells or offers something. The server writes a page with offers, the client only shows it and says which one was clicked.
 * After every deal the page is written anew.
 */
public final class Counter {
	private static final double REACH = 9;
	/** A click on a tab counts from here. */
	public static final int TABS = 1000;

	/**
	 * @param side short words on the right, such as how many are left
	 * @param price empty if it costs nothing
	 */
	public record Offer(ItemStack icon, Component name, Component info, Component side, ItemStack price, boolean open) {
		private static final StreamCodec<RegistryFriendlyByteBuf, Offer> CODEC = StreamCodec.composite(ItemStack.OPTIONAL_STREAM_CODEC, Offer::icon,
				ComponentSerialization.STREAM_CODEC, Offer::name, ComponentSerialization.STREAM_CODEC, Offer::info, ComponentSerialization.STREAM_CODEC, Offer::side,
				ItemStack.OPTIONAL_STREAM_CODEC, Offer::price, ByteBufCodecs.BOOL, Offer::open, Offer::new);
	}

	/**
	 * @param tab which of the tabs is open
	 * @param cards whether the offers are large cards that show their whole text, as on a board with contracts
	 */
	public record PagePayload(Component title, Component text, boolean cards, List<Component> tabs, int tab, List<Offer> offers) implements CustomPacketPayload {
		public static final Type<PagePayload> TYPE = new Type<>(Crystalbound.id("counter"));
		private static final StreamCodec<RegistryFriendlyByteBuf, PagePayload> CODEC = StreamCodec.composite(ComponentSerialization.STREAM_CODEC, PagePayload::title,
				ComponentSerialization.STREAM_CODEC, PagePayload::text, ByteBufCodecs.BOOL, PagePayload::cards,
				ComponentSerialization.STREAM_CODEC.apply(ByteBufCodecs.list()), PagePayload::tabs, ByteBufCodecs.VAR_INT, PagePayload::tab, Offer.CODEC.apply(ByteBufCodecs.list()), PagePayload::offers, PagePayload::new);

		@Override
		public Type<PagePayload> type() {
			return TYPE;
		}
	}

	public record ChoicePayload(int number) implements CustomPacketPayload {
		public static final Type<ChoicePayload> TYPE = new Type<>(Crystalbound.id("counter_choice"));
		private static final StreamCodec<RegistryFriendlyByteBuf, ChoicePayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, ChoicePayload::number, ChoicePayload::new);

		@Override
		public Type<ChoicePayload> type() {
			return TYPE;
		}
	}

	/** Closes the screen, for example before a journey. */
	public record ClosePayload() implements CustomPacketPayload {
		public static final Type<ClosePayload> TYPE = new Type<>(Crystalbound.id("counter_close"));
		private static final StreamCodec<RegistryFriendlyByteBuf, ClosePayload> CODEC = StreamCodec.unit(new ClosePayload());

		@Override
		public Type<ClosePayload> type() {
			return TYPE;
		}
	}

	/** @param act false if nothing came of it, then it costs nothing */
	private record Deal(Offer offer, Predicate<ServerPlayer> act) {
	}

	/** What the server knows about a page. */
	public static final class Page {
		private final Component title;
		private final Component text;
		private final boolean cards;
		private final List<Deal> deals = new ArrayList<>();
		private List<Component> tabs = List.of();
		private int tab;
		private List<Function<ServerPlayer, Page>> behind = List.of();

		public Page(Component title, Component text, boolean cards) {
			this.title = title;
			this.text = text;
			this.cards = cards;
		}

		/** Name and text of the screen of this name. */
		public static Page of(String name) {
			return new Page(Component.translatable("screen.crystalbound.shop." + name), Component.translatable("screen.crystalbound.shop." + name + ".text"), false);
		}

		public Page add(Offer offer, Predicate<ServerPlayer> act) {
			deals.add(new Deal(offer, act));
			return this;
		}

		/** The whole page costs less, in emeralds. */
		public Page cheaper(int percent) {
			deals.replaceAll(deal -> {
				ItemStack price = deal.offer.price;
				if (!price.is(net.minecraft.world.item.Items.EMERALD)) {
					return deal;
				}
				Offer old = deal.offer;
				return new Deal(new Offer(old.icon, old.name, old.info, old.side, price.copyWithCount(Math.max(1, price.getCount() * (100 - percent) / 100)), old.open), deal.act);
			});
			return this;
		}

		/** Other pages that can be opened from this one. */
		public Page tabs(int open, List<Component> names, List<Function<ServerPlayer, Page>> writers) {
			tabs = names;
			tab = open;
			behind = writers;
			return this;
		}
	}

	private record Visit(Vec3 at, Function<ServerPlayer, Page> writer, Page page) {
	}

	private static final Map<UUID, Visit> VISITS = new HashMap<>();

	private Counter() {
	}

	public static void register() {
		PayloadTypeRegistry.clientboundPlay().register(PagePayload.TYPE, PagePayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(ClosePayload.TYPE, ClosePayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(ChoicePayload.TYPE, ChoicePayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(ChoicePayload.TYPE, (payload, context) -> choose(context.player(), payload.number));
	}

	static void forget() {
		VISITS.clear();
	}

	/** @param at what the player has to stay near to */
	public static void open(ServerPlayer player, Vec3 at, Function<ServerPlayer, Page> writer) {
		Page page = writer.apply(player);
		VISITS.put(player.getUUID(), new Visit(at, writer, page));
		Network.send(player, new PagePayload(page.title, page.text, page.cards, page.tabs, page.tab, page.deals.stream().map(Deal::offer).toList()));
	}

	/** Another page at the same place. */
	public static void turn(ServerPlayer player, Function<ServerPlayer, Page> writer) {
		Visit visit = VISITS.get(player.getUUID());
		open(player, visit == null ? player.position() : visit.at, writer);
	}

	/** The visit is over, but another screen follows. */
	static void leave(ServerPlayer player) {
		VISITS.remove(player.getUUID());
	}

	public static void close(ServerPlayer player) {
		VISITS.remove(player.getUUID());
		Network.send(player, new ClosePayload());
	}

	/** Also used by the tests. */
	public static void choose(ServerPlayer player, int number) {
		Visit visit = VISITS.get(player.getUUID());
		if (visit == null || !player.isAlive() || visit.at.distanceTo(player.position()) > REACH || number < 0) {
			return;
		}
		if (number >= TABS && number - TABS < visit.page.behind.size()) {
			open(player, visit.at, visit.page.behind.get(number - TABS));
			return;
		}
		if (number >= visit.page.deals.size()) {
			return;
		}
		// Something may have changed since the page was written.
		Page now = visit.writer.apply(player);
		Deal deal = number < now.deals.size() ? now.deals.get(number) : null;
		if (deal == null || !deal.offer.open || !deal.offer.name.equals(visit.page.deals.get(number).offer.name) || !owns(player, deal.offer.price)) {
			open(player, visit.at, visit.writer);
			return;
		}
		if (deal.act.test(player)) {
			ItemStack price = deal.offer.price;
			if (!price.isEmpty()) {
				player.getInventory().clearOrCountMatchingItems(stack -> stack.is(price.getItem()), price.getCount(), player.inventoryMenu.getCraftSlots());
				player.level().playSound(null, player, SoundEvents.VILLAGER_YES, SoundSource.NEUTRAL, 0.6F, 1);
			}
		}
		// Unless the deal has led somewhere else.
		if (VISITS.get(player.getUUID()) == visit) {
			open(player, visit.at, visit.writer);
		}
	}

	private static boolean owns(ServerPlayer player, ItemStack price) {
		return price.isEmpty() || player.getInventory().countItem(price.getItem()) >= price.getCount();
	}

	/** The names of the offers on the open page, for the tests. */
	public static List<String> names(ServerPlayer player) {
		Visit visit = VISITS.get(player.getUUID());
		return visit == null ? List.of() : visit.page.deals.stream().map(deal -> deal.offer.name.getString()).toList();
	}
}
