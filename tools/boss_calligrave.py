"""Calligrave, the Unwritten King: a paper tower with a crown and a fan of sheets, that folds itself into a crane, a crab and a blade.

About 5 pixels are one block in the game. The three other forms wait inside the tower, so small that nobody sees them.
Everything is measured from the floor, so no animation has to be put on the ground.
"""
import math
import random

from beast_anims import plus, shake
from boss_models import SIDES
from pal_kit import Mat as M, Pal
from story_kit import STARS, add, common, cracked, cracks

PI = math.pi
# So small are the forms while he is a tower.
SMALL = 0.12
# How big they are when he is one of them.
SIZES = {"crane": 1.4, "crab": 1.15, "blade": 1.15}
MIDDLE = 26

PAPER = M("bdb9ae", "dedad0", "8f8c84").stripes("a9a59b", 1, 4).spots("cdc9be", 0.08, 2)
SHEET = M("d2cec3", "e8e5db", "a6a299").stripes("b3afa5", 1, 5).spots("dedad0", 0.06, 2)
FOLD = M("98958d", "b5b1a7", "706d67").stripes("868279", 0, 4)
INK = M("26252c", "36353e", "18171c").spots("302f38", 0.2, 2)
GREY = M("4e4d54", "605f66", "38373d").stripes("424147", 1, 5)
RED = M("a63428", "c4483a", "7c241c").spots("b84032", 0.15, 2)
GOLD = M("b08a48", "d0aa62", "84642e")
EDGE = M("f4f8ff", "ffffff", "dce8f8").glow()
EYE = M(STARS[0], STARS[1], STARS[2]).glow()


def calligrave():
    p = Pal("calligrave")
    p.part("body", (0, 24, 0), (0, 0, 0), None, ("nod", 0, 0.12))
    p.part("king", (0, -MIDDLE, 0), (0, 0, 0), "body")
    king(p)
    crane(p)
    crab(p)
    blade(p)
    p.paint()
    return p


