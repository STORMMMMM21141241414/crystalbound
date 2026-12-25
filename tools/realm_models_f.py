"""Models of Twilight Reach, Frostglass Spires and Soulwillow Valley, see realm_models.py."""
import math

from pal_kit import Eyes, Mat
from pal_models import PI, biped, pal
from realm_models import sides

M = Mat


# ---- Twilight Reach ----
@pal
def shadetailor(p):
    p.hover = 3
    cloth, dark, gold = M("2c2438", "4c4060", "1a1424"), M("14101c", "2c2438"), M("e8a850", "ffd890", "a8702c")
    steel, light = M("b0b4cc", "e8ecff", "7c80a0"), M("ffa850", "fff0b0").glow()
    p.part("body", (0, 12, 0), (.12, 0, 0), None, ("sway", 0, .4))
    p.box("body", (-3, -8, -2), (6, 9, 4), cloth)
    p.box("body", (-1, -8, -2.4), (2, 9, 1), gold)
    for n, w in enumerate((8, 7, 5, 3)):
        name = f"coat{n}"
        p.part(name, (0, 1, 0) if n == 0 else (0, 3.4, 0), (.12, 0, 0), "body" if n == 0 else f"coat{n - 1}", ("wave", n, 1))
        p.box(name, (-w / 2, 0, -w / 2 + .5), (w, 4, max(2, w - 1)), dark if n % 2 else cloth)
    # A measuring tape around its neck
    p.box("body", (-3.6, -9, -2.6), (7, 1, 5), M("f0dc90", "fff4c0").stripes("a83c48", 0, 2))
    for s, side in sides():
        p.part("tape_" + side, (s * 2.6, -8.4, -2.8), (-.1, 0, s * .06), "body", ("nod", s, 1.2))
        p.box("tape_" + side, (-.5, 0, -.5), (1, 9 + s * 2, 1), M("f0dc90", "fff4c0").stripes("a83c48", 1, 2))
    p.part("head", (0, -9, 0), (-.1, 0, 0), "body", ("look", 0, .9))
    p.box("head", (-2.5, -7, -2.5), (5, 7, 5), M("d8ccd8", "f4ecf4", "a494ac"), Eyes(2, 1, "ff9c40", (1, 1), "ff9c40", mouth="50344c"))
    p.box("head", (-3.6, -8, -3.6), (7, 1, 7), dark)
    p.box("head", (-2, -13, -2), (4, 5, 4), dark)
    p.box("head", (-2.2, -9.4, -2.2), (4, 1, 4), gold)
    p.box("head", (1.4, -14.4, -1), (1, 5, 1), steel)
    p.box("head", (.9, -15.4, -1.4), (2, 2, 2), M("c83c50", "f07888"))
    for s, side in sides():
        # Scissors instead of hands
        p.part("arm_" + side, (s * 3.8, -7, 0), (-.9 if s < 0 else -.5, 0, -s * .55), "body", ("arm", PI if s < 0 else 0, .7))
        p.box("arm_" + side, (-1, -1, -1), (2, 8, 2), cloth)
        p.box("arm_" + side, (-1.5, 6, -1.5), (3, 2, 3), gold)
        p.part("fore_" + side, (0, 7.4, 0), (-.7, 0, 0), "arm_" + side)
        p.box("fore_" + side, (-.5, 0, -.5), (1, 6, 1), dark)
        for t, tag in sides():
            p.part(f"blade{tag}_{side}", (0, 6, 0), (0, 0, t * .3), "fore_" + side, ("twitch", t * 1.57, 3.5))
            p.box(f"blade{tag}_{side}", (t * 1.4 - .5, -4, -.5), (1, 3, 1), gold)
            p.box(f"blade{tag}_{side}", (t * .8 - .5, -4.6, -.5), (1, 1, 1), gold)
            p.box(f"blade{tag}_{side}", (-1, -1, -.5), (2, 9, 1), steel)
            p.box(f"blade{tag}_{side}", (-.5 - t * .4, 8, -.5), (1, 3, 1), steel)
    # The shadow it is cutting off
    p.part("shadow", (6, 4, 4), (.3, -.4, .5), "body", ("sway", 2, 1.4))
    p.box("shadow", (-3, -6, 0), (6, 8, 1), M("100c18", "181020"))
    p.box("shadow", (-2, -10, 0), (4, 4, 1), M("100c18", "181020"))
    p.box("shadow", (-1.4, -8.6, -.2), (1, 1, 1), light)
    p.box("shadow", (.6, -8.6, -.2), (1, 1, 1), light)
    for n in range(4):
        p.part(f"scrap{n}", (-2.6 + n * 1.7, 2, .5), (0, 0, .1), "shadow", ("twitch", n, 2))
        p.box(f"scrap{n}", (-.5, 0, -.5), (1, 3 + n % 2 * 2, 1), M("100c18", "181020"))


@pal
def halfsun(p):
    p.hover = 6
    face, rim = M("ffa040", "ffd070", "e06c28").low("f0602c", 2), M("ffe078", "fffad0", "f0a030").glow("ffe078")
    dusk, skin = M("6c3c78", "a060a0", "442450"), M("d85030", "f87c48")
    p.part("body", (0, 17, 0), (-.08, 0, 0), None, ("nod", 0, .8))
    # Half a disc out of steps
    for y, w in ((-2, 18), (-4, 18), (-6, 17), (-8, 15), (-10, 12), (-11, 8)):
        p.box("body", (-w / 2, y, -2), (w, 2 if y > -11 else 1, 4), face)
    p.box("body", (-10, 0, -3), (20, 2, 6), M("402848", "6c4878").high("ff9c50", 1))
    for n in range(9):
        a = -PI / 2 + n * PI / 8
        p.part(f"ray{n}", (9.4 * math.sin(a), -1 - 9.6 * math.cos(a), 0), (0, 0, a), "body", ("pulse", n * .8, 2))
        long1 = 6 if n % 2 == 0 else 4
        p.box(f"ray{n}", (-1.5, -long1 + 1, -1), (3, long1, 2), rim)
        p.box(f"ray{n}", (-.5, -long1 - 1, -.5), (1, 2, 1), rim)
    # A face that has seen many evenings
    for s, side in sides():
        p.box("body", (s * 3.6 - 1.5, -6, -2.6), (3, 2, 1), M("fff4d0", "ffffff"))
        p.box("body", (s * 3.4 - .5, -5, -3), (1, 1, 1), M("502038"))
        p.part("lid_" + side, (s * 3.6, -6, -2.6), (0, 0, s * .2), "body")
        p.box("lid_" + side, (-2, -1, -.6), (4, 1, 1), skin)
        p.box("body", (s * 5.4 - 1, -3, -2.4), (2, 1, 1), M("f04838"))
        # Small hands on which it rests its chin
        p.part("arm_" + side, (s * 8.6, 1.4, -1), (-1.2, s * .8, 0), "body", ("arm", PI if s < 0 else 0, .4))
        p.box("arm_" + side, (-1, 0, -1), (2, 6, 2), dusk)
        p.box("arm_" + side, (-1.5, 5, -1.5), (3, 3, 3), M("ffc060", "ffe0a0"))
    p.box("body", (-1, -4.4, -3.2), (2, 2, 2), skin)
    p.box("body", (-1.5, -1.6, -2.6), (3, 1, 1), M("702838"))
    # Evening clouds below it
    for n, (x, z, w) in enumerate(((-6, 0, 9), (4, 1, 10), (-1, -2, 8), (0, 3, 12))):
        p.part(f"cloud{n}", (x, 3 + n % 2, z), (0, 0, 0), "body", ("pulse", n * 1.6, 1.4))
        p.box(f"cloud{n}", (-w / 2, -1, -2.5), (w, 2 + n % 2, 5), M("b06ca0", "f0a8b8", "6c4484"))


