package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.gear.Accessories;
import io.github.crystalbound.gear.AccessoryItem;
import io.github.crystalbound.tier.Cost;
import io.github.crystalbound.tier.MasterSmith;
import io.github.crystalbound.tier.Tier;
import io.github.crystalbound.tier.TierEffects;
import io.github.crystalbound.tier.Tiers;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;

/** Making gear above Common, and at the master smith also raising a piece to the next tier. A list on the left, the chosen piece in the glow of the coals on the right. */
class TierScreen extends Screen {
	private static final Identifier BACKGROUND = Crystalbound.id("textures/gui/tier.png");
	private static final int WIDTH = 256;
	private static final int HEIGHT = 206;
	private static final int ROWS = 8;
	private static final int ROW = 21;
	private static final int LIGHT = 0xFFF4E4C8;
	private static final int DIM = 0xFF9C8A7C;
	private static final int GOLD = 0xFFFFD070;
	private static final int RED = 0xFFF08070;
	private static final int GREEN = 0xFF8CE07C;
	private static final int SHEET_X = 113;
	private static final int SHEET = 134;

	/** Something that can be chosen: a recipe, or the slot of a piece. */
	private record Entry(ItemStack stack, ItemStack result, MasterSmith.Offer offer, int slot, Tier tier, List<Cost> costs) {
	}

	private final MasterSmith.OpenPayload data;
	private boolean raising;
	private List<Entry> entries = List.of();
	private int chosen;
	private int scroll;
	private int left;
	private int top;
	private PaintedButton work;

	TierScreen(MasterSmith.OpenPayload data) {
		super(Component.translatable("screen.crystalbound.tier." + (data.smith() ? "smith" : "forge")));
		this.data = data;
		raising = data.smith();
	}

	private Inventory inventory() {
		return minecraft.player.getInventory();
	}

	private void find() {
		List<Entry> found = new ArrayList<>();
		if (raising) {
			for (int slot = 0; slot < inventory().getContainerSize(); slot++) {
				piece(found, slot);
			}
			for (int slot = 0; slot < Accessories.SLOTS; slot++) {
				piece(found, MasterSmith.ACCESSORIES + slot);
			}
		} else {
			data.offers().forEach(offer -> found.add(new Entry(offer.result(), offer.result(), offer, -1, offer.tier(), offer.costs())));
		}
		// What is chosen stays chosen even if things move.
		int slot = chosen < entries.size() ? entries.get(chosen).slot : -1;
		entries = found;
		if (raising && slot >= 0) {
			for (int i = 0; i < found.size(); i++) {
				chosen = found.get(i).slot == slot ? i : chosen;
			}
		}
		chosen = Math.clamp(chosen, 0, Math.max(0, entries.size() - 1));
		scroll = Math.clamp(scroll, 0, Math.max(0, entries.size() - ROWS));
	}

	private void piece(List<Entry> found, int slot) {
		ItemStack stack = MasterSmith.piece(minecraft.player, slot);
		if (stack.isEmpty() || !Tiers.isGear(stack)) {
			return;
		}
		Tier next = Tier.of(stack).next();
		ItemStack result = stack.copy();
		if (next != null) {
			Tiers.set(result, next);
		}
		found.add(new Entry(stack, result, null, slot, next, next == null ? List.of() : Tiers.raising(stack, next)));
	}

