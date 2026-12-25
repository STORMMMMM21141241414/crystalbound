"""What companions leave behind: essences, secondary materials and one dish or drink for every kind. Used by pals.py."""
import json
from pathlib import Path

import forge
import gear
import realms
import skills
from make_textures import sprite

ESSENCES = {"fire": (255, 112, 34), "plant": (98, 186, 64), "earth": (186, 132, 78), "lightning": (255, 214, 48), "water": (62, 150, 240)}
SECONDARY = {"hide": "Hide", "claw": "Claw", "shell": "Shell", "feather": "Wild Feather", "silk": "Silk", "bone": "Wild Bone",
             "sap": "Sap", "core_dust": "Core Dust"}

# id: secondary material, role, dish, food or drink, nutrition, effects as id:seconds:level
EXTRAS = {
    "embernewt": ("hide", "shooter", "Newtfire Skewer", "food", 6, "fire_resistance:120:1"),
    "mossbuck": ("bone", "charger", "Mossbuck Cider", "drink", 3, "regeneration:15:1"),
    "sparkweasel": ("hide", "stalker", "Static Jam", "food", 4, "speed:90:1"),
    "puffram": ("hide", "charger", "Cloud Bread", "food", 7, "slow_falling:60:1"),
    "burrowl": ("feather", "stalker", "Burrow Stew", "food", 8, "night_vision:180:1"),
    "petalhare": ("hide", "swarm", "Petal Salad", "food", 5, "jump_boost:120:1"),
    "voltbee": ("silk", "swarm", "Buzzing Mead", "drink", 3, "haste:90:1"),
    "blossomoth": ("silk", "disruptor", "Blossom Tea", "drink", 2, "regeneration:20:1"),
    "nutterling": ("claw", "shooter", "Roasted Nut Mix", "food", 6, "absorption:90:1"),
    "thornhog": ("hide", "charger", "Thorny Roast", "food", 9, "strength:45:1"),
    "shadefox": ("hide", "stalker", "Shade Berry Pie", "food", 6, "invisibility:30:1"),
    "bramblebear": ("claw", "breaker", "Bear Honeycake", "food", 10, "absorption:120:2"),
    "gloomcap": ("sap", "disruptor", "Gloomcap Soup", "food", 7, "night_vision:240:1"),
    "frostfang": ("claw", "stalker", "Frozen Cutlet", "food", 8, "speed:120:1"),
    "snowpuff": ("feather", "shooter", "Snow Sorbet", "food", 4, "resistance:40:1"),
    "glacierhorn": ("bone", "breaker", "Glacier Broth", "drink", 6, "resistance:90:1"),
    "auroralynx": ("hide", "stalker", "Aurora Punch", "drink", 3, "speed:60:2 night_vision:60:1"),
    "mudgulp": ("hide", "breaker", "Mud Pudding", "food", 7, "resistance:45:1"),
    "bogcroc": ("claw", "charger", "Bog Gumbo", "food", 9, "strength:60:1"),
    "lilyturtle": ("shell", "disruptor", "Lily Dumplings", "food", 6, "water_breathing:120:1"),
    "ripplotter": ("hide", "stalker", "Ripple Sashimi", "food", 5, "dolphins_grace:60:1"),
    "tidegull": ("feather", "flyer", "Gull Chowder", "food", 6, "slow_falling:90:1"),
    "coralclaw": ("claw", "breaker", "Coral Bisque", "food", 7, "water_breathing:180:1"),
    "dunescuttle": ("shell", "stalker", "Scorpion Crunch", "food", 5, "haste:120:1"),
    "cactling": ("sap", "shooter", "Cactus Cooler", "drink", 4, "absorption:60:1"),
    "dunecoil": ("hide", "stalker", "Coiled Flatbread", "food", 7, "jump_boost:150:1"),
    "mirajackal": ("hide", "disruptor", "Mirage Mocha", "drink", 2, "invisibility:45:1"),
    "rockhorn": ("bone", "charger", "Rockhorn Porridge", "food", 9, "resistance:75:1"),
    "zebrolt": ("hide", "charger", "Lightning Carrots", "food", 7, "speed:150:1"),
    "cindermane": ("claw", "charger", "Cinder Steak", "food", 10, "strength:75:1 fire_resistance:75:1"),
    "vinemonk": ("silk", "shooter", "Vine Smoothie", "drink", 5, "jump_boost:90:2"),
    "stormacaw": ("feather", "flyer", "Storm Seed Bar", "food", 5, "haste:150:1"),
    "fernadon": ("claw", "stalker", "Fern Risotto", "food", 8, "speed:100:1 jump_boost:100:1"),
    "cragoat": ("bone", "charger", "Crag Cheese", "food", 7, "jump_boost:180:1"),
    "galehawk": ("feather", "flyer", "Gale Tonic", "drink", 2, "slow_falling:120:1 speed:60:1"),
    "pebblit": ("shell", "breaker", "Rock Candy", "food", 4, "haste:75:2"),
    "gillfin": ("shell", "swarm", "Gillfin Crackers", "food", 5, "water_breathing:90:1"),
    "zapeel": ("hide", "stalker", "Eel Roll", "food", 7, "dolphins_grace:90:1"),
    "jellume": ("sap", "disruptor", "Glowing Jelly", "food", 4, "water_breathing:120:1 night_vision:120:1"),
    "mantide": ("hide", "charger", "Manta Fillet", "food", 8, "dolphins_grace:120:1"),
    "kelpling": ("sap", "disruptor", "Kelp Noodles", "food", 6, "water_breathing:150:1 regeneration:10:1"),
    "narwhisp": ("bone", "charger", "Narwhal Chai", "drink", 4, "conduit_power:60:1"),
    "abyssangler": ("claw", "stalker", "Abyssal Ink Pasta", "food", 9, "conduit_power:90:1"),
    "sporesnail": ("shell", "disruptor", "Spore Escargot", "food", 6, "regeneration:15:2"),
    "lumisnail": ("shell", "shooter", "Lumen Broth", "drink", 4, "night_vision:300:1"),
    "glowgeck": ("sap", "stalker", "Glowberry Tart", "food", 6, "night_vision:180:1 speed:60:1"),
    "gembat": ("core_dust", "flyer", "Gemstone Fizz", "drink", 2, "haste:60:2"),
    "drillmole": ("claw", "breaker", "Miner's Borscht", "food", 8, "haste:180:1"),
    "dripstalker": ("shell", "stalker", "Dripstone Soda", "drink", 3, "resistance:60:1 night_vision:90:1"),
    "echokit": ("core_dust", "stalker", "Echo Cocoa", "drink", 3, "invisibility:60:1 speed:60:1"),
    "wardling": ("bone", "breaker", "Sculk Goulash", "food", 10, "strength:90:1 resistance:60:1"),
    "magmaw": ("shell", "breaker", "Magma Chili", "food", 9, "fire_resistance:240:1 strength:45:1"),
    "ashwing": ("feather", "flyer", "Ash Espresso", "drink", 2, "fire_resistance:180:1 slow_falling:60:1"),
    "basalting": ("shell", "breaker", "Basalt Brew", "drink", 4, "resistance:45:2"),
    "cinderpuff": ("core_dust", "swarm", "Cinder Popcorn", "food", 5, "fire_resistance:180:1"),
    "crimsprout": ("sap", "disruptor", "Crimson Kimchi", "food", 7, "regeneration:20:1 fire_resistance:60:1"),
    "warpfawn": ("hide", "stalker", "Warped Truffles", "food", 7, "speed:90:2"),
    "soulisk": ("bone", "shooter", "Soul Marrow", "food", 8, "absorption:120:2 fire_resistance:60:1"),
    "voidray": ("silk", "flyer", "Void Cordial", "drink", 3, "slow_falling:240:1 strength:45:1"),
    "enderpup": ("claw", "stalker", "Pearl Milkshake", "drink", 4, "speed:60:2 invisibility:20:1"),
    "chorusprite": ("sap", "disruptor", "Chorus Souffle", "food", 7, "regeneration:15:2 slow_falling:60:1"),
    "starwisp": ("core_dust", "shooter", "Stardust Lemonade", "drink", 3, "haste:90:2 night_vision:90:1"),
    "shulkite": ("shell", "breaker", "Shulker Fondue", "food", 10, "resistance:60:2 absorption:60:1"),
}

