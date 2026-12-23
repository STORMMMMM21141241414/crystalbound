"""Rosmarrow, the Red Knight: armour the colour of roses, a wheel of thorns behind it and a sword as long as the knight itself.

About 5 pixels are one block in the game. Parts called rage_... appear at half health.
"""
import math

from beast_anims import plus, shake
from beast_models import SIDES
from boss_models import stand
from pal_kit import Mat as M, Pal
from story_kit import add, common, cracked, cracks

PI = math.pi


def rosmarrow():
    p = Pal("rosmarrow")
    red = cracked(M("a81c30", "cc3044", "78101f").spots("921828", 0.2, 2), 0.02)
    deep = M("6c1020", "861a2c", "480812").spots("5a0c1a", 0.2, 2)
    cloth = M("7a0f20", "981c30", "540814").stripes("6a0c1a", 0, 3)
    gold = M("c8982e", "e8bc50", "946c1c").spots("d8a840", 0.2, 1)
    iron = M("3c3a44", "54525e", "28262e").spots("46444e", 0.2, 1)
    steel = M("b8bcc8", "dce0ea", "8c909c").stripes("a8acb8", 1, 6)
    thorn = M("38502c", "4c6a3a", "26381e").spots("304626", 0.2, 1)
    petal = M("d02840", "ee4a5e", "981628").spots("b82036", 0.2, 1)
    dark = M("14080c", "200e14", "0a0406")
    eye = M("ffd080", "fff0c8", "ffb040").glow()
    light = M("ffc850", "fff0a0", "ffa020").glow()

    p.part("body", (0, 24, 0), (0, 0, 0), None, ("nod", 0, 0.05))
    p.part("hips", (0, -23, 0), (0, 0, 0), "body", ("twitch", 0, 0.1))
    p.box("hips", (-7, -4, -4.5), (14, 5, 9), iron)
    p.box("hips", (-7.6, -5, -5), (15, 2, 10), gold)
    for i, (x, z, w) in enumerate(((-7.5, -5.4, 5), (2.5, -5.4, 5), (-2.5, -5.8, 5))):
        t = p.part(f"tasset{i}", (x, 0, z), (-0.12, 0, 0), "hips", ("dangle", i * 1.1, 0.35))
        p.box(t, (0, 0, 0), (w, 10 if i < 2 else 13, 1), red if i < 2 else cloth)
        p.box(t, (0, 9 if i < 2 else 12, -0.4), (w, 1, 1), gold)
    for side, s in SIDES:
        phase = 0 if s < 0 else PI
        a = p.part("leg_" + side, (s * 4.5, 0, 0), (0, s * -0.12, -s * 0.09), "hips", ("leg", phase, 1))
        p.box(a, (-3.5, 0, -3.5), (7, 11, 7), deep)
        p.box(a, (-4, 2, -4.4), (8, 7, 4), red)
        b = p.part(f"leg_{side}_shin", (0, 11, 0), (0.06, 0, s * 0.06), a)
        p.box(b, (-3, 0, -3), (6, 9, 6), iron)
        p.box(b, (-3.6, 1, -4), (7, 8, 5), red)
        p.box(b, (-3, -2.5, -5), (6, 5, 3), gold)
        f = p.part(f"leg_{side}_foot", (0, 9, 0), (0, 0, 0), b)
        p.box(f, (-3.5, 0, -7), (7, 3, 11), iron)
        p.box(f, (-3, -0.6, -8), (6, 3, 5), red)
    p.part("waist", (0, -5, 0), (0, 0, 0), "hips", ("nod", 1, 0.15))
    p.box("waist", (-5.5, -6, -3.5), (11, 7, 7), iron)
    p.box("waist", (-6, -3, -4), (12, 2, 8), deep)
    p.part("chest", (0, -6, 0), (0, 0, 0), "waist", ("nod", 1.5, 0.2))
    p.box("chest", (-9, -13, -5), (18, 13, 10), red)
    p.box("chest", (-7, -11, -6.4), (14, 9, 2), red)
    p.box("chest", (-1, -12, -7), (2, 11, 1), gold)
    p.box("chest", (-5, -1, -5.6), (10, 2, 11), gold)
    p.box(p.part("rose", (0, -6, -7.4), (0, 0, PI / 4), "chest", ("pulse", 0, 0.6)), (-2.5, -2.5, -0.6), (5, 5, 1), petal)
    p.box("rose", (-1, -1, -1.2), (2, 2, 1), eye)
    p.box("chest", (-5, -15, -4), (10, 3, 8), iron)
    p.part("head", (0, -14, -0.5), (0, 0, 0), "chest", ("look", 0, 1))
    p.box("head", (-5, -11, -5), (10, 11, 10), red)
    p.box("head", (-5.6, -3, -5.6), (11, 3, 11), deep)
    p.box("head", (-1, -13, -5.8), (2, 13, 1), gold)
    p.box("head", (-1, -13.5, -5), (2, 2, 10), gold)
    for s in (-1, 1):
        p.box("head", (s * 2.7 - 1.7 if s < 0 else 1, -7, -5.4), (3, 1, 1), dark)
        p.box("head", (s * 2.5 - 0.5, -7, -5.7), (1, 1, 1), eye)
        for i in range(3):
            p.box("head", (s * 3 - 0.5, -4 + i * 1.3, -5.7), (1, 1, 1), dark)
    for i in range(4):
        f = p.part(f"plume{i}", (0, -13, -3 + i * 2.6), (-0.3 - i * 0.28, 0, 0), "head", ("dangle", i, 0.4))
        p.box(f, (-1, -7 + i, -1.5), (2, 8 - i, 3), petal if i % 2 else red)
    # A wheel of thorns with roses and lights.
    p.part("wheel", (0, -8, 8), (0, 0, 0), "chest", ("spin", 0, 0.05))
    for i in range(12):
        a = i * PI / 6
        long = i % 2 == 0
        b = p.part(f"stem{i}", (0, 0, i % 2 * 0.4), (0, 0, a), "wheel")
        p.box(b, (-1, -27 if long else -21, -1), (2, 17 if long else 11, 2), thorn)
        for k, y in enumerate((-13, -17, -22) if long else (-13, -17)):
            p.box(b, (1 if k % 2 else -2, y, -0.5), (1, 1, 1), thorn)
        if i % 4 == 0:
            q = p.part(f"flame{i}", (0, -23, -1), (0, 0, PI / 4), b, ("pulse", i, 0.6))
            p.box(q, (-2.5, -2.5, -1), (5, 5, 2), light)
        else:
            q = p.part(f"bloom{i}", (0, -28 if long else -22, -0.5), (0, 0, PI / 4), b, ("pulse", i, 0.25))
            p.box(q, (-2.5, -2.5, -1.5), (5, 5, 3), petal)
        for r in (17, 23):
            q = p.part(f"petal{i}_{r}", (math.sin(PI / 12) * r, -math.cos(PI / 12) * r, 0), (0, 0, PI / 12), b)
            p.box(q, (-3, -1, -0.5), (6, 2, 1), petal if r == 17 else deep)
    for i, x in enumerate((-8, -3, 2)):
        c = p.part(f"cape{i}", (x, -12, 5), (0.16, 0, (x + 0.5) * 0.02), "chest", ("dangle", i * 0.9, 0.35))
        p.box(c, (0, 0, 0), (6, 18, 1), cloth)
        d = p.part(f"cape{i}_low", (0, 18, 0), (0.1, 0, 0), c, ("dangle", i * 0.9 + 1, 0.35))
        p.box(d, (0, 0, 0), (6, 13 + i % 2 * 3, 1), cloth if i % 2 else deep)
    for side, s in SIDES:
        phase = PI if s < 0 else 0
        a = p.part("arm_" + side, (s * 11, -11, 0), (0, 0, -s * 0.22), "chest", ("arm", phase, 0.5))
        p.box(a, (-3, 0, -3), (6, 11, 6), iron)
        p.box(a, (-5, -4, -5), (10, 8, 10), red)
        p.box(a, (-5.6, 2, -5.6), (11, 2, 11), gold)
        f = p.part(f"arm_{side}_fore", (0, 11, 0), (-0.35, 0, s * 0.1), a)
        p.box(f, (-2.5, 0, -2.5), (5, 10, 5), iron)
        p.box(f, (-3.5, 2, -3.5), (7, 7, 7), red)
        p.box(f, (-3.6, -1.5, -4), (7, 3, 4), gold)
        h = p.part("hand_" + side, (0, 10, 0), (0, 0, 0), f)
        p.box(h, (-2.5, 0, -2.5), (5, 5, 5), iron)
    # Held like a torch: the blade points forward when the arm hangs down.
    w = p.part("sword", (0, 3, 0), (0.2, 0, 0), "hand_r")
    p.box(w, (-1, -1, -5), (2, 2, 12), dark)
    p.box(w, (-1.5, -1.5, 7), (3, 3, 3), gold)
    p.box(w, (-8, -1.5, -8), (16, 3, 3), gold)
    p.box(w, (-3, -1, -40), (2, 2, 33), steel)
    p.box(w, (1, -1, -40), (2, 2, 33), steel)
    p.box(w, (-1, -0.5, -14), (2, 1, 7), petal)
    p.box(w, (-3, -1, -44), (6, 2, 4), steel)
    p.box(w, (-2, -1, -49), (4, 2, 5), steel)

    r = p.part("rage_chest", (0, 0, 0), (0, 0, 0), "chest")
    p.box(r, (2.4, -13.6, -6.9), (7, 7, 12), cracks())
    p.box(r, (-9.6, -6, -5.6), (6, 5, 9), cracks())
    p.box(p.part("rage_head", (0, 0, 0), (0, 0, 0), "head"), (1.4, -11.6, -5.6), (4, 4, 9), cracks())
    p.box(p.part("rage_leg", (0, 0, 0), (0, 0, 0), "leg_l"), (-4.6, 3, -5), (6, 5, 8), cracks())
    p.box(p.part("rage_arm_r", (0, 0, 0), (0, 0, 0), "arm_r_fore"), (-4, 3, -4), (5, 5, 6), cracks())
    p.box(p.part("rage_arm_l", (0, 0, 0), (0, 0, 0), "arm_l"), (-1, -4.6, -5.6), (6, 5, 9), cracks())
    stand(p)
    p.paint()
    return p


