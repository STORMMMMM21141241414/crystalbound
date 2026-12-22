package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.crystalbound.gear.Gear;
import io.github.crystalbound.gear.RealmEffectsA;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Flutebow: the arrows go through two enemies. */
@Mixin(ProjectileWeaponItem.class)
abstract class ProjectileWeaponItemMixin {
	@ModifyReturnValue(method = "createProjectile", at = @At("RETURN"))
	private Projectile crystalbound$pierce(Projectile projectile, @Local(argsOnly = true) LivingEntity shooter, @Local(argsOnly = true, ordinal = 0) ItemStack weapon) {
		RealmEffectsA.shot(shooter, weapon, projectile);
		if (projectile instanceof AbstractArrow arrow && arrow.getPierceLevel() < 2 && Gear.is(weapon, "flutebow")) {
			((AbstractArrowAccessor) arrow).crystalbound$setPierceLevel((byte) 2);
		}
		return projectile;
	}
}
