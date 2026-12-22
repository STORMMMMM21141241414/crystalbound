package io.github.crystalbound.worldgen;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Test;

/** Minecraft refuses to generate a world in which two biomes place the same two things in a different order. */
class FeatureOrderTest {
	@Test
	void allBiomesAgreeOnTheOrder() throws IOException {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
		Map<String, List<String>> biomes = new TreeMap<>();
		VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME).listElements().forEach(biome -> {
			List<String> order = new ArrayList<>();
			var steps = biome.value().getGenerationSettings().features();
			for (int step = 0; step < steps.size(); step++) {
				for (var feature : steps.get(step)) {
					order.add(step + " " + feature.unwrapKey().orElseThrow().identifier());
				}
			}
			biomes.put(biome.key().identifier().toString(), order);
		});
		try (var files = Files.list(Path.of("src/main/resources/data/crystalbound/worldgen/biome"))) {
			for (Path file : files.toList()) {
				List<String> order = new ArrayList<>();
				var steps = JsonParser.parseString(Files.readString(file)).getAsJsonObject().getAsJsonArray("features");
				for (int step = 0; step < steps.size(); step++) {
					for (JsonElement feature : steps.get(step).getAsJsonArray()) {
						order.add(step + " " + feature.getAsString());
					}
				}
				biomes.put(file.getFileName().toString(), order);
			}
		}
		Map<String, Map<String, String>> next = new HashMap<>();
		biomes.forEach((biome, order) -> {
			for (int i = 1; i < order.size(); i++) {
				next.computeIfAbsent(order.get(i - 1), k -> new TreeMap<>()).putIfAbsent(order.get(i), biome);
			}
		});
		Set<String> done = new LinkedHashSet<>();
		for (String feature : List.copyOf(next.keySet())) {
			walk(feature, next, new LinkedHashSet<>(), done);
		}
		assertTrue(done.size() > 200, "only " + done.size() + " features");
	}

	private static void walk(String feature, Map<String, Map<String, String>> next, LinkedHashSet<String> way, Set<String> done) {
		if (done.contains(feature)) {
			return;
		}
		assertTrue(way.add(feature), "a circle at " + feature + ": " + way);
		next.getOrDefault(feature, Map.of()).forEach((after, biome) -> walk(after, next, way, done));
		way.remove(feature);
		done.add(feature);
	}
}
