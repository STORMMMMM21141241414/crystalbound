package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.crystalbound.RecipeLock;
import java.util.Optional;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Covers the crafting table and the 2x2 grid in the inventory. */
@Mixin(CraftingMenu.class)
abstract class CraftingMenuMixin {
	@ModifyExpressionValue(method = "slotChangedCraftingGrid", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/crafting/RecipeManager;getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeType;Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/item/crafting/RecipeHolder;)Ljava/util/Optional;"))
	private static Optional<RecipeHolder<CraftingRecipe>> crystalbound$lock(Optional<RecipeHolder<CraftingRecipe>> recipe,
			@Local(argsOnly = true) Player player) {
		return recipe.filter(r -> RecipeLock.allowed(player, r));
	}
}
