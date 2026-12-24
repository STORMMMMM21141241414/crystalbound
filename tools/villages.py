"""The special houses of the villages: eight buildings in five styles, the people in them, the quest board and its menu.

Structures are written as NBT files. The front of a house is at x = 0 and looks to -x, z runs along it. y = 0 is the floor, one block
above the street, except for the square, where y = 0 is the ground itself. Run it on its own: python3 tools/villages.py
"""
import gzip
import json
import random
import struct
from pathlib import Path

from PIL import Image, ImageDraw

from make_textures import save, shade

RES = Path(__file__).resolve().parent.parent / "src/main/resources"
DATA_VERSION = 4790

STYLES = {
    "plains": dict(ground="grass_block", path="dirt_path", base="cobblestone", log="oak_log", plank="oak_planks", wall="white_terracotta", roof="spruce", roofblock="spruce_planks",
                   fence="oak_fence", gate="oak_fence_gate", door="oak_door", slab="oak_slab", stairs="oak_stairs", step="cobblestone_stairs", trapdoor="oak_trapdoor", cloth="red", floor="oak_planks", yard="coarse_dirt", plant="oak_leaves", flower="poppy", stone="stone_bricks", bed="yellow"),
    "desert": dict(ground="sand", path="smooth_sandstone", base="cut_sandstone", log="chiseled_sandstone", plank="jungle_planks", wall="smooth_sandstone", roof="smooth_sandstone", roofblock="smooth_sandstone",
                   fence="jungle_fence", gate="jungle_fence_gate", door="jungle_door", slab="smooth_sandstone_slab", stairs="smooth_sandstone_stairs", step="smooth_sandstone_stairs", trapdoor="jungle_trapdoor", cloth="orange", floor="cut_sandstone", yard="smooth_sandstone", plant="cactus", flower="dead_bush", stone="cut_sandstone", bed="green"),
    "savanna": dict(ground="grass_block", path="dirt_path", base="mud_bricks", log="acacia_log", plank="acacia_planks", wall="terracotta", roof="acacia", roofblock="acacia_planks",
                    fence="acacia_fence", gate="acacia_fence_gate", door="acacia_door", slab="acacia_slab", stairs="acacia_stairs", step="mud_brick_stairs", trapdoor="acacia_trapdoor", cloth="yellow", floor="acacia_planks", yard="packed_mud", plant="acacia_leaves", flower="orange_tulip", stone="mud_bricks", bed="orange"),
    "taiga": dict(ground="grass_block", path="dirt_path", base="mossy_cobblestone", log="spruce_log", plank="spruce_planks", wall="stripped_spruce_wood", roof="dark_oak", roofblock="dark_oak_planks",
                  fence="spruce_fence", gate="spruce_fence_gate", door="spruce_door", slab="spruce_slab", stairs="spruce_stairs", step="mossy_cobblestone_stairs", trapdoor="spruce_trapdoor", cloth="purple", floor="spruce_planks", yard="podzol", plant="spruce_leaves", flower="fern", stone="stone_bricks", bed="purple"),
    "snowy": dict(ground="snow_block", path="dirt_path", base="stone_bricks", log="stripped_spruce_log", plank="spruce_planks", wall="calcite", roof="deepslate_tile", roofblock="deepslate_tiles",
                  fence="spruce_fence", gate="spruce_fence_gate", door="spruce_door", slab="spruce_slab", stairs="spruce_stairs", step="stone_brick_stairs", trapdoor="spruce_trapdoor", cloth="light_blue", floor="spruce_planks", yard="snow_block", plant="spruce_leaves", flower="blue_orchid", stone="stone_bricks", bed="blue"),
}
SIDES = {"north": (0, -1), "south": (0, 1), "west": (-1, 0), "east": (1, 0)}
# Nothing connects to these.
LOOSE = ("fence", "pane", "door", "stairs", "slab", "lantern", "torch", "carpet", "bed", "ladder", "air", "banner", "candle", "leaves", "barrel_", "grass", "poppy", "tulip", "fern", "orchid", "bush",
         "cactus", "pot", "bell", "chest", "anvil", "campfire", "water", "chain", "jigsaw", "board", "forge", "lectern", "rod", "grindstone", "stand", "cauldron", "button", "trapdoor", "path", "lily")


# ---- NBT ----
class D(float):
    """A double."""


def payload(value):
    if isinstance(value, bool):
        return 1, struct.pack(">b", value)
    if isinstance(value, D):
        return 6, struct.pack(">d", value)
    if isinstance(value, int):
        return 3, struct.pack(">i", value)
    if isinstance(value, str):
        data = value.encode()
        return 8, struct.pack(">H", len(data)) + data
    if isinstance(value, (list, tuple)):
        parts = [payload(v) for v in value]
        assert len({t for t, _ in parts}) <= 1, value
        return 9, struct.pack(">bi", parts[0][0] if parts else 0, len(parts)) + b"".join(p for _, p in parts)
    out = b""
    for key, v in value.items():
        kind, data = payload(v)
        out += struct.pack(">bH", kind, len(key)) + key.encode() + data
    return 10, out + b"\0"


