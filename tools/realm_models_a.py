"""Models of Kiln Barrens, Mirage Sea, Kite Highlands and Rootlight Caverns. Imported by realm_models.py."""
import math

from pal_kit import Eyes
from pal_models import M, PI, biped, ears, pal, quad, tail
from realm_models import sides


# ---- Kiln Barrens ----
@pal
def urnborn(p):
    clay, paint, dark = M("b8643c", "d07c50", "8c4628"), M("2c2438", "3c3450"), M("181018", "241820")
    white, eye = M("f0dcb4", "fff0d0"), M("ffc040", "fff0a0").glow()
    p.part("body", (0, 24, 0), anim=("sway", 0, .4))
    p.box("body", (-3, -1, -3), (6, 1, 6), clay)
    p.box("body", (-4, -3, -4), (8, 2, 8), clay)
    p.box("body", (-5.5, -11, -5.5), (11, 8, 11), clay.stripes("f0dcb4", 1, 8, 1, 2).stripes("2c2438", 1, 8, 1, 1).stripes("2c2438", 1, 8, 1, 6))
    p.box("body", (-4, -13, -4), (8, 2, 8), clay)
    p.box("body", (-3, -15, -3), (6, 2, 6), paint)
    p.box("body", (-4.5, -17, -4.5), (9, 2, 9), clay.high("f0dcb4", 1))
    p.box("body", (-3.5, -17.2, -3.5), (7, 1, 7), dark)
    # A painted runner on its belly
    for x, y, w, h in ((-1, -9, 2, 2), (-2, -7, 4, 1), (0, -6, 2, 1), (-3, -5, 2, 1), (1, -5, 2, 1)):
        p.box("body", (x, y, -6), (w, h, 1), paint)
    # What lives in it looks over the rim
    p.part("head", (0, -16.6, 0), (0, 0, 0), "body", ("look", 0, 1))
    p.box("head", (-2.5, -3, -2.5), (5, 4, 5), dark)
    for x in (-2, 1):
        p.box("head", (x, -2, -2.8), (1, 2, 1), eye)
    for s, side in sides():
        p.part("arm_" + side, (s * 3.6, -16.4, -1.5), (-.3, 0, s * .6), "body", ("arm", PI if s < 0 else 0, .8))
        p.box("arm_" + side, (-1, -7, -1), (2, 7, 2), dark)
        p.part("fore_" + side, (0, -6.4, 0), (-.5, 0, s * 1.8), "arm_" + side, ("nod", s, 1.5))
        p.box("fore_" + side, (-1, -7, -1), (2, 7, 2), dark)
        for n in range(3):
            p.box("fore_" + side, (-1.6 + n * 1.2, -9 - n % 2, -.5), (1, 3, 1), white)
        p.part("handle_" + side, (s * 5, -12, 0), (0, 0, 0), "body")
        p.box("handle_" + side, (0 if s > 0 else -2, 0, -1), (2, 1, 2), clay)
        p.box("handle_" + side, (1 if s > 0 else -2, 1, -1), (1, 4, 2), clay)


@pal
def bellowsaur(p):
    skin, dark, wood = M("a84a30", "c4623c", "7c3420").spots("e08840", .1), M("5c2c20", "744030"), M("8c6038", "ac7c4c", "684628")
    leather, glow = M("c49060", "dcac7c", "94683c"), M("ffa030", "ffe080").glow()
    # The trunk is a bellows: boards with folded leather between them
    p.part("body", (0, 15, 0), anim=("nod", 0, .4))
    p.box("body", (-4, -4, -7), (8, 8, 2), wood)
    p.box("body", (-4, -4, 6), (8, 8, 2), wood)
    for n in range(5):
        w = 7 if n % 2 else 9
        p.part(f"fold{n}", (0, 0, -4 + n * 2.2), (0, 0, 0), "body", ("pulse", n * .5, 1.6))
        p.box(f"fold{n}", (-w / 2, -w / 2 + .5, -1), (w, w - 1, 2), leather if n % 2 else M("7c5030", "94683c"))
    for y in (-3.4, 2.4):
        for x in (-3.4, 2.4):
            p.box("body", (x, y, -7.4), (1, 1, 1), M("d8b050", "f4d880"))
    for name, sx, z, phase in (("leg_br", -1, 6, 0), ("leg_bl", 1, 6, PI), ("leg_fr", -1, -5.5, PI), ("leg_fl", 1, -5.5, 0)):
        p.part(name, (sx * 4.2, 17, z), (0, 0, -sx * .15), None, ("leg", phase, 1))
        p.box(name, (-1.5, 0, -1.5), (3, 6, 3), skin)
        p.box(name, (-1.5, 6, -2.5), (3, 1, 4), dark)
    p.part("neck", (0, 13, -6.6), (.5, 0, 0), None, ("nod", 1, .6))
    p.box("neck", (-2, -6, -2), (4, 8, 4), skin)
    p.part("head", (0, -5.4, 0), (-.5, 0, 0), "neck", ("look", 0, 1))
    p.box("head", (-3, -4, -4), (6, 5, 6), skin, Eyes(1, 4, "ffd860", (1, 1), "301008"))
    # Its snout is the nozzle
    p.box("head", (-2, -2, -7), (4, 3, 3), M("6c6a70", "8c8a90"))
    p.box("head", (-1.5, -1.6, -9), (3, 2, 2), M("6c6a70", "8c8a90"))
    p.box("head", (-1, -1.2, -9.3), (2, 1, 1), glow)
    for n in range(3):
        p.box("head", (-.5, -6 + n * .6, -2 + n * 2), (1, 2, 1), dark)
    p.part("handle", (0, -4, 7), (.5, 0, 0), "body", ("nod", 0, 3))
    p.box("handle", (-1, -7, -.5), (2, 7, 1), wood)
    p.box("handle", (-3, -8, -.5), (6, 1, 1), wood)
    tail(p, skin, 15, 7.6, (3, 3, 6), -.2, None, (((2, 2, 6), -.2, skin), ((3, 2, 3), .1, glow)))


@pal
def glazeguard(p):
    terra, wet = M("a8583c", "c07050", "84402c"), M("58b8a8", "a0ecd8", "388878").high("d8fff4", 1)
    glaze, dark = M("3c9890", "78d4c4", "28706c"), M("5c3024", "744030")
    biped(p, (9, 9, 6), glaze, (4, 7, 4), terra, (3, 8, 3), terra, (6, 7, 6), terra, Eyes(3, 2, "f4e8d0", (1, 1), "2c1810", mouth="5c3024"))
    # Scale armour, the glaze still runs down from it
    for y in (-3, -1, 1):
        for x in (-4, -1.5, 1):
            p.box("body", (x + (y + 3) % 4 * .25, y, -3.6), (2, 1, 1), M("a0ecd8", "d8fff4"))
    p.box("body", (-5, 3, -3.5), (10, 2, 7), dark)
    for n, (x, z, h) in enumerate(((-4, -3.5, 5), (-1, -3.8, 3), (2.5, -3.5, 6), (-3, 2.8, 4), (2, 2.8, 5))):
        p.part(f"drip{n}", (x, 9.8, z), anim=("twitch", n, .5))
        p.box(f"drip{n}", (0, 0, 0), (2, h, 1), wet)
        p.box(f"drip{n}", (0, h, 0), (1, 1, 1), wet)
    # Hair in a knot, beard, collar
    p.box("head", (-3.5, -8, -3.5), (7, 2, 7), dark)
    p.box("head", (0, -11, -1.5), (3, 3, 3), dark)
    p.box("head", (-1, -1.6, -3.6), (2, 3, 1), dark)
    p.box("body", (-4, -5.4, -3), (8, 2, 6), wet)
    for s, side in sides():
        p.box("arm_" + side, (-2.5, -2.4, -2.5), (5, 4, 5), wet)
        p.box("leg_" + side, (-2.5, -.5, -2.5), (5, 2, 5), glaze)
    p.part("shield", (-1.6, 6, -2), (.5, 0, 0), "arm_l")
    p.box("shield", (-3, -6, -2), (7, 11, 1), wet)
    p.box("shield", (-1, -3, -2.6), (3, 4, 1), M("e8b850", "ffe090"))
    p.part("spear", (0, 6.4, 0), (1.5, 0, 0), "arm_r")
    p.box("spear", (-.5, -8, -.5), (1, 20, 1), M("6c5038", "8c6c4c"))
    p.box("spear", (-1, 12, -1), (2, 4, 2), terra)


