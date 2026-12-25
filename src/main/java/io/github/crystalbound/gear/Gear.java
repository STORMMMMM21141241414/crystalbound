package io.github.crystalbound.gear;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModComponents;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.ShieldKind;
import io.github.crystalbound.core.WeaponKind;
import io.github.crystalbound.realm.Realms;
import io.github.crystalbound.tier.Tier;
import io.github.crystalbound.tier.Tiers;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;

/** Sets, weapons and accessories out of what companions and bosses leave. The list is made by tools/gear.py, what they do is in {@link GearEffects}. */
public final class Gear {
	private record ArmorSet(String id, int level, String material, String boss, String realm, Tier tier) {
	}

	private record Arms(String id, String kind, int level, String element, String material, String boss, String realm, Tier tier) {
	}

	private record Accessory(String id, String boss, String realm, Tier tier) {
	}

	private record Shield(String id, String kind, int level, String material, String boss, String realm, Tier tier) {
	}

	private record Everything(List<ArmorSet> sets, List<Arms> weapons, List<Accessory> accessories, List<Shield> shields) {
	}

	private static final List<ArmorType> PARTS = List.of(ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS);
	private static final Map<Item, String> SETS = new HashMap<>();

	/** Where a piece comes from: a biome or a boss, the other one is null. */
	public record Origin(String realm, String boss, Tier tier) {
	}

	private static final Map<Item, Origin> ORIGINS = new LinkedHashMap<>();

	/** What the last steps at the Reinforcing Forge need, for everything that needs something special. */
	private static final Map<Item, Predicate<ItemStack>> RARE_PARTS = new HashMap<>();

	private Gear() {
	}

