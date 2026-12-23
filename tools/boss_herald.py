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
    white = M("ece8de", "fbf9f2", "cfc8b8").spots("dcd6c6", 0.1, 2)
    fold = M("ddd7c8", "ebe6d8", "bfb7a4").stripes("c9c1ae", 0, 3)
    hem = M("e4dfd0", "f2eee2", "c4bca8").stripes("cdc5b2", 0, 3).low("d9a83c", 2)
    gold = M("d9a83c", "f6d878", "a87a24").spots("efc65c", 0.2, 1)
    shine = M("ffe08a", "fff4c8", "f0c050").glow()
    space = M("070918", "0b0e24", "04050e").spots("9fc4ff", 0.09, 1).spots("e8f0ff", 0.05, 1).spots("2a3a78", 0.2, 1).glow("9fc4ff", "e8f0ff")
    star = M("ffffff", "ffffff", "ffffff").glow()

    # A robe down to the ground, wider at the bottom. Two feet that hardly show.
    p.part("body", (0, 10, 0), (0, 0, 0), None, ("nod", 0, 0.25))
    p.part("skirt", (0, 0, 0), (0, 0, 0), "body")
    p.box("skirt", (-4.5, -1, -2.5), (9, 5, 5), white)
    p.box("skirt", (-5, 4, -3), (10, 5, 6), fold)
    p.part("hem", (0, 8, 0), (0, 0, 0), "skirt", ("nod", 1.2, 0.4))
    p.box("hem", (-5.5, 0, -3.5), (11, 5, 7), hem)
    p.box("skirt", (-1.5, 0, -3.4), (3, 10, 1), gold)
    for side, s in SIDES:
        p.part(f"leg_{side}", (s * 2.2, 4, 0), (0, 0, 0), "body", ("arm", 0 if s > 0 else math.pi, 0.5))
        p.part(f"leg_{side}_foot", (0, 0, 0), (0, 0, 0), f"leg_{side}")
        p.box(f"leg_{side}_foot", (-1.5, 2, -2), (3, 8, 4), fold)
    p.part("chest", (0, -1, 0), (0, 0, 0), "body", ("nod", 0.5, 0.2))
    p.box("chest", (-4, -10, -2), (8, 10, 4), white)
    p.box("chest", (-4.4, -2, -2.4), (9, 2, 5), gold)
    p.box("chest", (-1, -9, -2.6), (2, 7, 1), gold)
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
    p.box("head", (-4.5, -8.5, -4.2), (9, 1, 1), gold)
    for s in (-1, 1):
        p.box("head", (4.5 if s > 0 else -5.5, -7.5, -3.5), (1, 8, 7), white)
        p.box("head", (4 if s > 0 else -5, -7.5, -4.2), (1, 8, 1), gold)
    p.box("head", (-0.5, -4.5, -3.6), (1, 2, 1), star)
    p.box("head", (-1, -4, -3.4), (2, 1, 1), star)
    # The halo stands behind the head, sixteen short pieces of a ring with rays.
    p.part("halo", (0, -4, 6), (0, 0, 0), "head", ("dangle", 0, 0.15))
    for n in range(16):
        a = n * math.pi / 8
        h = p.part(f"halo{n}", (math.sin(a) * 9.5, -math.cos(a) * 9.5, 0), (0, 0, a), "halo")
        p.box(h, (-2, -0.5, -0.5), (4, 1, 1), shine)
        if n not in (7, 8, 9):
            p.box(h, (-0.5, -3.5 if n % 2 == 0 else -2.5, -0.5), (1, 3 if n % 2 == 0 else 2, 1), gold)
    # What breaks out of him from the second phase on.
    r = p.part("rage_crown", (0, 0, 0), (0, 0, 0), "head")
    for n, (x, long) in enumerate(((-3.5, 4), (-1.5, 6), (0.5, 7), (2.5, 5))):
        p.box(r, (x, -9 - long, -1 + n % 2), (1, long, 1), space)
    p.box(p.part("rage_chest", (0, 0, 0), (0, 0, 0), "chest"), (-2.5, -8, -2.8), (5, 5, 1), space)

    for side, s in SIDES:
        a = p.part(f"arm_{side}", (s * 5, -8.5, 0), (0, 0, s * 0.1), "chest", ("arm", math.pi if s > 0 else 0, 0.4))
        p.box(a, (-2, -1.5, -2), (4, 6, 4), white)
        f = p.part(f"arm_{side}_fore", (0, 4.5, 0), (-0.25, 0, 0), a)
        p.box(f, (-2.5, 0, -2.5), (5, 5, 5), fold)
        p.box(f, (-3, 4, -3), (6, 1, 6), gold)
        h = p.part(f"hand_{side}", (0, 5, 0), (0, 0, 0), f)
        p.box(h, (-1.5, 0, -1.5), (3, 3, 3), space)
    # The horn in his right hand is as long as he is tall, its mouth is on top.
    p.part("horn", (0, 1.5, -0.5), (0.3, 0, 0), "hand_r")
    p.box("horn", (-0.5, -16, -0.5), (1, 28, 1), gold)
    p.box("horn", (-1, -17, -1), (2, 3, 2), gold)
    p.box("horn", (-1.5, -19, -1.5), (3, 2, 3), gold)
    p.box("horn", (-2.5, -21, -2.5), (5, 2, 5), gold)
    p.box("horn", (-2, -21.4, -2), (4, 1, 4), space)
    p.box("horn", (-1, 2, -1), (2, 1, 2), shine)
    p.box("horn", (-1, -8, -1), (2, 1, 2), shine)
    stand(p)
    p.paint()
    return p


