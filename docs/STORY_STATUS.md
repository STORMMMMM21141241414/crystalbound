# Story guide: where the work stands

Work in progress on `claude/umbau`, version 0.14.0. Phases as in the story guide.

| Phase | State |
| --- | --- |
| 1 Morrowick, arena, temple, texts | Built. Boss, arena and texts tested. `TempleTest` passes with seeds 777 and 12345, its pictures have not been reviewed. |
| 2 Temple of “???” | Its place (at least 10,000 blocks away), compass, frames, portal, star door and rest stone work. **The building itself is missing.** |
| 3 Portal and locked End | Written: End portals in the Overworld are blocked, stronghold rooms ruined. No test yet. |
| 4 Whole story | Dragon off, Herald (three phases, simple attacks), ending, Heart, next cycle: written. See `StoryEndTest`. |
| 5 to 9 | Not begun: cult, Saint, Hunter Guild, the other eleven bosses, shadow and inside of the Herald, final checks. |

**Until the building of phase 2 exists, nobody can reach the End in survival.**

## Decisions
- Temple chance 30 % per biome area: `chance` in `data/crystalbound/worldgen/structure_set/temples.json`.
- An altar calls its boss by touch. Everybody collects their own Keystones, one full set lights the portal for all.
- The next cycle resets only the story. The portal goes dark, old Keystones crumble, and the question of the Heart warns about it.
- Narrator: “whos” is “whose”, every other line exactly as in the guide.
- Alphas have at most 60 % of the health of a boss of their level.

## Plan for the building of phase 2
Coordinates as in `LastTemplePlan`: north to south, 0 is the middle of the portal hall, everything within 100 blocks.
- Camp, then a road with six statues on each side (x ±15) whose lamps go out as players pass, then a great stair of 14 blocks with landings.
- Forecourt with the rest stone in front of the gate. The gate stays open until the Saint exists (phase 5).
- Round hall, radius 19 to 21, twelve alcoves with statues, portal 3×3 with twelve frames on two steps, a beam of light through the tower.
- Way up around the hall, broken tower tiers at 34 to 50, floating pieces at 50 to 62, the upper half up to 105. Down through the beam with slow falling, out through the star door.
- Needed: `LastTempleStructure` (titled), `LastTemplePiece`, structure and structure set, a lamp block, a gate block. Statues of bosses that do not exist yet need a stand-in.

## Open points
- The hint line of a boss was never seen in a real fight, and nobody has listened to the new sounds yet.
- “Danger Level” can overlap the title of a place for a moment.
- Not run since the story began: `BeastTest`, `ArenaTest`, `VillageTest`, `SpawnTest`, the `RealmTest`s and the other parts of `BossTest`.
