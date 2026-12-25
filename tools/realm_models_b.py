"""The models of Dream Meadow, Gravewood, Idol Jungle and Bubble Marsh, see realms.py. Same units as in pal_models.py."""
import math

from pal_kit import Eyes, Mat
from pal_models import PI, biped, ears, horns, legs, pal, quad, tail, wings

M = Mat
SIDES = ((-1, "r"), (1, "l"))


def ring(p, name, parent, at, radius, mat, count=8, thick=1, flat=False, anim=None):
    """A ring of blocks, upright and seen from the front, or lying flat."""
    p.part(name, at, (0, 0, 0), parent, anim)
    for n in range(count):
        a = PI * 2 * n / count
        x, y = radius * math.cos(a), radius * math.sin(a)
        p.box(name, (x - thick / 2, -thick / 2 if flat else y - thick / 2, y - thick / 2 if flat else -thick / 2), (thick, thick, thick), mat)


# ---- Dream Meadow ----
@pal
def lullalamb(p):
    wool, puff, skin = M("e4d8f4", "f8f0ff", "b8a8d8").spots("ffffff", .2).low("c0b0e0", 2), M("d0e4f8", "f0f8ff", "a8bcdc"), M("a890c0", "bca4d4", "806c9c")
    quad(p, (10, 9, 13), wool, (2, 6, 2), M("8c78a8").low("5c4c78", 1), (5, 6, 5), skin, Eyes(3, 1, "5c4878", (1, 1), "5c4878"), lift=2, snout=(3, 2, 1), snout_mat=M("c4acd8"))
    # Clouds that have settled on it
    for n, (x, y, z, s) in enumerate(((-4, -5.5, -3, 6), (3, -6, 0, 7), (-3, -6, 4, 6), (5, -1, -3, 5), (-5.5, 0, 2, 5), (4, 0, 5, 5), (0, -2, 7, 6))):
        p.part(f"puff{n}", (x, y, z), (0, 0, 0), "body", ("pulse", n * 1.3, .8))
        p.box(f"puff{n}", (-s / 2, -s / 2, -s / 2), (s, s - 1, s), wool if n % 2 else puff)
    p.box("head", (-3, -6.4, -4.6), (6, 3, 5), puff)
    # The third eye is closed and glows through the lid
    p.box("head", (-1.5, -3.2, -5.4), (3, 1, 1), M("ffe49c", "fff4cc").glow())
    p.box("head", (-.5, -2.6, -5.5), (1, 1, 1), M("ffe49c").glow())
    ears(p, skin, 2.6, -2.6, -2, (2, 4, 1), 1.9)
    for n, (x, y) in enumerate(((5, -9), (8, -13), (6, -17))):
        p.part(f"star{n}", (x, y, -2), (0, 0, .78), "head", ("nod", n * 2, 3))
        p.box(f"star{n}", (-1, -1, -.5), (2 - n % 2, 2 - n % 2, 1), M("ffe49c", "fff4cc").glow())


@pal
def teddygeist(p):
    plush, light, belly = M("a87850", "bc8c60", "7c5438").spots("8c6040", .12), M("fff0a0", "fffbd8").glow(), M("d8b88c", "e8cca4")
    biped(p, (13, 12, 10), plush, (5, 5, 6), plush.low("d8b88c", 1), (5, 11, 5), plush.low("d8b88c", 2), (11, 9, 9), plush, None)
    p.box("body", (-4, -4, -5.6), (8, 8, 1), belly)
    # Seams that have burst, and what shines out of them
    for x, y, w, h in ((-.5, -4, 1, 8), (-2, -3, 4, 1), (-2, 0, 4, 1), (-2, 3, 4, 1)):
        p.box("body", (x, y, -6), (w, h, 1), light)
    p.box("body", (3.4, -6.4, -3), (2, 1, 6), light)
    p.box("head", (-2.5, -4.4, -6), (5, 4, 2), belly)
    p.box("head", (-1, -4.8, -6.6), (2, 1, 1), M("38281c"))
    p.box("head", (-4, -7, -5), (2, 2, 1), M("241c18", "3c302a"))
    # The other eye hangs on a thread
    p.box("head", (2, -7, -4.8), (2, 2, 1), light)
    p.part("eye", (3, -5.4, -5.2), (0, 0, .1), "head", ("dangle", 0, 1.6))
    p.box("eye", (-.5, 0, -.5), (1, 3, 1), M("d8d0c0"))
    p.box("eye", (-1, 3, -.7), (2, 2, 1), M("241c18", "3c302a"))
    for s, side in SIDES:
        p.part("ear_" + side, (s * 4.4, -8.4, 0), (0, 0, s * .4), "head", ("twitch", s, 1))
        p.box("ear_" + side, (-2.5, -3, -1), (5, 4, 2), plush)
        p.box("ear_" + side, (-1.5, -2, -1.4), (3, 2, 1), belly)
        p.box("arm_" + side, (-3, 1.4, -3), (6, 1, 6), light)
    p.box("leg_l", (-3, 1, -3.4), (3, 3, 1), M("7c94c4", "98b0dc"))
    p.box("body", (-7, 2, 1), (3, 4, 3), M("c46c7c", "dc8c98"))
    p.box("head", (-6, -2, -4), (12, 2, 8), M("c84c64", "e0687c", "983448"))
    p.box("head", (-4, -1, -5.6), (3, 4, 1), M("c84c64", "e0687c"))


@pal
def pillowisp(p):
    p.hover = 5
    cloth, trim, cap = M("dcecfc", "f4faff", "a8c0e0").stripes("b8d4f4", 0, 4), M("88a8dc", "a4c0ec"), M("6c7cc8", "8898dc", "4c5a9c").stripes("ffe49c", 1, 4)
    p.part("body", (0, 14, 0), anim=("pulse", 0, 1))
    p.box("body", (-7, -5, -3), (14, 10, 6), cloth, Eyes(4, 4, "4c5a8c", (2, 1), "4c5a8c", mouth="8898c4"))
    p.box("body", (-5.5, -4, -4), (3, 2, 1), M("f4b8c8"))
    p.box("body", (2.5, -4, -4), (3, 2, 1), M("f4b8c8"))
    p.boxes[-1]["pos"], p.boxes[-2]["pos"] = (3, 1.4, -3.4), (-6, 1.4, -3.4)
    # Corners with tassels
    for n, (x, y) in enumerate(((-7, -5), (7, -5), (-7, 5), (7, 5))):
        p.part(f"corner{n}", (x, y, 0), (0, 0, (.78 if x * y > 0 else -.78)), "body", ("twitch", n, 2))
        p.box(f"corner{n}", (-1.5, -1.5, -1.5), (3, 3, 3), trim)
        p.box(f"corner{n}", (-.5, -4 if y < 0 else 1, -.5), (1, 3, 1), M("ffe49c"))
    p.part("cap", (1, -4.6, 0), (0, 0, .25), "body")
    p.box("cap", (-4, -3, -3.5), (8, 3, 7), M("f8f8ff"))
    p.box("cap", (-3, -6, -2.5), (6, 3, 5), cap)
    p.part("cap2", (1, -5.6, 0), (0, 0, .7), "cap", ("twitch", 1, 2))
    p.box("cap2", (-2, -5, -1.5), (4, 5, 3), cap)
    p.part("cap3", (0, -4.6, 0), (0, 0, .9), "cap2", ("twitch", 2, 3))
    p.box("cap3", (-1, -4, -1), (2, 4, 2), cap)
    p.box("cap3", (-1.5, -6.4, -1.5), (3, 3, 3), M("ffffff").glow())
    wings(p, M("f4f8ff", "ffffff", "c0d0e8").outer("a8c0e8", 2), 6.6, 12, 1.6, (6, 1, 5), .3, ((5, 1, 4), M("c8dcf4", "e4f0ff")), 1.2)
    for n in range(4):
        p.part(f"feather{n}", (-4 + n * 2.7, 5, 0), (.2, 0, 0), "body", ("dangle", n * 1.7, 2))
        p.box(f"feather{n}", (-1, 0, -.5), (2, 3 + n % 2 * 2, 1), M("ffffff", "ffffff", "d0dcf0"))


