"""Weapons, armour and accessories out of boss and biome materials: list for the game, pictures, recipes and texts. Used by pals.py."""
import random

from PIL import Image

from make_textures import save, shade, sprite

# boss: set (id, name, bonus), colours (plate, trim, glow), weapon (id, name, kind, element, text), relic (id, name, text), material, level of the boss
BOSSES = {
    "gulgrath": (("bogmaw", "Bogmaw Set", "All four: you walk through water like on land, and little pushes you back"), ((74, 96, 48), (206, 92, 116), (246, 192, 64)),
                 ("tonguelash", "Tonguelash", "spear", "water", "Every third hit pulls the enemy to you"),
                 ("lantern_rod", "Lantern Rod", "Draws loot on the ground towards you"), "bog_maw_tongue", 5),
    "solareth": (("sunfire", "Sunfire Set", "All four: fire cannot hurt you, and burning enemies take 10 % more damage"), ((236, 226, 206), (222, 160, 52), (255, 126, 40)),
                 ("daybreak", "Daybreak", "bow", "fire", "A heavy shot bursts into sunlight and sets enemies around on fire"),
                 ("halo_shard", "Halo Shard", "Fire heals you instead of hurting you"), "sun_feather", 50),
    "noctyrr": (("stormlord", "Stormlord Set", "All four: you are 10 % faster, and every dodge strikes enemies close by with lightning"), ((46, 50, 64), (92, 116, 236), (255, 214, 60)),
                ("nightbolt", "Nightbolt", "sword", "lightning", "Every third hit calls lightning on up to three enemies"),
                ("bolt_prong", "Bolt Prong", "Lightning fills your focus, whether you strike with it or are struck"), "storm_scale", 50),
}

SWORD = ["............ooo.", "...........oGbo.", "..........ohGbo.", ".........ohbGo..", "........ohbGo...", ".......ohbGo....", "......ohbGo.....", ".o...ohbGo......",
         ".toohobGo.......", ".otothdo........", "..ottoo.........", "..oeott.........", ".oeo.oto........", "oeo...oo........", "oTo.............", ".o.............."]
SPEAR = ["...........ooooo", "..........ohGGbo", ".........ohbGbbo", ".........obGbbdo", ".........otbbdo.", "........oettdo..", ".......oemooo...", "......oemo......",
         ".....oemo.......", "....oemo........", "...oemo.........", "..otmo..........", ".oemo...........", "oemo............", "otTo............", ".oo............."]
STAFF = ["...........ooo..", "..........obGbo.", ".........o.bGGbo", ".........otbGbho", "........otto.bo.", ".......oemttoo..", "......oemo.oo...", ".....oemo.......",
         "....oemo........", "...oemo.........", "..oemo..........", ".otmo...........", "oemo............", "oTo.............", ".o..............", "................"]
BOWS = [["......ooooooo...", "....oohbbbbtto..", "...ohbGboooowoo.", "..ohbbo...w.....", ".ohbto...w......", ".obGo...w.......", "ohbo...w........", "obbo..w.........",
         "obo..w..........", "obo.w...........", "obow............", "otw.............", "oto.............", ".oo.............", "................", "................"]]
RELICS = {
    "lantern_rod": ["..........ooo...", ".........oeeeo..", "........oe..oe..", ".......oe....o..", "......oe.....w..", ".....oe.....ooo.", "....oe.....obbbo", "...oe......obGbo",
                    "..oe.......oGGGo", ".oe........obGbo", "oeo........obbbo", "oo..........ooo.", "................", "................", "................", "................"],
    "halo_shard": ["....oooooo......", "..oobGGGGboo....", ".obGooooooGbo...", "obGo......oGbo..", "obo........oGbo.", "oGo.........obo.", "oGo.....o...obo.", "oGo....oGo..oo..",
                   "obo....oho......", ".oo...ohGo......", "......ohbo......", "......obdo......", ".......odo......", "........o.......", "................", "................"],
    "bolt_prong": ["..o.......o.....", ".oGo.....oGo....", ".obo.....obo....", ".obGo...oGbo....", "..obo...obo.....", "..obbo.obbo.....", "...obbobbo......", "....obGbo.......",
                   ".....obo........", ".....oGo........", "....oGbo........", ".....obo........", ".....obo........", ".....odo........", "......o.........", "................"],
}
CROWN = ["................", ".o....o......o..", "oGo..oGo....oGo.", "obo..obo...obbo.", "obbo.obbo.obbbo.", "obbbobbbbobbbo..", "ohbbbbbbbbbbo...", "ohGbbbGbbbdo....",
         "ohbbbbbbbdo.....", "obbbdddddo......", "oooooooo........"]


