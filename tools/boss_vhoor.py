"""Vhoor, the Voiceless: a pale giant with twelve arms, no mouth and a crack full of stars where a face should be.

About 5 pixels are one block in the game. Parts called rage_... appear at half health.
"""
import math

from beast_anims import plus, shake
from beast_models import SIDES
from boss_models import stand
from pal_kit import Mat as M, Pal
from story_kit import add, common, cracked, cracks

PI = math.pi
# Five pairs of long arms, from the highest to the lowest: how far the upper arm is lifted, how far the lower arm bends, both in degrees.
ARMS = [(158, -14), (128, -8), (103, -4), (82, 34), (60, 38)]


def vhoor():
    p = Pal("vhoor")
    bone = cracked(M("9a96a0", "b2aeb8", "7a7682").spots("8c8894", 0.25, 2), 0.012)
    pale = M("aeaab4", "c6c2cc", "8a8692").spots("a09ca8", 0.2, 2)
    dim = M("5c5866", "726e7c", "444050").spots("504c5a", 0.2, 2)
    sky = cracks()

    p.part("body", (0, 24, 0), (0, 0, 0), None, ("nod", 0, 0.04))
    p.part("hips", (0, -31, 0), (0, 0, 0), "body", ("twitch", 0, 0.08))
    p.box("hips", (-6, -3, -4), (12, 6, 8), pale)
    for side, s in SIDES:
        phase = 0 if s < 0 else PI
        a = p.part("leg_" + side, (s * 3.6, 2, 0), (-0.06, 0, -s * 0.04), "hips", ("leg", phase, 0.7))
        p.box(a, (-2, 0, -2), (4, 15, 4), bone)
        p.box(a, (-3, 12, -3), (6, 5, 6), pale)
        b = p.part(f"leg_{side}_shin", (0, 15, 0), (0.12, 0, s * 0.03), a)
        p.box(b, (-2, 0, -2), (4, 13, 4), bone)
        f = p.part(f"leg_{side}_foot", (0, 12, 0), (-0.06, 0, 0), b)
        p.box(f, (-3, 0, -6), (6, 2, 9), pale)
    p.part("waist", (0, -3, 0), (0, 0, 0), "hips", ("nod", 1, 0.15))
    p.box("waist", (-2.5, -9, -2), (5, 9, 4), dim)
    p.part("chest", (0, -8, 0), (0, 0, 0), "waist", ("nod", 1.5, 0.15))
    p.box("chest", (-3, -18, -2.5), (6, 18, 5), dim)
    for i in range(5):
        w = 13 + min(i, 3)
        p.box("chest", (-w / 2, -3 - i * 3.6, -4.5), (w, 2, 9), pale if i % 2 else bone)
    p.box("chest", (-9, -20, -4), (18, 3, 8), bone)
    p.part("neck", (0, -20, 0), (0, 0, 0), "chest", ("nod", 2, 0.1))
    p.box("neck", (-2, -4, -2), (4, 5, 4), dim)
    p.part("head", (0, -3, 0), (0, 0, 0), "neck", ("look", 0, 0.8))
    p.box("head", (-5, -3, -4), (10, 3, 8), dim)
    p.box("head", (-3, -14, -3), (6, 12, 6), sky)
    # The two halves of its face. They part when it opens.
    for side, s in SIDES:
        h = p.part("mask_" + side, (s * 5.5, -8, 3), (0, 0, s * 0.03), "head")
        p.box(h, (-4.5 if s > 0 else -1.5, -7, -8), (6, 13, 10), bone)
        p.box(h, (-3.5 if s > 0 else -0.5, -8.6, -6), (4, 2, 7), pale)
    for side, s in SIDES:
        for n, (lift, bend) in enumerate(ARMS):
            a = p.part(f"limb{n}_{side}", (s * (8 - n * 0.3), -18 + n * 3.2, 1.5 - n * 0.4), (0, 0, -s * math.radians(lift)), "chest", ("nod", n * 1.1 + s, 0.25))
            p.box(a, (-1.5, 0, -1.5), (3, 16, 3), bone)
            f = p.part(f"limb{n}_{side}_fore", (0, 17, 0), (0, 0, s * math.radians(bend)), a, ("dangle", n * 0.9 + s, 0.2))
            p.box(f, (-2.5, -2.5, -2.5), (5, 5, 5), pale)
            p.box(f, (-1.5, 2, -1.5), (3, 17, 3), bone)
            h = p.part(f"limb{n}_{side}_hand", (0, 19, 0), (0, 0, 0), f, ("dangle", n * 1.3 + s, 0.3))
            p.box(h, (-2.5, 0, -1.5), (5, 4, 3), dim)
            for k in range(4):
                c = p.part(f"finger{n}_{side}{k}", (-1.9 + k * 1.25, 4, 0), (0, 0, (1.5 - k) * 0.09), h)
                p.box(c, (-0.5, 0, -0.5), (1, 5, 1), dim)
        # Two small ones in front, held as if in prayer.
        a = p.part("arm_" + side, (s * 5, -12, -4), (-0.5, 0, -s * 0.35), "chest", ("nod", s, 0.2))
        p.box(a, (-1, 0, -1), (3, 9, 3), pale)
        f = p.part(f"arm_{side}_fore", (0.5, 9, 0), (-1.6, s * 0.6, 0), a)
        p.box(f, (-1, -1, -1), (3, 9, 3), pale)
        h = p.part("hand_" + side, (0.5, 8, 0), (0, 0, 0), f)
        p.box(h, (-1.5, 0, -1), (3, 3, 2), dim)
        for k in range(3):
            c = p.part(f"small_{side}{k}", (-1 + k, 3, 0), (0, 0, (1 - k) * 0.08), h)
            p.box(c, (-0.5, 0, -0.5), (1, 3, 1), dim)

    r = p.part("rage_chest", (0, 0, 0), (0, 0, 0), "chest")
    p.box(r, (-5, -15.6, -5), (7, 6, 10), cracks())
    p.box(r, (1, -8, -5), (6, 4, 10), cracks())
    p.box(p.part("rage_mask", (0, 0, 0), (0, 0, 0), "mask_l"), (-2.6, -1, -8.6), (5, 5, 10), cracks())
    p.box(p.part("rage_leg", (0, 0, 0), (0, 0, 0), "leg_r"), (-2.6, 3, -2.6), (5, 7, 5), cracks())
    p.box(p.part("rage_limb_a", (0, 0, 0), (0, 0, 0), "limb1_r"), (-2, 5, -2), (4, 7, 4), cracks())
    p.box(p.part("rage_limb_b", (0, 0, 0), (0, 0, 0), "limb2_l_fore"), (-2, 5, -2), (4, 8, 4), cracks())
    stand(p)
    p.paint()
    return p


