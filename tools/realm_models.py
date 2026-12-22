"""The models of the companions that live in the new biomes, see realms.py. Same units as in pal_models.py."""
import math

from pal_kit import Eyes, Mat
from pal_models import PI, biped, ears, horns, legs, pal, tail, wings

M = Mat


def puff(p, name, parent, at, size, mat, seeds, anim=None):
    """A round head of dandelion: a core with seeds sticking out to all sides."""
    p.part(name, at, (0, 0, 0), parent, anim)
    p.box(name, (-size / 2, -size / 2, -size / 2), (size, size, size), mat)
    far = size / 2 + 1
    for n, (x, y, z) in enumerate(((1, 0, 0), (-1, 0, 0), (0, -1, 0), (0, 0, 1), (0, 0, -1), (.7, -.7, 0), (-.7, -.7, 0), (0, -.7, .7), (0, -.7, -.7))):
        p.box(name, (x * far - .5, y * far - .5, z * far - .5), (1, 1, 1), seeds)


# ---- Whisperfield ----
@pal
def pufflet(p):
    p.hover = 6
    stem, fluff, seed = M("8fae7a", "a6c48e"), M("e8eef0", "ffffff", "c8d2d8").spots("ffffff", .2), M("ffffff")
    # The parasol of seeds, the stem that hangs from it, and the masked spirit on its end.
    p.part("umbrella", (0, 4, 0), anim=("twitch", 0, 1.6))
    p.box("umbrella", (-5, -1, -5), (10, 1, 10), fluff)
    p.box("umbrella", (-3, -2, -3), (6, 1, 6), fluff)
    for x in (-6, -2, 2, 6):
        for z in (-6, -2, 2, 6):
            if abs(x) == 6 or abs(z) == 6:
                p.box("umbrella", (x - .5, -2.5, z - .5), (1, 3, 1), seed)
    p.box("umbrella", (-.5, 0, -.5), (1, 9, 1), stem)
    p.part("body", (0, 9, 0), parent="umbrella", anim=("dangle", 0, 1.4))
    p.box("body", (-2, 0, -2), (4, 5, 4), M("d8b87a", "ecd094", "b8965a").low("a88448", 1))
    p.box("body", (-2.5, .5, -3), (5, 4, 1), M("f6f0e2", "ffffff"), Eyes(1, 1, "2c3a30", (1, 2), "2c3a30"))
    for s in (-1, 1):
        n = "leaf_r" if s < 0 else "leaf_l"
        p.part(n, (s * 2, 1.5, 0), (0, 0, -s * .5), "body", ("twitch", s, 2))
        p.box(n, (-3 if s < 0 else 0, -.5, -1), (3, 1, 2), stem)


@pal
def gossipeep(p):
    p.hover = 6
    plume, inner = M("5e4a78", "7a629a", "42345a").outer("a88cd0", 1), M("d85a72", "e87a8c", "8a2a44")
    # A collar of feathers holds three mouths together that float in front of each other.
    p.part("body", (0, 15, 2), anim=("pulse", 0, 1))
    p.box("body", (-2.5, -2.5, -2.5), (5, 5, 5), M("44365c", "5e4a78"))
    for n in range(8):
        a = PI * 2 * n / 8
        name = f"plume{n}"
        p.part(name, (0, 0, 0), (.25, 0, a), "body", ("nod", n, .8))
        p.box(name, (-1.5, -8, 0), (3, 7, 1), plume)
    for n, (x, y, z, mat) in enumerate(((0, -4.5, -5, M("f0b83e", "ffd468", "c08a20")), (-4.2, 2.6, -4, M("e88848", "f4a868", "b45c24")), (4.2, 2.6, -4, M("70b8c0", "94d4d8", "428890")))):
        up, low = f"beak{n}", f"jaw{n}"
        p.part(up, (x, y, z), (-.22, -x * .05, 0), "body", ("twitch", n * 2, 2))
        p.box(up, (-2, -2, -4), (4, 2, 5), mat)
        p.box(up, (-1, -1.6, -5), (2, 1, 1), mat)
        p.box(up, (-1.5, -.2, -3.4), (3, 1, 4), inner)
        p.part(low, (0, .4, .6), (.5, 0, 0), up, ("nod", n * 2.1, 3.4))
        p.box(low, (-2, 0, -4), (4, 1, 5), mat)
        p.box(low, (-1, -.8, -3.4), (2, 1, 3), M("ff8a9c"))


