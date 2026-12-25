"""What the twelve bosses of the story share: cracks with stars, and an awakening that begins in the dark.

Every boss has its own file boss_<name>.py with a function of its name that builds the model, and its animations.
"""
import beast_anims
from beast_anims import add, plus, shake  # noqa: F401 - for the files of the bosses
from boss_anims import ANIMS
from pal_kit import Mat

STARS = ("9fe4ff", "e8fbff", "5cc0f0")
# The same as in StoryFight.java.
STILL = 60


def cracked(mat, density=0.07):
    """Dark cracks in which stars shine. Only for bosses that the cosmos has corrupted."""
    return mat.spots("0a0a18", density * 2.2, 2).spots(STARS[0], density, 1).spots(STARS[1], density * 0.5, 1).glow(*STARS)


def cracks():
    """A part of the body that has broken open completely, for parts called rage_..."""
    return Mat("0c0b1c", "12102a", "070612").spots("1c1a3c", 0.25, 2).spots(STARS[0], 0.2, 1).spots(STARS[1], 0.12, 1).glow(*STARS)


def common(boss, prep, shout, slump, hurt, fallen, curled, parts=("head",), ground="feet", sink=0):
    """Awaken (160, stands still until 60 and shouts at 130), roar (60), dazed (90) and death (110, on the ground at 70)."""
    beast_anims.common(boss, prep, shout, slump, hurt, fallen, curled, parts, ground, sink)
    del ANIMS[boss]["awaken"]
    at = lambda t: str(STILL + t)
    add(boss, "awaken", 160, ("0", curled), (at(30), curled), (at(50), prep), (at(62), prep), (at(70) + "!", shout), *shake(shout, STILL + 72, STILL + 90, parts=parts), ("160", {}),
        glow="0 0 | 58 0 | 62 1.8 | 66 .1 | 76 .8 | 80 .2 | 98 1 | 112 2 | 130 5 | 150 3 | 160 1", ground=ground)
