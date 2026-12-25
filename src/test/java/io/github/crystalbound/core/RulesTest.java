package io.github.crystalbound.core;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import io.github.crystalbound.worldgen.RareBiomeMap;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class RulesTest {
	@Test
	void everyBossLeavesTheEssenceOfItsWeapon() throws IOException {
		for (var weapon : JsonParser.parseString(Files.readString(Path.of("src/main/resources/crystalbound_gear.json"))).getAsJsonObject().getAsJsonArray("weapons")) {
			var entry = weapon.getAsJsonObject();
			if (entry.has("boss")) {
				var boss = io.github.crystalbound.boss.BossKind.valueOf(entry.get("boss").getAsString().toUpperCase(java.util.Locale.ROOT));
				if (!boss.story()) {
					assertEquals(entry.get("element").getAsString(), boss.element().id(), boss.id());
				}
			}
		}
		assertEquals(3, LootRules.bossEssences(5, 0));
		assertEquals(4, LootRules.bossEssences(5, 0.99));
		assertEquals(6, LootRules.bossEssences(50, 0));
		assertEquals(7, LootRules.bossEssences(50, 0.99));
	}

	@Test
	void booksOfBossesAreRareAndEnd() {
		assertEquals(1, BossBook.RECIPE.chance(5, 0));
		assertEquals(0.05, BossBook.STAT.chance(5, 0), 1e-9);
		assertEquals(0.2, BossBook.STAT.chance(50, 0), 1e-9);
		assertEquals(0.03, BossBook.SKILL.chance(5, 0), 1e-9);
		assertEquals(0.12, BossBook.SKILL.chance(50, 0), 1e-9);
		assertEquals(0.26, BossBook.STAT.chance(50, 0.3), 1e-9);
		PlayerProgress player = PlayerProgress.EMPTY.addExperience(1_000_000);
		int stats = player.statPoints();
		int skills = player.skillPoints();
		assertEquals(stats + 1, BossBook.STAT.read(player).statPoints());
		PlayerProgress read = BossBook.SKILL.read(player);
		assertEquals(skills + 1, read.skillPoints());
		assertEquals(skills + 1, read.withSkills(read.skills().learn(Skill.DASH).openLastSlot().reset()).skillPoints());
		for (int i = 0; i < 300; i++) {
			player = BossBook.STAT.read(BossBook.SKILL.read(player));
		}
		assertEquals(PlayerStat.values().length * PlayerStat.MAX_POINTS, player.statPoints());
		assertEquals(java.util.Arrays.stream(Skill.values()).mapToInt(Skill::cost).sum(), player.skillPoints());
	}

	private static final Path DATA = Path.of("src/main/resources/data/crystalbound");

	private static List<RecipePack> packs() throws IOException {
		List<RecipePack> packs = new ArrayList<>();
		try (var files = Files.list(DATA.resolve("recipe_packs"))) {
			for (Path f : files.toList()) {
				packs.add(RecipePack.parse(f.getFileName().toString().replace(".json", ""),
						JsonParser.parseString(Files.readString(f)).getAsJsonObject()));
			}
		}
		return packs;
	}

	private static String packOf(String recipe, String type) throws IOException {
		return RecipePack.find(packs(), recipe, type).map(RecipePack::id).orElse(null);
	}

	@Test
	void twoOrThreeHitsOfABossDefeatAFullyGearedPlayer() {
		assertEquals(40, CombatMath.health(50), 1e-9);
		for (int level = 5; level <= 50; level++) {
			double strongest = CombatMath.bossHit(level) * 2.1;
			double before = 0;
			for (double strength = 0.05; strength <= 4; strength += 0.05) {
				float raw = CombatMath.blow((float) (strongest * strength), level);
				double taken = CombatMath.afterArmor(raw, CombatMath.fullArmor(level), CombatMath.fullToughness(level));
				double hits = Math.ceil(CombatMath.health(level) / taken - 1e-3);
				assertTrue(hits >= 2 && taken >= before - 1e-3, "level " + level + " strength " + strength + " takes " + taken);
				if (level >= 30 && strength >= 0.5) {
					assertTrue(hits <= 3, "level " + level + " strength " + strength + " takes " + taken);
				}
				before = taken;
				// Somebody without armor and with ten hearts does not die at once either.
				double bare = CombatMath.afterArmor(CombatMath.blow((float) (strongest * strength), level, 0, 0, 20), 0, 0);
				assertTrue(bare < 18.1, "level " + level + " takes " + bare);
			}
		}
	}

	@Test
	void strengthDoesNotEndAFightInAFewBlows() {
		for (int level : new int[] {15, 30, 50}) {
			double most = 0;
			double full = CombatMath.weaponDamage(level) * (1 + 0.04 * Math.min(30, 2 * (level - 1))) * 1.35 * Reinforcing.damage(level / 5);
			float hit = CombatMath.withstood((float) full, level, 1000);
			assertTrue(1000 / hit >= 35, "level " + level + ": " + 1000 / hit);
			for (float damage = 1; damage < 500; damage++) {
				float left = CombatMath.withstood(damage, level, 1000);
				assertTrue(left > most && left <= damage, "more damage always does more");
				most = left;
			}
		}
	}

	@Test
	void lootFollowsTheTable() {
		assertEquals(0.4, LootRules.ESSENCE.chance(false, 1, 0));
		assertEquals(0.65, LootRules.SECONDARY.chance(false, 1, 0.3), 1e-9);
		assertEquals(0, LootRules.MEMORY_SHARD.chance(false, 14, 0));
		assertEquals(0.05, LootRules.MEMORY_SHARD.chance(false, 15, 0), 1e-9);
		assertEquals(1, LootRules.ESSENCE.roll(false, 1, 0, () -> 0));
		assertEquals(0, LootRules.ESSENCE.roll(false, 1, 0, () -> 0.99));
		assertEquals(3, LootRules.ESSENCE.roll(true, 1, 0, () -> 0.99));
		assertEquals(0, LootRules.SECONDARY.roll(false, 1, 0, () -> 0.5));
	}

	@Test
	void desertZombieMatchesDesignExample() {
		assertEquals(36, 20 * DangerMath.health(20), 1e-9);
		assertEquals(4.2, 3 * DangerMath.damage(20), 1e-9);
		assertEquals(14, 10 * DangerMath.experience(20), 1e-9);
	}

	@Test
	void twentyLogsReachLevelTwoAndBuyWood() throws IOException {
		PlayerProgress p = PlayerProgress.EMPTY;
		for (int i = 0; i < 20; i++) {
			p = p.addExperience(2);
		}
		assertEquals(2, p.level());
		RecipePack wood = packs().stream().filter(x -> x.id().equals("wood")).findFirst().orElseThrow();
		p = p.buy(wood);
		assertTrue(p.packs().contains("wood"));
		assertEquals(0, p.recipePoints());
		assertSame(p, p.buy(wood));
	}

	@Test
	void threeNewMonstersAreNotLevelFour() {
		PlayerProgress p = PlayerProgress.EMPTY;
		for (int kill = 1; kill <= 3; kill++) {
			p = p.addExperience((int) Math.round(10 * DangerMath.experience(3))).addExperience(Leveling.newSpecies(3));
		}
		assertEquals(2, p.level());
		assertEquals(80, Leveling.newSpecies(50));
		// All in all the way to the end is hardly longer.
		assertEquals(52_840, java.util.stream.IntStream.range(1, Leveling.MAX_LEVEL).map(Leveling::needed).sum());
	}

	@Test
	void levelIsCapped() {
		PlayerProgress p = PlayerProgress.EMPTY.addExperience(10_000_000);
		assertEquals(50, p.level());
		assertEquals(98, p.statPoints());
		assertEquals(0, p.experience());
	}

	@Test
	void statsAreCappedAndResettable() {
		PlayerProgress p = PlayerProgress.EMPTY.addExperience(10_000_000);
		for (int i = 0; i < 40; i++) {
			p = p.spend(PlayerStat.HEALTH);
		}
		assertEquals(30, p.points(PlayerStat.HEALTH));
		assertEquals(68, p.statPoints());
		assertEquals(98, p.resetStats().statPoints());
	}

	@Test
	void everythingUpToIronCrystalIsAffordableAtItsLevel() throws IOException {
		// The packs of the new biomes are a choice, and their scrolls teach them for nothing.
		var realms = JsonParser.parseString(Files.readString(Path.of("src/main/resources/crystalbound_realms.json"))).getAsJsonArray().asList().stream()
				.map(r -> r.getAsJsonObject().get("id").getAsString()).toList();
		List<RecipePack> needed = packs().stream().filter(p -> !realms.contains(p.id())).toList();
		assertEquals(packs().size() - realms.size(), needed.size());
		for (RecipePack pack : needed) {
			int spent = needed.stream().filter(o -> o.level() <= pack.level()).mapToInt(RecipePack::cost).sum();
			if (pack.level() == 12) {
				assertTrue(spent <= 2 * 13, "cost " + spent);
			}
		}
	}

	@Test
	void recipesFindTheirPack() throws IOException {
		assertEquals("wood", packOf("minecraft:oak_planks", "crafting"));
		assertEquals("chest_and_bed", packOf("minecraft:red_bed", "crafting"));
		assertEquals("iron", packOf("minecraft:iron_pickaxe", "crafting"));
		assertEquals("everyday", packOf("minecraft:bread", "crafting"));
		assertEquals("furnace", packOf("minecraft:iron_ingot_from_smelting_raw_iron", "smelting"));
		assertNull(packOf("othermod:machine", "smelting"));
		assertNull(packOf("othermod:machine", "crafting"));
	}

	@Test
	void elementsFormACycle() {
		assertEquals(Element.STRONG, Element.FIRE.multiplierAgainst(Element.PLANT));
		assertEquals(Element.WEAK, Element.PLANT.multiplierAgainst(Element.FIRE));
		for (Element e : Element.values()) {
			assertFalse(e.beats(e));
		}
	}

	@Test
	void everySpeciesIsComplete() throws IOException {
		Path assets = Path.of("src/main/resources/assets/crystalbound");
		var lang = JsonParser.parseString(Files.readString(assets.resolve("lang/en_us.json"))).getAsJsonObject();
		var registry = JsonParser.parseString(Files.readString(Path.of("src/main/resources/crystalbound_pals.json"))).getAsJsonArray();
		assertEquals(263, registry.size());
		lang.asMap().values().forEach(text -> assertFalse(text.getAsString().contains("_"), text.getAsString()));
		for (var entry : registry) {
			String id = entry.getAsJsonObject().get("id").getAsString();
			PalSpecies species = PalSpecies.parse(id, JsonParser.parseString(Files.readString(DATA.resolve("pal_species/" + id + ".json"))).getAsJsonObject());
			// Three heads, three elements.
			assertEquals(id.equals("totemtrio") ? 3 : 2, species.abilities().size(), id);
			species.abilities().forEach(io.github.crystalbound.entity.PalAbility::parse);
			assertTrue(lang.has("entity.crystalbound." + id) && lang.has("item.crystalbound." + id + "_spawn_egg"), id);
			for (String file : List.of("pal_models/" + id + ".json", "textures/entity/" + id + ".png", "textures/item/" + id + "_spawn_egg.png",
					"items/" + id + "_spawn_egg.json", "models/item/" + id + "_spawn_egg.json")) {
				assertTrue(Files.exists(assets.resolve(file)), file);
			}
			assertTrue(Files.exists(DATA.resolve("tags/worldgen/biome/spawns_" + id + ".json")), id);
		}
	}

	/** Biomes and arenas are placed separately, so both sides have to use the same grid. */
	@Test
	void arenasUseTheGridOfTheRareBiomes() throws IOException {
		var set = JsonParser.parseString(Files.readString(DATA.resolve("worldgen/structure_set/arenas.json"))).getAsJsonObject();
		var placement = set.getAsJsonObject("placement");
		assertEquals(RareBiomeMap.SPACING, placement.get("spacing").getAsInt());
		assertEquals(RareBiomeMap.SEPARATION, placement.get("separation").getAsInt());
		assertEquals(RareBiomeMap.SALT, placement.get("salt").getAsInt());
		assertEquals(11, set.getAsJsonArray("structures").size());
	}

	/** The example of the plan: ten damage on a kite shield cost 20 posture, and six hits defeat a normal companion on any level. */
	@Test
	void combatNumbersMatchThePlan() {
		assertEquals(20, 10 * ShieldKind.KITE.blocked * ShieldKind.KITE.posture, 1e-9);
		assertEquals(16, CombatMath.weaponDamage(50), 1e-9);
		for (int level : new int[] {1, 10, 25, 50}) {
			assertEquals(6, 30 * Leveling.companionScale(level) / CombatMath.weaponDamage(level), 1.2, "level " + level);
		}
		assertTrue(CombatMath.inFront(0, 0, 5, 90) && !CombatMath.inFront(0, 0, -5, 90) && CombatMath.inFront(90, -3, 0.5, 30));
	}
}
