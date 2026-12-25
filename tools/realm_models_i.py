"""Models of Silent Deep, Worldroot and Tempest Crown, see realm_models.py."""
import math

from pal_kit import Eyes, Mat
from pal_models import PI, pal
from realm_models import sides

M = Mat
WHITE, GOLD = M("f8f8ff", "ffffff", "c8ccdc"), ("e8b84c", "fff0a0", "a87c28")


# ---- Silent Deep ----
@pal
def earless(p):
    skin, dark = M("c4bcc0", "e8e0e4", "948c94").spots("b0a4ac", .12, 1), M("847c88", "a49ca8", "5c5460")
    inner, deep = M("a47c84", "c89ca0", "745058"), M("2c1c28")
    p.part("body", (0, 14, 0), (.3, 0, 0), None, ("nod", 0, .4))
    p.box("body", (-3, -8, -2), (6, 9, 4), skin)
    for n in range(3):
        p.box("body", (-3.3, -5.4 + n * 2, -2.3), (7, 1, 3), dark)
    # The whole head is one ear
    p.part("head", (0, -8, -1), (-.25, .35, 0), "body", ("twitch", 0, 1))
    p.box("head", (-1, -2, -1), (2, 3, 2), skin)
    count, r = 12, 6.5
    for n in range(count):
        a = -PI * .72 + n * PI * 1.44 / (count - 1)
        p.part(f"rim{n}", (0, -8, 0), (0, 0, a), "head")
        p.box(f"rim{n}", (-2, -r - 1.5, -2), (4, 3, 4), skin)
    for n in range(8):
        a = -PI * .5 + n * PI * 1.25 / 7
        p.part(f"fold{n}", (0, -7.6, .6), (0, 0, a), "head")
        p.box(f"fold{n}", (-1.5, -4.6, -1.5), (3, 2, 2), inner)
    p.box("head", (-4.5, -13, .8), (9, 10, 2), inner)
    p.box("head", (-2, -9, .4), (4, 5, 1), deep)
    p.box("head", (-1.5, -4, -1.6), (3, 4, 3), skin)
    p.part("ring", (0, 0, -.4), (0, 0, 0), "head", ("dangle", 0, 1.4))
    p.box("ring", (-1.5, 0, -.5), (3, 1, 1), M(*GOLD))
    p.box("ring", (-1.5, 2, -.5), (3, 1, 1), M(*GOLD))
    p.box("ring", (-1.5, 0, -.5), (1, 3, 1), M(*GOLD))
    p.box("ring", (.5, 0, -.5), (1, 3, 1), M(*GOLD))
    for s, side in sides():
        # Long hands that feel the way
        p.part("arm_" + side, (s * 3.6, -7, 0), (-1.2 if s < 0 else -.8, 0, -s * .25), "body", ("arm", PI if s < 0 else 0, .9))
        p.box("arm_" + side, (-1, 0, -1), (2, 8, 2), skin)
        p.part("fore_" + side, (0, 7.6, 0), (-.7, 0, 0), "arm_" + side, ("nod", s, 1))
        p.box("fore_" + side, (-1, 0, -1), (2, 8, 2), skin)
        for n in range(3):
            p.part(f"finger{n}_{side}", (n - 1, 7.6, 0), (.3, 0, (1 - n) * .3), "fore_" + side, ("twitch", n + s, 1.6))
            p.box(f"finger{n}_{side}", (-.5, 0, -.5), (1, 5, 1), dark)
        p.part("leg_" + side, (s * 1.8, 14.6, 0), (0, 0, 0), None, ("leg", 0 if s < 0 else PI, .9))
        p.box("leg_" + side, (-1, 0, -1), (2, 9, 2), skin)
        p.box("leg_" + side, (-1.5, 7.8, -3), (3, 2, 5), dark)


@pal
def mutebell(p):
    bronze, dark = M("647c78", "94b0a8", "40544f").spots("7c6c48", .12, 2), M("3c4c4c", "586c6c", "283434")
    hollow, glow = M("14161c"), M("90a8e8", "e0ecff").glow()
    p.hover = 6
    p.part("body", (0, 5, 0), (.06, 0, .05), None, ("sway", 0, 1))
    for n, (y, w) in enumerate(((-7, 6), (-5, 9), (-3, 11), (0, 12), (3, 13))):
        p.box("body", (-w / 2, y, -w / 2), (w, 3 if n > 1 else 2, w), bronze)
    p.box("body", (-7.5, 6, -7.5), (15, 2, 15), dark)
    p.box("body", (-6, 1.4, -6.3), (12, 1, 13), dark)
    p.box("body", (-5.5, 7.4, -5.5), (11, 1, 11), hollow)
    # A face that was sewn shut
    for s, side in sides():
        p.box("body", (s * 3 - 1.5, -2, -5.9), (3, 1, 1), glow)
        p.box("body", (s * 3 - .5, -1, -5.9), (1, 2, 1), glow)
    p.box("body", (-3.5, 3.6, -6.8), (7, 1, 1), hollow)
    for n in range(4):
        p.box("body", (-3 + n * 1.8, 3, -7), (1, 2, 1), M("d8c8a0"))
    p.box("body", (-1, -9, -1), (2, 2, 2), dark)
    p.part("yoke", (0, -10, 0), (0, 0, 0), "body", ("sway", 1, 1))
    p.box("yoke", (-5, -1, -1), (10, 2, 2), M("5c4838", "806850"))
    for s, side in sides():
        # Its chains end in empty hooks, the clapper is gone
        for n in range(3):
            p.part(f"chain{n}_{side}", (s * 4.6, 0, 0) if n == 0 else (0, 3.8, 0), (0, 0, s * -.35 if n == 0 else s * .1), "yoke" if n == 0 else f"chain{n - 1}_{side}", ("dangle", s + n, .9))
            p.box(f"chain{n}_{side}", (-1, 0, -.5), (2, 3, 1), dark)
            p.box(f"chain{n}_{side}", (-.5, 2.4, -1), (1, 2, 2), dark)
        p.box(f"chain2_{side}", (-1.5, 4, -.5), (3, 1, 1), dark)
        p.box(f"chain2_{side}", (-1.5 if s > 0 else .5, 2.6, -.5), (1, 2, 1), dark)
    # What it took from others turns silently below it
    p.part("void", (0, 11, 0), (0, 0, 0), "body", ("spin_y", 0, 1.4))
    p.box("void", (-1.5, -1.5, -1.5), (3, 3, 3), glow)
    for n in range(5):
        a = n * 2 * PI / 5
        p.part(f"note{n}", (5 * math.sin(a), n % 2 * 1.6 - 1, 5 * math.cos(a)), (0, a, .3), "void", ("nod", n, 1))
        p.box(f"note{n}", (-.5, -1, -.5), (1, 2, 1), glow)