def king(p):
    star = cracked(PAPER, 0.045)
    p.part("core", (0, 0, 0), (0, 0, 0), "king")
    p.box("core", (-8, MIDDLE - 19.5, -7), (16, 19, 14), INK)
    # Slabs of paper that turn against each other, with a dark gap below each.
    for n, wide in enumerate((32, 29, 26, 24, 22)):
        p.part(f"step{n}", (0, MIDDLE - 4 * n, 0), (0, (0.05, -0.07, 0.06, -0.05, 0.03)[n], 0), "king", ("wave", n * 1.1, 0.35))
        p.box(f"step{n}", (-wide / 2, -3, -wide / 2 + 1), (wide, 3, wide - 2), SHEET if n % 2 else PAPER)
        if n < 4:
            p.box(f"step{n}", (-wide / 2 + 4, -4, -wide / 2 + 5), (wide - 8, 1, wide - 10), INK)
    p.part("shaft", (0, MIDDLE - 19, 0), (0, 0, 0), "king", ("nod", 1, 0.3))
    p.box("shaft", (-9, -27, -6), (18, 27, 13), star)
    p.box("shaft", (-6.5, -27, -8.5), (13, 27, 18), star)
    p.box("shaft", (-11, -2.6, -10), (22, 2, 21), SHEET)
    p.box("shaft", (-10, -29, -9.5), (20, 2, 20), SHEET)
    # The door, with three red panels.
    p.box("shaft", (-4, -24, -9.3), (8, 22, 1), INK)
    for y in (-22, -15.5, -9):
        p.box("shaft", (-2.5, y, -10), (5, 5, 1), RED)
    p.part("head", (0, -29, 0), (0, 0, 0), "shaft", ("look", 0, 1))
    p.box("head", (-6.5, -14, -6.5), (13, 14, 13), PAPER)
    p.box("head", (-1.5, -11.5, -7.1), (3, 9, 1), INK)
    p.box("head", (-0.5, -9.5, -7.6), (1, 4, 1), EYE)
    p.box("head", (-8, -18, -8), (16, 4, 16), INK)
    for x, z, high in ((-8, -8, 6), (-1.5, -8, 9), (5, -8, 6), (-8, -1.5, 7), (5, -1.5, 7), (-8, 5, 5), (-1.5, 5, 7), (5, 5, 5)):
        p.box("head", (x, -18 - high, z), (3, high, 3), INK)
    # The fan: long sheets with a blot of ink, shorter ones between them, and dark ones at the ends.
    rng = random.Random(4)
    for n in range(-4, 5):
        side = "" if n == 0 else "_r" if n < 0 else "_l"
        name = f"fan{side}{abs(n)}"
        p.part(name, (0, -30, 8), (-0.08, 0, n * 0.44), "shaft", ("nod", n, 0.5))
        p.box(name, (-5, -40, 0), (10, 34, 1), SHEET)
        p.box(name, (-2.5, -37, -0.6), (5, 4, 1), INK)
        p.part(f"tip{side}{abs(n)}", (0, -40, 0.5), (0.25, 0, rng.uniform(-0.25, 0.25)), name, ("dangle", n * 1.7, 0.7))
        p.box(f"tip{side}{abs(n)}", (-6.5, -11, 0), (13, 11, 1), GREY)
        if n:
            q = f"half{side}{abs(n)}"
            p.part(q, (0, -29, 6), (0.02, 0, (n - 0.5 * (1 if n > 0 else -1)) * 0.44), "shaft", ("nod", n + 2, 0.6))
            p.box(q, (-3.5, -25, 0), (7, 20, 1), FOLD)
    for side, s in SIDES:
        a = p.part("arm_" + side, (s * 10, -23, 0), (-0.25, 0, -s * 0.75), "shaft", ("arm", 0 if s < 0 else PI, 0.4))
        p.box(a, (-4.5, -4, -4.5), (9, 17, 9), PAPER)
        q = p.part("cuff_" + side, (s * 3, -4, 0), (0.15, 0, -s * 0.5), a, ("twitch", s, 0.8))
        p.box(q, (-6.5, -1, -7), (13, 1, 14), SHEET)
        f = p.part(f"arm_{side}_fore", (0, 13, 0), (-0.5, 0, s * 0.35), a)
        p.box(f, (-6, -2, -6), (12, 15, 12), cracked(SHEET, 0.03))
        h = p.part("hand_" + side, (0, 13, 0), (-0.15, 0, s * 0.2), f)
        p.box(h, (-5, 0, -4), (10, 5, 8), INK)
        for n, x in enumerate((-4, 0, 4)):
            c = p.part(f"finger{n}_{side}", (x, 4, -2), (0.15, 0, -x * 0.05), h)
            p.box(c, (-1.5, 0, -0.5), (3, 9, 1), SHEET)
    # What he writes with.
    b = p.part("brush", (0, 4, -4), (0.8, 0, 0.25), "hand_l")
    p.box(b, (-1.5, -46, -1.5), (3, 48, 3), INK)
    p.box(b, (-2, 2, -2), (4, 6, 4), GOLD)
    p.box(b, (-2.5, 8, -2.5), (5, 4, 5), PAPER)
    p.box(b, (-1.5, 12, -1.5), (3, 4, 3), INK)
    # Loose pages float around him.
    for n in range(9):
        turn, far, up = n * 2.4, 21 + n % 3 * 4, -2 - n * 5.2
        q = p.part(f"page{n}", (math.sin(turn) * far, up, 3 + math.cos(turn) * far * 0.7), (rng.uniform(-1, 1), turn, rng.uniform(-0.6, 0.6)), "king", ("dangle", n * 1.3, 2.2))
        p.box(q, (-4, -0.5, -3), (8, 1, 6), GREY if n % 3 == 0 else SHEET)
    # At half health the cosmos shows through.
    r = p.part("rage_shaft", (0, 0, 0), (0, 0, 0), "shaft")
    p.box(r, (-9.4, -23, -4), (19, 8, 9), cracks())
    p.box(r, (4.4, -14, -9), (3, 10, 19), cracks())
    p.box(r, (-8, -11, -9), (3, 7, 19), cracks())
    p.box(p.part("rage_head", (0, 0, 0), (0, 0, 0), "head"), (-7, -7, -3), (14, 5, 8), cracks())
    for side, s in SIDES:
        p.box(p.part("rage_arm_" + side, (0, 0, 0), (0, 0, 0), f"arm_{side}_fore"), (-6.5, 3, -6.5), (13, 5, 13), cracks())
    for n, wide in ((1, 29), (3, 24)):
        p.box(p.part(f"rage_step{n}", (0, 0, 0), (0, 0, 0), f"step{n}"), (-wide / 2 - 0.4, -2.6, -4), (wide + 1, 2, 9), cracks())