@pal
def longshade(p):
    skin, inner, eye = M("241c34", "3c3054", "120c1c"), M("40305c", "5c4880"), M("ffb060", "fff4c0").glow()
    # It still lies on the ground with its legs
    for n, (z, w) in enumerate(((10, 6), (5.4, 8), (1, 9))):
        p.part(f"flat{n}", (0, 23.4, z), (0, (.12, -.1, .06)[n], 0), None, ("sway", n, .6))
        p.box(f"flat{n}", (-w / 2, -.5, -.6), (w, 1, 6), skin)
    for s, side in sides():
        p.part("foot_" + side, (s * 2, 0, 5), (0, s * .2, 0), "flat0", ("sway", s, .8))
        p.box("foot_" + side, (-1, -.5, 0), (2, 1, 8), skin)
        p.box("foot_" + side, (-1.5 if s > 0 else -1.5, -.5, 7.4), (3, 1, 3), skin)
    p.part("hip", (0, 23, 1.4), (-.75, 0, 0), None, ("nod", 0, .5))
    p.box("hip", (-4, -8, -.5), (8, 9, 1), skin)
    p.part("body", (0, -7.6, 0), (.5, 0, 0), "hip", ("nod", 1, .7))
    p.box("body", (-3.5, -9, -.5), (7, 10, 1), skin)
    p.box("body", (-2.5, -8, -.8), (5, 7, 1), inner)
    p.part("chest", (0, -8.6, 0), (.45, 0, 0), "body", ("nod", 2, .8))
    p.box("chest", (-5, -5, -.5), (10, 6, 1), skin)
    p.part("head", (0, -5, 0), (.3, 0, .1), "chest", ("look", 0, 1))
    p.box("head", (-1, -2, -.5), (2, 3, 1), skin)
    p.box("head", (-3, -9, -.5), (6, 7, 1), skin)
    p.box("head", (-4, -9.6, -.7), (8, 1, 2), skin)
    p.box("head", (-2.5, -13, -.6), (5, 4, 1), skin)
    p.box("head", (-2, -6.6, -.9), (1, 2, 1), eye)
    p.box("head", (1, -6.6, -.9), (1, 2, 1), eye)
    for n in range(4):
        p.box("head", (-2 + n, -3.6 + (.4 if n in (1, 2) else 0), -.8), (1, 1, 1), eye)
    for s, side in sides():
        p.part("arm_" + side, (s * 4.8, -4, 0), (-.8 - (s > 0) * .3, 0, -s * .5), "chest", ("arm", PI if s < 0 else 0, .9))
        p.box("arm_" + side, (-1, 0, -.5), (2, 10, 1), skin)
        p.part("fore_" + side, (0, 9.6, 0), (-.8, 0, s * .4), "arm_" + side)
        p.box("fore_" + side, (-1, 0, -.5), (2, 8, 1), skin)
        for n in range(4):
            p.part(f"claw{n}_{side}", (-1.5 + n, 7.6, 0), (-.2, 0, (1.5 - n) * .24), "fore_" + side, ("twitch", n, 2))
            p.box(f"claw{n}_{side}", (-.5, 0, -.5), (1, 5 + (n in (1, 2)), 1), skin)
    for n in range(5):
        p.part(f"torn{n}", (-3 + n * 1.5, 0, .6), (.6, 0, 0), "body", ("nod", n, 2))
        p.box(f"torn{n}", (-.5, 0, 0), (1, 5 + n * 2 % 3, 1), skin)


@pal
def duskmare(p):
    coat, hoof = M("2c2440", "4c4068", "1a142c").spots("6c5c98", .04), M("e89850", "ffd090", "a85c28")
    mane = [M("ff7838", "ffb068").glow("ff7838"), M("f0486c", "ff88a0").glow("f0486c"), M("a040a0", "d078d0"), M("ffc860", "ffeeb0").glow("ffc860")]
    p.part("body", (0, 11, 0), anim=("nod", 0, .25))
    p.box("body", (-3.5, -4, -10), (7, 8, 20), coat)
    p.box("body", (-4, -4.4, -10.4), (8, 8, 6), coat)
    p.box("body", (-4, -4.4, 5), (8, 7, 5), coat)
    for n, z in enumerate((-8, 0, 8)):
        for s, side in sides():
            p.part(f"leg{n}_{side}", (s * 2.6, 14, z), (0, 0, 0), None, ("leg", n * 2.1 + (0 if s < 0 else PI), .9))
            p.box(f"leg{n}_{side}", (-1.5, -1, -1.5), (3, 5, 3), coat)
            p.box(f"leg{n}_{side}", (-1, 4, -1), (2, 4, 2), coat)
            p.box(f"leg{n}_{side}", (-1.5, 8, -1.5), (3, 2, 3), hoof)
            p.box(f"leg{n}_{side}", (-.5, 5.4, .8), (1, 2, 2), mane[n])
    p.part("neck", (0, 9, -9), (.55, 0, 0), None, ("nod", 1, .6))
    p.box("neck", (-2, -10, -2.5), (4, 12, 5), coat)
    p.part("head", (0, -9, -1), (-.2, 0, 0), "neck", ("look", 0, .7))
    p.box("head", (-2.5, -4, -3.5), (5, 5, 6), coat)
    p.box("head", (-2, -2.6, -9), (4, 4, 6), coat)
    p.box("head", (-1.6, -2, -9.4), (3, 3, 1), M("1a142c"))
    p.box("head", (-.5, -4.6, -3.8), (1, 5, 1), M("ffc860", "ffeeb0").glow())
    for s, side in sides():
        p.box("head", (s * 2.2 - .5, -2.6, -3), (1, 2, 2), M("ffc860", "ffffff").glow())
        p.box("head", (s * 1.6 - .5, -7, 0), (1, 3, 2), coat)
    # Evening red instead of hair
    for n in range(7):
        p.part(f"mane{n}", (0, -12.4 + n * 2, 1.6), (-.7 - n * .04, 0, (n % 3 - 1) * .3), "neck", ("nod", n * .8, 2))
        p.box(f"mane{n}", (-1, -1, 0), (2, 3, 6 + n % 2 * 2), mane[n % 4])
        p.part(f"wisp{n}", (0, 0, 5.4 + n % 2 * 2), (.4, 0, 0), f"mane{n}", ("nod", n * .8 + 1, 2.4))
        p.box(f"wisp{n}", (-.5, -.5, 0), (1, 2, 5), mane[(n + 1) % 4])
    for n in range(5):
        name = f"tail{n}"
        p.part(name, (0, 8, 9.6) if n == 0 else (0, 0, 4), (-.6 if n == 0 else .16, 0, 0), None if n == 0 else f"tail{n - 1}", ("wave", n * .8, 1.6))
        w = (2, 3, 4, 3, 2)[n]
        p.box(name, (-w / 2, -w / 2, 0), (w, w, 5), mane[(n + 1) % 4])


