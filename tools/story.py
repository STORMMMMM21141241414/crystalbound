"""The story: Keystones, all blocks of its temples and arenas, the compass and the Heart, the eyes in the sky, and all its texts. Run after changing it.

    python3 tools/story.py
"""
import json
import math
import random
from pathlib import Path

from PIL import Image

from loot import item, write
from make_textures import EGG, save, shade, sprite

RES = Path(__file__).parents[1] / "src/main/resources"

# In the order of StoryBoss: boss, title, keystone, colour, what it says, sign on the keystone
BOSSES = [
    ("morrowick", "the Last Lantern", "lantern", 0xFFB648, None, ["...#...", "..###..", ".#...#.", ".#.+.#.", ".#+++#.", ".#.+.#.", "..###.."]),
    ("calligrave", "the Unwritten King", "paper", 0xE8E2D0, None, ["......#", "....###", "..####.", "######.", ".+###..", "..+##..", "...+..."]),
    ("cervane", "the Crownless Stag", "antler", 0x6FC8FF, "Again?", ["#.....#", "#.#.#.#", "###.###", ".##.##.", "..###..", "...+...", "...+..."]),
    ("mournhild", "the Grave Warden", "grave", 0x9FC8C0, None, ["..###..", ".#####.", ".##+##.", ".#+++#.", ".##+##.", ".##+##.", "#######"]),
    ("tzakuru", "the Jade Judge", "jade", 0x3FE08C, "You...", ["#######", "#+###+#", "#..#..#", "###+###", ".#+++#.", ".#...#.", "..###.."]),
    ("horolith", "the Stopped Hour", "clock", 0xFFD070, "Right on time.", ["..###..", ".#.+.#.", "#..+..#", "#..++.#", "#.....#", ".#...#.", "..###.."]),
    ("skaelor", "the Sky Abbot", "cloud", 0xD8ECFF, None, ["...##..", "..#++#.", ".#++++#", "#+++++#", "#######", ".......", ".##.##."]),
    ("vipressa", "the Shed Queen", "serpent", 0x9CE04C, None, ["..####.", ".#...+.", ".#.....", "..###..", ".....#.", ".#...#.", "..###.."]),
    ("rosmarrow", "the Red Knight", "rose", 0xFF4058, "Still standing?", ["..#.#..", ".#####.", ".#+++#.", ".##+##.", "..###..", "...+.+.", ".++++.."]),
    ("lethewyn", "the Drowned Memory", "soul", 0x40E0D8, "Back so soon?", ["...#...", "..##...", "..##.#.", ".#####.", ".#+++#.", ".#+++#.", "..###.."]),
    ("vhoor", "the Voiceless", "silence", 0xB8B4D0, None, [".......", "#.#.#.#", "#.#.#.#", "+++++++", "#.#.#.#", "#.#.#.#", "......."]),
    ("orrevane", "the Fallen Star", "star", 0xFFA850, "Once more, then.", ["...#...", "...#...", "..#+#..", "##+++##", "..#+#..", "...#...", "...#..."]),
]