@pal
def hushhare(p):
    fur, blade = M("a89a82", "beb098", "847660").spots("948670", .12), M("9ab4a0", "c4d8c8", "7a9684").ridge("e4f0e4", 1).high("e8f4ec", 2)
    p.part("body", (0, 18, 1), (.12, 0, 0))
    p.box("body", (-3, -3, -4), (6, 6, 8), fur.back("d8d0bc", 2))
    legs(p, fur, 2, -2.5, 3.5, (2, 4, 2))
    for s in (-1, 1):
        n = "thigh_r" if s < 0 else "thigh_l"
        p.part(n, (s * 3, 18.5, 3), anim=("leg", 0 if s < 0 else PI, .5))
        p.box(n, (-1, -2, -2), (2, 4, 4), fur)
    # No face at all: only a pale, smooth front.
    p.part("head", (0, 15.5, -3), anim=("look", 0, 1))
    p.box("head", (-2.5, -4, -4), (5, 5, 5), fur.front("ddd4c0", 1))
    for n, (x, lean, side, long) in enumerate(((-1.5, .15, -.18, 11), (1.5, .15, .18, 11), (-2, .5, -.42, 8), (2, .5, .42, 8))):
        p.part(f"ear{n}", (x, -3.6, -1), (-lean, 0, side), "head", ("twitch", n, 1.4))
        p.box(f"ear{n}", (-1, -long, -.5), (2, long, 1), blade)
        p.box(f"ear{n}", (-.5, -long - 2, -.5), (1, 2, 1), M("e8f4ec"))
    p.part("tail", (0, 17, 5), anim=("twitch", 1, 2))
    p.box("tail", (-1.5, -1.5, -.5), (3, 3, 3), M("ece6d6", "ffffff"))


@pal
def loamling(p):
    soil, crop, wood = M("6e4c30", "7e5a3a", "4e3420").spots("5a3c24", .2).spots("8a6844", .08), M("7ab84a", "a4dc6a"), M("b08a56", "c8a26c")
    biped(p, (9, 7, 8), soil, (3, 4, 4), M("5a3c24"), (3, 7, 3), soil, (6, 5, 5), soil, Eyes(1, 2, "ffe08a", (1, 2), "f0a830", mouth="3a2414"), 0)
    p.parts["head"]["pivot"] = (0, 15.5, -4)
    # The field on its back, ploughed and fenced.
    p.part("field", (0, 13, 1), (.1, 0, 0), None, ("twitch", 0, .5))
    p.box("field", (-6, -2, -4), (12, 3, 10), M("5c3e26", "4a3220").stripes("6e4e32", 0, 3))
    for x in (-4.5, -1.5, 1.5, 4.5):
        for n, z in enumerate((-2, 1, 4)):
            tall = 2 + (int(x * 2) + n) % 3
            p.box("field", (x - .5, -2 - tall, z - .5), (1, tall, 1), M("e8c84e", "fff08a") if (n + int(x)) % 2 else crop)
    for x in (-6.5, 5.5):
        for z in (-4.5, .5, 5.5):
            p.box("field", (x, -6, z), (1, 5, 1), wood)
        p.box("field", (x + .1, -5, -4), (1, 1, 10), wood)
    p.box("field", (-6, -5, 5.6), (12, 1, 1), wood)
    horns(p, M("a08a6a", "c8b088"), 2.4, -4.6, -1, (1, 3, 1), .5, -.2)


@pal
def windmother(p):
    grass, silver = M("8aa888", "a8c4a4", "6a8868").stripes("a8c8b0", 0, 3), M("c8d8d4", "e8f2ee", "a4bab4").stripes("e4efec", 0, 2)
    fluff, seed = M("f0f4f4", "ffffff", "d0dadc"), M("ffffff")
    p.hover = 2
    # The gown: wide at the bottom, made of a swarm of dandelions.
    for n, (w, h, y) in enumerate(((17, 5, 24), (14, 6, 19.5), (11, 6, 14))):
        p.part(f"gown{n}", (0, y, 0), anim=("twitch", n, .6))
        p.box(f"gown{n}", (-w / 2, -h, -w / 2), (w, h, w), silver.low("f4faf8", 1) if n % 2 else grass.low("dcebe4", 1))
    for n in range(8):
        a = PI * 2 * n / 8
        r = 9 if n % 2 else 7.6
        puff(p, f"puff{n}", None, (r * round(math.cos(a), 3), 21 if n % 2 else 15.5, r * round(math.sin(a), 3)), 3, fluff, seed, ("dangle", n, 1.2))
    p.part("body", (0, 8.5, 0), anim=("twitch", 2, .4))
    p.box("body", (-3.5, -9, -2.5), (7, 9, 5), grass)
    p.box("body", (-5, -10, -3.5), (10, 3, 7), silver)
    p.part("head", (0, -1.5, 0), anim=("look", 0, 1))
    p.box("head", (-3, -7, -3), (6, 7, 6), M("e6e8d8", "f4f4e8"), Eyes(3, 2, "ffffff", (1, 2), "5a8a7a", mouth="a8b8a0"))
    # Hair of long grass, blown to one side.
    for n, x in enumerate((-3.5, -1.5, .5, 2.5)):
        p.part(f"hair{n}", (x + .5, -6, 2), (-.7, .3, 0), "head", ("sway", n, 1))
        p.box(f"hair{n}", (-1, -1, 0), (2, 2, 10 + n % 2 * 3), silver.back("ffffff", 2))
    puff(p, "crown", "head", (0, -10.5, 0), 5, fluff, seed, ("dangle", 0, .8))
    p.box("head", (-.5, -9, -.5), (1, 2, 1), grass)
    for s in (-1, 1):
        n = "arm_r" if s < 0 else "arm_l"
        p.part(n, (s * 5, 0, 0), (-.35, 0, -s * .55), None, ("arm", PI if s < 0 else 0, .8))
        p.box(n, (-1, -1, -1), (2, 10, 2), grass)
        for k in (-1, 0, 1):
            p.box(n, (k - .5, 9, -.5 - abs(k)), (1, 4, 1), silver)


