"""The five backpacks and the waypoints: models, textures, screens, recipes and all their texts. Run after changing it.

    python3 tools/packs.py            writes everything
    python3 tools/packs.py preview    also paints ../packs_preview.png with the five models
"""
import json
import math
import random
import sys
from pathlib import Path

from PIL import Image, ImageDraw

from loot import write
from make_textures import save, shade
from pal_kit import Mat, Pal

RES = Path(__file__).parents[1] / "src/main/resources"

# id: name, slots, level and points of its recipe, what the book says, the pattern with its key. The sizes also stand in pack/Backpack.java.
PACKS = {
    "satchel": ("Satchel", 9, 1, 0, "Your first bag: 9 slots. Made of 2 leather and 2 string, without a table",
                ["SS", "LL"], {"S": "minecraft:string", "L": "minecraft:leather"}),
    "wanderers_pack": ("Wanderer's Pack", 18, 3, 1, "18 slots. Sew leather, string and wool around a Satchel",
                       ["SLS", "LBL", "SWS"], {"S": "minecraft:string", "L": "minecraft:leather", "W": "#minecraft:wool", "B": "crystalbound:satchel"}),
    "explorers_pack": ("Explorer's Pack", 27, 6, 1, "27 slots. A Wanderer's Pack with leather, a chest and iron buckles",
                       ["LCL", "IBI", "LLL"], {"L": "minecraft:leather", "C": "minecraft:chest", "I": "minecraft:iron_ingot", "B": "crystalbound:wanderers_pack"}),
    "expedition_pack": ("Expedition Pack", 36, 10, 1, "36 slots. An Explorer's Pack in monster hide, with wool and iron",
                        ["HWH", "IBI", "HWH"], {"H": "crystalbound:hide", "W": "#minecraft:wool", "I": "minecraft:iron_ingot", "B": "crystalbound:explorers_pack"}),
    "behemoth_pack": ("Behemoth Pack", 54, 15, 1, "54 slots. An Expedition Pack on a frame of monster bones",
                      ["NEN", "HBH", "HCH"], {"N": "crystalbound:bone", "E": "#crystalbound:essences", "H": "crystalbound:hide", "C": "minecraft:chest", "B": "crystalbound:expedition_pack"}),
}

# Main colour, flap, trim and the metal of the buckles.
LOOKS = {
    "satchel": ("b07a44", "c8935a", "7a4e2a", "e0b040"),
    "wanderers_pack": ("4f7446", "9a6a3c", "6a4526", "d8a83c"),
    "explorers_pack": ("9c4236", "7e3028", "e4cfa0", "c8ccd4"),
    "expedition_pack": ("3c5c8e", "2e4870", "a8835a", "d0d4dc"),
    "behemoth_pack": ("4a3a5c", "382b48", "e8dcbc", "6ee4f0"),
}

# id: name and colour, in the order of waypoint/WaypointColor.java.
COLORS = {"amethyst": ("Amethyst", "b46cf4"), "azure": ("Azure", "4aa4ff"), "mint": ("Mint", "46dca4"), "leaf": ("Leaf", "94dc46"),
          "sun": ("Sun", "ffd042"), "ember": ("Ember", "ff7c36"), "rose": ("Rose", "ff6496"), "frost": ("Frost", "d4f0ff")}