@pal
def cindercherub(p):
    p.hover = 9
    ash, ember, iron = M("7c7478", "9c9498", "5c5458").spots("ff9040", .1).glow("ff9040"), M("ff8830", "ffd070").glow(), M("3c383c", "565054", "28262a")
    p.part("body", (0, 17, 0), (.1, 0, 0), None, ("nod", 0, .6))
    p.box("body", (-3, -3, -2.5), (6, 6, 5), ash)
    p.box("body", (-3.5, 2, -3), (7, 3, 6), M("e0d0b8", "f4e8d4"))
    p.box("body", (-1, -1, -2.8), (2, 2, 1), ember)
    p.part("head", (0, 14.2, 0), anim=("look", 0, 1))
    p.box("head", (-4, -7, -4), (8, 7, 7), ash, Eyes(3, 3, "ffe080", (1, 2), "802808", mouth="3c2c2c"))
    for n, (x, z, h) in enumerate(((-3, -3, 2), (-1, -1, 3), (1.4, -2.6, 2), (0, 1, 2), (-2.6, .6, 2), (2.4, 0, 1))):
        p.part(f"curl{n}", (x, -6.6, z), (0, 0, 0), "head", ("pulse", n, 1.5))
        p.box(f"curl{n}", (-1, -h, -1), (2, h, 2), ember if n % 2 else M("4c4448", "645c60"))
    # Oven doors for wings
    for s, side in sides():
        p.part("wing_" + side, (s * 2, 14.5, 2.6), (0, -s * .4, s * -.25), None, ("flap", 0 if s < 0 else PI, 1))
        p.box("wing_" + side, (-9 if s < 0 else 0, -5, 0), (9, 9, 1), iron)
        p.box("wing_" + side, (-7 if s < 0 else 2, -3, -.4), (5, 2, 2), ember)
        p.box("wing_" + side, (-7 if s < 0 else 2, 0, -.4), (5, 2, 2), ember)
        p.box("wing_" + side, (-9 if s < 0 else 7.4, -1, -1), (2, 3, 1), M("b08840", "d8b060"))
        p.box("wing_" + side, (-1.5 if s < 0 else .5, -6, -.5), (1, 11, 2), M("5c565c", "787078"))
        p.part("arm_" + side, (s * 3.4, 15.4, -.5), (-.9, 0, -s * .4), None, ("arm", PI if s < 0 else 0, .7))
        p.box("arm_" + side, (-1, -1, -1), (2, 5, 2), ash)
        p.part("leg_" + side, (s * 1.6, 21, 0), (.4, 0, -s * .1), None, ("nod", s, 1.5))
        p.box("leg_" + side, (-1, 0, -1), (2, 4, 2), ash)
    p.part("poker", (0, 4, 0), (1.3, 0, 0), "arm_r")
    p.box("poker", (-.5, -3, -.5), (1, 9, 1), iron)
    p.box("poker", (-.5, 6, -.5), (1, 2, 1), ember)


@pal
def motherkiln(p):
    brick, dark, clay = M("9c5438", "b46c4c", "743c28").stripes("6c3824", 1, 4, 1).spots("bc7450", .1, 2), M("3c2820", "50382c"), M("c87c54", "e09870", "a05c38")
    fire, core = M("ff8020", "ffc060").glow(), M("ffe890", "ffffff").glow()
    for name, x, z, phase in (("leg_br", -5, 5, 0), ("leg_bl", 5, 5, PI), ("leg_fr", -5, -5, PI), ("leg_fl", 5, -5, 0)):
        p.part(name, (x, 18, z), anim=("leg", phase, .6))
        p.box(name, (-2, 0, -2), (4, 4, 4), clay)
        p.box(name, (-2.5, 4, -3), (5, 2, 5), dark)
    p.part("body", (0, 19, 0), anim=("sway", 0, .2))
    p.box("body", (-9, -9, -9), (18, 9, 18), brick)
    p.box("body", (-8, -13, -8), (16, 4, 16), brick)
    p.box("body", (-6, -16, -6), (12, 3, 12), brick)
    p.box("body", (-3, -21, -2), (6, 5, 6), dark)
    p.box("body", (-4, -23, -3), (8, 2, 8), clay)
    for n in range(2):
        p.part(f"smoke{n}", (0, -24 - n * 3, 1), (0, .4 * n, 0), "body", ("pulse", n * 2, 3))
        p.box(f"smoke{n}", (-2 + n * .5, -2, -2 + n * .5), (4 - n, 3 - n, 4 - n), fire if n == 0 else core)
    # A wide mouth with fire in it, and a face above
    p.box("body", (-6, -8, -9.6), (12, 1, 1), dark)
    p.box("body", (-6, -7, -9.4), (12, 6, 1), fire)
    p.box("body", (-4, -4, -9.8), (8, 3, 1), core)
    for x in (-6, -2.5, .5, 4):
        p.box("body", (x, -7, -10), (2, 2, 1), dark)
    p.part("head", (0, -13, -8), (0, 0, 0), "body", ("nod", 0, .4))
    p.box("head", (-6, -2, -1.4), (3, 3, 1), dark)
    p.box("head", (3, -2, -1.4), (3, 3, 1), dark)
    p.box("head", (-5, -1, -1.8), (2, 2, 1), core)
    p.box("head", (3, -1, -1.8), (2, 2, 1), core)
    p.box("head", (-7, -4, -1.8), (5, 1, 2), clay)
    p.box("head", (2, -4, -1.8), (5, 1, 2), clay)
    for s, side in sides():
        p.part("arm_" + side, (s * 9, 9, -3), (-.5, 0, -s * .5), None, ("arm", PI if s < 0 else 0, .6))
        p.box("arm_" + side, (-2, -2, -2), (4, 10, 4), clay)
        p.box("arm_" + side, (-2.5, 7, -2.5), (5, 4, 5), M("e09870", "f0b088"))
        # A new child of clay, still soft
        p.part("child_" + side, (s * 5, -16, 2), (0, -s * .4, 0), "body", ("nod", s, 2))
        p.box("child_" + side, (-1.5, -4, -1.5), (3, 4, 3), clay)
        p.box("child_" + side, (-2, -8, -2), (4, 4, 4), clay, Eyes(1, 1, "3c2018", (1, 1), "3c2018"))
    # A child that is being baked
    p.part("bun", (0, -4, -10), (0, 0, 0), "body", ("pulse", 1, 1))
    p.box("bun", (-1.5, -1, -2), (3, 3, 3), clay, Eyes(1, 1, "3c2018", (1, 1), "3c2018"))


