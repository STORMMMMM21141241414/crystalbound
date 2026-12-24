package io.github.crystalbound.mixin;

import io.github.crystalbound.city.Cities;
import io.github.crystalbound.cult.CampStructure;
import io.github.crystalbound.story.last.LastTemple;
import io.github.crystalbound.story.last.LastTempleStructure;
import io.github.crystalbound.story.temple.StoryTempleStructure;
import io.github.crystalbound.worldgen.ArenaStructure;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.structures.MineshaftStructure;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Villages, outposts and the like must not stand in an arena or a temple, and temples not in an arena. */
@Mixin(ChunkGenerator.class)
abstract class ChunkGeneratorMixin {
	@Inject(method = "tryGenerateStructure", at = @At("HEAD"), cancellable = true)
	private void crystalbound$keepArenasFree(StructureSet.StructureSelectionEntry selected, StructureManager manager, RegistryAccess registries, RandomState random,
			StructureTemplateManager templates, long seed, ChunkAccess center, ChunkPos chunk, SectionPos section, ResourceKey<Level> level, CallbackInfoReturnable<Boolean> info) {
		var structure = selected.structure().value();
		if (level == Level.OVERWORLD && (structure.step() == GenerationStep.Decoration.SURFACE_STRUCTURES || structure instanceof MineshaftStructure)
				&& Cities.blocks(chunk.getMiddleBlockX(), chunk.getMiddleBlockZ())) {
			info.setReturnValue(false);
			return;
		}
		if (level == Level.OVERWORLD && structure.step() == GenerationStep.Decoration.SURFACE_STRUCTURES && !(structure instanceof ArenaStructure) && !(structure instanceof CampStructure)
				&& !(structure instanceof LastTempleStructure)
				&& (LastTemple.near(chunk) || ArenaStructure.near((ChunkGenerator) (Object) this, registries, random, seed, chunk)
						|| !(structure instanceof StoryTempleStructure) && StoryTempleStructure.near((ChunkGenerator) (Object) this, registries, random, templates, seed, chunk, center))) {
			info.setReturnValue(false);
		}
	}
}
