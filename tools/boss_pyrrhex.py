"""Pyrrhex, the Chained Smith: a giant with a furnace in his chest, four chains, and three weapons that he forges himself. The lengths are those in PyrrhexFight.java."""
import math

from beast_anims import add, common, plus, shake
from beast_models import SIDES
from boss_models import stand
from nether_kit import PI, chain
from pal_kit import Mat as M, Pal

B = "pyrrhex"


def pyrrhex():
    p = Pal(B)
    skin = M("5a3a32", "754c40", "3e2723").spots("684438", 0.2, 2).spots("4a2e28", 0.12, 2)
    basalt = M("3c3a40", "524f58", "28262b").spots("48464e", 0.2, 2).stripes("333138", 1, 5)
    iron = M("5d6168", "7c828a", "3f4248").spots("6c7178", 0.18, 2).spots("4c4f55", 0.12, 2)
    chains = M("8a8f98", "b4bac4", "5e636b").spots("9c5c3c", 0.15, 2)
    rust = M("7a4c34", "9a6444", "573423").spots("8c583c", 0.2, 2).spots("64402c", 0.15, 2)
    brass = M("b07c34", "dcaa58", "7c5420").spots("c28e42", 0.2, 2)
    leather = M("6a4326", "86583a", "4a2d18").stripes("5a3820", 1, 4)
    fire = M("ff8a24", "ffd060", "e85c14").spots("ffb040", 0.3, 2).glow()
    hot = M("ffd878", "fff4c0", "ffa838").glow()
    dark = M("191416", "241d20", "100c0e")
    ash = M("c8beb4", "e4dcd4", "948a82").spots("b4aaa0", 0.2, 2)

    p.part("body", (0, 0, 0), (0, 0, 0), None, ("nod", 0, 0.1))
    # ---- short, heavy legs ----
    for side, s in SIDES:
        g = p.part("leg_" + side, (s * 6, 0, 0), (-0.1, s * 0.14, -s * 0.06), "body", ("leg", 0 if s < 0 else PI, 0.55))
        p.box(g, (-4.5, -2, -4.5), (9, 12, 9), skin)
        p.box(g, (-5, 2, -5), (10, 5, 10), leather)
        h = p.part(f"leg_{side}_shin", (0, 9, 0), (0.18, 0, 0), g)
        p.box(h, (-4, 0, -4), (8, 9, 8), basalt)
        p.box(h, (-4.5, -1, -5), (9, 5, 5), iron)
        p.box(h, (-4.5, 6, -4.5), (9, 2, 9), rust)
        f = p.part(f"leg_{side}_foot", (0, 8, 0), (-0.08, 0, 0), h)
        p.box(f, (-5, -1, -8), (10, 4, 13), basalt)
        p.box(f, (-5.5, 0, -9), (11, 3, 3), iron)
    # ---- the belt and the apron ----
    p.part("waist", (0, 0, 0), (0.05, 0, 0), "body", ("nod", 0, 0.2))
    p.box("waist", (-10, -7, -6), (20, 9, 13), skin)
    p.box("waist", (-11, -3, -7), (22, 4, 15), leather)
    p.box("waist", (-3, -4, -8), (6, 6, 2), brass)
    a = p.part("apron", (0, 1, -7), (-0.08, 0, 0), "waist", ("flap", 0, 0.1))
    p.box(a, (-6, 0, -0.5), (12, 11, 1), leather)
    p.box(a, (-6, 10, -0.8), (12, 1, 1), brass)
    p.box(a, (-4, 3, -1), (3, 3, 1), rust)
    for side, s in SIDES:
        t = p.part("tongs_" + side, (s * 10.5, 0, -2), (0, 0, -s * 0.15), "waist", ("flap", s, 0.1))
        p.box(t, (-0.5, 0, -1), (1, 9, 1), iron)
        p.box(t, (-0.5, 0, 1), (1, 9, 1), iron)
        p.box(t, (-0.5, 9, -1.5), (1, 2, 4), iron)
    # ---- the chest, built around a furnace ----
    p.part("chest", (0, -6, 0), (0.1, 0, 0), "waist", ("nod", 0.5, 0.35))
    p.box("chest", (-13, -20, -8), (26, 21, 16), skin)
    p.box("chest", (-16, -21, -6.5), (32, 10, 13), skin)
    p.box("chest", (-10, -23, -6), (20, 4, 13), basalt)
    # The iron ring that holds the furnace, and its door, bent open.
    p.part("furnace", (0, -9, -8), (0, 0, 0), "chest")
    p.box("furnace", (-9, -9, -2), (18, 3, 4), iron)
    p.box("furnace", (-9, 6, -2), (18, 3, 4), iron)
    p.box("furnace", (-9, -6, -2), (3, 12, 4), iron)
    p.box("furnace", (6, -6, -2), (3, 12, 4), iron)
    for x in (-8.5, 6.5):
        for y in (-8.5, 6.8):
            p.box("furnace", (x, y, -2.6), (2, 2, 1), brass)
    p.box("furnace", (-6, -6, 0.4), (12, 12, 1), dark)
    g = p.part("fire", (0, 5, -0.4), (0, 0, 0), "furnace", ("pulse", 0, 0.14))
    p.box(g, (-5.5, -5, 0), (11, 5, 1), fire)
    p.box(g, (-4, -8, 0.1), (3, 4, 1), fire)
    p.box(g, (0, -9, 0.1), (3, 5, 1), fire)
    p.box(g, (-3, -4, -0.6), (6, 4, 1), hot)
    for x in (-4, -1, 2):
        p.box("furnace", (x + 0.5, -6, -1.6), (1, 12, 1), rust)
    d = p.part("door", (8.5, 0, -2), (0, 1.0, 0), "furnace", ("flap", 1, 0.08))
    p.box(d, (-0.5, -5.5, -0.5), (10, 11, 1), rust)
    p.box(d, (3, -1, -1), (3, 1, 2), iron)
    # Two chimneys in his back, glowing at the top.
    for side, s in SIDES:
        c = p.part("chimney_" + side, (s * 7, -20, 6), (-0.35, 0, s * 0.18), "chest")
        p.box(c, (-3, -12, -3), (6, 16, 6), basalt)
        p.box(c, (-3.5, -14, -3.5), (7, 3, 7), iron)
        p.box(c, (-2, -14.4, -2), (4, 1, 4), fire)
        p.box(c, (-3.5, -5, -3.5), (7, 1, 7), rust)
    # ---- the head: small between the shoulders, a helmet with a slit, a beard of ash ----
    p.part("head", (0, -21, -5), (0.05, 0, 0), "chest", ("look", 0, 1))
    p.box("head", (-5, -10, -5), (10, 10, 10), skin)
    p.box("head", (-5.5, -11, -5.5), (11, 5, 11), iron)
    p.box("head", (-5.5, -6, -5.5), (3, 4, 11), iron)
    p.box("head", (2.5, -6, -5.5), (3, 4, 11), iron)
    p.box("head", (-1, -11.5, -6.2), (2, 8, 2), brass)
    p.box("head", (-3.5, -5.6, -5.2), (7, 2, 1), dark)
    for x in (-3, 1):
        p.box("head", (x, -5.4, -5.5), (2, 1, 1), hot)
    b = p.part("beard", (0, -2.5, -5), (-0.15, 0, 0), "head", ("nod", 1, 0.4))
    p.box(b, (-4.5, -1, -1), (9, 5, 3), ash)
    p.box(b, (-3, 4, -1), (6, 4, 2), ash)
    p.box(b, (-1, 8, -0.8), (2, 2, 1), fire)
    for side, s in SIDES:
        h = p.part("horn_" + side, (s * 5.5, -8, 0), (0, 0, s * 1.0), "head")
        p.box(h, (-1.5, -4, -1.5), (3, 5, 3), basalt)
        h = p.part("hornt_" + side, (0, -3.5, 0), (-0.5, 0, -s * 0.8), h)
        p.box(h, (-1, -5, -1), (2, 5, 2), basalt)
        p.box(h, (-0.5, -6.5, -0.5), (1, 2, 1), fire)
    # ---- arms like tree trunks ----
    for side, s in SIDES:
        a = p.part("arm_" + side, (s * 18, -17, 0), (0.05, 0, -s * 0.18), "chest", ("arm", 0 if s < 0 else PI, 0.5))
        p.box(a, (-5, -5, -5), (10, 9, 10), basalt)
        p.box(a, (-5.5, -6, -5.5), (11, 4, 11), iron)
        for k in (-3, 1.5):
            p.box(a, (k, -7.4, -1), (2, 2, 2), brass)
        p.box(a, (-4, 3, -4), (8, 11, 8), skin)
        f = p.part(f"arm_{side}_fore", (0, 13, 0), (-0.45, 0, 0), a)
        p.box(f, (-4.5, -2, -4.5), (9, 12, 9), skin)
        p.box(f, (-5, 1, -5), (10, 7, 10), rust)
        p.box(f, (-5.5, 3, -5.5), (11, 2, 11), brass)
        p.box(f, (-5, 9, -5), (10, 7, 9), skin)
        for n in range(3):
            c = p.part(f"finger{n}_{side}", (n * 3.2 - 3.2, 15, -2.5), (-0.6, 0, 0), f)
            p.box(c, (-1.4, 0, -1.4), (3, 5, 3), basalt)
        # On each shoulder and each wrist hangs one of his chains.
        chain(p, f"chain{0 if s < 0 else 1}", (s * 6.5, -5, -3), (PI, 0, -s * 0.12), a, 7, chains, 3, ("dangle", s, 0.12))
        chain(p, f"chain{2 if s < 0 else 3}", (s * 6, 5, 0), (PI + 0.45, 0, 0), f, 4, chains, 3, ("dangle", 2 + s, 0.15))
    # ---- what he forges. Only the one that he holds is shown ----
    h = p.part("hammer", (0, 13, -1), (-PI / 2, 0, 0), "arm_r_fore")
    p.box(h, (-1.5, -14, -1.5), (3, 38, 3), leather)
    p.box(h, (-7, 20, -5), (14, 11, 10), iron)
    p.box(h, (-9, 21, -4), (2, 9, 8), basalt)
    p.box(h, (7, 21, -4), (2, 9, 8), basalt)
    p.box(h, (-7.4, 24, -5.4), (15, 3, 11), fire)
    p.box(h, (-2, 31, -2), (4, 2, 4), brass)
    w = p.part("whip", (0, 13, -1), (-PI / 2 + 0.2, 0, 0), "arm_r_fore")
    p.box(w, (-1.5, -4, -1.5), (3, 9, 3), leather)
    last = w
    for n in range(7):
        last = p.part(f"whip{n}", (0, 4.6 if n == 0 else 7, 0), (0.16, 0, 0), last, ("nod", n * 0.7, 1.2))
        p.box(last, (-1.5, 0, -0.5), (3, 7, 1), iron if n % 2 else fire)
        p.box(last, (-0.5, 0, -1.5), (1, 7, 3), iron if n % 2 else fire)
    p.box(last, (-2.5, 6, -2.5), (5, 5, 5), rust)
    b = p.part("bow", (0, 13, -1), (PI / 2, 0, 0), "arm_l_fore")
    p.box(b, (-2, -5, -2), (4, 10, 4), leather)
    for up in (-1, 1):
        c = p.part(f"bow{up + 1}", (0, up * 4.5, 0), (up * -0.4, 0, 0), b)
        p.box(c, (-1.5, -14 if up < 0 else 0, -1.5), (3, 14, 3), iron)
        e = p.part(f"bowtip{up + 1}", (0, up * 13.5, 0), (up * 0.9, 0, 0), c)
        p.box(e, (-1, -9 if up < 0 else 0, -1), (2, 9, 2), brass)
    p.box(b, (-0.5, -22, 5), (1, 44, 1), fire)
    p.box(b, (-0.5, -0.5, -12), (1, 1, 17), hot)
    stand(p)
    p.paint()
    return p


