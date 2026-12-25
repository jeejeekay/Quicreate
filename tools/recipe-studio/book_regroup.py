#!/usr/bin/env python3
"""One-time regroup of the guide book around tech goals (2026-12-06, after book_migrate.py).

A section is a tech goal: a mesh, a rod or tackle, a machine. Inside it sit the goal itself, what it takes
(steps folded in by book_migrate.py) and what it gets you:
  - a mesh section gets the resources that mesh sifts (the first mesh in the chapter that gives them);
  - a rod or tackle section gets the fish its text names, and each fish's shed item right after it;
  - a machine section gets the materials its recipe type makes (mill, press, mixer, extruder, energiser).
Steps never leave their chapter. Kept for reference: the book is edited in the studio's Book tab from here on.

    py -3 book_regroup.py            show the plan
    py -3 book_regroup.py --apply    regroup the book in the Quicreate source
"""
import collections
import re
import sys
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))

import book as B  # noqa: E402

MAIN = ["sky", "copper_iron", "zinc_brass", "improvements", "space", "moon", "mars", "venus_mercury", "glacio",
        "creative"]
# machine item -> the recipe types it runs (materials only: machines that build machines are left alone)
MACHINES = {
    "create:millstone": {"create:milling"},
    "create:mechanical_press": {"create:pressing"},
    "create:mechanical_mixer": {"create:mixing"},
    "create_mechanical_extruder:mechanical_extruder": {"create_mechanical_extruder:extruding"},
    "create_new_age:basic_energiser": {"create_new_age:energising"},
}
# by hand: sources the data can't show
EXTRA = {
    "copper_iron/kelpy_balls": "copper_iron/fishing_rod",   # fishing's loot boxes
    "mars/ancient_debris": "mars/mars_sifting",             # sifted from conglomerate with the Moon's mesh
}
FISH_RE = re.compile(r"\d+% in (plain )?(water|overworld lava)")
SHED_RE = re.compile(r"Shed by ")


