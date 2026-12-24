package io.github.crystalbound.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.crystalbound.nether.Upside;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.world.entity.Avatar;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Everybody sees who stands on the ceiling. */
@Mixin(AvatarRenderer.class)
abstract class UpsideBodyMixin {
	@ModifyReturnValue(method = "isEntityUpsideDown(Lnet/minecraft/world/entity/Avatar;)Z", at = @At("RETURN"))
	private boolean crystalbound$onCeiling(boolean turned, Avatar avatar) {
		return turned || Upside.is(avatar);
	}
}
