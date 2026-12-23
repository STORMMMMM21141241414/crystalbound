"""The people of the cult: models, textures, data and texts.

    python3 tools/cult.py

They use the kit of the companions, 16 pixels are one block.
"""
import json
import math
from pathlib import Path

from beast_models import SIDES
from make_textures import EGG, shade, sprite
from pal_kit import Mat as M, Pal

ROOT = Path(__file__).parent.parent
ASSETS = ROOT / "src/main/resources/assets/crystalbound"
DATA = ROOT / "src/main/resources/data/crystalbound"

NAVY = M("24346e", "2f4488", "18234c").spots("1e2c5e", 0.15, 2)
FOLD = M("1e2c5e", "293a78", "141d40").stripes("18244e", 0, 3)
HEM = M("22316a", "2c3f80", "18234c").low("d9a63c", 1)
DARK = M("141a33", "1b2344", "0d1122")
GOLD = M("d9a63c", "f0ca68", "a5782a").spots("e8bc54", 0.2, 1)
LEATHER = M("7a4a2c", "8f5a38", "573420").spots("6a3f25", 0.2, 1)
MASK = M("ece9e2", "faf8f2", "cbc6bb").spots("d8d3c8", 0.12, 1)
CRYSTAL = M("e08a3c", "f4b066", "b8642a").spots("f8c888", 0.2, 1).glow()
STEEL = M("a9b2cc", "c4ccdf", "7f88a4").spots("949db8", 0.18, 2)
CRACKED = M("a9b2cc", "c4ccdf", "7f88a4").spots("949db8", 0.18, 2).spots("16204a", 0.14, 1).spots("9fe4ff", 0.05, 1).glow("9fe4ff")
STAR = M("dff4ff", "ffffff", "a8dcff").glow()
WOOD = M("6e4526", "845632", "4a2d18").stripes("5a371e", 1, 4)


def person(name):
    """Robe, hood and mask. The arms are up to each of them."""
    p = Pal(name)
    p.part("body", (0, 12, 0))
    p.box("body", (-4, -12, -2), (8, 12, 4), NAVY)
    p.box("body", (-4.5, -2, -2.5), (9, 2, 5), LEATHER)
    p.part("skirt", (0, 0, 0), (0, 0, 0), "body", ("nod", 0, 0.3))
    p.box("skirt", (-4.5, 0, -2.5), (9, 7, 5), HEM)
    p.box("body", (-1, -11, -2.6), (2, 18, 1), GOLD)
    for side, s in SIDES:
        leg = p.part(f"leg_{side}", (s * 2, 0, 0), (0, 0, 0), "body", ("leg", 0 if s > 0 else math.pi, 0.7))
        p.box(leg, (-1.5, 0, -1.5), (3, 9, 3), DARK)
        p.box(leg, (-2, 9, -2.5), (4, 3, 5), LEATHER)
        p.box("body", (s * 4 - 2.5, -12.6, -2.6), (5, 3, 5), FOLD)
    p.part("head", (0, -12, 0), (0, 0, 0), "body", ("look", 0, 1))
    p.box("head", (-4, -8, -3.5), (8, 8, 7), DARK)
    p.box("head", (-4.5, -9, -4), (9, 2, 8), NAVY)
    p.box("head", (-4.5, -7, 2.5), (9, 7, 2), NAVY)
    for s in (-1, 1):
        p.box("head", (4 if s > 0 else -5, -8, -4), (1, 8, 8), NAVY)
    p.box("head", (-2, -10, 0), (4, 1, 4), FOLD)
    p.box("head", (-3, -6.5, -4.4), (6, 6, 1), MASK)
    return p


def cultist():
    p = person("cultist")
    crystal = p.part("crystal", (0.5, -4, -4.8), (0, 0, 0.6), "head")
    p.box(crystal, (-1, -1, -0.6), (3, 3, 1), CRYSTAL)
    for side, s in SIDES:
        a = p.part(f"arm_{side}", (s * 5.5, -10, 0), (-0.35, 0, -s * 0.12), "body", ("arm", math.pi if s > 0 else 0, 0.9))
        p.box(a, (-2, -2, -2), (4, 9, 4), NAVY)
        p.box(a, (-2.5, 5, -2.5), (5, 3, 5), HEM)
        p.box(a, (-1.5, 8, -1.5), (3, 2, 3), LEATHER)
        # A crooked dagger in each hand.
        d = p.part(f"blade_{side}", (0, 9, -1), (0.2, 0, 0), a)
        p.box(d, (-0.5, -0.5, -2), (1, 1, 3), LEATHER)
        p.box(d, (-1.5, -0.5, -3), (3, 1, 1), GOLD)
        p.box(d, (-0.5, -1, -8), (1, 2, 5), STEEL)
        p.box(d, (-0.5, -1.8, -10), (1, 2, 2), STEEL)
    return p


