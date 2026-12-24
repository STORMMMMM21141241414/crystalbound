package io.github.crystalbound.mixin;

import io.github.crystalbound.city.CityBuilder;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The cities are built when the land and its caves are ready and nothing grows yet. */
@Mixin(NoiseBasedChunkGenerator.class)
abstract class CityCarverMixin {
	@Inject(method = "applyCarvers", at = @At("TAIL"))
	private void crystalbound(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk, CallbackInfo info) {
		if (region.getLevel().dimension() == Level.OVERWORLD) {
			CityBuilder.build(chunk);
		}
	}
}
