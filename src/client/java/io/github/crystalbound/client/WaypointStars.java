package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.waypoint.Waypoints;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.util.Mth;

/** The stars that fill the screen on the way from one waypoint to another. */
final class WaypointStars {
	private static final int DARK = 0x080814;
	private static final int STARS = 320;
	private static final int EMPTYING = 30;

	/** Ticks until the screen is full, or 0 without stars. */
	private static int filling;
	private static int filled;
	/** Counts down while they go. */
	private static int emptying;

	private WaypointStars() {
	}

	static void register() {
		HudElementRegistry.addLast(Crystalbound.id("waypoint_stars"), WaypointStars::draw);
		ClientPlayNetworking.registerGlobalReceiver(Waypoints.StarsPayload.TYPE, (payload, context) -> {
			if (payload.ticks() > 0) {
				filling = payload.ticks();
				filled = 0;
				emptying = 0;
			} else if (filling > 0) {
				emptying = EMPTYING;
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> filling = emptying = 0);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (filling == 0 || client.level == null || client.isPaused()) {
				return;
			}
			filled++;
			// Nobody must be blind for ever.
			if (emptying == 0 && filled > filling + 60) {
				emptying = EMPTYING;
			}
			if (emptying > 0 && --emptying == 0) {
				filling = 0;
			}
		});
	}

	/** They fly past from the middle, more and more of them, and at last there is nothing else. */
	private static void draw(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		if (filling == 0) {
			return;
		}
		float partial = delta.getGameTimeDeltaPartialTick(false);
		float time = filled + partial;
		float left = emptying == 0 ? 1 : Math.max(0, emptying - partial) / EMPTYING;
		int width = graphics.guiWidth();
		int height = graphics.guiHeight();
		float share = Math.min(1, time / filling);
		graphics.fill(0, 0, width, height, BossIntro.color(DARK, (0.35F * BossIntro.during(share, 0, 0.4F) + 0.65F * BossIntro.during(share, 0.55F, 0.4F)) * left));
		float reach = Mth.sqrt(width * width + height * height) / 2;
		// Faster and faster.
		float way = 0.004F * time + 0.007F * time * time / filling;
		int count = Math.round(STARS * share);
		for (int i = 0; i < count; i++) {
			float far = Mth.frac(i * 0.7548777F + way * (0.6F + i % 7 * 0.13F));
			float angle = i * 2.399963F + time * 0.004F;
			float distance = (0.05F + far * far) * reach;
			int x = Math.round(width / 2F + Mth.cos(angle) * distance);
			int y = Math.round(height / 2F + Mth.sin(angle) * distance);
			float shine = Math.min(1, far * 5) * (0.65F + 0.35F * Mth.sin(time * 0.3F + i)) * left * Math.min(1, (count - i) / 20F);
			int color = i % 9 == 0 ? 0xFFE6A8 : i % 3 == 0 ? 0xA8D8FF : 0xFFFFFF;
			int size = far < 0.45F ? 1 : 2;
			graphics.fill(x, y, x + size, y + size, BossIntro.color(color, shine));
			if (far > 0.6F && i % 4 == 0) {
				int arm = 1 + Math.round(far * 3);
				graphics.fill(x - arm, y, x + size + arm, y + size, BossIntro.color(color, shine * 0.4F));
				graphics.fill(x, y - arm, x + size, y + size + arm, BossIntro.color(color, shine * 0.4F));
			}
		}
	}
}
