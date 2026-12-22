"""Models of Thunder Steps, Shattered Moor and Starfall Crater, see realm_models.py."""
import math

from pal_kit import Eyes, Mat
from pal_models import PI, pal
from realm_models import sides

M = Mat
BOLT = ("ffe860", "ffffff", "f8b830")


# ---- Thunder Steps ----
@pal
def raijack(p):
    skin, dark, bolt = M("5064a8", "7890d8", "34427c").spots("90a8f0", .05), M("2c2c44", "484868"), M(*BOLT).glow()
    tiger, wood, drum = M("f0b040", "ffd878", "b87820").stripes("40283c", 1, 3), M("a83c38", "d8645c", "702428"), M("f4e8d0", "ffffff", "c8b490")
    p.part("body", (0, 14, 0), (.35, 0, 0), None, ("nod", 0, .6))
    p.box("body", (-4, -8, -2.5), (8, 7, 5), skin)
    p.box("body", (-3, -1.6, -2), (6, 3, 4), skin)
    p.box("body", (-4, .6, -2.6), (8, 3, 5), tiger)
    p.box("body", (-1.5, 3, -2.8), (3, 3, 1), tiger)
    p.part("head", (0, -8, -.6), (-.35, 0, 0), "body", ("look", 0, 1.1))
    p.box("head", (-3.5, -6, -3.5), (7, 6, 6), skin, Eyes(2, 1, "ffe860", (2, 1), "ffffff"))
    # A grin full of teeth
    p.box("head", (-3, -1.6, -4), (6, 2, 1), M("20182c"))
    for n in range(5):
        p.box("head", (-2.8 + n * 1.2, -1.6 + n % 2 * .8, -4.2), (1, 1, 1), M("ffffff"))
    for s, side in sides():
        p.part("horn_" + side, (s * 2, -6, -1), (.1, 0, s * .35), "head")
        p.box("horn_" + side, (-1, -2, -1), (2, 2, 2), bolt)
        p.box("horn_" + side, (-.5 + s * .5, -4, -.5), (1, 2, 1), bolt)
        p.part("ear_" + side, (s * 3.4, -3.4, 0), (0, -s * .3, -s * .3), "head", ("twitch", s, 1.4))
        p.box("ear_" + side, (0 if s > 0 else -5, -1, -.5), (5, 2, 1), skin)
        p.part("hair_" + side, (s * 2.4, -6, 1.6), (-.7, 0, s * .5), "head", ("nod", s, 1.4))
        p.box("hair_" + side, (-1, -5, -1), (2, 6, 2), dark)
        p.part("arm_" + side, (s * 4.8, -7, -.4), (-1.5 if s < 0 else -.7, 0, -s * .5), "body", ("arm", PI if s < 0 else 0, 1.2))
        p.box("arm_" + side, (-1.5, -1, -1.5), (3, 7, 3), skin)
        p.box("arm_" + side, (-2, 4.4, -2), (4, 2, 4), M("e8b84c", "fff0a0"))
        p.part("stick_" + side, (0, 7, 0), (1.4, 0, 0), "arm_" + side)
        p.box("stick_" + side, (-.5, -7, -.5), (1, 9, 1), wood)
        p.box("stick_" + side, (-1.5, -10, -1.5), (3, 3, 3), bolt)
        p.part("leg_" + side, (s * 2.2, 17, 0), (0, 0, 0), None, ("leg", 0 if s < 0 else PI, 1.1))
        p.box("leg_" + side, (-1.5, 0, -1.5), (3, 6, 3), skin)
        p.box("leg_" + side, (-2, 5, -3), (4, 2, 5), dark)
    # Eight drums in a ring that turns behind it
    p.part("ring", (0, -8, 5), (0, 0, 0), "body", ("spin", 0, .7))
    for n in range(8):
        a = n * PI / 4
        p.part(f"arc{n}", (0, 0, 0), (0, 0, a), "ring")
        p.box(f"arc{n}", (-4, -10.6, -.5), (8, 1, 1), M("e8b84c", "fff0a0"))
        p.box(f"arc{n}", (-2.5, -13, -1.5), (5, 5, 3), wood)
        p.box(f"arc{n}", (-2, -12.5, -2), (4, 4, 4), drum)
        p.box(f"arc{n}", (-.5, -11.4, -2.4), (1, 2, 1), bolt)


@pal
def volthydra(p):
    scale, belly = M("30386c", "5060a4", "1c2248").spots("ffe860", .04), M("6878b8", "90a4e0")
    bolt, hot = M(*BOLT).glow(), M("b8e8ff", "ffffff", "70b8f8").glow()
    # The coil it rests on
    for n, (y, r, h) in enumerate(((20.8, 9, 6), (16.6, 7, 5), (13.2, 4.6, 5))):
        p.part(f"coil{n}", (0, y, 1), (.05 * (n - 1), n * .2, .04), None, ("sway", n, .3))
        long1 = math.ceil(2 * r * math.tan(PI / 8)) + 2
        for m in range(8):
            p.part(f"coil{n}_{m}", (0, 0, 0), (0, m * PI / 4, 0), f"coil{n}")
            p.box(f"coil{n}_{m}", (-long1 / 2, -h / 2, r - h / 2), (long1, h, h), scale)
            p.box(f"coil{n}_{m}", (-long1 / 2 + 1, -h / 2 - .4, r - 1), (long1 - 2, 1, 2), bolt if m % 2 else belly)
    for n in range(3):
        p.part(f"tail{n}", (8, 22, 8) if n == 0 else (0, 0, 5), (.06, .7 - n * .5, 0), None if n == 0 else f"tail{n - 1}", ("wave", n, 1))
        w = 4 - n
        p.box(f"tail{n}", (-w / 2, -w / 2, 0), (w, w, 6), scale)
    p.box("tail2", (-.5, -3, 5), (1, 6, 3), bolt)
    p.part("body", (0, 12, 0), anim=("nod", 0, .3))
    p.box("body", (-3.5, -4, -3), (7, 7, 7), scale)
    # Five necks out of lightning, every piece turns the other way
    for n in range(5):
        k = n - 2
        last = "body"
        for m in range(4):
            name = f"neck{n}_{m}"
            turn = .38 if (m + n) % 2 else -.38
            p.part(name, (k * 1.3, -3, -1 + abs(k) * .6) if m == 0 else (0, -3.8, 0), ((.1 if m else -.12) + (.12 if m == 3 else 0), 0, turn + (k * .42 if m == 0 else 0)), last, ("wave", n * 1.3 + m * .8, .5))
            w = 2
            p.box(name, (-w / 2, -4.6 - (n == 2), -w / 2), (w, 5 + (n == 2), w), bolt if m % 2 else hot)
            last = name
        name = f"head{n}"
        # Straight again, whatever the neck does
        p.part(name, (0, -4 - (n == 2), 0), (-.1, k * -.3, -k * .3), last, ("look", n * 1.7, 1))
        big = 1 if n == 2 else 0
        p.box(name, (-2 - big / 2, -3 - big, -4), (4 + big, 3 + big, 5), scale)
        p.box(name, (-1.5 - big / 2, -2, -7 - big), (3 + big, 2, 3 + big), scale)
        p.part(name + "jaw", (0, -.2, -2), (.35, 0, 0), name, ("nod", n * 2, 1.6))
        p.box(name + "jaw", (-1.5, 0, -4.4), (3, 1, 5), belly)
        for s, side in sides():
            p.box(name, (s * (2 + big / 2) - .5, -2.6 - big, -3.4), (1, 1, 2), hot)
            p.box(name, (s * 1.2 - .5, -.4, -6.6 - big), (1, 1, 1), M("ffffff"))
            p.part(name + "horn" + side, (s * 1.4, -3 - big, 0), (-.7, 0, s * .4), name)
            p.box(name + "horn" + side, (-.5, -4 - big, -.5), (1, 5 + big, 1), bolt)


