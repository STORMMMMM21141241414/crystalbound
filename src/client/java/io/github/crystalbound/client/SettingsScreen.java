package io.github.crystalbound.client;

import io.github.crystalbound.client.ClientSettings.Setting;
import io.github.crystalbound.client.map.DioramaMap;
import io.github.crystalbound.client.map.DioramaMinimap;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Switches for whoever finds the great fights too much, and a page for the world map if Diorama is installed. Opened from the book. */
public final class SettingsScreen extends Screen {
	private static final int WIDTH = 236;
	private static final int ROW = 40;
	private static final int TITLE = 24;
	private static final int INK = 0xFF3B2414;
	private static final int PALE = 0xFF7A6248;

	private final Screen before;
	private boolean map;

	public SettingsScreen(Screen before) {
		super(Component.translatable("screen.crystalbound.settings"));
		this.before = before;
	}

	private int left() {
		return (width - WIDTH) / 2;
	}

	private int top() {
		return (height - TITLE - ROW * rows() - 8) / 2;
	}

	private List<Setting> shown() {
		return Arrays.stream(Setting.values()).filter(setting -> setting.isMap() == map).toList();
	}

	/** The map has the radius as one more row. */
	private int rows() {
		return shown().size() + (map ? 1 : 0);
	}

	/** Whether this Diorama is one the setting works with. */
	private static boolean works(Setting setting) {
		return switch (setting) {
			case MAP_WALKED -> DioramaMap.canWalk();
			case MAP_ICONS -> DioramaMap.canHideIcons();
			case MAP_MINIMAP -> DioramaMinimap.works();
			default -> true;
		};
	}

	@Override
	protected void init() {
		List<Setting> shown = shown();
		for (int i = 0; i < shown.size(); i++) {
			Setting setting = shown.get(i);
			PaintedButton button = addRenderableWidget(new PaintedButton(left() + 8, top() + TITLE + i * ROW, WIDTH - 16, ROW - 4, Component.translatable(setting.key()), () -> ClientSettings.set(setting, !ClientSettings.get(setting)),
					(graphics, self, mouseX, mouseY) -> paint(graphics, self, setting)));
			button.active = works(setting);
		}
		if (map) {
			int y = top() + TITLE + shown.size() * ROW;
			addRenderableOnly((graphics, mouseX, mouseY, partialTick) -> paintRadius(graphics, left() + 8, y));
			radiusButton(left() + WIDTH - 50, y + 11, -1);
			radiusButton(left() + WIDTH - 24, y + 11, 1);
		}
		if (DioramaMap.installed()) {
			Component other = Component.translatable("screen.crystalbound.settings.page." + (map ? "fights" : "map"));
			int wide = font.width(other) + 8;
			addRenderableWidget(new PaintedButton(left() + WIDTH - 8 - wide, top() + 6, wide, 14, other, () -> {
				map = !map;
				rebuildWidgets();
			}, (graphics, self, mouseX, mouseY) -> {
				graphics.fill(self.getX(), self.getY(), self.getRight(), self.getBottom(), self.isHoveredOrFocused() ? 0xFF7F4FC0 : 0xFF6B3FA8);
				graphics.text(font, other, self.getX() + 4, self.getY() + 3, 0xFFFFFFFF, false);
			}));
		}
	}

	private void radiusButton(int x, int y, int step) {
		Component sign = Component.literal(step < 0 ? "-" : "+");
		PaintedButton button = addRenderableWidget(new PaintedButton(x, y, 14, 14, sign, () -> ClientSettings.setMapRadius(ClientSettings.mapRadius() + step), (graphics, self, mouseX, mouseY) -> {
			graphics.fill(self.getX(), self.getY(), self.getRight(), self.getBottom(), 0xFF26110A);
			graphics.fill(self.getX() + 1, self.getY() + 1, self.getRight() - 1, self.getBottom() - 1, self.active && self.isHoveredOrFocused() ? 0xFF7F4FC0 : self.active ? 0xFF6B3FA8 : 0xFF6E5A46);
			graphics.text(font, sign, self.getX() + (15 - font.width(sign)) / 2, self.getY() + 3, 0xFFFFFFFF, false);
		}));
		button.active = DioramaMap.canWalk();
	}

	private void paintRadius(GuiGraphicsExtractor graphics, int x, int y) {
		int right = x + WIDTH - 16;
		graphics.fill(x, y, right, y + ROW - 4, 0xFFE6D2A6);
		graphics.fill(x, y + ROW - 5, right, y + ROW - 4, 0x40402010);
		graphics.text(font, Component.translatable("screen.crystalbound.settings.map_radius"), x + 6, y + 5, INK, false);
		info(graphics, Component.translatable("screen.crystalbound.settings.map_radius.info"), x, y);
		String number = Integer.toString(ClientSettings.mapRadius());
		graphics.text(font, number, right - 22 - font.width(number) / 2, y + 14, INK, false);
	}

	private void info(GuiGraphicsExtractor graphics, Component text, int x, int y) {
		var lines = font.split(text, WIDTH - 72);
		for (int i = 0; i < Math.min(2, lines.size()); i++) {
			graphics.text(font, lines.get(i), x + 6, y + 16 + i * 9, PALE, false);
		}
	}

	private void paint(GuiGraphicsExtractor graphics, PaintedButton self, Setting setting) {
		int x = self.getX();
		int y = self.getY();
		int right = self.getRight();
		boolean on = self.active && ClientSettings.get(setting);
		graphics.fill(x, y, right, self.getBottom(), self.isHoveredOrFocused() ? 0xFFEFDDB4 : 0xFFE6D2A6);
		graphics.fill(x, self.getBottom() - 1, right, self.getBottom(), 0x40402010);
		graphics.text(font, self.getMessage(), x + 6, y + 5, INK, false);
		info(graphics, Component.translatable(self.active ? setting.key() + ".info" : "screen.crystalbound.settings.map_other"), x, y);
		// The switch.
		int at = right - 38;
		graphics.fill(at, y + 11, at + 32, y + 25, 0xFF26110A);
		graphics.fill(at + 1, y + 12, at + 31, y + 24, on ? 0xFF6B3FA8 : 0xFF6E5A46);
		graphics.fill(on ? at + 19 : at + 2, y + 13, on ? at + 30 : at + 13, y + 23, 0xFFF6E8C8);
		Component text = Component.translatable("screen.crystalbound.settings." + (on ? "on" : "off"));
		graphics.text(font, text, on ? at + 4 : at + 15, y + 14, 0xFFFFFFFF, false);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		int bottom = top() + TITLE + ROW * rows() + 4;
		graphics.fill(left() - 3, top() - 3, left() + WIDTH + 3, bottom + 3, 0xFF26110A);
		graphics.fill(left() - 2, top() - 2, left() + WIDTH + 2, bottom + 2, 0xFF5A2E1A);
		graphics.fill(left(), top(), left() + WIDTH, bottom, 0xFFF3E3BC);
		graphics.text(font, title, (width - font.width(title)) / 2, top() + 9, INK, false);
	}

	@Override
	public void onClose() {
		minecraft.setScreen(before);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
