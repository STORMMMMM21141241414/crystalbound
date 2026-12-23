"""Mournhild, the Grave Warden: a mausoleum that walks, with a fan of gravestones on its back, a coffin and a spade as high as a tree.

About 5 pixels are one block in the game. Parts called rage_... appear at half health.
"""
import math

from beast_anims import plus, shake
from beast_models import SIDES
from boss_models import stand
from pal_kit import Mat as M, Pal
from story_kit import STARS, add, common, cracked, cracks

PI = math.pi
STONES = 9


def mournhild():
    p = Pal("mournhild")
    stone = M("6f7370", "868a86", "555956").spots("7c807c", 0.2, 2).spots("5f635f", 0.12, 2)
    pale = M("8a8d86", "a3a69e", "6b6e69").spots("979a92", 0.2, 2).spots("6f7a62", 0.07, 2)
    slab = M("5b5f5e", "71756f", "444847").stripes("525655", 1, 4).spots("66705c", 0.06, 2)
    robe = M("43494b", "545b5c", "30363a").stripes("394044", 0, 3)
    under = M("33383d", "434a4e", "23272c").stripes("2b3035", 0, 3)
    dark = M("1d2023", "2a2e32", "121417")
    wood = M("5f452f", "75573c", "443020").stripes("50392a", 1, 5).spots("6b4e36", 0.08, 2)
    shaft = M("5a3d27", "6e4d33", "412b1b").stripes("4c3321", 1, 3)
    iron = M("4c5254", "62696b", "383d40").spots("585f61", 0.2, 2)
    gold = M("b98f3e", "dcb45c", "8a682a")
    light = M(STARS[0], STARS[1], STARS[2]).glow()
    lamp = M("d8f4ff", "ffffff", "a4def8").glow()
    star, night = cracked(stone, 0.03), cracked(dark, 0.05)

    p.part("body", (0, 24, 0), (0, 0, 0), None)
    # A robe of stone in folds. It glides, so there are no legs, only the lowest step.
    p.part("robe_foot", (0, 0, 0), (0, 0, 0), "body")
    p.box("robe_foot", (-13, -3, -11), (26, 3, 23), slab)
    p.box("robe_foot", (-11, -9, -9), (22, 6, 19), under)
    p.part("robe", (0, -8, 0), (0, 0, 0), "body", ("nod", 0, 0.12))
    p.box("robe", (-9, -14, -7), (18, 15, 15), under)
    for n, (x, wide, up) in enumerate(((-11, 6, 13), (-4, 8, 17), (5, 6, 13))):
        p.box("robe", (x, -up, -9 if n != 1 else -10), (wide, up + 7, 4), robe)
    for side, s in SIDES:
        p.box("robe", (s * 10.5 - 2, -11, -5), (4, 17, 13), robe)
    p.box("robe", (-8, -12, 7), (16, 18, 4), robe)
    # Gravestones lean against it.
    for n, (x, z, yaw, tilt, tall) in enumerate(((-13, -9, 0.5, -0.12, 9), (13, -8, -0.55, -0.1, 11), (-15, 2, 1.5, -0.15, 12), (15, 3, -1.5, -0.12, 8))):
        g = p.part(f"grave{n}", (x, 0, z), (tilt, yaw, 0), "body")
        p.box(g, (-3.5, -tall, -1), (7, tall, 2), pale if n % 2 else slab)
        p.box(g, (-2.5, -tall - 1, -1), (5, 1, 2), pale if n % 2 else slab)

    p.part("torso", (0, -21, 0), (0, 0, 0), "body", ("nod", 0, 0.25))
    p.box("torso", (-9, -18, -6), (18, 19, 13), star)
    p.box("torso", (-7, -21, -5), (14, 3, 11), pale)
    p.box("torso", (-10, -2, -7), (20, 3, 15), slab)
    p.part("sign", (0, -10, -6.4), (0, 0, PI / 4), "torso")
    p.box("sign", (-3, -3, -0.6), (6, 6, 1), dark)
    p.box("sign", (-1, -1, -0.9), (2, 2, 1), iron)
    p.part("head", (0, -20, -1), (0.08, 0, 0), "torso", ("look", 0, 1))
    # A hood of stone, open at the front. Inside there is only a slit of light.
    p.box("head", (-7, -14, -5), (14, 3, 12), stone)
    p.box("head", (-7, -11, -5), (3, 12, 12), stone)
    p.box("head", (4, -11, -5), (3, 12, 12), stone)
    p.box("head", (-4, -11, 2), (8, 12, 5), stone)
    p.box("head", (-6, -16, -4), (12, 2, 10), slab)
    p.box("head", (-4, -11, -3), (8, 11, 5), dark)
    p.box("head", (-2.5, -7, -3.7), (5, 1, 1), light)
    p.box("head", (-4, 0, -5), (8, 2, 6), pale)

    # The fan: gravestones around its head, each with a small light at its foot.
    p.part("fan", (0, -13, 8), (0.1, 0, 0), "torso", ("nod", 1, 0.2))
    for n in range(STONES):
        turn = (n / (STONES - 1) * 2 - 1) * 1.68
        g = p.part(f"stone{n}", (0, 0, 0.35 * (n % 2)), (0, 0, turn), "fan", ("nod", n * 0.8, 0.12))
        tall = 15 + (2 if n % 2 else 0)
        mat = (pale, slab, stone)[n % 3]
        p.box(g, (-3.5, -19 - tall, -1), (7, tall, 3), mat)
        p.box(g, (-2.5, -20 - tall, -1), (5, 1, 3), mat)
        l = p.part(f"light{n}", (0, -21.5, -1.6), (0, 0, PI / 4), g)
        p.box(l, (-1.5, -1.5, -1.5), (3, 3, 3), lamp)
    # The coffin hangs on its right shoulder, the lid can open.
    p.part("coffin", (-15, -12, 8), (0.1, 0.35, -0.2), "torso", ("dangle", 0, 0.25))
    p.box("coffin", (-5, -9, 0), (10, 7, 5), wood)
    p.box("coffin", (-6, -2, 0), (12, 9, 5), wood)
    p.box("coffin", (-4, 7, 0), (8, 15, 5), wood)
    p.box("coffin", (-3.5, -7, -0.3), (7, 27, 1), M("0b1016", "101a24", "05080c").spots(STARS[0], 0.05).glow(*STARS))
    p.part("lid", (-6, 0, -0.4), (0, 0, 0), "coffin")
    p.box("lid", (1, -9, -2), (10, 7, 2), wood)
    p.box("lid", (0, -2, -2), (12, 9, 2), wood)
    p.box("lid", (2, 7, -2), (8, 15, 2), wood)
    p.box("lid", (5, -6, -2.6), (2, 16, 1), iron)
    p.box("lid", (2.5, -2, -2.6), (7, 2, 1), iron)

    for side, s in SIDES:
        a = p.part("arm_" + side, (s * 13, -16, 0), (-0.1, 0, -s * 0.2), "torso", ("arm", 0 if s < 0 else PI, 0.25))
        p.box(a, (-5, -6, -6), (10, 9, 12), pale)
        p.box(a, (-4, -7, -5), (8, 1, 10), slab)
        p.box(a, (-3, 3, -3), (6, 10, 6), robe)
        if s > 0:
            p.box(a, (1, -7.6, -5), (2, 2, 2), gold)
        f = p.part(f"arm_{side}_fore", (0, 12, 0), (-0.55, 0, s * 0.12), a)
        p.box(f, (-4, -1, -4), (8, 11, 8), star)
        p.box(f, (-4.5, 8, -4.5), (9, 2, 9), slab)
        h = p.part("hand_" + side, (0, 10, 0), (0, 0, 0), f)
        p.box(h, (-3.5, 0, -3), (7, 5, 6), night)
        for n, x in enumerate((-2.4, 0, 2.4)):
            c = p.part(f"finger{n}_{side}", (x, 4, -1.5), (0.25, 0, 0), h)
            p.box(c, (-1, 0, -1), (2, 5, 2), dark)
    # Stands upright in its left hand.
    p.part("spade", (0, 3, -2.5), (0.66, 0, 0.1), "hand_l")
    p.box("spade", (-1, -34, -1), (2, 50, 2), shaft)
    p.box("spade", (-2, -36, -2), (4, 3, 4), iron)
    p.box("spade", (-6, -49, -1), (12, 13, 2), iron)
    p.box("spade", (-4.5, -53, -1), (9, 4, 2), iron)
    p.box("spade", (-1, -47, -1.6), (2, 9, 1), dark)
    p.box("spade", (-2.5, 15, -1.5), (5, 2, 3), iron)

    # At half health the stone breaks open.
    r = p.part("rage_torso", (0, 0, 0), (0, 0, 0), "torso")
    p.box(r, (-9.5, -15, -6.5), (6, 11, 14), cracks())
    p.box(r, (3, -8, -6.5), (7, 7, 14), cracks())
    r = p.part("rage_head", (0, 0, 0), (0, 0, 0), "head")
    p.box(r, (3.6, -14.4, -5.4), (4, 9, 7), cracks())
    r = p.part("rage_robe", (0, 0, 0), (0, 0, 0), "robe")
    p.box(r, (-3, -9, -10.5), (5, 12, 4), cracks())
    for side, s in SIDES:
        p.box(p.part("rage_arm_" + side, (0, 0, 0), (0, 0, 0), "arm_" + side), (-5.4 if s < 0 else -0.6, -4, -6.4), (6, 5, 8), cracks())
    stand(p)
    p.paint()
    return p


