package io.github.crystalbound.boss;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class EffectMathTest {
	private static final double HALF = 0.3;

	@Test
	void yawPointsTheSameWayAsInTheGame() {
		assertEquals(1, EffectMath.directionZ(0), 1e-9);
		assertEquals(-1, EffectMath.directionX(90), 1e-9);
	}

	@Test
	void circleEndsAtItsEdge() {
		assertTrue(EffectMath.circle(3, 0, 0, HALF, 3));
		assertFalse(EffectMath.circle(3.4, 0, 0, HALF, 3));
		assertFalse(EffectMath.circle(0, 20, 0, HALF, 3));
	}

	@Test
	void donutIsSafeInTheMiddleAndOutside() {
		assertFalse(EffectMath.donut(5, 0, 0, 8, 16));
		assertTrue(EffectMath.donut(0, 0, 12, 8, 16));
		assertFalse(EffectMath.donut(0, 0, 17, 8, 16));
	}

	@Test
	void lineFollowsItsYaw() {
		assertTrue(EffectMath.line(-20, 0, 1, HALF, 90, 30, 4));
		assertFalse(EffectMath.line(20, 0, 0, HALF, 90, 30, 4));
		assertFalse(EffectMath.line(-20, 0, 3, HALF, 90, 30, 4));
		assertFalse(EffectMath.line(-31, 0, 0, HALF, 90, 30, 4));
	}

	@Test
	void stormFillsTheArenaAndGrows() {
		int early = 0;
		int[] quarters = new int[4];
		for (int n = 0; n < EffectMath.TEMPEST_BOLTS; n++) {
			int tick = EffectMath.tempestTick(n, 172);
			double x = EffectMath.tempestX(7, n, 44);
			double z = EffectMath.tempestZ(7, n, 44);
			assertTrue(tick >= EffectMath.TEMPEST_WARNING && tick <= 172);
			assertTrue(Math.hypot(x, z) >= 10 && Math.hypot(x, z) <= 44.001);
			early += tick < 93 ? 1 : 0;
			quarters[(x > 0 ? 1 : 0) + (z > 0 ? 2 : 0)]++;
		}
		assertTrue(early > 60 && early < 130, "bolts in the first half: " + early);
		for (int count : quarters) {
			assertTrue(count > 45, "bolts in a quarter: " + count);
		}
	}

	@Test
	void waveCanBeJumpedOver() {
		assertTrue(EffectMath.wave(10, 0, 0, HALF, 10, 0));
		assertFalse(EffectMath.wave(10, 0.8, 0, HALF, 10, 0.8));
		assertTrue(EffectMath.wave(10, -2, 0, HALF, 10, 0), "standing in a crater");
		assertFalse(EffectMath.wave(10, -1.2, 0, HALF, 10, 0.8), "jumping in a crater");
		assertFalse(EffectMath.wave(7, 0, 0, HALF, 10, 0));
		assertFalse(EffectMath.wave(13, 0, 0, HALF, 10, 0));
	}

	@Test
	void breathSparesWhoeverStandsUnderTheChin() {
		assertFalse(EffectMath.breath(0, 0, 6, HALF, 0, 0, 26));
		assertTrue(EffectMath.breath(0, 0, 20, HALF, 0, 0, 26));
		assertFalse(EffectMath.breath(0, 0, 20, HALF, 0, 0, 5), "behind a pillar");
		assertFalse(EffectMath.breath(0, 0, 20, HALF, 40, 0, 26));
	}

	@Test
	void breathStartsAtTheMouthOfTheModel() {
		// Measured on the animated model: forward, then sideways.
		assertEquals(8.7, EffectMath.mouthZ(0, 0), 0.05);
		assertEquals(7.11, EffectMath.mouthZ(-57.4, 0), 0.1);
		assertEquals(3.9, EffectMath.mouthX(-57.4, 0), 0.1);
		assertEquals(-3.9, EffectMath.mouthX(57.4, 0), 0.1);
	}

	@Test
	void distanceToAFlightPath() {
		assertEquals(2, EffectMath.toSegment(5, 2, 0, 0, 0, 0, 10, 0, 0), 1e-9);
		assertEquals(5, EffectMath.toSegment(15, 0, 0, 0, 0, 0, 10, 0, 0), 1e-9);
		assertEquals(3, EffectMath.toSegment(3, 0, 0, 0, 0, 0, 0, 0, 0), 1e-9);
	}
}
