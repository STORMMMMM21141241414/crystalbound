package io.github.crystalbound.mixin;

import io.github.crystalbound.forge.NoEnchanting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.EnchantRandomlyFunction;
import net.minecraft.world.level.storage.loot.functions.EnchantWithLevelsFunction;
import net.minecraft.world.level.storage.loot.functions.SetEnchantmentsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({EnchantRandomlyFunction.class, EnchantWithLevelsFunction.class, SetEnchantmentsFunction.class})
abstract class EnchantingLootMixin {
	@Inject(method = "run", at = @At("HEAD"), cancellable = true)
	private void crystalbound$instead(ItemStack stack, LootContext context, CallbackInfoReturnable<ItemStack> info) {
		ItemStack result = NoEnchanting.instead(stack, context.getRandom());
		if (!context.hasParameter(LootContextParams.ADDITIONAL_COST_COMPONENT_ALLOWED)) {
			result.remove(DataComponents.ADDITIONAL_TRADE_COST);
		}
		info.setReturnValue(result);
	}
}
