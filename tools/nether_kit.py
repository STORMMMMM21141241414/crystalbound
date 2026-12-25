"""What the models of the five bosses of the Nether share."""
import math
import random

from pal_kit import Mat

PI = math.pi


def holes(p, parts, share=0.3, size=2, keep=lambda box, face, i, j, w, h: False):
    """Cuts openings into the boxes of these parts, so that one can look into them. Call it after paint()."""
    img, shine = p.texture.load(), p.glow_texture.load()
    for n, b in enumerate(p.boxes):
        if b["part"] not in parts:
            continue
        for face, u, v, w, h, _ in p.faces(b):
            for i in range(w):
                for j in range(h):
                    # The edges stay, or it would look like loose dots.
                    if i in (0, w - 1) or j in (0, h - 1) or keep(b, face, i, j, w, h):
                        continue
                    if random.Random(f"{n},{face},{i // size},{j // size}").random() < share:
                        img[u + i, v + j] = shine[u + i, v + j] = (0, 0, 0, 0)


def chain(p, name, pivot, rot, parent, links, mat, size=2, anim=None):
    """Links that stand across each other, along -y."""
    p.part(name, pivot, rot, parent, anim)
    step = size + 2
    for n in range(links):
        y = -(n + 1) * step
        if n % 2:
            p.box(name, (-size / 2 - 1, y, -0.5), (1, step + 1, 1), mat)
            p.box(name, (size / 2, y, -0.5), (1, step + 1, 1), mat)
            p.box(name, (-size / 2, y, -0.5), (size, 1, 1), mat)
        else:
            p.box(name, (-0.5, y, -size / 2 - 1), (1, step + 1, 1), mat)
            p.box(name, (-0.5, y, size / 2), (1, step + 1, 1), mat)
            p.box(name, (-0.5, y, -size / 2), (1, 1, size), mat)


def star(n, count, turn=0.0):
    return (n + turn) * 2 * PI / count


def glowing(main, light, dark):
    return Mat(main, light, dark).glow()
