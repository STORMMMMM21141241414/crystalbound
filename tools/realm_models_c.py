"""Models of Mirror Lakes, Aurora Shelf and Saffron Mesas, see realm_models.py."""
import math

from pal_kit import Eyes, Mat
from pal_models import PI, biped, ears, horns, pal, quad, snake, wings
from realm_models import antler, sides

M = Mat


# ---- Mirror Lakes ----
@pal
def reflectra(p):
    p.hover = 4
    glass, edge, back = M("b8d8e8", "f0fbff", "7ca4bc").spots("f0fbff", .16), M("e8f4fa", "ffffff"), M("4c6478", "6c8498", "34485a")
    # A person of shards that never quite touch each other
    p.part("body", (0, 10, 0), (.05, 0, .08), None, ("sway", 0, .6))
    p.box("body", (-3, -3, -1), (6, 4, 1), glass)
    p.box("body", (-2, 1, -1.2), (5, 3, 1), glass)
    p.box("body", (-3, -2.4, 0), (5, 6, 1), back)
    for n, (x, y, z, w, h, r) in enumerate(((-1.4, 6, 0, 3, 5, .2), (1.6, 7, .6, 2, 6, -.25), (0, 12, .3, 2, 4, .1), (-4.6, -4, 0, 3, 2, .5), (4.8, -3.6, 0, 3, 2, -.5))):
        p.part(f"shard{n}", (x, y, z), (0, 0, r), "body", ("twitch", n * 1.3, 2))
        p.box(f"shard{n}", (-w / 2, 0, -.5), (w, h, 1), glass if n % 2 == 0 else edge)
    # The oval mirror that carries a stolen face
    p.part("head", (0, 5.6, -.6), anim=("look", 0, 1))
    p.box("head", (-3.5, -8, -.8), (7, 8, 1), M("e4c49c", "f0d4b0", "c8a47c"), Eyes(2, 3, "ffffff", (1, 2), "3c5c84", mouth="a85c50"))
    p.box("head", (-3.5, -9, -.9), (7, 2, 1), M("5c4030", "785640"))
    p.box("head", (-4.5, -9.6, -.2), (9, 11, 1), M("c0ccd8", "eef6fc", "8c9cac"))
    p.box("head", (-2, -11, -.2), (4, 2, 1), M("c0ccd8", "eef6fc"))
    p.box("head", (1.2, -7.4, -1), (1, 5, 1), edge)
    for s, side in sides():
        p.part("arm_" + side, (s * 5, 9, 0), (-.4, 0, -s * .3), None, ("arm", PI if s < 0 else 0, .8))
        p.box("arm_" + side, (-1, -1, -.5), (2, 5, 1), glass)
        p.part("hand_" + side, (0, 5, 0), (-.4, 0, s * .2), "arm_" + side, ("twitch", s, 2))
        for x in (-1.4, 0, 1.4):
            p.box("hand_" + side, (x - .5, 0, -.5), (1, 5 if x == 0 else 4, 1), edge)
    for n in range(6):
        a = n * PI / 3
        p.part(f"halo{n}", (8 * math.sin(a), 8 + 7 * math.cos(a), 3), (0, 0, a), None, ("nod", n, 3))
        p.box(f"halo{n}", (-1, -1.5, -.5), (2, 3, 1), glass)


@pal
def prismhart(p):
    glass, core = M("c4e4f0", "f4ffff", "88b0c8").spots("ffffff", .14), M("f8f4ff", "ffffff").glow()
    hues = [M(c, h).glow() for c, h in (("ff5c5c", "ffa0a0"), ("ffb040", "ffd898"), ("ffee60", "fffab8"), ("5ce078", "a8f4b8"), ("50b0ff", "a8dcff"), ("b070ff", "dcb8ff"))]
    quad(p, (6, 7, 11), glass, (2, 9, 2), M("a8d0e4", "e0f8ff").low("6c94b0", 2), (4, 5, 6), glass, Eyes(1, 2, "7850d8", (1, 2), "4c2ca0"), lift=7, snout=(2, 2, 2), snout_mat=M("a8d0e4"))
    ears(p, glass, 1.8, -2.6, -.6, (2, 3, 1), 1.1)
    p.part("neck", (0, 9.4, -4), (.35, 0, 0))
    p.box("neck", (-1.5, -7, -2), (3, 10, 4), glass)
    p.box("neck", (-.5, -6, -2.5), (1, 8, 1), core)
    # The light comes out of its flank in all colours
    for n, hue in enumerate(hues):
        p.box("body", (-3.3, -2.6 + n * .9, -3 + n * 1.2), (7, 1, 2), hue)
        name = f"ray{n}"
        p.part(name, (0, 8.6, 4 + n * .3), (.95 - n * .16, 0, 0), None, ("nod", n * .5, 1))
        p.box(name, (-.5, -8 + n * .5, 0), (1, 8, 1), hue)
    for s, side in sides():
        antler(p, "horn_" + side, "head", (s * 1.4, -3, -2), (-.25, 0, s * .4), glass, 10, tines=4, side=s)
        for n in range(3):
            p.part(f"tip_{side}{n}", (s * 2.6, -10 + n * 2.6, 0), (0, 0, .78), "horn_" + side, ("pulse", n + s, 2))
            p.box(f"tip_{side}{n}", (-1, -1, -1), (2, 2, 2), hues[(n * 2 + (s > 0)) % 6])


