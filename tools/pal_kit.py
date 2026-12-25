"""Box modelling kit: parts, boxes, automatic texture layout, painting and a preview renderer."""
import math
import random
import zlib

import numpy as np
from PIL import Image


def mix(a, b, t):
    return tuple(a[i] + (b[i] - a[i]) * t for i in range(3))


def mul(c, f):
    return tuple(max(0, min(255, x * f)) for x in c)


def hexc(s):
    return tuple(int(s[i:i + 2], 16) for i in (0, 2, 4))


class Mat:
    """Colour of a box. Patterns are functions of the texel position, so they run on around corners."""

    def __init__(self, side, top=None, bottom=None, noise=0.05):
        self.side = hexc(side)
        self.top = hexc(top) if top else mul(self.side, 1.08)
        self.bottom = hexc(bottom) if bottom else mul(self.side, 0.8)
        self.noise, self.patterns, self.shine, self.lit = noise, [], (), False

    def _with(self, pattern):
        m = Mat.__new__(Mat)
        m.__dict__ = dict(self.__dict__, patterns=self.patterns + [pattern])
        return m

    def stripes(self, color, axis=2, period=4, width=1, start=1, upper=1.0):
        c = hexc(color)
        return self._with(lambda p, s, r, f: c if (int(p[axis]) + start) % period < width and p[1] < s[1] * upper else None)

    def spots(self, color, density=0.12, size=1, upper=1.0):
        c, seed = hexc(color), len(self.patterns) * 77 + int(density * 1000)
        return self._with(lambda p, s, r, f: c if p[1] <= s[1] * upper and random.Random(
            f"{int(p[0] // size)},{int(p[1] // size)},{int(p[2] // size)},{seed},{r}").random() < density else None)

    def low(self, color, rows=1):
        c = hexc(color)
        return self._with(lambda p, s, r, f: c if p[1] >= s[1] - rows else None)

    def high(self, color, rows=1, jag=0):
        c = hexc(color)
        return self._with(lambda p, s, r, f: c if p[1] < rows + (random.Random(f"{int(p[0])},{int(p[2])},{r}").randrange(jag + 1) if jag else 0) else None)

    def back(self, color, size=2):
        """The end towards the tail."""
        c = hexc(color)
        return self._with(lambda p, s, r, f: c if p[2] >= s[2] - size else None)

    def front(self, color, size=2):
        c = hexc(color)
        return self._with(lambda p, s, r, f: c if p[2] < size else None)

    def ridge(self, color, width=2):
        """A band along the middle of the top."""
        c = hexc(color)
        return self._with(lambda p, s, r, f: c if f == "top" and abs(p[0] - s[0] / 2) < width / 2 else None)

    def outer(self, color, size=2):
        """Both ends along x, for wing tips."""
        c = hexc(color)
        return self._with(lambda p, s, r, f: c if min(p[0], s[0] - p[0]) < size else None)

    def glow(self, *colors):
        """These colours of the patterns (or everything) also go into the glowing texture."""
        m = self._with(lambda *_: None)
        m.shine = [hexc(c) for c in colors] or True
        return m

    def at(self, position, size, key, face, rng):
        self.lit = self.shine is True
        base = self.top if face == "top" else self.bottom if face == "bottom" else mix(mul(self.side, 1.05), mul(self.side, 0.84), position[1] / max(1, size[1]))
        for pattern in self.patterns:
            found = pattern(position, size, key, face)
            if found:
                self.lit = self.shine is True or found in self.shine
                base = found if face != "bottom" else mul(found, 0.85)
        return mul(base, 1 + rng.uniform(-self.noise, self.noise))


class Eyes:
    """Drawn on the front face. gap: free pixels between the eyes, y: first row."""

    def __init__(self, y=1, gap=2, iris="ffffff", size=(1, 2), pupil="17141c", mouth=None, nose=None, side=False):
        self.__dict__.update(y=y, gap=gap, iris=hexc(iris), size=size, pupil=hexc(pupil), mouth=mouth, nose=nose, side=side)


