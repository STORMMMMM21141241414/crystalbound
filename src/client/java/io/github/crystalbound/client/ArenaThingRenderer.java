package io.github.crystalbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.crystalbound.boss.ArenaThing;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Draws an {@link ArenaThing} out of the blocks it is made of. */
final class ArenaThingRenderer extends EntityRenderer<ArenaThing, ArenaThingRenderer.State> {
	static final class State extends EntityRenderState {
		private ArenaThing.Piece[] pieces;
		private final Map<BlockState, BlockModelRenderState> models = new HashMap<>();
		private float yaw;
		private float pitch;
		private float size;
		private float shake;
		private boolean spins;
		private boolean pulses;
		private boolean lit;
	}

	private final BlockModelResolver resolver;
	private final BlockDisplayContext context = BlockDisplayContext.create();

	ArenaThingRenderer(EntityRendererProvider.Context context) {
		super(context);
		resolver = context.getBlockModelResolver();
	}

	/** Some are far larger than what can be struck of them. */
	@Override
	protected AABB getBoundingBoxForCulling(ArenaThing thing) {
		return super.getBoundingBoxForCulling(thing).inflate(thing.look() == ArenaThing.Look.WATER || thing.look() == ArenaThing.Look.PAGE ? 45 : 3);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(ArenaThing thing, State s, float partialTick) {
		super.extractRenderState(thing, s, partialTick);
		ArenaThing.Look look = thing.look();
		s.pieces = look.moods[Math.floorMod(thing.mood(), look.moods.length)];
		s.yaw = Mth.rotLerp(partialTick, thing.yRotO, thing.getYRot());
		// A page turns by half a circle, which is more than an entity can look up.
		s.pitch = Mth.lerp(partialTick, thing.xRotO, thing.getXRot()) * (look == ArenaThing.Look.PAGE ? 2 : 1);
		// Grows out of nothing.
		s.size = look == ArenaThing.Look.WATER || look == ArenaThing.Look.TOWER || look == ArenaThing.Look.PAGE ? thing.size() : thing.size() * Math.min(1, 0.15F + (thing.tickCount + partialTick) / 8);
		s.shake = thing.hurtTime > 0 ? thing.hurtTime - partialTick : 0;
		s.spins = look == ArenaThing.Look.BEAD || look == ArenaThing.Look.SHELL || look == ArenaThing.Look.BUBBLE;
		s.pulses = look == ArenaThing.Look.HEART;
		s.lit = switch (look) {
			case STAG, WORD, ORDER, BELLY, HEART, DART, BUBBLE, PORTRAIT, SCALES -> true;
			case STAR -> thing.mood() == 0;
			case GONG, KNOT, MIRROR, ROD -> thing.mood() == 1;
			default -> false;
		};
		s.models.clear();
		for (ArenaThing.Piece piece : s.pieces) {
			s.models.computeIfAbsent(piece.state(), state -> {
				BlockModelRenderState model = new BlockModelRenderState();
				resolver.update(model, state, context);
				return model;
			});
		}
	}

	@Override
	public void submit(State s, PoseStack pose, SubmitNodeCollector nodes, CameraRenderState camera) {
		super.submit(s, pose, nodes, camera);
		int light = s.lit ? LightCoordsUtil.FULL_BRIGHT : s.lightCoords;
		pose.pushPose();
		pose.mulPose(Axis.YP.rotationDegrees(-s.yaw + (s.shake > 0 ? Mth.sin(s.shake * 2.6F) * s.shake * 1.6F : 0)));
		pose.mulPose(Axis.XP.rotationDegrees(s.pitch));
		float size = s.size * (s.pulses ? 1 + 0.12F * Math.max(0, Mth.sin(s.ageInTicks * 0.45F)) : 1);
		pose.scale(size, size, size);
		if (s.spins) {
			pose.translate(0, 0.75F, 0);
			pose.mulPose(Axis.XP.rotationDegrees(s.ageInTicks * 9));
			pose.translate(0, -0.75F, 0);
		}
		for (ArenaThing.Piece piece : s.pieces) {
			pose.pushPose();
			pose.translate(piece.x(), piece.y() + piece.h() / 2, piece.z());
			if (piece.lean() != 0) {
				pose.mulPose(Axis.ZP.rotationDegrees(piece.lean()));
			}
			pose.scale(piece.w(), piece.h(), piece.d());
			pose.translate(-0.5F, -0.5F, -0.5F);
			s.models.get(piece.state()).submit(pose, nodes, light, OverlayTexture.NO_OVERLAY, 0);
			pose.popPose();
		}
		pose.popPose();
	}
}