# ---- animations ----
B = "mournhild"
# How far the fan is spread, 1 as it is.
FAN = lambda k: {f"stone{n}": f"0 0 {(n / (STONES - 1) * 2 - 1) * 1.68 * (k - 1):.3f}" for n in range(STONES)}
LEAN = lambda x, y=0.0, z=0.0: {"torso": f"{x:g} {y:g} {z:g}"}
GRIP = {f"finger{n}_r": "-.5 0 0" for n in range(3)}
OPEN = lambda k: {"lid": f"0 {-1.9 * k:g} 0"}
HOLD = plus(FAN(0.7), LEAN(0.1), {"head": ".3 0 0", "arm_*": "-.15 0 .1", "arm_*_fore": "-.25 0 0", "spade": ".4 0 0"})
SHOUT = plus(FAN(1.12), LEAN(-0.16), {"head": "-.35 0 0", "arm_r": "-.5 0 1.0", "arm_r_fore": "-.5 0 0", "arm_l": "-.35 0 -.5", "arm_l_fore": "-.3 0 0", "spade": ".6 0 .4"}, GRIP, OPEN(0.5))
# Leans on its spade, the head hangs down to where players reach it.
SLUMP = plus(FAN(0.35), LEAN(1.05), {"head": ".45 0 0", "arm_r": "-1.2 0 .3", "arm_r_fore": ".2 0 0", "arm_l": "-1.1 0 -.1", "arm_l_fore": ".1 0 0", "spade": "-.1 0 0", "robe": ".12 0 0"}, OPEN(0.3))
HURT = plus(FAN(0.9), LEAN(-0.12, 0.15, 0.08), {"head": "-.3 .2 .1", "arm_*": "-.3 0 .4"})
FALLEN = plus(FAN(0.15), {"body": "1.5 0 0", "head": "-.2 .3 0", "arm_*": "-.1 0 .8", "arm_*_fore": ".4 0 0", "spade": "-.4 0 .6"}, OPEN(1))
# A tomb with a closed fan. Nobody would think that it can move.
CURLED = plus(FAN(0.08), LEAN(0), {"head": ".45 0 0", "pos:head": "0 6 0", "arm_*": ".08 0 -.1", "arm_*_fore": "-.9 0 .5", "spade": ".86 0 -.55"})
common(B, HOLD, SHOUT, SLUMP, HURT, FALLEN, CURLED, parts=("head", "torso", "fan"), ground=None, sink=20)

