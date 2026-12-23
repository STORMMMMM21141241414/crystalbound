package io.github.crystalbound.mixin;

import io.github.crystalbound.trophy.Trophies;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Memory Pearl: sneaking, the key that swaps the hands swaps the skills instead. */
@Mixin(ServerGamePacketListenerImpl.class)
abstract class TrophyHandsMixin {
	@Shadow
	public ServerPlayer player;

	@Inject(method = "handlePlayerAction", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;resetLastActionTime()V"), cancellable = true)
	private void crystalbound$pearl(ServerboundPlayerActionPacket packet, CallbackInfo info) {
		if (packet.getAction() == ServerboundPlayerActionPacket.Action.SWAP_ITEM_WITH_OFFHAND && Trophies.swapHands(player)) {
			info.cancel();
		}
	}
}
