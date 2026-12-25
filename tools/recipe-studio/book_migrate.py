"""
One-time consolidation of the guide book (run once, 2026-12-06; kept for reference).

    py -3 book_migrate.py            (from tools/recipe-studio; uses studio.json)

Before: one Patchouli entry per quest, all text in assets/quicreate/lang/en_us.json (book.json "i18n": true),
every entry locked behind the quests before it.
After:  sections with steps (see book.py), text inside the entry files, quest marks, softer locks.

What it does
  1. Text moves from the lang file into the entry and category files; the book.quicreate.skyblock.* keys are removed.
  2. Each old entry becomes a step. Its first page keeps the item and the tagline, a quest page carries the goal
     (and the how-to when both fit), the "Completed" page goes, and what it listed feeds a "Leads to" page.
  3. Grouping: an entry folds into another in the same main tab when its item is a direct ingredient of the other's
     item, nothing else in the tab uses it, and the old unlock links don't say otherwise. One level, 5 steps at most.
  4. Locks: each main tab opens at one gate (GATES); inside a tab only what followed a boss, a landing or a structure
     stays locked. The Field Guide and the side tabs keep their age gates.
  5. Links are rewritten to tab/section#step.
"""
import json
import re
import sys
from pathlib import Path

import book as B

K = "book.quicreate.skyblock."
GOAL = "$(l)Goal:$()"
MAIN = ["sky", "copper_iron", "zinc_brass", "improvements", "space", "moon", "mars", "venus_mercury", "glacio",
        "creative"]
# tab -> the old entry whose task opens it
GATES = {"zinc_brass": "copper_iron/zinc_mesh", "improvements": "zinc_brass/brass_mesh", "space": "improvements/steel",
         "moon": "space/rocket", "mars": "moon/tier_2_rocket", "venus_mercury": "mars/tier_3_rocket",
         "glacio": "venus_mercury/tier_4_rocket", "creative": "venus_mercury/witherite"}
MAX_STEPS = 5
QUEST_LINES = 10

W = {" ": 4, "!": 2, '"': 4, "'": 2, "(": 4, ")": 4, "*": 4, ",": 2, ".": 2, ":": 2, ";": 2, "<": 5, ">": 5, "@": 7,
     "I": 4, "[": 4, "]": 4, "`": 3, "f": 5, "i": 2, "k": 5, "l": 3, "t": 4, "{": 4, "|": 2, "}": 4, "~": 7}
CODE = re.compile(r"\$\(([^)]*)\)")


def lines_of(text, width=116):
    """Rough line count of Patchouli text in Minecraft's font (same rules as the studio's page preview)."""
    if not text:
        return 0
    n, x, bold, indent = 1, 0, False, 0
    pos = 0
    tokens = []
    for m in CODE.finditer(text):
        if m.start() > pos:
            tokens.append(("t", text[pos:m.start()]))
        tokens.append(("c", m.group(1)))
        pos = m.end()
    if pos < len(text):
        tokens.append(("t", text[pos:]))
    for kind, v in tokens:
        if kind == "c":
            if v == "br":
                n, x, indent = n + 1, 0, 0
            elif v in ("br2", "2br", "p"):
                n, x, indent = n + 2, 0, 0
            elif v.startswith("li"):
                if x or indent:
                    n += 1
                x, indent = 10, 10
            elif v in ("l", "bold"):
                bold = True
            elif v in ("", "reset", "clear"):
                bold = False
            continue
        for word in re.split(r"( )", v):
            w = sum(W.get(ch, 6) + (1 if bold else 0) for ch in word)
            if word != " " and x + w > width and x > indent:
                n, x = n + 1, indent
            x += w
    return n