TEXTS = {
    "story.crystalbound.calling": "The cosmos is calling",
    "message.crystalbound.altar.silent": "The stone stays silent",
    "message.crystalbound.altar.peaceful": "Nothing answers while the world is peaceful",
    "message.crystalbound.altar.closed": "The way is closed while others are fighting",
    "block.crystalbound.story_altar": "Cosmos Stone",
    "block.crystalbound.arena_lantern": "Great Lantern",
    "block.crystalbound.cosmos_light": "Light of the Way Back",
    "biome.crystalbound.cosmos": "Cosmos",
    "item.crystalbound.keystone.info": "Belongs in one of twelve frames",
    "item.crystalbound.morrowick_spawn_egg": "Morrowick Spawn Egg",
    "item.crystalbound.herald_spawn_egg": "Herald Spawn Egg",
    "entity.crystalbound.herald": "The Herald of the Cosmos",
    "boss.crystalbound.herald.title": "The Herald",
    "boss.crystalbound.herald.words": "of the Cosmos",
    "item.crystalbound.saint_spawn_egg": "Saint Spawn Egg",
    "entity.crystalbound.saint": "The Saint of “???”",
    "boss.crystalbound.saint.title": "The Saint",
    "boss.crystalbound.saint.words": "of “???”",
    "boss.crystalbound.saint.warning": "“You may not enter.”",
    "boss.crystalbound.saint.death": "“But... I was chosen.”",
    "block.crystalbound.saint_halo": "Halo of the Saint",
    "item.crystalbound.saint_halo.info": "Made with great care, and bent more than once",
    "block.crystalbound.keystone_frame": "Keystone Frame",
    "block.crystalbound.star_door": "Star Curtain",
    "block.crystalbound.star_gate": "Gate of Stars",
    "block.crystalbound.story_lamp": "Lamp of the Twelve",
    "block.crystalbound.rest_stone": "Rest Stone",
    "block.crystalbound.cosmos_portal": "Cosmos Portal",
    "item.crystalbound.unknown_compass": "Compass to ???",
    "item.crystalbound.unknown_compass.info": "Its needle does not care about north",
    "item.crystalbound.heart_of_the_herald": "Heart of the Herald",
    "item.crystalbound.heart_of_the_herald.info": "It still beats. Use it where the Herald fell",
    "message.crystalbound.rest_stone": "You will wake up here",
    "message.crystalbound.portal.silent": "The portal stays silent",
    "message.crystalbound.heart.silent": "The Heart stays silent here",
    "message.crystalbound.heart.no": "%s does not want to begin again",
    "structure.crystalbound.last_temple": "Temple of “???”",
    "story.crystalbound.reveal.1": "There you are. Again.",
    "story.crystalbound.reveal.2": "You do not remember. You never do.",
    "story.crystalbound.reveal.3": "You have won this fight more times than there are stars left to count.",
    "story.crystalbound.reveal.4": "Each time you win, it all begins anew. And so your world still stands.",
    "story.crystalbound.reveal.5": "“He” whose gaze you drew admires your perseverance. Such an unrelenting will. “He” admires it.",
    "story.crystalbound.reveal.6": "But destruction does not need to win. It only needs to wait.",
    "story.crystalbound.reveal.7": "It is a matter of time. And time is all you have, you and “Him”.",
    "story.crystalbound.reveal.8": "Go on, then. Save them again.",
    "story.crystalbound.saved": "Saved the world!....",
    "story.crystalbound.saved.small": "No... only delayed.",
    "screen.crystalbound.heart": "Begin the cycle again?",
    "screen.crystalbound.heart.lose": "What you give up",
    "screen.crystalbound.heart.lose.1": "All twelve bosses return, and with them the Saint and the Herald.",
    "screen.crystalbound.heart.lose.2": "The portal goes dark. Nobody can reach the End until twelve new Keystones are won.",
    "screen.crystalbound.heart.lose.3": "Every Keystone from this cycle crumbles to dust.",
    "screen.crystalbound.heart.keep": "What stays",
    "screen.crystalbound.heart.keep.1": "The world, your level, your skills and your gear.",
    "screen.crystalbound.heart.all": "This counts for the whole world, so everyone online has to agree.",
    "screen.crystalbound.heart.agreed": "%s of %s have agreed",
    "screen.crystalbound.heart.waiting": "You have agreed. Waiting for the others...",
    "screen.crystalbound.heart.yes": "Begin again",
    "screen.crystalbound.heart.no": "Not now",
    "entity.crystalbound.morrowick": "Morrowick, the Last Lantern",
    "item.crystalbound.calligrave_spawn_egg": "Calligrave Spawn Egg",
    "entity.crystalbound.calligrave": "Calligrave, the Unwritten King",
    "entity.crystalbound.paper_copy": "Paper Copy",
    "item.crystalbound.mournhild_spawn_egg": "Mournhild Spawn Egg",
    "entity.crystalbound.mournhild": "Mournhild, the Grave Warden",
    "boss.crystalbound.mournhild.title": "Mournhild",
    "boss.crystalbound.mournhild.words": "the Grave Warden",
    "item.crystalbound.tzakuru_spawn_egg": "Tzakuru Spawn Egg",
    "entity.crystalbound.tzakuru": "Tzakuru, the Jade Judge",
    "boss.crystalbound.tzakuru.title": "Tzakuru",
    "boss.crystalbound.tzakuru.words": "the Jade Judge",
    "item.crystalbound.skaelor_spawn_egg": "Skaelor Spawn Egg",
    "entity.crystalbound.skaelor": "Skaelor, the Sky Abbot",
    "boss.crystalbound.skaelor.title": "Skaelor",
    "boss.crystalbound.skaelor.words": "the Sky Abbot",
    "item.crystalbound.horolith_spawn_egg": "Horolith Spawn Egg",
    "entity.crystalbound.horolith": "Horolith, the Stopped Hour",
    "boss.crystalbound.horolith.title": "Horolith",
    "boss.crystalbound.horolith.words": "the Stopped Hour",
    "item.crystalbound.vipressa_spawn_egg": "Vipressa Spawn Egg",
    "entity.crystalbound.vipressa": "Vipressa, the Shed Queen",
    "boss.crystalbound.vipressa.title": "Vipressa",
    "boss.crystalbound.vipressa.words": "the Shed Queen",
    "entity.crystalbound.shed_skin": "Shed Skin",
    "item.crystalbound.rosmarrow_spawn_egg": "Rosmarrow Spawn Egg",
    "entity.crystalbound.rosmarrow": "Rosmarrow, the Red Knight",
    "boss.crystalbound.rosmarrow.title": "Rosmarrow",
    "boss.crystalbound.rosmarrow.words": "the Red Knight",
    "item.crystalbound.lethewyn_spawn_egg": "Lethewyn Spawn Egg",
    "entity.crystalbound.lethewyn": "Lethewyn, the Drowned Memory",
    "boss.crystalbound.lethewyn.title": "Lethewyn",
    "boss.crystalbound.lethewyn.words": "the Drowned Memory",
    "item.crystalbound.vhoor_spawn_egg": "Vhoor Spawn Egg",
    "entity.crystalbound.vhoor": "Vhoor, the Voiceless",
    "boss.crystalbound.vhoor.title": "Vhoor",
    "boss.crystalbound.vhoor.words": "the Voiceless",
    "item.crystalbound.orrevane_spawn_egg": "Orrevane Spawn Egg",
    "entity.crystalbound.orrevane": "Orrevane, the Fallen Star",
    "boss.crystalbound.orrevane.title": "Orrevane",
    "boss.crystalbound.orrevane.words": "the Fallen Star",
    "entity.crystalbound.open_grave": "Open Grave",
    "entity.crystalbound.flesh_strand": "Strand of Flesh",
    "entity.crystalbound.fallen_knight": "Fallen Knight",
    "item.crystalbound.cervane_spawn_egg": "Cervane Spawn Egg",
    "entity.crystalbound.cervane": "Cervane, the Crownless Stag",
    "boss.crystalbound.cervane.title": "Cervane",
    "boss.crystalbound.cervane.words": "the Crownless Stag",
    "boss.crystalbound.calligrave.title": "Calligrave",
    "boss.crystalbound.calligrave.words": "the Unwritten King",
    "entity.crystalbound.boss_part": "Boss",
    "boss.crystalbound.morrowick.title": "Morrowick",
    "boss.crystalbound.morrowick.words": "the Last Lantern",
}


