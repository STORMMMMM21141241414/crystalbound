package io.github.crystalbound.nether;

import io.github.crystalbound.Crystalbound;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;

/**
 * Incendium is a download of its own. If it is there, only its biomes are used: nothing of its name is built, and none of its functions
 * run, because its monsters and weapons come from those. Without it the biomes of Minecraft take the place of its biomes.
 */
public final class Incendium {
	public static final String NAMESPACE = "incendium";
	/** Whether a Nether has biomes of Incendium. */
	private static final Map<BiomeSource, Boolean> THERE = new WeakHashMap<>();

	private Incendium() {
	}

	/** Whether something of this name stays away. */
	public static boolean silenced(Identifier id) {
		return id != null && id.getNamespace().equals(NAMESPACE);
	}

	private static boolean owns(Holder<Biome> biome) {
		return biome.unwrapKey().filter(key -> silenced(key.identifier())).isPresent();
	}

	static synchronized boolean there(BiomeSource source) {
		return THERE.computeIfAbsent(source, s -> s.possibleBiomes().stream().anyMatch(Incendium::owns));
	}

	/** Its own biome, or the one that stands in for it while Incendium is missing. */
	static boolean allows(NetherKind kind, Holder<Biome> biome, BiomeSource source) {
		TagKey<Biome> wanted = TagKey.create(Registries.BIOME, Crystalbound.id("has_structure/nether_" + kind.id()));
		return biome.is(wanted) && owns(biome) == there(source);
	}
}
