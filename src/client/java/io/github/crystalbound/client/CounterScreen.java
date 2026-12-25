package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.city.shop.Counter;
import io.github.crystalbound.city.shop.Counter.Offer;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The page of a shop or a board, as the server has written it. Goods stand in two columns, contracts and tests in wide rows. */
class CounterScreen extends Screen {
	private static final Identifier BACKGROUND = Crystalbound.id("textures/gui/counter.png");
	private static final int WIDTH = 304;
	private static final int HEIGHT = 208;
	private static final int TOP = 26;
	private static final int LIGHT = 0xFFF6E2B4;
	private static final int DIM = 0xFFA08C6C;
	private static final int RED = 0xFFF08070;
	private static final int GREEN = 0xFF8CE07C;
	private static final int INK = 0xFF4A3524;
	private static final int FADED = 0xFF8A7258;

	private Counter.PagePayload page;
	private int leaf;
	private int left;
	private int top;
	/** What the mouse is on. */
	private Offer shown;

	CounterScreen(Counter.PagePayload page) {
		super(page.title());
		this.page = page;
	}

	/** After a deal the same page comes again: the player stays where they were. */
	static void show(net.minecraft.client.Minecraft client, Counter.PagePayload page) {
		CounterScreen screen = new CounterScreen(page);
		if (client.screen instanceof CounterScreen open && open.page.title().equals(page.title()) && open.page.tab() == page.tab()) {
			screen.leaf = Math.min(open.leaf, screen.leaves() - 1);
		}
		client.setScreen(screen);
	}

	private int perLeaf() {
		return page.cards() ? 5 : 10;
	}

	private int leaves() {
		return Math.max(1, (page.offers().size() + perLeaf() - 1) / perLeaf());
	}

