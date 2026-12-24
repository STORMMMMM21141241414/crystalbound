package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import io.github.crystalbound.worldgen.LostArenas;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.SerializableChunkData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A chunk comes from the disk, see {@link LostArenas}. */
@Mixin(SerializableChunkData.class)
public class SavedChunkMixin {
	@Inject(method = "read", at = @At("RETURN"))
	private void crystalbound$arenas(CallbackInfoReturnable<ProtoChunk> result, @Local(argsOnly = true) ServerLevel level) {
		ProtoChunk chunk = result.getReturnValue();
		LostArenas.restore(level, chunk instanceof ImposterProtoChunk done ? done.getWrapped() : chunk);
	}
}
