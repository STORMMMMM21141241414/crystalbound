"""Orrevane, the Fallen Star: a blazing core, held by eight arms of black rock. Broken pieces with small stars float around it.

About 5 pixels are one block in the game. Parts called rage_... appear at half health.
"""
import math

from beast_anims import plus, shake
from beast_models import SIDES
from boss_models import stand
from pal_kit import Mat as M, Pal
from story_kit import add, common, cracked, cracks

PI = math.pi
# Three pairs of arms: how far they are lifted (0 hangs down), how wide and how long the first piece is.
RAYS = [(141, 8, 12), (96, 12, 15), (50, 11, 15)]


def orrevane():
    p = Pal("orrevane")
    rock = cracked(M("4a434c", "5c545e", "363038").spots("403a44", 0.25, 2), 0.03)
    dark = cracked(M("3a343e", "4a424e", "28242c").spots("302a34", 0.25, 2), 0.02)
    heart = M("fff6d0", "fffdf0", "ffe9a0").spots("ffffff", 0.3, 3).glow()
    flame = M("ffc048", "ffe08a", "f0922c").spots("ffdc80", 0.25, 2).glow()
    ember = M("f08a28", "ffb850", "d06a18").spots("ffd070", 0.2, 1).glow()
    ice = M("a8e4ff", "dcf6ff", "78c4f0").spots("ffffff", 0.2, 1).glow()

    p.part("body", (0, 24, 0), (0, 0, 0), None, ("nod", 0, 0.03))
    p.part("hips", (0, -60, 0), (0, 0, 0), "body", ("twitch", 0, 0.1))
    # Cubes turned into each other, so that it is almost round and never the same from two sides.
    c = p.part("core", (0, 0, 0), (0, 0, 0), "hips", ("pulse", 0, 0.12))
    p.box(c, (-9, -9, -9), (18, 18, 18), heart)
    p.box(c, (-12, -5, -5), (24, 10, 10), heart)
    p.box(c, (-5, -12, -5), (10, 24, 10), heart)
    for n, turn in enumerate(((PI / 4, 0, 0), (0, PI / 4, 0), (0, 0, PI / 4))):
        p.box(p.part(f"core{n}", (0, 0, 0), turn, c), (-8.5, -8.5, -8.5), (17, 17, 17), (heart, flame, heart)[n])
    s = p.part("shell", (0, 0, 0), (0.5, 0.4, 0.3), "hips", ("spin", 0, 0.12))
    p.box(s, (-10, -10, -10), (20, 20, 20), flame)

    # The arm that points up, and the one it stands on.
    a = p.part("head", (0, 0, 0), (0, 0, PI), "hips", ("twitch", 1, 0.2))
    p.box(a, (-7, 13, -6), (14, 16, 12), rock)
    b = p.part("head_fore", (0, 30, 0), (0, 0, 0), a, ("twitch", 1.6, 0.3))
    p.box(b, (-5, 0, -4), (10, 13, 8), dark)
    t = p.part("head_tip", (0, 14, 0), (0, 0, 0), b, ("twitch", 2.2, 0.4))
    p.box(t, (-2.5, 0, -2), (5, 9, 5), ice)
    a = p.part("root", (0, 0, 0), (0, 0, 0), "hips", ("twitch", 2, 0.1))
    p.box(a, (-7, 13, -6), (14, 16, 12), rock)
    b = p.part("root_fore", (0, 30, 0), (0, 0, 0), a, ("twitch", 2.4, 0.15))
    p.box(b, (-5, 0, -4), (10, 13, 8), dark)
    t = p.part("root_foot", (0, 14, 0), (0, 0, 0), b)
    p.box(t, (-2, 0, -2), (4, 14, 4), rock)
    for side, s in SIDES:
        for n, (lift, wide, long) in enumerate(RAYS):
            a = p.part(f"ray{n}_{side}", (0, 0, 0), (0, 0, -s * math.radians(lift)), "hips", ("nod", n * 1.3 + s, 0.6))
            w = wide // 2
            p.box(a, (-w, 13, -w), (wide, long, wide), rock)
            b = p.part(f"ray{n}_{side}_fore", (0, 14 + long, 0), (0, 0, -s * (0.12 if n else -0.1)), a, ("nod", n * 1.7 + s, 0.8))
            p.box(b, (-w + 1, 0, -w + 1), (wide - 2, 12, wide - 2), dark)
            t = p.part(f"ray{n}_{side}_tip", (0, 13, 0), (0, 0, -s * 0.1), b, ("twitch", n * 2.1 + s, 0.8))
            p.box(t, (-2, 0, -2), (4, 9, 4), ice if n == 2 else rock)
            if n == 2:
                # A blade of ice below the hand that holds it.
                p.box(t, (-3, -1, -3), (6, 3, 6), dark)

    # Pieces of what it was before the fall. A small star burns on some of them.
    for ring, (high, far, count, size, spin) in enumerate(((-17, 34, 5, 6, 0.10), (13, 31, 5, 7, -0.08), (-40, 20, 4, 4, 0.16), (34, 22, 4, 5, 0.12))):
        belt = p.part(f"belt{ring}", (0, high, 0), (0, 0, 0), "hips", ("spin_y", 0, spin))
        for k in range(count):
            turn = 2 * PI * k / count + ring
            q = p.part(f"piece{ring}_{k}", (math.cos(turn) * far, (k * 5 % 7) - 3, math.sin(turn) * far), (0.3 * k, turn, 0.4 - 0.2 * k), belt)
            h = size // 2
            p.box(q, (-h, -h, -h), (size, size, size), rock)
            if k % 2 == 0:
                p.box(q, (-1.5, -h - 5, -1.5), (3, 4, 3), flame)
            else:
                p.box(q, (h + 2, -1, 0), (2, 2, 2), ember)

    # At half health the rock breaks open.
    for name, parent, pos, size in (("a", "head", (-7.6, 15, -6.6), (9, 11, 13)), ("b", "root", (-2, 17, -6.6), (10, 10, 13)), ("c", "ray1_r", (-6.6, 16, -6.6), (13, 7, 13)), ("d", "ray2_l", (-6.1, 15, -6.1), (12, 9, 12)),
                                    ("e", "ray1_l_fore", (-5.6, 2, -5.6), (11, 7, 11)), ("f", "head_fore", (-5.6, 3, -4.6), (11, 6, 9))):
        p.box(p.part("rage_" + name, (0, 0, 0), (0, 0, 0), parent), pos, size, cracks())
    r = p.part("rage_core", (0, 0, 0), (0.2, 0.5, 0.7), "core")
    p.box(r, (-12.5, -1.5, -1.5), (25, 3, 3), ember)
    p.box(r, (-1.5, -12.5, -1.5), (3, 25, 3), ember)
    stand(p)
    p.paint()
    return p


