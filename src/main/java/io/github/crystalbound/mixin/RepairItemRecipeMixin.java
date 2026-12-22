package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import io.github.crystalbound.forge.Reinforced;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Crafting two worn items together would throw their steps away. */
@Mixin(RepairItemRecipe.class)
abstract class RepairItemRecipeMixin {
	@ModifyReturnValue(method = "canCombine", at = @At("RETURN"))
	private static boolean crystalbound$keepSteps(boolean possible, ItemStack first, ItemStack second) {
		return possible && Reinforced.steps(first) == 0 && Reinforced.steps(second) == 0;
	}
}
