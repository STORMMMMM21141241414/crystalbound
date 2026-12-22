package io.github.crystalbound.client;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.boss.DragonBoss;
import io.github.crystalbound.boss.DragonKind;
import io.github.crystalbound.boss.DragonMove;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.phys.AABB;

final class DragonRenderer extends MobRenderer<DragonBoss, DragonRenderState, DragonModel> {
	/** Wings, tail and the sun reach far beyond the hitbox. */
	private static final double REACH = 14;

	private final Identifier texture;

	static void register() {
		register(ModEntities.SOLARETH, DragonKind.SOLARETH);
		register(ModEntities.NOCTYRR, DragonKind.NOCTYRR);
	}

	private static void register(EntityType<DragonBoss> type, DragonKind kind) {
		JsonObject model = PalModel.read(kind.id());
		ModelLayerLocation layer = new ModelLayerLocation(Crystalbound.id(kind.id()), "main");
		ModelLayerRegistry.registerModelLayer(layer, () -> PalModel.layer(model));
		EntityRendererRegistry.register(type, context -> new DragonRenderer(context, layer, model, kind));
	}

	private DragonRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, JsonObject model, DragonKind kind) {
		super(context, new DragonModel(context.bakeLayer(layer), model, kind), 3);
		texture = Crystalbound.id("textures/entity/" + kind.id() + ".png");
		addLayer(new Glow(this, Crystalbound.id("textures/entity/" + kind.id() + "_glow.png")));
	}

	@Override
	public DragonRenderState createRenderState() {
		return new DragonRenderState();
	}

	@Override
	public void extractRenderState(DragonBoss dragon, DragonRenderState state, float partialTick) {
		super.extractRenderState(dragon, state, partialTick);
		state.move = dragon.move();
		state.mirrored = dragon.mirrored();
		state.moveTime = dragon.moveTime(partialTick);
		state.previousMove = dragon.previousMove();
		state.previousMirrored = dragon.previousMirrored();
		state.previousMoveTime = dragon.previousMoveTime(partialTick);
		state.enraged = dragon.enraged();
		// It dies in its own animation, without tipping over and without turning red.
		state.hasRedOverlay = dragon.hurtTime > 0 && dragon.deathTime == 0 && state.move != DragonMove.DEATH;
		state.deathTime = 0;
	}

	@Override
	protected void scale(DragonRenderState state, PoseStack poseStack) {
		poseStack.scale(DragonKind.SCALE, DragonKind.SCALE, DragonKind.SCALE);
	}

	@Override
	public Identifier getTextureLocation(DragonRenderState state) {
		return texture;
	}

	@Override
	protected AABB getBoundingBoxForCulling(DragonBoss dragon) {
		return dragon.getBoundingBox().inflate(REACH);
	}

	/** The boss bar shows the name. */
	@Override
	protected boolean shouldShowName(DragonBoss dragon, double distanceSquared) {
		return false;
	}

	/** Fire, lightning and eyes shine in the dark. Above normal brightness their light is added on top once more. */
	private static final class Glow extends RenderLayer<DragonRenderState, DragonModel> {
		private static final float NORMAL = 0.7F;

		private final RenderType shine;
		private final RenderType flare;

		Glow(RenderLayerParent<DragonRenderState, DragonModel> renderer, Identifier texture) {
			super(renderer);
			shine = RenderTypes.eyes(texture);
			flare = RenderTypes.energySwirl(texture, 0, 0);
		}

		@Override
		public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, DragonRenderState state, float yRot, float xRot) {
			if (state.isInvisible) {
				return;
			}
			float glow = getParentModel().glow(state);
			float alpha = Mth.clamp(glow * NORMAL, 0, 1);
			if (alpha > 0.01F) {
				submit(poseStack, collector, 1, shine, light, state, ARGB.colorFromFloat(alpha, 1, 1, 1));
			}
			float extra = Mth.clamp((glow - 1) / 4, 0, 0.8F);
			if (extra > 0.01F) {
				submit(poseStack, collector, 2, flare, light, state, ARGB.colorFromFloat(1, extra, extra, extra));
			}
		}

		private void submit(PoseStack poseStack, SubmitNodeCollector collector, int order, RenderType type, int light, DragonRenderState state, int color) {
			collector.order(order)
					.submitModel(getParentModel(), state, poseStack, type, light, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor, null);
		}
	}
}