@pal
def undertwin(p):
    dark, deep, eye = M("1c3850", "2c5470", "0e2030").spots("3c6c8c", .08), M("122638", "1c3850", "0a1620"), M("b8f4ff", "ffffff").glow()
    rim = M("6cb4cc", "b0e8f4").glow("b0e8f4")
    # It stands on its head: the water is above, the feet stick to it
    p.box("pool", (-7, 0, -7), (14, 1, 14), M("3c7c98", "5ca4bc")) if False else None
    p.part("pool", (0, 22.6, 0), anim=("spin_y", 0, .3))
    p.box("pool", (-7, 0, -5), (14, 1, 10), deep)
    p.box("pool", (-5, 0, -7), (10, 1, 14), deep)
    for x, z, w, d in ((-7, -5, 1, 10), (6, -5, 1, 10), (-5, -7, 10, 1), (-5, 6, 10, 1)):
        p.box("pool", (x, -.4, z), (w, 1, d), rim)
    p.part("body", (0, 22, 0), (.1, 0, 0), None, ("sway", 0, .8))
    p.box("body", (-3, -6, -2), (6, 6, 4), deep)
    p.box("body", (-4, -12, -2.5), (8, 7, 5), dark)
    p.part("head", (0, 10.4, -1), (.1, 0, 0), None, ("look", 0, 1))
    p.box("head", (-3, -6, -3.5), (6, 6, 6), dark)
    for x in (-2.4, .6):
        p.box("head", (x, -3.6, -3.9), (2, 1, 1), eye)
    p.box("head", (-2, -1.4, -3.8), (4, 1, 1), eye)
    for n, (x, z, long) in enumerate(((-2, 0, 6), (0, 1.4, 8), (2, 0, 6), (-1, -1.6, 4), (1.4, -1.4, 5))):
        # Hair that falls upwards
        p.part(f"hair{n}", (x, -5.6, z), (-.15 + z * -.06, 0, x * .12), "head", ("twitch", n * 1.4, 2.4))
        p.box(f"hair{n}", (-1, -long, -.5), (2, long, 1), dark)
        p.box(f"hair{n}", (-.5, -long - 2, -.5), (1, 2, 1), M("6cb4cc", "b0e8f4"))
    for s, side in sides():
        p.part("arm_" + side, (s * 5, 11.6, -.5), (-.9, 0, -s * .5), None, ("arm", PI if s < 0 else 0, 1))
        p.box("arm_" + side, (-1, -1, -1), (2, 7, 2), dark)
        p.part("claw_" + side, (0, 5.6, 0), (-.5, 0, 0), "arm_" + side)
        p.box("claw_" + side, (-1.5, 0, -1), (3, 3, 2), deep)
        for x in (-1.6, 0, 1.6):
            p.box("claw_" + side, (x - .5, 3, -.5), (1, 4, 1), rim)


@pal
def silverknight(p):
    silver, dark = M("b4bcc8", "f0f6fc", "78828e").spots("ffffff", .1), M("6c7684", "8c98a8", "4c5460")
    glow = M("8ce0ff", "e0faff").glow()
    biped(p, (9, 9, 6), silver, (3, 8, 4), silver, (3, 9, 3), silver, (6, 7, 6), silver)
    # Drops run down and join again
    for n, (x, y, z) in enumerate(((-3, 4.5, -3), (0, 4.5, -3.3), (3, 4.5, -3), (-4.4, 4.5, 1), (4.4, 4.5, 1), (0, 4.5, 3))):
        p.part(f"drip{n}", (x, y, z), (0, 0, 0), "body", ("pulse", n * 1.2, 2))
        p.box(f"drip{n}", (-1, 0, -.5), (2, 3 + n % 3, 1), silver)
        p.box(f"drip{n}", (-.5, 3 + n % 3, -.5), (1, 2, 1), silver)
    p.box("body", (-3, -3, -3.6), (6, 4, 1), dark)
    p.box("body", (-1, -2, -4), (2, 2, 1), glow)
    p.box("head", (-3.4, -4.4, -3.6), (7, 2, 1), dark)
    p.box("head", (-2.4, -3.9, -3.9), (5, 1, 1), glow)
    p.box("head", (-.5, -7.5, -3.8), (1, 8, 1), silver)
    p.part("crest", (0, -7, 1), (-.5, 0, 0), "head", ("nod", 0, 1.5))
    p.box("crest", (-1, -6, -1), (2, 7, 3), silver)
    p.box("crest", (-.5, -8, 1), (1, 6, 3), silver)
    for s, side in sides():
        p.box("arm_" + side, (-2.5 if s < 0 else -2, -3, -2.5), (4.5, 4, 5) if False else (5, 4, 5), silver)
        p.box("arm_" + side, (-.5, -5, -.5), (1, 2, 1), dark)
        p.box("leg_" + side, (-2, 6, -3.5), (4, 2, 6), silver)
        p.box("leg_" + side, (-1, 1, -2.6), (2, 3, 1), dark)
    # The lance grows out of its arm, the puddle follows it
    p.part("lance", (0, 8, 0), (-1.35, 0, 0), "arm_r")
    p.box("lance", (-1.5, -1, -1.5), (3, 6, 3), silver)
    p.box("lance", (-1, 5, -1), (2, 7, 2), silver)
    p.box("lance", (-.5, 12, -.5), (1, 6, 1), M("e8f0f8", "ffffff"))
    p.part("shield", (.8, 5, -1), (0, .5, 0), "arm_l")
    p.box("shield", (0, -4, -4), (1, 9, 8), silver)
    p.box("shield", (.6, -2, -2), (1, 4, 4), glow)
    p.part("puddle", (0, 23.2, 1), anim=("pulse", 1, 1))
    p.box("puddle", (-6, 0, -5), (12, 1, 10), silver)


