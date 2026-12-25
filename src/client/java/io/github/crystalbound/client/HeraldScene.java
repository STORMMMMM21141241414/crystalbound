package io.github.crystalbound.client;

import io.github.crystalbound.herald.Payloads;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The scenes between the phases of the last fight: the camera leaves the player and shows what happens to Herald of the Cosmos. */
public final class HeraldScene {
	/** Ticks from the eyes of the player to the first place of the camera, and back. */
	private static final float WAY = 14;
	private static final int BAR = 26;
	/** Tick, distance, degrees around him, height of the camera and height it looks at. He looks to where 0 is. */
	private static final float[][][] PATHS = {
			// His shadow gets up.
			{{0, 6.5F, 24, 1.8F, 1}, {30, 5, 12, 1.1F, 0.9F}, {62, 9, 2, 1.2F, 5}, {100, 17, -6, 2.2F, 10}, {140, 19, -10, 2.6F, 11}},
			// His robe bursts, and the wings unfold.
			{{0, 7, -30, 2.2F, 1.2F}, {50, 4.4F, -12, 1.6F, 1.3F}, {76, 4, -4, 1.5F, 1.5F}, {90, 8, 6, 2.2F, 2.6F}, {112, 11.5F, 12, 2.4F, 3.2F}, {160, 13, 24, 3, 3.2F}}};

	private static int scene;
	private static int age;
	private static int length;
	private static boolean known;
	private static Vec3 middle = Vec3.ZERO;

	private HeraldScene() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Scene.TYPE, (payload, context) -> {
			if (payload.scene() == 0) {
				length = Math.min(length, age + (int) WAY);
			} else {
				scene = payload.scene();
				length = payload.ticks();
				middle = payload.middle();
				known = payload.known();
				age = 0;
			}
		});
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.level == null || client.player == null || !client.player.isAlive()) {
				length = 0;
			} else if (runs() && !client.isPaused()) {
				age++;
			}
		});
	}

	public static boolean runs() {
		return age < length;
	}

	/** Where the camera is and what it looks at, or null. {@code eyes}: where it would be without the scene. */
	public static Vec3[] camera(Vec3 eyes, Vec3 looks, float partial) {
		if (!runs()) {
			return null;
		}
		float time = age + partial;
		float[] now = at(PATHS[scene - 2], time);
		double angle = Math.toRadians(now[1]);
		Vec3 place = middle.add(Math.cos(angle) * now[0], now[2], Math.sin(angle) * now[0]);
		Vec3 goal = middle.add(0, now[3], 0);
		float in = BossIntro.during(time, 0, WAY) * (1 - BossIntro.during(time, length - WAY, WAY));
		in = in * in * (3 - 2 * in);
		return new Vec3[] {eyes.lerp(place, in), eyes.add(looks.scale(10)).lerp(goal, in)};
	}

	private static float[] at(float[][] path, float time) {
		int next = 1;
		while (next < path.length - 1 && time > path[next][0]) {
			next++;
		}
		float t = Mth.clamp((time - path[next - 1][0]) / (path[next][0] - path[next - 1][0]), 0, 1);
		float[] place = new float[4];
		for (int i = 0; i < 4; i++) {
			// Through all places without stopping at any of them.
			float a = path[Math.max(0, next - 2)][i + 1];
			float b = path[next - 1][i + 1];
			float c = path[next][i + 1];
			float d = path[Math.min(path.length - 1, next + 1)][i + 1];
			place[i] = Mth.catmullrom(t, a, b, c, d);
		}
		return place;
	}

	/** Dark bars above and below, and how to go on. */
	static void bars(GuiGraphicsExtractor graphics, float partial) {
		if (!runs()) {
			return;
		}
		float time = age + partial;
		int high = Math.round(BAR * BossIntro.during(time, 0, WAY) * (1 - BossIntro.during(time, length - WAY, WAY)));
		graphics.fill(0, 0, graphics.guiWidth(), high, 0xFF000000);
		graphics.fill(0, graphics.guiHeight() - high, graphics.guiWidth(), graphics.guiHeight(), 0xFF000000);
		if (known && high > 20) {
			var font = Minecraft.getInstance().font;
			Component text = Component.translatable("message.crystalbound.scene.skip");
			graphics.text(font, text, graphics.guiWidth() - font.width(text) - 10, graphics.guiHeight() - high / 2 - 4, 0xFF9A90B0);
		}
	}
}
