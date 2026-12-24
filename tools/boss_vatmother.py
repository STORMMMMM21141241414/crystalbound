"""The Vatmother, the Boiling Brood: green slime in the remains of a copper vat. A skull, bones and tools float inside. The lengths are those in VatmotherFight.java."""
import math

from beast_anims import add, common, plus, shake
from beast_models import SIDES
from nether_kit import PI, holes, star
from pal_kit import Mat as M, Pal

B = "vatmother"


def vatmother():
    p = Pal(B)
    slime = M("5fae3a", "8fe05a", "3a7a2a").spots("7cc94c", 0.22, 2).spots("4a9434", 0.2, 3)
    skin = M("74c846", "a4ee6c", "4a9434").spots("8ede58", 0.25, 2).spots("5cae3c", 0.15, 3)
    core = M("c8f880", "f0ffc0", "8ce04c").spots("ecffb4", 0.25, 2).glow()
    bubble = M("b8f474", "e8ffb8", "7cd048").glow()
    copper = M("4f8f7c", "6fb09a", "2f5e54").spots("5fa08a", 0.25, 2).spots("8a5a3c", 0.12, 2).stripes("3c7466", 1, 6)
    rim = M("8f6242", "b47e54", "5e3e2a").spots("5fa08a", 0.3, 2)
    bone, dark = M("e6dcbc", "f8f0d6", "b8aa84").spots("cfc296", 0.15, 2), M("16240f", "1f3314", "0c160a")
    iron, wood = M("8c949c", "b4bcc4", "5c646c"), M("6b4a2e", "87613e", "4a321e").stripes("5a3e26", 1, 3)
    eye = M("ff5a3c", "ffb060", "c02818").glow()

    p.part("body", (0, 24, 0), (0, 0, 0), None)
    # ---- the vat: ten broken staves and a ring of rivets ----
    p.part("base", (0, 0, 0), (0, 0, 0), "body")
    p.box("base", (-12, -2, -12), (24, 2, 24), rim)
    for n in range(12):
        a = star(n, 12)
        tall = (5, 9, 14, 17, 11, 8, 15, 10, 16, 13, 12, 6)[n]
        s = p.part(f"stave{n}", (math.sin(a) * 14.5, 0, -math.cos(a) * 14.5), (0.12, -a, 0), "base")
        p.box(s, (-4, -tall, -1), (8, tall, 2), copper)
        p.box(s, (-4, -4, -1.6), (8, 2, 3), rim)
        if tall > 9:
            p.box(s, (-3.5 + n % 3 * 2, -tall - 3, -1), (3, 3, 2), copper)
            p.box(s, (-4, -10, -1.6), (8, 1, 3), rim)
    p.box("base", (-11, -11, -11), (22, 9, 22), slime)
    # Runs over the edge and out through the gaps.
    for n in range(7):
        a = star(n, 7, 0.4)
        r = 15.5 if n % 2 else 13.5
        d = p.part(f"drip{n}", (math.sin(a) * r, 0, -math.cos(a) * r), (0, -a, 0), "base", ("pulse", n, 0.08))
        p.box(d, (-2.5, -2 - n % 3, -2), (5, 2 + n % 3, 6), skin)

    # ---- the mass ----
    p.part("belly", (0, -10, 0), (0, 0, 0), "body", ("pulse", 0, 0.05))
    p.box("belly", (-14, -15, -13), (28, 15, 26), skin)
    p.box("belly", (-10, -11, -9), (20, 11, 19), slime)
    p.box("belly", (-16, -11, -8), (32, 8, 16), skin)
    p.box("belly", (-9, -12, -15), (18, 9, 30), skin)
    p.part("dome", (0, -14, 0), (0, 0, 0), "belly", ("pulse", 1.2, 0.07))
    p.box("dome", (-11, -9, -10), (22, 9, 20), skin)
    p.box("dome", (-7, -14, -6), (14, 6, 13), skin)
    p.box("dome", (-3, -17, -2), (7, 4, 6), skin)
    p.part("heart", (0, -4, 3), (0, 0, 0), "belly", ("pulse", 2, 0.25))
    p.box("heart", (-4, -4, -3), (8, 8, 7), core)
    # Boils on the outside.
    for n, (x, y, z, s) in enumerate(((-12, -21, -6, 4), (10, -24, -7, 3), (13, -18, 5, 5), (-9, -27, 4, 3), (4, -31, -3, 3), (-15, -8, 8, 4), (15, -7, -7, 3), (-4, -14, -15, 3))):
        b = p.part(f"boil{n}", (x, y + 10, z), (0.3 * n, 0.5 * n, 0), "belly", ("pulse", n * 1.7, 0.35))
        p.box(b, (-s / 2, -s / 2, -s / 2), (s, s, s), bubble)
    # ---- what floats inside ----
    # Moves with the skull in the poses that all bosses have.
    p.part("head", (0, 0, 0), (0, 0, 0), "belly")
    p.part("skull", (0, -8, -9), (0.12, 0, 0.1), "head", ("nod", 0.5, 1.2))
    p.box("skull", (-5, -6, -5), (10, 7, 9), bone)
    p.box("skull", (-4, 1, -5), (8, 2, 7), bone)
    p.box("skull", (-4.2, -3.5, -5.4), (3, 3, 1), dark)
    p.box("skull", (1.2, -3.5, -5.4), (3, 3, 1), dark)
    p.box("skull", (-3.2, -2.6, -5.8), (1, 1, 1), eye)
    p.box("skull", (2.2, -2.6, -5.8), (1, 1, 1), eye)
    p.box("skull", (-0.5, 0, -5.4), (1, 1, 1), dark)
    p.part("jaw", (0, 2, -1), (0.2, 0, 0), "skull")
    p.box("jaw", (-3.5, 1, -4), (7, 2, 6), bone)
    for x in (-2.8, -0.8, 1.2):
        p.box("jaw", (x, 0.2, -3.9), (1, 1, 1), bone)
    # Two horns, or everybody would take it for that of a person.
    for side, s in SIDES:
        h = p.part("horn_" + side, (s * 4.5, -5, -1), (-0.3, 0, s * 0.7), "skull")
        p.box(h, (-1.5, -5, -1.5), (3, 5, 3), bone)
        p.box(h, (-1 + s * 0.6, -9, -1), (2, 4, 2), bone)
    r = p.part("ribs", (8, -2, 2), (0.5, 0.4, 0.8), "belly", ("nod", 2, 0.9))
    p.box(r, (-1, -7, -1), (2, 13, 2), bone)
    for y in (-6, -3, 0, 3):
        p.box(r, (-4, y, -3), (8, 1, 1), bone)
        p.box(r, (-4, y, -3), (1, 1, 5), bone)
        p.box(r, (3, y, -3), (1, 1, 5), bone)
    s = p.part("sword", (-9, -17, 3), (-0.5, 0.4, -0.5), "belly", ("nod", 1, 0.6))
    p.box(s, (-1, -16, -0.5), (2, 17, 1), iron)
    p.box(s, (-3, 1, -1), (6, 1, 2), rim)
    p.box(s, (-0.5, 2, -0.5), (1, 4, 1), wood)
    k = p.part("ladle", (7, -20, 4), (-0.35, 0, 0.45), "belly", ("nod", 3, 0.6))
    p.box(k, (-0.5, -17, -0.5), (1, 18, 1), wood)
    p.box(k, (-2.5, -21, -2.5), (5, 4, 5), copper)
    p.box(k, (-1.5, -21.4, -1.5), (3, 1, 3), bubble)
    g = p.part("wheel", (-12, -4, 11), (0.4, 0.8, 0.3), "belly", ("nod", 4, 0.8))
    p.box(g, (-4, -4, -0.5), (8, 1, 1), rim)
    p.box(g, (-4, 3, -0.5), (8, 1, 1), rim)
    p.box(g, (-4, -3, -0.5), (1, 6, 1), rim)
    p.box(g, (3, -3, -0.5), (1, 6, 1), rim)
    p.box(g, (-3, -0.5, -0.4), (6, 1, 1), rim)

    # ---- two arms of slime with bones as fingers ----
    for side, s in SIDES:
        a = p.part("arm_" + side, (s * 13, -11, -3), (-0.35, 0, -s * 0.75), "belly", ("arm", 0 if s < 0 else PI, 0.5))
        p.box(a, (-4, -3, -4), (8, 14, 8), skin)
        f = p.part(f"arm_{side}_fore", (0, 10, 0), (-0.8, 0, s * 0.35), a)
        p.box(f, (-3.5, -1, -3.5), (7, 11, 7), slime)
        p.box(f, (-5, 8, -5), (10, 7, 9), skin)
        for n, x in enumerate((-3.4, 0, 3.4)):
            c = p.part(f"claw{n}_{side}", (x, 14, -2), (-0.25, 0, -x * 0.08), f)
            p.box(c, (-1, 0, -1), (2, 5, 2), bone)
            p.box(c, (-0.5, 5, -0.5), (1, 2, 1), bone)

    p.paint()
    # A wide window before the skull, and small openings everywhere else.
    holes(p, ("belly", "dome"), 0.2, 3)
    img, shine = p.texture.load(), p.glow_texture.load()
    for b in p.boxes:
        if b["part"] == "belly" and b["size"] in ((28, 15, 26), (18, 9, 30), (20, 11, 19)):
            for face, u, v, w, h, _ in p.faces(b):
                if face == "front":
                    for i in range(2, w - 2):
                        for j in range(1, h - 1):
                            if ((i - w / 2 + 0.5) / 7.6) ** 2 + ((j - h / 2 + 0.5) / (h / 2 + 0.6)) ** 2 < 1 + 0.18 * math.sin(i * 1.9 + j):
                                img[u + i, v + j] = shine[u + i, v + j] = (0, 0, 0, 0)
    return p


