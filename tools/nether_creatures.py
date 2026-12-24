"""The small helpers of the bosses of the Nether: a slime of the Vatmother and a hound of Morthane."""
from beast_models import SIDES
from nether_kit import PI, holes
from pal_kit import Mat as M, Pal


def vat_slime():
    p = Pal("vat_slime")
    skin = M("74c846", "a4ee6c", "4a9434").spots("8ede58", 0.25, 2).spots("5cae3c", 0.15, 3)
    core, bone, eye = M("c8f880", "f0ffc0", "8ce04c").glow(), M("e6dcbc", "f8f0d6", "b8aa84"), M("ff5a3c", "ffb060").glow()
    p.part("body", (0, 24, 0), (0, 0, 0), None, ("pulse", 0, 0.1))
    p.box("body", (-9, -4, -9), (18, 4, 18), skin)
    p.box("body", (-8, -13, -8), (16, 10, 16), skin)
    p.box("body", (-6, -16, -6), (12, 3, 12), skin)
    p.part("head", (0, -8, -3), (0.1, 0, 0.12), "body", ("nod", 1, 1.4))
    p.box("head", (-3.5, -4, -4), (7, 5, 6), bone)
    p.box("head", (-2.5, 1, -4), (5, 1, 5), bone)
    for x in (-2.6, 0.6):
        p.box("head", (x, -2.4, -4.4), (2, 2, 1), M("16240f"))
        p.box("head", (x + 0.5, -2, -4.7), (1, 1, 1), eye)
    c = p.part("core", (2, -6, 4), (0, 0, 0), "body", ("pulse", 2, 0.3))
    p.box(c, (-2, -2, -2), (4, 4, 4), core)
    for side, s in SIDES:
        a = p.part("arm_" + side, (s * 8, -7, -3), (-0.5, 0, -s * 0.6), "body", ("arm", 0 if s < 0 else PI, 0.8))
        p.box(a, (-2, -1, -2), (4, 8, 4), skin)
    p.paint()
    holes(p, ("body",), 0.24, 3)
    img, shine = p.texture.load(), p.glow_texture.load()
    for b in p.boxes:
        if b["part"] == "body" and b["size"] == (16, 10, 16):
            for face, u, v, w, h, _ in p.faces(b):
                if face == "front":
                    for i in range(3, w - 3):
                        for j in range(1, h - 1):
                            img[u + i, v + j] = shine[u + i, v + j] = (0, 0, 0, 0)
    return p


def root_hound():
    p = Pal("root_hound")
    bark = M("4a382c", "64503e", "30241c").stripes("3e2f25", 1, 3).spots("584536", 0.15, 2)
    leaf, red = M("8a4a24", "b46a34", "5c2e18").spots("a85c2c", 0.3, 2), M("7a2a20", "a4402c", "4e1a16").spots("96382a", 0.3, 2)
    thorn, bone, eye = M("2c2028", "44323e", "1a1218"), M("d8cdb4", "eee6d2", "aa9e84"), M("ff6a34", "ffd08c", "d03c18").glow()
    p.part("body", (0, 12, 0), (0, 0, 0), None, ("nod", 0, 0.4))
    p.box("body", (-3.5, -4, -8), (7, 7, 8), bark)
    p.box("body", (-2.5, -3, 0), (5, 5, 8), bark)
    p.box("body", (-1, 0, -4), (2, 2, 8), eye)
    for n in range(5):
        t = p.part(f"spine{n}", (0, -3.5 + n * 0.2, -7 + n * 3.4), (-0.7, 0, 0.2 * (-1) ** n), "body")
        p.box(t, (-1, -5 + n % 2, -0.5), (2, 5, 1), thorn if n % 2 else red)
        p.box(t, (-2.5, -2, 0), (5, 3, 1), leaf if n % 2 else red)
    p.part("head", (0, -2, -8), (0.05, 0, 0), "body", ("look", 0, 1))
    p.box("head", (-3, -4, -5), (6, 6, 6), bark)
    p.box("head", (-2.5, -2, -10), (5, 2, 6), bone)
    j = p.part("jaw", (0, 1, -4), (0.25, 0, 0), "head", ("nod", 0, 1.5))
    p.box(j, (-2, -0.5, -5), (4, 1, 6), bone)
    for s in (-1, 1):
        p.box("head", (s * 2 - 1, -2.6, -5.4), (2, 1, 1), eye)
        p.box("head", (s * 1.8 - 0.5, 0, -9.6), (1, 2, 1), bone)
        e = p.part(f"ear{s + 1}", (s * 2.4, -3.6, -1), (-0.5, 0, s * 0.45), "head")
        p.box(e, (-1, -6, -0.5), (2, 6, 1), thorn)
        p.box(e, (s * 0.6 - 0.5, -4, -0.5), (2, 1, 1), thorn)
    for side, s in SIDES:
        for name, z, phase in (("fore", -6, 0 if s < 0 else PI), ("hind", 6, PI if s < 0 else 0)):
            g = p.part(f"leg_{name}_{side}", (s * 3, 12, z), (-0.1 if name == "fore" else 0.12, 0, 0), None, ("leg", phase, 1))
            p.box(g, (-1.5, -2, -1.5), (3, 7, 3), bark)
            p.box(g, (-1, 5, -1), (2, 7, 2), thorn)
            p.box(g, (-1.5, 11, -2.5), (3, 1, 3), bone)
    t = p.part("tail", (0, -1, 8), (-0.6, 0, 0), "body", ("wave", 0, 0.5))
    p.box(t, (-1, -1, 0), (2, 2, 7), thorn)
    p.box(t, (-1.5, -1.5, 6), (3, 3, 4), leaf)
    p.paint()
    return p
