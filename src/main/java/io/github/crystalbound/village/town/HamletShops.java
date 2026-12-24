package io.github.crystalbound.village.town;

import io.github.crystalbound.ModItems;
import io.github.crystalbound.city.life.CityPerson;
import io.github.crystalbound.city.shop.Caravans;
import io.github.crystalbound.city.shop.Counter;
import io.github.crystalbound.city.shop.Counter.Offer;
import io.github.crystalbound.city.shop.Counter.Page;
import io.github.crystalbound.city.shop.Shops;
import io.github.crystalbound.city.life.Crime;
import io.github.crystalbound.realm.Realms;
import java.util.List;
import java.util.Random;
import java.util.function.Function;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What the people in the new buildings of a village sell and do. */
public final class HamletShops {
	private static final int BED_PRICE = 2;
	private static final int SCROLL_PRICE = 12;
	private static final int PILE = 10;
	private static final List<String> FROM_HIDES = List.of("whisper_helmet", "whisper_chestplate", "whisper_leggings", "whisper_boots", "tidesong_helmet", "tidesong_boots");
	private static final List<String> FROM_CLAWS = List.of("foamlance", "hussar_sabre");

	private HamletShops() {
	}

	/** Somebody in a village was clicked. */
	public static void open(ServerPlayer player, CityPerson person) {
		Hamlet hamlet = Hamlets.byKey(player.level(), person.hamlet());
		if (hamlet == null) {
			return;
		}
		Function<ServerPlayer, Page> page = switch (person.job()) {
			case CARAVAN -> who -> Caravans.page(who, now(who, hamlet));
			case TAVERN -> who -> tavern(who, now(who, hamlet));
			case TRAVELER -> HamletShops::traveler;
			case TRAPPER -> who -> {
				Page goods = Page.of("trapper");
				Shops.trapper(goods, who);
				return goods;
			};
			case TRADER -> who -> trader(who, now(who, hamlet));
			case CRAFTSMAN -> who -> workshop(who, now(who, hamlet));
			case GARDENER -> who -> garden(who, now(who, hamlet));
			default -> null;
		};
		if (page == null) {
			person.say(player, "village_guard");
		} else if (person.job() == io.github.crystalbound.city.life.Job.CARAVAN && Crime.isMurderer(player)) {
			person.say(player, "no_caravan");
		} else {
			Counter.open(player, person.position(), who -> now(who, hamlet).isCheap(who.level()) ? page.apply(who).cheaper(Hamlet.SALE) : page.apply(who));
		}
	}

	private static Hamlet now(ServerPlayer player, Hamlet hamlet) {
		Hamlet now = Hamlets.byKey(player.level(), hamlet.key());
		return now == null ? hamlet : now;
	}

	private static Component text(String key, Object... with) {
		return Component.translatable("screen.crystalbound.shop." + key, with);
	}

	private static boolean give(ServerPlayer player, ItemStack stack) {
		player.getInventory().placeItemBackInInventory(stack.copy());
		return true;
	}

	private static Page tavern(ServerPlayer player, Hamlet hamlet) {
		Page page = Page.of("tavern");
		boolean heard = HamletNotes.get(player, "rumor", hamlet) == Growth.day(player.level());
		page.add(new Offer(new ItemStack(Items.WRITABLE_BOOK), text("tavern.rumor"), text(heard ? "tavern.rumor.heard" : "tavern.rumor.text"), Component.empty(), ItemStack.EMPTY, !heard), who -> {
			Rumors.tell(who, hamlet);
			return true;
		});
		Hamlet.Post bed = hamlet.post("tavern_bed");
		if (bed != null) {
			page.add(new Offer(new ItemStack(Items.RED_BED), text("inn.bed"), text("inn.bed.text"), Component.empty(), new ItemStack(Items.EMERALD, BED_PRICE), true), who -> Shops.sleep(who, bed.pos()));
		}
		Object[] dishes = {Items.COOKED_MUTTON, 4, 2, Items.MUSHROOM_STEW, 1, 1, Items.BEETROOT_SOUP, 1, 1, Items.BREAD, 6, 2, Items.PUMPKIN_PIE, 3, 2, ModItems.byName("rations"), 4, 3};
		for (int i = 0; i < dishes.length; i += 3) {
			Shops.add(page, player, (Item) dishes[i], (int) dishes[i + 1], (int) dishes[i + 2], 0);
		}
		return page;
	}

