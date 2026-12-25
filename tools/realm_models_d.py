"""Models of Giant's Garden, Cloudstep Peaks and Abyss Gardens, see realm_models.py."""
import math

from pal_kit import Eyes, Mat
from pal_models import PI, biped, pal
from realm_models import sides

M = Mat


# ---- Giant's Garden ----
@pal
def aphidlancer(p):
    shell, belly, steel = M("7cb84c", "a4d86c", "588c34").spots("c4ec8c", .12), M("b4d888", "d0ecac"), M("a8b0b8", "dce4ec", "747c88")
    cloth, dark, eye = M("c44858", "e87080", "8c2c3c"), M("3c4430", "566048"), M("ffd860", "fff4b0").glow()
    # The aphid
    p.part("body", (0, 16.5, 0), anim=("nod", 0, .5))
    p.box("body", (-5, -4, -5), (10, 8, 8), shell)
    p.part("rear", (0, -.5, 2.4), (.2, 0, 0), "body", ("sway", 0, .5))
    p.box("rear", (-6, -5, 0), (12, 10, 9), shell)
    p.box("rear", (-4.5, -4, 8.4), (9, 7, 2), belly)
    for s, side in sides():
        p.part("pipe_" + side, (s * 3, -4, 6), (-.7, 0, s * .4), "rear", ("twitch", s, 2))
        p.box("pipe_" + side, (-1, -5, -1), (2, 5, 2), dark)
        for n, z in enumerate((-3.6, -.4, 3)):
            p.part(f"leg{n}_{side}", (s * 4.4, 17.6, z), (0, s * (1 - n) * .35, s * .8), None, ("scuttle", n * 2.1 + (0 if s < 0 else PI), 1))
            p.box(f"leg{n}_{side}", (-7 if s < 0 else 0, -1, -1), (7, 2, 2), dark)
    p.part("snout", (0, 16.6, -5), anim=("look", 0, .5))
    p.box("snout", (-3.5, -3, -5), (7, 6, 6), shell, Eyes(1, 3, "301c18", (2, 2), "ffffff", side=False))
    p.box("snout", (-4, -4, -4.6), (8, 3, 5), steel)
    p.box("snout", (-.5, -6, -5), (1, 3, 5), cloth)
    p.box("snout", (-.5, 3, -4.4), (1, 3, 1), dark)
    for s, side in sides():
        p.part("feeler_" + side, (s * 2, -3, -4.6), (.7, 0, s * .4), "snout", ("twitch", s, 1.4))
        p.box("feeler_" + side, (-.5, -7, -.5), (1, 7, 1), dark)
    p.box("body", (-5.5, -4.6, -3.6), (11, 4, 6), cloth)
    # The knight
    p.part("knight", (0, 12, -.6), (.12, 0, 0), None, ("nod", 1, .6))
    p.box("knight", (-3, -7, -2), (6, 7, 4), steel)
    p.box("knight", (-2, -6, -2.5), (4, 5, 1), cloth)
    p.part("helm", (0, -7, 0), (0, 0, 0), "knight", ("look", 0, 1))
    p.box("helm", (-2.5, -5, -2.5), (5, 5, 5), steel)
    p.box("helm", (-2, -3, -2.9), (4, 1, 1), eye)
    p.part("plume", (0, -5, 1), (-.5, 0, 0), "helm", ("sway", 0, 1.4))
    p.box("plume", (-1, -4, -1), (2, 4, 3), cloth)
    p.box("plume", (-1, -5, 1), (2, 3, 4), cloth)
    for s, side in sides():
        p.box("knight", (-5 if s < 0 else 2.5, -8, -2), (3, 3, 4), steel)
        p.part("shin_" + side, (s * 3.4, -1, -1), (-.5, 0, s * -.2), "knight")
        p.box("shin_" + side, (-1, 0, -1), (2, 6, 2), steel)
    p.part("arm_r", (-4, -6, -.6), (-1.2, .1, 0), "knight", ("arm", 0, .3))
    p.box("arm_r", (-1, -1, -1), (2, 6, 2), steel)
    p.part("lance", (0, 5, 0), (-.25, 0, 0), "arm_r")
    p.box("lance", (-1.5, -2, -1.5), (3, 2, 3), cloth)
    p.box("lance", (-1, 0, -1), (2, 9, 2), M("e8dcc0", "fff8e4").stripes("c44858", 1, 4, 2))
    p.box("lance", (-.5, 9, -.5), (1, 6, 1), steel)
    p.box("lance", (0, -8, -.5), (1, 7, 1), M("e8dcc0"))
    p.part("arm_l", (4, -6, -.6), (-.7, 0, -.3), "knight", ("arm", PI, .3))
    p.box("arm_l", (-1, -1, -1), (2, 6, 2), steel)
    p.box("arm_l", (.6, 0, -3.5), (1, 7, 7), cloth)
    p.box("arm_l", (1, 2, -1.5), (1, 3, 3), eye)


@pal
def weedtyrant(p):
    stem, leaf, gold, face = M("5c9c3c", "7cc050", "407428"), M("4c9038", "70bc4c", "346824"), M("ffc828", "ffe878", "e09010"), M("e8b060", "f8d090", "c08840")
    p.part("body", (0, 21, 0), anim=("sway", 0, .4))
    p.box("body", (-2, -10, -2), (4, 13, 4), stem)
    p.part("stem", (0, -9.4, 0), (.12, 0, 0), "body", ("sway", 1, .5))
    p.box("stem", (-1.5, -7, -1.5), (3, 8, 3), stem)
    # Jagged leaves in a ring on the ground
    for n in range(7):
        a = n * 2 * PI / 7
        p.part(f"leaf{n}", (2 * math.sin(a), 22, 2 * math.cos(a)), (0, a, 0), None, ("nod", n, .6))
        p.part(f"blade{n}", (0, 0, 0), (.32, 0, 0), f"leaf{n}")
        p.box(f"blade{n}", (-1.5, -.5, 0), (3, 1, 11), leaf)
        for z in (3, 7):
            p.box(f"blade{n}", (-3, -.4, z), (6, 1, 2), leaf)
    for s, side in sides():
        p.part("arm_" + side, (s * 1.6, -6, 0), (-.5, 0, -s * .9), "body", ("arm", PI if s < 0 else 0, .8))
        p.box("arm_" + side, (-1, 0, -1), (2, 8, 2), stem)
        p.part("paw_" + side, (0, 7.6, 0), (-.7, 0, s * .5), "arm_" + side)
        p.box("paw_" + side, (-2.5, 0, -1.5), (5, 5, 3), leaf)
        for x in (-2, 0, 2):
            p.box("paw_" + side, (x - .5, 5, -1), (1, 2, 1), M("f8f0d8"))
    p.part("head", (0, -7, -.4), anim=("look", 0, 1), parent="stem")
    for ring, (count, long, z, mat) in enumerate(((14, 10, 1.6, gold), (12, 8, 0, M("ffdc50", "fff0a0", "e8a820")))):
        for n in range(count):
            a = (n + ring * .5) * 2 * PI / count
            p.part(f"mane{ring}_{n}", (3 * math.sin(a), -4 - 3 * math.cos(a), z), (.15, 0, a), "head", ("nod", n + ring, 1.2))
            p.box(f"mane{ring}_{n}", (-1, -long + 3, -.5), (2, long - 2, 1), mat)
    p.box("head", (-4, -8, -4), (8, 8, 6), face, Eyes(2, 3, "fff4c0", (2, 2), "3c6c1c"))
    p.box("head", (-2.5, -4, -6), (5, 4, 3), M("f8e4c0", "fff4dc"))
    p.box("head", (-1.5, -4.6, -6.4), (3, 2, 1), M("6c3c28"))
    p.box("head", (-2, -.6, -5.6), (4, 1, 3), M("8c3434"))
    for x in (-2, 1):
        p.box("head", (x, -.4, -5.9), (1, 2, 1), M("ffffff"))
    for s, side in sides():
        p.box("head", (s * 4 - 1.5, -9.4, -1.5), (3, 3, 2), face)
    # Seeds that are already on their way
    for n, (x, y, z) in enumerate(((-9, -14, 4), (8, -17, 2), (3, -20, 6))):
        p.part(f"seed{n}", (x, 8 + y * .4, z), anim=("nod", n * 2, 1.4))
        p.box(f"seed{n}", (-.5, 0, -.5), (1, 4, 1), M("8c6c3c"))
        p.box(f"seed{n}", (-1.5, -1, -1.5), (3, 1, 3), M("f4f4ec", "ffffff"))


