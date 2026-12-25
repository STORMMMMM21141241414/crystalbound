package io.github.crystalbound.core;

import java.util.Locale;

/** The nodes of the ability trees. Those with a price in focus are used with a key, the others always work. */
public enum Skill {
	DASH(SkillTree.MOBILITY, 1), LIGHT_FEET(SkillTree.MOBILITY, 1), DOUBLE_JUMP(SkillTree.MOBILITY, 1), SLIDE(SkillTree.MOBILITY, 1),
	WALL_RUN(SkillTree.MOBILITY, 2), GRAPPLE(SkillTree.MOBILITY, 2, 15, 60), AIR_DASH(SkillTree.MOBILITY, 2), MOMENTUM(SkillTree.MOBILITY, 2),
	GLIDE(SkillTree.MOBILITY, "canyon_core", "sounding_membrane"), BLINK(SkillTree.MOBILITY, 35, 160, "void_core", "hollow_iris"),

	LONG_COMBO(SkillTree.BLADE, 1), CLEAVE(SkillTree.BLADE, 1), RISING_CUT(SkillTree.BLADE, 1, 20, 100), BLEED(SkillTree.BLADE, 1),
	WHIRLWIND(SkillTree.BLADE, 2, 30, 160), BREAKER(SkillTree.BLADE, 2), EXECUTION(SkillTree.BLADE, 2), BLOOD_FOCUS(SkillTree.BLADE, 2),
	GIANT_STRIKE(SkillTree.BLADE, 50, 400, "titan_core", "titan_vertebra"), SUNBLADE(SkillTree.BLADE, 60, 900, "sun_core", "sun_feather"),

	FIRE_BOLT(SkillTree.ELEMENTS, 1, 12, 20), FROST_RING(SkillTree.ELEMENTS, 1, 25, 160), STONE_SPIKES(SkillTree.ELEMENTS, 1, 20, 100),
	VINE_SNARE(SkillTree.ELEMENTS, 1, 20, 160), CHAIN_LIGHTNING(SkillTree.ELEMENTS, 2, 30, 140), TIDAL_WAVE(SkillTree.ELEMENTS, 2, 30, 200),
	INFUSION(SkillTree.ELEMENTS, 2, 25, 400), OVERFLOW(SkillTree.ELEMENTS, 2),
	METEOR(SkillTree.ELEMENTS, 60, 600, "ash_core", "slag_crown_spike"), TEMPEST(SkillTree.ELEMENTS, 60, 900, "storm_core", "storm_scale"),

	TOUGH_SKIN(SkillTree.GUARDIAN, 1), PARRY(SkillTree.GUARDIAN, 1), SECOND_WIND(SkillTree.GUARDIAN, 1), SHIELD_BASH(SkillTree.GUARDIAN, 1, 15, 80),
	STONE_ARMOR(SkillTree.GUARDIAN, 2, 35, 500), TAUNT(SkillTree.GUARDIAN, 2, 20, 300), THORNS(SkillTree.GUARDIAN, 2), STEADFAST(SkillTree.GUARDIAN, 2),
	ICE_BASTION(SkillTree.GUARDIAN, 50, 700, "glacier_core", "glacier_ivory"), LAST_TIDE(SkillTree.GUARDIAN, "abyss_core", "temple_shell"),

	MARK(SkillTree.HUNTER, 1, 10, 200), TRACKER(SkillTree.HUNTER, 1), QUICK_DRAW(SkillTree.HUNTER, 1), SNARE_TRAP(SkillTree.HUNTER, 1, 20, 200),
	TRIPLE_SHOT(SkillTree.HUNTER, 2, 25, 120), WEAK_SPOT(SkillTree.HUNTER, 2), SKINNER(SkillTree.HUNTER, 2), SMOKE_BOMB(SkillTree.HUNTER, 2, 30, 500),
	SPORE_FIELD(SkillTree.HUNTER, 50, 600, "spore_core", "matron_veil"), CRYSTAL_VOLLEY(SkillTree.HUNTER, 60, 700, "crystal_core", "shardsilk");

	/** What the tiers cost. Index 0 is unused. */
	private static final int[] LEVEL = {0, 2, 15, 30};
	private static final int[] ESSENCE = {0, 8, 20, 40};
	private static final int[] PARTS = {0, 4, 8, 0};
	private static final int[] SHARDS = {0, 0, 2, 0};
	/** Nodes of the tier below that have to be known. */
	private static final int[] BELOW = {0, 0, 2, 3};
	private static final int BOSS_MATERIAL = 5;

	public final SkillTree tree;
	public final int tier;
	/** 0 if it is not used with a key. */
	public final int focus;
	public final int cooldown;
	/** Item of the boss that opens a node of the third tier, else null. */
	public final String core;
	public final String material;

	Skill(SkillTree tree, int tier) {
		this(tree, tier, 0, 0);
	}

	Skill(SkillTree tree, int tier, int focus, int cooldown) {
		this(tree, tier, focus, cooldown, null, null);
	}

	Skill(SkillTree tree, String core, String material) {
		this(tree, 3, 0, 0, core, material);
	}

	Skill(SkillTree tree, int focus, int cooldown, String core, String material) {
		this(tree, 3, focus, cooldown, core, material);
	}

	Skill(SkillTree tree, int tier, int focus, int cooldown, String core, String material) {
		this.tree = tree;
		this.tier = tier;
		this.focus = focus;
		this.cooldown = cooldown;
		this.core = core;
		this.material = material;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	/** Null for an unknown name. */
	public static Skill find(String id) {
		for (Skill skill : values()) {
			if (skill.id().equals(id)) {
				return skill;
			}
		}
		return null;
	}

	public boolean active() {
		return focus > 0;
	}

	/** Skill points. */
	public int cost() {
		return tier;
	}

	public int level() {
		return LEVEL[tier];
	}

	public int essence() {
		return ESSENCE[tier];
	}

	/** Materials of any companion. */
	public int parts() {
		return PARTS[tier];
	}

	public int shards() {
		return SHARDS[tier];
	}

	public int bossMaterial() {
		return core == null ? 0 : BOSS_MATERIAL;
	}

	public int below() {
		return BELOW[tier];
	}
}
