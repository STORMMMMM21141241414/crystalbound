package io.github.crystalbound.client;

import io.github.crystalbound.Network.Action;
import io.github.crystalbound.Network.PackInfo;
import io.github.crystalbound.PalData;
import io.github.crystalbound.PalTeam;
import io.github.crystalbound.core.Leveling;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.PlayerStat;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Recipe tree, stat points and team management. */
public final class SkillScreen extends Screen {
	private enum Tab { RECIPES, STATS, TEAM }

	private static final int PANEL = 300;
	private static final int TOP = 58;
	private static final int ROW = 24;
	private static Tab tab = Tab.RECIPES;

	private PlayerProgress shownProgress;
	private PalTeam shownTeam;
	private List<PackInfo> shownPacks;

	public SkillScreen() {
		super(Component.translatable("screen.crystalbound.title"));
	}

	private int left() {
		return (width - PANEL) / 2;
	}

	@Override
	protected void init() {
		shownProgress = CrystalboundClient.progress();
		shownTeam = CrystalboundClient.team();
		shownPacks = CrystalboundClient.packs();
		Tab[] tabs = Tab.values();
		for (int i = 0; i < tabs.length; i++) {
			Tab target = tabs[i];
			Button button = Button.builder(Component.translatable("screen.crystalbound.tab." + target.name().toLowerCase(Locale.ROOT)), b -> {
				tab = target;
				rebuildWidgets();
			}).bounds(left() + i * 101, 20, 98, 18).build();
			button.active = tab != target;
			addRenderableWidget(button);
		}
		switch (tab) {
			case RECIPES -> addPacks();
			case STATS -> addStats();
			case TEAM -> addTeam();
		}
	}

	private void addPacks() {
		int rows = Math.max(1, (height - TOP - 4) / ROW);
		int columns = Math.max(2, (shownPacks.size() + rows - 1) / rows);
		int cell = PANEL / columns;
		for (int i = 0; i < shownPacks.size(); i++) {
			PackInfo pack = shownPacks.get(i);
			boolean owned = shownProgress.packs().contains(pack.id());
			Component name = Component.translatable("pack.crystalbound." + pack.id());
			Button button = Button.builder(owned ? Component.translatable("screen.crystalbound.owned", name) : name,
							b -> CrystalboundClient.send(Action.BUY, pack.id()))
					.bounds(left() + (i % columns) * cell, TOP + (i / columns) * ROW, cell - 4, 20)
					.tooltip(Tooltip.create(Component.translatable("pack.crystalbound." + pack.id() + ".info").append("\n")
							.append(Component.translatable("screen.crystalbound.pack_cost", pack.level(), pack.cost()))))
					.build();
			button.active = !owned && shownProgress.level() >= pack.level() && shownProgress.recipePoints() >= pack.cost();
			addRenderableWidget(button);
		}
	}

	private void addStats() {
		PlayerStat[] stats = PlayerStat.values();
		for (int i = 0; i < stats.length; i++) {
			PlayerStat stat = stats[i];
			Button button = Button.builder(Component.literal("+"), b -> CrystalboundClient.send(Action.SPEND, stat.id()))
					.bounds(left() + PANEL - 24, TOP + i * ROW, 20, 20).build();
			button.active = shownProgress.statPoints() > 0 && shownProgress.points(stat) < PlayerStat.MAX_POINTS;
			addRenderableWidget(button);
		}
	}

	private void addTeam() {
		for (int i = 0; i < shownTeam.members().size(); i++) {
			String slot = String.valueOf(i);
			Button select = Button.builder(Component.translatable("screen.crystalbound.select"), b -> CrystalboundClient.send(Action.SELECT, slot))
					.bounds(left() + PANEL - 124, TOP + i * ROW, 58, 20).build();
			select.active = i != shownTeam.selected();
			addRenderableWidget(select);
			addRenderableWidget(Button.builder(Component.translatable("screen.crystalbound.store"), b -> CrystalboundClient.send(Action.STORE, slot))
					.tooltip(Tooltip.create(Component.translatable("screen.crystalbound.store.info")))
					.bounds(left() + PANEL - 62, TOP + i * ROW, 58, 20).build());
		}
	}

	@Override
	public void tick() {
		if (!CrystalboundClient.progress().equals(shownProgress) || !CrystalboundClient.packs().equals(shownPacks)
				|| tab == Tab.TEAM && !CrystalboundClient.team().equals(shownTeam)) {
			rebuildWidgets();
		}
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTick);
		graphics.centeredText(font, title, width / 2, 7, 0xFFFFFFFF);
		PlayerProgress p = shownProgress;
		Component status = p.level() >= Leveling.MAX_LEVEL ? Component.translatable("screen.crystalbound.max_level", p.level())
				: Component.translatable("screen.crystalbound.level", p.level(), p.experience(), Leveling.needed(p.level()));
		graphics.text(font, status, left(), 44, 0xFFE0C8FF);
		if (tab != Tab.TEAM) {
			Component points = tab == Tab.RECIPES ? Component.translatable("screen.crystalbound.recipe_points", p.recipePoints())
					: Component.translatable("screen.crystalbound.stat_points", p.statPoints());
			graphics.text(font, points, left() + PANEL - 4 - font.width(points), 44, 0xFFFFE08A);
		}
		if (tab == Tab.STATS) {
			for (PlayerStat stat : PlayerStat.values()) {
				int y = TOP + stat.ordinal() * ROW + 6;
				graphics.text(font, Component.translatable("stat.crystalbound." + stat.id()), left(), y, 0xFFFFFFFF);
				graphics.text(font, p.points(stat) + " / " + PlayerStat.MAX_POINTS, left() + 100, y, 0xFFFFE08A);
				graphics.text(font, Component.translatable("stat.crystalbound." + stat.id() + ".info"), left() + 150, y, 0xFFB0B0B0);
			}
		} else if (tab == Tab.TEAM) {
			if (shownTeam.members().isEmpty()) {
				graphics.centeredText(font, Component.translatable("message.crystalbound.team_empty"), width / 2, TOP + 20, 0xFFB0B0B0);
			}
			for (int i = 0; i < shownTeam.members().size(); i++) {
				PalData pal = shownTeam.members().get(i);
				int y = TOP + i * ROW;
				graphics.text(font, pal.displayName(), left(), y + 1, 0xFFFFFFFF);
				graphics.text(font, Component.translatable("screen.crystalbound.pal_status", pal.level(),
						(int) Math.ceil(pal.health()), (int) Math.ceil(pal.maxHealth())), left(), y + 11, 0xFFB0B0B0);
			}
		}
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
