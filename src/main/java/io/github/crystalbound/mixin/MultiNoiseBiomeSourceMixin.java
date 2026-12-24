package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.datafixers.util.Either;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.CitySite;
import io.github.crystalbound.worldgen.BiomeHolders;
import io.github.crystalbound.worldgen.BiomeLevels;
import io.github.crystalbound.worldgen.WorldBiomes;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Replaces the normal biomes of the overworld where the level of the place or an arena asks for it. */
@Mixin(MultiNoiseBiomeSource.class)
abstract class MultiNoiseBiomeSourceMixin {
	@Shadow
	@Final
	private Either<Climate.ParameterList<Holder<Biome>>, Holder<MultiNoiseBiomeSourceParameterList>> parameters;

	@Shadow
	public abstract Holder<Biome> getNoiseBiome(Climate.TargetPoint target);

	@Unique
	private BiomeHolders crystalbound$holders(BiomeLevels table) {
		return parameters.right().map(list -> ((BiomeHolders.Provider) list.value()).crystalbound$holders(table)).orElse(null);
	}

	@ModifyReturnValue(method = "collectPossibleBiomes", at = @At("RETURN"))
	private Stream<Holder<Biome>> crystalbound$addBiomes(Stream<Holder<Biome>> normal) {
		BiomeHolders holders = crystalbound$holders(BiomeLevels.current());
		return holders == null ? normal : Stream.concat(normal, holders.added());
	}

	@ModifyReturnValue(method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;", at = @At("RETURN"))
	private Holder<Biome> crystalbound$placeBiomes(Holder<Biome> normal, int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
		WorldBiomes world = ((WorldBiomes.Carrier) (Object) sampler).crystalbound$biomes();
		BiomeHolders holders = world == null ? null : crystalbound$holders(world.table);
		if (holders == null) {
			return normal;
		}
		CitySite site = Cities.near(QuartPos.toBlock(quartX), QuartPos.toBlock(quartZ), 14);
		if (site != null && quartY > 8) {
			return holders.city(site.city());
		}
		return holders.replace(normal, world.column(QuartPos.toBlock(quartX), QuartPos.toBlock(quartZ),
				(x, z) -> BiomeHolders.isOcean(getNoiseBiome(world.sampler.sample(QuartPos.fromBlock(x), QuartPos.fromBlock(64), QuartPos.fromBlock(z))))));
	}
}
