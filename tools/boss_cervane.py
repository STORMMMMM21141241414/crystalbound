"""Cervane, the Crownless Stag: as high as a house, with one antler of old wood, and one of light where the other broke off.

About 5 pixels are one block in the game. Parts called rage_... appear at half health.
"""
import math

from beast_anims import plus, shake
from beast_models import SIDES, limb
from boss_models import stand
from pal_kit import Mat as M, Pal
from story_kit import STARS, add, common, cracked, cracks

PI = math.pi


def antler(p, name, s, size, beam, tine, tip):
    """Three pieces that bend backwards and outwards, with tines that point up and to the front."""
    k = lambda v: max(1, round(v * size))
    anim = ("nod", s, 0.25)
    p.part(name + "0", (s * 3.5, -9, 1), (-0.35, 0, s * 0.62), "head", anim)
    p.box(name + "0", (-k(5) / 2, -k(22), -k(5) / 2), (k(5), k(22) + 1, k(5)), beam)
    p.part(name + "1", (0, -k(21), 0), (-0.25, 0, s * 0.3), name + "0")
    p.box(name + "1", (-k(4) / 2, -k(22), -k(4) / 2), (k(4), k(22) + 1, k(4)), beam)
    p.part(name + "2", (0, -k(21), 0), (0.45, 0, -s * 0.55), name + "1")
    p.box(name + "2", (-k(3) / 2, -k(17), -k(3) / 2), (k(3), k(17) + 1, k(3)), tine)
    # from which piece, how far along it, rotation, length
    rows = ((0, 5, (0.95, 0, -s * 0.1), 14), (0, 14, (0.45, 0, -s * 0.85), 19), (0, 20, (-0.5, 0, s * 0.75), 13), (1, 9, (0.35, 0, -s * 0.8), 21), (1, 14, (-0.2, 0, s * 0.8), 15),
            (1, 21, (0.1, 0, s * 0.55), 16), (2, 8, (0.3, 0, s * 0.8), 9), (2, 11, (0.1, 0, -s * 0.75), 10))
    for n, (piece, up, rot, long) in enumerate(rows):
        t = f"{name}_t{n}"
        p.part(t, (0, -k(up), 0), rot, f"{name}{piece}")
        wide = k(3)
        p.box(t, (-wide / 2, -k(long * 0.65), -wide / 2), (wide, k(long * 0.65), wide), tine)
        end = p.part(t + "b", (0, -k(long * 0.65) + 0.5, 0), (0.3, 0, -s * 0.35), t)
        thin = max(1, wide - 1)
        p.box(end, (-thin / 2, -k(long * 0.5), -thin / 2), (thin, k(long * 0.5), thin), tip)


