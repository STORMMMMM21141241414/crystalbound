"""Morthane, the Withered Huntsman: thin, in a cloak of dead leaves, with a crown of thorns and a bow as long as he is. The lengths are those in MorthaneFight.java."""
import math

from beast_anims import add, common, plus, shake
from beast_models import SIDES
from boss_models import stand
from nether_kit import PI, star
from pal_kit import Mat as M, Pal

B = "morthane"


def morthane():
    p = Pal(B)
    hide = M("4a3a2e", "634f3e", "30251d").spots("56442f", 0.15, 2).stripes("3f3127", 1, 5)
    bark = M("38302a", "4d433a", "241e1a").stripes("2d2621", 1, 3).spots("4a4038", 0.1, 2)
    leaf = M("8a4a24", "b46a34", "5c2e18").spots("a85c2c", 0.25, 2).spots("6c3a1e", 0.25, 2)
    red = M("7a2a20", "a4402c", "4e1a16").spots("96382a", 0.25, 2).spots("5c2018", 0.2, 2)
    dry = M("a8783c", "ce9c56", "76522a").spots("bc8a48", 0.2, 2).spots("8c6030", 0.2, 2)
    thorn = M("2c2028", "44323e", "1a1218").stripes("382832", 1, 3)
    bone = M("d8cdb4", "eee6d2", "aa9e84").spots("c4b89c", 0.15, 2)
    dark = M("171113", "221a1c", "0e0a0b")
    eye = M("ff6a34", "ffd08c", "d03c18").glow()
    vein = M("d8441f", "ff8c4c", "9c2c14").glow()

    p.part("body", (0, 0, 0), (0, 0, 0), None, ("nod", 0, 0.15))
    # ---- long legs ----
    for side, s in SIDES:
        g = p.part("leg_" + side, (s * 3.2, 0, 0), (-0.12, s * 0.12, -s * 0.05), "body", ("leg", 0 if s < 0 else PI, 0.7))
        p.box(g, (-2.5, -1, -2.5), (5, 12, 5), hide)
        p.box(g, (-3, 2, -3), (6, 2, 6), bark)
        p.box(g, (-3.4 if s < 0 else 2.4, 4, -2), (1, 5, 3), dry)
        h = p.part(f"leg_{side}_shin", (0, 11, 0), (0.24, 0, 0), g)
        p.box(h, (-2, -1, -2), (4, 13, 4), bark)
        p.box(h, (-2.5, -2, -2.8), (5, 4, 3), bone)
        p.box(h, (-2.5, 6, -2.5), (5, 1, 5), dry)
        f = p.part(f"leg_{side}_foot", (0, 12, 0), (-0.12, 0, 0), h)
        p.box(f, (-2.5, -1, -5), (5, 2, 7), hide)
        for n in range(2):
            p.box(f, (-2 + n * 2.6, 0, -7), (1, 1, 2), bone)
    # ---- the body: ribs of wood around nothing ----
    p.part("waist", (0, 1, 0), (0.06, 0, 0), "body", ("nod", 0, 0.3))
    p.box("waist", (-4, -4, -2.5), (8, 6, 5), hide)
    p.box("waist", (-5, -1, -3), (10, 2, 6), bark)
    p.box("waist", (-1.5, -1.5, -3.8), (3, 3, 1), bone)
    for n in range(9):
        a = star(n, 9)
        s = p.part(f"tasset{n}", (math.sin(a) * 4.8, 0, -math.cos(a) * 3.2), (-0.16, -a, 0), "waist", ("flap", n, 0.1))
        long = (6, 9, 7, 11, 8, 10, 7, 11, 8)[n]
        p.box(s, (-2, 0, -0.5), (4, long, 1), (leaf, red, dry)[n % 3])
        p.box(s, (-1, long, -0.5), (2, 2, 1), (leaf, red, dry)[n % 3])
    p.part("chest", (0, -4, 0), (0.12, 0, 0), "waist", ("nod", 0.5, 0.4))
    p.box("chest", (-1.5, -15, 0), (3, 16, 3), bark)
    p.box("chest", (-5, -14, -4), (10, 2, 7), hide)
    for n, y in enumerate((-11, -8, -5, -2)):
        w = 10 - n
        p.box("chest", (-w / 2, y, -4), (w, 1, 1), bone)
        for x in (-w / 2, w / 2 - 1):
            p.box("chest", (x, y, -3), (1, 1, 5), bone)
    p.part("ember", (0, -7, -1), (0, 0, 0), "chest", ("pulse", 0, 0.2))
    p.box("ember", (-2, -3, -1.5), (4, 5, 3), vein)
    p.box("chest", (-7, -17, -3.5), (14, 4, 7), bark)
    # A strap with teeth of what he hunted.
    for n in range(5):
        p.box("chest", (-5 + n * 2.2, -13 + n * 2.4, -4.8), (1, 3, 1), bone if n % 2 else dry)
    # ---- the cloak: three layers of leaves over the shoulders and down the back ----
    p.part("cloak", (0, -16, 2.5), (0.1, 0, 0), "chest", ("flap", 0, 0.08))
    for row, (y, long, wide) in enumerate(((0, 13, 6), (9, 13, 6), (19, 12, 5))):
        q = p.part(f"cloak{row}", (0, y, 0.5 + row * 0.6), (0.07, 0, 0), "cloak", ("flap", row * 0.8, 0.1))
        for n in range(wide):
            x = (n - (wide - 1) / 2) * 3.1
            s = p.part(f"leaf{row}_{n}", (x, 0, abs(x) * -0.12), (0.05, 0, -x * 0.02), q, ("flap", n + row, 0.07))
            m = (leaf, red, dry, leaf)[(n * 2 + row) % 4]
            down = long + (n * 5 + row * 3) % 4
            p.box(s, (-2, 0, -0.5), (4, down, 1), m)
            p.box(s, (-1, down, -0.5), (2, 2, 1), m)
    for side, s in SIDES:
        for n in range(4):
            k = p.part(f"mantle{n}_{side}", (s * (4 + n * 1.6), -17.5 + n * 0.5, (-3, 0, 3, 1)[n]), (0, 0, -s * (0.55 + 0.12 * n)), "chest", ("flap", n, 0.05))
            p.box(k, (-2, 0, -2.5), (4, 7, 5), (red, leaf, dry, red)[n])
    # ---- the skull of a stag in a hood, and the crown ----
    p.part("head", (0, -17, -1), (0, 0, 0), "chest", ("look", 0, 1))
    p.box("head", (-1.5, -3, -1.5), (3, 4, 3), bark)
    p.box("head", (-3.5, -10, -3), (7, 7, 7), dark)
    p.box("head", (-3, -9.5, -4), (6, 4, 2), bone)
    p.box("head", (-2, -7, -7), (4, 3, 5), bone)
    p.box("head", (-1.5, -4.5, -6.5), (3, 1, 4), bone)
    for s in (-1, 1):
        p.box("head", (s * 1.8 - 1, -8, -4.3), (2, 2, 1), dark)
        p.box("head", (s * 1.8 - 0.5, -7.5, -4.6), (1, 1, 1), eye)
    p.box("head", (-4.5, -11, -3.5), (9, 2, 8), leaf)
    p.box("head", (-4.5, -9, -2.5), (1, 7, 6), red)
    p.box("head", (3.5, -9, -2.5), (1, 7, 6), leaf)
    p.box("head", (-4, -9, 3.5), (8, 8, 1), leaf)
    for n in range(9):
        a = star(n, 9, 0.5)
        t = p.part(f"thorn{n}", (math.sin(a) * 4, -10.5, 0.3 - math.cos(a) * 4), (0.42, -a, 0.14 * (-1) ** n), "head")
        long = (7, 5, 9, 6, 8, 5, 8, 6, 9)[n]
        p.box(t, (-1, -long, -1), (2, long + 1, 2), thorn)
        p.box(t, (-0.5, -long - 3, -0.5), (1, 3, 1), thorn)
        p.box(t, (0.8, -long * 0.6, -0.5), (2, 1, 1), thorn)
    # ---- arms, longer than they should be ----
    for side, s in SIDES:
        a = p.part("arm_" + side, (s * 7.5, -15, 0), (0.05, 0, -s * 0.12), "chest", ("arm", 0 if s < 0 else PI, 0.6))
        p.box(a, (-1.5, -1.5, -1.5), (3, 13, 3), hide)
        p.box(a, (-2, 4, -2), (4, 2, 4), bark)
        f = p.part(f"arm_{side}_fore", (0, 11, 0), (-0.3, 0, 0), a)
        p.box(f, (-1.5, -1, -1.5), (3, 11, 3), bark)
        p.box(f, (-2, 2, -2), (4, 5, 4), hide)
        p.box(f, (-2, 9, -2), (4, 3, 4), hide)
        for n in range(3):
            c = p.part(f"finger{n}_{side}", (n * 1.4 - 1.4, 12, -1), (-0.3, 0, 0), f)
            p.box(c, (-0.5, 0, -0.5), (1, 4, 1), bone)
    # The bow stands across the left hand, the string is of light.
    w = p.part("bow", (0, 11, -1), (PI / 2 + 0.25, 0, 0), "arm_l_fore")
    p.box(w, (-1, -4, -1), (2, 8, 2), bark)
    for up in (-1, 1):
        b = p.part(f"bow{up + 1}", (0, up * 3.5, 0), (up * -0.35, 0, 0), w)
        p.box(b, (-1, -9 if up < 0 else 0, -1), (2, 9, 2), thorn)
        c = p.part(f"tip{up + 1}", (0, up * 8.5, 0), (up * 0.75, 0, 0), b)
        p.box(c, (-0.5, -8 if up < 0 else 0, -0.5), (1, 8, 1), thorn)
        p.box(c, (-1, -4 if up < 0 else 3, -1), (2, 1, 2), dry)
        p.box(b, (0.8, up * 5 - 0.5, -0.5), (2, 1, 1), thorn)
    s = p.part("string", (0, 0, 2.2), (0, 0, 0), w)
    p.box(s, (-0.5, -15, -0.5), (1, 30, 1), bone)
    # In the right hand the knife that he stabs with.
    k = p.part("knife", (0, 11, -1), (-1.35, 0, 0), "arm_r_fore")
    p.box(k, (-0.5, -1, -1), (1, 4, 2), bark)
    p.box(k, (-1, 3, -1.5), (2, 1, 3), dry)
    p.box(k, (-0.5, 4, -1), (1, 11, 2), bone)
    p.box(k, (-0.5, 15, -0.5), (1, 2, 1), vein)
    # Arrows on his back.
    q = p.part("quiver", (3, -14, 4), (0.15, 0, 0.45), "chest")
    p.box(q, (-2, -3, -1.5), (4, 13, 4), hide)
    for n, (x, z) in enumerate(((-1.5, -1), (0.5, 0.5), (-0.5, 1), (1, -1))):
        p.box(q, (x, -9 - n % 2, z), (1, 7, 1), bark)
        p.box(q, (x - 0.5, -11 - n % 2, z), (2, 3, 1), (red, dry)[n % 2])
    r = p.part("rage_veins", (0, 0, 0), (0, 0, 0), "chest", ("pulse", 0, 0.03))
    for x, y, h in ((-3, -17.3, 4), (4, -16.4, 3), (0, -17.6, 3)):
        p.box(r, (x, y, -4.0), (1, h, 1), vein)
    stand(p)
    p.paint()
    return p


