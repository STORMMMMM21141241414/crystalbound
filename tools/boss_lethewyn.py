"""Lethewyn, the Drowned Memory: a drowned woman without a face below the crown of a willow. Portraits she has forgotten turn around her.

About 5 pixels are one block in the game. Parts called rage_... appear at half health.
"""
import math

from beast_anims import plus, shake
from beast_models import SIDES
from boss_models import stand
from pal_kit import Mat as M, Pal
from story_kit import add, common, cracked, cracks

PI = math.pi
# Where the branches hang from the crown: x, z and how many pieces long.
BRANCHES = [(-16, -9, 9), (-18, 1, 10), (-15, 10, 9), (-6, 14, 10), (6, 14, 10), (15, 10, 9), (18, 1, 10), (16, -9, 9), (-9, -14, 6), (9, -14, 6)]
PORTRAITS = 5


def lethewyn():
    p = Pal("lethewyn")
    leaf = M("4e7a3a", "659448", "36582a").stripes("446c34", 0, 3)
    moss = M("3c6438", "4e7c48", "284828").stripes("345830", 0, 3)
    gown = cracked(M("2c6a72", "3e8a90", "1c4a54").stripes("255c66", 0, 3), 0.015)
    deep = M("1c4650", "28606a", "12303a").stripes("183e48", 0, 3)
    pale = M("8ea4a4", "aabcbc", "6c8484").spots("7c9494", 0.2, 1)
    sky = cracks()
    frame = M("a8792c", "cc9c44", "7a541a").spots("946a24", 0.2, 1)
    paint = M("9aa8a8", "b8c4c4", "78888a").spots("8a9a9c", 0.2, 2)
    dark = M("10282e", "183a42", "081a1e")
    light = M("d0fff8", "ffffff", "90f0e4").glow()

    p.part("body", (0, 24, 0), (0, 0, 0), None, ("nod", 0, 0.05))
    p.part("gown", (0, -20, 0), (0, 0, 0), "body", ("twitch", 0, 0.12))
    p.box("gown", (-6, -4, -5), (12, 8, 10), gown)
    for i in range(10):
        a = i * PI / 5
        x, z = math.sin(a) * 5.5, -math.cos(a) * 4.5
        f = p.part(f"fold{i}", (x, 2, z), (-math.cos(a) * 0.2, 0, -math.sin(a) * 0.2), "gown", ("dangle", i * 1.3, 0.3))
        p.box(f, (-2.5, 0, -1), (5, 11, 2), gown if i % 2 else deep)
        g = p.part(f"fold{i}_low", (0, 11, 0), (0.05, 0, 0), f, ("dangle", i * 1.3 + 0.8, 0.4))
        p.box(g, (-2, 0, -1), (4, 5 + i % 3 * 2, 2), deep if i % 2 else gown)
    p.box(p.part("gown_foot", (0, 12, 0), (0, 0, 0), "gown"), (-3, -6, -3), (6, 13, 6), deep)
    p.part("chest", (0, -4, 0), (0, 0, 0), "gown", ("nod", 1, 0.15))
    p.box("chest", (-5, -12, -4), (10, 13, 8), gown)
    p.box("chest", (-3, -10, -4.6), (6, 8, 2), sky)
    p.box("chest", (-6, -14, -4.6), (12, 3, 9), pale)
    p.part("head", (0, -14, 0), (0, 0, 0), "chest", ("look", 0, 0.8))
    p.box("head", (-4.5, -11, -4.5), (9, 11, 9), pale)
    p.box("head", (-3, -8, -5), (6, 7, 2), sky)
    p.box("head", (-5, -12.5, -5.4), (10, 4, 10), moss)
    for i, (x, long) in enumerate(((-5.5, 15), (4.5, 17), (-3.4, 5), (1.6, 4))):
        h = p.part(f"hair{i}", (x, -10, -5), (0.02, 0, 0), "head", ("dangle", i * 1.1, 0.25))
        p.box(h, (-0.5, 0, -0.5), (2, long, 2 if i < 2 else 1), moss)
    # The crown of the tree rests on her head, and its branches reach down to the water.
    p.part("crown", (0, -15, 1), (0, 0, 0), "head", ("nod", 2, 0.08))
    p.box("crown", (-3, -1, -3), (6, 5, 6), moss)
    p.box("crown", (-19, -5, -16), (38, 4, 32), leaf)
    p.box("crown", (-14, -8, -12), (28, 3, 24), leaf)
    p.box("crown", (-9, -11, -7), (18, 3, 15), moss)
    p.box("crown", (-4, -13, -3), (8, 2, 7), leaf)
    for i, (x, z, long) in enumerate(BRANCHES):
        out = math.atan2(x, -z)
        above = "crown"
        at = (x, -3, z)
        for k in range(long):
            b = p.part(f"branch{i}_{k}", at, (0, -out, 0) if k == 0 else (0, 0, 0), above, ("dangle", i * 1.7 + k * 0.5, 0.1))
            p.box(b, (-2.5, 0, -2.5) if k % 2 == 0 else (-2, 0, -2), (5, 6, 5) if k % 2 == 0 else (4, 6, 4), leaf if (i + k) % 3 else moss)
            at = (0, 5.5, -1)
            above = b
    for side, s in SIDES:
        a = p.part("arm_" + side, (s * 6, -12, 0), (-0.5, 0, -s * 0.5), "chest", ("arm", 0 if s < 0 else PI, 0.4))
        p.box(a, (-2, 0, -2), (4, 11, 4), gown)
        f = p.part(f"arm_{side}_fore", (0, 11, 0), (-0.7, 0, s * 0.25), a)
        p.box(f, (-2.5, 0, -2.5), (5, 9, 5), gown)
        p.box(f, (-3, 7, -3), (6, 4, 7), deep)
        h = p.part("hand_" + side, (0, 10, 0), (0, 0, 0), f)
        p.box(h, (-2, 0, -1.5), (4, 3, 3), pale)
        for i in range(3):
            c = p.part(f"finger_{side}{i}", (-1.5 + i * 1.5, 3, -0.5), (-0.1, 0, (i - 1) * -0.12), h)
            p.box(c, (-0.5, 0, -0.5), (1, 4, 1), pale)
    # Faces of those who were forgotten. Only one of them still shines.
    p.part("gallery", (0, -9, 0), (0, 0, 0), "chest", ("spin_y", 0, 0.12))
    for i in range(PORTRAITS):
        a = i * 2 * PI / PORTRAITS + 0.3
        q = p.part(f"portrait{i}", (math.sin(a) * 15, 2 + i % 2 * 8, -math.cos(a) * 15), (0, -a, (i - 2) * 0.1), "gallery", ("twitch", i * 1.3, 0.8))
        p.box(q, (-3.5, -4.5, -0.5), (7, 9, 1), frame)
        p.box(q, (-2.5, -3.5, -0.9), (5, 7, 1), light if i == 0 else paint)
        if i != 3:
            p.box(q, (-1.5, -1.5, -1.1), (1, 1, 1), dark)
            p.box(q, (0.5, -1.5, -1.1), (1, 1, 1), dark)

    r = p.part("rage_chest", (0, 0, 0), (0, 0, 0), "chest")
    p.box(r, (-5.6, -10, -4.4), (4, 9, 8), cracks())
    p.box(p.part("rage_head", (0, 0, 0), (0, 0, 0), "head"), (-3.6, -8.5, -5.4), (7, 8, 5), cracks())
    p.box(p.part("rage_gown", (0, 0, 0), (0, 0, 0), "gown"), (1, -3.6, -5.6), (6, 7, 8), cracks())
    p.box(p.part("rage_arm_r", (0, 0, 0), (0, 0, 0), "arm_r"), (-2.6, 3, -2.6), (5, 6, 5), cracks())
    p.box(p.part("rage_arm_l", (0, 0, 0), (0, 0, 0), "arm_l_fore"), (-3, 1, -3), (6, 5, 6), cracks())
    p.box(p.part("rage_crown", (0, 0, 0), (0, 0, 0), "crown"), (4, -8.6, -13), (11, 5, 14), cracks())
    stand(p)
    p.paint()
    return p


