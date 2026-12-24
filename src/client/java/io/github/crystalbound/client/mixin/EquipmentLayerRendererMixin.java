package io.github.crystalbound.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.crystalbound.client.TierArmor;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Worn armor shows its tier, and the armor dyer of Cairnhold can color every armor, also one whose picture was not made for it. */
@Mixin(EquipmentLayerRenderer.class)
abstract class EquipmentLayerRendererMixin {
	@Inject(method = "renderLayers(Lnet/minecraft/client/resources/model/EquipmentClientInfo$LayerType;Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/client/model/Model;Ljava/lang/Object;Lnet/minecraft/world/item/ItemStack;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;ILnet/minecraft/resources/Identifier;II)V", at = @At("TAIL"))
	private <S> void crystalbound$tier(EquipmentClientInfo.LayerType layer, ResourceKey<EquipmentAsset> asset, Model<? super S> model, S state, ItemStack stack, PoseStack pose, SubmitNodeCollector collector,
			int light, Identifier playerTexture, int outline, int order, CallbackInfo info) {
		TierArmor.add(layer, model, state, stack, pose, collector, light, outline, order + 4);
	}

	@ModifyReturnValue(method = "getColorForLayer", at = @At("RETURN"))
	private static int crystalbound$dyed(int color, EquipmentClientInfo.Layer layer, int dye) {
		return color == -1 && dye != 0 && layer.dyeable().isEmpty() ? dye : color;
	}
}