def palette(colors):
    plate, trim, glow = colors
    return dict(o=shade(plate, .32)[:3], b=plate, h=shade(plate, 1.4)[:3], d=shade(plate, .68)[:3], t=trim, T=shade(trim, .7)[:3], G=glow,
                e=(134, 98, 66), m=(94, 66, 44), w=(222, 222, 226))


def bow_frames():
    """The bow at rest and in three steps of drawing: the string moves away from the wood."""
    frames = []
    for pull in (0, 2, 3, 5):
        img = [["."] * 16 for _ in range(16)]
        # The wood is part of a circle around the lower right.
        for i in range(16):
            for j in range(16):
                r = ((i - 13 - pull * .3) ** 2 + (j - 13 - pull * .3) ** 2) ** .5
                far = 12.4 + pull * .25
                if i + j < 19 and r < far + 1.25 and r > far - 1.25:
                    edge = r > far + .45 or r < far - .7
                    img[j][i] = "o" if edge else "G" if (i - j) % 7 == 3 else "t" if abs(i - j) < 2 else "b"
        ends = ((14, 1), (1, 14))
        middle = (7 + pull, 7 + pull)
        for x, y in ends:
            steps = 24
            for s in range(steps + 1):
                px, py = round(x + (middle[0] - x) * s / steps), round(y + (middle[1] - y) * s / steps)
                if img[py][px] == ".":
                    img[py][px] = "w"
        if pull:
            for s in range(2, middle[0] + 1):
                img[s][s] = "G" if s < 4 else "e"
        frames.append(["".join(row) for row in img])
    return frames