# The spade from above, blade first.
UP = plus(FAN(1.1), LEAN(-0.25), {"head": "-.1 0 0", "arm_l": "-2.5 0 .15", "arm_l_fore": "-.4 0 0", "spade": "2.35 0 0", "arm_r": ".25 0 .4"})
DOWN = plus(FAN(0.6), LEAN(0.55), {"head": "-.35 0 0", "arm_l": "-1.15 0 .2", "arm_l_fore": ".4 0 0", "spade": "2.0 0 0", "arm_r": ".4 0 .5"})
add(B, "spade", 66, ("0", {}), ("16", UP), ("26", plus(UP, LEAN(-0.3))), ("32!", DOWN), ("35", plus(DOWN, LEAN(0.5))), ("46", DOWN), ("66", {}), glow="0 1 | 26 2.5 | 32 4 | 44 1.5 | 66 1", ground=None)
# Sweeps with it from its left to its right.
WIND = plus(FAN(0.9), LEAN(0.12, -0.75), {"head": "0 .7 0", "arm_l": "-.9 .1 -1.0", "arm_l_fore": ".3 0 0", "spade": "1.75 0 0", "arm_r": "-.4 0 .3"})
PASS = plus(FAN(0.9), LEAN(0.3, 0.8), {"head": "-.1 -.65 0", "arm_l": "-1.2 .5 .2", "arm_l_fore": ".45 0 0", "spade": "1.95 0 0", "arm_r": ".5 0 .6"})
add(B, "sweep", 60, ("0", {}), ("15", WIND), ("25", plus(WIND, LEAN(0.14, -0.85))), ("34~", PASS), ("42", PASS), ("60", {}), glow="0 1 | 25 2 | 34 3 | 60 1", ground=None)
# Points at the ground, and it opens.
POINT = plus(FAN(1.05), LEAN(0.15), {"head": ".2 0 0", "arm_r": "-1.4 0 .2", "arm_r_fore": ".35 0 0"}, GRIP)
PULL = plus(FAN(0.75), LEAN(-0.12), {"head": ".1 0 0", "arm_r": "-1.75 0 .35", "arm_r_fore": "-.9 0 0"}, {f"finger{n}_r": ".7 0 0" for n in range(3)})
add(B, "graves", 80, ("0", {}), ("14", POINT), *shake(POINT, 17, 32, parts=("hand_r", "head")), ("40!", PULL), ("52", PULL), ("80", {}), glow="0 1 | 14 2 | 32 3 | 40 4.5 | 80 1", ground=None)
# Knocks on the ground with the spade, and they rise.
LIFT = plus(FAN(0.8), LEAN(-0.05), {"head": "-.1 0 0", "pos:spade": "0 -9 0", "arm_l": "-.35 0 0", "arm_l_fore": "-.45 0 0", "arm_r": "-.5 0 .6"})
KNOCK = plus(FAN(1.12), LEAN(0.08), {"head": ".25 0 0", "pos:spade": "0 2 0", "arm_r": "-.7 0 .9", "arm_r_fore": "-.6 0 0"}, GRIP)
RISE = plus(FAN(1.15), LEAN(-0.12), {"head": "-.3 0 0", "arm_r": "-1.3 0 1.0", "arm_r_fore": "-.5 0 0"}, GRIP)
add(B, "raise", 86, ("0", {}), ("12", LIFT), ("18!", KNOCK), ("28", LIFT), ("34!", KNOCK), ("46", RISE), ("62", RISE), ("86", {}), glow="0 1 | 18 3 | 24 1.5 | 34 5 | 62 3 | 86 1", ground=None)
# Gravestones leave the fan and fall from the sky.
SPREAD = plus(FAN(1.1), LEAN(-0.1), {"head": "-.35 0 0", "arm_*": "-.6 0 1.1", "arm_*_fore": "-.5 0 0", "spade": ".7 0 .6"})
GONE = lambda on: {f"pos:stone{n}": "0 -16 0" if on else "0 0 0" for n in range(1, STONES, 2)} | {f"scale:stone{n}": "0.01 0.01 0.01" if on else "1 1 1" for n in range(1, STONES, 2)}
add(B, "stones", 88, ("0", GONE(False)), ("16", plus(SPREAD, GONE(False))), ("24!", plus(SPREAD, LEAN(0.05), GONE(True))), ("62", plus(SPREAD, GONE(True))), ("76", plus(FAN(1), GONE(False))), ("88", GONE(False)), glow="0 1 | 16 3 | 24 5 | 62 2 | 88 1", ground=None)
# The coffin opens, and souls come out in a stream.
TURNED = plus(FAN(0.85), LEAN(0.12, 0.5), {"head": "0 -.45 0", "arm_r": ".5 0 .9", "arm_r_fore": "-.7 0 0", "coffin": "0 .3 .1"})
WIDE = plus(TURNED, OPEN(1), LEAN(0.2, 0.55))
add(B, "coffin", 104, ("0", {}), ("18", TURNED), ("26!", WIDE), *shake(WIDE, 29, 77, parts=("coffin", "head")), ("84!", TURNED), ("104", {}), glow="0 1 | 18 2 | 26 5 | 77 4 | 84 1.5 | 104 1", ground=None)
# The big one: digs the whole field up, three times in a row.
PLANT = plus(FAN(1.15), LEAN(-0.2), {"head": "-.2 0 0", "arm_l": "-2.3 0 .2", "arm_l_fore": "-.5 0 0", "arm_r": "-2.0 0 -.2", "arm_r_fore": "-.7 0 0", "spade": "2.4 0 0"})
STRUCK = plus(DOWN, FAN(1.15), {"arm_r": "-1.0 0 -.1", "arm_r_fore": "-.2 0 0"})
add(B, "funeral", 190, ("0", {}), ("20", PLANT), ("34", plus(PLANT, LEAN(-0.28))), ("40!", STRUCK), *shake(STRUCK, 43, 58, parts=("head", "fan")), ("76", PLANT), ("84!", STRUCK), ("100", STRUCK), ("120", PLANT), ("128!", STRUCK), *shake(STRUCK, 131, 152, parts=("head", "fan")), ("190", {}),
    glow="0 1 | 34 3 | 40 6 | 70 3 | 84 6 | 114 3 | 128 7 | 160 3 | 190 1", ground=None)