ORB = ["....oooo....", "..oobbbboo..", ".obbhhbbbbo.", ".obhwhbbbdo.", "obbhhbbbbbdo", "obbbbbsbbbdo",
       "obbbbssbbbdo", "obbbbbsbbddo", ".obbbbbbddo.", ".oobbbbddoo.", "..oodddoo...", "....oooo...."]
MATERIALS = {
    "hide": ((150, 98, 58), ["oo........oo", "obo......obo", "obboooooobbo", ".obbbbhbbbo.", ".obbhbbbbbo.", ".obbbbbbdbo.", ".obbbbbbbbo.",
                             ".obdbbbbbdo.", "obbbbbbbdbbo", "obdooooooddo", "oo........oo"]),
    "claw": ((222, 214, 196), ["..ooo.......", ".obbhoo.....", ".obbbhho....", "..obbbbho...", "...obbbbho..", "....obbbbo..", ".....obbbo..",
                               ".....obbdo..", "......obdo..", "......obo...", ".......o...."]),
    "shell": ((216, 158, 128), ["....oooo....", "..oobhbboo..", ".obhbohbbbo.", ".obbobbobbo.", "obhbobbobbdo", "obbobbbbobdo", "obbobbbbobdo",
                                ".obbobbobdo.", "..obbbbbdo..", "...obbbdo...", "....oooo...."]),
    "feather": ((112, 168, 196), ["........ooo.", "......oohho.", ".....obhbho.", "....obbwbo..", "...obbwbbo..", "..obbwbbo...", "..obwbbo....",
                                  "..owbdo.....", "..woo.......", ".w..........", "w..........."]),
    "silk": ((236, 230, 246), ["...oooooo...", "..obhbbbdo..", ".oohhbbbdoo.", "..obbbbbdo..", "..ohbhbddo..", "..obbbbbdo..", "..ohhbbbdo..",
                               "..obbbbddo..", ".oobhbbbdoo.", "..obbbbddo..", "...oooooow..", "..........w."]),
    "bone": ((232, 224, 200), ["........oo..", ".......obho.", "......oobbho", ".....obbbbbo", "....obbbdoo.", "...obbbdo...", "..obbbdo....",
                               "oobbbdo.....", "obbbbo......", "obhbdo......", ".oobo.......", "...o........"]),
    "sap": ((226, 146, 40), [".....oo.....", ".....oo.....", "....obbo....", "....obbo....", "...obhbbo...", "...ohhbbo...", "..obhbbbdo..",
                             "..obwbbbdo..", "..obbbbbdo..", "..obbbbddo..", "...obbddo...", "....oooo...."]),
    "core_dust": ((176, 92, 222), ["............", ".....h......", "..h....b....", "......bhb...", "...b...b..h.", "..bhb.......", "...boooob...",
                                   "..oobhbboo..", ".obbbbhbbdo.", "obhbbbbbbbdo", "obbbbdbbbddo", ".oooooooooo."]),
}
SHARD = ["......oo....", ".....ohho...", "....ohwho...", "....ohhbo...", "...ohhbbo...", "...ohbbbo...", "..ohhbbdo...", "..ohbbbdo...",
         "..ohbbddo...", "...obbdo....", "...obddo....", "....oo......"]
