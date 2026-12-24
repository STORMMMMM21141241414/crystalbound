package io.github.crystalbound.city.plan;

import io.github.crystalbound.city.City;

/** Draws the cities. */
public final class CityPlans {
	private CityPlans() {
	}

	/** Always the same for the same city. Takes about a second. */
	public static Canvas draw(City city) {
		return switch (city) {
			case CAIRNHOLD -> new Cairnhold().draw();
			case THORNWALL -> new Thornwall().draw();
			case BELLMERE -> new Cairnhold().draw();
		};
	}
}