@pal
def narcissara(p):
    white, shade, gold = M("f0f4fa", "ffffff", "c4d0e0"), M("a8bcd4", "c8d8ec", "8098b4"), M("f0c858", "fff0a8", "b08c30")
    ghost, water = M("5c90b8", "88b8d8", "3c6488"), M("4c94b4", "8cd4e8", "306c8c")
    def swan(tag, up, w, s, crown):
        """One body above the water, one below it."""
        y0 = 15 if up else 17.6
        d = -1 if up else 1
        def box(name, x, y, z, size):
            p.box(name, (x, y if up else -y - size[1], z), size, w)
        p.part("body" + tag, (0, y0, 0), anim=("nod", 0, .4))
        box("body" + tag, -4, -4, -6, (8, 6, 12))
        box("body" + tag, -3, -5, -4, (6, 1, 9))
        p.part("tail" + tag, (0, d * 3, 5.6), (-d * -.5, 0, 0), "body" + tag, ("sway", 0, .6))
        box("tail" + tag, -3, -1, 0, (6, 2, 5))
        box("tail" + tag, -1.5, -2, 3, (3, 2, 4))
        p.part("neck" + tag, (0, d * 2, -5), (-d * -.35, 0, 0), "body" + tag)
        box("neck" + tag, -1.5, -8, -1.5, (3, 9, 3))
        p.part("neck2" + tag, (0, d * 7.4, 0), (-d * .8, 0, 0), "neck" + tag, ("nod", 1, .6))
        box("neck2" + tag, -1.5, -7, -1.5, (3, 8, 3))
        name = "head" + tag
        p.part(name, (0, d * 6.4, 0), (d * .1, 0, 0), "neck2" + tag, ("look", 0, .5))
        box(name, -2.5, -4, -4, (5, 4, 6))
        p.box(name, (-1, -2.4 if up else .4, -7.4), (2, 2, 4), M("e88838", "ffb060") if up else s)
        for x in (-2.8, 1.8):
            p.box(name, (x, -3 if up else 2, -3), (1, 1, 2), M("28384c") if up else M("a8f0ff").glow())
        for n, x in enumerate((-2, -.5, 1)):
            h = 4 if n == 1 else 3
            p.box(name, (x, -4 - h if up else 4, -1), (1, h, 1), crown)
        p.box(name, (-2.5, -5 if up else 4, -2), (5, 1, 4), crown)
        for sd, side in sides():
            for n, (long, rot) in enumerate(((9, .5), (7, .9), (5, 1.3))):
                part = f"wing{n}{tag}_{side}"
                p.part(part, (sd * 3.6, d * 3, -3 + n * 2.6), (d * .25, 0, sd * rot if up else -sd * rot + PI * 0), "body" + tag, ("flap", (0 if sd < 0 else PI) + n * .5, .25))
                box(part, -.5, -long, -1.5, (1, long, 4))
                box(part, -.4, -long - 2, 0, (1, 2, 3))
    swan("", True, white, shade, gold)
    swan("_b", False, ghost, water, M("88b8d8", "c8f0ff").glow())
    p.part("lake", (0, 16.6, 0), anim=("spin_y", 0, .2))
    p.box("lake", (-9, 0, -6), (18, 1, 12), water)
    p.box("lake", (-6, 0, -9), (12, 1, 18), water)
    p.hover = 5


# ---- Aurora Shelf ----
@pal
def curtainwraith(p):
    p.hover = 5
    a, b, c = M("58e8a8", "a8ffd8", "28a078").glow(), M("58b0f0", "a8dcff", "2c70b0").glow(), M("a868f0", "d8b0ff", "6c38b0").glow()
    dark, ice = M("182840", "283c58", "0e1828"), M("c8e8f8", "f4ffff")
    p.part("body", (0, 9, 0), anim=("nod", 0, .6))
    p.box("body", (-2, -2, -1.5), (4, 9, 3), dark)
    for n in range(11):
        t = n - 5
        name = f"drape{n}"
        z = -2.6 + abs(t) * .75 + (n % 2) * .8
        p.part(name, (t * 1.7, -2 - (5 - abs(t)) * .3, z), (.06, t * -.12, 0), "body", ("nod", n * .8, 1.6))
        long = 11 + n * 5 % 4
        p.box(name, (-1, 0, -.5), (2, long, 1), (a, b, c)[n % 3])
        p.box(name, (-.5, long, -.5), (1, 2, 1), (a, b, c)[n % 3])
    p.box("body", (-10, -4, -.5), (20, 1, 1), ice)
    for x in (-11, 10):
        p.box("body", (x, -5, -1), (1, 3, 2), ice)
    p.part("head", (0, 6.6, -.6), anim=("look", 0, 1))
    p.box("head", (-3, -7, -3), (6, 7, 6), dark)
    p.box("head", (-3.5, -8, -2.6), (7, 2, 6), b)
    p.box("head", (-3.5, -6, -2.4), (1, 7, 5), a)
    p.box("head", (2.5, -6, -2.4), (1, 7, 5), c)
    for x in (-2, 1):
        p.box("head", (x, -4, -3.4), (1, 2, 1), M("ffffff").glow())
    for s, side in sides():
        p.part("arm_" + side, (s * 3, 9, -2), (-1.2, s * -.4, 0), None, ("arm", PI if s < 0 else 0, .8))
        p.box("arm_" + side, (-.5, 0, -.5), (1, 8, 1), dark)
        p.box("arm_" + side, (-1.5, 7, -.5), (3, 3, 1), ice)


