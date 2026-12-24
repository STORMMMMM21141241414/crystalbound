"""The four tiers of gear: which tier something has, what its recipe asks for on top, and the pictures and texts of the look. Used by gear.py and realms.py.
On its own it writes the texts and pictures: python3 tools/tiers.py (after pals.py)."""
import json
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw

from make_textures import save, shade

TIERS = ("common", "rare", "epic", "legendary")
# The bosses that leave a core, from the weakest to the strongest: boss, core, level. Bosses of the Nether only need a line here and in gear.py.
CORES = (("gulgrath", "bog_core", 5), ("vespergong", "canyon_core", 10), ("cindrak", "ash_core", 15), ("mycelia", "spore_core", 20), ("prismara", "crystal_core", 25),
         ("ossuron", "titan_core", 30), ("karkathel", "abyss_core", 35), ("hrimgard", "glacier_core", 40), ("nihilex", "void_core", 45), ("solareth", "sun_core", 50), ("noctyrr", "storm_core", 50))
# Gear of a biome up to this level asks for its parts again in the high tiers.
LOW = 16


def tier_of(level, boss=False):
    """Gear of a boss is one tier above that of a biome. level: of the biome's gear, or of the boss itself."""
    if boss:
        return "rare" if level <= 16 else "epic" if level <= 30 else "legendary"
    return "common" if level <= 16 else "rare" if level <= 30 else "epic"


def core(boss):
    return next((c for b, c, _ in CORES if b == boss), None)


def cores_for(level, boss=None):
    """Two different ones for a Legendary piece: that of the boss itself and the strongest other one a player has at that level."""
    known = [c for b, c, l in CORES if l <= max(level, 10) and b != boss]
    own = core(boss)
    return [own, known[-1]] if own else known[-2:]


class Low:
    """Goes around all untouched parts of the first biomes, so that every one of them stays useful."""
    def __init__(self, realms):
        self.parts = ["pristine_" + k.part for r in realms if r.level[1] <= LOW for k in r.kinds]
        # Neighbours in the list come from different biomes.
        self.parts = [p for i in range(5) for p in self.parts[i::5]]
        self.next = 0

    def take(self):
        part = self.parts[self.next % len(self.parts)]
        self.next += 1
        return part


def extras(tier, low, own=None, level=0, boss=None):
    """What a recipe asks for on top. own: an untouched part from the same place, without one all come from the first biomes."""
    if tier == "common":
        return []
    if tier == "rare":
        return [(own or low.take(), 2)]
    if tier == "epic":
        return [(core(boss) or "#crystalbound:boss_cores", 1), (own or low.take(), 2), (low.take(), 2)]
    return [("crown_fragment", 1)] + [(c, 1) for c in cores_for(level, boss)] + [(own or low.take(), 3), (low.take(), 3)]


def recipe(write, data, result, tier, ingredients, boss=None, count=1):
    """Common things are made at a crafting table, the others at the forge or by the master smith."""
    write(data / f"recipe/{result}.json", {"type": "crystalbound:gear", "tier": tier, **({"boss": boss} if boss else {}),
                                           "ingredients": [{"item": i if ":" in i else "crystalbound:" + i, "count": n} for i, n in ingredients],
                                           "result": {"id": "crystalbound:" + result, "count": count}})


TEXTS = {
    "tier.crystalbound.common": "Common", "tier.crystalbound.rare": "Rare", "tier.crystalbound.epic": "Epic", "tier.crystalbound.legendary": "Legendary",
    "tier.crystalbound.tooltip": "%s",
    "tier.crystalbound.tooltip.bonus": "%s: %s %% stronger",
    "tier.crystalbound.tooltip.health": "%s: +%s health while you wear it",
    "tier.crystalbound.boss": "Opens with your first win over %s",
    "move.crystalbound.sword": "Legendary: a heavy hit sends out a flying crescent of light",
    "move.crystalbound.spear": "Legendary: a heavy stab lets pillars of light break out of the ground ahead",
    "move.crystalbound.bow": "Legendary: a heavy shot calls down a rain of light arrows",
    "move.crystalbound.staff": "Legendary: a heavy bolt opens into sparks that look for enemies",
    "move.crystalbound.shield": "Legendary: a perfect block bursts into golden light that staggers enemies",
    "move.crystalbound.armor": "Legendary, all four pieces: a dodge leaves a burst of light behind",
    "move.crystalbound.accessory": "Legendary: heals you when you are almost beaten, every 90 seconds",
    "screen.crystalbound.tier.forge": "Better Gear",
    "screen.crystalbound.tier.smith": "Master Smith",
    "screen.crystalbound.tier.open": "Gear",
    "screen.crystalbound.tier.open.info": "Craft Rare and Epic gear. Legendary gear is made by the master smith",
    "screen.crystalbound.tier.raise": "Raise",
    "screen.crystalbound.tier.craft": "Craft",
    "screen.crystalbound.tier.raise.info": "Put your favorite piece into my hands and it comes back one tier higher. It keeps its look, its effect and its forge steps",
    "screen.crystalbound.tier.craft.info": "Choose a recipe on the left",
    "screen.crystalbound.tier.none": "You carry nothing that can be raised",
    "screen.crystalbound.tier.no_recipes": "You know no recipes for this place yet. Learn biome recipes in the shop and beat bosses",
    "screen.crystalbound.tier.needs": "Needs",
    "screen.crystalbound.tier.top": "This is already Legendary. Nothing is better",
    "screen.crystalbound.tier.level": "Needs level %s",
    "screen.crystalbound.tier.damage": "Damage %s → %s",
    "screen.crystalbound.tier.armor": "Armor %s → %s",
    "screen.crystalbound.tier.guard": "Posture per block −%s %% → −%s %%",
    "screen.crystalbound.tier.health": "Health while worn +%s → +%s",
    "screen.crystalbound.tier.effect": "Effect +%s %% → +%s %%",
    "screen.crystalbound.tier.new_move": "And a new move!",
    "screen.crystalbound.tier.any_core": "Core of any boss",
    "screen.crystalbound.tier.two_cores": "Cores of two different bosses",
    "screen.crystalbound.tier.any_pristine": "Pristine parts of any kind",
    "screen.crystalbound.tier.own_pristine": "Pristine parts from the %s",
    "message.crystalbound.tier.boss_recipes": "New recipes from %s! Craft them at the Reinforcing Forge",
    "message.crystalbound.tier.boss_recipes.smith": "New recipes from %s! Only a master smith can craft them",
    "message.crystalbound.tier.raised": "%s is now %s!",
    "item.crystalbound.crown_fragment.info": "Needed for everything Legendary. A master smith knows what to do with it",
}

