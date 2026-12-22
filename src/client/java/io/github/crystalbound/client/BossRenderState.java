package io.github.crystalbound.client;

import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.boss.DragonMove;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

final class BossRenderState extends LivingEntityRenderState {
	BossMove move = DragonMove.IDLE;
	boolean mirrored;
	float moveTime;
	BossMove previousMove = DragonMove.IDLE;
	boolean previousMirrored;
	float previousMoveTime;
	boolean enraged;
}
