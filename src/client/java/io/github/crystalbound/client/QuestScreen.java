package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Network;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.Quest;
import io.github.crystalbound.village.Quests;
import java.util.List;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The three tasks of the day as notes on a board. */
class QuestScreen extends Screen {
	private static final Identifier BACKGROUND = Crystalbound.id("textures/gui/quest_board.png");
	private static final int WIDTH = 248;
	private static final int HEIGHT = 166;
	private static final int INK = 0xFF4A3524;
	private static final int FADED = 0xFF8A7258;
	private static final int GREEN = 0xFF3E7A34;
	private final PaintedButton[] buttons = new PaintedButton[3];
	private int left;
	private int top;

	QuestScreen() {
		super(Component.translatable("block.crystalbound.quest_board"));
	}

	@Override
	protected void init() {
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT) / 2;
		for (int i = 0; i < 3; i++) {
			int n = i;
			buttons[i] = addRenderableWidget(new PaintedButton(left + 16 + i * 74, top + 126, 60, 15, Component.translatable("screen.crystalbound.quests.claim"),
					() -> CrystalboundClient.send(Network.Action.CLAIM, String.valueOf(n)), this::paint));
		}
		tick();
	}

	private List<Quest> quests() {
		Quests.Page page = minecraft.player.getAttached(Quests.PAGES);
		return page == null ? List.of() : page.quests();
	}

	/** Materials count from the inventory. */
	private int have(Quest quest) {
		return quest.done() ? quest.needed() : quest.kind() == Quest.Kind.BRING ? Math.min(quest.needed(), minecraft.player.getInventory().countItem(ModItems.byName(quest.what()))) : quest.have();
	}

	@Override
	public void tick() {
		List<Quest> quests = quests();
		for (int i = 0; i < 3; i++) {
			buttons[i].visible = i < quests.size() && !quests.get(i).done();
			buttons[i].active = buttons[i].visible && have(quests.get(i)) >= quests.get(i).needed();
		}
	}

	private void paint(GuiGraphicsExtractor graphics, PaintedButton self, int mouseX, int mouseY) {
		int x = self.getX();
		int y = self.getY();
		boolean hot = self.active && self.isHoveredOrFocused();
		graphics.fill(x, y, x + self.getWidth(), y + self.getHeight(), self.active ? hot ? 0xFFFFE6A0 : 0xFF7A5A2C : 0xFFB8A888);
		graphics.fill(x + 1, y + 1, x + self.getWidth() - 1, y + self.getHeight() - 1, self.active ? hot ? 0xFF6E9A4A : 0xFF567E3A : 0xFFD0C2A4);
		centered(graphics, self.getMessage().getVisualOrderText(), x + self.getWidth() / 2, y + 4, self.active ? 0xFFFFFFFF : FADED);
	}

	private void centered(GuiGraphicsExtractor graphics, FormattedCharSequence text, int x, int y, int color) {
		graphics.text(font, text, x - font.width(text) / 2, y, color, false);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, left, top, 0, 0, WIDTH, HEIGHT, 256, 256);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		centered(graphics, title.getVisualOrderText(), left + WIDTH / 2, top + 9, 0xFFF6E2B4);
		List<Quest> quests = quests();
		int level = CrystalboundClient.progress().level();
		for (int i = 0; i < quests.size(); i++) {
			Quest quest = quests.get(i);
			int middle = left + 46 + i * 74;
			graphics.item(icon(quest), middle - 8, top + 32);
			Component text = Component.translatable("screen.crystalbound.quests." + quest.kind().id(), quest.needed(), switch (quest.kind()) {
				case HUNT -> Component.translatable("element.crystalbound." + quest.what());
				case BRING -> Component.translatable("item.crystalbound." + quest.what());
				case SLAY -> Component.empty();
			});
			int y = top + 53;
			for (FormattedCharSequence line : font.split(text, 60)) {
				centered(graphics, line, middle, y, INK);
				y += 9;
			}
			Component state = quest.done() ? Component.translatable("screen.crystalbound.quests.done") : Component.literal(have(quest) + " / " + quest.needed());
			centered(graphics, state.getVisualOrderText(), middle, top + 91, have(quest) >= quest.needed() ? GREEN : FADED);
			if (!quest.done()) {
				ItemStack[] reward = {new ItemStack(Items.EMERALD, Quest.emeralds(level)), new ItemStack(ModItems.essence(quest.kind() == Quest.Kind.HUNT ? Element.parse(quest.what()) : Element.FIRE), Quest.essences(level))};
				for (int r = 0; r < 2; r++) {
					graphics.item(reward[r], middle - 18 + r * 18, top + 104);
					graphics.itemDecorations(font, reward[r], middle - 18 + r * 18, top + 104);
				}
			}
		}
		long left = Quests.DAY - Math.floorMod(minecraft.level.getGameTime(), Quests.DAY);
		centered(graphics, Component.translatable("screen.crystalbound.quests.next", left / 1200 + 1, Quest.experience(level)).getVisualOrderText(), this.left + WIDTH / 2, top + 151, 0xFFE6CFA0);
	}

	private static ItemStack icon(Quest quest) {
		return new ItemStack(switch (quest.kind()) {
			case HUNT -> ModItems.essence(Element.parse(quest.what()));
			case BRING -> ModItems.byName(quest.what());
			case SLAY -> Items.IRON_SWORD;
		});
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