TEXTS = {
    "key.crystalbound.backpack": "Open Backpack",
    "item.crystalbound.backpack.slots": "%s slots",
    "item.crystalbound.backpack.info": "Wear it and press %s to open it",
    "message.crystalbound.no_backpack": "You are not wearing a backpack",
    "item.crystalbound.backpack.click": "or right-click it in its slot",
    "screen.crystalbound.backpack.slot": "Backpack",
    "block.crystalbound.waypoint": "Waypoint",
    "pack.crystalbound.waypoints": "Waypoints",
    "pack.crystalbound.waypoints.info": "Travel from one to another. 2 essence of monsters and 5 cobblestone make two",
    "waypoint.crystalbound.name": "Waypoint %s",
    "screen.crystalbound.waypoints": "Waypoints",
    "screen.crystalbound.waypoints.travel": "Travel",
    "screen.crystalbound.waypoints.rename": "Change",
    "screen.crystalbound.waypoints.marker.on": "Marker on",
    "screen.crystalbound.waypoints.marker.off": "Marker off",
    "screen.crystalbound.waypoints.save": "Save",
    "screen.crystalbound.waypoints.edit": "Name and color",
    "screen.crystalbound.waypoints.here": "You are here",
    "screen.crystalbound.waypoints.this": "Here",
    "screen.crystalbound.waypoints.hint": "Place a second one",
    "screen.crystalbound.waypoints.world": "World",
    "screen.crystalbound.waypoints.place": "Place",
    "screen.crystalbound.waypoints.distance": "Distance",
    "screen.crystalbound.waypoints.far": "Other world",
    "screen.crystalbound.waypoints.meters": "%s m",
    "screen.crystalbound.waypoints.kilometers": "%s km",
    "screen.crystalbound.waypoints.in_fight": "Not during a boss fight",
    "screen.crystalbound.waypoints.silent": "It is silent here",
    "dimension.crystalbound.minecraft.overworld": "Overworld",
    "dimension.crystalbound.minecraft.the_nether": "Nether",
    "dimension.crystalbound.minecraft.the_end": "The End",
    "message.crystalbound.waypoint.in_fight": "You cannot travel during a boss fight",
    "message.crystalbound.waypoint.silent": "The waypoint is silent here",
    "message.crystalbound.waypoint.gone": "That waypoint is gone",
    "message.crystalbound.waypoint.blocked": "There is no safe place to stand at that waypoint",
    "message.crystalbound.waypoint.interrupted": "Your journey was interrupted",
    "message.crystalbound.waypoint.forbidden": "A waypoint cannot stand here",
}


# ---- backpacks ----
def cloth(color, trim, noise=0.05):
    """Darker towards the ground, with a seam along the edges."""
    seam = tuple(int(trim[i:i + 2], 16) for i in (0, 2, 4))

    def stitches(p, s, r, f):
        across, down = (p[0], p[2]) if f in ("top", "bottom") else (p[0], p[1]) if f in ("front", "back") else (p[2], p[1])
        wide, high = (s[0], s[2]) if f in ("top", "bottom") else (s[0], s[1]) if f in ("front", "back") else (s[2], s[1])
        if min(wide, high) < 7:
            return None
        x, y = int(across), int(down)
        edge = min(x, y, wide - 1 - x, high - 1 - y)
        return seam if edge == 1 and (x + y) % 2 else None
    return Mat(color, noise=noise)._with(stitches)