add(B, "buried", 86, ("0", {}), ("12", POINT), ("24", plus(POINT, LEAN(0.3))), ("36!", plus(DOWN, FAN(0.6))), *shake(plus(DOWN, FAN(0.6)), 39, 54, parts=("head",)), ("66", KNOCK), ("86", {}), glow="0 1 | 24 3 | 36 5 | 54 2 | 86 1", ground=None)
_hush = plus(FAN(0.9), LEAN(0.05), {"head": ".1 0 0", "arm_r": "-1.5 0 -.5", "arm_r_fore": "-1.4 0 0", "arm_l": "-.4 0 0"})
add(B, "bell", 168, ("0", {}), ("20", LIFT), ("36", plus(LIFT, LEAN(-0.12))), *[q for t in (48, 90, 132) for q in ((str(t - 10), LIFT), (f"{t}!", KNOCK), (str(t + 8), _hush), (str(t + 24), _hush))], ("168", {}), glow="0 1 | 36 2 | 48 7 | 70 3 | 80 1 | 90 7 | 112 3 | 122 1 | 132 7 | 154 3 | 168 1", ground=None)


# ---- what it brings out of the ground ----
def fallen_knight():
    p = Pal("fallen_knight")
    iron = M("6d7678", "8c9698", "4d5557").spots("5b6466", 0.2, 1).spots("7a5a40", 0.1, 1)
    bone = M("c8c4b0", "dedac8", "a09c88").spots("b4b09c", 0.15, 1)
    dark = M("23282b", "30363a", "171b1d")
    moss = M("56604a", "68745a", "3f4836").spots("4a5440", 0.2, 1)
    cloth = M("3d5452", "4c6866", "2a3a39").stripes("344846", 0, 3)
    light = M(STARS[0], STARS[1], STARS[2]).glow()
    p.part("body", (0, 12, 0), (0.08, 0, 0))
    p.box("body", (-3, -11, -1.5), (6, 11, 3), bone)
    p.box("body", (-4.5, -12, -2.5), (9, 8, 5), iron)
    p.box("body", (-4, -2, -2.5), (8, 2, 5), dark)
    p.part("skirt", (0, 0, 0), (0, 0, 0), "body", ("nod", 0, 0.3))
    p.box("skirt", (-4, 0, -2.6), (8, 6, 1), cloth)
    p.box("skirt", (-4, 0, 1.6), (8, 7, 1), cloth)
    p.part("head", (0, -12, 0), (0.1, 0, 0.06), "body", ("look", 0, 1))
    p.box("head", (-3.5, -7, -3.5), (7, 7, 7), dark)
    p.box("head", (-4, -8, -4), (8, 4, 8), iron)
    p.box("head", (-4, -4, 1), (8, 4, 3), iron)
    p.box("head", (-1, -4, -4.4), (2, 4, 1), iron)
    p.box("head", (-3, -4, -3.8), (2, 1, 1), light)
    p.box("head", (1, -4, -3.8), (2, 1, 1), light)
    p.box("head", (-0.5, -11, -3), (1, 3, 7), cloth)
    for side, s in SIDES:
        leg = p.part(f"leg_{side}", (s * 2.2, 0, 0), (0, 0, 0), "body", ("leg", 0 if s > 0 else PI, 0.7))
        p.box(leg, (-1, 0, -1), (2, 10, 2), bone)
        p.box(leg, (-2, 4, -2), (4, 6, 4), iron if s > 0 else moss)
        p.box(leg, (-2, 10, -3), (4, 2, 5), dark)
        a = p.part(f"arm_{side}", (s * 6, -10, 0), (-0.55 if s < 0 else -0.75, 0, -s * 0.1), "body", ("arm", PI if s > 0 else 0, 1 if s < 0 else 0.3))
        p.box(a, (-2.5, -3, -2.5), (5, 5, 5), iron)
        p.box(a, (-1, 2, -1), (2, 7, 2), bone)
        p.box(a, (-1.5, 6, -1.5), (3, 3, 3), dark)
    sword = p.part("sword", (0, 8, -1), (0.35, 0, 0), "arm_r")
    p.box(sword, (-0.5, -0.5, -1), (1, 1, 4), dark)
    p.box(sword, (-2.5, -0.5, -2), (5, 1, 1), iron)
    p.box(sword, (-0.5, -1, -14), (1, 2, 12), iron)
    shield = p.part("shield", (1.5, 6, -1.5), (0.7, -0.3, 0), "arm_l")
    p.box(shield, (-4, -5, -1), (8, 7, 1), moss)
    p.box(shield, (-3, 2, -1), (6, 3, 1), moss)
    p.box(shield, (-0.5, -4, -1.5), (1, 8, 1), iron)
    p.box(shield, (-3, -1.5, -1.5), (6, 1, 1), iron)
    p.paint()
    return p


