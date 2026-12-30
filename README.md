# Task Master

A RuneLite task roller for Old School RuneScape. Roll one task at a time and work on up to three at once. The board follows the character’s levels, journal, regional diaries, individual Combat Achievements and Collection Log.

![Sidebar and task catalogue with a simulated account](docs/styles.png)

## Play

1. Open the die icon after logging in on a regular world. The plugin reads each character separately. A new player can receive the Tutorial Island introduction.
2. Once your stats appear, open your own Collection Log and click **Search**. Leave the search field blank for a few seconds. The sidebar shows the game total and how many item IDs arrived. If the scan stalls, click **Back**, then **Search** to restart it. You can also do this to refresh a missing unlock.
3. Click **Roll a task**. Click again to fill additional slots. Play normally. Each task finishes when the client reports enough new progress. Click an assignment to expand its details.
4. Open **Progress** and choose a tier. Each tab shows requirements that start or increase in that tier. Selecting another tier keeps your category, even when that tier has no new goals there. Click anywhere on a requirement row to inspect it. **Skills** shows base levels and **History** keeps the last 14 completed rolls and a lifetime roll count.
5. Click **Wiki** on a task, history entry or collection page to open the Old School RuneScape Wiki. Item icons in the grid, character requirements and skill cards link directly to their pages. A named Combat Achievement, diary or quest opens its own guide.

## Browse tasks

**Tasks** opens on **All tiers**. Pick a tier to browse just that difficulty, or choose **Current pool** to see the rolls available under current access rules. Combine the tier and category filters with search. Completed goals have green text and a check. **Appearance → Hide completed** removes them across views.

**Tasks completed** credits goals already met on this character. The fraction covers every tier, even when you filter the list. It counts named achievements, quests and miniquests, regional diaries, level and quest-point milestones, and new or increased Collection Log targets. Individual skill rolls contribute to total-level milestones and the final goal of 99 in each skill. Repeated rolls toward the same goal do not add extra entries. A pet in Medium also satisfies the first Hard pet target. Optional cape milestones appear only when enabled. The available catalogue varies with account exemptions and the Wilderness setting. A question mark means a reading is still missing.

**Combat tasks** are ordered by in-game difficulty. Only one named achievement can be active at a time. Completing a different achievement updates your journal and reward points without completing the assigned task. New CA rolls pause when the tier’s points requirement is met. A partially completed points roll from a previous version keeps its progress until finished.

## Progression

Select **Progress → Next tier** for the current character’s remaining requirements. Each row shows how much is left. Click it to see the relevant items, skills, quests, diaries or Combat Achievements. Use **Back to remaining** to return to the list. It follows promotions automatically, including the final Grandmaster checklist.

The list includes unmet character requirements even if you hide those on the individual tier tabs. A shared item can only count once. If it moves to a higher target, the list and the sidebar percentage include the resulting shortfall.

[Preview the Next tier view on a simulated account](docs/next-tier.png)

Every requirement to finish the current tier must be met. Existing progress counts before the first roll. The first unfinished tier is the active tier. The sidebar percentage is the fraction of that tier’s requirements you have met. Page counts still use the full target for that tier. A single remaining named item can hold a high-level account in Beginner. The checklist shows why.

The table shows the full targets before Wilderness filtering. The checklist reflects the current setting and character.

| Finish | Total | Combat | Quests | Regional diaries | CA reference | Required slots |
|---|---:|---:|---|---|---:|---:|
| Beginner | 200 | 20 | 10 QP | — | — | 4 |
| Easy | 500 | 50 | 50 QP | Easy | 41 | 106 |
| Medium | 1,100 | 75 | 100 QP | Medium | 169 | 304 |
| Hard | 1,600 | 100 | 200 QP | Hard | 436 | 573 |
| Elite | 2,100 | 120 | 300 QP | Elite | 1,100 | 916 |
| Master | 2,300 | 126 | All quests and miniquests | All | 1,965 | 1,144 |
| Grandmaster | All 99 | 126 | All quests and miniquests | All | Full | 1,584 |

The game’s reward thresholds take precedence over CA reference values. Slot totals summarize the individual targets. The [full checklist](docs/PROGRESSION.md) includes each boss group, raid, clue page, minigame and miscellaneous requirement.

## Personalize Task Master

Open the RuneLite plugin configuration, search for **Task Master** and select its gear. In **Appearance**, each view can use Diary, Collection Log or Dashboard independently. That gives 27 combinations. Changing styles never rolls, retires or completes a task.

