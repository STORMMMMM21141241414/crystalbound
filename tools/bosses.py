"""Writes models, textures and animations of the two dragon bosses into the game.

    python3 tools/bosses.py

The models are in boss_models.py, the animations in boss_anims.py.
"""
import json
from pathlib import Path

from boss_anims import ANIMS, finish
from boss_models import noctyrr, solareth

ASSETS = Path(__file__).parent.parent / "src/main/resources/assets/crystalbound"


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, separators=(",", ":")) + "\n")


def main():
    for dragon in (solareth(), noctyrr()):
        name = dragon.name
        write(ASSETS / f"pal_models/{name}.json", dragon.json())
        dragon.texture.save(ASSETS / f"textures/entity/{name}.png")
        dragon.glow_texture.save(ASSETS / f"textures/entity/{name}_glow.png")
        write(ASSETS / f"boss_anims/{name}.json", finish(dragon))
        print(name, len(dragon.boxes), "boxes,", len(ANIMS[name]), "animations")


if __name__ == "__main__":
    main()
