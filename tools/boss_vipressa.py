"""Vipressa, the Shed Queen: a queen on the coils of a snake, with a hood of scales and four more snakes that grow out of the coils.

About 5 pixels are one block in the game. Parts called rage_... appear at half health. shed_skin is her old skin, which she leaves behind.
"""
import math

from beast_anims import plus, shake
from beast_models import SIDES
from boss_models import stand
from pal_kit import Mat as M, Pal
from story_kit import add, common, cracked, cracks

PI = math.pi
# Where the four snakes come out of the coils: name, x, z, how far they lean out, length of a piece.
SNAKES = (("r", -13, 3, -0.42, 11), ("l", 13, 3, 0.42, 11), ("back_r", -8, 11, -0.62, 9), ("back_l", 8, 11, 0.62, 9))


def shape(p, mats, alive):
    """The same body for her and for her skin."""
    scale, belly, dark, gold, eye, gem = mats

    def coil(name, parent, y, r, h, phase):
        """A thick ring of eight pieces."""
        p.part(name, (0, y, 0), (0, 0, 0), parent, ("pulse", phase, 0.12))
        n = 8
        for i in range(n):
            a = i * 2 * PI / n + phase
            c = p.part(f"{name}_{i}", (math.sin(a) * r, 0, math.cos(a) * r), (0, a, 0), name)
            wide = int(2 * r * math.tan(PI / n)) + 5
            p.box(c, (-wide / 2, -h, -4), (wide, h, 9), scale if i % 3 else dark)
            p.box(c, (-wide / 2 + 1, -h + 1, 4.4), (wide - 2, h - 3, 1), belly)
            if i % 2:
                p.box(c, (-1.5, -h + 2, 5), (3, 3, 1), gold)

    p.part("body", (0, 24, 0), (0, 0, 0), None, ("nod", 0, 0.05))
    p.part("floor_foot", (0, 0, 0), (0, 0, 0), "body")
    p.box("floor_foot", (-9, -3, -9), (18, 3, 18), dark)
    coil("coil0", "floor_foot", 0, 12, 9, 0)
    coil("coil1", "coil0", -8, 9, 8, 0.4)
    p.part("neck0", (0, -14, 1), (0.22, 0, 0), "body", ("wave", 0, 0.12))
    p.box("neck0", (-6, -10, -5), (12, 11, 10), scale)
    p.box("neck0", (-4, -10, -5.8), (8, 11, 1), belly)
    p.part("neck1", (0, -9, 0), (-0.2, 0, 0), "neck0", ("wave", 0.7, 0.12))
    p.box("neck1", (-5, -9, -4), (10, 10, 8), scale)
    p.box("neck1", (-3, -9, -4.8), (6, 10, 1), belly)
    p.box("neck1", (-5.6, -3, -4.6), (11, 2, 9), gold)
    p.part("chest", (0, -8, 0), (-0.05, 0, 0), "neck1", ("nod", 1, 0.2))
    p.box("chest", (-7, -10, -4.5), (14, 11, 8), scale)
    p.box("chest", (-4, -7, -5.4), (8, 6, 1), gold)
    p.box("chest", (-1.5, -5.6, -6), (3, 3, 1), gem)
    p.part("head", (0, -11, -0.5), (0, 0, 0), "chest", ("look", 0, 1))
    p.box("head", (-4, -9, -5), (8, 9, 8), belly)
    p.box("head", (-4.5, -10, -4), (9, 6, 8), scale)
    p.box("head", (-3.4, -6, -5.5), (2, 1, 1), eye)
    p.box("head", (1.4, -6, -5.5), (2, 1, 1), eye)
    p.box("head", (-2, -2.4, -5.3), (4, 1, 1), dark)
    p.box("head", (-4.5, -11, -5.5), (9, 2, 9), gold)
    for i, h in enumerate((3, 5, 7, 5, 3)):
        p.box("head", (-4.5 + i * 2 - 0.5 + 0.5 * (i > 2), -11 - h, -5.5), (1, h, 1), gold)
    # The hood: rows of scales that open like a fan behind her.
    p.part("hood", (0, -4, 4), (0, 0, 0), "chest", ("flap", 0, 0.05))
    rows = ((0, 10), (4, 14), (8, 17), (12, 18), (16, 17), (20, 14), (24, 10), (27, 5))
    for i, (y, half) in enumerate(rows):
        p.box("hood", (-half, -y - 4, i % 2 * 0.6), (half * 2, 5, 2), scale if i % 2 else dark)
        for x in (-half, half - 3):
            p.box("hood", (x, -y - 3, -0.8 + i % 2 * 0.6), (3, 3, 1), gold)
        if half > 8:
            p.box("hood", (-half + 4, -y - 3, -0.6 + i % 2 * 0.6), (half * 2 - 8, 3, 1), belly)
    for side, s in SIDES:
        phase = 0 if s < 0 else PI
        a = p.part("arm_" + side, (s * 7, -8, -1), (-0.5, 0, -s * 0.6), "chest", ("arm", phase, 0.25))
        p.box(a, (-2, -1, -2), (4, 11, 4), scale)
        p.box(a, (-2.6, 3, -2.6), (5, 2, 5), gold)
        f = p.part(f"arm_{side}_fore", (0, 10, 0), (-0.95, 0, s * 0.5), a)
        p.box(f, (-2, -1, -2), (4, 10, 4), scale)
        p.box(f, (-2.6, 6, -2.6), (5, 2, 5), gold)
        h = p.part("hand_" + side, (0, 9, 0), (-0.1, 0, 0), f)
        p.box(h, (-2.5, 0, -1.5), (5, 3, 3), dark)
        for n, x in enumerate((-2, 0, 2)):
            c = p.part(f"finger{n}_{side}", (x, 3, 0), (0.25, 0, x * -0.08), h)
            p.box(c, (-0.5, 0, -0.5), (1, 5, 1), gold)
    for name, x, z, lean, high in SNAKES:
        s = 1 if x > 0 else -1
        parent = "coil0"
        at = (x, -5, z)
        turns = (lean, lean * 0.4, -lean * 0.7, -lean * 0.9)
        for i in range(4):
            q = p.part(f"snake{i}_{name}", at, (0.1 if i < 2 else -0.05, 0, turns[i]), parent, ("wave", i * 0.8 + x, 0.55))
            w = 7 - i // 2
            p.box(q, (-w / 2, -high, -w / 2), (w, high + 2, w), scale if i % 2 else dark)
            p.box(q, (-w / 2 + 1, -high, -w / 2 - 0.6), (w - 2, high + 2, 1), belly)
            parent, at = q, (0, -high + 1, 0)
        j = p.part(f"jaw_{name}", (0, -high + 1, 0), (0.25, 0, 0), parent, ("nod", x, 0.6))
        p.box(j, (-4, -5, -9), (8, 5, 11), scale)
        p.box(j, (-4.5, -6, -6), (9, 2, 8), gold)
        for k in (-1, 1):
            p.box(j, (k * 3 - 1.5 + 0.5 * k, -4.5, -9.6), (2, 2, 1), eye)
            p.box(j, (k * 3 - 0.5, 0, -8), (1, 3, 1), gold)
        m = p.part(f"mouth_{name}", (0, 0, 0), (0.3, 0, 0), j)
        p.box(m, (-3.5, 0, -8), (7, 2, 9), dark)
    if alive:
        for i, x in enumerate((-9, 9)):
            t = p.part(f"tail{i}", (x, -2, -12), (0, x * 0.05, 0), "floor_foot", ("wave", i, 0.3))
            p.box(t, (-3, -4, -9), (6, 5, 10), scale)


