package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.pack.BackpackMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** The open backpack, in the cloth of the backpack itself. */
class BackpackScreen extends AbstractContainerScreen<BackpackMenu> {
	BackpackScreen(BackpackMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 114 + menu.kind().rows() * 18);
		titleLabelY = 6;
		inventoryLabelY = imageHeight - 92;
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		if (BackpackSlots.KEY.matches(event)) {
			onClose();
			return true;
		}
		return super.keyPressed(event);
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		graphics.blit(RenderPipelines.GUI_TEXTURED, Crystalbound.id("textures/gui/backpack/" + menu.kind().id() + ".png"), leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		graphics.text(font, title, titleLabelX, titleLabelY, 0xFFFFF3D6, true);
		graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, 0xFF5A3C20, false);
	}
}
