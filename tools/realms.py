"""The new biomes, everything about them in one place: climate, ground, plants, landmarks, the five companions that live only there, their parts and
what can be made of them. pals.py, loot.py, gear.py, sigils.py and biomes.py read it. The models are in realm_models.py.

To add a biome: one entry in REALMS and five models. Then run pals.py, sigils.py and biomes.py.
"""
import json
import math
from dataclasses import dataclass, field


@dataclass
class Kind:
    """One of the five companions. The first two give a weapon each, the next two the armour, the last one is the Alpha and gives an accessory."""
    id: str
    element: str
    role: str
    health: int
    attack: int
    speed: float
    abilities: str
    part: str
    title: str
    secondary: str
    color: tuple
    shape: object
    flags: str = ""


@dataclass
class Realm:
    id: str
    level: tuple
    climate: str
    material: tuple  # id, name, colour, picture
    look: tuple  # as in biomes.BIOMES: temperature, rain, colours, particle, plants, extra attributes
    ground: dict
    landmarks: dict
    kinds: list
    weapons: list  # id, name, kind, what it does, colours, extra pixels
    armor: tuple  # id, name, bonus, colours
    accessory: tuple  # id, name, what it does, colours, picture
    shields: dict = field(default_factory=dict)  # id: name, kind, number of the companion, what it does, colours, sign
    boss: str = ""  # its sigil is made of the parts of this biome
    tags: str = ""

    @property
    def name(self):
        return self.id.replace("_", " ").title()


# ---- Pictures: a function says which colour is at a place seen from the middle, see gear.drawn ----
def lit(x, y):
    return "h" if x + y < -4 else "d" if x + y > 4 else "b"


def ball(x, y, r):
    return x * x + y * y < r * r


def flame(x, y, wide=3.6):
    """A drop with the point up, from y -7 to y 5."""
    if -7 < y < 5:
        w = wide * (1 - ((y - 2) / 3.4) ** 2) ** .5 if y > 2 else wide * ((y + 7) / 9) ** .9
        if abs(x) < w:
            return "w" if abs(x) < w - 2 and y > 0 else "h" if abs(x) < w - 1 else "b"


