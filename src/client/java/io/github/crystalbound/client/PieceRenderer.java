package io.github.crystalbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.github.crystalbound.herald.FloatingPiece;
import io.github.crystalbound.herald.HeraldEnd;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Draws a {@link FloatingPiece}: the outside of all its blocks as one shape, with the pictures of the blocks. */
final class PieceRenderer extends EntityRenderer<FloatingPiece, PieceRenderer.State> {
	private static final Map<FloatingPiece, Shell> SHELLS = new WeakHashMap<>();
	/** The light of the stars and the eyes. Stone in the dark still has to be seen. */
	private static final int LIGHT = 0xF000A0;

	/** A visible side of a block. */
	record Face(float x, float y, float z, Direction side, TextureAtlasSprite sprite, int shade) {
	}

	/** {@code cells}: what it was made from. {@code halves}: the sides of both halves, or all of them in the first list. */
	private record Shell(List<FloatingPiece.Cell> cells, List<List<Face>> halves) {
	}

	static final class State extends EntityRenderState {
		Shell shell;
		final Vec3[] places = new Vec3[3];
		final List<int[]> spikes = new ArrayList<>();
		final List<Vec3> spikePlaces = new ArrayList<>();
	}

	private PieceRenderer(EntityRendererProvider.Context context) {
		super(context);
	}

	static void register() {
		EntityRendererRegistry.register(HeraldEnd.FLOATING_PIECE, PieceRenderer::new);
		EntityRendererRegistry.register(HeraldEnd.HERALD_WING, NoopRenderer::new);
	}

	static RenderType type() {
		return RenderTypes.entitySolid(TextureAtlas.LOCATION_BLOCKS);
	}

	static TextureAtlasSprite sprite(BlockState state) {
		return Minecraft.getInstance().getModelManager().getBlockStateModelSet().getParticleMaterial(state).sprite();
	}

	@Override
	public boolean shouldRender(FloatingPiece piece, Frustum frustum, double x, double y, double z) {
		return true;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(FloatingPiece piece, State state, float partial) {
		super.extractRenderState(piece, state, partial);
		state.shell = SHELLS.compute(piece, (key, old) -> old != null && old.cells == piece.cells() ? old : build(piece.cells()));
		Vec3 at = piece.place(partial).subtract(state.x, state.y, state.z);
		for (int half = 0; half < 3; half++) {
			state.places[half] = at.add(piece.shift(half == 2 ? -1 : half, partial));
		}
		state.spikes.clear();
		state.spikePlaces.clear();
		for (int[] spike : piece.spikes()) {
			state.spikes.add(spike);
			state.spikePlaces.add(at.add(piece.shift(piece.half(spike[0], spike[1]), partial)));
		}
	}

	private static Shell build(List<FloatingPiece.Cell> cells) {
		List<Set<BlockPos>> solid = List.of(new HashSet<>(), new HashSet<>(), new HashSet<>());
		cells.forEach(cell -> solid.get(index(cell.half())).add(new BlockPos(cell.x(), cell.y(), cell.z())));
		List<List<Face>> halves = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
		for (FloatingPiece.Cell cell : cells) {
			BlockPos pos = new BlockPos(cell.x(), cell.y(), cell.z());
			Set<BlockPos> same = solid.get(index(cell.half()));
			for (Direction side : Direction.values()) {
				if (!same.contains(pos.relative(side))) {
					// Deeper stones are darker, as everywhere below the ground.
					int grey = Math.clamp(255 + Math.min(0, cell.y()) * 14, 150, 255);
					int shade = ARGB.color(255, grey, grey, grey);
					halves.get(index(cell.half())).add(new Face(cell.x() - 0.5F, cell.y() - 1, cell.z() - 0.5F, side, sprite(cell.state()), shade));
				}
			}
		}
		return new Shell(cells, halves);
	}

	private static int index(int half) {
		return half < 0 ? 2 : half;
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, pose, collector, camera);
		Shell shell = state.shell;
		Vec3[] places = state.places.clone();
		List<int[]> spikes = List.copyOf(state.spikes);
		List<Vec3> spikePlaces = List.copyOf(state.spikePlaces);
		TextureAtlasSprite bone = sprite(Blocks.BONE_BLOCK.defaultBlockState());
		collector.submitCustomGeometry(pose, type(), (last, buffer) -> {
			for (int half = 0; half < 3; half++) {
				Vec3 at = places[half];
				for (Face face : shell.halves.get(half)) {
					side(last, buffer, face.side, (float) at.x + face.x, (float) at.y + face.y, (float) at.z + face.z, 1, 1, 1, face.sprite, face.shade, LIGHT);
				}
			}
			for (int i = 0; i < spikes.size(); i++) {
				Vec3 at = spikePlaces.get(i).add(spikes.get(i)[0], 0, spikes.get(i)[1]);
				// A long feather of bone, thinner towards its end.
				box(last, buffer, (float) at.x - 0.24F, (float) at.y, (float) at.z - 0.1F, 0.48F, 1.5F, 0.2F, bone, -1, LIGHT);
				box(last, buffer, (float) at.x - 0.15F, (float) at.y + 1.5F, (float) at.z - 0.08F, 0.3F, 0.9F, 0.16F, bone, -1, LIGHT);
				box(last, buffer, (float) at.x - 0.4F, (float) at.y, (float) at.z - 0.06F, 0.8F, 0.7F, 0.12F, bone, 0xFFD8C8B0, LIGHT);
			}
		});
	}