@pal
def pumpqueen(p):
    rind, cut, vine = M("e87c24", "f8a048", "b45414").stripes("c86418", 0, 3), M("ffd858", "fff8c0").glow(), M("4c8034", "70a84c", "345c20")
    skin, gown = M("f8c890", "ffe0b8", "d09860"), M("6c3428", "94503c", "4a2018")
    # The skirt is one enormous pumpkin with a carved face
    p.part("skirt", (0, 17, 0), anim=("sway", 0, .4))
    p.box("skirt", (-8, -5, -7), (16, 11, 14), rind)
    p.box("skirt", (-7, -7, -6), (14, 2, 12), rind)
    p.box("skirt", (-9, -3, -5), (18, 7, 10), rind)
    p.box("skirt", (-6, -3.6, -7.5), (12, 8, 1), rind)
    for x, y, w, h in ((-5, -2, 3, 2), (2, -2, 3, 2), (-5, 1.4, 10, 1), (-4, 2.4, 2, 1), (-1, 2.4, 2, 1), (2, 2.4, 2, 1), (-4, -3, 1, 1), (3, -3, 1, 1)):
        p.box("skirt", (x, y, -7.9), (w, h, 1), cut)
    p.part("body", (0, 10, 0), (0, 0, 0), None, ("nod", 0, .5))
    p.box("body", (-3, -7, -2), (6, 8, 4), gown)
    p.box("body", (-4, -1, -3), (8, 2, 6), vine)
    p.box("body", (-1, -6, -2.5), (2, 5, 1), cut)
    p.part("collar", (0, -6.6, 1.4), (-.25, 0, 0), "body")
    for n in range(5):
        a = (n - 2) * .5
        p.part(f"fan{n}", (a * 3, 0, 0), (0, 0, a), "collar")
        p.box(f"fan{n}", (-1.5, -6, -.5), (3, 6, 1), vine)
    p.part("head", (0, -7, 0), anim=("look", 0, 1), parent="body")
    p.box("head", (-3, -6, -3), (6, 6, 6), skin, Eyes(2, 2, "ffe060", (1, 2), "a03c10", mouth="a83c28"))
    p.box("head", (-4, -8, -3.4), (8, 3, 7), rind)
    p.box("head", (-3.6, -6, 1), (7, 6, 3), rind)
    p.box("head", (-1, -11, -1), (2, 3, 2), vine)
    for n in range(5):
        x = (n - 2) * 1.8
        p.box("head", (x - .5, -10 if n % 2 == 0 else -9, -3.6), (1, 2, 1), cut)
    for s, side in sides():
        p.part("lock_" + side, (s * 3.8, -4, 0), (0, 0, -s * .2), "head", ("sway", s, 1.2))
        p.box("lock_" + side, (-.5, 0, -.5), (1, 5, 1), vine)
        p.box("lock_" + side, (-1, 4, -1), (2, 2, 2), rind)
        p.part("arm_" + side, (s * 3.8, -6, 0), (-1.1 if s < 0 else -.6, 0, -s * .45), "body", ("arm", PI if s < 0 else 0, .8))
        p.box("arm_" + side, (-1.5, -1, -1.5), (3, 4, 3), rind)
        p.box("arm_" + side, (-1, 3, -1), (2, 5, 2), skin)
        p.part("pip_" + side, (0, 9.4, 0), (.4, .4, 0), "arm_" + side, ("pulse", s, 2))
        p.box("pip_" + side, (-1, -1, -.5), (2, 3, 1), cut)
        p.box("pip_" + side, (-.5, -3, -.5), (1, 2, 1), M("ff8c30").glow())
    for n in range(4):
        a = n * PI / 2 + .8
        p.part(f"vine{n}", (6 * math.sin(a), 22.6, 6 * math.cos(a)), (0, a, 0), None, ("sway", n, .8))
        p.box(f"vine{n}", (-.5, -.5, 0), (1, 1, 7), vine)
        p.box(f"vine{n}", (-2, -1, 5), (4, 1, 3), vine)


