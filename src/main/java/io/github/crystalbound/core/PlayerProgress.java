package io.github.crystalbound.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Immutable, so it can be stored and synced as a plain value. Known species were defeated at least once. */
public record PlayerProgress(int level, int experience, int recipePoints, int statPoints,
		List<Integer> stats, Set<String> packs, Set<String> knownSpecies, SkillBook skills) {
	public static final int POINTS_PER_LEVEL = 2;
	public static final PlayerProgress EMPTY = new PlayerProgress(1, 0, 0, 0, List.of(), Set.of(), Set.of(), SkillBook.EMPTY);

	/** Raised when old saves have to be changed, see {@link #migrated}. */
	public static final int VERSION = 2;
	/** Packs of version 1 with what called the bosses, and what they cost. */
	private static final Map<String, Integer> SIGIL_PACKS = Map.of("bog_sigil", 1, "canyon_sigil", 1, "ash_sigil", 1, "spore_sigil", 1, "crystal_sigil", 1,
			"titan_sigil", 1, "abyss_sigil", 1, "glacier_sigil", 1, "void_sigil", 1, "dragon_sigils", 4);
	/** Packs of version 0 that only served to catch companions, and what they cost. */
	private static final Map<String, Integer> CATCHING_PACKS = Map.of("catch_crystal", 2, "catching_aids", 3, "iron_crystal", 3);

	public PlayerProgress {
		List<Integer> full = new ArrayList<>(Collections.nCopies(PlayerStat.values().length, 0));
		for (int i = 0; i < Math.min(full.size(), stats.size()); i++) {
			full.set(i, stats.get(i));
		}
		stats = List.copyOf(full);
		packs = Collections.unmodifiableSet(new LinkedHashSet<>(packs));
		knownSpecies = Collections.unmodifiableSet(new LinkedHashSet<>(knownSpecies));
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
		return new PlayerProgress(r.level(), r.experience(), recipePoints + points, statPoints + points, stats, packs, knownSpecies, skills);
	}

	public PlayerProgress addRecipePoints(int amount) {
		return new PlayerProgress(level, experience, recipePoints + amount, statPoints, stats, packs, knownSpecies, skills);
	}

	/** Returns this unchanged if there are already enough for every stat. */
	public PlayerProgress addStatPoints(int amount) {
		int spent = stats.stream().mapToInt(Integer::intValue).sum();
		if (spent + statPoints >= PlayerStat.values().length * PlayerStat.MAX_POINTS) {
			return this;
		}
		return new PlayerProgress(level, experience, recipePoints, statPoints + amount, stats, packs, knownSpecies, skills);
	}

	public boolean canBuy(RecipePack pack) {
		return !packs.contains(pack.id()) && level >= pack.level() && recipePoints >= pack.cost();
	}

	/** Returns this unchanged if the pack cannot be bought. */
	public PlayerProgress buy(RecipePack pack) {
		if (!canBuy(pack)) {
			return this;
		}
		PlayerProgress next = withPack(pack.id());
		return new PlayerProgress(level, experience, recipePoints - pack.cost(), statPoints, stats, next.packs, knownSpecies, skills);
	}

	/** Without paying for it. */
	public PlayerProgress withPack(String id) {
		Set<String> owned = new LinkedHashSet<>(packs);
		owned.add(id);
		return new PlayerProgress(level, experience, recipePoints, statPoints, stats, owned, knownSpecies, skills);
	}

	/** Returns this unchanged if no point is left or the stat is full. */
	public PlayerProgress spend(PlayerStat stat) {
		if (statPoints <= 0 || points(stat) >= PlayerStat.MAX_POINTS) {
			return this;
		}
		List<Integer> next = new ArrayList<>(stats);
		next.set(stat.ordinal(), points(stat) + 1);
		return new PlayerProgress(level, experience, recipePoints, statPoints - 1, next, packs, knownSpecies, skills);
	}

	public PlayerProgress resetStats() {
		int spent = stats.stream().mapToInt(Integer::intValue).sum();
		return new PlayerProgress(level, experience, recipePoints, statPoints + spent, List.of(), packs, knownSpecies, skills);
	}

	public PlayerProgress withSkills(SkillBook next) {
		return new PlayerProgress(level, experience, recipePoints, statPoints, stats, packs, knownSpecies, next);
	}

	public int skillPoints() {
		return skills.points(level);
	}

	public PlayerProgress withKnown(String species) {
		Set<String> next = new LinkedHashSet<>(knownSpecies);
		next.add(species);
		return new PlayerProgress(level, experience, recipePoints, statPoints, stats, packs, next, skills);
	}

	/** From an older version. */
	public PlayerProgress migrated(int version) {
		return (version < 1 ? withoutCatching() : this).withoutSigils();
	}

	/** Bosses wait in their arenas since version 2: gives back the points spent on calling them. */
	private PlayerProgress withoutSigils() {
		Set<String> kept = new LinkedHashSet<>(packs);
		int refund = 0;
		for (Map.Entry<String, Integer> pack : SIGIL_PACKS.entrySet()) {
			refund += kept.remove(pack.getKey()) ? pack.getValue() : 0;
		}
		return new PlayerProgress(level, experience, recipePoints + refund, statPoints, stats, kept, knownSpecies, skills);
	}

	/** From version 0, when companions could be caught: gives back the points spent on that. */
	private PlayerProgress withoutCatching() {
		Set<String> kept = new LinkedHashSet<>(packs);
		int refund = 0;
		for (Map.Entry<String, Integer> pack : CATCHING_PACKS.entrySet()) {
			refund += kept.remove(pack.getKey()) ? pack.getValue() : 0;
		}
		// Catch power had the place that loot luck has now.
		List<Integer> next = new ArrayList<>(stats);
		int catchPower = next.set(PlayerStat.LOOT_LUCK.ordinal(), 0);
		return new PlayerProgress(level, experience, recipePoints + refund, statPoints + catchPower, next, kept, knownSpecies, skills);
	}
}
