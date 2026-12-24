package io.github.crystalbound.tier;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The good slot of a chest keeps to the table of the danger levels. */
class ChestLootTest {
	private static final int ROLLS = 20000;

	@BeforeAll
	static void start() {
		SharedConstants.tryDetectVersion();
		Bootstrap.bootStrap();
	}

	@ParameterizedTest
	@CsvSource({"1,88,12,0,0", "10,88,12,0,0", "11,65,30,5,0", "25,65,30,5,0", "26,40,42,17,1", "40,40,42,17,1", "41,20,45,32,3", "50,20,45,32,3"})
	void rollsLikeTheTable(int danger, double common, double rare, double epic, double legendary) {
		double[] wanted = {common, rare, epic, legendary};
		int[] count = new int[4];
		RandomSource random = RandomSource.create(danger);
		for (int i = 0; i < ROLLS; i++) {
			count[ChestLoot.tier(danger, 0, random).ordinal()]++;
		}
		for (int tier = 0; tier < 4; tier++) {
			assertEquals(wanted[tier], count[tier] * 100.0 / ROLLS, wanted[tier] == 0 ? 0 : 1.5, Tier.values()[tier] + " at danger " + danger);
		}
	}

	@Test
	void luckOnlyHelpsRareThings() {
		for (ChestLoot.Danger danger : ChestLoot.Danger.values()) {
			for (double luck : new double[] {0.2, 1, 9}) {
				assertTrue(danger.chance(Tier.RARE, luck) > danger.chance(Tier.RARE, 0));
				assertEquals(danger.chance(Tier.EPIC, 0), danger.chance(Tier.EPIC, luck));
				assertEquals(danger.chance(Tier.LEGENDARY, 0), danger.chance(Tier.LEGENDARY, luck));
				assertTrue(danger.chance(Tier.COMMON, luck) >= 0);
				double sum = 0;
				for (Tier tier : Tier.values()) {
					sum += danger.chance(tier, luck);
				}
				assertEquals(100, sum, 1e-6);
			}
		}
	}
}