# ---- building ----
class House:
    def __init__(self, style, seed):
        self.s = STYLES[style]
        self.style = style
        self.blocks, self.people = {}, []
        self.rng = random.Random(seed)
        self.size = None

    def name(self, block):
        """A key of the style, or a block of its own. Properties follow in brackets."""
        base, _, rest = block.partition("[")
        base = self.s.get(base, base)
        return base + ("[" + rest if rest else "")

    def set(self, x, y, z, block, nbt=None):
        self.blocks[x, y, z] = (self.name(block), nbt)

    def box(self, x0, y0, z0, x1, y1, z1, block):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    self.set(x, y, z, block)

    def walls(self, x0, y0, z0, x1, y1, z1, block):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if x in (x0, x1) or z in (z0, z1):
                    self.box(x, y0, z, x, y1, z, block)

    def posts(self, x0, y0, z0, x1, y1, z1, block="log"):
        for x in (x0, x1):
            for z in (z0, z1):
                self.box(x, y0, z, x, y1, z, block)

    def door(self, x, y, z, facing="east", hinge="left"):
        for half, up in (("lower", 0), ("upper", 1)):
            self.set(x, y + up, z, f"door[facing={facing},half={half},hinge={hinge}]")

    def window(self, x, y, z, high=1):
        for i in range(high):
            self.set(x, y + i, z, "glass_pane")

    def gable(self, x0, x1, z0, z1, y, wall="wall"):
        """A roof with its ridge along x that hangs over by one block on every side."""
        a, b, level = z0 - 1, z1 + 1, y
        while a < b:
            for x in range(x0 - 1, x1 + 2):
                self.set(x, level, a, self.s["roof"] + "_stairs[facing=south,half=bottom]")
                self.set(x, level, b, self.s["roof"] + "_stairs[facing=north,half=bottom]")
                # Under the edge, seen from outside.
                if x in (x0 - 1, x1 + 1) and a + 1 < b:
                    self.set(x, level, a + 1, self.s["roof"] + "_stairs[facing=north,half=top]")
                    self.set(x, level, b - 1, self.s["roof"] + "_stairs[facing=south,half=top]")
            for z in range(a + 1, b):
                for x in range(x0, x1 + 1):
                    self.set(x, level, z, wall if x in (x0, x1) else "air")
            a, b, level = a + 1, b - 1, level + 1
        if a == b:
            for x in range(x0 - 1, x1 + 2):
                self.set(x, level, a, self.s["roof"] + "_slab[type=bottom]")
                self.set(x, level - 1, a, "roofblock")
        return level

    def flat(self, x0, x1, z0, z1, y):
        """The roof of the desert, with a low wall around it."""
        self.box(x0, y, z0, x1, y, z1, "roofblock")
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                if x in (x0, x1) or z in (z0, z1):
                    corner = x in (x0, x1) and z in (z0, z1)
                    self.set(x, y + 1, z, "log" if corner else "slab[type=bottom]")

    def roof(self, x0, x1, z0, z1, y):
        if self.style == "desert":
            self.flat(x0, x1, z0, z1, y)
        else:
            self.gable(x0, x1, z0, z1, y)

    def room(self, x0, x1, z0, z1, high, windows=()):
        """Four walls on a base, with corners of logs. The floor is at y = 0."""
        self.box(x0, 0, z0, x1, 0, z1, "floor")
        self.walls(x0, 0, z0, x1, 0, z1, "base")
        self.box(x0 + 1, 1, z0 + 1, x1 - 1, high, z1 - 1, "air")
        self.walls(x0, 1, z0, x1, 1, z1, "base")
        self.walls(x0, 2, z0, x1, high, z1, "wall")
        self.posts(x0, 0, z0, x1, high, z1)
        for x, z in windows:
            self.window(x, 2, z)

    def lantern(self, x, y, z, hanging=True):
        self.set(x, y, z, f"{'soul_' if self.style == 'snowy' else ''}lantern[hanging={str(hanging).lower()}]")

    def entrance(self, x, z, block="step[facing=east,half=bottom]"):
        self.set(x, 0, z, "jigsaw[orientation=west_up]", {"joint": "aligned", "final_state": "minecraft:" + self.name(block), "name": "minecraft:building_entrance",
                 "pool": "minecraft:empty", "target": "minecraft:building_entrance", "id": "minecraft:jigsaw"})

    def bottom(self, x, y, z, pool, block):
        self.set(x, y, z, "jigsaw[orientation=up_north]", {"joint": "rollable", "final_state": "minecraft:" + self.name(block), "name": "minecraft:bottom",
                 "pool": "minecraft:village/" + pool, "target": "minecraft:bottom", "id": "minecraft:jigsaw"})

    def person(self, x, y, z, role, turn=90.0):
        self.people.append((x, y, z, "townsman", {"role": role, "Rotation": turn}))

    def chest(self, x, y, z, facing, table):
        self.set(x, y, z, f"chest[facing={facing}]", {"id": "minecraft:chest", "LootTable": "minecraft:chests/village/" + table})

    # ---- writing ----
    def connected(self, at):
        name, nbt = self.blocks[at]
        base = name.split("[")[0]
        if not (base.endswith("_fence") or base.endswith("_pane") or base.endswith("iron_bars")):
            return name, nbt
        sides = []
        for side, (dx, dz) in SIDES.items():
            other = self.blocks.get((at[0] + dx, at[1], at[2] + dz), ("air", None))[0].split("[")[0]
            same = other.endswith("_fence_gate") or other.endswith("_fence") if base.endswith("_fence") else other.endswith("_pane") or other.endswith("bars")
            sides.append(f"{side}={str(same or not any(part in other for part in LOOSE)).lower()}")
        return base + "[" + ",".join(sides) + "]", nbt

    def write(self, path):
        lows = [min(p[i] for p in self.blocks) for i in range(3)]
        size = self.size or [max(p[i] for p in self.blocks) - lows[i] + 1 for i in range(3)]
        assert size[0] <= 48 and size[2] <= 48
        palette, blocks = {}, []
        for at in sorted(self.blocks, key=lambda p: (p[1], p[0], p[2])):
            name, nbt = self.connected(at)
            entry = {"pos": [at[i] - lows[i] for i in range(3)], "state": palette.setdefault(name, len(palette))}
            if nbt:
                entry["nbt"] = nbt
            blocks.append(entry)
        states = []
        for name in palette:
            base, _, rest = name.partition("[")
            state = {"Name": base if ":" in base else "minecraft:" + base}
            if rest:
                state["Properties"] = dict(p.split("=") for p in rest.rstrip("]").split(","))
            states.append(state)
        entities = []
        for x, y, z, kind, nbt in self.people:
            pos = [x - lows[0], y - lows[1], z - lows[2]]
            nbt = dict(nbt)
            turn = nbt.pop("Rotation", 0.0)
            entities.append({"pos": [D(pos[0] + .5), D(pos[1]), D(pos[2] + .5)], "blockPos": pos, "nbt": {"id": "crystalbound:" + kind, **nbt, "Rotation": Turn(turn)}})
        root = {"DataVersion": DATA_VERSION, "size": size, "palette": states, "blocks": blocks, "entities": entities}
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(gzip.compress(struct.pack(">bH", 10, 0) + payload(root)[1], mtime=0))


class Turn:
    def __init__(self, yaw):
        self.yaw = yaw


plain = payload


def payload(value):  # noqa: F811 - floats only appear as the direction of somebody
    if isinstance(value, Turn):
        return 9, struct.pack(">biff", 5, 2, value.yaw, 0)
    return plain(value)


