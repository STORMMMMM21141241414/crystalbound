package io.github.crystalbound.core;

/** What bosses leave to read. The better ones are rare, and stronger bosses have them more often. */
public enum BossBook {
	RECIPE("recipe_tome", 2, 1, 1),
	STAT("stat_tome", 1, 0.05, 0.2),
	SKILL("skill_tome", 1, 0.03, 0.12);

	private static final int LOW = 5;
	private static final int HIGH = 50;

	public final String id;
	public final int points;
	private final double low;
	private final double high;

	/** The chances are those of a boss of level 5 and of level 50. */
	BossBook(String id, int points, double low, double high) {
		this.id = id;
		this.points = points;
		this.low = low;
		this.high = high;
	}

	/** @param luck the bonus of the stat Loot Luck */
	public double chance(int bossLevel, double luck) {
		return Math.min(1, (low + (high - low) * Math.clamp((bossLevel - LOW) / (double) (HIGH - LOW), 0, 1)) * (1 + luck));
	}

	/** Returns the same if more points would be of no use. */
	public PlayerProgress read(PlayerProgress progress) {
		return switch (this) {
			case RECIPE -> progress.addRecipePoints(points);
			case STAT -> progress.addStatPoints(points);
			case SKILL -> progress.withSkills(progress.skills().addPoints(points, progress.level()));
		};
	}
}