# ---------------------------------------------------------------- animations
SQUAT = {"leg_*": "-.6 0 .15", "leg_*_shin": ".95 0 0", "leg_*_foot": "-.35 0 0", "waist": ".25 0 0", "chest": ".2 0 0", "head": "-.35 0 0", "arm_*": ".3 0 .25", "arm_*_fore": "-.7 0 0"}
SHOUT = {"waist": "-.12 0 0", "chest": "-.28 0 0", "head": "-.5 0 0", "beard": "-.3 0 0", "arm_*": "-.4 0 1.0", "arm_*_fore": "-1.1 0 0", "leg_*": "-.1 0 .2", "scale:fire": "1 1.4 1", "door": "0 .3 0"}
KNEEL = {"leg_r": "-1.0 0 .1", "leg_l": ".5 0 .1", "leg_r_shin": "1.1 0 0", "leg_l_shin": "1.1 0 0", "leg_r_foot": "-.2 0 0", "leg_l_foot": "-.8 0 0", "waist": ".25 0 0", "chest": ".35 0 0", "head": ".45 0 0", "arm_*": "-.7 0 .1", "arm_*_fore": "-.2 0 0", "scale:fire": "1 .5 1"}
FALLEN = {"body": "1.35 0 0", "chest": "-.1 0 0", "head": "-.3 .4 0", "arm_*": "-2.4 0 .6", "arm_*_fore": "-.2 0 0", "leg_*": "0 0 .12", "leg_*_shin": ".1 0 0", "scale:fire": "1 .1 1"}
CURLED = {"leg_*": "-1.5 0 .1", "leg_*_shin": "2.0 0 0", "waist": ".45 0 0", "chest": ".45 0 0", "head": ".6 0 0", "arm_*": "-.9 0 0", "arm_*_fore": "-1.2 0 0", "scale:fire": "1 .2 1"}
common(B, SQUAT, SHOUT, KNEEL, {"chest": "-.15 .2 .08", "head": "-.2 .2 0"}, FALLEN, CURLED)

