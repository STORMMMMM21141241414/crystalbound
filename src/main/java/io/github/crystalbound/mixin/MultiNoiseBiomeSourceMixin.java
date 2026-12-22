package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.datafixers.util.Either;
import io.github.crystalbound.worldgen.RareBiome;
import io.github.crystalbound.worldgen.RareBiomeHolders;
import io.github.crystalbound.worldgen.RareBiomeMap;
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

/** Puts the rare biomes over the normal ones of the overworld. */
@Mixin(MultiNoiseBiomeSource.class)
abstract class MultiNoiseBiomeSourceMixin {
	@Shadow
	@Final
	private Either<Climate.ParameterList<Holder<Biome>>, Holder<MultiNoiseBiomeSourceParameterList>> parameters;

	@Shadow
	public abstract Holder<Biome> getNoiseBiome(Climate.TargetPoint target);

	@Unique
	private Holder<Biome> crystalbound$holder(RareBiome biome) {
		return parameters.right().map(list -> ((RareBiomeHolders) list.value()).crystalbound$holder(biome)).orElse(null);
	}

	@ModifyReturnValue(method = "collectPossibleBiomes", at = @At("RETURN"))
	private Stream<Holder<Biome>> crystalbound$addRare(Stream<Holder<Biome>> normal) {
		return Stream.concat(normal, Stream.of(RareBiome.values()).map(this::crystalbound$holder).filter(java.util.Objects::nonNull));
	}

	@ModifyReturnValue(method = "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;", at = @At("RETURN"))
	private Holder<Biome> crystalbound$placeRare(Holder<Biome> normal, int quartX, int quartY, int quartZ, Climate.Sampler sampler) {
		RareBiomeMap map = ((RareBiomeMap.Carrier) (Object) sampler).crystalbound$rareBiomes();
		if (map == null || parameters.right().isEmpty()) {
			return normal;
		}
		RareBiome found = map.find(QuartPos.toBlock(quartX), QuartPos.toBlock(quartZ), normal,
				(x, z) -> RareBiomeMap.isOcean(getNoiseBiome(sampler.sample(QuartPos.fromBlock(x), QuartPos.fromBlock(64), QuartPos.fromBlock(z)))));
		Holder<Biome> rare = found == null ? null : crystalbound$holder(found);
		return rare == null ? normal : rare;
	}
}
