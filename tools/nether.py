"""The Nether: blocks, structures, loot and texts of the package nether.

    python3 tools/nether.py
"""
import json
import math
import random

from PIL import Image

import cult
from cult import write
from make_textures import EGG, save, shade, sprite

ASSETS, DATA = cult.ASSETS, cult.DATA

# structure: title, biome of Incendium, biome that stands in for it, salt
STRUCTURES = {
    "refinery": ("Drowned Refinery", "toxic_heap", "nether_wastes", 736154021),
    "conservatory": ("White Conservatory", "quartz_flats", "nether_wastes", 412209877),
    "lodge": ("Huntsman’s Lodge", "withered_forest", "warped_forest", 598311460),
    "chainworks": ("Chainworks", "volcanic_deltas", "basalt_deltas", 287745113),
    "palace": ("Hanging Palace", "inverted_forest", "crimson_forest", 961024738),
    "caravan": ("Ash Caravan", "ash_barrens", "basalt_deltas", 150872396),
    "bridge": ("Bone Bridge", "infernal_dunes", "soul_sand_valley", 844690255),
    "shrine": ("Weeping Shrine", "weeping_valley", "crimson_forest", 379518642),
}
# In chunks: once in about 900 x 900 blocks.
SPACING, SEPARATION = 56, 20

# boss: name, words under it, what is heard at roar, hurt and death, colours of the egg
BOSSES = {
    "vatmother": ("Vatmother", "the Boiling Brood", "gurgles", (92, 172, 62), (96, 158, 138)),
    "achroma": ("Achroma", "the White Choir", "sings", (232, 225, 216), (255, 122, 144)),
    "morthane": ("Morthane", "the Hollow Huntsman", "calls", (112, 62, 34), (255, 106, 52)),
    "pyrrhex": ("Pyrrhex", "the Chained Forge", "bellows", (84, 86, 94), (255, 150, 40)),
    "nadirra": ("Nadirra", "the Upside Queen", "laughs", (112, 26, 44), (255, 82, 108)),
}

TEXTS = {
    "block.crystalbound.hall_heart": "Heart of the Hall",
    "block.crystalbound.refinery_valve": "Refinery Valve",
    "block.crystalbound.quartz_chime": "Quartz Chime",
    "block.crystalbound.hunters_trophy": "Huntsman’s Trophy",
    "block.crystalbound.furnace_mouth": "Furnace Mouth",
    "block.crystalbound.great_anvil": "Great Anvil",
    "block.crystalbound.ceiling_throne": "Ceiling Throne",
    "block.crystalbound.weeping_shrine": "Weeping Shrine",
    "block.crystalbound.moving_chain": "Moving Chain",
    "block.crystalbound.hunters_footprint": "Footprint",
    "block.crystalbound.hunters_trap": "Huntsman’s Trap",
    "entity.crystalbound.ash_merchant": "Ghost of the Ash Merchant",
    "entity.crystalbound.toll_guard": "Toll Guard",
    "entity.crystalbound.vat_slime": "Vat Slime",
    "entity.crystalbound.root_hound": "Root Hound",
    "message.crystalbound.nether.peaceful": "Nobody comes while the world is peaceful",
    "message.crystalbound.nether.quiet": "The hall is quiet. Come back in %s min",
    "message.crystalbound.nether.valve": "One valve is still open",
    "message.crystalbound.nether.valves": "%s valves are still open",
    "message.crystalbound.nether.trophy_back": "You put the trophy back",
    "message.crystalbound.nether.furnace": "The furnace wants a netherite scrap",
    "message.crystalbound.nether.shrine": "The shrine heals you",
    "message.crystalbound.nether.shrine_later": "The shrine rests. Come back in %s min",
    "message.crystalbound.nether.merchant_done": "“Sold out. I have time.”",
    "message.crystalbound.nether.toll": "“%s gold ingots to cross.”",
    "message.crystalbound.nether.toll_paid": "“Go.”",
    "message.crystalbound.nether.metronome": "♪ %s",
    "screen.crystalbound.settings.camera": "Calm camera",
    "screen.crystalbound.settings.camera.info": "The picture does not turn when gravity does",
}


