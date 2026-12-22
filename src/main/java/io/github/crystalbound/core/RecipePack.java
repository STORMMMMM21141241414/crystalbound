package io.github.crystalbound.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * A bundle of recipe ids; {@code *} matches any text and an optional {@code @type}
 * limits an entry to one recipe type, as in {@code minecraft:*@smelting}. A fallback pack only claims recipes
 * that no other pack lists. Recipes in no pack at all stay free.
 */
public record RecipePack(String id, String icon, int level, int cost, boolean fallback, List<Pattern> recipes) {
	public static RecipePack parse(String id, JsonObject json) {
		List<Pattern> patterns = new ArrayList<>();
		JsonArray array = json.getAsJsonArray("recipes");
		array.forEach(e -> patterns.add(glob(e.getAsString())));
		return new RecipePack(id, json.get("icon").getAsString(), json.get("level").getAsInt(), json.get("cost").getAsInt(),
				json.has("fallback") && json.get("fallback").getAsBoolean(), List.copyOf(patterns));
	}

	private static Pattern glob(String text) {
		return Pattern.compile(Pattern.quote(text).replace("*", "\\E.*\\Q"));
	}

	public boolean matches(String recipeId, String type) {
		return recipes.stream().anyMatch(p -> p.matcher(p.pattern().contains("@") ? recipeId + "@" + type : recipeId).matches());
	}

	public static Optional<RecipePack> find(Collection<RecipePack> packs, String recipeId, String type) {
		RecipePack fallback = null;
		for (RecipePack pack : packs) {
			if (pack.matches(recipeId, type)) {
				if (!pack.fallback()) {
					return Optional.of(pack);
				}
				fallback = pack;
			}
		}
		return Optional.ofNullable(fallback);
	}
}