def crane(p):
    p.part("crane", (0, -MIDDLE, 0), (0, 0, 0), "body", scale=SMALL)
    white = M("dcd8cd", "f0ede4", "aca89e").stripes("c4c0b5", 2, 6).spots("e6e3d9", 0.06, 2)
    p.box("crane", (-4.5, -3, -10), (9, 7, 20), cracked(white, 0.03))
    p.box("crane", (-2.5, -5, -8), (5, 2, 16), SHEET)
    p.box("crane", (-3, 4, -6), (6, 2, 13), FOLD)
    p.part("neck0", (0, -1, -8), (0.75, 0, 0), "crane", ("nod", 0, 0.6))
    p.box("neck0", (-2.5, -15, -3), (5, 17, 6), white)
    p.part("neck1", (0, -14, 0), (-0.45, 0, 0), "neck0", ("nod", 1, 0.6))
    p.box("neck1", (-2, -13, -2), (4, 14, 4), white)
    p.part("bill", (0, -12, 0), (0.15, 0, 0), "neck1")
    p.box("bill", (-2.5, -4, -6), (5, 5, 8), white)
    p.box("bill", (-1.5, -5, -4), (3, 1, 6), RED)
    p.box("bill", (-1, -2, -16), (2, 2, 10), INK)
    for x in (-2.8, 1.8):
        p.box("bill", (x, -3, -4), (1, 1, 2), EYE)
    p.part("train0", (0, -1, 9), (0.5, 0, 0), "crane", ("nod", 2, 0.8))
    p.box("train0", (-4, -1, 0), (8, 2, 14), white)
    p.part("train1", (0, 0, 13), (0.3, 0, 0), "train0", ("nod", 3, 0.8))
    p.box("train1", (-2.5, -0.5, 0), (5, 1, 12), GREY)
    for side, s in SIDES:
        parent, x = "crane", s * 4
        for n, (long, deep) in enumerate(((15, 22), (12, 16), (10, 10))):
            w = p.part(f"wing_{side}{n}", (x, -2 if n == 0 else 0, 0 if n == 0 else 2), (0, 0, s * (-0.12 if n == 0 else 0.1)), parent, ("flap", n, 0.3))
            p.box(w, (-long if s < 0 else 0, -0.5, -deep / 2), (long, 1, deep), GREY if n == 2 else white)
            if n < 2:
                p.box(w, (-long if s < 0 else 0, -1, -deep / 2), (long, 1, 3), FOLD)
            parent, x = w, s * long
        p.box(p.part("shank_" + side, (s * 2.5, 4, 4), (0.9, 0, 0), "crane", ("dangle", s, 0.6)), (-0.5, 0, -0.5), (1, 14, 1), INK)
    r = p.part("rage_crane", (0, 0, 0), (0, 0, 0), "crane")
    p.box(r, (-5, -2, -4), (10, 4, 9), cracks())


def crab(p):
    p.part("crab", (0, -MIDDLE + 7.5, 0), (0, 0, 0), "body", scale=SMALL)
    shell = M("a9a59b", "cbc7bc", "7d7a73").stripes("95918a", 0, 6).spots("bdb9ae", 0.08, 2)
    p.box("crab", (-17, -4, -11), (34, 7, 23), cracked(shell, 0.035))
    p.box("crab", (-13, -9, -8), (26, 5, 18), SHEET)
    p.box("crab", (-8, -13, -4), (16, 4, 11), PAPER)
    p.box("crab", (-12, 3, -8), (24, 3, 17), GREY)
    p.box("crab", (-5, -1, -11.7), (10, 3, 1), INK)
    for x in (-3, 0, 3):
        p.box("crab", (x - 0.5, 2, -11.9), (1, 2, 1), SHEET)
    # The crown stays.
    for x in (-7, -2, 3):
        p.box("crab", (x, -17 - (x == -2) * 2, -1), (4, 4 + (x == -2) * 2, 4), INK)
    for side, s in SIDES:
        e = p.part("stalk_" + side, (s * 5, -8, -8), (0.25, 0, s * 0.2), "crab", ("twitch", s, 1))
        p.box(e, (-1, -7, -1), (2, 7, 2), FOLD)
        p.box(e, (-1.5, -10, -1.5), (3, 3, 3), EYE)
        a = p.part("elbow_" + side, (s * 15, -1, -8), (0, s * -0.5, 0), "crab", ("twitch", 1 + s, 0.5))
        p.box(a, (-3.5, -3.5, -14), (7, 7, 15), FOLD)
        c = p.part("pincer_" + side, (0, 0, -13), (0, s * 0.75, 0), a)
        p.box(c, (-5.5, -5, -13), (11, 10, 14), cracked(SHEET, 0.03))
        for name, x, turn in (("inner", -s * 3, s * 0.2), ("outer", s * 3, -s * 0.12)):
            f = p.part(f"{name}_{side}", (x, 0, -12), (0, turn, 0), c)
            p.box(f, (-2.5, -4, -13), (5, 8, 14), PAPER if name == "outer" else FOLD)
            p.box(f, (-1.5, -2.5, -18), (3, 5, 5), INK)
        for n in range(3):
            t = p.part(f"thigh_{side}{n}", (s * 15, 0, -3 + 6 * n), (0, s * (0.55 - 0.55 * n), s * -0.45), "crab")
            p.box(t, (-15 if s < 0 else 0, -1.5, -1.5), (15, 3, 3), FOLD)
            k = p.part(f"shank_{side}{n}", (s * 14, 0, 0), (0, 0, s * 0.22), t)
            p.box(k, (-1, -1, -1.5), (2, 24, 3), GREY)
    r = p.part("rage_crab", (0, 0, 0), (0, 0, 0), "crab")
    p.box(r, (-17.4, -3, -5), (35, 4, 9), cracks())
    p.box(r, (-9, -9.4, -8.4), (6, 5, 19), cracks())


