package io.github.crystalbound.boss;

import java.util.List;

/** Which attack comes next. No game classes in here, so that it can be tested on its own. */
public final class AttackChoice {
	/** An attack against somebody between {@code min} and {@code max} blocks away. {@code close}: also used against somebody behind the boss. */
	public record Attack(BossMove move, int weight, double min, double max, boolean close) {
	}

	/** The stands are more than 100 blocks away from the other side of the arena. */
	static final double FAR = Double.MAX_VALUE;

	private static final List<Attack> SOLARETH = List.of(
			new Attack(DragonMove.BITE, 4, 0, 13, false),
			new Attack(DragonMove.TAIL_WHIP, 3, 0, 10, true),
			new Attack(DragonMove.BREATH, 4, 7, 34, false),
			new Attack(DragonMove.FEATHERS, 3, 9, FAR, false),
			new Attack(DragonMove.PILLARS, 3, 5, FAR, false),
			new Attack(DragonMove.TAKEOFF, 3, 8, FAR, false));
	private static final List<Attack> NOCTYRR = List.of(
			new Attack(DragonMove.CLAWS, 5, 0, 13, false),
			new Attack(DragonMove.TAIL_SWEEP, 3, 0, 9, true),
			new Attack(DragonMove.LEAP, 3, 9, FAR, false),
			new Attack(DragonMove.CHARGE_START, 3, 12, FAR, false),
			new Attack(DragonMove.STORM, 3, 0, FAR, false),
			new Attack(DragonMove.LANCE, 3, 10, 45, false));

	private AttackChoice() {
	}

	/** Anywhere, also for somebody behind it. */
	static Attack everywhere(BossMove move, int weight) {
		return new Attack(move, weight, 0, FAR, true);
	}

	static List<Attack> of(DragonKind kind) {
		return kind == DragonKind.SOLARETH ? SOLARETH : NOCTYRR;
	}

	/** {@code roll} is a random number from 0 to 1. Never the same attack twice in a row. */
	public static BossMove choose(List<Attack> options, double distance, boolean behind, BossMove last, double roll) {
		List<Attack> open = options.stream().filter(o -> o.move != last && distance >= o.min && distance <= o.max && (!behind || o.close)).toList();
		if (open.isEmpty()) {
			open = options.stream().filter(o -> o.move != last && !o.close && distance >= o.min && distance <= o.max).toList();
		}
		if (open.isEmpty()) {
			// Better the same once more than none.
			open = options.stream().filter(o -> distance >= o.min && distance <= o.max).toList();
		}
		double rest = Math.clamp(roll, 0, 0.999999) * open.stream().mapToInt(Attack::weight).sum();
		for (Attack option : open) {
			rest -= option.weight;
			if (rest < 0) {
				return option.move;
			}
		}
		throw new IllegalStateException("No attack for distance " + distance + " in " + options);
	}

	public static DragonMove choose(DragonKind kind, double distance, boolean behind, DragonMove last, double roll) {
		return (DragonMove) choose(of(kind), distance, behind, last, roll);
	}

	/** Whether {@link #choose} has an attack against somebody behind the boss. If not, it has to turn around first. */
	public static boolean reachesBehind(List<Attack> options, double distance, BossMove last) {
		return options.stream().anyMatch(o -> o.close && o.move != last && distance <= o.max);
	}

	public static boolean reachesBehind(DragonKind kind, double distance, DragonMove last) {
		return reachesBehind(of(kind), distance, last);
	}

	/** Pause after an attack, in ticks. */
	public static int pause(boolean enraged, double roll) {
		return (int) ((enraged ? 14 : 32) + (enraged ? 12 : 16) * roll);
	}

	/** Damage taken compared to a single player attacking an alert boss. */
	public static float damageFactor(boolean helpless, int players) {
		return (helpless ? 1.5F : 1) / (1 + 0.5F * (Math.max(1, players) - 1));
	}

	/** How many big attacks have to be over at this share of health: one at half, a second at a quarter. */
	public static int signaturesDue(float healthShare) {
		return healthShare <= 0.25F ? 2 : healthShare <= 0.5F ? 1 : 0;
	}
}