STONE = (52, 50, 78)
GOLD = (206, 158, 66)


def rgb(color):
    return color >> 16 & 255, color >> 8 & 255, color & 255


def mix(a, b, f):
    return tuple(round(x + (y - x) * f) for x, y in zip(a, b))


def keystone(name, color, sign, path):
    """A wedge as at the top of an arch, cut from dark stone with stars in it. The sign and the edge shine in the colour of the boss."""
    rng = random.Random(name)
    main, stone = rgb(color), (44, 40, 66)
    img = Image.new("RGBA", (16, 16))

    def half(y):
        return 7.6 - (y - 1) * 0.2 if 1 <= y <= 14 else 0

    for y in range(16):
        for x in range(16):
            dx = abs(x - 7.5)
            if dx > half(y):
                continue
            edge = dx > half(y) - 1 or y in (1, 14)
            light = 1.25 - (x + y) / 40
            if edge:
                # Lit from the upper left, as all items.
                pixel = shade(mix(main, stone, 0.35), 1.15 if y == 1 or x < 7 and y < 9 else 0.62)
            elif rng.random() < 0.1 and not (3 <= x <= 11 and 3 <= y <= 11):
                pixel = (150, 156, 214, 255)
            else:
                pixel = shade(stone, light * rng.uniform(0.86, 1.1))
            img.putpixel((x, y), pixel)
    dots = {(4 + x, 4 + y): dot for y, row in enumerate(sign) for x, dot in enumerate(row) if dot != "."}
    for x, y in dots:
        img.putpixel((x + 1, y + 1), shade(stone, 0.45))
    for at, dot in dots.items():
        img.putpixel(at, (mix(main, (255, 255, 255), 0.65) if dot == "+" else main) + (255,))
    save(img, path)


def crystal(name, color):
    """Cut faces of the stone on the altar, bright in the middle."""
    main = rgb(color)
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            facet = (x + y) // 5 + (x - y + 16) // 6
            f = 0.3 + facet % 3 * 0.2 - math.hypot(x - 7.5, y - 7.5) * 0.06
            img.putpixel((x, y), mix(main, (255, 255, 255), f) + (255,) if f > 0 else shade(main, 1 + f))
    save(img, f"block/story_altar_{name}.png")


