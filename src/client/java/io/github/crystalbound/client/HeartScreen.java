package io.github.crystalbound.client;

import io.github.crystalbound.ModItems;
import io.github.crystalbound.story.last.HeartAnswerPayload;
import io.github.crystalbound.story.last.HeartPayload;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** Asks before the cycle begins again, and shows how many have agreed if there are several players. */
public final class HeartScreen extends Screen {
	private static final int WIDTH = 290;
	private static final int BUTTON = 100;
	/** Ticks before anybody can agree, so that nobody does it by accident. */
	private static final int PATIENCE = 30;
	private static final int LILAC = 0xFFC890FF;
	private static final int TEXT = 0xFFE6DCF0;
	private static final int FADED = 0xFF9A8CAC;
	private static final int WARNING = 0xFFFF8C7C;
	private static final int GOOD = 0xFF9CE0A0;

	private HeartPayload state;
	private boolean agreed;
	private int age;
	private PaintedButton yes;
	private int top;

	private HeartScreen(HeartPayload state) {
		super(Component.translatable("screen.crystalbound.heart"));
		this.state = state;
	}

	static void receive(Minecraft client, HeartPayload payload) {
		HeartScreen open = client.screen instanceof HeartScreen screen ? screen : null;
		if (payload.needed() <= 0) {
			close(client);
		} else if (open != null) {
			open.state = payload;
		} else {
			client.setScreen(new HeartScreen(payload));
		}
	}

	/** Without an answer: it is over. */
	static void close(Minecraft client) {
		if (client.screen instanceof HeartScreen) {
			client.setScreen(null);
		}
	}

	private boolean several() {
		return state.needed() > 1;
	}

	@Override
	protected void init() {
		int height = page(null, 0);
		top = Math.max(4, (this.height - height - 30) / 2);
		int y = top + height + 8;
		yes = addRenderableWidget(new PaintedButton(width / 2 - BUTTON - 6, y, BUTTON, 20, Component.translatable("screen.crystalbound.heart.yes"), () -> {
			agreed = true;
			yes.active = false;
			ClientPlayNetworking.send(new HeartAnswerPayload(true));
		}, (graphics, button, mouseX, mouseY) -> paint(graphics, button, 0xFF5A2A8C, LILAC)));
		yes.active = !agreed && age >= PATIENCE;
		addRenderableWidget(new PaintedButton(width / 2 + 6, y, BUTTON, 20, Component.translatable("screen.crystalbound.heart.no"), this::onClose,
				(graphics, button, mouseX, mouseY) -> paint(graphics, button, 0xFF2C2638, FADED)));
	}

	private void paint(GuiGraphicsExtractor graphics, PaintedButton button, int ground, int edge) {
		int x = button.getX();
		int y = button.getY();
		int right = x + button.getWidth();
		int bottom = y + button.getHeight();
		boolean lit = button.active && button.isHoveredOrFocused();
		graphics.fill(x, y, right, bottom, button.active ? lit ? 0xFFFFFFFF : edge : 0xFF3A3244);
		graphics.fill(x + 1, y + 1, right - 1, bottom - 1, 0xFF0C0814);
		// Fills until it can be pressed.
		float share = button == yes && !agreed ? Math.min(1, age / (float) PATIENCE) : 1;
		graphics.fill(x + 1, y + 1, x + 1 + Math.round((button.getWidth() - 2) * share), bottom - 1, button.active ? ground : 0xFF1E1828);
		graphics.text(font, button.getMessage(), x + (button.getWidth() - font.width(button.getMessage())) / 2, y + 6, button.active ? 0xFFFFFFFF : 0xFF7A7084);
	}

	@Override
	public void tick() {
		age++;
		yes.active = !agreed && age >= PATIENCE;
	}

	/** Leaving it is a no, also after a yes. */
	@Override
	public void onClose() {
		ClientPlayNetworking.send(new HeartAnswerPayload(false));
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		int left = (width - WIDTH) / 2 - 10;
		int right = width - left;
		int bottom = yes.getY() + 28;
		graphics.fill(left - 1, top - 5, right + 1, bottom + 1, 0xFF6A38A8);
		graphics.fillGradient(left, top - 4, right, bottom, 0xF8140A22, 0xF806030C);
		page(graphics, top);
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
	}

	/** Draws everything above the buttons, or without {@code graphics} only measures it. Returns the end of it. */
	private int page(GuiGraphicsExtractor graphics, int y) {
		int left = (width - WIDTH) / 2;
		if (graphics != null) {
			graphics.item(new ItemStack(ModItems.byName("heart_of_the_herald")), width / 2 - 8, y + 2);
		}
		y = centered(graphics, title, y + 21, LILAC);
		y = line(graphics, "lose", left, y + 5, WARNING, 0);
		for (int i = 1; i <= 3; i++) {
			y = line(graphics, "lose." + i, left, y, TEXT, 8);
		}
		y = line(graphics, "keep", left, y + 4, GOOD, 0);
		y = line(graphics, "keep.1", left, y, TEXT, 8);
		if (several()) {
			y = line(graphics, "all", left, y + 4, FADED, 0);
			y = centered(graphics, agreed ? Component.translatable("screen.crystalbound.heart.waiting") : Component.empty(), y + 4, FADED);
			y = centered(graphics, Component.translatable("screen.crystalbound.heart.agreed", state.agreed(), state.needed()), y, LILAC);
		}
		return y;
	}

	private int centered(GuiGraphicsExtractor graphics, Component text, int y, int color) {
		if (graphics != null) {
			graphics.text(font, text, (width - font.width(text)) / 2, y, color);
		}
		return y + 11;
	}

	private int line(GuiGraphicsExtractor graphics, String key, int left, int y, int color, int indent) {
		List<FormattedCharSequence> rows = font.split(Component.translatable("screen.crystalbound.heart." + key), WIDTH - indent);
		for (int i = 0; i < rows.size(); i++) {
			if (graphics != null) {
				if (indent > 0 && i == 0) {
					graphics.fill(left + 1, y + 3, left + 4, y + 6, 0xFF8A5CC0);
				}
				graphics.text(font, rows.get(i), left + indent, y, color);
			}
			y += 10;
		}
		return y + 1;
	}
}
