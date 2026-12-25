package io.github.crystalbound.client;

import io.github.crystalbound.Network.Action;
import io.github.crystalbound.storage.Storage;
import io.github.crystalbound.storage.Storage.Found;
import io.github.crystalbound.storage.Storage.Pile;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** Everything that lies in the chests around. A click on it makes those shine that have it. */
public final class FindScreen extends Screen {
	private static final int WIDTH = 230;
	private static final int ROW = 20;
	private static final int ROWS = 8;
	private static final int TOP = 44;
	private static final int INK = 0xFF3A2010;
	private static final int PALE = 0xFF7A5C40;

	/** An item with all chests that have it, the nearest first. */
	private static final class Line {
		private final ItemStack icon;
		private final Component name;
		private final List<StorageGlow.Glow> chests = new ArrayList<>();
		private int count;
		private int carried;

		private Line(Pile pile) {
			icon = new ItemStack(pile.item());
			name = pile.name();
		}
	}

	private List<Line> all;
	private List<Line> shown = List.of();
	private EditBox search;
	private int first;
	/** Chosen with the arrow keys. */
	private int chosen;

	FindScreen() {
		super(Component.translatable("screen.crystalbound.find"));
	}

	private int left() {
		return (width - WIDTH) / 2;
	}

	private int top() {
		return Math.max(4, (height - TOP - ROW * ROWS - 6) / 2);
	}

	@Override
	protected void init() {
		String before = search == null ? "" : search.getValue();
		search = addRenderableWidget(new EditBox(font, left() + 8, top() + 22, WIDTH - 16, 16, Component.translatable("screen.crystalbound.find.hint")));
		search.setMaxLength(50);
		search.setHint(Component.translatable("screen.crystalbound.find.hint").withStyle(EditBox.SEARCH_HINT_STYLE));
		search.setValue(before);
		search.setResponder(text -> filter());
		setInitialFocus(search);
		if (all == null) {
			CrystalboundClient.send(Action.FIND, "");
		}
	}

	void show(Storage.FoundPayload payload) {
		Map<String, Line> lines = new LinkedHashMap<>();
		for (Found chest : payload.chests()) {
			for (Pile pile : chest.piles()) {
				Line line = line(lines, pile);
				line.count += pile.count();
				line.chests.add(new StorageGlow.Glow(chest.places(), pile.count()));
			}
		}
		payload.carried().forEach(pile -> line(lines, pile).carried += pile.count());
		all = new ArrayList<>(lines.values());
		all.sort(Comparator.comparing((Line line) -> line.chests.isEmpty()).thenComparing(line -> line.name.getString(), String.CASE_INSENSITIVE_ORDER));
		filter();
	}

	private static Line line(Map<String, Line> lines, Pile pile) {
		return lines.computeIfAbsent(Item.getId(pile.item().value()) + "/" + pile.name().getString(), key -> new Line(pile));
	}

	private void filter() {
		String text = search.getValue();
		shown = all == null ? List.of() : text.isBlank() ? all : all.stream().filter(line -> StorageButtons.matches(line.name, text)).toList();
		first = 0;
		chosen = 0;
	}

	/** The names that are listed, for tests. */
	public List<String> names() {
		return shown.stream().map(line -> line.name.getString()).toList();
	}

	private void choose(int index) {
		if (index < 0 || index >= shown.size() || shown.get(index).chests.isEmpty()) {
			return;
		}
		Line line = shown.get(index);
		StorageGlow.find(line.icon, line.name, line.chests);
		onClose();
	}

	private int row(double x, double y) {
		int row = (int) Math.floor((y - top() - TOP) / ROW);
		return x >= left() + 6 && x < left() + WIDTH - 6 && row >= 0 && row < ROWS && first + row < shown.size() ? first + row : -1;
	}

	private void scroll(int rows) {
		first = Math.clamp(first + rows, 0, Math.max(0, shown.size() - ROWS));
	}

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		int row = row(event.x(), event.y());
		if (row >= 0) {
			choose(row);
			return true;
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseScrolled(double x, double y, double dx, double dy) {
		scroll(-(int) Math.signum(dy) * 2);
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		switch (event.key()) {
			case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> choose(chosen);
			case GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_UP -> {
				chosen = Math.clamp(chosen + (event.key() == GLFW.GLFW_KEY_DOWN ? 1 : -1), 0, Math.max(0, shown.size() - 1));
				first = Math.clamp(first, chosen - ROWS + 1, chosen);
				scroll(0);
			}
			default -> {
				return super.keyPressed(event);
			}
		}
		return true;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		int bottom = top() + TOP + ROW * ROWS + 6;
		graphics.fill(left() - 3, top() - 3, left() + WIDTH + 3, bottom + 3, 0xFF26110A);
		graphics.fill(left() - 2, top() - 2, left() + WIDTH + 2, bottom + 2, 0xFF5A2E1A);
		graphics.fill(left(), top(), left() + WIDTH, bottom, 0xFFF3E3BC);
		graphics.text(font, title, (width - font.width(title)) / 2, top() + 8, INK, false);
		if (shown.isEmpty()) {
			Component text = Component.translatable("screen.crystalbound.find." + (all == null ? "wait" : "none"));
			graphics.text(font, text, (width - font.width(text)) / 2, top() + TOP + 30, PALE, false);
			return;
		}
		int over = row(mouseX, mouseY);
		for (int i = first; i < Math.min(shown.size(), first + ROWS); i++) {
			paint(graphics, shown.get(i), top() + TOP + (i - first) * ROW, over >= 0 ? i == over : i == chosen);
		}
		if (shown.size() > ROWS) {
			int track = ROW * ROWS;
			int size = Math.max(8, track * ROWS / shown.size());
			int at = top() + TOP + (track - size) * first / (shown.size() - ROWS);
			graphics.fill(left() + WIDTH - 4, at, left() + WIDTH - 2, at + size, 0xFF6B3FA8);
		}
	}

	private void paint(GuiGraphicsExtractor graphics, Line line, int y, boolean active) {
		int x = left() + 6;
		int right = left() + WIDTH - 6;
		graphics.fill(x, y, right, y + ROW - 2, active ? 0xFFEFDDB4 : 0xFFE6D2A6);
		if (active) {
			graphics.fill(x, y, x + 2, y + ROW - 2, 0xFF6B3FA8);
		}
		graphics.item(line.icon, x + 4, y + 1);
		String count = String.format(java.util.Locale.ROOT, "%,d", line.chests.isEmpty() ? line.carried : line.count);
		graphics.text(font, count, right - 4 - font.width(count), y + 1, INK, false);
		Component where = line.chests.isEmpty() ? Component.translatable("screen.crystalbound.find.only_you")
				: line.chests.size() == 1 ? Component.translatable("screen.crystalbound.find.chest") : Component.translatable("screen.crystalbound.find.chests", line.chests.size());
		if (!line.chests.isEmpty() && line.carried > 0) {
			where = where.copy().append(", ").append(Component.translatable("screen.crystalbound.find.carried", String.format(java.util.Locale.ROOT, "%,d", line.carried)));
		}
		graphics.text(font, font.plainSubstrByWidth(line.name.getString(), right - x - 32 - font.width(count)), x + 24, y + 1, INK, false);
		graphics.text(font, where, x + 24, y + 10, PALE, false);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
