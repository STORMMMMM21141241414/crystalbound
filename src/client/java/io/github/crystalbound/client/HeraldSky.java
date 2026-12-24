package io.github.crystalbound.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.HeraldFight;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The giant shadow behind Herald of the Cosmos in the second phase: black, with a golden edge, a crown and too many arms. One of them tears the island apart. */
final class HeraldSky {
	/** See tools/herald.py. Next to the giant is the arm that moves. */
	static final Identifier TEXTURE = Crystalbound.id("textures/environment/herald_shadow.png");
	private static final float WIDE = 640;
	private static final float HIGH = 320;
	private static final float ARM = 160;
	private static final float ALL = WIDE + ARM;
	/** A pixel in blocks, and how far behind the middle of the island it stands. */
	private static final float PIXEL = 0.165F;
	private static final double BEHIND = 44;
	/** Its feet are lost below the ground. */
	private static final float SUNK = 7;
	private static final float FAR = 90;
	/** Where the arm hangs on the giant, and the same place in the picture of the arm, in pixels. */
	private static final float SHOULDER_X = 62;
	private static final float SHOULDER_Y = 158;
	private static final float PIVOT_X = 80;
	private static final float PIVOT_Y = 292;
	/** Ticks until it has risen, and until it is gone when his robe falls. */
	private static final float RISING = 60;
	private static final float GOING = 14;
	/** Angle of the arm at ticks of the attack: up, down behind the edge, up again with what it has torn out, and the throw. */
	private static final float[][] REACH = {{0, 2.7F}, {14, 0.1F}, {30, 1.5F}, {46, 1.35F}, {55, -0.35F}, {60, 0.9F}, {80, 1.1F}, {110, 2.7F}};
	/** Places of the eyes that look out of it, in pixels from its middle and from the top, and their size. */
	private static final float[][] INSIDE = {{-14, 102, 20}, {17, 112, 14}, {-46, 172, 24}, {52, 186, 18}, {4, 160, 12}, {-104, 128, 16}, {118, 122, 18}, {-22, 226, 18}, {30, 236, 13}, {-160, 124, 12}, {170, 130, 14}, {60, 146, 11}};

	private static float before;
	private static float now;
	private static float armBefore = REACH[0][1];
	private static float arm = REACH[0][1];
	/** Where all eyes look instead of at the player, or null. */
	private static Vec3 stared;
	private static Vec3 middle = new Vec3(0, 63, 0);
	private static float turn;
	private static float turnBefore;
	private static boolean known;

	/** Where an eye looks out of the shadow: like the places of the others. {@code size}: half of its width at a distance of 1. */
	record Spot(Vector3f direction, Vector3f side, float size, float share) {
	}

	private HeraldSky() {
	}

