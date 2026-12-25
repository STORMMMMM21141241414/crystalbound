package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.core.Quest;
import io.github.crystalbound.guild.Good;
import io.github.crystalbound.guild.Guild;
import io.github.crystalbound.guild.Quarry;
import io.github.crystalbound.guild.contract.Standing;
import io.github.crystalbound.story.StoryBoss;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The shop of the Hunter Guild: a page with its goods and one with what it buys. */
class GuildScreen extends Screen {
	private static final Identifier BACKGROUND = Crystalbound.id("textures/gui/guild.png");
	private static final int WIDTH = 256;
	private static final int HEIGHT = 206;
	private static final int CELL = 119;
	private static final int CELL_HEIGHT = 22;
	private static final int LIGHT = 0xFFF6E2B4;
	private static final int DIM = 0xFFA08C6C;
	private static final int RED = 0xFFF08070;
	private static final int INK = 0xFF4A3524;
	private static final int FADED = 0xFF8A7258;
	/** Small pictures below the window in the texture. */
	private static final int EMERALD = 0;
	private static final int MEDALLION = 1;

	private final Guild.ShopPayload shop;
	private boolean selling;
	private int left;
	private int top;
	/** What the mouse is on. */
	private String shown;

	GuildScreen(Guild.ShopPayload shop) {
		super(Component.translatable("screen.crystalbound.guild"));
		this.shop = shop;
	}

	@Override
	protected void init() {
		left = (width - WIDTH) / 2;
		top = (height - HEIGHT) / 2;
		for (boolean sell : new boolean[] {false, true}) {
			addRenderableWidget(new PaintedButton(left + (sell ? 209 : 170), top + 7, 38, 13, Component.translatable("screen.crystalbound.guild." + (sell ? "sell" : "buy")), () -> {
				selling = sell;
				rebuildWidgets();
			}, (graphics, self, x, y) -> {
				boolean here = selling == sell;
				graphics.fill(self.getX(), self.getY(), self.getX() + 38, self.getY() + 13, here ? 0xFFE0B45C : 0xFF6A4A2C);
				graphics.fill(self.getX() + 1, self.getY() + 1, self.getX() + 37, self.getY() + 12, here ? 0xFF56703A : self.isHoveredOrFocused() ? 0xFF4C3A26 : 0xFF382818);
				centered(graphics, self.getMessage(), self.getX() + 19, self.getY() + 3, here ? 0xFFFFFFFF : DIM);
			}));
		}
		int next = page(left + 8, Component.translatable("screen.crystalbound.contracts"), Guild.CONTRACTS);
		page(next, Component.translatable("screen.crystalbound.guild.loot"), Guild.MONSTER_LOOT);
		if (selling) {
			for (int i = 0; i < Quest.MATERIALS.size(); i++) {
				String material = Quest.MATERIALS.get(i);
				addRenderableWidget(new PaintedButton(cellX(i), cellY(i), CELL, CELL_HEIGHT, Component.translatable("item.crystalbound." + material),
						() -> deal(material, false), (graphics, self, x, y) -> paintMaterial(graphics, self, material)));
			}
			return;
		}
		for (Good good : Good.values()) {
			int i = good.ordinal();
			if (good.emeralds > 0 && good.medallions > 0) {
				// First, because it lies on the other button.
				addRenderableWidget(new PaintedButton(cellX(i) + CELL - 35, cellY(i) + 10, 33, 11, Component.translatable("screen.crystalbound.guild.medallions", good.medallions),
						() -> deal(good.id(), true), (graphics, self, x, y) -> {
							// Drawn by the good itself, which comes later.
						}));
			}
			addRenderableWidget(new PaintedButton(cellX(i), cellY(i), CELL, CELL_HEIGHT, name(good), () -> deal(good.id(), good.emeralds == 0), (graphics, self, x, y) -> paintGood(graphics, self, good, x, y)));
		}
	}

	/** A tab above the window for a page that the server writes. Returns where the next one begins. */
	private int page(int from, Component name, String what) {
		int wide = font.width(name) + 14;
		addRenderableWidget(new PaintedButton(from, top - 14, wide, 15, name, () -> deal(what, false), (graphics, self, x, y) -> {
			graphics.fill(self.getX(), self.getY(), self.getX() + wide, self.getY() + 15, 0xFF2A1C10);
			graphics.fill(self.getX() + 1, self.getY() + 1, self.getX() + wide - 1, self.getY() + 15, on(self) ? 0xFFF0CC78 : 0xFF8A6A3C);
			graphics.fill(self.getX() + 2, self.getY() + 2, self.getX() + wide - 2, self.getY() + 15, on(self) ? 0xFF56703A : 0xFF3E4A2A);
			graphics.text(font, self.getMessage(), self.getX() + 7, self.getY() + 5, LIGHT, false);
		}));
		return from + wide + 2;
	}

