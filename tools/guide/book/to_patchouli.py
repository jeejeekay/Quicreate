"""Convert the Modonomicon guide book (quicreate:skyblock) into a Patchouli book.

Run from the repo root:
    python tools/guide/book/to_patchouli.py

Reads   src/main/resources/data/quicreate/modonomicon/            (book, categories, entries, multiblocks)
        src/main/resources/assets/quicreate/lang/en_us.json
Writes  src/main/resources/data/quicreate/patchouli_books/skyblock/book.json
        src/main/resources/assets/quicreate/patchouli_books/skyblock/en_us/{categories,entries}/...
        src/main/resources/data/quicreate/advancements/book_lock/...   (only for and/or locks)
        src/main/resources/assets/quicreate/lang/en_us.json            (book text keys converted in place)

What maps to what:
- Modonomicon markdown text -> Patchouli formatting codes ($(l) bold, $(o) italic, $(#rrggbb) colour,
  $(li) list items, $(br)/$(br2) line breaks, $(l:cat/entry) links). Item links point at the entry whose
  spotlight shows that item, or are just coloured when no entry has it.
- Entry/page "advancement" condition -> Patchouli "advancement" lock (page hidden until earned).
  and/or conditions become one hidden advancement in book_lock/ that is earned once the combination holds.
- spotlight/text/crafting/smelting/entity/image/multiblock pages map 1:1. Multiblocks are written inline.
- Tabs that Modonomicon opened from link entries (Bestiary, Explorer, ...) become sub-categories of Side Paths.
- Entry order (Patchouli shows a list, not a map) follows the old map's parent chains.
The lang conversion is idempotent: text that is already converted is left alone.
"""
import json
import os
import re
import shutil
import sys
from collections import defaultdict

ROOT = os.path.abspath(sys.argv[1]) if len(sys.argv) > 1 else os.getcwd()
RES = os.path.join(ROOT, "src", "main", "resources")
MOD = os.path.join(RES, "data", "quicreate", "modonomicon")
BOOK = os.path.join(MOD, "books", "skyblock")
LANG = os.path.join(RES, "assets", "quicreate", "lang", "en_us.json")
OUT_DATA = os.path.join(RES, "data", "quicreate", "patchouli_books", "skyblock")
OUT_ASSETS = os.path.join(RES, "assets", "quicreate", "patchouli_books", "skyblock", "en_us")
OUT_LOCKS = os.path.join(RES, "data", "quicreate", "advancements", "book_lock")
K = "book.quicreate.skyblock"

# Item ids that changed since the Modonomicon book was generated (Ore Fish Farm renamed its fish).
# Patchouli refuses to load the whole book if a spotlight shows an unknown item, so fix them here.
ITEM_RENAMES = {
    "orefishfarm:ferrofin": "orefishfarm:ironpaima",
    "orefishfarm:furry_trout": "orefishfarm:fur_bearing_trout",
    "orefishfarm:gilded_carp": "orefishfarm:dorado",
    "orefishfarm:obsidian_fish": "orefishfarm:obsidmarlin",
    "orefishfarm:stone_fish": "orefishfarm:stonefish",
    "orefishfarm:zincray": "orefishfarm:sturginc",
}
# Recipe pages whose recipe no longer exists (old CraftTweaker recipes); the page is left out.
MISSING_RECIPES = {"minecraft:craft_gravel"}

SIDE_TABS = {"bestiary", "builders", "cards", "explorer", "kitchen", "workshop"}