@pal
def icevalkyr(p):
    ice, clear, gold = M("9cd0ec", "e4faff", "5c98c0").spots("ffffff", .1), M("d0f0fc", "ffffff", "98c8e0"), M("e8d088", "fff4c0", "b09450")
    skin = M("d8ecf8", "f4ffff", "a8c8dc")
    p.hover = 3
    biped(p, (6, 9, 4), ice, (2, 8, 2), clear, (2, 8, 2), skin, (5, 6, 5), skin, Eyes(1, 3, "ffffff", (1, 1), "2c78c0", mouth="6c9cc0"))
    p.box("body", (-3.5, -5, -2.5), (7, 4, 5), gold)
    p.box("body", (-3.5, -1, -2.4), (7, 1, 5), M("5c98c0"))
    for n in range(6):
        x = -2.5 + n
        p.part(f"skirt{n}", (x, 4, -1.6 if n % 2 else 1.6), (.2 if n % 2 == 0 else -.2, 0, (x) * -.08), "body", ("nod", n, 1))
        p.box(f"skirt{n}", (-1, 0, -.5), (2, 6, 1), clear if n % 2 else ice)
    p.box("head", (-3, -7, -3), (6, 3, 6), gold)
    p.box("head", (-.5, -5, -3.4), (1, 3, 1), gold)
    p.part("braid", (0, -2, 2.6), (.2, 0, 0), "head", ("sway", 0, 1))
    p.box("braid", (-1.5, -2, -.5), (3, 9, 2), clear)
    p.box("braid", (-1, 7, 0), (2, 3, 1), ice)
    for s, side in sides():
        p.part("helm_" + side, (s * 3, -5, 0), (-.2, 0, s * .35), "head")
        for n in range(3):
            p.box("helm_" + side, (-.5, -5 + n, -.5 + n * 1.2), (1, 5 - n, 1), clear)
        p.part("wing_" + side, (s * 1.6, 8.4, 2.4), (0, s * -.3, s * -.35), None, ("flap", 0 if s < 0 else PI, .7))
        p.box("wing_" + side, (-9 if s < 0 else 0, -1, 0), (9, 2, 1), gold)
        for n in range(6):
            long = 5 + n * 1.6
            p.box("wing_" + side, (s * (1.6 + n * 1.45) - .9, 0, .2 + n % 2 * .4), (2, round(long), 1), clear if n % 2 else ice)
        p.box("arm_" + side, (-1.5, -2, -1.5), (3, 3, 3), gold)
        p.box("leg_" + side, (-1.5, 4, -1.5), (3, 4, 3), gold)
    p.part("lance", (0, 6.6, 0), (1.2, 0, 0), "arm_r")
    p.box("lance", (-.5, -12, -.5), (1, 20, 1), gold)
    p.box("lance", (-1.5, -17, -.5), (3, 5, 1), ice)
    p.box("lance", (-.5, -20, -.5), (1, 3, 1), clear)