def model(name):
    main, flap, trim, metal = LOOKS[name]
    bag, lid, belt, buckle = cloth(main, trim), cloth(flap, trim).low(trim), Mat(trim, noise=0.06), Mat(metal, noise=0.03)
    p = Pal(name)
    p.part("pack", (0, 0, 2))

    def box(x, y, z, w, h, d, mat, part="pack"):
        p.box(part, (x, y, z), (w, h, d), mat)

    def buckles(xs, y, z, length=2):
        for x in xs:
            box(x, y - 3, z - 0.35, 1, 3, 1, belt)
            box(x, y, z, 1, length, 1, buckle)
    if name == "satchel":
        box(-3, 3, 0, 6, 6, 2, bag)
        box(-3.5, 2.4, -0.1, 7, 3, 3, lid)
        box(-1, 4.6, 2.3, 2, 2, 1, buckle)
    elif name == "wanderers_pack":
        box(-3.5, 1.4, 0, 7, 9, 3, bag)
        box(-4, 0.8, -0.1, 8, 4, 4, lid)
        box(-2.5, 6.6, 2.5, 5, 3, 1, cloth(flap, trim))
        buckles((-2.5, 1.5), 4.4, 3.3)
        box(-4.4, 6.5, 0.6, 1, 3, 2, belt)
        box(3.4, 6.5, 0.6, 1, 3, 2, belt)
    elif name == "explorers_pack":
        box(-4, 1, 0, 8, 10, 4, bag)
        box(-4.5, 0.4, -0.1, 9, 4, 5, lid)
        box(-3, 6.4, 3.5, 6, 4, 1, bag)
        box(-3.5, 6, 3.4, 7, 1, 2, belt)
        buckles((-2.5, 1.5), 4, 4.3)
        for x in (-5.6, 3.6):
            box(x, 5.4, 0.6, 2, 5, 3, lid)
        roll = Mat("e4cfa0", noise=0.04).stripes("8a5a32", axis=0, period=7, width=1, start=5).outer("c4a870", 1)
        box(-5, -2.4, 2.8, 10, 3, 3, roll)
    elif name == "expedition_pack":
        box(-4.5, 0.6, 0, 9, 11, 5, bag)
        box(-5, 0.1, -0.1, 10, 4, 6, lid)
        box(-3.5, 6, 4.5, 7, 5, 1, bag)
        box(-4, 5.6, 4.4, 8, 1, 2, belt)
        buckles((-3, 2), 3.8, 5.3, 2)
        for x in (-6.5, 4.5):
            box(x, 4.6, 0.6, 2, 6, 4, lid)
            box(x - 0.1 if x < 0 else x + 0.1, 4.2, 0.4, 2, 1, 4, belt)
        roll = Mat("b89468", noise=0.09).stripes("5c4028", axis=0, period=8, width=1, start=5).outer("8c6c48", 1)
        box(-6, -3.4, 2.9, 12, 4, 4, roll)
        box(-5, 11.2, 1, 10, 2, 3, Mat("d8dce4", noise=0.04).stripes("8a5a32", axis=0, period=6, width=1, start=4))
        # A lantern swings at its side.
        box(-7.6, 1.6, 2, 2, 1, 2, Mat("50463c"))
        box(-7.6, 2.6, 2, 2, 2, 2, Mat("ffc850", noise=0.08))
    else:
        bone = Mat("e8dcbc", noise=0.07).low("b8a680")
        box(-5, 0.6, 0, 10, 12, 6, bag)
        box(-5.5, 0.1, -0.1, 11, 5, 7, lid)
        box(-3.5, 7, 5.5, 7, 5, 1, lid)
        for x in (-7.8, 4.8):
            box(x, 5, 0.6, 3, 7, 5, bag)
            box(x, 4.6, 0.5, 3, 1, 5, belt)
        # The frame: two posts and ribs across.
        for x in (-6, 5):
            box(x, -2, 6.4, 1, 15, 1, bone)
        for y in (1.4, 5.4):
            box(-5, y, 6.6, 10, 1, 1, bone)
        fur = Mat("8c7a6a", top="a08e7c", noise=0.14).stripes("e8dcbc", axis=0, period=8, width=1, start=5)
        box(-6, -3.4, 2.8, 12, 4, 4, fur)
        for side in (-1, 1):
            horn = p.part(f"horn_{side}", (side * 5.5, -1.4, 6.9), (-0.25, 0, side * 0.5))
            box(-1, -4, -1, 2, 4, 2, bone, horn)
            tip = p.part(f"tip_{side}", (0, -3.8, 0), (-0.25, 0, -side * 0.55), horn)
            box(-0.5, -3, -0.5, 1, 3, 1, Mat("fff6dc"), tip)
        # Crystals have grown on the pocket.
        crystal = Mat("6ee4f0", top="d8ffff", noise=0.12)
        for i, (x, y, tilt, lean, w, high) in enumerate(((0, 10, -0.75, 0, 2, 4), (-2.2, 10.6, -0.9, -0.6, 1, 3), (2.2, 10.4, -0.9, 0.6, 1, 3), (0.8, 11.2, -1.3, 0.35, 1, 2))):
            part = p.part(f"crystal_{i}", (x, y, 6.2), (tilt, 0, lean))
            box(-w / 2, -high, -w / 2, w, high, w, crystal, part)
    return p


