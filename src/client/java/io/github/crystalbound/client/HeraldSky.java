package io.github.crystalbound.client;

import com.mojang.blaze3d.vertex.BufferBuilder;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.boss.HeraldFight;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * The sky during the fight against the Herald, below “His” eyes. First a black sun stands behind him. Then his shadow gets up: the flat outline of a
 * giant with a crown, open ribs and too many arms. At last there is no sky any more, only what is inside him.
 */
final class HeraldSky {
	/** The height of the shadow in blocks, and how far behind the middle of the island it stands. */
	private static final float TALL = 47;
	private static final double BEHIND = 46;
	private static final float FAR = 90;
	private static final int BLACK = 0x030205;

	/** How much of each there is, in the last tick and now. */
	private static final float[] BEFORE = new float[5];
	private static final float[] NOW = new float[5];
	private static final int SUN = 0;
	private static final int SHADOW = 1;
	private static final int BENT = 2;
	private static final int INSIDE = 3;
	private static final int RAISED = 4;

	private static Vec3 middle = Vec3.ZERO;
	/** Direction from the player to the middle, in radians. It turns slowly, so that nothing jumps. */
	private static float turn;
	private static float lastTurn;

	private HeraldSky() {
	}

	static void reset() {
		java.util.Arrays.fill(BEFORE, 0);
		java.util.Arrays.fill(NOW, 0);
	}

