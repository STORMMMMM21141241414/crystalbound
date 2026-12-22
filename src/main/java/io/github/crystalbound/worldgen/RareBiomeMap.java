package io.github.crystalbound.worldgen;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

/**
 * Where the rare biomes of one world are. The world is split into cells of 2048 blocks with one rare biome each. Its centre is the
 * chunk in which Minecraft would start a structure with the same spacing, so the arena always ends up in the middle.
 */
public final class RareBiomeMap {
	/** In chunks, the same values as in structure_set/arenas.json. */
	public static final int SPACING = 128;
	public static final int SEPARATION = 48;
	public static final int SALT = 771_204_331;
	/** The largest radius of a biome in chunks: half the separation, so neighbours never touch. */
	private static final int REACH = SEPARATION / 2;
	/** Around the arena everything belongs to the biome, even a bit of coast. */
	private static final int CORE = 125;
	private static final int FREE_AROUND_ORIGIN = 700;
	private static final Set<String> CAVES = Set.of("lush_caves", "dripstone_caves", "deep_dark");
	private static final RandomSpreadStructurePlacement PLACEMENT =
			new RandomSpreadStructurePlacement(SPACING, SEPARATION, RandomSpreadType.LINEAR, SALT);

	private final long seed;
	private final Map<Long, Site> sites = new ConcurrentHashMap<>();

	/** {@code biome} is null where a cell stays empty. */
	private record Site(int x, int z, RareBiome biome) {
	}

	/** Lets the climate sampler of a world carry its map. */
	public interface Carrier {
		RareBiomeMap crystalbound$rareBiomes();

		void crystalbound$setRareBiomes(RareBiomeMap map);
	}

	public RareBiomeMap(long seed) {
		this.seed = seed;
	}

	/** Centre of the cell that a block belongs to. */
	private static ChunkPos center(long seed, int blockX, int blockZ) {
		return PLACEMENT.getPotentialStructureChunk(seed, cell(blockX) * SPACING, cell(blockZ) * SPACING);
	}

	private static int cell(int block) {
		return Math.floorDiv((block >> 4) + REACH, SPACING);
	}

	/** Distance to the centre of the closest possible arena. */
	public static double distanceToCenter(long seed, int blockX, int blockZ) {
		ChunkPos center = center(seed, blockX, blockZ);
		return Math.hypot(blockX - center.getMiddleBlockX(), blockZ - center.getMiddleBlockZ());
	}

	/** @param oceanAt tells whether the normal biome at a block position is an ocean
	 *  @return null where the normal biome stays */
	public RareBiome find(int blockX, int blockZ, Holder<Biome> normal, OceanCheck oceanAt) {
		long key = ChunkPos.pack(cell(blockX), cell(blockZ));
		Site site = sites.get(key);
		if (site == null) {
			site = create(blockX, blockZ, oceanAt);
			sites.put(key, site);
		}
		if (site.biome == null) {
			return null;
		}
		double dx = blockX - site.x;
		double dz = blockZ - site.z;
		double distance = Math.sqrt(dx * dx + dz * dz);
		if (distance >= REACH * 16 || distance > edge(Math.atan2(dz, dx), site) || CAVES.contains(path(normal))) {
			return null;
		}
		return distance < CORE || isOcean(normal) == site.biome.sea ? site.biome : null;
	}

	private Site create(int blockX, int blockZ, OceanCheck oceanAt) {
		ChunkPos center = center(seed, blockX, blockZ);
		int x = center.getMiddleBlockX();
		int z = center.getMiddleBlockZ();
		if (Math.hypot(x, z) < FREE_AROUND_ORIGIN) {
			return new Site(x, z, null);
		}
		int cellX = cell(blockX);
		int cellZ = cell(blockZ);
		// Every 3 x 3 cells hold each land biome once, shifted by the seed.
		int shift = (int) Math.floorMod(seed ^ seed >>> 32, 9L);
		int land = (Math.floorMod(cellX, 3) + 3 * Math.floorMod(cellZ, 3) + shift) % RareBiome.LAND.size();
		RareBiome biome = oceanAt.test(x, z) ? RareBiome.SEA.get(Math.floorMod(cellX + cellZ + shift, RareBiome.SEA.size())) : RareBiome.LAND.get(land);
		return new Site(x, z, biome);
	}

	/** A wavy outline between 200 and 380 blocks. */
	private static double edge(double angle, Site site) {
		return 290 + 45 * Math.sin(3 * angle + site.x) + 30 * Math.sin(5 * angle + site.z) + 15 * Math.sin(11 * angle + site.x);
	}

	private static String path(Holder<Biome> biome) {
		return biome.unwrapKey().map(k -> k.identifier().getPath()).orElse("");
	}

	public static boolean isOcean(Holder<Biome> biome) {
		return path(biome).endsWith("ocean");
	}

	@FunctionalInterface
	public interface OceanCheck {
		boolean test(int blockX, int blockZ);
	}
}
