"""Models of Clockwork Caves and Serpent Mangroves, see realm_models.py."""
import math

from pal_kit import Eyes, Mat
from pal_models import PI, pal
from realm_models import sides

M = Mat
BRASS, IRON, WHITE = ("d8a848", "fcdc84", "8c6424"), ("50545c", "787c88", "303238"), M("f8f4e4", "ffffff", "d0c8b0")


def gear(p, name, parent, at, radius, mat, teeth=8, thick=1, turn=(0, 0, 0), speed=.8, phase=0, axis="spin"):
    """A toothed wheel that stands upright and shows its flat side to the front."""
    p.part(name + "_at", at, turn, parent)
    p.part(name, (0, 0, 0), (0, 0, 0), name + "_at", (axis, phase, speed))
    long1 = max(1, round(2 * radius * math.tan(PI / teeth)))
    for n in range(teeth):
        p.part(f"{name}{n}", (0, 0, 0), (0, 0, n * 2 * PI / teeth), name)
        p.box(f"{name}{n}", (-long1 / 2 - .5, -radius, -thick / 2), (long1 + 1, 2, thick), mat)
        p.box(f"{name}{n}", (-1, -radius - 2, -thick / 2), (2, 2, thick), mat)
        if n % 2 == 0:
            p.box(f"{name}{n}", (-.5, -radius + 2, -thick / 2), (1, max(1, round(radius - 2)), thick), mat)
    p.box(name, (-1.5, -1.5, -thick / 2 - .5), (3, 3, thick + 1), mat)


# ---- Clockwork Caves ----
@pal
def tickmite(p):
    brass, iron, red = M(*BRASS), M(*IRON), M("d84838", "ff8868").glow()
    p.part("body", (0, 18, 1), (.5, 0, 0), None, ("nod", 0, .6))
    p.box("body", (-4.5, -4.5, -2), (9, 9, 4), brass)
    p.box("body", (-5.5, -2.5, -1.5), (11, 5, 3), brass)
    p.box("body", (-2.5, -5.5, -1.5), (5, 11, 3), brass)
    # The dial is its back
    p.box("body", (-3.5, -3.5, -2.6), (7, 7, 1), WHITE)
    for n in range(4):
        x, y = ((0, -3), (3, 0), (0, 3), (-3, 0))[n]
        p.box("body", (x - .5, y - .5, -2.8), (1, 1, 1), M("30303c"))
    p.part("minute", (0, 0, -2.9), (0, 0, 0), "body", ("spin", 0, 3))
    p.box("minute", (-.5, -3, -.4), (1, 3, 1), M("20202c"))
    p.part("hour", (0, 0, -3), (0, 0, 1.4), "body", ("spin", 1, .5))
    p.box("hour", (-.5, -2, -.3), (1, 2, 1), red)
    p.part("crown", (0, -5.4, 0), (0, 0, 0), "body", ("spin_y", 0, 2))
    p.box("crown", (-1.5, -2.6, -1.5), (3, 2, 3), iron)
    p.box("crown", (-.5, -1, -.5), (1, 1, 1), brass)
    p.part("ring", (0, -8.6, 0), (0, 0, 0), "body", ("twitch", 0, 1))
    for b in ((-2, -1.6, 4, 1), (-2, 1.4, 4, 1), (-2, -.6, 1, 2), (1, -.6, 1, 2)):
        p.box("ring", (b[0], b[1], -.5), (b[2], b[3], 1), brass)
    p.part("head", (0, 19, -3), (.1, 0, 0), None, ("look", 0, 1.3))
    p.box("head", (-2.5, -1.5, -3), (5, 4, 4), iron, Eyes(1, 1, "ff6040", (1, 2), "ffe0a0"))
    for s, side in sides():
        p.part("jaw_" + side, (s * 1.4, 1.6, -2.6), (0, s * .3, 0), "head", ("twitch", s, 2))
        p.box("jaw_" + side, (-.5, -.5, -3), (1, 1, 3), brass)
        p.part("feeler_" + side, (s * 1.4, -1.4, -2), (.5, s * -.5, 0), "head", ("twitch", s, 2.4))
        p.box("feeler_" + side, (-.5, -5, -.5), (1, 5, 1), iron)
        p.box("feeler_" + side, (-1, -6.6, -1), (2, 2, 2), red)
        for n in range(3):
            p.part(f"leg{n}_{side}", (s * 3.6, 19.4, -1.6 + n * 2.4), (0, s * (.5 - n * .5), s * -.35), None, ("scuttle", n * 2.1 + (0 if s < 0 else PI), 1.5))
            p.box(f"leg{n}_{side}", (0 if s > 0 else -4, -.5, -.5), (4, 1, 1), iron)
            p.part(f"foot{n}_{side}", (s * 4, 0, 0), (0, 0, s * .3), f"leg{n}_{side}")
            p.box(f"foot{n}_{side}", (-.5, -.5, -.5), (1, 6, 1), brass)