def plan(bk, index, log=print):
    d = bk.read()
    secs = {s["id"]: s for s in d["sections"] if s["tab"] in MAIN}
    tasks = d["tasks"]
    order = {sid: (MAIN.index(s["tab"]), s["sortnum"]) for sid, s in secs.items()}
    parent = {}
    for f in (bk.res / B.D_ADV / "skyblock").glob("*.json"):
        j = B.read_json(f)
        parent[f"quicreate:skyblock/{f.stem}"] = j.get("parent")

    def ancestors(adv):
        seen = []
        while adv and adv not in seen:
            seen.append(adv)
            adv = parent.get(adv)
        return seen[1:]

    step_at, first_text, item_of = {}, {}, {}
    for sid, s in secs.items():
        for st in s["steps"]:
            key = f"{sid}#{st['id']}"
            step_at[key] = (s, st)
            item_of[key] = bk.step_item(st, tasks.get(st.get("task")))
            first_text[key] = (st["pages"][0].get("text") or "") if st["pages"] else ""

    def sec_item(s):
        """The goal's item: the last step without a role, else the first intro item page."""
        for st in reversed(s["steps"]):
            if not st.get("role"):
                return item_of.get(f"{s['id']}#{st['id']}"), st
        for p in s["intro"]:
            if B.ptype(p) == "patchouli:spotlight" and isinstance(p.get("item"), str):
                return p["item"].split(",")[0], None
        return None, None

    # recipes: who sifts what, what each machine type makes
    sift = collections.defaultdict(set)      # item -> meshes
    made = collections.defaultdict(set)      # item -> recipe types
    for r in index.recipes.values():
        if r.get("removed") or r.get("disabled"):
            continue
        if r.get("type") == "createsifter:sifting":
            mesh = [o["i"] for sl in r.get("in") or [] if sl.get("r") == "mesh" for o in sl.get("o") or [] if "i" in o]
            for o in r.get("out") or []:
                if "i" in o and mesh:
                    sift[o["i"]].add(mesh[0])
        else:
            for o in r.get("out") or []:
                if isinstance(o, dict) and "i" in o and o.get("p", 1) >= 0.5:
                    made[o["i"]].add(r.get("type"))

    moves = {}   # step key -> (host section id, after step key or None, why)

    by_tab = collections.defaultdict(list)
    for sid, s in secs.items():
        by_tab[s["tab"]].append(s)
    for tab in MAIN:
        tabsecs = sorted(by_tab[tab], key=lambda s: s["sortnum"])
        goal = {s["id"]: sec_item(s) for s in tabsecs}
        # ---- fish: the rod or tackle the fish's own text names
        tackle = [(s, goal[s["id"]][0]) for s in tabsecs
                  if (goal[s["id"]][0] or "").startswith("orefishfarm:") and "Tackle" in "".join(
                      (p.get("text") or "") for st in s["steps"] for p in st["pages"][:1])]
        rod = next((s for s in tabsecs if goal[s["id"]][0] == "minecraft:fishing_rod"), None)
        fish_host = {}
        for s in tabsecs:
            cand = [(f"{s['id']}#{st['id']}", st["pages"][0]) for st in s["steps"]]
            if not s["steps"] and s["intro"] and B.ptype(s["intro"][0]) == "patchouli:spotlight":
                cand = [(s["id"], s["intro"][0])]
            for key, p in cand:
                text = p.get("text") or ""
                if not FISH_RE.search(text) or not str(p.get("item", "")).startswith("orefishfarm:"):
                    continue
                host = next((t for t, _ in tackle if t["name"] in text), None)
                if host is None and "water" in text and rod is not None:
                    host = rod
                if host is not None and host["id"] != s["id"]:
                    moves[key] = (host["id"], None, f"caught with {host['name']}")
                    fish_host[key.split("#")[-1].split("/")[-1]] = (host["id"], key)
        # ---- what a fish sheds follows its fish
        for s in tabsecs:
            for st in s["steps"]:
                key = f"{s['id']}#{st['id']}"
                if key in moves or not SHED_RE.search(first_text[key]):
                    continue
                par = (parent.get(st.get("task")) or "").split("/")[-1].replace("custom_sifting_", "")
                if par in fish_host:
                    if fish_host[par][0] != s["id"]:
                        moves[key] = (fish_host[par][0], fish_host[par][1], "shed by " + par)
                else:   # the fish stays a section of its own: its shed item joins it
                    fs = next((x for x in tabsecs if x["id"].split("/")[1] == par or
                               any(y["id"] == par for y in x["steps"])), None)
                    if fs is not None and fs["id"] != s["id"]:
                        moves[key] = (fs["id"], None, "shed by " + par)
        # ---- sifting: the first mesh section of the chapter whose mesh gives the item
        meshes = [(s, goal[s["id"]][0]) for s in tabsecs if (goal[s["id"]][0] or "").startswith("createsifter:")
                  and "mesh" in goal[s["id"]][0]]
        for s in tabsecs:
            for st in s["steps"]:
                key = f"{s['id']}#{st['id']}"
                it = item_of[key]
                if key in moves or not it or it.startswith("createsifter:"):
                    continue
                host = next((m for m, mesh in meshes if mesh in sift.get(it, ()) and m["id"] != s["id"]), None)
                if host is not None and (goal[s["id"]][1] is st or len(s["steps"]) > 1):
                    moves[key] = (host["id"], None, f"sifted with the {host['name']}")
        # ---- by hand
        for src, host in EXTRA.items():
            if src in secs and host in secs and secs[src]["tab"] == tab and len(secs[src]["steps"]) == 1:
                key = f"{src}#{secs[src]['steps'][0]['id']}"
                moves.setdefault(key, (host, None, "listed by hand"))
        # ---- machines: materials made by the machine's recipe type; only whole one-step sections
        hosts_now = {h for h, _, _ in moves.values()}
        for s in tabsecs:
            mach = MACHINES.get(goal[s["id"]][0] or "")
            gst = goal[s["id"]][1]
            if not mach or gst is None:
                continue
            for o in tabsecs:
                left = [x for x in o["steps"] if f"{o['id']}#{x['id']}" not in moves]   # after the moves above
                if o["id"] == s["id"] or len(left) != 1 or o["id"] in hosts_now:
                    continue
                key = f"{o['id']}#{left[0]['id']}"
                it = item_of[key]
                if not it or not (made.get(it, set()) & mach) or it in MACHINES:
                    continue
                if left[0].get("task") in ancestors(gst.get("task")):
                    continue    # the machine is built from it: it comes first
                moves[key] = (s["id"], None, f"made in the {s['name']}")
    out = []
    for key, (host, after, why) in moves.items():
        out.append({"key": key, "host": host, "after": after, "why": why})
    out.sort(key=lambda m: (order[m["host"]], 0 if m["after"] is None else 1, m["why"] == "listed by hand",
                            order.get(m["key"].split("#")[0], (99, 0)), m["key"]))
    return secs, out