def vipressa():
    p = Pal("vipressa")
    scale = cracked(M("3f8a3e", "56a850", "2b652c").spots("377a38", 0.25, 2).spots("6cbc5c", 0.08, 1), 0.02)
    belly = M("b8b078", "d2cc94", "948c58").stripes("a49c66", 0, 3)
    dark = M("28592a", "377438", "1a3f1d").spots("214c24", 0.25, 2)
    gold = M("c8982e", "e8bc50", "946c1c").spots("d8a840", 0.2, 1)
    eye = M("8affb0", "e0fff0", "40e080").glow()
    shape(p, (scale, belly, dark, gold, eye, M("90ffd0", "e0fff4", "50e0a8").glow()), True)
    # Her old skin lies over the coils.
    pale = M("c8ccae", "dfe2c8", "a4a88a").spots("b4b898", 0.3, 1)
    for i, (x, z, turn, h) in enumerate(((-14, -10, 0.3, 15), (-19, -7, 0.5, 9), (15, -9, -0.25, 7))):
        q = p.part(f"skin{i}", (x, 0, z), (-0.12, turn, x * 0.008), "floor_foot")
        p.box(q, (-3, -h, -2), (7, h, 4), pale)
    r = p.part("rage_hood", (0, 0, 0), (0, 0, 0), "hood")
    p.box(r, (4, -20, -1), (11, 9, 4), cracks())
    p.box(r, (-15, -13, -1), (8, 7, 4), cracks())
    r = p.part("rage_chest", (0, 0, 0), (0, 0, 0), "chest")
    p.box(r, (1, -10.6, -5), (7, 5, 9), cracks())
    r = p.part("rage_neck", (0, 0, 0), (0, 0, 0), "neck0")
    p.box(r, (-6.6, -8, -5.6), (6, 7, 8), cracks())
    for i in (1, 4, 6):
        p.box(p.part(f"rage_coil{i}", (0, 0, 0), (0, 0, 0), f"coil0_{i}"), (-5, -9.6, -2), (9, 7, 8), cracks())
    for side, _ in SIDES:
        p.box(p.part("rage_snake_" + side, (0, 0, 0), (0, 0, 0), f"snake2_{side}"), (-4, -7, -4), (7, 6, 7), cracks())
    stand(p)
    p.paint()
    return p


