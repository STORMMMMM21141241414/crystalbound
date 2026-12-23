package io.github.crystalbound.client;

import io.github.crystalbound.Network.Action;
import io.github.crystalbound.client.mixin.ContainerScreenAccessor;
import io.github.crystalbound.pack.Backpack;
import io.github.crystalbound.pack.Backpacks;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

/** Opens the worn backpack: with its key, or with a right click on its slot in the inventory. */
public final class BackpackSlots {
	/** How far the buttons right of our slot move. */
	public static final int ASIDE = 16;
	static final KeyMapping KEY = CrystalboundClient.key("backpack", GLFW.GLFW_KEY_B);

	private BackpackSlots() {
	}

	static void register() {
		for (Backpack kind : Backpack.values()) {
			MenuScreens.register(Backpacks.menu(kind), BackpackScreen::new);
		}
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (KEY.consumeClick()) {
				CrystalboundClient.send(Action.BACKPACK, "");
			}
		});
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (!(screen instanceof InventoryScreen inventory)) {
				return;
			}
			ContainerScreenAccessor window = (ContainerScreenAccessor) screen;
			ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
				if (click.button() != GLFW.GLFW_MOUSE_BUTTON_RIGHT || !over(window, click.x(), click.y())
						|| Backpacks.worn(client.player).isEmpty() || !inventory.getMenu().getCarried().isEmpty()) {
					return true;
				}
				// Tells the server, so items in the grid return to the inventory.
				client.player.closeContainer();
				CrystalboundClient.send(Action.BACKPACK, "");
				return false;
			});
			ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, partialTick) -> {
				if (over(window, mouseX, mouseY) && Backpacks.worn(client.player).isEmpty() && inventory.getMenu().getCarried().isEmpty()) {
					graphics.setTooltipForNextFrame(client.font, Component.translatable("screen.crystalbound.backpack.slot"), mouseX, mouseY);
				}
			});
		});
	}

	private static boolean over(ContainerScreenAccessor window, double x, double y) {
		double dx = x - window.crystalbound$left() - Backpacks.SLOT_X;
		double dy = y - window.crystalbound$top() - Backpacks.SLOT_Y;
		return dx >= -1 && dx < 17 && dy >= -1 && dy < 17;
	}

	/** Like the slots in the picture of the inventory, with the outline of a backpack while it is empty. */
	public static void frame(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.fill(x - 1, y - 1, x + 17, y + 17, 0xFFFFFFFF);
		graphics.fill(x - 1, y - 1, x + 16, y + 16, 0xFF373737);
		graphics.fill(x, y, x + 16, y + 16, 0xFF8B8B8B);
		if (Backpacks.worn(net.minecraft.client.Minecraft.getInstance().player).isEmpty()) {
			int[][] lines = {{6, 1, 10, 2}, {5, 2, 6, 3}, {10, 2, 11, 3}, {4, 3, 12, 4}, {3, 4, 4, 14}, {12, 4, 13, 14}, {4, 14, 12, 15}, {4, 7, 12, 8}, {6, 9, 10, 10}, {6, 10, 7, 12}, {9, 10, 10, 12}, {6, 12, 10, 13}};
			for (int[] line : lines) {
				graphics.fill(x + line[0], y + line[1], x + line[2], y + line[3], 0xFF6E6E6E);
			}
		}
	}
}
