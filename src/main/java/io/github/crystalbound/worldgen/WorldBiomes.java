package io.github.crystalbound.worldgen;

import io.github.crystalbound.core.WorldLevel;
import net.minecraft.world.level.biome.Climate;

/** Everything that decides about the biomes of one world. Minecraft carries it in the climate sampler. */
public final class WorldBiomes {
	/** On average a patch of one biome is this wide. */
	public static final int PATCH = 560;
	/** The borders of the patches are bent by this many blocks at most. */
	public static final int BENT = 85;

	public final WorldLevel level;
	public final RareBiomeMap rare;
	public final BiomeLevels table;
	/** The sampler of the world, which works everywhere, unlike the one of a chunk. */
	public final Climate.Sampler sampler;
	private final long seed;
	/** Only in the copy for one chunk, which one thread fills. */
	private final Column[] columns;

	/** Lets the climate sampler of a world carry this. */
	public interface Carrier {
		WorldBiomes crystalbound$biomes();

		void crystalbound$setBiomes(WorldBiomes biomes);
	}

	/** What is the same from the bottom of the world to its top. */
	public final class Column {
		private final int x;
		private final int z;
		/** Level on the surface. */
		public final int level;
		private final double soft;
		private final long patch;
		private final RareBiome rare;
		private final boolean core;
		private BiomeLevels.Entry lastFound;
		private BiomeLevels.Entry lastChosen;

		private Column(int x, int z, RareBiomeMap.OceanCheck oceanAt) {
			this.x = x;
			this.z = z;
			RareBiomeMap.Found found = rareBiomes().find(x, z, oceanAt);
			rare = found == null ? null : found.biome();
			core = found != null && found.core();
			double exact = WorldBiomes.this.level.exact(x, z);
			level = WorldLevel.round(exact);
			soft = exact + wobble(x, z);
			patch = patch(x, z);
		}

		private RareBiomeMap rareBiomes() {
			return WorldBiomes.this.rare;
		}

		/** The biome with an arena at this place, or null. */
		public RareBiome rare(boolean ocean, boolean cave) {
			return rare != null && !cave && (core || ocean == rare.sea) ? rare : null;
		}

		/** The biome that replaces this one, or the same one. */
		public BiomeLevels.Entry choose(BiomeLevels.Entry found) {
			if (found != lastFound) {
				int bonus = found.climate().equals("cave") ? WorldLevel.CAVE_BONUS : 0;
				lastChosen = table.choose(found, Math.min(WorldLevel.MAX, level + bonus), soft + bonus, patch);
				lastFound = found;
			}
			return lastChosen;
		}
	}

	public WorldBiomes(long seed, Climate.Sampler sampler, BiomeLevels table) {
		this(seed, sampler, table, new WorldLevel(seed), null, null);
	}

	private WorldBiomes(long seed, Climate.Sampler sampler, BiomeLevels table, WorldLevel level, RareBiomeMap rare, Column[] columns) {
		this.seed = seed;
		this.sampler = sampler;
		this.table = table;
		this.level = level;
		this.rare = rare == null ? new RareBiomeMap(seed, level) : rare;
		this.columns = columns;
	}

	/** A copy that remembers its 16 columns, because a chunk asks for each of them about 100 times. */
	public WorldBiomes forChunk() {
		return new WorldBiomes(seed, sampler, table, level, rare, new Column[16]);
	}

	/** @param oceanAt tells whether the normal biome at a block position is an ocean */
	public Column column(int blockX, int blockZ, RareBiomeMap.OceanCheck oceanAt) {
		if (columns == null) {
			return new Column(blockX, blockZ, oceanAt);
		}
		int index = blockX >> 2 & 3 | (blockZ >> 2 & 3) << 2;
		Column column = columns[index];
		if (column == null || column.x != blockX || column.z != blockZ) {
			columns[index] = column = new Column(blockX, blockZ, oceanAt);
		}
		return column;
	}

	/** At most 1.5 levels up or down. */
	private double wobble(double x, double z) {
		double phase = seed & 0xFFFF;
		return 0.8 * Math.sin(x / 71 + phase + 1.7 * Math.sin(z / 113)) * Math.sin(z / 67 + phase + 1.7 * Math.sin(x / 127))
				+ 0.7 * Math.sin(x / 29 + 2 * Math.sin(z / 41)) * Math.sin(z / 31 + 2 * Math.sin(x / 37));
	}

	/** Splits the world into patches about as large as Minecraft's biomes, each with its own random number. */
	public long patch(double x, double z) {
		double bentX = bentX(x, z);
		double bentZ = bentZ(x, z);
		int cellX = (int) Math.floor(bentX / PATCH);
		int cellZ = (int) Math.floor(bentZ / PATCH);
		double closest = Double.MAX_VALUE;
		long result = 0;
		for (int cx = cellX - 1; cx <= cellX + 1; cx++) {
			for (int cz = cellZ - 1; cz <= cellZ + 1; cz++) {
				long random = WorldLevel.mix(seed, cx, cz, 77);
				double dx = middleX(cx, random) - bentX;
				double dz = middleZ(cz, random) - bentZ;
				double distance = dx * dx + dz * dz;
				if (distance < closest) {
					closest = distance;
					result = random;
				}
			}
		}
		return result;
	}

	private static double bentX(double x, double z) {
		return x + 60 * Math.sin(z / 97) + 25 * Math.sin(z / 37 + x / 83);
	}

	private static double bentZ(double x, double z) {
		return z + 60 * Math.sin(x / 89) + 25 * Math.sin(x / 41 + z / 79);
	}

	private static double middleX(int cell, long random) {
		return (cell + 0.1 + 0.8 * WorldLevel.unit(random)) * PATCH;
	}

	private static double middleZ(int cell, long random) {
		return (cell + 0.1 + 0.8 * WorldLevel.unit(WorldLevel.mix(random, 1))) * PATCH;
	}

	/** The block in the middle of the patch that belongs to a cell of {@link #PATCH} blocks. */
	public static int[] middle(long seed, int cellX, int cellZ) {
		long random = WorldLevel.mix(seed, cellX, cellZ, 77);
		double wantedX = middleX(cellX, random);
		double wantedZ = middleZ(cellZ, random);
		double x = wantedX;
		double z = wantedZ;
		double closest = Double.MAX_VALUE;
		int[] result = new int[2];
		// Bending cannot be turned back exactly, so this comes closer step by step.
		for (int i = 0; i < 24 && closest > 4; i++) {
			double dx = wantedX - bentX(x, z);
			double dz = wantedZ - bentZ(x, z);
			if (dx * dx + dz * dz < closest) {
				closest = dx * dx + dz * dz;
				result[0] = (int) Math.floor(x);
				result[1] = (int) Math.floor(z);
			}
			x += dx * 0.5;
			z += dz * 0.5;
		}
		return result;
	}
}