@pal
def marionyx(p):
    wood, dark, joint, thread = M("5a4a80", "705e9c", "3c3060").stripes("48396c", 2, 4), M("342a54", "463a6c"), M("e0b060", "f4cc84"), M("c8e8ff", "f0faff").glow()
    quad(p, (7, 7, 13), wood, (3, 8, 3), wood.low("241c3c", 2), (7, 6, 6), wood, Eyes(2, 2, "ffe860", (2, 1), "c86c20"), lift=1, snout=(4, 2, 2), snout_mat=M("c8b0a0", "dcc8b8"))
    ears(p, dark, 2.4, -3.4, -2.4, (2, 3, 1), .25)
    # A jaw on hinges
    p.box("head", (-2, 2, -7.6), (4, 1, 5), joint)
    for s, side in SIDES:
        p.box("head", (s * 2 - .5, .4, -8.2), (1, 2, 1), dark)
        p.box("body", (s * 3 - 1.5, -4, -6), (3, 3, 3), joint)
        p.box("body", (s * 3 - 1.5, -4, 3), (3, 3, 3), joint)
    for leg in ("leg_br", "leg_bl", "leg_fr", "leg_fl"):
        p.box(leg, (-2, 3, -2), (4, 1, 4), joint)
    tail(p, wood, 11, 6, (2, 2, 6), .7, more=(((2, 2, 5), .3, dark), ((2, 2, 4), .4, joint)))
    # The threads go up to a cross that nobody holds
    p.part("cross", (0, -9, 0), anim=("twitch", 0, 1.4))
    p.box("cross", (-7, -1, -1), (14, 2, 2), joint)
    p.box("cross", (-1, -1, -8), (2, 2, 16), joint)
    p.box("cross", (-1, -1.4, -1), (2, 1, 2), thread)
    for n, (x, z, long) in enumerate(((-6, 0, 18), (6, 0, 18), (0, -7, 14), (0, 7, 17))):
        p.part(f"thread{n}", (x, 1, z), (0, 0, 0), "cross", ("dangle", n * 1.5, .3))
        p.box(f"thread{n}", (-.5, 0, -.5), (1, long, 1), thread)


@pal
def nightmarezzo(p):
    shade, mane, brass = M("2c2444", "3e3460", "1a1430").spots("4c3c78", .08), M("8c5ce0", "b48cff", "5c38a4").glow("8c5ce0"), M("d8a850", "f4cc78", "a07830")
    # The music box: a round stage with a melody around it
    p.part("box", (0, 24, 0))
    p.box("box", (-9, -5, -9), (18, 5, 18), M("7c3c5c", "94506f", "582840").stripes("d8a850", 1, 5))
    p.box("box", (-8, -6, -8), (16, 1, 16), brass)
    p.box("box", (-3, -4, -9.6), (6, 3, 1), brass)
    p.part("crank", (9, -2.6, 0), (0, PI / 2, 0), "box", ("spin", 0, 1))
    p.box("crank", (-.5, -.5, 0), (1, 1, 3), brass)
    p.box("crank", (-.5, 0, 2), (1, 4, 1), brass)
    p.box("crank", (-1, 3, 2), (2, 2, 3), M("f0e8f8"))
    p.part("stage", (0, 18, 0), anim=("spin_y", 0, .35))
    p.box("stage", (-6, -1, -6), (12, 1, 12), M("f0e8f8", "fff8ff").spots("e8b8d8", .2))
    p.box("stage", (-.5, -10, -.5), (1, 10, 1), brass)
    # It rears on the pole
    p.part("body", (0, -11, 1), (-.55, 0, 0), "stage", ("nod", 0, .8))
    p.box("body", (-3.5, -3.5, -7), (7, 7, 14), shade)
    for n, (x, z, bend) in enumerate(((-2.4, -5, -.9), (2.4, -5, -.3), (-2.4, 5.5, .7), (2.4, 5.5, .4))):
        p.part(f"leg{n}", (x, 2.6, z), (bend, 0, 0), "body", ("nod", n * 1.8, 2.4))
        p.box(f"leg{n}", (-1.5, 0, -1.5), (3, 6, 3), shade)
        p.part(f"shin{n}", (0, 5.6, 0), (1.1 if n < 2 else .2, 0, 0), f"leg{n}")
        p.box(f"shin{n}", (-1, 0, -1), (2, 6, 2), shade.low("8c5ce0", 1))
        p.box(f"shin{n}", (-1.5, 5, -1.5), (3, 2, 3), mane)
    p.part("neck", (0, -2, -6), (.75, 0, 0), "body")
    p.box("neck", (-2, -9, -2.5), (4, 10, 5), shade)
    p.part("head", (0, -8, -1), (-.1, 0, 0), "neck", ("look", 0, .8))
    p.box("head", (-2.5, -3, -5), (5, 5, 6), shade, Eyes(1, 1, "ffffff", (2, 1), "ff70c0"))
    p.box("head", (-2, -1, -9), (4, 3, 4), shade)
    ears(p, shade, 1.6, -2.6, 0, (1, 3, 1), .2)
    p.part("horn", (0, -2.6, -3.4), (.5, 0, 0), "head")
    p.box("horn", (-.5, -6, -.5), (1, 6, 1), M("ffe49c", "fff4cc").glow())
    for n in range(5):
        p.part(f"mane{n}", (0, -8 + n * 2, 2), (.7 + n * .1, 0, 0), "neck", ("nod", n, 2))
        p.box(f"mane{n}", (-1, -1, 0), (2, 3, 5 + n % 2 * 2), mane)
    p.part("tail", (0, -2.4, 6.6), (.3, 0, 0), "body", ("sway", 0, 1.6))
    p.box("tail", (-1.5, -1.5, 0), (3, 3, 6), mane)
    p.part("tail2", (0, 0, 5.4), (-.5, 0, 0), "tail", ("sway", 1, 1.6))
    p.box("tail2", (-1, -1, 0), (2, 2, 6), mane)


