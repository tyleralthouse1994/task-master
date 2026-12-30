# OSRS task progression

**Task Master 5.1.4**

RuneLite plugin specification for seven progression tiers. The tables describe the requirements to **finish** each tier. Grandmaster is the final tier. The tables show cumulative targets with the full catalog enabled. In the progression window each tier displays only the targets it introduces or increases. With **Block Wilderness and dangerous PvP** checked, the plugin excludes dangerous requirements and their inaccessible prerequisites from its targets. The account’s actual progression remains unchanged.

## Minigame eligibility

Only offer a minigame as its own collection task when the character has an eligible, missing Collection Log reward and is below the current target for that game. Roll one new unique at a time. A player can pick which missing reward to pursue.

**Exclude all 18 activities below from independent rolls at every tier**, including optional rolls. Do not assign wins, games played, points, XP, visits or participation for them. None is an extra condition for promotion.

| Group | Excluded from standalone rolls |
|---|---|
| PvP | Bounty Hunter, Clan Wars, Emir’s Arena, TzHaar Fight Pit |
| Combat | Intelligence Gathering, Mage Arena, Nightmare Zone, TzHaar-Ket-Rak’s Challenges |
| Skilling | Archery Competition, Blast Furnace, Gnome Ball, Impetuous Impulses (Puro-Puro), Mess, Sorceress’s Garden |
| Mixed | Tai Bwo Wannai Cleanup |
| Other | Burthorpe Games Room, Rat Pits, Tears of Guthix |

A player may still use these activities to train or satisfy an eligible quest, diary, Combat Achievement or pet objective. For example, Smithing XP earned at Blast Furnace counts toward general progress. The plugin never tells the player to use Blast Furnace.

| Activity with a reward recorded elsewhere | Where the plugin counts it |
|---|---|
| Pyramid Plunder | Miscellaneous, Pharaoh’s sceptre |
| Warriors’ Guild | Cyclopes, the defender progression |
| TzHaar Fight Caves, Inferno, Fortis Colosseum and Gauntlet | Their respective boss pages |
| Golem crafting | Miscellaneous, Jeweller’s chisel |

Keep the Mage Training Arena collection page and the Fight Caves boss page eligible. Mage Arena and the Fight Pit are separate activities. No extra participation tasks are needed for the rows above.

### Minigame targets

| Activity | Beginner | Easy | Medium | Hard | Elite | Master |
|---|---:|---:|---:|---:|---:|---:|
| Barbarian Assault | — | 1 | 3 | 6 | 8 | 10 |
| Barracuda Trials | — | 1 | 3 | 6 | 9 | 9 |
| Brimhaven Agility Arena | — | — | 2 | 4 | 7 | 9 |
| Castle Wars | — | 2 | 6 | 16 | 24 | 32 |
| Fishing Trawler | — | 2 | 4 | 4 | 4 | 4 |
| Giants' Foundry | — | 2 | 4 | 7 | 9 | 9 |
| Gnome Restaurant | — | 1 | 2 | 4 | 4 | 4 |
| Guardians of the Rift | — | 2 | 5 | 11 | 14 | 15 |
| Hallowed Sepulchre | — | — | — | 7 | 12 | 16 |
| Last Man Standing shop | — | — | 1 | 3 | 8 | 14 |
| Mage Training Arena | — | 1 | 3 | 8 | 11 | 11 |
| Mahogany Homes | — | 1 | 3 | 6 | 8 | 8 |
| Mastering Mixology | — | — | 1 | 3 | 6 | 7 |
| Pest Control | — | 1 | 3 | 7 | 10 | 10 |
| Rogues' Den | — | — | 5 | 5 | 5 | 5 |
| Shades of Mort'ton | — | 1 | 3 | 8 | 12 | 14 |
| Soul Wars | — | — | 1 | 2 | 2 | 2 |
| Temple Trekking | — | — | 4 | 4 | 4 | 4 |
| Tithe Farm | — | 1 | 3 | 5 | 7 | 7 |
| Trouble Brewing | — | — | 3 | 8 | 16 | 23 |
| Vale Totems | — | 1 | 2 | 3 | 4 | 4 |
| Volcanic Mine | — | — | 1 | 3 | 6 | 8 |
| **Total** | — | 17 | 62 | 130 | 190 | 225 |

