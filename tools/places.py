"""The ten places between the cities: blocks, texts, and where in the world they stand.
Run from the root of the project after pals.py, story.py and trophies.py: python3 tools/places.py"""
import json
import random

from PIL import Image, ImageDraw

import realms
from loot import item, write
from make_textures import save, shade, sprite
from pals import RES
from trophies import DISPLAY, SIDES, faces

# ---- where ----
FORESTS = ["forest", "flower_forest", "birch_forest", "old_growth_birch_forest", "dark_forest", "taiga", "old_growth_pine_taiga", "old_growth_spruce_taiga", "snowy_taiga",
           "cherry_grove", "pale_garden", "windswept_forest", "jungle", "sparse_jungle", "bamboo_jungle"]
PLAINS = ["plains", "sunflower_plains", "meadow", "savanna", "savanna_plateau", "snowy_plains"]
MOORS = ["swamp", "mangrove_swamp"]
RIVERS = ["river", "frozen_river"]
CANYONS = ["badlands", "eroded_badlands", "wooded_badlands"]
COAST = ["beach", "snowy_beach", "stony_shore"]
SEAS = ["ocean", "warm_ocean", "lukewarm_ocean", "cold_ocean", "frozen_ocean"]
MOUNTAINS = ["windswept_hills", "windswept_gravelly_hills", "windswept_forest", "meadow", "grove", "snowy_slopes", "jagged_peaks", "frozen_peaks", "stony_peaks", "cherry_grove"]
HIGHLANDS = ["windswept_hills", "windswept_gravelly_hills", "windswept_savanna", "savanna_plateau", "meadow", "stony_peaks", "cherry_grove", "wooded_badlands", "snowy_plains"]
CLIMATE = {climate: [r.id for r in realms.REALMS if r.climate == climate] for climate in ("temperate", "warm", "cold", "wet", "mountain", "sea")}
RARE = ["ash_basin", "mist_marsh", "echo_canyon", "elder_grove", "crystal_forest", "glacier_crown", "glowshroom_hollow", "titan_boneyard", "storm_reef", "sunken_kingdom"]
OWN_WATER = ["ribbon_rivers", "mirror_lakes", "serpent_mangroves", *CLIMATE["sea"], "storm_reef", "sunken_kingdom"]

# name: (blocks from one to the next, spacing in chunks, title, biomes). Not every try finds good ground, so the spacing is closer than the distance.
PLACES = {
    "fallen_watchtower": (1800, 80, "Fallen Watchtower", ["#minecraft:is_overworld"]),
    "hunters_rest": (2400, 116, "Hunter's Rest", ([*FORESTS, *PLAINS], [*CLIMATE["temperate"], *CLIMATE["cold"], *CLIMATE["wet"], "amber_steppe", "petalfall_vale", "elder_grove", "crystal_forest", "glowshroom_hollow"])),
    "sunken_caravan": (2800, 147, "Sunken Caravan", ([*COAST, *RIVERS, *SEAS], OWN_WATER)),
    "toll_bridge": (3200, 116, "Toll Bridge", ([*RIVERS, *CANYONS], ["ribbon_rivers", "mirror_lakes", "serpent_mangroves", "bubble_marsh", "echo_canyon", "saffron_mesas", "soulwillow_valley", "mist_marsh"])),
    "old_battlefield": (3200, 119, "Old Battlefield", ([*PLAINS, *MOORS, "windswept_savanna"], [*CLIMATE["wet"], "whisperfield", "gravewood", "amber_steppe", "shattered_moor", "moonsnow_fields", "twilight_reach", "ash_basin", "titan_boneyard", "mist_marsh"])),
    "windmill_farm": (2400, 98, "Windmill Farm", (PLAINS, ["whisperfield", "amber_steppe", "dream_meadow", "giants_garden", "petalfall_vale", "ember_orchard", "moonsnow_fields"])),
    "star_observatory": (4200, 126, "Star Observatory", (MOUNTAINS, [*CLIMATE["mountain"], "glacier_crown", "frostglass_spires", "aurora_shelf", "starfall_crater"])),
    "forgotten_mine": (2400, 116, "Forgotten Mine", ([*FORESTS, *PLAINS, *CANYONS, *MOUNTAINS, "desert", "windswept_savanna", "ice_spikes"], [*CLIMATE["temperate"], *CLIMATE["warm"], *CLIMATE["cold"], *CLIMATE["mountain"], "ash_basin", "echo_canyon", "crystal_forest", "titan_boneyard"])),
    "giants_table": (5200, 168, "Giant's Table", (HIGHLANDS, [*CLIMATE["mountain"], "giants_garden", "amber_steppe", "titan_boneyard", "worldroot"])),
    "smugglers_den": (4200, 144, "Smuggler's Den", ["#minecraft:is_overworld"]),
}