# ---- Gravewood ----
@pal
def doorwraith(p):
    bark, wood, dark, arm = M("4c4238", "5e5246", "342c24").stripes("3c342a", 0, 3), M("6e5038", "84644a", "4c3624").stripes("5a4030", 0, 4), M("0c0a14", "14101e"), M("98a4a0", "b4c0bc", "6c7874")
    p.part("body", (0, 24, 0))
    # A trunk with a frame, a dark inside and roots
    p.box("body", (-7, -22, -1), (14, 22, 7), bark)
    p.box("body", (-5, -19, -1.4), (10, 19, 1), dark)
    for x in (-7, 5):
        p.box("body", (x, -20, -2.6), (2, 20, 2), M("8c8478", "a49c90"))
    p.box("body", (-7, -22, -2.6), (14, 2, 2), M("8c8478", "a49c90"))
    p.box("body", (-2, -24, -3), (4, 3, 2), M("8c8478", "a49c90").spots("6c8c5c", .3))
    for x, h in ((-5, 5), (1, 8), (4, 4)):
        p.box("body", (x, -22 - h, 1), (2, h, 2), bark)
    for x in (-10, 7):
        p.box("body", (x, -3, 0), (3, 3, 5), bark)
    # Two eyes that never come nearer
    p.box("body", (-2.6, -15, -1.8), (2, 1, 1), M("e8fff0").glow())
    p.box("body", (1, -15, -1.8), (2, 1, 1), M("e8fff0").glow())
    # The door stands open
    p.part("door", (-5, 4, -2), (0, 1.15, 0), None, ("sway", 0, .8))
    p.box("door", (0, 0, -1), (9, 19, 1), wood)
    p.box("door", (1.5, 2, -1.4), (6, 5, 1), M("5a4030"))
    p.box("door", (1.5, 10, -1.4), (6, 6, 1), M("5a4030"))
    p.box("door", (7, 8.4, -2.4), (1, 2, 2), M("d8b050", "f4d078"))
    for n, (x, y, turn, side, long) in enumerate(((2.6, 10, -1.35, -.25, 9), (-1.8, 13, -1.1, .3, 11), (2.4, 16.5, -1.0, -.5, 8))):
        p.part(f"arm{n}", (x, y, -1), (turn, 0, side), None, ("arm", n * 2.1, .7))
        p.box(f"arm{n}", (-1, 0, -1), (2, long, 2), arm)
        p.part(f"hand{n}", (0, long - .4, 0), (.7, 0, 0), f"arm{n}", ("nod", n * 2, 3))
        p.box(f"hand{n}", (-1, 0, -1), (2, 5, 2), arm)
        for k in (-1.5, -.5, .5):
            p.box(f"hand{n}", (k, 5, -.5), (1, 4 if k == -.5 else 3, 1), arm)


@pal
def ravenscribe(p):
    robe, plume, trim = M("40384c", "544a64", "2a2434").low("a08848", 1), M("20202c", "323244", "14141c").spots("3c3c58", .1), M("c8a858", "e4c87c")
    biped(p, (8, 9, 6), robe, (2, 3, 2), M("b89048"), (3, 8, 3), robe, (6, 6, 6), plume, Eyes(2, 2, "ffe860", (1, 2), "5c1c1c"))
    p.part("skirt", (0, 18.6, 0), anim=("twitch", 0, .5))
    p.box("skirt", (-5, -2, -4), (10, 6, 8), robe)
    p.box("body", (-4.5, -5, -3.5), (9, 3, 7), plume)
    p.box("body", (-.5, -2, -3.6), (1, 6, 1), trim)
    p.box("head", (-1, -3.6, -7), (2, 2, 4), M("48443c", "5c584c"))
    p.box("head", (-.5, -2, -6), (1, 1, 3), M("38342c"))
    p.box("head", (-4, -7, -4), (8, 1, 8), M("2a2434", "3a3248"))
    p.box("head", (-2.5, -10, -2.5), (5, 3, 5), M("2a2434", "3a3248").low("a08848", 1))
    p.box("head", (1.2, -4.8, -3.6), (3, 3, 1), trim)
    for s, side in SIDES:
        p.part("wing_" + side, (s * 3.4, 12.6, 2.4), (.25, 0, -s * .3), None, ("tuck", 0 if s < 0 else PI, 1.4))
        p.box("wing_" + side, (-3 if s < 0 else 0, 0, 0), (3, 9, 2), plume)
        p.box("wing_" + side, (-2 if s < 0 else 0, 8, 0), (2, 4, 1), plume)
        p.box("arm_" + side, (-2, 5, -2), (4, 2, 4), robe)
        p.box("arm_" + side, (-1, 7, -1), (2, 1, 2), plume)
    # A quill as long as a lance, and the list of those who are next
    p.part("quill", (0, 7.4, 0), (1.2, 0, .15), "arm_r")
    p.box("quill", (-.5, -10, -.5), (1, 16, 1), M("e8e4d8", "ffffff"))
    p.box("quill", (-1.5, -16, -.5), (3, 9, 1), M("20202c", "323244").outer("5050a0", 1))
    p.box("quill", (-.5, 6, -.5), (1, 2, 1), M("d83848").glow())
    p.part("list", (0, 7, -1), (-1.4, 0, 0), "arm_l", ("nod", 0, 1))
    p.box("list", (-2.5, 0, -1), (5, 1, 7), M("e8dcbc", "f4ecd4").stripes("78684c", 2, 2))
    p.part("list2", (0, .5, -1), (.9, 0, 0), "list", ("nod", 1, 2))
    p.box("list2", (-2.5, 0, -1), (5, 8, 1), M("e8dcbc", "f4ecd4").stripes("78684c", 1, 2))


@pal
def mournoak(p):
    bark, veil, leaf = M("5c5048", "706258", "403830").stripes("4a4038", 0, 3), M("26242e", "383642", "18161e"), M("5c7068", "748a80", "44564e")
    biped(p, (11, 14, 9), bark, (5, 6, 5), bark, (4, 14, 4), bark, (8, 7, 7), bark, None, -1)
    p.box("head", (-2.6, -4, -4), (2, 1, 1), M("b8d8e8").glow())
    p.box("head", (.6, -4, -4), (2, 1, 1), M("b8d8e8").glow())
    # The veil covers the face and falls down the back
    p.part("veil", (0, -7, -4.6), (-.08, 0, 0), "head", ("nod", 0, .6))
    p.box("veil", (-4.5, 0, 0), (9, 3, 1), veil)
    p.box("veil", (-4.5, 3, 0), (1, 6, 1), veil)
    p.box("veil", (3.5, 3, 0), (1, 6, 1), veil)
    p.part("back", (0, -7, 4), (.18, 0, 0), "head", ("nod", 2, .8))
    p.box("back", (-5, 0, 0), (10, 16, 1), veil.low("48445a", 1))
    # The crown of the willow hangs down all around
    p.box("head", (-6, -11, -5.5), (12, 4, 11), leaf)
    p.box("head", (-4, -13, -4), (8, 2, 8), leaf)
    for n in range(12):
        a = PI * 2 * n / 12 + .26
        x, z = 6.4 * math.sin(a), -6 * math.cos(a)
        long = (5 if z < -3 and abs(x) < 4 else 12) + n * 5 % 5
        p.part(f"twig{n}", (x, -9, z), (math.cos(a) * -.1, 0, -math.sin(a) * .1), "head", ("nod", n * 1.1, 1.4))
        p.box(f"twig{n}", (-1, 0, -.5), (2, long, 1), leaf.low("90a498", 2) if n % 2 else M("4c5e56", "647a70").low("90a498", 2))
    # A wreath with a ribbon in front of the chest
    ring(p, "wreath", "body", (0, 0, -5.4), 4, M("3c5c40", "50784e").spots("e8e0f0", .25), 10, 2)
    p.part("ribbon", (0, 4, -6), (0, 0, 0), "wreath", ("nod", 0, 2))
    p.boxes[-1]["mat"] = M("3c5c40", "50784e").spots("e8e0f0", .25)
    p.parts["ribbon"]["pivot"] = (0, 3.4, -1.4)
    p.box("ribbon", (-2, 0, 0), (2, 6, 1), M("8c3048", "a84860"))
    p.box("ribbon", (0, 0, 0), (2, 5, 1), M("742438", "8c3048"))
    for s, side in SIDES:
        for k in (-1.8, 0, 1.2):
            p.box("arm_" + side, (k - .2, 12, -1), (1, 4, 1), bark)


