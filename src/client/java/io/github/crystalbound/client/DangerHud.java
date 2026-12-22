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

/** Names the biome and its danger level for a few seconds after either changes. */
public final class DangerHud implements HudElement {
	private static final long SHOW_MILLIS = 4000;
	private static Network.DangerPayload current;
	private static long until;

	static void show(Network.DangerPayload payload) {
		current = payload;
		until = Util.getMillis() + SHOW_MILLIS;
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
		if (current == null || Util.getMillis() > until || client.player == null || client.options.hideGui || BossIntro.current() != null) {
			return;
		}
		int x = graphics.guiWidth() / 2;
		graphics.centeredText(client.font, Component.translatable(current.biomeKey()), x, 24, 0xFFFFFFFF);
		graphics.centeredText(client.font, Component.translatable("hud.crystalbound.danger", current.danger())
				.withStyle(color(current.danger())), x, 36, 0xFFFFFFFF);
	}
}