	private int cellX(int i) {
		return left + 8 + i % 2 * (CELL + 2);
	}

	private int cellY(int i) {
		return top + 25 + i / 2 * (CELL_HEIGHT + 1);
	}

	private static Component name(Good good) {
		return Component.translatable((good == Good.HUNTERS_CAMPFIRE ? "block.crystalbound." : "item.crystalbound.") + good.id());
	}

	private void deal(String what, boolean medallions) {
		ClientPlayNetworking.send(new Guild.DealPayload(shop.master(), what, medallions));
	}

	private int have(Item item) {
		return minecraft.player.getInventory().countItem(item);
	}

	private boolean enough(Good good, boolean medallions) {
		return have(medallions ? ModItems.CULT_MEDALLION : Items.EMERALD) >= price(good, medallions);
	}

	/** Higher ranks of the guild pay less. */
	private int price(Good good, boolean medallions) {
		return medallions ? good.medallions : Standing.price(minecraft.player, good.emeralds);
	}

	private int today(String what) {
		return minecraft.player.getAttachedOrElse(Guild.LEDGER, new Guild.Ledger(-1, java.util.Map.of())).count(what, minecraft.level.getGameTime() / Guild.DAY);
	}

	private StoryBoss boss(Good good) {
		return Quarry.boss(good == Good.HUNTERS_COMPASS ? shop.compass() : shop.notes());
	}

	/** Why it is not sold now, whatever the player has, or null. */
	private String problem(Good good) {
		if (good.limit > 0 && today(good.id()) >= good.limit) {
			return "sold_out";
		}
		if (good.needsBoss() && boss(good) == null) {
			return "no_" + good.id();
		}
		return good == Good.HUNTERS_COMPASS && Guild.owns(minecraft.player, boss(good)) ? "owned" : null;
	}

	/** A click leaves the focus on a button, which only counts for whoever uses the keyboard. */
	private boolean on(PaintedButton button) {
		return minecraft.getLastInputType().isKeyboard() ? button.isFocused() : button.isHovered();
	}

	private void cell(GuiGraphicsExtractor graphics, PaintedButton self, ItemStack icon, boolean open, boolean hot) {
		int x = self.getX();
		int y = self.getY();
		graphics.fill(x, y, x + CELL, y + CELL_HEIGHT, hot ? 0xFFF0CC78 : open ? 0xFF8A6A3C : 0xFF4A3A28);
		graphics.fill(x + 1, y + 1, x + CELL - 1, y + CELL_HEIGHT - 1, hot && open ? 0xFF5A4830 : 0xFF3C2C1C);
		graphics.fill(x + 1, y + 1, x + 21, y + CELL_HEIGHT - 1, 0xFF2A1E12);
		graphics.item(icon, x + 3, y + 3);
		if (icon.getCount() > 1) {
			graphics.itemDecorations(font, icon, x + 3, y + 3);
		}
		if (!open) {
			graphics.fill(x + 1, y + 1, x + 21, y + CELL_HEIGHT - 1, 0x90241A10);
		}
		graphics.text(font, self.getMessage(), x + 24, y + 3, open ? LIGHT : DIM, false);
	}

