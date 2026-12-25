"""Morrowick, the Last Lantern: a lantern as big as a house on two legs of dark wood, with a fan of branches behind it.

About 5 pixels are one block in the game. Parts called rage_... appear at half health.
"""
import math

from beast_anims import plus, shake
from beast_models import SIDES, limb, ring
from boss_models import stand
from pal_kit import Mat as M, Pal
from story_kit import STARS, add, common, cracked, cracks

PI = math.pi


def morrowick():
    p = Pal("morrowick")
    wood = M("6e4526", "845632", "4a2d18").stripes("5a371e", 0, 4).spots("7d5030", 0.08, 2)
    bark = M("3a2a22", "48352a", "251a15").stripes("2c1f19", 0, 3).spots("4a372c", 0.1, 1)
    gold = M("a8742c", "d09a44", "74501c").spots("bf8a3a", 0.18, 1).low("74501c", 1)
    dark = M("1e1718", "2b2122", "120e0f").spots("2a2020", 0.2, 2)
    iron = M("3c3230", "4c403c", "28201e")
    light = M("ffd45c", "fff0b0", "ffb838").spots("fff4c4", 0.3, 2).spots("ffc040", 0.12, 1).glow()
    core = M("fff6d0", "ffffff", "ffe890").glow()
    lamp = M("ffc64a", "ffe08a", "f0a030").spots("fff0b8", 0.35, 1).glow()
    star = cracked(dark)

    p.part("body", (0, 8, 0), (0, 0, 0), None, ("nod", 0, 0.35))
    p.part("cage", (0, 0, 0), (0, 0, 0), "body")
    p.box("cage", (-12, -4, -12), (24, 4, 24), gold)
    p.box("cage", (-10, 0, -10), (20, 2, 20), wood)
    p.box("cage", (-12, -29, -12), (24, 4, 24), gold)
    p.box("cage", (-9, -31, -9), (18, 2, 18), wood)
    for x in (-11, 8):
        for z in (-11, 8):
            p.box("cage", (x, -25, z), (3, 21, 3), wood)
    # Thin bars in the middle of every side, and one all around.
    for x, z, w, d in ((-1, -11, 2, 1), (-1, 10, 2, 1), (-11, -1, 1, 2), (10, -1, 1, 2)):
        p.box("cage", (x, -25, z), (w, 21, d), iron)
    for x, z, w, d in ((-8, -11, 16, 1), (-8, 10, 16, 1), (-11, -8, 1, 16), (10, -8, 1, 16)):
        p.box("cage", (x, -16, z), (w, 2, d), iron)
    p.part("flame", (0, -14.5, 0), (0, 0, 0), "cage", ("pulse", 0, 0.35))
    p.box("flame", (-7, -10, -7), (14, 20, 14), light)
    p.box("flame", (-4, -7, -7.6), (8, 14, 1), core)
    p.box("flame", (-4, -7, 6.6), (8, 14, 1), core)
    p.box("flame", (-7.6, -7, -4), (1, 14, 8), core)
    p.box("flame", (6.6, -7, -4), (1, 14, 8), core)

    p.part("head", (0, -31, -1), (0.06, 0, 0), "cage", ("look", 0, 1))
    p.box("head", (-7, -2, -7), (14, 3, 14), wood)
    p.box("head", (-5, -11, -5), (10, 9, 10), dark)
    for s in (-1, 1):
        p.box("head", (s * 2 - 1, -8, -5.6), (2, 2, 1), core)
        # Wax has run down its cheeks.
        p.box("head", (s * 4.4 - 0.5, -6, -5.4), (1, 5, 1), M("e8dcc0", "f4ecd8"))
    p.box("head", (-8, -13, -8), (16, 2, 16), gold)
    p.box("head", (-5, -15, -5), (10, 2, 10), wood)
    p.box("head", (-3, -17, -3), (6, 2, 6), gold)
    p.part("handle", (0, -17, 0), (0, 0, 0), "head", ("dangle", 0, 0.4))
    ring(p, "handle", 9, 2, 2, -1, gold, 0, -4.5)

    for side, s in SIDES:
        phase = 0 if s < 0 else PI
        limb(p, "leg_" + side, (s * 6, 0, 1), ((-0.22, 0, -s * 0.06), (0.4, 0, 0), (-0.18, 0, s * 0.06)),
             ((7, 9, 7), (6, 9, 6), (9, 3, 11)), (star, dark, bark), phase, "body", 0.5)
        a = p.part("arm_" + side, (s * 13, -25, 0), (-0.12, 0, -s * 0.3), "cage", ("arm", phase + PI, 0.5))
        p.box(a, (-4, -4, -4), (8, 7, 8), gold)
        p.box(a, (-3, 3, -3), (6, 13, 6), bark)
        f = p.part(f"arm_{side}_fore", (0, 15, 0), (-0.42, 0, s * 0.2), a)
        p.box(f, (-2.5, -1, -2.5), (5, 14, 5), star)
        p.box(f, (-3.5, 4, -3.5), (7, 3, 7), bark)
        h = p.part("hand_" + side, (0, 13, 0), (-0.1, 0, s * 0.08), f)
        p.box(h, (-3.5, -1, -3), (7, 4, 6), bark)
        for n, x in enumerate((-3, 0, 3)):
            c = p.part(f"claw{n}_{side}", (x, 3, -1), (0.2, 0, -x * 0.05), h)
            p.box(c, (-1, 0, -1), (2, 7, 2), dark)
        t = p.part("thumb_" + side, (-s * 3, 1, -2), (-0.5, 0, s * 0.5), h)
        p.box(t, (-1, 0, -1), (2, 5, 2), dark)
        # Branches in a fan, each with a small lantern at its end.
        for n, (lift, long, back) in enumerate(((1.35, 17, 0.25), (0.98, 20, 0.12), (0.62, 23, 0.2), (0.24, 21, 0.1))):
            b = p.part(f"branch_{side}{n}", (s * (8 - 2 * n), -27, 9), (-back, 0, s * lift), "cage", ("nod", n + s, 0.35))
            p.box(b, (-1.5, -long, -1.5), (3, long, 3), bark)
            e = p.part(f"twig_{side}{n}", (0, -long + 1, 0), (0.1, 0, s * (0.45 if n % 2 else -0.4)), b)
            p.box(e, (-1, -10, -1), (2, 10, 2), wood)
            k = p.part(f"twigb_{side}{n}", (0, -long * 0.6, 0), (0, 0, s * (-0.75 if n % 2 else 0.8)), b)
            p.box(k, (-1, -9, -1), (2, 9, 2), bark)
            # Hangs straight down, whichever way the branch points.
            hang = -(s * lift + s * (0.45 if n % 2 else -0.4))
            l = p.part(f"lamp_{side}{n}", (0, -9.5, 0), (back, 0, hang), e, ("dangle", n * 1.3 + s, 0.8))
            p.box(l, (-0.5, 0, -0.5), (1, 3, 1), iron)
            p.box(l, (-2.5, 3, -2.5), (5, 1, 5), gold)
            p.box(l, (-2, 4, -2), (4, 5, 4), lamp)
            p.box(l, (-2.5, 9, -2.5), (5, 1, 5), gold)
    # At half health its wood breaks open.
    r = p.part("rage_cage", (0, 0, 0), (0, 0, 0), "cage")
    for x in (-11.5, 7.5):
        for z in (-11.5, 7.5):
            p.box(r, (x, -20, z), (4, 9, 4), cracks())
    p.box(r, (-12.5, -28, -6), (25, 3, 9), cracks())
    p.box(r, (-7, -3.5, -12.5), (11, 3, 25), cracks())
    r = p.part("rage_head", (0, 0, 0), (0, 0, 0), "head")
    p.box(r, (-5.5, -5, -3), (11, 3, 9), cracks())
    for side, s in SIDES:
        p.box(p.part("rage_arm_" + side, (0, 0, 0), (0, 0, 0), "arm_" + side), (-3.5, 6, -3.5), (7, 6, 7), cracks())
    stand(p)
    p.paint()
    return p