# ---- Lanternwood ----
@pal
def wickwing(p):
    p.hover = 7
    wax, paper = M("efe2c0", "fbf2d8", "cdbb90"), M("e8b868", "f2cc84", "c08c40").stripes("c89048", 0, 4).outer("a8642c", 2)
    flame, core = M("ffb030", "ffe070", "ff7a1c").glow(), M("fff2b0").glow()
    p.part("body", (0, 15, 0), (.2, 0, 0))
    p.box("body", (-1.5, -4, -1.5), (3, 9, 3), wax.high("fff6d8", 1))
    p.box("body", (-2, 1, -2), (4, 1, 4), wax)
    p.box("body", (-2.2, -2, -1), (1, 4, 1), wax)
    p.part("head", (0, -4, 0), (-.2, 0, 0), "body", ("look", 0, 1))
    p.box("head", (-2.5, -4, -2.5), (5, 4, 5), M("6a4a34", "7e5a40"), Eyes(1, 1, "ffd070", (2, 2), "ff9020"))
    for s in (-1, 1):
        n = "feeler_r" if s < 0 else "feeler_l"
        p.part(n, (s * 1.5, -4, -1.5), (.5, 0, s * .6), "head", ("twitch", s, 2))
        p.box(n, (-.5, -5, -.5), (1, 5, 1), M("6a4a34"))
        p.box(n, (-1, -6, -1), (2, 1, 2), flame)
    # The wick burns at the lower end.
    p.part("wick", (0, 5, 0), (0, 0, 0), "body", ("pulse", 0, 3))
    p.box("wick", (-.5, 0, -.5), (1, 2, 1), M("2c2420"))
    p.box("wick", (-1.5, 1, -1.5), (3, 3, 3), flame)
    p.box("wick", (-.5, 3.5, -.5), (1, 2, 1), core)
    wings(p, paper, 1.5, 13, .5, (8, 1, 8), -.25, ((5, 1, 6), paper), 1.5)
    for s in (-1, 1):
        n = "low_r" if s < 0 else "low_l"
        p.part(n, (s * 1.5, 16, 1.5), (.2, 0, s * .35), None, ("flap", 0.6 if s < 0 else PI + .6, 1.5))
        p.box(n, (-6 if s < 0 else 0, -.5, -2), (6, 1, 6), paper)


