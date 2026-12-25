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
	/** What it wears, see TzakuruFight. */
	int form;
	/** From 0 to 1. */
	float health = 1;
	/** 0 while a boss of the story still stands in the dark, 1 as soon as it is awake. */
	float lit = 1;
}
