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

/** What the hall of an arena looks like. The eye in its dome shows the sky, because nothing but depth is drawn there, which hides the rock behind it. */
public final class ArenaView {
	private static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
			.withLocation(Crystalbound.id("pipeline/arena_eye")).withVertexShader("core/position_color").withFragmentShader("core/position_color")
			.withColorTargetState(new ColorTargetState(Optional.empty(), ColorTargetState.WRITE_NONE)).withDepthStencilState(DepthStencilState.DEFAULT).withCull(false)
			.withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS).build());
	static final int DARK = 0xFF100C14;
	private static final int AROUND = 48;
	private static final Map<EnvironmentAttribute<?>, Object> LOOK = Map.of(EnvironmentAttributes.FOG_COLOR, DARK, EnvironmentAttributes.SKY_COLOR, 0xFF000000,
			EnvironmentAttributes.SKY_LIGHT_COLOR, 0xFF8A90D8, EnvironmentAttributes.SKY_LIGHT_FACTOR, 0F, EnvironmentAttributes.AMBIENT_LIGHT_COLOR, 0xFF4E4A5C,
			EnvironmentAttributes.CLOUD_COLOR, 0);
	/** Not those of the biome above it. */
	private static final Set<EnvironmentAttribute<?>> PLAIN = Set.of(EnvironmentAttributes.FOG_START_DISTANCE, EnvironmentAttributes.FOG_END_DISTANCE,
			EnvironmentAttributes.SKY_FOG_END_DISTANCE, EnvironmentAttributes.SUNRISE_SUNSET_COLOR, EnvironmentAttributes.BLOCK_LIGHT_TINT);

	private static CosmosSky.@Nullable Mesh eye;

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
	static void hideRock(ArenaSite site) {
		if (eye == null) {
			eye = CosmosSky.Mesh.build("Arena eye", ArenaView::eye);
		}
		eye.draw(PIPELINE, at(eye(site)));
	}

	/** Where something in the world is to be drawn. */
	static Matrix4f at(Vec3 place) {
		Vec3 at = place.subtract(Minecraft.getInstance().gameRenderer.getMainCamera().position());
		return new Matrix4f(RenderSystem.getModelViewMatrix()).translate((float) at.x, (float) at.y, (float) at.z);
	}

	/** The middle of the opening in the dome. */
	static Vec3 eye(ArenaSite site) {
		return site.middle().add(0, Chamber.EYE_UP - 0.1, 0);
	}

	private static void eye(VertexConsumer out) {
		float radius = Chamber.EYE + 1;
		for (int i = 0; i < AROUND; i++) {
			float a = i * Mth.TWO_PI / AROUND;
			float b = (i + 1) * Mth.TWO_PI / AROUND;
			out.addVertex(0, 0, 0).setColor(-1);
			out.addVertex(Mth.cos(a) * radius, 0, Mth.sin(a) * radius).setColor(-1);
			out.addVertex(Mth.cos(b) * radius, 0, Mth.sin(b) * radius).setColor(-1);
			out.addVertex(0, 0, 0).setColor(-1);
		}
	}
}