@pal
def dustseraph(p):
    p.hover = 8
    dust = [M("9890a4", "c8c0d4", "6c6478").spots("b8b0c8", .2), M("b4acbc", "dcd4e4", "8c8494").spots("d8d0e0", .2), M("787084", "a098ac", "544c60")]
    glow, dark = M("c8d8ff", "ffffff").glow(), M("201c2c")
    p.part("body", (0, 8, 0), (0, 0, 0), None, ("nod", 0, .6))
    # Nothing in the middle, only an edge
    for n in range(8):
        p.part(f"ring{n}", (0, 0, 0), (0, 0, n * PI / 4), "body")
        p.box(f"ring{n}", (-2, -4.6, -1), (4, 1, 2), M(*GOLD))
    p.box("body", (-2.5, -2.5, .4), (5, 5, 1), dark)
    p.part("eye", (0, 0, -.4), (0, 0, 0), "body", ("pulse", 0, 1.4))
    p.box("eye", (-.5, -2, -.5), (1, 4, 1), glow)
    p.box("eye", (-1.5, -.5, -.6), (3, 1, 1), glow)
    # Six wings, two of them hide the face it does not have
    for i, (lift, far, long1, fz) in enumerate(((-.75, -4, 7, 2), (0, 0, 9, 3), (.7, 4, 7, 2))):
        for s, side in sides():
            name = f"wing{i}_{side}"
            p.part(name, (s * 3.6, far * .7, fz - 1), (0, s * -.3, s * lift), "body", ("flap", i * 1.2 + (0 if s < 0 else PI), .7))
            p.box(name, (0 if s > 0 else -long1, -1, -.5), (long1, 2, 1), dust[2])
            for n in range(5):
                h = (5, 8, 9, 8, 5)[n]
                x = 1 + n * (long1 - 1) / 4.5
                p.part(f"{name}f{n}", (s * x, .6, .2 * (n % 2)), (0, 0, s * -(.1 + n * .16)), name, ("nod", n * .7 + i, .6))
                p.box(f"{name}f{n}", (-1, 0, -.5), (2, h, 1), dust[n % 3])
                p.box(f"{name}f{n}", (-.5, h, -.5), (1, 2, 1), dust[1])
            p.part(name + "tip", (s * long1, 0, 0), (0, 0, s * .5), name, ("nod", i, 1))
            p.box(name + "tip", (0 if s > 0 else -4, -1, -.5), (4, 2, 1), dust[1])
    p.part("halo", (0, -7.4, 0), (.3, 0, 0), "body", ("spin_y", 0, .8))
    for n in range(8):
        p.part(f"halo{n}", (0, 0, 0), (0, n * PI / 4, 0), "halo")
        p.box(f"halo{n}", (-1.5, -.5, 3.4), (3, 1, 1), glow if n % 2 else dust[1])
    for n in range(4):
        w = (4, 3, 2, 1)[n]
        p.part(f"train{n}", (0, 4.6, 0) if n == 0 else (0, 3, 0), (.18, 0, 0), "body" if n == 0 else f"train{n - 1}", ("wave", n * .9, 1.4))
        p.box(f"train{n}", (-w / 2, 0, -w / 2), (w, 3, w), dust[n % 3])


@pal
def tombsnail(p):
    stone, dark = M("7c7884", "a8a4b0", "545060").spots("5c6858", .1, 2), M("4c4854", "6c6878", "343040")
    flesh, foot, glow = M("a89cb0", "ccc0d4", "7c7088").spots("8c8098", .12), M("8c8094", "b0a4b8", "605468"), M("90a8e8", "e0ecff").glow()
    p.part("body", (0, 21, 0), (0, 0, 0), None, ("nod", 0, .15))
    p.box("body", (-4, 0, -9), (8, 3, 20), foot)
    p.box("body", (-3.5, -2, -9), (7, 3, 16), flesh)
    for n in range(3):
        p.part(f"tail{n}", (0, 1.6, 10) if n == 0 else (0, 0, 3), (-.03, 0, 0), "body" if n == 0 else f"tail{n - 1}", ("wave", n, .5))
        p.box(f"tail{n}", (-3 + n, -1, 0), (6 - n * 2, 2, 4), foot)
    p.part("neck", (0, -1, -8), (-.5, 0, 0), "body", ("nod", 0, .8))
    p.box("neck", (-2.5, -3, -5), (5, 5, 6), flesh)
    p.part("head", (0, -1.4, -4.4), (.5, 0, 0), "neck", ("look", 0, .7))
    p.box("head", (-3, -2.5, -5), (6, 5, 5), flesh)
    p.box("head", (-2, 1, -5.3), (4, 1, 1), M("3c3044"))
    for s, side in sides():
        p.part("stalk_" + side, (s * 1.8, -2, -3), (.25, 0, s * .35), "head", ("sway", s, 1.4))
        p.box("stalk_" + side, (-.5, -6, -.5), (1, 6, 1), flesh)
        p.box("stalk_" + side, (-1.5, -8.4, -1.5), (3, 3, 3), M("d8d0e0", "ffffff"))
        p.box("stalk_" + side, (-.5, -7.4, -1.8), (1, 1, 1), M("20182c"))
        p.part("lip_" + side, (s * 1.6, 1.4, -4.6), (.5, 0, s * -.3), "head", ("nod", s, 1.4))
        p.box("lip_" + side, (-.5, 0, -.5), (1, 2, 1), flesh)
    # A whole crypt on its back. The lid is sealed
    p.part("house", (0, -2, 1.6), (-.05, 0, 0), "body", ("sway", 0, .12))
    p.box("house", (-7, -2, -7), (14, 2, 14), dark)
    p.box("house", (-6, -11, -6), (12, 9, 12), stone)
    for x in (-6.4, 4.4):
        for z in (-6.4, 4.4):
            p.box("house", (x, -11, z), (2, 9, 2), dark)
    p.box("house", (-7, -13, -7), (14, 2, 14), dark)
    p.box("house", (-5, -15, -6), (10, 2, 12), stone)
    p.box("house", (-3, -17, -5.4), (6, 2, 11), stone)
    p.box("house", (-3, -9.6, -6.6), (6, 8, 1), dark)
    p.box("house", (-2, -8.6, -7), (4, 6, 1), stone)
    p.box("house", (-.5, -8, -7.3), (1, 5, 1), glow)
    p.box("house", (-1.5, -7, -7.2), (3, 1, 1), glow)
    for s, side in sides():
        p.box("house", (s * 6.1 - .5, -8.4, -1.5), (1, 5, 3), glow)
        p.box("house", (s * 6.3 - .5, -8.4, -.5), (1, 5, 1), dark)
        # Chains around it, somebody was careful
        for n in range(3):
            p.part(f"chain{n}_{side}", (s * (3 + n * 1.2), -5.6 + (1 - n % 2) * .8, -7), (0, 0, s * .4 * (1 - n)), "house")
            p.box(f"chain{n}_{side}", (-1, -.5, -.5), (2, 1, 1), M(*GOLD))
        p.part("candle_" + side, (s * 5.4, -13, -5.4), (0, 0, 0), "house", ("pulse", s, .6))
        p.box("candle_" + side, (-.5, -3, -.5), (1, 3, 1), WHITE)
        p.box("candle_" + side, (-.5, -4.4, -.5), (1, 1, 1), glow)
    p.box("house", (-.5, -21, -.5), (1, 4, 1), dark)
    p.box("house", (-1.5, -20, -.5), (3, 1, 1), dark)


