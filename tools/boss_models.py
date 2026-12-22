"""The models of the two dragon bosses. They are not in the game yet.

    python3 tools/boss_models.py picture.png

Same units as in pal_models.py. In the game they should be drawn about 2.5 times as large.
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
    fire, ember = M("ff7a24", "ffae3c", "d84a14").back("ffe07a", 3), M("e2402a", "ff7238")
    feather = M("ece6da", "fbf8f0").back("ff8a2c", 4).back("e2402a", 1)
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
    p.part("head", tip, (0.62, 0, 0), end, ("look", 0, 1))
    p.box("head", (-4, -4, -8), (8, 7, 10), coat)
    p.box("head", (-4.1, -2.4, -6.5), (1, 2, 3), M("ff5a1e", "ffd060").front("ffe9a0", 1))
    p.box("head", (3.1, -2.4, -6.5), (1, 2, 3), M("ff5a1e", "ffd060").front("ffe9a0", 1))
    p.box("head", (-4.4, -3.6, -7.5), (2, 1, 6), gold)
    p.box("head", (2.4, -3.6, -7.5), (2, 1, 6), gold)
    p.box("head", (-2.5, -1.5, -16), (5, 3, 9), coat)
    p.box("head", (-1.5, -2.3, -15), (3, 1, 9), gold)
    p.box("head", (-1, -2.6, -16.6), (2, 3, 1), gold)
    p.part("jaw", (0, 2, -6), (0.3, 0, 0), "head", ("nod", 1, 0.5))
    p.box("jaw", (-2, 0, -9), (4, 1, 10), belly)
    p.box("jaw", (-1, -0.6, -8), (2, 1, 7), ember)
    for side, s in SIDES:
        # Branching golden antlers, swept back.
        a = p.part("antler_" + side, (s * 2.8, -3.5, -1), (-0.75, 0, s * 0.35), "head")
        p.box(a, (-1, -11, -1), (2, 11, 2), gold)
        for n, (y, tilt, length) in enumerate(((-6, 0.9, 6), (-10.5, 0.75, 8), (-10.5, -0.5, 7))):
            b = p.part(f"tine_{side}{n}", (0, y, 0), (tilt, 0, s * 0.3), a)
            p.box(b, (-0.5, -length, -0.5), (1, length, 1), gold.high("fff0b0", 2))
        for n in range(3):
            b = p.part(f"cheek_{side}{n}", (s * 3.6, -1 + n * 1.6, 0), (0.25 - n * 0.3, s * (0.65 - n * 0.12), 0), "head", ("twitch", n, 0.8))
            p.box(b, (-0.5, -1, 0), (1, 2, 10 - n * 2), down)

    # The sun disc floats behind the shoulders.
    p.part("sun", (0, -27, 7), (-0.1, 0, 0), "body", ("spin", 0, 0.25))
    for n in range(12):
        ray = p.part(f"ray{n}", (0, 0, 0), (0, 0, n * PI / 6), "sun")
        p.box(ray, (-3, -12, -0.5), (6, 2, 1), gold)
        p.box(ray, (-1, -17 if n % 2 else -20, -0.5), (2, 5 if n % 2 else 8, 1), M("ffae3c").high("fff0b0", 2))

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


# ---- Noctyrr: heavy, armoured, violet lightning ----
def noctyrr():
    p = Pal("noctyrr")
    hide = M("26242c", "32303a", "1a181f").spots("302d38", 0.14, 2)
    plate = M("3a3844", "52505e", "1c1a22").low("17151c", 1)
    bolt, core = M("a44cff", "d9a4ff", "6a24c4").spots("f0dcff", 0.12), M("d48cff", "f6e6ff").spots("ffffff", 0.2)
    spike = M("8a3cf0", "a860ff", "5a1cb0").spots("c88cff", 0.15)
    crystal = spike.high("d9b0ff", 2, 2)
    bone, claw = M("8d8896", "b4b0bc", "5a5662"), "c9b8e8"
    skin = M("46207a", "5a2c98", "341660").stripes("7a3cc4", 2, 7).spots("6a34ac", 0.08, 2)

    p.part("body", (0, -14, 0), (-0.1, 0, 0), None, ("nod", 0, 0.3))
    p.box("body", (-11, -10, -17), (22, 20, 19), hide)
    p.box("body", (-8.5, -7.5, 1), (17, 16, 16), hide)
    p.box("body", (-7, 9, -15), (14, 2, 15), plate)
    # A glowing crack in the chest between two plates.
    p.box("body", (-9.5, -7, -19), (8, 14, 3), plate)
    p.box("body", (1.5, -7, -19), (8, 14, 3), plate)
    p.box("body", (-1.5, -8, -18), (3, 16, 2), core)
    for x, y, w in ((-8, -3, 5), (3, 1, 5), (-7, 4, 4)):
        p.box("body", (x, y, -19.4), (w, 1, 1), bolt)
    for n, (z, w, h) in enumerate(((-16, 16, 5), (-9, 18, 5), (-2, 15, 5), (5, 13, 4))):
        q = p.part(f"plate{n}", (0, -9 + max(0, n - 1) * 1.2, z), (0.25, 0, 0), "body")
        p.box(q, (-w / 2, -3, 0), (w, h, 9), plate)
        for x, tilt, high in ((0, 0, 13 - n), (-4.5, -0.35, 8 - n), (4.5, 0.35, 8 - n)):
            c = p.part(f"crystal{n}_{x}", (x, -2, 4), (-0.5, 0, tilt), q)
            p.box(c, (-1.5, -high, -1.5), (3, high, 3), crystal)

    neck = [((14, 14, -9), hide, -0.8, 0), ((12, 12, -10), hide, -0.15, 0), ((11, 11, -8), hide, 0.45, 0)]
    end, tip = chain(p, "neck", (0, -4, -14), neck, "body", 0.2)
    for n in range(3):
        q = p.part(f"collar{n}", (0, -6 + n * 0.8, -5), (0.35, 0, 0), f"neck{n}")
        p.box(q, (-5.5 + n * 0.5, -2, 0), (11 - n, 3, 8), plate)
        c = p.part(f"neckcrystal{n}", (0, -1, 3), (-0.6, 0, 0), q)
        p.box(c, (-1, -7, -1), (2, 7, 2), crystal)
    p.part("head", tip, (0.68, 0, 0), end, ("look", 0, 1))
    p.box("head", (-6.5, -6, -9), (13, 10, 11), hide)
    p.box("head", (-7, -7, -10), (14, 3, 10), plate)
    p.box("head", (-6.8, -3.8, -9.4), (3, 2, 4), core)
    p.box("head", (3.8, -3.8, -9.4), (3, 2, 4), core)
    p.box("head", (-4.5, -3, -18), (9, 5, 10), hide)
    p.box("head", (-3.5, -4, -18.5), (7, 2, 9), plate)
    p.box("head", (-1, -7.5, -17), (2, 4, 3), bone)
    p.part("jaw", (0, 2.5, -5), (0.38, 0, 0), "head", ("nod", 1, 0.6))
    p.box("jaw", (-5, 0, -12), (10, 3, 13), plate)
    p.box("jaw", (-3, -0.5, -10), (6, 1, 9), core)
    for x in (-4.2, -1.8, 0.8, 3.2):
        p.box("head", (x, 2, -17.6), (1, 2, 1), M("e8e2f0"))
        p.box("jaw", (x, -1.8, -11.6), (1, 2, 1), M("e8e2f0"))
    for side, s in SIDES:
        # Bull horns: out, then forward and up.
        h = p.part("horn_" + side, (s * 6, -4, -3), (0, s * 0.2, -s * 0.3), "head")
        p.box(h, (0 if s > 0 else -9, -2.5, -2.5), (9, 5, 5), bone)
        p.box(h, (3 if s > 0 else -5, -3, -3), (2, 6, 6), plate)
        t = p.part("hornmid_" + side, (s * 8, 0, 0), (0, s * 1.0, -s * 0.15), h)
        p.box(t, (0 if s > 0 else -13, -2, -2), (13, 4, 4), bone)
        u = p.part("horntip_" + side, (s * 12, 0, 0), (0, s * 0.3, -s * 0.8), t)
        p.box(u, (0 if s > 0 else -11, -1.5, -1.5), (11, 3, 3), spike)
        for n in range(2):
            b = p.part(f"jawspike_{side}{n}", (s * 6, 1 + n * 2, -1), (0.1, s * 0.6, 0), "head")
            p.box(b, (-1, -1, 0), (2, 2, 7 - n * 2), bone)

    # Leathery wings: panels that get wider away from the wrist, with a finger between them.
    for side, s in SIDES:
        a = p.part("wing_" + side, (s * 8, -8, -7), (0.4, -s * 0.05, -s * 0.95), "body", ("flap", 0 if s > 0 else PI, 0.25))
        p.box(a, (0 if s > 0 else -22, -3, -3), (22, 6, 6), hide)
        p.box(a, (6 if s > 0 else -18, -4, -3.5), (12, 3, 7), plate)
        f = p.part("fore_" + side, (s * 21, 0, 0), (0, s * 0.35, s * 0.35), a)
        p.box(f, (0 if s > 0 else -20, -2, -2), (20, 4, 4), hide)
        w = p.part("wrist_" + side, (s * 19, 0, 0), (0, 0, s * 0.15), f)
        p.box(w, (-3, -3, -3), (6, 6, 6), plate)
        c = p.part("thumb_" + side, (0, -1, -2), (0.7, 0, s * 0.2), w)
        p.box(c, (-1, -10, -1), (2, 10, 2), crystal)
        for part, length, long in ((a, 22, 22), (f, 19, 27)):
            p.box(part, (1 if s > 0 else -1 - length, 0, 1), (length, 1, long), skin)
        for n in range(4):
            angle = 0.12 + n * 0.42
            finger = p.part(f"finger_{side}{n}", (0, 0, 0), (0, s * angle, 0), w)
            long = 34 + n * 3
            p.box(finger, (-1, -0.8, 0), (2, 2, long), hide)
            p.box(finger, (-0.5, -0.5, long), (1, 1, 5), spike)
            if n < 3:
                web = p.part(f"web_{side}{n}", (0, 0.1 + n * 0.12, 0), (0, s * (angle + 0.21), 0), w)
                for i, (z, wide) in enumerate(((2, 5), (10, 9), (18, 13), (26, 16))):
                    p.box(web, (-wide / 2, i * 0.04, z), (wide, 1, 9 - (i == 3) * 2), skin)

    for side, s in SIDES:
        turn = 0 if s < 0 else PI
        leg(p, "foreleg_" + side, s, 10, 3, -10, (9, 17, 10), (8, 13, 8), (10, 4, 11), hide, plate, claw, turn)
        leg(p, "hindleg_" + side, s, 8.5, 3, 11, (9, 17, 12), (7, 13, 7), (9, 4, 11), hide, plate, claw, PI - turn)
        for name in ("foreleg_", "hindleg_"):
            p.box(name + side, (s * 2 - 3.5, -4, -6), (7, 9, 11), plate)
            p.box(name + side + "_shin", (-3, 1, -5), (6, 8, 2), plate)
            p.box(name + side + "_shin", (-0.5, 2, -5.4), (1, 6, 1), bolt)

    tail = [((14, 13, 9), hide, 0.0, -0.05), ((12, 11, 9), hide, 0.1, -0.12), ((10, 9, 9), hide, 0.12, -0.14), ((8, 7, 9), hide, 0.08, -0.14), ((6, 6, 8), hide, -0.05, -0.12)]
    end, tip = chain(p, "tail", (0, -1, 15), tail, "body", 0.45)
    for n in range(4):
        q = p.part(f"tailplate{n}", (0, -5.5 + n, 1), (0.25, 0, 0), f"tail{n}")
        p.box(q, (-5 + n * 0.7, -2, 0), (10 - n, 3, 8), plate)
        c = p.part(f"tailcrystal{n}", (0, -1, 4), (-0.7, 0, 0), q)
        p.box(c, (-1, -8 + n, -1), (2, 8 - n, 2), crystal)
    # A crystal mace.
    mace = p.part("mace", (0, 0, tip[2] + 3), (0, 0, 0), end)
    p.box(mace, (-4.5, -4.5, -3), (9, 9, 10), plate)
    for n, (rx, ry, long) in enumerate(((0, 0, 14), (0.75, 0, 11), (-0.75, 0, 11), (0, 0.85, 12), (0, -0.85, 12))):
        c = p.part(f"spike{n}", (0, 0, 3), (rx, ry, 0), mace)
        p.box(c, (-1.5, -1.5, 0), (3, 3, long), spike.back("d9b0ff", 3))
    stand(p)
    p.paint()
    return p


def picture(path):
    dragons = ((solareth(), "Solareth", (74, 32, 30)), (noctyrr(), "Noctyrr", (34, 30, 62)))
    img = Image.new("RGB", (1800, 2000))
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
    picture(sys.argv[1])
