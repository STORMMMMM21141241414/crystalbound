"""Everything about the rare biomes that is data: colours, plants, landmarks, monsters, danger and arenas.

    python3 tools/biomes.py

Ground blocks and the look of the arenas are in RareBiome.java, the companions that live there in pals.py.
The files of the biomes without an arena are written here too, but all about them is in realms.py.
"""
import json
from pathlib import Path

import rarity
import realms

RES = Path(__file__).parent.parent / "src/main/resources"
DATA = RES / "data/crystalbound"
FROG = "pearlescent_froglight"

# id: temperature, rain, level in worlds from before 0.9 (now in RareBiome.java), colours (sky fog water water_fog grass foliage), particle and its chance, vanilla plants, extra attributes
# Vanilla plants have to keep the order they have in the biomes of the game.
BIOMES = {
    "ash_basin": (2.0, False, 25, "4a4240 6b5a52 4c4644 1c1614 6a645c 5a5048", ("ash", .06), "patch_dead_bush", {"fog_end_distance": 260.0}),
    "mist_marsh": (.7, True, 15, "8fa8a0 a9bdb4 4c6b58 22352a 5a7a4e 4f7050", ("spore_blossom_air", .004),
                   "trees_swamp flower_swamp patch_grass_normal patch_waterlily red_mushroom_swamp patch_firefly_bush_swamp seagrass_swamp",
                   {"fog_start_distance": 0.0, "fog_end_distance": 110.0, "sky_fog_end_distance": 120.0}),
    "echo_canyon": (2.0, False, 32, "e8a878 e8b890 3f9a96 0f3a38 a08848 98803c", ("white_ash", .004), "patch_dead_bush", {}),
    "elder_grove": (.7, True, 50, "8fd0b0 b4e0c0 3a9a78 0c3a2c 3f9a3a 2f8a34", ("firefly", .0015),
                    "dark_forest_vegetation forest_flowers flower_default patch_grass_forest", {}),
    "void_rift": (.5, False, 50, "1c0f30 3a2058 5a2a9a 180630 7a5a9a 6a4a90", ("reverse_portal", .012), "", {"fog_end_distance": 300.0}),
    "crystal_forest": (.6, True, 28, "b8a0f0 dcc8ff 9a7af0 30205a b49ae0 c8a4f0", ("end_rod", .0015), "patch_grass_forest", {}),
    "glacier_crown": (-.7, True, 35, "9ad8ff d4f0ff 3a80d8 0a2a50 80b4a0 60a090", ("snowflake", .01), "", {}),
    "glowshroom_hollow": (.9, True, 30, "2a5a6a 3a7a80 28c8b8 0a4a4a 3aa890 30a088", ("warped_spore", .02),
                          "mushroom_island_vegetation brown_mushroom_taiga red_mushroom_taiga", {"fog_end_distance": 280.0}),
    "titan_boneyard": (2.0, False, 38, "d8c08a e4d0a0 5a9a90 183a34 b0a058 a09450", ("white_ash", .01),
                       "patch_dry_grass_desert patch_dead_bush_2 patch_cactus_desert", {}),
    "sunken_kingdom": (.8, True, 32, "6ad0e8 a0e8f0 20c8c0 064a50 60b080 50a878", None, "warm_ocean_vegetation seagrass_warm sea_pickle", {}),
    "storm_reef": (.5, True, 50, "3a4454 56606e 2a4a62 0a1826 5a7a64 4a6a58", ("electric_spark", .002), "seagrass_deep kelp_cold", {"fog_end_distance": 300.0}),
}

