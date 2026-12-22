package io.github.crystalbound.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.crystalbound.ModComponents;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Whatever the second hand holds stays low, so that it does not hide the enemy. The shields of this mod are low already, by their models. */
@Mixin(ItemInHandRenderer.class)
abstract class ItemInHandRendererMixin {
	@Inject(method = "renderArmWithItem", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;I)V"))
	private void crystalbound$low(AbstractClientPlayer player, float frameInterp, float xRot, InteractionHand hand, float attack, ItemStack stack, float inverseArmHeight,
			PoseStack pose, SubmitNodeCollector collector, int light, CallbackInfo info) {
		if (hand != InteractionHand.OFF_HAND) {
			return;
		}
		boolean used = player.isUsingItem() && player.getUsedItemHand() == hand;
		if (stack.is(Items.SHIELD)) {
			pose.translate(0, used ? -0.2F : -0.14F, 0);
			pose.scale(0.85F, 0.85F, 0.85F);
		} else if (!used && !stack.has(ModComponents.SHIELD)) {
			// What is eaten or aimed with keeps its place.
			pose.translate(0, -0.06F, 0);
			pose.scale(0.7F, 0.7F, 0.7F);
		}
	}
}
