"""Models of Sunken Library, Ember Orchard and Bloodrose Thicket, see realm_models.py."""
import math

from pal_kit import Eyes, Mat
from pal_models import PI, biped, pal
from realm_models import sides

M = Mat
PAGE = ("f0e4c4", "fff8e0", "c8b88c")


def book(p, part, x, y, z, w, h, d, cover, gold="e8c050"):
    """A closed book with its pages, its back towards the front."""
    p.box(part, (x, y, z), (w, h, d), M(cover))
    p.box(part, (x + .3, y - .3, z + .6), (max(1, w - 1), 1, max(1, d - 1)), M(*PAGE))
    p.box(part, (x, y + 1, z - .2), (w, 1, 1), M(gold))


# ---- Sunken Library ----
@pal
def quillfish(p):
    p.hover = 4
    skin, belly, ink = M("d8a850", "e8c478", "f4e4b8").spots("8c6430", .16), M("f8ecc8", "fffae8"), M("20283c", "3c4864")
    p.part("body", (0, 15, 0), anim=("pulse", 0, .6))
    p.box("body", (-5, -5, -5), (10, 10, 10), skin, Eyes(3, 4, "ffffff", (2, 2), "182030"))
    p.box("body", (-4, -6, -4), (8, 12, 8), skin)
    p.box("body", (-4, 5.4, -4), (8, 1, 8), belly)
    p.box("body", (-4, 1, -5.4), (8, 4, 1), belly)
    p.box("body", (-1.5, 1, -6.4), (3, 2, 2), M("e08870", "f8b098"))
    p.box("body", (-.5, 1.6, -6.8), (1, 1, 1), ink)
    # A quill wherever other fish have a thorn
    colors = [M("f4f8ff", "ffffff", "c0cce0"), M("4878b8", "78a8e0", "305488"), M("a83c50", "d86878", "782838")]
    n = 0
    for ring, (tilt, count) in enumerate(((.25, 1), (.85, 6), (1.5, 8), (2.15, 5))):
        for k in range(count):
            a = k * 2 * PI / count + ring * .5 + .2
            if tilt > 1 and abs(math.sin(a)) < .45 and math.cos(a) < 0:
                continue
            x, y, z = 5 * math.sin(tilt) * math.sin(a), -5 * math.cos(tilt), 5 * math.sin(tilt) * math.cos(a)
            p.part(f"turn{n}", (x, y, z), (0, a, 0), "body")
            p.part(f"quill{n}", (0, 0, 0), (-tilt, 0, 0), f"turn{n}", ("twitch", n * .8, 1.6))
            p.box(f"quill{n}", (-.5, -9, -.5), (1, 9, 1), M("f0e8d0"))
            p.box(f"quill{n}", (-1.5, -9, -.4), (3, 6, 1), colors[n % 3])
            p.box(f"quill{n}", (-.5, -11, -.4), (1, 2, 1), colors[n % 3])
            n += 1
    p.part("tail", (0, 1, 4.6), (0, 0, 0), "body", ("sway", 0, 2))
    p.box("tail", (-1, -1.5, 0), (2, 3, 3), skin)
    p.box("tail", (-.5, -4, 2), (1, 8, 4), colors[1])
    for s, side in sides():
        p.part("fin_" + side, (s * 4.8, 2, -1), (0, s * -.5, s * .3), "body", ("flap", 0 if s < 0 else PI, 2))
        p.box("fin_" + side, (-4 if s < 0 else 0, -.5, -1), (4, 1, 4), colors[1])


@pal
def folioray(p):
    p.hover = 7
    leather, gold, page, ink = M("7c3440", "a04c58", "582430"), M("e8c050", "fff0a8"), M(*PAGE).stripes("8c94a8", 2, 3), M("28304c")
    p.part("body", (0, 14, 0), (.05, 0, 0), None, ("nod", 0, .6))
    p.box("body", (-1.5, -1, -8), (3, 3, 16), leather)
    p.box("body", (-1.6, .4, -6), (3, 2, 1), gold)
    p.box("body", (-1.6, .4, 5), (3, 2, 1), gold)
    for s, side in sides():
        # Cover, block of pages and three pages that come loose
        p.part("wing_" + side, (s * 1, 0, 0), (0, 0, s * -.12), "body", ("flap", 0 if s < 0 else PI, .5))
        p.box("wing_" + side, (-13 if s < 0 else 0, 0, -8), (13, 1, 16), leather)
        p.box("wing_" + side, (-12 if s < 0 else 0, -1.6, -7), (12, 2, 14), page)
        for z in (-8, 6):
            p.box("wing_" + side, (-13.2 if s < 0 else 11.2, -.3, z), (2, 2, 2), gold)
        p.part("wing2_" + side, (s * 12.6, .4, 0), (0, 0, s * .3), "wing_" + side, ("flap", .8 if s < 0 else PI + .8, .6))
        p.box("wing2_" + side, (-5 if s < 0 else 0, -.5, -5), (5, 1, 10), leather)
        p.box("wing2_" + side, (-8 if s < 0 else 5, -.5, -2), (3, 1, 5), leather)
        for n in range(3):
            p.part(f"page{n}_{side}", (s * .6, -1.6, -1 + n), (0, s * n * .08, s * -(.25 + n * .28)), "body", ("flap", n * .9 + (0 if s < 0 else PI), .7))
            p.box(f"page{n}_{side}", (-10 + n if s < 0 else 0, -.5, -6), (10 - n, 1, 11), M(*PAGE))
            for z in (-4, -1, 2):
                p.box(f"page{n}_{side}", (-8 + n if s < 0 else 2, -.7, z), (6 - n, 1, 1), ink)
        p.box("body", (s * 2 - 1, -2, -9.4), (2, 2, 2), leather)
        p.box("body", (s * 2.4 - .5, -2.4, -9.8), (1, 1, 1), M("80ffe8", "ffffff").glow())
    p.box("body", (-1, 0, -9), (2, 2, 2), leather)
    p.part("ribbon", (0, 0, 8), (.1, 0, 0), "body", ("sway", 0, 1))
    p.box("ribbon", (-.5, -.5, 0), (1, 1, 9), M("d83c4c", "f86878"))
    p.part("ribbon2", (0, 0, 8.6), (.1, 0, 0), "ribbon", ("sway", 1, 1.2))
    p.box("ribbon2", (-1, -.5, 0), (2, 1, 7), M("d83c4c", "f86878"))
    p.box("ribbon2", (-1.5, -.6, 6), (3, 1, 2), gold)


