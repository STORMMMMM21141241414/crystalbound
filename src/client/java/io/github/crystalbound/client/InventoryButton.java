package io.github.crystalbound.client;

import io.github.crystalbound.ModItems;
import io.github.crystalbound.client.mixin.ContainerScreenAccessor;
import io.github.crystalbound.core.PlayerProgress;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** Opens the menu from the survival and creative inventory. */
final class InventoryButton {
	private static final int WIDTH = 20;
	private static final int HEIGHT = 18;

	private InventoryButton() {
	}

	static void register() {
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			// Survival: right of the recipe book button. Creative: beside the window, clear of the tabs.
			int dx;
			int dy;
			if (screen instanceof InventoryScreen) {
				dx = 126 + BackpackSlots.ASIDE;
				dy = 61;
			} else if (screen instanceof CreativeModeInventoryScreen) {
				dx = -WIDTH - 2;
				dy = 4;
			} else {
				return;
			}
			ContainerScreenAccessor window = (ContainerScreenAccessor) screen;
			PaintedButton button = create(client);
			Screens.getWidgets(screen).add(button);
			// The window moves when the recipe book opens.
			ScreenEvents.beforeExtract(screen).register((s, graphics, mouseX, mouseY, partialTick) ->
					button.setPosition(window.crystalbound$left() + dx, window.crystalbound$top() + dy));
		});
	}

	private static PaintedButton create(Minecraft client) {
		ItemStack icon = new ItemStack(ModItems.MEMORY_SHARD);
		PaintedButton button = new PaintedButton(0, 0, WIDTH, HEIGHT, Component.translatable("screen.crystalbound.title"), () -> {
			// Tells the server, so items on the cursor or in the grid return to the inventory.
			client.player.closeContainer();
			client.setScreen(new SkillScreen(true));
		}, (graphics, self, mouseX, mouseY) -> {
			self.paintVanilla(graphics);
			graphics.item(icon, self.getX() + 2, self.getY() + 1);
			PlayerProgress progress = CrystalboundClient.progress();
			if (progress.recipePoints() > 0 || progress.statPoints() > 0) {
				int right = self.getX() + WIDTH;
				graphics.fill(right - 5, self.getY() - 1, right + 1, self.getY() + 5, 0xFF3A2400);
				graphics.fill(right - 4, self.getY(), right, self.getY() + 4, 0xFFFFC94A);
			}
		});
		button.setTooltip(Tooltip.create(Component.translatable("screen.crystalbound.open", CrystalboundClient.MENU.getTranslatedKeyMessage())));
		return button;
	}
}