@pal
def snailmason(p):
    skin, belly = M("b8a078", "d4c09c", "907850").spots("8c7450", .14), M("d8c8a8", "ece0c8")
    brick, mortar, moss = M("a85c44", "c47c60", "804030").stripes("c8bcac", 1, 3), M("b4a898", "d0c6b8", "8c8274"), M("5c8c3c", "7cb050")
    p.part("body", (0, 21, 0), anim=("nod", 0, .3))
    p.box("body", (-4, -1, -9), (8, 4, 18), skin)
    p.box("body", (-3, 0, 9), (6, 3, 4), skin)
    p.box("body", (-4.5, 2, -9.5), (9, 1, 20), belly)
    p.part("neck", (0, 0, -7.6), (-.35, 0, 0), "body", ("sway", 0, .4))
    p.box("neck", (-3, -8, -3), (6, 9, 5), skin)
    p.part("head", (0, -7, -.6), (.35, 0, 0), "neck", ("look", 0, 1))
    p.box("head", (-3.5, -4, -4), (7, 5, 6), skin)
    p.box("head", (-2, -.6, -4.4), (4, 1, 1), M("6c5438"))
    for s, side in sides():
        p.part("stalk_" + side, (s * 2, -3.6, -2), (.2, 0, s * .25), "head", ("twitch", s, 1))
        p.box("stalk_" + side, (-.5, -6, -.5), (1, 6, 1), skin)
        p.box("stalk_" + side, (-1.5, -8, -1.5), (3, 3, 3), M("f8f0d8"))
        p.box("stalk_" + side, (-.5, -7.4, -1.9), (1, 2, 1), M("302418"))
    # The house: a garden wall that has been laid as a spiral
    p.part("house", (0, -1, 2), (0, 0, 0), "body", ("sway", 0, .25))
    p.box("house", (-6, -5, -6), (12, 5, 13), brick)
    p.box("house", (-6.5, -6, -6.5), (13, 1, 14), mortar)
    p.box("house", (-5, -11, -5), (10, 5, 11), brick)
    p.box("house", (-5.5, -12, -5.5), (11, 1, 12), mortar)
    p.box("house", (-3, -16, -3), (7, 4, 7), brick)
    p.box("house", (-3.5, -17, -3.5), (8, 1, 8), mortar)
    p.box("house", (-1, -20, 0), (3, 3, 3), brick)
    for x, y, z, w, h, d in ((-6.6, -4, -3, 1, 3, 4), (5.6, -9, -1, 1, 4, 4), (-5.5, -10, 2, 1, 3, 3), (2, -13, -5.6, 3, 1, 1)):
        p.box("house", (x, y, z), (w, h, d), moss)
    p.box("house", (-1.5, -4, -6.4), (3, 4, 1), M("6c4a2c", "8c6440"))
    p.box("house", (.4, -2.4, -6.8), (1, 1, 1), M("f0c850"))
    p.box("house", (-1.5, -10, -5.4), (3, 3, 1), M("ffe080", "fff4c0").glow())
    # The trowel
    p.part("trowel", (5.6, 19, -6), (-.6, -.3, -.7), None, ("arm", 0, .5))
    p.box("trowel", (-1, 0, -1), (2, 4, 2), skin)
    p.box("trowel", (-.5, 4, -.5), (1, 3, 1), M("6c4a2c"))
    p.box("trowel", (-2, 7, -.5), (4, 5, 1), M("b0b8c0", "e0e6ec"))


@pal
def scarecolossus(p):
    straw, cloth, patch = M("dcb858", "f0d480", "b08c38").stripes("c4a048", 0, 3), M("7c5438", "98704c", "5c3c28").spots("8c6444", .1), M("3c6c84", "5c90a8")
    wood, crow, eye = M("6c5034", "8c6c48", "4c3822"), M("20202c", "383848", "14141c"), M("ffc040", "fff0a0").glow()
    p.part("pole", (0, 15, 0))
    p.box("pole", (-1.5, -4, -1.5), (3, 13, 3), wood)
    p.box("pole", (-4, 8, -1), (8, 1, 2), straw)
    p.part("body", (0, 10, 0), anim=("sway", 0, .4))
    p.box("body", (-6, -11, -3.5), (12, 11, 7), cloth)
    p.box("body", (-5, 0, -3), (10, 3, 6), cloth)
    p.box("body", (-2, -9, -4), (4, 6, 1), straw)
    p.box("body", (3, -5, -3.9), (3, 3, 1), patch)
    p.box("body", (-6.4, -2, -4), (13, 1, 8), M("c8a868"))
    for n in range(7):
        x = -4.5 + n * 1.5
        p.part(f"straw{n}", (x, 3, (n % 3 - 1) * 1.6), (0, 0, x * -.05), "body", ("nod", n, 1.2))
        p.box(f"straw{n}", (-1, 0, -.5), (2, 3 + n % 3, 1), straw)
    p.part("bar", (0, -9, 0), (0, 0, .04), "body")
    p.box("bar", (-17, -1, -1), (34, 2, 2), wood)
    for s, side in sides():
        p.part("sleeve_" + side, (s * 6, -9, 0), (0, 0, 0), "body", ("nod", s, .6))
        p.box("sleeve_" + side, (-8 if s < 0 else 0, -2, -2.5), (8, 5, 5), cloth)
        p.box("sleeve_" + side, (-7 if s < 0 else 1, 2.6, -2), (6, 3, 4), cloth)
        for n in range(4):
            p.part(f"hand{n}_{side}", (s * 8, .4, (n - 1.5) * 1.3), (0, s * (n - 1.5) * -.2, s * (.2 + n % 2 * .3)), "sleeve_" + side, ("twitch", n + s, 1.5))
            p.box(f"hand{n}_{side}", (-5 if s < 0 else 0, -.5, -.5), (5, 1, 1), straw)
    p.part("head", (0, -11, -.4), (0, 0, .1), "body", ("look", 0, 1))
    p.box("head", (-4, -8, -4), (8, 8, 8), M("d4bc8c", "e8d4a8", "a89064"))
    p.box("head", (-4.6, -.8, -4.4), (9, 1, 9), M("c8a868"))
    for x in (-3, 1):
        p.box("head", (x, -5.6, -4.4), (2, 2, 1), eye)
    for x, y in ((-3, -2.4), (-1.6, -2), (0, -2), (1.4, -2), (2.4, -2.6)):
        p.box("head", (x, y, -4.4), (1, 1, 1), M("382818"))
    p.box("head", (-7, -9, -7), (14, 1, 14), M("5c4430", "785c40"))
    p.part("hat", (0, -9, 0), (-.12, 0, .1), "head")
    p.box("hat", (-4, -5, -4), (8, 5, 8), M("5c4430", "785c40"))
    p.box("hat", (-4.4, -2, -4.4), (9, 1, 9), M("a83c38"))
    p.box("hat", (-2, -9, -1), (4, 4, 5), M("5c4430", "785c40"))
    # The crows hold the strings
    for n, (x, y, z, turn) in enumerate(((-15, -16, 1, .4), (15, -18, 0, -.5), (-8, -28, 3, .9), (9, -29, 1, -.8), (0, -33, 4, .1))):
        name = f"crow{n}"
        p.part(name, (x, 10 + y, z), (0, turn, 0), None, ("nod", n * 1.7, 1.6))
        p.box(name, (-1.5, -1.5, -2.5), (3, 3, 5), crow)
        p.box(name, (-1, -3, -4), (2, 3, 3), crow)
        p.box(name, (-.5, -2, -6), (1, 1, 2), M("c8983c"))
        p.box(name, (-1.4, -2.6, -3.6), (1, 1, 1), eye)
        p.box(name, (.4, -2.6, -3.6), (1, 1, 1), eye)
        p.box(name, (-1, -1, 2.4), (2, 1, 3), crow)
        p.box(name, (-.1, 1.4, 0), (1, 6 if n < 2 else 8, 1), M("d8d0c0"))
        for s, side in sides():
            p.part(f"cw{n}_{side}", (s * 1.2, -1, -.6), (0, 0, s * -.35), name, ("flap", (0 if s < 0 else PI) + n, 1.6))
            p.box(f"cw{n}_{side}", (-5 if s < 0 else 0, -.5, -1.5), (5, 1, 4), crow)


# ---- Cloudstep Peaks ----
CLOUD = ("e8eef8", "ffffff", "b0bcd4")


def puffs(p, part, spots, mat):
    for x, y, z, w, h, d in spots:
        p.box(part, (x - w / 2, y - h / 2, z - d / 2), (w, h, d), mat)