def straps():
    """Two shoulder straps in the layout of a body, drawn over it a little bigger. One row for each backpack."""
    img = Image.new("RGBA", (64, 128))
    for row, name in enumerate(PACKS):
        rng, belt, metal = random.Random(row), LOOKS[name][2 if name in ("satchel", "wanderers_pack") else 1], LOOKS[name][3]
        belt, metal = (tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) for c in (belt, metal))
        v = row * 16
        for x in (1, 2, 5, 6):
            light = 1.12 if x in (1, 5) else 0.88
            # Over the shoulder, down the chest, and back below the arm.
            for y in range(4):
                img.putpixel((4 + x, v + y), shade(belt, light * rng.uniform(0.93, 1.07)))
            for y in range(9):
                img.putpixel((4 + x, v + 4 + y), shade(belt, light * rng.uniform(0.93, 1.07)))
            img.putpixel((4 + x, v + 4 + 5), metal + (255,))
        for x in range(4):
            for u in (x, 12 + x):
                img.putpixel((u, v + 12), shade(belt, rng.uniform(0.9, 1.1)))
        for u in (4, 11):
            img.putpixel((u, v + 12), shade(belt, 1))
    save(img, "entity/backpack/straps.png")


def icon(name):
    """Drawn with a few boxes that catch the light from the upper left, then framed."""
    main, flap, trim, metal = (tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) for c in LOOKS[name])
    rects = {
        "satchel": [(5, 2, 10, 2, trim), (4, 3, 4, 6, trim), (11, 3, 11, 6, trim), (3, 6, 12, 13, main), (2, 6, 13, 9, flap), (7, 8, 8, 11, metal)],
        "wanderers_pack": [(6, 1, 9, 1, trim), (5, 2, 5, 2, trim), (10, 2, 10, 2, trim), (3, 3, 12, 14, main), (2, 3, 13, 7, flap), (5, 10, 10, 13, flap), (4, 6, 4, 9, metal), (11, 6, 11, 9, metal)],
        "explorers_pack": [(1, 1, 14, 4, trim), (4, 1, 4, 4, (138, 90, 50)), (11, 1, 11, 4, (138, 90, 50)), (3, 5, 12, 14, main), (1, 9, 2, 13, flap), (13, 9, 14, 13, flap), (3, 5, 12, 8, flap),
                           (5, 10, 10, 13, main), (5, 10, 10, 10, trim), (5, 7, 5, 9, metal), (10, 7, 10, 9, metal)],
        "expedition_pack": [(1, 1, 14, 4, (184, 148, 104)), (4, 1, 4, 4, (92, 64, 40)), (11, 1, 11, 4, (92, 64, 40)), (3, 5, 12, 12, main), (1, 7, 2, 12, flap), (13, 7, 14, 12, flap), (3, 5, 12, 7, flap),
                            (5, 9, 10, 12, main), (5, 9, 10, 9, trim), (5, 6, 5, 8, metal), (10, 6, 10, 8, metal), (3, 13, 12, 14, (216, 220, 228)), (6, 13, 6, 14, (138, 90, 50)), (10, 13, 10, 14, (138, 90, 50))],
        "behemoth_pack": [(1, 1, 1, 2, trim), (2, 2, 2, 4, trim), (14, 1, 14, 2, trim), (13, 2, 13, 4, trim), (4, 1, 11, 4, (140, 122, 106)), (6, 1, 6, 4, trim), (9, 1, 9, 4, trim), (3, 5, 12, 14, main),
                          (1, 8, 2, 13, flap), (13, 8, 14, 13, flap), (3, 5, 12, 8, flap), (3, 5, 3, 14, trim), (12, 5, 12, 14, trim), (4, 6, 11, 6, trim), (4, 10, 11, 10, trim),
                          (7, 7, 8, 12, metal), (6, 9, 6, 11, metal), (9, 9, 9, 11, metal)],
    }[name]
    rng = random.Random(name)
    img = Image.new("RGBA", (16, 16))
    for x0, y0, x1, y1, color in rects:
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                light = 1.0
                if y1 - y0 > 1 and x1 - x0 > 1:
                    light = 1.2 if y == y0 else 1.1 if x == x0 else 0.72 if y == y1 else 0.84 if x == x1 else 1
                elif y1 > y0:
                    light = 1.12 if y == y0 else 0.85 if y == y1 else 1
                img.putpixel((x, y), shade(color, light * rng.uniform(0.96, 1.04)))
    full = img.copy()
    for x in range(16):
        for y in range(16):
            if full.getpixel((x, y))[3] == 0 and any(0 <= x + dx < 16 and 0 <= y + dy < 16 and full.getpixel((x + dx, y + dy))[3] for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                img.putpixel((x, y), shade(main, 0.28))
    save(img, f"item/{name}.png")


def window(name):
    """The open backpack: cloth with a seam, dark slots, below it the inventory."""
    main, flap, trim, metal = (tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) for c in LOOKS[name])
    rows = PACKS[name][1] // 9
    w, h, rng = 176, 114 + rows * 18, random.Random(name)
    split = 17 + rows * 18 + 3
    img = Image.new("RGBA", (256, 256))
    for x in range(w):
        for y in range(h):
            edge = min(x, y, w - 1 - x, h - 1 - y)
            if min(x, w - 1 - x) + min(y, h - 1 - y) < 2:
                continue
            color = main if y < split else (196, 164, 118)
            weave = 0.95 if (x + y) % 2 and y < split else 1
            light = {0: 0.3, 1: 1.3 if x == 1 or y == 1 else 0.62, 2: 0.9}.get(edge, 0.82 if y < split else 1)
            img.putpixel((x, y), shade(color, light * weave * rng.uniform(0.96, 1.04)))
    d = ImageDraw.Draw(img)
    # The flap behind the title, and the seams.
    for x in range(3, w - 3):
        for y in range(3, 16):
            img.putpixel((x, y), shade(flap, rng.uniform(0.8, 0.88) * (1.2 if y == 3 else 0.7 if y == 15 else 1)))
    for x in range(5, w - 5, 4):
        d.line((x, split - 2, x + 1, split - 2), fill=shade(trim, 1))
    d.line((1, split - 1, w - 2, split - 1), fill=shade(main, 0.4))
    d.line((1, split, w - 2, split), fill=shade((196, 164, 118), 1.2))
    for x in (4, w - 8):
        d.rectangle((x, split - 5, x + 3, split - 2), fill=shade(metal, 1), outline=shade(metal, 0.6))

    def slot(x, y, dark, light, inside):
        d.rectangle((x, y, x + 17, y + 17), fill=light)
        d.rectangle((x, y, x + 16, y + 16), fill=dark)
        d.rectangle((x + 1, y + 1, x + 16, y + 16), fill=inside)
    for row in range(rows):
        for column in range(9):
            slot(7 + column * 18, 17 + row * 18, shade(main, 0.35), shade(main, 1.35), shade(main, 0.55))
    top = 17 + rows * 18 + 13
    for row in range(3):
        for column in range(9):
            slot(7 + column * 18, top + row * 18, (92, 68, 42), (232, 208, 164), (146, 114, 76))
    for column in range(9):
        slot(7 + column * 18, top + 58, (92, 68, 42), (232, 208, 164), (146, 114, 76))
    save(img, f"gui/backpack/{name}.png")


