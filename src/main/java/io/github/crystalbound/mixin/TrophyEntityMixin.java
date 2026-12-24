package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.crystalbound.trophy.Trophies;
import io.github.crystalbound.trophy.TrophyEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Ghost Stag Saddle and Muffled Boots. */
@Mixin(Entity.class)
abstract class TrophyEntityMixin {
	@ModifyReturnValue(method = "dismountsUnderwater", at = @At("RETURN"))
	private boolean crystalbound$stays(boolean dismounts) {
		return dismounts && !Trophies.saddled((Entity) (Object) this);
	}

	@ModifyReturnValue(method = "dampensVibrations", at = @At("RETURN"))
	private boolean crystalbound$muffled(boolean dampens) {
		return dampens || (Object) this instanceof LivingEntity wearer && TrophyEffects.muffled(wearer);
	}
}
