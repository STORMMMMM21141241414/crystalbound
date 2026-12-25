"""The data of the three cities: the land of Thornwall, the looks of the people, goods and screens, and all texts.

    python3 tools/cities.py

The cities themselves are drawn in Java, see the package city.plan.
"""
import json
import math
import random
from pathlib import Path

from PIL import Image, ImageDraw

from loot import item
from make_textures import save, shade, sprite

RES = Path(__file__).parent.parent / "src/main/resources"
ASSETS = RES / "assets/crystalbound"
DATA = RES / "data/crystalbound"

ORES = ["dirt", "gravel", "granite_upper", "granite_lower", "diorite_upper", "diorite_lower", "andesite_upper", "andesite_lower", "tuff", "coal_upper", "coal_lower", "iron_upper", "iron_middle",
        "iron_small", "gold", "gold_lower", "redstone", "redstone_lower", "diamond", "diamond_medium", "diamond_large", "diamond_buried", "lapis", "lapis_buried", "copper"]


def write(path, data):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n")


def biome():
    """Thornwall lies in fog. Nothing grows here by itself and no monsters appear, the plan of the city has everything."""
    write(DATA / "worldgen/biome/thornwall.json", {
        "attributes": {
            "minecraft:visual/sky_color": "#8fb0c8",
            "minecraft:visual/fog_color": "#c4d2d8",
            "minecraft:visual/fog_start_distance": 24.0,
            "minecraft:visual/fog_end_distance": 300.0,
            "minecraft:visual/sky_fog_end_distance": 340.0,
        },
        "carvers": ["minecraft:cave", "minecraft:cave_extra_underground", "minecraft:canyon"],
        "downfall": 0.8,
        "effects": {"water_color": "#3f6fa8", "grass_color": "#6f9a55", "foliage_color": "#5f8f4a", "dry_foliage_color": "#8f7a4a"},
        "features": [[], ["minecraft:lake_lava_underground"], ["minecraft:amethyst_geode"], ["minecraft:monster_room", "minecraft:monster_room_deep"], [], [],
                     ["minecraft:ore_" + ore for ore in ORES], [], [], [], []],
        "has_precipitation": True,
        "spawn_costs": {},
        "spawners": {"ambient": [], "axolotls": [], "creature": [], "misc": [], "monster": [], "underground_water_creature": [], "water_ambient": [], "water_creature": []},
        "temperature": 0.5,
    })


