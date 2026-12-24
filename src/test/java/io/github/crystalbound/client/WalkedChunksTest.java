package io.github.crystalbound.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.crystalbound.client.map.WalkedChunks;
import io.github.crystalbound.client.map.WalkedChunks.Spot;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WalkedChunksTest {
	@Test
	void onlyTheChunkUnderThePlayer(@TempDir Path folder) {
		WalkedChunks walked = new WalkedChunks(folder.resolve("map"));
		assertEquals(List.of(new Spot(-3, 5)), walked.stand(-3, 5, 0));
		assertEquals(List.of(), walked.stand(-3, 5, 0));
		assertTrue(walked.has(-3, 5));
		assertFalse(walked.has(-2, 5));
		assertFalse(walked.has(5, -3));
	}

	@Test
	void aRadiusTakesTheNeighbours(@TempDir Path folder) {
		WalkedChunks walked = new WalkedChunks(folder);
		walked.stand(0, 0, 0);
		assertEquals(8, walked.stand(0, 0, 1).size());
		assertTrue(walked.has(-1, 1));
	}

	@Test
	void staysAfterARestart(@TempDir Path folder) throws IOException {
		new WalkedChunks(folder).stand(-3, 5, 1);
		// A write that was cut off.
		Files.write(folder.resolve(WalkedChunks.FILE), new byte[] {1, 2, 3}, StandardOpenOption.APPEND);
		WalkedChunks again = new WalkedChunks(folder);
		assertEquals(9, again.count());
		again.stand(100, -100, 0);
		WalkedChunks third = new WalkedChunks(folder);
		assertEquals(10, third.count());
		assertTrue(third.has(100, -100) && third.has(-4, 6));
	}

	@Test
	void worksWithoutAFolder() {
		assertEquals(1, new WalkedChunks(null).stand(1, 1, 0).size());
	}
}
