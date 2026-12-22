package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.crystalbound.gear.GearEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Pearl Diadem: more air. */
@Mixin(Entity.class)
abstract class EntityMixin {
	@ModifyReturnValue(method = "getMaxAirSupply", at = @At("RETURN"))
	private int crystalbound$breath(int air) {
		return (Object) this instanceof Player player ? air + GearEffects.breath(player) : air;
	}
}
