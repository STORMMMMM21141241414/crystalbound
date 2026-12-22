package io.github.crystalbound.entity;

import net.minecraft.world.entity.MobCategory;

/** Where a species lives: decides how it spawns and moves. */
public enum Habitat {
	/** Spawns in daylight like farm animals. */
	LAND(MobCategory.CREATURE, 7),
	/** Swims, but also walks on land. */
	WATER(MobCategory.CREATURE, 7),
	/** Shares the mob cap with bats, because cave biomes get no animals when the world is generated. */
	CAVE(MobCategory.AMBIENT, 10),
	NETHER(MobCategory.CREATURE, 15),
	END(MobCategory.CREATURE, 15);

	public final MobCategory category;
	public final int spawnWeight;

	Habitat(MobCategory category, int spawnWeight) {
		this.category = category;
		this.spawnWeight = spawnWeight;
	}
}