TEXTS = {
    "biome.crystalbound.thornwall": "Thornwall",
    "city.crystalbound.cairnhold": "Cairnhold",
    "city.crystalbound.thornwall": "Thornwall",
    "city.crystalbound.bellmere": "Bellmere",
    "city.crystalbound.cairnhold.entry": "The city of the smiths",
    "city.crystalbound.thornwall.entry": "The city of the hunters",
    "city.crystalbound.bellmere.entry": "The city of trade and books",
    # ---- people ----
    "entity.crystalbound.caravaner": "Caravan Driver",
    "entity.crystalbound.city_guard": "Guard",
    "entity.crystalbound.city_person": "Citizen",
    "entity.crystalbound.net": "Net",
    "entity.crystalbound.city_person.named": "%s, %s",
    "entity.crystalbound.city_person.citizen": "Citizen",
    "entity.crystalbound.city_person.general": "Shopkeeper",
    "entity.crystalbound.city_person.bakery": "Baker",
    "entity.crystalbound.city_person.inn": "Innkeeper",
    "entity.crystalbound.city_person.essence": "Essence Changer",
    "entity.crystalbound.city_person.bank": "Banker",
    "entity.crystalbound.city_person.caravan": "Caravan Master",
    "entity.crystalbound.city_person.smith": "Master Smith",
    "entity.crystalbound.city_person.dyer": "Armor Dyer",
    "entity.crystalbound.city_person.fletcher": "Fletcher and Trapper",
    "entity.crystalbound.city_person.arena": "Master of the Arena",
    "entity.crystalbound.city_person.library": "Librarian",
    "entity.crystalbound.city_person.stall": "Trader",
    "entity.crystalbound.city_person.guild_master": "Guild Master",
    "entity.crystalbound.city_person.guild_smith": "Guild Smith",
    "entity.crystalbound.city_person.examiner": "Examiner of the Guild",
    "entity.crystalbound.city_person.captain": "Captain of the Watch",
    "entity.crystalbound.city_person.guard": "Guard",
    "entity.crystalbound.city_person.archer": "Archer",
    "entity.crystalbound.city_person.tavern": "Tavern Keeper",
    "entity.crystalbound.city_person.traveler": "Traveling Smith",
    "entity.crystalbound.city_person.trapper": "Trapper",
    "entity.crystalbound.city_person.trader": "Trader",
    "entity.crystalbound.city_person.craftsman": "Craftsman",
    "entity.crystalbound.city_person.gardener": "Gardener",
    # ---- villages that grow ----
    "village.crystalbound.stage.village": "Village",
    "village.crystalbound.stage.market": "Market village",
    "village.crystalbound.stage.town": "Protected town",
    "village.crystalbound.caravan_stop": "Caravan stop",
    "village.crystalbound.tavern": "Tavern",
    "village.crystalbound.shop": "City shop",
    "village.crystalbound.workshop": "Workshop",
    "village.crystalbound.guard_house": "Guard house",
    "village.crystalbound.garden": "Garden",
    "village.crystalbound.home": "Home",
    "message.crystalbound.village.stage": "%s has become a %s! New buildings appear overnight",
    "message.crystalbound.village.built": "Something new stands in %s: %s",
    "message.crystalbound.village.wall": "A wall protects %s now",
    "sign.crystalbound.lot.1": "Please clear",
    "sign.crystalbound.lot.2": "this place for",
    "sign.crystalbound.lot.3": "Thank you!",
    "sign.crystalbound.home": "Home of",
    "message.crystalbound.home.price": "This home costs %s emeralds",
    "message.crystalbound.home.sure": "Click again to buy this home for %s emeralds",
    "message.crystalbound.home.bought": "This home in %s is yours now, with its bed and its chests",
    "message.crystalbound.home.yours": "This is your home",
    "message.crystalbound.home.sold": "This home belongs to somebody else",
    "message.crystalbound.home.not_yours": "This home is for sale. Click the sign to buy it",
    "message.crystalbound.city.village_guard": "Stay behind us. We hold this village.",
    "hud.crystalbound.raid": "Cult raid on %s",
    "message.crystalbound.raid": "The bell rings!",
    "message.crystalbound.raid.text": "The cult attacks %s",
    "message.crystalbound.raid.wave": "Wave %s of %s",
    "message.crystalbound.raid.won": "The village is saved",
    "message.crystalbound.raid.won.text": "Everything costs %s%% less for a day",
    "message.crystalbound.raid.saved": "%s is saved from the cult",
    "message.crystalbound.raid.lost": "The cult has raided %s. The shops are closed for a day",
    "message.crystalbound.raid.closed": "Closed today, after the raid",
    "message.crystalbound.raid.hiding": "Not now! The cult is here!",
    "message.crystalbound.rumor.wait": "Let me think. Where was it...",
    "message.crystalbound.rumor.nothing": "The keeper has heard nothing new today",
    "message.crystalbound.rumor.arena": "They say there is a strange arena, %2$s blocks from here. It is on your City Map now",
    "message.crystalbound.rumor.alpha": "Somebody has seen a %s, about %s blocks from here. It is on your City Map now",
    "message.crystalbound.rumor.camp": "Men in dark robes have a camp, %2$s blocks from here. It is on your City Map now",
    "message.crystalbound.rumor.near": "%s is close",
    "screen.crystalbound.map.rumor": "A Rumor",
    "screen.crystalbound.map.rumor.text": "The purple sign is what the keeper has told you.",
    "screen.crystalbound.map.arena": "Arena",
    "screen.crystalbound.map.camp": "Camp of the cult",
    "screen.crystalbound.shop.tavern": "Tavern",
    "screen.crystalbound.shop.tavern.text": "Sit down. Who has walked far has much to tell.",
    "screen.crystalbound.shop.tavern.rumor": "What is new?",
    "screen.crystalbound.shop.tavern.rumor.text": "One rumor each day. It marks a place on your map",
    "screen.crystalbound.shop.tavern.rumor.heard": "Come back tomorrow for another one",
    "screen.crystalbound.shop.traveler": "Traveling Smith",
    "screen.crystalbound.shop.traveler.text": "From the forges of Cairnhold. Simple armor and good repairs.",
    "screen.crystalbound.shop.trapper": "Trapper",
    "screen.crystalbound.shop.trapper.text": "Bait, arrows and nets from Thornwall.",
    "screen.crystalbound.shop.trader": "Trader",
    "screen.crystalbound.shop.trader.text": "Food, seeds, and one Recipe Scroll every week.",
    "screen.crystalbound.shop.trader.week": "One a week",
    "screen.crystalbound.shop.trader.next_week": "Next week",
    "screen.crystalbound.shop.workshop": "Workshop",
    "screen.crystalbound.shop.workshop.text": "Bring 10 hides or 10 claws. Tomorrow you get a finished piece.",
    "screen.crystalbound.shop.workshop.hide": "Something to wear",
    "screen.crystalbound.shop.workshop.hide.text": "A light piece of armor, ready tomorrow",
    "screen.crystalbound.shop.workshop.claw": "Something to fight with",
    "screen.crystalbound.shop.workshop.claw.text": "A simple weapon, ready tomorrow",
    "screen.crystalbound.shop.workshop.working": "We work on it",
    "screen.crystalbound.shop.workshop.wait": "Your piece is ready tomorrow morning",
    "screen.crystalbound.shop.workshop.ready": "It is finished. Take it!",
    "screen.crystalbound.shop.garden": "Town Garden",
    "screen.crystalbound.shop.garden.text": "Nobody goes hungry here.",
    "screen.crystalbound.shop.garden.basket": "A basket of food",
    "screen.crystalbound.shop.garden.basket.text": "Free for you, once a day",
    "screen.crystalbound.shop.garden.tomorrow": "Come back tomorrow",
    "message.crystalbound.city.safe": "You are safe in %s. The watch protects you",
    "message.crystalbound.city.unsafe": "You leave the protection of the city",
    "message.crystalbound.city.not_here": "This would change the city",
    "message.crystalbound.city.hello.morning.0": "Good morning!",
    "message.crystalbound.city.hello.morning.1": "Early on your feet, traveler!",
    "message.crystalbound.city.hello.morning.2": "The bread is still warm today.",
    "message.crystalbound.city.hello.morning.3": "What a fine morning.",
    "message.crystalbound.city.hello.day.0": "Hello, traveler!",
    "message.crystalbound.city.hello.day.1": "Good day to you!",
    "message.crystalbound.city.hello.day.2": "Welcome! Look around.",
    "message.crystalbound.city.hello.day.3": "Nice to see a hunter here.",
    "message.crystalbound.city.hello.evening.0": "Good evening!",
    "message.crystalbound.city.hello.evening.1": "Come to the inn, there is music.",
    "message.crystalbound.city.hello.evening.2": "A quiet evening. As it should be.",
    "message.crystalbound.city.hello.evening.3": "Rest your feet, you are safe here.",
    "message.crystalbound.city.hello.guard.0": "All quiet here.",
    "message.crystalbound.city.hello.guard.1": "You are safe within these walls.",
    "message.crystalbound.city.hello.guard.2": "We keep watch. You can rest.",
    "message.crystalbound.city.hello.guard.3": "Good to see you, hunter.",
    "message.crystalbound.city.child.0": "Catch me!",
    "message.crystalbound.city.child.1": "You are it!",
    "message.crystalbound.city.child.2": "I am a great hunter! Roar!",
    "message.crystalbound.city.child.3": "Wait for me!",
    "message.crystalbound.city.child.4": "Look, a hunter!",
    "message.crystalbound.city.child.5": "Last one there is a slime!",
    "message.crystalbound.city.call.0": "Fresh today! Come and see!",
    "message.crystalbound.city.call.1": "The best price in the whole city!",
    "message.crystalbound.city.call.2": "Have a look, it costs nothing!",
    "message.crystalbound.city.call.3": "Only a few left!",
    "message.crystalbound.city.call.4": "Straight from the fields!",
    "message.crystalbound.city.call.5": "Step closer, traveler!",
    "message.crystalbound.city.buy.0": "I will take this one.",
    "message.crystalbound.city.buy.1": "That looks good!",
    "message.crystalbound.city.buy.2": "Thank you, see you tomorrow!",
    "message.crystalbound.city.buy.3": "A fair price.",
    "message.crystalbound.city.listen.0": "What a lovely tune!",
    "message.crystalbound.city.listen.1": "One more, please!",
    "message.crystalbound.city.listen.2": "I know this song!",
    "message.crystalbound.city.chat.0.a": "Did you hear the bell this morning?",
    "message.crystalbound.city.chat.0.b": "I was still in bed.",
    "message.crystalbound.city.chat.1.a": "My roof leaks again.",
    "message.crystalbound.city.chat.1.b": "Ask the craftsman. He owes me a favor.",
    "message.crystalbound.city.chat.2.a": "A hunter came back with a trophy today.",
    "message.crystalbound.city.chat.2.b": "I saw it! It was as big as a cart.",
    "message.crystalbound.city.chat.3.a": "Is your son still playing in the street?",
    "message.crystalbound.city.chat.3.b": "Until the lamps are lit, as always.",
    "message.crystalbound.city.chat.4.a": "The watch walked by three times tonight.",
    "message.crystalbound.city.chat.4.b": "That is why I sleep so well.",
    "message.crystalbound.city.chat.5.a": "I found a hair in my bread.",
    "message.crystalbound.city.chat.5.b": "That was from the cat. It sleeps on the flour.",
    "message.crystalbound.city.chat.6.a": "Are you coming to the inn tonight?",
    "message.crystalbound.city.chat.6.b": "Only if the bard plays the old song.",
    "message.crystalbound.city.chat.7.a": "They say something fell from the stars.",
    "message.crystalbound.city.chat.7.b": "They say many things after three cups.",
    "message.crystalbound.city.chat.8.a": "The caravan is late.",
    "message.crystalbound.city.chat.8.b": "The road is long. They will come.",
    "message.crystalbound.city.chat.9.a": "New shoes?",
    "message.crystalbound.city.chat.9.b": "From the market. They still hurt.",
    "message.crystalbound.city.chat.10.a": "I would never leave these walls.",
    "message.crystalbound.city.chat.10.b": "My cousin did. He sells fish now.",
    "message.crystalbound.city.chat.11.a": "It smells of fresh bread.",
    "message.crystalbound.city.chat.11.b": "Then we should hurry.",
    "entity.crystalbound.city_person.bard": "Bard",
    "entity.crystalbound.city_person.child": "Child",
    "message.crystalbound.city.bard": "Any wishes? I know three songs, and I play all of them every day.",
    "message.crystalbound.city.sleeps": "Zzz...",
    "message.crystalbound.city.wanted": "Get away from me! Guards!",
    "message.crystalbound.city.wanted_guard": "You will come with us!",
    "message.crystalbound.city.no_caravan": "I do not drive a murderer. Not here and not in any other city.",
    "message.crystalbound.city.smith": "The fire of the great forge is not hot enough yet. Come back later.",
    "message.crystalbound.city.guard.0": "Nothing gets past these walls.",
    "message.crystalbound.city.guard.1": "Keep your weapon away from our people.",
    "message.crystalbound.city.guard.2": "The captain stands at the gate, if you need him.",
    "message.crystalbound.city.talk.cairnhold.0": "Hear the hammers? They only stop at night.",
    "message.crystalbound.city.talk.cairnhold.1": "The Hall of the Forge is deep in the mountain. Just follow the stairs.",
    "message.crystalbound.city.talk.cairnhold.2": "Water comes from the mountain, over the great bridge.",
    "message.crystalbound.city.talk.cairnhold.3": "The dyer can make any armor blue. Or pink.",
    "message.crystalbound.city.talk.cairnhold.4": "If you want the best gear, ask the Master Smith.",
    "message.crystalbound.city.talk.thornwall.0": "We were all hunters once. Some of us still are.",
    "message.crystalbound.city.talk.thornwall.1": "In the arena you can fight old enemies again.",
    "message.crystalbound.city.talk.thornwall.2": "You get used to the fog. The beasts do not like it.",
    "message.crystalbound.city.talk.thornwall.3": "The great map in the Hall of the Hunt shows every Alpha seen today.",
    "message.crystalbound.city.talk.thornwall.4": "Count the towers if you like. I always stop at ten.",
    "message.crystalbound.city.talk.bellmere.0": "When the bell rings, the market opens.",
    "message.crystalbound.city.talk.bellmere.1": "The stalls have something new every day.",
    "message.crystalbound.city.talk.bellmere.2": "The library buys scrolls you have no use for.",
    "message.crystalbound.city.talk.bellmere.3": "In the Hall of Records you can read about every great beast.",
    "message.crystalbound.city.talk.bellmere.4": "I got lost in these streets twice today, and I live here.",
    # ---- crime ----
    "screen.crystalbound.wanted": "Wanted in %s",
    "screen.crystalbound.wanted.hit": "Pay at the gate or stay away for 20 minutes",
    "screen.crystalbound.wanted.kill": "All guards hunt you. Pay at the gate",
    "message.crystalbound.city.forgotten": "Nobody looks for you in %s anymore",
    "message.crystalbound.city.settled": "You have paid. Nobody looks for you in %s anymore",
    "message.crystalbound.city.netted": "A net! You cannot glide or blink",
    "message.crystalbound.city.too_large": "It is too large for a net",
    "message.crystalbound.city.leaving": "The caravan takes you to %s",
    "message.crystalbound.city.bed": "You will wake up here after your next death",
    "message.crystalbound.city.baited": "Alphas can smell you for 10 minutes",
    "message.crystalbound.city.sharp": "Your weapons are sharp for 10 minutes",
    "message.crystalbound.city.flare": "%s has lit a signal flare in the %s, %s blocks away",
    "message.crystalbound.city.no_alpha": "No Alpha lives here",
    "message.crystalbound.city.lure": "Something has heard the call. It will come soon",
    "message.crystalbound.city.no_trophy": "You have not beaten a boss of the temples yet",
    # ---- shops ----
    "screen.crystalbound.shop.nothing": "Nothing here right now",
    "screen.crystalbound.shop.blocks": "%s blocks",
    "screen.crystalbound.shop.general": "General Store",
    "screen.crystalbound.shop.general.text": "Everything you need on the road, and some things you do not.",
    "screen.crystalbound.shop.general.goods": "Goods",
    "screen.crystalbound.shop.general.boxes": "Shulker Boxes",
    "screen.crystalbound.shop.general.shulkers": "Each holds 27 stacks and keeps them when you take it along.",
    "screen.crystalbound.shop.bakery": "Bakery",
    "screen.crystalbound.shop.bakery.text": "Fresh from the oven, every morning.",
    "screen.crystalbound.shop.inn": "Inn",
    "screen.crystalbound.shop.inn.text": "Warm food and a soft bed.",
    "screen.crystalbound.shop.inn.bed": "A bed for the night",
    "screen.crystalbound.shop.inn.bed.text": "Sleep here if it is night. After a death you wake up beside this bed.",
    "screen.crystalbound.shop.essence": "Essence Exchange",
    "screen.crystalbound.shop.essence.text": "Give %s essences of one element and get 1 of another.",
    "screen.crystalbound.shop.essence.pay": "You pay with %s",
    "screen.crystalbound.shop.bank": "Bank of the Three Cities",
    "screen.crystalbound.shop.caravan": "Caravan Station",
    "screen.crystalbound.shop.caravan.text": "We go to the other cities and to every village you have been to.",
    "screen.crystalbound.shop.caravan.trip": "A safe journey to %s",
    "screen.crystalbound.shop.dyer": "Armor Dyer",
    "screen.crystalbound.shop.dyer.text": "Put your armor on, then choose a piece. Only its look changes.",
    "screen.crystalbound.shop.dyer.choose": "Choose a color for this piece",
    "screen.crystalbound.shop.dyer.color": "Color the piece you have chosen",
    "screen.crystalbound.shop.dyer.wash": "Wash it off",
    "screen.crystalbound.shop.dyer.wash.text": "The piece looks as it did before. It costs nothing.",
    "screen.crystalbound.shop.fletcher": "Fletcher and Trapper",
    "screen.crystalbound.shop.fletcher.text": "Special arrows, traps, and bait for the great Alphas.",
    "screen.crystalbound.shop.arena": "Arena of Trials",
    "screen.crystalbound.shop.arena.text": "Fight a boss you have beaten once more. No loot, but we stop the time. If you fall, you wake up here.",
    "screen.crystalbound.shop.arena.trial": "Beat it within %s min %s s",
    "screen.crystalbound.shop.arena.never": "No time yet",
    "screen.crystalbound.shop.library": "Library",
    "screen.crystalbound.shop.library.text": "We buy Recipe Scrolls and sell one of your choice each day.",
    "screen.crystalbound.shop.library.bring": "Sell: %s",
    "screen.crystalbound.shop.library.bring.text": "The library has room for one more copy",
    "screen.crystalbound.shop.library.sell": "Teaches you the recipes of this realm",
    "screen.crystalbound.shop.library.known": "Known",
    "screen.crystalbound.shop.library.one": "One a day",
    "screen.crystalbound.shop.library.tomorrow": "Tomorrow",
    "screen.crystalbound.shop.stall": "Market Stall",
    "screen.crystalbound.shop.stall.text": "Tomorrow I will have something else.",
    "screen.crystalbound.shop.stall.blocks": "Building blocks, always in stock: 16 for one emerald.",
    "screen.crystalbound.shop.stall.today": "Today",
    "screen.crystalbound.shop.stall.wood": "Wood",
    "screen.crystalbound.shop.stall.stone": "Stone",
    "screen.crystalbound.shop.stall.colors": "Colors",
    "screen.crystalbound.shop.stall.wool": "Wool",
    "screen.crystalbound.shop.stall.glass": "Glass",
    "screen.crystalbound.shop.notes": "Records of the Great Beasts",
    "screen.crystalbound.shop.notes.text": "Everybody may read them here for free.",
    "screen.crystalbound.shop.guild": "Hunter Guild",
    "screen.crystalbound.shop.guild.new": "Special goods",
    "screen.crystalbound.shop.guild.rank": "You are a %s with %s renown. Your discount: %s%%",
    "screen.crystalbound.shop.repair": "Guild Smith",
    "screen.crystalbound.shop.repair.text": "One price, however bad it looks.",
    "screen.crystalbound.shop.repair.all": "Repair everything",
    "screen.crystalbound.shop.repair.all.text": "Your armor and what you hold in both hands",
    "screen.crystalbound.shop.repair.whole": "Nothing you wear is damaged",
    "screen.crystalbound.shop.captain": "The Watch",
    "screen.crystalbound.shop.captain.welcome": "Welcome to %s. Behave, and we will get along.",
    "screen.crystalbound.shop.captain.hit": "You have hurt one of our people. Pay, and we forget it.",
    "screen.crystalbound.shop.captain.kill": "Somebody died because of you. Only a high price can settle this.",
    "screen.crystalbound.shop.captain.pay": "Pay the fine",
    "screen.crystalbound.shop.captain.pay.text": "The guards stop looking for you",
    # ---- maps ----
    "screen.crystalbound.map.cities": "The Three Cities",
    "screen.crystalbound.map.cities.text": "The cities and the villages you have been to.",
    "screen.crystalbound.map.alphas": "Alphas Seen Today",
    "screen.crystalbound.map.alphas.text": "Every Alpha that hunters have seen today.",
    "screen.crystalbound.map.you": "You are here",
    # ---- goods ----
    "item.crystalbound.whetstone": "Whetstone",
    "item.crystalbound.whetstone.info": "5% more damage to normal monsters for 10 minutes",
    "item.crystalbound.net": "Net",
    "item.crystalbound.net.info": "Throw it. Holds a small monster for 3 seconds",
    "item.crystalbound.signal_flare": "Signal Flare",
    "item.crystalbound.signal_flare.info": "Shows everybody where you are for 2 minutes",
    "item.crystalbound.beast_lure": "Beast Lure",
    "item.crystalbound.beast_lure.info": "An Alpha of this land comes within 5 minutes",
    "item.crystalbound.alpha_bait": "Alpha Bait",
    "item.crystalbound.alpha_bait.info": "More Alphas come to you for 10 minutes",
    "item.crystalbound.city_map": "City Map",
    "item.crystalbound.city_map.info": "Shows all three cities",
    "item.crystalbound.hunters_horn": "Hunter's Horn",
    "item.crystalbound.hunters_horn.info": "Points to the nearest target of your contracts",
    "item.crystalbound.golden_cloak": "Golden Cloak",
    "item.crystalbound.golden_cloak.info": "Only a master of the guild wears it",
    "item.crystalbound.trophy_stand.info": "Shows the part of a boss you have beaten",
    "item.crystalbound.snare_trap.info": "Snaps shut under the first monster and holds a small one",
    "block.crystalbound.trophy_stand": "Trophy Stand",
    "block.crystalbound.snare_trap": "Snare Trap",
    # ---- contracts ----
    "screen.crystalbound.contracts": "Contracts",
    "screen.crystalbound.contracts.text": "%s, %s of %s renown for the rank of %s. Free places for contracts: %s. New ones every day.",
    "screen.crystalbound.contracts.master": "%s with %s renown. New contracts every day.",
    "screen.crystalbound.contracts.board": "Board",
    "screen.crystalbound.contracts.mine": "Your contracts (%s)",
    "screen.crystalbound.contracts.shared": "Hunt together",
    "screen.crystalbound.contracts.from": "From %s",
    "screen.crystalbound.contracts.taken": "Taken",
    "screen.crystalbound.contracts.full": "No free place",
    "screen.crystalbound.contracts.reward": "%s emeralds, %s renown",
    "screen.crystalbound.contracts.progress": "%s of %s",
    "screen.crystalbound.contracts.drop": "Drop this contract",
    "screen.crystalbound.contracts.drop.text": "%s. Costs nothing, but its place stays blocked until tomorrow.",
    "contract.crystalbound.hunt": "Hunt: %s",
    "contract.crystalbound.hunt.text": "Defeat %s of them: %s, level %s or more. %s",
    "contract.crystalbound.supply": "Supplies",
    "contract.crystalbound.supply.text": "Bring %s x %s to %s. %s",
    "contract.crystalbound.survey": "Survey: %s",
    "contract.crystalbound.survey.text": "Go there and light a signal flare. You get one. %s",
    "contract.crystalbound.escort": "Escort",
    "contract.crystalbound.escort.text": "Bring the caravan of %s safely to %s. It waits there: %s",
    "contract.crystalbound.cult": "Clear a cult camp",
    "contract.crystalbound.cult.text": "Clear a camp of the cult and bring back its banner. %s",
    "contract.crystalbound.alpha": "Alpha: %s",
    "contract.crystalbound.alpha.text": "Defeat this Alpha: %s, level %s. %s",
    "contract.crystalbound.bounty": "Bounty: %s",
    "contract.crystalbound.bounty.text": "%s, an Alpha that %s. %s",
    "contract.crystalbound.boss.text": "Defeat this boss of level %s %s.",
    "contract.crystalbound.where": "%s blocks to the %s",
    "quirk.crystalbound.swift": "runs faster than any other",
    "quirk.crystalbound.leech": "heals itself with every bite",
    "quirk.crystalbound.thorns": "hurts whoever strikes it",
    "quirk.crystalbound.brood": "calls its pack for help",
    "quirk.crystalbound.stone": "turns to stone again and again",
    "condition.crystalbound.no_shield": "without a shield",
    "condition.crystalbound.no_ability": "without using an ability",
    "condition.crystalbound.quick": "in less than 5 minutes",
    "condition.crystalbound.steady": "without dropping below half of your health",
    "message.crystalbound.contract.enough_renown": "You have enough renown for the rank of %s. Take the test when you are level %s",
    "message.crystalbound.contract.no_board": "Contracts hang only in villages and cities",
    "message.crystalbound.contract.done": "Contract done: %s. Any board pays you",
    "message.crystalbound.contract.banner": "The camp is clear: %s. Take the banner to a board",
    "message.crystalbound.contract.progress": "%s: %s of %s",
    "message.crystalbound.contract.paid": "%s: you get %s emeralds and %s renown",
    "message.crystalbound.contract.alpha": "%s is near, to the %s",
    "message.crystalbound.contract.no_target": "None of your contracts has a target here",
    "message.crystalbound.contract.target": "%s: %s blocks to the %s",
    "message.crystalbound.escort.begin": "The caravan follows you now. Take it to %s",
    "message.crystalbound.escort.lost": "The caravan is lost. A new one waits in %s",
    "message.crystalbound.escort.attack": "Robbers! Protect the caravan",
    "message.crystalbound.escort.health": "The caravan is at %s%% health",
    # ---- ranks ----
    "rank.crystalbound.novice": "Novice",
    "rank.crystalbound.tracker": "Tracker",
    "rank.crystalbound.tracker.test": "Defeat an Alpha alone. Needs %s renown and level %s",
    "rank.crystalbound.tracker.gift": "2 contracts at once, 5% off in guild shops",
    "rank.crystalbound.hunter": "Hunter",
    "rank.crystalbound.hunter.test": "Clear a large cult camp. Needs %s renown and level %s",
    "rank.crystalbound.hunter.gift": "Alpha contracts and a Hunter's Horn",
    "rank.crystalbound.veteran": "Veteran",
    "rank.crystalbound.veteran.test": "Beat a boss again against the clock. Needs %s renown and level %s",
    "rank.crystalbound.veteran.gift": "3 contracts at once, 10% off, boss contracts",
    "rank.crystalbound.master": "Master",
    "rank.crystalbound.master.test": "Three boss trials in a row. Needs %s renown and level %s",
    "rank.crystalbound.master.gift": "A statue, a title and a golden cloak",
    "rank.crystalbound.master.title": "Master Hunter %s",
    "screen.crystalbound.ranks": "Ranks of the Guild",
    "screen.crystalbound.ranks.text": "You are a %s with %s renown and level %s. A rank opens doors, it never makes you stronger.",
    "screen.crystalbound.ranks.start": "Take the test",
    "screen.crystalbound.ranks.done": "Passed",
    "screen.crystalbound.ranks.before": "One after the other",
    "screen.crystalbound.ranks.not_yet": "Not yet",
    "screen.crystalbound.ranks.running": "Your test is running",
    "screen.crystalbound.ranks.elsewhere": "In another city",
    "message.crystalbound.rank.not_alone": "That does not count for your test. You were not alone",
    "message.crystalbound.rank.begin.tracker": "Your test: defeat an Alpha without help",
    "message.crystalbound.rank.begin.hunter": "Your test: clear a large camp of the cult",
    "message.crystalbound.rank.no_boss": "First you have to beat more bosses out there",
    "message.crystalbound.trial.leaving": "Your trial begins: %s",
    "message.crystalbound.trial.time": "Time left: %s",
    "message.crystalbound.trial.record": "You have beaten %s in %s. Your best time!",
    "message.crystalbound.trial.won": "You have beaten %s in %s",
    "message.crystalbound.trial.fallen": "You have fallen. The trial is over",
    "message.crystalbound.trial.too_slow": "The time is up. The trial is over",
    "message.crystalbound.trial.left": "You have left the arena. The trial is over",
}