# ---- the eight buildings ----
def square(h):
    r = 8
    for x in range(-r, r + 1):
        for z in range(-r, r + 1):
            d = max(abs(x), abs(z))
            corner = abs(x) + abs(z) > 13
            h.set(x, 0, z, "ground" if corner else "stone" if d == r or (x == 0 or z == 0) and d > 3 else h.rng.choice(["base", "base", "path", "stone"]))
            for y in range(1, 6):
                if not corner:
                    h.set(x, y, z, "air")
    # Fountain with three basins
    for x in range(-3, 4):
        for z in range(-3, 4):
            far = x * x + z * z
            if far <= 13:
                h.set(x, 0, z, "stone")
                h.set(x, 1, z, "stone" if far > 5 else "water")
    h.box(0, 1, 0, 0, 3, 0, "stone")
    for side, (x, z) in SIDES.items():
        back = {"north": "south", "south": "north", "west": "east", "east": "west"}[side]
        h.set(x, 2, z, f"stone_brick_stairs[facing={back},half=top]" if h.style in ("plains", "taiga", "snowy") else f"step[facing={back},half=top]")
    h.set(0, 4, 0, "water")
    h.set(0, 3, 0, "stone")
    # Lamps, benches and plants
    for x in (-6, 6):
        for z in (-6, 6):
            h.box(x, 1, z, x, 2, z, "fence")
            h.set(x, 3, z, "log")
            for sx, sz in ((1 if x < 0 else -1, 0), (0, 1 if z < 0 else -1)):
                h.set(x + sx, 3, z + sz, "fence")
                h.lantern(x + sx, 2, z + sz)
    for z in (-3, 3):
        for x in (-6, 6):
            h.set(x, 1, z, f"stairs[facing={'west' if x < 0 else 'east'},half=bottom]")
            h.set(x, 1, z + (1 if z > 0 else -1), f"stairs[facing={'west' if x < 0 else 'east'},half=bottom]")
    for x in (-3, 3):
        h.set(x, 1, -7, "fence")
        h.set(x, 2, -7, f"potted_{h.s['flower']}")
    # The quest board under its own little roof
    for x in (2, 6):
        h.box(x, 1, 6, x, 3, 6, "fence")
    for x in (3, 4, 5):
        h.set(x, 1, 6, "slab[type=top]")
        h.set(x, 2, 6, "crystalbound:quest_board[facing=north]" if x == 4 else "crystalbound:quest_board[facing=north]")
    for x in range(1, 8):
        h.set(x, 4, 5, h.s["roof"] + "_stairs[facing=south,half=bottom]")
        h.set(x, 4, 7, h.s["roof"] + "_stairs[facing=north,half=bottom]")
        h.set(x, 4, 6, "roofblock")
        h.set(x, 5, 6, h.s["roof"] + "_slab[type=bottom]")
    h.lantern(2, 3, 5)
    h.lantern(6, 3, 5)
    # Bell in a frame
    for z in (-1, 1):
        h.box(-6, 1, z, -6, 3, z, "log")
    h.set(-6, 3, 0, "log[axis=z]" if h.style != "desert" else "log")
    h.set(-6, 2, 0, "bell[attachment=ceiling,facing=east]", {"id": "minecraft:bell"})
    for x, z, side in ((-r, 0, "west_up"), (0, -r, "north_up"), (0, r, "south_up"), (r, 0, "east_up")):
        h.set(x, 1, z, f"jigsaw[orientation={side}]", {"joint": "aligned", "final_state": "minecraft:structure_void", "name": "minecraft:street",
              "pool": f"minecraft:village/{h.style}/streets", "target": "minecraft:street", "id": "minecraft:jigsaw"})
    for x, z, pool in ((-4, 5, "common/iron_golem"), (5, -5, "common/cats"), (-5, -4, f"{h.style}/villagers"), (4, -4, f"{h.style}/villagers"), (-3, 6, f"{h.style}/villagers"), (4, 3, f"{h.style}/villagers")):
        h.bottom(x, 0, z, pool, "path")


def smithy(h):
    h.box(1, 0, 0, 10, 0, 10, "base")
    h.box(1, 1, 0, 10, 4, 10, "air")
    # Workshop, open to the street
    for x, z in ((1, 0), (1, 5), (1, 10), (5, 0), (5, 10)):
        h.box(x, 1, z, x, 4, z, "log")
    h.walls(5, 1, 0, 10, 4, 10, "wall")
    h.walls(5, 1, 0, 10, 1, 10, "base")
    h.posts(5, 1, 0, 10, 4, 10)
    h.box(5, 1, 3, 5, 3, 7, "air")
    for z in (3, 7):
        h.box(5, 1, z, 5, 4, z, "log")
    h.box(5, 4, 1, 5, 4, 9, "plank")
    for z in (2, 8):
        h.window(10, 2, z, 2)
    h.set(5, 2, 1, "glass_pane")
    h.set(5, 2, 9, "glass_pane")
    # The hearth in the middle of the back wall, with its chimney
    h.box(8, 1, 4, 10, 4, 6, "stone")
    h.set(8, 1, 5, "blast_furnace[facing=west,lit=false]", {"id": "minecraft:blast_furnace"})
    h.set(8, 2, 5, "campfire[facing=west,lit=true]", {"id": "minecraft:campfire"})
    h.box(8, 3, 5, 8, 3, 5, "iron_bars")
    h.set(8, 1, 4, "furnace[facing=west,lit=false]", {"id": "minecraft:furnace"})
    # The forge for everybody
    h.set(3, 0, 5, "stone")
    h.set(3, 1, 5, "crystalbound:reinforcing_forge[facing=west]")
    h.set(3, 1, 2, "anvil[facing=west]")
    h.set(3, 1, 8, "smithing_table")
    h.set(4, 1, 1, "grindstone[face=floor,facing=south]")
    h.set(9, 1, 1, "barrel[facing=up]", {"id": "minecraft:barrel"})
    h.set(9, 1, 2, "barrel[facing=up]", {"id": "minecraft:barrel"})
    h.set(9, 2, 1, "barrel[facing=west]", {"id": "minecraft:barrel"})
    h.set(9, 1, 9, "cauldron")
    h.chest(9, 1, 8, "west", "village_weaponsmith")
    h.lantern(3, 4, 3)
    h.lantern(3, 4, 7)
    h.lantern(7, 4, 2)
    h.roof(1, 10, 0, 10, 5)
    h.box(9, 5, 5, 9, 12, 5, "stone")
    h.set(9, 13, 5, "campfire[facing=west,lit=true]", {"id": "minecraft:campfire"})
    if h.style != "desert":
        h.box(1, 5, 1, 1, 5, 9, "plank")
    h.bottom(7, 0, 8, h.style + "/villagers", "base")
    for z in (4, 6):
        h.set(0, 0, z, "step[facing=east,half=bottom]")
    h.entrance(0, 5)


