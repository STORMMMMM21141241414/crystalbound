package io.github.crystalbound.worldgen;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.story.last.LastPlacement;
import io.github.crystalbound.story.temple.PatchPlacement;
import io.github.crystalbound.story.temple.StoryTemplePiece;
import io.github.crystalbound.story.temple.StoryTempleStructure;
import io.github.crystalbound.worldgen.arena.EchoBells;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

public final class WorldGen {
	public static final StructureType<ArenaStructure> ARENA =
			Registry.register(BuiltInRegistries.STRUCTURE_TYPE, Crystalbound.id("arena"), () -> ArenaStructure.CODEC);
	public static final StructurePieceType ARENA_PIECE =
			Registry.register(BuiltInRegistries.STRUCTURE_PIECE, Crystalbound.id("arena"), ArenaPiece::new);
	public static final StructureType<StoryTempleStructure> STORY_TEMPLE =
			Registry.register(BuiltInRegistries.STRUCTURE_TYPE, Crystalbound.id("story_temple"), () -> StoryTempleStructure.CODEC);
	public static final StructurePieceType STORY_TEMPLE_PIECE =
			Registry.register(BuiltInRegistries.STRUCTURE_PIECE, Crystalbound.id("story_temple"), StoryTemplePiece::new);
	public static final StructurePlacementType<PatchPlacement> PATCH_PLACEMENT =
			Registry.register(BuiltInRegistries.STRUCTURE_PLACEMENT, Crystalbound.id("patch"), () -> PatchPlacement.CODEC);
	public static final StructurePlacementType<LastPlacement> LAST_PLACEMENT =
			Registry.register(BuiltInRegistries.STRUCTURE_PLACEMENT, Crystalbound.id("last_temple"), () -> LastPlacement.CODEC);
	public static final LandmarkFeature LANDMARK =
			Registry.register(BuiltInRegistries.FEATURE, Crystalbound.id("landmark"), new LandmarkFeature());

	private WorldGen() {
	}

	/** Loading this class registers everything else. */
	public static void register() {
		EchoBells.register();
	}
}
