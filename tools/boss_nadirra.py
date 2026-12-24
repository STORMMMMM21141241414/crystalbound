"""Nadirra, the Upside-Down Queen: roots and red crystal. Her dress is spread at the ceiling like a tree, and she hangs from it with the head down. The lengths are those in NadirraFight.java."""
import math

from beast_anims import add, common, plus, shake
from beast_models import SIDES
from nether_kit import PI, star
from pal_kit import Mat as M, Pal

B = "nadirra"
# From the ceiling of her hall to its floor, in pixels of the model.
HIGH = 82


def nadirra():
    p = Pal(B)
    root = M("5e3a34", "7c5046", "3f2622").stripes("4e302b", 1, 4).spots("6c453c", 0.15, 2)
    pale = M("a88672", "c8a690", "7e6152").stripes("977662", 1, 5).spots("b8947e", 0.15, 2)
    skin = M("d2b4a0", "ead2c2", "a88a78").spots("dec2b0", 0.18, 2)
    nylium = M("8c2430", "b83a44", "5c161f").spots("a42e3a", 0.25, 2).spots("6c1a26", 0.2, 2)
    velvet = M("6a1828", "8a2638", "440e1a").stripes("5a1322", 1, 4)
    crystal = M("e8304c", "ff8094", "a81832").spots("ff5870", 0.3, 2).glow()
    deep = M("b01c38", "e84860", "7c1026").spots("cc2c48", 0.25, 2).glow()
    gold = M("c49040", "eabc6a", "8a6228").spots("d6a250", 0.2, 2)
    dark = M("1e1014", "2c181e", "14090c")
    eye = M("ffe0a0", "ffffff", "ffb060").glow()

    # +y is down here as always, which is towards her head.
    p.part("body", (0, 24 - HIGH, 0), (0, 0, 0), None)
    p.part("dress", (0, 0, 0), (0, 0, 0), "body", ("nod", 0, 0.12))
    # ---- the crown of the tree: roots along the ceiling, leaves and crystals between them ----
    for n in range(12):
        a = star(n, 12)
        long = (30, 22, 27, 20, 31, 24, 28, 21, 29, 23, 26, 22)[n]
        r = p.part(f"root{n}", (math.sin(a) * 5, 9, -math.cos(a) * 5), (0.24, -a, 0), "dress")
        p.box(r, (-2, -3, -long * 0.55), (4, 4, int(long * 0.55)), root)
        q = p.part(f"rootend{n}", (0, -1, -long * 0.55), (-0.2, 0.2 * (-1) ** n, 0), r)
        p.box(q, (-1.5, -1.5, -long * 0.5), (3, 3, int(long * 0.5)), root)
        p.box(q, (-1, -1, -long * 0.5 - 4), (2, 2, 4), root)
        # Cloth of nylium hangs from each.
        for k, (z, wide, deepness) in enumerate(((-long * 0.25, 10, 10 + n * 3 % 4), (-long * 0.5, 9, 9 + n * 5 % 4), (-long * 0.8, 6, 6 + n * 7 % 4))):
            c = p.part(f"cloth{n}_{k}", (0, 0, z), (0.35, 0, 0), r, ("flap", n + k, 0.05))
            p.box(c, (-wide / 2, 0, -0.5), (wide, deepness, 1), (nylium, velvet)[(n + k) % 2])
            p.box(c, (-wide / 2 + 1.5, deepness, -0.5), (wide - 4, 2, 1), (nylium, velvet)[(n + k) % 2])
        if n % 2 == 0:
            c = p.part(f"shard{n}", (0, 1, -long * 0.72), (0.2, 0.7, 0), r)
            s = 6 + n % 5
            p.box(c, (-1.5, 0, -1.5), (3, s, 3), crystal)
            p.box(c, (-1, s, -1), (2, 3, 2), crystal)
    p.box("dress", (-8, 0, -8), (16, 5, 16), root)
    p.box("dress", (-6.5, 4, -6.5), (13, 8, 13), nylium)
    # ---- the skirt, narrow towards the waist: slats of cloth and root ----
    for n in range(10):
        a = star(n, 10)
        r = p.part(f"fold{n}", (math.sin(a) * 3.6, 33, -math.cos(a) * 3.2), (0.27, -a, 0), "dress", ("flap", n * 0.9, 0.04))
        p.box(r, (-2.5, -26, -1), (5, 26, 2), (velvet, nylium)[n % 2])
        p.box(r, (-0.5, -24, -1.8), (1, 22, 1), root if n % 2 else gold)
        if n % 2:
            p.box(r, (-1, -20, -2.2), (2, 4, 1), crystal)
    p.box("dress", (-3, 8, -3), (6, 26, 6), velvet)

    # ---- the waist and the chest ----
    p.part("waist", (0, 32, 0), (0, 0, 0), "body", ("nod", 0, 0.3))
    p.box("waist", (-4, 0, -3), (8, 3, 6), gold)
    p.box("waist", (-3, 2, -2.5), (6, 7, 5), skin)
    p.box("waist", (-1, 0.5, -3.6), (2, 3, 1), crystal)
    p.part("chest", (0, 40, 0), (0, 0, 0), "waist", ("nod", 0.6, 0.35))
    p.parts["chest"]["pivot"] = (0, 8, 0)
    p.box("chest", (-5, 0, -3.5), (10, 10, 7), velvet)
    p.box("chest", (-4, 8, -3), (8, 3, 6), skin)
    p.box("chest", (-5.5, 1, -4), (11, 2, 8), gold)
    p.box("chest", (-1.5, 3, -4.4), (3, 5, 1), crystal)
    p.box("chest", (-0.5, 2, -4.8), (1, 7, 1), deep)
    for side, s in SIDES:
        for n in range(3):
            c = p.part(f"spike{n}_{side}", (s * (5 + n), 8 - n * 2, 1 + n), (-0.25 * n, 0, -s * (1.1 + 0.25 * n)), "chest")
            p.box(c, (-1, 0, -1), (2, 7 - n, 2), deep)
            p.box(c, (-0.5, 7 - n, -0.5), (1, 2, 1), crystal)
    # ---- the head hangs, the hair of roots falls past it to the ground ----
    p.part("head", (0, 11, 0), (0, 0, 0), "chest", ("look", 0, 1))
    p.box("head", (-1.5, -1, -1.5), (3, 3, 3), skin)
    p.box("head", (-4, 2, -4), (8, 9, 8), skin)
    for x in (-3, 1):
        p.box("head", (x, 6, -4.3), (2, 2, 1), dark)
        p.box("head", (x + 0.5, 6.4, -4.6), (1, 1, 1), eye)
    p.box("head", (-1.5, 3.4, -4.2), (3, 1, 1), velvet)
    p.box("head", (-4.5, 9, -4.5), (9, 2, 9), gold)
    for n in range(9):
        a = star(n, 9)
        long = (9, 5, 7, 5, 8, 8, 5, 7, 5)[n]
        c = p.part(f"crown{n}", (math.sin(a) * 4, 10.5, -math.cos(a) * 4), (-0.2, -a, 0), "head")
        p.box(c, (-1, 0, -1), (2, long, 2), crystal if n % 2 == 0 else deep)
        p.box(c, (-0.5, long, -0.5), (1, 2, 1), crystal)
    for n in range(7):
        a = star(n + 2.0, 11) + 0.25
        c = p.part(f"hair{n}", (math.sin(a) * 4.2, 4, -math.cos(a) * 4.2), (-0.1, -a, 0), "head", ("dangle", n, 0.1))
        p.box(c, (-1.5, 0, -0.5), (3, 9 + n * 3 % 4, 2), root)
        p.box(c, (-1, 9 + n * 3 % 4, -0.3), (2, 5, 1), pale if n % 2 else root)
    # ---- long arms with claws of root ----
    for side, s in SIDES:
        a = p.part("arm_" + side, (s * 6.5, 8, 0), (-0.25, 0, -s * 0.75), "chest", ("arm", 0 if s < 0 else PI, 0.5))
        p.box(a, (-2.5, -2, -2.5), (5, 5, 5), gold)
        p.box(a, (-1.5, 2, -1.5), (3, 11, 3), skin)
        for k in (4, 8):
            p.box(a, (-2, k, -2), (4, 1, 4), root)
        f = p.part(f"arm_{side}_fore", (0, 12, 0), (-0.55, 0, s * 0.35), a)
        p.box(f, (-1.5, -1, -1.5), (3, 9, 3), pale)
        p.box(f, (-2.5, 6, -2.5), (5, 6, 5), root)
        p.box(f, (-1, 7, -3), (2, 3, 1), crystal)
        # A sleeve that hangs the wrong way, towards the ceiling.
        k = p.part(f"sleeve_{side}", (0, 2, 2), (0.4, 0, 0), f, ("flap", s, 0.12))
        p.box(k, (-2, -1, 0), (4, 1, 8), nylium)
        p.box(k, (-1, -1, 8), (2, 1, 3), velvet)
        for n in range(4):
            c = p.part(f"claw{n}_{side}", (n * 1.7 - 2.5, 11.5, -1), (-0.25, 0, (1.5 - n) * 0.12), f, ("nod", n, 0.8))
            p.box(c, (-0.5, 0, -0.5), (1, 7, 1), root)
            p.box(c, (-0.5, 7, -0.5), (1, 3, 1), deep)
    p.paint()
    return p


