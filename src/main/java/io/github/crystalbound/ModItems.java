package io.github.crystalbound;

import com.google.gson.Gson;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.SigilItem;
import io.github.crystalbound.story.KeystoneItem;
import io.github.crystalbound.story.end.HeartItem;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.core.BossBook;
import io.github.crystalbound.core.BossTrophy;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.WeaponKind;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.forge.Fitting;
import io.github.crystalbound.gear.Gear;
import io.github.crystalbound.pack.Backpack;
import io.github.crystalbound.pack.BackpackItem;
import io.github.crystalbound.realm.Realms;
import io.github.crystalbound.skill.BogCoreItem;
import io.github.crystalbound.trophy.Trophies;
import io.github.crystalbound.worldgen.RareBiome;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;

public final class ModItems {
	private static final List<Item> ALL = new ArrayList<>();

	private static final Map<Element, Item> ESSENCES = new EnumMap<>(Element.class);
	private static final Map<Element, Item> STAFFS = new EnumMap<>(Element.class);
	public static final Item MEMORY_SHARD;
	public static final Item CROWN_FRAGMENT;
	public static final TagKey<Item> ESSENCE_TAG = TagKey.create(Registries.ITEM, Crystalbound.id("essences"));
	/** What the last steps at the Reinforcing Forge take. */
	public static final TagKey<Item> RARE_PARTS_TAG = TagKey.create(Registries.ITEM, Crystalbound.id("rare_parts"));

	static {
		for (Element element : Element.values()) {
			if (element != Element.NEUTRAL) {
				ESSENCES.put(element, item(element.id() + "_essence", Item::new, new Item.Properties()));
			}
		}
		for (String material : List.of("hide", "claw", "shell", "feather", "silk", "bone", "sap", "core_dust")) {
			item(material, Item::new, new Item.Properties());
		}
		for (Element element : Element.values()) {
			if (element != Element.NEUTRAL) {
				ModComponents.Weapon staff = new ModComponents.Weapon(WeaponKind.STAFF, 8, element);
				STAFFS.put(element, item(element.id() + "_staff", Item::new, new Item.Properties().durability(300).repairable(essence(element))
						.component(ModComponents.WEAPON, staff).attributes(ModComponents.attributes(staff))));
			}
		}
		for (BossTrophy trophy : BossTrophy.values()) {
			Item.Properties core = new Item.Properties().rarity(Rarity.EPIC).stacksTo(16).component(DataComponents.LORE, info(trophy.core));
			item(trophy.core, trophy == BossTrophy.GULGRATH ? BogCoreItem::new : Item::new, core);
			item(trophy.material, Item::new, new Item.Properties().rarity(Rarity.RARE));
		}
		for (Fitting fitting : Fitting.values()) {
			item(fitting.item(), Item::new, new Item.Properties().stacksTo(16).component(DataComponents.LORE, info(fitting.item())));
		}
		item("reinforcing_forge", p -> new BlockItem(ModBlocks.REINFORCING_FORGE, p), new Item.Properties().useBlockDescriptionPrefix());
		item("saint_halo", p -> new BlockItem(ModBlocks.SAINT_HALO, p), new Item.Properties().useBlockDescriptionPrefix().rarity(Rarity.EPIC).fireResistant().component(DataComponents.LORE, info("saint_halo")));
		item("quest_board", p -> new BlockItem(ModBlocks.QUEST_BOARD, p), new Item.Properties().useBlockDescriptionPrefix());
		CROWN_FRAGMENT = item("crown_fragment", Item::new, new Item.Properties().rarity(Rarity.EPIC).stacksTo(16).component(DataComponents.LORE, info("crown_fragment")));
		MEMORY_SHARD = item("memory_shard", Item::new, new Item.Properties().rarity(Rarity.UNCOMMON));
	}

