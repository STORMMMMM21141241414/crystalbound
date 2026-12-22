package io.github.crystalbound.mixin;

import io.github.crystalbound.RecipeLock;
import java.util.Collection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Stops Minecraft from showing locked recipes in the recipe book when items are picked up. */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
	@ModifyVariable(method = "awardRecipes", at = @At("HEAD"), argsOnly = true)
	private Collection<RecipeHolder<?>> crystalbound$filter(Collection<RecipeHolder<?>> recipes) {
		return RecipeLock.filter((ServerPlayer) (Object) this, recipes);
	}
}