def blocks(assets):
    rng = random.Random(7)
    base = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            gold = y in (0, 1)
            base.putpixel((x, y), shade(GOLD if gold else STONE, (1.1 if y == 0 else 0.8) * rng.uniform(0.92, 1.08)))
    save(base, "block/story_altar_base.png")
    for lit in (True, False):
        img = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                rib = y % 8 == 7
                f = 1 - abs(x - 7.5) / 16
                if lit:
                    pixel = mix((255, 150, 40), (255, 240, 176), max(0, f * 1.5 - 0.6)) if not rib else (214, 118, 34)
                else:
                    pixel = shade((62, 54, 58) if not rib else (38, 33, 37), f * rng.uniform(0.94, 1.06) + 0.1)[:3]
                img.putpixel((x, y), pixel + (255,))
        save(img, f"block/arena_lantern{'' if lit else '_off'}.png")
    for name, color, alpha in (("cosmos_light", (240, 252, 255), 255), ("cosmos_light_glow", (140, 214, 255), 78)):
        img = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                img.putpixel((x, y), mix(color, (255, 255, 255), rng.random() * 0.4) + (alpha,))
        save(img, f"block/{name}.png")

    # A cut stone of steps, half of them turned, floating over a flat dish.
    parts = [cube([3, 0, 3], [13, 2, 13], "#base"), cube([5, 2, 5], [11, 3, 11], "#base")]
    for y, half in ((4, 1), (5, 2), (6, 3), (8, 4), (12, 3), (13, 2), (14, 1)):
        high = {6: 8, 8: 12}.get(y, y + 1)
        parts.append(cube([8 - half, y, 8 - half], [8 + half, high, 8 + half], "#stone", 15))
        if half > 1:
            parts.append(cube([8 - half, y, 8 - half], [8 + half, high, 8 + half], "#stone", 15, True))
    write(assets / "models/block/story_altar.json", {"parent": "minecraft:block/block", "textures": {"particle": "#stone", "base": "crystalbound:block/story_altar_base"}, "elements": parts})
    for i, (boss, *_) in enumerate(BOSSES):
        write(assets / f"models/block/story_altar_{boss}.json", {"parent": "crystalbound:block/story_altar", "textures": {"stone": f"crystalbound:block/story_altar_{boss}"}})
    write(assets / "blockstates/story_altar.json", {"variants": {f"boss={i}": {"model": f"crystalbound:block/story_altar_{b[0]}"} for i, b in enumerate(BOSSES)}})

    write(assets / "models/block/arena_lantern.json", {"parent": "minecraft:block/block", "textures": {"particle": "crystalbound:block/arena_lantern", "all": "crystalbound:block/arena_lantern"},
                                                       "elements": [cube([0, 0, 0], [16, 16, 16], "#all", 15)]})
    write(assets / "models/block/arena_lantern_off.json", {"parent": "minecraft:block/cube_all", "textures": {"all": "crystalbound:block/arena_lantern_off"}})
    write(assets / "blockstates/arena_lantern.json", {"variants": {"lit=true": {"model": "crystalbound:block/arena_lantern"}, "lit=false": {"model": "crystalbound:block/arena_lantern_off"}}})

    write(assets / "models/block/cosmos_light.json", {"parent": "minecraft:block/block", "textures": {"particle": "crystalbound:block/cosmos_light", "core": "crystalbound:block/cosmos_light",
                                                                                                      "glow": "crystalbound:block/cosmos_light_glow"},
                                                      "elements": [cube([6.5, 0, 6.5], [9.5, 32, 9.5], "#core", 15), cube([4, 0, 4], [12, 32, 12], "#glow", 15, True)]})
    write(assets / "blockstates/cosmos_light.json", {"variants": {"": {"model": "crystalbound:block/cosmos_light"}}})


def frame(name, color, sign):
    """The top of an empty frame: a hollow in the shape of a Keystone, with the faint sign of the one that belongs into it."""
    rng = random.Random(name + "frame")
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            border = min(x, y, 15 - x, 15 - y)
            hollow = 1 < y < 14 and abs(x - 7.5) < 6.2 - (y - 2) * 0.2
            pixel = shade(GOLD, 1.15 if y == 0 or x == 0 else 0.75) if border == 0 else shade((22, 20, 36) if hollow else STONE, rng.uniform(0.9, 1.1))
            img.putpixel((x, y), pixel)
    for y, row in enumerate(sign):
        for x, dot in enumerate(row):
            if dot != ".":
                img.putpixel((4 + x, 4 + y), mix(rgb(color), (22, 20, 36), 0.62) + (255,))
    save(img, f"block/keystone_frame_{name}.png")


def cube(low, high, faces, light=0, turned=False):
    """faces: one texture for all sides, or side: texture. The picture runs on over the edges of the parts."""
    if isinstance(faces, str):
        faces = {side: faces for side in ("north", "south", "east", "west", "up", "down")}
    part = {"from": low, "to": high, "faces": {side: {"texture": texture} for side, texture in faces.items()}}
    if high[1] > 16:
        # Taller than a block, so the picture is stretched instead of continued.
        for side, face in part["faces"].items():
            face["uv"] = [low[0], low[2], high[0], high[2]] if side in ("up", "down") else [low[0], 0, high[0], 16]
    if turned:
        part["rotation"] = {"origin": [8, 8, 8], "axis": "y", "angle": 45}
    if light:
        part.update(light_emission=light, shade=False)
    return part