@pal
def barkmask(p):
    bark, moss = M("5c4632", "8a6e4c", "3e2e20").stripes("4a3626", 0, 3).stripes("6e563e", 1, 7), M("6a8a3e", "84a852")
    for name, s in (("leg_r", -1), ("leg_l", 1)):
        p.part(name, (s * 3, 18, 0), anim=("leg", 0 if s < 0 else PI, .9))
        p.box(name, (-2, 0, -2), (4, 6, 4), bark)
        for x, z in ((-2.5, -3), (1.5, -3), (-.5, 1.6)):
            p.box(name, (x, 5, z), (1, 1, 2), bark)
    # A hollow trunk that carries three masks: the one in front and one on each side.
    p.part("body", (0, 18, 0), anim=("twitch", 0, .5))
    p.box("body", (-5, -16, -4), (10, 16, 8), bark)
    p.box("body", (-5.5, -17, -4.5), (4, 3, 9), bark)
    p.box("body", (1.5, -18, -4.5), (4, 4, 9), bark)
    p.box("body", (-3, -17, -2), (6, 1, 5), moss)
    p.box("body", (2, -8, -4.8), (3, 2, 1), moss)
    p.part("masks", (0, -9, 0), (0, 0, 0), "body", ("nod", 0, .5))
    p.box("masks", (-3.5, -5, -6), (7, 9, 2), M("e4d2a8", "f4e6c4").stripes("b8432e", 1, 9, 1, 0), Eyes(2, 2, "1c1410", (2, 2), "1c1410", mouth="8a2a1c"))
    p.box("masks", (-1, -7, -5.6), (2, 2, 1), M("b8432e"))
    for s, color, trim in ((-1, "4a7a8a", "e4d2a8"), (1, "b06a2e", "f0c860")):
        n = "side_r" if s < 0 else "side_l"
        p.part(n, (s * 5, -1, 0), (0, -s * PI / 2, 0), "masks", ("twitch", s, 1))
        p.box(n, (-3, -4, -1.6), (6, 8, 2), M(color, trim).stripes(trim, 0, 6, 1, 0), Eyes(2, 2, "140f0c", (1, 3), "140f0c", mouth=trim))
    for s in (-1, 1):
        n = "arm_r" if s < 0 else "arm_l"
        p.part(n, (s * 6, 7, 0), (0, 0, -s * .15), None, ("arm", PI if s < 0 else 0, 1))
        p.box(n, (-1.5, -1, -1.5), (3, 9, 3), bark)
        p.box(n, (-2, 8, -2), (4, 5, 4), bark.high("84a852", 1))


@pal
def glimmerimp(p):
    skin, glass = M("4a5a8a", "5e70a4", "35426a"), M("9ab8d8", "c4dcf0", "7090b4").spots("ffe45c", .22).spots("ffffff", .08).glow("ffe45c", "ffffff")
    biped(p, (4, 2, 4), skin, (2, 5, 2), skin, None, head=None)
    p.part("belly", (0, 15, -.5), anim=("pulse", 0, 1.6))
    p.box("belly", (-4, -5, -4), (8, 8, 8), glass)
    p.box("belly", (-3, -6, -3), (6, 1, 6), glass)
    p.box("belly", (-1, -2, -4.6), (2, 2, 1), M("ffe45c", "fff6b0").glow())
    p.part("head", (0, 9.5, 0), anim=("look", 0, 1))
    p.box("head", (-3, -5, -3), (6, 5, 6), skin, Eyes(1, 2, "fff6b0", (1, 2), "ffd030", mouth="202844"))
    p.box("head", (-.5, -2.5, -4.5), (1, 1, 2), skin)
    ears(p, skin, 3.4, -2, 0, (1, 6, 3), .95)
    for s in (-1, 1):
        n = "arm_r" if s < 0 else "arm_l"
        p.part(n, (s * 4.4, 11.5, 0), (-.3, 0, -s * .4), None, ("arm", PI if s < 0 else 0, 1.2))
        p.box(n, (-1, -1, -1), (2, 7, 2), skin)
    p.part("cap", (0, -5, 0), (-.2, 0, .1), "head", ("twitch", 0, 1))
    p.box("cap", (-2, -2, -2), (4, 2, 4), M("8a5a34", "a87446"))
    p.box("cap", (-.5, -5, -.5), (1, 3, 1), M("6a4226"))
    tail(p, skin, 17, 1.5, (1, 1, 6), .5, None, (((2, 2, 2), .3, M("ffe45c", "fff6b0").glow()),))