Last Man Standing (LMS) counts point-shop unlocks only. Win capes follow the optional Grandmaster rule below. Credit Angler pieces to Fishing Trawler and Lumberjack pieces to Temple Trekking once. Exclude them from the Aerial Fishing and Forestry counts. All pets belong in the pet category.

## How progression works

Sync each character’s in-game progress before rolling. Credit previous unlocks immediately. Keep characters separate. Progress is automatic, with no F9 shortcut, manual completion or player-edited task list.

- Every applicable requirement must be met. Completing extra slots elsewhere cannot replace a missing requirement.
- Check each target separately. Stop rolling a fulfilled target until the next tier raises it. Retire completed pages permanently while they remain complete.
- Count each distinct slot once. Credit shared items where needed without double-counting them or asking the player to obtain an already logged item again.
- Exclude random events and their collection rewards at every tier. Boss kills, number of different bosses defeated and clue counts are never separate promotion requirements.
- A dash means no required progress in that tier. Totals summarize the checklists and do not create a separate quota.

### Character milestones

| Finish | Total level | Combat | Quest progress | Diaries through | Combat Achievement points |
|---|---:|---:|---|---|---:|
| Beginner | 200 | 20 | 10 QP | — | — |
| Easy | 500 | 50 | 50 QP | Easy | 41 |
| Medium | 1,100 | 75 | 100 QP | Medium | 169 |
| Hard | 1,600 | 100 | 200 QP | Hard | 436 |
| Elite | 2,100 | 120 | 300 QP | Elite | 1,100 |
| Master | 2,300 | 126 | All quests and miniquests | All | 1,965 |
| Grandmaster | Every skill at 99 | 126 | All quests and miniquests | All | Full completion |

Roll whole regional diaries, such as the Easy Falador Diary. Quest tasks can award a quantity of quest points or target a specific unfinished quest. Miniquests are occasional tasks that become more frequent at higher tiers. Stop general quest-point rolls at the threshold. Still show prerequisites for unfinished requirements, including the quest cape emote for the Elite Lumbridge & Draynor Diary. Stop individual skill rolls at level 99.

Use the character’s corresponding in-game Combat Achievement reward tier. Points earned across difficulties count, including points earned early. The numbers above are cumulative reference values. Follow future in-game threshold changes and applicable account exemptions. When the current tier needs points, roll one unfinished named Combat Achievement of the corresponding difficulty. Only completing that specific achievement finishes the roll. The board permits one active CA at a time. When the points target is met, new CA rolls pause until the next tier. Beginner has no CA rolls.

The board checks access and prefers the current difficulty, using lower difficulties when the current tier has no eligible task. When all allowed achievements through the current tier are complete and a point deficit remains, it may offer a task one difficulty higher. For example, blocking the Wilderness can leave just 40 Easy points available toward a 41-point target.

### Required collection slots and unlocks

| Category | Beginner | Easy | Medium | Hard | Elite | Master |
|---|---:|---:|---:|---:|---:|---:|
| Clues | 1 | 56 | 142 | 239 | 352 | 403 |
| Bosses | 1 | 15 | 35 | 75 | 152 | 200 |
| Minigames | — | 17 | 62 | 130 | 190 | 225 |
| Miscellaneous | 2 | 18 | 65 | 125 | 203 | 275 |
| Raids | — | — | — | 3 | 15 | 30 |
| Pets | — | — | — | 1 | 3 | 8 |
| Jars | — | — | — | — | 1 | 3 |
| **Total** | 4 | 106 | 304 | 573 | 916 | 1144 |

**Beginner checklist** — Right skull half, Mark of Grace, one eligible Beginner clue unique and one non-pet Brutus unique. All four are required. A player who has already logged these slots receives credit immediately.