@pal
def lichenknight(p):
    bone, lichen, orange, steel = M("d0c8b0", "e8e0c8", "a09880"), M("8cac7c", "a8c898", "648058").spots("c8dcb0", .2), M("d89c48", "ecb868"), M("6c7078", "868a94", "4c5058").spots("8cac7c", .15)
    biped(p, (7, 10, 5), bone, (2, 8, 2), bone, (2, 9, 2), bone, (6, 6, 6), bone, Eyes(2, 2, "b0ff90", (1, 2), "285c28"))
    p.box("body", (-4, -5.4, -3), (8, 5, 6), steel)
    p.box("body", (-3, -1, -3), (6, 1, 1), lichen)
    p.box("body", (-3.6, 2.4, -2.8), (7, 3, 6), lichen)
    p.box("body", (1, -4, -3.8), (4, 4, 1), lichen)
    p.box("body", (-2, -3.4, 2.4), (5, 6, 1), orange)
    # The helmet has rusted open
    p.box("head", (-3.5, -7, -3.5), (7, 3, 7), steel)
    p.box("head", (-3.5, -4, 0), (7, 4, 4), steel)
    p.box("head", (-.5, -4, -4), (1, 3, 1), steel)
    p.box("head", (-4.4, -6, -1), (3, 5, 4), lichen)
    p.part("plume", (0, -7, 1), (-.5, 0, 0), "head", ("nod", 0, 1.5))
    p.box("plume", (-1, -4, -1), (2, 4, 6), lichen)
    p.box("plume", (-1, -2, 5), (2, 5, 3), orange)
    for s, side in SIDES:
        p.box("arm_" + side, (-2, -2, -2), (4, 3, 4), steel)
        p.box("arm_" + side, (-1.5, 4, -1.5), (3, 2, 3), lichen if s < 0 else orange)
        p.box("leg_" + side, (-1.5, 2, -1.5), (3, 2, 3), lichen if s > 0 else orange)
        p.box("leg_" + side, (-1.5, 6.4, -2.6), (3, 2, 4), steel)
    p.part("lance", (0, 8, 0), (1.35, 0, .05), "arm_r")
    p.box("lance", (-.5, -8, -.5), (1, 26, 1), M("5c4a38", "74604c"))
    p.box("lance", (-1.5, 3, -1.5), (3, 2, 3), steel)
    p.box("lance", (-1, 16, -1), (2, 5, 2), steel)
    p.part("shield", (1.4, 5, 0), (0, 0, 0), "arm_l")
    p.box("shield", (0, -5, -4), (1, 9, 8), M("707c80", "8c989c").spots("8cac7c", .35))
    p.box("shield", (.4, 4, -2.5), (1, 3, 5), lichen)
    p.box("shield", (.6, -3, -1), (1, 5, 2), orange)


@pal
def sexton(p):
    coat, shirt, iron, glow = M("2e2c34", "403e48", "1c1a20").low("4c4438", 1), M("6c6458", "80786a"), M("3c3c44", "54545e"), M("ffd070", "fff0b0", "f0a040").glow()
    biped(p, (9, 13, 6), coat, (3, 9, 3), M("38343c").low("4c4030", 3), (3, 13, 3), coat, None, None, None)
    p.box("body", (-2, -6.4, -3.6), (4, 9, 1), shirt)
    p.part("coat", (0, 14, 0), anim=("twitch", 0, .4))
    p.box("coat", (-5, 0, -3.5), (10, 6, 7), coat)
    p.box("coat", (-1, 0, -4), (2, 6, 1), M("1c1a20"))
    # A collar without a head, and the lantern that floats above it
    for x, z, w, d in ((-4, -3.4, 8, 1), (-4, 2.4, 8, 1), (-4, -3, 1, 6), (3, -3, 1, 6)):
        p.box("body", (x, -9, z), (w, 3, d), coat)
    p.box("body", (-1.5, -7.2, -1.5), (3, 1, 3), M("7c2430"))
    p.part("head", (0, -.6, 0), anim=("look", 0, 1))
    p.box("head", (-3, -7, -3), (6, 6, 6), glow, Eyes(2, 2, "7c2c10", (1, 2), "5c1c08", mouth="7c2c10"))
    p.box("head", (-4, -1, -4), (8, 1, 8), iron)
    p.box("head", (-4, -8, -4), (8, 1, 8), iron)
    p.box("head", (-2.5, -10, -2.5), (5, 2, 5), iron)
    for x in (-4, 3):
        for z in (-4, 3):
            p.box("head", (x, -7, z), (1, 6, 1), iron)
    # A tall hat on top of it, as it should be
    p.box("head", (-5, -11, -5), (10, 1, 10), M("1c1a20", "2c2a32"))
    p.box("head", (-3, -18, -3), (6, 7, 6), M("1c1a20", "2c2a32").low("7c2430", 2))
    for s, side in SIDES:
        p.box("arm_" + side, (-2, -2, -2), (4, 3, 4), coat)
        p.box("arm_" + side, (-1.5, 11, -1.5), (3, 3, 3), M("b8b0a4", "d0c8bc"))
    p.part("spade", (0, 12.4, 0), (1.05, 0, .1), "arm_r")
    p.box("spade", (-.5, -9, -.5), (1, 24, 1), M("6c5038", "86684c"))
    p.box("spade", (-2, -10, -.5), (4, 1, 1), M("6c5038", "86684c"))
    p.box("spade", (-2.5, 14, -.6), (5, 7, 1), M("8c98a0", "b0bcc4").low("d8e4ec", 1))
    p.box("spade", (-1.5, 21, -.6), (3, 1, 1), M("d8e4ec"))
    p.part("chain", (0, 13, 0), (0, 0, -.1), "arm_l", ("nod", 0, 2.4))
    p.box("chain", (-.5, 0, -.5), (1, 3, 1), iron)
    p.box("chain", (-1.5, 3, -1.5), (3, 4, 3), M("a8c8ff", "d8e8ff").glow())
    p.box("chain", (-2, 7, -2), (4, 1, 4), iron)
    # A gravestone on the back
    p.part("stone", (0, 1, 4), (.1, 0, 0))
    p.box("stone", (-4, 0, 0), (8, 12, 2), M("84888c", "9ca0a4").spots("6c8c5c", .15))
    p.box("stone", (-3, -1.4, 0), (6, 2, 2), M("84888c", "9ca0a4"))
    p.box("stone", (-1, 2, 1.4), (2, 6, 1), M("5c6064"))
    p.box("stone", (-2, 4, 1.4), (4, 2, 1), M("5c6064"))


# ---- Idol Jungle ----
@pal
def totemtrio(p):
    stone, moss = M("8c8470", "a49c88", "645e4e").spots("7a7260", .2), M("5c8c44", "74a858")
    colors = (("d85c38", "ff8840"), ("4c9cb8", "70e0ff"), ("c8a838", "ffe860"))
    for n, (y, w, h) in enumerate(((24, 11, 9), (15, 10, 9), (6, 9, 8))):
        name = ("body", "middle", "head")[n]
        p.part(name, (0, y, 0), (0, (-.12, .14, 0)[n], 0), None, ("sway" if n < 2 else "look", n * 2, .4 if n < 2 else .8))
        paint, shine = M(colors[n][0], colors[n][1]), M(colors[n][1]).glow()
        p.box(name, (-w / 2, -h, -w / 2), (w, h, w - 1), stone)
        p.box(name, (-w / 2 - .4, -h + .4, -w / 2 - .4), (w + 1, 2, w), paint)
        for s in (-1, 1):
            p.box(name, (s * 2.6 - 1, -h + 3, -w / 2 - .5), (2, 2, 1), M("241e18"))
            p.box(name, (s * 2.6 - .5, -h + 3.4, -w / 2 - .9), (1, 1, 1), shine)
            p.box(name, (s * (w / 2 + 1) - 1, -h + 2.6, -2), (2, 4, 4), paint if n % 2 else stone)
        p.box(name, (-1, -h + 3.6, -w / 2 - 1.6), (2, 3, 2), stone)
        # The mouth it spits from
        p.box(name, (-2.5, -2.8, -w / 2 - .5), (5, 2, 1), M("180c08"))
        p.box(name, (-1.5, -2.4, -w / 2 - .8), (3, 1, 1), shine)
    for x, z, w in ((-5, -3, 4), (1, 1, 5), (-2, 3, 3)):
        p.box("body", (x, -9.6, z), (w, 1, 3), moss)
    p.box("middle", (2, -9.5, -4), (3, 1, 4), moss)
    p.box("head", (-4, -9, -2), (6, 1, 5), moss)
    for n, x in enumerate((-3, 0, 3)):
        p.part(f"feather{n}", (x, -8, 0), (-.1, 0, x * .13), "head", ("nod", n, 1.6))
        p.box(f"feather{n}", (-1, -8 if n == 1 else -6, -.5), (2, 8 if n == 1 else 6, 1), M(*colors[n]))
    legs(p, stone, 4, -3, 3, (3, 1, 3))


