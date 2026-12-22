package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Network.Action;
import io.github.crystalbound.Network.PackInfo;
import io.github.crystalbound.PalData;
import io.github.crystalbound.PalTeam;
import io.github.crystalbound.core.Leveling;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.PlayerStat;
import io.github.crystalbound.entity.PalEntity;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Recipe tree, stat points and team management in one window. Fits the smallest GUI size, 320 x 240. */
public final class SkillScreen extends Screen {
	private enum Tab {
		RECIPES(Items.CRAFTING_TABLE), STATS(Items.GOLDEN_APPLE), TEAM(ModItems.CATCH_CRYSTAL);

		final ItemStack icon;

		Tab(Item icon) {
			this.icon = new ItemStack(icon);
		}
	}

	private static final int WIDTH = 304;
	private static final int HEIGHT = 194;
	private static final int TAB_HEIGHT = 22;
	private static final int PAD = 8;
	private static final int INNER = WIDTH - 2 * PAD;
	/** Where the tab content starts, below the level header. */
	private static final int CONTENT = 34;

	private static final int PACK_COLUMNS = 2;
	private static final int PACK_ROWS = 5;
	private static final int PACK_HEIGHT = 28;
	private static final int STAT_HEIGHT = 28;
	private static final int ROW_GAP = 3;
	private static final int CARD_WIDTH = 55;
	private static final int CARD_HEIGHT = 98;

	private static final int WHITE = 0xFFF6F0FF;
	private static final int MUTED = 0xFFB4A6CC;
	private static final int GOLD = 0xFFFFD166;
	private static final int GREEN = 0xFF7BE08A;
	private static final int RED = 0xFFFF8A80;
	private static final int BORDER = 0xFF8F62D6;
	private static final int EDGE = 0xFF0E0816;
	private static final int PANEL_TOP = 0xFF33234F;
	private static final int PANEL_BOTTOM = 0xFF1B1230;
	private static final int CARD = 0xFF2A1D42;
	private static final int CARD_HOVER = 0xFF46316E;
	private static final int CARD_LINE = 0xFF553C82;
	private static final int TRACK = 0xFF130C20;

	private static final Map<PlayerStat, ItemStack> STAT_ICONS = Map.of(
			PlayerStat.HEALTH, new ItemStack(Items.GOLDEN_APPLE), PlayerStat.ATTACK, new ItemStack(Items.IRON_SWORD),
			PlayerStat.SPEED, new ItemStack(Items.FEATHER), PlayerStat.WORK_SPEED, new ItemStack(Items.IRON_PICKAXE),
			PlayerStat.CATCH_POWER, new ItemStack(ModItems.IRON_CRYSTAL));

	private static Tab tab = Tab.RECIPES;

	private final boolean fromInventory;
	private final Map<String, PalEntity> previews = new HashMap<>();
	private PlayerProgress progress;
	private PalTeam team;
	private List<PackInfo> packs;
	private int left;
	private int top;
	private int scrollRow;
	private boolean out;

	public SkillScreen(boolean fromInventory) {
		super(Component.translatable("screen.crystalbound.title"));
		this.fromInventory = fromInventory;
	}

	@Override
	protected void init() {
		progress = CrystalboundClient.progress();
		team = CrystalboundClient.team();
		packs = CrystalboundClient.packs();
		out = isOut();
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT - TAB_HEIGHT) / 2 + TAB_HEIGHT;
		scrollRow = Math.clamp(scrollRow, 0, maxScroll());