def blade(p):
    # Upright, its edge to the front.
    p.part("blade", (0, -MIDDLE, 0), (0, 0, 0), "body", scale=SMALL)
    wrap = M("7c241c", "9a3024", "541812").stripes("26252c", 1, 4, 2)
    p.box("blade", (-2, -6, -2.5), (4, 18, 5), wrap)
    p.box("blade", (-2.5, 12, -3), (5, 3, 6), GOLD)
    p.box("blade", (-3.5, -9, -7.5), (7, 3, 15), GOLD)
    p.box("blade", (-5, -10, -5), (10, 1, 10), INK)
    steel = M("c6c2b8", "e0ddd3", "9a968d").stripes("aca89e", 1, 7).spots("d6d3c8", 0.08, 2)
    parent, y = "blade", -10
    for n, (long, deep) in enumerate(((22, 11), (19, 10), (15, 8))):
        q = p.part(f"steel{n}", (0, y, 0), (0, 0, 0), parent)
        p.box(q, (-1.5, -long, -deep / 2 + 1), (3, long, deep - 1), cracked(steel, 0.04) if n < 2 else steel)
        p.box(q, (-0.5, -long, -deep / 2), (1, long, 1), EDGE)
        parent, y = q, -long
    p.box("steel2", (-1, -20, -1.5), (2, 5, 5), steel)
    p.box("steel2", (-0.5, -23, 0), (1, 3, 3), EDGE)
    # The crown is its guard, and the fan flutters behind it.
    for n in range(4):
        t = p.part(f"strip{n}", (0, -9, 6), (-0.5 - n * 0.35, (n % 2 - 0.5) * 0.7, 0), "blade", ("dangle", n * 1.4, 1.2))
        p.box(t, (-2, -20 + 2 * n, 0), (4, 20 - 2 * n, 1), SHEET if n % 2 else GREY)
    r = p.part("rage_blade", (0, 0, 0), (0, 0, 0), "steel0")
    p.box(r, (-2, -17, -3), (4, 9, 6), cracks())