PICTURES = {
    "whisper_seed": lambda x, y: "w" if y < -2 and abs(abs(x) - (-2 - y) * .9) < .8 or abs(x) < .6 and y < 1 else lit(x, y) if (x / 2.4) ** 2 + ((y - 3.4) / 3.4) ** 2 < 1 else None,
    "lantern_amber": lambda x, y: ("w" if ball(x + 1.5, y + 1, 1.3) else "h" if ball(x, y - 1, 2.6) else lit(x, y)) if (x / 4.8) ** 2 + ((y - .6) / (6.4 if y < 0 else 5)) ** 2 < 1 else None,
    "fen_wax": lambda x, y: lit(x, y) if (x / 6) ** 2 + ((y + 1) / 3.8) ** 2 < 1 or abs(x + 3) < 1 and 0 < y < 5.6 or abs(x - 1) < 1 and 0 < y < 4 or abs(x - 4) < 1 and 0 < y < 6.6 else None,
    "drift_parasol": lambda x, y: ("w" if int(x * 2 + 40) % 5 == 0 else lit(x, y + 3)) if x * x + (y - 0) ** 2 < 44 and y < -1 else "h" if y < .4 and abs(abs(x) - 3) < 3 and int(x + 20) % 3 == 0 else "d" if abs(x) < .6 and y < 6.6 else None,
    "gossip_tongue": lambda x, y: ("d" if abs(x + y * .2) < .7 and y > -3 else lit(x, y)) if abs(x + y * .2) < (2.6 if y < 2 else 2.6 + (y - 2) * .3) and -6.4 < y < 5 and not (y > 3.4 and abs(x + 1) < .8) else None,
    "blade_ear": lambda x, y: ("w" if abs(x + y) < .8 else "h" if x + y < 0 else "b") if abs(x + y) < 2.8 * (1 - (abs(x - y) / 13) ** 2) and abs(x - y) < 13 else None,
    "living_loam": lambda x, y: "G" if y < -.4 and (abs(x) < .6 or (abs(x) - 2) ** 2 + (y + 4.5) ** 2 * 1.6 < 3.4) else ("d" if (int(x * 2 + 30) * 7 + int(y * 2 + 30) * 5) % 9 < 2 else lit(x, y - 3)) if (x / 6) ** 2 + ((y - 3) / 3.6) ** 2 < 1 else None,
    "mothers_breath": lambda x, y: "w" if ball(x, y, 1.6) else ("h" if ((x * x + y * y) ** .5 * 1.1 - math.atan2(y, x)) % 3.1416 < 1.3 else "b") if ball(x, y, 6.2) else None,
    "wick_core": lambda x, y: flame(x * 1.25, y + 1.4) if y < 2.4 and flame(x * 1.25, y + 1.4) else "e" if abs(x) < .8 and y < 4 else lit(x, y - 4) if 2.4 < y < 6.6 and abs(x) < 3.4 else None,
    "carved_mask": lambda x, y: ("o" if (abs(x) - 2.4) ** 2 + (y + .6) ** 2 < 1.8 or abs(y - 3.6) < .7 and abs(x) < 2 else "G" if abs(abs(x) - 2.4) < .7 and y > 1 or abs(x) < .7 and y < -3 else lit(x, y)) if (x / 5) ** 2 + (y / 6.8) ** 2 < 1 else None,
    "spark_belly": lambda x, y: "e" if abs(x) < 2 and -7 < y < -4.6 else ("G" if (int(x + 20) * 5 + int(y + 20) * 7) % 11 < 3 else "h" if x + y < -4 else "b") if ball(x, y - 1, 5.6) else None,
    "moss_visor": lambda x, y: ("o" if abs(y) < .8 and abs(x) > .8 else "G" if y < -3.4 + abs(x) * .3 or (int(x + 20) * 3 + int(y + 20) * 5) % 13 < 2 else lit(x, y)) if abs(x) < 5.4 - max(0, y) * .5 and -6 < y < 6 else None,
    "first_lantern": lambda x, y: "e" if abs(((x * x + (y + 5) ** 2) ** .5) - 1.8) < .7 and y < -4 or -4 < y < -2.6 and abs(x) < 4 or 4.6 < y < 6.4 and abs(x) < 4.4 else ("w" if abs(x) < 1 and 0 < y < 3 else "h" if abs(x) < 2.2 else "b") if -2.6 <= y <= 4.6 and abs(x) < 3.6 else None,
    "soft_wax_hand": lambda x, y: lit(x, y) if abs(x) < 3.6 and -.6 < y < 4.6 or y <= -.6 and any(abs(x - a) < .8 and y > b for a, b in ((-3, -3.6), (-1, -6), (1, -5.4), (3, -3))) or 3.6 <= x < 6.4 and abs(y - 5 + x) < 1.4 or
        y >= 4.6 and any(abs(x - a) < .8 and y < b for a, b in ((-2.6, 7), (0, 5.8), (2.2, 6.6))) else None,
    "false_flame": lambda x, y: flame(x + (y * .25 if y < 0 else 0), y, 4.8),
    "drowned_clapper": lambda x, y: lit(x * 1.6, y * 1.6 - 6) if ball(x, y - 3.4, 3.4) else "w" if (abs(x) - 0) ** 2 + (y + 5) ** 2 < 4.4 and (x * x + (y + 5) ** 2) > .9 else "d" if abs(x) < .9 and -3.4 < y < 2 else None,
    "reed_hex": lambda x, y: "G" if abs(y - 1) < 1 and abs(x) < 2.6 else ("e" if -6.4 < y < -2.4 and int(x * 1.2 + 30) % 3 == 0 else lit(x, y)) if abs(x) < 1.6 + abs(y - 1) * .5 and -6.6 < y < 6.4 and int((x / (1 + abs(y - 1) * .16)) + 30) % 2 == 0 else None,
    "eternal_wick": lambda x, y: flame(x * 1.4, y * 1.3 + 3) if y < -1.4 and flame(x * 1.4, y * 1.3 + 3) else "o" if abs(x) < .6 and y < 0 and y > -3 else "h" if abs(x + 1.6) < .8 and 0 <= y < 4 else lit(x, y - 3) if abs(x) < 2.8 and 0 <= y < 6.4 else None,
    "wish_locket": lambda x, y: "T" if y < -1 and abs(abs(x) - (6 - (y + 7) * .7)) < .8 else ("G" if ball(x, y - 2.6, 1.6) else "t" if not ball(x, y - 2.6, 3.4) else lit(x, y - 2)) if ball(x, y - 2.6, 4.4) else None,
    "guiding_lamp": lambda x, y: "T" if abs((x * x + (y + 3) ** 2) ** .5 - 3.6) < .7 and y < -3 else "t" if -3 <= y < -1.6 and abs(x) < 4.6 or 4.6 < y < 6.4 and abs(x) < 5 else ("w" if abs(x) + abs(y - 1.6) < 1.6 else "G" if abs(x) + abs(y - 1.6) < 3 else "h") if -1.6 <= y <= 4.6 and abs(x) < 3.8 else None,
    "vigil_candle": lambda x, y: ("G" if y < -1 else "w") if flame(x * 1.6, y * 1.4 + 3.4) and y < -.4 else "b" if abs(x) < 2 and -.4 <= y < 3 else "t" if 3 <= y < 4.2 and abs(x) < 5.6 else "T" if 4.2 <= y < 6 and abs(x) < 3.6 or abs(((x - 5.6) ** 2 + (y - 4) ** 2) ** .5 - 1.6) < .6 else None,
}

