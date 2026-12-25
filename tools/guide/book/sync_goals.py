"""Make the guide book's "Goal:" amounts match the quest advancements.

The quests (data/quicreate/advancements/skyblock|side/...) decide how many of each item the player needs
(quicreate:has_items "count"). The book text (lang en_us.json) only describes it, so after changing a
count, run this from the repo root to rewrite the numbers in the book:

    python tools/guide/book/sync_goals.py

For each Patchouli entry, the page locked behind the entry's own advancement tells which quest it is.
On every page of that entry whose text has a "Goal:" list, the bold amounts ($(l)N$()) are replaced, in
order, by the counts of that advancement's item criteria. Pages whose number of amounts doesn't match
the number of item criteria are left alone and listed, so they can be fixed by hand.
"""
import json
import os
import re
import sys

ROOT = os.path.abspath(sys.argv[1]) if len(sys.argv) > 1 else os.getcwd()
RES = os.path.join(ROOT, "src", "main", "resources")
ADV = os.path.join(RES, "data", "quicreate", "advancements")
ENTRIES = os.path.join(RES, "assets", "quicreate", "patchouli_books", "skyblock", "en_us", "entries")
LANG = os.path.join(RES, "assets", "quicreate", "lang", "en_us.json")
AMOUNT = re.compile(r"\$\(l\)(\d+)\$\(\)")

with open(LANG, encoding="utf-8") as f:
    lang = json.load(f)

changed, skipped, keys_done = [], [], set()
for cat in sorted(os.listdir(ENTRIES)):
    for fn in sorted(os.listdir(os.path.join(ENTRIES, cat))):
        with open(os.path.join(ENTRIES, cat, fn), encoding="utf-8") as f:
            entry = json.load(f)
        own = [p["advancement"] for p in entry["pages"]
               if p.get("advancement", "").startswith("quicreate:") and "book_lock/" not in p["advancement"]]
        if not own:
            continue
        path = os.path.join(ADV, *own[0].split(":", 1)[1].split("/")) + ".json"
        if not os.path.exists(path):
            skipped.append(f"{cat}/{fn[:-5]}: no advancement file for {own[0]}")
            continue
        with open(path, encoding="utf-8") as f:
            adv = json.load(f)
        counts = [c["conditions"]["count"] for c in adv.get("criteria", {}).values()
                  if isinstance(c.get("conditions"), dict) and "count" in c["conditions"]]
        for page in entry["pages"]:
            key = page.get("text")
            if not key or key in keys_done or "Goal:" not in lang.get(key, ""):
                continue
            head, goal = lang[key].split("Goal:", 1)
            # the goal list ends at the next paragraph ("How:" etc.)
            goal_list, sep, rest = goal.partition("$(br2)")
            found = AMOUNT.findall(goal_list)
            if not found:
                continue
            if len(found) != len(counts):
                skipped.append(f"{cat}/{fn[:-5]}: {len(found)} amounts in the text, {len(counts)} in {own[0]}")
                continue
            it = iter(counts)
            new_list = AMOUNT.sub(lambda m: f"$(l){next(it)}$()", goal_list)
            if new_list != goal_list:
                lang[key] = head + "Goal:" + new_list + sep + rest
                changed.append(f"{cat}/{fn[:-5]}: {', '.join(found)} -> {', '.join(map(str, counts))}")
            keys_done.add(key)

with open(LANG, "w", encoding="utf-8", newline="\n") as f:
    json.dump(lang, f, indent=2, ensure_ascii=False)
    f.write("\n")

print(f"{len(changed)} goal lines updated")
for line in changed:
    print("  " + line)
if skipped:
    print(f"{len(skipped)} left alone (check by hand):")
    for line in skipped:
        print("  " + line)
