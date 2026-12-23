package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.waypoint.Waypoint;
import io.github.crystalbound.waypoint.Waypoints;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.Vec3;

/** Knows all waypoints and shows the way to those with a marker: a small crystal with name and distance, at the edge of the screen if it is out of sight. */
public final class WaypointHud implements HudElement {
	static final Identifier ICON = Crystalbound.id("hud/waypoint");
	static final int ICON_SIZE = 11;
	/** Free for the bars of bosses and the names of places, and for everything around the hotbar. */
	private static final int TOP = 64;
	private static final int BOTTOM = 72;
	private static final int SIDE = 14;
	/** Closer than this the crystal itself is enough. */
	private static final double NEAR = 5;
	private static final double FADE = 4;
	private static final int ROW = 9;

	/** What was drawn last, for tests. */
	public record Mark(Waypoint waypoint, int x, int y, boolean edge) {
	}

	private static List<Waypoint> all = List.of();
	private static List<Mark> marks = List.of();

	static void register() {
		HudElementRegistry.addFirst(Crystalbound.id("waypoints"), new WaypointHud());
		ClientPlayNetworking.registerGlobalReceiver(Waypoints.ListPayload.TYPE, (payload, context) -> {
			all = payload.all();
			if (context.client().screen instanceof WaypointScreen screen) {
				screen.refresh();
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Waypoints.OpenPayload.TYPE, (payload, context) -> context.client().setScreen(new WaypointScreen(payload)));
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> all = List.of());
	}

	public static List<Waypoint> all() {
		return all;
	}

	public static List<Mark> marks() {
		return marks;
	}

	static Component distance(double blocks) {
		return blocks < 1000 ? Component.translatable("screen.crystalbound.waypoints.meters", Math.round(blocks))
				: Component.translatable("screen.crystalbound.waypoints.kilometers", String.format(java.util.Locale.ROOT, "%.1f", blocks / 1000));
	}

	static void icon(GuiGraphicsExtractor graphics, int x, int y, int rgb, float alpha) {
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ICON, x, y, ICON_SIZE, ICON_SIZE, ARGB.color(alpha, rgb));
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Minecraft client = Minecraft.getInstance();
		marks = List.of();
		if (client.player == null || client.options.hideGui || BossIntro.current() != null || StoryHud.busy()) {
			return;
		}
		List<Mark> drawn = new ArrayList<>();
		Vec3 eyes = client.player.getEyePosition(delta.getGameTimeDeltaPartialTick(false));
		// The nearest one takes its place first.
		all.stream().filter(w -> w.marker() && w.at().dimension() == client.level.dimension())
				.sorted(Comparator.comparingDouble(w -> w.at().pos().getCenter().distanceToSqr(eyes))).forEach(w -> mark(graphics, client, eyes, w, drawn));
		marks = List.copyOf(drawn);
	}

	private static void mark(GuiGraphicsExtractor graphics, Minecraft client, Vec3 eyes, Waypoint waypoint, List<Mark> drawn) {
		Vec3 goal = Vec3.atBottomCenterOf(waypoint.at().pos()).add(0, 1.7, 0);
		double distance = goal.distanceTo(eyes);
		float alpha = (float) Math.clamp((distance - NEAR) / FADE, 0, 1) * 0.9F;
		if (alpha < 0.05F) {
			return;
		}
		int halfWidth = graphics.guiWidth() / 2;
		int halfHeight = graphics.guiHeight() / 2;
		Camera camera = client.gameRenderer.getMainCamera();
		Vec3 screen = client.gameRenderer.projectPointToScreen(goal);
		double x = screen.x * halfWidth;
		double y = -screen.y * halfHeight;
		boolean behind = goal.subtract(camera.position()).dot(new Vec3(camera.forwardVector())) <= 0.01;
		if (behind) {
			// The projection turns everything behind the camera upside down. The way there is always to the side.
			x = -x;
			y = -y;
			double grow = halfWidth * 2 / Math.max(1, Math.abs(x));
			x = Math.abs(x) < 1 ? halfWidth * 2 : x * Math.max(1, grow);
		}
		int right = halfWidth - SIDE;
		int up = halfHeight - TOP;
		int down = halfHeight - BOTTOM;
		boolean edge = behind || Math.abs(x) > right || y < -up || y > down;
		if (edge) {
			x = Math.clamp(x, -right, right);
			y = Math.clamp(y, -up, down);
		}
		int cx = halfWidth + (int) Math.round(x);
		int cy = halfHeight + (int) Math.round(y);
		// Others in the same direction stand below each other.
		for (int i = 0; i < drawn.size(); i++) {
			Mark other = drawn.get(i);
			if (Math.abs(other.x - cx) < 60 && Math.abs(other.y - cy) < ICON_SIZE + 2 * ROW + 2) {
				cy = other.y + ICON_SIZE + 2 * ROW + 3;
				i = -1;
			}
		}
		if (cy > graphics.guiHeight() - BOTTOM + 2 * ROW) {
			return;
		}
		drawn.add(new Mark(waypoint, cx, cy, edge));
		icon(graphics, cx - ICON_SIZE / 2, cy - ICON_SIZE / 2, waypoint.color().rgb, alpha);
		if (edge) {
			arrow(graphics, cx, cy, x <= -right ? -1 : x >= right ? 1 : 0, y <= -up ? -1 : y >= down ? 1 : 0, ARGB.color(alpha, waypoint.color().rgb));
		}
		text(graphics, client.font, Component.literal(waypoint.name()), cx, cy + 8, ARGB.color(alpha, 0xFFFFFF));
		text(graphics, client.font, distance(Math.sqrt(client.player.position().distanceToSqr(Vec3.atBottomCenterOf(waypoint.at().pos())))), cx, cy + 8 + ROW, ARGB.color(alpha, 0xC8C8D8));
	}

	/** Below the crystal, but never over the edge of the screen. */
	private static void text(GuiGraphicsExtractor graphics, Font font, Component text, int center, int y, int color) {
		int width = font.width(text);
		int x = Math.clamp(center - width / 2, 3, graphics.guiWidth() - width - 3);
		graphics.text(font, text, x, y, color, true);
	}

	private static void arrow(GuiGraphicsExtractor graphics, int cx, int cy, int dx, int dy, int color) {
		for (int i = 0; i < 3; i++) {
			int width = 2 - i;
			if (dx != 0) {
				int x = cx + dx * (8 + i);
				graphics.fill(x, cy - width, x + 1, cy + width + 1, color);
			} else if (dy < 0) {
				graphics.fill(cx - width, cy - 8 - i, cx + width + 1, cy - 7 - i, color);
			}
		}
	}
}
