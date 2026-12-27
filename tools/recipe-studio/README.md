# Quicreate Recipe Studio

Local tool for browsing and editing every recipe and loot table in the Quicreate Skyblock pack.
Plan: `claude/quicreate-recipe-studio-plan.md` in the Minecraft Mods project.

## Run
Double-click `recipe-studio.bat` (or `py studio.py`). It indexes, then opens http://localhost:8765.
`py studio.py --check` indexes once and prints a report without starting the server.

## What it reads (later sources win)
1. vanilla `minecraft-1.20.1-client.jar` (Prism libraries)
2. every jar in the instance `mods/` folder (except `quicreate-*.jar`)
3. Quicreate `src/main/resources` (your source, so edits show up without a build)
4. CraftTweaker scripts in the instance `scripts/` folder (adds and removes)

## Icons
In game (any world), type `/qicons` once. Quicreate renders every item exactly as the inventory draws it into
`instance/minecraft/quicreate_icons/` (64×64 PNGs + `index.json`). Then press Reindex. `/qicons <modid>` redoes one mod.
Without an export, block items are drawn from their real block models (every part, rotated like the inventory view);
items drawn by code (rockets, chests, banners) have no icon until you run `/qicons`.

## Worksheet (right panel)
- Drag items (grid cells, recipe slots, the big icon), whole recipe cards and `#tag` chips onto it.
- Wheel zooms, drag empty space (or right-drag, or hold Space) pans. Tools: Move (V), Pen (P), Eraser (E, removes whole strokes), Text (T). F fits everything.
- Nodes that feed each other get arrows (Links). Double-click a node to open its item (on a recipe: the icon you clicked, or its output).
- Del removes selected nodes, Ctrl+Z / Ctrl+Y undo/redo. Shift-click selects several.
- Sheets save automatically to `worksheets/<name>.json` (New / Rename / Delete in the toolbar).

## Tech ages, materials and trees (stage 3)
- **Ages & materials** tab: the ordered ages (Andesite → Iron + Copper → Zinc → Gold → Moon → Mars → Venus → Mercury → Glacio),
  which material groups each age locks, pinned gate items, and custom material groups. Saved in `ages.json`.
- An item's **age** = the earliest age it can be made in (its cheapest route through the recipe tree). Items in a locked material
  group (iron, copper, zinc, gold, desh, ostrum, calorite…) are available from that age. Planet ages also count ores the planet
  generates (read from worldgen) and that planet's chest loot.
- **Pins**: on an item page, "Pin to age…" says "players get/unlock this here". Use it for gate items and for things the tool
  can't see (boss drops, ores placed by code). Everything made from a pinned item follows.
- **Requires / Can use**: materials every route needs / at least one route uses, all the way down.
- Left panel filters: age (only / up to / can't be made), jumps, and material chips (click: requires → can use → not used → off).
- **Circuit tiers** (Ages & materials tab): an ordered ladder of circuit kinds (default: `#quicreate:circuits`, ordered so a
  circuit built from another comes after it). An item's circuit tier = the highest tier every route to it uses. Filter
  "Needs circuit tier / up to / needs no circuit" in the left panel; shown on item pages and in tech trees.
- **Tech tree** button on an item page: the full tree with quantities, ◀ ▶ to switch recipes per step, raw totals per age, and
  "Send to worksheet".

## Editing recipes (stage 4)
- **Edit** on any recipe card, **✕** to remove it, **+ New recipe** on an item page. Disabled mod recipes show under
  "Removed recipes" with **Restore**.
- Visual editors for crafting (shaped/shapeless, mechanical crafting up to 9×9), smelting/blasting/smoking/campfire,
  stonecutting, Create machines (mixing, compacting, pressing, milling, crushing, cutting, deploying, item application,
  filling, emptying, washing, haunting, sandpaper), sifting, energising, Ad Astra alloying/compressing and weapon fusion.
  Every recipe also has a **JSON** tab (the only editor for NASA workbench and other unusual types).
  **Sequenced assembly** has a visual editor too (new or existing): starting item, in-progress item, loops, a list of steps
  (each with a drop-down: deploy with a held item, press, cut, fill with a fluid, energise; plus any other step type the pack's
  own sequenced recipes use), and weighted results with each one's share. The in-progress item is written into every step.
- **Reindex** also refreshes textures and icons: the page asks for them again, so a changed texture shows without restarting.
- Drag items, `#tags` or recipe cards onto slots; click a slot for count, chance, fluid amount, "use a tag instead",
  alternatives (Alt+drop adds one) and item search; right-click clears.
- Live preview card, problem list (unknown items, empty tags, missing output, duplicate of an existing recipe), and
  the age / circuit tier the output would get from this recipe.
- **Where saves go** (all in `src/main/resources`, nothing is committed or built):
  - a recipe Quicreate already has → that file;
  - another mod's recipe → an override at the same path;
  - new → `data/quicreate/recipes/<group>/<name>.json` (name suggested as `<output>_from_<input>`);
  - remove → delete Quicreate's own file, or a `forge:false` override for a mod's recipe;
  - items from mods outside Quicreate's dependencies get `forge:mod_loaded` conditions automatically.
- **Shaped key check:** Minecraft won't load a shaped or mechanical crafting recipe whose key has a letter the
  pattern never uses (or whose pattern uses a letter the key lacks). The editor flags it, and saving removes unused
  key letters. Every such recipe in the pack is listed on the Problems page and marked "broken" on its card.
- Safety: a save is refused if the file changed since you opened it (you can then overwrite on purpose); every
  overwrite/delete is backed up in `.studio-cache/backups/`; line endings are kept.
- **Changes** tab: everything written, with **Revert**, and **Sync changes to test world**, which copies them into
  `saves/<world>/datapacks/quicreate-studio/` so `/reload` shows them in game before you build.

## Item grid: families and hide toggles
- The grid only lists real items. Model files that are just looks an item switches to (compass and clock frames,
  armour + trim combinations, spears mid-throw, shields blocking…) are left out, using the `/qicons` export as the
  game's item list. Anything a recipe, loot table or tag uses is kept (marked if it isn't a real item), and items
  added to a mod after the last `/qicons` stay. Run `/qicons` again after adding items to refresh the list.