# ---- people ----
SKINS = [(236, 196, 164), (222, 176, 140), (202, 150, 116), (240, 206, 182), (168, 116, 82), (134, 90, 62), (228, 186, 150), (210, 160, 122)]
HAIRS = [(62, 42, 28), (112, 74, 40), (190, 142, 72), (40, 34, 36), (150, 70, 36), (176, 172, 168), (88, 60, 40), (222, 186, 116)]
STYLES = ["short", "long", "beard", "bun", "short", "long", "bald", "band"]
# Clothes of the citizens: shirt, trousers or skirt, boots, what is special. Every city has its own colors.
CLOTHES = {
    "cairnhold": [((86, 104, 132), (70, 64, 66), "vest"), ((130, 134, 142), (56, 74, 108), "skirt"), ((148, 96, 58), (74, 72, 80), "apron"), ((64, 86, 128), (102, 92, 84), "skirt"),
                  ((112, 82, 58), (58, 60, 70), "belt"), ((172, 166, 156), (62, 82, 116), "cloak"), ((90, 90, 98), (98, 74, 52), "apron"), ((58, 72, 98), (80, 70, 62), "vest")],
    "thornwall": [((88, 100, 60), (90, 70, 50), "cloak"), ((140, 60, 46), (70, 62, 50), "vest"), ((112, 88, 58), (62, 76, 50), "skirt"), ((74, 92, 66), (96, 76, 54), "belt"),
                  ((134, 110, 78), (66, 56, 46), "cloak"), ((120, 52, 44), (88, 74, 58), "skirt"), ((98, 82, 60), (56, 66, 46), "vest"), ((150, 128, 92), (84, 62, 44), "apron")],
    "bellmere": [((198, 160, 78), (96, 62, 48), "vest"), ((152, 54, 52), (112, 60, 58), "skirt"), ((92, 118, 82), (84, 66, 56), "apron"), ((222, 206, 176), (124, 74, 92), "skirt"),
                 ((120, 74, 104), (72, 62, 74), "belt"), ((70, 104, 124), (94, 76, 62), "cloak"), ((206, 128, 66), (84, 80, 66), "skirt"), ((230, 220, 196), (102, 78, 52), "vest")],
}
WATCH = {"cairnhold": (58, 88, 150), "thornwall": (160, 48, 42), "bellmere": (196, 148, 52)}
# Everybody with a trade: skin, hair, style, shirt, trousers, special things
TRADES = {
    "general": (1, 1, "short", (92, 124, 88), (88, 68, 50), "apron pencil"),
    "bakery": (0, 2, "bun", (238, 232, 218), (150, 120, 88), "apron chef"),
    "inn": (2, 4, "beard", (150, 62, 52), (70, 56, 46), "apron"),
    "essence": (3, 5, "long", (98, 64, 152), (70, 48, 112), "skirt orbs hood"),
    "bank": (6, 3, "short", (44, 48, 62), (44, 48, 62), "vest glasses chain"),
    "caravan": (4, 3, "beard", (190, 130, 62), (104, 80, 58), "cloak turban"),
    "smith": (4, 5, "beard", (120, 72, 48), (62, 58, 60), "leather bare band"),
    "dyer": (7, 4, "bun", (72, 134, 150), (92, 84, 96), "apron spots"),
    "fletcher": (1, 6, "long", (84, 100, 56), (92, 70, 48), "cloak hood quiver"),
    "arena": (5, 3, "bald", (142, 44, 40), (62, 52, 48), "leather bare belt chain"),
    "library": (3, 5, "bun", (96, 46, 62), (76, 40, 54), "skirt glasses chain"),
    "guild_master": (2, 5, "beard", (74, 104, 52), (92, 70, 48), "cloak hood antlers"),
    "guild_smith": (7, 0, "band", (96, 110, 76), (70, 62, 58), "leather bare"),
    "tavern": (0, 4, "bun", (172, 96, 48), (96, 62, 48), "apron skirt"),
    "traveler": (6, 1, "beard", (84, 96, 122), (66, 62, 70), "leather bare cloak"),
    "trapper": (2, 6, "long", (112, 88, 58), (74, 62, 44), "cloak hood quiver"),
    "trader": (1, 3, "short", (54, 122, 84), (102, 74, 52), "vest chain"),
    "craftsman": (7, 5, "band", (148, 112, 72), (76, 66, 58), "apron pencil"),
    "gardener": (0, 1, "long", (122, 158, 82), (104, 84, 58), "apron turban"),
    "examiner": (5, 5, "short", (58, 80, 48), (60, 56, 52), "vest chain antlers"),
}