def open_grave():
    """A hole with earth around it and the stone at its head. Everything lies above the ground, the hole itself is only black."""
    p = Pal("open_grave")
    earth = M("4a3a2c", "5c4938", "35291f").spots("3c2f24", 0.25, 1).spots("6a5442", 0.1, 1)
    hole = M("08090c", "0e1016", "040507").spots(STARS[0], 0.03, 1).glow(*STARS)
    stone = M("7c807c", "969a94", "5f6360").spots("6a6e6a", 0.2, 2).spots("66705c", 0.1, 2)
    light = M(STARS[0], STARS[1], STARS[2]).glow()
    p.part("body", (0, 24, 0))
    p.box("body", (-9, -1, -14), (18, 1, 28), hole)
    for s in (-1, 1):
        p.box("body", (s * 11 - 3, -4, -14), (6, 4, 28), earth)
        p.box("body", (s * 11 - 2, -6, -8), (4, 2, 14), earth)
    p.box("body", (-12, -3, -18), (24, 3, 5), earth)
    p.part("stone", (0, 0, 15), (0.1, 0, 0.05), "body")
    p.box("stone", (-8, -20, -2), (16, 20, 4), stone)
    p.box("stone", (-6, -23, -2), (12, 3, 4), stone)
    p.box("stone", (-1, -18, -2.5), (2, 10, 1), light)
    p.box("stone", (-3, -15, -2.5), (6, 2, 1), light)
    p.paint()
    return p
