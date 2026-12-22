package io.github.crystalbound.mixin;

import io.github.crystalbound.worldgen.RareBiomeHolders;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList.Preset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers where to look up biomes. The lookup itself has to wait until all biomes are loaded. */
@Mixin(MultiNoiseBiomeSourceParameterList.class)
abstract class BiomeListMixin implements RareBiomeHolders {
	@Unique
	private HolderGetter<Biome> crystalbound$biomes;

	@Inject(method = "<init>", at = @At("TAIL"))
	private void crystalbound$remember(Preset preset, HolderGetter<Biome> biomes, CallbackInfo info) {
		crystalbound$biomes = preset == Preset.OVERWORLD ? biomes : null;
	}

	@Override
	public Holder<Biome> crystalbound$holder(io.github.crystalbound.worldgen.RareBiome biome) {
		return crystalbound$biomes == null ? null : crystalbound$biomes.getOrThrow(biome.key);
	}
}