# name: biome, shape, main, second, light, min, max, chance (1 in n chunks, negative: n per chunk)
LANDMARKS = {
    "lava_crack": ("ash_basin", "fissure", "smooth_basalt", "lava", "magma_block", 14, 26, 2),
    "charred_tree": ("ash_basin", "tree", "polished_blackstone", "polished_blackstone", "magma_block", 9, 17, -1),
    "ash_horn": ("ash_basin", "spire", "blackstone", "basalt", "magma_block", 16, 38, 5),
    "mist_reeds": ("mist_marsh", "reeds", "bamboo_block", "bamboo_block", "verdant_froglight", 2, 4, 1),
    "mist_ruin": ("mist_marsh", "columns", "mossy_stone_bricks", "moss_block", "verdant_froglight", 6, 10, 9),
    "mist_willow": ("mist_marsh", "tree", "mangrove_wood", "mangrove_leaves", "verdant_froglight", 14, 22, 4),
    "canyon_arch": ("echo_canyon", "arch", "red_sandstone", "white_terracotta", "ochre_froglight", 14, 26, 3),
    "canyon_needle": ("echo_canyon", "spire", "orange_terracotta", "red_sandstone", "red_terracotta", 24, 48, 2),
    "canyon_cleft": ("echo_canyon", "fissure", "terracotta", "brown_terracotta", "coal_block", 20, 28, 4),
    "elder_tree": ("elder_grove", "tree", "dark_oak_wood", "dark_oak_leaves", "shroomlight", 30, 46, 3),
    "elder_arch": ("elder_grove", "arch", "dark_oak_wood", "moss_block", "shroomlight", 8, 14, 7),
    "void_spike": ("void_rift", "spire", "obsidian", "crying_obsidian", FROG, 24, 54, 2),
    "void_crack": ("void_rift", "fissure", "obsidian", "crying_obsidian", "crying_obsidian", 18, 28, 3),
    "void_ruin": ("void_rift", "columns", "purpur_pillar", "purpur_block", FROG, 8, 16, 8),
    "crystal_spire": ("crystal_forest", "spire", "amethyst_block", "purple_stained_glass", FROG, 10, 34, 2),
    "crystal_tree": ("crystal_forest", "tree", "stripped_pale_oak_wood", "cherry_leaves", FROG, 14, 26, -1),
    "crystal_ruin": ("crystal_forest", "columns", "quartz_pillar", "smooth_quartz", FROG, 5, 9, 14),
    "ice_spire": ("glacier_crown", "spire", "packed_ice", "blue_ice", "sea_lantern", 18, 52, 2),
    "ice_arch": ("glacier_crown", "arch", "blue_ice", "packed_ice", "sea_lantern", 12, 22, 5),
    "glow_mushroom": ("glowshroom_hollow", "mushroom", "mushroom_stem", "warped_wart_block", "shroomlight", 12, 30, -1),
    "purple_mushroom": ("glowshroom_hollow", "mushroom", "warped_hyphae", "purple_wool", FROG, 7, 16, 1),
    "titan_ribs": ("titan_boneyard", "ribs", "bone_block", "bone_block", "bone_block", 14, 24, 4),
    "titan_fang": ("titan_boneyard", "spire", "bone_block", "calcite", "smooth_sandstone", 12, 30, 5),
    "titan_ruin": ("titan_boneyard", "columns", "cut_sandstone", "smooth_sandstone", "ochre_froglight", 6, 12, 10),
    "sunken_temple": ("sunken_kingdom", "columns", "quartz_pillar", "prismarine_bricks", "sea_lantern", 10, 18, 2),
    "sunken_arch": ("sunken_kingdom", "arch", "dark_prismarine", "prismarine_bricks", "sea_lantern", 12, 26, 4),
    "sunken_tower": ("sunken_kingdom", "spire", "prismarine", "dark_prismarine", "sea_lantern", 24, 46, 7),
    "storm_needle": ("storm_reef", "spire", "deepslate", "tuff", "sea_lantern", 34, 62, 2),
    "storm_arch": ("storm_reef", "arch", "tuff", "deepslate", "sea_lantern", 28, 42, 5),
}

ALL_LANDMARKS = LANDMARKS | realms.LANDMARKS
SEA = {"sunken_kingdom", "storm_reef"} | {r.id for r in realms.REALMS if r.climate == "sea"}
ORES = ("dirt gravel granite_upper granite_lower diorite_upper diorite_lower andesite_upper andesite_lower tuff coal_upper coal_lower iron_upper "
        "iron_middle iron_small gold gold_lower redstone redstone_lower diamond diamond_medium diamond_large diamond_buried lapis lapis_buried copper")
