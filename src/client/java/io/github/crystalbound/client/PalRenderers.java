package io.github.crystalbound.client;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.boss.FallenKnight;
import io.github.crystalbound.boss.PaperCopy;
import io.github.crystalbound.boss.Sporeling;
import io.github.crystalbound.nether.NetherCreatures;
import io.github.crystalbound.entity.Habitat;
import io.github.crystalbound.entity.PalEntity;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;

/** The only place that ties entity types to models. */
final class PalRenderers {
	private static final double NAME_RANGE_SQUARED = 16 * 16;

	private PalRenderers() {
	}

	static void register() {
		ModEntities.PALS.forEach(PalRenderers::pal);
		JsonObject model = PalModel.read("sporeling");
		ModelLayerLocation layer = new ModelLayerLocation(Crystalbound.id("sporeling"), "main");
		ModelLayerRegistry.registerModelLayer(layer, () -> PalModel.layer(model));
		EntityRendererRegistry.register(ModEntities.SPORELING, context -> new SporelingRenderer(context, layer, model));
		JsonObject copy = PalModel.read("paper_copy");
		ModelLayerLocation paper = new ModelLayerLocation(Crystalbound.id("paper_copy"), "main");
		ModelLayerRegistry.registerModelLayer(paper, () -> PalModel.layer(copy));
		EntityRendererRegistry.register(ModEntities.PAPER_COPY, context -> new CopyRenderer(context, paper, copy));
		EntityRendererRegistry.register(ModEntities.ARENA_THING, ArenaThingRenderer::new);
		grave(ModEntities.SHED_SKIN, 3.3F, 0, false);
		grave(ModEntities.OPEN_GRAVE, 1.05F, 0, false);
		grave(ModEntities.FALLEN_KNIGHT, 1, FallenKnight.CLIMB, true);
		grave(NetherCreatures.VAT_SLIME, 1, 0, true);
		grave(NetherCreatures.ROOT_HOUND, 1, 0, true);
	}

	private static <T extends Mob> void grave(EntityType<T> type, float size, int climb, boolean walks) {
		String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
		JsonObject model = PalModel.read(name);
		ModelLayerLocation layer = new ModelLayerLocation(Crystalbound.id(name), "main");
		ModelLayerRegistry.registerModelLayer(layer, () -> PalModel.layer(model));
		EntityRendererRegistry.register(type, context -> new GraveRenderer<T>(context, layer, name, model, size, climb, walks));
	}

	private static void pal(EntityType<PalEntity> type) {
		String name = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
		JsonObject model = PalModel.read(name);
		ModelLayerLocation layer = new ModelLayerLocation(Crystalbound.id(name), "main");
		ModelLayerRegistry.registerModelLayer(layer, () -> PalModel.layer(model));
		EntityRendererRegistry.register(type, context -> new Renderer(context, layer, name, model, type.getWidth() * 0.55F));
	}

	private static final class Renderer extends MobRenderer<PalEntity, PalRenderState, PalModel> {
		private final Identifier texture;

		Renderer(EntityRendererProvider.Context context, ModelLayerLocation layer, String name, JsonObject model, float shadow) {
			super(context, new PalModel(context.bakeLayer(layer), model), shadow);
			texture = Crystalbound.id("textures/entity/" + name + ".png");
		}

		@Override
		public PalRenderState createRenderState() {
			return new PalRenderState();
		}

		@Override
		public void extractRenderState(PalEntity pal, PalRenderState state, float partialTick) {
			super.extractRenderState(pal, state, partialTick);
			state.attack = pal.attackProgress(partialTick);
			state.swimming = pal.isInWater() && pal.habitat() == Habitat.WATER;
		}

		@Override
		public Identifier getTextureLocation(PalRenderState state) {
			return texture;
		}

		@Override
		protected boolean shouldShowName(PalEntity pal, double distanceSquared) {
			return distanceSquared < NAME_RANGE_SQUARED && !pal.isInvisible();
		}