@pal
def eclipsar(p):
    p.hover = 7
    night, silver = M("2c2c4c", "50507c", "18182c").spots("70709c", .1, 2), M("d8dcf0", "ffffff", "9ca0c4")
    gold, sun, chain = M("e8b048", "ffe898", "a87424"), M("ffb038", "fff0a0", "f07828").glow(), M("c0a068", "f0d898")
    robe = M("40305c", "684c88", "241a3c")
    p.part("body", (0, 8, 0), anim=("sway", 0, .4))
    # The moon itself: a round face, one side of it always lit
    for y, w, d in ((-9, 8, 6), (-8, 12, 9), (-6, 15, 11), (4, 12, 9), (6, 8, 6)):
        p.box("body", (-w / 2, y, -d / 2), (w, 2 if abs(y) != 6 or y > 0 else 10, d), night)
    for y, h, x, w in ((-8, 2, -6.4, 4), (-6, 10, -8, 5), (4, 2, -6.4, 4)):
        p.box("body", (x, y, -6), (w, h, 11), silver)
    p.box("body", (-4.6, -7, -5.8), (2, 2, 1), silver)
    p.box("body", (-4.6, 3, -5.8), (2, 2, 1), silver)
    for x in (-1.6, 3):
        p.box("body", (x, -3, -6), (2, 2, 1), M("ffd070", "ffffff").glow())
        p.box("body", (x - .6, -4, -6.2), (3, 1, 1), night)
    p.box("body", (-.6, .8, -6), (3, 1, 1), M("0c0c18"))
    # The crown, a corona in gold
    p.box("body", (-6, -11, -5), (12, 2, 10), gold)
    for n in range(7):
        a = (n - 3) * .5
        p.part(f"spike{n}", (6 * math.sin(a), -10.6, -5 * math.cos(a) + 1), (.12, 0, a * .35), "body", ("pulse", n, 1))
        long1 = 9 - abs(n - 3) * 2
        p.box(f"spike{n}", (-1, -long1, -.5), (2, long1, 1), gold)
        p.box(f"spike{n}", (-.5, -long1 - 2, -.5), (1, 2, 1), sun)
    # A cloak that ends in the night
    for n in range(8):
        a = n * 2 * PI / 8 + .4
        x, z = 4.6 * math.sin(a), 3.4 * math.cos(a)
        p.part(f"cloak{n}", (x, 7, z), (math.cos(a) * .3, 0, -math.sin(a) * .3), "body", ("nod", n * .8, 1.2))
        p.box(f"cloak{n}", (-2, -1, -1), (4, 7, 2), robe)
        p.part(f"cloak{n}b", (0, 5.4, 0), (-math.cos(a) * .2, 0, math.sin(a) * .2), f"cloak{n}", ("nod", n * .8 + 1, 1.6))
        p.box(f"cloak{n}b", (-1.5, 0, -.5), (3, 5 + n % 3, 1), M("241a3c", "40305c").low("ff9850", 1))
    for s, side in sides():
        p.part("arm_" + side, (s * 8, 2, 0), (-1 if s > 0 else -.3, 0, -s * .3), "body", ("arm", PI if s < 0 else 0, .5))
        p.box("arm_" + side, (-2, -1, -2), (4, 8, 4), robe)
        p.box("arm_" + side, (-2.5, 6, -2.5), (5, 2, 5), gold)
        p.box("arm_" + side, (-1.5, 8, -1.5), (3, 3, 3), silver)
    last = "arm_l"
    for n in range(6):
        p.part(f"link{n}", (0, 10, 0) if n == 0 else (0, 2.6, 0), (.5 if n == 0 else -.1, 0, -.35 if n == 0 else -.1), last, ("dangle", n * .5, .8))
        p.box(f"link{n}", (-1 if n % 2 else -.5, 0, -.5 if n % 2 else -1), (2 if n % 2 else 1, 3, 1 if n % 2 else 2), chain)
        last = f"link{n}"
    p.part("sun", (0, 6.6, 0), (0, 0, 0), last, ("spin_y", 0, .8))
    p.box("sun", (-3, -4, -3), (6, 8, 6), sun)
    p.box("sun", (-4, -3, -3), (8, 6, 6), sun)
    p.box("sun", (-3, -3, -4), (6, 6, 8), sun)
    for n in range(6):
        a = n * PI / 3
        p.part(f"flare{n}", (0, 0, 0), (0, a, 0), "sun")
        p.box(f"flare{n}", (-.5, -1.5, 4), (1, 3, 3), M("ff8838", "ffd070").glow())


# ---- Frostglass Spires ----
ICE = ("a8dcf0", "ecfcff", "70b4d8")


@pal
def glasswyrmling(p):
    p.hover = 6
    glass, lead = M(*ICE).outer("e8fcff", 1), M("405878", "6c88a8", "2c3c54")
    panes = [M("7cc4ec", "b8e8ff"), M("a898ec", "d8ccff"), M("80e0d8", "c8fff8")]
    snow, eye = M("ffffff", "ffffff", "d8ecf8").glow(), M("fff0a0", "ffffff").glow()
    p.part("body", (0, 13, 0), (-.25, 0, 0), None, ("nod", 0, .5))
    p.box("body", (-3.5, -4, -6), (7, 8, 11), glass)
    # Lead between the panes, and the storm behind them
    for z in (-4.6, -.6, 3.4):
        p.box("body", (-4, -4.4, z), (8, 9, 1), lead)
    p.box("body", (-.5, -4.6, -6), (1, 9, 11), lead)
    p.part("storm", (0, 1, -1), (0, 0, 0), "body", ("spin_y", 0, 2))
    for n, (x, y, z) in enumerate(((-3.8, -1, 1), (3, 1, -2), (0, -2, 3.4), (1, 2, -4), (-2, 0, -3.6), (2.6, -2, 2))):
        p.box("storm", (x, y, z), (1, 1, 1), snow)
    p.part("neck", (0, -2, -6), (.35, 0, 0), "body", ("nod", 1, .8))
    p.box("neck", (-1.5, -6, -1.5), (3, 7, 3), glass)
    p.box("neck", (-2, -3, -2), (4, 1, 4), lead)
    p.part("head", (0, -6, 0), (-.05, 0, 0), "neck", ("look", 0, .9))
    p.box("head", (-2.5, -4, -4), (5, 5, 6), glass)
    p.box("head", (-1.5, -2, -8), (3, 3, 4), panes[0])
    p.box("head", (-2, -4.6, -4.4), (4, 1, 6), lead)
    for s, side in sides():
        p.box("head", (s * 2.4 - .5, -2.6, -3), (1, 2, 2), eye)
        p.part("horn_" + side, (s * 1.6, -4, 1), (-.8, 0, s * .3), "head")
        p.box("horn_" + side, (-.5, -6, -.5), (1, 6, 1), panes[1])
        # Wings like church windows
        p.part("wing_" + side, (s * 3, -3, -3), (0, s * -.15, s * -.35), "body", ("flap", 0 if s < 0 else PI, .9))
        p.box("wing_" + side, (-9 if s < 0 else 0, -.7, -1), (9, 1, 1), lead)
        for n in range(3):
            p.box("wing_" + side, (-(n + 1) * 3 if s < 0 else n * 3, -.5, 0), (3, 1, 9 - n), panes[n])
            p.box("wing_" + side, (-(n + 1) * 3 - .4 if s < 0 else (n + 1) * 3 - .6, -.8, 0), (1, 1, 9 - n), lead)
        p.part("tip_" + side, (s * 9, 0, 0), (0, s * -.25, s * .35), "wing_" + side, ("flap", .8 if s < 0 else PI + .8, .9))
        for n in range(3):
            p.box("tip_" + side, (-(n + 1) * 2.6 if s < 0 else n * 2.6, -.5, 0), (3, 1, 6 - n * 2), panes[(n + 1) % 3])
        p.box("tip_" + side, (-8 if s < 0 else 0, -.7, -1), (8, 1, 1), lead)
        for n, z in enumerate((-4, 3)):
            p.part(f"leg{n}_{side}", (s * 2.6, 3.4, z), (.5, 0, -s * .15), "body", ("dangle", n + s, 1))
            p.box(f"leg{n}_{side}", (-1, 0, -1), (2, 4, 2), glass)
            p.box(f"leg{n}_{side}", (-1, 4, -2), (2, 1, 3), lead)
    for n in range(5):
        w = (4, 3, 3, 2, 1)[n]
        p.part(f"tail{n}", (0, 0, 4.6) if n == 0 else (0, 0, 4), (.12, 0, 0), "body" if n == 0 else f"tail{n - 1}", ("wave", n * .8, 1.2))
        p.box(f"tail{n}", (-w / 2, -w / 2, 0), (w, w, 4), panes[n % 3] if n % 2 else glass)
        p.box(f"tail{n}", (-.5, -w / 2 - 2, 1), (1, 2, 2), panes[1])
    p.box("tail4", (-2.5, -.5, 3), (5, 1, 4), panes[0])