class Pal:
    def __init__(self, name):
        self.name, self.parts, self.boxes, self.order = name, {}, [], []
        self.hover = 0
        self.rng = random.Random(zlib.crc32(name.encode()))

    def part(self, name, pivot, rot=(0, 0, 0), parent=None, anim=None, scale=1):
        """anim: (kind, phase, amount), see PalModel.java. scale also counts for everything that hangs on the part."""
        self.parts[name] = dict(name=name, parent=parent, pivot=pivot, rot=rot, anim=anim, scale=(scale,) * 3)
        self.order.append(name)
        return name

    def box(self, part, pos, size, mat, eyes=None, uv=None):
        """uv: only for textures that were painted by hand."""
        self.boxes.append(dict(part=part, pos=pos, size=size, mat=mat, eyes=eyes, uv=uv))

    # ---- texture ----
    def layout(self):
        items = sorted(self.boxes, key=lambda b: -(b["size"][1] + b["size"][2]))
        for width, height in ((64, 64), (128, 64), (128, 128), (256, 128), (256, 256), (512, 256), (512, 512)):
            x = y = row = 0
            for b in items:
                w, h, d = b["size"]
                bw, bh = 2 * (w + d), h + d
                if x + bw > width:
                    x, y, row = 0, y + row, 0
                if y + bh > height or bw > width:
                    break
                b["uv"] = (x, y)
                x, row = x + bw, max(row, bh)
            else:
                self.size = (width, height)
                return
        raise ValueError(self.name + " does not fit")

    @staticmethod
    def faces(b):
        """name, u, v, w, h and texel -> position in the box (x right, y down, z back)."""
        (u, v), (w, h, d) = b["uv"], b["size"]
        return [("top", u + d, v, w, d, lambda i, j: (i, 0, d - j)), ("bottom", u + d + w, v, w, d, lambda i, j: (i, h, d - j)),
                ("west", u, v + d, d, h, lambda i, j: (0, j, d - i)), ("front", u + d, v + d, w, h, lambda i, j: (i, j, 0)),
                ("east", u + d + w, v + d, d, h, lambda i, j: (w, j, i)), ("back", u + 2 * d + w, v + d, w, h, lambda i, j: (w - i, j, d))]

    def paint(self):
        self.layout()
        img = Image.new("RGBA", self.size)
        self.glow_texture = Image.new("RGBA", self.size)
        px, shining = img.load(), self.glow_texture.load()
        for n, b in enumerate(self.boxes):
            for name, u, v, w, h, where in self.faces(b):
                for i in range(w):
                    for j in range(h):
                        p = where(i + 0.5, j + 0.5)
                        c = b["mat"].at(p, b["size"], n, name, self.rng)
                        if w > 3 and h > 3 and (i in (0, w - 1) or j == h - 1):
                            c = mul(c, 0.93)
                        px[u + i, v + j] = tuple(int(x) for x in c) + (255,)
                        if b["mat"].lit:
                            shining[u + i, v + j] = px[u + i, v + j]
            if b["eyes"]:
                self.face(px, b)
        self.texture = img
        return img

    def face(self, px, b):
        e, (w, h, d), (u, v) = b["eyes"], b["size"], b["uv"]
        u, v = u + d, v + d
        ew, eh = e.size

        def put(x, y, c):
            if 0 <= x < w and 0 <= y < h:
                px[u + x, v + y] = tuple(int(k) for k in c) + (255,)

        if e.side:
            for j in range(eh):
                for i in range(ew):
                    c = e.iris if i == 0 and j == 0 else e.pupil
                    px[u - 2 - i, v + e.y + j] = tuple(int(k) for k in c) + (255,)
                    px[u + w + 1 + i, v + e.y + j] = tuple(int(k) for k in c) + (255,)
        else:
            left = (w - e.gap) // 2 - ew
            for j in range(eh):
                for i in range(ew):
                    c = e.iris if (ew > 1 and i == 0) or (ew == 1 and j == 0 and eh > 1) else e.pupil
                    put(left + i, e.y + j, c)
                    put(w - 1 - left - i, e.y + j, c)
        if e.nose:
            for x in range((w - 1) // 2, w // 2 + 1):
                put(x, e.y + eh, hexc(e.nose))
        if e.mouth:
            for x in range(max(1, w // 2 - 2), min(w - 1, w - w // 2 + 2)):
                put(x, h - 1, hexc(e.mouth))

    # ---- output ----
    def json(self):
        parts = []
        for name in self.order:
            p = self.parts[name]
            out = {"name": name, "pivot": [round(x, 3) for x in p["pivot"]]}
            if p["parent"]:
                out["parent"] = p["parent"]
            if any(p["rot"]):
                out["rotation"] = [round(x, 3) for x in p["rot"]]
            if p["scale"] != (1, 1, 1):
                out["scale"] = p["scale"][0]
            if p["anim"]:
                kind, phase, amount = p["anim"]
                out["anim"] = {"kind": kind, "phase": round(phase, 3), "amount": amount}
            boxes = [{"uv": list(b["uv"]), "from": [round(x, 3) for x in b["pos"]], "size": list(b["size"])} for b in self.boxes if b["part"] == name]
            if boxes:
                out["boxes"] = boxes
            parts.append(out)
        return {"texture": list(self.size), "hover": self.hover, "parts": parts}

    def hitbox(self):
        """Width and height in blocks: a bit smaller than the model, because of tails, wings and ears."""
        low, high = np.full(3, 1e9), np.full(3, -1e9)
        for b in self.boxes:
            m = self.matrix(b["part"])
            for corner in np.ndindex(2, 2, 2):
                p = (m @ [*(b["pos"][i] + corner[i] * b["size"][i] for i in range(3)), 1])[:3]
                low, high = np.minimum(low, p), np.maximum(high, p)
        across, depth = high[0] - low[0], high[2] - low[2]
        width = min(1.5, max(0.5, math.sqrt(across * depth) / 16 * 0.75))
        height = min(1.9, max(0.5, (24 - low[1] + self.hover) / 16 * 0.85))
        return round(width * 20) / 20, round(height * 20) / 20

    # ---- preview ----
    def matrix(self, name):
        p = self.parts[name]
        rx, ry, rz = p["rot"]
        cx, sx, cy, sy, cz, sz = math.cos(rx), math.sin(rx), math.cos(ry), math.sin(ry), math.cos(rz), math.sin(rz)
        r = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]) @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
        m = np.eye(4)
        m[:3, :3], m[:3, 3] = r * p["scale"], p["pivot"]
        return self.matrix(p["parent"]) @ m if p["parent"] else m

    def preview(self, size=220, yaw=0.62, pitch=0.35, zoom=6.5, steps=6):
        tex = np.asarray(self.texture).astype(float)
        points, colors = [], []
        for b in self.boxes:
            m = self.matrix(b["part"])
            for name, u, v, w, h, where in self.faces(b):
                if not w * h:
                    continue
                i, j = np.meshgrid(np.arange(w * steps), np.arange(h * steps))
                fi, fj = (i.ravel() + 0.5) / steps, (j.ravel() + 0.5) / steps
                x, y, z = (np.broadcast_to(np.asarray(k, float), fi.shape) for k in where(fi, fj))
                pos = np.stack([x + b["pos"][0], y + b["pos"][1], z + b["pos"][2], np.ones_like(x)])
                light = {"top": 1.0, "front": 0.9, "back": 0.7, "west": 0.78, "east": 0.78, "bottom": 0.55}[name]
                texel = tex[(v + fj).astype(int), (u + fi).astype(int)]
                there = texel[:, 3] > 0
                points.append((m @ pos)[:3, there])
                colors.append(texel[there, :3] * light)
        p, c = np.concatenate(points, 1), np.concatenate(colors)
        p = p - (p.max(1, keepdims=True) + p.min(1, keepdims=True)) / 2
        x = p[0] * math.cos(yaw) - p[2] * math.sin(yaw)
        z = p[0] * math.sin(yaw) + p[2] * math.cos(yaw)
        y = p[1] * math.cos(pitch) - z * math.sin(pitch)
        depth = z * math.cos(pitch) + p[1] * math.sin(pitch)
        scale = min(zoom, (size - 12) / max(np.ptp(x), np.ptp(y)))
        sx = (size / 2 + (x - (x.max() + x.min()) / 2) * scale).astype(int)
        sy = (size / 2 + (y - (y.max() + y.min()) / 2) * scale).astype(int)
        out = np.zeros((size, size, 4), np.uint8)
        order = np.argsort(-depth)
        out[sy[order], sx[order], :3] = c[order]
        out[sy[order], sx[order], 3] = 255
        return Image.fromarray(out)