@pal
def drowned_scholar(p):
    p.hover = 2
    robe, trim, glass = M("2c4854", "446874", "1c303c"), M("c8a850", "f0d888", "947830"), M("a8e0ec", "e8ffff", "78b8cc")
    skin, fish = M("88a8a0", "a8c8c0"), M("ff8c30", "ffc078")
    p.part("body", (0, 13, 0), anim=("sway", 0, .5))
    p.box("body", (-4, -7, -2.5), (8, 9, 5), robe)
    p.box("body", (-5, 2, -3.5), (10, 5, 7), robe)
    p.box("body", (-1, -7, -3), (2, 14, 1), trim)
    p.box("body", (-5, 1, -3.6), (10, 1, 7), trim)
    for n in range(7):
        a = n * 2 * PI / 7
        p.part(f"hem{n}", (4 * math.sin(a), 6.6, 2.8 * math.cos(a)), (math.cos(a) * .15, 0, -math.sin(a) * .15), "body", ("nod", n * .9, 1))
        p.box(f"hem{n}", (-1.5, 0, -.5), (3, 3 + n % 3, 1), robe)
    p.box("body", (-3, -8, -2.5), (6, 1, 5), trim)
    # The bowl with everything that lives in it
    p.part("head", (0, -8, 0), anim=("look", 0, .8), parent="body")
    p.box("head", (-4, -1, -4), (8, 1, 8), trim)
    p.box("head", (-4, -3, -4), (8, 2, 8), M("e0d090", "f0e8b8"))
    for x, z in ((-5, -5), (4, -5), (-5, 4), (4, 4)):
        p.box("head", (x, -9, z), (1, 8, 1), glass)
    for x, z, w, d in ((-4, -5, 8, 1), (-4, 4, 8, 1), (-5, -4, 1, 8), (4, -4, 1, 8)):
        p.box("head", (x, -2.6, z), (w, 2, d), glass)
        p.box("head", (x, -10, z), (w, 1, d), glass)
    p.box("head", (-3.6, -8.6, 2.6), (7, 6, 1), M("4c9cb8", "78c4d8"))
    for n, (x, z, h) in enumerate(((-2.6, 1.6, 5), (2, 1.8, 4), (.6, 2, 3))):
        p.part(f"weed{n}", (x, -3, z), (0, 0, .08), "head", ("sway", n, 1.6))
        p.box(f"weed{n}", (-.5, -h, -.5), (1, h, 1), M("4cb060", "80dc90"))
    for n, (x, z) in enumerate(((-2.4, -2.2), (2.4, -2.2))):
        p.part(f"fish{n}", (x, -6, z), (0, .5 if n else -.5, 0), "head", ("nod", n * 2, 1.4))
        p.box(f"fish{n}", (-1, -1, -1.5), (2, 2, 3), fish)
        p.box(f"fish{n}", (-.5, -.5, -1.9), (1, 1, 1), M("182030"))
        p.box(f"fish{n}", (-.5, -1.5, 1.4), (1, 3, 2), fish)
    p.box("head", (-6, -11, -6), (12, 1, 12), M("24303c", "3c4c5c"))
    p.box("head", (-3, -10.4, -3), (6, 1, 6), M("24303c", "3c4c5c"))
    p.part("tassel", (5, -10.6, -5), (0, 0, 0), "head", ("sway", 0, 1.8))
    p.box("tassel", (-.5, 0, -.5), (1, 5, 1), trim)
    for s, side in sides():
        p.part("arm_" + side, (s * 5, -5.6, 0), (-1 if s > 0 else -1.3, 0, s * .1), "body", ("arm", PI if s < 0 else 0, .5))
        p.box("arm_" + side, (-1.5, -1, -1.5), (3, 7, 3), robe)
        p.box("arm_" + side, (-2, 5, -2), (4, 2, 4), trim)
        p.box("arm_" + side, (-1, 7, -1), (2, 2, 2), skin)
    p.part("book", (-1.4, 9.4, -.6), (1.4, .3, 0), "arm_l")
    p.box("book", (-3.5, -.5, -5), (7, 1, 8), M("7c3440"))
    p.box("book", (-3, -1.2, -4.5), (6, 1, 7), M(*PAGE).stripes("8c94a8", 2, 2))
    p.part("quill", (0, 9, 0), (1.2, 0, -.3), "arm_r")
    p.box("quill", (-.5, -6, -.5), (1, 8, 1), M("f4f8ff", "ffffff"))
    p.box("quill", (-1, -7, -.4), (2, 5, 1), M("f4f8ff", "ffffff"))


@pal
def shelfcrab(p):
    shell, light = M("a84834", "d0745c", "7c3020").spots("d89070", .12), M("d8a080", "f0c4a8")
    wood, dark = M("7c5434", "a07448", "583a24").stripes("6c4628", 1, 3), M("3c281c", "54382a")
    covers = ("8c3040", "2c5c8c", "3c7848", "a87830", "6c4090", "305868", "a05030")
    p.part("body", (0, 16.6, -1), anim=("nod", 0, .3))
    p.box("body", (-7, -2.5, -5), (14, 6, 10), shell)
    p.box("body", (-6, -3.4, -6), (12, 5, 2), shell)
    p.box("body", (-4, 2, -5.6), (8, 1, 1), light)
    for s, side in sides():
        p.part("stalk_" + side, (s * 2.4, -3, -5), (.25, 0, s * .2), "body", ("twitch", s, 1))
        p.box("stalk_" + side, (-.5, -3, -.5), (1, 3, 1), light)
        p.box("stalk_" + side, (-1, -5, -1), (2, 2, 2), M("202028", "e8f0ff"))
        for n, z in enumerate((-2.6, .4, 3.4)):
            p.part(f"leg{n}_{side}", (s * 6.4, 17.6, z), (0, s * (1 - n) * .3, s * .35), None, ("scuttle", n * 2.1 + (0 if s < 0 else PI), 1))
            p.box(f"leg{n}_{side}", (-6 if s < 0 else 0, -1, -1), (6, 2, 2), shell)
            p.part(f"foot{n}_{side}", (s * 5.6, 0, 0), (0, 0, s * .7), f"leg{n}_{side}")
            p.box(f"foot{n}_{side}", (-5 if s < 0 else 0, -.5, -.5), (5, 1, 1), light)
        p.part("arm_" + side, (s * 6.4, 16, -4.6), (0, s * .7, 0), None, ("arm", PI if s < 0 else 0, .4))
        p.box("arm_" + side, (-5 if s < 0 else 0, -1, -1), (5, 2, 2), shell)
        big = 1 if s < 0 else 0
        p.part("claw_" + side, (s * 4.6, 0, 0), (0, s * -.9, 0), "arm_" + side)
        p.box("claw_" + side, (-2 - big, -2 - big, -6 - big), (4 + 2 * big, 4 + 2 * big, 6 + big), shell)
        p.box("claw_" + side, (-2 - big, -2 - big, -10 - big), (2, 4 + big, 4), light)
        p.box("claw_" + side, (0 + big, -1.4 - big, -9 - big), (2, 3 + big, 3), light)
    # The bookcase it lives in, a little askew
    p.part("shelf", (0, -2.4, 1.6), (-.08, 0, .06), "body", ("sway", 0, .4))
    p.box("shelf", (-8, -19, 3), (16, 19, 1), dark)
    for x in (-9, 8):
        p.box("shelf", (x, -20, -3), (1, 20, 7), wood)
    for y in (-20, -13.4, -7, -1):
        p.box("shelf", (-8, y, -3), (16, 1, 6), wood)
    n = 0
    for y, widths in ((-13.4, (2, 1, 2, 3, 2, 1, 2)), (-7, (3, 2, 2, 1, 2, 3)), (-1, (2, 2, 3, 1, 2, 2))):
        x = -7.6
        for k, w in enumerate(widths):
            h = 4 + (n * 7) % 2
            if (n * 5) % 9 != 4:
                p.box("shelf", (x, y - h, -2.6), (w, h, 5), M(covers[n % 7]))
                if w > 1:
                    p.box("shelf", (x, y - h + 1, -2.8), (w, 1, 1), M("e8c050"))
            x += w + .1
            n += 1
    p.box("shelf", (-7, -22, -2), (6, 2, 5), M(covers[1]))
    p.box("shelf", (-6, -24, -1.6), (5, 2, 4), M(covers[0]))
    p.box("shelf", (3, -23, -1), (3, 3, 3), M("f0d060", "fff4c0").glow())
    p.part("volume", (0, 1.4, -7), (.3, .4, 0), "claw_r")
    p.box("volume", (-3, -5, -4), (6, 7, 2), M(covers[4]))
    p.box("volume", (-2.6, -4.6, -3), (6, 6, 1), M(*PAGE))


