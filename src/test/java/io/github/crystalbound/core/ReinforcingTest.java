package io.github.crystalbound.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class ReinforcingTest {
	@Test
	void numbersOfThePlan() {
		assertEquals(65, IntStream.rangeClosed(1, Reinforcing.MAX).map(Reinforcing::essences).sum());
		assertEquals(5, IntStream.rangeClosed(1, Reinforcing.MAX).map(Reinforcing::parts).sum());
		assertEquals(50, Reinforcing.level(Reinforcing.MAX));
		assertEquals(1.4, Reinforcing.damage(Reinforcing.MAX), 1e-9);
		assertEquals(1.3, Reinforcing.armor(Reinforcing.MAX), 1e-9);
		assertEquals(0.7, Reinforcing.posture(Reinforcing.MAX), 1e-9);
	}
}