@pal
def mossknight(p):
    steel, moss = M("7c8480", "98a29c", "5a625e").spots("6a8a3e", .16), M("64883a", "82aa4e", "4a6828").spots("9cc060", .15)
    shell = M("34504a", "4a6e62", "22342f").ridge("6a9a84", 1).spots("5c8a78", .06)
    # The beetle it rides
    p.part("beetle", (0, 18, 0))
    p.box("beetle", (-5, -4, -6), (10, 6, 13), shell)
    p.box("beetle", (-4, -5, -4), (8, 1, 10), shell)
    p.part("bug_head", (0, 18.5, -6), anim=("look", 0, .5))
    p.box("bug_head", (-3, -2.5, -4), (6, 5, 4), M("22342f", "34504a"), Eyes(1, 4, "d8ff8a", (1, 1), "a0d040"))
    p.box("bug_head", (-1, -4, -8), (2, 2, 6), shell)
    p.box("bug_head", (-1, -7, -8.5), (2, 3, 2), shell)
    for n, z in enumerate((-4, 0, 4)):
        for s in (-1, 1):
            name = f"bug_leg_{'r' if s < 0 else 'l'}{n}"
            p.part(name, (s * 5, 19, z), (0, 0, s * -.35), None, ("scuttle", n * PI + (0 if s < 0 else PI), 1))
            p.box(name, (-1, 0, -1), (2, 5, 2), M("22342f"))
    # The empty armour
    p.part("body", (0, 13.5, 1), (.08, 0, 0), None, ("nod", 0, .5))
    p.box("body", (-3.5, -8, -2), (7, 8, 4), steel)
    p.box("body", (-3, -9, -1.5), (6, 1, 3), moss)
    p.box("body", (-4, -1, -2.5), (8, 1, 5), moss)
    p.part("head", (0, -9, 0), parent="body", anim=("look", 0, .7))
    p.box("head", (-3, -6, -3), (6, 6, 6), steel.front("3a403c", 0).stripes("20261f", 1, 20, 2, 17))
    p.box("head", (-.5, -7.5, -3.5), (1, 6, 7), moss)
    p.box("head", (-3.4, -1.4, -2), (1, 3, 3), moss)
    p.box("head", (1, -7, 1), (3, 2, 3), moss)
    for s in (-1, 1):
        n = "arm_r" if s < 0 else "arm_l"
        p.part(n, (s * 4.8, -6.5, 0), (-.7, 0, -s * .15), "body", ("arm", PI if s < 0 else 0, .4))
        p.box(n, (-1.5, -1.5, -1.5), (3, 7, 3), steel)
        p.box(n, (-2, -2, -2), (4, 2, 4), moss if s < 0 else steel)
        leg = "leg_r" if s < 0 else "leg_l"
        p.part(leg, (s * 5, 13, 0), (-.5, 0, -s * .12))
        p.box(leg, (-1.5, 0, -1.5), (3, 6, 3), steel)
    p.part("lance", (-4.8, 10, -4), (0, 0, 0), None, ("nod", 1, .6))
    p.box("lance", (-1, -1, -12), (2, 2, 14), M("8a6a44", "a4845a").spots("64883a", .12))
    p.box("lance", (-.5, -.5, -16), (1, 1, 4), M("c8d0cc", "e4ece8"))


@pal
def lampbearer(p):
    coat, pale = M("6a5676", "85709a", "4c3c58").spots("a894c0", .08).low("4c3c58", 1), M("cdbfe0", "e6dcf4")
    p.part("body", (0, 10, 0))
    p.box("body", (-4, -4, -7), (8, 8, 14), coat)
    p.box("body", (-2.5, -2, 6), (5, 4, 2), pale)
    legs(p, M("55456a").low("2c2438", 2), 2.8, -5.4, 5.4, (2, 10, 2))
    p.part("neck", (0, 9, -5.5), (.45, 0, 0))
    p.box("neck", (-2.5, -9, -2.5), (5, 11, 5), coat.low("cdbfe0", 4))
    p.part("head", (0, 1.5, -9), anim=("look", 0, 1))
    p.box("head", (-2.5, -4, -5), (5, 5, 6), coat, Eyes(1, 3, "ffd98a", (1, 2), "ffb040"))
    p.box("head", (-1.5, -2, -8), (3, 3, 3), pale)
    ears(p, coat, 2.6, -2.4, 0, (1, 4, 2), 1.1)
    wood, brass, light = M("a8865a", "c8a878"), M("5a4630", "7a6242"), M("ffc452", "ffe69a", "ff9a2c").glow()
    count = 0
    for s in (-1, 1):
        side = "r" if s < 0 else "l"
        p.part("antler_" + side, (s * 1.8, -4, -1), (-.25, 0, s * .55), "head")
        p.box("antler_" + side, (-.5, -10, -.5), (1, 10, 1), wood)
        for k, (up, lean, turn, long) in enumerate(((-3.5, 1.15, -.5, 7), (-7, 1.0, .5, 8), (-9.6, .35, 0, 8))):
            tine = f"tine_{side}{k}"
            p.part(tine, (0, up, 0), (turn, 0, s * lean), "antler_" + side)
            p.box(tine, (-.5, -long, -.5), (1, long, 1), wood)
            for j, at in enumerate((-long + .5, -long / 2)):
                lamp = f"lamp_{side}{k}{j}"
                # Lanterns hang straight down, whatever way the tine points.
                p.part(lamp, (0, at, 0), (.25 - turn, 0, -s * (lean + .55)), tine, ("dangle", count, 1.2))
                count += 1
                p.box(lamp, (-.5, 0, -.5), (1, 1, 1), brass)
                p.box(lamp, (-1, 1, -1), (2, 3, 2), light)
                p.box(lamp, (-1.5, 4, -1.5), (3, 1, 3), brass)
    tail(p, pale, 11, 7.5, (3, 3, 3), .5)