	private void price(GuiGraphicsExtractor graphics, int picture, int price, int x, int y, int color) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, x, y - 1, picture * 10, 210, 9, 9, 256, 256);
		graphics.text(font, String.valueOf(price), x + 11, y, color, false);
	}

	private void paintGood(GuiGraphicsExtractor graphics, PaintedButton self, Good good, int mouseX, int mouseY) {
		int x = self.getX();
		int y = self.getY();
		String problem = problem(good);
		boolean both = good.emeralds > 0 && good.medallions > 0;
		boolean onSecond = both && mouseX >= x + CELL - 35 && mouseX < x + CELL - 2 && mouseY >= y + 10 && mouseY < y + 21;
		boolean first = good.emeralds > 0;
		boolean payable = enough(good, !first);
		boolean hot = on(self);
		if (hot) {
			shown = good.id();
		}
		cell(graphics, self, new ItemStack(ModItems.byName(good.id()), good.count), problem == null, hot && !onSecond);
		price(graphics, first ? EMERALD : MEDALLION, price(good, !first), x + 24, y + 12, problem != null ? DIM : payable ? 0xFF8CE07C : RED);
		if (both) {
			graphics.fill(x + CELL - 35, y + 10, x + CELL - 2, y + 21, onSecond ? 0xFFF0CC78 : 0xFF8A6A3C);
			graphics.fill(x + CELL - 34, y + 11, x + CELL - 3, y + 20, onSecond ? 0xFF5A4830 : 0xFF2A1E12);
			price(graphics, MEDALLION, good.medallions, x + CELL - 28, y + 12, problem != null ? DIM : enough(good, true) ? 0xFF8CE07C : RED);
			centered(graphics, Component.translatable("screen.crystalbound.guild.or"), x + 65, y + 12, DIM);
		} else if (good.limit > 0) {
			right(graphics, Component.translatable("screen.crystalbound.guild.left", Math.max(0, good.limit - today(good.id())), good.limit), x + CELL - 4, y + 12, problem == null ? DIM : RED);
		}
	}

	private void paintMaterial(GuiGraphicsExtractor graphics, PaintedButton self, String material) {
		Item item = ModItems.byName(material);
		int done = today(material);
		boolean open = done < Guild.SALES;
		boolean hot = on(self);
		if (hot) {
			shown = material;
		}
		cell(graphics, self, new ItemStack(item, Guild.PILE), open, hot);
		price(graphics, EMERALD, 1, self.getX() + 24, self.getY() + 12, open ? 0xFF8CE07C : DIM);
		int have = have(item);
		right(graphics, Component.translatable("screen.crystalbound.guild.have", have), self.getX() + CELL - 4, self.getY() + 12, have >= Guild.PILE ? LIGHT : RED);
	}

	private void centered(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
		graphics.text(font, text, x - font.width(text) / 2, y, color, false);
	}

	private void right(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
		graphics.text(font, text, x - font.width(text), y, color, false);
	}

	@Override
	public void tick() {
		// The guild master has gone or the player has.
		if (minecraft.level.getEntity(shop.master()) == null) {
			onClose();
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, left, top, 0, 0, WIDTH, HEIGHT, 256, 256);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		shown = null;
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.text(font, title, left + 10, top + 10, LIGHT, true);
		int x = left + 88;
		price(graphics, EMERALD, have(Items.EMERALD), x, top + 10, LIGHT);
		price(graphics, MEDALLION, have(ModItems.CULT_MEDALLION), x + 40, top + 10, LIGHT);
		footer(graphics);
	}

	private void footer(GuiGraphicsExtractor graphics) {
		int x = left + 13;
		int y = top + 165;
		long rest = Guild.DAY - Math.floorMod(minecraft.level.getGameTime(), Guild.DAY);
		if (shown == null) {
			lines(graphics, Component.translatable("screen.crystalbound.guild." + (selling ? "sell" : "buy") + ".info", Guild.PILE, Guild.SALES), x, y, INK);
			graphics.text(font, Component.translatable("screen.crystalbound.guild.next", rest / 1200 + 1), x, y + 22, FADED, false);
			return;
		}
		Good good = null;
		for (Good any : Good.values()) {
			good = any.id().equals(shown) ? any : good;
		}
		if (good == null) {
			lines(graphics, Component.translatable("screen.crystalbound.guild.sell.today", today(shown), Guild.SALES), x, y, INK);
			return;
		}
		String problem = problem(good);
		StoryBoss boss = good.needsBoss() ? boss(good) : null;
		if (boss != null) {
			graphics.text(font, Guild.name(boss), x, y, INK, false);
			graphics.text(font, Guild.whereabouts(boss), x, y + 10, FADED, false);
			y += 10;
		}
		if (problem != null) {
			graphics.text(font, Component.translatable("screen.crystalbound.guild." + problem, rest / 1200 + 1), x, y + (boss == null ? 0 : 11), 0xFFA0342C, false);
			y += boss == null ? 11 : 0;
		}
		if (boss == null) {
			lines(graphics, Component.translatable("screen.crystalbound.guild." + good.id()), x, y, INK);
		} else if (problem == null) {
			lines(graphics, Component.translatable("screen.crystalbound.guild." + good.id()), x, y + 11, INK);
		}
	}

	private void lines(GuiGraphicsExtractor graphics, Component text, int x, int y, int color) {
		List<FormattedCharSequence> lines = font.split(text, WIDTH - 26);
		for (int i = 0; i < Math.min(3, lines.size()); i++) {
			graphics.text(font, lines.get(i), x, y + i * 10, color, false);
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
