package io.github.crystalbound.mixin;

import io.github.crystalbound.worldgen.RareBiomeMap;
import net.minecraft.world.level.biome.Climate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(Climate.Sampler.class)
abstract class ClimateSamplerMixin implements RareBiomeMap.Carrier {
	@Unique
	private RareBiomeMap crystalbound$map;

	@Override
	public RareBiomeMap crystalbound$rareBiomes() {
		return crystalbound$map;
	}

	@Override
	public void crystalbound$setRareBiomes(RareBiomeMap map) {
		crystalbound$map = map;
	}
}
