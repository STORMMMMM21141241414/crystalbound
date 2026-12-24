package io.github.crystalbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.tier.Tier;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo.LayerType;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;

/** Lines in the color of the tier over worn armor. See tools/tiers.py for the pictures. */
public final class TierArmor {
	private static final int FRAMES = 8;
	private static final int FRAME_MILLIS = 110;

	private TierArmor() {
	}

	public static <S> void add(LayerType layer, Model<? super S> model, S state, ItemStack stack, PoseStack pose, SubmitNodeCollector collector, int light, int outline, int order) {
		Tier tier = Tier.of(stack);
		if (tier == Tier.COMMON || layer != LayerType.HUMANOID && layer != LayerType.HUMANOID_LEGGINGS) {
			return;
		}
		long now = Util.getMillis();
		String name = "textures/entity/tier/" + (layer == LayerType.HUMANOID ? "humanoid_" : "humanoid_leggings_") + tier.id() + (tier == Tier.LEGENDARY ? "_" + now / FRAME_MILLIS % FRAMES : "");
		int white = (int) (205 + 50 * Math.sin(now / 380.0));
		collector.order(order).submitModel(model, state, pose, RenderTypes.armorCutoutNoCull(Crystalbound.id(name + ".png")), tier == Tier.RARE ? light : LightCoordsUtil.FULL_BRIGHT,
				OverlayTexture.NO_OVERLAY, tier == Tier.EPIC ? ARGB.color(255, white, white, white) : -1, null, outline, null);
	}
}
