"""The book that every boss leaves: its picture and model."""
import json
from pathlib import Path

from PIL import Image

ASSETS = Path(__file__).resolve().parent.parent / "src/main/resources/assets/crystalbound"
ROWS = ["................", "...ooooooooo....", "..obbbbbbbbho...", "..obhhhhhhbbo...", "..obhggggghbo...", "..obhgccwghbo...", "..obhgcccghbo...", "..obhgdccghbo...",
        "..obhggggghbo...", "..obhhhhhhhbo...", "..obbbbbbbbbo...", "..oppppppppro...", "..owwwwwwwwro...", "..oddddddddro...", "...ooooooooo....", "................"]
TONES = dict(o=(28, 18, 52), b=(74, 44, 130), h=(104, 68, 172), g=(224, 178, 84), c=(96, 220, 240), w=(240, 250, 255), d=(44, 26, 84), p=(214, 200, 168), r=(166, 122, 52))


def main():
    image = Image.new("RGBA", (16, 16))
    for y, row in enumerate(ROWS):
        for x, tone in enumerate(row):
            if tone != ".":
                image.putpixel((x, y), (*TONES[tone], 255))
    image.save(ASSETS / "textures/item/recipe_tome.png")
    for path, value in {"models/item/recipe_tome.json": {"parent": "minecraft:item/generated", "textures": {"layer0": "crystalbound:item/recipe_tome"}},
                        "items/recipe_tome.json": {"model": {"type": "minecraft:model", "model": "crystalbound:item/recipe_tome"}}}.items():
        (ASSETS / path).write_text(json.dumps(value, indent=2) + "\n")


if __name__ == "__main__":
    main()
