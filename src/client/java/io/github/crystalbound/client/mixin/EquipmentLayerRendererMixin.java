package io.github.crystalbound.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The armor dyer of Cairnhold can color every armor, also one whose picture was not made for it. */
@Mixin(EquipmentLayerRenderer.class)
abstract class EquipmentLayerRendererMixin {
	@ModifyReturnValue(method = "getColorForLayer", at = @At("RETURN"))
	private static int crystalbound$dyed(int color, EquipmentClientInfo.Layer layer, int dye) {
		return color == -1 && dye != 0 && layer.dyeable().isEmpty() ? dye : color;
	}
}
