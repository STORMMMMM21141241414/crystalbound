"""Tzakuru, the Jade Judge: an idol of floating jade with a ring of masks behind it. It judges with the one that it wears.

About 5 pixels are one block in the game. Parts called rage_... appear at half health. Parts called worn<n>a and worn<n>b are the right and
the left half of the mask of an element, hung<n> is the same mask on the ring: BossModel.java shows only one of both.
"""
import math

from beast_anims import plus, shake
from beast_models import SIDES
from boss_models import stand
from pal_kit import Mat as M, Pal
from story_kit import STARS, add, common, cracked, cracks

PI = math.pi
RING = 25
# In the order of Element.java: fire, plant, earth, lightning, water
MASKS = (("c23a26", "e05a38", "8c2418"), ("5fae48", "82cc62", "417c30"), ("a8743c", "c8925a", "7a5228"), ("e8c23c", "fae070", "b08c20"), ("2f5fb4", "4c84d8", "1f427e"))
AT = (-1.25, -0.62, 0, 0.62, 1.25)


def face(p, part, n, mat, x, wide, deep, half=0):
    """A mask of 12 x 13 pixels, or only its right (-1) or left (1) half. Every element has another mouth and another crown."""
    dark = M("14100e", "1e1814", "0a0807")
    glow = M(*(("ffb060", "ffe0a0", "ff7a30"), ("d0ff90", "f0ffd0", "a0e060"), ("ffd890", "fff0c8", "e0a850"), ("ffffc0", "ffffff", "fff070"), ("90e0ff", "e0f8ff", "50b0f0"))[n]).glow()
    gold = M("c8982e", "e8bc50", "946c1c")

    def box(x0, y0, w, h, z, d, m):
        """Cuts a box at the middle if only one half is wanted."""
        x1 = x0 + w
        if half < 0:
            x1 = min(x1, 0)
        if half > 0:
            x0 = max(x0, 0)
        if x1 > x0:
            p.box(part, (x + x0, y0, z), (x1 - x0, h, d), m)
    box(-6, -13, 12, 13, 0, deep, mat)
    box(-7, -12, 14, 3, -1, 2, mat)
    for s in (-1, 1):
        box(s * 3 - 2 + (0 if s > 0 else 1) * 0, -9, 4, 2, -0.6, 1, dark)
        box(s * 3 - 1, -9, 2, 1, -0.9, 1, glow)
    box(-1, -9, 2, 5, -1.6, 2, mat)
    if n == 0:  # teeth of flame
        box(-4, -3, 8, 2, -0.6, 1, dark)
        for i in (-4, -1, 2):
            box(i, -3, 2, 1, -0.9, 1, glow)
        for i, h in ((-6, 5), (-3, 3), (1, 3), (4, 5)):
            box(i, -13 - h, 2, h, 0, 2, mat)
    elif n == 1:  # leaves around it
        box(-3, -3, 6, 1, -0.6, 1, dark)
        for i, h in ((-6, 3), (-1, 6), (4, 3)):
            box(i, -13 - h, 2, h, 0, 2, mat)
    elif n == 2:  # square jaw
        box(-5, -3, 10, 2, -0.6, 1, dark)
        box(-5, -16, 10, 3, 0, 2, mat)
        box(-3, -18, 6, 2, 0, 2, gold)
    elif n == 3:  # rays
        box(-2, -4, 4, 3, -0.6, 1, dark)
        for i, h in ((-6, 3), (-3, 5), (-1, 7), (2, 5), (5, 3)):
            box(i, -13 - h, 1 if i != -1 else 2, h, 0, 1, gold)
    else:  # a wave
        box(-4, -2, 8, 1, -0.6, 1, dark)
        for i, h in ((-6, 2), (-4, 4), (-2, 6), (0, 4), (2, 2)):
            box(i, -13 - h, 2, h, 0, 2, mat)