- **group families** (on by default): stairs, slabs, walls, spawn eggs, cards, colour sets (16 seats…) and wood sets
  collapse into one cell per mod with a `+N` badge; click it to open the family in place, click the `−` badge to close
  it, **open all** / **close all**. Searching and the age / material / circuit filters show items one by one.
- **hide:** spawn eggs, cards, music discs, pottery sherds. Only the grid; recipes, ages and everything else are
  unchanged. Remembered per browser.

## Editing loot tables (stage 5)
- **Loot tables** tab: filter, "only Quicreate's", **+ New loot table**, **Compare tables**. A table page shows every
  pool with the chance **per roll** and the expected amount **per open** (chest, kill or block), what pulls it in
  (**Used by**), and global loot modifiers that add to it. Buttons: **Edit**, **Copy as new**, **Compare…**,
  **Turn off** / **Delete**, and **Restore mod's table** for one Quicreate overrides.
- Editor (**Visual** + **JSON** tabs) works on the table's own JSON, so anything it doesn't show (alternatives, NBT,
  other functions and conditions, `random_sequence`) is kept exactly. Visual: table type; pools (rolls, per-luck rolls,
  % chance, killed by player, move/remove); entries (weight, count, looting, enchant, smelt when on fire, explosion
  decay; other functions and conditions as removable chips); add entries by dropping items / `#tags` from the left or
  typing an id, `#tag` or `table:ns:path`; **+ nothing** adds an empty roll. Odds update as you type.
- Checks: unknown items (Minecraft drops the whole table), empty or unknown tags, items from mods Quicreate doesn't
  depend on, empty pools, all-zero weights, unknown pulled-in tables, and a reminder that a new table needs something
  pointing at it.
- **Where saves go:** Quicreate's own table → that file; another mod's → an override at the same path; new →
  `data/quicreate/loot_tables/<folder>/<name>.json`; turning off a mod's table → an override with no pools (loot tables
  can't use `forge:false` in 1.20.1). Same backups, Changes log, Revert and test-world Sync as recipes.
- **Compare** (`#lootcmp=a|b|c|d`): up to four tables side by side, one row per item with the expected amount per open;
  items only one table drops are highlighted, the biggest amount is gold.
- Odds: conditions other than random chance (killed by player, tool, on fire…) are taken as met; luck isn't counted.

Paths are in `studio.json`. The Forge jar (for `forge:*` tags) is found automatically from the instance's `mmc-pack.json`;
set `"forge_jar"` in `studio.json` to override. Jar contents are cached in `.studio-cache/` (git-ignored) and re-read when a jar changes.
Exact icons come from `/quicreate exporticons` (stage 2) into `instance/minecraft/quicreate_icons/`; until then icons are built from jar textures.

## Stage 1: read-only browser
- Item browser: search by name, `@mod`, `#tag`.
- Item page: Made by (recipes, loot tables, loot modifiers, removed recipes) and Used in.
- Recipe types: every type in the pack, with a flag for types still using the generic reader.
- Problems: unparsed CraftTweaker lines, JSON errors, ids with no item model, condition types assumed true.

