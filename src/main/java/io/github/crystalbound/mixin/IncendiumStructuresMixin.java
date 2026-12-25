package io.github.crystalbound.mixin;

import io.github.crystalbound.nether.Incendium;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No structure of Incendium is built, whatever the sets are called in the version that somebody has installed. */
@Mixin(ChunkGenerator.class)
abstract class IncendiumStructuresMixin {
	@Inject(method = "tryGenerateStructure", at = @At("HEAD"), cancellable = true)
	private void crystalbound$onlyBiomes(StructureSet.StructureSelectionEntry selected, StructureManager manager, RegistryAccess registries, RandomState random,
			StructureTemplateManager templates, long seed, ChunkAccess center, ChunkPos chunk, SectionPos section, ResourceKey<Level> level, CallbackInfoReturnable<Boolean> info) {
		if (selected.structure().unwrapKey().filter(key -> Incendium.silenced(key.identifier())).isPresent()) {
			info.setReturnValue(false);
		}
	}
}