# ---- animations ----
B = "rosmarrow"
LOW = lambda y: {"pos:hips": f"0 {y:g} 0", "leg_*": f"{-0.07 * y:g} 0 0", "leg_*_shin": f"{0.14 * y:g} 0 0", "leg_*_foot": f"{-0.07 * y:g} 0 0"}
STEP = lambda k: {"leg_r": f"{-0.5 * k:g} 0 0", "leg_l": f"{0.45 * k:g} 0 0", "leg_l_shin": f"{0.25 * abs(k):g} 0 0", "leg_r_shin": f"{0.3 * max(k, 0):g} 0 0"}
BEND = lambda x, y=0.0, z=0.0: {"waist": f"{x * 0.5:g} {y * 0.5:g} {z * 0.5:g}", "chest": f"{x * 0.5:g} {y * 0.5:g} {z * 0.5:g}"}
CAPE = lambda x: {**{f"cape{i}": f"{x:g} 0 0" for i in range(3)}, **{f"cape{i}_low": f"{x * 0.6:g} 0 0" for i in range(3)}}
R = lambda x, y, z, fore=0.0, wrist=0.0: {"arm_r": f"{x:g} {y:g} {z:g}", "arm_r_fore": f"{fore:g} 0 0", "sword": f"{wrist:g} 0 0"}
# Parts of the left side are mirrored when they are written, so that this one gets the direction as it is seen.
L = lambda x, y, z, fore=0.0: {"arm_l": f"{x:g} {-y:g} {-z:g}", "arm_l_fore": f"{fore:g} 0 0"}
# The sword stands upright before the face.
SALUTE = plus(R(-0.75, -0.5, 0.1, -0.95, -1.0), L(-0.75, 0.5, -0.1, -0.95), {"head": ".12 0 0"})
HOLD = plus(LOW(1), SALUTE)
SHOUT = plus(LOW(1), BEND(-0.3), R(-1.9, 0, 0.75, -0.1, -1.0), L(-0.3, 0, -0.9, -0.5), {"head": "-.35 0 0", "scale:wheel": "1.12 1.12 1"}, CAPE(0.4))
# Down on one knee, held up by the sword.
SLUMP = plus({"pos:hips": "0 9 0", "leg_r": "-1.35 0 0", "leg_r_shin": "1.35 0 0", "leg_l": ".25 0 0", "leg_l_shin": "1.3 0 0"}, BEND(0.8), R(-1.1, 0, 0.1, 0.3, 0.6), L(-0.2, 0, -0.3, -0.4), {"head": ".45 0 0"}, CAPE(-0.4))
HURT = plus(BEND(-0.25, 0.3), {"head": "-.3 .2 .1", "arm_*": "-.3 0 .4"}, STEP(-0.4))
FALLEN = plus({"pos:hips": "0 17 6", "hips": "1.35 0 0", "leg_*": "-.05 0 0", "leg_*_shin": ".15 0 0", "leg_*_foot": ".7 0 0"}, BEND(0.15), R(-2.6, 0, 0.6, -0.1, -0.1), L(-2.2, 0, -0.9, -0.3), {"head": "-.3 .7 0", "scale:wheel": ".8 .8 1", "pos:wheel": "0 0 3"}, CAPE(-0.1))
CURLED = plus({"pos:hips": "0 9.5 0", "leg_r": "-1.4 0 0", "leg_r_shin": "1.4 0 0", "leg_l": ".25 0 0", "leg_l_shin": "1.35 0 0"}, BEND(0.45), R(-1.0, -0.35, 0, -0.4, -0.15), L(-0.95, 0.4, 0, -0.5), {"head": ".6 0 0", "scale:wheel": ".55 .55 1"}, CAPE(-0.3))
common(B, HOLD, SHOUT, SLUMP, HURT, FALLEN, CURLED, parts=("head", "chest"), ground=None, sink=16)

