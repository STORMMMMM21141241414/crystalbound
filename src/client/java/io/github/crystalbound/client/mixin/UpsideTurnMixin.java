package io.github.crystalbound.client.mixin;

import io.github.crystalbound.client.UpsideView;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** The mouse goes on to do what it does on the screen while the picture is upside down. */
@Mixin(Entity.class)
abstract class UpsideTurnMixin {
	@ModifyVariable(method = "turn", at = @At("HEAD"), ordinal = 0, argsOnly = true)
	private double crystalbound$sideways(double way) {
		return crystalbound$mirrored() ? -way : way;
	}

	@ModifyVariable(method = "turn", at = @At("HEAD"), ordinal = 1, argsOnly = true)
	private double crystalbound$upwards(double way) {
		return crystalbound$mirrored() ? -way : way;
	}

	private boolean crystalbound$mirrored() {
		return UpsideView.mirrored() && (Object) this == Minecraft.getInstance().player;
	}
}