GRASS, DIRT = "minecraft:grass_block", "minecraft:dirt"

REALMS = [
    Realm("whisperfield", (1, 4), "temperate", ("whisper_seed", "Whisper Seed", (196, 206, 184)),
          (.8, True, "a8d0e0 d4e4e4 5a9ab0 1c3c48 b4c8ba a4bca8", ("white_ash", .003), "patch_tall_grass_2 flower_plains patch_grass_plain", {}),
          {"top": GRASS, "under": DIRT, "patch": "minecraft:pale_moss_block"},
          {"giant_dandelion": ("dandelion", "bamboo_block", "white_wool", "pearlescent_froglight", 10, 20, 2), "drifting_seed": ("parasol", "birch_wood", "white_wool", "pearlescent_froglight", 14, 34, 2)},
          [Kind("pufflet", "plant", "swarm", 14, 3, .29, "pounce spore_cloud", "drift_parasol", "Drift Parasol", "silk", (214, 226, 220), None, "light"),
           Kind("gossipeep", "neutral", "disruptor", 18, 4, .3, "sonic_pulse gale", "gossip_tongue", "Gossip Tongue", "feather", (216, 90, 114), None, "light"),
           Kind("hushhare", "earth", "stalker", 20, 5, .34, "pounce rock_throw", "blade_ear", "Blade Ear", "hide", (150, 186, 160), None),
           Kind("loamling", "earth", "charger", 32, 5, .23, "ram ground_slam", "living_loam", "Living Loam", "claw", (120, 82, 52), None),
           Kind("windmother", "plant", "alpha", 44, 7, .26, "gale root_snare", "mothers_breath", "Mother's Breath", "silk", (178, 212, 204), None, "light")],
          [("parasol_saber", "Parasol Saber", "sword", "Every third hit lifts the enemy into the air", ((196, 214, 206), (112, 150, 110), (255, 255, 255)), "9 6 w,10 7 w,8 5 w,5 8 w,6 9 w"),
           ("rumor_bow", "Rumor Bow", "bow", "Arrows jump on to one enemy beside the target", ((122, 98, 154), (240, 184, 62), (232, 110, 134)), "")],
          ("whisper", "Whisper Set", "5% faster on grass", ((168, 190, 176), (112, 140, 104), (240, 250, 236))),
          ("wish_locket", "Wish Locket", "5% more experience", ((188, 214, 204), (222, 198, 120), (250, 255, 250)))),
    Realm("lanternwood", (2, 6), "temperate", ("lantern_amber", "Lantern Amber", (238, 158, 48)),
          (.7, True, "3e3a62 6e5870 3a5a7a 141c30 4c7046 5a7a3c", ("firefly", .002), "dark_forest_vegetation forest_flowers flower_default patch_grass_forest patch_leaf_litter",
           # Dusk that does not end.
           {"sky_light_factor": .5, "sky_light_color": "#c8a8d8", "star_brightness": .55, "sunrise_sunset_color": "#66ff9a50", "fog_end_distance": 380.0}),
          {"top": GRASS, "under": DIRT, "patch": "minecraft:podzol"},
          {"lantern_tree": ("lantern_tree", "dark_oak_wood", "oak_leaves", "lantern[hanging=true]", 12, 22, -1), "lantern_elder": ("lantern_tree", "dark_oak_wood", "dark_oak_leaves", "lantern[hanging=true]", 24, 32, 5)},
          [Kind("wickwing", "fire", "flyer", 18, 4, .3, "ember_spit gale", "wick_core", "Wick Core", "silk", (255, 176, 60), None, "fire light"),
           Kind("barkmask", "plant", "breaker", 38, 6, .21, "ground_slam root_snare", "carved_mask", "Carved Mask", "sap", (222, 204, 160), None),
           Kind("glimmerimp", "lightning", "shooter", 20, 5, .28, "chain_spark static_burst", "spark_belly", "Spark Belly", "core_dust", (140, 176, 216), None),
           Kind("mossknight", "earth", "charger", 36, 6, .25, "ram rock_throw", "moss_visor", "Moss Visor", "shell", (134, 144, 140), None),
           Kind("lampbearer", "fire", "alpha", 48, 7, .28, "heat_wave ember_spit", "first_lantern", "First Lantern", "bone", (255, 196, 82), None, "fire")],
          [("wick_wand", "Wick Wand", "staff", "Its bolts set enemies on fire", ((240, 226, 190), (168, 112, 60), (255, 176, 48)), ""),
           ("masked_spear", "Masked Spear", "spear", "Every third stab hits twice", ((222, 204, 160), (184, 67, 46), (110, 160, 66)), "")],
          ("lantern", "Lantern Set", "You glow in the dark", ((92, 72, 104), (214, 150, 60), (255, 206, 96))),
          ("guiding_lamp", "Guiding Lamp", "Sparks fly towards chests nearby", ((255, 214, 120), (176, 128, 62), (255, 176, 48))),
          {"mask_buckler": ("Mask Buckler", "buckler", 1, "A perfect block blinds the attacker for three seconds", ((222, 204, 160), (92, 70, 50), (184, 67, 46)),
                            lambda x, y: "o" if (abs(x) - 1.9) ** 2 + (y + .6) ** 2 < 1.1 or abs(y - 2.4) < .6 and abs(x) < 1.6 else "G" if abs(x) < .7 and y < -1.6 or abs(abs(x) - 2) < .6 and y > .6 else None)},
          tags="is_forest"),
    Realm("candlefen", (4, 8), "wet", ("fen_wax", "Fen Wax", (232, 214, 168)),
          (.8, True, "8a8a6a a89c70 1e1a1c 0c0a0c 5e6a3c 66703e", ("small_flame", .0008), "patch_grass_normal patch_dead_bush patch_waterlily patch_sugar_cane_swamp patch_firefly_bush_swamp seagrass_swamp",
           {"fog_start_distance": 8.0, "fog_end_distance": 170.0, "sky_fog_end_distance": 200.0}),
          {"top": "minecraft:mud", "under": "minecraft:mud", "patch": GRASS, "pools": True},
          {"fen_candles": ("candles", "bone_block[axis=y]", "smooth_sandstone", "shroomlight", 7, 18, 1), "fen_pillar": ("candles", "bone_block[axis=y]", "smooth_sandstone", "ochre_froglight", 18, 30, 7)},
          [Kind("waxwalker", "fire", "breaker", 40, 7, .2, "ground_slam heat_wave", "soft_wax_hand", "Soft Wax Hand", "sap", (238, 216, 166), None, "fire"),
           Kind("fenlure", "water", "stalker", 24, 6, .31, "pounce water_jet", "false_flame", "False Flame", "hide", (150, 232, 120), None, "gills"),
           Kind("drownbell", "neutral", "disruptor", 28, 5, .25, "sonic_pulse void_blink", "drowned_clapper", "Drowned Clapper", "bone", (110, 142, 116), None, "gills"),
           Kind("reedwitch", "plant", "shooter", 24, 6, .26, "spore_cloud root_snare", "reed_hex", "Reed Hex", "silk", (150, 170, 86), None),
           Kind("wickfather", "fire", "alpha", 56, 8, .24, "heat_wave ground_slam", "eternal_wick", "Eternal Wick", "core_dust", (240, 222, 180), None, "fire")],
          [("candlebrand", "Candlebrand", "sword", "A heavy hit lights the blade: the next five hits burn", ((240, 224, 184), (120, 84, 50), (255, 160, 40)), "13 0 G,14 0 w,14 1 G,12 0 G,14 2 G"),
           ("lurebow", "Lurebow", "bow", "A fully drawn heavy shot lures enemies to where it hits", ((58, 82, 68), (122, 146, 88), (180, 240, 120)), "")],
          ("fenwalker", "Fenwalker Set", "Enemies notice you later", ((78, 88, 58), (150, 132, 88), (255, 190, 84))),
          ("vigil_candle", "Vigil Candle", "Shows hidden stalkers and traps nearby", ((240, 226, 190), (150, 118, 70), (255, 170, 50))),
          boss="gulgrath", tags="allows_surface_slime_spawns"),
]

