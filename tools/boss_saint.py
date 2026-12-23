"""The Saint of “???”: a human no bigger than the player, in white, navy and gold. One arm and one eye have already turned into starlight.

16 pixels are one block in the game. The twelve stones of his halo go out one after another, see BossModel.java.
"""
import math

from beast_anims import plus, shake
from beast_models import SIDES
from boss_anims import ANIMS
from boss_models import stand
from pal_kit import Mat as M, Pal
from story_kit import add
import beast_anims

# In the order of StoryBoss.java
STONES = ("ffb648", "f4efe0", "6fc8ff", "7f97a8", "35b56a", "d8a040", "c9d9ee", "6aa038", "d83a48", "3fd0c0", "565e74", "ffa850")


def saint():
    p = Pal("saint")
    white = M("e9e4da", "f8f5ec", "c6bfb0").spots("dad4c6", 0.12, 2)
    fold = M("d9d3c6", "e6e1d4", "b4ad9d").stripes("c6bfaf", 0, 3).low("d9a63c", 1)
    navy = M("24346e", "2f4488", "18234c").spots("1e2c5e", 0.15, 2)
    gold = M("d9a63c", "f0ca68", "a5782a").spots("e8bc54", 0.2, 1)
    shine = M("ffd978", "fff0b8", "e6ac40").glow()
    skin = M("9a6444", "a8714f", "7c4e34").spots("905b3d", 0.15, 1)
    hair = M("b9b6b4", "cfccca", "918e8d").stripes("a5a2a1", 0, 2)
    eye = M("16141c")
    space = M("0a1026", "101a3c", "060a1a").spots("2a4a9c", 0.22, 1).spots("9fd4ff", 0.13, 1).spots("eefaff", 0.09, 1).glow("9fd4ff", "eefaff", "2a4a9c")
    light = M("bfeaff", "f2fcff", "8fd0ff").glow()

    p.part("body", (0, 12, 0), (0, 0, 0), None, ("nod", 0, 0.2))
    p.part("skirt", (0, 0, 0), (0, 0, 0), "body", ("nod", 1, 0.3))
    p.box("skirt", (-4.5, -1, -2.5), (9, 11, 5), fold)
    p.box("skirt", (-1.5, -1, -3), (3, 11, 1), navy)
    p.box("skirt", (-0.5, -1, -3.3), (1, 11, 1), gold)
    for side, s in SIDES:
        p.part(f"leg_{side}", (s * 2.2, 2, 0), (0, 0, 0), "body", ("arm", 0 if s > 0 else math.pi, 0.7))
        p.part(f"leg_{side}_foot", (0, 0, 0), (0, 0, 0), f"leg_{side}")
        p.box(f"leg_{side}_foot", (-1.5, 1, -1.5), (3, 7, 3), white)
        p.box(f"leg_{side}_foot", (-2, 8, -2.5), (4, 2, 5), gold)
    p.part("chest", (0, 0, 0), (0, 0, 0), "body", ("nod", 0.5, 0.2))
    p.box("chest", (-4, -12, -2), (8, 12, 4), white)
    p.box("chest", (-1.5, -10, -2.5), (3, 10, 1), navy)
    p.box("chest", (-0.5, -12, -2.9), (1, 12, 1), gold)
    p.box("chest", (-4.4, -2, -2.4), (9, 1, 5), gold)
    p.box("chest", (-5.5, -12.5, -3), (11, 3, 6), navy)
    p.box("chest", (-6, -9.8, -3.4), (12, 1, 7), gold)
    # The cloak hangs down in four strips, as if it were a hole in the world.
    p.part("cape", (0, -10, 3), (0.1, 0, 0), "chest", ("nod", 2, 0.6))
    p.box("cape", (-4, 0, 0), (8, 11, 1), space)
    p.part("cape_low", (0, 11, 0), (0.08, 0, 0), "cape", ("nod", 2.8, 0.8))
    p.box("cape_low", (-4.5, 0, 0), (9, 9, 1), space)
    p.box("cape_low", (-4.5, 9, 0), (9, 1, 1), gold)
    for side, s in SIDES:
        c = p.part(f"cape_{side}", (s * 5, -9.5, 2), (0.1, 0, -s * 0.16), "chest", ("nod", 1.5 + s, 0.8))
        p.box(c, (-1.5, 0, -0.5), (3, 18, 1), space)
        p.box(c, (-1.5, 18, -0.5), (3, 1, 1), gold)

    p.part("head", (0, -12, 0), (0, 0, 0), "chest", ("look", 0, 1))
    p.box("head", (-4, -8, -4), (8, 8, 8), skin)
    p.box("head", (-4.5, -9, -4.4), (9, 3, 9), hair)
    p.box("head", (-4.5, -6, 0.6), (9, 5, 4), hair)
    p.box("head", (-3.5, -5.2, -4.4), (3, 1, 1), hair)
    p.box("head", (0.5, -5.2, -4.4), (3, 1, 1), hair)
    p.box("head", (-3, -4.2, -4.1), (1, 1, 1), eye)
    p.box("head", (-1, -1.8, -4.1), (3, 1, 1), M("6d412c"))
    p.box("head", (1.4, -4.3, -4.2), (2, 1, 1), light)
    p.box("head", (2.1, -3.3, -4.15), (1, 2, 1), light)
    r = p.part("rage_head", (0, 0, 0), (0, 0, 0), "head")
    p.box(r, (1.2, -7.5, -4.2), (3, 8, 5), space)

    # The halo stands behind him, on its own.
    p.part("halo", (0, -13, 6), (0, 0, 0), "chest", ("dangle", 0, 0.12))
    for n in range(24):
        a = n * math.pi / 12
        h = p.part(f"halo{n}", (math.sin(a) * 13, -math.cos(a) * 13, 0), (0, 0, a), "halo")
        p.box(h, (-2, -0.5, -0.5), (4, 1, 1), shine if n % 2 else gold)
        if n % 2 and n not in (11, 13):
            p.box(h, (-0.5, -4.5, -0.5), (1, 4, 1), gold)
    for n, color in enumerate(STONES):
        a = n * math.pi / 6
        socket = p.part(f"socket{n}", (math.sin(a) * 13, -math.cos(a) * 13, -0.4), (0, 0, a + math.pi / 4), "halo")
        p.box(socket, (-1, -1, -0.6), (2, 2, 1), M("3a3844", "4a4856", "2a2832"))
        p.box(p.part(f"stone{n}", (0, 0, 0), (0, 0, 0), socket), (-1.5, -1.5, -1), (3, 3, 2), M(color).spots("ffffff", 0.14, 1).glow())

    for side, s in SIDES:
        star = side == "l"
        a = p.part(f"arm_{side}", (s * 6, -10.5, 0), (0, 0, -s * 0.12), "chest", ("arm", math.pi if s > 0 else 0, 0.6))
        p.box(a, (-2, -1.5, -2), (4, 7, 4), white)
        f = p.part(f"arm_{side}_fore", (0, 5.5, 0), (-0.2, 0, 0), a)
        if star:
            p.box(f, (-2, 0, -2), (4, 1, 4), gold)
            p.box(f, (-1.5, 1, -1.5), (3, 6, 3), space)
        else:
            p.box(f, (-2.5, 0, -2.5), (5, 4, 5), navy)
            p.box(f, (-3, 3.5, -3), (6, 1, 6), gold)
        h = p.part(f"hand_{side}", (0, 6 if star else 4.5, 0), (0, 0, 0), f)
        p.box(h, (-1.5, 0, -1.5), (3, 3, 3), light if star else skin)
    # A blade of light that is only there while he strikes. Until then it is too small to be seen, as the shield is.
    p.part("blade", (0, 2, 0), (0, 0, 0), "hand_l", None, 0.01)
    p.box("blade", (-0.5, 0, -1.5), (1, 14, 3), light)
    p.box("blade", (-0.5, 14, -0.5), (1, 3, 1), light)
    # A shield in front of him, six panes around a seventh.
    p.part("shield", (0, -5, -9), (0, 0, 0), "chest", None, 0.01)
    for n in range(7):
        a = n * math.pi / 3
        x, y = (0, 0) if n == 6 else (math.sin(a) * 9, -math.cos(a) * 9)
        q = p.part(f"pane{n}", (x, y, 0.6 if n < 6 else 0), (0, 0, a), "shield")
        p.box(q, (-3.5, -3.5, -0.5), (7, 1, 1), light)
        p.box(q, (-3.5, 2.5, -0.5), (7, 1, 1), light)
        p.box(q, (-3.5, -2.5, -0.5), (1, 5, 1), light)
        p.box(q, (2.5, -2.5, -0.5), (1, 5, 1), light)
    # From half of his health on the starlight spreads.
    p.box(p.part("rage_chest", (0, 0, 0), (0, 0, 0), "chest"), (0.6, -9, -2.7), (4, 9, 5), space)
    p.box(p.part("rage_arm", (0, 0, 0), (0, 0, 0), "arm_l"), (-2.5, -2, -2.5), (5, 8, 5), space)
    p.box(p.part("rage_skirt", (0, 0, 0), (0, 0, 0), "skirt"), (1, 0, -3.1), (4, 8, 6), space)
    stand(p)
    p.paint()
    return p


