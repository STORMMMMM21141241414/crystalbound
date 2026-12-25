package io.github.crystalbound.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.List;

/**
 * {@code secondary} is the item id of the material this species shares with others. One with a {@code shield} blocks light hits from the front.
 * Those of the new biomes have a {@code realm} and leave a {@code part} of their own, for all others both are null. A {@code fierce} one attacks players on its own, all others only fight back.
 */
public record PalSpecies(String id, Element element, Role role, double health, double attack, double speed, String secondary, List<String> abilities, boolean shield,
		String realm, String part, boolean fierce) {
	public static PalSpecies parse(String id, JsonObject json) {
		return new PalSpecies(id, Element.parse(json.get("element").getAsString()), Role.parse(json.get("role").getAsString()),
				json.get("health").getAsDouble(), json.get("attack").getAsDouble(), json.get("speed").getAsDouble(), json.get("secondary").getAsString(),
				json.getAsJsonArray("abilities").asList().stream().map(JsonElement::getAsString).toList(),
				json.has("shield") && json.get("shield").getAsBoolean(),
				json.has("realm") ? json.get("realm").getAsString() : null, json.has("part") ? json.get("part").getAsString() : null,
				json.has("fierce") && json.get("fierce").getAsBoolean());
	}

	public boolean alpha() {
		return role == Role.ALPHA;
	}
}
