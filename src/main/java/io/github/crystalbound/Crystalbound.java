package io.github.crystalbound;

import io.github.crystalbound.cult.Camps;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.forge.NoEnchanting;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.guild.Guild;
import io.github.crystalbound.herald.HeraldEnd;
import io.github.crystalbound.entity.CompanionSpawner;
import io.github.crystalbound.pack.Backpacks;
import io.github.crystalbound.realm.PileRecipe;
import io.github.crystalbound.nether.NetherPlaces;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.tier.Tiers;
import io.github.crystalbound.trophy.Trophies;
import io.github.crystalbound.village.Quests;
import io.github.crystalbound.skill.Passives;
import io.github.crystalbound.waypoint.Waypoints;
import io.github.crystalbound.worldgen.WorldGen;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;

public class Crystalbound implements ModInitializer {
	public static final String MOD_ID = "crystalbound";

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModData.register();
		ModAttachments.register();
		WorldGen.register();
		ModSounds.register();
		ModParticles.register();
		ModEntities.register();
		HeraldEnd.register();
		NetherPlaces.register();
		ModComponents.register();
		ModBlocks.register();
		ModItems.register();
		PileRecipe.register();
		Tiers.register();
		Trophies.register();
		io.github.crystalbound.place.Places.register();
		Backpacks.register();
		Waypoints.register();
		Network.register();
		Progression.register();
		RecipeLock.register();
		Loot.register();
		NoEnchanting.register();
		GearEffects.register();
		Combat.register();
		Passives.register();
		Quests.register();
		Story.register();
		Camps.register();
		Guild.register();
		CompanionSpawner.register();
		MobScaling.register();
		io.github.crystalbound.city.CityMod.register();
		ModCommands.register();
		io.github.crystalbound.boss.DeathSpot.register();
		io.github.crystalbound.boss.ArenaWatch.register();
		ModAttachments.registerOthers();
	}
}
