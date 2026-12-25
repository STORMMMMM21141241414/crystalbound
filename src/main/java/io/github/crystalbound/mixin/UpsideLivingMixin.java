package io.github.crystalbound.mixin;

import io.github.crystalbound.nether.Upside;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A jump always leads away from the ground, also from one that is above. */
@Mixin(LivingEntity.class)
abstract class UpsideLivingMixin {
	@Inject(method = "jumpFromGround", at = @At("TAIL"))
	private void crystalbound$jumpDown(CallbackInfo info) {
		LivingEntity self = (LivingEntity) (Object) this;
		if (Upside.is(self)) {
			Vec3 way = self.getDeltaMovement();
			self.setDeltaMovement(way.x, -Math.abs(way.y), way.z);
		}
	}
}