COLORS = {"rare": (92, 168, 255), "epic": (196, 108, 255), "legendary": (255, 196, 64)}


def armour():
    """What lies over worn armor from Rare on, whatever its own picture is: a colored seam, then glowing lines, then a light that runs over it."""
    outer = [(0, 8, 32, 8), (16, 20, 24, 12), (40, 20, 16, 12), (0, 20, 16, 12)]
    for tier, color in COLORS.items():
        for sheet in ("humanoid", "humanoid_leggings"):
            frames = 8 if tier == "legendary" else 1
            for frame in range(frames):
                img = Image.new("RGBA", (64, 32))
                for u, v, w, h in outer:
                    for x in range(u, u + w):
                        for y in range(v, v + h):
                            low = y - v
                            seam = low in ({8: (2, 7)}.get(h, (1, 11)) if sheet == "humanoid" else (4, 9))
                            rune = tier != "rare" and (x - u) % 8 in (3, 4) and low in (4, 5, 6)
                            alpha = 230 if seam else 210 if rune else 0
                            light = 1 if seam else 1.25
                            if tier == "legendary":
                                band = (x - u + low * 2 - frame * 4) % 32
                                if band < 3:
                                    alpha, light = max(alpha, 150), 1.35
                            if alpha:
                                img.putpixel((x, y), shade(color, light)[:3] + (alpha,))
                save(img, f"entity/tier/{sheet}_{tier}{'_' + str(frame) if frames > 1 else ''}.png")


def screen():
    """The bench of the smith: dark iron with a rim of brass, a list on the left and a sheet on the right."""
    rng = random.Random(21)
    img = Image.new("RGBA", (256, 256))
    w, h = 256, 206
    for x in range(w):
        for y in range(h):
            edge = min(x, y, w - 1 - x, h - 1 - y)
            color = (190, 138, 62) if 0 < edge < 4 else (28, 22, 32) if edge in (0, 4) else (52, 46, 60)
            img.putpixel((x, y), shade(color, rng.uniform(.94, 1.06) * (1.25 if edge == 1 else .8 if edge == 3 else 1 - .12 * y / h)))
    d = ImageDraw.Draw(img)
    for x, y in ((2, 2), (w - 7, 2), (2, h - 7), (w - 7, h - 7)):
        d.rectangle((x, y, x + 4, y + 4), fill=(255, 220, 140), outline=(120, 82, 34))
    d.line((8, 21, w - 9, 21), fill=(150, 108, 48))
    for x0, x1 in ((8, 108), (113, 247)):
        d.rectangle((x0, 26, x1, 197), fill=(34, 29, 40), outline=(20, 16, 24))
        d.line((x0, 198, x1, 198), fill=(104, 92, 116))
        d.line((x1 + 1, 26, x1 + 1, 198), fill=(104, 92, 116))
    # The glow of the coals behind the piece
    for r in range(22, 0, -1):
        d.ellipse((180 - r, 60 - r, 180 + r, 60 + r), fill=shade((178, 84, 36), 1.25 - r / 26)[:3])
    d.ellipse((158, 38, 202, 82), outline=(214, 164, 78))
    save(img, "gui/tier.png")


def shard():
    """What flies around a Legendary piece."""
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            far = abs(x - 7.5) * 1.7 + abs(y - 7.5)
            if far < 7.6:
                img.putpixel((x, y), (255, 255, 236, 255) if far < 2.6 else (255, 224, 128, 255) if x + y < 15 else (244, 172, 48, 255))
    save(img, "item/tier_shard.png")


def main():
    from pals import RES, write
    armour()
    screen()
    shard()
    # TierSprites makes the overlays from the pictures of all gear.
    write(RES / "assets/minecraft/atlases/items.json", {"sources": [{"type": "crystalbound:tiers"}]})
    lang_file = RES / "assets/crystalbound/lang/en_us.json"
    write(lang_file, json.loads(lang_file.read_text()) | TEXTS)
    print("tiers written")


if __name__ == "__main__":
    main()
