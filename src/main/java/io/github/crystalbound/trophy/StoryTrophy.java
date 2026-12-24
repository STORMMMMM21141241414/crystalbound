package io.github.crystalbound.trophy;

import io.github.crystalbound.story.StoryBoss;
import java.util.Locale;

/** What each boss of the story leaves and what is made of it. The recipes and pictures are in tools/trophies.py. */
public enum StoryTrophy {
	MORROWICK("undying_wick", "lampkeepers_pike", "keepers_light", "warding_lantern"),
	CALLIGRAVE("unwritten_page", "quill_blade", "bookmark", "paper_glider"),
	CERVANE("broken_tine", "ghost_antler_bow", "herd_charm", "ghost_saddle"),
	MOURNHILD("wardens_nail", "coffin_lid", "grave_bell", "keeping_gravestone"),
	TZAKURU("mask_splinter", "five_faced_staff", "verdict_bead", "five_masks"),
	HOROLITH("stopped_cog", "minute_hand", "spare_minute", "night_clock"),
	SKAELOR("prayer_bead", "gale_staff", "cloud_sandal", "wind_charm"),
	VIPRESSA("shed_scale", "twin_fang", "second_skin", "serpent_antidote"),
	ROSMARROW("red_steel", "duelists_rose", "knights_oath", "victory_banner"),
	LETHEWYN("drowned_tear", "willow_veil", "memory_pearl", "memory_mirror"),
	VHOOR("quiet_bone", "silent_bow", "dust_ring", "muffled_boots"),
	ORREVANE("star_core", "falling_star", "small_sun", "starfire_brazier");

	public final String material;
	/** A weapon or a shield. */
	public final String arms;
	public final String accessory;
	public final String third;

	StoryTrophy(String material, String arms, String accessory, String third) {
		this.material = material;
		this.arms = arms;
		this.accessory = accessory;
		this.third = third;
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}

	public static StoryTrophy of(StoryBoss boss) {
		return valueOf(boss.name());
	}
}