	static void tick(Minecraft client) {
		System.arraycopy(NOW, 0, BEFORE, 0, NOW.length);
		lastTurn = turn;
		Boss herald = null;
		for (var entity : client.level.entitiesForRendering()) {
			if (entity instanceof Boss boss && boss.bossKind() == BossKind.HERALD && !boss.isDeadOrDying()) {
				herald = boss;
			}
		}
		int form = herald == null ? -1 : herald.form();
		boolean kneels = herald != null && herald.move() == HeraldFight.Move.KNEEL;
		boolean falls = form == HeraldFight.SHADOW && kneels && herald.phase() != 2 && herald.moveTime(0) > HeraldFight.BENDS;
		go(SUN, form == 0 || form > HeraldFight.SHADOW ? 1 : 0, 0.025F);
		go(SHADOW, form == HeraldFight.SHADOW ? 1 : 0, form == HeraldFight.SHADOW ? 0.018F : 0.2F);
		go(BENT, falls ? 1 : 0, falls ? 0.04F : 0.5F);
		go(INSIDE, form >= HeraldFight.HELD ? 1 : 0, 0.2F);
		boolean reaches = herald != null && (herald.move() == HeraldFight.Move.HANDS || herald.move() == HeraldFight.Move.HERD || herald.move() == HeraldFight.Move.ANNOUNCE);
		go(RAISED, reaches ? 1 : 0, 0.05F);
		if (herald != null && client.player != null) {
			middle = new Vec3(0.5, middle.y == 0 ? herald.getY() : middle.y, 0.5);
			Vec3 way = middle.subtract(client.player.position());
			if (way.horizontalDistance() > 4) {
				float wanted = (float) Math.atan2(way.z, way.x);
				turn += Mth.wrapDegrees((wanted - turn) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD * 0.06F;
			}
		}
	}

	private static void go(int what, float goal, float step) {
		NOW[what] = Mth.approach(NOW[what], goal, step);
	}

	/** How much of what is there right now, for tests: the sun, the shadow and the inside. */
	static float[] state() {
		return new float[] {NOW[SUN], NOW[SHADOW], NOW[INSIDE]};
	}

	static boolean visible() {
		return NOW[SUN] + NOW[SHADOW] + NOW[INSIDE] + BEFORE[SUN] + BEFORE[SHADOW] + BEFORE[INSIDE] > 0;
	}

	private static float share(int what, float partial) {
		float share = Mth.lerp(partial, BEFORE[what], NOW[what]);
		return share * share * (3 - 2 * share);
	}

	// ---- drawing ----
	private static float cos;
	private static float sin;

	static void draw(BufferBuilder builder, float partial, float time, Vec3 eye) {
		float angle = Mth.lerp(partial, lastTurn, turn);
		cos = Mth.cos(angle);
		sin = Mth.sin(angle);
		float sun = share(SUN, partial);
		float shadow = share(SHADOW, partial);
		float inside = share(INSIDE, partial);
		dome(builder, Math.max(sun * 0.55F, Math.max(shadow * 0.95F, inside)), inside);
		if (sun > 0) {
			sun(builder, sun, inside, time);
		}
		if (shadow > 0) {
			shadow(builder, shadow, share(BENT, partial), share(RAISED, partial), time, eye);
		}
	}

	/** Pale light behind everything, or the walls of flesh. */
	private static void dome(BufferBuilder builder, float alpha, float inside) {
		int[] high = {mix(0x5C5468, 0x2A0C0A, inside), mix(0x8C8078, 0x4A1810, inside), mix(0xC8B48C, 0x8A3C1C, inside), mix(0xE0CC9C, 0xC46A30, inside)};
		int parts = 24;
		for (int i = 0; i < parts; i++) {
			float a = i * Mth.TWO_PI / parts;
			float b = (i + 1) * Mth.TWO_PI / parts;
			float[] up = {90, 48, 20, 0, -25};
			for (int k = 0; k < 4; k++) {
				int above = color(high[k], alpha);
				int below = color(high[Math.min(3, k + 1)], alpha);
				sphere(builder, a, up[k], above);
				sphere(builder, b, up[k], above);
				sphere(builder, b, up[k + 1], below);
				sphere(builder, a, up[k + 1], below);
			}
		}
	}

	private static void sphere(BufferBuilder builder, float around, float degrees, int color) {
		float up = degrees * Mth.DEG_TO_RAD;
		vertex(builder, Mth.cos(up) * Mth.cos(around) * FAR, Mth.sin(up) * FAR, Mth.cos(up) * Mth.sin(around) * FAR, color);
	}

	private static void sun(BufferBuilder builder, float alpha, float inside, float time) {
		float up = Mth.lerp(inside, 27, 38);
		float size = Mth.lerp(inside, 17, 10);
		int light = mix(0xFFFBEC, 0xFFC070, inside);
		int parts = 36;
		for (int i = 0; i < parts; i++) {
			float a = i * Mth.TWO_PI / parts;
			float b = (i + 1) * Mth.TWO_PI / parts;
			// A wide glow, rays of different length, and the black disc over both.
			ring(builder, up, a, b, size * 0.9F, size * 2.6F, color(light, 0.75F * alpha), color(light, 0));
			float ray = size * (1.7F + 1.2F * Mth.sin(i * 2.4F + time * 0.01F) * Mth.sin(i * 5.1F));
			float half = 0.03F + 0.03F * Mth.sin(i * 3.7F);
			ring(builder, up, a - half, a + half, size * 0.9F, ray + size * 1.4F, color(light, 0.6F * alpha), color(light, 0));
			ring(builder, up, a, b, 0, size, color(BLACK, alpha), color(BLACK, alpha));
			ring(builder, up, a, b, size, size * 1.035F, color(light, alpha), color(light, 0.4F * alpha));
		}
	}

	/** A piece of a ring around a place in the sky above the middle. */
	private static void ring(BufferBuilder builder, float up, float from, float to, float inner, float outer, int in, int out) {
		disc(builder, up, from, inner, in);
		disc(builder, up, to, inner, in);
		disc(builder, up, to, outer, out);
		disc(builder, up, from, outer, out);
	}

	private static void disc(BufferBuilder builder, float up, float angle, float radius, int color) {
		float tilt = up * Mth.DEG_TO_RAD;
		float side = Mth.cos(angle) * radius;
		float high = Mth.sin(angle) * radius;
		// Out of the plane that looks at the player.
		float along = Mth.cos(tilt) * FAR - Mth.sin(tilt) * high;
		vertex(builder, cos * along - sin * side, Mth.sin(tilt) * FAR + Mth.cos(tilt) * high, sin * along + cos * side, color);
	}

	// ---- the giant ----
	private static float baseX;
	private static float baseY;
	private static float baseZ;
	private static float grow;
	private static float rise;
	private static int dark;

	private static void shadow(BufferBuilder builder, float up, float bent, float raised, float time, Vec3 eye) {
		Vec3 at = middle.add(cos * BEHIND, 0, sin * BEHIND).subtract(eye);
		// It bends down over the island and covers everything.
		grow = 1 + bent * bent * 3.5F;
		baseX = (float) at.x;
		baseY = (float) at.y - bent * 40;
		baseZ = (float) at.z;
		rise = up;
		dark = color(BLACK, Math.min(1, up * 3) * 0.97F);
		float breath = Mth.sin(time * 0.04F);
		for (int side = -1; side <= 1; side += 2) {
			stroke(builder, side * 9, -3, 3.4F, side * 4, 18, 3.6F);
			// Ribs that are open, so that the light shines through.
			for (int i = 0; i < 5; i++) {
				float y = 18 + i * 3.4F;
				float wide = 7 + i * 0.7F + breath * 0.4F;
				stroke(builder, 0, y, 1.1F, side * wide, y + 2.2F, 0.8F);
				stroke(builder, side * wide, y + 2.2F, 0.8F, side * (wide - 3.4F), y - 1.6F, 0.3F);
			}
			stroke(builder, 0, 37, 3.4F, side * 11, 35, 2.8F);
			for (int i = 0; i < 4; i++) {
				arm(builder, side, i, raised, time);
			}
		}
		stroke(builder, 0, 14, 3.4F, 0, 38, 2.2F);
		stroke(builder, 0, 37, 2, 0, 40, 2);
		stroke(builder, 0, 38.5F, 2.6F, 0, 43, 3.4F);
		for (int i = -3; i <= 3; i++) {
			stroke(builder, i * 0.95F, 42.5F, 0.6F, i * 1.8F, TALL + 1.5F - Math.abs(i) * 1.1F, 0.12F);
		}
		if (bent > 0) {
			dome(builder, bent);
		}
	}

	private static void arm(BufferBuilder builder, int side, int i, float raised, float time) {
		float sway = Mth.sin(time * (0.025F + i * 0.006F) + i * 1.9F + side);
		float from = 36 - i * 3.2F;
		// The highest arm points up, the lowest nearly down.
		float angle = 1.0F - i * 0.52F + sway * 0.09F + raised * 0.35F;
		float x = side * (10 - i * 0.8F);
		float elbowX = x + side * Mth.cos(angle) * 14;
		float elbowY = from + Mth.sin(angle) * 14;
		float bend = angle + (i % 2 == 0 ? 0.75F : -0.55F) + sway * 0.16F + raised * 0.4F;
		float handX = elbowX + side * Mth.cos(bend) * 13;
		float handY = elbowY + Mth.sin(bend) * 13;
		stroke(builder, x, from, 2.2F, elbowX, elbowY, 1.5F);
		stroke(builder, elbowX, elbowY, 1.6F, handX, handY, 1.1F);
		stroke(builder, handX, handY, 1.4F, handX + side * Mth.cos(bend) * 2.4F, handY + Mth.sin(bend) * 2.4F, 1.9F);
		for (int f = -2; f <= 2; f++) {
			float finger = bend + f * 0.3F * (1 + 0.15F * sway);
			float palmX = handX + side * Mth.cos(bend) * 2.2F - side * Mth.sin(bend) * f * 0.7F;
			float palmY = handY + Mth.sin(bend) * 2.2F + Mth.cos(bend) * f * 0.7F;
			stroke(builder, palmX, palmY, 0.5F, palmX + side * Mth.cos(finger) * 5, palmY + Mth.sin(finger) * 5, 0.22F);
		}
	}

	/** A bone from one place of the outline to another, with half of its width at both ends. */
	private static void stroke(BufferBuilder builder, float x0, float y0, float w0, float x1, float y1, float w1) {
		float dx = x1 - x0;
		float dy = y1 - y0;
		float length = Mth.sqrt(dx * dx + dy * dy);
		float px = -dy / length;
		float py = dx / length;
		dx *= w0 * 0.3F / length;
		dy *= w0 * 0.3F / length;
		flat(builder, x0 - dx + px * w0, y0 - dy + py * w0);
		flat(builder, x0 - dx - px * w0, y0 - dy - py * w0);
		flat(builder, x1 - px * w1, y1 - py * w1);
		flat(builder, x1 + px * w1, y1 + py * w1);
	}

	private static void flat(BufferBuilder builder, float x, float y) {
		float high = y * rise * grow;
		vertex(builder, baseX - sin * x * grow, baseY + high, baseZ + cos * x * grow, dark);
	}

	/** The mouth is closed. */
	private static void dome(BufferBuilder builder, float alpha) {
		int parts = 12;
		for (int i = 0; i < parts; i++) {
			float a = i * Mth.TWO_PI / parts;
			float b = (i + 1) * Mth.TWO_PI / parts;
			int black = color(BLACK, alpha * alpha);
			sphere(builder, a, 90, black);
			sphere(builder, b, 90, black);
			sphere(builder, b, -40, black);
			sphere(builder, a, -40, black);
		}
	}

	private static void vertex(BufferBuilder builder, float x, float y, float z, int color) {
		builder.addVertex(x, y, z).setUv(EndSky.WHITE_U, EndSky.WHITE_V).setColor(color);
	}

	private static int color(int rgb, float alpha) {
		return Math.round(Mth.clamp(alpha, 0, 1) * 255) << 24 | rgb;
	}

	private static int mix(int a, int b, float t) {
		int mixed = 0;
		for (int shift = 0; shift <= 16; shift += 8) {
			mixed |= Math.round(Mth.lerp(t, a >> shift & 255, b >> shift & 255)) << shift;
		}
		return mixed;
	}
}
