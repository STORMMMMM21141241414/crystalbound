"""The models of all companions. Units are pixels, y points down, the ground is y = 24, the front is -z."""
import math

from pal_kit import Eyes, Mat, Pal

PI = math.pi
M = Mat
ALL = {}


def pal(fn):
    p = Pal(fn.__name__)
    fn(p)
    ALL[p.name] = p
    return fn


# ---- shared body plans ----
def legs(p, mat, x, front, back, size=(2, 4, 2), uv=None):
    w, h, d = size
    for name, sx, z, phase in (("leg_br", -1, back, 0), ("leg_bl", 1, back, PI), ("leg_fr", -1, front, PI), ("leg_fl", 1, front, 0)):
        p.part(name, (sx * x, 24 - h, z), anim=("leg", phase, 1))
        p.box(name, (-w / 2, 0, -d / 2), size, mat, None, uv)


def quad(p, body, mat, leg=(2, 5, 2), leg_mat=None, head=(6, 6, 6), head_mat=None, eyes=None, lift=0, snout=None, snout_mat=None, forward=0):
    """Four legs, body, head. Returns the y of the back."""
    w, h, d = body
    bottom = 24 - leg[1]
    p.part("body", (0, bottom - h / 2, 0))
    p.box("body", (-w / 2, -h / 2, -d / 2), body, mat)
    legs(p, leg_mat or mat, w / 2 - leg[0] / 2 - 0.1, -d / 2 + leg[2] / 2 + 0.5, d / 2 - leg[2] / 2 - 0.5, leg)
    hw, hh, hd = head
    p.part("head", (0, bottom - h + 2 - lift, -d / 2 + 1 - forward), anim=("look", 0, 1))
    p.box("head", (-hw / 2, -hh / 2 - 1, -hd), head, head_mat or mat, eyes)
    if snout:
        sw, sh, sd = snout
        p.box("head", (-sw / 2, hh / 2 - 1 - sh, -hd - sd), snout, snout_mat or head_mat or mat)
    return bottom - h


def ears(p, mat, x, y, z, size=(2, 3, 1), tilt=0.2, lean=0):
    for name, s in (("ear_r", -1), ("ear_l", 1)):
        p.part(name, (s * x, y, z), (lean, 0, s * tilt), "head", ("twitch", 0 if s < 0 else 2, 1))
        p.box(name, (-size[0] / 2, -size[1], -size[2] / 2), size, mat)


def horns(p, mat, x, y, z, size=(1, 4, 1), tilt=0.4, lean=0.3, tip=None):
    for name, s in (("horn_r", -1), ("horn_l", 1)):
        p.part(name, (s * x, y, z), (lean, 0, s * tilt), "head")
        p.box(name, (-size[0] / 2, -size[1], -size[2] / 2), size, mat)
        if tip:
            w, h, d, bend, tm = tip
            p.part(name + "2", (0, -size[1] + 0.3, 0), (bend, 0, 0), name)
            p.box(name + "2", (-w / 2, -h, -d / 2), (w, h, d), tm)


def tail(p, mat, y, z, size=(2, 2, 6), rot=0.5, parent=None, more=()):
    """A tail of one or more boxes; more: (size, bend, material)."""
    p.part("tail", (0, y, z), (rot, 0, 0), parent, ("sway", 0, 1))
    p.box("tail", (-size[0] / 2, -size[1] / 2, 0), size, mat)
    last, length = "tail", size[2]
    for n, (s, bend, m) in enumerate(more):
        name = f"tail{n + 2}"
        p.part(name, (0, 0, length - 0.5), (bend, 0, 0), last, ("sway", 1 + n, 0.7))
        p.box(name, (-s[0] / 2, -s[1] / 2, 0), s, m)
        last, length = name, s[2]


def wings(p, mat, x, y, z, size=(7, 1, 5), droop=0.3, tip=None, speed=1.0, parent=None):
    """tip: (size, material) for an outer, darker half."""
    for name, s in (("wing_r", -1), ("wing_l", 1)):
        p.part(name, (s * x, y, z), (0, 0, s * droop), parent, ("flap", 0 if s < 0 else PI, speed))
        w, h, d = size
        p.box(name, (-w if s < 0 else 0, -h / 2, -d / 2), size, mat)
        if tip:
            (tw, th, td), tm = tip
            p.part(name + "2", (s * (w - 0.3), 0, 0), (0, 0, s * droop * 0.8), name, ("flap", 0.8 if s < 0 else PI + 0.8, speed * 0.6))
            p.box(name + "2", (-tw if s < 0 else 0, -th / 2, -td / 2), (tw, th, td), tm)


def folded(p, mat, x, y, z, size=(1, 5, 7), rot=-0.15):
    for name, s in (("wing_r", -1), ("wing_l", 1)):
        p.part(name, (s * x, y, z), (rot, 0, 0), None, ("tuck", 0 if s < 0 else PI, 1))
        p.box(name, (-1 if s < 0 else 0, 0, 0), size, mat)


def bird(p, body, mat, wing, beak, legs_mat, leg=3, head=(5, 5, 5), head_mat=None, eyes=None, beak_size=(1, 1, 2), tail_size=(4, 1, 5), tail_mat=None, tilt=-0.35, lift=1):
    w, h, d = body
    bottom = 24 - leg
    p.part("body", (0, bottom - h / 2, 0), (tilt, 0, 0))
    p.box("body", (-w / 2, -h / 2, -d / 2), body, mat)
    for name, s in (("leg_r", -1), ("leg_l", 1)):
        p.part(name, (s * w / 4, bottom - 0.5, 0.5), anim=("leg", 0 if s < 0 else PI, 1))
        p.box(name, (-0.5, 0, -0.5), (1, leg, 1), legs_mat)
        p.box(name, (-1, leg - 0.5, -2), (2, 1, 3), legs_mat)
    folded(p, wing, w / 2, bottom - h + 0.5, -d / 2 + 1.5, (1, h - 1, d - 1), tilt * 0.6)
    hw, hh, hd = head
    p.part("head", (0, bottom - h + 1 - lift, -d / 2 + 1.5), anim=("look", 0, 1))
    p.box("head", (-hw / 2, -hh, -hd + 1.5), head, head_mat or mat, eyes)
    bw, bh, bd = beak_size
    p.box("head", (-bw / 2, -hh / 2 - bh / 2 + 0.5, -hd + 1.5 - bd), beak_size, beak)
    tail(p, tail_mat or wing, bottom - h / 2 + 0.5, d / 2 - 0.5, tail_size, -tilt * 0.6)


def biped(p, body, mat, leg=(3, 4, 3), leg_mat=None, arm=(2, 7, 2), arm_mat=None, head=(6, 5, 6), head_mat=None, eyes=None, neck=0):
    w, h, d = body
    bottom = 24 - leg[1]
    p.part("body", (0, bottom - h / 2, 0))
    p.box("body", (-w / 2, -h / 2, -d / 2), body, mat, None if head else eyes)
    for name, s in (("leg_r", -1), ("leg_l", 1)):
        p.part(name, (s * (w / 4 + 0.2), bottom, 0), anim=("leg", 0 if s < 0 else PI, 1))
        p.box(name, (-leg[0] / 2, 0, -leg[2] / 2), leg, leg_mat or mat)
    if arm:
        for name, s in (("arm_r", -1), ("arm_l", 1)):
            p.part(name, (s * (w / 2 + arm[0] / 2), bottom - h + 1.5, 0), (0, 0, -s * 0.12), None, ("arm", PI if s < 0 else 0, 1))
            p.box(name, (-arm[0] / 2, -1, -arm[2] / 2), arm, arm_mat or mat)
    if head:
        hw, hh, hd = head
        p.part("head", (0, bottom - h - neck, 0), anim=("look", 0, 1))
        p.box("head", (-hw / 2, -hh, -hd / 2), head, head_mat or mat, eyes)


def snake(p, mats, widths, lengths, head, head_mat, eyes, bend=0.35):
    """Segments behind each other, each a child of the one before."""
    y, z = 24 - widths[0] / 2, -sum(lengths) / 2 + 3
    p.part("neck", (0, y, z + 1), (-0.75, 0, 0))
    p.box("neck", (-widths[0] / 2, -widths[0] / 2, -5), (widths[0], widths[0], 6), mats[0])
    p.part("head", (0, 0, -4.6), (0.75, 0, 0), "neck", ("look", 0, 1))
    hw, hh, hd = head
    p.box("head", (-hw / 2, -hh / 2, -hd), head, head_mat, eyes)
    last, pivot = None, (0, y, z)
    for n, (w, length) in enumerate(zip(widths, lengths)):
        name = f"seg{n}"
        p.part(name, pivot, (0, bend if n % 2 else -bend, 0), last, ("wave", n * 0.9, 1))
        p.box(name, (-w / 2, -w / 2 + (widths[0] - w) / 2, 0), (w, w, length), mats[min(n, len(mats) - 1)])
        last, pivot = name, (0, 0, length - 0.6)


