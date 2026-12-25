"""Horolith, the Stopped Hour: a clock without a house, with a sky of stars behind its hands. It repeats what it has done.

About 5 pixels are one block in the game. Parts called rage_... appear at half health. Parts called count<n> light up with every attack
that it will repeat: BossModel.java shows as many of them as the form of the boss says.
"""
import math

from beast_anims import plus, shake
from beast_models import SIDES
from boss_models import stand
from pal_kit import Mat as M, Pal
from story_kit import STARS, add, common

PI = math.pi
FACE = 15
RIM = 18.5
ORBIT = 31
HOOP = 39


def horolith():
    p = Pal("horolith")
    copper = M("a8602e", "c67a40", "7c4420").spots("b86e38", 0.2, 2).spots("8c5026", 0.14, 2)
    rust = M("8a4a24", "a65e32", "633418").spots("9c5a2c", 0.2, 2).spots("74401e", 0.12, 1)
    gold = M("c8982e", "e8bc50", "946c1c").spots("d8a840", 0.2, 1)
    teal = M("2e7a72", "42988e", "1e5852").spots("3a8a80", 0.25, 2).spots("266860", 0.15, 1)
    silver = M("a8acb8", "ccd0da", "7c808e").spots("b8bcc8", 0.2, 2)
    dark = M("2a2028", "3c3038", "1a1418")
    lamp = M("e8f8ff", "ffffff", "b8e0f8").glow()
    # The sky in which it was made.
    sky = M("0c0d24", "14163a", "070818").spots("1a1f52", 0.25, 2).spots("3c5cc8", 0.07, 1).spots(STARS[0], 0.075, 1).spots(STARS[1], 0.06, 1).glow(*STARS, "3c5cc8")

    p.part("body", (0, 24, 0), (0, 0, 0), None, ("nod", 0, 0.1))
    p.part("head", (0, -46, 0), (0, 0, 0), "body", ("nod", 1, 0.25))
    p.part("dial", (0, 0, 0), (0, 0, 0), "head")
    for i in range(-3, 3):
        middle = i * 5 + 2.5
        wide = 2 * round(math.sqrt(FACE * FACE - middle * middle)) + 1
        p.box("dial", (-wide / 2, i * 5, -2.5), (wide, 5, 6), sky)
    p.part("rim", (0, 0, 0), (0, 0, 0), "head")
    for i in range(20):
        a = i * PI / 10
        b = p.part(f"tooth{i}", (math.sin(a) * RIM, -math.cos(a) * RIM, 0), (0, 0, a), "rim")
        p.box(b, (-3.5, -3.5, -4.5), (7, 7, 10), copper if i % 2 else rust)
        if i % 2 == 0:
            p.box(b, (-2, -7, -2.5), (4, 4, 6), rust)
    for i in range(12):
        a = i * PI / 6
        far = 13.2
        b = p.part(f"hour{i}", (math.sin(a) * far, -math.cos(a) * far, -4.5), (0, 0, a if i % 3 else 0), "head", ("pulse", i, 0.5) if i % 3 == 0 else None)
        if i % 3 == 0:
            p.box(b, (-2, -2, -1.5), (4, 4, 3), lamp)
        else:
            p.box(b, (-1, -1.5, -0.5), (2, 3, 2), silver)
    # Stopped at eight minutes past ten.
    p.part("hourhand", (0, 0, -4.4), (0, 0, -0.98), "head")
    p.box("hourhand", (-1.5, -9, -0.5), (3, 11, 1), silver)
    p.box("hourhand", (-2.5, -11, -0.6), (5, 4, 1), silver)
    p.part("minute", (0, 0, -5.8), (0, 0, 0.72), "head")
    p.box("minute", (-1, -12, -0.5), (2, 15, 1), silver)
    p.box("minute", (-2, -14, -0.6), (4, 4, 1), silver)
    p.box(p.part("hub", (0, 0, -6.6), (0, 0, PI / 4), "head", ("pulse", 0, 0.6)), (-2.5, -2.5, -1), (5, 5, 2), gold)
    p.box("hub", (-1, -1, -1.6), (2, 2, 1), lamp)
    # Works behind the dial.
    for n, (x, y, r) in enumerate(((-6, -5, 7), (7, 3, 6), (-3, 8, 5))):
        g = p.part(f"wheel{n}", (x, y, 6 + n), (0, 0, 0), "head", ("spin", 0, (0.5, -0.6, 0.7)[n]))
        for k in range(3):
            c = p.part(f"wheel{n}bar{k}", (0, 0, 0), (0, 0, k * PI / 3), g)
            p.box(c, (-r, -1.5, -1), (2 * r, 3, 2), gold if k else copper)
    # A roof with three lamps: the attacks that will come again.
    p.part("crown", (0, -25, 0), (0, 0, 0), "head")
    p.box("crown", (-6, -4, -5), (12, 5, 10), teal)
    p.box("crown", (-4, -7, -3.5), (8, 3, 7), gold)
    p.box("crown", (-9.5, -2, -2), (19, 2, 4), gold)
    p.box(p.part("spire", (0, -11, 0), (0, PI / 4, 0), "crown", ("pulse", 0, 0.4)), (-2, -3, -2), (4, 6, 4), gold)
    for n, x in enumerate((-8, 0, 8)):
        c = p.part(f"count{n}", (x, -4.5 if n != 1 else -1.5, -5.6 if n == 1 else 0), (0, 0, PI / 4), "crown", ("pulse", n, 1))
        p.box(c, (-2, -2, -2), (4, 4, 4), lamp)
    # Two broken hoops around it.
    p.part("orbit", (0, -3, 0), (0.12, 0, 0.1), "head", ("nod", 2, 0.4))
    for i in range(20):
        a = i * PI / 10
        b = p.part(f"arc{i}", (math.sin(a) * ORBIT, 0, -math.cos(a) * ORBIT), (0, -a, 0), "orbit")
        p.box(b, (-5, -1.5, -1.5), (10, 4, 3), copper if i % 3 else rust)
        if i % 5 == 0:
            p.box(b, (-1.5, -3, -2.5), (3, 7, 5), lamp)
    p.part("hoop", (0, -2, 0), (0, 0.75, 0.2), "head", ("nod", 3, 0.3))
    for i in range(24):
        # A piece is missing.
        if i in (13, 14, 15):
            continue
        a = i * PI / 12
        b = p.part(f"band{i}", (math.sin(a) * HOOP, -math.cos(a) * HOOP, 0), (0, 0, a), "hoop")
        p.box(b, (-5.5, -1, -1.5), (11, 2, 3), gold)
        if i % 6 == 2:
            p.box(b, (-1.5, -3, -2.5), (3, 6, 5), copper)
    p.part("pendulum", (0, 0, 1), (0, 0, 0), "head")
    p.box("pendulum", (-1.5, 18, -1), (3, 15, 2), silver)
    p.part("bob", (0, 35, 0), (0, 0, 0), "pendulum")
    p.box("bob", (-6, -3.5, -2.5), (12, 7, 5), gold)
    p.box("bob", (-4, -5.5, -2), (8, 11, 4), gold)
    p.box("bob", (-2, -2, -3), (4, 4, 6), sky)
    for side, s in SIDES:
        a = p.part("arm_" + side, (s * 25, 4, -3), (-0.1, 0, -s * 0.5), "head", ("dangle", s, 0.25))
        p.box(a, (-3.5, -3.5, -3.5), (7, 7, 7), gold)
        t = p.part(f"plate_{side}", (s * 1.5, -8, 0), (0.1, s * 0.3, s * 0.75), a)
        p.box(t, (-5.5, -5, -2), (11, 10, 4), teal)
        p.box(a, (-2, 3, -2), (4, 14, 4), copper)
        f = p.part(f"arm_{side}_fore", (0, 17, 0), (-0.25, 0, s * 0.42), a)
        p.box(f, (-3, -2.5, -3), (6, 5, 6), gold)
        p.box(f, (-2, 2, -1.5), (4, 13, 3), silver)
        # Its arms are the hands of a far larger clock.
        h = p.part(f"arm_{side}_foot", (0, 15, 0), (0.15, 0, 0), f)
        p.box(h, (-3.5, -1, -1), (7, 5, 2), silver)
        p.box(h, (-2.5, 4, -1), (5, 5, 2), silver)
        p.box(h, (-1.5, 9, -1), (3, 5, 2), silver)
    # Wheels that have fallen out float above the ground.
    for n, (x, z, r) in enumerate(((-13, -6, 5), (12, -8, 4), (3, 12, 5))):
        # Lies flat, and turns inside of that.
        flat = p.part(f"cog{n}", (x, -5 - n, z), (PI / 2 + 0.1, 0, 0), "body")
        g = p.part(f"cog{n}turn", (0, 0, 0), (0, 0, 0), flat, ("spin", 0, 0.4 - 0.35 * n))
        for k in range(3):
            c = p.part(f"cog{n}bar{k}", (0, 0, 0), (0, 0, k * PI / 3), g)
            p.box(c, (-r, -1.5, -1), (2 * r, 3, 2), rust if k else copper)
        p.box(g, (-1.5, -1.5, -1.5), (3, 3, 3), dark)

    # Time runs again: a third hand of light, and the sky breaks through its rim.
    r = p.part("rage_second", (0, 0, -7.6), (0, 0, 2.6), "head", ("spin", 0, 2.5))
    p.box(r, (-0.5, -14, -0.4), (1, 19, 1), M("ffd070", "fff0c0", "ffb030").glow())
    for i in (3, 8, 12, 17):
        p.box(p.part(f"rage_sky{i}", (0, 0, 0), (0, 0, 0), f"tooth{i}"), (-4, -4, -5), (8, 5, 11), sky)
    for side, s in SIDES:
        p.box(p.part(f"rage_arm_{side}", (0, 0, 0), (0, 0, 0), f"arm_{side}"), (-2.5, 6, -2.5), (5, 7, 5), sky)
    stand(p)
    p.paint()
    return p