# the tackle is numbered in its own text: 1 Squid Spinner, 2 Shell Sinker, 3 Puffloater; the Lava Rod needs tackle 1
REORDER = {"copper_iron": ["copper_iron/squid_spinner", "copper_iron/lava_rod", "copper_iron/shell_sinker",
                           "copper_iron/puffloater"]}


def apply(bk, moves, log=print):
    """Run the plan with the Book tab's own operations (pull out, fold in, save)."""
    # steps book_migrate.py folded in were all things the section's last step is made from
    takes = collections.defaultdict(set)
    for sid, f, d in list(bk._all_entries()):
        if sid.split("/")[0] in MAIN:
            sec = bk._model(sid)
            if len(sec["steps"]) > 1 and not any(st.get("role") for st in sec["steps"]):
                takes[sid] = {st["id"] for st in sec["steps"][:-1]}
    new_key = {}       # old step key -> step id now
    gets = collections.OrderedDict()
    # fish first, then what they shed, so each shed item lands right after its fish
    for m in [x for x in moves if x["after"] is None] + [x for x in moves if x["after"] is not None]:
        src_sid, _, step = m["key"].partition("#")
        src = bk._model(src_sid)
        if step and len(src["steps"]) > 1:
            takes[src_sid].discard(step)
            src_sid = bk.op_split({"id": src_sid, "step": step})["id"]
        host = bk._model(m["host"])
        at = len(host["steps"])
        if m["after"] and m["after"] in new_key:
            at = [s["id"] for s in host["steps"]].index(new_key[m["after"]]) + 1
        before = {s["id"] for s in host["steps"]}
        bk.op_fold({"from": src_sid, "into": m["host"], "index": at})
        now = [s["id"] for s in bk._model(m["host"])["steps"] if s["id"] not in before]
        new_key[m["key"]] = now[0] if now else step
        gets.setdefault(m["host"], set()).update(now)
    for sid in list(dict.fromkeys(list(gets) + list(takes))):
        if not bk.entry_file(bk.res, sid).exists():
            continue
        sec = bk._model(sid)
        for st in sec["steps"]:
            st["role"] = "gets" if st["id"] in gets.get(sid, ()) else "takes" if st["id"] in takes.get(sid, ()) else None
        rank = {"takes": 0, None: 1, "gets": 2}
        sec["steps"].sort(key=lambda s: rank[s.get("role")])   # stable: keeps the order inside each group
        if sid in gets and any(s.get("task") for s in sec["steps"]):
            sec["done"] = "all"
        for p in sec["outro"]:      # a "Leads to" page holds 12 buttons
            if B.ptype(p) == "patchouli:relations" and len(p.get("entries") or []) > 12:
                p["entries"] = p["entries"][:12]
        bk.op_save_section({"section": sec, "tasks": bk._tasks_of(sec), "mtime": sec["mtime"]})
    for tab, want in REORDER.items():
        ids = [s for s, f, d in sorted(bk._all_entries(), key=lambda x: (x[2].get("sortnum", 0), x[0]))
               if s.split("/")[0] == tab]
        want = [w for w in want if w in ids]
        if len(want) > 1:
            at = min(ids.index(w) for w in want)
            rest = [i for i in ids if i not in want]
            at = len([i for i in ids[:at] if i not in want])
            bk.op_order({"tab": tab, "ids": rest[:at] + want + rest[at:]})
    return list(gets)


def main():
    import studio
    cfg = studio.load_config()
    index = studio.Index(cfg)
    index.build()
    bk = B.Book(index, HERE / ".studio-cache")
    secs, moves = plan(bk, index)
    cur = None
    for m in moves:
        if m["host"] != cur:
            cur = m["host"]
            print(f"\n{secs[cur]['name']}  ({cur})")
        print(f"    gets  {m['key']:44} {m['why']}")
    print(f"\n{len(moves)} steps to move into {len({m['host'] for m in moves})} sections")
    if "--apply" in sys.argv:
        with bk.lock:
            bk.snapshot("before the tech-goal regroup")
            apply(bk, moves)
        print("done")


if __name__ == "__main__":
    main()
