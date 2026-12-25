"""The Reinforcing Forge: block model, textures, menu, fittings, recipes and texts. Used by pals.py."""
import random

from PIL import Image, ImageDraw

from make_textures import save, shade, sprite

FITTINGS = {
    "gentle": ("Gentle Fitting", "Makes a tool mine blocks whole. Mount it at a Reinforcing Forge", (236, 230, 246),
               ["silk", "silk", "silk", "silk", "#essences", "sap", "sap", "sap", "sap"]),
    "prospector": ("Prospector Fitting", "Makes a tool find more in ores. Mount it at a Reinforcing Forge", (104, 214, 190),
                   ["core_dust", "claw", "core_dust", "claw", "#essences", "claw", "core_dust", "claw", "core_dust"]),
}
FITTING = ["............", "..oooooooo..", ".ommmmmmmmo.", ".omoooooomo.", ".omohbbdomo.", "omoohwbbdomo", "omoobbbbdomo", ".omobbbddmo.",
           ".omooddoomo.", ".ommmmmmmmo.", "..oo.oo.oo..", "..oo....oo.."]
TEXTS = {
    "block.crystalbound.reinforcing_forge": "Reinforcing Forge",
    "item.crystalbound.reinforced": "%s +%s",
    "screen.crystalbound.forge.reinforce": "Reinforce",
    "screen.crystalbound.forge.reinforce.info": "Makes a weapon, armor or shield stronger, up to +10. It never fails. Takes essence, and from +6 also a rare part",
    "screen.crystalbound.forge.repair": "Repair",
    "screen.crystalbound.forge.repair.info": "Every essence restores 20 % durability",
    "screen.crystalbound.forge.mount": "Mount fitting",
    "screen.crystalbound.forge.mount.info": "Puts a fitting on a tool. A former fitting is lost",
    "screen.crystalbound.forge.only_tools": "Fittings are for tools only",
    "screen.crystalbound.forge.needs_essence": "Needs %s × %s",
    "screen.crystalbound.forge.needs_essences": "Needs %s essences of one kind",
    "screen.crystalbound.forge.needs_part": "Needs a rare part: a pristine part or boss material",
    "screen.crystalbound.forge.needs_own_part": "Needs a rare part from where this item comes from",
    "message.crystalbound.no_enchanting": "Its magic has faded. Use a Reinforcing Forge instead",
}


def noise(name, color, amount, seed, paint=None):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            img.putpixel((x, y), shade(color, 1 + rng.uniform(-amount, amount)))
    if paint:
        paint(ImageDraw.Draw(img), img)
    save(img, f"block/{name}.png")


def bricks(d, img):
    for y in range(0, 16, 4):
        d.line((0, y + 3, 15, y + 3), fill=(38, 36, 44))
        for x in range(4 if y % 8 else 0, 16, 8):
            d.line((x, y, x, y + 2), fill=(38, 36, 44))
        for x in range(16):
            if img.getpixel((x, y))[0] > 45:
                img.putpixel((x, y), shade(img.getpixel((x, y)), 1.25))


def metal(d, img):
    d.rectangle((0, 0, 15, 15), outline=(150, 108, 48))
    d.line((0, 0, 15, 0), fill=(236, 190, 98))
    d.line((0, 0, 0, 15), fill=(214, 164, 78))
    for x, y in ((2, 2), (13, 2), (2, 13), (13, 13)):
        d.point((x, y), fill=(255, 224, 150))


def glow(d, img):
    for i, color in enumerate([(196, 74, 26), (242, 128, 36), (255, 190, 72), (255, 236, 160)]):
        d.polygon([(8, i * 2), (15 - i * 2, 8), (8, 15 - i * 2), (i * 2, 8)], fill=color)


def cube(start, end, texture, light=0):
    faces = {}
    for face in ("north", "south", "east", "west", "up", "down"):
        a, b = {"n": (0, 1), "s": (0, 1), "e": (2, 1), "w": (2, 1), "u": (0, 2), "d": (0, 2)}[face[0]]
        uv = [start[a], start[b], end[a], end[b]]
        if b == 1:
            uv[1], uv[3] = 16 - end[1], 16 - start[1]
        faces[face] = {"uv": uv, "texture": "#" + texture}
    result = {"from": start, "to": end, "faces": faces}
    if light:
        result["light_emission"] = light
    return result