# ---- animations ----
B = "saint"
BLADE = {"scale:blade": "100 100 100"}
READY = {"body": ".05 -.2 0", "chest": ".08 -.1 0", "head": "0 .3 0", "arm_l": "-.9 0 -.2", "arm_l_fore": "-.7 0 0", "arm_r": ".1 0 .3", "arm_r_fore": "-.4 0 0"}
WIDE = {"chest": "-.2 0 0", "head": "-.3 0 0", "arm_l": "-.4 0 -1.7", "arm_r": "-.4 0 1.7", "arm_*_fore": "-.1 0 0", "scale:halo": "1.3 1.3 1", "cape": ".6 0 0", "cape_l": ".3 0 -.5", "cape_r": ".3 0 .5"}
KNEEL = {"body": ".1 0 0", "pos:body": "0 0 0", "chest": ".4 0 0", "head": ".45 0 0", "scale:skirt": "1.12 .55 1.2", "pos:skirt": "0 1 0", "scale:leg_r": "1 .45 1", "scale:leg_l": "1 .45 1",
         "arm_*": "-.5 0 0", "arm_*_fore": "-.5 0 0", "cape_low": ".5 0 0"}
PRAY = plus(KNEEL, {"arm_l": "-1.0 -.5 0", "arm_r": "-1.0 .5 0", "arm_*_fore": "-1.1 0 0", "head": ".6 0 0"})
FLINCH = {"body": "-.12 .15 0", "chest": "-.25 .2 0", "head": "-.3 .2 .1", "arm_l": "-.2 0 -.7", "arm_r": "-.2 0 .7"}
beast_anims.common(B, READY, WIDE, KNEEL, FLINCH, KNEEL, PRAY, parts=("head",), sink=0)
del ANIMS[B]["death"]
# He falls on his knees, reaches for the sky, and it does not answer.
REACH = plus(KNEEL, {"chest": "-.1 0 0", "head": "-.7 0 0", "arm_l": "-2.7 0 -.1", "arm_l_fore": "-.1 0 0", "arm_r": "-.3 0 .4"})
add(B, "death", 150, ("0", {}), ("6", FLINCH), ("24", READY), ("40!", KNEEL), ("62", REACH), ("108", plus(REACH, {"head": "-.8 0 0"})), ("122", plus(KNEEL, {"chest": ".7 0 0", "head": ".7 0 0"})),
    ("150", plus(KNEEL, {"chest": ".8 0 0", "head": ".7 0 0", "scale:halo": ".3 .3 1"})), glow="0 3 | 24 1 | 62 4 | 108 5 | 122 .4 | 150 0")

