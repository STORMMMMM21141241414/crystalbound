package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import io.github.crystalbound.boss.DeathSpot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** What somebody loses in the arena of a boss falls down where the grave stands. */
@Mixin(LivingEntity.class)
abstract class DeathDropsMixin {
	@ModifyReturnValue(method = "createItemStackToDrop", at = @At("RETURN"))
	private ItemEntity crystalbound$together(ItemEntity item) {
		Vec3 spot = item == null ? null : DeathSpot.of(this);
		if (spot != null) {
			item.setPos(spot.x, spot.y + 0.3, spot.z);
			// All of it stays together.
			item.setDeltaMovement(item.getDeltaMovement().scale(0.25));
		}
		return item;
	}

	@WrapOperation(method = "dropExperience", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;position()Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 crystalbound$experience(LivingEntity entity, Operation<Vec3> original) {
		Vec3 spot = DeathSpot.of(entity);
		return spot != null ? spot : original.call(entity);
	}
}