# ---- animations ----
B = "morrowick"
FAN = lambda k: {**{f"branch_*{n}": f"0 0 {k * (0.3 - 0.05 * n):g}" for n in range(4)}}
HOLD = plus(FAN(-0.5), {"body": ".1 0 0", "head": ".25 0 0", "arm_*": "-.2 0 .1", "arm_*_fore": "-.4 0 0"})
SHOUT = plus(FAN(1), {"body": "-.16 0 0", "head": "-.35 0 0", "arm_*": "-.5 0 1.1", "arm_*_fore": "-.6 0 -.2", "claw0_*": "-.5 0 0", "claw1_*": "-.5 0 0", "claw2_*": "-.5 0 0", "scale:flame": "1.12 1.1 1.12"})
# On its knees, the head hangs down to where players reach it.
SLUMP = plus(FAN(-1.3), {"body": "1.15 0 0", "pos:body": "0 0 6", "head": ".5 0 0", "leg_*": "-1.5 0 .12", "leg_*_shin": "1.1 0 0", "leg_*_foot": "-.45 0 0", "arm_*": "-1.5 0 .55", "arm_*_fore": "-.3 0 0", "scale:flame": ".8 .85 .8"})
HURT = plus(FAN(0.6), {"body": "-.15 .15 .08", "head": "-.3 .2 .1", "arm_*": "-.3 0 .6"})
FALLEN = plus(FAN(-0.4), {"body": "1.5 0 0", "pos:body": "0 0 0", "head": "-.3 .3 0", "leg_*": ".1 0 .15", "arm_*": "-.15 0 1.05", "arm_*_fore": ".35 0 0"})
# Folded up: a lantern that somebody has left there.
CURLED = plus(FAN(-1.6), {"body": "0 0 0", "pos:body": "0 0 0", "head": ".5 0 0", "pos:head": "0 4 0", "leg_*": "-1.45 0 0", "leg_*_shin": "2.6 0 0", "leg_*_foot": "-1.1 0 0", "arm_*": "-.35 0 -.1", "arm_*_fore": "-2.3 0 0", "scale:flame": ".6 .7 .6"})
common(B, HOLD, SHOUT, SLUMP, HURT, FALLEN, CURLED, parts=("head", "branch_*1", "branch_*3"), sink=30)