@pal
def quetzaling(p):
    p.hover = 5
    green, belly, jade = M("1f8c6c", "34b48c", "14604a").stripes("2ca880", 2, 3), M("d84c50", "ec6c68"), M("7ce0a8", "b4ffd0", "4ca87c")
    p.part("neck", (0, 14, -5), (-.7, 0, 0))
    p.box("neck", (-2.5, -2.5, -6), (5, 5, 8), green)
    p.box("neck", (-1.5, 2, -6), (3, 1, 8), belly)
    p.part("head", (0, 0, -5.4), (.7, 0, 0), "neck", ("look", 0, 1))
    p.box("head", (-3, -3, -6), (6, 6, 7), green, Eyes(1, 2, "ffe860", (1, 2), "c85c18"))
    p.box("head", (-1.5, -1.4, -9), (3, 2, 4), jade)
    p.box("head", (-1.5, 1, -8), (3, 2, 3), jade)
    p.box("head", (-1, -1, -10), (2, 3, 1), jade)
    for n, (x, tilt, long) in enumerate(((0, 0, 9), (-1.6, -.45, 8), (1.6, .45, 8), (-2.6, -.95, 6), (2.6, .95, 6))):
        p.part(f"crest{n}", (x, -2.4, -1), (-.55, 0, tilt), "head", ("nod", n * 1.3, 1.6))
        p.box(f"crest{n}", (-1, -long, -.5), (2, long, 1), (M("d84c50", "ec6c68"), M("f0c040", "ffdc70"), M("2c90d0", "50b4f0"))[n % 3].high("ffffff", 1))
    last, pivot = None, (0, 14, -3.6)
    for n, (w, long, bend) in enumerate(((5, 7, -.3), (5, 7, .15), (4, 7, .3), (3, 6, -.2), (2, 5, -.3))):
        name = f"seg{n}"
        p.part(name, pivot, (bend, .3 if n % 2 else -.3, 0), last, ("wave", n * .9, 1.1))
        p.box(name, (-w / 2, -w / 2, 0), (w, w, long), green)
        if w > 2:
            p.box(name, (-w / 2 + .5, w / 2 - .4, 0), (w - 1, 1, long), belly)
        last, pivot = name, (0, 0, long - .6)
    for n, (x, tilt) in enumerate(((0, 0), (-1, -.4), (1, .4))):
        p.part(f"fan{n}", (x * .5, 0, 4.4), (.1, tilt, 0), "seg4", ("sway", n, 1))
        p.box(f"fan{n}", (-1, -.5, 0), (2, 1, 9 if not n else 7), (M("2c90d0", "50b4f0"), M("d84c50", "ec6c68"), M("f0c040", "ffdc70"))[n].back("ffffff", 1))
    wings(p, M("2ca880", "50d0a0", "1c7858").outer("f0c040", 2), 2.4, 12.6, 0, (8, 1, 7), .35, ((8, 1, 6), M("2c90d0", "50b4f0", "1c64a0").outer("d84c50", 2)), 1.1)


@pal
def vinepriest(p):
    vine, leaf, gold, robe = M("3c6c34", "508844", "284c24").stripes("5c9848", 1, 3), M("5cac4c", "7ccc64", "408038"), M("e8b83c", "ffdc70", "b08420"), M("7c2c54", "984070", "581c3a")
    p.part("body", (0, 16, 0), anim=("twitch", 0, .4))
    p.box("body", (-3.5, -9, -2.5), (7, 11, 5), vine)
    p.box("body", (-1.5, -8, -3.4), (3, 13, 1), robe.low("e8b83c", 2))
    p.box("body", (-5, -10, -3.5), (10, 2, 7), leaf)
    # No feet, but a knot of roots that creeps
    for n in range(8):
        a = PI * 2 * n / 8 + .39
        p.part(f"root{n}", (2.4 * math.sin(a), 17, -2.4 * math.cos(a)), (-math.cos(a) * .5, 0, -math.sin(a) * .5), None, ("scuttle", n * 2.1, .5))
        p.box(f"root{n}", (-1, 0, -1), (2, 8, 2), vine)
    p.part("head", (0, 6, 0), anim=("look", 0, 1))
    p.box("head", (-3, -7, -2.5), (6, 7, 5), vine)
    p.box("head", (-4, -9, -4), (8, 10, 2), gold)
    p.box("head", (-3, 1, -3.9), (6, 1, 1), gold)
    for s in (-1, 1):
        p.box("head", (s * 2 - 1, -5.6, -4.4), (2, 1, 1), M("1c2c14"))
        p.box("head", (s * 2 - .5, -5.6, -4.8), (1, 1, 1), M("a0ff60").glow())
        p.box("head", (s * 5 - 1, -5, -3), (2, 3, 2), gold)
        p.box("head", (s * 5 - .5, -2, -2.5), (1, 2, 1), M("50d8a0", "90ffc8"))
    p.box("head", (-.5, -5, -5), (1, 3, 1), gold)
    p.box("head", (-1.5, -1.4, -4.6), (3, 1, 1), M("1c2c14"))
    p.box("head", (-1, -8.6, -4.6), (2, 2, 1), M("50d8a0", "90ffc8").glow())
    # Rays of leaves behind the mask
    for n in range(7):
        a = (n - 3) * .5
        p.part(f"ray{n}", (math.sin(a) * 3.4, -5 - math.cos(a) * 3, -1), (0, 0, a), "head", ("twitch", n, 1))
        p.box(f"ray{n}", (-1, -6 if n % 2 else -8, -.5), (2, 6 if n % 2 else 8, 1), leaf.high("d84c90", 2) if n % 2 else leaf.high("e8b83c", 1))
    for s, side in SIDES:
        p.part("arm_" + side, (s * 4.6, 7.4, 0), (-.7, 0, -s * .35), None, ("arm", PI if s < 0 else 0, .8))
        p.box("arm_" + side, (-1, -1, -1), (2, 10, 2), vine)
        p.box("arm_" + side, (-2, 0, -2), (4, 3, 4), leaf)
        p.box("arm_" + side, (-1.5, 7, -1.5), (3, 1, 3), gold)
        for k in (-1.5, -.5, .5):
            p.box("arm_" + side, (k, 9, -.5), (1, 3, 1), leaf)
    p.part("censer", (0, 9, 0), (.7, 0, 0), "arm_l", ("dangle", 0, 2))
    p.box("censer", (-.5, 0, -.5), (1, 5, 1), gold)
    p.box("censer", (-2, 5, -2), (4, 3, 4), gold)
    p.box("censer", (-1, 4, -1), (2, 1, 2), M("a0ff60").glow())


