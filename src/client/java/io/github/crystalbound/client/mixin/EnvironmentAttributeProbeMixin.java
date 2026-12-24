package io.github.crystalbound.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.crystalbound.client.ArenaView;
import io.github.crystalbound.client.EndSky;
import io.github.crystalbound.client.HeraldView;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributeProbe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** In the arenas below the temples there is the light of the stars, and around the main island of the End no fog. */
@Mixin(EnvironmentAttributeProbe.class)
abstract class EnvironmentAttributeProbeMixin {
	@ModifyReturnValue(method = "getValue", at = @At("RETURN"))
	private Object crystalbound$arena(Object value, EnvironmentAttribute<?> attribute, float partialTicks) {
		Object black = HeraldView.look(attribute);
		if (black != null && EndSky.black()) {
			return black;
		}
		Object look = ArenaView.look(attribute);
		return look != null && ArenaView.site() != null ? look : value;
	}
}
