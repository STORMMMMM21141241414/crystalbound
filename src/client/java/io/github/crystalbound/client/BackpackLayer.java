package io.github.crystalbound.client;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.pack.Backpack;
import io.github.crystalbound.pack.BackpackItem;
import io.github.crystalbound.pack.Backpacks;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.player.AvatarRenderer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Avatar;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** The worn backpack on the player's back, over armour, a cape and folded wings. The models come from tools/packs.py. */
public final class BackpackLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	private static final RenderStateDataKey<Backpack> WORN = RenderStateDataKey.create(() -> "crystalbound backpack");
	private static final Identifier STRAPS_TEXTURE = Crystalbound.id("textures/entity/backpack/straps.png");
	private static final float PIXEL = 1 / 16F;

	private final Map<Backpack, ModelPart> packs = new EnumMap<>(Backpack.class);
	private final Map<Backpack, ModelPart> straps = new EnumMap<>(Backpack.class);
	private final Map<Backpack, ModelPart> wideStraps = new EnumMap<>(Backpack.class);

	private BackpackLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent, EntityModelSet models) {
		super(parent);
		for (Backpack kind : Backpack.values()) {
			packs.put(kind, models.bakeLayer(layer(kind, "main")));
			straps.put(kind, models.bakeLayer(layer(kind, "straps")));
			wideStraps.put(kind, models.bakeLayer(layer(kind, "wide_straps")));
		}
	}

	private static ModelLayerLocation layer(Backpack kind, String name) {
		return new ModelLayerLocation(Crystalbound.id("backpack/" + kind.id()), name);
	}

	static void register() {
		for (Backpack kind : Backpack.values()) {
			JsonObject model = PalModel.read("pack_models", kind.id());
			ModelLayerRegistry.registerModelLayer(layer(kind, "main"), () -> PalModel.layer(model));
			ModelLayerRegistry.registerModelLayer(layer(kind, "straps"), () -> straps(kind, 0.36F));
			ModelLayerRegistry.registerModelLayer(layer(kind, "wide_straps"), () -> straps(kind, 1.08F));
		}
		LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, context) -> {
			if (renderer instanceof AvatarRenderer<?> avatar) {
				helper.register(new BackpackLayer(avatar, context.getModelSet()));
			}
		});
	}

	/** Around the body like a second jacket. */
	private static LayerDefinition straps(Backpack kind, float distance) {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("straps", CubeListBuilder.create().texOffs(0, kind.ordinal() * 16)
				.addBox(-4, 0, -2, 8, 12, 4, new CubeDeformation(distance)), PartPose.ZERO);
		return LayerDefinition.create(mesh, 64, 128);
	}

	public static void extract(Avatar entity, AvatarRenderState state) {
		// Only the player's own is known, which is all there is in single player.
		Backpack kind = entity instanceof Player player && !player.isSpectator() && Backpacks.worn(player).getItem() instanceof BackpackItem item ? item.kind() : null;
		state.setData(WORN, kind);
		if (kind != null) {
			state.capeLean = Math.min(state.capeLean, 12);
			state.capeLean2 = 0;
			state.capeFlap = -4 - state.capeLean / 2;
		}
	}

	@Override
	public void submit(PoseStack pose, SubmitNodeCollector collector, int light, AvatarRenderState state, float yRot, float xRot) {
		Backpack kind = state.getData(WORN);
		if (kind == null || state.isInvisible) {
			return;
		}
		boolean wings = state.chestEquipment.has(DataComponents.GLIDER);
		boolean armour = !wings && isArmour(state.chestEquipment);
		boolean cape = !wings && state.showCape && state.skin.cape() != null;
		pose.pushPose();
		getParentModel().body.translateAndRotate(pose);
		int overlay = OverlayTexture.NO_OVERLAY;
		collector.submitModelPart((armour ? wideStraps : straps).get(kind), pose, RenderTypes.entityCutout(STRAPS_TEXTURE), light, overlay, null);
		float back = wings ? 3 : (armour ? 1 : 0.3F) + (cape ? 1.2F : 0);
		pose.translate(0, 0, back * PIXEL);
		if (wings && !state.isFallFlying) {
			// Folded wings spread towards the ground.
			pose.mulPose(Axis.XP.rotation(0.2F));
		}
		collector.submitModelPart(packs.get(kind), pose, RenderTypes.entityCutout(Crystalbound.id("textures/entity/backpack/" + kind.id() + ".png")), light, overlay, null);
		pose.popPose();
	}

	private static boolean isArmour(ItemStack stack) {
		var equippable = stack.get(DataComponents.EQUIPPABLE);
		return equippable != null && equippable.slot() == EquipmentSlot.CHEST && equippable.assetId().isPresent();
	}
}
