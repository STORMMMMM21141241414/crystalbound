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

	private ModSounds() {
	}

	private static SoundEvent sound(String name) {
		Identifier id = Crystalbound.id("boss." + name);
		return Registry.register(BuiltInRegistries.SOUND_EVENT, id, SoundEvent.createVariableRangeEvent(id));
	}

	static void register() {
	}
}