def temple(assets):
    """Frames, curtain, rest stone and portal of the last temple."""
    rng = random.Random(31)
    side = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            # Shown from row 3 on, because a frame is 13 high.
            gold = y in (3, 4, 15) or x in (0, 15)
            seam = not gold and (x in (5, 10) or y == 9)
            side.putpixel((x, y), shade(GOLD if gold else STONE, (1.15 if y == 3 else 0.8 if gold else 0.7 if seam else 1) * rng.uniform(0.92, 1.08)))
    save(side, "block/keystone_frame_side.png")
    around = {s: "#side" for s in ("north", "south", "east", "west", "down")}
    write(assets / "models/block/keystone_frame.json", {"parent": "minecraft:block/block", "textures": {"particle": "#side", "side": "crystalbound:block/keystone_frame_side"},
                                                        "elements": [cube([0, 0, 0], [16, 13, 16], around | {"up": "#top"})]})
    # The Keystone lies in the hollow. Three boxes make its wedge, because there are no slanting ones.
    stone = [cube([low, 13, back], [16 - low, 14.5, front], "#stone", 12) for low, back, front in ((1, 1, 6), (2, 6, 11), (3, 11, 15))]
    write(assets / "models/block/keystone_frame_lit.json", {"parent": "crystalbound:block/keystone_frame", "elements": [cube([0, 0, 0], [16, 13, 16], around | {"up": "#top"}), *stone]})
    states = {}
    for i, (boss, _, key, *_) in enumerate(BOSSES):
        for lit in (False, True):
            name = f"keystone_frame_{key}" + ("_lit" if lit else "")
            textures = {"top": f"crystalbound:block/keystone_frame_{key}"} | ({"stone": f"crystalbound:block/keystone_{key}"} if lit else {})
            write(assets / f"models/block/{name}.json", {"parent": "crystalbound:block/keystone_frame" + ("_lit" if lit else ""), "textures": textures})
            states[f"boss={i},lit={str(lit).lower()}"] = {"model": f"crystalbound:block/{name}"}
    write(assets / "blockstates/keystone_frame.json", {"variants": states})

    # Three pictures in turn, so that the stars of the curtain are nowhere the same, and each with six frames in which they twinkle.
    frames = 6
    for opened in (False, True):
        for number in range(3):
            img = Image.new("RGBA", (16, 16 * frames))
            stars = [(rng.randrange(16), rng.randrange(16), rng.random(), rng.choice(((255, 255, 255), (170, 210, 255), (214, 180, 255)))) for _ in range(16 if opened else 11)]
            for f in range(frames):
                for y in range(16):
                    for x in range(16):
                        wave = 0.5 + 0.5 * math.sin((x + 3 * math.sin(y * math.pi / 8)) * math.pi / 4)
                        ground = mix((74, 112, 214), (150, 196, 255), wave) if opened else mix((7, 7, 20), (22, 20, 52), wave)
                        img.putpixel((x, y + 16 * f), ground + (112 if opened else 255,))
                for x, y, phase, color in stars:
                    shine = 0.5 + 0.5 * math.sin((f / frames + phase) * 2 * math.pi)
                    img.putpixel((x, y + 16 * f), mix((60, 70, 130), color, 0.35 + 0.65 * shine) + (255,))
            name = f"star_door{'_open' if opened else ''}_{number}"
            save(img, f"block/{name}.png")
            write(assets / f"textures/block/{name}.png.mcmeta", {"animation": {"frametime": 7, "interpolate": True}})
            write(assets / f"models/block/{name}.json", {"parent": "crystalbound:block/star_door", "textures": {"all": f"crystalbound:block/{name}"}})
    # Faces to the south, so the same from both sides.
    write(assets / "models/block/star_door.json", {"parent": "minecraft:block/block", "textures": {"particle": "#all"}, "elements": [cube([0, 0, 7], [16, 16, 9], "#all", 10)]})
    write(assets / "blockstates/star_door.json", {"variants": {
        f"facing={side},open={str(opened).lower()}": [{"model": f"crystalbound:block/star_door{'_open' if opened else ''}_{i}", **({"y": y} if y else {})} for i in range(3)]
        for side, y in (("north", 180), ("south", 0), ("east", 270), ("west", 90)) for opened in (False, True)}})

    rune = ["..####..", ".#....#.", "#..##..#", "#.#..#.#", "#.#.##.#", "#.#....#", "..#..##.", "...##..."]
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), shade((86, 88, 118), (1.1 - y / 50) * rng.uniform(0.9, 1.08)))
    for y, row in enumerate(rune):
        for x, dot in enumerate(row):
            if dot == "#":
                img.putpixel((4 + x, 4 + y), (178, 232, 255, 255))
    save(img, "block/rest_stone.png")
    crystal = "crystalbound:block/story_altar_skaelor"
    write(assets / "models/block/rest_stone.json", {"parent": "minecraft:block/block", "textures": {"particle": "#stone", "stone": "crystalbound:block/rest_stone",
                                                                                                    "base": "crystalbound:block/story_altar_base", "light": crystal},
                                                    "elements": [cube([2, 0, 2], [14, 3, 14], "#base"), cube([4, 3, 4], [12, 12, 12], "#stone", 6), cube([3, 12, 3], [13, 13, 13], "#base"),
                                                                 cube([6, 13, 6], [10, 15, 10], "#light", 15, True)]})
    write(assets / "blockstates/rest_stone.json", {"variants": {"": {"model": "crystalbound:block/rest_stone"}}})

    # The gate is made of the same stars, but from the front to the back. Open, only a veil is left.
    write(assets / "models/block/star_gate.json", {"parent": "minecraft:block/block", "textures": {"particle": "#all"}, "elements": [cube([0, 0, 4], [16, 16, 12], "#all", 10)]})
    for number in range(3):
        write(assets / f"models/block/star_gate_{number}.json", {"parent": "crystalbound:block/star_gate", "textures": {"all": f"crystalbound:block/star_door_{number}"}})
    write(assets / "blockstates/star_gate.json", {"variants": {
        f"open={str(opened).lower()}": [{"model": f"crystalbound:block/{'star_door_open' if opened else 'star_gate'}_{i}"} for i in range(3)] for opened in (False, True)}})

    for lit in (True, False):
        img = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                f = 1 - math.hypot(x - 7.5, y - 7.5) / 13
                pixel = mix((70, 190, 226), (236, 255, 255), f) if lit else mix((30, 40, 52), (62, 78, 92), f)
                img.putpixel((x, y), shade(pixel, rng.uniform(0.94, 1.04)))
        name = "story_lamp" + ("" if lit else "_off")
        save(img, f"block/{name}.png")
        write(assets / f"models/block/{name}.json", {"parent": "minecraft:block/block", "textures": {"particle": "#light", "light": f"crystalbound:block/{name}", "base": "crystalbound:block/story_altar_base"},
                                                     "elements": [cube([3, 0, 3], [13, 2, 13], "#base"), cube([4, 2, 4], [12, 12, 12], "#light", 15 if lit else 0), cube([3, 12, 3], [13, 14, 13], "#base"),
                                                                  cube([6, 14, 6], [10, 15, 10], "#base")]})
    write(assets / "blockstates/story_lamp.json", {"variants": {f"lit={str(lit).lower()}": {"model": f"crystalbound:block/story_lamp{'' if lit else '_off'}"} for lit in (True, False)}})

    # The stars of the portal are drawn by its block entity.
    write(assets / "models/block/cosmos_portal.json", {"textures": {"particle": "minecraft:block/obsidian"}})
    write(assets / "blockstates/cosmos_portal.json", {"variants": {"": {"model": "crystalbound:block/cosmos_portal"}}})


