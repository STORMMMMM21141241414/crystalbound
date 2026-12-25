package io.github.crystalbound.mixin;

import io.github.crystalbound.ModAttachments;
import net.minecraft.world.level.biome.BiomeResolver;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Marks new chunks. Only unfinished ones, because /fillbiome uses the same method. */
@Mixin(ChunkAccess.class)
abstract class ChunkBiomesMixin {
	@Inject(method = "fillBiomesFromNoise", at = @At("TAIL"))
	private void crystalbound$markNew(BiomeResolver resolver, Climate.Sampler sampler, CallbackInfo info) {
		if ((Object) this instanceof ProtoChunk chunk) {
			chunk.setAttached(ModAttachments.LEVEL_MAP, true);
		}
	}
}
