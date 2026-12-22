"""The new biomes, everything about them in one place: climate, ground, plants, landmarks, the five companions that live only there, their parts and
what can be made of them. pals.py, loot.py, gear.py, sigils.py and biomes.py read it. The models are in realm_models.py.

To add a biome: one entry in REALMS and five models. Then run pals.py, sigils.py and biomes.py.
"""
import json
import math
from dataclasses import dataclass, field


@dataclass
class Kind:
    """One of the five companions. The first two give a weapon each, the next two the armour, the last one is the Alpha and gives an accessory."""
    id: str
    element: str
    role: str
    health: int
    attack: int
    speed: float
    abilities: str
    part: str
    title: str
    secondary: str
    color: tuple
    shape: object
    flags: str = ""


@dataclass
class Realm:
    id: str
    level: tuple
    climate: str
    material: tuple  # id, name, colour, picture
    look: tuple  # as in biomes.BIOMES: temperature, rain, colours, particle, plants, extra attributes
    ground: dict
    landmarks: dict
    kinds: list
    weapons: list  # id, name, kind, what it does, colours, extra pixels
    armor: tuple  # id, name, bonus, colours
    accessory: tuple  # id, name, what it does, colours, picture
    shields: dict = field(default_factory=dict)  # id: name, kind, number of the companion, what it does, colours, sign
    boss: str = ""  # its sigil is made of the parts of this biome
    tags: str = ""

    @property
    def name(self):
        return self.id.replace("_", " ").title()


# ---- Pictures: a function says which colour is at a place seen from the middle, see gear.drawn ----
def lit(x, y):
    return "h" if x + y < -4 else "d" if x + y > 4 else "b"


def ball(x, y, r):
    return x * x + y * y < r * r


def flame(x, y, wide=3.6):
    """A drop with the point up, from y -7 to y 5."""
    if -7 < y < 5:
        w = wide * (1 - ((y - 2) / 3.4) ** 2) ** .5 if y > 2 else wide * ((y + 7) / 9) ** .9
        if abs(x) < w:
            return "w" if abs(x) < w - 2 and y > 0 else "h" if abs(x) < w - 1 else "b"