ACCENTS = {"living_loam": (122, 184, 74), "carved_mask": (184, 67, 46), "spark_belly": (255, 228, 92), "moss_visor": (110, 150, 62), "reed_hex": (200, 70, 160)}
# In the form pals.py and biomes.py use for everything else. New companions have no dish, so no favourite food.
SPECIES = {k.id: (k.element, k.health, k.attack, k.speed, "", k.abilities, "land", k.flags) for r in REALMS for k in r.kinds}
EXTRAS = {k.id: (k.secondary, k.role) for r in REALMS for k in r.kinds}
HOMES = {"crystalbound:" + r.id: " ".join(k.id for k in r.kinds) for r in REALMS}
BIOMES = {r.id: (*r.look[:2], r.level[1], *r.look[2:]) for r in REALMS}
LANDMARKS = {name: (r.id, *data) for r in REALMS for name, data in r.landmarks.items()}
OWNER = {k.id: (r, k) for r in REALMS for k in r.kinds}


def tag(realm):
    return f"pristine/{realm.id}"


def essence(element):
    return "#crystalbound:essences" if element == "neutral" else f"crystalbound:{element}_essence"


def base(level):
    return "copper" if level <= 10 else "iron" if level <= 20 else "diamond" if level <= 35 else "netherite"


def pile(write, data, result, *ingredients, category="equipment"):
    """A recipe that takes more than one of an ingredient: the whole stack lies in one slot."""
    write(data / f"recipe/{result}.json", {"type": "crystalbound:pile", "category": category,
                                           "ingredients": [{"item": i if ":" in i else "crystalbound:" + i, "count": n} for i, n in ingredients],
                                           "result": {"id": "crystalbound:" + result, "count": 1}})