def tzakuru():
    p = Pal("tzakuru")
    jade = M("2f8a5c", "42a872", "1f6644").spots("38986a", 0.2, 2).spots("277a50", 0.12, 2)
    deep = M("1f6a46", "2c7f56", "144a31").stripes("1a5c3d", 0, 4).spots("287850", 0.1, 2)
    pale = M("58b684", "78cea0", "3e9468").spots("66c090", 0.2, 2)
    moss = M("3c6a34", "4c8042", "2a4e25").spots("487a3c", 0.25, 1)
    stone = M("5c6a60", "728076", "434e47").spots("66756a", 0.2, 2).spots("4a7048", 0.12, 2)
    gold = M("c8982e", "e8bc50", "946c1c").spots("d8a840", 0.2, 1)
    dark = M("10241a", "183226", "0a1810")
    gem = M("90ffd0", "e0fff4", "50e0a8").glow()
    star = cracked(jade, 0.035)

    p.part("body", (0, 24, 0), (0, 0, 0), None, ("nod", 0, 0.06))
    p.part("base_foot", (0, 0, 0), (0, 0, 0), "body")
    p.box("base_foot", (-13, -4, -11), (26, 4, 22), stone)
    p.box("base_foot", (-10, -8, -8), (20, 4, 16), stone)
    p.box("base_foot", (-3, -6, -9), (6, 3, 2), gem)
    p.part("waist", (0, -9, 0), (0, 0, 0), "body", ("nod", 0, 0.12))
    p.box("waist", (-6, -5, -5), (12, 5, 10), deep)
    p.part("belly", (0, -6, 0), (0, 0, 0), "waist", ("nod", 1, 0.12))
    p.box("belly", (-9, -9, -7), (18, 9, 14), star)
    p.box("belly", (-4, -7, -8), (8, 6, 2), gold)
    p.box(p.part("gem", (0, -4, -8.2), (0, 0, PI / 4), "belly", ("pulse", 0, 0.8)), (-1.5, -1.5, -0.6), (3, 3, 1), gem)
    p.part("chest", (0, -10, 0), (0, 0, 0), "belly", ("nod", 2, 0.12))
    p.box("chest", (-11, -10, -8), (22, 10, 16), star)
    p.box("chest", (-8, -5, -8.8), (16, 1, 1), gold)
    p.box("chest", (-11.6, -11, -8.6), (6, 3, 17), moss)
    p.box("chest", (-5, -12, -5), (10, 2, 10), deep)
    p.part("head", (0, -13, 0), (0, 0, 0), "chest", ("look", 0, 1))
    p.box("head", (-6.5, -13, -6), (13, 13, 13), deep)
    p.box("head", (-7.5, -15, -7), (15, 3, 15), gold)
    for x, h, c in ((-5, 6, "2f5fb4"), (-2.5, 9, "5fae48"), (0, 11, "e8c23c"), (2.5, 9, "c23a26"), (5, 6, "2f5fb4")):
        f = p.part(f"feather{int(x * 2) + 10}", (x, -15, 1), (0.12, 0, x * 0.09), "head", ("twitch", x, 0.5))
        p.box(f, (-1, -h, -1), (2, h, 1), M(c))
        p.box(f, (-1, -h - 1, -1), (2, 1, 1), gold)
    for n, colours in enumerate(MASKS):
        mat = M(*colours).spots(colours[1], 0.15, 1).spots(colours[2], 0.12, 1)
        for name, half in (("a", -1), ("b", 1)):
            w = p.part(f"worn{n}{name}", (0, 0, -7.2), (0, 0, 0), "head")
            face(p, w, n, mat, 0, 12, 2, half)
    # The ring: a broken circle of jade, on which the masks hang.
    p.part("ring", (0, -6, 9), (0, 0, 0), "chest", ("nod", 1, 0.1))
    for i in range(17):
        a = -1.72 + 3.44 * i / 16
        b = p.part(f"piece{i}", (math.sin(a) * RING, -math.cos(a) * RING, 0), (0, 0, a), "ring", ("pulse", i, 0.3))
        p.box(b, (-2.5, -3, -1.5), (4 + i % 2, 6, 3), deep if i % 3 else jade)
        if i % 4 == 0:
            p.box(b, (-1, -6, -1), (2, 3, 2), gold)
    for n, colours in enumerate(MASKS):
        a = AT[n]
        mat = M(*colours).spots(colours[1], 0.15, 1).spots(colours[2], 0.12, 1)
        h = p.part(f"hung{n}", (math.sin(a) * (RING + 1), -math.cos(a) * (RING + 1), -3), (0, 0, a * 0.55), "ring", ("dangle", n * 1.3, 0.4))
        m = p.part(f"hang{n}", (0, 6, 0), (0, 0, 0), h)
        face(p, m, n, mat, 0, 12, 2)
    for side, s in SIDES:
        phase = 0 if s < 0 else PI
        a = p.part("arm_" + side, (s * 15, -6, 0), (-0.12, 0, -s * 0.42), "chest", ("arm", phase, 0.2))
        p.box(a, (-4, -5, -4), (8, 11, 8), star)
        p.box(a, (-4.6, 4, -4.6), (9, 2, 9), gold)
        f = p.part(f"arm_{side}_fore", (0, 13, 0), (-0.5, 0, s * 0.5), a)
        p.box(f, (-4.5, -4, -4.5), (9, 12, 9), star)
        p.box(f, (-5, 6, -5), (10, 2, 10), gold)
        h = p.part("hand_" + side, (0, 10, 0), (-0.05, 0, 0), f)
        p.box(h, (-4, 0, -4), (8, 5, 7), jade)
        for n, x in enumerate((-3, -1, 1, 3)):
            c = p.part(f"finger{n}_{side}", (x, 5, -2), (0.2, 0, 0), h)
            p.box(c, (-1, 0, -1), (2, 5, 2), pale if n % 2 else jade)
        t = p.part("thumb_" + side, (-s * 4, 1, -2), (-0.3, 0, s * 0.5), h)
        p.box(t, (-1, 0, -1), (2, 4, 2), pale)

    r = p.part("rage_chest", (0, 0, 0), (0, 0, 0), "chest")
    p.box(r, (-9, -10.6, -8.6), (8, 5, 9), cracks())
    p.box(r, (3, -8, -8.6), (9, 6, 9), cracks())
    r = p.part("rage_belly", (0, 0, 0), (0, 0, 0), "belly")
    p.box(r, (4.6, -9.5, -7.6), (5, 7, 10), cracks())
    r = p.part("rage_base", (0, 0, 0), (0, 0, 0), "base_foot")
    p.box(r, (-13.5, -4.5, -11.5), (8, 5, 10), cracks())
    for side, s in SIDES:
        p.box(p.part("rage_arm_" + side, (0, 0, 0), (0, 0, 0), f"arm_{side}_fore"), (-5, -2, -5), (6, 6, 7), cracks())
    stand(p)
    p.paint()
    return p