# ---- animations ----
B = "herald"
READY = {"body": ".05 .25 0", "chest": ".08 .15 0", "arm_r": "-.7 0 .25", "arm_r_fore": "-.5 0 0", "horn": ".9 0 0", "arm_l": "-.2 0 .35"}
WIDE = {"chest": "-.2 0 0", "head": "-.25 0 0", "arm_*": "-.4 0 1.5", "arm_*_fore": "-.1 0 0", "horn": ".2 0 0", "scale:halo": "1.35 1.35 1", "cape": ".5 0 0"}
KNEEL = {"body": ".12 0 0", "pos:body": "0 0 0", "chest": ".4 0 0", "head": ".55 0 0", "scale:skirt": "1.12 .55 1.2", "pos:skirt": "0 1 0", "leg_*": "0 0 0", "scale:leg_r": "1 .35 1", "scale:leg_l": "1 .35 1",
         "arm_r": "-1.1 0 .15", "arm_r_fore": "-.3 0 0", "horn": "1.1 0 0", "arm_l": "-.35 0 .1", "arm_l_fore": "-.5 0 0", "cape": ".1 0 0"}
FLINCH = {"body": "-.12 .15 0", "chest": "-.25 .2 0", "head": "-.3 .2 .1", "arm_*": "-.2 0 .7"}
beast_anims.common(B, READY, WIDE, KNEEL, FLINCH, KNEEL, KNEEL, parts=("head",), sink=0)
# He dies quietly: on his knees, and there he stays until everything has been said.
del ANIMS[B]["death"]
add(B, "death", 200, ("0", {}), ("6", FLINCH), ("40", plus(READY, {"head": ".3 0 0"})), ("70", KNEEL), ("200", plus(KNEEL, {"head": ".7 0 0"})), glow="0 2 | 10 .6 | 70 .5 | 180 .15 | 200 0")
add(B, "kneel", 120, ("0", {}), ("8", FLINCH), ("26!", KNEEL), ("80", plus(KNEEL, {"head": ".7 0 0"})), ("96!", WIDE), ("108", WIDE), ("120", {}), glow="0 1 | 26 .2 | 78 .1 | 96 6 | 120 1")

BACK = {"body": "0 .5 0", "chest": "-.05 .45 0", "head": "0 -.8 0", "arm_r": "-1.5 .4 1.0", "arm_r_fore": "-.7 0 0", "horn": ".3 0 0", "arm_l": "-.6 0 .3"}
CUT = {"body": "0 -.4 0", "chest": ".2 -.6 0", "head": "-.1 .8 0", "arm_r": "-1.45 -.7 0", "arm_r_fore": "-.1 0 0", "horn": "2.4 0 0", "arm_l": ".5 0 .5", "cape": ".6 0 0"}
RETURN = {"body": "0 .35 0", "chest": ".1 .6 0", "head": "0 -.8 0", "arm_r": "-1.4 .8 .7", "arm_r_fore": "-.1 0 0", "horn": "2.3 0 0", "arm_l": "-.5 0 .4", "cape": ".6 0 0"}
ABOVE = {"body": "0 0 0", "chest": "-.35 0 0", "head": "-.1 0 0", "arm_r": "-2.9 0 .1", "arm_r_fore": "-.4 0 0", "horn": ".5 0 0", "arm_l": "-2.5 0 .2", "arm_l_fore": "-.5 0 0"}
DOWN = {"body": ".2 0 0", "chest": ".65 0 0", "head": "-.5 0 0", "arm_r": "-1.0 0 0", "arm_r_fore": "0 0 0", "horn": "1.5 0 0", "arm_l": "-.9 0 .1", "cape": ".7 0 0"}
# Three blows, the last one comes late.
add(B, "combo", 72, ("0", {}), ("9", BACK), ("14!", CUT), ("20", CUT), ("26!", RETURN), ("30", RETURN), ("36", ABOVE), ("47", plus(ABOVE, {"chest": "-.42 0 0"})), ("52!", DOWN), ("60", DOWN), ("72", {}),
    glow="0 1 | 14 2 | 26 2 | 47 3.5 | 52 4 | 72 1")