@pal
def frozen_hussar(p):
    ice, coat = M("88c0dc", "d0f0ff", "548cb4").spots("e8faff", .1), M("5c7894", "8ca8c0", "3c5470").low("a8dcf0", 2)
    red, gold, pale = M("88384c", "b85c70", "5c2434"), M("d8b870", "f8e8b0"), M("a8c4d4", "dcecf4")
    eye = M("c0ffff", "ffffff").glow()
    p.part("body", (0, 12, 0), anim=("nod", 0, .3))
    p.box("body", (-3.5, -4, -8), (7, 8, 16), coat)
    p.box("body", (-4, -4.6, -8.6), (8, 7, 6), coat)
    p.box("body", (-5, -4.6, -1), (10, 7, 7), red)
    p.box("body", (-5.2, 1.6, -1.2), (10, 1, 7), gold)
    # Icicles hang from its belly, its legs are lumps of ice
    for n in range(6):
        p.box("body", (-2.6 + n % 2 * 4, 3.6, -6 + n * 2), (1, 2 + n % 3, 1), M(*ICE))
    for n, (z, f) in enumerate(((-5.4, 0), (5.4, PI))):
        for s, side in sides():
            p.part(f"leg{n}_{side}", (s * 2.6, 15, z), (0, 0, 0), None, ("leg", f + (0 if s < 0 else PI), .9))
            p.box(f"leg{n}_{side}", (-1.5, -1, -1.5), (3, 6, 3), coat)
            p.box(f"leg{n}_{side}", (-2, 4, -2), (4, 5, 4), ice)
            p.box(f"leg{n}_{side}", (-2.4, 7, -.6), (1, 2, 1), M(*ICE))
    p.part("neck", (0, 10, -7), (.6, 0, 0), None, ("nod", 1, .6))
    p.box("neck", (-2, -8, -2), (4, 10, 5), coat)
    p.part("head", (0, -7, -1), (-.15, 0, 0), "neck", ("look", 0, .6))
    p.box("head", (-2.5, -4, -3), (5, 5, 6), coat)
    p.box("head", (-2, -2.4, -8), (4, 4, 5), ice)
    p.box("head", (-2.4, -1, -5), (5, 1, 1), gold)
    for s, side in sides():
        p.box("head", (s * 2.2 - .5, -2.6, -2.4), (1, 2, 2), eye)
        p.box("head", (s * 1.6 - .5, -7, .6), (1, 3, 2), coat)
    for n in range(5):
        p.part(f"mane{n}", (0, -9 + n * 2.2, 2.6), (-.5, 0, 0), "neck")
        p.box(f"mane{n}", (-.5, -1, 0), (1, 2, 5 - n % 2 * 2), M(*ICE))
    for n in range(3):
        p.part(f"tail{n}", (0, 9.6, 7.6) if n == 0 else (0, 0, 3.6), (-.7 if n == 0 else -.1, 0, 0), None if n == 0 else f"tail{n - 1}", ("wave", n, .6))
        p.box(f"tail{n}", (-1.5 + n * .5, -1, 0), (3 - n, 2, 4), ice)
    # Who rides it can no longer get off
    p.part("rider", (0, -4, 1.4), (.06, 0, 0), "body", ("nod", 2, .3))
    p.box("rider", (-3.6, -1, -3), (7, 2, 6), ice)
    p.box("rider", (-3, -10, -2), (6, 10, 4), red)
    for y in (-9, -7, -5, -3):
        p.box("rider", (-2.5, y, -2.4), (5, 1, 1), gold)
    p.part("helm", (0, -10, 0), (0, 0, 0), "rider", ("look", 0, .8))
    p.box("helm", (-2.5, -5, -2.5), (5, 5, 5), pale, Eyes(1, 1, "c0ffff", (1, 1), "c0ffff"))
    p.box("helm", (-1.6, -2, -3), (3, 1, 1), M("ffffff"))
    p.box("helm", (-3, -9, -3), (6, 5, 6), M("2c3c54", "4c6484").low("d8b870", 1))
    p.part("plume", (1, -9, -1), (-.3, 0, .15), "helm", ("nod", 1, 1.4))
    p.box("plume", (-1, -6, -1), (2, 7, 2), M("f4f8ff", "ffffff", "b8d0e8"))
    for s, side in sides():
        p.box("rider", (s * 3.8 - 1, 0, -3), (2, 6, 3), M("3c5470", "5c7894"))
        p.part("arm_" + side, (s * 4, -8.6, 0), (-2.2 if s < 0 else -.7, 0, s * -.2), "rider", ("arm", PI if s < 0 else 0, .5))
        p.box("arm_" + side, (-1.5, -1, -1.5), (3, 7, 3), red)
        p.box("arm_" + side, (-1, 6, -1), (2, 2, 2), pale)
    p.part("sabre", (0, 7.4, 0), (1.9, 0, 0), "arm_r")
    p.box("sabre", (-.5, -13, -.5), (1, 13, 2), M(*ICE))
    p.box("sabre", (-.5, -15, .4), (1, 3, 1), M(*ICE))
    p.box("sabre", (-1.5, 0, -1.5), (3, 1, 4), gold)
    # The block of ice that holds his cape
    p.part("cape", (0, -9, 2), (.55, 0, 0), "rider")
    p.box("cape", (-4, 0, 0), (8, 10, 1), M("4c6c90", "7ca0c0"))
    for n in range(4):
        p.box("cape", (-3.6 + n * 2, 9, 0), (1, 2 + n % 2 * 2, 1), M(*ICE))


@pal
def chandelierm(p):
    p.hover = 8
    ice, gold = M(*ICE), M("8cacd0", "c8e4ff", "5c80ac")
    flame, bolt = M("a0f0ff", "ffffff", "60c8ff").glow(), M("fff080", "ffffff").glow()
    # A worm of crystal rings, a candle on every arm
    last = None
    for n in range(6):
        w = (6, 7, 8, 7, 6, 4)[n]
        name = f"seg{n}"
        p.part(name, (0, 11, -11) if n == 0 else (0, 0, 4.6), (.05, (.18 if n % 2 else -.18) if n else 0, 0), last, ("wave", n * .8, .8))
        p.box(name, (-w / 2, -w / 2, 0), (w, w, 3), ice)
        p.box(name, (-w / 2 + 1, -w / 2 + 1, 3), (w - 2, w - 2, 2), gold)
        last = name
        if n == 5:
            break
        for s, side in sides():
            arm = f"arm{n}_{side}"
            p.part(arm, (s * w / 2, 0, 1.5), (0, 0, s * -.35), name, ("twitch", n + s, 1.6))
            p.box(arm, (-5 if s < 0 else 0, -.5, -.5), (5, 1, 1), gold)
            p.part(arm + "b", (s * 4.6, 0, 0), (0, 0, s * .35), arm)
            p.box(arm + "b", (-1.5, -2, -1.5), (3, 1, 3), gold)
            p.box(arm + "b", (-1, -5 - n % 2, -1), (2, 3 + n % 2, 2), M("f0faff", "ffffff", "c0dcf0"))
            p.part(arm + "f", (0, -5 - n % 2, 0), (0, 0, 0), arm + "b", ("pulse", n * 1.7 + s, 4))
            p.box(arm + "f", (-.5, -3, -.5), (1, 3, 1), flame if n % 2 else bolt)
            p.box(arm + "f", (-1, -2, -1), (2, 2, 2), flame if n % 2 else bolt)
            p.part(arm + "d", (0, 0, 0), (0, 0, 0), arm + "b", ("dangle", n + s, 1.4))
            p.box(arm + "d", (-.5, -.6, -.5), (1, 3, 1), ice)
            p.box(arm + "d", (-1, 2, -1), (2, 3, 2), ice)
            p.box(arm + "d", (-.5, 5, -.5), (1, 1, 1), ice)
        p.part(f"drop{n}", (0, w / 2 - .5, 1.5), (0, 0, 0), name, ("dangle", n * 1.3, 1))
        p.box(f"drop{n}", (-1.5, 0, -1.5), (3, 3, 3), ice)
        p.box(f"drop{n}", (-.5, 3, -.5), (1, 3, 1), ice)
    p.part("head", (0, 0, 0), (0, 0, 0), "seg0", ("look", 0, .7))
    p.box("head", (-3.5, -3.5, -5), (7, 7, 5), ice)
    p.box("head", (-4, -4, -2), (8, 8, 1), gold)
    for x, y in ((-3, -2), (2, -2), (-2, 0), (1, 0)):
        p.box("head", (x, y, -5.4), (1, 1, 1), bolt)
    for s, side in sides():
        p.part("jaw_" + side, (s * 1.6, 2.6, -5), (0, s * .3, 0), "head", ("sway", s * 1.57, 1.6))
        p.box("jaw_" + side, (-.5, -.5, -4), (1, 1, 4), gold)
        p.part("feeler_" + side, (s * 1.6, -3.4, -4), (-.6, 0, s * .5), "head", ("twitch", s, 2))
        p.box("feeler_" + side, (-.5, -6, -.5), (1, 6, 1), gold)
        p.box("feeler_" + side, (-1, -8, -1), (2, 2, 2), bolt)
    for k in range(3):
        p.part(f"spine{k}", (0, 0, 3), (.2 * k, (k - 1) * .5, 0), "seg5")
        p.box(f"spine{k}", (-.5, -.5, 0), (1, 1, 6), ice)