@pal
def archivist_eel(p):
    p.hover = 6
    page, edge = M(*PAGE).stripes("586078", 2, 4, 1), M("c89c50", "f0cc80", "946c30")
    ink, red, eye = M("28344c", "48587c"), M("b83444", "e06070", "802430"), M("70ffe8", "ffffff").glow()
    p.part("head", (0, 11, -11), (.05, 0, 0), None, ("look", 0, .7))
    p.box("head", (-4.5, -4, -6), (9, 8, 9), page)
    p.box("head", (-3.5, -3, -11), (7, 5, 6), page)
    p.box("head", (-5, -5, 1), (10, 10, 2), edge)
    p.part("jaw", (0, 2, -5), (.28, 0, 0), "head", ("nod", 0, 1))
    p.box("jaw", (-3, 0, -6), (6, 2, 7), page)
    for n in range(4):
        p.box("jaw", (-2.6 + n * 1.5, -1.4, -5.8), (1, 2, 1), ink)
    p.box("head", (-1.5, -5.4, -4), (3, 3, 3), red)
    p.box("head", (-.5, -4.6, -4.4), (1, 1, 1), edge)
    for s, side in sides():
        p.box("head", (4 if s > 0 else -5, -2, -4), (1, 2, 3), eye)
        # The rolled ends of the first scroll are its horns
        p.part("roll_" + side, (s * 4, -4, 1), (-.7, 0, s * .5), "head")
        p.box("roll_" + side, (-1, -7, -1), (2, 8, 2), page)
        p.box("roll_" + side, (-1.5, -8, -1.5), (3, 1, 3), edge)
        p.part("strip_" + side, (s * 3.4, 1, -9), (.2, s * -.6, 0), "head", ("sway", s, 1.4))
        p.box("strip_" + side, (-.5, -1, 0), (1, 2, 10), red)
    last, pivot = None, (0, 11.4, -9)
    for n in range(8):
        w = (8, 9, 9, 8, 7, 6, 5, 4)[n]
        name = f"seg{n}"
        p.part(name, pivot, ((.12, .08, -.15, -.12, .1, .12, .05, .05)[n], (0, .4, .3, -.35, -.5, -.2, .4, .4)[n], 0), last, ("wave", n * .8, .9))
        p.box(name, (-w / 2, -w / 2, 0), (w, w, 7), page if n % 2 else M("e4d4a8", "f8ecc8", "b8a474").stripes("586078", 1, 3))
        # A rod with knobs between two scrolls, and the chain that holds them
        p.box(name, (-w / 2 - 1, -w / 2 - 1, 6.4), (w + 2, w + 2, 1), edge)
        p.box(name, (-1, -w / 2 - 3, 6), (2, 3, 2), edge)
        if n % 3 == 1:
            p.box(name, (-1.5, -w / 2 - .6, 2), (3, 1, 3), red)
            for s, side in sides():
                p.part(f"leaf{n}_{side}", (s * w / 2, 0, 3), (0, s * -.4, s * .35), name, ("flap", 0 if s < 0 else PI, .8))
                p.box(f"leaf{n}_{side}", (-8 if s < 0 else 0, -.5, -2), (8, 1, 6), page)
        last, pivot = name, (0, 0, 7.4)
    p.part("end", (0, 0, 7), (.1, 0, 0), last, ("sway", 0, 1.4))
    p.box("end", (-3, -.5, 0), (6, 1, 8), page)
    p.box("end", (-4, -1, 7.4), (8, 2, 2), edge)


# ---- Ember Orchard ----
@pal
def coalreaper(p):
    p.hover = 2
    coal, cloth, ember = M("342c2c", "4c4040", "201a1a").spots("ff7828", .06), M("5c3428", "7c4a38", "3c2018"), M("ff8c28", "ffe078").glow()
    straw, wood = M("c89448", "e8bc70"), M("4c3424", "6c4c34")
    p.part("body", (0, 12, 0), (.15, 0, 0), None, ("sway", 0, .6))
    p.box("body", (-3.5, -7, -2.5), (7, 9, 5), cloth)
    p.box("body", (-2, -5, -3), (4, 4, 1), coal)
    p.box("body", (-1, -4, -3.4), (2, 2, 1), ember)
    p.box("body", (-4, 1, -3), (8, 1, 6), straw)
    for n in range(8):
        a = n * PI / 4
        p.part(f"rag{n}", (3 * math.sin(a), 1.6, 2 * math.cos(a)), (math.cos(a) * .25, 0, -math.sin(a) * .25), "body", ("nod", n * .9, 1.4))
        p.box(f"rag{n}", (-1.5, 0, -.5), (3, 5 + n % 3, 1), cloth)
        p.box(f"rag{n}", (-.5, 5 + n % 3, -.5), (1, 2, 1), ember if n % 2 else cloth)
    p.part("head", (0, -7, -.6), (-.1, 0, 0), "body", ("look", 0, 1))
    p.box("head", (-3, -6, -3), (6, 6, 6), coal)
    for x in (-2.2, 1.2):
        p.box("head", (x, -4, -3.4), (1, 2, 1), ember)
    p.box("head", (-1.5, -1.6, -3.4), (3, 1, 1), ember)
    p.box("head", (-7, -7, -6), (14, 1, 12), straw)
    p.box("head", (-4, -9, -4), (8, 2, 8), straw)
    p.box("head", (-2, -11, -2), (4, 2, 4), straw)
    p.box("head", (-4.4, -7.6, -4.4), (9, 1, 9), M("a03828"))
    for s, side in sides():
        p.part("arm_" + side, (s * 4.4, -6, 0), (-1.1 if s < 0 else -.8, s * -.2, -s * .1), "body", ("arm", PI if s < 0 else 0, .7))
        p.box("arm_" + side, (-1.5, -1, -1.5), (3, 5, 3), cloth)
        p.box("arm_" + side, (-1, 4, -1), (2, 5, 2), coal)
        for x in (-1.4, 0, 1.4):
            p.box("arm_" + side, (x - .5, 8.6, -.5), (1, 2, 1), coal)
    p.part("sickle", (0, 9, 0), (1.3, 0, .25), "arm_r")
    p.box("sickle", (-.5, -6, -.5), (1, 14, 1), wood)
    p.box("sickle", (-1, -7, -1), (2, 2, 2), M("8c8c94", "c0c0c8"))
    for n in range(9):
        a = -.3 + n * .33
        p.part(f"edge{n}", (0, -12 - 5.4 * math.cos(a) + 5, -5.4 * math.sin(a)), (a, 0, 0), "sickle")
        p.box(f"edge{n}", (-.5, -1, -2), (1, 2 if n < 7 else 1, 3), ember if n > 1 else M("8c8c94", "c0c0c8"))