BOWL = ["............", "....w..w....", "...w..w.....", "............", "..ssssssss..", ".ssSssssSss.", "oooooooooooo", "obhbbbbbbbdo", ".obbbbbbddo.",
        "..obbbbddo..", "...oooooo..."]
CUP = [".....oo.....", ".....cc.....", "....oggo....", "....ogGo....", "...oggggo...", "..ogsssGgo..", ".ogssSssGgo.", ".ogsSsssSgo.", ".ogssssssgo.",
       ".ogsssSssgo.", "..ogssssgo..", "...oooooo..."]
PLATE = ["............", "....ssss....", "..ssSsssss..", ".sSssssSsss.", ".sssssssSss.", ".ssSsssssss.", "osssssSssdso", "obhhbbbbbbbo", ".oobbbbbdoo.",
         "...oooooo..."]

STAFF = ["............ooo.", "...........obbho", "..........obwhbo", "..........obhbdo", ".........o.obdo.", "........ogo.oo..", ".......oeGo.....",
         "......oemo......", ".....oemo.......", "....oemo........", "...oemo.........", "..oemo..........", ".oemo...........", "oemo............", "omo.............", ".o.............."]


GEM = ["....gggg....", "..ggoooogg..", ".goobbbboog.", ".gobhhbbbog.", "gobhwhbbbbog", "gobhhbbbbbog", "gobbbbbsbbog", "gobbbbsssdog",
       ".gobbbsbdog.", ".goobbddoog.", "..ggoooogg..", "....gggg...."]
