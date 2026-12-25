#!/usr/bin/env python3
"""Every companion in one place: values, abilities and biomes. Writes all assets and data files for them.

    python3 tools/make_textures.py && python3 tools/pals.py [overview.png]

A new species needs a model in pal_models.py, a line in SPECIES and its name in BIOMES. Those of the new biomes are in realms.py.
"""
import json
import sys
from collections import Counter
from pathlib import Path

from PIL import Image, ImageDraw

import loot
import realm_models  # noqa: F401, adds its models to ALL
import realms
from make_textures import EGG, sprite
from pal_models import ALL

RES = Path(__file__).parent.parent / "src/main/resources"
ASSETS, DATA = RES / "assets/crystalbound", RES / "data/crystalbound"

# Where a species lives decides how it moves and when it spawns, see Habitat.java.
LAND, WATER, CAVE, NETHER, END = "land", "water", "cave", "nether", "end"

# id: element, health, attack, speed, favourite food, abilities, habitat, tags. Loot, role and dish are in loot.py.
SPECIES = {
    "embernewt": ("fire", 24, 5, .25, "charcoal", "ember_spit heat_wave", LAND, "fire"),
    "mossbuck": ("plant", 36, 6, .23, "apple", "ram root_snare", LAND, ""),
    "sparkweasel": ("lightning", 18, 4, .32, "sweet_berries", "lightning_leap chain_spark", LAND, ""),
    # grassland and forest
    "puffram": ("neutral", 28, 4, .23, "wheat", "ram ground_slam", LAND, "cold"),
    "burrowl": ("earth", 18, 4, .28, "rabbit", "rock_throw pounce", LAND, "light"),
    "petalhare": ("plant", 16, 3, .33, "carrot", "pounce root_snare", LAND, "light"),
    "voltbee": ("lightning", 16, 4, .3, "honey_bottle", "chain_spark pounce", LAND, "light"),
    "blossomoth": ("plant", 18, 4, .28, "pink_petals", "spore_cloud gale", LAND, "light"),
    "nutterling": ("plant", 16, 3, .32, "pumpkin_seeds", "rock_throw pounce", LAND, "light"),
    "thornhog": ("plant", 32, 6, .24, "potato", "ram spore_cloud", LAND, ""),
    "shadefox": ("neutral", 22, 6, .32, "glow_berries", "pounce void_blink", LAND, "light"),
    "bramblebear": ("plant", 46, 8, .23, "honeycomb", "ground_slam root_snare", LAND, ""),
    "gloomcap": ("plant", 26, 5, .22, "red_mushroom", "spore_cloud root_snare", LAND, ""),
    # cold
    "frostfang": ("water", 28, 6, .31, "mutton", "frost_breath pounce", LAND, "cold"),
    "snowpuff": ("water", 24, 4, .23, "cod", "frost_breath water_jet", WATER, "cold"),
    "glacierhorn": ("water", 56, 8, .2, "hay_block", "ground_slam frost_breath", LAND, "cold"),
    "auroralynx": ("lightning", 26, 6, .33, "salmon", "static_burst pounce", LAND, "cold light"),
    # wet
    "mudgulp": ("earth", 34, 5, .22, "slime_ball", "ground_slam water_jet", WATER, ""),
    "bogcroc": ("water", 40, 8, .23, "chicken", "tidal_wave pounce", WATER, ""),
    "lilyturtle": ("plant", 34, 4, .19, "seagrass", "root_snare water_jet", WATER, ""),
    "ripplotter": ("water", 22, 5, .29, "salmon", "water_jet pounce", WATER, ""),
    "tidegull": ("water", 18, 4, .3, "dried_kelp", "gale water_jet", LAND, "light"),
    "coralclaw": ("water", 32, 6, .22, "kelp", "ground_slam tidal_wave", WATER, ""),
    # dry
    "dunescuttle": ("earth", 28, 7, .27, "spider_eye", "pounce spore_cloud", LAND, ""),
    "cactling": ("plant", 26, 5, .23, "cactus", "root_snare rock_throw", LAND, ""),
    "dunecoil": ("earth", 26, 6, .27, "rabbit", "pounce ground_slam", LAND, ""),
    "mirajackal": ("fire", 24, 6, .32, "gold_nugget", "ember_spit void_blink", LAND, "light"),
    "rockhorn": ("earth", 50, 8, .22, "hay_block", "ram ground_slam", LAND, ""),
    "zebrolt": ("lightning", 32, 5, .34, "golden_carrot", "ram static_burst", LAND, ""),
    "cindermane": ("fire", 38, 8, .29, "beef", "heat_wave pounce", LAND, "fire"),
    # jungle and mountains
    "vinemonk": ("plant", 24, 5, .31, "melon_slice", "root_snare rock_throw", LAND, "light"),
    "stormacaw": ("lightning", 20, 5, .31, "melon_seeds", "gale chain_spark", LAND, "light"),
    "fernadon": ("plant", 34, 7, .31, "fern", "pounce root_snare", LAND, ""),
    "cragoat": ("earth", 30, 6, .27, "wheat", "ram rock_throw", LAND, "light cold"),
    "galehawk": ("lightning", 22, 6, .33, "rabbit", "gale lightning_leap", LAND, "light cold"),
    "pebblit": ("earth", 36, 5, .21, "amethyst_shard", "rock_throw ground_slam", LAND, ""),
    # water
    "gillfin": ("water", 16, 4, .3, "wheat_seeds", "water_jet pounce", WATER, ""),
    "zapeel": ("lightning", 24, 6, .29, "cod", "static_burst chain_spark", WATER, ""),
    "jellume": ("water", 22, 5, .22, "glow_ink_sac", "static_burst spore_cloud", WATER, "light"),
    "mantide": ("water", 32, 6, .3, "tropical_fish", "tidal_wave water_jet", WATER, ""),
    "kelpling": ("plant", 20, 4, .25, "kelp", "root_snare water_jet", WATER, ""),
    "narwhisp": ("water", 40, 7, .27, "salmon", "frost_breath ram", WATER, "cold"),
    "abyssangler": ("neutral", 36, 8, .25, "ink_sac", "sonic_pulse pounce", WATER, ""),
    # mushroom fields and caves
    "sporesnail": ("plant", 32, 4, .18, "brown_mushroom", "spore_cloud root_snare", LAND, ""),
    "lumisnail": ("water", 30, 4, .18, "glow_lichen", "water_jet static_burst", CAVE, ""),
    "glowgeck": ("plant", 20, 4, .29, "glow_berries", "spore_cloud pounce", CAVE, "light"),
    "gembat": ("earth", 20, 5, .31, "amethyst_shard", "sonic_pulse gale", CAVE, "light"),
    "drillmole": ("earth", 32, 6, .25, "beetroot", "ram rock_throw", CAVE, ""),
    "dripstalker": ("earth", 34, 7, .27, "spider_eye", "rock_throw pounce", CAVE, ""),
    "echokit": ("neutral", 24, 6, .33, "echo_shard", "sonic_pulse void_blink", CAVE, "light"),
    "wardling": ("neutral", 54, 9, .23, "sculk", "sonic_pulse ground_slam", CAVE, ""),
    # nether
    "magmaw": ("fire", 40, 8, .24, "magma_cream", "heat_wave ground_slam", NETHER, "fire"),
    "ashwing": ("fire", 26, 6, .31, "blaze_powder", "ember_spit gale", NETHER, "fire light"),
    "basalting": ("earth", 58, 9, .2, "blackstone", "ground_slam rock_throw", NETHER, "fire"),
    "cinderpuff": ("fire", 22, 5, .26, "glowstone_dust", "ember_spit heat_wave", NETHER, "fire light"),
    "crimsprout": ("plant", 32, 6, .22, "crimson_fungus", "spore_cloud root_snare", NETHER, "fire"),
    "warpfawn": ("plant", 34, 6, .3, "warped_fungus", "void_blink root_snare", NETHER, "fire"),
    "soulisk": ("neutral", 32, 7, .27, "bone", "ember_spit pounce", NETHER, "fire"),
    # the end
    "voidray": ("neutral", 36, 8, .32, "phantom_membrane", "sonic_pulse gale", END, "light"),
    "enderpup": ("neutral", 28, 7, .33, "ender_pearl", "void_blink pounce", END, "light"),
    "chorusprite": ("plant", 30, 6, .25, "chorus_fruit", "spore_cloud void_blink", END, ""),
    "starwisp": ("lightning", 24, 7, .3, "glowstone_dust", "static_burst chain_spark", END, "light"),
    "shulkite": ("earth", 52, 7, .19, "popped_chorus_fruit", "rock_throw ground_slam", END, ""),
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
    # Of Incendium, if it is installed.
    "incendium:ash_barrens incendium:volcanic_deltas": "magmaw ashwing basalting cinderpuff",
    "incendium:infernal_dunes incendium:quartz_flats": "soulisk ashwing basalting cinderpuff",
    "incendium:inverted_forest incendium:weeping_valley": "crimsprout magmaw ashwing cinderpuff",
    "incendium:toxic_heap incendium:withered_forest": "warpfawn soulisk ashwing cinderpuff",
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

SPECIES |= realms.SPECIES
BIOMES |= realms.HOMES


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


# Those who look dangerous attack on their own, all others only defend themselves.
FIERCE = set("""
    abyssangler amberborn archivist_eel basalting bellowsaur bogcroc bramblebear cinderbull cindermane coalreaper countess_briar coventree
    crackwalker cuckoonight cutoutlaw doorwraith dripstalker dunecoil duneleviathan dunescuttle duskmare fangtree fenlure fluteworm
    frostfang frozen_hussar gardenmaw glasscorpion gorgonette grassserpent gullwraith halfking hexhand leafsamurai leviatide longshade
    magmaw meteorgolem mirecrone moorbanshee mournoak nightmarezzo orchardking ourobora panthergeist paradox rosevampire rustcantor
    scarecolossus sexton shedskin shipwraith soulisk spelunkhag spicewyrm stackskull stormroc sunken_idol the_unheard thornbeast
    thornsworn tidewolf tideshogun tinehound trenchwyrm undertwin urnborn veincrawler velvetwight volthydra vulturoyal weedtyrant
    winterwidow
""".split())


def main():
    homes = {}
    for biomes, species in BIOMES.items():
        kinds = species.split()
        assert 4 <= len(set(kinds)) == len(kinds) <= 5, biomes
        for biome in biomes.split():
            for kind in kinds:
                homes.setdefault(kind, []).append(biome if ":" in biome else "minecraft:" + biome)
    assert set(homes) == set(SPECIES) == set(ALL), set(homes) ^ set(SPECIES) | set(SPECIES) ^ set(ALL)

    extras = loot.EXTRAS | realms.EXTRAS
    lang_file = ASSETS / "lang/en_us.json"
    lang, registry, tags, colors = json.loads(lang_file.read_text()), [], {}, {}
    for name, (element, health, attack, speed, food, abilities, habitat, flags) in SPECIES.items():
        model, texture = ALL[name], ASSETS / f"textures/entity/{name}.png"
        if model.boxes[0]["mat"]:
            model.paint().save(texture)
            base, spot = egg_colors(model.texture)

            def shade(f):
                return tuple(min(255, int(c * f)) for c in base)
            sprite(f"item/{name}_spawn_egg.png", EGG, dict(o=shade(.5), b=base, h=shade(1.35), d=shade(.75), s=spot))
        else:
            model.texture = Image.open(texture).convert("RGBA")
        colors[name] = egg_colors(model.texture)
        write(ASSETS / f"pal_models/{name}.json", model.json())
        write(ASSETS / f"items/{name}_spawn_egg.json", {"model": {"type": "minecraft:model", "model": f"crystalbound:item/{name}_spawn_egg"}})
        write(ASSETS / f"models/item/{name}_spawn_egg.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"crystalbound:item/{name}_spawn_egg"}})
        write(DATA / f"pal_species/{name}.json", {"element": element, "health": health, "attack": attack, "speed": speed,
                                                 "role": extras[name][1], "secondary": extras[name][0], "abilities": abilities.split(),
                                                 **({"realm": realms.OWNER[name][0].id, "part": realms.OWNER[name][1].part} if name in realms.OWNER else {}),
                                                 **({"fierce": True} if name in FIERCE else {})})
        write(DATA / f"tags/worldgen/biome/spawns_{name}.json", {"values": [{"id": home, "required": False} if home.startswith("incendium:") else home for home in sorted(homes[name])]})
        lang[f"entity.crystalbound.{name}"] = name.replace("_", " ").title()
        lang[f"item.crystalbound.{name}_spawn_egg"] = name.replace("_", " ").title() + " Spawn Egg"
        width, height = model.hitbox()
        registry.append({"id": name, "width": width, "height": height, "habitat": habitat, "fire_immune": "fire" in flags,
                         "alpha": extras[name][1] == "alpha"})
        for flag, tag in (("light", "fall_damage_immune"), ("cold", "freeze_immune_entity_types")):
            if flag in flags:
                tags.setdefault(tag, []).append("crystalbound:" + name)
        if habitat == WATER or "gills" in flags:
            tags.setdefault("can_breathe_under_water", []).append("crystalbound:" + name)
    loot.generate(RES, SPECIES, colors, lang)
    write(lang_file, lang)
    write(RES / "crystalbound_pals.json", registry)
    realms.registry(RES / "crystalbound_realms.json")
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
            draw.text((330 + x * cell + cell // 2, y * cell + cell - 16), kind.replace("_", " ").title(), fill=(255, 224, 150), font_size=18, anchor="mm")
    img.save(path)


if __name__ == "__main__":
    main()
