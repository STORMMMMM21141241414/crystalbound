package io.github.crystalbound.city;

/** Everything of the cities that has to be registered. */
public final class CityMod {
	private CityMod() {
	}

	public static void register() {
		CityAttachments.register();
		Cities.register();
	}
}
