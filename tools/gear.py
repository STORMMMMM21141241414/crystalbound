"""Weapons, armour and accessories out of boss and biome materials: list for the game, pictures, recipes and texts. Used by pals.py."""
import random

from PIL import Image

import realms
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
    "vespergong": (("shriek", "Shriek Set", "All four: every dodge lets out a shriek that hurts enemies close by and throws them back"), ((150, 92, 58), (232, 176, 128), (255, 214, 130)),
                   ("echobow", "Echobow", "bow", "neutral", "A heavy shot rings on and hits up to three enemies around with half its strength"),
                   ("silent_chime", "Silent Chime", "After a dodge nobody hears you for three seconds: enemies lose you"), "sounding_membrane", 10),
    "cindrak": (("ash_king", "Ash King Set", "All four: whoever bites or beats you catches fire"), ((66, 56, 62), (214, 92, 40), (255, 178, 60)),
                ("crownbrand", "Crownbrand", "sword", "fire", "Every third hit bursts into slag and sets enemies around on fire"),
                ("living_slag", "Living Slag", "Your posture recovers twice as fast"), "slag_crown_spike", 15),
    "mycelia": (("matron", "Matron Set", "All four: poison cannot hurt you, and every defeated enemy heals you by two hearts"), ((98, 68, 146), (178, 226, 214), (110, 246, 214)),
                ("sporecaller", "Sporecaller", "staff", "plant", "Heavy bolts burst into spores that poison all enemies around"),
                ("spore_child", "Spore Child", "When you are hurt, a little mushroom appears and draws enemies away from you, every 20 seconds"), "matron_veil", 20),
    "prismara": (("weaver", "Weaver Set", "All four: you do 15 % more damage to slowed enemies"), ((128, 84, 176), (226, 188, 246), (255, 160, 250)),
                 ("shardweaver", "Shardweaver", "bow", "earth", "A heavy shot spins a net that hurts and slows all enemies around its target"),
                 ("sixth_eye", "Sixth Eye", "A light shows the weak side of enemies. From there you do 25 % more damage"), "shardsilk", 25),
    "ossuron": (("colossus", "Colossus Set", "All four: three more hearts, and nothing pushes you back"), ((212, 200, 168), (150, 122, 80), (214, 58, 50)),
                ("bonepillar", "Bonepillar", "spear", "earth", "Every third hit breaks up the ground behind the enemy and throws everybody there into the air"),
                ("still_heart", "Still Heart", "Once in five minutes you survive a deadly hit with half a heart"), "titan_vertebra", 30),
    "karkathel": (("drowned_keep", "Drowned Keep Set", "All four: you breathe under water, and blocking costs a third less posture"), ((58, 126, 132), (222, 128, 84), (150, 240, 246)),
                  ("keeptide", "Keeptide", "sword", "water", "Every third hit sends out a wave that hurts enemies and washes them away"),
                  ("tiny_temple", "Tiny Temple", "Takes one hit for you, every 30 seconds"), "temple_shell", 35),
    "hrimgard": (("tusk", "Tusk Set", "All four: every third hit and every heavy hit freezes the enemy to the spot"), ((188, 210, 230), (106, 132, 176), (150, 226, 255)),
                 ("hrimtusk", "Hrimtusk", "spear", "water", "A heavy hit bursts into ice splinters around the enemy"),
                 ("frozen_breath", "Frozen Breath", "Whoever bites or beats you is slowed by frost"), "glacier_ivory", 40),
    "nihilex": (("hollow", "Hollow Set", "All four: for two seconds after a dodge you do 35 % more damage"), ((44, 32, 66), (122, 66, 206), (206, 150, 255)),
                ("gazebreaker", "Gazebreaker", "staff", "neutral", "Heavy bolts become a look that goes through everybody behind the enemy"),
                ("fifth_hand", "Fifth Hand", "Holds a third accessory for you"), "hollow_iris", 45),
}
# id: name, kind, boss, text
SHIELDS = {
    "slag_bulwark": ("Slag Bulwark", "kite", "cindrak", "Keeps the damage it blocks. Your next heavy hit gives it back as fire"),
    "temple_gate": ("Temple Gate", "tower", "karkathel", "Once a minute a great wave breaks out instead of you losing your balance"),
    "ivory_wall": ("Ivory Wall", "tower", "hrimgard", "Blocks even a red attack, every 30 seconds"),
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


def drawn(shape):
    """A picture out of a function that says which colour is at a place seen from the middle. The outline is added."""
    grid = [[shape(x - 7.5, y - 7.5) or "." for x in range(16)] for y in range(16)]

    def solid(x, y):
        return 0 <= x < 16 and 0 <= y < 16 and grid[y][x] != "."
    return ["".join("o" if not solid(x, y) and any(solid(x + a, y + b) for a, b in ((0, 1), (1, 0), (0, -1), (-1, 0))) else grid[y][x] for x in range(16)) for y in range(16)]


def lit(x, y):
    return "h" if x + y < -4 else "d" if x + y > 4 else "b"


def eye(x, y):
    r = (x / 6.4) ** 2 + (y / 4.2) ** 2
    if r < 1:
        c = (x * x + y * y) ** .5
        return "o" if c < 1.2 else "G" if c < 2.6 else "t" if c < 3.4 else "w" if r < .8 else "b"


RELICS |= {
    "silent_chime": drawn(lambda x, y: "t" if abs(x) < 1 and -7 < y < -4 else lit(x, y) if y > -4.6 and y < 3 and abs(x) < 2.6 + (y + 5) * .36 else "T" if 3 <= y < 4.6 and abs(x) < 6 else "G" if y > 4 and x * x + (y - 5) ** 2 < 3 else None),
    "living_slag": drawn(lambda x, y: (("G" if abs(x - y * .5 + 1) < .8 or abs(x + y * .7 - 1) < .7 else lit(x, y)) if (x / 6.4) ** 2 + ((y - 1) / 5) ** 2 < 1 + .12 * ((x * 3 + y * 5) % 3 - 1) else None)),
    "spore_child": drawn(lambda x, y: ("t" if (x + 2.5) ** 2 + (y + 3.5) ** 2 < 1.7 or (x - 2.5) ** 2 + (y + 2) ** 2 < 1.2 else lit(x, y + 3)) if (x / 6.2) ** 2 + ((y + .5) / 6) ** 2 < 1 and y < 0 else
                         ("G" if abs(abs(x) - 1.5) < .6 and 1 < y < 3 else "w") if 0 <= y < 5 and abs(x) < 3 else "T" if 5 <= y < 6.4 and 1 < abs(x) < 2.8 else None),
    "sixth_eye": drawn(lambda x, y: eye(x, y) or ("t" if abs(x) + abs(abs(y) - 5.4) < 1.4 or abs(abs(x) - 4) + abs(abs(y) - 4.6) < 1.2 else None)),
    "still_heart": drawn(lambda x, y: ("t" if abs(x) < .7 and abs(y) < 5.5 or abs(abs(y + 1) - 1.5) < .6 and abs(x) < 4 else "G" if (x + 2.5) ** 2 + (y + 3) ** 2 < 2 else lit(x, y)) if
                         ((x + 2.9) ** 2 + (y + 2) ** 2 < 12 or (x - 2.9) ** 2 + (y + 2) ** 2 < 12 or abs(x) + (y - 0) < 5.8 and y > -1) else None),
    "tiny_temple": drawn(lambda x, y: ("G" if x * x + (y + 3.4) ** 2 < 1.4 else lit(x, y)) if x * x + (y + 1.6) ** 2 < 24 and y < -1.6 else "t" if -1.6 <= y < -.4 and abs(x) < 6 else
                         ("w" if abs(abs(x) - 4.2) < 1 or abs(x) < .8 else "G" if y > 1.4 else "T") if -.4 <= y < 4.4 and abs(x) < 5.2 else "t" if 4.4 <= y < 6.5 and abs(x) < 6.4 else None),
    "frozen_breath": drawn(lambda x, y: ("G" if (x + 1) ** 2 + (y - 1) ** 2 < 5 and int(x * 2 + y * 3) % 3 else "h" if x < -2.6 and y < 1 else "w" if (x * 3 + y * 5) % 7 < 1.2 else "b") if x * x + (y - 1.4) ** 2 < 28 else
                           "t" if abs(x) < 2 and -6.4 < y < -3 else "T" if abs(x) < 1.2 and y < -6 else None),
    "fifth_hand": drawn(lambda x, y: ("G" if x * x + (y - 2) ** 2 < 2 else lit(x, y)) if abs(x) < 3.6 and -.6 < y < 5 else "b" if y <= -.6 and any(abs(x - a) < .8 and y > b for a, b in ((-3, -4.6), (-1, -6.6), (1, -6.2), (3, -4.4))) else
                        "d" if 3.6 <= x < 6.6 and abs(y - 5 + x) < 1.4 else "t" if abs(x) < 3 and 5 <= y < 6.6 else None),
}


def shield_shape(kind, sign):
    """The front of a shield with a rim and a sign on it."""
    def inside(x, y, less=0):
        if kind == "buckler":
            return x * x + y * y < (5.6 - less) ** 2
        if kind == "kite":
            return abs(x) < (5.8 - less if y < -1 else (5.8 - less) * (1 - ((y + 1) / 8.6) ** 1.8)) and y > -7.4 + less and y < 7.4 - less
        return abs(x) < 5.4 - less and abs(y) < 7.4 - less and abs(x) + abs(y) < 11.6 - less
    return drawn(lambda x, y: None if not inside(x, y) else ("t" if x + y < 2 else "T") if not inside(x, y, 1.3) else sign(x, y) or lit(x, y))


SIGNS = {
    "slag_bulwark": lambda x, y: "G" if y > -3.6 and y < 1.4 and abs(x) < 3.2 and y > -1.4 - 2.4 * (abs(x) % 2 < .9) else None,
    "temple_gate": lambda x, y: "h" if y < -2.6 and y > -5.6 and abs(x) < y + 6.6 else "h" if -2.6 < y < 4.4 and abs(abs(x) - 2.4) < .7 else "G" if -1 < y < 4.4 and abs(x) < 1.6 else "h" if 4.4 <= y < 5.6 and abs(x) < 3.6 else None,
    "ivory_wall": lambda x, y: "w" if abs((x * x + (y - 3) ** 2) ** .5 - 3.4) < .9 and y > -2 and abs(x) > 1 else "G" if abs(x) + abs(y + 3) < 2 else None,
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


def shield(write, assets, name, kind, colors, sign):
    """The picture with some depth, held in front of the arm, and turned to the front while blocking."""
    sprite(f"item/{name}.png", shield_shape(kind, sign), palette(colors))
    big = {"buckler": .95, "kite": 1.15, "tower": 1.35}[kind]

    # For the eyes of the holder much smaller, and only its upper part reaches into the picture.
    low = big * .52

    def hand(rotation, right, left, size=big):
        return {hand: {"rotation": [rotation[0], turn, rotation[2]], "translation": place, "scale": [size] * 3} for hand, place, turn in (right, left)}

    def eyes(x, top, turn, tilt):
        """Its upper edge {top} below the middle of the view."""
        place = [x, round((.52 - top - low / 2) * 16, 2), 0]
        return hand([0, 0, tilt], ("firstperson_righthand", place, turn), ("firstperson_lefthand", place, turn), round(low, 3))
    rest = hand([0, 0, 0], ("thirdperson_righthand", [2.5, 3, 1], 90), ("thirdperson_lefthand", [2.5, 3, 1], -90))
    rest |= eyes(.5, .27, 10, -4)
    block = hand([35, 0, 0], ("thirdperson_righthand", [2, 4, -2], 45), ("thirdperson_lefthand", [2, 4, -2], -45))
    block |= eyes(-3, .14, 0, -4)
    texture = {"layer0": "crystalbound:item/" + name}
    write(assets / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": texture, "display": rest})
    write(assets / f"models/item/{name}_blocking.json", {"parent": "minecraft:item/generated", "textures": texture, "display": block})
    write(assets / f"items/{name}.json", {"model": {"type": "minecraft:condition", "property": "minecraft:using_item",
                                                    "on_false": {"type": "minecraft:model", "model": "crystalbound:item/" + name},
                                                    "on_true": {"type": "minecraft:model", "model": f"crystalbound:item/{name}_blocking"}}})


def generate(write, assets, data, lang, item):
    sets, weapons, accessories, shields = [], [], [], []
    for kind in ("buckler", "kite", "tower"):
        lang["shield.crystalbound." + kind] = {"buckler": "Buckler", "kite": "Kite Shield", "tower": "Tower Shield"}[kind]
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

    # What follows makes the pictures and texts of one thing and notes it for the game. origin: where it comes from, {"boss": True} or {"realm": id}.
    def armor(name, title, bonus, colors, level, material, seed, **origin):
        sets.append({"id": name, "level": level, "material": material, **origin})
        for part, rows in ICONS.items():
            sprite(f"item/{name}_{part}.png", rows, palette(colors))
            item(assets, f"{name}_{part}")
            lang[f"item.crystalbound.{name}_{part}"] = title.removesuffix(" Set") + " " + part.capitalize()
        armour(name, colors, seed)
        layer = [{"texture": "crystalbound:" + name}]
        write(assets / f"equipment/{name}.json", {"layers": {"humanoid": layer, "humanoid_baby": layer, "humanoid_leggings": layer}})
        lang["set.crystalbound." + name], lang[f"set.crystalbound.{name}.info"] = title, bonus

    def arms(name, title, kind, element, text, colors, level, material, extra="", **origin):
        weapons.append({"id": name, "kind": kind, "level": level, "element": element, "material": material, **origin})
        pal = palette(colors)
        if kind == "bow":
            names = [name] + [f"{name}_pulling_{i}" for i in range(3)]
            for n, rows in zip(names, bow_frames()):
                sprite(f"item/{n}.png", rows, pal)
                write(assets / f"models/item/{n}.json", {"parent": "minecraft:item/bow", "textures": {"layer0": "crystalbound:item/" + n}})

            def model(n):
                return {"type": "minecraft:model", "model": "crystalbound:item/" + n}
            write(assets / f"items/{name}.json", {"model": {"type": "minecraft:condition", "property": "minecraft:using_item", "on_false": model(name), "on_true": {
                "type": "minecraft:range_dispatch", "property": "minecraft:use_duration", "scale": 0.05, "fallback": model(names[1]),
                "entries": [{"threshold": .65, "model": model(names[2])}, {"threshold": .9, "model": model(names[3])}]}}})
        else:
            rows = [list(row.ljust(16, ".")) for row in {"sword": SWORD, "spear": SPEAR, "staff": STAFF}[kind]]
            for pixel in filter(None, extra.split(",")):
                x, y, color = pixel.split()
                rows[int(y)][int(x)] = color
            sprite(f"item/{name}.png", ["".join(row) for row in rows], pal)
            item(assets, name, "handheld")
        lang["item.crystalbound." + name], lang[f"item.crystalbound.{name}.info"] = title, text

    def accessory(name, title, text, colors, rows, **origin):
        accessories.append({"id": name, **origin})
        sprite(f"item/{name}.png", rows, palette(colors))
        item(assets, name)
        lang["item.crystalbound." + name], lang[f"item.crystalbound.{name}.info"] = title, text

    def guard(name, title, kind, text, colors, sign, level, material, **origin):
        shields.append({"id": name, "kind": kind, "level": level, "material": material, **origin})
        shield(write, assets, name, kind, colors, sign)
        lang["item.crystalbound." + name], lang[f"item.crystalbound.{name}.info"] = title, text

    for boss, ((set_id, set_name, bonus), colors, (arm, arm_name, kind, element, text), (relic, relic_name, relic_text), material, level) in BOSSES.items():
        # As strong as normal gear five levels above.
        armor(set_id, set_name, bonus, colors, level + 5, material, boss, boss=True)
        arms(arm, arm_name, kind, element, text, colors, level + 5, material, boss=True)
        accessory(relic, relic_name, relic_text, colors, RELICS[relic], boss=True)
        for part in ICONS:
            recipe(f"{set_id}_{part}", shapes[part], material)
        recipe(arm, shapes["weapon"], material)
    for name, (title, kind, boss, text) in SHIELDS.items():
        colors, material, level = BOSSES[boss][1], BOSSES[boss][4], BOSSES[boss][5]
        guard(name, title, kind, text, colors, SIGNS[name], level + 5, material, boss=True)
        recipe(name, ["MMM", "MCM", " M "], material)
    for r in realms.REALMS:
        level, material = r.level[1], r.material[0]
        armor(*r.armor, level, material, r.id, realm=r.id)
        for (name, title, kind, text, colors, extra), k in zip(r.weapons, r.kinds):
            arms(name, title, kind, k.element, text, colors, level, material, extra, realm=r.id)
        name, title, text, colors = r.accessory
        accessory(name, title, text, colors, drawn(realms.PICTURES[name]), realm=r.id)
        for name, (title, kind, _, text, colors, sign) in r.shields.items():
            guard(name, title, kind, text, colors, sign, level, material, realm=r.id)
    realms.recipes(write, data)
    write(assets.parent.parent / "crystalbound_gear.json", {"sets": sets, "weapons": weapons, "accessories": accessories, "shields": shields})
