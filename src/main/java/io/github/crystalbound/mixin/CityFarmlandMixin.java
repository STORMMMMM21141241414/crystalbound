package io.github.crystalbound.mixin;

import io.github.crystalbound.city.Cities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FarmlandBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The fields of a city need no water, and nobody tramples them. */
@Mixin(FarmlandBlock.class)
abstract class CityFarmlandMixin {
	@Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
	private void crystalbound$wet(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo info) {
		if (Cities.at(level, pos) != null) {
			info.cancel();
		}
	}

	@Inject(method = "turnToDirt", at = @At("HEAD"), cancellable = true)
	private static void crystalbound$keep(Entity walker, BlockState state, Level level, BlockPos pos, CallbackInfo info) {
		if (Cities.at(level, pos) != null) {
			info.cancel();
		}
	}
}