def person(name, skin, hair, style, shirt, trousers, special, badge=(226, 180, 84)):
    img = Image.new("RGBA", (64, 64))
    rng = random.Random(name)
    boots = shade(trousers, .55)
    gold = (226, 180, 84)

    def fill(x, y, w, h, color, amount=.06):
        for i in range(x, x + w):
            for j in range(y, y + h):
                img.putpixel((i, j), shade(color, (1 + rng.uniform(-amount, amount)) * (1.05 - .17 * (j - y) / h)))
    d = ImageDraw.Draw(img)
    # Head: top, bottom, then right, front, left, back
    top = skin if style == "bald" else hair
    fill(8, 0, 8, 8, top)
    fill(16, 0, 8, 8, skin)
    fill(0, 8, 32, 8, skin)
    if style != "bald":
        side = 8 if style in ("long", "bun") else 5
        fill(0, 8, 8, side if style == "long" else 5, hair)
        fill(16, 8, 8, side if style == "long" else 5, hair)
        fill(24, 8, 8, 8 if style in ("long", "bun") else 6, hair)
        fill(8, 8, 8, 2, hair)
        for y in range(10, 12):
            img.putpixel((8, y), shade(hair, .95) + (255,) if len(shade(hair, .95)) == 3 else shade(hair, .95))
            img.putpixel((15, y), shade(hair, .95) + (255,) if len(shade(hair, .95)) == 3 else shade(hair, .95))
    if style == "long":
        # A second layer of hair that falls onto the shoulders.
        fill(32, 8, 8, 8, hair)
        fill(48, 8, 8, 8, hair)
        fill(56, 8, 8, 8, hair)
        fill(40, 0, 8, 8, hair)
        fill(40, 8, 8, 1, hair)
        fill(40, 9, 1, 4, hair)
        fill(47, 9, 1, 3, hair)
    if style == "bun":
        fill(58, 8, 4, 4, shade(hair, 1.1))
    iris = rng.choice([(52, 78, 98), (70, 52, 36), (58, 92, 60)])
    for x in (9, 13):
        d.point((x if x == 9 else x + 1, 12), fill=(250, 250, 250))
        d.point((x + 1 if x == 9 else x, 12), fill=iris)
        d.line((x, 11, x + 1, 11), fill=shade(hair, .8))
    d.line((11, 13, 12, 13), fill=shade(skin, .86))
    d.line((11, 14, 12, 14), fill=shade(skin, .66))
    if style == "beard":
        fill(8, 13, 8, 3, hair)
        fill(0, 13, 3, 2, hair)
        fill(21, 13, 3, 2, hair)
        d.line((11, 13, 12, 13), fill=shade(skin, .9))
        d.line((11, 14, 12, 14), fill=shade(skin, .55))
    # Body and limbs
    fill(20, 16, 8, 4, shirt)
    fill(28, 16, 8, 4, shirt)
    fill(16, 20, 24, 12, shirt)
    fill(44, 16, 8, 4, shirt)
    bare = "bare" in special
    fill(40, 20, 16, 3 if bare else 9, shirt)
    fill(40, 23 if bare else 29, 16, 9 if bare else 3, skin)
    fill(48, 16, 4, 4, skin)
    if not bare:
        d.line((40, 28, 55, 28), fill=shade(shirt, .72))
    fill(4, 16, 8, 4, trousers)
    fill(0, 20, 16, 8, trousers)
    fill(0, 28, 16, 4, boots)
    fill(8, 16, 4, 4, shade(boots, .8))
    # The open collar
    d.line((22, 20, 25, 20), fill=shade(skin, .97))
    d.line((23, 21, 24, 21), fill=shade(skin, .92))
    d.rectangle((16, 30, 39, 30), fill=shade(boots, 1.2))
    d.point((23, 30), fill=gold)
    if "vest" in special:
        dark = shade(shirt, .58)
        fill(16, 20, 5, 10, dark)
        fill(27, 20, 5, 10, dark)
        fill(32, 20, 8, 10, dark)
        for y in (23, 26):
            d.point((21, y), fill=gold)
    if "skirt" in special:
        fill(0, 20, 16, 11, trousers)
        for x in range(0, 16, 3):
            d.line((x, 20, x, 30), fill=shade(trousers, .82))
        d.line((0, 30, 15, 30), fill=shade(trousers, 1.35))
        d.line((16, 29, 39, 29), fill=shade(trousers, 1.3))
    if "apron" in special or "leather" in special:
        cloth = (104, 72, 46) if "leather" in special else (232, 224, 206)
        fill(21, 22, 6, 10, cloth)
        d.line((21, 20, 21, 21), fill=shade(cloth, .8))
        d.line((26, 20, 26, 21), fill=shade(cloth, .8))
        fill(4, 20, 4, 7, cloth)
        d.line((32, 27, 39, 27), fill=shade(cloth, .85))
        d.rectangle((22, 27, 25, 29), outline=shade(cloth, .78))
    if "cloak" in special:
        cloth = shade(trousers, 1.15) if badge == gold else badge
        fill(32, 20, 8, 12, cloth)
        fill(16, 20, 24, 3, cloth)
        fill(44, 16, 8, 4, cloth)
        fill(40, 20, 16, 3, cloth)
        d.point((23, 22), fill=gold)
        d.point((24, 22), fill=gold)
    if "hood" in special:
        cloth = shade(trousers, 1.15) if "cloak" in special else shade(shirt, .75)
        fill(40, 0, 8, 8, cloth)
        fill(32, 8, 8, 8, cloth)
        fill(48, 8, 16, 8, cloth)
        fill(40, 8, 8, 2, cloth)
        fill(40, 10, 1, 6, cloth)
        fill(47, 10, 1, 6, cloth)
    if "belt" in special:
        d.rectangle((16, 28, 39, 29), fill=(74, 48, 30))
        d.rectangle((23, 28, 24, 29), fill=gold)
        d.line((20, 20, 27, 27), fill=(96, 64, 40), width=2)
    if "glasses" in special:
        for x in (8, 12):
            d.rectangle((x, 11, x + 3, 13), outline=gold)
        for x, y in ((10, 12), (13, 12)):
            d.point((x, y), fill=iris)
    if "chain" in special:
        for x, y in ((21, 21), (22, 22), (23, 23), (24, 23), (25, 22), (26, 21), (23, 24), (24, 24)):
            d.point((x, y), fill=gold)
    if "chef" in special:
        fill(40, 0, 8, 8, (250, 248, 244))
        for x in (32, 40, 48, 56):
            fill(x, 8, 8, 2, (250, 248, 244))
    if "turban" in special:
        cloth = (222, 210, 182)
        fill(40, 0, 8, 8, cloth)
        for x in (32, 40, 48, 56):
            fill(x, 8, 8, 3, cloth)
            d.line((x, 10, x + 7, 9), fill=shade(cloth, .8))
        d.point((43, 9), fill=(188, 48, 52))
        d.point((44, 9), fill=(188, 48, 52))
    if "band" in special or style == "band":
        d.line((0, 10, 31, 10), fill=(196, 72, 56))
    if "orbs" in special:
        for i, color in enumerate([(238, 96, 60), (120, 200, 80), (250, 216, 90), (90, 160, 236)]):
            d.point((21 + i * 2 - (i > 1), 25), fill=color)
    if "spots" in special:
        for color in ((200, 60, 60), (70, 110, 210), (240, 200, 70), (110, 180, 90), (190, 90, 190)):
            d.point((rng.randint(21, 26), rng.randint(23, 31)), fill=color)
            d.point((rng.randint(4, 7), rng.randint(20, 26)), fill=color)
    if "quiver" in special:
        fill(34, 21, 3, 9, (112, 74, 44))
        d.line((34, 20, 36, 20), fill=(230, 226, 216))
    if "pencil" in special:
        d.line((24, 24, 24, 26), fill=(230, 190, 70))
    if "antlers" in special:
        d.point([(22, 24), (22, 25), (23, 26), (24, 26), (25, 25), (25, 24), (21, 23), (26, 23), (23, 27), (24, 27)], fill=gold)
    if "mail" in special:
        # Steel on the shoulders, a coat in the color of the city, a helmet.
        steel = (158, 164, 178)
        for x in [*range(16, 40), *range(40, 56)]:
            for y in range(20, 32 if x < 40 else 29):
                if (x + y) % 2:
                    img.putpixel((x, y), shade((112, 118, 132), rng.uniform(.9, 1.1)))
                else:
                    img.putpixel((x, y), shade((86, 90, 104), rng.uniform(.9, 1.1)))
        fill(20, 21, 8, 11, badge)
        fill(32, 21, 8, 11, badge)
        fill(4, 20, 4, 5, badge)
        fill(12, 20, 4, 5, badge)
        fill(44, 16, 8, 4, steel)
        fill(40, 20, 16, 3, steel)
        d.line((40, 22, 55, 22), fill=shade(steel, .7))
        fill(40, 27, 16, 2, steel)
        d.polygon([(22, 23), (25, 23), (25, 26), (24, 28), (23, 28), (22, 26)], fill=(236, 230, 214))
        d.point([(23, 25), (24, 25)], fill=badge)
        d.rectangle((16, 29, 39, 30), fill=(70, 46, 30))
        d.rectangle((23, 29, 24, 30), fill=gold)
        if "bow" in special:
            fill(40, 0, 8, 8, shade(badge, .8))
            for x in (32, 48, 56):
                fill(x, 8, 8, 8, shade(badge, .8))
            fill(40, 8, 8, 2, shade(badge, .8))
        else:
            fill(40, 0, 8, 8, steel)
            for x in (32, 48, 56):
                fill(x, 8, 8, 6, steel)
            fill(40, 8, 8, 3, steel)
            d.line((43, 11, 43, 13), fill=shade(steel, .85))
            d.line((44, 11, 44, 13), fill=shade(steel, .75))
            d.line((32, 11, 63, 11), fill=shade(steel, .7))
        if "plume" in special:
            fill(43, 0, 2, 8, badge)
            fill(43, 8, 2, 2, badge)
            fill(59, 8, 2, 6, badge)
            for x in range(16, 40):
                img.putpixel((x, 21), gold + (255,))
    save(img, f"entity/city/{name}.png")