def compass(assets):
    """32 pictures, one for each direction of the needle. Number 0 points down and 16 up, as Minecraft counts them."""
    for number in range(32):
        angle = (number - 16) * math.pi / 16
        dx, dy = math.sin(angle), -math.cos(angle)
        img = Image.new("RGBA", (16, 16))
        for y in range(16):
            for x in range(16):
                cx, cy = x - 7.5, y - 7.5
                radius = math.hypot(cx, cy)
                if radius >= 7.4:
                    continue
                light = 1.2 - (x + y) / 34
                along, beside = cx * dx + cy * dy, abs(cx * dy - cy * dx)
                if radius > 6.2:
                    pixel = shade((26, 18, 40), light)
                elif radius > 5.1:
                    pixel = shade((122, 62, 190), light * 1.1)
                elif -3.4 < along < 4.8 and beside < (0.75 if along > 0 else 0.6):
                    pixel = (246, 226, 255, 255) if along > 3 else (196, 116, 255, 255) if along > 0 else (92, 78, 116, 255)
                else:
                    pixel = shade((14, 9, 24), 1.1 if (x * 5 + y * 3) % 7 else 2.6)
                img.putpixel((x, y), pixel)
        save(img, f"item/unknown_compass_{number:02}.png")
        write(assets / f"models/item/unknown_compass_{number:02}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"crystalbound:item/unknown_compass_{number:02}"}})
    entries = [{"model": {"type": "minecraft:model", "model": f"crystalbound:item/unknown_compass_{(16 + i) % 32:02}"}, "threshold": max(0, i - 0.5)} for i in range(33)]
    write(assets / "items/unknown_compass.json", {"model": {"type": "minecraft:range_dispatch", "property": "minecraft:compass", "target": "lodestone", "scale": 32, "entries": entries}})


def heart(assets):
    """Black, with a bright star where it was hit and cracks that glow."""
    rows = ["..ooo...ooo..", ".obbbo.obbbo.", "obhbbbobbbbdo", "obhbbbsbbbddo", "obbbvsssvbbdo", "obbvbbsbbvbdo", ".obbbbvbbbdo.", "..obbvbbbdo..", "...obbvbdo...", "....obbdo....", ".....obo.....", "......o......"]
    sprite("item/heart_of_the_herald.png", rows, dict(o=(14, 8, 22), b=(48, 26, 76), h=(118, 78, 168), d=(30, 16, 50), v=(190, 104, 255), s=(255, 246, 214)))
    item(assets, "heart_of_the_herald")


def halo(assets, data):
    """A golden ring with rays and a stone for each of the twelve. The same colours as on his back, see boss_saint.py."""
    size = 64
    img = Image.new("RGBA", (size, size))
    middle = size / 2 - 0.5
    for y in range(size):
        for x in range(size):
            dx, dy = x - middle, y - middle
            radius, angle = math.hypot(dx, dy), math.atan2(dx, -dy) % math.tau
            light = 1.15 - (x + y) / (size * 4)
            ray = abs((angle / math.tau * 12) % 1 - 0.5) * math.tau / 12 * radius
            if 20 <= radius < 23.4:
                pixel = shade((255, 217, 120) if 21 <= radius < 22.4 else (217, 166, 60), light)
            elif 23.4 <= radius < (30 if radius < 27 else 29.5) and ray < 1.1:
                pixel = shade((217, 166, 60), light * (0.9 if ray > 0.6 else 1.1))
            else:
                continue
            img.putpixel((x, y), pixel)
    for n, (_, _, _, color, _, _) in enumerate(BOSSES):
        a = n * math.tau / 12
        cx, cy = middle + math.sin(a) * 21.7, middle - math.cos(a) * 21.7
        tone = (color >> 16 & 255, color >> 8 & 255, color & 255)
        for y in range(size):
            for x in range(size):
                far = abs(x - cx) + abs(y - cy)
                if far < 4.6:
                    img.putpixel((x, y), shade(tone, 0.55) if far > 3.4 else (255, 255, 255, 255) if x - cx < -0.4 and y - cy < -0.4 and far < 2 else shade(tone, 1.1))
    save(img, "block/saint_halo.png")
    small = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            radius, angle = math.hypot(x - 7.5, y - 7.5), math.atan2(x - 7.5, 7.5 - y) % math.tau
            if 4.6 <= radius < 6.1:
                color = BOSSES[round(angle / math.tau * 12) % 12][3]
                stone = abs(angle / math.tau * 12 - round(angle / math.tau * 12)) < 0.22
                small.putpixel((x, y), (color >> 16 & 255, color >> 8 & 255, color & 255, 255) if stone else shade((236, 190, 84), 1.2 - (x + y) / 60))
            elif 6.1 <= radius < 8 and abs((angle / math.tau * 8) % 1 - 0.5) > 0.4:
                small.putpixel((x, y), shade((190, 140, 46), 1))
    save(small, "item/saint_halo.png")
    face = {"uv": [0, 0, 16, 16], "texture": "#halo"}
    write(assets / "models/block/saint_halo.json", {"parent": "minecraft:block/block", "ambientocclusion": False, "textures": {"particle": "minecraft:block/gold_block", "halo": "crystalbound:block/saint_halo"},
          "elements": [{"from": [-8, -8, 14.5], "to": [24, 24, 14.5], "shade": False, "light_emission": 12, "faces": {"north": face, "south": face | {"uv": [16, 0, 0, 16]}}}]})
    write(assets / "blockstates/saint_halo.json", {"variants": {f"facing={side}": {"model": "crystalbound:block/saint_halo"} | ({"y": turn} if turn else {}) for side, turn in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    item(assets, "saint_halo")
    write(data / "loot_table/blocks/saint_halo.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": "crystalbound:saint_halo"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def eyes():
    """All eyes in the sky share this picture: an open eye without its pupil, the pupil, and a white spot for everything that only has a colour."""
    rng = random.Random(13)
    img = Image.new("RGBA", (128, 32))
    for y in range(32):
        for x in range(64):
            u, v = (x - 31.5) / 32, (y - 15.5) / 16
            lid = (1 - abs(u) ** 1.7) * 0.96
            if abs(v) > lid:
                continue
            inside = 1 - abs(v) / max(lid, 0.01)
            edge = (lid - abs(v)) * 16
            vein = math.sin(u * 21 + math.sin(v * 9 + u * 5) * 2.4) > 0.86 and abs(u) > 0.35
            ball = mix((70, 34, 112), (196, 168, 224), min(1, inside * 1.5) * (1 - abs(u) * 0.6))
            pixel = (8, 2, 16) if edge < 1.2 else (206, 130, 255) if edge < 2.4 else (128, 40, 176) if vein else shade(ball, rng.uniform(0.93, 1.05))[:3]
            img.putpixel((x, y), pixel + (255,))
    for y in range(32):
        for x in range(32):
            dx, dy = (x - 15.5) / 16, (y - 15.5) / 16
            radius = math.hypot(dx, dy)
            if radius > 1:
                continue
            ray = 0.75 + 0.25 * math.sin(math.atan2(dy, dx) * 11)
            pixel = (20, 4, 36) if radius > 0.88 else mix((255, 190, 255), (124, 30, 214), min(1, radius * 1.15) * ray)
            if (dx / 0.24) ** 2 + (dy / 0.78) ** 2 < 1:
                pixel = (2, 0, 6)
            img.putpixel((64 + x, y), pixel + (255,))
    for y in range(4, 12):
        for x in range(100, 108):
            img.putpixel((x, y), (255, 255, 255, 255))
    save(img, "environment/eyes.png")


# Those that exist as bosses, with the biome of their temple. The order counts for old worlds, so new ones come last.
TEMPLES = {"morrowick": "lanternwood", "calligrave": "paper_isles", "cervane": "antler_forest", "mournhild": "gravewood", "tzakuru": "idol_jungle", "skaelor": "cloudstep_peaks", "horolith": "clockwork_caves", "vipressa": "serpent_mangroves", "rosmarrow": "bloodrose_thicket", "lethewyn": "soulwillow_valley", "vhoor": "silent_deep", "orrevane": "starfall_crater"}
# Below the ground. They have a set of their own, or they would take the places of those above them.
CAVES = ("horolith", "vhoor")


def temples(data):
    """Each of them stands only in its own biome. The chance for all of them is in temples.json."""
    for boss, biome in TEMPLES.items():
        write(data / f"worldgen/structure/temple_{boss}.json", {
            "type": "crystalbound:story_temple", "boss": boss, "biomes": f"#crystalbound:has_temple_{boss}", "step": "surface_structures",
            "spawn_overrides": {"monster": {"bounding_box": "full", "spawns": []}}} | ({"cave": True} if boss in CAVES else {}))
        write(data / f"tags/worldgen/biome/has_temple_{boss}.json", {"values": [f"crystalbound:{biome}"]})
    file = data / "worldgen/structure_set/temples.json"
    entries = lambda caves: {"structures": [{"structure": f"crystalbound:temple_{boss}", "weight": 1} for boss in TEMPLES if (boss in CAVES) == caves]}
    above = json.loads(file.read_text())
    write(file, above | entries(False))
    write(data / "worldgen/structure_set/temples_below.json", {"placement": above["placement"] | {"salt": 731904417}} | entries(True))
    write(data / "tags/worldgen/structure/titled.json", {"values": [f"crystalbound:temple_{boss}" for boss in TEMPLES] + ["crystalbound:last_temple"]})


AGAIN = {"cervane": "Again.", "tzakuru": "You.", "horolith": "Right on time. As always.", "rosmarrow": "Still standing.", "lethewyn": "Back so soon.", "orrevane": "Once more."}


def main():
    assets, data = RES / "assets/crystalbound", RES / "data/crystalbound"
    texts = dict(TEXTS)
    for boss, title, key, color, hint, sign in BOSSES:
        keystone(key, color, sign, f"item/{key}_keystone.png")
        keystone(key, color, sign, f"block/keystone_{key}.png")
        frame(key, color, sign)
        item(assets, f"{key}_keystone")
        crystal(boss, color)
        texts[f"item.crystalbound.{key}_keystone"] = key.capitalize() + " Keystone"
        texts[f"structure.crystalbound.temple_{boss}"] = "Temple of " + title
        if hint:
            texts[f"boss.crystalbound.{boss}.hint"] = f"“{hint}”"
            # From the second cycle on they are sure of it.
            texts[f"boss.crystalbound.{boss}.hint.again"] = f"“{AGAIN[boss]}”"
    blocks(assets)
    temple(assets)
    compass(assets)
    heart(assets)
    halo(assets, data)
    temples(data)
    eyes()
    base = (58, 42, 40)
    sprite("item/morrowick_spawn_egg.png", EGG, dict(o=shade(base, .5)[:3], b=base, h=shade(base, 1.35)[:3], d=shade(base, .75)[:3], s=(255, 182, 72)))
    item(assets, "morrowick_spawn_egg")
    for boss, base, spots in (("saint", (232, 227, 217), (36, 52, 110)), ("calligrave", (206, 202, 190), (38, 37, 44)), ("cervane", (107, 74, 52), (111, 200, 255)), ("mournhild", (111, 115, 112), (159, 228, 255)), ("tzakuru", (47, 138, 92), (232, 188, 80)), ("orrevane", (74, 67, 76), (255, 192, 72)), ("vhoor", (154, 150, 160), (40, 38, 60)), ("lethewyn", (44, 106, 114), (208, 255, 248)), ("rosmarrow", (168, 28, 48), (200, 152, 46)), ("vipressa", (63, 138, 62), (210, 204, 148)), ("skaelor", (221, 228, 234), (47, 114, 136)), ("horolith", (168, 96, 46), (159, 228, 255))):
        sprite(f"item/{boss}_spawn_egg.png", EGG, dict(o=shade(base, .5)[:3], b=base, h=shade(base, 1.2)[:3], d=shade(base, .75)[:3], s=spots))
        item(assets, boss + "_spawn_egg")
        write(data / f"loot_table/entities/{boss}.json", {"type": "minecraft:entity", "random_sequence": f"crystalbound:entities/{boss}", "pools": []})
    base = (224, 218, 204)
    sprite("item/herald_spawn_egg.png", EGG, dict(o=shade(base, .5)[:3], b=base, h=shade(base, 1.12)[:3], d=shade(base, .8)[:3], s=(217, 168, 60)))
    item(assets, "herald_spawn_egg")
    write(data / "loot_table/entities/herald.json", {"type": "minecraft:entity", "random_sequence": "crystalbound:entities/herald", "pools": []})
    # Everything it leaves is counted out to each player on its own.
    write(data / "loot_table/entities/morrowick.json", {"type": "minecraft:entity", "random_sequence": "crystalbound:entities/morrowick", "pools": []})
    file = assets / "lang/en_us.json"
    file.write_text(json.dumps(json.loads(file.read_text()) | texts, indent=2, ensure_ascii=False) + "\n")


if __name__ == "__main__":
    main()