@pal
def stepgiant(p):
    rock, dark, moss = M("4c4c5c", "6c6c80", "303040").spots("3c3c4c", .16, 2), M("30303c", "444454"), M("6c8c58", "8cac70")
    bolt, eye = M(*BOLT).glow(), M("ffe860", "ffffff").glow()
    p.part("body", (0, 9, 0), (.18, 0, 0), None, ("nod", 0, .3))
    p.box("body", (-7, -7, -5), (14, 13, 9), rock)
    p.box("body", (-8, -9, -4.4), (16, 6, 8), rock)
    # Its back is a staircase
    for n in range(5):
        p.box("body", (-6, -11 + n * 3.4, 3.4), (12, 4, 3 + n * 2), dark if n % 2 else rock)
        p.box("body", (-6, -11.6 + n * 3.4, 3.4 + max(0, n * 2)), (12, 1, 3), moss if n in (1, 3) else M("6c6c80", "8c8ca0"))
        if n % 2 == 0:
            p.box("body", (-3 + n, -11.8 + n * 3.4, 4.4 + n * 2), (3, 1, 1), bolt)
    for x, y, h in ((-4, -6, 5), (1, -2, 6), (4, -7, 3)):
        p.box("body", (x, y, -5.4), (1, h, 1), bolt)
    p.part("head", (0, -7.6, -4.4), (-.1, 0, 0), "body", ("look", 0, .6))
    p.box("head", (-3.5, -5, -5), (7, 7, 6), rock)
    p.box("head", (-4, -5.6, -5.6), (8, 2, 6), dark)
    p.box("head", (-4, .6, -5.8), (8, 2, 5), dark)
    for s, side in sides():
        p.box("head", (s * 1.8 - 1, -3, -5.4), (2, 2, 1), eye)
        p.box("head", (s * 2.6 - .5, -1, -5.9), (1, 2, 1), M("8c8ca0"))
        # Columns grow out of its shoulders
        p.part("shoulder_" + side, (s * 8, -7, 0), (0, 0, s * .1), "body")
        for n, (x, z, h) in enumerate(((0, -2, 7), (2 * s, 1, 5), (-1 * s, 2, 9))):
            p.box("shoulder_" + side, (x - 1.5, -h, z - 1.5), (3, h + 2, 3), dark if n % 2 else rock)
        p.part("arm_" + side, (s * 9, -5, -.6), (-.35, 0, -s * .16), "body", ("arm", PI if s < 0 else 0, .5))
        p.box("arm_" + side, (-2.5, -1, -2.5), (5, 9, 5), rock)
        p.box("arm_" + side, (-.5, 1, -2.9), (1, 6, 1), bolt)
        p.part("fore_" + side, (0, 7.6, 0), (-.1, 0, s * .1), "arm_" + side)
        p.box("fore_" + side, (-3.5, 0, -3.5), (7, 8, 7), dark)
        p.box("fore_" + side, (-3, 7.4, -3), (6, 2, 6), rock)
        p.part("leg_" + side, (s * 4, 14, 0), (0, 0, 0), None, ("leg", 0 if s < 0 else PI, .5))
        p.box("leg_" + side, (-3, 0, -3), (6, 8, 6), rock)
        p.box("leg_" + side, (-3.5, 7, -4), (7, 3, 8), dark)


@pal
def anvilcloud(p):
    p.hover = 7
    iron, dark = M("50505c", "7c7c8c", "34343c").spots("3c3c48", .1), M("34343c", "50505c")
    cloud, storm, bolt = M("8c94b4", "c0c8e0", "5c6488"), M("5c6488", "8c94b4", "3c4468"), M(*BOLT).glow()
    p.part("body", (0, 14, 0), anim=("nod", 0, .6))
    # The anvil is its head
    p.box("body", (-6, -12, -4), (12, 4, 8), iron)
    p.box("body", (-10, -11.6, -2.5), (4, 2, 5), iron)
    p.box("body", (-12, -11.4, -1.5), (2, 1, 3), iron)
    p.box("body", (6, -12, -3), (3, 3, 6), iron)
    p.box("body", (-4, -8, -3), (8, 3, 6), dark)
    p.box("body", (-5.5, -5, -3.6), (11, 2, 7), iron)
    p.box("body", (-3, -12.4, -2), (5, 1, 3), M("ff9040", "ffe080").glow())
    for s, side in sides():
        p.box("body", (s * 2.6 - 1, -10.6, -4.5), (2, 2, 1), bolt)
        p.part("brow_" + side, (s * 2.6, -11, -4.4), (0, 0, s * .35), "body")
        p.box("brow_" + side, (-2, -.8, -.6), (4, 1, 1), dark)
    p.box("body", (-2, -7.4, -3.5), (4, 1, 1), bolt)
    for n in range(4):
        p.box("body", (-1.8 + n * 1.1, -7.8 + n % 2 * .6, -3.7), (1, 1, 1), dark)
    # Its body is a storm cloud
    for n, (x, y, z, w, h, d) in enumerate(((-7, -2, -1, 8, 6, 8), (6, -2, 0, 9, 6, 8), (0, -1, -3, 10, 7, 7), (0, -2, 5, 12, 6, 6), (-3, 3, 0, 9, 4, 7), (4, 3, 1, 7, 4, 6))):
        p.part(f"puff{n}", (x, y, z), (0, 0, 0), "body", ("pulse", n * 1.1, 1.3))
        p.box(f"puff{n}", (-w / 2, 0, -d / 2), (w, h, d), storm if n > 3 else cloud)
    # Hammers rain out of it
    for n in range(6):
        a = n * PI / 3 + .3
        p.part(f"rain{n}", (6 * math.sin(a), 6, 4 * math.cos(a)), (.15, a, 0), "body", ("dangle", n * 1.1, 1.8))
        long1 = 3 + n * 5 % 4
        p.box(f"rain{n}", (-.5, 0, -.5), (1, long1, 1), bolt)
        p.box(f"rain{n}", (-.5, long1, -.5), (1, 4, 1), M("8c5c3c", "b88058"))
        p.box(f"rain{n}", (-2.5, long1 + 3, -1.5), (5, 3, 3), iron)
    for s, side in sides():
        p.part("arm_" + side, (s * 10, -1, -1), (-1.1 if s > 0 else -.5, 0, -s * .5), "body", ("arm", PI if s < 0 else 0, 1))
        p.box("arm_" + side, (-2, -1, -2), (4, 6, 4), cloud)
        p.box("arm_" + side, (-1.5, 5, -1.5), (3, 3, 3), storm)
    p.part("hammer", (0, 7.4, 0), (1.2, 0, 0), "arm_l")
    p.box("hammer", (-.5, -10, -.5), (1, 13, 1), M("8c5c3c", "b88058"))
    p.box("hammer", (-2.5, -14, -4), (5, 5, 8), iron)
    p.box("hammer", (-3, -13, -1), (6, 3, 2), bolt)


