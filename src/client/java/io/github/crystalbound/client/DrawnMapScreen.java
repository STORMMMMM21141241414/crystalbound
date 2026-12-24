package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.city.Maps;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;

/** A drawn map: the cities, the villages and whatever else somebody has marked. North is at the top. */
class DrawnMapScreen extends Screen {
	private static final Identifier BACKGROUND = Crystalbound.id("textures/gui/drawn_map.png");
	private static final int WIDTH = 256;
	private static final int HEIGHT = 206;
	private static final int INK = 0xFF4A3524;
	/** The free part of the sheet. */
	private static final int SHEET_X = 24;
	private static final int SHEET_Y = 30;
	private static final int SHEET_WIDE = 208;
	private static final int SHEET_HIGH = 128;

	private final Maps.MapPayload map;

	DrawnMapScreen(Maps.MapPayload map) {
		super(map.title());
		this.map = map;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, (width - WIDTH) / 2, (height - HEIGHT) / 2, 0, 0, WIDTH, HEIGHT, 256, 256);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		int left = (width - WIDTH) / 2;
		int top = (height - HEIGHT) / 2;
		graphics.text(font, title, left + (WIDTH - font.width(title)) / 2, top + 14, INK, false);
		double lowX = Double.MAX_VALUE;
		double lowZ = Double.MAX_VALUE;
		double highX = -Double.MAX_VALUE;
		double highZ = -Double.MAX_VALUE;
		for (Maps.Mark mark : map.marks()) {
			lowX = Math.min(lowX, mark.x());
			highX = Math.max(highX, mark.x());
			lowZ = Math.min(lowZ, mark.z());
			highZ = Math.max(highZ, mark.z());
		}
		double scale = Math.max(8, Math.max((highX - lowX) / SHEET_WIDE, (highZ - lowZ) / SHEET_HIGH));
		Maps.Mark pointed = null;
		for (Maps.Mark mark : map.marks()) {
			int x = left + SHEET_X + SHEET_WIDE / 2 + (int) ((mark.x() - (lowX + highX) / 2) / scale);
			int y = top + SHEET_Y + SHEET_HIGH / 2 + (int) ((mark.z() - (lowZ + highZ) / 2) / scale);
			graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, x - 8, y - 8, mark.sign().ordinal() * 16, 208, 16, 16, 256, 256);
			if (mark.sign() == Maps.Sign.CITY) {
				graphics.text(font, mark.name(), Math.clamp(x - font.width(mark.name()) / 2, left + 16, left + WIDTH - 16 - font.width(mark.name())), y > top + SHEET_Y + SHEET_HIGH - 12 ? y - 17 : y + 9, INK, false);
			}
			if (Math.abs(mouseX - x) < 7 && Math.abs(mouseY - y) < 7) {
				pointed = mark;
			}
		}
		if (pointed != null) {
			graphics.text(font, pointed.name(), left + 24, top + 176, INK, false);
			graphics.text(font, pointed.x() + ", " + pointed.z(), left + 24, top + 186, 0xFF8A7258, false);
		} else {
			List<FormattedCharSequence> lines = font.split(map.text(), 208);
			for (int i = 0; i < Math.min(2, lines.size()); i++) {
				graphics.text(font, lines.get(i), left + 24, top + 176 + i * 10, INK, false);
			}
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
