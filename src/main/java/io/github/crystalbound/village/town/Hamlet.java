package io.github.crystalbound.village.town;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import net.minecraft.core.BlockPos;

/**
 * What the world knows about a village that somebody has visited.
 *
 * @param key the chunk its structure starts in
 * @param done finished contracts for it
 */
public record Hamlet(long key, BlockPos center, int done) {
	private static final String[] FIRST = {"Oak", "Ash", "Fern", "Stone", "Mill", "Honey", "Brook", "Hazel", "Raven", "Wheat", "Elder", "Marsh", "Fox", "Copper", "Willow", "Thistle"};
	private static final String[] LAST = {"ford", "field", "wick", "hollow", "ham", "stead", "bridge", "well", "croft", "den", "gate", "brook", "ridge", "mead", "barrow", "ton"};

	static final Codec<Hamlet> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("key").forGetter(Hamlet::key),
			BlockPos.CODEC.fieldOf("center").forGetter(Hamlet::center), Codec.INT.optionalFieldOf("done", 0).forGetter(Hamlet::done)).apply(i, Hamlet::new));

	/** Always the same for the same place. */
	public String name() {
		int hash = Long.hashCode(key * 0x9E3779B97F4A7C15L);
		return FIRST[hash >>> 8 & 15] + LAST[hash >>> 16 & 15];
	}

	/** Every village belongs to the nearest city. */
	public City city() {
		return Cities.nearest(center).city();
	}
}