# ---- animations ----
B = "lethewyn"
R = lambda x, y, z, fore=0.0: {"arm_r": f"{x:g} {y:g} {z:g}", "arm_r_fore": f"{fore:g} 0 0"}
# Parts of the left side are mirrored when they are written, so that this one gets the direction as it is seen.
L = lambda x, y, z, fore=0.0: {"arm_l": f"{x:g} {-y:g} {-z:g}", "arm_l_fore": f"{fore:g} 0 0"}
BOTH = lambda x, y, z, fore=0.0: {**R(x, y, z, fore), **L(x, -y, -z, fore)}
BEND = lambda x, y=0.0, z=0.0: {"gown": f"{x * 0.35:g} {y * 0.5:g} {z * 0.4:g}", "chest": f"{x * 0.65:g} {y * 0.5:g} {z * 0.6:g}", "crown": f"{-x * 0.8:g} 0 {-z * 0.8:g}"}
HIGH = lambda y: {"pos:body": f"0 {y:g} 0"}
FOLDS = lambda x: {f"fold{i}": f"{x * (1 if i in (0, 1, 9, 2, 8) else -1):g} 0 0" for i in range(10)}
# How far all branches swing outwards. {on}: only those.
SWING = lambda x, on=range(len(BRANCHES)): {f"branch{i}_{k}": f"{x * (1.4 if k == 0 else 0.55):g} 0 0" for i in on for k in range(4)}
RIGHT, LEFT, FRONT = (0, 1, 2, 8), (5, 6, 7, 9), (0, 7, 8, 9)
SPREAD = lambda s: {"scale:gallery": f"{s:g} 1 {s:g}"}
SHY = plus(BEND(0.15), BOTH(-0.7, 0.7, 0, -0.9), {"head": ".25 0 0"})
WAIL = plus(BEND(-0.35), BOTH(-0.6, 0, 1.0, -0.1), {"head": "-.45 0 0"}, HIGH(-4), SWING(-0.22), SPREAD(1.35), FOLDS(-0.25))
SLUMP = plus(HIGH(7), BEND(0.85), BOTH(0.35, 0, 0.1, 0.5), {"head": ".55 0 0"}, SWING(0.03), SPREAD(0.75), FOLDS(0.2))
HURT = plus(BEND(-0.3, 0.3), {"head": "-.3 .3 0"}, BOTH(-0.3, 0, 0.4), SWING(-0.08))
FALLEN = plus({"pos:body": "0 9 0", "gown": "-.9 0 .2"}, {"chest": "-.35 0 0", "crown": ".35 0 0"}, BOTH(-0.2, 0, 1.0, 0.3), {"head": "-.2 .5 0"}, SWING(-0.2), {"scale:gallery": ".5 .2 .5"}, FOLDS(-0.4))
CURLED = plus(HIGH(8), BEND(0.55), BOTH(-0.6, 0.9, 0, -1.0), {"head": ".7 0 0"}, SWING(0.06), {"scale:gallery": ".35 .6 .35"}, FOLDS(0.1))
common(B, SHY, WAIL, SLUMP, HURT, FALLEN, CURLED, parts=("head", "chest"), ground=None, sink=30)