def cult_archer():
    p = person("cult_archer")
    # Only a scarf over the mouth, and one crystal eye.
    p.box("head", (-3.5, -3, -5), (7, 3, 1), FOLD)
    p.box("head", (1, -5.5, -5), (2, 2, 1), CRYSTAL)
    q = p.part("quiver", (1, -11, 3), (0.1, 0, 0.45), "body")
    p.box(q, (-2, 0, -1), (4, 10, 3), LEATHER)
    for n, x in enumerate((-1.5, 0, 1)):
        p.box(q, (x, -4 - n % 2, 0 if n != 1 else -0.6), (1, 4 + n % 2, 1), WOOD)
        p.box(q, (x - 0.5, -5 - n % 2, -0.4 if n != 1 else -1), (2, 1, 2), STAR)
    left = p.part("arm_l", (5.5, -10, 0), (-1.35, 0.1, 0), "body", ("arm", 0, 0.15))
    p.box(left, (-2, -2, -2), (4, 9, 4), NAVY)
    p.box(left, (-2.5, 4, -2.5), (5, 2, 5), GOLD)
    p.box(left, (-1.5, 7, -1.5), (3, 3, 3), LEATHER)
    bow = p.part("bow", (0, 9, 0), (0, 0, 0), left)
    # Upright, because the arm points forward.
    for s in (-1, 1):
        p.box(bow, (-0.5, -0.5 + 0, -4 if s < 0 else 0), (1, 1, 4), WOOD)
        end = p.part(f"bow{s}", (0, 0, s * 4), (s * 0.5, 0, 0), bow)
        p.box(end, (-0.5, -0.5, 0 if s > 0 else -6), (1, 1, 6), WOOD)
        p.box(end, (-0.5, -0.5, 5 if s > 0 else -7), (1, 1, 2), GOLD)
    p.box(bow, (-0.3, -4, -8.5), (1, 1, 17), M("e8eef8", "ffffff", "c4cede").glow())
    right = p.part("arm_r", (-5.5, -10, 0), (-1.1, -0.5, 0), "body", ("arm", math.pi, 0.4))
    p.box(right, (-2, -2, -2), (4, 9, 4), NAVY)
    p.box(right, (-1.5, 7, -1.5), (3, 3, 3), LEATHER)
    return p