def cervane():
    p = Pal("cervane")
    coat = M("6b4a34", "82603f", "4a3122").spots("5c3e2b", 0.18, 2).spots("7a573c", 0.1, 2)
    dark = M("35261f", "45332a", "221813").spots("2a1d18", 0.15, 2)
    mane = M("57504a", "6a625a", "3c3733").stripes("4a443f", 1, 5).spots("6a625a", 0.08, 2)
    tan = M("a5835a", "bf9c70", "7e6243").spots("b28f64", 0.15, 2)
    hoof = M("1c1618", "2a2224", "110d0f")
    wood = M("7a6a58", "94836e", "574a3d").stripes("66584a", 1, 5).spots("8a7a66", 0.08, 2)
    pale = M("a3937c", "bdae96", "7a6c5a").stripes("8f806b", 1, 5)
    ghost = M("8fdcff", "d8f6ff", "5cb8f0").spots("c4f0ff", 0.25, 2).glow()
    light = M("d4f6ff", "ffffff", "9ee4ff").glow()
    eye = M(STARS[0], STARS[1], STARS[2]).glow()
    star, night = cracked(coat, 0.032), cracked(dark, 0.03)

    p.part("body", (0, -20, 0), (0, 0, 0), None, ("nod", 0, 0.2))
    p.part("chest", (0, 0, -9), (0, 0, 0), "body")
    p.box("chest", (-11, -13, -11), (22, 25, 20), star)
    p.box("chest", (-9, -15, -9), (18, 2, 16), dark)
    p.part("rump", (0, 0, 9), (0, 0, 0), "body", ("nod", 1, 0.3))
    p.box("rump", (-10, -11, -8), (20, 21, 22), star)
    p.box("rump", (-7, 10, -14), (14, 2, 22), dark)
    p.part("tail", (0, -9, 13), (0.5, 0, 0), "rump", ("dangle", 0, 1))
    p.box("tail", (-3, 0, 0), (6, 10, 3), tan)
    # Long hair on the front of its neck and chest.
    p.part("mane", (0, -8, -10), (-0.18, 0, 0), "chest", ("nod", 2, 0.5))
    p.box("mane", (-9, -2, -7), (18, 21, 8), mane)
    p.box("mane", (-6, 19, -5), (12, 6, 5), mane)
    p.part("neck", (0, -8, -9), (0.45, 0, 0), "chest", ("nod", 1, 0.5))
    p.box("neck", (-7, -17, -7), (14, 20, 14), star)
    p.box("neck", (-6, -14, -9), (12, 16, 3), mane)
    p.part("neck2", (0, -16, 0), (-0.2, 0, 0), "neck", ("nod", 0, 0.4))
    p.box("neck2", (-6, -9, -6), (12, 11, 12), night)
    p.part("head", (0, -9, 0), (-0.2, 0, 0), "neck2", ("look", 0, 1))
    p.box("head", (-6, -11, -8), (12, 12, 14), star)
    p.box("head", (-4.5, -7, -17), (9, 8, 10), tan)
    p.box("head", (-3, -6.5, -18), (6, 4, 2), hoof)
    p.box("head", (-3.5, -8, -13), (7, 2, 6), coat)
    for side, s in SIDES:
        p.box("head", (s * 5.8 - 0.5, -8, -5), (1, 3, 3), eye)
        e = p.part("ear_" + side, (s * 5.5, -8, 3), (0.2, 0, s * 1.15), "head", ("twitch", s, 1.6))
        p.box(e, (-2, -9, -1), (4, 9, 2), coat)
    p.part("jaw", (0, 0, -7), (0.08, 0, 0), "head")
    p.box("jaw", (-3.5, 0, -8), (7, 3, 9), dark)
    p.box("jaw", (-2, 3, -6), (4, 4, 3), mane)
    antler(p, "antler_r", -1, 1, wood, wood, pale)
    # What is left of the other one, and what grows out of it.
    p.part("stump", (3.5, -9, 1), (-0.35, 0, 0.62), "head")
    p.box("stump", (-3, -7, -3), (6, 8, 6), wood)
    p.box("stump", (-2, -9, -1), (2, 2, 3), pale)
    antler(p, "ghost", 1, 0.74, ghost, ghost, light)

    for side, s in SIDES:
        phase = 0 if s < 0 else PI
        limb(p, "foreleg_" + side, (s * 7, 9, -12), ((0.05, 0, 0), (0, 0, 0), (-0.05, 0, 0)), ((8, 13, 10), (6, 14, 7), (7, 5, 9)), (star, dark, hoof), phase, "body", 0.55)
        limb(p, "hindleg_" + side, (s * 6.5, 7, 16), ((-0.25, 0, 0), (0.5, 0, 0), (-0.25, 0, 0)), ((8, 15, 12), (6, 15, 7), (7, 5, 9)), (star, dark, hoof), phase + PI, "body", 0.55)
    # At half health it is more night than stag.
    r = p.part("rage_chest", (0, 0, 0), (0, 0, 0), "chest")
    p.box(r, (-11.5, -8, -4), (23, 11, 9), cracks())
    p.box(r, (-5, -15.5, -8), (9, 3, 14), cracks())
    r = p.part("rage_rump", (0, 0, 0), (0, 0, 0), "rump")
    p.box(r, (-10.5, -7, -1), (21, 9, 10), cracks())
    p.box(p.part("rage_neck", (0, 0, 0), (0, 0, 0), "neck"), (-7.5, -11, -3), (15, 8, 8), cracks())
    for side, s in SIDES:
        p.box(p.part("rage_leg_" + side, (0, 0, 0), (0, 0, 0), "foreleg_" + side), (-4.5, 1, -3), (9, 7, 6), cracks())
    # Its own antler begins to glow, too.
    p.box(p.part("rage_antler", (0, 0, 0), (0, 0, 0), "antler_r0"), (-3, -15, -3), (6, 6, 6), cracks())
    stand(p)
    p.paint()
    return p


