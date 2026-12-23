package io.github.crystalbound.boss;

import static org.junit.jupiter.api.Assertions.*;

import java.util.EnumSet;
import org.junit.jupiter.api.Test;

class AttackChoiceTest {
	@Test
	void thereIsAlwaysAnotherAttackOfTheSameDragon() {
		for (DragonKind kind : DragonKind.values()) {
			for (DragonMove last : DragonMove.values()) {
				for (double distance = 0; distance < 90; distance += 0.5) {
					for (double roll = 0; roll <= 1; roll += 0.05) {
						for (boolean behind : new boolean[] {false, true}) {
							DragonMove move = AttackChoice.choose(kind, distance, behind, last, roll);
							assertNotEquals(last, move);
							assertTrue(move.belongsTo(kind), move + " of " + kind);
						}
					}
				}
			}
		}
	}

	@Test
	void bossesOfTheStoryNeverRepeatThemselves() {
		for (var attacks : java.util.List.of(MorrowickFight.ATTACKS, CalligraveFight.ATTACKS, CervaneFight.ATTACKS, HorolithFight.ATTACKS)) {
			for (var last : attacks) {
				for (double distance = 0; distance < 90; distance += 0.5) {
					for (double roll = 0; roll <= 1; roll += 0.1) {
						assertNotEquals(last.move(), AttackChoice.choose(attacks, distance, false, last.move(), roll), "at " + distance);
						assertNotEquals(last.move(), AttackChoice.choose(attacks, distance, true, last.move(), roll), "behind at " + distance);
					}
				}
			}
		}
	}

	@Test
	void everyAttackIsUsed() {
		for (DragonKind kind : DragonKind.values()) {
			EnumSet<DragonMove> used = EnumSet.noneOf(DragonMove.class);
			for (double distance = 0; distance < 40; distance++) {
				for (double roll = 0; roll < 1; roll += 0.02) {
					used.add(AttackChoice.choose(kind, distance, false, DragonMove.IDLE, roll));
				}
			}
			assertEquals(6, used.size(), kind + ": " + used);
		}
	}

	@Test
	void somebodyBehindMeetsTheTail() {
		assertEquals(DragonMove.TAIL_WHIP, AttackChoice.choose(DragonKind.SOLARETH, 6, true, DragonMove.BITE, 0.9));
		assertEquals(DragonMove.TAIL_SWEEP, AttackChoice.choose(DragonKind.NOCTYRR, 6, true, DragonMove.CLAWS, 0.1));
	}

	@Test
	void damageDependsOnPlayersAndStagger() {
		assertEquals(1, AttackChoice.damageFactor(false, 1), 1e-6);
		assertEquals(1.5, AttackChoice.damageFactor(true, 1), 1e-6);
		assertEquals(0.5, AttackChoice.damageFactor(false, 3), 1e-6);
	}

	@Test
	void bigAttacksComeAtHalfAndAtAQuarter() {
		assertEquals(0, AttackChoice.signaturesDue(0.51F));
		assertEquals(1, AttackChoice.signaturesDue(0.5F));
		assertEquals(2, AttackChoice.signaturesDue(0.25F));
	}

	@Test
	void anEnragedDragonRestsLess() {
		assertTrue(AttackChoice.pause(true, 1) < AttackChoice.pause(false, 0));
	}

	@Test
	void onlyTheTailIsUsedBackwards() {
		for (DragonKind kind : DragonKind.values()) {
			for (DragonMove last : DragonMove.values()) {
				for (double distance = 0; distance < 40; distance += 0.5) {
					for (double roll = 0; roll < 1 && AttackChoice.reachesBehind(kind, distance, last); roll += 0.1) {
						DragonMove move = AttackChoice.choose(kind, distance, true, last, roll);
						assertTrue(move == DragonMove.TAIL_WHIP || move == DragonMove.TAIL_SWEEP, move + " at " + distance);
					}
				}
			}
			assertTrue(AttackChoice.reachesBehind(kind, 5, null));
			assertFalse(AttackChoice.reachesBehind(kind, 12, null));
		}
	}

	@Test
	void thereIsAnAttackForEveryDistance() {
		for (DragonKind kind : DragonKind.values()) {
			for (DragonMove last : DragonMove.values()) {
				for (double distance = 0; distance < 300; distance += 0.5) {
					assertNotNull(AttackChoice.choose(kind, distance, false, last, 0.5));
					assertNotNull(AttackChoice.choose(kind, distance, true, last, 0.5));
				}
			}
		}
	}

	@Test
	void gulgrathAlwaysHasTwoAttacks() {
		for (var attacks : java.util.List.of(GulgrathFight.CALM, GulgrathFight.ANGRY)) {
			for (double distance = 0; distance < 300; distance += 0.5) {
				double d = distance;
				assertTrue(attacks.stream().filter(a -> d >= a.min() && d <= a.max()).count() >= 2, "at " + d);
				for (GulgrathMove last : GulgrathMove.values()) {
					assertNotEquals(last, AttackChoice.choose(attacks, d, false, last, 0.5));
					assertNotEquals(last, AttackChoice.choose(attacks, d, true, last, 0.5));
				}
			}
		}
	}

	@Test
	void numbersFollowTheLevel() {
		assertEquals(1000, BossKind.SOLARETH.health());
		assertEquals(1000, BossKind.NOCTYRR.experience());
		assertEquals(235, BossKind.GULGRATH.health());
	}

	@Test
	void beastsAlwaysHaveTwoAttacks() {
		for (var attacks : java.util.List.of(VespergongFight.ATTACKS, CindrakFight.ATTACKS, MyceliaFight.ATTACKS, PrismaraFight.ATTACKS, OssuronFight.ATTACKS,
				KarkathelFight.CALM, KarkathelFight.ANGRY, HrimgardFight.ATTACKS, NihilexFight.CALM, NihilexFight.ANGRY)) {
			for (double distance = 0; distance < 300; distance += 0.5) {
				double d = distance;
				assertTrue(attacks.stream().filter(a -> d >= a.min() && d <= a.max()).count() >= 2, attacks.getFirst().move().getClass() + " at " + d);
				for (var attack : attacks) {
					assertNotEquals(attack.move(), AttackChoice.choose(attacks, d, false, attack.move(), 0.5));
					assertNotEquals(attack.move(), AttackChoice.choose(attacks, d, true, attack.move(), 0.5));
				}
			}
		}
	}
}