@pal
def nimbusmonk(p):
    storm, dark, bolt = M("8c98b4", "c4ccdc", "5c6884"), M("6c7894", "98a4bc"), M("ffe858", "ffffff").glow()
    fur, face, robe, bead = M("a87444", "c89460", "7c5430"), M("f0c8a0", "ffe0c0"), M("e88830", "f8ac58", "b86018"), M("a03428", "d06048")
    p.hover = 3
    p.part("cloud", (0, 20, 0), anim=("sway", 0, .4))
    puffs(p, "cloud", ((0, 0, 0, 15, 5, 11), (-6, -1.6, 2, 7, 6, 7), (6, -1, -2, 7, 6, 7), (0, 1.4, 0, 11, 5, 8), (1, -1, 6, 7, 5, 6), (-8.6, .6, -1.6, 4, 3, 4), (9, .6, 2, 4, 3, 4)), storm)
    puffs(p, "cloud", ((-3, 3.4, -1, 5, 3, 4), (4, 3.4, 1, 4, 3, 4)), dark)
    for n, (x, z) in enumerate(((-3, -1), (4, 1))):
        p.part(f"bolt{n}", (x, 4.6, z), (0, 0, .2), "cloud", ("pulse", n * 2, 3))
        p.box(f"bolt{n}", (-1, 0, -.5), (2, 2, 1), bolt)
        p.box(f"bolt{n}", (-2, 2, -.5), (2, 2, 1), bolt)
    p.part("body", (0, 17.4, 0), (.05, 0, 0), None, ("nod", 0, .5))
    p.box("body", (-3.5, -9, -2.5), (7, 8, 5), robe)
    p.box("body", (-3.8, -9.2, -2.8), (3, 8, 6), fur)
    for s, side in sides():
        p.part("knee_" + side, (s * 2.4, -1, -1), (0, s * -.7, 0), "body")
        p.box("knee_" + side, (-7 if s < 0 else 0, -1.5, -1.5), (7, 3, 3), robe)
        p.part("foot_" + side, (s * 1, .6, -4), (0, s * .3, 0), "body")
        p.box("foot_" + side, (-1.5, -1, -1.5), (3, 2, 2), face)
    p.part("head", (0, -9, -.4), anim=("look", 0, 1), parent="body")
    p.box("head", (-3.5, -7, -3.5), (7, 7, 7), fur)
    p.box("head", (-2.5, -5.4, -4), (5, 5, 1), face, Eyes(1, 1, "ffffff", (1, 2), "482818", mouth="a06848"))
    p.box("head", (-2, -2.4, -4.6), (4, 2, 1), face)
    p.box("head", (-3.8, -6.4, -3.8), (8, 1, 8), M("f0c848", "fff0a0"))
    p.box("head", (-.5, -8.4, -1), (1, 2, 3), fur)
    for s, side in sides():
        p.box("head", (s * 4.4 - 1, -4.6, -1), (2, 3, 2), face)
        p.part("arm_" + side, (s * 4, -8, 0), (-.9, 0, s * .15), "body", ("arm", PI if s < 0 else 0, .6))
        p.box("arm_" + side, (-1, -1, -1), (2, 8, 2), fur)
        p.box("arm_" + side, (-1.5, 6.6, -1.5), (3, 2, 3), face)
    for n in range(8):
        a = n * PI / 4
        p.box("body", (3.2 * math.sin(a) - .75, -7 + 2.4 * max(0, math.cos(a)), -3 * math.cos(a) - .75), (2, 2, 2), bead)
    p.part("staff", (0, 7.4, 0), (1.1, 0, .9), "arm_r")
    p.box("staff", (-.5, -14, -.5), (1, 24, 1), M("b03828", "d86048"))
    p.box("staff", (-1, -15, -1), (2, 3, 2), M("f0c848", "fff0a0"))
    p.box("staff", (-1, 8, -1), (2, 3, 2), M("f0c848", "fff0a0"))
    p.part("tail", (0, -1.6, 2.4), (.7, 0, 0), "body", ("sway", 0, 1.2))
    p.box("tail", (-.5, -.5, 0), (1, 1, 7), fur)
    p.part("tail2", (0, 0, 6.6), (1, 0, 0), "tail", ("sway", 1, 1.2))
    p.box("tail2", (-.5, -.5, 0), (1, 1, 6), fur)


@pal
def skyscale(p):
    p.hover = 9
    scale, belly, cloud = M("6cb8d8", "a8e0f0", "4488b0").spots("d4f4ff", .2), M("e0f4fc", "ffffff"), M(*CLOUD)
    fin, eye = M("f0a0b0", "ffd0d8", "c07088"), M("ffe068", "ffffff").glow()
    p.part("head", (0, 11, -11), (.1, 0, 0), None, ("look", 0, .7))
    p.box("head", (-4, -4, -6), (8, 7, 8), scale)
    p.box("head", (-3, -1.6, -11), (6, 3, 6), scale)
    p.part("jaw", (0, 1.6, -4), (.2, 0, 0), "head", ("nod", 0, 1))
    p.box("jaw", (-2.5, 0, -6), (5, 2, 7), belly)
    for x in (-2.6, 1.6):
        p.box("head", (x, 1, -10.6), (1, 2, 1), M("ffffff"))
    for s, side in sides():
        p.box("head", (3.4 if s > 0 else -4.4, -3, -4.6), (1, 2, 2), eye)
        p.part("horn_" + side, (s * 2.4, -3.6, 0), (-.9, 0, s * .3), "head")
        p.box("horn_" + side, (-.5, -8, -.5), (1, 8, 1), belly)
        p.box("horn_" + side, (-.5, -5, -3), (1, 1, 3), belly)
        p.part("beard_" + side, (s * 3, .6, -9.6), (.2, s * -.6, 0), "head", ("sway", s, 1.4))
        p.box("beard_" + side, (-.5, -.5, 0), (1, 1, 11), cloud)
    puffs(p, "head", ((0, -4, 2, 9, 6, 5), (-4, -1, 3, 4, 6, 4), (4, -1, 3, 4, 6, 4)), cloud)
    last, pivot, rot = None, (0, 11.6, -9), (0, 0, 0)
    for n in range(7):
        w = (7, 8, 8, 7, 6, 5, 4)[n]
        name = f"seg{n}"
        p.part(name, pivot, ((.12, .1, -.2, -.22, .1, .16, .12)[n], (0, .3, .35, -.2, -.45, -.3, .3)[n], 0), last, ("wave", n * .8, .8))
        p.box(name, (-w / 2, -w / 2, 0), (w, w, 8), scale)
        p.box(name, (-w / 2 + 1, w / 2 - .6, .4), (w - 2, 1, 7), belly)
        p.box(name, (-.5, -w / 2 - 3, 1), (1, 3, 5), fin)
        if n in (1, 4):
            for s, side in sides():
                p.part(f"fin{n}_{side}", (s * w / 2, 0, 3), (0, s * -.5, s * .3), name, ("flap", 0 if s < 0 else PI, .8))
                p.box(f"fin{n}_{side}", (-7 if s < 0 else 0, -.5, -1), (7, 1, 5), fin)
        if n in (2, 5):
            puffs(p, name, ((-w / 2, 1, 4, 4, 4, 5), (w / 2, 2, 5, 4, 4, 5), (0, w / 2, 4, 6, 3, 6)), cloud)
        last, pivot = name, (0, 0, 7.4)
    p.part("tailfin", (0, 0, 7), (0, 0, 0), last, ("sway", 0, 1.4))
    p.box("tailfin", (-.5, -5, 0), (1, 10, 5), fin)
    p.box("tailfin", (-.5, -7, 4), (1, 5, 4), fin)
    p.box("tailfin", (-.5, 2, 4), (1, 5, 4), fin)


