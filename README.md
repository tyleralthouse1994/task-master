# Task Master

Roll goals in Old School RuneScape and track up to three at once. **Progression** follows your character’s earned tier. **Sandbox** lets you choose any tier from Beginner to Grandmaster. For example, a Medium character can roll only Master tasks while working toward Hard.

## Quick start

These screenshots show the RuneLite and Task Master panels running offline with a sample character.

### Install and sync

Open RuneLite’s **Configuration** panel, click the **Plugin Hub** plug at the top right, search for **Task Master** and click **Install**. Log in on a regular world and click the gold die in the sidebar. The first time you open Task Master, choose **Join hiscores** or **No thanks**. Both choices let you keep playing.

Open your **in-game Collection Log** and click **Search**. Leave the field empty for a few seconds. Once Task Master shows your tier and mode, you’re ready to roll.

![Plugin Hub search result with the green Install button, followed by the Task Master sync prompt](docs/setup/install.png)

**Still waiting?** Open your own log outside a player-owned house. Click **Back**, then **Search** again. Repeat the scan to refresh a missing unlock. New characters may receive the Tutorial Island introduction first.

### Choose a tier

For normal progression, click **Roll a task**. To try Master, click **Mode · Progression**, select **Master** under **Sandbox tier**, then click **Roll a task**. Each click fills one open slot.

![Oakleaf opens the mode menu, selects Master and rolls a Dragon warhammer task. The earned tier remains Medium.](docs/setup/sandbox.png)

**No eligible tasks?** Sandbox sticks to your chosen tier even when its pool is empty. Check your world, quest and skill requirements, Collection Log progress and Wilderness settings. You can switch tiers at any time.

### Check your assignment

Click a task to expand it. **Inspect** opens details and **Wiki** opens the relevant Old School RuneScape Wiki guide. Play normally and Task Master updates the counter as you make progress.

Click **View collection log** at the bottom of the default sidebar to open Task Master’s guide. In **Tasks**, select **Current pool** to see the goals for your chosen mode. Here, Oakleaf is still Medium and every result is Master.

![Current pool showing Master tasks and the active Dragon warhammer goal for a Medium character](docs/setup/pool.png)

### Resume Progression

Click **Sandbox · Master** in the sidebar and choose **Progression**. Each character has separate boards for Progression and each sandbox tier. Inactive boards pause. Real unlocks still count toward your earned tier.

Choose **Progress → Next tier** to see exactly what’s left for promotion. Click a row to inspect it. **Skills** shows base levels.

### Road to Grandmaster

Choose **Road** to see all seven tiers at once. Each bar shows the percentage of requirements met. Click any tier to preview its remaining goals, including requirements carried forward from earlier tiers. The current tier follows promotions. Previewing a tier leaves your rolls alone. The footer shows your personal score and the header shows the score used by the community hiscores. Both are available privately, even when publishing is off.

### Active, paused and blocked tasks

In **Tasks**, choose **Current pool** to see what you can roll into an empty slot now. With three active tasks, this list is empty. **Blocked rolls** explains which assignment overlaps or why you need a free slot. For example, a single active Combat Achievement blocks all other Combat Achievement rolls. The sidebar links to those explanations when a slot is free but nothing can roll.

Choose **Paused tasks** to see saved counters, the reason for each pause and how to resume. This includes other boards, members tasks on a free world and tasks suspended by your Wilderness setting. **Active tasks** shows just the current board.

### Streaks and history

Expand a card and choose **Reroll** to replace it with a different available assignment. Confirming a successful replacement resets your streak and gives up that roll’s partial counter. Your character’s unlocks remain intact. If the task advances while waiting for the next reading, the advancement takes priority. If there is no alternate roll, the button is disabled.

**History** shows total rolls, completions, rerolls, current and best streaks and your three most completed categories. Every completed assignment adds to the streak across boards. Switching modes, pausing or retiring an unavailable task leaves the streak intact. A reroll counts as one new roll. The ten most recent accomplishments appear first, followed by up to four earlier entries. On upgrading, previously completed and saved tasks count toward the initial roll total. Older versions did not record retired tasks.

![Progress shows the 38 remaining requirements for Oakleaf to advance from Medium to Hard](docs/setup/progress.png)

## Community hiscores

