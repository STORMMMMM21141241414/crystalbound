package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.crystalbound.nether.Upside;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** For whoever is turned around the ceiling is the ground, and the eyes are below. */
@Mixin(Entity.class)
abstract class UpsideEntityMixin {
	@Shadow
	public boolean verticalCollision;
	@Shadow
	public boolean verticalCollisionBelow;

	@Shadow
	public abstract void setOnGround(boolean onGround);

	@Shadow
	public abstract float getBbHeight();

	@Inject(method = "move", at = @At("TAIL"))
	private void crystalbound$ceiling(MoverType type, Vec3 way, CallbackInfo info) {
		if (Upside.is((Entity) (Object) this)) {
			setOnGround(verticalCollision && !verticalCollisionBelow);
		}
	}

	@ModifyReturnValue(method = "getEyeHeight()F", at = @At("RETURN"))
	private float crystalbound$eyes(float height) {
		return Upside.is((Entity) (Object) this) ? getBbHeight() - height : height;
	}
}
