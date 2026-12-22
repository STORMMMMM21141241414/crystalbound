#!/usr/bin/env python3
"""Every companion in one place: values, abilities and biomes. Writes all assets and data files for them.

    python3 tools/make_textures.py && python3 tools/pals.py [overview.png]

A new species needs a model in pal_models.py, a line in SPECIES and its name in BIOMES.
"""
import json
import sys
from collections import Counter
from pathlib import Path

from PIL import Image, ImageDraw

from make_textures import EGG, sprite
from pal_models import ALL

RES = Path(__file__).parent.parent / "src/main/resources"
ASSETS, DATA = RES / "assets/crystalbound", RES / "data/crystalbound"

# Where a species lives decides how it moves and when it spawns, see Habitat.java.
LAND, WATER, CAVE, NETHER, END = "land", "water", "cave", "nether", "end"

# id: element, health, attack, speed, catch rate, favourite food, abilities, work, habitat, tags
SPECIES = {
    "embernewt": ("fire", 24, 5, .25, .6, "charcoal", "ember_spit heat_wave", {"smelting": 2}, LAND, "fire"),
    "mossbuck": ("plant", 36, 6, .23, .45, "apple", "ram root_snare", {"harvesting": 2}, LAND, ""),
    "sparkweasel": ("lightning", 18, 4, .32, .5, "sweet_berries", "lightning_leap chain_spark", {"transporting": 2}, LAND, ""),
    # grassland and forest
    "puffram": ("neutral", 28, 4, .23, .65, "wheat", "ram ground_slam", {"transporting": 1}, LAND, "cold"),
    "burrowl": ("earth", 18, 4, .28, .6, "rabbit", "rock_throw pounce", {"mining": 1}, LAND, "light"),
    "petalhare": ("plant", 16, 3, .33, .7, "carrot", "pounce root_snare", {"harvesting": 1}, LAND, "light"),
    "voltbee": ("lightning", 16, 4, .3, .6, "honey_bottle", "chain_spark pounce", {"generating": 1, "harvesting": 1}, LAND, "light"),
    "blossomoth": ("plant", 18, 4, .28, .55, "pink_petals", "spore_cloud gale", {"harvesting": 2}, LAND, "light"),
    "nutterling": ("plant", 16, 3, .32, .7, "pumpkin_seeds", "rock_throw pounce", {"harvesting": 1, "transporting": 1}, LAND, "light"),
    "thornhog": ("plant", 32, 6, .24, .5, "potato", "ram spore_cloud", {"harvesting": 1}, LAND, ""),
    "shadefox": ("neutral", 22, 6, .32, .45, "sweet_berries", "pounce void_blink", {"transporting": 2}, LAND, "light"),
    "bramblebear": ("plant", 46, 8, .23, .3, "honeycomb", "ground_slam root_snare", {"harvesting": 3}, LAND, ""),
    "gloomcap": ("plant", 26, 5, .22, .55, "red_mushroom", "spore_cloud root_snare", {"harvesting": 2}, LAND, ""),
    # cold
    "frostfang": ("water", 28, 6, .31, .45, "mutton", "frost_breath pounce", {"cooling": 2}, LAND, "cold"),
    "snowpuff": ("water", 24, 4, .23, .65, "cod", "frost_breath water_jet", {"cooling": 1, "transporting": 1}, WATER, "cold"),
    "glacierhorn": ("water", 56, 8, .2, .25, "hay_block", "ground_slam frost_breath", {"cooling": 3}, LAND, "cold"),
    "auroralynx": ("lightning", 26, 6, .33, .4, "salmon", "static_burst pounce", {"generating": 2}, LAND, "cold light"),
    # wet
    "mudgulp": ("earth", 34, 5, .22, .55, "slime_ball", "ground_slam water_jet", {"watering": 1}, WATER, ""),
    "bogcroc": ("water", 40, 8, .23, .35, "chicken", "tidal_wave pounce", {"watering": 2}, WATER, ""),
    "lilyturtle": ("plant", 34, 4, .19, .6, "seagrass", "root_snare water_jet", {"watering": 2, "harvesting": 1}, WATER, ""),
    "ripplotter": ("water", 22, 5, .29, .55, "salmon", "water_jet pounce", {"watering": 1, "transporting": 1}, WATER, ""),
    "tidegull": ("water", 18, 4, .3, .6, "cod", "gale water_jet", {"transporting": 1}, LAND, "light"),
    "coralclaw": ("water", 32, 6, .22, .5, "kelp", "ground_slam tidal_wave", {"mining": 1, "watering": 1}, WATER, ""),
    # dry
    "dunescuttle": ("earth", 28, 7, .27, .45, "spider_eye", "pounce spore_cloud", {"mining": 2}, LAND, ""),
    "cactling": ("plant", 26, 5, .23, .6, "cactus", "root_snare rock_throw", {"harvesting": 1}, LAND, ""),
    "dunecoil": ("earth", 26, 6, .27, .45, "rabbit", "pounce ground_slam", {"mining": 2}, LAND, ""),
    "mirajackal": ("fire", 24, 6, .32, .45, "gold_nugget", "ember_spit void_blink", {"smelting": 1, "transporting": 1}, LAND, "light"),
    "rockhorn": ("earth", 50, 8, .22, .3, "hay_block", "ram ground_slam", {"mining": 3}, LAND, ""),
    "zebrolt": ("lightning", 32, 5, .34, .45, "golden_carrot", "ram static_burst", {"generating": 2, "transporting": 1}, LAND, ""),
    "cindermane": ("fire", 38, 8, .29, .3, "beef", "heat_wave pounce", {"smelting": 3}, LAND, "fire"),
    # jungle and mountains
    "vinemonk": ("plant", 24, 5, .31, .5, "melon_slice", "root_snare rock_throw", {"harvesting": 2}, LAND, "light"),
    "stormacaw": ("lightning", 20, 5, .31, .5, "melon_seeds", "gale chain_spark", {"generating": 1, "transporting": 1}, LAND, "light"),
    "fernadon": ("plant", 34, 7, .31, .35, "fern", "pounce root_snare", {"harvesting": 2}, LAND, ""),
    "cragoat": ("earth", 30, 6, .27, .5, "wheat", "ram rock_throw", {"mining": 2}, LAND, "light cold"),
    "galehawk": ("lightning", 22, 6, .33, .4, "rabbit", "gale lightning_leap", {"transporting": 2}, LAND, "light cold"),
    "pebblit": ("earth", 36, 5, .21, .55, "amethyst_shard", "rock_throw ground_slam", {"mining": 2}, LAND, ""),
    # water
    "gillfin": ("water", 16, 4, .3, .7, "wheat_seeds", "water_jet pounce", {"watering": 1}, WATER, ""),
    "zapeel": ("lightning", 24, 6, .29, .45, "cod", "static_burst chain_spark", {"generating": 2}, WATER, ""),
    "jellume": ("water", 22, 5, .22, .55, "glow_ink_sac", "static_burst spore_cloud", {"watering": 1, "generating": 1}, WATER, "light"),
    "mantide": ("water", 32, 6, .3, .4, "tropical_fish", "tidal_wave water_jet", {"watering": 2, "transporting": 1}, WATER, ""),
    "kelpling": ("plant", 20, 4, .25, .6, "kelp", "root_snare water_jet", {"harvesting": 1, "watering": 1}, WATER, ""),
    "narwhisp": ("water", 40, 7, .27, .35, "salmon", "frost_breath ram", {"cooling": 2}, WATER, "cold"),
    "abyssangler": ("neutral", 36, 8, .25, .3, "ink_sac", "sonic_pulse pounce", {"generating": 1}, WATER, ""),
    # mushroom fields and caves
    "sporesnail": ("plant", 32, 4, .18, .6, "brown_mushroom", "spore_cloud root_snare", {"harvesting": 1}, LAND, ""),
    "lumisnail": ("water", 30, 4, .18, .6, "glow_lichen", "water_jet static_burst", {"watering": 1, "generating": 1}, CAVE, ""),
    "glowgeck": ("plant", 20, 4, .29, .6, "glow_berries", "spore_cloud pounce", {"harvesting": 2}, CAVE, "light"),
    "gembat": ("earth", 20, 5, .31, .5, "amethyst_shard", "sonic_pulse gale", {"mining": 1, "transporting": 1}, CAVE, "light"),
    "drillmole": ("earth", 32, 6, .25, .5, "beetroot", "ram rock_throw", {"mining": 3}, CAVE, ""),
    "dripstalker": ("earth", 34, 7, .27, .4, "spider_eye", "rock_throw pounce", {"mining": 2}, CAVE, ""),
    "echokit": ("neutral", 24, 6, .33, .4, "echo_shard", "sonic_pulse void_blink", {"transporting": 2}, CAVE, "light"),
    "wardling": ("neutral", 54, 9, .23, .2, "sculk", "sonic_pulse ground_slam", {"mining": 3}, CAVE, ""),
    # nether
    "magmaw": ("fire", 40, 8, .24, .35, "magma_cream", "heat_wave ground_slam", {"smelting": 3}, NETHER, "fire"),
    "ashwing": ("fire", 26, 6, .31, .45, "blaze_powder", "ember_spit gale", {"smelting": 1, "transporting": 2}, NETHER, "fire light"),
    "basalting": ("earth", 58, 9, .2, .25, "blackstone", "ground_slam rock_throw", {"mining": 3}, NETHER, "fire"),
    "cinderpuff": ("fire", 22, 5, .26, .55, "glowstone_dust", "ember_spit heat_wave", {"smelting": 2}, NETHER, "fire light"),
    "crimsprout": ("plant", 32, 6, .22, .5, "crimson_fungus", "spore_cloud root_snare", {"harvesting": 2}, NETHER, "fire"),
    "warpfawn": ("plant", 34, 6, .3, .4, "warped_fungus", "void_blink root_snare", {"harvesting": 2, "transporting": 1}, NETHER, "fire"),
    "soulisk": ("neutral", 32, 7, .27, .4, "bone", "ember_spit pounce", {"smelting": 2}, NETHER, "fire"),
    # the end
    "voidray": ("neutral", 36, 8, .32, .3, "phantom_membrane", "sonic_pulse gale", {"transporting": 3}, END, "light"),
    "enderpup": ("neutral", 28, 7, .33, .35, "ender_pearl", "void_blink pounce", {"transporting": 3}, END, "light"),
    "chorusprite": ("plant", 30, 6, .25, .45, "chorus_fruit", "spore_cloud void_blink", {"harvesting": 3}, END, ""),
    "starwisp": ("lightning", 24, 7, .3, .35, "glowstone_dust", "static_burst chain_spark", {"generating": 3}, END, "light"),
    "shulkite": ("earth", 52, 7, .19, .3, "popped_chorus_fruit", "rock_throw ground_slam", {"mining": 3}, END, ""),
}

