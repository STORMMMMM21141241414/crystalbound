package io.github.crystalbound.entity;

import io.github.crystalbound.cult.Cultist;
import io.github.crystalbound.ModData;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.core.Role;
import java.util.List;
import io.github.crystalbound.gear.RealmEffectsD;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import io.github.crystalbound.story.Cosmos;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.Weighted;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/** Brings new companions near players. The game itself refills animals far too slowly to hunt them. */
public final class CompanionSpawner {
	private static final int INTERVAL = 40;
	private static final int TRIES = 8;
	/** No more are added while this many are around a player. */
	public static final int ENOUGH = 8;
	private static final int AROUND = 64;
	private static final int MIN_DISTANCE = 24;
	private static final int MAX_DISTANCE = 52;
	private static final double ALPHA_CHANCE = 0.04;

	private CompanionSpawner() {
	}

	public static void register() {
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.getGameTime() % INTERVAL == 0 && level.getGameRules().get(GameRules.SPAWN_MOBS)) {
				level.players().stream().filter(player -> !player.isSpectator() && player.isAlive()).forEach(player -> refill(level, player));
			}
		});
	}

	/** Returns whether a group appeared. */
	public static boolean refill(ServerLevel level, ServerPlayer player) {
		if (level.getEntitiesOfClass(PalEntity.class, AABB.ofSize(player.position(), AROUND * 2, AROUND * 2, AROUND * 2), pal -> !(pal instanceof Cultist)).size() >= ENOUGH) {
			return false;
		}
		RandomSource random = level.getRandom();
		for (int i = 0; i < TRIES; i++) {
			double angle = random.nextDouble() * Mth.TWO_PI;
			double distance = Mth.lerp(random.nextDouble(), MIN_DISTANCE, MAX_DISTANCE);
			BlockPos pos = height(level, player, Mth.floor(player.getX() + Math.cos(angle) * distance), Mth.floor(player.getZ() + Math.sin(angle) * distance));
			if (pos != null && !Cosmos.isProtected(level, pos) && io.github.crystalbound.city.Cities.at(level, pos) == null && group(level, pos, random)) {
				return true;
			}
		}
		return false;
	}

	/** On the surface for players who see the sky, otherwise on a floor at about their own height. */
	public static BlockPos height(ServerLevel level, ServerPlayer player, int x, int z) {
		if (!level.isLoaded(new BlockPos(x, player.getBlockY(), z))) {
			return null;
		}
		boolean surface = !level.dimensionType().hasCeiling() && player.getY() > level.getHeight(Heightmap.Types.OCEAN_FLOOR, player.getBlockX(), player.getBlockZ()) - 8;
		if (surface) {
			int floor = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
			int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
			return new BlockPos(x, top > floor + 2 ? level.getRandom().nextIntBetweenInclusive(floor + 1, top - 1) : floor, z);
		}
		BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, player.getBlockY() + level.getRandom().nextIntBetweenInclusive(-8, 12), z);
		for (int i = 0; i < 16; i++, pos.move(0, -1, 0)) {
			if (level.getBlockState(pos).isAir() && level.getBlockState(pos.below()).isSolid()) {
				return pos.immutable();
			}
		}
		return null;
	}

	private static boolean group(ServerLevel level, BlockPos pos, RandomSource random) {
		if (level.hasNearbyAlivePlayer(pos.getX(), pos.getY(), pos.getZ(), MIN_DISTANCE - 4)) {
			return false;
		}
		EntityType<?> type = pick(level, pos, random);
		if (type == null) {
			return false;
		}
		Role role = role(type);
		int size = switch (role) {
			case SWARM -> 4;
			case ALPHA -> 1;
			default -> random.nextIntBetweenInclusive(1, 3);
		};
		boolean any = false;
		for (int i = 0; i < size; i++) {
			BlockPos spot = i == 0 ? pos : pos.offset(random.nextIntBetweenInclusive(-3, 3), 0, random.nextIntBetweenInclusive(-3, 3));
			if (SpawnPlacements.isSpawnPositionOk(type, level, spot) && SpawnPlacements.checkSpawnRules(type, level, EntitySpawnReason.NATURAL, spot, random)
					&& level.noCollision(type.getSpawnAABB(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5))) {
				any |= type.spawn(level, spot, EntitySpawnReason.NATURAL) != null;
			}
		}
		return any;
	}

	private static Role role(EntityType<?> type) {
		return ModData.species(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath()).role();
	}

	/** One of the kinds that live here, seldom the Alpha and never a second one. */
	private static EntityType<?> pick(ServerLevel level, BlockPos pos, RandomSource random) {
		MobSpawnSettings settings = level.getBiome(pos).value().getMobSettings();
		List<EntityType<?>> kinds = java.util.stream.Stream.of(MobCategory.CREATURE, MobCategory.AMBIENT)
				.flatMap(category -> settings.getMobs(category).unwrap().stream()).map(Weighted::value)
				.<EntityType<?>>map(MobSpawnSettings.SpawnerData::type).filter(ModEntities.PALS::contains).toList();
		boolean alpha = random.nextDouble() < ALPHA_CHANCE * RealmEffectsD.alphas(level, pos) * io.github.crystalbound.city.CityItems.bait(level, pos)
				&& level.getEntitiesOfClass(PalEntity.class, new AABB(pos).inflate(AROUND * 2), pal -> pal.species().alpha()).isEmpty();
		List<EntityType<?>> wanted = kinds.stream().filter(type -> role(type) == Role.ALPHA == alpha).toList();
		if (!wanted.isEmpty()) {
			kinds = wanted;
		}
		return kinds.isEmpty() ? null : kinds.get(random.nextInt(kinds.size()));
	}
}