def cult_brute():
    p = Pal("cult_brute")
    p.part("body", (0, 8, 0))
    p.box("body", (-6, -4, -4), (12, 6, 8), STEEL)
    p.box("body", (-6.5, -3, -4.5), (13, 3, 9), LEATHER)
    p.box("body", (-2, -3.5, -5.2), (4, 4, 1), GOLD)
    apron = p.part("apron", (0, 0, -4.6), (0, 0, 0), "body", ("nod", 0, 0.5))
    p.box(apron, (-4, 0, -0.5), (8, 10, 1), HEM)
    p.box(p.part("sign", (0, 4, -1), (0, 0, 0.78), apron), (-1.5, -1.5, -0.2), (3, 3, 1), CRYSTAL)
    chest = p.part("chest", (0, -4, 0), (0.12, 0, 0), "body", ("nod", 1, 0.3))
    p.box(chest, (-9, -14, -5.5), (18, 14, 11), CRACKED)
    p.box(chest, (-9.5, -4, -6), (19, 2, 12), GOLD)
    p.box(p.part("star", (0, -9, -5.8), (0, 0, 0.78), chest), (-2, -2, -0.5), (4, 4, 1), STAR)
    for side, s in SIDES:
        leg = p.part(f"leg_{side}", (s * 3.5, 1, 0), (0, 0, 0), "body", ("leg", 0 if s > 0 else math.pi, 0.45))
        p.box(leg, (-3, 0, -3), (6, 10, 6), DARK)
        p.box(leg, (-3.5, 9, -4.5), (7, 6, 8), STEEL)
        a = p.part(f"arm_{side}", (s * 11.5, -12, 0), (-0.15, 0, -s * 0.12), chest, ("arm", math.pi if s > 0 else 0, 0.75))
        p.box(a, (-3, -2, -3), (6, 12, 6), STEEL)
        p.box(a, (-4, -5, -4), (8, 6, 8), CRACKED)
        f = p.part(f"fore_{side}", (0, 9, 0), (-0.3, 0, 0), a)
        p.box(f, (-3.5, 0, -3.5), (7, 9, 7), CRACKED)
        p.box(f, (-3, 9, -3), (6, 4, 6), LEATHER)
    # A hammer as large as a chest in its right hand.
    h = p.part("hammer", (0, 11, -1), (1.1, 0, 0), "fore_r")
    p.box(h, (-1, -6, -1), (2, 22, 2), WOOD)
    p.box(h, (-1.5, 14, -1.5), (3, 3, 3), GOLD)
    p.box(h, (-3.5, -13, -7), (7, 7, 14), DARK)
    p.box(h, (-4, -13.5, -8.5), (8, 8, 2), STEEL)
    p.box(h, (-4, -13.5, 6.5), (8, 8, 2), STEEL)
    p.box(h, (-4, -14, -1), (8, 9, 2), GOLD)
    p.part("head", (0, -14, -1), (-0.1, 0, 0), chest, ("look", 0, 1))
    p.box("head", (-3.5, -8, -3.5), (7, 8, 7), DARK)
    p.box("head", (-4, -9, -4), (8, 2, 8), NAVY)
    p.box("head", (-4, -7, 2.5), (8, 7, 2), NAVY)
    for s in (-1, 1):
        p.box("head", (3.5 if s > 0 else -4.5, -8, -4), (1, 8, 7), NAVY)
    mask = p.part("mask", (0, 0, 0), (0, 0, 0), "head")
    p.box(mask, (-3, -6.5, -4.4), (6, 6, 1), MASK)
    p.box(p.part("crystal", (0.5, -4, -4.6), (0, 0, 0.6), mask), (-1.5, -1.5, -0.6), (3, 3, 1), CRYSTAL)
    # The mask of those who lead: gold, with horns like rays and an open sky in the middle.
    lead = p.part("leader", (0, 0, 0), (0, 0, 0), "head")
    p.box(lead, (-4, -7.5, -5), (8, 8, 1), GOLD)
    p.box(lead, (-2, -5, -5.4), (4, 3, 1), M("0c1030", "10163c", "070a20").spots("e8f4ff", 0.25, 1).glow("e8f4ff"))
    for n, (x, long) in enumerate(((-4, 5), (-2, 8), (0, 10), (2, 8), (4, 5))):
        ray = p.part(f"ray{n}", (x, -7.5, -4.4), (0, 0, x * 0.12), lead)
        p.box(ray, (-0.5, -long, -0.5), (1, long, 1), GOLD if n % 2 == 0 else CRYSTAL)
    return p


SPECIES = {
    "cultist": dict(element="neutral", health=22, attack=6, speed=0.3, role="charger", secondary="cult_medallion", abilities=[]),
    "cult_archer": dict(element="neutral", health=20, attack=7, speed=0.27, role="shooter", secondary="cult_medallion", abilities=[]),
    "cult_brute": dict(element="neutral", health=78, attack=11, speed=0.21, role="breaker", secondary="cult_medallion", abilities=[]),
}
TEXTS = {
    "entity.crystalbound.cultist": "Cultist",
    "entity.crystalbound.cult_archer": "Cult Archer",
    "entity.crystalbound.cult_brute": "Cult Brute",
    "entity.crystalbound.cult_brute.leader": "Cult Leader",
    "item.crystalbound.cultist_spawn_egg": "Cultist Spawn Egg",
    "item.crystalbound.cult_archer_spawn_egg": "Cult Archer Spawn Egg",
    "item.crystalbound.cult_brute_spawn_egg": "Cult Brute Spawn Egg",
    "item.crystalbound.cult_medallion": "Cult Medallion",
    "item.crystalbound.cult_medallion.info": "Everybody in the cult of the cosmos wears one",
}
MEDALLION = ["................", ".....oo..oo.....", "....og....go....", ".....og..go.....", "......oggo......", "....oohhhhoo....", "...ohhggggdho...", "..ohggnnnngdgo..",
             "..ohgnnsnnngdo..", "..ohgnsssnngdo..", "..ohgnnsnnngdo..", "..oggnnnnnsgdo..", "...oggnnnngdo...", "....oogggdoo....", "......oooo......", "................"]


