package io.github.crystalbound.client.mixin;

import io.github.crystalbound.client.TierLooks;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The look of the tiers, wherever an item is seen. */
@Mixin(ItemModelResolver.class)
abstract class ItemModelResolverMixin {
	@Inject(method = "appendItemLayers", at = @At("TAIL"))
	private void crystalbound$tier(ItemStackRenderState output, ItemStack item, ItemDisplayContext context, Level level, ItemOwner owner, int seed, CallbackInfo info) {
		TierLooks.add(output, item);
	}
}
