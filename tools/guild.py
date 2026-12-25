"""The Hunter Guild: its goods, its shop, the notes about the bosses and all its texts. Run after changing it.

    python3 tools/guild.py
"""
import json
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw

from loot import item, write
from make_textures import save, shade, sprite

RES = Path(__file__).parents[1] / "src/main/resources"

TEXTS = {
    "entity.crystalbound.townsman.hunter": "Guild Master",
    "item.crystalbound.hunters_compass": "Hunter's Compass",
    "item.crystalbound.hunters_compass.empty": "Only the guild can set its needle",
    "item.crystalbound.rations": "Hunter's Rations",
    "item.crystalbound.boss_notes": "Boss Notes",
    "item.crystalbound.camp_map": "Camp Map",
    "item.crystalbound.nether_map": "Nether Map",
    "item.crystalbound.nether_map.info": "Shows a place when you hold it in the Nether",
    "message.crystalbound.guild.no_building": "There is no old building near here. Your emeralds are back",
    "screen.crystalbound.guild.nether_map": "Leads to the nearest old building in the Nether",
    "item.crystalbound.focus_tonic": "Focus Tonic",
    "item.crystalbound.repair_kit": "Repair Kit",
    "item.crystalbound.return_scroll": "Return Scroll",
    "item.crystalbound.hunters_cloak": "Hunter's Cloak",
    "item.crystalbound.hunters_cloak.on": "You are wearing it",
    "item.crystalbound.hunters_cloak.off": "Right-click to put it on",
    "item.crystalbound.guild.searching": "Searching...",
    "item.crystalbound.guild.whereabouts": "Level %s, %s",
    "block.crystalbound.hunters_campfire": "Hunter's Campfire",
    "screen.crystalbound.guild": "Hunter Guild",
    "screen.crystalbound.guild.buy": "Buy",
    "screen.crystalbound.guild.sell": "Sell",
    "screen.crystalbound.guild.or": "or",
    "screen.crystalbound.guild.left": "%s of %s",
    "screen.crystalbound.guild.have": "You have %s",
    "screen.crystalbound.guild.medallions": "Pay with %s Cult Medallions",
    "screen.crystalbound.guild.next": "New goods in %s min",
    "screen.crystalbound.guild.buy.info": "We hunt the great beasts. Good gear for whoever hunts with us.",
    "screen.crystalbound.guild.sell.info": "The guild pays 1 emerald for %s pieces, up to %s times a day for each kind.",
    "screen.crystalbound.guild.sell.today": "Sold %s of %s times today",
    "screen.crystalbound.guild.loot": "Monster Loot",
    "screen.crystalbound.guild.loot.info": "What only one kind of monster leaves. Dangerous biomes pay more, up to %s times a day for each kind.",
    "screen.crystalbound.guild.loot.today": "%s. Sold %s of %s times today",
    "screen.crystalbound.guild.sold_out": "Sold out. More in %s min",
    "screen.crystalbound.guild.owned": "You already carry this compass",
    "screen.crystalbound.guild.no_hunters_compass": "There is no temple left for you to find",
    "screen.crystalbound.guild.no_boss_notes": "You have beaten everything we know",
    "screen.crystalbound.guild.hunters_compass": "Points to the nearest temple of this boss",
    "screen.crystalbound.guild.rations": "Filling food for long hunts",
    "screen.crystalbound.guild.boss_notes": "The attacks and the element of this boss",
    "screen.crystalbound.guild.camp_map": "Leads to the nearest cult camp",
    "screen.crystalbound.guild.focus_tonic": "Start a fight with 50 of 100 focus",
    "screen.crystalbound.guild.repair_kit": "Repairs one item by 25%. Right-click with the kit on the item, or hold both in your hands",
    "screen.crystalbound.guild.return_scroll": "Takes you to the last town you visited. Not during a fight",
    "screen.crystalbound.guild.hunters_campfire": "You wake up beside it after your next death, once. Not in arenas or temples",
    "screen.crystalbound.guild.hunters_cloak": "Shows everyone that you hunt with the guild. No bonus, and it goes over your armor",
    "screen.crystalbound.guild.alpha_trail": "Leads to the nearest Alpha",
    "screen.crystalbound.notes.weak": "Weak to %s",
    "screen.crystalbound.notes.page": "%s / %s",
    "screen.crystalbound.notes.empty": "Nobody came back to tell.",
    "message.crystalbound.guild.compass_found": "Your compass points to %s",
    "message.crystalbound.guild.compass_done": "The hunt is over. Your compass falls apart",
    "message.crystalbound.guild.no_temple": "The compass found no temple. You get your money back",
    "message.crystalbound.guild.no_camp": "There is no cult camp near here. You get your money back",
    "message.crystalbound.guild.focused": "You are focused enough already",
    "message.crystalbound.guild.nothing_to_repair": "Hold a worn item in your other hand",
    "message.crystalbound.guild.scroll_silent": "The scroll does not work here",
    "message.crystalbound.guild.no_town": "You have not been to a town yet",
    "message.crystalbound.guild.in_fight": "Not during a fight",
    "message.crystalbound.guild.no_campfire": "A campfire cannot burn here",
    "message.crystalbound.guild.no_room": "There is no room to sleep beside it",
    "message.crystalbound.guild.campfire": "You will wake up here after your next death",
    "message.crystalbound.guild.campfire_out": "The campfire has burned out",
}