	@Override
	protected void init() {
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT) / 2;
		find();
		if (data.smith()) {
			for (boolean raise : new boolean[] {true, false}) {
				addRenderableWidget(new PaintedButton(left + (raise ? 152 : 200), top + 6, 46, 13, Component.translatable("screen.crystalbound.tier." + (raise ? "raise" : "craft")), () -> {
					raising = raise;
					chosen = 0;
					scroll = 0;
					find();
				}, (graphics, self, x, y) -> {
					boolean here = raising == raise;
					box(graphics, self, here ? 0xFFFFC860 : 0xFF6A4A3C, here ? 0xFF8A4A24 : self.isHoveredOrFocused() ? 0xFF4C342C : 0xFF34241F);
					centered(graphics, self.getMessage(), self.getX() + 23, self.getY() + 3, here ? 0xFFFFFFFF : DIM);
				}));
			}
		}
		for (int i = 0; i < ROWS; i++) {
			int row = i;
			addRenderableWidget(new PaintedButton(left + 9, top + 27 + i * ROW, 99, ROW - 1, Component.empty(), () -> chosen = Math.min(scroll + row, Math.max(0, entries.size() - 1)),
					(graphics, self, x, y) -> row(graphics, self, scroll + row)));
		}
		work = addRenderableWidget(new PaintedButton(left + SHEET_X + 20, top + 180, SHEET - 40, 15, Component.empty(), this::work, (graphics, self, x, y) -> {
			boolean hot = self.active && self.isHoveredOrFocused();
			box(graphics, self, self.active ? hot ? 0xFFFFF0B0 : 0xFFFFC860 : 0xFF4A3C38, self.active ? hot ? 0xFFB0642C : 0xFF8A4A24 : 0xFF2A2120);
			centered(graphics, self.getMessage(), self.getX() + self.getWidth() / 2, self.getY() + 4, self.active ? 0xFFFFFFFF : DIM);
		}));
		refresh();
	}

	private static void box(GuiGraphicsExtractor graphics, PaintedButton self, int border, int inside) {
		graphics.fill(self.getX(), self.getY(), self.getX() + self.getWidth(), self.getY() + self.getHeight(), border);
		graphics.fill(self.getX() + 1, self.getY() + 1, self.getX() + self.getWidth() - 1, self.getY() + self.getHeight() - 1, inside);
	}

	private Entry entry() {
		return chosen < entries.size() ? entries.get(chosen) : null;
	}

	private int level() {
		return Math.max(data.level(), minecraft.player.getAttachedOrElse(ModAttachments.PROGRESS, PlayerProgress.EMPTY).level());
	}

	private boolean leveled(Entry entry) {
		return entry.offer != null || minecraft.player.isCreative() || level() >= entry.tier.minLevel;
	}

	private void refresh() {
		Entry entry = entry();
		work.setMessage(Component.translatable("screen.crystalbound.tier." + (raising ? "raise" : "craft")));
		work.visible = entry != null && entry.tier != null;
		work.active = work.visible && leveled(entry) && (minecraft.player.isCreative() || Cost.payable(inventory(), entry.costs));
	}

	private void work() {
		Entry entry = entry();
		if (entry == null) {
			return;
		}
		ClientPlayNetworking.send(entry.offer != null ? new MasterSmith.CraftPayload(entry.offer.id()) : new MasterSmith.RaisePayload(entry.slot));
	}

	@Override
	public void tick() {
		find();
		refresh();
	}

	@Override
	public boolean mouseScrolled(double x, double y, double sideways, double amount) {
		scroll = Math.clamp(scroll - (int) Math.signum(amount), 0, Math.max(0, entries.size() - ROWS));
		return true;
	}

	private void row(GuiGraphicsExtractor graphics, PaintedButton self, int index) {
		self.active = index < entries.size();
		if (!self.active) {
			return;
		}
		Entry entry = entries.get(index);
		boolean here = index == chosen;
		box(graphics, self, here ? 0xFFFFC860 : self.isHoveredOrFocused() ? 0xFFB08050 : 0xFF4A3830, here ? 0xFF5C3826 : 0xFF2C211E);
		graphics.item(entry.stack, self.getX() + 2, self.getY() + 2);
		Tier tier = Tier.of(entry.stack);
		String name = entry.stack.getItem().getName(entry.stack).getString();
		// Two short lines rather than one that is cut.
		List<FormattedCharSequence> lines = font.split(Component.literal(name), 76);
		for (int i = 0; i < Math.min(2, lines.size()); i++) {
			graphics.text(font, lines.get(i), self.getX() + 21, self.getY() + (lines.size() > 1 ? 1 : 6) + i * 9, 0xFF000000 | tier.color, false);
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, left, top, 0, 0, WIDTH, HEIGHT, 256, 256);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.text(font, title, left + 10, top + 9, GOLD, true);
		if (entries.size() > ROWS) {
			int length = ROWS * ROW - 2;
			int part = Math.max(12, length * ROWS / entries.size());
			int at = top + 27 + (length - part) * scroll / (entries.size() - ROWS);
			graphics.fill(left + 109, at, left + 111, at + part, 0xFFB08050);
		}
		Entry entry = entry();
		if (entry == null) {
			lines(graphics, Component.translatable("screen.crystalbound.tier." + (raising ? "none" : "no_recipes")), left + SHEET_X + 6, top + 95, DIM, 6);
			return;
		}
		sheet(graphics, entry, mouseX, mouseY);
	}

	private void sheet(GuiGraphicsExtractor graphics, Entry entry, int mouseX, int mouseY) {
		int middle = left + 180;
		boolean both = entry.offer == null && entry.tier != null;
		if (both) {
			large(graphics, entry.stack, middle - 34, top + 60);
			large(graphics, entry.result, middle + 34, top + 60);
			int slide = (int) (Util.getMillis() / 200 % 4);
			for (int i = 0; i < 3; i++) {
				graphics.text(font, ">", middle - 9 + i * 7, top + 56, i == slide ? GOLD : 0xFF8A6040, false);
			}
		} else {
			large(graphics, entry.result, middle, top + 60);
		}
		Tier shown = entry.tier == null ? Tier.LEGENDARY : entry.tier;
		centered(graphics, shown.title(), middle, top + 30, 0xFF000000 | shown.color);
		int y = top + 86;
		if (entry.tier == null) {
			lines(graphics, Component.translatable("screen.crystalbound.tier.top"), left + SHEET_X + 6, y, LIGHT, 3);
		} else {
			for (Component line : both ? gains(entry) : info(entry)) {
				for (FormattedCharSequence part : font.split(line, SHEET - 10).stream().limit(3).toList()) {
					graphics.text(font, part, left + SHEET_X + 5, y, both ? GREEN : LIGHT, false);
					y += 10;
				}
			}
			costs(graphics, entry, mouseX, mouseY);
		}
		for (int side = both ? -1 : 0; side <= (both ? 1 : 0); side += 2) {
			int x = middle + side * 34;
			if (Math.abs(mouseX - x) < 17 && Math.abs(mouseY - top - 60) < 17) {
				graphics.setTooltipForNextFrame(font, side < 0 ? entry.stack : entry.result, mouseX, mouseY);
			}
		}
	}

	private void large(GuiGraphicsExtractor graphics, ItemStack stack, int x, int y) {
		graphics.pose().pushMatrix();
		graphics.pose().translate(x, y);
		graphics.pose().scale(2, 2);
		graphics.item(stack, -8, -8);
		graphics.pose().popMatrix();
	}

	/** Only the effect, the numbers are in the tooltip. */
	private static List<Component> info(Entry entry) {
		var lore = entry.result.get(DataComponents.LORE);
		return lore == null || lore.lines().isEmpty() ? List.of(entry.result.getHoverName()) : List.of(entry.result.getHoverName(), Component.literal(lore.lines().getLast().getString()));
	}

	private static double value(ItemStack stack, Holder<Attribute> attribute) {
		ItemAttributeModifiers modifiers = stack.getOrDefault(DataComponents.ATTRIBUTE_MODIFIERS, ItemAttributeModifiers.EMPTY);
		return modifiers.modifiers().stream().filter(entry -> entry.attribute().is(attribute)).mapToDouble(entry -> entry.modifier().amount()).sum();
	}

	private static String number(double value) {
		return value == Math.rint(value) ? String.valueOf((int) value) : String.format(java.util.Locale.ROOT, "%.1f", value);
	}

	private static List<Component> gains(Entry entry) {
		List<Component> gains = new ArrayList<>();
		Tier from = Tier.of(entry.stack);
		double damage = value(entry.stack, Attributes.ATTACK_DAMAGE);
		double armor = value(entry.stack, Attributes.ARMOR);
		if (entry.stack.getItem() instanceof AccessoryItem && !Accessories.grows(entry.stack)) {
			gains.add(Component.translatable("screen.crystalbound.tier.health", TierEffects.health(entry.stack), TierEffects.health(entry.result)));
		} else if (damage > 0) {
			// The hand itself does one.
			gains.add(Component.translatable("screen.crystalbound.tier.damage", number(damage + 1), number(value(entry.result, Attributes.ATTACK_DAMAGE) + 1)));
		} else if (armor > 0) {
			gains.add(Component.translatable("screen.crystalbound.tier.armor", number(armor), number(value(entry.result, Attributes.ARMOR))));
		} else {
			gains.add(Component.translatable("screen.crystalbound.tier.effect", Math.round(from.bonus * 100), Math.round(entry.tier.bonus * 100)));
		}
		if (entry.tier == Tier.LEGENDARY) {
			gains.add(Component.translatable("screen.crystalbound.tier.new_move").withStyle(style -> style.withColor(Tier.LEGENDARY.color)));
		}
		return gains;
	}

	private void costs(GuiGraphicsExtractor graphics, Entry entry, int mouseX, int mouseY) {
		int count = entry.costs.size();
		int columns = 4;
		int rows = (count + columns - 1) / columns;
		int y = top + 172 - rows * 21;
		boolean leveled = leveled(entry);
		graphics.text(font, leveled ? Component.translatable("screen.crystalbound.tier.needs") : Component.translatable("screen.crystalbound.tier.level", entry.tier.minLevel), left + SHEET_X + 5, y - 10, leveled ? DIM : RED, false);
		for (int i = 0; i < count; i++) {
			Cost cost = entry.costs.get(i);
			int x = left + SHEET_X + 5 + i % columns * 32;
			int at = y + i / columns * 21;
			int have = cost.have(inventory());
			graphics.fill(x, at, x + 30, at + 19, have >= cost.count() ? 0xFF5C7A3C : 0xFF7A3C34);
			graphics.fill(x + 1, at + 1, x + 29, at + 18, 0xFF241A18);
			// Several kinds take turns.
			ItemStack icon = new ItemStack(cost.any().get((int) (Util.getMillis() / 900 % cost.any().size())));
			graphics.item(icon, x + 1, at + 1);
			String text = String.valueOf(cost.count());
			graphics.text(font, text, x + 28 - font.width(text), at + 10, have >= cost.count() ? GREEN : RED, true);
			if (mouseX >= x && mouseX < x + 30 && mouseY >= at && mouseY < at + 19) {
				graphics.setTooltipForNextFrame(font, Component.empty().append(Tiers.describe(cost)).append(" " + Math.min(have, cost.count()) + "/" + cost.count()), mouseX, mouseY);
			}
		}
	}

	private void centered(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
		graphics.text(font, text, x - font.width(text) / 2, y, color, false);
	}

	private void lines(GuiGraphicsExtractor graphics, Component text, int x, int y, int color, int most) {
		List<FormattedCharSequence> lines = font.split(text, SHEET - 12);
		for (int i = 0; i < Math.min(most, lines.size()); i++) {
			graphics.text(font, lines.get(i), x, y + i * 10, color, false);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
