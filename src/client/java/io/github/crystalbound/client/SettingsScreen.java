package io.github.crystalbound.client;

import io.github.crystalbound.client.ClientSettings.Setting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Three switches for whoever finds the last fight too much. Opened from the book. */
public final class SettingsScreen extends Screen {
	private static final int WIDTH = 236;
	private static final int ROW = 40;
	private static final int TITLE = 24;
	private static final int INK = 0xFF3B2414;
	private static final int PALE = 0xFF7A6248;

	private final Screen before;

	public SettingsScreen(Screen before) {
		super(Component.translatable("screen.crystalbound.settings"));
		this.before = before;
	}

	private int left() {
		return (width - WIDTH) / 2;
	}

	private int top() {
		return (height - TITLE - ROW * Setting.values().length - 8) / 2;
	}

	@Override
	protected void init() {
		for (Setting setting : Setting.values()) {
			addRenderableWidget(new PaintedButton(left() + 8, top() + TITLE + setting.ordinal() * ROW, WIDTH - 16, ROW - 4, Component.translatable(setting.key()), () -> ClientSettings.set(setting, !ClientSettings.get(setting)),
					(graphics, self, mouseX, mouseY) -> paint(graphics, self, setting)));
		}
	}

	private void paint(GuiGraphicsExtractor graphics, PaintedButton self, Setting setting) {
		int x = self.getX();
		int y = self.getY();
		int right = self.getRight();
		boolean on = ClientSettings.get(setting);
		graphics.fill(x, y, right, self.getBottom(), self.isHoveredOrFocused() ? 0xFFEFDDB4 : 0xFFE6D2A6);
		graphics.fill(x, self.getBottom() - 1, right, self.getBottom(), 0x40402010);
		graphics.text(font, self.getMessage(), x + 6, y + 5, INK, false);
		var lines = font.split(Component.translatable(setting.key() + ".info"), WIDTH - 72);
		for (int i = 0; i < Math.min(2, lines.size()); i++) {
			graphics.text(font, lines.get(i), x + 6, y + 16 + i * 9, PALE, false);
		}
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
		int bottom = top() + TITLE + ROW * Setting.values().length + 4;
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
