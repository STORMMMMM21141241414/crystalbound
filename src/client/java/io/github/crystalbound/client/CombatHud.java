package io.github.crystalbound.client;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.core.CombatMath;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.HumanoidArm;

/** Focus and posture beside the hotbar, and the charge of a heavy hit under the crosshair. */
public final class CombatHud implements HudElement {
	private static final int WIDTH = 62;
	private static final int FRAME = 0xFF1A1420;
	private static final int EMPTY = 0xFF3A3244;
	private static final int FOCUS = 0xFF46C8F0;
	private static final int FOCUS_LIGHT = 0xFFA8ECFF;
	private static final int GUARD = 0xFFE8B838;
	private static final int GUARD_LIGHT = 0xFFFFE69A;

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker delta) {
		Minecraft client = Minecraft.getInstance();
		if (client.player == null || client.options.hideGui || client.player.isSpectator()) {
			return;
		}
		float charged = Attacking.charged();
		if (charged >= 0) {
			int x = graphics.guiWidth() / 2 - 11;
			int y = graphics.guiHeight() / 2 + 12;
			graphics.fill(x - 1, y - 1, x + 23, y + 3, FRAME);
			graphics.fill(x, y, x + Math.round(22 * charged), y + 2, charged >= 1 ? 0xFFFFF0A0 : 0xFFE07838);
		}
		// Beside the hotbar. The left side can hold a second item there, so the bars move away.
		int x = graphics.guiWidth() / 2 + 91 + 8;
		if (client.options.attackIndicator().get() == AttackIndicatorStatus.HOTBAR) {
			x += 22;
		}
		if (client.player.getMainArm() == HumanoidArm.LEFT && !client.player.getOffhandItem().isEmpty()) {
			x += 29;
		}
		int width = Math.min(WIDTH, graphics.guiWidth() - x - 3);
		if (width < 20) {
			return;
		}
		int bottom = graphics.guiHeight() - 6;
		bar(graphics, x, bottom - 4, width, client.player.getAttachedOrElse(ModAttachments.FOCUS, 0) / (float) CombatMath.MAX_FOCUS, FOCUS, FOCUS_LIGHT);
		int guard = client.player.getAttachedOrElse(ModAttachments.GUARD, (int) CombatMath.MAX_POSTURE);
		if (guard < CombatMath.MAX_POSTURE || client.player.isBlocking()) {
			bar(graphics, x, bottom - 12, width, guard / (float) CombatMath.MAX_POSTURE, GUARD, GUARD_LIGHT);
		}
	}

	private static void bar(GuiGraphicsExtractor graphics, int x, int y, int width, float share, int color, int light) {
		graphics.fill(x - 1, y - 1, x + width + 1, y + 5, FRAME);
		graphics.fill(x, y, x + width, y + 4, EMPTY);
		int filled = Math.round(width * Math.clamp(share, 0, 1));
		if (filled > 0) {
			graphics.fill(x, y, x + filled, y + 4, color);
			graphics.fill(x, y, x + filled, y + 1, light);
		}
	}
}
