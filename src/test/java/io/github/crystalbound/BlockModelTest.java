package io.github.crystalbound;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** The game throws a block model away, and shows a grey block, when a picture of it is missing or belongs to an item. */
class BlockModelTest {
	private static final Path ASSETS = Path.of("src/main/resources/assets/crystalbound");

	private static List<Path> files(String folder) throws IOException {
		try (Stream<Path> all = Files.walk(ASSETS.resolve(folder))) {
			return all.filter(file -> file.toString().endsWith(".json")).toList();
		}
	}

	private static void models(JsonElement json, List<String> into) {
		if (json.isJsonArray()) {
			json.getAsJsonArray().forEach(part -> models(part, into));
		} else if (json.isJsonObject()) {
			json.getAsJsonObject().entrySet().forEach(entry -> {
				if (entry.getKey().equals("model") && entry.getValue().isJsonPrimitive()) {
					into.add(entry.getValue().getAsString());
				} else {
					models(entry.getValue(), into);
				}
			});
		}
	}

	@Test
	void blocksOnlyUsePicturesOfBlocks() throws IOException {
		List<String> wrong = new ArrayList<>();
		int seen = 0;
		for (Path state : files("blockstates")) {
			List<String> models = new ArrayList<>();
			models(JsonParser.parseString(Files.readString(state)), models);
			for (String model : models.stream().distinct().toList()) {
				String next = model;
				while (next != null && next.startsWith("crystalbound:")) {
					Path file = ASSETS.resolve("models/" + next.substring(13) + ".json");
					if (!Files.exists(file)) {
						wrong.add(state.getFileName() + ": no model " + next);
						break;
					}
					JsonObject json = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
					if (json.has("textures")) {
						for (var entry : json.getAsJsonObject("textures").entrySet()) {
							// Either the name or an object with the name as its sprite.
							String name = entry.getValue().isJsonObject() ? entry.getValue().getAsJsonObject().get("sprite").getAsString() : entry.getValue().getAsString();
							String path = name.substring(name.indexOf(':') + 1);
							if (name.startsWith("#")) {
								continue;
							}
							seen++;
							if (!path.startsWith("block/") || name.startsWith("crystalbound:") && !Files.exists(ASSETS.resolve("textures/" + path + ".png"))) {
								wrong.add(next + ": " + name);
							}
						}
					}
					next = json.has("parent") ? json.get("parent").getAsString() : null;
				}
			}
		}
		assertEquals(List.of(), wrong);
		assertTrue(seen > 50, "only " + seen + " pictures seen");
	}
}