PICTURES = {
    "whisper_seed": lambda x, y: "w" if y < -2 and abs(abs(x) - (-2 - y) * .9) < .8 or abs(x) < .6 and y < 1 else lit(x, y) if (x / 2.4) ** 2 + ((y - 3.4) / 3.4) ** 2 < 1 else None,
    "lantern_amber": lambda x, y: ("w" if ball(x + 1.5, y + 1, 1.3) else "h" if ball(x, y - 1, 2.6) else lit(x, y)) if (x / 4.8) ** 2 + ((y - .6) / (6.4 if y < 0 else 5)) ** 2 < 1 else None,
    "fen_wax": lambda x, y: lit(x, y) if (x / 6) ** 2 + ((y + 1) / 3.8) ** 2 < 1 or abs(x + 3) < 1 and 0 < y < 5.6 or abs(x - 1) < 1 and 0 < y < 4 or abs(x - 4) < 1 and 0 < y < 6.6 else None,
    "drift_parasol": lambda x, y: ("w" if int(x * 2 + 40) % 5 == 0 else lit(x, y + 3)) if x * x + (y - 0) ** 2 < 44 and y < -1 else "h" if y < .4 and abs(abs(x) - 3) < 3 and int(x + 20) % 3 == 0 else "d" if abs(x) < .6 and y < 6.6 else None,
    "gossip_tongue": lambda x, y: ("d" if abs(x + y * .2) < .7 and y > -3 else lit(x, y)) if abs(x + y * .2) < (2.6 if y < 2 else 2.6 + (y - 2) * .3) and -6.4 < y < 5 and not (y > 3.4 and abs(x + 1) < .8) else None,
    "blade_ear": lambda x, y: ("w" if abs(x + y) < .8 else "h" if x + y < 0 else "b") if abs(x + y) < 2.8 * (1 - (abs(x - y) / 13) ** 2) and abs(x - y) < 13 else None,
    "living_loam": lambda x, y: "G" if y < -.4 and (abs(x) < .6 or (abs(x) - 2) ** 2 + (y + 4.5) ** 2 * 1.6 < 3.4) else ("d" if (int(x * 2 + 30) * 7 + int(y * 2 + 30) * 5) % 9 < 2 else lit(x, y - 3)) if (x / 6) ** 2 + ((y - 3) / 3.6) ** 2 < 1 else None,
    "mothers_breath": lambda x, y: "w" if ball(x, y, 1.6) else ("h" if ((x * x + y * y) ** .5 * 1.1 - math.atan2(y, x)) % 3.1416 < 1.3 else "b") if ball(x, y, 6.2) else None,
    "wick_core": lambda x, y: flame(x * 1.25, y + 1.4) if y < 2.4 and flame(x * 1.25, y + 1.4) else "e" if abs(x) < .8 and y < 4 else lit(x, y - 4) if 2.4 < y < 6.6 and abs(x) < 3.4 else None,
    "carved_mask": lambda x, y: ("o" if (abs(x) - 2.4) ** 2 + (y + .6) ** 2 < 1.8 or abs(y - 3.6) < .7 and abs(x) < 2 else "G" if abs(abs(x) - 2.4) < .7 and y > 1 or abs(x) < .7 and y < -3 else lit(x, y)) if (x / 5) ** 2 + (y / 6.8) ** 2 < 1 else None,
    "spark_belly": lambda x, y: "e" if abs(x) < 2 and -7 < y < -4.6 else ("G" if (int(x + 20) * 5 + int(y + 20) * 7) % 11 < 3 else "h" if x + y < -4 else "b") if ball(x, y - 1, 5.6) else None,
    "moss_visor": lambda x, y: ("o" if abs(y) < .8 and abs(x) > .8 else "G" if y < -3.4 + abs(x) * .3 or (int(x + 20) * 3 + int(y + 20) * 5) % 13 < 2 else lit(x, y)) if abs(x) < 5.4 - max(0, y) * .5 and -6 < y < 6 else None,
    "first_lantern": lambda x, y: "e" if abs(((x * x + (y + 5) ** 2) ** .5) - 1.8) < .7 and y < -4 or -4 < y < -2.6 and abs(x) < 4 or 4.6 < y < 6.4 and abs(x) < 4.4 else ("w" if abs(x) < 1 and 0 < y < 3 else "h" if abs(x) < 2.2 else "b") if -2.6 <= y <= 4.6 and abs(x) < 3.6 else None,
    "soft_wax_hand": lambda x, y: lit(x, y) if abs(x) < 3.6 and -.6 < y < 4.6 or y <= -.6 and any(abs(x - a) < .8 and y > b for a, b in ((-3, -3.6), (-1, -6), (1, -5.4), (3, -3))) or 3.6 <= x < 6.4 and abs(y - 5 + x) < 1.4 or
        y >= 4.6 and any(abs(x - a) < .8 and y < b for a, b in ((-2.6, 7), (0, 5.8), (2.2, 6.6))) else None,
    "false_flame": lambda x, y: flame(x + (y * .25 if y < 0 else 0), y, 4.8),
    "drowned_clapper": lambda x, y: lit(x * 1.6, y * 1.6 - 6) if ball(x, y - 3.4, 3.4) else "w" if (abs(x) - 0) ** 2 + (y + 5) ** 2 < 4.4 and (x * x + (y + 5) ** 2) > .9 else "d" if abs(x) < .9 and -3.4 < y < 2 else None,
    "reed_hex": lambda x, y: "G" if abs(y - 1) < 1 and abs(x) < 2.6 else ("e" if -6.4 < y < -2.4 and int(x * 1.2 + 30) % 3 == 0 else lit(x, y)) if abs(x) < 1.6 + abs(y - 1) * .5 and -6.6 < y < 6.4 and int((x / (1 + abs(y - 1) * .16)) + 30) % 2 == 0 else None,
    "eternal_wick": lambda x, y: flame(x * 1.4, y * 1.3 + 3) if y < -1.4 and flame(x * 1.4, y * 1.3 + 3) else "o" if abs(x) < .6 and y < 0 and y > -3 else "h" if abs(x + 1.6) < .8 and 0 <= y < 4 else lit(x, y - 3) if abs(x) < 2.8 and 0 <= y < 6.4 else None,
    "wish_locket": lambda x, y: "T" if y < -1 and abs(abs(x) - (6 - (y + 7) * .7)) < .8 else ("G" if ball(x, y - 2.6, 1.6) else "t" if not ball(x, y - 2.6, 3.4) else lit(x, y - 2)) if ball(x, y - 2.6, 4.4) else None,
    "guiding_lamp": lambda x, y: "T" if abs((x * x + (y + 3) ** 2) ** .5 - 3.6) < .7 and y < -3 else "t" if -3 <= y < -1.6 and abs(x) < 4.6 or 4.6 < y < 6.4 and abs(x) < 5 else ("w" if abs(x) + abs(y - 1.6) < 1.6 else "G" if abs(x) + abs(y - 1.6) < 3 else "h") if -1.6 <= y <= 4.6 and abs(x) < 3.8 else None,
    # Ribbon Rivers
    "bound_water": lambda x, y: ("w" if abs(y + 2 + 1.6 * math.sin(x * .9)) < .8 and x < 2 else "h" if ball(x + 1, y + 1, 3.6) else lit(x, y)) if ball(x, y, 6) else None,
    "water_ribbon": lambda x, y: ("w" if (x + y * 3) % 5 < 1 else lit(x, y)) if abs(y - 3.6 * math.sin(x * .75)) < 1.9 and abs(x) < 7 else None,
    "prayer_pebble": lambda x, y: ("G" if abs(((x * x + y * y) ** .5) - 2.4) < .8 or abs(x) < .6 and abs(y) < 1 else lit(x, y)) if (x / 6) ** 2 + (y / 4.8) ** 2 < 1 else None,
    "keystone": lambda x, y: ("G" if abs(x) < 1.2 and abs(y) < 2.4 or abs(y) < .8 and abs(x) < 2.4 else "d" if abs(y - 4) < .6 else lit(x, y)) if abs(x) < 4.4 - y * .32 and abs(y) < 6 else None,
    "still_drop": lambda x, y: ("w" if ball(x + 1.6, y - 1, 1.2) else "G" if abs(x) + abs(y - 2.6) < 1.8 else lit(x, y)) if flame(x, y * .92, 4.8) else None,
    "source_stone": lambda x, y: "w" if y < -3 and abs(x) < .8 or -5 < y < -3 and abs(abs(x) - 1.8) < .8 else "G" if -3 <= y < .6 and abs(x) < 2.6 else lit(x, y - 2) if (x / 6) ** 2 + ((y - 2) / 4) ** 2 < 1 else None,
    "spring_band": lambda x, y: ("w" if y < -5 and abs(x) < 1 else "G") if abs(x) + abs(y + 4.4) < 2.8 else ("t" if x + y < 0 else "T") if 3 < (x * x + (y - 1.4) ** 2) ** .5 < 5 else None,
    # Petalfall Vale
    "ever_petal": lambda x, y: ("w" if abs(x - y * .1) < .7 and y > -1 else lit(x, y)) if (x / 5) ** 2 + ((y - .4) / 6.4) ** 2 < 1 and not (y < -3.4 and abs(x) < -3.4 - y) else None,
    "dancing_petal": lambda x, y: ("G" if ball(x, y, 1.4) else "w" if ball(x, y, 2.4) else lit(x, y)) if (x * x + y * y) ** .5 < 4 + 2.4 * math.cos(5 * math.atan2(x, -y)) else None,
    "charged_pollen": lambda x, y: ("w" if ball(x + 1.4, y + 1.4, 1.2) else "h" if ball(x, y, 2.6) else "b") if ball(x, y, 4.2) else "G" if ball(x, y, 6.8) and (abs(abs(x) - abs(y)) < .8 or min(abs(x), abs(y)) < .6) else None,
    "sworn_thorn": lambda x, y: ("G" if y < -4 else "h" if x < -.6 else "b") if abs(x - (y + 7) ** 2 * .03 + 1.8) < (y + 7.4) * .24 and y < 5 else "e" if 5 <= y < 6.6 and abs(x - 2) < 3.8 else None,
    "blossom_tea": lambda x, y: ("G" if y < -1 else "d" if y > 4 else "t" if abs(y - 1.4) < .6 else lit(x, y)) if -2.6 < y < 5.8 and abs(x + .8) < 5 - max(0, y - 2) * .7 else "b" if 1.4 < ((x - 4.4) ** 2 + (y - .8) ** 2) ** .5 < 2.8 and x > 3 else "w" if y <= -3.4 and y > -7 and abs(x + 1 - math.sin(y * 1.3)) < .7 else None,
    "shrine_branch": lambda x, y: "G" if any(ball(x - a, y - b, r) for a, b, r in ((3.6, -4.2, 2.6), (-2.6, -3.4, 2.2), (4.4, 1, 1.8))) else "w" if ball(x + 3, y - 2.2, 1.5) else "e" if abs(x + y * .8 - .4) < 1 and y > -4.4 or abs(y + 1.2 - x * .6) < .7 and -3 < x < 1.6 or abs(y - 1.6 + x * .2) < .7 and 0 < x < 4 else None,
    "spring_prayer": lambda x, y: "T" if y < -5 and abs(x) < .8 else "t" if -5 <= y < -3.4 and abs(x) < 3.4 or 5 <= y < 6.4 and abs(x) < 3.4 else ("G" if (x * x + (y - .8) ** 2) ** .5 < 1.6 + .9 * math.cos(5 * math.atan2(x, -(y - .8))) else "h" if x < -1 else "b") if -3.4 <= y < 5 and abs(x) < 2.8 else None,
    # Amber Steppe
    "steppe_amber": lambda x, y: ("e" if abs(x - .4) < .7 and abs(y) < 2.4 or abs(abs(y) - 1) < .5 and abs(x - .4) < 2.4 else "w" if ball(x + 2.6, y + 3, 1.2) else lit(x, y)) if abs(x) + abs(y) * .72 < 6.2 and abs(x) < 4.8 and abs(y) < 6.4 else None,
    "sunwheel_spoke": lambda x, y: "w" if ball(x, y, 1) else "G" if ball(x, y, 2.2) else lit(x, y) if abs((x * x + y * y) ** .5 - 4.4) < .9 or (x * x + y * y) ** .5 < 7 and abs(math.sin(4 * math.atan2(y, x))) < .34 else None,
    "amber_limb": lambda x, y: ("G" if y > 1.6 else "h" if x + y < 0 else "b") if abs(x + 2.6 - (y - 3) ** 2 * .1) < 1.3 and -6.4 < y < 6.6 else "h" if abs(y + 5.4 - (x - 3) * .3) < .8 and 0 < x < 7 else None,
    "djinn_horn": lambda x, y: ("G" if abs((x * x + (y - 4) ** 2) ** .5 % 3 - 1.4) < .5 and y > -3 else lit(x, y)) if abs(((x - 5) ** 2 + (y + 5) ** 2) ** .5 - 8.6) < 2.9 * max(0, min(1, (y + 7.4) / 8)) and x < 5.6 and y < 6.6 else None,
    "grass_scale": lambda x, y: ("G" if abs(x) < .7 and y > -3 or y < -2 and int(x + 20) % 2 == 0 else lit(x, y)) if abs(x) < 5 * (1 - (max(0, y) / 7) ** 1.8) and y > (-3 if abs(x) > 3.4 else -5.4 if int(x + 20) % 2 else -7) and y < 7 else None,
    "khan_banner": lambda x, y: "e" if abs(x + 4.6) < .8 and abs(y) < 7.4 else "t" if ball(x + 4.6, y + 7, 1.4) else ("G" if abs(x - .6) + abs(y + 1.6) < 2 else "h" if y < -4 else "b") if -4 < x < 6 and -5.6 < y < 2.4 + (int(x + 20) * 5 % 3) * 1.4 else None,
    "khans_tooth": lambda x, y: ("w" if x < -.8 and y > -1 else "b") if abs(x + (y - 1) ** 2 * .06 - 1) < (6.8 - y) * .34 and -1.6 < y < 6.8 else "G" if ball(x, y + 2.6, 1.3) else "t" if -3.4 < y <= -1.6 and abs(x) < 3 else "T" if 2 < (x * x + (y + 5.4) ** 2) ** .5 < 3.2 and y < -3 else None,
    # Shellsong Coast
    "song_shell": lambda x, y: ("d" if abs(math.sin(math.atan2(x, 6 - y) * 9)) < .3 else lit(x, y)) if x * x + (y - 6) ** 2 < 150 and abs(x) < (7.4 - y) * .62 and y < 6 else "h" if 5 <= y < 7 and abs(x) < 2.4 else None,
    "choir_pearl": lambda x, y: ("w" if ball(x + 1.6, y + 2.2, 1.4) else "G" if y > 1 and ball(x, y - 1, 1.8) else lit(x, y)) if ball(x, y, 5) else "G" if ball(x, y, 7) and not ball(x, y, 6) and x > 3 else None,
    "foam_mane": lambda x, y: ("w" if y < -2 + abs((x + 20) % 3 - 1.5) else "h" if y < 1 else "b") if abs(y - 3 * math.sin(x * .5) - 1) < 3.2 and abs(x) < 6.6 else None,
    "castle_heart": lambda x, y: ("G" if (abs(x) - 1.3) ** 2 + (y - .6) ** 2 < 2 or y > .6 and abs(x) < 3.4 - y * .9 + .4 else lit(x, y)) if abs(x) < 5.4 and -3 < y < 6 else "h" if -6 < y <= -3 and int(x + 21) % 4 < 2 and abs(x) < 6 else None,
    "ghost_sail": lambda x, y: "e" if abs(x + 4) < .8 and abs(y) < 7.4 or abs(y - 5) < .6 and -4 < x < 5 else ("d" if (x * 2 + y) % 7 < 1 else lit(x, y)) if x > -3.4 and x < (y + 7) * .8 - 3 and y < 4.4 and not ball(x - 1, y - 1, 1.2) else None,
    "empress_pearl": lambda x, y: ("w" if ball(x + 1.4, y + 2.4, 1.3) else lit(x, y + 1)) if ball(x, y + 1, 4) else "G" if y > 1.4 and x * x + (y - 1) ** 2 < 42 and y < 6.4 - abs(math.sin(x * 1.2)) else None,
    "pearl_diadem": lambda x, y: ("w" if ball(x + .8, y + 3.4, .9) else "G") if ball(x, y + 2.6, 2.2) else "t" if abs(y - 2.4 - x * x * .05) < 1.1 and abs(x) < 6.8 else "T" if -2 < y < 2.4 and abs(abs(x) - 4) < .8 else "G" if ball(abs(x) - 4, y + 2.6, 1.1) else None,
    # Chime Hollows
    "chime_stone": lambda x, y: ("e" if ball(x + 1.6, y + 1.4, 1.6) or ball(x - 2.2, y - 1.6, 1.4) or ball(x + 1, y - 4, 1) or ball(x - 2, y + 4, 1) else lit(x, y)) if abs(x) + abs(y) * .6 < 6.6 and abs(x) < 5.4 and abs(y) < 6.6 else None,
    "gong_plate": lambda x, y: ("G" if ball(x, y - .8, 1.8) else "h" if ball(x, y - .8, 3.2) else "d" if not ball(x, y - .8, 5) else "b") if ball(x, y - .8, 6) else "e" if y < -5 and abs(x) < 3 and abs(y + 5.8 + abs(x) * .3) < .7 else None,
    "hollow_reed": lambda x, y: ("e" if abs((x - y) % 4.6 - 2.3) < .8 and abs(x + y) < 1 else "h" if x + y < 0 else "b") if abs(x + y) < 2.6 and abs(x - y) < 12 else None,
    "twin_half": lambda x, y: "G" if abs(x - 1) < .7 and abs(y) < 6 else ("o" if abs(x + 2) < .8 and abs(y + 1.4) < 1.2 or abs(y - 2.6) < .5 and -3 < x < .4 else lit(x, y)) if x < .4 and (x / 5.6) ** 2 + (y / 6.4) ** 2 < 1 else None,
    "drumskin": lambda x, y: ("G" if ball(x, y, 1.6) else "h" if ball(x, y, 4) else "b") if ball(x, y, 5) else "t" if ball(x, y, 6.6) and (int(math.atan2(y, x) * 3 + 20) % 2) else "T" if ball(x, y, 6.2) else None,
    "conductors_fork": lambda x, y: "G" if ball(x, y + 6.4, 1) or ball(x, y + 3, .8) else ("h" if x < 0 else "b") if -6.6 < y < 0 and 1.6 < abs(x) < 3.2 or 0 <= y < 1.8 and abs(x) < 3.2 - y * .5 or 1.8 <= y < 5 and abs(x) < .9 or ball(x, y - 5.8, 1.4) else None,
    "echo_bell": lambda x, y: "T" if ball(x, y + 6, 1.6) and not ball(x, y + 6, .7) else "G" if ball(x, y - 5, 1.2) else ("t" if 2.4 < y < 3.8 else lit(x, y)) if -4.6 < y < 3.8 and abs(x) < 2 + max(0, y + 3) ** 1.5 * .2 + .6 else None,
    # Moonsnow Fields
    "moon_frost": lambda x, y: ("G" if min(abs(x), abs(y), abs(abs(x) - abs(y))) < .5 and ball(x, y, 4) else lit(x, y)) if ball(x, y, 5.8) and not ball(x - 3.4, y + 3, 2.6) else "w" if ball(x - 3.6, y + 3.2, 1.2) else None,
    "crater_fur": lambda x, y: ("d" if ball(x + 2, y + 1.4, 1.5) or ball(x - 2, y - .4, 1.8) or ball(x + 1.4, y - 3.4, 1.1) else lit(x, y)) if abs(x) < 5.4 + math.sin(y * 2.4) * .7 and abs(y) < 5.6 + math.sin(x * 2.4) * .8 else None,
    "phase_wing": lambda x, y: ("G" if ball(x - .6, y + 1, 2.6) and not ball(x + .8, y + 2, 2.2) else "h" if ball(x + 3, y - 3, 1) else "b") if (x + 5) ** 2 * .5 + (y - 5) ** 2 * .5 < 82 and x > -6 + max(0, -y) * .5 and y < 6 - max(0, x) * .7 and y > -6.6 else None,
    "silent_snow": lambda x, y: ("e" if abs(y - 1) < .5 and abs(x) < 3.4 or abs(y - 1) < 1.6 and abs(x) % 2.2 < .7 and abs(x) < 3 else lit(x, y)) if ball(x, y, 6) else None,
    "tide_fang": lambda x, y: ("w" if x < -.4 + (y + 7) * .1 else "h" if y > -2 else "b") if abs(x - (y + 1) ** 2 * .05 + 1) < (7 - y) * .3 and -3 < y < 7 else "G" if -5.6 < y <= -3 and abs(x + .4) < 4 + math.sin(x * 2) * .5 else None,
    "moon_throne": lambda x, y: "G" if ball(x, y + 2.4, 1.6) and abs(x) + abs(y + 2.4) < 1.8 else lit(x, y) if ball(x, y, 6.6) and not ball(x, y + 3, 5.2) else None,
    "moon_locket": lambda x, y: "T" if y < -2 and abs(abs(x) - (6 - (y + 7) * .8)) < .8 else ("G" if ball(x + .6, y - 2.4, 2.8) and not ball(x - .8, y - 1.6, 2.4) else "b") if ball(x, y - 2.4, 3.8) else "t" if ball(x, y - 2.4, 4.8) else None,
    # Paper Isles
    "spell_paper": lambda x, y: ("d" if x > 2.4 and y < -3 else "G" if ball(x, y - .6, 2.2) and not ball(x, y - .6, 1.2) else "e" if int(y + 20) % 2 == 0 and 1.4 < abs(x) < 3.6 else "b") if abs(x) < 4.8 and abs(y) < 6.4 and not (x - y > 9.4) else None,
    "folded_fin": lambda x, y: ("w" if abs(x - y * .3) < .5 else "h" if x < y * .3 else "b" if x < 3 else "d") if y > -6 and x > -6 + (6 - y) * .4 and x < 6.6 - (6 - y) * .5 and y < 5.6 - abs(x) * .3 else None,
    "curse_ink": lambda x, y: ("G" if abs(y - 2) < 1.6 and abs(x) < 1.8 and abs(x) + abs(y - 2) < 2.4 else "h" if ball(x + 2, y, 1.2) else "b") if ball(x, y - 1.8, 4.8) else "e" if -6 < y < -2 and abs(x) < 2 or -6.6 < y < -5 and abs(x) < 3 else None,
    "paper_pistol": lambda x, y: ("G" if x < -5.4 else "d" if abs(y + 1) < .5 else "b") if -7 < x < 5 and -4 < y < -.4 else "d" if 1 < x < 5 and y >= -.4 and y < 6 and abs(x - 2.6 - y * .2) < 1.5 else "d" if ball(x, y - .6, 2.2) and not ball(x, y - .6, 1.2) else None,
    "bound_cover": lambda x, y: ("G" if abs(x) > 3.6 and abs(y) > 4.4 or abs(x - .6) + abs(y) < 2.2 else "e" if x < -3.4 else lit(x, y)) if abs(x) < 5.4 and abs(y) < 6.6 else None,
    "thousandth_crane": lambda x, y: ("w" if x + y < 0 else "b") if abs(y - 2) < 2.4 - abs(x) * .4 or y < 2 and y > -6 and abs(x + 1 - (2 - y) * .1) < (y + 6.4) * .32 else "h" if x > 2 and abs(y - 2 + (x - 2) * 1.2) < 1 and x < 6 else "G" if 5 < x < 7.4 and abs(y + 2.4 - (x - 5) * .6) < .9 else "d" if x < -2 and abs(y - 2 - (x + 2) * .8) < .9 and x > -7 else None,
    "folded_compass": lambda x, y: ("G" if y < 0 and abs(x) < (y + 5) * .36 else "h" if y >= 0 and abs(x) < (5 - y) * .36 else "w" if ball(x, y, 4.6) else "t") if ball(x, y, 6) else "T" if y < -5 and abs(x) < 1.4 else None,
    # Witchroot Mire
    "witch_sap": lambda x, y: ("w" if ball(x + 1.4, y + .6, 1.1) else lit(x, y - 1)) if flame(x, y * .94 - .4, 4.4) else None,
    "boiling_lip": lambda x, y: "G" if y < -1 and any(ball(x - a, y - b, r) for a, b, r in ((-2.6, -3, 1.6), (1.4, -4.4, 1.9), (3.6, -2, 1.1))) else ("G" if abs(y - .4) < .9 and abs(x) < 4.6 else "h" if y < 1 else "b") if (x / 6.8) ** 2 + ((y - 1.4) / 3.6) ** 2 < 1 else None,
    "palm_eye": lambda x, y: ("o" if abs(x) < .8 and abs(y) < 2 else "G" if ball(x, y, 2.6) else "w" if (x / 5) ** 2 + (y / 2.9) ** 2 < 1 else lit(x, y)) if (x / 6.8) ** 2 + (y / 5) ** 2 < 1 else None,
    "pinned_straw": lambda x, y: "G" if ball(x - 4.4, y + 4.8, 1.6) else "w" if abs(x + y + .4) < .6 and abs(x) < 4.4 else ("e" if abs(y - .6) < 1 else "d" if int(x + 20) % 2 else "b") if abs(x) < 2.4 + abs(y - .6) * .5 and abs(y) < 6.4 else None,
    "leech_braid": lambda x, y: ("w" if y > 5 else "d" if abs((y + 20) % 3.4 - 1.7) > 1.2 else lit(x, 0)) if abs(x - 1.6 * math.sin(y * .9)) < 1.6 and abs(y) < 7 or abs(x + 1.6 * math.sin(y * .9)) < 1.4 and abs(y) < 7 else None,
    "triple_knot": lambda x, y: ("d" if min(abs(((x - a) ** 2 + (y - b) ** 2) ** .5 - 3) for a, b in ((0, -2.6), (-2.6, 2), (2.6, 2))) > .7 else "h" if x + y < 0 else "b") if any(abs(((x - a) ** 2 + (y - b) ** 2) ** .5 - 3) < 1.2 for a, b in ((0, -2.6), (-2.6, 2), (2.6, 2))) else "G" if ball(x, y - .4, 1.4) else None,
    "hex_charm": lambda x, y: "T" if y < -4 and abs(abs(x) - (y + 8) * .5) < .7 else ("G" if abs(x) + abs(y - .4) < 2 else "h" if abs(x) + abs(y - .4) < 3.2 else "b") if ball(x, y - .4, 3.6) else "t" if ball(x, y - .4, 4.8) else "T" if y > 4 and y < 7.4 and abs(abs(x) - 1.6) < .7 else None,
    # Antler Forest
    "antlerwood": lambda x, y: ("d" if int(x - y + 40) % 4 == 0 else "h" if x + y < 0 else "b") if abs(x + y) < 2.6 and abs(x - y) < 12 else "h" if abs(x - y - 3) < 1.4 and -6 < x + y < 0 or abs(x - y + 4) < 1.4 and 0 < x + y < 6 else None,
    "hooked_tine": lambda x, y: ("h" if x < 0 else "b") if abs((x * x + (y + 1) ** 2) ** .5 - 4.4) < 1.1 and not (x > 0 and y > -1) else ("h" if y < 2 else "d") if abs(x + 4.2) < 1.2 and -1 <= y < 7 else "h" if abs(x + 2) < 1.6 and abs(y - 3 + (x + 2) * .4) < .8 else None,
    "blood_velvet": lambda x, y: ("d" if int(x + 20) % 3 == 0 else "h" if y < -2 else "b") if abs(x) < 5.6 and -6 < y < 3 + 2.6 * abs(math.sin(x * 1.1)) else "G" if any(ball(x - a, y - b, 1) for a, b in ((-3, 6.6), (3, 6))) else None,
    "lit_rune": lambda x, y: ("G" if abs(x) < .8 and abs(y) < 4 or 0 < x < 3 and (abs(y + 3 - x * .8) < .8 or abs(y - x * .8) < .8) else lit(x, y)) if abs(x) < 4.6 and abs(y) < 6.4 and abs(x) + abs(y) < 9 else None,
    "pine_beard": lambda x, y: "e" if abs(x) < .8 and (y < -5 or y > 5.4) and abs(y) < 7.4 else ("w" if (y + 5) % 3.6 < .9 else lit(x, y)) if -5.4 < y < 5.6 and abs(x) < 1 + (y + 5.4) % 3.6 * .9 + (y + 5) * .22 else None,
    "kingly_tine": lambda x, y: "G" if ball(x, y - 4.6, 1.6) else ("h" if x < 0 else "b") if any(abs(abs(x) - a) < .9 and b < y < 4 for a, b in ((0, -7), (2.8, -5), (5.4, -2.6))) or 1.6 < y < 4 and abs(x) < 6 - (y - 1.6) * .8 or 4 <= y < 7 and abs(x) < 1.4 else None,
    "hunt_horn": lambda x, y: ("G" if x + y > 5.6 or abs(x - y + 1) < .7 else "t" if x + y < 1 else "h") if abs(((x - 4) ** 2 + (y + 5) ** 2) ** .5 - 8.4) < .8 + (x + 6) * .22 and x < 6 and y > -5.4 else "T" if abs(((x + 1) ** 2 + (y + 2.6) ** 2) ** .5 - 3.6) < .5 and x + y < -1 else None,
    # Dream Meadow
    "dream_wool": lambda x, y: ("w" if ball(x + 2, y + 1, 1.6) or ball(x - 2.4, y - .4, 1.2) else lit(x, y)) if any(ball(x - a, y - b, r) for a, b, r in ((-3, 1.6, 3.2), (3, 1.8, 3), (0, -1.6, 3.8), (0, 2.4, 3))) else None,
    "lullaby_fleece": lambda x, y: ("G" if abs(y - .5) < .6 and abs(x) < 2.6 or abs(abs(x) - 2.4) < .6 and abs(y + .2) < .7 else "w" if int(x + y * 2 + 40) % 5 == 0 else lit(x, y)) if abs(x) < 5.6 + .8 * math.sin(y * 2.2) and abs(y) < 5.6 + .8 * math.sin(x * 2.2) else None,
    "lit_stitching": lambda x, y: ("G" if abs(x) < .8 or abs(y % 3 - 1.5) < .6 and abs(x) < 2.8 else "h" if x < 0 else "b") if abs(x) < 5 - .6 * math.sin(y) and abs(y) < 6.4 else None,
    "dream_down": lambda x, y: ("G" if abs(x - y * .12) < .5 else "w" if x < 0 else lit(x, y)) if abs(x - y * .12) < (2.8 * (1 - ((y + 1.6) / 5.4) ** 2) ** .5 if -7 < y < 3.8 else 0) else "G" if 3 < y < 7 and abs(x - y * .12) < .6 else None,
    "puppet_string": lambda x, y: "t" if abs(x + y * .2 - 1) < 1 and y < -2 or abs(y + 4.6 + x * .2) < 1 and abs(x) < 5.6 else "G" if abs(y) < 6.6 and y > -4 and abs(abs(x) - 4.6) < .6 else "b" if ball(abs(x) - 4.6, y - 5.4, 1.5) else None,
    "music_box": lambda x, y: ("G" if ball(x, y - 2.6, 1.4) else "d" if y > 5 else lit(x, y - 3)) if abs(x) < 5.6 and 0 <= y < 6.4 else "t" if -1.6 < y < 0 and abs(x) < 6.4 else "w" if ball(x + 1, y + 3, 1.4) or abs(x - .4) < .6 and -7 < y < -2 or 0 < x < 3 and abs(y + 6.4 - x * .4) < .7 else "t" if 5.6 < x < 7.4 and abs(y - 2.5) < .8 else None,
    "dreamcatcher": lambda x, y: "t" if ball(x, y + 1.6, 5.4) and not ball(x, y + 1.6, 4.3) else "G" if ball(x, y + 1.6, 1.2) else "w" if ball(x, y + 1.6, 4.4) and (abs(abs(x) - abs(y + 1.6)) < .6 or abs(x) < .4) else "h" if y > 3 and y < 7.4 and any(abs(x - a) < .9 - (y - 5) * .1 and y < b for a, b in ((-3, 6), (0, 7.6), (3, 6))) else None,
    # Gravewood
    "grave_bark": lambda x, y: ("d" if abs(x) < .7 and -4 < y < 3 or abs(y + 2) < .7 and abs(x) < 2.4 else "e" if int(x + 20) % 4 == 0 and y > 2 else lit(x, y)) if abs(x) < 4.8 and -3 < y < 6.6 or ball(x, y + 2, 4.8) and y <= -2 else None,
    "cold_doorknob": lambda x, y: ("w" if ball(x + 1.8, y + 2.6, 1.2) else "h" if ball(x + .6, y + 1.4, 2.8) else lit(x, y)) if ball(x, y + .8, 4.6) else "d" if 3 < y < 5 and abs(x) < 2 else "b" if 4.6 < y < 6.8 and abs(x) < 4 else None,
    "obituary_quill": lambda x, y: "G" if x + y > -1 and abs(x - y - .4 + 0) < 1 and x < -3 else ("w" if abs(x + y) < .7 else "h" if x + y < 0 else "b") if abs(x + y) < 2.9 * max(0, 1 - ((x - y - 3.4) / 8.4) ** 2) ** .5 and not int(x - y + 40) % 6 == 0 else "w" if abs(x + y) < .7 and -12 < x - y < 0 else None,
    "mourning_veil": lambda x, y: ("G" if abs(y + 4.6) < .8 else "h" if (int(x + 20) + int(y + 20)) % 3 == 0 else "b" if x < 2 else "d") if abs(x) < 3.4 + (y + 6) * .26 and -6 < y < 5 + 1.6 * abs(math.sin(x * .9)) else None,
    "lichen_mail": lambda x, y: ("G" if any(ball(x - a, y - b, r) for a, b, r in ((-3, -2, 1.9), (2.4, 1.6, 2.2), (-1.4, 4.6, 1.3))) else "d" if (int(x + 20) + int(y + 20) * 2) % 4 < 1 else "h" if x + y < -2 else "b") if abs(x) < 5 and abs(y + .4) < 5.8 and not (y < -3 and abs(x) < 2) or abs(y + 3.6) < 2 and 2 < abs(x) < 6.8 else None,
    "sextons_light": lambda x, y: ("w" if ball(x, y - 1, 1.6) else "G" if abs(x) < 3 and abs(y - 1) < 3.4 else "d" if x > 0 else "b") if abs(x) < 4.4 and abs(y - 1) < 4.6 or abs(y + 4) < 1 and abs(x) < 3 or abs(y - 6) < .8 and abs(x) < 5.4 else "b" if ball(x, y + 5.4, 2.2) and not ball(x, y + 5.4, 1.2) else None,
    "raven_eye": lambda x, y: ("w" if ball(x + 1, y + .8, .9) else "o" if abs(x) < 1 and abs(y) < 2.2 else "G") if ball(x, y, 3) else ("h" if y < 0 else "b") if (x / 6.8) ** 2 + (y / 4.4) ** 2 < 1 else "T" if y < -4 and abs(abs(x) - (y + 8) * .7) < .7 else "t" if ball(x, y - 5.6, 1.2) else None,
    # Idol Jungle
    "idol_jade": lambda x, y: ("w" if abs(x + y + 3.4) < .7 and abs(x - y) < 4 else "d" if abs(x) + abs(y) > 5.6 and x + y > 0 else "h" if x + y < 0 else "b") if abs(x) + abs(y) < 7.6 and abs(x) < 5 and abs(y) < 6 else None,
    "spitting_head": lambda x, y: ("G" if y < -4 else "o" if abs(abs(x) - 2.4) < 1 and abs(y + 1.6) < 1 or abs(x) < 2 and abs(y - 3.4) < 1.4 and not abs(x) < .8 else "G" if abs(x) < .8 and y > 2.4 else "h" if abs(x) < 1 and abs(y) < 1.6 else lit(x, y)) if abs(x) < 5.2 and abs(y) < 6 or abs(x) < 6.8 and abs(y + 1) < 2 else None,
    "jade_beak": lambda x, y: ("w" if abs(y + 2.6 + (x + 3) * -.2) < .7 and x > -4 else "G" if ball(x - 2.6, y + 2.4, 1) else "h" if y < -1 else lit(x, y)) if (x / 6.4) ** 2 + ((y + 1.6) / 3.8) ** 2 < 1 and not (x < -2 and y > 1) or x < -2.6 and x > -6.4 and 0 <= y < 5 + x * .2 + 2 and abs(x + 5 - y * .16) < 2.4 - y * .3 else None,
    "gilded_mask": lambda x, y: ("o" if abs(abs(x) - 2.2) < 1.2 and abs(y + 1) < .8 or abs(y - 3.4) < .6 and abs(x) < 1.8 else "G" if abs(x) < .9 and abs(y + 4) < 1 else "h" if abs(x) < .8 and -1 < y < 2 else lit(x, y)) if (x / 5) ** 2 + (y / 6) ** 2 < 1 else "b" if abs(y + 1) < 1.8 and 4 < abs(x) < 6.6 else None,
    "war_paint": lambda x, y: ("G" if y < -1.6 and (x / 4.8) ** 2 + ((y + 2.6) / 1.6) ** 2 < 1 else "h" if y < 0 else "w" if abs(y - 2.4 - math.sin(x * 1.3)) < .7 else lit(x, y)) if (x / 6) ** 2 + ((y - 1) / (4.4 if y < 1 else 4.8)) ** 2 < 1 else "t" if x > 0 and y < -2 and abs(x - 3 + (y + 4) * .8) < .9 and y > -7.4 else None,
    "idol_heart": lambda x, y: ("w" if ball(x, y, 1.4) else "G" if ball(x, y, 2.8) or abs(x - y) < .6 or abs(x + y) < .6 else "h" if x + y < -2 else "d" if x + y > 4 else "b") if abs(x) < 6 and abs(y) < 6 and abs(x) + abs(y) < 9.4 else None,
    "idol_bead": lambda x, y: ("G" if abs(abs(x) - 1.7) < .7 and abs(y - 1) < .7 or abs(y - 3.6) < .6 and abs(x) < 1.6 else "h" if x + y < 0 else "b") if ball(x, y - 1.8, 4.4) else "t" if abs(((x / 1.2) ** 2 + (y + 2) ** 2) ** .5 - 4.6) < .8 and y < 0 else None,
    # Bubble Marsh
    "bubble_skin": lambda x, y: ("w" if ball(x + 2.2, y + 2.4, 1.3) or ball(x - 2.4, y - 2.8, .9) else "h" if not ball(x, y, 4.8) else "G" if x - y > 3 else "b") if ball(x, y, 6.2) else None,
    "song_bubble": lambda x, y: ("w" if ball(x + 3, y + 3, 1.1) else "h" if not ball(x, y, 5) else "G" if ball(x + 1.4, y - 2.4, 1.5) or abs(x - .4) < .6 and -3.6 < y < 2.4 or 0 < x < 3 and abs(y + 3.2 - x * .5) < .8 else "b") if ball(x, y, 6.4) else None,
    "swamp_gas": lambda x, y: "e" if abs(x) < 1.6 and -7 < y < -4.4 else "w" if abs(x) < 2.4 and -4.6 < y < -3 or ball(x + 2, y - .6, 1) else ("G" if ball(x - 1.4, y - 3, 1.2) or ball(x + 1, y - 4.4, .9) or ball(x + .4, y - .6, .9) else lit(x, y - 2)) if ball(x, y - 1.8, 4.8) else None,
    "tower_shell": lambda x, y: "G" if x > 0 and x < 4 and -7 < y < -4.6 + x * -.2 else "t" if abs(x) < .5 and y < -3 and y > -7.4 else ("o" if abs(x) < 1.4 and y > 3.4 else "d" if abs((y + 20) % 3 - 1.5) < .5 else "h" if x < -1 else "b") if -4 <= y < 6.6 and abs(x) < 2.4 + (y + 4) * .36 and not (y < -3 and int(x + 20) % 2) else None,
    "soap_skin": lambda x, y: ("G" if abs((x + y + 20) % 5 - 2) < .8 else "w" if abs((x + y + 20) % 5 - 3.4) < .6 else lit(x, y)) if abs(x) < 5.4 - .8 * math.sin(y * 1.2) and abs(y) < 6 - .7 * math.sin(x * 1.4) else None,
    "tiny_world": lambda x, y: ("w" if ball(x + 3, y + 3.4, 1.1) else "h" if not ball(x, y, 5.4) else "G" if ball(x + 1, y + .6, 1.7) else (("t" if y > 2.4 else "d") if y > 1 and (x / 4) ** 2 + ((y - 1) / 2.6) ** 2 < 1 else "b")) if ball(x, y, 6.6) else None,
    "bubble_ring": lambda x, y: ("w" if ball(x + 1.2, y + 4.6, .9) else "h" if ball(x + .4, y + 3.6, 2) else "G") if ball(x, y + 3, 3.6) else ("t" if x < 0 else "T") if ball(x, y - 2.6, 4.6) and not ball(x, y - 2.6, 2.9) else None,
    # Mirror Lakes
    "mirror_shard": lambda x, y: ("w" if abs(x - y * .2 + 1.2) < .7 else "h" if x < y * .2 else "b") if abs(x) < 4.6 and y > -6.6 + abs(x + 1) * 1.1 and y < 6.4 - abs(x - 1.4) * .9 else None,
    "stolen_face": lambda x, y: ("T" if (x / 5) ** 2 + (y / 6.6) ** 2 > .74 else "o" if abs(y + 1) < .9 and 1 < abs(x) < 2.8 else "G" if abs(y - 2.6) < .7 and abs(x) < 1.8 else "w" if abs(x - y - 1) < .6 else "t" if y < -3.4 else lit(x, y)) if (x / 5) ** 2 + (y / 6.6) ** 2 < 1 else None,
    "prism_antler": lambda x, y: "G" if any(ball(x - a, y - b, 1.2) for a, b in ((-4.6, -5), (0, -6), (5, -4))) else ("w" if x < 0 else "h") if abs(x) < 1 and -5 < y < 7 or abs(x + 2.6 + y * .4) < 1 and -4.6 < y < 0 and x < 0 or abs(x - 2.6 - y * -.5) < 1 and -3.6 < y < 1 and x > 0 or abs(y - 1) < 1 and abs(x) < 2.6 else None,
    "still_shadow": lambda x, y: ("w" if abs(y - .4) < .5 else "G" if y < 0 and abs(abs(x) - 1.4) < .8 and abs(y + 2.6) < .7 else "h" if y < 0 else "d") if (x / 4.4) ** 2 + ((abs(y - .4) - 3) / 3.4) ** 2 < 1 or abs(y - .4) < .5 and abs(x) < 7 else None,
    "quicksilver": lambda x, y: ("w" if ball(x + 1.6, y - .6, 1.2) else lit(x, y)) if ball(x + .4, y - 1.8, 4.4) or ball(x - 4.6, y + 3.6, 1.8) or ball(x + 3.8, y + 4.6, 1.2) else None,
    "vain_crown": lambda x, y: "G" if ball(x, y + 5, 1.2) or ball(abs(x) - 5, y + 3, 1) else ("h" if y < 1.4 else "b") if y < 1.6 and y > -4.4 and (abs(x) < 1.2 - (y - 1) * -.3 or abs(abs(x) - 5) < 1.2 and y > -2.6) or .4 < y < 2.6 and abs(x) < 6 else "d" if 2.6 <= y < 5.6 and abs(x) < 5.6 - (y - 2.6) * .6 else None,
    "hand_mirror": lambda x, y: ("w" if abs(x + y + 3) < .7 else "h" if x < 0 else "b") if ball(x, y + 2, 3.6) else "G" if ball(x, y + 2, 5) and (abs(x) < .8 or abs(y + 2) < .8) else "t" if ball(x, y + 2, 5) else "T" if abs(x) < 1.2 and 2.6 < y < 7.4 else None,
    # Aurora Shelf
    "frozen_aurora": lambda x, y: ("G" if abs((x + y * .3 + 20) % 3.4) < 1 else "w" if y < -4 + abs(x) * .3 else "h" if x < 0 else "b") if abs(x) < 5.4 and abs(y - math.sin(x * 1.1)) < 5.4 else None,
    "aurora_drape": lambda x, y: ("w" if y < -4.6 else "G" if int(x * .8 + 20) % 3 == 0 else "h" if int(x * .8 + 20) % 3 == 1 else "b") if abs(x) < 5.4 - max(0, 2 - y) * .12 and -6.4 < y < 4 + 2 * math.sin(x * 1.4) else None,
    "valkyr_plume": lambda x, y: ("t" if abs(x - y * .3) < .6 else "w" if x < y * .3 else "h" if y < 2 else "b") if abs(x - y * .3) < 3.2 * (1 - ((y + 1) / 6.8) ** 2) and y < 5.6 or abs(x - y * .3) < .7 and 0 < y < 7.4 else None,
    "star_blubber": lambda x, y: ("G" if min(abs(x - a) + abs(y - b) for a, b in ((-2.6, -1), (.6, -2.6), (2.8, 1), (-.6, 2))) < 1.1 else lit(x, y)) if (x / 6.2) ** 2 + ((y - .4 * math.sin(x)) / 4.6) ** 2 < 1 else None,
    "trapped_rune": lambda x, y: ("G" if abs(x) < .8 and abs(y) < 3.4 or abs(y + 1 - abs(x)) < .8 and abs(x) < 2.6 else "t" if abs(x) < 3.4 and abs(y) < 4.4 else "w" if x + y < -6 else "h" if x < 0 else "b") if abs(x) < 5.4 and abs(y) < 6.2 and abs(x) + abs(y) < 10 else None,
    "boreal_tail": lambda x, y: ("w" if x + y < -7 else "G" if int(x - y + 40) % 5 < 2 else "h" if int(x - y + 40) % 5 < 4 else "b") if abs(x - y * .2 - 1.4 * math.sin(y * .5)) < 3.4 * math.sin(max(0, min(math.pi, (y + 7.6) / 15 * math.pi))) + .3 and abs(y) < 7.2 else None,
    "northern_tiara": lambda x, y: "G" if ball(x, y + 3, 1.6) or ball(abs(x) - 4, y + 1.4, 1) else ("w" if y < 0 else "h") if y < 3 and y > -6 + abs(x) * .9 and (abs(x) < 1.4 or abs(abs(x) - 4) < 1.2 or y > 1) and abs(x) < 6.6 else "t" if 3 <= y < 4.6 and abs(x) < 6.2 else None,
    # Saffron Mesas
    "saffron_stone": lambda x, y: ("h" if (y + 6) % 4 < 1.2 else "G" if 2 < (y + 6) % 4 < 3 else "b") if abs(x) < 5.8 - abs((y + 20) % 4 - 2) * .5 and -5.6 < y < 6 else None,
    "whirling_dye": lambda x, y: ("G" if math.sin(math.atan2(y, x) * 2 + math.hypot(x, y) * 1.1) > .45 else "h" if math.sin(math.atan2(y, x) * 2 + math.hypot(x, y) * 1.1) > -.35 else "b") if ball(x, y, 6.2) else None,
    "royal_pinion": lambda x, y: ("G" if y > 3.4 else "t" if abs(x + y * .35) < .6 else "h" if x < -y * .35 else "b") if abs(x + y * .35) < 3 * (1 - ((y + .6) / 7) ** 2) + .2 and abs(y) < 6.8 or y > 5 and y < 7.4 and abs(x + 2.4) < .6 else None,
    "top_skull": lambda x, y: ("o" if 1 < abs(x) < 3.4 and abs(y + .2) < 1.4 else "o" if abs(x) < .7 and 1.8 < y < 3 else lit(x, y)) if ball(x, y + .8, 5) and y < 3 or abs(x) < 3 and 3 <= y < 5.6 and int(x + 21) % 2 else "G" if ball(x, y + 6.6, 1.2) else None,
    "spice_gland": lambda x, y: "T" if y < -4 and abs(x) < 1.4 and y > -7 else ("G" if min(abs(x - a) + abs(y - b) for a, b in ((-2, 0), (1.6, 2), (0, -2), (-1, 4), (3, -.4))) < 1.1 else lit(x, y - 1)) if ball(x, y - 1.4, 5) else None,
    "lost_ledger": lambda x, y: ("T" if x < -3.6 else "G" if abs(y + 2) < .6 and abs(x) < 2.6 or ball(x - .4, y - 2.4, 1.4) else "e" if y > 5 else lit(x, y)) if -5.4 < x < 5 and abs(y) < 6.4 else "w" if 5 <= x < 6 and abs(y) < 5.6 else None,
    "gilded_coin": lambda x, y: ("d" if ball(x, y, 5) and not ball(x, y, 4.2) else "G" if abs(x) + abs(y) < 2.2 else "h" if x + y < 0 else "b") if ball(x, y, 6.2) else None,
    # Giant's Garden
    "giant_fiber": lambda x, y: ("d" if abs(math.sin(y * 1.1 + (x > 0) * 1.6)) < .3 else "h" if x < 0 else "b") if abs(abs(x) - 1.7 - math.sin(y * .7) * .8) < 1.7 and abs(y) < 6.8 else "G" if abs(y - .4) < 1 and abs(x) < 4.6 else None,
    "lancer_pennant": lambda x, y: "T" if abs(x + 5) < .8 and abs(y) < 7.2 else ("G" if ball(x + .6, y + 2.4, 1.7) else "h" if y < -2.4 else "b") if -4.4 < x < 6.6 - abs(y + 2.4) * (.2 if x < 1 else 1.7) and abs(y + 2.4) < 3.6 else None,
    "tyrant_mane": lambda x, y: ("G" if math.hypot(x, y) < 2.4 else "h" if int(math.atan2(y, x) * 14 / math.pi + 28) % 2 else "b") if math.hypot(x, y) < (6.8 if int(math.atan2(y, x) * 7 / math.pi + 14) % 2 else 5.2) else None,
    "ember_pip": lambda x, y: ("w" if abs(x + .6) < .7 and -3 < y < 2.6 else "G" if abs(x) < 1.8 and y < 4 else "h" if x < 0 else "b") if y > -6.6 and abs(x) < 4 * math.sin(max(0, min(math.pi, (y + 6.8) / 13 * math.pi)) ** 1.15 / math.pi ** .15) else None,
    "garden_brick": lambda x, y: ("t" if abs((y + 20) % 4 - 2) < .55 or abs((x + 20 + (int(y + 20) // 4 % 2) * 3) % 6 - 3) < .5 else "G" if y < -3.6 and x > -1 else "h" if x + y < 0 else "b") if abs(x) < 6.2 and abs(y) < 5.2 else None,
    "crowstuffed_heart": lambda x, y: ("d" if abs(x - y * .1) < .5 and y > -2 or abs(y - 1) < .5 and abs(x) < 1.7 else "G" if x + y < -4.4 else lit(x, y)) if (x / 5.6) ** 2 + ((y + .4 - .8 * math.sqrt(abs(x))) / 5) ** 2 < 1 and y < 6 else "o" if ball(x - 5, y + 5.6, 1.4) or abs(x + 5.4) < .6 and abs(y + 5) < 2 else None,
    "giants_thimble": lambda x, y: ("G" if 3.4 < y < 5 else "d" if y < 2.6 and int(x + 20) % 2 and int(y + 20) % 2 else "h" if x < -1 else "b") if y > -5.6 and y < 6 and abs(x) < 3.8 + (y + 5) * .16 - max(0, -3.6 - y) else None,
    # Cloudstep Peaks
    "cloud_stone": lambda x, y: ("w" if y < -1.8 and x < 1.6 else "G" if abs(y - 1.6 - math.sin(x * .9) * .6) < .6 else "h" if y < 1 else "b") if ball(x + 3, y - .6, 3.4) or ball(x - .6, y + 1.8, 4) or ball(x - 4, y - .8, 2.9) or abs(x) < 4.6 and 0 < y < 4.4 else None,
    "nimbus_bead": lambda x, y: "G" if abs(x) + abs(y - .3) * .6 < 1.7 else lit(x, y) if ball(x, y, 4.4) else "T" if abs(math.hypot(x, y) - 6.2) < .8 and int(math.atan2(y, x) * 9 / math.pi + 18) % 3 else None,
    "sky_scale": lambda x, y: ("w" if x + y < -4.6 else "G" if abs(math.hypot(x, y + 7) - 9.4) < .7 else "h" if abs(x) < 2 else "b") if y > -5.8 and abs(x) < 5.4 - max(0, y - 1) * 1.02 else None,
    "oracle_moss": lambda x, y: ("G" if min(abs(x - a) + abs(y - b) for a, b in ((-2, -2), (2, 0), (-1, 3))) < 1 else lit(x, y)) if (x / 6) ** 2 + ((y - 1 + abs(math.sin(x * 1.6))) / 4.4) ** 2 < 1 else "d" if int(x + 20) % 3 == 0 and 3 < y < 6.8 and abs(x) < 5 else None,
    "loose_step": lambda x, y: ("w" if y < -4.2 and x > 0 or y < .8 and y > -.4 and x < 0 else "G" if ball(x - 2.8, y - 2.6, 1.2) else "h" if y < 1 else "b") if (0 <= x < 6.4 and -5.4 < y < 5.8 or -6.4 < x < 0 and -.4 < y < 5.8) else None,
    "gryph_talon": lambda x, y: ("w" if abs(math.hypot(x + 3, y - 4) - 9) < .5 and x > -2 else "G" if y > 3.4 and x > 2 else "h" if x + y < 0 else "b") if 5 + (x + 6) * .12 < math.hypot(x + 3, y - 4) < 9.6 - (6 - x) * .24 and x > -5.6 and y < 6.4 and x + y * .2 > -6 else None,
    "summit_medal": lambda x, y: ("w" if y < -.6 + abs(x) and ball(x, y - 1.6, 3.4) and y > abs(x) - 1.4 and y < abs(x) + .6 else "G" if ball(x, y - 1.6, 3.4) and y > abs(x) - 1.4 else "b" if ball(x, y - 1.6, 3.6) else "h" if x < 0 else "d") if ball(x, y - 1.6, 4.8) else "T" if abs(abs(x) - 2.2 + (y + 6) * .2) < 1 and y < -2 and y > -7.4 else None,
    # Abyss Gardens
    "abyss_bloom": lambda x, y: "w" if ball(x, y + 1.4, 1.3) else "G" if ball(x, y + 1.4, 2.4) else ("h" if y < -1.4 else "b") if math.hypot(x, y + 1.4) < 3.4 + 2.2 * abs(math.cos(math.atan2(y + 1.4, x) * 2.5)) else "e" if abs(x - math.sin(y) * .5) < .8 and 2 < y < 7.2 else None,
    "stinging_crest": lambda x, y: "G" if any(ball(x - a, y - b, 1.2) for a, b in ((-5, -3.4), (-2, -5.6), (1.6, -5.8), (5, -3.4))) else ("h" if x < 0 else "b") if any(abs(x - a * (3 - y) / 7) < .8 and b < y < 3 for a, b in ((-5, -3), (-2, -5), (1.8, -5), (5, -3))) else "d" if 2.4 < y < 6 and abs(x) < 4 - (y - 2) * .3 else None,
    "glowing_veil": lambda x, y: ("w" if y < -4 else "h" if y < -1.6 else "G" if int(x + 20) % 3 == 0 else "b") if (y < -1 and (x / 5.6) ** 2 + ((y + 1) / 5) ** 2 < 1 or y >= -1 and abs(x) < 5.4 and int(x * .9 + 20) % 2 == 0 and y < 5 + 1.6 * math.sin(x * 2)) else None,
    "wet_halo": lambda x, y: ("w" if x < 0 and y < 0 else "h" if y < 0 else "b") if .62 < (x / 6.4) ** 2 + ((y + 1.6) / 3.6) ** 2 < 1.1 else "G" if any(ball(x - a, y - b, .9) or abs(x - a) < .5 and b - 2 < y < b for a, b in ((-3.4, 4.4), (.6, 6), (4, 4))) else None,
    "third_jaw": lambda x, y: "w" if 1 < math.hypot(x, y + 5) - 5.4 + 1.6 < 1.8 and int(math.atan2(y + 5, x) * 14 / math.pi + 28) % 2 == 0 and y > -3 else ("G" if math.hypot(x, y + 5) > 8.6 else "h" if x < 0 else "b") if 6.4 < math.hypot(x, y + 5) < 9.6 and y > -4.4 and abs(x) < 7 else None,
    "garden_lure": lambda x, y: ("w" if ball(x - 4.2, y + 2.8, .9) else "G" if ball(x - 4, y + 2.6, 2.4) else "h" if y < -4 else "b") if ball(x - 4, y + 2.6, 2.4) or abs(math.hypot(x - 0, y - 0) - 5.6) < .8 and (y < 0 and x < 4 or x < -3) or abs(x + 4.4) < 1.4 and 3 < y < 6.8 else None,
    "abyss_lure": lambda x, y: ("w" if ball(x + 1, y - 1.6, 1) else "G" if ball(x, y - 2.6, 2.8) else "d" if abs(y - 2.6) < .6 else lit(x, y - 2.6)) if ball(x, y - 2.6, 4) else "t" if abs(math.hypot(x, y + 4.6) - 2.2) < .8 else None,
    # Sunken Library
    "wet_codex": lambda x, y: "T" if x < -4 else ("w" if int(y + 20) % 3 == 0 else "h") if 4 <= x < 5.6 and abs(y) < 5.4 else ("G" if abs(x) + abs(y) < 2.6 or abs(abs(x - .2) - 3.6) < .5 and abs(abs(y) - 5) < .8 else lit(x, y)) if abs(x) < 5 else None if abs(y) < 6.4 else None,
    "inked_quill": lambda x, y: ("t" if abs(x + y * .7) < .6 else "h" if x < -y * .7 else "b") if abs(x + y * .7) < 2.6 * (1 - ((y + 2) / 5.6) ** 2) and y < 3.4 else "t" if abs(x + y * .7) < .7 and 3 < y < 6 else "G" if ball(x + 5, y - 6, 1.4) else None,
    "winged_page": lambda x, y: ("d" if int(y + 20) % 3 == 0 and abs(x) < 2.4 else "w" if x < 0 else "h") if abs(x) < 3.4 and abs(y) < 6 else "G" if 3.4 <= abs(x) < 7.2 and abs(y + 2 + (abs(x) - 3.4) * .5) < 2.8 - (abs(x) - 3.4) * .4 else None,
    "fishbowl_glass": lambda x, y: ("w" if ball(x + 2.4, y + 1.4, 1.2) else "G" if ball(x - 1.4, y - 1.6, 1.6) or abs(x + 1.4) < .8 and abs(y - 1.6) < 1.6 else "h" if y < -1.4 else "b") if ball(x, y - .8, 5.6) and y > -4 else "t" if abs(x) < 4.4 and -5.6 < y <= -4 else None,
    "heavy_volume": lambda x, y: ("w" if int(x + 20) % 2 else "h") if 3 < y < 5.4 and abs(x) < 5.6 else "T" if y >= 5.4 and y < 6.8 and abs(x) < 6 else ("G" if abs(abs(x) - 3.6) < .7 or ball(x, y + 1.6, 1.8) else lit(x, y)) if -6.4 < y <= 3 and abs(x) < 6.2 else None,
    "forbidden_scroll": lambda x, y: ("T" if abs(x) > 4.6 else "w" if y < 0 else "h") if abs(abs(y) - 5.4) < 1.3 and abs(x) < 6.4 else ("G" if ball(x, y, 1.8) else "d" if int(y + 21) % 2 == 0 and abs(x) < 3 else "h") if abs(x) < 4.2 and abs(y) < 5 else None,
    "royal_seal": lambda x, y: ("d" if abs(math.hypot(x, y + 1.4) - 3.6) < .5 else "G" if abs(x) < 2.6 and -3.6 < y < .8 and (y > -1.2 or int(x + 20) % 2) else "h" if x + y < -1 else "b") if math.hypot(x, y + 1.4) < 4.8 + .5 * math.cos(math.atan2(y + 1.4, x) * 9) else "T" if 2 < y < 7 and abs(abs(x) - 2) < 1.1 + (y - 4) * .1 else None,
    # Ember Orchard
    "ember_fruit": lambda x, y: "T" if abs(x) < .8 and -7 < y < -3.8 else ("w" if ball(x + 2, y + .6, 1.2) else "G" if abs(math.sin(x * .9 + y * .8)) < .35 else lit(x, y - 1)) if ball(x + 1.6, y - 1.2, 4.4) or ball(x - 1.6, y - 1.2, 4.4) else None,
    "hot_sickle": lambda x, y: ("w" if math.hypot(x, y + .6) > 5.6 else "G" if math.hypot(x, y + .6) > 4.8 else "b") if 3.8 < math.hypot(x, y + .6) < 6.6 and (y < 0 or x > 3) else "T" if abs(x + 4.8) < 1 and 0 <= y < 7 else None,
    "rebirth_down": lambda x, y: ("w" if abs(x - y * .2) < .5 else "G" if y < -3 else "h" if x < y * .2 else "b") if abs(x - y * .2) < 3.8 * math.sin(max(0, min(math.pi, (y + 7) / 12 * math.pi))) + .3 * (int(y * 1.4 + 20) % 2) and y < 5 else "t" if abs(x - y * .2) < .7 and 4 < y < 7.4 else None,
    "smoke_bark": lambda x, y: ("d" if abs(math.sin(x * 1.5 + y * .2)) < .35 else "G" if y > 2 and abs(x) < 1 else "h" if x < 0 else "b") if y > -1 and abs(x) < 4 and y < 6.8 else "w" if ball(x + 1.4, y + 3.4, 2.2) or ball(x - 2.2, y + 4.6, 1.8) or ball(x - .4, y + 6.4, 1.2) else None,
    "furnace_rib": lambda x, y: ("G" if abs(math.hypot(x + 4, y) - 7) < .6 and abs(y) < 4.6 else "h" if math.hypot(x + 4, y) > 7 else "b") if 5.6 < math.hypot(x + 4, y) < 8.8 and x > -3 else "h" if ball(x + 3, abs(y) - 6, 1.4) else None,
    "last_fruit": lambda x, y: ("w" if ball(x, y, 2) else "G" if ball(x, y, 3.4) else lit(x, y)) if ball(x, y, 4.4) else "G" if math.hypot(x, y) < 7 and abs(math.sin(math.atan2(y, x) * 4)) < .32 else None,
    "ember_seal": lambda x, y: ("d" if .8 > abs(math.hypot(x, y) - 4.6) > .3 else "G" if y > -3.4 + abs(x) * 1.1 and ball(x, y - .4, 3) or abs(x - .6) < .9 and -3.8 < y < 0 else "h" if x + y < 0 else "b") if ball(x, y, 6.2) else None,
    # Bloodrose Thicket
    "bloodrose": lambda x, y: ("d" if abs(math.sin(math.hypot(x, y + 2) * 1.7 + math.atan2(y + 2, x))) < .3 else "h" if x + y < -2 else "b") if ball(x, y + 2, 4.8) else "G" if abs(x) < .8 and 2 < y < 7.2 or abs(x - 2.4) + abs(y - 4.6) * 1.4 < 2 else None,
    "noble_fang": lambda x, y: "G" if y > 2.6 and abs(x + 1.4 - y * .3) < 1 else ("w" if x < -2 + y * .4 else "h" if x < 1 else "b") if y > -3.6 and abs(x + 1.6 - y * .25) < 3.6 * (1 - (y + 3.6) / 10.6) else "T" if -6 < y <= -3.6 and abs(x + 2) < 4 else None,
    "coiled_briar": lambda x, y: ("d" if math.sin(math.hypot(x, y) * 1.9 - math.atan2(y, x)) < -.1 else "h" if x + y < 0 else "b") if math.sin(math.hypot(x, y) * 1.9 - math.atan2(y, x)) > -.45 and ball(x, y, 6) else "G" if any(ball(x - 6.4 * math.cos(a), y - 6.4 * math.sin(a), 1) for a in (0, 1.05, 2.1, 3.14, 4.2, 5.24)) else None,
    "heart_bloom": lambda x, y: ("w" if ball(x + 2.4, y + 3, 1) else lit(x, y + 1)) if (x / 5.6) ** 2 + ((y + 1.6 - .8 * math.sqrt(abs(x))) / 4.4) ** 2 < 1 else "w" if abs(x) < 1.2 and 2 < y < 5 else "G" if ball(x, y - 6.2, 1) else None,
    "stained_pane": lambda x, y: ("t" if abs(x) < .6 or abs(y - 1) < .6 else ("G" if (x < 0) == (y < 1) else "h" if x < 0 else "b")) if abs(x) < 4.6 and y < 6.4 and (y > -1 or (abs(x) + 4) ** 2 + (y + 1) ** 2 < 74) else None,
    "crimson_gown": lambda x, y: ("G" if abs(y + 1.4) < .7 else "w" if y < -5 else "d" if int(x * 1.1 + 20) % 3 == 0 and y > 0 else "h" if x < 0 else "b") if abs(x) < (2.6 if y < -1 else 2.4 + (y + 1) * .62) and -6.6 < y < 6.4 or y < -3 and y > -6 and abs(abs(x) - 3) < 1.4 else None,
    "rose_signet": lambda x, y: ("d" if abs(math.sin(math.hypot(x, y + 3.4) * 2 + math.atan2(y + 3.4, x))) < .3 else "h" if x < 0 else "b") if ball(x, y + 3.4, 3.2) else ("w" if x < -2 else "G") if 3.6 < math.hypot(x, y - 2.4) < 5 else None,
    # Twilight Reach
    "dusk_silk": lambda x, y: ("w" if y < -4 else "G" if y > 2.4 + math.sin(x) else "h" if int(x * .9 + 20) % 3 == 0 else "b") if abs(x - math.sin(y * .7)) < 5 and abs(y) < 6.4 else None,
    "shadow_cloth": lambda x, y: ("G" if abs(abs(x - y) - 5) < .6 and int(x + y + 40) % 2 else "h" if x + y < -2 else "b") if abs(x) < 5.8 - .6 * (int(y + 20) % 2) and abs(y) < 5.4 else "w" if x > 3 and abs(y - 6) < .6 else None,
    "sunset_rim": lambda x, y: ("w" if math.hypot(x, y - 3) > 6.2 else "G" if math.hypot(x, y - 3) > 5 else "b") if 3.8 < math.hypot(x, y - 3) < 7.4 and y < 3 else "h" if 3 <= y < 4.4 and abs(x) < 7.4 else None,
    "peeled_shade": lambda x, y: ("w" if abs(y + 3) < .8 and abs(abs(x + .6) - 1.4) < .7 else "h" if x < -1 and y < 2 else "b") if ball(x + .6, y + 3, 3.4) or abs(x + .6 - y * .2) < 4 - y * .2 and 0 <= y < 5 + math.sin(x * 2) else "G" if x > 2 and abs(y - x + 1) < 1 and y < 6 else None,
    "evening_mane": lambda x, y: ("w" if int(x * .8 - y * .3 + 30) % 4 == 0 else "G" if int(x * .8 - y * .3 + 30) % 4 == 1 else "h" if x < 0 else "b") if abs(x - 1.6 * math.sin(y * .5)) < 4.4 - abs(y + 1) * .4 and abs(y) < 7 else None,
    "eclipse_chain": lambda x, y: ("w" if x + y < -4 else "h") if any(2 < math.hypot(x - a, y + a) < 3.4 for a in (-3.6, 0, 3.6)) else "G" if any(1.4 < math.hypot(x - a, y + a) <= 2 for a in (-3.6, 0, 3.6)) else None,
    "twilight_thread": lambda x, y: "T" if abs(abs(y) - 5.4) < 1 and abs(x) < 4.6 else ("G" if int(y * 1 + x * .4 + 20) % 3 == 0 else "h" if x < -1 else "b") if abs(x) < 3.6 and abs(y) < 4.6 else "w" if x > 3 and abs(y - 3 - math.sin(x)) < .6 else None,
    # Frostglass Spires
    "frostglass": lambda x, y: ("w" if x < -1 + y * .2 and y < 0 else "G" if abs(x - y * .4) < .6 else "h" if x < y * .4 else "b") if abs(x) < 4.8 - abs(y + 1) * .5 + (y > 0) * 1 and abs(y) < 7 else None,
    "blizzard_belly": lambda x, y: ("w" if any(ball(x - a, y - b, .9) for a, b in ((-2, -2), (1.6, -3), (2.4, 1), (-1, 2.4), (-3.4, 1))) else "G" if abs(math.hypot(x, y) - 3 - math.atan2(y, x) * .4) < .5 else "h" if x + y < -3 else "b") if ball(x, y, 5.8) else None,
    "iced_spur": lambda x, y: ("w" if x < y * .4 - 1 else "h" if x < 1 else "b") if 3 < math.hypot(x, y + 3) < 5.4 and y < 0 else "G" if abs(x) < .9 and 2 < y < 4 else ("w" if min(abs(x), abs(y - 5), abs(abs(x) - abs(y - 5))) < .5 else "h") if ball(x, y - 5, 2.4) and min(abs(x), abs(y - 5), abs(abs(x) - abs(y - 5))) < .8 else None,
    "cold_candle": lambda x, y: ("w" if ball(x, y + 4.4, 1) else "G") if abs(x) < 1.8 - abs(y + 4.4) * .4 and -7.4 < y < -2.6 else ("w" if x < -1 else "h" if x < 1 else "b") if abs(x) < 2.4 and -2.6 <= y < 4.6 else "T" if 4.6 <= y < 6.4 and abs(x) < 5 else None,
    "rime_lace": lambda x, y: ("G" if min(abs(x), abs(y), abs(abs(x) - abs(y))) < .5 else "w") if (min(abs(x), abs(y), abs(abs(x) - abs(y))) < .5 or abs(math.hypot(x, y) - 3) < .6 or abs(math.hypot(x, y) - 5.8) < .6) and ball(x, y, 6.6) else None,
    "glass_scepter": lambda x, y: ("w" if min(abs(x - 3), abs(y + 3), abs(abs(x - 3) - abs(y + 3))) < .6 else "h") if ball(x - 3, y + 3, 3.6) and min(abs(x - 3), abs(y + 3), abs(abs(x - 3) - abs(y + 3))) < 1 else "G" if abs(x + y) < .9 and x < 2 and x > -7 else None,
    "royal_snowflake": lambda x, y: ("G" if ball(x, y, 1.6) else "w" if min(abs(x), abs(y), abs(abs(x) - abs(y))) < .5 else "h") if min(abs(x), abs(y), abs(abs(x) - abs(y))) < .8 and ball(x, y, 6.8) or abs(math.hypot(x, y) - 4) < .5 or ball(x, y, 1.6) else None,
    # Soulwillow Valley
    "soul_leaf": lambda x, y: ("w" if abs(x - y * .3) < .5 else "G" if abs((y + abs(x) * .8 + 20) % 2.6) < .7 else "h" if x < y * .3 else "b") if abs(x - y * .3) < 2.8 * math.sin(max(0, min(math.pi, (y + 7) / 12.6 * math.pi))) and y < 5.6 else "t" if abs(x - y * .3) < .6 and 5 < y < 7.6 else None,
    "soul_oar": lambda x, y: ("G" if abs(x + y) < .5 else "h" if x + y < 0 else "b") if abs(x + y) < 2.4 and x - y > 4 and x - y < 13 else "T" if abs(x + y) < 1 and x - y > -13 and x - y <= 4 else None,
    "weeping_twig": lambda x, y: "T" if abs(y + 5 - abs(x) * .3) < .9 and abs(x) < 6.6 else ("w" if int(y + 20) % 3 == 0 else "G" if int(y + 20) % 3 == 1 else "h") if min(abs(x + 4), abs(x), abs(x - 4)) < 1.1 - .5 * (int(y + 20) % 3 == 2) and -4 < y < (6.8 if abs(x) > 2 else 4.4) else None,
    "faded_picture": lambda x, y: "T" if max(abs(x), abs(y)) > 4.6 and max(abs(x), abs(y)) < 6.4 else ("d" if ball(x + 1.4, y + 1, 1.2) or abs(x + 1.4) < 1.6 and y > .6 else "G" if x > .6 and abs(x - 2) < 1.2 and y > -1.4 else "w" if y < -2 else "h") if max(abs(x), abs(y)) <= 4.6 else None,
    "phantom_koi_scale": lambda x, y: ("w" if x + y < -5 else "G" if abs(math.hypot(x, y + 5) - 7) < .7 or abs(math.hypot(x, y + 5) - 4.4) < .7 else "h" if x < 0 else "b") if abs(x) < 5.6 and y > -5.4 and math.hypot(x, y + 2) < 7.4 and (y < 2 or abs(x) < 7.4 - y) else None,
    "oldest_memory": lambda x, y: ("w" if ball(x, y, 1.8) else "d" if abs(abs(x) - 2.4) < .6 and abs(y + 1) < .7 else "G" if ball(x, y, 3) else lit(x, y)) if ball(x, y, 4.8) else "w" if any(ball(x - 6.4 * math.cos(a), y - 6.4 * math.sin(a), .9) for a in (.4, 1.5, 2.6, 3.6, 4.7, 5.7)) else None,
    "spirit_bell": lambda x, y: "T" if ball(x, y + 5.8, 1.4) else ("w" if x < -1.6 else "h" if x < .6 else "b") if abs(x) < 2.6 + max(0, y + 1) * .6 and -4.8 < y < 3.6 else "G" if 3.6 <= y < 4.8 and abs(x) < 6 or ball(x, y - 5.6, 1.4) else None,
    # Thunder Steps
    "thunder_basalt": lambda x, y: ("G" if abs(x + math.sin(y * 1.7) * 1.2 - .4) < .7 else "h" if y < -3 else "d" if int(x + 20) % 4 == 0 else "b") if abs(x) < 6 and -6 + (abs(x) > 3) * 1.6 < y < 6.4 - (x > 2) * 1.6 else None,
    "thunder_drum": lambda x, y: ("t" if abs(abs(y) - 4.6) < .8 else "G" if abs(x + y * .5 + (1.4 if y < 0 else -1.4)) < .8 and abs(y) < 3.4 else "h" if x < -2 else "b") if abs(x) < 6.4 - abs(y) * .16 and abs(y) < 5.6 else None,
    "bolt_head": lambda x, y: ("w" if ball(x - 1, y + 2, 1.1) else "d" if abs(y - 1.4) < .5 and x > 0 else "h" if y < -1.6 else "b") if (x / 6.4) ** 2 + ((y - .4) / 3.8) ** 2 < 1 else "G" if abs(x + 3.4 + y * .5) < 1 and -7 < y < -2 or abs(x + .2 + y * .5) < .9 and -7 < y < -3 else None,
    "basalt_vertebra": lambda x, y: ("G" if ball(x, y, 1.4) else "h" if y < -1 else "b") if ball(x, y, 4) or abs(y - abs(x) * .4 + 1.4) < 1.3 and abs(x) < 6.8 or abs(x) < 1.4 and -7 < y < 0 else None,
    "cloud_iron": lambda x, y: ("h" if y < -1.6 else "b") if ball(x + 3, y + 1, 3) or ball(x - 1, y + 2.6, 3.4) or ball(x - 4, y + .4, 2.6) else ("w" if y < 2.6 else "d") if abs(x) < 5 and 1.6 < y < 5 else "G" if abs(x + 1) < .8 and 5 <= y < 7.2 or abs(x - 3) < .8 and 5 <= y < 6.6 else None,
    "roc_bolt": lambda x, y: ("w" if x + y * .5 < 0 else "G") if abs(x + y * .5 + (2 if -3 < y < 1 else 0 if y < 0 else -1.6)) < 1.6 + (y < 0) * .4 and abs(y) < 7.4 else "b" if abs(x + y * .5 + (2 if -3 < y < 1 else 0 if y < 0 else -1.6)) < 2.8 and abs(y) < 6 else None,
    "cloud_feather": lambda x, y: ("T" if abs(x + y * .7) < .6 else "w" if y > 2.4 or ball(x + 2, y - 3, 2) else "G" if int(x - y + 40) % 5 == 0 else "h" if x < -y * .7 else "b") if abs(x + y * .7) < 2.8 * math.sin(max(0, min(math.pi, (y + 7) / 12 * math.pi))) + .2 and -7 < y < 6 or ball(x + 3.6, y - 4.4, 2) else None,
    # Shattered Moor
    "moor_shard": lambda x, y: ("w" if abs(x - y * .4 + 1) < .6 else "h" if x < y * .4 - 1 else "G" if x + y > 4 else "b") if abs(x - y * .2) + abs(y) * .55 < 4.8 - (y > 2) and not abs(x + y * .8 - 1.4) < .5 else None,
    "living_crack": lambda x, y: "w" if abs(x - 2 * abs((y + 21) % 5 - 2.5) + 2.6) < .5 and abs(y) < 6 else "G" if abs(x - 2 * abs((y + 21) % 5 - 2.5) + 2.6) < 1.4 and abs(y) < 7 else "o" if abs(x - 2 * abs((y + 21) % 5 - 2.5) + 2.6) < 2.6 and abs(y) < 7 else None,
    "tiny_moon": lambda x, y: ("d" if ball(x + 1.4, y + 1.4, 1.3) or ball(x - 1.8, y - .6, 1) or ball(x + .6, y - 2.2, .9) else "h" if x + y < -2 else "b") if ball(x, y, 4.4) else "G" if abs(math.hypot(x, y * 2.4) - 6.8) < .8 and (y > 0 or abs(x) > 4) else None,
    "split_crown": lambda x, y: ("G" if y > 2 and abs(x) > 1 and abs(abs(x) - 3) < .8 else "w" if x < 0 and y < -1 else "h" if x < 0 else "b") if abs(x) > .7 and abs(x) < 6.4 and (y - (1.2 if x > 0 else -1.2)) < 4.4 and (y - (1.2 if x > 0 else -1.2)) > (1.4 if abs(abs(x) - 2.2) < .8 else -1.4 - (abs(x) > 5) * 2 - (abs(x) < 1.6) * 3) else None,
    "banshee_glass": lambda x, y: ("d" if abs(abs(x) - 1.6) < .8 and abs(y + 2) < 1 or abs(x) < 1.1 and abs(y - 1.6) < 1.8 else "w" if x < -2 else "h" if y < 0 else "b") if abs(x) < 4.4 - max(0, y - 1) * .5 and -6 + abs(x) * .4 < y < 7 - abs(int(x * 2)) % 3 else None,
    "impossible_scale": lambda x, y: ("G" if abs(abs(x) + abs(y) * .7 - 2.4) < .6 else "w" if x < 0 else "d") if abs(x) + abs(y) * .7 < 5 else None,
    "gravity_bead": lambda x, y: ("w" if ball(x + 1.4, y + 1.4, 1) else "o" if ball(x, y, 2) else "b" if ball(x, y, 3.2) else "G") if ball(x, y, 4) else "h" if abs(math.hypot(x, y) - 6) < .6 and int(math.atan2(y, x) * 3 + 20) % 3 else None,
    # Starfall Crater
    "star_iron": lambda x, y: ("G" if ball(x - 1.4, y + .6, 1.3) else "d" if ball(x + 2.4, y - 1, 1.3) or ball(x + .4, y + 3.2, 1) or ball(x - 1.6, y - 3, 1.1) else lit(x, y)) if (x / 6.2) ** 2 + (y / 5.2) ** 2 < 1 + .12 * math.sin(math.atan2(y, x) * 5) else None,
    "comet_trail": lambda x, y: "w" if ball(x + 4, y - 4, 2) else "G" if ball(x + 4, y - 4, 3) else ("w" if abs(x + y) < .7 else "h" if abs(x + y) < 1.8 else "b") if abs(x + y) < 3 - (x - y + 8) * .16 and -8 < x - y < 13 else None,
    "drawn_star": lambda x, y: "w" if any(ball(x - a, y - b, 1.4) for a, b in ((-5, 3), (-2, -4), (1.4, 0), (5, -5), (4, 4.6))) else "G" if any(abs((x - a) * (d - b) - (y - b) * (c - a)) / math.hypot(c - a, d - b) < .5 and min(a, c) - .4 <= x <= max(a, c) + .4 and min(b, d) - .4 <= y <= max(b, d) + .4 for a, b, c, d in ((-5, 3, -2, -4), (-2, -4, 1.4, 0), (1.4, 0, 5, -5), (1.4, 0, 4, 4.6))) else None,
    "star_iron_fist": lambda x, y: ("G" if abs(y + 1.2) < .6 and abs(x) < 5 and int(x + 20) % 3 else "d" if y < -1 and int(x + 20) % 3 == 0 else "h" if y < -2 else "b") if abs(x) < 5.6 and -5 < y < 3.4 else "d" if abs(x) < 3.6 and 3.4 <= y < 6.6 else None,
    "nebula_fur": lambda x, y: ("w" if (int(x * 3 + 40) * 7 + int(y * 3 + 40) * 13) % 29 == 0 else "G" if math.sin(math.atan2(y, x) * 2 + math.hypot(x, y) * .9) > .35 else "h" if x + y < -3 else "b") if math.hypot(x, y) < 5.8 + math.sin(math.atan2(y, x) * 9) * .8 else None,
    "falling_halo": lambda x, y: ("w" if x + y < -5 else "h" if y < 0 else "b") if abs(math.hypot(x, (y + 2) * 1.7) - 5.6) < 1.1 else "G" if any(ball(x - a, y - b, .9) for a, b in ((-4, 4), (0, 5.6), (3.4, 3.6), (1.4, 2))) else None,
    "orbit_ring": lambda x, y: "w" if ball(x + 5.2, y + 3.6, 1.3) or ball(x - 5.2, y - 3.6, 1.3) else "G" if ball(x + 5.2, y + 3.6, 2) or ball(x - 5.2, y - 3.6, 2) else ("h" if x + y < 0 else "b") if abs(math.hypot(x, y) - 4) < 1 else None,
    "vigil_candle": lambda x, y: ("G" if y < -1 else "w") if flame(x * 1.6, y * 1.4 + 3.4) and y < -.4 else "b" if abs(x) < 2 and -.4 <= y < 3 else "t" if 3 <= y < 4.2 and abs(x) < 5.6 else "T" if 4.2 <= y < 6 and abs(x) < 3.6 or abs(((x - 5.6) ** 2 + (y - 4) ** 2) ** .5 - 1.6) < .6 else None,
    # Kiln Barrens
    "kiln_clay": lambda x, y: ("d" if abs(y - .4) < .5 or abs(x - 1) < .5 and y > .4 else "G" if ball(x + 2.6, y + 3, 1) else lit(x, y)) if abs(x) < 5.8 - (abs(y) > 4) and abs(y) < 5 and x + y > -9 else None,
    "painted_shard": lambda x, y: ("G" if abs(y + x * .3 - 1) < .8 or abs(y + x * .3 + 3) < .6 else "w" if abs(y + x * .3 + 1) < .7 and int(x + 20) % 2 else lit(x, y)) if x > -5.6 and y > -6 + (x + 5) * .3 and x + y * .8 < 5.4 and y < 6 - (x + 5) * .3 else None,
    "bellows_lung": lambda x, y: ("e" if abs(x) > 4.4 else "h" if int(x + 20) % 3 == 0 else "d" if int(x + 20) % 3 == 2 else "b") if abs(x) < 5.6 and abs(y - 1) < 4.6 - (int(x + 20) % 3 == 2) else "G" if abs(x) < 1.2 and -7 < y < -3 else None,
    "glazed_plate": lambda x, y: ("w" if x < -1.6 and y < -2.6 and x + y > -8 else "G" if y > 2.4 + 1.6 * math.sin(x * 1.3) else lit(x, y)) if abs(x) < 5 and -6 < y < 6 - abs(x) * .5 else None,
    "oven_wing": lambda x, y: ("G" if abs(y + 1.6) < .9 and abs(x) < 3 or abs(y - 1.6) < .9 and abs(x) < 3 else "t" if x > 4 and abs(y) < 1.6 else "d" if abs(x) > 4 or abs(y) > 4.6 else lit(x, y)) if abs(x) < 5.6 and abs(y) < 6 else None,
    "kiln_core": lambda x, y: ("w" if ball(x, y - 1, 1.4) else "G" if ball(x, y - 1, 3) else "d" if y > 1 and int(x + y + 20) % 4 == 0 else lit(x, y)) if ball(x, y - 1, 5.8) or abs(x) < 2 and -7 < y < 0 else None,
    "potters_ring": lambda x, y: ("w" if ball(x + .6, y + 5, .9) else "G") if ball(x, y + 4.4, 2.2) else ("h" if x + y < -2 else "e" if x + y > 4 else "b") if abs((x * x + (y - 1.6) ** 2) ** .5 - 4.2) < 1.1 else None,
    # Mirage Sea
    "mirage_glass": lambda x, y: ("w" if abs(x - y * .3 + 1.6) < .7 else "G" if x > 2 and y > -1 else "h" if x < 0 else "b") if abs(x) + abs(y) * .62 < 5 and not (x > 2 and y < -3) else None,
    "sand_baleen": lambda x, y: "e" if -6.4 < y < -4 and abs(x) < 6.4 else ("h" if int(x + 20) % 2 else "d") if -4 <= y < 5.6 - abs(x) * .7 and abs(x) < 6 and int(x + 20) % 3 else None,
    "shimmer_veil": lambda x, y: ("w" if abs(x + 2 - math.sin(y * .7)) < .6 else "G" if abs(x - 2 - math.sin(y * .7)) < .8 else lit(x, y)) if abs(x - math.sin(y * .7)) < 4.6 and -6 < y < 5.4 + math.sin(x * 1.5) else None,
    "glass_stinger": lambda x, y: ("G" if ball(x, y - 2.6, 2) else "w" if x < -1 and y > 0 else "b") if ball(x, y - 2.6, 4) else ("h" if x + y < -4 else "b") if abs(x - (y + 1) ** 2 * .09) < .5 + (y + 7) * .22 and -7 < y < 0 else None,
    "djinn_sail": lambda x, y: "e" if abs(x + 4.6) < .8 and abs(y) < 7 else ("G" if int(y + 20) % 4 < 2 else "h" if x < 0 else "b") if -4 < x < 5.6 - abs(y) * .75 and abs(y) < 6 else None,
    "riddle_face": lambda x, y: ("o" if abs(abs(x) - 2) < 1.1 and abs(y + 1) < .7 else "G" if abs(x - 1.6 - .6 * math.sin(y * 2)) < .5 and (y < -2.6 or y > .4) else "d" if abs(x) < 1.4 and abs(y - 3.4) < .6 else "h" if x < 1 else "w") if (x / 4.8) ** 2 + (y / 6.4) ** 2 < 1 else None,
    "oasis_eye": lambda x, y: ("o" if ball(x, y, 1.1) else "w" if ball(x + 1.6, y + 1.4, .8) else "G" if ball(x, y, 2.4) else "b") if ball(x, y, 3.8) else "t" if (x / 7) ** 2 + (y / 4.6) ** 2 < 1 else "T" if abs(x) < 1.4 and -7 < y < -4 else None,
    # Kite Highlands
    "sky_thread": lambda x, y: "e" if abs(y) > 4.4 and abs(y) < 6.4 and abs(x) < 4.6 else ("d" if int(y * 1.6 + x * .5 + 40) % 3 == 0 else "h" if x < -1 else "b") if abs(y) <= 4.4 and abs(x) < 3.8 else "G" if abs(x - 5) < .8 and 0 < y < 6 else None,
    "cut_tether": lambda x, y: "w" if y > 3.6 and y < 7.2 and x < -1 and int(x + 20) % 2 else ("e" if int(x + y * 1.4 + 40) % 3 == 0 else "h" if y < 0 else "b") if abs(((x - .6) ** 2 + (y + 1.6) ** 2) ** .5 - 4.2) < 1.2 or abs(((x - .6) ** 2 + (y + 1.6) ** 2) ** .5 - 1.4) < .9 or abs(x + 3) < 1.9 and 0 < y <= 3.6 else None,
    "pinwheel_plume": lambda x, y: "T" if ball(x, y + 1.4, 1.1) else (("G", "w")[int((math.atan2(y + 1.4, x) + math.pi) / (math.pi / 4)) % 2]) if ball(x, y + 1.4, 5) and (math.atan2(y + 1.4, x) + math.pi) % (math.pi / 2) < 1.25 else "e" if abs(x) < .8 and 2 < y < 7.4 else None,
    "kite_rock_chip": lambda x, y: ("G" if y < -2.4 and abs(x) < 4 else "o" if abs(abs(x) - 1.6) < .7 and abs(y) < .7 else lit(x, y)) if abs(x) * 1.1 + (abs(y + 1) if y < -1 else (y + 1) * .7) < 5.6 else None,
    "cloud_crook": lambda x, y: "G" if ball(x - .6, y + 3, 1.3) else ("h" if x < 0 else "e") if abs(((x - .4) ** 2 + (y + 3) ** 2) ** .5 - 3.4) < .9 and not (x > 1 and y > -2) else "e" if abs(x + 3) < .9 and -3 < y < 7.4 else None,
    "storm_vane": lambda x, y: ("G" if abs(y + 1 - (2 if x > .5 else -1) + x * 1.4) < 1.1 and abs(x) < 2.4 or abs(x) < .5 and abs(y + .5) < 2.4 else "d" if int(y - abs(x) + 40) % 3 == 0 else "h" if x < 0 else "b") if -7 < y < 4 and abs(x) < 4.4 * (1 - ((y + 1.6) / 5.8) ** 2) ** .5 + .3 else "T" if abs(x) < .8 and 4 <= y < 7.4 else None,
    "wind_knot": lambda x, y: ("w" if x + y < -3 else "G" if abs(x) < 1.6 and abs(y - .4) < 1.6 else "h" if x < 0 else "b") if abs(abs(x) - 3) < 3.4 and abs(((abs(x) - 3.2) ** 2 + (y + 1) ** 2) ** .5 - 2.4) < 1 or abs(x) < 1.6 and abs(y - .4) < 1.6 or 1.6 <= y < 7 and abs(abs(x) - y * .55) < 1 else None,
    # Rootlight Caverns
    "root_light": lambda x, y: ("w" if ball(x, y - .6, 1.8) else "h" if ball(x, y - .6, 3) else "b") if ball(x, y - .6, 4) else "G" if min(abs(x - 1.6 * math.sin(y * .8)), abs(y - .6 - 1.6 * math.sin(x * .8))) < .8 and x * x + y * y < 50 else None,
    "vein_segment": lambda x, y: ("G" if abs(x) < 1 and abs(y) < 3.4 else "d" if abs(abs(x) - 3) < .5 else lit(x, y)) if abs(x) < 4.6 and abs(y) < 4.4 - abs(x) * .3 else "e" if abs(abs(y) - 5.4) < 1.6 and abs(abs(x) - 2.6) < .7 else None,
    "crystal_cap": lambda x, y: "e" if 3.6 < y < 5.6 and abs(x) < 6.6 else ("w" if abs(x + .8) < .5 and y < 1 or abs(x + 4) < .4 else "G" if x > 1.2 else "h" if x < 0 else "b") if y <= 3.6 and (abs(x) < min(2.8, (y + 8) * .9) or abs(x + 3.6) < min(1.5, y + 3.4) or abs(x - 3.8) < min(1.5, y + 1.4)) else None,
    "stone_curl": lambda x, y: ("h" if x + y < -2 else "G" if y > 3 else "b") if abs((x * x + (y + 1.6) ** 2) ** .5 - (2.6 + (math.atan2(y + 1.6, x) + math.pi) * .42)) < 1 else "G" if abs(x - 4.8) < 1.1 - (y - 1) * .14 and -1 < y < 7 else None,
    "bright_weave": lambda x, y: ("w" if (x + y + 40) % 4 < 1.1 and (x - y + 40) % 4 < 1.1 else "G" if (x + y + 40) % 4 < 1.1 else "h" if (x - y + 40) % 4 < 1.1 else "d") if abs(x) < 6 and abs(y) < 6 and abs(x) + abs(y) < 9.6 else None,
    "pulsing_root": lambda x, y: ("G" if abs(x - 1.2 * math.sin(y * 1.1)) < .6 or abs(y - x * .7) < .6 and x > 0 else lit(x, y)) if ball(abs(x) - 2.1, y + 1.4, 3) or abs(x) * 1.1 + max(0, y) < 5.2 and y > -2 else "e" if abs(abs(x) - 2) < .9 and -7 < y < -3 or abs(x) < .8 and 4 < y < 7.4 else None,
    "glowvein_pin": lambda x, y: ("w" if ball(x + .8, y + 3.8, .9) else "G" if ball(x, y + 3, 2) else "b") if ball(x, y + 3, 3.4) else "h" if abs(x + y * .0) < .8 and .4 < y < 7.4 else "e" if y > -1 and y < 4 and abs(abs(x) - 1.4 - (y + 1) * .5) < .7 else None,
}

GRASS, DIRT = "minecraft:grass_block", "minecraft:dirt"

REALMS = [
    Realm("whisperfield", (1, 4), "temperate", ("whisper_seed", "Whisper Seed", (196, 206, 184)),
          (.8, True, "a8d0e0 d4e4e4 5a9ab0 1c3c48 b4c8ba a4bca8", ("white_ash", .003), "patch_tall_grass_2 flower_plains patch_grass_plain", {}),
          {"top": GRASS, "under": DIRT, "patch": "minecraft:pale_moss_block"},
          {"giant_dandelion": ("dandelion", "bamboo_block", "white_wool", "pearlescent_froglight", 10, 20, 2), "drifting_seed": ("parasol", "birch_wood", "white_wool", "pearlescent_froglight", 14, 34, 2)},
          [Kind("pufflet", "plant", "swarm", 14, 3, .29, "pounce spore_cloud", "drift_parasol", "Drift Parasol", "silk", (214, 226, 220), None, "light"),
           Kind("gossipeep", "neutral", "disruptor", 18, 4, .3, "sonic_pulse gale", "gossip_tongue", "Gossip Tongue", "feather", (216, 90, 114), None, "light"),
           Kind("hushhare", "earth", "stalker", 20, 5, .34, "pounce rock_throw", "blade_ear", "Blade Ear", "hide", (150, 186, 160), None),
           Kind("loamling", "earth", "charger", 32, 5, .23, "ram ground_slam", "living_loam", "Living Loam", "claw", (120, 82, 52), None),
           Kind("windmother", "plant", "alpha", 44, 7, .26, "gale root_snare", "mothers_breath", "Mother's Breath", "silk", (178, 212, 204), None, "light")],
          [("parasol_saber", "Parasol Saber", "sword", "Every third hit lifts the enemy into the air", ((196, 214, 206), (112, 150, 110), (255, 255, 255)), "9 6 w,10 7 w,8 5 w,5 8 w,6 9 w"),
           ("rumor_bow", "Rumor Bow", "bow", "Arrows jump on to one enemy beside the target", ((122, 98, 154), (240, 184, 62), (232, 110, 134)), "")],
          ("whisper", "Whisper Set", "5% faster on grass", ((168, 190, 176), (112, 140, 104), (240, 250, 236))),
          ("wish_locket", "Wish Locket", "5% more experience", ((188, 214, 204), (222, 198, 120), (250, 255, 250)))),
    Realm("lanternwood", (2, 6), "temperate", ("lantern_amber", "Lantern Amber", (238, 158, 48)),
          (.7, True, "3e3a62 6e5870 3a5a7a 141c30 4c7046 5a7a3c", ("firefly", .002), "dark_forest_vegetation forest_flowers flower_default patch_grass_forest patch_leaf_litter",
           # Dusk that does not end.
           {"sky_light_factor": .5, "sky_light_color": "#c8a8d8", "star_brightness": .55, "sunrise_sunset_color": "#66ff9a50", "fog_end_distance": 380.0}),
          {"top": GRASS, "under": DIRT, "patch": "minecraft:podzol"},
          {"lantern_tree": ("lantern_tree", "dark_oak_wood", "oak_leaves", "lantern[hanging=true]", 12, 22, -1), "lantern_elder": ("lantern_tree", "dark_oak_wood", "dark_oak_leaves", "lantern[hanging=true]", 24, 32, 5)},
          [Kind("wickwing", "fire", "flyer", 18, 4, .3, "ember_spit gale", "wick_core", "Wick Core", "silk", (255, 176, 60), None, "fire light"),
           Kind("barkmask", "plant", "breaker", 38, 6, .21, "ground_slam root_snare", "carved_mask", "Carved Mask", "sap", (222, 204, 160), None),
           Kind("glimmerimp", "lightning", "shooter", 20, 5, .28, "chain_spark static_burst", "spark_belly", "Spark Belly", "core_dust", (140, 176, 216), None),
           Kind("mossknight", "earth", "charger", 36, 6, .25, "ram rock_throw", "moss_visor", "Moss Visor", "shell", (134, 144, 140), None),
           Kind("lampbearer", "fire", "alpha", 48, 7, .28, "heat_wave ember_spit", "first_lantern", "First Lantern", "bone", (255, 196, 82), None, "fire")],
          [("wick_wand", "Wick Wand", "staff", "Its bolts set enemies on fire", ((240, 226, 190), (168, 112, 60), (255, 176, 48)), ""),
           ("masked_spear", "Masked Spear", "spear", "Every third stab hits twice", ((222, 204, 160), (184, 67, 46), (110, 160, 66)), "")],
          ("lantern", "Lantern Set", "You glow in the dark", ((92, 72, 104), (214, 150, 60), (255, 206, 96))),
          ("guiding_lamp", "Guiding Lamp", "Sparks fly towards chests nearby", ((255, 214, 120), (176, 128, 62), (255, 176, 48))),
          {"mask_buckler": ("Mask Buckler", "buckler", 1, "A perfect block blinds the attacker for three seconds", ((222, 204, 160), (92, 70, 50), (184, 67, 46)),
                            lambda x, y: "o" if (abs(x) - 1.9) ** 2 + (y + .6) ** 2 < 1.1 or abs(y - 2.4) < .6 and abs(x) < 1.6 else "G" if abs(x) < .7 and y < -1.6 or abs(abs(x) - 2) < .6 and y > .6 else None)},
          tags="is_forest"),
    Realm("candlefen", (4, 8), "wet", ("fen_wax", "Fen Wax", (232, 214, 168)),
          (.8, True, "8a8a6a a89c70 1e1a1c 0c0a0c 5e6a3c 66703e", ("small_flame", .0008), "patch_grass_normal patch_dead_bush patch_waterlily patch_sugar_cane_swamp patch_firefly_bush_swamp seagrass_swamp",
           {"fog_start_distance": 8.0, "fog_end_distance": 170.0, "sky_fog_end_distance": 200.0}),
          {"top": "minecraft:mud", "under": "minecraft:mud", "patch": GRASS, "pools": True},
          {"fen_candles": ("candles", "bone_block[axis=y]", "smooth_sandstone", "shroomlight", 7, 18, 1), "fen_pillar": ("candles", "bone_block[axis=y]", "smooth_sandstone", "ochre_froglight", 18, 30, 7)},
          [Kind("waxwalker", "fire", "breaker", 40, 7, .2, "ground_slam heat_wave", "soft_wax_hand", "Soft Wax Hand", "sap", (238, 216, 166), None, "fire"),
           Kind("fenlure", "water", "stalker", 24, 6, .31, "pounce water_jet", "false_flame", "False Flame", "hide", (150, 232, 120), None, "gills"),
           Kind("drownbell", "neutral", "disruptor", 28, 5, .25, "sonic_pulse void_blink", "drowned_clapper", "Drowned Clapper", "bone", (110, 142, 116), None, "gills"),
           Kind("reedwitch", "plant", "shooter", 24, 6, .26, "spore_cloud root_snare", "reed_hex", "Reed Hex", "silk", (150, 170, 86), None),
           Kind("wickfather", "fire", "alpha", 56, 8, .24, "heat_wave ground_slam", "eternal_wick", "Eternal Wick", "core_dust", (240, 222, 180), None, "fire")],
          [("candlebrand", "Candlebrand", "sword", "A heavy hit lights the blade: the next five hits burn", ((240, 224, 184), (120, 84, 50), (255, 160, 40)), "13 0 G,14 0 w,14 1 G,12 0 G,14 2 G"),
           ("lurebow", "Lurebow", "bow", "A fully drawn heavy shot lures enemies to where it hits", ((58, 82, 68), (122, 146, 88), (180, 240, 120)), "")],
          ("fenwalker", "Fenwalker Set", "Enemies notice you later", ((78, 88, 58), (150, 132, 88), (255, 190, 84))),
          ("vigil_candle", "Vigil Candle", "Shows hidden stalkers and traps nearby", ((240, 226, 190), (150, 118, 70), (255, 170, 50))),
          boss="gulgrath", tags="allows_surface_slime_spawns"),
    Realm("ribbon_rivers", (4, 9), "temperate", ("bound_water", "Bound Water", (70, 168, 226)),
          (.7, True, "7ac4f0 c4e6f4 2ec0f0 0c4a70 6cbc58 5aae50", ("falling_water", .0012), "flower_default patch_grass_plain patch_sugar_cane patch_firefly_bush_near_water seagrass_river", {}),
          {"top": GRASS, "under": DIRT, "patch": "minecraft:moss_block", "pools": True},
          {"river_ribbon": ("ribbon", "crystalbound:hanging_water", "smooth_stone", "sea_lantern", 14, 26, 4), "great_ribbon": ("ribbon", "crystalbound:hanging_water", "mossy_stone_bricks", "sea_lantern", 30, 44, 14)},
          [Kind("ribboneel", "water", "flyer", 28, 6, .31, "water_jet gale", "water_ribbon", "Water Ribbon", "silk", (110, 194, 238), None, "light gills"),
           Kind("pebblepriest", "earth", "disruptor", 30, 5, .24, "rock_throw sonic_pulse", "prayer_pebble", "Prayer Pebble", "core_dust", (158, 164, 168), None),
           Kind("bridgeback", "earth", "breaker", 48, 7, .19, "ground_slam rock_throw", "keystone", "Keystone", "shell", (160, 154, 140), None, "gills"),
           Kind("droplancer", "water", "charger", 36, 7, .27, "ram water_jet", "still_drop", "Still Drop", "bone", (76, 162, 220), None, "gills"),
           Kind("springsovereign", "water", "alpha", 60, 8, .26, "tidal_wave water_jet", "source_stone", "Source Stone", "hide", (74, 150, 168), None, "gills")],
          [("ribbon_rapier", "Ribbon Rapier", "sword", "The third hit reaches one and a half blocks farther", ((190, 236, 252), (58, 142, 196), (255, 255, 255)), ""),
           ("river_crook", "River Crook", "staff", "Every hit heals teammates and pets near you a little", ((140, 148, 150), (84, 176, 220), (150, 232, 255)), "")],
          ("riverbound", "Riverbound Set", "Your skills come back 10% faster in the rain", ((62, 132, 176), (170, 164, 148), (170, 236, 255))),
          ("spring_band", "Spring Band", "A dodge puts out the fire on you", ((120, 196, 220), (176, 196, 200), (90, 190, 240))),
          {"keystone_shield": ("Keystone Shield", "kite", 2, "Nothing pushes you back while you block", ((156, 150, 136), (92, 100, 96), (92, 190, 232)),
                               lambda x, y: "G" if abs(x) < 1.6 + -y * .3 and -3.6 < y < 1.6 else "d" if abs(y - 3) < .5 or abs(y + 4.6) < .5 or abs(x) < .5 and y > 3 else None)}),
    Realm("petalfall_vale", (5, 10), "mountain", ("ever_petal", "Ever Petal", (248, 168, 200)),
          (.5, True, "f0b8d8 f8d8e8 7ab8d8 2a4a6a a8cc7c e8a0c0", ("cherry_leaves", .006), "patch_tall_grass_2 patch_grass_plain flower_cherry", {"fog_end_distance": 420.0}),
          {"top": GRASS, "under": DIRT, "patch": "minecraft:moss_block"},
          {"petal_tree": ("tree", "cherry_wood", "cherry_leaves", "pearlescent_froglight", 13, 24, -1), "petal_elder": ("tree", "cherry_wood", "cherry_leaves", "pearlescent_froglight", 28, 38, 6),
           "petal_gate": ("torii", "stripped_mangrove_wood", "polished_blackstone", "lantern[hanging=true]", 7, 13, 9)},
          [Kind("petaldancer", "plant", "swarm", 20, 5, .33, "gale pounce", "dancing_petal", "Dancing Petal", "silk", (246, 150, 190), None, "light"),
           Kind("pollenmonk", "lightning", "shooter", 30, 6, .25, "chain_spark static_burst", "charged_pollen", "Charged Pollen", "core_dust", (244, 200, 64), None),
           Kind("thornsworn", "plant", "charger", 40, 7, .27, "ram root_snare", "sworn_thorn", "Sworn Thorn", "claw", (92, 128, 74), None),
           Kind("cherubrook", "water", "disruptor", 32, 6, .27, "water_jet gale", "blossom_tea", "Blossom Tea", "sap", (138, 184, 160), None, "light"),
           Kind("hanamori", "plant", "alpha", 66, 9, .23, "root_snare ground_slam", "shrine_branch", "Shrine Branch", "bone", (110, 76, 66), None)],
          [("bloom_foil", "Bloom Foil", "sword", "You strike 20% faster with it", ((250, 214, 228), (206, 92, 140), (255, 240, 150)), ""),
           ("honeyed_bow", "Honeyed Bow", "bow", "Its arrows stick to enemies and slow them", ((176, 106, 52), (240, 184, 64), (255, 224, 120)), "")],
          ("petalguard", "Petalguard Set", "A dodge leaves petals that blind enemies", ((236, 160, 190), (92, 124, 74), (255, 236, 244))),
          ("spring_prayer", "Spring Prayer", "Food heals you 20% more", ((248, 240, 232), (178, 60, 56), (244, 130, 176))),
          tags="is_mountain"),
    Realm("amber_steppe", (7, 12), "warm", ("steppe_amber", "Steppe Amber", (242, 156, 50)),
          (1.2, False, "f0c070 f4dca0 5a9a98 1e3c3c e0b448 c89a3c", ("white_ash", .001), "patch_tall_grass flower_warm patch_grass_savanna patch_dead_bush", {}),
          {"top": GRASS, "under": DIRT, "patch": "minecraft:coarse_dirt"},
          {"amber_sleeper": ("amber", "orange_stained_glass", "bone_block", "ochre_froglight", 5, 9, 6), "khan_standard": ("standard", "stripped_dark_oak_wood", "orange_wool", "red_wool", 10, 18, 9)},
          [Kind("sunstrider", "fire", "charger", 44, 8, .3, "ram heat_wave", "sunwheel_spoke", "Sunwheel Spoke", "hide", (240, 190, 70), None, "fire"),
           Kind("amberborn", "earth", "breaker", 54, 8, .22, "ground_slam rock_throw", "amber_limb", "Amber Limb", "shell", (150, 170, 96), None),
           Kind("dustdjinn", "neutral", "disruptor", 34, 7, .28, "gale void_blink", "djinn_horn", "Djinn Horn", "core_dust", (142, 92, 58), None, "light"),
           Kind("grassserpent", "plant", "stalker", 32, 8, .33, "pounce root_snare", "grass_scale", "Grass Scale", "hide", (204, 176, 88), None),
           Kind("khanhoof", "earth", "alpha", 74, 10, .3, "ram ground_slam", "khan_banner", "Khan Banner", "bone", (196, 60, 48), None)],
          [("sunwheel_spear", "Sunwheel Spear", "spear", "Every third stab sets the enemy on fire", ((246, 206, 96), (190, 104, 40), (255, 140, 40)), ""),
           ("resin_blade", "Resin Blade", "sword", "Its hits slow enemies down", ((244, 164, 58), (108, 74, 42), (255, 226, 140)), "")],
          ("steppe", "Steppe Set", "Sprinting costs only half the hunger", ((176, 122, 70), (212, 158, 62), (250, 186, 80))),
          ("khans_tooth", "Khan's Tooth", "5% more damage while you have full health", ((240, 230, 206), (206, 150, 62), (255, 160, 50)))),
    Realm("shellsong_coast", (3, 7), "sea", ("song_shell", "Song Shell", (240, 178, 166)),
          (.8, True, "8cd4f0 d8f0f0 38d0d0 107080 88c070 77ab2f", ("bubble_column_up", .0004), "seagrass_warm", {}),
          {"top": "minecraft:sand", "under": "minecraft:sand", "patch": "minecraft:gravel", "sea": True},
          {"song_isle": ("isle", "sand", "sandstone", "pearlescent_froglight", 9, 14, 3), "song_conch": ("conch", "calcite", "pink_terracotta", "pearlescent_froglight", 16, 30, 5)},
          [Kind("conchorus", "water", "disruptor", 24, 4, .22, "sonic_pulse water_jet", "choir_pearl", "Choir Pearl", "shell", (238, 214, 226), None),
           Kind("foamfoal", "water", "charger", 28, 5, .32, "ram tidal_wave", "foam_mane", "Foam Mane", "hide", (130, 206, 226), None),
           Kind("sandwright", "earth", "breaker", 40, 6, .2, "ground_slam rock_throw", "castle_heart", "Castle Heart", "claw", (226, 200, 140), None),
           Kind("gullwraith", "neutral", "flyer", 22, 5, .3, "gale sonic_pulse", "ghost_sail", "Ghost Sail", "feather", (216, 208, 184), None, "light"),
           Kind("pearlempress", "water", "alpha", 52, 7, .25, "tidal_wave water_jet", "empress_pearl", "Empress Pearl", "shell", (250, 236, 240), None)],
          [("siren_staff", "Siren Staff", "staff", "Its bolts slow enemies", ((214, 168, 190), (238, 214, 200), (150, 240, 236)), ""),
           ("foamlance", "Foamlance", "spear", "A heavy stab leaves a wave that washes enemies away", ((196, 236, 246), (240, 120, 104), (255, 255, 255)), "")],
          ("tidesong", "Tidesong Set", "You swim 20% faster", ((92, 178, 190), (240, 178, 166), (255, 244, 236))),
          ("pearl_diadem", "Pearl Diadem", "You can dive 30 seconds longer", ((250, 236, 240), (226, 186, 96), (244, 208, 230))),
          tags="is_ocean"),
    Realm("chime_hollows", (9, 13), "mountain", ("chime_stone", "Chime Stone", (172, 160, 142)),
          (.6, True, "a8c0d8 d0d4d4 4a8aa0 1c3c50 8a9a68 7c8c5c", ("trial_spawner_detection", .0002), "patch_tall_grass_2 patch_grass_plain", {}),
          {"top": GRASS, "under": "minecraft:tuff", "patch": "minecraft:dripstone_block"},
          {"organ_pipes": ("pipes", "polished_tuff", "waxed_cut_copper", "ochre_froglight", 9, 24, 4), "hollow_rock": ("hollow", "dripstone_block", "tuff", "ochre_froglight", 8, 13, 5)},
          [Kind("gongling", "earth", "breaker", 58, 9, .21, "ground_slam sonic_pulse", "gong_plate", "Gong Plate", "core_dust", (206, 140, 64), None),
           Kind("fluteworm", "neutral", "shooter", 38, 9, .2, "sonic_pulse gale", "hollow_reed", "Hollow Reed", "bone", (210, 184, 122), None),
           Kind("echotwin", "neutral", "stalker", 36, 9, .33, "void_blink pounce", "twin_half", "Twin Half", "silk", (208, 212, 230), None),
           Kind("drumgolem", "earth", "charger", 56, 9, .24, "ram ground_slam", "drumskin", "Drumskin", "hide", (240, 220, 180), None),
           Kind("maestrix", "lightning", "alpha", 78, 11, .27, "chain_spark static_burst", "conductors_fork", "Conductor's Fork", "core_dust", (186, 198, 220), None, "light")],
          [("resonant_edge", "Resonant Edge", "sword", "When you break somebody's posture, all enemies around are stunned as well", ((210, 146, 72), (104, 72, 48), (255, 226, 140)), ""),
           ("flutebow", "Flutebow", "bow", "Its arrows go through two enemies", ((212, 186, 122), (216, 154, 60), (160, 236, 255)), "")],
          ("resonance", "Resonance Set", "Sound does not push you back", ((150, 136, 120), (206, 140, 64), (255, 214, 120))),
          ("echo_bell", "Echo Bell", "A perfect dodge gives 5 more focus", ((214, 160, 80), (150, 98, 46), (160, 236, 255))),
          {"gong_buckler": ("Gong Buckler", "buckler", 0, "A perfect block hurts all enemies around you", ((206, 140, 64), (110, 72, 40), (255, 216, 130)),
                            lambda x, y: "G" if ball(x, y, 1.6) else "h" if ball(x, y, 2.6) else "d" if ball(x, y, 3.4) else None)},
          boss="vespergong"),
    Realm("moonsnow_fields", (9, 14), "cold", ("moon_frost", "Moon Frost", (176, 200, 244)),
          (.0, True, "5a6cb4 a8b4e4 3a5cb8 14204c 8c9cc8 8494c0", ("end_rod", .0004), "",
           {"sky_light_color": "#b4c4ff", "sky_light_factor": .75, "star_brightness": .6, "fog_end_distance": 420.0}),
          {"top": "minecraft:snow_block", "under": "minecraft:snow_block", "patch": "minecraft:packed_ice"},
          {"fallen_moon": ("moon", "smooth_quartz", "diorite", "pearlescent_froglight", 3, 7, 4), "moon_sickle": ("crescent", "smooth_quartz", "calcite", "pearlescent_froglight", 9, 14, 8)},
          [Kind("craterkit", "water", "charger", 46, 9, .33, "ram frost_breath", "crater_fur", "Crater Fur", "hide", (188, 198, 228), None, "cold"),
           Kind("moonmoth", "neutral", "flyer", 40, 8, .31, "gale spore_cloud", "phase_wing", "Phase Wing", "silk", (72, 84, 148), None, "light cold"),
           Kind("snowmute", "water", "disruptor", 44, 8, .24, "frost_breath void_blink", "silent_snow", "Silent Snow", "core_dust", (228, 238, 255), None, "cold"),
           Kind("tidewolf", "water", "swarm", 34, 8, .34, "pounce water_jet", "tide_fang", "Tide Fang", "claw", (234, 240, 250), None, "cold"),
           Kind("selenarch", "neutral", "alpha", 82, 11, .27, "gale sonic_pulse", "moon_throne", "Moon Throne", "feather", (250, 236, 176), None, "light cold")],
          [("crescent_saber", "Crescent Saber", "sword", "10% more damage at night", ((210, 220, 250), (70, 82, 140), (255, 244, 180)), ""),
           ("lunar_rod", "Lunar Rod", "staff", "Its bolts grow on their way: up to 50% more damage from afar", ((110, 122, 176), (190, 200, 230), (255, 244, 180)), "")],
          ("moonsnow", "Moonsnow Set", "You never freeze", ((188, 204, 240), (84, 96, 156), (255, 246, 196))),
          ("moon_locket", "Moon Locket", "8% more damage to slowed enemies", ((84, 96, 160), (206, 212, 230), (255, 244, 180)))),
    Realm("paper_isles", (10, 16), "sea", ("spell_paper", "Spell Paper", (240, 234, 218)),
          (.7, True, "c8dcec f0f0e8 78b4dc 2c5078 9cc07c 88b068", ("white_ash", .0006), "seagrass_normal", {}),
          {"top": "minecraft:calcite", "under": "minecraft:diorite", "patch": "minecraft:gravel", "sea": True},
          {"paper_isle": ("folds", "white_concrete", "light_blue_concrete", "sea_lantern", 11, 15, 8), "paper_crane": ("crane", "white_concrete", "red_concrete", "sea_lantern", 9, 13, 16),
           "red_crane": ("crane", "red_concrete", "yellow_concrete", "sea_lantern", 8, 12, 40)},
          [Kind("origamanta", "water", "flyer", 48, 10, .3, "water_jet gale", "folded_fin", "Folded Fin", "silk", (92, 156, 208), None, "gills"),
           Kind("inkscribe", "neutral", "disruptor", 46, 9, .22, "sonic_pulse void_blink", "curse_ink", "Curse Ink", "sap", (56, 56, 84), None),
           Kind("cutoutlaw", "fire", "shooter", 42, 10, .28, "ember_spit heat_wave", "paper_pistol", "Paper Pistol", "claw", (240, 236, 226), None),
           Kind("tomecrab", "earth", "breaker", 66, 10, .2, "ground_slam rock_throw", "bound_cover", "Bound Cover", "shell", (140, 48, 58), None),
           Kind("thousandfold", "neutral", "alpha", 90, 12, .28, "gale sonic_pulse", "thousandth_crane", "Thousandth Crane", "feather", (246, 242, 234), None, "light")],
          [("foldblade", "Foldblade", "sword", "A heavy hit folds it over: long it reaches 1.5 blocks farther, short it strikes 25% faster", ((244, 240, 230), (92, 156, 208), (232, 92, 84)), ""),
           ("calligraph_staff", "Calligraph Staff", "staff", "Its bolts draw a line of ink that hurts everybody on it", ((52, 52, 78), (200, 152, 80), (208, 60, 52)), "")],
          ("origami", "Origami Set", "Light as paper: 30% less fall damage", ((240, 236, 226), (92, 156, 208), (232, 92, 84))),
          ("folded_compass", "Folded Compass", "Shows the way to the next arena for your level while you sneak", ((240, 234, 218), (160, 128, 84), (216, 64, 56))),
          tags="is_ocean"),
    Realm("witchroot_mire", (11, 16), "wet", ("witch_sap", "Witch Sap", (150, 214, 72)),
          (.7, True, "5c6a5a 7c8c74 24301c 0c120a 4c5a34 48562c", ("witch", .0008), "patch_grass_normal patch_dead_bush patch_waterlily patch_sugar_cane_swamp patch_firefly_bush_swamp seagrass_swamp",
           {"fog_start_distance": 12.0, "fog_end_distance": 190.0, "sky_fog_end_distance": 230.0}),
          {"top": "minecraft:mud", "under": "minecraft:mud", "patch": "minecraft:rooted_dirt", "pools": True},
          {"root_hand": ("hand", "dark_oak_wood", "muddy_mangrove_roots", "verdant_froglight", 14, 22, 9), "witch_kettle": ("kettle", "polished_deepslate", "slime_block", "verdant_froglight", 4, 6, 18)},
          [Kind("cauldronkin", "fire", "shooter", 48, 10, .25, "ember_spit spore_cloud", "boiling_lip", "Boiling Lip", "core_dust", (72, 72, 82), None, "fire"),
           Kind("hexhand", "neutral", "stalker", 46, 11, .32, "pounce void_blink", "palm_eye", "Palm Eye", "claw", (108, 86, 74), None),
           Kind("poppetling", "plant", "swarm", 36, 9, .33, "pounce spore_cloud", "pinned_straw", "Pinned Straw", "silk", (222, 194, 114), None),
           Kind("mirecrone", "plant", "disruptor", 50, 9, .22, "spore_cloud root_snare", "leech_braid", "Leech Braid", "sap", (128, 58, 80), None),
           Kind("coventree", "plant", "alpha", 98, 13, .23, "root_snare spore_cloud", "triple_knot", "Triple Knot", "bone", (112, 92, 78), None)],
          [("brewstaff", "Brewstaff", "staff", "Every bolt has another element", ((78, 62, 52), (150, 214, 72), (190, 110, 255)), ""),
           ("grasping_spear", "Grasping Spear", "spear", "A heavy stab pulls enemies to you", ((92, 72, 60), (70, 54, 46), (168, 72, 232)), "")],
          ("hexbound", "Hexbound Set", "Poison lasts only half as long", ((84, 70, 90), (58, 72, 44), (160, 240, 96))),
          ("hex_charm", "Hex Charm", "Poisoned companions leave 50% more essence", ((92, 72, 100), (128, 96, 70), (160, 240, 96)))),
    Realm("antler_forest", (12, 17), "cold", ("antlerwood", "Antlerwood", (196, 172, 132)),
          (-.1, True, "9cb0c4 ccd8e0 3c5c88 101c34 7c8c78 6c8068", ("snowflake", .0006), "", {"fog_end_distance": 380.0}),
          {"top": "minecraft:snow_block", "under": DIRT, "patch": "minecraft:podzol"},
          {"antler_tree": ("antler", "bone_block", "stripped_oak_wood", "ochre_froglight", 12, 20, 2), "antler_king": ("antler", "bone_block", "stripped_dark_oak_wood", "ochre_froglight", 24, 32, 14)},
          [Kind("tinehound", "earth", "charger", 54, 11, .33, "ram pounce", "hooked_tine", "Hooked Tine", "bone", (206, 184, 146), None, "cold"),
           Kind("velvetwight", "neutral", "disruptor", 50, 10, .26, "void_blink sonic_pulse", "blood_velvet", "Blood Velvet", "silk", (128, 54, 58), None, "cold"),
           Kind("runebuck", "lightning", "shooter", 48, 11, .29, "chain_spark lightning_leap", "lit_rune", "Lit Rune", "core_dust", (98, 106, 128), None, "cold"),
           Kind("pinebeard", "plant", "breaker", 74, 12, .2, "ground_slam root_snare", "pine_beard", "Pine Beard", "sap", (62, 112, 78), None, "cold"),
           Kind("hornfather", "earth", "alpha", 104, 14, .25, "ground_slam rock_throw", "kingly_tine", "Kingly Tine", "bone", (222, 206, 172), None, "cold")],
          [("tine_longspear", "Tine Longspear", "spear", "A heavy stab leaves a bleeding wound", ((214, 194, 156), (108, 78, 54), (200, 48, 56)), ""),
           ("velvet_bow", "Velvet Bow", "bow", "Silent: somebody who has not noticed you is confused for 2 seconds and does not know who shot", ((128, 54, 58), (214, 194, 156), (240, 220, 190)), "")],
          ("antlerguard", "Antlerguard Set", "15% more posture", ((132, 104, 78), (206, 184, 146), (240, 192, 96))),
          ("hunt_horn", "Hunt Horn", "Companions 5 levels below you do not dare to attack first", ((222, 204, 168), (120, 84, 54), (240, 192, 96)))),
    Realm("kiln_barrens", (14, 18), "warm", ("kiln_clay", "Kiln Clay", (196, 104, 66)),
          (1.6, False, "e0a878 e8bc94 6c8c80 243c38 b89850 a08444", ("ash", .004), "patch_dry_grass_badlands patch_dead_bush_badlands", {"fog_end_distance": 420.0}),
          {"top": "minecraft:terracotta", "under": "minecraft:terracotta", "patch": "minecraft:packed_mud"},
          {"great_kiln": ("kiln", "bricks", "mud_bricks", "shroomlight", 5, 8, 12), "giant_urn": ("urn", "terracotta", "black_terracotta", "white_terracotta", 9, 14, 28)},
          [Kind("urnborn", "earth", "stalker", 54, 12, .32, "pounce rock_throw", "painted_shard", "Painted Shard", "core_dust", (184, 100, 60), None),
           Kind("bellowsaur", "fire", "shooter", 56, 11, .25, "ember_spit heat_wave", "bellows_lung", "Bellows Lung", "hide", (168, 74, 48), None, "fire"),
           Kind("glazeguard", "earth", "breaker", 78, 12, .2, "ground_slam rock_throw", "glazed_plate", "Glazed Plate", "shell", (88, 184, 168), None),
           Kind("cindercherub", "fire", "flyer", 48, 11, .32, "ember_spit heat_wave", "oven_wing", "Oven Wing", "feather", (124, 116, 120), None, "fire"),
           Kind("motherkiln", "fire", "alpha", 112, 14, .2, "heat_wave ground_slam", "kiln_core", "Kiln Core", "core_dust", (156, 84, 56), None, "fire light")],
          [("kilnfire_sword", "Kilnfire Sword", "sword", "A heavy hit leaves embers on the ground that burn enemies for 3 seconds", ((212, 116, 72), (92, 56, 44), (255, 160, 48)), ""),
           ("bellows_staff", "Bellows Staff", "staff", "Blows a jet of flame while you charge it", ((140, 96, 56), (196, 144, 96), (255, 140, 40)), "")],
          ("terracotta", "Terracotta Set", "Hot ground and fires you stand in do not burn you", ((168, 88, 60), (192, 112, 80), (120, 212, 196))),
          ("potters_ring", "Potter's Ring", "Reinforcing costs one essence less", ((208, 124, 80), (140, 72, 46), (255, 176, 64))),
          {"glazed_shield": ("Glazed Shield", "kite", 2, "Fire does only half the damage while you block", ((88, 184, 168), (40, 112, 108), (232, 184, 80)),
                             lambda x, y: "G" if abs(abs(x) + abs(y) - 3) < .8 or abs(x) + abs(y) < 1 else None)},
          boss="cindrak"),
    Realm("mirage_sea", (15, 21), "warm", ("mirage_glass", "Mirage Glass", (150, 222, 214)),
          (2.0, False, "f4cc9c f8e0b8 58c0c0 1c5058 d0b868 b89c54", ("white_ash", .001), "patch_dead_bush_2", {"fog_start_distance": 40.0, "fog_end_distance": 360.0}),
          {"top": "minecraft:sand", "under": "minecraft:sandstone", "patch": "minecraft:smooth_sandstone"},
          {"sand_wave": ("wave", "smooth_sandstone", "sandstone", "chiseled_sandstone", 8, 13, 5), "glass_ship": ("ship", "light_blue_stained_glass", "white_stained_glass", "sea_lantern", 13, 15, 16)},
          [Kind("duneleviathan", "earth", "charger", 74, 12, .27, "ram ground_slam", "sand_baleen", "Sand Baleen", "bone", (216, 176, 112), None),
           Kind("fatamorgana", "neutral", "disruptor", 54, 11, .26, "void_blink sonic_pulse", "shimmer_veil", "Shimmer Veil", "silk", (232, 156, 132), None, "light"),
           Kind("glasscorpion", "fire", "stalker", 58, 13, .33, "pounce ember_spit", "glass_stinger", "Glass Stinger", "shell", (168, 220, 212), None, "fire"),
           Kind("sailjinn", "lightning", "flyer", 54, 12, .31, "chain_spark gale", "djinn_sail", "Djinn Sail", "silk", (76, 132, 200), None),
           Kind("sphinxling", "neutral", "alpha", 118, 15, .27, "sonic_pulse void_blink", "riddle_face", "Riddle Face", "hide", (224, 180, 104), None)],
          [("dunebreaker", "Dunebreaker", "spear", "You duck under blows while you lunge with a heavy stab", ((236, 204, 140), (140, 108, 64), (150, 222, 214)), ""),
           ("mirage_bow", "Mirage Bow", "bow", "Every arrow has a phantom beside it that does 40% of the damage", ((232, 176, 132), (150, 222, 214), (255, 240, 220)), "")],
          ("mirage", "Mirage Set", "You are invisible for 1.5 seconds after a dodge", ((224, 188, 132), (150, 222, 214), (232, 128, 112))),
          ("oasis_eye", "Oasis Eye", "Second Wind heals 25% more", ((88, 192, 192), (208, 168, 88), (120, 210, 96)))),
    Realm("kite_highlands", (16, 20), "mountain", ("sky_thread", "Sky Thread", (214, 232, 248)),
          (.4, True, "7cb8f4 d4e8f8 4c98d0 14304c 88c060 78ac54", ("white_ash", .0004), "patch_tall_grass_2 patch_grass_meadow", {"fog_end_distance": 700.0}),
          {"top": GRASS, "under": DIRT, "patch": "minecraft:stone"},
          {"kite_rock": ("kite", "stone", "grass_block", "oak_fence", 18, 28, 4), "great_pinwheel": ("pinwheel", "red_wool", "white_wool", "yellow_wool", 13, 19, 14)},
          [Kind("tetherghast", "neutral", "flyer", 54, 12, .27, "sonic_pulse void_blink", "cut_tether", "Cut Tether", "silk", (228, 232, 244), None, "light"),
           Kind("galeharpy", "lightning", "shooter", 56, 12, .31, "chain_spark gale", "pinwheel_plume", "Pinwheel Plume", "feather", (76, 124, 192), None),
           Kind("stonekite", "earth", "charger", 72, 13, .3, "ram rock_throw", "kite_rock_chip", "Kite Rock", "shell", (156, 154, 144), None),
           Kind("cloudshepherd", "water", "disruptor", 62, 11, .24, "water_jet gale", "cloud_crook", "Cloud Crook", "hide", (140, 156, 196), None),
           Kind("vanelord", "lightning", "alpha", 118, 15, .29, "lightning_leap static_burst", "storm_vane", "Storm Vane", "feather", (196, 120, 72), None)],
          [("tether_spear", "Tether Spear", "spear", "A heavy stab throws it 14 blocks far, then the cord brings it back", ((206, 214, 226), (110, 84, 60), (232, 92, 80)), ""),
           ("galebow", "Galebow", "bow", "Its arrows fly straight and never drop", ((92, 140, 204), (240, 240, 248), (240, 200, 80)), "")],
          ("skybound", "Skybound Set", "50% less fall damage", ((108, 148, 204), (226, 234, 246), (240, 192, 80))),
          ("wind_knot", "Wind Knot", "Your Double Jump goes 40% higher", ((214, 232, 248), (120, 164, 220), (232, 92, 80)))),
    Realm("rootlight_caverns", (17, 22), "cave", ("root_light", "Root Light", (255, 206, 104)),
          (.6, True, "7ca4c0 40342c 50a088 142c28 88a050 789048", ("falling_spore_blossom", .002), "lush_caves_ceiling_vegetation", {}),
          {"top": "minecraft:rooted_dirt", "under": "minecraft:packed_mud", "patch": "minecraft:moss_block", "ceiling": "minecraft:rooted_dirt", "cave": True},
          {"root_vein": ("vein", "mangrove_roots", "muddy_mangrove_roots", "ochre_froglight", 9, 15, -30), "root_pillar": ("root_pillar", "oak_wood", "muddy_mangrove_roots", "ochre_froglight", 8, 20, -16),
           "heart_bulb": ("bulb", "mangrove_roots", "red_terracotta", "shroomlight", 3, 4, -4)},
          [Kind("veincrawler", "plant", "stalker", 64, 13, .32, "pounce root_snare", "vein_segment", "Vein Segment", "shell", (108, 80, 64), None, "light"),
           Kind("glowgnome", "lightning", "swarm", 46, 11, .32, "chain_spark pounce", "crystal_cap", "Crystal Cap", "core_dust", (96, 200, 220), None, "light"),
           Kind("spelunkhag", "earth", "disruptor", 62, 12, .23, "rock_throw sonic_pulse", "stone_curl", "Stone Curl", "bone", (148, 132, 116), None),
           Kind("mycelord", "plant", "breaker", 88, 14, .21, "ground_slam spore_cloud", "bright_weave", "Bright Weave", "sap", (76, 116, 128), None, "light"),
           Kind("heartroot", "plant", "alpha", 126, 16, .27, "root_snare ground_slam", "pulsing_root", "Pulsing Root", "sap", (180, 60, 72), None, "light")],
          [("rootpiercer", "Rootpiercer", "spear", "Every third stab roots the enemy to the spot for a second", ((140, 108, 84), (92, 66, 52), (255, 206, 104)), ""),
           ("gleamrod", "Gleamrod", "staff", "Its bolts split into three small ones where they hit", ((92, 66, 52), (104, 224, 240), (208, 255, 255)), "")],
          ("rootlight", "Rootlight Set", "You see in the dark", ((96, 72, 58), (128, 104, 80), (255, 206, 104))),
          ("glowvein_pin", "Glowvein Pin", "You are healed 12% more", ((255, 206, 104), (108, 80, 64), (216, 76, 88)))),
    Realm("dream_meadow", (19, 23), "temperate", ("dream_wool", "Dream Wool", (222, 204, 244)),
          (.6, True, "d8b8f0 f4dcf0 8cc4f0 4a5aa0 a8d4b0 c8b0e8", ("end_rod", .0004), "patch_tall_grass_2 patch_grass_plain flower_cherry", {}),
          {"top": GRASS, "under": DIRT, "patch": "minecraft:pale_moss_block"},
          {"sleeping_giant": ("sleeper", "pink_wool", "light_blue_wool", "pearlescent_froglight", 11, 14, 11), "dream_cloud": ("cloud", "white_wool", "pink_wool", "pearlescent_froglight", 5, 8, 10)},
          [Kind("lullalamb", "neutral", "disruptor", 68, 13, .25, "sonic_pulse spore_cloud", "lullaby_fleece", "Lullaby Fleece", "hide", (228, 212, 246), None),
           Kind("teddygeist", "neutral", "breaker", 92, 15, .2, "ground_slam ram", "lit_stitching", "Lit Stitching", "silk", (172, 124, 86), None),
           Kind("pillowisp", "water", "flyer", 62, 13, .3, "gale water_jet", "dream_down", "Dream Down", "feather", (200, 222, 248), None, "light"),
           Kind("marionyx", "lightning", "charger", 72, 14, .33, "ram lightning_leap", "puppet_string", "Puppet String", "silk", (100, 82, 142), None),
           Kind("nightmarezzo", "neutral", "alpha", 122, 17, .27, "sonic_pulse void_blink", "music_box", "Music Box", "core_dust", (126, 62, 94), None)],
          [("slumber_staff", "Slumber Staff", "staff", "Every fifth hit puts an enemy to sleep for 3 seconds", ((228, 212, 246), (120, 96, 168), (255, 228, 156)), ""),
           ("stitchblade", "Stitchblade", "sword", "A victory closes your own wounds: 8% of your health", ((172, 124, 86), (200, 76, 100), (255, 240, 150)), "")],
          ("dreamer", "Dreamer Set", "Nothing makes you sleepy or dizzy: no slowness, nausea, blindness or darkness", ((206, 186, 236), (108, 124, 200), (255, 228, 156))),
          ("dreamcatcher", "Dreamcatcher", "Your focus slowly fills on its own", ((240, 230, 250), (150, 110, 80), (140, 180, 255))),
          boss="mycelia"),
    Realm("gravewood", (20, 25), "temperate", ("grave_bark", "Grave Bark", (116, 110, 108)),
          (.6, True, "6a6a7c 8a8c98 3a4858 141a24 5c6a58 6a6450", ("ash", .003), "patch_grass_forest patch_leaf_litter", {"fog_start_distance": 16.0, "fog_end_distance": 230.0, "sky_fog_end_distance": 280.0}),
          {"top": "minecraft:podzol", "under": DIRT, "patch": "minecraft:coarse_dirt"},
          {"door_tree": ("door_tree", "dark_oak_wood", "spruce_planks", "soul_lantern[hanging=true]", 16, 26, 4), "giant_grave": ("grave", "stone_bricks", "mossy_stone_bricks", "soul_lantern", 9, 15, 13)},
          [Kind("doorwraith", "neutral", "stalker", 70, 15, .27, "void_blink pounce", "cold_doorknob", "Cold Doorknob", "bone", (208, 170, 84), None),
           Kind("ravenscribe", "neutral", "shooter", 66, 14, .29, "sonic_pulse gale", "obituary_quill", "Obituary Quill", "feather", (66, 64, 92), None),
           Kind("mournoak", "plant", "breaker", 100, 15, .19, "ground_slam root_snare", "mourning_veil", "Mourning Veil", "sap", (70, 66, 88), None),
           Kind("lichenknight", "earth", "charger", 80, 15, .29, "ram rock_throw", "lichen_mail", "Lichen Mail", "bone", (128, 134, 142), None),
           Kind("sexton", "neutral", "alpha", 130, 18, .26, "ground_slam void_blink", "sextons_light", "Sexton's Light", "bone", (80, 80, 94), None)],
          [("threshold_blade", "Threshold Blade", "sword", "Hits from behind deal 30% more damage", ((152, 164, 160), (108, 78, 54), (216, 176, 80)), ""),
           ("raven_bow", "Raven Bow", "bow", "A heavy shot marks an enemy, and your arrows fly to those who are marked", ((58, 56, 78), (184, 144, 72), (208, 56, 72)), "")],
          ("gravewood", "Gravewood Set", "You sneak two thirds faster", ((78, 72, 84), (108, 100, 94), (184, 216, 232))),
          ("raven_eye", "Raven Eye", "Shows you enemies through walls", ((92, 90, 116), (120, 120, 134), (255, 224, 96)))),
    Realm("idol_jungle", (21, 27), "wet", ("idol_jade", "Idol Jade", (92, 200, 150)),
          (.95, True, "78b8a0 a8d0b0 2a9c8c 0c3c3a 3cae3c 2c9a34", ("firefly", .001), "patch_grass_jungle patch_firefly_bush_near_water vines patch_melon", {}),
          {"top": GRASS, "under": DIRT, "patch": "minecraft:moss_block"},
          {"jungle_giant": ("tree", "jungle_wood", "jungle_leaves[persistent=true]", "verdant_froglight", 16, 30, -1), "buried_idol": ("idol", "mossy_stone_bricks", "moss_block", "verdant_froglight", 9, 14, 11),
           "head_totem": ("totem", "stone_bricks", "chiseled_stone_bricks", "verdant_froglight", 3, 5, 12)},
          [Kind("totemtrio", "earth", "shooter", 74, 15, .22, "rock_throw ember_spit water_jet", "spitting_head", "Spitting Head", "core_dust", (152, 142, 120), None),
           Kind("quetzaling", "lightning", "flyer", 72, 15, .31, "lightning_leap gale", "jade_beak", "Jade Beak", "feather", (116, 214, 162), None, "light"),
           Kind("vinepriest", "plant", "disruptor", 76, 14, .23, "root_snare spore_cloud", "gilded_mask", "Gilded Mask", "sap", (232, 184, 64), None),
           Kind("panthergeist", "neutral", "stalker", 78, 16, .35, "pounce void_blink", "war_paint", "War Paint", "hide", (98, 88, 84), None),
           Kind("sunken_idol", "earth", "alpha", 142, 19, .22, "ground_slam rock_throw", "idol_heart", "Idol Heart", "core_dust", (124, 130, 112), None)],
          [("totem_staff", "Totem Staff", "staff", "Shoots three bolts of different elements at once", ((152, 142, 120), (216, 92, 56), (112, 224, 255)), ""),
           ("plumed_spear", "Plumed Spear", "spear", "In the air its lunge goes where you look and catches your fall", ((116, 214, 162), (216, 76, 80), (240, 192, 64)), "")],
          ("jade", "Jade Set", "Abilities of enemies deal 10% less damage", ((76, 176, 128), (124, 130, 112), (232, 184, 64))),
          ("idol_bead", "Idol Bead", "Enemies you have knocked off balance stay down a second longer", ((108, 212, 160), (124, 108, 76), (28, 76, 56)))),
    Realm("bubble_marsh", (22, 26), "wet", ("bubble_skin", "Bubble Skin", (164, 220, 244)),
          (.8, True, "9cd8e4 c8ecec 3cb4a8 14504c 6cb47c 80bc6c", ("bubble_pop", .003), "patch_grass_normal patch_waterlily patch_sugar_cane_swamp patch_firefly_bush_swamp seagrass_swamp", {}),
          {"top": GRASS, "under": "minecraft:mud", "patch": "minecraft:mud", "pools": True},
          {"land_bubble": ("bubble", "light_blue_stained_glass", "white_stained_glass", "sea_lantern", 5, 9, 12), "marsh_foam": ("foam", "light_blue_stained_glass", "pink_stained_glass", "sea_lantern", 3, 5, 9)},
          [Kind("bubblebard", "water", "disruptor", 76, 14, .24, "sonic_pulse water_jet", "song_bubble", "Song Bubble", "core_dust", (140, 208, 240), None),
           Kind("popgoblin", "fire", "swarm", 58, 13, .34, "ember_spit heat_wave", "swamp_gas", "Swamp Gas", "claw", (190, 214, 84), None),
           Kind("snailcastle", "earth", "breaker", 118, 16, .17, "ground_slam rock_throw", "tower_shell", "Tower Shell", "shell", (160, 166, 176), None),
           Kind("mirrornewt", "water", "stalker", 78, 16, .33, "pounce tidal_wave", "soap_skin", "Soap Skin", "hide", (178, 212, 240), None),
           Kind("worldinabottle", "neutral", "alpha", 146, 19, .25, "gale heat_wave", "tiny_world", "Tiny World", "core_dust", (150, 206, 238), None, "light")],
          [("bubble_wand", "Bubble Wand", "staff", "Its bolts lock an enemy in a bubble for a moment, each one once in 6 seconds", ((164, 220, 244), (76, 156, 140), (248, 184, 228)), ""),
           ("popping_bow", "Popping Bow", "bow", "Its arrows burst where they land", ((168, 184, 76), (108, 72, 56), (255, 200, 90)), "")],
          ("bubbleguard", "Bubbleguard Set", "A bubble catches a hit every 20 seconds", ((132, 196, 228), (72, 148, 136), (248, 200, 236))),
          ("bubble_ring", "Bubble Ring", "Skills cost 5% less focus", ((150, 214, 240), (222, 180, 92), (248, 184, 228))),
          {"castle_gate": ("Castle Gate", "tower", 2, "Protects everybody within 5 blocks behind you", ((156, 162, 172), (92, 60, 32), (224, 72, 76)),
                           lambda x, y: "d" if abs(x) < 2.6 and y > -1 and int(x + 20) % 2 else "G" if abs(x) < 2.6 and abs(y + 3) < .8 else "h" if y < -4.4 and int(x + 20) % 3 else None)}),
    Realm("mirror_lakes", (24, 28), "temperate", ("mirror_shard", "Mirror Shard", (176, 216, 236)),
          (.6, True, "a8d0ec d4ecf8 7cc4e8 28587c 84c8a8 9cd4c0", ("white_ash", .0005), "patch_grass_plain flower_meadow", {"fog_end_distance": 420.0}),
          {"top": GRASS, "under": DIRT, "patch": "minecraft:calcite"},
          {"mirror_lake": ("lake", "birch_wood", "azalea_leaves[persistent=true]", "sea_lantern", 10, 14, 7), "mirror_tree": ("tree", "birch_wood", "azalea_leaves[persistent=true]", "sea_lantern", 11, 18, 1),
           "standing_mirror": ("mirror", "iron_block", "light_blue_stained_glass", "sea_lantern", 7, 13, 14)},
          [Kind("reflectra", "neutral", "disruptor", 82, 16, .26, "void_blink sonic_pulse", "stolen_face", "Stolen Face", "core_dust", (228, 196, 156), None, "light"),
           Kind("prismhart", "lightning", "shooter", 80, 17, .3, "chain_spark static_burst", "prism_antler", "Prism Antler", "bone", (190, 228, 244), None),
           Kind("undertwin", "water", "stalker", 84, 17, .33, "pounce tidal_wave", "still_shadow", "Still Shadow", "silk", (44, 84, 112), None),
           Kind("silverknight", "earth", "charger", 98, 18, .28, "ram ground_slam", "quicksilver", "Quicksilver", "shell", (180, 188, 200), None),
           Kind("narcissara", "water", "alpha", 154, 20, .25, "tidal_wave water_jet", "vain_crown", "Vain Crown", "feather", (240, 200, 88), None, "light gills")],
          [("mirrorblade", "Mirrorblade", "sword", "A mirror image repeats the hit that ends a combo with half its strength", ((196, 228, 244), (120, 136, 156), (120, 200, 232)), ""),
           ("prism_bow", "Prism Bow", "bow", "A fully drawn shot splits into light that hits two more enemies", ((190, 228, 244), (176, 112, 255), (255, 176, 64)), "")],
          ("reflection", "Reflection Set", "Every tenth projectile glances off", ((180, 204, 220), (232, 244, 250), (120, 200, 232))),
          ("hand_mirror", "Hand Mirror", "A hit with another element than the last gives 10 focus, at most every 2 seconds", ((184, 224, 244), (192, 204, 216), (240, 200, 88))),
          boss="prismara"),
    Realm("aurora_shelf", (26, 31), "cold", ("frozen_aurora", "Frozen Aurora", (88, 232, 176)),
          (-.6, True, "5c70b0 a8c8e8 4c78c8 182c60 88b0b0 7ca4a8", ("end_rod", .0008), "", {"fog_end_distance": 360.0}),
          {"top": "minecraft:snow_block", "under": "minecraft:packed_ice", "patch": "minecraft:packed_ice"},
          {"aurora_curtain": ("curtain", "lime_stained_glass", "purple_stained_glass", "pearlescent_froglight", 16, 26, 7), "aurora_spire": ("spire", "packed_ice", "blue_ice", "sea_lantern", 10, 20, 5),
           "frozen_giant": ("block", "blue_ice", "deepslate", "sea_lantern", 5, 8, 18)},
          [Kind("curtainwraith", "lightning", "disruptor", 86, 17, .26, "static_burst chain_spark", "aurora_drape", "Aurora Drape", "silk", (88, 232, 168), None, "cold light"),
           Kind("icevalkyr", "water", "flyer", 88, 18, .31, "frost_breath gale", "valkyr_plume", "Valkyr Plume", "feather", (184, 224, 244), None, "cold light"),
           Kind("glimmerseal", "water", "charger", 104, 18, .27, "ram frost_breath", "star_blubber", "Star Blubber", "hide", (60, 76, 132), None, "cold gills"),
           Kind("runeglacier", "earth", "breaker", 132, 19, .19, "ground_slam frost_breath", "trapped_rune", "Trapped Rune", "core_dust", (140, 196, 228), None, "cold"),
           Kind("borealis", "lightning", "alpha", 166, 21, .29, "lightning_leap chain_spark", "boreal_tail", "Boreal Tail", "hide", (80, 208, 232), None, "cold")],
          [("aurora_staff", "Aurora Staff", "staff", "Its bolts change their element while they fly", ((200, 232, 248), (88, 232, 168), (168, 104, 240)), ""),
           ("valkyr_lance", "Valkyr Lance", "spear", "A heavy stab freezes, and frozen enemies shatter at the next hit", ((184, 224, 244), (232, 208, 136), (92, 152, 192)), "")],
          ("aurora", "Aurora Set", "Every tenth bolt of a companion flies back", ((64, 92, 156), (88, 232, 168), (184, 104, 240))),
          ("northern_tiara", "Northern Tiara", "Ice of your skills lasts 2 seconds longer", ((184, 224, 244), (200, 208, 224), (88, 232, 168))),
          {"runeblock": ("Runeblock", "kite", 3, "Slows whoever hits it", ((140, 196, 228), (92, 100, 116), (96, 232, 255)),
                         lambda x, y: "G" if abs(x) < .8 and abs(y) < 3.6 or abs(y + 1 - abs(x)) < .8 and abs(x) < 3 else "h" if x + y < -5 else None)}),
    Realm("saffron_mesas", (28, 34), "warm", ("saffron_stone", "Saffron Stone", (240, 172, 48)),
          (1.4, False, "f0b468 f8dca8 40b0a8 145050 d8b050 c8a040", ("white_ash", .0012), "patch_dead_bush patch_cactus_desert", {}),
          {"top": "minecraft:red_sand", "under": "minecraft:orange_terracotta", "patch": "minecraft:yellow_terracotta"},
          {"saffron_mesa": ("mesa", "yellow_terracotta", "orange_terracotta", "ochre_froglight", 10, 22, 6), "dye_river": ("dye", "terracotta", "red_terracotta", "shroomlight", 2, 3, 5),
           "bone_stack": ("skulls", "bone_block", "black_terracotta", "shroomlight", 3, 5, 22)},
          [Kind("dyedervish", "fire", "charger", 96, 19, .34, "ram heat_wave", "whirling_dye", "Whirling Dye", "silk", (240, 160, 32), None, "fire"),
           Kind("vulturoyal", "neutral", "flyer", 92, 19, .3, "gale sonic_pulse", "royal_pinion", "Royal Pinion", "feather", (84, 66, 72), None),
           Kind("stackskull", "earth", "breaker", 140, 20, .2, "ground_slam rock_throw", "top_skull", "Top Skull", "bone", (224, 212, 184), None),
           Kind("spicewyrm", "fire", "disruptor", 98, 19, .27, "ember_spit heat_wave", "spice_gland", "Spice Gland", "hide", (212, 104, 44), None, "fire"),
           Kind("caravanghost", "neutral", "alpha", 176, 22, .27, "void_blink sonic_pulse", "lost_ledger", "Lost Ledger", "bone", (124, 82, 52), None, "light")],
          [("dervish_sword", "Dervish Sword", "sword", "A combo ends in a spin that hits everybody around you", ((240, 184, 56), (156, 60, 40), (48, 152, 176)), ""),
           ("vulture_bow", "Vulture Bow", "bow", "20% more damage to enemies below half their health", ((84, 66, 72), (168, 32, 56), (244, 196, 64)), "")],
          ("saffron", "Saffron Set", "The less health you have, the less damage you take, up to 20%", ((224, 140, 40), (168, 60, 40), (48, 152, 176))),
          ("gilded_coin", "Gilded Coin", "Villages pay 15% more emeralds", ((244, 196, 72), (176, 124, 40), (216, 64, 56)))),
    Realm("giants_garden", (29, 33), "temperate", ("giant_fiber", "Giant Fiber", (124, 168, 76)),
          (.8, True, "8cc8f0 d0ecf4 48a8d8 184c70 6cc048 58b03c", ("happy_villager", .0004), "patch_tall_grass_2 flower_default patch_grass_plain", {}),
          {"top": GRASS, "under": DIRT, "patch": "minecraft:coarse_dirt"},
          {"giant_carrot": ("carrot", "orange_concrete", "azalea_leaves[persistent=true]", "shroomlight", 9, 15, 7), "giant_pumpkin": ("gourd", "pumpkin", "stripped_oak_wood", "jack_o_lantern", 6, 9, 9),
           "giant_grass": ("blades", "lime_concrete", "green_concrete", "verdant_froglight", 10, 20, 2), "lost_tool": ("tool", "iron_block", "stripped_oak_wood", "redstone_block", 14, 20, 18)},
          [Kind("aphidlancer", "plant", "charger", 100, 20, .32, "ram pounce", "lancer_pennant", "Lancer Pennant", "claw", (196, 72, 88), None),
           Kind("weedtyrant", "plant", "disruptor", 102, 19, .24, "root_snare spore_cloud", "tyrant_mane", "Tyrant Mane", "sap", (255, 208, 56), None),
           Kind("pumpqueen", "fire", "shooter", 98, 21, .22, "ember_spit heat_wave", "ember_pip", "Ember Pip", "sap", (255, 200, 88), None, "fire"),
           Kind("snailmason", "earth", "breaker", 150, 21, .17, "ground_slam rock_throw", "garden_brick", "Garden Brick", "shell", (176, 96, 76), None),
           Kind("scarecolossus", "plant", "alpha", 188, 23, .25, "spore_cloud root_snare", "crowstuffed_heart", "Crowstuffed Heart", "feather", (152, 108, 76), None)],
          [("needle_spear", "Needle Spear", "spear", "A stab goes through and hits two more enemies in a row", ((216, 224, 232), (196, 72, 88), (124, 168, 76)), ""),
           ("tyrant_sword", "Tyrant Sword", "sword", "A victory gives 15% more damage for 8 seconds", ((255, 208, 56), (92, 156, 60), (108, 60, 40)), "")],
          ("garden", "Garden Set", "Blocking costs 20% less posture", ((108, 164, 68), (200, 120, 56), (255, 216, 96))),
          ("giants_thimble", "Giant's Thimble", "4 more hearts", ((188, 196, 208), (232, 192, 80), (124, 168, 76))),
          boss="ossuron"),
    Realm("cloudstep_peaks", (30, 35), "mountain", ("cloud_stone", "Cloud Stone", (212, 224, 244)),
          (.4, True, "78b4f4 e4f0fc 60b0e0 204c78 7cc08c 68b078", ("cloud", .0006), "patch_grass_plain flower_meadow", {}),
          {"top": GRASS, "under": "minecraft:stone", "patch": "minecraft:calcite"},
          {"cloud_steps": ("steps", "white_wool", "light_gray_wool", "pearlescent_froglight", 14, 26, 4), "cloud_pavilion": ("pavilion", "stripped_warped_stem", "dark_prismarine", "sea_lantern", 7, 10, 14),
           "cloud_needle": ("spire", "calcite", "moss_block", "pearlescent_froglight", 14, 26, 7)},
          [Kind("nimbusmonk", "lightning", "charger", 104, 21, .34, "lightning_leap chain_spark", "nimbus_bead", "Nimbus Bead", "core_dust", (152, 168, 200), None),
           Kind("skyscale", "water", "flyer", 102, 20, .31, "water_jet gale", "sky_scale", "Sky Scale", "hide", (108, 184, 216), None, "gills"),
           Kind("peakoracle", "neutral", "disruptor", 108, 20, .2, "sonic_pulse void_blink", "oracle_moss", "Oracle Moss", "core_dust", (108, 156, 80), None, "light"),
           Kind("stairgolem", "earth", "breaker", 156, 22, .18, "ground_slam rock_throw", "loose_step", "Loose Step", "shell", (196, 190, 176), None),
           Kind("jadegryph", "lightning", "alpha", 194, 24, .31, "gale lightning_leap", "gryph_talon", "Gryph Talon", "feather", (232, 192, 80), None)],
          [("nimbus_pole", "Nimbus Pole", "spear", "Grows for a heavy stab, which reaches 3 blocks farther", ((176, 56, 40), (240, 200, 72), (152, 168, 200)), ""),
           ("skybow", "Skybow", "bow", "The farther the shot the more damage, up to 40% from 40 blocks away", ((108, 184, 216), (240, 160, 176), (232, 240, 250)), "")],
          ("cloudstep", "Cloudstep Set", "Wall runs last 2 seconds longer", ((220, 230, 244), (120, 172, 224), (76, 172, 132))),
          ("summit_medal", "Summit Medal", "10% more damage to enemies below you", ((232, 192, 80), (120, 172, 224), (240, 244, 252)))),
    Realm("abyss_gardens", (31, 37), "sea", ("abyss_bloom", "Abyss Bloom", (88, 128, 224)),
          (.5, True, "6c94c8 a4c4dc 1c5c9c 041830 58a878 4c9c70", ("glow", .0012), "seagrass_deep kelp_warm", {"water_fog_end_distance": 110.0}),
          {"top": "minecraft:mud", "under": "minecraft:clay", "patch": "minecraft:moss_block", "sea": True},
          {"garden_bed": ("bed", "prismarine_bricks", "moss_block", "sea_lantern", 7, 11, 5), "jelly_lamp": ("jelly", "light_blue_stained_glass", "magenta_stained_glass", "sea_lantern", 5, 8, 6),
           "abyss_flower": ("bloom", "warped_wart_block", "purple_stained_glass", "sea_lantern", 9, 16, 3)},
          [Kind("anemoknight", "water", "breaker", 160, 22, .19, "ground_slam tidal_wave", "stinging_crest", "Stinging Crest", "shell", (240, 120, 152), None, "gills"),
           Kind("lanternbride", "neutral", "stalker", 106, 21, .32, "void_blink sonic_pulse", "glowing_veil", "Glowing Veil", "silk", (168, 200, 248), None, "light gills"),
           Kind("hydrocherub", "water", "swarm", 72, 16, .33, "water_jet pounce", "wet_halo", "Wet Halo", "feather", (255, 224, 112), None, "light gills"),
           Kind("trenchwyrm", "earth", "charger", 118, 22, .3, "ram ground_slam", "third_jaw", "Third Jaw", "bone", (124, 108, 144), None, "gills"),
           Kind("gardenmaw", "water", "alpha", 202, 25, .23, "tidal_wave water_jet", "garden_lure", "Garden Lure", "sap", (68, 112, 124), None, "light gills")],
          [("coral_saber", "Coral Saber", "sword", "The hit that ends a combo poisons", ((240, 140, 112), (216, 200, 176), (92, 140, 152)), ""),
           ("bridal_staff", "Bridal Staff", "staff", "Its bolts circle around you first and then fly where you look, with 15% more damage", ((168, 200, 248), (72, 88, 124), (136, 240, 255)), "")],
          ("abyssal", "Abyssal Set", "You can breathe under water", ((52, 88, 120), (240, 140, 112), (136, 240, 255))),
          ("abyss_lure", "Abyss Lure", "Alphas appear more than twice as often around you", ((68, 112, 124), (144, 255, 240), (240, 136, 192)))),
    Realm("sunken_library", (34, 38), "sea", ("wet_codex", "Wet Codex", (72, 124, 148)),
          (.6, True, "84a8b8 b8ccc8 2c7c84 0c3038 7ca878 6c9c6c", ("enchant", .003), "seagrass_deep kelp_warm", {"water_fog_end_distance": 120.0}),
          {"top": "minecraft:packed_mud", "under": "minecraft:dripstone_block", "patch": "minecraft:mossy_cobblestone", "sea": True},
          {"shelf_reef": ("shelves", "dark_oak_planks", "chiseled_bookshelf", "sea_lantern", 9, 16, 3), "open_tome": ("tome", "red_terracotta", "smooth_quartz", "ochre_froglight", 8, 12, 7),
           "scroll_pillar": ("scroll", "bone_block", "gold_block", "sea_lantern", 10, 18, 7)},
          [Kind("quillfish", "water", "shooter", 112, 23, .28, "water_jet static_burst", "inked_quill", "Inked Quill", "feather", (240, 244, 252), None, "gills"),
           Kind("folioray", "neutral", "flyer", 108, 22, .31, "gale sonic_pulse", "winged_page", "Winged Page", "silk", (240, 228, 196), None, "gills"),
           Kind("drowned_scholar", "neutral", "disruptor", 116, 22, .23, "void_blink sonic_pulse", "fishbowl_glass", "Fishbowl Glass", "core_dust", (168, 224, 236), None, "gills"),
           Kind("shelfcrab", "earth", "breaker", 172, 24, .18, "rock_throw ground_slam", "heavy_volume", "Heavy Volume", "shell", (108, 64, 144), None, "gills"),
           Kind("archivist_eel", "water", "alpha", 214, 26, .28, "tidal_wave water_jet", "forbidden_scroll", "Forbidden Scroll", "silk", (232, 216, 176), None, "light gills")],
          [("quillbow", "Quillbow", "bow", "Its arrows stick and explode a second later", ((240, 244, 252), (40, 60, 108), (184, 52, 68)), ""),
           ("tome_staff", "Tome Staff", "staff", "A charged bolt repeats your last skill with half its strength, at most every 6 seconds", ((124, 52, 64), (240, 228, 196), (232, 192, 80)), "")],
          ("archivist", "Archivist Set", "Your skills deal 10% more damage", ((44, 72, 84), (200, 168, 80), (168, 224, 236))),
          ("royal_seal", "Royal Seal", "5% more damage to bosses", ((184, 44, 60), (232, 192, 80), (124, 28, 44))),
          {"volume_shield": ("Volume Shield", "tower", 3, "Each projectile it stops gives 5 focus", ((108, 64, 144), (84, 56, 40), (232, 192, 80)),
                             lambda x, y: "G" if abs(abs(x) - 3.6) < .6 or abs(x) + abs(y) < 2.4 else "h" if x + y < -5 else None)},
          boss="karkathel"),
    Realm("ember_orchard", (35, 40), "warm", ("ember_fruit", "Ember Fruit", (255, 124, 40)),
          (1.8, False, "a85038 e09058 b04c28 401410 8c5c34 a0441c", ("ash", .004), "patch_dead_bush", {"fog_end_distance": 340.0}),
          {"top": "minecraft:coarse_dirt", "under": "minecraft:smooth_basalt", "patch": "minecraft:blackstone"},
          {"ember_tree": ("orchard", "polished_basalt", "red_terracotta", "shroomlight", 9, 14, 1), "ember_elder": ("orchard", "polished_basalt", "orange_terracotta", "shroomlight", 17, 24, 8),
           "fruit_heap": ("heap", "smooth_basalt", "red_nether_bricks", "shroomlight", 4, 6, 10)},
          [Kind("coalreaper", "fire", "charger", 118, 24, .33, "ram ember_spit", "hot_sickle", "Hot Sickle", "claw", (255, 140, 40), None, "fire"),
           Kind("phoenling", "fire", "flyer", 110, 23, .31, "ember_spit gale", "rebirth_down", "Rebirth Down", "feather", (255, 180, 80), None, "fire light"),
           Kind("smokedryad", "neutral", "disruptor", 120, 23, .24, "spore_cloud void_blink", "smoke_bark", "Smoke Bark", "sap", (112, 88, 72), None, "fire"),
           Kind("cinderbull", "fire", "breaker", 178, 25, .22, "ram heat_wave", "furnace_rib", "Furnace Rib", "bone", (216, 200, 168), None, "fire"),
           Kind("orchardking", "fire", "alpha", 222, 27, .23, "heat_wave ground_slam", "last_fruit", "Last Fruit", "sap", (255, 196, 64), None, "fire light")],
          [("harvest_sword", "Harvest Sword", "sword", "A victory makes the skill ready that has the longest rest left", ((255, 140, 40), (92, 52, 40), (255, 224, 104)), ""),
           ("phoenix_bow", "Phoenix Bow", "bow", "Its arrows fly back to you and burn everybody on their way", ((255, 180, 80), (200, 52, 24), (255, 248, 176)), "")],
          ("orchard", "Orchard Set", "Fire does nothing to you", ((68, 52, 44), (255, 120, 32), (255, 216, 72))),
          ("ember_seal", "Ember Seal", "12% more damage with fire skills", ((200, 76, 32), (76, 40, 32), (255, 224, 104)))),
    Realm("bloodrose_thicket", (36, 41), "temperate", ("bloodrose", "Bloodrose", (200, 32, 60)),
          (.7, True, "b08490 dcb4b4 84304c 300c1c 5c7038 7c3438", ("crimson_spore", .002), "patch_tall_grass_2 patch_grass_plain", {"fog_end_distance": 300.0}),
          {"top": GRASS, "under": DIRT, "patch": "minecraft:moss_block"},
          {"giant_rose": ("rose", "green_terracotta", "red_concrete", "shroomlight", 12, 22, 2), "briar_arch": ("briars", "green_terracotta", "stripped_mangrove_wood", "shroomlight", 8, 14, 4),
           "hedge_maze": ("hedge", "azalea_leaves[persistent=true]", "flowering_azalea_leaves[persistent=true]", "shroomlight", 11, 13, 14)},
          [Kind("rosevampire", "neutral", "flyer", 114, 24, .33, "void_blink gale", "noble_fang", "Noble Fang", "silk", (244, 240, 240), None),
           Kind("thornbeast", "plant", "charger", 124, 24, .35, "pounce ram", "coiled_briar", "Coiled Briar", "claw", (92, 128, 64), None),
           Kind("bleeding_heart", "plant", "disruptor", 118, 23, .24, "spore_cloud root_snare", "heart_bloom", "Heart Bloom", "sap", (232, 72, 120), None, "light"),
           Kind("rosewindow", "fire", "breaker", 184, 25, .19, "ground_slam heat_wave", "stained_pane", "Stained Pane", "shell", (224, 56, 72), None, "light fire"),
           Kind("countess_briar", "plant", "alpha", 230, 28, .22, "root_snare spore_cloud", "crimson_gown", "Crimson Gown", "silk", (184, 28, 60), None)],
          [("bloodrose_blade", "Bloodrose Blade", "sword", "The end of a combo lets bleed, and with it wounds bleed twice as long", ((200, 32, 60), (60, 92, 44), (255, 152, 168)), ""),
           ("briar_spear", "Briar Spear", "spear", "Hits let thorns grow that hurt and slow down", ((92, 128, 64), (216, 184, 144), (200, 32, 60)), "")],
          ("bloodrose", "Bloodrose Set", "A victory heals 3% of your health", ((36, 28, 40), (184, 28, 60), (232, 192, 88))),
          ("rose_signet", "Rose Signet", "Hits against bleeding enemies give twice the focus", ((200, 32, 60), (232, 192, 88), (255, 152, 168))),
          {"rosewindow_shield": ("Rosewindow Shield", "kite", 3, "A perfect block heals 3% of your health", ((224, 56, 72), (56, 52, 60), (56, 112, 216)),
                                 lambda x, y: "o" if abs(x) < .6 or abs(y + 1) < .6 else "G" if (x < 0) == (y < -1) else "h" if y < -1 else None)}),
    Realm("twilight_reach", (37, 42), "temperate", ("dusk_silk", "Dusk Silk", (120, 72, 132)),
          (.8, True, "e07850 f8b070 7c4c8c 24143c 9c7048 a05c50", ("mycelium", .004), "patch_tall_grass_2 patch_grass_plain", {"fog_end_distance": 320.0, "sky_light_color": "#ffb884", "sky_light_factor": .85}),
          {"top": GRASS, "under": DIRT, "patch": "minecraft:coarse_dirt"},
          {"sundial": ("dial", "smooth_sandstone", "gold_block", "ochre_froglight", 9, 13, 8), "sinking_sun": ("sunset", "orange_terracotta", "red_terracotta", "shroomlight", 7, 12, 6),
           "shade_tree": ("shade", "dark_oak_wood", "orange_terracotta", "ochre_froglight", 9, 15, 2)},
          [Kind("shadetailor", "neutral", "disruptor", 122, 24, .25, "void_blink static_burst", "shadow_cloth", "Shadow Cloth", "silk", (52, 40, 72), None),
           Kind("halfsun", "fire", "shooter", 118, 26, .26, "ember_spit heat_wave", "sunset_rim", "Sunset Rim", "core_dust", (255, 144, 64), None, "fire light"),
           Kind("longshade", "neutral", "stalker", 116, 26, .32, "void_blink pounce", "peeled_shade", "Peeled Shade", "hide", (44, 34, 64), None),
           Kind("duskmare", "neutral", "charger", 130, 25, .35, "ram gale", "evening_mane", "Evening Mane", "hide", (240, 104, 72), None),
           Kind("eclipsar", "neutral", "alpha", 238, 28, .26, "sonic_pulse void_blink", "eclipse_chain", "Eclipse Chain", "core_dust", (192, 160, 104), None, "light")],
          [("duskbow", "Duskbow", "bow", "Arrows that hit the ground beside enemies hit their shadow, and with it them", ((52, 40, 72), (240, 104, 72), (255, 200, 112)), ""),
           ("sunset_staff", "Sunset Staff", "staff", "Fire by day. By night neutral, with 20% more damage", ((255, 144, 64), (88, 52, 104), (255, 232, 144)), "")],
          ("twilight", "Twilight Set", "Your dodge goes through enemies and slows them down", ((44, 36, 60), (240, 112, 64), (255, 200, 112))),
          ("twilight_thread", "Twilight Thread", "The first skill after a Blink costs no focus", ((120, 72, 132), (232, 168, 80), (255, 224, 160)))),
    Realm("frostglass_spires", (39, 43), "cold", ("frostglass", "Frostglass", (144, 208, 240)),
          (-.4, True, "88b8e0 d0e8f8 5ca8e0 1c3c70 94b8c4 88b0bc", ("snowflake", .003), "", {"fog_end_distance": 300.0}),
          {"top": "minecraft:snow_block", "under": "minecraft:packed_ice", "patch": "minecraft:blue_ice"},
          {"glass_spire": ("keep", "light_blue_stained_glass", "packed_ice", "sea_lantern", 18, 30, 7), "frozen_battle": ("frozen", "ice", "polished_deepslate", "sea_lantern", 6, 9, 14),
           "glass_panes": ("panes", "white_stained_glass", "blue_ice", "pearlescent_froglight", 8, 14, 6)},
          [Kind("glasswyrmling", "water", "flyer", 124, 26, .32, "frost_breath gale", "blizzard_belly", "Blizzard Belly", "bone", (160, 216, 244), None, "cold"),
           Kind("frozen_hussar", "water", "charger", 136, 27, .34, "ram frost_breath", "iced_spur", "Iced Spur", "claw", (168, 208, 232), None, "cold"),
           Kind("chandelierm", "lightning", "shooter", 122, 27, .25, "chain_spark static_burst", "cold_candle", "Cold Candle", "core_dust", (216, 236, 252), None, "cold light"),
           Kind("winterwidow", "water", "disruptor", 128, 26, .27, "frost_breath root_snare", "rime_lace", "Rime Lace", "silk", (220, 240, 252), None, "cold"),
           Kind("queen_vitrea", "water", "alpha", 250, 30, .19, "frost_breath tidal_wave", "glass_scepter", "Glass Scepter", "shell", (152, 216, 244), None, "cold light")],
          [("frostglass_spear", "Frostglass Spear", "spear", "A heavy stab lets spikes of ice grow in a row", ((152, 216, 244), (92, 152, 200), (240, 252, 255)), ""),
           ("hussar_sabre", "Hussar Sabre", "sword", "25% more damage while you sprint", ((168, 208, 232), (136, 56, 76), (216, 184, 112)), "")],
          ("frostglass", "Frostglass Set", "Stand still for 2 seconds for a shield of ice that halves the next hit, at most every 8 seconds", ((116, 168, 208), (224, 244, 255), (128, 240, 255))),
          ("royal_snowflake", "Royal Snowflake", "Enemies that lose their balance freeze and need 1.5 seconds longer to get up", ((152, 216, 244), (232, 224, 176), (240, 252, 255))),
          boss="hrimgard"),
    Realm("soulwillow_valley", (40, 44), "wet", ("soul_leaf", "Soul Leaf", (80, 164, 236)),
          (.7, True, "4c6ca8 8cb0d8 4090d8 102850 5c8c98 508cb0", ("soul", .0008), "patch_tall_grass_2 patch_grass_plain patch_firefly_bush_near_water", {"fog_end_distance": 260.0}),
          {"top": GRASS, "under": DIRT, "patch": "minecraft:mud", "pools": True},
          {"soul_willow": ("willow", "stripped_warped_hyphae", "light_blue_stained_glass", "sea_lantern", 13, 22, 2), "lost_ferry": ("ferry", "dark_oak_planks", "stripped_dark_oak_wood", "sea_lantern", 6, 9, 10),
           "memory_frame": ("frame", "gold_block", "light_blue_terracotta", "sea_lantern", 7, 11, 11)},
          [Kind("ferryman", "neutral", "disruptor", 130, 26, .24, "void_blink sonic_pulse", "soul_oar", "Soul Oar", "bone", (100, 124, 152), None, "gills"),
           Kind("willowmaid", "plant", "shooter", 126, 28, .24, "root_snare spore_cloud", "weeping_twig", "Weeping Twig", "sap", (88, 176, 240), None, "light"),
           Kind("memorimp", "neutral", "swarm", 96, 23, .35, "pounce static_burst", "faded_picture", "Faded Picture", "core_dust", (200, 216, 224), None),
           Kind("koiphantom", "water", "flyer", 124, 27, .32, "water_jet tidal_wave", "phantom_koi_scale", "Phantom Koi Scale", "hide", (200, 228, 248), None, "gills light"),
           Kind("grandmother_willow_wisp", "neutral", "alpha", 258, 30, .23, "sonic_pulse spore_cloud", "oldest_memory", "Oldest Memory", "sap", (128, 196, 248), None, "light")],
          [("ferry_staff", "Ferry Staff", "staff", "Defeated enemies fight as ghosts for you for 8 seconds, up to three at once", ((100, 124, 152), (112, 200, 255), (224, 248, 255)), ""),
           ("willowbow", "Willowbow", "bow", "Hits heal you by 1%, and players and pets near you or the enemy by 5%", ((92, 100, 120), (88, 176, 240), (224, 248, 255)), "")],
          ("soulwillow", "Soulwillow Set", "For 6 seconds after a victory all healing counts twice", ((68, 80, 112), (88, 176, 240), (224, 248, 255))),
          ("spirit_bell", "Spirit Bell", "Execution already works below 30% health", ((144, 168, 200), (88, 176, 240), (224, 248, 255)))),
    Realm("thunder_steps", (41, 45), "mountain", ("thunder_basalt", "Thunder Basalt", (76, 80, 104)),
          (.3, True, "5c6890 98a4c0 4070b8 182c58 6c8860 5c7c58", ("electric_spark", .0012), "", {"fog_end_distance": 340.0}),
          {"top": "minecraft:smooth_basalt", "under": "minecraft:basalt", "patch": "minecraft:moss_block"},
          {"giant_flight": ("flight", "basalt", "smooth_basalt", "ochre_froglight", 12, 20, 5), "frozen_flash": ("fork", "yellow_stained_glass", "white_stained_glass", "ochre_froglight", 15, 25, 7),
           "basalt_causeway": ("causeway", "basalt", "polished_basalt", "pearlescent_froglight", 8, 13, 2)},
          [Kind("raijack", "lightning", "charger", 138, 28, .36, "lightning_leap chain_spark", "thunder_drum", "Thunder Drum", "hide", (80, 100, 168), None, "light"),
           Kind("volthydra", "lightning", "shooter", 134, 29, .22, "chain_spark static_burst", "bolt_head", "Bolt Head", "bone", (72, 92, 160), None, "light"),
           Kind("stepgiant", "earth", "breaker", 204, 28, .18, "ground_slam rock_throw", "basalt_vertebra", "Basalt Vertebra", "bone", (76, 76, 92), None),
           Kind("anvilcloud", "lightning", "disruptor", 132, 27, .24, "static_burst rock_throw", "cloud_iron", "Cloud Iron", "core_dust", (140, 148, 180), None),
           Kind("stormroc", "lightning", "alpha", 268, 31, .33, "chain_spark gale", "roc_bolt", "Roc Bolt", "feather", (255, 224, 96), None, "light")],
          [("thunderspear", "Thunderspear", "spear", "A heavy stab out of the air does double damage", ((255, 224, 96), (76, 80, 104), (255, 252, 216)), ""),
           ("stormstring_bow", "Stormstring Bow", "bow", "Hits jump over to three other enemies", ((72, 92, 160), (255, 224, 96), (200, 240, 255)), "")],
          ("thunderstep", "Thunderstep Set", "In the air you can dash twice in a row", ((64, 68, 92), (255, 216, 80), (200, 240, 255))),
          ("cloud_feather", "Cloud Feather", "Every glide goes up for a moment first", ((140, 148, 180), (255, 224, 96), (244, 248, 255))),
          {"basalt_buckler": ("Basalt Buckler", "buckler", 2, "A perfect block calls lightning on the attacker", ((76, 76, 92), (48, 48, 60), (255, 224, 96)),
                              lambda x, y: "G" if abs(x + y * .5 + (1.4 if y < 0 else -1.4)) < .8 and abs(y) < 4 else "h" if x + y < -4 else None)}),
    Realm("shattered_moor", (44, 48), "cold", ("moor_shard", "Moor Shard", (136, 176, 184)),
          (.2, True, "7868a8 b4acd0 6078b0 241c48 6c7c74 74807c", ("reverse_portal", .0008), "patch_tall_grass_2 patch_grass_plain", {"fog_end_distance": 280.0}),
          {"top": GRASS, "under": DIRT, "patch": "minecraft:coarse_dirt"},
          {"loose_slab": ("slabs", "moss_block", "light_gray_terracotta", "pearlescent_froglight", 7, 12, 2), "glowing_rift": ("rift", "polished_blackstone", "amethyst_block", "pearlescent_froglight", 9, 14, 5),
           "split_tower": ("halves", "deepslate_bricks", "polished_deepslate", "pearlescent_froglight", 13, 21, 9)},
          [Kind("crackwalker", "neutral", "stalker", 130, 31, .34, "void_blink pounce", "living_crack", "Living Crack", "claw", (176, 112, 255), None, "light"),
           Kind("orbitoad", "earth", "disruptor", 142, 29, .24, "rock_throw sonic_pulse", "tiny_moon", "Tiny Moon", "core_dust", (216, 216, 232), None, "cold"),
           Kind("halfking", "neutral", "breaker", 212, 30, .2, "ground_slam void_blink", "split_crown", "Split Crown", "bone", (216, 168, 72), None),
           Kind("moorbanshee", "water", "flyer", 134, 30, .31, "sonic_pulse frost_breath", "banshee_glass", "Banshee Glass", "silk", (156, 204, 208), None, "cold gills"),
           Kind("paradox", "neutral", "alpha", 280, 33, .3, "void_blink gale", "impossible_scale", "Impossible Scale", "hide", (120, 88, 176), None, "light")],
          [("riftsword", "Riftsword", "sword", "A heavy hit strikes a second time after a second", ((120, 88, 176), (176, 112, 255), (240, 216, 255)), ""),
           ("gravity_staff", "Gravity Staff", "staff", "Bolts pull enemies together where they hit", ((92, 108, 84), (216, 216, 232), (176, 112, 255)), "")],
          ("shattered", "Shattered Set", "The first hit every 20 seconds misses you", ((80, 56, 104), (136, 200, 208), (200, 144, 255))),
          ("gravity_bead", "Gravity Bead", "Heavy hits pull enemies together", ((64, 44, 92), (216, 216, 232), (200, 144, 255))),
          boss="nihilex"),
    Realm("starfall_crater", (45, 50), "warm", ("star_iron", "Star Iron", (120, 112, 132)),
          (1.2, False, "2c3064 5c5890 4c60a8 181c48 8c8878 807c70", ("end_rod", .001), "", {"fog_end_distance": 380.0, "sky_light_color": "#b8b8ff", "sky_light_factor": .8}),
          {"top": "minecraft:tuff", "under": "minecraft:andesite", "patch": "minecraft:calcite"},
          {"star_crater": ("crater", "smooth_basalt", "magma_block", "ochre_froglight", 5, 9, 3), "fallen_star": ("comet", "yellow_stained_glass", "raw_gold_block", "ochre_froglight", 9, 15, 6),
           "golden_orrery": ("orrery", "gold_block", "blue_terracotta", "ochre_froglight", 8, 11, 14)},
          [Kind("cometcolt", "fire", "charger", 142, 31, .38, "ram ember_spit", "comet_trail", "Comet Trail", "hide", (255, 168, 72), None, "fire light"),
           Kind("constellor", "neutral", "shooter", 136, 32, .26, "sonic_pulse static_burst", "drawn_star", "Drawn Star", "core_dust", (112, 152, 232), None, "light"),
           Kind("meteorgolem", "earth", "breaker", 220, 31, .18, "ground_slam rock_throw", "star_iron_fist", "Star Iron Fist", "shell", (88, 82, 92), None, "fire"),
           Kind("nebulynx", "neutral", "stalker", 138, 32, .35, "pounce void_blink", "nebula_fur", "Nebula Fur", "hide", (140, 80, 184), None, "light"),
           Kind("astraeon", "neutral", "alpha", 292, 34, .24, "sonic_pulse void_blink", "falling_halo", "Falling Halo", "feather", (232, 188, 88), None, "light")],
          [("comet_spear", "Comet Spear", "spear", "A heavy stab does up to 60% more damage, the farther it goes", ((255, 152, 56), (44, 52, 104), (255, 244, 192)), ""),
           ("zodiac_bow", "Zodiac Bow", "bow", "Five hits join to a constellation that strikes everybody in it", ((44, 52, 104), (112, 152, 232), (255, 244, 192)), "")],
          ("starfall", "Starfall Set", "Falling out of the world brings you back, once every 5 minutes", ((44, 44, 96), (232, 188, 88), (255, 244, 192))),
          ("orbit_ring", "Orbit Ring", "Two stars circle around you and hit enemies", ((44, 52, 104), (232, 188, 88), (255, 244, 192)))),
]

ACCENTS = {"thunder_basalt": (255, 224, 96), "thunder_drum": (168, 56, 52), "bolt_head": (255, 224, 96), "basalt_vertebra": (255, 224, 96), "cloud_iron": (255, 224, 96), "roc_bolt": (255, 216, 64), "cloud_feather": (255, 224, 96),
           "moor_shard": (176, 112, 255), "living_crack": (176, 112, 255), "tiny_moon": (176, 112, 255), "split_crown": (176, 112, 255), "banshee_glass": (160, 244, 255), "impossible_scale": (176, 112, 255), "gravity_bead": (200, 144, 255),
           "star_iron": (255, 200, 96), "comet_trail": (255, 224, 128), "drawn_star": (112, 152, 232), "star_iron_fist": (255, 144, 64), "nebula_fur": (96, 208, 216), "falling_halo": (255, 244, 192), "orbit_ring": (255, 200, 96),
           "root_light": (124, 92, 68), "vein_segment": (255, 200, 96), "crystal_cap": (56, 160, 184), "stone_curl": (108, 96, 84), "bright_weave": (128, 248, 208), "pulsing_root": (255, 184, 80), "glowvein_pin": (216, 76, 88),
           "sky_thread": (232, 92, 80), "cut_tether": (232, 92, 80), "pinwheel_plume": (232, 88, 76), "kite_rock_chip": (112, 164, 80), "cloud_crook": (112, 200, 248), "storm_vane": (255, 236, 96), "wind_knot": (232, 92, 80),
           "mirage_glass": (244, 178, 140), "shimmer_veil": (150, 222, 214), "glass_stinger": (255, 130, 48), "djinn_sail": (216, 92, 68), "riddle_face": (70, 214, 206), "oasis_eye": (110, 200, 96),
           "kiln_clay": (236, 160, 110), "painted_shard": (44, 36, 56), "bellows_lung": (255, 160, 48), "glazed_plate": (168, 88, 60), "oven_wing": (255, 136, 48), "kiln_core": (255, 170, 60), "potters_ring": (255, 144, 48),
           "lullaby_fleece": (108, 84, 148), "lit_stitching": (255, 240, 150), "dream_down": (108, 140, 208), "puppet_string": (206, 238, 255), "music_box": (140, 92, 224), "obituary_quill": (208, 56, 72),
           "mourning_veil": (140, 48, 72), "lichen_mail": (148, 190, 124), "sextons_light": (255, 208, 112), "spitting_head": (240, 112, 56), "jade_beak": (216, 92, 60), "gilded_mask": (80, 216, 160),
           "war_paint": (224, 72, 56), "idol_heart": (96, 255, 176), "bubble_skin": (248, 184, 228), "song_bubble": (255, 226, 96), "swamp_gas": (244, 255, 176), "tower_shell": (224, 72, 76),
           "soap_skin": (244, 176, 224), "tiny_world": (216, 80, 96),
           "dusk_silk": (255, 152, 72), "shadow_cloth": (232, 168, 80), "sunset_rim": (255, 224, 120), "peeled_shade": (92, 72, 128), "evening_mane": (240, 72, 108), "eclipse_chain": (255, 176, 56), "twilight_thread": (255, 176, 88),
           "frostglass": (232, 252, 255), "blizzard_belly": (232, 252, 255), "iced_spur": (216, 184, 112), "cold_candle": (160, 240, 255), "rime_lace": (128, 200, 236), "glass_scepter": (232, 224, 176), "royal_snowflake": (128, 240, 255),
           "soul_leaf": (224, 248, 255), "soul_oar": (112, 200, 255), "weeping_twig": (168, 228, 255), "faded_picture": (112, 200, 255), "phantom_koi_scale": (255, 128, 88), "oldest_memory": (255, 251, 208), "spirit_bell": (112, 200, 255),
           "wet_codex": (232, 192, 80), "inked_quill": (40, 60, 108), "winged_page": (124, 52, 64), "fishbowl_glass": (255, 144, 56), "heavy_volume": (232, 192, 80), "forbidden_scroll": (184, 52, 68), "royal_seal": (255, 224, 120),
           "ember_fruit": (255, 232, 120), "hot_sickle": (255, 224, 104), "rebirth_down": (255, 96, 40), "smoke_bark": (255, 136, 48), "furnace_rib": (255, 136, 32), "last_fruit": (255, 248, 200), "ember_seal": (255, 224, 104),
           "bloodrose": (88, 136, 64), "noble_fang": (208, 28, 60), "coiled_briar": (216, 184, 144), "heart_bloom": (255, 40, 72), "stained_pane": (56, 112, 216), "crimson_gown": (232, 192, 88), "rose_signet": (232, 192, 88),
           "giant_fiber": (232, 208, 120), "lancer_pennant": (255, 216, 96), "tyrant_mane": (200, 120, 24), "ember_pip": (255, 112, 32), "garden_brick": (108, 160, 64), "crowstuffed_heart": (240, 212, 128), "giants_thimble": (232, 192, 80),
           "cloud_stone": (140, 180, 232), "nimbus_bead": (255, 232, 88), "sky_scale": (240, 160, 176), "oracle_moss": (240, 244, 252), "loose_step": (140, 216, 255), "gryph_talon": (72, 172, 132), "summit_medal": (120, 140, 168),
           "abyss_bloom": (255, 232, 144), "stinging_crest": (255, 232, 160), "glowing_veil": (136, 240, 255), "wet_halo": (96, 180, 240), "third_jaw": (240, 120, 88), "garden_lure": (144, 255, 240), "abyss_lure": (144, 255, 240),
           "stolen_face": (200, 88, 76), "prism_antler": (176, 112, 255), "still_shadow": (184, 244, 255), "vain_crown": (120, 200, 232), "frozen_aurora": (168, 104, 240), "aurora_drape": (88, 176, 240), "star_blubber": (255, 244, 176),
           "trapped_rune": (96, 232, 255), "boreal_tail": (184, 104, 240), "saffron_stone": (216, 88, 48), "whirling_dye": (216, 56, 128), "royal_pinion": (244, 196, 64), "top_skull": (255, 152, 56), "spice_gland": (255, 240, 128),
           "lost_ledger": (88, 240, 216),
           "spell_paper": (92, 156, 208), "curse_ink": (208, 60, 52), "paper_pistol": (255, 140, 60), "bound_cover": (224, 176, 76), "thousandth_crane": (232, 92, 84), "boiling_lip": (176, 104, 240),
           "palm_eye": (168, 72, 232), "pinned_straw": (232, 76, 80), "triple_knot": (160, 240, 96), "blood_velvet": (200, 48, 56), "lit_rune": (120, 224, 255), "kingly_tine": (240, 192, 96),
           "choir_pearl": (242, 150, 140), "castle_heart": (216, 92, 62), "empress_pearl": (226, 140, 176), "gong_plate": (255, 224, 150), "twin_half": (108, 184, 255), "drumskin": (184, 72, 56),
           "conductors_fork": (140, 200, 255), "phase_wing": (255, 246, 200), "tide_fang": (92, 140, 200), "moon_throne": (140, 152, 224), "moon_frost": (240, 248, 255),
           "prayer_pebble": (92, 180, 216), "keystone": (92, 190, 232), "still_drop": (214, 246, 255), "source_stone": (110, 206, 246), "dancing_petal": (255, 216, 96), "charged_pollen": (120, 190, 255),
           "sworn_thorn": (208, 68, 104), "blossom_tea": (250, 170, 196), "shrine_branch": (248, 172, 204), "sunwheel_spoke": (255, 130, 40), "amber_limb": (242, 156, 50), "djinn_horn": (222, 168, 72),
           "grass_scale": (246, 230, 156), "khan_banner": (250, 180, 66),
           "living_loam": (122, 184, 74), "carved_mask": (184, 67, 46), "spark_belly": (255, 228, 92), "moss_visor": (110, 150, 62), "reed_hex": (200, 70, 160)}
# In the form pals.py and biomes.py use for everything else. New companions have no dish, so no favourite food.
SPECIES = {k.id: (k.element, k.health, k.attack, k.speed, "", k.abilities, {"sea": "water", "cave": "cave"}.get(r.climate, "land"), k.flags) for r in REALMS for k in r.kinds}
EXTRAS = {k.id: (k.secondary, k.role) for r in REALMS for k in r.kinds}
HOMES = {"crystalbound:" + r.id: " ".join(k.id for k in r.kinds) for r in REALMS}
BIOMES = {r.id: (*r.look[:2], r.level[1], *r.look[2:]) for r in REALMS}
LANDMARKS = {name: (r.id, *data) for r in REALMS for name, data in r.landmarks.items()}
OWNER = {k.id: (r, k) for r in REALMS for k in r.kinds}


def tag(realm):
    return f"pristine/{realm.id}"


def essence(element):
    return "#crystalbound:essences" if element == "neutral" else f"crystalbound:{element}_essence"


def base(level):
    return "copper" if level <= 10 else "iron" if level <= 20 else "diamond" if level <= 35 else "netherite"


def pile(write, data, result, *ingredients, category="equipment"):
    """A recipe that takes more than one of an ingredient: the whole stack lies in one slot."""
    write(data / f"recipe/{result}.json", {"type": "crystalbound:pile", "category": category,
                                           "ingredients": [{"item": i if ":" in i else "crystalbound:" + i, "count": n} for i, n in ingredients],
                                           "result": {"id": "crystalbound:" + result, "count": 1}})


def paw(x, y):
    """A paw print on a piece of hide."""
    if abs(x) < 6 - abs(y) * .16 and abs(y) < 6 - abs(x) * .2:
        return "G" if (x / 2.6) ** 2 + ((y - 1.8) / 2) ** 2 < 1 or any((x - a) ** 2 + (y - b) ** 2 < 1.3 for a, b in ((-3, -1), (-1.2, -3), (1.2, -3), (3, -1))) else lit(x, y)


TEXTS = {
    "item.crystalbound.recipe_scroll.info": "Use it to learn all recipes of this biome",
    "item.crystalbound.alpha_trail": "Alpha Trail",
    "item.crystalbound.alpha_trail.info": "In one of the new biomes it leads to the Alpha there",
    "message.crystalbound.scroll_known": "You already know the recipes of the %s",
    "message.crystalbound.scroll_learned": "You learned all recipes of the %s!",
    "message.crystalbound.trail_nothing": "The trail is cold. No Alpha lives anywhere near here",
    "message.crystalbound.compass": "%s, Lv. %s: %s of here, about %s blocks away",
    "message.crystalbound.compass_nothing": "The compass finds no arena here",
    "message.crystalbound.trail_biome": "The trail points to the %s, %s of here, about %s blocks away. Use it there",
    "message.crystalbound.trail_alpha": "The %s roams %s of here, %s blocks away!",
    "message.crystalbound.trail_no_place": "You lose the trail. Try again on open ground",
    **{"message.crystalbound.way." + w: w.replace("_", "-") for w in "north north_east east south_east south south_west west north_west".split()},
}
SCROLL = ["................", "..oooooooooo....", ".obbbbbbbbbbo...", ".obhhhhhhhhboo..", "..ohddhddhho.bo.", "...ohhhhhhho.bo.", "...ohdhdddhoooo.", "...ohhhhhhho....",
          "...oGGGGGGGo....", "...ohhhGwhho....", "...ohddhdhho....", "...ohhhhhhhooo..", "..oohhhhhhhbbbo.", ".obbbbbbbbbbbo..", "..ooooooooooo...", "................"]


def loot(write, assets, data, lang, item, sprite, tones):
    """Materials, parts and scrolls."""
    from gear import drawn
    accents = lambda name, color: dict(tones(color), G=ACCENTS.get(name, (255, 255, 255)), e=(104, 74, 50), t=(196, 140, 62), T=(140, 96, 44))
    pristine = []
    for r in REALMS:
        name, title, color = r.material
        sprite(f"item/{name}.png", drawn(PICTURES[name]), accents(name, color))
        item(assets, name)
        lang["item.crystalbound." + name] = title
        for k in r.kinds:
            rows = drawn(k.shape or PICTURES[k.part])
            sprite(f"item/{k.part}.png", rows, accents(k.part, k.color))
            item(assets, k.part)
            lang["item.crystalbound." + k.part] = k.title
            # A golden rim and two sparks tell the untouched one from the usual one.
            shiny = [list(row) for row in rows]
            for x, y in ((13, 1), (12, 2), (13, 2), (14, 2), (13, 3), (2, 13), (1, 12), (2, 12), (3, 12), (2, 11)):
                shiny[y][x] = "*"
            sprite(f"item/pristine_{k.part}.png", ["".join(row) for row in shiny], dict(accents(k.part, k.color), **{"o": (178, 122, 28), "*": (255, 236, 140)}))
            item(assets, "pristine_" + k.part)
            lang["item.crystalbound.pristine_" + k.part] = "Pristine " + k.title
        values = [f"crystalbound:pristine_{k.part}" for k in r.kinds]
        write(data / f"tags/item/{tag(r)}.json", {"values": values})
        pristine.append("#crystalbound:" + tag(r))
        scroll = r.id + "_scroll"
        sprite(f"item/{scroll}.png", SCROLL, dict(o=(92, 66, 40), b=(206, 172, 116), h=(238, 218, 172), d=(120, 92, 62), G=color, w=(255, 255, 255)))
        item(assets, scroll)
        lang[f"item.crystalbound.{scroll}"] = r.name + " Recipe Scroll"
        lang[f"pack.crystalbound.{r.id}"] = r.name
        lang[f"pack.crystalbound.{r.id}.info"] = f"Weapons, armor and an accessory from the {r.name}"
        write(data / f"recipe_packs/{r.id}.json", {"icon": "crystalbound:" + name, "level": r.level[0], "cost": 2, "recipes": ["crystalbound:" + g for g in gear_ids(r)]})
    sprite("item/alpha_trail.png", drawn(paw), dict(tones((206, 166, 108)), G=(188, 52, 44)))
    item(assets, "alpha_trail")
    lang |= TEXTS
    return pristine


def gear_ids(r):
    return [w[0] for w in r.weapons] + [f"{r.armor[0]}_{p}" for p in ("helmet", "chestplate", "leggings", "boots")] + [r.accessory[0]] + list(r.shields)


def recipes(write, data):
    for r in REALMS:
        metal, material = base(r.level[1]), r.material[0]
        first, second, third, fourth, alpha = r.kinds
        for (name, _, kind, *_), k in zip(r.weapons, (first, second)):
            basis = {"sword": f"minecraft:{metal}_sword", "spear": f"minecraft:{metal}_spear", "bow": "minecraft:bow", "staff": f"minecraft:{metal}_ingot" if metal != "diamond" else "minecraft:diamond"}[kind]
            pile(write, data, name, (k.part, 8), (material, 3), (k.secondary, 4), (essence(k.element), 8), (basis, 1))
        for k, slots, (part, mat, sec, ess) in ((third, ("helmet", "boots"), (5, 2, 3, 4)), (fourth, ("chestplate", "leggings"), (7, 3, 4, 6))):
            for slot in slots:
                pile(write, data, f"{r.armor[0]}_{slot}", (k.part, part), (material, mat), (k.secondary, sec), (essence(k.element), ess), (f"minecraft:{metal}_{slot}", 1))
        pile(write, data, r.accessory[0], (alpha.part, 3), (material, 4), (essence(alpha.element), 12), ("minecraft:gold_ingot", 1))
        for name, (_, _, number, *_) in r.shields.items():
            k = r.kinds[number]
            pile(write, data, name, (k.part, 6), (material, 3), (k.secondary, 4), (essence(k.element), 6), ("minecraft:shield", 1))


def registry(path):
    """What the mod itself has to know when it starts."""
    path.write_text(json.dumps([{"id": r.id, "material": r.material[0], "parts": [k.part for k in r.kinds], "gear": gear_ids(r), "boss": r.boss, "alpha": r.kinds[4].id,
                                 "ground": {"pools": False, "sea": False, "cave": False, "ceiling": "", **r.ground}} for r in REALMS], indent=2) + "\n")
