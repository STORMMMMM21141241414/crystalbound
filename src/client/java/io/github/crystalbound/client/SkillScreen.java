package io.github.crystalbound.client;

import net.minecraft.util.Util;
import io.github.crystalbound.RecipePages;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Network.Action;
import io.github.crystalbound.Network.PackInfo;
import io.github.crystalbound.core.Leveling;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.PlayerStat;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.core.SkillBook;
import io.github.crystalbound.core.SkillTree;
import io.github.crystalbound.skill.Skills;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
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
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** An open book with one chapter each for recipes, stat points and ability trees. Fits the smallest GUI size, 320 x 240. */
public final class SkillScreen extends Screen {
	private enum Tab {
		RECIPES(Items.CRAFTING_TABLE, 0xFF2F6B3A), STATS(Items.GOLDEN_APPLE, 0xFF8C2A22), SKILLS(Items.NETHER_STAR, 0xFF2E4F8C);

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

	static final Identifier BOOK = Crystalbound.id("textures/gui/book.png");
	static final int WIDTH = 304;
	static final int HEIGHT = 188;
	private static final int BOOKMARK = 24;
	/** Text area of a page. */
	static final int PAGE = 124;
	static final int LEFT_PAGE = 16;
	static final int RIGHT_PAGE = 164;
	static final int PAGE_TOP = 12;
	static final int LIST_TOP = 31;
	static final int FOOTER = 163;

	private static final int PACK_ROWS = 10;
	private static final int PACK_HEIGHT = 13;
	private static final int SLOT = 18;
	/** Middle of the number of the recipe, from the edge of the page. */
	private static final int TURN = 98;
	private static final int STAT_HEIGHT = 30;

	private static final int TREE_TOP = 29;
	private static final int TIER_TOP = 51;
	private static final int TIER_HEIGHT = 37;
	private static final int NODE = 22;
	private static final int NODE_STEP = 33;

	static final int INK = 0xFF3B2414;
	static final int FADED = 0xFF73522F;
	static final int LINE = 0xFF8A6A42;
	static final int DOTS = 0xFFC2A574;
	static final int MARKER = 0xFFE6CF97;
	static final int MARKER_LIGHT = 0xFFEFDDB0;
	static final int PICTURE = 0xFFECDCB2;
	private static final int PURPLE = 0xFF6B35A8;
	static final int GREEN = 0xFF2C6427;
	static final int RED = 0xFF9C2A1E;
	static final int CREAM = 0xFFFFF3D6;
	private static final int XP_BAR = 0xFF7D43C4;

	private static final Map<PlayerStat, ItemStack> STAT_ICONS = Map.of(
			PlayerStat.HEALTH, new ItemStack(Items.GOLDEN_APPLE), PlayerStat.ATTACK, new ItemStack(Items.IRON_SWORD),
			PlayerStat.SPEED, new ItemStack(Items.FEATHER), PlayerStat.WORK_SPEED, new ItemStack(Items.IRON_PICKAXE),
			PlayerStat.LOOT_LUCK, new ItemStack(Items.RABBIT_FOOT));

	private static final ItemStack LEVEL_ICON = new ItemStack(ModItems.MEMORY_SHARD);

	private static Tab tab = Tab.RECIPES;
	private static String openPack = "";
	/** Which recipe of it. */
	private static int openPage;
	private static Skill openSkill = Skill.DASH;

	private final boolean fromInventory;
	private PlayerProgress progress;
	private List<PackInfo> packs;
	private int left;
	private int top;
	private int scrollRow;
	/** Whether there are several recipes to turn through. The server may still have to say so. */
	private boolean turning;

	public SkillScreen(boolean fromInventory) {
		super(Component.translatable("screen.crystalbound.title"));
		this.fromInventory = fromInventory;
	}

