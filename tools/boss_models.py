"""The models of the bosses. tools/bosses.py writes them into the game.

    python3 tools/boss_models.py picture.png            # or only one: picture.png solareth

Same units as in pal_models.py. In the game they are drawn 2.5 times as large (BossKind.scale).
"""
import math
import sys

from PIL import Image, ImageDraw

from pal_kit import Eyes, Mat as M, Pal

PI = math.pi
SIDES = (("r", -1), ("l", 1))


def chain(p, name, start, segments, parent, wave=0.5):
    """Neck or tail: every segment (size, mat, pitch, yaw) hangs on the end of the one before. Towards -z if a length is negative."""
    pivot = start
    for n, (size, mat, pitch, yaw) in enumerate(segments):
        w, h, d = size
        part = p.part(f"{name}{n}", pivot, (pitch, yaw, 0), parent, ("wave", n * 0.6, wave))
        p.box(part, (-w / 2, -h / 2, min(0, d) - 1), (w, h, abs(d) + 2), mat)
        pivot, parent = (0, 0, d), part
    return parent, pivot


def claws(p, part, y, z, color, width=2.2):
    for x in (-width, 0, width):
        p.box(part, (x - 0.5, y, z - 3), (1, 2, 3), M(color))


def leg(p, name, s, x, y, z, thigh, shin, foot, mat, foot_mat, claw, phase):
    """Thigh leaning back, shin leaning forward, foot on the ground."""
    (tw, th, td), (sw, sh, sd), (fw, fh, fd) = thigh, shin, foot
    p.part(name, (s * x, y, z), (0.35, 0, -s * 0.12), "body", ("leg", phase, 0.5))
    p.box(name, (-tw / 2, -3, -td / 2), thigh, mat)
    p.part(name + "_shin", (0, th - 5, 0), (-0.75, 0, 0), name)
    p.box(name + "_shin", (-sw / 2, 0, -sd / 2), shin, mat)
    p.part(name + "_foot", (0, sh - 1, 0), (0.4, 0, s * 0.12), name + "_shin")
    p.box(name + "_foot", (-fw / 2, 0, -fd + 3), foot, foot_mat)
    claws(p, name + "_foot", fh - 2, -fd + 3, claw, fw / 2 - 1)


def stand(p):
    """Moves the body so that the feet touch the ground."""
    low = max((p.matrix(b["part"]) @ [b["pos"][0] + x * b["size"][0], b["pos"][1] + y * b["size"][1], b["pos"][2] + z * b["size"][2], 1])[1]
              for b in p.boxes if b["part"].endswith("_foot") for x in (0, 1) for y in (0, 1) for z in (0, 1))
    x, y, z = p.parts["body"]["pivot"]
    p.parts["body"]["pivot"] = (x, y + 24 - low, z)