# Boss, attack as in the Move of its fight: name, what to do. For a new boss only add its lines here.
NOTES = {
    "morrowick": {
        "snuff": ("Snuff", "Puts out a lantern. Stay near one that burns: in the dark you barely hurt it."),
        "slam": ("Slam", "Both arms and a wave. Step back."),
        "swipe": ("Swipe", "Sweeps the ground in front of it. Get behind it."),
        "embers": ("Embers", "Shakes fire from its branches. Watch the marks."),
        "stomp": ("Stomp", "Hits whoever stands at its feet."),
        "steal": ("Stolen Light", "Red mark: no shield helps. Run, then strike while it is dazed."),
        "moths": ("Moths", "They fly to the brightest light. Put it out to lose them."),
        "blackout": ("Blackout", "It hides among five lights. Strike the one that never flickers."),
    },
    "calligrave": {
        "ink": ("Ink", "Three strokes. The ink stays, so walk around it."),
        "copies": ("Paper Copies", "They glide at you. Step aside."),
        "dive": ("Crane: Dive", "Leave the lane."),
        "gale": ("Crane: Gale", "Sharp sheets, three times."),
        "clamp": ("Crab: Clamp", "Right, left, then both."),
        "scuttle": ("Crab: Scuttle", "Runs sideways, twice."),
        "cut": ("Blade: Cut", "Falls forward three times. Stay beside it."),
        "plunge": ("Blade: Plunge", "Falls on you, point down. Keep moving."),
        "unfold": ("Unfold", "Red mark: no shield helps. Run far."),
        "word": ("Word", "He writes what will happen. Run through the wet ink to cross it out."),
        "page": ("Turned Page", "Half the floor folds over. Stand on the fold, or where the page was."),
    },
    "cervane": {
        "gore": ("Gore", "Low swing of the antlers. Step back."),
        "stomp": ("Stomp", "Both front hooves. Get to its side."),
        "kick": ("Kick", "Do not stand behind it."),
        "charge": ("Charge", "Leave its lane."),
        "antlers": ("Antlers", "They grow in lines. Stand between them, twice."),
        "wisps": ("Wisps", "Three throws. The last falls all around you."),
        "herd": ("Herd", "Ghosts in lanes. Stand between two."),
        "run": ("Run", "Below half health it runs with the herd."),
        "stampede": ("Stampede", "The whole arena, three times. Find the gaps."),
        "hunt": ("Hunt", "It vanishes. Listen for its steps."),
        "ride": ("Ride", "Get onto a ghost and ride it into the stag."),
    },
    "mournhild": {
        "spade": ("Spade", "Comes down from above. Step aside."),
        "sweep": ("Sweep", "Goes around in front of it. Step back."),
        "graves": ("Graves", "The ground opens under you. Keep moving."),
        "raise": ("Raise", "Knights climb out of the graves. Strike them down."),
        "stones": ("Gravestones", "They fall from the sky. Watch the marks."),
        "coffin": ("Coffin", "Souls stream out of it. Get to its side."),
        "funeral": ("Funeral", "Red marks: no shield helps. Every grave bursts, so stay away from them."),
        "buried": ("Buried", "Strike to dig yourself out."),
        "bell": ("Bell", "Stand still while it sounds."),
    },
    "tzakuru": {
        "change": ("Masks", "An element each. The one that beats it breaks it."),
        "slam": ("Slam", "Both fists from above. Step back."),
        "palm": ("Palm", "Sweeps the ground in front of it."),
        "blaze": ("Fire", "Three waves of flames."),
        "roots": ("Plant", "Roots in lines. Stand between them."),
        "quake": ("Earth", "Three rings that spread."),
        "bolts": ("Lightning", "Strikes where you run."),
        "tide": ("Water", "Three waves."),
        "judge": ("Judgement", "All five masks in turn."),
        "command": ("Command", "Do what the mask shows: kneel, stand still or strike."),
        "scales": ("Scales", "They punish what you use most. Change your attacks."),
    },
    "horolith": {
        "rewind": ("Rewind", "The last three attacks again, in the same order."),
        "sweep": ("Sweep", "One arm goes around. Step back."),
        "toll": ("Toll", "The pendulum falls in front of it."),
        "hands": ("Hands", "Two hands of light turn. Let one pass and follow it."),
        "cogs": ("Cogs", "Wheels roll out of it. Step aside."),
        "chime": ("Chime", "Three strikes, three waves."),
        "skip": ("Skip", "It is gone and lands on you. Move."),
        "twelve": ("Twelve", "With the last hour, stay far away."),
        "frozen": ("Frozen Hour", "The darts hang still. Walk to the gap."),
        "longhand": ("Long Hand", "Jump over it, or climb it to the works."),
    },
    "skaelor": {
        "palm": ("Palm", "Comes from above. Step aside."),
        "sleeve": ("Sleeve", "Sweeps the ground. Step back."),
        "gale": ("Gale", "Pushes you to the edge. Crouch to hold on."),
        "breath": ("Breath", "Draws you in and bursts."),
        "strips": ("Strips", "Cloth cuts in lines. Stand between them."),
        "bell": ("Bell", "Three rings."),
        "sunder": ("Sunder", "Leave the platform that shakes."),
        "ascend": ("Ascent", "He falls from above. Watch the marks."),
        "updraft": ("Updraft", "Ride the wind up. Lightning strikes below."),
        "beads": ("Beads", "They follow you. A heavy hit sends them back."),
    },
    "vipressa": {
        "bite": ("Bite", "The snake at one side. Go to the other."),
        "snap": ("Snap", "Four bites in turn, then all at once."),
        "lash": ("Lash", "The coils hit all around her. Step back."),
        "spit": ("Spit", "Poison that stays on the ground."),
        "spray": ("Spray", "A stream from side to side."),
        "shed": ("Shed", "She leaves her skin, and it bursts. Keep away from it."),
        "nest": ("Nest", "Poison everywhere, and all snakes at once."),
        "five": ("Five Queens", "Only the real one breathes and has a shadow. Strike her."),
        "coil": ("Coil", "Climb over her body before it closes."),
    },
    "rosmarrow": {
        "cut": ("Cut", "Right, left, above. Perfect blocks bring it to its knees."),
        "duel": ("Duel", "Four strokes, and the last comes late."),
        "thrust": ("Thrust", "Runs at you. Step aside."),
        "whirl": ("Whirl", "Two turns of the sword. Step back."),
        "petals": ("Petals", "Fly from the blade. Do not get hit: every hit heals it."),
        "leap": ("Leap", "Falls on you. Leave the mark."),
        "garden": ("Garden", "Thorns all over the arena, then four strokes."),
        "high": ("High Guard", "A narrow blow. Step aside."),
        "low": ("Low Guard", "It sweeps the ground. Jump."),
        "side": ("Side Guard", "Wide and fast. Block it."),
        "feint": ("Feint", "The sword stops and strikes late. Wait for it."),
        "salute": ("Salute", "It bows. Bow too (sneak), and do not strike."),
    },
    "lethewyn": {
        "forget": ("Forget", "If she reaches you, you lose an ability for some seconds."),
        "willow": ("Willow", "Branches of one side, then the other."),
        "tide": ("Tide", "Below half health the water is deep. Stay on the large leaves."),
        "waves": ("Waves", "They run over the ground in turn."),
        "gaze": ("Gaze", "The portraits look at you. Leave their sight."),
        "grasp": ("Grasp", "Hands out of the water. Keep moving."),
        "remember": ("Remember", "Everything comes back at once. Watch the marks."),
        "screen": ("Screen", "She takes what you know. Strike the portrait that never changes."),
        "portraits": ("Portraits", "The one that never changes shows her next attack."),
    },
    "vhoor": {
        "clap": ("Clap", "Its highest hands, twice. No sound will warn you: watch the dust."),
        "reach": ("Reach", "One hand after the other. Keep moving."),
        "rake": ("Rake", "All arms of one side, then the other."),
        "cage": ("Cage", "Hands all around you, then one in the middle. Get out."),
        "vanish": ("Vanish", "It is gone and stands behind you."),
        "cry": ("Cry", "A cry that nobody hears. Watch the dust."),
        "silence": ("Silence", "Stripes over the whole arena. What was safe is not safe the next time."),
        "loud": ("Loudest", "It strikes what is loudest. Sneak, or shoot elsewhere."),
        "breath": ("Breath", "Do not move while a hand lies on you."),
    },
    "orrevane": {
        "smash": ("Smash", "Its lower arms, twice. Step back."),
        "wheel": ("Wheel", "It turns, and its light runs over the ground."),
        "lances": ("Lances", "Rays out of its core. Stand between them."),
        "dive": ("Dive", "Falls on the mark, twice. Leave it."),
        "stars": ("Stars", "They fall in rings. Find the gap."),
        "pull": ("Pull", "It pulls you in, then bursts. Run."),
        "zenith": ("Zenith", "Every star falls, then its own fire. Stay far away."),
        "orbit": ("Orbit", "Climb the pieces up to its core."),
        "collapse": ("Collapse", "Hide behind a cooled star."),
    },
}

