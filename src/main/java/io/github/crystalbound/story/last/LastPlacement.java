package io.github.crystalbound.story.last;

import com.mojang.serialization.MapCodec;
import io.github.crystalbound.worldgen.WorldGen;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/** Once per world, where {@link LastTemple} has found a place. */
public final class LastPlacement extends StructurePlacement {
	public static final MapCodec<LastPlacement> CODEC = MapCodec.unit(LastPlacement::new);

	private LastPlacement() {
		super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1, 0, Optional.empty());
	}

	@Override
	protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
		return LastTemple.startsIn(x, z);
	}

	@Override
	public StructurePlacementType<?> type() {
		return WorldGen.LAST_PLACEMENT;
	}
}
