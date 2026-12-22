package io.github.crystalbound;

import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossEffect;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.DragonBoss;
import io.github.crystalbound.boss.DragonKind;
import io.github.crystalbound.boss.GulgrathBoss;
import io.github.crystalbound.entity.Habitat;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.entity.ThrownCatchItem;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.levelgen.Heightmap;

/** Entity types must exist before data packs load, so the list of species is part of the jar (see tools/pals.py). */
public final class ModEntities {
	private static final List<EntityType<PalEntity>> TYPES = new ArrayList<>();
	public static final List<EntityType<PalEntity>> PALS = Collections.unmodifiableList(TYPES);

	static {
		for (Entry entry : readEntries()) {
			TYPES.add(pal(entry));
		}
	}

	public static final EntityType<PalEntity> EMBERNEWT = byName("embernewt");
	public static final EntityType<PalEntity> MOSSBUCK = byName("mossbuck");
	public static final EntityType<PalEntity> SPARKWEASEL = byName("sparkweasel");

	public static final EntityType<ThrownCatchItem> THROWN_CATCH_ITEM = register("thrown_catch_item",
			EntityType.Builder.<ThrownCatchItem>of(ThrownCatchItem::new, MobCategory.MISC)
					.noLootTable().sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10));

	private static final Map<BossKind, EntityType<? extends Boss>> BOSSES = new EnumMap<>(BossKind.class);
	public static final EntityType<DragonBoss> SOLARETH = dragon(DragonKind.SOLARETH, 5, 9);
	public static final EntityType<DragonBoss> NOCTYRR = dragon(DragonKind.NOCTYRR, 5, 11);
	public static final EntityType<GulgrathBoss> GULGRATH = boss(BossKind.GULGRATH, GulgrathBoss::new, 5.5F, 4.4F);
	public static final EntityType<BossEffect> BOSS_EFFECT = register("boss_effect",
			EntityType.Builder.<BossEffect>of(BossEffect::new, MobCategory.MISC).noLootTable().noSave().sized(1, 1).clientTrackingRange(16).updateInterval(20));

	private record Entry(String id, float width, float height, String habitat, @SerializedName("fire_immune") boolean fireImmune) {
	}

	private ModEntities() {
	}

	private static Entry[] readEntries() {
		try (Reader reader = new InputStreamReader(ModEntities.class.getResourceAsStream("/crystalbound_pals.json"), StandardCharsets.UTF_8)) {
			return new Gson().fromJson(reader, Entry[].class);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static EntityType<PalEntity> pal(Entry entry) {
		Habitat habitat = Habitat.valueOf(entry.habitat().toUpperCase(Locale.ROOT));
		EntityType.Builder<PalEntity> builder = EntityType.Builder.<PalEntity>of((type, level) -> new PalEntity(type, level, habitat), habitat.category)
				.noLootTable().sized(entry.width(), entry.height()).clientTrackingRange(10);
		EntityType<PalEntity> type = register(entry.id(), entry.fireImmune() ? builder.fireImmune() : builder);
		FabricDefaultAttributeRegistry.register(type, PalEntity.createAttributes());
		boolean water = habitat == Habitat.WATER;
		SpawnPlacements.register(type, water ? SpawnPlacementTypes.NO_RESTRICTIONS : SpawnPlacementTypes.ON_GROUND,
				water ? Heightmap.Types.OCEAN_FLOOR : Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
				(t, level, reason, pos, random) -> PalEntity.canSpawn(t, habitat, level, reason, pos));
		BiomeModifications.addSpawn(BiomeSelectors.tag(TagKey.create(Registries.BIOME, Crystalbound.id("spawns_" + entry.id()))),
				habitat.category, type, habitat.spawnWeight, 1, 3);
		return type;
	}

	private static EntityType<DragonBoss> dragon(DragonKind kind, float width, float height) {
		return boss(kind.boss(), (t, level) -> new DragonBoss(t, level, kind), width, height);
	}

	private static <T extends Boss> EntityType<T> boss(BossKind kind, EntityType.EntityFactory<T> factory, float width, float height) {
		EntityType<T> type = register(kind.id(), EntityType.Builder.of(factory, MobCategory.MONSTER)
				.fireImmune().sized(width, height).clientTrackingRange(16).updateInterval(1));
		FabricDefaultAttributeRegistry.register(type, Boss.createAttributes(kind));
		BOSSES.put(kind, type);
		return type;
	}

	public static EntityType<? extends Boss> boss(BossKind kind) {
		return BOSSES.get(kind);
	}

	public static EntityType<DragonBoss> dragon(DragonKind kind) {
		return kind == DragonKind.SOLARETH ? SOLARETH : NOCTYRR;
	}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Crystalbound.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	public static EntityType<PalEntity> byName(String name) {
		return PALS.stream().filter(t -> BuiltInRegistries.ENTITY_TYPE.getKey(t).getPath().equals(name)).findFirst().orElseThrow();
	}

	/** Loads this class, which registers everything. */
	static void register() {
	}
}
