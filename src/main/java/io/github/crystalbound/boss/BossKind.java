package io.github.crystalbound.boss;

import io.github.crystalbound.core.Element;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.world.BossEvent.BossBarColor;

/** All bosses with the numbers that differ between them. Health, armor and rewards follow from the level. No blocks or items in here, so that tests can use it. */
public enum BossKind {
	SOLARETH(50, DragonMove.values(), 2.5F, BossBarColor.YELLOW, false),
	NOCTYRR(50, DragonMove.values(), 2.5F, BossBarColor.BLUE, true),
	GULGRATH(5, GulgrathMove.values(), 2.5F, BossBarColor.GREEN, false),
	VESPERGONG(10, VespergongFight.Move.values(), 2.5F, BossBarColor.YELLOW, false),
	CINDRAK(15, CindrakFight.Move.values(), 2.5F, BossBarColor.RED, false),
	MYCELIA(20, MyceliaFight.Move.values(), 2.5F, BossBarColor.PURPLE, false),
	PRISMARA(25, PrismaraFight.Move.values(), 2.5F, BossBarColor.PINK, false),
	OSSURON(30, OssuronFight.Move.values(), 2.5F, BossBarColor.WHITE, false),
	KARKATHEL(35, KarkathelFight.Move.values(), 2.5F, BossBarColor.BLUE, false),
	HRIMGARD(40, HrimgardFight.Move.values(), 2.5F, BossBarColor.WHITE, false),
	NIHILEX(45, NihilexFight.Move.values(), 2.5F, BossBarColor.PURPLE, true),
	// Those of the story, see StoryBoss. They wait in the temples.
	MORROWICK(6, MorrowickFight.Move.values(), 3.3F, BossBarColor.YELLOW, false),
	CALLIGRAVE(12, CalligraveFight.Move.values(), 3.3F, BossBarColor.WHITE, false),
	CERVANE(16, CervaneFight.Move.values(), 3.3F, BossBarColor.BLUE, false),
	MOURNHILD(22, MournhildFight.Move.values(), 3.3F, BossBarColor.GREEN, false),
	TZAKURU(26, TzakuruFight.Move.values(), 3.3F, BossBarColor.GREEN, false),
	SKAELOR(33, SkaelorFight.Move.values(), 3.3F, BossBarColor.WHITE, false),
	HOROLITH(29, HorolithFight.Move.values(), 3.3F, BossBarColor.YELLOW, false),
	VIPRESSA(36, VipressaFight.Move.values(), 3.3F, BossBarColor.GREEN, false),
	ROSMARROW(39, RosmarrowFight.Move.values(), 3.3F, BossBarColor.RED, false),
	LETHEWYN(42, LethewynFight.Move.values(), 3.3F, BossBarColor.BLUE, false),
	VHOOR(46, VhoorFight.Move.values(), 3.3F, BossBarColor.WHITE, false),
	ORREVANE(50, OrrevaneFight.Move.values(), 3.3F, BossBarColor.YELLOW, false),
	/** Guards the last temple. A human, as large as a player. */
	SAINT(50, SaintFight.Move.values(), 1, BossBarColor.BLUE, false),
	/** Waits in the End. As large as a player, and the last one of the story. */
	HERALD(50, HeraldFight.Move.values(), 1, BossBarColor.WHITE, false),
	// Those of the Nether. Nobody has to fight them.
	VATMOTHER(36, VatmotherFight.Move.values(), 3.3F, BossBarColor.GREEN, false),
	ACHROMA(38, AchromaFight.Move.values(), 3.3F, BossBarColor.WHITE, false),
	MORTHANE(40, MorthaneFight.Move.values(), 3.3F, BossBarColor.WHITE, false),
	PYRRHEX(42, PyrrhexFight.Move.values(), 3.3F, BossBarColor.RED, false),
	NADIRRA(44, NadirraFight.Move.values(), 3.3F, BossBarColor.PINK, false);

	public final int level;
	/** The model is drawn this much larger than companions. */
	public final float scale;
	final BossBarColor bar;
	final boolean darkSky;
	private final BossMove[] moves;

	BossKind(int level, BossMove[] moves, float scale, BossBarColor bar, boolean darkSky) {
		this.level = level;
		this.moves = moves;
		this.scale = scale;
		this.bar = bar;
		this.darkSky = darkSky;
	}

	/** One of the eleven in the arenas of the rare biomes. */
	public boolean rare() {
		return ordinal() <= NIHILEX.ordinal();
	}

	/** One of the twelve bosses of the story: no sigil and no gear, but a Keystone. */
	public boolean story() {
		return ordinal() > NIHILEX.ordinal() && ordinal() < SAINT.ordinal();
	}

	/** One of the five in the halls of the Nether. */
	public boolean nether() {
		return ordinal() > HERALD.ordinal();
	}

	/** As small as the player. */
	public boolean human() {
		return this == SAINT || this == HERALD;
	}

	/** Of the essence it leaves, that of its weapon. Neutral stands for any. Those of the story have theirs in StoryBoss. */
	public Element element() {
		return switch (this) {
			case CINDRAK, SOLARETH, PYRRHEX -> Element.FIRE;
			case MYCELIA, VATMOTHER -> Element.PLANT;
			case PRISMARA, OSSURON, NADIRRA -> Element.EARTH;
			case NOCTYRR, ACHROMA -> Element.LIGHTNING;
			case GULGRATH, KARKATHEL, HRIMGARD -> Element.WATER;
			default -> Element.NEUTRAL;
		};
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public BossMove move(int number) {
		return moves[Math.floorMod(number, moves.length)];
	}

	/** Without those of the other dragon. */
	public List<BossMove> moves() {
		return Stream.of(moves).filter(move -> move.belongsTo(this)).toList();
	}

	public double health() {
		return this == SAINT ? 700 : health(level);
	}

	/** Of any boss of this level. */
	public static double health(int level) {
		return 150 + 17 * level;
	}

	double armor() {
		return level / 5.0;
	}

	double toughness() {
		return level * 0.12;
	}

	/** For everybody in the fight. Early on more than a whole level, at the end half of one. */
	public int experience() {
		return 200 + 16 * level;
	}
}
