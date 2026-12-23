"""The data of the three cities: the land of Thornwall, the looks of the people, goods and screens, and all texts.

    python3 tools/cities.py

The cities themselves are drawn in Java, see the package city.plan.
"""
import json
from pathlib import Path

RES = Path(__file__).parent.parent / "src/main/resources"
ASSETS = RES / "assets/crystalbound"
DATA = RES / "data/crystalbound"

ORES = ["dirt", "gravel", "granite_upper", "granite_lower", "diorite_upper", "diorite_lower", "andesite_upper", "andesite_lower", "tuff", "coal_upper", "coal_lower", "iron_upper", "iron_middle",
        "iron_small", "gold", "gold_lower", "redstone", "redstone_lower", "diamond", "diamond_medium", "diamond_large", "diamond_buried", "lapis", "lapis_buried", "copper"]


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n")


def biome():
    """Thornwall lies in fog. Nothing grows here by itself and no monsters appear, the plan of the city has everything."""
    write(DATA / "worldgen/biome/thornwall.json", {
        "attributes": {
            "minecraft:visual/sky_color": "#8fb0c8",
            "minecraft:visual/fog_color": "#c4d2d8",
            "minecraft:visual/fog_start_distance": 24.0,
            "minecraft:visual/fog_end_distance": 300.0,
            "minecraft:visual/sky_fog_end_distance": 340.0,
        },
        "carvers": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"],
        "downfall": 0.8,
        "effects": {"water_color": "#3f6fa8", "grass_color": "#6f9a55", "foliage_color": "#5f8f4a", "dry_foliage_color": "#8f7a4a"},
        "features": [[], ["minecraft:lake_lava_underground"], ["minecraft:amethyst_geode"], ["minecraft:monster_room", "minecraft:monster_room_deep"], [], [],
                     ["minecraft:ore_" + ore for ore in ORES], [], [], [], []],
        "has_precipitation": True,
        "spawn_costs": {},
        "spawners": {"ambient": [], "axolotls": [], "creature": [], "misc": [], "monster": [], "underground_water_creature": [], "water_ambient": [], "water_creature": []},
        "temperature": 0.5,
    })


TEXTS = {
    "biome.crystalbound.thornwall": "Thornwall",
    "city.crystalbound.cairnhold": "Cairnhold",
    "city.crystalbound.thornwall": "Thornwall",
    "city.crystalbound.bellmere": "Bellmere",
}


def main():
    biome()
    lang_file = ASSETS / "lang/en_us.json"
    write(lang_file, json.loads(lang_file.read_text()) | TEXTS)
    print(len(TEXTS), "texts")


if __name__ == "__main__":
    main()