def lodge(h):
    h.room(2, 9, 0, 8, 4, [(9, 2), (9, 6), (5, 0), (5, 8), (2, 1), (2, 7)])
    h.roof(2, 9, 0, 8, 5)
    h.door(2, 1, 4)
    # Porch with trophies
    h.box(1, 0, 1, 1, 0, 7, "floor")
    for z in (1, 7):
        h.box(1, 1, z, 1, 4, z, "fence")
    h.set(1, 4, 4, "fence")
    h.set(1, 5, 4, "roofblock" if h.style != "desert" else "slab[type=bottom]")
    h.set(1, 3, 4, "skeleton_skull[rotation=12]", {"id": "minecraft:skull"}) if False else h.lantern(1, 3, 4)
    h.set(1, 1, 2, "hay_block[axis=y]")
    h.set(1, 1, 6, "target")
    # Counter, furs and bones
    for z in range(1, 6):
        h.set(6, 1, z, "stripped_oak_log[axis=z]" if h.style == "plains" else "plank")
    h.set(6, 2, 2, "white_candle[candles=3,lit=true]")
    h.set(8, 1, 1, "fletching_table")
    h.box(8, 1, 7, 8, 2, 7, "bone_block[axis=y]")
    h.set(7, 1, 7, "bone_block[axis=x]")
    h.set(3, 1, 1, "barrel[facing=up]", {"id": "minecraft:barrel"})
    h.set(3, 1, 7, "campfire[facing=west,lit=false]", {"id": "minecraft:campfire"})
    h.set(4, 1, 4, "brown_carpet")
    h.set(4, 1, 5, "white_carpet")
    h.set(5, 1, 4, "white_carpet")
    h.set(5, 1, 5, "brown_carpet")
    h.chest(8, 1, 6, "west", "village_fletcher")
    h.lantern(5, 4, 4)
    h.set(5, 5, 4, "plank")
    h.box(3, 5, 4, 8, 5, 4, "log[axis=x]" if h.style != "desert" else "roofblock")
    h.person(7, 1, 3, "hunter")
    h.entrance(0, 4)


def trader(h):
    cloth = h.s["cloth"]
    h.box(1, 0, 0, 6, 0, 8, "floor")
    h.walls(1, 0, 0, 6, 0, 8, "base")
    h.box(1, 1, 0, 6, 5, 8, "air")
    h.posts(1, 1, 0, 6, 4, 8, "log")
    h.box(6, 1, 1, 6, 4, 7, "wall")
    h.box(6, 1, 1, 6, 1, 7, "base")
    for z in (0, 8):
        h.box(4, 1, z, 5, 3, z, "wall")
        h.box(4, 1, z, 5, 1, z, "base")
    # Five lights in the back wall, one for each element
    for z, color in zip((1, 2, 4, 6, 7), ("red", "lime", "brown", "yellow", "blue")):
        h.set(6, 3, z, color + "_stained_glass")
    # Counter with candles
    for z in range(1, 8):
        h.set(3, 1, z, "plank" if z not in (1, 7) else "log")
        h.set(3, 2, z, {2: "red_candle[candles=2,lit=true]", 3: "green_candle[candles=3,lit=true]", 5: "yellow_candle[candles=2,lit=true]", 6: "blue_candle[candles=3,lit=true]"}.get(z, "air"))
    h.set(3, 1, 4, "slab[type=top]")
    h.set(5, 1, 1, "bookshelf")
    h.set(5, 2, 1, "bookshelf")
    h.set(5, 1, 7, "amethyst_block")
    h.set(5, 2, 7, "amethyst_cluster[facing=up]")
    h.set(5, 1, 6, "barrel[facing=up]", {"id": "minecraft:barrel"})
    # Awning in stripes
    for z in range(-1, 10):
        wool = (cloth if z % 2 else "white") + "_wool"
        carpet = (cloth if z % 2 else "white") + "_carpet"
        for x, y in ((0, 4), (1, 5), (2, 5), (3, 6), (4, 6), (5, 5), (6, 5), (7, 4)):
            h.set(x, y, z, wool)
        h.set(0, 3, z, h.s["trapdoor"] + "[facing=west,half=top,open=true]") if z in (-1, 9) else None
        for x, y in ((3, 7), (4, 7)):
            h.set(x, y, z, carpet)
    h.lantern(2, 4, 2)
    h.lantern(2, 4, 6)
    h.person(4, 1, 4, "essence_trader")
    h.entrance(0, 4)


def yard(h):
    # Not larger than the smithy, or many villages have no gap for it.
    h.box(1, 0, 0, 11, 0, 12, "yard")
    h.box(1, 1, 0, 11, 4, 12, "air")
    h.walls(1, 0, 0, 11, 0, 12, "base")
    h.walls(1, 1, 0, 11, 1, 12, "fence")
    for x in (1, 6, 11):
        for z in (0, 12):
            h.box(x, 1, z, x, 2, z, "log")
            h.lantern(x, 3, z, False)
    h.box(1, 1, 5, 1, 3, 5, "log")
    h.box(1, 1, 7, 1, 3, 7, "log")
    h.box(1, 4, 4, 1, 4, 8, "roofblock")
    h.box(1, 1, 6, 1, 3, 6, "air")
    h.set(0, 4, 6, h.s["cloth"] + "_wall_banner[facing=west]", {"id": "minecraft:banner"})
    # Fighting ground: a ring, three dummies and targets for archers
    for x in range(3, 10):
        for z in range(2, 11):
            far = ((x - 6) / 3.2) ** 2 + ((z - 6) / 4.2) ** 2
            if far < 1:
                h.set(x, 0, z, "smooth_stone" if far > .55 else "sand" if h.style != "desert" else "red_sand")
    for z in (3, 6, 9):
        h.people.append((8, 1, z, "training_dummy", {"Rotation": 90.0}))
    for z, y in ((1, 2), (2, 1), (10, 2)):
        h.box(10, 1, z, 10, max(1, y - 1), z, "hay_block[axis=y]")
        h.set(10, y, z, "target")
    h.set(10, 1, 9, "hay_block[axis=x]")
    # A roof for the trainer
    for z in (8, 11):
        h.box(2, 1, z, 2, 3, z, "fence")
        h.box(5, 1, z, 5, 3, z, "fence")
    h.box(2, 4, 8, 5, 4, 11, "slab[type=bottom]")
    h.set(3, 1, 11, "barrel[facing=up]", {"id": "minecraft:barrel"})
    h.set(4, 1, 11, "smithing_table")
    h.lantern(4, 3, 10)
    h.set(4, 4, 10, "plank")
    h.person(3, 1, 9, "trainer", 135.0)
    h.entrance(0, 6)


