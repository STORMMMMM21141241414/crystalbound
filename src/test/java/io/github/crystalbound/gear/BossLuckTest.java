package io.github.crystalbound.gear;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BossLuckTest {
	@Test
	void afterEnoughVictoriesItIsCertain() {
		BossLuck luck = BossLuck.NONE;
		for (int i = 0; i < 3; i++) {
			assertFalse(luck.crown(() -> 0.99));
			luck = luck.afterCrown(false);
		}
		assertTrue(luck.crown(() -> 0.99));
		assertFalse(luck.afterCrown(true).crown(() -> 0.99));
		for (int i = 0; i < 7; i++) {
			assertFalse(luck.relic("gulgrath", () -> 0.99));
			luck = luck.afterRelic("gulgrath", false);
		}
		assertTrue(luck.relic("gulgrath", () -> 0.99));
		assertFalse(luck.relic("noctyrr", () -> 0.99));
		assertFalse(luck.afterRelic("gulgrath", true).relic("gulgrath", () -> 0.99));
	}

	@Test
	void chances() {
		assertTrue(BossLuck.NONE.crown(() -> 0.39));
		assertFalse(BossLuck.NONE.crown(() -> 0.41));
		assertTrue(BossLuck.NONE.relic("noctyrr", () -> 0.14));
		assertFalse(BossLuck.NONE.relic("noctyrr", () -> 0.16));
		assertEquals(0, BossLuck.NONE.afterCrown(true).noCrown());
	}
}