	static void register() {
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
			if (visible() && !EndSky.hollow()) {
				float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
				ground(context.poseStack(), context.submitNodeCollector(), context.levelState().cameraRenderState.pos, partial);
			}
		});
	}

	static void reset() {
		before = now = 0;
		known = false;
		stared = null;
	}

	static Vec3 stared() {
		return stared;
	}

	static boolean visible() {
		return before > 0 || now > 0;
	}

	static float[] state() {
		return new float[] {now, 1 - Mth.clamp(arm / REACH[0][1], 0, 1)};
	}

	static void tick(Minecraft client) {
		before = now;
		armBefore = arm;
		turnBefore = turn;
		Boss herald = null;
		for (var entity : client.level.entitiesForRendering()) {
			if (entity instanceof Boss boss && boss.bossKind() == BossKind.HERALD && !boss.isDeadOrDying()) {
				herald = boss;
			}
		}
		stared = herald != null && HeraldFight.stared(herald) ? herald.position().add(0, 1.6, 0) : null;
		boolean there = herald != null && (herald.form() & HeraldFight.SHADOW) != 0 && (herald.form() & HeraldFight.BARE) == 0;
		now = Mth.clamp(now + (there ? 1 / RISING : -1 / GOING), 0, 1);
		arm = there && herald.move() == HeraldFight.Move.GRASP ? angle(herald.moveTime(0)) : Mth.lerp(0.2F, arm, REACH[0][1]);
		Vec3 camera = client.gameRenderer.getMainCamera().position();
		if (Math.hypot(camera.x - middle.x, camera.z - middle.z) > 1) {
			// Always behind the middle, as everybody sees it, but nothing jumps when somebody runs through the middle.
			float goal = (float) Math.atan2(middle.z - camera.z, middle.x - camera.x);
			float way = Mth.wrapDegrees((goal - turn) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
			turn += known ? Mth.clamp(way * 0.25F, -0.12F, 0.12F) : way;
			turnBefore = known ? turnBefore : turn;
			known = true;
		}
	}

	private static float angle(float time) {
		for (int i = 1; i < REACH.length; i++) {
			if (time < REACH[i][0]) {
				float t = (time - REACH[i - 1][0]) / (REACH[i][0] - REACH[i - 1][0]);
				return Mth.lerp(t * t * (3 - 2 * t), REACH[i - 1][1], REACH[i][1]);
			}
		}
		return REACH[0][1];
	}

	private static float risen(float partial) {
		float t = Mth.lerp(partial, before, now);
		return t * t * (3 - 2 * t);
	}

	/** Pixels of the picture to a direction from the camera. */
	private static Vector3f place(float x, float y, float partial, Vec3 camera) {
		float angle = Mth.lerp(partial, turnBefore, turn);
		double wide = x * PIXEL;
		double high = (HIGH - y) * PIXEL - SUNK - (1 - risen(partial)) * HIGH * PIXEL;
		return new Vector3f((float) (middle.x + Math.cos(angle) * BEHIND - Math.sin(angle) * wide - camera.x), (float) (middle.y + high - camera.y),
				(float) (middle.z + Math.sin(angle) * BEHIND + Math.cos(angle) * wide - camera.z));
	}

	static void draw(BufferBuilder builder, float partial, float time, Vec3 camera) {
		int white = -1;
		float breath = 1 + 0.012F * Mth.sin(time * 0.04F);
		float raised = Mth.lerp(partial, armBefore, arm);
		if (raised < REACH[0][1] - 0.05F) {
			// Behind the body, so that it grows out of it.
			float sin = Mth.sin(raised);
			float cos = Mth.cos(raised);
			float[][] corners = {{0, 0}, {ARM, 0}, {ARM, HIGH}, {0, HIGH}};
			for (float[] corner : corners) {
				float x = corner[0] - PIVOT_X;
				float y = corner[1] - PIVOT_Y;
				vertex(builder, place(SHOULDER_X + x * cos - y * sin, SHOULDER_Y + x * sin + y * cos, partial, camera), (WIDE + corner[0]) / ALL, corner[1] / HIGH, white);
			}
		}
		float half = WIDE / 2 * breath;
		vertex(builder, place(-half, 0, partial, camera), 0, 0, white);
		vertex(builder, place(half, 0, partial, camera), WIDE / ALL, 0, white);
		vertex(builder, place(half, HIGH, partial, camera), WIDE / ALL, 1, white);
		vertex(builder, place(-half, HIGH, partial, camera), 0, 1, white);
	}

	private static void vertex(BufferBuilder builder, Vector3f at, float u, float v, int color) {
		builder.addVertex(at.x, at.y, at.z).setUv(u, v).setColor(color);
	}

	static Spot eye(int number, float partial, Vec3 camera) {
		float share = Mth.clamp(Mth.lerp(partial, before, now) * 3 - 2, 0, 1);
		if (share <= 0) {
			return null;
		}
		float[] eye = INSIDE[number];
		Vector3f at = place(eye[0], eye[1], partial, camera);
		float far = at.length();
		float angle = Mth.lerp(partial, turnBefore, turn);
		return new Spot(at.normalize(), new Vector3f(-Mth.sin(angle), 0, Mth.cos(angle)), eye[2] * PIXEL * 0.5F / far, share);
	}

	/** The same shadow on the floor, towards whoever looks. */
	private static void ground(PoseStack pose, SubmitNodeCollector collector, Vec3 camera, float partial) {
		float share = risen(partial);
		float angle = Mth.lerp(partial, turnBefore, turn) + Mth.PI;
		Vec3 at = middle.add(0, 0.03, 0).subtract(camera);
		float cos = Mth.cos(angle);
		float sin = Mth.sin(angle);
		pose.pushPose();
		pose.translate(at.x, at.y, at.z);
		collector.submitCustomGeometry(pose, RenderTypes.entityTranslucent(TEXTURE), (last, buffer) -> {
			float[][] corners = {{-20, -6, 0, 1}, {20, -6, 1, 1}, {20, 21 * share, 1, 0}, {-20, 21 * share, 0, 0}};
			for (float[] corner : corners) {
				buffer.addVertex(last, cos * corner[1] - sin * corner[0], 0, sin * corner[1] + cos * corner[0]).setColor(0, 0, 0, (int) (235 * share))
						.setUv(corner[2] * WIDE / ALL, corner[3]).setOverlay(OverlayTexture.NO_OVERLAY).setLight(0).setNormal(last, 0, 1, 0);
			}
		});
		pose.popPose();
	}
}
