package io.github.crystalbound.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.crystalbound.client.ArenaView;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** In the arenas below the temples there is the light of the stars. */
@Mixin(EnvironmentAttributeProbe.class)
abstract class EnvironmentAttributeProbeMixin {
	@ModifyReturnValue(method = "getValue", at = @At("RETURN"))
	private Object crystalbound$arena(Object value, EnvironmentAttribute<?> attribute, float partialTicks) {
		Object look = ArenaView.look(attribute);
		return look != null && ArenaView.site() != null ? look : value;
	}
}
