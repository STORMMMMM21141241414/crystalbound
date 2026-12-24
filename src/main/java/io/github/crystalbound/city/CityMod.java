package io.github.crystalbound.city;

import io.github.crystalbound.city.life.CityEntities;
import io.github.crystalbound.city.life.CityLife;
import io.github.crystalbound.city.life.Crime;
import io.github.crystalbound.city.shop.Shops;
import io.github.crystalbound.guild.contract.Contracts;
import io.github.crystalbound.village.town.Hamlets;

/** Everything of the cities, their guild halls and the villages around them that has to be registered. */
public final class CityMod {
	private CityMod() {
	}

	public static void register() {
		CityAttachments.register();
		Cities.register();
		CityEntities.register();
		CityItems.register();
		Maps.register();
		Shops.register();
		Contracts.register();
		Crime.register();
		CityLife.register();
		Protection.register();
		Hamlets.register();
	}
}
