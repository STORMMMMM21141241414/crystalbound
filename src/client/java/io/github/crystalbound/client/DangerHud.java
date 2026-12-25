package io.github.crystalbound.client;

import io.github.crystalbound.Network;
import io.github.crystalbound.core.DangerMath;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

/** Names the biome and its danger level for a few seconds after either changes, but never where a title is. */
public final class DangerHud implements HudElement {
	private static final long SHOW_MILLIS = 4000;
	/** The title of the same place may come a little later. */
	private static final long WAIT_MILLIS = 700;
	private static Network.DangerPayload current;
	/** Time it still has on the screen. It stands still while there is a title. */
	private static long left;
	private static long last;

	static void show(Network.DangerPayload payload) {
		current = payload;
		left = SHOW_MILLIS + WAIT_MILLIS;
		last = Util.getMillis();
	}

	/** For tests. */
	public static boolean visible() {
		return left > 0 && left <= SHOW_MILLIS && !covered();
	}

	private static boolean covered() {
		return StoryHud.busy() || BossIntro.current() != null;
	}

	public static ChatFormatting color(int danger) {
		return switch (DangerMath.warning(danger, CrystalboundClient.progress().level())) {
			case GREEN -> ChatFormatting.GREEN;
			case YELLOW -> ChatFormatting.YELLOW;
			case RED -> ChatFormatting.RED;
		};
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Minecraft client = Minecraft.getInstance();
		long now = Util.getMillis();
		if (!covered()) {
			left -= now - last;
		}
		last = now;
		if (current == null || !visible() || client.player == null || client.options.hideGui) {
			return;
		}
		int x = graphics.guiWidth() / 2;
		graphics.centeredText(client.font, Component.translatable(current.biomeKey()), x, 24, 0xFFFFFFFF);
		graphics.centeredText(client.font, Component.translatable("hud.crystalbound.danger", current.danger())
				.withStyle(color(current.danger())), x, 36, 0xFFFFFFFF);
	}
}
