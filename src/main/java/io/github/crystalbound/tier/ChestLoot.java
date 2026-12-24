package io.github.crystalbound.tier;

import com.google.gson.JsonParser;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.PlaceLevel;
import io.github.crystalbound.Progression;
import io.github.crystalbound.core.BossTrophy;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.PlayerStat;
import io.github.crystalbound.gear.Gear;
import io.github.crystalbound.realm.Realms;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

/** What lies in a chest. The danger of the place decides, not the kind of structure. Every chest has one slot for gear, a recipe or a Legendary part. */
public final class ChestLoot {
	/** Chances in percent for the one good slot, up to this level of danger. */
	public enum Danger {
		LOW(10, 88, 12, 0, 0), MIDDLE(25, 65, 30, 5, 0), HIGH(40, 40, 42, 17, 1), HIGHEST(Integer.MAX_VALUE, 20, 45, 32, 3);

		private final int upTo;
		private final double[] chances;

		Danger(int upTo, double... chances) {
			this.upTo = upTo;
			this.chances = chances;
		}

		public static Danger of(int level) {
			for (Danger danger : values()) {
				if (level <= danger.upTo) {
					return danger;
				}
			}
			return HIGHEST;
		}

		/** Luck takes from Common and gives to Rare. Epic things and Legendary parts stay as rare as they are. */
		public double chance(Tier tier, double luck) {
			double more = Math.min(chances[0], chances[1] * Math.max(0, luck));
			return chances[tier.ordinal()] + (tier == Tier.COMMON ? -more : tier == Tier.RARE ? more : 0);
		}
	}

	/** Every place in the Nether counts as at least this dangerous. */
	private static final int NETHER = 41;
	/** Gear may come from biomes a little more dangerous than the place. */
	private static final int ABOVE = 6;
	/** And from these many levels below the best that is allowed. */
	private static final int BELOW = 14;
	private static final Map<String, Integer> LEVELS = levels();
	/** What a table within another table has added already, so that the outer one does not add it again. */
	private static final Map<LootContext, Set<ItemStack>> ADDED = new WeakHashMap<>();

	private ChestLoot() {
	}

