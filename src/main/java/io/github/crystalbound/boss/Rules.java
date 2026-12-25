package io.github.crystalbound.boss;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The attacks whose answer is not to move away, but something only this boss asks for. */
final class Rules {
	private static final Set<BossMove> ALL = new HashSet<>(List.of(
			CindrakFight.Move.BOIL, CindrakFight.Move.SLAG, HrimgardFight.Move.SLIDE, HrimgardFight.Move.FROST, KarkathelFight.Move.BROADSIDE, KarkathelFight.Move.HIGHTIDE,
			MyceliaFight.Move.BED, MyceliaFight.Move.DREAM,
			PrismaraFight.Move.ROPE, PrismaraFight.Move.LIGHTNET, OssuronFight.Move.SHAKE, NihilexFight.Move.OPENEYE, NihilexFight.Move.CLOSEDEYE, VespergongFight.Move.ECHO,
			CalligraveFight.Move.WORD, CalligraveFight.Move.PAGE, CervaneFight.Move.RIDE, MournhildFight.Move.BURIED, MournhildFight.Move.BELL, TzakuruFight.Move.COMMAND, TzakuruFight.Move.SCALES,
			HorolithFight.Move.FROZEN, HorolithFight.Move.LONGHAND, SkaelorFight.Move.UPDRAFT, SkaelorFight.Move.BEADS, VipressaFight.Move.FIVE, VipressaFight.Move.COIL, LethewynFight.Move.SCREEN, LethewynFight.Move.PORTRAITS, VhoorFight.Move.LOUD, VhoorFight.Move.BREATH, OrrevaneFight.Move.ORBIT, OrrevaneFight.Move.COLLAPSE,
			GulgrathMove.SWALLOW, GulgrathMove.MUD, DragonMove.NOON, DragonMove.SURGE, DragonMove.HUNT,
			HeraldFight.Move.END, HeraldFight.Move.LAST, HeraldFight.Move.GUARD, VatmotherFight.Move.SPLIT, AchromaFight.Move.CHOIR, NadirraFight.Move.TURN, NadirraFight.Move.OVERTHROW));

	private Rules() {
	}

	static boolean has(BossMove move) {
		return ALL.contains(move);
	}
}
