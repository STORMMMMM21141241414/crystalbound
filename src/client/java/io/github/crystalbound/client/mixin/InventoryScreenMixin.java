package io.github.crystalbound.client.mixin;

import io.github.crystalbound.gear.Accessories;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Frames for the slots of accessories, like those in the picture of the inventory. */
@Mixin(InventoryScreen.class)
abstract class InventoryScreenMixin {
	@Inject(method = "extractBackground", at = @At("TAIL"))
	private void crystalbound$frames(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo info) {
		ContainerScreenAccessor window = (ContainerScreenAccessor) this;
		for (int i = 0; i < Accessories.open(Minecraft.getInstance().player); i++) {
			int x = window.crystalbound$left() + 76;
			int y = window.crystalbound$top() + 7 + i * 18;
			graphics.fill(x, y, x + 18, y + 18, 0xFFFFFFFF);
			graphics.fill(x, y, x + 17, y + 17, 0xFF373737);
			graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF8B8B8B);
			if (Accessories.get(Minecraft.getInstance().player, i).isEmpty()) {
				// A ring.
				graphics.fill(x + 6, y + 4, x + 12, y + 5, 0xFF6E6E6E);
				graphics.fill(x + 6, y + 13, x + 12, y + 14, 0xFF6E6E6E);
				graphics.fill(x + 4, y + 6, x + 5, y + 12, 0xFF6E6E6E);
				graphics.fill(x + 13, y + 6, x + 14, y + 12, 0xFF6E6E6E);
				graphics.fill(x + 5, y + 5, x + 6, y + 6, 0xFF6E6E6E);
				graphics.fill(x + 12, y + 5, x + 13, y + 6, 0xFF6E6E6E);
				graphics.fill(x + 5, y + 12, x + 6, y + 13, 0xFF6E6E6E);
				graphics.fill(x + 12, y + 12, x + 13, y + 13, 0xFF6E6E6E);
			}
		}
	}
}
