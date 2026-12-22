package io.github.crystalbound.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;

class QuestTest {
	@Test
	void aDayHasOneTaskOfEachKind() {
		for (int seed = 0; seed < 50; seed++) {
			List<Quest> quests = Quest.roll(1 + seed, new Random(seed));
			assertEquals(List.of(Quest.Kind.values()), quests.stream().map(Quest::kind).toList());
			assertTrue(Quest.MATERIALS.contains(quests.get(1).what()));
			assertTrue(!quests.get(0).what().equals("neutral") && !quests.get(0).what().isEmpty());
			assertEquals(quests, Quest.roll(1 + seed, new Random(seed)));
		}
	}

	@Test
	void progressStopsAtTheGoalAndAtTheReward() {
		Quest quest = new Quest(Quest.Kind.SLAY, "", 3, 0, false);
		assertFalse(quest.advance(2).ready());
		Quest full = quest.advance(9);
		assertEquals(3, full.have());
		assertTrue(full.ready());
		Quest done = full.finish();
		assertFalse(done.ready());
		assertEquals(done, done.advance(1));
	}
}