@pal
def winterwidow(p):
    skin, dark = M("b8d4e8", "e4f4ff", "84a8c8"), M("2c4464", "4c6c94", "1c2c48")
    lace, eye = M("e8f6ff", "ffffff", "b4d4e8"), M("80e8ff", "ffffff").glow()
    p.part("belly", (0, 14, 6), (.25, 0, 0), None, ("nod", 1, .6))
    p.box("belly", (-5, -5, 0), (10, 9, 11), dark)
    p.box("belly", (-4, -6, 1), (8, 11, 9), dark)
    for n, z in enumerate((1.6, 4.4, 7.2)):
        p.box("belly", (-3 + n * .5, -6.4, z), (6 - n, 1, 1), lace)
        p.box("belly", (-.5, -8 + n * .4, z), (1, 3, 1), M(*ICE))
    p.box("belly", (-1, -1, 10.6), (2, 2, 2), lace)
    p.part("base", (0, 14.6, 0), anim=("nod", 0, .3))
    p.box("base", (-4, -3, -4), (8, 6, 10), dark)
    for n, z in enumerate((-3, -.6, 1.8, 4.2)):
        for s, side in sides():
            p.part(f"leg{n}_{side}", (s * 3.6, 14, z), (0, s * (1.5 - n) * .4, s * -.7), None, ("scuttle", n * 1.7 + (0 if s < 0 else PI), 1))
            p.box(f"leg{n}_{side}", (-9 if s < 0 else 0, -1, -1), (9, 2, 2), dark)
            p.part(f"shin{n}_{side}", (s * 8.6, 0, 0), (0, 0, s * 1.65), f"leg{n}_{side}")
            p.box(f"shin{n}_{side}", (-15 if s < 0 else 0, -.5, -.5), (15, 1, 1), M(*ICE))
            p.box(f"shin{n}_{side}", (-1.5 if s < 0 else -.5, -1, -1), (2, 2, 2), lace)
    # The woman in front, in a dress of hoarfrost
    p.part("body", (0, 12.4, -2.4), (.08, 0, 0), None, ("sway", 0, .4))
    p.box("body", (-3, -4, -2), (6, 5, 4), lace)
    p.box("body", (-2.5, -10, -1.5), (5, 6, 3), lace)
    p.box("body", (-3, -11, -2), (6, 2, 4), skin)
    p.box("body", (-1, -9, -1.8), (2, 5, 1), M("80b8dc"))
    p.part("head", (0, -11, 0), (0, 0, 0), "body", ("look", 0, .9))
    p.box("head", (-2.5, -6, -2.5), (5, 6, 5), skin, Eyes(2, 1, "80e8ff", (1, 1), "80e8ff", mouth="405878"))
    p.box("head", (-1.6, -4.6, -2.8), (1, 1, 1), eye)
    p.box("head", (.6, -4.6, -2.8), (1, 1, 1), eye)
    p.box("head", (-3, -7, -2), (6, 3, 6), M("f4faff", "ffffff", "c0d8e8"))
    p.part("bun", (0, -7, 2), (0, 0, 0), "head")
    p.box("bun", (-2, -4, -2), (4, 4, 4), M("f4faff", "ffffff", "c0d8e8"))
    for s, side in sides():
        p.part("needle_" + side, (s * 1, -9, 2), (0, 0, s * .8), "head")
        p.box("needle_" + side, (-.5, -5, -.5), (1, 6, 1), M(*ICE))
        p.part("veil_" + side, (s * 2.4, -6.6, 2.6), (.35, 0, -s * .1), "head", ("nod", s, 1.6))
        p.box("veil_" + side, (-1.5, 0, 0), (3, 13, 1), lace.spots("a8cce0", .3))
        for n in range(2):
            tag = f"arm{n}_{side}"
            p.part(tag, (s * 3.4, -9.6 + n * 3, 0), (-1.2 + n * .5, 0, -s * (.35 + n * .2)), "body", ("arm", (PI if s < 0 else 0) + n, .7))
            p.box(tag, (-.5, -.5, -.5), (1, 6, 1), skin)
            p.box(tag, (-1, 0, -1), (2, 3, 2), lace)
            p.part(tag + "f", (0, 5.4, 0), (-.9, 0, s * .5), tag)
            p.box(tag + "f", (-.5, 0, -.5), (1, 5, 1), skin)
    # The web between her hands
    p.part("web", (0, -4.6, -7.6), (.1, 0, 0), "body", ("pulse", 0, 1.6))
    for n in range(4):
        p.part(f"thread{n}", (0, 0, 0), (0, 0, n * PI / 4), "web")
        p.box(f"thread{n}", (-6, -.5, -.5), (12, 1, 1), lace)
    for r in (2, 4):
        for n in range(8):
            a = n * PI / 4 + PI / 8
            p.part(f"web{r}_{n}", (r * 1.1 * math.cos(a), r * 1.1 * math.sin(a), 0), (0, 0, a + PI / 2), "web")
            p.box(f"web{r}_{n}", (-r / 2, -.5, -.4), (r, 1, 1), lace)