# Every biome has four or five kinds. The ones of this mod, see biomes.py, are written with their namespace.
BIOMES = {
    "plains sunflower_plains": "sparkweasel puffram burrowl petalhare voltbee",
    "meadow cherry_grove": "puffram petalhare blossomoth voltbee",
    "flower_forest": "mossbuck petalhare blossomoth voltbee nutterling",
    "forest birch_forest old_growth_birch_forest": "mossbuck nutterling burrowl blossomoth thornhog",
    "dark_forest pale_garden": "mossbuck gloomcap shadefox thornhog burrowl",
    "taiga old_growth_pine_taiga old_growth_spruce_taiga windswept_forest": "mossbuck shadefox thornhog nutterling bramblebear",
    "snowy_plains ice_spikes snowy_taiga grove": "frostfang snowpuff glacierhorn auroralynx",
    "swamp mangrove_swamp": "mudgulp bogcroc gloomcap lilyturtle voltbee",
    "desert": "embernewt dunescuttle cactling dunecoil mirajackal",
    "badlands eroded_badlands wooded_badlands": "embernewt dunescuttle dunecoil mirajackal rockhorn",
    "savanna savanna_plateau windswept_savanna": "embernewt zebrolt rockhorn cindermane mirajackal",
    "jungle sparse_jungle": "vinemonk stormacaw fernadon mudgulp",
    "bamboo_jungle": "vinemonk stormacaw fernadon mudgulp bramblebear",
    "windswept_hills windswept_gravelly_hills stony_peaks": "sparkweasel cragoat galehawk pebblit",
    "snowy_slopes frozen_peaks jagged_peaks": "cragoat galehawk frostfang auroralynx",
    "beach stony_shore": "coralclaw tidegull lilyturtle pebblit",
    "snowy_beach": "snowpuff tidegull coralclaw frostfang",
    "river": "ripplotter gillfin lilyturtle zapeel",
    "frozen_river": "snowpuff ripplotter gillfin narwhisp",
    "warm_ocean lukewarm_ocean": "gillfin zapeel jellume coralclaw mantide",
    "ocean cold_ocean": "gillfin zapeel jellume mantide kelpling",
    "deep_lukewarm_ocean deep_ocean deep_cold_ocean": "zapeel jellume mantide kelpling abyssangler",
    "frozen_ocean": "narwhisp jellume mantide gillfin snowpuff",
    "deep_frozen_ocean": "narwhisp jellume mantide gillfin abyssangler",
    "mushroom_fields": "gloomcap mudgulp sporesnail pebblit blossomoth",
    "lush_caves": "glowgeck gembat lumisnail drillmole",
    "dripstone_caves": "gembat drillmole dripstalker lumisnail",
    "deep_dark": "echokit wardling gembat dripstalker",
    "nether_wastes basalt_deltas": "magmaw ashwing basalting cinderpuff",
    "crimson_forest": "crimsprout magmaw ashwing cinderpuff",
    "warped_forest": "warpfawn soulisk ashwing cinderpuff",
    "soul_sand_valley": "soulisk ashwing basalting cinderpuff",
    "the_end end_highlands end_midlands end_barrens small_end_islands": "voidray enderpup chorusprite starwisp shulkite",
    "crystalbound:ash_basin": "embernewt cindermane ashwing basalting cinderpuff",
    "crystalbound:mist_marsh": "mudgulp bogcroc lilyturtle gloomcap soulisk",
    "crystalbound:echo_canyon": "rockhorn echokit dunecoil galehawk zebrolt",
    "crystalbound:elder_grove": "mossbuck bramblebear fernadon thornhog blossomoth",
    "crystalbound:void_rift": "voidray enderpup chorusprite starwisp shulkite",
    "crystalbound:crystal_forest": "pebblit gembat starwisp petalhare shadefox",
    "crystalbound:glacier_crown": "glacierhorn frostfang auroralynx snowpuff",
    "crystalbound:glowshroom_hollow": "sporesnail glowgeck lumisnail warpfawn gloomcap",
    "crystalbound:titan_boneyard": "rockhorn dunescuttle mirajackal soulisk wardling",
    "crystalbound:sunken_kingdom": "mantide coralclaw jellume lilyturtle abyssangler",
    "crystalbound:storm_reef": "zapeel narwhisp jellume gillfin abyssangler",
}


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n")


