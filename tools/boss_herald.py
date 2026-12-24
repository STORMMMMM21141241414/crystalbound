"""The Herald of the Cosmos: as tall as a player, white and gold, with a halo and a long horn. Under the hood is only open space with one star.

16 pixels are one block in the game, not 5 as with the other bosses.
"""
import math

from beast_anims import plus, shake
from beast_models import SIDES
from boss_anims import ANIMS
from boss_models import stand
from pal_kit import Mat as M, Pal
from story_kit import add
import beast_anims


def herald():
    p = Pal("herald")
    white = M("f2efe8", "ffffff", "d8d2c6").stripes("e4dfd4", 0, 3)
    fold = M("e6e1d6", "f4f1e8", "c8c1b2").stripes("d4cdbe", 0, 3)
    hem = M("ece8de", "faf7f0", "cdc6b6").stripes("d9d3c4", 0, 3).low("d9a83c", 1)
    ash = M("8f8890", "a8a2a8", "6c666e").stripes("7c767e", 1, 2)
    gold = M("d9a83c", "f6d878", "a87a24").spots("efc65c", 0.2, 1)
    shine = M("ffe08a", "fff4c8", "f0c050").glow()
    space = M("070918", "0b0e24", "04050e").spots("9fc4ff", 0.13, 1).spots("ffffff", 0.12, 1).spots("4a78c8", 0.12, 1).spots("22305e", 0.2, 1).glow("9fc4ff", "ffffff", "4a78c8")
    star = M("ffffff", "ffffff", "ffffff").glow()

    # A robe down to the ground, wider at the bottom. Two feet that hardly show.
    p.part("body", (0, 10, 0), (0, 0, 0), None, ("nod", 0, 0.25))
    p.part("skirt", (0, 0, 0), (0, 0, 0), "body")
    p.box("skirt", (-4.5, -1, -2.5), (9, 5, 5), white)
    p.box("skirt", (-5, 4, -3), (10, 5, 6), fold)
    p.part("hem", (0, 8, 0), (0, 0, 0), "skirt", ("nod", 1.2, 0.4))
    p.box("hem", (-5.5, 0, -3.5), (11, 5, 7), hem)
    # Pieces of cloth lie over each other, with a narrow stripe of gold on both sides.
    p.box("skirt", (-1.5, -1, -3.6), (3, 13, 1), white)
    for s in (-1, 1):
        p.box("skirt", (3 if s > 0 else -4, 0, -3.6), (1, 11, 1), gold)
        p.box("hem", (2.6 if s > 0 else -6.6, 0.5, -4), (4, 5, 8), hem)
    for side, s in SIDES:
        p.part(f"leg_{side}", (s * 2.2, 4, 0), (0, 0, 0), "body", ("arm", 0 if s > 0 else math.pi, 0.5))
        p.part(f"leg_{side}_foot", (0, 0, 0), (0, 0, 0), f"leg_{side}")
        p.box(f"leg_{side}_foot", (-1.5, 2, -2), (3, 8, 4), fold)
    p.part("chest", (0, -1, 0), (0, 0, 0), "body", ("nod", 0.5, 0.2))
    p.box("chest", (-4, -10, -2), (8, 10, 4), white)
    p.box("chest", (-4.4, -4, -2.4), (9, 4, 5), fold)
    p.box("chest", (-1, -3.5, -2.8), (3, 4, 1), hem)
    # A cape that hangs from the shoulders.
    p.part("cape", (0, -10, 2), (0.08, 0, 0), "chest", ("nod", 2, 0.6))
    p.box("cape", (-5, 0, 0), (10, 11, 1), fold)
    p.part("cape_low", (0, 11, 0), (0.06, 0, 0), "cape", ("nod", 2.8, 0.8))
    p.box("cape_low", (-5.5, 0, 0), (11, 8, 1), hem)

    p.part("head", (0, -10, 0), (0, 0, 0), "chest", ("look", 0, 1))
    p.box("head", (-3.5, -7, -3), (7, 7, 6), space)
    p.box("head", (-4.5, -8.5, -3), (9, 2, 8), white)
    p.box("head", (-4.5, -7, 3), (9, 8, 2), white)
    p.box("head", (-3.5, -9.5, -2), (7, 1, 6), fold)
    p.box("head", (-4.5, -8.5, -4), (9, 2, 1), white)
    for s in (-1, 1):
        p.box("head", (4.5 if s > 0 else -5.5, -7.5, -3.5), (1, 8, 7), white)
        # The hood falls down to his chest.
        p.box("head", (3.6 if s > 0 else -5.6, -7.5, -4.2), (2, 12, 1), white)
        p.box("head", (4.2 if s > 0 else -5.2, 0, -3.8), (1, 6, 5), fold)
    p.box(p.part("spark", (0, -4, -3.4), (0, 0, math.pi / 4), "head"), (-1, -1, -0.4), (2, 2, 1), star)
    # Two rings behind the head, a pale one inside and one of gold outside, held together by rays. White stones sit on the outer one.
    p.part("halo", (0, -4, 6), (0, 0, 0), "head", ("dangle", 0, 0.15))
    for n in range(16):
        a = n * math.pi / 8
        h = p.part(f"halo{n}", (math.sin(a) * 9.5, -math.cos(a) * 9.5, 0), (0, 0, a), "halo")
        p.box(h, (-2, -0.5, -0.5), (4, 1, 1), fold)
        if n not in (7, 8, 9):
            p.box(h, (-0.5, -8.5 if n % 2 == 0 else -6, -0.4), (1, 8 if n % 2 == 0 else 5, 1), shine)
    for n in range(24):
        a = (n + 0.5) * math.pi / 12
        if n not in (11, 12):
            p.box(p.part(f"ring{n}", (math.sin(a) * 15, -math.cos(a) * 15, 0), (0, 0, a), "halo"), (-2, -0.5, -0.5), (4, 1, 1), shine)
    for n in (0, 2, 4, 6, 10, 12, 14):
        a = n * math.pi / 8
        p.box(p.part(f"stone{n}", (math.sin(a) * 15.2, -math.cos(a) * 15.2, -0.6), (0, 0, a + math.pi / 4), "halo"), (-1, -1, -0.5), (2, 2, 1), star)
    # Shoulders of heavy cloth in layers, and a star on his chest.
    for side, s in SIDES:
        for n in range(3):
            p.box(p.part(f"shoulder{n}_{side}", (s * 4, -9.5 + n * 2.6, 0), (0, 0, s * (0.5 + n * 0.22)), "chest"), (-1 if s > 0 else -5, -1, -3 + n * 0.3), (6, 2, 6), (white, fold, hem)[n])
    p.box(p.part("jewel", (0, -6, -3), (0, 0, math.pi / 4), "chest"), (-1, -1, -0.5), (2, 2, 1), star)
    # What breaks out of him from the second phase on.
    r = p.part("rage_crown", (0, 0, 0), (0, 0, 0), "head")
    for n, (x, long) in enumerate(((-3.5, 4), (-1.5, 6), (0.5, 7), (2.5, 5))):
        p.box(r, (x, -9 - long, -1 + n % 2), (1, long, 1), space)
    p.box(p.part("rage_chest", (0, 0, 0), (0, 0, 0), "chest"), (-2.5, -8, -2.8), (5, 5, 1), space)

    for side, s in SIDES:
        a = p.part(f"arm_{side}", (s * 5, -8.5, 0), (0, 0, s * (0.1 if side == "l" else -0.42)), "chest", ("arm", math.pi if s > 0 else 0, 0.4))
        p.box(a, (-2, -1.5, -2), (4, 6, 4), white)
        f = p.part(f"arm_{side}_fore", (0, 4.5, 0), (-0.25, 0, 0), a)
        p.box(f, (-2.5, 0, -2.5), (5, 5, 5), fold)
        p.box(f, (-3, 3.5, -3), (6, 2, 6), hem)
        h = p.part(f"hand_{side}", (0, 5, 0), (0, 0, 0), f)
        p.box(h, (-1.5, 0, -1.5), (3, 3, 3), space)
    # The horn in his right hand is taller than he is, its mouth is on top.
    p.part("horn", (0, 1.5, -0.5), (0.3, 0, 0.42 * dict(SIDES)["r"]), "hand_r")
    p.box("horn", (-0.5, -19, -0.5), (1, 32, 1), fold)
    p.box("horn", (-1, 12, -1), (2, 2, 2), gold)
    p.box("horn", (-1, 2.5, -1), (2, 1, 2), ash)
    p.box("horn", (-1, -21, -1), (2, 3, 2), ash)
    p.box("horn", (-1.5, -23, -1.5), (3, 2, 3), fold)
    p.box("horn", (-2, -25, -2), (4, 2, 4), ash)
    p.box("horn", (-3, -26.5, -3), (6, 2, 6), gold)
    p.box("horn", (-2.5, -26.9, -2.5), (5, 1, 5), space)
    unveiled(p, space, star, gold, shine)
    stand(p)
    p.paint()
    return p


