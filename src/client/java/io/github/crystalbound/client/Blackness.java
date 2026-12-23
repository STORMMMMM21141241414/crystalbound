package io.github.crystalbound.client;

import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.HeraldFight;
import io.github.crystalbound.story.Cosmos;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

/** From half health of Orrevane on its arena lies in the dark, and for a moment the island of the Herald. Whatever shines by itself, as all marks do, can still be seen. */
public final class Blackness {
	/** Of the light, at the end. */
	private static final float MOST = 0.93F;
	private static final float SPEED = 1 / 50F;

	private static float before;
	private static float now;

	private Blackness() {
	}

	static void tick(Minecraft client) {
		before = now;
		boolean dark = false;
		if (client.level != null && (Cosmos.is(client.level) || client.level.dimension() == Level.END)) {
			for (var entity : client.level.entitiesForRendering()) {
				dark |= entity instanceof Boss boss && !boss.isDeadOrDying() && (boss.bossKind() == BossKind.ORREVANE && boss.enraged() || boss.move() == HeraldFight.Move.NIGHT);
			}
		}
		now = client.level == null ? 0 : Mth.clamp(now + (dark ? SPEED : -SPEED), 0, 1);
	}

	/** What is left of the light. */
	public static float light(float partialTick) {
		return 1 - Mth.lerp(partialTick, before, now) * MOST;
	}
}