@pal
def cuckoonight(p):
    wood, dark, brass = M("7c4c30", "a87048", "50301c").stripes("643c24", 0, 3), M("44291c", "644030"), M(*BRASS)
    steel, eye = M("8c94a8", "c0c8d8", "5c6478"), M("ffd060", "fff4c0").glow()
    p.part("body", (0, 14, 0), (.03, 0, 0), None, ("nod", 0, .4))
    # A cuckoo clock where other knights have a heart
    p.box("body", (-5, -9, -3), (10, 11, 6), wood)
    for s, side in sides():
        p.part("roof_" + side, (0, -13.4, 0), (0, 0, s * .62), "body")
        p.box("roof_" + side, (0 if s > 0 else -8, -1, -4), (8, 2, 8), dark)
        p.box("roof_" + side, (1 if s > 0 else -7, -1.6, -4.2), (6, 1, 1), M("c84c40", "f07c68"))
    p.box("body", (-3.5, -12, -2.6), (7, 3, 5), wood)
    p.box("body", (-3, -4.6, -3.6), (6, 6, 1), WHITE)
    p.part("hand", (0, -1.6, -3.8), (0, 0, 0), "body", ("spin", 0, 1.2))
    p.box("hand", (-.5, -2.6, -.4), (1, 3, 1), M("20202c"))
    p.part("hand2", (0, -1.6, -3.9), (0, 0, 2), "body", ("spin", 0, .3))
    p.box("hand2", (-.5, -1.8, -.3), (1, 2, 1), M("a83c38"))
    p.box("body", (-1.5, -8.4, -3.4), (3, 3, 1), M("1c1010"))
    for s, side in sides():
        p.part("door_" + side, (s * 1.6, -8.4, -3.2), (0, s * -2.1, 0), "body", ("twitch", s, 1))
        p.box("door_" + side, (-1 if s > 0 else 0, 0, -.5), (1, 3, 1), M("c84c40", "f07c68"))
    p.part("bird", (0, -7, -3.4), (0, 0, 0), "body", ("pulse", 0, 1.4))
    p.box("bird", (-1, -1, -4), (2, 2, 4), M("60a8e0", "a0d8ff"))
    p.box("bird", (-.5, -.4, -5.6), (1, 1, 2), M("f0a030"))
    # The helmet sits on the roof
    p.part("head", (0, -14.6, 0), (0, 0, 0), "body", ("look", 0, .9))
    p.box("head", (-3, -6, -3), (6, 6, 6), steel)
    p.box("head", (-3.4, -3.8, -3.4), (7, 1, 4), M("1c1c28"))
    for s, side in sides():
        p.box("head", (s * 1.5 - .5, -3.8, -3.6), (1, 1, 1), eye)
    p.box("head", (-.5, -2.8, -3.6), (1, 3, 1), brass)
    p.box("head", (-.5, -6.8, -3), (1, 1, 6), brass)
    for n in range(4):
        p.part(f"plume{n}", (0, -6.4, .8 + n * .7), (-.5 - n * .35, 0, 0), "head", ("nod", n * .6, 1.4))
        p.box(f"plume{n}", (-.5, -6 + n * .5, -1), (1, 6, 2), M("60a8e0", "a0d8ff", "3c70a8"))
    for s, side in sides():
        p.part("arm_" + side, (s * 5.8, -7.4, 0), (-.9 if s < 0 else -.3, 0, -s * .22), "body", ("arm", PI if s < 0 else 0, .8))
        p.box("arm_" + side, (-2, -2, -2.5), (4, 4, 5), steel)
        p.box("arm_" + side, (-1.5, 2, -1.5), (3, 7, 3), dark)
        p.box("arm_" + side, (-2, 6.6, -2), (4, 3, 4), brass)
        p.part("leg_" + side, (s * 2.6, 16, 0), (0, 0, 0), None, ("leg", 0 if s < 0 else PI, .8))
        p.box("leg_" + side, (-1.5, 0, -1.5), (3, 6, 3), dark)
        p.box("leg_" + side, (-2, 5, -3), (4, 3, 5), steel)
        # Pine cones on chains, as it should be
        p.part("chain_" + side, (s * 2.6, 2, -2.4), (0, 0, 0), "body", ("dangle", s, 1.2))
        p.box("chain_" + side, (-.5, 0, -.5), (1, 3 + (s > 0) * 2, 1), brass)
        p.box("chain_" + side, (-1, 3 + (s > 0) * 2, -1), (2, 4, 2), M("5c3c24", "845c3c"))
    # A crossbow with clock hands for a bow
    p.part("bow", (0, 8.4, -1), (1.1, 0, 0), "arm_l")
    p.box("bow", (-1, -1, -9), (2, 2, 11), dark)
    for s, side in sides():
        p.part("limb_" + side, (0, 0, -7.6), (0, s * -.4, 0), "bow")
        p.box("limb_" + side, (0 if s > 0 else -6, -.5, -.5), (6, 1, 1), brass)