MONSTERS = {"spider": (100, 4), "zombie": (95, 4), "skeleton": (100, 4), "creeper": (100, 4), "slime": (100, 4), "enderman": (10, 4), "witch": (5, 1)}
MORE_MONSTERS = {"glacier_crown": {"stray": (320, 4)}, "titan_boneyard": {"husk": (320, 4)}, "mist_marsh": {"bogged": (120, 4)},
                 "void_rift": {"enderman": (120, 4)}, "echo_canyon": {"husk": (80, 4)}}
TAGS = {
    "is_overworld": list(BIOMES),
    "is_ocean": ["storm_reef", "sunken_kingdom"],
    "is_forest": ["elder_grove", "crystal_forest"],
    "is_mountain": ["glacier_crown"],
    "allows_surface_slime_spawns": ["mist_marsh"],
    "spawns_snow_foxes": ["glacier_crown"],
    "without_wandering_trader_spawns": ["void_rift"],
}
# Normal biomes in which Minecraft would not build villages. Without them there would be none on high levels.
VILLAGES = {"desert": "badlands", "snowy": "ice_spikes", "taiga": "old_growth_pine_taiga old_growth_spruce_taiga windswept_forest"}
# In chunks, the same values as in RareBiomeMap.java.
SPACING, SEPARATION, SALT = 64, 48, 771204331


CAVES = {r.id for r in realms.REALMS if r.climate == "cave"}


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n")


def mc(names):
    return ["minecraft:" + n for n in names.split()]


def block(name):
    """Such as lantern[hanging=true]."""
    name, _, properties = name.rstrip("]").partition("[")
    return {"Name": name if ":" in name else "minecraft:" + name} | ({"Properties": dict(p.split("=") for p in properties.split(","))} if properties else {})


def spawners(biome):
    def entry(kind, weight, low, high):
        return {"type": "minecraft:" + kind, "weight": weight, "minCount": low, "maxCount": high}
    result = {c: [] for c in ("ambient", "axolotls", "creature", "misc", "monster", "underground_water_creature", "water_ambient", "water_creature")}
    result["ambient"] = [entry("bat", 10, 8, 8)]
    result["underground_water_creature"] = [entry("glow_squid", 10, 4, 6)]
    result["monster"] = [entry(k, w, min(n, 4), n) for k, (w, n) in (MONSTERS | MORE_MONSTERS.get(biome, {})).items()]
    if biome in SEA:
        result["monster"].append(entry("drowned", 5, 1, 1))
        result["water_ambient"] = [entry("tropical_fish" if biome == "sunken_kingdom" else "cod", 10, 3, 6)]
        result["water_creature"] = [entry("squid", 2, 1, 4), entry("dolphin", 2, 1, 2)]
    return result


def biome_file(name):
    temperature, rain, _, colors, particle, plants, extra = (BIOMES | realms.BIOMES)[name]
    sky, fog, water, water_fog, grass, foliage = ("#" + c for c in colors.split())
    attributes = {
        "minecraft:audio/background_music": {"default": {"min_delay": 6000, "max_delay": 14000, "sound": "minecraft:music.game"}},
        "minecraft:visual/sky_color": sky, "minecraft:visual/fog_color": fog, "minecraft:visual/water_fog_color": water_fog,
    }
    attributes |= {"minecraft:visual/" + k: v for k, v in extra.items()}
    if particle:
        attributes["minecraft:visual/ambient_particles"] = [{"particle": {"type": "minecraft:" + particle[0]}, "probability": particle[1]}]
    landmarks = ["crystalbound:" + n for n, l in ALL_LANDMARKS.items() if l[0] == name]
    return {
        "attributes": attributes,
        "carvers": mc("cave cave_extra_underground canyon"),
        "downfall": .8 if rain else 0,
        "effects": {"water_color": water, "grass_color": grass, "foliage_color": foliage, "dry_foliage_color": foliage},
        "features": [
            [], mc("lake_lava_underground"), mc("amethyst_geode"), mc("monster_room monster_room_deep"), landmarks, [],
            mc(" ".join("ore_" + o for o in ORES.split()) + " underwater_magma disk_sand disk_clay disk_gravel"),
            [], mc("spring_water spring_lava"), mc(("glow_lichen " + plants).strip()), mc("freeze_top_layer"),
        ],
        "has_precipitation": rain,
        "spawn_costs": {},
        "spawners": spawners(name),
        "temperature": temperature,
    }