# ---- Mirage Sea ----
@pal
def duneleviathan(p):
    sand, belly, dark = M("d8b070", "ecc88c", "b08c54").stripes("c49c5c", 2, 5, 1), M("f4e4c0", "fff4dc", "d8c49c").stripes("c8ac7c", 0, 3, 1), M("8c6c40", "a88454")
    p.part("body", (0, 15, 0), (-.12, 0, 0), None, ("nod", 0, .7))
    p.box("body", (-7, -6, -12), (14, 9, 16), sand)
    p.box("body", (-6, 3, -11), (12, 4, 14), belly)
    p.box("body", (-5, -8, -8), (10, 2, 11), sand)
    p.part("head", (0, 0, -11), (0, 0, 0), "body", ("look", 0, .4))
    p.box("head", (-6, -4, -6), (12, 6, 7), sand, Eyes(3, 10, "fff0c0", (1, 1), "3c2410", side=True))
    p.part("jaw", (0, 2, 0), (.18, 0, 0), "head", ("nod", 0, 1))
    p.box("jaw", (-5.5, 0, -6), (11, 4, 8), belly)
    p.box("head", (-5, 2, -5.4), (10, 1, 5), M("fff8e4").stripes("a88454", 0, 2, 1))
    # Grass and a dead bush grow on its back
    p.part("bush", (2, -8, -3), (0, .4, 0), "body", ("twitch", 0, 1.5))
    for x, r in ((-1, -.4), (0, 0), (1, .4)):
        p.box("bush", (x - .5 + r, -4, x), (1, 4, 1), M("7c5c34", "94703c"))
    p.box("bush", (-2, -5, -.5), (4, 1, 1), M("7c5c34", "94703c"))
    for s, side in sides():
        p.part("fin_" + side, (s * 6.6, 3, -6), (0, s * -.5, s * .5), "body", ("flap", 0 if s < 0 else PI, .35))
        p.box("fin_" + side, (-9 if s < 0 else 0, -1, -2.5), (9, 2, 6), sand)
        p.box("fin_" + side, (-12 if s < 0 else 8.6, -.5, -1), (3, 1, 4), dark)
    p.part("tail", (0, 13.6, 3.4), (.22, 0, 0), None, ("sway", 0, .8))
    p.box("tail", (-5, -4, 0), (10, 8, 7), sand)
    p.part("tail2", (0, -.6, 6.6), (.25, 0, 0), "tail", ("sway", 1, .8))
    p.box("tail2", (-3, -2.5, 0), (6, 5, 6), sand)
    for s, side in sides():
        p.part("fluke_" + side, (s * 1.4, -1, 5), (.3, s * .5, s * -.3), "tail2", ("flap", s, .3))
        p.box("fluke_" + side, (-8 if s < 0 else 0, -1, -1), (8, 2, 5), dark)
    # Sand that runs off it like water
    for n, (x, z) in enumerate(((-6, -4), (5, 0), (-3, 2))):
        p.part(f"run{n}", (x, 2, z), (0, 0, 0), "body", ("pulse", n * 2, 2))
        p.box(f"run{n}", (0, 0, 0), (1, 6, 1), M("ecc88c", "fff0c8"))


@pal
def fatamorgana(p):
    p.hover = 3
    veil, pale, gold = M("e89c84", "ffc4a8", "b86c78").stripes("fcd8b8", 1, 4), M("fff0dc", "ffffff", "e8ccb4"), M("f0c050", "ffe898").glow()
    skin, haze = M("c88c6c", "dca484"), M("a8e0e4", "dcf8f8", "78b8c4")

    def lady(prefix, at, scale, mats, parent=None, anim=None):
        """She and her copies are the same, only paler and smaller."""
        v, f, s_ = mats
        p.part(prefix, at, (0, 0, 0), parent, anim, scale)
        p.box(prefix, (-2, -10, -1.5), (4, 5, 3), v)
        p.box(prefix, (-1.5, -5, -1), (3, 2, 2), f)
        p.box(prefix, (-3, -3, -2.5), (6, 5, 5), v)
        p.box(prefix, (-4, 2, -3), (8, 4, 6), v)
        return prefix

    lady("body", (0, 17.4, 0), 1, (veil, gold, skin), None, ("sway", 0, .8))
    p.box("body", (-5, 5.4, -4), (10, 1, 8), M("fcd8b8", "fff0dc"))
    p.part("head", (0, -10, 0), (0, 0, 0), "body", ("look", 0, 1))
    p.box("head", (-2.5, -5.6, -2.5), (5, 5, 5), skin, Eyes(1, 1, "a0f4f4", (1, 1), "305868"))
    p.box("head", (-3, -2.6, -3), (6, 3, 1), veil)
    p.box("head", (-3, -6.6, -3), (6, 2, 6), veil)
    p.box("head", (-3, -5, 1.6), (6, 8, 2), veil)
    p.box("head", (-1, -8, -3.2), (2, 3, 1), gold)
    for s, side in sides():
        p.part("arm_" + side, (s * 2.4, -9, 0), (-.5, 0, -s * 1.1), "body", ("arm", PI if s < 0 else 0, .7))
        p.box("arm_" + side, (-1, 0, -1), (2, 7, 2), skin)
        p.box("arm_" + side, (-1.5, 5, -1.5), (3, 1, 3), gold)
        p.part("sleeve_" + side, (0, 5, 0), (.6, 0, s * .8), "arm_" + side, ("nod", s, 2.4))
        p.box("sleeve_" + side, (-.5, 0, -2), (1, 9, 4), veil)
    # Three false ones around her, made of hot air
    p.part("ring", (0, 17, 1), (0, 0, 0), None, ("spin_y", 0, .6))
    for n in range(3):
        a = n * 2 * PI / 3
        lady(f"copy{n}", (10 * math.sin(a), 1, 10 * math.cos(a)), .62, (haze, pale, haze), "ring", ("nod", n * 2, 1.5))
        p.box(f"copy{n}", (-2, -15, -2), (4, 5, 4), haze, Eyes(2, 1, "ffffff", (1, 1), "ffffff"))


