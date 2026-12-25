package io.github.crystalbound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/** A mixin that is missing in its list does nothing, and nobody says so. */
class MixinListTest {
	@Test
	void everyMixinIsListed() throws IOException {
		assertEquals(List.of(), missing(Path.of("src/main/java/io/github/crystalbound/mixin"), Path.of("src/main/resources/crystalbound.mixins.json")));
		assertEquals(List.of(), missing(Path.of("src/client/java/io/github/crystalbound/client/mixin"), Path.of("src/client/resources/crystalbound.client.mixins.json")));
		assertEquals(List.of(), missing(Path.of("src/client/java/io/github/crystalbound/client/map/mixin"), Path.of("src/client/resources/crystalbound.diorama.mixins.json")));
	}

	private static List<String> missing(Path folder, Path list) throws IOException {
		String listed = Files.readString(list);
		try (Stream<Path> files = Files.list(folder)) {
			return files.map(file -> file.getFileName().toString()).filter(name -> name.endsWith(".java")).map(name -> name.replace(".java", "")).filter(name -> !listed.contains("\"" + name + "\"")).sorted().toList();
		}
	}
}
