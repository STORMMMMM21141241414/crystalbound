package io.github.crystalbound.client;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.boss.MorthaneFight;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.boss.MorrowickFight;
import io.github.crystalbound.boss.StoryFight;
import io.github.crystalbound.boss.VhoorFight;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** Draws every boss: its model, and what shines on it. */
final class BossRenderer extends MobRenderer<Boss, BossRenderState, BossModel> {
	/** Wings, tail and the sun reach far beyond the hitbox. */
	private static final double REACH = 14;
	/** Those of the story are 14 to 31 blocks tall. */
	private static final double STORY_REACH = 32;
	/** Ticks until such a boss shines after it stood in the dark. */
	private static final float LIGHTING = 25;

	private final Identifier texture;
	private final float scale;

	static void register() {
		for (BossKind kind : BossKind.values()) {
			register(kind);
		}
		EntityRendererRegistry.register(ModEntities.BOSS_PART, NoopRenderer::new);
	}

	private static void register(BossKind kind) {
		JsonObject model = PalModel.read(kind.id());
		ModelLayerLocation layer = new ModelLayerLocation(Crystalbound.id(kind.id()), "main");
		ModelLayerRegistry.registerModelLayer(layer, () -> PalModel.layer(model));
		EntityRendererRegistry.register(ModEntities.boss(kind), context -> new BossRenderer(context, layer, model, kind));
	}

	private BossRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, JsonObject model, BossKind kind) {
		super(context, new BossModel(context.bakeLayer(layer), model, kind), 3);
		scale = kind.scale;
		texture = Crystalbound.id("textures/entity/" + kind.id() + ".png");
		addLayer(new Glow(this, Crystalbound.id("textures/entity/" + kind.id() + "_glow.png")));
	}

	@Override
	public BossRenderState createRenderState() {
		return new BossRenderState();
	}

	@Override
	public void extractRenderState(Boss boss, BossRenderState state, float partialTick) {
		super.extractRenderState(boss, state, partialTick);
		state.ageInTicks = boss.age(partialTick);
		state.move = boss.move();
		state.mirrored = boss.mirrored();
		state.moveTime = boss.moveTime(partialTick);
		state.previousMove = boss.previousMove();
		state.previousMirrored = boss.previousMirrored();
		state.previousMoveTime = boss.previousMoveTime(partialTick);
		state.enraged = boss.enraged();
		state.form = boss.form();
		state.health = boss.getHealth() / boss.getMaxHealth();
		state.lit = boss.bossKind().story() && state.move.ordinal() == BossMove.AWAKEN ? BossIntro.during(state.moveTime, StoryFight.STILL, LIGHTING) : 1;
		if (boss.bossKind().nether()) {
			// Dark creatures in dark halls would hardly be seen.
			state.lightCoords = LightCoordsUtil.pack(Math.max(11, LightCoordsUtil.block(state.lightCoords)), LightCoordsUtil.sky(state.lightCoords));
		}
		// It dies in its own animation, without tipping over and without turning red.
		state.hasRedOverlay = boss.hurtTime > 0 && boss.deathTime == 0 && state.move.ordinal() != BossMove.DEATH;
		state.deathTime = 0;
		if (state.form == Boss.UNSEEN || boss.bossKind() == BossKind.VHOOR && state.form == VhoorFight.HIDDEN || boss.bossKind() == BossKind.MORROWICK && state.form == MorrowickFight.HIDDEN || boss.bossKind() == BossKind.MORTHANE && state.form == MorthaneFight.HIDDEN) {
			state.isInvisible = true;
			state.isInvisibleToPlayer = true;
		}
		// Whoever comes out of the ground is only there once it has been put below it.
		if (state.move.ordinal() == BossMove.AWAKEN && state.move.airborne() && boss.tickCount < 6) {
			state.isInvisible = true;
			state.isInvisibleToPlayer = true;
		}
	}

	@Override
	protected void scale(BossRenderState state, PoseStack poseStack) {
		poseStack.scale(scale, scale, scale);
	}

	/** Only an outline against the stars until it awakens. */
	@Override
	protected int getModelTint(BossRenderState state) {
		float light = 0.1F + 0.9F * state.lit;
		return ARGB.colorFromFloat(1, light, light, light);
	}

	@Override
	public Identifier getTextureLocation(BossRenderState state) {
		return texture;
	}

	@Override
	protected AABB getBoundingBoxForCulling(Boss boss) {
		return boss.getBoundingBox().inflate(boss.bossKind().story() ? STORY_REACH : REACH);
	}

	/** The boss bar shows the name. */
	@Override
	protected boolean shouldShowName(Boss boss, double distanceSquared) {
		return false;
	}

	/** Fire, lightning, lanterns and eyes shine in the dark. Above normal brightness their light is added on top once more. */
	private static final class Glow extends RenderLayer<BossRenderState, BossModel> {
		private static final float NORMAL = 0.7F;

		private final RenderType shine;
		private final RenderType flare;

		Glow(RenderLayerParent<BossRenderState, BossModel> renderer, Identifier texture) {
			super(renderer);
			shine = RenderTypes.eyes(texture);
			flare = RenderTypes.energySwirl(texture, 0, 0);
		}

		@Override
		public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, BossRenderState state, float yRot, float xRot) {
			if (state.isInvisible) {
				return;
			}
			float glow = getParentModel().glow(state) * state.lit;
			float alpha = Mth.clamp(glow * NORMAL, 0, 1);
			if (alpha > 0.01F) {
				submit(poseStack, collector, 1, shine, light, state, ARGB.colorFromFloat(alpha, 1, 1, 1));
			}
			float extra = Mth.clamp((glow - 1) / 4, 0, 0.8F);
			if (extra > 0.01F) {
				submit(poseStack, collector, 2, flare, light, state, ARGB.colorFromFloat(1, extra, extra, extra));
			}
		}

		private void submit(PoseStack poseStack, SubmitNodeCollector collector, int order, RenderType type, int light, BossRenderState state, int color) {
			collector.order(order)
					.submitModel(getParentModel(), state, poseStack, type, light, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor, null);
		}
	}
}
