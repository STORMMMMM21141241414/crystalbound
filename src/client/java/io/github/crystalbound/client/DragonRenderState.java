package io.github.crystalbound.client;

import io.github.crystalbound.boss.DragonMove;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

final class DragonRenderState extends LivingEntityRenderState {
	DragonMove move = DragonMove.IDLE;
	boolean mirrored;
	float moveTime;
	DragonMove previousMove = DragonMove.IDLE;
	boolean previousMirrored;
	float previousMoveTime;
	boolean enraged;
}
