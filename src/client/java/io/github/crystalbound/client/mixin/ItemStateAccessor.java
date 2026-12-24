package io.github.crystalbound.client.mixin;

import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(ItemStackRenderState.class)
public interface ItemStateAccessor {
	@Accessor("layers")
	ItemStackRenderState.LayerRenderState[] crystalbound$layers();

	@Accessor("activeLayerCount")
	int crystalbound$count();
}
