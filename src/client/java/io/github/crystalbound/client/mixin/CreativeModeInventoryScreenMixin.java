package io.github.crystalbound.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import io.github.crystalbound.gear.Accessories;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CreativeModeInventoryScreen.class)
abstract class CreativeModeInventoryScreenMixin {
	/** The creative inventory knows only the slots of Minecraft. There accessories are put on with a right click. */
	@ModifyExpressionValue(method = "selectTab", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/NonNullList;size()I", ordinal = 0))
	private int crystalbound$ownSlots(int size) {
		return Math.min(size, Accessories.FIRST_SLOT);
	}
}