def paw(x, y):
    """A paw print on a piece of hide."""
    if abs(x) < 6 - abs(y) * .16 and abs(y) < 6 - abs(x) * .2:
        return "G" if (x / 2.6) ** 2 + ((y - 1.8) / 2) ** 2 < 1 or any((x - a) ** 2 + (y - b) ** 2 < 1.3 for a, b in ((-3, -1), (-1.2, -3), (1.2, -3), (3, -1))) else lit(x, y)


TEXTS = {
    "item.crystalbound.recipe_scroll.info": "Use it to learn all recipes of this biome",
    "item.crystalbound.alpha_trail": "Alpha Trail",
    "item.crystalbound.alpha_trail.info": "In one of the new biomes it leads to the Alpha there",
    "message.crystalbound.scroll_known": "You already know the recipes of the %s",
    "message.crystalbound.scroll_learned": "You learned all recipes of the %s!",
    "message.crystalbound.trail_nothing": "The trail is cold. No Alpha lives anywhere near here",
    "message.crystalbound.trail_biome": "The trail points to the %s, %s of here, about %s blocks away. Use it there",
    "message.crystalbound.trail_alpha": "The %s roams %s of here, %s blocks away!",
    "message.crystalbound.trail_no_place": "You lose the trail. Try again on open ground",
    **{"message.crystalbound.way." + w: w.replace("_", "-") for w in "north north_east east south_east south south_west west north_west".split()},
}
SCROLL = ["................", "..oooooooooo....", ".obbbbbbbbbbo...", ".obhhhhhhhhboo..", "..ohddhddhho.bo.", "...ohhhhhhho.bo.", "...ohdhdddhoooo.", "...ohhhhhhho....",
          "...oGGGGGGGo....", "...ohhhGwhho....", "...ohddhdhho....", "...ohhhhhhhooo..", "..oohhhhhhhbbbo.", ".obbbbbbbbbbbo..", "..ooooooooooo...", "................"]


