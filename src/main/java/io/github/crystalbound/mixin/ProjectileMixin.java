package io.github.crystalbound.mixin;

import io.github.crystalbound.boss.BossPart;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** An arrow in the arm of a boss hits the boss. */
@Mixin(Projectile.class)
abstract class ProjectileMixin {
	@ModifyVariable(method = "hitTargetOrDeflectSelf", at = @At("HEAD"), argsOnly = true)
	private HitResult crystalbound$whole(HitResult hit) {
		return hit instanceof EntityHitResult at && at.getEntity() instanceof BossPart part ? new EntityHitResult(part.boss, at.getLocation()) : hit;
	}
}
