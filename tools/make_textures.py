"""Paints every texture of the mod. Run from the minecraft-mod folder: python3 tools/make_textures.py"""
import random
from pathlib import Path
from PIL import Image

OUT = Path("src/main/resources/assets/crystalbound/textures")


def shade(c, f):
    return tuple(max(0, min(255, int(x * f))) for x in c[:3]) + (255,)


def save(img, path):
    (OUT / path).parent.mkdir(parents=True, exist_ok=True)
    img.save(OUT / path)


class Skin:
    """Paints boxes in Minecraft's cube UV layout."""

    def __init__(self, seed):
        self.img = Image.new("RGBA", (64, 64))
        self.rng = random.Random(seed)

    def fill(self, x, y, w, h, color, noise=0.1):
        for i in range(x, x + w):
            for j in range(y, y + h):
                self.img.putpixel((i, j), shade(color, 1 + self.rng.uniform(-noise, noise)))

    def box(self, u, v, w, h, d, top, side=None, bottom=None):
        side, bottom = side or top, bottom or side or top
        self.fill(u + d, v, w, d, top)
        self.fill(u + d + w, v, w, d, bottom)
        self.fill(u, v + d, 2 * (w + d), h, side)
        for i in range(u, u + 2 * (w + d)):
            self.img.putpixel((i, v + d + h - 1), shade(bottom, 0.85))

    def px(self, color, *points):
        for p in points:
            self.img.putpixel(p, color + (255,))


def embernewt():
    s = Skin(1)
    dark, belly, glow, hot = (92, 44, 40), (214, 140, 84), (255, 122, 26), (255, 214, 92)
    s.box(0, 0, 8, 5, 10, dark, (112, 52, 44), belly)
    s.box(0, 15, 7, 5, 5, dark, (112, 52, 44), belly)
    s.box(24, 15, 3, 3, 8, dark, (112, 52, 44), belly)
    s.box(46, 15, 3, 4, 3, hot, glow, glow)
    s.box(0, 26, 2, 3, 2, dark)
    s.box(8, 26, 2, 2, 8, hot, glow, glow)
    # Glowing cracks on the back and flanks
    s.px(glow, (11, 2), (12, 3), (12, 4), (11, 5), (16, 2), (15, 3), (15, 4), (16, 5), (16, 6), (11, 7), (12, 8))
    s.px(glow, (2, 11), (3, 12), (4, 12), (7, 11), (20, 11), (21, 12), (22, 12), (25, 11))
    # Face: the front of the head starts at 5,20 and is 7 x 5
    s.px((255, 236, 150), (6, 21), (10, 21), (6, 22), (10, 22))
    s.px((30, 14, 14), (6, 22), (10, 22), (7, 24), (8, 24), (9, 24))
    save(s.img, "entity/embernewt.png")


def mossbuck():
    s = Skin(2)
    fur, moss, wood, muzzle = (112, 84, 58), (86, 132, 58), (124, 92, 56), (168, 138, 104)
    s.box(0, 0, 10, 10, 16, moss, fur, muzzle)
    s.box(0, 26, 6, 7, 7, moss, fur, muzzle)
    s.box(26, 26, 3, 9, 3, fur, fur, (54, 42, 34))
    s.box(38, 26, 1, 8, 1, wood)
    s.box(42, 26, 4, 1, 1, wood)
    s.box(48, 28, 4, 3, 3, muzzle)
    s.box(0, 40, 11, 3, 13, moss, (74, 116, 50))
    for _ in range(30):
        x, y = s.rng.randrange(13, 24), s.rng.randrange(40, 53)
        s.px(s.rng.choice([(122, 168, 74), (232, 214, 120), (62, 100, 44)]), (x, y))
    # Eyes on the sides of the head
    s.px((24, 18, 14), (4, 35), (5, 35), (15, 35), (16, 35))
    s.px((240, 240, 220), (4, 34), (16, 34))
    s.px((48, 34, 30), (52, 31), (53, 31))
    save(s.img, "entity/mossbuck.png")