def armour(name, colors, seed):
    """The worn textures, in the layout of Minecraft: 64 x 32, once with helmet, chest and boots and once with the leggings."""
    plate, trim, glow = colors
    rng = random.Random(seed)

    def fill(img, u, v, w, h, base, noise=.08):
        for x in range(u, u + w):
            for y in range(v, v + h):
                bevel = 1.18 if y == v or x == u else .74 if y == v + h - 1 or x == u + w - 1 else 1
                img.putpixel((x, y), shade(base, bevel * (1 + rng.uniform(-noise, noise))))

    def box(img, u, v, w, h, d, base):
        fill(img, u + d, v, w, d, base)
        fill(img, u + d + w, v, w, d, shade(base, .7))
        for x, width in ((u, d), (u + d, w), (u + d + w, d), (u + 2 * d + w, w)):
            fill(img, x, v + d, width, h, base)

    def band(img, u, v, w, color, dash=0):
        for x in range(u, u + w):
            if not dash or x % dash:
                img.putpixel((x, v), shade(color, 1 + rng.uniform(-.1, .1)))

    img = Image.new("RGBA", (64, 32))
    box(img, 0, 0, 8, 8, 8, plate)
    # The face stays open: a visor with cheeks, and a crest on top.
    for x in range(9, 15):
        for y in range(11, 16):
            img.putpixel((x, y), (0, 0, 0, 0))
    for x in (8, 15):
        for y in range(10, 16):
            img.putpixel((x, y), shade(trim, 1.1 - y * .02))
    band(img, 0, 10, 32, trim)
    for y in range(8):
        img.putpixel((11, y), shade(trim, 1.1))
        img.putpixel((12, y), shade(trim, .85))
    for x, y in ((11, 9), (12, 9), (11, 10), (12, 10), (11, 8), (12, 8)):
        img.putpixel((x, y), glow + (255,))
    for x in (3, 20):
        img.putpixel((x, 12), glow + (255,))
    for x in range(0, 32):
        if x < 9 or x > 14:
            if (x * 5) % 3 == 0:
                img.putpixel((x, 15), (0, 0, 0, 0))
    # Chest
    box(img, 16, 16, 8, 12, 4, plate)
    band(img, 16, 28, 24, trim)
    band(img, 16, 29, 24, shade(trim, .7))
    for i, half in enumerate((3, 3, 2, 1)):
        for x in range(24 - half, 24 + half):
            img.putpixel((x, 21 + i), shade(trim, 1.05 - i * .08))
    for x, y in ((23, 22), (24, 22), (23, 23), (24, 23)):
        img.putpixel((x, y), glow + (255,))
    for y in range(21, 28):
        img.putpixel((35, y), shade(trim, 1))
        img.putpixel((36, y), shade(trim, .8))
    # Arms: big shoulders, dark sleeves
    box(img, 40, 16, 4, 12, 4, shade(plate, .8))
    for x in range(40, 56):
        for y in range(20, 24):
            img.putpixel((x, y), shade(plate, 1.25 - (y - 20) * .12))
        img.putpixel((x, 24), shade(trim, 1.1))
        img.putpixel((x, 30), shade(trim, .9))
    for x in (41, 46, 49, 54):
        img.putpixel((x, 22), glow + (255,))
    # Boots: only the lower half of the legs
    box(img, 0, 16, 4, 12, 4, plate)
    for x in range(0, 16):
        for y in range(20, 26):
            img.putpixel((x, y), (0, 0, 0, 0))
        img.putpixel((x, 26), shade(trim, 1.1))
    for x in range(4, 8):
        for y in range(16, 20):
            img.putpixel((x, y), (0, 0, 0, 0))
    img.putpixel((5, 28), glow + (255,))
    img.putpixel((6, 28), glow + (255,))
    save(img, f"entity/equipment/humanoid/{name}.png")
    save(img, f"entity/equipment/humanoid_baby/{name}.png")
    img = Image.new("RGBA", (64, 32))
    box(img, 0, 16, 4, 12, 4, shade(plate, .86))
    for x in range(0, 16):
        img.putpixel((x, 25), shade(trim, 1))
        for y in range(29, 32):
            img.putpixel((x, y), (0, 0, 0, 0))
    for y in range(20, 25):
        img.putpixel((1, y), shade(trim, .9))
    img.putpixel((5, 25), glow + (255,))
    img.putpixel((6, 25), glow + (255,))
    box(img, 16, 16, 8, 12, 4, shade(plate, .86))
    for x in range(16, 40):
        for y in range(16, 27):
            img.putpixel((x, y), (0, 0, 0, 0))
        img.putpixel((x, 27), shade(trim, 1.1))
    img.putpixel((23, 27), glow + (255,))
    img.putpixel((24, 27), glow + (255,))
    save(img, f"entity/equipment/humanoid_leggings/{name}.png")


ICONS = {
    "helmet": ["................", "................", "................", "....oooGGooo....", "...ohhbttbbbo...", "..ohbbbttbbbdo..", "..obbbbttbbbdo..", "..otttttttttTo..",
               "..obbo....obdo..", "..obo......odo..", "..oGo......oGo..", "..obo......odo..", "...o........o..."],
    "chestplate": ["................", "..ooo......ooo..", ".ohhbo....obbdo.", "ohhbbbooooobbbdo", "oGbbbbbttbbbbbGo", "otttbbttttbbTTTo", ".ooobbtGGtbbooo.", "...obbbttbbdo...",
                   "...obbbbbbbdo...", "...ohbbbbbbdo...", "...obbbbbbbdo...", "...otttttttTo...", "...oTTTTTTTTo...", "....oooooooo....", "................", "................"],
    "leggings": ["................", "...oooooooooo...", "...ottttttttTo..", "...ohbbGGbbbdo..", "...obbbbbbbbdo..", "...obbboobbbdo..", "...obbdo.obbdo..", "...obbdo.obbdo..",
                 "...ottTo.ottTo..", "...oGbdo.oGbdo..", "...obbdo.obbdo..", "...obbdo.obbdo..", "...obbdo.obbdo..", "...oooo..oooo...", "................", "................"],
    "boots": ["................", "................", "................", "................", "...oooo..oooo...", "...otto..otto...", "...ohbo..ohbo...", "...obbo..obbo...",
              "...obGo..obGo...", "..oobbo..obboo..", ".ohbbbo..obbbho.", ".otttTo..ottttTo", ".oooooo..ooooooo", "................", "................", "................"],
}