def shed_skin():
    """Pale, thin and empty: there is nothing in the eyes."""
    p = Pal("shed_skin")
    pale = M("c8ccae", "dfe2c8", "a4a88a").spots("b4b898", 0.3, 1).spots("7a8a5c", 0.06, 1)
    light = M("dcdcc4", "eeeedc", "b8b89c").stripes("c8c8ac", 0, 3)
    dim = M("a8ae90", "c0c6a8", "868c70").spots("949a7c", 0.3, 1)
    rim = M("b8a878", "d0c294", "948658")
    hole = M("1c2018", "282e22", "10120c")
    shape(p, (pale, light, dim, rim, hole, dim), False)
    stand(p)
    p.paint()
    return p


# ---- animations ----
B = "vipressa"
NAMES = [name for name, *_ in SNAKES]
SNAKE = lambda name, a, b, c, d, z=0.0: {f"snake{i}_{name}": f"{x:g} 0 {z if i == 0 else 0:g}" for i, x in enumerate((a, b, c, d))}
ALL = lambda a, b, c, d: plus(*(SNAKE(n, a, b, c, d) for n in NAMES))
JAWS = lambda x: {f"mouth_{n}": f"{x:g} 0 0" for n in NAMES}
RISE = lambda y: {"pos:neck0": f"0 {-y:g} 0"}
BEND = lambda x, y=0.0: {"neck0": f"{x * 0.4:g} {y * 0.4:g} 0", "neck1": f"{x * 0.35:g} {y * 0.3:g} 0", "chest": f"{x * 0.25:g} {y * 0.3:g} 0"}
HOOD = lambda k: {"scale:hood": f"{k:g} {0.5 + k / 2:g} 1"}
REAR = (-0.35, -0.3, -0.1, 0.5)
LUNGE = (0.75, 0.55, 0.3, -0.7)
HOLD = plus(RISE(2), BEND(-0.1), HOOD(0.8), ALL(-0.15, -0.1, 0, 0.2), {"head": ".2 0 0", "arm_*": "-.4 0 -.2", "arm_*_fore": "-.7 0 0"})
SHOUT = plus(RISE(5), BEND(-0.35), HOOD(1.25), ALL(*REAR), JAWS(0.7), {"head": "-.25 0 0", "arm_*": "-.4 0 .9", "arm_*_fore": ".2 0 0"})
SLUMP = plus(RISE(-1), BEND(1.75), HOOD(0.55), ALL(0.6, 0.6, 0.4, 0.2), {"head": ".3 0 0", "arm_*": "-.9 0 .3", "arm_*_fore": ".7 0 0"})
HURT = plus(BEND(-0.3, 0.3), HOOD(1.1), JAWS(0.4), {"head": "-.25 .3 .1", "arm_*": "-.3 0 .5"})
FALLEN = plus(RISE(-4), BEND(2.3, 0.3), HOOD(0.4), ALL(0.95, 0.6, 0.2, 0.1), JAWS(0.5), {"head": ".3 .3 .4", "arm_r": "-.8 0 .9", "arm_l": "-.4 0 1.1", "arm_*_fore": ".6 0 0", "scale:coil1": "1.1 .6 1.1"})
CURLED = plus(RISE(-9), BEND(1.0), HOOD(0.35), ALL(0.9, 0.75, 0.6, 0.4), {"head": ".6 0 0", "arm_*": "-.7 0 -.4", "arm_*_fore": "-1.2 0 .3"})
common(B, HOLD, SHOUT, SLUMP, HURT, FALLEN, CURLED, parts=("head", "jaw_r", "jaw_l"), ground=None, sink=16)

