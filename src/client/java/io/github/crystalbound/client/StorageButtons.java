package io.github.crystalbound.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.crystalbound.Network.Action;
import io.github.crystalbound.client.mixin.ContainerScreenAccessor;
import io.github.crystalbound.pack.BackpackMenu;
import io.github.crystalbound.storage.Storage;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ShulkerBoxMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

/** The keys for storage, and what chests, backpacks and the inventory show for it: buttons, a search and locks. */
public final class StorageButtons {
	private static final int SIZE = 10;
	private static final int SEARCH = 56;
	static final KeyMapping STASH = CrystalboundClient.key("stash", GLFW.GLFW_KEY_N);
	static final KeyMapping FIND = CrystalboundClient.key("find", GLFW.GLFW_KEY_Y);

	private interface Picture {
		void paint(GuiGraphicsExtractor graphics, int x, int y, int color);
	}

	/** Belongs to {@link #searched}, null everywhere else. */
	private static EditBox search;
	private static Screen searched;

	private StorageButtons() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (STASH.consumeClick()) {
				CrystalboundClient.send(Action.STASH, "");
			}
			while (FIND.consumeClick()) {
				client.setScreen(new FindScreen());
			}
		});
		ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
			if (screen instanceof AbstractContainerScreen<?> window && !(screen instanceof CreativeModeInventoryScreen)) {
				boolean chest = window.getMenu() instanceof ChestMenu || window.getMenu() instanceof ShulkerBoxMenu || window.getMenu() instanceof BackpackMenu;
				if (chest || screen instanceof InventoryScreen) {
					add(client, window, chest);
				}
				locks(client, window);
			}
		});
	}

	private static void add(Minecraft client, AbstractContainerScreen<?> screen, boolean chest) {
		ContainerScreenAccessor window = (ContainerScreenAccessor) screen;
		// The inventory has just enough room between the button with the crystal, its golden dot included, and the edge.
		int right = window.crystalbound$width() - (chest ? 7 : 3) - SIZE;
		int row = window.crystalbound$height() - 95;
		button(screen, chest ? right - SIZE - 2 : right, chest ? row : 58, "stash", () -> CrystalboundClient.send(Action.STASH, ""), StorageButtons::tray);
		button(screen, right, chest ? row : 70, "sort_inventory", () -> CrystalboundClient.send(Action.SORT, "inventory"), StorageButtons::lines);
		if (!chest) {
			return;
		}
		button(screen, right, 5, "sort", () -> CrystalboundClient.send(Action.SORT, "chest"), StorageButtons::lines);
		// A window of another size keeps the text.
		String before = searched == screen && search != null ? search.getValue() : StorageGlow.wanted();
		EditBox box = new EditBox(client.font, 0, 0, SEARCH, 12, Component.translatable("screen.crystalbound.storage.search"));
		box.setMaxLength(50);
		box.setHint(Component.translatable("screen.crystalbound.storage.search").withStyle(EditBox.SEARCH_HINT_STYLE));
		box.setValue(before);
		search = box;
		searched = screen;
		place(screen, box, right - SEARCH - 3, 4);
		Screens.getWidgets(screen).add(box);
		ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
			if (!box.isFocused()) {
				if (event.key() == GLFW.GLFW_KEY_F && event.hasControlDown()) {
					screen.setFocused(box);
					return false;
				}
				return true;
			}
			if (event.key() == GLFW.GLFW_KEY_ESCAPE) {
				return true;
			}
			if (event.key() == GLFW.GLFW_KEY_ENTER || event.key() == GLFW.GLFW_KEY_KP_ENTER) {
				screen.setFocused(null);
				return false;
			}
			// Otherwise the key for the inventory would close the window in the middle of a word.
			box.keyPressed(event);
			return false;
		});
		ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
			if (box.isFocused() && !box.isMouseOver(click.x(), click.y())) {
				screen.setFocused(null);
			} else if (click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT && box.isMouseOver(click.x(), click.y())) {
				box.setValue("");
				screen.setFocused(box);
				return false;
			}
			return true;
		});
		ScreenEvents.remove(screen).register(s -> {
			if (searched == s) {
				searched = null;
				search = null;
			}
		});
	}

	/** The window moves when the recipe book opens. */
	private static void place(AbstractContainerScreen<?> screen, net.minecraft.client.gui.components.AbstractWidget widget, int dx, int dy) {
		ContainerScreenAccessor window = (ContainerScreenAccessor) screen;
		widget.setPosition(window.crystalbound$left() + dx, window.crystalbound$top() + dy);
		ScreenEvents.beforeExtract(screen).register((s, graphics, mouseX, mouseY, partialTick) -> widget.setPosition(window.crystalbound$left() + dx, window.crystalbound$top() + dy));
	}

	private static void button(AbstractContainerScreen<?> screen, int dx, int dy, String name, Runnable action, Picture picture) {
		Component title = Component.translatable("screen.crystalbound.storage." + name, STASH.getTranslatedKeyMessage());
		PaintedButton button = new PaintedButton(0, 0, SIZE, SIZE, title, () -> {
			action.run();
			// Otherwise the space bar would press it again.
			screen.setFocused(null);
		}, (graphics, self, mouseX, mouseY) -> {
			int x = self.getX();
			int y = self.getY();
			graphics.fill(x, y, x + SIZE, y + SIZE, 0xFF373737);
			graphics.fill(x + 1, y + 1, x + SIZE - 1, y + SIZE - 1, self.isHovered() ? 0xFF8E5BD0 : 0xFF9A9A9A);
			picture.paint(graphics, x, y, self.isHovered() ? 0xFFFFFFFF : 0xFF2A2A2A);
		});
		button.setTooltip(Tooltip.create(title.copy().append("\n").append(Component.translatable("screen.crystalbound.storage." + (name.equals("stash") ? "stash.info" : "lock")).withStyle(net.minecraft.ChatFormatting.GRAY))));
		place(screen, button, dx, dy);
		Screens.getWidgets(screen).add(button);
	}

	private static void lines(GuiGraphicsExtractor graphics, int x, int y, int color) {
		graphics.fill(x + 2, y + 2, x + 8, y + 3, color);
		graphics.fill(x + 2, y + 4, x + 6, y + 5, color);
		graphics.fill(x + 2, y + 6, x + 4, y + 7, color);
	}

	private static void tray(GuiGraphicsExtractor graphics, int x, int y, int color) {
		graphics.fill(x + 4, y + 1, x + 6, y + 4, color);
		graphics.fill(x + 3, y + 4, x + 7, y + 5, color);
		graphics.fill(x + 4, y + 5, x + 6, y + 6, color);
		graphics.fill(x + 2, y + 5, x + 3, y + 8, color);
		graphics.fill(x + 7, y + 5, x + 8, y + 8, color);
		graphics.fill(x + 2, y + 7, x + 8, y + 8, color);
	}

	// ---- locks ----
	private static void locks(Minecraft client, AbstractContainerScreen<?> screen) {
		ContainerScreenAccessor window = (ContainerScreenAccessor) screen;
		ScreenMouseEvents.allowMouseClick(screen).register((s, click) -> {
			boolean alt = click.hasAltDown() || InputConstants.isKeyDown(client.getWindow(), GLFW.GLFW_KEY_LEFT_ALT);
			if (!alt || click.button() != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
				return true;
			}
			Slot slot = window.crystalbound$slot(click.x(), click.y());
			int number = slot == null ? -1 : Storage.number(screen.getMenu(), slot);
			if (number < 0) {
				return true;
			}
			CrystalboundClient.send(Action.LOCK, Integer.toString(number));
			client.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.4F));
			return false;
		});
		ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
			if (!STASH.matches(event) || screen.getFocused() instanceof EditBox) {
				return true;
			}
			CrystalboundClient.send(Action.STASH, "");
			return false;
		});
	}

	/** Over the item of a slot. */
	public static void mark(GuiGraphicsExtractor graphics, AbstractContainerScreen<?> screen, Slot slot) {
		if (searched == screen && search != null && !search.getValue().isBlank() && !matches(slot.getItem(), search.getValue(), 0)) {
			graphics.fill(slot.x, slot.y, slot.x + 16, slot.y + 16, slot.hasItem() ? 0xC8181818 : 0x60181818);
		}
		if (screen instanceof CreativeModeInventoryScreen) {
			return;
		}
		int number = Storage.number(screen.getMenu(), slot);
		if (number >= 0 && Storage.isLocked(Minecraft.getInstance().player, number)) {
			int x = slot.x;
			int y = slot.y;
			// A small padlock
			graphics.fill(x, y + 2, x + 6, y + 7, 0xFF3A2400);
			graphics.fill(x + 1, y, x + 5, y + 2, 0xFF3A2400);
			graphics.fill(x + 2, y + 1, x + 4, y + 2, 0xFF8B8B8B);
			graphics.fill(x + 1, y + 3, x + 5, y + 6, 0xFFFFC94A);
			graphics.fill(x + 2, y + 4, x + 4, y + 5, 0xFF3A2400);
		}
	}

	/** By its name, or by the name of something inside of it. */
	static boolean matches(ItemStack stack, String text, int depth) {
		if (stack.isEmpty()) {
			return false;
		}
		if (matches(stack.getHoverName(), text)) {
			return true;
		}
		var inside = stack.get(DataComponents.CONTAINER);
		return inside != null && depth < 3 && inside.nonEmptyItemCopyStream().anyMatch(thing -> matches(thing, text, depth + 1));
	}

	/** Every word has to be somewhere in the name. */
	static boolean matches(Component name, String text) {
		String all = name.getString().toLowerCase(Locale.ROOT);
		for (String word : text.toLowerCase(Locale.ROOT).trim().split("\\s+")) {
			if (!all.contains(word)) {
				return false;
			}
		}
		return true;
	}
}