def paper_copy():
    """A figure cut out of paper with his outline, about four blocks tall."""
    p = Pal("paper_copy")
    side = M("e4e0d6", "f2efe7", "bab6ab").stripes("ccc8bd", 1, 6)
    p.part("body", (0, 24, 0), (0, 0, 0), None, ("sway", 0, 0.5))
    p.box("body", (-9, -4, -0.5), (18, 4, 1), side)
    p.box("body", (-7, -8, -0.5), (14, 4, 1), GREY)
    p.part("trunk", (0, -8, 0), (0, 0, 0), "body", ("nod", 0, 1.4))
    p.box("trunk", (-5, -17, -0.5), (10, 17, 1), cracked(side, 0.05))
    p.box("trunk", (-2, -14, -1), (4, 14, 1), INK)
    for y in (-12, -7):
        p.box("trunk", (-1, y, -1.4), (2, 3, 1), RED)
    p.part("head", (0, -17, 0), (0, 0, 0), "trunk", ("twitch", 1, 1.6))
    p.box("head", (-4, -8, -0.5), (8, 8, 1), side)
    p.box("head", (-0.5, -6, -1), (1, 4, 1), EYE)
    p.box("head", (-5, -11, -0.5), (10, 3, 1), INK)
    for x, high in ((-5, 3), (-1, 5), (3, 3)):
        p.box("head", (x, -11 - high, -0.5), (2, high, 1), INK)
    for name, s in SIDES:
        for n in range(3):
            f = p.part(f"fan_{name}{n}", (s * 2, -14, 0.6), (0, 0, s * (0.55 + 0.5 * n)), "trunk", ("twitch", n + s, 0.8))
            p.box(f, (-2, -20 + 2 * n, 0), (4, 16 - 2 * n, 1), side if n % 2 else GREY)
        a = p.part("arm_" + name, (s * 5, -14, 0), (-0.3, 0, -s * 0.9), "trunk", ("arm", 0, 1.2))
        p.box(a, (-2, 0, -0.5), (4, 13, 1), side)
        p.box(a, (-1, 13, -0.5), (2, 5, 1), INK)
    p.paint()
    return p


# ---- animations ----
B = "calligrave"
FAN = lambda k: {**{f"fan_*{n}": f"0 0 {-0.1 * k * n:g}" for n in range(1, 5)}, **{f"half_*{n}": f"0 0 {-0.1 * k * (n - 0.5):g}" for n in range(1, 5)}}
BACK = lambda k: {**{f"fan{n}": f"{-k:g} 0 {z:g}" for n, z in ((0, 0),)}, **{f"fan_*{n}": f"{-k:g} 0 {0.03 * n:g}" for n in range(1, 5)}, **{f"half_*{n}": f"{-k:g} 0 0" for n in range(1, 5)}}
SPLIT = lambda k: {f"step{n}": f"0 {k * (-1) ** n:g} 0" for n in range(5)}
GRIP = lambda k: {f"finger{n}_*": f"{k:g} 0 0" for n in range(3)}
# The loose pages lie around him, and nothing sticks out of the pile.
FLAT = {**{f"pos:page{n}": f"0 {27 + 5.2 * n:.1f} 0" for n in range(9)}, **{f"scale:{n}": ".05 .05 .05" for n in SIZES}}
HOLD = plus(FAN(-2), SPLIT(0.15), {"shaft": ".12 0 0", "head": ".3 0 0", "arm_*": "-.5 0 -.35", "arm_*_fore": "-.7 0 0", "scale:shaft": "1.03 .9 1.03"})
SHOUT = plus(FAN(1), SPLIT(-0.5), GRIP(-0.4), {"shaft": "-.14 0 0", "head": "-.3 0 0", "arm_*": "-.2 0 .95", "arm_*_fore": "-.3 0 .2", "scale:shaft": "1 1.08 1"})
# Folds over at the waist, so that the head hangs in front of the players.
SLUMP = plus(FLAT, FAN(-2.2), SPLIT(0.25), {"shaft": "1.66 0 0", "head": ".25 0 0", "pos:shaft": "0 2 -4", "arm_*": ".1 0 .55", "arm_*_fore": ".1 0 .5", "scale:step4": "1 .8 1"})
HURT = plus(FAN(0.8), SPLIT(0.4), {"shaft": "-.2 .15 .1", "head": "-.3 .2 .1", "arm_*": "-.3 0 .6"})
FALLEN = plus(FLAT, BACK(1.45), SPLIT(0.9), {"shaft": "0 .3 0", "scale:shaft": "1.35 .22 1.35", "pos:shaft": "0 8 0", "head": ".2 .5 .25", "arm_*": "-.1 0 .65", "scale:step2": "1.1 .6 1.1", "scale:step3": "1.15 .5 1.15", "scale:step4": "1.2 .5 1.2"})
# A pile of paper that somebody has laid down there.
CURLED = plus(FLAT, FAN(-4.4), {"scale:shaft": "1 .3 1", "head": ".1 0 0", "pos:head": "0 6 0", "arm_*": ".1 0 -.65", "arm_*_fore": ".4 0 -.3"})
common(B, HOLD, SHOUT, SLUMP, HURT, FALLEN, CURLED, parts=("head", "fan_*2", "fan_*4"), ground=None, sink=18)