CATEGORY_DESC = {
    "field_guide": "How-to pages for every system in the pack. Always open, never required.",
    "sky": "Your first steps on the island: wood, cobblestone, andesite and your first Create parts.",
    "copper_iron": "Copper, iron and heat, up to the zinc mesh.",
    "zinc_brass": "Zinc, brass and electricity, up to the brass mesh.",
    "improvements": "Circuits, steel and nuclear power: everything you need before leaving the island.",
    "space": "Build a rocket and the gear to survive off-world.",
    "moon": "The first planet: desh, the Ruined Citadel and the way to the End.",
    "mars": "The desert planet: ostrum, the hoodoo maze and the Cursed Pyramid.",
    "venus_mercury": "The hot planets: calorite, the volcano factory and the Burning Arena.",
    "glacio": "The frozen planet, and your home once the game is beaten.",
    "creative": "The true ending: the creative items.",
    "side_paths": "Optional goals. Each one finished pays out a reward that helps the main route.",
    "bestiary": "Planet mobs and bosses.",
    "builders": "Stone and wood sets for every planet.",
    "cards": "Card packs, mob cards and spawn eggs.",
    "explorer": "Structures, biomes and dimensions on every planet.",
    "kitchen": "Animals, crops and food.",
    "workshop": "Automation goals for the factory builder.",
}
LANDING = ("Welcome to Quicreate Skyblock.$(br2)Each tab is one stage of the climb from a single island to "
           "the stars. Entries unlock as you finish the steps before them, and a locked entry is your next "
           "goal.$(br2)New to the pack? Start with the $(l:field_guide/welcome)Field Guide$(/l).")


def load(path):
    with open(path, encoding="utf-8") as f:
        return json.load(f)