@pal
def peakoracle(p):
    p.hover = 3
    robe, trim, skin = M("7c7494", "a098b8", "585070"), M("e0c878", "f8e8b0"), M("c8b8a8", "e0d4c8")
    rock, snow, moss, eye = M("78808c", "9ca4b0", "545c68").spots("646c78", .16), M("f0f6fc", "ffffff"), M("6c9c50", "8cc06c"), M("fff0a0", "ffffff").glow()
    p.part("body", (0, 18, 0), anim=("nod", 0, .4))
    p.box("body", (-4.5, -9, -3), (9, 10, 6), robe)
    p.box("body", (-1, -9, -3.5), (2, 10, 1), trim)
    p.box("body", (-5, 0, -4), (10, 3, 8), robe)
    for s, side in sides():
        p.part("knee_" + side, (s * 3, 1, -1.5), (0, s * -.6, 0), "body")
        p.box("knee_" + side, (-8 if s < 0 else 0, -1.5, -2), (8, 4, 5), robe)
        p.part("arm_" + side, (s * 5, -7.6, 0), (-.85, 0, -s * .1), "body", ("nod", s, .6))
        p.box("arm_" + side, (-1.5, -1, -1.5), (3, 7, 3), robe)
        p.part("fore_" + side, (0, 5.6, 0), (-.7, 0, s * .75), "arm_" + side)
        p.box("fore_" + side, (-2, -.5, -2), (4, 4, 4), robe)
        p.box("fore_" + side, (-1, 3.4, -1), (2, 3, 2), skin)
    # The mountain it has thought about for too long
    p.part("head", (0, -9, 0), anim=("look", 0, .4), parent="body")
    p.box("head", (-7, -4, -5.5), (14, 4, 11), rock)
    p.box("head", (-5.5, -8, -4.5), (11, 4, 9), rock)
    p.box("head", (-4, -12, -3), (7, 4, 6), rock)
    p.box("head", (-2.5, -15, -2), (4, 3, 4), snow)
    p.box("head", (-1.5, -17, -1), (2, 2, 2), snow)
    p.box("head", (2, -11, -2), (4, 3, 4), rock)
    p.box("head", (2.6, -12, -1.4), (3, 1, 3), snow)
    for x, y, z, w, h, d in ((-7.4, -4.6, -5, 5, 1, 6), (3, -8.6, -4.6, 4, 1, 4), (4, -3, -5.8, 2, 3, 1), (-5.8, -7, -4.7, 2, 4, 1)):
        p.box("head", (x, y, z), (w, h, d), moss)
    for x in (-3.4, 1.4):
        p.box("head", (x, -5.4, -4.9), (2, 1, 1), eye)
    p.box("head", (-1, -5, -5.4), (2, 4, 1), rock)
    p.box("head", (-3, -2, -6), (6, 1, 1), M("40464e"))
    p.box("head", (-2.5, -1, -6), (5, 5, 1), moss)
    p.box("head", (-1.5, 4, -6), (3, 2, 1), moss)
    for n in range(5):
        a = n * 2 * PI / 5
        p.part(f"ring{n}", (11 * math.sin(a), -9 + (n % 2), 11 * math.cos(a)), (0, a, 0), "head", ("nod", n * 1.3, .8))
        puffs(p, f"ring{n}", ((0, 0, 0, 6, 2, 3), (1, -1, 0, 3, 2, 2)), M(*CLOUD))


@pal
def stairgolem(p):
    stone, step, glow = M("a4a8b0", "c8ccd4", "787c88").spots("8c909c", .14), M("c4beb0", "e4dfd4", "98917f"), M("8cd8ff", "e4f8ff").glow()
    def stairs(part, x, y, z, w, count, way=1, mat=step):
        """Steps that go up towards the back, or the front."""
        for n in range(count):
            p.box(part, (x - w / 2, y - (n + 1) * 2, z + way * n * 2 - 1), (w, 2, 3), mat)
    p.part("body", (0, 11, 0), anim=("sway", 0, .3))
    p.box("body", (-6, -6, -1), (12, 11, 6), stone)
    stairs("body", 0, 5, -5, 10, 5)
    p.box("body", (-7, -8, -3), (14, 3, 8), step)
    p.box("body", (-1, -4.6, -2.6), (2, 3, 1), glow)
    p.part("head", (0, -8, 1), anim=("look", 0, .6), parent="body")
    p.box("head", (-4, -3, -4), (8, 3, 7), stone)
    p.box("head", (-4, -5, -2), (8, 2, 5), step)
    p.box("head", (-4, -7, 0), (8, 2, 3), stone)
    for x in (-3, 1):
        p.box("head", (x, -2.4, -4.4), (2, 1, 1), glow)
    for s, side in sides():
        p.part("leg_" + side, (s * 3.4, 16, 1), anim=("leg", 0 if s < 0 else PI, .6))
        p.box("leg_" + side, (-2, 0, -2), (4, 4, 4), stone)
        p.box("leg_" + side, (-2.5, 4, -3), (5, 2, 6), step)
        p.box("leg_" + side, (-2.5, 6, -5), (5, 2, 8), step)
        p.part("arm_" + side, (s * 8.4, -6.4, 0), (-.15, 0, -s * .12), "body", ("arm", PI if s < 0 else 0, .6))
        p.box("arm_" + side, (-2.5, -3, -3), (5, 4, 6), step)
        for n in range(5):
            p.box("arm_" + side, (-2, 1 + n * 2.4, -2 - n * .7), (4, 2, 4), stone if n % 2 else step)
        p.box("arm_" + side, (-3, 13, -7), (6, 5, 6), stone)
        p.box("arm_" + side, (-3, 11, -4), (6, 2, 4), step)
    # Steps that are just looking for a new place
    for n, (x, y, z) in enumerate(((-9, -4, 4), (9, -8, 5), (3, -12, 5), (-4, -14, 3))):
        p.part(f"loose{n}", (x, 9 + y, z), (0, n * .8, 0), None, ("nod", n * 1.6, 1.4))
        p.box(f"loose{n}", (-2, -1, -1), (4, 2, 2), step)
        p.box(f"loose{n}", (-2, -2, 0), (4, 1, 1), step)