def healing(h):
    h.room(2, 9, 0, 8, 4, [(9, 4), (5, 0), (7, 0), (5, 8), (7, 8), (2, 2), (2, 6)])
    h.roof(2, 9, 0, 8, 5)
    h.door(2, 1, 4)
    h.box(1, 0, 3, 1, 0, 5, "base")
    # Garden of herbs in front
    for z in (0, 1, 7, 8):
        h.set(1, 0, z, "ground")
        h.set(1, 1, z, h.s["flower"] if z % 7 else "potted_" + h.s["flower"]) if h.style != "snowy" else h.set(1, 1, z, "potted_blue_orchid")
    for x, z, head in ((8, 1, "north"), (8, 7, "south")):
        step = -1 if head == "north" else 1
        h.set(x, 1, z, f"{h.s['bed']}_bed[facing={head},part=head]", {"id": "minecraft:bed"})
        h.set(x, 1, z - step, f"{h.s['bed']}_bed[facing={head},part=foot]", {"id": "minecraft:bed"})
    h.set(5, 1, 1, "brewing_stand", {"id": "minecraft:brewing_stand"})
    h.set(4, 1, 1, "water_cauldron[level=3]")
    h.set(6, 1, 1, "barrel[facing=up]", {"id": "minecraft:barrel"})
    h.set(4, 1, 7, "bookshelf")
    h.set(5, 1, 7, "bookshelf")
    h.set(4, 2, 7, "potted_red_tulip")
    h.set(5, 2, 7, "pink_candle[candles=3,lit=true]")
    for x in range(4, 8):
        for z in range(3, 6):
            h.set(x, 1, z, "pink_carpet" if (x in (4, 7)) != (z in (3, 5)) else "white_carpet")
    h.lantern(5, 4, 4)
    h.box(3, 5, 4, 8, 5, 4, "log[axis=x]" if h.style != "desert" else "roofblock")
    # A red cross above the door
    for y, z in ((4, 4), (3, 4)):
        pass
    h.set(1, 3, 3, "red_wall_banner[facing=west]", {"id": "minecraft:banner"})
    h.set(1, 3, 5, "white_wall_banner[facing=west]", {"id": "minecraft:banner"})
    h.person(6, 1, 4, "healer")
    h.bottom(7, 0, 2, h.style + "/villagers", "floor")
    h.entrance(0, 4)


def tower(h):
    h.box(1, 0, 0, 7, 0, 6, "base")
    h.box(2, 1, 1, 6, 11, 5, "air")
    h.walls(1, 1, 0, 7, 5, 6, "base")
    h.walls(1, 6, 0, 7, 10, 6, "wall")
    h.posts(1, 1, 0, 7, 10, 6)
    h.box(2, 5, 1, 6, 5, 5, "plank")
    h.box(2, 10, 1, 6, 10, 5, "plank")
    h.door(1, 1, 3)
    for y in (3, 7, 8):
        for z in (0, 6):
            h.window(4, y, z)
        h.window(7, y, 3)
        if y > 5:
            h.window(1, y, 3)
    # Platform, wider than the tower
    for x in range(0, 9):
        for z in range(-1, 8):
            edge = x in (0, 8) or z in (-1, 7)
            if edge:
                side = "east" if x == 0 else "west" if x == 8 else "south" if z == -1 else "north"
                h.set(x, 10, z, f"step[facing={side},half=top]")
                h.set(x, 11, z, "stone" if (x + z) % 2 else "slab[type=bottom]")
                if (x + z) % 2:
                    h.set(x, 12, z, "slab[type=bottom]")
            elif (x, z) != (6, 3):
                h.set(x, 11, z, "air")
    # A roof on four posts
    for x in (1, 7):
        for z in (0, 6):
            h.box(x, 11, z, x, 14, z, "log")
    if h.style == "desert":
        h.flat(1, 7, 0, 6, 15)
    else:
        for i in range(4):
            for x in range(i, 9 - i):
                for z in range(-1 + i, 8 - i):
                    side = "east" if x == i else "west" if x == 8 - i else "south" if z == -1 + i else "north" if z == 7 - i else None
                    if side and (x in (i, 8 - i)) != (z in (-1 + i, 7 - i)):
                        h.set(x, 15 + i, z, f"{h.s['roof']}_stairs[facing={side},half=bottom]")
                    elif side:
                        h.set(x, 15 + i, z, h.s["roof"] + "_slab[type=bottom]")
                    else:
                        h.set(x, 15 + i, z, "roofblock")
        h.set(4, 19, 3, h.s["roof"] + "_slab[type=bottom]")
    # Ladder up to the top
    for y in range(1, 11):
        h.set(6, y, 3, "ladder[facing=west]")
        h.set(7, y, 3, "log")
    h.lantern(4, 14, 3)
    h.lantern(4, 4, 3)
    h.lantern(4, 9, 3)
    h.set(2, 1, 1, "barrel[facing=up]", {"id": "minecraft:barrel"})
    h.set(2, 1, 5, "hay_block[axis=y]")
    h.set(2, 11, 3, "bell[attachment=floor,facing=west]", {"id": "minecraft:bell"})
    for z in (1, 5):
        h.set(0, 7, z, h.s["cloth"] + "_wall_banner[facing=west]", {"id": "minecraft:banner"})
    h.person(3, 1, 2, "guard")
    h.person(4, 11, 4, "guard")
    h.entrance(0, 3)


def maps(h):
    h.room(2, 8, 0, 8, 4, [(8, 2), (8, 6), (5, 0), (5, 8), (2, 1), (2, 7)])
    h.roof(2, 8, 0, 8, 5)
    h.door(2, 1, 4)
    h.box(1, 0, 3, 1, 0, 5, "base")
    # A bay window for the telescope
    h.set(8, 2, 4, "glass_pane")
    h.set(8, 3, 4, "glass_pane")
    h.set(7, 1, 4, "fence")
    h.set(7, 2, 4, "lightning_rod[facing=east,powered=false,waterlogged=false]")
    h.box(3, 1, 7, 6, 3, 7, "bookshelf")
    h.set(4, 2, 7, "chiseled_bookshelf[facing=north]", {"id": "minecraft:chiseled_bookshelf"})
    h.set(7, 1, 7, "barrel[facing=up]", {"id": "minecraft:barrel"})
    h.set(3, 1, 1, "cartography_table")
    h.set(4, 1, 1, "cartography_table")
    h.set(6, 1, 1, "lectern[facing=south]", {"id": "minecraft:lectern"})
    h.chest(7, 1, 1, "west", "village_cartographer")
    for z in range(3, 6):
        for x in (4, 5):
            h.set(x, 1, z, ("blue" if (x + z) % 2 else "light_blue") + "_carpet")
    h.lantern(5, 4, 4)
    h.box(3, 5, 4, 7, 5, 4, "log[axis=x]" if h.style != "desert" else "roofblock")
    h.set(1, 3, 3, "blue_wall_banner[facing=west]", {"id": "minecraft:banner"})
    h.set(1, 3, 5, "blue_wall_banner[facing=west]", {"id": "minecraft:banner"})
    h.person(6, 1, 3, "map_keeper")
    h.entrance(0, 4)