@pal
def queen_vitrea(p):
    ice, deep = M(*ICE), M("5c98c8", "98d0f0", "3c6c9c").spots("d0f0ff", .1)
    gown, gold, skin = M("c8ecfc", "ffffff", "8cc8e8").stripes("9cd4f0", 0, 3), M("e8e0b0", "fffbe0", "b0a878"), M("d8ecf8", "f8ffff", "a8cce4")
    eye = M("80f0ff", "ffffff").glow()
    # She has no legs: this is a tower
    p.part("tower", (0, 24, 0))
    for y, w in ((-5, 18), (-9, 14), (-13, 11), (-17, 8)):
        p.box("tower", (-w / 2, y, -w / 2), (w, 5 if y > -6 else 4, w), deep if y in (-5, -13) else ice)
        p.box("tower", (-w / 2 - .4, y, -w / 2 - .4), (w + 1, 1, w + 1), M("d8f4ff", "ffffff"))
    for n in range(10):
        a = n * 2 * PI / 10
        r = 9 if n % 2 else 7.4
        p.part(f"spire{n}", (r * math.sin(a), 0, r * math.cos(a)), (math.cos(a) * .22, 0, -math.sin(a) * .22), "tower", ("pulse", n, .5))
        h = (9, 13, 7, 11, 15)[n % 5]
        p.box(f"spire{n}", (-1.5, -h, -1.5), (3, h, 3), ice if n % 3 else deep)
        p.box(f"spire{n}", (-.5, -h - 3, -.5), (1, 3, 1), ice)
    for x, y in ((-1, -8), (-1, -16), (-5, -4), (4, -4)):
        p.box("tower", (x, y, -(7 if y == -8 else 4 if y == -16 else 9) - .4), (2, 3, 1), M("ffe8a0", "ffffff").glow())
    p.part("body", (0, 7, 0), anim=("sway", 0, .4))
    p.box("body", (-3.5, -4, -2.5), (7, 5, 5), gown)
    p.box("body", (-2.5, -9, -2), (5, 6, 4), gown)
    p.box("body", (-4, -11, -2.5), (8, 3, 5), gown)
    p.box("body", (-1, -10, -3), (2, 2, 1), eye)
    for n in range(7):
        a = PI + (n - 3) * .42
        p.part(f"collar{n}", (3.4 * math.sin(a + PI), -11, 2.4 + .4 * math.cos(a)), (-.35, 0, (n - 3) * .32), "body")
        p.box(f"collar{n}", (-1, -8 + abs(n - 3), -.5), (2, 9 - abs(n - 3), 1), ice)
    p.part("head", (0, -11, -.6), (0, 0, 0), "body", ("look", 0, .8))
    p.box("head", (-2.5, -6, -2.5), (5, 6, 5), skin, Eyes(2, 1, "3c6c9c", (1, 1), "3c6c9c", mouth="5c98c8"))
    p.box("head", (-1.6, -4.6, -2.8), (1, 1, 1), eye)
    p.box("head", (.6, -4.6, -2.8), (1, 1, 1), eye)
    p.box("head", (-3, -7, -1.6), (6, 4, 5), M("ecf8ff", "ffffff", "b0d4ec"))
    p.box("head", (-3, -8, -3), (6, 1, 6), gold)
    for n in range(5):
        p.part(f"crown{n}", ((n - 2) * 1.4, -7.6, -2.4 + abs(n - 2) * .7), (.1, 0, (n - 2) * .16), "head")
        p.box(f"crown{n}", (-.5, -(7, 5, 3)[abs(n - 2)], -.5), (1, (7, 5, 3)[abs(n - 2)], 1), ice)
    for s, side in sides():
        p.part("hair_" + side, (s * 2.8, -5, 1.4), (.15, 0, -s * .1), "head", ("nod", s, 1))
        p.box("hair_" + side, (-1, 0, -1), (2, 11, 2), M("ecf8ff", "ffffff", "b0d4ec"))
        p.part("arm_" + side, (s * 4.8, -10, 0), (-1.2 if s < 0 else -.7, 0, -s * .4), "body", ("arm", PI if s < 0 else 0, .7))
        p.box("arm_" + side, (-1, -1, -1), (2, 9, 2), skin)
        p.box("arm_" + side, (-2, 2, -2), (4, 5, 4), gown)
        p.box("arm_" + side, (-1.5, -2, -1.5), (3, 3, 3), ice)
        p.part("sleeve_" + side, (0, 6, 1.4), (.6, 0, 0), "arm_" + side, ("nod", s, 1.6))
        p.box("sleeve_" + side, (-1.5, 0, -.5), (3, 7, 1), gown)
    p.part("staff", (0, 8, 0), (1.25, 0, .1), "arm_r")
    p.box("staff", (-.5, -14, -.5), (1, 24, 1), gold)
    p.part("star", (0, -16, 0), (0, 0, 0), "staff", ("spin_y", 0, .8))
    p.box("star", (-1.5, -1.5, -1.5), (3, 3, 3), eye)
    for n in range(6):
        p.part(f"flake{n}", (0, 0, 0), (0, 0, n * PI / 3), "star")
        p.box(f"flake{n}", (-.5, -6, -.5), (1, 5, 1), ice)
        p.box(f"flake{n}", (-1.5, -4.6, -.5), (3, 1, 1), ice)


# ---- Soulwillow Valley ----
SOUL = ("70c8ff", "e0f8ff", "3c88d8")


@pal
def ferryman(p):
    p.hover = 4
    wood, dark = M("44546c", "6c8098", "2c384c").stripes("384860", 1, 3), M("28344c", "40506c")
    robe, bone, soul = M("30304c", "50507c", "1c1c30"), M("d8d8c8", "f8f8f0"), M(*SOUL).glow()
    p.part("boat", (0, 20, 0), anim=("nod", 0, .7))
    p.box("boat", (-4, 1, -11), (8, 2, 22), wood)
    for s, side in sides():
        p.box("boat", (s * 4.6 - 1, -2, -10), (2, 4, 20), wood)
        p.box("boat", (s * 4.8 - 1, -3, -10), (2, 1, 20), dark)
    for z, r, tag in ((-11, .6, "bow"), (11, -.6, "stern")):
        p.part(tag, (0, 1.6, z), (r, 0, 0), "boat")
        p.box(tag, (-3, -7, -1), (6, 8, 2), wood)
        p.box(tag, (-1.5, -12, -1), (3, 6, 2), dark)
    p.box("bow", (-2, -14, -2), (4, 3, 4), dark)
    p.part("lamp", (0, -11, -2), (-.6, 0, 0), "bow", ("dangle", 0, 1.6))
    p.box("lamp", (-.5, 0, -.5), (1, 3, 1), dark)
    p.box("lamp", (-1.5, 3, -1.5), (3, 4, 3), soul)
    p.box("lamp", (-2, 2.4, -2), (4, 1, 4), dark)
    p.box("lamp", (-2, 7, -2), (4, 1, 4), dark)
    p.part("body", (0, -1, 3), (.12, 0, 0), "boat", ("sway", 0, .5))
    p.box("body", (-3.5, -6, -2.5), (7, 9, 5), robe)
    p.box("body", (-3, -13, -2), (6, 8, 4), robe)
    p.box("body", (-3.4, -6.6, -2.4), (7, 1, 5), M("8c98b0"))
    p.part("head", (0, -13, 0), (.15, 0, 0), "body", ("look", 0, .8))
    p.box("head", (-2.5, -5, -2.4), (5, 5, 5), bone, Eyes(1, 1, "70c8ff", (1, 2), "101828"))
    for n in range(4):
        p.box("head", (-2 + n, -.8, -2.6), (1, 1, 1), M("101828") if n % 2 else bone)
    p.box("head", (-3.4, -6, -1.6), (7, 7, 5), robe)
    # A wide hat against a rain that never stops
    p.box("head", (-6, -6.4, -6), (12, 1, 12), M("90885c", "b8b080", "686040"))
    p.box("head", (-4, -7.4, -4), (8, 1, 8), M("90885c", "b8b080", "686040"))
    p.box("head", (-2, -8.8, -2), (4, 2, 4), M("90885c", "b8b080", "686040"))
    for s, side in sides():
        p.part("arm_" + side, (s * 4, -12, 0), (-1 if s < 0 else -.6, 0, -s * .25), "body", ("arm", PI if s < 0 else 0, .6))
        p.box("arm_" + side, (-1.5, -1, -1.5), (3, 8, 3), robe)
        p.box("arm_" + side, (-2, 5, -2), (4, 2, 4), robe)
        p.box("arm_" + side, (-.5, 7, -.5), (1, 3, 1), bone)
    p.part("oar", (0, 9, 0), (.95, 0, -.2), "arm_r")
    p.box("oar", (-.5, -14, -.5), (1, 28, 1), M("8c7c60", "b8a888"))
    p.box("oar", (-1.5, 11, -.5), (3, 7, 1), M("8c7c60", "b8a888"))
    # Behind the boat: a net full of souls
    p.part("net", (4.6, 0, 8), (0, .35, 0), "boat", ("sway", 1, 1.2))
    p.box("net", (-.5, -.5, 0), (1, 1, 4), bone)
    for x, y, w, h, z, d in ((-3, -4, 1, 8, 4, 8), (3, -4, 1, 8, 4, 8), (-3, -4, 7, 1, 4, 8), (-3, 3, 7, 1, 4, 8), (-3, -4, 7, 8, 12, 1)):
        p.box("net", (x, y, z), (w, h, d), M("a8b4c0", "d8e0e8").stripes("50607c", 2, 2).stripes("50607c", 1, 2))
    for n in range(4):
        p.part(f"soul{n}", (-1 + n % 2 * 2.4, -1.6 + n % 3 * 1.6, 5 + n * 1.4), (0, 0, 0), "net", ("pulse", n * 1.6, 3))
        p.box(f"soul{n}", (-1, -1, -1.6), (2, 2, 3), soul)