TONGUE = ["....oooo....", "...obbbbo...", "..obhbbbbo..", "..obhobbbo..", "..obbo.obo..", "...obbo.o...", "....obbo....", ".....obbo...", "......obbo..",
          "..oo..obbdo.", ".obboobbbdo.", "..obbbbbdo..", "...oooooo..."]
SPIKE = ["......oo....", ".....obho...", ".....obho...", "....obbhdo..", "....obbbdo..", "..o.obbbdo..", ".obo.obbdo..", ".obbobbbdo..", "..obbbbbdoo.",
         "..obbsbbbdbo", "...obbssbddo", "....oooooo.."]
SCALE = ["............", "...oooooo...", "..ohhbbbdo..", ".ohhbbbbbdo.", ".ohbbbbsbdo.", ".obbbbsbbdo.", ".obbbsbbbdo.", ".obbbbsbbdo.", "..obbbbsdo..",
         "...obbbdo...", "....obdo....", ".....oo....."]
VEIL = ["..oooooooo..", ".ohhbbbbbbo.", ".ohbbsbbbbo.", ".obbbbbbsbo.", ".obsbbbbbdo.", ".obbbbsbbdo.", ".obbbbbbbdo.", ".obdbsbbbdo.", ".oboobdobbo.",
        ".oo..oo.obo.", ".o...o...oo.", "............"]
# boss: core colour, core text, id of the material, its colour, shape and name. The same ids are in core/BossTrophy.
TROPHIES = {
    "bog": ((112, 150, 48), "Use it to open the fourth ability key", "bog_maw_tongue", (206, 92, 116), TONGUE, "Bog Maw Tongue"),
    "canyon": ((224, 122, 62), "Needed to learn Glide", "sounding_membrane", (232, 176, 128), VEIL, "Sounding Membrane"),
    "ash": ((214, 62, 28), "Needed to learn Meteor", "slag_crown_spike", (92, 74, 78), SPIKE, "Slag Crown Spike"),
    "spore": ((86, 200, 176), "Needed to learn Spore Field", "matron_veil", (178, 226, 214), VEIL, "Matron Veil"),
    "crystal": ((214, 118, 232), "Needed to learn Crystal Volley", "shardsilk", (226, 188, 246), None, "Shardsilk"),
    "titan": ((208, 190, 150), "Needed to learn Giant Strike", "titan_vertebra", (222, 210, 180), None, "Titan Vertebra"),
    "abyss": ((34, 116, 168), "Needed to learn Last Tide", "temple_shell", (78, 158, 164), None, "Temple Shell"),
    "glacier": ((138, 214, 246), "Needed to learn Ice Bastion", "glacier_ivory", (222, 238, 246), SPIKE, "Glacier Ivory"),
    "void": ((108, 52, 190), "Needed to learn Blink", "hollow_iris", (150, 72, 214), None, "Hollow Iris"),
    "sun": ((255, 196, 62), "Needed to learn Sunblade", "sun_feather", (255, 186, 74), None, "Sun Feather"),
    "storm": ((92, 116, 236), "Needed to learn Tempest", "storm_scale", (68, 78, 120), SCALE, "Storm Scale"),
}


def tint(color, f):
    return tuple(max(0, min(255, int(c * f + (40 if f > 1 else 0)))) for c in color)


def tones(color):
    return dict(o=tint(color, .38), b=color, h=tint(color, 1.12), d=tint(color, .72), w=(255, 255, 255), s=tint(color, 1.3))


def item(assets, name, parent="generated"):
    write(assets / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"crystalbound:item/{name}"}})
    write(assets / f"models/item/{name}.json", {"parent": "minecraft:item/" + parent, "textures": {"layer0": f"crystalbound:item/{name}"}})


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n")