def lot(h):
    """A small meadow with stakes at its corners. Its ground is as high as the street. The village builds here later, see village/town/Lots.java."""
    for x in range(11):
        for z in range(11):
            h.set(x, -1, z, "path" if x == 0 and 4 <= z <= 6 else "ground")
            h.box(x, 0, z, x, 7, z, "air")
            if x and h.rng.random() < .22:
                h.set(x, 0, z, "dead_bush" if h.style == "desert" else "snow" if h.style == "snowy" else h.s["flower"] if h.rng.random() < .3 else "short_grass")
    for x in (1, 10):
        for z in (0, 10):
            h.set(x, 0, z, "fence")
    h.entrance(0, 5, "air")


# In the order of village/town/Building.java
LOTS = ["caravan_stop", "tavern", "shop", "workshop", "guard_house", "garden", "home"]
HOUSES = {"smithy": smithy, "hunters_lodge": lodge, "essence_trader": trader, "training_yard": yard, "healing_house": healing, "watchtower": tower, "map_house": maps}


# ---- the streets around the square ----
STREET = 28


def street(h):
    """Runs along x, with two plots on its south side that are large enough for each of our houses. Four of them start at the square like the
    sails of a windmill, so they are never in each other's way. The usual streets go on at the far end."""
    h.size = [STREET, 2, 16]
    for x in range(STREET):
        for z in range(3):
            if h.rng.random() < .94 or z == 1:
                h.set(x, 0, z, "path")

    def connect(x, z, side, name, pool, target):
        h.set(x, 1, z, f"jigsaw[orientation={side}_up]", {"joint": "aligned", "final_state": "minecraft:structure_void", "name": name,
              "pool": pool, "target": target, "id": "minecraft:jigsaw"})
    streets, houses = f"minecraft:village/{h.style}/streets", f"minecraft:village/{h.style}/houses"
    connect(0, 1, "west", "minecraft:street", "minecraft:empty", "minecraft:street")
    # Nothing may start at the far end.
    connect(STREET - 1, 1, "east", "crystalbound:end", streets, "minecraft:street")
    for x in (7, 21):
        connect(x, 2, "south", "minecraft:building_entrance", houses, "minecraft:building_entrance")
    for x in (9, 20):
        connect(x, 0, "north", "minecraft:building_entrance", houses, "minecraft:building_entrance")
    for x in (0, 14):
        h.bottom(x, 0, 3, h.style + "/decor", "ground")


# ---- people ----
PEOPLE = {
    # skin, hair, shirt, trousers, boots, what is special
    "hunter": ((206, 154, 118), (120, 110, 100), (74, 104, 52), (92, 70, 48), (52, 38, 28), "hood"),
    "essence_trader": ((232, 190, 158), (228, 226, 236), (96, 62, 148), (62, 42, 104), (40, 30, 62), "robe"),
    "trainer": ((178, 124, 90), (38, 30, 30), (166, 54, 48), (58, 54, 66), (34, 32, 40), "band"),
    "healer": ((240, 204, 178), (186, 98, 54), (240, 236, 228), (206, 196, 190), (120, 92, 80), "apron"),
    "map_keeper": ((222, 178, 142), (112, 96, 88), (46, 86, 138), (74, 66, 62), (60, 42, 32), "glasses"),
    "guard": ((202, 150, 116), (72, 50, 36), (126, 132, 146), (84, 88, 102), (58, 60, 72), "helmet"),
}


