"""The eight bosses between Gulgrath and the dragons: sigils with their recipes, spawn eggs, loot and names. Run after changing it."""
import json
from pathlib import Path

from PIL import Image

from loot import item, write
import realms
from make_textures import EGG, save, shade, sprite

RES = Path(__file__).parents[1] / "src/main/resources"

# boss: title, sigil, biome, level, egg colours, sigil (ring, ground, sign, light), sign, recipe (metal, sides, ends, middle), loot (item, least, most)
BOSSES = {
    "vespergong": ("the Canyon Shriek", "canyon", "Echo Canyon", 10, (150, 84, 52), (240, 180, 92), ((196, 116, 64), (62, 32, 24), (240, 180, 92), (255, 240, 206)),
                   lambda x, y, r: abs(r - 2) < .55 or abs(r - 4.4) < .55 or r < .8,
                   ("copper_ingot", "amethyst_shard", "red_sandstone", "minecraft:note_block"), [("copper_ingot", 8, 14), ("amethyst_shard", 5, 9), ("diamond", 1, 2)]),
    "cindrak": ("the Ash King", "ash", "Ash Basin", 15, (58, 50, 54), (255, 112, 30), ((82, 72, 78), (40, 16, 14), (255, 112, 30), (255, 226, 130)),
                lambda x, y, r: y < 3 and y > -1.6 - 2.6 * (abs(x) % 2.4 < .9) and abs(x) < 4.4,
                ("iron_ingot", "basalt", "coal", "crystalbound:fire_essence"), [("gold_ingot", 6, 10), ("magma_cream", 4, 8), ("diamond", 1, 3)]),
    "mycelia": ("the Spore Matron", "spore", "Glowshroom Hollow", 20, (92, 62, 142), (86, 226, 198), ((102, 78, 58), (30, 24, 52), (70, 205, 176), (222, 255, 244)),
                lambda x, y, r: (y < .5 and (x / 4.6) ** 2 + ((y - .5) / 4) ** 2 < 1) or (abs(x) < 1.3 and y < 4.2 and y > 0),
                ("iron_ingot", "brown_mushroom", "red_mushroom", "crystalbound:plant_essence"), [("glow_berries", 8, 14), ("emerald", 3, 6), ("diamond", 1, 3)]),
    "prismara": ("the Shard Weaver", "crystal", "Crystal Forest", 25, (124, 66, 180), (244, 178, 255), ((168, 120, 210), (38, 22, 58), (226, 116, 242), (255, 236, 255)),
                 lambda x, y, r: abs(x) * 1.7 + abs(y) < 4.6,
                 ("gold_ingot", "amethyst_shard", "cobweb", "minecraft:amethyst_block"), [("amethyst_shard", 10, 18), ("string", 6, 12), ("diamond", 2, 4)]),
    "ossuron": ("the Bone Colossus", "titan", "Titan Boneyard", 30, (214, 200, 166), (214, 56, 48), ((202, 188, 150), (58, 44, 34), (232, 222, 192), (255, 252, 236)),
                lambda x, y, r: (x * x + (y + .8) ** 2 < 13 and not (abs(abs(x) - 1.7) < .9 and abs(y + .6) < .9)) or (abs(x) < 2.1 and 2 < y < 4.6 and int(x + 8.5) % 2 == 0),
                ("gold_ingot", "bone_block", "bone", "crystalbound:earth_essence"), [("bone_block", 6, 12), ("gold_ingot", 8, 14), ("diamond", 2, 4)]),
    "karkathel": ("the Drowned Keep", "abyss", "Sunken Kingdom", 35, (44, 116, 126), (232, 122, 82), ((66, 142, 140), (14, 36, 60), (70, 190, 224), (226, 255, 255)),
                  lambda x, y, r: (y < -1 and abs(x) < 4.6 + (y + 1) * 1.2) or (-1 <= y < 3 and abs(abs(x) - 2.5) < 1) or (-1 <= y < 3 and abs(x) < .6) or (3 <= y < 4.2 and abs(x) < 4.4),
                  ("gold_ingot", "prismarine_crystals", "nautilus_shell", "crystalbound:water_essence"), [("prismarine_crystals", 8, 16), ("nautilus_shell", 2, 4), ("diamond", 3, 5)]),
    "hrimgard": ("the Glacier Tusk", "glacier", "Glacier Crown", 40, (206, 220, 234), (106, 176, 244), ((150, 190, 222), (24, 46, 82), (180, 226, 255), (255, 255, 255)),
                 lambda x, y, r: r < 4.9 and (abs(x) < .6 or abs(y) < .6 or abs(abs(x) - abs(y)) < .6 and r < 3.8) or abs(r - 3) < .45 and min(abs(x), abs(y)) < 1.6,
                 ("gold_ingot", "blue_ice", "diamond", "minecraft:powder_snow_bucket"), [("blue_ice", 6, 12), ("emerald", 6, 10), ("diamond", 4, 6)]),
    "nihilex": ("the Hollow Eye", "void", "Void Rift", 45, (28, 18, 46), (150, 72, 230), ((66, 44, 104), (12, 6, 22), (138, 58, 228), (240, 220, 255)),
                lambda x, y, r: (x / 5.2) ** 2 + (y / 3.2) ** 2 < 1 and not r < 1.5,
                ("gold_ingot", "ender_pearl", "crying_obsidian", "minecraft:ender_eye"), [("ender_pearl", 5, 10), ("crying_obsidian", 5, 9), ("diamond", 5, 8)]),
}


