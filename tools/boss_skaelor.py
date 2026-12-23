"""Skaelor, the Sky Abbot: a robe without feet that floats in the wind, a stone face below the roof of a temple, a prayer wheel behind it.

About 5 pixels are one block in the game. Parts called rage_... appear at half health.
"""
import math

from beast_anims import plus, shake
from beast_models import SIDES
from boss_models import stand
from pal_kit import Mat as M, Pal
from story_kit import add, common, cracked, cracks

PI = math.pi
WHEEL = 25


def skaelor():
    p = Pal("skaelor")
    white = M("dde4ea", "f2f7fa", "b9c4ce").stripes("cdd6de", 0, 4)
    blue = M("8fb0cc", "a9c6dd", "6f90ae").stripes("82a4c2", 0, 4)
    teal = M("2f7288", "3f8aa0", "205466").stripes("2a687c", 0, 5)
    gold = M("c8982e", "e8bc50", "946c1c").spots("d8a840", 0.2, 1)
    red = M("a83c2e", "c4523e", "7c281e").spots("963428", 0.2, 2)
    stone = M("8c8a88", "a4a2a0", "6a6866").spots("7c7a78", 0.2, 1)
    grey = cracked(stone, 0.05)
    dark = M("14181e", "1e242c", "0a0c10")
    light = M("fff8e0", "ffffff", "ffe8b0").glow()

    p.part("body", (0, 24, 0), (0, 0, 0), None, ("nod", 0, 0.05))
    p.part("robe_foot", (0, -2, 0), (0, 0, 0), "body", ("twitch", 0, 0.15))
    p.box("robe_foot", (-13, -8, -9), (26, 8, 18), white)
    for i, x in enumerate((-10, -5, 5, 10)):
        t = p.part(f"tail{i}", (x, -1, 7), (0.35, 0, x * 0.02), "robe_foot", ("dangle", i * 1.4, 0.8))
        p.box(t, (-2, 0, -1), (4, 9 + i % 2 * 3, 1), blue if i % 2 else teal)
    p.part("skirt", (0, -9, 0), (0, 0, 0), "body", ("twitch", 1, 0.12))
    p.box("skirt", (-11, -8, -8), (22, 9, 16), blue)
    p.part("waist", (0, -8, 0), (0, 0, 0), "skirt", ("twitch", 2, 0.1))
    p.box("waist", (-9, -8, -7), (18, 9, 14), white)
    p.box("waist", (-9.6, -3, -7.6), (19, 3, 15), teal)
    p.part("chest", (0, -8, 0), (0, 0, 0), "waist", ("nod", 1, 0.12))
    p.box("chest", (-10, -10, -7), (20, 11, 14), blue)
    p.box("chest", (-11, -12, -7.6), (22, 4, 15), teal)
    # The stole hangs from the neck to the hem.
    stole = p.part("stole", (0, -10, -8), (0, 0, 0), "chest", ("dangle", 0, 0.12))
    p.box(stole, (-4, 0, -1), (8, 34, 1), teal)
    p.box(stole, (-1.5, 1, -1.6), (3, 32, 1), gold)
    p.part("head", (0, -12, 0), (0, 0, 0), "chest", ("look", 0, 1))
    p.box("head", (-4.5, -9, -5), (9, 9, 9), grey)
    p.box("head", (-3.5, -6, -5.4), (2, 1, 1), dark)
    p.box("head", (1.5, -6, -5.4), (2, 1, 1), dark)
    p.box("head", (-3, -5.6, -5.6), (1, 1, 1), light)
    p.box("head", (2, -5.6, -5.6), (1, 1, 1), light)
    p.box("head", (-1, -5.5, -6), (2, 3, 1), stone)
    p.box("head", (-2, -2, -5.4), (4, 1, 1), dark)
    p.box("head", (-1.5, -1, -5.6), (3, 5, 2), white)
    p.part("roof", (0, -9, 0), (0, 0, 0), "head")
    p.box("roof", (-14, -3, -12), (28, 3, 24), gold)
    for y, w in ((-5, 22), (-7, 16), (-9, 10)):
        p.box("roof", (-w / 2, y, -w / 2 + 1), (w, 2, w - 2), white)
    p.box("roof", (-2, -12, -2), (4, 3, 4), gold)
    for i, (x, z) in enumerate(((-12, -10), (12, -10), (-12, 10), (12, 10))):
        b = p.part(f"bell{i}", (x, 0, z), (0, 0, 0), "roof", ("dangle", i * 1.9, 0.7))
        p.box(b, (-0.5, 0, -0.5), (1, 6, 1), red)
        p.box(b, (-1.5, 6, -1.5), (3, 3, 3), gold)
    # The wheel of prayers.
    p.part("wheel", (0, -7, 11), (0, 0, 0), "chest", ("spin", 0, 0.12))
    for i in range(24):
        a = i * PI / 12
        b = p.part(f"rim{i}", (math.sin(a) * WHEEL, -math.cos(a) * WHEEL, 0), (0, 0, a), "wheel")
        if i % 4 == 0:
            p.box(b, (-3.5, -3.5, -2.5), (7, 7, 5), gold)
            p.box(p.part(f"lamp{i}", (0, 0, -3), (0, 0, PI / 4), b, ("pulse", i, 0.5)), (-1.5, -1.5, -0.4), (3, 3, 1), light)
        else:
            p.box(b, (-3, -2.5, -1.5), (6, 5, 3), red)
        p.box(b, (-3, 5, -1), (6, 1, 2), gold)
    # Long strips of cloth in the wind, like wings.
    for side, s in SIDES:
        for i, (turn, length, mat) in enumerate(((-0.55, 30, blue), (-0.1, 36, teal), (0.35, 32, white), (0.8, 26, blue))):
            a = p.part(f"strip{i}_{side}", (s * 9, -7 + i, 6), (0, s * 0.3, s * turn), "chest", ("flap", i * 0.5, 0.35))
            p.box(a, (0 if s > 0 else -length / 2, -2, -0.5), (length // 2, 4, 1), mat)
            b = p.part(f"strip{i}_{side}_end", (s * length / 2, 0, 0), (0, s * 0.25, s * 0.1), a, ("flap", i * 0.5 + 1, 0.5))
            p.box(b, (0 if s > 0 else -length / 2, -2, -0.5), (length // 2, 4, 1), mat)
            p.box(b, (s * length / 2 - (0 if s > 0 else 0) - 1, -2.5, -1), (2, 5, 2), gold)
        phase = 0 if s < 0 else PI
        a = p.part("arm_" + side, (s * 11, -9, -1), (-0.25, 0, -s * 0.55), "chest", ("arm", phase, 0.2))
        p.box(a, (-3.5, -2, -3.5), (7, 14, 7), white)
        p.box(a, (-4.5, -3, -4.5), (9, 5, 9), teal)
        f = p.part(f"arm_{side}_fore", (0, 12, 0), (-0.45, 0, s * 0.35), a)
        p.box(f, (-4, -1, -4), (8, 8, 8), white)
        p.box(f, (-5, 4, -5), (10, 9, 10), blue)
        p.box(f, (-5.6, 11, -5.6), (11, 2, 11), gold)
        h = p.part("hand_" + side, (0, 13, 0), (-0.05, 0, 0), f)
        p.box(h, (-3, 0, -2), (6, 5, 4), grey)
        for n, x in enumerate((-2.5, -0.5, 1.5)):
            c = p.part(f"finger{n}_{side}", (x + 0.5, 5, -0.5), (0.15, 0, 0), h)
            p.box(c, (-0.5, 0, -1), (1, 5, 2), grey)
        t = p.part("thumb_" + side, (-s * 3, 1, -1), (-0.2, 0, s * 0.5), h)
        p.box(t, (-0.5, 0, -1), (1, 4, 2), grey)

    r = p.part("rage_chest", (0, 0, 0), (0, 0, 0), "chest")
    p.box(r, (3, -9, -7.7), (8, 8, 9), cracks())
    p.box(r, (-10.6, -6, -7.6), (6, 5, 8), cracks())
    r = p.part("rage_skirt", (0, 0, 0), (0, 0, 0), "skirt")
    p.box(r, (-11.6, -8.5, -8.6), (8, 7, 10), cracks())
    r = p.part("rage_robe", (0, 0, 0), (0, 0, 0), "robe_foot")
    p.box(r, (5, -8.6, -9.6), (9, 6, 10), cracks())
    r = p.part("rage_roof", (0, 0, 0), (0, 0, 0), "roof")
    p.box(r, (4, -5.6, -9.6), (8, 3, 10), cracks())
    for side, s in SIDES:
        p.box(p.part("rage_arm_" + side, (0, 0, 0), (0, 0, 0), f"arm_{side}_fore"), (-5.5, 3.5, -5.5), (6, 6, 7), cracks())
    stand(p)
    p.paint()
    return p


# ---- animations ----
B = "skaelor"
RISE = lambda y: {"pos:body": f"0 {-y:g} 0"}
SPIN = lambda a: {"wheel": f"0 0 {a:g}"}
BEND = lambda x, y=0.0: {"skirt": f"{x * 0.2:g} {y * 0.2:g} 0", "waist": f"{x * 0.4:g} {y * 0.4:g} 0", "chest": f"{x * 0.4:g} {y * 0.4:g} 0", "stole": f"{-x * 0.6:g} 0 0"}
FAN = lambda z: {f"strip{i}_{side}": f"0 0 {s * z * k:g}" for side, s in SIDES for i, k in ((0, -1), (1, -0.4), (2, 0.4), (3, 1))}
WINGS = lambda z: {f"strip{i}_{side}": f"0 0 {s * z:g}" for side, s in SIDES for i in range(4)}
TAILS = lambda x: {f"tail{i}": f"{x:g} 0 0" for i in range(4)}
OPEN = {"finger0_*": "-.3 0 .3", "finger1_*": "-.3 0 0", "finger2_*": "-.3 0 -.3"}
FIST = {f"finger{n}_*": "1.6 0 0" for n in range(3)}
PRAY = {"arm_*": "-1.05 0 -.35", "arm_*_fore": "-1.25 0 .1", "hand_*": "-.3 0 0"}
HOLD = plus(RISE(3), BEND(0.1), PRAY, {"head": ".25 0 0"})
SHOUT = plus(RISE(9), BEND(-0.25), OPEN, FAN(0.45), {"head": "-.35 0 0", "arm_*": "-.6 0 1.1", "arm_*_fore": "-.3 0 -.3", "scale:wheel": "1.12 1.12 1"}, TAILS(-.5))
SLUMP = plus(RISE(-1), BEND(1.3), WINGS(0.6), {"head": ".6 0 0", "arm_*": "-1.1 0 .35", "arm_*_fore": ".3 0 0", "scale:wheel": ".85 .85 1"})
HURT = plus(BEND(-0.2, 0.25), {"head": "-.25 .3 .1", "arm_*": "-.3 0 .4"})
FALLEN = plus(RISE(-5), BEND(1.7, 0.2), WINGS(0.9), {"head": ".6 .3 .4", "pos:head": "2 3 -3", "arm_r": "-.7 0 1.0", "arm_l": "-.3 0 1.2", "arm_*_fore": ".3 0 0", "scale:wheel": ".7 .7 1", "pos:wheel": "0 14 6"})
CURLED = plus(RISE(-1), WINGS(0.7), PRAY, {"head": ".45 0 0", "scale:wheel": ".6 .6 1"})
common(B, HOLD, SHOUT, SLUMP, HURT, FALLEN, CURLED, parts=("head", "chest"), ground=None, sink=16)

LIFT = plus(RISE(7), BEND(-0.2, 0.5), OPEN, {"head": "-.1 -.4 0", "arm_r": "-2.6 0 .2", "arm_r_fore": "-.4 0 0", "arm_l": "-.4 0 .6"})
DROP = plus(RISE(0), BEND(0.8, -0.35), OPEN, {"head": "-.35 .3 0", "arm_r": "-1.35 0 0", "arm_r_fore": ".5 0 0", "hand_r": "-1.2 0 0", "arm_l": ".3 0 .7"})
add(B, "palm", 58, ("0", {}), ("15", LIFT), ("24", plus(LIFT, RISE(8))), ("30!", DROP), ("40", DROP), ("58", {}), glow="0 1 | 24 2 | 30 3.5 | 42 1.5 | 58 1", ground=None)
WIND = plus(RISE(4), BEND(0.05, 1.0), OPEN, {"head": "0 -.8 0", "arm_r": "-1.2 .4 1.2", "arm_r_fore": ".2 0 0", "arm_l": "-.2 0 .4"})
SWING = plus(RISE(2), BEND(0.35, -1.0), OPEN, {"head": "-.1 .8 0", "arm_r": "-1.35 -.7 -.2", "arm_r_fore": ".4 0 0", "arm_l": ".3 0 .6"})
add(B, "sleeve", 58, ("0", {}), ("16", WIND), ("23", plus(WIND, BEND(0.05, 0.12))), ("31~", SWING), ("40", SWING), ("58", {}), glow="0 1 | 23 2 | 31 3 | 58 1", ground=None)
# Breathes in, and pushes the air away with both palms.
DRAW = plus(RISE(5), BEND(-0.2), OPEN, WINGS(-0.4), {"arm_*": "-.8 0 .5", "arm_*_fore": "-1.6 0 0", "head": "-.15 0 0"}, TAILS(.5))
PUSH = plus(RISE(4), BEND(0.3), OPEN, WINGS(0.35), {"arm_*": "-1.5 0 .1", "arm_*_fore": ".45 0 0", "hand_*": "-1.2 0 0", "head": "-.1 0 0"}, TAILS(-.9))
add(B, "gale", 110, ("0", {}), ("18", DRAW), ("26!", PUSH), *shake(PUSH, 29, 88, parts=("head", "arm_r", "arm_l")), ("110", {}), glow="0 1 | 18 2 | 26 5 | 88 3 | 110 1", ground=None)
# The other way round: everybody is drawn to him, and then it bursts.
CALL = plus(RISE(8), BEND(-0.25), OPEN, FAN(0.4), {"arm_*": "-1.3 0 1.2", "arm_*_fore": ".1 0 0", "head": "-.2 0 0"})
CLAP = plus(RISE(1), BEND(0.35), OPEN, FAN(-0.2), {"arm_*": "-1.5 -.45 -.1", "arm_*_fore": ".1 0 0", "head": ".2 0 0", "scale:wheel": "1.25 1.25 1"})
add(B, "breath", 96, ("0", {}), ("14", CALL), *shake(CALL, 17, 56, parts=("head",)), ("60", CALL), ("66!", CLAP), ("76", CLAP), ("96", {}), glow="0 1 | 14 3 | 60 5 | 66 8 | 76 3 | 96 1", ground=None)
# The strips strike like blades.
READY = plus(RISE(6), BEND(-0.1), FAN(0.7), {"arm_*": "-.7 0 .9", "arm_*_fore": "-.9 0 0", "head": ".1 0 0"})
CUT = plus(RISE(4), BEND(0.35), FAN(-0.5), {"arm_*": "-1.4 0 .1", "arm_*_fore": ".2 0 0", "head": "-.1 0 0"})
add(B, "strips", 92, ("0", {}), ("16", READY), ("26!", CUT), ("38", READY), ("46!", CUT), ("58", READY), ("66!", CUT), ("74", CUT), ("92", {}), glow="0 1 | 26 4 | 38 2 | 46 4 | 58 2 | 66 4 | 92 1", ground=None)
# Strikes the wheel like a bell.
add(B, "bell", 84, ("0", {}), ("14", plus(HOLD, RISE(6))), ("22!", plus(SHOUT, SPIN(0.5))), ("34", plus(HOLD, RISE(6))), ("42!", plus(SHOUT, SPIN(1))), ("54", plus(HOLD, RISE(6))), ("62!", plus(SHOUT, SPIN(1.5))), ("70", plus(SHOUT, SPIN(1.57))), ("84", SPIN(1.57)),
    glow="0 1 | 22 6 | 34 2 | 42 6 | 54 2 | 62 7 | 84 1", ground=None)
# A stamp with the wheel that breaks the ground.
HIGH = plus(RISE(18), BEND(-0.2), FIST, FAN(0.4), {"arm_*": "-2.7 0 .25", "arm_*_fore": "-.2 0 0", "head": ".2 0 0"})
CRUSH = plus(RISE(-1), BEND(0.9), FIST, FAN(-0.3), {"arm_*": "-1.25 0 0", "arm_*_fore": ".4 0 0", "head": "-.4 0 0"})
add(B, "sunder", 90, ("0", {}), ("20", HIGH), ("38", plus(HIGH, RISE(3))), ("46!", CRUSH), ("62", CRUSH), ("90", {}), glow="0 1 | 38 4 | 46 7 | 62 2 | 90 1", ground=None)
# High above everybody, in the middle of the storm.
SOAR = plus(RISE(24), BEND(-0.1), OPEN, FAN(0.45), {"arm_*": "-.5 0 1.25", "arm_*_fore": "-.2 0 0", "head": ".35 0 0", "scale:wheel": "1.4 1.4 1"}, TAILS(.6))
add(B, "ascend", 210, ("0", {}), ("24", plus(SOAR, SPIN(0.6))), ("150", plus(SOAR, SPIN(12.57))), ("164", plus(HIGH, RISE(12), SPIN(12.57))), ("176!", plus(CRUSH, SPIN(12.57))), ("194", plus(CRUSH, SPIN(12.57))), ("210", SPIN(12.566)),
    glow="0 1 | 24 5 | 150 6 | 176 9 | 194 2 | 210 1", ground=None)
_up = plus(RISE(14), BEND(-0.25), OPEN, FAN(0.45), {"arm_*": "-2.4 0 .6", "arm_*_fore": "-.1 0 0", "head": "-.3 0 0"}, TAILS(.4))
add(B, "updraft", 230, ("0", {}), ("18!", plus(_up, SPIN(0.6))), ("100", plus(_up, SPIN(4))), ("112!", plus(CLAP, RISE(10), SPIN(4.4))), ("132", plus(_up, SPIN(5))), ("170", plus(_up, SPIN(6.5))), ("178!", plus(CLAP, RISE(10), SPIN(6.9))), ("200", plus(_up, SPIN(8))), ("230", SPIN(12.566)), glow="0 1 | 18 5 | 100 3 | 112 8 | 132 3 | 178 8 | 200 2 | 230 1", ground=None)
_bead = lambda s: plus(RISE(5), BEND(0.2, 0.4 * s), OPEN, {"head": "0 0 0", ("arm_r" if s > 0 else "arm_l"): "-1.6 0 0", ("arm_l" if s > 0 else "arm_r"): "-.7 0 .8"})
add(B, "beads", 170, ("0", {}), ("16", plus(HOLD, RISE(6))), *[q for n, t in enumerate((28, 48, 68, 88, 104)) for q in ((str(t - 6), plus(READY, RISE(1))), (f"{t}!", _bead(1 if n % 2 else -1)))], ("120", plus(HOLD, RISE(6))), ("150", plus(HOLD, RISE(5))), ("170", {}), glow="0 1 | 28 4 | 104 4 | 120 2 | 170 1", ground=None)