# ---- animations ----
B = "orrevane"
ALL = range(3)


# Written for the right side, the left one is mirrored. x forward (negative), up further up, fold: the outer pieces bend back towards the core.
def ARMS(x=0.0, up=0.0, fold=0.0, on=ALL):
    d = {}
    for n in on:
        for side in "rl":
            d[f"ray{n}_{side}"] = f"{x:g} 0 {up:g}"
            d[f"ray{n}_{side}_fore"] = f"{x * 0.4 - fold:g} 0 0"
    return d


LOW = lambda y, z=0: {"pos:hips": f"0 {y:g} {z:g}"}
LEAN = lambda x, y=0.0, z=0.0: {"hips": f"{x:g} {y:g} {z:g}"}
# The arm it stands on is drawn in as far as it sinks.
IN = lambda y: {"pos:root_fore": f"0 {-y * 0.5:g} 0", "pos:root_foot": f"0 {-y * 0.5:g} 0"}
SINK = lambda y: plus(LOW(y), IN(y))
SIZE = lambda k: {"scale:core": f"{k:g} {k:g} {k:g}", "scale:shell": f"{k:g} {k:g} {k:g}"}
CLOSED = plus(SINK(4), ARMS(-0.5, 0, 0.5), {"head": "-.35 0 0"}, SIZE(0.8))
WIDE = plus(ARMS(0.35, 0.1, -0.1), {"head": ".2 0 0", "head_fore": ".15 0 0"}, SIZE(1.25))
SLUMP = plus(SINK(26), LEAN(0.35, 0, 0.12), ARMS(-0.2, -0.5, -0.3), {"head": "-.5 0 .2", "head_fore": "-.4 0 0"}, SIZE(0.75))
HURT = plus(LEAN(-0.25, 0.3, 0.15), ARMS(0.2, 0.15), SIZE(0.7))
FALLEN = plus(SINK(28), LEAN(-1.3, 0.2, 0.2), ARMS(0.25, -0.2, -0.2), {"head": ".2 0 .1"}, SIZE(0.3))
CURLED = plus(SINK(20), ARMS(-1.0, 0, 1.0), {"head": "-.9 0 0", "head_fore": "-.9 0 0"}, SIZE(0.35))
common(B, CLOSED, WIDE, SLUMP, HURT, FALLEN, CURLED, parts=("hips", "head"), ground=None, sink=16)

