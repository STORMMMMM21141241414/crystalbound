package io.github.crystalbound.worldgen;

import io.github.crystalbound.core.WorldLevel;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

/**
 * Where the rare biomes of one world are. The world is split into cells of 1024 blocks with at most one rare biome each. Its centre is the
 * chunk in which Minecraft would start a structure with the same spacing, so the arena always ends up in the middle.
 */
public final class RareBiomeMap {
	/** In chunks, the same values as in structure_set/arenas.json. */
	public static final int SPACING = 64;
	public static final int SEPARATION = 48;
	public static final int SALT = 771_204_331;
	/** So far may the level of the place be away from the level of the boss. */
	public static final int TOLERANCE = 3;
	/** So far may the bosses of two neighbouring cells be apart. */
	public static final int NEIGHBOURS = 10;
	/** The largest radius of a biome in chunks: half the separation, so neighbours never touch. */
	private static final int REACH = SEPARATION / 2;
	/** Around the arena everything belongs to the biome, even a bit of coast. */
	private static final int CORE = 125;
	private static final int FREE_AROUND_ORIGIN = 700;
	/** In cells, how far the first Mist Marsh may be pushed away by seas. */
	private static final int START_SEARCH = 2;
	private static final RandomSpreadStructurePlacement PLACEMENT =
			new RandomSpreadStructurePlacement(SPACING, SEPARATION, RandomSpreadType.LINEAR, SALT);

	private final long seed;
	private final WorldLevel level;
	/** What would fit into a cell, before its neighbours are asked. */
	private final Map<Long, Site> candidates = new ConcurrentHashMap<>();
	private final Map<Long, Site> sites = new ConcurrentHashMap<>();
	private volatile Site start;

	/** {@code biome} is null where a cell stays empty. Of two that do not get along, the one with the higher {@code priority} stays. */
	public record Site(int x, int z, RareBiome biome, long priority) {
		private boolean isPushedAwayBy(Site other) {
			return other.biome != null && other.priority > priority && Math.abs(other.biome.bossLevel() - biome.bossLevel()) > NEIGHBOURS;
		}
	}

	/** {@code core} is the place around the arena, which ignores coasts. */
	public record Found(RareBiome biome, boolean core) {
	}

	public RareBiomeMap(long seed, WorldLevel level) {
		this.seed = seed;
		this.level = level;
	}

	private static ChunkPos center(long seed, int cellX, int cellZ) {
		return PLACEMENT.getPotentialStructureChunk(seed, cellX * SPACING, cellZ * SPACING);
	}

	public static int cell(int block) {
		return Math.floorDiv((block >> 4) + REACH, SPACING);
	}

	/** Distance to the centre of the closest possible arena. */
	public static double distanceToCenter(long seed, int blockX, int blockZ) {
		ChunkPos center = center(seed, cell(blockX), cell(blockZ));
		return Math.hypot(blockX - center.getMiddleBlockX(), blockZ - center.getMiddleBlockZ());
	}

	/** @param oceanAt tells whether the normal biome at a block position is an ocean
	 *  @return null where the normal biome stays */
	public Found find(int blockX, int blockZ, OceanCheck oceanAt) {
		Site site = site(cell(blockX), cell(blockZ), oceanAt);
		if (site.biome == null) {
			return null;
		}
		double dx = blockX - site.x;
		double dz = blockZ - site.z;
		double distance = Math.sqrt(dx * dx + dz * dz);
		if (distance >= REACH * 16 || distance > edge(Math.atan2(dz, dx), site)) {
			return null;
		}
		return new Found(site.biome, distance < CORE);
	}

	/** What a cell holds in the end. Computing it twice at the same time does no harm, the result is always the same. */
	public Site site(int cellX, int cellZ, OceanCheck oceanAt) {
		long key = ChunkPos.pack(cellX, cellZ);
		Site site = sites.get(key);
		if (site == null) {
			site = candidate(cellX, cellZ, oceanAt);
			for (int dx = -1; dx <= 1 && site.biome != null; dx++) {
				for (int dz = -1; dz <= 1 && site.biome != null; dz++) {
					if (site.isPushedAwayBy(candidate(cellX + dx, cellZ + dz, oceanAt))) {
						site = new Site(site.x, site.z, null, 0);
					}
				}
			}
			sites.put(key, site);
		}
		return site;
	}

	private Site candidate(int cellX, int cellZ, OceanCheck oceanAt) {
		long key = ChunkPos.pack(cellX, cellZ);
		Site site = candidates.get(key);
		if (site == null) {
			ChunkPos center = center(seed, cellX, cellZ);
			int x = center.getMiddleBlockX();
			int z = center.getMiddleBlockZ();
			Site first = start(oceanAt);
			if (x == first.x && z == first.z) {
				site = first;
			} else {
				long random = WorldLevel.mix(seed, cellX, cellZ, SALT);
				site = new Site(x, z, Math.hypot(x, z) < FREE_AROUND_ORIGIN ? null : fitting(x, z, random, oceanAt), random >>> 1);
			}
			candidates.put(key, site);
		}
		return site;
	}

	/** Two bosses can fit between their levels, so {@code random} decides. */
	private RareBiome fitting(int x, int z, long random, OceanCheck oceanAt) {
		int here = level.surface(x, z);
		boolean ocean = oceanAt.test(x, z);
		List<RareBiome> all = new ArrayList<>(2);
		for (RareBiome biome : RareBiome.values()) {
			if (biome.sea == ocean && Math.abs(biome.bossLevel() - here) <= TOLERANCE) {
				all.add(biome);
			}
		}
		return all.isEmpty() ? null : all.get((int) Math.floorMod(random, (long) all.size()));
	}

	/** The Mist Marsh that every world has near its origin, for the first boss. */
	public Site start(OceanCheck oceanAt) {
		Site found = start;
		if (found == null) {
			List<ChunkPos> centers = new ArrayList<>();
			for (int x = -START_SEARCH; x <= START_SEARCH; x++) {
				for (int z = -START_SEARCH; z <= START_SEARCH; z++) {
					ChunkPos center = center(seed, x, z);
					if (Math.hypot(center.getMiddleBlockX(), center.getMiddleBlockZ()) >= FREE_AROUND_ORIGIN) {
						centers.add(center);
					}
				}
			}
			centers.sort(Comparator.comparingDouble(c -> Math.hypot(c.getMiddleBlockX(), c.getMiddleBlockZ())));
			// If there is nothing but sea around, the marsh becomes an island.
			ChunkPos best = centers.stream().filter(this::isEasy).filter(c -> !oceanAt.test(c.getMiddleBlockX(), c.getMiddleBlockZ())).findFirst()
					.or(() -> centers.stream().filter(this::isEasy).findFirst()).orElse(centers.getFirst());
			start = found = new Site(best.getMiddleBlockX(), best.getMiddleBlockZ(), RareBiome.MIST_MARSH, Long.MAX_VALUE);
		}
		return found;
	}

	private boolean isEasy(ChunkPos center) {
		return Math.abs(level.surface(center.getMiddleBlockX(), center.getMiddleBlockZ()) - RareBiome.MIST_MARSH.bossLevel()) <= TOLERANCE;
	}

	/** A wavy outline between 200 and 380 blocks. */
	private static double edge(double angle, Site site) {
		return 290 + 45 * Math.sin(3 * angle + site.x) + 30 * Math.sin(5 * angle + site.z) + 15 * Math.sin(11 * angle + site.x);
	}

	@FunctionalInterface
	public interface OceanCheck {
		boolean test(int blockX, int blockZ);
	}
}