# One stroke from each side: raised over the right shoulder, over the left one, and high above the head.
RAISE_R = plus(LOW(2), BEND(-0.05, 0.75), R(-1.9, 0.5, 0.9, -0.5, -0.9), L(-0.5, 0, -0.4, -0.6), {"head": "0 -.5 0"}, STEP(-0.4))
CUT_R = plus(LOW(4), BEND(0.4, -0.75), R(-1.15, -0.8, -0.2, 0.25, 0.55), L(0.4, 0, -0.6, -0.4), {"head": "-.2 .5 0"}, STEP(0.9), CAPE(0.5))
RAISE_L = plus(LOW(2), BEND(-0.05, -0.8), R(-1.75, -1.1, -0.1, -0.7, -0.8), L(-0.7, 0, -0.5, -0.5), {"head": "0 .55 0"}, STEP(0.4))
CUT_L = plus(LOW(4), BEND(0.35, 0.8), R(-1.1, 0.7, 0.9, 0.25, 0.5), L(-0.3, 0, -0.9, -0.3), {"head": "-.2 -.5 0"}, STEP(-0.9), CAPE(0.5))
RAISE = plus(LOW(1), BEND(-0.35), R(-2.75, -0.3, 0.15, -0.3, -0.9), L(-2.65, 0.3, -0.15, -0.35), {"head": "-.1 0 0"}, STEP(-0.3))
CUT = plus(LOW(6), BEND(0.75), R(-0.95, -0.3, 0, 0.3, 0.3), L(-0.95, 0.3, 0, 0.2), {"head": "-.45 0 0"}, STEP(1.0), CAPE(0.7))
add(B, "cut", 82, ("0", {}), ("15", RAISE_R), ("22!", CUT_R), ("28", CUT_R), ("33", RAISE_L), ("38!", CUT_L), ("44", CUT_L), ("50", RAISE), ("56!", CUT), ("66", CUT), ("82", {}), glow="0 1 | 22 3 | 28 1 | 38 3 | 44 1 | 56 4 | 82 1", ground=None)
# Four strokes, and the last one comes late.
add(B, "duel", 132, ("0", {}), ("14", RAISE_L), ("20!", CUT_L), ("25", CUT_L), ("30", RAISE_R), ("34!", CUT_R), ("39", CUT_R), ("44", RAISE_L), ("48!", CUT_L), ("53", CUT_L), ("58", RAISE_R), ("62!", CUT_R), ("68", CUT_R), ("76", RAISE), ("98", plus(RAISE, BEND(-0.12))), ("104!", CUT), ("116", CUT), ("132", {}),
    glow="0 1 | 20 3 | 26 1 | 34 3 | 40 1 | 48 3 | 54 1 | 62 3 | 70 1 | 98 6 | 104 5 | 132 1", ground=None)