# Its two lower arms strike the ground in front.
BACK = plus(LEAN(-0.3), ARMS(0.5, 0.3, 0, (1, 2)), SIZE(1.1))
STRUCK = plus(SINK(12), LEAN(0.5), ARMS(-0.8, -0.35, 0, (1, 2)), SIZE(1.2))
add(B, "smash", 72, ("0", {}), ("18", BACK), ("26!", STRUCK), ("36", STRUCK), ("44", BACK), ("50!", STRUCK), ("58", STRUCK), ("72", {}), glow="0 1 | 26 3 | 40 1 | 50 3 | 72 1", ground=None)
# Turns like a wheel, and its light runs over the ground.
TURN = lambda z: plus(SINK(3), {"hips": f"0 0 {z:g}"}, ARMS(-0.15, 0, 0), SIZE(1.15))
add(B, "wheel", 110, ("0", {}), ("16", TURN(-0.35)), ("30", TURN(PI / 2)), ("52", TURN(PI)), ("74", TURN(PI * 1.5)), ("92", TURN(2 * PI)), ("93", TURN(0)), ("110", {}), glow="0 1 | 26 4 | 88 4 | 110 1", ground=None)
# Lights shoot out of the core.
GATHER = plus(LEAN(-0.12), ARMS(-0.55, 0.05, 0.3), {"head": "-.4 0 0"}, SIZE(0.7))
FIRE = plus(LEAN(0.15), WIDE)
add(B, "lances", 92, ("0", {}), ("14", GATHER), ("24!", FIRE), ("32", GATHER), ("42!", FIRE), ("50", GATHER), ("60!", FIRE), ("72", FIRE), ("92", {}), glow="0 1 | 24 6 | 32 1.5 | 42 6 | 50 1.5 | 60 7 | 92 1", ground=None)
# Rises, burns, and comes down where the mark is. Twice.
BALL = plus(ARMS(-1.0, 0, 1.0), {"head": "-.9 0 0", "head_fore": "-.9 0 0"}, IN(24), SIZE(1.35))
CRASH = plus(SINK(16), ARMS(0.3, -0.1), {"head": ".2 0 0"}, SIZE(1.5))
add(B, "dive", 142, ("0", {}), ("12", plus(SINK(10), ARMS(-0.4, 0, 0.4))), ("22", BALL), ("44", BALL), ("50!", CRASH), ("58", CRASH), ("68", BALL), ("88", BALL), ("94!", CRASH), ("110", CRASH), ("142", {}),
    glow="0 1 | 22 3 | 48 7 | 60 2 | 68 3 | 92 8 | 110 2 | 142 1", ground=None)
# Calls stars down in a ring.
CALL = plus(LEAN(-0.2), ARMS(0.1, 0.45, -0.1), {"head": ".1 0 0"}, SIZE(1.1))
add(B, "stars", 112, ("0", {}), ("18", CALL), *shake(CALL, 20, 84, step=6, parts=("hips",)), ("112", {}), glow="0 1 | 18 3 | 84 4 | 112 1", ground=None)
# Pulls everybody in, and then it bursts.
TIGHT = plus(SINK(6), ARMS(-0.95, 0, 0.8), {"head": "-.8 0 0", "head_fore": "-.6 0 0"}, SIZE(0.45))
add(B, "pull", 122, ("0", {}), ("14", plus(ARMS(0.3, 0.1), SIZE(1.1))), ("30", TIGHT), *shake(TIGHT, 32, 78, step=5, parts=("hips",)), ("84!", WIDE), ("98", WIDE), ("122", {}), glow="0 1 | 30 .5 | 76 .2 | 84 9 | 98 4 | 122 1", ground=None)
# Every star there is, and then its own fire.
HIGH = plus(LOW(-14), ARMS(0.15, 0.3, -0.1), SIZE(1.2))
SMALL = plus(LOW(-14), ARMS(-1.0, 0, 0.9), {"head": "-.9 0 0", "head_fore": "-.7 0 0"}, SIZE(0.3))
add(B, "zenith", 250, ("0", {}), ("24", HIGH), *shake(HIGH, 30, 150, step=6, parts=("hips",)), ("172", SMALL), *shake(SMALL, 176, 200, step=4, parts=("hips",)), ("206!", plus(WIDE, SIZE(1.8))), ("226", plus(WIDE, SIZE(1.5))), ("250", {}),
    glow="0 1 | 24 3 | 150 5 | 172 .3 | 200 .1 | 206 10 | 226 5 | 250 1", ground=None)
add(B, "orbit", 260, ("0", {}), ("18!", plus(WIDE, LOW(-4))), *[(str(t), plus(CALL, LOW(-4 if n % 2 else -7), LEAN(0, 0, 0.08 if n % 2 else -0.08))) for n, t in enumerate((44, 96, 148, 200))], *[(f"{t}!", plus(STRUCK, LOW(-4))) for t in ()], ("240", plus(CALL, LOW(-4))), ("260", {}), glow="0 1 | 18 6 | 44 3 | 70 6 | 96 3 | 122 6 | 148 3 | 174 6 | 200 3 | 226 6 | 260 1", ground=None)
add(B, "collapse", 170, ("0", {}), ("10!", CALL), ("40", TIGHT), *shake(TIGHT, 44, 134, step=6, parts=("hips",)), ("138", SMALL), ("142!", plus(WIDE, SIZE(1.7))), ("152", plus(WIDE, SIZE(1.3))), ("170", {}), glow="0 1 | 10 4 | 40 1 | 134 9 | 142 14 | 170 1", ground=None)