def sizes(name, x=1.0, others=0.05):
    """One form in its full size, or thin as a sheet seen from its edge. The others vanish."""
    size = SIZES[name] / SMALL
    return {**{"scale:" + n: f"{others} {others} {others}" for n in SIZES}, "scale:" + name: f"{size * x:.3f} {size:.3f} {size:.3f}"}


def form(name, *poses):
    """He is something else: the tower is folded up inside it."""
    return plus({"scale:king": ".02 .02 .02", **sizes(name)}, *poses)


def become(name, pose, at=0):
    """A sheet folds: first flat, then narrow, then open again as something else. Takes 16 ticks."""
    return [(str(at), {} if at == 0 else plus(FAN(-1))), (str(at + 6), plus(FAN(-4), {"scale:king": "1.05 .75 .4", "king": "0 .4 0"})),
            (f"{at + 10}!", {"scale:king": ".08 .6 .05", "king": "0 1.5 0", **sizes(name, 0.06)}), (f"{at + 16}*", form(name, pose))]


def again(name, pose, end):
    """And back, in the last 14 ticks."""
    return [(str(end - 14), form(name, pose)), (f"{end - 9}!", {"scale:king": ".08 .6 .05", "king": "0 -1.5 0", **sizes(name, 0.06)}),
            (str(end - 4), plus(FAN(-3), {"scale:king": "1.05 .8 .5", "king": "0 -.3 0"})), (f"{end}*", {})]


# ---- the tower ----
DIP = plus(FAN(-0.6), {"shaft": ".1 -.25 0", "head": ".2 .2 0", "arm_l": "-.6 0 .5", "arm_l_fore": "-1.0 0 0", "brush": ".6 0 0", "arm_r": "-.4 0 0"})
WRITE = lambda s: plus(FAN(0.6), {"shaft": f"-.06 {0.35 * s:g} 0", "head": f"-.1 {-0.3 * s:g} 0", "arm_l": f"-1.7 {0.5 * s:g} .8", "arm_l_fore": "-.3 0 0", "brush": f"-.9 0 {0.5 * s:g}", "arm_r": "-.2 0 .5"})
add(B, "ink", 76, ("0", {}), ("14", DIP), ("20!", WRITE(1)), ("27", DIP), ("33!", WRITE(-1)), ("40", DIP), ("46!", WRITE(1)), ("54", WRITE(0.6)), ("76", {}), glow="0 1 | 14 2 | 20 3 | 46 3 | 76 1", ground=None)
TEAR = plus(FAN(1), GRIP(0.9), {"shaft": ".1 0 0", "head": ".25 0 0", "arm_*": "-2.5 0 .2", "arm_*_fore": "-.5 0 0", "scale:tip_*2": ".1 .1 .1", "scale:tip_*3": ".1 .1 .1"})
FLING = plus(FAN(-0.5), GRIP(-0.4), {"shaft": ".22 0 0", "head": "-.2 0 0", "arm_*": "-1.4 -.5 .5", "arm_*_fore": "0 0 0", "scale:tip_*2": ".05 .05 .05", "scale:tip_*3": ".05 .05 .05"})
add(B, "copies", 72, ("0", {}), ("12", plus(FAN(0.6), {"arm_*": "-2.4 0 .4", "arm_*_fore": "-.4 0 0", "head": "-.2 0 0"})), ("18", TEAR), ("24!", FLING), ("40", FLING), ("72", {}), glow="0 1 | 18 3 | 24 5 | 40 2 | 72 1", ground=None)

# ---- the crane ----
WINGS = lambda up, back=0: {"wing_*0": f"0 {back:g} {up:g}", "wing_*1": f"0 {back * 0.7:g} {up * 0.8:g}", "wing_*2": f"0 {back * 0.5:g} {up * 0.8:g}"}
SOAR = plus(WINGS(0.45), {"crane": "-.25 0 0", "neck0": "-.2 0 0"})
BEAT = plus(WINGS(-0.65), {"crane": "-.15 0 0", "pos:crane": "0 -5 0"})
DART = plus(WINGS(0.12, 0.75), {"crane": ".12 0 0", "neck0": ".75 0 0", "neck1": ".35 0 0", "bill": "-.9 0 0", "train0": "-.4 0 0", "pos:crane": "0 10 -6"})
add(B, "dive", 88, *become("crane", SOAR), ("22!", form("crane", BEAT)), ("28", form("crane", SOAR)), ("34!", form("crane", BEAT)), ("41", form("crane", SOAR, {"crane": "-.5 0 0", "neck0": "-.5 0 0"})),
    ("46!", form("crane", DART)), ("60", form("crane", DART)), ("66", form("crane", SOAR)), *again("crane", WINGS(0.2), 88), glow="0 1 | 16 3 | 41 3 | 60 4 | 88 1", ground=None)
