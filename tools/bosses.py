"""Writes models, textures and animations of all bosses into the game.

    python3 tools/bosses.py

The models are in boss_models.py and beast_models.py, the animations in boss_anims.py and beast_anims.py.
The bosses of the story have a file each, see story_kit.py.
"""
import importlib
import json
import sys
from pathlib import Path

import beast_anims  # noqa: F401 - fills ANIMS
from beast_models import BEASTS, sporeling
from boss_anims import ANIMS, finish
from boss_calligrave import paper_copy
from boss_vipressa import shed_skin
from boss_mournhild import fallen_knight, open_grave
from boss_models import gulgrath, noctyrr, solareth
from nether_creatures import root_hound, vat_slime

STORY = ("morrowick", "calligrave", "cervane", "mournhild", "tzakuru", "skaelor", "horolith", "vipressa", "rosmarrow", "lethewyn", "vhoor", "orrevane", "saint", "herald",
         "vatmother", "achroma", "morthane", "pyrrhex", "nadirra")
ASSETS = Path(__file__).parent.parent / "src/main/resources/assets/crystalbound"


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, separators=(",", ":")) + "\n")


def main(*names):
    """All of them, or only those with these names."""
    story = [getattr(importlib.import_module("boss_" + name), name) for name in STORY]
    for make in (solareth, noctyrr, gulgrath, sporeling, *BEASTS.values(), *story, paper_copy, fallen_knight, open_grave, shed_skin, vat_slime, root_hound):
        if names and make.__name__ not in names:
            continue
        boss = make()
        name = boss.name
        write(ASSETS / f"pal_models/{name}.json", boss.json())
        boss.texture.save(ASSETS / f"textures/entity/{name}.png")
        boss.glow_texture.save(ASSETS / f"textures/entity/{name}_glow.png")
        if name in ANIMS:
            write(ASSETS / f"boss_anims/{name}.json", finish(boss))
        print(name, len(boss.boxes), "boxes,", len(ANIMS.get(name, ())), "animations")


if __name__ == "__main__":
    main(*sys.argv[1:])