# The snake at one of her sides bites.
COCK = plus(BEND(0, 0.5), SNAKE("r", -0.6, -0.5, -0.2, 0.9), {"mouth_r": ".9 0 0", "head": "0 -.4 0"})
BITTEN = plus(BEND(0.15, -0.3), SNAKE("r", 1.05, 0.75, 0.25, -0.8, 0.45), {"mouth_r": "0 0 0", "head": "0 .2 0", "scale:snake0_r": "1 1.3 1"})
add(B, "bite", 54, ("0", {}), ("14", COCK), ("22", plus(COCK, SNAKE("r", -0.1, 0, 0, 0))), ("28!", BITTEN), ("36", BITTEN), ("54", {}), glow="0 1 | 22 2 | 28 3 | 54 1", ground=None)
# All four, one after another.
def biting(done):
    return plus(BEND(0.1), {"arm_*": "-.9 0 .5", "head": "-.1 0 0"}, *(SNAKE(n, *(LUNGE if n in done else REAR), z=(0.3 if n in done else 0) * (1 if "r" == n[-1] else -1)) for n in NAMES),
                *({f"mouth_{n}": "0 0 0" if n in done else ".9 0 0"} for n in NAMES))
add(B, "snap", 98, ("0", {}), ("16", biting(())), ("26!", biting(("r",))), ("38!", biting(("l",))), ("50!", biting(("back_r",))), ("62!", biting(("back_l",))), ("70", biting(())), ("78!", biting(NAMES)), ("84", biting(NAMES)), ("98", {}),
    glow="0 1 | 16 2 | 26 3 | 78 5 | 98 1", ground=None)