@pal
def panthergeist(p):
    smoke, mark = M("343846", "484e60", "20222c").spots("424858", .2), M("f0ece0", "ffffff").glow()
    red = M("e04838", "ff7058").glow()
    quad(p, (7, 7, 13), smoke, (3, 9, 3), smoke.low("5c6478", 2), (7, 6, 6), smoke, Eyes(2, 2, "ffffff", (2, 1), "60e8d0"), lift=1, snout=(4, 3, 2))
    ears(p, smoke, 2.4, -3.4, -2.4, (2, 2, 1), .2)
    # Painted signs on fur that is not there
    p.box("head", (-2.6, -4.3, -5.2), (5, 1, 1), red)
    p.box("head", (-.5, -4.4, -5), (1, 1, 4), red)
    for s in (-1, 1):
        p.box("head", (s * 2.6 - .5, .4, -6.4), (1, 2, 1), mark)
        for n, (y, z, h, d) in enumerate(((-2, -5, 1, 4), (-2, -5, 4, 1), (1, -5, 1, 4), (0, -3, 1, 1), (-2, 1, 4, 1), (-2, 3, 4, 1), (-2, 5, 4, 1))):
            p.box("body", (s * 3.5 - .5, y, z), (1, h, d), red if n == 3 else mark)
    for n, leg in enumerate(("leg_br", "leg_bl", "leg_fr", "leg_fl")):
        p.box(leg, (-2, 2, -2), (4, 1, 4), mark if n % 2 else red)
    # It comes apart into smoke behind
    for n, (x, y, z, s) in enumerate(((-2, -4.5, 2, 4), (2, -5, 5, 4), (0, -6.4, 7, 3), (-2, -8, 9, 3), (1.6, -9.4, 11, 2))):
        p.part(f"smoke{n}", (x, y, z), (.3, .4 * n, .2), "body", ("pulse", n * 1.4, 1.6))
        p.box(f"smoke{n}", (-s / 2, -s / 2, -s / 2), (s, s, s), M("5c6478", "78829a", "424858"))
    tail(p, smoke, 9, 6, (3, 3, 5), .5, more=(((3, 3, 5), .4, M("484e60", "5c6478")), ((2, 2, 5), .4, M("5c6478", "78829a")), ((2, 2, 3), .3, mark)))


@pal
def sunken_idol(p):
    p.hover = 6
    stone, dark, moss, leaf = M("7c8070", "969a88", "585c4e").spots("6a6e5e", .2), M("4c5044", "60645a"), M("4c8c3c", "68b050", "38682c").spots("80c860", .15), M("3c9c44", "5cc45c")
    jade = M("60ffb0", "c0ffe0").glow()
    # He sits with crossed legs and floats
    p.part("body", (0, 16, 0), anim=("nod", 0, .2))
    p.box("body", (-7, -11, -5), (14, 11, 10), stone)
    p.box("body", (-5, -9, -5.6), (10, 1, 1), dark)
    p.box("body", (-2.5, -7, -6), (5, 5, 1), dark)
    p.box("body", (-1.5, -6, -6.6), (3, 3, 1), jade)
    p.box("body", (-10, 0, -8), (20, 4, 13), stone)
    p.box("body", (-10.6, .6, -8.6), (9, 3, 5), stone)
    p.box("body", (1.6, .6, -8.6), (9, 3, 5), stone)
    p.box("body", (-7, 4, -5), (14, 2, 9), dark)
    for n, (x, z, s) in enumerate(((-4, -2, 3), (3, 1, 4), (0, -4, 2))):
        p.part(f"rubble{n}", (x, 24, z), (.3 * n, .5 * n, .2), None, ("dangle", n * 2, 1))
        p.box(f"rubble{n}", (-s / 2, -s / 2, -s / 2), (s, s - 1, s), dark)
    p.part("head", (0, 4.6, -1), anim=("look", 0, .7))
    p.box("head", (-5, -11, -5), (10, 11, 9), stone)
    p.box("head", (-6, -13, -6), (12, 3, 11), dark)
    p.box("head", (-4, -15, -4), (8, 2, 7), stone)
    p.box("head", (-1.5, -13.4, -6.6), (3, 3, 1), jade)
    p.box("head", (-1.5, -8, -6.6), (3, 4, 2), stone)
    p.box("head", (-4, -3, -5.6), (8, 2, 1), dark)
    p.box("head", (-3, -2.6, -5.9), (6, 1, 1), M("a8ac98"))
    for s in (-1, 1):
        p.box("head", (s * 2.8 - 1.5, -8, -5.5), (3, 2, 1), dark)
        p.box("head", (s * 2.8 - 1, -7.6, -5.9), (2, 1, 1), jade)
        p.box("head", (s * 6 - 1, -8, -2), (2, 7, 3), stone)
    for s, side in SIDES:
        p.part("arm_" + side, (s * 9, 7, 0), (-.45, 0, -s * .2), None, ("arm", PI if s < 0 else 0, .6))
        p.box("arm_" + side, (-3, -3, -3), (6, 6, 6), stone)
        p.box("arm_" + side, (-2, 3, -2), (4, 7, 4), stone)
        p.box("arm_" + side, (-2.5, 5, -2.5), (5, 1, 5), jade)
        p.box("arm_" + side, (-2.5, 10, -2.5), (5, 4, 5), stone)
        # A whole jungle lives on his shoulders
        p.box("arm_" + side, (-3.4, -4.6, -3.4), (7, 2, 7), moss)
        p.part("palm_" + side, (s * .6, -4, 0), (0, 0, s * .22), "arm_" + side, ("twitch", s, .8))
        p.box("palm_" + side, (-.5, -8, -.5), (1, 8, 1), M("7c5c3c", "967450"))
        for n in range(4):
            p.part(f"frond_{side}{n}", (0, -8, 0), (-.35, n * PI / 2 + .4, 0), "palm_" + side, ("nod", n, 1.2))
            p.box(f"frond_{side}{n}", (-1, 0, -6), (2, 1, 6), leaf)
        for n, x in enumerate((-2.4, 1.6)):
            p.part(f"liana_{side}{n}", (x, -3, -3.4), (0, 0, 0), "arm_" + side, ("nod", n + s, 1.6))
            p.box(f"liana_{side}{n}", (-.5, 0, -.5), (1, 6 + n * 3, 1), moss)
    p.box("head", (-6.4, -13.6, 0), (7, 1, 5), moss)
    p.box("head", (4.4, -12, -4), (2, 6, 3), moss)


# ---- Bubble Marsh ----
def circle(r):
    """Runs (x, y, length) of a circle one pixel thick, the pixels are centred on whole numbers."""
    dots = {(x, y) for x in range(-r, r + 1) for y in range(-r, r + 1) if abs(math.hypot(x, y) - r) < .5}
    runs = []
    for y in range(-r, r + 1):
        x = -r
        while x <= r:
            n = 0
            while (x + n, y) in dots:
                n += 1
            if n:
                runs.append((x, y, n))
            x += n + 1
    return runs


