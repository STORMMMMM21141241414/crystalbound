package io.github.crystalbound.story.last;

import com.mojang.serialization.MapCodec;
import io.github.crystalbound.story.StoryPlace;
import io.github.crystalbound.worldgen.WorldGen;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

/** The one temple at the end of the story, see {@link LastTemple} and {@link LastTemplePlan}. */
public final class LastTempleStructure extends Structure implements StoryPlace.Titled {
	public static final MapCodec<LastTempleStructure> CODEC = simpleCodec(LastTempleStructure::new);

	private LastTempleStructure(StructureSettings settings) {
		super(settings);
	}

	@Override
	public String title() {
		return "structure.crystalbound.last_temple";
	}

	@Override
	public int titleColor() {
		return 0x9FD8FF;
	}

	@Override
	protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
		BlockPos place = LastTemple.place();
		// The other dimensions have the same places, but not the temple.
		if (place == null || !LastTemple.startsIn(context.chunkPos().x(), context.chunkPos().z())) {
			return Optional.empty();
		}
		return Optional.of(new GenerationStub(place, pieces -> pieces.addPiece(new LastTemplePiece(place))));
	}

	@Override
	public StructureType<?> type() {
		return WorldGen.LAST_TEMPLE;
	}
}