# ---- animations ----
B = "horolith"
HANDS = lambda h, m: {"hourhand": f"0 0 {h:g}", "minute": f"0 0 {m:g}"}
RISE = lambda y, z=0.0: {"pos:head": f"0 {-y:g} {-z:g}"}
TILT = lambda x, y=0.0, z=0.0: {"head": f"{x:g} {y:g} {z:g}"}
SPIN = lambda a: {"rim": f"0 0 {a:g}"}
HOOPS = lambda a, b=0.0: {"orbit": f"0 {a:g} 0", "hoop": f"0 {-a * 0.7:g} {b:g}"}
SWING = lambda x, z=0.0: {"pendulum": f"{x:g} 0 {z:g}"}
ARMS = lambda x, z=0.0, fore=0.0: {"arm_*": f"{x:g} 0 {z:g}", "arm_*_fore": f"{fore:g} 0 0"}
HOLD = plus(RISE(-2), TILT(0.12), ARMS(-0.2, 0.15, -0.3), HANDS(-0.3, 0.4))
SHOUT = plus(RISE(7), TILT(-0.2), ARMS(-0.5, 1.2, -0.2), HANDS(0.98, 5.56), HOOPS(0.6), {"scale:orbit": "1.15 1 1.15", "scale:hoop": "1.1 1.1 1.1"})
# Lies down on its arms, the dial close to the ground.
SLUMP = plus(RISE(-20, 9), TILT(0.75), ARMS(-1.5, 0.35, 0.5), HANDS(-1.6, 2.2), HOOPS(0.2, 0.3), SWING(1.0))
HURT = plus(RISE(1), TILT(-0.15, 0.2, 0.12), ARMS(-0.2, 0.4), HANDS(0.5, -0.8))
FALLEN = plus(RISE(-28, 2), TILT(1.35, 0, 0.15), HANDS(-1.8, 2.4), {"arm_r": "-1.3 0 1.2", "arm_l": "-1.0 0 .8", "arm_*_fore": ".3 0 0", "orbit": "-.3 .3 .2", "hoop": ".7 0 .5", "pendulum": ".2 0 0", "scale:hoop": ".75 .75 .75"})
# The hoops lie on each other, the arms hang straight down.
CURLED = plus(RISE(-5), TILT(0.2), ARMS(0.1, -0.3, 0.2), {"orbit": "-.12 0 -.1", "hoop": "0 -.75 -.2", "scale:orbit": ".85 1 .85", "scale:hoop": ".72 .72 .72"})
common(B, HOLD, SHOUT, SLUMP, HURT, FALLEN, CURLED, parts=("head", "orbit"), ground=None, sink=22)