		int tabWidth = (WIDTH - 2 * 4) / Tab.values().length;
		for (Tab target : Tab.values()) {
			Component label = Component.translatable("screen.crystalbound.tab." + target.name().toLowerCase(Locale.ROOT));
			addRenderableWidget(new PaintedButton(left + target.ordinal() * (tabWidth + 4), top - TAB_HEIGHT, tabWidth, TAB_HEIGHT, label, () -> {
				tab = target;
				rebuildWidgets();
			}, (graphics, self, mouseX, mouseY) -> paintTab(graphics, self, target)));
		}
		switch (tab) {
			case RECIPES -> addPacks();
			case STATS -> addStats();
			case TEAM -> addTeam();
		}
	}

	private int maxScroll() {
		return Math.max(0, (packs.size() + PACK_COLUMNS - 1) / PACK_COLUMNS - PACK_ROWS);
	}

	private void addPacks() {
		int cell = (INNER - 4) / PACK_COLUMNS;
		int first = scrollRow * PACK_COLUMNS;
		for (int i = first; i < Math.min(packs.size(), first + PACK_ROWS * PACK_COLUMNS); i++) {
			PackInfo pack = packs.get(i);
			int x = left + PAD + (i % PACK_COLUMNS) * (cell + 4);
			int y = top + CONTENT + ((i - first) / PACK_COLUMNS) * (PACK_HEIGHT + ROW_GAP);
			boolean owned = progress.packs().contains(pack.id());
			boolean buyable = !owned && progress.level() >= pack.level() && progress.recipePoints() >= pack.cost();
			ItemStack icon = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(pack.icon())));
			PaintedButton button = new PaintedButton(x, y, cell, PACK_HEIGHT, Component.translatable("pack.crystalbound." + pack.id()),
					() -> CrystalboundClient.send(Action.BUY, pack.id()),
					(graphics, self, mouseX, mouseY) -> paintPack(graphics, self, pack, icon, owned, buyable));
			MutableComponent info = Component.translatable("pack.crystalbound." + pack.id() + ".info");
			button.setTooltip(Tooltip.create(buyable ? info.append("\n").append(Component.translatable("screen.crystalbound.click_to_buy").withColor(GOLD)) : info));
			button.active = buyable;
			addRenderableWidget(button);
		}
	}

	private void addStats() {
		for (PlayerStat stat : PlayerStat.values()) {
			int y = top + CONTENT + stat.ordinal() * (STAT_HEIGHT + ROW_GAP);
			Component name = Component.translatable("stat.crystalbound." + stat.id());
			PaintedButton button = new PaintedButton(left + WIDTH - PAD - 24, y + 4, 20, 20, Component.translatable("screen.crystalbound.add_point", name),
					() -> CrystalboundClient.send(Action.SPEND, stat.id()), (graphics, self, mouseX, mouseY) -> {
						box(graphics, self.getX(), self.getY(), 20, 20, !self.active ? CARD : self.isHoveredOrFocused() ? 0xFFFFE08A : GOLD,
								self.active ? 0xFF7A5200 : CARD_LINE);
						int color = self.active ? 0xFF3A2400 : 0xFF6A5A86;
						graphics.fill(self.getX() + 6, self.getY() + 9, self.getX() + 14, self.getY() + 11, color);
						graphics.fill(self.getX() + 9, self.getY() + 6, self.getX() + 11, self.getY() + 14, color);
					});
			button.active = progress.statPoints() > 0 && progress.points(stat) < PlayerStat.MAX_POINTS;
			addRenderableWidget(button);
		}
	}

	private void addTeam() {
		for (int i = 0; i < team.members().size(); i++) {
			int slot = i;
			PalData pal = team.members().get(i);
			addRenderableWidget(new PaintedButton(cardX(i), top + CONTENT, CARD_WIDTH, CARD_HEIGHT, pal.displayName(),
					() -> CrystalboundClient.send(Action.SELECT, String.valueOf(slot)),
					(graphics, self, mouseX, mouseY) -> paintCompanion(graphics, self, pal, slot == team.selected(), mouseX, mouseY)));
		}
		if (!team.members().isEmpty()) {
			String slot = String.valueOf(team.selected());
			int y = top + CONTENT + CARD_HEIGHT + 6;
			addRenderableWidget(actionButton(y + 4, Component.translatable("screen.crystalbound." + (out ? "recall" : "call")), Action.TOGGLE, ""));
			PaintedButton store = actionButton(y + 25, Component.translatable("screen.crystalbound.store"), Action.STORE, slot);
			store.setTooltip(Tooltip.create(Component.translatable("screen.crystalbound.store.info")));
			addRenderableWidget(store);
		}
	}

	private PaintedButton actionButton(int y, Component label, Action action, String argument) {
		return new PaintedButton(left + WIDTH - PAD - 84, y, 80, 18, label, () -> CrystalboundClient.send(action, argument),
				(graphics, self, mouseX, mouseY) -> {
					box(graphics, self.getX(), self.getY(), 80, 18, self.isHoveredOrFocused() ? 0xFF8F62D6 : 0xFF6A45A8, 0xFFB48CF2);
					graphics.centeredText(font, self.getMessage(), self.getX() + 40, self.getY() + 5, WHITE);
				});
	}

	private int cardX(int slot) {
		return left + PAD + slot * (CARD_WIDTH + 3) + 1;
	}

	/** Whether one of the player's companions is in the world. */
	private boolean isOut() {
		for (Entity entity : minecraft.level.entitiesForRendering()) {
			if (entity instanceof PalEntity pal && pal.isAlive() && pal.isTame() && pal.isOwnedBy(minecraft.player)) {
				return true;
			}
		}
		return false;
	}

	// ---- Painting ----

	private static void box(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int fill, int line) {
		graphics.fill(x, y, x + w, y + h, line);
		graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
	}

	private static void bar(GuiGraphicsExtractor graphics, int x, int y, int w, int h, float share, int light, int dark) {
		graphics.fill(x, y, x + w, y + h, EDGE);
		graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, TRACK);
		int filled = Math.round((w - 2) * Math.clamp(share, 0, 1));
		graphics.fillGradient(x + 1, y + 1, x + 1 + filled, y + h - 1, light, dark);
	}

	private void smallText(GuiGraphicsExtractor graphics, Component text, int centerX, int y, int color) {
		float scale = Math.min(1, (CARD_WIDTH - 6) / (float) font.width(text));
		graphics.pose().pushMatrix();
		graphics.pose().translate(centerX, y + 4 * (1 - scale));
		graphics.pose().scale(scale, scale);
		graphics.centeredText(font, text, 0, 0, color);
		graphics.pose().popMatrix();
	}

	private static Component points(int amount) {
		return Component.translatable(amount == 1 ? "screen.crystalbound.points.one" : "screen.crystalbound.points", amount);
	}

	private void paintTab(GuiGraphicsExtractor graphics, PaintedButton self, Tab target) {
		boolean open = tab == target;
		int x = self.getX();
		int y = self.getY() + (open ? 0 : 2);
		int bottom = self.getY() + TAB_HEIGHT;
		graphics.fill(x, y, x + self.getWidth(), bottom, EDGE);
		graphics.fill(x + 1, y + 1, x + self.getWidth() - 1, bottom, open ? BORDER : CARD_LINE);
		graphics.fill(x + 2, y + 2, x + self.getWidth() - 2, bottom, open ? PANEL_TOP : self.isHoveredOrFocused() ? CARD_HOVER : PANEL_BOTTOM);
		int start = x + (self.getWidth() - 20 - font.width(self.getMessage())) / 2;
		graphics.item(target.icon, start, y + 3);
		graphics.text(font, self.getMessage(), start + 20, y + 8, open ? WHITE : MUTED);
		boolean hint = target == Tab.RECIPES && progress.recipePoints() > 0 || target == Tab.STATS && progress.statPoints() > 0;
		if (hint && !open) {
			graphics.fill(x + self.getWidth() - 8, y + 4, x + self.getWidth() - 4, y + 8, GOLD);
		}
	}

	private void paintPack(GuiGraphicsExtractor graphics, PaintedButton self, PackInfo pack, ItemStack icon, boolean owned, boolean buyable) {
		int x = self.getX();
		int y = self.getY();
		int line = owned ? 0xFF3F8F55 : buyable ? GOLD : CARD_LINE;
		int fill = owned ? 0xFF1E3A32 : buyable && self.isHoveredOrFocused() ? CARD_HOVER : CARD;
		box(graphics, x, y, self.getWidth(), PACK_HEIGHT, fill, line);
		box(graphics, x + 4, y + 4, 20, 20, TRACK, line);
		graphics.item(icon, x + 6, y + 6);
		graphics.text(font, Component.translatable("pack.crystalbound." + pack.id()), x + 29, y + 5, owned || buyable ? WHITE : MUTED);
		Component status = owned ? Component.translatable("screen.crystalbound.owned")
				: progress.level() < pack.level() ? Component.translatable("screen.crystalbound.needs_level", pack.level())
				: Component.translatable("screen.crystalbound.cost", pack.cost());
		graphics.text(font, status, x + 29, y + 16, owned ? GREEN : buyable ? GOLD : progress.level() < pack.level() ? MUTED : RED);
	}

	private void paintCompanion(GuiGraphicsExtractor graphics, PaintedButton self, PalData pal, boolean selected, int mouseX, int mouseY) {
		int x = self.getX();
		int y = self.getY();
		graphics.fill(x, y, x + CARD_WIDTH, y + CARD_HEIGHT, selected ? GOLD : self.isHoveredOrFocused() ? BORDER : CARD_LINE);
		graphics.fillGradient(x + 1, y + 1, x + CARD_WIDTH - 1, y + CARD_HEIGHT - 1, selected ? 0xFF5A3F8C : 0xFF3A2860, CARD);
		PalEntity preview = previews.computeIfAbsent(pal.species(), this::createPreview);
		if (preview != null) {
			preview.tickCount = minecraft.player.tickCount;
			int size = (int) Math.min(30, 26 / Math.max(preview.getBbHeight(), preview.getBbWidth()));
			InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, x + 2, y + 4, x + CARD_WIDTH - 2, y + 62, size, 0.1F, mouseX, mouseY, preview);
		}
		smallText(graphics, pal.displayName(), x + CARD_WIDTH / 2, y + 66, WHITE);
		smallText(graphics, Component.translatable("hud.crystalbound.level", pal.level()), x + CARD_WIDTH / 2, y + 77, GOLD);
		bar(graphics, x + 5, y + 89, CARD_WIDTH - 10, 5, pal.health() / pal.maxHealth(), pal.ready() ? 0xFF8CF09A : 0xFFFF9A90,
				pal.ready() ? 0xFF3E9E52 : 0xFFB03A3A);
	}

	private PalEntity createPreview(String species) {
		Entity entity = BuiltInRegistries.ENTITY_TYPE.getValue(Crystalbound.id(species)).create(minecraft.level, EntitySpawnReason.LOAD);
		if (!(entity instanceof PalEntity pal)) {
			return null;
		}
		// Far from the camera, so the renderer adds no name tag.
		pal.setPos(0, -10_000, 0);
		return pal;
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		int right = left + WIDTH;
		int bottom = top + HEIGHT;
		graphics.fill(left, top, right, bottom, EDGE);
		graphics.fill(left + 1, top + 1, right - 1, bottom - 1, BORDER);
		graphics.fillGradient(left + 2, top + 2, right - 2, bottom - 2, PANEL_TOP, PANEL_BOTTOM);
		paintHeader(graphics);
		switch (tab) {
			case RECIPES -> paintScrollbar(graphics);
			case STATS -> paintStats(graphics);
			case TEAM -> paintTeam(graphics);
		}
	}

	private void paintHeader(GuiGraphicsExtractor graphics) {
		int x = left + PAD;
		boolean max = progress.level() >= Leveling.MAX_LEVEL;
		int barWidth = 190;
		graphics.text(font, Component.translatable("screen.crystalbound.level", progress.level()), x, top + 8, WHITE);
		Component xp = max ? Component.translatable("screen.crystalbound.max")
				: Component.translatable("screen.crystalbound.xp", progress.experience(), Leveling.needed(progress.level()));
		graphics.text(font, xp, x + barWidth - font.width(xp), top + 8, MUTED);
		bar(graphics, x, top + 19, barWidth, 7, max ? 1 : (float) progress.experience() / Leveling.needed(progress.level()), 0xFFD9A8FF, 0xFF8A4FE0);

		int amount = tab == Tab.RECIPES ? progress.recipePoints() : progress.statPoints();
		Component text = tab == Tab.TEAM ? Component.translatable("screen.crystalbound.slots", team.members().size(), PalTeam.SIZE) : points(amount);
		int color = tab == Tab.TEAM ? WHITE : amount > 0 ? GOLD : MUTED;
		box(graphics, left + WIDTH - PAD - 84, top + 8, 84, 18, TRACK, color == GOLD ? GOLD : CARD_LINE);
		graphics.centeredText(font, text, left + WIDTH - PAD - 42, top + 13, color);
	}

	private void paintScrollbar(GuiGraphicsExtractor graphics) {
		if (maxScroll() == 0) {
			return;
		}
		int track = PACK_ROWS * (PACK_HEIGHT + ROW_GAP) - ROW_GAP;
		int thumb = track * PACK_ROWS / (PACK_ROWS + maxScroll());
		int x = left + WIDTH - PAD + 2;
		int y = top + CONTENT;
		graphics.fill(x, y, x + 3, y + track, TRACK);
		int offset = (track - thumb) * scrollRow / maxScroll();
		graphics.fill(x, y + offset, x + 3, y + offset + thumb, BORDER);
	}

	private void paintStats(GuiGraphicsExtractor graphics) {
		for (PlayerStat stat : PlayerStat.values()) {
			int x = left + PAD;
			int y = top + CONTENT + stat.ordinal() * (STAT_HEIGHT + ROW_GAP);
			box(graphics, x, y, INNER, STAT_HEIGHT, CARD, CARD_LINE);
			box(graphics, x + 4, y + 4, 20, 20, TRACK, CARD_LINE);
			graphics.item(STAT_ICONS.get(stat), x + 6, y + 6);
			graphics.text(font, Component.translatable("stat.crystalbound." + stat.id()), x + 30, y + 5, WHITE);
			Component info = Component.translatable("stat.crystalbound." + stat.id() + ".info");
			graphics.text(font, info, x + 252 - font.width(info), y + 5, MUTED);
			String count = progress.points(stat) + " / " + PlayerStat.MAX_POINTS;
			graphics.text(font, count, x + 252 - font.width(count), y + 16, progress.points(stat) > 0 ? GOLD : MUTED);
			for (int i = 0; i < PlayerStat.MAX_POINTS; i++) {
				int px = x + 30 + i * 5;
				graphics.fill(px, y + 17, px + 4, y + 23, i < progress.points(stat) ? 0xFFB47BFF : TRACK);
			}
		}
	}

	private void paintTeam(GuiGraphicsExtractor graphics) {
		int y = top + CONTENT;
		for (int i = team.members().size(); i < PalTeam.SIZE; i++) {
			box(graphics, cardX(i), y, CARD_WIDTH, CARD_HEIGHT, 0xFF1F1533, 0xFF3A2A5A);
			int cx = cardX(i) + CARD_WIDTH / 2;
			graphics.fill(cx - 5, y + 48, cx + 6, y + 49, 0xFF4E3A78);
			graphics.fill(cx, y + 43, cx + 1, y + 54, 0xFF4E3A78);
		}
		y += CARD_HEIGHT + 6;
		box(graphics, left + PAD, y, INNER, 47, CARD, CARD_LINE);
		if (team.members().isEmpty()) {
			graphics.centeredText(font, Component.translatable("message.crystalbound.team_empty"), width / 2, y + 19, MUTED);
			return;
		}
		PalData pal = team.members().get(team.selected());
		int x = left + PAD + 6;
		graphics.text(font, pal.displayName(), x, y + 5, WHITE);
		Component level = Component.translatable("hud.crystalbound.level", pal.level());
		graphics.text(font, level, x + 186 - font.width(level), y + 5, GOLD);
		Component health = Component.translatable("screen.crystalbound.health", (int) Math.ceil(pal.health()), (int) Math.ceil(pal.maxHealth()));
		graphics.text(font, health, x, y + 17, MUTED);
		if (!pal.ready()) {
			Component resting = Component.translatable("screen.crystalbound.resting");
			graphics.text(font, resting, x + 186 - font.width(resting), y + 17, RED);
		}
		boolean max = pal.level() >= Leveling.MAX_LEVEL;
		Component xp = max ? Component.translatable("screen.crystalbound.max")
				: Component.translatable("screen.crystalbound.xp", pal.experience(), Leveling.needed(pal.level()));
		graphics.text(font, xp, x, y + 28, MUTED);
		bar(graphics, x, y + 38, 186, 5, max ? 1 : (float) pal.experience() / Leveling.needed(pal.level()), 0xFFD9A8FF, 0xFF8A4FE0);
	}

	// ---- Input ----

	@Override
	public void tick() {
		boolean teamChanged = tab == Tab.TEAM && (!CrystalboundClient.team().equals(team) || out != isOut());
		if (teamChanged || !CrystalboundClient.progress().equals(progress) || !CrystalboundClient.packs().equals(packs)) {
			rebuildWidgets();
		}
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		int next = Math.clamp(scrollRow - (int) Math.signum(scrollY), 0, maxScroll());
		if (tab == Tab.RECIPES && next != scrollRow) {
			scrollRow = next;
			rebuildWidgets();
			return true;
		}
		return super.mouseScrolled(x, y, scrollX, scrollY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (super.keyPressed(event)) {
			return true;
		}
		if (minecraft.options.keyInventory.matches(event) || CrystalboundClient.MENU.matches(event)) {
			onClose();
			return true;
		}
		return false;
	}

	@Override
	public void onClose() {
		minecraft.setScreen(fromInventory ? new InventoryScreen(minecraft.player) : null);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