@pal
def glimmerseal(p):
    coat, belly, star, line = M("24305c", "3c4c84", "161e40"), M("7088b8", "90a8d4", "506898"), M("fff4b0", "ffffff").glow(), M("88b0f0").glow()
    p.part("body", (0, 18.5, -1), (-.18, 0, 0), None, ("nod", 0, .5))
    p.box("body", (-5, -5, -6), (10, 9, 9), coat)
    p.box("body", (-4, 3.4, -5), (8, 1, 8), belly)
    p.part("back", (0, .8, 2.6), (.1, 0, 0), "body", ("wave", 0, .7))
    p.box("back", (-4, -4, 0), (8, 7, 7), coat)
    p.part("rear", (0, .8, 6.4), (.12, 0, 0), "back", ("wave", 1, .9))
    p.box("rear", (-2.5, -3, 0), (5, 5, 5), coat)
    for s, side in sides():
        p.part("fluke_" + side, (s * 1, .4, 4.4), (0, s * .5, 0), "rear", ("twitch", s, 2))
        p.box("fluke_" + side, (-2, -.5, 0), (4, 1, 6), belly)
        p.part("fin_" + side, (s * 4.8, 20.4, -4), (0, s * -.3, s * .45), None, ("flap", 0 if s < 0 else PI, .3))
        p.box("fin_" + side, (-7 if s < 0 else 0, -.5, -2), (7, 1, 4), belly)
    # The Great Bear under its skin
    for n, (x, y, z) in enumerate(((5, -3, -4), (5, -1, -2), (5, -3.6, 0), (5, 0, 1), (5, 1.6, -4))):
        for s in (-1, 1):
            p.box("body", (s * x - .6 if s > 0 else -x - .4, y, z), (1, 1, 1), star)
    for a, b, c in ((-2.4, 0, 1), (-.4, -2, 1)):
        for s in (-1, 1):
            p.box("body", (4.4 if s > 0 else -5.2, a, b - 1), (1, 1, 2), line)
    for x, z in ((-3, -4), (0, -2), (2, -5), (3, 1), (-2, 1)):
        p.box("body", (x, -5.4, z), (1, 1, 1), star)
    p.box("back", (-4.3, -2, 2), (1, 1, 1), star)
    p.box("back", (3.4, -2, 4), (1, 1, 1), star)
    p.part("head", (0, 14.6, -6), anim=("look", 0, 1))
    p.box("head", (-4, -6, -5), (8, 7, 7), coat, Eyes(2, 3, "0c1024", (2, 2), "e8f4ff"))
    p.box("head", (-2.5, -2, -7), (5, 3, 3), belly)
    p.box("head", (-1, -2.6, -7.5), (2, 1, 1), M("10142c"))
    for s, side in sides():
        p.part("whisk_" + side, (s * 2.4, -.6, -6.4), (0, s * -.3, 0), "head", ("twitch", s, 3))
        p.box("whisk_" + side, (-4 if s < 0 else 0, -.5, 0), (4, 1, 1), M("c8dcf4"))
    p.box("head", (-.5, -6.6, -4), (1, 1, 1), star)
    p.part("moon", (0, -9.6, -1), (0, 0, .4), "head", ("spin_y", 0, 1))
    p.box("moon", (-2, -1, -.5), (1, 3, 1), star)
    p.box("moon", (-1, 1, -.5), (2, 1, 1), star)
    p.box("moon", (-1, -2, -.5), (2, 1, 1), star)


@pal
def runeglacier(p):
    ice, clear = M("8cc4e4", "d8f4ff", "5490b8").spots("e8fcff", .12), M("c0e8f8", "f0ffff", "88bcd8")
    stone, rune = M("5c6474", "7c8696", "40464f"), M("60e8ff", "d0fcff").glow()
    # The giant looks out of a block that is far too small for him
    p.part("body", (0, 12, 0), anim=("sway", 0, .3))
    p.box("body", (-8, -7, -6), (16, 13, 12), ice)
    p.box("body", (-6, -10, -4), (11, 3, 9), ice)
    p.box("body", (-9, -2, -4), (18, 6, 8), clear)
    for x, y, z, w, h, d in ((-6, -13, -2, 3, 4, 3), (2, -14, 0, 3, 5, 3), (6, -10, -3, 3, 4, 3), (-9, -9, 1, 3, 4, 3)):
        p.box("body", (x, y, z), (w, h, d), clear)
    p.box("body", (-5, -5, -6.6), (10, 9, 1), stone)
    for x in (-4, 1.4):
        p.box("body", (x, -2.6, -7.1), (3, 1, 1), rune)
    p.box("body", (-4.6, -4.4, -7.2), (9, 1, 1), stone)
    p.box("body", (-1, -2.4, -7.6), (2, 4, 1), stone)
    p.box("body", (-3, 2, -7), (6, 1, 1), M("2c323c"))
    for x, y in ((0, -8), (-1, -7), (1, -7), (0, -6)):
        p.box("body", (x - .5, y, -6.5 if y > -7.5 else -4.5), (1, 1, 1), rune)
    for s, side in sides():
        p.part("leg_" + side, (s * 4, 17.5, 0), anim=("leg", 0 if s < 0 else PI, .6))
        p.box("leg_" + side, (-2.5, 0, -2.5), (5, 6.5 and 6, 5), stone)
        p.box("leg_" + side, (-3, 4.5, -3.5), (6, 2, 7), ice)
        p.part("arm_" + side, (s * 9.6, 9, -1), (-.2, 0, -s * .15), None, ("arm", PI if s < 0 else 0, .7))
        p.box("arm_" + side, (-2, -2, -2), (4, 7, 4), stone)
        p.box("arm_" + side, (-.5, 0, -2.4), (1, 3, 1), rune)
        p.part("fist_" + side, (0, 5, 0), (-.25, 0, 0), "arm_" + side)
        p.box("fist_" + side, (-3, 0, -3), (6, 7, 6), ice)
        p.box("fist_" + side, (-2, 6.6, -2), (2, 2, 2), clear)
        p.box("fist_" + side, (1, 6.6, 0), (2, 2, 2), clear)