	@Override
	protected void init() {
		progress = CrystalboundClient.progress();
		packs = CrystalboundClient.packs();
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
		Component settings = Component.translatable("screen.crystalbound.settings");
		int wide = font.width(settings) + 12;
		addRenderableWidget(new PaintedButton(left + WIDTH - 18 - wide, top - 14, wide, 14, settings, () -> minecraft.setScreen(new SettingsScreen(new SkillScreen(false))), (graphics, self, mouseX, mouseY) -> {
			graphics.fill(self.getX(), self.getY(), self.getRight(), self.getBottom(), 0xFF26110A);
			graphics.fill(self.getX() + 1, self.getY() + 1, self.getRight() - 1, self.getBottom(), self.isHoveredOrFocused() ? 0xFF7A5A40 : 0xFF5C4230);
			graphics.text(font, self.getMessage(), self.getX() + 6, self.getY() + 3, CREAM);
		}));
		if (tab.ordinal() > 0) {
			addPageArrow(left + LEFT_PAGE, "previous", Tab.values()[tab.ordinal() - 1], "widget/page_backward");
		}
		if (tab.ordinal() < Tab.values().length - 1) {
			addPageArrow(left + RIGHT_PAGE + PAGE - 23, "next", Tab.values()[tab.ordinal() + 1], "widget/page_forward");
		}
		switch (tab) {
			case RECIPES -> addPacks();
			case STATS -> addStats();
			case SKILLS -> addSkills();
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
				openPage = 0;
				rebuildWidgets();
			}, (graphics, self, mouseX, mouseY) -> paintPackRow(graphics, self, pack, icon, pack == open)));
		}
		if (open != null && CrystalboundClient.pages(open.id()).size() > 1) {
			addTurn(-1, "recipe_before", left + RIGHT_PAGE + TURN - 25);
			addTurn(1, "recipe_after", left + RIGHT_PAGE + TURN + 15);
		}
		if (open != null && !owned(open) && progress.level() >= open.level() && progress.recipePoints() >= open.cost()) {
			addRenderableWidget(inkButton(left + RIGHT_PAGE, top + 140, PAGE, Component.translatable("screen.crystalbound.unlock"), RED, () -> {
				openPack = open.id();
				CrystalboundClient.send(Action.BUY, open.id());
			}));
		}
	}

	/** Turns to the next or the last recipe of the pack. */
	private void addTurn(int step, String name, int x) {
		addRenderableWidget(new PaintedButton(x, top + PAGE_TOP + 43, 10, 11, Component.translatable("screen.crystalbound." + name), () -> openPage += step, (graphics, self, mouseX, mouseY) -> {
			for (int i = 0; i < 4; i++) {
				int column = self.getX() + (step > 0 ? 6 - i : 3 + i);
				graphics.fill(column, self.getY() + 5 - i, column + 1, self.getY() + 6 + i, self.isHoveredOrFocused() ? RED : INK);
			}
		}));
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

	private void addSkills() {
		for (SkillTree tree : SkillTree.values()) {
			ItemStack icon = SkillIcons.of(tree);
			addRenderableWidget(new PaintedButton(left + LEFT_PAGE + tree.ordinal() * 25, top + TREE_TOP, 24, 19, Component.translatable("tree.crystalbound." + tree.id()), () -> {
				openSkill = tree.skills().getFirst();
				rebuildWidgets();
			}, (graphics, self, mouseX, mouseY) -> {
				boolean open = openSkill.tree == tree;
				box(graphics, self.getX(), self.getY(), 24, 19, open ? MARKER : self.isHoveredOrFocused() ? MARKER_LIGHT : PICTURE, open ? INK : DOTS);
				graphics.item(icon, self.getX() + 4, self.getY() + 1);
				if (self.isHovered()) {
					graphics.setTooltipForNextFrame(font, self.getMessage(), mouseX, mouseY);
				}
			}));
		}
		int[] column = new int[4];
		for (Skill skill : openSkill.tree.skills()) {
			int x = left + LEFT_PAGE + column[skill.tier]++ * NODE_STEP;
			addRenderableWidget(new PaintedButton(x, top + TIER_TOP + (skill.tier - 1) * TIER_HEIGHT + 11, NODE, NODE, skillName(skill), () -> {
				openSkill = skill;
				rebuildWidgets();
			}, (graphics, self, mouseX, mouseY) -> paintNode(graphics, self, skill, mouseX, mouseY)));
		}
		SkillBook book = progress.skills();
		if (book.has(openSkill) && openSkill.active()) {
			for (int i = 0; i < SkillBook.SLOTS; i++) {
				int slot = i;
				PaintedButton key = new PaintedButton(left + RIGHT_PAGE + i * 31, top + 140, 30, 17, SkillKeys.name(i),
						() -> CrystalboundClient.send(Action.ASSIGN, slot + " " + openSkill.id()), (graphics, self, mouseX, mouseY) -> {
					relief(graphics, self.getX(), self.getY(), 30, 17, book.at(slot) == openSkill ? GREEN : self.active ? LINE : DOTS, self.active && self.isHoveredOrFocused());
					graphics.centeredText(font, self.getMessage(), self.getX() + 15, self.getY() + 5, CREAM);
					if (self.isHovered()) {
						Skill there = book.at(slot);
						graphics.setTooltipForNextFrame(font, !book.open(slot) ? Component.translatable("screen.crystalbound.slot.closed")
								: there == null ? Component.translatable("screen.crystalbound.slot.free") : skillName(there), mouseX, mouseY);
					}
				});
				key.active = book.open(i);
				addRenderableWidget(key);
			}
		} else if (book.canLearn(openSkill, progress.level()) && Skills.affordable(minecraft.player, openSkill)) {
			addRenderableWidget(inkButton(left + RIGHT_PAGE, top + 140, PAGE, Component.translatable("screen.crystalbound.learn"), RED,
					() -> CrystalboundClient.send(Action.LEARN, openSkill.id())));
		}
	}

	private static Component skillName(Skill skill) {
		return Component.translatable("skill.crystalbound." + skill.id());
	}

	private PaintedButton inkButton(int x, int y, int w, Component label, int color, Runnable action) {
		return new PaintedButton(x, y, w, 17, label, action, (graphics, self, mouseX, mouseY) -> {
			relief(graphics, x, y, w, 17, color, self.isHoveredOrFocused());
			graphics.centeredText(font, label, x + w / 2, y + 5, CREAM);
		});
	}

	// ---- Painting ----

	static void box(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int fill, int line) {
		graphics.fill(x, y, x + w, y + h, line);
		graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, fill);
	}

	/** A raised, coloured button face. */
	static void relief(GuiGraphicsExtractor graphics, int x, int y, int w, int h, int color, boolean light) {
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

	static void picture(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
		box(graphics, x, y, w, h, 0xFFF7ECCE, LINE);
		box(graphics, x + 2, y + 2, w - 4, h - 4, PICTURE, DOTS);
	}

	static void dots(GuiGraphicsExtractor graphics, int from, int to, int y) {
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
		boolean hint = target == Tab.RECIPES && progress.recipePoints() > 0 || target == Tab.STATS && progress.statPoints() > 0
				|| target == Tab.SKILLS && Stream.of(Skill.values()).anyMatch(s -> progress.skills().canLearn(s, progress.level()) && Skills.affordable(minecraft.player, s));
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

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		graphics.blit(BOOK, left, top, left + WIDTH, top + HEIGHT, 0, 1, 0, 1);
		ink(graphics, tab.label().copy().withStyle(ChatFormatting.BOLD), left + LEFT_PAGE, top + PAGE_TOP + 2, INK);
		Component note = switch (tab) {
			case RECIPES -> points(progress.recipePoints());
			case STATS -> points(progress.statPoints());
			case SKILLS -> points(progress.skillPoints());
		};
		inkRight(graphics, note, left + LEFT_PAGE + PAGE, top + PAGE_TOP + 2, PURPLE);
		graphics.fill(left + LEFT_PAGE, top + PAGE_TOP + 13, left + LEFT_PAGE + PAGE, top + PAGE_TOP + 14, LINE);
		int number = tab.ordinal() * 2 + 1;
		inkCentered(graphics, Component.literal(String.valueOf(number)), left + LEFT_PAGE + PAGE / 2, top + FOOTER + 4, FADED);
		inkCentered(graphics, Component.literal(String.valueOf(number + 1)), left + RIGHT_PAGE + PAGE / 2, top + FOOTER + 4, FADED);
		switch (tab) {
			case RECIPES -> paintPack(graphics, mouseX, mouseY);
			case STATS -> paintStats(graphics);
			case SKILLS -> paintSkills(graphics, mouseX, mouseY);
		}
	}

	/** Ingredients on the left, on the right what becomes of them and below it where it is made. */
	private void paintRecipe(GuiGraphicsExtractor graphics, RecipePages.Page page, int x, int y, int mouseX, int mouseY) {
		int wide = Math.clamp(page.wide(), 1, 4);
		int rows = Math.max(1, (page.slots().size() + wide - 1) / wide);
		int gridX = x + 3 + (72 - Math.max(3, wide) * SLOT) / 2 + (Math.max(3, wide) - wide) * SLOT / 2;
		int gridY = y + 1 + (3 - Math.min(3, rows)) * SLOT / 2;
		for (int i = 0; i < Math.min(page.slots().size(), wide * 3); i++) {
			List<ItemStack> any = page.slots().get(i);
			int sx = gridX + i % wide * SLOT;
			int sy = gridY + i / wide * SLOT;
			graphics.fill(sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, MARKER);
			if (!any.isEmpty()) {
				recipeItem(graphics, any.get((int) (Util.getMillis() / 1000 % any.size())), sx + 1, sy + 1, mouseX, mouseY);
			}
		}
		int arrow = x + 78;
		graphics.fill(arrow, y + 13, arrow + 9, y + 15, LINE);
		for (int i = 0; i < 5; i++) {
			graphics.fill(arrow + 9 + i, y + 9 + i, arrow + 10 + i, y + 19 - i, LINE);
		}
		box(graphics, x + 96, y + 4, 22, 20, MARKER_LIGHT, LINE);
		recipeItem(graphics, page.result(), x + 99, y + 6, mouseX, mouseY);
		if (!page.station().isEmpty()) {
			recipeItem(graphics, page.station(), x + TURN - 8, y + 26, mouseX, mouseY);
		}
	}

	private void recipeItem(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y, int mouseX, int mouseY) {
		graphics.item(stack, x, y);
		graphics.itemDecorations(font, stack, x, y);
		if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
			graphics.setTooltipForNextFrame(font, stack, mouseX, mouseY);
		}
	}

	private void paintPack(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		PackInfo pack = openPack();
		if (pack == null) {
			return;
		}
		int x = left + RIGHT_PAGE;
		int y = top + PAGE_TOP;
		picture(graphics, x, y, PAGE, 56);
		List<RecipePages.Page> pages = CrystalboundClient.pages(pack.id());
		if (pages.isEmpty()) {
			bigItem(graphics, icon(pack), x + PAGE / 2 - 24, y + 4, 3);
		} else {
			paintRecipe(graphics, pages.get(Math.floorMod(openPage, pages.size())), x, y, mouseX, mouseY);
			if (pages.size() > 1) {
				inkCentered(graphics, Component.literal(Math.floorMod(openPage, pages.size()) + 1 + "/" + pages.size()), x + TURN, y + 45, FADED);
			}
		}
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
		bigItem(graphics, LEVEL_ICON, x + PAGE / 2 - 32, top + LIST_TOP + 10, 4);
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

	private void paintNode(GuiGraphicsExtractor graphics, PaintedButton self, Skill skill, int mouseX, int mouseY) {
		int x = self.getX();
		int y = self.getY();
		boolean learned = progress.skills().has(skill);
		boolean ready = progress.skills().canLearn(skill, progress.level());
		if (skill == openSkill) {
			box(graphics, x - 2, y - 1, NODE + 4, NODE + 2, MARKER, RED);
		}
		box(graphics, x, y, NODE, NODE, learned ? 0xFFD9E8B8 : ready ? 0xFFF7ECCE : 0xFFD2BC8C, learned ? GREEN : ready ? PURPLE : LINE);
		graphics.item(SkillIcons.of(skill), x + 3, y + 3);
		if (!learned && !ready) {
			graphics.fill(x + 1, y + 1, x + NODE - 1, y + NODE - 1, 0x80D2BC8C);
		} else if (self.isHoveredOrFocused()) {
			graphics.fill(x + 1, y + 1, x + NODE - 1, y + NODE - 1, 0x30FFFFFF);
		}
		if (self.isHovered()) {
			graphics.setTooltipForNextFrame(font, self.getMessage(), mouseX, mouseY);
		}
	}

	/** Why it cannot be learned, null if it can. */
	private Component obstacle(Skill skill) {
		SkillBook book = progress.skills();
		return book.has(skill) ? Component.translatable("screen.crystalbound.learned")
				: progress.level() < skill.level() ? Component.translatable("screen.crystalbound.needs_level", skill.level())
				: book.known(skill.tree, skill.tier - 1) < skill.below() ? Component.translatable("screen.crystalbound.needs_nodes", skill.below(), "I".repeat(skill.tier - 1))
				: progress.skillPoints() < skill.cost() ? Component.translatable("screen.crystalbound.too_few_points")
				: !Skills.affordable(minecraft.player, skill) ? Component.translatable("screen.crystalbound.too_few_items") : null;
	}

	private void paintSkills(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		for (int tier = 1; tier <= 3; tier++) {
			int y = top + TIER_TOP + (tier - 1) * TIER_HEIGHT;
			Skill example = null;
			for (Skill skill : openSkill.tree.skills()) {
				example = skill.tier == tier ? skill : example;
			}
			ink(graphics, Component.translatable("screen.crystalbound.tier", "I".repeat(tier)), left + LEFT_PAGE, y, FADED);
			inkRight(graphics, level(example.level()), left + LEFT_PAGE + PAGE, y, progress.level() >= example.level() ? FADED : RED);
		}

		Skill skill = openSkill;
		int x = left + RIGHT_PAGE;
		int y = top + PAGE_TOP;
		picture(graphics, x, y, 38, 38);
		bigItem(graphics, SkillIcons.of(skill), x + 3, y + 3, 2);
		graphics.textWithWordWrap(font, skillName(skill).copy().withStyle(ChatFormatting.BOLD), x + 43, y + 1, PAGE - 43, INK, false);
		if (skill.active()) {
			ink(graphics, Component.translatable("screen.crystalbound.focus", skill.focus), x + 43, y + 20, 0xFF1F6C92);
			ink(graphics, Component.translatable("screen.crystalbound.cooldown", skill.cooldown / 20), x + 43, y + 30, FADED);
		} else {
			ink(graphics, Component.translatable(skill == Skill.DASH ? "screen.crystalbound.move" : "screen.crystalbound.passive"), x + 43, y + 30, FADED);
		}
		graphics.textWithWordWrap(font, Component.translatable("skill.crystalbound." + skill.id() + ".info", CrystalboundClient.DODGE.getTranslatedKeyMessage()), x, y + 43, PAGE, INK, false);

		if (progress.skills().has(skill)) {
			if (skill.active()) {
				ink(graphics, Component.translatable("screen.crystalbound.assign"), x, top + 129, FADED);
				return;
			}
		} else {
			paintPrices(graphics, skill, x, mouseX, mouseY);
		}
		Component obstacle = obstacle(skill);
		if (obstacle != null) {
			box(graphics, x, top + 140, PAGE, 17, PICTURE, DOTS);
			inkCentered(graphics, obstacle, x + PAGE / 2, top + 145, progress.skills().has(skill) ? GREEN : RED);
		}
	}

	private void paintPrices(GuiGraphicsExtractor graphics, Skill skill, int x, int mouseX, int mouseY) {
		int y = top + 109;
		boolean poor = progress.skillPoints() < skill.cost();
		ink(graphics, Component.literal(String.valueOf(skill.cost())).withStyle(ChatFormatting.BOLD), x + 10, y + 4, poor ? RED : PURPLE);
		smallCentered(graphics, Component.translatable("screen.crystalbound.point_label"), x + 14, y + 19, FADED);
		int column = 1;
		for (Skills.Price price : Skills.prices(skill)) {
			int px = x + column++ * 31;
			graphics.item(new ItemStack(price.example()), px + 7, y);
			int owned = Skills.owned(minecraft.player, price);
			smallCentered(graphics, Component.literal(owned + "/" + price.count()), px + 15, y + 19, owned >= price.count() ? GREEN : RED);
			if (mouseX >= px && mouseX < px + 31 && mouseY >= y && mouseY < y + 26) {
				graphics.setTooltipForNextFrame(font, price.anyPart() ? Component.translatable("screen.crystalbound.any_part") : price.example().getName(new ItemStack(price.example())), mouseX, mouseY);
			}
		}
	}

	private void smallCentered(GuiGraphicsExtractor graphics, Component text, int center, int y, int color) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(center, y);
		graphics.pose().scale(0.75F, 0.75F);
		inkCentered(graphics, text, 0, 0, color);
		graphics.pose().popMatrix();
	}

	// ---- Input ----

	@Override
	public void tick() {
		boolean turns = tab == Tab.RECIPES && openPack() != null && CrystalboundClient.pages(openPack().id()).size() > 1;
		if (!CrystalboundClient.progress().equals(progress) || !CrystalboundClient.packs().equals(packs) || turns != turning) {
			turning = turns;
			rebuildWidgets();
		}
	}

	@Override
	public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
		int next = Math.clamp(scrollRow - (int) Math.signum(scrollY), 0, maxScroll());
		if (tab == Tab.RECIPES && x >= left + RIGHT_PAGE) {
			openPage -= (int) Math.signum(scrollY);
			return true;
		}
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