def recipe(kind, category, key, pattern, result, count=1):
    used = {letter: key[letter] for letter in sorted(set("".join(pattern)) - {" "})}
    return {"type": kind, "category": category, "key": used, "pattern": pattern, "result": {"id": "crystalbound:" + result, "count": count}}


def backpacks(assets, data):
    straps()
    for name, (title, slots, level, cost, info, pattern, key) in PACKS.items():
        p = model(name)
        save(p.paint(), f"entity/backpack/{name}.png")
        write(assets / f"pack_models/{name}.json", p.json())
        icon(name)
        window(name)
        write(assets / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": f"crystalbound:item/{name}"}})
        write(assets / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"crystalbound:item/{name}"}})
        # Every bigger one takes over what is in the smaller one, see pack/BackpackRecipe.java.
        write(data / f"recipe/{name}.json", recipe("minecraft:crafting_shaped" if name == "satchel" else "crystalbound:backpack", "equipment", key, pattern, name))
        write(data / f"recipe_packs/{name}.json", {"icon": f"crystalbound:{name}", "level": level, "cost": cost, "recipes": [f"crystalbound:{name}"]})
        TEXTS[f"item.crystalbound.{name}"] = title
        TEXTS[f"pack.crystalbound.{name}"] = title
        TEXTS[f"pack.crystalbound.{name}.info"] = info