M = "message.crystalbound.place."
TEXTS = {
    **{f"structure.crystalbound.place_{name}": title for name, (_, _, title, _) in PLACES.items()},
    # Camps too small for a title on the screen, but not for a mark on the map of a watchtower
    "structure.crystalbound.camp_small": "Small Camp of the Cosmos",
    "structure.crystalbound.camp_shrine": "Shrine of the Cosmos",
    "block.crystalbound.travelers_chest": "Traveler's Chest",
    "block.crystalbound.hunters_notice": "Notice of the Hunter Guild",
    "block.crystalbound.sunken_cargo": "Sunken Cargo",
    "block.crystalbound.stuck_weapon": "Weapon of a Fallen Soldier",
    "block.crystalbound.star_telescope": "Star Telescope",
    "item.crystalbound.merchant_cargo": "Merchant's Cargo",
    "item.crystalbound.merchant_cargo.info": "Sealed and dry inside. Give it to somebody in a village",
    "item.crystalbound.watchtower_map": "Map from the Watchtower",
    "item.crystalbound.star_map": "Star Map",
    M + "looking": "You look around and draw what you see ...",
    M + "marked": "You have marked on your map:",
    M + "nothing_far": "There is only wild land as far as you can see",
    M + "far": "%s, %s blocks to the %s",
    **{M + f"way_{i}": way for i, way in enumerate(("north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"))},
    M + "hint_fallen_watchtower": "From the top of the tower one can see far. Climb it to mark three places on a map",
    M + "hint_hunters_rest": "The Hunter Guild has left a contract on the notice between the posts",
    M + "hint_sunken_caravan": "A caravan went down here. Dive for its cargo and bring it to a village",
    M + "hint_toll_bridge": "Bandits have closed this bridge. Talk to their captain, or fight",
    M + "hint_old_battlefield": "The dead of this field do not rest at night. Hold out against three waves",
    M + "hint_windmill_farm": "Monsters have taken this farm. Drive them out, and the farmer will thank you",
    M + "hint_star_observatory": "The telescope still turns. Find the star above a temple",
    M + "hint_forgotten_mine": "Something large digs below. The stairs lead down to it",
    M + "hint_giants_table": "Everything here belonged to a giant. Climb up to what stands on the table",
    M + "hint_smugglers_den": "An empty shed, and yet somebody is talking below the floor",
    M + "done_hunters_rest": "The contract is done. The chest of the camp is open",
    M + "done_toll_bridge": "The bandits are beaten. Their chest and the bridge are free",
    M + "done_old_battlefield": "The dead have found rest. The chest of the crew is open",
    M + "done_windmill_farm": "The farm is free. The farmer is in the mill and sells food cheaply",
    M + "done_star_observatory": "The star stands above a temple. The chest between the books is open",
    M + "done_forgotten_mine": "The digger is dead. The chest at the end of the cave is open",
    M + "done_smugglers_den": "The smuggler trusts you now. The chest behind the bars is open",
    M + "locked_hunters_rest": "Locked. The guild opens it for whoever does the contract",
    M + "locked_toll_bridge": "\"Hands off!\"",
    M + "locked_old_battlefield": "Locked. Come at night and give the dead their rest",
    M + "locked_windmill_farm": "Locked. First the monsters have to leave the farm",
    M + "locked_star_observatory": "Locked. The telescope points to the wrong star",
    M + "locked_forgotten_mine": "Locked. The digger guards it",
    M + "locked_smugglers_den": "\"That is only for customers\"",
    M + "old": "Old %s",
    M + "contract": "Contract of the Hunter Guild: slay the %s, level %s. It was last seen to the %s",
    M + "contract_open": "You have taken this contract already",
    M + "contract_done": "The contract is done",
    M + "contract_none": "There is no prey here right now. Try again",
    M + "prey": "%s blocks to the %s",
    M + "cargo": "You have the cargo. Bring it to a village and give it to anybody there",
    M + "cargo_again": "You have taken your share already",
    M + "cargo_paid": "The cargo is back. This is your reward",
    M + "bandit": "Bandit",
    M + "captain": "Captain of the Bridge",
    M + "bandits": "Bandits of the Bridge",
    M + "bandits_angry": "\"Get them!\"",
    M + "toll": "\"This bridge costs %s emeralds. Give them to me, or turn back.\" Click again to pay",
    M + "toll_poor": "\"Come back with %s emeralds\"",
    M + "toll_thanks": "\"A pleasure. Open the gate!\"",
    M + "toll_paid": "\"You have paid. Walk on\"",
    M + "wave": "The Dead of the Battlefield, wave %s of %s",
    M + "wave_comes": "The ground opens: wave %s of %s",
    M + "soldier": "Fallen Soldier",
    M + "fallen_captain": "Fallen Captain",
    M + "weapon": "Almost broken. An anvil or a repair kit can save it",
    M + "monsters": "Monsters on the Farm",
    M + "farmer": "Farmer",
    M + "stars_search": "You look for a star above a temple ...",
    M + "stars_ready": "There is one. Turn the telescope until it is sharp",
    M + "stars_none": "No star stands above a temple tonight",
    M + "stars_far": "Only darkness and blurred stars",
    M + "stars_near": "Almost sharp",
    M + "mine_boss": "Digger of the Deep",
    M + "smuggler": "Smuggler",
}