def menu():
    img = Image.new("RGBA", (256, 256))
    d = ImageDraw.Draw(img)
    rng = random.Random(5)
    w, h = 176, 176
    d.rectangle((0, 0, w - 1, h - 1), fill=(18, 14, 20))
    for x in range(1, w - 1):
        for y in range(1, h - 1):
            if x < 4 or y < 4 or x >= w - 4 or y >= h - 4:
                f = 1.2 if x < 2 or y < 2 else .7 if x >= w - 2 or y >= h - 2 else 1
                img.putpixel((x, y), shade((190, 138, 62), f))
            else:
                img.putpixel((x, y), shade((54, 48, 62), 1 + rng.uniform(-.05, .05) - .15 * y / h))
    d.rectangle((3, 3, w - 4, h - 4), outline=(28, 22, 32))
    for x, y in ((2, 2), (w - 6, 2), (2, h - 6), (w - 6, h - 6)):
        d.rectangle((x, y, x + 3, y + 3), fill=(255, 220, 140), outline=(120, 82, 34))
    d.line((8, 18, w - 9, 18), fill=(150, 108, 48))
    # Embers around the item
    for r, color in ((17, (74, 44, 50)), (15, (112, 56, 44)), (13, (168, 84, 40))):
        d.rectangle((34 - r, 46 - r, 33 + r, 45 + r), outline=color)
    slots = [(26, 38), (17, 62), (35, 62)] + [(8 + x * 18, 94 + y * 18) for y in range(3) for x in range(9)] + [(8 + x * 18, 152) for x in range(9)]
    for x, y in slots:
        d.rectangle((x - 1, y - 1, x + 16, y + 16), fill=(28, 24, 34))
        d.line((x - 1, y - 1, x + 16, y - 1), fill=(14, 11, 17))
        d.line((x - 1, y - 1, x - 1, y + 16), fill=(14, 11, 17))
        d.line((x - 1, y + 16, x + 16, y + 16), fill=(104, 92, 116))
        d.line((x + 16, y - 1, x + 16, y + 16), fill=(104, 92, 116))
    # What belongs into the empty slots: a drop of essence and a crystal
    d.ellipse((21, 66, 28, 73), outline=(74, 66, 88))
    d.polygon([(43, 64), (47, 69), (43, 76), (39, 69)], outline=(74, 66, 88))
    save(img, "gui/forge.png")


def generate(write, assets, data, lang, item):
    noise("forge_stone", (82, 80, 92), .1, 1, bricks)
    noise("forge_metal", (86, 74, 98), .06, 2, metal)
    noise("forge_glow", (150, 52, 24), .1, 3, glow)
    parts = [cube([1, 0, 1], [15, 4, 15], "stone"), cube([3, 4, 3], [13, 9, 13], "stone"), cube([0, 9, 1], [16, 13, 15], "metal"),
             cube([4, 5, 2.5], [12, 8, 13.5], "glow", 12), cube([3, 13, 3], [13, 14, 13], "glow", 12)]
    parts += [cube([x, 13, z], [x + 3, 15.5, z + 3], "metal") for x in (0, 13) for z in (1, 12)]
    write(assets / "models/block/reinforcing_forge.json", {"parent": "minecraft:block/block", "textures": {
        "particle": "crystalbound:block/forge_stone", **{t: f"crystalbound:block/forge_{t}" for t in ("stone", "metal", "glow")}}, "elements": parts})
    write(assets / "blockstates/reinforcing_forge.json", {"variants": {
        f"facing={side}": {"model": "crystalbound:block/reinforcing_forge", **({"y": y} if y else {})}
        for side, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    write(assets / "items/reinforcing_forge.json", {"model": {"type": "minecraft:model", "model": "crystalbound:block/reinforcing_forge"}})
    write(data / "loot_table/blocks/reinforcing_forge.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": "crystalbound:reinforcing_forge"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    write(data.parent / "minecraft/tags/block/mineable/pickaxe.json", {"values": ["crystalbound:reinforcing_forge", "crystalbound:waypoint"]})
    write(data / "recipe/reinforcing_forge.json", {"type": "minecraft:crafting_shaped", "category": "misc",
          "key": {"C": "minecraft:copper_ingot", "E": "#crystalbound:essences", "S": "minecraft:cobblestone", "F": "minecraft:furnace"},
          "pattern": ["CEC", "SFS", "SSS"], "result": {"id": "crystalbound:reinforcing_forge", "count": 1}})
    for name, (title, info, color, parts) in FITTINGS.items():
        sprite(f"item/{name}_fitting.png", FITTING, dict(o=(44, 34, 40), m=(204, 154, 72), b=color, h=shade(color, 1.2)[:3], d=shade(color, .7)[:3], w=(255, 255, 255)))
        item(assets, name + "_fitting")
        lang[f"item.crystalbound.{name}_fitting"] = title
        lang[f"item.crystalbound.{name}_fitting.info"] = info
        letters = {p: "ABCDEF"[i] for i, p in enumerate(dict.fromkeys(parts))}
        write(data / f"recipe/{name}_fitting.json", {"type": "minecraft:crafting_shaped", "category": "equipment",
              "key": {v: "#crystalbound:essences" if p == "#essences" else "crystalbound:" + p for p, v in letters.items()},
              "pattern": ["".join(letters[p] for p in parts[i:i + 3]) for i in (0, 3, 6)], "result": {"id": f"crystalbound:{name}_fitting", "count": 1}})
    menu()
    lang.update(TEXTS)