# ---------------------------------------------------------------- animations
ARMS = lambda x, out, fore=0.0: {"arm_*": f"{x} 0 {out}", "arm_*_fore": f"{fore} 0 0"}
WIDE = lambda w, h: {"scale:body": f"{w} {h} {w}"}
LOW = plus(WIDE(1.14, 0.78), ARMS(0.2, 0.3, 0.2), {"skull": ".2 0 0"})
HIGH = plus(WIDE(0.9, 1.16), ARMS(0.1, 1.9, -0.3), {"skull": "-.4 0 0", "jaw": ".7 0 0", "scale:dome": ".9 1.3 .9", "scale:heart": "1.6 1.6 1.6"})
SLUMP = plus(WIDE(1.22, 0.62), ARMS(0.6, 0.7, 0.5), {"skull": ".5 0 .3", "jaw": ".5 0 0", "scale:dome": "1.15 .6 1.15"})
common(B, LOW, HIGH, SLUMP, plus(WIDE(1.08, 0.9), ARMS(-0.3, 0.6), {"skull": "-.3 .3 .2"}), plus(WIDE(1.45, 0.3), ARMS(0.9, 1.1, 0.6), {"skull": "1.1 .3 .4", "jaw": ".9 0 0", "scale:dome": "1.2 .3 1.2"}),
       plus(WIDE(0.92, 0.42), ARMS(1.2, -0.3, 0.9), {"scale:dome": ".7 .3 .7", "scale:heart": ".4 .4 .4"}), parts=("skull", "belly"), ground=None, sink=6)

