package io.github.crystalbound.mixin;

import io.github.crystalbound.gear.RealmEffectsB;
import io.github.crystalbound.gear.RealmEffectsF;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractArrow.class)
abstract class AbstractArrowMixin {
	/** Duskbow and Popping Bow, which is gone afterwards. */
	@Inject(method = "onHitBlock", at = @At("TAIL"))
	private void crystalbound$landed(BlockHitResult hit, CallbackInfo info) {
		RealmEffectsF.landed((AbstractArrow) (Object) this, hit.getLocation());
		RealmEffectsB.landed((AbstractArrow) (Object) this);
	}
}