# An arm goes round like a hand of a clock, close above the ground.
WIND = plus(RISE(-3), TILT(0.1, 0.75), {"arm_r": "-1.2 .2 1.0", "arm_r_fore": "0 0 -.3", "arm_l": ".3 0 .2"}, HANDS(0, -0.6))
PASS = plus(RISE(-4), TILT(0.2, -0.85), {"arm_r": "-1.05 -.7 .1", "arm_r_fore": "-.1 0 0", "arm_l": ".5 0 .5"}, HANDS(0, 1.2))
add(B, "sweep", 60, ("0", {}), ("16", WIND), ("23", plus(WIND, TILT(0, 0.1))), ("32~", PASS), ("41", PASS), ("60", {}), glow="0 1 | 23 2 | 32 3 | 60 1", ground=None)
# The weight swings back and comes down in front of it.
BACK = plus(RISE(4), TILT(0.25), SWING(1.15), ARMS(-0.3, 0.6))
TOLL = plus(RISE(-5, 6), TILT(-0.25), SWING(-0.75), ARMS(0.2, 0.7), HOOPS(0.5))
add(B, "toll", 66, ("0", {}), ("16", BACK), ("24", plus(BACK, SWING(0.12))), ("30!", TOLL), ("42", TOLL), ("66", {}), glow="0 1 | 24 2.5 | 30 5 | 42 1.5 | 66 1", ground=None)
# Its hands go round, and so do their shadows on the ground.
ROUND = plus(RISE(6), TILT(0.35), ARMS(-0.3, 1.3, -0.2))
add(B, "hands", 108, ("0", {}), ("14", ROUND), ("30", plus(ROUND, HANDS(0.3, 0.8), HOOPS(0.3))), ("94", plus(ROUND, HANDS(6.0, 12.0), HOOPS(3.0), SPIN(1.5))), ("108", plus(HANDS(6.283, 12.566), HOOPS(0), SPIN(0))), glow="0 1 | 14 2 | 34 4 | 90 4 | 108 1", ground=None)
# Wheels fly out of its works.
DRAW = plus(RISE(1), TILT(0.1), ARMS(0.5, 0.5, -0.6), SPIN(-0.6))
FLING = plus(RISE(4), TILT(-0.2), ARMS(-1.7, 0.5, 0.2), SPIN(0.9))
add(B, "cogs", 84, ("0", {}), ("14", DRAW), ("22!", FLING), ("32", DRAW), ("40!", FLING), ("50", DRAW), ("58!", FLING), ("66", FLING), ("84", {}), glow="0 1 | 22 4 | 32 2 | 40 4 | 50 2 | 58 5 | 84 1", ground=None)
# Strikes three times, and every sound is a wave.
WAIT = plus(RISE(4), TILT(-0.1), ARMS(-0.6, 0.9, -0.4), {"scale:orbit": ".9 1 .9"})
RING = plus(RISE(-4), TILT(0.12), ARMS(-0.2, 0.4), {"scale:orbit": "1.25 1 1.25", "scale:hoop": "1.08 1.08 1.08"})
add(B, "chime", 96, ("0", {}), ("16", plus(WAIT, SWING(0, 0.8))), ("26!", plus(RING, SWING(0, -0.6))), ("38", plus(WAIT, SWING(0, -0.9))), ("46!", plus(RING, SWING(0, 0.6))), ("58", plus(WAIT, SWING(0, 0.9))), ("66!", plus(RING, SWING(0, -0.6))), ("76", RING), ("96", {}),
    glow="0 1 | 26 5 | 38 2 | 46 5 | 58 2 | 66 6 | 96 1", ground=None)