# ---------------------------------------------------------------- animations
CROUCH = {"leg_r": "-.75 0 .1", "leg_l": "-.35 0 .1", "leg_*_shin": ".95 0 0", "leg_*_foot": "-.35 0 0", "waist": ".35 0 0", "chest": ".25 0 0", "head": "-.5 0 0"}
AIM = {"body": "0 .9 0", "chest": "-.1 .35 0", "head": "0 -1.15 0", "arm_l": "-1.5 0 .1", "arm_l_fore": ".3 0 0", "arm_r": "-1.45 .7 .5", "arm_r_fore": "-1.7 0 0", "string": "0 0 0", "leg_l": "-.3 0 .1", "leg_r": ".25 0 .1"}
LOOSE = plus(AIM, {"arm_r": "-1.2 .2 1.1", "arm_r_fore": "-.4 0 0", "chest": "-.2 .3 0"})
CALL = {"waist": "-.15 0 0", "chest": "-.25 0 0", "head": "-.7 0 0", "arm_r": "-.3 0 1.5", "arm_r_fore": "-.4 0 0", "arm_l": "-2.4 0 .4", "leg_r": ".1 0 .1", "leg_l": "-.15 0 .1", "cloak": ".3 0 0"}
SLUMP = {"leg_r": "-1.0 0 .1", "leg_l": ".5 0 .1", "leg_r_shin": "1.1 0 0", "leg_l_shin": "1.1 0 0", "leg_r_foot": "-.2 0 0", "leg_l_foot": "-.9 0 0", "waist": ".4 0 0", "chest": ".45 0 .1", "head": ".5 0 .2", "arm_r": "-.9 0 .1", "arm_l": "-.7 0 .2", "arm_*_fore": "-.4 0 0"}
FALLEN = {"body": "1.35 0 0", "waist": ".1 0 0", "chest": "-.05 0 .1", "head": "-.3 .5 0", "arm_r": "-2.6 0 .4", "arm_l": "-2.2 0 .9", "leg_*": "-.1 0 .1", "leg_*_shin": ".3 0 0", "cloak": "-.15 0 0"}
CURLED = {"leg_*": "-1.6 0 .1", "leg_*_shin": "2.1 0 0", "waist": ".6 0 0", "chest": ".6 0 0", "head": ".6 0 0", "arm_*": "-.8 0 -.1", "arm_*_fore": "-1.4 0 0", "scale:ember": ".3 .3 .3"}
common(B, CROUCH, CALL, SLUMP, {"chest": "-.2 .3 .1", "head": "-.2 .3 0"}, FALLEN, CURLED)

