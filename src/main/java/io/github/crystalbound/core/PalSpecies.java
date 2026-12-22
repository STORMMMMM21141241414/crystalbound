package io.github.crystalbound.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.List;

/** {@code secondary} is the item id of the material this species shares with others. One with a {@code shield} blocks light hits from the front. */
public record PalSpecies(String id, Element element, Role role, double health, double attack, double speed, String secondary, List<String> abilities, boolean shield) {
	public static PalSpecies parse(String id, JsonObject json) {
		return new PalSpecies(id, Element.parse(json.get("element").getAsString()), Role.parse(json.get("role").getAsString()),
				json.get("health").getAsDouble(), json.get("attack").getAsDouble(), json.get("speed").getAsDouble(), json.get("secondary").getAsString(),
				json.getAsJsonArray("abilities").asList().stream().map(JsonElement::getAsString).toList(),
				json.has("shield") && json.get("shield").getAsBoolean());
	}

	public boolean alpha() {
		return role == Role.ALPHA;
	}
}