@pal
def jadegryph(p):
    jade, light, cloud = M("4cac84", "84dcb0", "307858").spots("a8f0cc", .14), M("9ce8c4", "d8fff0", "6cc49c"), M(*CLOUD)
    gold, dark, eye = M("e8c050", "fff0a8", "b08c2c"), M("2c5c4c", "407c68"), M("ffe858", "ffffff").glow()
    p.part("body", (0, 11, 0), anim=("nod", 0, .3))
    p.box("body", (-4.5, -4.5, -8), (9, 9, 9), jade)
    p.box("body", (-4, -4, 1), (8, 8, 8), M("d8e4dc", "f4fcf8", "a8bcb0"))
    puffs(p, "body", ((0, -3, -8, 12, 8, 6), (0, 2, -8.6, 9, 7, 5), (-5, 0, -6, 4, 8, 5), (5, 0, -6, 4, 8, 5), (0, -5.4, -4, 7, 4, 6)), cloud)
    p.part("neck", (0, 7.4, -7.6), (.3, 0, 0))
    p.box("neck", (-2.5, -8, -2.5), (5, 9, 5), jade)
    p.part("head", (0, -7.4, 0), (-.3, 0, 0), "neck", ("look", 0, 1))
    p.box("head", (-3.5, -6, -4), (7, 6, 7), jade)
    p.box("head", (-1.5, -4, -8), (3, 3, 5), gold)
    p.box("head", (-1, -2, -8.4), (2, 3, 1), gold)
    for s, side in sides():
        p.box("head", (2.8 if s > 0 else -3.8, -4.4, -3), (1, 2, 2), eye)
        p.box("head", (2.6 if s > 0 else -3.6, -5.4, -4), (1, 1, 4), dark)
        p.part("tuft_" + side, (s * 2.4, -5.4, 0), (-.6, 0, s * .35), "head", ("twitch", s, 1))
        p.box("tuft_" + side, (-1, -7, -.5), (2, 7, 1), light)
    puffs(p, "head", ((0, -5, 3, 7, 5, 4), (0, -1, 3.4, 8, 5, 4)), cloud)
    for s, side in sides():
        p.part("leg_f" + side, (s * 3, 14, -5.6), anim=("leg", 0 if s < 0 else PI, .8))
        p.box("leg_f" + side, (-1.5, 0, -1.5), (3, 9, 3), gold)
        for x in (-1.6, 0, 1.6):
            p.box("leg_f" + side, (x - .5, 8.4, -4), (1, 2, 4), gold)
        p.part("leg_b" + side, (s * 3, 13, 6), anim=("leg", PI if s < 0 else 0, .8))
        p.box("leg_b" + side, (-2, -1, -2.5), (4, 6, 5), M("d8e4dc", "f4fcf8", "a8bcb0"))
        p.box("leg_b" + side, (-1.5, 5, -1), (3, 6, 3), M("d8e4dc", "f4fcf8", "a8bcb0"))
        p.box("leg_b" + side, (-2, 9, -3), (4, 2, 5), cloud)
        p.part("wing_" + side, (s * 4, 7.4, -3), (.1, s * -.2, s * -.6), None, ("flap", 0 if s < 0 else PI, .6))
        p.box("wing_" + side, (-13 if s < 0 else 0, -1, -2), (13, 2, 4), jade)
        for n in range(7):
            long = 7 + n * 1.2 if n < 5 else 12 - (n - 4) * 1.5
            p.box("wing_" + side, (s * (1.6 + n * 1.85) - 1, -.4 + n % 2 * .3, 1.4), (2, 1, round(long)), light if n % 2 else jade)
        for n in range(4):
            p.box("wing_" + side, (s * (12.6 + n * 1.1) - .7, -.6, -2 + n * 2.6), (3, 1, 3), gold if n == 0 else light)
    p.part("tail", (0, 8.6, 8.6), (.5, 0, 0), None, ("sway", 0, .8))
    p.box("tail", (-1, -1, 0), (2, 2, 9), M("d8e4dc", "f4fcf8", "a8bcb0"))
    p.part("tail2", (0, 0, 8.6), (.5, 0, 0), "tail", ("sway", 1, .8))
    puffs(p, "tail2", ((0, 0, 2, 5, 5, 5), (0, -1, 5, 4, 4, 4)), cloud)
    p.box("tail2", (-.5, -.5, 6), (1, 1, 3), eye)


# ---- Abyss Gardens ----
@pal
def anemoknight(p):
    steel, dark = M("5c8c98", "90bcc4", "3c606c").spots("a88c70", .1), M("30505c", "4c7480")
    pink, tip = M("f07898", "ffb0c4", "b84c6c"), M("ffe8a0", "ffffff").glow()
    biped(p, (11, 11, 7), steel, (4, 7, 5), dark, (4, 10, 4), steel, (6, 5, 6), dark)
    p.box("body", (-6, -6.4, -4), (12, 4, 8), dark)
    for x, y, z in ((-4, 1, -4), (3, -1, -4), (-2, 4, -4), (5, 3, -1), (-6, 2, 1)):
        p.box("body", (x, y, z), (2, 2, 1), M("d8c8b0", "f0e4d0"))
    p.box("head", (-3.5, -3.6, -3.5), (7, 4, 7), steel)
    for x in (-2, 1):
        p.box("head", (x, -3, -3.9), (1, 1, 1), tip)
    p.box("head", (-4.5, -6, -4.5), (9, 3, 9), pink)
    for n in range(17):
        a, r = n * 2.4, .9 * math.sqrt(n) + .4
        x, z = r * math.sin(a), r * math.cos(a)
        name = f"tentacle{n}"
        p.part(name, (x, -5.6, z), (z * -.16, 0, x * .16), "head", ("nod", n * .9, 1.4))
        long = 7 - int(r * .7) + n % 2
        p.box(name, (-.5, -long, -.5), (1, long, 1), pink)
        p.box(name, (-1, -long - 1, -1), (2, 2, 2), tip if n % 3 == 0 else M("ffc0d0", "ffe0e8"))
    for s, side in sides():
        p.box("arm_" + side, (-3, -4, -3), (6, 5, 6), steel)
        p.box("arm_" + side, (-2.5, 7, -2.5), (5, 3, 5), dark)
        p.box("arm_" + side, (-1, -6, -1), (2, 2, 2), pink)
        p.box("leg_" + side, (-2.5, 4, -4), (5, 3, 7), steel)
    p.part("blade", (0, 9, 0), (-1.3, 0, 0), "arm_r")
    p.box("blade", (-.5, -3, -.5), (1, 5, 1), dark)
    p.box("blade", (-3, 2, -1), (6, 1, 2), M("d8c8b0", "f0e4d0"))
    p.box("blade", (-1.5, 3, -.5), (3, 13, 1), M("f08c70", "ffc0a8", "c05c48"))
    for y in (5, 9, 13):
        p.box("blade", (1.4 if y % 4 == 1 else -3.4, y, -.5), (2, 1, 1), M("f08c70", "ffc0a8"))
    p.part("shield", (2.4, 6, 0), (0, 0, 0), "arm_l")
    p.box("shield", (0, -5, -5), (1, 10, 10), M("e8d8c0", "fff4e0", "b8a488").stripes("d0b898", 2, 2))
    p.box("shield", (.5, -1.5, -1.5), (1, 3, 3), pink)