# ---- animations ----
B = "tzakuru"
RISE = lambda y: {"pos:waist": f"0 {-y:g} 0", "pos:belly": f"0 {-y * 0.5:g} 0", "pos:chest": f"0 {-y * 0.5:g} 0"}
SPIN = lambda a: {"ring": f"0 0 {a:g}"}
BEND = lambda x, y=0.0: {"waist": f"{x * 0.3:g} {y * 0.3:g} 0", "belly": f"{x * 0.3:g} {y * 0.3:g} 0", "chest": f"{x * 0.4:g} {y * 0.4:g} 0"}
FIST = {f"finger{n}_*": "1.5 0 0" for n in range(4)}
OPEN = {f"finger{n}_*": "-.3 0 0" for n in range(4)}
HOLD = plus(RISE(1.5), BEND(0.12), {"head": ".25 0 0", "arm_*": "-.2 0 .1", "arm_*_fore": "-.5 0 0"})
SHOUT = plus(RISE(3), BEND(-0.2), SPIN(0.35), OPEN, {"head": "-.3 0 0", "arm_*": "-.4 0 1.0", "arm_*_fore": "-.6 0 -.3", "scale:ring": "1.12 1.12 1"})
SLUMP = plus(RISE(-1), BEND(0.95), SPIN(-0.3), {"head": ".5 0 0", "arm_*": "-1.0 0 .3", "arm_*_fore": ".2 0 0", "scale:ring": ".8 .8 1"})
HURT = plus(BEND(-0.15, 0.2), {"head": "-.25 .3 .1", "arm_*": "-.3 0 .4"})
FALLEN = plus(RISE(-4), BEND(1.0, 0.2), {"body": ".25 0 .2", "head": ".5 .3 .4", "pos:head": "3 4 -4", "arm_r": "-.6 0 1.1", "arm_l": "-.2 0 1.3", "arm_*_fore": ".4 0 0", "ring": "-.9 0 .4", "pos:ring": "0 12 4", "scale:ring": ".7 .7 1"})
# Closed: hands before the face, all pieces on each other.
CURLED = plus(RISE(-2), {"head": ".3 0 0", "arm_*": "-.95 0 -.3", "arm_*_fore": "-1.5 0 .35", "scale:ring": ".72 .72 1"})
common(B, HOLD, SHOUT, SLUMP, HURT, FALLEN, CURLED, parts=("head", "ring"), ground=None, sink=16)

