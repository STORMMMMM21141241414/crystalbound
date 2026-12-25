package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.crystalbound.city.Cities;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ServerExplosion;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** Explosions leave the blocks of a city alone. */
@Mixin(ServerExplosion.class)
abstract class CityExplosionMixin {
	@Shadow
	@Final
	private ServerLevel level;

	@ModifyReturnValue(method = "calculateExplodedPositions", at = @At("RETURN"))
	private List<BlockPos> crystalbound$spare(List<BlockPos> positions) {
		positions.removeIf(pos -> Cities.at(level, pos) != null);
		return positions;
	}
}