def people():
    for city, clothes in CLOTHES.items():
        rng = random.Random(city)
        hair = rng.sample(range(8), 8)
        skin = rng.sample(range(8), 8)
        for i, (shirt, trousers, special) in enumerate(clothes):
            person(f"citizen_{city}_{i}", SKINS[skin[i]], HAIRS[hair[i]], "long" if special == "skirt" and i % 4 == 1 else "bun" if special == "skirt" else STYLES[i] if STYLES[i] not in ("long", "bun") else "short", shirt, trousers, special)
        for i, (job, special) in enumerate((("guard", "mail"), ("archer", "mail bow"), ("captain", "mail plume"))):
            person(f"{job}_{city}", SKINS[(i * 3 + len(city)) % 8], HAIRS[i], "beard" if job == "captain" else "short", (96, 100, 112), (72, 66, 66), special, WATCH[city])
    for job, (skin, hair, style, shirt, trousers, special) in TRADES.items():
        person(job, SKINS[skin], HAIRS[hair], style, shirt, trousers, special)


# ---- items ----
SPRITES = {
    "whetstone": (["................", "................", "................", "...........oo...", ".........oohho..", ".......oohhggo..", ".....oohhggggo..", "...oohhggggddo..", "..ohhggggddsso..", "..oggggddsssso..",
                   "..oggddssssoo...", "..oddsssooo.....", "..osssoo........", "...ooo..........", "................", "................"],
                  dict(o=(44, 46, 56), h=(214, 220, 230), g=(160, 168, 184), d=(118, 126, 144), s=(150, 108, 66))),
    "net": (["................", ".....oooooo.....", "...oohrhrhoo....", "..ohr.r.r.rho...", "..orrrrrrrrro...", ".oh.r.r.r.r.ho..", ".orrrrrrrrrrro..", ".oh.r.r.r.r.ho..", ".orrrrrrrrrrro..", "..o.r.r.r.r.o...",
             "..orrrrrrrrro...", "..go.r.r.r.og...", ".ggg.orrro.ggg..", "..g...ggg...g...", "......ggg.......", ".......g........"],
            dict(o=(96, 70, 40), h=(226, 200, 144), r=(186, 152, 98), g=(104, 110, 124))),
    "signal_flare": (["..........y.....", "........y.wy....", ".........ywwy...", "........yrwry...", ".........rrr....", "........oooo....", ".......orrho....", "......orrho.....", ".....orrho......", "....obbho.......",
                      "...orrho........", "..orrho.........", "..orho..........", "..koo...........", ".k..............", "k..............."],
                     dict(o=(84, 22, 22), r=(214, 58, 46), h=(250, 132, 104), b=(238, 226, 200), y=(255, 186, 60), w=(255, 246, 200), k=(72, 62, 54))),
    "beast_lure": (["................", "............oo..", "..........oohho.", ".........ohhggo.", "........ohggddo.", ".......ohggdoo..", "......ohggdo....", ".....ohggdo.....", "....ohggdo......", "...obbgdo.......",
                    "..orrbbo........", "..orrrrro.......", "..o.orro.o......", ".r..oo..r.......", "..r....r........", "................"],
                   dict(o=(54, 36, 24), h=(250, 238, 208), g=(224, 200, 156), d=(172, 140, 98), b=(190, 146, 62), r=(166, 48, 42))),
    "alpha_bait": (["................", "................", ".....ww..ww.....", "....wbbwwbbw....", "....wbw..wbw....", "......oooo......", "....oorrrroo....", "...orrhrrrrro...", "..orrhhrrdrrro..", "..orrrrrrrrdro..",
                    "..ordrrrrrrrro..", "..orrrrdrrrddo..", "...orrrrrrddo...", "....ooddddoo....", "......oooo......", "................"],
                   dict(o=(66, 20, 24), r=(182, 58, 56), h=(240, 146, 130), d=(128, 36, 42), w=(236, 230, 214), b=(204, 194, 170))),
    "city_map": (["................", "..oooooooooooo..", ".opppppppppppdo.", ".oppbbppppppppo.", ".oppbbpppprppdo.", ".oppppppprrrppo.", ".opplppppprppdo.", ".opplllppppppdo.", ".oppppllpppgppo.", ".opdppplllggpdo.",
                  ".oppppppplggppo.", ".opppkppppppppo.", ".opppppppppddpo.", ".oodddpppddooo..", "...oooooooo.....", "................"],
                 dict(o=(94, 66, 38), p=(236, 216, 172), d=(204, 176, 128), b=(74, 112, 184), r=(190, 60, 48), g=(206, 156, 60), l=(140, 104, 66), k=(80, 60, 44))),
    "hunters_horn": (["................", "..oo............", ".ohgo...........", ".oggo...........", ".owwo.......oo..", ".owddo....oohgo.", "..owwo..oowwbgo.", "..owwwoowwwwdgo.", "...owwwwwwwddgo.", "...odwwwwwddogo.",
                      "....oddwddoo.o..", ".....oooooo.....", "......r..r......", ".....rr..rr.....", "......r..r......", "................"],
                     dict(o=(58, 38, 24), h=(255, 236, 160), g=(222, 172, 66), w=(238, 224, 194), d=(190, 164, 122), b=(210, 190, 150), r=(78, 122, 60))),
    "golden_cloak": (["................", "....oooooooo....", "...offffffffo...", "..offwfwfwffo...", "..ohgggggggdo...", "..ohgghgggddo...", "..ohgghgggddo...", "..ohgkhkggddo...", "..ohggkkgggdo...", "..ohgkhkggddo...",
                      ".ohgghgggggddo..", ".ohgghgggggddo..", ".ohgghggdggddo..", ".owwwwwwwwwwwo..", "..oooooooooooo..", "................"],
                     dict(o=(96, 60, 16), f=(236, 228, 210), w=(255, 246, 206), h=(255, 224, 120), g=(232, 178, 56), d=(184, 128, 36), k=(116, 70, 24))),
}