# ---- animations ----
B = "vhoor"
ALL = range(5)
# The left side is mirrored when it is written, so both get the same values. Turns long arms on one side or both: x forward (negative), z further up (positive), and how far the lower arm bends forward.
def ARM(n, side, x=0.0, up=0.0, fore=0.0, twist=0.0):
    return {f"limb{n}_{side}": f"{x:g} {-twist:g} {up:g}", f"limb{n}_{side}_fore": f"{fore:g} 0 0"}


def BOTH(x=0.0, up=0.0, fore=0.0, on=ALL):
    return plus(*(ARM(n, side, x, up, fore) for n in on for side in "rl"))


# All arms along the body, as if there were only two.
FOLD = plus(*(ARM(n, side, 0.05 * n, math.radians(16 - ARMS[n][0]), 0) for n in ALL for side in "rl"))
# All of them stretched towards the ground in front.
DOWN = plus(*({f"limb{n}_{side}": f"{-0.75 - 0.12 * n:g} 0 {-1 * math.radians(ARMS[n][0] - 22 - n * 7):g}", f"limb{n}_{side}_fore": f"{0.3:g} 0 {1 * math.radians(ARMS[n][1]):g}"} for n in ALL for side in "rl"))
LOW = lambda y: {"pos:hips": f"0 {y:g} 0", "leg_*": f"{-0.045 * y:g} 0 0", "leg_*_shin": f"{0.09 * y:g} 0 0", "leg_*_foot": f"{-0.045 * y:g} 0 0"}
BEND = lambda x, y=0.0, z=0.0: {"waist": f"{x * 0.5:g} {y * 0.5:g} {z * 0.5:g}", "chest": f"{x * 0.5:g} {y * 0.5:g} {z * 0.5:g}"}
OPEN = lambda k: {"mask_r": f"0 {0.5 * k:g} {-0.12 * k:g}", "mask_l": f"0 {-0.5 * k:g} {0.12 * k:g}"}
CLOSED = plus(LOW(2), FOLD, BEND(0.15), {"head": ".25 0 0"})
# It cries out, but nothing is heard.
CRY = plus(LOW(1), BEND(-0.3), BOTH(0, 0.14, 0.1), OPEN(1), {"head": "-.35 0 0", "arm_*": ".2 0 .8"})
SLUMP = plus(LOW(9), BEND(0.9), BOTH(-0.35, -0.7, 0.4), {"head": ".6 0 0", "arm_*": ".3 0 0"}, OPEN(0.25))
HURT = plus(BEND(-0.25, 0.3), BOTH(0.1, 0.1), {"head": "-.3 .4 .2"}, OPEN(0.4))
FALLEN = plus({"pos:hips": "0 25 8", "hips": "1.4 0 0", "leg_*": "-.05 0 0", "leg_*_foot": ".6 0 0"}, BOTH(-0.15, -0.35, 0.1), BEND(0.05), {"head": "-.3 .5 0"}, OPEN(1))
CURLED = plus(LOW(7), FOLD, BEND(0.5), {"head": ".5 0 0", "arm_*": "-.2 0 0"})
common(B, CLOSED, CRY, SLUMP, HURT, FALLEN, CURLED, parts=("head", "chest"), ground=None, sink=16)

