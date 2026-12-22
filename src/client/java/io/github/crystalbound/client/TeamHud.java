package io.github.crystalbound.client;

import io.github.crystalbound.PalData;
import io.github.crystalbound.PalTeam;
import io.github.crystalbound.core.Leveling;
import io.github.crystalbound.core.PlayerProgress;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/** Player level and the five team slots on the left edge. */
final class TeamHud implements HudElement {
	private static final int WIDTH = 92;
	private static final int ROW = 20;

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.options.hideGui || client.screen != null) {
			return;
		}
		Font font = client.font;
		PalTeam team = CrystalboundClient.team();
		int x = 4;
		int y = Math.max(4, (graphics.guiHeight() - 16 - team.members().size() * ROW) / 2);

		PlayerProgress progress = CrystalboundClient.progress();
		graphics.text(font, Component.translatable("hud.crystalbound.level", progress.level()), x, y, 0xFFFFFFFF);
		float share = progress.level() >= Leveling.MAX_LEVEL ? 1 : (float) progress.experience() / Leveling.needed(progress.level());
		bar(graphics, x, y + 10, WIDTH, share, 0xFFB47BFF);
		y += 16;

		for (int i = 0; i < team.members().size(); i++) {
			PalData pal = team.members().get(i);
			graphics.fill(x, y, x + WIDTH, y + ROW - 2, i == team.selected() ? 0xB0503A78 : 0x70000000);
			String level = String.valueOf(pal.level());
			graphics.text(font, font.plainSubstrByWidth(pal.displayName().getString(), WIDTH - 10 - font.width(level)), x + 3, y + 3,
					pal.ready() ? 0xFFFFFFFF : 0xFF909090);
			graphics.text(font, level, x + WIDTH - 3 - font.width(level), y + 3, 0xFFFFE08A);
			bar(graphics, x + 3, y + 13, WIDTH - 6, pal.health() / pal.maxHealth(), pal.ready() ? 0xFF5FD068 : 0xFFD0605F);
			y += ROW;
		}
	}

	private static void bar(GuiGraphicsExtractor graphics, int x, int y, int width, float share, int color) {
		graphics.fill(x, y, x + width, y + 3, 0xFF202020);
		graphics.fill(x, y, x + Math.round(width * Math.clamp(share, 0, 1)), y + 3, color);
	}
}
