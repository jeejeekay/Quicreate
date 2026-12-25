"""
Recipe Studio, Book tab: reads and writes the pack's Patchouli guide book (quicreate:skyblock) in the Quicreate source.

The Patchouli files are the source of truth. One entry file is a SECTION; inside it a STEP starts at the page that has
an "anchor" and runs to the next one, and the step's task is the advancement its quest page points at ("trigger").

  book      data/quicreate/patchouli_books/skyblock/book.json
  tabs      assets/quicreate/patchouli_books/skyblock/en_us/categories/<tab>.json   (+ "gate", a studio-only key)
  sections  assets/quicreate/patchouli_books/skyblock/en_us/entries/<tab>/<section>.json
  tasks     data/quicreate/advancements/skyblock/<id>.json, side/<tab>/<id>.json
  locks     data/quicreate/advancements/book_lock/<tab>/<section>.json   (a lock that needs more than one step)
  done      data/quicreate/advancements/book_done/<tab>/<section>.json   (a section finished by all of its steps)
  rewards   data/quicreate/functions/rewards/....mcfunction

Every change first copies the whole book to .studio-cache/book-backups/ (the last 3 are kept). Never runs git.
"""
import json
import os
import re
import shutil
import threading
import time
from pathlib import Path

NS = "quicreate"
BOOK = "skyblock"
A_BOOK = f"assets/{NS}/patchouli_books/{BOOK}/en_us"
D_BOOK = f"data/{NS}/patchouli_books/{BOOK}"
D_ADV = f"data/{NS}/advancements"
D_FN = f"data/{NS}/functions"
KEEP = 30   # changes kept for Undo and the history list
SLUG_RE = re.compile(r"[^a-z0-9_]+")
ID_RE = re.compile(r"^[a-z0-9_]+$")
LINK_RE = re.compile(r"\$\(l:([^)#]+)(#[^)]*)?\)")
OVERVIEW_MARK = "$(l)Steps$()"
ROLES = ("sub",)           # a sub-milestone sits under the milestone before it (indented in the chapter's list)
STEP_PAGE = f"{NS}:milestone"   # one page: title, item, a line of text and the tick (templates/milestone.json)
TASK_PAGES = ("patchouli:quest", STEP_PAGE)
ITEM_PAGES = ("patchouli:spotlight", STEP_PAGE)
LOCK_KEY = f"book.{NS}.locked."   # lang keys read by GuideLockedLabelMixin: what a greyed chapter says
LANG = f"assets/{NS}/lang/en_us.json"
# The front page's texts live as lang keys in a small lang file of their own (lang files of every namespace merge), so
# "Send to game" + F3+T updates them like the pages, and Undo covers them. book.json only holds the keys.
FRONT_DIR = f"assets/{NS}_guide"
FRONT_LANG = f"{FRONT_DIR}/lang/en_us.json"
FRONT_KEYS = {"name": f"book.{NS}.front.title", "subtitle": f"book.{NS}.front.subtitle",
              "landing_text": f"book.{NS}.front.landing"}
# Laid out like Patchouli's own item page, with the quest page's separator and status line at the bottom.
STEP_TEMPLATE = {"components": [
    {"type": "patchouli:header", "text": "#title", "x": -1, "y": -1},
    {"type": "patchouli:item", "item": "#item", "x": 50, "y": 15, "framed": True, "link_recipe": True},
    {"type": "patchouli:text", "text": "#text", "x": 0, "y": 40},
    {"type": "patchouli:separator", "x": -1, "y": 131},
    {"type": "patchouli:header", "text": "Complete!", "color": "008b1a", "x": -1, "y": 139,
     "advancement": "#trigger"},
    {"type": "patchouli:header", "text": "Incomplete", "color": "8b1a1a", "x": -1, "y": 139,
     "advancement": "#trigger", "negate_advancement": True},
]}


def overview_blurb(text):
    """The hand-written part of a chapter's list page: everything before the generated list."""
    cut = min([i for i in (text.find(m) for m in ("$(li", OVERVIEW_MARK)) if i >= 0] or [len(text)])
    return re.sub(r"(\$\(br2?\))+$", "", text[:cut])


def overview_lists(sid, steps, name_of):
    return "".join(f"$({'li2' if st.get('role') == 'sub' else 'li'})$(l:{sid}#{st['id']}){name_of(st)}$(/l)"
                   for st in steps)


RECIPE_PAGES = {
    "patchouli:crafting": ("crafting_shaped", "crafting_shapeless"),
    "patchouli:smelting": ("minecraft:smelting",),
    "patchouli:blasting": ("minecraft:blasting",),
    "patchouli:smoking": ("minecraft:smoking",),
    "patchouli:campfire": ("minecraft:campfire_cooking",),
    "patchouli:stonecutting": ("minecraft:stonecutting",),
    "patchouli:smithing": ("minecraft:smithing",),
}
ENTRY_KEYS = ("name", "icon", "category", "sortnum", "priority", "advancement", "secret", "turnin", "entry_color",
              "read_by_default", "extra_recipe_mappings", "pages")


class BookError(Exception):
    pass


class Conflict(BookError):
    pass


def slug(text, fallback="section"):
    s = SLUG_RE.sub("_", (text or "").lower()).strip("_")
    return s or fallback


def ptype(p):
    t = p.get("type", "patchouli:text")
    return t if ":" in t else "patchouli:" + t


def read_json(f):
    with open(f, encoding="utf-8-sig") as fh:
        return json.load(fh)


def multiblock_problems(mb):
    """What Patchouli 1.20.1-85 (DenseMultiblock) refuses in an inline multiblock: layers top to bottom, every layer
    the same number of rows, every row the same length, exactly one centre "0", every other character mapped
    ("_" = anything, " " = air, "0" = the centre, mapped or not)."""
    out = []
    if not isinstance(mb, dict):
        return ["The build preview has no blocks"]
    pat, mapping = mb.get("pattern"), mb.get("mapping") or {}
    if not isinstance(pat, list) or not pat or not all(isinstance(l, list) and l for l in pat):
        return ["The pattern must be a list of layers, each a list of rows"]
    rows = {len(l) for l in pat}
    if len(rows) > 1:
        out.append(f"Every layer needs the same number of rows (found {', '.join(map(str, sorted(rows)))})")
    widths = {len(r) for l in pat for r in l if isinstance(r, str)}
    if len(widths) > 1:
        out.append(f"Every row needs the same length (found {', '.join(map(str, sorted(widths)))})")
    zeros = sum(r.count("0") for l in pat for r in l if isinstance(r, str))
    if zeros == 0:
        out.append('No centre: put exactly one "0" where the structure is anchored')
    elif zeros > 1:
        out.append(f'"0" is the centre mark and may appear only once (found {zeros}). Use another letter for the '
                   'other blocks of that kind, e.g. "C", and map it too')
    unmapped = sorted({c for l in pat for r in l if isinstance(r, str) for c in r} - set(mapping) - {"_", " ", "0"})
    if unmapped:
        out.append("Not mapped to a block: " + " ".join(f'"{c}"' for c in unmapped))
    bad_keys = [k for k in mapping if len(k) != 1]
    if bad_keys:
        out.append("Mapping keys must be one character: " + ", ".join(bad_keys))
    return out


def write_json(f, obj):
    f = Path(f)
    text = json.dumps(obj, indent=2, ensure_ascii=False) + "\n"
    if f.exists():
        try:    # same content: leave the file (and its own formatting) alone
            was = f.read_text(encoding="utf-8")
            if was == text or json.loads(was) == json.loads(text):
                return False
        except Exception:
            pass
    f.parent.mkdir(parents=True, exist_ok=True)
    tmp = f.with_suffix(".studio-tmp")
    with open(tmp, "w", encoding="utf-8", newline="\n") as fh:
        fh.write(text)
    os.replace(tmp, f)
    return True


def combo_advancement(clauses):
    """Hidden advancement earned once any clause (a list of advancements, all needed) holds."""
    crit = {}
    for i, clause in enumerate(clauses):
        crit[f"c{i}"] = {
            "trigger": "minecraft:location",  # vanilla checks it once a second per player
            "conditions": {"player": [{
                "condition": "minecraft:entity_properties", "entity": "this",
                "predicate": {"type_specific": {"type": "player", "advancements": {a: True for a in clause}}}}]},
        }
    return {"criteria": crit, "requirements": [list(crit)]}


def combo_clauses(d):
    try:
        return [sorted(c["conditions"]["player"][0]["predicate"]["type_specific"]["advancements"])
                for c in d["criteria"].values()]
    except Exception:
        return None