# ---- blocks ----
def tex(name, color, amount, paint=None):
    rng = random.Random(name)
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            img.putpixel((x, y), shade(color, 1 + rng.uniform(-amount, amount)))
    if paint:
        paint(ImageDraw.Draw(img), img)
    save(img, f"block/place/{name}.png")
    return "crystalbound:block/place/" + name


def mc(name):
    return "minecraft:block/" + name


def model(assets, name, textures, elements, display=None):
    write(assets / f"models/block/{name}.json", {"parent": "minecraft:block/block", "textures": {"particle": next(iter(textures.values())), **textures}, "elements": elements, "display": display or DISPLAY})


def block(assets, data, name, textures, elements, display=None, drops=True):
    model(assets, name, textures, elements, display)
    one = {"model": "crystalbound:block/" + name}
    write(assets / f"blockstates/{name}.json", {"variants": {f"facing={s}": {**one, **({"y": y} if y else {})} for s, y in SIDES}})
    if drops:
        write(assets / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": "crystalbound:block/" + name}})
        write(data / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
            "rolls": 1, "entries": [{"type": "minecraft:item", "name": "crystalbound:" + name}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def picture(box, side, texture):
    """The whole picture on one side."""
    box["faces"][side] = {"uv": [0, 0, 16, 16], "texture": "#" + texture}
    return box


def chest(assets, data):
    def boards(d, img):
        for y in (0, 5, 10, 15):
            d.line((0, y, 15, y), fill=(24, 48, 66))
        for x, y in ((4, 1), (11, 6), (6, 11)):
            d.line((x, y, x, y + 3), fill=(30, 58, 78))
        d.line((0, 1, 15, 1), fill=(66, 118, 142))

    def star(d, img):
        d.rectangle((0, 0, 15, 15), fill=(196, 146, 60), outline=(120, 82, 30))
        d.polygon([(8, 1), (10, 6), (15, 8), (10, 10), (8, 15), (6, 10), (1, 8), (6, 6)], fill=(160, 240, 255))
        d.polygon([(8, 5), (9, 7), (11, 8), (9, 9), (8, 11), (7, 9), (5, 8), (7, 7)], fill=(255, 255, 255))
    t = {"wood": tex("chest_wood", (44, 86, 108), .08, boards), "gold": mc("gold_block"), "star": tex("chest_star", (196, 146, 60), .03, star), "dark": tex("chest_dark", (28, 52, 68), .1)}
    gem = picture(faces([6, 6.5, 1.2], [10, 10.5, 2.5], "star", glow=12), "north", "star")
    block(assets, data, "travelers_chest", t, [
        faces([1.5, 0, 2.5], [14.5, 8, 13.5], "wood"), faces([1, 8.4, 2], [15, 11.4, 14], "wood"), faces([1.6, 11.4, 3], [14.4, 12.8, 13], "wood"), faces([1.7, 7.8, 2.7], [14.3, 8.6, 13.3], "dark"),
        *[faces([x, 0, 2.2], [x + 1.6, 7.8, 13.8], "gold") for x in (2.6, 11.8)], *[faces([x, 8.2, 1.7], [x + 1.6, 11.7, 14.3], "gold") for x in (2.6, 11.8)],
        *[faces([x, 11.6, 2.7], [x + 1.6, 13.1, 13.3], "gold") for x in (2.6, 11.8)], *[faces([x, 0, z], [x + 1.4, 1.4, z + 1.4], "gold") for x in (1.2, 13.4) for z in (2.2, 12.4)], gem], drops=False)


def notice(assets, data):
    def paper(d, img):
        ink = (74, 52, 34)
        d.rectangle((0, 0, 15, 15), outline=(196, 170, 118))
        d.line([(5, 7), (4, 5), (3, 5), (3, 3)], fill=ink)
        d.line([(10, 7), (11, 5), (12, 5), (12, 3)], fill=ink)
        d.point([(5, 4), (10, 4)], fill=ink)
        d.polygon([(6, 6), (9, 6), (9, 9), (8, 11), (7, 11), (6, 9)], fill=ink)
        d.line((3, 13, 9, 13), fill=(120, 92, 62))
        d.rectangle((11, 12, 13, 14), fill=(176, 40, 40))
        d.point((12, 13), fill=(236, 110, 90))
    t = {"wood": mc("spruce_planks"), "frame": mc("stripped_dark_oak_log"), "paper": tex("notice_paper", (232, 212, 164), .04, paper), "iron": mc("iron_block")}
    sheet = picture(faces([3.5, 3, 6.6], [12.5, 13.5, 7.05], "paper"), "north", "paper")
    small = faces([1.8, 2.5, 6.8], [3.3, 6, 7.05], "paper")
    block(assets, data, "hunters_notice", t, [faces([1, 1, 7], [15, 15, 9], "wood"), faces([0, 0, 6.5], [16, 1.4, 9.5], "frame"), faces([0, 14.6, 6.5], [16, 16, 9.5], "frame"),
                                             faces([0, 1.4, 6.5], [1.4, 14.6, 9.5], "frame"), faces([14.6, 1.4, 6.5], [16, 14.6, 9.5], "frame"), sheet, small, faces([7.6, 12.6, 6.1], [8.4, 13.2, 6.7], "iron")], drops=False)


def cargo(assets, data):
    def crest(d, img):
        d.rectangle((0, 0, 15, 15), fill=(226, 178, 72), outline=(140, 96, 34))
        d.ellipse((2, 2, 13, 13), outline=(255, 232, 150), fill=(206, 152, 52))
        d.line((8, 4, 8, 11), fill=(255, 244, 190))
        d.line((5, 6, 10, 6), fill=(255, 244, 190))
        d.line((6, 11, 9, 11), fill=(255, 244, 190))
    t = {"wood": mc("barrel_side"), "rope": tex("cargo_rope", (206, 176, 118), .1, lambda d, i: [d.line((x, 0, x + 4, 15), fill=(160, 128, 78)) for x in range(-4, 16, 3)]), "crest": tex("cargo_crest", (226, 178, 72), .03, crest),
         "cloth": mc("red_wool")}
    block(assets, data, "sunken_cargo", t, [
        faces([1.5, 0, 2.5], [14.5, 10, 13.5], "wood"), faces([1, 10, 2], [15, 11.2, 14], "cloth"), faces([2, 11.2, 3], [14, 12, 13], "cloth"), faces([4, 0, 2.1], [5.2, 12.3, 13.9], "rope"), faces([10.8, 0, 2.1], [12, 12.3, 13.9], "rope"),
        faces([1.1, 5, 2.1], [14.9, 6, 13.9], "rope"), picture(faces([5.8, 3, 1.4], [10.2, 7.6, 2.3], "crest", glow=9), "north", "crest"),
        *[faces([x, 8, 1.7], [x + 1.6, 10.4, 2.2], "cloth") for x in (2, 6.5, 12.4)]], drops=False)


def weapon(assets, data):
    t = {"blade": tex("old_blade", (150, 154, 160), .1, lambda d, i: [d.point(p, fill=(146, 92, 56)) for p in ((2, 3), (7, 5), (8, 6), (5, 9), (9, 11), (6, 13), (10, 2), (7, 12))] + [d.line((7, 0, 7, 15), fill=(200, 204, 210))]),
         "guard": tex("old_guard", (120, 88, 48), .14), "grip": mc("stripped_dark_oak_log"), "cloth": mc("red_wool"), "earth": mc("coarse_dirt")}
    lean = ([8, 0, 8], "z", 16)
    block(assets, data, "stuck_weapon", t, [
        faces([7, 0, 7.6], [9, 9, 8.4], "blade", turned=lean), faces([4.6, 9, 7.2], [11.4, 10.2, 8.8], "guard", turned=lean), faces([7.3, 10.2, 7.4], [8.7, 13.6, 8.6], "grip", turned=lean),
        faces([7, 13.6, 7], [9, 15.2, 9], "guard", turned=lean), faces([7.1, 10.5, 7.2], [8.9, 11.6, 8.8], "cloth", turned=lean), faces([8.6, 6.4, 8.2], [10.4, 11, 8.5], "cloth", turned=lean),
        faces([5, 0, 5.4], [11, .9, 10.6], "earth"), faces([6, .9, 6.4], [9.8, 1.6, 9.8], "earth")], drops=False)


def telescope(assets, data):
    t = {"brass": tex("brass", (206, 158, 74), .06, lambda d, i: (d.line((0, 2, 15, 2), fill=(248, 212, 128)), d.line((0, 13, 15, 13), fill=(142, 98, 40)))),
         "copper": mc("copper_block"), "dark": mc("polished_blackstone"), "lens": tex("lens", (120, 200, 255), .06, lambda d, i: (d.ellipse((3, 3, 12, 12), fill=(196, 236, 255)), d.point((6, 5), fill=(255, 255, 255)))),
         "wood": mc("stripped_dark_oak_log")}
    states = {}
    for way in range(8):
        origin = [8, 14, 8]

        def part(low, high, texture, glow=0):
            box = faces(low, high, texture, glow=glow)
            box["rotation"] = {"origin": origin, "x": 28, "y": -45 * way}
            return box
        stand = [faces([6.6, 0, 6.6], [9.4, 12, 9.4], "wood"), faces([4, 0, 4], [12, 1.4, 12], "dark"), faces([5.4, 1.4, 5.4], [10.6, 2.6, 10.6], "brass"), faces([6, 10.6, 6], [10, 12.4, 10], "brass"),
                 faces([5.8, 6, 5.8], [10.2, 6.9, 10.2], "brass")]
        tube = [part([5.6, 11.6, -6], [10.4, 16.4, 7], "copper"), part([5, 11, -9], [11, 17, -5.6], "brass"), part([5.9, 11.9, -9.3], [10.1, 16.1, -8.9], "lens", 13), part([6.4, 12.4, 7], [9.6, 15.6, 15], "brass"),
                part([5.3, 11.3, 1], [10.7, 16.7, 2.4], "brass"), part([7, 13, 15], [9, 15, 17.6], "dark"), part([4.6, 12.8, 3], [11.4, 15.2, 5], "dark"), part([7.2, 16.4, -3], [8.8, 18, 3], "brass")]
        model(assets, f"star_telescope_{way}", t, stand + tube)
        states[f"way={way}"] = {"model": f"crystalbound:block/star_telescope_{way}"}
    write(assets / "blockstates/star_telescope.json", {"variants": states})


def cargo_item(assets):
    rows = ["................", ".....oo..oo.....", "....orroorro....", ".....orrrro.....", "..oooooRRooooo..", ".obbbboRRobbbbo.", ".obBBboRRobBBbo.", ".obBbboRRobbBbo.",
            ".oRRRRggggRRRRo.", ".oRRRRgyygRRRRo.", ".obbbbggggbbbbo.", ".obBbboRRobbBbo.", ".obBBboRRobBBbo.", ".obbbboRRobbbbo.", "..oooooooooooo..", "................"]
    colors = {"o": (62, 38, 24), "r": (214, 66, 58), "R": (178, 42, 44), "b": (150, 104, 62), "B": (186, 138, 88), "g": (214, 164, 66), "y": (255, 232, 150)}
    sprite("item/merchant_cargo.png", rows, colors)
    item(assets, "merchant_cargo")


def world(data):
    for index, (name, (_, spacing, _, biomes)) in enumerate(PLACES.items()):
        if isinstance(biomes, tuple):
            biomes = list(dict.fromkeys(["minecraft:" + b for b in biomes[0]] + ["crystalbound:" + b for b in biomes[1]]))
        write(data / f"tags/worldgen/biome/has_place_{name}.json", {"values": biomes})
        # After the plants, so that no tree grows through a roof.
        write(data / f"worldgen/structure/place_{name}.json", {"type": "crystalbound:place", "kind": name, "biomes": f"#crystalbound:has_place_{name}", "step": "top_layer_modification",
                                                              "spawn_overrides": {"monster": {"bounding_box": "full", "spawns": []}}})
        write(data / f"worldgen/structure_set/place_{name}.json", {"placement": {"type": "minecraft:random_spread", "spacing": spacing, "separation": max(4, spacing // 3), "salt": 51733091 + index * 7919},
                                                                  "structures": [{"structure": f"crystalbound:place_{name}", "weight": 1}]})
    write(data / "tags/worldgen/biome/den_beaches.json", {"values": ["minecraft:beach", "minecraft:snowy_beach", "minecraft:stony_shore", "crystalbound:shellsong_coast", "crystalbound:paper_isles"]})
    write(data / "tags/worldgen/structure/places.json", {"values": [f"crystalbound:place_{name}" for name in PLACES]})


def main():
    assets, data = RES / "assets/crystalbound", RES / "data/crystalbound"
    for draw in (chest, notice, cargo, weapon, telescope):
        draw(assets, data)
    cargo_item(assets)
    world(data)
    file = assets / "lang/en_us.json"
    file.write_text(json.dumps(json.loads(file.read_text()) | TEXTS, indent=2, ensure_ascii=False) + "\n")
    print(len(PLACES), "places")


if __name__ == "__main__":
    main()
