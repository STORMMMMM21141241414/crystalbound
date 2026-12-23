"""What the twelve bosses of the story leave and what is made of it: one material each, a weapon or shield, an accessory and a third thing.
gear.py asks for the gear. On its own it draws the third things and writes the texts: python3 tools/trophies.py (after pals.py)."""
import json
import math
import random

from PIL import Image, ImageDraw

import tiers
from make_textures import save, shade, sprite


def lit(x, y):
    return "h" if x + y < -4 else "d" if x + y > 4 else "b"


def ball(x, y, r):
    return x * x + y * y < r * r


def ring(x, y, r, w=.8):
    return abs((x * x + y * y) ** .5 - r) < w


def drop(x, y, wide=3.6):
    if -7 < y < 5:
        w = wide * (1 - ((y - 2) / 3.4) ** 2) ** .5 if y > 2 else wide * ((y + 7) / 9) ** .9
        return abs(x) < w


# boss: level, material (id, name, picture), colours (plate, trim, glow), weapon or shield (id, name, kind, element, text, extra pixels, basis),
# accessory (id, name, text, picture, secondary), third thing (id, name, text, ingredients next to 3 of the material)
STORY = {
    "morrowick": (6, ("undying_wick", "Undying Wick", lambda x, y: ("w" if ball(x, y + 2.4, 1.4) else "G") if drop(x * 1.2, y + 2) and y < 1.4 else "o" if abs(x - math.sin(y) * .8) < .8 and y >= 1.4 and y < 7 else None),
                  ((92, 62, 40), (214, 156, 66), (255, 196, 84)),
                  ("lampkeepers_pike", "Lampkeeper's Pike", "spear", "fire", "Burns brighter in the dark: up to 40 % more damage where there is no light", "12 3 w,11 4 w,10 2 G", "minecraft:copper_spear"),
                  ("keepers_light", "Keeper's Light", "15 % more damage while you stand near a light", lambda x, y: "t" if abs(((x * x + (y + 5) ** 2) ** .5) - 1.8) < .7 and y < -4 or -4 < y < -2.6 and abs(x) < 3 or 4.4 < y < 6 and abs(x) < 3.6 else
                   ("w" if ball(x, y - 1, 1.4) else "G" if ball(x, y - 1, 2.6) else "b" if abs(x) > 2 else "T") if -2.6 <= y <= 4.4 and abs(x) < 3 else None, "sap"),
                  ("warding_lantern", "Warding Lantern", "Hang or place it: no monster dares to appear within 32 blocks, and those that come near turn away", (("minecraft:lantern", 1), ("crystalbound:fire_essence", 8), ("minecraft:gold_ingot", 2)))),
    "calligrave": (12, ("unwritten_page", "Unwritten Page", lambda x, y: ("d" if y > 3 and x > 1.4 and x + y > 6 else "h" if x < -2.4 else "b") if abs(x + y * .15) < 4.6 and abs(y) < 6.4 and not (x > 2.4 and y < -4.4) else None),
                   ((236, 226, 200), (74, 62, 96), (84, 56, 148)),
                   ("quill_blade", "Quill Blade", "sword", "plant", "Every third hit writes a mark on the enemy that bursts a second later and hurts everybody around", "13 2 w,12 3 w,11 5 w,9 6 G,8 7 G", "minecraft:iron_sword"),
                   ("bookmark", "Bookmark", "Wear it. Sneak and jump on a spot to mark it, or press sneak and look straight up for three seconds to return there, once an hour", lambda x, y: ("G" if abs(x) < 1 and abs(y + 2) < 2.6 or abs(y + 2) < 1 and abs(x) < 2.4 else lit(x, y)) if abs(x) < 3.4 and -6.6 < y < 6.4 and not (y > 3 and abs(x) < (y - 3)) else None, "silk"),
                   ("paper_glider", "Paper Glider", "Wear it on your chest and jump in the air to glide. It is light and folds quickly", (("minecraft:paper", 24), ("crystalbound:silk", 8), ("minecraft:stick", 6)))),
    "cervane": (16, ("broken_tine", "Broken Tine", lambda x, y: ("w" if x - y > 1 and x + y < -5 else "G" if y > 3.4 else lit(x, y)) if abs(x + y * .5 - 1) < 1.7 - y * .1 and -7 < y < 6 or abs(x - 2.6 + (y + 1) * .8) < 1 and -4.6 < y < 1.6 and x > 0 else None),
                ((214, 200, 170), (92, 116, 148), (111, 200, 255)),
                ("ghost_antler_bow", "Ghost Antler Bow", "bow", "plant", "Every fifth arrow is a ghost stag that runs through all enemies in its way", "", "minecraft:bow"),
                ("herd_charm", "Herd Charm", "You are 15 % faster while other players or your animals are near", lambda x, y: ("G" if ball(x, y - 2.4, 1.2) else lit(x, y - 2)) if ball(x, y - 2.4, 3.2) else "w" if abs(abs(x) - 2 - (y + 7) * -.35) < .8 and y < 0 or abs(abs(x) - 4.8) < .8 and -5 < y < -2 or abs(y + 2.6) < .7 and 2 < abs(x) < 5 else None, "hide"),
                ("ghost_saddle", "Ghost Stag Saddle", "Never drops you: tames a horse at once, carries you through deep water, and neither horse nor rider is hurt by falls", (("minecraft:saddle", 1), ("crystalbound:hide", 8), ("crystalbound:silk", 4)))),
    "mournhild": (22, ("wardens_nail", "Warden's Nail", lambda x, y: ("h" if y < -4.6 else "b") if y < -3.4 and y > -6 and abs(x) < 3.6 else ("h" if x < -.4 else "G" if y > 4 else "d") if abs(x) < 1.5 - (y + 3) * .11 and -3.4 <= y < 7 else None),
                  ((84, 74, 70), (118, 128, 128), (159, 220, 208)),
                  ("coffin_lid", "Coffin Lid", "tower", None, "Whoever hits it is dragged by cold hands: slowed for three seconds", "", "minecraft:shield"),
                  ("grave_bell", "Grave Bell", "Rings softly when an enemy sneaks up behind you and shows where it is", lambda x, y: "t" if ring(x, y + 5.4, 1.4, .6) else "T" if ball(x, y - 5.4, 1.4) else ("G" if abs(y - 1.4) < .7 else lit(x, y)) if -4.4 < y < 4.4 and abs(x) < 2 + (y + 4.4) * .42 else None, "bone"),
                  ("keeping_gravestone", "Keeping Gravestone", "Carry it. When you die it stands up there and keeps everything you had until you come back", (("minecraft:chiseled_stone_bricks", 4), ("crystalbound:earth_essence", 12), ("crystalbound:bone", 6)))),
    "tzakuru": (26, ("mask_splinter", "Mask Splinter", lambda x, y: ("o" if ball(x - 1, y + 1.6, 1.4) else "t" if abs(y - 2.4) < .7 else "G" if y < -4 else lit(x, y)) if -4 < x < 4.4 - abs(y) * .2 and -6.6 < y < 6 and x > -3.6 + abs((y * 2) % 3 - 1.5) else None),
                ((52, 132, 92), (222, 182, 82), (90, 240, 170)),
                ("five_faced_staff", "Five-Faced Staff", "staff", "fire", "Sneak and use it to change its element: fire, plant, earth, lightning, water", "11 1 w,12 3 w", "minecraft:diamond"),
                ("verdict_bead", "Verdict Bead", "A hit with the right element also gives 8 focus", lambda x, y: ("w" if ball(x + 1.8, y + 1.8, 1.1) else "G" if ring(x, y, 2.4, .7) else "o" if ball(x, y, 1.2) else lit(x, y)) if ball(x, y, 5) else "t" if abs(x) < 1 and abs(y) < 7 else None, "core_dust"),
                ("five_masks", "Five Masks", "A carved mask to put up. Use it to turn to the next of its five faces", (("minecraft:jungle_planks", 8), ("minecraft:gold_nugget", 6)))),
    "horolith": (29, ("stopped_cog", "Stopped Cog", lambda x, y: ("o" if ball(x, y, 1.3) else "G" if ring(x, y, 2.6, .6) else lit(x, y)) if (x * x + y * y) ** .5 < 4.9 + (1.5 if math.cos(8 * math.atan2(y, x)) > .1 else 0) else None),
                 ((206, 166, 88), (104, 80, 60), (255, 226, 140)),
                 ("minute_hand", "Minute Hand", "spear", "lightning", "A second after a hit the same hit strikes again with half its strength", "13 2 w,8 7 G,6 9 G", "minecraft:diamond_spear"),
                 ("spare_minute", "Spare Minute", "When you use a skill it is ready again at once, every 2 minutes", lambda x, y: "t" if (abs(y) > 5 and abs(y) < 6.6 and abs(x) < 4.4) else ("G" if y > 2.4 and abs(x) < y - 1 or y < -1 and abs(x) < -y - 1.4 or abs(x) < .6 else "w") if abs(x) < .8 + abs(y) * .62 and abs(y) <= 5 else None, "core_dust"),
                 ("night_clock", "Clock of the Long Night", "Use it at night and the night runs past in a moment, once a day", (("minecraft:clock", 1), ("minecraft:dark_oak_planks", 8), ("crystalbound:lightning_essence", 12)))),
    "skaelor": (33, ("prayer_bead", "Prayer Bead", lambda x, y: ("w" if ball(x + 1.6, y + 1.6, 1.3) else "G" if abs(y - x * .3) < .7 else lit(x, y)) if ball(x, y, 4.6) else "t" if abs(x) < .9 and abs(y) < 7 else None),
                ((222, 232, 244), (126, 158, 200), (200, 236, 255)),
                ("gale_staff", "Gale Staff", "staff", "lightning", "Bolts carry a gale that pushes enemies away", "12 0 w,8 3 w,14 5 w", "minecraft:diamond"),
                ("cloud_sandal", "Cloud Sandal", "You can jump a third time in the air", lambda x, y: "w" if (ball(x + 3, y - 4.6, 2) or ball(x, y - 5, 2.2) or ball(x + -3, y - 4.6, 2)) else ("t" if abs(x - y * .3) < .8 else lit(x, y)) if abs(x) < 5 and 0 < y < 3.4 else "t" if ring(x + 1, y - .4, 4, .7) and y < 0 else "G" if x > 2.6 and abs(y + x * .5) < 1.6 and x < 6.6 else None, "feather"),
                ("wind_charm", "Wind Charm", "Use it on a waypoint: the wind there carries whoever jumps 40 blocks up, and travelers arrive high above it and float down", (("minecraft:string", 4), ("crystalbound:feather", 8), ("crystalbound:lightning_essence", 8)))),
    "vipressa": (36, ("shed_scale", "Shed Scale", lambda x, y: ("G" if abs(x) < .7 and y < 2 else "h" if int(y + 20) % 3 == 0 else lit(x, y)) if (x / 4.8) ** 2 + ((y + .6) / (6.4 if y > 0 else 5)) ** 2 < 1 else None),
                 ((92, 142, 62), (206, 184, 92), (186, 255, 96)),
                 ("twin_fang", "Twin Fang", "sword", "plant", "Every hit poisons, and every third hit poisons a second time: the venom doubles and bites at once", "10 1 G,9 2 b,8 3 b,7 4 b,6 5 b,5 6 b,9 1 o,8 2 o,7 3 o,6 4 o,5 5 o", "minecraft:netherite_sword"),
                 ("second_skin", "Second Skin", "One poison or wither that would kill you is shed instead, every 3 minutes", lambda x, y: ("d" if (int(x + 20) + int(y + 20)) % 3 == 0 else "h" if x < -1 else "b") if ring(x, y, 4.6, 1.5) and not (x > 2 and abs(y) < 1.6) else "G" if ball(x - 4.4, y - 1, 1.2) else None, "hide"),
                 ("serpent_antidote", "Serpent Antidote", "Cures poison, wither, slowness, weakness and blindness of you, your friends and animals within 10 blocks. Poison stays away for two minutes", (("minecraft:glass_bottle", 3), ("crystalbound:sap", 6), ("minecraft:glistering_melon_slice", 2)))),
    "rosmarrow": (39, ("red_steel", "Red Steel", lambda x, y: ("w" if abs(x + y + 2) < .8 else "G" if y - x > 4.6 else lit(x, y)) if abs(x + y * .5) < 5.6 - max(0, -y) * .3 and abs(y - x * .25) < 3 else None),
                  ((168, 40, 52), (226, 220, 226), (255, 96, 120)),
                  ("duelists_rose", "Duelist's Rose", "sword", "fire", "After a perfect block your next hit within three seconds does twice the damage and blooms", "11 4 G,3 9 G,4 10 G,3 11 G,2 10 G,3 10 w", "minecraft:netherite_sword"),
                  ("knights_oath", "Knight's Oath", "15 % more damage while exactly one enemy is near", lambda x, y: ("G" if ball(x, y + 1, 1.8) else "w" if abs(x) < .8 or abs(y + 1) < .8 else lit(x, y)) if abs(x) < 4.8 - max(0, y) * .75 and -5.6 < y < 6.4 else None, "claw"),
                  ("victory_banner", "Banner of Victories", "Shows a crest for each story boss you have beaten. Use it to read their names", (("minecraft:red_banner", 1), ("minecraft:gold_ingot", 3), ("crystalbound:silk", 4)))),
    "lethewyn": (42, ("drowned_tear", "Drowned Tear", lambda x, y: ("w" if ball(x + 1.4, y - .6, 1.2) else "G" if ball(x, y - 1.6, 2.2) else lit(x, y)) if drop(x, y, 4.4) else None),
                 ((60, 128, 140), (160, 220, 214), (120, 255, 240)),
                 ("willow_veil", "Willow Veil", "buckler", None, "A parry throws a veil of leaves: the attacker and all enemies around are blind for three seconds", "", "minecraft:shield"),
                 ("memory_pearl", "Memory Pearl", "Remembers a second set of skills. Sneak and swap your hands to switch between the two", lambda x, y: ("w" if ball(x + 1.6, y + 1, 1.2) else "G" if abs(math.hypot(x, y - .6) - 2 - math.atan2(y, x) * .4) < .6 else "h" if x + y < -1 else "b") if ball(x, y - .6, 4.2) else "t" if ring(x, y - .6, 5.6, .9) and y > 0 else None, "sap"),
                 ("memory_mirror", "Memory Mirror", "Sneak and use it to keep the picture of a place. Use it to see that place again, and how far away it is", (("minecraft:glass_pane", 4), ("minecraft:gold_ingot", 4), ("crystalbound:water_essence", 10)))),
    "vhoor": (46, ("quiet_bone", "Quiet Bone", lambda x, y: ("G" if abs(x + y) < .6 and abs(x) < 2.4 else lit(x, y)) if abs(x + y) < 1.8 and abs(x - y) < 9 or any(ball(x - a, y - b, 1.9) for a, b in ((-5, 3.4), (-3.4, 5), (5, -3.4), (3.4, -5))) else None),
              ((74, 70, 96), (168, 164, 194), (184, 180, 232)),
              ("silent_bow", "Silent Bow", "bow", "earth", "Makes no sound and gives no warning: an enemy that has not seen you takes 40 % more damage and does not learn who shot", "", "minecraft:bow"),
              ("dust_ring", "Dust Ring", "Shows hidden and invisible enemies within 24 blocks through walls", lambda x, y: "G" if abs(x) + abs(y + 4.6) < 2.6 else ("h" if x + y < 0 else "d") if ring(x, y - 1.2, 4.2, 1.1) else "t" if (int(x * 3 + 40) * 7 + int(y * 3 + 40) * 5) % 23 == 0 and ball(x, y, 7) else None, "bone"),
              ("muffled_boots", "Muffled Boots", "No step makes a sound: sculk does not feel you, and enemies notice you only from half as far", (("minecraft:netherite_boots", 1), ("minecraft:black_wool", 6), ("crystalbound:hide", 6)))),
    "orrevane": (50, ("star_core", "Star Core", lambda x, y: ("w" if ball(x, y, 1.8) else "G" if ball(x, y, 3.2) else lit(x, y)) if abs(x) ** .62 + abs(y) ** .62 < 6.9 ** .62 else None),
                 ((58, 48, 92), (255, 168, 80), (255, 226, 150)),
                 ("falling_star", "Falling Star", "sword", "fire", "A heavy hit calls down a star that crashes into the enemy and everybody around", "13 1 w,12 2 G,11 3 w,9 5 G,7 7 G", "minecraft:netherite_sword"),
                 ("small_sun", "Small Sun", "Light goes with you, frost cannot hurt you, and close enemies slowly burn", lambda x, y: ("w" if ball(x + 1, y + 1, 1.6) else "G" if ball(x, y, 3) else "t") if ball(x, y, 3.8) else "t" if math.cos(8 * math.atan2(y, x)) > .55 and ball(x, y, 6.9) else None, "core_dust"),
                 ("starfire_brazier", "Starfire Brazier", "Place it within 5 blocks of a Reinforcing Forge: the steps from +6 on cost half the essence", (("minecraft:cauldron", 1), ("minecraft:blaze_powder", 6), ("crystalbound:fire_essence", 16)))),
}
WEAPON, ACCESSORY, THIRD = 5, 3, 3
ESSENCE = {"morrowick": "fire", "calligrave": "plant", "cervane": "plant", "mournhild": "earth", "tzakuru": "earth", "horolith": "lightning", "skaelor": "lightning", "vipressa": "plant", "rosmarrow": "fire",
           "lethewyn": "water", "vhoor": "earth", "orrevane": "fire"}