# ------------------------------------------------------------------------------------------------ tasks
def parse_criterion(c):
    """Advancement criterion -> an editable row, or a raw row the editor leaves alone."""
    t, cond = c.get("trigger"), c.get("conditions") or {}
    try:
        if t == "quicreate:has_items" and set(cond) <= {"item", "tag", "count"}:
            n = int(cond.get("count", 1))
            if "item" in cond and "tag" not in cond:
                return {"kind": "item", "item": cond["item"], "count": n}
            if "tag" in cond and "item" not in cond:
                return {"kind": "tag", "tag": cond["tag"], "count": n}
        if t == "minecraft:inventory_changed" and set(cond) == {"items"} and len(cond["items"]) == 1:
            it = cond["items"][0]
            if set(it) <= {"items", "count"} and len(it.get("items", [])) == 1:
                n = it.get("count", 1)
                n = n.get("min", 1) if isinstance(n, dict) else n
                return {"kind": "item", "item": it["items"][0], "count": int(n)}
        if t == "minecraft:player_killed_entity" and set(cond) == {"entity"} and isinstance(cond["entity"], dict) \
                and set(cond["entity"]) == {"type"} and isinstance(cond["entity"]["type"], str):
            return {"kind": "kill", "entity": cond["entity"]["type"]}
        if t == "minecraft:changed_dimension" and set(cond) == {"to"}:
            return {"kind": "dim", "to": cond["to"]}
        if t == "minecraft:location" and set(cond) == {"player"} and isinstance(cond["player"], dict) \
                and set(cond["player"]) == {"location"} and set(cond["player"]["location"]) == {"structure"}:
            return {"kind": "structure", "structure": cond["player"]["location"]["structure"]}
    except Exception:
        pass
    return {"kind": "raw"}


def make_criterion(row):
    k = row["kind"]
    if k == "item":
        return {"trigger": "quicreate:has_items", "conditions": {"count": int(row.get("count") or 1), "item": row["item"]}}
    if k == "tag":
        return {"trigger": "quicreate:has_items", "conditions": {"count": int(row.get("count") or 1), "tag": row["tag"]}}
    if k == "kill":
        return {"trigger": "minecraft:player_killed_entity", "conditions": {"entity": {"type": row["entity"]}}}
    if k == "dim":
        return {"trigger": "minecraft:changed_dimension", "conditions": {"to": row["to"]}}
    if k == "structure":
        return {"trigger": "minecraft:location", "conditions": {"player": {"location": {"structure": row["structure"]}}}}
    raise BookError("unknown task kind " + str(k))


def row_fields(row):
    return {k: v for k, v in row.items() if k in ("kind", "item", "tag", "count", "entity", "to", "structure")}