@pal
def phoenling(p):
    p.hover = 3
    down, flame, gold = M("ff9838", "ffc868", "e86820").spots("ffe078", .16), M("ff5c28", "ffa050", "c83418").glow("ffc040"), M("ffd848", "fff8b0").glow()
    shell, crack = M("e8d8c0", "fff4e0", "b8a488").spots("c89468", .14), M("ff8020", "ffd060").glow()
    p.part("egg", (0, 19, 0), anim=("sway", 0, .8))
    p.box("egg", (-4.5, -1, -4.5), (9, 5, 9), shell)
    p.box("egg", (-3.5, 3.6, -3.5), (7, 1, 7), shell)
    for n in range(8):
        a = n * PI / 4 + .2
        h = 2 + (n * 3) % 3
        p.box("egg", (4 * math.sin(a) - 1, -1 - h, 4 * math.cos(a) - 1), (2, h, 2), shell)
    p.box("egg", (-4.9, .4, -2), (10, 1, 1), crack)
    p.box("egg", (-1, 0, -4.9), (1, 3, 1), crack)
    p.box("egg", (0, 2, -4.9), (3, 1, 1), crack)
    p.part("body", (0, -1, 0), (0, 0, 0), "egg", ("nod", 0, 1.2))
    p.box("body", (-3.5, -6, -3.5), (7, 8, 7), down)
    p.box("body", (-2.5, -4, -4), (5, 5, 1), M("ffe0a0", "fff4d0"))
    p.part("head", (0, -5.6, -.6), anim=("look", 0, 1.2), parent="body")
    p.box("head", (-3.5, -6, -3.5), (7, 6, 7), down, Eyes(2, 3, "40180c", (2, 2), "ffffff"))
    p.box("head", (-1, -2.6, -5), (2, 2, 2), M("e8a028", "ffd060"))
    p.box("head", (-3.9, -7.6, -1), (4, 2, 4), shell)
    p.box("head", (-3.4, -8.4, 0), (2, 1, 2), shell)
    for n, (x, h) in enumerate(((1, 5), (2.4, 4), (0, 3))):
        p.part(f"crest{n}", (x, -5.6, .5 + n), (-.35 - n * .15, 0, (x - 1) * .2), "head", ("nod", n, 2.4))
        p.box(f"crest{n}", (-.5, -h, -.5), (1, h, 2), flame)
        p.box(f"crest{n}", (-.5, -h - 1.4, 0), (1, 2, 1), gold)
    for s, side in sides():
        p.part("wing_" + side, (s * 3.4, -3.6, 0), (0, s * -.2, s * -.5), "body", ("flap", 0 if s < 0 else PI, 1.6))
        p.box("wing_" + side, (-5 if s < 0 else 0, -1, -2), (5, 2, 5), down)
        for n in range(4):
            p.box("wing_" + side, (s * (5.4 + (n % 2)) - 1, -.6, -2 + n * 1.5), (3, 1, 1), flame)
        p.box("wing_" + side, (-9 if s < 0 else 7, -.5, -1), (2, 1, 2), gold)
    for n in range(3):
        p.part(f"tail{n}", (0, 1, 3), (.7 + n * .15, (n - 1) * .5, 0), "body", ("nod", n, 1.6))
        p.box(f"tail{n}", (-.5, -.5, 0), (1, 1, 9), flame)
        p.box(f"tail{n}", (-1.5, -.6, 8), (3, 1, 3), gold)


@pal
def smokedryad(p):
    p.hover = 0
    bark, ember = M("54402f", "745c44", "382a20").stripes("443326", 0, 3), M("ff8830", "ffd070").glow()
    smoke, pale = M("8c8894", "b4b0bc", "645f6c"), M("b8b4c0", "dcd8e4", "908c9c")
    # Roots and wood below
    for n in range(6):
        a = n * PI / 3 + .3
        p.part(f"root{n}", (2 * math.sin(a), 20, 2 * math.cos(a)), (0, a, 0), None, ("nod", n, .5))
        p.part(f"rootb{n}", (0, 0, 0), (-.55, 0, 0), f"root{n}")
        p.box(f"rootb{n}", (-1, -1, 0), (2, 2, 8), bark)
    p.part("body", (0, 20, 0), anim=("sway", 0, .4))
    p.box("body", (-3, -7, -2.5), (6, 9, 5), bark)
    p.box("body", (-2.5, -11, -2), (5, 5, 4), bark)
    p.box("body", (-3.3, -5, -1), (1, 4, 2), ember)
    p.box("body", (1, -8, -2.8), (1, 5, 1), ember)
    # Smoke from the hips upwards
    p.part("smoke", (0, -10.6, 0), (0, 0, 0), "body", ("sway", 1, .7))
    p.box("smoke", (-3, -3, -2.5), (6, 4, 5), smoke)
    p.box("smoke", (-3.5, -8, -2.5), (7, 6, 5), pale)
    p.part("head", (0, -8, 0), (0, 0, 0), "smoke", ("look", 0, 1))
    p.box("head", (-3, -7, -3), (6, 7, 6), pale)
    for x in (-2, 1):
        p.box("head", (x, -4.4, -3.4), (1, 2, 1), ember)
    p.box("head", (-1, -1.6, -3.4), (2, 1, 1), M("4c4854"))
    for n, (x, y, z, w, t) in enumerate(((0, -6, 1, 7, .2), (-2, -10, 2, 6, -.2), (1.4, -14, 3, 5, .25), (-.6, -18, 4, 4, -.2), (1, -21, 5, 3, .3))):
        p.part(f"puff{n}", (x, y, z), (0, t, t), "head", ("nod", n * 1.1, .9))
        p.box(f"puff{n}", (-w / 2, -w / 2, -w / 2), (w, w - 1, w), smoke if n % 2 else pale)
    for s, side in sides():
        p.part("arm_" + side, (s * 4, -6.4, 0), (-.7, 0, -s * .55), "smoke", ("arm", PI if s < 0 else 0, .7))
        p.box("arm_" + side, (-1, -1, -1), (2, 5, 2), pale)
        p.box("arm_" + side, (-1.5, 4, -1.5), (3, 4, 3), smoke)
        p.part("wisp_" + side, (0, 8, 0), (-.5, 0, s * .4), "arm_" + side, ("twitch", s, 1.4))
        p.box("wisp_" + side, (-2, 0, -2), (4, 3, 4), pale)
        p.box("wisp_" + side, (-.5, 3, -.5), (1, 3, 1), smoke)
        p.part("twig_" + side, (s * 2.4, -10, 1), (-.2, 0, s * .8), "body")
        p.box("twig_" + side, (-.5, -7, -.5), (1, 7, 1), bark)
        p.box("twig_" + side, (-1.5, -8, -1), (3, 2, 2), M("ff6820", "ffb050").glow())


