package io.github.crystalbound.mixin;

import io.github.crystalbound.combat.Combat;
import net.minecraft.world.entity.Mob;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Mob.class)
abstract class MobMixin {
	@Inject(method = "serverAiStep", at = @At("HEAD"), cancellable = true)
	private void crystalbound$stagger(CallbackInfo info) {
		if (Combat.tickEnemy((Mob) (Object) this)) {
			info.cancel();
		}
	}
}
