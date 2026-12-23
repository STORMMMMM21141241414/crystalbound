package io.github.crystalbound.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;

/** Shakes the view when something heavy hits nearby. The strength follows the option for screen effects. */
public final class CameraShake {
	private static final double RANGE = 60;
	private static final float MAX = 4;
	/** Of it is left with the setting for less shaking. */
	private static final float LESS = 0.3F;
	/** Share that is left after one second. */
	private static final double FADE = 0.06;
	private static float strength;
	private static long updated;

	private CameraShake() {
	}

	/** A strength of 1 is felt clearly next to it and not at all from 60 blocks away. */
	public static void add(Vec3 where, float amount) {
		Minecraft client = Minecraft.getInstance();
		if (client.player != null) {
			double near = 1 - client.player.position().distanceTo(where) / RANGE;
			if (near > 0) {
				// The strongest shake counts: many hits at once must not add up.
				HeraldView.hit(amount * near * near);
				strength = Math.min(MAX, Math.max(current(), (float) (amount * near * near)));
				updated = Util.getMillis();
			}
		}
	}

	private static float current() {
		return strength == 0 ? 0 : strength * (float) Math.pow(FADE, (Util.getMillis() - updated) / 1000.0);
	}

	/** Offset in degrees for yaw (0) or pitch (1). */
	public static float offset(int axis) {
		float now = current() * Minecraft.getInstance().options.screenEffectScale().get().floatValue() * (ClientSettings.lessShaking() ? LESS : 1);
		if (now < 0.01F) {
			return 0;
		}
		float time = Util.getMillis() % 100_000 / 1000F;
		return now * 1.4F * (Mth.sin(time * 61 + axis * 2.1F) * 0.65F + Mth.sin(time * 97 + axis * 4.7F) * 0.35F);
	}
}