# ---------------------------------------------------------------- animations
OPEN = {"waist": "-.1 0 0", "chest": "-.15 0 0", "head": "-.35 0 0", "arm_*": "-.1 0 1.0", "arm_*_fore": "-.3 0 -.2", "scale:dress": "1.06 1 1.06"}
FOLD = {"waist": ".12 0 0", "chest": ".2 0 0", "head": ".2 0 0", "arm_*": "-.5 0 -.55", "arm_*_fore": "-1.3 0 0", "scale:dress": ".96 1 .96"}
LIMP = {"waist": ".1 0 .06", "chest": ".12 0 .08", "head": ".35 0 .2", "arm_*": ".15 0 -.6", "arm_*_fore": ".4 0 -.2", "scale:dress": ".94 1 .94"}
DEAD = {"pos:body": "0 0 0", "waist": ".05 0 .1", "chest": ".25 .3 .1", "head": ".6 0 .3", "arm_*": ".3 0 -.7", "arm_*_fore": ".5 0 -.3", "scale:dress": ".6 1 .6"}
SHUT = {"waist": ".15 0 0", "chest": ".25 0 0", "head": ".5 0 0", "arm_*": "-.7 0 -.75", "arm_*_fore": "-1.8 0 .1", "scale:dress": ".55 1 .55"}
common(B, FOLD, OPEN, LIMP, {"chest": "-.15 .2 .1", "head": "-.2 .2 0"}, DEAD, SHUT, parts=("head", "chest"), ground=None)

