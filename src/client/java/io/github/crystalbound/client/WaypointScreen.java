package io.github.crystalbound.client;

import static io.github.crystalbound.client.SkillScreen.*;

import io.github.crystalbound.waypoint.Waypoint;
import io.github.crystalbound.waypoint.WaypointBlock;
import io.github.crystalbound.waypoint.WaypointColor;
import io.github.crystalbound.waypoint.Waypoints;
import java.util.Comparator;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import org.lwjgl.glfw.GLFW;

/** The book of a waypoint: all of them on the left, the chosen one on the right with its name, colour and marker, and the way there. */
public final class WaypointScreen extends Screen {
	private static final int ROWS = 10;
	private static final int ROW = 13;
	private static final int SWATCH = 13;

	private final GlobalPos here;
	private final String problem;
	private GlobalPos chosen;
	/** While the player gives a name and a colour. */
	private boolean editing;
	private String typed;
	private WaypointColor color;
	private List<Waypoint> all;
	private int left;
	private int top;
	private int scrollRow;

	WaypointScreen(Waypoints.OpenPayload payload) {
		super(Component.translatable("screen.crystalbound.waypoints"));
		here = payload.here();
		problem = payload.problem();
		chosen = here;
		if (payload.naming()) {
			edit();
		} else {
			// The way to somewhere else is what most come for.
			sorted().stream().filter(w -> !w.at().equals(here)).findFirst().ifPresent(w -> chosen = w.at());
		}
	}

	/** This one first, then the nearest, then the other worlds. */
	private List<Waypoint> sorted() {
		return WaypointHud.all().stream().sorted(Comparator.comparing((Waypoint w) -> !w.at().equals(here)).thenComparing(w -> w.at().dimension() != here.dimension())
				.thenComparing(w -> w.at().dimension().identifier().toString()).thenComparingDouble(w -> w.at().pos().distSqr(here.pos()))).toList();
	}

	private Waypoint chosen() {
		return all.stream().filter(w -> w.at().equals(chosen)).findFirst().orElse(all.isEmpty() ? null : all.getFirst());
	}

	private void edit() {
		all = sorted();
		Waypoint waypoint = chosen();
		if (waypoint != null) {
			editing = true;
			typed = waypoint.name();
			color = waypoint.color();
		}
	}

	/** The list has changed. */
	void refresh() {
		if (minecraft != null) {
			rebuildWidgets();
		}
	}

