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
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * The sky over the main island of the End: black like the cosmos, and in it “His” eyes. They are part of the sky and no creatures: a few hundred flat
 * pictures that share one texture. All of them are one mesh, built anew in every frame, because every pupil follows the player at this computer.
 */
public final class EndSky {
	private static final RenderPipeline PIPELINE = RenderPipelines.register(RenderPipeline.builder(RenderPipelines.MATRICES_PROJECTION_SNIPPET)
			.withLocation(Crystalbound.id("pipeline/end_eyes")).withVertexShader("core/position_tex_color").withFragmentShader("core/position_tex_color").withSampler("Sampler0")
			.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT)).withCull(false)
			.withVertexFormat(DefaultVertexFormat.POSITION_TEX_COLOR, VertexFormat.Mode.QUADS).build());
	/** See tools/herald.py: three openings of 32 x 16 pixels, the iris of 12 x 12, a white spot, and the light around an eye. */
	private static final Identifier TEXTURE = Crystalbound.id("textures/environment/eyes.png");
	private static final float TEX_WIDE = 128;
	private static final float TEX_HIGH = 64;
	private static final int WIDE = 32;
	private static final int HIGH = 16;
	private static final int IRIS = 12;
	/** Half the height of the opening in each column from the corner to the middle, for all three. The same numbers as in the tool. */
	private static final int[][] OPENING = {{0, 1, 2, 2, 3, 4, 4, 5, 5, 6, 6, 6, 7, 7, 7}, {0, 0, 1, 1, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4}, {0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2}};
	private static final float FAR = 100;
	/** The sky is black this far from the middle of the island. The outer islands keep theirs. */
	private static final double AROUND = 220;
	/** The first ones, those of the second phase, those of the third one, and all of them. */
	private static final int FEW = 8;
	private static final int MANY = 80;
	private static final int HUNDREDS = 420;
	private static final int ALL = 660;
	/** So many of the second phase look out of the shadow itself. */
	static final int INSIDE = 12;
	/** With the setting for fewer eyes. In the last phase there are always more than forty. */
	private static final int LEAST = 40;
	private static final int SHARE = 7;
	/** Ticks one eye needs to open, and all of them to blink. */
	private static final float OPENS = 6;
	private static final int BLINK = 9;

	private static final List<Eye> EYES = new ArrayList<>();
	private static final float[] LIDS = new float[ALL];
	private static final float[] LAST_LIDS = new float[ALL];
	private static final Layer BEHIND = new Layer("End eyes");
	private static final Layer SHADOW = new Layer("Shadow in the End");
	private static final Layer FRONT = new Layer("End eyes in the shadow");

	/** No eyes before the server has spoken of them. */
	private static boolean active;
	private static int count;
	private static boolean wide;
	private static boolean hollow;
	/** How many have opened so far. They open one after another. */
	private static float level;
	private static int blink;
	private static float stretch;
	private static float lastStretch;
	/** Which part of the way to the player an eye makes up for in a tick: some are quick, some slow. */
	private static final double[] REACTS = {0.22, 0.13, 0.085};
	/** Where the player is for the quick, the middle and the slow ones. */
	private static final Vec3[] seen = {Vec3.ZERO, Vec3.ZERO, Vec3.ZERO};
	private static final Vec3[] seenBefore = seen.clone();

	/** One of the meshes of a frame. */
	private static final class Layer {
		private final String name;
		private ByteBufferBuilder bytes;
		private GpuBuffer buffer;

		Layer(String name) {
			this.name = name;
		}

		BufferBuilder begin() {
			if (bytes == null) {
				bytes = new ByteBufferBuilder(1 << 18);
			}
			return new BufferBuilder(bytes, VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
		}

		void draw(BufferBuilder builder, Identifier texture) {
			try (MeshData mesh = builder.build()) {
				if (mesh == null) {
					return;
				}
				int size = mesh.vertexBuffer().remaining();
				if (buffer == null || buffer.size() < size) {
					if (buffer != null) {
						buffer.close();
					}
					buffer = RenderSystem.getDevice().createBuffer(() -> name, GpuBuffer.USAGE_VERTEX | GpuBuffer.USAGE_COPY_DST, size + size / 4L);
				}
				RenderSystem.getDevice().createCommandEncoder().writeToBuffer(buffer.slice(0, size), mesh.vertexBuffer());
				CosmosSky.draw(name, PIPELINE, buffer, mesh.drawState().indexCount(), new Matrix4f(RenderSystem.getModelViewMatrix()), texture);
			}
		}
	}

	/** {@code size}: half of its width in blocks. */
	private record Eye(Vector3f direction, Vector3f side, Vector3f up, float size, int seed) {
		static Eye of(Vector3f direction, float degrees, float tilt, int seed) {
			Vector3f side = new Vector3f(direction).cross(0, 1, 0);
			side = side.lengthSquared() < 1.0E-4F ? new Vector3f(1, 0, 0) : side.normalize();
			Vector3f up = new Vector3f(side).cross(direction).normalize();
			side.rotateAxis(tilt, direction.x, direction.y, direction.z);
			up.rotateAxis(tilt, direction.x, direction.y, direction.z);
			return new Eye(direction, side, up, FAR * Mth.sin(degrees * 0.5F * Mth.DEG_TO_RAD), seed);
		}
	}

	private EndSky() {
	}

	/** Loads this class, so that its pipeline is known before the shaders are compiled. */
	static void register() {
		RandomSource random = RandomSource.create(77);
		// The first ones look over the shoulder of whoever comes from the road, which leads from the east to the west.
		float[][] first = {{-78, 27, 14}, {-112, 21, 8.5F}, {-96, 38, 6}, {-52, 14, 7}, {-128, 40, 9}, {-20, 30, 10}, {68, 26, 12}, {150, 33, 8}};
		for (float[] eye : first) {
			EYES.add(Eye.of(CosmosSky.towards(eye[0], eye[1]), eye[2], (random.nextFloat() - 0.5F) * 0.2F, random.nextInt(1 << 16)));
		}
		fill(random, MANY - INSIDE, new float[] {8.5F, 5.5F, 3.6F, 2.8F}, -0.05F, 0.86F);
		for (int i = 0; i < INSIDE; i++) {
			// Their place is in the shadow, see HeraldSky.
			EYES.add(Eye.of(new Vector3f(0, 0, 1), 1, 0, random.nextInt(1 << 16)));
		}
		fill(random, HUNDREDS, new float[] {14, 8, 4.6F, 3.2F, 2.3F}, -1, 1);
		fill(random, ALL, new float[] {5, 3.4F, 2.4F, 1.9F}, -1, 1);
	}

	/** Places where nobody looks yet, the large ones first. {@code low}, {@code high}: sine of the height above the horizon. */
	private static void fill(RandomSource random, int until, float[] sizes, float low, float high) {
		int from = EYES.size();
		List<Eye> added = new ArrayList<>();
		while (from + added.size() < until) {
			float share = added.size() / (float) (until - from);
			// Few large ones, many small ones.
			float size = sizes[Math.min(sizes.length - 1, (int) (Math.pow(share, 0.45) * sizes.length))] * (0.85F + random.nextFloat() * 0.3F);
			Vector3f best = null;
			float widest = -99;
			for (int attempt = 0; attempt < 40; attempt++) {
				float h = low + (high - low) * random.nextFloat();
				float a = random.nextFloat() * Mth.TWO_PI;
				float flat = Mth.sqrt(1 - h * h);
				Vector3f at = new Vector3f(Mth.sin(a) * flat, h, Mth.cos(a) * flat);
				float room = 99;
				for (List<Eye> all : List.of(EYES, added)) {
					for (Eye eye : all) {
						float away = (float) Math.toDegrees(Math.acos(Mth.clamp(at.dot(eye.direction), -1, 1)));
						room = Math.min(room, away - (float) Math.toDegrees(eye.size / FAR) - size * 0.5F);
					}
				}
				if (room > widest) {
					widest = room;
					best = at;
				}
			}
			added.add(Eye.of(best, size, (random.nextFloat() - 0.5F) * 0.25F, random.nextInt(1 << 16)));
		}
		// Large and small ones open in any order.
		for (int i = added.size() - 1; i > 0; i--) {
			java.util.Collections.swap(added, i, random.nextInt(i + 1));
		}
		EYES.addAll(added);
	}

	// ---- state ----
	static void set(EyesPayload payload) {
		active = true;
		if (payload.blink()) {
			blink = BLINK;
			return;
		}
		count = Math.min(payload.count(), ALL);
		wide = payload.wide();
		hollow = payload.hollow();
	}

	static void reset() {
		active = wide = hollow = false;
		HeraldSky.reset();
		count = blink = 0;
		level = stretch = lastStretch = 0;
		java.util.Arrays.fill(LIDS, 0);
		java.util.Arrays.fill(LAST_LIDS, 0);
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
		Vec3 player = client.player.getEyePosition();
		for (int i = 0; i < REACTS.length; i++) {
			Vec3 gap = seen[i].subtract(player);
			// After a jump through space they find the player at once.
			seenBefore[i] = gap.length() > 12 ? player : seen[i];
			seen[i] = gap.length() > 12 ? player : player.add(gap.scale(1 - REACTS[i]));
		}
		System.arraycopy(LIDS, 0, LAST_LIDS, 0, ALL);
		lastStretch = stretch;
		stretch = Mth.approach(stretch, wide ? 1 : 0, 0.08F);
		blink = Math.max(0, blink - 1);
		// One after another: slowly as long as there are few of them, and then faster and faster. With the Heart all at once.
		level = wide ? count : Math.min(count, level + Math.max(0.06F, (count - level) * 0.03F));
		int step = step();
		for (int i = 0; i < ALL; i++) {
			boolean open = i < level && (step == 1 || i % step == 0 || i < FEW && count <= MANY);
			LIDS[i] = Mth.approach(LIDS[i], open ? 1 : 0, 1 / OPENS);
		}
	}

	/** With fewer eyes only every so many of them is there. */
	private static int step() {
		return ClientSettings.fewerEyes() && count > LEAST ? Math.max(1, Math.min(SHARE, count / LEAST)) : 1;
	}

	/** Whether all of them look at the player because of the Heart. */
	static boolean stares() {
		return active && wide;
	}

	/** There is no island any more, only what floats. */
	public static boolean hollow() {
		return active && hollow;
	}

	/** Near the main island of the End, where the sky is black. */
	public static boolean black() {
		Minecraft client = Minecraft.getInstance();
		if (client.level == null || client.level.dimension() != Level.END || !client.gameRenderer.getMainCamera().isInitialized()) {
			return false;
		}
		Vec3 camera = client.gameRenderer.getMainCamera().position();
		return Math.hypot(camera.x, camera.z) < AROUND;
	}

	/** How many are open right now, for tests. */
	public static int open() {
		int open = 0;
		for (float lid : LIDS) {
			open += lid > 0.5F ? 1 : 0;
		}
		return open;
	}

	/** The shadow of Herald of the Cosmos, for tests: how much of it stands, and how far its arm is raised. */
	public static float[] shadow() {
		return HeraldSky.state();
	}

	// ---- drawing ----
	/** Instead of the sky of the End. */
	public static void render() {
		Minecraft client = Minecraft.getInstance();
		if (!active || client.player == null || client.level == null || client.level.dimension() != Level.END) {
			return;
		}
		float partial = client.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		float time = client.level.getGameTime() % 1_000_000 + partial;
		Vec3 player = client.player.getEyePosition(partial);
		boolean shadow = HeraldSky.visible();
		BufferBuilder builder = BEHIND.begin();
		for (int i = 0; i < ALL; i++) {
			if (i < MANY - INSIDE || i >= MANY) {
				eye(builder, EYES.get(i), lid(i, partial, time), 1, time, partial, player);
			}
		}
		BEHIND.draw(builder, TEXTURE);
		if (!shadow) {
			return;
		}
		Vec3 camera = client.gameRenderer.getMainCamera().position();
		builder = SHADOW.begin();
		HeraldSky.draw(builder, partial, time, camera);
		SHADOW.draw(builder, HeraldSky.TEXTURE);
		builder = FRONT.begin();
		for (int i = MANY - INSIDE; i < MANY; i++) {
			Eye eye = EYES.get(i);
			HeraldSky.Spot spot = HeraldSky.eye(i - MANY + INSIDE, partial, camera);
			if (spot != null) {
				eye(builder, new Eye(spot.direction(), spot.side(), new Vector3f(0, 1, 0), FAR * spot.size(), eye.seed), lid(i, partial, time), 0.62F * spot.share(), time, partial, player);
			}
		}
		FRONT.draw(builder, TEXTURE);
	}

	private static float lid(int i, float partial, float time) {
		float lid = Mth.lerp(partial, LAST_LIDS[i], LIDS[i]);
		if (lid <= 0) {
			return 0;
		}
		float together = blink > 0 ? Math.abs((blink - partial) / BLINK * 2 - 1) : 1;
		return lid * together * (1 - blink(EYES.get(i).seed, time) * (1 - stretch));
	}

	/** 1 while it is closed. Every eye has its own time between two blinks. */
	private static float blink(int seed, float time) {
		float period = 130 + seed % 190;
		float at = (time + seed) % period;
		return Mth.clamp(1.3F - Math.abs(at - 4) / 3, 0, 1);
	}

	private static void put(BufferBuilder builder, Eye eye, float x, float y, float u, float v, int color) {
		builder.addVertex(eye.direction.x * FAR + eye.side.x * x + eye.up.x * y, eye.direction.y * FAR + eye.side.y * x + eye.up.y * y, eye.direction.z * FAR + eye.side.z * x + eye.up.z * y)
				.setUv(u / TEX_WIDE, v / TEX_HIGH).setColor(color);
	}

	/** Corners in pixels of the eye from its middle, and in pixels of the picture. */
	private static void quad(BufferBuilder builder, Eye eye, float px, float high, float left, float right, float top, float bottom, float u, float v, float u1, float v1, int color) {
		put(builder, eye, left * px, top * high, u, v, color);
		put(builder, eye, right * px, top * high, u1, v, color);
		put(builder, eye, right * px, bottom * high, u1, v1, color);
		put(builder, eye, left * px, bottom * high, u, v1, color);
	}

	/**
	 * How far the iris is away from the middle of its eye, in whole pixels as everything in this world. The sky goes with the camera, so an eye looks at
	 * the player exactly when its iris is in the middle. Whoever moves sees them come after: for a moment they still look at where the player was.
	 */
	private static int[] gaze(Eye eye, Vec3 player, float partial) {
		Vector3f behind = seenBefore[eye.seed % REACTS.length].lerp(seen[eye.seed % REACTS.length], partial).subtract(player).toVector3f();
		return new int[] {Math.round(Mth.clamp(behind.dot(eye.side) * 1.5F, -7, 7)), Math.round(Mth.clamp(behind.dot(eye.up) * 1.1F, -2, 2))};
	}

	/** The mean way of all irises from the middle, for tests. 0: everybody looks at the player. */
	public static float astray() {
		Vec3 player = Minecraft.getInstance().player.getEyePosition();
		return (float) EYES.stream().mapToDouble(eye -> Math.hypot(gaze(eye, player, 1)[0], gaze(eye, player, 1)[1])).average().orElse(0);
	}

	private static void eye(BufferBuilder builder, Eye eye, float lid, float alpha, float time, float partial, Vec3 player) {
		if (lid < 0.12F || alpha <= 0) {
			return;
		}
		int frame = lid > 0.8F ? 0 : lid > 0.42F ? 1 : 2;
		float grown = 1 + 0.12F * stretch;
		float px = eye.size * 2 / WIDE * grown;
		// Open as far as they can.
		float high = px * (1 + 0.42F * stretch);
		float pulse = 0.85F + 0.15F * Mth.sin(time * 0.05F + eye.seed);
		int white = Math.round(alpha * 255) << 24 | 0xFFFFFF;
		int glow = Math.round(alpha * pulse * (0.34F + 0.2F * stretch) * Math.min(1, lid * 1.3F) * 255) << 24 | 0xFFFFFF;
		quad(builder, eye, px, high, -32, 32, 16, -16, 0, 32, 64, 64, glow);
		quad(builder, eye, px, high, -16, 16, 8, -8, frame * WIDE, 0, frame * WIDE + WIDE, HIGH, white);
		int[] gaze = gaze(eye, player, partial);
		int dx = gaze[0];
		int dy = gaze[1];
		int[] opening = OPENING[frame];
		for (int strip = 0; strip < IRIS; strip += 2) {
			// The lids cover what is above and below them.
			int column = WIDE / 2 - IRIS / 2 + dx + strip;
			int half = Math.min(half(opening, column), half(opening, column + 1)) - 1;
			int top = Math.min(half + 1, IRIS / 2 + dy);
			int bottom = Math.max(-half - 1, -IRIS / 2 + dy);
			if (half < 0 || top <= bottom) {
				continue;
			}
			float v = IRIS / 2 + dy - top;
			float left = column - WIDE / 2;
			quad(builder, eye, px, high, left, left + 2, top, bottom, 96 + strip, v, 98 + strip, v + top - bottom, white);
		}
	}

	private static int half(int[] opening, int column) {
		return column < 1 || column > WIDE - 2 ? -1 : opening[Math.min(column - 1, WIDE - 2 - column)];
	}
}
