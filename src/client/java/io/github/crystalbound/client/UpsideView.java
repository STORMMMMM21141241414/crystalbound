package io.github.crystalbound.client;

import io.github.crystalbound.nether.Upside;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.util.Mth;

/** Turns the view of whoever walks on the ceiling, unless they have asked for a calm camera. */
public final class UpsideView {
	private static final float SPEED = 0.09F;
	private static float turned;
	private static float before;

	private UpsideView() {
	}

	static void register() {
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			before = turned;
			boolean wanted = client.player != null && Upside.is(client.player) && !ClientSettings.calmCamera();
			turned = client.player == null ? 0 : Mth.approach(turned, wanted ? 1 : 0, SPEED);
		});
	}

	/** How far the picture is rolled, in radians. */
	public static float roll(float partialTick) {
		float now = Mth.lerp(partialTick, before, turned);
		return now * now * (3 - 2 * now) * Mth.PI;
	}

	/** Whether left and right, up and down have changed places on the screen. */
	public static boolean mirrored() {
		return turned > 0.5F;
	}
}
