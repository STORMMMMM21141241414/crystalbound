package io.github.crystalbound;

import io.github.crystalbound.core.WorldLevel;
import io.github.crystalbound.story.last.LastTemple;
import io.github.crystalbound.worldgen.WorldBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.QuartPos;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;

/** The one answer to the question which level a place has. Works while a chunk is still being generated and never loads another one. */
public final class PlaceLevel {
	/** The highest level inside a village. */
	public static final int VILLAGE = 10;

	/** Around the temple of the last fight it is never lower than the level of its guards. */
	public static final int TEMPLE = 47;
	private static final int TEMPLE_AREA = 140;

	private PlaceLevel() {
	}

	/** Without the bonus at night, which belongs to {@link MobScaling#dangerAt}. */
	public static int at(ServerLevelAccessor level, BlockPos pos) {
		ResourceKey<Level> dimension = level.getLevel().dimension();
		if (dimension == Level.NETHER) {
			return of(level.getLevel()).nether(pos.getX(), pos.getZ());
		}
		if (dimension == Level.END) {
			return of(level.getLevel()).end(pos.getX(), pos.getZ());
		}
		int surface = surface(level, pos);
		return isCave(level, pos) ? WorldLevel.cave(surface) : isVillage(level, pos) ? Math.min(surface, VILLAGE) : surface;
	}

	/** The levels of a world without caves, villages and areas that are older than this rule. */
	public static WorldLevel of(ServerLevel level) {
		return ((WorldBiomes.Carrier) (Object) level.getChunkSource().randomState().sampler()).crystalbound$biomes().level;
	}

	private static int surface(ServerLevelAccessor level, BlockPos pos) {
		BlockPos temple = level.getLevel().dimension() == Level.OVERWORLD ? LastTemple.place() : null;
		int ground = ground(level, pos);
		return temple != null && Math.max(Math.abs(temple.getX() - pos.getX()), Math.abs(temple.getZ() - pos.getZ())) < TEMPLE_AREA ? Math.max(TEMPLE, ground) : ground;
	}

	private static int ground(ServerLevelAccessor level, BlockPos pos) {
		ChunkAccess chunk = chunk(level, pos);
		if (chunk != null && !chunk.hasAttached(ModAttachments.LEVEL_MAP)) {
			return ModData.danger(chunk.getNoiseBiome(QuartPos.fromBlock(pos.getX()), QuartPos.fromBlock(pos.getY()), QuartPos.fromBlock(pos.getZ())));
		}
		return of(level.getLevel()).surface(pos.getX(), pos.getZ());
	}

	/** Below the ground, not just deep in the sea. */
	public static boolean isCave(ServerLevelAccessor level, BlockPos pos) {
		return level.getLevel().dimensionType().hasSkyLight() && pos.getY() < level.getSeaLevel() - 5
				&& pos.getY() < level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ()) - 1;
	}

	/** True in every chunk that the village reaches into, because looking closer would load the chunk in its middle. */
	public static boolean isVillage(ServerLevelAccessor level, BlockPos pos) {
		ChunkAccess chunk = chunk(level, pos);
		if (chunk == null || !chunk.hasAnyStructureReferences()) {
			return false;
		}
		Registry<Structure> structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		HolderSet<Structure> villages = structures.get(StructureTags.VILLAGE).<HolderSet<Structure>>map(s -> s).orElse(HolderSet.empty());
		return chunk.getAllReferences().entrySet().stream().anyMatch(e -> !e.getValue().isEmpty() && villages.contains(structures.wrapAsHolder(e.getKey())));
	}

	private static ChunkAccess chunk(ServerLevelAccessor level, BlockPos pos) {
		return level.getChunk(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()), ChunkStatus.BIOMES, false);
	}
}