def generate(res, species, colors, lang):
    """colors: the main colours of each kind, for the picture of its dish."""
    assets, data = res / "assets/crystalbound", res / "data/crystalbound"
    assert set(EXTRAS) | set(realms.EXTRAS) == set(species), (set(EXTRAS) | set(realms.EXTRAS)) ^ set(species)
    for name, color in ESSENCES.items():
        sprite(f"item/{name}_essence.png", ORB, tones(color))
        item(assets, f"{name}_essence")
        lang[f"item.crystalbound.{name}_essence"] = name.capitalize() + " Essence"
    for name, (color, rows) in MATERIALS.items():
        sprite(f"item/{name}.png", rows, tones(color))
        item(assets, name)
        lang[f"item.crystalbound.{name}"] = SECONDARY[name]
    for name, color in ESSENCES.items():
        sprite(f"item/{name}_staff.png", STAFF, dict(tones(color), e=(146, 104, 66), m=(104, 72, 46), g=(236, 196, 84), G=(180, 136, 48)))
        item(assets, f"{name}_staff", "handheld")
        lang[f"item.crystalbound.{name}_staff"] = name.capitalize() + " Staff"
        write(data / f"recipe/{name}_staff.json", {"type": "minecraft:crafting_shaped", "category": "equipment",
                                                   "key": {"E": f"crystalbound:{name}_essence", "C": "minecraft:copper_ingot", "S": "minecraft:stick"},
                                                   "pattern": ["EEE", "ECE", " S "], "result": {"id": f"crystalbound:{name}_staff", "count": 1}})
    write(data / "recipe_packs/staffs.json", {"icon": "crystalbound:fire_staff", "level": 5, "cost": 2, "recipes": ["crystalbound:*_staff"]})
    lang["pack.crystalbound.staffs"] = "Staffs"
    lang["pack.crystalbound.staffs.info"] = "Staffs that shoot the essence of an element"
    sprite("item/memory_shard.png", SHARD, dict(tones((104, 206, 214)), w=(255, 255, 255)))
    item(assets, "memory_shard")
    lang["item.crystalbound.memory_shard"] = "Memory Shard"
    shapes = {"shardsilk": MATERIALS["silk"][1], "titan_vertebra": MATERIALS["bone"][1], "temple_shell": MATERIALS["shell"][1], "hollow_iris": ORB,
              "sun_feather": MATERIALS["feather"][1]}
    for name, (color, info, material, tone, rows, title) in TROPHIES.items():
        sprite(f"item/{name}_core.png", GEM, dict(tones(color), g=(214, 178, 88)))
        item(assets, f"{name}_core")
        lang[f"item.crystalbound.{name}_core"] = name.capitalize() + " Core"
        lang[f"item.crystalbound.{name}_core.info"] = info
        sprite(f"item/{material}.png", rows or shapes[material], tones(tone))
        item(assets, material)
        lang[f"item.crystalbound.{material}"] = title
    pristine = realms.loot(write, assets, data, lang, item, sprite, tones)
    skills.lang(lang)
    forge.generate(write, assets, data, lang, item)
    gear.generate(write, assets, data, lang, item)
    write(data / "tags/item/parts.json", {"values": [f"crystalbound:{m}" for m in MATERIALS]})
    write(data / "tags/item/rare_parts.json", {"values": [f"crystalbound:{trophy[2]}" for trophy in TROPHIES.values()] + pristine})
    write(data / "tags/item/essences.json", {"values": [f"crystalbound:{e}_essence" for e in ESSENCES]})

    dishes, seen = [], set()
    for name, (material, role, title, kind, nutrition, effects) in EXTRAS.items():
        element, food = species[name][0], species[name][4]
        essence = "#crystalbound:essences" if element == "neutral" else f"crystalbound:{element}_essence"
        ingredients = ["minecraft:" + food, essence, essence, "crystalbound:" + material] + (["minecraft:glass_bottle"] if kind == "drink" else [])
        # Any essence fits the dishes of neutral kinds, so their other ingredients must be unique.
        for other in ESSENCES if element == "neutral" else [element]:
            key = (food, other, material, kind)
            assert key not in seen, f"{name} has the recipe of another kind: {key}"
            seen.add(key)
        base, spot = colors[name]
        soup = tint(base, 1.15)
        rows = CUP if kind == "drink" else BOWL if sum(map(ord, name)) % 2 else PLATE
        sprite(f"item/dish_{name}.png", rows, dict(o=(52, 34, 26), b=(150, 102, 62), h=(190, 138, 88), d=(112, 74, 46), s=soup, S=spot, w=(235, 235, 235),
                                                   c=(166, 122, 78), g=(196, 216, 226), G=(240, 250, 255)))
        item(assets, "dish_" + name)
        lang[f"item.crystalbound.dish_{name}"] = title
        write(data / f"recipe/dish/{name}.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": ingredients,
                                                  "result": {"id": f"crystalbound:dish_{name}", "count": 2}})
        parsed = [e.split(":") for e in effects.split()]
        dishes.append({"species": name, "drink": kind == "drink", "nutrition": nutrition,
                       "effects": [{"id": "minecraft:" + e, "seconds": int(s), "level": int(l)} for e, s, l in parsed]})
    write(res / "crystalbound_dishes.json", dishes)
