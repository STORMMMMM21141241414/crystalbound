package io.github.crystalbound.guild;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.story.StoryBoss;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;

/** The boss a Hunter's Compass is for and who bought it. {@code medallions}: how it was paid, in case there is no temple. */
public record Quarry(StoryBoss boss, UUID owner, boolean medallions) {
	static final Codec<StoryBoss> BOSS = Codec.STRING.xmap(Quarry::boss, StoryBoss::id);
	static final Codec<Quarry> CODEC = RecordCodecBuilder.create(i -> i.group(BOSS.fieldOf("boss").forGetter(Quarry::boss),
			UUIDUtil.CODEC.fieldOf("owner").forGetter(Quarry::owner), Codec.BOOL.fieldOf("medallions").forGetter(Quarry::medallions)).apply(i, Quarry::new));

	/** Null for an unknown one. */
	public static StoryBoss boss(String id) {
		for (StoryBoss boss : StoryBoss.values()) {
			if (boss.id().equals(id)) {
				return boss;
			}
		}
		return null;
	}
}
