"""The sky of the last fight: “His” eyes, the giant shadow behind Herald of the Cosmos, and the texts of the fight and its settings.

    python3 tools/herald.py
"""
import json
import math
import random
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

from make_textures import save

RES = Path(__file__).parents[1] / "src/main/resources"

TEXTS = {
    "entity.crystalbound.floating_piece": "Piece of the Island",
    "entity.crystalbound.herald_wing": "Wing of Herald of the Cosmos",
    "message.crystalbound.items_kept": "Your items wait for you here",
    "message.crystalbound.scene.skip": "Sneak to skip",
    "screen.crystalbound.settings": "Settings",
    "screen.crystalbound.settings.eyes": "Fewer eyes in the sky",
    "screen.crystalbound.settings.eyes.info": "“His” eyes are part of the last fight, so some of them always stay",
    "screen.crystalbound.settings.shake": "Less shaking",
    "screen.crystalbound.settings.shake.info": "Bosses shake the view less, and the picture never stops for a moment",
    "screen.crystalbound.settings.effects": "Fewer effects",
    "screen.crystalbound.settings.effects.info": "Fewer flying stones when the ground breaks",
    "screen.crystalbound.settings.on": "On",
    "screen.crystalbound.settings.off": "Off",
}


# ---- eyes ----
# Half the height of the opening in each column of an eye, from its left corner to its middle, in pixels.
OPEN = (0, 1, 2, 2, 3, 4, 4, 5, 5, 6, 6, 6, 7, 7, 7)
HALF = (0, 0, 1, 1, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4)
SLIT = (0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 2)


