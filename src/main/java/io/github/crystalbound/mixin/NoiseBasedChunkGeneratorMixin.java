package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.crystalbound.worldgen.WorldBiomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Chunks fill in their biomes with a cached copy of the sampler, which needs the biomes of this mod too. */
@Mixin(NoiseBasedChunkGenerator.class)
abstract class NoiseBasedChunkGeneratorMixin {
	@ModifyExpressionValue(method = "doCreateBiomes", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/levelgen/NoiseChunk;cachedClimateSampler(Lnet/minecraft/world/level/levelgen/NoiseRouter;Ljava/util/List;)Lnet/minecraft/world/level/biome/Climate$Sampler;"))
	private Climate.Sampler crystalbound$keepBiomes(Climate.Sampler cached, @Local(argsOnly = true) RandomState state) {
		WorldBiomes world = ((WorldBiomes.Carrier) (Object) state.sampler()).crystalbound$biomes();
		((WorldBiomes.Carrier) (Object) cached).crystalbound$setBiomes(world.forChunk());
		return cached;
	}
}
