package io.github.crystalbound.mixin;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.story.ArenaSite;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Ore, springs, trees and what else comes after the structures stays out of the cities and of the temples and arenas of the story. */
@Mixin(WorldGenRegion.class)
abstract class WorldGenRegionMixin {
	@Inject(method = "setBlock", at = @At("HEAD"), cancellable = true)
	private void crystalbound$arena(BlockPos pos, BlockState state, int flags, int limit, CallbackInfoReturnable<Boolean> info) {
		WorldGenRegion region = (WorldGenRegion) (Object) this;
		if (Cities.at(region.getLevel(), pos) != null) {
			info.setReturnValue(false);
			return;
		}
		if (region.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
			ChunkAccess chunk = region.getChunk(pos);
			ArenaSite arena = chunk.getAttached(ModAttachments.ARENA);
			BoundingBox temple = chunk.getAttached(ModAttachments.TEMPLE);
			if (arena != null && arena.covers(pos) || temple != null && temple.isInside(pos)) {
				info.setReturnValue(false);
			}
		}
	}
}
