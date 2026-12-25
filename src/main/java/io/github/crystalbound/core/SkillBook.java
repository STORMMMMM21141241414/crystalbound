package io.github.crystalbound.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Learned abilities and the keys they lie on. An empty text in {@code slots} is a free key. The last key has to be opened with the Bog Core.
 * {@code extra} are the points from books, beside those of the levels.
 */
public record SkillBook(Set<Skill> learned, List<String> slots, boolean lastSlot, int extra) {
	public static final int SLOTS = 4;
	public static final SkillBook EMPTY = new SkillBook(Set.of(), List.of(), false);

	public SkillBook(Set<Skill> learned, List<String> slots, boolean lastSlot) {
		this(learned, slots, lastSlot, 0);
	}

	public SkillBook {
		Set<Skill> copy = EnumSet.noneOf(Skill.class);
		copy.addAll(learned);
		learned = Collections.unmodifiableSet(copy);
		List<String> full = new ArrayList<>(slots);
		while (full.size() < SLOTS) {
			full.add("");
		}
		slots = List.copyOf(full.subList(0, SLOTS));
	}

	public boolean has(Skill skill) {
		return learned.contains(skill);
	}

	public int spent() {
		return learned.stream().mapToInt(Skill::cost).sum();
	}

	/** Every level after the first gives one point, and so do books. */
	public int points(int level) {
		return level - 1 + extra - spent();
	}

	/** Returns this unchanged if there are already enough for all skills. */
	public SkillBook addPoints(int amount, int level) {
		return level - 1 + extra >= Arrays.stream(Skill.values()).mapToInt(Skill::cost).sum() ? this : new SkillBook(learned, slots, lastSlot, extra + amount);
	}

	public long known(SkillTree tree, int tier) {
		return learned.stream().filter(skill -> skill.tree == tree && skill.tier == tier).count();
	}

	/** Apart from the materials. */
	public boolean canLearn(Skill skill, int level) {
		return !has(skill) && level >= skill.level() && points(level) >= skill.cost() && known(skill.tree, skill.tier - 1) >= skill.below();
	}

	/** An ability used with a key goes to the first free one. */
	public SkillBook learn(Skill skill) {
		Set<Skill> next = EnumSet.of(skill);
		next.addAll(learned);
		SkillBook book = new SkillBook(next, slots, lastSlot, extra);
		if (skill.active()) {
			for (int i = 0; i < SLOTS; i++) {
				if (book.open(i) && slots.get(i).isEmpty()) {
					return book.assign(i, skill);
				}
			}
		}
		return book;
	}

	public boolean open(int slot) {
		return slot >= 0 && slot < SLOTS - (lastSlot ? 0 : 1);
	}

	/** Null for a free key. */
	public Skill at(int slot) {
		return Skill.find(slots.get(slot));
	}

	/** An ability lies on one key only. Returns this unchanged if that is not possible. */
	public SkillBook assign(int slot, Skill skill) {
		if (!open(slot) || !has(skill) || !skill.active()) {
			return this;
		}
		List<String> next = new ArrayList<>(slots);
		next.replaceAll(id -> id.equals(skill.id()) ? "" : id);
		next.set(slot, skill.id());
		return new SkillBook(learned, next, lastSlot, extra);
	}

	public SkillBook openLastSlot() {
		return new SkillBook(learned, slots, true, extra);
	}

	/** Forgets everything, the points are free again. */
	public SkillBook reset() {
		return new SkillBook(Set.of(), List.of(), lastSlot, extra);
	}
}