def person(name, skin, hair, shirt, trousers, boots, extra):
    img = Image.new("RGBA", (64, 64))
    rng = random.Random(name)

    def fill(x, y, w, h, color, amount=.06):
        for i in range(x, x + w):
            for j in range(y, y + h):
                img.putpixel((i, j), shade(color, (1 + rng.uniform(-amount, amount)) * (1.04 - .16 * (j - y) / h)))
    d = ImageDraw.Draw(img)
    gold = (226, 180, 84)
    # Head: top, bottom, then right, front, left, back
    fill(8, 0, 8, 8, hair)
    fill(16, 0, 8, 8, skin)
    fill(0, 8, 32, 8, skin)
    fill(0, 8, 8, 5, hair)
    fill(16, 8, 8, 5, hair)
    fill(24, 8, 8, 7, hair)
    fill(8, 8, 8, 2, hair)
    for x in (9, 13):
        d.point((x, 12), fill=(250, 250, 250))
        d.point((x + 1, 12), fill=(52, 78, 98))
        d.line((x, 11, x + 1, 11), fill=shade(hair, .8))
    d.line((11, 13, 12, 13), fill=shade(skin, .84))
    d.line((11, 14, 12, 14), fill=shade(skin, .66))
    # Body and limbs of the usual layout
    fill(20, 16, 8, 4, shirt)
    fill(28, 16, 8, 4, shirt)
    fill(16, 20, 24, 12, shirt)
    fill(44, 16, 8, 4, shirt)
    fill(40, 20, 16, 8, shirt)
    fill(40, 28, 16, 4, skin)
    fill(48, 16, 4, 4, skin)
    fill(4, 16, 8, 4, trousers)
    fill(0, 20, 16, 8, trousers)
    fill(0, 28, 16, 4, boots)
    fill(8, 16, 4, 4, boots)
    d.rectangle((16, 29, 39, 30), fill=shade(boots, 1.15))
    d.rectangle((23, 29, 24, 30), fill=gold)
    dark, bright = shade(shirt, .72), shade(shirt, 1.25)
    if extra == "hood":
        fill(40, 0, 8, 8, dark)
        fill(32, 8, 8, 8, dark)
        fill(48, 8, 16, 8, dark)
        d.rectangle((40, 8, 47, 9), fill=dark)
        d.line((40, 8, 40, 15), fill=dark)
        d.line((47, 8, 47, 15), fill=dark)
        d.line((20, 20, 27, 28), fill=(112, 76, 44), width=2)
        # The master of the Hunter Guild: a grey beard, fur on the shoulders and the golden antlers of the guild.
        fill(9, 13, 6, 3, (176, 168, 156))
        d.line((11, 14, 12, 14), fill=shade(skin, .66))
        for x in [*range(16, 40), *range(40, 56)]:
            for y in range(20, 22 + x % 2):
                img.putpixel((x, y), shade((134, 104, 74), rng.uniform(.8, 1.2)))
        d.point([(21, 23), (22, 24), (23, 25), (24, 25), (25, 24), (26, 23), (23, 26), (24, 26)], fill=gold)
        d.line((16, 28, 39, 28), fill=gold)
    elif extra == "robe":
        fill(0, 20, 16, 11, shirt)
        for x in (23, 24):
            d.line((x, 20, x, 31), fill=gold)
        for i, color in enumerate([(238, 96, 60), (120, 200, 80), (250, 216, 90), (90, 160, 236)]):
            d.point((21 + i * 2 - (i > 1), 24), fill=color)
        fill(9, 13, 6, 3, hair)
        d.line((11, 13, 12, 13), fill=shade(skin, .9))
        for x in range(0, 16, 4):
            d.line((x, 30, x + 3, 30), fill=gold)
        d.line((40, 27, 55, 27), fill=gold)
    elif extra == "band":
        d.line((0, 10, 31, 10), fill=(240, 230, 214))
        fill(40, 20, 16, 12, skin)
        d.line((40, 27, 55, 27), fill=(240, 230, 214))
        d.polygon([(20, 20), (27, 20), (23, 26)], fill=shade(skin, .96))
        fill(9, 14, 6, 2, hair)
        d.line((11, 14, 12, 14), fill=shade(skin, .66))
    elif extra == "apron":
        d.rectangle((23, 22, 24, 27), fill=(212, 58, 62))
        d.rectangle((21, 24, 26, 25), fill=(212, 58, 62))
        fill(0, 8, 8, 8, hair)
        fill(16, 8, 8, 8, hair)
        fill(24, 8, 8, 8, hair)
        d.rectangle((40, 8, 47, 9), fill=(250, 248, 244))
        fill(40, 0, 8, 8, (250, 248, 244))
    elif extra == "glasses":
        for x in (8, 12):
            d.rectangle((x, 11, x + 3, 13), outline=gold)
        d.line((20, 20, 27, 20), fill=bright)
        d.rectangle((25, 22, 26, 25), fill=(236, 222, 180))
        fill(9, 15, 6, 1, hair)
    elif extra == "helmet":
        steel = (150, 156, 170)
        fill(40, 0, 8, 8, steel)
        fill(32, 8, 32, 4, steel)
        fill(32, 12, 8, 3, steel)
        fill(48, 12, 16, 3, steel)
        d.line((32, 11, 63, 11), fill=gold)
        d.line((43, 12, 43, 14), fill=steel)
        d.line((44, 12, 44, 14), fill=steel)
        d.line((16, 22, 39, 22), fill=bright)
        d.polygon([(22, 23), (25, 23), (24, 27), (23, 27)], fill=(178, 46, 48))
        for x in range(40, 56):
            for y in (20, 21, 22):
                img.putpixel((x, y), shade(steel, 1.05 if y == 20 else .9))
    save(img, f"entity/townsman/{name}.png")


def dummy():
    img = Image.new("RGBA", (64, 64))
    rng = random.Random(3)
    straw, wood, sack = (214, 178, 84), (126, 90, 54), (204, 180, 138)

    def fill(x, y, w, h, color, lines):
        for i in range(x, x + w):
            for j in range(y, y + h):
                stripe = i if lines == "down" else j
                img.putpixel((i, j), shade(color, (.86 if stripe % 3 == 0 else 1) + rng.uniform(-.08, .08)))
    fill(0, 0, 32, 16, sack, "along")
    fill(0, 18, 32, 20, straw, "down")
    fill(0, 40, 50, 6, wood, "along")
    fill(0, 48, 48, 14, wood, "along")
    fill(48, 0, 12, 17, wood, "down")
    d = ImageDraw.Draw(img)
    for y in (26, 34):
        d.line((0, y, 31, y), fill=(112, 70, 40))
    # Target on the chest, crosses for eyes
    d.rectangle((8, 28, 13, 32), fill=(236, 232, 224))
    d.rectangle((9, 29, 12, 31), fill=(204, 52, 48))
    d.point((10, 30), fill=(250, 240, 220))
    for x in (9, 13):
        d.point([(x, 11), (x + 1, 12), (x + 1, 11), (x, 12)], fill=(70, 48, 34))
    d.line((10, 14, 13, 14), fill=(110, 78, 52))
    save(img, "entity/training_dummy.png")


