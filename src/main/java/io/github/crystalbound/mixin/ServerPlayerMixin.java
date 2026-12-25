package io.github.crystalbound.mixin;

import io.github.crystalbound.RecipeLock;
import io.github.crystalbound.herald.Keepsakes;
import java.util.Collection;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stops Minecraft from showing locked recipes in the recipe book when items are picked up. */
@Mixin(ServerPlayer.class)
abstract class ServerPlayerMixin {
	@ModifyVariable(method = "awardRecipes", at = @At("HEAD"), argsOnly = true)
	private Collection<RecipeHolder<?>> crystalbound$filter(Collection<RecipeHolder<?>> recipes) {
		return RecipeLock.filter((ServerPlayer) (Object) this, recipes);
	}

	/** Whatever somebody loses in the last fight waits at the place where they awaken. */
	@Inject(method = "drop(Lnet/minecraft/world/item/ItemStack;ZZ)Lnet/minecraft/world/entity/item/ItemEntity;", at = @At("HEAD"), cancellable = true)
	private void crystalbound$keep(ItemStack stack, boolean randomly, boolean thrower, CallbackInfoReturnable<ItemEntity> info) {
		if (Keepsakes.keep((ServerPlayer) (Object) this, stack)) {
			info.setReturnValue(null);
		}
	}
}