def main():
    for name in BIOMES | realms.BIOMES:
        write(DATA / f"worldgen/biome/{name}.json", biome_file(name))
    for name in BIOMES:
        write(DATA / f"worldgen/structure/{name}_arena.json", {
            "type": "crystalbound:arena", "arena": name, "biomes": "crystalbound:" + name, "step": "surface_structures",
            # Nothing but the boss should disturb a fight.
            "spawn_overrides": {"monster": {"bounding_box": "full", "spawns": []}}})
    write(DATA / "worldgen/structure_set/arenas.json", {
        "placement": {"type": "minecraft:random_spread", "spacing": SPACING, "separation": SEPARATION, "salt": SALT},
        "structures": [{"structure": f"crystalbound:{name}_arena", "weight": 1} for name in BIOMES]})
    for name, (home, shape, first, second, light, low, high, chance) in ALL_LANDMARKS.items():
        write(DATA / f"worldgen/configured_feature/{name}.json", {"type": "crystalbound:landmark", "config": {
            "shape": shape, "main": block(first), "second": block(second), "light": block(light), "min": low, "max": high}})
        chance = rarity.chance(name, chance)
        often = {"type": "minecraft:rarity_filter", "chance": chance} if chance > 0 else {"type": "minecraft:count", "count": -chance}
        where = [{"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR_WG"}]
        if home in CAVES:
            # Any height, then down to the floor of the cave
            where = [{"type": "minecraft:height_range", "height": {"type": "minecraft:uniform", "min_inclusive": {"above_bottom": 8}, "max_inclusive": {"absolute": 80}}},
                     {"type": "minecraft:environment_scan", "direction_of_search": "down", "max_steps": 12, "target_condition": {"type": "minecraft:solid"},
                      "allowed_search_condition": {"type": "minecraft:matching_block_tag", "tag": "minecraft:air"}},
                     {"type": "minecraft:random_offset", "xz_spread": 0, "y_spread": 1}]
        write(DATA / f"worldgen/placed_feature/{name}.json", {"feature": "crystalbound:" + name, "placement": [
            often, {"type": "minecraft:in_square"}, *where, {"type": "minecraft:biome"}]})
    for tag, names in TAGS.items():
        write(RES / f"data/minecraft/tags/worldgen/biome/{tag}.json", {"values": ["crystalbound:" + n for n in names + [r.id for r in realms.REALMS if tag == "is_overworld" or tag in r.tags.split()] + ["thornwall"] * (tag == "is_overworld")]})
    for kind, names in VILLAGES.items():
        write(RES / f"data/minecraft/tags/worldgen/biome/has_structure/village_{kind}.json", {"values": mc(names)})
    write(DATA / "biome_danger/rare.json", {"crystalbound:" + n: b[2] for n, b in (BIOMES | realms.BIOMES).items()})
    write(DATA / "biome_level/crystalbound.json", {"crystalbound:" + r.id: {"climate": r.climate, "levels": list(r.level), **({"zone": "warm mild cold"} if r.climate == "sea" else {})} for r in realms.REALMS})
    lang_file = RES / "assets/crystalbound/lang/en_us.json"
    lang = json.loads(lang_file.read_text())
    lang |= {f"biome.crystalbound.{n}": n.replace("_", " ").title() for n in BIOMES | realms.BIOMES}
    write(lang_file, lang)
    print(len(BIOMES | realms.BIOMES), "biomes,", len(ALL_LANDMARKS), "landmarks")


if __name__ == "__main__":
    main()
