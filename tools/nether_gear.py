"""Gear of the five bosses of the Nether, in the notation of gear.py, which makes the pictures and recipes of it.

What it does is in nether/NetherGear.java.
"""

BOSSES = {
    "vatmother": (("brood", "Brood Set", "All four: every fifth hit you take splits off a slime that fights for you"), ((92, 172, 62), (96, 158, 138), (214, 255, 140)),
                  ("vat_ladle", "Vat Ladle", "staff", "plant", "Leaves boiling puddles that hurt enemies"),
                  ("drain_valve", "Drain Valve", "Removes one bad effect every 20 seconds"), "living_slurry", 36),
    "achroma": (("choir", "White Choir Set", "All four: you hear a beat while you fight, and hits on the beat do 15 % more damage"), ((230, 222, 212), (188, 154, 100), (255, 214, 130)),
                ("tuning_blade", "Tuning Blade", "sword", "lightning", "Every hit sounds a higher note, and the last of the scale strikes everybody around"),
                ("metronome", "Metronome", "Tells you the attack of a boss at the moment it begins"), "singing_quartz", 38),
    "morthane": (("huntsman", "Huntsman Set", "All four: stand still for 3 seconds, and enemies hardly see you"), ((112, 62, 34), (196, 128, 62), (255, 122, 60)),
                 ("huntsmans_bow", "Huntsman’s Bow", "bow", "neutral", "A glint shows that it is fully drawn. That shot is very strong"),
                 ("hound_whistle", "Hound Whistle", "A heavy hit calls a root hound that fights for you for 15 seconds"), "thornwood", 40),
    "pyrrhex": (("forge", "Chained Forge Set", "All four: every heavy hit heats your weapon, up to 20 % more damage"), ((84, 86, 94), (176, 112, 50), (255, 166, 60)),
                ("four_link_spear", "Four-Link Spear", "spear", "fire", "A heavy hit pulls enemies in"),
                ("furnace_heart", "Furnace Heart", "Lava does not hurt you for 10 seconds after you step into it, once a minute"), "chain_iron", 42),
    "nadirra": (("upside", "Upside Set", "All four: you take no fall damage at all"), ((112, 26, 44), (206, 154, 74), (255, 82, 108)),
                ("ceiling_staff", "Ceiling Staff", "staff", "earth", "Heavy bolts throw enemies up to the ceiling"),
                ("upside_crown", "Upside Crown", "Jump while you sneak: you walk on the ceiling for 5 seconds"), "root_crystal", 44),
}
TITLES = {"living_slurry": "Living Slurry", "singing_quartz": "Singing Quartz", "thornwood": "Thornwood", "chain_iron": "Chain Iron", "root_crystal": "Root Crystal"}
# The weapon of each boss also asks for a piece of the boss before it, so every material is worth something for two of them.
NEEDS = {"vat_ladle": ("living_slurry", "root_crystal"), "tuning_blade": ("singing_quartz", "living_slurry"), "huntsmans_bow": ("thornwood", "singing_quartz"),
         "four_link_spear": ("chain_iron", "thornwood"), "ceiling_staff": ("root_crystal", "chain_iron")}


def ring(x, y, r, wide=1.2):
    return abs((x * x + y * y) ** .5 - r) < wide