@pal
def stormroc(p):
    p.hover = 9
    down, dark = M("38406c", "5c68a4", "242a4c"), M("242a4c", "3c4470")
    bolt, hot, beak = M(*BOLT).glow(), M("c0f0ff", "ffffff", "80c0ff").glow(), M("f0b848", "ffe08c", "b07c28")
    p.part("body", (0, 12, 0), (-.12, 0, 0), None, ("nod", 0, .5))
    p.box("body", (-5, -5, -8), (10, 10, 16), down)
    p.box("body", (-4, 1, -8.6), (8, 5, 10), M("c8d4f0", "f0f8ff", "9cacd4"))
    p.box("body", (-3, -5.8, -6), (6, 1, 12), dark)
    p.part("neck", (0, -3, -7), (.55, 0, 0), "body", ("nod", 1, .6))
    p.box("neck", (-3, -7, -3), (6, 9, 6), down)
    for n in range(6):
        a = n * PI / 3
        p.part(f"ruff{n}", (2.6 * math.sin(a), -1, 2.6 * math.cos(a)), (-math.cos(a) * .7, 0, math.sin(a) * .7), "neck", ("nod", n, 1))
        p.box(f"ruff{n}", (-1, 0, -.5), (2, 5, 1), bolt if n % 2 else hot)
    p.part("head", (0, -7, 0), (-.45, 0, 0), "neck", ("look", 0, .8))
    p.box("head", (-3.5, -5, -5), (7, 6, 8), down)
    p.box("head", (-2, -3.4, -9), (4, 3, 4), beak)
    p.box("head", (-1.5, -3, -11), (3, 3, 2), beak)
    p.box("head", (-1, -1, -11.4), (2, 3, 2), beak)
    p.part("jaw", (0, -.2, -4.6), (.25, 0, 0), "head", ("nod", 2, 1))
    p.box("jaw", (-1.5, 0, -4), (3, 1, 4), beak)
    for s, side in sides():
        p.box("head", (s * 3.4 - .5, -3.8, -4), (1, 2, 2), bolt)
        p.box("head", (s * 2.6 - 1.5, -5.6, -5.4), (3, 1, 5), dark)
    # Every feather is a frozen flash, so the crest and the wings zigzag
    for n in range(5):
        k = n - 2
        p.part(f"crest{n}", (k * 1.1, -4.6, 1), (-1 - abs(k) * .1, 0, k * .25), "head", ("nod", n * .7, 1.2))
        p.box(f"crest{n}", (-1, -5, -.5), (2, 5, 1), bolt if n % 2 == 0 else hot)
        p.box(f"crest{n}", (0, -9 + abs(k), -.5), (1, 5, 1), bolt if n % 2 == 0 else hot)
    for s, side in sides():
        p.part("wing_" + side, (s * 4.4, -3.4, -4), (0, s * .1, s * -.3), "body", ("flap", 0 if s < 0 else PI, 1))
        p.box("wing_" + side, (-10 if s < 0 else 0, -1.5, -2), (10, 3, 5), down)
        p.part("mid_" + side, (s * 9.6, 0, 0), (0, s * -.3, s * .22), "wing_" + side, ("flap", .7 if s < 0 else PI + .7, .9))
        p.box("mid_" + side, (-9 if s < 0 else 0, -1, -1.6), (9, 2, 4), dark)
        for n in range(3):
            p.part(f"inner{n}_{side}", (s * (2 + n * 3), .2, 2.6), (.05, s * -.06, 0), "wing_" + side, ("nod", n, .5))
            p.box(f"inner{n}_{side}", (-1.5, -.5, 0), (3, 1, 7), hot if n % 2 else down)
            p.box(f"inner{n}_{side}", (-1.5 + s, -.5, 6.4), (2, 1, 5), bolt)
        for n in range(4):
            p.part(f"outer{n}_{side}", (s * (1.4 + n * 2.4), 0, 2), (.05, s * (.06 + n * .16), 0), "mid_" + side, ("nod", n + 1, .6))
            long1 = 7 - n % 2
            p.box(f"outer{n}_{side}", (-1, -.5, 0), (2, 1, long1), bolt if n % 2 else hot)
            p.box(f"outer{n}_{side}", (-1 + s, -.5, long1 - .6), (2, 1, 5), bolt if n % 2 else hot)
        p.part("leg_" + side, (s * 2.6, 4.6, 3), (.5, 0, 0), "body", ("dangle", s, .6))
        p.box("leg_" + side, (-1.5, 0, -1.5), (3, 4, 3), dark)
        p.box("leg_" + side, (-1, 4, -1), (2, 3, 2), beak)
        for n in range(3):
            p.part(f"claw{n}_{side}", (0, 6.6, 0), (-.5, (n - 1) * .5, 0), "leg_" + side)
            p.box(f"claw{n}_{side}", (-.5, 0, -4), (1, 1, 4), beak)
            p.box(f"claw{n}_{side}", (-.5, .6, -4.6), (1, 2, 1), bolt)
    for n in range(5):
        k = n - 2
        p.part(f"tail{n}", (k * 1.5, -2, 7), (.1, k * .2, 0), "body", ("nod", n * .6, 1))
        p.box(f"tail{n}", (-1, -.5, 0), (2, 1, 8), hot if n % 2 else bolt)
        p.box(f"tail{n}", (0, -.5, 7.4), (2, 1, 6), hot if n % 2 else bolt)


# ---- Shattered Moor ----
RIFT = ("b070ff", "f0d8ff", "7038d8")


@pal
def crackwalker(p):
    void, edge = M("140c24", "241840", "08040e"), M(*RIFT).glow()
    glass = M("90a8b0", "c8dce0", "60787f")
    # Only what is inside of the cracks can be seen. All of it is as thin as they are
    p.part("body", (0, 11, 0), (.35, 0, .06), None, ("sway", 0, .5))
    p.box("body", (-3, -8, -.5), (6, 4, 1), void)
    p.box("body", (-1.5, -4, -.5), (4, 4, 1), void)
    p.box("body", (-2.5, 0, -.5), (4, 3, 1), void)
    for x, y, h in ((-3.4, -8, 4), (2.6, -8, 4), (-1.9, -4, 4), (2.2, -4, 4), (-2.9, 0, 3), (1.2, 0, 3)):
        p.box("body", (x, y, -.7), (1, h, 1), edge)
    p.part("head", (0, -8.4, -.4), (-.2, 0, .2), "body", ("twitch", 0, 1))
    p.box("head", (-1, -2, -.5), (1, 3, 1), edge)
    p.box("head", (-3, -8, -.5), (6, 6, 1), void)
    p.box("head", (-3.5, -9, -.7), (3, 1, 1), edge)
    p.box("head", (.6, -10, -.7), (3, 1, 1), edge)
    p.box("head", (-3.6, -8, -.7), (1, 5, 1), edge)
    p.box("head", (2.6, -9, -.7), (1, 5, 1), edge)
    # One eye, and a mouth that goes around the corner
    p.box("head", (-1.5, -6.6, -.9), (3, 2, 1), M("ffffff", "ffffff").glow())
    p.box("head", (-.5, -6.6, -1.1), (1, 2, 1), M("7038d8"))
    for n in range(5):
        p.box("head", (-2.4 + n, -3.6 + (n % 2) * .7, -.8), (1, 1, 1), edge)
    for s, side in sides():
        last = "body"
        for m, (pos, rot, long1) in enumerate((((s * 3, -7, 0), (-.7, 0, -s * .9), 7), ((0, 6.6, 0), (-.5, 0, s * 1.2), 8), ((0, 7.6, 0), (-.3, 0, -s * .7), 4))):
            name = f"arm{m}_{side}"
            p.part(name, pos, rot, last, ("arm", (PI if s < 0 else 0) + m, .5) if m == 0 else ("twitch", m + s, 1))
            p.box(name, (-1, 0, -.5), (2, long1, 1), void)
            p.box(name, (-1.2 if s < 0 else .2, 0, -.7), (1, long1, 1), edge)
            last = name
        for n in range(3):
            p.part(f"claw{n}_{side}", (n - 1, 3.6, 0), (-.3, 0, (1 - n) * .4), last)
            p.box(f"claw{n}_{side}", (-.5, 0, -.5), (1, 5, 1), edge)
        p.part("leg_" + side, (s * 1.4, 14, 0), (-.1, 0, -s * .3), None, ("leg", 0 if s < 0 else PI, .9))
        p.box("leg_" + side, (-1, 0, -.5), (2, 5, 1), void)
        p.part("shin_" + side, (0, 4.8, 0), (.2, 0, s * .55), "leg_" + side)
        p.box("shin_" + side, (-.5, 0, -.5), (1, 5, 1), edge)
    # Pieces of the ground it came through
    for n in range(6):
        a = n * PI / 3 + .2
        p.part(f"floe{n}", (7.6 * math.sin(a), 22.4 - n % 3 * 1.6, 7 * math.cos(a)), (.12 * (n % 3 - 1), a, .1), None, ("nod", n, 1.4))
        p.box(f"floe{n}", (-2.5, -1, -2), (5, 1, 4), M("6c8470", "94ac90"))
        p.box(f"floe{n}", (-2, 0, -1.5), (4, 1, 3), glass)


