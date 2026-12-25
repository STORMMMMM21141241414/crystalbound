package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.village.Townsman;
import io.github.crystalbound.village.TrainingDummy;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.resources.Identifier;

/** The people and the dummies of a village. */
final class TownRenderers {
	private static final ModelLayerLocation TOWNSMAN = new ModelLayerLocation(Crystalbound.id("townsman"), "main");
	private static final ModelLayerLocation DUMMY = new ModelLayerLocation(Crystalbound.id("training_dummy"), "main");

	private TownRenderers() {
	}

	static void register() {
		ModelLayerRegistry.registerModelLayer(TOWNSMAN, () -> LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0), 64, 64));
		ModelLayerRegistry.registerModelLayer(DUMMY, TownRenderers::dummy);
		EntityRendererRegistry.register(ModEntities.TOWNSMAN, TownsmanRenderer::new);
		EntityRendererRegistry.register(ModEntities.TRAINING_DUMMY, DummyRenderer::new);
	}

	/** Straw on a post with arms of wood and a painted sack as its head. */
	private static LayerDefinition dummy() {
		MeshDefinition mesh = new MeshDefinition();
		var root = mesh.getRoot();
		root.addOrReplaceChild("foot", CubeListBuilder.create().texOffs(0, 48).addBox(-6, 22, -6, 12, 2, 12), PartPose.ZERO);
		root.addOrReplaceChild("post", CubeListBuilder.create().texOffs(48, 0).addBox(-1.5F, 8, -1.5F, 3, 14, 3), PartPose.ZERO);
		root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 18).addBox(-5, 2, -3, 10, 14, 6), PartPose.ZERO);
		root.addOrReplaceChild("arms", CubeListBuilder.create().texOffs(0, 40).addBox(-11, 4, -1.5F, 22, 3, 3), PartPose.ZERO);
		root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8), PartPose.offset(0, 2, 0));
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static final class TownsmanState extends HumanoidRenderState {
		private Townsman.Role role = Townsman.Role.HUNTER;
	}

	private static final class TownsmanRenderer extends HumanoidMobRenderer<Townsman, TownsmanState, HumanoidModel<TownsmanState>> {
		TownsmanRenderer(EntityRendererProvider.Context context) {
			super(context, new HumanoidModel<>(context.bakeLayer(TOWNSMAN)), 0.5F);
		}

		@Override
		public TownsmanState createRenderState() {
			return new TownsmanState();
		}

		@Override
		public void extractRenderState(Townsman townsman, TownsmanState state, float partialTick) {
			super.extractRenderState(townsman, state, partialTick);
			state.role = townsman.role();
		}

		@Override
		public Identifier getTextureLocation(TownsmanState state) {
			return Crystalbound.id("textures/entity/townsman/" + state.role.id() + ".png");
		}
	}

	private static final class DummyState extends LivingEntityRenderState {
		private float shake;
	}

	private static final class DummyModel extends EntityModel<DummyState> {
		private final ModelPart root;

		DummyModel(ModelPart root) {
			super(root);
			this.root = root;
		}

		@Override
		public void setupAnim(DummyState state) {
			super.setupAnim(state);
			// Its foot stays where it is.
			root.y = 24;
			root.xRot = (float) Math.sin(state.shake * 1.3) * state.shake * 0.025F;
			for (ModelPart part : root.getAllParts()) {
				if (part != root) {
					part.y -= 24;
				}
			}
		}
	}

	private static final class DummyRenderer extends MobRenderer<TrainingDummy, DummyState, DummyModel> {
		private static final Identifier TEXTURE = Crystalbound.id("textures/entity/training_dummy.png");

		DummyRenderer(EntityRendererProvider.Context context) {
			super(context, new DummyModel(context.bakeLayer(DUMMY)), 0.4F);
		}

		@Override
		public DummyState createRenderState() {
			return new DummyState();
		}

		@Override
		public void extractRenderState(TrainingDummy dummy, DummyState state, float partialTick) {
			super.extractRenderState(dummy, state, partialTick);
			state.shake = Math.max(0, dummy.hurtTime - partialTick);
		}

		@Override
		public Identifier getTextureLocation(DummyState state) {
			return TEXTURE;
		}
	}
}