# ---- Solareth: slender, feathered, sun fire ----
def solareth():
    p = Pal("solareth")
    coat = M("f1ede4", "fffdf6", "d9cfc0").spots("e4dccd", 0.12, 2)
    belly, gold = M("e9d9b4", "f6e8c6"), M("d9a441", "f4cf6e", "a87424")
    fire, ember = M("ff7a24", "ffae3c", "d84a14").back("ffe07a", 3).glow(), M("e2402a", "ff7238").glow()
    feather = M("ece6da", "fbf8f0").back("ff8a2c", 4).back("e2402a", 1).glow("ff8a2c", "e2402a")
    down = M("fbf7ee", "ffffff").back("f0c46a", 2)

    p.part("body", (0, -14, 0), (-0.12, 0, 0), None, ("nod", 0, 0.3))
    p.box("body", (-7, -7, -14), (14, 14, 16), coat)
    p.box("body", (-5.5, -5.5, 1), (11, 11, 15), coat)
    p.box("body", (-4.5, 6, -12), (9, 2, 14), belly)
    p.box("body", (-3, -2, -16), (6, 6, 2), gold)
    p.box("body", (-1.5, -0.5, -17), (3, 3, 1), ember)
    for n in range(4):
        p.part(f"back{n}", (0, -6.5 + n * 0.4, -9 + n * 6), (0.45, 0, 0), "body", ("nod", n, 0.5))
        p.box(f"back{n}", (-1, -4, 0), (2, 4, 8), feather)

    # Long neck with a mane.
    neck = [((8, 9, -9), coat, -0.75, 0), ((7, 8, -9), coat, -0.3, 0), ((6, 7, -9), coat, 0.1, 0), ((6, 6, -7), coat, 0.3, 0)]
    end, tip = chain(p, "neck", (0, -3, -12), neck, "body", 0.25)
    for n, (size, _, _, _) in enumerate(neck):
        p.box(f"neck{n}", (-size[0] / 2 + 1, size[1] / 2, size[2]), (size[0] - 2, 1, -size[2]), belly.stripes("d9a441", 2, 4))
    for n in range(4):
        for s in (-1, 1):
            part = p.part(f"mane{n}{s}", (s * 2.5, -3, -3), (0.5, s * 0.45, 0), f"neck{n}", ("twitch", n, 0.8))
            p.box(part, (-1.5, -1, 0), (3, 1, 11 - n), down)
        part = p.part(f"mane{n}", (0, -3.5, -3), (0.65, 0, 0), f"neck{n}", ("nod", n, 0.8))
        p.box(part, (-1.5, -1, 0), (3, 2, 10 - n), feather)
    # Wedge-shaped head: heavy brows, narrow glowing eyes, open jaws full of teeth.
    dark, tooth, glow = M("5c1a14", "7a261a", "3a0e0a"), M("fff6e0", "ffffff", "e0d0b0"), M("ff3a10", "ffb030").front("ffe070", 1).glow()
    p.part("head", tip, (0.68, 0, 0), end, ("look", 0, 1), scale=0.87)
    p.box("head", (-4.5, -4, -7), (9, 7, 9), coat)
    p.box("head", (-3.5, -2.5, -13), (7, 4, 7), coat)
    p.box("head", (-2.5, -1.8, -19), (5, 3, 7), coat)
    p.box("head", (-1.5, -3, -14), (3, 1, 9), gold)
    p.box("head", (-2, 0.8, -18), (4, 1, 13), dark)
    nose = p.part("nose", (0, -1.8, -17), (-0.5, 0, 0), "head")
    p.box(nose, (-1, -4, -1), (2, 4, 2), gold.high("fff0b0", 1))
    p.part("jaw", (0, 2.2, -5), (0.5, 0, 0), "head", ("nod", 1, 0.5))
    p.box("jaw", (-3, 0, -7), (6, 2, 8), coat)
    p.box("jaw", (-2, 0, -13), (4, 2, 7), coat)
    p.box("jaw", (-1.5, -0.5, -12), (3, 1, 11), ember)
    chin = p.part("chin", (0, 1.5, -11), (0.9, 0, 0), "jaw")
    p.box(chin, (-0.5, 0, 0), (1, 5, 2), gold)
    for side, s in SIDES:
        for x, z, long in ((2, -18.7, 4), (2.2, -15, 2), (3, -12.6, 3), (3, -9.5, 2)):
            p.box("head", (s * x - 0.5, 1, z), (1, long, 1), tooth)
        for z, long in ((-12.7, 3), (-9.5, 2), (-6.5, 2)):
            p.box("jaw", (s * (1.4 if z < -8 else 2.3) - 0.5, -long + 0.5, z), (1, long, 1), tooth)
        # The brow drops towards the snout and shades the eye below it.
        socket = p.part("socket_" + side, (s * 4, -1.6, -6.5), (0.38, 0, 0), "head")
        p.box(socket, (-1, -1, -2), (2, 2, 6), dark)
        p.box(socket, (-1.3 if s < 0 else -0.7, -0.3, -2.4), (2, 1, 5), glow)
        brow = p.part("brow_" + side, (s * 3.8, -3, -6.5), (0.42, -s * 0.12, -s * 0.15), "head")
        p.box(brow, (-1.5, -1.2, -4), (3, 2, 9), gold)
        spike = p.part("browspike_" + side, (0, -0.5, 4), (0.35, s * 0.2, 0), brow)
        p.box(spike, (-1, -1, 0), (2, 2, 6), gold.back("fff0b0", 2))
        # Two pairs of horns, swept back and curving up at the end.
        for n, (x, y, pitch, yaw, first, second) in enumerate(((2.8, -3.5, 0.5, 0.25, 10, 10), (4, -1, 0.1, 0.5, 7, 7))):
            h = p.part(f"horn_{side}{n}", (s * x, y, 0), (pitch, s * yaw, 0), "head")
            p.box(h, (-1.5, -1.5, 0), (3, 3, first), gold)
            t = p.part(f"horntip_{side}{n}", (0, 0, first - 1), (0.45, -s * 0.2, 0), h)
            p.box(t, (-1, -1, 0), (2, 2, second), gold.back("fff0b0", 3))
        for n in range(3):
            b = p.part(f"cheek_{side}{n}", (s * 4, 0.5 + n * 1.4, -1), (0.1 - n * 0.3, s * (0.75 - n * 0.15), 0), "head", ("twitch", n, 0.6))
            p.box(b, (-0.5, -1, 0), (1, 2, 9 - n * 2), feather)

    # The sun disc floats behind the shoulders.
    # The halo tilts, the sun turns inside it.
    p.part("halo", (0, -27, 7), (-0.1, 0, 0), "body")
    p.part("sun", (0, 0, 0), (0, 0, 0), "halo", ("spin", 0, 0.25))
    for n in range(12):
        ray = p.part(f"ray{n}", (0, 0, 0), (0, 0, n * PI / 6), "sun")
        p.box(ray, (-3, -12, -0.5), (6, 2, 1), M("d9a441", "f4cf6e", "a87424").glow())
        p.box(ray, (-1, -17 if n % 2 else -20, -0.5), (2, 5 if n % 2 else 8, 1), M("ffae3c").high("fff0b0", 2).glow())

    # A large and a small pair of feathered wings.
    for pair, (z, y, scale, lift, sweep) in enumerate(((-7, -5, 1.0, 0.85, 0.05), (7, -3, 0.62, 0.3, -0.4))):
        for side, s in SIDES:
            tag = f"{side}{pair}"
            arm, fore, hand = (round(v * scale) for v in (16, 18, 14))
            a = p.part("wing_" + tag, (s * 6, y, z), (0.3, s * sweep, -s * lift), "body", ("flap", 0 if s > 0 else PI, 0.35))
            f = p.part("fore_" + tag, (s * arm, 0, 0), (0, s * 0.3, s * 0.12), a)
            h = p.part("hand_" + tag, (s * fore, 0, 0), (0, -s * 0.45, s * 0.12), f)
            for part, length, thick in ((a, arm, 4), (f, fore, 3), (h, hand, 2)):
                p.box(part, (0 if s > 0 else -length, -thick / 2, -thick / 2), (length, thick, thick), coat)
            p.box(f, (s * 0 - 1.5, -2.5, -2.5), (3, 5, 4), gold)
            spread = [(a, arm, 0.25 + 0.5 * n / 4, 17 + n, 0.0) for n in range(4)] + [(f, fore, n / 4 + 0.1, 21 + n * 2, 0.12) for n in range(4)] \
                + [(h, hand, n / 4 + 0.1, 29 + n, 0.3 + n * 0.26) for n in range(5)]
            for n, (part, length, at, long, fan) in enumerate(spread):
                q = p.part(f"feather_{tag}_{n}", (s * length * min(at, 1), 0.2 + (n % 2) * 0.7, 0), (-0.03, s * fan, 0), part)
                p.box(q, (-2.5, 0, 0), (5, 1, round(long * scale)), feather)
                if n % 13 < 9:
                    p.box(q, (-2, -1, 0), (4, 1, round(long * scale * 0.45)), down)

    for side, s in SIDES:
        turn = 0 if s < 0 else PI
        leg(p, "foreleg_" + side, s, 6, 3, -9, (5, 15, 6), (4, 13, 4), (5, 3, 7), coat, gold, "7a4a20", turn)
        leg(p, "hindleg_" + side, s, 5.5, 3, 11, (6, 16, 8), (4, 13, 4), (5, 3, 7), coat, gold, "7a4a20", PI - turn)
        for name in ("foreleg_", "hindleg_"):
            q = p.part(name + "plume_" + side, (0, 4, 1), (0.5, s * 0.2, 0), name + side + "_shin")
            p.box(q, (-1.5, 0, 0), (3, 1, 8), feather)

    tail = [((9, 9, 9), coat, -0.05, 0.05), ((7, 7, 10), coat, 0.12, 0.12), ((5, 5, 10), coat, 0.12, 0.14), ((4, 4, 10), coat, 0.1, 0.14), ((3, 3, 8), gold, 0.05, 0.1)]
    end, tip = chain(p, "tail", (0, -1, 14), tail, "body", 0.6)
    for n in range(1, 4):
        for s in (-1, 1):
            q = p.part(f"tailplume{n}{s}", (s * 2, -1, 3), (0.1, s * 0.6, 0), f"tail{n}", ("twitch", n, 1))
            p.box(q, (-1.5, 0, 0), (3, 1, 11), down)
    for n in range(7):
        q = p.part(f"flame{n}", (tip[0], tip[1] + (n % 2) * 0.6, tip[2]), (0.05, (n - 3) * 0.27, 0), end, ("twitch", n, 1.2))
        p.box(q, (-2, 0, 0), (4, 1, 22 - abs(n - 3) * 3), fire)
    stand(p)
    p.paint()
    return p