@pal
def borealis(p):
    fur, white, dark = M("38508c", "6484c4", "243464"), M("e8f4ff", "ffffff", "b8cce4"), M("182444", "28386c")
    hues = [M(c, h).glow() for c, h in (("50f0a0", "b0ffd8"), ("50d0e8", "b0f4ff"), ("7090ff", "b8c8ff"), ("b868f0", "e4b8ff"), ("f068b8", "ffb8e0"))]
    quad(p, (8, 8, 14), fur, (3, 10, 3), M("38508c").low("182444", 4), (8, 7, 7), fur, Eyes(1, 3, "b0ffd8", (2, 2), "28a878"), lift=4, snout=(4, 3, 4), snout_mat=white)
    p.box("head", (-1, .2, -11.6), (2, 1, 1), dark)
    ears(p, fur, 2.8, -4, -2, (3, 6, 2), .25)
    for side in "rl":
        p.box("ear_" + side, (-1, -5, -1.3), (2, 4, 1), hues[1])
    p.part("ruff", (0, 6, -5), (.4, 0, 0))
    p.box("ruff", (-5, -4, -3), (10, 9, 6), white)
    p.box("ruff", (-3.5, 4, -2.6), (7, 3, 4), white)
    for n, x in enumerate((-2, 0, 2)):
        p.box("body", (x - .5, -4.6, -5 + n), (1, 1, 11), hues[n])
    # Nine curtains of light instead of one tail
    for n in range(9):
        t = (n - 4) / 4
        last, pivot, rot = None, (t * 1.6, 7, 6.6), (.75 - abs(t) * .25, t * .75, 0)
        for k in range(3):
            name = f"tail{n}_{k}"
            p.part(name, pivot, rot, last, ("sway" if k else "nod", n * .7 + k, .7))
            w = (2, 4, 3)[k]
            p.box(name, (-.5, -w / 2, 0), (1, w, 8), hues[(n + k) % 5] if k or n % 2 == 0 else fur)
            last, pivot, rot = name, (0, 0, 7.6), (.12, t * -.1, 0)


# ---- Saffron Mesas ----
@pal
def dyedervish(p):
    skin, gold = M("9c6844", "b8845c", "7c4e30"), M("f0b838", "ffdc78", "b88420")
    hues = [M(c, h, l) for c, h, l in (("e85030", "ff7c58", "a83018"), ("f0a020", "ffc860", "b87010"), ("d83880", "f468a4", "98205c"), ("3098b0", "58c4d8", "1c6c80"), ("7c48b8", "a474dc", "542c84"))]
    p.part("body", (0, 12, 0), anim=("spin_y", 0, 1.6))
    p.box("body", (-3, -6, -2), (6, 7, 4), hues[0])
    p.box("body", (-3.5, 0, -2.5), (7, 2, 5), gold)
    # The skirt is a wheel of cloths
    for n in range(10):
        a = n * PI / 5
        name = f"cloth{n}"
        p.part(name, (2.4 * math.sin(a), 1.4, 2.4 * math.cos(a)), (.85 + n % 2 * .2, 0, 0), None, None) if False else None
        p.part(name + "h", (0, 1.6, 0), (0, a, 0), "body")
        p.part(name, (0, 0, 2), (.62 + n % 2 * .16, 0, 0), name + "h", ("nod", n, 1.4))
        p.box(name, (-2, 0, -.5), (4, 9, 1), hues[n % 5])
        p.box(name, (-2, 8.6, -.6), (4, 1, 1), gold)
    p.part("leg_r", (0, 13, 0), anim=("leg", 0, .4))
    p.box("leg_r", (-1, 0, -1), (2, 10, 2), skin)
    p.box("leg_r", (-1.5, 9.4, -3), (3, 2, 5), gold)
    p.part("head", (0, 5.6, 0), (.05, 0, .12), None, ("look", 0, 1))
    p.box("head", (-2.5, -5, -2.5), (5, 5, 5), skin, Eyes(1, 2, "ffffff", (1, 1), "38201c"))
    p.box("head", (-3, -2.4, -3), (6, 3, 2), hues[3])
    p.box("head", (-2, -11, -2), (4, 7, 4), M("b87848", "d49868", "8c5630"))
    p.box("head", (-3, -5.6, -3), (6, 2, 6), hues[1])
    for s, side in sides():
        p.part("arm_" + side, (s * 3, -5, 0), (0, 0, -s * 1.25), "body", ("twitch", s, 1))
        p.box("arm_" + side, (-1, 0, -1), (2, 9, 2), skin)
        p.box("arm_" + side, (-1.5, 0, -1.5), (3, 3, 3), hues[2])
        for n in range(2):
            p.part(f"scarf_{side}{n}", (0, 7.6 + n, 0), (-.9 + n * .6, 0, s * 1.2), "arm_" + side, ("nod", n * 2 + s, 2.4))
            p.box(f"scarf_{side}{n}", (-1, 0, -.5), (2, 9, 1), hues[(n * 2 + (s > 0)) % 5])