REACH = {"body": "0 .35 0", "head": "0 -.3 0", "arm_r": "-1.0 0 .7", "arm_r_fore": "-1.1 0 0", "claw0_r": "-.6 0 0", "claw1_r": "-.6 0 0", "claw2_r": "-.6 0 0"}
GRAB = plus(FAN(-0.6), {"body": ".28 -.3 0", "head": "-.1 .2 0", "arm_r": "-1.5 -.1 .15", "arm_r_fore": ".25 0 0", "claw0_r": "-.4 0 0", "claw1_r": "-.4 0 0", "claw2_r": "-.4 0 0", "arm_l": ".4 0 .3"})
SHUT = plus(GRAB, {"claw0_r": ".9 0 0", "claw1_r": ".9 0 0", "claw2_r": ".9 0 0", "thumb_r": "-.8 0 0", "body": ".33 -.3 0"})
add(B, "snuff", 60, ("0", {}), ("12", REACH), ("24", GRAB), ("30", plus(GRAB, {"body": ".22 -.3 0"})), ("34!", SHUT), ("44", SHUT), ("60", {}), glow="0 1 | 24 .8 | 34 .2 | 40 1.8 | 60 1")
OVER = plus(FAN(0.8), {"body": "-.3 0 0", "head": "-.1 0 0", "arm_*": "-2.75 0 -.05", "arm_*_fore": "-.5 0 0", "leg_l": "-.2 0 0", "leg_r": ".25 0 0"})
SMASH = plus(FAN(-1), {"body": ".8 0 0", "head": "-.5 0 0", "arm_*": "-1.05 0 -.05", "arm_*_fore": ".2 0 0", "leg_l": "-.95 0 0", "leg_l_shin": ".6 0 0", "leg_r": "-.2 0 0", "leg_r_shin": ".5 0 0", "claw0_*": "-.5 0 0", "claw1_*": "-.5 0 0", "claw2_*": "-.5 0 0"})
add(B, "slam", 64, ("0", {}), ("16", OVER), ("24", plus(OVER, {"body": "-.36 0 0"})), ("30!", SMASH), ("33", plus(SMASH, {"body": ".73 0 0"})), ("44", SMASH), ("64", {}), glow="0 1 | 24 2.5 | 30 4 | 40 1.5 | 64 1")
WIND = plus(FAN(0.4), {"body": ".15 .65 0", "head": "0 -.6 0", "arm_r": "-1.0 .5 .9", "arm_r_fore": "-.3 0 0", "arm_l": ".3 0 .3", "claw0_r": "-.5 0 0", "claw1_r": "-.5 0 0", "claw2_r": "-.5 0 0"})
PASS = plus(FAN(-0.4), {"body": ".62 -.7 0", "head": "-.4 .6 0", "arm_r": "-.95 -.5 .1", "arm_r_fore": ".2 0 0", "arm_l": ".5 0 .4", "leg_l": "-.6 0 0", "leg_l_shin": ".5 0 0", "claw0_r": "-.5 0 0", "claw1_r": "-.5 0 0", "claw2_r": "-.5 0 0"})
add(B, "swipe", 52, ("0", {}), ("14", WIND), ("22", plus(WIND, {"body": ".18 .72 0"})), ("30~", PASS), ("37", PASS), ("52", {}), glow="0 1 | 22 2 | 30 3 | 52 1")
GATHER = plus(FAN(-0.8), {"body": ".22 0 0", "head": ".3 0 0", "arm_*": "-.2 0 .25", "arm_*_fore": "-.8 0 0"})
THROW = plus(FAN(1.1), {"body": "-.18 0 0", "head": "-.3 0 0", "arm_*": "-.4 0 1.2", "arm_*_fore": "-.3 0 0"})
RATTLE = [(str(t), plus(THROW, FAN(1.1 if n % 2 else 0.5), {"body": f"-.16 {0.08 * (-1) ** n:g} {0.05 * (-1) ** n:g}"})) for n, t in enumerate(range(24, 61, 4))]
add(B, "embers", 80, ("0", {}), ("14", GATHER), ("20!", THROW), *RATTLE, ("80", {}), glow="0 1 | 14 2 | 20 4 | 58 3 | 80 1")
LIFT = plus(FAN(0.5), {"body": "-.14 0 .1", "leg_r": "-1.35 0 .1", "leg_r_shin": "1.3 0 0", "arm_*": "-.2 0 .7", "head": ".3 0 0"})
TREAD = plus(FAN(-0.7), {"body": ".18 0 -.04", "leg_r": "-.3 0 .05", "leg_r_shin": ".25 0 0", "leg_l": "-.25 0 0", "leg_l_shin": ".5 0 0", "arm_*": ".1 0 .5", "head": "-.1 0 0"})
add(B, "stomp", 48, ("0", {}), ("13", LIFT), ("17", LIFT), ("22!", TREAD), ("30", TREAD), ("48", {}), glow="0 1 | 17 2 | 22 3 | 48 1")
CALL = plus(FAN(1.2), {"body": "-.12 0 0", "head": "-.4 0 0", "arm_*": "-.5 0 1.35", "arm_*_fore": "-.2 0 0", "scale:flame": ".55 .6 .55"})
HUG = plus(FAN(-1.1), {"body": ".2 0 0", "head": ".35 0 0", "arm_*": "-1.15 -.6 .1", "arm_*_fore": "-1.0 0 0", "scale:flame": "1.05 1.1 1.05"})
BURST = plus(SHOUT, {"scale:flame": "1.18 1.15 1.18"})
add(B, "steal", 130, ("0", {}), ("18", CALL), *shake(CALL, 21, 50, parts=("head", "branch_*0", "branch_*2")), ("60", HUG), ("64", HUG), ("68!", BURST), ("78", HUG), ("86!", BURST), ("96", HUG), ("104!", BURST), ("114", BURST), ("130", {}),
    glow="0 1 | 18 .3 | 50 1.5 | 64 3 | 68 6 | 78 3 | 86 6 | 96 3 | 104 6 | 130 1.5")
OPEN = plus(FAN(1), {"body": "-.25 0 0", "head": "-.45 0 0", "arm_*": "-.7 0 1.3", "arm_*_fore": "-.9 0 .2", "scale:flame": ".6 .7 .6"})
add(B, "moths", 76, ("0", {}), ("16", GATHER), ("26!", OPEN), *shake(OPEN, 29, 50, parts=("head", "branch_*1", "branch_*2")), ("60", OPEN), ("76", {}), glow="0 1 | 16 .4 | 26 4 | 50 2 | 76 1")
# Folds up into one lantern among others, and unfolds again.
add(B, "blackout", 270, ("0", {}), ("14", SHOUT), ("28", CURLED), ("230", CURLED), ("244!", BURST), ("256", BURST), ("270", {}), glow="0 1 | 14 5 | 28 0 | 230 1 | 244 6 | 270 1.5")