@pal
def cinderbull(p):
    hide, dark, iron = M("4c3834", "685048", "30221f").spots("ff7020", .05), M("2c2020", "443230"), M("6c6c74", "94949c", "4c4c54")
    fire, horn = M("ff8c20", "ffe888").glow(), M("d8c8a8", "f4ecd8", "a89474").low("5c4438", 2)
    p.part("body", (0, 11, 0), anim=("nod", 0, .3))
    p.box("body", (-7, -7, -9), (14, 13, 10), hide)
    p.box("body", (-6, -5, 1), (12, 11, 9), hide)
    p.box("body", (-5, -9, -8), (10, 3, 9), dark)
    # The stove in its chest, seen from the front and from both sides
    p.box("body", (-5, -1, -10), (10, 7, 1), iron)
    p.box("body", (-4, 0, -10.4), (8, 5, 1), fire)
    for x in (-3, -.5, 2):
        p.box("body", (x, 0, -10.8), (1, 5, 1), iron)
    for s in (-1, 1):
        for n, z in enumerate((-7, -4.4, -1.8)):
            p.box("body", (6.4 if s > 0 else -7.4, -3, z), (1, 7, 1), fire)
    for n, (x, z) in enumerate(((-3, -3), (3, -5))):
        p.box("body", (x - 1.5, -14, z), (3, 6, 3), iron)
        p.box("body", (x - 2, -15, z - .5), (4, 1, 4), iron)
        p.part(f"smoke{n}", (x, -16.4, z + 1.4), (0, .4, .2), "body", ("nod", n * 2, 1.6))
        p.box(f"smoke{n}", (-1.5, -2, -1.5), (3, 3, 3), M("8c8490", "b0a8b4"))
        p.box(f"smoke{n}", (0, -5, 0), (2, 2, 2), M("a8a0ac", "c8c0cc"))
    p.part("head", (0, 9.4, -9), (.2, 0, 0), None, ("look", 0, .8))
    p.box("head", (-4, -5, -6), (8, 9, 7), hide, Eyes(3, 4, "ffb020", (2, 1), "fff0a0"))
    p.box("head", (-3, 0, -8), (6, 4, 3), dark)
    p.box("head", (-2.4, 1, -8.4), (1, 1, 1), fire)
    p.box("head", (1.4, 1, -8.4), (1, 1, 1), fire)
    p.box("head", (-1.5, 3, -8.6), (3, 3, 1), M("d8a838", "ffe080"))
    p.box("head", (-3, -7, -4), (6, 3, 5), dark)
    for s, side in sides():
        p.part("horn_" + side, (s * 4, -4, -2), (0, 0, s * 1.2), "head")
        p.box("horn_" + side, (-1.5, -6, -1.5), (3, 7, 3), horn)
        p.part("horn2_" + side, (0, -5.4, 0), (.5, 0, s * -1.1), "horn_" + side)
        p.box("horn2_" + side, (-1, -6, -1), (2, 6, 2), horn)
        p.box("horn2_" + side, (-.5, -8, -.5), (1, 2, 1), fire)
        p.box("head", (s * 5.4 - 1.5, -2, -.6), (3, 2, 1), hide)
        for tag, z, phase in (("f", -5.6, 0), ("b", 6, PI)):
            name = f"leg_{tag}{side}"
            p.part(name, (s * 4.2, 16, z), anim=("leg", phase + (0 if s < 0 else PI), .7))
            p.box(name, (-2, -1, -2), (4, 7, 4), hide)
            p.box(name, (-2.5, 5, -2.5), (5, 3, 5), dark)
            if tag == "f":
                p.box(name, (-2.1, 4, -2.1), (4, 1, 4), fire)
    p.part("tail", (0, 7, 9.6), (.35, 0, 0), None, ("sway", 0, 1.2))
    p.box("tail", (-.5, 0, -.5), (1, 9, 1), hide)
    p.box("tail", (-1.5, 8, -1.5), (3, 4, 3), fire)


@pal
def orchardking(p):
    bark, dark = M("44342c", "64503f", "2c211c").stripes("35281f", 0, 3), M("2c211c", "44342c")
    ember, sun, leaf = M("ff7820", "ffc050").glow(), M("ffd848", "ffffd0", "ffa828").glow(), M("c84c1c", "f08838", "8c2c10").spots("ffc040", .16)
    p.part("body", (0, 5, 0), anim=("sway", 0, .3))
    p.box("body", (-6, -8, -4), (12, 13, 8), bark)
    p.box("body", (-4.5, 5, -3.5), (9, 4, 7), bark)
    p.box("body", (-8, -9, -4.5), (16, 5, 9), bark)
    for x, y, h in ((-4, -3, 6), (-1, 0, 7), (3, -4, 7)):
        p.box("body", (x, y, -4.3), (1, h, 1), ember)
    p.box("body", (-1, 2, -4.5), (4, 1, 1), ember)
    p.part("head", (0, -9, -1.4), anim=("look", 0, .6), parent="body")
    p.box("head", (-4, -8, -4), (8, 8, 7), bark)
    for x in (-3, 1):
        p.box("head", (x, -5.4, -4.4), (2, 2, 1), sun)
    p.box("head", (-2.5, -2, -4.4), (5, 1, 1), ember)
    p.box("head", (-1, -4, -5), (2, 2, 1), bark)
    for n in range(5):
        x = (n - 2) * 1.8
        p.part(f"beard{n}", (x, -.6, -3.4), (-.1, 0, x * -.05), "head", ("nod", n, 1))
        p.box(f"beard{n}", (-1, 0, -.5), (2, 6 - abs(n - 2), 1), leaf)
    # The crown of the tree, and the last fruit in it
    for n in range(9):
        a = n * 2 * PI / 9
        p.part(f"turn{n}", (2.6 * math.sin(a), -7.6, 2.4 * math.cos(a) - .5), (0, a, 0), "head")
        p.part(f"branch{n}", (0, 0, 0), (-.55 - n % 2 * .35, 0, 0), f"turn{n}", ("nod", n * .8, .6))
        long = 9 + (n * 4) % 4
        p.box(f"branch{n}", (-1, -long, -1), (2, long, 2), bark)
        p.box(f"branch{n}", (-2.5, -long - 2, -2.5), (5, 4, 5), leaf)
        p.box(f"branch{n}", (-3.5, -long + 3, -1.5), (3, 2, 3), leaf)
    p.part("sun", (0, -20, -1), (.4, .4, 0), "head", ("spin_y", 0, .6))
    p.box("sun", (-3.5, -3.5, -3.5), (7, 7, 7), sun)
    for n in range(8):
        a = n * PI / 4
        p.part(f"beam{n}", (4.6 * math.sin(a), -4.6 * math.cos(a), 0), (0, 0, a), "sun", ("pulse", n, 1.6))
        p.box(f"beam{n}", (-1, -3, -.5), (2, 3, 1), ember)
    for s, side in sides():
        p.part("leg_" + side, (s * 3, 14, 0), anim=("leg", 0 if s < 0 else PI, .5))
        p.box("leg_" + side, (-2.5, -1, -2.5), (5, 9, 5), bark)
        p.box("leg_" + side, (-3.5, 7, -4.5), (7, 3, 8), dark)
        for x in (-3.4, -.6, 2.2):
            p.box("leg_" + side, (x, 8.4, -7), (2, 2, 3), dark)
        p.part("arm_" + side, (s * 9, -6.6, 0), (-.25, 0, -s * .18), "body", ("arm", PI if s < 0 else 0, .5))
        p.box("arm_" + side, (-2.5, -3, -2.5), (5, 10, 5), bark)
        p.box("arm_" + side, (-3, -5, -3), (6, 3, 6), leaf)
        p.part("fore_" + side, (0, 6.6, 0), (-.5, 0, s * .1), "arm_" + side)
        p.box("fore_" + side, (-3, 0, -3), (6, 9, 6), bark)
        p.box("fore_" + side, (-1, 1, -3.4), (1, 6, 1), ember)
        for n, x in enumerate((-2.4, 0, 2.4)):
            p.box("fore_" + side, (x - 1, 9, -2), (2, 4 - n % 2, 2), dark)