def loot(write, assets, data, lang, item, sprite, tones):
    """Materials, parts and scrolls."""
    from gear import drawn
    accents = lambda name, color: dict(tones(color), G=ACCENTS.get(name, (255, 255, 255)), e=(104, 74, 50))
    pristine = []
    for r in REALMS:
        name, title, color = r.material
        sprite(f"item/{name}.png", drawn(PICTURES[name]), accents(name, color))
        item(assets, name)
        lang["item.crystalbound." + name] = title
        for k in r.kinds:
            rows = drawn(k.shape or PICTURES[k.part])
            sprite(f"item/{k.part}.png", rows, accents(k.part, k.color))
            item(assets, k.part)
            lang["item.crystalbound." + k.part] = k.title
            # A golden rim and two sparks tell the untouched one from the usual one.
            shiny = [list(row) for row in rows]
            for x, y in ((13, 1), (12, 2), (13, 2), (14, 2), (13, 3), (2, 13), (1, 12), (2, 12), (3, 12), (2, 11)):
                shiny[y][x] = "*"
            sprite(f"item/pristine_{k.part}.png", ["".join(row) for row in shiny], dict(accents(k.part, k.color), **{"o": (178, 122, 28), "*": (255, 236, 140)}))
            item(assets, "pristine_" + k.part)
            lang["item.crystalbound.pristine_" + k.part] = "Pristine " + k.title
        values = [f"crystalbound:pristine_{k.part}" for k in r.kinds]
        write(data / f"tags/item/{tag(r)}.json", {"values": values})
        pristine.append("#crystalbound:" + tag(r))
        scroll = r.id + "_scroll"
        sprite(f"item/{scroll}.png", SCROLL, dict(o=(92, 66, 40), b=(206, 172, 116), h=(238, 218, 172), d=(120, 92, 62), G=color, w=(255, 255, 255)))
        item(assets, scroll)
        lang[f"item.crystalbound.{scroll}"] = r.name + " Recipe Scroll"
        lang[f"pack.crystalbound.{r.id}"] = r.name
        lang[f"pack.crystalbound.{r.id}.info"] = f"Weapons, armor and an accessory from the {r.name}"
        write(data / f"recipe_packs/{r.id}.json", {"icon": "crystalbound:" + name, "level": r.level[0], "cost": 2, "recipes": ["crystalbound:" + g for g in gear_ids(r)]})
    sprite("item/alpha_trail.png", drawn(paw), dict(tones((206, 166, 108)), G=(188, 52, 44)))
    item(assets, "alpha_trail")
    lang |= TEXTS
    return pristine


def gear_ids(r):
    return [w[0] for w in r.weapons] + [f"{r.armor[0]}_{p}" for p in ("helmet", "chestplate", "leggings", "boots")] + [r.accessory[0]] + list(r.shields)


def recipes(write, data):
    for r in REALMS:
        metal, material = base(r.level[1]), r.material[0]
        first, second, third, fourth, alpha = r.kinds
        for (name, _, kind, *_), k in zip(r.weapons, (first, second)):
            basis = {"sword": f"minecraft:{metal}_sword", "spear": f"minecraft:{metal}_spear", "bow": "minecraft:bow", "staff": f"minecraft:{metal}_ingot" if metal != "diamond" else "minecraft:diamond"}[kind]
            pile(write, data, name, (k.part, 8), (material, 3), (k.secondary, 4), (essence(k.element), 8), (basis, 1))
        for k, slots, (part, mat, sec, ess) in ((third, ("helmet", "boots"), (5, 2, 3, 4)), (fourth, ("chestplate", "leggings"), (7, 3, 4, 6))):
            for slot in slots:
                pile(write, data, f"{r.armor[0]}_{slot}", (k.part, part), (material, mat), (k.secondary, sec), (essence(k.element), ess), (f"minecraft:{metal}_{slot}", 1))
        pile(write, data, r.accessory[0], (alpha.part, 3), (material, 4), (essence(alpha.element), 12), ("minecraft:gold_ingot", 1))
        for name, (_, _, number, *_) in r.shields.items():
            k = r.kinds[number]
            pile(write, data, name, (k.part, 6), (material, 3), (k.secondary, 4), (essence(k.element), 6), ("minecraft:shield", 1))


def registry(path):
    """What the mod itself has to know when it starts."""
    path.write_text(json.dumps([{"id": r.id, "material": r.material[0], "parts": [k.part for k in r.kinds], "gear": gear_ids(r), "boss": r.boss, "alpha": r.kinds[4].id,
                                 "ground": {"pools": False, **r.ground}} for r in REALMS], indent=2) + "\n")
