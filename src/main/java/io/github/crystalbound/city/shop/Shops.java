package io.github.crystalbound.city.shop;

import io.github.crystalbound.ModItems;
import io.github.crystalbound.Network;
import io.github.crystalbound.Progression;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import io.github.crystalbound.city.CityItems;
import io.github.crystalbound.city.CitySite;
import io.github.crystalbound.city.life.CityPerson;
import io.github.crystalbound.city.life.Crime;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.Quest;
import io.github.crystalbound.tier.MasterSmith;
import io.github.crystalbound.guild.Guild;
import io.github.crystalbound.guild.Good;
import io.github.crystalbound.guild.contract.Exams;
import io.github.crystalbound.guild.contract.Standing;
import io.github.crystalbound.guild.contract.Trials;
import io.github.crystalbound.realm.Realms;
import io.github.crystalbound.story.StoryBoss;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.DyedItemColor;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.phys.Vec3;

/** What the people of the cities sell and do. */
public final class Shops {
	private static final int BED_PRICE = 2;
	private static final int DYE_PRICE = 3;
	private static final int REPAIR_PRICE = 6;
	private static final int SCROLL_PRICE = 14;
	private static final int SCROLL_WORTH = 4;
	private static final int SHULKER_PRICE = 20;
	private static final int STALLS = 6;
	private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	private Shops() {
	}