def goods():
    for name, (rows, colors) in SPRITES.items():
        rows = [row.ljust(16, ".")[:16] for row in rows]
        sprite(f"item/{name}.png", rows, colors)
        item(ASSETS, name)


def cloak():
    """The cape of a master, in the layout of a cape: 10 wide, 16 high, 1 deep."""
    rng = random.Random(9)
    img = Image.new("RGBA", (64, 32))
    for x in range(22):
        for y in range(17):
            fold = 1.12 if x % 4 == 1 else .84 if x % 4 == 3 else 1
            img.putpixel((x, y), shade((232, 178, 56) if x < 11 else (168, 112, 34), fold * rng.uniform(.95, 1.05) * (1.1 - y * .014)))
    d = ImageDraw.Draw(img)
    d.rectangle((0, 15, 21, 15), fill=(255, 246, 206))
    d.rectangle((0, 1, 21, 3), fill=(236, 228, 210))
    for x in range(0, 22, 3):
        d.point((x, 2), fill=(60, 50, 46))
    # The antlers of the guild
    for x, y in ((3, 6), (3, 7), (4, 8), (5, 9), (6, 9), (7, 8), (8, 7), (8, 6), (2, 5), (9, 5), (5, 10), (6, 10), (5, 11), (6, 11), (4, 6), (7, 6)):
        img.putpixel((x, y), (116, 70, 24, 255))
    save(img, "entity/golden_cloak.png")