REAR = plus(WIDE(0.84, 1.3), {"body": "-.3 0 0", "arm_*": "-2.2 0 .5", "arm_*_fore": "-.5 0 0", "jaw": ".5 0 0"})
SPLAT = plus(WIDE(1.24, 0.66), {"body": ".34 0 0", "pos:body": "0 0 -10", "arm_*": "-1.0 0 .5", "arm_*_fore": ".5 0 0", "skull": ".3 0 0"})
add(B, "slam", 66, ("0", {}), ("14", LOW), ("25", REAR), ("29", plus(REAR, {"body": "-.36 0 0"})), ("32!", SPLAT), ("36", plus(SPLAT, WIDE(1.14, 0.8))), ("44", SPLAT), ("66", {}), glow="0 1 | 25 2.5 | 32 4.5 | 44 1.5 | 66 1", ground=None)
WIND = plus(WIDE(1.05, 0.95), {"body": "0 -.8 0", "arm_r": "-1.0 0 1.5", "arm_r_fore": "-.4 0 0", "arm_l": ".3 0 -.3"})
PASS = plus(WIDE(1.08, 0.92), {"body": "0 .95 0", "arm_r": "-1.5 0 .5", "arm_r_fore": ".5 0 0", "arm_l": ".5 0 -.6"})
add(B, "lash", 64, ("0", {}), ("14", WIND), ("25", plus(WIND, {"body": "0 -.95 0"})), ("36~", PASS), ("44", PASS), ("64", {}), glow="0 1 | 25 2.5 | 34 3.5 | 64 1", ground=None)
SWELL = plus(WIDE(1.02, 1.05), ARMS(-0.3, 0.6), {"scale:dome": "1.25 1.35 1.25", "jaw": ".3 0 0"})
PUFF = plus(WIDE(1.1, 0.86), ARMS(0.2, 0.8), {"scale:dome": ".8 .7 .8", "jaw": ".9 0 0", "skull": "-.3 0 0"})
add(B, "spew", 80, ("0", {}), ("18", SWELL), ("22!", PUFF), ("27", SWELL), ("30!", PUFF), ("35", SWELL), ("38!", PUFF), ("43", SWELL), ("46!", PUFF), ("56", PUFF), ("80", {}), glow="0 1 | 18 3 | 22 4.5 | 27 2 | 30 4.5 | 35 2 | 38 4.5 | 43 2 | 46 4.5 | 80 1", ground=None)
OPEN = plus(WIDE(1.1, 1.1), {"skull": "-.5 0 0", "jaw": "1.1 0 0", "arm_*": ".1 0 1.7", "arm_*_fore": "-.8 0 0", "scale:heart": "1.8 1.8 1.8"})
FULL = plus(WIDE(1.26, 1.12), {"arm_*": "-.2 0 1.1", "scale:dome": "1.2 1.1 1.2"})
add(B, "swallow", 116, ("0", {}), ("16", OPEN), *shake(OPEN, 19, 55, parts=("belly", "skull")), ("60!", FULL), ("70", FULL), ("74!", PUFF), ("80!", PUFF), ("83", FULL), ("86!", PUFF), ("89", FULL), ("92!", PUFF), ("95", FULL), ("98!", PUFF), ("116", {}),
    glow="0 1 | 16 3 | 58 4.5 | 70 1.5 | 74 4 | 98 4 | 116 1", ground=None)
