package io.github.crystalbound.worldgen;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import io.github.crystalbound.core.WorldLevel;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Map;
import java.util.function.LongFunction;
import java.util.stream.LongStream;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The rules of the plan in many worlds, with Minecraft's real climate but without generating anything. */
class LevelMapTest {
	private static final int WORLDS = 100;
	/** How far the search for the new biomes goes. */
	private static final int FAR = 12_000;
	private static HolderLookup.Provider registries;
	private static MultiNoiseBiomeSource source;
	private static BiomeLevels table;

	/** One world as the game would see it. */
	record World(WorldBiomes biomes, RandomState state) {
		static World of(long seed) {
			RandomState state = RandomState.create(registries, NoiseGeneratorSettings.OVERWORLD, seed);
			return new World(new WorldBiomes(seed, state.sampler(), table), state);
		}

		Holder<Biome> normal(int x, int y, int z) {
			return source.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(y), QuartPos.fromBlock(z), state.sampler());
		}

		boolean ocean(int x, int z) {
			return BiomeHolders.isOcean(normal(x, 64, z));
		}

		RareBiomeMap.Site site(int cellX, int cellZ) {
			return biomes.rare.site(cellX, cellZ, this::ocean);
		}

		/** The name of the biome on the surface. */
		String biome(int x, int z) {
			// High above the ground there are no caves.
			return biome(x, 300, z);
		}