	/** The highest level of each biome. */
	private static Map<String, Integer> levels() {
		try (Reader reader = new InputStreamReader(ChestLoot.class.getResourceAsStream("/data/crystalbound/biome_danger/rare.json"), StandardCharsets.UTF_8)) {
			Map<String, Integer> levels = new HashMap<>();
			JsonParser.parseReader(reader).getAsJsonObject().entrySet().forEach(e -> levels.put(Identifier.parse(e.getKey()).getPath(), e.getValue().getAsInt()));
			return levels;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	static void register() {
		LootTableEvents.MODIFY_DROPS.register((table, context, drops) -> table.unwrapKey().ifPresent(key -> {
			Identifier id = key.identifier();
			// These bring food, essence and emeralds of their own.
			boolean own = id.getNamespace().equals(Crystalbound.MOD_ID) && (id.getPath().startsWith("chests/camp_") || id.getPath().startsWith("chests/nether_"));
			// The chest at the start only holds tools of wood and stone.
			if (own || id.getNamespace().equals("minecraft") && id.getPath().startsWith("chests/") && !id.getPath().equals("chests/spawn_bonus_chest")) {
				replace(context, drops, own);
			}
		}));
	}

	private static void replace(LootContext context, List<ItemStack> drops, boolean own) {
		Set<ItemStack> added = ADDED.computeIfAbsent(context, c -> Collections.newSetFromMap(new IdentityHashMap<>()));
		drops.removeIf(stack -> added.contains(stack) || forbidden(stack));
		added.clear();
		int danger = danger(context.getLevel(), context.hasParameter(LootContextParams.ORIGIN) ? BlockPos.containing(context.getParameter(LootContextParams.ORIGIN)) : null);
		double luck = context.getOptionalParameter(LootContextParams.THIS_ENTITY) instanceof ServerPlayer player ? luck(player) : 0;
		List<ItemStack> more = new ArrayList<>();
		more.add(slot(danger, luck, context.getRandom()));
		if (!own) {
			more.add(essence(danger, context.getRandom()));
			more.add(part(danger, context.getRandom()));
		}
		added.addAll(more);
		drops.addAll(more);
	}

	/** Gear that skips the recipes of the mod, and everything enchanted. */
	private static boolean forbidden(ItemStack stack) {
		String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		boolean precious = (name.startsWith("diamond_") || name.startsWith("netherite_")) && (stack.isDamageableItem() || name.endsWith("_armor"));
		return precious || stack.isEnchanted() || stack.is(Items.ENCHANTED_BOOK) || Tiers.isGear(stack);
	}

	public static int danger(ServerLevel level, BlockPos pos) {
		int place = pos == null ? 1 : PlaceLevel.at(level, pos);
		return level.dimension() == Level.NETHER ? Math.max(NETHER, place) : place;
	}

	public static double luck(ServerPlayer player) {
		return Progression.get(player).bonus(PlayerStat.LOOT_LUCK);
	}

	public static Tier tier(int danger, double luck, RandomSource random) {
		Danger group = Danger.of(danger);
		double roll = random.nextDouble() * 100;
		for (Tier tier : List.of(Tier.LEGENDARY, Tier.EPIC, Tier.RARE)) {
			roll -= group.chance(tier, luck);
			if (roll < 0) {
				return tier;
			}
		}
		return Tier.COMMON;
	}

	/** The tier a thing from the good slot counts as. */
	public static Tier tierOf(ItemStack stack) {
		String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
		if (name.endsWith("_scroll") && LEVELS.containsKey(name.substring(0, name.length() - 7))) {
			return ofLevel(LEVELS.get(name.substring(0, name.length() - 7)));
		}
		return Tiers.isGear(stack) ? Tier.of(stack) : Tier.LEGENDARY;
	}

	/** Gear of biomes gets its tier in the same way. */
	private static Tier ofLevel(int level) {
		return level <= 16 ? Tier.COMMON : level <= 30 ? Tier.RARE : Tier.EPIC;
	}

	/** The one slot for gear, a recipe or a part of something Legendary. */
	public static ItemStack slot(int danger, double luck, RandomSource random) {
		return of(tier(danger, luck, random), danger, random);
	}

	/** Something for the good slot in a tier that is certain. */
	public static ItemStack of(Tier tier, int danger, RandomSource random) {
		if (tier == Tier.LEGENDARY) {
			// Never the finished thing, otherwise nobody would need the bosses.
			List<BossTrophy> bosses = List.of(BossTrophy.KARKATHEL, BossTrophy.HRIMGARD, BossTrophy.NIHILEX, BossTrophy.SOLARETH, BossTrophy.NOCTYRR);
			return random.nextInt(3) > 0 ? new ItemStack(ModItems.CROWN_FRAGMENT) : new ItemStack(ModItems.byName(bosses.get(random.nextInt(bosses.size())).material), 2);
		}
		if (random.nextInt(4) == 0) {
			List<Realms.Realm> recipes = Realms.ALL.stream().filter(realm -> level(realm) <= danger + ABOVE && ofLevel(level(realm)) == tier).toList();
			if (!recipes.isEmpty()) {
				return new ItemStack(ModItems.byName(recipes.get(random.nextInt(recipes.size())).id() + "_scroll"));
			}
		}
		// Weaker gear in a better quality rather than something too strong for the place.
		List<Realms.Realm> realms = Realms.ALL.stream().filter(realm -> level(realm) <= Math.max(danger, 1) + ABOVE && ofLevel(level(realm)).compareTo(tier) <= 0).toList();
		int best = realms.stream().mapToInt(ChestLoot::level).max().orElseThrow();
		List<Item> gear = Gear.origins().entrySet().stream().filter(e -> e.getValue().realm() != null && realms.stream()
				.anyMatch(realm -> realm.id().equals(e.getValue().realm()) && level(realm) > best - BELOW)).map(Map.Entry::getKey)
				.sorted(Comparator.comparing(item -> BuiltInRegistries.ITEM.getKey(item).toString())).toList();
		ItemStack stack = new ItemStack(gear.get(random.nextInt(gear.size())));
		if (Tier.of(stack) != tier) {
			Tiers.set(stack, tier);
		}
		return stack;
	}

	private static int level(Realms.Realm realm) {
		return LEVELS.getOrDefault(realm.id(), 50);
	}

	private static ItemStack essence(int danger, RandomSource random) {
		return new ItemStack(ModItems.essence(Element.values()[random.nextInt(Element.NEUTRAL.ordinal())]), 2 + danger / 10 + random.nextInt(3));
	}

	/** Of a creature from a biome about as dangerous as this place, now and then an untouched one. */
	private static ItemStack part(int danger, RandomSource random) {
		List<Realms.Realm> near = Realms.ALL.stream().sorted(Comparator.comparingInt(realm -> Math.abs(level(realm) - danger - 2))).limit(6).toList();
		List<String> parts = near.get(random.nextInt(near.size())).parts();
		String part = parts.get(random.nextInt(parts.size()));
		return random.nextInt(100) < 8 + danger / 3 ? new ItemStack(ModItems.byName("pristine_" + part)) : new ItemStack(ModItems.byName(part), 1 + random.nextInt(3));
	}

	/** An untouched part of a creature from a biome about as dangerous as this place. */
	public static ItemStack pristine(int danger, RandomSource random) {
		List<Realms.Realm> near = Realms.ALL.stream().sorted(Comparator.comparingInt(realm -> Math.abs(level(realm) - danger - 2))).limit(6).toList();
		List<String> parts = near.get(random.nextInt(near.size())).parts();
		return new ItemStack(ModItems.byName("pristine_" + parts.get(random.nextInt(parts.size()))));
	}

	/** Everything for a whole chest: the good slot first, then essence, parts, food and emeralds. */
	public static List<ItemStack> chest(int danger, double luck, RandomSource random) {
		List<ItemStack> loot = new ArrayList<>();
		loot.add(slot(danger, luck, random));
		loot.add(essence(danger, random));
		loot.add(part(danger, random));
		loot.add(part(danger, random));
		if (random.nextBoolean()) {
			loot.add(essence(danger, random));
		}
		List<Item> food = danger > 25 ? List.of(Items.GOLDEN_CARROT, Items.COOKED_BEEF, Items.PUMPKIN_PIE) : List.of(Items.BREAD, Items.COOKED_BEEF, Items.APPLE, Items.BAKED_POTATO);
		loot.add(new ItemStack(food.get(random.nextInt(food.size())), 2 + random.nextInt(4)));
		loot.add(new ItemStack(Items.EMERALD, 2 + danger / 6 + random.nextInt(4)));
		return loot;
	}
}
