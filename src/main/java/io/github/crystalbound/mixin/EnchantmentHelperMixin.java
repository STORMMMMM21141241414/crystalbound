package io.github.crystalbound.mixin;

import net.minecraft.world.item.enchantment.EnchantmentHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Mobs wear nothing enchanted. */
@Mixin(EnchantmentHelper.class)
abstract class EnchantmentHelperMixin {
	@Inject(method = "enchantItemFromProvider", at = @At("HEAD"), cancellable = true)
	private static void crystalbound$never(CallbackInfo info) {
		info.cancel();
	}
}