def eyes():
    """
    All eyes share this picture of 128 x 64: three openings of 32 x 16, the iris of 12 x 12, a white spot, and the light around an eye of 64 x 32.
    Large pixels on purpose, they belong to the world.
    """
    img = Image.new("RGBA", (128, 64))
    for frame, shape in enumerate((OPEN, HALF, SLIT)):
        half = [shape[min(x - 1, 30 - x)] if 1 <= x <= 30 else -1 for x in range(32)]
        for x in range(1, 31):
            for y in range(16):
                off = abs(y - 7.5) - 0.5
                if off > half[x]:
                    continue
                beside = min(half[x - 1], half[x + 1])
                edge = off == half[x] or off > beside
                light = 1 - abs(x - 15.5) / 30
                if edge:
                    # Lighter on top, and never the same twice in a row.
                    pixel = (142, 66, 236) if (x // 2 + y) % 3 else (112, 44, 200)
                    if y > 7:
                        pixel = tuple(int(c * 0.86) for c in pixel)
                elif off >= half[x] - 1:
                    pixel = (64, 22, 122)
                else:
                    pixel = (int(24 + 16 * light), int(5 + 4 * light), int(48 + 30 * light))
                img.putpixel((frame * 32 + x, y), pixel + (255,))
    for y in range(12):
        for x in range(12):
            # A block with cut corners, bright on the left, and a dark slit from top to bottom.
            if (x in (0, 11)) and (y in (0, 1, 10, 11)):
                continue
            f = x / 11
            pixel = tuple(int(a + (b - a) * f) for a, b in zip((214, 92, 255), (112, 34, 206)))
            if y in (0, 11) or x == 11:
                pixel = tuple(int(c * 0.62) for c in pixel)
            elif (x * 7 + y * 5) % 11 == 0:
                pixel = tuple(min(255, int(c * 1.22)) for c in pixel)
            if 5 <= x <= 7 and 1 <= y <= 10:
                pixel = (14, 2, 30) if x != 7 else (40, 8, 78)
            img.putpixel((96 + x, y), pixel + (255,))
    for y in range(8):
        for x in range(112, 120):
            img.putpixel((x, y), (255, 255, 255, 255))
    for y in range(32):
        for x in range(64):
            far = math.hypot((x - 31.5) / 32, (y - 15.5) / 16)
            alpha = max(0, 1 - far) ** 1.6 * 0.62
            img.putpixel((x, 32 + y), (116, 44, 226, int(255 * alpha)))
    save(img, "environment/eyes.png")


# ---- the shadow ----
WIDE, HIGH = 640, 320
BIG = 3


def limb(draw, points, widths):
    """A bent limb that gets thinner."""
    for (a, b), (w, v) in zip(zip(points, points[1:]), zip(widths, widths[1:])):
        steps = 40
        for i in range(steps + 1):
            t = i / steps
            x, y, r = a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, (w + (v - w) * t) / 2
            draw.regular_polygon((x * BIG, y * BIG, r * BIG * 1.1), 6, fill=255)


def spike(draw, root, angle, length, width, tip=0.35):
    dx, dy = math.sin(angle), -math.cos(angle)
    x, y = root
    w, v = width / 2, width / 2 * tip
    draw.polygon([(BIG * a, BIG * b) for a, b in ((x - dy * w, y + dx * w), (x + dy * w, y - dx * w), (x + dx * length + dy * v, y + dy * length - dx * v), (x + dx * length - dy * v, y + dy * length + dx * v))], fill=255)


def hand(draw, at, angle, size, spread=0.34):
    draw.regular_polygon((at[0] * BIG, at[1] * BIG, size * 0.5 * BIG), 6, fill=255)
    for i in range(5):
        a = angle + (i - 2) * spread
        knee = (at[0] + math.sin(a) * size * 0.75, at[1] - math.cos(a) * size * 0.75)
        limb(draw, [at, knee], [size * 0.32, size * 0.2])
        spike(draw, knee, a + (0.42 if i > 2 else -0.2), size * 0.75, size * 0.2, 0.1)


def gilded(mask, inside):
    """Black, a thin golden edge, gold that glows through the gaps and a faint light around everything."""
    small = mask.resize((mask.width // BIG, mask.height // BIG), Image.LANCZOS).point(lambda v: 255 if v > 127 else 0)
    solid = np.asarray(small) > 0
    grown = np.asarray(small.filter(ImageFilter.MaxFilter(3))) > 0
    near = np.asarray(small.filter(ImageFilter.GaussianBlur(9))).astype(float) / 255
    close = np.asarray(small.filter(ImageFilter.GaussianBlur(3))).astype(float) / 255
    out = np.zeros(solid.shape + (4,), np.uint8)
    glow = np.clip(near * 0.5 + close * 0.35, 0, 1) * (0.55 + 0.45 * inside)
    out[..., :3] = (214, 158, 58)
    out[..., 3] = (glow * 255).astype(np.uint8)
    edge = grown & ~solid
    out[edge] = (246, 200, 96, 255)
    out[solid] = (2, 1, 4, 255)
    return Image.fromarray(out)


def shadow():
    """
    A giant without a face: a crown of spikes, a torn cloak of wings, and many arms. The arm that is raised has a picture of its own next to it, because it
    moves. Pixels of the picture are about a fifth of a block.
    """
    rng = random.Random(5)
    mask = Image.new("L", (WIDE * BIG, HIGH * BIG))
    d = ImageDraw.Draw(mask)
    m = WIDE / 2
    # Head and crown.
    d.polygon([(BIG * x, BIG * y) for x, y in ((m - 25, 72), (m + 25, 72), (m + 29, 104), (m + 22, 132), (m - 22, 132), (m - 29, 104))], fill=255)
    for i in range(9):
        a = (i - 4) * 0.27
        spike(d, (m + math.sin(a) * 26, 84 - math.cos(a) * 14), a, (50, 34)[i % 2] + (18 if i == 4 else 0), 9, 0.55)
    d.polygon([(BIG * x, BIG * y) for x, y in ((m - 25, 70), (m + 25, 70), (m + 25, 90), (m - 25, 90))], fill=255)
    # Shoulders and a body that is lost in the ground.
    d.polygon([(BIG * x, BIG * y) for x, y in ((m - 22, 118), (m + 22, 118), (m + 88, 150), (m + 80, 214), (m + 66, HIGH), (m - 66, HIGH), (m - 80, 214), (m - 88, 150))], fill=255)
    for s in (-1, 1):
        # Wings like a torn cloak: a long arm of bone with many ragged feathers.
        joint, end = (m + s * 128, 92), (m + s * 226, 122)
        limb(d, [(m + s * 60, 150), joint, end], [46, 26, 12])
        for i in range(17):
            t = i / 16
            root = (joint[0] + (end[0] - joint[0]) * (t * 1.5 - 0.5), joint[1] + (end[1] - joint[1]) * (t * 1.5 - 0.5)) if t > 0.33 else (m + s * (60 + 200 * t), 146 - 150 * t)
            spike(d, root, math.pi - s * (0.12 + t * 1.15), 104 + rng.random() * 46 - t * 34, 19 + rng.random() * 9, 0.25)
        for i in range(6):
            spike(d, (joint[0] + s * i * 15, joint[1] + 3 + i * 4), s * (0.15 + i * 0.13), 13 + rng.random() * 14, 7, 0.4)
        # More arms than anybody should have.
        limb(d, [(m + s * 70, 176), (m + s * 124, 224), (m + s * 178, 206)], [30, 18, 11])
        hand(d, (m + s * 184, 203), s * 1.25, 21)
        limb(d, [(m + s * 60, 216), (m + s * 112, 272), (m + s * 150, 282)], [28, 17, 11])
        hand(d, (m + s * 156, 283), s * 1.8, 20)
    ground = np.clip((HIGH - np.arange(HIGH)) / 40, 0, 1)[:, None]
    body = gilded(mask, 1)
    low = np.asarray(body).copy()
    # The light ends at the ground, the dark does not.
    dark = low[..., :3].sum(-1) < 20
    low[..., 3] = np.where(dark, low[..., 3], low[..., 3] * ground)
    # And nothing of it is cut off at the sides.
    side = np.clip(np.minimum(np.arange(WIDE), WIDE - 1 - np.arange(WIDE)) / 14, 0, 1)[None, :]
    low[..., 3] = low[..., 3] * np.where(dark, 1, side)

    arm = Image.new("L", (160 * BIG, HIGH * BIG))
    d = ImageDraw.Draw(arm)
    # Grows out of the shoulder at the bottom of the picture and reaches up.
    limb(d, [(80, 300), (52, 196), (84, 104)], [44, 28, 17])
    for i in range(5):
        spike(d, (56 + i * 5, 190 - i * 14), -1.0 + i * 0.1, 22, 9, 0.2)
    hand(d, (86, 92), 0.1, 38, 0.36)
    out = Image.new("RGBA", (WIDE + 160, HIGH))
    out.paste(Image.fromarray(low), (0, 0))
    out.paste(gilded(arm, 0.6), (WIDE, 0))
    save(out, "environment/herald_shadow.png")
    return out


def main():
    eyes()
    shadow()
    file = RES / "assets/crystalbound/lang/en_us.json"
    file.write_text(json.dumps(json.loads(file.read_text()) | TEXTS, indent=2, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    main()