# ---- blocks ----
STORY = ["lantern", "paper", "antler", "grave", "jade", "clock", "cloud", "serpent", "rose", "soul", "silence", "star"]
CORES = ["bog", "canyon", "ash", "spore", "crystal", "titan", "abyss", "glacier", "void", "sun", "storm"]
TURNS = (("north", 0), ("east", 90), ("south", 180), ("west", 270))


def cube(low, high, texture, sides=("north", "south", "east", "west", "up", "down"), **more):
    return {"from": low, "to": high, "faces": {side: {"texture": texture, **more} for side in sides}}


def blocks():
    wood, dark = "minecraft:block/dark_oak_planks", "minecraft:block/stripped_dark_oak_log"
    stand = [cube([3, 0, 3], [13, 2, 13], "#wood"), cube([4, 2, 4], [12, 3, 12], "#gold"), cube([7, 3, 7], [9, 5, 9], "#post"), cube([5, 5, 6], [11, 6, 10], "#wood")]
    textures = {"particle": wood, "wood": wood, "post": dark, "gold": "minecraft:block/gold_block"}
    write(ASSETS / "models/block/trophy_stand.json", {"parent": "minecraft:block/block", "textures": textures, "elements": stand})
    part = [{"from": [3, 5.5, 8], "to": [13, 15.5, 8], "faces": {"north": {"texture": "#part", "uv": [16, 0, 0, 16]}, "south": {"texture": "#part", "uv": [0, 0, 16, 16]}}},
            {"from": [3, 5.5, 7.4], "to": [13, 15.5, 7.4], "faces": {"north": {"texture": "#part", "uv": [16, 0, 0, 16]}, "south": {"texture": "#part", "uv": [0, 0, 16, 16]}}},
            {"from": [3, 5.5, 8.6], "to": [13, 15.5, 8.6], "faces": {"north": {"texture": "#part", "uv": [16, 0, 0, 16]}, "south": {"texture": "#part", "uv": [0, 0, 16, 16]}}}]
    write(ASSETS / "models/block/trophy_stand_part.json", {"parent": "minecraft:block/block", "textures": textures, "elements": stand + part})
    variants = {}
    names = [None] + [f"{key}_keystone" for key in STORY] + [f"{key}_core" for key in CORES]
    for number, name in enumerate(names):
        if name:
            write(ASSETS / f"models/block/trophy_stand/{name}.json", {"parent": "crystalbound:block/trophy_stand_part", "textures": {"part": f"crystalbound:block/trophy_stand/{name}"}})
            # The picture of an item is on another atlas, where no block may take it from.
            copy = ASSETS / f"textures/block/trophy_stand/{name}.png"
            copy.parent.mkdir(parents=True, exist_ok=True)
            copy.write_bytes((ASSETS / f"textures/item/{name}.png").read_bytes())
        for side, y in TURNS:
            variants[f"facing={side},part={number}"] = {"model": "crystalbound:block/trophy_stand" + (f"/{name}" if name else ""), **({"y": y} if y else {})}
    write(ASSETS / "blockstates/trophy_stand.json", {"variants": variants})
    write(ASSETS / "items/trophy_stand.json", {"model": {"type": "minecraft:model", "model": "crystalbound:block/trophy_stand"}})

    # The trap: a ring with teeth around a plate
    img = Image.new("RGBA", (16, 16))
    rng = random.Random(2)
    for x in range(16):
        for y in range(16):
            far = math.hypot(x - 7.5, y - 7.5)
            if 5.4 < far < 7.4:
                img.putpixel((x, y), shade((116, 112, 116), rng.uniform(.8, 1.15) * (1.2 if x + y < 14 else .85)))
            elif far < 2.6:
                img.putpixel((x, y), shade((150, 96, 60), rng.uniform(.85, 1.1)))
            elif abs(x - 7.5) < 1 and far < 5.5:
                img.putpixel((x, y), shade((84, 82, 90), rng.uniform(.9, 1.1)))
    save(img, "block/snare_trap.png")
    teeth = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            if y >= 13 or y >= 13 - 3 + abs(x % 4 - 1.5) * 1.6:
                teeth.putpixel((x, y), shade((170, 168, 174) if y < 13 else (104, 100, 106), rng.uniform(.9, 1.1)))
    save(teeth, "block/snare_trap_teeth.png")
    both = ("north", "south")
    sides = ("east", "west")
    write(ASSETS / "models/block/snare_trap.json", {"parent": "minecraft:block/block", "textures": {"particle": "crystalbound:block/snare_trap", "ring": "crystalbound:block/snare_trap", "teeth": "crystalbound:block/snare_trap_teeth"},
          "elements": [{"from": [0, .3, 0], "to": [16, .3, 16], "faces": {"up": {"texture": "#ring"}, "down": {"texture": "#ring"}}},
                       *[{"from": [2, 0, z], "to": [14, 5, z], "faces": {side: {"texture": "#teeth", "uv": [2, 11, 14, 16]} for side in both}} for z in (2.2, 13.8)],
                       *[{"from": [x, 0, 2], "to": [x, 5, 14], "faces": {side: {"texture": "#teeth", "uv": [2, 11, 14, 16]} for side in sides}} for x in (2.2, 13.8)]]})
    write(ASSETS / "blockstates/snare_trap.json", {"variants": {"": {"model": "crystalbound:block/snare_trap"}}})
    write(ASSETS / "items/snare_trap.json", {"model": {"type": "minecraft:model", "model": "crystalbound:block/snare_trap"}})
    for name in ("trophy_stand", "snare_trap"):
        write(DATA / f"loot_table/blocks/{name}.json", {"type": "minecraft:block", "pools": [{
            "rolls": 1, "entries": [{"type": "minecraft:item", "name": "crystalbound:" + name}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})


# ---- screens ----
PAPER = (232, 214, 172)


def counter():
    """A counter of dark wood under a blue banner with a sheet of paper for the words."""
    rng = random.Random(12)
    img = Image.new("RGBA", (512, 256))
    w, h = 304, 208
    for x in range(w):
        for y in range(h):
            edge = min(x, y, w - 1 - x, h - 1 - y)
            plank = .8 if y % 27 == 24 else 1
            color = (72, 50, 32) if edge < 5 else (96, 68, 44)
            img.putpixel((x, y), shade(color, plank * rng.uniform(.94, 1.06) * (1.35 if edge == 1 else .6 if edge in (0, 4) else 1)))
    d = ImageDraw.Draw(img)
    gold, dark = (226, 180, 84), (140, 98, 40)
    for x in range(5, w - 5):
        for y in range(5, 22):
            img.putpixel((x, y), shade((44, 66, 104), (1.1 if x % 6 < 3 else .95) * rng.uniform(.95, 1.05)))
    d.line((5, 21, w - 6, 21), fill=gold)
    d.line((5, 22, w - 6, 22), fill=dark)
    d.rectangle((8, 165, w - 8, 203), fill=(40, 28, 18))
    for x in range(7, w - 9):
        for y in range(163, 202):
            img.putpixel((x, y), shade(PAPER, rng.uniform(.97, 1.02) * (.86 if x in (7, w - 10) or y in (163, 201) else 1)))
    for x, y in ((0, 0), (w - 9, 0), (0, h - 9), (w - 9, h - 9)):
        d.rectangle((x, y, x + 8, y + 8), fill=dark)
        d.rectangle((x + 1, y + 1, x + 7, y + 7), fill=gold)
        d.rectangle((x + 3, y + 3, x + 5, y + 5), fill=dark)
    save(img, "gui/counter.png")


def drawn_map():
    rng = random.Random(13)
    img = Image.new("RGBA", (256, 256))
    w, h = 256, 206
    for x in range(w):
        for y in range(h):
            edge = min(x, y, w - 1 - x, h - 1 - y) - 2 - 2 * math.sin(x * .21) * math.sin(y * .17) - rng.random() * 1.5
            if edge > 0:
                far = min(1, edge / 24)
                img.putpixel((x, y), shade(PAPER, (.72 + .28 * far) * rng.uniform(.97, 1.03)))
    d = ImageDraw.Draw(img)
    ink = (122, 92, 58)
    d.rectangle((13, 27, 242, 168), outline=ink)
    d.rectangle((15, 29, 240, 166), outline=shade(PAPER, .75))
    # A rose, hills and waves that fill the free land
    for i in range(8):
        a = i * math.pi / 4
        r = 13 if i % 2 == 0 else 7
        d.line((222, 48, 222 + math.sin(a) * r, 48 - math.cos(a) * r), fill=ink)
    d.polygon([(222, 34), (225, 47), (219, 47)], fill=(168, 60, 48))
    d.text((219, 23 + 8), "", fill=ink)
    faint = shade(PAPER, .82)
    for _ in range(46):
        x, y = rng.randint(20, 226), rng.randint(34, 158)
        if math.hypot(x - 222, y - 48) < 24:
            continue
        kind = rng.randrange(3)
        if kind == 0:
            d.line([(x, y + 4), (x + 4, y), (x + 8, y + 4)], fill=faint)
        elif kind == 1:
            d.line([(x, y), (x + 2, y - 1), (x + 4, y), (x + 6, y - 1)], fill=faint)
        else:
            d.line((x, y, x, y + 3), fill=faint)
            d.line((x - 1, y, x + 1, y), fill=faint)
    # The signs: city, village, Alpha, the player
    signs = [
        ["................", "...o..o..o..o...", "...oooooooooo...", "...owwwwwwwwo...", ".o..owwwwwwo..o.", ".ooo.owwwwo.ooo.", ".owo.owddwo.owo.", ".owooowddwooowo.", ".owwwwwddwwwwwo.", ".owwwwwwwwwwwwo.",
         ".owdwwwoowwwdwo.", ".owwwwokkowwwwo.", ".owwwwokkowwwwo.", ".oooooooooooooo.", "................", "................"],
        ["................", "................", "................", "................", "......oo........", ".....orro.......", "....orrrro......", "...orrrrrro.....", "..oooooooooo....", "...owwwwwwo.....",
         "...owdwkkwo.....", "...owwwkkwo.....", "...oooooooo.....", "................", "................", "................"],
        ["................", "................", "...r........r...", "...rr......rr...", "...rrr....rrr...", "....rrr..rrr....", ".....rrrrrr.....", "......rrrr......", "......rrrr......", ".....rrrrrr.....",
         "....rrr..rrr....", "...rrr....rrr...", "...rr......rr...", "...r........r...", "................", "................"],
        ["................", "................", "................", ".....oooooo.....", "....orrrrrro....", "....orrwwrro....", "....orrwwrro....", "....orrrrrro....", ".....orrrro.....", "......orro......",
         "......orro......", ".......oo.......", "................", "................", "................", "................"],
        ["................", "................", ".....oooooo.....", "...oorrrrrroo...", "...orrwwwwrro...", "..orrwwrrwwrro..", "..orrwwrrwwrro..", "..orrrrrrwwrro..", "..orrrrrwwrrro..", "..orrrrwwrrrro..",
         "..orrrrwwrrrro..", "...orrrrrrrro...", "...oorrwwrroo...", ".....oooooo.....", "................", "................"],
    ]
    colors = dict(o=(70, 48, 32), w=(214, 208, 196), d=(120, 110, 104), k=(70, 48, 32), r=(188, 58, 46))
    for n, rows in enumerate(signs):
        for y, row in enumerate(rows):
            for x, dot in enumerate(row):
                if dot != ".":
                    img.putpixel((n * 16 + x, 208 + y), colors[dot] + (255,))
    save(img, "gui/drawn_map.png")


def main():
    biome()
    people()
    goods()
    cloak()
    blocks()
    counter()
    drawn_map()
    lang_file = ASSETS / "lang/en_us.json"
    write(lang_file, json.loads(lang_file.read_text()) | TEXTS)
    print(len(TEXTS), "texts")


if __name__ == "__main__":
    main()
