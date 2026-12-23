package io.github.crystalbound;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** The sounds of the bosses. Written by tools/make_sounds.py. */
public final class ModSounds {
	public static final SoundEvent SOLARETH_ROAR = sound("solareth_roar");
	public static final SoundEvent NOCTYRR_ROAR = sound("noctyrr_roar");
	public static final SoundEvent DRAGON_ATTACK = sound("dragon_attack");
	public static final SoundEvent DRAGON_HURT = sound("dragon_hurt");
	public static final SoundEvent DRAGON_DEATH = sound("dragon_death");
	public static final SoundEvent AWAKEN = sound("awaken");
	public static final SoundEvent WING = sound("wing");
	public static final SoundEvent STEP = sound("step");
	public static final SoundEvent BITE = sound("bite");
	public static final SoundEvent SWIPE = sound("swipe");
	public static final SoundEvent SLAM = sound("slam");
	public static final SoundEvent SHOCKWAVE = sound("shockwave");
	public static final SoundEvent COLLAPSE = sound("collapse");
	public static final SoundEvent SUN_WARNING = sound("sun_warning");
	public static final SoundEvent SUN_STRIKE = sound("sun_strike");
	public static final SoundEvent BREATH_CHARGE = sound("breath_charge");
	public static final SoundEvent BREATH = sound("breath");
	public static final SoundEvent FEATHER = sound("feather");
	public static final SoundEvent NOVA_CHARGE = sound("nova_charge");
	public static final SoundEvent NOVA = sound("nova");
	public static final SoundEvent STORM_WARNING = sound("storm_warning");
	public static final SoundEvent STORM_STRIKE = sound("storm_strike");
	public static final SoundEvent LANCE_CHARGE = sound("lance_charge");
	public static final SoundEvent LANCE = sound("lance");
	public static final SoundEvent OVERLOAD_CHARGE = sound("overload_charge");
	public static final SoundEvent OVERLOAD = sound("overload");
	public static final SoundEvent SUN_PILLAR = sound("sun_pillar");
	public static final SoundEvent GREAT_PILLAR = sound("great_pillar");
	public static final SoundEvent CONSTELLATION = sound("constellation");
	public static final SoundEvent TEMPEST = sound("tempest");
	public static final SoundEvent GULGRATH_ROAR = sound("gulgrath_roar");
	public static final SoundEvent CROAK = sound("croak");
	public static final SoundEvent GULGRATH_HURT = sound("gulgrath_hurt");
	public static final SoundEvent GULGRATH_DEATH = sound("gulgrath_death");
	public static final SoundEvent TONGUE = sound("tongue");
	public static final SoundEvent TONGUE_HIT = sound("tongue_hit");
	public static final SoundEvent GULP = sound("gulp");
	public static final SoundEvent BELLY = sound("belly");
	public static final SoundEvent INFLATE = sound("inflate");
	public static final SoundEvent SPIT = sound("spit");
	public static final SoundEvent SPLAT = sound("splat");
	public static final SoundEvent BOG_WARNING = sound("bog_warning");
	public static final SoundEvent DIG = sound("dig");
	public static final SoundEvent BURROW = sound("burrow");
	public static final SoundEvent ERUPT = sound("erupt");
	public static final SoundEvent VESPERGONG_ROAR = sound("vespergong_roar");
	public static final SoundEvent VESPERGONG_HURT = sound("vespergong_hurt");
	public static final SoundEvent VESPERGONG_DEATH = sound("vespergong_death");
	public static final SoundEvent CINDRAK_ROAR = sound("cindrak_roar");
	public static final SoundEvent CINDRAK_HURT = sound("cindrak_hurt");
	public static final SoundEvent CINDRAK_DEATH = sound("cindrak_death");
	public static final SoundEvent MYCELIA_ROAR = sound("mycelia_roar");
	public static final SoundEvent MYCELIA_HURT = sound("mycelia_hurt");
	public static final SoundEvent MYCELIA_DEATH = sound("mycelia_death");
	public static final SoundEvent PRISMARA_ROAR = sound("prismara_roar");
	public static final SoundEvent PRISMARA_HURT = sound("prismara_hurt");
	public static final SoundEvent PRISMARA_DEATH = sound("prismara_death");
	public static final SoundEvent OSSURON_ROAR = sound("ossuron_roar");
	public static final SoundEvent OSSURON_HURT = sound("ossuron_hurt");
	public static final SoundEvent OSSURON_DEATH = sound("ossuron_death");
	public static final SoundEvent KARKATHEL_ROAR = sound("karkathel_roar");
	public static final SoundEvent KARKATHEL_HURT = sound("karkathel_hurt");
	public static final SoundEvent KARKATHEL_DEATH = sound("karkathel_death");
	public static final SoundEvent HRIMGARD_ROAR = sound("hrimgard_roar");
	public static final SoundEvent HRIMGARD_HURT = sound("hrimgard_hurt");
	public static final SoundEvent HRIMGARD_DEATH = sound("hrimgard_death");
	public static final SoundEvent NIHILEX_ROAR = sound("nihilex_roar");
	public static final SoundEvent NIHILEX_HURT = sound("nihilex_hurt");
	public static final SoundEvent NIHILEX_DEATH = sound("nihilex_death");
	public static final SoundEvent VESPERGONG_CALL = sound("vespergong_call");
	public static final SoundEvent CANYON_WARNING = sound("canyon_warning");
	public static final SoundEvent ASH_WARNING = sound("ash_warning");
	public static final SoundEvent SPORE_WARNING = sound("spore_warning");
	public static final SoundEvent CRYSTAL_WARNING = sound("crystal_warning");
	public static final SoundEvent BONE_WARNING = sound("bone_warning");
	public static final SoundEvent TIDE_WARNING = sound("tide_warning");
	public static final SoundEvent FROST_WARNING = sound("frost_warning");
	public static final SoundEvent VOID_WARNING = sound("void_warning");
	public static final SoundEvent CANYON_STRIKE = sound("canyon_strike");
	public static final SoundEvent ASH_STRIKE = sound("ash_strike");
	public static final SoundEvent ROOTS = sound("roots");
	public static final SoundEvent SPORE_STRIKE = sound("spore_strike");
	public static final SoundEvent CRYSTAL_STRIKE = sound("crystal_strike");
	public static final SoundEvent BONE_STRIKE = sound("bone_strike");
	public static final SoundEvent TIDE_STRIKE = sound("tide_strike");
	public static final SoundEvent FROST_STRIKE = sound("frost_strike");
	public static final SoundEvent VOID_STRIKE = sound("void_strike");
	public static final SoundEvent WEB = sound("web");
	public static final SoundEvent HEARTBEAT = sound("heartbeat");
	public static final SoundEvent SHELL = sound("shell");
	public static final SoundEvent WATER_JET = sound("water_jet");
	public static final SoundEvent ICE_BREATH = sound("ice_breath");
	public static final SoundEvent GAZE = sound("gaze");
	public static final SoundEvent BLIZZARD = sound("blizzard");
	public static final SoundEvent MORROWICK_ROAR = sound("morrowick_roar");
	public static final SoundEvent MORROWICK_HURT = sound("morrowick_hurt");
	public static final SoundEvent MORROWICK_DEATH = sound("morrowick_death");
	public static final SoundEvent LANTERN_WARNING = sound("lantern_warning");
	public static final SoundEvent LANTERN_STRIKE = sound("lantern_strike");
	public static final SoundEvent HERALD_ROAR = sound("herald_roar");
	public static final SoundEvent HERALD_HURT = sound("herald_hurt");
	public static final SoundEvent HERALD_DEATH = sound("herald_death");
	public static final SoundEvent COSMOS_WARNING = sound("cosmos_warning");
	public static final SoundEvent COSMOS_STRIKE = sound("cosmos_strike");
	public static final SoundEvent CALLIGRAVE_ROAR = sound("calligrave_roar");
	public static final SoundEvent CALLIGRAVE_HURT = sound("calligrave_hurt");
	public static final SoundEvent CALLIGRAVE_DEATH = sound("calligrave_death");
	public static final SoundEvent PAPER_WARNING = sound("paper_warning");
	public static final SoundEvent PAPER_STRIKE = sound("paper_strike");
	public static final SoundEvent PAPER_FOLD = sound("paper_fold");
	public static final SoundEvent INK = sound("ink");
	public static final SoundEvent CERVANE_ROAR = sound("cervane_roar");
	public static final SoundEvent CERVANE_HURT = sound("cervane_hurt");
	public static final SoundEvent CERVANE_DEATH = sound("cervane_death");
	public static final SoundEvent ANTLER_WARNING = sound("antler_warning");
	public static final SoundEvent ANTLER_STRIKE = sound("antler_strike");
	public static final SoundEvent HERD = sound("herd");
	public static final SoundEvent WISP = sound("wisp");
	public static final SoundEvent SAINT_ROAR = sound("saint_roar");
	public static final SoundEvent SAINT_HURT = sound("saint_hurt");
	public static final SoundEvent SAINT_DEATH = sound("saint_death");

	private ModSounds() {
	}

	private static SoundEvent sound(String name) {
		Identifier id = Crystalbound.id("boss." + name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	static void register() {
	}
}