add(B, "shot", 84, ("0", {}), ("14", plus(CROUCH, {"body": "0 .5 0"})), ("30", AIM), ("44", plus(AIM, {"arm_r": "-1.45 .8 .75", "chest": "-.1 .42 0"})), ("48!", LOOSE), ("56", LOOSE), ("84", {}), glow="0 1 | 26 1 | 30 6 | 36 3 | 46 5 | 50 1 | 84 1")
BACK = {"body": "0 .4 0", "chest": "0 .5 0", "head": "0 -.8 0", "arm_r": ".6 0 .5", "arm_r_fore": "-1.6 0 0", "arm_l": "-.7 0 .3", "leg_l": "-.5 0 .05", "leg_l_shin": ".5 0 0", "leg_r": ".45 0 .05"}
STAB = {"body": "0 -.25 0", "pos:body": "0 0 -6", "waist": ".3 0 0", "chest": ".1 -.55 0", "head": "-.3 .7 0", "arm_r": "-1.5 0 .1", "arm_r_fore": ".25 0 0", "arm_l": ".5 0 .5", "leg_r": "-.8 0 .05", "leg_r_shin": ".75 0 0", "leg_l": ".65 0 .05", "leg_l_shin": ".2 0 0"}
add(B, "stab", 62, ("0", {}), ("14", BACK), ("25", plus(BACK, {"arm_r": ".9 0 .5"})), ("28!", STAB), ("33", STAB), ("42", BACK), ("46!", STAB), ("50", STAB), ("62", {}), glow="0 1 | 14 2 | 28 4 | 40 2 | 46 4 | 62 1")
THROW = {"body": "0 -.2 0", "chest": ".3 -.4 0", "head": "-.3 .4 0", "arm_r": "-1.1 0 .6", "arm_r_fore": ".2 0 0", "arm_l": ".3 0 .5", "leg_r": "-.4 0 .1", "leg_r_shin": ".5 0 0", "leg_l": ".3 0 .1"}
add(B, "traps", 66, ("0", {}), ("16", plus(BACK, {"arm_r": "-2.4 0 .5", "arm_r_fore": "-.7 0 0"})), ("26!", THROW), ("38", CROUCH), ("46", CROUCH), ("66", {}), glow="0 1 | 16 2 | 26 4 | 66 1")
WHISTLE = {"chest": "-.2 0 0", "head": "-.3 0 0", "arm_r": "-1.2 0 -.35", "arm_r_fore": "-2.0 0 0", "arm_l": "-.3 0 .4"}
POINT = {"chest": ".1 -.3 0", "head": "0 .3 0", "arm_r": "-1.5 0 .1", "arm_r_fore": ".25 0 0", "arm_l": ".2 0 .5", "leg_r": "-.3 0 .1", "leg_l": ".25 0 .1"}
add(B, "hounds", 62, ("0", {}), ("16", WHISTLE), ("30", WHISTLE), ("34!", POINT), ("48", POINT), ("62", {}), glow="0 1 | 22 2 | 26 5 | 34 3 | 62 1")
SKY = {"body": "0 .4 0", "waist": "-.15 0 0", "chest": "-.35 0 0", "head": "-.6 -.3 0", "arm_l": "-2.5 0 .15", "arm_l_fore": ".3 0 0", "arm_r": "-2.2 0 .4", "arm_r_fore": "-1.1 0 0", "leg_l": "-.35 0 .1", "leg_r": ".3 0 .1"}
OFF = plus(SKY, {"arm_r": "-1.5 0 .9", "arm_r_fore": "-.4 0 0"})
add(B, "rain", 96, ("0", {}), ("18", SKY), ("24!", OFF), ("32", SKY), ("36!", OFF), ("44", SKY), ("48!", OFF), ("56", SKY), ("60!", OFF), ("70", OFF), ("96", {}), glow="0 1 | 18 3 | 24 5 | 32 2 | 36 5 | 44 2 | 48 5 | 60 5 | 96 1")
RUN = lambda s: {"waist": ".5 0 0", "chest": ".3 0 0", "head": "-.7 0 0", "cloak": ".7 0 0", "leg_r": f"{-1.0 * s} 0 .05", "leg_l": f"{1.0 * s} 0 .05", "leg_r_shin": f"{.9 - .5 * s} 0 0", "leg_l_shin": f"{.9 + .5 * s} 0 0", "arm_r": ".9 0 .4", "arm_r_fore": "-1.4 0 0", "arm_l": ".6 0 .5"}
stride = [(str(t), RUN((-1) ** n)) for n, t in enumerate(range(182, 208, 5))]
add(B, "hunt", 230, ("0", {}), ("16", CALL), ("30", CALL), ("44", CROUCH), ("160", CROUCH), ("174", plus(CROUCH, {"waist": ".6 0 0"})), *stride, ("210!", plus(STAB, {"pos:body": "0 0 0"})), ("217", plus(STAB, {"pos:body": "0 0 0"})), ("230", {}), glow="0 1 | 16 5 | 40 .3 | 160 .3 | 176 4 | 210 6 | 230 1")
