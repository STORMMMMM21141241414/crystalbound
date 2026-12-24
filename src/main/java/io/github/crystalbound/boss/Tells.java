package io.github.crystalbound.boss;

import java.util.HashMap;
import java.util.Map;

/** Which attack is announced in which way. Whoever is not named here shows it with the body. */
final class Tells {
	private static final Map<BossMove, Tell> ALL = new HashMap<>();

	static {
		put(Tell.MARK, DragonMove.NOVA, DragonMove.LANCE, DragonMove.CHARGE_START, GulgrathMove.SPIT,
				MorrowickFight.Move.EMBERS, MorrowickFight.Move.STEAL, CalligraveFight.Move.DIVE, CalligraveFight.Move.UNFOLD, CervaneFight.Move.STAMPEDE,
				MournhildFight.Move.FUNERAL, TzakuruFight.Move.JUDGE, HorolithFight.Move.COGS, HorolithFight.Move.TWELVE, SkaelorFight.Move.ASCEND,
				VipressaFight.Move.SPIT, VipressaFight.Move.NEST, LethewynFight.Move.REMEMBER, VhoorFight.Move.CRY, VhoorFight.Move.SILENCE,
				OrrevaneFight.Move.DIVE, OrrevaneFight.Move.ZENITH, SaintFight.Move.OVERLOAD, HeraldFight.Move.ANNOUNCE, HeraldFight.Move.DEVOUR,
				VespergongFight.Move.SCREECH, CindrakFight.Move.MELTDOWN, MyceliaFight.Move.BLOOM, OssuronFight.Move.HEART, KarkathelFight.Move.BUBBLES,
				HrimgardFight.Move.BLIZZARD, NihilexFight.Move.ECLIPSE);
		put(Tell.SOUND, DragonMove.BREATH, CalligraveFight.Move.COPIES, CalligraveFight.Move.GALE, CervaneFight.Move.HERD, CervaneFight.Move.RUN,
				MournhildFight.Move.COFFIN, TzakuruFight.Move.TIDE, HorolithFight.Move.CHIME, HorolithFight.Move.SKIP, SkaelorFight.Move.GALE, SkaelorFight.Move.BELL,
				VipressaFight.Move.SPRAY, LethewynFight.Move.WAVES, SaintFight.Move.PULL, SaintFight.Move.CALL, HeraldFight.Move.HORN, HeraldFight.Move.HERD,
				VespergongFight.Move.PULSE, VespergongFight.Move.SWOOP, MyceliaFight.Move.CHILDREN, PrismaraFight.Move.FAN, OssuronFight.Move.THROW,
				KarkathelFight.Move.JET, NihilexFight.Move.HANDS, NihilexFight.Move.SWAP, VespergongFight.Move.ECHO, VespergongFight.Move.SILENT, KarkathelFight.Move.HIGHTIDE, NihilexFight.Move.CLOSEDEYE,
				CervaneFight.Move.HUNT, MournhildFight.Move.BELL,
				HorolithFight.Move.FROZEN, VhoorFight.Move.LOUD);
		put(Tell.LIGHT, DragonMove.PILLARS, DragonMove.STORM, MorrowickFight.Move.SNUFF, CervaneFight.Move.WISPS, MournhildFight.Move.STONES,
				TzakuruFight.Move.BLAZE, TzakuruFight.Move.BOLTS, HorolithFight.Move.HANDS, LethewynFight.Move.FORGET, LethewynFight.Move.GAZE,
				OrrevaneFight.Move.WHEEL, OrrevaneFight.Move.LANCES, OrrevaneFight.Move.STARS, SaintFight.Move.SHARDS, SaintFight.Move.SHIELD,
				HeraldFight.Move.STARS, HeraldFight.Move.FORGET, HeraldFight.Move.HANG, CindrakFight.Move.RAIN, MyceliaFight.Move.SPORES, PrismaraFight.Move.MIRRORS, PrismaraFight.Move.LIGHTNET, NihilexFight.Move.OPENEYE, CindrakFight.Move.SLAG,
				CalligraveFight.Move.WORD, TzakuruFight.Move.COMMAND,
				LethewynFight.Move.SCREEN, LethewynFight.Move.PORTRAITS, SkaelorFight.Move.BEADS,
				DragonMove.NOON, DragonMove.BURNING_SKY, DragonMove.HUNT);
		put(Tell.ARENA, DragonMove.DIVE, DragonMove.LAND, CalligraveFight.Move.INK, CalligraveFight.Move.SCUTTLE, CervaneFight.Move.CHARGE, CervaneFight.Move.ANTLERS,
				MournhildFight.Move.GRAVES, MournhildFight.Move.RAISE, TzakuruFight.Move.ROOTS, TzakuruFight.Move.QUAKE, SkaelorFight.Move.STRIPS, SkaelorFight.Move.SUNDER,
				VipressaFight.Move.SHED, RosmarrowFight.Move.GARDEN, LethewynFight.Move.TIDE, LethewynFight.Move.GRASP, VhoorFight.Move.REACH, VhoorFight.Move.CAGE,
				VhoorFight.Move.VANISH, OrrevaneFight.Move.PULL, HeraldFight.Move.SILENT, HeraldFight.Move.HANDS, HeraldFight.Move.NIGHT, MyceliaFight.Move.ROOTS,
				PrismaraFight.Move.WEB, HrimgardFight.Move.SHARDS, NihilexFight.Move.GRAVITY, HrimgardFight.Move.SLIDE, MyceliaFight.Move.BED,
				CalligraveFight.Move.PAGE, MournhildFight.Move.BURIED, CervaneFight.Move.RIDE,
				HorolithFight.Move.LONGHAND, SkaelorFight.Move.UPDRAFT, VipressaFight.Move.COIL, VhoorFight.Move.BREATH, OrrevaneFight.Move.ORBIT, OrrevaneFight.Move.COLLAPSE,
				DragonMove.SURGE, GulgrathMove.MUD);
	}

	private Tells() {
	}

	private static void put(Tell tell, BossMove... moves) {
		for (BossMove move : moves) {
			ALL.put(move, tell);
		}
	}

	static Tell of(BossMove move) {
		return ALL.getOrDefault(move, Tell.BODY);
	}
}
