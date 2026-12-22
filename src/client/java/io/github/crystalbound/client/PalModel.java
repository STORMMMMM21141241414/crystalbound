package io.github.crystalbound.client;

import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** Box models of all species. Texture offsets match tools/make_textures.py. */
final class PalModel extends QuadrupedModel<PalRenderState> {
	private final ModelPart tail;

	PalModel(ModelPart root) {
		super(root);
		tail = body.getChild("tail");
	}

	static LayerDefinition embernewt() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-4, -2.5F, -5, 8, 5, 10)
				.texOffs(8, 26).addBox(-1, -4.5F, -4, 2, 2, 8), PartPose.offset(0, 19.5F, 0));
		body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(24, 15).addBox(-1.5F, -1.5F, 0, 3, 3, 8)
				.texOffs(46, 15).addBox(-1.5F, -4.5F, 6, 3, 4, 3), PartPose.offset(0, 0, 4.5F));
		root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 15).addBox(-3.5F, -3, -5, 7, 5, 5), PartPose.offset(0, 18.5F, -4.5F));
		legs(root, CubeListBuilder.create().texOffs(0, 26).addBox(-1, 0, -1, 2, 3, 2), 3.5F, 21, 3.5F);
		return LayerDefinition.create(mesh, 64, 64);
	}

	static LayerDefinition mossbuck() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-5, -5, -8, 10, 10, 16)
				.texOffs(0, 40).addBox(-5.5F, -6, -6.5F, 11, 3, 13), PartPose.offset(0, 10.5F, 0));
		body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(48, 28).addBox(-2, -1, 0, 4, 3, 3), PartPose.offset(0, -2, 7.5F));
		PartDefinition head = root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 26).addBox(-3, -5, -6, 6, 7, 7)
				.texOffs(48, 28).addBox(-2, -1, -8, 4, 3, 3), PartPose.offset(0, 7, -8));
		for (int side : new int[] {-1, 1}) {
			head.addOrReplaceChild(side < 0 ? "right_antler" : "left_antler", CubeListBuilder.create()
					.texOffs(38, 26).addBox(-0.5F, -8, -0.5F, 1, 8, 1)
					.texOffs(42, 26).addBox(side < 0 ? -4 : 0, -5, -0.5F, 4, 1, 1),
					PartPose.offsetAndRotation(side * 2, -5, -2, -0.2F, 0, side * 0.4F));
		}
		legs(root, CubeListBuilder.create().texOffs(26, 26).addBox(-1.5F, 0, -1.5F, 3, 9, 3), 3.4F, 15, 6);
		return LayerDefinition.create(mesh, 64, 64);
	}

	static LayerDefinition sparkweasel() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create()
				.texOffs(0, 0).addBox(-2.5F, -2.5F, -7, 5, 5, 14), PartPose.offset(0, 18.5F, 0));
		PartDefinition tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
				.texOffs(0, 28).addBox(-1, -1, 0, 2, 2, 6), PartPose.offsetAndRotation(0, -1, 6.5F, 0.9F, 0, 0));
		PartDefinition middle = tail.addOrReplaceChild("middle", CubeListBuilder.create()
				.texOffs(16, 28).addBox(-1, -1, 0, 2, 2, 6), PartPose.offsetAndRotation(0, 0, 5.5F, -1.5F, 0, 0));
		middle.addOrReplaceChild("tip", CubeListBuilder.create()
				.texOffs(32, 28).addBox(-1.5F, -1.5F, 0, 3, 3, 6), PartPose.offsetAndRotation(0, 0, 5.5F, 1.7F, 0, 0));
		root.addOrReplaceChild("head", CubeListBuilder.create()
				.texOffs(0, 19).addBox(-2.5F, -2.5F, -5, 5, 4, 5)
				.texOffs(20, 19).addBox(-2.5F, -4.5F, -1.5F, 2, 2, 1)
				.texOffs(20, 19).addBox(0.5F, -4.5F, -1.5F, 2, 2, 1), PartPose.offset(0, 17.5F, -6.5F));
		legs(root, CubeListBuilder.create().texOffs(26, 19).addBox(-1, 0, -1, 2, 4, 2), 1.6F, 20, 5);
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static void legs(PartDefinition root, CubeListBuilder leg, float x, float y, float z) {
		root.addOrReplaceChild("right_front_leg", leg, PartPose.offset(-x, y, -z));
		root.addOrReplaceChild("left_front_leg", leg, PartPose.offset(x, y, -z));
		root.addOrReplaceChild("right_hind_leg", leg, PartPose.offset(-x, y, z));
		root.addOrReplaceChild("left_hind_leg", leg, PartPose.offset(x, y, z));
	}

	@Override
	public void setupAnim(PalRenderState state) {
		super.setupAnim(state);
		float time = state.ageInTicks;
		float breath = Mth.sin(time * 0.1F);
		body.y += breath * 0.15F;
		head.y += breath * 0.2F;
		tail.yRot += Mth.sin(time * 0.12F) * 0.25F + Mth.cos(state.walkAnimationPos * 0.6662F) * 0.5F * state.walkAnimationSpeed;
		// Attack: pull back, then lunge forward.
		float lunge = Mth.sin(state.attack * Mth.PI * 2);
		head.z += lunge * 2.5F;
		body.z += lunge;
		if (state.attack > 0) {
			head.xRot += Mth.sin(state.attack * Mth.PI) * 0.5F;
		}
	}
}