# ---- Candlefen ----
@pal
def waxwalker(p):
    wax = M("e6d2a0", "f6e8c4", "c4aa70").high("fff4d6", 2, 3).stripes("d4bc84", 0, 4, 1, 2, .7)
    drip, flame = M("f2e2ba", "fff2d4"), M("ffa82c", "ffe07a", "ff6a18").glow()
    # It has almost melted: a puddle, then thinner and thinner.
    p.part("puddle", (0, 24, 0), anim=("pulse", 0, 1.5))
    p.box("puddle", (-7, -1, -6), (14, 1, 12), wax)
    p.box("puddle", (-5, -3, -4.5), (10, 2, 9), wax)
    for name, s in (("leg_r", -1), ("leg_l", 1)):
        p.part(name, (s * 2.4, 17, 0), anim=("leg", 0 if s < 0 else PI, .5))
        p.box(name, (-2, 0, -2.5), (4, 6, 5), wax)
    p.part("body", (0, 17.5, 0), (.12, 0, .05), None, ("twitch", 0, .7))
    p.box("body", (-5, -10, -3.5), (10, 10, 7), wax)
    p.box("body", (-4, -1, -4), (3, 4, 2), drip)
    p.box("body", (1.5, -3, -4), (2, 5, 1), drip)
    p.part("head", (0, -10, -1), (.1, 0, -.1), "body", ("look", 0, .8))
    p.box("head", (-3.5, -7, -3.5), (7, 7, 7), wax, Eyes(3, 1, "3a2010", (2, 2), "3a2010", mouth="6a3a1a"))
    p.box("head", (-4, -2, -4), (2, 5, 2), drip)
    p.box("head", (2.2, -4, -3.9), (2, 6, 1), drip)
    p.box("head", (-.5, -9, -.5), (1, 2, 1), M("2c2420"))
    p.part("flame", (0, -9, 0), (0, 0, 0), "head", ("pulse", 1, 3))
    p.box("flame", (-1.5, -3, -1.5), (3, 3, 3), flame)
    p.box("flame", (-.5, -5, -.5), (1, 2, 1), M("fff4b8").glow())
    for s in (-1, 1):
        n = "arm_r" if s < 0 else "arm_l"
        p.part(n, (s * 6.4, 9.5, -.5), (-.25, 0, -s * .1), None, ("arm", PI if s < 0 else 0, 1))
        p.box(n, (-1.5, -1.5, -1.5), (3, 8, 3), wax)
        p.box(n, (-2.5, 6, -2.5), (5, 5, 5), wax)
        for k, x in enumerate((-2, 0, 1.6)):
            p.box(n, (x - .5, 11, -1.5 + k % 2), (1, 2 + k % 2, 1), drip)


@pal
def fenlure(p):
    skin, fin = M("2c3a34", "3a4c42", "8a9a70").spots("4a6a50", .1), M("4a6a4e", "6a8e62")
    y = 20
    p.part("head", (0, y, -7), anim=("look", 0, .7))
    p.box("head", (-3.5, -3, -6), (7, 4, 7), skin, Eyes(1, 3, "f4ffd0", (1, 1), "c8e070"))
    p.part("jaw", (0, 1, 0), (.28, 0, 0), "head", ("nod", 0, 1.5))
    p.box("jaw", (-3, 0, -6), (6, 2, 6), M("8a9a70", "a04a4a"))
    for x in (-2.5, -.5, 1.5):
        p.box("jaw", (x, -1.5, -5.8), (1, 2, 1), M("f0ead0"))
        p.box("head", (x + .5, .8, -5.8), (1, 1, 1), M("f0ead0"))
    # The false candle it holds over the water.
    p.part("rod", (0, -3, -2), (.35, 0, 0), "head", ("nod", 1, 1))
    p.box("rod", (-.5, -8, -.5), (1, 8, 1), skin)
    p.part("rod2", (0, -7.6, 0), (.9, 0, 0), "rod")
    p.box("rod2", (-.5, -6, -.5), (1, 6, 1), skin)
    p.part("lure", (0, -5.6, 0), (-1.25, 0, 0), "rod2", ("dangle", 0, 1))
    p.box("lure", (-1, -2, -1), (2, 5, 2), M("efe2c0", "fff4d8"))
    p.box("lure", (-1.5, -5, -1.5), (3, 3, 3), M("ffb030", "ffe88a", "ff7a1c").glow())
    p.box("lure", (-.5, -6, -.5), (1, 1, 1), M("fff4b8").glow())
    last, pivot = None, (0, y - .5, -7)
    for n, (w, long) in enumerate(((6, 6), (5, 6), (4, 6), (3, 6), (2, 5))):
        name = f"seg{n}"
        p.part(name, pivot, (0, .28 if n % 2 else -.28, 0), last, ("wave", n * .9, 1.2))
        p.box(name, (-w / 2, -w / 2, 0), (w, w, long), skin)
        p.box(name, (-.5, -w / 2 - 2, 0), (1, 2, long), fin)
        last, pivot = name, (0, 0, long - .6)
    p.box("seg4", (-.5, -3, 3), (1, 6, 4), fin)
    for s in (-1, 1):
        n = "fin_r" if s < 0 else "fin_l"
        p.part(n, (s * 3, y + 1, -5), (0, 0, s * .5), None, ("flap", 0 if s < 0 else PI, .6))
        p.box(n, (-4 if s < 0 else 0, -.5, -1.5), (4, 1, 4), fin)