	@Override
	protected void init() {
		all = sorted();
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT) / 2;
		scrollRow = Math.clamp(scrollRow, 0, maxScroll());
		Waypoint open = chosen();
		for (int i = scrollRow; i < Math.min(all.size(), scrollRow + ROWS); i++) {
			Waypoint waypoint = all.get(i);
			addRenderableWidget(new PaintedButton(left + LEFT_PAGE - 2, top + LIST_TOP + (i - scrollRow) * ROW, PAGE + 4, ROW, Component.literal(waypoint.name()), () -> {
				chosen = waypoint.at();
				editing = false;
				rebuildWidgets();
			}, (graphics, self, mouseX, mouseY) -> paintRow(graphics, self, waypoint, waypoint == open)));
		}
		if (open == null) {
			return;
		}
		if (editing) {
			addEditor(open);
			return;
		}
		int half = PAGE / 2 - 2;
		int x = left + RIGHT_PAGE;
		button(x, top + 120, half, "rename", LINE, () -> {
			edit();
			rebuildWidgets();
		});
		button(x + PAGE - half, top + 120, half, open.marker() ? "marker.on" : "marker.off", open.marker() ? GREEN : LINE,
				() -> ClientPlayNetworking.send(new Waypoints.EditPayload(new Waypoint(open.at(), open.name(), open.color(), !open.marker()))));
		if (!open.at().equals(here) && problem.isEmpty()) {
			button(x, top + 141, PAGE, "travel", RED, () -> {
				ClientPlayNetworking.send(new Waypoints.TravelPayload(here, open.at()));
				onClose();
			});
		}
	}

	private void addEditor(Waypoint open) {
		int x = left + RIGHT_PAGE;
		EditBox name = new EditBox(font, x + 5, top + 45, PAGE - 10, 10, Component.translatable("screen.crystalbound.waypoints.edit"));
		name.setMaxLength(Waypoint.NAME);
		name.setBordered(false);
		name.setTextColor(INK);
		name.setTextShadow(false);
		name.setValue(typed);
		name.setHighlightPos(0);
		name.setResponder(text -> typed = text);
		addRenderableWidget(name);
		setInitialFocus(name);
		for (WaypointColor one : WaypointColor.values()) {
			addRenderableWidget(new PaintedButton(x + one.ordinal() % 4 * 32 + 7, top + 73 + one.ordinal() / 4 * 21, SWATCH + 1, SWATCH + 4, one.label(), () -> color = one, (graphics, self, mouseX, mouseY) -> {
				if (one == color || self.isHoveredOrFocused()) {
					box(graphics, self.getX() - 2, self.getY() - 2, self.getWidth() + 4, self.getHeight() + 4, one == color ? MARKER : MARKER_LIGHT, one == color ? INK : DOTS);
				}
				WaypointHud.icon(graphics, self.getX() + 1, self.getY() + 3, one.rgb, 1);
				if (self.isHovered()) {
					graphics.setTooltipForNextFrame(font, self.getMessage(), mouseX, mouseY);
				}
			}));
		}
		button(x, top + 141, PAGE, "save", RED, () -> save(open));
	}

	private void save(Waypoint open) {
		ClientPlayNetworking.send(new Waypoints.EditPayload(new Waypoint(open.at(), typed, color, open.marker())));
		editing = false;
		rebuildWidgets();
	}

	private void button(int x, int y, int w, String key, int color, Runnable action) {
		Component label = Component.translatable("screen.crystalbound.waypoints." + key);
		addRenderableWidget(new PaintedButton(x, y, w, 17, label, action, (graphics, self, mouseX, mouseY) -> {
			relief(graphics, x, y, w, 17, color, self.isHoveredOrFocused());
			graphics.centeredText(font, label, x + w / 2, y + 5, CREAM);
		}));
	}

	private int maxScroll() {
		return Math.max(0, all.size() - ROWS);
	}

	/** The name of a world, also of one that another mod has added. */
	private static Component world(GlobalPos at) {
		var id = at.dimension().identifier();
		String key = "dimension.crystalbound." + id.getNamespace() + "." + id.getPath();
		return I18n.exists(key) ? Component.translatable(key) : Component.literal(id.getPath().replace('_', ' '));
	}

	private Component away(Waypoint waypoint) {
		return waypoint.at().dimension() == here.dimension() ? WaypointHud.distance(Math.sqrt(waypoint.at().pos().distSqr(here.pos()))) : world(waypoint.at());
	}

	private String fit(String text, int room) {
		return font.width(text) <= room ? text : font.plainSubstrByWidth(text, room - font.width("...")) + "...";
	}

	private void paintRow(GuiGraphicsExtractor graphics, PaintedButton self, Waypoint waypoint, boolean open) {
		int x = self.getX() + 2;
		int y = self.getY();
		if (open || self.isHoveredOrFocused()) {
			graphics.fill(self.getX(), y, self.getRight(), self.getBottom(), open ? MARKER : MARKER_LIGHT);
		}
		// Without a marker it is pale.
		WaypointHud.icon(graphics, x, y + 1, waypoint.color().rgb, waypoint.marker() ? 1 : 0.45F);
		Component value = waypoint.at().equals(here) ? Component.translatable("screen.crystalbound.waypoints.this") : away(waypoint);
		int end = x + PAGE - font.width(value);
		graphics.text(font, value, end, y + 3, FADED, false);
		String name = fit(waypoint.name(), end - x - 18);
		graphics.text(font, name, x + 15, y + 3, INK, false);
		dots(graphics, x + 18 + font.width(name), end - 2, y + 10);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		graphics.blit(BOOK, left, top, left + WIDTH, top + HEIGHT, 0, 1, 0, 1);
		int x = left + LEFT_PAGE;
		graphics.text(font, title.copy().withStyle(ChatFormatting.BOLD), x, top + PAGE_TOP + 2, INK, false);
		String count = String.valueOf(all.size());
		graphics.text(font, count, x + PAGE - font.width(count), top + PAGE_TOP + 2, FADED, false);
		graphics.fill(x, top + PAGE_TOP + 13, x + PAGE, top + PAGE_TOP + 14, LINE);
		if (maxScroll() > 0) {
			int track = ROWS * ROW;
			int size = track * ROWS / all.size();
			int from = top + LIST_TOP + (track - size) * scrollRow / maxScroll();
			graphics.fill(x + PAGE + 4, from, x + PAGE + 6, from + size, LINE);
		}
		Waypoint open = chosen();
		if (open != null) {
			if (editing) {
				paintEditor(graphics);
			} else {
				paintPage(graphics, open);
			}
		}
	}

	private void paintEditor(GuiGraphicsExtractor graphics) {
		int x = left + RIGHT_PAGE;
		heading(graphics, Component.translatable("screen.crystalbound.waypoints.edit").getString());
		box(graphics, x, top + 40, PAGE, 17, 0xFFF7ECCE, LINE);
		Component name = color.label();
		graphics.text(font, name, x + PAGE / 2 - font.width(name) / 2, top + 118, FADED, false);
	}

	private void heading(GuiGraphicsExtractor graphics, String text) {
		int x = left + RIGHT_PAGE;
		Component name = Component.literal(fit(text, PAGE - 14)).withStyle(ChatFormatting.BOLD);
		graphics.text(font, name, x + PAGE / 2 - font.width(name) / 2, top + PAGE_TOP + 2, INK, false);
		graphics.fill(x, top + PAGE_TOP + 13, x + PAGE, top + PAGE_TOP + 14, LINE);
	}

	private void paintPage(GuiGraphicsExtractor graphics, Waypoint open) {
		int x = left + RIGHT_PAGE;
		heading(graphics, open.name());
		picture(graphics, x + PAGE / 2 - 22, top + 30, 44, 44);
		ItemStack item = new ItemStack(Waypoints.BLOCK);
		item.set(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY.with(WaypointBlock.COLOR, open.color()));
		graphics.pose().pushMatrix();
		graphics.pose().translate(x + PAGE / 2 - 16, top + 36);
		graphics.pose().scale(2, 2);
		graphics.item(item, 0, 0);
		graphics.pose().popMatrix();
		BlockPos pos = open.at().pos();
		entry(graphics, "world", world(open.at()), 79);
		entry(graphics, "place", Component.literal(pos.getX() + " " + pos.getY() + " " + pos.getZ()), 92);
		boolean same = open.at().dimension() == here.dimension();
		entry(graphics, "distance", same ? away(open) : Component.translatable("screen.crystalbound.waypoints.far"), 105);
		String note = open.at().equals(here) ? all.size() < 2 ? "hint" : "here" : problem.isEmpty() ? null : problem;
		if (note != null) {
			Component text = Component.translatable("screen.crystalbound.waypoints." + note);
			graphics.text(font, text, x + PAGE / 2 - font.width(text) / 2, top + 146, open.at().equals(here) ? FADED : RED, false);
		}
	}

	private void entry(GuiGraphicsExtractor graphics, String key, Component value, int y) {
		int x = left + RIGHT_PAGE;
		Component label = Component.translatable("screen.crystalbound.waypoints." + key);
		graphics.text(font, label, x, top + y, INK, false);
		graphics.text(font, value, x + PAGE - font.width(value), top + y, FADED, false);
		dots(graphics, x + font.width(label) + 3, x + PAGE - font.width(value) - 2, top + y + 7);
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
		int row = Math.clamp(scrollRow - (int) Math.signum(scrollY), 0, maxScroll());
		if (row != scrollRow) {
			scrollRow = row;
			rebuildWidgets();
		}
		return true;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (editing && (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER)) {
			save(chosen());
			return true;
		}
		if (!editing && minecraft.options.keyInventory.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