@pal
def glasscorpion(p):
    glass, edge, ember = M("c8ece4", "f0fffa", "94c8c4").spots("ffffff", .16), M("88c0c0", "c0ece8", "5c9498"), M("ff7c28", "ffd878").glow()
    p.part("body", (0, 18.5, 0), anim=("nod", 0, .3))
    for n, (z, w, h) in enumerate(((-6, 7, 4), (-2.6, 9, 5), (1.4, 8, 5), (5, 6, 4))):
        p.box("body", (-w / 2, -h / 2, z), (w, h, 4 if n else 5), glass)
        p.box("body", (-w / 2 - .4, -h / 2 - .4, z + 3), (w + 1, 1, 1), edge)
    # The glow runs along its spine
    p.box("body", (-.5, -3.4, -4), (1, 1, 12), ember)
    p.box("body", (-2.5, -2, -6.4), (5, 3, 1), edge, Eyes(1, 1, "ff9030", (1, 1), "ff9030"))
    for s, side in sides():
        for n in range(3):
            p.part(f"leg_{side}{n}", (s * 4, 18.5, -2 + n * 3), (0, s * (.4 - n * .4), s * .5), None, ("scuttle", n * 2 + (0 if s < 0 else PI), 1))
            p.box(f"leg_{side}{n}", (-7 if s < 0 else 0, -1, -.5), (7, 1, 1), edge)
            p.box(f"leg_{side}{n}", (-7 if s < 0 else 6, 0, -.5), (1, 4, 1), edge)
        p.part("claw_" + side, (s * 3, 18, -5), (0, s * -.5, 0), None, ("sway", s, 1))
        p.box("claw_" + side, (-1, -1, -5), (2, 2, 6), edge)
        p.part("grip_" + side, (0, 0, -5), (0, s * .9, 0), "claw_" + side, ("twitch", s, 1))
        p.box("grip_" + side, (-2.5, -2, -4), (5, 4, 4), glass)
        p.box("grip_" + side, (-2.5, -1.4, -9), (2, 3, 5), glass)
        p.box("grip_" + side, (1.5, -1, -7.6), (1, 2, 4), edge)
    last, at = "tail", (0, 17.4, 8)
    p.part("tail", at, (.7, 0, 0), None, ("nod", 0, .6))
    p.box("tail", (-2, -2, 0), (4, 4, 5), glass)
    for n, (w, bend) in enumerate(((4, .55), (3, .6), (3, .6), (3, .5))):
        name = f"tail{n + 2}"
        p.part(name, (0, 0, 4.6), (bend, 0, 0), last, ("nod", n * .5, .4))
        p.box(name, (-w / 2, -w / 2, 0), (w, w, 5), glass if n % 2 else edge)
        last = name
    p.part("sting", (0, 0, 4.6), (.35, 0, 0), last)
    p.box("sting", (-2.5, -2.5, 0), (5, 5, 5), glass)
    p.box("sting", (-1.5, -3, 1), (3, 3, 3), ember)
    p.box("sting", (-.5, -.5, 5), (1, 1, 4), ember)


@pal
def sailjinn(p):
    p.hover = 5
    skin, sail, rope = M("4c84c8", "78acec", "34609c"), M("f4e8cc", "fff8e4", "d4c4a0").stripes("d85c44", 1, 6, 2), M("a07c4c", "c49c64")
    gold, bolt = M("e8b040", "ffdc80"), M("ffe860", "ffffc8").glow()
    p.part("body", (0, 12, 0), anim=("nod", 0, .5))
    p.box("body", (-4.5, -4, -2.5), (9, 6, 5), skin)
    p.box("body", (-3.5, 2, -2), (7, 2, 4), M("8c3040", "b04858"))
    p.box("body", (-4.8, -4.4, -2.8), (2, 5, 6), M("8c3040", "b04858"))
    p.box("body", (2.8, -4.4, -2.8), (2, 5, 6), M("8c3040", "b04858"))
    p.part("head", (0, 7.6, 0), anim=("look", 0, 1))
    p.box("head", (-3, -6, -3), (6, 6, 6), skin, Eyes(2, 2, "ffe860", (1, 1), "ffffff", mouth="28407c"))
    p.box("head", (-3.6, -8, -3.6), (7, 3, 7), M("fff4e0", "ffffff").stripes("d85c44", 0, 3, 1))
    p.box("head", (-1, -10, -2), (2, 3, 2), M("fff4e0", "ffffff"))
    p.box("head", (-1, -7.6, -4.2), (2, 2, 1), bolt)
    p.box("head", (-1, .2, -3.2), (2, 3, 1), M("202c54", "303c6c"))
    for s, side in sides():
        p.part("arm_" + side, (s * 5.8, 9, 0), (-.9, 0, s * .5 if s < 0 else s * .2), None, ("arm", PI if s < 0 else 0, .8))
        p.box("arm_" + side, (-1.5, -1.5, -1.5), (3, 9, 3), skin)
        p.box("arm_" + side, (-2, 4, -2), (4, 2, 4), gold)
    # Below the belt a sail in the wind, down to the neck of its bottle
    p.part("mast", (0, 16, 0), (.12, 0, 0), None, ("sway", 0, .7))
    p.box("mast", (-7, -.6, -.6), (14, 1, 1), rope)
    p.part("sail", (0, 0, 0), (.25, 0, 0), "mast", ("nod", 0, 2))
    p.box("sail", (-6, 0, 0), (12, 4, 1), sail)
    p.part("sail2", (0, 4, 0), (.35, 0, 0), "sail", ("nod", 1, 1.6))
    p.box("sail2", (-4.5, 0, 0), (9, 4, 1), sail)
    p.part("sail3", (0, 4, 0), (-.5, 0, 0), "sail2", ("nod", 2, 1.4))
    p.box("sail3", (-2.5, 0, 0), (5, 4, 1), sail)
    p.part("bottle", (0, 5.4, 0), (-.2, 0, 0), "sail3", ("nod", 1, .6))
    p.box("bottle", (-1, -2, -1), (2, 3, 2), gold)
    p.box("bottle", (-2.5, 1, -2.5), (5, 4, 5), M("50b8a8", "88e4d0", "348478"))
    for n, x in enumerate((-8, 8)):
        p.part(f"spark{n}", (x, 13, 2), (0, 0, .6), None, ("pulse", n * 2, 3))
        p.box(f"spark{n}", (-.5, -2, -.5), (1, 4, 1), bolt)
        p.box(f"spark{n}", (-1.5, -.5, -.5), (3, 1, 1), bolt)


@pal
def sphinxling(p):
    fur, blue, gold = M("e0b468", "f4d08c", "bc9048"), M("2c60a8", "4c88d0", "1c4478").stripes("f0c860", 1, 3, 1), M("f0c050", "ffe48c")
    china, eye = M("fbf8f4", "ffffff", "dcd8e0"), M("60e8e0", "d0ffff").glow()
    # It lies and thinks, only its head and its paws move
    p.part("body", (0, 17, 1), anim=("nod", 0, .3))
    p.box("body", (-5, -4, -8), (10, 9, 17), fur)
    p.box("body", (-5.5, -5, -9), (11, 9, 6), fur)
    p.box("body", (-3, -4.6, -3), (6, 1, 10), blue)
    for s, side in sides():
        p.part("leg_f" + side, (s * 3.6, 20, -8), anim=("leg", 0 if s < 0 else PI, .5))
        p.box("leg_f" + side, (-1.5, 0, -6), (3, 4, 8), fur)
        p.box("leg_f" + side, (-2, 1, -8), (4, 3, 3), M("f4d08c", "ffe4ac"))
        p.box("leg_f" + side, (-2, 0, -4), (4, 1, 2), gold)
        p.part("leg_b" + side, (s * 5, 18, 7), anim=("leg", PI if s < 0 else 0, .5))
        p.box("leg_b" + side, (-1.5, -2, -4), (3, 7, 6), fur)
        p.box("leg_b" + side, (-1.5, 4, -7), (3, 2, 4), M("f4d08c", "ffe4ac"))
        # Wings folded like a fan
        for n in range(3):
            p.part(f"wing_{side}{n}", (s * 5, 14, -3), (.4 + n * .4, s * .25, s * .2), None, ("twitch", s + n * .3, .8))
            p.box(f"wing_{side}{n}", (-.5, -11 + n * 2, -1), (1, 11 - n * 2, 3), (blue, gold, china)[n])
    p.part("head", (0, 13, -7), anim=("look", 0, 1.2))
    p.box("head", (-4, -9, -4), (8, 9, 7), fur)
    p.box("head", (-3.5, -8, -5), (7, 8, 2), china)
    for x in (-3, 1):
        p.box("head", (x, -5.4, -5.3), (2, 1, 1), eye)
        p.box("head", (x, -6.6, -5.3), (2, 1, 1), M("2c4478"))
    p.box("head", (-1, -2.4, -5.3), (2, 1, 1), M("d85c5c"))
    # A crack that shows what is behind the face
    for x, y in ((2.4, -8), (1.8, -7), (2.5, -4), (1.8, -3)):
        p.box("head", (x, y, -5.25), (1, 1, 1), eye)
    p.box("head", (-6, -10, -3), (12, 3, 6), blue)
    p.box("head", (-6.4, -8, -2.6), (3, 12, 4), blue)
    p.box("head", (3.4, -8, -2.6), (3, 12, 4), blue)
    p.box("head", (-1, -12, -4), (2, 4, 1), gold)
    # Five signs of the elements around it
    p.part("ring", (0, 3, -5), (0, 0, 0), None, ("spin_y", 0, .8))
    for n, c in enumerate(("ff8038", "68d850", "c89858", "ffe850", "58b0ff")):
        a = n * 2 * PI / 5
        p.part(f"sign{n}", (7 * math.sin(a), 0, 7 * math.cos(a)), (0, 0, .78), "ring", ("nod", n, 2))
        p.box(f"sign{n}", (-1, -1, -1), (2, 2, 2), M(c, "ffffff").glow())
    tail(p, fur, 17, 9.4, (2, 2, 7), .4, None, (((2, 2, 5), .5, fur), ((3, 3, 4), .3, blue)))


