package io.github.crystalbound.city;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;

/** Where a city stands in this world. The height is the ground at the gate, y 0 of its plan. */
public record CitySite(City city, BlockPos center) {
	/** The streets, houses and fields: everything the guards watch over. */
	public static final int WALLS = 200;
	/** With the edge that blends into the land. */
	public static final int EDGE = WALLS + 48;

	public static final Codec<CitySite> CODEC = RecordCodecBuilder.create(i -> i.group(City.CODEC.fieldOf("city").forGetter(CitySite::city),
			BlockPos.CODEC.fieldOf("center").forGetter(CitySite::center)).apply(i, CitySite::new));

	/** Blocks on the map from the middle of the city. */
	public double distance(double x, double z) {
		return Math.hypot(x - center.getX(), z - center.getZ());
	}

	/** Inside the walls. Deep caves below do not belong to the city. */
	public boolean holds(BlockPos pos) {
		return pos.getY() > center.getY() - 24 && distance(pos.getX() + 0.5, pos.getZ() + 0.5) <= WALLS;
	}

	/** A place of the plan in the world. */
	public BlockPos at(BlockPos plan) {
		return plan.offset(center);
	}
}