HIGH = plus(WINGS(0.95), {"crane": "-.7 0 0", "neck0": ".25 0 0", "bill": ".3 0 0", "pos:crane": "0 -8 4"})
CLAP = plus(WINGS(-0.8, -0.3), {"crane": "-.3 0 0", "neck0": ".45 0 0", "bill": "-.1 0 0", "pos:crane": "0 4 0"})
add(B, "gale", 96, *become("crane", plus(WINGS(0.3), {"crane": "-.4 0 0"})), ("23", form("crane", HIGH)), ("30!", form("crane", CLAP)), ("41", form("crane", HIGH)), ("48!", form("crane", CLAP)), ("59", form("crane", HIGH)),
    ("66!", form("crane", CLAP)), ("74", form("crane", CLAP)), *again("crane", WINGS(0), 96), glow="0 1 | 23 2 | 30 4 | 48 4 | 66 5 | 96 1", ground=None)

# ---- the crab ----

def pincer(sides, up, shut=False, reach=0.0):
    """{sides}: r, l or both. {reach}: how far it turns inwards."""
    out = {}
    for side in sides:
        s = 1 if side == "r" else -1
        inner, outer = (-0.15, 0.1) if shut else (0.45, -0.35)
        out |= {"elbow_" + side: f"{-up:g} {reach * s:g} 0", "pincer_" + side: f"{up * -0.25:g} {-reach * s:g} 0", "inner_" + side: f"0 {inner * s:g} 0", "outer_" + side: f"0 {outer * s:g} 0"}
    return out


def legs(k):
    """Every other leg is lifted."""
    return {f"thigh_{side}{n}": f"0 0 {k if (n + (side == 'l')) % 2 else -k * 0.2:g}" for side in "rl" for n in range(3)}


READY = plus(pincer("rl", 0.35), {"crab": "-.06 0 0"})
RIGHT_UP = plus(pincer("r", 1.15), pincer("l", 0.2), {"crab": "-.1 0 -.12"})
RIGHT_DOWN = plus(pincer("r", -0.5, True, -0.25), pincer("l", 0.2), {"crab": ".1 .1 .06"})
LEFT_UP = plus(pincer("l", 1.15), pincer("r", 0.1), {"crab": "-.1 0 .12"})
LEFT_DOWN = plus(pincer("l", -0.5, True, -0.25), pincer("r", 0.1), {"crab": ".1 -.1 -.06"})
BOTH_UP = plus(pincer("rl", 1.3), {"crab": "-.3 0 0", "pos:crab": "0 -4 3"})
BOTH_DOWN = plus(pincer("rl", -0.5, True, -0.45), {"crab": ".16 0 0", "pos:crab": "0 2 -3"})
add(B, "clamp", 100, *become("crab", READY), ("23", form("crab", RIGHT_UP)), ("30!", form("crab", RIGHT_DOWN)), ("34", form("crab", RIGHT_DOWN)), ("41", form("crab", LEFT_UP)), ("48!", form("crab", LEFT_DOWN)),
    ("52", form("crab", LEFT_DOWN)), ("62", form("crab", BOTH_UP)), ("70!", form("crab", BOTH_DOWN)), ("78", form("crab", BOTH_DOWN)), *again("crab", READY, 100), glow="0 1 | 23 2 | 30 3 | 48 3 | 62 2 | 70 5 | 100 1", ground=None)
# Like every crab it runs sideways.
RUN = lambda start, end: [(f"{t}~", form("crab", READY, legs(0.3 if n % 2 else -0.3), {"crab": "0 1.45 0", "pos:crab": f"0 {-2 * (n % 2):g} 0"})) for n, t in enumerate(range(start, end + 1, 3))]
WAIT = form("crab", pincer("rl", 0.8), {"crab": "0 1.45 .1", "pos:crab": "0 3 0"})
add(B, "scuttle", 104, *become("crab", READY), ("26", WAIT), ("34", WAIT), *RUN(36, 48), ("52", form("crab", READY)), ("60", WAIT), ("68", WAIT), *RUN(70, 82), ("86", form("crab", READY)), *again("crab", READY, 104),
    glow="0 1 | 26 3 | 48 3 | 60 3 | 82 3 | 104 1", ground=None)

