package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.entity.PalEntity;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;

/** The only place that ties entity types to models, so Blender models can replace the box models here. */
final class PalRenderers {
	private static final double NAME_RANGE_SQUARED = 16 * 16;

	private PalRenderers() {
	}

	static void register() {
		pal(ModEntities.EMBERNEWT, "embernewt", 0.4F, PalModel::embernewt);
		pal(ModEntities.MOSSBUCK, "mossbuck", 0.6F, PalModel::mossbuck);
		pal(ModEntities.SPARKWEASEL, "sparkweasel", 0.3F, PalModel::sparkweasel);
		EntityRendererRegistry.register(ModEntities.THROWN_CATCH_ITEM, ThrownItemRenderer::new);
	}

	private static void pal(EntityType<PalEntity> type, String name, float shadow, ModelLayerRegistry.TexturedLayerDefinitionProvider model) {
		ModelLayerLocation layer = new ModelLayerLocation(Crystalbound.id(name), "main");
		ModelLayerRegistry.registerModelLayer(layer, model);
		EntityRendererRegistry.register(type, context -> new Renderer(context, layer, name, shadow));
	}

	private static final class Renderer extends MobRenderer<PalEntity, PalRenderState, PalModel> {
		private final Identifier texture;

		Renderer(EntityRendererProvider.Context context, ModelLayerLocation layer, String name, float shadow) {
			super(context, new PalModel(context.bakeLayer(layer)), shadow);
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
			Component label = Component.translatable("hud.crystalbound.name_level", pal.getName(), pal.palLevel());
			return pal.isTame() ? label : label.copy().withStyle(DangerHud.color(pal.palLevel()));
		}
	}
}
