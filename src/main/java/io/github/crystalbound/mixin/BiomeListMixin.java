package io.github.crystalbound.mixin;

import com.mojang.datafixers.util.Pair;
import io.github.crystalbound.worldgen.BiomeHolders;
import io.github.crystalbound.worldgen.BiomeLevels;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList.Preset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Remembers where to look up biomes. The lookup itself has to wait until all biomes are loaded. */
@Mixin(MultiNoiseBiomeSourceParameterList.class)
abstract class BiomeListMixin implements BiomeHolders.Provider {
	@Unique
	private HolderGetter<Biome> crystalbound$biomes;
	@Unique
	private volatile BiomeHolders crystalbound$holders;

	@Shadow
	public abstract Climate.ParameterList<Holder<Biome>> parameters();

	@Inject(method = "<init>", at = @At("TAIL"))
	private void crystalbound$remember(Preset preset, HolderGetter<Biome> biomes, CallbackInfo info) {
		crystalbound$biomes = preset == Preset.OVERWORLD ? biomes : null;
	}

	@Override
	public BiomeHolders crystalbound$holders(BiomeLevels table) {
		if (crystalbound$biomes == null) {
			return null;
		}
		BiomeHolders holders = crystalbound$holders;
		if (holders == null || holders.table != table) {
			// Two threads may do this at the same time, with the same result.
			crystalbound$holders = holders = new BiomeHolders(crystalbound$biomes, parameters().values().stream().map(Pair::getSecond), table);
		}
		return holders;
	}
}
