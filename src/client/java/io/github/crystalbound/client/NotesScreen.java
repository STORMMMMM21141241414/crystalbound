package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.guild.Quarry;
import io.github.crystalbound.story.StoryBoss;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

/** The open notes about one boss. Every attack with a text "notes.crystalbound.boss.move" is in them. */
class NotesScreen extends Screen {
	private static final Identifier BACKGROUND = Crystalbound.id("textures/gui/boss_notes.png");
	private static final int WIDTH = 256;
	private static final int HEIGHT = 200;
	private static final int PAGE = 108;
	private static final int INK = 0xFF4A3524;
	private static final int FADED = 0xFF8A7258;

	private record Note(Component name, List<FormattedCharSequence> lines) {
		int height() {
			return 12 + lines.size() * 9;
		}
	}

	private final StoryBoss boss;
	private final List<Note> notes = new ArrayList<>();

	/** Two pages lie open at the same time. */
	private int leaf;
	private int leaves = 1;
	/** Where the notes begin on the first page. */
	private int first = 56;

	NotesScreen(String boss) {
		super(Component.translatable("item.crystalbound.boss_notes"));
		this.boss = Quarry.boss(boss);
	}

	@Override
	protected void init() {
		notes.clear();
		if (boss == null || boss.kind() == null) {
			return;
		}
		for (BossMove move : boss.kind().moves()) {
			String key = "notes.crystalbound." + boss.id() + "." + move.name().toLowerCase(Locale.ROOT);
			if (I18n.exists(key)) {
				notes.add(new Note(Component.translatable(key), font.split(Component.translatable(key + ".text"), PAGE)));
			}
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, (width - WIDTH) / 2, (height - HEIGHT) / 2, 0, 0, WIDTH, HEIGHT, 256, 256);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		if (boss == null) {
			return;
		}
		int left = (width - WIDTH) / 2;
		int top = (height - HEIGHT) / 2;
		notes(graphics, left, top, top + 12 + head(graphics, left + 13, top + 12));
	}

	/** Who it is. Gives back how high this is, on the first page. */
	private int head(GuiGraphicsExtractor graphics, int x, int y) {
		if (leaf > 0) {
			return first;
		}
		graphics.text(font, Component.translatable("boss.crystalbound." + boss.id() + ".title"), x, y, INK, false);
		graphics.text(font, Component.translatable("boss.crystalbound." + boss.id() + ".words"), x, y + 10, FADED, false);
		graphics.fill(x, y + 21, x + PAGE, y + 22, 0xFF000000 | boss.color);
		Component level = Component.translatable("screen.crystalbound.level", boss.level);
		graphics.text(font, level, x + PAGE - font.width(level), y, INK, false);
		graphics.text(font, Component.translatable("biome.crystalbound." + boss.biome), x, y + 26, INK, false);
		graphics.item(new ItemStack(ModItems.essence(boss.element)), x - 2, y + 35);
		Component element = Component.translatable("element.crystalbound." + boss.element.id());
		graphics.text(font, element, x + 16, y + 40, INK, false);
		// Long names need two lines.
		int more = 0;
		for (Element strong : Element.values()) {
			if (strong.beats(boss.element)) {
				Component weak = Component.translatable("screen.crystalbound.notes.weak", Component.translatable("element.crystalbound." + strong.id()));
				boolean narrow = 16 + font.width(element) + 4 + font.width(weak) > PAGE;
				more = narrow ? 10 : more;
				graphics.text(font, weak, narrow ? x + 16 : x + PAGE - font.width(weak), y + 40 + more, 0xFFA0342C, false);
			}
		}
		first = 56 + more;
		return first;
	}

	private void notes(GuiGraphicsExtractor graphics, int left, int top, int y) {
		int page = 0;
		// The last line of the right page is for the page number.
		int bottom = top + HEIGHT - 20;
		for (Note note : notes) {
			if (y + note.height() > bottom) {
				page++;
				y = top + 12;
			}
			if (page / 2 == leaf) {
				int x = page % 2 == 0 ? left + 13 : left + 135;
				graphics.text(font, note.name, x, y, 0xFF8A3A24, false);
				for (int i = 0; i < note.lines.size(); i++) {
					graphics.text(font, note.lines.get(i), x, y + 10 + i * 9, INK, false);
				}
			}
			y += note.height() + 2;
		}
		if (notes.isEmpty()) {
			graphics.text(font, Component.translatable("screen.crystalbound.notes.empty"), left + 13, y, FADED, false);
		}
		leaves = page / 2 + 1;
		if (leaves > 1) {
			Component number = Component.translatable("screen.crystalbound.notes.page", leaf + 1, leaves);
			graphics.text(font, number, left + 135 + PAGE - font.width(number), top + HEIGHT - 18, FADED, false);
		}
	}

	private boolean turn(int by) {
		int next = Math.clamp(leaf + by, 0, leaves - 1);
		if (next == leaf) {
			return false;
		}
		leaf = next;
		minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1));
		return true;
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sideways, double amount) {
		return turn(-(int) Math.signum(amount)) || super.mouseScrolled(x, y, sideways, amount);
	}

	/** The right page leads on and the left one back. */
	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
		return super.mouseClicked(event, twice) || turn(event.x() < width / 2.0 ? -1 : 1);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		return event.isLeft() && turn(-1) || event.isRight() && turn(1) || super.keyPressed(event);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