BACK = {**BLADE, "body": "0 -.5 0", "chest": "-.05 -.45 0", "head": "0 .8 0", "arm_l": "-1.6 -.4 -1.0", "arm_l_fore": "-.6 0 0", "arm_r": "-.5 0 .3"}
CUT = {**BLADE, "body": "0 .4 0", "chest": ".2 .6 0", "head": "-.1 -.8 0", "arm_l": "-1.45 .8 0", "arm_l_fore": "-.05 0 0", "arm_r": ".5 0 .5", "cape": ".7 0 0"}
RETURN = {**BLADE, "body": "0 -.35 0", "chest": ".1 -.6 0", "head": "0 .8 0", "arm_l": "-1.4 -.9 -.6", "arm_l_fore": "-.05 0 0", "arm_r": "-.5 0 .4", "cape": ".7 0 0"}
ABOVE = {**BLADE, "chest": "-.35 0 0", "head": "-.1 0 0", "arm_l": "-2.9 0 -.1", "arm_l_fore": "-.4 0 0", "arm_r": "-.4 0 .7"}
DOWN = {**BLADE, "body": ".2 0 0", "chest": ".6 0 0", "head": "-.5 0 0", "arm_l": "-1.0 0 0", "arm_l_fore": "0 0 0", "arm_r": ".6 0 .5", "cape": ".8 0 0"}
# Three quick cuts
add(B, "strike", 50, ("0", {}), ("8", BACK), ("12!", CUT), ("16", CUT), ("21!", RETURN), ("25", RETURN), ("30", ABOVE), ("33!", DOWN), ("40", DOWN), ("50", {}), glow="0 1 | 8 3 | 33 4 | 50 1")
THROW = {"body": "0 .3 0", "chest": ".25 .5 0", "head": "-.2 -.6 0", "arm_l": "-1.6 .3 0", "arm_l_fore": "0 0 0", "arm_r": ".5 0 .4", "cape": ".5 0 0"}
DRAW = {"body": "0 -.3 0", "chest": "-.15 -.5 0", "head": "0 .6 0", "arm_l": "-2.4 -.3 -.6", "arm_l_fore": "-1.0 0 0", "arm_r": "-1.2 0 .1"}
add(B, "shards", 56, ("0", {}), ("12", DRAW), ("16!", THROW), ("20", THROW), ("28", DRAW), ("32!", THROW), ("40", THROW), ("56", {}), glow="0 1 | 12 5 | 18 2 | 28 5 | 34 2 | 56 1")
GONE = {"scale:body": ".05 1.6 .05"}
add(B, "step", 44, ("0", {}), ("6", READY), ("10!", GONE), ("16", GONE), ("19!", BACK), ("25", BACK), ("28!", CUT), ("33", CUT), ("44", {}), glow="0 1 | 10 6 | 16 6 | 25 3 | 44 1")
GRASP = {"body": "0 .2 0", "chest": ".2 .3 0", "head": "-.1 -.4 0", "arm_l": "-1.6 .1 0", "arm_l_fore": "0 0 0", "scale:hand_l": "1.5 1.5 1.5", "arm_r": ".2 0 .5"}
PULLED = {"body": "0 -.4 0", "chest": "-.25 -.4 0", "head": "0 .7 0", "arm_l": "-1.1 -.4 -.4", "arm_l_fore": "-1.7 0 0", "scale:hand_l": "1.5 1.5 1.5", "cape": ".6 0 0"}
add(B, "pull", 64, ("0", {}), ("10", READY), ("16!", GRASP), *shake(GRASP, 18, 27, parts=("arm_l",)), ("30!", PULLED), ("40", ABOVE), ("46!", DOWN), ("54", DOWN), ("64", {}), glow="0 1 | 16 5 | 30 6 | 46 4 | 64 1")
GUARD = {"scale:shield": "100 100 100", "body": ".08 0 0", "chest": ".1 0 0", "head": "0 0 0", "arm_l": "-1.4 .3 0", "arm_r": "-1.4 -.3 0", "arm_*_fore": "-.2 0 0"}
add(B, "shield", 70, ("0", {}), ("7!", GUARD), *shake(GUARD, 10, 46, 6, parts=("shield",), amount=0.02), ("50", plus(GUARD, {"scale:shield": "60 60 100", "arm_*": "-1.1 0 0"})), ("54!", plus(WIDE, {"scale:shield": "240 240 100"})), ("58", WIDE), ("70", {}),
    glow="0 1 | 7 4 | 46 4 | 50 8 | 56 3 | 70 1")
CALL = {"chest": "-.25 0 0", "head": "-.5 0 0", "arm_l": "-3.0 0 -.2", "arm_l_fore": "-.1 0 0", "arm_r": "-.6 0 1.2", "scale:halo": "1.25 1.25 1", "scale:hand_l": "1.8 1.8 1.8"}
add(B, "call", 60, ("0", {}), ("12", READY), ("18!", CALL), *shake(CALL, 21, 45), ("60", {}), glow="0 1 | 18 6 | 45 5 | 60 1")
RAISED = plus(WIDE, {"arm_l": "-1.2 0 -1.8", "arm_r": "-1.2 0 1.8", "head": "-.6 0 0", "pos:body": "0 -10 0", "scale:halo": "1.6 1.6 1"})
add(B, "overload", 140, ("0", {}), ("14", READY), ("30", RAISED), *shake(RAISED, 33, 111), ("118!", plus(FLINCH, {"pos:body": "0 0 0"})), ("140", {}), glow="0 1 | 30 5 | 110 8 | 118 1 | 140 1")