O, B, H, D = (38, 26, 18), (128, 86, 50), (176, 126, 76), (88, 58, 34)
GOLD, GOLD_LIGHT, GOLD_DARK = (214, 166, 66), (252, 222, 132), (146, 100, 38)
GREEN, GREEN_LIGHT, GREEN_DARK = (74, 104, 52), (112, 146, 74), (46, 68, 36)
PAPER, PAPER_LIGHT, PAPER_DARK = (232, 214, 174), (250, 240, 212), (188, 160, 116)

SPRITES = {
    "rations": (["................", "....oooooooo....", "...obhhhhhhbo...", "...obbbbbbbbo...", "..orrrrrrrrrro..", "..obbhbbbbbbdo..", "..obhbwwbbbbdo..", "..obbwmmwbbbdo..",
                 "..obbwmmmwbbdo..", "..obbbwmmwbbdo..", "..obbbbwwbnbdo..", "..obbbbbbbbndo..", "..orrrrrrrrrro..", "..obdddddddddo..", "...oooooooooo...", "................"],
                dict(o=O, b=(196, 168, 116), h=(226, 204, 156), d=(154, 124, 80), r=GREEN, w=(244, 232, 206), m=(160, 70, 44), n=(226, 204, 156))),
    "boss_notes": (["................", "...oooooooooo...", "..olllllllllpo..", "..olppppppppqo..", "..olprrppppnqo..", "..olrrrrpnnnqo..", "..olrwrwrpppqo..", "..olrrrrrnnnqo..",
                    "..olprwrppppqo..", "..olppppppppqo..", "..olpnnnnnnpqo..", "..olppppppppqo..", "..olpnnnnpggqo..", "..olpppppgGgqo..", "..oqqqqqqqggo...", "...ooooooooo...."],
                   dict(o=O, l=PAPER_LIGHT, p=PAPER, q=PAPER_DARK, r=(164, 44, 36), w=(250, 236, 200), n=(150, 122, 86), g=GREEN, G=GREEN_LIGHT)),
    "camp_map": (["................", ".oooo......oooo.", ".olppooooooppqo.", ".olppppppppppqo.", ".olpgppppnppxqo.", ".olggppnnppxpqo.", ".olppppnpppppqo.", ".olppnnpprprpqo.",
                  ".olppnppprrppqo.", ".olpppppprrppqo.", ".olpwwpprprppqo.", ".olwppwpppppgqo.", ".olppppppppggqo.", ".oqqqppppppqqqo.", ".oooooqqqqooooo.", "......oooo......"],
                 dict(o=O, l=PAPER_LIGHT, p=PAPER, q=PAPER_DARK, g=GREEN_LIGHT, n=(150, 122, 86), r=(196, 48, 40), x=(150, 122, 86), w=(104, 150, 186))),
    "nether_map": (["................", ".oooo......oooo.", ".olppooooooppqo.", ".olppppppppppqo.", ".olpgppppnppxqo.", ".olggppnnppxpqo.", ".olppppnpppppqo.", ".olppnnpprprpqo.",
                  ".olppnppprrppqo.", ".olpppppprrppqo.", ".olpwwpprprppqo.", ".olwppwpppppgqo.", ".olppppppppggqo.", ".oqqqppppppqqqo.", ".oooooqqqqooooo.", "......oooo......"],
                 dict(o=O, l=(150, 66, 58), p=(112, 42, 42), q=(74, 26, 30), g=(236, 128, 44), n=(66, 22, 26), r=(255, 206, 96), x=(66, 22, 26), w=(236, 96, 30))),
    "focus_tonic": (["......oooo......", "......obdo......", ".....oohhoo.....", "......ogGo......", "......ogGo......", ".....ogyGGo.....", "....ogyyyyGo....", "...ogyYyyyyGo...",
                     "...oyYYyyyydo...", "...oyYyyyyydo...", "...oyyyywyydo...", "...oyyyyyyydo...", "....oyyyyydo....", ".....oddddo.....", "......oooo......", "................"],
                    dict(o=(30, 28, 52), b=B, d=(176, 96, 20), h=H, g=(226, 236, 246), G=(150, 170, 196), y=(250, 176, 44), Y=(255, 232, 140), w=(255, 248, 214))),
    "repair_kit": (["................", ".....oooooo.....", "....obo..obo....", "..oooooooooooo..", ".obhhhhhhhhhhbo.", ".obbbbbbbbbbbdo.", ".obbbbsssbbbbdo.", ".oddddsSsddddDo.",
                    ".oooooosSoooooo.", ".obbbboSsobbbdo.", ".obbbbbooobbbdo.", ".obnnbbbbbbnndo.", ".obnnbbbbbbnndo.", ".odddddddddddDo.", "..oooooooooooo..", "................"],
                   dict(o=O, b=(150, 62, 44), h=(196, 98, 66), d=(108, 42, 34), D=(84, 32, 28), s=(170, 178, 192), S=(228, 234, 242), n=GOLD)),
    "return_scroll": (["................", "..ooo...........", ".ohbdoooooooo...", ".obhdlllllllpo..", "..ooolppppppqo..", "....olpptpppqo..", "....olpttTppqo..", "....olttttTpqo..",
                       "....olpTttTpqo..", "....olpTooTpqo..", "....olpTooTpqo..", "....olppppppqoo.", "....olppnnppohbo", "....oqqqqqqqobdo", ".....ooooooooooo", "................"],
                      dict(o=O, l=PAPER_LIGHT, p=PAPER, q=PAPER_DARK, h=GOLD_LIGHT, b=GOLD, d=GOLD_DARK, t=(74, 150, 186), T=(44, 96, 142), n=(150, 122, 86))),
    "hunters_campfire": (["................", ".......oy.......", ".o....oyyo....o.", ".oooooyYyooooooo", ".o...oyYYyo...o.", ".o..oyYwYyro..o.", ".o..orYwwYyo..o.", ".o.oryYwwYyro.o.",
                          ".o.orryYYyrro.o.", ".oo.orryyrroooo.", ".oboorrrrroobdo.", ".ohbboorrobbddo.", "..oohbbbbbbdoo..", ".obbdoobboohbbo.", ".odoo.oddo.oodo.", "................"],
                         dict(o=(52, 34, 22), b=B, h=H, d=D, r=(222, 74, 26), y=(250, 146, 34), Y=(255, 212, 76), w=(255, 246, 196))),
    "hunters_cloak": (["......oooo......", "....oogGGgoo....", "...ogGoooohgo...", "...ogobbbbogo...", "..oggohyyhoggo..", "..oGgGoyyoGggo..", ".ogGggGooGggddo.", ".ogGgggGgggdddo.",
                       ".ogGggdgggdgddo.", ".ogGggdgggdgddo.", "oggGgdggGgdggddo", "oggGgdggGgdggddo", "oggGgdggGgdggddo", "oyyyyyyyyyyyyyyo", ".oooggddggddooo.", "....oooooooo...."],
                      dict(o=(26, 34, 22), g=GREEN, G=GREEN_LIGHT, h=GOLD_DARK, d=GREEN_DARK, b=(22, 20, 18), y=GOLD)),
}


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
                if radius >= 7.6:
                    continue
                light = 1.2 - (x + y) / 34
                along, beside = cx * dx + cy * dy, abs(cx * dy - cy * dx)
                if radius > 6.5:
                    pixel = shade((52, 34, 20), light)
                elif radius > 5.2:
                    pixel = shade(GOLD, light * 1.05)
                elif abs(along) < 4.9 and beside < 0.8:
                    pixel = (222, 58, 40, 255) if along > 0 else (246, 236, 212, 255)
                elif max(abs(cx), abs(cy)) > 4 and min(abs(cx), abs(cy)) < 1:
                    pixel = shade(GOLD_LIGHT, 0.9)
                else:
                    pixel = shade(GREEN_DARK, light)
                img.putpixel((x, y), pixel)
        name = f"hunters_compass_{number:02}"
        save(img, f"item/{name}.png")
        write(assets / f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"crystalbound:item/{name}"}})
    entries = [{"model": {"type": "minecraft:model", "model": f"crystalbound:item/hunters_compass_{(16 + i) % 32:02}"}, "threshold": max(0, i - 0.5)} for i in range(33)]
    write(assets / "items/hunters_compass.json", {"model": {"type": "minecraft:range_dispatch", "property": "minecraft:compass", "target": "lodestone", "scale": 32, "entries": entries}})