MASKS = {"fire": (226, 92, 44), "plant": (92, 176, 72), "earth": (176, 128, 80), "lightning": (246, 204, 72), "water": (72, 148, 226)}

TEXTS = {
    "message.crystalbound.trophy.behind": "Behind you: %s",
    "message.crystalbound.trophy.marked": "The bookmark remembers this spot",
    "message.crystalbound.trophy.no_mark": "The bookmark has no spot yet. Sneak and jump to mark one",
    "message.crystalbound.trophy.returning": "The bookmark turns the page... keep still and look up",
    "message.crystalbound.trophy.returned": "You are back where you left the bookmark",
    "message.crystalbound.trophy.rests": "%s rests for %s more minutes",
    "message.crystalbound.trophy.silent": "Not here",
    "message.crystalbound.trophy.element": "%s: %s",
    "message.crystalbound.trophy.no_night": "The clock only runs at night",
    "message.crystalbound.trophy.night": "The night runs past...",
    "message.crystalbound.trophy.clock_rests": "The clock has to rest until the next night",
    "message.crystalbound.trophy.skills": "Your %s set of skills",
    "message.crystalbound.trophy.skills.first": "first",
    "message.crystalbound.trophy.skills.second": "second",
    "message.crystalbound.trophy.wind": "The wind now lives in this waypoint",
    "message.crystalbound.trophy.wind_already": "The wind already lives here",
    "message.crystalbound.trophy.wins": "Beaten: %s",
    "message.crystalbound.trophy.no_wins": "No story boss beaten yet",
    "message.crystalbound.trophy.grave": "Your gravestone keeps your things at %s, %s, %s",
    "message.crystalbound.trophy.grave_other": "This gravestone keeps the things of %s",
    "message.crystalbound.trophy.grave_back": "The gravestone gives everything back",
    "message.crystalbound.trophy.grave_empty": "It keeps nothing. Carry it with you when you go into danger",
    "message.crystalbound.trophy.mirror_kept": "The mirror keeps the picture of this place",
    "message.crystalbound.trophy.mirror_empty": "The mirror is empty. Sneak and use it at a place you like",
    "screen.crystalbound.mirror": "Memory Mirror",
    "screen.crystalbound.mirror.away": "%s blocks away, %s of here",
    "screen.crystalbound.mirror.other": "In another world",
    "screen.crystalbound.mirror.lost": "The picture has faded, but you remember the way",
    "message.crystalbound.trophy.brazier": "The starfire burns. Forge steps from +6 on cost half the essence near it",
}