# The coils unroll and strike everything around her.
WOUND = plus(RISE(4), HOOD(0.7), {"coil0": "0 -.9 0", "coil1": "0 -.6 0", "head": "0 .3 0", "scale:coil0": ".85 1.1 .85", "arm_*": "-.6 0 .5"})
LASH = plus(RISE(-1), HOOD(1.15), {"coil0": "0 6.283 0", "coil1": "0 3.9 0", "scale:coil0": "1.45 .8 1.45", "scale:coil1": "1.2 .9 1.2", "arm_*": "-.4 0 1.1"})
# A whole turn, so that nothing turns back.
TURNED = {"coil0": "0 6.283 0", "coil1": "0 6.283 0"}
add(B, "lash", 66, ("0", {}), ("16", WOUND), ("26", WOUND), ("32!", LASH), ("44", LASH), ("66", TURNED), glow="0 1 | 26 2 | 32 4 | 66 1", ground=None)
# Spits high into the air.
GULP = plus(RISE(3), BEND(-0.4), HOOD(1.1), ALL(-0.3, -0.2, 0, 0.3), {"head": "-.4 0 0", "arm_*": "-.5 0 .7"})
SPAT = plus(RISE(1), BEND(0.45), HOOD(1.2), ALL(0.3, 0.3, 0.1, -0.6), JAWS(0.9), {"head": "-.2 0 0", "arm_*": "-.2 0 .9"})
add(B, "spit", 84, ("0", {}), ("14", GULP), ("20!", SPAT), ("28", GULP), ("34!", SPAT), ("42", GULP), ("48!", SPAT), ("60", SPAT), ("84", {}), glow="0 1 | 20 4 | 28 2 | 34 4 | 42 2 | 48 4 | 84 1", ground=None)
# A stream of poison from one side to the other. She turns with it, see SPRAY_* in VipressaFight.java.
STREAM = lambda y: plus(RISE(0), BEND(0.55, y), HOOD(1.3), {"head": f"-.1 {y * 0.35:g} 0", "arm_*": ".3 0 .9"})
add(B, "spray", 104, ("0", {}), ("18", plus(GULP, BEND(0, -0.8))), ("26!", STREAM(-0.8)), ("78", STREAM(0.8)), ("84", STREAM(0.8)), ("104", {}), glow="0 1 | 18 3 | 26 6 | 78 5 | 104 1", ground=None)
# Leaves her skin: sinks into the ground, and comes out somewhere else at tick 56.
GONE = plus(CURLED, {"pos:body": "0 90 0", "scale:body": ".7 1 .7"})
add(B, "shed", 100, ("0", {}), ("14", plus(SHOUT, {"scale:body": "1.06 1.06 1.06"})), ("22", CURLED), ("36", GONE), ("56", GONE), ("66!", plus(SHOUT, RISE(8))), ("76", SHOUT), ("100", {}), glow="0 1 | 14 5 | 22 1 | 36 0 | 56 0 | 66 5 | 100 1", ground=None)
# The nest: poison everywhere, and all snakes at once.
SWAY = lambda a: plus(RISE(7), BEND(-0.2, a), HOOD(1.35), ALL(-0.3 + a * 0.2, -0.25, a * 0.3, 0.5), JAWS(0.8), {"head": "-.15 0 0", "arm_*": "-.7 0 1.1", "arm_*_fore": ".1 0 0"})
add(B, "nest", 214, ("0", {}), ("20!", SWAY(0)), *((str(20 + 20 * i), SWAY(0.6 * (-1) ** i)) for i in range(1, 7)), ("150", plus(WOUND, HOOD(1.2))), ("170", plus(WOUND, RISE(8))), ("178!", plus(LASH, ALL(*LUNGE))), ("194", plus(LASH, ALL(*LUNGE))), ("214", TURNED),
    glow="0 1 | 20 5 | 140 5 | 170 3 | 178 9 | 196 2 | 214 1", ground=None)
add(B, "five", 190, ("0", {}), ("14", SHOUT), ("30", CURLED), ("150", CURLED), ("164!", plus(SHOUT, RISE(3))), ("176", SHOUT), ("190", {}), glow="0 1 | 14 4 | 30 2 | 164 6 | 190 1", ground=None)
add(B, "coil", 170, ("0", {}), ("20!", plus(WOUND, HOOD(1.1))), ("60", SWAY(0.4)), ("100", SWAY(-0.4)), ("130", plus(WOUND, RISE(8))), ("150!", plus(BEND(0.55), HOOD(1.3), JAWS(0.6), {"arm_*": "-1.2 0 -.3"})), ("158", plus(BEND(0.4), {"arm_*": "-1.0 0 -.2"})), ("170", {}), glow="0 1 | 20 3 | 130 4 | 150 6 | 170 1", ground=None)