# ---- Kite Highlands ----
@pal
def tetherghast(p):
    p.hover = 0
    cloth, dark, cord = M("e4e8f4", "ffffff", "b8c0d8").low("9ca8c8", 1), M("30344c"), M("c8743c", "e49454")
    p.part("post", (0, 24, 0))
    p.box("post", (-1, -5, -1), (2, 5, 2), M("6c5038", "8c6c4c"))
    p.box("post", (-2, -4, -2), (4, 1, 4), cord)
    # The rope from the peg up to it
    last, at = "post", (0, -4, 0)
    for n in range(4):
        p.part(f"rope{n}", at, ((.3, -.25, -.3, .2)[n], 0, (.2, -.3, .15, -.05)[n]), last, ("nod", n * .8, 1))
        p.box(f"rope{n}", (-.5, -4, -.5), (1, 4, 1), cord)
        last, at = f"rope{n}", (0, -3.8, 0)
    p.part("body", (0, 2.4, 0), anim=("sway", 0, .8))
    p.box("body", (-4.5, -9, -4), (9, 9, 8), cloth, Eyes(3, 2, "30344c", (2, 2), "30344c"))
    p.box("body", (-3.5, -11, -3), (7, 2, 6), cloth)
    p.box("body", (-1, -3.4, -4.4), (2, 2, 1), dark)
    p.box("body", (-5, -1.4, -4.4), (10, 1, 9), cord)
    for n, (x, z, h) in enumerate(((-4, -3.5, 4), (-1, -3.6, 3), (2, -3.5, 5), (-4, 1.5, 5), (-1, 1.6, 4), (2, 1.5, 3))):
        p.part(f"rag{n}", (x + 1, -.4, z + 1), (0, 0, 0), "body", ("nod", n * 1.1, 2))
        p.box(f"rag{n}", (-1, 0, -1), (2, h, 2), cloth)
    for s, side in sides():
        p.part("arm_" + side, (s * 4.5, -5, 0), (-.3, 0, -s * 1), "body", ("flap", 0 if s < 0 else PI, .4))
        p.box("arm_" + side, (-1, 0, -1.5), (2, 6, 3), cloth)
        # Paper bows as on the tail of a kite
        for n in range(1, 3):
            p.box(f"rope{n}", (s * 1.6 - 1, -2 - n % 2, -.5), (2, 2, 1), M("e85c50", "ff8c7c") if n % 2 else M("4c9cd8", "7cc4f4"))