LIFT = plus(RISE(3), BEND(-0.25), FIST, {"head": "-.1 0 0", "arm_*": "-2.5 0 .1", "arm_*_fore": "-.5 0 0"})
DROP = plus(RISE(-1), BEND(0.7), FIST, {"head": "-.35 0 0", "arm_*": "-1.05 0 -.05", "arm_*_fore": ".45 0 0", "pos:arm_*_fore": "0 4 0"})
add(B, "slam", 64, ("0", {}), ("15", LIFT), ("24", plus(LIFT, BEND(-0.32))), ("30!", DROP), ("42", DROP), ("64", {}), glow="0 1 | 24 2.5 | 30 4 | 42 1.5 | 64 1", ground=None)
BACK = plus(BEND(0.1, 0.9), OPEN, {"head": "0 -.8 0", "arm_r": "-1.0 .3 1.1", "arm_r_fore": ".2 0 0", "arm_l": ".2 0 .3"})
PASS = plus(BEND(0.4, -0.95), OPEN, {"head": "-.1 .8 0", "arm_r": "-1.25 -.6 -.1", "arm_r_fore": ".4 0 0", "pos:arm_r_fore": "0 5 0", "arm_l": ".4 0 .5"})
add(B, "palm", 56, ("0", {}), ("14", BACK), ("22", plus(BACK, BEND(0.12, 1.0))), ("30~", PASS), ("38", PASS), ("56", {}), glow="0 1 | 22 2 | 30 3 | 56 1", ground=None)
# Takes the mask off and puts on another one. The halves change at tick 22, behind its hands.
HIDE = plus(RISE(1), BEND(0.1), SPIN(0.9), {"head": ".2 0 0", "arm_*": "-1.5 .3 -.35", "arm_*_fore": "-1.35 0 .3"})
SHOW = plus(RISE(2.5), BEND(-0.1), SPIN(4.6), OPEN, {"head": "-.15 0 0", "arm_*": "-.7 0 .9", "arm_*_fore": "-.7 0 0"})
add(B, "change", 46, ("0", {}), ("14", HIDE), ("22", plus(HIDE, SPIN(1.7))), ("30!", SHOW), ("36", plus(SHOW, SPIN(5.6))), ("46", SPIN(6.283)), glow="0 1 | 16 .3 | 24 .3 | 30 6 | 46 1", ground=None)
# Fire: one hand up, and the flames follow it.
FAN = plus(RISE(2), BEND(-0.1), OPEN, {"head": ".1 0 0", "arm_r": "-1.7 0 .5", "arm_r_fore": "-.4 0 0", "arm_l": "-.4 0 .7", "arm_l_fore": "-.9 0 0"})
THROW = plus(RISE(1), BEND(0.25), OPEN, {"head": "-.1 0 0", "arm_r": "-1.35 0 .1", "arm_r_fore": ".35 0 0", "arm_l": "-.2 0 .8"})
add(B, "blaze", 84, ("0", {}), ("14", FAN), ("20!", THROW), ("30", FAN), ("36!", THROW), ("46", FAN), ("52!", THROW), ("64", THROW), ("84", {}), glow="0 1 | 20 4 | 30 2 | 36 4 | 46 2 | 52 4 | 84 1", ground=None)
# Plant: both hands into the ground.
REACH = plus(RISE(1), BEND(-0.1), OPEN, {"arm_*": "-1.2 0 .8", "arm_*_fore": "-.5 0 0", "head": ".1 0 0"})
DUG = plus(RISE(-1), BEND(0.6), OPEN, {"arm_*": "-.95 0 .3", "arm_*_fore": ".4 0 0", "pos:arm_*_fore": "0 6 0", "head": "-.3 0 0"})
add(B, "roots", 78, ("0", {}), ("14", REACH), ("22!", DUG), *shake(DUG, 25, 52, parts=("head", "ring")), ("60", DUG), ("78", {}), glow="0 1 | 14 2 | 22 4 | 52 3 | 78 1", ground=None)
# Earth: claps, and the ground jumps.
WIDE = plus(RISE(3), BEND(-0.15), OPEN, {"arm_*": "-1.4 0 1.2", "arm_*_fore": ".1 0 0", "head": "-.1 0 0"})
CLAP = plus(RISE(0), BEND(0.2), OPEN, {"arm_*": "-1.45 -.55 -.1", "arm_*_fore": ".1 0 0", "head": ".15 0 0"})
add(B, "quake", 88, ("0", {}), ("16", WIDE), ("26!", CLAP), ("34", WIDE), ("44!", CLAP), ("52", WIDE), ("62!", CLAP), ("72", CLAP), ("88", {}), glow="0 1 | 26 4 | 34 2 | 44 4 | 52 2 | 62 5 | 88 1", ground=None)
# Lightning: arms to the sky.
SKY = plus(RISE(3.5), BEND(-0.25), OPEN, SPIN(0.6), {"arm_*": "-2.7 0 .35", "arm_*_fore": "-.1 0 0", "head": "-.45 0 0"})
add(B, "bolts", 90, ("0", {}), ("14", SKY), *shake(SKY, 17, 65, parts=("head", "arm_r", "arm_l")), ("90", {}), glow="0 1 | 14 3 | 20 6 | 26 2 | 32 6 | 38 2 | 44 6 | 50 2 | 56 6 | 66 3 | 90 1", ground=None)
# Water: pushes it away with both palms.
DRAW = plus(RISE(1), BEND(-0.15), OPEN, {"arm_*": "-.9 0 .4", "arm_*_fore": "-1.6 0 0", "head": ".15 0 0"})
PUSH = plus(RISE(1), BEND(0.25), OPEN, {"arm_*": "-1.5 0 .1", "arm_*_fore": ".45 0 0", "hand_*": "-1.1 0 0", "head": "-.1 0 0"})
add(B, "tide", 92, ("0", {}), ("16", DRAW), ("26!", PUSH), ("40", DRAW), ("48!", PUSH), ("60", DRAW), ("68!", PUSH), ("78", PUSH), ("92", {}), glow="0 1 | 26 4 | 40 2 | 48 4 | 60 2 | 68 5 | 92 1", ground=None)
# All five masks, one after another. The hands change with each of them.
TURN = lambda a, pose: plus(pose, SPIN(a), {"scale:ring": "1.15 1.15 1"})
add(B, "judge", 220, ("0", {}), ("16", TURN(0.5, HIDE)), ("24!", TURN(1.25, SHOW)), ("44", TURN(1.6, HIDE)), ("56!", TURN(2.5, LIFT)), ("76", TURN(2.9, HIDE)), ("88!", TURN(3.75, SKY)), ("108", TURN(4.1, HIDE)), ("120!", TURN(5.0, SHOW)),
    ("140", TURN(5.4, HIDE)), ("152!", TURN(6.28, WIDE)), ("172", TURN(6.28, LIFT)), ("180!", TURN(6.28, DROP)), ("196", TURN(6.28, DROP)), ("220", {}),
    glow="0 1 | 24 6 | 44 2 | 56 6 | 76 2 | 88 6 | 108 2 | 120 6 | 140 2 | 152 6 | 172 3 | 180 7 | 220 1", ground=None)
add(B, "command", 176, ("0", {}), *[q for t in (22, 70, 118) for q in ((str(t - 8), HIDE), (f"{t}!", SHOW), (str(t + 28), plus(SHOW, BEND(0.15))), (str(t + 34), plus(SHOW, BEND(0.15))))], ("160", LIFT), ("176", {}), glow="0 1 | 14 .4 | 22 6 | 56 3 | 62 .4 | 70 6 | 104 3 | 110 .4 | 118 6 | 152 3 | 176 1", ground=None)
add(B, "scales", 70, ("0", {}), ("12", HIDE), ("24!", plus(WIDE, {"arm_*": "-1.0 0 1.3"})), ("36", plus(WIDE, {"arm_*": "-1.0 0 1.3", "chest": "0 0 .16"})), ("48", plus(WIDE, {"arm_*": "-1.0 0 1.3", "chest": "0 0 -.12"})), ("70", {}), glow="0 1 | 12 1 | 24 6 | 48 3 | 70 1", ground=None)