# Branches of one side are drawn back and lash forward.
DRAW = plus(BEND(-0.1, 0.6, -0.12), SWING(-0.32, RIGHT), R(-0.4, 0, 1.0, -0.2), {"head": "0 -.4 0"}, HIGH(-2))
LASHED = plus(BEND(0.4, -0.7, 0.12), SWING(0.12, RIGHT), SWING(-0.3, FRONT), R(-1.3, -0.5, 0, 0.3), {"head": "-.1 .4 0"})
DRAW_L = plus(BEND(-0.1, -0.6, 0.12), SWING(-0.32, LEFT), L(-0.4, 0, -1.0, -0.2), {"head": "0 .4 0"}, HIGH(-2))
LASHED_L = plus(BEND(0.4, 0.7, -0.12), SWING(0.12, LEFT), SWING(-0.3, FRONT), L(-1.3, 0.5, 0, 0.3), {"head": "-.1 -.4 0"})
add(B, "willow", 74, ("0", {}), ("18", DRAW), ("25!", LASHED), ("32", LASHED), ("42", DRAW_L), ("48!", LASHED_L), ("56", LASHED_L), ("74", {}), glow="0 1 | 18 2 | 25 4 | 34 1 | 48 4 | 74 1", ground=None)
REACH = plus(BEND(0.2), R(-1.35, -0.1, 0.1, 0.5), L(-0.5, 0.6, 0, -1.0), {"head": "-.1 0 .15"}, HIGH(-3), SPREAD(1.25))
TAKE = plus(BEND(-0.1), R(-0.9, -0.6, 0, -1.2), L(-0.8, 0.6, 0, -1.1), {"head": ".3 0 0"}, HIGH(-3), SPREAD(0.6))
add(B, "forget", 96, ("0", {}), ("20", REACH), ("50", REACH), ("56!", TAKE), ("76", TAKE), ("96", {}), glow="0 1 | 20 4 | 50 5 | 56 .2 | 76 .6 | 96 1", ground=None)
RAISED = plus(HIGH(-6), BEND(-0.3), BOTH(-2.4, 0, 0.35, -0.1), {"head": "-.4 0 0"}, SWING(-0.16), FOLDS(-0.2))
PRESSED = plus(HIGH(3), BEND(0.45), BOTH(-0.8, 0, 0.5, 0.4), {"head": ".1 0 0"}, SWING(-0.06), FOLDS(0.15))
# Lifts the water.
add(B, "tide", 90, ("0", {}), ("18", plus(HIGH(4), BEND(0.5), BOTH(-0.3, 0, 0.6, 0.4), {"head": ".2 0 0"})), ("44", RAISED), ("60", RAISED), ("90", {}), glow="0 1 | 18 2 | 44 6 | 60 5 | 90 1", ground=None)
add(B, "waves", 92, ("0", {}), ("16", RAISED), ("22!", PRESSED), ("34", RAISED), ("40!", PRESSED), ("52", RAISED), ("58!", PRESSED), ("70", PRESSED), ("92", {}), glow="0 1 | 22 4 | 34 2 | 40 4 | 52 2 | 58 5 | 92 1", ground=None)
# The portraits look at somebody, and their eyes burn.
GAZE = plus(HIGH(-3), BEND(-0.05), BOTH(-1.1, 0, 0.8, -0.2), {"head": ".1 0 0"}, SPREAD(1.6))
add(B, "gaze", 100, ("0", {}), ("20", GAZE), ("84", plus(GAZE, {"gallery": "0 3.1416 0"})), ("100", {"gallery": "0 3.1416 0"}), glow="0 1 | 20 5 | 84 5 | 100 1", ground=None)
# Arms out of the water that hold on to somebody.
DOWN = plus(HIGH(5), BEND(0.8), BOTH(-0.9, 0, 0.3, 0.6), {"head": "-.3 0 0"}, SWING(-0.05), FOLDS(0.2))
add(B, "grasp", 88, ("0", {}), ("16", RAISED), ("24!", DOWN), *shake(DOWN, 26, 56, parts=("head",)), ("88", {}), glow="0 1 | 24 5 | 56 4 | 88 1", ground=None)
# Everything she has ever forgotten comes back at once.
EMPTY = plus(HIGH(-9), BEND(-0.4), BOTH(-0.5, 0, 1.25, -0.05), {"head": "-.6 0 0"}, SWING(-0.3), SPREAD(2.0), FOLDS(-0.35))
add(B, "remember", 216, ("0", {}), ("20", plus(SHY, HIGH(2))), ("44", EMPTY), ("160", plus(EMPTY, {"gallery": "0 9.4248 0"})), ("170", plus(EMPTY, HIGH(-3), {"gallery": "0 9.4248 0"})), ("178!", plus(DOWN, SPREAD(0.4), {"gallery": "0 9.4248 0"})), ("194", plus(DOWN, SPREAD(0.6), {"gallery": "0 9.4248 0"})), ("216", {"gallery": "0 9.4248 0"}),
    glow="0 1 | 44 6 | 160 6 | 170 8 | 178 9 | 216 1", ground=None)
add(B, "screen", 84, ("0", {}), ("18", RAISED), ("34", REACH), ("40!", TAKE), ("60", plus(TAKE, SPREAD(1.6))), ("84", {}), glow="0 1 | 34 5 | 40 .2 | 60 2 | 84 1", ground=None)
add(B, "portraits", 150, ("0", {}), ("22!", plus(GAZE, SPREAD(1.2))), ("60", plus(GAZE, {"gallery": "0 1.2 0", "head": ".1 .4 0"})), ("100", plus(GAZE, {"gallery": "0 2.2 0", "head": ".1 -.4 0"})), ("136", plus(GAZE, {"gallery": "0 3.1416 0"})), ("150", {"gallery": "0 3.1416 0"}), glow="0 1 | 22 6 | 60 3 | 136 4 | 150 1", ground=None)