@pal
def vulturoyal(p):
    p.hover = 5
    dark, cloak, fur, skin, gold = M("382c30", "544248", "241c20"), M("a82038", "cc3c54", "701424"), M("f4f0e4", "ffffff", "d0c8b4").spots("28202c", .12), M("d88c80", "f0b0a4", "b06458"), M("f4c440", "ffe890", "b88c20")
    p.part("body", (0, 14, 1), (-.45, 0, 0), None, ("nod", 0, .6))
    p.box("body", (-4, -4, -5), (8, 8, 11), dark)
    p.part("cape", (0, -4, -3), (.12, 0, 0), "body", ("nod", 1, .8))
    p.box("cape", (-5, -1, 0), (10, 1, 13), cloak)
    p.box("cape", (-6, -.6, 11), (12, 2, 2), fur)
    p.box("body", (-5, -5, -6), (10, 4, 3), fur)
    for s, side in sides():
        p.part("neck_" + side, (s * 2.4, 10, -4.6), (.55, s * -.25, s * .4), None, ("nod", s, .9))
        p.box("neck_" + side, (-1, -8, -1), (2, 9, 2), skin)
        name = "head" if s < 0 else "head_l"
        p.part(name, (0, -7.4, 0), (-.5, s * .1, -s * .3), "neck_" + side, ("look", 0, .8))
        p.box(name, (-2, -4, -3), (4, 4, 5), skin, Eyes(0, 1, "ffe860", (1, 1), "301018"))
        p.box(name, (-1, -2.4, -6), (2, 2, 3), M("e8b048", "ffd880"))
        p.box(name, (-.5, -.6, -6.4), (1, 2, 1), M("e8b048"))
        p.box(name, (-2.5, -5, -2.5), (5, 1, 5), gold)
        for x in (-2.5, -.5, 1.5):
            p.box(name, (x, -7 if x == -.5 else -6, -2.5), (1, 2, 1), gold)
            p.box(name, (x, -6, 1.5), (1, 1, 1), gold)
        p.box("neck_" + side, (-1.5, -1, -1.5), (3, 2, 3), fur)
        p.part("leg_" + side, (s * 2, 18, 3), (.4, 0, 0), None, ("leg", 0 if s < 0 else PI, .5))
        p.box("leg_" + side, (-.5, 0, -.5), (1, 5, 1), skin)
        p.box("leg_" + side, (-1.5, 4.4, -2.5), (3, 1, 3), skin)
    wings(p, dark, 3.6, 11.6, 1, (9, 1, 8), -.15, ((8, 1, 6), M("241c20", "382c30").outer("6c5860", 2)), .5)
    p.part("tail", (0, 16, 6), (-.1, 0, 0), None, ("sway", 0, .8))
    p.box("tail", (-2.5, -.5, 0), (5, 1, 6), dark)


@pal
def stackskull(p):
    bone, dark = M("e0d4b8", "f8f0d8", "b0a284").spots("c4b48c", .08), M("2c2420", "3c322c")
    hues = [M(c).glow() for c in ("ff9838", "ffcc40", "58d8c0", "ff5c58")]
    last = None
    y = 24
    # Each of them hops on the one below
    for n, (w, h, d, turn) in enumerate(((11, 8, 10, 0), (9, 7, 8, .3), (8, 6, 7, -.35), (7, 6, 6, .15))):
        name = "body" if n == 0 else "head" if n == 3 else f"skull{n}"
        y -= h
        p.part(name, (0, y + h if n == 0 else 0, 0) if n == 0 else (0, -last[1] - .2, 0), (0, turn, 0), last[0] if last else None, ("pulse", n * 1.4, 1.5) if n < 3 else ("look", 0, 1))
        p.box(name, (-w / 2, -h, -d / 2), (w, h - 2, d), bone)
        p.box(name, (-w / 2 + 1, -2, -d / 2), (w - 2, 2, d - 1), bone)
        for s in (-1, 1):
            p.box(name, (s * w * .24 - 1.5, -h + 1.6, -d / 2 - .4), (3, 3, 1), dark)
            p.box(name, (s * w * .24 - .5, -h + 2.6, -d / 2 - .8), (1, 1, 1), hues[n])
        p.box(name, (-.5, -3.4, -d / 2 - .4), (1, 1, 1), dark)
        for k in range(int(w / 2) - 1):
            p.box(name, (-w / 2 + 1.6 + k * 2, -1.6, -d / 2 - .4), (1, 1, 1), dark)
        last = (name, h)
    horns(p, M("8c6c4c", "b08c64"), 3, -5, 0, (2, 4, 2), .9, 0, (1, 4, 1, -.3, M("5c4430", "785a40")))
    p.box("head", (-1, -8, -1), (2, 2, 2), hues[0])
    p.box("head", (-.5, -10, -.5), (1, 2, 1), hues[1])


