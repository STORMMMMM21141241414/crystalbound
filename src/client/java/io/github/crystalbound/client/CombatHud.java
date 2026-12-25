package io.github.crystalbound.client;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.gear.RealmEffectsB;
import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.core.SkillBook;
import io.github.crystalbound.gear.RealmEffectsH;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.AttackIndicatorStatus;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.entity.HumanoidArm;

/** Focus and posture beside the hotbar, and the charge of a heavy hit under the crosshair. */
public final class CombatHud implements HudElement {
	private static final int WIDTH = 62;
	private static final int SLOT = 14;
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
		bar(graphics, x, bottom - 4, width, client.player.getAttachedOrElse(ModAttachments.FOCUS, 0) / (float) RealmEffectsH.mostFocus(client.player), FOCUS, FOCUS_LIGHT);
		int guard = client.player.getAttachedOrElse(ModAttachments.GUARD, (int) CombatMath.MAX_POSTURE);
		if (guard < CombatMath.MAX_POSTURE || client.player.isBlocking()) {
			bar(graphics, x, bottom - 12, width, guard / (float) CombatMath.MAX_POSTURE, GUARD, GUARD_LIGHT);
		}
		SkillBook book = CrystalboundClient.progress().skills();
		int slotX = x - 1;
		if (book.has(Skill.DASH)) {
			// Under the focus, so that it does not need a place of its own.
			graphics.fill(x - 1, bottom + 2, x + Math.round((width + 2) * (1 - Moving.dodgePause())) - 1, bottom + 3, Moving.dodgePause() > 0 ? GUARD : 0xFFB8F0B0);
		}
		boolean lost = (client.player.getAttachedOrElse(ModAttachments.LOST_SCREEN, 0) & 2) != 0;
		for (int i = 0; !lost && i < SkillBook.SLOTS && slotX + SLOT <= graphics.guiWidth(); i++) {
			Skill skill = book.at(i);
			if (skill != null) {
				slot(graphics, client, slotX, bottom - 13 - SLOT, i, skill);
				slotX += SLOT + 1;
			}
		}
	}

	private static void slot(GuiGraphicsExtractor graphics, Minecraft client, int x, int y, int number, Skill skill) {
		graphics.fill(x, y, x + SLOT, y + SLOT, FRAME);
		boolean poor = client.player.getAttachedOrElse(ModAttachments.FOCUS, 0) < RealmEffectsB.focus(client.player, skill.focus) && !client.player.hasInfiniteMaterials();
		graphics.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, EMPTY);
		graphics.pose().pushMatrix();
		graphics.pose().translate(x + 1, y + 1);
		graphics.pose().scale(0.75F, 0.75F);
		graphics.item(SkillIcons.of(skill), 0, 0);
		graphics.pose().popMatrix();
		float pause = SkillKeys.pause(skill);
		if (pause > 0 || poor) {
			graphics.fill(x + 1, y + SLOT - 1 - Math.round((SLOT - 2) * (poor ? 1 : pause)), x + SLOT - 1, y + SLOT - 1, 0xA0101018);
		}
		float forgotten = SkillKeys.forgotten(skill);
		if (forgotten > 0) {
			// Nothing is left of it but a question, and the water runs out of the slot.
			graphics.fill(x + 1, y + 1, x + SLOT - 1, y + SLOT - 1, 0xFF0C2A30);
			graphics.fill(x + 1, y + SLOT - 1 - Math.round((SLOT - 2) * forgotten), x + SLOT - 1, y + SLOT - 1, 0xFF1E6A70);
			graphics.centeredText(client.font, "?", x + SLOT / 2, y + (SLOT - 8) / 2, 0xFFC8FFF8);
		}
		graphics.pose().pushMatrix();
		graphics.pose().translate(x + SLOT / 2F, y - 5);
		graphics.pose().scale(0.6F, 0.6F);
		graphics.centeredText(client.font, SkillKeys.name(number), 0, 0, poor ? 0xFF9090A0 : 0xFFFFFFFF);
		graphics.pose().popMatrix();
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
