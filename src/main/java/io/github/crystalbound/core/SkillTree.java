package io.github.crystalbound.core;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Each tree is paid with the essence of one element. */
public enum SkillTree {
	MOBILITY(Element.LIGHTNING), BLADE(Element.FIRE), ELEMENTS(Element.WATER), GUARDIAN(Element.EARTH), HUNTER(Element.PLANT);

	public final Element essence;

	SkillTree(Element essence) {
		this.essence = essence;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public List<Skill> skills() {
		return Arrays.stream(Skill.values()).filter(skill -> skill.tree == this).toList();
	}
}
