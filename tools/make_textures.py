"""Paints every texture of the mod. Run from the root of the repository: python3 tools/make_textures.py"""
import random
from pathlib import Path
from PIL import Image, ImageDraw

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
                             ("sparkweasel", (236, 184, 52), (96, 214, 255)), ("solareth", (236, 230, 218), (255, 122, 36)),
                             ("noctyrr", (44, 48, 58), (255, 200, 30)), ("gulgrath", (74, 90, 52), (210, 216, 96))]:
        sprite(f"item/{name}_spawn_egg.png", EGG, dict(o=shade(base, .5)[:3], b=base, h=shade(base, 1.35)[:3],
                                                        d=shade(base, .75)[:3], s=spot))


def sigils():
    """A sun and a bolt of lightning, set in a metal ring."""
    for name, ring, sign, light in (("sun", (204, 146, 52), (255, 122, 36), (255, 232, 140)), ("storm", (74, 82, 100), (255, 200, 30), (255, 250, 214))):
        img = Image.new("RGBA", (16, 16))
        for x in range(16):
            for y in range(16):
                dx, dy = x - 7.5, y - 7.5
                r = (dx * dx + dy * dy) ** .5
                f = 1.15 - (x + y) / 45
                color = None
                if r < 8 and r >= 5.8:
                    color = shade(ring, f * (.55 if r > 7.2 else 1.1 if (x * 7 + y * 3) % 5 else 1.35))
                elif r < 5.8:
                    color = shade((58, 26, 20) if name == "sun" else (24, 28, 42), f)
                    if name == "sun" and (r < 2.4 or r < 5.2 and (abs(dx) < 1 or abs(dy) < 1 or abs(abs(dx) - abs(dy)) < .5)):
                        color = light + (255,) if r < 1.6 else sign + (255,)
                if color:
                    img.putpixel((x, y), color)
        if name == "storm":
            for y, xs in enumerate(((8, 9, 10), (7, 8, 9), (6, 7, 8), (5, 6, 7, 8, 9), (7, 8, 9), (6, 7, 8), (6, 7), (5, 6), (5,)), 3):
                for n, x in enumerate(xs):
                    img.putpixel((x, y), (light if n == 0 else sign) + (255,))
        save(img, f"item/{name}_sigil.png")


def bog_sigil():
    """The eye of a toad between reeds, set in a mossy stone ring."""
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            dx, dy = x - 7.5, y - 7.5
            r = (dx * dx + dy * dy) ** .5
            f = 1.15 - (x + y) / 45
            if r < 8 and r >= 5.8:
                stone = (96, 132, 58) if (x * 5 + y * 3) % 7 < 3 else (116, 122, 110)
                img.putpixel((x, y), shade(stone, f * (.55 if r > 7.2 else 1.1)))
            elif r < 5.8:
                eye = (dx / 5) ** 2 + (dy / 3) ** 2
                color = shade((36, 44, 26), f)
                if eye < 1:
                    color = (18, 18, 12, 255) if abs(dy) < 1 and abs(dx) < 3 else (246, 192, 64, 255) if dy < 0 else (214, 142, 34, 255)
                elif abs(dx) in (1.5, 4.5) and dy < 0 or dy > 4:
                    color = (118, 160, 71, 255)
                img.putpixel((x, y), color)
    save(img, "item/bog_sigil.png")


def book():
    """The open book behind the menu, 304 x 188."""
    w, h, mid, rng = 304, 188, 152, random.Random(4)
    img = Image.new("RGBA", (w, h))
    d, px = ImageDraw.Draw(img), img.load()
    leather = (104, 50, 28, 255)
    for inset, cut, color in [(0, 4, (38, 17, 10)), (1, 4, (122, 60, 34)), (2, 4, (88, 40, 22)), (3, 3, leather)]:
        a, b, c = inset, w - 1 - inset, h - 1 - inset
        d.polygon([(a + cut, a), (b - cut, a), (b, a + cut), (b, c - cut), (b - cut, c), (a + cut, c), (a, c - cut), (a, a + cut)], fill=color)
    for _ in range(900):
        x, y = rng.randrange(3, w - 3), rng.randrange(3, h - 3)
        if px[x, y] == leather:
            px[x, y] = rng.choice([(92, 43, 24, 255), (114, 56, 32, 255)])
    d.rectangle((mid - 7, 1, mid + 6, h - 2), fill=(72, 32, 18))
    for x in (mid - 7, mid + 6):
        d.line((x, 1, x, h - 2), fill=(48, 21, 12))
    for cx, sx in ((3, 1), (w - 4, -1)):
        for cy, sy in ((3, 1), (h - 4, -1)):
            for i in range(11):
                for j in range(11 - i):
                    if i + j >= 2:
                        px[cx + sx * i, cy + sy * j] = (226, 170, 72, 255) if i + j < 9 else (150, 98, 34, 255)
            px[cx + sx * 3, cy + sy * 3] = (255, 226, 150, 255)
    for i, color in enumerate([(120, 98, 66), (214, 196, 152), (176, 154, 112), (232, 216, 176), (190, 168, 126)]):
        d.rectangle((6 + i, 7 + i // 2, w - 7 - i, h - 6 - i // 2), fill=color)
    left, top, right, bottom = 11, 9, w - 12, h - 9
    for y in range(top, bottom + 1):
        for x in range(left, right + 1):
            edge, fold = min(x - left, right - x, y - top, bottom - y), abs(x - mid + 0.5)
            dark = (3 - edge) * 5 if edge < 3 else 0
            dark += (18 - fold) ** 1.55 * 0.85 if fold < 18 else 0
            dark = int(dark / 7) * 7
            px[x, y] = (247 - dark, 236 - int(dark * 1.12), 206 - int(dark * 1.25), 255)
    for _ in range(34):
        x, y = rng.randrange(16, w - 30), rng.randrange(14, h - 24)
        if abs(x - mid) >= 26:
            for yy in range(y, min(y + rng.randrange(2, 9), bottom - 2)):
                for xx in range(x + rng.randrange(3), min(x + rng.randrange(8, 18), right - 2)):
                    r, g, b, a = px[xx, yy]
                    px[xx, yy] = (r - 3, g - 5, b - 10, a)
    for y in range(14, h - 12, 10):
        d.rectangle((mid - 1, y, mid, y + 4), fill=(150, 40, 34))
        px[mid - 1, y + 4] = (104, 24, 22, 255)
    save(img, "gui/book.png")



def level_bar():
    """The bar above the hotbar, 182 x 5, with a notch every ten pixels."""
    for name, rows, notch in [("background", [(20, 12, 30), (44, 30, 62), (56, 40, 78), (44, 30, 62), (20, 12, 30)], (28, 18, 42)),
                              ("progress", [(62, 28, 104), (206, 160, 255), (170, 108, 240), (132, 72, 204), (62, 28, 104)], (104, 54, 164))]:
        img = Image.new("RGBA", (182, 5))
        for x in range(182):
            for y, color in enumerate(rows):
                if x in (0, 181):
                    color = rows[0] if 0 < y < 4 else None
                elif x % 10 == 0 and 0 < y < 4:
                    color = notch
                if color:
                    img.putpixel((x, y), color + (255,))
        save(img, f"gui/sprites/hud/level_bar_{name}.png")


embernewt()
mossbuck()
sparkweasel()
items()
sigils()
bog_sigil()
book()
level_bar()