	private static Everything read() {
		try (Reader reader = new InputStreamReader(Gear.class.getResourceAsStream("/crystalbound_gear.json"), StandardCharsets.UTF_8)) {
			return new GsonBuilder().registerTypeAdapter(Tier.class, (JsonDeserializer<Tier>) (json, type, context) -> Tier.parse(json.getAsString())).create().fromJson(reader, Everything.class);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	public static void register() {
		Everything all = read();
		for (Arms arms : all.weapons) {
			ModComponents.Weapon weapon = new ModComponents.Weapon(WeaponKind.parse(arms.kind), arms.level, Element.parse(arms.element));
			Item.Properties properties = properties(arms.tier).durability(250 + 40 * arms.level).repairable(ModItems.byName(arms.material))
					.component(ModComponents.WEAPON, weapon).component(DataComponents.LORE, lore(info("item.crystalbound." + arms.id + ".info")));
			if (weapon.kind() != WeaponKind.BOW) {
				properties.attributes(ModComponents.attributes(weapon, arms.tier.bonus));
			}
			if (weapon.kind() == WeaponKind.SPEAR) {
				properties.component(DataComponents.ATTACK_RANGE, ModComponents.SPEAR_RANGE);
			}
			Function<Item.Properties, Item> factory = weapon.kind() == WeaponKind.BOW ? BowItem::new : Item::new;
			remember(ModItems.item(arms.id, factory, properties), arms.material, arms.realm, arms.boss, arms.tier);
		}
		for (ArmorSet set : all.sets) {
			for (ArmorType part : PARTS) {
				Item item = ModItems.item(set.id + "_" + part.getName(), Item::new, properties(set.tier)
						.durability(part.getDurability(Math.round(12 + 0.6F * set.level))).repairable(ModItems.byName(set.material))
						.attributes(attributes(part, set.level, set.tier.bonus))
						.component(DataComponents.EQUIPPABLE, Equippable.builder(part.getSlot()).setEquipSound(SoundEvents.ARMOR_EQUIP_DIAMOND)
								.setAsset(ResourceKey.create(EquipmentAssets.ROOT_ID, Crystalbound.id(set.id))).build())
						.component(DataComponents.LORE, lore(Component.translatable("set.crystalbound." + set.id).withStyle(style -> style.withColor(ChatFormatting.GOLD).withItalic(false)),
								info("set.crystalbound." + set.id + ".info"))));
				SETS.put(item, set.id);
				remember(item, set.material, set.realm, set.boss, set.tier);
			}
		}
		for (Shield shield : all.shields) {
			ShieldKind kind = ShieldKind.parse(shield.kind);
			Component name = Component.translatable("shield.crystalbound." + kind.id()).withStyle(style -> style.withColor(ChatFormatting.GOLD).withItalic(false));
			Component effect = info("item.crystalbound." + shield.id + ".info");
			Item item = ModItems.item(shield.id, ShieldItem::new, properties(shield.tier).durability(300 + 30 * shield.level).repairable(ModItems.byName(shield.material))
					.equippableUnswappable(EquipmentSlot.OFFHAND).component(ModComponents.SHIELD, kind)
					.component(DataComponents.USE_EFFECTS, ModComponents.slowdown(kind)).component(DataComponents.BLOCKS_ATTACKS, ModComponents.blocking(kind))
					.component(DataComponents.BREAK_SOUND, SoundEvents.SHIELD_BREAK)
					.component(DataComponents.LORE, kind == ShieldKind.BUCKLER ? lore(name, info("shield.crystalbound.buckler.info"), effect) : lore(name, effect)));
			remember(item, shield.material, shield.realm, shield.boss, shield.tier);
		}
		for (Accessory accessory : all.accessories) {
			origin(ModItems.item(accessory.id, AccessoryItem::new, properties(accessory.tier).stacksTo(1)
					.component(DataComponents.LORE, lore(info("item.crystalbound." + accessory.id + ".info")))), accessory.realm, accessory.boss, accessory.tier);
		}
	}

	/** Gear of a biome needs an untouched part from there, that of a boss its material. */
	private static void remember(Item item, String material, String realm, String boss, Tier tier) {
		origin(item, realm, boss, tier);
		if (realm == null) {
			Item wanted = ModItems.byName(material);
			RARE_PARTS.put(item, stack -> stack.is(wanted));
		} else {
			TagKey<Item> wanted = Realms.byId(realm).pristine();
			RARE_PARTS.put(item, stack -> stack.is(wanted));
		}
	}

	/** Whether this part can take the item to +6 and further. */
	public static boolean fits(ItemStack part, ItemStack item) {
		return RARE_PARTS.getOrDefault(item.getItem(), stack -> stack.is(ModItems.RARE_PARTS_TAG)).test(part);
	}

	/** Whether any rare part does for this item. */
	public static boolean anyPart(ItemStack item) {
		return !RARE_PARTS.containsKey(item.getItem());
	}

	private static Item.Properties properties(Tier tier) {
		return new Item.Properties().component(Tiers.TIER, tier);
	}

	private static void origin(Item item, String realm, String boss, Tier tier) {
		ORIGINS.put(item, new Origin(realm, boss, tier));
	}

	/** Null for everything that is not listed here. */
	public static Origin origin(Item item) {
		return ORIGINS.get(item);
	}

	public static Map<Item, Origin> origins() {
		return Collections.unmodifiableMap(ORIGINS);
	}

	private static Component info(String key) {
		return Component.translatable(key).withStyle(style -> style.withColor(ChatFormatting.GRAY).withItalic(false));
	}

	private static ItemLore lore(Component... lines) {
		return new ItemLore(List.of(lines));
	}

	private static ItemAttributeModifiers attributes(ArmorType part, int level, double bonus) {
		double share = switch (part) {
			case CHESTPLATE -> 0.4;
			case LEGGINGS -> 0.3;
			default -> 0.15;
		};
		Identifier id = Identifier.withDefaultNamespace("armor." + part.getName());
		EquipmentSlotGroup slot = EquipmentSlotGroup.bySlot(part.getSlot());
		return ItemAttributeModifiers.builder()
				.add(Attributes.ARMOR, new AttributeModifier(id, round(CombatMath.armor(level) * share * (1 + bonus)), AttributeModifier.Operation.ADD_VALUE), slot)
				.add(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, round(CombatMath.toughness(level) / 4 * (1 + bonus)), AttributeModifier.Operation.ADD_VALUE), slot).build();
	}

	private static double round(double value) {
		return Math.round(value * 10) / 10.0;
	}

	/** The set of which this wears all four parts, or an empty text. */
	public static String fullSet(LivingEntity wearer) {
		String result = null;
		for (ArmorType part : PARTS) {
			String set = SETS.get(wearer.getItemBySlot(part.getSlot()).getItem());
			if (set == null || result != null && !result.equals(set)) {
				return "";
			}
			result = set;
		}
		return result;
	}

	public static boolean is(ItemStack stack, String id) {
		return stack != null && !stack.isEmpty() && stack.is(ModItems.byName(id));
	}
}