DRAWN = {"body": "0 .7 0", "chest": ".1 .4 0", "head": "0 -1.0 0", "arm_r": "-.7 .5 .5", "arm_r_fore": "-1.3 0 0", "horn": "2.0 0 0", "arm_l": "-1.4 -.2 .1"}
PIERCE = {"body": ".25 -.3 0", "chest": ".3 -.3 0", "head": "-.4 .5 0", "arm_r": "-1.7 -.1 0", "arm_r_fore": "0 0 0", "horn": "2.7 0 0", "arm_l": ".7 0 .5", "cape": "1.1 0 0", "cape_low": ".3 0 0"}
add(B, "thrust", 50, ("0", {}), ("12", DRAWN), ("20", plus(DRAWN, {"chest": ".12 .5 0"})), ("23!", PIERCE), ("32", PIERCE), ("50", {}), glow="0 1 | 20 3 | 23 4 | 50 1")
GONE = {"scale:body": ".05 1.6 .05"}
add(B, "blink", 48, ("0", {}), ("8", READY), ("12!", GONE), ("20", GONE), ("23!", BACK), ("28", BACK), ("31!", CUT), ("36", CUT), ("48", {}), glow="0 1 | 12 6 | 20 6 | 28 2 | 48 1")
BREATH = {"chest": "-.15 0 0", "head": "-.1 0 0", "arm_r": "-1.2 0 .3", "arm_r_fore": "-1.0 0 0", "horn": ".6 0 0", "arm_l": "-1.2 0 .3", "arm_l_fore": "-1.0 0 0"}
SOUND = {"chest": "-.3 0 0", "head": "-.45 0 0", "arm_r": "-2.1 -.4 0", "arm_r_fore": "-.7 0 0", "horn": "2.1 0 0", "arm_l": "-2.1 -.4 0", "arm_l_fore": "-.7 0 0", "scale:halo": "1.25 1.25 1", "cape": ".5 0 0"}
add(B, "horn", 90, ("0", {}), ("16", BREATH), ("24!", SOUND), *shake(SOUND, 26, 72), ("90", {}), glow="0 1 | 16 2 | 24 5 | 72 4 | 90 1")
CALL = {"chest": "-.25 0 0", "head": "-.5 0 0", "arm_r": "-3.0 0 .3", "arm_r_fore": "-.1 0 0", "horn": ".1 0 0", "arm_l": "-.6 0 1.2", "scale:halo": "1.3 1.3 1"}
add(B, "stars", 90, ("0", {}), ("14", READY), ("22!", CALL), *shake(CALL, 25, 70), ("90", {}), glow="0 1 | 22 5 | 70 4 | 90 1")
PLANT = {"body": ".1 0 0", "chest": ".35 0 0", "head": ".2 0 0", "arm_r": "-1.0 0 .1", "arm_r_fore": "-.3 0 0", "horn": "1.0 0 0", "arm_l": "-1.0 0 .3", "arm_l_fore": "-.3 0 0"}
add(B, "hands", 80, ("0", {}), ("12", ABOVE), ("18!", PLANT), ("60", plus(PLANT, {"head": ".3 0 0"})), ("80", {}), glow="0 1 | 12 2 | 18 4 | 60 3 | 80 1")
RAISED = plus(WIDE, {"arm_*": "-1.2 0 1.6", "head": "-.6 0 0", "pos:body": "0 -10 0", "scale:halo": "1.6 1.6 1"})
add(B, "announce", 150, ("0", {}), ("16", READY), ("34", RAISED), *shake(RAISED, 37, 118), ("128!", {"pos:body": "0 0 0", "body": ".1 0 0", "head": ".3 0 0"}), ("150", {}), glow="0 1 | 34 5 | 118 7 | 130 1 | 150 1")
# Five blows without a sound.
STAB = plus(DOWN, {"chest": ".35 .3 0"})
add(B, "silent", 84, ("0", {}), ("12", ABOVE), *[x for i in range(5) for x in ((f"{25 + i * 12}!", STAB if i % 2 else DOWN), (str(31 + i * 12), ABOVE))][:-1], ("84", {}), glow="0 1 | 12 .3 | 74 .3 | 84 1")
# The herd comes when the horn sounds.
add(B, "herd", 110, ("0", {}), ("10", BREATH), ("18!", SOUND), *shake(SOUND, 20, 74), ("110", {}), glow="0 1 | 10 2 | 18 5 | 74 3 | 110 1")
# In the dark: only his halo can be seen before each blow.
add(B, "night", 150, ("0", {}), ("14", READY), ("22!", WIDE), ("32", READY), *[x for i in range(3) for x in ((f"{42 + i * 35}!", GONE), (str(50 + i * 35), GONE), (f"{53 + i * 35}!", BACK), (str(58 + i * 35), BACK), (f"{61 + i * 35}!", CUT), (str(66 + i * 35), CUT))], ("150", {}),
    glow="0 1 | 22 5 | 30 1 | 42 3 | 61 5 | 66 1 | 77 3 | 96 5 | 101 1 | 112 3 | 131 5 | 150 1")
