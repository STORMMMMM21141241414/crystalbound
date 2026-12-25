package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.boss.BossPart;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.gear.RealmEffectsH;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Player.class)
abstract class PlayerMixin {
	/** A blow against the arm of a boss is a blow against the boss. */
	@ModifyVariable(method = "attack", at = @At("HEAD"), argsOnly = true)
	private Entity crystalbound$whole(Entity target) {
		return BossPart.whole(target);
	}

	@ModifyVariable(method = "causeFoodExhaustion", at = @At("HEAD"), argsOnly = true)
	private float crystalbound$hunger(float amount) {
		return (Object) this instanceof ServerPlayer player ? amount * GearEffects.hunger(player) : amount;
	}

	@Inject(method = "getDesiredPose", at = @At("HEAD"), cancellable = true)
	private void crystalbound$slide(CallbackInfoReturnable<Pose> info) {
		if (((Player) (Object) this).hasAttached(ModAttachments.SLIDING)) {
			info.setReturnValue(Pose.SWIMMING);
		}
	}

	/** Silent Set: no sound of steps, and nothing that listens for them hears any. */
	@ModifyReturnValue(method = "getMovementEmission", at = @At("RETURN"))
	private Entity.MovementEmission crystalbound$quiet(Entity.MovementEmission emission) {
		return RealmEffectsH.silent((Player) (Object) this) ? Entity.MovementEmission.NONE : emission;
	}
}