## Book tab (the Patchouli guide book)

Edits `quicreate:skyblock` in the Quicreate source: `book.py` (server), `web/book.js` (page). Plan and format:
`claude/quicreate-book-editor-plan.md` in the project docs.

- **Tabs → sections → steps → pages.** A section is one book entry; a step starts at the page with an `anchor`; a
  step's task is the advancement its milestone (or quest) page points at. All native Patchouli; the only extra is `"gate"` on a tab.
- **Front page** (top of the tabs column): the book's title (also the book item's name), subtitle and the text on
  the first page, with a preview and a line count. The texts are saved as lang keys in
  `assets/quicreate_guide/lang/en_us.json` and `book.json` points at the keys (other keys kept), so Send to game +
  F3+T (then reopen the book) shows changes like any page, and Undo covers them. Patchouli reads `book.json` itself
  only at start-up, so the first save (which switches it to keys) needs one mod rebuild.
- **Build previews (multiblocks):** checked as you type and on the Problems tab, with Patchouli's own rules: layers
  top to bottom, every layer the same rows, every row the same length, exactly one `0` (the centre), every other
  character mapped (`_` = anything, space = air). A 3D view shows the build as the page opens it, with a compass: drag
  to look around, **Spin** turns it at the book's speed, **Turn build 90°** rewrites the pattern and the block states
  together. Rows run west to east and letters north to south, and the page opens on the east and north sides, so the
  front goes on the east. It also lists pipe sides that join nothing and blocks the book can't draw (Create parts that
  only exist as an animation, such as crushing wheels: use a Picture page for those).
- **Tabs column:** drag to reorder, pick one for its settings (name, icon, parent, the step it opens after).
- **Sections column:** drag to reorder; drop a section on another to fold it in as a step; drop it on a tab to move it.
- **Section details:** icon (drop an item), name, Open / Locked / Hidden with "unlocks after" chips, when it counts as
  done, steps (drag to reorder, Pull out, delete, or drop an item to start a step), each step's task and pages.
- **Preview:** the pages as the game lays them out (Minecraft's font and line breaks), as a new player or with
  everything done, plus the tab's list as it sorts in game.
- **Save section** (Ctrl+S) writes the entry, its task advancements, combined locks and rewards. Every change first
  copies the whole book to `.studio-cache/book-backups/` (the last 30 are kept; a change that changes nothing leaves
  no copy).
- **Undo / Redo / History** (top bar): Undo asks first and lists exactly what it will take back (sections renamed or
  edited and how many pages, tabs, tasks, locks, rewards, the front page). Redo puts it back; any new change ends the
  redo chain. **History** is the change log, newest first: each change with what it did, "Look before" (view the book
  as it was) and "Undo back to here" (undoes that change and every newer one, after listing them all). Undo covers the
  book's files, not "Send to game".
- **Send to game** copies the book into `resourcepacks/quicreate-studio-book` and the tasks into the chosen world's
  `datapacks/quicreate-studio-book`. First time: enable the resource pack (on top) and
  `/datapack enable "file/quicreate-studio-book"`. Then F3+T for pages, `/reload` for tasks. No jar build needed.
- **Checks** (Problems tab and per section): an unknown item on an item page blanks the whole book in game, so it is
  flagged red; also missing recipes, creatures, links, locks and tasks.
- **Chapters (since the rebuild of 2026-12-06):** a tab is a place (The Sky), a section is a chapter for one system
  (Sifting, Heat...), a step is a milestone. A chapter opens with a context page, then a **Milestones** page the
  studio writes (the list of steps), then one page per milestone.
- **Milestone page** (`quicreate:milestone`, drawn by `templates/milestone.json`, which the studio writes): heading,
  item, a few lines of text and the Complete / Incomplete mark, on one page. It needs an item and a task; a step
  without a task is saved as a plain item page.
- **Sub-milestone:** picked on the step's row. It is listed indented under the milestone above it (the resource a mesh
  gives). Saved as `"role": "sub"` on the step's page (Patchouli ignores it).
- **"Requires ..." on a greyed chapter:** a locked section shows "Requires Zinc" in the book's list, made from the names
  of the steps that unlock it. The studio keeps those texts in `assets/quicreate/lang/en_us.json`
  (`book.quicreate.locked.<tab>.<section>`), and `GuideLockedLabelMixin` in the mod swaps them in for "(Locked)".
- Saving never reformats a task file whose content did not change, and keeps a task's toast icon while it is still one
  of the items the task asks for.
- `book_sky.py` is the one-time rebuild that wrote The Sky (kept for reference, with its chapter list at the top).
  `book_migrate.py` and `book_regroup.py` are the two earlier passes over the old book; they no longer apply.