# ---------------------------------------------------------------- pictures
def noise(seed, x, y, low=.9, high=1.1):
    return random.Random(f"{seed},{x},{y}").uniform(low, high)


def picture(name, shape, size=(16, 16)):
    """shape(x, y) says the colour, or None for a hole."""
    img = Image.new("RGBA", size)
    for x in range(size[0]):
        for y in range(size[1]):
            color = shape(x, y)
            if color:
                f = noise(name, x, y) if len(color) == 3 else 1
                img.putpixel((x, y), tuple(min(255, int(c * f)) for c in color[:3]) + (255,))
    save(img, f"block/{name}.png")


GLOW = (0,)  # a fourth value: this colour stays as it is


def metal(color):
    def at(x, y):
        edge = x in (0, 15) or y in (0, 15)
        rivet = x in (2, 13) and y in (2, 13)
        return shade(color, .7 if edge else 1.35 if rivet else 1.08 if (x + y) % 7 == 0 else 1)[:3]
    return at


def pictures():
    copper, iron, stone, quartz = (92, 140, 122), (92, 96, 104), (52, 46, 54), (228, 220, 210)

    def heart(x, y):
        dx, dy = x - 7.5, y - 7.5
        r = math.hypot(dx, dy)
        if r < 2:
            return (255, 190, 110) + GLOW
        if abs(r - 5) < .8 or r < 5 and (abs(dx) < .8 or abs(dy) < .8):
            return (208, 62, 38) + GLOW
        return shade(stone, .65 if x in (0, 15) or y in (0, 15) else 1)[:3]
    picture("hall_heart", heart)
    picture("refinery_plate", metal(copper))
    picture("refinery_wheel", lambda x, y: shade((176, 58, 44), .75 if (x + y) % 5 == 0 else 1.1 if y < 8 else .95)[:3])
    picture("refinery_wheel_open", lambda x, y: ((132, 236, 88) if (x + y) % 4 else (206, 255, 140)) + GLOW)
    for tone, color in enumerate(((255, 122, 144), (255, 208, 112), (120, 200, 255), (176, 236, 140))):
        for lit in (False, True):
            light = color if not lit else tuple((c + 255) // 2 for c in color)

            def chime(x, y):
                pipe = x % 4
                if y in (0, 1, 14, 15):
                    return shade((176, 142, 92), 1.1 if y in (0, 14) else .8)[:3]
                if pipe in (1, 2) and 9 <= y <= 11 - (tone + x // 4) % 2:
                    return light + GLOW
                if pipe in (1, 2) and 6 <= y <= 8:
                    return light + GLOW if lit else (42, 34, 38)
                return shade(quartz, (.72, 1.02, 1.1, .9)[pipe])[:3]
            picture(f"quartz_chime_{tone}" + ("_lit" if lit else ""), chime)
    picture("quartz_chime_top", lambda x, y: (42, 34, 38) if x % 4 in (1, 2) and y % 4 in (1, 2) else quartz)
    picture("trophy_wood", lambda x, y: shade((84, 58, 40), .7 if x in (0, 15) or y in (0, 15) else .85 if y % 4 == 0 else 1)[:3])
    picture("trophy_bone", lambda x, y: shade((224, 212, 186), .82 if (x * 3 + y) % 9 == 0 else 1)[:3])
    picture("furnace_brick", lambda x, y: shade((66, 40, 44), .6 if y % 4 == 3 or (x + (y // 4) * 4) % 8 == 7 else 1.1)[:3])
    picture("furnace_iron", metal(iron))
    fire = Image.new("RGBA", (16, 128))
    for frame in range(8):
        for x in range(16):
            for y in range(16):
                h = 15 - y + 3.2 * math.sin(x * .9 + frame * math.pi / 4) + 2.2 * math.sin(x * 2.1 - frame * math.pi / 2)
                fire.putpixel((x, y + frame * 16), ((255, 236, 150) if h < 5 else (255, 172, 58) if h < 9 else (232, 92, 26) if h < 13 else (120, 34, 18)) + (255,))
    save(fire, "block/furnace_fire.png")
    write(ASSETS / "textures/block/furnace_fire.png.mcmeta", {"animation": {"frametime": 3, "interpolate": True}})
    picture("anvil_hot", lambda x, y: ((255, 220, 130) if 5 <= y <= 10 else (244, 138, 44)) + GLOW)
    picture("throne_root", lambda x, y: shade((94, 58, 52), .75 if x % 4 == 0 else 1.12 if x % 4 == 2 else 1)[:3])
    picture("throne_cloth", lambda x, y: (206, 158, 72) if x in (0, 15) or y in (0, 15) else shade((132, 30, 48), .85 if (x + y) % 4 == 0 else 1)[:3])
    picture("throne_crystal", lambda x, y: ((255, 150, 166) if (x + y) % 6 < 2 else (232, 48, 76)) + GLOW)
    picture("shrine_stone", lambda x, y: (172, 86, 248) + GLOW if random.Random(f"s{x // 2},{y // 3}").random() < .16 and 0 < x < 15 else shade((44, 24, 72), .7 if x in (0, 15) or y in (0, 15) else 1)[:3])
    picture("shrine_tear", lambda x, y: ((238, 214, 255) if (x - y) % 7 < 2 else (164, 108, 255)) + GLOW)

    # The links run down, 16 pixels are one round.
    chain = Image.new("RGBA", (16, 256))
    for frame in range(16):
        for x in range(16):
            for y in range(16):
                k = (y - frame) % 16
                link = k < 9 and (x in (4, 5, 10, 11) or k in (0, 1, 7, 8) and 5 <= x <= 10)
                pin = 7 <= x <= 8 and k in (7, 8, 9, 10, 11, 12, 13, 14, 15, 0, 1)
                if link or pin:
                    f = (1.25 if x in (4, 7) else .8 if x in (11, 8) else 1) * noise("chain", x, k)
                    color = (146, 92, 62) if noise("rust", x, k, 0, 1) < .12 else (128, 134, 144)
                    chain.putpixel((x, y + frame * 16), tuple(min(255, int(c * f)) for c in color) + (255,))
    save(chain, "block/moving_chain.png")
    write(ASSETS / "textures/block/moving_chain.png.mcmeta", {"animation": {"frametime": 2}})

    def foot(x, y):
        for cx, cy, side in ((5, 11, 1), (10.5, 4.5, -1)):
            dx, dy = x - cx, y - cy
            if (dx / 2) ** 2 + (dy / 2.6) ** 2 < 1 or dy in (-4, -3.5, -4.5) and abs(dx) in (0, .5, 2, 1.5, 2.5):
                return (196, 82, 36) + GLOW if (dx / 1.1) ** 2 + (dy / 1.5) ** 2 < 1 else (52, 32, 26)
        return None
    picture("hunters_footprint", foot)

    def trap(x, y):
        dx, dy = x - 7.5, y - 7.5
        r = math.hypot(dx, dy)
        if 5.4 < r < 7.4:
            return shade((112, 100, 92), 1.2 if int(math.atan2(dy, dx) * 5 + 20) % 2 else .75)[:3]
        if r < 2.4:
            return (210, 66, 34) + GLOW if r < 1 else (84, 70, 62)
        return (66, 56, 52) if min(abs(dx), abs(dy)) < 1 and r < 6 else None
    picture("hunters_trap", trap)
    picture("trap_teeth", lambda x, y: shade((190, 182, 170), 1.1 - y * .02)[:3] if y > abs(x % 4 - 1.5) * 4 + 1 else None)


# ---------------------------------------------------------------- blocks
def model(name, elements, particle, **textures):
    """An element: from, to, texture of all sides, and what else it has."""
    out = []
    for start, end, texture, *more in elements:
        extra = more[0] if more else {}
        e = {"from": list(start), "to": list(end)}
        if "turn" in extra:
            e["rotation"] = extra["turn"]
        if extra.get("light"):
            e["light_emission"] = extra["light"]
        sides = extra.get("only", ("north", "south", "east", "west", "up", "down"))
        e["faces"] = {side: {"texture": "#" + (extra.get("sides", {}).get(side, texture))} | ({"uv": extra["uv"]} if "uv" in extra else {}) for side in sides}
        out.append(e)
    write(ASSETS / f"models/block/{name}.json", {"parent": "minecraft:block/block", "textures": {k: "crystalbound:block/" + v for k, v in {"particle": particle, **textures}.items()}, "elements": out})


def states(name, variants):
    write(ASSETS / f"blockstates/{name}.json", {"variants": variants})


def block_item(name, of=None):
    write(ASSETS / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": "crystalbound:block/" + (of or name)}})


TURNS = {"north": 0, "east": 90, "south": 180, "west": 270}


def faced(name, **which):
    """which: value of open -> model, or only {all: model}"""
    out = {}
    for facing, y in TURNS.items():
        for value, m in which.items():
            key = f"facing={facing}" + ("" if value == "all" else f",open={value}")
            out[key] = {"model": "crystalbound:block/" + m} | ({"y": y} if y else {})
    states(name, out)


def blocks():
    write(ASSETS / "models/block/hall_heart.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "crystalbound:block/hall_heart"}})
    kinds = list(STRUCTURES)
    states("hall_heart", {f"kind={k}": {"model": "crystalbound:block/hall_heart"} for k in kinds})
    block_item("hall_heart")

    def wheel(turn):
        t = {"turn": {"origin": [8, 8, 10.5], "axis": "z", "angle": turn}} if turn else {}
        bars = [((2, 12, 9.5), (14, 14, 11.5)), ((2, 2, 9.5), (14, 4, 11.5)), ((2, 4, 9.5), (4, 12, 11.5)), ((12, 4, 9.5), (14, 12, 11.5)), ((7, 4, 10), (9, 12, 11)), ((4, 7, 10), (12, 9, 11))]
        return [(a, b, "wheel", t) for a, b in bars] + [((6.5, 6.5, 9), (9.5, 9.5, 14), "plate"), ((3, 3, 14), (13, 13, 16), "plate")]
    model("refinery_valve", wheel(0), "refinery_plate", plate="refinery_plate", wheel="refinery_wheel")
    model("refinery_valve_open", wheel(45), "refinery_plate", plate="refinery_plate", wheel="refinery_wheel_open")
    faced("refinery_valve", false="refinery_valve", true="refinery_valve_open")
    block_item("refinery_valve")

    out = {}
    for tone in range(4):
        for lit in (False, True):
            name = f"quartz_chime_{tone}" + ("_lit" if lit else "")
            write(ASSETS / f"models/block/{name}.json", {"parent": "minecraft:block/cube_column", "textures": {"side": "crystalbound:block/" + name, "end": "crystalbound:block/quartz_chime_top"}})
            for stage in ("false", "true"):
                out[f"lit={str(lit).lower()},stage={stage},tone={tone}"] = {"model": "crystalbound:block/" + name}
    states("quartz_chime", out)
    block_item("quartz_chime", "quartz_chime_0")

    plate = [((3, 1, 14.5), (13, 13, 16), "wood"), ((4, 0, 14.7), (12, 14, 15.8), "wood")]
    antlers = [((6, 4, 9), (10, 9, 14.5), "bone"), ((6.5, 2, 7), (9.5, 5, 11), "bone"),
               ((4, 8, 11), (6.2, 9.5, 12.5), "bone"), ((9.8, 8, 11), (12, 9.5, 12.5), "bone"), ((2.6, 8.5, 11), (4, 13, 12.5), "bone"), ((12, 8.5, 11), (13.4, 13, 12.5), "bone"),
               ((1, 12, 11), (2.6, 16, 12.5), "bone"), ((13.4, 12, 11), (15, 16, 12.5), "bone"), ((4, 11, 11), (5.4, 15, 12.5), "bone"), ((10.6, 11, 11), (12, 15, 12.5), "bone"),
               ((6.4, 6.4, 8.8), (7.4, 7.4, 9.2), "eye", {"light": 12}), ((8.6, 6.4, 8.8), (9.6, 7.4, 9.2), "eye", {"light": 12})]
    model("hunters_trophy", plate + antlers, "trophy_wood", wood="trophy_wood", bone="trophy_bone", eye="anvil_hot")
    model("hunters_trophy_open", plate, "trophy_wood", wood="trophy_wood")
    faced("hunters_trophy", false="hunters_trophy", true="hunters_trophy_open")
    block_item("hunters_trophy")

    model("furnace_mouth", [((0, 0, 4), (3, 16, 16), "brick"), ((13, 0, 4), (16, 16, 16), "brick"), ((3, 13, 4), (13, 16, 16), "brick"), ((3, 0, 4), (13, 2, 16), "brick"),
                            ((3, 2, 9), (13, 13, 16), "fire", {"light": 15, "only": ("north",)}), ((2, 1, 3), (14, 2.5, 4.5), "iron"), ((2, 12.5, 3), (14, 14, 4.5), "iron"),
                            ((2, 2.5, 3), (3.5, 12.5, 4.5), "iron"), ((12.5, 2.5, 3), (14, 12.5, 4.5), "iron"), ((3, 2, 15.9), (13, 13, 16), "brick")], "furnace_brick", brick="furnace_brick", iron="furnace_iron", fire="furnace_fire")
    faced("furnace_mouth", all="furnace_mouth")
    block_item("furnace_mouth")

    model("great_anvil", [((2, 0, 3), (14, 4, 13), "iron"), ((4, 4, 5), (12, 9, 11), "iron"), ((1, 9, 3), (15, 15, 13), "iron"), ((-3, 10, 5), (1, 14, 11), "iron"), ((15, 11, 6), (18, 14, 10), "iron"),
                          ((2, 15, 4), (14, 16, 12), "hot", {"light": 13}), ((1.5, 1, 2.6), (14.5, 2.4, 13.4), "brass")], "furnace_iron", iron="furnace_iron", hot="anvil_hot", brass="refinery_plate")
    faced("great_anvil", all="great_anvil")
    block_item("great_anvil")

    # Stands on the ceiling: the seat looks down.
    model("ceiling_throne", [((2, 10, 2), (14, 13, 14), "root"), ((3, 9, 3), (13, 10, 13), "cloth"), *(((x, 13, z), (x + 2, 16, z + 2), "root") for x in (2, 12) for z in (2, 12)),
                             ((2, -8, 12), (14, 10, 14), "root"), ((3.5, -6, 11.5), (12.5, 9, 12), "cloth"), ((1, 5, 3), (3, 7, 13), "root"), ((13, 5, 3), (15, 7, 13), "root"),
                             ((1, 7, 3), (3, 10, 5), "root"), ((13, 7, 3), (15, 10, 5), "root"), ((3, -12, 12.3), (5, -8, 13.7), "crystal", {"light": 12}), ((7, -15, 12.3), (9, -8, 13.7), "crystal", {"light": 12}),
                             ((11, -12, 12.3), (13, -8, 13.7), "crystal", {"light": 12})], "throne_root", root="throne_root", cloth="throne_cloth", crystal="throne_crystal")
    faced("ceiling_throne", all="ceiling_throne")
    block_item("ceiling_throne")

    gem = {"turn": {"origin": [8, 9, 8], "axis": "y", "angle": 45}, "light": 14}
    model("weeping_shrine", [((3, 0, 3), (13, 3, 13), "stone"), ((5, 3, 5), (11, 5, 11), "stone"), ((6, 6, 6), (10, 13, 10), "tear", gem), ((7, 13, 7), (9, 15, 9), "tear", gem), ((7, 5, 7), (9, 6, 9), "tear", gem),
                             *(((x, 3, z), (x + 2, 8, z + 2), "stone") for x in (3, 11) for z in (3, 11))], "shrine_stone", stone="shrine_stone", tear="shrine_tear")
    states("weeping_shrine", {"": {"model": "crystalbound:block/weeping_shrine"}})
    block_item("weeping_shrine")

    flat = lambda a, b, sides, turn: (a, b, "chain", {"only": sides, "uv": [0, 0, 16, 16], "turn": {"origin": [8, 8, 8], "axis": "y", "angle": turn}})
    model("moving_chain", [flat((0, 0, 8), (16, 16, 8), ("north", "south"), 45), flat((8, 0, 0), (8, 16, 16), ("east", "west"), 45)], "moving_chain", chain="moving_chain")
    states("moving_chain", {"axis=y": {"model": "crystalbound:block/moving_chain"}, "axis=z": {"model": "crystalbound:block/moving_chain", "x": 90}, "axis=x": {"model": "crystalbound:block/moving_chain", "x": 90, "y": 90}})
    block_item("moving_chain")
    write(ASSETS / "models/item/moving_chain.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "crystalbound:block/moving_chain"}})
    write(ASSETS / "items/moving_chain.json", {"model": {"type": "minecraft:model", "model": "crystalbound:item/moving_chain"}})
    write(DATA / "loot_table/blocks/moving_chain.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "crystalbound:moving_chain"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})

    model("hunters_footprint", [((0, .2, 0), (16, .2, 16), "foot", {"only": ("up", "down"), "light": 6})], "hunters_footprint", foot="hunters_footprint")
    faced("hunters_footprint", false="hunters_footprint", true="hunters_footprint")
    block_item("hunters_footprint")
    teeth = [((1, 0, 1), (15, 4, 1), "teeth", {"only": ("north", "south"), "uv": [0, 8, 16, 16]}), ((1, 0, 15), (15, 4, 15), "teeth", {"only": ("north", "south"), "uv": [0, 8, 16, 16]}),
             ((1, 0, 1), (1, 4, 15), "teeth", {"only": ("east", "west"), "uv": [0, 8, 16, 16]}), ((15, 0, 1), (15, 4, 15), "teeth", {"only": ("east", "west"), "uv": [0, 8, 16, 16]})]
    model("hunters_trap", [((0, .6, 0), (16, .6, 16), "trap", {"only": ("up", "down")}), ((6, 0, 6), (10, 1, 10), "iron")] + teeth, "furnace_iron", trap="hunters_trap", teeth="trap_teeth", iron="furnace_iron")
    states("hunters_trap", {"": {"model": "crystalbound:block/hunters_trap"}})
    block_item("hunters_trap")


# ---------------------------------------------------------------- the merchant
def merchant():
    """A ghost in robes of ash, in the layout of a zombie."""
    img = Image.new("RGBA", (64, 64))
    ash, dark, gold, skin = (120, 112, 108), (66, 60, 60), (188, 146, 70), (178, 186, 190)

    def box(u, v, w, h, d, color, seed):
        for x0, y0, bw, bh, f in ((u + d, v, w, d, 1.15), (u + d + w, v, w, d, .7), (u, v + d, d, h, .85), (u + d, v + d, w, h, 1), (u + d + w, v + d, d, h, .85), (u + 2 * d + w, v + d, w, h, .8)):
            for x in range(x0, x0 + bw):
                for y in range(y0, y0 + bh):
                    c = color(x - x0, y - y0, (x0, y0) == (u + d, v + d)) if callable(color) else color
                    if c:
                        img.putpixel((x, y), tuple(min(255, int(k * f * noise(seed, x, y))) for k in c) + (255,))

    def face(x, y, front):
        if front and y == 4 and x in (1, 2, 5, 6):
            return (150, 240, 255)
        return dark if front and (y == 6 and 2 <= x <= 5 or y < 2) else skin
    box(0, 0, 8, 8, 8, face, "face")
    # A turban.
    box(32, 0, 8, 8, 8, lambda x, y, front: gold if front and 3 <= x <= 4 and y == 1 else ash if y < 3 else dark if not front and y < 7 else None, "hat")
    box(16, 16, 8, 12, 4, lambda x, y, front: gold if y == 8 or front and x in (3, 4) and y < 8 else ash if (x + y) % 5 else dark, "robe")
    box(40, 16, 4, 12, 4, lambda x, y, front: gold if y == 8 else skin if y > 9 else ash, "arm")
    # The robe ends in smoke.
    box(0, 16, 4, 12, 4, lambda x, y, front: ash if y < 5 else dark if y < 8 or (x * 3 + y * 5) % 4 < 10 - y else None, "leg")
    save(img, "entity/ash_merchant.png")


# ---------------------------------------------------------------- world
def loot():
    def entry(name, least, most, weight=1, kind="item"):
        e = {"type": "minecraft:" + kind, "name": name if ":" in name else "minecraft:" + name, "weight": weight}
        if kind == "tag":
            e["expand"] = True
        if most > 1:
            e["functions"] = [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": least, "max": most}}]
        return e

    common = [entry("gold_ingot", 3, 9, 6), entry("blaze_rod", 1, 4, 4), entry("golden_carrot", 2, 6, 4), entry("obsidian", 2, 6, 3), entry("crystalbound:essences", 2, 5, 1, "tag"), entry("diamond", 1, 3, 3),
              entry("fire_charge", 2, 6, 3), entry("ender_pearl", 1, 3, 2), entry("ancient_debris", 1, 1, 1), entry("golden_apple", 1, 1, 2), entry("iron_ingot", 4, 10, 4)]
    own = {
        "refinery": [entry("slime_ball", 4, 12, 6), entry("copper_ingot", 6, 16, 6), entry("glass_bottle", 3, 8, 3)],
        "conservatory": [entry("quartz", 10, 24, 8), entry("amethyst_shard", 4, 12, 4), entry("note_block", 1, 4, 3)],
        "lodge": [entry("spectral_arrow", 8, 20, 8), entry("leather", 4, 10, 4), entry("bone", 4, 12, 4)],
        # Someone has to feed the furnace.
        "chainworks": [entry("netherite_scrap", 1, 1, 5), entry("iron_block", 1, 3, 4), entry("magma_block", 4, 10, 3)],
        "palace": [entry("shroomlight", 3, 8, 6), entry("crimson_fungus", 2, 6, 3), entry("phantom_membrane", 2, 5, 4)],
        "caravan": [entry("emerald", 5, 14, 8), entry("saddle", 1, 1, 2), entry("spyglass", 1, 1, 1), entry("glowstone_dust", 6, 16, 4)],
        "bridge": [entry("gold_block", 1, 2, 4), entry("bone_block", 4, 12, 5), entry("wither_skeleton_skull", 1, 1, 1), entry("soul_lantern", 2, 4, 3)],
        "shrine": [entry("crying_obsidian", 3, 8, 6), entry("ghast_tear", 1, 3, 5)],
    }
    for name, extra in own.items():
        pools = [{"rolls": {"type": "minecraft:uniform", "min": 5, "max": 8}, "entries": common + extra}, {"rolls": 1, "entries": [entry("crystalbound:memory_shard", 2, 5)]}]
        if name == "shrine":
            pools = [{"rolls": 2, "entries": recipes()}] + pools
        write(DATA / f"loot_table/chests/nether_{name}.json", {"type": "minecraft:chest", "pools": pools})
    write(DATA / "loot_table/entities/toll_guard.json", {"type": "minecraft:entity", "pools": [{"rolls": 1, "entries": [entry("gold_ingot", 2, 6)]}, {"rolls": 1, "entries": [entry("bone", 1, 3)]}]})
    for name, what in (("vat_slime", "slime_ball"), ("root_hound", "stick")):
        write(DATA / f"loot_table/entities/{name}.json", {"type": "minecraft:entity", "pools": [{"rolls": 1, "entries": [entry(what, 0, 2) | {"functions": [
            {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 0, "max": 2}}]}]}]})


def recipes():
    """Rare recipes: smithing templates of the Nether, and books that no table gives."""
    out = [{"type": "minecraft:item", "name": "minecraft:" + n, "weight": w} for n, w in (("netherite_upgrade_smithing_template", 4), ("rib_armor_trim_smithing_template", 3), ("snout_armor_trim_smithing_template", 3))]
    for enchantment, weight in (("soul_speed", 3), ("mending", 3), ("swift_sneak", 2), ("wind_burst", 1)):
        out.append({"type": "minecraft:item", "name": "minecraft:book", "weight": weight, "functions": [{"function": "minecraft:enchant_randomly", "options": "minecraft:" + enchantment, "only_compatible": False}]})
    return out


def world():
    for name, (_, own, instead, salt) in STRUCTURES.items():
        write(DATA / f"tags/worldgen/biome/has_structure/nether_{name}.json", {"values": [{"id": "incendium:" + own, "required": False}, "minecraft:" + instead]})
        # After the basalt columns and springs of the biome, which would grow through the halls otherwise.
        write(DATA / f"worldgen/structure/nether_{name}.json", {"type": "crystalbound:nether", "kind": name, "biomes": f"#crystalbound:has_structure/nether_{name}", "step": "vegetal_decoration",
                                                                "spawn_overrides": {"monster": {"bounding_box": "full", "spawns": []}}})
        write(DATA / f"worldgen/structure_set/nether_{name}.json", {"structures": [{"structure": "crystalbound:nether_" + name, "weight": 1}],
                                                                    "placement": {"type": "minecraft:random_spread", "spacing": SPACING, "separation": SEPARATION, "salt": salt}})


def main():
    pictures()
    blocks()
    merchant()
    loot()
    world()
    file = ASSETS / "lang/en_us.json"
    lang = json.loads(file.read_text())
    lang.update(TEXTS)
    for name, (title, *_) in STRUCTURES.items():
        lang["structure.crystalbound.nether_" + name] = title
    for boss, (name, words, sound, base, spot) in BOSSES.items():
        lang["entity.crystalbound." + boss] = f"{name}, {words}"
        lang[f"boss.crystalbound.{boss}.title"], lang[f"boss.crystalbound.{boss}.words"] = name, words
        lang[f"item.crystalbound.{boss}_spawn_egg"] = name + " Spawn Egg"
        for what, text in (("roar", sound), ("hurt", "hurts"), ("death", "falls")):
            lang.setdefault(f"subtitles.crystalbound.boss.{boss}_{what}", f"{name} {text}")
        sprite(f"item/{boss}_spawn_egg.png", EGG, dict(o=shade(base, .5)[:3], b=base, h=shade(base, 1.35)[:3], d=shade(base, .75)[:3], s=spot))
        write(ASSETS / f"items/{boss}_spawn_egg.json", {"model": {"type": "minecraft:model", "model": f"crystalbound:item/{boss}_spawn_egg"}})
        write(ASSETS / f"models/item/{boss}_spawn_egg.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"crystalbound:item/{boss}_spawn_egg"}})
    file.write_text(json.dumps(lang, indent=2, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    main()
