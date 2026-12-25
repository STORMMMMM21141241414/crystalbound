package io.github.crystalbound.realm;

import com.google.gson.Gson;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.biome.Biome;

/** The new biomes, each with five companions of its own and what they leave. The list is made by tools/realms.py. */
public final class Realms {
	/**
	 * Blocks of the surface, with {@code pools} some water at the height of the sea. {@code sea} is for the floor of an ocean. A {@code cave} has a
	 * {@code ceiling}, too, and lies under other biomes.
	 */
	public record Ground(String top, String under, String patch, boolean pools, boolean sea, boolean cave, String ceiling) {
	}

	/**
	 * @param parts one of each companion, the last one from the Alpha
	 * @param gear items made of them
	 * @param boss whose sigil is made of the parts, or empty
	 */
	public record Realm(String id, String material, List<String> parts, List<String> gear, String boss, String alpha, Ground ground) {
		public ResourceKey<Biome> biome() {
			return ResourceKey.create(Registries.BIOME, Crystalbound.id(id));
		}

		/** The untouched parts, which the Reinforcing Forge takes for the gear of this biome. */
		public TagKey<Item> pristine() {
			return TagKey.create(Registries.ITEM, Crystalbound.id("pristine/" + id));
		}
	}

	public static final List<Realm> ALL = read();

	private Realms() {
	}

	private static List<Realm> read() {
		try (Reader reader = new InputStreamReader(Realms.class.getResourceAsStream("/crystalbound_realms.json"), StandardCharsets.UTF_8)) {
			return List.of(new Gson().fromJson(reader, Realm[].class));
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	public static Realm byId(String id) {
		return ALL.stream().filter(realm -> realm.id.equals(id)).findFirst().orElse(null);
	}

	/** The biome whose parts the sigil of this boss needs, or null. */
	public static Realm ofBoss(String boss) {
		return ALL.stream().filter(realm -> realm.boss.equals(boss)).findFirst().orElse(null);
	}

	public static void registerItems() {
		for (Realm realm : ALL) {
			ModItems.item(realm.material, Item::new, new Item.Properties());
			for (String part : realm.parts) {
				ModItems.item(part, Item::new, new Item.Properties());
				ModItems.item("pristine_" + part, Item::new, new Item.Properties().rarity(Rarity.RARE));
			}
			ModItems.item(realm.id + "_scroll", properties -> new ScrollItem(properties, realm.id), new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)
					.component(DataComponents.LORE, info("recipe_scroll")));
		}
		ModItems.item("alpha_trail", TrailItem::new, new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON).component(DataComponents.LORE, info("alpha_trail")));
	}

	private static ItemLore info(String item) {
		return new ItemLore(List.of(Component.translatable("item.crystalbound." + item + ".info").withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false))));
	}
}