@pal
def willowmaid(p):
    bark, inner = M("5c6478", "8890a4", "3c4454").stripes("4c5468", 0, 3), M("98a8b8", "c8d8e4")
    soul, leaf = M(*SOUL).glow(), M("58b0f0", "a8e4ff", "3478c0").glow("58b0f0")
    p.part("body", (0, 12, 0), anim=("sway", 0, .4))
    p.box("body", (-2.5, -8, -2), (5, 8, 4), bark)
    p.box("body", (-3.5, 0, -3), (7, 4, 6), bark)
    p.box("body", (-1, -6, -2.4), (2, 4, 1), soul)
    for n in range(6):
        a = n * PI / 3 + .3
        p.part(f"root{n}", (2.6 * math.sin(a), 15.4, 2.2 * math.cos(a)), (math.cos(a) * .4, 0, -math.sin(a) * .4), None, ("nod", n, .8))
        p.box(f"root{n}", (-1.5, -1, -1.5), (3, 6, 3), bark)
        p.part(f"toe{n}", (0, 4.6, 0), (-math.cos(a) * .3, 0, math.sin(a) * .3), f"root{n}")
        p.box(f"toe{n}", (-1, 0, -1), (2, 5, 2), bark)
    p.part("head", (0, -8, 0), (0, 0, 0), "body", ("look", 0, .7))
    p.box("head", (-1, -2, -1), (2, 3, 2), bark)
    p.box("head", (-2.5, -8, -2.5), (5, 6, 5), inner, Eyes(2, 1, "ffffff", (1, 2), "2c70c0", mouth="5c6478"))
    p.box("head", (-3, -10, -3), (6, 3, 6), bark)
    # A whole crown instead of hair, its branches hang to the ground
    for n in range(12):
        a = n * 2 * PI / 12
        out = 3 if n % 2 else 2.4
        lean = 1.1 - n % 2 * .3
        p.part(f"turn{n}", (out * math.sin(a), -9.4, out * math.cos(a)), (0, a, 0), "head")
        p.part(f"bough{n}", (0, 0, 0), (-lean, 0, 0), f"turn{n}", ("nod", n * .7, .5))
        p.box(f"bough{n}", (-.5, -5, -.5), (1, 6, 1), bark)
        front = math.cos(a) < -.6
        long1 = (3 if front else 7, 6, 5)
        for k in range(1 if front else 3):
            name = f"twig{n}_{k}"
            p.part(name, (0, -4.6, 0) if k == 0 else (0, -long1[k - 1] + .4, 0), (lean - PI + .15 if k == 0 else 0, 0, 0), f"bough{n}" if k == 0 else f"twig{n}_{k - 1}", ("nod", n + k, 1))
            p.box(name, (-.5, -long1[k], -.5), (1, long1[k], 1), leaf)
            p.box(name, (-1.5, -long1[k] + 1, -.4), (3, 1, 1), leaf)
            p.box(name, (-1, -long1[k] + 3, -.5), (2, 1, 1), leaf)
    for s, side in sides():
        p.part("arm_" + side, (s * 3.2, -7, 0), (-1.45 if s < 0 else -1.2, 0, -s * .2), "body", ("arm", PI if s < 0 else 0, .7))
        p.box("arm_" + side, (-1, -1, -1), (2, 9, 2), bark)
        for n in range(3):
            p.part(f"finger{n}_{side}", (n - 1, 8, 0), (-.15, 0, (1 - n) * .3), "arm_" + side, ("twitch", n, 2))
            p.box(f"finger{n}_{side}", (-.5, 0, -.5), (1, 4, 1), bark)
            p.box(f"finger{n}_{side}", (-.5, 4, -.5), (1, 2, 1), soul)


@pal
def memorimp(p):
    coat, frame = M("505c90", "8090c0", "343c64"), M("d8b460", "fbe8a8", "9c7c34")
    paper, soul = M("e8e0c8", "fffae8"), M(*SOUL).glow()
    biped(p, (5, 5, 4), coat, leg=(2, 3, 2), arm=(2, 5, 2), head=None)
    p.box("body", (-2, -1.5, -2.4), (4, 3, 1), M("8090c0", "b0c0e8"))
    for s, side in sides():
        p.box("leg_" + side, (-1.5, 2, -2.5), (3, 1, 4), M("343c64"))
    p.part("head", (0, 15.6, 0), (0, 0, .06), None, ("look", 0, 1))
    p.box("head", (-5, -10, -1), (10, 10, 2), M("6c4c30", "987048"))
    for x, y, w, h in ((-6, -11, 12, 2), (-6, -1.6, 12, 2), (-6, -10, 2, 10), (4, -10, 2, 10)):
        p.box("head", (x, y, -1.6), (w, h, 3), frame)
    # The memory: two people under a willow, one of them faded
    p.box("head", (-4, -9, -1.3), (8, 8, 1), M("a8c8e0", "c8e0f0"))
    p.box("head", (-4, -3, -1.5), (8, 1, 1), M("7ca070"))
    p.box("head", (1.6, -8, -1.5), (2, 5, 1), M("5890b0"))
    p.box("head", (-2.6, -6, -1.6), (1, 3, 1), M("a04c50"))
    p.box("head", (-2.6, -7, -1.6), (1, 1, 1), M("e8c0a0"))
    p.box("head", (-.8, -6, -1.5), (1, 3, 1), M("98b8d0"))
    p.box("head", (-.8, -7, -1.5), (1, 1, 1), M("c0d4e4"))
    p.part("nail", (0, -11, 0), (0, 0, 0), "head")
    p.box("nail", (-.5, -2, -.5), (1, 2, 1), frame)
    p.box("nail", (-1.5, -3, -.5), (3, 1, 1), frame)
    for s, side in sides():
        p.part("ear_" + side, (s * 5.6, -8, 0), (0, 0, s * 1), "head", ("twitch", s, 2.4))
        p.box("ear_" + side, (-1, -5, -.5), (2, 5, 1), coat)
        p.part("photo_" + side, (0, 4.4, 0), (-1.2, 0, s * .4), "arm_" + side)
        p.box("photo_" + side, (-2, -4, -.5), (4, 5, 1), paper)
        p.box("photo_" + side, (-1.4, -3.4, -.8), (3, 3, 1), M("48586c", "687c94") if s < 0 else M("c08858", "e0b080"))
    p.part("tail", (0, 18.6, 2), (.6, 0, 0), None, ("sway", 0, 2))
    p.box("tail", (-.5, -.5, 0), (1, 1, 6), coat)
    p.box("tail", (-1, -1, 5.4), (2, 2, 2), soul)


