package io.github.crystalbound.story.temple;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.worldgen.WorldBiomes;
import io.github.crystalbound.worldgen.WorldGen;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Vec3i;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

/**
 * One try in every patch, so far north of its middle that the temple with its arena lies around it. This means every patch of biome, see {@link WorldBiomes#patch}. Minecraft searches only for its own kinds of placement, so
 * this is a grid with one patch in each field, although the middle of a patch can lie a little outside of its field.
 */
public final class PatchPlacement extends RandomSpreadStructurePlacement {
	public static final MapCodec<PatchPlacement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
			Codec.floatRange(0, 1).fieldOf("chance").forGetter(PatchPlacement::frequency),
			Codec.floatRange(0, 1).optionalFieldOf("from", 0F).forGetter(p -> p.from),
			ExtraCodecs.NON_NEGATIVE_INT.fieldOf("salt").forGetter(PatchPlacement::salt))
			.apply(i, PatchPlacement::new));
	private static final int FIELD = WorldBiomes.PATCH / 16;

	/** The lucky rolls start here. With the same salt another placement can so take only patches that this one leaves free. */
	private final float from;

	private PatchPlacement(float chance, float from, int salt) {
		super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, chance, salt, Optional.empty(), FIELD, 0, RandomSpreadType.LINEAR);
		this.from = from;
	}

	@Override
	public boolean applyAdditionalChunkRestrictions(int x, int z, long seed) {
		WorldgenRandom random = new WorldgenRandom(new LegacyRandomSource(0));
		random.setLargeFeatureWithSalt(seed, salt(), x, z);
		float roll = random.nextFloat();
		return roll >= from && roll < from + frequency();
	}

	@Override
	public ChunkPos getPotentialStructureChunk(long seed, int x, int z) {
		return middle(seed, Math.floorDiv(x, FIELD), Math.floorDiv(z, FIELD));
	}

	private static ChunkPos middle(long seed, int cellX, int cellZ) {
		int[] middle = WorldBiomes.middle(seed, cellX, cellZ);
		return new ChunkPos(middle[0] >> 4, middle[1] - StoryTempleStructure.SOUTH >> 4);
	}

	@Override
	protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
		return near(state.getLevelSeed(), new ChunkPos(x, z), 0).findAny().isPresent();
	}

	/** Chunks at most {@code reach} chunks away where the roll was lucky. The biome can still be a wrong one. */
	List<ChunkPos> around(long seed, ChunkPos chunk, int reach) {
		List<ChunkPos> found = new ArrayList<>();
		near(seed, chunk, reach).filter(pos -> applyAdditionalChunkRestrictions(pos.x(), pos.z(), seed)).forEach(found::add);
		return found;
	}

	private static java.util.stream.Stream<ChunkPos> near(long seed, ChunkPos chunk, int reach) {
		int slack = reach + (WorldBiomes.BENT + StoryTempleStructure.SOUTH) / 16 + 1;
		java.util.stream.Stream.Builder<ChunkPos> found = java.util.stream.Stream.builder();
		for (int cellX = Math.floorDiv(chunk.x() - slack, FIELD); cellX <= Math.floorDiv(chunk.x() + slack, FIELD); cellX++) {
			for (int cellZ = Math.floorDiv(chunk.z() - slack, FIELD); cellZ <= Math.floorDiv(chunk.z() + slack, FIELD); cellZ++) {
				ChunkPos middle = middle(seed, cellX, cellZ);
				if (Math.max(Math.abs(middle.x() - chunk.x()), Math.abs(middle.z() - chunk.z())) <= reach) {
					found.add(middle);
				}
			}
		}
		return found.build();
	}

	@Override
	public StructurePlacementType<?> type() {
		return WorldGen.PATCH_PLACEMENT;
	}
}
