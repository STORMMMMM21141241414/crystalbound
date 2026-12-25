package io.github.crystalbound.worldgen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import io.github.crystalbound.core.WorldLevel;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Which biomes belong to which climate and level, read from {@code data/<namespace>/biome_level/*.json}. A new biome needs nothing but
 * its own file in {@code worldgen/biome} and one entry here:
 *
 * <pre>{@code
 * {
 *   "crystalbound:moonsnow_fields": {"climate": "cold", "levels": [9, 14]},
 *   "crystalbound:rootlight_caverns": {"climate": "cave", "levels": [17, 22]}
 * }
 * }</pre>
 *
 * <ul>
 * <li>{@code climate}: {@code temperate}, {@code cold}, {@code warm}, {@code wet}, {@code mountain}, {@code sea} or {@code cave}. The biome
 * appears only where Minecraft's own noise has chosen a biome of the same climate, so the shape of the ground always fits.
 * <li>{@code levels}: lowest and highest level of the place, both included. A cave has the level of the surface plus 5.
 * <li>{@code zone}, optional: a finer climate such as {@code frozen}. When a biome has to be replaced, one of the same zone is preferred.
 * <li>{@code fill}, optional: false for biomes that may stay where Minecraft puts them, but never replace another one.
 * </ul>
 *
 * Biomes of the namespace {@code minecraft} are the normal ones: they stay where they are as long as they fit the level, otherwise another
 * normal one replaces them. All others are new ones: they get every second patch of about 500 blocks in which one of them fits, and share
 * those, with better chances for the one whose levels end first. Biomes without an entry (rivers, beaches, shores, mushroom fields, deep dark) are never replaced. The biomes with an arena
 * are not listed here, see {@link RareBiome#bossLevel}. A world keeps the entries it was opened with, so /reload changes nothing in it.
 */
public final class BiomeLevels {
	private static volatile BiomeLevels current = new BiomeLevels(List.of());

	private final Map<String, Entry> entries = new HashMap<>();
	private final Map<String, List<Entry>> normal = new HashMap<>();
	private final Map<String, List<Entry>> added = new HashMap<>();

	public record Entry(String id, String climate, int min, int max, String zone, boolean fill) {
		public boolean isNormal() {
			return id.startsWith("minecraft:");
		}

		public boolean fits(double level) {
			return level >= min - 0.5 && level < max + 0.5;
		}

		/** Zones are words like warm and frozen. A new biome with some of them replaces only biomes in one of them. */
		public boolean inZone(String other) {
			return List.of(zone.split(" ")).contains(other);
		}

		static Entry parse(String id, JsonObject json) {
			var levels = json.getAsJsonArray("levels");
			Entry entry = new Entry(id, json.get("climate").getAsString(), levels.get(0).getAsInt(), levels.get(1).getAsInt(),
					json.has("zone") ? json.get("zone").getAsString() : "", !json.has("fill") || json.get("fill").getAsBoolean());
			if (entry.min < 1 || entry.max > WorldLevel.MAX || entry.min > entry.max) {
				throw new IllegalArgumentException("Wrong levels of " + id);
			}
			return entry;
		}
	}

	private BiomeLevels(Collection<Entry> all) {
		for (Entry entry : all) {
			entries.put(entry.id, entry);
			if (entry.fill || !entry.isNormal()) {
				(entry.isNormal() ? normal : added).computeIfAbsent(entry.climate, c -> new ArrayList<>()).add(entry);
			}
		}
	}

	public static BiomeLevels parse(Collection<JsonElement> files) {
		Map<String, Entry> all = new java.util.TreeMap<>();
		files.forEach(json -> json.getAsJsonObject().entrySet().forEach(e -> all.put(e.getKey(), Entry.parse(e.getKey(), e.getValue().getAsJsonObject()))));
		return new BiomeLevels(all.values());
	}

	public static void load(Collection<JsonElement> files) {
		current = parse(files);
	}

	public static BiomeLevels current() {
		return current;
	}

	public Collection<Entry> all() {
		return entries.values();
	}

	/** Null for biomes that are never replaced. */
	public Entry entry(String id) {
		return entries.get(id);
	}

	/**
	 * @param found what Minecraft has chosen
	 * @param level level of the place
	 * @param soft the level with a small wave on it, so that borders are not smooth lines. It decides only between biomes that fit anyway
	 * @param patch random number of the patch
	 */
	public Entry choose(Entry found, int level, double soft, long patch) {
		if ((patch & 1) == 0) {
			Entry best = best(added.getOrDefault(found.climate, List.of()), found, level, level, patch);
			if (best != null) {
				return best;
			}
		}
		if (found.fits(level) && found.fits(soft)) {
			return found;
		}
		Entry best = best(normal.getOrDefault(found.climate, List.of()), found, level, soft, patch);
		return best == null || found.fits(level) && !best.fits(soft) ? found : best;
	}

	private static Entry best(List<Entry> of, Entry found, int level, double soft, long patch) {
		Entry best = null;
		double highest = -1;
		// Of the new ones the one that ends first has better chances, because it finds no place later on.
		int first = of.stream().filter(e -> !e.isNormal() && e.fits(level) && (e.zone.isEmpty() || e.inZone(found.zone))).mapToInt(Entry::max).min().orElse(0);
		for (Entry entry : of) {
			if (entry.fits(level) && (entry.isNormal() || entry.zone.isEmpty() || entry.inZone(found.zone))) {
				double score = WorldLevel.unit(WorldLevel.mix(patch, entry.id.hashCode()));
				score += (entry.fits(soft) ? 4 : 0) + (!entry.zone.isEmpty() && entry.inZone(found.zone) ? 2 : 0) + (entry.max == first ? 0.5 : 0);
				if (score > highest) {
					highest = score;
					best = entry;
				}
			}
		}
		return best;
	}
}
