package io.github.crystalbound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Attachments that are registered too late are dropped when a world is opened. */
class AttachmentListTest {
	private static final Path ROOT = Path.of("src/main/java/io/github/crystalbound");

	@Test
	void everyClassWithAttachmentsIsLoadedAtTheStart() throws IOException {
		List<String> found;
		try (var files = Files.walk(ROOT)) {
			found = files.filter(file -> file.toString().endsWith(".java") && !file.endsWith("ModAttachments.java")).filter(file -> Pattern.compile("AttachmentRegistry\\s*\\.create").matcher(read(file)).find())
					.map(file -> ROOT.relativize(file).toString().replace(java.io.File.separatorChar, '.').replaceAll("\\.java$", "")).sorted().toList();
		}
		String list = read(ROOT.resolve("ModAttachments.java")).replaceAll("(?s).*OTHERS = List.of\\((.*?)\\);.*", "$1");
		assertEquals(found, Pattern.compile("\"([^\"]+)\"").matcher(list).results().map(match -> match.group(1)).sorted().toList());
	}

	private static String read(Path file) {
		try {
			return Files.readString(file);
		} catch (IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}
}