@pal
def the_unheard(p):
    skin, dark = M("d0c4cc", "f0e8ec", "988c98"), M("342c44", "4c4460", "201a30")
    nail, glow = M("e4dcec", "ffffff"), M("90a8e8", "e0ecff").glow()

    def hand(name, parent, at, rot, scale, mat, curl=.35, anim=None):
        """A big hand: the palm hangs down from the wrist, it opens to the front."""
        p.part(name, at, rot, parent, anim, scale)
        p.box(name, (-2.5, 0, -1), (5, 5, 2), mat)
        for n in range(4):
            long1 = (3, 4, 4, 3)[n]
            p.part(f"{name}f{n}", (-1.9 + n * 1.27, 4.8, 0), (-curl, 0, (1.5 - n) * .08), name, ("twitch", n * 1.3, .7))
            p.box(f"{name}f{n}", (-.5, 0, -.5), (1, long1, 1), mat)
            p.part(f"{name}t{n}", (0, long1, 0), (-curl * 1.4, 0, 0), f"{name}f{n}")
            p.box(f"{name}t{n}", (-.5, 0, -.5), (1, 3, 1), mat)
            p.box(f"{name}t{n}", (-.5, 2, .1), (1, 1, 1), nail)
        p.part(name + "th", (2.4, 1, 0), (-curl, 0, -.7), name)
        p.box(name + "th", (-.5, 0, -.5), (1, 4, 1), mat)

    # Shoulders, chest and hips, all made of hands that hold on to each other
    p.part("body", (0, 8, 0), (.08, 0, 0), None, ("pulse", 0, .4))
    p.box("body", (-5, -10, -3), (10, 8, 6), dark)
    p.box("body", (-4, -3, -2.5), (8, 7, 5), dark)
    for n, (x, y, turn) in enumerate(((-3.4, -11, .5), (3.4, -11, -.5), (-2.6, -4.4, 1.1), (2.6, -4.4, -1.1))):
        hand(f"rib{n}", "body", (x, y, -3.4), (.05, 0, -turn), 1, skin, .12)
    for n, (x, y, turn) in enumerate(((-3, -10, .4), (3, -10, -.4))):
        hand(f"back{n}", "body", (x, y, 3.4), (-.05, PI, -turn), 1.1, skin, .12)
    p.part("head", (0, -10.4, -.6), (.12, 0, 0), "body", ("look", 0, .5))
    p.box("head", (-3.5, -8, -3.5), (7, 9, 7), dark)
    # Two hands over the eyes, two over the ears, one on the mouth
    for s, side in sides():
        hand("eye_" + side, "head", (s * 5, -5.6, -4.2), (0, 0, s * PI * .47), .8, skin, .1)
        hand("ear_" + side, "head", (s * 4.4, 0, 0), (0, s * -PI / 2, PI), 1, skin, .3)
        p.box("head", (s * 1.8 - .5, -2.4, -4), (1, 1, 1), glow)
    hand("mouth", "head", (0, 3.4, -4.4), (0, 0, PI), .7, skin, .1)
    hand("crown", "head", (0, -8, 0), (0, .4, PI), 1, skin, -.4)
    for s, side in sides():
        p.part("arm_" + side, (s * 7, -8.4, 0), (-.5, 0, -s * .3), "body", ("arm", PI if s < 0 else 0, .7))
        p.box("arm_" + side, (-2.5, -2.5, -2.5), (5, 5, 5), dark)
        p.box("arm_" + side, (-1.5, 2, -1.5), (3, 7, 3), dark)
        p.part("fore_" + side, (0, 8, 0), (-.6, 0, 0), "arm_" + side, ("nod", s, .8))
        p.box("fore_" + side, (-2, 0, -2), (4, 5, 4), dark)
        hand("big_" + side, "fore_" + side, (0, 4.4, 0), (0, s * PI / 2, 0), 1.3, skin, .4)
        p.part("leg_" + side, (s * 3, 11.6, 0), (0, 0, 0), None, ("leg", 0 if s < 0 else PI, .6))
        p.box("leg_" + side, (-2, 0, -2), (4, 9, 4), dark)
        p.box("leg_" + side, (-2.5, 8, -4), (5, 4, 7), skin)
        for n in range(4):
            p.box("leg_" + side, (-2.4 + n * 1.3, 10, -6), (1, 2, 2), skin)


# ---- Worldroot ----
def leaf(p, name, parent, at, rot, long1, mat, vein, anim=None, wide=3):
    p.part(name, at, rot, parent, anim)
    p.box(name, (-wide / 2, 0, -.5), (wide, long1, 1), mat)
    p.box(name, (-wide / 2 + 1, long1, -.5), (max(1, wide - 2), 1, 1), mat)
    p.box(name, (-.5, 0, -.8), (1, long1, 1), vein)


@pal
def leafsamurai(p):
    red, orange, yellow = M("b83c2c", "e8684c", "802418"), M("e08030", "ffb060", "a85418"), M("e8c048", "ffe890", "b08c28")
    wood, dark, eye = M("70503c", "987458", "4c3428"), M("3c2c2c", "584444"), M("ffe880", "ffffff").glow()
    tones = (red, orange, yellow)
    p.part("body", (0, 14, 0), (.1, 0, 0), None, ("nod", 0, .5))
    p.box("body", (-3.5, -9, -2.5), (7, 10, 5), dark)
    for n in range(3):
        for m in range(4):
            leaf(p, f"scale{n}_{m}", "body", (-3.3 + m * 2.2, -9.4 + n * 2.8, -2.8), (-.12, 0, (m - 1.5) * .06), 4, tones[(n + m) % 3], dark, ("nod", n + m, .2))
            leaf(p, f"spine{n}_{m}", "body", (-3.3 + m * 2.2, -9.4 + n * 2.8, 2.8), (.12, 0, (m - 1.5) * .06), 4, tones[(n + m + 1) % 3], dark, ("nod", n + m, .2))
    p.box("body", (-4, -.6, -3), (8, 2, 6), yellow)
    for n in range(10):
        a = n * PI / 5
        leaf(p, f"skirt{n}", "body", (3.6 * math.sin(a), 1, 2.6 * math.cos(a)), (.4 * math.cos(a), 0, -.4 * math.sin(a)), 5, tones[n % 3], dark, ("nod", n, .6))
    p.part("head", (0, -9.4, -.3), (-.05, 0, 0), "body", ("look", 0, .9))
    p.box("head", (-3, -6, -3), (6, 6, 6), dark)
    p.box("head", (-3.4, -2.4, -3.4), (7, 3, 3), wood)
    p.box("head", (-1.5, -.8, -3.8), (3, 1, 1), M("f4e8d0"))
    p.box("head", (-4, -7.6, -4), (8, 2, 8), red)
    p.box("head", (-3, -9, -3), (6, 2, 6), red)
    for s, side in sides():
        p.box("head", (s * 1.6 - 1, -4, -3.4), (2, 1, 1), eye)
        # A maple leaf for a crest
        for n in range(3):
            leaf(p, f"crest{n}_{side}", "head", (s * .8, -7.4, -4), (.15, 0, PI - s * (.25 + n * .42)), 7 - n * 2, (yellow, orange, yellow)[n], red, ("nod", n, .3), 2)
        leaf(p, "guard_" + side, "head", (s * 3.8, -6.4, 0), (0, s * PI / 2, -s * .35), 6, orange, dark, ("nod", s, .7), 5)
        p.part("arm_" + side, (s * 4.8, -8, 0), (-1.1 if s < 0 else -.9, s * .3, -s * .25), "body", ("arm", PI if s < 0 else 0, .7))
        p.box("arm_" + side, (-1.5, -1, -1.5), (3, 9, 3), wood)
        for n in range(3):
            leaf(p, f"pad{n}_{side}", "arm_" + side, (s * 1.4, -2 + n * 2, 0), (0, s * PI / 2, -s * (.55 - n * .1)), 4, tones[n], dark, ("nod", n + s, .5), 5)
        p.part("leg_" + side, (s * 2, 15, 0), (0, 0, 0), None, ("leg", 0 if s < 0 else PI, 1.1))
        p.box("leg_" + side, (-1.5, 0, -1.5), (3, 7, 3), wood)
        p.box("leg_" + side, (-1.8, 3, -2), (4, 4, 1), red)
        p.box("leg_" + side, (-2, 7, -3), (4, 2, 5), dark)
    p.part("sword", (0, 8, -.4), (1.35, 0, .1), "arm_r")
    p.box("sword", (-.5, -4, -.5), (1, 5, 1), dark)
    p.box("sword", (-1.5, -5, -1.5), (3, 1, 3), yellow)
    for n in range(4):
        p.part(f"blade{n}", (0, -5, 0) if n == 0 else (0, -5, 0), (.07, 0, 0), "sword" if n == 0 else f"blade{n - 1}")
        p.box(f"blade{n}", (-.5, -5, -1 + n * .2), (1, 5, 2 if n < 3 else 1), wood)
        if n:
            leaf(p, f"twig{n}", f"blade{n}", (0, -2, 1), (-.9, 0, PI), 3, tones[n % 3], dark, ("nod", n, 1.2), 2)