	private static Page traveler(ServerPlayer player) {
		Page page = Shops.repair(Page.of("traveler"), player);
		Object[] armor = {Items.LEATHER_HELMET, 3, Items.LEATHER_CHESTPLATE, 5, Items.LEATHER_LEGGINGS, 4, Items.LEATHER_BOOTS, 3, Items.IRON_HELMET, 6, Items.IRON_CHESTPLATE, 10, Items.IRON_LEGGINGS, 9, Items.IRON_BOOTS, 5,
				Items.SHIELD, 4};
		for (int i = 0; i < armor.length; i += 2) {
			Shops.add(page, player, (Item) armor[i], 1, (int) armor[i + 1], 1);
		}
		return page;
	}

	private static Page trader(ServerPlayer player, Hamlet hamlet) {
		Page page = Page.of("trader");
		long week = Growth.day(player.level()) / 7;
		Realms.Realm realm = Realms.ALL.get(new Random(hamlet.key() * 31 + week).nextInt(Realms.ALL.size()));
		ItemStack scroll = new ItemStack(ModItems.byName(realm.id() + "_scroll"));
		boolean left = HamletNotes.get(player, "scroll", hamlet) != week;
		page.add(new Offer(scroll, Component.translatable("pack.crystalbound." + realm.id()), text("library.sell"), text(left ? "trader.week" : "trader.next_week"), new ItemStack(Items.EMERALD, SCROLL_PRICE), left), who -> {
			HamletNotes.put(who, "scroll", hamlet, week);
			return give(who, scroll);
		});
		Object[] goods = {Items.BREAD, 6, 2, Items.APPLE, 8, 2, Items.COOKED_BEEF, 4, 3, Items.GOLDEN_CARROT, 4, 5, Items.WHEAT_SEEDS, 16, 1, Items.CARROT, 12, 2, Items.POTATO, 12, 2, Items.PUMPKIN_SEEDS, 8, 2, Items.MELON_SEEDS, 8, 2,
				Items.BEETROOT_SEEDS, 12, 1, Items.BONE_MEAL, 12, 2};
		for (int i = 0; i < goods.length; i += 3) {
			Shops.add(page, player, (Item) goods[i], (int) goods[i + 1], (int) goods[i + 2], 0);
		}
		return page;
	}

	/** Ten hides or ten claws become something finished overnight. */
	private static Page workshop(ServerPlayer player, Hamlet hamlet) {
		Page page = Page.of("workshop");
		// The day it was brought and which of both it was, or -1.
		long order = HamletNotes.get(player, "order", hamlet);
		if (order >= 0) {
			List<String> pieces = order % 2 == 0 ? FROM_HIDES : FROM_CLAWS;
			ItemStack piece = new ItemStack(ModItems.byName(pieces.get(new Random(hamlet.key() + order * 7919 + player.getUUID().hashCode()).nextInt(pieces.size()))));
			boolean ready = Growth.day(player.level()) > order / 2;
			return page.add(new Offer(piece, ready ? piece.getHoverName() : text("workshop.working"), text(ready ? "workshop.ready" : "workshop.wait"), Component.empty(), ItemStack.EMPTY, ready), who -> {
				HamletNotes.put(who, "order", hamlet, -1);
				who.level().playSound(null, who, SoundEvents.SMITHING_TABLE_USE, SoundSource.PLAYERS, 0.8F, 1);
				return give(who, piece);
			});
		}
		String[] parts = {"hide", "claw"};
		for (int i = 0; i < parts.length; i++) {
			int kind = i;
			ItemStack pile = new ItemStack(ModItems.byName(parts[i]), PILE);
			page.add(new Offer(new ItemStack(ModItems.byName(i == 0 ? "whisper_chestplate" : "hussar_sabre")), text("workshop." + parts[i]), text("workshop." + parts[i] + ".text"),
					Component.translatable("screen.crystalbound.guild.have", player.getInventory().countItem(pile.getItem())), pile, true), who -> {
						HamletNotes.put(who, "order", hamlet, Growth.day(who.level()) * 2 + kind);
						return true;
					});
		}
		return page;
	}

	private static Page garden(ServerPlayer player, Hamlet hamlet) {
		long today = Growth.day(player.level());
		boolean left = HamletNotes.get(player, "food", hamlet) != today;
		return Page.of("garden").add(new Offer(new ItemStack(Items.GOLDEN_CARROT), text("garden.basket"), text(left ? "garden.basket.text" : "garden.tomorrow"), Component.empty(), ItemStack.EMPTY, left), who -> {
			HamletNotes.put(who, "food", hamlet, today);
			give(who, new ItemStack(Items.BREAD, 4));
			give(who, new ItemStack(Items.BAKED_POTATO, 6));
			return give(who, new ItemStack(Items.GOLDEN_CARROT, 3));
		});
	}
}
