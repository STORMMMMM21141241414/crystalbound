package io.github.crystalbound;

import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.entity.ThrownCatchItem;
import java.util.List;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectionContext;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;

public final class ModEntities {
	public static final EntityType<PalEntity> EMBERNEWT = pal("embernewt", 0.8F, 0.7F, true);
	public static final EntityType<PalEntity> MOSSBUCK = pal("mossbuck", 1.1F, 1.4F, false);
	public static final EntityType<PalEntity> SPARKWEASEL = pal("sparkweasel", 0.6F, 0.6F, false);
	public static final List<EntityType<PalEntity>> PALS = List.of(EMBERNEWT, MOSSBUCK, SPARKWEASEL);

	public static final EntityType<ThrownCatchItem> THROWN_CATCH_ITEM = register("thrown_catch_item",
			EntityType.Builder.<ThrownCatchItem>of(ThrownCatchItem::new, MobCategory.MISC)
					.noLootTable().sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10));

	private ModEntities() {
	}

	private static EntityType<PalEntity> pal(String name, float width, float height, boolean fireImmune) {
		EntityType.Builder<PalEntity> builder = EntityType.Builder.of(PalEntity::new, MobCategory.CREATURE)
				.noLootTable().sized(width, height).clientTrackingRange(10);
		return register(name, fireImmune ? builder.fireImmune() : builder);
	}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Crystalbound.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	static void register() {
		for (EntityType<PalEntity> type : PALS) {
			FabricDefaultAttributeRegistry.register(type, PalEntity.createAttributes());
			SpawnPlacements.register(type, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, PalEntity::canSpawn);
		}
		spawn(EMBERNEWT, BiomeSelectors.includeByKey(Biomes.DESERT).or(BiomeSelectors.tag(BiomeTags.IS_SAVANNA)));
		spawn(MOSSBUCK, BiomeSelectors.tag(BiomeTags.IS_FOREST).or(BiomeSelectors.tag(BiomeTags.IS_TAIGA)));
		spawn(SPARKWEASEL, BiomeSelectors.includeByKey(Biomes.PLAINS, Biomes.SUNFLOWER_PLAINS)
				.or(BiomeSelectors.tag(BiomeTags.IS_MOUNTAIN)));
	}

	private static void spawn(EntityType<PalEntity> type, Predicate<BiomeSelectionContext> where) {
		BiomeModifications.addSpawn(where, MobCategory.CREATURE, type, 10, 1, 3);
	}
}
