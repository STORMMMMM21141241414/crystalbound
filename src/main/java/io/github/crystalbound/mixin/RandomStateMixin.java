package io.github.crystalbound.mixin;

import io.github.crystalbound.worldgen.BiomeLevels;
import io.github.crystalbound.worldgen.WorldBiomes;
import net.minecraft.core.HolderGetter;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The only place that knows the seed when biomes are chosen. */
@Mixin(RandomState.class)
abstract class RandomStateMixin {
	@Shadow
	@Final
	private Climate.Sampler sampler;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void crystalbound$biomes(NoiseGeneratorSettings settings, HolderGetter<NormalNoise.NoiseParameters> noises, long seed, CallbackInfo info) {
		((WorldBiomes.Carrier) (Object) sampler).crystalbound$setBiomes(new WorldBiomes(seed, sampler, BiomeLevels.current()));
	}
}