def fish(p, body, mat, fin, eyes, y=17, tail_len=3, tail_h=5, dorsal=(1, 3, 5), side=(4, 1, 3)):
    w, h, d = body
    p.hover = 1
    p.part("body", (0, y, 0))
    p.box("body", (-w / 2, -h / 2, -d / 2), body, mat, eyes)
    if dorsal:
        p.box("body", (-dorsal[0] / 2, -h / 2 - dorsal[1], -dorsal[2] / 2 + 1), dorsal, fin)
    if side:
        wings(p, fin, w / 2 - 0.2, y + h / 4, -d / 6, side, 0.5, speed=0.6)
    p.part("tail", (0, y, d / 2 - 0.3), anim=("sway", 0, 2))
    p.box("tail", (-w / 4 if w > 3 else -0.5, -h / 4, 0), (max(1, w // 2), max(1, h // 2), 2), mat)
    p.part("tailfin", (0, 0, 1.6), (0, 0, 0), "tail", ("sway", 0.8, 2))
    p.box("tailfin", (-0.5, -tail_h / 2, 0), (1, tail_h, tail_len), fin)


def six_legs(p, mat, x, y, zs, size=(5, 1, 1), droop=0.5):
    for n, z in enumerate(zs):
        for tag, s in (("r", -1), ("l", 1)):
            name = f"leg{n}{tag}"
            p.part(name, (s * x, y, z), (0, s * (n - (len(zs) - 1) / 2) * -0.35, s * droop), None, ("scuttle", n * 2.1 + (0 if s < 0 else PI), 1))
            w, h, d = size
            p.box(name, (-w if s < 0 else 0, -h / 2, -d / 2), size, mat)


# ---- the first three; their textures are painted in make_textures.py ----
@pal
def embernewt(p):
    p.size = (64, 64)
    p.part("body", (0, 19.5, 0), anim=("nod", 0, 0.2))
    p.box("body", (-4, -2.5, -5), (8, 5, 10), None, None, (0, 0))
    p.box("body", (-1, -4.5, -4), (2, 2, 8), None, None, (8, 26))
    p.part("tail", (0, 0, 4.5), (0, 0, 0), "body", ("sway", 0, 1))
    p.box("tail", (-1.5, -1.5, 0), (3, 3, 8), None, None, (24, 15))
    p.box("tail", (-1.5, -4.5, 6), (3, 4, 3), None, None, (46, 15))
    p.part("head", (0, 18.5, -4.5), anim=("look", 0, 1))
    p.box("head", (-3.5, -3, -5), (7, 5, 5), None, None, (0, 15))
    legs(p, None, 3.5, -3.5, 3.5, (2, 3, 2), (0, 26))


@pal
def mossbuck(p):
    p.size = (64, 64)
    p.part("body", (0, 10.5, 0))
    p.box("body", (-5, -5, -8), (10, 10, 16), None, None, (0, 0))
    p.box("body", (-5.5, -6, -6.5), (11, 3, 13), None, None, (0, 40))
    p.part("tail", (0, -2, 7.5), (0, 0, 0), "body", ("sway", 0, 1))
    p.box("tail", (-2, -1, 0), (4, 3, 3), None, None, (48, 28))
    p.part("head", (0, 7, -8), anim=("look", 0, 1))
    p.box("head", (-3, -5, -6), (6, 7, 7), None, None, (0, 26))
    p.box("head", (-2, -1, -8), (4, 3, 3), None, None, (48, 28))
    for name, s in (("antler_r", -1), ("antler_l", 1)):
        p.part(name, (s * 2, -5, -2), (-0.2, 0, s * 0.4), "head")
        p.box(name, (-0.5, -8, -0.5), (1, 8, 1), None, None, (38, 26))
        p.box(name, (-4 if s < 0 else 0, -5, -0.5), (4, 1, 1), None, None, (42, 26))
    legs(p, None, 3.4, -6, 6, (3, 9, 3), (26, 26))


@pal
def sparkweasel(p):
    p.size = (64, 64)
    p.part("body", (0, 18.5, 0))
    p.box("body", (-2.5, -2.5, -7), (5, 5, 14), None, None, (0, 0))
    p.part("tail", (0, -1, 6.5), (0.9, 0, 0), "body", ("sway", 0, 1))
    p.box("tail", (-1, -1, 0), (2, 2, 6), None, None, (0, 28))
    p.part("tail2", (0, 0, 5.5), (-1.5, 0, 0), "tail", ("sway", 1, 0.6))
    p.box("tail2", (-1, -1, 0), (2, 2, 6), None, None, (16, 28))
    p.part("tail3", (0, 0, 5.5), (1.7, 0, 0), "tail2", ("sway", 2, 0.6))
    p.box("tail3", (-1.5, -1.5, 0), (3, 3, 6), None, None, (32, 28))
    p.part("head", (0, 17.5, -6.5), anim=("look", 0, 1))
    p.box("head", (-2.5, -2.5, -5), (5, 4, 5), None, None, (0, 19))
    p.box("head", (-2.5, -4.5, -1.5), (2, 2, 1), None, None, (20, 19))
    p.box("head", (0.5, -4.5, -1.5), (2, 2, 1), None, None, (20, 19))
    legs(p, None, 1.6, -5, 5, (2, 4, 2), (26, 19))


# ---- grassland and forest ----
@pal
def puffram(p):
    wool, skin, horn = M("efe7d6", "fbf6ea").spots("dccfb8", 0.15, 2), M("6d5648", bottom="54423a"), M("d8b070").stripes("b98d4e", 1, 2)
    top = quad(p, (10, 9, 12), wool, (2, 5, 2), skin, (6, 6, 6), skin, Eyes(2, 2, "ffffff", (1, 2), nose="3a2a26"), 1)
    p.box("head", (-3.5, -6, -5), (7, 3, 6), wool)
    horns(p, horn, 3.4, -2, -3, (2, 4, 2), 1.7, 0.4, (2, 3, 2, 1.2, horn))
    tail(p, wool, top + 3, 5.5, (4, 4, 3), 0)


@pal
def burrowl(p):
    feathers = M("a67c50", "8f6841", "e4d2ae").spots("e9d9b8", 0.14)
    bird(p, (8, 8, 7), feathers.front("dcc498", 1), M("7d5a38").stripes("5f4329", 2, 2), M("e8b040"), M("d9b98a"), 3, (9, 7, 7),
         M("a67c50", "8f6841").front("e9dab8", 1), Eyes(2, 2, "ffd84a", (2, 2), "20160e"), (2, 2, 1), (5, 1, 4), tilt=-0.15, lift=0)
    ears(p, M("6b4a2e"), 3.4, -6.5, -2, (2, 3, 1), 0.5)


@pal
def petalhare(p):
    fur, leaf, petal = M("f4e3e6", "f9eef0", "fff8f8"), M("6fae4e"), M("f08cb4", "f7a8c6").front("ffd9e6", 1)
    quad(p, (6, 6, 8), fur, (2, 3, 2), fur, (6, 5, 5), fur, Eyes(1, 2, "ffffff", (1, 2), "5a2440", nose="e86a92"), 2)
    ears(p, M("7cba58", "8fce68").front("cfeeb0", 1), 1.8, -3.5, -2.2, (2, 7, 1), 0.25, -0.25)
    p.box("head", (-2.5, -4.4, -4.5), (5, 1, 4), petal)
    p.box("head", (-1, -5.2, -3.5), (2, 1, 2), M("ffd95a"))
    p.box("body", (-3.5, -3.8, -3), (7, 2, 5), leaf.low("8fce68", 1))
    tail(p, petal, 16.5, 3.5, (4, 4, 3), 0.2)


@pal
def voltbee(p):
    p.hover = 5
    body = M("ffd23e", "ffe06a", "fff0b0").stripes("3a2f4a", 2, 4, 2, 0)
    p.part("body", (0, 18, 0), (-0.12, 0, 0))
    p.box("body", (-3.5, -3.5, -3), (7, 7, 9), body)
    p.box("body", (-1, -1, 6), (2, 2, 2), M("3a2f4a"))
    p.box("body", (-0.5, -0.5, 8), (1, 1, 2), M("7fe8ff"))
    p.part("head", (0, 17.5, -2.6), anim=("look", 0, 1))
    p.box("head", (-3, -3, -4), (6, 6, 4), M("3a2f4a"), Eyes(2, 1, "ffffff", (2, 2), "35d0ff"))
    p.box("head", (-3.5, -2.6, -1), (7, 5, 2), M("fff0b0"))
    for name, s in (("feeler_r", -1), ("feeler_l", 1)):
        p.part(name, (s * 1.5, -3, -3), (0.5, 0, s * 0.4), "head", ("twitch", s, 1))
        p.box(name, (-0.5, -4, -0.5), (1, 4, 1), M("3a2f4a").high("7fe8ff", 1))
    wings(p, M("c8f2ff").outer("8fdcff", 1), 2.5, 14.6, 1, (7, 1, 4), -0.35, speed=4)
    six_legs(p, M("3a2f4a"), 2.4, 21, (-1, 1.5), (3, 1, 1), 1.1)


@pal
def blossomoth(p):
    p.hover = 4
    fluff, wing = M("fbe9f0", "fff6fa"), M("f29abf", "f7b2cf").outer("c65a8e", 2).spots("ffe3a0", 0.1, 2)
    p.part("body", (0, 17, 0), (-0.25, 0, 0))
    p.box("body", (-2, -2, -3), (4, 4, 5), fluff)
    p.box("body", (-1.5, -1.5, 2), (3, 3, 6), M("d9b3c6").stripes("b9879f", 2, 2))
    p.part("head", (0, 16, -2.5), anim=("look", 0, 1))
    p.box("head", (-2.5, -3, -4), (5, 5, 4), fluff, Eyes(1, 1, "ffffff", (2, 2), "4a2448"))
    for name, s in (("feeler_r", -1), ("feeler_l", 1)):
        p.part(name, (s * 1.4, -2.8, -3), (0.5, 0, s * 0.6), "head", ("twitch", s, 1))
        p.box(name, (-0.5, -4, -0.5), (1, 4, 1), M("8fce68"))
        p.box(name, (-1.5, -5.5, -0.5), (3, 2, 1), M("ffd95a"))
    wings(p, wing, 1.8, 15.6, -0.5, (9, 1, 8), -0.35, ((3, 1, 5), M("c65a8e").spots("ffe3a0", 0.2)), 1.6)
    p.part("low_r", (-1.8, 16.4, 3), (0, 0.5, 0.25), None, ("flap", 0.5, 1.6))
    p.box("low_r", (-6, -0.5, -1), (6, 1, 5), wing)
    p.part("low_l", (1.8, 16.4, 3), (0, -0.5, -0.25), None, ("flap", PI + 0.5, 1.6))
    p.box("low_l", (0, -0.5, -1), (6, 1, 5), wing)


@pal
def nutterling(p):
    fur = M("b8683a", "a55a30", "f3dcb8")
    quad(p, (5, 5, 7), fur.front("f3dcb8", 1), (2, 3, 2), M("8f4c28"), (6, 5, 5), fur, Eyes(1, 2, "ffffff", (1, 2), nose="4a2418"), 2, (2, 2, 1), M("f3dcb8"))
    ears(p, M("8f4c28"), 2.2, -3.2, -2, (2, 3, 1), 0.25)
    tail(p, fur, 18, 3, (3, 3, 4), 1.0, None, (((5, 4, 6), 0.7, M("c97a48", "d98c58").spots("f0b080", 0.12)), ((5, 5, 4), 0.9, M("e0a070", "f0c090"))))
    p.box("head", (-2.5, -4.6, -4), (5, 2, 4), M("7a5a34", "8c6a40").stripes("5e4426", 0, 2))
    p.box("head", (-0.5, -6, -2.5), (1, 2, 1), M("5e4426"))


@pal
def thornhog(p):
    hide, thorn = M("6a5a3e", "5a6a38", "8a785a"), M("4f8a3c", "63a24a")
    top = quad(p, (9, 8, 12), hide.spots("5f7a3e", 0.2, 2, 0.6), (2, 4, 2), M("4a3e2c"), (7, 6, 6), hide, Eyes(1, 3, "ffe08a", (1, 1), nose=None), 0, (4, 3, 2), M("b08a6a").front("7a5a48", 1))
    for n, z in enumerate((-4, -1, 2, 5)):
        for x in (-2.6, 0, 2.6):
            p.part(f"thorn{n}{x}", (x, top + 0.3, z), (-0.6, 0, x * 0.16))
            p.box(f"thorn{n}{x}", (-0.5, -4 if x == 0 else -3, -0.5), (1, 4 if x == 0 else 3, 1), thorn.high("d8efa0", 1))
    horns(p, M("f2ead2"), 2.6, 1.6, -7, (1, 3, 1), 0.35, -0.2)
    ears(p, M("5a6a38"), 3, -3.5, -2, (2, 2, 1), 0.5)
    tail(p, thorn, top + 3, 5.6, (1, 1, 4), 0.4)


@pal
def shadefox(p):
    fur, dark, glow = M("4a4468", "3c3658", "8d86b0"), M("2a2540"), "b08cff"
    top = quad(p, (6, 6, 11), fur, (2, 6, 2), dark, (7, 6, 5), fur, Eyes(2, 3, "e6d2ff", (1, 2), "8a4cff"), 2, (3, 2, 3), M("8d86b0").front("1c182c", 1))
    ears(p, dark.low(glow, 1), 2.5, -3.5, -2.5, (3, 5, 1), 0.22)
    tail(p, fur, top + 2, 5, (3, 3, 5), 0.25, None, (((5, 5, 7), -0.35, fur.back(glow, 3)), ((3, 3, 2), 0, M("e6d2ff"))))
    p.box("body", (-3.5, -3.6, -5.8), (7, 5, 3), M("8d86b0", "6c6590"))


@pal
def bramblebear(p):
    fur, moss = M("7a5236", "6a452c", "9c7452"), M("5c8f3e", "72aa4e").spots("d84a5a", 0.12)
    top = quad(p, (12, 11, 15), fur, (4, 6, 4), M("5a3a26"), (8, 7, 7), fur, Eyes(2, 3, "ffffff", (1, 2)), 0, (4, 3, 3), M("b08c68").front("2e1e16", 1))
    ears(p, M("5a3a26").front("b08c68", 1), 3.2, -3.8, -3, (3, 2, 2), 0.15)
    p.box("body", (-6.5, -6.6, -5), (13, 4, 11), moss)
    p.box("body", (-3, -8.4, -2), (6, 2, 6), moss)
    p.box("head", (-3, -5.2, -5), (6, 1, 5), moss)
    tail(p, fur, top + 4, 7, (3, 3, 2), 0.2)


@pal
def gloomcap(p):
    cap, stem = M("7a3fa0", "8f50b8", "3c2450").spots("8ff0e0", 0.16, 2), M("e4dac8", bottom="b8ac98")
    biped(p, (6, 7, 5), stem, (2, 3, 2), M("b8ac98"), (2, 5, 2), stem, None, None, Eyes(1, 2, "8ff0e0", (1, 2), "2a1a3a", mouth="8a7a68"))
    p.part("head", (0, 14.5, 0), anim=("look", 0, 0.4))
    p.box("head", (-7, -4, -7), (14, 4, 14), cap)
    p.box("head", (-5, -7, -5), (10, 3, 10), cap)
    p.box("head", (-2.5, -8.5, -2.5), (5, 2, 5), cap)
    p.part("sprout", (2, 21, 2.6), (-0.3, 0, 0.3))
    p.box("sprout", (-1.5, -4, -1.5), (3, 1, 3), cap)
    p.box("sprout", (-0.5, -3, -0.5), (1, 3, 1), stem)


# ---- cold ----
@pal
def frostfang(p):
    fur, ice = M("dce8f2", "eef6fc", "ffffff"), M("8fd4f5", "b8e8ff")
    top = quad(p, (7, 7, 13), fur.spots("b8cce0", 0.12, 2, 0.6), (2, 7, 2), M("b8cce0"), (7, 6, 6), fur, Eyes(1, 3, "ffffff", (1, 2), "1f7fc8"), 2, (3, 3, 3), M("ffffff").front("2a3a4c", 1))
    p.box("body", (-4.5, -4.6, -6.8), (9, 8, 5), M("b8cce0", "cfe0f0").low("eef6fc", 2))
    ears(p, M("9ab4cc"), 2.4, -3.5, -2.5, (2, 3, 1), 0.15)
    for n, z in enumerate((-3, 0, 3)):
        p.part(f"ice{n}", (0, top + 0.4, z), (-0.5, 0, 0))
        p.box(f"ice{n}", (-1, -5 + n, -1), (2, 5 - n, 2), ice.high("ffffff", 1))
    tail(p, fur, top + 2, 6, (3, 3, 8), -0.5, None, (((2, 2, 3), 0, ice),))


@pal
def snowpuff(p):
    down, flipper = M("f2f6fa", "ffffff", "dfe8f0"), M("5a7090", "4a5c78")
    p.part("body", (0, 18, 0))
    p.box("body", (-5, -5.5, -5), (10, 10, 10), M("6a82a4", "5a7090").front("f2f6fa", 9))
    p.part("head", (0, 13, 0), anim=("look", 0, 1))
    p.box("head", (-4, -5, -4), (8, 6, 8), M("5a7090", "4a5c78").front("f2f6fa", 2), Eyes(1, 4, "ffffff", (1, 2)))
    p.box("head", (-1.5, -2, -5.5), (3, 2, 2), M("f5a33a", "ffbe5c"))
    p.box("head", (-1.5, -7.5, -1), (3, 3, 3), M("ffffff"))
    for name, s in (("wing_r", -1), ("wing_l", 1)):
        p.part(name, (s * 5, 14.5, 0), (0, 0, -s * 0.35), None, ("arm", 0 if s < 0 else PI, 0.6))
        p.box(name, (-1 if s < 0 else 0, 0, -2), (1, 7, 4), flipper)
    for name, s in (("leg_r", -1), ("leg_l", 1)):
        p.part(name, (s * 2.4, 22.4, -1), anim=("leg", 0 if s < 0 else PI, 0.7))
        p.box(name, (-1.5, 0, -3), (3, 2, 4), M("f5a33a"))
    tail(p, flipper, 21, 4.6, (3, 1, 3), 0.4)


@pal
def glacierhorn(p):
    wool, ice, skin = M("7a5a50", "8c6a5e", "5e443c").stripes("6a4c44", 2, 3), M("a8e0fa", "d0f2ff").high("ffffff", 1), M("9c8478", bottom="7a665c")
    top = quad(p, (13, 13, 17), wool, (4, 6, 4), M("5e443c"), (9, 9, 7), wool, Eyes(3, 5, "ffffff", (1, 2)), 0)
    p.box("body", (-7, -7.4, -7), (14, 10, 12), wool.low("5e443c", 2))
    p.box("head", (-3.5, -8, -6), (7, 3, 6), wool)
    p.part("trunk", (0, 1, -7), (0.15, 0, 0), "head", ("nod", 0, 1))
    p.box("trunk", (-1.5, -1, -3), (3, 7, 3), skin.stripes("86706a", 1, 3))
    p.part("trunk2", (0, 5.5, -1.5), (-0.5, 0, 0), "trunk", ("nod", 1, 1))
    p.box("trunk2", (-1, 0, -1), (2, 5, 2), skin.stripes("86706a", 1, 3))
    for name, s in (("tusk_r", -1), ("tusk_l", 1)):
        p.part(name, (s * 3.2, 2.4, -6.5), (0.5, -s * 0.15, 0), "head")
        p.box(name, (-1, -1, -6), (2, 2, 6), ice)
        p.part(name + "2", (0, 0, -5.6), (-0.8, 0, 0), name)
        p.box(name + "2", (-0.5, -0.5, -4), (1, 1, 4), ice)
        p.part("flap" + name[-1], (s * 4.5, -3, -2), (0, s * 0.5, 0), "head", ("twitch", s, 1))
        p.box("flap" + name[-1], (-1 if s < 0 else 0, 0, 0), (1, 6, 5), wool)
    tail(p, wool, top + 4, 8.2, (1, 1, 6), -0.9)


@pal
def auroralynx(p):
    fur = M("a8b4d8", "bcc8e8", "eef2fc").spots("7a88b8", 0.14)
    top = quad(p, (6, 6, 11), fur, (2, 7, 2), M("8c98c4"), (7, 6, 5), fur, Eyes(2, 3, "ffffff", (1, 2), "28c08c", nose="e08ab0"), 2, (4, 2, 1), M("eef2fc"))
    ears(p, M("7a88b8").high("66f0c0", 1), 2.6, -3.4, -2, (2, 5, 1), 0.2)
    p.box("head", (-4.5, -1.5, -3), (9, 5, 2), M("eef2fc"))
    colors = ("66f0c0", "70c8ff", "c08cff")
    for n, c in enumerate(colors):
        p.part(f"ribbon{n}", ((n - 1) * 2, top + 1.5, 5), (0.5 - n * 0.1, (n - 1) * 0.3, 0), None, ("sway", n, 1.4))
        p.box(f"ribbon{n}", (-1, -0.5, 0), (2, 1, 9), M(c).back("ffffff", 1))
    p.box("body", (-1, -3.8, -5), (2, 1, 9), M("66f0c0", "8ff8d8"))


# ---- wet land ----
@pal
def mudgulp(p):
    skin = M("6f7a48", "5e6a3c", "cfc08a").spots("8a5e3a", 0.2, 2)
    p.part("body", (0, 18, 1))
    p.box("body", (-6, -4, -6), (12, 8, 11), skin.low("b8a46e", 2))
    p.part("head", (0, 16, -4), anim=("look", 0, 0.5))
    p.box("head", (-6.5, -4, -5), (13, 4, 7), skin)
    p.box("head", (-6, 0, -4.6), (12, 4, 6), M("cfc08a", bottom="b0a070").front("cfc08a", 1))
    for s in (-1, 1):
        p.box("head", (s * 4 - 2, -7, -4.5), (4, 4, 4), skin, Eyes(1, 0, "ffe070", (1, 2), "20180e"))
    p.box("body", (-3, -5.4, -2), (6, 2, 5), M("7a4e30", "8c5c38"))
    p.box("body", (-0.5, -8, 0), (1, 3, 1), M("6fae4e"))
    for name, s, z, phase in (("leg_fr", -1, -4, PI), ("leg_fl", 1, -4, 0), ("leg_br", -1, 4.5, 0), ("leg_bl", 1, 4.5, PI)):
        p.part(name, (s * 6, 20, z), anim=("leg", phase, 0.7))
        p.box(name, (-2, 0, -2), (4, 3, 4), skin)
        p.box(name, (-2.5, 3, -4), (5, 1, 6), M("5e6a3c"))


@pal
def bogcroc(p):
    hide = M("4f7a5a", "3e6448", "b8c890").spots("365440", 0.16, 2)
    top = quad(p, (9, 6, 16), hide, (3, 3, 3), M("3e6448"), (8, 5, 6), hide, Eyes(0, 4, "ffe060", (1, 2), "1a2010"), -1, (6, 4, 8), hide.low("f4f0dc", 1))
    p.box("head", (-3.5, -5, -5), (2, 2, 3), hide)
    p.box("head", (1.5, -5, -5), (2, 2, 3), hide)
    for z in (-6, -2, 2, 6):
        for x in (-2, 2):
            p.box("body", (x - 1, -4.6, z - 1), (2, 2, 2), M("2e4a36").high("7cc0c8", 1))
    tail(p, hide, top + 3, 7.6, (6, 4, 7), 0, None, (((4, 3, 7), 0, hide.ridge("2e4a36", 2)), ((2, 2, 6), 0, M("3e6448"))))


@pal
def lilyturtle(p):
    skin, shell = M("7cb88a", "6aa678", "cfe8b8"), M("3f8a52", "4fa264").spots("358048", 0.25, 2)
    top = quad(p, (9, 4, 10), skin.low("e8e0b0", 1), (3, 3, 3), skin, (5, 5, 5), skin, Eyes(1, 1, "ffffff", (1, 2)), 0, forward=2)
    p.box("body", (-6, -5, -6), (12, 5, 12), shell.low("8a6a3e", 1))
    p.box("body", (-4, -7, -4), (8, 2, 8), shell)
    p.part("flower", (0, top - 3.4, 0), (0, 0.4, 0))
    p.box("flower", (-3, -1, -3), (6, 1, 6), M("f8c0dc", "ffd6ea").outer("e880b4", 1))
    p.box("flower", (-2, -2.5, -2), (4, 2, 4), M("f49ac4", "ffe0f0"))
    p.box("flower", (-1, -3.4, -1), (2, 1, 2), M("ffd95a"))
    tail(p, skin, top + 3, 5.5, (2, 1, 3), -0.3)


@pal
def ripplotter(p):
    fur = M("5a4a5c", "4c3e50", "d8c4b0")
    quad(p, (6, 5, 13), fur, (2, 3, 2), M("3e3242"), (6, 5, 5), fur, Eyes(1, 2, "ffffff", (1, 2)), 1, (4, 2, 1), M("d8c4b0").front("2a1c24", 1))
    ears(p, M("3e3242"), 2.6, -2.6, -1.8, (2, 1, 1), 0.3)
    p.box("body", (-3.5, -3, -6), (7, 3, 3), M("4ab8e0", "7ad8f5"))
    p.box("body", (-1, -3.6, -3), (2, 1, 8), M("4ab8e0", "7ad8f5"))
    tail(p, fur, 18, 6, (3, 2, 6), -0.25, None, (((5, 1, 6), 0.2, M("4ab8e0", "7ad8f5").back("c8f2ff", 2)),))


@pal
def tidegull(p):
    bird(p, (7, 6, 10), M("f4f6f8", "dfe6ec"), M("8fa6bc", "7c94ac").back("2c3a4c", 3), M("f5b040").front("e0503a", 1), M("f09a3a"), 4, (5, 5, 5),
         M("ffffff"), Eyes(1, 1, "ffffff", (1, 2), "1c3a5c"), (2, 2, 4), (5, 1, 5), M("4aa8d8", "6cc4ee").back("ffffff", 1), -0.1, 2)
    p.box("head", (-0.5, -7, -2.5), (1, 2, 4), M("4aa8d8", "8fe0ff"))


@pal
def coralclaw(p):
    shell = M("e8604a", "f27a5e", "f8c8a0").spots("ffb088", 0.15)
    p.part("body", (0, 18.5, 0))
    p.box("body", (-6, -3, -4), (12, 5, 9), shell)
    p.box("body", (-4, -4.4, -2), (8, 2, 6), shell)
    for x, h, c in ((-3, 5, "f48cc0"), (0, 7, "ffb84a"), (3, 4, "b07cf0")):
        p.box("body", (x - 1, -4 - h, 0), (2, h, 2), M(c).high("ffffff", 1))
    for s in (-1, 1):
        p.box("body", (s * 2.5 - 0.5, -6, -4), (1, 3, 1), shell)
        p.box("body", (s * 2.5 - 1, -8, -4.5), (2, 2, 2), M("20242c", "ffffff"))
        n = "r" if s < 0 else "l"
        p.part("arm_" + n, (s * 5.5, 18, -3), (0, -s * 0.5, 0), None, ("twitch", s, 1.5))
        p.box("arm_" + n, (-1, -1, -4), (2, 2, 4), shell)
        p.box("arm_" + n, (-2, -3, -9), (4, 4, 5), shell)
        p.box("arm_" + n, (-2, 1, -8), (4, 1, 4), M("f8c8a0"))
    six_legs(p, M("c84a38"), 5.5, 19.5, (-1.5, 1, 3.5), (5, 1, 1), 0.85)


# ---- dry land ----
@pal
def dunescuttle(p):
    shell, dark = M("d8a860", "e4ba78", "b88848").stripes("b88848", 2, 3), M("8a5a34")
    p.part("body", (0, 19.5, 0))
    p.box("body", (-4, -2, -5), (8, 4, 11), shell)
    p.part("head", (0, 19, -4.6), anim=("look", 0, 0.5))
    p.box("head", (-3.5, -2, -3), (7, 4, 3), shell, Eyes(1, 2, "7cf5d0", (1, 1), "1a3a30"))
    for s in (-1, 1):
        n = "r" if s < 0 else "l"
        p.part("arm_" + n, (s * 3.5, 19.5, -5), (0, -s * 0.45, 0), None, ("twitch", s, 1.5))
        p.box("arm_" + n, (-1, -1, -4), (2, 2, 4), dark)
        p.box("arm_" + n, (-2, -1.5, -9), (4, 3, 5), shell)
        p.box("arm_" + n, (s * -1.6 - 0.5, -0.5, -11), (1, 1, 2), dark)
    p.part("tail", (0, 18.5, 5.5), (0.9, 0, 0), None, ("sway", 0, 0.5))
    p.box("tail", (-1.5, -1.5, 0), (3, 3, 5), shell)
    p.part("tail2", (0, 0, 4.6), (0.9, 0, 0), "tail", ("sway", 1, 0.5))
    p.box("tail2", (-1.5, -1.5, 0), (3, 3, 5), shell)
    p.part("tail3", (0, 0, 4.6), (1.0, 0, 0), "tail2", ("sway", 2, 0.5))
    p.box("tail3", (-1, -1, 0), (2, 2, 4), dark)
    p.box("tail3", (-1.5, -1.5, 3), (3, 3, 3), M("5ce0b8", "8cf5d8"))
    six_legs(p, dark, 3.6, 20, (-3, 0, 3), (6, 1, 1), 0.7)


@pal
def cactling(p):
    skin = M("5ea04a", "72b85a").stripes("4a8a3a", 0, 3).spots("f0ecc8", 0.07)
    biped(p, (8, 12, 8), skin, (3, 3, 3), M("4a8a3a"), None, None, None, None, Eyes(3, 2, "ffffff", (1, 2), mouth=None))
    p.box("body", (-1, 0.5, -4.4), (2, 1, 1), M("2e5a24"))
    for s, h, y in ((-1, 6, 14), (1, 5, 16)):
        n = "arm_r" if s < 0 else "arm_l"
        p.part(n, (s * 4, y, 0), (0, 0, 0), None, ("arm", PI if s < 0 else 0, 0.5))
        p.box(n, (-3 if s < 0 else 0, -1.5, -1.5), (3, 3, 3), skin)
        p.box(n, (-4.5 if s < 0 else 1.5, -h, -1.5), (3, h, 3), skin)
    p.box("body", (-3, -7.2, -3), (6, 2, 6), M("f05a8c", "ff8ab0"))
    p.box("body", (-1.5, -8.6, -1.5), (3, 2, 3), M("ffd24a"))


@pal
def dunecoil(p):
    a, b = M("d0a050", "b8863c", "f0dca8").stripes("8a5a30", 2, 4, 2), M("c89848", "b07e38", "f0dca8").stripes("8a5a30", 2, 3)
    snake(p, [a, a, a, b, b], [5, 5, 4, 3, 2], [7, 7, 7, 6, 5], (7, 4, 7), M("d0a050", "b8863c", "f0dca8").ridge("8a5a30", 3),
          Eyes(1, 3, "ff7a3a", (1, 2), "2a1408"))
    p.box("head", (-0.5, 0.6, -9), (1, 1, 2), M("e0405a"))
    horns(p, M("f0dca8"), 2.4, -1.8, -4, (1, 2, 1), 0.4, 0.4)


@pal
def mirajackal(p):
    fur, dark, gold = M("c87840", "b0643a", "f0c890"), M("3a2a34"), M("f5c84a", "ffe07a")
    top = quad(p, (6, 7, 11), fur, (2, 8, 2), fur.low("3a2a34", 3), (6, 5, 5), fur, Eyes(1, 2, "ffe07a", (1, 2), "3a1408"), 4, (3, 3, 4), dark.back("c87840", 1))
    ears(p, dark.front("f0c890", 1), 2, -3.2, -2, (2, 6, 1), 0.15)
    p.box("body", (-3.5, -4, -5.6), (7, 5, 3), gold)
    p.box("head", (-3.4, -3.6, -4), (7, 1, 2), gold)
    tail(p, fur, top + 2, 5, (2, 2, 6), -0.6, None, (((3, 3, 5), 0.4, M("ff8a30", "ffb050").back("ffe88a", 2)),))


@pal
def rockhorn(p):
    hide, stone = M("a08c7c", "8e7a6c", "c0ae9c"), M("6e6a6c", "807c7e").spots("5a5658", 0.2, 2)
    top = quad(p, (12, 11, 17), hide.spots("8a7668", 0.14, 2), (4, 6, 4), M("7a685c"), (8, 8, 9), hide, Eyes(2, 6, "ffffff", (1, 2), side=False), -3)
    p.box("body", (-6.6, -6.4, -7), (13, 6, 6), stone)
    p.box("body", (-6.4, -6, 1), (13, 5, 6), stone)
    p.box("head", (-4.5, -5.6, -6), (9, 3, 5), stone)
    p.part("horn", (0, -3.5, -8), (0.35, 0, 0), "head")
    p.box("horn", (-1.5, -7, -1.5), (3, 7, 3), M("e8dcc4").high("ffffff", 2))
    p.box("head", (-1, -7.5, -4.5), (2, 2, 2), M("e8dcc4"))
    ears(p, hide, 3.4, -5, -1, (2, 3, 1), 0.4)
    tail(p, hide, top + 3, 8, (1, 1, 6), -0.9)


@pal
def zebrolt(p):
    coat = M("f2f0ea", "ffffff").stripes("2e2a44", 2, 4, 2)
    top = quad(p, (8, 8, 15), coat, (2, 9, 2), coat.low("2e2a44", 2), (5, 5, 8), M("f2f0ea").stripes("2e2a44", 2, 3), Eyes(1, 1, "ffffff", (1, 2), side=False), 8, (4, 3, 2), M("2e2a44"), 2)
    p.part("neck", (0, top + 2, -6), (0.55, 0, 0))
    p.box("neck", (-2, -10, -2.5), (4, 11, 5), M("f2f0ea").stripes("2e2a44", 1, 4, 2))
    p.box("neck", (-0.5, -11, 1.5), (1, 11, 3), M("ffd23e", "ffe88a").back("fff8c8", 1))
    p.box("head", (-0.5, -5.6, -4), (1, 2, 5), M("ffd23e", "ffe88a"))
    ears(p, coat, 1.8, -3.3, -0.8, (2, 3, 1), 0.2)
    tail(p, M("2e2a44"), top + 2, 7, (1, 1, 5), -0.9, None, (((3, 1, 3), 0.7, M("ffd23e")), ((2, 1, 4), -0.9, M("fff08a"))))


@pal
def cindermane(p):
    fur, mane = M("d89048", "c87f3c", "f4d8a0"), M("e8501e", "ff7a2a").spots("ffc040", 0.22, 2)
    top = quad(p, (8, 8, 14), fur, (3, 7, 3), fur.low("a85a28", 2), (7, 7, 6), fur, Eyes(2, 3, "ffe88a", (1, 2), "5a1a08"), 1, (4, 3, 2), M("f4d8a0").front("6a2a18", 1))
    p.box("head", (-6, -7, -4), (12, 13, 4), mane)
    p.box("head", (-5, -6, 0), (10, 11, 3), M("b8361a", "d84a1e").spots("ff8a30", 0.2, 2))
    ears(p, fur, 3, -6, -3.5, (2, 2, 1), 0.2)
    tail(p, fur, top + 2, 6.6, (2, 2, 8), -0.5, None, (((4, 4, 4), 0.4, mane),))


# ---- jungle and mountains ----
@pal
def vinemonk(p):
    fur, face = M("6a7a3a", "5a8a3a", "8a9a5a"), M("e8c898")
    biped(p, (6, 7, 5), fur.front("c8b888", 1), (2, 5, 2), M("5a4a30"), (2, 9, 2), fur.low("5a4a30", 2), (8, 7, 6), fur.front("e8c898", 1), Eyes(2, 2, "ffffff", (1, 2), mouth="8a5a40"), 0)
    p.box("head", (-5.5, -5, -1), (2, 3, 2), face)
    p.box("head", (3.5, -5, -1), (2, 3, 2), face)
    p.part("tuft", (0, -7, -1), (0.2, 0, 0), "head", ("twitch", 1, 1))
    p.box("tuft", (-3, -1, -2), (6, 1, 4), M("4fae4a"))
    p.box("tuft", (-0.5, -4, -0.5), (1, 3, 1), M("4fae4a"))
    p.box("tuft", (0.5, -4.5, -0.5), (3, 1, 1), M("8fe06a"))
    tail(p, M("4fae4a"), 18, 2, (1, 1, 6), 0.2, None, (((1, 1, 5), 0.9, M("4fae4a")), ((3, 1, 3), 0.9, M("8fe06a"))))


@pal
def stormacaw(p):
    bird(p, (6, 7, 8), M("2f6fe0", "2a5fc8", "ffd23e").front("ffd23e", 2), M("2a5fc8").back("38e0d0", 4).high("ffd23e", 2), M("2a2438"), M("4a4458"), 3, (6, 6, 6),
         M("2f6fe0").front("f4f0ff", 1), Eyes(1, 2, "ffe04a", (1, 2), "1a1430"), (2, 3, 2), (3, 1, 10), M("38e0d0").stripes("ffd23e", 2, 4), -0.5, 1)
    for n, (z, c) in enumerate(((-2.5, "ffd23e"), (-0.5, "38e0d0"), (1.5, "ffd23e"))):
        p.part(f"crest{n}", (0, -5.6, z), (-0.5 - n * 0.3, 0, 0), "head", ("twitch", n, 0.7))
        p.box(f"crest{n}", (-0.5, -5, -0.5), (1, 5, 1), M(c))


@pal
def fernadon(p):
    skin, fern = M("6fb06a", "5a9c5c", "d8e8a8").stripes("4a864e", 2, 4), M("3f8a3a", "58a84a").back("a8e070", 1)
    top = 12
    p.part("body", (0, top + 3, 1), (0.0, 0, 0))
    p.box("body", (-3.5, -3, -5), (7, 7, 11), skin)
    p.part("neck", (0, top + 2, -3), (0.35, 0, 0))
    p.box("neck", (-2, -7, -2), (4, 8, 4), skin)
    p.part("head", (0, top - 4.2, -5.2), anim=("look", 0, 1))
    p.box("head", (-3, -4, -5), (6, 5, 7), M("6fb06a", "5a9c5c"), Eyes(1, 2, "ffe070", (1, 2), "1c2a14"))
    p.box("head", (-2, -2, -8), (4, 3, 3), M("6fb06a").low("d8e8a8", 1))
    for n, s in ((0, -1), (1, 0), (2, 1)):
        p.part(f"fern{n}", (s * 1.8, -3.6, 0.5), (0.9, s * 0.45, 0), "head", ("twitch", n, 0.7))
        p.box(f"fern{n}", (-1, -0.5, 0), (2, 1, 7), fern)
    for name, s in (("leg_r", -1), ("leg_l", 1)):
        p.part(name, (s * 3, 17, 1.5), anim=("leg", 0 if s < 0 else PI, 1))
        p.box(name, (-1.5, -1, -2), (3, 5, 4), skin)
        p.box(name, (-1, 4, -0.5), (2, 3, 2), M("4a864e"))
        p.box(name, (-1.5, 6, -2.5), (3, 1, 4), M("4a864e"))
        a = "arm_r" if s < 0 else "arm_l"
        p.part(a, (s * 2.6, 14.5, -3.4), (-0.6, 0, 0), None, ("arm", 0, 0.4))
        p.box(a, (-0.5, 0, -0.5), (1, 4, 1), M("4a864e"))
    tail(p, skin, 14.5, 6.5, (4, 4, 6), -0.1, None, (((3, 3, 6), 0.1, skin), ((5, 1, 6), 0.1, fern)))


@pal
def cragoat(p):
    fur, stone = M("b8b0a6", "ccc6bc", "9a9288"), M("76706c", "8a8480").stripes("5c5754", 1, 2)
    top = quad(p, (8, 8, 12), fur, (2, 7, 2), M("6a625c"), (5, 6, 7), fur, Eyes(1, 1, "ffd86a", (1, 2), "2a2018", nose=None), 3, (3, 3, 1), M("8a8078"))
    p.box("head", (-1, 2, -6), (2, 4, 1), M("e8e2d8"))
    horns(p, stone, 1.8, -3.6, -1.5, (2, 5, 2), 0.35, -0.6, (2, 5, 2, -1.1, stone))
    ears(p, fur, 2.8, -1.8, -1, (3, 1, 1), 0.3)
    p.box("body", (-4.5, -4.8, -3), (9, 3, 7), stone.spots("7a9a5a", 0.15, 2))
    tail(p, fur, top + 1.5, 5.6, (2, 2, 3), 0.7)


@pal
def galehawk(p):
    bird(p, (7, 7, 9), M("5c6478", "4c5468", "e4e8f0").front("e4e8f0", 2), M("424a5e").back("8fe4ff", 2), M("f0c040").front("3a3440", 1), M("e0b040"), 4, (6, 5, 6),
         M("e4e8f0", "ffffff"), Eyes(1, 2, "ffd84a", (1, 2), "20242c"), (2, 2, 2), (5, 1, 7), M("424a5e").back("8fe4ff", 2), -0.45, 1)
    for s in (-1, 1):
        n = "brow_r" if s < 0 else "brow_l"
        p.part(n, (s * 2.4, -4.6, -2), (0.5, s * 0.3, 0), "head")
        p.box(n, (-0.5, -1, 0), (1, 1, 6), M("8fe4ff", "c8f4ff"))


@pal
def pebblit(p):
    stone, gem = M("8c8a88", "a09e9c").spots("74726f", 0.25, 2), M("6ad0a0", "a0f0c8")
    biped(p, (10, 8, 8), stone.spots("7a9a5a", 0.12, 2, 0.4), (3, 3, 4), M("74726f"), (4, 8, 4), stone, None, None, Eyes(2, 2, "c8ffe4", (2, 2), "1f8a5c"))
    p.box("body", (-3, -7, -2), (5, 3, 5), stone)
    for x, h, z in ((3, 5, 0), (1.5, 3, 2), (-3.5, 3, 1)):
        p.box("body", (x - 1, -4 - h, z - 1), (2, h, 2), gem.high("ffffff", 1))


# ---- water ----
@pal
def gillfin(p):
    fish(p, (4, 7, 11), M("f07a3a", "e0602a", "ffd9a0").stripes("fff4e0", 2, 5, 2, 2), M("ffc25a").outer("ff8a3a", 1), Eyes(2, 2, "ffffff", (1, 2)), tail_len=4, tail_h=7)
    p.box("body", (-1, 0.5, -6.2), (2, 1, 1), M("c04a20"))


@pal
def zapeel(p):
    skin = M("3a4a8c", "2e3c74", "ffe04a").spots("ffe04a", 0.12)
    p.hover = 1
    snake(p, [skin, skin, skin, skin, M("2e3c74").ridge("ffe04a", 1)], [4, 4, 4, 3, 2], [7, 7, 6, 6, 6], (5, 4, 7), skin, Eyes(1, 1, "fff6b0", (1, 2), "0e1430"), 0.3)
    for n in (0, 1, 2, 3):
        p.box(f"seg{n}", (-0.5, -4.4, 0), (1, 3, 5), M("ffe04a", "fff6b0"))
    p.box("seg4", (-0.5, -2.5, 3), (1, 5, 5), M("ffe04a", "fff6b0"))


@pal
def jellume(p):
    p.hover = 4
    bell = M("a08cf0", "c4b4ff", "6a58c0").low("7ce8ff", 1).spots("e0d6ff", 0.12)
    p.part("body", (0, 13, 0), anim=("pulse", 0, 1))
    p.box("body", (-5, -5, -5), (10, 6, 10), bell, Eyes(2, 2, "ffffff", (1, 2), "2a1c5a"))
    p.box("body", (-3.5, -6.6, -3.5), (7, 2, 7), M("c4b4ff", "e0d6ff"))
    p.box("body", (-1.5, 1, -1.5), (3, 4, 3), M("ffb8f0"))
    for n, (x, z) in enumerate(((-3.5, -3.5), (3.5, -3.5), (-3.5, 3.5), (3.5, 3.5), (0, 3.8), (0, -3.8))):
        p.part(f"arm{n}", (x, 14, z), (0.0, 0, 0), None, ("dangle", n * 1.1, 1))
        p.box(f"arm{n}", (-0.5, 0, -0.5), (1, 5, 1), M("8c7ae0"))
        p.part(f"arm{n}b", (0, 4.8, 0), (0, 0, 0), f"arm{n}", ("dangle", n * 1.1 + 1, 1))
        p.box(f"arm{n}b", (-0.5, 0, -0.5), (1, 5, 1), M("7ce8ff"))


@pal
def mantide(p):
    p.hover = 2
    top = M("2c6a94", "24587c", "e8f2f6").spots("9ad8f0", 0.08, 2)
    p.part("body", (0, 18, 0))
    p.box("body", (-4, -1.5, -6), (8, 3, 12), top, Eyes(0, 4, "ffffff", (1, 2), "0c2030"))
    wings(p, top.back("4a9cc8", 2), 3.8, 18, -0.5, (8, 2, 9), 0.08, ((5, 1, 5), top.outer("9ad8f0", 1)), 0.9)
    for s in (-1, 1):
        p.box("body", (s * 2.8 - 1, -1, -8.5), (2, 2, 3), M("24587c"))
    tail(p, M("24587c"), 18, 5.6, (2, 1, 6), 0, None, (((1, 1, 8), 0, M("9ad8f0")),))


@pal
def kelpling(p):
    p.hover = 1
    skin, kelp = M("5aa86a", "6cc07c", "d8e8a0").stripes("48905a", 1, 3), M("3a7a3c", "4c9a48").outer("a0d060", 1)
    p.part("body", (0, 14, 0), (0.1, 0, 0))
    p.box("body", (-2.5, -4, -2.5), (5, 8, 5), skin.front("e8e4a8", 1))
    p.part("head", (0, 10.5, -0.5), anim=("look", 0, 0.8))
    p.box("head", (-2.5, -5, -3), (5, 5, 6), skin, Eyes(1, 1, "ffffff", (1, 2)))
    p.box("head", (-1, -2.5, -7), (2, 2, 4), skin)
    for n, z in enumerate((-1.5, 0.5, 2.5)):
        p.part(f"crest{n}", (0, -4.8, z), (-0.4 - n * 0.3, 0, 0), "head", ("twitch", n, 1))
        p.box(f"crest{n}", (-1, -4, -0.5), (2, 4, 1), kelp)
    p.part("fin", (0, 14, 2.4), anim=("sway", 0, 1.5))
    p.box("fin", (-0.5, -3, 0), (1, 5, 4), kelp)
    p.part("curl", (0, 17.6, 0), (0.15, 0, 0), None, ("nod", 0, 1))
    p.box("curl", (-1.5, 0, -1.5), (3, 4, 3), skin)
    p.part("curl2", (0, 3.6, 0.6), (-1.1, 0, 0), "curl", ("nod", 1, 1))
    p.box("curl2", (-1, 0, -1), (2, 4, 2), skin)


@pal
def narwhisp(p):
    fish(p, (8, 7, 14), M("a8c4d8", "8caac4", "f0f6fa").spots("7c9ab4", 0.14), M("8caac4"), Eyes(3, 4, "ffffff", (1, 2)), 18, 3, 1, (1, 1, 5), (5, 1, 4))
    p.box("tailfin", (-5, -0.5, 1), (10, 1, 4), M("8caac4"))
    p.part("horn", (0, 16.5, -6.6), (-0.15, 0, 0))
    p.box("horn", (-1, -1, -5), (2, 2, 5), M("bfeaff", "e4f8ff").stripes("8fd0f0", 2, 2))
    p.box("horn", (-0.5, -0.5, -10), (1, 1, 5), M("e4f8ff").stripes("a8e0f8", 2, 2))


@pal
def abyssangler(p):
    fish(p, (9, 9, 10), M("2e3450", "242a44", "4a4468").spots("4ae0c8", 0.07), M("4a4468").outer("4ae0c8", 1), Eyes(2, 3, "d8fff4", (2, 2), "12a088"), 17, 3, 7, None, (4, 1, 4))
    p.part("jaw", (0, 20.5, -3), (0.25, 0, 0), None, ("nod", 0, 0.6))
    p.box("jaw", (-5, -1, -5), (10, 3, 7), M("242a44"))
    for x in (-4, -1.5, 1, 3.5):
        p.box("jaw", (x - 0.5, -3, -5), (1, 2, 1), M("f0f4e8"))
    p.part("lure", (0, 12.6, -2), (-0.4, 0, 0), None, ("nod", 1, 1))
    p.box("lure", (-0.5, -6, -0.5), (1, 6, 1), M("4a4468"))
    p.part("lure2", (0, -5.6, 0), (1.5, 0, 0), "lure", ("nod", 2, 1))
    p.box("lure2", (-0.5, -5, -0.5), (1, 5, 1), M("4a4468"))
    p.box("lure2", (-1.5, -8, -1.5), (3, 3, 3), M("8affe0", "d8fff4"))


# ---- mushroom fields and caves ----
def snail(p, skin, shell, eyes_mat, crown):
    p.part("body", (0, 22, 0))
    p.box("body", (-2.5, -1.5, -6), (5, 3, 13), skin)
    p.part("head", (0, 20.5, -5), (0.0, 0, 0), None, ("look", 0, 0.8))
    p.box("head", (-2.5, -4, -3), (5, 5, 4), skin, Eyes(2, 1, "ffffff", (1, 2)))
    for s in (-1, 1):
        n = "eye_r" if s < 0 else "eye_l"
        p.part(n, (s * 1.5, -3.8, -1.5), (0.3, 0, s * 0.3), "head", ("twitch", s, 1))
        p.box(n, (-0.5, -4, -0.5), (1, 4, 1), skin)
        p.box(n, (-1, -5.5, -1), (2, 2, 2), eyes_mat)
    p.part("shell", (0, 20.6, 1.5), (-0.12, 0, 0), None, ("nod", 0, 0.4))
    p.box("shell", (-4, -9, -4.5), (8, 9, 9), shell)
    p.box("shell", (-5, -7, -2.5), (10, 5, 5), shell)
    crown(p)


@pal
def sporesnail(p):
    cap = M("c83a3a", "e04a44", "8a2424").spots("fff4e8", 0.18, 2)

    def crown(q):
        q.box("shell", (-5, -11, -5.5), (10, 3, 11), cap)
        q.box("shell", (-3, -12.6, -3.5), (6, 2, 7), cap)
    snail(p, M("d8b8a8", "e4c8ba"), M("e8d8c0", bottom="c0a890").stripes("cdb89c", 1, 3), M("fff4e8", "c83a3a"), crown)


@pal
def lumisnail(p):
    def crown(q):
        for x, h, z in ((-2, 4, -2), (1.5, 6, 0), (-1, 3, 2.5)):
            q.box("shell", (x - 1, -9 - h, z - 1), (2, h, 2), M("6ae8f0", "c8fcff").high("ffffff", 1))
    snail(p, M("6a8ab0", "7c9cc4"), M("345078", "4a6a98").stripes("6ae8f0", 1, 4).spots("9af4ff", 0.06), M("c8fcff", "ffffff"), crown)


@pal
def glowgeck(p):
    skin = M("58b86a", "4aa85c", "e8f0a8").spots("ffb84a", 0.16)
    top = quad(p, (6, 4, 11), skin, (2, 3, 2), skin, (7, 4, 6), skin, Eyes(1, 3, "ffe88a", (1, 2), "1a3018"), 0)
    p.box("head", (-4, -4.2, -4.5), (2, 2, 2), skin)
    p.box("head", (2, -4.2, -4.5), (2, 2, 2), skin)
    for n, z in enumerate((-3.5, 0, 3.5)):
        p.part(f"berry{n}", (0, top, z), (-0.2, 0, 0), None, ("twitch", n, 0.8))
        p.box(f"berry{n}", (-0.5, -2, -0.5), (1, 2, 1), M("3f8a3a"))
        p.box(f"berry{n}", (-1.5, -4.5, -1.5), (3, 3, 3), M("ffa83a", "ffe08a"))
    tail(p, skin, top + 2, 5, (4, 3, 6), 0, None, (((3, 2, 5), 0.1, skin), ((2, 1, 4), 0.2, M("ffb84a"))))


@pal
def gembat(p):
    p.hover = 5
    fur, gem = M("4c3c5c", "40324e", "8a7298"), M("e06ac0", "ffa8e4")
    p.part("body", (0, 17, 0), (0.2, 0, 0))
    p.box("body", (-3, -3, -3), (6, 7, 5), fur.front("8a7298", 1))
    p.box("body", (-1, -1, -4), (2, 3, 2), gem.high("ffffff", 1))
    p.part("head", (0, 14.5, -0.5), anim=("look", 0, 1))
    p.box("head", (-3.5, -6, -4), (7, 6, 6), fur, Eyes(2, 2, "ffd0f0", (1, 2), "c03a98", nose="8a4a6a"))
    ears(p, fur.front("e0a8c8", 1), 2.6, -5.5, -1, (4, 6, 1), 0.35)
    wings(p, M("5c4870").stripes("40324e", 0, 4), 2.6, 15.5, 0, (7, 1, 6), -0.25, ((6, 1, 5), M("5c4870").outer("e06ac0", 1)), 2)
    for s in (-1, 1):
        p.box("body", (s * 1.6 - 0.5, 4, -1), (1, 2, 1), M("40324e"))


@pal
def drillmole(p):
    fur, metal = M("5e4a42", "524038", "7a6458"), M("b0b8c0", "d0d8e0").stripes("808a94", 2, 2)
    quad(p, (10, 8, 12), fur, (3, 3, 3), M("e0a894"), (8, 6, 4), fur, Eyes(1, 4, "ffffff", (1, 1), "181014"), -2)
    p.part("drill", (0, 0.4, -4), (0, 0, 0), "head", ("spin", 0, 1))
    p.box("drill", (-2.5, -2.5, -3), (5, 5, 3), metal)
    p.box("drill", (-1.5, -1.5, -6), (3, 3, 3), metal)
    p.box("drill", (-0.5, -0.5, -8), (1, 1, 2), M("f0f4f8"))
    for s in (-1, 1):
        n = "paw_r" if s < 0 else "paw_l"
        p.part(n, (s * 5.4, 20.5, -5), (0, -s * 0.3, 0), None, ("leg", 0 if s < 0 else PI, 0.6))
        p.box(n, (-1.5, -1, -3), (3, 4, 4), M("e0a894"))
        p.box(n, (-1.5, 2, -5), (3, 1, 2), M("f4ece0"))
    tail(p, M("e0a894"), 18, 5.6, (1, 1, 4), 0.2)


@pal
def dripstalker(p):
    rock, tip = M("9c7a66", "b08c76", "7a5c4c").stripes("866654", 1, 3), "d8b49a"
    p.part("body", (0, 17, 1))
    p.box("body", (-5, -4, -3), (10, 7, 10), rock)
    p.part("head", (0, 17.5, -2), anim=("look", 0, 0.8))
    p.box("head", (-4, -3, -5), (8, 5, 5), rock, Eyes(1, 2, "ffd070", (2, 1), "ff9a30"))
    p.box("head", (-2.5, 2, -4.6), (1, 2, 1), M("f0e0cc"))
    p.box("head", (1.5, 2, -4.6), (1, 2, 1), M("f0e0cc"))
    for x, h, z, w in ((0, 9, 1, 3), (-3, 5, 3, 2), (3, 6, 4, 2), (2.5, 4, -1, 2), (-2.5, 6, -1, 2)):
        p.box("body", (x - w / 2, -4 - h, z - w / 2), (w, h, w), rock.high(tip, 2))
    for n, z in enumerate((-1.5, 0.8, 3, 5.5)):
        for tag, s in (("r", -1), ("l", 1)):
            a = f"leg{n}{tag}"
            p.part(a, (s * 4.6, 17.5, z), (0, s * (n - 1.5) * -0.35, -s * 0.45), None, ("scuttle", n * 2.1 + (0 if s < 0 else PI), 1))
            p.box(a, (-5 if s < 0 else 0, -1, -1), (5, 2, 2), rock)
            p.part(a + "2", (s * 4.6, 0, 0), (0, 0, s * 1.5), a)
            p.box(a + "2", (-8 if s < 0 else 0, -0.5, -0.5), (8, 1, 1), M(tip))


@pal
def echokit(p):
    fur, glow = M("12303c", "0e2630", "1e4a56").spots("2ad8d0", 0.1), "2ad8d0"
    top = quad(p, (5, 5, 10), fur, (2, 5, 2), M("0e2630").low(glow, 1), (7, 6, 5), fur, Eyes(2, 3, "e0fffa", (1, 2), "2ad8d0"), 2)
    ears(p, M("1e4a56").front(glow, 1), 2.6, -3.4, -2.2, (3, 4, 1), 0.2)
    tail(p, fur, top + 1, 4.6, (2, 2, 6), 0.8, None, (((2, 2, 5), 0.5, fur), ((3, 3, 3), 0, M(glow, "a0fff4"))))
    p.box("body", (-1.5, -0.5, -5.4), (3, 3, 1), M(glow, "a0fff4"))


@pal
def wardling(p):
    skin, glow = M("0f3a44", "0c2e38", "1c5560").spots("28c8c0", 0.09), M("c8c4a0")
    biped(p, (9, 9, 6), skin, (3, 5, 4), M("0c2e38"), (4, 11, 4), skin, (9, 7, 7), skin, None, 0)
    for x in (-3, -1, 1, 3):
        p.box("body", (x - 0.5, -2, -3.6), (1, 5, 1), glow)
    p.box("body", (-1, -0.5, -3.4), (2, 2, 1), M("40f0e0"))
    p.box("head", (-3, -2, -3.7), (6, 1, 1), M("081c22"))
    for s in (-1, 1):
        n = "horn_r" if s < 0 else "horn_l"
        p.part(n, (s * 4.2, -5, 0), (0, 0, s * 0.35), "head", ("twitch", s, 1))
        p.box(n, (-4 if s < 0 else 0, -5, -0.5), (4, 7, 1), M("1c5560").outer("40f0e0", 1))


# ---- nether ----
@pal
def magmaw(p):
    crust, lava = M("3a2624", "4a302c").spots("ff7a1e", 0.16), M("ff7a1e", "ffb030", "ffd860")
    top = quad(p, (9, 8, 12), crust, (3, 5, 3), M("2c1c1c").low("ff7a1e", 1), (9, 5, 8), crust, Eyes(1, 5, "fff0a0", (1, 2), "ff5010"), 1)
    p.box("head", (-4, 1.4, -7.4), (8, 1, 7), lava)
    p.part("jaw", (0, 2.4, 0), (0.18, 0, 0), "head", ("nod", 0, 0.6))
    p.box("jaw", (-4.5, 0, -8), (9, 2, 8), crust)
    for z, h in ((-4, 3), (0, 4), (4, 3)):
        p.box("body", (-1, -4 - h, z - 1), (2, h, 2), lava)
    horns(p, M("2c1c1c"), 3.6, -3.2, -2, (2, 4, 2), 0.5, 0.2)
    tail(p, crust, top + 3, 5.6, (3, 3, 5), 0.3, None, (((2, 2, 4), 0.3, lava),))


@pal
def ashwing(p):
    p.hover = 5
    ash, ember = M("5a5250", "6a6260", "3a3432").spots("ff8a3a", 0.08), M("ff6a20", "ffa040")
    p.part("body", (0, 16, 0), (-0.15, 0, 0))
    p.box("body", (-2.5, -2.5, -5), (5, 5, 10), ash)
    p.part("head", (0, 14.5, -4.6), anim=("look", 0, 1))
    p.box("head", (-2.5, -3, -5), (5, 4, 5), ash, Eyes(1, 1, "ffe08a", (1, 2), "ff4a10"))
    p.box("head", (-1, -1.5, -9), (2, 2, 4), M("2c2624").low("ff6a20", 1))
    p.part("crest", (0, -2.6, -1), (0.35, 0, 0), "head")
    p.box("crest", (-0.5, -1, 0), (1, 2, 7), ember)
    wings(p, M("4a4240").back("ff6a20", 2), 2.2, 15, -0.5, (9, 1, 7), -0.2, ((7, 1, 5), M("3a3432").back("ffa040", 1)), 1.2)
    tail(p, ash, 16.4, 4.6, (2, 1, 6), 0.1, None, (((4, 1, 3), 0, ember),))


@pal
def basalting(p):
    rock = M("4c4a52", "68666e").stripes("3a383f", 0, 3).spots("8a8890", 0.05)
    biped(p, (12, 11, 9), rock, (4, 5, 5), rock, (5, 13, 5), rock, (7, 5, 7), rock, Eyes(1, 2, "ffd060", (2, 2), "ff7a1e"), -1)
    for x, h, z in ((-4, 6, 2), (0, 8, 3), (4, 5, 2), (2, 4, -1)):
        p.box("body", (x - 1.5, -5 - h, z - 1.5), (3, h, 3), rock)
    p.box("body", (-2, -1, -4.8), (4, 4, 1), M("ff7a1e", "ffb030").spots("ffe070", 0.3))


@pal
def cinderpuff(p):
    p.hover = 5
    core, rod = M("ffb52e", "ffd85a", "e06a14").spots("fff2b0", 0.14, 2), M("e8901e", "ffd85a").high("fff2b0", 1)
    p.part("body", (0, 14, 0), anim=("pulse", 0, 0.7))
    p.box("body", (-4, -4, -4), (8, 8, 8), core, Eyes(2, 2, "fff8d8", (2, 2), "5a2008", mouth="a04810"))
    p.box("body", (-2, -6.5, -2), (4, 3, 4), M("ff7a1e").high("ffd85a", 1, 1))
    p.part("ring", (0, 15, 0), (0.12, 0, 0), None, ("spin_y", 0, 1))
    for n in range(4):
        a = n * PI / 2 + 0.4
        p.box("ring", (math.cos(a) * 7 - 1, -3, math.sin(a) * 7 - 1), (2, 6, 2), rod)
    p.part("smoke", (0, 18.5, 0), (0, 0.4, 0), None, ("sway", 0, 1))
    p.box("smoke", (-2.5, -0.5, -2.5), (5, 2, 5), M("5a4a48", "e06a14"))
    p.box("smoke", (-1.5, 1.5, -1.5), (3, 2, 3), M("463a3a"))


@pal
def crimsprout(p):
    cap, stem = M("a01c28", "c02c34", "5a1018").spots("ff9a3a", 0.12, 2), M("6a2a3a", "7c3446")
    biped(p, (7, 7, 6), stem.stripes("56202e", 0, 3), (3, 4, 3), M("56202e"), (3, 8, 3), stem.low("ff9a3a", 1), None, None, Eyes(2, 2, "ffd070", (1, 2), "3a0a10", mouth="ff9a3a"))
    p.part("head", (0, 13.5, 0), anim=("look", 0, 0.4))
    p.box("head", (-6, -4, -6), (12, 4, 12), cap)
    p.box("head", (-4.5, -6.6, -4.5), (9, 3, 9), cap)
    for n, (x, z, h) in enumerate(((-5, -5, 5), (5, -4, 6), (4, 5, 4), (-5, 4, 6))):
        p.part(f"vine{n}", (x, 0, z), (0, 0, 0), "head", ("dangle", n, 0.8))
        p.box(f"vine{n}", (-0.5, 0, -0.5), (1, h, 1), M("d83a3a").low("ff9a3a", 1))


@pal
def warpfawn(p):
    fur, cap, glow = M("1f6a6c", "167a76", "4ab0a4").spots("e88a5a", 0.09), M("14a094", "22c4b4"), M("ff9a5a", "ffd0a0")
    top = quad(p, (7, 7, 12), fur, (2, 9, 2), M("3a2a40"), (5, 5, 6), fur, Eyes(1, 1, "ffffff", (1, 2), "2a1430", nose="3a2a40"), 5, (3, 3, 2), M("4ab0a4"))
    p.part("neck", (0, top + 2, -4.6), (0.4, 0, 0))
    p.box("neck", (-2, -6, -2), (4, 8, 4), fur)
    for s in (-1, 1):
        n = "antler_r" if s < 0 else "antler_l"
        p.part(n, (s * 1.8, -3.2, -2), (-0.25, 0, s * 0.45), "head")
        p.box(n, (-0.5, -7, -0.5), (1, 7, 1), M("3a2a40"))
        p.box(n, (-2, -8, -2), (4, 2, 4), cap)
        p.box(n, (s * 1.8 - 1, -4, -1), (2, 1, 2), glow)
    ears(p, fur, 2.6, -2.2, -1.2, (2, 3, 1), 1.0)
    p.box("body", (-2, -4.4, 0), (4, 1, 4), cap)
    tail(p, cap, top + 1, 5.6, (3, 1, 4), 0.6)


@pal
def soulisk(p):
    skin, glow = M("4a3a34", "5a4840", "8a7666").stripes("5ce0f0", 2, 6), M("5ce0f0", "b8f8ff")
    snake(p, [skin, skin, skin, skin, glow], [6, 5, 5, 4, 2], [7, 7, 6, 6, 5], (7, 5, 7), M("5a4840", "4a3a34"), Eyes(1, 3, "e0fcff", (1, 2), "20b0d0"), 0.4)
    p.box("head", (-2, 0.6, -8.4), (4, 1, 2), M("e8dcc8"))
    for n, x in enumerate((-2, 0, 2)):
        p.part(f"flame{n}", (x, -2.2, -2), (-0.7, x * 0.12, 0), "head", ("twitch", n, 1))
        p.box(f"flame{n}", (-0.5, -5 - (n == 1), -0.5), (1, 5 + (n == 1), 1), glow.high("ffffff", 1))
    for n in (0, 1, 2):
        p.box(f"seg{n}", (-1, -4.6, 1), (2, 2, 2), glow)


# ---- the end ----
@pal
def voidray(p):
    p.hover = 5
    skin = M("241a3a", "1c1430", "b88cff").spots("d8b8ff", 0.05)
    p.part("body", (0, 16, 0))
    p.box("body", (-4, -1.5, -7), (8, 3, 13), skin, Eyes(1, 4, "f4e0ff", (1, 1), "e060ff"))
    wings(p, skin.back("7a4ad0", 2), 3.8, 16, 0, (9, 2, 10), -0.08, ((7, 1, 6), skin.outer("b88cff", 2)), 0.7)
    tail(p, skin, 16, 5.6, (2, 1, 8), 0, None, (((1, 1, 6), 0, M("7a4ad0")), ((3, 1, 3), 0, M("e0a8ff"))))
    p.box("body", (-0.5, -2.6, -4), (1, 2, 8), M("7a4ad0", "e0a8ff"))


@pal
def enderpup(p):
    fur, glow = M("1c1826", "262032", "2e283c").spots("8a4ad8", 0.06), M("d070ff", "f0c0ff")
    top = quad(p, (6, 6, 10), fur, (2, 7, 2), M("14101c"), (7, 6, 6), fur, Eyes(2, 3, "ffe0ff", (1, 2), "d050ff"), 2, (3, 2, 2), M("2e283c"))
    ears(p, fur.high("d070ff", 1), 2.4, -3.5, -2.5, (2, 5, 1), 0.12, -0.15)
    tail(p, fur, top + 1.5, 4.6, (2, 2, 6), 0.7, None, (((3, 3, 3), 0, glow),))
    for x, y, z in ((-5, -5, -1), (5, -3, 3), (0, -8, 4)):
        p.box("body", (x - 0.5, y, z), (1, 1, 1), glow)


@pal
def chorusprite(p):
    stalk, flower = M("8a5a90", "a070a6").stripes("744a7a", 1, 3), M("e8d0f4", "ffffff").outer("c090d8", 1)
    biped(p, (6, 8, 6), stalk, (2, 4, 2), M("744a7a"), (2, 7, 2), stalk, (7, 6, 7), M("c8a0d4", "d8b8e0"), Eyes(2, 2, "ffffff", (1, 2), "5a2a70", mouth="8a5a90"), 0)
    for s in (-1, 1):
        n = "branch_r" if s < 0 else "branch_l"
        p.part(n, (s * 2, -5.6, 0), (0, 0, s * 0.45), "head", ("twitch", s, 0.8))
        p.box(n, (-1, -5, -1), (2, 5, 2), stalk)
        p.box(n, (-2, -8, -2), (4, 3, 4), flower)
    p.box("head", (-2, -8, -2), (4, 2, 4), flower)
    p.box("head", (-1, -9, -1), (2, 1, 2), M("f0b8ff"))


@pal
def starwisp(p):
    p.hover = 5
    star, light = M("ffe88a", "fff6c8", "e8b84a"), M("fffbe8")
    p.part("body", (0, 15, 0), anim=("pulse", 0, 1))
    p.box("body", (-3.5, -3.5, -3.5), (7, 7, 7), star, Eyes(2, 1, "ffffff", (2, 2), "4a3a8c", mouth="c8903a"))
    for n, (x, y, r) in enumerate(((0, -3.2, 0), (3.2, -0.6, 1.25), (2.2, 3, 2.5), (-2.2, 3, -2.5), (-3.2, -0.6, -1.25))):
        p.part(f"ray{n}", (x, y, 0), (0, 0, r), "body", ("twitch", n, 0.5))
        p.box(f"ray{n}", (-1.5, -4, -1.5), (3, 4, 3), star)
        p.box(f"ray{n}", (-0.5, -6, -0.5), (1, 2, 1), light)
    for n, c in enumerate(("a88cff", "7ce0ff", "ff9ae0")):
        p.part(f"trail{n}", ((n - 1) * 2, 16, 3), (-0.35, (n - 1) * 0.25, 0), None, ("sway", n, 1.3))
        p.box(f"trail{n}", (-0.5, -0.5, 0), (1, 1, 9), M(c).back("ffffff", 2))


@pal
def shulkite(p):
    shell, skin = M("9a6a9c", "b080b2", "744a78").stripes("845686", 1, 4), M("f0e2a8", "fff2c0")
    top = quad(p, (8, 5, 10), skin, (3, 4, 3), M("d8c888"), (6, 6, 5), skin, Eyes(2, 2, "ffffff", (1, 2), "5a2a70"), 0, forward=1.5)
    p.box("body", (-7, -4, -5), (14, 4, 13), shell)
    p.box("body", (-6, -8, -4), (12, 4, 11), shell)
    p.box("body", (-4, -10, -2), (8, 2, 7), shell)
    for x, z in ((-7, -5), (5, -5), (-7, 6), (5, 6)):
        p.box("body", (x - 0.2 if x < 0 else x + 0.2, -5, z), (2, 6, 2), M("744a78"))
    p.box("head", (-3.5, -5, -4.4), (7, 2, 5), shell)
    tail(p, skin, top + 3, 4.6, (2, 2, 5), 0.1, None, (((3, 3, 2), 0, shell),))
