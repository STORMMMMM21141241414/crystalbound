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
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** An open book with one chapter each for recipes, stat points and the team. Fits the smallest GUI size, 320 x 240. */
public final class SkillScreen extends Screen {
	private enum Tab {
		RECIPES(Items.CRAFTING_TABLE, 0xFF2F6B3A), STATS(Items.GOLDEN_APPLE, 0xFF8C2A22), TEAM(ModItems.CATCH_CRYSTAL, 0xFF5B2F96);

		final ItemStack icon;
		final int color;

		Tab(Item icon, int color) {
			this.icon = new ItemStack(icon);
			this.color = color;
		}

		Component label() {
			return Component.translatable("screen.crystalbound.tab." + name().toLowerCase(Locale.ROOT));
		}
	}

	private static final Identifier BOOK = Crystalbound.id("textures/gui/book.png");
	private static final int WIDTH = 304;
	private static final int HEIGHT = 188;
	private static final int BOOKMARK = 24;
	/** Text area of a page. */
	private static final int PAGE = 124;
	private static final int LEFT_PAGE = 16;
	private static final int RIGHT_PAGE = 164;
	private static final int PAGE_TOP = 12;
	private static final int LIST_TOP = 31;
	private static final int FOOTER = 163;

	private static final int PACK_ROWS = 10;
	private static final int PACK_HEIGHT = 13;
	private static final int STAT_HEIGHT = 30;
	private static final int SLOT_HEIGHT = 42;

	private static final int INK = 0xFF3B2414;
	private static final int FADED = 0xFF73522F;
	private static final int LINE = 0xFF8A6A42;
	private static final int DOTS = 0xFFC2A574;
	private static final int MARKER = 0xFFE6CF97;
	private static final int MARKER_LIGHT = 0xFFEFDDB0;
	private static final int PICTURE = 0xFFECDCB2;
	private static final int PURPLE = 0xFF6B35A8;
	private static final int GREEN = 0xFF2C6427;
	private static final int RED = 0xFF9C2A1E;
	private static final int BROWN = 0xFF6B4524;
	private static final int CREAM = 0xFFFFF3D6;
	private static final int XP_BAR = 0xFF7D43C4;

	private static final Map<PlayerStat, ItemStack> STAT_ICONS = Map.of(
			PlayerStat.HEALTH, new ItemStack(Items.GOLDEN_APPLE), PlayerStat.ATTACK, new ItemStack(Items.IRON_SWORD),
			PlayerStat.SPEED, new ItemStack(Items.FEATHER), PlayerStat.WORK_SPEED, new ItemStack(Items.IRON_PICKAXE),
			PlayerStat.CATCH_POWER, new ItemStack(ModItems.CATCH_CRYSTAL));

	private static Tab tab = Tab.RECIPES;
	private static String openPack = "";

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
		top = (height - HEIGHT - BOOKMARK) / 2 + BOOKMARK;
		scrollRow = Math.clamp(scrollRow, 0, maxScroll());