| Setting | Default | What changes |
|---|---|---|
| Sidebar style | Collection Log | Active cards, previews of eligible items and summaries |
| Overlay style | Dashboard | In-game task display |
| Progression | Collection Log | Checklist, item grid or character overview |
| Sidebar layout | Compact list | Choose Compact list, Focus or Progress rings within any style |
| Larger text | Off | Use a larger, scalable typeface on all three views |
| Show tier requirements | On | Include the full character requirements for the inspected tier, including unchanged targets. This setting only affects the display. |
| Hide completed | Off | Hide satisfied goals, finished categories, obtained items and level 99 skills across all tiers and styles. History remains available. |

The **Overlay** section controls visibility separately from appearance. **Show** defaults to Latest progress. Select **All active** for up to three tasks. For **Pinned task**, right-click a task to pin or unpin it, or click the card and choose **Pin**. When no pin is active, the overlay follows the latest progress. Pins are saved per character. The two visibility switches hide the overlay while fighting or banking. Background opacity defaults to 85%.

Style settings follow the active RuneLite settings profile. Character progress and the pinned task use separate RuneScape profile keys. The Plugin Hub identifier is `task-master`. The internal configuration key remains `gnomework` for compatibility with existing profiles.

## Tasks and notifications

- Rolls favor variety. When alternatives exist, the board steers away from the last encounter, consecutive Combat Achievements and three assignments in one category. A recent activity gradually returns to normal odds over the next four completions. If very few tasks remain, the board can repeat an eligible activity. Access restrictions still apply.
- **Keep three tasks active** automatically fills openings. The default is one roll per click.
- **Block Wilderness and dangerous PvP** starts checked. Uncheck it to opt in. It pauses affected assignments and removes dangerous requirements from Task Master’s own ranks, including inaccessible quest chains, diary goals and outstanding Grandmaster combat points. Restoring them may change your displayed tier. Your real stats, game log and history stay intact.
- A shared drop with a safe source can still count. Safe PvP minigames such as Last Man Standing remain available. The game can assign a Wilderness step on a clue. Skip that scroll and pursue the same reward from another one. Task Master cannot control game-generated steps or prevent travel into the Wilderness.
- **Optional Grandmaster capes** adds short raid and competitive LMS goals. Open the Ferox LMS scoreboard to update wins. These goals never affect promotion.
- **Task completed** and **Tier advanced** control notifications independently. Sound effects are optional and start off.

## Tracking limits

The Collection Log records permanent ownership without recording the difficulty of every historical raid drop. Existing eligible slots count toward rank. Active raid objectives ask for normal or harder modes and suppress completion credit for observed Entry clears. The plugin cannot reconstruct unobserved raid modes or the original source of an item shared across pages. An assignment can retire when its target is already satisfied, an access condition changes or a sync repair invalidates its baseline.

Task access uses known quest, level, world and encounter conditions. Equipment, travel costs, other players and all temporary requirements cannot be guaranteed. Some Slayer bosses need a current assignment. Special modes with temporary stats or separate game rules pause tracking. Future content and script changes may require a catalog update.

The plugin uses RuneLite profile configuration for task history, active progress and the item cache. Wiki links open in your browser only after a click. The plugin does not send character names, task progress or account details to the Wiki. It reads game events without taking game actions. Upgrading from the earlier board retires obsolete active objectives and retains valid history and the log cache.

## Development

Version 5.1.4 targets Java 11 and was tested with JDK 17 against RuneLite 1.13.10. The project includes the Gradle 8.14.3 wrapper. The build uses the latest RuneLite release by default. The following commands pin the tested API.

```text
gradlew.bat -PclientVersion=1.13.10 clean check jar
gradlew.bat -PclientVersion=1.13.10 preview
gradlew.bat -PclientVersion=1.13.10 run
```

On macOS or Linux use ./gradlew. The check task runs Java fixtures, including per-slot replay and headless UI tests. The preview task uses sample characters and test controls. In the Windows kit, the offline artwork pack supplies the native fonts and item images. A source-only preview falls back to text and item IDs. The installed plugin loads images and fonts through RuneLite at runtime. The run task starts the official developer client with the plugin registered. The live plugin has no progress simulation controls.

Read [RuneLite’s Jagex Account guide](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts) for developer login. Keep the standard Jagex Launcher installation unchanged. The [Plugin Hub guide](https://github.com/runelite/plugin-hub) describes public review and installation.

See [Collection Log reference](docs/LOGDATA.md) and the [achievement notice](src/main/resources/app/taskmaster/ACHIEVEMENT-NOTICES.txt). This community project is independent of Jagex and RuneLite.