@pal
def lanternbride(p):
    p.hover = 4
    gown, veil, hem = M("48587c", "7088ac", "283450"), M("a8c8f8", "e4f0ff", "7898d8"), M("88f0ff", "e0ffff").glow()
    skin, eye, dark = M("c0d4e0", "e0ecf4", "94acc0"), M("ffe898", "ffffff").glow(), M("1c2438")
    p.part("body", (0, 12, 0), (.08, 0, 0), None, ("sway", 0, .6))
    p.box("body", (-2.5, -6, -1.5), (5, 7, 3), gown)
    p.box("body", (-3.5, 1, -2.5), (7, 3, 5), gown)
    p.box("body", (-4.5, 4, -3.5), (9, 3, 7), gown)
    for n in range(8):
        a = n * PI / 4
        p.part(f"hem{n}", (3.6 * math.sin(a), 6.6, 2.8 * math.cos(a)), (math.cos(a) * .2, 0, -math.sin(a) * .2), "body", ("nod", n, 1.2))
        p.box(f"hem{n}", (-1.5, 0, -.5), (3, 4 + n % 2 * 2, 1), gown)
        p.box(f"hem{n}", (-.5, 4 + n % 2 * 2, -.5), (1, 1, 1), hem)
    p.part("head", (0, -6, 0), anim=("look", 0, 1), parent="body")
    p.box("head", (-2.5, -5, -2.5), (5, 5, 5), skin)
    p.box("head", (-2, -3.4, -2.9), (1, 2, 1), dark)
    p.box("head", (1, -3.4, -2.9), (1, 2, 1), dark)
    p.box("head", (-1.5, -1, -2.9), (3, 1, 1), M("f0f8ff"))
    # The jellyfish that is her veil
    p.part("bell", (0, -4.6, .4), anim=("pulse", 0, .8), parent="head")
    p.box("bell", (-4.5, -3, -4), (9, 3, 9), veil)
    p.box("bell", (-3.5, -5, -3), (7, 2, 7), veil)
    p.box("bell", (-2, -6, -1.6), (4, 1, 4), hem)
    for n in range(13):
        a = .75 + n * (2 * PI - 1.5) / 12
        long = 12 + (n * 7) % 6
        p.part(f"veil{n}", (4 * -math.sin(a), -4.8, .4 - 4 * math.cos(a)), (math.cos(a) * -.06, 0, 0), "head", ("nod", n * .7, 1))
        p.box(f"veil{n}", (-.5, 0, -.5), (1, long, 1), veil if n % 3 else hem)
    p.part("rod", (0, -5.6, -2), (.85, 0, 0), "head", ("nod", 1, 1))
    p.box("rod", (-.5, -7, -.5), (1, 7, 1), gown)
    p.part("light", (0, -7, 0), (0, 0, 0), "rod", ("pulse", 0, 1.6))
    p.box("light", (-1.5, -2, -1.5), (3, 3, 3), eye)
    for s, side in sides():
        p.part("arm_" + side, (s * 3, -5, -.4), (-1.05, 0, s * .5), "body", ("nod", s, .6))
        p.box("arm_" + side, (-.75, 0, -.75), (2, 8, 2), skin)
        for x in (-.8, .8):
            p.box("arm_" + side, (x - .3, 8, 0), (1, 3, 1), dark)
    for n, (x, y) in enumerate(((-1.4, 8), (0, 9), (1.2, 8))):
        p.box("arm_r", (x - .5, y, -1.6), (2, 2, 2), (M("f8a0c0"), eye, M("d0a0f8"))[n])


@pal
def hydrocherub(p):
    p.hover = 3
    white, blue, gold = M("f0f8ff", "ffffff", "b8d8f0"), M("58b0e8", "98d8ff", "3880b8"), M("ffe070", "fffce0").glow()
    # Three little angelfish, each with a halo of its own
    for n, (x, y, z, turn, size) in enumerate(((0, 12, -4, 0, 1), (-7, 16, 3, .35, .8), (7, 17, 4, -.35, .8))):
        b = f"body{n}"
        a = M("58b0e8", "98d8ff", "3880b8") if n == 0 else M("7cc8d8", "b8f0f4", "4c94a8") if n == 1 else M("8c9cf0", "c4ccff", "606cc0")
        k = 1 if n == 0 else 0
        p.part(b, (x, y, z), (0, turn, 0), None, ("nod", n * 2, 1))
        p.box(b, (-1.5 - k * .5, -3 - k, -4 - k), (3 + k, 6 + 2 * k, 7 + 2 * k), white.stripes("58b0e8", 2, 4, 2) if n == 0 else white, Eyes(2, 1 if n else 2, "ffffff", (1, 2), "203858"))
        p.box(b, (-.5, -8 - k, -1), (1, 5, 4), a)
        p.box(b, (-.5, -10 - k, 1), (1, 3, 3), a)
        p.box(b, (-.5, 3 + k, -1), (1, 5, 4), a)
        p.box(b, (-.5, 7 + k, 1), (1, 3, 3), a)
        p.part(f"tail{n}", (0, 0, 3 + k), (0, 0, 0), b, ("sway", n, 2.4))
        p.box(f"tail{n}", (-.5, -1.5, 0), (1, 3, 3), white)
        p.box(f"tail{n}", (-.5, -4, 2), (1, 8, 3), a)
        for s, side in sides():
            p.part(f"wing{n}_{side}", (s * (1.4 + k * .5), -.6, -.6), (.2, s * -.5, s * -.4), b, ("flap", (0 if s < 0 else PI) + n, 1.8))
            p.box(f"wing{n}_{side}", (-5 if s < 0 else 0, -.5, -1), (5, 1, 3), white)
            p.box(f"wing{n}_{side}", (-7 if s < 0 else 4, -.5, 0), (3, 1, 3), white)
        h = f"halo{n}"
        p.part(h, (0, -10.5 - k * 2, -1), (.2, 0, 0), b, ("spin_y", 0, .8))
        for hx, hz, w, d in ((-2, -3, 4, 1), (-2, 2, 4, 1), (-3, -2, 1, 4), (2, -2, 1, 4)):
            p.box(h, (hx, -.5, hz), (w, 1, d), gold)


