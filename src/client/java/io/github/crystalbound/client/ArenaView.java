package io.github.crystalbound.client;

import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.Chamber;
import io.github.crystalbound.story.Cosmos;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.util.Mth;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

/**
 * Whoever is in an arena sees the stars and not the wall of its hollow. After the sky nothing but the depth of a dome is drawn just before the
 * wall, so whatever lies behind it stays hidden.
 */
public final class ArenaView {
	private static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
			.withLocation(Crystalbound.id("pipeline/arena_dome")).withVertexShader("core/position_color").withFragmentShader("core/position_color")
			.withColorTargetState(new ColorTargetState(Optional.empty(), ColorTargetState.WRITE_NONE)).withDepthStencilState(DepthStencilState.DEFAULT).withCull(false)
			.withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS).build());
	private static final int AROUND = 180;
	private static final Map<EnvironmentAttribute<?>, Object> LOOK = Map.of(EnvironmentAttributes.FOG_COLOR, 0xFF0C0A1A, EnvironmentAttributes.SKY_COLOR, 0xFF000000,
			EnvironmentAttributes.SKY_LIGHT_COLOR, 0xFF8A90D8, EnvironmentAttributes.SKY_LIGHT_FACTOR, 0F, EnvironmentAttributes.AMBIENT_LIGHT_COLOR, 0xFF46446A,
			EnvironmentAttributes.CLOUD_COLOR, 0);
	/** Not those of the biome above it. */
	private static final Set<EnvironmentAttribute<?>> PLAIN = Set.of(EnvironmentAttributes.FOG_START_DISTANCE, EnvironmentAttributes.FOG_END_DISTANCE,
			EnvironmentAttributes.SKY_FOG_END_DISTANCE, EnvironmentAttributes.SUNRISE_SUNSET_COLOR, EnvironmentAttributes.BLOCK_LIGHT_TINT);

	private static CosmosSky.@Nullable Mesh dome;
	/** What {@link #dome} fits to. */
	private static int depth;
	private static boolean passage;

	private ArenaView() {
	}

	static void register() {
	}

	/** The arena the camera is in, or null. */
	public static @Nullable ArenaSite site() {
		Minecraft client = Minecraft.getInstance();
		return client.level == null || !client.gameRenderer.getMainCamera().isInitialized() ? null : Cosmos.at(client.level, client.gameRenderer.getMainCamera().position());
	}

	/** What light, fog and sky are like there, or null where it does not matter. */
	@SuppressWarnings("unchecked")
	public static <T> @Nullable T look(EnvironmentAttribute<T> attribute) {
		return LOOK.containsKey(attribute) ? (T) LOOK.get(attribute) : PLAIN.contains(attribute) ? attribute.defaultValue() : null;
	}

	/** After the sky. */
	static void hideWall(ArenaSite site) {
		if (dome == null || depth != site.depth() || passage != site.cave()) {
			if (dome != null) {
				dome.close();
			}
			depth = site.depth();
			passage = site.cave();
			dome = CosmosSky.Mesh.build("Arena dome", ArenaView::dome);
		}
		Vec3 camera = Minecraft.getInstance().gameRenderer.getMainCamera().position();
		Vec3 middle = site.middle().add(0, -0.5, 0).subtract(camera);
		dome.draw(PIPELINE, new Matrix4f(RenderSystem.getModelViewMatrix()).translate((float) middle.x, (float) middle.y, (float) middle.z));
	}

	private static void dome(VertexConsumer out) {
		float low = -depth - (float) Chamber.SKY;
		float high = Chamber.UP + (float) Chamber.SKY;
		int rows = Math.round(high - low);
		float step = (high - low) / rows;
		for (int row = 0; row < rows; row++) {
			float y0 = low + row * step;
			float y1 = y0 + step;
			float r0 = (float) Math.max(0, Chamber.radius(y0, depth, Chamber.SKY));
			float r1 = (float) Math.max(0, Chamber.radius(y1, depth, Chamber.SKY));
			for (int i = 0; i < AROUND; i++) {
				float a = i * Mth.TWO_PI / AROUND;
				float b = (i + 1) * Mth.TWO_PI / AROUND;
				float x = Mth.cos((a + b) / 2) * r0;
				if (passage && Mth.sin(a) > 0 && Math.abs(x) < 4.5F && y0 > -1.5F && y1 < 7.5F) {
					// The passage to the hall
					continue;
				}
				out.addVertex(Mth.cos(a) * r0, y0, Mth.sin(a) * r0).setColor(-1);
				out.addVertex(Mth.cos(a) * r1, y1, Mth.sin(a) * r1).setColor(-1);
				out.addVertex(Mth.cos(b) * r1, y1, Mth.sin(b) * r1).setColor(-1);
				out.addVertex(Mth.cos(b) * r0, y0, Mth.sin(b) * r0).setColor(-1);
			}
		}
	}
}