@pal
def rootoracle(p):
    root, bark, moss = M("8c6c4c", "b89470", "604830").spots("6c5038", .12, 1), M("5c4430", "7c6048", "3c2c20"), M("6ca048", "98cc6c", "48702c")
    glow, sap = M("a0ffb0", "ffffff").glow(), M("f0b040", "ffe090").glow()
    for n in range(7):
        a = n * 2 * PI / 7
        p.part(f"root{n}", (2 * math.sin(a), 18, 2 * math.cos(a)), (0, a, 0), None, ("scuttle", n * 2.7, .5))
        p.part(f"knee{n}", (0, 0, 0), (-.3, 0, 0), f"root{n}")
        p.box(f"knee{n}", (-1.5, -1.5, 0), (3, 3, 6), bark)
        p.part(f"toe{n}", (0, 0, 5.4), (-.65, 0, 0), f"knee{n}")
        p.box(f"toe{n}", (-1, -1, 0), (2, 2, 6), root)
    p.part("body", (0, 19, 0), (0, 0, 0), None, ("sway", 0, .4))
    p.box("body", (-4, -6, -4), (8, 7, 8), bark)
    p.box("body", (-3, -9, -3), (6, 4, 6), root)
    p.box("body", (-2, -5, -4.4), (4, 4, 1), sap)
    # Past, present and future
    heads = ((-1, .62, 3, "closed"), (0, 0, 4, "open"), (1, -.62, 3, "third"))
    for i, (s, lean, count, kind) in enumerate(heads):
        for n in range(count):
            p.part(f"neck{i}_{n}", (s * 2, -8, 0) if n == 0 else (0, -3, 0), (0, 0, -lean if n == 0 else lean * .3), "body" if n == 0 else f"neck{i}_{n - 1}", ("wave", i * 2 + n * .8, .7))
            p.box(f"neck{i}_{n}", (-1.5, -3.4, -1.5), (3, 4, 3), root if n % 2 else bark)
        name = f"head{i}"
        p.part(name, (0, -3, 0), (0, -s * .3, lean * .1), f"neck{i}_{count - 1}", ("look", i * 2, .9))
        p.box(name, (-3, -6, -3), (6, 7, 6), root)
        p.box(name, (-2, .6, -2.6), (4, 2, 4), root)
        p.box(name, (-1, -2.6, -3.8), (2, 3, 1), bark)
        p.box(name, (-1.5, .4, -3.3), (3, 1, 1), M("2c1c14"))
        for t in (-1, 1):
            if kind == "closed":
                p.box(name, (t * 1.8 - 1, -3, -3.4), (2, 1, 1), M("2c1c14"))
            else:
                p.box(name, (t * 1.8 - 1, -4, -3.4), (2, 2, 1), glow)
                if kind == "open":
                    p.box(name, (t * 1.8 - .5, -3.6, -3.6), (1, 1, 1), M("184828"))
        if kind == "third":
            p.box(name, (-1.5, -6.6, -3.4), (3, 2, 1), sap)
            p.box(name, (-.5, -6.2, -3.6), (1, 1, 1), M("482c10"))
        p.box(name, (-3.4, -7.4, -3.4), (7, 2, 7), moss)
        for n in range(3):
            p.part(f"{name}h{n}", ((n - 1) * 2.4, -7, 0), (-.15, 0, (n - 1) * .5), name, ("nod", n + i, .8))
            p.box(f"{name}h{n}", (-.5, -5 + n % 2, -.5), (1, 5 - n % 2, 1), bark)
            p.box(f"{name}h{n}", (-1.5, -7 + n % 2, -1.5), (3, 2, 3), moss)
        p.part(f"{name}b", (0, 2, -1.4), (-.1, 0, 0), name, ("dangle", i, .8))
        for n in range(3):
            p.box(f"{name}b", (-1.8 + n * 1.3, 0, -.5), (1, 5 if n == 1 else 3, 1), moss)


@pal
def dewseraph(p):
    p.hover = 8
    dew, clear, white = M("80d0e8", "d8f8ff", "4c98c0").spots("ffffff", .1), M("b0ecf4", "ffffff", "78c0dc").spots("ffffff", .16), M("f0fcff", "ffffff", "c0e4ec")
    morning, blade = M("ffd070", "fff8d0").glow(), M("78b858", "a8e080", "50843c")
    p.part("body", (0, 9, 0), (.06, 0, 0), None, ("nod", 0, .5))
    p.box("body", (-2.5, -5, -2), (5, 6, 4), white)
    p.box("body", (-3, -5.4, -2.4), (6, 2, 5), blade)
    p.part("sun", (0, -2.4, -2.6), (0, 0, 0), "body", ("pulse", 0, 1))
    p.box("sun", (-1, -1, -.5), (2, 2, 1), morning)
    for n in range(4):
        w = (6, 8, 9, 7)[n]
        p.part(f"skirt{n}", (0, 1, 0) if n == 0 else (0, 2.6, 0), (.08, 0, 0), "body" if n == 0 else f"skirt{n - 1}", ("wave", n * .7, .5))
        p.box(f"skirt{n}", (-w / 2, 0, -(w - 1) / 2), (w, 3, w - 1), dew if n % 2 else clear)
    for n in range(6):
        a = n * PI / 3
        p.part(f"drop{n}", (2.6 * math.sin(a), 2.4, 2.6 * math.cos(a)), (0, 0, 0), "skirt3", ("dangle", n, 1))
        p.box(f"drop{n}", (-.5, 0, -.5), (1, 2 + n % 2 * 2, 1), clear)
        p.box(f"drop{n}", (-1, 2 + n % 2 * 2, -1), (2, 2, 2), dew)
    p.part("head", (0, -5.4, 0), (-.05, 0, 0), "body", ("look", 0, .8))
    p.box("head", (-3, -6, -3), (6, 6, 6), white, Eyes(2, 2, "50a8d8", (1, 2), "1c5078"))
    p.box("head", (-3.4, -7, -3), (7, 2, 7), dew)
    p.box("head", (-3.4, -5.4, .6), (7, 7, 3), dew)
    # The morning itself, right behind it
    p.part("halo", (0, -4, 4.4), (0, 0, 0), "head", ("spin", 0, .5))
    for n in range(12):
        p.part(f"ray{n}", (0, 0, 0), (0, 0, n * PI / 6), "halo")
        p.box(f"ray{n}", (-1.5, -7, -.5), (3, 1, 1), morning)
        if n % 2 == 0:
            p.box(f"ray{n}", (-.5, -10, -.5), (1, 3, 1), morning)
    for s, side in sides():
        p.part("arm_" + side, (s * 3, -4.4, 0), (-1, 0, -s * .5), "body", ("arm", PI if s < 0 else 0, .6))
        p.box("arm_" + side, (-1, 0, -1), (2, 6, 2), white)
        p.box("arm_" + side, (-1.5, 3, -1.5), (3, 2, 3), clear)
        p.box("arm_" + side, (-1, 6, -1), (2, 2, 2), dew)
        # Wings like grass in the morning, a drop on every blade
        for n in range(6):
            a = -1.1 + n * .4
            long1 = (9, 12, 13, 11, 9, 6)[n]
            p.part(f"blade{n}_{side}", (s * 2, -4, 2.4), (.1, s * -.25, s * a), "body", ("flap", n * .3 + (0 if s < 0 else PI), .6))
            p.box(f"blade{n}_{side}", (1 if s > 0 else -1 - long1, -1, -.5), (long1, 2, 1), clear if n % 2 else white)
            p.part(f"bead{n}_{side}", (s * (1 + long1), 0, 0), (0, 0, 0), f"blade{n}_{side}", ("pulse", n, 1.4))
            p.box(f"bead{n}_{side}", (-1.5, -1.5, -1.5), (3, 3, 3), dew)


