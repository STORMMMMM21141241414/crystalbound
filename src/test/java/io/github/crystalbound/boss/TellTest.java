package io.github.crystalbound.boss;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class TellTest {
	/** Marks on the ground are the exception. */
	@Test
	void atMostOneAttackInThreeIsMarked() {
		for (BossKind kind : BossKind.values()) {
			List<BossMove> attacks = kind.moves().stream().filter(move -> move.ordinal() > BossMove.DEATH && !move.helpless()).toList();
			long marked = attacks.stream().filter(move -> move.tell() == Tell.MARK).count();
			assertTrue(marked * 3 <= attacks.size(), kind + ": " + marked + " of " + attacks.size());
			assertTrue(kind != BossKind.ROSMARROW || marked == 0, "a pure duel");
		}
	}
}