TEXTS |= {
    "entity.crystalbound.cult_brute.master": "High Priest of the Cosmos",
    "structure.crystalbound.camp_large": "Camp of the Cosmos",
    "structure.crystalbound.camp_fortress": "Fortress of the Cosmos",
}
# About one per 500, 700, 1500 and 4000 blocks
# Closer than the plan says, because two of three places are in the sea, too steep or too close to something else.
CAMPS = {"shrine": (22, 10, 408811230), "small": (31, 14, 92113347), "large": (66, 32, 615920118), "fortress": (180, 90, 337701562)}


def entry(item, weight, low, high, **more):
    return {"type": "minecraft:item", "name": item, "weight": weight,
            "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": low, "max": high}}], **more}


def chest(rolls, medallions, emeralds, shards):
    """Always some medallions and emeralds, then a few things of everyday life."""
    essence = {"type": "minecraft:tag", "name": "crystalbound:essences", "expand": True,
               "functions": [{"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 1 + rolls // 2}}]}
    pools = [{"rolls": 1, "entries": [entry("crystalbound:cult_medallion", 1, *medallions)]},
             {"rolls": 1, "entries": [entry("minecraft:emerald", 1, *emeralds)]},
             {"rolls": {"type": "minecraft:uniform", "min": rolls - 1, "max": rolls + 1}, "entries": [
                 essence, entry("minecraft:bread", 3, 1, 4), entry("minecraft:cooked_beef", 2, 1, 3), entry("minecraft:arrow", 3, 4, 14), entry("minecraft:iron_ingot", 3, 1, 5),
                 entry("minecraft:gold_ingot", 2, 1, 4), entry("minecraft:lapis_lazuli", 2, 2, 8), entry("minecraft:candle", 1, 1, 3), entry("minecraft:spyglass", 1, 1, 1)]}]
    if shards:
        pools.append({"rolls": 1, "entries": [entry("crystalbound:memory_shard", 1, *shards)]})
    return {"type": "minecraft:chest", "pools": pools}


LOOT = {"shrine": chest(2, (0, 1), (1, 2), None), "small": chest(4, (1, 2), (2, 4), None), "large": chest(6, (2, 4), (4, 8), (1, 2)), "fortress": chest(8, (3, 6), (6, 12), (2, 4))}


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2) + "\n")


def main():
    for make in (cultist, cult_archer, cult_brute):
        p = make()
        p.paint()
        (ASSETS / f"pal_models/{p.name}.json").write_text(json.dumps(p.json(), separators=(",", ":")) + "\n")
        p.texture.save(ASSETS / f"textures/entity/{p.name}.png")
        p.glow_texture.save(ASSETS / f"textures/entity/{p.name}_glow.png")
        write(DATA / f"pal_species/{p.name}.json", SPECIES[p.name])
        base = {"cultist": (36, 52, 110), "cult_archer": (30, 44, 94), "cult_brute": (150, 160, 188)}[p.name]
        sprite(f"item/{p.name}_spawn_egg.png", EGG, dict(o=shade(base, .5)[:3], b=base, h=shade(base, 1.3)[:3], d=shade(base, .75)[:3], s=(217, 166, 60)))
        print(p.name, len(p.boxes), "boxes", p.size)
    sprite("item/cult_medallion.png", MEDALLION, dict(o=(92, 60, 18), g=(217, 166, 60), h=(248, 214, 120), d=(165, 120, 42), n=(20, 28, 64), s=(223, 244, 255)))
    for item in ("cultist_spawn_egg", "cult_archer_spawn_egg", "cult_brute_spawn_egg", "cult_medallion"):
        write(ASSETS / f"items/{item}.json", {"model": {"type": "minecraft:model", "model": f"crystalbound:item/{item}"}})
        write(ASSETS / f"models/item/{item}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"crystalbound:item/{item}"}})
    for name, (spacing, separation, salt) in CAMPS.items():
        write(DATA / f"worldgen/structure/camp_{name}.json", {"type": "crystalbound:camp", "kind": name, "biomes": "#minecraft:is_overworld", "step": "surface_structures",
                                                               "spawn_overrides": {"monster": {"bounding_box": "full", "spawns": []}}})
        write(DATA / f"worldgen/structure_set/camp_{name}.json", {"placement": {"type": "minecraft:random_spread", "spacing": spacing, "separation": separation, "salt": salt},
                                                                   "structures": [{"structure": f"crystalbound:camp_{name}", "weight": 1}]})
    for name, table in LOOT.items():
        write(DATA / f"loot_table/chests/camp_{name}.json", table)
    file = ASSETS / "lang/en_us.json"
    file.write_text(json.dumps(json.loads(file.read_text()) | TEXTS, indent=2, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    main()