# ---- the third form ----
# The wings are nine blocks across, he himself is not larger than a player.
BIG = 1.36
# Angle from straight up, length and thickness of the three parts of each wing, then the directions and lengths of its feathers from the tip to the root.
WINGS = {
    "u": ((0.72, 19, 7), (0.12, 17, 6), (0.02, 14, 4), (0.05, 1.25), (42, 30), (3, -9, 3)),
    "m": ((1.28, 22, 7), (1.42, 20, 6), (1.72, 13, 4), (1.72, 2.75), (38, 27), (3.4, -6, 4)),
    "d": ((2.05, 17, 6), (2.55, 18, 5), (2.8, 13, 4), (2.72, 3.25), (38, 25), (2.6, -2, 2.4)),
}


def wing(p, name, side, s, flesh, tooth, bones, tip):
    *bend, (first, last), (long, short), root = WINGS[name]
    parent, before, at = "bare_chest", 0, (s * root[0], root[1], root[2])
    top = f"wing_{name}_{side}"
    spots = []
    for n, (angle, length, thick) in enumerate(bend):
        part = p.part(top + ("", "_mid", "_end")[n], at, (0, 0, s * (angle - before)), parent, ("twitch", n * 0.9 + "umd".index(name) * 1.7, 0.35), 1 if n else BIG)
        p.box(part, (-thick / 2, -length - 1, -thick / 2), (thick, length + 2, thick), flesh)
        for i in range(length // 4):
            # Teeth in two rows on the side everybody sees.
            p.box(part, (-thick / 2 + 0.4 + (thick - 3) * (i % 2), -3 - i * 4, -thick / 2 - 0.7), (2, 2, 1), tooth)
        if thick > 4:
            p.box(part, (thick / 2 - 0.6 if s < 0 else -thick / 2 - 0.4, -length * 0.6, -1), (1, 2, 2), tooth)
        spots += [(part, angle, -length * t) for t in ((0.15, 0.45, 0.8) if n == 0 else (0.1, 0.38, 0.66, 0.94))]
        parent, before, at = part, angle, (0, -length, 0)
    # A blade of bone at the joint.
    blade = p.part(top + "_blade", (0, -bend[1][1], 0), (0, 0, s * 0.35), top + "_mid")
    p.box(blade, (-2, -13, -2.6), (4, 13, 1), bones[0])
    count = len(spots)
    for n, (part, angle, y) in enumerate(reversed(spots)):
        t = n / (count - 1)
        way, length = first + (last - first) * t, round(long + (short - long) * t)
        f = p.part(f"feather_{name}{n}_{side}", (0, y, 1), (0.05 * (n % 3 - 1), 0, s * (way - angle)), part, ("twitch", n * 0.8 + "umd".index(name), 0.55))
        p.box(f, (-1, -length, 0), (2, length, 1), bones[n % 3])
        p.box(f, (-1.5, -length * 0.62, 0.7), (3, round(length * 0.55), 1), bones[3 + n % 2])
        p.box(f, (-0.5, -length - 3, 0), (1, 3, 1), tip if n % 3 == 0 else bones[0])
        if n % 3 == 1:
            p.box(f, (-1.2, -length * 0.5, -0.5), (2, 3, 1), flesh)
        # Between two long ones a short one, further back.
        if n < count - 1:
            g = p.part(f"down_{name}{n}_{side}", (0, y + 1.5, 2.2), (-0.08, 0, s * (way - angle + (last - first) / count / 2)), part, ("twitch", n * 1.1 + 2, 0.5))
            p.box(g, (-1, -round(length * 0.72), 0), (2, round(length * 0.72), 1), bones[2 + n % 3])
    # What is left when it breaks.
    stump = p.part(f"stump_{name}_{side}", (s * root[0], root[1], root[2]), (0, 0, s * bend[0][0]), "bare_chest", ("twitch", 1, 0.6), BIG)
    thick = bend[0][2]
    p.box(stump, (-thick / 2, -8, -thick / 2), (thick, 9, thick), flesh)
    for i, (x, high) in enumerate(((-2, 5), (0, 8), (1.4, 3))):
        p.box(stump, (x, -8 - high, -0.5 + i * 0.4), (1, high, 1), bones[0])


def unveiled(p, space, star, gold, shine):
    """A fallen angel: a split mask around a star, a body of open space held by ribs, half a halo, torn cloth, and six wings of bone and flesh."""
    mask = M("e9e4dc", "f8f5ee", "c8c0b4").spots("d6cec2", 0.08, 2)
    rib = M("e4ddd0", "f4efe4", "bdb3a2")
    cloth = M("dcd5c8", "ece6da", "b8ae9c").stripes("c8bfae", 0, 3)
    void = M("020208", "04040c", "010104")
    flesh = M("a8323a", "c8484c", "74202a").spots("c9504f", 0.24, 2).spots("7c2028", 0.2, 2).spots("dd6a62", 0.07, 1)
    tooth = M("e8dfc6", "f6f0dc", "c4b896")
    bones = [M("d9cfc0", "ece4d6", "a99c88").spots("c6bba8", 0.12, 2), M("cdc1ae", "e0d6c4", "9c8f7a").spots("bcae98", 0.14, 2), M("e2dacd", "f2ecdf", "b3a792").spots("d0c6b4", 0.1, 2),
             M("a08c78", "b8a48e", "786654").spots("8c7864", 0.2, 2), M("8c7a6a", "a08c7a", "685848").spots("76655a", 0.2, 2)]
    tip = M("ffffff", "ffffff", "e8e4dc").glow()

    p.part("bare", (0, 10, 0), (0, 0, 0), None, ("nod", 0, 0.3))
    p.box("bare", (-2.5, 0, -1.5), (5, 9, 3), space)
    p.box("bare", (-2, 9, -1), (4, 6, 2), space)
    p.box("bare", (-1.5, 15, -0.5), (1, 3, 1), rib)
    p.box("bare", (0.5, 15, -0.5), (1, 3, 1), rib)
    p.part("bare_chest", (0, 0, 0), (0, 0, 0), "bare", ("nod", 0.5, 0.25))
    p.box("bare_chest", (-3.5, -11, -2), (7, 10, 4), space)
    p.box("bare_chest", (-4, -1.5, -2.5), (8, 1, 5), gold)
    p.box("bare_chest", (-4.5, -12, -2.8), (9, 2, 5), mask)
    for side, s in SIDES:
        for n in range(4):
            r = p.part(f"rib{n}_{side}", (s * 3.6, -9 + n * 2, -1), (0, 0, s * (0.35 - n * 0.06)), "bare_chest", ("twitch", n, 0.3))
            p.box(r, (-2.6 if s > 0 else -0.4, -0.5, -1.7), (3, 1, 1), rib)
            p.box(r, (-0.4 if s > 0 else -0.6, -0.5, -1.4), (1, 1, 4), rib)
    # The star shines through his chest.
    p.part("heart", (0, -6.5, -2.4), (0, 0, math.pi / 4), "bare_chest", ("pulse", 0, 0.8))
    p.box("heart", (-1.5, -1.5, -0.5), (3, 3, 1), star)
    for n in range(4):
        a = n * math.pi / 2 + math.pi / 4
        p.box("heart", (math.sin(a) * 3 - 0.5, math.cos(a) * 3 - 0.5, -0.3), (1, 1, 1), star)

    p.part("bare_head", (0, -12, 0), (0, 0, 0), "bare_chest", ("look", 0, 1))
    p.box("bare_head", (-2.5, -8.5, -1.5), (5, 9, 4), void)
    p.part("core", (0, -4.5, -2.4), (0, 0, 0), "bare_head")
    p.box("core", (-0.5, -4.5, -0.5), (1, 9, 1), star)
    p.box("core", (-1, -1.5, -0.3), (2, 3, 1), star)
    p.box("core", (-1.5, -0.5, -0.2), (3, 1, 1), star)
    for side, s in SIDES:
        m = p.part(f"mask_{side}", (s * 1.4, 0, -2), (0, s * -0.18, s * 0.07), "bare_head")
        x = 0 if s > 0 else -4
        p.box(m, (x, -9, -1.4), (4, 9, 2), mask)
        p.box(m, (x + (0.7 if s > 0 else 0.3), -5.4, -1.6), (3, 1, 1), void)
        p.box(m, (x, -10, -1.4), (4, 1, 2), gold)
        p.box(m, (x + (3 if s > 0 else 0), -8, 0.4), (1, 7, 3), mask)
        for n in range(3):
            c = p.part(f"crown{n}_{side}", (s * (0.5 + n * 1.3), -9.5, -1), (0, 0, s * (0.1 + n * 0.28)), "bare_head")
            p.box(c, (-0.5, -4 + n * 0.7, -0.5), (1, 5 - n, 1), gold)
    # Half a halo is left, with rays of gold and light.
    p.part("bare_halo", (0, -5, 4), (0, 0, 0.1), "bare_head", ("dangle", 1, 0.2))
    for n in range(-7, 8):
        a = n * 0.215
        h = p.part(f"arc{n + 7}", (math.sin(a) * 11, -math.cos(a) * 11, 0), (0, 0, a), "bare_halo")
        p.box(h, (-1.5, -0.5, -0.5), (3, 1, 1), shine)
        if n not in (-7, 7):
            ray = n % 2 == 0
            p.box(h, (-0.5, -8 if ray else -5, -0.4), (1, 6 if ray else 3, 1), shine if ray else star)

    for side, s in SIDES:
        a = p.part(f"bare_arm_{side}", (s * 4.6, -9.5, 0), (-0.15, 0, s * -0.42), "bare_chest", ("arm", math.pi if s > 0 else 0, 0.5))
        p.box(a, (-1.5, -1.5, -1.5), (3, 2, 3), gold)
        p.box(a, (-1, 0, -1), (2, 7, 2), space)
        f = p.part(f"bare_arm_{side}_fore", (0, 7, 0), (-0.45, 0, 0), a)
        p.box(f, (-1, 0, -1), (2, 6, 2), space)
        p.box(f, (-1.5, 5, -1.5), (3, 1, 3), gold)
        h = p.part(f"bare_hand_{side}", (0, 6, 0), (0, 0, 0), f)
        for n in range(5):
            # Fingers of bone, much too long.
            q = p.part(f"finger{n}_{side}", ((n - 2) * 0.6, 0, 0), (-0.1, 0, (2 - n) * 0.17), h, ("dangle", n * 0.7, 0.4))
            p.box(q, (-0.5, 0, -0.5), (1, 5 + (n in (1, 2, 3)) * 2, 1), rib)
    # Torn strips of what was his robe.
    for n, (x, z, long) in enumerate(((-4, 0, 11), (-2.6, 2, 14), (0, 2.6, 13), (2.6, 2, 15), (4, 0, 11), (-3.4, -2, 9), (3.4, -2, 10))):
        c = p.part(f"strip{n}", (x, 0, z), (0.1 if z > 0 else -0.05, 0, -x * 0.045), "bare", ("dangle", n * 1.3, 0.8))
        p.box(c, (-1, 0, -0.5), (2, long, 1), cloth)
        e = p.part(f"strip{n}_low", (0, long, 0), (0.05, 0, x * 0.03), c, ("dangle", n * 1.3 + 1.2, 1.2))
        p.box(e, (-0.8, 0, -0.5), (2 if n % 2 else 1, long - 3, 1), cloth)
        if n % 2 == 0:
            p.box(e, (-0.9, long - 3, -0.6), (2, 1, 1), gold)
    for name in WINGS:
        for side, s in SIDES:
            wing(p, name, side, s, flesh, tooth, bones, tip)


# ---- animations ----
# The first two forms move "body" and what hangs on it, the third one "bare". Only one of them can be seen, so an animation for all forms moves both.
B = "herald"
READY = {"body": ".05 .25 0", "chest": ".08 .15 0", "arm_r": "-.7 0 .25", "arm_r_fore": "-.5 0 0", "horn": ".9 0 0", "arm_l": "-.2 0 .35"}
WIDE = {"chest": "-.2 0 0", "head": "-.25 0 0", "arm_*": "-.4 0 1.5", "arm_*_fore": "-.1 0 0", "horn": ".2 0 0", "scale:halo": "1.35 1.35 1", "cape": ".5 0 0"}
KNEEL = {"body": ".12 0 0", "pos:body": "0 0 0", "chest": ".4 0 0", "head": ".55 0 0", "scale:skirt": "1.12 .55 1.2", "pos:skirt": "0 1 0", "leg_*": "0 0 0", "scale:leg_r": "1 .35 1", "scale:leg_l": "1 .35 1",
         "arm_r": "-1.1 0 .15", "arm_r_fore": "-.3 0 0", "horn": "1.1 0 -.5", "arm_l": "-.35 0 .1", "arm_l_fore": "-.5 0 0", "cape": ".1 0 0"}
FLINCH = {"body": "-.12 .15 0", "chest": "-.25 .2 0", "head": "-.3 .2 .1", "arm_*": "-.2 0 .7"}

# x tilts a wing forward, z raises it.
GAP = {"pos:mask_*": "-1.6 0 0", "mask_*": "0 0 .12", "scale:core": "1.6 1.1 1.6"}
SPREAD = {"wing_u_*": "-.15 0 .1", "wing_m_*": "-.2 0 .22", "wing_d_*": "-.15 0 .2", "wing_u_*_mid": "0 0 .1", "wing_m_*_mid": "0 0 .1"}
B_READY = {"bare_chest": ".1 0 0", "bare_arm_*": "-.5 0 .5", "bare_arm_*_fore": "-.6 0 0", "wing_u_*": ".15 0 -.2", "wing_m_*": ".2 0 -.12", "wing_d_*": ".1 0 -.1"}
B_WIDE = plus(SPREAD, GAP, {"bare_chest": "-.25 0 0", "bare_head": "-.25 0 0", "bare_arm_*": "-.3 0 1.5", "bare_arm_*_fore": "-.2 0 0", "scale:bare_halo": "1.25 1.25 1"})
B_SLUMP = {"bare": ".3 0 0", "bare_chest": ".35 0 0", "bare_head": ".4 0 0", "bare_arm_*": "-.4 0 -.1", "wing_u_*": ".5 0 -.75", "wing_m_*": ".35 0 -.55", "wing_d_*": ".2 0 -.25", "wing_u_*_mid": ".3 0 -.3", "wing_m_*_mid": ".3 0 -.3"}
B_KNEEL = plus(B_SLUMP, {"pos:bare": "0 7 0", "scale:bare": "1 .8 1", "bare_head": ".6 0 0"})
B_FLINCH = {"bare": "-.15 .15 0", "bare_chest": "-.25 .15 0", "bare_head": "-.3 .2 .1", "bare_arm_*": "-.3 0 .8", "wing_*": "0 0 0", "wing_u_*": "-.2 0 .25", "wing_m_*": "-.3 0 .2", "wing_d_*": "-.2 0 .1"}
del B_FLINCH["wing_*"]
beast_anims.common(B, plus(READY, B_READY), plus(WIDE, B_WIDE), plus(KNEEL, B_SLUMP), plus(FLINCH, B_FLINCH), plus(KNEEL, B_KNEEL), KNEEL, parts=("head", "bare_head"), sink=0)
# He dies quietly. His wings break one by one (HeraldFight.BREAKS), the halo goes out, and he kneels, as small as anybody else.
del ANIMS[B]["death"]
OUT = {"scale:bare_halo": ".01 .01 .01"}
add(B, "death", 200, ("0", {}), ("6", plus(FLINCH, B_FLINCH)), ("20", B_READY), ("24!", plus(B_FLINCH, {"bare": "-.1 .3 .15"})), ("44", B_READY), ("48!", plus(B_FLINCH, {"bare": "-.1 -.3 -.15"})), ("70", B_READY), ("74!", B_FLINCH),
    ("96", plus(READY, B_READY)), ("104!", plus(KNEEL, B_KNEEL, OUT)), ("140", plus(KNEEL, B_KNEEL, OUT)), ("200", plus(KNEEL, B_KNEEL, OUT, {"head": ".7 0 0", "bare_head": ".85 0 0"})), glow="0 2 | 10 .8 | 70 .7 | 96 1.2 | 104 .4 | 180 .15 | 200 0")

BACK = {"body": "0 .5 0", "chest": "-.05 .45 0", "head": "0 -.8 0", "arm_r": "-1.5 .4 1.0", "arm_r_fore": "-.7 0 0", "horn": ".3 0 0", "arm_l": "-.6 0 .3"}
CUT = {"body": "0 -.4 0", "chest": ".2 -.6 0", "head": "-.1 .8 0", "arm_r": "-1.45 -.7 0", "arm_r_fore": "-.1 0 0", "horn": "2.4 0 0", "arm_l": ".5 0 .5", "cape": ".6 0 0"}
RETURN = {"body": "0 .35 0", "chest": ".1 .6 0", "head": "0 -.8 0", "arm_r": "-1.4 .8 .7", "arm_r_fore": "-.1 0 0", "horn": "2.3 0 0", "arm_l": "-.5 0 .4", "cape": ".6 0 0"}
ABOVE = {"body": "0 0 0", "chest": "-.35 0 0", "head": "-.1 0 0", "arm_r": "-2.9 0 .1", "arm_r_fore": "-.4 0 0", "horn": ".5 0 0", "arm_l": "-2.5 0 .2", "arm_l_fore": "-.5 0 0"}
DOWN = {"body": ".2 0 0", "chest": ".65 0 0", "head": "-.5 0 0", "arm_r": "-1.0 0 0", "arm_r_fore": "0 0 0", "horn": "1.5 0 0", "arm_l": "-.9 0 .1", "cape": ".7 0 0"}
# Three blows, the last one comes late. A slow warning, a very fast strike and a short pause, as in everything he does.
add(B, "combo", 72, ("0", {}), ("9", BACK), ("14!", CUT), ("20", CUT), ("26!", RETURN), ("30", RETURN), ("36", ABOVE), ("47", plus(ABOVE, {"chest": "-.42 0 0"})), ("52!", DOWN), ("60", DOWN), ("72", {}),
    glow="0 1 | 14 2 | 26 2 | 47 3.5 | 52 4 | 72 1")
DRAWN = {"body": "0 .7 0", "chest": ".1 .4 0", "head": "0 -1.0 0", "arm_r": "-.7 .5 .5", "arm_r_fore": "-1.3 0 0", "horn": "2.0 0 0", "arm_l": "-1.4 -.2 .1"}
PIERCE = {"body": ".25 -.3 0", "chest": ".3 -.3 0", "head": "-.4 .5 0", "arm_r": "-1.7 -.1 0", "arm_r_fore": "0 0 0", "horn": "2.7 0 0", "arm_l": ".7 0 .5", "cape": "1.1 0 0", "cape_low": ".3 0 0"}
add(B, "thrust", 50, ("0", {}), ("12", DRAWN), ("20", plus(DRAWN, {"chest": ".12 .5 0"})), ("23!", PIERCE), ("32", PIERCE), ("50", {}), glow="0 1 | 20 3 | 23 4 | 50 1")
GONE = {"scale:body": ".05 1.6 .05"}
add(B, "mirror", 60, ("0", {}), ("8", READY), ("12!", GONE), ("20", GONE), ("23!", BACK), ("37", BACK), ("40!", CUT), ("46", CUT), ("60", {}), glow="0 1 | 12 6 | 20 6 | 28 2 | 40 4 | 60 1")
BREATH = {"chest": "-.15 0 0", "head": "-.1 0 0", "arm_r": "-1.2 0 .3", "arm_r_fore": "-1.0 0 0", "horn": ".6 0 0", "arm_l": "-1.2 0 .3", "arm_l_fore": "-1.0 0 0"}
SOUND = {"chest": "-.3 0 0", "head": "-.45 0 0", "arm_r": "-2.1 -.4 0", "arm_r_fore": "-.7 0 0", "horn": "2.1 0 0", "arm_l": "-2.1 -.4 0", "arm_l_fore": "-.7 0 0", "scale:halo": "1.25 1.25 1", "cape": ".5 0 0"}
add(B, "horn", 90, ("0", {}), ("16", BREATH), ("24!", SOUND), *shake(SOUND, 26, 66), ("90", {}), glow="0 1 | 16 2 | 24 5 | 66 4 | 90 1")
CALL = {"chest": "-.25 0 0", "head": "-.5 0 0", "arm_r": "-3.0 0 .3", "arm_r_fore": "-.1 0 0", "horn": "2.9 0 0", "arm_l": "-.6 0 1.2", "scale:halo": "1.3 1.3 1"}
PLANT = {"body": ".1 0 0", "chest": ".35 0 0", "head": ".2 0 0", "arm_r": "-1.0 0 .1", "arm_r_fore": "-.3 0 0", "horn": "1.0 0 0", "arm_l": "-1.0 0 .3", "arm_l_fore": "-.3 0 0"}
RAISED = plus(WIDE, {"arm_*": "-1.2 0 1.6", "head": "-.6 0 0", "pos:body": "0 -10 0", "scale:halo": "1.6 1.6 1"})
add(B, "judgement", 130, ("0", {}), ("16", READY), ("30", CALL), ("40", plus(CALL, {"chest": "-.35 0 0"})), ("44!", PLANT), *shake(PLANT, 47, 104), ("130", {}), glow="0 1 | 30 5 | 44 7 | 104 5 | 130 1")
# What his shadow does with a hand he only shows with his own.
REACH = {"chest": "-.1 -.2 0", "head": "-.2 .1 0", "arm_l": "-2.6 0 .6", "arm_l_fore": "-.3 0 0", "arm_r": "-.4 0 .3", "horn": ".6 0 0"}
THROW = {"chest": ".3 .5 0", "head": "-.3 -.3 0", "arm_l": "-1.2 -.3 0", "arm_l_fore": "0 0 0", "arm_r": ".2 0 .5", "horn": ".6 0 0", "cape": ".6 0 0"}
add(B, "grasp", 110, ("0", {}), ("18", REACH), ("36", plus(REACH, {"arm_l_fore": "-.9 0 0"})), ("52", plus(REACH, {"chest": "-.25 -.4 0", "arm_l": "-3.0 0 .5"})), ("56!", THROW), ("70", THROW), ("110", {}), glow="0 1 | 18 3 | 52 4 | 56 6 | 110 1")
add(B, "eclipse", 110, ("0", {}), ("16", READY), ("34", RAISED), *shake(RAISED, 37, 76), ("80!", plus(DOWN, {"pos:body": "0 0 0"})), ("92", DOWN), ("110", {}), glow="0 1 | 34 .3 | 76 .1 | 80 8 | 110 1")
# One raised horn for each of the three that come back.
add(B, "echo", 220, ("0", {}), ("12", READY), ("20!", CALL), ("40", CALL), ("66", READY), ("80!", SOUND), ("100", SOUND), ("126", READY), ("140!", CALL), ("160", CALL), ("186", READY), ("220", {}),
    glow="0 1 | 20 5 | 50 2 | 80 5 | 110 2 | 140 5 | 170 2 | 220 1")
# He falls to his knees, and his shadow gets up instead of him. At 100 he follows.
add(B, "rise", 140, ("0", {}), ("8", FLINCH), ("26!", KNEEL), ("92", plus(KNEEL, {"head": ".7 0 0"})), ("100!", WIDE), ("122", WIDE), ("140", {}), glow="0 1 | 26 .2 | 88 .1 | 100 6 | 140 1")
# The robe bursts at 76, and six wings unfold out of it.
CLENCH = {"body": ".1 0 0", "chest": ".3 0 0", "head": ".4 0 0", "arm_*": "-1.3 0 -.2", "arm_*_fore": "-1.4 0 0", "scale:halo": ".8 .8 1"}
SMALL = {"scale:wing_u_*": ".12 .12 .12", "scale:wing_m_*": ".12 .12 .12", "scale:wing_d_*": ".12 .12 .12", "scale:bare_halo": ".1 .1 .1", "bare_chest": ".4 0 0", "bare_head": ".5 0 0", "bare_arm_*": "-1.2 0 0"}
COCOON = {"wing_u_*": "1.05 0 -.3", "wing_u_*_mid": ".75 0 -.35", "wing_u_*_end": ".6 0 0", "wing_m_*": "1.25 0 .1", "wing_m_*_mid": "1.1 0 0", "wing_m_*_end": ".7 0 0", "wing_d_*": "1.0 0 .55", "wing_d_*_mid": ".9 0 0", "wing_d_*_end": ".5 0 0",
          "bare_chest": ".35 0 0", "bare_head": ".45 0 0", "bare_arm_*": "-1.4 0 -.3", "bare_arm_*_fore": "-1.2 0 0"}
WHOLE = {"scale:wing_u_*": "1 1 1", "scale:wing_m_*": "1 1 1", "scale:wing_d_*": "1 1 1", "scale:bare_halo": "1 1 1"}
add(B, "unveil", 160, ("0", SMALL), ("8", plus(FLINCH, SMALL)), ("26!", plus(KNEEL, SMALL)), ("44", plus(KNEEL, SMALL)), ("56", plus(CLENCH, SMALL)), ("74", plus(CLENCH, SMALL)), ("76!", plus(WIDE, SMALL)), ("90", plus(COCOON, WHOLE)), ("104", plus(COCOON, WHOLE)),
    ("112!", plus(B_WIDE, WHOLE, {"scale:bare_halo": "1.25 1.25 1"})), ("138", plus(B_WIDE, WHOLE, {"scale:bare_halo": "1.25 1.25 1"})), ("160", WHOLE), glow="0 1 | 26 .2 | 56 1 | 74 6 | 78 8 | 96 1.5 | 104 3 | 112 8 | 160 1")

# ---- the end of all things ----
UPRIGHT = {"bare_head": "-.45 0 0", "bare_chest": "-.15 0 0", "bare_arm_*": "-.2 0 .9", "wing_u_*": "0 0 .1", "wing_m_*": "-.1 0 .3", "wing_d_*": "0 0 -.1"}
def held(start, end):
    """Folded, and the star behind the mask grows until it is let go."""
    out = []
    for i, tick in enumerate(range(start, end + 1, 6)):
        f = (tick - start) / (end - start)
        out.append((str(tick), plus(COCOON, {"pos:mask_*": f"{-0.4 - 2.2 * f:.2f} 0 0", "mask_*": f"0 0 {0.25 * f:.3f}", "scale:core": f"{1 + 5 * f:.2f} {1 + 0.7 * f:.2f} {1 + 4 * f:.2f}", "bare_chest": f"{0.35 + (0.03 + 0.05 * f) * (-1) ** i:.3f} 0 0"})))
    return out
add(B, "end", 300, ("0", {}), ("26", UPRIGHT), ("42", UPRIGHT), ("54!", COCOON), *held(60, 168), ("174!", B_WIDE), ("214", B_WIDE), ("250", B_READY), ("300", {}), glow="0 1 | 40 .3 | 54 1 | 166 9 | 174 14 | 214 4 | 300 1")
add(B, "last", 200, ("0", {}), ("16", UPRIGHT), ("28!", COCOON), *held(34, 94), ("100!", B_WIDE), ("124", B_WIDE), ("200", {}), glow="0 1 | 28 1 | 92 8 | 100 12 | 130 4 | 200 1")

# ---- six wings ----
CLAW_UP = {"bare": "0 .4 0", "bare_chest": "-.15 .4 0", "bare_head": "0 -.6 0", "bare_arm_r": "-2.4 0 .5", "bare_arm_r_fore": "-.7 0 0", "bare_arm_l": "-.5 0 .5", "wing_u_*": "-.2 0 .1", "wing_m_*": "-.35 0 .15"}
CLAW_DOWN = {"bare": ".15 -.5 0", "bare_chest": ".35 -.6 0", "bare_head": "-.2 .7 0", "bare_arm_r": "-.9 -.4 -.1", "bare_arm_r_fore": "0 0 0", "bare_arm_l": ".3 0 .6", "wing_u_*": ".3 0 0", "wing_m_*": ".3 0 0"}
CLAW_LEFT = {"bare": ".15 .5 0", "bare_chest": ".3 .6 0", "bare_head": "-.2 -.7 0", "bare_arm_l": "-.9 -.4 -.1", "bare_arm_l_fore": "0 0 0", "bare_arm_r": "-.4 0 .7", "wing_u_*": ".3 0 0", "wing_m_*": ".3 0 0"}
add(B, "claw", 60, ("0", {}), ("12", CLAW_UP), ("16!", CLAW_DOWN), ("22", CLAW_DOWN), ("30!", CLAW_LEFT), ("38", CLAW_LEFT), ("60", {}), glow="0 1 | 12 2 | 16 3 | 30 3 | 60 1")
LIFT = plus(GAP, {"wing_u_*": "-.5 0 .35", "wing_u_*_mid": "-.35 0 .1", "wing_u_*_end": "-.2 0 0", "bare_chest": "-.3 0 0", "bare_head": "-.1 0 0", "bare_arm_*": "-.2 0 1.1"})
CLEAVE = plus(GAP, {"wing_u_*": "1.75 0 .55", "wing_u_*_mid": ".25 0 .1", "wing_u_*_end": ".1 0 0", "bare_chest": ".55 0 0", "bare_head": "-.5 0 0", "bare_arm_*": ".5 0 .6", "wing_m_*": "-.5 0 .2", "wing_d_*": "-.3 0 0"})
add(B, "blades", 76, ("0", {}), ("14", B_READY), ("30", LIFT), ("36", plus(LIFT, {"wing_u_*": "-.6 0 .4"})), ("40!", CLEAVE), ("52", CLEAVE), ("76", {}), glow="0 1 | 30 3 | 40 6 | 76 1")
DRAW = plus(GAP, {"wing_m_*": "-.8 0 .2", "wing_m_*_mid": "-.4 0 .1", "bare_chest": "-.2 0 0", "bare_arm_*": "-.4 0 1.2"})
FLING = plus(GAP, {"wing_m_*": "1.1 0 .25", "wing_m_*_mid": ".3 0 .1", "bare_chest": ".3 0 0", "bare_head": "-.3 0 0", "bare_arm_*": "-1.2 0 .4"})
add(B, "volley", 96, ("0", {}), ("16", DRAW), ("22!", FLING), ("28", FLING), ("38", DRAW), ("44!", FLING), ("50", FLING), ("60", DRAW), ("66!", FLING), ("74", FLING), ("96", {}), glow="0 1 | 16 2 | 22 4 | 38 2 | 44 4 | 60 2 | 66 5 | 96 1")
SHUT = {"wing_d_*": "1.35 0 1.15", "wing_d_*_mid": ".75 0 .2", "wing_d_*_end": ".3 0 0", "bare_chest": ".2 0 0", "bare_head": ".15 0 0", "bare_arm_*": "-1.2 0 -.2", "wing_u_*": "-.1 0 .15", "wing_m_*": "-.2 0 .1"}
BURST = plus(GAP, {"wing_d_*": "-.4 0 .5", "wing_d_*_mid": "-.2 0 .1", "bare_chest": "-.35 0 0", "bare_head": "-.3 0 0", "bare_arm_*": "-.3 0 1.5", "wing_u_*": "-.3 0 .1", "wing_m_*": "-.4 0 .2"})
add(B, "guard", 140, ("0", {}), ("10!", SHUT), *shake(SHUT, 16, 94, step=6, parts=("bare_head",), amount=0.03), ("104", plus(SHUT, {"bare_chest": ".35 0 0"})), ("108!", BURST), ("118", BURST), ("140", {}), glow="0 1 | 10 1 | 94 2 | 104 4 | 108 6 | 140 1")
add(B, "six", 170, ("0", {}), ("12", B_READY), ("26", LIFT), ("30!", CLEAVE), ("40", CLEAVE), ("60", DRAW), ("66!", FLING), ("74", FLING), ("86", SHUT), ("112", plus(SHUT, {"bare_chest": ".35 0 0"})), ("116!", BURST), ("130", BURST), ("170", {}),
    glow="0 1 | 26 3 | 30 6 | 50 2 | 66 5 | 86 2 | 112 5 | 116 9 | 170 1")
DRAG = plus(GAP, {"pos:mask_*": "-2.4 0 0", "scale:core": "3.4 1.4 3", "bare_chest": "-.35 0 0", "bare_head": "-.1 0 0", "bare_arm_*": "-1.5 0 .7", "wing_u_*": "-.3 0 .2", "wing_m_*": "-.4 0 .3", "wing_d_*": "-.3 0 .3", "scale:heart": "1.7 1.7 1.7"})
add(B, "pull", 130, ("0", {}), ("20", B_READY), ("28!", DRAG), *shake(DRAG, 32, 92, step=4, parts=("bare_head", "bare_chest")), ("100!", COCOON), ("108", COCOON), ("130", {}), glow="0 1 | 20 2 | 28 7 | 92 9 | 100 2 | 130 1")
