# Story guide: where the work stands

Work in progress on `claude/umbau`, version 0.14.0. Phases as in the story guide.

| Phase | State |
| --- | --- |
| 1 Morrowick, arena, temple, texts | Done and tested. |
| 2 Temple of “???” | Built. Its test is still running, see below. |
| 3 Portal and locked End | Written: End portals in the Overworld are blocked, stronghold rooms ruined. Test is part of `LastTempleTest`. |
| 4 Whole story | Dragon off, Herald, ending, Heart, next cycle. |
| 5 Cult and Saint | Built: three kinds of people, four kinds of camps, guards of the temples, the Saint. Tests: `CultTest`, `SaintTest`, `BeastTest` with `BEAST=saint`. |
| 6 Hunter Guild, bosses 12 to 29 | Calligrave, Cervane, Mournhild, Tzakuru and Horolith are built. The guild is written, its test does not pass yet. |
| 7 Bosses 33 to 50 | Skaelor, Vipressa, Rosmarrow, Lethewyn, Vhoor and Orrevane are built with their arenas. Tests: `StoryBossTest` with `BEAST=<name>` and `PART=attacks, dodge, pictures, journey`. |
| 8 Herald | His shadow (phase 2) and the inside of him (phase 3) are written: `HeraldFight`, `HeraldInside`, `HeraldSky`. Test: `StoryEndTest`. |
| 9 Final checks | From the second cycle on the six hint lines are different. Texts searched for spoilers. `StoryRunTest` plays the whole story in a real world up to the second cycle. |

## Decisions
- Temple chance 30 % per biome area: `chance` in `data/crystalbound/worldgen/structure_set/temples.json`.
- An altar calls its boss by touch. Everybody collects their own Keystones, one full set lights the portal for all.
- The next cycle resets only the story. The portal goes dark, old Keystones crumble, and the question of the Heart warns about it.
- Narrator: “whos” is “whose”, every other line exactly as in the guide.
- Alphas have at most 60 % of the health of a boss of their level.

## Open points
- The hint line of a boss was never seen in a real fight, and nobody has listened to the new sounds yet.
- Not run since the story began: `BeastTest`, `ArenaTest`, `VillageTest`, `SpawnTest`, the `RealmTest`s and the other parts of `BossTest`.
