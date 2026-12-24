package io.github.crystalbound.city.life;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.guild.contract.Caravaner;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;

/** The people of the cities and their nets. */
public final class CityEntities {
	public static final EntityType<CityPerson> PERSON = register("city_person",
			EntityType.Builder.<CityPerson>of(CityPerson::new, MobCategory.MISC).noLootTable().noSave().sized(0.6F, 1.9F).eyeHeight(1.62F).clientTrackingRange(8));
	public static final EntityType<CityGuard> GUARD = register("city_guard",
			EntityType.Builder.<CityGuard>of(CityGuard::new, MobCategory.MISC).noLootTable().noSave().sized(0.6F, 1.95F).eyeHeight(1.66F).clientTrackingRange(8));
	public static final EntityType<Caravaner> CARAVANER = register("caravaner",
			EntityType.Builder.<Caravaner>of(Caravaner::new, MobCategory.MISC).noLootTable().noSave().sized(0.6F, 1.95F).eyeHeight(1.62F).clientTrackingRange(8));
	public static final EntityType<NetProjectile> NET = register("net",
			EntityType.Builder.<NetProjectile>of(NetProjectile::new, MobCategory.MISC).noLootTable().noSave().sized(0.5F, 0.5F).clientTrackingRange(6).updateInterval(2));

	private CityEntities() {
	}

	private static <T extends Entity> EntityType<T> register(String name, EntityType.Builder<T> builder) {
		ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, Crystalbound.id(name));
		return Registry.register(BuiltInRegistries.ENTITY_TYPE, key, builder.build(key));
	}

	public static void register() {
		FabricDefaultAttributeRegistry.register(PERSON, CityPerson.createAttributes());
		FabricDefaultAttributeRegistry.register(CARAVANER, Caravaner.createAttributes());
		FabricDefaultAttributeRegistry.register(GUARD, CityGuard.createAttributes());
	}
}