def generate(write, assets, data, lang, item):
    sets, weapons, accessories = [], [], []
    lang["item.crystalbound.crown_fragment"] = "Crown Fragment"
    lang["item.crystalbound.crown_fragment.info"] = "Needed for the chestplate and the weapon of every boss"
    sprite("item/crown_fragment.png", CROWN, palette(((232, 184, 74), (232, 184, 74), (226, 74, 92))))
    item(assets, "crown_fragment")
    shapes = {"helmet": ["MMM", "MMM"], "chestplate": ["M M", "MCM", "M M"], "leggings": ["MM", "MM", "MM"], "boots": ["M M", "M M", "M M"], "weapon": ["MMM", "MCM", "MMM"]}

    def recipe(result, shape, material):
        key = {"M": "crystalbound:" + material}
        if "C" in "".join(shape):
            key["C"] = "crystalbound:crown_fragment"
        write(data / f"recipe/{result}.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "key": key, "pattern": shape,
                                               "result": {"id": "crystalbound:" + result, "count": 1}})

    for boss, ((set_id, set_name, bonus), colors, (arm, arm_name, kind, element, text), (relic, relic_name, relic_text), material, level) in BOSSES.items():
        # As strong as normal gear five levels above.
        sets.append({"id": set_id, "level": level + 5, "material": material, "boss": True})
        weapons.append({"id": arm, "kind": kind, "level": level + 5, "element": element, "material": material, "boss": True})
        accessories.append({"id": relic, "boss": True})
        pal = palette(colors)
        for part, rows in ICONS.items():
            sprite(f"item/{set_id}_{part}.png", rows, pal)
            item(assets, f"{set_id}_{part}")
            lang[f"item.crystalbound.{set_id}_{part}"] = set_name.removesuffix(" Set") + " " + part.capitalize()
            recipe(f"{set_id}_{part}", shapes[part], material)
        armour(set_id, colors, boss)
        layer = [{"texture": "crystalbound:" + set_id}]
        write(assets / f"equipment/{set_id}.json", {"layers": {"humanoid": layer, "humanoid_baby": layer, "humanoid_leggings": layer}})
        lang["set.crystalbound." + set_id], lang[f"set.crystalbound.{set_id}.info"] = set_name, bonus
        if kind == "bow":
            names = [arm] + [f"{arm}_pulling_{i}" for i in range(3)]
            for name, rows in zip(names, bow_frames()):
                sprite(f"item/{name}.png", rows, pal)
                write(assets / f"models/item/{name}.json", {"parent": "minecraft:item/bow", "textures": {"layer0": "crystalbound:item/" + name}})

            def model(name):
                return {"type": "minecraft:model", "model": "crystalbound:item/" + name}
            write(assets / f"items/{arm}.json", {"model": {"type": "minecraft:condition", "property": "minecraft:using_item", "on_false": model(arm), "on_true": {
                "type": "minecraft:range_dispatch", "property": "minecraft:use_duration", "scale": 0.05, "fallback": model(names[1]),
                "entries": [{"threshold": .65, "model": model(names[2])}, {"threshold": .9, "model": model(names[3])}]}}})
        else:
            sprite(f"item/{arm}.png", {"sword": SWORD, "spear": SPEAR, "staff": STAFF}[kind], pal)
            item(assets, arm, "handheld")
        lang["item.crystalbound." + arm], lang[f"item.crystalbound.{arm}.info"] = arm_name, text
        recipe(arm, shapes["weapon"], material)
        sprite(f"item/{relic}.png", RELICS[relic], pal)
        item(assets, relic)
        lang["item.crystalbound." + relic], lang[f"item.crystalbound.{relic}.info"] = relic_name, relic_text
    write(assets.parent.parent / "crystalbound_gear.json", {"sets": sets, "weapons": weapons, "accessories": accessories})
