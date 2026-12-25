package io.github.crystalbound;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;

/** Every attack of a story boss is in the notes about it. Compared as text, because the game itself does not run here. */
class BossNotesTest {
	private static final List<String> NO_ATTACKS = List.of("IDLE", "AWAKEN", "ROAR", "DEATH", "DAZED");

	@Test
	void everyAttackHasANote() throws Exception {
		String texts = Files.readString(Path.of("src/main/resources/assets/crystalbound/lang/en_us.json"));
		List<String> missing = new ArrayList<>();
		int seen = 0;
		for (String boss : List.of("Morrowick", "Calligrave", "Cervane", "Mournhild", "Tzakuru", "Horolith", "Skaelor", "Vipressa", "Rosmarrow", "Lethewyn", "Vhoor", "Orrevane")) {
			String code = Files.readString(Path.of("src/main/java/io/github/crystalbound/boss/" + boss + "Fight.java")).replaceAll("(?s)/\\*.*?\\*/", "");
			String moves = code.substring(code.indexOf("enum Move "));
			moves = moves.substring(moves.indexOf('{'), moves.indexOf("DAZED("));
			Matcher move = Pattern.compile("([A-Z_]+)\\(").matcher(moves);
			while (move.find()) {
				String key = "\"notes.crystalbound." + (boss + "." + move.group(1)).toLowerCase(java.util.Locale.ROOT);
				if (!NO_ATTACKS.contains(move.group(1))) {
					seen++;
					if (!texts.contains(key + "\"") || !texts.contains(key + ".text\"")) {
						missing.add(key);
					}
				}
			}
		}
		assertEquals(List.of(), missing);
		assertEquals(true, seen == 118, "found " + seen);
	}
}
