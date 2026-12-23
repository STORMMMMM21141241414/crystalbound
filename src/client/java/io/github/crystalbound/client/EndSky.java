package io.github.crystalbound.client;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexFormat;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.story.last.EyesPayload;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * “His” eyes in the sky of the End: twelve tears with a large eye and smaller ones, and a few hundred small eyes between them. They are part of the
 * sky and no creatures. All of them are one mesh with one picture, built anew in every frame, because each eye moves on its own.
 */
public final class EndSky {
	private static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
			.withLocation(Crystalbound.id("pipeline/end_eyes")).withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color").withSampler("Sampler0")
			.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).withCull(false)
			.withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS).build());
	/** See tools/story.py: an eye of 64 x 32 pixels, its pupil of 32 x 32 and a white spot. */
	private static final Identifier TEXTURE = Crystalbound.id("textures/environment/eyes.png");
	private static final float PUPIL = 0.5F;
	private static final float PUPIL_END = 0.75F;
	static final float WHITE_U = 104 / 128F;
	static final float WHITE_V = 0.25F;
	private static final float FAR = 100;
	private static final int TEARS = 12;
	private static final int SMALL = 260;
	/** Ticks from one state to the next, and until all are closed. */
	private static final float FADE = 20;
	private static final float CLOSE = 7;
	/** How much of the way of {@link #level} one eye needs to open. */
	private static final float OPENING = 0.12F;
	private static final int BLACK = 0xFF020005;

	private static final List<Tear> SKY = new ArrayList<>();
	private static final List<Eye> EYES = new ArrayList<>();
	private static ByteBufferBuilder bytes;
	private static GpuBuffer buffer;

	/** No eyes before the server has spoken of them. */
	private static boolean active;
	private static float target;
	private static boolean staring;
	private static float level;
	private static float lastLevel;
	private static float lid;
	private static float lastLid;
	private static float stare;
	private static float lastStare;
	/** Where they look: a little behind the player. */
	private static Vec3 seen = Vec3.ZERO;
	private static Vec3 lastSeen = Vec3.ZERO;

	/** A place on the sky with its own right and up. */
	private record Spot(Vector3f at, Vector3f side, Vector3f up) {
		static Spot of(Vector3f direction, float tilt) {
			Vector3f side = new Vector3f(direction).cross(0, 1, 0).normalize();
			Vector3f up = new Vector3f(side).cross(direction).normalize();
			side.rotateAxis(tilt, direction.x, direction.y, direction.z);
			up.rotateAxis(tilt, direction.x, direction.y, direction.z);
			return new Spot(new Vector3f(direction).mul(FAR), side, up);
		}
	}

	/** {@code upper} and {@code lower}: its torn edges from left to right. {@code cracks}: angle and length of each. */
	private record Tear(Spot spot, float from, float length, float[] upper, float[] lower, float[] cracks) {
	}

	private record Eye(Spot spot, float x, float y, float wide, float high, float from, int seed) {
	}

	private EndSky() {
	}

	/** Loads this class, so that its pipeline is known before the shaders are compiled. */
	static void register() {
		RandomSource random = RandomSource.create(3333);
		List<Vector3f> middles = new ArrayList<>();
		for (int i = 0; i < TEARS; i++) {
			// All around, some low and some high, and the first ones far from each other.
			Vector3f at = CosmosSky.towards(i * 137.5F + 12, new float[] {24, 40, 18, 58, 30}[i % 5] + random.nextFloat() * 6);
			middles.add(at);
			tear(Spot.of(at, (random.nextFloat() - 0.5F) * 1.5F), i / (float) TEARS * 0.85F, random);
		}
		for (int i = 0; i < SMALL; i++) {
			Vector3f at = CosmosSky.towards(random.nextFloat() * 360, (float) Math.toDegrees(Math.asin(-0.12F + random.nextFloat() * 1.1F)));
			if (middles.stream().allMatch(middle -> middle.dot(at) < 0.95F)) {
				float wide = 0.9F + random.nextFloat() * random.nextFloat() * 2.4F;
				EYES.add(new Eye(Spot.of(at, (random.nextFloat() - 0.5F) * 1.2F), 0, 0, wide, wide * 0.5F, random.nextFloat() * (1 - OPENING), random.nextInt(1 << 16)));
			}
		}
	}

	private static void tear(Spot spot, float from, RandomSource random) {
		int parts = 30;
		float length = 21 + random.nextFloat() * 7;
		float width = 6.4F + random.nextFloat() * 1.6F;
		float[][] edges = new float[2][parts + 1];
		for (float[] edge : edges) {
			for (int i = 1; i < parts; i++) {
				float along = Math.abs(i * 2F / parts - 1);
				edge[i] = width * (1 - (float) Math.pow(along, 1.4)) * (i % 2 == 0 ? 0.72F + random.nextFloat() * 0.2F : 1 + random.nextFloat() * 0.4F);
			}
		}
		float[] cracks = new float[14];
		for (int i = 0; i < cracks.length; i += 2) {
			cracks[i] = i * Mth.PI / 7 + random.nextFloat() * 0.7F;
			cracks[i + 1] = 4 + random.nextFloat() * 8;
		}
		SKY.add(new Tear(spot, from, length, edges[0], edges[1], cracks));
		EYES.add(new Eye(spot, 0, 0, width * 1.25F, width * 0.68F, from + 0.02F, random.nextInt(1 << 16)));
		for (int side = -1; side <= 1; side += 2) {
			// Along the tear, smaller and smaller, and some that already look out of the dark around it.
			for (int i = 0; i < 2; i++) {
				float wide = 2.1F - i * 0.7F;
				EYES.add(new Eye(spot, side * length * (0.55F + i * 0.2F), (random.nextFloat() - 0.5F) * 1.4F, wide, wide * 0.52F, from + 0.04F + i * 0.02F, random.nextInt(1 << 16)));
			}
			for (int i = 0; i < 3; i++) {
				float wide = 1 + random.nextFloat() * 1.3F;
				EYES.add(new Eye(spot, (i - 1) * length * 0.42F + random.nextFloat() * 4, side * (width * 1.35F + 1.5F + random.nextFloat() * 4), wide, wide * 0.5F, from + 0.05F + random.nextFloat() * 0.08F,
						random.nextInt(1 << 16)));
			}
		}
	}

	// ---- state ----
	static void set(EyesPayload payload) {
		if (!active) {
			LocalPlayer player = Minecraft.getInstance().player;
			lastSeen = seen = player == null ? Vec3.ZERO : player.getEyePosition();
		}
		active = true;
		target = Mth.clamp(payload.open(), 0, 1);
		staring = payload.stare();
	}

	static void reset() {
		active = staring = false;
		HeraldSky.reset();
		target = level = lastLevel = lid = lastLid = stare = lastStare = 0;
	}

	static void tick(Minecraft client) {
		if (!active) {
			return;
		}
		if (client.player == null || client.level == null || client.level.dimension() != Level.END) {
			reset();
			return;
		}
		HeraldSky.tick(client);
		lastLevel = level;
		lastLid = lid;
		lastStare = stare;
		lastSeen = seen;
		if (target > 0) {
			lid = Math.min(1, lid + 1 / CLOSE);
			level = Mth.approach(level, target, 1 / FADE);
		} else {
			// Not one after the other, but all at once.
			lid = Math.max(0, lid - 1 / CLOSE);
			level = lid == 0 ? 0 : level;
		}
		stare = Mth.approach(stare, staring ? 1 : 0, 1 / FADE);
		seen = seen.lerp(client.player.getEyePosition(), 0.1);
	}

	/** Whether all of them look at the player. */
	static boolean stares() {
		return active && staring && target > 0;
	}

	/** The sky below them, for tests: the black sun, the shadow of the Herald and his inside. */
	public static float[] herald() {
		return HeraldSky.state();
	}

	/** How many are open right now, for tests. */
	public static float open() {
		return level * lid;
	}

	// ---- drawing ----
	/** Over the sky of the End. */
	public static void render() {
		Minecraft client = Minecraft.getInstance();
		LocalPlayer player = client.player;
		if (!active || player == null || client.level == null || client.level.dimension() != Level.END) {
			return;
		}
		float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float open = Mth.lerp(partial, lastLevel, level) * (1 + OPENING);
		float all = Mth.lerp(partial, lastLid, lid);
		if (open * all <= 0 && !HeraldSky.visible()) {
			return;
		}
		float still = Mth.lerp(partial, lastStare, stare);
		float time = client.level.getGameTime() % 1_000_000 + partial;
		Vector3f behind = lastSeen.lerp(seen, partial).subtract(player.getEyePosition(partial)).toVector3f();
		if (bytes == null) {
			bytes = new ByteBufferBuilder(1 << 18);
		}
		BufferBuilder builder = new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
		if (HeraldSky.visible()) {
			HeraldSky.draw(builder, partial, time, player.getEyePosition(partial));
		}
		for (Tear tear : SKY) {
			float share = share(open, tear.from) * all;
			if (share > 0) {
				draw(builder, tear, share, time);
			}
		}
		for (Eye eye : EYES) {
			float share = share(open, eye.from) * all * (1 - blink(eye.seed, time) * (1 - still));
			if (share > 0.03F) {
				draw(builder, eye, share, still, time, behind);
			}
		}
		try (MeshData mesh = builder.build()) {
			if (mesh == null) {
				return;
			}
			int size = mesh.vertexBuffer().remaining();
			if (buffer == null || buffer.size() < size) {
				if (buffer != null) {
					buffer.close();
				}
				buffer = RenderSystem.getDevice().createBuffer(() -> "End eyes", GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, size + size / 4L);
			}
			RenderSystem.getDevice().createCommandEncoder().writeToBuffer(buffer.slice(0, size), mesh.vertexBuffer());
			CosmosSky.draw("End eyes", PIPELINE, buffer, mesh.drawState().indexCount(), new Matrix4f(RenderSystem.getModelViewMatrix()), TEXTURE);
		}
	}

	private static float share(float open, float from) {
		float share = Mth.clamp((open - from) / OPENING, 0, 1);
		return share * share * (3 - 2 * share);
	}

	/** 1 while it is closed. Every eye has its own time between two blinks, and some blink twice. */
	private static float blink(int seed, float time) {
		float period = 70 + seed % 150;
		float at = (time + seed) % period;
		float second = seed % 4 == 0 ? Math.abs(at - 14) : 99;
		return Mth.clamp(1.3F - Math.min(Math.abs(at - 4), second) / 3, 0, 1);
	}

	private static void put(BufferBuilder builder, Spot spot, float x, float y, float u, float v, int color) {
		builder.addVertex(spot.at.x + spot.side.x * x + spot.up.x * y, spot.at.y + spot.side.y * x + spot.up.y * y, spot.at.z + spot.side.z * x + spot.up.z * y).setUv(u, v).setColor(color);
	}

	private static void plain(BufferBuilder builder, Spot spot, float x, float y, int color) {
		put(builder, spot, x, y, WHITE_U, WHITE_V, color);
	}

	private static int color(int rgb, float alpha) {
		return Math.round(alpha * 255) << 24 | rgb;
	}

	private static void draw(BufferBuilder builder, Tear tear, float share, float time) {
		Spot spot = tear.spot;
		float long_ = tear.length * (0.35F + 0.65F * share);
		float glow = share * (0.8F + 0.2F * Mth.sin(time * 0.06F + tear.from * 40));
		for (int i = 0; i < tear.cracks.length; i += 2) {
			// From inside the dark out into the sky.
			float dx = Mth.cos(tear.cracks[i]);
			float dy = Mth.sin(tear.cracks[i]);
			float x = dx * long_ * 0.55F;
			float y = dy * tear.upper[tear.upper.length / 2] * 0.5F * share;
			float reach = tear.cracks[i + 1] * share + 3;
			for (int layer = 0; layer < 2; layer++) {
				float thick = layer == 0 ? 0.75F : 0.4F;
				int inner = layer == 0 ? color(0x9A50F0, 0.7F * glow) : BLACK;
				int outer = layer == 0 ? color(0x9A50F0, 0) : BLACK;
				float end = layer == 0 ? reach * 1.12F : reach;
				plain(builder, spot, x - dy * thick, y + dx * thick, inner);
				plain(builder, spot, x + dy * thick, y - dx * thick, inner);
				plain(builder, spot, x + dx * end + dy * 0.04F, y + dy * end - dx * 0.04F, outer);
				plain(builder, spot, x + dx * end - dy * 0.04F, y + dy * end + dx * 0.04F, outer);
			}
		}
		for (int half = 0; half < 2; half++) {
			float[] edge = half == 0 ? tear.upper : tear.lower;
			float way = half == 0 ? share : -share;
			int parts = edge.length - 1;
			for (int i = 0; i < parts; i++) {
				float x = (i * 2F / parts - 1) * long_;
				float next = ((i + 1) * 2F / parts - 1) * long_;
				float y = edge[i] * way;
				float then = edge[i + 1] * way;
				// The glow ends in a point, too.
				float out = way * 3.4F * tip(i, parts);
				float outer = way * 3.4F * tip(i + 1, parts);
				band(builder, spot, x, next, y, then, y * 1.1F + out, then * 1.1F + outer, color(0x7A34E0, 0.55F * glow), color(0x4A18A0, 0));
				band(builder, spot, x, next, 0, 0, y, then, 0xFF0B0416, BLACK);
				band(builder, spot, x, next, y - way * 0.12F * tip(i, parts), then - way * 0.12F * tip(i + 1, parts), y + way * 0.32F * tip(i, parts), then + way * 0.32F * tip(i + 1, parts), color(0xD8A4FF, 0.95F * glow), color(0x8A3CF0, 0.7F * glow));
			}
		}
	}

	/** 0 at both ends of a tear, and nearly 1 everywhere else. */
	private static float tip(int part, int parts) {
		float along = Math.abs(part * 2F / parts - 1);
		return 1 - along * along * along * along;
	}

	private static void band(BufferBuilder builder, Spot spot, float left, float right, float leftIn, float rightIn, float leftOut, float rightOut, int in, int out) {
		plain(builder, spot, left, leftIn, in);
		plain(builder, spot, right, rightIn, in);
		plain(builder, spot, right, rightOut, out);
		plain(builder, spot, left, leftOut, out);
	}

	private static void draw(BufferBuilder builder, Eye eye, float share, float still, float time, Vector3f behind) {
		Spot spot = eye.spot;
		float high = eye.high * share;
		float around = 1.45F;
		// Something dark lies around each of them.
		int dark = color(0x0A0214, 0.75F * share);
		for (int i = 0; i < 8; i++) {
			float a = i * Mth.HALF_PI / 2;
			float b = a + Mth.HALF_PI / 2;
			plain(builder, spot, eye.x, eye.y, dark);
			plain(builder, spot, eye.x + Mth.cos(a) * eye.wide * around, eye.y + Mth.sin(a) * high * around * 1.2F, color(0x2A0A50, 0));
			plain(builder, spot, eye.x + Mth.cos(b) * eye.wide * around, eye.y + Mth.sin(b) * high * around * 1.2F, color(0x2A0A50, 0));
			plain(builder, spot, eye.x, eye.y, dark);
		}
		int white = color(0xFFFFFF, Math.min(1, share * 3));
		put(builder, spot, eye.x - eye.wide, eye.y + high, 0, 0, white);
		put(builder, spot, eye.x + eye.wide, eye.y + high, PUPIL, 0, white);
		put(builder, spot, eye.x + eye.wide, eye.y - high, PUPIL, 1, white);
		put(builder, spot, eye.x - eye.wide, eye.y - high, 0, 1, white);
		// Follows the player a little late, and wanders as long as it is not sure.
		float loose = 1 - still;
		float quick = 0.1F + eye.seed % 5 * 0.02F;
		float dx = behind.dot(spot.side) * quick + loose * 0.35F * wander(time, eye.seed);
		float dy = behind.dot(spot.up) * quick + loose * 0.3F * wander(time, eye.seed + 77);
		dx = Mth.clamp(dx, -1, 1) * eye.wide * 0.42F;
		dy = Mth.clamp(dy, -1, 1) * eye.high * 0.3F;
		float size = eye.high * (0.74F + 0.14F * still);
		// The lids cover what is above and below them.
		float beside = Math.min(1, (Math.abs(dx) + size * 0.55F) / eye.wide);
		float lids = high * 0.88F * (1 - beside * beside);
		float top = Math.min(dy + size, lids);
		float bottom = Math.max(dy - size, -lids);
		if (top > bottom) {
			float v = (dy + size - top) / (2 * size);
			float end = (dy + size - bottom) / (2 * size);
			put(builder, spot, eye.x + dx - size, eye.y + top, PUPIL, v, white);
			put(builder, spot, eye.x + dx + size, eye.y + top, PUPIL_END, v, white);
			put(builder, spot, eye.x + dx + size, eye.y + bottom, PUPIL_END, end, white);
			put(builder, spot, eye.x + dx - size, eye.y + bottom, PUPIL, end, white);
		}
	}

	/** Jumps from one direction to the next, as eyes do. */
	private static float wander(float time, int seed) {
		float at = time / (35 + seed % 40) + seed;
		int step = Mth.floor(at);
		return Mth.lerp(Math.min(1, (at - step) * 9), glance(step - 1, seed), glance(step, seed));
	}

	private static float glance(int step, int seed) {
		return (Mth.murmurHash3Mixer(step * 31 + seed * 7919) & 0xFFFF) / 32767.5F - 1;
	}
}