@pal
def orbitoad(p):
    skin, belly = M("5c6c54", "88a078", "3c4838").spots("a8c088", .1, 2), M("c0c8a0", "e0e8c0")
    moon, eye = M("d8d8e8", "ffffff", "9c9cb8").spots("a8a8c4", .14), M("b070ff", "f0d8ff").glow()
    p.part("body", (0, 17, 1), (-.22, 0, 0), None, ("pulse", 0, .7))
    p.box("body", (-7, -5, -7), (14, 9, 14), skin)
    p.box("body", (-6, 1, -7.6), (12, 4, 11), belly)
    p.box("body", (-6, -6, -4), (12, 2, 9), skin)
    for x, z in ((-4, -2), (2, -3), (-2, 2), (4, 3), (0, 5)):
        # Craters instead of warts
        p.box("body", (x - 1.5, -6.8, z - 1.5), (3, 1, 3), M("3c4838", "586850"))
        p.box("body", (x - .5, -7, z - .5), (1, 1, 1), eye)
    p.part("head", (0, -3, -6), (.22, 0, 0), "body", ("look", 0, .4))
    p.box("head", (-6, -4, -5), (12, 6, 7), skin)
    p.box("head", (-6.4, 0, -5.4), (13, 1, 7), M("2c3428"))
    p.part("throat", (0, 1.4, -2), (0, 0, 0), "head", ("pulse", 1, 3))
    p.box("throat", (-4.5, 0, -3), (9, 4, 6), belly)
    for s, side in sides():
        p.part("eye_" + side, (s * 4, -3.6, -1.6), (0, s * -.3, 0), "head", ("pulse", s, .6))
        p.box("eye_" + side, (-2, -4, -2.5), (4, 4, 5), skin)
        p.box("eye_" + side, (-1.5, -3.4, -3), (3, 3, 1), eye)
        p.box("eye_" + side, (-1.5, -2.4, -3.3), (3, 1, 1), M("1c1030"))
        p.part("front_" + side, (s * 6, 18, -3), (0, -s * .3, 0), None, ("leg", 0 if s < 0 else PI, .6))
        p.box("front_" + side, (-1.5, 0, -1.5), (3, 5, 3), skin)
        p.box("front_" + side, (-2.5, 4.6, -4), (5, 1, 5), skin)
        p.part("back_" + side, (s * 7, 18, 5), (0, s * .3, 0), None, ("leg", PI if s < 0 else 0, .6))
        p.box("back_" + side, (-2.5, -3, -4), (5, 6, 8), skin)
        p.box("back_" + side, (-2.5, 3, -5.4), (5, 3, 9), skin)
    # Its moons. Two rings, one of them leans
    for r, (count, far, high, lean) in enumerate(((3, 14, -9, .25), (2, 11, -13, -.35))):
        p.part(f"orbit{r}", (0, 17 + high, 0), (lean, 0, lean * .6), None)
        p.part(f"turn{r}", (0, 0, 0), (0, r, 0), f"orbit{r}", ("spin_y", r, 1.1 - r * 1.9))
        for n in range(count):
            a = n * 2 * PI / count
            size = 4 - n
            p.part(f"moon{r}_{n}", (far * math.sin(a), 0, far * math.cos(a)), (.3, a, 0), f"turn{r}")
            p.box(f"moon{r}_{n}", (-size / 2, -size / 2, -size / 2), (size, size, size), moon if n != 1 else M("c08858", "e8b888", "8c5c38"))
            p.box(f"moon{r}_{n}", (-size / 2 + .5, -size / 2 - .5, -size / 2 + .5), (max(1, size - 1), size + 1, max(1, size - 1)), moon if n != 1 else M("c08858", "e8b888", "8c5c38"))


@pal
def halfking(p):
    stone, robe = M("8c90a4", "b8bcd0", "5c6074"), M("503868", "785498", "34244c")
    gold, rift, fur = M("d8a848", "ffe490", "986c28"), M(*RIFT).glow(), M("e4e4f0", "ffffff").spots("40385c", .1)
    # Both halves are complete, only not at the same place
    for s, side in sides():
        off, down = (-2.6, 1.6) if s < 0 else (1.4, -1)
        name = "half_" + side
        p.part(name, (s * 1, 7 + down, off), (.05, 0, 0), None, ("sway", 1.6 if s < 0 else 0, .35))
        x = -7 if s < 0 else 0
        p.box(name, (x, -8, -4), (7, 11, 8), robe)
        p.box(name, (-9 if s < 0 else 0, -9, -4.6), (9, 4, 9), fur)
        p.box(name, (-3 if s < 0 else 0, -5, -4.5), (3, 9, 1), gold)
        p.box(name, (x, 2, -4.5), (7, 2, 9), gold)
        # Where it was cut there is nothing but light
        p.box(name, (-.6 if s < 0 else -.4, -8.4, -3.4), (1, 12, 7), rift)
        p.part("skirt_" + side, (s * 3.4, 3.6, 0), (0, 0, -s * .06), name, ("nod", s, .4))
        p.box("skirt_" + side, (-4, 0, -4.5), (8, 7, 9), robe)
        p.box("skirt_" + side, (-4, 6, -4.8), (8, 1, 10), gold)
        p.part("head_" + side, (0, -9, -1), (0, 0, 0), name, ("look", 0 if s > 0 else .5, .5))
        p.box("head_" + side, (-4 if s < 0 else 0, -7, -3.5), (4, 7, 7), stone)
        p.box("head_" + side, (-.5 if s < 0 else -.5, -6.6, -3), (1, 6, 6), rift)
        p.box("head_" + side, (s * 2 - 1, -4.6, -4), (2, 1, 1), M("d0a0ff", "ffffff").glow())
        p.box("head_" + side, (-4 if s < 0 else 0, -1.4, -4.4), (4, 5, 2), fur)
        p.box("head_" + side, (-4.6 if s < 0 else -.4, -9, -4), (5, 3, 8), gold)
        for n in range(3):
            p.box("head_" + side, (s * (.9 + n * 1.5) - .5, -11 - (n == 0) * 2 - (n == 2), -4), (1, 3 + (n == 0) * 2, 1), gold)
        p.box("head_" + side, (s * 2.4 - .5, -8.4, -4.4), (1, 1, 1), rift)
        p.part("arm_" + side, (s * 8.6, -5.6, 0), (-.9 if s > 0 else -.3, 0, -s * .2), name, ("arm", PI if s < 0 else 0, .6))
        p.box("arm_" + side, (-2.5, -1, -2.5), (5, 8, 5), robe)
        p.box("arm_" + side, (-3, 6, -3), (6, 2, 6), gold)
        p.box("arm_" + side, (-2, 8, -2), (4, 4, 4), stone)
        p.part("leg_" + side, (s * 4, 18, off), (0, 0, 0), None, ("leg", 0 if s < 0 else PI, .5))
        p.box("leg_" + side, (-2.5, -1, -2.5), (5, 6, 5), stone)
        p.box("leg_" + side, (-3, 4, -4), (6, 3, 7), gold)
    # Even his sword is broken into two that do not fit
    p.part("sword", (0, 10, 0), (1.3, 0, 0), "arm_l")
    p.box("sword", (-1, -1, -1), (2, 6, 2), M("402c58"))
    p.box("sword", (-4, -3, -1), (8, 2, 2), gold)
    p.box("sword", (-2, -12, -.5), (4, 9, 1), M("b8c4dc", "f0f8ff", "8090b0"))
    p.box("sword", (-1.5, -14, -.4), (3, 1, 1), rift)
    p.box("sword", (0, -25, -.5), (4, 10, 1), M("b8c4dc", "f0f8ff", "8090b0"))
    p.box("sword", (1, -28, -.5), (2, 3, 1), M("b8c4dc", "f0f8ff", "8090b0"))


