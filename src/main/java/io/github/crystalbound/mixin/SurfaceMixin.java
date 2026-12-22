package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.crystalbound.worldgen.RareSurface;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.SurfaceRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Puts the ground of the rare biomes before the normal rules, without replacing Minecraft's noise settings. */
@Mixin(NoiseBasedChunkGenerator.class)
abstract class SurfaceMixin {
	@ModifyExpressionValue(method = {"buildSurface*", "applyCarvers"}, at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/levelgen/NoiseGeneratorSettings;surfaceRule()Lnet/minecraft/world/level/levelgen/SurfaceRules$RuleSource;"))
	private SurfaceRules.RuleSource crystalbound$rareGround(SurfaceRules.RuleSource normal) {
		return RareSurface.before(normal);
	}
}
