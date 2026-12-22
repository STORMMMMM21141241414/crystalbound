package io.github.crystalbound.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public record PalSpecies(String id, Element element, double health, double attack, double speed, double catchRate,
		String favoriteFood, List<String> abilities, Map<String, Integer> work) {
	public static PalSpecies parse(String id, JsonObject json) {
		Map<String, Integer> work = new LinkedHashMap<>();
		if (json.has("work")) {
			json.getAsJsonObject("work").entrySet().forEach(e -> work.put(e.getKey(), e.getValue().getAsInt()));
		}
		return new PalSpecies(id, Element.parse(json.get("element").getAsString()), json.get("health").getAsDouble(),
				json.get("attack").getAsDouble(), json.get("speed").getAsDouble(), json.get("catch_rate").getAsDouble(),
				json.get("favorite_food").getAsString(),
				json.getAsJsonArray("abilities").asList().stream().map(JsonElement::getAsString).toList(),
				Map.copyOf(work));
	}
}
