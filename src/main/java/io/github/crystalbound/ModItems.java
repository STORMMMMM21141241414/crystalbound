package io.github.crystalbound;

import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.SigilItem;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.item.CaptureCrystalItem;
import io.github.crystalbound.item.NetTrapItem;
import io.github.crystalbound.worldgen.RareBiome;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

public final class ModItems {
	/** Set on a crystal that holds a companion. */
	public static final DataComponentType<PalData> STORED_PAL = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE,
			Crystalbound.id("stored_pal"), DataComponentType.<PalData>builder().persistent(PalData.CODEC)
					.networkSynchronized(ByteBufCodecs.fromCodec(PalData.CODEC)).build());

	private static final List<Item> ALL = new ArrayList<>();

	public static final Item CATCH_CRYSTAL = item("catch_crystal", p -> new CaptureCrystalItem(p, 0), new Item.Properties());
	public static final Item IRON_CRYSTAL = item("iron_crystal", p -> new CaptureCrystalItem(p, 0.15), new Item.Properties());
	public static final Item BAIT = item("bait", Item::new, new Item.Properties());
	public static final Item NET_TRAP = item("net_trap", NetTrapItem::new, new Item.Properties().stacksTo(16));

	public static final Item SUN_SIGIL = item("sun_sigil", p -> new SigilItem(p, BossKind.SOLARETH, RareBiome.ELDER_GROVE), new Item.Properties().stacksTo(16));
	public static final Item STORM_SIGIL = item("storm_sigil", p -> new SigilItem(p, BossKind.NOCTYRR, RareBiome.STORM_REEF), new Item.Properties().stacksTo(16));
	public static final Item BOG_SIGIL = item("bog_sigil", p -> new SigilItem(p, BossKind.GULGRATH, RareBiome.MIST_MARSH), new Item.Properties().stacksTo(16));

	private ModItems() {
	}

	private static Item item(String name, Function<Item.Properties, Item> factory, Item.Properties properties) {
		ResourceKey<Item> key = ResourceKey.create(Registries.ITEM, Crystalbound.id(name));
		Item item = Registry.register(BuiltInRegistries.ITEM, key, factory.apply(properties.setId(key)));
		ALL.add(item);
		return item;
	}

	/** What calls this boss. */
	public static Item sigil(BossKind kind) {
		return ALL.stream().filter(item -> item instanceof SigilItem sigil && sigil.kind == kind).findFirst().orElseThrow();
	}

	static void register() {
		for (EntityType<PalEntity> type : ModEntities.PALS) {
			item(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath() + "_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(type));
		}
		for (BossKind kind : BossKind.values()) {
			item(kind.id() + "_spawn_egg", SpawnEggItem::new, new Item.Properties().spawnEgg(ModEntities.boss(kind)));
		}
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, Crystalbound.id("main"), FabricCreativeModeTab.builder()
				.title(Component.translatable("itemGroup.crystalbound")).icon(() -> new ItemStack(CATCH_CRYSTAL))
				.displayItems((params, output) -> ALL.forEach(output::accept)).build());
	}
}