	@Override
	protected void init() {
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT) / 2 + (page.tabs().isEmpty() ? 0 : 7);
		int x = left + 8;
		for (int i = 0; i < page.tabs().size(); i++) {
			Component name = page.tabs().get(i);
			int wide = font.width(name) + 14;
			int number = i;
			addRenderableWidget(new PaintedButton(x, top - 14, wide, 15, name, () -> choose(Counter.TABS + number), (graphics, self, mouseX, mouseY) -> {
				boolean here = page.tab() == number;
				graphics.fill(self.getX(), self.getY(), self.getX() + wide, self.getY() + 15, 0xFF2A1C10);
				graphics.fill(self.getX() + 1, self.getY() + 1, self.getX() + wide - 1, self.getY() + 15, here ? 0xFFD2A24C : on(self) ? 0xFF8A6A3C : 0xFF5C4026);
				graphics.fill(self.getX() + 2, self.getY() + 2, self.getX() + wide - 2, self.getY() + 15, here ? 0xFF2F4A6C : on(self) ? 0xFF54402A : 0xFF3E2C1A);
				graphics.text(font, self.getMessage(), self.getX() + 7, self.getY() + 5, here ? 0xFFFFFFFF : LIGHT, false);
			}));
			x += wide + 2;
		}
		for (int i = leaf * perLeaf(); i < Math.min(page.offers().size(), (leaf + 1) * perLeaf()); i++) {
			Offer offer = page.offers().get(i);
			int at = i % perLeaf();
			int number = i;
			PaintedButton button = page.cards() ? new PaintedButton(left + 8, top + TOP + at * 27, 288, 26, offer.name(), () -> choose(number), (graphics, self, mouseX, mouseY) -> card(graphics, self, offer))
					: new PaintedButton(left + 8 + at % 2 * 145, top + TOP + at / 2 * 27, 143, 25, offer.name(), () -> choose(number), (graphics, self, mouseX, mouseY) -> good(graphics, self, offer));
			addRenderableWidget(button);
		}
		if (leaves() > 1) {
			for (int way = -1; way <= 1; way += 2) {
				int step = way;
				addRenderableWidget(new PaintedButton(left + (way < 0 ? 246 : 280), top + 188, 14, 12, Component.literal(way < 0 ? "<" : ">"), () -> {
					leaf = Math.floorMod(leaf + step, leaves());
					rebuildWidgets();
				}, (graphics, self, mouseX, mouseY) -> {
					graphics.fill(self.getX(), self.getY(), self.getX() + 14, self.getY() + 12, on(self) ? 0xFFD2A24C : 0xFF6A4A2C);
					graphics.text(font, self.getMessage(), self.getX() + 5, self.getY() + 2, LIGHT, false);
				}));
			}
		}
	}

	private void choose(int number) {
		ClientPlayNetworking.send(new Counter.ChoicePayload(number));
	}

	/** A click leaves the focus on a button, which only counts for whoever uses the keyboard. */
	private boolean on(PaintedButton button) {
		return minecraft.getLastInputType().isKeyboard() ? button.isFocused() : button.isHovered();
	}

	private int have(ItemStack price) {
		return minecraft.player.getInventory().countItem(price.getItem());
	}

	private void frame(GuiGraphicsExtractor graphics, PaintedButton self, Offer offer) {
		boolean hot = on(self);
		if (hot) {
			shown = offer;
		}
		int x = self.getX();
		int y = self.getY();
		int right = x + self.getWidth();
		int bottom = y + self.getHeight();
		graphics.fill(x, y, right, bottom, hot ? 0xFFF0CC78 : offer.open() ? 0xFF8A6A3C : 0xFF4A3A28);
		graphics.fill(x + 1, y + 1, right - 1, bottom - 1, hot && offer.open() ? 0xFF5A4830 : 0xFF3C2C1C);
		graphics.fill(x + 1, y + 1, x + 21, bottom - 1, 0xFF2A1E12);
		graphics.item(offer.icon(), x + 3, y + 4);
		graphics.itemDecorations(font, offer.icon(), x + 3, y + 4);
		if (!offer.open()) {
			graphics.fill(x + 1, y + 1, x + 21, bottom - 1, 0x90241A10);
		}
	}

	private String fit(Component text, int wide) {
		String whole = text.getString();
		return font.width(whole) <= wide ? whole : font.plainSubstrByWidth(whole, wide - 6) + "...";
	}

	private void good(GuiGraphicsExtractor graphics, PaintedButton self, Offer offer) {
		frame(graphics, self, offer);
		int x = self.getX();
		int y = self.getY();
		graphics.text(font, fit(offer.name(), 116), x + 24, y + 3, offer.open() ? LIGHT : DIM, false);
		if (!offer.price().isEmpty()) {
			price(graphics, offer.price(), x + 24, y + 13, !offer.open() ? DIM : have(offer.price()) >= offer.price().getCount() ? GREEN : RED);
		}
		graphics.text(font, offer.side(), x + 140 - font.width(offer.side()), y + 14, offer.open() ? DIM : RED, false);
	}

	private void price(GuiGraphicsExtractor graphics, ItemStack price, int x, int y, int color) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(0.6F, 0.6F);
		graphics.item(price, 0, 0);
		graphics.pose().popMatrix();
		graphics.text(font, String.valueOf(price.getCount()), x + 12, y + 1, color, false);
	}

	private void card(GuiGraphicsExtractor graphics, PaintedButton self, Offer offer) {
		frame(graphics, self, offer);
		int x = self.getX();
		int y = self.getY();
		int side = font.width(offer.side());
		graphics.text(font, fit(offer.name(), 254 - side), x + 25, y + 4, offer.open() ? LIGHT : DIM, false);
		graphics.text(font, offer.side(), x + 284 - side, y + 4, offer.open() ? 0xFFF2C860 : DIM, false);
		graphics.text(font, fit(offer.info(), 258), x + 25, y + 15, offer.open() ? 0xFFCDB588 : 0xFF86745A, false);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, left, top, 0, 0, WIDTH, HEIGHT, 512, 256);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		shown = null;
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.text(font, title, left + 11, top + 10, LIGHT, true);
		ItemStack money = new ItemStack(Items.EMERALD);
		String purse = String.valueOf(have(money));
		graphics.text(font, purse, left + 290 - font.width(purse), top + 10, LIGHT, true);
		graphics.pose().pushMatrix();
		graphics.pose().translate(left + 286 - font.width(purse) - 11, top + 8.5F);
		graphics.pose().scale(0.7F, 0.7F);
		graphics.item(money, 0, 0);
		graphics.pose().popMatrix();
		Component text = shown != null && !shown.info().getString().isEmpty() ? shown.info() : page.text();
		int y = top + 170;
		boolean named = shown != null && !shown.info().getString().isEmpty() && font.width(shown.name()) > 0;
		if (named) {
			graphics.text(font, shown.name(), left + 14, y - 1, INK, false);
			y += 10;
		}
		List<FormattedCharSequence> lines = font.split(text, 226);
		for (int i = 0; i < Math.min(named ? 2 : 3, lines.size()); i++) {
			graphics.text(font, lines.get(i), left + 14, y + i * 10, named ? FADED : INK, false);
		}
		if (leaves() > 1) {
			String number = leaf + 1 + "/" + leaves();
			graphics.text(font, number, left + 270 - font.width(number) / 2, top + 190, INK, false);
		}
		if (page.offers().isEmpty()) {
			Component nothing = Component.translatable("screen.crystalbound.shop.nothing");
			graphics.text(font, nothing, left + (WIDTH - font.width(nothing)) / 2, top + 88, DIM, false);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