	/** Every boss leaves one for everybody who fought it. */
	public static final Item RECIPE_TOME = book(BossBook.RECIPE, Rarity.RARE);
	/** Rare, see {@link BossBook#chance}. */
	public static final Item STAT_TOME = book(BossBook.STAT, Rarity.EPIC);
	public static final Item SKILL_TOME = book(BossBook.SKILL, Rarity.EPIC);
	/** Leads to the last temple. */
	public static final Item UNKNOWN_COMPASS = item("unknown_compass", Item::new, new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC).component(DataComponents.LORE, info("unknown_compass")));
	/** Lies in the End after the last fight. It begins the cycle again. */
	public static final Item CULT_MEDALLION = item("cult_medallion", Item::new, new Item.Properties().rarity(Rarity.UNCOMMON).component(DataComponents.LORE, info("cult_medallion")));
	public static final Item HEART = item("heart_of_the_herald", HeartItem::new, new Item.Properties().stacksTo(1).fireResistant().rarity(Rarity.EPIC).component(DataComponents.LORE, info("heart_of_the_herald")));
	public static final Item SUN_SIGIL = item("sun_sigil", p -> new SigilItem(p, BossKind.SOLARETH, RareBiome.ELDER_GROVE), new Item.Properties().stacksTo(16));
	public static final Item STORM_SIGIL = item("storm_sigil", p -> new SigilItem(p, BossKind.NOCTYRR, RareBiome.STORM_REEF), new Item.Properties().stacksTo(16));
	public static final Item BOG_SIGIL = item("bog_sigil", p -> new SigilItem(p, BossKind.GULGRATH, RareBiome.MIST_MARSH), new Item.Properties().stacksTo(16));

	static {
		item("canyon_sigil", p -> new SigilItem(p, BossKind.VESPERGONG, RareBiome.ECHO_CANYON), new Item.Properties().stacksTo(16));
		item("ash_sigil", p -> new SigilItem(p, BossKind.CINDRAK, RareBiome.ASH_BASIN), new Item.Properties().stacksTo(16));
		item("spore_sigil", p -> new SigilItem(p, BossKind.MYCELIA, RareBiome.GLOWSHROOM_HOLLOW), new Item.Properties().stacksTo(16));
		item("crystal_sigil", p -> new SigilItem(p, BossKind.PRISMARA, RareBiome.CRYSTAL_FOREST), new Item.Properties().stacksTo(16));
		item("titan_sigil", p -> new SigilItem(p, BossKind.OSSURON, RareBiome.TITAN_BONEYARD), new Item.Properties().stacksTo(16));
		item("abyss_sigil", p -> new SigilItem(p, BossKind.KARKATHEL, RareBiome.SUNKEN_KINGDOM), new Item.Properties().stacksTo(16));
		item("glacier_sigil", p -> new SigilItem(p, BossKind.HRIMGARD, RareBiome.GLACIER_CROWN), new Item.Properties().stacksTo(16));
		item("void_sigil", p -> new SigilItem(p, BossKind.NIHILEX, RareBiome.VOID_RIFT), new Item.Properties().stacksTo(16));
		for (StoryBoss boss : StoryBoss.values()) {
			item(boss.keystone(), p -> new KeystoneItem(p, boss), new Item.Properties().stacksTo(16).fireResistant().rarity(Rarity.EPIC).component(DataComponents.LORE, info("keystone")));
		}
	}

	private ModItems() {
	}

	private static ItemLore info(String item) {
		return new ItemLore(List.of(Component.translatable("item.crystalbound." + item + ".info").withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false))));
	}

	/** An item of this mod. */
	public static Item byName(String name) {
		return BuiltInRegistries.ITEM.getValue(Crystalbound.id(name));
	}

	/** Of any element but neutral. */
	public static Item essence(Element element) {
		return ESSENCES.get(element);
	}

	/** Of any element but neutral. */
	public static Item staff(Element element) {
		return STAFFS.get(element);
	}

	private record Dish(String species, boolean drink, int nutrition, List<Effect> effects) {
		private record Effect(String id, int seconds, int level) {
		}

		/** See tools/loot.py. */
		static Dish[] read() {
			try (Reader reader = new InputStreamReader(ModItems.class.getResourceAsStream("/crystalbound_dishes.json"), StandardCharsets.UTF_8)) {
				return new Gson().fromJson(reader, Dish[].class);
			} catch (IOException e) {
				throw new UncheckedIOException(e);
			}
		}

		void register() {
			List<MobEffectInstance> given = effects.stream().map(e -> new MobEffectInstance(
					BuiltInRegistries.MOB_EFFECT.get(Identifier.parse(e.id())).orElseThrow(), e.seconds() * 20, e.level() - 1)).toList();
			Consumable.Builder eating = drink ? Consumables.defaultDrink() : Consumables.defaultFood();
			Item.Properties properties = new Item.Properties().stacksTo(16)
					.food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(0.6F).alwaysEdible().build(),
							eating.onConsume(new ApplyStatusEffectsConsumeEffect(given)).build())
					.component(DataComponents.LORE, new ItemLore(given.stream().map(ModItems::describe).toList()));
			item("dish_" + species, Item::new, drink ? properties.usingConvertsTo(Items.GLASS_BOTTLE) : properties);
		}
	}

	private static Component describe(MobEffectInstance effect) {
		int seconds = effect.getDuration() / 20;
		Component name = Component.translatable(effect.getDescriptionId());
		return Component.translatable("item.crystalbound.dish.effect", effect.getAmplifier() > 0
						? Component.translatable("potion.withAmplifier", name, Component.translatable("potion.potency." + effect.getAmplifier())) : name,
				String.format("%d:%02d", seconds / 60, seconds % 60)).withStyle(style -> style.withColor(ChatFormatting.BLUE).withItalic(false));
	}

	public static Item item(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Crystalbound.id(name));
		Item item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
		ALL.add(item);
		return item;
	}

	/** What calls this boss. */
	public static java.util.List<SigilItem> sigils() {
		return ALL.stream().filter(SigilItem.class::isInstance).map(SigilItem.class::cast).toList();
	}

	public static Item sigil(BossKind kind) {
		return ALL.stream().filter(item -> item instanceof SigilItem sigil && sigil.kind == kind).findFirst().orElseThrow();
	}

	static void register() {
		for (Backpack kind : Backpack.values()) {
			item(kind.id(), p -> new BackpackItem(kind, p), new Item.Properties());
		}
		Realms.registerItems();
		Gear.register();
		Trophies.registerItems();
		for (Dish dish : Dish.read()) {
			dish.register();
		}
		for (EntityType<PalEntity> type : ModEntities.PALS) {
			item(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath() + "_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(type));
		}
		for (var type : List.of(ModEntities.CULTIST, ModEntities.CULT_ARCHER, ModEntities.CULT_BRUTE)) {
			item(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath() + "_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(type));
		}
		for (BossKind kind : BossKind.values()) {
			item(kind.id() + "_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(ModEntities.boss(kind)));
		}
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Crystalbound.id("main"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.crystalbound")).icon(() -> new ItemStack(MEMORY_SHARD))
				.displayItems((params, output) -> ALL.forEach(output::accept)).build());
	}

	private static Item book(BossBook book, Rarity rarity) {
		return item(book.id, p -> new PointBook(book, p), new Item.Properties().stacksTo(16).rarity(rarity).fireResistant()
				.component(DataComponents.LORE, new ItemLore(List.of(Component.translatable("item.crystalbound." + book.id + ".info", book.points).withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false))))));
	}

	public static Item of(BossBook book) {
		return byName(book.id);
	}
}
