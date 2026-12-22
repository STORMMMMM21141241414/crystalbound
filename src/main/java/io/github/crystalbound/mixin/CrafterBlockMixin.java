package io.github.crystalbound.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import io.github.crystalbound.RecipeLock;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.CrafterBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CrafterBlock.class)
abstract class CrafterBlockMixin {
	@ModifyExpressionValue(method = "dispenseFrom", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/level/block/CrafterBlock;getPotentialResults(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/crafting/CraftingInput;)Ljava/util/Optional;"))
	private Optional<RecipeHolder<CraftingRecipe>> crystalbound$lock(Optional<RecipeHolder<CraftingRecipe>> recipe,
			@Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) BlockPos pos) {
		return recipe.filter(r -> RecipeLock.allowed(level.getBlockEntity(pos), r));
	}
}
