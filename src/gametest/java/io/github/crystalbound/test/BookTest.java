package io.github.crystalbound.test;

import io.github.crystalbound.ModData;
import io.github.crystalbound.Progression;
import io.github.crystalbound.RecipePages;
import io.github.crystalbound.client.CrystalboundClient;
import io.github.crystalbound.client.SkillScreen;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.network.chat.Component;

import static io.github.crystalbound.test.PlayTest.check;

/** The book shows what every recipe is made of before it is unlocked. */
public class BookTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			game.getServer().runOnServer(s -> {
				var player = s.getPlayerList().getPlayers().getFirst();
				check(ModData.packs().stream().noneMatch(pack -> pack.id().endsWith("_sigil") || pack.id().endsWith("_sigils")), "nobody has to buy sigils");
				for (var pack : ModData.packs()) {
					List<RecipePages.Page> pages = RecipePages.pages(player, pack);
					check(!pages.isEmpty() && pages.stream().allMatch(page -> !page.station().isEmpty() && page.slots().stream().anyMatch(slot -> !slot.isEmpty()) && page.slots().size() <= page.wide() * 3), "recipes of " + pack.id() + ": " + pages.size());
				}
				Progression.addExperience(player, 6000);
			});
			context.waitTicks(10);
			context.runOnClient(mc -> mc.setScreen(new SkillScreen(false)));
			context.waitTicks(10);
			context.takeScreenshot("book_first");
			for (String pack : List.of("wood", "lanternwood", "waypoints", "iron")) {
				context.runOnClient(mc -> {
					for (int i = 0; i < 60; i++) {
						AbstractWidget row = widget(mc.screen, Component.translatable("pack.crystalbound." + pack).getString());
						if (row != null) {
							mc.screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(row.getX() + 3, row.getY() + 3, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false);
							return;
						}
						mc.screen.mouseScrolled(mc.screen.width / 2.0 - 60, mc.screen.height / 2.0, 0, i < 30 ? -1 : 1);
					}
					throw new AssertionError("no row for " + pack);
				});
				context.waitTicks(10);
				context.takeScreenshot("book_" + pack);
				context.runOnClient(mc -> {
					AbstractWidget next = widget(mc.screen, Component.translatable("screen.crystalbound.recipe_after").getString());
					if (next != null) {
						mc.screen.mouseClicked(new net.minecraft.client.input.MouseButtonEvent(next.getX() + 4, next.getY() + 4, new net.minecraft.client.input.MouseButtonInfo(0, 0)), false);
					}
				});
				context.waitTicks(3);
				context.takeScreenshot("book_" + pack + "_next");
			}
			context.runOnClient(mc -> mc.setScreen(null));
		}
	}

	private static AbstractWidget widget(net.minecraft.client.gui.screens.Screen screen, String text) {
		return screen.children().stream().filter(AbstractWidget.class::isInstance).map(AbstractWidget.class::cast).filter(w -> w.getMessage().getString().equals(text)).findFirst().orElse(null);
	}
}