def bubble(p, name, parent, at, r, mat, anim=None):
    """Three rings and a highlight, so one looks inside."""
    p.part(name, at, (0, 0, 0), parent, anim)
    for x, y, n in circle(r):
        p.box(name, (x - .5, y - .5, -.5), (n, 1, 1), mat)
        p.box(name, (-.5, y - .5, x - .5), (1, 1, n), mat)
        p.box(name, (x - .5, -.5, y - .5), (n, 1, 1), mat)
    k = r * .62
    p.box(name, (-k - 1, -k - 1, -k), (max(1, r // 3), 1, 1), M("ffffff").glow())
    p.box(name, (-k - 1, -k, -k), (1, max(1, r // 4), 1), M("ffffff").glow())


@pal
def bubblebard(p):
    skin, belly, cloth, film = M("4c9c8c", "68bca8", "347064").spots("80d4b8", .15), M("d8ecc0", "e8f8d4"), M("a03c78", "c05894", "742858"), M("a8e8ff", "e0f8ff").glow()
    biped(p, (9, 8, 7), skin, (3, 4, 4), skin, (3, 8, 3), skin, (10, 6, 8), skin, None, 0)
    p.box("body", (-3.5, -3, -4), (7, 6, 1), belly)
    p.box("body", (-5, -4.4, -4), (10, 2, 8), cloth.low("f0c050", 1))
    p.box("head", (-4, -2, -4.6), (8, 2, 1), belly)
    for s in (-1, 1):
        p.box("head", (s * 3 - 1.5, -9, -3), (3, 4, 3), skin)
        p.box("head", (s * 3 - 1, -8.2, -3.5), (2, 2, 1), M("ffe860", "fff4a0"))
        p.box("head", (s * 3 - .5, -7.8, -3.9), (1, 1, 1), M("1c1c24"))
    p.part("hat", (0, -6, 1.6), (-.25, 0, .2), "head", ("nod", 0, .8))
    p.box("hat", (-4, -2, -3), (8, 2, 6), cloth)
    p.box("hat", (-3, -4, -2), (6, 2, 4), cloth)
    p.part("feather", (3, -3, 0), (-.5, 0, .5), "hat", ("nod", 1, 2.4))
    p.box("feather", (-1, -8, -.5), (2, 8, 1), M("f0c050", "ffe080").high("ffffff", 2))
    for s, side in SIDES:
        p.box("leg_" + side, (-2, 3, -4), (4, 1, 4), skin)
        p.box("arm_" + side, (-2, -1.4, -2), (4, 3, 4), cloth)
    p.parts["arm_r"]["rot"], p.parts["arm_l"]["rot"] = (-1.0, .5, .1), (-1.25, -.5, -.1)
    # The lute
    p.part("lute", (.6, 16.6, -5.2), (0, 0, -.95), None, ("twitch", 0, .8))
    p.box("lute", (-3, -2, -1), (6, 7, 2), M("c88848", "e0a868", "945c28"))
    p.box("lute", (-1, 0, -1.4), (2, 2, 1), M("38200c"))
    p.box("lute", (-1, -11, -.5), (2, 9, 1), M("6c4020", "885a34"))
    p.box("lute", (-1.5, -13, -.4), (3, 3, 1), M("c88848", "e0a868"))
    p.box("lute", (-.5, -10, -1.2), (1, 13, 1), M("fff4d0"))
    # Notes that cannot get out
    for n, (x, y, s) in enumerate(((-10, 5, 3), (10, 0, 4), (-7, -8, 3))):
        bubble(p, f"bubble{n}", None, (x, y, -1), s, film, ("dangle", n * 2, 1.6))
        p.box(f"bubble{n}", (-1, 0, -.5), (1, 1, 1), M("ffe860").glow())
        p.box(f"bubble{n}", (0, -2, -.5), (1, 3, 1), M("ffe860").glow())


@pal
def popgoblin(p):
    skin, rag, gas = M("a8b84c", "c4d464", "788434"), M("6c4838", "845c4a", "4c3026"), M("d8f060", "f4ffb0").glow()
    biped(p, (5, 6, 4), rag, (2, 4, 2), skin, (2, 6, 2), skin, (6, 5, 6), skin, Eyes(1, 2, "ffb030", (1, 2), "a02c08", mouth="4c1c10"))
    ears(p, skin, 2.8, -3, 0, (2, 5, 1), 1.35)
    p.box("head", (-.5, -2.6, -4.6), (1, 1, 2), skin)
    p.box("head", (-3.5, -6, -3.5), (7, 2, 7), M("50525c", "6a6c78"))
    p.box("head", (-1.5, -8, -.5), (1, 2, 1), M("ff8830", "ffc060").glow())
    p.box("body", (-3, 1.4, -2.5), (6, 1, 5), M("d8a850"))
    # It stands in its bubble with a burning match
    bubble(p, "bubble", None, (0, 13, 0), 11, gas, ("pulse", 0, .5))
    p.part("match", (0, 5, 0), (1.0, 0, 0), "arm_r")
    p.box("match", (-.5, -1, -.5), (1, 6, 1), M("e0c89c", "f0dcb8"))
    p.box("match", (-1, 5, -1), (2, 2, 2), M("ff8830", "ffd070").glow())
    p.part("bag", (0, 4.6, 0), (.3, 0, 0), "arm_l", ("dangle", 0, 2))
    p.box("bag", (-1.5, 0, -1.5), (3, 4, 3), M("8c9c3c", "a8b84c"))
    p.box("bag", (-.5, 1, -2), (1, 1, 1), gas)


@pal
def snailcastle(p):
    flesh, stone, roof, flag = M("c8b078", "dcc894", "948050").spots("b49c64", .15), M("9ca0a8", "b4b8c0", "70747c").spots("84888f", .2), M("3c6ca8", "5488c8", "284c78"), M("e0484c", "f46c68")
    p.part("body", (0, 21, 0))
    p.box("body", (-5, -2, -10), (10, 5, 22), flesh.low("a89058", 1))
    p.part("tail", (0, 1.4, 11.4), (0, 0, 0), "body", ("sway", 0, .8))
    p.box("tail", (-3, -1.4, 0), (6, 3, 5), flesh)
    p.part("neck", (0, -1, -9), (.25, 0, 0), "body", ("nod", 0, .8))
    p.box("neck", (-3, -8, -3), (6, 10, 5), flesh)
    p.part("head", (0, -8, -1), (-.25, 0, 0), "neck", ("look", 0, 1))
    p.box("head", (-3.5, -4, -5), (7, 5, 7), flesh)
    p.box("head", (-2.5, -.6, -5.5), (5, 1, 1), M("6c5830"))
    for s, side in SIDES:
        p.part("stalk_" + side, (s * 2, -3.6, -3), (.25, 0, s * .3), "head", ("twitch", s, 2.4))
        p.box("stalk_" + side, (-.5, -6, -.5), (1, 6, 1), flesh)
        p.box("stalk_" + side, (-1.5, -8.6, -1.5), (3, 3, 3), M("fff4e0", "ffffff"))
        p.box("stalk_" + side, (-.5, -7.6, -2), (1, 2, 1), M("241c18"))
    # The castle: a keep that winds up like a shell, four towers and a gate
    p.part("keep", (0, -2, 3), (0, 0, 0), "body", ("twitch", 0, .3))
    p.box("keep", (-8, -9, -8), (16, 9, 16), stone)
    p.box("keep", (-6, -14, -6), (12, 5, 12), stone)
    p.box("keep", (-4, -18, -4), (8, 4, 8), stone)
    for x in (-8, -4, 1, 5):
        for z in (-8.4, 5.6):
            p.box("keep", (x, -11, z), (3, 2, 3), stone)
    p.box("keep", (-2.5, -6, -8.6), (5, 6, 1), M("5c3c20", "745030").stripes("38200c", 0, 2))
    p.box("keep", (-1, -12.6, -6.5), (2, 3, 1), M("ffd868").glow())
    p.box("keep", (-1, -17, -4.5), (2, 2, 1), M("ffd868").glow())
    for n, (x, z, h) in enumerate(((-8, -8, 15), (8, -8, 13), (-8, 8, 13), (8, 8, 17))):
        p.box("keep", (x - 2.5, -h, z - 2.5), (5, h, 5), stone)
        p.box("keep", (x - 3.5, -h - 1, z - 3.5), (7, 1, 7), stone)
        p.box("keep", (x - 2.5, -h - 4, z - 2.5), (5, 3, 5), roof)
        p.box("keep", (x - 1.5, -h - 6, z - 1.5), (3, 2, 3), roof)
        p.box("keep", (x - .5, -h + 3, z + (-3 if z < 0 else 2)), (1, 2, 1), M("ffd868").glow())
        p.part(f"flag{n}", (x, -h - 6, z), (0, .5, 0), "keep", ("sway", n * 1.7, 1.4))
        p.box(f"flag{n}", (-.5, -4, -.5), (1, 4, 1), M("d8b050"))
        p.box(f"flag{n}", (-.5, -4, .5), (1, 2, 4), flag)
    p.box("keep", (-3, -20, -3), (6, 2, 6), roof)
    p.box("keep", (-1.5, -23, -1.5), (3, 3, 3), roof)


@pal
def mirrornewt(p):
    film = M("b8d8f0", "f0f8ff", "8ca8d8").spots("f8c0e8", .16, 2).spots("a0f0dc", .16, 2).spots("ffffff", .1)
    shine = M("ffffff", "ffffff", "d8e8ff").glow()
    p.part("body", (0, 18.4, -2), anim=("wave", 0, .4))
    p.box("body", (-4, -3, -5), (8, 6, 10), film)
    p.box("body", (-3, -3.6, -4), (2, 1, 5), shine)
    p.part("head", (0, 17.6, -6.6), anim=("look", 0, 1))
    p.box("head", (-4.5, -3, -7), (9, 5, 7), film, Eyes(1, 5, "ffffff", (1, 2), "4c3c8c"))
    p.box("head", (-3, -3.5, -5), (3, 1, 2), shine)
    p.box("head", (-3.5, 1.2, -6.4), (7, 1, 6), M("e8f0ff", "ffffff"))
    for s, side in SIDES:
        for n in range(3):
            p.part(f"gill_{side}{n}", (s * 4, -2 + n * 1.4, -1.4), (0, s * .5, s * (-.6 + n * .45)), "head", ("twitch", n + s, 2.4))
            p.box(f"gill_{side}{n}", (-5 if s < 0 else 0, -.5, -.5), (5, 1, 1), M("f090c8", "ffb8e0").glow("ffb8e0"))
    last, pivot = None, (0, 18.4, 2.6)
    for n, (w, h, long) in enumerate(((6, 5, 6), (4, 5, 6), (2, 5, 6))):
        name = f"tail{n}"
        p.part(name, pivot, (0, .2 if n % 2 else -.2, 0), last, ("wave", .8 + n * .9, 1.4))
        p.box(name, (-w / 2, -h / 2, 0), (w, h, long), film)
        p.box(name, (-.5, -h / 2 - 2, 0), (1, 2, long), M("a0f0dc", "d0fff0").spots("f8c0e8", .3))
        last, pivot = name, (0, 0, long - .5)
    for name, x, z, phase in (("leg_fr", -4, -5, PI), ("leg_fl", 4, -5, 0), ("leg_br", -3.6, 2, 0), ("leg_bl", 3.6, 2, PI)):
        s = -1 if x < 0 else 1
        p.part(name, (x, 20, z), (0, 0, -s * .5), None, ("leg", phase, .8))
        p.box(name, (-1, -1, -1), (2, 5, 2), film)
        p.box(name, (-1.5, 3.4, -2), (3, 1, 3), film)
    for n, (x, y, z, s) in enumerate(((6, 11, 0, 4), (-7, 9, 4, 5), (3, 7, 7, 3))):
        p.part(f"soap{n}", (x, y, z), (0, 0, 0), None, ("dangle", n * 2, 1.6))
        p.box(f"soap{n}", (-s / 2, -s / 2, -s / 2), (s, s, s), film)
        p.box(f"soap{n}", (-s / 2 + .5, -s / 2 - .4, -s / 2 - .4), (1, 1, 1), shine)


@pal
def worldinabottle(p):
    p.hover = 3
    film, grass, rock, water = M("b8e8ff", "f0fbff", "88b8e8").glow("f0fbff"), M("6cac4c", "8cd064", "4c8038").spots("a4e07c", .15), M("7c6c5c", "94826e", "5a4e42"), M("4ca8e0", "80d0ff")
    bubble(p, "body", None, (0, 9, 0), 14, film, ("pulse", 0, .4))
    # Its own land floats inside
    p.part("land", (0, 5, 0), (0, 0, 0), "body", ("spin_y", 0, .12))
    p.box("land", (-9, -1, -8), (18, 2, 16), grass)
    p.box("land", (-7, 1, -6), (14, 2, 12), rock)
    p.box("land", (-4, 3, -4), (8, 2, 7), rock)
    p.box("land", (-2, 5, -2), (4, 2, 3), rock)
    p.box("land", (2, -1.4, -7), (6, 1, 5), water)
    p.box("land", (7, -1, -5), (2, 6, 2), water)
    for x, z, w, h in ((-6, 3, 6, 5), (-5, 4, 4, 8), (0, 5, 4, 4)):
        p.box("land", (x, -1 - h, z), (w, h, w - 2), M("8c94a4", "f4f8ff", "646c7c").high("f4f8ff", 2, 1))
    for x, z in ((-7, -5), (-4, -7), (5, 3), (7, 1)):
        p.box("land", (x - .5, -3, z - .5), (1, 2, 1), M("6c4c30"))
        p.box("land", (x - 1.5, -6, z - 1.5), (3, 3, 3), M("3c8c4c", "58b464"))
    p.box("land", (-1, -4, -4), (3, 3, 3), M("e8dcc0"))
    p.box("land", (-1.5, -5, -4.5), (4, 1, 4), M("c8503c", "e06c54"))
    p.box("land", (0, -2.4, -4.4), (1, 1, 1), M("ffe070").glow())
    # And a dragon no longer than an arm lies over it
    scale, wing = M("d04858", "ec6c74", "942c40"), M("f0a050", "ffc478", "b87030")
    p.part("dragon", (0, -4.5, 0), (0, .5, 0), "body", ("dangle", 1, 1))
    p.box("dragon", (-2, -2, -4), (4, 4, 8), scale)
    p.box("dragon", (-1, 1.4, -4), (2, 1, 8), M("f4d8a0"))
    p.part("dneck", (0, -1, -3.6), (-.6, 0, 0), "dragon", ("nod", 0, 1))
    p.box("dneck", (-1, -1.4, -4), (2, 3, 5), scale)
    p.part("head", (0, -.4, -3.8), (.6, 0, 0), "dneck", ("look", 0, 1))
    p.box("head", (-2, -2, -4), (4, 4, 4), scale, Eyes(1, 0, "ffffa0", (1, 1), "ffffa0"))
    p.box("head", (-1.5, -.4, -6), (3, 2, 2), scale)
    for s, side in SIDES:
        p.box("head", (s * 1.4 - .5, -4, -1), (1, 2, 1), M("f4e8d0"))
        p.part("wing_" + side, (s * 1.8, -1.6, -1), (0, 0, s * -.35), "dragon", ("flap", 0 if s < 0 else PI, .9))
        p.box("wing_" + side, (-6 if s < 0 else 0, -.5, -2), (6, 1, 5), wing.front("942c40", 1))
        p.box("dragon", (s * 2 - .5, 1, -3), (1, 3, 1), scale)
        p.box("dragon", (s * 2 - .5, 1, 2), (1, 3, 1), scale)
    p.part("dtail", (0, 0, 3.6), (.3, .5, 0), "dragon", ("sway", 0, 1.4))
    p.box("dtail", (-1, -1, 0), (2, 2, 5), scale)
    p.part("dtail2", (0, 0, 4.6), (.1, .6, 0), "dtail", ("sway", 1, 1.4))
    p.box("dtail2", (-.5, -.5, 0), (1, 1, 5), scale)
    p.box("dtail2", (-1.5, -.5, 4), (3, 1, 2), wing)