# ---- animations ----
B = "cervane"
NECK = lambda a, b=0.0, c=0.0: {"neck": f"{a:g} {b:g} 0", "neck2": f"{a * 0.6:g} {b * 0.7:g} 0", "head": f"{c:g} {b * 0.4:g} 0"}
FLARE = lambda k: {"scale:ghost0": f"{k:g} {k:g} {k:g}"}
# Both sides are written out, because some poses move only one of them.
FORE = lambda a, b=0.0, c=0.0: {f"foreleg_{side}{piece}": f"{v:g} 0 0" for side in "rl" for piece, v in (("", a), ("_shin", b), ("_foot", c))}
HIND = lambda a, b=0.0, c=0.0: {"hindleg_*": f"{a:g} 0 0", "hindleg_*_shin": f"{b:g} 0 0", "hindleg_*_foot": f"{c:g} 0 0"}
HOLD = plus(NECK(0.35, 0, 0.15), FLARE(0.9), {"ear_*": "0 0 .4"})
# The bellow of a stag: head far up, mouth open.
SHOUT = plus(NECK(-0.35, 0, -0.5), FLARE(1.2), {"body": "-.08 0 0", "jaw": ".6 0 0", "tail": ".6 0 0", "ear_*": "0 0 .5", "foreleg_r": "-.3 0 0", "foreleg_r_shin": ".35 0 0"})
# Its front legs give way, the head lies on the ground.
SLUMP = plus(NECK(0.72, 0.15, 0.1), FLARE(0.75), FORE(-1.35, 2.2, -0.6), HIND(-0.2, 0.3, -0.1), {"body": ".34 0 0", "jaw": ".2 0 0", "ear_*": "0 0 .6"})
HURT = plus(NECK(-0.3, 0.3, -0.2), {"body": "-.05 .08 .06", "jaw": ".4 0 0", "ear_*": "0 0 .5"})
FALLEN = plus(NECK(0.35, 0.25, 0.1), FLARE(0.05), {"body": "0 0 1.45", "foreleg_r": ".25 0 .1", "foreleg_l": "-.3 0 .15", "hindleg_*": "-.35 0 .1", "jaw": ".25 0 0"})
# Lies in the grass like any other stag.
CURLED = plus(NECK(0.5, 0.35, 0.25), FLARE(0.12), FORE(-1.45, 3.0, 0.05), HIND(-1.2, 2.45, 0.25), {"ear_*": "0 0 .5"})
common(B, HOLD, SHOUT, SLUMP, HURT, FALLEN, CURLED, parts=("head", "ghost0", "jaw"), ground="all")

# Swings the antlers from one side to the other, low above the ground.
WIND = plus(NECK(0.62, 0.75, -0.1), {"body": "0 .18 0", "foreleg_l": "-.3 0 0", "foreleg_l_shin": ".25 0 0", "ear_*": "0 0 .5"})
PASS = plus(NECK(0.72, -0.8, -0.15), {"body": ".04 -.2 0", "foreleg_r": "-.3 0 0", "foreleg_r_shin": ".25 0 0", "ear_*": "0 0 .5"})
add(B, "gore", 58, ("0", {}), ("14", WIND), ("22", plus(WIND, NECK(0.66, 0.85, -0.1))), ("33~", PASS), ("40", PASS), ("58", {}), glow="0 1 | 22 2 | 33 3 | 58 1", ground="feet")
REAR = plus(NECK(-0.1, 0, 0.25), FORE(-0.9, 1.5, 0.3), HIND(0.62, 0.25, -0.2), {"body": "-.72 0 0", "jaw": ".3 0 0"})
STAMP = plus(NECK(0.4, 0, -0.2), FORE(-0.12, 0.1), HIND(-0.15, 0.2), {"body": ".08 0 0", "jaw": ".2 0 0"})
add(B, "stomp", 66, ("0", {}), ("9", plus(NECK(0.3), FORE(-0.2, 0.3), {"body": ".06 0 0"})), ("22", REAR), ("28", plus(REAR, {"body": "-.76 0 0"})), ("34!", STAMP), ("44", STAMP), ("66", {}), glow="0 1 | 28 2 | 34 4 | 66 1", ground="feet")
GATHER = plus(NECK(0.3), HIND(-0.45, 0.7, -0.3), {"body": "-.06 0 0", "ear_*": "0 0 .6"})
KICK = plus(NECK(0.35, 0, 0.1), HIND(1.45, -0.45, 0.35), FORE(-0.35, 0.1), {"body": ".34 0 0", "tail": "1.2 0 0"})
add(B, "kick", 50, ("0", {}), ("12", GATHER), ("17", GATHER), ("23!", KICK), ("29", KICK), ("50", {}), glow="0 1 | 23 2 | 50 1", ground="feet")


def paw(at):
    """Scrapes the ground with one hoof."""
    low = plus(NECK(0.6, 0, 0.1), {"body": ".06 0 0", "ear_*": "0 0 .6"})
    return [(str(at), plus(low, {"foreleg_r": "-.75 0 0", "foreleg_r_shin": ".9 0 0"})), (f"{at + 6}!", plus(low, {"foreleg_r": ".45 0 0", "foreleg_r_shin": ".25 0 0"}))]