# ---- Bloodrose Thicket ----
@pal
def rosevampire(p):
    p.hover = 3
    suit, shirt, red = M("241c28", "3c3040", "14101a"), M("f0e8e8", "ffffff"), M("b01c38", "e04860", "740c24")
    skin, hair, eye, gold = M("e0d4dc", "f4ecf0", "b8a8b8"), M("2c1c2c", "4c344c"), M("ff3048", "ffb0b8").glow(), M("e0b850", "fff0a8")
    biped(p, (6, 9, 4), suit, (2, 8, 2), suit, (2, 8, 2), suit, (5, 6, 5), skin, Eyes(2, 2, "ffc0c8", (1, 1), "d01030", mouth="701828"))
    p.box("body", (-1.5, -4.6, -2.4), (3, 6, 1), shirt)
    p.box("body", (-1, -4.6, -2.8), (2, 2, 1), red)
    p.box("body", (-3.2, 2.6, -2.2), (6, 1, 4), gold)
    p.box("head", (-2.9, -6.5, -2.8), (6, 2, 6), hair)
    p.box("head", (-2.9, -5, 1), (6, 5, 2), hair)
    p.box("head", (-.5, -4.8, -3), (1, 1, 1), hair)
    for x in (-1.4, .6):
        p.box("head", (x, -.8, -2.9), (1, 2, 1), M("ffffff"))
    for s, side in sides():
        p.box("head", (s * 2.8 - .5, -4, -.6), (1, 2, 2), skin)
        p.box("arm_" + side, (-1.2, 5.6, -1.2), (3, 1, 3), shirt)
        p.part("collar_" + side, (s * 1.8, -4.6, 1.8), (-.2, s * -.5, s * .25), "body")
        p.box("collar_" + side, (-2, -5, -.5), (4, 6, 1), red)
        # A cloak in rows of petals, spread like wings
        p.part("cloak_" + side, (s * 1.6, 8.2, 2.6), (.1, s * -.35, s * -.25), None, ("flap", 0 if s < 0 else PI, .5))
        p.box("cloak_" + side, (-10 if s < 0 else 0, -1, 0), (10, 2, 1), M("740c24", "a01c34"))
        for row in range(4):
            for n in range(4 - row // 2):
                x = s * (1.4 + n * 2.6 + row % 2 * 1.1)
                p.part(f"petal{row}{n}_{side}", (x, row * 3.2, .3 + row * .3), (.12, 0, s * n * -.08), "cloak_" + side, ("nod", row + n * .7, .9))
                p.box(f"petal{row}{n}_{side}", (-2, 0, -.5), (4, 4, 1), red if (row + n) % 2 else M("d03050", "f87088", "981830"))
                p.box(f"petal{row}{n}_{side}", (-1, 4, -.5), (2, 1, 1), red)
    p.part("rose", (0, 8.4, -.8), (.8, 0, 0), "arm_r")
    p.box("rose", (-.5, -5, -.5), (1, 6, 1), M("3c7838"))
    p.box("rose", (-1.5, -8, -1.5), (3, 3, 3), red)
    p.box("rose", (-1, -8.6, -1), (2, 1, 2), M("f06078"))


@pal
def thornbeast(p):
    vine, light, thorn = M("4c6c34", "6c9048", "344c24").stripes("3c5828", 2, 3), M("7ca050", "a0c870"), M("c8a888", "f0dcc0")
    rose, eye = M("c02040", "f05870", "800c28"), M("ffd040", "fff4b0").glow()
    p.part("body", (0, 12, -4), anim=("nod", 0, .4))
    for n, (x, y, z, w, h, d) in enumerate(((-4, -4, -4, 8, 8, 8), (-5, -2, -3, 3, 4, 7), (2, -3, -3, 3, 5, 6), (-2, -5.4, -3, 4, 3, 7))):
        p.box("body", (x, y, z), (w, h, d), vine if n % 2 == 0 else light)
    p.part("rear", (0, 0, 3.6), (.08, 0, 0), "body", ("sway", 0, .6))
    for n, (x, y, z, w, h, d) in enumerate(((-3, -3, 0, 6, 6, 9), (-4, -1, 2, 2, 3, 7), (2, -2, 1, 2, 4, 7), (-1.5, -4, 1, 3, 2, 8))):
        p.box("rear", (x, y, z), (w, h, d), vine if n % 2 == 0 else light)
    for n in range(9):
        z = -3 + n * 1.9
        part, off = ("body", 0) if n < 4 else ("rear", 3.6)
        p.part(f"spike{n}", ((n % 3 - 1) * 2, -4.4, z - off), (.4, 0, (n % 3 - 1) * .5), part)
        p.box(f"spike{n}", (-.5, -4 + n % 2, -.5), (1, 4, 1), thorn)
    p.part("neck", (0, 10, -7.4), (-.5, 0, 0))
    p.box("neck", (-2.5, -5, -3), (5, 8, 5), vine)
    p.box("neck", (-3.5, -3, -1), (7, 3, 3), light)
    p.part("head", (0, -4.4, -1), (.55, 0, 0), "neck", ("look", 0, 1))
    p.box("head", (-3, -4, -5), (6, 6, 6), vine)
    p.box("head", (-2, -1.6, -9.6), (4, 2, 5), vine)
    p.part("jaw", (0, 1, -4), (.35, 0, 0), "head", ("nod", 0, 1.6))
    p.box("jaw", (-1.5, 0, -5), (3, 1, 6), light)
    for n in range(4):
        p.box("head", (-2 + (n % 2) * 3, .2, -9.2 + (n // 2) * 2), (1, 2, 1), thorn)
        p.box("jaw", (-1.6 + (n % 2) * 2.2, -1.4, -4.6 + (n // 2) * 2), (1, 2, 1), thorn)
    for x in (-2.6, 1.6):
        p.box("head", (x, -2.6, -5.4), (1, 1, 1), eye)
    for s, side in sides():
        p.part("ear_" + side, (s * 2, -3.6, -1), (-.3, 0, s * .35), "head", ("twitch", s, 1.2))
        p.box("ear_" + side, (-1, -5, -.5), (2, 5, 1), light)
        p.box("ear_" + side, (-.5, -7, -.5), (1, 2, 1), thorn)
        for tag, z, phase in (("f", -5.4, 0), ("b", 7, PI)):
            name = f"leg_{tag}{side}"
            p.part(name, (s * 3, 13, z), (.15 if tag == "b" else -.1, 0, 0), None, ("leg", phase + (0 if s < 0 else PI), 1))
            p.box(name, (-1.5, -2, -1.5), (3, 7, 3), vine)
            p.box(name, (-1, 5, -.5), (2, 6, 2), light)
            p.box(name, (-1.5, 9, -2.5), (3, 2, 4), vine)
            for x in (-1.4, .4):
                p.box(name, (x, 10, -3.6), (1, 1, 2), thorn)
    for n, (part, x, y, z) in enumerate((("body", -3.6, -5, -2), ("rear", 2, -4.6, 5), ("head", 2.4, -5, -2), ("rear", -2.6, -3.6, 8))):
        p.box(part, (x - 1, y - 1, z - 1), (3, 3, 3), rose)
        p.box(part, (x - .5, y - 1.6, z - .5), (2, 1, 2), M("f05870"))
    p.part("tail", (0, -1, 8.6), (.5, 0, 0), "rear", ("sway", 0, 1.2))
    p.box("tail", (-1, -1, 0), (2, 2, 7), light)
    p.part("tail2", (0, 0, 6.6), (.4, 0, 0), "tail", ("sway", 1, 1.2))
    p.box("tail2", (-.5, -.5, 0), (1, 1, 6), vine)
    p.box("tail2", (-1.5, -1.5, 5), (3, 3, 3), rose)


@pal
def bleeding_heart(p):
    p.hover = 4
    pink, white, drop = M("e84878", "ff98b4", "b02454"), M("fff0f4", "ffffff", "e0c4d0"), M("ff2848", "ffa0b0").glow()
    iron, vine, eye = M("6c6470", "948c9c", "4c4450"), M("4c7c3c", "70a854"), M("ffe080", "ffffff").glow()
    p.part("body", (0, 12, 0), anim=("pulse", 0, 1.2))
    # Two halves of a heart
    for s, side in sides():
        p.part("half_" + side, (0, 0, 0), (0, 0, s * .12), "body", ("sway", 0 if s < 0 else PI, .6))
        x = -7 if s < 0 else 0
        p.box("half_" + side, (x, -5, -3), (7, 6, 6), pink)
        p.box("half_" + side, (x + (1 if s < 0 else 0), -7, -2.5), (6, 2, 5), pink)
        p.box("half_" + side, (x + (2 if s < 0 else 0), 1, -2.5), (5, 2, 5), pink)
        p.box("half_" + side, (x + (4 if s < 0 else 0), 3, -2), (3, 2, 4), pink)
        p.part("flick_" + side, (s * 2, 4.6, 0), (0, 0, s * -.9), "body", ("twitch", s, 1.2))
        p.box("flick_" + side, (-1, 0, -1), (2, 5, 2), pink)
        p.box("flick_" + side, (-1.5, 4, -1), (3, 2, 2), white)
    for x in (-3.4, 1.4):
        p.box("body", (x, -3, -3.6), (2, 2, 1), eye)
        p.box("body", (x + .5, -2.6, -3.9), (1, 1, 1), M("50102c"))
    p.box("body", (-1.5, .6, -3.6), (3, 1, 1), M("50102c"))
    p.box("body", (-1.5, 4, -1.5), (3, 4, 3), white)
    for n, y in enumerate((9, 12.6, 15.4)):
        p.part(f"drop{n}", (0, y, 0), (0, 0, 0), "body", ("pulse", n * 1.5, 2))
        p.box(f"drop{n}", (-1 + n * .25, 0, -1 + n * .25), (2 if n < 2 else 1, 2, 2 if n < 2 else 1), drop)
    # The chain it hangs from, that holds on to nothing
    last, pivot = "body", (0, -6, 0)
    for n in range(6):
        name = f"link{n}"
        p.part(name, pivot, ((.1, -.08)[n % 2], PI / 2 if n else 0, (.08, -.1)[n % 2]), last, ("sway", n * .7, .5))
        for x, y, w, h in ((-1.5, -3.6, 1, 4), (.5, -3.6, 1, 4), (-.5, -3.6, 1, 1), (-.5, -.6, 1, 1)):
            p.box(name, (x, y, -.5), (w, h, 1), iron)
        last, pivot = name, (0, -2.8, 0)
    for n, (s, y) in enumerate(((-1, -4), (1, -2), (-1, 1))):
        p.part(f"vine{n}", (s * 6, y, 1), (0, s * -.4, s * (.4 + n * .2)), "body", ("sway", n * 2, 1))
        p.box(f"vine{n}", (-7 if s < 0 else 0, -.5, -.5), (7, 1, 1), vine)
        p.box(f"vine{n}", (-9 if s < 0 else 6, -1, -1.5), (3, 1, 3), vine)


@pal
def rosewindow(p):
    lead, dark = M("38343c", "544e5a", "24212a"), M("24212a", "38343c")
    panes = [M(a, b, c).glow(a) for a, b, c in (("e03848", "ff98a0", "a81c30"), ("f0a030", "ffd890", "b87018"), ("3870d8", "90b8ff", "2048a0"), ("38a860", "90e0a8", "207840"), ("9848d0", "d0a0f8", "6c2ca0"))]
    p.part("body", (0, 9, 0), anim=("sway", 0, .3))
    p.box("body", (-6, -6, -3), (12, 12, 6), lead)
    # The window in its chest: a rose of twelve panes
    for n in range(8):
        a = n * PI / 4
        p.part(f"pane{n}", (0, 0, -3.3), (0, 0, a), "body")
        p.box(f"pane{n}", (-1.5, -5.4, -.4), (3, 3, 1), panes[n % 2 * 2])
        p.box(f"pane{n}", (-.5, -2.4, -.4), (1, 1, 1), panes[1])
    p.box("body", (-1, -1, -4), (2, 2, 1), panes[1])
    for x, y in ((-5, -5), (4, -5), (-5, 4), (4, 4)):
        p.box("body", (x, y, -3.4), (1, 1, 1), panes[4])
    p.box("body", (-5, -5, 2.4), (10, 10, 1), panes[2])
    p.box("body", (-4, 6, -2.5), (8, 2, 5), lead)
    p.part("head", (0, -6, 0), anim=("look", 0, .8), parent="body")
    p.box("head", (-3.5, -7, -3.5), (7, 7, 7), lead)
    p.box("head", (-2.5, -8.6, -2.5), (5, 2, 5), lead)
    p.box("head", (-1, -10, -1), (2, 2, 2), panes[0])
    p.box("head", (-2.5, -5, -3.9), (2, 4, 1), panes[0])
    p.box("head", (.5, -5, -3.9), (2, 4, 1), panes[0])
    p.box("head", (-1, -6.6, -3.9), (2, 1, 1), panes[1])
    for s, side in sides():
        p.box("head", (3 if s > 0 else -4, -5, -2), (1, 4, 4), panes[2])
        p.part("leg_" + side, (s * 3, 16.6, 0), anim=("leg", 0 if s < 0 else PI, .6))
        p.box("leg_" + side, (-2, -1, -2), (4, 8, 4), lead)
        p.box("leg_" + side, (-1.5, 0, -2.4), (3, 4, 1), panes[3 if s < 0 else 4])
        p.box("leg_" + side, (-2.5, 6, -4), (5, 2, 6), lead)
        p.part("arm_" + side, (s * 7.6, -4.4, 0), (-.15, 0, -s * .1), "body", ("arm", PI if s < 0 else 0, .6))
        p.box("arm_" + side, (-2, -1, -2), (4, 11, 4), lead)
        p.box("arm_" + side, (-1.5, 2, -2.4), (3, 5, 1), panes[1 if s < 0 else 2])
        # Pointed arches as shoulders
        p.box("arm_" + side, (-3, -3, -3), (6, 3, 6), lead)
        p.box("arm_" + side, (-2, -5, -2), (4, 2, 4), panes[4 if s < 0 else 0])
        p.box("arm_" + side, (-1, -7, -1), (2, 2, 2), lead)
    p.part("mace", (0, 9.6, 0), (-1.3, 0, 0), "arm_r")
    p.box("mace", (-.5, -3, -.5), (1, 13, 1), dark)
    p.box("mace", (-2, 9, -2), (4, 4, 4), panes[0])
    for n in range(4):
        a = n * PI / 2
        p.box("mace", (3 * math.sin(a) - 1, 10, 3 * math.cos(a) - 1), (2, 2, 2), lead)
    p.part("shield", (2.4, 6, 0), (0, 0, 0), "arm_l")
    p.box("shield", (0, -7, -5), (1, 13, 10), lead)
    p.box("shield", (0, 6, -3), (1, 3, 6), lead)
    for n, (y, z) in enumerate(((-6, -4), (-6, 1), (-1, -4), (-1, 1), (4, -2))):
        p.box("shield", (.5, y, z), (1, 4, 3), panes[n])


@pal
def countess_briar(p):
    red, deep = M("b81c3c", "e85068", "7c0c28"), M("7c0c28", "a82040", "540818")
    hedge, leaf, thorn = M("3c5c2c", "58803c", "283f1e").spots("c02848", .1), M("547c38", "78a850"), M("d8b890", "f4e0c4")
    skin, hair, gold, eye = M("e4ccc8", "f8e8e4", "bca09c"), M("701830", "a03048"), M("e8c058", "fff4b0"), M("a0ff70", "ffffff").glow()
    # The skirt is a hedge maze in three terraces
    p.part("skirt", (0, 18, 0), anim=("sway", 0, .25))
    for level, (half, y, h) in enumerate(((10, 0, 6), (7, -5, 5), (4, -9, 4))):
        for x, z, w, d in ((-half, -half, 2 * half, 2), (-half, half - 2, 2 * half, 2), (-half, 2 - half, 2, 2 * half - 4), (half - 2, 2 - half, 2, 2 * half - 4)):
            p.box("skirt", (x, y, z), (w, h, d), hedge)
        p.box("skirt", (2 - half, y + 1, 2 - half), (2 * half - 4, h - 1, 2 * half - 4), deep)
        for n in range(4):
            a = n * PI / 2 + level * .8
            p.box("skirt", (half * .8 * math.sin(a) - 1, y - 2, half * .8 * math.cos(a) - 1), (2, 2, 2), red)
    p.box("skirt", (-2, 1, -10.4), (4, 5, 1), M("1c1420"))
    p.box("skirt", (-3, 0, -10.5), (6, 1, 1), gold)
    p.box("skirt", (-1, 3.4, -10.7), (2, 2, 1), eye)
    for x, z, w, d in ((-6, -8, 1, 5), (3, -8, 5, 1), (-8, 1, 5, 1), (5, 0, 1, 6), (-3, 5, 1, 4)):
        p.box("skirt", (x, -1, z), (w, 2, d), leaf)
    p.part("body", (0, 9, 0), (0, 0, 0), None, ("nod", 0, .5))
    p.box("body", (-2.5, -7, -2), (5, 8, 4), red)
    p.box("body", (-1, -6, -2.4), (2, 6, 1), gold)
    p.box("body", (-3.4, -.6, -2.6), (7, 1, 5), gold)
    p.part("collar", (0, -6.6, 1.6), (-.15, 0, 0), "body")
    for n in range(7):
        a = (n - 3) * .42
        p.part(f"fan{n}", (a * 2.2, 0, 0), (0, 0, a), "collar", ("nod", n, .6))
        p.box(f"fan{n}", (-1.5, -8 + abs(n - 3), -.5), (3, 8 - abs(n - 3), 1), red if n % 2 else deep)
        p.box(f"fan{n}", (-.5, -9.4 + abs(n - 3), -.5), (1, 2, 1), thorn)
    p.part("head", (0, -7, -.4), anim=("look", 0, 1), parent="body")
    p.box("head", (-2.5, -6, -2.5), (5, 6, 5), skin, Eyes(2, 2, "c8ff90", (1, 1), "2c7010", mouth="a01838"))
    p.box("head", (-3, -8, -2.8), (6, 3, 6), hair)
    p.box("head", (-3, -11, -1), (6, 4, 4), hair)
    p.box("head", (-1.5, -13, 0), (3, 2, 3), red)
    for x in (-2.4, -.5, 1.4):
        p.box("head", (x, -9.6, -3), (1, 2, 1), gold)
    for s, side in sides():
        p.part("curl_" + side, (s * 2.8, -5, 0), (0, 0, s * -.12), "head", ("sway", s, 1))
        p.box("curl_" + side, (-1, 0, -1), (2, 6, 2), hair)
        p.part("arm_" + side, (s * 3.4, -6, 0), (-.7 if s < 0 else -1.2, 0, -s * .45), "body", ("arm", PI if s < 0 else 0, .7))
        p.box("arm_" + side, (-1.5, -2, -1.5), (3, 4, 3), red)
        p.box("arm_" + side, (-1, 2, -1), (2, 6, 2), deep)
        p.box("arm_" + side, (-.5, 8, -.5), (1, 2, 1), skin)
        for n in range(3):
            # Whips of thorns
            name = f"whip{n}_{side}"
            p.part(name, (0, 9, 0) if n == 0 else (0, 6.6, 0), (.3 - n * .45, 0, s * (.2 - n * .25)), "arm_" + side if n == 0 else f"whip{n - 1}_{side}", ("wave", n + s, 1.2))
            p.box(name, (-.5, 0, -.5), (1, 7, 1), leaf)
            p.box(name, (.4, 2, -.5), (1, 1, 1), thorn)
            p.box(name, (-1.4, 4.6, -.5), (1, 1, 1), thorn)
        p.box(f"whip2_{side}", (-1.5, 6, -1.5), (3, 3, 3), red)