@pal
def drownbell(p):
    bronze, green = M("6e7a5a", "8a9670", "4a5440").spots("5aa08a", .16).low("9aa678", 1), M("4a7a4a", "64985e", "9ab87a")
    # The bell stands on its crown, the open side looks up, and something looks out.
    for name, s in (("leg_r", -1), ("leg_l", 1)):
        p.part(name, (s * 4, 17, 2), (0, -s * .35, 0), None, ("leg", 0 if s < 0 else PI, .8))
        p.box(name, (-1.5, -1, -4), (3, 3, 7), green)
        p.box(name, (-1, 1, 1), (2, 5, 2), green)
        p.box(name, (-2, 6, -4), (4, 1, 7), green)
    p.part("bell", (0, 18, 0), anim=("nod", 0, .9))
    p.box("bell", (-2, -1, -2), (4, 2, 4), bronze)
    p.box("bell", (-4, -5, -4), (8, 4, 8), bronze)
    p.box("bell", (-5, -10, -5), (10, 5, 10), bronze.stripes("9aa678", 1, 5, 1, 2))
    for x, z, w, d in ((-6, -6, 12, 2), (-6, 4, 12, 2), (-6, -4, 2, 8), (4, -4, 2, 8)):
        p.box("bell", (x, -12, z), (w, 2, d), bronze.high("aab888", 1))
    p.box("bell", (-4, -10.6, -4), (8, 1, 8), M("10181a", "0c1416"))
    p.part("eye", (0, -11, 0), parent="bell", anim=("look", 0, .8))
    p.box("eye", (-3, -4.5, -3), (6, 6, 6), M("f0ecd8", "fbf8ea").spots("d88a7a", .05))
    p.box("eye", (-1.5, -3, -3.6), (3, 3, 1), M("e8a030", "f8c050").glow())
    p.box("eye", (-.5, -2.5, -4), (1, 2, 1), M("141010"))
    p.box("eye", (-3.5, -5, -3.4), (7, 2, 6), green)
    p.part("clapper", (0, 1, 0), (0, 0, 0), "bell", ("dangle", 0, 1.6))
    p.box("clapper", (-.5, 0, -.5), (1, 2, 1), M("3a3a34"))
    p.box("clapper", (-1, 2, -1), (2, 2, 2), M("3a3a34"))