	static void box(PoseStack.Pose pose, VertexConsumer buffer, float x, float y, float z, float wide, float high, float deep, TextureAtlasSprite sprite, int color, int light) {
		for (Direction side : Direction.values()) {
			side(pose, buffer, side, x, y, z, wide, high, deep, sprite, color, light);
		}
	}

	/** One side of a box whose lowest corner is at this place. */
	private static void side(PoseStack.Pose pose, VertexConsumer buffer, Direction side, float x, float y, float z, float wide, float high, float deep, TextureAtlasSprite sprite, int color, int light) {
		float x1 = x + wide;
		float y1 = y + high;
		float z1 = z + deep;
		float[][] corners = switch (side) {
			case UP -> new float[][] {{x, y1, z}, {x, y1, z1}, {x1, y1, z1}, {x1, y1, z}};
			case DOWN -> new float[][] {{x, y, z1}, {x, y, z}, {x1, y, z}, {x1, y, z1}};
			case NORTH -> new float[][] {{x1, y1, z}, {x1, y, z}, {x, y, z}, {x, y1, z}};
			case SOUTH -> new float[][] {{x, y1, z1}, {x, y, z1}, {x1, y, z1}, {x1, y1, z1}};
			case WEST -> new float[][] {{x, y1, z}, {x, y, z}, {x, y, z1}, {x, y1, z1}};
			case EAST -> new float[][] {{x1, y1, z1}, {x1, y, z1}, {x1, y, z}, {x1, y1, z}};
		};
		float across = side.getAxis() == Direction.Axis.X ? deep : wide;
		float down = side.getAxis() == Direction.Axis.Y ? deep : high;
		float u0 = sprite.getU(0);
		float u1 = sprite.getU(Math.min(1, across));
		float v0 = sprite.getV(0);
		float v1 = sprite.getV(Math.min(1, down));
		float[][] uv = {{u0, v0}, {u0, v1}, {u1, v1}, {u1, v0}};
		for (int i = 0; i < 4; i++) {
			buffer.addVertex(pose, corners[i][0], corners[i][1], corners[i][2]).setColor(color).setUv(uv[i][0], uv[i][1]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(light)
					.setNormal(pose, side.getStepX(), side.getStepY(), side.getStepZ());
		}
	}
}
