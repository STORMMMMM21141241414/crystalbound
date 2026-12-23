package io.github.crystalbound.mixin;

import io.github.crystalbound.story.last.CosmosPortalBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** From the Overworld only the portal of the last temple leads into the End. The way back stays as it is. */
@Mixin(EndPortalBlock.class)
abstract class EndPortalBlockMixin {
	@Inject(method = "entityInside", at = @At("HEAD"), cancellable = true)
	private void crystalbound$onlyTheTemple(BlockState state, Level level, BlockPos pos, Entity entity, InsideBlockEffectApplier effects, boolean precise, CallbackInfo info) {
		if (level.dimension() == Level.OVERWORLD && !((Object) this instanceof CosmosPortalBlock)) {
			if (entity instanceof ServerPlayer player && player.tickCount % 20 == 0) {
				player.sendOverlayMessage(Component.translatable("message.crystalbound.portal.silent"));
			}
			info.cancel();
		}
	}
}