@pal
def galeharpy(p):
    skin, plume, hair = M("e0b090", "f4c8a8"), M("4c7cc0", "78a8e8", "345890"), M("f4e078", "fff4b0")
    red, white, leg = M("e8584c", "ff8878"), M("f8f4ea", "ffffff"), M("d89c3c", "f0bc60")
    p.part("body", (0, 14, 0), (.2, 0, 0), None, ("nod", 0, .4))
    p.box("body", (-3, -5, -2), (6, 5, 4), skin)
    p.box("body", (-3.5, -4, -2.6), (7, 4, 5), plume)
    p.box("body", (-3.5, 0, -2.5), (7, 4, 6), plume.low("a8d0f8", 1))
    p.part("head", (0, 8.6, -1), anim=("look", 0, 1))
    p.box("head", (-3, -6, -3), (6, 6, 6), skin, Eyes(2, 2, "ffe850", (1, 2), "28406c"))
    p.box("head", (-3.5, -7, -2), (7, 6, 6), hair)
    p.box("head", (-3.5, -7, -3.5), (7, 2, 2), hair)
    p.part("crest", (0, -7, 1), (-.7, 0, 0), "head", ("nod", 0, 1.5))
    p.box("crest", (-1, -5, -.5), (2, 5, 2), hair)
    for s, side in sides():
        p.part("leg_" + side, (s * 1.8, 17.4, .5), anim=("leg", 0 if s < 0 else PI, 1))
        p.box("leg_" + side, (-1, 0, -1), (2, 3, 2), plume)
        p.box("leg_" + side, (-.5, 3, -.5), (1, 3, 1), leg)
        p.box("leg_" + side, (-1.5, 6, -2.5), (3, 1, 4), leg)
        # Arms full of pinwheels
        p.part("wing_" + side, (s * 3, 10, 0), (0, s * .2, -s * .35), None, ("flap", 0 if s < 0 else PI, .7))
        p.box("wing_" + side, (-13 if s < 0 else 0, -.5, -.5), (13, 1, 1), plume)
        p.box("wing_" + side, (-7 if s < 0 else 0, 0, 0), (7, 4, 1), plume)
        for n, (x, y, big, a, b) in enumerate(((4, 1.6, 4, red, white), (9, 2.4, 4, hair, plume), (13, .4, 3, white, red))):
            name = f"wheel_{side}{n}"
            p.part(name, (s * x, y, -1), (0, 0, n * .5), "wing_" + side, ("spin", n, 2 * s))
            p.box(name, (0, -big, -.4), (big // 2, big, 1), a)
            p.box(name, (0, 0, -.4), (big, big // 2, 1), b)
            p.box(name, (-big // 2, 0, -.4), (big // 2, big, 1), a)
            p.box(name, (-big, -big // 2, -.4), (big, big // 2, 1), b)
            p.box(name, (-.5, -.5, -.9), (1, 1, 1), M("f0c040"))
    tail(p, plume, 17, 2.8, (5, 1, 6), -.4)


@pal
def stonekite(p):
    p.hover = 7
    rock, dark, moss = M("9c9a90", "b8b6a8", "74726c").spots("84827a", .2, 2), M("4c4a48"), M("6c9c4c", "88bc60")
    cord = M("e4dcc4", "f8f4e4")
    # A flat stone on its point, with a face that looks down
    p.part("body", (0, 15, 0), (-.9, 0, 0), None, ("nod", 0, .8))
    for y, w in ((-10, 4), (-8, 10), (-5, 16), (-1, 16), (2, 12), (5, 8), (8, 4)):
        p.box("body", (-w / 2, y, -1.5), (w, 4 if y in (-5, -1) else 3, 3), rock)
    p.box("body", (-5, -4, -2.4), (3, 1, 1), dark)
    p.box("body", (2, -4, -2.4), (3, 1, 1), dark)
    for x in (-4.5, 2.5):
        p.box("body", (x, -3, -2.2), (2, 2, 1), M("ffe070", "fff8c0").glow())
    p.box("body", (-3, 2, -2.3), (6, 2, 1), dark)
    for x in (-2.5, -.5, 1.5):
        p.box("body", (x, 2, -2.6), (1, 1, 1), M("d8d4c4"))
    p.box("body", (-1, -1, -3), (2, 2, 2), rock)
    # Grass on what was its upper side, and two crossed bands
    p.box("body", (-7, -5, 1.2), (14, 5, 1), moss)
    p.box("body", (-4, -8.4, 1.2), (8, 3, 1), moss)
    p.box("body", (-.5, -10, 1.8), (1, 20, 1), cord)
    last, at = "body", (0, 11, 0)
    for n in range(4):
        p.part(f"tail{n}", at, ((.8, .2, -.2, .2)[n], 0, .15 if n % 2 else -.15), last, ("nod", n, 1.6))
        p.box(f"tail{n}", (-.5, 0, -.5), (1, 4, 1), cord)
        bow = (M("e85c50", "ff8c7c"), M("4c9cd8", "7cc4f4"), M("f0c040", "ffe080"))[n % 3]
        p.box(f"tail{n}", (-3, 2.4, -.5), (2, 2, 1), bow)
        p.box(f"tail{n}", (1, 2.4, -.5), (2, 2, 1), bow)
        last, at = f"tail{n}", (0, 3.8, 0)


@pal
def cloudshepherd(p):
    robe, trim, skin = M("8c9cc4", "acbcdc", "6878a0"), M("e8d090", "fcecb8"), M("c0a088", "d8b8a0")
    cloud, face = M("f4f8ff", "ffffff", "ccd8ec").spots("dce8f8", .2, 2), M("6c7494", "8890ac")
    p.part("body", (0, 24, 0), anim=("sway", 0, .4))
    p.box("body", (-5, -4, -4), (10, 4, 8), robe.low("e8d090", 1))
    p.box("body", (-4, -10, -3.5), (8, 6, 7), robe)
    p.box("body", (-4.5, -14, -3), (9, 4, 6), robe)
    p.box("body", (-1, -13, -3.6), (2, 9, 1), trim)
    p.part("head", (0, 10, 0), anim=("look", 0, 1))
    p.box("head", (-3, -6, -3), (6, 6, 6), skin, Eyes(3, 2, "e0f4ff", (1, 1), "3c5080"))
    p.box("head", (-4, -2, -4), (8, 4, 3), cloud)
    p.box("head", (-2.5, 2, -3.6), (5, 3, 2), cloud)
    p.box("head", (-6, -7, -6), (12, 1, 12), M("c8a860", "e4c880", "a08444"))
    p.box("head", (-3, -10, -3), (6, 3, 6), M("c8a860", "e4c880"))
    for s, side in sides():
        p.part("arm_" + side, (s * 5, 11.6, 0), (-1 if s < 0 else -.4, 0, -s * .3), None, ("arm", PI if s < 0 else 0, .8))
        p.box("arm_" + side, (-1.5, -1, -1.5), (3, 7, 3), robe)
        p.box("arm_" + side, (-1, 6, -1), (2, 1, 2), skin)
    p.part("crook", (0, 6.6, 0), (1, 0, 0), "arm_r")
    wood = M("7c5c3c", "9c7850")
    p.box("crook", (-.5, -13, -.5), (1, 20, 1), wood)
    p.box("crook", (-.5, -14, -4), (1, 1, 4), wood)
    p.box("crook", (-.5, -14, -5), (1, 4, 1), wood)
    p.box("crook", (-1, -11.4, -4), (2, 2, 2), M("70c8f8", "c0ecff").glow())
    # His sheep are small clouds
    for n, (x, y, z, turn) in enumerate(((-9, 19, -4, .4), (9, 15, 1, -.5), (5, 21, -9, .2))):
        q = f"sheep{n}"
        p.part(q, (x, y, z), (0, turn, 0), None, ("nod", n * 2, 1.5))
        p.box(q, (-3, -2, -3), (6, 4, 6), cloud)
        p.box(q, (-2, -3, -2), (4, 1, 4), cloud)
        p.box(q, (-1.5, -2, -5), (3, 3, 2), face, Eyes(1, 1, "ffffff", (1, 1), "ffffff"))
        for k in (-2, 1):
            p.box(q, (k, 2, -1), (1, 2, 1), M("70b8f0", "a0d8ff"))


@pal
def vanelord(p):
    copper, green, gold = M("c47848", "e49c68", "985430").spots("5cac90", .12, 2), M("5cac90", "84d0b0", "3c8068").spots("c47848", .08), M("f0c050", "ffe48c")
    bolt, iron = M("fff060", "ffffd0").glow(), M("54505c", "706c78")
    # The stand of a weather vane hops on one foot
    p.part("leg", (0, 18, 0), anim=("leg", 0, .4))
    p.box("leg", (-1, -6, -1), (2, 10, 2), iron)
    p.box("leg", (-4, 4, -4), (8, 2, 8), iron)
    p.part("cross", (0, 13.4, 0), (0, 0, 0), None, ("spin_y", 0, .7))
    for x, z, w, d in ((-11, -.5, 22, 1), (-.5, -11, 1, 22)):
        p.box("cross", (x, -.5, z), (w, 1, d), iron)
    for x, z in ((-12, 0), (12, 0), (0, 12), (0, -12)):
        p.box("cross", (x - 1.5, -1.5, z - 1.5), (3, 3, 3), gold)
    p.part("body", (0, 8, 0), (-.15, 0, 0), None, ("sway", 0, .8))
    p.box("body", (-4, -5, -6), (8, 9, 11), copper)
    p.box("body", (-3, -3, -7.4), (6, 7, 2), green)
    p.box("body", (-1, -1.4, -7.8), (2, 3, 1), bolt)
    p.part("neck", (0, -3, -4), (.15, 0, 0), "body", ("nod", 0, .6))
    p.box("neck", (-2.5, -7, -2.5), (5, 8, 5), copper)
    p.part("head", (0, -6, 0), (0, 0, 0), "neck", ("look", 0, 1))
    p.box("head", (-3, -5, -4), (6, 6, 6), copper, Eyes(2, 4, "fff060", (1, 1), "fff8b0"))
    p.box("head", (-1.5, -2.4, -7), (3, 2, 3), gold)
    p.box("head", (-1, -.4, -5.4), (2, 3, 1), M("d84838", "f06c58"))
    for n, (z, h) in enumerate(((-4, 3), (-2, 5), (0, 4), (2, 2))):
        p.box("head", (-.5, -5 - h, z), (1, h, 2), M("d84838", "f06c58"))
    for s, side in sides():
        p.part("wing_" + side, (s * 4, -3, -2), (0, 0, s * -.1), "body", ("flap", 0 if s < 0 else PI, .35))
        p.box("wing_" + side, (-1 if s < 0 else 0, 0, -2), (1, 6, 9), green)
        p.box("wing_" + side, (-1.6 if s < 0 else .6, 1, 1), (1, 6, 8), copper)
    # Tail feathers of beaten copper with lightning at their tips
    for n in range(5):
        a = -1 + n * .5
        p.part(f"plume{n}", (a * 1.6, -3, 4.4), (-.7 - abs(a) * .1, 0, a * .45), "body", ("nod", n * .6, 1))
        p.box(f"plume{n}", (-1, -12 + abs(a) * 2, 0), (2, 12 - int(abs(a) * 2), 1), green if n % 2 else copper)
        p.box(f"plume{n}", (-1.5, -13 + abs(a) * 2, -.5), (3, 3, 2), bolt if n % 2 == 0 else gold)


# ---- Rootlight Caverns ----
@pal
def veincrawler(p):
    root, vein, glass = M("6c5040", "8c6c54", "4c3830"), M("ffc860", "fff0b0").glow(), M("fff0b0", "ffffff", "f0c860").glow()
    bark = root.stripes("ffc860", 2, 6, 1).glow("ffc860")
    z = -10
    p.part("neck", (0, 18, z + 1), (-.9, 0, 0), None, ("nod", 0, .5))
    p.box("neck", (-2, -2, -6), (4, 4, 7), bark)
    p.part("head", (0, -1, -6), (.9, 0, 0), "neck", ("look", 0, 1))
    # A lantern for a head, held by roots
    p.box("head", (-3, -4, -4), (6, 1, 6), root)
    p.box("head", (-2.5, -3, -3.5), (5, 5, 5), glass, Eyes(2, 1, "6c3c10", (1, 2), "6c3c10"))
    p.box("head", (-3, 2, -4), (6, 1, 6), root)
    for x in (-3, 2):
        for d in (-4, 1):
            p.box("head", (x, -3, d), (1, 5, 1), root)
    for s, side in sides():
        p.part("feeler_" + side, (s * 1.6, -4, -3), (-.9, s * -.4, s * .4), "head", ("twitch", s, 2))
        p.box("feeler_" + side, (-.5, -8, -.5), (1, 8, 1), root)
        p.box("feeler_" + side, (-1, -9, -1), (2, 2, 2), vein)
        p.part("jaw_" + side, (s * 2, 2.6, -4), (0, s * .5, 0), "head", ("sway", s, 1.5))
        p.box("jaw_" + side, (-.5, 0, -3), (1, 1, 3), M("e8d8b0"))
    last, at = None, (0, 19, z)
    for n in range(6):
        name = f"seg{n}"
        w = (6, 6, 6, 5, 5, 4)[n]
        p.part(name, at, (0, .3 if n % 2 else -.3, 0), last, ("wave", n * .9, 1))
        p.box(name, (-w / 2, -w / 2, 0), (w, w - 1, 4), bark)
        p.box(name, (-1, -w / 2 - .6, 1), (2, 1, 2), vein)
        for s, side in sides():
            q = f"foot_{side}{n}"
            p.part(q, (s * w / 2, 0, 2), (0, 0, s * .5), name, ("scuttle", n * 1.2 + (0 if s < 0 else PI), 1))
            p.box(q, (-4 if s < 0 else 0, 0, -.5), (4, 1, 1), root)
            p.box(q, (-4 if s < 0 else 3, 1, -.5), (1, 4, 1), root)
        last, at = name, (0, 0, 3.8)
    p.part("end", at, (.3, 0, 0), last, ("sway", 0, 1.2))
    p.box("end", (-.5, -1, 0), (1, 1, 5), root)
    p.box("end", (-2, -1, 1), (1, 1, 5), root)
    p.box("end", (1, -1, 1), (1, 1, 5), root)


@pal
def glowgnome(p):
    skin, coat, beard = M("d8a888", "ecc0a0"), M("4c6c5c", "648874", "344c40").low("c89848", 1), M("e8e4dc", "ffffff", "c4c0bc")
    gem, light = M("68e0f0", "d0ffff", "38a0b8").glow(), M("b0f8ff", "ffffff").glow()
    biped(p, (6, 5, 5), coat, (2, 2, 3), M("5c4030", "745440"), (2, 5, 2), coat, (6, 5, 5), skin, Eyes(1, 2, "ffffff", (1, 1), "284858", nose="d07c64"))
    p.box("head", (-1, -3, -4), (2, 2, 2), M("e09078", "f0a890"))
    p.box("head", (-3, -1.6, -3.4), (6, 5, 2), beard)
    p.box("head", (-1.5, 3, -3.2), (3, 2, 1), beard)
    # Its hat is a crystal
    p.box("head", (-4, -6, -3.5), (8, 1, 7), M("5c4030", "745440"))
    p.part("hat", (0, -6, 0), (0, .3, .08), "head", ("twitch", 0, .5))
    p.box("hat", (-2.5, -4, -2.5), (5, 4, 5), gem)
    p.box("hat", (-2, -8, -2), (4, 4, 4), gem)
    p.box("hat", (-1, -11, -1), (2, 3, 2), light)
    for n, (x, z, r) in enumerate(((-2.6, 0, -.6), (2.4, 1, .6), (0, 2.6, 0))):
        p.part(f"shard{n}", (x, -6, z), (-.4 if n == 2 else 0, 0, r), "head")
        p.box(f"shard{n}", (-1, -4, -1), (2, 4, 2), gem)
    p.box("body", (-3.4, 1, -3), (7, 1, 6), M("8c5c34", "a87444"))
    p.part("pick", (0, 4, 0), (1.3, 0, 0), "arm_r")
    p.box("pick", (-.5, -2, -.5), (1, 8, 1), M("7c5c3c", "9c7850"))
    p.box("pick", (-.5, 5, -4), (1, 2, 8), gem)
    p.part("sack", (0, 17.6, 3), (-.2, 0, 0), None, ("nod", 0, .8))
    p.box("sack", (-2.5, -3, 0), (5, 5, 3), M("a88458", "c4a074"))
    p.box("sack", (-1.5, -4.6, .5), (2, 2, 2), light)


@pal
def spelunkhag(p):
    stone, wet, dark = M("948474", "b0a090", "6c6054").stripes("7c6e60", 1, 3, 1), M("b8a890", "d4c8b4"), M("2c2630", "403848")
    eye, bat = M("ffe080", "fff8c8").glow(), M("3c3040", "544458", "2a2230")
    # A dripstone for a skirt
    p.part("body", (0, 24, 0), (.08, 0, 0), None, ("sway", 0, .3))
    for y, w in ((-3, 12), (-6, 10), (-9, 7)):
        p.box("body", (-w / 2, y, -w / 2), (w, 3, w), stone)
    p.box("body", (-4, -13, -3), (8, 4, 6), wet)
    p.box("body", (-3, -15, -1), (6, 3, 6), stone)
    p.part("head", (0, 10.4, -3), (.1, 0, 0), None, ("look", 0, 1))
    p.box("head", (-3, -4, -5), (6, 6, 6), wet)
    for x in (-2, 1):
        p.box("head", (x, -2.4, -5.3), (1, 1, 1), eye)
    p.box("head", (-.5, -2, -8), (1, 1, 3), stone)
    p.box("head", (-.5, -1, -8), (1, 2, 1), stone)
    p.box("head", (-2, .6, -5.4), (4, 1, 1), dark)
    p.box("head", (-1, 2, -5), (2, 3, 2), stone)
    # Bats hang and flutter where others have hair
    p.box("head", (-3.6, -6, -3.6), (7, 2, 6), bat)
    for n, (x, y, z, turn) in enumerate(((-4, -4, -1, .4), (4, -4, -1, -.4), (-3, -7, 1, .8), (3, -7, 0, -.7), (0, -9, -1, 0), (-2, -3, 3, .2), (2.4, -3, 3, -.2))):
        q = f"bat{n}"
        p.part(q, (x, y, z), (0, turn, (0, .2, -.2)[n % 3]), "head", ("nod", n, 2))
        p.box(q, (-1, -1.5, -1), (2, 3, 2), bat)
        p.box(q, (-1, -2.5, -.5), (1, 1, 1), bat)
        p.box(q, (.6, -2.5, -.5), (1, 1, 1), bat)
        p.box(q, (-.8, -.6, -1.3), (2, 1, 1), M("e85c4c").glow() if n % 2 else eye)
        for s, side in sides():
            p.part(f"{q}_{side}", (s * .8, 0, 0), (0, s * -.3, 0), q, ("flap", n + (0 if s < 0 else PI), 1.6))
            p.box(f"{q}_{side}", (-3 if s < 0 else 0, -1, 0), (3, 3, 1), M("544458", "6c586c"))
    for s, side in sides():
        p.part("arm_" + side, (s * 4.4, 12, -1), (-1.2 if s < 0 else -.7, 0, -s * .3), None, ("arm", PI if s < 0 else 0, .8))
        p.box("arm_" + side, (-1, -1, -1), (2, 8, 2), stone)
        for n in range(3):
            p.box("arm_" + side, (-1.4 + n * 1.1, 6.6, -.5), (1, 4 - n % 2, 1), wet)
    p.part("cane", (0, 8, 0), (1.1, 0, 0), "arm_r")
    p.box("cane", (-1, -8, -1), (2, 12, 2), stone)
    p.box("cane", (-.5, 4, -.5), (1, 5, 1), wet)
    p.box("cane", (-1.5, -11, -1.5), (3, 3, 3), eye)


@pal
def mycelord(p):
    web, thick, glow = M("4c7480", "6c9ca4", "34545c").spots("a0f4d8", .16).glow("a0f4d8"), M("d8ece0", "f8fff8", "a8c4b8"), M("80f8d0", "e0fff4").glow()
    p.part("body", (0, 13, 0), anim=("nod", 0, .3))
    p.box("body", (-7, -7, -8), (14, 13, 17), web)
    p.box("body", (-6, -9.6, -7), (12, 3, 9), web)
    # Threads that hold it together, thicker than the rest
    for z in (-6, -1, 4):
        p.box("body", (-7.6, -7.4, z), (15, 1, 1), thick)
        for s in (-1, 1):
            p.box("body", (s * 7.2 - .5, -7, z), (1, 10 + z % 3, 1), thick)
    for z, x in ((-3, -5), (2, 5), (6, -2)):
        p.box("body", (x - 1, -8.4, z), (2, 2, 2), glow)
    for name, sx, z, phase in (("leg_br", -1, 6, 0), ("leg_bl", 1, 6, PI), ("leg_fr", -1, -5.5, PI), ("leg_fl", 1, -5.5, 0)):
        p.part(name, (sx * 4.8, 17, z), anim=("leg", phase, 1))
        p.box(name, (-2.5, -1, -2.5), (5, 8, 5), web)
        p.box(name, (-3, 5, -3.6), (6, 2, 6), thick)
    p.part("head", (0, 9.4, -8), anim=("look", 0, 1))
    p.box("head", (-4.5, -4, -7), (9, 8, 8), web)
    p.box("head", (-2.5, 0, -10), (5, 4, 4), thick)
    p.box("head", (-1.5, -.4, -10.4), (3, 2, 1), M("1c3038"))
    for x in (-3.4, 1.4):
        p.box("head", (x, -1.6, -7.4), (2, 1, 1), glow)
    # Mushrooms for ears and a whole ring of them on its shoulders
    for s, side in sides():
        p.part("ear_" + side, (s * 3.6, -4, -3), (0, 0, s * .4), "head", ("twitch", s, 1))
        p.box("ear_" + side, (-.5, -2, -.5), (1, 2, 1), thick)
        p.box("ear_" + side, (-2, -4, -2), (4, 2, 4), glow)
    for n, (x, z, h, w) in enumerate(((-4, -5, 4, 5), (3.6, -3, 6, 6), (-2, 0, 3, 4), (1, 5, 4, 5), (-5, 5, 2, 3))):
        q = f"cap{n}"
        p.part(q, (x, -7 if z > 2 else -9, z), (0, 0, x * .05), "body", ("twitch", n, .6))
        p.box(q, (-1, -h, -1), (2, h, 2), thick)
        p.box(q, (-w / 2, -h - 2, -w / 2), (w, 2, w), M("3ca898", "78e8cc", "287468").spots("e0fff4", .15).glow("e0fff4"))


@pal
def heartroot(p):
    p.hover = 0
    flesh, root, vein = M("b43c48", "d85c60", "842834"), M("6c4c3c", "8c6850", "4c342c"), M("ffb850", "fff0a8").glow()
    p.part("body", (0, 11, 0), (0, 0, .1), None, ("pulse", 0, 1.8))
    p.box("body", (-6, -6, -5), (12, 9, 10), flesh.spots("ffb850", .05).glow("ffb850"))
    p.box("body", (-7, -4, -4), (14, 5, 8), flesh)
    p.box("body", (-4.5, 3, -4), (9, 3, 8), flesh)
    p.box("body", (-2.5, 6, -2.5), (5, 2, 5), flesh)
    # Glowing veins all over it
    for x, y, w, h in ((-1, -5, 1, 6), (-4, 0, 4, 1), (0, 1, 4, 1), (3, -3, 1, 4), (-4, 0, 1, 4), (1, 1, 1, 4)):
        p.box("body", (x, y, -5.4), (w, h, 1), vein)
    for s in (-1, 1):
        for z in (-2, 1):
            p.box("body", (s * 7 - .5, -3 + z, z), (1, 4, 1), vein)
    # Eyes between the veins
    for x, y in ((-4.4, -4), (2, -5), (-2, 3.4)):
        p.box("body", (x, y, -5.7 if y < 0 else -4.6), (2, 2, 1), M("fff8d8").glow())
        p.box("body", (x + .5, y + .5, -6 if y < 0 else -4.9), (1, 1, 1), M("381018"))
    # The great vessels are cut off roots
    for n, (x, z, h, r) in enumerate(((-3, 0, 6, -.35), (1, 1, 8, .1), (4, -1, 5, .5))):
        p.part(f"pipe{n}", (x, -5.4, z), (0, 0, r), "body", ("twitch", n, .8))
        p.box(f"pipe{n}", (-2, -h, -2), (4, h, 4), root if n % 2 else flesh)
        p.box(f"pipe{n}", (-1.5, -h - .4, -1.5), (3, 1, 3), vein)
        p.box(f"pipe{n}", (-2.5, -h, -2.5), (5, 1, 5), root)
    for n in range(8):
        a = PI / 8 + n * PI / 4
        s = 1 if math.sin(a) > 0 else -1
        x, z = 4.5 * math.sin(a), 4 * math.cos(a)
        q = f"leg{n}"
        p.part(q, (x, 13, z), (0, a - PI / 2, 0), None, ("leg", n * PI * 3 / 4, .25))
        p.part(q + "a", (0, 0, 0), (0, 0, -.6), q)
        p.box(q + "a", (0, -1, -1), (8, 2, 2), root)
        p.part(q + "b", (7.4, 0, 0), (0, 0, 1.75), q + "a")
        p.box(q + "b", (0, -1, -1), (9, 2, 2), root.stripes("ffb850", 0, 4, 1).glow("ffb850"))
        p.part(q + "c", (8.4, 0, 0), (0, 0, .25), q + "b")
        p.box(q + "c", (0, -.5, -.5), (6, 1, 1), root)
