package io.github.crystalbound.client.mixin;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.city.CityItems;
import io.github.crystalbound.client.BackpackLayer;
import io.github.crystalbound.client.DashLook;
import io.github.crystalbound.guild.Guild;
import net.fabricmc.fabric.api.attachment.v1.AttachmentTarget;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.core.ClientAsset;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The Hunter's Cloak hangs in the place of a cape, over the armour. A backpack presses it flat. Also takes over how a dodge looks. */
@Mixin(AvatarRenderer.class)
abstract class AvatarRendererMixin {
	@Unique
	private static final ClientAsset.Texture CLOAK = new ClientAsset.ResourceTexture(Crystalbound.id("entity/hunters_cloak"));
	@Unique
	private static final ClientAsset.Texture GOLDEN = new ClientAsset.ResourceTexture(Crystalbound.id("entity/golden_cloak"));

	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
	private void crystalbound$cloak(Avatar entity, AvatarRenderState state, float partialTick, CallbackInfo info) {
		boolean golden = ((AttachmentTarget) entity).getAttachedOrElse(CityItems.GOLDEN, false);
		if (golden || ((AttachmentTarget) entity).getAttachedOrElse(Guild.CLOAKED, false)) {
			state.skin = new PlayerSkin(state.skin.body(), golden ? GOLDEN : CLOAK, state.skin.elytra(), state.skin.model(), state.skin.secure());
			state.showCape = true;
		}
		BackpackLayer.extract(entity, state);
		DashLook.extract(entity, state, partialTick);
	}
}
