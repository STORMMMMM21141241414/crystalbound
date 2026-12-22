package io.github.crystalbound.worldgen;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;

/** Implemented by Minecraft's list of overworld biomes. */
public interface RareBiomeHolders {
	/** Null for lists of other dimensions. */
	Holder<Biome> crystalbound$holder(RareBiome biome);
}