AIM = plus(LOW(4), BEND(0.05, 0.9), R(-1.35, 0.55, 0.5, -0.6, 1.5), L(-1.3, -0.5, 0, -0.2), {"head": "0 -.8 0"}, STEP(-0.8))
STAB = plus(LOW(5), BEND(0.35, -0.5), R(-1.5, -0.3, 0, 0.3, 1.0), L(0.7, 0, -0.5, -0.4), {"head": "-.2 .4 0"}, STEP(1.2), CAPE(0.9))
add(B, "thrust", 72, ("0", {}), ("14", AIM), ("24", plus(AIM, BEND(0, 0.12))), ("30!", STAB), ("46", STAB), ("72", {}), glow="0 1 | 24 3 | 30 5 | 46 2 | 72 1", ground=None)
WIDE = plus(LOW(4), BEND(0.25, 0), R(-1.35, 0.9, 1.0, 0.15, 0.5), L(-0.4, 0, -1.2, -0.1), {"head": "-.1 0 0"}, STEP(0.6), CAPE(0.8))
TURN = lambda a: {"body": f"0 {a:g} 0"}
add(B, "whirl", 88, ("0", {}), ("16", plus(RAISE_R, TURN(0.5))), ("22", plus(WIDE, TURN(0))), ("36", plus(WIDE, TURN(-6.283))), ("50", plus(WIDE, TURN(-12.566))), ("60", plus(CUT_R, TURN(-12.566))), ("88", TURN(-12.566)), glow="0 1 | 16 2 | 22 4 | 50 4 | 88 1", ground=None)
# Throws petals from the blade.
add(B, "petals", 86, ("0", {}), ("15", RAISE_R), ("22!", CUT_R), ("32", RAISE_L), ("40!", CUT_L), ("50", RAISE), ("58!", CUT), ("68", CUT), ("86", {}), glow="0 1 | 22 5 | 32 2 | 40 5 | 50 2 | 58 6 | 86 1", ground=None)
CROUCH = plus(LOW(8), BEND(0.5), R(-0.4, 0, 0.5, -0.6, 0), L(-0.4, 0, -0.5, -0.6), {"head": "-.4 0 0"})
FLY = plus(BEND(-0.3), R(-2.75, -0.3, 0.15, -0.3, 1.9), L(-2.65, 0.3, -0.15, -0.35), {"leg_*": "-.9 0 0", "leg_*_shin": "1.4 0 0", "pos:hips": "0 -4 0"}, CAPE(1.2))
PLUNGED = plus(LOW(9), BEND(0.7), R(-0.9, -0.3, 0, -0.2, 1.35), L(-0.9, 0.3, 0, -0.2), {"head": "-.3 0 0"}, CAPE(0.5))
add(B, "leap", 86, ("0", {}), ("14", CROUCH), ("20!", FLY), ("38", FLY), ("44!", PLUNGED), ("58", PLUNGED), ("86", {}), glow="0 1 | 14 2 | 38 4 | 44 6 | 60 2 | 86 1", ground=None)
# The garden: the sword in the ground, thorns everywhere, and then the last dance.
PLANT = plus(LOW(8), BEND(0.6), R(-0.85, -0.3, 0, -0.2, 1.35), L(-0.85, 0.3, 0, -0.2), {"head": ".1 0 0", "scale:wheel": "1.3 1.3 1"})
add(B, "garden", 222, ("0", {}), ("16", plus(RAISE, {"sword": "1.6 0 0"})), ("24!", PLANT), *shake(PLANT, 27, 100, parts=("head", "chest")), ("112", RAISE_R), ("120!", CUT_R), ("128", RAISE_L), ("136!", CUT_L), ("144", RAISE_R), ("152!", CUT_R), ("166", plus(RAISE, {"scale:wheel": "1.3 1.3 1"})), ("182", plus(RAISE, BEND(-0.12), {"scale:wheel": "1.4 1.4 1"})), ("188!", CUT), ("202", CUT), ("222", {}),
    glow="0 1 | 24 6 | 100 5 | 120 3 | 136 3 | 152 3 | 182 7 | 188 9 | 222 1", ground=None)
