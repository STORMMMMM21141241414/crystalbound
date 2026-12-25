package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.nether.AshMerchant;
import io.github.crystalbound.nether.NetherPlaces;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderers;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.WitherSkeletonRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import org.joml.Vector4f;

/** What the Nether of this mod looks like: its people, and the fog in which Morthane hunts. */
public final class NetherView {
	private static final float SPEED = 1 / 60F;
	/** From here to there everything goes into the fog. */
	private static final float NEAR = 3;
	private static final float FAR = 17;
	private static final Vector4f COLOR = new Vector4f(0.36F, 0.33F, 0.3F, 1);

	private static float before;
	private static float now;

	private NetherView() {
	}

	static void register() {
		EntityRenderers.register(NetherPlaces.GHOST, GhostRenderer::new);
		EntityRenderers.register(NetherPlaces.TOLL_GUARD, WitherSkeletonRenderer::new);
		UpsideView.register();
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			before = now;
			boolean hunted = false;
			if (client.level != null && client.player != null) {
				for (var entity : client.level.entitiesForRendering()) {
					hunted |= entity instanceof Boss boss && boss.bossKind() == BossKind.MORTHANE && !boss.waiting() && !boss.isDeadOrDying() && boss.distanceToSqr(client.player) < 60 * 60;
				}
			}
			now = client.level == null ? 0 : Mth.clamp(now + (hunted ? SPEED : -SPEED), 0, 1);
		});
	}

	/** Called whenever the fog of the picture is worked out. */
	public static void fog(FogData fog, float partialTick) {
		float thick = Mth.lerp(partialTick, before, now);
		if (thick > 0) {
			fog.environmentalStart = Mth.lerp(thick, fog.environmentalStart, NEAR);
			fog.environmentalEnd = Mth.lerp(thick, Math.min(fog.environmentalEnd, 160), FAR);
			fog.color = new Vector4f(fog.color).lerp(COLOR, thick);
		}
	}

	/** The merchant of the caravan. One can look through him. */
	private static final class GhostRenderer extends HumanoidMobRenderer<AshMerchant, HumanoidRenderState, HumanoidModel<HumanoidRenderState>> {
		private static final Identifier TEXTURE = Crystalbound.id("textures/entity/ash_merchant.png");

		GhostRenderer(EntityRendererProvider.Context context) {
			super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0);
		}

		@Override
		public HumanoidRenderState createRenderState() {
			return new HumanoidRenderState();
		}

		@Override
		public Identifier getTextureLocation(HumanoidRenderState state) {
			return TEXTURE;
		}

		@Override
		protected RenderType getRenderType(HumanoidRenderState state, boolean visible, boolean ghost, boolean glowing) {
			return RenderTypes.entityTranslucent(TEXTURE);
		}

		@Override
		protected int getModelTint(HumanoidRenderState state) {
			return ARGB.colorFromFloat(0.55F + 0.12F * Mth.sin(state.ageInTicks * 0.08F), 1, 1, 1);
		}
	}
}