@pal
def rustcantor(p):
    rust, copper, dark = M("9c5030", "c87c4c", "643020").spots("6c8c70", .1, 2), M("d08050", "f4b080", "8c4c2c"), M("40281c", "604030")
    glow = M("ff9040", "ffe0a0").glow()
    # The body of a beetle that carries a church organ
    p.part("body", (0, 15, 1), (0, 0, 0), None, ("pulse", 0, .8))
    p.box("body", (-7, -4, -7), (14, 6, 14), rust)
    p.box("body", (-6, -5.6, -6), (12, 2, 12), rust)
    p.box("body", (-7.4, -.6, -7.4), (15, 1, 15), M(*BRASS))
    p.box("body", (-4, -2.6, 6.4), (8, 4, 1), glow)
    for n in range(4):
        p.box("body", (-4 + n * 2.2, -3, 6.8), (1, 5, 1), dark)
    heights = (7, 10, 13, 16, 13, 10, 7)
    for n, h in enumerate(heights):
        x = (n - 3) * 2.1
        p.part(f"pipe{n}", (x, -5, 1 + abs(n - 3) * .5), (-.04 * abs(n - 3), 0, (n - 3) * .05), "body", ("pulse", n * 1.1, .9))
        p.box(f"pipe{n}", (-1, -h, -1), (2, h, 2), M(*BRASS) if n % 2 == 0 else copper)
        p.box(f"pipe{n}", (-1.4, -h - .6, -1.4), (3, 1, 3), copper)
        p.box(f"pipe{n}", (-.5, -4, -1.3), (1, 2, 1), dark)
        if n % 3 == 0:
            p.part(f"steam{n}", (0, -h - 2, 0), (0, 0, 0), f"pipe{n}", ("pulse", n * 1.7, 5))
            p.box(f"steam{n}", (-1.5, -2.6, -1.5), (3, 3, 3), M("e8e4dc", "ffffff", "c0bcb4"))
            p.box(f"steam{n}", (-.5, -4.6, -.6), (2, 2, 2), M("f4f0e8", "ffffff"))
    # Keys like teeth
    p.part("head", (0, 14, -6.6), (.1, 0, 0), None, ("look", 0, .8))
    p.box("head", (-4.5, -4, -5), (9, 5, 6), copper)
    for s, side in sides():
        p.box("head", (s * 3 - 1, -3, -5.4), (2, 2, 1), glow)
    p.box("head", (-4, 0, -6), (8, 1, 3), M("fcf8ec", "ffffff").stripes("282430", 0, 2))
    p.part("jaw", (0, 1.4, -1.6), (.3, 0, 0), "head", ("nod", 0, 2.4))
    p.box("jaw", (-4, 0, -4.4), (8, 2, 5), rust)
    p.box("jaw", (-3.5, -.6, -4.6), (7, 1, 2), M("fcf8ec", "ffffff").stripes("282430", 0, 2))
    for s, side in sides():
        p.part("horn_" + side, (s * 3, -4, -2), (.5, s * -.4, 0), "head", ("twitch", s, 1.2))
        p.box("horn_" + side, (-.5, -6, -.5), (1, 6, 1), M(*BRASS))
        p.box("horn_" + side, (-1.5, -8, -1.5), (3, 2, 3), copper)
        for n in range(3):
            p.part(f"leg{n}_{side}", (s * 6.4, 15.6, -4 + n * 5), (0, s * (.45 - n * .45), s * -.5), None, ("scuttle", n * 2.1 + (0 if s < 0 else PI), .9))
            p.box(f"leg{n}_{side}", (0 if s > 0 else -6, -1, -1), (6, 2, 2), dark)
            p.part(f"foot{n}_{side}", (s * 5.6, 0, 0), (0, 0, s * .42), f"leg{n}_{side}")
            p.box(f"foot{n}_{side}", (-1, -1, -1), (2, 8, 2), copper)
            p.box(f"foot{n}_{side}", (-.5, 7, -.5), (1, 5, 1), M(*BRASS))


@pal
def pendulion(p):
    stone, brass, wood = M("b08c54", "d8b87c", "7c5c34").spots("94703c", .08, 2), M(*BRASS), M("5c3824", "805238")
    eye = M("70e8d0", "e0fff8").glow()
    p.part("body", (0, 12, 0), (0, 0, 0), None, ("nod", 0, .4))
    p.box("body", (-4.5, -4.5, -8), (9, 9, 9), stone)
    p.box("body", (-3.5, -3.6, 0), (7, 7, 9), stone)
    p.box("body", (-1, -5.4, -7), (2, 1, 15), brass)
    for s, side in sides():
        gear(p, "cog_" + side, "body", (s * 4.6, 0, -3), 2.6, M(*IRON), 6, 1, (0, PI / 2, 0), 1.4 * s)
        gear(p, "wheel_" + side, "body", (s * 3.8, -.4, 4), 2, brass, 6, 1, (0, PI / 2, 0), -2 * s)
        for n, z in enumerate((-5.6, 6.4)):
            f = (0 if s < 0 else PI) + n * PI
            p.part(f"leg{n}_{side}", (s * 3.4, 14, z), (0, 0, 0), None, ("leg", f, 1))
            p.box(f"leg{n}_{side}", (-2, -2, -2), (4, 6, 4), stone)
            p.box(f"leg{n}_{side}", (-1.5, 4, -1.5), (3, 4, 3), brass)
            p.box(f"leg{n}_{side}", (-2, 7.6, -3.4), (4, 3, 5), stone)
            for c in range(3):
                p.box(f"leg{n}_{side}", (-1.8 + c * 1.3, 9, -4), (1, 1, 1), M("f4ecd8"))
    p.part("head", (0, -4, -8), (.05, 0, 0), "body", ("look", 0, .9))
    # The mane is a clock face with its numbers
    for n in range(12):
        a = n * PI / 6
        p.part(f"mane{n}", (0, -.6, .4), (0, 0, a), "head", ("nod", n, .5))
        p.box(f"mane{n}", (-2, -9, -1), (4, 6, 2), wood if n % 3 else brass)
        p.box(f"mane{n}", (-.5, -8.4, -1.6), (1, 2 if n % 3 else 3, 1), WHITE if n % 3 else M("c84c40", "f07c68"))
    p.box("head", (-4, -4.6, -4), (8, 8, 5), stone)
    p.box("head", (-2.5, -.6, -6.6), (5, 4, 3), M("d8bc88", "f4e0b4"))
    p.box("head", (-1, -1, -7), (2, 2, 1), M("4c3020"))
    p.part("jaw", (0, 3, -3.4), (.2, 0, 0), "head", ("nod", 0, 1.6))
    p.box("jaw", (-2, 0, -2.6), (4, 1, 3), stone)
    for s, side in sides():
        p.box("head", (s * 2.6 - 1, -2.6, -4.4), (2, 1, 1), eye)
        p.box("head", (s * 1.6 - .5, 3, -6.2), (1, 2, 1), M("ffffff"))
        p.part("ear_" + side, (s * 3.4, -4.4, -1.4), (0, 0, s * .4), "head", ("twitch", s, 1))
        p.box("ear_" + side, (-1, -2, -1), (2, 2, 2), stone)
    # The pendulum
    p.part("tail0", (0, -2, 8.6), (.9, 0, 0), "body", ("sway", 0, 1))
    p.box("tail0", (-.5, -.5, 0), (1, 1, 8), brass)
    p.part("tail1", (0, 0, 7.8), (-1.8, 0, 0), "tail0", ("sway", 0, 3.4))
    p.box("tail1", (-.5, -.5, 0), (1, 1, 9), brass)
    p.box("tail1", (-3, -1, 8), (6, 2, 6), brass)
    p.box("tail1", (-4, -1, 9), (8, 2, 4), brass)
    p.box("tail1", (-1.5, -1.6, 9.5), (3, 3, 3), eye)