def egg_colors(texture):
    """The two most common colours of the companion that differ clearly."""
    counts = Counter()
    for r, g, b, a in texture.get_flattened_data():
        if a:
            counts[(r // 24, g // 24, b // 24)] += 1
    colors = [tuple(c * 24 + 12 for c in key) for key, _ in counts.most_common()]
    base = colors[0]
    spot = max(colors[1:40], key=lambda c: sum(abs(x - y) for x, y in zip(c, base)) * counts[tuple(x // 24 for x in c)] ** 0.4)
    return base, spot


def main():
    homes = {}
    for biomes, species in BIOMES.items():
        kinds = species.split()
        assert 4 <= len(set(kinds)) == len(kinds) <= 5, biomes
        for biome in biomes.split():
            for kind in kinds:
                homes.setdefault(kind, []).append(biome if ":" in biome else "minecraft:" + biome)
    assert set(homes) == set(SPECIES) == set(ALL), set(homes) ^ set(SPECIES) | set(SPECIES) ^ set(ALL)

    lang_file = ASSETS / "lang/en_us.json"
    lang, registry, tags = json.loads(lang_file.read_text()), [], {}
    for name, (element, health, attack, speed, catch, food, abilities, work, habitat, flags) in SPECIES.items():
        model, texture = ALL[name], ASSETS / f"textures/entity/{name}.png"
        if model.boxes[0]["mat"]:
            model.paint().save(texture)
            base, spot = egg_colors(model.texture)

            def shade(f):
                return tuple(min(255, int(c * f)) for c in base)
            sprite(f"item/{name}_spawn_egg.png", EGG, dict(o=shade(.5), b=base, h=shade(1.35), d=shade(.75), s=spot))
        else:
            model.texture = Image.open(texture).convert("RGBA")
        write(ASSETS / f"pal_models/{name}.json", model.json())
        write(ASSETS / f"items/{name}_spawn_egg.json", {"model": {"type": "minecraft:model", "model": f"crystalbound:item/{name}_spawn_egg"}})
        write(ASSETS / f"models/item/{name}_spawn_egg.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"crystalbound:item/{name}_spawn_egg"}})
        write(DATA / f"pal_species/{name}.json", {"element": element, "health": health, "attack": attack, "speed": speed, "catch_rate": catch,
                                                 "favorite_food": "minecraft:" + food, "abilities": abilities.split(), "work": work})
        write(DATA / f"tags/worldgen/biome/spawns_{name}.json", {"values": sorted(homes[name])})
        lang[f"entity.crystalbound.{name}"] = name.capitalize()
        lang[f"item.crystalbound.{name}_spawn_egg"] = name.capitalize() + " Spawn Egg"
        width, height = model.hitbox()
        registry.append({"id": name, "width": width, "height": height, "habitat": habitat, "fire_immune": "fire" in flags})
        for flag, tag in (("light", "fall_damage_immune"), ("cold", "freeze_immune_entity_types")):
            if flag in flags:
                tags.setdefault(tag, []).append("crystalbound:" + name)
        if habitat == WATER:
            tags.setdefault("can_breathe_under_water", []).append("crystalbound:" + name)
    write(lang_file, lang)
    write(RES / "crystalbound_pals.json", registry)
    for tag, values in tags.items():
        write(RES / f"data/minecraft/tags/entity_type/{tag}.json", {"values": values})
    if len(sys.argv) > 1:
        overview(sys.argv[1])
    print(len(SPECIES), "companions in", sum(len(b.split()) for b in BIOMES), "biomes")


def overview(path, cell=200):
    """A poster: one row for every group of biomes."""
    rows = [(b.split(), s.split()) for b, s in BIOMES.items()]
    img = Image.new("RGB", (330 + 5 * cell, len(rows) * cell), (38, 44, 52))
    draw = ImageDraw.Draw(img)
    for y, (biomes, kinds) in enumerate(rows):
        if y % 2:
            draw.rectangle((0, y * cell, img.width, (y + 1) * cell - 1), fill=(47, 54, 64))
        for n, biome in enumerate(biomes):
            draw.text((18, y * cell + 20 + n * 28), biome.split(":")[-1].replace("_", " ").title(), fill=(240, 240, 240), font_size=21)
        for x, kind in enumerate(kinds):
            picture = ALL[kind].preview(cell - 34)
            img.paste(picture, (330 + x * cell + 17, y * cell + 4), picture)
            draw.text((330 + x * cell + cell // 2, y * cell + cell - 16), kind.capitalize(), fill=(255, 224, 150), font_size=18, anchor="mm")
    img.save(path)


if __name__ == "__main__":
    main()