RAISED = {"waist": "-.15 0 0", "chest": "-.25 .3 0", "head": "0 -.2 0", "arm_r": "-2.7 0 .35", "arm_r_fore": "-.5 0 0", "arm_l": "-2.3 0 -.1", "arm_l_fore": "-.5 0 0", "leg_l": "-.45 0 .1", "leg_l_shin": ".4 0 0", "leg_r": ".3 0 .1"}
DOWN = {"waist": ".4 0 0", "chest": ".4 -.15 0", "head": "-.5 0 0", "arm_r": "-1.2 0 .05", "arm_r_fore": ".25 0 0", "arm_l": "-1.2 0 -.2", "arm_l_fore": "-.2 0 0", "leg_l": "-.75 0 .1", "leg_l_shin": ".85 0 0", "leg_r": ".5 0 .1", "leg_r_shin": ".25 0 0"}
UPPER = {k: v for k, v in RAISED.items() if not k.startswith("leg")}
STRUCK = {k: v for k, v in DOWN.items() if not k.startswith("leg")}
FLY = {"leg_*": "-.8 0 .15", "leg_*_shin": "1.2 0 0", "waist": ".1 0 0", "chest": "-.1 0 0", "arm_*": "-1.0 0 .8", "arm_*_fore": "-.6 0 0", "chain0": "-.6 0 0", "chain1": "-.6 0 0"}
STOOD = {"leg_*": "-.2 0 .2", "leg_*_shin": ".25 0 0"}
beats = []
for t in (46, 60, 74):
    beats += [(f"{t - 5}", plus(STOOD, UPPER)), (f"{t}!", plus(STOOD, STRUCK))]
