package io.github.crystalbound.client.mixin;

import io.github.crystalbound.client.Attacking;
import io.github.crystalbound.client.CrystalboundClient;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.entity.PalEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@Shadow
	public LocalPlayer player;

	@Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
	private void crystalbound$staff(CallbackInfoReturnable<Boolean> info) {
		if (Attacking.cast(player)) {
			info.setReturnValue(true);
		}
	}

	/** Tracker: companions nearby are seen through walls. */
	@Inject(method = "shouldEntityAppearGlowing", at = @At("HEAD"), cancellable = true)
	private void crystalbound$tracker(Entity entity, CallbackInfoReturnable<Boolean> info) {
		if (entity instanceof PalEntity && player != null && entity.distanceToSqr(player) < 32 * 32 && CrystalboundClient.progress().skills().has(Skill.TRACKER)) {
			info.setReturnValue(true);
		}
	}

	@ModifyVariable(method = "continueAttack", at = @At("HEAD"), argsOnly = true)
	private boolean crystalbound$charge(boolean down) {
		return down && !Attacking.holds();
	}
}