def head(d, x, y, main, light):
    """The sign of the guild, 10 by 9: antlers over an arrowhead."""
    for px, py in ((0, 0), (0, 1), (1, 2), (2, 0), (2, 1), (2, 2), (3, 3), (9, 0), (9, 1), (8, 2), (7, 0), (7, 1), (7, 2), (6, 3)):
        d.point((x + px, y + py), fill=main)
    for row, half in enumerate((2, 2, 1, 1, 1)):
        d.line((x + 5 - half, y + 4 + row, x + 4 + half, y + 4 + row), fill=main)
        d.point((x + 5 - half, y + 4 + row), fill=light)


def cloak():
    """In the layout of a cape: 10 wide, 16 high, 1 deep."""
    rng = random.Random(4)
    img = Image.new("RGBA", (64, 32))
    for x in range(22):
        for y in range(17):
            fold = 1.12 if x % 4 == 1 else 0.86 if x % 4 == 3 else 1
            img.putpixel((x, y), shade(GREEN if x < 11 else GREEN_DARK, fold * rng.uniform(0.94, 1.06) * (1.1 - y * 0.014)))
    d = ImageDraw.Draw(img)
    d.rectangle((0, 15, 21, 15), fill=GOLD)
    d.rectangle((0, 16, 21, 16), fill=shade(GREEN_DARK, 0.8))
    # Fur at the neck
    for x in range(22):
        for y in range(1, 4 if x % 3 else 3):
            img.putpixel((x, y), shade((134, 104, 74), rng.uniform(0.8, 1.2)))
    head(d, 1, 5, GOLD, GOLD_LIGHT)
    save(img, "entity/hunters_cloak.png")