		String biome(int x, int y, int z) {
			Holder<Biome> normal = normal(x, y, z);
			String id = normal.unwrapKey().orElseThrow().identifier().toString();
			WorldBiomes.Column column = biomes.column(x, z, this::ocean);
			BiomeLevels.Entry entry = table.entry(id);
			RareBiome rare = column.rare(BiomeHolders.isOcean(normal), entry != null && entry.climate().equals("cave"));
			return rare != null ? rare.key.identifier().toString() : entry == null ? id : column.choose(entry).id();
		}
	}

	@BeforeAll
	static void start() throws IOException {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		registries = VanillaRegistries.createLookup();
		source = MultiNoiseBiomeSource.createFromPreset(registries.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST)
				.getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD));
		table = BiomeLevels.parse(List.of(levels("minecraft"), levels("crystalbound")));
	}

	/** Nobody should have to search for the new biomes for hours. */
	@Test
	void newBiomesAreNotFarAway() throws IOException {
		List<String> ids = List.of("whisperfield", "lanternwood", "candlefen", "ribbon_rivers", "petalfall_vale", "amber_steppe", "shellsong_coast", "chime_hollows", "moonsnow_fields", "paper_isles", "witchroot_mire", "antler_forest", "kiln_barrens", "mirage_sea", "kite_highlands", "rootlight_caverns", "dream_meadow", "gravewood", "idol_jungle", "bubble_marsh", "mirror_lakes", "aurora_shelf", "saffron_mesas", "giants_garden", "cloudstep_peaks", "abyss_gardens", "sunken_library", "ember_orchard", "bloodrose_thicket", "twilight_reach", "frostglass_spires", "soulwillow_valley", "thunder_steps", "shattered_moor", "starfall_crater", "clockwork_caves", "serpent_mangroves", "silent_deep", "worldroot", "tempest_crown");
		var planned = levels("crystalbound").getAsJsonObject();
		Map<String, int[]> ranges = new HashMap<>();
		for (String id : ids) {
			var range = planned.getAsJsonObject("crystalbound:" + id).getAsJsonArray("levels");
			// Caves are more dangerous than what is above them.
			int bonus = table.entry("crystalbound:" + id).climate().equals("cave") ? WorldLevel.CAVE_BONUS : 0;
			ranges.put(id, new int[] {range.get(0).getAsInt() - bonus, range.get(1).getAsInt() - bonus});
		}
		Set<String> caves = ids.stream().filter(id -> table.entry("crystalbound:" + id).climate().equals("cave")).collect(java.util.stream.Collectors.toSet());
		// Once around in every world, for all of them together.
		List<Map<String, Integer>> worlds = worlds(seed -> {
			World world = World.of(seed);
			WorldLevel level = world.biomes.level;
			Map<String, Integer> first = new HashMap<>();
			Set<String> missing = new HashSet<>(ids);
			for (int r = 0; r < FAR && !missing.isEmpty(); r += 64) {
				int points = Math.max(1, (int) (r * Math.PI * 2 / 64));
				for (int i = 0; i < points; i++) {
					double angle = Math.PI * 2 * i / points;
					int x = (int) (Math.cos(angle) * r);
					int z = (int) (Math.sin(angle) * r);
					// Only where one of them may be, see biomesFitTheLevelOfTheirPlace.
					int here = level.surface(x, z);
					if (missing.stream().noneMatch(id -> here >= ranges.get(id)[0] - 3 && here <= ranges.get(id)[1] + 3)) {
						continue;
					}
					for (int y : new int[] {300, 0}) {
						if (y == 0 && missing.stream().noneMatch(caves::contains)) {
							continue;
						}
						String id = world.biome(x, y, z).replace("crystalbound:", "");
						if (missing.remove(id)) {
							first.put(id, r);
						}
					}
				}
			}
			return first;
		});
		for (String id : ids) {
			List<Integer> far = worlds.stream().map(first -> first.getOrDefault(id, FAR)).sorted().toList();
			System.out.println(id + ": nearest " + far.getFirst() + ", usual " + far.get(WORLDS / 2) + ", 90 % " + far.get(WORLDS * 9 / 10) + ", farthest " + far.getLast());
			// The distance at which its lowest level is planned, see levelRisesSmoothlyFromAnEasyStart.
			double plan = (ranges.get(id)[0] - 3.5) / 47 * 10_000;
			assertTrue(far.get(WORLDS / 2) < Math.max(2500, plan + 1200), id + " " + far);
		}
	}


	private static com.google.gson.JsonElement levels(String of) throws IOException {
		return JsonParser.parseString(Files.readString(Path.of("src/main/resources/data/crystalbound/biome_level/" + of + ".json")));
	}

	private static <T> List<T> worlds(LongFunction<T> job) {
		return LongStream.range(0, WORLDS).parallel().mapToObj(i -> job.apply(WorldLevel.mix(i, 2026))).toList();
	}

	@Test
	void levelRisesSmoothlyFromAnEasyStart() {
		int falling = 0;
		int ways = 0;
		for (long world = 0; world < WORLDS; world++) {
			WorldLevel level = new WorldLevel(WorldLevel.mix(world, 2026));
			assertTrue(level.surface(0, 0) <= 3);
			for (int way = 0; way < 16; way++) {
				double dx = Math.cos(way * Math.PI / 8);
				double dz = Math.sin(way * Math.PI / 8);
				int last = level.surface(0, 0);
				int highest = 0;
				boolean fell = false;
				for (int r = 16; r < 20_000; r += 16) {
					int now = level.surface(dx * r, dz * r);
					assertTrue(Math.abs(now - last) <= 1, "a jump from " + last + " to " + now);
					assertTrue(now >= 1 && now <= Math.min(50, 3.5 + 47 * r / 10_000.0), now + " at " + r);
					int nether = level.nether(dx * r, dz * r);
					int end = level.end(dx * r, dz * r);
					assertTrue(nether >= 35 && nether <= 44 && end >= 45 && end <= 50);
					last = now;
					highest = Math.max(highest, now);
					fell |= now <= highest - 10;
				}
				ways++;
				falling += fell ? 1 : 0;
			}
		}
		System.out.println("[levels] ways that get at least 10 levels easier on the first 20000 blocks: " + 100 * falling / ways + " %");
		assertTrue(falling > ways / 2 && falling < ways, falling + " of " + ways);
	}

	@Test
	void everyWorldHasAllArenasAtTheirLevel() {
		record Result(Map<RareBiome, Double> nearest, double start, boolean startOnLand, int filled) {
		}
		int cells = 24;
		List<Result> results = worlds(seed -> {
			World world = World.of(seed);
			Map<RareBiome, Double> nearest = new EnumMap<>(RareBiome.class);
			int filled = 0;
			for (int x = -cells; x <= cells; x++) {
				for (int z = -cells; z <= cells; z++) {
					RareBiomeMap.Site site = world.site(x, z);
					if (site.biome() == null) {
						continue;
					}
					filled++;
					String name = site + " in world " + seed;
					assertEquals(site.biome().bossLevel(), world.biomes.level.surface(site.x(), site.z()), RareBiomeMap.TOLERANCE, name);
					nearest.merge(site.biome(), Math.hypot(site.x(), site.z()), Math::min);
					assertSame(site.biome(), world.biomes.column(site.x(), site.z(), world::ocean).rare(world.ocean(site.x(), site.z()), false), name);
					for (int[] side : new int[][] {{1, 0}, {0, 1}, {1, 1}, {1, -1}}) {
						RareBiomeMap.Site other = world.site(x + side[0], z + side[1]);
						assertTrue(other.biome() == null || Math.abs(other.biome().bossLevel() - site.biome().bossLevel()) <= RareBiomeMap.NEIGHBOURS, name + " beside " + other);
					}
				}
			}
			RareBiomeMap.Site start = world.biomes.rare.start(world::ocean);
			assertSame(RareBiome.MIST_MARSH, world.site(RareBiomeMap.cell(start.x()), RareBiomeMap.cell(start.z())).biome());
			assertEquals(RareBiome.values().length, nearest.size(), "world " + seed + " has only " + nearest.keySet());
			return new Result(nearest, Math.hypot(start.x(), start.z()), !world.ocean(start.x(), start.z()), filled);
		});
		System.out.printf("[levels] %-18s %5s %7s %7s %7s%n", "nearest arena of", "level", "median", "90 %", "max");
		int[] plan = {2100, 900, 1100, 9600, 8500, 4200, 7300, 3100, 5300, 6300, 10_100};
		List<String> far = new ArrayList<>();
		for (RareBiome biome : RareBiome.values()) {
			double[] all = results.stream().mapToDouble(r -> r.nearest.get(biome)).sorted().toArray();
			System.out.printf("[levels] %-18s %5d %7.0f %7.0f %7.0f   plan %d%n", biome.id(), biome.bossLevel(), all[WORLDS / 2], all[WORLDS * 9 / 10], all[WORLDS - 1], plan[biome.ordinal()]);
			if (Math.abs(all[WORLDS / 2] - plan[biome.ordinal()]) > 600 + 0.15 * plan[biome.ordinal()]) {
				far.add(biome.id() + " " + all[WORLDS / 2]);
			}
		}
		System.out.println("[levels] first marsh at most " + results.stream().mapToDouble(Result::start).max().orElseThrow() + " blocks away, on land in "
				+ results.stream().filter(Result::startOnLand).count() + " worlds; cells with an arena: "
				+ results.stream().mapToInt(Result::filled).sum() / results.size() * 100 / ((2 * cells + 1) * (2 * cells + 1)) + " %");
		assertTrue(far.isEmpty(), "far from the plan: " + far);
	}

	/** Whatever the level and the climate, there is a biome for it, and it is one of the right version. */
	@Test
	void normalBiomesHaveAVersionForEveryLevel() {
		for (BiomeLevels.Entry found : table.all()) {
			for (int level = 1; level <= 50; level++) {
				for (long patch = 0; patch < 40; patch++) {
					BiomeLevels.Entry chosen = table.choose(found, level, level + patch % 3 - 1, patch);
					assertTrue(chosen.fits(level) && chosen.climate().equals(found.climate()), found.id() + " at " + level + " becomes " + chosen);
					assertTrue(chosen == found || chosen.fill(), chosen.id());
					if (found.isNormal() && found.climate().equals("sea")) {
						assertTrue(chosen.inZone(found.zone()), "the water keeps its temperature");
					}
				}
			}
		}
		BiomeLevels.Entry plains = table.entry("minecraft:plains");
		assertSame(plains, table.choose(plains, 3, 3, 1));
		assertNull(table.entry("minecraft:river"));
	}

	/** A biome that is added as data later takes about half of the places that fit, most of them for the one that ends first, and nothing else. */
	@Test
	void newBiomesNeedOnlyAnEntry() throws IOException {
		String file = """
				{"crystalbound:one": {"climate": "cold", "levels": [9, 14]}, "crystalbound:two": {"climate": "cold", "levels": [12, 17]}}""";
		BiomeLevels more = BiomeLevels.parse(List.of(JsonParser.parseString(file), levels("minecraft")));
		int[] counts = new int[4];
		for (long i = 0; i < 10_000; i++) {
			long patch = WorldLevel.mix(i, 5);
			BiomeLevels.Entry taiga = more.entry("minecraft:taiga");
			assertTrue(more.choose(taiga, 8, 8, patch).isNormal());
			assertTrue(more.choose(more.entry("minecraft:plains"), 13, 13, patch).isNormal());
			assertNotEquals("crystalbound:two", more.choose(taiga, 10, 10, patch).id());
			String id = more.choose(taiga, 13, 13, patch).id();
			counts[id.endsWith("one") ? 0 : id.endsWith("two") ? 1 : id.equals("minecraft:taiga") ? 2 : 3]++;
		}
		assertEquals(4375, counts[0], 200);
		assertEquals(625, counts[1], 120);
		assertEquals(5000, counts[2], 200);
	}

	/** The real map: every biome fits the level of its place, rivers and coasts are where Minecraft puts them. */
	@Test
	void biomesFitTheLevelOfTheirPlace() {
		Map<String, Integer> all = new java.util.TreeMap<>();
		worlds(seed -> {
			Map<String, Integer> seen = new java.util.HashMap<>();
			World world = World.of(seed);
			for (int i = 0; i < 2000; i++) {
				int range = i % 4 == 0 ? 1500 : 14_000;
				int x = (int) ((WorldLevel.unit(WorldLevel.mix(seed, i, 8)) * 2 - 1) * range);
				int z = (int) ((WorldLevel.unit(WorldLevel.mix(seed, i, 9)) * 2 - 1) * range);
				String id = world.biome(x, z);
				BiomeLevels.Entry entry = table.entry(id);
				int level = world.biomes.level.surface(x, z);
				if (entry != null) {
					assertTrue(entry.fits(level), id + " at level " + level);
				} else if (entry == null && !id.startsWith("crystalbound:")) {
					assertEquals(id, world.normal(x, 300, z).unwrapKey().orElseThrow().identifier().toString());
				}
				seen.merge(id, 1, Integer::sum);
			}
			return seen;
		}).forEach(seen -> seen.forEach((id, n) -> all.merge(id, n, Integer::sum)));
		System.out.println("[levels] places in biomes of 200000: " + all);
		for (String id : List.of("minecraft:river", "minecraft:beach", "minecraft:plains", "minecraft:pale_garden", "minecraft:badlands", "minecraft:jagged_peaks", "minecraft:deep_ocean")) {
			assertTrue(all.containsKey(id), id);
		}
	}

	/** MAPS=folder draws two worlds as pictures, see MapPicture. */
	@Test
	@org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable(named = "MAPS", matches = ".+")
	void drawMaps() throws IOException {
		for (long seed : new long[] {1, 2026}) {
			MapPicture.draw(World.of(seed), seed, Path.of(System.getenv("MAPS")));
		}
	}
}
