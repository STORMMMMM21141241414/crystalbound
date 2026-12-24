package io.github.crystalbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.crystalbound.tier.Tier;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.entity.state.ItemEntityRenderState;
import net.minecraft.util.ARGB;
import net.minecraft.world.entity.item.ItemEntity;

/** The light over Legendary things that lie on the ground. */
public final class TierBeam {
	private static final RenderStateDataKey<Tier> TIER = RenderStateDataKey.create(() -> "crystalbound tier");
	private static final int HEIGHT = 24;

	private TierBeam() {
	}

	public static void extract(ItemEntity entity, ItemEntityRenderState state) {
		state.setData(TIER, Tier.of(entity.getItem()));
	}

	public static void submit(ItemEntityRenderState state, PoseStack pose, SubmitNodeCollector collector) {
		if (state.getDataOrDefault(TIER, Tier.COMMON) != Tier.LEGENDARY) {
			return;
		}
		// Grows out of the ground when the item has just dropped.
		int height = (int) Math.min(HEIGHT, 1 + state.ageInTicks * 2);
		pose.pushPose();
		pose.translate(-0.5, 0, -0.5);
		BeaconRenderer.submitBeaconBeam(pose, collector, BeaconRenderer.BEAM_LOCATION, 1, state.ageInTicks % 4000, 0, height, ARGB.opaque(Tier.LEGENDARY.color), 0.045F, 0.13F);
		pose.popPose();
	}
}
