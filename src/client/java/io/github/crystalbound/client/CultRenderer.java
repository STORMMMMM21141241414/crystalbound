package io.github.crystalbound.client;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.cult.Cultist;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;

/** The people of the cult. Those who lead wear another mask. */
final class CultRenderer extends MobRenderer<Cultist, CultRenderer.State, PalModel> {
	private static final double NAME_RANGE_SQUARED = 16 * 16;

	static final class State extends PalRenderState {
		boolean leads;
		boolean kneels;
	}

	private static final class Model extends PalModel {
		private final ModelPart mask;
		private final ModelPart crown;
		private final ModelPart body;
		private final ModelPart head;

		Model(ModelPart root, JsonObject json) {
			super(root, json);
			body = root.getChild("body");
			head = body.hasChild("chest") ? body.getChild("chest").getChild("head") : body.getChild("head");
			mask = head.hasChild("leader") ? head.getChild("mask") : null;
			crown = head.hasChild("leader") ? head.getChild("leader") : null;
		}

		private void turn(String part, float x, float y) {
			if (body.hasChild(part)) {
				body.getChild(part).xRot = x;
				body.getChild(part).yRot = y;
			}
		}

		@Override
		public void setupAnim(PalRenderState state) {
			super.setupAnim(state);
			if (crown != null) {
				crown.visible = ((State) state).leads;
				mask.visible = !crown.visible;
			}
			if (((State) state).kneels) {
				// Lower legs in the ground behind, the hands together and the head bowed
				body.y += 6;
				body.xRot += 0.25F;
				turn("leg_r", 1.45F, 0);
				turn("leg_l", 1.45F, 0);
				turn("arm_r", -1.15F, -0.4F);
				turn("arm_l", -1.15F, 0.4F);
				head.xRot += 0.5F;
			}
		}
	}

	private final Identifier texture;

	private CultRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, String name, JsonObject model, float shadow) {
		super(context, new Model(context.bakeLayer(layer), model), shadow);
		texture = Crystalbound.id("textures/entity/" + name + ".png");
		addLayer(new Glow(this, Crystalbound.id("textures/entity/" + name + "_glow.png")));
	}

	static void register() {
		register(ModEntities.CULTIST);
		register(ModEntities.CULT_ARCHER);
		register(ModEntities.CULT_BRUTE);
	}

	private static void register(EntityType<Cultist> type) {
		String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
		JsonObject model = PalModel.read(name);
		ModelLayerLocation layer = new ModelLayerLocation(Crystalbound.id(name), "main");
		ModelLayerRegistry.registerModelLayer(layer, () -> PalModel.layer(model));
		EntityRendererRegistry.register(type, context -> new CultRenderer(context, layer, name, model, type.getWidth() * 0.55F));
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(Cultist cultist, State state, float partialTick) {
		super.extractRenderState(cultist, state, partialTick);
		state.attack = cultist.attackProgress(partialTick);
		state.kneels = cultist.kneeling();
		state.leads = cultist.rank() != Cultist.Rank.MEMBER;
	}

	@Override
	public Identifier getTextureLocation(State state) {
		return texture;
	}

	@Override
	protected boolean shouldShowName(Cultist cultist, double distanceSquared) {
		return distanceSquared < NAME_RANGE_SQUARED && !cultist.isInvisible();
	}

	@Override
	protected Component getNameTag(Cultist cultist) {
		return Component.translatable("hud.crystalbound.name_level", cultist.getName(), cultist.palLevel()).withStyle(DangerHud.color(cultist.palLevel()));
	}

	/** Crystals and stars shine in the dark. */
	private static final class Glow extends RenderLayer<State, PalModel> {
		private final RenderType shine;

		Glow(RenderLayerParent<State, PalModel> renderer, Identifier texture) {
			super(renderer);
			shine = RenderTypes.eyes(texture);
		}

		@Override
		public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, State state, float yRot, float xRot) {
			if (!state.isInvisible) {
				collector.order(1).submitModel(getParentModel(), state, poseStack, shine, light, OverlayTexture.NO_OVERLAY, 0xFFFFFFFF, null, state.outlineColor, null);
			}
		}
	}
}
