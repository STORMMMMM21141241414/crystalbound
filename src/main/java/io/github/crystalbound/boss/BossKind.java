package io.github.crystalbound.boss;

import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.world.BossEvent.BossBarColor;

/** All bosses with the numbers that differ between them. Health, armor and rewards follow from the level. No blocks or items in here, so that tests can use it. */
public enum BossKind {
	SOLARETH(50, DragonMove.values(), 2.5F, BossBarColor.YELLOW, false),
	NOCTYRR(50, DragonMove.values(), 2.5F, BossBarColor.BLUE, true),
	GULGRATH(5, GulgrathMove.values(), 2.5F, BossBarColor.GREEN, false);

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