@pal
def trenchwyrm(p):
    skin, belly = M("5c4c6c", "7c6c90", "40344c").spots("8c7ca0", .12), M("c0a8a8", "dcc8c4")
    coral = [M("f07058", "ffa890", "b84838"), M("f0a050", "ffcc88", "b87430"), M("e060a0", "ff9ccc", "a83c74")]
    tooth, eye = M("f4ecd8", "ffffff"), M("70ffe0", "e0fff8").glow()
    p.part("neck", (0, 17, -6), (-.6, 0, 0), None, ("sway", 0, .5))
    p.box("neck", (-5, -5, -9), (10, 10, 11), skin)
    p.box("neck", (-6, -6, -7), (12, 5, 6), coral[0])
    p.part("head", (0, 0, -8.6), (.55, 0, 0), "neck", ("look", 0, .8))
    p.box("head", (-4.5, -4.5, -4), (9, 9, 5), skin)
    p.box("head", (-3, -3, -4.6), (6, 6, 1), M("a83450", "701c34"))
    for x, y in ((-4, -5), (3, -5), (-1, -5.4)):
        p.box("head", (x, y, -2.6), (2, 1, 2), eye)
    # Three jaws around one throat
    for n in range(3):
        a = n * 2 * PI / 3
        p.part(f"hinge{n}", (0, 0, -3.6), (0, 0, a), "head")
        p.part(f"jaw{n}", (0, -3.6, 0), (-.55, 0, 0), f"hinge{n}", ("nod", n * .6, 1.6))
        p.box(f"jaw{n}", (-3, -1.5, -8), (6, 3, 8), skin)
        p.box(f"jaw{n}", (-2, -2, -10), (4, 3, 3), coral[n])
        for z in (-9, -6.4, -3.8):
            for x in (-2.6, 1.6):
                p.box(f"jaw{n}", (x, 1.4, z), (1, 2, 1), tooth)
    last, pivot = None, (0, 18.6, -5.4)
    for n, w in enumerate((11, 11, 10, 8, 6)):
        name = f"seg{n}"
        p.part(name, pivot, (0, (.25, -.4, .5, -.45, .4)[n], 0), last, ("wave", n * .9, .8))
        p.box(name, (-w / 2, 5.4 - w, 0), (w, w, 8), skin)
        p.box(name, (-w / 2 + 1, 4.6, .5), (w - 2, 1, 7), belly)
        p.box(name, (-w / 2 - .6, 4.6 - w, 1), (w + 1, 5, 5), coral[n % 3])
        for k in range(3):
            c = coral[(n + k + 1) % 3]
            x = (k - 1) * w * .32
            h = 3 + (n * 5 + k * 3) % 4
            p.box(name, (x - .5, 4.6 - w - h, 2 + k), (1, h, 1), c)
            p.box(name, (x - 1.5, 4.6 - w - h + 1, 2 + k), (3, 1, 1), c)
        last, pivot = name, (0, 0, 7.4)


@pal
def gardenmaw(p):
    hide, belly, mouth = M("2c4c5c", "44707c", "1c3040").spots("3c6070", .16), M("7898a0", "9cb8bc"), M("d04c70", "f080a0", "8c2c48")
    tooth, sand = M("e8f4e8", "ffffff"), M("d8c890", "f0e4b8", "ac9c68")
    weed, glow = M("48a868", "80dc98", "2c7444"), M("90fff0", "ffffff").glow()
    p.hover = 1
    p.part("body", (0, 15, 0), anim=("nod", 0, .3))
    p.box("body", (-10, -5, -7), (20, 11, 14), hide)
    p.box("body", (-8, -7, -6), (16, 2, 13), hide)
    p.box("body", (-8, 6, -5), (16, 1, 11), belly)
    p.part("rear", (0, 0, 6.4), (0, 0, 0), "body", ("sway", 0, .8))
    p.box("rear", (-6, -4, 0), (12, 8, 7), hide)
    p.part("tail", (0, 0, 6.4), (0, 0, 0), "rear", ("sway", 1, 1))
    p.box("tail", (-2, -2, 0), (4, 4, 4), hide)
    p.box("tail", (-.5, -6, 3), (1, 12, 6), M("54a0a8", "90d8d8"))
    p.box("body", (-9, -2, -7.6), (18, 7, 1), mouth)
    for n in range(8):
        x = -8.4 + n * 2.2
        p.box("body", (x, -3 + (abs(n - 3.5) > 3) * 1, -9), (1, 4 if n % 2 else 3, 1), tooth)
    p.box("body", (-10, -5, -9), (20, 3, 3), hide)
    p.part("jaw", (0, 4, -6), (.22, 0, 0), "body", ("nod", 0, .9))
    p.box("jaw", (-10.5, 0, -6), (21, 4, 8), hide)
    p.box("jaw", (-9, -.4, -5), (18, 1, 6), mouth)
    for n in range(9):
        x = -9.4 + n * 2.2
        p.box("jaw", (x, -4 + n % 2, -6), (1, 4 - n % 2, 1), tooth)
    for s, side in sides():
        p.box("body", (5 if s > 0 else -8, -8.4, -8), (3, 3, 3), hide)
        p.box("body", (5.6 if s > 0 else -7.6, -7.6, -8.4), (2, 2, 1), M("fff080", "ffffff").glow())
        p.part("fin_" + side, (s * 9.6, 2, 0), (0, s * -.35, s * .25), "body", ("flap", 0 if s < 0 else PI, .5))
        p.box("fin_" + side, (-7 if s < 0 else 0, -.5, -3), (7, 1, 7), M("54a0a8", "90d8d8"))
    # The garden
    p.box("body", (-7, -8, -4), (14, 1, 10), sand)
    p.box("rear", (-4, -5, 0), (8, 1, 6), sand)
    for n, (x, z, h) in enumerate(((-5, 4, 9), (5.4, 3, 8), (-1, 5, 11), (3, -2, 6))):
        last, pivot = "body", (x, -7.6, z)
        for k in range(3):
            name = f"weed{n}_{k}"
            p.part(name, pivot, ((.06, -.1, .12)[k], 0, .1 if (n + k) % 2 else -.1), last, ("sway", n + k, 1))
            p.box(name, (-1, -h / 3 - .4, -.5), (2, round(h / 3) + 1, 1), weed)
            last, pivot = name, (0, -h / 3, 0)
        p.box(last, (-1, -h / 3 - 2, -1), (2, 2, 2), glow if n % 2 == 0 else M("f088c0", "ffc0e0"))
    for x, z, mat in ((-3, -1, M("f07058", "ffa890")), (0, 1, M("f0a050", "ffcc88")), (5, -3, M("b070e0", "d8a8ff"))):
        p.box("body", (x - 1, -11, z - 1), (2, 3, 2), mat)
        p.box("body", (x - 2, -10.6, z - .5), (4, 1, 1), mat)
        p.box("body", (x - .5, -12, z - .5), (1, 1, 1), mat)
    # The lamp in front of the mouth is a flower
    p.part("rod", (0, -6.6, -6), (.55, 0, 0), "body", ("nod", 1, .7))
    p.box("rod", (-.5, -9, -.5), (1, 9, 1), hide)
    p.part("rod2", (0, -8.6, 0), (1.35, 0, 0), "rod", ("nod", 2, .9))
    p.box("rod2", (-.5, -7, -.5), (1, 7, 1), hide)
    p.part("bloom", (0, -7, 0), (.6, 0, 0), "rod2", ("pulse", 0, 1.4))
    p.box("bloom", (-1.5, -3, -1.5), (3, 3, 3), glow)
    for n in range(5):
        a = n * 2 * PI / 5
        p.part(f"petal{n}", (1.4 * math.sin(a), -.4, 1.4 * math.cos(a)), (0, a, 0), "bloom")
        p.part(f"petalb{n}", (0, 0, 0), (-.5, 0, 0), f"petal{n}")
        p.box(f"petalb{n}", (-1.5, -.5, 0), (3, 1, 4), M("f088c0", "ffc0e0", "b85890"))