def sigil(name, colors, sign):
    """A sign in a ring, as on the sigils of the dragons."""
    ring, ground, main, light = colors
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            dx, dy = x - 7.5, y - 7.5
            r, f = (dx * dx + dy * dy) ** .5, 1.15 - (x + y) / 45
            if 5.8 <= r < 8:
                img.putpixel((x, y), shade(ring, f * (.55 if r > 7.2 else 1.1 if (x * 7 + y * 3) % 5 else 1.35)))
            elif r < 5.8:
                on = sign(dx, dy, r)
                # The upper left edge of the sign shines.
                edge = on and not sign(dx - 1, dy - 1, ((dx - 1) ** 2 + (dy - 1) ** 2) ** .5)
                img.putpixel((x, y), (light if edge else main) + (255,) if on else shade(ground, f))
    save(img, f"item/{name}_sigil.png")


def main():
    assets, data = RES / "assets/crystalbound", RES / "data/crystalbound"
    file = assets / "lang/en_us.json"
    lang = json.loads(file.read_text())
    for boss, (title, name, biome, level, base, spot, colors, sign, recipe, loot) in BOSSES.items():
        sigil(name, colors, sign)
        item(assets, f"{name}_sigil")
        sprite(f"item/{boss}_spawn_egg.png", EGG, dict(o=shade(base, .5)[:3], b=base, h=shade(base, 1.35)[:3], d=shade(base, .75)[:3], s=spot))
        item(assets, f"{boss}_spawn_egg")
        metal, sides, ends, middle = recipe
        realm = next((r for r in realms.REALMS if r.boss == boss), None)
        if realm:
            realms.pile(write, data, name + "_sigil", *((k.part, 4) for k in realm.kinds), category="misc")
        else:
            # Until the biome with its parts exists.
            write(data / f"recipe/{name}_sigil.json", {"type": "minecraft:crafting_shaped", "category": "misc",
                                                       "key": {"C": "minecraft:" + metal, "S": "minecraft:" + ends, "M": "minecraft:" + sides, "L": middle},
                                                       "pattern": ["CSC", "MLM", "CSC"], "result": {"count": 1, "id": f"crystalbound:{name}_sigil"}})
        write(data / f"recipe_packs/{name}_sigil.json", {"icon": f"crystalbound:{name}_sigil", "level": level, "cost": 1, "recipes": [f"crystalbound:{name}_sigil"]})
        write(data / f"loot_table/entities/{boss}.json", {"type": "minecraft:entity", "random_sequence": "crystalbound:entities/" + boss, "pools": [
            {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "minecraft:" + what, "weight": 1, "functions": [
                {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": least, "max": most}}]}]} for what, least, most in loot]})
        lang[f"entity.crystalbound.{boss}"] = f"{boss.capitalize()}, {title}"
        lang[f"item.crystalbound.{boss}_spawn_egg"] = boss.capitalize() + " Spawn Egg"
        lang[f"item.crystalbound.{name}_sigil"] = name.capitalize() + " Sigil"
        lang[f"pack.crystalbound.{name}_sigil"] = name.capitalize() + " Sigil"
        lang[f"pack.crystalbound.{name}_sigil.info"] = f"The sigil that calls {boss.capitalize()} to the altar of the {biome}"
    for boss, name in ("gulgrath", "bog"), ("solareth", "sun"), ("noctyrr", "storm"):
        realm = next(r for r in realms.REALMS if r.boss == boss)
        realms.pile(write, data, name + "_sigil", *((k.part, 4) for k in realm.kinds), category="misc")
    lang["entity.crystalbound.sporeling"] = "Sporeling"
    write(file, lang)


if __name__ == "__main__":
    main()