# The three stances. Each is held long enough to be read, and the blade never lies.
HIGH = plus(LOW(1), BEND(-0.35), R(-2.9, -0.2, 0.1, -0.15, 0.15), L(-2.8, 0.3, -0.1, -0.2), {"head": "-.1 0 0"}, STEP(-0.3))
add(B, "high", 56, ("0", {}), ("11", HIGH), ("22", plus(HIGH, BEND(-0.45))), ("28!", CUT), ("40", CUT), ("56", {}), glow="0 1 | 11 2 | 22 5 | 28 3 | 56 1", ground=None)
LOWER = plus(LOW(9), BEND(0.35, 0.85), R(0.35, 0.3, 0.75, -0.1, 0.2), L(-0.6, 0, -0.5, -0.7), {"head": "-.3 -.6 0"}, STEP(-0.5))
SWEEP = plus(LOW(10), BEND(0.45, -0.85), R(-0.55, -0.9, 0.1, 0.0, 0.55), L(0.2, 0, -0.9, -0.2), {"head": "-.3 .6 0"}, STEP(0.8), CAPE(0.8))
add(B, "low", 54, ("0", {}), ("11", LOWER), ("21", plus(LOWER, BEND(0.35, 0.97))), ("26!", SWEEP), ("38", SWEEP), ("54", {}), glow="0 1 | 11 2 | 21 5 | 26 3 | 54 1", ground=None)
FLANK = plus(LOW(4), BEND(0.05, 0.95), R(-0.15, 0.3, 1.35, -0.1, 1.2), L(-0.9, 0, -0.2, -0.9), {"head": "0 -.75 0"}, STEP(-0.6))
add(B, "side", 54, ("0", {}), ("11", FLANK), ("21", plus(FLANK, BEND(0.05, 1.1))), ("26!", plus(CUT_R, BEND(-0.15, -0.2))), ("38", CUT_R), ("54", {}), glow="0 1 | 11 2 | 21 5 | 26 3 | 54 1", ground=None)
HALT = plus(LOW(3), BEND(0.1), R(-2.2, -0.3, 0.1, -0.35, -0.7), L(-2.1, 0.3, -0.1, -0.4), {"head": "-.2 0 0"})
add(B, "feint", 96, ("0", {}), ("14", HIGH), ("22", plus(HIGH, BEND(-0.12))), ("27!", HALT), ("48", HALT), ("56", plus(HIGH, BEND(-0.15))), ("62!", CUT), ("78", CUT), ("96", {}), glow="0 1 | 22 5 | 27 1 | 50 1 | 57 6 | 62 4 | 96 1", ground=None)
BOWED = plus(LOW(2), BEND(1.05), R(-0.15, 0.2, 0.7, -0.15, 0.3), L(-0.5, 0.5, -0.1, -1.5), {"head": ".45 0 0"}, CAPE(-0.5))
add(B, "salute", 104, ("0", {}), ("12", SALUTE), ("24", BOWED), ("76", BOWED), ("90", SALUTE), ("104", {}), glow="0 1 | 24 .3 | 76 .3 | 90 1.5 | 104 1", ground=None)
