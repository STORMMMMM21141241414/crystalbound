package io.github.crystalbound.mixin;

import net.minecraft.world.inventory.EnchantmentMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The table does not open, see NoEnchanting; this is for other ways to its menu. */
@Mixin(EnchantmentMenu.class)
abstract class EnchantmentMenuMixin {
	@Inject(method = "clickMenuButton", at = @At("HEAD"), cancellable = true)
	private void crystalbound$never(CallbackInfoReturnable<Boolean> info) {
		info.setReturnValue(false);
	}
}