# ---- quest board ----
def board():
    rng = random.Random(8)
    img = Image.new("RGBA", (16, 16))
    d = ImageDraw.Draw(img)
    for x in range(16):
        for y in range(16):
            img.putpixel((x, y), shade((142, 102, 60), (.8 if y % 5 == 4 else 1) + rng.uniform(-.07, .07)))
    d.rectangle((0, 0, 15, 15), outline=(94, 62, 36))
    for x, y, w, h, color in ((2, 2, 5, 6, (240, 230, 204)), (9, 3, 5, 5, (232, 214, 176)), (4, 9, 6, 5, (244, 236, 214)), (11, 10, 3, 4, (222, 200, 160))):
        d.rectangle((x, y, x + w - 1, y + h - 1), fill=color)
        for line in range(y + 2, y + h - 1, 2):
            d.line((x + 1, line, x + w - 2, line), fill=(140, 116, 88))
        d.point((x + w // 2, y), fill=(206, 54, 48))
    save(img, "block/quest_board.png")
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            img.putpixel((x, y), shade((112, 76, 44), (.84 if y % 4 == 3 else 1) + rng.uniform(-.06, .06)))
    save(img, "block/quest_board_side.png")


def menu():
    rng = random.Random(9)
    img = Image.new("RGBA", (256, 256))
    d = ImageDraw.Draw(img)
    w, h = 248, 166
    for x in range(w):
        for y in range(h):
            edge = min(x, y, w - 1 - x, h - 1 - y)
            plank = .8 if y % 24 in (0, 1) else 1
            color = (86, 56, 32) if edge < 7 else (132, 92, 54)
            img.putpixel((x, y), shade(color, plank * (1 + rng.uniform(-.06, .06)) * (1.15 if edge in (1, 2) else .7 if edge in (0, 6) else 1)))
    d.rectangle((58, 5, 189, 20), fill=(74, 46, 28), outline=(206, 160, 86))
    d.rectangle((10, 147, 237, 162), fill=(74, 46, 28), outline=(104, 68, 40))
    for i, color in enumerate([(246, 236, 208), (240, 226, 192), (248, 240, 218)]):
        x = 12 + i * 74
        d.rectangle((x + 2, 27, x + 69, 144), fill=(70, 46, 28))
        for a in range(68):
            for b in range(118):
                img.putpixel((x + a, 25 + b), shade(color, 1 + rng.uniform(-.025, .02) - .06 * b / 118))
        d.polygon([(x + 60, 142), (x + 67, 142), (x + 67, 135)], fill=(196, 172, 130))
        d.ellipse((x + 31, 22, x + 36, 27), fill=(206, 52, 46), outline=(120, 26, 26))
        d.point((x + 32, 23), fill=(255, 180, 160))
    save(img, "gui/quest_board.png")


TEXTS = {
    "block.crystalbound.quest_board": "Quest Board",
    "screen.crystalbound.quests.hunt": "Defeat %s %s monsters",
    "screen.crystalbound.quests.bring": "Bring %s × %s",
    "screen.crystalbound.quests.slay": "Defeat %s hostile mobs",
    "screen.crystalbound.quests.claim": "Claim",
    "screen.crystalbound.quests.done": "Done!",
    "screen.crystalbound.quests.next": "Each gives %2$s XP. New tasks in %1$s min",
    "message.crystalbound.quest_ready": "Quest complete! Claim your reward at a quest board",
    "entity.crystalbound.townsman": "Townsman",
    "entity.crystalbound.townsman.hunter": "Guild Master",
    "entity.crystalbound.townsman.essence_trader": "Essence Trader",
    "entity.crystalbound.townsman.trainer": "Trainer",
    "entity.crystalbound.townsman.healer": "Healer",
    "entity.crystalbound.townsman.map_keeper": "Map Keeper",
    "entity.crystalbound.townsman.guard": "Guard",
    "entity.crystalbound.training_dummy": "Training Dummy",
    "entity.crystalbound.training_dummy.damage": "%s damage · %s per second · posture %s%%",
    "message.crystalbound.townsman": "<%s> %s",
    "message.crystalbound.townsman.guard": "Stay close to the tower at night.",
    "message.crystalbound.townsman.healthy": "You look perfectly healthy to me.",
    "message.crystalbound.townsman.healed": "There, good as new!",
    "message.crystalbound.townsman.resting": "I need to rest. Come back in %s min.",
    "message.crystalbound.townsman.nothing_learned": "Learn a skill first, then I can help you to forget it.",
    "message.crystalbound.townsman.needs_essence": "I can free all your skill points for %s essence of any kind. You don't have enough.",
    "message.crystalbound.townsman.reset_offer": "Forget all your skills and get the points back for %s essence? Click me again if you are sure.",
    "message.crystalbound.townsman.reset": "Done. Your skill points are free again.",
    "message.crystalbound.townsman.needs_emeralds": "The arena in the %s (level %s) would suit you. A map costs %s emeralds.",
    "message.crystalbound.townsman.map_offer": "The arena in the %s (level %s) would suit you. Click me again to buy the map for %s emeralds.",
    "message.crystalbound.townsman.map": "Here is your way to the %s. Be careful!",
    "message.crystalbound.townsman.no_map": "I have never heard of a %s near here.",
    "item.crystalbound.arena_map": "Map to the %s",
}


def write(path, value):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(value, indent=2, ensure_ascii=False) + "\n")


def main():
    data, assets = RES / "data/crystalbound", RES / "assets/crystalbound"

    def pool(style, names):
        return {"fallback": "minecraft:empty", "elements": [{"weight": 1, "element": {"element_type": "minecraft:single_pool_element", "projection": "rigid",
                "location": f"crystalbound:village/{style}/{name}", "processors": {"processors": []}}} for name in names]}
    for style in STYLES:
        lots = {"lot_" + name: lot for name in LOTS}
        for name, build in {**HOUSES, **lots, "square": square}.items():
            house = House(style, name + style)
            build(house)
            house.write(data / f"structure/village/{style}/{name}.nbt")
        write(data / f"worldgen/template_pool/village/{style}.json", pool(style, [*HOUSES, *lots]))
        write(data / f"worldgen/template_pool/village/{style}_square.json", pool(style, ["square"]))
        way = House(style, "street" + style)
        street(way)
        way.write(data / f"structure/village/{style}/streets/sail.nbt")
        write(data / f"worldgen/template_pool/village/{style}_street.json", {"fallback": "minecraft:empty", "elements": [{"weight": 1, "element": {
              "element_type": "minecraft:single_pool_element", "projection": "terrain_matching", "location": f"crystalbound:village/{style}/streets/sail",
              "processors": {"processors": []} if style == "desert" else "minecraft:street_" + ("snowy_or_taiga" if style in ("snowy", "taiga") else style)}}]})
    for name, look in PEOPLE.items():
        person(name, *look)
    dummy()
    board()
    menu()
    faces = {side: {"texture": "#front" if side in ("north", "south") else "#side"} for side in ("north", "south", "east", "west", "up", "down")}
    write(assets / "models/block/quest_board.json", {"parent": "minecraft:block/block", "textures": {"particle": "crystalbound:block/quest_board_side",
          "front": "crystalbound:block/quest_board", "side": "crystalbound:block/quest_board_side"}, "elements": [{"from": [0, 0, 6.5], "to": [16, 16, 9.5], "faces": faces}]})
    write(assets / "blockstates/quest_board.json", {"variants": {f"facing={side}": {"model": "crystalbound:block/quest_board", **({"y": y} if y else {})}
          for side, y in (("north", 0), ("east", 90), ("south", 180), ("west", 270))}})
    write(assets / "items/quest_board.json", {"model": {"type": "minecraft:model", "model": "crystalbound:block/quest_board"}})
    write(data / "loot_table/blocks/quest_board.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": "crystalbound:quest_board"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
    write(RES / "data/minecraft/tags/block/mineable/axe.json", {"values": ["crystalbound:quest_board"]})
    lang_file = assets / "lang/en_us.json"
    lang = json.loads(lang_file.read_text())
    for element in ("fire", "plant", "earth", "lightning", "water"):
        lang.setdefault("element.crystalbound." + element, element.capitalize())
    lang.update(TEXTS)
    write(lang_file, lang)
    print(len(STYLES) * (len(HOUSES) + 1), "buildings")


if __name__ == "__main__":
    main()