PRESS = plus(WIDE(1.22, 0.74), ARMS(0.5, 0.5, 0.3), {"scale:dome": ".9 .7 .9"})
add(B, "flood", 96, ("0", {}), ("18", SWELL), ("30", plus(SWELL, WIDE(1.0, 1.2))), ("44!", PRESS), *shake(PRESS, 47, 68, parts=("belly", "dome")), ("96", {}), glow="0 1 | 30 3 | 44 5 | 68 3 | 96 1", ground=None)
SMALL = {"scale:body": ".42 .42 .42", "jaw": ".4 0 0", "arm_*": ".6 0 .2"}
hops = [(str(t), {**SMALL, "scale:body": ".46 .36 .46" if n % 2 else ".38 .5 .38", "pos:body": "0 0 0" if n % 2 else "0 -4 0"}) for n, t in enumerate(range(46, 226, 9))]
add(B, "split", 300, ("0", {}), ("16", LOW), *shake(HIGH, 19, 31, parts=("belly", "dome", "skull"), amount=0.12), ("34!", {"scale:body": "1.5 .2 1.5"}), ("40", SMALL), *hops, ("232", SMALL), ("258", plus(SMALL, {"scale:body": ".6 .5 .6"})),
    ("266!", plus(HIGH, WIDE(0.9, 1.4))), ("276", plus(HIGH, WIDE(0.94, 1.3))), ("280!", SPLAT | {"body": "0 0 0", "pos:body": "0 0 0"}), ("300", {}), glow="0 1 | 30 5 | 40 2 | 226 2 | 258 4 | 266 6 | 280 4 | 300 1", ground=None)
