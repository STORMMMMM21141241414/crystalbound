# Story guide: where the work stands

Work in progress on `claude/umbau`, version 0.14.0. Phases as in the story guide.

| Phase | State |
| --- | --- |
| 1 Morrowick, arena, temple, texts | Done and tested. |
| 2 Temple of “???” | Built and tested (`LastTempleTest`). |
| 3 Portal and locked End | Written: End portals in the Overworld are blocked, stronghold rooms ruined. Test is part of `LastTempleTest`. |
| 4 Whole story | Dragon off, Herald of the Cosmos, ending, Heart, next cycle. |
| 5 Cult and Saint | Built: three kinds of people, four kinds of camps, guards of the temples, the Saint. Tests: `CultTest`, `SaintTest`, `BeastTest` with `BEAST=saint`. |
| 6 Hunter Guild, bosses 12 to 29 | Calligrave, Cervane, Mournhild, Tzakuru and Horolith are built. The guild knows all twelve bosses. Tests: `StoryBossTest`, `GuildTest`. |
| 7 Bosses 33 to 50 | Skaelor, Vipressa, Rosmarrow, Lethewyn, Vhoor and Orrevane are built with their arenas. Tests: `StoryBossTest` with `BEAST=<name>` and `PART=attacks, dodge, pictures, journey`. |
| 8 Herald of the Cosmos | Three phases: him, his shadow in the sky, and unveiled with six wings over the broken island. `HeraldFight`, package `herald`, `EndSky` (the eyes), `HeraldScene`. Tests: `StoryEndTest` (PART), `StoryEndScreenTest`. |
| 9 Final checks | From the second cycle on the six hint lines are different. Texts searched for spoilers. `StoryRunTest` plays the whole story in a real world up to the second cycle. |

## Decisions
- Crystalbound is a single player mod. Several players are not a goal.
- A temple has a place in 86 to 100 % of the patches of its biome (`TempleTest` with `COUNT=<seeds>`), and the nearest one of a boss is 1,900 to 17,000 blocks from the origin.
- Temple chance 30 % per biome area: `chance` in `data/crystalbound/worldgen/structure_set/temples.json`.
- The arena lies below its temple: stairs or a passage lead there, and the boss awakens when somebody comes in. Everybody collects their own Keystones, one full set lights the portal for all.
- The next cycle resets only the story. The portal goes dark, old Keystones crumble, and the question of the Heart warns about it.
- Narrator: “whos” is “whose”, every other line exactly as in the guide.
- Alphas have at most 60 % of the health of a boss of their level.

## Open points
- Nobody has listened to the new sounds yet, and nobody has played the bosses by hand. `StoryRunTest` travels by teleport and beats the bosses with huge blows; how hard they are is only measured by `StoryBossTest` and `StoryEndTest`.
