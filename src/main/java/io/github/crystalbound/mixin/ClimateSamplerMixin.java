package io.github.crystalbound.mixin;

import io.github.crystalbound.worldgen.WorldBiomes;
import net.minecraft.world.level.biome.Climate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Climate.Sampler.class)
abstract class ClimateSamplerMixin implements WorldBiomes.Carrier {
	@Unique
	private WorldBiomes crystalbound$biomes;

	@Override
	public WorldBiomes crystalbound$biomes() {
		return crystalbound$biomes;
	}

	@Override
	public void crystalbound$setBiomes(WorldBiomes biomes) {
		crystalbound$biomes = biomes;
	}
}