@pal
def barktitan(p):
    bark, dark, moss = M("74583c", "9c7c58", "4c3828").stripes("5c442c", 0, 3).spots("88a058", .06, 2), M("4c3828", "6c5440", "34261c"), M("7cac50", "a8d878", "547c34")
    wall, roof, window = M("f0dcb0", "fff4d8", "c8ac78"), M("c85838", "f08860", "8c3820"), M("ffd860", "fffcc8").glow()
    eye = M("a0ff90", "ffffff").glow()

    def house(name, parent, at, rot, w=4, h=3, color=roof):
        p.part(name, at, rot, parent)
        p.box(name, (-w / 2, -h, -w / 2), (w, h, w), wall)
        p.box(name, (-w / 2 - .5, -h - 1, -w / 2 - .5), (w + 1, 1, w + 1), color)
        p.box(name, (-w / 2 + .5, -h - 2, -w / 2 - .3), (w - 1, 1, w), color)
        p.box(name, (-w / 2 + .5, -h + .6, -w / 2 - .3), (1, 1, 1), window)
        p.box(name, (w / 2 - 1.5, -h + .6, -w / 2 - .3), (1, 1, 1), window)
        p.box(name, (-.5, -2, -w / 2 - .2), (1, 2, 1), dark)
        p.box(name, (w / 2 - 1.4, -h - 3, 0), (1, 2, 1), dark)

    p.part("body", (0, 8, 0), (.12, 0, 0), None, ("nod", 0, .2))
    p.box("body", (-7, -13, -5), (14, 11, 10), bark)
    p.box("body", (-5, -3, -4), (10, 6, 8), bark)
    p.box("body", (-7.6, -14.4, -5.6), (15, 3, 11), moss)
    # Windows all over the chest, somebody is at home everywhere
    p.box("body", (-3, -10, -5.4), (6, 7, 1), dark)
    for x, y in ((-2, -9), (1, -9), (-2, -6), (1, -6)):
        p.box("body", (x, y, -5.7), (1, 2, 1), window)
    p.box("body", (-5.8, -9, -5.4), (2, 2, 1), window)
    p.box("body", (4, -6.4, -5.4), (2, 2, 1), window)
    for n in range(4):
        p.box("body", (-3.4, -2.4 + n * 1.4, -5 + n * .2), (7, 1, 2), M("a47c50", "c8a070"))
    house("house0", "body", (4.8, -14, 1), (0, -.3, 0), 5, 4)
    house("house1", "body", (-5, -14, 1.6), (0, .4, 0), 4, 5, M("5880b0", "88b0e0", "3c5880"))
    house("house2", "body", (0, -14.4, 3.4), (0, 0, 0), 4, 3, M("d8a840", "fcd880", "9c7424"))
    p.part("head", (0, -11.6, -4), (.05, 0, 0), "body", ("look", 0, .4))
    p.box("head", (-4, -5, -6), (8, 8, 7), bark)
    p.box("head", (-4.6, -5, -6.6), (9, 2, 3), dark)
    p.box("head", (-1, -1.6, -7.4), (2, 3, 2), dark)
    for s, side in sides():
        p.box("head", (s * 2.4 - 1, -3, -6.4), (2, 1, 1), eye)
        p.part("beard_" + side, (s * 2, 2.4, -5.4), (-.1, 0, 0), "head", ("dangle", s, .4))
        p.box("beard_" + side, (-1.5, 0, -1), (3, 5, 2), moss)
        p.part("branch_" + side, (s * 3, -5, -2), (.1, 0, s * .5), "head", ("sway", s, .4))
        p.box("branch_" + side, (-1, -6, -1), (2, 7, 2), dark)
        p.part("twig_" + side, (0, -5, 0), (0, 0, s * .6), "branch_" + side)
        p.box("twig_" + side, (-.5, -5, -.5), (1, 5, 1), dark)
        p.box("twig_" + side, (-2.5, -8, -2.5), (5, 4, 5), moss)
        p.box("branch_" + side, (-2, -9, -2), (4, 4, 4), moss)
        p.part("arm_" + side, (s * 8.6, -10.4, 0), (-.25, 0, -s * .15), "body", ("arm", PI if s < 0 else 0, .4))
        p.box("arm_" + side, (-3, -3, -3.5), (6, 6, 7), bark)
        p.box("arm_" + side, (-2, 3, -2.5), (4, 7, 5), dark)
        p.part("fist_" + side, (0, 9.6, 0), (-.3, 0, 0), "arm_" + side, ("nod", s, .3))
        p.box("fist_" + side, (-3.5, 0, -3.5), (7, 8, 7), bark)
        p.box("fist_" + side, (-3.5, 2, -3.9), (2, 2, 1), window)
        p.box("fist_" + side, (-3.9, -.6, -3.9), (8, 1, 8), moss)
        p.part("leg_" + side, (s * 3.6, 10, 0), (0, 0, 0), None, ("leg", 0 if s < 0 else PI, .5))
        p.box("leg_" + side, (-2.5, 0, -3), (5, 10, 6), bark)
        p.box("leg_" + side, (-3.5, 9, -4.5), (7, 5, 9), dark)
        p.box("leg_" + side, (-3.9, 8.4, -3.6), (8, 1, 7), moss)


@pal
def ratatosk_rex(p):
    fur, cream = M("b85c30", "e88c50", "803c1c").spots("f0a060", .08), M("f8e4bc", "fffce4", "d0b484")
    bolt, hot = M("ffe860", "ffffff", "f8b830").glow(), M("a0e8ff", "ffffff").glow()
    dark, gold = M("4c2818", "6c4028"), M(*GOLD)
    p.part("body", (0, 14, 1), (.35, 0, 0), None, ("nod", 0, .6))
    p.box("body", (-4, -8, -3.5), (8, 10, 7), fur)
    p.box("body", (-3, -7, -4), (6, 9, 1), cream)
    p.box("body", (-4.6, -1, -4), (9, 4, 8), fur)
    p.part("head", (0, -7.6, -1.4), (-.3, 0, 0), "body", ("look", 0, 1.1))
    p.box("head", (-4, -7, -4.5), (8, 7, 7), fur)
    p.box("head", (-2.5, -3, -7), (5, 3, 3), cream)
    p.box("head", (-1, -3.6, -7.4), (2, 1, 1), dark)
    p.box("head", (-1, -.4, -6.6), (2, 2, 1), WHITE)
    for s, side in sides():
        p.box("head", (s * 2.6 - 1, -5, -4.9), (2, 2, 1), dark)
        p.box("head", (s * 2.6 - .5, -5, -5.1), (1, 1, 1), hot)
        p.box("head", (s * 3.4 - 1, -2.4, -4.8), (2, 2, 1), cream)
        p.part("ear_" + side, (s * 2.8, -6.6, .6), (0, 0, s * .15), "head", ("twitch", s, 1.4))
        p.box("ear_" + side, (-1, -4, -.5), (2, 4, 1), fur)
        p.part("tuft_" + side, (0, -4, 0), (-.2, 0, s * .1), "ear_" + side, ("nod", s, 1))
        p.box("tuft_" + side, (-.5, -3, -.5), (1, 3, 1), dark)
        # Antlers, every one a small lightning
        p.part("horn0_" + side, (s * 1.4, -6.8, -2), (.2, 0, s * .75), "head")
        p.box("horn0_" + side, (-1, -4, -1), (2, 4, 2), bolt)
        p.part("horn1_" + side, (0, -3.6, 0), (.1, 0, -s * .9), "horn0_" + side)
        p.box("horn1_" + side, (-.5, -5, -.5), (1, 5, 1), bolt)
        p.part("horn2_" + side, (0, -4.6, 0), (0, 0, s * .9), "horn1_" + side)
        p.box("horn2_" + side, (-.5, -5, -.5), (1, 5, 1), bolt)
        p.part("horn3_" + side, (0, -1, 0), (0, 0, s * .8), "horn1_" + side)
        p.box("horn3_" + side, (-.5, -4, -.5), (1, 4, 1), hot)
        p.part("arm_" + side, (s * 3.6, -5.6, -2), (-1.4, 0, s * .25), "body", ("arm", PI if s < 0 else 0, 1))
        p.box("arm_" + side, (-1.5, 0, -1.5), (3, 6, 3), fur)
        p.box("arm_" + side, (-1, 6, -1), (2, 2, 2), dark)
        p.part("leg_" + side, (s * 3.4, 17, 1), (0, s * -.2, 0), None, ("leg", 0 if s < 0 else PI, 1.2))
        p.box("leg_" + side, (-2, -2, -3), (4, 6, 6), fur)
        p.box("leg_" + side, (-1.5, 4, -4), (3, 3, 6), dark)
        p.box("body", (s * 4.2 - .5, -5, -1), (1, 1, 3), bolt)
        p.box("body", (s * 4.2 - .5, -4, 1), (1, 1, 3), bolt)
    p.box("head", (-3, -7.8, -3), (6, 1, 5), gold)
    # The nut of the world, nobody gets it
    p.part("nut", (0, -1.6, -7), (.2, 0, 0), "body", ("pulse", 0, .7))
    p.box("nut", (-2, -2, -2), (4, 4, 4), M("d8a048", "fcd488", "986c28"))
    p.box("nut", (-2.5, -3, -2.5), (5, 2, 5), dark)
    p.box("nut", (-.5, -4, -.5), (1, 1, 1), dark)
    # The tail goes up, over the head, and curls
    for n in range(8):
        w = (4, 6, 8, 9, 9, 8, 6, 4)[n]
        turn = (.75, .25, .1, .05, .3, .45, .6, .6)[n]
        p.part(f"tail{n}", (0, 1, 3) if n == 0 else (0, 0, 3.4), (turn, 0, 0), "body" if n == 0 else f"tail{n - 1}", ("wave", n * .6, .7))
        p.box(f"tail{n}", (-w / 2, -w / 2, 0), (w, w, 4), fur if n % 2 else M("d87840", "ffac70", "984c24"))
        if n > 1:
            for t in (-1, 1):
                p.box(f"tail{n}", (t * (w / 2 + .3) - .5, -1 + t * (n % 2) * 2, 0), (1, 2, 4), bolt)


