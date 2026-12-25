package io.github.crystalbound.story;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;

/**
 * What the story has changed in the world, the same for everybody.
 *
 * @param keystones one bit for each {@link StoryBoss} whose Keystone is in the portal
 */
public record StoryWorld(int cycle, Optional<BlockPos> temple, int keystones, boolean lit, boolean saint, boolean finished) {
	public static final StoryWorld EMPTY = new StoryWorld(0, Optional.empty(), 0, false, false, false);

	public static final Codec<StoryWorld> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.INT.optionalFieldOf("cycle", 0).forGetter(StoryWorld::cycle),
			BlockPos.CODEC.optionalFieldOf("temple").forGetter(StoryWorld::temple),
			Codec.INT.optionalFieldOf("keystones", 0).forGetter(StoryWorld::keystones),
			Codec.BOOL.optionalFieldOf("lit", false).forGetter(StoryWorld::lit),
			Codec.BOOL.optionalFieldOf("saint", false).forGetter(StoryWorld::saint),
			Codec.BOOL.optionalFieldOf("finished", false).forGetter(StoryWorld::finished)).apply(i, StoryWorld::new));

	public StoryWorld withTemple(BlockPos pos) {
		return new StoryWorld(cycle, Optional.of(pos), keystones, lit, saint, finished);
	}

	public StoryWorld place(StoryBoss boss) {
		int all = keystones | boss.bit();
		return new StoryWorld(cycle, temple, all, lit || (all & StoryProgress.ALL) == StoryProgress.ALL, saint, finished);
	}

	public StoryWorld withSaint(boolean beaten) {
		return new StoryWorld(cycle, temple, keystones, lit, beaten, finished);
	}

	public StoryWorld withFinished(boolean beaten) {
		return new StoryWorld(cycle, temple, keystones, lit, saint, beaten);
	}

	/** Only the temple stays where it is. */
	public StoryWorld next() {
		return new StoryWorld(cycle + 1, temple, 0, false, false, false);
	}
}