@pal
def reedwitch(p):
    reed, dark = M("8a9a4e", "a8b866", "66743a").stripes("6e7e3c", 0, 3), M("4e5a30", "606e3e", "3a4424").stripes("5e6c3a", 0, 2)
    p.part("skirt", (0, 24, 0), anim=("twitch", 0, .6))
    p.box("skirt", (-5, -5, -4), (10, 5, 8), reed)
    p.box("skirt", (-4, -10, -3), (8, 5, 6), dark)
    p.part("body", (0, 14.5, 0), (.12, 0, 0))
    p.box("body", (-3, -7, -2), (6, 7, 4), reed)
    p.box("body", (-4, -7.5, -2.5), (8, 2, 5), dark)
    p.part("head", (0, -7, -.5), (-.12, 0, 0), "body", ("look", 0, 1))
    p.box("head", (-2.5, -5, -2.5), (5, 5, 5), M("a8a878", "b8b888"), Eyes(4, 1, "3a3a20", (1, 1), "3a3a20"))
    # Eyes of a dragonfly
    for s in (-1, 1):
        n = "eye_r" if s < 0 else "eye_l"
        p.part(n, (s * 2.2, -3.4, -1.6), (0, 0, s * .3), "head")
        p.box(n, (-1.5, -1.5, -2), (3, 3, 3), M("3ac0a8", "7ae8d0", "1c7a74").spots("b8fff0", .2).glow("b8fff0"))
    p.box("head", (-5, -6, -5), (10, 1, 10), dark)
    p.part("hat", (0, -6, 0), (-.18, 0, .08), "head", ("twitch", 1, .8))
    p.box("hat", (-3, -4, -3), (6, 4, 6), dark)
    p.box("hat", (-1.5, -8, -1), (3, 4, 3), dark)
    p.box("hat", (-.5, -11, .5), (1, 3, 1), M("7a4a2a"))
    for n, (x, z, tall) in enumerate(((-4, 2, 7), (4, 2, 9), (-3, 4, 9), (3, 4, 6))):
        p.part(f"cattail{n}", (x, -1, z), (-.15, 0, x * .06), "body", ("sway", n, .5))
        p.box(f"cattail{n}", (-.5, -tall - 5, -.5), (1, tall + 5, 1), reed)
        p.box(f"cattail{n}", (-1, -tall - 4, -1), (2, 4, 2), M("6a3e22", "80502e"))
    for s in (-1, 1):
        n = "arm_r" if s < 0 else "arm_l"
        p.part(n, (s * 4, 8.5, -.5), (-.7, 0, -s * .2), None, ("arm", PI if s < 0 else 0, .9))
        p.box(n, (-1, -1, -1), (2, 9, 2), reed)
        for k in (-1, 0, 1):
            p.box(n, (k * .9 - .5, 8, -.5), (1, 3, 1), dark)
    wings(p, M("a8d8c8", "c8f0e4").outer("5a9a8a", 1), 1, 8, 2.4, (8, 1, 3), -.5, None, 1.8)


@pal
def wickfather(p):
    root, stone = M("4a3828", "5c4834", "32261a").stripes("3c2c1e", 0, 4), M("7a7468", "928c7e", "565048").spots("66745a", .1)
    cloth, wax = M("8a2a30", "a43a3e", "641c22").stripes("d8a848", 1, 9, 1, 0), M("efe2c0", "fff4d8", "cdbb90")
    flame, core = M("ffa82c", "ffe07a", "ff6a18").glow(), M("fff4b8").glow()
    for n in range(6):
        a = PI * 2 * n / 6 + .5
        x, z = math.cos(a), math.sin(a)
        name = f"root{n}"
        p.part(name, (x * 6, 15, z * 5), (0, -a, 0), None, ("scuttle", n * PI, .8))
        p.box(name, (-2, -2, -1.5), (6, 3, 3), root)
        p.part(name + "b", (3.4, 0, 0), (0, 0, 0), name)
        p.box(name + "b", (-1, 0, -1), (3, 9, 2), root)
        p.box(name + "b", (1, 8, -1), (3, 1, 2), root)
    p.part("altar", (0, 16, 0), anim=("twitch", 0, .4))
    p.box("altar", (-6, -3, -5), (12, 4, 10), root)
    p.box("altar", (-7, -10, -5.5), (14, 7, 11), stone)
    p.box("altar", (-8, -12, -6.5), (16, 2, 13), stone)
    p.box("altar", (-4, -12.4, -7), (8, 9, 1), cloth)
    p.box("altar", (-4, -12.6, -7), (8, 1, 13), cloth)
    # The face in the middle of the altar cloth
    p.box("altar", (-2.5, -9.5, -7.6), (5, 4, 1), M("d8a848", "f0c870"), Eyes(1, 1, "1c0c08", (1, 2), "1c0c08"))
    p.part("head", (0, -12, 0), parent="altar", anim=("look", 0, .4))
    candles = ((0, 0, 4, 11), (-4.5, -2, 3, 7), (4.5, -2, 3, 8), (-3.5, 3.5, 3, 9), (3.6, 3.6, 3, 6), (-6.6, 1.8, 2, 4), (6.6, 1.6, 2, 5), (0, -4.6, 2, 4), (0, 4.8, 2, 7), (-6.4, -4.6, 2, 3), (6.4, -4.8, 2, 2))
    for n, (x, z, w, h) in enumerate(candles):
        p.box("head", (x - w / 2, -h, z - w / 2), (w, h, w), wax.high("fffaf0", 1))
        if w > 2:
            p.box("head", (x - w / 2 - .5, -h + 1, z - w / 2 - .5), (1, 4, 1), wax)
        f = f"flame{n}"
        p.part(f, (x, -h, z), (0, 0, 0), "head", ("pulse", n, 3))
        s = 3 if w == 4 else 2
        p.box(f, (-s / 2, -s - .6, -s / 2), (s, s, s), flame)
        p.box(f, (-.5, -s - 1.8, -.5), (1, 2, 1), core)