def run(res, index=None, log=print):
    res = Path(res)
    lang_file = res / "assets/quicreate/lang/en_us.json"
    lang = json.loads(lang_file.read_text(encoding="utf-8"))
    bookjson = B.read_json(res / B.D_BOOK / "book.json")
    if not bookjson.get("i18n"):
        raise SystemExit("The book is already consolidated (book.json has no \"i18n\": true).")
    T = lambda k: lang.get(k, k) if isinstance(k, str) else k
    items = getattr(index, "items", None) or {}
    tags = getattr(index, "item_tags", None) or {}
    recipes = getattr(index, "recipes", None) or {}

    cats, E = {}, {}
    for f in sorted((res / B.A_BOOK / "categories").glob("*.json")):
        cats[f.stem] = B.read_json(f)
    for f in sorted((res / B.A_BOOK / "entries").glob("*/*.json")):
        E[f"{f.parent.name}/{f.stem}"] = B.read_json(f)

    def adv_json(a):
        f = B.Book.adv_file(res, a)
        return B.read_json(f) if f and f.exists() else None

    # ---- each old entry: its own task, its lock, its pages with the text put in
    own, clauses, opens, steps = {}, {}, {}, {}
    for eid, d in E.items():
        o = [p["advancement"] for p in d["pages"] if p.get("advancement") and "book_lock/" not in p["advancement"]]
        if o:
            own[eid] = o[-1]
    owner = {}
    for eid, a in own.items():
        if a not in owner or eid.split("/")[0] in MAIN:
            owner[a] = eid

    def lock_clauses(a):
        if not a:
            return []
        if "book_lock/" in a:
            return B.combo_clauses(adv_json(a) or {}) or []
        return [[a]]

    kinds, rows_of = {}, {}
    for eid, a in own.items():
        d = adv_json(a) or {}
        rows = [B.parse_criterion(c) for c in (d.get("criteria") or {}).values()]
        rows_of[eid] = rows
        kinds[eid] = {r["kind"] for r in rows}

    def name_of(item):
        it = items.get(item)
        return it["n"] if it else None

    def goal_text(rows):
        parts = []
        for r in rows:
            if r["kind"] != "item" or not name_of(r["item"]):
                return None
            parts.append(f"$(l){r['count']}$() $(item){name_of(r['item'])}$()")
        if not parts:
            return None
        return f"{GOAL} {parts[0]}" if len(parts) == 1 else GOAL + "".join("$(li)" + p for p in parts)

    def inline(p):
        q = dict(p)
        for k in ("text", "title", "name"):
            if k in q:
                q[k] = T(q[k])
        return q

    stats = {"quest_merged": 0, "quest_own_page": 0, "goal_auto": 0, "goal_kept": 0}
    for eid, d in E.items():
        a = own.get(eid)
        pages = [inline(p) for p in d["pages"]]
        done = [p for p in pages if a and p.get("advancement") == a]
        pages = [p for p in pages if not (a and p.get("advancement") == a)]
        opens[eid] = [m.group(1) for p in done for m in B.LINK_RE.finditer(p.get("text") or "")]
        clauses[eid] = lock_clauses(d.get("advancement"))
        if not a or not pages:
            steps[eid] = pages
            continue
        p0 = pages[0]
        text0 = p0.get("text") or ""
        blurb, old_goal = text0, ""
        if GOAL in text0:
            blurb, rest = text0.split(GOAL, 1)
            old_goal = GOAL + rest
        blurb = re.sub(r"(\$\(br2?\))+$", "", blurb)
        how_i = next((i for i, p in enumerate(pages[1:], 1) if B.ptype(p) == "patchouli:text"
                      and not p.get("advancement") and p.get("title") == "How to get it"), None)
        how = pages[how_i].get("text", "") if how_i else ""
        if GOAL in how:
            pre, post = how.split(GOAL, 1)
            pre = re.sub(r"(\$\(br2?\))+$", "", pre)
            if pre and not blurb:
                blurb = pre
            if not old_goal:
                old_goal = GOAL + post.split("$(br2)")[0]
            how = post.split("$(br2)", 1)[1] if "$(br2)" in post else ""
        goal = goal_text(rows_of[eid])
        if goal:
            stats["goal_auto"] += 1
        else:
            goal = "" if "listed on the next page" in old_goal else old_goal
            stats["goal_kept"] += 1
        if B.ptype(p0) == "patchouli:text" and how_i is None:
            # a plain reading page with a task: the page itself becomes the quest page
            p0["type"] = "patchouli:quest"
            p0["trigger"] = a
            if GOAL in text0 and goal:
                p0["text"] = blurb + ("$(br2)" if blurb else "") + goal
            steps[eid] = pages
            stats["quest_merged"] += 1
            continue
        if "text" in p0 or blurb:
            p0["text"] = blurb
        quest = {"type": "patchouli:quest", "trigger": a}
        if how_i and lines_of(goal) + (2 if goal and how else 0) + lines_of(how) <= QUEST_LINES:
            close = "" if not goal or goal.endswith("$()") else "$()"
            quest["text"] = goal + close + ("$(br2)" if goal and how else "") + how
            pages[how_i] = quest
            stats["quest_merged"] += 1
        else:
            quest["text"] = goal
            if how_i:
                pages[how_i]["text"] = how
                if not how:
                    pages.pop(how_i)
            pages.insert(1, quest)
            stats["quest_own_page"] += 1
        steps[eid] = pages

    # ---- old unlock links and recipes -> who folds into whom
    parents = {eid: sorted({owner[a] for c in cl for a in c if a in owner}) for eid, cl in clauses.items()}
    users = {}
    for c, ps in parents.items():
        for p in ps:
            users.setdefault(p, set()).add(c)

    def item_of(eid):
        r = rows_of.get(eid) or []
        return r[0]["item"] if len(r) == 1 and r[0]["kind"] == "item" else None

    made_from = {}
    for r in recipes.values():
        outs = r.get("out") or []
        if not outs or "i" not in outs[0]:
            continue
        ins = made_from.setdefault(outs[0]["i"], set())
        for s in [x for x in (r.get("in") or []) if isinstance(x, dict)]:
            for o in s.get("o") or []:
                if "i" in o:
                    ins.add(o["i"])
                elif "t" in o:
                    ins.update(tags.get(o["t"], []))
    folded, target_of = {}, {}
    for tab in MAIN:
        ids = sorted((e for e in E if e.split("/")[0] == tab), key=lambda e: E[e].get("sortnum", 0))
        it = {e: item_of(e) for e in ids}
        for p in ids:
            if not it[p] or B.ptype(E[p]["pages"][0]) != "patchouli:spotlight":
                continue
            uses = [c for c in ids if c != p and it[c] and it[c] != it[p] and it[p] in made_from.get(it[c], ())
                    and it[c] not in made_from.get(it[p], ())]
            if len(uses) != 1:
                continue
            c = uses[0]
            if not {u for u in users.get(p, ()) if u.split("/")[0] == tab} <= {c}:
                continue
            if p in folded or c in target_of or len(folded.get(c, [])) >= MAX_STEPS - 1:
                continue
            folded.setdefault(c, []).append(p)
            target_of[p] = c
    where = {}
    for eid in E:
        if eid in target_of:
            where[eid] = f"{target_of[eid]}#{eid.split('/')[1]}"
        elif eid in folded:
            where[eid] = f"{eid}#{eid.split('/')[1]}"
        else:
            where[eid] = eid

    def relink(text):
        def fix(m):
            new = where.get(m.group(1))
            return f"$(l:{new})" if new else m.group(0)
        return B.LINK_RE.sub(fix, text) if isinstance(text, str) and "$(l:" in text else text

    # ---- write
    class _NoIndex:
        cfg = {"repo": str(res.parents[2])}
    bk = B.Book(index or _NoIndex(), res / ".unused", res=res)

    gate_adv = {tab: own[e] for tab, e in GATES.items()}
    for tab, d in cats.items():
        c = {"name": T(d["name"]), "description": T(d.get("description", "")), "icon": d["icon"],
             "sortnum": d.get("sortnum", 0)}
        if d.get("parent"):
            c["parent"] = d["parent"]
        if tab in gate_adv:
            c["gate"] = gate_adv[tab]
        B.write_json(B.Book.cat_file(res, tab), c)
    gates = {tab: gate_adv.get(tab) for tab in cats}

    nonitem = {e for e, k in kinds.items() if k & {"kill", "dim", "structure"}}
    out_sections = 0
    for tab in cats:
        ids = sorted((e for e in E if e.split("/")[0] == tab), key=lambda e: (E[e].get("sortnum", 0), e))
        n = 0
        for eid in ids:
            if eid in target_of:
                continue
            d = E[eid]
            members = folded.get(eid, []) + [eid]
            sec = {"id": eid, "tab": tab, "name": T(d["name"]), "icon": d["icon"], "sortnum": n,
                   "priority": bool(d.get("priority")), "vis": "open", "after": {"mode": "all", "advs": []},
                   "done": "none", "intro": [], "steps": [], "outro": []}
            n += 1
            if eid in own or len(members) > 1:
                for m in members:
                    pages = [{k: relink(v) if k in ("text", "title") else v for k, v in p.items()} for p in steps[m]]
                    sec["steps"].append({"id": m.split("/")[1], "pages": pages, "task": own.get(m)})
                sec["done"] = "last" if own.get(eid) else "none"
                if len(members) > 1:
                    tag = re.match(r"^\$\(o\)(.*?)\$\(\)", steps[eid][0].get("text") or "")
                    sec["intro"] = [{"type": "patchouli:text", "title": sec["name"], "auto": "overview",
                                     "text": (tag.group(0) if tag else "") + "$(br2)" + B.OVERVIEW_MARK}]
            else:
                sec["intro"] = [{k: relink(v) if k in ("text", "title") else v for k, v in p.items()}
                                for p in steps[eid]]
            # locks
            outside = [c for m in members for c in clauses[m]]
            if tab in MAIN:
                keep = sorted({a for c in outside for a in c if owner.get(a) in nonitem
                               and owner[a].split("/")[0] == tab and owner[a] not in members})
                if keep:
                    sec["vis"], sec["after"] = "locked", {"mode": "all", "advs": keep}
            else:
                cl = [c for c in clauses[eid] if c]
                if len(cl) == 1:
                    sec["vis"], sec["after"] = "locked", {"mode": "all", "advs": cl[0]}
                elif cl and all(len(c) == 1 for c in cl):
                    sec["vis"], sec["after"] = "locked", {"mode": "any", "advs": [c[0] for c in cl]}
                elif cl:
                    sec["vis"], sec["after"] = "locked", {"mode": "all", "advs": [], "custom": d["advancement"]}
            # leads to
            leads = []
            for m in members:
                for o in opens[m]:
                    tgt = where.get(o, o).split("#")[0]
                    if tgt in E and tgt != eid and f"quicreate:{tgt}" not in leads:
                        leads.append(f"quicreate:{tgt}")
            if leads and sec["steps"]:
                sec["outro"] = [{"type": "patchouli:relations", "title": "Leads to", "entries": leads[:12]}]
            entry, advs = bk.build_entry(sec, gates, {own[m]: {"rows": rows_of[m]} for m in members if m in own})
            for aid, a in advs.items():
                B.write_json(B.Book.adv_file(res, aid), a)
            B.write_json(B.Book.entry_file(res, eid), entry)
            out_sections += 1
    for eid in target_of:
        B.Book.entry_file(res, eid).unlink()
    # combined locks nothing points at any more
    used = bk._used_advs()
    removed_locks = 0
    for f in sorted((res / B.D_ADV / "book_lock").rglob("*.json")):
        aid = "quicreate:" + f.relative_to(res / B.D_ADV).as_posix()[:-5]
        if aid not in used:
            f.unlink()
            removed_locks += 1
    for d in sorted((res / B.D_ADV / "book_lock").glob("*"), reverse=True):
        if d.is_dir() and not any(d.iterdir()):
            d.rmdir()
    # book.json + lang
    bookjson.pop("i18n", None)
    bookjson["name"] = T(bookjson["name"])
    bookjson["landing_text"] = relink(T(bookjson["landing_text"]))
    B.write_json(res / B.D_BOOK / "book.json", bookjson)
    gone = [k for k in lang if k.startswith(K)]
    for k in gone:
        del lang[k]
    with open(lang_file, "w", encoding="utf-8", newline="\n") as fh:
        json.dump(lang, fh, indent=2, ensure_ascii=False)
        fh.write("\n")
    rep = {"entries_before": len(E), "sections": out_sections, "folded": len(target_of),
           "multi_step_sections": len(folded), "lang_keys_removed": len(gone), "locks_removed": removed_locks, **stats,
           "groups": {c: [p.split("/")[1] for p in ps] for c, ps in sorted(folded.items())}}
    log(json.dumps(rep, indent=1))
    return rep


if __name__ == "__main__":
    here = Path(__file__).resolve().parent
    sys.path.insert(0, str(here))
    import studio
    cfg = studio.load_config()
    ix = studio.Index(cfg)
    ix.build()
    run(Path(cfg["repo"]) / "src" / "main" / "resources", ix)
