package io.github.crystalbound.client;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.StoryProgress;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.OptionalDouble;
import java.util.OptionalInt;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector4f;
import org.jspecify.annotations.Nullable;

/**
 * The sky over the arenas of the story: stars and faint clouds, a black sun that grows with every beaten boss, and the other arenas far away,
 * each with a light in the colour of its boss until that one is beaten. All of it is drawn in colours only, from the back to the front.
 */
public final class CosmosSky {
	private static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
			.withLocation(Crystalbound.id("pipeline/cosmos_sky")).withVertexShader("core/position_color").withFragmentShader("core/position_color")
			.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).withCull(false)
			.withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS).build());
	private static final float FAR = 100;
	/** Players arrive in the south and look to the north. The sun stands beside the boss, not behind it. */
	private static final Vector3f SUN = towards(27, 33);
	/** Tangents of the angle it covers, for no and for all beaten bosses. */
	private static final float SMALL = 0.11F;
	private static final float LARGE = 0.24F;
	private static final int ROUND = 72;
	private static final int CREAM = 0xFFE9BE;

	private static Mesh backdrop;
	private static Mesh rays;
	private static Mesh scene;
	/** What {@link #scene} shows. */
	private static int beaten;
	private static StoryBoss here;

	/** Quads that stay as they are. */
	record Mesh(GpuBuffer buffer, int indices) {
		private static Mesh of(String name, Consumer<Painter> paint) {
			return build(name, builder -> paint.accept(new Painter(builder)));
		}

		static Mesh build(String name, Consumer<BufferBuilder> paint) {
			try (ByteBufferBuilder bytes = new ByteBufferBuilder(1 << 16)) {
				BufferBuilder builder = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
				paint.accept(builder);
				try (MeshData mesh = builder.buildOrThrow()) {
					return new Mesh(RenderSystem.getDevice().createBuffer(() -> name, GpuBuffer.USAGE_VERTEX, mesh.vertexBuffer()), mesh.drawState().indexCount());
				}
			}
		}

		void draw(RenderPipeline pipeline, Matrix4f view) {
			CosmosSky.draw("Cosmos sky", pipeline, buffer, indices, view, null);
		}

		void close() {
			buffer.close();
		}
	}

	private CosmosSky() {
	}

	/** Loads this class, so that its pipeline is known before the shaders are compiled. */
	static void register() {
	}

	/** Whether this was the place for it. */
	public static boolean render() {
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client.player;
		ArenaSite site = ArenaView.site();
		if (player == null || site == null) {
			return false;
		}
		StoryProgress progress = player.getAttachedOrElse(ModAttachments.STORY, StoryProgress.EMPTY);
		StoryBoss arena = site.boss();
		if (backdrop == null) {
			backdrop = Mesh.of("Cosmos backdrop", CosmosSky::backdrop);
		}
		if (scene == null || beaten != progress.beaten() || here != arena) {
			if (scene != null) {
				scene.close();
				rays.close();
			}
			beaten = progress.beaten();
			here = arena;
			float size = FAR * Mth.lerp(progress.count() / (float) StoryBoss.values().length, SMALL, LARGE);
			rays = Mesh.of("Cosmos rays", painter -> rays(painter, size));
			scene = Mesh.of("Cosmos arenas", painter -> scene(painter, size, progress));
		}
		Matrix4f view = new Matrix4f(RenderSystem.getModelViewMatrix());
		draw(backdrop, view);
		float turn = (client.level.getGameTime() % 24000 + client.getDeltaTracker().getGameTimeDeltaPartialTick(false)) * Mth.TWO_PI / 24000;
		draw(rays, new Matrix4f(view).rotate(turn, SUN));
		draw(scene, view);
		ArenaView.hideWall(site);
		return true;
	}

	private static void draw(Mesh mesh, Matrix4f view) {
		mesh.draw(PIPELINE, view);
	}

	/** Draws quads onto the sky. {@code texture} may be null. */
	static void draw(String name, RenderPipeline pipeline, GpuBuffer vertices, int count, Matrix4f view, @Nullable Identifier texture) {
		RenderSystem.AutoStorageIndexBuffer quads = RenderSystem.getSequentialBuffer(VertexFormat.Mode.QUADS);
		GpuBuffer indices = quads.getBuffer(count);
		GpuBufferSlice transforms = RenderSystem.getDynamicUniforms().writeTransform(view, new Vector4f(1, 1, 1, 1), new Vector3f(), new Matrix4f());
		Minecraft client = Minecraft.getInstance();
		RenderTarget target = client.getMainRenderTarget();
		AbstractTexture picture = texture == null ? null : client.getTextureManager().getTexture(texture);
		try (RenderPass pass = RenderSystem.getDevice().createCommandEncoder().createRenderPass(() -> name, target.getColorTextureView(), OptionalInt.empty(),
				target.getDepthTextureView(), OptionalDouble.empty())) {
			pass.setPipeline(pipeline);
			RenderSystem.bindDefaultUniforms(pass);
			pass.setUniform("DynamicTransforms", transforms);
			if (picture != null) {
				pass.bindTexture("Sampler0", picture.getTextureView(), picture.getSampler());
			}
			pass.setVertexBuffer(0, vertices);
			pass.setIndexBuffer(indices, quads.type());
			pass.drawIndexed(0, 0, count, 1);
		}
	}

	/** Degrees: 0 is the north, 90 the east. */
	static Vector3f towards(float azimuth, float height) {
		float a = azimuth * Mth.DEG_TO_RAD;
		float h = height * Mth.DEG_TO_RAD;
		return new Vector3f(Mth.sin(a) * Mth.cos(h), Mth.sin(h), -Mth.cos(a) * Mth.cos(h));
	}

	private static int argb(int rgb, float alpha) {
		return Math.round(alpha * 255) << 24 | rgb & 0xFFFFFF;
	}

	// ---- what never changes ----
	private static void backdrop(Painter painter) {
		int around = 128;
		int high = 64;
		for (int i = 0; i < around; i++) {
			for (int j = 0; j < high; j++) {
				painter.quad(cloud(i, j, around, high), cloud(i + 1, j, around, high), cloud(i + 1, j + 1, around, high), cloud(i, j + 1, around, high));
			}
		}
		RandomSource random = RandomSource.create(1212);
		for (int i = 0; i < 2600; i++) {
			Vector3f at = new Vector3f((float) random.nextGaussian(), (float) random.nextGaussian(), (float) random.nextGaussian()).normalize();
			boolean bright = i % 24 == 0;
			float size = bright ? 0.3F + random.nextFloat() * 0.15F : 0.09F + random.nextFloat() * 0.13F;
			int color = i % 7 == 0 ? 0xFFE8C0 : i % 3 == 0 ? 0xB4D4FF : 0xFFFFFF;
			float alpha = bright ? 1 : 0.35F + random.nextFloat() * 0.6F;
			Vector3f side = new Vector3f(at).cross(0, 1, 0.01F).normalize();
			Vector3f up = new Vector3f(side).cross(at);
			at.mul(FAR);
			painter.square(at, side, up, size, size, argb(color, alpha));
			if (bright) {
				painter.square(at, side, up, size * 3.4F, size * 0.22F, argb(color, 0.45F));
				painter.square(at, side, up, size * 0.22F, size * 3.4F, argb(color, 0.45F));
			}
		}
	}

	private record Dot(Vector3f at, int color) {
	}

	/** A point of the sphere. The clouds lie on a tilted band. */
	private static Dot cloud(int i, int j, int around, int high) {
		Vector3f at = towards(i % around * 360F / around, j * 180F / high - 90);
		float band = 1 - Math.min(1, Math.abs(at.dot(new Vector3f(0.5F, 0.72F, 0.48F).normalize())) * 1.5F);
		float thick = Math.max(0, noise(at, 2.1F, 1) * 0.6F + noise(at, 4.7F, 2) * 0.3F + noise(at, 10, 3) * 0.14F - 0.4F) * 2.6F * (0.3F + band);
		float violet = Mth.clamp(noise(at, 1.4F, 4) * 2.4F - 0.7F, 0, 1);
		int ground = ARGB.srgbLerp(Math.max(0, 1 - Math.abs(at.y) * 1.6F), 0xFF04050E, 0xFF0B0F2A);
		return new Dot(at.mul(FAR), ARGB.srgbLerp(Math.min(0.5F, thick * 0.8F), ground, ARGB.srgbLerp(violet, 0xFF2F6CB8, 0xFF5B3BB0)));
	}

	/** 0 to 1, smooth between the corners of a grid. */
	private static float noise(Vector3f at, float scale, int seed) {
		float x = at.x * scale + 50;
		float y = at.y * scale + 50;
		float z = at.z * scale + 50;
		int bx = Mth.floor(x);
		int by = Mth.floor(y);
		int bz = Mth.floor(z);
		float sum = 0;
		for (int corner = 0; corner < 8; corner++) {
			int cx = corner & 1;
			int cy = corner >> 1 & 1;
			int cz = corner >> 2;
			double share = Mth.smoothstep(cx == 0 ? 1 - (x - bx) : x - bx) * Mth.smoothstep(cy == 0 ? 1 - (y - by) : y - by) * Mth.smoothstep(cz == 0 ? 1 - (z - bz) : z - bz);
			sum += (float) share * ((Mth.murmurHash3Mixer((bx + cx) * 73856093 ^ (by + cy) * 19349663 ^ (bz + cz) * 83492791 ^ seed * 7919) & 0xFFFF) / 65535F);
		}
		return sum;
	}

	// ---- the black sun ----
	private static Vector3f sun(float angle, float radius) {
		Vector3f side = new Vector3f(SUN).cross(0, 1, 0).normalize();
		Vector3f up = new Vector3f(side).cross(SUN);
		return new Vector3f(SUN).mul(FAR).add(side.mul(Mth.cos(angle) * radius)).add(up.mul(Mth.sin(angle) * radius));
	}

	private static void rays(Painter painter, float size) {
		RandomSource random = RandomSource.create(77);
		int count = 46;
		for (int i = 0; i < count; i++) {
			float angle = (i + random.nextFloat() * 0.8F) * Mth.TWO_PI / count;
			float wide = 0.018F + random.nextFloat() * 0.045F;
			float reach = size * (1.7F + random.nextFloat() * random.nextFloat() * 3);
			int inner = argb(CREAM, 0.22F + random.nextFloat() * 0.3F);
			int gone = argb(CREAM, 0);
			// Brighter in the middle than at its sides.
			for (int half = -1; half <= 1; half += 2) {
				painter.quad(new Dot(sun(angle, size * 0.9F), inner), new Dot(sun(angle, reach), gone), new Dot(sun(angle + half * wide * 1.4F, reach * 0.94F), gone),
						new Dot(sun(angle + half * wide, size * 0.9F), gone));
			}
		}
	}

	private static void ring(Painter painter, float from, int inner, float to, int outer) {
		for (int i = 0; i < ROUND; i++) {
			float a = i * Mth.TWO_PI / ROUND;
			float b = (i + 1) * Mth.TWO_PI / ROUND;
			painter.quad(new Dot(sun(a, from), inner), new Dot(sun(b, from), inner), new Dot(sun(b, to), outer), new Dot(sun(a, to), outer));
		}
	}

	private static void scene(Painter painter, float size, StoryProgress progress) {
		ring(painter, size * 0.95F, argb(0xE8B878, 0.4F), size * 2.3F, argb(0x8A6AA8, 0));
		ring(painter, size * 0.95F, argb(CREAM, 0.95F), size * 1.16F, argb(CREAM, 0));
		ring(painter, 0, 0xFF000000, size * 0.985F, 0xFF000000);
		ring(painter, size * 0.985F, 0xFF000000, size * 1.01F, 0);
		RandomSource random = RandomSource.create(5);
		for (int i = 0; i < 46; i++) {
			// Torn off with the land.
			Vector3f at = towards(random.nextFloat() * 360, 4 + random.nextFloat() * 50);
			float half = 0.35F + random.nextFloat() * random.nextFloat() * 1.5F;
			Box stone = new Box(new Vector3f(at).mul(FAR), new Vector3f(half), random.nextFloat() * 3, random.nextFloat() * 3, ARGB.srgbLerp(random.nextFloat(), 0xFF2A3350, 0xFF4A5478));
			if (at.dot(SUN) < 0.93F) {
				painter.box(stone);
			}
		}
		for (StoryBoss boss : StoryBoss.values()) {
			if (boss != here) {
				island(painter, boss, progress.hasBeaten(boss));
			}
		}
	}

	/** An arena far away, seen from below. */
	private static void island(Painter painter, StoryBoss boss, boolean beaten) {
		int i = boss.ordinal();
		float azimuth = i * 30 - 13;
		// Those beside the sun hang lower.
		float height = i == 1 ? 13 : i == 2 ? 17 : 15 + i * 7 % 5 * 3.6F;
		Island island = new Island(new ArrayList<>(), towards(azimuth, height).mul(FAR), 0.8F + i * 5 % 4 * 0.12F, -azimuth * Mth.DEG_TO_RAD + (i % 3 - 1) * 0.35F);
		int color = 0xFF000000 | boss.color;
		int land = ARGB.srgbLerp(0.3F, boss.cosmos ? 0xFF2C2A56 : 0xFF3E5248, color);
		int rock = boss.cosmos ? 0xFF25234A : 0xFF39415F;
		island.add(0, 0, 0, 8.5F, 0.55F, 6.5F, land);
		island.add(0.6F, -1.2F, 0.3F, 6.6F, 0.75F, 5, rock);
		island.add(-0.8F, -2.5F, 0, 4.4F, 0.65F, 3.2F, ARGB.scaleRGB(rock, 0.86F));
		island.add(0.4F, -3.9F, 0.4F, 2, 0.9F, 1.6F, ARGB.scaleRGB(rock, 0.72F));
		RandomSource random = RandomSource.create(i * 31L + 3);
		for (int k = 0; k < 7; k++) {
			// Pillars on the sea of stars, trees and stones on torn-off land.
			float angle = k * Mth.TWO_PI / 7 + random.nextFloat() * 0.5F;
			float high = boss.cosmos ? 1.6F + random.nextFloat() * 1.2F : 0.5F + random.nextFloat() * 0.7F;
			float half = boss.cosmos ? 0.35F : 0.5F + random.nextFloat() * 0.6F;
			float x = Mth.cos(angle) * 6.9F;
			float z = Mth.sin(angle) * 5;
			island.add(x, 0.5F + high, z, half, high, half, boss.cosmos ? rock : ARGB.scaleRGB(land, 0.7F));
			if (boss.cosmos) {
				island.add(x, 0.7F + high * 2, z, 0.5F, 0.2F, 0.5F, 0xFF8A7348);
			}
		}
		island.add(0, 2.3F, 0, 0.4F, 1.8F, 0.4F, ARGB.scaleRGB(rock, 1.3F));
		island.boxes.sort(Comparator.comparingDouble(box -> -box.middle.lengthSquared()));
		island.boxes.forEach(painter::box);
		Vector3f lamp = island.place(0, 5.4F, 0);
		if (!beaten) {
			glow(painter, lamp, 9, argb(boss.color, 0.42F));
			glow(painter, lamp, 3.6F, argb(boss.color, 0.8F));
		}
		painter.box(new Box(lamp, new Vector3f(1.15F * island.size), island.turn + 0.6F, 0, beaten ? 0xFF1B1B2A : ARGB.srgbLerp(0.35F, color, -1)));
	}

	private record Island(List<Box> boxes, Vector3f middle, float size, float turn) {
		Vector3f place(float x, float y, float z) {
			return new Vector3f(x, y, z).mul(size).rotateY(turn).add(middle);
		}

		void add(float x, float y, float z, float halfX, float halfY, float halfZ, int color) {
			boxes.add(new Box(place(x, y, z), new Vector3f(halfX, halfY, halfZ).mul(size), turn, 0, color));
		}
	}

	private static void glow(Painter painter, Vector3f at, float radius, int color) {
		Vector3f side = new Vector3f(at).cross(0, 1, 0).normalize();
		Vector3f up = new Vector3f(side).cross(at).normalize();
		int parts = 24;
		Dot center = new Dot(at, color);
		for (int i = 0; i < parts; i++) {
			Dot[] rim = new Dot[2];
			for (int k = 0; k < 2; k++) {
				float a = (i + k) * Mth.TWO_PI / parts;
				rim[k] = new Dot(new Vector3f(side).mul(Mth.cos(a) * radius).add(new Vector3f(up).mul(Mth.sin(a) * radius)).add(at), color & 0xFFFFFF);
			}
			painter.quad(center, rim[0], rim[1], center);
		}
	}

	private record Box(Vector3f middle, Vector3f half, float turn, float tilt, int color) {
	}

	private record Painter(BufferBuilder builder) {
		void quad(Dot... dots) {
			for (Dot dot : dots) {
				builder.addVertex(dot.at.x, dot.at.y, dot.at.z).setColor(dot.color);
			}
		}

		void square(Vector3f at, Vector3f side, Vector3f up, float wide, float high, int color) {
			Dot[] dots = new Dot[4];
			for (int i = 0; i < 4; i++) {
				float x = i == 0 || i == 3 ? -wide : wide;
				float y = i < 2 ? -high : high;
				dots[i] = new Dot(new Vector3f(side).mul(x).add(new Vector3f(up).mul(y)).add(at), color);
			}
			quad(dots);
		}

		/** Only the sides that can be seen from the middle of the sky. The light comes from the sun. */
		void box(Box box) {
			Vector3f[] axes = {new Vector3f(1, 0, 0), new Vector3f(0, 1, 0), new Vector3f(0, 0, 1)};
			float[] halves = {box.half.x, box.half.y, box.half.z};
			for (Vector3f axis : axes) {
				axis.rotateX(box.tilt).rotateY(box.turn);
			}
			for (int i = 0; i < 6; i++) {
				int a = i / 2;
				int b = (a + 1) % 3;
				int c = (a + 2) % 3;
				Vector3f normal = new Vector3f(axes[a]).mul(i % 2 == 0 ? 1 : -1);
				Vector3f at = new Vector3f(normal).mul(halves[a]).add(box.middle);
				if (normal.dot(at) < 0) {
					float light = 0.62F + 0.3F * normal.dot(SUN) + 0.22F * normal.y;
					square(at, axes[b], axes[c], halves[b], halves[c], ARGB.scaleRGB(box.color, Mth.clamp(light, 0.3F, 1)));
				}
			}
		}
	}
}