def gallop(start, end):
    """Two jumps in a second. Gathered below itself, then stretched."""
    low = plus(NECK(0.66, 0, 0.05), {"ear_*": "0 0 .7", "tail": ".9 0 0"})
    under = plus(low, FORE(0.55, 0.5, 0.3), HIND(-0.75, 0.45, -0.2), {"body": ".07 0 0"})
    wide = plus(low, FORE(-0.95, 0.15, 0), HIND(0.8, 0.1, 0.4), {"body": "-.06 0 0"})
    return [(str(t), wide if n % 2 else under) for n, t in enumerate(range(start, end + 1, 5))]


BRAKE = plus(NECK(0.05, 0, 0.1), FORE(-0.5, 0.1), HIND(-0.45, 0.6, -0.2), {"body": "-.1 0 0"})
add(B, "charge", 98, ("0", {}), *paw(10), *paw(22), ("34", plus(NECK(0.6, 0, 0.1), HIND(-0.4, 0.55, -0.2), {"body": ".04 0 0"})), *gallop(40, 65), ("72", BRAKE), ("98", {}), glow="0 1 | 34 3 | 65 3 | 98 1", ground="feet")
# The antler goes into the ground, and others come out of it.
LIFTED = plus(NECK(-0.2, 0.2, 0.1), {"body": "-.05 0 0", "foreleg_r": "-.4 0 0", "foreleg_r_shin": ".5 0 0"})
DUG = plus(NECK(0.95, 0, 0.55), FORE(-0.55, 0.65, -0.1), {"body": ".12 0 0"})
add(B, "antlers", 84, ("0", {}), ("14", LIFTED), ("22!", DUG), *shake(DUG, 25, 56, parts=("head", "neck2")), ("64", DUG), ("84", {}), glow="0 1 | 14 1.5 | 22 4 | 56 3 | 84 1", ground="feet")
AIMING = plus(NECK(0.35, 0.15, 0.1), FLARE(1.25), {"body": "0 0 0", "ear_*": "0 0 .4"})
THROWN = plus(NECK(0.5, -0.2, 0.2), FLARE(0.8), {"foreleg_l": "-.3 0 0", "foreleg_l_shin": ".3 0 0"})
add(B, "wisps", 88, ("0", {}), ("16", AIMING), ("26!", THROWN), ("38", AIMING), ("46!", THROWN), ("58", AIMING), ("66!", THROWN), ("88", {}), glow="0 1 | 16 5 | 26 2 | 38 5 | 46 2 | 58 5 | 66 2 | 88 1", ground="feet")
CALL = plus(SHOUT, FLARE(1.35))
WATCH = plus(NECK(-0.1, 0, -0.05), FLARE(1.2))
add(B, "herd", 140, ("0", {}), ("12", HOLD), ("22!", CALL), *shake(CALL, 25, 46, parts=("head", "ghost0", "jaw")), ("58", WATCH), ("76", HOLD), ("84!", CALL), ("98", CALL), ("112", WATCH), ("140", {}), glow="0 1 | 22 5 | 46 4 | 76 2 | 84 5 | 112 2 | 140 1", ground="feet")
add(B, "run", 118, ("0", {}), ("8", HOLD), ("14!", CALL), ("24", CALL), *paw(32), *paw(42), *gallop(50, 100), ("106", BRAKE), ("118", {}), glow="0 1 | 14 5 | 50 4 | 100 4 | 118 1", ground="feet")


def rounds(first):
    """Runs through the arena and turns around."""
    return [*paw(first), (str(first + 14), plus(NECK(0.6, 0, 0.1), {"body": ".04 0 0"})), *gallop(first + 20, first + 60), (str(first + 66), BRAKE)]


add(B, "stampede", 274, ("0", {}), ("10", HOLD), ("18!", CALL), *shake(CALL, 21, 30, parts=("head", "jaw")), *rounds(38), *rounds(116), *rounds(194), ("274", {}), glow="0 1 | 18 6 | 58 5 | 98 5 | 176 5 | 254 5 | 274 1", ground="feet")
add(B, "hunt", 196, ("0", {}), ("12", HOLD), ("20", plus(HOLD, FLARE(0.1))), *gallop(64, 79), ("86", BRAKE), *gallop(112, 127), ("134", BRAKE), *gallop(160, 175), ("182", BRAKE), ("196", {}), glow="0 1 | 14 3 | 20 0 | 60 5 | 90 3 | 108 5 | 156 5 | 182 2 | 196 1", ground="feet")
add(B, "ride", 220, ("0", {}), ("8", HOLD), ("14!", CALL), *shake(CALL, 17, 40, parts=("head", "ghost0", "jaw")), ("54", WATCH), ("120", plus(WATCH, NECK(-0.1, 0.35, -0.05))), ("170", plus(WATCH, NECK(-0.1, -0.35, -0.05))), ("206", WATCH), ("220", {}), glow="0 1 | 14 6 | 54 4 | 206 3 | 220 1", ground="feet")
