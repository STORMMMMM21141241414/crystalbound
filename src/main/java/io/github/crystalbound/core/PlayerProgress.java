package io.github.crystalbound.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Immutable, so it can be stored and synced as a plain value. */
public record PlayerProgress(int level, int experience, int recipePoints, int statPoints,
		List<Integer> stats, Set<String> packs, Set<String> caughtSpecies) {
	public static final int POINTS_PER_LEVEL = 2;
	public static final PlayerProgress EMPTY = new PlayerProgress(1, 0, 0, 0, List.of(), Set.of(), Set.of());

	public PlayerProgress {
		List<Integer> full = new ArrayList<>(Collections.nCopies(PlayerStat.values().length, 0));
		for (int i = 0; i < Math.min(full.size(), stats.size()); i++) {
			full.set(i, stats.get(i));
		}
		stats = List.copyOf(full);
		packs = Collections.unmodifiableSet(new LinkedHashSet<>(packs));
		caughtSpecies = Collections.unmodifiableSet(new LinkedHashSet<>(caughtSpecies));
	}

	public int points(PlayerStat stat) {
		return stats.get(stat.ordinal());
	}

	public double bonus(PlayerStat stat) {
		return points(stat) * stat.perPoint;
	}

	public PlayerProgress addExperience(int amount) {
		Leveling.Result r = Leveling.add(level, experience, amount);
		int points = r.gained() * POINTS_PER_LEVEL;
		return new PlayerProgress(r.level(), r.experience(), recipePoints + points, statPoints + points, stats, packs, caughtSpecies);
	}

	public boolean canBuy(RecipePack pack) {
		return !packs.contains(pack.id()) && level >= pack.level() && recipePoints >= pack.cost();
	}

	/** Returns this unchanged if the pack cannot be bought. */
	public PlayerProgress buy(RecipePack pack) {
		if (!canBuy(pack)) {
			return this;
		}
		Set<String> owned = new LinkedHashSet<>(packs);
		owned.add(pack.id());
		return new PlayerProgress(level, experience, recipePoints - pack.cost(), statPoints, stats, owned, caughtSpecies);
	}

	/** Returns this unchanged if no point is left or the stat is full. */
	public PlayerProgress spend(PlayerStat stat) {
		if (statPoints <= 0 || points(stat) >= PlayerStat.MAX_POINTS) {
			return this;
		}
		List<Integer> next = new ArrayList<>(stats);
		next.set(stat.ordinal(), points(stat) + 1);
		return new PlayerProgress(level, experience, recipePoints, statPoints - 1, next, packs, caughtSpecies);
	}

	public PlayerProgress resetStats() {
		int spent = stats.stream().mapToInt(Integer::intValue).sum();
		return new PlayerProgress(level, experience, recipePoints, statPoints + spent, List.of(), packs, caughtSpecies);
	}

	public PlayerProgress withCaught(String species) {
		Set<String> next = new LinkedHashSet<>(caughtSpecies);
		next.add(species);
		return new PlayerProgress(level, experience, recipePoints, statPoints, stats, packs, next);
	}
}