@pal
def moorbanshee(p):
    p.hover = 5
    fog, pale = M("9cb4b8", "d0e4e4", "6c868c"), M("d4e4e4", "ffffff", "a4bcc0")
    glass, rift = M("70c0c8", "d8ffff", "3c8890").outer("e8ffff", 1), M("a0f4ff", "ffffff").glow()
    p.part("body", (0, 10, 0), (.12, 0, 0), None, ("sway", 0, .8))
    p.box("body", (-2.5, -6, -1.5), (5, 7, 3), pale)
    p.part("head", (0, -6.4, 0), (-.2, 0, .06), "body", ("look", 0, .8))
    p.box("head", (-2.5, -7, -2.5), (5, 7, 5), pale)
    # The scream
    p.box("head", (-1.5, -3, -2.8), (3, 3, 1), M("102428"))
    p.box("head", (-.5, -2.4, -3), (1, 2, 1), rift)
    for s, side in sides():
        p.box("head", (s * 1.4 - .5, -5.4, -2.8), (1, 2, 1), rift)
        p.box("head", (s * 1.4 - .5, -3.4, -2.7), (1, 2, 1), M("5ca8b0"))
        p.part("hair_" + side, (s * 2.4, -6.4, .6), (-.2, 0, -s * .3), "head", ("nod", s, 1.3))
        p.box("hair_" + side, (-1, 0, -2), (2, 10, 4), fog)
        p.part("arm_" + side, (s * 3, -5, 0), (-1.5, 0, -s * .7), "body", ("arm", PI if s < 0 else 0, .8))
        p.box("arm_" + side, (-1, 0, -1), (2, 7, 2), pale)
        p.part("fore_" + side, (0, 6.6, 0), (-.5, 0, s * .4), "arm_" + side, ("nod", s, 1))
        p.box("fore_" + side, (-.5, 0, -.5), (1, 6, 1), pale)
        p.part("sleeve_" + side, (0, 2, .6), (.7, 0, 0), "arm_" + side, ("nod", s + 1, 1.6))
        p.box("sleeve_" + side, (-1, 0, 0), (2, 9, 4), fog)
        for n in range(3):
            p.part(f"claw{n}_{side}", (0, 5.6, 0), (-.3, 0, (1 - n) * .5), "fore_" + side)
            p.box(f"claw{n}_{side}", (-.5, 0, -.5), (1, 5, 1), glass)
        # Wings out of splinters that nothing holds together
        for n in range(5):
            a = -.9 + n * .42
            p.part(f"shard{n}_{side}", (s * (4 + n % 2), -4, 3), (.1, s * -.35, s * a), "body", ("flap", n * .5 + (0 if s < 0 else PI), .5))
            long1 = 12 - abs(n - 1) * 2
            p.box(f"shard{n}_{side}", (3 if s > 0 else -3 - long1, -1, -.5), (long1, 3, 1), glass)
            p.box(f"shard{n}_{side}", (3 + long1 - .4 if s > 0 else -6 - long1 + .4, 0, -.5), (3, 1, 1), glass)
    p.part("back", (0, -6, 2.6), (-.35, 0, 0), "head", ("nod", 0, 1.1))
    p.box("back", (-3, 0, -1), (6, 13, 2), fog)
    # Fog instead of legs
    for n in range(5):
        w = (7, 9, 8, 5, 2)[n]
        p.part(f"mist{n}", (0, .6, 0) if n == 0 else (0, 3, 0), (.14, 0, 0), "body" if n == 0 else f"mist{n - 1}", ("wave", n * .9, 1.2))
        p.box(f"mist{n}", (-w / 2, 0, -max(2, w - 2) / 2), (w, 4, max(2, w - 2)), fog if n % 2 else M("7c989c", "a8c4c4", "587478"))
    for n in range(4):
        a = n * PI / 2 + .6
        p.part(f"spin{n}", (0, 4, 0), (0, a, 0), "body", ("spin_y", n, 1.5))
        p.box(f"spin{n}", (-1, n - 2, 8), (2, 3, 1), glass)


@pal
def paradox(p):
    p.hover = 8
    # The same dragon twice, once in black and once in white. They bite each other and share one tail
    eyes = {"a": M("ff70c0", "ffffff").glow(), "b": M("70f0ff", "ffffff").glow()}
    skins = {"a": (M("382c54", "5c4c84", "221a38").spots("b070ff", .05), M("6c5898", "9880c8")), "b": (M("d0d0e8", "ffffff", "9c9cbc").spots("b070ff", .05), M("a8a8cc", "d0d0f0"))}
    rift = M(*RIFT).glow()
    p.part("core", (0, 13, 0), (0, 0, 0), None, ("nod", 0, .5))
    p.part("heart", (0, 7, 0), (.6, .6, 0), "core", ("spin_y", 0, 1.4))
    p.box("heart", (-2, -2, -2), (4, 4, 4), rift)
    p.box("heart", (-1, -3, -1), (2, 6, 2), rift)
    for s, side in sides():
        k = "a" if s < 0 else "b"
        skin, fin = skins[k]
        beat = 0 if s < 0 else PI
        # They rear up in front of each other, like on a coat of arms
        p.part(k, (s * 9, 0, 0), (0, s * PI / 2, 0), "core", ("nod", beat, .4))
        p.part(k + "chest", (0, 0, 0), (-.25, 0, 0), k)
        p.box(k + "chest", (-3, -6, -3), (6, 8, 6), skin)
        p.box(k + "chest", (-2.5, 2, -2.5), (5, 5, 5), skin)
        p.box(k + "chest", (-2, -5, -3.6), (4, 10, 1), fin)
        for n in range(4):
            p.box(k + "chest", (-.5, -6 + n * 3, 2.6), (1, 2, 2), rift)
        neck = k + "chest"
        for n in range(3):
            name = f"{k}neck{n}"
            p.part(name, (0, -5, 0) if n == 0 else (0, -4, 0), ((-.35, .45, .55)[n], 0, 0), neck, ("nod", beat + n, .7))
            w = (5, 4, 4)[n]
            p.box(name, (-w / 2, -4.6, -w / 2), (w, 5, w), skin)
            p.box(name, (-.5, -4, w / 2 - .4), (1, 2, 2), fin)
            neck = name
        p.part(k + "head", (0, -4, 0), (-.5, s * .12, 0), neck, ("look", beat, .5))
        p.box(k + "head", (-3, -4, -4), (6, 5, 6), skin)
        p.box(k + "head", (-2, -2.6, -9), (4, 2, 5), skin)
        p.part(k + "jaw", (0, .2, -2), (.6, 0, 0), k + "head", ("nod", beat, 1.6))
        p.box(k + "jaw", (-1.5, 0, -6.4), (3, 2, 7), skin)
        for n in range(3):
            p.box(k + "jaw", (-1.6 + n * 1.1, -1, -6.2), (1, 1, 1), M("ffffff"))
        for t, tag in sides():
            p.box(k + "head", (t * 2.9 - .5, -3, -3), (1, 2, 2), eyes[k])
            p.box(k + "head", (t * 1.5 - .5, -.8, -8.6), (1, 2, 1), M("ffffff"))
            p.part(f"{k}horn{tag}", (t * 2, -3.6, 1), (-.9, 0, t * .3), k + "head")
            p.box(f"{k}horn{tag}", (-1, -4, -1), (2, 4, 2), fin)
            p.box(f"{k}horn{tag}", (-.5, -8, -.5), (1, 4, 1), rift)
            p.part(f"{k}arm{tag}", (t * 3, -3, -2), (-1.3, 0, -t * .3), k + "chest", ("arm", beat + t, .6))
            p.box(f"{k}arm{tag}", (-1, 0, -1), (2, 5, 2), skin)
            p.box(f"{k}arm{tag}", (-1.5, 4.6, -1.5), (3, 2, 3), fin)
            p.part(f"{k}leg{tag}", (t * 2.4, 6, -1), (-.7, 0, -t * .2), k + "chest", ("dangle", beat + t, .8))
            p.box(f"{k}leg{tag}", (-1.5, 0, -1.5), (3, 5, 3), skin)
            p.box(f"{k}leg{tag}", (-1.5, 4.6, -3.4), (3, 1, 5), fin)
            # Wings to the outside
            p.part(f"{k}wing{tag}", (t * 1.6, -4, 2.4), (.7, t * .35, 0), k + "chest", ("nod", beat + t * .3, 1.4))
            p.box(f"{k}wing{tag}", (-.5, -1, 0), (1, 2, 12), skin)
            p.box(f"{k}wing{tag}", (-.4, 1, 1), (1, 7, 10), fin)
            p.part(f"{k}tip{tag}", (0, 0, 11.4), (-.7, 0, 0), f"{k}wing{tag}", ("nod", beat + 1, 1.4))
            p.box(f"{k}tip{tag}", (-.4, -.5, 0), (1, 1, 9), skin)
            p.box(f"{k}tip{tag}", (-.3, .5, 0), (1, 5, 6), fin)
            p.box(f"{k}tip{tag}", (-.3, .5, 6), (1, 2, 3), rift)
        last = k + "chest"
        for n in range(4):
            name = f"{k}tail{n}"
            w = (4, 4, 3, 2)[n]
            p.part(name, (0, 6.4, 1) if n == 0 else (0, 3.6, 0), ((.9, -.75, -.95, -.8)[n], 0, 0), last, ("nod", beat + n, .6))
            p.box(name, (-w / 2, 0, -w / 2), (w, 4, w), skin)
            p.box(name, (-.5, 1, w / 2 - .4), (1, 2, 1), rift)
            last = name


