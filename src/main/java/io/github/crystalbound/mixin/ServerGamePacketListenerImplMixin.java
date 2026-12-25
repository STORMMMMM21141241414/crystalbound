package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.crystalbound.city.CityBuilding;
import io.github.crystalbound.skill.Sunblade;
import net.minecraft.network.protocol.game.ServerboundSwingPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
abstract class ServerGamePacketListenerImplMixin {
	@Shadow
	public ServerPlayer player;

	@Inject(method = "handleAnimate", at = @At("TAIL"))
	private void crystalbound$swing(ServerboundSwingPacket packet, CallbackInfo info) {
		Sunblade.swing(player);
	}

	/** The blocks of a city do not answer to clicks, but others may be put beside them. */
	@ModifyExpressionValue(method = "handleUseItemOn", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;mayInteract(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/BlockPos;)Z"))
	private boolean crystalbound$build(boolean may, ServerboundUseItemOnPacket packet) {
		return may || CityBuilding.builds(player, packet.getHand(), packet.getHitResult().getBlockPos());
	}
}
