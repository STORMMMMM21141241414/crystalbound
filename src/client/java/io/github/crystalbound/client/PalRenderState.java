package io.github.crystalbound.client;

import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;

class PalRenderState extends LivingEntityRenderState {
	float attack;
	boolean swimming;
	/** Casts no shadow. */
	public boolean dream;
	/** The real one of Vipressa's five. */
	public boolean breathes;
}