## Clues

| Clue page | Beginner | Easy | Medium | Hard | Elite | Master |
|---|---:|---:|---:|---:|---:|---:|
| Beginner | 1 | 6 | 12 | 14 | 15 | 15 |
| Easy | — | 30 | 60 | 85 | 110 | 125 |
| Medium | — | 20 | 40 | 65 | 90 | 108 |
| Hard | — | — | 30 | 65 | 105 | 123 |
| Elite | — | — | — | 10 | 20 | 20 |
| Master | — | — | — | — | 12 | 12 |
| **Total** | 1 | 56 | 142 | 239 | 352 | 403 |

Use the six standard clue pages. The Beginner total of 15 is the full eligible set using Collection Log Master’s allocation. Count the black pickaxe on Easy only. Exclude shared Treasure Trail rewards and duplicates. Defer Hard clue rolls until the player reaches Medium.

Beginner clue rolls target up to three slots. Easy, Medium and Hard target up to five, dropping to at most three in Master. Reduce rolls as the page fills and cap them at both the missing slots and the outstanding tier target. One or two slots are appropriate around 90% completion. Elite and Master clues use one unique per roll under the selected Collection Log Master schedule.

## Bosses

| Boss or group | Beginner | Easy | Medium | Hard | Elite | Master |
|---|---:|---:|---:|---:|---:|---:|
| Brutus | 1 | 3 | 3 | 3 | 3 | 3 |
| Giant Mole | — | 2 | 2 | 2 | 3 | 3 |
| Barrows | — | 1 | 5 | 12 | 20 | 25 |
| Wintertodt | — | 5 | 7 | 8 | 8 | 8 |
| Tempoross | — | 4 | 6 | 8 | 10 | 10 |
| Scurrius | — | — | 1 | 1 | 1 | 1 |
| Sarachnis | — | — | 1 | 2 | 3 | 3 |
| Amoxliatl | — | — | 1 | 2 | 3 | 3 |
| Hueycoatl | — | — | 1 | 2 | 4 | 4 |
| Deranged Archaeologist | — | — | 1 | 1 | 1 | 1 |
| Shellbane Gryphon | — | — | 1 | 1 | 2 | 2 |
| Fight Caves | — | — | 1 | 1 | 1 | 1 |
| Moons of Peril | — | — | 3 | 8 | 12 | 13 |
| Royal Titans | — | — | 2 | 4 | 6 | 6 |
| Dagannoth Kings | — | — | — | 4 | 6 | 7 |
| Zulrah | — | — | — | 3 | 5 | 6 |
| Grotesque Guardians | — | — | — | 2 | 4 | 4 |
| God Wars Dungeon, excluding Nex | — | — | — | 2 | 10 | 16 |
| Obor | — | — | — | 1 | 1 | 1 |
| Bryophyta | — | — | — | 1 | 1 | 1 |
| Crazy Archaeologist | — | — | — | 1 | 1 | 1 |
| The Mad Angel | — | — | — | 1 | 2 | 2 |
| Vorkath | — | — | — | 1 | 1 | 2 |
| King Black Dragon | — | — | — | 1 | 1 | 1 |
| Kalphite Queen | — | — | — | 1 | 1 | 1 |
| The Gauntlet | — | — | — | 1 | 3 | 3 |
| Phantom Muspah | — | — | — | 1 | 3 | 4 |
| Desert Treasure II bosses | — | — | — | — | 6 | 12 |
| Wilderness trio and variants | — | — | — | — | 4 | 7 |
| Alchemical Hydra | — | — | — | — | 3 | 5 |
| Araxxor | — | — | — | — | 3 | 5 |
| Abyssal Sire | — | — | — | — | 3 | 5 |
| Cerberus | — | — | — | — | 2 | 4 |
| Kraken | — | — | — | — | 2 | 2 |
| Thermonuclear Smoke Devil | — | — | — | — | 2 | 2 |
| Yama | — | — | — | — | 2 | 5 |
| Doom of Mokhaiotl | — | — | — | — | 2 | 3 |
| Nex | — | — | — | — | 1 | 3 |
| Zalcano | — | — | — | — | 1 | 2 |
| Corporeal Beast | — | — | — | — | 1 | 2 |
| Hespori | — | — | — | — | 1 | 1 |
| Skotizo | — | — | — | — | 1 | 1 |
| Scorpia | — | — | — | — | 1 | 1 |
| Chaos Fanatic | — | — | — | — | 1 | 1 |
| Fortis Colosseum | — | — | — | — | — | 3 |
| The Inferno | — | — | — | — | — | 1 |
| Nightmare and Phosani's Nightmare | — | — | — | — | — | 2 |
| Maggot King | — | — | — | — | — | 1 |
| **Total** | 1 | 15 | 35 | 75 | 152 | 200 |