# The highest hands meet in front of it.
WIDE = plus(LOW(1), BEND(-0.2), BOTH(0.15, -0.3, 0, (0, 1)), {"head": "-.1 0 0"})
MEET = lambda n: {**{f"limb{n}_{side}": f"{-1.25:g} {-1 * 0.35:g} {-1 * math.radians(ARMS[n][0] - 32):g}" for side in "rl"}, **{f"limb{n}_{side}_fore": "-.1 0 0" for side in "rl"}}
CLAPPED = plus(LOW(4), BEND(0.45), MEET(0), MEET(1), {"head": "-.2 0 0"})
add(B, "clap", 76, ("0", {}), ("20", WIDE), ("26!", CLAPPED), ("36", CLAPPED), ("46", WIDE), ("52!", CLAPPED), ("60", CLAPPED), ("76", {}), glow="0 1 | 26 3 | 40 1 | 52 3 | 76 1", ground=None)
# One hand after the other comes down on somebody.
UP = plus(LOW(1), BEND(-0.25), BOTH(0.2, 0.35, -0.2), {"head": ".1 0 0"})
STAB = lambda n, side: {f"limb{n}_{side}": f"{-0.85:g} 0 {-1 * math.radians(ARMS[n][0] - 28):g}", f"limb{n}_{side}_fore": f".2 0 {1 * math.radians(ARMS[n][1]):g}"}
STABS = [(0, "r"), (1, "l"), (2, "r"), (0, "l"), (1, "r"), (2, "l")]
_reach = [("0", {}), ("16", UP)]
for _i, (_n, _s) in enumerate(STABS):
    _p = {**UP, **STAB(_n, _s), **BEND(0.2, 0.25 * (1 if _s == "r" else -1))}
    _reach += [(f"{26 + _i * 9}!", _p), (str(30 + _i * 9), _p)]
