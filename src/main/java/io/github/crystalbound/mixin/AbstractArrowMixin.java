package io.github.crystalbound.mixin;

import io.github.crystalbound.gear.RealmEffectsB;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Popping Bow: arrows burst on blocks, too. */
@Mixin(AbstractArrow.class)
abstract class AbstractArrowMixin {
	@Inject(method = "onHitBlock", at = @At("TAIL"))
	private void crystalbound$landed(BlockHitResult hit, CallbackInfo info) {
		RealmEffectsB.landed((AbstractArrow) (Object) this);
	}
}
