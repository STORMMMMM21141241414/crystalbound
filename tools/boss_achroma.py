"""Achroma, the White Choir: a tall figure of quartz pipes that sings with six mouths and has no face. The lengths are those in AchromaFight.java."""
import math

from beast_anims import add, common, plus, shake
from beast_models import SIDES
from nether_kit import PI, star
from pal_kit import Mat as M, Pal

B = "achroma"


def achroma():
    p = Pal(B)
    quartz = M("e8e1d8", "fbf7f0", "bdb2a8").spots("f6f1ea", 0.2, 2).spots("d5cabf", 0.15, 2)
    pipe = M("dcd3ca", "f7f1e9", "a99d94").stripes("f2ece4", 1, 4).spots("cabdb1", 0.1, 2)
    shade = M("b3a69e", "cfc4bb", "8c8078").stripes("a0938b", 1, 3)
    hole = M("2a2024", "1a1216", "1a1216")
    # The light that wanders through her, in the colours of her lines.
    red, gold, blue = M("ff7a90", "ffc0cc", "d84a68").glow(), M("ffd070", "fff0c0", "e0a040").glow(), M("78c8ff", "d0f0ff", "4898e0").glow()
    white = M("fff6e4", "ffffff", "f4dcc0").glow()
    brass = M("a88a5c", "cfb07c", "765e3c").spots("bb9c6a", 0.2, 2)

    def mouth(part, x, y, z, w, h, light, back=False):
        """An opening like that of an organ pipe, with light in it."""
        d = 1 if back else -1
        p.box(part, (x - w / 2 - 1, y - 1, z + d * 0.4 - 0.5), (w + 2, 1, 1), quartz)
        p.box(part, (x - w / 2, y, z + d * 0.2 - 0.5), (w, h, 1), hole)
        p.box(part, (x - w / 2 + 0.5, y + h - 1, z + d * 0.45 - 0.5), (w - 1, 1, 1), light)
        p.box(part, (x - w / 2 - 1, y + h, z + d * 0.8 - 0.5), (w + 2, 1, 1), brass)

    p.part("body", (0, 24, 0), (0, 0, 0), None)
    # ---- the skirt: two rings of pipes of different length, she floats a little over the ground ----
    p.part("skirt", (0, -26, 0), (0, 0, 0), "body", ("nod", 0, 0.3))
    p.box("skirt", (-6, -4, -5), (12, 8, 10), quartz)
    p.box("skirt", (-7, 3, -6), (14, 2, 12), brass)
    for n in range(12):
        a = star(n, 12)
        long = (24, 18, 21, 16, 22, 19, 23, 17, 21, 15, 22, 18)[n]
        s = p.part(f"pipe{n}", (math.sin(a) * 7.5, 1, -math.cos(a) * 6.5), (-0.24, -a, 0), "skirt", ("flap", n * PI / 3, 0.05))
        p.box(s, (-2, 0, -2), (4, long, 4), pipe)
        p.box(s, (-2.5, long - 2, -2.5), (5, 1, 5), brass)
        p.box(s, (-1, long, -1), (2, 1, 2), (red, gold, blue)[n % 3])
        if n % 2 == 0:
            p.box(s, (-1, 5, -2.4), (2, 3, 1), hole)
            p.box(s, (-1, 7, -2.6), (2, 1, 1), (red, gold, blue)[n // 2 % 3])
    for n in range(8):
        a = star(n, 8, 0.5)
        s = p.part(f"inner{n}", (math.sin(a) * 4, 2, -math.cos(a) * 4), (-0.08, -a, 0), "skirt")
        p.box(s, (-1.5, 0, -1.5), (3, 17 + n * 3 % 8, 3), shade)

    # ---- the waist, thin, with a core of light ----
    p.part("chest", (0, -29, 0), (0, 0, 0), "body", ("nod", 0.6, 0.35))
    p.box("chest", (-3, -9, -2.5), (6, 9, 5), shade)
    p.part("core", (0, -5, 0), (0, 0, 0), "chest", ("pulse", 0, 0.12))
    p.box("core", (-2, -4, -4), (4, 7, 8), white)
    for x in (-4, -1, 2):
        p.box("chest", (x, -9, -3.6), (2, 9, 2), pipe)
        p.box("chest", (x, -9, 2), (2, 9, 2), pipe)
    # ---- the chest: a row of pipes, and two of the mouths ----
    p.box("chest", (-8, -20, -4), (16, 11, 8), quartz)
    p.box("chest", (-9, -22, -4.6), (18, 3, 9), pipe)
    p.box("chest", (-8.5, -10, -4.5), (17, 1, 9), brass)
    for n, x in enumerate((-8, -5, 3, 6)):
        p.box("chest", (x, -20, -5.4), (2, 10 - (n in (1, 2)) * 2, 2), pipe)
        p.box("chest", (x + 0.5, -13, -5.6), (1, 2, 1), (red, blue, gold, red)[n])
    mouth("chest", 0, -18, -4.4, 4, 6, gold)
    mouth("chest", 0, -18, 4.4, 4, 6, blue, True)
    # Behind her the long pipes stand like a fan.
    p.part("organ", (0, -17, 4), (-0.12, 0, 0), "chest", ("nod", 1, 0.3))
    for n, x in enumerate((-12, -8, -4, 0, 4, 8, 12)):
        long = (12, 17, 23, 27, 22, 18, 13)[n]
        s = p.part(f"organ{n}", (x * 0.62, 0, 1), (0, 0, x * 0.045), "organ", ("flap", n, 0.03))
        p.box(s, (-1.5, -long, -1.5), (3, long + 5, 3), pipe)
        p.box(s, (-2, -long - 1, -2), (4, 1, 4), quartz)
        p.box(s, (-1, -long - 1.4, -1), (2, 1, 2), hole)
        p.box(s, (-1, -long + 4, -1.9), (2, 3, 1), hole)
        p.box(s, (-1, -long + 6, -2.1), (2, 1, 1), (red, gold, blue)[n % 3])
    # ---- no face: a smooth stone, split down the middle, with a ring of small pipes ----
    p.part("head", (0, -21, -0.5), (0, 0, 0), "chest", ("look", 0, 1))
    p.box("head", (-2, -3, -2), (4, 4, 4), shade)
    p.box("head", (-4, -13, -4), (8, 10, 8), quartz)
    p.box("head", (-3, -15, -3), (6, 2, 6), quartz)
    p.box("head", (-3, -4, -4.6), (6, 2, 1), pipe)
    p.box("head", (-0.5, -14, -4.3), (1, 9, 1), hole)
    p.box("head", (-0.5, -10, -4.5), (1, 3, 1), white)
    p.part("crown", (0, -13, 0), (0, 0, 0), "head", ("spin_y", 0, 0.012))
    for n in range(9):
        a = star(n, 9)
        s = p.part(f"crown{n}", (math.sin(a) * 5.5, 0, -math.cos(a) * 5.5), (-0.2, -a, 0), "crown")
        p.box(s, (-1, -4 - n * 4 % 6, -1), (2, 6 + n * 4 % 6, 2), pipe)
        p.box(s, (-0.5, -4.5 - n * 4 % 6, -0.5), (1, 1, 1), (red, gold, blue)[n % 3])

    # ---- arms: thin, with a big bell for a hand, a mouth on each shoulder and in each palm ----
    for side, s in SIDES:
        a = p.part("arm_" + side, (s * 10, -19, 0), (0, 0, -s * 0.22), "chest", ("arm", 0 if s < 0 else PI, 0.35))
        p.box(a, (-3.5, -3.5, -3.5), (7, 6, 7), quartz)
        mouth(a, 0, -2.5, -3.6, 3, 3, red if s < 0 else blue)
        p.box(a, (-1.5, 2, -1.5), (3, 13, 3), pipe)
        p.box(a, (-2, 8, -2), (4, 1, 4), brass)
        f = p.part(f"arm_{side}_fore", (0, 15, 0), (-0.35, 0, s * 0.1), a)
        p.box(f, (-1.5, -1, -1.5), (3, 11, 3), pipe)
        p.box(f, (-2.5, 8, -2.5), (5, 3, 5), quartz)
        p.box(f, (-3.5, 11, -3.5), (7, 3, 7), quartz)
        p.box(f, (-4, 14, -4), (8, 1, 8), brass)
        p.box(f, (-2.5, 14.4, -2.5), (5, 1, 5), hole)
        p.box(f, (-1.5, 14.8, -1.5), (3, 1, 3), gold if s < 0 else red)
        for n in range(3):
            c = p.part(f"finger{n}_{side}", (n * 2.4 - 2.4, 14, -3.4), (-0.25, 0, 0), f)
            p.box(c, (-0.5, 0, -0.5), (1, 6 + n % 2, 1), shade)
    # What breaks at half health shows the light inside.
    r = p.part("rage_cracks", (0, 0, 0), (0, 0, 0), "chest", ("pulse", 0, 0.03))
    for x, y, w, h in ((-7, -17, 1, 6), (-6, -13, 3, 1), (5, -19, 1, 5), (3, -15, 3, 1)):
        p.box(r, (x, y, -5.8), (w, h, 1), white)
    p.paint()
    return p


# ---------------------------------------------------------------- animations
WIDE = {"arm_*": "-.3 0 1.35", "arm_*_fore": "-.4 0 .2"}
BENT = {"pos:body": "0 2 0", "chest": ".3 0 0", "head": ".4 0 0", "arm_*": "-.3 0 -.05", "arm_*_fore": "-.7 0 0"}
SING = plus(WIDE, {"pos:body": "0 -3 0", "chest": "-.18 0 0", "head": "-.4 0 0", "scale:skirt": "1.08 1 1.08", "scale:core": "1.3 1.3 1.3"})
SLUMP = {"pos:body": "0 6 0", "skirt": ".1 0 .12", "chest": ".55 0 .16", "head": ".6 0 .3", "arm_*": "-.5 0 -.1", "arm_*_fore": "-.2 0 0", "scale:core": ".6 .6 .6"}
FALLEN = {"pos:body": "0 12 0", "skirt": ".2 0 .3", "scale:skirt": "1.15 .7 1.15", "chest": "1.1 0 .3", "head": ".8 0 .4", "arm_*": "-.8 0 .5", "arm_*_fore": ".2 0 0", "scale:core": ".2 .2 .2"}
CURLED = {"pos:body": "0 5 0", "chest": ".5 0 0", "head": ".7 0 0", "arm_*": "-.9 0 -.3", "arm_*_fore": "-1.5 0 0", "scale:core": ".4 .4 .4"}
common(B, BENT, SING, SLUMP, {"chest": "-.2 .2 .1", "head": "-.3 .2 .1"}, FALLEN, CURLED, parts=("head", "crown"), ground=None)
# Silence breaks her for longer than others.
add(B, "dazed", 120, ("0", SING), ("5!", plus(SLUMP, {"chest": ".7 0 .3"})), ("12", SLUMP), *shake(SLUMP, 16, 96, 8, ("chest", "head"), 0.05), ("104", SLUMP), ("120", {}), glow="0 3 | 5 .2 | 100 .3 | 120 1", ground=None)

LEFT = {"chest": "0 .75 0", "arm_l": "-1.4 0 .8", "arm_l_fore": "-.3 0 0", "arm_r": "-.2 0 .4", "body": "0 .25 0"}
CUT = {"chest": ".2 -.7 0", "arm_l": "-1.5 0 -.5", "arm_l_fore": ".3 0 0", "arm_r": ".3 0 .5", "body": "0 -.25 0"}
RIGHT = {"chest": "0 -.75 0", "arm_r": "-1.4 0 .8", "arm_r_fore": "-.3 0 0", "arm_l": "-.2 0 .4", "body": "0 -.25 0"}
CUT2 = {"chest": ".2 .7 0", "arm_r": "-1.5 0 -.5", "arm_r_fore": ".3 0 0", "arm_l": ".3 0 .5", "body": "0 .25 0"}
add(B, "swing", 80, ("0", {}), ("16", LEFT), ("28", plus(LEFT, {"chest": "0 .9 0"})), ("32!", CUT), ("37", CUT), ("50", RIGHT), ("60", plus(RIGHT, {"chest": "0 -.9 0"})), ("64!", CUT2), ("68", CUT2), ("80", {}), glow="0 1 | 16 2 | 32 4 | 48 2 | 64 4 | 80 1", ground=None)
# High: she reaches up and calls the pipes down. Low: she bends and strikes the ground with her bells.
UP = {"pos:body": "0 -4 0", "chest": "-.25 0 0", "head": "-.6 0 0", "arm_*": "-2.6 0 .9", "arm_*_fore": "-.1 0 0", "scale:core": "1.3 1.3 1.3"}
DROP = {"pos:body": "0 2 0", "chest": ".35 0 0", "head": ".2 0 0", "arm_*": "-1.2 0 .3", "arm_*_fore": ".2 0 0"}
STOOP = {"pos:body": "0 3 0", "chest": ".45 0 0", "head": "-.2 0 0", "arm_*": "-1.5 0 .3", "arm_*_fore": "-.9 0 0"}
TAP = {"pos:body": "0 5 0", "chest": ".62 0 0", "head": "-.2 0 0", "arm_*": "-.75 0 .25", "arm_*_fore": ".2 0 0"}
for name, wind, hit in (("high", UP, DROP), ("low", STOOP, TAP)):
    add(B, name, 96, ("0", {}), ("16", wind), ("28", wind), ("32!", hit), ("43", wind), ("48!", hit), ("59", wind), ("64!", hit), ("74", hit), ("96", {}), glow="0 1 | 16 3 | 32 5 | 38 2 | 48 5 | 54 2 | 64 5 | 96 1", ground=None)
DRAW = {"chest": "0 .5 0", "head": "0 -.3 0", "arm_r": "-1.5 0 1.2", "arm_r_fore": "-.2 0 0", "arm_l": "-1.2 0 -.3", "arm_l_fore": "-.8 0 0"}
SWEEP = {"chest": "0 -.5 0", "head": "0 .3 0", "arm_l": "-1.5 0 1.2", "arm_l_fore": "-.2 0 0", "arm_r": "-1.2 0 -.3", "arm_r_fore": "-.8 0 0"}
add(B, "stave", 96, ("0", {}), ("16", DRAW), ("32", SWEEP), ("48", DRAW), ("64", SWEEP), ("76", SING), ("96", {}), glow="0 1 | 16 3 | 48 4 | 76 3 | 96 1", ground=None)
steps = [(f"{t}!", plus(UP if n % 2 else SING, {"chest": f"-.1 {(-1) ** n * 0.3} 0"})) for n, t in enumerate(range(48, 97, 8))]
add(B, "scale", 112, ("0", {}), ("20", BENT), ("40", UP), *steps, ("112", {}), glow="0 1 | 40 3 | 48 5 | 52 3 | 64 5 | 68 3 | 80 5 | 96 5 | 112 1", ground=None)
# The choir: she opens from line to line, and with the last note everything of her stands open.
GROW = lambda k: plus(SING, {"pos:body": f"0 {-3 - 2 * k} 0", "scale:organ": f"{1 + 0.12 * k} {1 + 0.16 * k} 1", "scale:skirt": f"{1.06 + 0.06 * k} 1 {1.06 + 0.06 * k}", "crown": "0 0 0"})
notes = []
for n, t in enumerate((64, 112, 160, 208)):
    notes += [(f"{t - 14}", plus(GROW(n), BENT, {"pos:body": "0 0 0"})), (f"{t - 2}!", GROW(n + 1))]
add(B, "choir", 208, ("0", {}), ("20", BENT), ("36", SING), *notes[:-1], ("202!", GROW(4)), ("208", {}), glow="0 1 | 40 3 | 62 6 | 72 3 | 110 6 | 120 3 | 158 7 | 168 3 | 202 8 | 208 1", ground=None)
