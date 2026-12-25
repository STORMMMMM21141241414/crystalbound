"""The books that bosses leave: their pictures and models."""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/crystalbound"
ROWS = ["................", "...ooooooooo....", "..obbbbbbbbho...", "..obhhhhhhbbo...", "..obhggggghbo...", "..obhgccwghbo...", "..obhgcccghbo...", "..obhgdccghbo...",
        "..obhggggghbo...", "..obhhhhhhhbo...", "..obbbbbbbbbo...", "..oppppppppro...", "..owwwwwwwwro...", "..oddddddddro...", "...ooooooooo....", "................"]
TONES = dict(o=(28, 18, 52), b=(74, 44, 130), h=(104, 68, 172), g=(224, 178, 84), c=(96, 220, 240), w=(240, 250, 255), d=(44, 26, 84), p=(214, 200, 168), r=(166, 122, 52))
BOOKS = {"recipe_tome": {},
         "stat_tome": dict(o=(48, 12, 16), b=(132, 30, 36), h=(178, 50, 48), c=(255, 150, 70), w=(255, 240, 200), d=(92, 18, 28)),
         "skill_tome": dict(o=(10, 38, 30), b=(22, 98, 74), h=(38, 140, 100), c=(150, 250, 120), w=(245, 255, 225), d=(14, 66, 54))}


def main():
    for name, tones in BOOKS.items():
        book(name, TONES | tones)


def book(name, tones):
    image = Image.new("RGBA", (16, 16))
    for y, row in enumerate(ROWS):
        for x, tone in enumerate(row):
            if tone != ".":
                image.putpixel((x, y), (*tones[tone], 255))
    image.save(ASSETS / f"textures/item/{name}.png")
    for path, value in {f"models/item/{name}.json": {"parent": "minecraft:item/generated", "textures": {"layer0": f"crystalbound:item/{name}"}},
                        f"items/{name}.json": {"model": {"type": "minecraft:model", "model": f"crystalbound:item/{name}"}}}.items():
        (ASSETS / path).write_text(json.dumps(value, indent=2) + "\n")


if __name__ == "__main__":
    main()
