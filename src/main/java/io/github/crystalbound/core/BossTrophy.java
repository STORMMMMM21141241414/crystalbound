package io.github.crystalbound.core;

import java.util.Locale;

/** What each boss leaves for the third tier of the ability trees. The names of the items are those in {@link Skill}. */
public enum BossTrophy {
	GULGRATH("bog_core", "bog_maw_tongue"), VESPERGONG("canyon_core", "sounding_membrane"), CINDRAK("ash_core", "slag_crown_spike"),
	MYCELIA("spore_core", "matron_veil"), PRISMARA("crystal_core", "shardsilk"), OSSURON("titan_core", "titan_vertebra"),
	KARKATHEL("abyss_core", "temple_shell"), HRIMGARD("glacier_core", "glacier_ivory"), NIHILEX("void_core", "hollow_iris"),
	SOLARETH("sun_core", "sun_feather"), NOCTYRR("storm_core", "storm_scale");

	public final String core;
	public final String material;

	BossTrophy(String core, String material) {
		this.core = core;
		this.material = material;
	}

	/** The accessory that only this boss leaves. */
	public String relic() {
		return switch (this) {
			case GULGRATH -> "lantern_rod";
			case VESPERGONG -> "silent_chime";
			case CINDRAK -> "living_slag";
			case MYCELIA -> "spore_child";
			case PRISMARA -> "sixth_eye";
			case OSSURON -> "still_heart";
			case KARKATHEL -> "tiny_temple";
			case HRIMGARD -> "frozen_breath";
			case NIHILEX -> "fifth_hand";
			case SOLARETH -> "halo_shard";
			case NOCTYRR -> "bolt_prong";
		};
	}

	public String id() {
		return name().toLowerCase(Locale.ROOT);
	}
}