HAUL = {"waist": "0 .4 0", "chest": "-.1 .6 0", "head": "0 -.8 0", "arm_r": "-1.4 0 1.0", "arm_r_fore": "-.7 0 0", "arm_l": ".1 0 .1"}
SWIPE = {"waist": ".15 -.35 0", "chest": ".15 -.6 0", "head": "-.1 .6 0", "arm_r": "-.7 0 -.7", "arm_r_fore": ".5 0 0", "arm_l": ".2 0 .3"}
HAUL2 = {"waist": "0 -.4 0", "chest": "-.1 -.6 0", "head": "0 .8 0", "arm_l": "-1.4 0 1.0", "arm_l_fore": "-.7 0 0", "arm_r": ".1 0 .1"}
SWIPE2 = {"waist": ".15 .35 0", "chest": ".15 .6 0", "head": "-.1 -.6 0", "arm_l": "-.7 0 -.7", "arm_l_fore": ".5 0 0", "arm_r": ".2 0 .3"}
LEAN = {"waist": ".3 0 0", "chest": ".25 0 0", "head": "-.5 0 0"}
add(B, "rake", 76, ("0", {}), ("16", HAUL), ("24", plus(HAUL, {"chest": "-.1 .75 0"})), ("28!", SWIPE), ("33", SWIPE), ("46", HAUL2), ("52", plus(HAUL2, {"chest": "-.1 -.75 0"})), ("56!", SWIPE2), ("61", SWIPE2), ("76", {}), glow="0 1 | 16 2 | 28 4 | 44 2 | 56 4 | 76 1", ground=None)
REACH = plus(LEAN, {"head": "-.2 0 0", "arm_*": "-.3 0 -.6", "arm_*_fore": ".45 0 -.2"})
add(B, "roots", 92, ("0", {}), ("16", plus(OPEN, {"arm_*": "-1.2 0 .8"})), ("26!", REACH), *shake(REACH, 29, 68, 3, ("chest", "arm_r_fore", "arm_l_fore"), 0.04), ("92", {}), glow="0 1 | 16 2 | 26 5 | 68 4 | 92 1", ground=None)
CLUTCH = {"waist": "-.1 0 0", "chest": "-.2 0 0", "head": "-.5 0 0", "arm_*": "-2.4 0 .5", "arm_*_fore": "-.3 0 0", "scale:dress": "1.05 1 1.05"}
TEAR = plus(LEAN, {"arm_*": "-.6 0 -.2", "arm_*_fore": ".2 0 0", "scale:dress": ".92 1 .92"})
add(B, "trees", 110, ("0", {}), ("12", CLUTCH), ("16!", TEAR), ("28", CLUTCH), *[x for t in (34, 46, 58, 70) for x in ((f"{t}!", TEAR), (f"{t + 7}", CLUTCH))], ("88", OPEN), ("110", {}), glow="0 1 | 16 4 | 24 2 | 34 4 | 46 4 | 58 4 | 70 4 | 110 1", ground=None)
LIFT = {"waist": "-.12 0 0", "chest": "-.2 0 0", "head": "-.4 0 0", "arm_*": "-1.6 0 .1", "arm_*_fore": ".1 0 0"}
FLIP = {"waist": ".05 0 0", "chest": "-.25 0 0", "head": "-.6 0 0", "arm_*": "-2.7 0 .6", "arm_*_fore": ".1 0 0", "scale:dress": "1.15 1 1.15"}
add(B, "turn", 96, ("0", {}), ("18", plus(LIFT, {"arm_*": "-.8 0 -.3"})), *shake(LIFT, 26, 50, 4), ("54!", FLIP), ("70", FLIP), ("96", {}), glow="0 1 | 18 3 | 50 6 | 54 9 | 62 3 | 96 1", ground=None)
COIL = {"dress": "0 .5 0", "waist": "0 .7 0", "chest": "0 .7 0", "head": "0 -1.0 0", "arm_*": "-.5 0 -.6", "arm_*_fore": "-1.2 0 0"}
SPIN = {"dress": "0 -.5 0", "waist": "0 -.8 0", "chest": "0 -.8 0", "head": "0 .9 0", "arm_*": "-.2 0 .85", "arm_*_fore": ".4 0 0", "scale:dress": "1.12 1 1.12"}
add(B, "twist", 118, ("0", {}), ("26", COIL), ("48", COIL), ("54!", SPIN), ("64", SPIN), ("82", COIL), ("90", COIL), ("94!", SPIN), ("102", SPIN), ("118", {}), glow="0 1 | 40 3 | 54 6 | 66 2 | 88 3 | 94 6 | 118 1", ground=None)
turns = []
for t in (48, 112, 176):
    turns += [(f"{t - 22}", FOLD), (f"{t - 6}", plus(LIFT, {"scale:dress": ".9 1 .9"})), (f"{t}!", FLIP), (f"{t + 14}", FLIP), (f"{t + 28}", OPEN)]
add(B, "overthrow", 230, ("0", {}), *turns, ("214", LIMP), ("230", {}), glow="0 1 | 40 5 | 48 10 | 60 3 | 104 5 | 112 10 | 124 3 | 168 6 | 176 12 | 190 3 | 230 1", ground=None)