Roll one missing unique from the assigned boss. Include rare drops in the pool without naming a specific drop as the objective. Exclude pets and jars. Stop once the target is reached. A combined row counts distinct rewards across the group. The Wilderness trio covers Callisto, Venenatis and Vet’ion and their variants. Nex is separate from the other God Wars Dungeon bosses.

Scorpia and Chaos Fanatic first appear during Elite. Master requires every eligible slot for Dagannoth Kings, Moons of Peril and Barrows. The three Dagannoth Kings pets remain in the pet category.

## Miscellaneous collections

| Activity | Beginner | Easy | Medium | Hard | Elite | Master |
|---|---:|---:|---:|---:|---:|---:|
| Stronghold of Security | 1 | 4 | 4 | 4 | 4 | 4 |
| Giant key and Mossy key | — | 2 | 2 | 2 | 2 | 2 |
| Rooftop Agility | 1 | 3 | 7 | 7 | 7 | 7 |
| Motherlode Mine | — | 2 | 4 | 6 | 6 | 6 |
| Camdozaal | — | 3 | 10 | 10 | 10 | 10 |
| Forestry | — | 1 | 5 | 13 | 17 | 19 |
| Chompy bird hats | — | 2 | 6 | 12 | 16 | 18 |
| Creature Creation | — | 1 | 7 | 7 | 7 | 7 |
| Warriors' Guild defenders | — | — | 7 | 8 | 8 | 8 |
| Catacombs of Kourend | — | — | 4 | 4 | 4 | 4 |
| Slayer | — | — | 5 | 20 | 35 | 55 |
| Long bone | — | — | 1 | 1 | 1 | 1 |
| Boat paints, including Shark paint | — | — | 1 | 1 | 4 | 8 |
| Fossil Island notes | — | — | 2 | 10 | 10 | 10 |
| Ancient pages | — | — | — | 8 | 18 | 26 |
| Monkey backpacks | — | — | — | 3 | 5 | 6 |
| Aerial Fishing | — | — | — | 1 | 3 | 4 |
| Shooting Stars, Celestial ring | — | — | — | 1 | 1 | 1 |
| Hunter Guild | — | — | — | 2 | 4 | 5 |
| Sea Treasures | — | — | — | 3 | 8 | 12 |
| Demonic gorillas | — | — | — | 2 | 5 | 6 |
| TzHaar | — | — | — | — | 5 | 8 |
| Revenants | — | — | — | — | 4 | 8 |
| Colossal Wyrm Agility | — | — | — | — | 4 | 8 |
| Lost Schematics | — | — | — | — | 3 | 8 |
| Mining gloves | — | — | — | — | 3 | 3 |
| Tormented Demons | — | — | — | — | 2 | 3 |
| Champion scrolls | — | — | — | — | 2 | 6 |
| Pharaoh's sceptre | — | — | — | — | 1 | 1 |
| Xeric's talisman | — | — | — | — | 1 | 1 |
| Ocean Encounters | — | — | — | — | 2 | 4 |
| Curved bone | — | — | — | — | 1 | 1 |
| Prison of Ræun | — | — | — | — | — | 3 |
| Dragon warhammer | — | — | — | — | — | 1 |
| Elven signet | — | — | — | — | — | 1 |
| **Total** | 2 | 18 | 65 | 125 | 203 | 275 |

