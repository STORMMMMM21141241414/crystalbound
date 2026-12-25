package io.github.crystalbound.worldgen;

import com.mojang.logging.LogUtils;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.city.City;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;

/** The registered biomes behind the names in {@link BiomeLevels} and {@link RareBiome}. Never changes, so all threads can use it. */
public final class BiomeHolders {
	public final BiomeLevels table;
	private final Map<RareBiome, Holder<Biome>> rare = new EnumMap<>(RareBiome.class);
	private final Map<City, Holder<Biome>> cities = new EnumMap<>(City.class);
	private final Map<BiomeLevels.Entry, Holder<Biome>> byEntry = new IdentityHashMap<>();
	private final Map<Holder<Biome>, Normal> normal = new HashMap<>();

	private record Normal(BiomeLevels.Entry entry, boolean ocean, boolean cave) {
	}

	/** Implemented by Minecraft's list of overworld biomes. */
	public interface Provider {
		/** Null for lists of other dimensions. */
		BiomeHolders crystalbound$holders(BiomeLevels table);
	}

	public BiomeHolders(HolderGetter<Biome> biomes, Stream<Holder<Biome>> normalBiomes, BiomeLevels table) {
		this.table = table;
		for (RareBiome biome : RareBiome.values()) {
			rare.put(biome, biomes.getOrThrow(biome.key));
		}
		for (City city : City.values()) {
			cities.put(city, biomes.getOrThrow(city.biome));
		}
		for (BiomeLevels.Entry entry : table.all()) {
			biomes.get(ResourceKey.create(Registries.BIOME, Identifier.parse(entry.id()))).ifPresentOrElse(h -> byEntry.put(entry, h),
					() -> LogUtils.getLogger().error("{}: unknown biome {} in biome_level", Crystalbound.MOD_ID, entry.id()));
		}
		normalBiomes.distinct().forEach(h -> {
			String id = h.unwrapKey().map(k -> k.identifier().toString()).orElse("");
			normal.put(h, new Normal(table.entry(id), isOcean(h), id.equals("minecraft:deep_dark") || table.entry(id) != null && table.entry(id).climate().equals("cave")));
		});
	}

	/** Everything that can appear besides Minecraft's own list. */
	public Stream<Holder<Biome>> added() {
		return Stream.of(rare.values().stream(), cities.values().stream(), byEntry.values().stream()).flatMap(s -> s);
	}

	/** The land of a city has the same colors and the same weather everywhere. */
	public Holder<Biome> city(City city) {
		return cities.get(city);
	}

	/** @param found what Minecraft has chosen for a cell of this column */
	public Holder<Biome> replace(Holder<Biome> found, WorldBiomes.Column column) {
		Normal info = normal.get(found);
		if (info == null) {
			return found;
		}
		RareBiome arena = column.rare(info.ocean, info.cave);
		if (arena != null) {
			return rare.get(arena);
		}
		return info.entry == null ? found : byEntry.getOrDefault(column.choose(info.entry), found);
	}

	public static boolean isOcean(Holder<Biome> biome) {
		return biome.unwrapKey().map(k -> k.identifier().getPath().endsWith("ocean")).orElse(false);
	}
}