def gear(write, assets, data, lang, item, arms, accessory, guard, low, drawn):
    """Called by gear.py: materials, weapons, shields, accessories and all 36 recipes."""
    from gear import palette
    for boss, (level, (material, title, picture), colors, weapon, relic, third) in STORY.items():
        sprite(f"item/{material}.png", drawn(picture), palette(colors))
        item(assets, material)
        lang["item.crystalbound." + material] = title
        tier = tiers.tier_of(level, True)
        origin = {"boss": boss, "tier": tier}
        name, title, kind, element, text, extra, basis = weapon
        if element:
            arms(name, title, kind, element, text, colors, level + 5, material, extra, **origin)
        else:
            guard(name, title, kind, text, colors, level + 5, material, **origin)
        essence = f"crystalbound:{ESSENCE[boss]}_essence"
        tiers.recipe(write, data, name, tier, [(material, WEAPON), (essence, 8), (basis, 1), *tiers.extras(tier, low, None, level, boss)], boss)
        name, title, text, picture, secondary = relic
        accessory(name, title, text, colors, drawn(picture), **origin)
        tiers.recipe(write, data, name, tier, [(material, ACCESSORY), (secondary, 4), ("minecraft:gold_ingot", 1), *tiers.extras(tier, low, None, level, boss)], boss)
        name, title, text, ingredients = third
        tiers.recipe(write, data, name, "common", [(material, THIRD), *ingredients], boss, 3 if name == "serpent_antidote" else 1)


