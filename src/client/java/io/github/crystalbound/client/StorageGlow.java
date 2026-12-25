package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.storage.Storage;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.BlockPos;
import net.minecraft.gizmos.GizmoStyle;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Chests that shine through walls: for a moment after something went in, and longer when somebody looks for something. */
public final class StorageGlow {
	private static final int STASHED = 60;
	private static final int FOUND = 600;
	private static final int FADE = 20;
	/** Labels beside each other on the screen. */
	private static final int LABELS = 12;

	/** {@code count}: how many of the wanted item lie there, 0 if nobody looks for one. */
	public record Glow(List<BlockPos> places, int count) {
		AABB box() {
			AABB box = new AABB(places.getFirst());
			for (BlockPos pos : places) {
				box = box.minmax(new AABB(pos));
			}
			return box.inflate(0.02);
		}
	}

	private static List<Glow> glows = List.of();
	private static ItemStack icon = ItemStack.EMPTY;
	private static String wanted = "";
	private static int left;

	private StorageGlow() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Storage.StashedPayload.TYPE, (payload, context) -> {
			clear();
			glows = payload.places().stream().map(pos -> new Glow(List.of(pos), 0)).toList();
			left = STASHED;
		});
		ClientPlayNetworking.registerGlobalReceiver(Storage.FoundPayload.TYPE, (payload, context) -> {
			if (context.client().screen instanceof FindScreen screen) {
				screen.show(payload);
			}
		});
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> clear());
		ClientTickEvents.END_CLIENT_TICK.register(StorageGlow::tick);
		HudElementRegistry.addFirst(Crystalbound.id("storage"), StorageGlow::labels);
	}

	static void find(ItemStack item, Component name, List<Glow> chests) {
		glows = List.copyOf(chests);
		icon = item;
		wanted = name.getString();
		left = FOUND;
	}

	private static void clear() {
		glows = List.of();
		icon = ItemStack.EMPTY;
		wanted = "";
		left = 0;
	}

	/** The name of the item somebody looks for, or nothing. */
	public static String wanted() {
		return wanted;
	}

	public static List<Glow> glows() {
		return glows;
	}

	private static void tick(Minecraft client) {
		if (left <= 0 || client.level == null || client.isPaused()) {
			return;
		}
		if (--left == 0) {
			clear();
			return;
		}
		int alpha = 255 * Math.min(left, FADE) / FADE;
		int color = icon.isEmpty() ? 0xFFC94A : 0xB678FF;
		for (Glow glow : glows) {
			Gizmos.cuboid(glow.box(), GizmoStyle.strokeAndFill(alpha << 24 | color, 3, alpha / 5 << 24 | color)).setAlwaysOnTop();
		}
	}

	/** Icon and number over the chests, also over those behind a wall. */
	private static void labels(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Minecraft client = Minecraft.getInstance();
		if (left <= 0 || icon.isEmpty() || client.player == null || client.options.hideGui) {
			return;
		}
		int halfWidth = graphics.guiWidth() / 2;
		int halfHeight = graphics.guiHeight() / 2;
		var camera = client.gameRenderer.getMainCamera();
		List<int[]> drawn = new ArrayList<>();
		// The nearest come first.
		for (Glow glow : glows.subList(0, Math.min(LABELS, glows.size()))) {
			Vec3 goal = glow.box().getCenter().add(0, 0.8, 0);
			Vec3 screen = client.gameRenderer.projectPointToScreen(goal);
			double x = screen.x * halfWidth;
			double y = -screen.y * halfHeight;
			if (goal.subtract(camera.position()).dot(new Vec3(camera.forwardVector())) <= 0.01) {
				// Turned upside down behind the camera
				x = x > 0 ? -halfWidth : halfWidth;
				y = 0;
			}
			int cx = halfWidth + (int) Math.clamp(x, 30 - halfWidth, halfWidth - 30);
			int cy = halfHeight + (int) Math.clamp(y, 30 - halfHeight, halfHeight - 70);
			for (int i = 0; i < drawn.size(); i++) {
				if (Math.abs(drawn.get(i)[0] - cx) < 44 && Math.abs(drawn.get(i)[1] - cy) < 19) {
					cy = drawn.get(i)[1] + 19;
					i = -1;
				}
			}
			if (cy > graphics.guiHeight() - 50) {
				continue;
			}
			drawn.add(new int[] {cx, cy});
			Component text = Component.literal(String.format(java.util.Locale.ROOT, "%,d", glow.count()));
			int wide = 18 + client.font.width(text) + 4;
			graphics.fill(cx - wide / 2, cy - 9, cx - wide / 2 + wide, cy + 9, 0xB0180C28);
			graphics.item(icon, cx - wide / 2 + 1, cy - 8);
			graphics.text(client.font, text, cx - wide / 2 + 19, cy - 4, 0xFFFFFFFF, true);
		}
	}
}