# ------------------------------------------------------------------------------------------------ the book
class Book:
    def __init__(self, index, cache_dir, res=None):
        self.index = index
        self.cache = Path(cache_dir)
        self.lock = threading.RLock()
        self._res = Path(res) if res else None

    # ---------------------------------------------------------------- paths
    @property
    def res(self):
        return self._res or Path(self.index.cfg["repo"]) / "src" / "main" / "resources"

    @property
    def backups(self):
        return self.cache / "book-backups"

    @staticmethod
    def entry_file(root, sid):
        tab, _, name = sid.partition("/")
        if not (ID_RE.match(tab) and ID_RE.match(name)):
            raise BookError(f"bad section id: {sid}")
        return Path(root) / A_BOOK / "entries" / tab / (name + ".json")

    @staticmethod
    def cat_file(root, tab):
        if not ID_RE.match(tab):
            raise BookError(f"bad tab id: {tab}")
        return Path(root) / A_BOOK / "categories" / (tab + ".json")

    @staticmethod
    def adv_file(root, adv):
        ns, _, p = adv.partition(":")
        if ns != NS or not re.match(r"^[a-z0-9_/]+$", p) or ".." in p:
            return None
        return Path(root) / D_ADV / (p + ".json")

    @staticmethod
    def fn_file(root, fn):
        ns, _, p = fn.partition(":")
        if ns != NS or not re.match(r"^[a-z0-9_/]+$", p):
            return None
        return Path(root) / D_FN / (p + ".mcfunction")

    @staticmethod
    def mtime(f):
        try:
            return str(Path(f).stat().st_mtime_ns)
        except OSError:
            return None

    def exists(self, root=None):
        return (Path(root or self.res) / A_BOOK / "entries").is_dir()

    # ---------------------------------------------------------------- reading
    def read_task(self, root, adv):
        f = self.adv_file(root, adv)
        if not f or not f.exists():
            return None
        try:
            d = read_json(f)
        except Exception as e:
            return {"adv": adv, "error": str(e), "rows": [], "mode": "all"}
        rows = []
        for key, c in (d.get("criteria") or {}).items():
            row = parse_criterion(c)
            row["key"] = key
            if row["kind"] == "raw":
                row["raw"] = c
                row["label"] = c.get("trigger", "?")
            rows.append(row)
        req = d.get("requirements")
        mode = "all"
        if req and len(rows) > 1:
            if len(req) == 1:
                mode = "any"
            elif not all(len(g) == 1 for g in req):
                mode = "custom"
        disp = d.get("display") or {}
        title = disp.get("title")
        title = title.get("text") if isinstance(title, dict) else title
        desc = disp.get("description")
        desc = desc.get("text") if isinstance(desc, dict) else desc
        out = {"adv": adv, "rows": rows, "mode": mode, "title": title or "", "desc": desc or "",
               "toast": bool(disp.get("show_toast")), "reward": None, "rewardFn": None}
        fn = (d.get("rewards") or {}).get("function")
        if fn:
            out["rewardFn"] = fn
            ff = self.fn_file(root, fn)
            if ff and ff.exists():
                lines = ff.read_text(encoding="utf-8").splitlines()
                out["reward"] = "\n".join(x for x in lines if x.strip() and not x.lstrip().startswith("#"))
        return out

    def read_section(self, root, sid, d, gates):
        tab = sid.split("/")[0]
        pages = d.get("pages") or []
        intro, steps, outro, cur = [], [], [], None
        for p in pages:
            if isinstance(p, str):
                p = {"type": "patchouli:text", "text": p}
            if p.get("anchor"):
                cur = {"id": p["anchor"], "pages": [p], "task": None,
                       "role": p.get("role") if p.get("role") in ROLES else None}
                steps.append(cur)
            elif cur is None:
                intro.append(p)
            else:
                cur["pages"].append(p)
        if steps:
            last = steps[-1]["pages"]
            while len(last) > 1 and ptype(last[-1]) == "patchouli:relations":
                outro.insert(0, last.pop())
        for s in steps:
            for p in s["pages"]:
                if ptype(p) in TASK_PAGES and p.get("trigger"):
                    s["task"] = p["trigger"]
                    break
        lock, gate = d.get("advancement"), gates.get(tab)
        after = {"mode": "all", "advs": [], "custom": None}
        vis = "open"
        if lock and lock != gate:
            vis = "hidden" if d.get("secret") else "locked"
            if lock.startswith(f"{NS}:book_lock/"):
                f = self.adv_file(root, lock)
                cl = combo_clauses(read_json(f)) if f and f.exists() else None
                if cl and len(cl) == 1:
                    after["advs"] = cl[0]
                elif cl and all(len(c) == 1 for c in cl):
                    after = {"mode": "any", "advs": [c[0] for c in cl], "custom": None}
                else:
                    after["custom"] = lock
            else:
                after["advs"] = [lock]
        turnin = d.get("turnin")
        tasks = [s["task"] for s in steps if s["task"]]
        if not turnin:
            done = "none"
        elif tasks and turnin == tasks[-1]:
            done = "last"
        elif turnin.startswith(f"{NS}:book_done/"):
            done = "all"
        else:
            done = "custom"
        sec = {
            "id": sid, "tab": tab, "name": d.get("name", ""), "icon": d.get("icon", ""),
            "sortnum": d.get("sortnum", 0), "priority": bool(d.get("priority")),
            "color": d.get("entry_color") or "", "vis": vis, "after": after, "done": done,
            "turnin": turnin if done == "custom" else None,
            "intro": intro, "steps": steps, "outro": outro,
            "extra": {k: v for k, v in d.items() if k not in ENTRY_KEYS},
            "mtime": self.mtime(self.entry_file(root, sid)),
        }
        return sec

    def read(self, root=None):
        """The whole book as one JSON-ready dict."""
        root = Path(root or self.res)
        out = {"exists": self.exists(root), "tabs": [], "sections": [], "tasks": {}, "advs": {}, "format": "sections"}
        if not out["exists"]:
            return out
        try:
            out["book"] = read_json(root / D_BOOK / "book.json")
        except Exception:
            out["book"] = {}
        if out["book"].get("i18n"):
            out["format"] = "lang"   # text still in the lang file: run the consolidation first
        gates = {}
        cdir = root / A_BOOK / "categories"
        for f in sorted(cdir.glob("*.json")) if cdir.is_dir() else []:
            try:
                d = read_json(f)
            except Exception as e:
                d = {"name": f.stem, "error": str(e)}
            tab = f.stem
            gates[tab] = d.get("gate")
            par = d.get("parent") or ""
            out["tabs"].append({
                "id": tab, "name": d.get("name", tab), "description": d.get("description", ""),
                "icon": d.get("icon", ""), "sortnum": d.get("sortnum", 0),
                "parent": par.split(":", 1)[1] if ":" in par else par, "gate": d.get("gate") or "",
                "secret": bool(d.get("secret")),
                "extra": {k: v for k, v in d.items() if k not in ("name", "description", "icon", "sortnum", "parent",
                                                                  "gate", "secret")},
                "mtime": self.mtime(f)})
        out["tabs"].sort(key=lambda t: (t["sortnum"], t["id"]))
        out["locked"] = self.lock_texts() if root == Path(self.res) else {}
        edir = root / A_BOOK / "entries"
        for f in sorted(edir.glob("*/*.json")):
            sid = f"{f.parent.name}/{f.stem}"
            try:
                d = read_json(f)
                sec = self.read_section(root, sid, d, gates)
            except Exception as e:
                sec = {"id": sid, "tab": f.parent.name, "name": f.stem, "icon": "", "sortnum": 0, "error": str(e),
                       "vis": "open", "after": {"mode": "all", "advs": [], "custom": None}, "done": "none",
                       "intro": [], "steps": [], "outro": [], "extra": {}, "mtime": self.mtime(f), "priority": False,
                       "color": "", "turnin": None}
            out["sections"].append(sec)
            for s in sec["steps"]:
                if s["task"] and s["task"] not in out["tasks"]:
                    t = self.read_task(root, s["task"])
                    if t:
                        out["tasks"][s["task"]] = t
        out["sections"].sort(key=lambda s: (s["tab"], s["sortnum"], s["id"]))
        # every quest advancement, for the "unlocks after" chips and the tab gates
        owner = {}
        for sec in out["sections"]:
            for s in sec["steps"]:
                if s["task"]:
                    owner.setdefault(s["task"], (sec["id"], s["id"]))
        adir = root / D_ADV
        for sub in ("skyblock", "side"):
            for f in sorted((adir / sub).rglob("*.json")) if (adir / sub).is_dir() else []:
                aid = f"{NS}:{f.relative_to(adir).as_posix()[:-5]}"
                o = owner.get(aid)
                label = None
                if not o:
                    try:
                        t = (read_json(f).get("display") or {}).get("title")
                        label = t.get("text") if isinstance(t, dict) else t
                    except Exception:
                        pass
                out["advs"][aid] = {"sec": o[0], "step": o[1]} if o else {"label": label or aid.split("/")[-1]}
        out["front"] = self.front(root, out.get("book") or {})
        out["backups"] = self.list_backups()
        out["redo"] = self.list_redo()
        out["problems"] = self.check(out)
        out["names"] = {"entities": getattr(self.index, "entities", {}),
                        "dimensions": getattr(self.index, "dimensions", [])}
        return out

    # ---------------------------------------------------------------- checks
    def check(self, book):
        ix = self.index
        items = getattr(ix, "items", None) or {}
        recipes = getattr(ix, "recipes", None) or {}
        entities = getattr(ix, "entities", None) or {}
        tags = getattr(ix, "item_tags", None) or {}
        have_index = bool(items)
        secs = {s["id"]: s for s in book["sections"]}
        tabs = {t["id"] for t in book["tabs"]}
        anchors = {s["id"]: {st["id"] for st in s["steps"]} for s in book["sections"]}
        advs = book["advs"]
        out = []

        def add(sev, sid, msg, step=None):
            out.append({"sev": sev, "sec": sid, "step": step, "msg": msg})

        def item_ok(s):
            s = s.strip()
            if s.startswith("tag:"):
                return (s[4:] in tags) or not have_index
            iid = re.split(r"[{#]", s)[0]
            it = items.get(iid)
            return (it is not None and not it.get("x")) or not have_index

        def adv_ok(a):
            if a in advs:
                return True
            f = self.adv_file(self.res, a)
            return bool(f and f.exists())

        for t in book["tabs"]:
            if t.get("error"):
                add("bad", t["id"], f"The tab file can't be read: {t['error']}")
            if t["gate"] and not adv_ok(t["gate"]):
                add("bad", t["id"], f"Tab {t['name']} opens after a step that no longer exists ({t['gate']})")
            if t["parent"] and t["parent"] not in tabs:
                add("bad", t["id"], f"Tab {t['name']} sits under a tab that doesn't exist ({t['parent']})")
            if t["icon"] and not t["icon"].endswith(".png") and not item_ok(t["icon"]):
                add("warn", t["id"], f"Tab {t['name']}: icon {t['icon']} isn't an item in the pack")
        for s in book["sections"]:
            sid = s["id"]
            if s.get("error"):
                add("bad", sid, f"The file can't be read: {s['error']}")
                continue
            if s["tab"] not in tabs:
                add("bad", sid, f"It is in a tab that doesn't exist ({s['tab']}); Patchouli will refuse the book")
            if s["icon"] and not s["icon"].endswith(".png") and not item_ok(s["icon"]):
                add("warn", sid, f"Icon {s['icon']} isn't an item in the pack")
            if s["vis"] != "open" and not s["after"]["advs"] and not s["after"]["custom"]:
                add("warn", sid, "It is locked but nothing unlocks it")
            for a in s["after"]["advs"]:
                if not adv_ok(a):
                    add("bad", sid, f"It unlocks after a step that no longer exists ({a})")
            seen = set()
            groups = [(None, s["intro"])] + [(st["id"], st["pages"]) for st in s["steps"]] + [(None, s["outro"])]
            if not any(pp for _, pp in groups):
                add("bad", sid, "It has no pages; Patchouli will refuse the book")
            for st in s["steps"]:
                if st["id"] in seen:
                    add("bad", sid, f"Two steps share the id {st['id']}", st["id"])
                seen.add(st["id"])
                if st["task"] and st["task"] not in book["tasks"]:
                    add("bad", sid, f"The task {st['task']} has no advancement file, so it can never be finished",
                        st["id"])
                t = book["tasks"].get(st["task"]) if st["task"] else None
                for row in (t or {}).get("rows", []):
                    if row["kind"] == "item" and not item_ok(row["item"]):
                        add("bad", sid, f"The task asks for {row['item']}, which isn't an item in the pack", st["id"])
                    if row["kind"] == "tag" and have_index and row["tag"] not in tags:
                        add("bad", sid, f"The task asks for the tag #{row['tag']}, which has no items", st["id"])
                    if row["kind"] == "kill" and entities and row["entity"] not in entities:
                        add("warn", sid, f"The task asks to defeat {row['entity']}, which the studio can't find",
                            st["id"])
            for step, pages in groups:
                for p in pages:
                    t = ptype(p)
                    if t == STEP_PAGE and not p.get("trigger"):
                        add("bad", sid, "A milestone page has no task (it would show both Complete and Incomplete)",
                            step)
                    if t == STEP_PAGE and not p.get("item"):
                        add("bad", sid, "A milestone page has no item. Patchouli blanks the whole book for this.", step)
                    if t in ITEM_PAGES:
                        raw = p.get("item", "")
                        for part in (raw if isinstance(raw, str) else "").split(","):
                            if part.strip() and not item_ok(part):
                                add("bad", sid, f"Item page shows {part.strip()}, which isn't in the pack. "
                                    "Patchouli blanks the whole book for this.", step)
                    elif t in RECIPE_PAGES:
                        for k in ("recipe", "recipe2"):
                            rid = p.get(k)
                            if not rid or not have_index:
                                continue
                            r = recipes.get(rid)
                            if r is None:
                                add("warn", sid, f"Recipe page: {rid} doesn't exist (removed or renamed)", step)
                            elif not any(w in r.get("type", "") for w in RECIPE_PAGES[t]):
                                add("warn", sid, f"Recipe page: {rid} is a {r.get('type')} recipe, which a "
                                    f"{t.split(':')[1]} page can't show", step)
                    elif t == "patchouli:entity":
                        e = re.split(r"[{]", p.get("entity", ""))[0]
                        if entities and e not in entities:
                            add("bad", sid, f"Creature page shows {e}, which the studio can't find", step)
                    elif t == "patchouli:multiblock" and "multiblock" in p:
                        for m in multiblock_problems(p.get("multiblock")):
                            add("bad", sid, f"Build preview{(' ' + p['name']) if p.get('name') else ''}: {m}. "
                                "Patchouli refuses the page.", step)
                    elif t == "patchouli:relations":
                        for e in p.get("entries", []):
                            if e.split(":", 1)[-1] not in secs or ":" not in e:
                                add("bad", sid, f"\"Related sections\" lists {e}, which doesn't exist", step)
                    if t in TASK_PAGES:
                        if p.get("trigger") and not adv_ok(p["trigger"]):
                            add("bad", sid, f"Quest page points at {p['trigger']}, which doesn't exist", step)
                    if p.get("advancement") and not adv_ok(p["advancement"]):
                        add("bad", sid, f"A page is shown after {p['advancement']}, which doesn't exist", step)
                    for key in ("text", "title"):
                        v = p.get(key)
                        if not isinstance(v, str):
                            continue
                        for m in LINK_RE.finditer(v):
                            tgt, anc = m.group(1), (m.group(2) or "")[1:]
                            if tgt.startswith("http"):
                                continue
                            tgt = tgt.split(":", 1)[-1]
                            if tgt in tabs and not anc:
                                continue
                            if tgt not in secs:
                                add("warn", sid, f"A link points at {tgt}, which doesn't exist", step)
                            elif anc and anc not in anchors[tgt]:
                                add("warn", sid, f"A link points at step {anc} of {tgt}, which doesn't exist", step)
        return out

    # ---------------------------------------------------------------- backups
    def _book_paths(self, root):
        root = Path(root)
        return [root / A_BOOK, root / D_BOOK, root / FRONT_DIR, root / D_ADV / "skyblock", root / D_ADV / "side",
                root / D_ADV / "book_lock", root / D_ADV / "book_done", root / D_FN / "rewards"]

    def list_backups(self):
        b = self.backups
        if not b.is_dir():
            return []
        out = []
        for d in sorted((x for x in b.iterdir() if x.is_dir()), reverse=True):
            note = ""
            try:
                note = (d / "note.txt").read_text(encoding="utf-8")
            except Exception:
                pass
            out.append({"id": d.name, "when": d.name, "note": note})
        return out

    def snapshot(self, note=""):
        """Copy the book as it is now; keep the newest KEEP copies."""
        if not self.exists():
            return None
        stamp = time.strftime("%Y%m%d-%H%M%S")
        dst = self.backups / stamp
        n = 1
        while dst.exists():
            n += 1
            dst = self.backups / f"{stamp}-{n}"
        for src in self._book_paths(self.res):
            if src.exists():
                shutil.copytree(src, dst / src.relative_to(self.res))
        dst.mkdir(parents=True, exist_ok=True)
        (dst / "note.txt").write_text(note, encoding="utf-8")
        for old in self.list_backups()[KEEP:]:
            shutil.rmtree(self.backups / old["id"], ignore_errors=True)
        return dst.name

    def backup_root(self, bid):
        d = (self.backups / bid).resolve()
        if self.backups.resolve() not in d.parents or not d.is_dir():
            raise BookError("no such backup")
        return d

    def restore(self, bid):
        src = self.backup_root(bid)
        tmp_keep = self.cache / "book-restore-tmp"
        shutil.rmtree(tmp_keep, ignore_errors=True)
        shutil.copytree(src, tmp_keep)          # the backup may be rotated out by the snapshot below
        self.snapshot("before restoring " + bid)
        for dst in self._book_paths(self.res):
            rel = dst.relative_to(self.res)
            if dst.exists():
                shutil.rmtree(dst)
            if (tmp_keep / rel).exists():
                shutil.copytree(tmp_keep / rel, dst)
        shutil.rmtree(tmp_keep, ignore_errors=True)

    def clear_backups(self):
        shutil.rmtree(self.backups, ignore_errors=True)

    # ---------------------------------------------------------------- writing
    def _gates(self):
        out = {}
        d = self.res / A_BOOK / "categories"
        for f in d.glob("*.json") if d.is_dir() else []:
            try:
                out[f.stem] = read_json(f).get("gate")
            except Exception:
                out[f.stem] = None
        return out

    def _all_entries(self):
        d = self.res / A_BOOK / "entries"
        for f in sorted(d.glob("*/*.json")):
            try:
                yield f"{f.parent.name}/{f.stem}", f, read_json(f)
            except Exception:
                continue

    def _used_advs(self, skip_sid=None):
        """Advancements the book still points at (quest pages, locks, done marks, tab gates, combined locks)."""
        used = set()
        for sid, f, d in self._all_entries():
            if sid == skip_sid:
                continue
            for k in ("advancement", "turnin"):
                if d.get(k):
                    used.add(d[k])
            for p in d.get("pages") or []:
                if isinstance(p, dict):
                    for k in ("trigger", "advancement"):
                        if p.get(k):
                            used.add(p[k])
        used.update(g for g in self._gates().values() if g)
        for sub in ("book_lock", "book_done"):
            dd = self.res / D_ADV / sub
            for f in dd.rglob("*.json") if dd.is_dir() else []:
                try:
                    for c in combo_clauses(read_json(f)) or []:
                        used.update(c)
                except Exception:
                    pass
        return used

    def delete_adv(self, adv):
        """Remove a task's advancement; advancements that had it as parent move up to its parent."""
        f = self.adv_file(self.res, adv)
        if not f or not f.exists() or not (adv.startswith(f"{NS}:skyblock/") or adv.startswith(f"{NS}:side/")):
            return
        try:
            d = read_json(f)
        except Exception:
            d = {}
        parent = d.get("parent")
        for sub in ("skyblock", "side"):
            dd = self.res / D_ADV / sub
            for g in dd.rglob("*.json") if dd.is_dir() else []:
                try:
                    x = read_json(g)
                except Exception:
                    continue
                if x.get("parent") == adv:
                    if parent:
                        x["parent"] = parent
                    else:
                        x.pop("parent", None)
                    write_json(g, x)
        fn = (d.get("rewards") or {}).get("function")
        ff = self.fn_file(self.res, fn) if fn else None
        if ff and ff.exists():
            ff.unlink()
        f.unlink()

    def write_task(self, task, name, icon, tab):
        """Create or update one task advancement from its editor model."""
        adv = task["adv"]
        f = self.adv_file(self.res, adv)
        if not f:
            raise BookError(f"tasks must be quicreate advancements: {adv}")
        d = read_json(f) if f.exists() else None
        if d is None:
            d = {"parent": f"{NS}:skyblock/root",
                 "display": {"icon": {"item": "minecraft:book"}, "title": {"text": name or "Step"},
                             "description": {"text": ""}, "frame": "goal", "show_toast": True,
                             "announce_to_chat": False, "hidden": True},
                 "criteria": {}, "requirements": []}
        old = d.get("criteria") or {}
        crit, keys = {}, []
        for row in task.get("rows", []):
            key = row.get("key")
            if row["kind"] == "raw":
                if key in old:
                    crit[key] = old[key]
                    keys.append(key)
                continue
            new = make_criterion(row)
            if key in old and row_fields(parse_criterion(old[key])) == row_fields(row):
                new = old[key]           # untouched: keep the file's own wording
            if not key or key in crit:
                n = 0
                while f"task{n}" in crit or f"task{n}" in old:
                    n += 1
                key = f"task{n}"
            crit[key] = new
            keys.append(key)
        if not crit:
            raise BookError(f"the task of \"{name}\" has nothing to do; add a row or set the step to reading only")
        d["criteria"] = crit
        mode = task.get("mode", "all")
        if mode == "any":
            d["requirements"] = [keys]
        elif mode == "all" or set(sum(d.get("requirements") or [], [])) != set(keys):
            d["requirements"] = [[k] for k in keys]
        disp = d.get("display")
        if isinstance(disp, dict):
            if name:
                disp["title"] = {"text": name}
            if "desc" in task and isinstance(disp.get("description"), dict):
                disp["description"]["text"] = task.get("desc") or ""
            items = getattr(self.index, "items", None) or {}
            cur = (disp.get("icon") or {}).get("item") if isinstance(disp.get("icon"), dict) else None
            asked = {r.get("item") for r in task.get("rows", []) if r.get("kind") == "item"}
            keep = cur and cur in asked and (not items or cur in items)     # e.g. one of several sheets
            if not keep and icon and not icon.endswith(".png") and (not items or icon in items):
                disp["icon"] = {"item": icon}
        reward = task.get("reward")
        fn = (d.get("rewards") or {}).get("function")
        if reward is not None and (reward.strip() or fn):
            if not fn:
                fn = f"{NS}:rewards/" + adv.split(":", 1)[1].split("/", 1)[1]
                d.setdefault("rewards", {})["function"] = fn
            ff = self.fn_file(self.res, fn)
            if ff:
                ff.parent.mkdir(parents=True, exist_ok=True)
                head = f"# Reward for \"{name}\". Edited in Recipe Studio (Book tab).\n"
                with open(ff, "w", encoding="utf-8", newline="\n") as fh:
                    fh.write(head + (reward.strip() + "\n" if reward.strip() else ""))
        write_json(f, d)

    def new_adv_id(self, tab, step_id, taken):
        base = f"{NS}:side/{tab}/" if self._is_side(tab) else f"{NS}:skyblock/"
        n, cand = 1, base + step_id
        while cand in taken or (self.adv_file(self.res, cand) and self.adv_file(self.res, cand).exists()):
            n += 1
            cand = f"{base}{step_id}_{n}"
        return cand

    def _is_side(self, tab):
        f = self.cat_file(self.res, tab)
        try:
            return bool(read_json(f).get("parent"))
        except Exception:
            return False

    @staticmethod
    def step_name(step):
        for p in step.get("pages") or []:
            for k in ("title", "name"):
                if p.get(k):
                    return re.sub(r"\$\([^)]*\)", "", p[k])
            break
        return step.get("id", "")

    @staticmethod
    def step_item(step, task=None):
        for p in step.get("pages") or []:
            if ptype(p) in ITEM_PAGES and isinstance(p.get("item"), str):
                s = p["item"].split(",")[0].strip()
                if s and not s.startswith("tag:"):
                    return re.split(r"[{#]", s)[0]
            break
        for row in (task or {}).get("rows", []):
            if row["kind"] == "item":
                return row["item"]
        return None

    def build_entry(self, sec, gates, tasks):
        """Section model -> (entry json, extra advancement files {id: json})."""
        sid, tab = sec["id"], sec["tab"]
        steps = sec.get("steps") or []
        intro = [p for p in sec.get("intro") or [] if p.get("auto") != "overview"]
        old_over = next((p for p in sec.get("intro") or [] if p.get("auto") == "overview"), None)
        seen = set()
        for st in steps:
            if not ID_RE.match(st.get("id") or ""):
                raise BookError(f"bad step id \"{st.get('id')}\" (letters, digits and _ only)")
            if st["id"] in seen:
                raise BookError(f"two steps are called {st['id']}")
            seen.add(st["id"])
            if not st.get("pages"):
                raise BookError(f"step {st['id']} has no pages")
        if len(steps) >= 2:
            blurb = ""
            if old_over and isinstance(old_over.get("text"), str):
                blurb = overview_blurb(old_over["text"])
            over = {"type": "patchouli:text", "title": "Milestones" if intro else sec["name"], "auto": "overview",
                    "text": (blurb + "$(br2)" if blurb else "") + overview_lists(sid, steps, self.step_name)}
            intro = intro[:1] + [over] + intro[1:]      # context on the left page, the list on the right
        pages, extra_map = list(intro), {}
        for st in steps:
            first = True
            for p in st["pages"]:
                p = dict(p)
                p.pop("anchor", None)
                p.pop("role", None)
                if first:
                    p = {"type": p.get("type", "patchouli:text"), "anchor": st["id"],
                         **({"role": st["role"]} if st.get("role") in ROLES and len(steps) > 1 else {}),
                         **{k: v for k, v in p.items() if k != "type"}}
                    if ptype(p) not in ITEM_PAGES:
                        it = self.step_item(st, tasks.get(st.get("task")))
                        if it:
                            extra_map.setdefault(it, len(pages))
                    first = False
                if ptype(p) == STEP_PAGE and not st.get("task"):
                    # no task, no tick: the same page as a plain item page
                    p = {**{k: v for k, v in p.items() if k != "trigger"}, "type": "patchouli:spotlight",
                         "link_recipe": True}
                if ptype(p) in TASK_PAGES:
                    if st.get("task"):
                        p["trigger"] = st["task"]
                    else:
                        p.pop("trigger", None)
                if ptype(p) == STEP_PAGE:
                    # the template reads these four; a missing one makes Patchouli throw the whole book away
                    if not p.get("item"):
                        raise BookError(f"the milestone page of step {st['id']} needs an item")
                    p.setdefault("title", self.step_name(st))
                    p.setdefault("text", "")
                pages.append(p)
        pages += list(sec.get("outro") or [])
        if not pages:
            raise BookError(f"{sec['name'] or sid} has no pages")
        advs = {}
        d = {"name": sec.get("name") or sid.split("/")[1], "icon": sec.get("icon") or "minecraft:book",
             "category": f"{NS}:{tab}", "sortnum": int(sec.get("sortnum") or 0)}
        if sec.get("priority"):
            d["priority"] = True
        gate = gates.get(tab)
        after = sec.get("after") or {}
        lock = None
        if sec.get("vis") in ("locked", "hidden"):
            if after.get("custom"):
                lock = after["custom"]
            elif len(after.get("advs") or []) == 1:
                lock = after["advs"][0]
            elif len(after.get("advs") or []) > 1:
                lock = f"{NS}:book_lock/{sid}"
                a = sorted(set(after["advs"]))
                advs[lock] = combo_advancement([[x] for x in a] if after.get("mode") == "any" else [a])
        if lock:
            d["advancement"] = lock
            if sec.get("vis") == "hidden":
                d["secret"] = True
        elif gate:
            d["advancement"] = gate
        step_tasks = [st["task"] for st in steps if st.get("task")]
        done = sec.get("done") or "none"
        if done == "custom" and sec.get("turnin"):
            d["turnin"] = sec["turnin"]
        elif done == "last" and step_tasks:
            d["turnin"] = step_tasks[-1]
        elif done == "all" and step_tasks:
            if len(step_tasks) == 1:
                d["turnin"] = step_tasks[0]
            else:
                d["turnin"] = f"{NS}:book_done/{sid}"
                advs[d["turnin"]] = combo_advancement([sorted(set(step_tasks))])
        if sec.get("color"):
            d["entry_color"] = sec["color"]
        if extra_map:
            d["extra_recipe_mappings"] = extra_map
        d.update(sec.get("extra") or {})
        d["pages"] = pages
        return d, advs

    def write_section(self, sec, tasks, gates=None, old=None):
        """Write one section and everything hanging off it. `old` = its model before the edit (or None)."""
        gates = gates if gates is not None else self._gates()
        sid = sec["id"]
        if sec["tab"] not in gates:
            raise BookError(f"no such tab: {sec['tab']}")
        taken = set()
        for st in sec.get("steps") or []:
            t = st.get("task")
            if t == "new":
                t = st["task"] = self.new_adv_id(sec["tab"], st["id"], taken)
                tasks.setdefault(t, st.get("newTask") or {"adv": t, "rows": [], "mode": "all"})
                tasks[t]["adv"] = t
            st.pop("newTask", None)
            if t:
                taken.add(t)
        d, advs = self.build_entry(sec, gates, tasks)
        for st in sec.get("steps") or []:
            t = tasks.get(st.get("task")) if st.get("task") else None
            if t and t.get("rows") is not None and not t.get("error"):
                self.write_task(t, self.step_name(st), self.step_item(st, t), sec["tab"])
        for sub in ("book_lock", "book_done"):
            aid = f"{NS}:{sub}/{sid}"
            f = self.adv_file(self.res, aid)
            if aid in advs:
                write_json(f, advs[aid])
            elif f.exists() and aid not in (d.get("advancement"), d.get("turnin")):
                f.unlink()
        write_json(self.entry_file(self.res, sid), d)
        if old:
            gone = {s.get("task") for s in old.get("steps") or []} - taken - {None}
            if gone:
                used = self._used_advs()
                for a in gone:
                    if a not in used:
                        self.delete_adv(a)
        return d

    def rewrite_links(self, mapping, drop=()):
        """mapping: 'tab/sec' or 'tab/sec#step' -> new target. drop: section ids to take out of relation pages."""
        if not mapping and not drop:
            return

        def fix(m):
            tgt, anc = m.group(1), m.group(2) or ""
            pre = ""
            if ":" in tgt and not tgt.startswith("http"):
                pre, tgt = tgt.split(":", 1)
                pre += ":"
            new = mapping.get(tgt + anc) or (mapping.get(tgt) if tgt in mapping else None)
            if new is None:
                return m.group(0)
            if tgt + anc not in mapping and anc and "#" not in new:
                new += anc
            return f"$(l:{pre}{new})"

        for sid, f, d in self._all_entries():
            changed = False
            for p in d.get("pages") or []:
                if not isinstance(p, dict):
                    continue
                for k in ("text", "title"):
                    if isinstance(p.get(k), str) and "$(l:" in p[k]:
                        new = LINK_RE.sub(fix, p[k])
                        if new != p[k]:
                            p[k], changed = new, True
                if ptype(p) == "patchouli:relations" and p.get("entries"):
                    ents = []
                    for e in p["entries"]:
                        key = e.split(":", 1)[-1]
                        if key in drop:
                            continue
                        key = (mapping.get(key) or key).split("#")[0]
                        e2 = f"{NS}:{key}"
                        if e2 not in ents and key != sid:
                            ents.append(e2)
                    if ents != p["entries"]:
                        p["entries"], changed = ents, True
            if changed:
                d["pages"] = [p for p in d["pages"] if not (isinstance(p, dict) and ptype(p) == "patchouli:relations"
                                                            and not p.get("entries"))] or d["pages"]
                write_json(f, d)

    # ---------------------------------------------------------------- operations
    def op(self, body):
        with self.lock:
            name = body.get("op")
            fn = getattr(self, "op_" + str(name), None)
            if not fn:
                raise BookError("unknown operation " + str(name))
            snap = None
            if name not in ("send", "clear_backups", "restore", "undo", "redo") and not self._just_reordered(name):
                snap = self.snapshot(body.get("note") or name.replace("_", " "))
            try:
                res = fn(body) or {}
                if name not in ("send", "clear_backups"):
                    self.sync_extras()
            finally:
                # a change that changed nothing (or failed before writing) leaves no undo step
                if snap and not self.diff_files(self.backups / snap, self.res):
                    shutil.rmtree(self.backups / snap, ignore_errors=True)
                    snap = None
            if snap:
                self.clear_redo()   # a new change ends the redo chain, like any editor
            res["book"] = self.read()
            return res

    # ---------------------------------------------------------------- template + "Requires ..." texts
    def lock_texts(self):
        """{section id: "Requires Zinc"} for every locked section, from the names of the steps that unlock it."""
        names = {}
        entries = list(self._all_entries())
        for sid, f, d in entries:
            sec = self.read_section(self.res, sid, d, {})
            for st in sec["steps"]:
                if st.get("task"):
                    names[st["task"]] = self.step_name(st)
        out = {}
        for sid, f, d in entries:
            lock = d.get("advancement")
            if not lock:
                continue
            clauses = [[lock]]
            if lock.startswith(f"{NS}:book_lock/"):
                lf = self.adv_file(self.res, lock)
                clauses = (combo_clauses(read_json(lf)) if lf and lf.exists() else None) or []
            if not clauses or any(a not in names for c in clauses for a in c):
                continue
            parts = [" and ".join(names[a] for a in c) for c in clauses]
            out[sid] = "Requires " + " or ".join(parts)
        return out

    def sync_extras(self):
        """Write what hangs off the whole book: the milestone page template and the lock texts in the lang file."""
        if not self.exists():
            return
        write_json(self.res / A_BOOK / "templates" / "milestone.json", STEP_TEMPLATE)
        lf = self.res / LANG
        try:
            lang = json.loads(lf.read_text(encoding="utf-8"))
        except Exception:
            return
        want = {LOCK_KEY + sid.replace("/", "."): text for sid, text in self.lock_texts().items()}
        have = {k: v for k, v in lang.items() if k.startswith(LOCK_KEY)}
        if want == have:
            return
        lang = {k: v for k, v in lang.items() if not k.startswith(LOCK_KEY)}
        lang.update(sorted(want.items()))
        tmp = lf.with_suffix(".studio-tmp")
        with open(tmp, "w", encoding="utf-8", newline="\n") as fh:
            json.dump(lang, fh, indent=2, ensure_ascii=False)
        os.replace(tmp, lf)

    def _just_reordered(self, name):
        """A run of drags is one change: don't let it push the older versions out."""
        if name not in ("order", "order_tabs"):
            return False
        b = self.list_backups()
        if not b or not b[0]["note"].startswith("reorder"):
            return False
        try:
            return time.time() - (self.backups / b[0]["id"]).stat().st_mtime < 120
        except OSError:
            return False

    def _model(self, sid):
        f = self.entry_file(self.res, sid)
        if not f.exists():
            raise BookError(f"no such section: {sid}")
        return self.read_section(self.res, sid, read_json(f), self._gates())

    def _tasks_of(self, sec):
        out = {}
        for st in sec["steps"]:
            if st.get("task"):
                t = self.read_task(self.res, st["task"])
                if t:
                    out[st["task"]] = t
        return out

    def _renumber(self, tab, ids=None):
        cur = sorted(((d.get("sortnum", 0), sid, f, d) for sid, f, d in self._all_entries()
                      if sid.split("/")[0] == tab), key=lambda x: (x[0], x[1]))
        order = [x[1] for x in cur]
        if ids:
            order = [i for i in ids if i in order] + [i for i in order if i not in ids]
        by = {x[1]: x for x in cur}
        for n, sid in enumerate(order):
            _, _, f, d = by[sid]
            if d.get("sortnum") != n:
                d["sortnum"] = n
                write_json(f, d)

    def _free_sid(self, tab, base):
        base = slug(base)
        n, sid = 1, f"{tab}/{base}"
        while self.entry_file(self.res, sid).exists():
            n += 1
            sid = f"{tab}/{base}_{n}"
        return sid

    def op_save_section(self, b):
        sec = b["section"]
        f = self.entry_file(self.res, sec["id"])
        old = None
        if f.exists():
            if b.get("mtime") and b["mtime"] != self.mtime(f):
                raise Conflict("This section changed on disk since you opened it. Reload the Book tab first.")
            old = self._model(sec["id"])
        self.write_section(sec, b.get("tasks") or {}, old=old)
        if old:   # links to steps that are gone now point at the section
            now = {st["id"] for st in sec.get("steps") or []}
            self.rewrite_links({f"{sec['id']}#{st['id']}": sec["id"] for st in old["steps"] if st["id"] not in now})
        return {"id": sec["id"]}

    def op_new_section(self, b):
        tab = b["tab"]
        if not self.cat_file(self.res, tab).exists():
            raise BookError("no such tab")
        name = b.get("name") or "New section"
        sid = self._free_sid(tab, name)
        n = max([d.get("sortnum", 0) for s, f, d in self._all_entries() if s.split("/")[0] == tab] + [-1]) + 1
        sec = {"id": sid, "tab": tab, "name": name, "icon": b.get("icon") or "minecraft:book", "sortnum": n,
               "vis": "open", "after": {"mode": "all", "advs": []}, "done": "none",
               "intro": [{"type": "patchouli:text", "title": name, "text": ""}], "steps": [], "outro": []}
        self.write_section(sec, {})
        return {"id": sid}

    def op_delete_section(self, b):
        sec = self._model(b["id"])
        self.entry_file(self.res, sec["id"]).unlink()
        for sub in ("book_lock", "book_done"):
            f = self.adv_file(self.res, f"{NS}:{sub}/{sec['id']}")
            if f.exists():
                f.unlink()
        used = self._used_advs()
        for st in sec["steps"]:
            if st["task"] and st["task"] not in used:
                self.delete_adv(st["task"])
        self.rewrite_links({}, drop={sec["id"]})
        self._renumber(sec["tab"])

    def op_order(self, b):
        self._renumber(b["tab"], b["ids"])

    def op_move_section(self, b):
        sec = self._model(b["id"])
        tab = b["tab"]
        if tab == sec["tab"]:
            return {"id": sec["id"]}
        if not self.cat_file(self.res, tab).exists():
            raise BookError("no such tab")
        old_id = sec["id"]
        new_id = self._free_sid(tab, old_id.split("/")[1])
        tasks = self._tasks_of(sec)
        self.entry_file(self.res, old_id).unlink()
        for sub in ("book_lock", "book_done"):
            f = self.adv_file(self.res, f"{NS}:{sub}/{old_id}")
            if f.exists():
                f.unlink()
        sec["id"], sec["tab"], sec["sortnum"] = new_id, tab, 9999
        for st in sec["steps"]:
            for p in st["pages"]:
                for k in ("text", "title"):
                    if isinstance(p.get(k), str):
                        p[k] = p[k].replace(f"$(l:{old_id}#", f"$(l:{new_id}#")
        self.write_section(sec, tasks)
        self.rewrite_links({old_id: new_id})
        self._renumber(sec["tab"], b.get("ids"))
        self._renumber(old_id.split("/")[0])
        return {"id": new_id}

    def op_fold(self, b):
        """Section `from` becomes step(s) inside section `into`."""
        src, dst = self._model(b["from"]), self._model(b["into"])
        if src["id"] == dst["id"]:
            raise BookError("can't fold a section into itself")
        tasks = {**self._tasks_of(src), **self._tasks_of(dst)}
        taken = {s["id"] for s in dst["steps"]}
        mapping = {}
        moved = src["steps"]
        if not moved:
            pages = [p for p in src["intro"] if p.get("auto") != "overview"] + src["outro"]
            if not pages:
                raise BookError("nothing to fold in")
            if not pages[0].get("title") and ptype(pages[0]) in ("patchouli:text", "patchouli:quest"):
                pages[0]["title"] = src["name"]
            moved = [{"id": slug(src["id"].split("/")[1]), "pages": pages, "task": None}]
        first_new = None
        for st in moved:
            if "role" in b:
                st["role"] = b["role"] if b["role"] in ROLES else None
            old = st["id"]
            n = 1
            while st["id"] in taken:
                n += 1
                st["id"] = f"{old}_{n}"
            taken.add(st["id"])
            mapping[f"{src['id']}#{old}"] = f"{dst['id']}#{st['id']}"
            first_new = first_new or st["id"]
        mapping[src["id"]] = f"{dst['id']}#{first_new}"
        if not dst["steps"]:
            # a reading section taking its first steps keeps its own pages as the intro
            dst["steps"] = moved
        else:
            at = b.get("index")
            at = len(dst["steps"]) - 1 if at is None else max(0, min(int(at), len(dst["steps"])))
            dst["steps"][at:at] = moved
        rel = [e for p in src["outro"] if ptype(p) == "patchouli:relations" for e in p.get("entries", [])]
        if rel:
            tgt = next((p for p in dst["outro"] if ptype(p) == "patchouli:relations"), None)
            if tgt is None:
                tgt = {"type": "patchouli:relations", "title": "Leads to", "entries": []}
                dst["outro"].append(tgt)
            for e in rel:
                if e not in tgt["entries"] and e != f"{NS}:{dst['id']}":
                    tgt["entries"].append(e)
        if dst["done"] == "none" and any(s.get("task") for s in dst["steps"]):
            dst["done"] = "last"
        self.entry_file(self.res, src["id"]).unlink()
        for sub in ("book_lock", "book_done"):
            f = self.adv_file(self.res, f"{NS}:{sub}/{src['id']}")
            if f.exists():
                f.unlink()
        self.write_section(dst, tasks)
        self.rewrite_links(mapping)
        self._renumber(src["tab"])
        return {"id": dst["id"]}

    def op_split(self, b):
        """Pull one step out of its section into a section of its own, right after it."""
        sec = self._model(b["id"])
        st = next((s for s in sec["steps"] if s["id"] == b["step"]), None)
        if not st:
            raise BookError("no such step")
        if len(sec["steps"]) < 2:
            raise BookError("it is the section's only step")
        tasks = self._tasks_of(sec)
        sec["steps"].remove(st)
        st["role"] = None
        new_id = self._free_sid(sec["tab"], st["id"])
        new = {"id": new_id, "tab": sec["tab"], "name": self.step_name(st),
               "icon": self.step_item(st, tasks.get(st.get("task"))) or sec["icon"],
               "sortnum": sec["sortnum"], "vis": sec["vis"], "after": sec["after"],
               "done": "last" if st.get("task") else "none", "intro": [], "steps": [st], "outro": []}
        self.write_section(sec, tasks)
        self.write_section(new, tasks)
        self.rewrite_links({f"{sec['id']}#{st['id']}": new_id})
        order = [s for s, f, d in sorted(self._all_entries(), key=lambda x: (x[2].get("sortnum", 0), x[0]))
                 if s.split("/")[0] == sec["tab"] and s != new_id]
        order.insert(order.index(sec["id"]) + 1, new_id)
        self._renumber(sec["tab"], order)
        return {"id": new_id}

    def front(self, root=None, book=None):
        """The first page as the player reads it: book.json values, with lang keys looked up in the front page's lang
        file (then the mod's own lang file)."""
        root = Path(root or self.res)
        if book is None:
            try:
                book = read_json(root / D_BOOK / "book.json")
            except Exception:
                book = {}
        lang = {}
        for lf in (root / LANG, root / FRONT_LANG):
            try:
                lang.update(json.loads(lf.read_text(encoding="utf-8")))
            except Exception:
                pass
        out = {}
        for k in FRONT_KEYS:
            v = book.get(k) or ""
            out[k] = lang.get(v, v)
        out["keyed"] = all(book.get(k) in (FRONT_KEYS[k], None) for k in FRONT_KEYS) and book.get("name") == FRONT_KEYS["name"]
        return out

    def op_save_front(self, b):
        """The book's first page: title (also the book item's name), subtitle and the landing text. The texts go in
        the front page's lang file; book.json points at their keys (every other key in it is kept)."""
        fr = b.get("front") or {}
        name = (fr.get("name") or "").strip()
        if not name:
            raise BookError("the book needs a title")
        texts = {"name": name, "subtitle": fr.get("subtitle") or "", "landing_text": fr.get("landing_text") or ""}
        lf = self.res / FRONT_LANG
        lang = {}
        if lf.exists():
            try:
                lang = json.loads(lf.read_text(encoding="utf-8"))
            except Exception:
                lang = {}
        f = self.res / D_BOOK / "book.json"
        d = read_json(f) if f.exists() else {}
        for k, key in FRONT_KEYS.items():
            if texts[k].strip():
                lang[key] = texts[k]
                d[k] = key
            else:
                lang.pop(key, None)
                d.pop(k, None)
        lf.parent.mkdir(parents=True, exist_ok=True)
        write_json(lf, lang)
        write_json(f, d)
        return {}

    def op_save_tab(self, b):
        t = b["tab"]
        tab = t["id"]
        f = self.cat_file(self.res, tab)
        new = not f.exists()
        if new and not ID_RE.match(tab):
            raise BookError("bad tab id")
        old = read_json(f) if not new else {}
        d = {"name": t.get("name") or tab, "description": t.get("description") or "",
             "icon": t.get("icon") or "minecraft:book", "sortnum": int(t.get("sortnum") or 0)}
        if t.get("parent"):
            d["parent"] = f"{NS}:{t['parent']}"
        if t.get("gate"):
            d["gate"] = t["gate"]
        if t.get("secret"):
            d["secret"] = True
        d.update(t.get("extra") or {})
        write_json(f, d)
        if not new and (old.get("gate") or None) != (d.get("gate") or None):
            # sections that only had the tab's gate follow the new one
            for sid, ef, ed in self._all_entries():
                if sid.split("/")[0] != tab:
                    continue
                if (ed.get("advancement") or None) == (old.get("gate") or None):
                    if d.get("gate"):
                        ed["advancement"] = d["gate"]
                    else:
                        ed.pop("advancement", None)
                    write_json(ef, ed)
        return {"tab": tab}

    def op_new_tab(self, b):
        name = b.get("name") or "New tab"
        base, n = slug(name, "tab"), 1
        tab = base
        while self.cat_file(self.res, tab).exists():
            n += 1
            tab = f"{base}_{n}"
        nums = []
        for f in (self.res / A_BOOK / "categories").glob("*.json"):
            try:
                nums.append(read_json(f).get("sortnum", 0))
            except Exception:
                pass
        self.op_save_tab({"tab": {"id": tab, "name": name, "description": "", "icon": "minecraft:book",
                                  "sortnum": max(nums + [0]) + 1, "parent": b.get("parent") or ""}})
        sid = self.op_new_section({"tab": tab, "name": "Start here"})["id"]
        return {"tab": tab, "id": sid}

    def op_delete_tab(self, b):
        tab = b["id"]
        if any(sid.split("/")[0] == tab for sid, f, d in self._all_entries()):
            raise BookError("move or delete the tab's sections first")
        for f in (self.res / A_BOOK / "categories").glob("*.json"):
            try:
                if read_json(f).get("parent") == f"{NS}:{tab}":
                    raise BookError("move its sub-tabs out first")
            except BookError:
                raise
            except Exception:
                pass
        self.cat_file(self.res, tab).unlink()
        d = self.res / A_BOOK / "entries" / tab
        if d.is_dir() and not any(d.iterdir()):
            d.rmdir()

    def op_order_tabs(self, b):
        for n, tab in enumerate(b["ids"]):
            f = self.cat_file(self.res, tab)
            if f.exists():
                d = read_json(f)
                if d.get("sortnum") != n:
                    d["sortnum"] = n
                    write_json(f, d)

    # ---------------------------------------------------------------- undo, redo and the change log
    @property
    def redo_dir(self):
        return self.cache / "book-redo"

    def _copy_book(self, dst, note):
        for src in self._book_paths(self.res):
            if src.exists():
                shutil.copytree(src, dst / src.relative_to(self.res))
        dst.mkdir(parents=True, exist_ok=True)
        (dst / "note.txt").write_text(note, encoding="utf-8")

    def _put_back(self, src):
        """Make the book exactly what is saved in src (book folders only)."""
        for dst in self._book_paths(self.res):
            rel = dst.relative_to(self.res)
            if dst.exists():
                shutil.rmtree(dst)
            if (src / rel).exists():
                shutil.copytree(src / rel, dst)

    def clear_redo(self):
        shutil.rmtree(self.redo_dir, ignore_errors=True)

    def list_redo(self):
        d = self.redo_dir
        if not d.is_dir():
            return []
        out = []
        for x in sorted((x for x in d.iterdir() if x.is_dir()), reverse=True):
            try:
                note = (x / "note.txt").read_text(encoding="utf-8")
            except Exception:
                note = ""
            out.append({"id": x.name, "note": note})
        return out

    def _files(self, root):
        root = Path(root)
        out = {}
        for p in self._book_paths(root):
            if p.is_dir():
                for f in p.rglob("*"):
                    if f.is_file():
                        out[f.relative_to(root).as_posix()] = f
        return out

    def diff_files(self, a, b):
        """{relative path: "added" | "removed" | "changed"} between two copies of the book (a = before, b = after)."""
        fa, fb = self._files(a), self._files(b)
        out = {}
        for k in set(fa) | set(fb):
            if k not in fa:
                out[k] = "added"
            elif k not in fb:
                out[k] = "removed"
            elif fa[k].read_bytes() != fb[k].read_bytes():
                out[k] = "changed"
        return out

    def describe(self, a, b):
        """What changed from a to b, in words, one line per thing (sections, tabs, tasks...)."""
        a, b = Path(a), Path(b)
        lines = []

        def jl(root, rel):
            try:
                return read_json(Path(root) / rel)
            except Exception:
                return None

        def pages_text(d):
            return [json.dumps(p, sort_keys=True) for p in (d or {}).get("pages", [])]

        for rel, how in sorted(self.diff_files(a, b).items()):
            new, old = jl(b, rel), jl(a, rel)
            d = new or old or {}
            if rel.startswith(A_BOOK + "/entries/"):
                sid = rel[len(A_BOOK) + 9:-5]
                name = d.get("name") or sid
                if how != "changed":
                    lines.append(f"Section {name} ({sid}) {how}")
                    continue
                bits = []
                if (old or {}).get("name") != (new or {}).get("name"):
                    bits.append(f"renamed {(old or {}).get('name')} → {(new or {}).get('name')}")
                pa, pb = pages_text(old), pages_text(new)
                if len(pa) != len(pb):
                    bits.append(f"pages {len(pa)} → {len(pb)}")
                else:
                    n = sum(1 for x, y in zip(pa, pb) if x != y)
                    if n:
                        bits.append(f"{n} page{'s' if n > 1 else ''} edited")
                for k in ("icon", "advancement", "secret", "turnin", "sortnum", "priority", "entry_color"):
                    if (old or {}).get(k) != (new or {}).get(k):
                        bits.append({"sortnum": "moved in the list", "advancement": "lock changed",
                                     "turnin": "\"done\" rule changed"}.get(k, k + " changed"))
                lines.append(f"Section {name} ({sid}): " + (", ".join(dict.fromkeys(bits)) or "edited"))
            elif rel.startswith(A_BOOK + "/categories/"):
                tab = rel.rsplit("/", 1)[1][:-5]
                lines.append(f"Tab {d.get('name') or tab} {how if how != 'changed' else 'settings changed'}")
            elif rel.startswith(A_BOOK + "/templates/"):
                lines.append(f"Page template {rel.rsplit('/', 1)[1][:-5]} {how}")
            elif rel in (D_BOOK + "/book.json", FRONT_LANG):
                fa, fb = self.front(a), self.front(b)
                bits = [k for k in ("name", "subtitle", "landing_text") if fa.get(k) != fb.get(k)]
                names = {"name": "title", "subtitle": "subtitle", "landing_text": "text"}
                line = "Front page: " + (", ".join(names[k] for k in bits) + " changed" if bits else "book settings changed")
                if line not in lines and not (not bits and any(x.startswith("Front page:") for x in lines)):
                    lines.append(line)
            elif rel.startswith(D_ADV + "/skyblock/") or rel.startswith(D_ADV + "/side/"):
                lines.append(f"Task {rel[len(D_ADV) + 1:-5]} {how}")
            elif rel.startswith(D_ADV + "/book_lock/"):
                lines.append(f"Lock of {rel[len(D_ADV) + 11:-5]} {how}")
            elif rel.startswith(D_ADV + "/book_done/"):
                lines.append(f"\"Done\" rule of {rel[len(D_ADV) + 11:-5]} {how}")
            elif rel.startswith(D_FN + "/rewards/"):
                lines.append(f"Reward {rel[len(D_FN) + 9:]} {how}")
            else:
                lines.append(f"{rel} {how}")
        return lines

    def history(self):
        """The change log, newest first: each saved change with what it did. A change's "before" copy is its backup;
        its "after" is the next newer backup, or the book as it is now for the newest."""
        with self.lock:
            backs = self.list_backups()
            out = []
            after = self.res
            for bk in backs:
                before = self.backups / bk["id"]
                out.append({"id": bk["id"], "when": bk["when"], "note": bk["note"], "changes": self.describe(before, after)})
                after = before
            redo = []
            r = self.list_redo()
            if r:
                top = self.redo_dir / r[0]["id"]
                redo = [{"id": r[0]["id"], "note": r[0]["note"], "changes": self.describe(self.res, top)}]
            return {"undo": out, "redo": redo, "redo_count": len(r)}

    def op_undo(self, b):
        """Put back the copy saved before the newest change; that change moves to Redo."""
        backs = self.list_backups()
        if not backs:
            raise BookError("nothing to undo")
        if b.get("id") and b["id"] != backs[0]["id"]:
            raise BookError("the change log moved on; reopen it and try again")
        top = self.backups / backs[0]["id"]
        stamp = time.strftime("%Y%m%d-%H%M%S")
        n = len(self.list_redo())
        self._copy_book(self.redo_dir / f"{n:03d}-{stamp}", backs[0]["note"])
        self._put_back(top)
        shutil.rmtree(top, ignore_errors=True)
        return {"undone": backs[0]["note"]}

    def op_redo(self, b):
        r = self.list_redo()
        if not r:
            raise BookError("nothing to redo")
        top = self.redo_dir / r[0]["id"]
        self.snapshot(r[0]["note"])   # back on the undo list under its own name
        self._put_back(top)
        shutil.rmtree(top, ignore_errors=True)
        return {"redone": r[0]["note"]}

    def op_restore(self, b):
        self.restore(b["id"])
        self.clear_redo()

    def op_clear_backups(self, b):
        self.clear_backups()
        self.clear_redo()

    # ---------------------------------------------------------------- send to game
    def op_send(self, b):
        inst = Path(self.index.cfg["instance"])
        out = {}
        rp = inst / "resourcepacks" / "quicreate-studio-book"
        if not (inst / "resourcepacks").parent.exists():
            raise BookError(f"instance folder not found: {inst}")
        if rp.exists():
            shutil.rmtree(rp)
        (rp / "assets" / NS / "patchouli_books").mkdir(parents=True)
        shutil.copytree(self.res / f"assets/{NS}/patchouli_books/{BOOK}", rp / f"assets/{NS}/patchouli_books/{BOOK}")
        (rp / "pack.mcmeta").write_text(json.dumps({
            "pack": {"pack_format": 15, "description": "Quicreate Recipe Studio: the guide book as it is in the studio"},
            # hide the built jar's copy of the book so removed or renamed sections don't linger
            "filter": {"block": [{"namespace": NS, "path": f"patchouli_books/{BOOK}/.*"}]}}, indent=1),
            encoding="utf-8")
        locks = {LOCK_KEY + sid.replace("/", "."): text for sid, text in self.lock_texts().items()}
        if locks:   # lang files from every pack are merged, so this adds to the jar's
            (rp / "assets" / NS / "lang").mkdir(parents=True)
            (rp / "assets" / NS / "lang" / "en_us.json").write_text(
                json.dumps(locks, indent=2, ensure_ascii=False), encoding="utf-8")
        if (self.res / FRONT_DIR).exists():
            shutil.copytree(self.res / FRONT_DIR, rp / FRONT_DIR)
        out["pack"] = str(rp)
        out["files"] = sum(1 for _ in rp.rglob("*.json"))
        world = b.get("world")
        if world:
            saves = inst / "saves"
            w = (saves / world).resolve()
            if saves.resolve() not in w.parents or not (w / "level.dat").exists():
                raise BookError("unknown world")
            dp = w / "datapacks" / "quicreate-studio-book"
            if dp.exists():
                shutil.rmtree(dp)
            (dp / "data").mkdir(parents=True)
            (dp / "pack.mcmeta").write_text(json.dumps({"pack": {
                "pack_format": 15, "description": "Quicreate Recipe Studio: the guide book's tasks and locks"}}),
                encoding="utf-8")
            for src in (self.res / D_ADV / "skyblock", self.res / D_ADV / "side", self.res / D_ADV / "book_lock",
                        self.res / D_ADV / "book_done", self.res / D_FN / "rewards"):
                if src.exists():
                    shutil.copytree(src, dp / src.relative_to(self.res))
            out["datapack"] = str(dp)
        return out