- Beginner starts the Stronghold with the Right skull half. Easy adds the remaining three pieces. The Mark of Grace starts Rooftop Agility, followed by two Graceful pieces in Easy and the full set in Medium.
- Motherlode Mine starts with two Prospector pieces in Easy. Medium completes the outfit. Hard adds the coal bag and gem bag.
- Medium requires defenders through Rune, an Ancient shard, all three Dark totem pieces and Shark paint. Hard adds the Dragon defender and requires the Celestial ring. This follows the four-slot Catacombs table and preserves the 65 miscellaneous slots in Medium.
- The three mining glove slots cover the base, superior and expert gloves. The Curved bone and first two Ocean Encounters are required during Elite. Master needs four Ocean Encounters in total.
- Use named goals for individual one-off items. For open collections, roll only missing eligible slots. All requirements carry forward.

## Raids

| Raid | Beginner | Easy | Medium | Hard | Elite | Master |
|---|---:|---:|---:|---:|---:|---:|
| Chambers of Xeric | — | — | — | 1 | 5 | 10 |
| Tombs of Amascut | — | — | — | 2 | 6 | 10 |
| Theatre of Blood | — | — | — | — | 2 | 5 |
| The Fractured Archive | — | — | — | — | 2 | 5 |
| **Total** | — | — | — | 3 | 15 | 30 |

Roll one new unique at a time. Include normal and higher difficulties. Entry and learner modes are reserved for Combat Achievement objectives. Credit existing eligible slots. Raid pets and completion capes are separate. Raid completion counts never determine rank.

## Pets, jars and optional capes

- Each pet or jar task asks for **one new pet** or **one new jar** of the player’s choice. Existing pets and jars count toward the respective tier requirements. Duplicates do not count.
- In Medium, a petless player can receive at most one optional pet roll. Disable it once a pet is owned. Pet requirements start in Hard. Jar tasks first appear in Elite.
- Only Grandmaster can roll optional raid cape tasks or LMS win cape tasks. Assign 5–10 qualifying completions for the specified raid and mode, or 5–10 LMS wins. Credit existing progress and cap each roll at the next cape milestone. Stop when the relevant cape series is complete. These tasks never block completion.

## Finishing Grandmaster

Complete every eligible collection across the six standard clue pages, all bosses, minigames, miscellaneous activities and all four raids. Include rare drops, mega-rares, kits and qualifying cosmetics. Complete the pet and jar collections separately. The tables show the route into Grandmaster. The final tier also covers eligible pages or items that have no earlier quota.

Require every skill at 99, all quests and miniquests, all diaries and full applicable Combat Achievement completion. No post-99 XP tasks. The exclusions for random events, shared clue rewards and standalone activities remain in force. Raid and LMS win capes are optional.

## Acceptance checks

| Scenario | Expected result |
|---|---|
| A roll lands on an excluded activity | Reject it before display, even in Grandmaster. |
| A player logs a Pharaoh’s sceptre | Credit the miscellaneous slot without a Pyramid Plunder game counter. |
| Easy player with one Castle Wars slot | Offer one new Castle Wars unique. Retire Castle Wars at two for Easy. |
| A player has completed the Fight Caves page | Stop Fight Caves tasks. Never substitute a Fight Pit task. |
| A player earns a pet while doing an excluded activity | Credit the pet only. |
| A Grandmaster player needs two more LMS wins for the next cape | Cap that optional roll at two wins. |
| Only optional capes remain | Mark Grandmaster complete. |

Reference lists for ongoing catalog checks include the [OSRS minigames list](https://oldschool.runescape.wiki/w/Minigames), the [Collection Log](https://oldschool.runescape.wiki/w/Collection_log) and the [Collection Log Master task list](https://www.osrstaskapp.com/api/v2/task-list). The choices above govern this plugin’s progression.
