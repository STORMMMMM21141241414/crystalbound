package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.crystalbound.trophy.Trophies;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.ServerLevelAccessor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Warding Lantern. */
@Mixin(SpawnPlacements.class)
abstract class SpawnPlacementsMixin {
	@ModifyReturnValue(method = "checkSpawnRules", at = @At("RETURN"))
	private static boolean crystalbound$warded(boolean allowed, @Local(argsOnly = true) EntityType<?> type, @Local(argsOnly = true) ServerLevelAccessor level, @Local(argsOnly = true) EntitySpawnReason reason,
			@Local(argsOnly = true) BlockPos pos) {
		return allowed && (reason != EntitySpawnReason.NATURAL || !Trophies.warded(level.getLevel(), type, pos));
	}
}
