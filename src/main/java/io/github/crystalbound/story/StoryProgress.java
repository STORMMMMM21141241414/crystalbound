package io.github.crystalbound.story;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * How far a player is in the story.
 *
 * @param cycle the cycle of the world this belongs to. If the world is further, the player starts again
 * @param beaten one bit for each {@link StoryBoss}
 * @param compass whether the way to the last temple was given
 * @param reveal whether the player has ever seen the ending
 * @param loops how often the player has started again
 */
public record StoryProgress(int cycle, int beaten, boolean compass, boolean reveal, int loops) {
	public static final StoryProgress EMPTY = new StoryProgress(0, 0, false, false, 0);
	public static final int ALL = (1 << StoryBoss.values().length) - 1;

	public static final Codec<StoryProgress> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.optionalFieldOf("cycle", 0).forGetter(StoryProgress::cycle),
			Codec.INT.optionalFieldOf("beaten", 0).forGetter(StoryProgress::beaten),
			Codec.BOOL.optionalFieldOf("compass", false).forGetter(StoryProgress::compass),
			Codec.BOOL.optionalFieldOf("reveal", false).forGetter(StoryProgress::reveal),
			Codec.INT.optionalFieldOf("loops", 0).forGetter(StoryProgress::loops)).apply(i, StoryProgress::new));

	public boolean hasBeaten(StoryBoss boss) {
		return (beaten & boss.bit()) != 0;
	}

	public int count() {
		return Integer.bitCount(beaten & ALL);
	}

	public boolean complete() {
		return (beaten & ALL) == ALL;
	}

	public StoryProgress beat(StoryBoss boss) {
		return new StoryProgress(cycle, beaten | boss.bit(), compass, reveal, loops);
	}

	public StoryProgress withCompass(boolean given) {
		return new StoryProgress(cycle, beaten, given, reveal, loops);
	}

	public StoryProgress withReveal() {
		return new StoryProgress(cycle, beaten, compass, true, loops);
	}

	/** Only somebody who was part of the old cycle has started again. */
	public StoryProgress inCycle(int now) {
		return now == cycle ? this : new StoryProgress(now, 0, false, reveal, beaten != 0 ? loops + 1 : loops);
	}
}