# ---- the third things ----
def faces(low, high, texture, uv=None, glow=0, turned=None, shade_it=True):
    """A box. Without uv each side shows the part of the picture at its place."""
    out = {}
    for side, (a, b) in dict(north=(0, 1), south=(0, 1), east=(2, 1), west=(2, 1), up=(0, 2), down=(0, 2)).items():
        w, h = high[a] - low[a], high[b] - low[b]
        if uv:
            u, v = uv
        else:
            u, v = low[a], (16 - high[1]) if b == 1 else low[2]
        u, v = max(0, min(u, 16 - w)), max(0, min(v, 16 - h))
        out[side] = {"uv": [round(max(0, u), 2), round(max(0, v), 2), round(min(16, u + w), 2), round(min(16, v + h), 2)], "texture": "#" + texture}
    box = {"from": low, "to": high, "faces": out}
    if glow:
        box |= {"light_emission": glow, "shade": False}
    if turned:
        box["rotation"] = {"origin": turned[0], "axis": turned[1], "angle": turned[2]}
    return box


DISPLAY = {"gui": {"rotation": [30, 225, 0], "scale": [.7, .7, .7]}, "fixed": {"scale": [.6, .6, .6]}, "ground": {"translation": [0, 3, 0], "scale": [.3, .3, .3]},
           "firstperson_righthand": {"rotation": [0, 45, 0], "scale": [.4, .4, .4]}, "firstperson_lefthand": {"rotation": [0, 225, 0], "scale": [.4, .4, .4]},
           "thirdperson_righthand": {"rotation": [75, 45, 0], "translation": [0, 2.5, 0], "scale": [.375, .375, .375]}}


