"""The eight bosses between Gulgrath and the dragons. tools/bosses.py writes them into the game.

    python3 tools/beast_models.py picture.png [cindrak...]

Same rules as in boss_models.py: 6.4 pixels are one block in the game. Parts called calm_... vanish at half health.
"""
import math
import sys

from PIL import Image, ImageDraw

from boss_models import SIDES, chain, claws, stand
from pal_kit import Mat as M, Pal

PI = math.pi


def ring(p, part, size, thick, depth, z, mat, x=0, y=0):
    """A square frame that looks along z."""
    h = size / 2
    p.box(part, (x - h, y - h, z), (size, thick, depth), mat)
    p.box(part, (x - h, y + h - thick, z), (size, thick, depth), mat)
    p.box(part, (x - h, y - h + thick, z), (thick, size - 2 * thick, depth), mat)
    p.box(part, (x + h - thick, y - h + thick, z), (thick, size - 2 * thick, depth), mat)


def limb(p, name, pivot, rots, sizes, mats, phase, parent="body", amount=0.4):
    """Leg of three pieces that hang on each other. sizes: (w, h, d) of thigh, shin and foot, the foot lies towards the front."""
    (tw, th, td), (sw, sh, sd), (fw, fh, fd) = sizes
    p.part(name, pivot, rots[0], parent, ("leg", phase, amount))
    p.box(name, (-tw / 2, -tw / 2, -td / 2), (tw, th + tw // 2, td), mats[0])
    p.part(name + "_shin", (0, th - 2, 0), rots[1], name)
    p.box(name + "_shin", (-sw / 2, -1, -sd / 2), (sw, sh + 1, sd), mats[1])
    p.part(name + "_foot", (0, sh - 1, 0), rots[2], name + "_shin")
    p.box(name + "_foot", (-fw / 2, 0, -fd * 0.7), (fw, fh, fd), mats[2])
    return name


def spike(p, name, pivot, rot, parent, long, wide, mat, tip=None, anim=None):
    """Grows upwards in two steps."""
    p.part(name, pivot, rot, parent, anim)
    low = max(1, long * 3 // 5)
    p.box(name, (-wide / 2, -low, -wide / 2), (wide, low, wide), mat)
    w = max(1, wide - 2) if wide > 2 else 1
    p.box(name, (-w / 2, -long, -w / 2), (w, long - low, w), tip or mat)


# ---- Vespergong: a bat as big as a house that walks on its wrists ----
def vespergong():
    p = Pal("vespergong")
    fur = M("5a3226", "6e4030", "41231b").spots("4a281e", 0.25, 2).spots("7c4c38", 0.08, 1)
    mane = M("8a5238", "a4664a", "6a3c28").spots("bb7c58", 0.15, 1).low("5a3226", 2)
    skin = M("3a2024", "4a2a2e", "2a171a")
    web = M("7a3630", "8c4238", "5e2824").stripes("652b28", 1, 5).spots("93503f", 0.06, 2)
    bone = M("d8c0a0", "ead6b8", "a89070")
    pink = M("b86458", "cc7a6a", "8e4a42")
    glow, deep = M("ff9a4a", "ffc078", "e87828").spots("ffe0b0", 0.2).glow(), M("ffd890", "fff0c8", "ffb050").glow()
    claw = M("2a1c18", "3c2a24")
    p.part("body", (0, 2, 2), (0.5, 0, 0), None, ("nod", 0, 0.4))
    p.box("body", (-8, -12, -6), (16, 13, 13), fur)
    p.box("body", (-6.5, 1, -5), (13, 9, 11), fur)
    p.box("body", (-5, 9, -3), (10, 5, 8), fur)
    p.box("body", (-9, -14, -4), (18, 7, 9), mane)
    p.box("body", (-6, -13.5, -8), (12, 9, 4), mane)
    # The sounding stone sits in a ring of bone in the middle of the chest.
    p.part("stone", (0, -1, -7), (0, 0, PI / 4), "body", ("pulse", 0, 0.7))
    ring(p, "stone", 9, 1, 2, -1, bone)
    p.box("stone", (-3.5, -3.5, -1.5), (7, 7, 2), glow)
    p.box("stone", (-1.5, -1.5, -2), (3, 3, 2), deep)
    p.part("neck", (0, -12, -2), (-0.35, 0, 0), "body", ("nod", 1, 0.5))
    p.box("neck", (-5, -5, -5), (10, 8, 9), mane)
    p.part("head", (0, -4, -3), (0.1, 0, 0), "neck", ("look", 0, 1))
    p.box("head", (-5, -7, -7), (10, 9, 10), fur)
    p.box("head", (-3.5, -4, -11), (7, 5, 5), fur)
    # Leaf nose, as horseshoe bats have it.
    p.box("head", (-2.5, -5.5, -12), (5, 4, 1), pink)
    p.box("head", (-1, -9, -11.6), (2, 5, 1), pink)
    p.box("head", (-0.5, -4.5, -12.6), (1, 2, 1), skin)
    p.part("jaw", (0, 1, -5), (0.35, 0, 0), "head", ("nod", 1, 0.5))
    p.box("jaw", (-3, 0, -6), (6, 2, 7), fur)
    p.box("jaw", (-2.5, -0.5, -5.5), (5, 1, 6), pink)
    for side, s in SIDES:
        p.box("head", (s * 2.4 - 0.5, 1, -10.8), (1, 4, 1), bone)
        p.box("jaw", (s * 2.3 - 0.5, -2, -5.8), (1, 2, 1), bone)
        p.box("head", (s * 4.2 - 1, -4.5, -7.6), (2, 2, 1), deep)
        q = p.part("ruff_" + side, (s * 5, -2, 0), (0, s * 0.3, s * 0.25), "head", ("twitch", s, 0.7))
        p.box(q, (-1, -3, -2), (2, 8, 5), mane)
        # Funnels of three rings that get wider to the outside.
        e = p.part("ear_" + side, (s * 4, -6, 0), (-0.15, -s * 0.5, s * 0.5), "head", ("twitch", 1 + s, 0.9))
        ring(p, e, 7, 1, 4, -2, skin, 0, -5)
        p.box(e, (-2.5, -7.5, 0), (5, 5, 1), deep)
        m = p.part("earmid_" + side, (0, -6, -2), (0, 0, 0), e, ("pulse", 1, 0.5))
        ring(p, m, 11, 1, 4, -4, fur, 0, -1.5)
        ring(p, m, 9, 1, 1, -4.4, glow, 0, -1.5)
        o = p.part("earout_" + side, (0, -2, -4), (0, 0, 0), m, ("pulse", 2, 0.5))
        ring(p, o, 16, 1, 5, -5, fur, 0, -2)
        ring(p, o, 14, 1, 1, -5.4, glow, 0, -2)
        spike(p, "eartip_" + side, (s * 5, -9.5, -3), (0.2, 0, s * 0.5), o, 7, 3, fur, mane)
        # Arm out to the side, forearm down to the wrist on the ground, four long fingers folded up behind it.
        a = "arm_" + side
        turn = 0 if s < 0 else PI
        p.part(a, (s * 8, -10, 0), (-0.55, 0, -s * 1.1), "body", ("leg", turn, 0.3))
        p.box(a, (-3, -3, -3), (6, 18, 6), fur)
        p.box(a, (s * 0.3, 1, 2), (1, 13, 10), web)
        p.part(a + "_shin", (0, 14, 0), (0.1, 0, s * 1.02), a)
        p.box(a + "_shin", (-2.5, -2, -2.5), (5, 24, 5), skin)
        p.box(a + "_shin", (s * 0.4, 2, 2), (1, 18, 9), web)
        p.part(a + "_foot", (0, 21, 0), (-0.05, 0, s * 0.08), a + "_shin")
        p.box(a + "_foot", (-3, -2, -4), (6, 5, 7), skin)
        for n in (-1, 0, 1):
            p.box(a + "_foot", (n * 2 - 0.5, 1, -7), (1, 2, 4), claw)
        for n in range(4):
            long = (30, 28, 24, 20)[n]
            f = p.part(f"finger_{side}{n}", (s * (n * 0.8 - 1), 0, 1), (2.75 + n * 0.09, 0, s * 0.05), a + "_foot", ("twitch", n, 0.2))
            p.box(f, (-1, 0, -1), (2, long, 2), skin)
            p.box(f, (-0.5 + n * 0.01, 1, 0), (1, long - 2, 11), web)
            p.box(f, (-0.5, long, -0.5), (1, 3, 1), claw)
        limb(p, "hindleg_" + side, (s * 5, 10, 2), ((-0.9, 0, -s * 0.35), (1.05, 0, 0), (-0.62, 0, s * 0.3)), ((6, 9, 7), (4, 9, 4), (5, 3, 8)), (fur, skin, skin), PI - turn)
        claws(p, f"hindleg_{side}_foot", 1, -5.6, "2a1c18", 1.8)
    chain(p, "tail", (0, 13, 4), [((3, 3, 7), skin, -0.3, 0), ((2, 2, 7), skin, 0.2, 0), ((1, 1, 6), skin, 0.2, 0)], "body", 0.6)
    stand(p)
    p.paint()
    return p


# ---- Cindrak: a salamander with a crown and a crust of slag ----
def cindrak():
    p = Pal("cindrak")
    lava = M("e8481a", "ff7a2a", "b82c10").spots("ffb040", 0.25, 1).spots("8a1c0c", 0.1, 2).glow()
    hot = M("ffb83a", "ffe08a", "ff8a20").glow()
    skin = M("4a2a26", "5c342e", "341c1a").spots("ff6a20", 0.07, 1).spots("3a201e", 0.2, 2).glow("ff6a20")
    crust = M("3a3438", "4c4449", "272326").spots("2c272b", 0.25, 2).spots("5c5358", 0.08, 1).low("a83a18", 1)
    slag = M("5a4c50", "74646a", "3a3236").spots("8c7a80", 0.1, 1).low("ff7a2a", 2).glow("ff7a2a")
    claw = M("1c181a", "2c2629")
    p.part("body", (0, 6, 0), (0, 0, 0), None, ("nod", 0, 0.25))
    p.box("body", (-9, -6, -14), (18, 13, 15), skin)
    p.box("body", (-8, -5, 1), (16, 12, 13), skin)
    p.box("body", (-7, 6, -12), (14, 2, 24), lava)
    # Plates of crust, lava shines between them. They burst off at half health.
    p.part("calm_shell", (0, 0, 0), (0, 0, 0), "body")
    for n in range(4):
        q = p.part(f"plate{n}", (0, -6 - (n in (0, 1)), -11 + n * 7), (0.16, 0, 0.03 * (-1) ** n), "calm_shell", ("nod", n, 0.4))
        w = (15, 17, 16, 13)[n]
        p.box(q, (-w / 2, -3, -3), (w, 4, 8), crust)
        spike(p, f"fin{n}", (0, -2, 1), (-0.5, 0, 0), q, 7 - n, 3, slag)
        for side, s in SIDES:
            q = p.part(f"flank{n}_{side}", (s * (w / 2), -4.4, -11 + n * 7), (0, 0, s * 0.18), "calm_shell", ("twitch", n, 0.3))
            p.box(q, (-1.5, -1, -3), (3, 9, 6), crust)
    for n in range(7):
        q = p.part(f"seam{n}", ((n % 3 - 1) * 5, -6.4, -11 + n * 3.6), (0, n, 0), "body")
        p.box(q, (-2, -0.5, -2), (4, 1, 4), lava)
    p.part("neck", (0, -1, -13), (0.05, 0, 0), "body", ("nod", 1, 0.4))
    p.box("neck", (-7, -5, -5), (14, 10, 7), skin)
    p.part("head", (0, -1, -4), (0.05, 0, 0), "neck", ("look", 0, 0.8))
    p.box("head", (-9, -6, -10), (18, 8, 11), skin)
    p.box("head", (-7.5, -4.5, -17), (15, 6, 8), skin)
    p.box("head", (-7, -7, -9), (14, 2, 9), crust)
    p.box("head", (-6, -5.6, -16), (12, 2, 8), crust)
    p.box("head", (-6.5, 1, -16), (13, 1, 14), lava)
    p.part("jaw", (0, 2, -1), (0.12, 0, 0), "head", ("nod", 1, 0.6))
    p.box("jaw", (-8.5, 0, -9), (17, 4, 10), skin)
    p.box("jaw", (-7, 0, -16.5), (14, 3, 8), skin)
    p.box("jaw", (-6, -0.6, -15.5), (12, 1, 14), hot)
    for side, s in SIDES:
        for z, long in ((-16.6, 3), (-13.5, 2), (-10.6, 3)):
            p.box("head", (s * (6.2 if z < -11 else 7.6) - 0.5, 1, z), (1, long, 1), claw)
            p.box("jaw", (s * (5.4 if z < -11 else 6.8) - 0.5, -2, z + 1.2), (1, 2, 1), claw)
        q = p.part("eye_" + side, (s * 7.8, -4, -9), (0.1, -s * 0.35, s * 0.1), "head")
        p.box(q, (-2, -1.5, -2), (4, 3, 4), hot)
        p.box(q, (-0.5, -1.2, -2.4), (1, 3, 1), claw)
        p.box(q, (-2.5, -3, -3), (5, 2, 6), crust)
    # The crown: seven spikes, the middle one is the highest.
    p.part("crown", (0, -6.6, -4), (-0.12, 0, 0), "head")
    for n in range(7):
        a = (n - 3) / 3
        long = 14 - abs(n - 3) * 3 + (n % 2)
        spike(p, f"crown{n}", (a * 8, 1, 2 + 3 * abs(a)), (0.25 + 0.2 * abs(a), 0, a * 0.65), "crown", long, 4 if abs(a) < 0.5 else 3, slag, M("ff9a30", "ffd070").glow())
    p.box("crown", (-8.5, -1, 0), (17, 3, 4), slag)
    for side, s in SIDES:
        turn = 0 if s < 0 else PI
        for name, z, ph, yaw in (("foreleg_", -9, turn, -0.35), ("hindleg_", 9, PI - turn, 0.3)):
            f = limb(p, name + side, (s * 9, 0, z), ((yaw * 0.6, 0, -s * 1.05), (0, 0, s * 1.05), (0, -s * 0.35, 0)), ((7, 10, 7), (6, 12, 6), (9, 3, 10)), (skin, skin, crust), ph, amount=0.35)
            p.box(f, (-4, -4.5, -4.5), (8, 7, 9), crust)
            for n in (-1, 0, 1):
                p.box(f + "_foot", (n * 3 - 1, 0.6, -10), (2, 3, 4), claw)
    # A broad tail that is flat from the sides, with a seam of fire.
    end, tip = chain(p, "tail", (0, -1, 13), [((12, 10, 9), skin, -0.12, 0.05), ((10, 10, 9), skin, 0.02, 0.1), ((8, 11, 9), skin, 0.05, 0.12), ((6, 12, 8), skin, 0.06, 0.12)], "body", 0.6)
    for n in range(4):
        w, h = (12, 10, 8, 6)[n], (10, 10, 11, 12)[n]
        p.box(f"tail{n}", (-1.5, -h / 2 - 3, 0), (3, 4, 8), lava)
        q = p.part(f"calm_tail{n}", (0, -h / 2, 4), (0, 0, 0), f"tail{n}")
        for s in (-1, 1):
            p.box(q, (s * w / 2 - 1.5, 0, -3), (3, h - 2, 7), crust)
    q = p.part("tailfin", tip, (0, 0, 0), end, ("wave", 3, 0.6))
    p.box(q, (-2, -8, -1), (4, 15, 12), skin)
    p.box(q, (-1, -10, 1), (2, 19, 13), lava)
    stand(p)
    p.paint()
    return p


# ---- Mycelia: a mushroom that walks on eight roots, a veil hangs from its cap ----
def mycelia():
    p = Pal("mycelia")
    cap = M("5a3a78", "74509a", "3c2654").spots("4a2e66", 0.2, 3).spots("8a64b0", 0.08, 2)
    dot = M("7af0d8", "c0fff0", "48c8b4").glow()
    gill = M("58d8c0", "80f0dc", "7af0d8").stripes("2a7a78", 0, 3).glow("58d8c0", "80f0dc", "7af0d8")
    stem = M("d8ccd8", "ece2ec", "b0a0b4").stripes("c0b0c4", 0, 4).spots("a898b0", 0.08, 2)
    veil = M("a8e8dc", "d0fff6", "80c8c0").stripes("6ab0ac", 0, 3).low("e0fff8", 2).glow("e0fff8")
    root = M("6a5058", "80646c", "4c383f").spots("564048", 0.2, 2)
    dark = M("2a1c34", "3a2848")
    p.part("body", (0, -2, 0), (0, 0, 0), None, ("nod", 0, 0.3))
    p.box("body", (-7, -4, -7), (14, 18, 14), stem)
    p.box("body", (-8.5, 9, -8.5), (17, 7, 17), root)
    p.box("body", (-6, -16, -6), (12, 13, 12), stem)
    # A face like a mask, half hidden in the shadow of the cap.
    p.part("head", (0, -4, -8), (0, 0, 0), "body", ("look", 0, 0.7))
    p.box("head", (-5, -4, -2.5), (10, 11, 4), stem)
    p.box("head", (-4, 6.4, -2), (8, 2, 3), stem)
    p.box("head", (-1, 0, -3.2), (2, 3, 1), stem)
    p.part("jaw", (0, 4, -2), (0.05, 0, 0), "head", ("nod", 1, 0.5))
    p.box("jaw", (-2.5, 0, -1.2), (5, 2, 1), dark)
    for side, s in SIDES:
        q = p.part("eye_" + side, (s * 2.6, -0.5, -2.6), (0, 0, s * 0.35), "head")
        p.box(q, (-1.5, -2, -0.4), (3, 4, 1), dark)
        p.box(q, (-1, -1, -0.7), (2, 2, 1), dot)
    p.part("cap", (0, -15, 0), (0.06, 0, 0.05), "body", ("nod", 1, 0.5))
    p.box("cap", (-18, -5, -18), (36, 5, 36), cap)
    p.box("cap", (-22, -3, -14), (44, 5, 28), cap)
    p.box("cap", (-14, -3, -22), (28, 5, 44), cap)
    p.box("cap", (-15, -10, -15), (30, 6, 30), cap)
    p.box("cap", (-10, -14, -10), (20, 5, 20), cap)
    p.box("cap", (-5, -17, -5), (10, 4, 10), cap)
    p.box("cap", (-17, 0, -17), (34, 1, 34), gill)
    for n, (x, y, z, size) in enumerate(((-9, -14, 4, 6), (6, -14.6, -8, 5), (11, -10.6, 8, 6), (-13, -10.6, -9, 5), (0, -17.6, 1, 5), (-18, -5.6, 6, 5), (16, -5.6, -6, 6), (3, -10.6, 14, 5), (-4, -10.6, -14, 5), (9, -5.6, 16, 4), (-10, -5.6, -17, 4))):
        q = p.part(f"dot{n}", (x, y + 0.6, z), (0, n * 0.7, 0), "cap", ("pulse", n, 0.6))
        p.box(q, (-size / 2, -1, -size / 2), (size, 2, size), dot)
    # The veil: curtains on all sides, open in front of the face.
    for n in range(14):
        a = PI * 2 * (n + 0.5) / 14
        x, z = math.sin(a) * 18, math.cos(a) * 18
        long = 17 + (n * 5) % 7 if abs(a - PI) > 0.7 else 4
        q = p.part(f"veil{n}", (x, 0, z), (0, a, 0), "cap", ("dangle", n * 0.8, 0.5))
        p.box(q, (-4, 0, -0.5), (8, long, 1), veil)
        if long > 6:
            for i in (-3, 0, 3):
                p.box(q, (i - 0.5, long, -0.5), (1, 2 + (n + i) % 4, 1), dot)
    # Eight roots carry it.
    for n in range(4):
        for side, s in SIDES:
            a = -0.95 + n * 0.62
            turn = PI * (n % 2) + (0 if s < 0 else PI)
            name = f"root{n}_{side}"
            p.part(name, (s * 7, 12, -6 + n * 4), (0, s * a, -s * 1.15), "body", ("leg", turn, 0.4))
            p.box(name, (-3, -2, -3), (6, 14, 6), root)
            p.part(name + "_shin", (0, 11, 0), (0, 0, s * 1.0), name)
            p.box(name + "_shin", (-2, -1, -2), (4, 11, 4), root)
            p.part(name + "_foot", (0, 9, 0), (0, 0, -s * 0.75), name + "_shin")
            p.box(name + "_foot", (-1.5, 0, -1.5), (3, 7, 3), root)
    # Children on the stem.
    for n, (x, y, z, turn) in enumerate(((-7, 6, -3, 1.2), (7, 2, 2, -1.2), (4, 8, 7, 0.2), (-5, 0, 7, 0.4), (6, 9, -6, -0.6))):
        q = p.part(f"child{n}", (x, y, z), (0.5 if z > 6 else 0, 0, -turn), "body", ("twitch", n * 1.4, 1.2))
        p.box(q, (-1, -4, -1), (2, 5, 2), stem)
        p.box(q, (-3, -7, -3), (6, 3, 6), cap)
        p.box(q, (-1.5, -8, -1.5), (3, 1, 3), dot)
    stand(p)
    p.paint()
    return p


# ---- Prismara: a spider that carries a geode ----
def prismara():
    p = Pal("prismara")
    shell = M("4a3a6a", "625088", "322648").spots("3c2e58", 0.2, 2).spots("7a66a4", 0.1, 1)
    plate = M("c8b8f0", "f0e8ff", "9a86cc").spots("ffffff", 0.15, 1).spots("a894dc", 0.15, 2)
    rock = M("5a5468", "706a80", "403c4c").spots("4a4558", 0.25, 2).spots("827c94", 0.08, 1)
    gem = M("d860f0", "f4a0ff", "a838d0").spots("ffd0ff", 0.15, 1).glow()
    pale = M("f0b0ff", "fff0ff", "d080f0").glow()
    blue = M("70a8ff", "b8d8ff", "4878e0").glow()
    p.part("body", (0, 0, -4), (0, 0, 0), None, ("nod", 0, 0.3))
    p.box("body", (-7, -4, -7), (14, 9, 14), shell)
    p.box("body", (-6, -6, -5), (12, 3, 11), plate)
    p.box("body", (-4, 4, -5), (8, 2, 10), rock)
    p.part("head", (0, 0, -7), (0.1, 0, 0), "body", ("look", 0, 0.6))
    p.box("head", (-5.5, -4, -8), (11, 8, 9), shell)
    p.box("head", (-4.5, -6, -7), (9, 3, 7), plate)
    for x, y, size in ((1.8, -2.6, 3), (4.4, -3.4, 2), (3.4, 0.6, 2)):
        for s in (-1, 1):
            p.box("head", (s * x - size / 2, y, -8.7), (size, size, 1), pale if size == 3 else gem)
    for side, s in SIDES:
        q = p.part("fang_" + side, (s * 2.6, 3, -7), (0.25, 0, -s * 0.1), "head", ("nod", s, 1.2))
        p.box(q, (-1.5, 0, -1.5), (3, 4, 3), shell)
        spike(p, "fangtip_" + side, (0, 4, 0), (PI + 0.25, 0, 0), q, 6, 2, plate, pale)
        q = p.part("palp_" + side, (s * 5, 2, -6), (-0.9, -s * 0.3, 0), "head", ("nod", s + 1, 1.4))
        p.box(q, (-1, 0, -1), (2, 8, 2), shell)
        p.box(q, (-1.5, 7, -1.5), (3, 4, 3), plate)
        for n in range(2):
            spike(p, f"brow_{side}{n}", (s * (2 + n * 2.4), -5.5, -4 + n * 2), (0.5, 0, s * (0.2 + n * 0.3)), "head", 6 - n, 2, plate, pale)
    # The rear is a geode: rock outside, broken open on top, crystals inside.
    p.part("abdomen", (0, -3, 6), (0.32, 0, 0), "body", ("nod", 2, 0.6))
    p.box("abdomen", (-9, -7, 2), (18, 14, 18), rock)
    p.box("abdomen", (-11, -5, 5), (22, 10, 12), rock)
    p.box("abdomen", (-7, -5, -1), (14, 10, 4), shell)
    p.box("abdomen", (-6, -5, 19), (12, 9, 4), rock)
    for s in (-1, 1):
        p.box("abdomen", (s * 8 - 2.5, -11, 4), (5, 6, 13), rock)
    p.box("abdomen", (-7, -10, 1), (14, 4, 4), rock)
    p.box("abdomen", (-6, -10, 16), (12, 4, 4), rock)
    p.box("abdomen", (-6, -8, 5), (12, 2, 11), pale)
    for n in range(13):
        a = n * 2.4
        r = 5.2 * math.sqrt(n / 13)
        spike(p, f"gem{n}", (math.cos(a) * r, -6.5, 10.5 + math.sin(a) * r), (-math.sin(a) * r * 0.09, 0.3 * n, math.cos(a) * r * 0.1), "abdomen", 16 - int(r * 1.6) - n % 3, 4 if n < 5 else 3, (gem, blue, pale)[n % 3], pale)
    for n, (x, y, z, rx, rz) in enumerate(((-11, 0, 8, 0, -1.3), (11, 0, 12, 0, 1.3), (-9, 5, 14, 0.3, -2), (9, 4, 7, 0, 2), (0, 0, 22, -1.5, 0))):
        spike(p, f"shard{n}", (x, y, z), (rx, 0, rz), "abdomen", 8, 3, gem, pale)
    # Mirrors on its shoulders.
    for side, s in SIDES:
        q = p.part("mirror_" + side, (s * 6, -6, 2), (0.35, -s * 0.5, s * 0.5), "body", ("twitch", s, 0.6))
        p.box(q, (-4, -10, -0.5), (8, 11, 1), M("dff4ff", "ffffff", "b0d8f0").stripes("a8d0ff", 1, 5).glow("a8d0ff"))
        p.box(q, (-5, -11, -0.3), (10, 1, 1), plate)
    # Four pairs of legs: up to the knee, then down to a point.
    for n in range(4):
        for side, s in SIDES:
            yaw = (0.95, 0.32, -0.32, -0.9)[n]
            turn = PI * (n % 2) + (0 if s < 0 else PI)
            name = f"leg{n}_{side}"
            p.part(name, (s * 6.5, 0, -5 + n * 3.4), (0, s * yaw, -s * 2.15), "body", ("leg", turn, 0.3))
            p.box(name, (-2, -2, -2), (4, 17, 4), shell)
            p.box(name, (-s * 2.6 - 1, 2, -1.5), (2, 11, 3), plate)
            p.part(name + "_shin", (0, 14, 0), (0, 0, s * 1.95), name)
            p.box(name + "_shin", (-1.5, -2, -1.5), (3, 16, 3), shell)
            spike(p, f"knee{n}_{side}", (0, -1, 0), (0, 0, s * 0.5), name + "_shin", 5, 2, gem, pale)
            p.part(name + "_foot", (0, 13, 0), (0, 0, s * 0.1), name + "_shin")
            p.box(name + "_foot", (-1, 0, -1), (2, 11, 2), plate)
            p.box(name + "_foot", (-0.5, 10, -0.5), (1, 3, 1), pale)
    stand(p)
    p.paint()
    return p


# ---- Ossuron: a giant of bones, its heart still beats ----
def ossuron():
    p = Pal("ossuron")
    bone = M("d6cba8", "ebe2c4", "a89c78").spots("bfb28c", 0.2, 2).spots("8f8462", 0.05, 1)
    old = M("b0a480", "c8bc98", "857a5a").spots("978b68", 0.25, 2)
    moss = M("6a7a44", "82945a", "4a5830").spots("586838", 0.2, 1)
    dark = M("241c18", "342a24", "16100e")
    heart = M("ff5a3a", "ff9060", "d02c20").spots("ffc890", 0.2, 1).glow()
    eye = M("ff7a3a", "ffc070").glow()
    p.part("body", (0, -10, 0), (0, 0, 0), None, ("nod", 0, 0.2))
    p.box("body", (-8, -3, -4), (16, 6, 9), bone)
    p.box("body", (-10, -5, -2), (4, 7, 6), old)
    p.box("body", (6, -5, -2), (4, 7, 6), old)
    for n in range(2):
        p.box("body", (-2.5, -8 - n * 5, -1), (5, 4, 5), old)
    # Leans forward, the ribs open to the front like two doors.
    p.part("chest", (0, -12, 1), (0.22, 0, 0), "body", ("nod", 1, 0.5))
    for n in range(4):
        p.box("chest", (-2.5, -4 - n * 5, 2), (5, 4, 5), bone)
        spike(p, f"spine{n}", (0, -2 - n * 5, 6), (-1.0, 0, 0), "chest", 6, 2, old)
    p.box("chest", (-4, -19, 1), (8, 4, 6), bone)
    p.part("heart", (0, -9, -2), (0, 0, 0.3), "chest", ("pulse", 0, 1.6))
    p.box("heart", (-3.5, -4, -3), (7, 8, 6), heart)
    p.box("heart", (-2, -6, -1.5), (3, 3, 3), M("a83828", "c85038").glow())
    for side, s in SIDES:
        r = p.part("ribs_" + side, (s * 2, 0, 3), (0, 0, 0), "chest", ("twitch", s, 0.2))
        for n in range(5):
            w = (9, 11, 12, 11, 9)[n]
            y = -17 + n * 4
            p.box(r, (0 if s > 0 else -w, y, -1), (w, 2, 3), bone)
            p.box(r, (s * w - (2 if s > 0 else 0), y + 0.5, -11), (2, 2, 12), bone)
            p.box(r, (s * (w - 3) - (4 if s > 0 else 0), y + 1, -12), (4, 2, 2), old)
        # Shoulder blades and arms.
        p.box("chest", (s * 11 - 5, -21, -1), (10, 5, 9), old)
        p.box("chest", (s * 12 - 3, -22, 0), (6, 2, 7), moss)
        a = p.part("arm_" + side, (s * 16, -18, 2), (-0.1, 0, -s * 0.14), "chest", ("arm", 0 if s < 0 else PI, 0.6))
        p.box(a, (-3.5, -3, -3.5), (7, 6, 7), bone)
        p.box(a, (-2, 2, -2), (4, 17, 4), bone)
        f = p.part("elbow_" + side, (0, 19, 0), (-0.45, 0, 0), a)
        p.box(f, (-3, -2, -3), (6, 5, 6), old)
        p.box(f, (-2.6, 2, -1), (2, 15, 2), bone)
        p.box(f, (0.8, 2, -1), (2, 15, 2), bone)
        h = p.part("fist_" + side, (0, 18, 0), (-0.1, 0, 0), f)
        p.box(h, (-3.5, -1, -3), (7, 6, 6), bone)
        for n in range(3):
            p.box(h, (-3.5 + n * 2.5, 4, -4), (2, 4, 3), old)
        limb(p, "leg_" + side, (s * 6.5, 1, 0), ((-0.12, 0, -s * 0.06), (0.22, 0, 0), (-0.1, 0, s * 0.06)), ((5, 17, 5), (4, 16, 4), (8, 4, 12)), (bone, bone, bone), 0 if s < 0 else PI, amount=0.4)
        p.box(f"leg_{side}", (-3.5, 13, -3.5), (7, 5, 7), old)
        p.box(f"leg_{side}_shin", (1.6, 1, 0), (1, 13, 2), old)
        for n in (-1, 0, 1):
            p.box(f"leg_{side}_foot", (n * 2.7 - 1, 1, -11), (2, 3, 4), old)
    # The club: a thigh bone with a head of two knobs.
    c = p.part("club", (0, 3, -1), (-1.25, 0, 0), "fist_r")
    p.box(c, (-2, -6, -2), (4, 32, 4), old)
    p.box(c, (-5.5, 22, -4), (6, 10, 8), bone)
    p.box(c, (-0.5, 21, -4), (6, 10, 8), bone)
    p.box(c, (-3, -8, -3), (6, 4, 6), bone)
    p.box(c, (-2.5, 6, -2.5), (5, 6, 5), M("6a4a34", "80583e").stripes("503828", 1, 2))
    # What it picks up in the fight: a scythe out of a rib, or a maul out of a skull.
    c = p.part("form1_scythe", (0, 3, -1), (-1.25, 0, 0), "fist_l")
    p.box(c, (-1.5, -8, -1.5), (3, 38, 3), old)
    for n in range(6):
        p.box(c, (-1, 26 + (n * n) // 5, -4 - n * 4), (2, 6 - n // 2, 5), bone)
    c = p.part("form2_maul", (0, 3, -1), (-1.25, 0, 0), "fist_l")
    p.box(c, (-2, -6, -2), (4, 28, 4), old)
    p.box(c, (-7, 20, -6), (14, 11, 12), bone)
    p.box(c, (-8, 23, -3), (16, 4, 6), old)
    for s in (-1, 1):
        p.box(c, (s * 3.5 - 1.5, 24, -6.6), (3, 3, 1), dark)
    # Skull of a titan, one horn is broken off.
    p.part("neck", (0, -19, 2), (0.1, 0, 0), "chest", ("nod", 1, 0.4))
    p.box("neck", (-2.5, -6, -2), (5, 7, 5), old)
    p.part("head", (0, -5, 0), (-0.25, 0, 0), "neck", ("look", 0, 1))
    p.box("head", (-7, -11, -8), (14, 10, 14), bone)
    p.box("head", (-6, -4, -13), (12, 5, 8), bone)
    p.box("head", (-7.5, -8, -10), (15, 2, 4), old)
    p.box("head", (-1.5, -5, -13.4), (3, 3, 1), dark)
    p.box("head", (-4, -12, -4), (6, 1, 7), moss)
    p.part("jaw", (0, 0, -2), (0.15, 0, 0), "head", ("nod", 1, 0.8))
    p.box("jaw", (-6, 0, -10), (12, 3, 9), old)
    for s in (-1, 1):
        p.box("jaw", (s * 5.5 - 1, -5, -2), (2, 7, 4), old)
        p.box("head", (s * 3.7 - 2, -6.4, -10.6), (4, 3, 3), dark)
        p.box("head", (s * 3.7 - 1, -5.6, -10.9), (2, 2, 1), eye)
    for n in range(5):
        p.box("head", (-5 + n * 2.2, 1, -12.8), (1, 2, 1), bone)
        p.box("jaw", (-4.6 + n * 2, -1.6, -9.8), (1, 2, 1), bone)
    horn = M("8a7a5c", "a4947a", "64563e").stripes("746448", 2, 3)
    for side, s, count in (("l", 1, 3), ("r", -1, 1)):
        pivot, parent = (s * 7, -7, 0), "head"
        for n in range(count):
            part = p.part(f"horn{n}_{side}", pivot, (0, 0, s * 0.35) if n == 0 else (0, s * 0.35, -s * 0.75), parent)
            w = 5 - n
            p.box(part, (0 if s > 0 else -8, -w / 2, -w / 2), (8, w, w), horn)
            pivot, parent = (s * 7.5, 0, 0), part
    stand(p)
    p.paint()
    return p


# ---- Karkathel: a hermit crab that lives in a sunken temple ----
def karkathel():
    p = Pal("karkathel")
    shell = M("9a4a3c", "b86050", "6e3228").spots("823c30", 0.2, 2).spots("d08068", 0.08, 1)
    joint = M("d09070", "e8ac88", "a86c50")
    edge = M("e8d8c0", "fff0dc", "c0a888")
    stone = M("7e9a94", "98b4ac", "5a726e").spots("6a8680", 0.2, 2).spots("4e7e60", 0.12, 2)
    trim = M("b8c8ba", "d4e2d4", "8a9c90").spots("9ab0a4", 0.2, 1)
    roof = M("3a7078", "4c8a92", "285058").stripes("2e5e66", 0, 4).spots("5aa09a", 0.08, 1)
    light = M("8af0e0", "d0fff4", "50d0c4").spots("e8fffa", 0.2).glow()
    coral, weed = M("e87a7a", "ffa098", "b85458"), M("3f7a4a", "54955c", "2c5a36")
    dark = M("20181c", "30262a")
    p.part("body", (0, 5, 0), (0, 0, 0), None, ("nod", 0, 0.2))
    p.box("body", (-10, -5, -12), (20, 10, 16), shell)
    p.box("body", (-8, 3, -11), (16, 4, 13), joint)
    p.box("body", (-8, -7, -11), (16, 3, 10), shell)
    p.part("head", (0, -3, -11), (0, 0, 0), "body", ("look", 0, 0.4))
    p.box("head", (-6, -2, -4), (12, 7, 6), shell)
    p.box("head", (-4, 3, -5), (8, 4, 3), joint)
    for side, s in SIDES:
        q = p.part("eye_" + side, (s * 3.5, -2, -2), (0.2, 0, s * 0.2), "head", ("twitch", s, 1.4))
        p.box(q, (-1, -8, -1), (2, 8, 2), joint)
        p.box(q, (-2, -11, -2), (4, 4, 4), dark)
        p.box(q, (-1.5, -10.4, -2.5), (3, 3, 1), light)
        q = p.part("feeler_" + side, (s * 2, 0, -4), (-0.9, -s * 0.4, 0), "head", ("twitch", s * 2, 1.6))
        p.box(q, (-0.5, -16, -0.5), (1, 16, 1), joint)
        q = p.part("mouth_" + side, (s * 1.6, 5, -5), (0.3, 0, s * 0.1), "head", ("nod", s, 2))
        p.box(q, (-1, 0, -1), (2, 5, 2), edge)
    # The great claw on the right is a wall, the small one on the left is quick.
    for side, s, k in (("r", -1, 1.0), ("l", 1, 0.55)):
        big = k == 1
        a = p.part("arm_" + side, (s * 9, 0, -9), (-0.2, s * (0.35 if big else 0.55), -s * 0.35), "body", ("arm", 0 if s < 0 else PI, 0.25))
        w = 8 if big else 5
        p.box(a, (-w / 2, -w / 2, -w - 6), (w, w, w + 8), shell)
        c = p.part("claw_" + side, (0, 0, -w - 5), (0.35, -s * (0.75 if big else 0.6), 0), a)
        if big:
            p.box(c, (-6, -8, -14), (12, 16, 15), shell)
            p.box(c, (-7, -6, -11), (14, 12, 10), shell)
            p.box(c, (-4.5, -7, -26), (9, 7, 13), shell)
            p.box(c, (-3, -5.5, -31), (6, 5, 6), edge)
            for n in range(4):
                p.box(c, (-2 + n % 2 * 2, -0.6, -25 + n * 3), (2, 3, 2), edge)
                spike(p, f"thorn{n}_r", (-4 + n * 2.6, -8, -4 - n % 2 * 5), (0.1, 0, -0.3 + n * 0.2), c, 5, 3, shell, edge)
            t = p.part("thumb_" + side, (0, 5, -12), (0.12, 0, 0), c, ("nod", 0, 0.8))
            p.box(t, (-3.5, -3, -12), (7, 6, 13), shell)
            p.box(t, (-2, -3, -17), (4, 4, 6), edge)
        else:
            p.box(c, (-3, -4, -7), (6, 8, 8), shell)
            p.box(c, (-2, -3.5, -16), (4, 3, 10), edge)
            t = p.part("thumb_" + side, (0, 2, -6), (0.2, 0, 0), c, ("nod", 1, 1.2))
            p.box(t, (-1.5, -1, -9), (3, 3, 10), edge)
    for n in range(3):
        for side, s in SIDES:
            yaw = (0.35, -0.15, -0.65)[n]
            turn = PI * (n % 2) + (0 if s < 0 else PI)
            name = f"leg{n}_{side}"
            p.part(name, (s * 9.5, 1, -5 + n * 4), (0, s * yaw, -s * 1.95), "body", ("leg", turn, 0.3))
            p.box(name, (-2.5, -2, -2.5), (5, 15, 5), shell)
            p.part(name + "_shin", (0, 12, 0), (0, 0, s * 1.6), name)
            p.box(name + "_shin", (-2, -1.5, -2), (4, 12, 4), shell)
            p.box(name + "_shin", (-2.5, -2, -2.5), (5, 4, 5), joint)
            p.part(name + "_foot", (0, 10, 0), (0, 0, s * 0.2), name + "_shin")
            p.box(name + "_foot", (-1.5, 0, -1.5), (3, 9, 3), edge)
    # What is under the house: soft and curled up.
    end, _ = chain(p, "rump", (0, 0, 3), [((14, 9, 7), joint, 0.1, 0), ((11, 8, 7), joint, -0.25, 0.1), ((8, 6, 6), joint, -0.4, 0.15)], "body", 0.3)
    p.part("calm_house", (0, -5, 4), (-0.1, 0, 0), "body", ("nod", 1, 0.35))
    h = "calm_house"
    p.box(h, (-17, -3, -9), (34, 6, 30), stone)
    p.box(h, (-15, -6, -7), (30, 3, 26), trim)
    p.box(h, (-11, -20, -3), (22, 14, 18), stone)
    p.box(h, (-13, 3, -2), (26, 5, 20), stone)
    for n, (x, z) in enumerate(((-13, -5), (13, -5), (-13, 6), (13, 6), (-13, 17), (13, 17), (-4.5, -5), (4.5, -5))):
        broken = n in (3, 4)
        p.box(h, (x - 1.5, -9 if broken else -20, z - 1.5), (3, 3 if broken else 14, 3), trim)
        p.box(h, (x - 2, -7, z - 2), (4, 1, 4), stone)
    for s in (-1, 1):
        for z in (0, 7):
            p.box(h, (s * 11 - 0.5, -16, z), (1, 7, 3), light)
    p.box(h, (-3, -16, -3.6), (6, 10, 1), light)
    p.box(h, (-2, -17, 14.8), (4, 8, 1), light)
    p.box(h, (-16, -23, -8), (32, 3, 28), trim)
    p.part("dome", (0, -23, 6), (0, 0, 0), h)
    p.box("dome", (-11, -4, -11), (22, 4, 22), roof)
    p.box("dome", (-9, -8, -9), (18, 4, 18), roof)
    p.box("dome", (-6, -11, -6), (12, 3, 12), roof)
    p.box("dome", (-1.5, -15, -1.5), (3, 4, 3), light)
    for n, (x, y, z, rx, rz, long) in enumerate(((-15, -3, 14, 0, -0.6, 10), (15, -3, 2, 0.2, 0.7, 9), (12, -23, 16, -0.3, 0.3, 7), (-14, -23, -5, 0.2, -0.3, 6))):
        spike(p, f"coral{n}", (x, y, z), (rx, 0, rz), h, long, 3, coral)
        spike(p, f"coralb{n}", (0, -long // 2, 0), (0.3, 0, 0.9 if n % 2 else -0.9), f"coral{n}", 5, 2, coral)
    for n in range(7):
        q = p.part(f"weed{n}", (-15 + n * 5, -20, -8.6 if n % 2 else 20.2), (0, 0, 0), h, ("dangle", n, 0.8))
        p.box(q, (-1, 0, -0.5), (2, 7 + n * 3 % 6, 1), weed)
    stand(p)
    p.paint()
    return p


# ---- Hrimgard: a mammoth with a crown of ice ----
def hrimgard():
    p = Pal("hrimgard")
    fur = M("5c6c84", "8a9cb4", "3e4a5e").spots("4c5a70", 0.25, 2).stripes("6a7c96", 0, 4)
    shag = M("74869e", "a8bad0", "52627a").stripes("5e7088", 0, 3).low("c8dcec", 2)
    snow = M("e8f4fc", "ffffff", "c0d8e8").spots("d0e6f4", 0.2, 1)
    ice = M("8ad0f4", "c8f0ff", "5aa8dc").spots("e0faff", 0.15, 1).glow()
    pale = M("d0f4ff", "ffffff", "a0dcf8").glow()
    tusk = M("e4eef4", "ffffff", "b4c8d4").spots("6ac8ff", 0.16, 1).glow("6ac8ff")
    skin, dark = M("4a566a", "5c6a80", "364052"), M("1c2430", "2a3442")
    p.part("body", (0, -14, 2), (0, 0, 0), None, ("nod", 0, 0.2))
    p.box("body", (-12, -11, -13), (24, 22, 16), fur)
    p.box("body", (-11, -8, 2), (22, 19, 17), fur)
    p.box("body", (-9, -15, -11), (18, 5, 13), snow)
    p.box("body", (-7, -10, 3), (14, 3, 13), snow)
    for side, s in SIDES:
        for n in range(4):
            q = p.part(f"fur{n}_{side}", (s * 12, 2, -10 + n * 8), (0, 0, s * 0.1), "body", ("twitch", n, 0.35))
            p.box(q, (-1, -3, -4), (2, 15 + n % 2 * 3, 8), shag)
    for n in range(5):
        spike(p, f"back{n}", ((-1) ** n * 3, -14 if n < 3 else -10, -8 + n * 5), (-0.35, 0, (-1) ** n * 0.25), "body", 10 - n, 4, ice, pale)
    p.part("head", (0, -9, -13), (0.12, 0, 0), "body", ("look", 0, 0.5))
    p.box("head", (-9, -12, -13), (18, 19, 15), fur)
    p.box("head", (-7, -16, -10), (14, 5, 11), snow)
    p.box("head", (-6.5, -6, -16), (13, 11, 4), skin)
    p.box("head", (-7.5, -8.4, -14.6), (15, 3, 3), shag)
    p.part("jaw", (0, 6, -7), (0.1, 0, 0), "head", ("nod", 1, 0.6))
    p.box("jaw", (-4, 0, -6), (8, 5, 8), skin)
    p.part("crown", (0, -14, -7), (0, 0, 0), "head")
    for n in range(7):
        a = (n - 3) / 3
        spike(p, f"crown{n}", (a * 7.5, 0, 4 * abs(a) - 2), (0.12, 0, a * 0.6), "crown", 15 - abs(n - 3) * 3 + n % 2, 4 if n in (2, 3, 4) else 3, ice, pale)
    p.box("crown", (-8, -1, -4), (16, 3, 6), M("a8dcf4", "e0f8ff").glow())
    for side, s in SIDES:
        p.box("head", (s * 7 - 1.5, -5, -14), (3, 3, 2), pale)
        q = p.part("ear_" + side, (s * 9, -8, -4), (0, s * 0.35, s * 0.12), "head", ("twitch", s, 1.4))
        p.box(q, (-1, -1, -1), (2, 14, 9), shag)
        # Tusks in five steps: down, forward, up and inwards.
        pivot, parent = (s * 5.5, 5, -13), "head"
        for n, (pitch, yaw, long, w) in enumerate(((0.75, -0.25, 9, 5), (-0.35, -0.12, 10, 5), (-0.5, 0.15, 10, 4), (-0.55, 0.35, 9, 3), (-0.5, 0.35, 7, 2))):
            t = p.part(f"tusk{n}_{side}", pivot, (pitch, s * yaw, 0), parent)
            p.box(t, (-w / 2, -w / 2, -long), (w, w, long + 1), tusk if n < 4 else pale)
            pivot, parent = (0, 0, -long + 0.5), t
    # Seven pieces of trunk.
    pivot, parent = (0, 2, -15), "head"
    for n in range(7):
        w = 8 - n * 0.8
        t = p.part(f"trunk{n}", pivot, ((-0.25, 0.1, 0.08, 0.02, -0.12, -0.35, -0.4)[n], 0, 0), parent, ("dangle", n * 0.5, 0.35))
        w = round(w)
        p.box(t, (-w / 2, -1, -w / 2), (w, 7, w), skin.stripes("3c4658", 1, 2))
        pivot, parent = (0, 5.4, 0), t
    p.box("trunk6", (-1.5, 5.4, -1.5), (3, 1, 3), dark)
    for side, s in SIDES:
        turn = 0 if s < 0 else PI
        for name, z, ph in (("foreleg_", -7, turn), ("hindleg_", 13, PI - turn)):
            f = limb(p, name + side, (s * 7.5, 8, z), ((0.05, 0, 0), (-0.1, 0, 0), (0.05, 0, 0)), ((9, 14, 10), (8, 12, 8), (10, 5, 11)), (fur, skin, skin), ph, amount=0.35)
            p.box(f + "_shin", (-5, -1, -5), (10, 6, 10), shag)
            for n in (-1, 0, 1):
                p.box(f + "_foot", (n * 3 - 1.5, 2, -8.6), (3, 3, 2), ice)
    chain(p, "tail", (0, -4, 18), [((3, 3, 6), fur, -0.9, 0), ((2, 2, 7), fur, -0.3, 0), ((4, 4, 5), shag, 0, 0)], "body", 0.7)
    stand(p)
    p.paint()
    return p


# ---- Nihilex: an eye behind lids of obsidian, three rings, four hands ----
def nihilex():
    p = Pal("nihilex")
    ball = M("e4dcec", "f8f4fc", "b0a4c0").spots("b070c8", 0.05, 1).spots("d4c8e0", 0.15, 2)
    iris = M("9a3cf0", "c880ff", "6a20c0").spots("e0a8ff", 0.2, 1).glow()
    hot = M("f0c8ff", "ffffff", "d090ff").glow()
    pupil = M("08040e", "120a1c", "050308")
    lid = M("1c1428", "322444", "100a18").spots("4a3468", 0.12, 2).spots("8a50d0", 0.03, 1).glow("8a50d0")
    metal = M("2a2038", "3e3052", "181222").spots("4c3a64", 0.12, 1)
    line = M("a050f0", "d8a0ff", "7030c0").glow()
    hand = M("2c2240", "443460", "1a1428").spots("5a4680", 0.1, 1)
    # Floats: the middle of the eye is four blocks above the ground.
    p.part("body", (0, -4, 0), (0, 0, 0), None, ("nod", 0, 0.5))
    p.part("head", (0, 0, 0), (0, 0, 0), "body", ("look", 0, 1))
    p.box("head", (-9, -9, -9), (18, 18, 18), ball)
    p.box("head", (-7, -7, -11), (14, 14, 3), ball)
    p.box("head", (-7, -11, -7), (14, 22, 14), ball)
    p.box("head", (-11, -7, -7), (22, 14, 14), ball)
    p.part("iris", (0, 0, -11), (0, 0, 0), "head", ("pulse", 0, 0.5))
    p.box("iris", (-5, -5, -1), (10, 10, 2), iris)
    p.box("iris", (-6, -3, -0.8), (12, 6, 2), iris)
    p.box("iris", (-3, -6, -0.8), (6, 12, 2), iris)
    p.part("pupil", (0, 0, -1), (0, 0, 0), "iris")
    ring(p, "pupil", 6, 1, 1, -0.6, hot)
    p.box("pupil", (-1.5, -3.5, -0.9), (3, 7, 2), pupil)
    for name, s in (("lid_up", -1), ("lid_down", 1)):
        q = p.part(name, (0, 0, 0), (s * 0.42, 0, 0), "head", ("nod", s, 0.4))
        p.box(q, (-10.5, -12 if s < 0 else 5, -12.5), (21, 7, 21), lid)
        p.box(q, (-8, -13.5 if s < 0 else 11, -8), (16, 3, 15), lid)
        for n in range(5):
            spike(p, f"{name}{n}", (-8 + n * 4, s * 8, -12), (PI / 2 + s * 0.35, 0, 0), q, 5 + (n == 2) * 2, 2, lid, line)
    p.box("head", (-10, -10, 5), (20, 20, 6), lid)
    for n in range(6):
        a = n * PI / 3
        spike(p, f"thorn{n}", (math.sin(a) * 6, math.cos(a) * 6, 10), (-PI / 2 + math.cos(a) * 0.5, 0, 0), "head", 9, 3, lid, line)
    # Three rings that turn against each other: every one is a frame of eight pieces.
    for n, (size, tilt, roll, speed) in enumerate(((17, 0.5, 0.2, 0.3), (21, -0.45, 0.9, -0.22), (26, 1.02, -0.25, 0.16))):
        holder = p.part(f"orbit{n}", (0, 0, 0), (tilt, roll, 0), "body")
        r = p.part(f"ring{n}", (0, 0, 0), (0, 0, 0), holder, ("spin", 0, speed))
        for i in range(8):
            q = p.part(f"ring{n}_{i}", (0, 0, 0), (0, 0, i * PI / 4), r)
            w = round(size * 0.84)
            p.box(q, (-w / 2, -size - 1, -1.5), (w, 2, 3), metal)
            if i % 2 == 0:
                p.box(q, (-w / 2 + 2, -size + 1, -0.5), (w - 4, 1, 1), line)
            else:
                p.box(q, (-1.5, -size - 2, -2), (3, 4, 4), line)
    for side, s in SIDES:
        for n in range(2):
            h = p.part(f"palm{n}_{side}", (s * (21 - n * 2), 8 - n * 18, -10 + n * 4), (0.2, 0, s * (0.35 if n == 0 else 0.75)), "body", ("dangle", n * 2 + s, 0.8))
            p.box(h, (-4, -4, -2), (8, 9, 4), hand)
            p.box(h, (-2, -2, -2.5), (4, 4, 1), line)
            for i in range(4):
                f = p.part(f"finger{n}{i}_{side}", (-3 + i * 2, 5, 0), (-0.25, 0, 0), h, ("nod", i, 1.5))
                p.box(f, (-1, 0, -1), (2, 6 - (i in (0, 3)), 2), hand)
                g = p.part(f"tip{n}{i}_{side}", (0, 5, 0), (-0.5, 0, 0), f)
                p.box(g, (-0.5, 0, -0.5), (1, 5, 1), line)
            t = p.part(f"thumb{n}_{side}", (-s * 4, 0, 0), (-0.2, 0, s * 0.9), h)
            p.box(t, (-1, 0, -1), (2, 6, 2), hand)
    p.paint()
    return p


# ---- One of Mycelia's children, drawn like a companion ----
def sporeling():
    p = Pal("sporeling")
    cap, stem, dot = M("5a3a78", "74509a", "3c2654").spots("4a2e66", 0.2, 2), M("d8ccd8", "ece2ec", "b0a0b4"), M("7af0d8", "c0fff0", "48c8b4").glow()
    p.part("body", (0, 17, 0), (0, 0, 0), None, ("nod", 0, 0.6))
    p.box("body", (-3, -4, -3), (6, 8, 6), stem)
    for s in (-1, 1):
        p.box("body", (s * 1.6 - 0.5, -1.5, -3.4), (1, 2, 1), M("241830"))
    p.part("cap", (0, -4, 0), (0.08, 0, 0), "body", ("nod", 1, 1))
    p.box("cap", (-6, -3, -6), (12, 4, 12), cap)
    p.box("cap", (-4, -5, -4), (8, 2, 8), cap)
    for x, y, z in ((-3, -5.6, 1), (2, -5.6, -3), (3.5, -3.6, 3.5), (-5.5, -3.6, -4)):
        p.box("cap", (x, y, z), (2, 1, 2), dot)
    for side, s in SIDES:
        a = p.part("arm_" + side, (s * 3, -1, 0), (0, 0, -s * 0.5), "body", ("arm", 0 if s < 0 else PI, 1))
        p.box(a, (-1, 0, -1), (2, 5, 2), stem)
        l = p.part("leg_" + side, (s * 1.6, 21, 0), (0, 0, 0), None, ("leg", 0 if s < 0 else PI, 0.8))
        p.box(l, (-1, 0, -1.5), (2, 3, 3), stem)
    p.paint()
    return p


BEASTS = {f.__name__: f for f in (vespergong, cindrak, mycelia, prismara, ossuron, karkathel, hrimgard, nihilex)}


def picture(path, *names):
    rows = [f() for name, f in BEASTS.items() if not names or name in names]
    img = Image.new("RGB", (1500, 620 * len(rows)))
    draw = ImageDraw.Draw(img)
    for row, beast in enumerate(rows):
        y = row * 620
        for k in range(620):
            draw.line((0, y + k, 1500, y + k), fill=tuple(int(c * (0.8 + k / 620)) for c in (52, 58, 74)))
        for x, top, size, yaw, pitch in ((0, 0, 620, 0.62, 0.22), (620, 0, 440, 0, 0.05), (1060, 0, 440, PI / 2, 0.08), (760, 340, 280, 2.6, 0.5)):
            view = beast.preview(size, yaw, pitch, 99, 8)
            img.paste(view, (x, y + top), view)
        draw.text((20, y + 14), beast.name, fill="white", font_size=36)
        print(beast.name, len(beast.boxes), "boxes, texture", beast.size)
    img.save(path)


if __name__ == "__main__":
    picture(*sys.argv[1:])