# A few seconds are missing: it is gone here, and comes down there.
GONE = plus(RISE(2), HOOPS(3.0), HANDS(-3, -6), {"scale:head": ".06 .06 .06", "scale:cog0": ".06 .06 .06", "scale:cog1": ".06 .06 .06", "scale:cog2": ".06 .06 .06"})
LAND = plus(RISE(-4), TILT(0.15), ARMS(-0.3, 0.9), HOOPS(6.283), HANDS(-6.283, -12.566), {"scale:head": "1.06 .96 1.06"})
add(B, "skip", 70, ("0", {}), ("14", plus(RISE(3), HOOPS(0.6), ARMS(-0.4, -0.2), HANDS(-0.6, -1.2))), ("26", GONE), ("33", GONE), ("38!", LAND), ("48", LAND), ("70", plus(HOOPS(6.283), HANDS(-6.283, -12.566))), glow="0 1 | 14 3 | 26 8 | 33 8 | 38 5 | 48 2 | 70 1", ground=None)
# Turns its hands back: what has been comes again.
TURN = plus(RISE(5), TILT(-0.12), ARMS(-1.9, 0.7, -0.3))
add(B, "rewind", 64, ("0", {}), ("12", plus(TURN, HANDS(0, 0))), ("40", plus(TURN, HANDS(-6.0, -24.0), HOOPS(-3.0), SPIN(-2.0))), ("46!", plus(RING, HANDS(-6.283, -25.133), HOOPS(-3.4), SPIN(-2.2))), ("64", plus(HANDS(-6.283, -25.133), HOOPS(0), SPIN(0))), glow="0 1 | 12 3 | 24 1 | 32 4 | 38 1 | 46 6 | 64 1", ground=None)
# Twelve strikes. With each of them the hand goes on by an hour, then everything stops.
HIGH = plus(RISE(9), TILT(0.15), ARMS(-0.8, 1.3, -0.3), {"scale:orbit": "1.2 1 1.2", "scale:hoop": "1.12 1.12 1.12"})
STRIKES = [(f"{20 + 14 * n}!", plus(HIGH, HANDS(0.98 + n * 0.5236 / 12, n * 0.5236), HOOPS(0.35 * n), SWING(0, 0.5 * (-1) ** n), RISE((-1) ** n))) for n in range(12)]
END = plus(RISE(-12), SWING(-0.75), TILT(0.1), ARMS(-0.9, 0.8, 0.3), HANDS(0.98, 5.56), HOOPS(4.2))
add(B, "twelve", 236, ("0", {}), *STRIKES, ("198", plus(HIGH, RISE(3), HANDS(0.98, 5.76), HOOPS(3.9))), ("210!", END), ("222", END), ("236", plus(HANDS(0, 6.283), HOOPS(6.283))),
    glow="0 1 | 20 5 | 26 2 | 34 5 | 40 2 | 48 5 | 54 2 | 62 5 | 68 2 | 76 5 | 82 2 | 90 5 | 96 2 | 104 5 | 110 2 | 118 5 | 124 2 | 132 5 | 138 2 | 146 5 | 152 2 | 160 5 | 166 2 | 174 5 | 198 3 | 210 8 | 236 1", ground=None)
_still = plus(RISE(5), TILT(-0.08), ARMS(-1.5, 0.9, -0.2), HANDS(0.98, 5.56))
add(B, "frozen", 150, ("0", {}), ("14", plus(RISE(3), HANDS(0.4, 2.8))), ("20!", _still), ("60", _still), ("98", _still), ("104!", plus(RING, HANDS(1.6, 9.6), HOOPS(1.4))), ("124", plus(RING, HANDS(3.1, 12.0), HOOPS(3.0))), ("150", plus(HANDS(6.283, 12.566), HOOPS(6.283))), glow="0 1 | 20 7 | 26 .5 | 98 .5 | 104 7 | 150 1", ground=None)
_stand = plus(RISE(8), TILT(0.1), ARMS(-0.6, 1.2, -0.2))
add(B, "longhand", 236, ("0", {}), ("20!", plus(RING, ARMS(-0.4, 1.2))), ("50", plus(_stand, HANDS(0, 0), HOOPS(0))), ("220", plus(_stand, HANDS(-0.52, -6.283), HOOPS(-6.283))), ("236", plus(HANDS(0, -6.283), HOOPS(-6.283))), glow="0 1 | 20 6 | 50 3 | 220 3 | 236 1", ground=None)
