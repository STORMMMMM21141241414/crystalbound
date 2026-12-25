package io.github.crystalbound.worldgen.arena;

import io.github.crystalbound.worldgen.RareBiome;

/**
 * Where an arena stands. {@code rim} is the height of the landscape around it, above the floor of the arena, clockwise at the distance
 * {@link #REACH}. Every chunk knows it, so big things can stand on ground that is not loaded yet.
 */
public record ArenaSite(RareBiome biome, int x, int floor, int z, int[] rim) {
	/** Structures reach 8 chunks at most, so this has to stay below 120. */
	public static final int REACH = 108;
	public static final int SAMPLES = 32;
	/** What a road can climb between the ring and the landscape. */
	private static final int STEEPEST = 32;

	public ArenaSite {
		if (rim.length != SAMPLES) {
			rim = new int[SAMPLES];
		}
	}

	double rim(double angle) {
		double turn = angle / (Math.PI * 2) * SAMPLES;
		int index = (int) Math.floor(turn);
		return Shapes.mix(rim[Math.floorMod(index, SAMPLES)], rim[Math.floorMod(index + 1, SAMPLES)], turn - index);
	}

	/** The land may rise or fall by one block per block, so one can walk up or down everywhere. */
	double join(double height, double radius, double angle) {
		double rim = Math.clamp(rim(angle), -STEEPEST, STEEPEST);
		double free = Math.max(0, REACH - radius);
		return Math.clamp(height, rim - free, rim + free);
	}
}