@pal
def chronomancer(p):
    robe, trim, skin = M("3c3464", "5c5490", "241e40").spots("d8a848", .03), M(*BRASS), M("d8c0a4", "f4e0c8", "a88c70")
    glow, beard = M("80f0e0", "f0ffff").glow(), M("ece8f4", "ffffff", "b8b4c8")
    p.hover = 2
    p.part("body", (0, 11, 0), (.12, 0, 0), None, ("nod", 0, .4))
    p.box("body", (-4, -8, -2.5), (8, 9, 5), robe)
    p.box("body", (-4.4, -.4, -3), (9, 2, 6), trim)
    p.part("skirt", (0, 1.4, 0), (-.1, 0, 0), "body", ("sway", 0, .4))
    for n, (w, d) in enumerate(((9, 6), (11, 8), (13, 10))):
        p.box("skirt", (-w / 2, n * 3.4, -d / 2), (w, 4, d), robe)
    p.box("skirt", (-7, 9.6, -5.5), (14, 1, 11), trim)
    p.box("skirt", (-1.5, 0, -5.4), (3, 10, 1), M("54488c", "7c70bc"))
    # Its face is one more dial
    p.part("head", (0, -8, -.4), (-.05, 0, 0), "body", ("look", 0, .8))
    p.box("head", (-3.5, -7, -3), (7, 7, 6), skin)
    p.box("head", (-4.5, -6, -3.6), (9, 5, 1), trim)
    p.box("head", (-2.5, -8, -3.6), (5, 9, 1), trim)
    p.box("head", (-3.5, -7, -3.8), (7, 7, 1), WHITE)
    for s, side in sides():
        p.box("head", (s * 2 - 1, -4.8, -4.2), (2, 2, 1), M("20202c"))
        p.box("head", (s * 2 - .5, -4.5, -4.4), (1, 1, 1), glow)
        p.part("brow_" + side, (s * .6, -5, -4.4), (0, 0, s * -.3), "head", ("twitch", s, .6))
        p.box("brow_" + side, (0 if s > 0 else -3, -1, -.4), (3, 1, 1), beard)
    p.part("nose", (0, -3.4, -4.4), (0, 0, 0), "head", ("spin", 0, .6))
    p.box("nose", (-.5, -2.6, -.5), (1, 3, 1), M("a83c38"))
    for n in range(4):
        w = (7, 6, 4, 2)[n]
        p.part(f"beard{n}", (0, -.6, -3.4) if n == 0 else (0, 3.4, 0), (-.16 if n == 0 else .08, 0, 0), "head" if n == 0 else f"beard{n - 1}", ("wave", n * .7, .5))
        p.box(f"beard{n}", (-w / 2, 0, -1), (w, 4, 2), beard)
    # An hourglass instead of a hat
    p.box("head", (-3, -8.6, -3), (6, 1, 6), trim)
    p.box("head", (-2, -11.4, -2), (4, 3, 4), M("a0d8e8", "e0f8ff").low("f0c860", 1))
    p.box("head", (-1, -12.4, -1), (2, 1, 2), trim)
    p.box("head", (-2, -15.4, -2), (4, 3, 4), M("a0d8e8", "e0f8ff").low("f0c860", 2))
    p.box("head", (-3, -16.4, -3), (6, 1, 6), trim)
    for s, side in sides():
        for z in (-2.4, 1.4):
            p.box("head", (s * 2.4 - .5, -15.6, z), (1, 7, 1), trim)
        p.part("arm_" + side, (s * 4.8, -7, 0), (-1.1 if s < 0 else -.7, 0, -s * .5), "body", ("arm", PI if s < 0 else 0, .7))
        p.box("arm_" + side, (-2, -1, -2), (4, 7, 4), robe)
        p.box("arm_" + side, (-2.5, 5, -2.5), (5, 3, 5), robe)
        p.box("arm_" + side, (-2.7, 7.6, -2.7), (5, 1, 5), trim)
        p.box("arm_" + side, (-1, 8, -1), (2, 3, 2), skin)
    # A staff that ends in a clock hand
    p.part("staff", (0, 9.6, -.4), (1.1, 0, 0), "arm_l")
    p.box("staff", (-.5, -13, -.5), (1, 25, 1), M("5c3824", "805238"))
    p.box("staff", (-1.5, -16, -.5), (3, 3, 1), trim)
    p.box("staff", (-.5, -20, -.5), (1, 4, 1), glow)
    # Whole hours turn around behind it, backwards
    p.part("halo", (0, -9, 5), (.1, 0, 0), "body", ("spin", 0, -.35))
    for n in range(12):
        p.part(f"hour{n}", (0, 0, 0), (0, 0, n * PI / 6), "halo")
        p.box(f"hour{n}", (-3, -14, -.5), (6, 1, 1), trim)
        p.box(f"hour{n}", (-.5, -13, -.5), (1, 3 if n % 3 == 0 else 2, 1), glow if n % 3 == 0 else trim)
    p.part("long", (0, -9, 4.6), (0, 0, 0), "body", ("spin", 0, -1.6))
    p.box("long", (-.5, -11, -.5), (1, 11, 1), glow)
    p.part("short", (0, -9, 4.4), (0, 0, 2), "body", ("spin", 0, -.5))
    p.box("short", (-1, -7, -.5), (2, 7, 1), trim)
    gear(p, "gear0", "body", (-11, 4, 2), 2.4, trim, 6, 1, (.2, .4, 0), 1.2)
    gear(p, "gear1", "body", (11, -1, 3), 3, M(*IRON), 8, 1, (.1, -.4, 0), -1)