@pal
def spicewyrm(p):
    scale, belly, spice = M("c4662c", "e4904c", "8c4018").spots("f0b848", .12), M("f0c878", "ffe4a8", "c09048"), M("ffb028", "fff080").glow()
    red = M("a82820", "d04838", "70140f")
    snake(p, [scale, scale, scale, red], (8, 7, 6, 4, 3), (7, 7, 7, 6, 6), (8, 6, 9), scale, Eyes(1, 2, "fff080", (2, 1), "d03818"), bend=.5)
    p.box("head", (-3, 2, -8.4), (6, 2, 8), belly)
    p.box("head", (-3, -1, -11), (6, 3, 3), scale)
    p.box("head", (-2, 1.6, -11.4), (1, 2, 1), M("fffbe8"))
    p.box("head", (1, 1.6, -11.4), (1, 2, 1), M("fffbe8"))
    p.box("neck", (-3, 2.6, -5), (6, 2, 6), belly)
    # A bag of spices under the throat
    p.part("gland", (0, 4, -3), (0, 0, 0), "neck", ("pulse", 0, 3))
    p.box("gland", (-3, 0, -2), (6, 4, 5), spice)
    for s, side in sides():
        p.part("frill_" + side, (s * 3.6, -1, -2), (0, s * -.7, s * -.2), "head", ("flap", 0 if s < 0 else PI, .3))
        for n in range(3):
            p.box("frill_" + side, (-7 + n if s < 0 else 0, -5 + n * 3, 0), (7 - n, 2, 1), red if n % 2 == 0 else spice)
        p.box("frill_" + side, (-4 if s < 0 else 0, -4, .2), (4, 8, 1), red)
        p.part("horn_" + side, (s * 2.4, -2.8, -1.4), (-1.1, 0, s * .3), "head")
        p.box("horn_" + side, (-1, -6, -1), (2, 6, 2), M("5c3820", "7c5030"))
        p.box("horn_" + side, (-.5, -9, -.5), (1, 3, 1), M("e8d0a0"))
        # Two arms, like every lindworm
        p.part("arm_" + side, (s * 4, 18.4, -9), (.2, 0, -s * .7), None, ("leg", 0 if s < 0 else PI, 1))
        p.box("arm_" + side, (-1.5, 0, -1.5), (3, 6, 3), scale)
        p.box("arm_" + side, (-2, 5, -3.5), (4, 2, 5), red)
    for n in range(4):
        p.box(f"seg{n}", (-.5, -(8, 7, 6, 4)[n] / 2 - 2, 1), (1, 3, 4), spice if n % 2 else red)
    for n, (x, y, z) in enumerate(((-2, 13, -23), (2, 11, -25), (0, 15, -26))):
        p.part(f"dust{n}", (x, y, z), anim=("spin", n, 2))
        p.box(f"dust{n}", (-1, -1, -1), (2, 2, 2), spice)


@pal
def caravanghost(p):
    p.hover = 3
    ghost, pale, dark = M("c8a878", "ecd4a8", "98784c"), M("f0e4c8", "fffaea", "c8b48c"), M("5c4430", "7c6044", "3c2c1c")
    eye = M("58f0d8", "c8fff4").glow()
    cloth = [M(c, h) for c, h in (("a83058", "cc5078"), ("2c7c8c", "4ca4b4"), ("d89028", "f4b850"))]
    # Three humps, three necks, one ghost
    p.part("body", (0, 12, 1), anim=("nod", 0, .4))
    p.box("body", (-5, -4, -11), (10, 8, 22), ghost)
    for n, z in enumerate((-9, -2.5, 4)):
        p.box("body", (-3.5, -8, z), (7, 4, 5), ghost)
        p.box("body", (-2, -10, z + 1), (4, 2, 3), pale)
        p.box("body", (-5.6, -4.6, z), (11, 6, 4), cloth[n])
        p.box("body", (-5.8, 1, z), (12, 1, 4), M("f4d060", "fff0a0"))
    for n in range(8):
        x, z = (-3.6 if n % 2 else 3.6), -9 + n // 2 * 6
        p.part(f"wisp{n}", (x, 15.4, z + 1), (.2, 0, 0), None, ("sway", n * 1.1, 1))
        p.box(f"wisp{n}", (-1.5, 0, -1.5), (3, 5, 3), ghost)
        p.box(f"wisp{n}", (-1, 5, -1), (2, 3, 2), pale)
    for n, (x, turn, lift) in enumerate(((0, 0, 0), (-4, .55, 3), (4, -.55, 3))):
        tag = "" if n == 0 else str(n)
        p.part("neck" + tag, (x * .8, 10 + lift * .3, -9), (.75 - lift * .08, turn, 0), None, ("nod", n * 2, .7))
        p.box("neck" + tag, (-1.5, -9, -1.5), (3, 11, 4), ghost)
        p.part("head" + tag, (0, -8.4, 0), (-.75 + lift * .08, 0, 0), "neck" + tag, ("look", 0, .8))
        p.box("head" + tag, (-2, -4, -4), (4, 4, 6), ghost)
        p.box("head" + tag, (-1.5, -3, -8), (3, 3, 4), pale)
        for s in (-1, 1):
            p.box("head" + tag, (1.3 if s > 0 else -2.3, -3.4, -3), (1, 1, 2), eye)
            p.box("head" + tag, (1 if s > 0 else -2, -6, .4), (1, 2, 1), ghost)
        p.box("head" + tag, (-2.2, -2, -5), (4.4 and 4, 1, 1), cloth[n])
        p.box("neck" + tag, (-2, -3, -2), (4, 2, 5), cloth[n])
        p.part("bell" + tag, (0, -1, -2), (-.6, 0, 0), "neck" + tag, ("sway", n, 2))
        p.box("bell" + tag, (-1, 0, -1), (2, 3, 2), M("f4d060", "fff0a0"))
    for s, side in sides():
        p.part("chest_" + side, (s * 6.4, 12, 1), (0, 0, -s * .1), None, ("twitch", s, 1))
        p.box("chest_" + side, (-1.5, -2, -5), (3, 6, 5), dark)
        p.box("chest_" + side, (-2 if s < 0 else 1, 0, -3), (1, 2, 1), M("f4d060"))
        p.box("chest_" + side, (-1.5, -1, 1), (3, 4, 5), pale)
    p.part("lamp", (0, 1.4, 10), (.5, 0, 0), None, ("sway", 0, 1))
    p.box("lamp", (-.5, -6, -.5), (1, 8, 1), dark)
    p.box("lamp", (-1.5, -9, -1.5), (3, 3, 3), eye)
