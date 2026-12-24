package io.github.crystalbound.tier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.core.Reinforcing;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

class TierTest {
	private static final Path DATA = Path.of("src/main/resources/data/crystalbound/recipe");

	private static JsonObject read(Path file) {
		try {
			return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	private static List<JsonObject> recipes() throws IOException {
		try (Stream<Path> files = Files.walk(DATA)) {
			return files.filter(file -> file.toString().endsWith(".json")).map(TierTest::read).toList();
		}
	}

	private static List<JsonObject> gear(String kind) throws IOException {
		try (var in = TierTest.class.getResourceAsStream("/crystalbound_gear.json")) {
			JsonArray all = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray(kind);
			List<JsonObject> result = new ArrayList<>();
			all.forEach(e -> result.add(e.getAsJsonObject()));
			return result;
		}
	}

	/** The rule of the guide: work at the forge stays worth something when a Legendary piece drops. */
	@Test
	void freshLegendaryIsWeakerThanFinishedEpic() {
		for (int level = 1; level <= 55; level++) {
			double damage = CombatMath.weaponDamage(level);
			assertTrue(damage * (1 + Tier.LEGENDARY.bonus) < damage * (1 + Tier.EPIC.bonus) * Reinforcing.damage(Reinforcing.MAX), "damage at level " + level);
			double armor = CombatMath.armor(level);
			assertTrue(armor * (1 + Tier.LEGENDARY.bonus) < armor * (1 + Tier.EPIC.bonus) * Reinforcing.armor(Reinforcing.MAX), "armor at level " + level);
		}
	}

	@Test
	void everyTierIsStrongerThanTheLast() {
		assertEquals(List.of(0.0, 0.1, 0.2, 0.35), Stream.of(Tier.values()).map(t -> t.bonus).toList());
		assertEquals(List.of(1, 17, 31, 33), Stream.of(Tier.values()).map(t -> t.minLevel).toList());
	}

	@Test
	void tiersFollowTheLevel() throws IOException {
		int count = 0;
		for (String kind : List.of("weapons", "sets", "shields", "accessories")) {
			for (JsonObject piece : gear(kind)) {
				count++;
				String tier = piece.get("tier").getAsString();
				if (piece.has("boss") && !piece.get("boss").isJsonNull()) {
					assertTrue(!tier.equals("common"), piece.get("id") + " of a boss is Common");
				} else if (piece.has("level")) {
					int level = piece.get("level").getAsInt();
					assertEquals(level <= 16 ? "common" : level <= 30 ? "rare" : "epic", tier, piece.get("id").getAsString());
				}
			}
		}
		assertTrue(count > 100, "only " + count + " pieces");
	}

	private static String items(JsonObject recipe) {
		return recipe.get("ingredients").toString();
	}

	@Test
	void extraIngredients() throws IOException {
		int legendary = 0;
		for (JsonObject recipe : recipes()) {
			if (!recipe.get("type").getAsString().equals("crystalbound:gear")) {
				continue;
			}
			String items = items(recipe);
			switch (recipe.get("tier").getAsString()) {
				case "rare" -> assertTrue(items.contains("pristine"), items);
				case "epic" -> assertTrue(items.contains("pristine") && (items.contains("boss_cores") || items.contains("_core") || items.contains("heart") || recipe.has("boss")), items);
				case "legendary" -> {
					assertTrue(items.contains("crown_fragment") && items.contains("pristine"), items);
					legendary++;
				}
				default -> assertTrue(recipe.has("boss"), "Common gear is made at the crafting table: " + recipe);
			}
		}
		assertTrue(legendary > 20, "Legendary recipes: " + legendary);
	}

	/** Every monster keeps at least one part that is needed somewhere. */
	@Test
	void everyPristinePartIsNeeded() throws IOException {
		StringBuilder all = new StringBuilder();
		for (JsonObject recipe : recipes()) {
			all.append(recipe);
		}
		try (Stream<Path> tags = Files.walk(Path.of("src/main/resources/data/crystalbound/tags/item"))) {
			tags.filter(file -> file.toString().endsWith(".json")).forEach(file -> {
				if (all.indexOf("#crystalbound:" + file.getFileName().toString().replace(".json", "")) >= 0 || all.indexOf("#crystalbound:pristine/" + file.getFileName().toString().replace(".json", "")) >= 0) {
					all.append(read(file));
				}
			});
		}
		Set<String> unused = new TreeSet<>();
		try (Stream<Path> items = Files.list(Path.of("src/main/resources/assets/crystalbound/items"))) {
			items.map(file -> file.getFileName().toString().replace(".json", "")).filter(name -> name.startsWith("pristine_")).forEach(name -> {
				if (all.indexOf("\"crystalbound:" + name + "\"") < 0) {
					unused.add(name);
				}
			});
		}
		assertEquals(Set.of(), unused);
	}
}