# ---- Serpent Mangroves ----
def snake(p, name, parent, at, rot, pieces, width, scale, belly, eye, bend=.3, phase=0., step=3):
    """A thin snake that stands up from where it grows. The head looks to the front."""
    for n in range(pieces):
        w = max(1, width - n // 3)
        p.part(f"{name}{n}", at if n == 0 else (0, -step + .3, 0), rot if n == 0 else (.1 if n % 2 else -.05, 0, bend if n % 2 else -bend), parent if n == 0 else f"{name}{n - 1}", ("wave", phase + n * .9, 1.1))
        p.box(f"{name}{n}", (-w / 2, -step, -w / 2), (w, step, w), scale)
    p.part(name + "head", (0, -step + .4, 0), (.5, 0, 0), f"{name}{pieces - 1}", ("look", phase, 1.4))
    p.box(name + "head", (-width / 2 - .5, -1.5, -3), (width + 1, 2, 4), scale)
    p.box(name + "head", (-width / 2, .3, -2.6), (width, 1, 3), belly)
    for s in (-1, 1):
        p.box(name + "head", (s * (width / 2 + .2) - .5, -1.4, -2.4), (1, 1, 1), eye)
    p.box(name + "head", (-.5, .2, -4.6), (1, 1, 2), M("e84858"))


@pal
def gorgonette(p):
    wood, bark, green = M("a47c58", "c8a47c", "745438").spots("8c6844", .1, 1), M("5c4430", "7c6048", "3c2c20"), M("4c8c54", "7cc078", "2c5c3c").spots("c8d860", .1)
    belly, eye = M("d8dc98", "f4f4c8"), M("f8d840", "ffffff").glow()
    p.part("body", (0, 15, 0), (0, 0, 0), None, ("nod", 0, .5))
    p.box("body", (-3, -6, -2), (6, 6, 4), green)
    p.box("body", (-3.4, -.6, -2.4), (7, 2, 5), bark)
    # A skirt of roots
    for n in range(8):
        a = n * PI / 4
        p.part(f"skirt{n}", (2.4 * math.sin(a), .8, 2 * math.cos(a)), (.35 * math.cos(a), 0, -.35 * math.sin(a)), "body", ("nod", n, .5))
        p.box(f"skirt{n}", (-1.5, 0, -1), (3, 6 - n % 2, 2), bark if n % 2 else M("6c8c4c", "94b46c", "486434"))
    p.part("head", (0, -6, 0), (.04, 0, 0), "body", ("look", 0, 1))
    p.box("head", (-3.5, -7, -3.5), (7, 7, 7), wood)
    for s, side in sides():
        p.box("head", (s * 1.8 - 1, -4, -3.8), (2, 2, 1), M("ffffff"))
        p.box("head", (s * 1.8 - .5, -4, -4), (1, 2, 1), M("70c840", "c8ff80").glow())
        p.box("head", (s * 1.8 - 1, -4.8, -4), (2, 1, 1), bark)
        p.part("arm_" + side, (s * 3, -5.4, 0), (-.5 if s < 0 else -.2, 0, -s * .3), "body", ("arm", PI if s < 0 else 0, 1))
        p.box("arm_" + side, (-1, 0, -1), (2, 6, 2), wood)
        p.box("arm_" + side, (-.5, 6, -.5), (1, 2, 1), bark)
        p.part("leg_" + side, (s * 1.5, 16.4, 0), (0, 0, 0), None, ("leg", 0 if s < 0 else PI, 1))
        p.box("leg_" + side, (-1, 0, -1), (2, 7, 2), wood)
        p.box("leg_" + side, (-1.5, 6.6, -2.4), (3, 1, 4), bark)
    p.box("head", (-1, -1.4, -3.7), (2, 1, 1), M("7c3c34"))
    p.box("head", (-4, -7.6, -3), (8, 3, 7), green)
    ways = ((-2.4, -7, -2, .3, .7), (2.4, -7, -2, .3, -.7), (0, -7.4, 0, -.1, .1), (-3.6, -5, 1, -.2, 1.3), (3.6, -5, 1, -.2, -1.3), (-2, -7, 2.4, -.6, .5), (2, -7, 2.4, -.6, -.5))
    for n, (x, y, z, rx, rz) in enumerate(ways):
        snake(p, f"hair{n}_", "head", (x, y, z), (rx, 0, -rz), 3, 2, green if n % 3 else M("3c7c7c", "68b0a8", "244c50"), belly, eye, .35, n * 1.3)


@pal
def fangtree(p):
    bark, wet, leaf = M("5c4c3c", "80705c", "3c3024").spots("48603c", .1, 2), M("443830", "645448", "2c241c"), M("3c7c4c", "68ac68", "245434").spots("2c6440", .2, 2)
    fang, gum, eye = M("f4f0dc", "ffffff", "c8c4a4"), M("8c3450", "c0587c", "5c1c34"), M("c8f040", "ffffc0").glow()
    # It walks on its roots, like mangroves do
    for n in range(8):
        a = n * PI / 4 + .2
        p.part(f"root{n}", (1.8 * math.sin(a), 13, 1.8 * math.cos(a)), (0, a, 0), None, ("scuttle", n * 2.4, .5))
        p.part(f"knee{n}", (0, 0, 0), (-.85, 0, 0), f"root{n}")
        p.box(f"knee{n}", (-1, -1, 0), (2, 2, 7), bark)
        p.part(f"shin{n}", (0, 0, 6.4), (-.52, 0, 0), f"knee{n}")
        p.box(f"shin{n}", (-.8, -.8, 0), (2, 2, 7), wet)
    p.part("body", (0, 14, 0), (.04, 0, 0), None, ("sway", 0, .4))
    p.box("body", (-3, -9, -3), (6, 10, 6), bark)
    p.box("body", (-3.6, -2, -3.6), (7, 3, 7), wet)
    for s, side in sides():
        p.part("knot_" + side, (s * 1.6, -5, -3), (0, 0, s * -.35), "body", ("pulse", s, .6))
        p.box("knot_" + side, (-1, -1, -.5), (2, 2, 1), eye)
        p.box("knot_" + side, (-1.5, -2, -.8), (3, 1, 1), wet)
    # The crown is a mouth
    p.part("lower", (0, -8.4, 0), (0, 0, 0), "body")
    p.box("lower", (-6, -2, -6), (12, 3, 12), leaf)
    p.box("lower", (-5, -2.6, -5), (10, 1, 10), gum)
    p.part("upper", (0, -10.4, 5), (-.42, 0, 0), "body", ("nod", 0, 1.8))
    p.box("upper", (-7, -5, -12), (14, 5, 13), leaf)
    p.box("upper", (-5.5, -8, -10), (11, 3, 10), leaf)
    p.box("upper", (-3, -10, -8), (7, 2, 6), leaf)
    p.box("upper", (-5, -.4, -10.6), (10, 1, 10), gum)
    for n in range(4):
        long1 = 5 if n in (0, 3) else 3
        p.box("upper", (-5.5 + n * 3.3, 0, -11.6), (1 + (n in (0, 3)), long1, 1 + (n in (0, 3))), fang)
        p.box("lower", (-4.6 + n * 2.8, -4.4, -5.6), (1, 3, 1), fang)
    for s, side in sides():
        for n in range(3):
            p.box("upper", (s * 6.2 - .5, 0, -8 + n * 3), (1, 2 + n % 2, 1), fang)
        p.part("drop_" + side, (s * 5, 5, -11), (.42, 0, 0), "upper", ("dangle", s, 1))
        p.box("drop_" + side, (-.5, 0, -.5), (1, 2, 1), eye)
        p.part("vine_" + side, (s * 5.6, -9, 3), (0, 0, -s * .3), "body", ("dangle", s, 1.2))
        p.box("vine_" + side, (-.5, 0, -.5), (1, 9, 1), M("4c8c4c", "7cbc68"))
        p.box("vine_" + side, (-1, 8, -1), (2, 3, 2), leaf)


@pal
def nagadancer(p):
    scale, belly, skin = M("2c8c94", "5cc4c0", "1c5864").spots("f0c860", .08), M("d8e8c0", "f8ffe4"), M("a88060", "d0a884", "7c5840")
    gold, silk = M(*BRASS), M("d85c84", "ff98b4", "983c5c")
    # She stands on a coil and dances
    for n, (y, r, h) in enumerate(((21.6, 7, 5), (17.8, 5, 4))):
        p.part(f"coil{n}", (0, y, 1), (.05, n * .3, 0), None, ("sway", n, .5))
        long1 = math.ceil(2 * r * math.tan(PI / 8)) + 1
        for m in range(8):
            p.part(f"coil{n}_{m}", (0, 0, 0), (0, m * PI / 4, 0), f"coil{n}")
            p.box(f"coil{n}_{m}", (-long1 / 2, -h / 2, r - h / 2), (long1, h, h - 1), scale)
    for n in range(4):
        w = 4 - n
        p.part(f"tail{n}", (6, 22, 6) if n == 0 else (0, 0, 4), (.05 if n else .12, 1.1 - n * .5, 0), None if n == 0 else f"tail{n - 1}", ("wave", n, 1.2))
        p.box(f"tail{n}", (-w / 2, -w / 2, 0), (w, w, 5), scale)
    p.box("tail3", (-1, -1, 4), (2, 2, 2), gold)
    p.part("hips", (0, 16, 0), (0, 0, .1), None, ("sway", 0, 1.4))
    p.box("hips", (-2.5, -5, -2), (5, 6, 4), scale)
    p.box("hips", (-1.5, -5, -2.4), (3, 6, 1), belly)
    p.box("hips", (-3, -5.6, -2.5), (6, 1, 5), gold)
    p.part("body", (0, -5.4, 0), (0, 0, -.14), "hips", ("sway", PI, 1.4))
    p.box("body", (-2.5, -6, -1.5), (5, 6, 3), skin)
    p.box("body", (-3, -6, -2), (6, 3, 4), silk)
    p.part("head", (0, -6, 0), (0, 0, .05), "body", ("look", 0, 1))
    p.box("head", (-2.5, -6, -2.5), (5, 6, 5), skin)
    for s, side in sides():
        p.box("head", (s * 1.4 - .5, -3.6, -2.8), (1, 1, 1), M("f8e060", "ffffff").glow())
        p.box("head", (s * 1.4 - .5, -4.4, -2.7), (1, 1, 1), M("1c4450"))
        # The hood of a cobra
        p.part("hood_" + side, (s * 2, -4, 1.4), (.1, s * -.25, s * .06), "head", ("nod", s, .6))
        p.box("hood_" + side, (0 if s > 0 else -4, -4, -.5), (4, 9, 1), scale)
        p.box("hood_" + side, (1 if s > 0 else -3, -1, -.8), (2, 3, 1), gold)
        p.part("arm_" + side, (s * 3, -5.4, 0), (-.6, 0, -s * (1.5 if s > 0 else 1)), "body", ("arm", PI if s < 0 else 0, 1.3))
        p.box("arm_" + side, (-1, 0, -1), (2, 6, 2), skin)
        p.box("arm_" + side, (-1.4, 3, -1.4), (3, 1, 3), gold)
        p.part("fore_" + side, (0, 5.6, 0), (-.9, 0, s * .3), "arm_" + side, ("nod", s, 1.5))
        p.box("fore_" + side, (-1, 0, -1), (2, 5, 2), skin)
        p.part("fan_" + side, (0, 5, 0), (.5, 0, 0), "fore_" + side, ("twitch", s, 1.4))
        for n in range(7):
            p.part(f"rib{n}_{side}", (0, 0, 0), (0, 0, (n - 3) * .34), "fan_" + side)
            p.box(f"rib{n}_{side}", (-1.2, 1, -.5 + n * .06), (2, 8, 1), silk if n % 2 else scale)
            p.box(f"rib{n}_{side}", (-1.2, 9, -.5 + n * .06), (2, 1, 1), gold)
    p.box("head", (-3, -7, -3), (6, 2, 6), M("20303c", "3c5464"))
    p.box("head", (-1, -8.6, -3), (2, 3, 1), gold)
    p.part("braid", (0, -5, 2.4), (.2, 0, 0), "head", ("nod", 0, 1.6))
    p.box("braid", (-1.5, 0, 0), (3, 11, 2), M("20303c", "3c5464"))
    p.box("braid", (-1, 10, 0), (2, 2, 2), gold)


@pal
def shedskin(p):
    skin = M("dcd4b4", "f8f4dc", "b0a888").stripes("c4b890", 1, 3).spots("ece4c8", .15, 2)
    inside, hole = M("887c64", "a89c80", "645a48"), M("201c18")
    # An empty skin that stands up as if somebody were in it
    for n in range(7):
        w = (9, 10, 9, 8, 9, 10, 9)[n]
        p.part(f"body{n}", (0, 22, 3) if n == 0 else (0, 0, -3) if n == 1 else (0, -3.6, 0), (((0, 0, 0), (0, 0, 0), (-.12, 0, .16), (-.1, 0, .14), (.1, 0, -.16), (.14, 0, -.14), (.16, 0, -.04))[n]), None if n == 0 else f"body{n - 1}", ("wave", n * .8, .5))
        if n == 0:
            p.box("body0", (-4.5, -2, -5), (9, 4, 12), skin)
            continue
        # Four walls and nothing in between
        for x, z, a, b in ((-w / 2, -3, w, 1), (-w / 2, 2, w, 1), (-w / 2, -2, 1, 4), (w / 2 - 1, -2, 1, 4)):
            p.box(f"body{n}", (x, -4, z), (a, 4, b), skin if n % 3 else M("d0c8a4", "ece4c4", "a49c7c").stripes("b8ac84", 1, 2))
    for n in range(4):
        w = (7, 6, 4, 2)[n]
        p.part(f"tail{n}", (0, 0, 7) if n == 0 else (0, 0, 4.4), (0, .5 if n % 2 else -.5, 0), "body0" if n == 0 else f"tail{n - 1}", ("wave", n, 1))
        p.box(f"tail{n}", (-w / 2, 2 - max(1, 4 - n), 0), (w, max(1, 4 - n), 5), skin)
    # Torn open along the belly
    for n in range(3):
        p.box(f"body{n + 2}", (-1.5 + n % 2, -4, -3.2), (3 - n % 2, 4, 1), hole)
        for s, side in sides():
            p.part(f"rag{n}_{side}", (s * 1.8, -2, -3), (0, s * -.7, 0), f"body{n + 2}", ("nod", n + s, 1.4))
            p.box(f"rag{n}_{side}", (0 if s > 0 else -3, -1.5, -.5), (3, 3, 1), inside)
    p.part("head", (0, -3.6, 0), (.3, 0, 0), "body6", ("look", 0, .8))
    p.box("head", (-5.5, -5, -7), (11, 4, 9), skin)
    p.box("head", (-4.5, -5.6, -8), (9, 3, 4), skin)
    p.part("jaw", (0, -.6, 0), (.5, 0, 0), "head", ("nod", 0, 1.8))
    p.box("jaw", (-4.5, 0, -7), (9, 1, 8), skin)
    p.box("head", (-4.5, -1.2, -6.4), (9, 1, 7), hole)
    for s, side in sides():
        # The eyes are holes
        p.box("head", (s * 3.4 - 1, -4.4, -8.2), (2, 2, 1), hole)
        p.box("head", (s * 3.4 - .5, -4, -8.4), (1, 1, 1), M("b8f070", "f0ffc0").glow())
        p.box("head", (s * 5.4 - .5, -4, -5), (1, 2, 2), hole)
        p.box("head", (s * 3 - .5, -1.6, -7.8), (1, 4, 1), M("f4f0dc", "ffffff"))
        # What hangs down like arms are only folds
        p.part("fold_" + side, (s * 4.6, -2, 0), (-.4, 0, -s * .75), "body5", ("arm", 0 if s < 0 else PI, 1))
        p.box("fold_" + side, (-1.5, 0, -2), (3, 8, 4), skin)
        p.part("end_" + side, (0, 7.6, 0), (-.6, 0, s * .3), "fold_" + side, ("nod", s, 1.6))
        p.box("end_" + side, (-1, 0, -2.5), (2, 6, 5), skin)
        for n in range(3):
            p.box("end_" + side, (-.5, 5.6, -2.4 + n * 1.8), (1, 3, 1), inside)


@pal
def ourobora(p):
    scale, belly = M("3c7c3c", "6cb454", "245028").spots("d8c840", .12, 1), M("d0d890", "f4f4c0", "98a060")
    gold, eye = M(*BRASS), M("ff5848", "ffd0a0").glow()
    count, r = 18, 13.0
    p.part("body", (0, 8.4, 0), (0, 0, 0), None, ("nod", 0, .2))
    # The wheel. It rolls after its own tail and never gets it
    p.part("wheel", (0, 0, 0), (0, PI / 2, 0), "body")
    p.part("turn", (0, 0, 0), (0, 0, 0), "wheel", ("spin", 0, .8))
    long1 = math.ceil(2 * r * math.tan(PI / count)) + 1
    for n in range(1, count):
        # Thick behind the head, thin where it gets bitten
        w = 6 - n * 4 // count
        p.part(f"ring{n}", (0, 0, 0), (0, 0, n * 2 * PI / count), "turn")
        p.box(f"ring{n}", (-long1 / 2, -r - w / 2, -w / 2), (long1, w, w), scale)
        p.box(f"ring{n}", (-long1 / 2 + .5, -r + w / 2 - .6, -w / 2 + .5), (long1 - 1, 1, w - 1), belly)
        if n < 14:
            p.part(f"fin{n}", (0, -r - w / 2, 0), (0, 0, .5), f"ring{n}", ("nod", n, .6))
            p.box(f"fin{n}", (-1.5, -3 + n // 5, -.5), (3, 4 - n // 5, 1), gold)
    p.part("neck", (0, 0, 0), (0, 0, 0), "turn")
    p.part("head", (0, -r, 0), (0, 0, .12), "neck", ("twitch", 0, .5))
    p.box("head", (-6, -4, -4), (8, 5, 8), scale)
    p.box("head", (-10, -3, -3), (5, 4, 6), scale)
    p.box("head", (-9.6, .6, -2.6), (6, 1, 5), M("8c3450"))
    p.part("jaw", (-1.4, 1.4, 0), (0, 0, -.42), "head", ("twitch", 1, 1.2))
    p.box("jaw", (-7, 0, -2.5), (8, 2, 5), belly)
    for s in (-1, 1):
        p.box("head", (-6.4, -3, s * 3.8 - .5), (3, 2, 1), eye)
        p.box("head", (-6.8, -4, s * 3.6 - 1), (4, 1, 2), gold)
        p.box("head", (-9.6, .6, s * 2.2 - .5), (1, 3, 1), M("fcf8e4", "ffffff"))
        p.part(f"horn{s}", (0, -3, s * 2.6), (s * .5, 0, .9), "head")
        p.box(f"horn{s}", (-1, -5, -1), (2, 6, 2), gold)
        p.box(f"horn{s}", (-.5, -8, -.5), (1, 3, 1), gold)
        for n in range(3):
            p.part(f"frill{s}{n}", (1, -1.4, s * 3.6), (s * -(.5 + n * .5), 0, .3), "head", ("nod", n + s, 1))
            p.box(f"frill{s}{n}", (-1, -5, -.5), (3, 6, 1), M("d85c3c", "ff9c5c", "983820"))