add(B, "reach", 106, *_reach, ("88", UP), ("106", {}), glow="0 1 | 16 2 | 26 3 | 75 3 | 106 1", ground=None)
# All arms of one side sweep over the ground.
SIDE = lambda side, x, up: plus(*(ARM(n, side, x - 0.1 * n, up, 0.1) for n in ALL))
BACK_R = plus(LOW(3), BEND(0.1, 0.9), SIDE("r", 0.5, -0.5), {"head": "0 -.6 0"})
RAKED_R = plus(LOW(6), BEND(0.5, -0.9), SIDE("r", -1.0, -0.75), {"head": "-.2 .6 0"})
BACK_L = plus(LOW(3), BEND(0.1, -0.9), SIDE("l", 0.5, -0.5), {"head": "0 .6 0"})
RAKED_L = plus(LOW(6), BEND(0.5, 0.9), SIDE("l", -1.0, -0.75), {"head": "-.2 -.6 0"})
add(B, "rake", 84, ("0", {}), ("20", BACK_R), ("28!", RAKED_R), ("36", RAKED_R), ("48", BACK_L), ("55!", RAKED_L), ("64", RAKED_L), ("84", {}), glow="0 1 | 28 3 | 40 1 | 55 3 | 84 1", ground=None)
# Hands all around somebody, and then the hand in the middle.
BOWED = plus(LOW(6), BEND(0.65), DOWN, {"head": "-.4 0 0"})
add(B, "cage", 96, ("0", {}), ("20", UP), ("30!", BOWED), ("48", BOWED), ("56", plus(BOWED, MEET(0), LOW(3), {"limb0_*_fore": "-1 0 0"})), ("62!", BOWED), ("74", BOWED), ("96", {}), glow="0 1 | 30 3 | 56 3 | 62 5 | 96 1", ground=None)
# Folds up and is gone. It stands somewhere else when it opens again.
GONE = plus(LOW(6), FOLD, BEND(0.35), {"scale:body": ".9 .9 .9", "head": ".4 0 0"})
add(B, "vanish", 92, ("0", {}), ("14", CLOSED), ("20", GONE), ("50", GONE), ("56!", plus(UP, OPEN(0.8))), ("62!", BOWED), ("74", BOWED), ("92", {}), glow="0 1 | 14 .4 | 20 0 | 50 0 | 56 5 | 62 5 | 92 1", ground=None)
# It cries out without a sound, three times.
HOLD = plus(LOW(3), BEND(0.35), BOTH(-0.2, -0.3, 0.1), {"head": ".3 0 0"})
add(B, "cry", 96, ("0", {}), ("14", HOLD), ("20!", CRY), ("30", HOLD), ("38!", CRY), ("48", HOLD), ("56!", CRY), ("72", CRY), ("96", {}), glow="0 1 | 20 5 | 30 2 | 38 5 | 48 2 | 56 6 | 96 1", ground=None)
# Hands everywhere: the ground of the whole arena belongs to it.
PRAY = plus(LOW(1), BEND(-0.2), *(ARM(n, side, -0.1, math.radians(168 - ARMS[n][0]) * 0.8, 0) for n in ALL for side in "rl"), {"head": "-.3 0 0"}, OPEN(0.6))
add(B, "silence", 220, ("0", {}), ("18", PRAY), ("28!", BOWED), *shake(BOWED, 30, 150, step=6, parts=("chest",)), ("164", plus(PRAY, OPEN(1))), ("174", plus(PRAY, OPEN(1.2), BEND(-0.1))), ("180!", BOWED), ("198", BOWED), ("220", {}),
    glow="0 1 | 28 4 | 150 4 | 174 9 | 180 7 | 220 1", ground=None)
_hear = lambda s: plus(LOW(3), BEND(0.2, 0.3 * s), BOTH(0.05, 0.1), {"head": f".1 {0.6 * s:g} {0.35 * s:g}"})
add(B, "loud", 196, ("0", {}), ("14", UP), *[q for n, t in enumerate((74, 124, 174)) for q in ((str(t - 40), _hear(1 if n % 2 else -1)), (str(t - 14), plus(UP, _hear(0))), (f"{t}!", BOWED), (str(t + 8), BOWED))], ("196", {}), glow="0 1 | 34 .4 | 74 5 | 84 .4 | 124 5 | 134 .4 | 174 6 | 196 1", ground=None)
add(B, "breath", 200, ("0", {}), ("14!", BOWED), ("50", plus(BOWED, BEND(0, 0.3))), ("100", plus(BOWED, BEND(0, -0.3))), ("150", plus(BOWED, BEND(0, 0.3))), ("180", BOWED), ("200", {}), glow="0 1 | 14 3 | 30 .4 | 180 .4 | 200 1", ground=None)
