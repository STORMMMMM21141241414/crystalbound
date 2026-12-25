package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.crystalbound.trophy.Graves;
import io.github.crystalbound.trophy.TrophyEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Player.class)
abstract class TrophyPlayerMixin {
	/** Everything goes into a grave. */
	@Inject(method = "dropEquipment", at = @At("HEAD"))
	private void crystalbound$grave(ServerLevel level, CallbackInfo info) {
		if ((Object) this instanceof ServerPlayer player) {
			io.github.crystalbound.boss.DeathSpot.died(player);
			Graves.died(player);
			io.github.crystalbound.boss.DeathSpot.tell(player);
		}
	}

	/** Muffled Boots. */
	@ModifyReturnValue(method = "getMovementEmission", at = @At("RETURN"))
	private Entity.MovementEmission crystalbound$muffled(Entity.MovementEmission emission) {
		return TrophyEffects.muffled((Player) (Object) this) ? Entity.MovementEmission.NONE : emission;
	}
}