		int x = left + 18;
		for (Tab target : Tab.values()) {
			int tabWidth = 28 + font.width(target.label());
			addRenderableWidget(new ChapterButton(x, top - BOOKMARK, tabWidth, BOOKMARK, target.label(), target,
					(graphics, self, mouseX, mouseY) -> paintBookmark(graphics, self, target)));
			x += tabWidth + 4;
		}
		if (tab.ordinal() > 0) {
			addPageArrow(left + LEFT_PAGE, "previous", Tab.values()[tab.ordinal() - 1], "widget/page_backward");
		}
		if (tab.ordinal() < Tab.values().length - 1) {
			addPageArrow(left + RIGHT_PAGE + PAGE - 23, "next", Tab.values()[tab.ordinal() + 1], "widget/page_forward");
		}
		switch (tab) {
			case RECIPES -> addPacks();
			case STATS -> addStats();
			case TEAM -> addTeam();
		}
	}

	/** Opens another chapter with the sound of a turning page. */
	private final class ChapterButton extends PaintedButton {
		ChapterButton(int x, int y, int width, int height, Component message, Tab target, Painter painter) {
			super(x, y, width, height, message, () -> {
				tab = target;
				rebuildWidgets();
			}, painter);
		}

		@Override
		public void playDownSound(SoundManager sounds) {
			sounds.play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
		}
	}

	private void addPageArrow(int x, String name, Tab target, String sprite) {
		addRenderableWidget(new ChapterButton(x, top + FOOTER, 23, 13, Component.translatable("screen.crystalbound." + name), target,
				(graphics, self, mouseX, mouseY) -> graphics.blitSprite(RenderPipelines.GUI_TEXTURED,
						Identifier.withDefaultNamespace(self.isHoveredOrFocused() ? sprite + "_highlighted" : sprite), self.getX(), self.getY(), 23, 13, self.isHoveredOrFocused() ? 0xFFFFFFFF : LINE)));
	}

	private int maxScroll() {
		return Math.max(0, packs.size() - PACK_ROWS);
	}

	private boolean owned(PackInfo pack) {
		return progress.packs().contains(pack.id());
	}

	/** The pack shown on the right page, by default the first one still to unlock. */
	private PackInfo openPack() {
		return packs.stream().filter(p -> p.id().equals(openPack)).findFirst()
				.or(() -> packs.stream().filter(p -> !owned(p)).findFirst())
				.orElse(packs.isEmpty() ? null : packs.getFirst());
	}

	private static ItemStack icon(PackInfo pack) {
		return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(pack.icon())));
	}

	private static Component name(PackInfo pack) {
		return Component.translatable("pack.crystalbound." + pack.id());
	}

	private void addPacks() {
		PackInfo open = openPack();
		for (int i = scrollRow; i < Math.min(packs.size(), scrollRow + PACK_ROWS); i++) {
			PackInfo pack = packs.get(i);
			ItemStack icon = icon(pack);
			addRenderableWidget(new PaintedButton(left + LEFT_PAGE - 2, top + LIST_TOP + (i - scrollRow) * PACK_HEIGHT, PAGE + 4, PACK_HEIGHT, name(pack), () -> {
				openPack = pack.id();
				rebuildWidgets();
			}, (graphics, self, mouseX, mouseY) -> paintPackRow(graphics, self, pack, icon, pack == open)));
		}
		if (open != null && !owned(open) && progress.level() >= open.level() && progress.recipePoints() >= open.cost()) {
			addRenderableWidget(inkButton(left + RIGHT_PAGE, top + 140, PAGE, Component.translatable("screen.crystalbound.unlock"), RED, () -> {
				openPack = open.id();
				CrystalboundClient.send(Action.BUY, open.id());
			}));
		}
	}

	private void addStats() {
		for (PlayerStat stat : PlayerStat.values()) {
			Component name = Component.translatable("stat.crystalbound." + stat.id());
			PaintedButton button = new PaintedButton(left + RIGHT_PAGE + PAGE - 15, top + PAGE_TOP + stat.ordinal() * STAT_HEIGHT, 15, 15,
					Component.translatable("screen.crystalbound.add_point", name), () -> CrystalboundClient.send(Action.SPEND, stat.id()),
					(graphics, self, mouseX, mouseY) -> {
						relief(graphics, self.getX(), self.getY(), 15, 15, self.active ? RED : DOTS, self.active && self.isHoveredOrFocused());
						int color = self.active ? CREAM : MARKER_LIGHT;
						graphics.fill(self.getX() + 4, self.getY() + 7, self.getX() + 11, self.getY() + 8, color);
						graphics.fill(self.getX() + 7, self.getY() + 4, self.getX() + 8, self.getY() + 11, color);
					});
			button.active = progress.statPoints() > 0 && progress.points(stat) < PlayerStat.MAX_POINTS;
			addRenderableWidget(button);
		}
	}

	private void addTeam() {
		for (int i = 0; i < team.members().size(); i++) {
			int slot = i;
			PalData pal = team.members().get(i);
			addRenderableWidget(new PaintedButton(left + LEFT_PAGE, slotY(i), PAGE, SLOT_HEIGHT, pal.displayName(),
					() -> CrystalboundClient.send(Action.SELECT, String.valueOf(slot)),
					(graphics, self, mouseX, mouseY) -> paintSlot(graphics, self, pal, slot == team.selected(), mouseX, mouseY)));
		}
		if (!team.members().isEmpty()) {
			String slot = String.valueOf(team.selected());
			int y = top + 140;
			addRenderableWidget(inkButton(left + RIGHT_PAGE, y, 60, Component.translatable("screen.crystalbound." + (out ? "recall" : "call")), RED,
					() -> CrystalboundClient.send(Action.TOGGLE, "")));
			PaintedButton store = inkButton(left + RIGHT_PAGE + 64, y, 60, Component.translatable("screen.crystalbound.store"), BROWN,
					() -> CrystalboundClient.send(Action.STORE, slot));
			store.setTooltip(Tooltip.create(Component.translatable("screen.crystalbound.store.info")));
			addRenderableWidget(store);
		}
	}

	private int slotY(int slot) {
		return top + LIST_TOP + slot * (SLOT_HEIGHT + 2);
	}

	private PaintedButton inkButton(int x, int y, int w, Component label, int color, Runnable action) {
		return new PaintedButton(x, y, w, 17, label, action, (graphics, self, mouseX, mouseY) -> {
			relief(graphics, x, y, w, 17, color, self.isHoveredOrFocused());
			graphics.centeredText(font, label, x + w / 2, y + 5, CREAM);
		});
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

	/** A raised, coloured button face. */
	private static void relief(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int color, boolean light) {
		box(graphics, x, y, w, h, color, 0xFF26110A);
		graphics.fill(x + 1, y + 1, x + w - 1, y + 2, 0x40FFFFFF);
		graphics.fill(x + 1, y + 2, x + 2, y + h - 1, 0x40FFFFFF);
		graphics.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0x40000000);
		graphics.fill(x + w - 2, y + 1, x + w - 1, y + h - 2, 0x40000000);
		if (light) {
			graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0x30FFFFFF);
		}
	}

	private static void bar(GuiGraphicsExtractor graphics, int x, int y, int w, float share, int color) {
		box(graphics, x, y, w, 5, 0xFFD9C493, 0xFF5B3D20);
		graphics.fill(x + 1, y + 1, x + 1 + Math.round((w - 2) * Math.clamp(share, 0, 1)), y + 4, color);
	}

	private static void picture(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
		box(graphics, x, y, w, h, 0xFFF7ECCE, LINE);
		box(graphics, x + 2, y + 2, w - 4, h - 4, PICTURE, DOTS);
	}

	private static void dots(GuiGraphicsExtractor graphics, int from, int to, int y) {
		for (int x = from; x < to; x += 2) {
			graphics.fill(x, y, x + 1, y + 1, DOTS);
		}
	}

	private void ink(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
		graphics.text(font, text, x, y, color, false);
	}

	private void inkRight(GuiGraphicsExtractor graphics, Component text, int right, int y, int color) {
		ink(graphics, text, right - font.width(text), y, color);
	}

	private void inkCentered(GuiGraphicsExtractor graphics, Component text, int center, int y, int color) {
		ink(graphics, text, center - font.width(text) / 2, y, color);
	}

	/** Shortens player-made names that do not fit. */
	private Component fit(Component text, int max) {
		return font.width(text) <= max ? text : Component.literal(font.plainSubstrByWidth(text.getString(), max));
	}

	/** A line on the right page: name, dots, value. */
	private void entry(GuiGraphicsExtractor graphics, String name, Component value, int y, int color) {
		Component label = Component.translatable("screen.crystalbound.field." + name);
		int x = left + RIGHT_PAGE;
		ink(graphics, label, x, y, INK);
		inkRight(graphics, value, x + PAGE, y, color);
		dots(graphics, x + font.width(label) + 3, x + PAGE - font.width(value) - 2, y + 7);
	}

	private void bigItem(GuiGraphicsExtractor graphics, ItemStack item, int x, int y, int scale) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(scale, scale);
		graphics.item(item, 0, 0);
		graphics.pose().popMatrix();
	}

	private static Component points(int amount) {
		return Component.translatable(amount == 1 ? "screen.crystalbound.points.one" : "screen.crystalbound.points", amount);
	}

	private static Component level(int level) {
		return Component.translatable("screen.crystalbound.short_level", level);
	}

	private static Component experience(int amount, int level) {
		return level >= Leveling.MAX_LEVEL ? Component.translatable("screen.crystalbound.max")
				: Component.translatable("screen.crystalbound.xp", amount, Leveling.needed(level));
	}

	private static float share(int amount, int level) {
		return level >= Leveling.MAX_LEVEL ? 1 : (float) amount / Leveling.needed(level);
	}

	private void paintBookmark(GuiGraphicsExtractor graphics, PaintedButton self, Tab target) {
		int x = self.getX();
		int y = self.getY() + (tab == target ? 0 : 4);
		int w = self.getWidth();
		graphics.fill(x, y, x + w, self.getBottom(), 0xFF26110A);
		graphics.fill(x + 1, y + 1, x + w - 1, self.getBottom(), target.color);
		graphics.fill(x + 1, y + 1, x + w - 1, y + 2, 0x40FFFFFF);
		graphics.fill(x + 1, y + 2, x + 2, self.getBottom(), 0x40FFFFFF);
		if (tab != target) {
			graphics.fill(x + 1, y + 1, x + w - 1, self.getBottom(), self.isHoveredOrFocused() ? 0x18FFFFFF : 0x30000000);
		}
		graphics.item(target.icon, x + 4, y + 2);
		graphics.text(font, self.getMessage(), x + 22, y + 6, CREAM);
		boolean hint = target == Tab.RECIPES && progress.recipePoints() > 0 || target == Tab.STATS && progress.statPoints() > 0;
		if (hint && tab != target) {
			graphics.fill(x + w - 5, y + 2, x + w - 2, y + 5, 0xFFFFD166);
		}
	}

	private void paintPackRow(GuiGraphicsExtractor graphics, PaintedButton self, PackInfo pack, ItemStack icon, boolean open) {
		int x = self.getX() + 2;
		int y = self.getY();
		if (open || self.isHoveredOrFocused()) {
			graphics.fill(self.getX(), y, self.getRight(), self.getBottom(), open ? MARKER : MARKER_LIGHT);
		}
		boolean high = progress.level() < pack.level();
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y + 0.5F);
		graphics.pose().scale(0.75F, 0.75F);
		graphics.item(icon, 0, 0);
		graphics.pose().popMatrix();
		ink(graphics, self.getMessage(), x + 15, y + 3, high && !owned(pack) ? FADED : INK);
		int end = x + PAGE;
		if (owned(pack)) {
			for (int i = 0; i < 7; i++) {
				int height = i < 3 ? i : 4 - i;
				graphics.fill(end - 8 + i, y + 6 + height, end - 7 + i, y + 8 + height, GREEN);
			}
			end -= 8;
		} else {
			Component status = high ? level(pack.level()) : Component.literal(String.valueOf(pack.cost()));
			inkRight(graphics, status, end, y + 3, high ? FADED : progress.recipePoints() < pack.cost() ? RED : PURPLE);
			end -= font.width(status);
		}
		dots(graphics, x + 18 + font.width(self.getMessage()), end - 2, y + 10);
	}

	private void paintSlot(GuiGraphicsExtractor graphics, PaintedButton self, PalData pal, boolean selected, int mouseX, int mouseY) {
		int x = self.getX();
		int y = self.getY();
		box(graphics, x, y, PAGE, SLOT_HEIGHT, selected ? MARKER : self.isHoveredOrFocused() ? MARKER_LIGHT : 0xFFF7ECCE, selected ? LINE : DOTS);
		companion(graphics, pal, x + 2, y + 2, 36, SLOT_HEIGHT - 4, 17, mouseX, mouseY);
		ink(graphics, fit(pal.displayName(), 80), x + 41, y + 7, INK);
		ink(graphics, pal.ready() ? level(pal.level()) : Component.translatable("screen.crystalbound.resting"), x + 41, y + 18, pal.ready() ? PURPLE : RED);
		bar(graphics, x + 41, y + 30, 79, pal.health() / pal.maxHealth(), pal.ready() ? 0xFF2F8A38 : 0xFFB3302A);
	}

	private void companion(GuiGraphicsExtractor graphics, PalData pal, int x, int y, int w, int h, int height, int mouseX, int mouseY) {
		PalEntity preview = previews.computeIfAbsent(pal.species(), this::createPreview);
		if (preview != null) {
			preview.tickCount = minecraft.player.tickCount;
			int size = (int) (height / Math.max(preview.getBbHeight(), preview.getBbWidth()));
			InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, x, y, x + w, y + h, size, 0.1F, mouseX, mouseY, preview);
		}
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
		graphics.blit(BOOK, left, top, left + WIDTH, top + HEIGHT, 0, 1, 0, 1);
		ink(graphics, tab.label().copy().withStyle(ChatFormatting.BOLD), left + LEFT_PAGE, top + PAGE_TOP + 2, INK);
		Component note = switch (tab) {
			case RECIPES -> points(progress.recipePoints());
			case STATS -> points(progress.statPoints());
			case TEAM -> Component.translatable("screen.crystalbound.slots", team.members().size(), PalTeam.SIZE);
		};
		inkRight(graphics, note, left + LEFT_PAGE + PAGE, top + PAGE_TOP + 2, PURPLE);
		graphics.fill(left + LEFT_PAGE, top + PAGE_TOP + 13, left + LEFT_PAGE + PAGE, top + PAGE_TOP + 14, LINE);
		int number = tab.ordinal() * 2 + 1;
		inkCentered(graphics, Component.literal(String.valueOf(number)), left + LEFT_PAGE + PAGE / 2, top + FOOTER + 4, FADED);
		inkCentered(graphics, Component.literal(String.valueOf(number + 1)), left + RIGHT_PAGE + PAGE / 2, top + FOOTER + 4, FADED);
		switch (tab) {
			case RECIPES -> paintPack(graphics);
			case STATS -> paintStats(graphics);
			case TEAM -> paintTeam(graphics, mouseX, mouseY);
		}
	}

	private void paintPack(GuiGraphicsExtractor graphics) {
		PackInfo pack = openPack();
		if (pack == null) {
			return;
		}
		int x = left + RIGHT_PAGE;
		int y = top + PAGE_TOP;
		picture(graphics, x, y, PAGE, 56);
		bigItem(graphics, icon(pack), x + PAGE / 2 - 24, y + 4, 3);
		ink(graphics, name(pack).copy().withStyle(ChatFormatting.BOLD), x, y + 62, INK);
		graphics.textWithWordWrap(font, Component.translatable("pack.crystalbound." + pack.id() + ".info"), x, y + 73, PAGE, FADED, false);
		boolean high = progress.level() < pack.level();
		boolean poor = progress.recipePoints() < pack.cost();
		entry(graphics, "level", Component.literal(String.valueOf(pack.level())), top + 117, high && !owned(pack) ? RED : INK);
		entry(graphics, "cost", points(pack.cost()), top + 128, poor && !owned(pack) ? RED : INK);
		if (owned(pack) || high || poor) {
			Component state = owned(pack) ? Component.translatable("screen.crystalbound.owned")
					: high ? Component.translatable("screen.crystalbound.needs_level", pack.level())
					: Component.translatable("screen.crystalbound.too_few_points");
			box(graphics, x, top + 140, PAGE, 17, PICTURE, DOTS);
			inkCentered(graphics, state, x + PAGE / 2, top + 145, owned(pack) ? GREEN : RED);
		}
	}

	private void paintStats(GuiGraphicsExtractor graphics) {
		int x = left + LEFT_PAGE;
		picture(graphics, x, top + LIST_TOP, PAGE, 84);
		bigItem(graphics, Tab.TEAM.icon, x + PAGE / 2 - 32, top + LIST_TOP + 10, 4);
		inkCentered(graphics, Component.translatable("screen.crystalbound.level", progress.level()).withStyle(ChatFormatting.BOLD), x + PAGE / 2, top + 122, INK);
		bar(graphics, x, top + 134, PAGE, share(progress.experience(), progress.level()), XP_BAR);
		inkCentered(graphics, experience(progress.experience(), progress.level()), x + PAGE / 2, top + 143, FADED);

		x = left + RIGHT_PAGE;
		for (PlayerStat stat : PlayerStat.values()) {
			int y = top + PAGE_TOP + stat.ordinal() * STAT_HEIGHT;
			graphics.item(STAT_ICONS.get(stat), x - 1, y + 4);
			ink(graphics, Component.translatable("stat.crystalbound." + stat.id()), x + 18, y + 1, INK);
			inkRight(graphics, Component.literal(String.valueOf(progress.points(stat))), x + PAGE - 18, y + 1, progress.points(stat) > 0 ? RED : FADED);
			bar(graphics, x + 18, y + 11, PAGE - 36, (float) progress.points(stat) / PlayerStat.MAX_POINTS, 0xFFA8332A);
			ink(graphics, Component.translatable("stat.crystalbound." + stat.id() + ".info"), x + 18, y + 18, FADED);
			if (stat.ordinal() < PlayerStat.values().length - 1) {
				dots(graphics, x, x + PAGE, y + STAT_HEIGHT - 2);
			}
		}
	}

	private void paintTeam(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		for (int i = team.members().size(); i < PalTeam.SIZE; i++) {
			graphics.outline(left + LEFT_PAGE, slotY(i), PAGE, SLOT_HEIGHT, DOTS);
			inkCentered(graphics, Component.translatable("screen.crystalbound.empty"), left + LEFT_PAGE + PAGE / 2, slotY(i) + 17, FADED);
		}
		int x = left + RIGHT_PAGE;
		int y = top + PAGE_TOP;
		picture(graphics, x, y, PAGE, 64);
		if (team.members().isEmpty()) {
			graphics.textWithWordWrap(font, Component.translatable("message.crystalbound.team_empty"), x, y + 72, PAGE, FADED, false);
			return;
		}
		PalData pal = team.members().get(team.selected());
		companion(graphics, pal, x + 3, y + 3, PAGE - 6, 58, 36, mouseX, mouseY);
		Component level = level(pal.level());
		ink(graphics, fit(pal.displayName().copy().withStyle(ChatFormatting.BOLD), PAGE - 4 - font.width(level)), x, y + 70, INK);
		inkRight(graphics, level, x + PAGE, y + 70, PURPLE);
		entry(graphics, "kind", Component.translatable("entity.crystalbound." + pal.species()), y + 83, INK);
		entry(graphics, "health", Component.literal((int) Math.ceil(pal.health()) + " / " + (int) Math.ceil(pal.maxHealth())), y + 94, pal.ready() ? GREEN : RED);
		Component xp = pal.level() >= Leveling.MAX_LEVEL ? experience(0, pal.level())
				: Component.literal(pal.experience() + " / " + Leveling.needed(pal.level()));
		entry(graphics, "xp", xp, y + 105, INK);
		bar(graphics, x, y + 117, PAGE, share(pal.experience(), pal.level()), XP_BAR);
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