# ---- Tempest Crown ----
WAVE = [M("2c7ca8", "60b8d8", "185478").high("e8ffff", 1, 1), M("3c98b8", "80d4e4", "206888").high("ffffff", 1, 1), M("1c5c88", "4090b8", "103c60").high("c8f4ff", 1, 1)]


@pal
def tideshogun(p):
    foam, deep, eye = M("ecfcff", "ffffff", "b0dcec"), M("143c5c", "28608c", "0c2438"), M("a0ffff", "ffffff").glow()
    gold = M(*GOLD)
    p.part("body", (0, 13, 0), (.08, 0, 0), None, ("nod", 0, .4))
    p.box("body", (-4, -10, -3), (8, 11, 6), deep)
    # Plates that are waves and never break
    for n in range(4):
        w = 10 - n
        p.part(f"plate{n}", (0, -10 + n * 2.6, -3), (-.22, 0, 0), "body", ("nod", n, .5))
        p.box(f"plate{n}", (-w / 2, 0, -1), (w, 4, 2), WAVE[n % 3])
        p.part(f"rear{n}", (0, -10 + n * 2.6, 3), (.22, 0, 0), "body", ("nod", n + 1, .5))
        p.box(f"rear{n}", (-w / 2, 0, -1), (w, 4, 2), WAVE[(n + 1) % 3])
    p.box("body", (-4.5, .4, -3.5), (9, 2, 7), gold)
    for n in range(8):
        a = n * PI / 4
        p.part(f"skirt{n}", (4 * math.sin(a), 1.6, 3 * math.cos(a)), (0, a, 0), "body")
        p.part(f"flap{n}", (0, 0, 0), (.35, 0, 0), f"skirt{n}", ("nod", n, .7))
        p.box(f"flap{n}", (-2, 0, -.5), (4, 6, 1), WAVE[n % 3])
    p.part("head", (0, -10.4, -.4), (-.04, 0, 0), "body", ("look", 0, .8))
    p.box("head", (-3, -6, -3), (6, 6, 6), deep)
    p.box("head", (-3.4, -2.6, -3.6), (7, 3, 3), foam)
    for n in range(3):
        p.box("head", (-2 + n * 1.6, -1.6, -3.9), (1, 1, 1), deep)
    p.box("head", (-4, -7.4, -4), (8, 2, 8), WAVE[0])
    p.box("head", (-3, -9, -3), (6, 2, 6), WAVE[1])
    for s, side in sides():
        p.box("head", (s * 1.6 - 1, -4.4, -3.5), (2, 1, 1), eye)
        # Horns: two breakers about to fall
        for n in range(4):
            p.part(f"horn{n}_{side}", (s * 1.4, -7.6, -3.4) if n == 0 else (0, -2.6, 0), (0, 0, s * (.9 if n == 0 else -.38)), "head" if n == 0 else f"horn{n - 1}_{side}", ("nod", n + s, .3))
            p.box(f"horn{n}_{side}", (-1.5 + n * .3, -3, -.5), (3 - n // 2, 3, 1), foam if n > 1 else gold)
        for n in range(3):
            p.part(f"neck{n}_{side}", (s * 3.6, -5.6 + n * 1.8, .6), (0, 0, s * -(.75 - n * .15)), "head", ("nod", n + s, .4))
            p.box(f"neck{n}_{side}", (0 if s > 0 else -4, -.5, -3), (4, 2, 7), WAVE[n])
        p.part("arm_" + side, (s * 5.4, -9, 0), (-1 if s < 0 else -.4, 0, -s * .25), "body", ("arm", PI if s < 0 else 0, .7))
        p.box("arm_" + side, (-1.5, 0, -1.5), (3, 9, 3), deep)
        for n in range(3):
            p.part(f"pad{n}_{side}", (s * .6, -2 + n * 2.4, 0), (0, 0, s * -.35), "arm_" + side, ("nod", n + s, .5))
            p.box(f"pad{n}_{side}", (-2.5 + (s > 0), 0, -3), (4, 3, 6), WAVE[(n + 1) % 3])
        p.box("arm_" + side, (-2, 7, -2), (4, 3, 4), foam)
        p.part("leg_" + side, (s * 2.4, 14, 0), (0, 0, 0), None, ("leg", 0 if s < 0 else PI, 1))
        p.box("leg_" + side, (-1.5, 0, -1.5), (3, 8, 3), deep)
        p.box("leg_" + side, (-2, 3, -2.4), (4, 5, 2), WAVE[1])
        p.box("leg_" + side, (-2.5, 8, -3.5), (5, 2, 6), foam)
    p.part("sword", (0, 9, -.6), (1.3, 0, .15), "arm_r")
    p.box("sword", (-.5, -4, -.5), (1, 6, 1), deep)
    p.box("sword", (-1.5, -5, -1.5), (3, 1, 3), gold)
    for n in range(5):
        p.part(f"blade{n}", (0, -5, 0) if n == 0 else (0, -3.8, 0), (.09, 0, 0), "sword" if n == 0 else f"blade{n - 1}")
        p.box(f"blade{n}", (-.5, -4, -1), (1, 4, 2), M("c0f4ff", "ffffff", "70c8e8").glow("ffffff"))


@pal
def galewitch(p):
    skin, hair = M("e8d0c0", "fff0e4", "b89c90"), M("e8ecf4", "ffffff", "b0b8cc")
    hat, wind = M("343c68", "5868a0", "202848"), [M("8c9cc0", "c4d0ec", "606c90"), M("a8b4d4", "e0e8fc", "7884a8"), M("6c7ca8", "a0b0d8", "485480")]
    bolt, eye = M("ffe860", "ffffff").glow(), M("a0e8ff", "ffffff").glow()
    p.hover = 2
    p.part("body", (0, 8, 0), (.05, 0, 0), None, ("sway", 0, .6))
    p.box("body", (-3, -7, -2), (6, 7, 4), hat)
    p.box("body", (-3.4, -7.4, -2.4), (7, 2, 5), wind[1])
    # The dress is a storm: rings that turn at their own speed
    for n in range(6):
        r = (3.4, 4.6, 6.2, 6.6, 5, 2.8)[n]
        p.part(f"wind{n}", (.4 * math.sin(n * 1.8), -.4 + n * 2.7, .4 * math.cos(n * 1.8)), (.05 * (-1) ** n, 0, .05 * (-1) ** (n // 2)), "body")
        p.part(f"turn{n}", (0, 0, 0), (0, n, 0), f"wind{n}", ("spin_y", n, 1.2 + n * .35))
        long1 = math.ceil(2 * r * math.tan(PI / 6)) + 1
        for m in range(6):
            p.part(f"turn{n}_{m}", (0, 0, 0), (0, m * PI / 3, 0), f"turn{n}")
            p.box(f"turn{n}_{m}", (-long1 / 2, 0, r - 1.5), (long1, 3, 2), wind[(n + m // 2) % 3])
            if (n + m) % 5 == 0:
                p.box(f"turn{n}_{m}", (-.5, 0, r + .2), (1, 2, 1), bolt)
                p.box(f"turn{n}_{m}", (.3, 1.6, r + .2), (1, 2, 1), bolt)
        if n % 2:
            p.part(f"wisp{n}", (0, 1, 0), (0, n * 2, 0), f"turn{n}")
            p.box(f"wisp{n}", (0, 0, r + 1.4), (6, 1, 1), hair)
    p.part("head", (0, -7.4, 0), (0, 0, -.05), "body", ("look", 0, 1))
    p.box("head", (-3, -6, -3), (6, 6, 6), skin)
    for s, side in sides():
        p.box("head", (s * 1.6 - .5, -3.6, -3.3), (1, 2, 1), eye)
        p.box("head", (s * 1.6 - 1, -4.4, -3.3), (2, 1, 1), hat)
        for n in range(3):
            p.part(f"hair{n}_{side}", (s * 2.8, -5.4 + n, 1), (.7 - n * .1, s * .6, 0), "head", ("nod", n * .8 + s, 2))
            p.box(f"hair{n}_{side}", (-1, -1, 0), (2, 2, 9 - n), hair)
        p.part("arm_" + side, (s * 3.8, -6, 0), (-.8, 0, -s * (1.4 if s > 0 else .8)), "body", ("arm", PI if s < 0 else 0, .8))
        p.box("arm_" + side, (-1, 0, -1), (2, 7, 2), hat)
        p.box("arm_" + side, (-2, 3.6, -2), (4, 3, 4), wind[1])
        p.box("arm_" + side, (-1, 7, -1), (2, 2, 2), skin)
        p.part("orb_" + side, (0, 11, 0), (0, 0, 0), "arm_" + side, ("spin_y", s, 3))
        p.box("orb_" + side, (-1, -1, -1), (2, 2, 2), bolt)
        p.box("orb_" + side, (-2.5, -.5, -.5), (5, 1, 1), eye)
    p.box("head", (-1, -1.6, -3.3), (2, 1, 1), M("8c4c5c"))
    p.box("head", (-6, -6.6, -6), (12, 1, 12), hat)
    p.box("head", (-3.5, -8.6, -3.5), (7, 2, 7), hat)
    p.box("head", (-3.8, -7.4, -3.8), (8, 1, 8), bolt)
    for n in range(3):
        w = (5, 4, 2)[n]
        p.part(f"tip{n}", (0, -8.4, 0) if n == 0 else (0, -2.6, 0), (-.25, 0, .3), "head" if n == 0 else f"tip{n - 1}", ("nod", n, .9))
        p.box(f"tip{n}", (-w / 2, -3, -w / 2), (w, 3, w), hat)
    p.box("tip2", (-.5, -5, -.5), (1, 2, 1), bolt)


@pal
def shipwraith(p):
    plank, dark, rope = M("5c4c44", "84746a", "3c302c").stripes("443630", 1, 3).spots("5c7c6c", .06, 2), M("382c2c", "544444", "241c1c"), M("b8a078", "dcc8a0")
    sail, glow = M("a8b0b0", "d8e0dc", "747c80").spots("788484", .12, 2), M("70f0c0", "e0fff0").glow()
    # The front half of a ship stands up and is angry
    p.part("body", (0, 9, 1), (-.12, 0, .05), None, ("sway", 0, .4))
    for n in range(5):
        w, d = ((14, 11), (13, 11), (11, 10), (9, 8), (6, 6))[n]
        p.box("body", (-w / 2, -10 + n * 3.4, -d / 2), (w, 4, d), plank)
    for s, side in sides():
        p.box("body", (s * 7 - .5, -11.4, -5.6), (1, 2, 11), dark)
        for n in range(3):
            p.box("body", (s * (6.7 - n * .4) - .5, -6 + n * 3.2, -1), (1, 1, 2), glow)
    p.box("body", (-7, -11.4, 4.6), (14, 2, 1), dark)
    # The hole in the hull is its mouth
    p.box("body", (-4.5, -4, -5.8), (9, 5, 1), M("0c1414"))
    p.box("body", (-3.5, -2.6, -5.9), (7, 2, 1), glow)
    for n in range(4):
        p.part(f"tooth{n}", (-3.6 + n * 2.3, -4.4, -6), (0, 0, (n - 1.5) * .12), "body")
        p.box(f"tooth{n}", (-.5, 0, -.5), (1, 3 - n % 2, 1), plank)
        p.part(f"fang{n}", (-3 + n * 2, 1.4, -5.8), (0, 0, (n - 1.5) * -.15), "body")
        p.box(f"fang{n}", (-.5, -3 + n % 2, -.5), (1, 3 - n % 2, 1), plank)
    for s, side in sides():
        p.box("body", (s * 3.6 - 1.5, -8, -6), (3, 2, 1), M("0c1414"))
        p.box("body", (s * 3.6 - .5, -7.6, -6.3), (2, 1, 1), glow)
        p.part("brow_" + side, (s * 3.4, -8.6, -6), (0, 0, s * -.25), "body")
        p.box("brow_" + side, (-2.5, -1, -.8), (5, 1, 2), dark)
    # The mast still stands
    p.part("mast", (0, -10, 1), (.08, 0, -.08), "body", ("sway", 0, .5))
    p.box("mast", (-1, -17, -1), (2, 18, 2), dark)
    p.box("mast", (-7, -14.6, -.5), (14, 1, 1), dark)
    p.box("mast", (-2, -19, -2), (4, 2, 4), plank)
    for n in range(4):
        long1 = (8, 10, 7, 9)[n]
        p.part(f"sail{n}", (-5.2 + n * 3.5, -13.8, -.6), (-.1, 0, 0), "mast", ("nod", n * 1.1, 1.3))
        p.box(f"sail{n}", (-1.7, 0, -.5), (3, long1, 1), sail)
    p.part("lamp", (6.4, -13.6, 0), (0, 0, 0), "mast", ("dangle", 0, 1.2))
    p.box("lamp", (-.5, 0, -.5), (1, 3, 1), rope)
    p.box("lamp", (-1.5, 3, -1.5), (3, 3, 3), glow)
    for s, side in sides():
        # Arms out of masts, tied together with ropes
        p.part("arm_" + side, (s * 7.6, -7.6, 0), (-.5, 0, -s * .5), "body", ("arm", PI if s < 0 else 0, .5))
        p.box("arm_" + side, (-1.5, -1, -1.5), (3, 12, 3), dark)
        p.box("arm_" + side, (-2, 1, -2), (4, 2, 4), rope)
        p.box("arm_" + side, (-2, 9, -2), (4, 2, 4), rope)
        p.part("fore_" + side, (0, 10.4, 0), (-.8, 0, s * .3), "arm_" + side, ("nod", s, .6))
        p.box("fore_" + side, (-1.5, 0, -1.5), (3, 9, 3), plank)
        for n in range(3):
            p.part(f"claw{n}_{side}", ((n - 1) * 1.2, 8.6, 0), (-.25, 0, (1 - n) * .35), "fore_" + side, ("twitch", n, .6))
            p.box(f"claw{n}_{side}", (-.5, 0, -.5), (1, 5, 1), dark)
        p.part("leg_" + side, (s * 2.6, 15.4, 1), (0, 0, 0), None, ("leg", 0 if s < 0 else PI, .6))
        p.box("leg_" + side, (-1.5, 0, -1.5), (3, 8, 3), dark)
        p.box("leg_" + side, (-2, 3, -2), (4, 2, 4), rope)
        p.box("leg_" + side, (-2.5, 7, -3), (5, 2, 5), plank)
    # The figurehead, a broken bowsprit
    p.part("sprit", (0, -10, -5), (-.9, 0, 0), "body")
    p.box("sprit", (-1, -7, -1), (2, 8, 2), dark)
    p.box("sprit", (-1.5, -8, -1.5), (3, 2, 3), M(*GOLD))


@pal
def lightningjelly(p):
    p.hover = 9
    bell, rim, cloud = M("5c5cb0", "9898e8", "3c3c80").spots("b8b8ff", .08), M("8c8ce0", "d0d0ff", "5c5cac"), M("3c4060", "5c6488", "282c44")
    bolt, hot = M("ffe860", "ffffff", "f8b830").glow(), M("a0e8ff", "ffffff").glow()
    p.part("body", (0, 6, 0), (.05, 0, .04), None, ("pulse", 0, 1.6))
    for y, w in ((-8, 6), (-6, 10), (-4, 13)):
        p.box("body", (-w / 2, y, -w / 2), (w, 2, w), bell)
    # Below the edge of the bell one sees what is going on inside of it
    for n in range(8):
        a = n * PI / 4
        p.part(f"side{n}", (0, -2, 0), (0, a, 0), "body")
        p.box(f"side{n}", (-3, 0, 5.6), (6, 2, 1), rim if n % 2 else bell)
        p.part(f"frill{n}", (0, 2, 6.2), (.25, 0, 0), f"side{n}", ("nod", n * .8, 1))
        p.box(f"frill{n}", (-2.5, 0, -.5), (5, 2, 1), rim)
        p.box(f"frill{n}", (-.5, 2, -.5), (1, 1, 1), hot)
    p.part("storm", (0, .6, 0), (0, 0, 0), "body", ("spin_y", 0, .8))
    for n in range(5):
        a = n * 2 * PI / 5
        p.box("storm", (2.6 * math.sin(a) - 2, -2 + n % 2, 2.6 * math.cos(a) - 2), (4, 3, 4), cloud)
    p.box("storm", (-2.5, -2.4, -2.5), (5, 4, 5), cloud)
    for s, side in sides():
        p.box("body", (s * 2.8 - 1, -4, -6.9), (2, 2, 1), hot)
        p.box("body", (s * 2.8 - .5, -3.6, -7.1), (1, 1, 1), M("1c1c40"))
    # The arms are lightning that comes down again and again
    for n in range(6):
        a = n * PI / 3 + .3
        last = "body"
        for m in range(5):
            name = f"flash{n}_{m}"
            p.part(name, (3.4 * math.sin(a), 2, 3.4 * math.cos(a)) if m == 0 else (0, 2.8, 0), (0, a if m == 0 else 0, .55 if (m + n) % 2 else -.55), last, ("wave", n * 1.7 + m * .8, .8))
            p.box(name, (-.5, 0, -.5), (1, 3, 1) if m else (1, 3, 1), bolt if (n + m) % 3 else hot)
            last = name
    for n in range(4):
        a = n * PI / 2
        for m in range(4):
            p.part(f"veil{n}_{m}", (1.6 * math.sin(a), 2, 1.6 * math.cos(a)) if m == 0 else (0, 3.4, 0), (.05, a if m == 0 else 0, 0), "body" if m == 0 else f"veil{n}_{m - 1}", ("wave", n + m * .7, .9))
            w = 3 if m < 2 else 2
            p.box(f"veil{n}_{m}", (-w / 2, 0, -.5), (w, 4, 1), rim if m % 2 else bell)


@pal
def leviatide(p):
    foam, eye = M("ecfcff", "ffffff", "b0dcec"), M("fff080", "ffffff").glow()
    belly, deep = M("98e0e8", "e0ffff", "60a8c0"), M("143c5c", "28608c", "0c2438")
    # A dragon out of one long wave. It comes out of the ground and goes back in
    p.part("body", (0, 17, 4), (0, 0, 0), None, ("sway", 0, .3))
    # Swell around it
    for n in range(8):
        a = n * PI / 4
        p.part(f"swell{n}", (0, 5.4, 0), (0, a, 0), "body", ("sway", n, .4))
        p.box(f"swell{n}", (-4, -1 - n % 2, 6), (8, 3 + n % 2, 3), WAVE[n % 3])
        p.box(f"swell{n}", (-3, -2 - n % 2, 6.6), (6, 1, 2), foam)
    p.box("body", (-6, 4.4, -6), (12, 2, 12), WAVE[2])
    turns = (-.35, -.3, -.12, .12, .45, .55, .3)
    for n in range(7):
        w = (8, 8, 7, 7, 6, 6, 5)[n]
        name = f"neck{n}"
        p.part(name, (0, 6, 2) if n == 0 else (0, -3.6, 0), (turns[n], 0, .06 * (-1) ** n), "body" if n == 0 else f"neck{n - 1}", ("wave", n * .7, .45))
        p.box(name, (-w / 2, -4, -w / 2), (w, 5, w), WAVE[n % 3])
        p.box(name, (-w / 2 + 1, -4, -w / 2 - .5), (w - 2, 4, 1), belly)
        # A crest that is always just breaking
        p.part(f"crest{n}", (0, -2, w / 2), (-.5, 0, 0), name, ("nod", n, .9))
        p.box(f"crest{n}", (-1, -2, 0), (2, 4, 4), WAVE[(n + 1) % 3])
        p.box(f"crest{n}", (-1.5, -3, 3), (3, 3, 2), foam)
    p.part("head", (0, -3.6, 0), (-.95, 0, 0), "neck6", ("look", 0, .7))
    p.box("head", (-4, -5, -6), (8, 6, 8), WAVE[1])
    p.box("head", (-3, -3, -13), (6, 3, 8), WAVE[0])
    p.box("head", (-2.5, -3.6, -13.4), (5, 1, 3), foam)
    p.part("jaw", (0, .6, -4), (.4, 0, 0), "head", ("nod", 0, 1.4))
    p.box("jaw", (-2.5, 0, -8), (5, 2, 9), belly)
    p.box("jaw", (-2, -.4, -7.4), (4, 1, 7), deep)
    for s, side in sides():
        p.box("head", (s * 3.8 - .5, -3.6, -4), (1, 2, 2), eye)
        p.box("head", (s * 2.6 - 1, -5.4, -5), (2, 1, 4), foam)
        for n in range(3):
            p.box("head", (s * 2.4 - .5, -.4, -12.4 + n * 2.4), (1, 2 - n % 2, 1), foam)
        # Fins like open sails of water
        for n in range(4):
            p.part(f"fin{n}_{side}", (s * 3.6, -3, .6), (.15 * n, s * -.5, s * (-.9 + n * .5)), "head", ("nod", n + s, 1))
            p.box(f"fin{n}_{side}", (0 if s > 0 else -(9 - n), -1, -.5), (9 - n, 3, 1), WAVE[n % 3])
            p.box(f"fin{n}_{side}", (s * (9 - n) - (0 if s > 0 else 2), -1, -.5), (2, 2, 1), foam)
        p.part(f"horn0_{side}", (s * 2, -4.6, 0), (-1, 0, s * .3), "head")
        p.box(f"horn0_{side}", (-1, -5, -1), (2, 6, 2), foam)
        p.part(f"horn1_{side}", (0, -4.6, 0), (.5, 0, 0), f"horn0_{side}")
        p.box(f"horn1_{side}", (-.5, -5, -.5), (1, 5, 1), foam)
        for n in range(3):
            p.part(f"barb{n}_{side}", (s * 2.6, -1.4, -12) if n == 0 else (0, 0, 3.6), (.2, s * (.9 if n == 0 else -.3), 0), "head" if n == 0 else f"barb{n - 1}_{side}", ("wave", n + s, 1.6))
            p.box(f"barb{n}_{side}", (-.5, -.5, 0), (1, 1, 4), foam)
        # Two claws, the rest of it is still water
        p.part("arm_" + side, (s * 4, -1, 0), (-.9, 0, -s * .6), "neck2", ("arm", PI if s < 0 else 0, .7))
        p.box("arm_" + side, (-1.5, 0, -1.5), (3, 6, 3), WAVE[1])
        p.part("paw_" + side, (0, 5.6, 0), (-.7, 0, s * .4), "arm_" + side, ("nod", s, 1))
        p.box("paw_" + side, (-1.5, 0, -1.5), (3, 5, 3), WAVE[2])
        for n in range(3):
            p.box("paw_" + side, (-1.8 + n * 1.3, 4.6, -1.6), (1, 3, 1), foam)
    # The end of the tail comes up behind
    for n in range(4):
        w = 5 - n
        p.part(f"tail{n}", (0, 5, 9) if n == 0 else (0, 0, 3.6), (.5 + n * .18, .3, 0), "body" if n == 0 else f"tail{n - 1}", ("wave", n * .8, 1))
        p.box(f"tail{n}", (-w / 2, -w / 2, 0), (w, w, 4), WAVE[n % 3])
    for s, side in sides():
        p.part("fluke_" + side, (0, 0, 3), (0, s * .7, 0), "tail3", ("nod", s, 1))
        p.box("fluke_" + side, (-1.5, -.5, 0), (3, 1, 7), foam)
