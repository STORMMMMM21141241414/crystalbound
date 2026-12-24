package io.github.crystalbound.worldgen;

import java.util.List;
import java.util.Map;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Up to version 1.0.4 the arenas of the rare biomes could be saved but not read again. The game then forgot them, and no
 * boss could be called there any more. It still notes that something was there, and an arena follows from the seed alone, so
 * it is worked out once more.
 */
public final class LostArenas {
	private static final Logger LOGGER = LoggerFactory.getLogger("crystalbound");

	private LostArenas() {
	}

	public static void restore(ServerLevel level, ChunkAccess chunk) {
		if (chunk.getAllStarts().isEmpty()) {
			return;
		}
		Registry<Structure> structures = level.registryAccess().lookupOrThrow(Registries.STRUCTURE);
		for (Map.Entry<Structure, StructureStart> entry : List.copyOf(chunk.getAllStarts().entrySet())) {
			if (!(entry.getKey() instanceof ArenaStructure arena) || entry.getValue().isValid()) {
				continue;
			}
			ChunkPos pos = chunk.getPos();
			var generator = level.getChunkSource().getGenerator();
			StructureStart start = arena.generate(structures.wrapAsHolder(arena), level.dimension(), level.registryAccess(), generator, generator.getBiomeSource(),
					level.getChunkSource().randomState(), level.getStructureManager(), level.getSeed(), pos, 0, level, biome -> true);
			if (start.isValid()) {
				chunk.setStartForStructure(arena, start);
				LOGGER.info("Restored the lost arena {} at {} {}", structures.getKey(arena), pos.getMiddleBlockX(), pos.getMiddleBlockZ());
			} else {
				LOGGER.warn("Cannot restore the lost arena {} at {} {}", structures.getKey(arena), pos.getMiddleBlockX(), pos.getMiddleBlockZ());
			}
		}
	}
}