def sparkweasel():
    s = Skin(3)
    coat, cream, spark, ink = (236, 184, 52), (250, 236, 190), (96, 214, 255), (60, 48, 66)
    s.box(0, 0, 5, 5, 14, coat, coat, cream)
    s.box(0, 19, 5, 4, 5, coat, coat, cream)
    s.box(20, 19, 2, 2, 1, ink)
    s.box(26, 19, 2, 4, 2, ink)
    s.box(0, 28, 2, 2, 6, coat)
    s.box(16, 28, 2, 2, 6, coat)
    s.box(32, 28, 3, 3, 6, spark, spark)
    for z in range(1, 13, 4):
        s.fill(14, z, 5, 2, ink)
    s.px(ink, (6, 25), (8, 25), (7, 26))
    s.px(spark, (5, 24), (9, 24), (5, 25), (9, 25))
    s.px((20, 20, 40), (5, 25), (9, 25))
    save(s.img, "entity/sparkweasel.png")


def sprite(path, rows, colors):
    img = Image.new("RGBA", (16, 16))
    top = (16 - len(rows)) // 2
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x + (16 - len(row)) // 2, y + top), colors[ch] + (255,))
    save(img, path)


CRYSTAL = ["....oo....", "...obho...", "..obbhho..", ".obbmbhho.", ".obmmbbho.", "obbmmbbbho", "rrrrrrrrrr",
           "rRRRwwRRRr", "rrrrrrrrrr", "obbmmbbbdo", ".obmmbbdo.", ".obbmbddo.", "..obbddo..", "...obdo...", "....oo...."]
BAIT = ["....gg....", "...gGg....", "...gg.....", "..obbo....", ".obyybo...", "obyybbbo..", "obybbbdo..", "obbbbddo..",
        ".obbddo...", "..oooo...."]
NET = ["o..........o", ".oooooooooo.", ".ow.w..w.wo.", ".o.w.ww.w.o.", ".ow.w..w.wo.", ".o.w.ww.w.o.", ".o.w.ww.w.o.",
       ".ow.w..w.wo.", ".o.w.ww.w.o.", ".ow.w..w.wo.", ".oooooooooo.", "o..........o"]
EGG = ["....oooo....", "...obbbho...", "..obbbbhho..", ".obssbbbho..", ".obssbbbbho.", "obbbbbssbbho", "obbbbbssbbbo",
       "obsbbbbbbbbo", "obbbbbbsbbdo", ".obbssbbbdo.", "..obssbddo..", "...oooooo..."]


def items():
    sprite("item/catch_crystal.png", CRYSTAL, dict(o=(66, 38, 104), b=(150, 98, 214), h=(222, 188, 255), m=(182, 134, 240),
                                                    d=(104, 62, 160), r=(150, 76, 44), R=(216, 122, 74), w=(255, 220, 180)))
    sprite("item/iron_crystal.png", CRYSTAL, dict(o=(52, 60, 84), b=(128, 156, 206), h=(226, 238, 255), m=(170, 194, 232),
                                                   d=(86, 108, 156), r=(110, 110, 116), R=(212, 212, 216), w=(255, 255, 255)))
    sprite("item/bait.png", BAIT, dict(o=(88, 36, 30), b=(206, 78, 56), y=(246, 160, 96), d=(156, 50, 42),
                                       g=(58, 110, 44), G=(112, 170, 70)))
    sprite("item/net_trap.png", NET, dict(o=(110, 78, 46), w=(224, 214, 188)))
    for name, base, spot in [("embernewt", (112, 52, 44), (255, 122, 26)), ("mossbuck", (112, 84, 58), (106, 156, 70)),
                             ("sparkweasel", (236, 184, 52), (96, 214, 255))]:
        sprite(f"item/{name}_spawn_egg.png", EGG, dict(o=shade(base, .5)[:3], b=base, h=shade(base, 1.35)[:3],
                                                        d=shade(base, .75)[:3], s=spot))


embernewt()
mossbuck()
sparkweasel()
items()
