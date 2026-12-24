package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.core.Reinforcing;
import io.github.crystalbound.forge.ForgeMenu;
import io.github.crystalbound.forge.ForgeMenu.Action;
import io.github.crystalbound.forge.ForgeMenu.Offer;
import io.github.crystalbound.forge.Reinforced;
import io.github.crystalbound.tier.MasterSmith;
import java.util.EnumMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

class ForgeScreen extends AbstractContainerScreen<ForgeMenu> {
	private static final Identifier BACKGROUND = Crystalbound.id("textures/gui/forge.png");
	private static final int TEXT = 0xFFF0E6D2;
	private static final int FADED = 0xFF8C8494;
	private static final int GOLD = 0xFFE8BC5C;
	private static final int RED = 0xFFF07060;
	private final Map<Action, PaintedButton> buttons = new EnumMap<>(Action.class);

	ForgeScreen(ForgeMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title, 176, 176);
		titleLabelY = 7;
		inventoryLabelY = 83;
	}

	@Override
	protected void init() {
		super.init();
		for (Action action : Action.values()) {
			Component name = Component.translatable("screen.crystalbound.forge." + action.name().toLowerCase(java.util.Locale.ROOT));
			buttons.put(action, addRenderableWidget(new PaintedButton(leftPos + 62, topPos + 35 + action.ordinal() * 16, 107, 15, name,
					() -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, action.ordinal()), (graphics, self, x, y) -> paint(graphics, self, action))));
		}
		Component gear = Component.translatable("screen.crystalbound.tier.open");
		addRenderableWidget(new PaintedButton(leftPos + 129, topPos + 5, 40, 13, gear, () -> ClientPlayNetworking.send(new MasterSmith.ForgePayload()), (graphics, self, x, y) -> {
			boolean hot = self.isHoveredOrFocused();
			graphics.fill(self.getX(), self.getY(), self.getX() + 40, self.getY() + 13, hot ? 0xFFFFDC8C : 0xFFB98A3C);
			graphics.fill(self.getX() + 1, self.getY() + 1, self.getX() + 39, self.getY() + 12, hot ? 0xFF6E4A66 : 0xFF54405C);
			graphics.text(font, self.getMessage(), self.getX() + 20 - font.width(self.getMessage()) / 2, self.getY() + 3, TEXT, false);
		})).setTooltip(Tooltip.create(Component.translatable("screen.crystalbound.tier.open.info")));
		containerTick();
	}

	@Override
	protected void containerTick() {
		super.containerTick();
		buttons.forEach((action, button) -> {
			Offer offer = menu.offer(action);
			button.active = offer != null && offer.problem() == null;
			button.setTooltip(offer != null && offer.problem() != null ? Tooltip.create(offer.problem())
					: Tooltip.create(Component.translatable("screen.crystalbound.forge." + action.name().toLowerCase(java.util.Locale.ROOT) + ".info")));
		});
	}

	private void paint(GuiGraphicsExtractor graphics, PaintedButton self, Action action) {
		int x = self.getX();
		int y = self.getY();
		int right = x + self.getWidth();
		int bottom = y + self.getHeight();
		Offer offer = menu.offer(action);
		boolean hot = self.active && self.isHoveredOrFocused();
		graphics.fill(x, y, right, bottom, self.active ? hot ? 0xFFFFDC8C : 0xFFB98A3C : 0xFF3C3646);
		graphics.fill(x + 1, y + 1, right - 1, bottom - 1, self.active ? hot ? 0xFF6E4A66 : 0xFF54405C : 0xFF2A2632);
		graphics.text(font, self.getMessage(), x + 5, y + 4, self.active ? TEXT : FADED, false);
		if (offer != null && offer.essences() > 0) {
			String cost = offer.essences() + (offer.parts() > 0 ? " + 1" : "");
			graphics.text(font, cost, right - 5 - font.width(cost), y + 4, offer.problem() == null ? GOLD : RED, false);
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		super.extractBackground(graphics, mouseX, mouseY, partialTick);
		graphics.blit(RenderPipelines.GUI_TEXTURED, BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
	}

	@Override
	protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
		graphics.text(font, title, titleLabelX, titleLabelY, GOLD, false);
		graphics.text(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, FADED, false);
		ItemStack item = menu.item();
		int steps = Reinforced.steps(item);
		for (int i = 0; i < Reinforcing.MAX; i++) {
			int x = 63 + i * 10;
			graphics.fill(x, 24, x + 8, 29, 0xFF17141C);
			graphics.fill(x + 1, 25, x + 7, 28, i < steps ? i < Reinforcing.PART_FROM - 1 ? 0xFFE89A3C : 0xFFC46CF0 : 0xFF3A3444);
		}
	}
}