# ---- Starfall Crater ----
STAR = ("fff4c0", "ffffff", "ffc860")


@pal
def cometcolt(p):
    coat, star = M("2c3468", "5060a8", "1a2044").spots("ffffff", .07), M(*STAR).glow()
    fire = [M("ff9838", "ffd880").glow(), M("ffd060", "fff8d0").glow(), M("70c8ff", "e0f8ff").glow()]
    p.part("body", (0, 12, 0), (-.06, 0, 0), None, ("nod", 0, .5))
    p.box("body", (-3, -4, -6), (6, 7, 12), coat)
    p.box("body", (-3.4, -4.4, -6.4), (7, 6, 5), coat)
    for n, (z, f) in enumerate(((-4.4, 0), (4.4, PI))):
        for s, side in sides():
            p.part(f"leg{n}_{side}", (s * 2.2, 14, z), (0, 0, 0), None, ("leg", f + (0 if s < 0 else .6), 1.3))
            p.box(f"leg{n}_{side}", (-1, 0, -1), (2, 7, 2), coat)
            p.box(f"leg{n}_{side}", (-1.5, 7, -1.5), (3, 3, 3), star)
            p.part(f"trail{n}_{side}", (0, 7.4, 1.4), (.35, 0, 0), f"leg{n}_{side}", ("nod", n + s, 3))
            p.box(f"trail{n}_{side}", (-.5, -.5, 0), (1, 2, 5), fire[(n + (s > 0)) % 3])
    p.part("neck", (0, 9.4, -5), (.5, 0, 0), None, ("nod", 1, .7))
    p.box("neck", (-1.5, -7, -2), (3, 9, 4), coat)
    p.part("head", (0, -6.4, -.6), (-.15, 0, 0), "neck", ("look", 0, 1))
    p.box("head", (-2.5, -4.6, -3.5), (5, 5, 6), coat)
    p.box("head", (-1.5, -2.6, -7), (3, 3, 4), coat)
    p.box("head", (-1.5, -2, -7.4), (3, 2, 1), M("8494d8", "b8c4f4"))
    p.box("head", (-1, -4.8, -4), (2, 2, 1), star)
    for s, side in sides():
        p.box("head", (s * 2.2 - .5, -3, -2.8), (1, 2, 2), M("ffffff", "ffffff").glow())
        p.part("ear_" + side, (s * 1.6, -4.4, 1), (0, 0, s * .25), "head", ("twitch", s, 1.4))
        p.box("ear_" + side, (-.5, -3, -1), (1, 3, 2), coat)
    # Mane and tail burn like the tail of a comet
    for n in range(6):
        p.part(f"mane{n}", (0, -9 + n * 1.9, 1.4), (-.35 - n * .05, 0, (n % 3 - 1) * .25), "neck", ("nod", n * .9, 2.2))
        p.box(f"mane{n}", (-1, -1, 0), (2, 3, 5 + n % 2 * 2), fire[n % 3])
        p.box(f"mane{n}", (-.5, -.5, 4 + n % 2 * 2), (1, 1, 4), fire[(n + 1) % 3])
    for n in range(6):
        w = (3, 5, 5, 4, 3, 1)[n]
        p.part(f"tail{n}", (0, -2, 5.6) if n == 0 else (0, 0, 4), (.35 if n == 0 else -.1, 0, 0), "body" if n == 0 else f"tail{n - 1}", ("wave", n * .7, 1.3))
        p.box(f"tail{n}", (-w / 2, -w / 2, 0), (w, w, 5), fire[(5 - n) // 2])
        for t in range(2):
            p.box(f"tail{n}", ((-1 if t else 1) * (w / 2 + .6) - .5, -w / 2 + n % 3, 1), (1, 1, 5), fire[(n + t) % 3])


@pal
def constellor(p):
    p.hover = 4
    # Only dots and the lines between them
    star, line, night = M(*STAR).glow(), M("7098e8", "c0d8ff", "5078c8").glow(), M("141c3c", "243060", "0a0e20").spots("ffffff", .05)

    def dot(part, x, y, z, r=3):
        p.box(part, (x - r / 2, y - r / 2, z - r / 2), (r, r, r), star)
        p.box(part, (x - r / 2 - 1, y - .5, z - .5), (r + 2, 1, 1), star)
        p.box(part, (x - .5, y - r / 2 - 1, z - .5), (1, r + 2, 1), star)

    p.part("body", (0, 10, 0), (.05, 0, 0), None, ("sway", 0, .4))
    p.box("body", (-3, -7, -.5), (6, 9, 1), night)
    p.box("body", (-3.5, -7.4, -1), (7, 1, 1), line)
    p.box("body", (-2.5, 1.6, -1), (5, 1, 1), line)
    p.box("body", (-.5, -7, -1.2), (1, 9, 1), line)
    dot("body", 0, -3, -1.4, 2)
    p.part("head", (0, -8, 0), (0, 0, 0), "body", ("look", 0, .8))
    p.box("head", (-2.5, -7, -2), (5, 6, 4), night)
    for y in (-7.4, -1.6):
        p.box("head", (-3, y, -2.4), (6, 1, 1), line)
    dot("head", 0, -4.6, -2.4, 2)
    for s, side in sides():
        p.box("head", (s * 2.8 - .5, -7, -2.4), (1, 6, 1), line)
        p.part("plume_" + side, (s * 1.6, -7, 1), (-.8, 0, s * .4), "head", ("nod", s, 1.2))
        p.box("plume_" + side, (-.5, -4, -.5), (1, 4, 1), line)
        dot("plume_" + side, 0, -4.6, 0, 1)
        dot("body", s * 3.6, -7, 0, 2)
        p.part("leg_" + side, (s * 2.4, 12.4, 0), (0, 0, -s * .1), None, ("leg", 0 if s < 0 else PI, .7))
        p.box("leg_" + side, (-.5, 0, -.5), (1, 5, 1), line)
        dot("leg_" + side, 0, 0, 0, 2)
        p.part("shin_" + side, (0, 5, 0), (.25, 0, 0), "leg_" + side)
        dot("shin_" + side, 0, 0, 0, 1)
        p.box("shin_" + side, (-.5, 0, -.5), (1, 6, 1), line)
        p.box("shin_" + side, (-1, 5.6, -2), (2, 1, 3), star)
    # One arm holds the bow, the other one draws it
    p.part("arm_l", (3.8, -6.6, 0), (-1.5, .25, 0), "body", ("arm", 0, .15))
    p.box("arm_l", (-.5, 0, -.5), (1, 9, 1), line)
    dot("arm_l", 0, 4.6, 0, 1)
    p.part("bow", (0, 9, 0), (1.5, 0, 0), "arm_l", ("nod", 0, .3))
    dot("bow", 0, 0, 0, 2)
    for s, side in sides():
        p.part("limb0" + side, (0, 0, 0), (s * .35, 0, 0), "bow")
        p.box("limb0" + side, (-1, 0 if s > 0 else -8, -.5), (2, 8, 1), star)
        p.part("limb1" + side, (0, s * 7.6, 0), (s * .55, 0, 0), "limb0" + side)
        p.box("limb1" + side, (-.5, 0 if s > 0 else -5, -.5), (1, 5, 1), line)
        dot("limb1" + side, 0, s * 5, 0, 1)
        p.part("cord" + side, (0, 0, 9), (s * -.3, 0, 0), "bow")
        p.box("cord" + side, (-.5, 0 if s > 0 else -13, -.5), (1, 13, 1), M("d0e0ff", "ffffff").glow())
    p.box("bow", (-.5, -.5, -5), (1, 1, 14), M("ffe08c", "ffffff").glow())
    dot("bow", 0, 0, -5.4, 2)
    p.part("arm_r", (-3.8, -6.6, 0), (-1.2, -.5, 0), "body", ("arm", PI, .15))
    p.box("arm_r", (-.5, 0, -.5), (1, 5, 1), line)
    p.part("fore_r", (0, 5, 0), (-.5, 0, -1.6), "arm_r")
    dot("fore_r", 0, 0, 0, 1)
    p.box("fore_r", (-.5, 0, -.5), (1, 6, 1), line)
    # A cloak of night with a figure on it
    for n in range(3):
        p.part(f"cloak{n}", (0, -6.6, .8) if n == 0 else (0, 5.4, 0), (.3 if n == 0 else .1, 0, 0), "body" if n == 0 else f"cloak{n - 1}", ("wave", n, .8))
        p.box(f"cloak{n}", (-4 - n, 0, 0), (8 + n * 2, 6, 1), night)
        dot(f"cloak{n}", (n - 1) * 2.4, 3, 1, 1)
    p.box("cloak1", (-2, 2, .4), (5, 1, 1), line)


@pal
def meteorgolem(p):
    iron, dark = M("58525c", "847c88", "38323c").spots("2c262e", .16, 2), M("38323c", "544c58")
    hot, core = M("ff8038", "ffe080", "d04820").glow(), M(*STAR).glow()
    p.part("body", (0, 8, 0), (.2, 0, 0), None, ("nod", 0, .3))
    p.box("body", (-8, -9, -6), (16, 12, 12), iron)
    p.box("body", (-6, 2, -4.6), (12, 5, 9), dark)
    p.box("body", (-7, -11, -4), (13, 3, 9), iron)
    # Its chest broke open when it landed
    p.box("body", (-3, -6, -6.6), (6, 6, 1), dark)
    p.box("body", (-2, -5, -7), (4, 4, 1), core)
    for x, y, w, h in ((-7, -7, 4, 1), (-4, -7, 1, 4), (3, 0, 1, 3), (3, 2, 4, 1), (2, -8, 4, 1), (-6, 0, 3, 1)):
        p.box("body", (x, y, -6.5), (w, h, 1), hot)
    for x, z, w in ((-4, 1, 4), (3, -1, 3), (0, 4, 2)):
        p.box("body", (x - w / 2, -11.6, z - w / 2), (w, 1, w), dark)
        p.box("body", (x - .5, -11.8, z - .5), (1, 1, 1), hot)
    p.part("head", (0, -8, -5.4), (-.2, 0, .1), "body", ("look", 0, .5))
    p.box("head", (-4.5, -5, -5), (9, 8, 6), iron)
    p.box("head", (-3, -6.6, -4), (6, 2, 5), iron)
    # Craters for eyes, one of them is bigger
    p.box("head", (-4, -3.4, -5.6), (4, 4, 1), dark)
    p.box("head", (-3, -2.4, -5.9), (2, 2, 1), hot)
    p.box("head", (1, -3, -5.6), (3, 3, 1), dark)
    p.box("head", (2, -2, -5.9), (1, 1, 1), hot)
    p.box("head", (-3, 1.4, -5.4), (6, 1, 1), hot)
    for s, side in sides():
        p.part("arm_" + side, (s * 10, -6, -1), (-.4, 0, -s * .14), "body", ("arm", PI if s < 0 else 0, .5))
        p.box("arm_" + side, (-3, -3, -3), (6, 8, 6), iron)
        p.box("arm_" + side, (-2, 5, -2), (4, 4, 4), hot)
        # The left fist is the meteor itself
        big = 4 if s > 0 else 0
        w = 7 + big
        p.part("fist_" + side, (0, 8, 0), (-.1, .2, 0), "arm_" + side)
        p.box("fist_" + side, (-w / 2, 0, -w / 2), (w, 6 + big // 2, w), dark if big else iron)
        p.box("fist_" + side, (-w / 2 + 1, -1, -w / 2 + 1), (w - 2, 8 + big // 2, w - 2), dark if big else iron)
        for n in range(3 + big):
            a = n * 1.7
            p.box("fist_" + side, ((w / 2 - .6) * math.sin(a) - 1, 1 + n % 3 * 2, (w / 2 - .6) * math.cos(a) - 1), (2, 1, 2), hot)
        p.part("leg_" + side, (s * 4, 15, 0), (0, 0, 0), None, ("leg", 0 if s < 0 else PI, .5))
        p.box("leg_" + side, (-3, -1, -3), (6, 7, 6), dark)
        p.box("leg_" + side, (-3.5, 5.4, -4), (7, 4, 8), iron)
    # Splinters that fly with it
    for n in range(5):
        a = n * 2 * PI / 5
        p.part(f"chip{n}", (0, -4, 0), (.2, a, 0), "body", ("spin_y", n, .6))
        p.box(f"chip{n}", (-1, n % 3 * 3 - 5, 13), (2, 2 + n % 2, 2), iron if n % 2 else hot)


@pal
def nebulynx(p):
    fur = M("2c2058", "5c3c98", "180f34").spots("ffffff", .05)
    cloud = [M("c850b8", "ff98e0", "7c3090").spots("ffffff", .06).glow("ff98e0"), M("4868e0", "98b8ff", "2c3c98").spots("ffffff", .06).glow("98b8ff"), M("60d0d8", "c0ffff").glow("c0ffff")]
    eye = M("a0fff0", "ffffff").glow()
    p.part("body", (0, 14, 0), (.05, 0, 0), None, ("nod", 0, .4))
    p.box("body", (-3.5, -4, -8), (7, 7, 15), fur)
    p.box("body", (-4, -4.6, -8.6), (8, 7, 6), fur)
    # The galaxy drifts right through its fur
    p.part("galaxy", (0, -1, -1), (.3, 0, .2), "body", ("sway", 0, .8))
    for n in range(10):
        a, r = n * 1.05, 1.4 + n * .42
        p.box("galaxy", (4.1 * (1 if n % 2 else -1) - .5, r * math.sin(a) * .7 - 1, r * math.cos(a) * 1.4 - 1), (1, 2 - (n > 6), 3), cloud[n % 3])
    for n in range(5):
        p.box("body", (-1.5 + math.sin(n * 1.4) * 1.6, -5, -6 + n * 2.6), (3, 1, 3), cloud[n % 3])
    for n, (z, f) in enumerate(((-5.4, 0), (5, PI))):
        for s, side in sides():
            p.part(f"leg{n}_{side}", (s * 2.6, 15, z), (0, 0, 0), None, ("leg", f + (0 if s < 0 else PI), 1))
            p.box(f"leg{n}_{side}", (-1.5, -1, -1.5), (3, 8, 3), fur)
            p.box(f"leg{n}_{side}", (-2, 7, -3), (4, 2, 5), fur)
            p.box(f"leg{n}_{side}", (-1.8, 4, -1.7), (1, 2, 3), cloud[(n + (s > 0)) % 3])
    p.part("head", (0, -3.6, -8), (.05, 0, 0), "body", ("look", 0, 1))
    p.box("head", (-3.5, -5, -5), (7, 7, 6), fur)
    p.box("head", (-2, -1.4, -6.6), (4, 3, 2), M("8c70c8", "c0a8f0"))
    p.box("head", (-.5, -1.6, -7), (1, 1, 1), M("ff98e0"))
    for s, side in sides():
        p.box("head", (s * 2 - 1, -3, -5.4), (2, 1, 1), eye)
        # A lynx has brushes on its ears, these are little stars
        p.part("ear_" + side, (s * 2.4, -4.6, -1.6), (0, 0, s * .22), "head", ("twitch", s, 1.2))
        p.box("ear_" + side, (-1.5, -4, -1), (3, 4, 2), fur)
        p.box("ear_" + side, (-.5, -8, -.5), (1, 4, 1), cloud[2])
        p.box("ear_" + side, (-1, -9.4, -1), (2, 2, 2), M(*STAR).glow())
        p.part("cheek_" + side, (s * 3.4, 0, -2.4), (.1, 0, -s * .35), "head", ("nod", s, .8))
        p.box("cheek_" + side, (-1, -2, -1), (2, 6, 4), cloud[1 if s > 0 else 0])
    for n in range(4):
        w = (3, 4, 5, 3)[n]
        p.part(f"tail{n}", (0, -2.6, 6.6) if n == 0 else (0, 0, 3.4), (.5 if n == 0 else .22, 0, 0), "body" if n == 0 else f"tail{n - 1}", ("wave", n * .8, 1.4))
        p.box(f"tail{n}", (-w / 2, -w / 2, 0), (w, w, 4), fur if n == 0 else cloud[n % 3])


@pal
def astraeon(p):
    p.hover = 9
    robe, inner = M("e8e4f4", "ffffff", "b4b0d0"), M("2c2c60", "5050a0", "181838").spots("ffffff", .08)
    gold, star = M("e8bc58", "fff0b0", "b08430"), M(*STAR).glow()
    p.part("body", (0, 4, 0), (.04, 0, 0), None, ("sway", 0, .35))
    p.box("body", (-4, -8, -2.5), (8, 9, 5), robe)
    p.box("body", (-2, -8.4, -3), (4, 10, 1), inner)
    p.box("body", (-4.5, 0, -3), (9, 2, 6), gold)
    p.box("body", (-1, -6, -3.4), (2, 2, 1), star)
    p.part("head", (0, -9, 0), (0, 0, 0), "body", ("look", 0, .5))
    # No face, only the sky
    p.box("head", (-3, -7, -3), (6, 7, 6), inner)
    p.box("head", (-3.6, -7.8, -2.6), (7, 3, 6), robe)
    for s, side in sides():
        p.box("head", (s * 3.2 - 1, -6, -2.6), (2, 8, 6), robe)
    p.box("head", (-.5, -4, -3.3), (1, 1, 1), star)
    # The halo is a solar system
    p.part("halo", (0, -10, 4), (.12, 0, 0), "body", ("nod", 0, .2))
    p.box("halo", (-2.5, -2.5, -1), (5, 5, 3), star)
    p.box("halo", (-1.5, -3.5, -.6), (3, 7, 2), star)
    p.box("halo", (-3.5, -1.5, -.6), (7, 3, 2), star)
    planets = [M("d89060", "ffc898"), M("60a8e8", "b8e0ff"), M("e86858", "ffa898"), M("e0c880", "fff0c0")]
    for n, r in enumerate((7, 11, 15)):
        p.part(f"ring{n}", (0, 0, 0), (0, 0, n * 1.3), "halo", ("spin", n, .9 - n * .35))
        count = 8 + n * 2
        for m in range(count):
            a = m * 2 * PI / count
            p.part(f"ring{n}_{m}", (0, 0, 0), (0, 0, a), f"ring{n}")
            long1 = math.ceil(2 * r * math.tan(PI / count))
            p.box(f"ring{n}_{m}", (-long1 / 2, -r - .5, -.5), (long1, 1, 1), gold)
        for m in range(1 + (n > 0)):
            a = m * 2.6 + n
            size = (3, 4, 5)[n] - m
            p.part(f"planet{n}_{m}", (r * math.sin(a), -r * math.cos(a), 0), (.3, .3, 0), f"ring{n}")
            p.box(f"planet{n}_{m}", (-size / 2, -size / 2, -size / 2), (size, size, size), planets[(n + m) % 4])
            if n == 2 and m == 0:
                p.box(f"planet{n}_{m}", (-5, -.5, -5), (10, 1, 10), gold)
    for s, side in sides():
        p.part("arm_" + side, (s * 5, -6.6, 0), (-.6, 0, -s * .75), "body", ("arm", PI if s < 0 else 0, .3))
        p.box("arm_" + side, (-1.5, -1, -1.5), (3, 8, 3), robe)
        p.part("fore_" + side, (0, 6.4, 0), (-.9, 0, s * .4), "arm_" + side)
        p.box("fore_" + side, (-2, 0, -2), (4, 7, 4), robe)
        p.box("fore_" + side, (-2.5, 6, -2.5), (5, 1, 5), gold)
        p.box("fore_" + side, (-1, 7, -1), (2, 3, 2), inner)
        # Six wings, the smallest at the bottom
        for n in range(3):
            p.part(f"wing{n}_{side}", (s * 3, -6 + n * 3, 2.4), (0, s * -.3, s * (-.95 + n * .5)), "body", ("flap", n * .7 + (0 if s < 0 else PI), .5))
            long1 = 15 - n * 3
            p.box(f"wing{n}_{side}", (-long1 if s < 0 else 0, -1, -.5), (long1, 2, 1), gold)
            for m in range(4):
                w = long1 // 4
                x = m * w
                p.box(f"wing{n}_{side}", (-x - w if s < 0 else x, 1, -.4), (w, 7 - n - abs(m - 1), 1), inner if m % 2 else robe)
    for n in range(8):
        a = n * PI / 4
        x, z = 3 * math.sin(a), 2 * math.cos(a)
        p.part(f"skirt{n}", (x, 1.4, z), (math.cos(a) * .16, 0, -math.sin(a) * .16), "body", ("nod", n * .8, .7))
        p.box(f"skirt{n}", (-2, 0, -1), (4, 9, 2), robe if n % 2 == 0 else inner)
        p.part(f"skirt{n}b", (0, 8.4, 0), (-math.cos(a) * .1, 0, math.sin(a) * .1), f"skirt{n}", ("nod", n * .8 + 1, 1.1))
        p.box(f"skirt{n}b", (-1.5, 0, -.5), (3, 6 + n % 3, 1), inner if n % 2 == 0 else robe)
        if n % 2:
            p.box(f"skirt{n}b", (-.5, 7 + n % 3, -.4), (1, 1, 1), star)