add(B, "forget", 80, ("0", {}), ("12", READY), ("20!", CALL), *shake(CALL, 22, 64), ("80", {}), glow="0 1 | 20 4 | 64 3 | 80 1")
# Held by the strands, arms wide open, and pulled a little from all sides.
HELD = {"head": ".45 0 0", "chest": ".1 0 0", "arm_*": "-.15 0 1.35", "arm_*_fore": "-.1 0 .3", "horn": ".9 0 0", "scale:halo": "1.2 1.2 1", "leg_*": ".25 0 0", "cape": ".3 0 0"}
UP_HELD = plus(HELD, {"head": "-.4 0 0", "chest": "-.2 0 0", "scale:halo": "1.5 1.5 1"})
add(B, "hang", 320, ("0", HELD), ("16", HELD), ("24!", UP_HELD), *shake(UP_HELD, 28, 80, step=6), ("100", HELD), ("124!", UP_HELD), ("180", UP_HELD), ("200", HELD), ("216!", UP_HELD), *shake(UP_HELD, 220, 280, step=6), ("300", HELD), ("320", HELD),
    glow="0 2 | 24 6 | 80 5 | 100 2 | 124 6 | 180 5 | 200 2 | 216 6 | 280 5 | 320 2")
add(B, "fall", 120, ("0", HELD), ("8", FLINCH), ("16!", KNEEL), ("96", plus(KNEEL, {"head": ".7 0 0"})), ("120", {}), glow="0 2 | 16 .3 | 96 .3 | 120 1")
SHUT = plus(RAISED, {"arm_*": "-1.4 0 .1", "scale:halo": ".7 .7 1", "head": ".3 0 0"})
add(B, "devour", 230, ("0", {}), ("16", READY), ("26", RAISED), ("68", RAISED), ("74!", SHUT), ("84", SHUT), ("96", RAISED), ("118", RAISED), ("124!", SHUT), ("134", SHUT), ("146", RAISED), ("168", RAISED), ("174!", SHUT), ("184", SHUT), ("192!", DOWN), ("208", DOWN), ("230", {}),
    glow="0 1 | 26 4 | 70 7 | 80 2 | 96 4 | 120 8 | 130 2 | 146 4 | 170 10 | 184 2 | 230 1")


def flesh_strand():
    """The root of a strand that holds him: a swollen knot of flesh with a wound that glows."""
    p = Pal("flesh_strand")
    flesh = M("7a2a30", "96383e", "5a1c22").spots("a84a4c", 0.25, 2).spots("4a161c", 0.15, 1)
    vein = M("c04a4a", "dc6a60", "9a3438").spots("f08a70", 0.2, 1)
    light = M("ffc070", "ffe0a0", "f09048").glow()
    p.part("body", (0, 24, 0))
    k = p.part("knot", (0, -12, 0), (0, 0, 0), "body", ("pulse", 0, 0.8))
    p.box(k, (-9, -8, -9), (18, 18, 18), flesh)
    p.box(k, (-11, -4, -6), (22, 10, 12), flesh)
    p.box(k, (-6, -4, -11), (12, 10, 22), flesh)
    p.box(k, (-6, -16, -6), (12, 9, 12), vein)
    p.box(k, (-4, -28, -4), (8, 13, 8), flesh)
    p.box(k, (-3, -5, -11.6), (6, 9, 2), light)
    for i in range(6):
        a = i * math.pi / 3
        r = p.part(f"root{i}", (math.sin(a) * 8, -4, math.cos(a) * 8), (0.9, a, 0), "body", ("twitch", i, 0.4))
        p.box(r, (-2, -2, -2), (4, 12, 4), vein if i % 2 else flesh)
    p.paint()
    return p
