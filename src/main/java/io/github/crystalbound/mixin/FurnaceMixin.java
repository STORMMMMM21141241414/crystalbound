package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.crystalbound.RecipeLock;
import java.util.Optional;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractFurnaceBlockEntity.class)
abstract class FurnaceMixin {
	@ModifyExpressionValue(method = "serverTick", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/crafting/RecipeManager$CachedCheck;getRecipeFor(Lnet/minecraft/world/item/crafting/RecipeInput;Lnet/minecraft/server/level/ServerLevel;)Ljava/util/Optional;"))
	private static Optional<RecipeHolder<? extends AbstractCookingRecipe>> crystalbound$lock(
			Optional<RecipeHolder<? extends AbstractCookingRecipe>> recipe, @Local(argsOnly = true) AbstractFurnaceBlockEntity furnace) {
		return recipe.filter(r -> RecipeLock.allowed(furnace, r));
	}
}
