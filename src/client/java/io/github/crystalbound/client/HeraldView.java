package io.github.crystalbound.client;

import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.herald.FloatingPiece;
import io.github.crystalbound.herald.Payloads;
import io.github.crystalbound.herald.Pieces;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.attribute.EnvironmentAttribute;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

/** What the last fight looks and sounds like at this computer, beside the sky: no fog, its music, the moments in which the picture stops, and the time of the pieces. */
public final class HeraldView {
	private static final int BLACK = 0xFF000000;
	private static final Map<EnvironmentAttribute<?>, Object> LOOK = Map.of(EnvironmentAttributes.FOG_COLOR, BLACK, EnvironmentAttributes.SKY_COLOR, BLACK, EnvironmentAttributes.CLOUD_COLOR, 0,
			// Pale stone and white cloth stay pale, although there is nothing that shines.
			EnvironmentAttributes.AMBIENT_LIGHT_COLOR, 0xFFC4BFC6,
			EnvironmentAttributes.FOG_START_DISTANCE, 400F, EnvironmentAttributes.FOG_END_DISTANCE, 500F, EnvironmentAttributes.SKY_FOG_END_DISTANCE, 500F);
	private static final Set<EnvironmentAttribute<?>> PLAIN = Set.of(EnvironmentAttributes.SUNRISE_SUNSET_COLOR);
	/** The music in the fight, and after the island is gone. */
	private static final float QUIET = 0.5F;
	private static final float LOUD = 1;
	private static final int SILENCE = 40;
	/** So strong a hit has to be to stop the picture, and for how many milliseconds. Not again right after it. */
	private static final double HEAVY = 1.3;
	private static final long STOP = 65;
	private static final long BETWEEN = 700;

	private static @Nullable Tune tune;
	private static float volume = QUIET;
	private static int silent;
	private static boolean over;
	private static long stopped;
	private static double clock;
	private static boolean ticking;

	private static final class Tune extends AbstractTickableSoundInstance {
		private Tune() {
			super(SoundEvents.MUSIC_DRAGON.value(), SoundSource.MUSIC, SoundInstance.createUnseededRandom());
			looping = true;
			relative = true;
			attenuation = SoundInstance.Attenuation.NONE;
			volume = 0.02F;
		}

		@Override
		public boolean canStartSilent() {
			return true;
		}

		@Override
		public void tick() {
			volume = Mth.approach(volume, tune == this ? HeraldView.volume : 0, 0.03F);
			if (tune != this && volume <= 0) {
				stop();
			}
		}
	}

	private HeraldView() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Hush.TYPE, (payload, context) -> {
			switch (payload.music()) {
				case Payloads.Hush.SILENCE -> {
					silent = SILENCE;
					over = true;
				}
				case Payloads.Hush.LOUD -> {
					volume = LOUD;
					over = false;
				}
				default -> over = true;
			}
		});
		ClientTickEvents.START_LEVEL_TICK.register(HeraldView::pieces);
		ClientTickEvents.END_CLIENT_TICK.register(HeraldView::music);
	}

	// ---- light and fog ----
	@SuppressWarnings("unchecked")
	public static <T> @Nullable T look(EnvironmentAttribute<T> attribute) {
		return LOOK.containsKey(attribute) ? (T) LOOK.get(attribute) : PLAIN.contains(attribute) ? attribute.defaultValue() : null;
	}

	// ---- pieces ----
	/** The time of this computer follows that of the server smoothly, so that nobody who stands on a piece is shaken. */
	private static void pieces(Level level) {
		List<FloatingPiece> pieces = Pieces.in(level);
		if (pieces.isEmpty()) {
			ticking = false;
			return;
		}
		double real = level.getGameTime() + 1;
		clock = ticking && Math.abs(real - clock - 1) < 20 ? clock + 1 + (real - clock - 1) * 0.02 : real;
		ticking = true;
		Pieces.step(level, clock);
	}

	// ---- music ----
	private static void music(Minecraft client) {
		boolean fight = false;
		if (client.level != null && client.level.dimension() == Level.END) {
			for (var entity : client.level.entitiesForRendering()) {
				fight |= entity instanceof Boss boss && boss.bossKind() == BossKind.HERALD && !boss.isDeadOrDying();
			}
		}
		if (silent > 0) {
			// Really nothing, not even footsteps.
			silent--;
			client.getSoundManager().stop();
			tune = null;
		}
		if (!fight) {
			tune = null;
			volume = QUIET;
			over = over && client.level != null && client.level.dimension() == Level.END;
		} else {
			client.getMusicManager().stopPlaying();
			if (over) {
				tune = null;
			} else if (tune == null) {
				tune = new Tune();
				client.getSoundManager().play(tune);
			}
		}
		if (EndSky.stares()) {
			client.getMusicManager().stopPlaying();
		}
	}

	/** How loud the music is, for tests: 0 if there is none. */
	public static float loudness() {
		return tune == null ? 0 : volume;
	}

	// ---- heavy hits ----
	/** Something heavy has hit the ground. {@code felt}: how strong it is where the player stands. */
	static void hit(double felt) {
		long now = Util.getMillis();
		if (felt >= HEAVY && !ClientSettings.lessShaking() && EndSky.black() && now - stopped > BETWEEN && !HeraldScene.runs()) {
			stopped = now;
		}
	}

	/** The picture stands still for a moment. */
	public static boolean stands() {
		return Util.getMillis() - stopped < STOP;
	}
}