# ---- the blade ----
UP = {"blade": "-.35 0 0", "pos:blade": "0 -2 6"}
FAR_UP = {"blade": "-.8 0 0", "pos:blade": "0 -10 8"}
DOWN = {"blade": "1.72 0 0", "pos:blade": "0 18 -6"}
STUCK = {"blade": "1.68 0 0", "pos:blade": "0 18 -6"}
add(B, "cut", 104, *become("blade", UP), ("26", form("blade", FAR_UP)), ("32!", form("blade", DOWN)), ("38", form("blade", STUCK)), ("46", form("blade", FAR_UP)), ("52!", form("blade", DOWN)), ("58", form("blade", STUCK)),
    ("66", form("blade", FAR_UP)), ("72!", form("blade", DOWN)), ("82", form("blade", STUCK)), *again("blade", {}, 104), glow="0 1 | 26 3 | 32 4 | 52 4 | 72 5 | 104 1", ground=None)
# Point down. The grip is where the crown was.
TURNED = {"blade": f"{PI:.3f} 0 0", "pos:blade": "0 -58 0"}
SUNK = {"blade": f"{PI:.3f} 0 0", "pos:blade": "0 -26 0"}
add(B, "plunge", 88, *become("blade", UP), ("28", form("blade", TURNED)), ("40", form("blade", TURNED, {"blade": f"{PI:.3f} 1.5 0"})), ("48!", form("blade", SUNK, {"blade": f"{PI:.3f} 6.283 0"})), ("51", form("blade", SUNK, {"blade": f"{PI + 0.06:.3f} 6.283 0"})),
    ("66", form("blade", SUNK, {"blade": f"{PI:.3f} 6.283 0"})), *again("blade", {}, 88), glow="0 1 | 28 3 | 48 6 | 66 2 | 88 1", ground=None)

# ---- all of them ----
RISE = plus(FAN(1), SPLIT(-0.8), {"head": "-.35 0 0", "arm_*": "-.6 0 1.2", "arm_*_fore": "-.2 0 0", "scale:shaft": "1 1.12 1"})
add(B, "unfold", 186, ("0", {}), ("14", HOLD), ("22!", RISE), *shake(RISE, 25, 40, parts=("head", "fan_*1", "fan_*3")), *become("blade", TURNED, 42)[1:], ("62", form("blade", TURNED)), ("70!", form("blade", SUNK)), ("88", form("blade", SUNK)),
    ("94", {"scale:king": ".02 .02 .02", **sizes("crane", 0.06)}), ("101*", form("crane", HIGH)), ("110!", form("crane", CLAP)), ("121", form("crane", HIGH)), ("130!", form("crane", CLAP)), ("141", form("crane", HIGH)), ("150!", form("crane", CLAP)),
    ("158", form("crane", CLAP)), *again("crane", WINGS(0), 186), glow="0 1 | 22 5 | 42 4 | 70 6 | 88 2 | 110 5 | 130 5 | 150 5 | 164 3 | 186 1", ground=None)
_big = lambda s: plus(WRITE(s), {"arm_l": f"-2.3 {0.7 * s:g} .5", "head": f"-.35 {-0.3 * s:g} 0"})
add(B, "word", 136, ("0", {}), ("10", DIP), ("20!", _big(1)), ("28", _big(-1)), ("36", _big(0.8)), ("44", _big(-0.4)), ("60", HOLD), ("88", HOLD), ("100", plus(HOLD, {"arm_*": "-1.6 0 .2"})), ("108!", SHOUT), ("122", SHOUT), ("136", {}), glow="0 1 | 20 5 | 44 3 | 100 5 | 108 7 | 136 1", ground=None)
_lift = plus(FAN(0.4), {"shaft": "-.1 0 0", "head": "-.3 0 0", "arm_*": "-2.6 0 .5", "arm_*_fore": "-.2 0 0"})
_low = plus(FAN(-0.4), {"shaft": ".2 0 0", "head": ".1 0 0", "arm_*": "-.7 0 .9", "arm_*_fore": ".2 0 0"})
add(B, "page", 124, ("0", {}), ("16", _low), ("40", _lift), ("60", plus(_lift, {"shaft": "-.16 0 0"})), ("66!", _low), ("76", _low), ("94", _lift), ("104!", _low), ("112", _low), ("124", {}), glow="0 1 | 40 3 | 66 5 | 80 2 | 104 5 | 124 1", ground=None)
