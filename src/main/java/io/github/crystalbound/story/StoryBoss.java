package io.github.crystalbound.story;

import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.core.Element;
import java.util.Locale;

/**
 * The twelve bosses of the story, in the order of their levels. The number of a boss is part of saved worlds, so the order never changes.
 * A boss has a temple and an arena as soon as {@link BossKind} knows its name.
 */
public enum StoryBoss {
	MORROWICK(6, "lanternwood", "lantern", false, 0xFFB648, false, Element.FIRE),
	CALLIGRAVE(12, "paper_isles", "paper", false, 0xE8E2D0, false, Element.PLANT),
	CERVANE(16, "antler_forest", "antler", false, 0x6FC8FF, true, Element.PLANT),
	MOURNHILD(22, "gravewood", "grave", false, 0x9FC8C0, false, Element.EARTH),
	TZAKURU(26, "idol_jungle", "jade", false, 0x3FE08C, true, Element.EARTH),
	HOROLITH(29, "clockwork_caves", "clock", true, 0xFFD070, true, Element.LIGHTNING),
	SKAELOR(33, "cloudstep_peaks", "cloud", false, 0xD8ECFF, false, Element.LIGHTNING),
	VIPRESSA(36, "serpent_mangroves", "serpent", false, 0x9CE04C, false, Element.PLANT),
	ROSMARROW(39, "bloodrose_thicket", "rose", false, 0xFF4058, true, Element.FIRE),
	LETHEWYN(42, "soulwillow_valley", "soul", true, 0x40E0D8, true, Element.WATER),
	VHOOR(46, "silent_deep", "silence", true, 0xB8B4D0, false, Element.EARTH),
	ORREVANE(50, "starfall_crater", "star", true, 0xFFA850, true, Element.FIRE);

	/** The same as {@link BossKind#level}. */
	public final int level;
	/** Where its temple stands. */
	public final String biome;
	private final String key;
	/** A being of the cosmos. The others were corrupted by it. */
	public final boolean cosmos;
	public final int color;
	/** Whether it says something after its name. */
	public final boolean hint;
	/** Of the essence it leaves. */
	public final Element element;

	StoryBoss(int level, String biome, String key, boolean cosmos, int color, boolean hint, Element element) {
		this.level = level;
		this.biome = biome;
		this.key = key;
		this.cosmos = cosmos;
		this.color = color;
		this.hint = hint;
		this.element = element;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public String keystone() {
		return key + "_keystone";
	}

	public int bit() {
		return 1 << ordinal();
	}

	/** Null as long as this boss does not exist yet. */
	public BossKind kind() {
		for (BossKind kind : BossKind.values()) {
			if (kind.name().equals(name())) {
				return kind;
			}
		}
		return null;
	}

	/** Null for bosses that do not belong to the story. */
	public static StoryBoss of(BossKind kind) {
		for (StoryBoss boss : values()) {
			if (boss.name().equals(kind.name())) {
				return boss;
			}
		}
		return null;
	}
}