	public static void register() {
		Counter.register();
		Bank.register();
		Caravans.register();
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> Counter.forget());
	}

	/** Somebody of a city was clicked. */
	public static void open(ServerPlayer player, CityPerson person) {
		City city = person.city();
		Function<ServerPlayer, Counter.Page> page = switch (person.job()) {
			case GENERAL -> who -> general(who, 0);
			case BAKERY -> Shops::bakery;
			case INN -> who -> inn(who, city);
			case ESSENCE -> who -> essence(who, 2);
			case CARAVAN -> who -> Caravans.page(who, city);
			case DYER -> Shops::dyer;
			case FLETCHER -> Shops::fletcher;
			case ARENA -> Trials::page;
			case LIBRARY -> Shops::library;
			case STALL -> who -> stall(who, person, 0);
			case GUILD_MASTER -> Shops::guild;
			case GUILD_SMITH -> Shops::repair;
			case EXAMINER -> who -> Exams.page(who, city);
			case CAPTAIN -> who -> captain(who, city);
			case BANK, SMITH, CITIZEN, GUARD, ARCHER, BARD, CHILD -> null;
			// They work in villages and have pages of their own there.
			case TAVERN, TRAVELER, TRAPPER, TRADER, CRAFTSMAN, GARDENER -> null;
		};
		switch (person.job()) {
			case BANK -> Bank.open(player, person);
			case SMITH -> {
				person.say(player, "smith");
				MasterSmith.open(player);
			}
			case BARD -> person.say(player, "bard");
			case CHILD -> person.say(player, "child." + player.getRandom().nextInt(6));
			case CITIZEN -> person.say(player, "talk." + city.id + "." + (person.skin() + player.getRandom().nextInt(2)) % 5);
			case GUARD, ARCHER -> person.say(player, "guard." + player.getRandom().nextInt(3));
			case TAVERN, TRAVELER, TRAPPER, TRADER, CRAFTSMAN, GARDENER -> {
			}
			case CARAVAN -> {
				if (Crime.isMurderer(player)) {
					person.say(player, "no_caravan");
				} else {
					Counter.open(player, person.position(), page);
				}
			}
			default -> Counter.open(player, person.position(), page);
		}
	}

	// ---- goods ----
	private static ItemStack emeralds(int count) {
		return new ItemStack(Items.EMERALD, count);
	}

	private static Component left(ServerPlayer player, String what, int limit) {
		return limit == 0 ? Component.empty() : Component.translatable("screen.crystalbound.guild.left", Math.max(0, limit - bought(player, what)), limit);
	}

	private static int bought(ServerPlayer player, String what) {
		return player.getAttachedOrCreate(Guild.LEDGER).count(what, Guild.today(player));
	}

	private static String key(ItemStack stack) {
		return "city/" + stack.getItem() + (stack.has(DataComponents.POTION_CONTENTS) ? stack.get(DataComponents.POTION_CONTENTS).potion().map(Holder::getRegisteredName).orElse("") : "");
	}

	/** @param limit for each player and day, 0 if there is always more */
	private static void sell(Counter.Page page, ServerPlayer player, ItemStack good, int price, int limit) {
		sell(page, player, good, price, limit, Component.empty(), stack -> true);
	}

	private static void sell(Counter.Page page, ServerPlayer player, ItemStack good, int price, int limit, Component info, Predicate<ServerPlayer> after) {
		String key = key(good);
		page.add(new Counter.Offer(good, good.getHoverName(), info, left(player, key, limit), emeralds(price), limit == 0 || bought(player, key) < limit), who -> {
			who.getInventory().placeItemBackInInventory(good.copy());
			if (limit > 0) {
				Guild.note(who, key, 1);
			}
			return after.test(who);
		});
	}

	/** @param goods item, count, price and limit in turn */
	private static Counter.Page shelf(String name, ServerPlayer player, Object... goods) {
		Counter.Page page = Counter.Page.of(name);
		for (int i = 0; i < goods.length; i += 4) {
			sell(page, player, new ItemStack((Item) goods[i], (int) goods[i + 1]), (int) goods[i + 2], (int) goods[i + 3]);
		}
		return page;
	}

	/** @param tab 0 for everyday goods, 1 for shulker boxes, 2 for enchanted books */
	private static Counter.Page general(ServerPlayer player, int tab) {
		Counter.Page page;
		if (tab == 0) {
			page = goods(player);
		} else if (tab == 1) {
			page = new Counter.Page(Component.translatable("screen.crystalbound.shop.general"), Component.translatable("screen.crystalbound.shop.general.shulkers"), false);
			for (Item box : items("shulker_box " + dyed("shulker_box"))) {
				sell(page, player, new ItemStack(box), SHULKER_PRICE, 0);
			}
		} else {
			page = books(player);
		}
		return page.tabs(tab,
				List.of(Component.translatable("screen.crystalbound.shop.general.goods"), Component.translatable("screen.crystalbound.shop.general.boxes"), Component.translatable("screen.crystalbound.shop.general.books")),
				List.of(who -> general(who, 0), who -> general(who, 1), who -> general(who, 2)));
	}

	private static Counter.Page books(ServerPlayer player) {
		Counter.Page page = new Counter.Page(Component.translatable("screen.crystalbound.shop.general"),
				Component.translatable("screen.crystalbound.shop.general.books.text"), false);
		sell(page, player, enchantedBook(player, Enchantments.EFFICIENCY, 5), 24, 0);
		sell(page, player, enchantedBook(player, Enchantments.UNBREAKING, 3), 16, 0);
		return page;
	}

	private static ItemStack enchantedBook(ServerPlayer player, ResourceKey<Enchantment> enchantment, int level) {
		ItemStack book = new ItemStack(Items.ENCHANTED_BOOK);
		ItemEnchantments.Mutable stored = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
		stored.set(player.level().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(enchantment), level);
		book.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());
		return book;
	}

	private static Counter.Page goods(ServerPlayer player) {
		return shelf("general", player, Items.TORCH, 16, 1, 0, Items.ARROW, 16, 2, 0, Items.OAK_LOG, 16, 2, 0, Items.COBBLESTONE, 32, 1, 0, Items.GLASS, 8, 2, 0, Items.COAL, 8, 2, 0, Items.IRON_INGOT, 4, 3, 6,
				Items.LADDER, 8, 1, 0, Items.STRING, 6, 2, 0, Items.LEATHER, 4, 3, 6, Items.BUCKET, 1, 3, 0, Items.WATER_BUCKET, 1, 3, 0, Items.FLINT_AND_STEEL, 1, 3, 0, Items.SHEARS, 1, 2, 0, Items.LEAD, 1, 2, 0,
				Items.OAK_BOAT, 1, 2, 0, Items.NAME_TAG, 1, 8, 1, Items.SADDLE, 1, 8, 1, Items.LANTERN, 4, 2, 0, Items.PAPER, 8, 1, 0);
	}

	private static Counter.Page bakery(ServerPlayer player) {
		return shelf("bakery", player, Items.BREAD, 6, 2, 0, Items.COOKIE, 12, 2, 0, Items.PUMPKIN_PIE, 3, 2, 0, Items.CAKE, 1, 3, 0, Items.BAKED_POTATO, 6, 2, 0, Items.HONEY_BOTTLE, 2, 2, 0, Items.GOLDEN_CARROT, 4, 5, 4,
				Items.WHEAT, 12, 2, 0, Items.EGG, 6, 1, 0, Items.SUGAR, 8, 1, 0);
	}

	private static Counter.Page inn(ServerPlayer player, City city) {
		Counter.Page page = Counter.Page.of("inn");
		page.add(new Counter.Offer(new ItemStack(Items.RED_BED), Component.translatable("screen.crystalbound.shop.inn.bed"), Component.translatable("screen.crystalbound.shop.inn.bed.text"), Component.empty(), emeralds(BED_PRICE), true),
				who -> {
					CitySite site = Cities.site(city);
					BlockPos bed = Cities.plan(city).places.get("inn_bed");
					return bed != null && sleep(who, site.at(bed));
				});
		Object[] dishes = {Items.COOKED_BEEF, 4, 3, Items.COOKED_PORKCHOP, 4, 3, Items.COOKED_CHICKEN, 4, 2, Items.RABBIT_STEW, 1, 1, Items.MUSHROOM_STEW, 1, 1, Items.BEETROOT_SOUP, 1, 1, Items.COOKED_SALMON, 4, 2,
				Items.APPLE, 6, 2, ModItems.byName("rations"), 4, 3, ModItems.byName("focus_tonic"), 1, 4};
		for (int i = 0; i < dishes.length; i += 3) {
			sell(page, player, new ItemStack((Item) dishes[i], (int) dishes[i + 1]), (int) dishes[i + 2], 0);
		}
		return page;
	}

	/** The bed of an inn or a tavern: the player wakes up here after a death, and at night they sleep in it right away. */
	public static boolean sleep(ServerPlayer player, BlockPos bed) {
		ServerLevel level = player.level();
		if (!(level.getBlockState(bed).getBlock() instanceof BedBlock)) {
			return false;
		}
		if (level.getBlockState(bed).getValue(BedBlock.OCCUPIED)) {
			player.sendOverlayMessage(Component.translatable("block.minecraft.bed.occupied"));
			return false;
		}
		Vec3 beside = BedBlock.findStandUpPosition(net.minecraft.world.entity.EntityType.PLAYER, level, bed, level.getBlockState(bed).getValue(BedBlock.FACING), player.getYRot()).orElse(Vec3.atBottomCenterOf(bed.above()));
		Counter.close(player);
		player.teleportTo(beside.x, beside.y, beside.z);
		boolean asleep = player.startSleepInBed(bed).right().isPresent();
		player.setRespawnPosition(new ServerPlayer.RespawnConfig(new LevelData.RespawnData(GlobalPos.of(level.dimension(), BlockPos.containing(beside)), player.getYRot(), 0), true), false);
		if (!asleep) {
			player.sendSystemMessage(Component.translatable("message.crystalbound.city.bed"));
		}
		return true;
	}

	/** @param rate so many of any other element for one */
	public static Counter.Page essence(ServerPlayer player, int rate) {
		Counter.Page page = new Counter.Page(Component.translatable("screen.crystalbound.shop.essence"), Component.translatable("screen.crystalbound.shop.essence.text", rate), false);
		for (Element wanted : Element.values()) {
			for (Element given : Element.values()) {
				if (wanted == Element.NEUTRAL || given == Element.NEUTRAL || given == wanted) {
					continue;
				}
				ItemStack price = new ItemStack(ModItems.essence(given), rate);
				int have = player.getInventory().countItem(price.getItem());
				if (have >= rate) {
					ItemStack good = new ItemStack(ModItems.essence(wanted));
					page.add(new Counter.Offer(good, good.getHoverName(), Component.translatable("screen.crystalbound.shop.essence.pay", price.getHoverName()), Component.translatable("screen.crystalbound.guild.have", have), price, true),
							who -> who.addItem(good.copy()) || drop(who, good));
				}
			}
		}
		return page;
	}

	private static boolean drop(ServerPlayer player, ItemStack good) {
		player.getInventory().placeItemBackInInventory(good.copy());
		return true;
	}

	// ---- armor dyer ----
	private static Counter.Page dyer(ServerPlayer player) {
		Counter.Page page = Counter.Page.of("dyer");
		for (EquipmentSlot slot : WORN) {
			ItemStack worn = player.getItemBySlot(slot);
			if (!worn.isEmpty()) {
				page.add(new Counter.Offer(worn.copy(), worn.getHoverName(), Component.translatable("screen.crystalbound.shop.dyer.choose"), Component.empty(), ItemStack.EMPTY, true), who -> {
					Counter.turn(who, next -> colors(next, slot));
					return false;
				});
			}
		}
		return page;
	}

	private static Counter.Page colors(ServerPlayer player, EquipmentSlot slot) {
		Counter.Page page = Counter.Page.of("dyer");
		boolean dyed = player.getItemBySlot(slot).has(DataComponents.DYED_COLOR);
		page.add(new Counter.Offer(new ItemStack(Items.WATER_BUCKET), Component.translatable("screen.crystalbound.shop.dyer.wash"), Component.translatable("screen.crystalbound.shop.dyer.wash.text"), Component.empty(), ItemStack.EMPTY, dyed),
				who -> {
					who.getItemBySlot(slot).remove(DataComponents.DYED_COLOR);
					Counter.turn(who, Shops::dyer);
					return true;
				});
		for (DyeColor color : DyeColor.values()) {
			ItemStack shown = player.getItemBySlot(slot).copy();
			shown.set(DataComponents.DYED_COLOR, new DyedItemColor(color.getTextureDiffuseColor()));
			page.add(new Counter.Offer(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(color.getName() + "_dye"))),
					Component.translatable("color.minecraft." + color.getName()), Component.translatable("screen.crystalbound.shop.dyer.color"), Component.empty(), emeralds(DYE_PRICE), !shown.isEmpty()), who -> {
						ItemStack worn = who.getItemBySlot(slot);
						if (worn.isEmpty()) {
							return false;
						}
						worn.set(DataComponents.DYED_COLOR, new DyedItemColor(color.getTextureDiffuseColor()));
						who.level().playSound(null, who, SoundEvents.DYE_USE, SoundSource.PLAYERS, 1, 1);
						return true;
					});
		}
		return page;
	}

	// ---- only in Thornwall ----
	private static ItemStack arrows(Holder<Potion> potion) {
		ItemStack arrows = PotionContents.createItemStack(Items.TIPPED_ARROW, potion);
		arrows.setCount(8);
		return arrows;
	}

	private static Counter.Page fletcher(ServerPlayer player) {
		Counter.Page page = Counter.Page.of("fletcher");
		sell(page, player, new ItemStack(Items.ARROW, 32), 3, 0);
		sell(page, player, new ItemStack(Items.SPECTRAL_ARROW, 12), 4, 4);
		for (Holder<Potion> potion : List.of(Potions.SLOWNESS, Potions.POISON, Potions.WEAKNESS, Potions.HARMING)) {
			sell(page, player, arrows(potion), 6, 3);
		}
		for (Item good : List.of(CityItems.SNARE_ITEM, CityItems.ALPHA_BAIT, ModItems.byName("alpha_trail"), CityItems.NET)) {
			sell(page, player, new ItemStack(good), good == CityItems.SNARE_ITEM ? 3 : good == CityItems.ALPHA_BAIT ? 8 : good == CityItems.NET ? 4 : 6, good == CityItems.ALPHA_BAIT ? 2 : 5,
					Component.translatable("item.crystalbound." + net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(good).getPath() + ".info"), who -> true);
		}
		return page;
	}

	/** The trapper of a village has a little of it. */
	public static void trapper(Counter.Page page, ServerPlayer player) {
		sell(page, player, new ItemStack(Items.ARROW, 16), 2, 0);
		sell(page, player, new ItemStack(Items.SPECTRAL_ARROW, 8), 4, 2);
		sell(page, player, new ItemStack(CityItems.ALPHA_BAIT), 9, 1, Component.translatable("item.crystalbound.alpha_bait.info"), who -> true);
		sell(page, player, new ItemStack(CityItems.NET), 5, 3, Component.translatable("item.crystalbound.net.info"), who -> true);
		sell(page, player, new ItemStack(CityItems.SNARE_ITEM), 4, 3, Component.translatable("item.crystalbound.snare_trap.info"), who -> true);
	}

	// ---- only in Bellmere ----
	private static boolean knows(ServerPlayer player, String realm) {
		return Progression.get(player).packs().contains(realm);
	}

	private static Counter.Page library(ServerPlayer player) {
		Counter.Page page = Counter.Page.of("library");
		// First what the player brings, then what there is to choose from.
		for (Realms.Realm realm : Realms.ALL) {
			ItemStack scroll = new ItemStack(ModItems.byName(realm.id() + "_scroll"));
			int have = player.getInventory().countItem(scroll.getItem());
			if (have > 0) {
				page.add(new Counter.Offer(emeralds(SCROLL_WORTH), Component.translatable("screen.crystalbound.shop.library.bring", Component.translatable("pack.crystalbound." + realm.id())),
						Component.translatable("screen.crystalbound.shop.library.bring.text"), Component.translatable("screen.crystalbound.guild.have", have), scroll, true), who -> drop(who, emeralds(SCROLL_WORTH)));
			}
		}
		boolean open = bought(player, "library") == 0;
		for (Realms.Realm realm : Realms.ALL) {
			ItemStack scroll = new ItemStack(ModItems.byName(realm.id() + "_scroll"));
			page.add(new Counter.Offer(scroll, Component.translatable("pack.crystalbound." + realm.id()), Component.translatable("screen.crystalbound.shop.library.sell"),
					Component.translatable(knows(player, realm.id()) ? "screen.crystalbound.shop.library.known" : open ? "screen.crystalbound.shop.library.one" : "screen.crystalbound.shop.library.tomorrow"), emeralds(SCROLL_PRICE), open), who -> {
						Guild.note(who, "library", 1);
						return drop(who, scroll);
					});
		}
		return page;
	}

	private record Ware(Item item, int count, int price) {
	}

	/** What turns up on the market, stall by stall. */
	private static List<List<Ware>> wares() {
		return List.of(
				List.of(new Ware(Items.APPLE, 8, 2), new Ware(Items.SWEET_BERRIES, 12, 2), new Ware(Items.MELON_SLICE, 12, 2), new Ware(Items.GLOW_BERRIES, 8, 2), new Ware(Items.CARROT, 12, 2), new Ware(Items.GOLDEN_APPLE, 1, 9),
						new Ware(Items.CHORUS_FRUIT, 4, 6)),
				List.of(new Ware(Items.WHEAT_SEEDS, 16, 1), new Ware(Items.PUMPKIN_SEEDS, 8, 2), new Ware(Items.MELON_SEEDS, 8, 2), new Ware(Items.TORCHFLOWER_SEEDS, 2, 5), new Ware(Items.PITCHER_POD, 2, 5), new Ware(Items.CHERRY_SAPLING, 3, 3),
						new Ware(Items.BAMBOO, 8, 2), new Ware(Items.COCOA_BEANS, 6, 2)),
				List.of(new Ware(Items.AMETHYST_SHARD, 6, 4), new Ware(Items.LAPIS_LAZULI, 10, 3), new Ware(Items.QUARTZ, 10, 4), new Ware(Items.GOLD_INGOT, 4, 5), new Ware(Items.DIAMOND, 1, 12), new Ware(Items.REDSTONE, 12, 3)),
				List.of(new Ware(Items.ARMOR_STAND, 2, 3), new Ware(Items.RED_CARPET, 12, 3), new Ware(Items.PAINTING, 3, 3), new Ware(Items.WHITE_CANDLE, 6, 3), new Ware(Items.FLOWER_POT, 4, 2), new Ware(Items.ITEM_FRAME, 4, 3),
						new Ware(Items.BELL, 1, 14)),
				List.of(new Ware(Items.ENDER_PEARL, 2, 6), new Ware(Items.BLAZE_POWDER, 3, 5), new Ware(Items.GHAST_TEAR, 1, 7), new Ware(Items.GLOWSTONE_DUST, 8, 3), new Ware(Items.NAUTILUS_SHELL, 1, 7), new Ware(Items.SLIME_BALL, 4, 3),
						new Ware(Items.PHANTOM_MEMBRANE, 2, 5)),
				List.of(new Ware(ModItems.byName("hide"), 6, 4), new Ware(ModItems.byName("claw"), 6, 4), new Ware(ModItems.byName("shell"), 6, 4), new Ware(ModItems.byName("feather"), 6, 4), new Ware(ModItems.byName("silk"), 6, 4),
						new Ware(ModItems.byName("bone"), 6, 4), new Ware(ModItems.byName("sap"), 6, 4), new Ware(ModItems.byName("core_dust"), 4, 5)));
	}

	/** Four goods that are the same for everybody on one day. */
	/** Behind the tabs of every stall, always the same. No logs, clay or clear glass: villagers would pay more for what can be made of them. */
	private static final Map<String, List<Item>> BLOCKS = blocks();
	private static final int BLOCKS_FOR_ONE = 16;

	private static Map<String, List<Item>> blocks() {
		Map<String, List<Item>> all = new java.util.LinkedHashMap<>();
		all.put("wood", items("oak_planks spruce_planks birch_planks jungle_planks acacia_planks dark_oak_planks mangrove_planks cherry_planks pale_oak_planks bamboo_planks bamboo_mosaic crimson_planks warped_planks"));
		all.put("stone", items("stone smooth_stone stone_bricks mossy_stone_bricks cracked_stone_bricks chiseled_stone_bricks mossy_cobblestone polished_andesite polished_diorite polished_granite"
				+ " bricks mud_bricks tuff_bricks polished_tuff calcite deepslate_bricks deepslate_tiles polished_deepslate sandstone cut_sandstone smooth_sandstone red_sandstone cut_red_sandstone smooth_red_sandstone"
				+ " prismarine prismarine_bricks dark_prismarine quartz_block smooth_quartz quartz_bricks quartz_pillar nether_bricks red_nether_bricks polished_blackstone polished_blackstone_bricks"
				+ " polished_basalt smooth_basalt end_stone_bricks purpur_block purpur_pillar resin_bricks"));
		all.put("colors", items(dyed("concrete") + " terracotta " + dyed("terracotta")));
		all.put("wool", items(dyed("wool")));
		all.put("glass", items(dyed("stained_glass")));
		return all;
	}

	private static String dyed(String what) {
		return java.util.Arrays.stream(net.minecraft.world.item.DyeColor.values()).map(color -> color.getSerializedName() + "_" + what).collect(java.util.stream.Collectors.joining(" "));
	}

	private static List<Item> items(String names) {
		return java.util.Arrays.stream(names.split(" ")).map(name -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(net.minecraft.resources.Identifier.withDefaultNamespace(name)).orElseThrow()).toList();
	}

	/** @param tab 0 for what there is only today */
	private static Counter.Page stall(ServerPlayer player, CityPerson keeper, int tab) {
		List<String> kinds = List.copyOf(BLOCKS.keySet());
		Counter.Page page = tab == 0 ? stall(player, keeper) : new Counter.Page(Component.translatable("screen.crystalbound.shop.stall"), Component.translatable("screen.crystalbound.shop.stall.blocks"), false);
		if (tab > 0) {
			BLOCKS.get(kinds.get(tab - 1)).forEach(block -> sell(page, player, new ItemStack(block, BLOCKS_FOR_ONE), 1, 0));
		}
		List<Component> names = new ArrayList<>(List.of(Component.translatable("screen.crystalbound.shop.stall.today")));
		List<java.util.function.Function<ServerPlayer, Counter.Page>> pages = new ArrayList<>(List.of(who -> stall(who, keeper, 0)));
		for (int i = 0; i < kinds.size(); i++) {
			int number = i + 1;
			names.add(Component.translatable("screen.crystalbound.shop.stall." + kinds.get(i)));
			pages.add(who -> stall(who, keeper, number));
		}
		return page.tabs(tab, names, pages);
	}

	private static Counter.Page stall(ServerPlayer player, CityPerson keeper) {
		int stall = Math.floorMod(keeper.stall(), STALLS);
		Counter.Page page = Counter.Page.of("stall");
		List<Ware> wares = new ArrayList<>(wares().get(stall));
		Collections.shuffle(wares, new Random(Guild.today(player) * 31 + stall));
		for (Ware ware : wares.subList(0, 4)) {
			sell(page, player, new ItemStack(ware.item, ware.count), ware.price, 3);
		}
		return page;
	}

	/** The notes about all bosses lie in the Hall of Records, for everybody to read. */
	public static void notes(ServerPlayer player, BlockPos lectern) {
		Counter.open(player, Vec3.atCenterOf(lectern), reader -> {
			Counter.Page page = Counter.Page.of("notes");
			for (StoryBoss boss : StoryBoss.values()) {
				if (boss.kind() != null) {
					page.add(new Counter.Offer(new ItemStack(ModItems.byName("boss_notes")), Guild.name(boss), Guild.whereabouts(boss), Component.empty(), ItemStack.EMPTY, true), who -> {
						Counter.leave(who);
						Network.send(who, new Guild.NotesPayload(boss.id()));
						return false;
					});
				}
			}
			return page;
		});
	}

	// ---- the guild ----
	private static Component rank(ServerPlayer player) {
		Standing standing = Standing.of(player);
		return Component.translatable("screen.crystalbound.shop.guild.rank", Component.translatable("rank.crystalbound." + standing.rank().id()), standing.renown(), standing.rank().discount);
	}

	private static Counter.Page tabs(Counter.Page page, int tab) {
		return page.tabs(tab, List.of(Component.translatable("screen.crystalbound.shop.guild.new"), Component.translatable("screen.crystalbound.guild.buy"), Component.translatable("screen.crystalbound.guild.sell"),
				Component.translatable("screen.crystalbound.guild.loot")), List.of(Shops::guild, Shops::supplies, Shops::sales, who -> tabs(MonsterLoot.page(who), 3)));
	}

	/** What only the headquarters have. */
	private static Counter.Page guild(ServerPlayer player) {
		Counter.Page page = tabs(new Counter.Page(Component.translatable("screen.crystalbound.shop.guild"), rank(player), false), 0);
		Object[] goods = {CityItems.WHETSTONE, 6, 2, CityItems.NET, 4, 5, CityItems.TROPHY_STAND_ITEM, 8, 3, CityItems.SIGNAL_FLARE, 3, 5, CityItems.BEAST_LURE, 12, 1, CityItems.CITY_MAP, 5, 1};
		for (int i = 0; i < goods.length; i += 3) {
			Item good = (Item) goods[i];
			int price = (int) goods[i + 1];
			String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(good).getPath();
			sell(page, player, new ItemStack(good), Standing.price(player, price), (int) goods[i + 2], Component.translatable("item.crystalbound." + id + ".info"), who -> {
				Standing.paid(who, price);
				return true;
			});
		}
		return page;
	}

	/** The goods of the lodges. */
	private static Counter.Page supplies(ServerPlayer player) {
		Counter.Page page = tabs(new Counter.Page(Component.translatable("screen.crystalbound.shop.guild"), rank(player), false), 1);
		for (Good good : Good.values()) {
			for (boolean medallions : new boolean[] {false, true}) {
				if (good.price(medallions) == 0) {
					continue;
				}
				ItemStack stack = Guild.goods(player, good, medallions);
				ItemStack icon = new ItemStack(ModItems.byName(good.id()), good.count);
				ItemStack price = medallions ? new ItemStack(ModItems.CULT_MEDALLION, good.price(true)) : emeralds(Standing.price(player, good.price(false)));
				page.add(new Counter.Offer(icon, icon.getHoverName(), Component.translatable("screen.crystalbound.guild." + good.id()), left(player, good.id(), good.limit), price,
						stack != null && (good.limit == 0 || bought(player, good.id()) < good.limit)), who -> {
							Guild.note(who, good.id(), 1);
							if (!medallions) {
								Standing.paid(who, good.price(false));
							}
							return drop(who, stack);
						});
			}
		}
		return page;
	}

	private static Counter.Page sales(ServerPlayer player) {
		Counter.Page page = tabs(new Counter.Page(Component.translatable("screen.crystalbound.shop.guild"), Component.translatable("screen.crystalbound.guild.sell.info", Guild.PILE, Guild.SALES), false), 2);
		for (String material : Quest.MATERIALS) {
			ItemStack pile = new ItemStack(ModItems.byName(material), Guild.PILE);
			page.add(new Counter.Offer(emeralds(1), pile.getHoverName(), Component.translatable("screen.crystalbound.guild.sell.today", bought(player, material), Guild.SALES),
					Component.translatable("screen.crystalbound.guild.have", player.getInventory().countItem(pile.getItem())), pile, bought(player, material) < Guild.SALES), who -> {
						Guild.note(who, material, 1);
						return drop(who, emeralds(1));
					});
		}
		return page;
	}

	private static Counter.Page repair(ServerPlayer player) {
		return repair(Counter.Page.of("repair"), player);
	}

	/** Puts the offer to repair everything on a page. */
	public static Counter.Page repair(Counter.Page page, ServerPlayer player) {
		boolean worn = worn(player).stream().anyMatch(ItemStack::isDamaged);
		int price = Standing.price(player, REPAIR_PRICE);
		return page.add(new Counter.Offer(new ItemStack(Items.ANVIL), Component.translatable("screen.crystalbound.shop.repair.all"),
				Component.translatable(worn ? "screen.crystalbound.shop.repair.all.text" : "screen.crystalbound.shop.repair.whole"), Component.empty(), emeralds(price), worn), who -> {
					worn(who).forEach(stack -> stack.setDamageValue(0));
					Standing.paid(who, REPAIR_PRICE);
					who.level().playSound(null, who, SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.7F, 1);
					return true;
				});
	}

	/** Armor and what is in the hands. */
	private static List<ItemStack> worn(ServerPlayer player) {
		List<ItemStack> worn = new ArrayList<>(List.of(player.getMainHandItem(), player.getOffhandItem()));
		for (EquipmentSlot slot : WORN) {
			worn.add(player.getItemBySlot(slot));
		}
		worn.removeIf(stack -> !stack.isDamageableItem());
		return worn;
	}

	// ---- the gate ----
	private static Counter.Page captain(ServerPlayer player, City city) {
		Crime crime = Crime.of(player, city);
		Component name = Component.translatable("city.crystalbound." + city.id);
		Counter.Page page = new Counter.Page(Component.translatable("screen.crystalbound.shop.captain"), Component.translatable("screen.crystalbound.shop.captain." + (crime == null ? "welcome" : crime.killed() ? "kill" : "hit"), name), false);
		if (crime != null) {
			page.add(new Counter.Offer(new ItemStack(Items.PAPER), Component.translatable("screen.crystalbound.shop.captain.pay"), Component.translatable("screen.crystalbound.shop.captain.pay.text"), Component.empty(), emeralds(crime.fine()), true),
					who -> {
						Crime.settle(who, city);
						return true;
					});
		}
		return page;
	}

	/** For the page of a village shop. */
	public static void add(Counter.Page page, ServerPlayer player, Item item, int count, int price, int limit) {
		sell(page, player, new ItemStack(item, count), price, limit);
	}
}
