package io.github.crystalbound.city.life;

import io.github.crystalbound.city.City;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

/** What the bards of the cities play: one letter for every half beat, a dot is a rest. */
enum Melody {
	/** A steady tune for people who work with hammers. */
	CAIRNHOLD("e.e.g.a.b.a.g.e.d.d.e.g.e.......e.g.a.b.C.b.a.g.a.b.a.g.e.......", "e.......c.......g.......d.......e.......c.......a.......e.......", 5, SoundEvents.NOTE_BLOCK_FLUTE),
	/** Slow, for a town in the fog. */
	THORNWALL("a...e...g.f.e...d...f...e.......a...C...b.a.g...f.g.a...e.......", "a.......d.......d.......a.......a.......c.......f.......a.......", 6, SoundEvents.NOTE_BLOCK_FLUTE),
	/** A dance for the market. */
	BELLMERE("g.b.D.b.C.a.f.a.g.b.D.G.F.D.C.b.C.E.D.C.b.g.a.b.c.a.f.a.g.......", "g...d...c...f...g...b...d...d...c...g...g...e...c...f...g.......", 4, SoundEvents.NOTE_BLOCK_FLUTE);

	private static final String SCALE = "cdefgabCDEFG";
	/** Half steps above f sharp, the lowest note of a note block. */
	private static final int[] STEPS = {6, 8, 10, 11, 13, 15, 17, 18, 20, 22, 23, 24};
	private final String high;
	private final String low;
	final int beat;
	final Holder<SoundEvent> sound;

	Melody(String high, String low, int beat, Holder<SoundEvent> sound) {
		this.high = high;
		this.low = low;
		this.beat = beat;
		this.sound = sound;
	}

	static Melody of(City city) {
		return values()[city.ordinal()];
	}

	int length() {
		return high.length();
	}

	/** The pitch of the note at this place, or 0. */
	float high(int at) {
		return pitch(high.charAt(at));
	}

	float low(int at) {
		return pitch(low.charAt(at));
	}

	static float pitch(char note) {
		int step = SCALE.indexOf(note);
		return step < 0 ? 0 : (float) Math.pow(2, (STEPS[step] - 12) / 12.0);
	}
}
