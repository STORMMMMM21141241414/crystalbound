"""How often the landmarks of the biomes stand somewhere. tools/biomes.py asks here, and run on its own this changes the finished files.

The lists of the biomes say how often something would stand to give a biome its face. Buildings and works of somebody are kept far apart,
strange rocks a little, and trees and plants stay as they are."""
import json
import pathlib

PLACED = pathlib.Path(__file__).resolve().parent.parent / "src/main/resources/data/crystalbound/worldgen/placed_feature"

BUILT = set("""antler_king bone_stack buried_idol cloud_pavilion crystal_ruin door_tree frozen_battle frozen_giant garden_bed giant_carrot giant_grave giant_urn
glass_ship golden_orrery great_kiln great_pinwheel great_ribbon head_totem hedge_maze jelly_lamp khan_standard lost_ferry lost_tool memory_frame mist_ruin open_tome
paper_crane petal_gate red_crane scroll_pillar sleeping_giant split_tower standing_mirror storm_wreck sundial sunken_temple sunken_tower titan_ruin void_ruin
witch_kettle""".split())
ROCKS = set("""amber_sleeper ash_horn aurora_curtain aurora_spire basalt_causeway briar_arch canyon_arch canyon_cleft canyon_needle cloud_needle cloud_steps
coiled_pillar crystal_spire dream_cloud elder_arch fallen_leaf fallen_moon fallen_star fen_pillar frozen_flash fruit_heap giant_flight glass_panes glass_spire
glowing_rift hollow_rock hollow_root ice_arch ice_spire kite_rock land_bubble lava_crack loose_slab marsh_foam mirror_lake moon_sickle organ_pipes paper_isle
root_hand saffron_mesa sand_wave shelf_reef sinking_sun song_conch song_isle standing_wave star_crater stone_serpent storm_arch storm_isle storm_needle
sunken_arch titan_fang titan_ribs void_crack void_spike waterspout""".split())
# Built things in caves are tried so many times in a chunk.
CAVES = {"old_clockwork": 2, "sealed_crypt": 1, "mute_bell": 1, "still_pendulum": 1, "stuck_cog": 1}


def chance(name, often):
    """One in so many chunks, or below zero so many in every chunk."""
    if name in CAVES:
        return -CAVES[name]
    if name in BUILT:
        return min(900, max(500, often * 40))
    return often * 5 if name in ROCKS else often


if __name__ == "__main__":
    for name in sorted(BUILT | ROCKS | set(CAVES)):
        path = PLACED / f"{name}.json"
        # Always from the numbers of the lists, so that running this twice changes nothing more.
        import biomes
        often = chance(name, biomes.ALL_LANDMARKS[name][-1])
        feature = json.loads(path.read_text())
        feature["placement"][0] = {"type": "minecraft:rarity_filter", "chance": often} if often > 0 else {"type": "minecraft:count", "count": -often}
        path.write_text(json.dumps(feature, indent=2) + "\n")
        print(name, often)
