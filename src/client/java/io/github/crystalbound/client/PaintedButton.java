package io.github.crystalbound.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

/** A button that draws itself with a small function. */
class PaintedButton extends AbstractButton {
	interface Painter {
		void paint(GuiGraphicsExtractor graphics, PaintedButton button, int mouseX, int mouseY);
	}

	private final Runnable action;
	private final Painter painter;

	PaintedButton(int x, int y, int width, int height, Component message, Runnable action, Painter painter) {
		super(x, y, width, height, message);
		this.action = action;
		this.painter = painter;
	}

	@Override
	public void onPress(InputWithModifiers input) {
		action.run();
	}

	@Override
	protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		painter.paint(graphics, this, mouseX, mouseY);
	}

	void paintVanilla(GuiGraphicsExtractor graphics) {
		extractDefaultSprite(graphics);
	}

	@Override
	protected void updateWidgetNarration(NarrationElementOutput output) {
		defaultButtonNarrationText(output);
	}
}