@pal
def koiphantom(p):
    p.hover = 7
    white, red = M("d8ecfc", "ffffff", "a0c4e4").spots("ff7850", .16, 2), M("ff8058", "ffb890", "d85038")
    fin, soul = M("90ccf8", "d8f4ff", "5c9cd8").glow("90ccf8"), M(*SOUL).glow()
    lamp = M("ffd078", "fffbd8").glow()
    p.part("body", (0, 13, -3), anim=("sway", 0, .5))
    p.box("body", (-3.5, -4, -6), (7, 8, 10), white)
    p.box("body", (-3, -3, -9), (6, 6, 3), M("f0f8ff", "ffffff", "b8d4ec"))
    p.box("body", (-2, -4.6, -7), (4, 1, 6), red)
    p.box("body", (-1.5, 1, -10), (3, 2, 2), M("ffc0b0", "ffe0d8"))
    for s, side in sides():
        p.box("body", (s * 3 - .5, -1.6, -8), (1, 2, 2), soul)
        p.part("barb_" + side, (s * 1.8, 2.4, -9), (.5, s * -.4, 0), "body", ("sway", s, 2))
        p.box("barb_" + side, (-.5, -.5, 0), (1, 1, 7), M("f0f8ff", "ffffff"))
        # Long fins with a lantern at the end
        p.part("fin_" + side, (s * 3.2, 1, -3), (0, s * -.5, s * .15), "body", ("flap", 0 if s < 0 else PI, .7))
        p.box("fin_" + side, (-7 if s < 0 else 0, -.5, 0), (7, 1, 6), fin)
        p.part("fin2_" + side, (s * 6.6, 0, 1), (0, s * -.4, s * .35), "fin_" + side, ("flap", 1 if s < 0 else PI + 1, .7))
        p.box("fin2_" + side, (-7 if s < 0 else 0, -.5, 0), (7, 1, 4), fin)
        p.part("lantern_" + side, (s * 6.4, 0, 2), (0, 0, 0), "fin2_" + side, ("dangle", s, 1.4))
        p.box("lantern_" + side, (-.5, 0, -.5), (1, 3, 1), M("485878"))
        p.box("lantern_" + side, (-1.5, 3, -1.5), (3, 4, 3), lamp)
        p.box("lantern_" + side, (-2, 2.6, -2), (4, 1, 4), M("a83c40", "d86860"))
        p.box("lantern_" + side, (-2, 6.6, -2), (4, 1, 4), M("a83c40", "d86860"))
        p.box("lantern_" + side, (-.5, 7.4, -.5), (1, 2, 1), M("a83c40", "d86860"))
    p.part("dorsal", (0, -4, -2), (-.15, 0, 0), "body", ("twitch", 0, 1.5))
    p.box("dorsal", (-.5, -5, -1), (1, 5, 3), fin)
    p.box("dorsal", (-.5, -4, 2), (1, 4, 4), fin)
    for n, (w, h, d) in enumerate(((6, 7, 5), (5, 6, 5), (3, 4, 4))):
        p.part(f"tail{n}", (0, 0, 3.6) if n == 0 else (0, 0, d - .6 if n == 1 else 4.4), (0, 0, 0), "body" if n == 0 else f"tail{n - 1}", ("wave", n * .9, 1.4))
        p.box(f"tail{n}", (-w / 2, -h / 2, 0), (w, h, d), white)
        p.box(f"tail{n}", (-1, -h / 2 - .6, .6), (2, 1, d - 1), red)
    # The veil of its tail fades away
    for n in range(4):
        p.part(f"veil{n}", (0, 0, 3.4), ((n - 1.5) * .32, 0, 0), "tail2", ("sway", n * .7, 1.8))
        p.box(f"veil{n}", (-.5, -1.5, 0), (1, 3, 7), fin)
        p.part(f"veil{n}b", (0, 0, 6.6), ((n - 1.5) * .12, 0, 0), f"veil{n}", ("sway", n * .7 + 1, 2))
        p.box(f"veil{n}b", (-.5, -1, 0), (1, 2, 6), soul)


@pal
def grandmother_willow_wisp(p):
    p.hover = 6
    bark, face = M("6c7488", "98a4b8", "485064").stripes("5c6478", 0, 4), M("a8c4dc", "d8ecfc", "7c98b8")
    soul, leaf, eye = M(*SOUL).glow(), M("58b0f0", "a8e4ff", "3478c0").glow("58b0f0"), M("fffbd0", "ffffff").glow()
    p.part("body", (0, 7, 0), anim=("nod", 0, .5))
    p.box("body", (-7, -8, -4), (14, 15, 9), bark)
    p.box("body", (-6, 6, -3.6), (12, 4, 8), bark)
    p.box("body", (-4, 9, -3), (8, 4, 6), bark)
    # A face full of wrinkles, and light wherever the bark is open
    p.box("body", (-5.5, -6, -5), (11, 11, 2), face)
    for s, side in sides():
        p.box("body", (s * 3 - 1.5, -2, -5.4), (3, 2, 1), eye)
        p.part("brow_" + side, (s * 3, -3, -5), (0, 0, s * .22), "body", ("twitch", s, 1))
        p.box("brow_" + side, (-2.5, -1.4, -1), (5, 2, 2), M("d8e8f4", "ffffff"))
        p.box("body", (s * 4.4 - 1, 1.4, -5.6), (2, 2, 1), M("c0dcf0", "ecf8ff"))
        p.box("body", (s * 3 - 1.5, .6, -5.3), (3, 1, 1), M("7c98b8"))
        p.box("body", (s * 7 - .5, -5, -2), (1, 6, 1), soul)
        # Hands of twigs, folded and kind
        p.part("arm_" + side, (s * 7, 2, -1), (-.9, 0, s * .5), "body", ("arm", PI if s < 0 else 0, .5))
        p.box("arm_" + side, (-1.5, -1, -1.5), (3, 9, 3), bark)
        for n in range(3):
            p.part(f"finger{n}_{side}", ((n - 1) * 1.2, 7.6, 0), (-.4, 0, (1 - n) * .3), "arm_" + side, ("twitch", n, 2))
            p.box(f"finger{n}_{side}", (-.5, 0, -.5), (1, 5, 1), bark)
    p.box("body", (-1, -1, -6.6), (2, 3, 2), face)
    p.box("body", (-2.5, 3, -5.6), (5, 1, 1), M("485064"))
    p.box("body", (-1.5, 4.6, -5.6), (3, 3, 1), M("d8e8f4", "ffffff"))
    p.box("body", (-3, 6.4, -4.6), (6, 5, 1), M("d8e8f4", "ffffff"))
    p.box("body", (-2, 11, -4), (4, 4, 1), M("d8e8f4", "ffffff"))
    for n in range(7):
        a = n * 2 * PI / 7
        p.part(f"root{n}", (3 * math.sin(a), 12, 2.4 * math.cos(a)), (math.cos(a) * .2, 0, -math.sin(a) * .2), "body", ("nod", n, 1.4))
        p.box(f"root{n}", (-1, 0, -1), (2, 4 + n % 3, 2), bark)
        p.box(f"root{n}", (-.5, 4 + n % 3, -.5), (1, 2, 1), soul)
    # The crown with long hair of light
    for n in range(14):
        a = n * 2 * PI / 14
        lean = .9 - n % 2 * .35
        p.part(f"turn{n}", (5 * math.sin(a), -7.4, 3 * math.cos(a)), (0, a, 0), "body")
        p.part(f"bough{n}", (0, 0, 0), (-lean, 0, 0), f"turn{n}", ("nod", n * .7, .4))
        p.box(f"bough{n}", (-1, -7, -1), (2, 8, 2), bark)
        front = math.cos(a) < -.4
        last = f"bough{n}"
        for k in range(1 if front else 4):
            long1 = 4 if front else 6
            name = f"twig{n}_{k}"
            p.part(name, (0, -6.6, 0) if k == 0 else (0, -long1 + .4, 0), (lean - PI + .1 if k == 0 else 0, 0, 0), last, ("nod", n + k, .8))
            p.box(name, (-.5, -long1, -.5), (1, long1, 1), leaf)
            p.box(name, (-1.5, -long1 + 1 + n % 2, -.4), (3, 1, 1), leaf)
            p.box(name, (-1, -2, -.5), (2, 1, 1), leaf)
            last = name
    p.part("ring", (0, 2, 0), (.15, 0, 0), None, ("spin_y", 0, .5))
    p.part("ring2", (0, 10, 0), (-.12, 0, .1), None, ("spin_y", 2, -.4))
    for n in range(14):
        a, r = n * 2 * PI / 7 + n // 7 * .5, 14 + n % 3 * 1.6
        size = 2 if n % 3 else 3
        p.box("ring" if n < 7 else "ring2", (r * math.cos(a) - size / 2, (n * 5) % 9 - 5, r * math.sin(a) - size / 2), (size, size, size), soul if n % 2 else eye)