def dump(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8", newline="\n") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


# ---------------------------------------------------------------------------------------------- read
categories = {}
for fn in sorted(os.listdir(os.path.join(BOOK, "categories"))):
    categories[fn[:-5]] = load(os.path.join(BOOK, "categories", fn))

entries = {}  # "cat/name" -> json
for cat in sorted(os.listdir(os.path.join(BOOK, "entries"))):
    for fn in sorted(os.listdir(os.path.join(BOOK, "entries", cat))):
        entries[f"{cat}/{fn[:-5]}"] = load(os.path.join(BOOK, "entries", cat, fn))

multiblocks = {}
for fn in sorted(os.listdir(os.path.join(MOD, "multiblocks"))):
    multiblocks["quicreate:" + fn[:-5]] = load(os.path.join(MOD, "multiblocks", fn))

lang = load(LANG)


def renamed(obj):
    """Apply ITEM_RENAMES to every string in a JSON value."""
    if isinstance(obj, dict):
        return {k: renamed(v) for k, v in obj.items()}
    if isinstance(obj, list):
        return [renamed(v) for v in obj]
    if isinstance(obj, str):
        return ITEM_RENAMES.get(obj, obj)
    return obj


entries = {eid: renamed(e) for eid, e in entries.items()}
for eid, e in entries.items():
    e["pages"] = [p for p in e.get("pages", [])
                  if p.get("recipe_id_1") not in MISSING_RECIPES] if "pages" in e else e.get("pages")
    if e["pages"] is None:
        del e["pages"]
for key, val in list(lang.items()):
    if key.startswith(K + ".") and "item://" in val:
        for old, new in ITEM_RENAMES.items():
            val = val.replace("item://" + old + ")", "item://" + new + ")")
        lang[key] = val

# link entries (Modonomicon "open this tab") are dropped; the tab becomes a sub-category
link_entries = {eid for eid, e in entries.items() if "category_to_open" in e and not e.get("pages")}
for eid in sorted(link_entries):
    del entries[eid]

# item -> entry whose first spotlight shows it (for item links)
item_entry = {}
for eid, e in entries.items():
    for p in e.get("pages", []):
        if p["type"] == "modonomicon:spotlight" and "item" in p["item"]:
            item_entry.setdefault(p["item"]["item"], eid)
            break


# ---------------------------------------------------------------------------------------------- text
def link_target(url):
    """entry://quicreate:skyblock/cat/name[#anchor] -> cat/name[#anchor] for $(l:...)."""
    path = url[len("entry://"):]
    path = path.split(":", 1)[-1]
    if path.startswith("skyblock/"):
        path = path[len("skyblock/"):]
    base, _, anchor = path.partition("#")
    if base not in entries:
        cat = base.split("/")[0]
        if base in link_entries or base.split("/")[-1] in categories:
            cat = base.split("/")[-1] if base.split("/")[-1] in categories else cat
        base = f"{cat}/intro" if f"{cat}/intro" in entries else None
        if base is None:
            return None
    return base + ("#" + anchor if anchor else "")


TOKEN = re.compile(r"\[#\]\(([0-9a-fA-F]{6})?\)|\*\*|\*|\[([^\]]*)\]\(([^)]*)\)")


class Style:
    def __init__(self):
        self.bold = False
        self.ital = False
        self.color = None

    def codes(self):
        s = ""
        if self.color:
            s += f"$(#{self.color})"
        if self.bold:
            s += "$(l)"
        if self.ital:
            s += "$(o)"
        return s


def convert_inline(text, st, here):
    out = []
    pos = 0
    for m in TOKEN.finditer(text):
        out.append(text[pos:m.start()])
        pos = m.end()
        tok = m.group(0)
        if tok.startswith("[#]"):
            colour = m.group(1)
            if colour:
                st.color = colour.lower()
                out.append(f"$(#{st.color})")
            else:
                st.color = None
                out.append("$()" + st.codes())
        elif tok == "**":
            if st.bold:
                st.bold = False
                out.append("$()" + st.codes())
            else:
                st.bold = True
                out.append("$(l)")
        elif tok == "*":
            if st.ital:
                st.ital = False
                out.append("$()" + st.codes())
            else:
                st.ital = True
                out.append("$(o)")
        else:
            label, url = m.group(2), m.group(3)
            inner = convert_inline(label, Style(), here)
            if url.startswith("entry://"):
                tgt = link_target(url)
                out.append(f"$(l:{tgt}){inner}$(/l)" if tgt else inner)
            elif url.startswith("item://"):
                item = url[len("item://"):].split("{")[0]
                tgt = item_entry.get(item)
                if tgt and tgt != here:
                    out.append(f"$(l:{tgt}){inner}$(/l)")
                else:
                    out.append(f"$(item){inner}$()" + st.codes())
            elif url.startswith("http"):
                out.append(f"$(l:{url}){inner}$(/l)")
            else:
                out.append(inner)
    out.append(text[pos:])
    return "".join(out)


LIST = re.compile(r"^(\s*)[-*] (.*)$")


def convert_text(text, here):
    if "$(" in text:  # already Patchouli
        return text
    st = Style()
    out = []
    blank = False
    first = True
    for line in text.split("\n"):
        if not line.strip():
            blank = True
            continue
        m = LIST.match(line)
        if m:
            sep = "$(br)" if blank and not first else ""
            out.append(sep + ("$(li2)" if len(m.group(1)) >= 2 else "$(li)") + convert_inline(m.group(2), st, here))
        else:
            sep = "" if first else ("$(br2)" if blank else "$(br)")
            out.append(sep + convert_inline(line, st, here))
        blank = False
        first = False
    s, prev = "".join(out), None
    while prev != s:  # drop styles that are switched on and straight off again
        prev = s
        s = re.sub(r"\$\((?:#[0-9a-f]{6}|l|o)\)\$\(\)", "$()", s).replace("$()$()", "$()")
    return re.sub(r"(\$\(\))+$", "", s)


def plain(text):
    """Titles and names: no formatting codes."""
    text = re.sub(r"\[#\]\([0-9a-fA-F]*\)", "", text)
    text = re.sub(r"\[([^\]]*)\]\([^)]*\)", r"\1", text)
    return text.replace("**", "").replace("*", "")


lang_text_keys, lang_plain_keys = set(), set()


def tkey(key, here):
    if key in lang:
        lang_text_keys.add((key, here))
    return key


def pkey(key):
    if key in lang:
        lang_plain_keys.add(key)
    return key


# ---------------------------------------------------------------------------------------------- locks
lock_files = {}


def dnf(cond):
    """Condition tree -> list of AND-clauses (each a sorted tuple of advancement ids)."""
    t = cond["type"]
    if t == "modonomicon:advancement":
        return [(cond["advancement_id"],)]
    if t == "modonomicon:or":
        res = []
        for c in cond["children"]:
            res += dnf(c)
        return res
    if t == "modonomicon:and":
        res = [()]
        for c in cond["children"]:
            res = [a + b for a in res for b in dnf(c)]
        return res
    raise ValueError("unsupported condition " + t)


def lock_for(cond, name):
    clauses = sorted({tuple(sorted(set(c))) for c in dnf(cond)})
    if len(clauses) == 1 and len(clauses[0]) == 1:
        return clauses[0][0]
    criteria = {}
    for i, clause in enumerate(clauses):
        criteria[f"c{i}"] = {
            # the location trigger fires once a second per player (vanilla); no every-tick code
            "trigger": "minecraft:location",
            "conditions": {"player": [{
                "condition": "minecraft:entity_properties",
                "entity": "this",
                "predicate": {"type_specific": {"type": "player",
                                                "advancements": {a: True for a in clause}}}}]},
        }
    lock_files[name] = {"criteria": criteria, "requirements": [list(criteria)]}
    return "quicreate:book_lock/" + name


# ---------------------------------------------------------------------------------------------- pages
def item_string(it):
    if "tag" in it:
        return "tag:" + it["tag"]
    s = it["item"]
    if it.get("nbt"):
        s += it["nbt"] if isinstance(it["nbt"], str) else json.dumps(it["nbt"])
    if it.get("count", 1) != 1:
        s += f"#{it['count']}"
    return s


def multiblock_json(mb):
    if mb["type"] != "modonomicon:dense":
        raise ValueError("unsupported multiblock " + mb["type"])
    mapping = {}
    for ch, m in mb["mapping"].items():
        # Patchouli shows and checks the same state; Modonomicon's display-only parts show what they showed
        mapping[ch] = m.get("display") or m.get("block")
    return {"pattern": mb["pattern"], "mapping": mapping}


def convert_page(p, here, lock_name):
    t = p["type"].split(":")[1]
    q = {}
    if t == "text":
        q["type"] = "patchouli:text"
    elif t == "spotlight":
        q = {"type": "patchouli:spotlight", "item": item_string(p["item"]), "link_recipe": True}
    elif t in ("crafting_recipe", "smelting_recipe"):
        q = {"type": "patchouli:crafting" if t == "crafting_recipe" else "patchouli:smelting",
             "recipe": p["recipe_id_1"]}
        if p.get("recipe_id_2"):
            q["recipe2"] = p["recipe_id_2"]
    elif t == "entity":
        q = {"type": "patchouli:entity", "entity": p["entity_id"], "name": pkey(p["name"])}
        if "scale" in p:
            q["scale"] = p["scale"]
    elif t == "image":
        q = {"type": "patchouli:image", "images": p["images"], "border": p.get("border", True)}
    elif t == "multiblock":
        q = {"type": "patchouli:multiblock", "name": pkey(p["multiblock_name"]),
             "multiblock": multiblock_json(multiblocks[p["multiblock_id"]]),
             "enable_visualize": p.get("show_visualize_button", True)}
    else:
        raise ValueError("unsupported page " + p["type"])
    if p.get("title"):
        q["title"] = pkey(p["title"])
    if p.get("text"):
        q["text"] = tkey(p["text"], here)
    if "condition" in p:
        q["advancement"] = lock_for(p["condition"], lock_name)
    return q


# ---------------------------------------------------------------------------------------------- order
def order(cat):
    ids = [eid for eid in entries if eid.split("/")[0] == cat]
    pos = {eid: (entries[eid]["x"], entries[eid]["y"]) for eid in ids}
    parents = {eid: [p["entry"].split(":", 1)[1] for p in entries[eid].get("parents", [])
                     if p["entry"].split(":", 1)[1] in pos] for eid in ids}
    children = defaultdict(list)
    for c, ps in parents.items():
        for p in ps:
            children[p].append(c)
    done, result = set(), []
    remaining = set(ids)

    def ready(e):
        return all(p in done for p in parents[e])

    # keep chains together: after an entry, take its first ready child (map order), else the next root
    stack = []
    while remaining:
        nxt = None
        while stack and nxt is None:
            kids = sorted((c for c in children[stack[-1]] if c in remaining and ready(c)),
                          key=lambda c: (pos[c][0], pos[c][1]))
            if kids:
                nxt = kids[0]
            else:
                stack.pop()
        if nxt is None:
            cands = sorted((e for e in remaining if ready(e)), key=lambda e: (e.split("/")[1] != "intro",
                                                                               pos[e][1], pos[e][0]))
            nxt = cands[0] if cands else sorted(remaining, key=lambda e: (pos[e][1], pos[e][0]))[0]
        result.append(nxt)
        done.add(nxt)
        remaining.discard(nxt)
        stack.append(nxt)
    return result


# ---------------------------------------------------------------------------------------------- write
for d in (OUT_ASSETS, OUT_LOCKS):
    if os.path.isdir(d):
        shutil.rmtree(d)

dump(os.path.join(OUT_DATA, "book.json"), {
    "name": f"{K}.name",
    "landing_text": f"{K}.landing",
    "model": "patchouli:book_blue",
    "book_texture": "patchouli:textures/gui/book_blue.png",
    "show_progress": True,
    "use_resource_pack": True,
    "i18n": True,
    "pause_game": False,
    "text_overflow_mode": "resize",
})
lang[f"{K}.landing"] = LANDING

for cid, c in categories.items():
    desc_key = f"{K}.cat.{cid}.desc"
    lang.setdefault(desc_key, CATEGORY_DESC.get(cid, ""))
    out = {"name": pkey(c["name"]), "description": desc_key, "icon": c["icon"],
           "sortnum": c.get("sort_number", 0)}
    if cid in SIDE_TABS:
        out["parent"] = "quicreate:side_paths"
    dump(os.path.join(OUT_ASSETS, "categories", cid + ".json"), out)

stats = defaultdict(int)
for cid in categories:
    for n, eid in enumerate(order(cid)):
        e = entries[eid]
        lock_base = eid
        out = {"name": pkey(e["name"]), "icon": e["icon"], "category": "quicreate:" + cid, "sortnum": n}
        if eid.endswith("/intro") or eid == "field_guide/welcome":
            out["priority"] = True
        if "condition" in e:
            out["advancement"] = lock_for(e["condition"], lock_base)
            stats["locked entries"] += 1
        out["pages"] = [convert_page(p, eid, f"{lock_base}_page{i}") for i, p in enumerate(e.get("pages", []))]
        if not out["pages"]:
            out["pages"] = [{"type": "patchouli:text", "text": pkey(e.get("description", e["name"]))}]
        stats["entries"] += 1
        stats["pages"] += len(out["pages"])
        dump(os.path.join(OUT_ASSETS, "entries", eid + ".json"), out)

for name, adv in lock_files.items():
    dump(os.path.join(OUT_LOCKS, name + ".json"), adv)

for key, here in sorted(lang_text_keys):
    lang[key] = convert_text(lang[key], here)
for key in sorted(lang_plain_keys):
    lang[key] = plain(lang[key])
dump(LANG, lang)

print(f"{stats['entries']} entries ({stats['locked entries']} locked), {stats['pages']} pages, "
      f"{len(categories)} categories, {len(lock_files)} combined locks, "
      f"{len(link_entries)} tab-link entries dropped, {len(lang_text_keys)} text keys converted")
