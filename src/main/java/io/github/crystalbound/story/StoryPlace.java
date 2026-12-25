package io.github.crystalbound.story;

import io.github.crystalbound.Crystalbound;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** A place that shows its name to whoever enters it. {@code where} tells two of the same kind apart. */
public record StoryPlace(String title, int color, long where) {
	private static final TagKey<Structure> TITLED = TagKey.create(Registries.STRUCTURE, Crystalbound.id("titled"));

	/** A structure with a name. */
	public interface Titled {
		/** Key of the text. */
		String title();

		int titleColor();
	}

	static StoryPlace at(ServerLevel level, BlockPos pos) {
		if (!level.structureManager().shouldGenerateStructures() || !level.isLoaded(pos)) {
			return null;
		}
		StructureStart start = level.structureManager().getStructureWithPieceAt(pos, TITLED);
		return start.isValid() && start.getStructure() instanceof Titled titled ? new StoryPlace(titled.title(), titled.titleColor(), start.getChunkPos().pack()) : null;
	}
}
