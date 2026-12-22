package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.core.Leveling;
import io.github.crystalbound.core.PlayerProgress;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/** The player level takes the place of Minecraft's experience bar above the hotbar. */
public final class LevelBar {
	private static final Identifier BACKGROUND = Crystalbound.id("hud/level_bar_background");
	private static final Identifier PROGRESS = Crystalbound.id("hud/level_bar_progress");
	private static final int WIDTH = 182;
	private static final int HEIGHT = 5;
	private static final int OUTLINE = 0xFF000000;
	private static final int TEXT = 0xFFCB9BFF;

	private LevelBar() {
	}

	static void register() {
		HudElementRegistry.replaceElement(VanillaHudElements.EXPERIENCE_LEVEL, vanilla -> (graphics, delta) -> {
			if (showsVanilla()) {
				vanilla.extractRenderState(graphics, delta);
			}
		});
		// An element of its own, because everything attached to the vanilla one is skipped while Minecraft's own level is 0.
		HudElementRegistry.addLast(Crystalbound.id("level"), (graphics, delta) -> {
			Minecraft client = Minecraft.getInstance();
			if (!showsVanilla() && client.player != null && !client.options.hideGui && client.gameMode.hasExperience()) {
				number(graphics, client.font, String.valueOf(CrystalboundClient.progress().level()));
			}
		});
	}

	/** Enchanting and repairing are paid with Minecraft's own levels, so those stay visible there. */
	public static boolean showsVanilla() {
		Minecraft client = Minecraft.getInstance();
		return client.screen instanceof EnchantmentScreen || client.screen instanceof AnvilScreen;
	}

	public static void bar(GuiGraphicsExtractor graphics, int x, int y) {
		PlayerProgress progress = CrystalboundClient.progress();
		float share = progress.level() >= Leveling.MAX_LEVEL ? 1 : (float) progress.experience() / Leveling.needed(progress.level());
		int filled = Math.round(WIDTH * Math.clamp(share, 0, 1));
		graphics.blitSprite(RenderPipelines.GUI_TEXTURED, BACKGROUND, x, y, WIDTH, HEIGHT);
		if (filled > 0) {
			graphics.blitSprite(RenderPipelines.GUI_TEXTURED, PROGRESS, WIDTH, HEIGHT, 0, 0, x, y, filled, HEIGHT);
		}
	}

	private static void number(GuiGraphicsExtractor graphics, Font font, String level) {
		int x = (graphics.guiWidth() - font.width(level)) / 2;
		int y = graphics.guiHeight() - 35;
		graphics.text(font, level, x + 1, y, OUTLINE, false);
		graphics.text(font, level, x - 1, y, OUTLINE, false);
		graphics.text(font, level, x, y + 1, OUTLINE, false);
		graphics.text(font, level, x, y - 1, OUTLINE, false);
		graphics.text(font, level, x, y, TEXT, false);
	}
}
