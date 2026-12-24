package io.github.crystalbound.guild.contract;

import io.github.crystalbound.ModData;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.core.Role;
import io.github.crystalbound.entity.CompanionSpawner;
import io.github.crystalbound.entity.PalEntity;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.random.Weighted;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;

/** Which Alphas live where, and how one of them appears. */
public final class Alphas {
	private static final int TRIES = 400;

	private Alphas() {
	}

	/** All companions of this biome that are Alphas, or all that are not. */
	public static List<EntityType<?>> kinds(Biome biome, boolean alphas) {
		MobSpawnSettings settings = biome.getMobSettings();
		return Stream.of(MobCategory.CREATURE, MobCategory.AMBIENT).flatMap(category -> settings.getMobs(category).unwrap().stream()).map(Weighted::value)
				.<EntityType<?>>map(MobSpawnSettings.SpawnerData::type).filter(ModEntities.PALS::contains).distinct()
				.filter(type -> ModData.species(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath()).role() == Role.ALPHA == alphas).toList();
	}

	/** Somewhere around a player where they do not see it appear at once, or null without a place. */
	public static PalEntity appear(ServerLevel level, ServerPlayer player, EntityType<?> type, int least, int most) {
		for (int i = 0; i < TRIES; i++) {
			double angle = player.getRandom().nextDouble() * Math.PI * 2;
			double far = least + player.getRandom().nextDouble() * (most - least);
			int x = (int) Math.floor(player.getX() + Math.cos(angle) * far);
			int z = (int) Math.floor(player.getZ() + Math.sin(angle) * far);
			BlockPos pos = CompanionSpawner.height(level, player, x, z);
			if (pos != null && Cities.at(level, pos) == null && level.noCollision(type.getSpawnAABB(x + 0.5, pos.getY(), z + 0.5))) {
				return (PalEntity) type.spawn(level, pos, EntitySpawnReason.EVENT);
			}
		}
		return null;
	}
}