def noise(name, color, amount, seed, paint=None):
    rng = random.Random(seed)
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            img.putpixel((x, y), shade(color, 1 + rng.uniform(-amount, amount)))
    if paint:
        paint(ImageDraw.Draw(img), img)
    save(img, f"block/trophy/{name}.png")


def block(write, assets, data, name, textures, elements, facing=False, states=None, display=None):
    model = {"parent": "minecraft:block/block", "textures": {"particle": "crystalbound:block/trophy/" + textures[0], **{t: "crystalbound:block/trophy/" + t for t in textures}},
             "elements": elements, "display": display or DISPLAY}
    write(assets / f"models/block/{name}.json", model)
    one = {"model": "crystalbound:block/" + name}
    write(assets / f"blockstates/{name}.json", {"variants": states or ({f"facing={s}": {**one, **({"y": y} if y else {})} for s, y in SIDES} if facing else {"": one})})
    write(assets / f"items/{name}.json", {"model": {"type": "minecraft:model", "model": "crystalbound:block/" + name}})
    write(data / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": "crystalbound:" + name}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


SIDES = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def lantern(write, assets, data):
    noise("lantern_wood", (92, 62, 40), .1, 1, lambda d, i: [d.line((x, 0, x, 15), fill=(66, 42, 28)) for x in (3, 8, 12)])
    noise("lantern_gold", (214, 156, 66), .06, 2, lambda d, i: d.line((0, 0, 15, 0), fill=(250, 208, 120)))
    noise("lantern_fire", (255, 176, 70), .05, 3, lambda d, i: (d.ellipse((3, 3, 12, 14), fill=(255, 214, 120)), d.ellipse((5, 6, 10, 13), fill=(255, 246, 206))))
    posts = [faces([x, 2, z], [x + 1.5, 10, z + 1.5], "lantern_wood") for x in (3.5, 11) for z in (3.5, 11)]
    block(write, assets, data, "warding_lantern", ("lantern_wood", "lantern_gold", "lantern_fire"),
          [faces([3, 0, 3], [13, 2, 13], "lantern_wood"), faces([3, 10, 3], [13, 11.5, 13], "lantern_gold"), faces([4.5, 11.5, 4.5], [11.5, 13, 11.5], "lantern_wood"),
           faces([6.5, 13, 6.5], [9.5, 14, 9.5], "lantern_gold"), faces([7, 14, 7.6], [9, 16, 8.4], "lantern_gold"), faces([5.2, 2, 5.2], [10.8, 9.4, 10.8], "lantern_fire", glow=15), *posts,
           # Four charms of paper with the sign of an eye
           *[faces(a, b, "lantern_gold", glow=6) for a, b in (([7, 6.5, 3.2], [9, 9.5, 3.6]), ([7, 6.5, 12.4], [9, 9.5, 12.8]), ([3.2, 6.5, 7], [3.6, 9.5, 9]), ([12.4, 6.5, 7], [12.8, 9.5, 9]))]])


def gravestone(write, assets, data):
    def cross(d, img):
        for x, y, w, h in ((7, 2, 1, 8), (5, 4, 5, 1)):
            d.rectangle((x, y, x + w, y + h), fill=(159, 220, 208))
        for x in (4, 5, 6, 8, 9, 11):
            d.point((x, 12), fill=(70, 66, 74))
        d.line((3, 13, 12, 13), fill=(76, 72, 80))
    noise("grave_stone", (122, 118, 126), .12, 5)
    noise("grave_front", (122, 118, 126), .1, 6, cross)
    noise("grave_moss", (82, 108, 84), .2, 7)
    stone = faces([3, 2, 6.5], [13, 12, 10], "grave_stone")
    stone["faces"]["north"] = {"uv": [2.5, 2, 12.5, 14], "texture": "#grave_front"}
    block(write, assets, data, "keeping_gravestone", ("grave_stone", "grave_front", "grave_moss"),
          [faces([1, 0, 4], [15, 2, 12.5], "grave_stone"), stone, faces([4, 12, 6.5], [12, 13.5, 10], "grave_stone"), faces([5.5, 13.5, 6.5], [10.5, 14.5, 10], "grave_stone"),
           faces([0.8, 0, 2], [5, 1.2, 5], "grave_moss"), faces([10.6, 1.4, 5.8], [13.3, 4, 10.3], "grave_moss"), faces([6.2, 2, 5], [9.8, 3.4, 6.5], "grave_moss")], facing=True)


def masks(write, assets, data):
    rng = random.Random(8)
    models = {}
    for number, (name, color) in enumerate(MASKS.items()):
        img = Image.new("RGBA", (16, 16))
        for x in range(16):
            for y in range(16):
                img.putpixel((x, y), shade(color, rng.uniform(.92, 1.08) * (1.25 if x < 5 and y < 6 else .8 if x > 11 else 1)))
        d = ImageDraw.Draw(img)
        dark, gold = (34, 24, 28), (240, 200, 92)
        d.rectangle((0, 0, 15, 1), fill=gold)
        # Each face looks in its own way.
        eyes = {"fire": ((3, 5, 6, 7), (9, 5, 12, 7)), "plant": ((3, 6, 5, 6), (10, 6, 12, 6)), "earth": ((3, 5, 5, 8), (10, 5, 12, 8)), "lightning": ((2, 4, 6, 5), (9, 7, 13, 8)), "water": ((4, 5, 5, 8), (10, 5, 11, 8))}[name]
        for e in eyes:
            d.rectangle(e, fill=dark)
            d.point((e[0] + 1, e[1] + (e[3] - e[1]) // 2), fill=(255, 255, 220))
        d.rectangle((7, 7, 8, 10), fill=shade(color, .7))
        mouth = {"fire": [(3, 12), (5, 14), (10, 14), (12, 12)], "plant": [(4, 13), (11, 13)], "earth": [(4, 14), (6, 12), (9, 12), (11, 14)], "lightning": [(3, 13), (5, 12), (7, 14), (9, 12), (12, 13)], "water": [(6, 13), (9, 13)]}[name]
        d.line(mouth, fill=dark, width=2)
        for x in (1, 14):
            d.line((x, 5, x, 11), fill=gold)
        save(img, f"block/trophy/mask_{name}.png")
        front = faces([3, 2, 13], [13, 14, 15], "face")
        front["faces"]["north"] = {"uv": [0, 0, 16, 16], "texture": "#face"}
        horns = {"fire": [([2, 13, 13.5], [4, 17, 15]), ([12, 13, 13.5], [14, 17, 15])], "plant": [([6, 14, 13.5], [10, 17, 14.6]), ([4, 14, 14], [12, 15.4, 14.6])], "earth": [([1.5, 4, 13.5], [3, 10, 15.4]), ([13, 4, 13.5], [14.5, 10, 15.4])],
                 "lightning": [([7, 14, 13.6], [9, 18, 14.8]), ([3, 14, 13.6], [4.4, 16.4, 14.8]), ([11.6, 14, 13.6], [13, 16.4, 14.8])], "water": [([1.4, 9, 13.6], [3, 14, 14.8]), ([13, 9, 13.6], [14.6, 14, 14.8]), ([5, 14, 13.6], [11, 15, 14.8])]}[name]
        nose = faces([7, 6, 11.6], [9, 9.6, 13], "face", (7, 7))
        write(assets / f"models/block/five_masks_{name}.json", {"parent": "minecraft:block/block", "display": {**DISPLAY, "gui": {"rotation": [10, 160, 0], "translation": [0, 0, 0], "scale": [.95, .95, .95]}},
              "textures": {"particle": f"crystalbound:block/trophy/mask_{name}", "face": f"crystalbound:block/trophy/mask_{name}"},
              "elements": [front, nose, *[faces(a, b, "face", (0, 0)) for a, b in horns]]})
        models[number] = f"crystalbound:block/five_masks_{name}"
    write(assets / "blockstates/five_masks.json", {"variants": {f"facing={s},face={n}": {"model": m, **({"y": y} if y else {})} for s, y in SIDES for n, m in models.items()}})
    write(assets / "items/five_masks.json", {"model": {"type": "minecraft:model", "model": models[0]}})
    write(data / "loot_table/blocks/five_masks.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "crystalbound:five_masks"}]}]})


def clock(write, assets, data):
    def dial(d, img):
        d.rectangle((0, 0, 15, 15), fill=(30, 32, 66))
        d.ellipse((1, 1, 14, 14), fill=(238, 224, 186), outline=(196, 146, 66))
        for a in range(12):
            x, y = 7.5 + 5 * math.sin(a * math.pi / 6), 7.5 - 5 * math.cos(a * math.pi / 6)
            d.point((round(x), round(y)), fill=(70, 50, 40))
        d.line((7, 8, 7, 3), fill=(40, 30, 50), width=1)
        d.line((8, 8, 11, 10), fill=(166, 60, 50), width=1)
    noise("clock_wood", (74, 48, 34), .1, 9, lambda d, i: [d.line((x, 0, x, 15), fill=(52, 32, 24)) for x in (2, 7, 13)])
    noise("clock_gold", (214, 166, 78), .06, 10, lambda d, i: d.line((0, 0, 15, 0), fill=(255, 226, 150)))
    noise("clock_dial", (238, 224, 186), .03, 11, dial)
    face = faces([4, 7, 3.6], [12, 15, 4.4], "clock_dial")
    face["faces"]["north"] = {"uv": [0, 0, 16, 16], "texture": "#clock_dial"}
    block(write, assets, data, "night_clock", ("clock_wood", "clock_gold", "clock_dial"),
          [faces([2, 0, 3], [14, 2, 13], "clock_wood"), faces([3, 2, 4.4], [13, 16, 12], "clock_wood"), face, faces([2.4, 15.4, 3.4], [13.6, 16.8, 12.6], "clock_gold"), faces([5, 16.8, 5], [11, 18, 11], "clock_wood"),
           faces([7.6, 3, 4], [8.4, 6, 4.4], "clock_gold"), faces([6.8, 2.4, 3.8], [9.2, 4.2, 4.4], "clock_gold", glow=8), faces([2.4, 2, 3.8], [3.6, 15.4, 5], "clock_gold"), faces([12.4, 2, 3.8], [13.6, 15.4, 5], "clock_gold")], facing=True,
          display={**DISPLAY, "gui": {"rotation": [20, 200, 0], "translation": [0, -1, 0], "scale": [.8, .8, .8]}})


def banner(write, assets, data):
    """The cloth carries one crest for each win, up to twelve."""
    colors = [c[2][2] for c in STORY.values()]
    noise("banner_pole", (96, 64, 40), .1, 12)
    noise("banner_gold", (222, 176, 80), .06, 13)
    rng = random.Random(14)
    states = {}
    for wins in range(13):
        img = Image.new("RGBA", (32, 32))
        for x in range(32):
            for y in range(32):
                f = rng.uniform(.95, 1.05) * (1.12 if x % 8 < 4 else .95)
                img.putpixel((x, y), shade((142, 28, 40), f))
        d = ImageDraw.Draw(img)
        d.rectangle((0, 0, 31, 31), outline=(226, 180, 84))
        for i in range(12):
            x, y = 3 + i % 3 * 9, 2 + i // 3 * 7
            if i < wins:
                c = colors[i]
                d.polygon([(x + 4, y), (x + 7, y + 3), (x + 4, y + 6), (x + 1, y + 3)], fill=c, outline=shade(c, .55)[:3])
                d.point((x + 3, y + 2), fill=(255, 255, 255))
            else:
                d.point([(x + 4, y + 1), (x + 6, y + 3), (x + 4, y + 5), (x + 2, y + 3)], fill=(98, 18, 30))
        save(img, f"block/trophy/banner_{wins}.png")
        cloth = faces([1, 0, 7], [15, 21, 7.6], "cloth")
        for side in ("north", "south"):
            cloth["faces"][side] = {"uv": [0, 0, 16, 16], "texture": "#cloth"}
        write(assets / f"models/block/victory_banner_{wins}.json", {"parent": "minecraft:block/block", "textures": {
            "particle": "crystalbound:block/trophy/banner_0", "cloth": f"crystalbound:block/trophy/banner_{wins}", "banner_pole": "crystalbound:block/trophy/banner_pole", "banner_gold": "crystalbound:block/trophy/banner_gold"},
            "display": {**DISPLAY, "gui": {"rotation": [10, 200, 0], "translation": [0, -3.4, 0], "scale": [.62, .62, .62]}},
            "elements": [cloth, faces([7.2, 0, 7.8], [8.8, 24, 9.4], "banner_pole"), faces([0, 21, 6.9], [16, 22.4, 8.3], "banner_gold"), faces([4, 0, 5.4], [12, 1, 11.6], "banner_pole"), faces([6.6, 24, 7.2], [9.4, 27, 10], "banner_gold", glow=5)]})
        for s, y in SIDES:
            states[f"facing={s},wins={wins}"] = {"model": f"crystalbound:block/victory_banner_{wins}", **({"y": y} if y else {})}
    write(assets / "blockstates/victory_banner.json", {"variants": states})
    write(assets / "items/victory_banner.json", {"model": {"type": "minecraft:model", "model": "crystalbound:block/victory_banner_7"}})
    write(data / "loot_table/blocks/victory_banner.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "crystalbound:victory_banner"}]}]})


def brazier(write, assets, data):
    noise("star_iron", (58, 50, 82), .1, 15, lambda d, i: [d.point((x, y), fill=(196, 180, 255)) for x, y in ((3, 4), (11, 2), (7, 9), (13, 12), (2, 13))])
    noise("star_rim", (255, 168, 80), .06, 16)
    noise("star_fire", (255, 196, 90), .05, 17, lambda d, i: (d.ellipse((2, 2, 13, 13), fill=(255, 230, 150)), d.ellipse((5, 5, 10, 10), fill=(255, 255, 240))))
    legs = [faces([x, 0, z], [x + 2, 6, z + 2], "star_iron") for x in (3, 11) for z in (3, 11)]
    star = [faces([6.5, 10.5, 6.5], [9.5, 13.5, 9.5], "star_fire", (4, 4), 15), faces([7.4, 9, 7.4], [8.6, 15.4, 8.6], "star_fire", (4, 4), 15), faces([5, 11.4, 7.4], [11, 12.6, 8.6], "star_fire", (4, 4), 15), faces([7.4, 11.4, 5], [8.6, 12.6, 11], "star_fire", (4, 4), 15)]
    for s in star:
        s["rotation"] = {"origin": [8, 12, 8], "axis": "y", "angle": 45}
    block(write, assets, data, "starfire_brazier", ("star_iron", "star_rim", "star_fire"),
          [*legs, faces([2.4, 5, 2.4], [13.6, 7, 13.6], "star_iron"), *[faces(a, b, "star_rim") for a, b in (([1.6, 7, 1.6], [14.4, 9, 3]), ([1.6, 7, 13], [14.4, 9, 14.4]), ([1.6, 7, 3], [3, 9, 13]), ([13, 7, 3], [14.4, 9, 13]))],
           faces([3, 7, 3], [13, 8.2, 13], "star_fire", glow=15), *star])


def things(write, assets, data, lang):
    """The third things that are no blocks."""
    from gear import drawn, palette, armour, ICONS
    from loot import item
    pictures = {
        "paper_glider": ("calligrave", lambda x, y: ("t" if abs(x) < .8 else "G" if abs(abs(x) - 3.4) < .5 else "h" if x < 0 else "b") if abs(x) < 7.4 and -4 + abs(x) * .5 < y < 3.4 - abs(abs(x) - 3.4) * .8 else "e" if abs(x) < .7 and y < 6 and y > 0 else None),
        "ghost_saddle": ("cervane", lambda x, y: ("G" if abs(y + 1) < .7 and abs(x) < 3 else lit(x, y)) if abs(x) < 6 and -3.4 + (abs(x) < 3) * 1.4 < y < 1.6 else "t" if abs(abs(x) - 3.6) < .8 and 1.6 <= y < 4.4 else "w" if abs(abs(x) - 3.6) < 1.7 and 4.4 <= y < 6 else "G" if abs(abs(x) - 5) < .8 and -6 < y <= -3.4 else None),
        "wind_charm": ("skaelor", lambda x, y: "t" if y < -4.6 and ring(x, y + 5, 1.4, .7) else ("w" if ring(x, y + 1, 2, .6) else "h") if ring(x, y + 1, 3.2, .9) or ring(x, y + 1, 1.2, .6) else ("G" if y > 5 else "b") if any(abs(x - a) < .8 and 2.4 < y < b for a, b in ((-2.6, 5.6), (0, 7), (2.6, 5.6))) else None),
        "serpent_antidote": ("vipressa", lambda x, y: "e" if abs(x) < 1.6 and -7 < y < -4.6 else "w" if abs(x) < 1.4 and y <= -2 and y > -5 else ("w" if ball(x + 2, y - .4, 1) else "G" if y > 0 + math.sin(x) * .5 else "h") if ball(x, y - 2, 4.8) else None),
        "memory_mirror": ("lethewyn", lambda x, y: ("w" if abs(x + y + 3) < .8 else "G" if ball(x, y + 2, 2.6) else "h" if x + y < -2 else "b") if ball(x, y + 2, 3.6) else "t" if ball(x, y + 2, 5) else ("T" if y < 6 else "t") if abs(x) < 1 and 2.6 < y < 7.4 else None),
    }
    for name, (boss, picture) in pictures.items():
        sprite(f"item/{name}.png", drawn(picture), palette(STORY[boss][2]))
        item(assets, name)
    sprite("item/muffled_boots.png", ICONS["boots"], palette(((62, 58, 82), (110, 104, 140), (184, 180, 232))))
    item(assets, "muffled_boots")
    armour("muffled", ((62, 58, 82), (110, 104, 140), (184, 180, 232)), "muffled")
    layer = [{"texture": "crystalbound:muffled"}]
    write(assets / "equipment/muffled.json", {"layers": {"humanoid": layer, "humanoid_baby": layer, "humanoid_leggings": layer}})
    write(assets / "equipment/paper_glider.json", {"layers": {"wings": [{"texture": "crystalbound:paper_glider"}]}})
    # The two wings of the elytra lie at 22, 0: 10 wide, 20 high, 2 deep.
    img = Image.new("RGBA", (64, 32))
    rng = random.Random(18)
    for x in range(22, 46):
        for y in range(0, 22):
            fold = (x - 22) % 6
            color = (74, 62, 96) if y == 2 or x in (24, 33, 36, 45) else (238, 230, 206)
            img.putpixel((x, y), shade(color, rng.uniform(.96, 1.03) * (1 if fold < 3 else .88)))
    d = ImageDraw.Draw(img)
    for u in (25, 37):
        d.ellipse((u + 1, 7, u + 5, 12), outline=(132, 90, 196))
        d.line((u + 2, 15, u + 6, 18), fill=(84, 56, 148))
        d.line((u + 1, 14, u + 4, 14), fill=(84, 56, 148))
    save(img, "entity/equipment/wings/paper_glider.png")
    saddle(write, assets)


def saddle(write, assets):
    """A pale copy of the saddle in the colours of the ghost stag, for everything that can wear one."""
    import io
    import zipfile
    jar = zipfile.ZipFile("/root/.gradle/caches/fabric-loom/26.1.2/minecraft-client-only.jar")
    folder = "assets/minecraft/textures/entity/equipment/"
    layers = json.loads(jar.read("assets/minecraft/equipment/saddle.json"))["layers"]
    for layer, pictures in layers.items():
        source = pictures[0]["texture"].removeprefix("minecraft:")
        img = Image.open(io.BytesIO(jar.read(f"{folder}{layer}/{source}.png"))).convert("RGBA")
        for x in range(img.width):
            for y in range(img.height):
                r, g, b, a = img.getpixel((x, y))
                if a:
                    light = (r * 3 + g * 5 + b * 2) / 1000
                    img.putpixel((x, y), tuple(min(255, int(c * (.45 + light * 1.7))) for c in (126, 176, 214)) + (a,))
        save(img, f"entity/equipment/{layer}/ghost_saddle.png")
        layers[layer] = [{"texture": "crystalbound:ghost_saddle"}]
    write(assets / "equipment/ghost_saddle.json", {"layers": layers})


def main():
    from pals import RES, write
    assets, data = RES / "assets/crystalbound", RES / "data/crystalbound"
    lang = {}
    for draw in (lantern, gravestone, masks, clock, banner, brazier):
        draw(write, assets, data)
    things(write, assets, data, lang)
    texts = dict(TEXTS)
    blocks = ("warding_lantern", "keeping_gravestone", "five_masks", "night_clock", "victory_banner", "starfire_brazier")
    for *_, (name, title, text, _) in STORY.values():
        key = ("block" if name in blocks else "item") + ".crystalbound." + name
        texts[key], texts[f"item.crystalbound.{name}.info"] = title, text
    lang_file = assets / "lang/en_us.json"
    write(lang_file, json.loads(lang_file.read_text()) | texts)
    print(len(STORY), "materials,", len(STORY) * 3, "recipes")


if __name__ == "__main__":
    main()