# ---- waypoints ----
def crystal(name, color):
    """Facets with a bright edge. Four frames in which a light runs up."""
    color = tuple(int(color[i:i + 2], 16) for i in (0, 2, 4))
    frames = 8
    img = Image.new("RGBA", (16, 16 * frames))
    for frame in range(frames):
        rng = random.Random(name)
        run = 16 - frame * 24 / frames
        for y in range(16):
            for x in range(16):
                facet = 1.12 if (x // 4 + y // 6) % 2 else 0.86
                light = facet * rng.uniform(0.94, 1.06) * (1.25 if x % 8 == 0 else 1)
                glow = max(0, 1 - abs(y + x * 0.3 - run) / 3.5)
                base = [min(255, c * light) for c in color]
                img.putpixel((x, frame * 16 + y), tuple(int(c + (255 - c) * (0.12 + 0.6 * glow)) for c in base) + (255,))
    save(img, f"block/waypoint_{name}.png")
    write(RES / f"assets/crystalbound/textures/block/waypoint_{name}.png.mcmeta", {"animation": {"frametime": 3, "interpolate": True}})


def waypoint_stone():
    """Rows 0 to 7: dark stone with a golden rim, 8 to 11: gold, 12 to 15: the top of the steps."""
    rng = random.Random(21)
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            if y < 8:
                color, light = (84, 80, 104), 1.2 if y == 0 else 0.7 if y == 7 or (x + y // 4 * 4) % 8 == 7 else 1
            elif y < 12:
                color, light = (226, 176, 74), (1.2, 1, 0.9, 0.72)[y - 8]
            else:
                color, light = (108, 104, 132), 0.8 if x % 8 == 7 or y == 15 else 1.08
            img.putpixel((x, y), shade(color, light * rng.uniform(0.92, 1.08)))
    save(img, "block/waypoint_stone.png")


def waypoint_model():
    """The shape. Each colour only adds its crystal."""
    def box(low, high, uv, texture="#stone", top=None, turned=0, glow=False):
        faces = {}
        for side in ("north", "south", "east", "west", "up", "down"):
            w = high[2] - low[2] if side in ("east", "west") else high[0] - low[0]
            h = high[2] - low[2] if side in ("up", "down") else high[1] - low[1]
            u, v = top if top and side == "up" else uv
            faces[side] = {"uv": [u, v, min(16, u + w), min(16, v + h)], "texture": texture}
        out = {"from": low, "to": high, "faces": faces}
        if turned:
            out["rotation"] = {"origin": [8, 8, 8], "axis": "y", "angle": turned}
        if glow:
            out |= {"light_emission": 14, "shade": False}
        return out
    boxes = [box([1, 0, 1], [15, 2, 15], [0, 0], top=[0, 0]), box([2, 2, 2], [14, 3, 14], [0, 8], top=[0, 0]), box([3, 3, 3], [13, 5, 13], [0, 0], top=[0, 0]),
             box([5, 5, 5], [11, 6, 11], [0, 8])]
    # Runes in the steps, in the colour of the crystal.
    for x in (3, 7, 11):
        boxes += [box([x, 0.6, 0.9], [x + 2, 1.4, 15.1], [x, 4], "#crystal", glow=True), box([0.9, 0.6, x], [15.1, 1.4, x + 2], [x, 4], "#crystal", glow=True)]
    # Four golden claws that hold it.
    for x in (3.4, 11.4):
        for z in (3.4, 11.4):
            boxes += [box([x, 5, z], [x + 1.2, 9.5, z + 1.2], [0, 8]), box([x + (0.5 if x < 8 else -0.5), 9, z + (0.5 if z < 8 else -0.5)], [x + (1.7 if x < 8 else 0.7), 11, z + (1.7 if z < 8 else 0.7)], [4, 8])]
    for low, high, half in ((7, 8.2, 1), (8.2, 9.8, 1.9), (9.8, 14.6, 2.8), (14.6, 16.2, 1.9), (16.2, 17.6, 1), (17.6, 18.6, 0.5)):
        boxes.append(box([8 - half, low, 8 - half], [8 + half, high, 8 + half], [8 - half, 16 - (high - 2.6)], "#crystal", turned=45, glow=True))
    for b in boxes:
        for face in b["faces"].values():
            face["uv"] = [round(max(0, min(16, x)), 3) for x in face["uv"]]
    return {"parent": "minecraft:block/block", "textures": {"particle": "crystalbound:block/waypoint_stone", "stone": "crystalbound:block/waypoint_stone"},
            "display": {"gui": {"rotation": [30, 225, 0], "translation": [0, -0.9, 0], "scale": [0.6, 0.6, 0.6]}, "fixed": {"scale": [0.5, 0.5, 0.5]},
                        "ground": {"translation": [0, 3, 0], "scale": [0.3, 0.3, 0.3]},
                        "firstperson_righthand": {"rotation": [0, 45, 0], "translation": [0, 1, 0], "scale": [0.3, 0.3, 0.3]},
                        "firstperson_lefthand": {"rotation": [0, 225, 0], "translation": [0, 1, 0], "scale": [0.3, 0.3, 0.3]}}, "elements": boxes}


def waypoint_marker():
    """White, so that the HUD can give it any colour."""
    img = Image.new("RGBA", (11, 11))
    for x in range(11):
        for y in range(11):
            far = abs(x - 5) + abs(y - 5)
            if far <= 5:
                light = 0 if far == 5 else 255 if far == 4 else 150 if x + y > 10 else 205
                light = 255 if far <= 1 else light
                img.putpixel((x, y), (light, light, light, 255 if light else 210))
    save(img, "gui/sprites/hud/waypoint.png")
    # The map of the mod Diorama shows its icons as they are.
    for name, (_, color) in COLORS.items():
        tinted = img.copy()
        for x in range(11):
            for y in range(11):
                light, _, _, alpha = img.getpixel((x, y))
                tinted.putpixel((x, y), tuple(c * light // 255 for c in bytes.fromhex(color)) + (255 if alpha else 0,))
        save(tinted, f"waypoint_icons/waypoint_{name}.png")


def waypoints(assets, data):
    waypoint_stone()
    waypoint_marker()
    write(assets / "models/block/waypoint.json", waypoint_model())
    for name, (title, color) in COLORS.items():
        crystal(name, color)
        write(assets / f"models/block/waypoint_{name}.json", {"parent": "crystalbound:block/waypoint", "textures": {"crystal": f"crystalbound:block/waypoint_{name}"}})
        TEXTS[f"color.crystalbound.{name}"] = title
    write(assets / "blockstates/waypoint.json", {"variants": {f"color={name}": {"model": f"crystalbound:block/waypoint_{name}"} for name in COLORS}})
    models = {name: {"type": "minecraft:model", "model": f"crystalbound:block/waypoint_{name}"} for name in COLORS}
    write(assets / "items/waypoint.json", {"model": {"type": "minecraft:select", "property": "minecraft:block_state", "block_state_property": "color",
          "cases": [{"when": name, "model": models[name]} for name in COLORS], "fallback": models["amethyst"]}})
    write(data / "recipe/waypoint.json", recipe("minecraft:crafting_shaped", "misc", {"E": "#crystalbound:essences", "C": "#minecraft:stone_crafting_materials"}, [" E ", "CEC", "CCC"], "waypoint", 2))
    write(data / "recipe_packs/waypoints.json", {"icon": "crystalbound:waypoint", "level": 3, "cost": 1, "recipes": ["crystalbound:waypoint"]})
    write(data / "loot_table/blocks/waypoint.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": "crystalbound:waypoint"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def preview():
    sheet = Image.new("RGBA", (5 * 220, 440), (120, 150, 180, 255))
    for i, name in enumerate(PACKS):
        for row, yaw in enumerate((math.pi - 0.55, math.pi + 0.9)):
            p = model(name)
            p.paint()
            sheet.alpha_composite(p.preview(yaw=yaw, zoom=9), (i * 220, row * 220))
    sheet.save("../packs_preview.png")


def main():
    assets, data = RES / "assets/crystalbound", RES / "data/crystalbound"
    backpacks(assets, data)
    waypoints(assets, data)
    lang_file = assets / "lang/en_us.json"
    write(lang_file, json.loads(lang_file.read_text()) | TEXTS)
    if "preview" in sys.argv:
        preview()
    print(len(PACKS), "backpacks,", len(COLORS), "colours of waypoints")


if __name__ == "__main__":
    main()