def pictures(drawn, lit):
    return {
        "drain_valve": drawn(lambda x, y: "G" if x * x + y * y < 3 else "t" if ring(x, y, 5.2) else "T" if (abs(x) < .8 or abs(y) < .8) and x * x + y * y < 26 else None),
        "metronome": drawn(lambda x, y: "G" if abs(x - (y - 4) * -.45) < .7 and -5.6 < y < 3 else "t" if 5 < y < 6.6 and abs(x) < 6 else lit(x, y) if -6 < y <= 5 and abs(x) < 1.8 + (y + 6) * .34 else None),
        "hound_whistle": drawn(lambda x, y: "G" if (x + 3) ** 2 + (y - 1.6) ** 2 < 1.6 else lit(x + 2, y) if (x + 2.6) ** 2 + (y - 1.6) ** 2 < 15 else "t" if -2.6 < y < 1 and -2 < x < 6.6 else "T" if ring(x - 1, y + 5, 1.8, .7) else None),
        "furnace_heart": drawn(lambda x, y: ("G" if abs(x) < 1.6 - y * .1 and -2 < y < 3 or abs(x) < 3 and 0 < y < 1.4 else "t" if abs(y + 2.6) < .6 else lit(x, y)) if
                               ((x + 2.9) ** 2 + (y + 2) ** 2 < 12 or (x - 2.9) ** 2 + (y + 2) ** 2 < 12 or abs(x) + y < 5.8 and y > -1) else None),
        "upside_crown": drawn(lambda x, y: "t" if -5 < y < -2.4 and abs(x) < 6.4 else ("G" if y > 3 else lit(x, y)) if -2.4 <= y < 5.6 - abs(abs(x) - 3.2) * 2.4 or -2.4 <= y < 6.4 - abs(x) * 3 else None),
    }


MATERIALS = {
    "living_slurry": lambda x, y, lit: ("t" if (x - 1) ** 2 + (y - 2) ** 2 < 2.4 or (x + 2.4) ** 2 + y * y < 1.4 else lit(x, y)) if (x * x / (3 + (y + 7) * 1.6) < 1.9 and -6 < y < 5.6 and x * x + (y - 1.4) ** 2 < 27) else None,
    "singing_quartz": lambda x, y, lit: ("t" if (int(y) + int(x + 8) // 3) % 4 == 0 else lit(x, y)) if any(abs(x - a) < 1.6 and -b < y < 5.4 for a, b in ((-4, 2), (0, 6.4), (4, 3.6))) else "T" if 5.4 <= y < 6.6 and abs(x) < 6 else None,
    "thornwood": lambda x, y, lit: lit(x, y) if abs(x + y * .8) < 1.7 and abs(y) < 6.6 else "t" if any(abs(x - a) + abs(y - b) < 1.6 for a, b in ((-4, 1), (0, -3.6), (4.4, -1.6), (.4, 3.4))) else None,
    "chain_iron": lambda x, y, lit: ("t" if x + y > 2 else lit(x, y)) if ring((x + y) * .8 + 3.4, (x - y) * 1.0, 2.9, .9) or ring((x + y) * .8 - 3.4, (x - y) * 1.0, 2.9, .9) else None,
    "root_crystal": lambda x, y, lit: ("t" if x < -.4 and y < 2 else "h" if x > 1 else "b") if abs(x) * 1.7 + abs(y + 1.4) < 5.6 else "T" if abs(x) < 6 and y > 2 and abs(y - 6 + abs(x) * .5) < .9 or abs(x) < .8 and 3 < y < 6.6 else None,
}


def generate(write, assets, data, lang, item, sprite, palette, drawn, lit):
    """What gear.py does not know: the materials, and the weapons that ask for two of them."""
    for boss, (_, colors, _, _, material, _) in BOSSES.items():
        shape = MATERIALS[material]
        dark = tuple(c // 2 + 30 for c in colors[0])
        sprite(f"item/{material}.png", drawn(lambda x, y: shape(x, y, lit)), palette((colors[0], dark if material != "singing_quartz" else colors[1], colors[2])))
        item(assets, material)
        lang["item.crystalbound." + material] = TITLES[material]
    for weapon, (own, other) in NEEDS.items():
        write(data / f"recipe/{weapon}.json", {"type": "minecraft:crafting_shaped", "category": "equipment", "key": {
            "M": "crystalbound:" + own, "C": "crystalbound:crown_fragment", "O": "crystalbound:" + other}, "pattern": ["MMM", "MCM", "MOM"], "result": {"id": "crystalbound:" + weapon, "count": 1}})
