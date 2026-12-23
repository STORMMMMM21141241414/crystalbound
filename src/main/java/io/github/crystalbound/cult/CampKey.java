package io.github.crystalbound.cult;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/** One camp of the world: its kind and the chunk it starts in. */
public record CampKey(CampKind kind, long chunk) {
	public static final Codec<CampKey> CODEC = RecordCodecBuilder.create(i -> i.group(CampKind.CODEC.fieldOf("kind").forGetter(CampKey::kind),
			Codec.LONG.fieldOf("chunk").forGetter(CampKey::chunk)).apply(i, CampKey::new));
}
