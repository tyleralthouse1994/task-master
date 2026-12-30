# Collection log reference

The index is pinned to [OpenRS2 cache 2807](https://archive.openrs2.org/caches/runescape/2807), Old School RuneScape game build 243, dated December 16, 2026. The production plugin reads local game observations. It never downloads the source cache or requests a player lookup.

## Which items count

The 1,742-item account total validates sync. With the full catalog enabled, the final 1,584 distinct required slots omit 23 random-event items, 26 optional cape items, 49 shared clue rewards, 47 entries on the separate rare clue pages and 13 scroll cases. The clue track follows the six ordinary pages. Black pickaxe belongs to Easy and the ring of 3rd age belongs to Elite. All eligible rare boss and raid drops remain in their own pools.

Each finish target is an independent row in Targets.java. Splitting named prerequisites from the rest of their page ensures the correct item is required. The matcher assigns each owned ID at most once, first preferring exclusive slots. If an owned item is shared, a row can free it by claiming another available reward. Team members, pets and jars do not supply extra credits. In Grandmaster, the union has one display owner for each ID, including the two Chaos Elemental overlaps. Assignment progress always uses actual additions to the assigned source.

Sync reads the local character’s personal Collection Log. Open a blank Search and allow several ticks for the results. Redrawing the same book keeps the current response. Starting a new Search clears the response. A full scan must supply at least the displayed number of distinct recognized item IDs with positive quantities and settle for three ticks. An incomplete scan cannot borrow items from a saved profile. The official slot count is stored separately when a scan returns additional IDs. These extra IDs cannot satisfy a future slot increase. When the count changes and an ID is missing, draws pause until the log reconciles. Recent slots, personal game messages and popups can identify additions. A corrected baseline preserves earned progress where possible and retires exhausted objectives without awarding a completion. Opening another player’s book cannot supply slots.

The Wilderness filter affects required pages and rollable items only. The underlying account cache still stores every verified ID. Shared items can stay on an accessible page even when the dangerous source is hidden. For combat points, SafeCombat uses the task IDs in cache enums 3981–3986, struct parameter 1306, and the game’s task completion bits. Recheck those IDs, their tiers and new quest dependencies when updating the catalog.

## How to check a game update

1. In archive 2, follow enum 2102 in group 8 to the five tab structures in group 34. Each tab's parameter 683 points to a page enum. Page parameter 689 holds its title and 690 points to its item enum.
2. Apply the old-to-current ID mapping from enum 3721. Build the global union before removing any item from eligible groups. Preserve every supporting page, even when it never produces an assignment.
3. Use the All Pets page for pet membership. Check the jar item identifiers in [RuneLite game values](https://github.com/runelite/runelite/tree/master/runelite-api/src/main/java/net/runelite/api/gameval) against the item names in archive 2, group 10. A pet recolour item is a distinct reward unless the All Pets page also lists it.
4. Compare the six ordinary clue pages with every clue page to identify overlaps. Check the Miscellaneous names against the corresponding object definitions. Recheck activity eligibility links when page names or quest gates change.
5. Update the index, run LogDataTest and verify new unlocks, duplicates, account switches and old log reconciliation in a live client.

Reference cross-checks used the [OSRS Wiki collection log table](https://oldschool.runescape.wiki/w/Collection_log) and [WikiSync's cache traversal](https://github.com/weirdgloop/WikiSync/blob/1ff4ea0653395b552844d658d3668815d82e0a79/src/main/java/com/andmcadams/wikisync/WikiSyncPlugin.java). Only factual item identifiers, labels and mappings are used here. No game assets or player records are bundled.