add(B, "forge", 156, ("0", {}), ("11", SQUAT), ("16!", FLY), ("30", FLY), ("34!", SQUAT), *beats, ("84", plus(STOOD, STRUCK)), ("96", plus(STOOD, {"arm_r": "-1.4 0 .3", "arm_r_fore": "-.6 0 0", "head": ".3 0 0"})), ("138", plus(STOOD, {"arm_r": "-1.5 0 .3", "arm_r_fore": "-.5 0 0", "head": ".2 0 0"})), ("146", SHOUT), ("156", {}),
    glow="0 1 | 34 2 | 45 2 | 46 6 | 52 2 | 60 6 | 66 2 | 74 7 | 90 4 | 138 3 | 156 1", ground=None, pos__body="0 0 0 0 | 11 0 4 0 | 14 0 0 0 | 34 0 0 0 | 38 0 2 0 | 146 0 2 0 | 156 0 0 0")
add(B, "hammer", 74, ("0", {}), ("20", RAISED), ("32", plus(RAISED, {"chest": "-.35 .35 0"})), ("36!", DOWN), *shake(DOWN, 39, 50, parts=("chest",), amount=0.03), ("74", {}), glow="0 1 | 20 2 | 36 6 | 50 2 | 74 1")
SIDE = {"waist": "0 -.35 0", "chest": "0 -.6 0", "head": "0 .7 0", "arm_r": "-1.1 0 1.3", "arm_r_fore": "-.7 0 0", "arm_l": ".2 0 .3", "leg_r": ".35 0 .1", "leg_l": "-.35 0 .1"}
OVER = {"waist": "0 .3 0", "chest": ".1 .6 0", "head": "0 -.6 0", "arm_r": "-1.4 0 -.35", "arm_r_fore": "-.05 0 0", "arm_l": ".4 0 .4", "leg_r": "-.35 0 .1", "leg_l": ".35 0 .1"}
curl, flick = {f"whip{n}": "-.35 0 0" for n in range(7)}, {f"whip{n}": "-.1 0 0" for n in range(7)}
add(B, "whip", 84, ("0", {}), ("16", plus(SIDE, curl)), ("28", plus(SIDE, curl)), ("32!", plus(OVER, flick)), ("38", OVER), ("50", plus(OVER, curl)), ("58", plus(OVER, curl)), ("62!", plus(SIDE, {"chest": "0 -.75 0"}, flick)), ("68", SIDE), ("84", {}), glow="0 1 | 16 2 | 32 5 | 48 2 | 62 5 | 84 1")
AIM = {"waist": "0 .4 0", "chest": "0 .5 0", "head": "0 -.85 0", "arm_l": "-1.55 0 .15", "arm_l_fore": ".4 0 0", "arm_r": "-1.35 .5 .5", "arm_r_fore": "-1.6 0 0", "leg_l": "-.35 0 .15", "leg_r": ".3 0 .15"}
KICK = plus(AIM, {"arm_l": "-1.8 0 .15", "arm_r": "-1.1 .2 1.0", "arm_r_fore": "-.6 0 0", "chest": "-.15 .45 0"})
add(B, "bow", 92, ("0", {}), ("16", AIM), ("29", AIM), ("32!", KICK), ("38", KICK), ("50", AIM), ("63", AIM), ("66!", KICK), ("72", KICK), ("92", {}), glow="0 1 | 16 3 | 30 5 | 34 1 | 50 3 | 64 5 | 68 1 | 92 1")
GRIP = plus(SQUAT, {"waist": ".4 0 0", "arm_*": "-1.3 0 -.1", "arm_*_fore": "-.7 0 0"})
PULL = {"waist": "-.2 0 0", "chest": "-.35 0 0", "head": "-.3 0 0", "arm_*": "-1.0 0 .6", "arm_*_fore": "-1.5 0 0", "leg_l": "-.5 0 .2", "leg_l_shin": ".5 0 0", "leg_r": ".4 0 .2"}
HURL = {"waist": ".2 -.2 0", "chest": ".25 -.6 0", "head": "-.3 .5 0", "arm_r": "-1.5 0 .1", "arm_r_fore": ".2 0 0", "arm_l": ".4 0 .6", "leg_r": "-.6 0 .1", "leg_r_shin": ".6 0 0", "leg_l": ".5 0 .1"}
add(B, "tear", 96, ("0", {}), ("12", GRIP), *shake(GRIP, 15, 24, parts=("chest", "head")), ("28!", PULL), ("36", PULL), ("48", {"waist": "0 .3 0", "chest": "-.2 .7 0", "head": "0 -.7 0", "arm_r": "-2.6 0 .5", "arm_r_fore": "-.6 0 0", "arm_l": "-.6 0 .4", "leg_l": "-.4 0 .1", "leg_r": ".3 0 .1"}), ("52!", HURL), ("62", HURL), ("96", {}), glow="0 1 | 26 4 | 34 1 | 52 4 | 96 1")
INHALE = {"waist": "-.1 0 0", "chest": "-.35 0 0", "head": "-.2 0 0", "arm_*": ".5 0 .9", "arm_*_fore": "-1.1 0 0", "door": "0 .5 0", "leg_*": "-.15 0 .25", "leg_*_shin": ".2 0 0", "scale:fire": "1.05 1.6 1"}
BREATH = lambda y: {"waist": f".1 {y * 0.4:.2f} 0", "chest": f".12 {y:.2f} 0", "head": f"-.2 {-y:.2f} 0", "arm_*": ".7 0 .7", "arm_*_fore": "-.7 0 0", "door": "0 .7 0", "leg_*": "-.25 0 .25", "leg_*_shin": ".35 0 0", "scale:fire": "1.1 1.7 1"}
add(B, "breath", 104, ("0", {}), ("20", INHALE), ("25", INHALE), ("29!", BREATH(-0.35)), ("52~", BREATH(0.35)), ("78~", BREATH(-0.35)), ("104", {}), glow="0 1 | 20 4 | 28 8 | 78 8 | 86 2 | 104 1")
# The casting: he stands in the middle and beats the floor until the metal runs.
blows = []
for t in range(44, 149, 26):
    blows += [(f"{t - 8}", plus(STOOD, {"waist": "-.2 0 0", "chest": "-.35 0 0", "head": "0 0 0", "arm_*": "-2.7 0 .1", "arm_*_fore": "-.4 0 0"})), (f"{t}!", plus(SQUAT, {"waist": ".5 0 0", "chest": ".45 0 0", "arm_*": "-1.0 0 .1", "arm_*_fore": ".1 0 0"}))]
add(B, "casting", 190, ("0", {}), ("11", SQUAT), ("16!", FLY), ("28", FLY), ("33!", SQUAT), *blows, ("158", SHOUT), ("172", SHOUT), ("190", {}), glow="0 1 | 32 2 | 44 6 | 52 3 | 70 6 | 78 3 | 96 7 | 104 4 | 122 7 | 130 5 | 148 9 | 164 9 | 190 1", ground=None,
    pos__body="0 0 0 0 | 11 0 4 0 | 14 0 0 0 | 32 0 3 0 | 158 0 3 0 | 190 0 0 0")