# ---- Noctyrr: a scaly dragon that stands upright, yellow lightning ----
def noctyrr():
    p = Pal("noctyrr")
    hide = M("23252b", "30333b", "17181d").spots("2c2f37", 0.14, 2)
    plate = M("3d434f", "586070", "1d2027").low("14161b", 1)
    bolt, core = M("ffc81e", "ffe67a", "d08a10").spots("fff3b8", 0.15).glow(), M("ffe45a", "fffbd8").spots("ffffff", 0.25).glow()
    bone, claw = M("b9b2a0", "dcd6c4", "7c7666"), "e6dfcc"
    blade = M("333946", "4a5262", "1d2027").low("ffc81e", 3).low("fff0a0", 1).glow("ffc81e", "fff0a0")

    # Hips and legs: thigh forward, shin back, ankle forward, like a raptor.
    p.part("body", (0, -14, 0), (0, 0, 0), None, ("nod", 0, 0.2))
    p.box("body", (-9, -7, -7), (18, 13, 15), hide)
    p.box("body", (-4, -3, -8.5), (8, 11, 2), plate)
    for side, s in SIDES:
        name = "leg_" + side
        p.part(name, (s * 9, 0, 0), (-0.6, -s * 0.5, -s * 0.24), "body", ("leg", 0 if s < 0 else PI, 0.4))
        p.box(name, (-5.5, -5, -7), (11, 20, 13), hide)
        p.box(name, (s * 1.5 - 5, -6, -8), (10, 13, 12), plate)
        p.part(name + "_shin", (0, 13, -1), (1.1, 0, 0), name)
        p.box(name + "_shin", (-4, -2, -4), (8, 16, 8), hide)
        p.box(name + "_shin", (-4.5, -4, -6), (9, 8, 4), plate)
        p.box(name + "_shin", (-0.5, 4, -4.4), (1, 8, 1), bolt)
        p.part(name + "_ankle", (0, 12, 1), (-0.95, 0, 0), name + "_shin")
        p.box(name + "_ankle", (-3, -1, -3), (6, 12, 6), hide)
        p.part(name + "_foot", (0, 9, 0), (0.45, 0, s * 0.18), name + "_ankle")
        p.box(name + "_foot", (-5.5, 0, -11), (11, 4, 15), plate)
        for x in (-4, 0, 4):
            p.box(name + "_foot", (x - 1, 1, -15), (2, 3, 5), M(claw))
        p.box(name + "_foot", (-1, 1, 3), (2, 3, 4), M(claw))

    # Upright body, broad shoulders over a narrow waist, with belly plates in front and scales along the back.
    belly = M("6a6f78", "868c96", "3c4048").low("2a2d34", 1)
    p.part("torso", (0, -4, 0), (0.06, 0, 0), "body", ("nod", 1, 0.3))
    p.box("torso", (-6.5, -15, -5.5), (13, 17, 11), hide)
    p.part("chest", (0, -13, 0), (0.12, 0, 0), "torso")
    p.box("chest", (-12, -17, -8), (24, 13, 15), hide)
    p.box("chest", (-9, -5, -7), (18, 7, 13), hide)
    p.box("chest", (-8, -20, -6), (16, 4, 12), hide)
    for s in (-1, 1):
        q = p.part(f"pectoral{s}", (s * 6.2, -11, -8), (0.12, 0, s * 0.12), "chest")
        p.box(q, (-5, -5, -2), (10, 9, 3), plate)
    for part, rows, w, z in (("torso", (-13, -9, -5, -1), 9, -6.7), ("chest", (-15, -11, -7, -3), 6, -9.6)):
        for y in rows:
            p.box(part, (-w / 2, y, z), (w, 4, 2), belly)
    for s in (-1, 1):
        for y, h, x in ((-14, 5, 3.6), (-9, 5, 3.9)):
            p.box("chest", (s * x - 0.5, y, -10.6), (1, h, 1), bolt)
    for part, ys, w, z in (("chest", (-14, -8, -2), 11, 7), ("torso", (-9, -3), 10, 6)):
        for n, y in enumerate(ys):
            q = p.part(f"scale_{part}{n}", (0, y, z), (-0.45, 0, 0), part)
            p.box(q, (-w / 2, -4, 0), (w, 8, 3), plate)
            t = p.part(f"spine_{part}{n}", (0, 0, 2), (-0.6, 0, 0), q)
            p.box(t, (-1, -1.5, 0), (2, 3, 7), bolt.back("fff3b8", 2))
    for s in (-1, 1):
        for n, (y, z) in enumerate(((-13, 1), (-8, 3), (-3, 1))):
            q = p.part(f"flank{n}{s}", (s * (12 if y < -5 else 9), y, z), (0, 0, s * 0.12), "chest")
            p.box(q, (-1, -3, -4), (2, 6, 8), plate)

    # Powerful arms, spread wide with open claws.
    for side, s in SIDES:
        a = p.part("arm_" + side, (s * 13, -13, 0), (0.15, 0, -s * 0.75), "chest", ("arm", 0 if s > 0 else PI, 0.4))
        p.box(a, (-4.5, -4, -4.5), (9, 9, 9), hide)
        p.box(a, (-3.5, 3, -3.5), (7, 11, 7), hide)
        q = p.part("shoulder_" + side, (s * 1.5, -3, 0), (0, 0, s * 0.3), a)
        p.box(q, (-5, -3, -5.5), (10, 5, 11), plate)
        p.box(q, (-3.5, -4.5, -3.5), (7, 2, 7), plate)
        t = p.part("shoulderspine_" + side, (0, -4, 0), (-0.5, 0, s * 0.3), q)
        p.box(t, (-1.5, -8, -1.5), (3, 8, 3), bone.high("ffc81e", 2).glow("ffc81e"))
        f = p.part("forearm_" + side, (0, 13, 0), (-0.95, 0, s * 0.45), a)
        p.box(f, (-4, -2, -4), (8, 14, 8), hide)
        p.box(f, (-4.5, 0, 0), (9, 10, 5), plate)
        p.box(f, (s * 4.2 - 0.5, 1, -2.5), (1, 8, 1), bolt)
        q = p.part("elbow_" + side, (0, 0, 4), (0.55, 0, 0), f)
        p.box(q, (-1, -9, -1), (2, 9, 3), bone)
        h = p.part("hand_" + side, (0, 12, 0), (-0.35, 0, 0), f)
        p.box(h, (-4, -1, -2.5), (8, 5, 5), hide)
        for n, (x, y, z, pitch, tilt) in enumerate(((-3.2, 3.5, 0, 0.15, 0.3), (0, 3.5, 0, 0.05, 0), (3.2, 3.5, 0, 0.15, -0.3), (-s * 4, 1, 0, 0, s * 1.0))):
            q = p.part(f"claw_{side}{n}", (x, y, z), (pitch, 0, tilt), h)
            p.box(q, (-1, 0, -1), (2, 4, 2), hide)
            t = p.part(f"clawtip_{side}{n}", (0, 3.5, 0), (-0.5, 0, 0), q)
            p.box(t, (-0.5, 0, -0.5), (1, 5, 1), M(claw))

    # Neck in an S, thinner towards the head.
    neck = [((14, 13, -8), hide, -1.25, 0), ((12, 11, -8), hide, -0.15, 0), ((10, 10, -8), hide, 0.35, 0), ((8, 9, -7), hide, 0.55, 0)]
    end, tip = chain(p, "neck", (0, -17, 0), neck, "chest", 0.15)
    for n, (size, _, _, _) in enumerate(neck):
        w, h, d = size
        for k in (0, 1):
            q = p.part(f"nape{n}{k}", (0, -h / 2, d * k / 2), (0.3, 0, 0), f"neck{n}")
            p.box(q, (-w / 2 + 1.5, -1, d / 2 - 1), (w - 3, 2, 6), plate)
            t = p.part(f"napespine{n}{k}", (0, -1, d / 2 + 3), (0.7, 0, 0), q)
            p.box(t, (-1, -1, 0), (2, 2, 7 - n), bolt.back("fff3b8", 2))
            p.box(f"neck{n}", (-w / 2 + 2, h / 2 - 0.5, d * (k + 1) / 2), (w - 4, 2, 4), belly)

    # Long, flat dragon head.
    dark = M("5a1a10", "7a2a14", "3a100a")
    p.part("head", tip, (0.4, 0, 0), end, ("look", 0, 1))
    p.box("head", (-5, -4.5, -7), (10, 8, 9), hide)
    p.box("head", (-4, -3, -14), (8, 5, 8), hide)
    p.box("head", (-3, -2.4, -21), (6, 4, 8), hide)
    p.box("head", (-2, -3.6, -16), (4, 1, 14), plate)
    p.box("head", (-3.4, -3, -21.6), (2, 2, 3), plate)
    p.box("head", (1.4, -3, -21.6), (2, 2, 3), plate)
    p.box("head", (-2.5, 1.2, -20), (5, 1, 14), dark)
    p.part("jaw", (0, 2.5, -4), (0.42, 0, 0), "head", ("nod", 1, 0.6))
    p.box("jaw", (-4, 0, -9), (8, 3, 10), hide)
    p.box("jaw", (-2.5, 0, -17), (5, 2, 9), hide)
    p.box("jaw", (-1.5, -0.6, -15), (3, 1, 13), bolt)
    p.box("jaw", (-3, 2, -8), (6, 2, 8), belly)
    for side, s in SIDES:
        for n in range(6):
            p.box("head", (s * (2.4 if n < 3 else 3.3) - 0.5, 1.4, -20.6 + n * 2.3), (1, 3 if n in (0, 3) else 2, 1), M(claw))
        for n in range(5):
            p.box("jaw", (s * (1.9 if n < 3 else 3.3) - 0.5, -1.7, -16.6 + n * 2.3), (1, 2, 1), M(claw))
        # Slanted eye under a brow that runs into the first horn.
        q = p.part("eye_" + side, (s * 4.4, -1.8, -7), (0.35, 0, 0), "head")
        p.box(q, (-1, -0.5, -2.6), (2, 1, 5), core)
        q = p.part("brow_" + side, (s * 3.9, -3.2, -7), (0.38, 0, 0), "head")
        p.box(q, (-1.5, -1, -4), (3, 2, 10), plate)
        for n, (x, y, pitch, yaw, thick, first, second) in enumerate(((3, -3.5, 0.3, 0.15, 4, 11, 12), (4.5, -0.5, 0.0, 0.4, 3, 8, 8), (4.5, 2, -0.3, 0.55, 2, 6, 5))):
            h = p.part(f"horn_{side}{n}", (s * x, y, 0), (pitch, s * yaw, 0), "head")
            p.box(h, (-thick / 2, -thick / 2, 0), (thick, thick, first), bone)
            t = p.part(f"horntip_{side}{n}", (0, 0, first - 1), (-0.3, -s * 0.15, 0), h)
            p.box(t, (-thick / 2 + 0.5, -thick / 2 + 0.5, 0), (thick - 1, thick - 1, second), bone.back("ffc81e", 4).back("fff0a0", 1).glow("ffc81e", "fff0a0"))

    # Wings of hanging blades, each broken sideways like a bolt of lightning.
    for side, s in SIDES:
        a = p.part("wing_" + side, (s * 6, -12, 6), (0.05, -s * 0.4, -s * 0.85), "chest", ("flap", 0 if s > 0 else PI, 0.2))
        p.box(a, (0 if s > 0 else -26, -2.5, -2.5), (26, 5, 5), hide)
        p.box(a, (5 if s > 0 else -19, -3.5, -3), (14, 4, 6), plate)
        f = p.part("fore_" + side, (s * 25, 0, 0), (0, -s * 0.1, s * 0.5), a)
        p.box(f, (0 if s > 0 else -30, -2, -2), (30, 4, 4), hide)
        p.box(f, (28 if s > 0 else -36, -1, -1), (8, 2, 2), bolt)
        p.box(f, (-3, -4, -3), (6, 8, 6), plate)
        for n, (part, at, long, tilt) in enumerate(((a, 9, 20, 0.75), (a, 18, 26, 0.6), (f, 3, 32, 0.35), (f, 11, 34, 0.15), (f, 19, 32, -0.1), (f, 27, 27, -0.4))):
            q = p.part(f"blade_{side}{n}", (s * at, 1, 0.3 * n - 0.7), (0.06, 0, s * tilt), part, ("twitch", n, 0.5))
            half = long // 2
            p.box(q, (-3.5, 0, 0), (7, half, 1), M("333946", "4a5262", "1d2027"))
            p.box(q, (-3.5 + s * 3, half - 4, 0.15), (6, half, 1), blade)
            p.box(q, (-2.5 + s * 5.5, 2 * half - 7, 0.3), (3, 8, 1), bolt)

    # Tail: down to the ground and up again, ending in a two-pronged lightning rod.
    tail = [((15, 13, 12), hide, -0.5, 0.1), ((13, 11, 13), hide, 0.0, 0.18), ((11, 9, 13), hide, 0.3, 0.2), ((9, 8, 13), hide, 0.35, 0.2),
            ((7, 6, 13), hide, 0.35, 0.16), ((5, 5, 12), hide, 0.25, 0.1)]
    end, tip = chain(p, "tail", (0, 0, 6), tail, "body", 0.4)
    for n, (size, _, _, _) in enumerate(tail):
        w, h, d = size
        for k in (0, 1):
            q = p.part(f"tailplate{n}{k}", (0, -h / 2, k * d / 2), (0.28, 0, 0), f"tail{n}")
            p.box(q, (-w / 2 + 1, -1, 0), (w - 2, 2, 7), plate)
            t = p.part(f"tailspine{n}{k}", (0, -1, 3), (0.6, 0, 0), q)
            p.box(t, (-1, -1, 0), (2, 2, 7 - n // 2), bolt.back("fff3b8", 2))
        p.box(f"tail{n}", (-w / 2 + 2, h / 2 - 1, 0), (w - 4, 2, d), belly.stripes("3c4048", 2, 4))
    rod = p.part("rod", tip, (0, 0, 0), end)
    p.box(rod, (-4, -3, -2), (8, 6, 6), plate)
    p.box(rod, (-1.5, -1.5, 3), (3, 3, 5), core)
    for s in (-1, 1):
        q = p.part(f"prong{s}", (s * 3, 0, 2), (0, s * 0.6, 0), rod)
        p.box(q, (-1.5, -1.5, 0), (3, 3, 10), plate)
        t = p.part(f"prongtip{s}", (0, 0, 9), (0, -s * 0.9, 0), q)
        p.box(t, (-1, -1, 0), (2, 2, 11), bolt)
    stand(p)
    p.paint()
    return p


# ---- Gulgrath: a crouching giant toad with a sunken shrine on its back ----
def gulgrath():
    p = Pal("gulgrath")
    hide = M("4a5a34", "5d7040", "36422a").spots("3a4829", 0.22, 3).spots("6d7f45", 0.07, 2)
    rough = M("3f4c2d", "53643a", "2f3a24").spots("2f3a22", 0.25, 2)
    belly = M("a39a68", "b3a974", "857c52").spots("8a8255", 0.2, 2).spots("c0b682", 0.08, 1)
    lip, flesh, throat = M("333d22", "44502c", "252d19"), M("7e2f38", "93404a", "5a1f29").spots("6a2530", 0.2, 2), M("3a1218", "4a1820", "240a0f")
    tooth, claw = M("cfc49a", "e2d8b0", "9d9268").low("7f7a4c", 1), M("2c2a20", "3d3a2c", "1c1b15")
    wart = M("66683a", "8f8a4c", "474a2a").spots("a89a56", 0.12, 1)
    stone = M("6f746c", "858b80", "50554f").spots("5d625b", 0.2, 2).spots("5c7040", 0.13, 2)
    moss = M("4f7032", "64893d", "3a5426").spots("76a047", 0.15, 1)
    wood, roof = M("4c3a28", "5e4a34", "35281b").stripes("3d2e1f", 2, 3), M("3d4a4a", "4c5c5a", "2a3434").stripes("2c3737", 0, 3)
    reed, cat = M("6f8a3c", "86a34b", "4f6529"), M("5a3a20", "6e4a2a", "3f2815")
    light = M("ffc14a", "ffe39a", "f09a28").spots("fff2c0", 0.3).glow()
    sac = M("b9c04a", "d2d860", "8f9a34").spots("e8ee86", 0.16, 1).stripes("7d8a2c", 0, 5).glow("b9c04a", "d2d860", "8f9a34", "e8ee86", "7d8a2c")
    sac.shine = True

    # Broad and low, the chest lifted by the arms, the rump on the ground.
    p.part("body", (0, 8, 0), (-0.24, 0, 0), None, ("nod", 0, 0.25))
    p.box("body", (-14, -9, -11), (28, 17, 22), hide)
    p.box("body", (-15, -2, -9), (30, 11, 21), belly)
    p.box("body", (-12, -7, 10), (24, 15, 7), hide)
    p.box("body", (-8, -4, 16), (16, 10, 4), rough)
    p.box("body", (-11, -12, -7), (22, 4, 19), rough)
    p.box("body", (-15.5, -6, -6), (31, 5, 14), rough)
    for n, (x, y, z, size) in enumerate(((-12, -9.4, 7, 4), (-14.5, -7, 1, 3), (-9, -12.4, -5, 3), (12, -9.4, -3, 4), (14, -7, 6, 3), (8, -9, 11, 3), (-6, -7, 14, 3),
                                         (3, -7.2, 15, 2), (-15.5, -4, 8, 2), (15.5, -4, -2, 2), (9.5, -12.4, -6, 2), (-12, -4, 14, 3), (12, -3, 14, 3), (-13, -9.4, 2, 2), (10, -9.4, 5, 2), (13.5, -8.6, 1, 2), (-15, -6, -4, 2))):
        q = p.part(f"wart{n}", (x, y, z), (0.2 * (n % 3 - 1), 0.5 * n, 0.15 * (n % 2)), "body")
        p.box(q, (-size / 2, -size / 2, -size / 2), (size, size, size), wart)
    # Folds of skin hang over the flanks.
    for side, s in SIDES:
        for n in range(3):
            q = p.part(f"fold_{side}{n}", (s * 14.5, 1, -5 + n * 6), (0, 0, s * (-0.22 - 0.05 * n)), "body", ("twitch", n, 0.3))
            p.box(q, (-1.5, -2, -3), (3, 10 - n, 6), hide)

    # Head without a neck: flat, wider than the body, almost all of it is mouth.
    p.part("head", (0, -2, -9), (0.2, 0, 0), "body", ("look", 0, 0.7))
    p.box("head", (-13, -7, -12), (26, 9, 15), hide)
    p.box("head", (-15, -5, -10), (30, 7, 12), hide)
    p.box("head", (-11, -5, -17), (22, 7, 6), hide)
    p.box("head", (-8, -4, -18.5), (16, 6, 3), hide)
    p.box("head", (-8, -8.5, -9), (16, 3, 12), rough)
    p.box("head", (-15.5, 0.4, -10.5), (31, 2, 12), lip)
    p.box("head", (-12, 0.5, -17.5), (24, 2, 8), lip)
    p.box("head", (-8.5, 0.6, -19), (17, 2, 4), lip)
    p.box("head", (-11, 1.8, -16), (22, 1, 16), throat)
    for s in (-1, 1):
        p.box("head", (s * 3 - 1, -4.4, -18.8), (2, 1, 1), claw)
        q = p.part(f"cheek{s}", (s * 14, 0, 0), (0.3, s * 0.12, 0), "head")
        p.box(q, (-2.5, -4, -5), (5, 7, 9), hide)
        for x, z, long in ((3.6, -18.4, 2), (13.8, -9.6, 2)):
            p.box("head", (s * x - 1, 2, z), (2, long, 2), tooth)
    for n, (x, z) in enumerate(((-4, -4), (5, -7), (0, -11), (9, -14), (-8.5, -14))):
        q = p.part(f"headwart{n}", (x, -8.6 if abs(x) < 8 and z > -9 else -7 if z > -12 else -5, z), (0.1, 0.6 * n, 0), "head")
        p.box(q, (-1.5, -1, -1.5), (3, 3, 3), wart)
    for side, s in SIDES:
        # Eyes on two towers, half covered by heavy lids that lean towards the middle.
        q = p.part("eye_" + side, (s * 9.5, -7, -6), (0.05, -s * 0.28, 0), "head")
        p.box(q, (-4, -6, -4), (8, 8, 9), hide)
        p.box(q, (-3.5, -4.6, -5), (7, 6, 2), M("e39b1e", "f6c040", "b06f12").glow())
        p.box(q, (-3, -2, -5.4), (6, 2, 1), claw)
        p.box(q, (-4.5, 0.8, -5.6), (9, 2, 6), rough)
        l = p.part("lid_" + side, (0, -4.6, -1), (0.14, 0, s * 0.26), q)
        p.box(l, (-4.5, -2, -5), (9, 3, 10), rough)
        q = p.part("gland_" + side, (s * 13, -6, 3), (0.1, s * 0.25, s * 0.15), "head")
        p.box(q, (-2.5, -2, -4), (5, 4, 9), wart)

    # The lower jaw is a bit longer than the upper one.
    p.part("jaw", (0, 2.5, 1), (0.12, 0, 0), "head", ("nod", 1, 0.5))
    p.box("jaw", (-15, 0, -12), (30, 5, 13), belly)
    p.box("jaw", (-12, 0, -19), (24, 5, 8), belly)
    p.box("jaw", (-9, 0, -21), (18, 4, 4), belly)
    p.box("jaw", (-15.5, -0.5, -12.5), (31, 2, 12), lip)
    p.box("jaw", (-12.5, -0.4, -19.5), (25, 2, 8), lip)
    p.box("jaw", (-9.5, -0.3, -21.5), (19, 2, 4), lip)
    p.box("jaw", (-11, -0.8, -18), (22, 1, 18), flesh)
    for s in (-1, 1):
        for x, z, long in ((7.4, -21.6, 4), (12, -19.4, 3)):
            t = p.part(f"tusk{s}{long}{int(x)}", (s * x, 0.5, z + 1), (0.12, 0, s * 0.12), "jaw")
            p.box(t, (-1, -long, -1), (2, long, 2), tooth)
    # Hangs under the chin and swells.
    p.part("sac", (0, 4, -9), (0, 0, 0), "jaw", ("pulse", 0, 1))
    p.box("sac", (-11, -1, -7), (22, 5, 14), sac)
    p.box("sac", (-8, 3, -9), (16, 4, 14), sac)
    p.box("sac", (-5.5, 6, -6.5), (11, 2, 9), sac)

    # Six segments that rest inside each other and shoot out of the mouth one after the other.
    parent = "jaw"
    pivot = (0, -2, -1)
    tongue = M("b4485a", "cc6072", "8a3044").spots("a03c4e", 0.2, 2).ridge("d98090", 2)
    for n in range(6):
        part = p.part(f"tongue{n}", pivot, (0, 0, 0), parent)
        w, h = 9 - n * 0.75, 3.8 - n * 0.3
        w, h = max(5, round(w)), max(2, round(h))
        p.box(part, (-w / 2 + n * 0.01, -h / 2, -16), (w, h, 16), tongue)
        pivot, parent = (0, 0, -0.01), part
    p.part("tonguetip", (0, 0, -14), (0, 0, 0), parent)
    p.box("tonguetip", (-4, -2, -3), (8, 3, 5), M("c85a6e", "e07a8c", "963a4c").spots("f0a0ac", 0.25, 1))
    for x, z in ((-2.5, -3.5), (1.5, -3.5), (-0.5, -1.5)):
        p.box("tonguetip", (x, -2.7, z), (1, 1, 1), sac)

    for side, s in SIDES:
        turn = 0 if s < 0 else PI
        # Arms with the elbows turned out, like somebody about to push himself up.
        name = "foreleg_" + side
        p.part(name, (s * 12, 1, -5), (0.15, 0, -s * 0.95), "body", ("leg", turn, 0.35))
        p.box(name, (-4, -4, -4), (8, 13, 8), hide)
        p.box(name, (s * 1.2 - 3.5, -5, -4.5), (7, 7, 9), rough)
        p.part(name + "_shin", (0, 8, 0), (-0.2, 0, s * 1.35), name)
        p.box(name + "_shin", (-3.5, -2, -3.5), (7, 11, 7), hide)
        p.box(name + "_shin", (s * 2.6 - 1.5, -2.5, -2), (3, 4, 4), wart)
        p.part(name + "_foot", (0, 8, 0), (0.29, s * 0.1, -s * 0.4), name + "_shin")
        p.box(name + "_foot", (-4.5, 0, -5), (9, 3, 9), rough)
        for n in range(4):
            q = p.part(f"finger_{side}{n}_foot", (s * (n - 1.5) * 2.2, 1, -4), (0, -s * (n - 1.5) * 0.3, 0), name + "_foot")
            p.box(q, (-1.5, -0.5, -7), (3, 2, 8), hide)
            p.box(q, (-2, -0.8, -9), (4, 3, 3), rough)
        # Thighs folded up beside the rump: knee in front, heel behind, long webbed foot below.
        name = "hindleg_" + side
        p.part(name, (s * 12, 0, 12), (-0.05, -s * 0.5, 0), "body", ("leg", PI - turn, 0.2))
        p.box(name, (-5 + s * 1, -7, -17), (10, 12, 19), hide)
        p.box(name, (-3.5 + s * 1.5, -8.5, -14), (8, 3, 13), rough)
        for n, (y, z) in enumerate(((-9, -5), (-9, -11), (-4, -15.5))):
            q = p.part(f"legwart_{side}{n}", (s * (3 + n), y, z), (0, n, 0), name)
            p.box(q, (-1.5, -1.5, -1.5), (3, 3, 3), wart)
        p.part(name + "_shin", (s * 2, 0, -14), (-0.45, s * 0.2, 0), name)
        p.box(name + "_shin", (-3.5, -3, -2), (7, 7, 18), hide)
        p.part(name + "_foot", (s * 1, 3, 14), (0.75, s * 0.15, 0), name + "_shin")
        p.box(name + "_foot", (-4, -1, -14), (8, 3, 16), rough)
        for n in range(3):
            q = p.part(f"toe_{side}{n}_foot", (s * (n - 1) * 2.6, 0, -13), (0, -s * (n - 1) * 0.42, 0), name + "_foot")
            p.box(q, (-1.5, -0.5, -10), (3, 2, 11), hide)
            p.box(q, (-2, -0.8, -12), (4, 3, 3), rough)
        for n in range(2):
            q = p.part(f"web_{side}{n}_foot", (s * (n - 0.5) * 2.6, 0.5, -13), (0, -s * (n - 0.5) * 0.42, 0), name + "_foot")
            p.box(q, (-1.5, 0, -7), (3, 1, 8), lip)

    # The shrine has sunk into its back and leans to one side.
    p.part("shrine", (1.5, -10, 5), (0.3, 0.3, 0.16), "body")
    p.box("shrine", (-9, -2, -8), (18, 5, 16), stone)
    p.box("shrine", (-7, -4, -6), (14, 2, 12), stone)
    p.box("shrine", (-5, -1, -11), (10, 3, 4), stone)
    for x, z, high in ((-6, -5, 12), (4, -5, 12), (4, 3, 12), (-6, 3, 6)):
        p.box("shrine", (x, -4 - high, z), (3, high, 3), stone)
        p.box("shrine", (x - 0.5, -5, z - 0.5), (4, 2, 4), moss)
    p.box("shrine", (-3, -13, 3.8), (7, 9, 1), stone)
    p.box("shrine", (-2, -8, -2), (5, 4, 4), stone)
    p.part("lintel", (0, -16, -3.5), (0, 0, -0.05), "shrine")
    p.box("lintel", (-9, -2, -2), (18, 2, 4), wood)
    p.part("roof_r", (0.5, -21, -0.5), (0, 0, -0.5), "shrine")
    p.box("roof_r", (-13, 0, -7.5), (13, 2, 15), roof)
    p.box("roof_r", (-14, -0.6, -8), (4, 3, 9), roof)
    p.box("roof_r", (-9, -0.9, -1), (6, 1, 7), moss)
    p.part("roof_l", (0.5, -21, -0.5), (0, 0, 0.55), "shrine")
    p.box("roof_l", (0, 0, -7.5), (9, 2, 10), roof)
    p.box("roof_l", (8, 0, -7.5), (4, 2, 5), roof)
    p.box("roof_l", (2, -0.9, -7), (5, 1, 6), moss)
    p.box("shrine", (-1.5, -22.4, -8.5), (4, 3, 15), wood)
    for n, (x, z, long, tilt) in enumerate(((-10, -5, 9, 0.15), (-10.5, 2, 12, 0.1), (-9.5, 6, 7, 0.2), (9.5, -3, 8, -0.12), (9.5, 4, 11, -0.1), (2, 8.5, 9, 0))):
        q = p.part(f"vine{n}", (x, -1, z), (0.1 if n < 5 else 0.5, 0, tilt), "shrine", ("twitch", n, 1.2))
        p.box(q, (-1, 0, -1), (2, long, 2), moss)

    # A fishing rod of old wood reaches over the head, a lantern swings on it.
    end, pivot = "shrine", (3, -20, -7)
    for n, (long, pitch, yaw, thick) in enumerate(((13, -0.85, 0.05, 3), (13, 0.25, -0.18, 2), (12, 0.35, -0.14, 2), (9, 0.4, 0, 1))):
        part = p.part(f"rod{n}", pivot, (pitch, yaw, 0), end, ("nod", n * 0.7, 0.35))
        p.box(part, (-thick / 2, -thick / 2, -long), (thick, thick, long + 1), wood)
        if n < 3:
            p.box(part, (-thick / 2 - 0.5, -thick / 2 - 0.5, -long + 2), (thick + 1, thick + 1, 2), M("8a7a52", "a39366", "6a5c3c"))
        pivot, end = (0, 0, -long), part
    p.part("cord", (0, 0, -8.5), (-0.45, 0, 0), end, ("dangle", 0, 1))
    p.box("cord", (-0.5, 0, -0.5), (1, 6, 1), M("8a7a52", "a39366", "6a5c3c"))
    iron = M("2b2f33", "3d4348", "1b1e21")
    p.part("lantern", (0, 6, 0), (0, 0.4, 0), "cord", ("dangle", 1.5, 0.6))
    p.box("lantern", (-4, 0, -4), (8, 2, 8), iron)
    p.box("lantern", (-2.5, -1.5, -2.5), (5, 2, 5), iron)
    p.box("lantern", (-3, 2, -3), (6, 6, 6), light)
    p.box("lantern", (-4, 8, -4), (8, 2, 8), iron)
    for x in (-3.8, 2.8):
        for z in (-3.8, 2.8):
            p.box("lantern", (x, 2, z), (1, 6, 1), iron)

    # Reeds and water plants have taken root around it.
    for n, (x, y, z, long, pitch, roll) in enumerate(((-10, -11, 5, 15, -0.1, -0.2), (-8.5, -11, 9, 19, -0.3, -0.1), (-11.5, -9, 1, 11, 0.1, -0.35), (-5.5, -10, 13, 14, -0.45, -0.1),
                                                      (12, -10, 8, 17, -0.2, 0.22), (10, -10, 12, 13, -0.4, 0.1), (13, -8, 3, 11, 0.05, 0.4), (5, -9, 15, 10, -0.6, 0.1))):
        q = p.part(f"reed{n}", (x, y, z), (pitch, 0.3 * n, roll), "body", ("twitch", n * 1.3, 1.1))
        p.box(q, (-0.5, -long, -0.5), (1, long, 1), reed)
        if n % 2 == 0 or n == 1:
            p.box(q, (-1, -long - 1, -1), (2, 5, 2), cat)
        b = p.part(f"blade{n}", (0, 0, 0), (0.25, 1, -0.3 if roll > 0 else 0.3), q)
        p.box(b, (-1, -long * 7 // 10, 0), (2, long * 7 // 10, 1), reed)
    for n, (x, y, z, turn) in enumerate(((-7, -12.4, 0, 0.3), (10, -10.4, 1, 1.1))):
        q = p.part(f"pad{n}", (x, y, z), (0.05, turn, 0.1 if x > 0 else -0.1), "body")
        p.box(q, (-3.5, 0, -3.5), (7, 1, 7), moss)
    q = p.part("bloom", (10, -10.6, 1), (0, 0.5, 0.1), "body")
    p.box(q, (-1.5, -2, -1.5), (3, 2, 3), M("e6b8cf", "f7dbe8", "b8839c"))
    stand(p)
    p.paint()
    return p


def picture(path, *names):
    dragons = [d for d in ((solareth(), "Solareth", (74, 32, 30)), (noctyrr(), "Noctyrr", (38, 54, 74)), (gulgrath(), "Gulgrath", (44, 66, 50))) if not names or d[0].name in names]
    img = Image.new("RGB", (1800, 1000 * len(dragons)))
    draw = ImageDraw.Draw(img)
    for row, (dragon, name, color) in enumerate(dragons):
        y = row * 1000
        for k in range(1000):
            f = 0.8 + 1.0 * k / 1000
            draw.line((0, y + k, 1800, y + k), fill=tuple(int(c * f) for c in color))
        for x, top, size, yaw, pitch in ((0, 0, 1000, 0.62, 0.25), (1050, 0, 500, 0, 0.05), (1050, 500, 500, PI / 2, 0.08), (1420, 250, 380, 2.6, 0.45)):
            view = dragon.preview(size * 2, yaw, pitch, 99, 26 if size > 600 else 14).resize((size, size), Image.LANCZOS)
            img.paste(view, (x, y + top), view)
        draw.text((36, y + 26), name, fill="white", font_size=56)
        print(name, len(dragon.boxes), "boxes, texture", dragon.size)
    img.save(path)


if __name__ == "__main__":
    picture(*sys.argv[1:])