[View the public standings](https://task-master-hiscores.tyleralthouse1994.chatgpt.site/) or click **Community hiscores** in the sidebar. Anyone can browse without signing in.

### Join on first use

Click **Join hiscores** in the first-use prompt to share progress automatically for **every character you play on this RuneLite profile**, including alts. Choose **No thanks** or close the prompt to keep sharing off. Task Master remembers the choice for that profile. You can change it later in **Configuration → Task Master → Community hiscores → Publish all characters**.

![First-use window explaining what is shared with Join hiscores and No thanks buttons](docs/setup/hiscores.png)

Play on a regular world. Your name can appear on the board as soon as Jagex lists it. For a progress rank, sync your in-game **Collection Log** by opening it, clicking **Search** and leaving the search empty for a few seconds. **Awaiting sync** means the site hasn’t received a tier and percentage yet.

### How the website ranks progress

The **Task progress** tab sorts by earned public tier first, then by the percentage shown on **Road** beside **Hiscores**. Grandmaster at 1% beats Medium at 56%, which beats Beginner at 99%. Equal tier and percentage share a rank.

The plugin checks the full requirements in order, starting with Beginner. **Grandmaster requires finishing every tier through Master.** Selecting Grandmaster in Sandbox only changes the tasks you can roll. Real unlocks earned during sandbox play still count. A character whose first unfinished tier is Medium under the full rules appears as Medium.

Your personal sidebar can differ from the public rank in either direction. Public scores always include Wilderness requirements and use the full set of eligible drops. Blocking dangerous tasks changes local quotas and can also move a shared item between pages. The public calculation respects game-provided account exemptions. It never changes your safety settings or sends those settings to the site.

The site labels this as plugin-reported progress. It uses the most recently synced public score. Jagex does not verify Task Master progress. The other tabs use [official OSRS Hiscores](https://secure.runescape.com/m=hiscore_oldschool/overall) values for collections, total level, XP and clues. Official scores are checked once they’re six hours old. The open website refreshes every minute.

### Connect an existing entry

If you joined on the website, open **My characters → Copy code** there. After opting in, right-click **Community hiscores** in Task Master when the status says **Listed elsewhere**. Choose **Link existing entry** and paste that character’s private removal code. Keep the code private. It allows its holder to update progress or remove that entry.

### Manage sharing

- Right-click **Community hiscores** in the sidebar for your status, removal code and controls. **Remove and keep private** withdraws just this character. Wait for removal to finish before logging out. Use **Resume publishing** to rejoin.
- Turning the setting off stops new requests. Existing entries stay on the board. You can still right-click to **View removal code** and use **Join the board → Remove with code** on the website. Back up your code before resetting your profile.
- Task Master saves the code in the character’s RuneLite profile. When enabled, it sends your display name, earned tier, percentage and a random private removal code to the Task Master website over HTTPS. The server also receives your IP address. Progress updates are sent only when values change, at most once a minute. The plugin never uploads your account hash, location, task history or individual Collection Log items.

## How Sandbox chooses tasks

Your earned rank and promotion checklist keep following real game progress. The selected sandbox tier controls both manual rolls and **Keep three tasks active**. Promotions never change a fixed selection.

- Quests, diaries and Combat Achievements use their listed difficulty. Known access requirements, Wilderness preferences and membership still apply.
- Collection pages use the part of the target introduced by the chosen tier. For example, Barrows rewards 21–25 belong to Master. A character with 19 Barrows rewards can still roll other Master goals.
- Combat, total level and quest point increments start at the previous tier’s threshold. Individual skill rolls also require the previous tier’s average skill level, rounded down.
- Task cards and pins resume when you return to a board, provided their goals are still available. A goal met during the pause can retire without a second completion. **History** labels finished sandbox rolls with the chosen tier.

## Browse tasks

Select **All tiers** or a specific difficulty in **Tasks** to browse the catalogue without changing your rolls. Combine a category with search to narrow the results. Completed goals have green text and a check. **Appearance → Hide completed** hides them across views.

**Tasks completed** credits goals already met on this character. The fraction covers every tier, even when you filter the list. It counts named achievements, quests and miniquests, regional diaries, level and quest-point milestones, and new or increased Collection Log targets. Individual skill rolls contribute to total-level milestones and the final goal of 99 in each skill. Repeated rolls toward the same goal do not add extra entries. A pet in Medium also satisfies the first Hard pet target. Optional cape milestones appear only when enabled. The available catalogue varies with account exemptions and the Wilderness setting. A question mark means a reading is still missing.

**Combat tasks** are ordered by in-game difficulty. Only one named achievement can be active at a time. Completing a different achievement updates your journal and reward points without completing the assigned task. New CA rolls pause when the tier’s points requirement is met. A partially completed points roll from a previous version keeps its progress until finished.

## Progression

Select **Progress → Next tier** for the current character’s remaining requirements. Each row shows how much is left. Click it to see the relevant items, skills, quests, diaries or Combat Achievements. Use **Back to remaining** to return to the list. It follows promotions automatically, including the final Grandmaster checklist.

The list includes unmet character requirements even if you hide those on the individual tier tabs. A shared item can only count once. If it moves to a higher target, the list and the sidebar percentage include the resulting shortfall.

[Preview the Next tier view on a simulated account](docs/next-tier.png)

Every requirement to finish the current tier must be met. Existing progress counts before the first roll. The first unfinished tier is your earned rank. The sidebar percentage is the fraction of that tier’s requirements you have met. Page counts still use the full target for that tier. A single remaining named item can hold a high-level account in Beginner. The checklist shows why.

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

The **Overlay** section controls visibility separately from appearance. **Show** defaults to Latest progress. Select **All active** for up to three tasks. For **Pinned task**, right-click a task to pin or unpin it, or click the card and choose **Pin**. When no pin is active, the overlay follows the latest progress. Pins are saved separately for each character and board. The two visibility switches hide the overlay while fighting or banking. Background opacity defaults to 85%.

Style settings follow the active RuneLite settings profile. Character progress and the pinned task use separate RuneScape profile keys. The Plugin Hub identifier is `task-master`. The internal configuration key remains `gnomework` for compatibility with existing profiles.

## Tasks and notifications

- Rolls favor variety. When alternatives exist, the board steers away from the last encounter, consecutive Combat Achievements and three assignments in one category. A recent activity gradually returns to normal odds over the next four completions. If very few tasks remain, the board can repeat an eligible activity. Access restrictions still apply.
- **Keep three tasks active** automatically fills openings. The default is one roll per click.
- **Block Wilderness and dangerous PvP** starts checked. Uncheck it to opt in. It pauses affected assignments and removes dangerous requirements from your personal progression, including inaccessible quest chains, diary goals and outstanding Grandmaster combat points. Restoring them may change your displayed tier. Your real stats, game log and history stay intact.
- A shared drop with a safe source can still count. Safe PvP minigames such as Last Man Standing remain available. The game can assign a Wilderness step on a clue. Skip that scroll and pursue the same reward from another one. Task Master cannot control game-generated steps or prevent travel into the Wilderness.
- **Optional Grandmaster capes** adds short raid and competitive LMS goals. Open the Ferox LMS scoreboard to update wins. These goals never affect promotion.
- **Task completed** and **Tier advanced** control notifications independently. Sound effects are optional and start off. **Promotion animation** is also off by default. Enable it for a short banner in the progress overlay. It respects the overlay’s combat and bank visibility settings.

## Tracking limits

The Collection Log records permanent ownership without recording the difficulty of every historical raid drop. Existing eligible slots count toward rank. Active raid objectives ask for normal or harder modes and suppress completion credit for observed Entry clears. The plugin cannot reconstruct unobserved raid modes or the original source of an item shared across pages. An assignment can retire when its target is already satisfied, an access condition changes or a sync repair invalidates its baseline.

Task access uses known quest, level, world and encounter conditions. Equipment, travel costs, other players and all temporary requirements cannot be guaranteed. Some Slayer bosses need a current assignment. Special modes with temporary stats or separate game rules pause tracking. Future content and script changes may require a catalog update.

The plugin uses RuneLite profile configuration for task history, active progress and the item cache. Wiki links open in your browser only after a click. The plugin does not send character names, task progress or account details to the Wiki. It reads game events without taking game actions. Existing 5.1.4 characters start in Progression with their saved tasks. Choosing Sandbox for the first time upgrades that character’s board to save format 3. Earlier versions cannot read that format.

## Development

Version 5.3.0 targets Java 11. The reference build uses JDK 21 and Gradle 8.14.3 against RuneLite 1.13.10. The project includes the Gradle 8.14.3 wrapper. The build uses the latest RuneLite release by default. The following commands pin the tested API.

```text
gradlew.bat -PclientVersion=1.13.10 clean check jar
gradlew.bat -PclientVersion=1.13.10 preview
gradlew.bat -PclientVersion=1.13.10 run
```

On macOS or Linux use ./gradlew. The check task runs Java fixtures, including per-slot replay and headless UI tests. The preview task uses sample characters and test controls. In the Windows kit, the offline artwork pack supplies the native fonts and item images. A source-only preview falls back to text and item IDs. The installed plugin loads images and fonts through RuneLite at runtime. The run task starts the official developer client with the plugin registered. The live plugin has no progress simulation controls.

Read [RuneLite’s Jagex Account guide](https://github.com/runelite/runelite/wiki/Using-Jagex-Accounts) for developer login. Keep the standard Jagex Launcher installation unchanged. The [Plugin Hub guide](https://github.com/runelite/plugin-hub) describes public review and installation.

See [Collection Log reference](docs/LOGDATA.md) and the [achievement notice](src/main/resources/app/taskmaster/ACHIEVEMENT-NOTICES.txt). This community project is independent of Jagex and RuneLite.