		@Override
		protected Component getNameTag(PalEntity pal) {
			return Component.translatable("hud.crystalbound.name_level", pal.getName(), pal.palLevel()).withStyle(DangerHud.color(pal.palLevel()));
		}
	}

	private static final class SporelingRenderer extends MobRenderer<Sporeling, PalRenderState, PalModel> {
		private static final Identifier TEXTURE = Crystalbound.id("textures/entity/sporeling.png");

		SporelingRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, JsonObject model) {
			super(context, new PalModel(context.bakeLayer(layer), model), 0.5F);
		}

		@Override
		public PalRenderState createRenderState() {
			return new PalRenderState();
		}

		@Override
		public void extractRenderState(Sporeling child, PalRenderState state, float partialTick) {
			super.extractRenderState(child, state, partialTick);
			state.dream = child.dream();
		}

		/** What is only dreamt casts no shadow. */
		@Override
		protected float getShadowRadius(PalRenderState state) {
			return state.dream ? 0 : super.getShadowRadius(state);
		}

		@Override
		public Identifier getTextureLocation(PalRenderState state) {
			return TEXTURE;
		}
	}

	/** An open grave, and the knights that climb out of it. */
	private static final class GraveRenderer<T extends Mob> extends MobRenderer<T, PalRenderState, PalModel> {
		private final Identifier texture;
		private final float size;
		private final int climb;

		GraveRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, String name, JsonObject model, float size, int climb, boolean shadow) {
			super(context, new PalModel(context.bakeLayer(layer), model), shadow ? 0.5F : 0);
			this.size = size;
			this.climb = climb;
			texture = Crystalbound.id("textures/entity/" + name + ".png");
			RenderType shine = RenderTypes.eyes(Crystalbound.id("textures/entity/" + name + "_glow.png"));
			addLayer(new EyesLayer<>(this) {
				@Override
				public RenderType renderType() {
					return shine;
				}
			});
		}

		@Override
		public PalRenderState createRenderState() {
			return new PalRenderState();
		}

		@Override
		public void extractRenderState(T mob, PalRenderState state, float partialTick) {
			super.extractRenderState(mob, state, partialTick);
			state.attack = mob.getAttackAnim(partialTick);
			state.breathes = mob instanceof io.github.crystalbound.boss.ShedSkin skin && skin.real();
		}

		@Override
		protected float getShadowRadius(PalRenderState state) {
			return state.breathes ? 3 : super.getShadowRadius(state);
		}

		@Override
		protected void scale(PalRenderState state, PoseStack pose) {
			float t = Math.min(1, state.ageInTicks / 6);
			if (state.breathes) {
				float breath = (float) Math.sin(state.ageInTicks * 0.16F);
				pose.scale(1 + 0.035F * breath, 1 + 0.02F * breath, 1 + 0.035F * breath);
			}
			pose.scale(size, climb == 0 ? size * t : size, size);
			if (state.ageInTicks < climb) {
				// Comes up slowly at first.
				float below = 1 - state.ageInTicks / climb;
				pose.translate(0, 2.1F * below * (2 - below), 0);
			}
		}

		@Override
		public Identifier getTextureLocation(PalRenderState state) {
			return texture;
		}
	}

	/** Unfolds out of a sheet that is seen from its edge. */
	private static final class CopyRenderer extends MobRenderer<PaperCopy, PalRenderState, PalModel> {
		private static final Identifier TEXTURE = Crystalbound.id("textures/entity/paper_copy.png");
		private static final float SIZE = 1.5F;

		CopyRenderer(EntityRendererProvider.Context context, ModelLayerLocation layer, JsonObject model) {
			super(context, new PalModel(context.bakeLayer(layer), model), 0.6F);
		}

		@Override
		public PalRenderState createRenderState() {
			return new PalRenderState();
		}

		@Override
		protected void scale(PalRenderState state, PoseStack pose) {
			float open = Mth.clamp(state.ageInTicks / 8, 0.05F, 1);
			pose.scale(SIZE * open, SIZE * (0.4F + 0.6F * open), SIZE);
		}

		@Override
		public Identifier getTextureLocation(PalRenderState state) {
			return TEXTURE;
		}
	}
}