def campfire(assets, data):
    """The logs and the fire of Minecraft under a spit with a kettle."""
    write(assets / "models/block/hunters_campfire.json", {"parent": "minecraft:block/template_campfire", "textures": {"fire": "minecraft:block/campfire_fire", "lit_log": "minecraft:block/campfire_log_lit"}})
    rng = random.Random(6)
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            img.putpixel((x, y), shade((96, 66, 40) if y < 8 else (62, 64, 72), rng.uniform(0.86, 1.12) * (1.25 if y in (8, 9) else 1)))
    save(img, "block/hunters_campfire.png")

    def box(low, high, row):
        size = [high[i] - low[i] for i in range(3)]
        faces = {}
        for side, (a, b) in dict(north=(0, 1), south=(0, 1), east=(2, 1), west=(2, 1), up=(0, 2), down=(0, 2)).items():
            w, h = size[a], size[b]
            # Long sides lie along the texture.
            faces[side] = {"uv": [0, row, min(16, max(w, h)), row + min(w, h, 7)], "texture": "#all", **({"rotation": 90} if h > w else {})}
        return {"from": low, "to": high, "faces": faces}
    boxes = [box([0, 0, 7], [1.5, 16, 8.5], 0), box([14.5, 0, 7], [16, 16, 8.5], 0), box([0, 14, 7.2], [16, 15.2, 8.3], 1),
             box([7.5, 12, 7.5], [8.5, 14, 8.5], 9), box([5.5, 7.5, 5.5], [10.5, 11.5, 10.5], 9), box([5, 11, 5], [11, 12, 11], 8)]
    write(assets / "models/block/hunters_campfire_spit.json", {"parent": "minecraft:block/block", "textures": {"particle": "crystalbound:block/hunters_campfire", "all": "crystalbound:block/hunters_campfire"},
          "elements": boxes})
    write(assets / "blockstates/hunters_campfire.json", {"multipart": [{"apply": {"model": "crystalbound:block/hunters_campfire"}}, {"apply": {"model": "crystalbound:block/hunters_campfire_spit"}}]})
    write(data / "loot_table/blocks/hunters_campfire.json", {"type": "minecraft:block", "pools": [{
        "rolls": 1, "entries": [{"type": "minecraft:item", "name": "crystalbound:hunters_campfire"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


def shop():
    """A counter of dark wood under a green banner. Below it the small pictures of the money."""
    rng = random.Random(11)
    img = Image.new("RGBA", (256, 256))
    w, h = 256, 206
    for x in range(w):
        for y in range(h):
            edge = min(x, y, w - 1 - x, h - 1 - y)
            plank = 0.8 if y % 23 == 1 else 1
            color = (74, 50, 30) if edge < 5 else (98, 68, 42)
            img.putpixel((x, y), shade(color, plank * rng.uniform(0.93, 1.07) * (1.35 if edge == 1 else 0.6 if edge in (0, 4) else 1)))
    d = ImageDraw.Draw(img)
    # The banner behind the title
    for x in range(5, 251):
        for y in range(5, 23):
            img.putpixel((x, y), shade(GREEN_DARK, (1.1 if x % 6 < 3 else 0.95) * rng.uniform(0.95, 1.05)))
    d.line((5, 22, 250, 22), fill=GOLD)
    d.line((5, 23, 250, 23), fill=GOLD_DARK)
    # The purse
    d.rectangle((84, 7, 163, 19), fill=(34, 26, 18), outline=GOLD_DARK)
    # The sheet with the descriptions
    d.rectangle((9, 163, 247, 200), fill=(40, 28, 18))
    for x in range(8, 247):
        for y in range(161, 199):
            img.putpixel((x, y), shade(PAPER, rng.uniform(0.97, 1.02) * (0.86 if x in (8, 246) or y in (161, 198) else 1)))
    for x, y in ((8, 161), (246, 161), (8, 198), (246, 198)):
        img.putpixel((x, y), (40, 28, 18, 255))
    head(d, 232, 185, (196, 170, 120), (206, 182, 134))
    # Emerald and medallion, 9 by 9
    pictures = [["...ooo...", "..ohhgo..", ".ohGggdo.", ".ohGggdo.", ".ohGggdo.", ".ohGggdo.", ".ohgggdo.", "..ogddo..", "...ooo..."],
                ["..ooooo..", ".ohhhhgo.", "ohgnnnggo", "ohnnsnndo", "ohnsssndo", "ohnnsnndo", "oggnnnddo", ".oggdddo.", "..ooooo.."]]
    for n, colors in enumerate((dict(o=(10, 62, 28), h=(150, 246, 176), G=(60, 214, 106), g=(28, 174, 74), d=(14, 116, 48)),
                                dict(o=(70, 46, 14), h=(255, 232, 150), g=(222, 172, 66), d=(158, 110, 40), n=(28, 38, 84), s=(226, 240, 255)))):
        for y, row in enumerate(pictures[n]):
            for x, dot in enumerate(row):
                if dot != ".":
                    img.putpixel((n * 10 + x, 210 + y), colors[dot] + (255,))
    save(img, "gui/guild.png")


def notes():
    """An open book, two pages of 108 pixels for the text."""
    rng = random.Random(12)
    img = Image.new("RGBA", (256, 256))
    w, h = 256, 200
    d = ImageDraw.Draw(img)
    d.rounded_rectangle((0, 0, w - 1, h - 1), 4, fill=(66, 42, 26), outline=(36, 22, 14))
    d.rounded_rectangle((1, 1, w - 2, h - 2), 3, outline=(112, 76, 46))
    for x in range(5, w - 5):
        for y in range(5, h - 5):
            fold = abs(x - 127.5)
            light = 1 - 0.32 * math.exp(-fold / 5) - (0.08 if x in (5, w - 6) or y in (5, h - 6) else 0)
            img.putpixel((x, y), shade(PAPER, light * rng.uniform(0.97, 1.02)))
    for x, y, r in ((226, 180, 9), (34, 188, 5)):
        for px in range(x - r, x + r + 1):
            for py in range(y - r, y + r + 1):
                if r - 1.5 < math.hypot(px - x, py - y) < r and 5 <= py < h - 5:
                    img.putpixel((px, py), shade(PAPER, 0.88))
    for x, y in ((3, 3), (w - 9, 3), (3, h - 9), (w - 9, h - 9)):
        d.rectangle((x - 2, y - 2, x + 7, y + 7), fill=GOLD_DARK)
        d.rectangle((x - 1, y - 1, x + 6, y + 6), fill=GOLD)
        d.rectangle((x + (2 if x < 99 else 0), y + (2 if y < 99 else 0), x + (7 if x < 99 else 5), y + (7 if y < 99 else 5)), fill=shade(PAPER, 0.92))
    save(img, "gui/boss_notes.png")


def main():
    assets, data = RES / "assets/crystalbound", RES / "data/crystalbound"
    for name, (rows, colors) in SPRITES.items():
        assert all(len(row) == 16 for row in rows) and len(rows) == 16, (name, [(i, len(row)) for i, row in enumerate(rows) if len(row) != 16], len(rows))
        sprite(f"item/{name}.png", rows, colors)
        item(assets, name)
    compass(assets)
    cloak()
    campfire(assets, data)
    shop()
    notes()
    texts = dict(TEXTS)
    for boss, moves in NOTES.items():
        for move, (name, text) in moves.items():
            texts[f"notes.crystalbound.{boss}.{move}"] = name
            texts[f"notes.crystalbound.{boss}.{move}.text"] = text
    lang_file = assets / "lang/en_us.json"
    write(lang_file, json.loads(lang_file.read_text()) | texts)
    print(len(SPRITES) + 1, "items,", sum(map(len, NOTES.values())), "notes")


if __name__ == "__main__":
    main()
