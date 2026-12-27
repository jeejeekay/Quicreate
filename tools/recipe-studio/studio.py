#!/usr/bin/env python3
"""
Quicreate Recipe Studio: local indexer + web server.

Reads the vanilla client jar, every mod jar in the Prism instance, the Quicreate
source resources (as the top overlay) and the instance's CraftTweaker scripts,
then serves a browser UI on http://localhost:8765.

Standard library only. Run:  py studio.py          (server + opens the browser)
                             py studio.py --check  (index once, print a report)
"""
import gzip
import hashlib
import io
import json
import os
import pickle
import re
import sys
import threading
import time
import traceback
import webbrowser
import zipfile
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from urllib.parse import parse_qs, unquote, urlparse

HERE = Path(__file__).resolve().parent
CACHE = HERE / ".studio-cache"
JAR_CACHE = CACHE / "jars"
EXTRACT_VERSION = 4  # bump when extract_source() output changes

DATA_RE = re.compile(
    r"^data/([^/]+)/(recipes?|tags|loot_tables|loot_modifiers|dimension"
    r"|worldgen/(?:biome|placed_feature|configured_feature|noise_settings))/(.+)\.json$")

PLANETS = ["moon", "mars", "venus", "mercury", "glacio"]
LANG_RE = re.compile(r"^assets/([^/]+)/lang/en_us\.json$")
MODEL_RE = re.compile(r"^assets/([^/]+)/models/(.+)\.json$")
TEX_RE = re.compile(r"^assets/([^/]+)/textures/(.+)\.png$")


# --------------------------------------------------------------------------- config

def default_config():
    appdata = os.environ.get("APPDATA", str(Path.home() / "AppData" / "Roaming"))
    prism = Path(appdata) / "PrismLauncher"
    return {
        "repo": str(HERE.parent.parent),
        "instance": str(prism / "instances" / "Quicreate SortaSkyblock - Full Release" / "minecraft"),
        "client_jar": str(prism / "libraries" / "com" / "mojang" / "minecraft" / "1.20.1"
                          / "minecraft-1.20.1-client.jar"),
        "port": 8765,
        "skip_jars": ["quicreate-"],
    }


def load_config():
    cfg = default_config()
    p = HERE / "studio.json"
    if p.exists():
        try:
            user = json.loads(p.read_text(encoding="utf-8-sig"))
            cfg.update({k: v for k, v in user.items() if v not in (None, "")})
        except Exception as e:  # keep defaults, report
            print(f"[studio] studio.json unreadable ({e}); using defaults")
    return cfg


# --------------------------------------------------------------------------- json

_COMMENT_RE = re.compile(r"//[^\n]*|/\*.*?\*/", re.S)
_TRAIL_RE = re.compile(r",(\s*[}\]])")


def loads_lenient(text):
    try:
        return json.loads(text)
    except Exception:
        cleaned = _TRAIL_RE.sub(r"\1", _COMMENT_RE.sub("", text))
        return json.loads(cleaned)


def decode(b):
    return b.decode("utf-8-sig", errors="replace")


# --------------------------------------------------------------------------- sources

def grid_key_issue(d):
    """Shaped grids (crafting_shaped, mechanical_crafting, ...): Minecraft refuses to load the recipe when the key
    has a letter the pattern never uses, or the pattern uses a letter the key lacks. Returns None when fine."""
    if not isinstance(d, dict):
        return None
    pat, key = d.get("pattern"), d.get("key")
    if not isinstance(pat, list) or not isinstance(key, dict):
        return None
    used = {c for row in pat if isinstance(row, str) for c in row if c != " "}
    unused = sorted(k for k in key if k not in used)
    missing = sorted(c for c in used if c not in key)
    if not unused and not missing:
        return None
    return {"unused": unused, "missing": missing}


class JarSource:
    kind = "jar"

    def __init__(self, path):
        self.path = Path(path)
        self.name = self.path.name
        self._zip = None
        self._lock = threading.Lock()

    def stamp(self):
        st = self.path.stat()
        return f"{st.st_size}:{int(st.st_mtime)}"

    def names(self):
        with self._lock:
            return self._z().namelist()

    def _z(self):
        if self._zip is None:
            self._zip = zipfile.ZipFile(self.path)
        return self._zip

    def read(self, name):
        with self._lock:
            try:
                return self._z().read(name)
            except KeyError:
                return None

    def read_text(self, name):
        b = self.read(name)
        return None if b is None else b.decode("utf-8", errors="replace")


class DirSource:
    kind = "dir"

    def __init__(self, root, name):
        self.root = Path(root)
        self.name = name

    def stamp(self):
        return None  # never cached; always re-read (it's what you edit)

    def names(self):
        out = []
        for base in ("data", "assets"):
            top = self.root / base
            if not top.exists():
                continue
            for dirpath, _dirs, files in os.walk(top):
                for f in files:
                    full = Path(dirpath) / f
                    out.append(full.relative_to(self.root).as_posix())
        return out

    def read(self, name):
        p = self.root / name
        try:
            return p.read_bytes()
        except OSError:
            return None

    def file_path(self, name):
        return str(self.root / name)


def mod_ids_from_toml(text):
    ids = []
    for block in re.split(r"\[\[\s*mods\s*\]\]", text)[1:]:
        m = re.search(r'^\s*modId\s*=\s*"([^"]+)"', block, re.M)
        if m:
            ids.append(m.group(1))
    return ids


def extract_source(src):
    """Everything the indexer needs from one jar/dir, as plain data (cacheable)."""
    out = {"mods": [], "data": {}, "lang": {}, "models": {}, "textures": [], "anim": [],
           "errors": []}
    names = src.names()
    nameset = set(names)
    for n in names:
        if n == "META-INF/mods.toml":
            b = src.read(n)
            if b:
                out["mods"] = mod_ids_from_toml(decode(b))
            continue
        if n.startswith("data/"):
            if DATA_RE.match(n) or n == "data/forge/loot_modifiers/global_loot_modifiers.json":
                b = src.read(n)
                if b is not None:
                    out["data"][n] = decode(b)
            continue
        if not n.startswith("assets/"):
            continue
        m = LANG_RE.match(n)
        if m:
            try:
                out["lang"].update(loads_lenient(decode(src.read(n))))
            except Exception as e:
                out["errors"].append(f"{n}: {e}")
            continue
        m = MODEL_RE.match(n)
        if m:
            sub = m.group(2)
            if sub.startswith("item/") or sub.startswith("block/"):
                b = src.read(n)
                if b is not None:
                    out["models"][f"{m.group(1)}:{sub}"] = decode(b)
            continue
        m = TEX_RE.match(n)
        if m:
            tid = f"{m.group(1)}:{m.group(2)}"
            out["textures"].append(tid)
            if n + ".mcmeta" in nameset:
                out["anim"].append(tid)
    return out


def cached_extract(src):
    stamp = src.stamp()
    if stamp is None:
        return extract_source(src)
    JAR_CACHE.mkdir(parents=True, exist_ok=True)
    key = hashlib.sha1(str(src.path).encode()).hexdigest()[:16]
    p = JAR_CACHE / f"{key}.pkl"
    if p.exists():
        try:
            with open(p, "rb") as f:
                blob = pickle.load(f)
            if blob.get("stamp") == stamp and blob.get("v") == EXTRACT_VERSION:
                return blob["x"]
        except Exception:
            pass
    x = extract_source(src)
    with open(p, "wb") as f:
        pickle.dump({"stamp": stamp, "v": EXTRACT_VERSION, "x": x}, f)
    return x


# --------------------------------------------------------------------------- ingredients

def ing_opts(x, out=None):
    """Ingredient JSON -> list of options: {"i": item} | {"t": tag} | {"f": fluid} | {"ft": fluidtag}."""
    if out is None:
        out = []
    if x is None:
        return out
    if isinstance(x, str):
        if x.startswith("#"):
            out.append({"t": x[1:]})
        elif x:
            out.append({"i": x})
        return out
    if isinstance(x, list):
        for e in x:
            ing_opts(e, out)
        return out
    if not isinstance(x, dict):
        return out
    if "item" in x and isinstance(x["item"], str):
        out.append({"i": x["item"]})
    elif "tag" in x and isinstance(x["tag"], str):
        out.append({"t": x["tag"]})
    elif "fluid" in x and isinstance(x["fluid"], str):
        out.append({"f": x["fluid"]})
    elif "fluidTag" in x or "fluid_tag" in x:
        out.append({"ft": x.get("fluidTag") or x.get("fluid_tag")})
    elif "ingredient" in x:
        ing_opts(x["ingredient"], out)
    elif "children" in x:
        ing_opts(x["children"], out)
    elif "base" in x and x.get("type") == "forge:difference":
        ing_opts(x["base"], out)
    elif "value" in x:
        ing_opts(x["value"], out)
    elif "items" in x:
        ing_opts(x["items"], out)
    return out


def slot(x, role=None, count=None):
    """Ingredient JSON -> slot dict, or None for empty."""
    opts = ing_opts(x)
    if not opts:
        return None
    s = {"o": opts}
    n = count
    amt = None
    if isinstance(x, dict):
        if n is None and isinstance(x.get("count"), int):
            n = x["count"]
        for k in ("amount", "millibuckets"):
            if isinstance(x.get(k), (int, float)):
                amt = x[k]
    if n and n != 1:
        s["n"] = n
    if amt is not None:
        s["a"] = amt
    if role:
        s["r"] = role
    return s


def stack(x):
    """Result JSON -> stack dict {"i"|"f", "n", "a", "p"}."""
    if x is None:
        return None
    if isinstance(x, str):
        return {"i": x}
    if not isinstance(x, dict):
        return None
    s = {}
    if isinstance(x.get("item"), str):
        s["i"] = x["item"]
    elif isinstance(x.get("id"), str):
        s["i"] = x["id"]
    elif isinstance(x.get("fluid"), str):
        s["f"] = x["fluid"]
    elif isinstance(x.get("item"), dict):  # {"item": {"item": ..}} variants
        return stack(x["item"])
    else:
        return None
    if isinstance(x.get("count"), int) and x["count"] != 1:
        s["n"] = x["count"]
    for k in ("amount", "millibuckets"):
        if isinstance(x.get(k), (int, float)):
            s["a"] = x[k]
    if isinstance(x.get("chance"), (int, float)) and x["chance"] < 1:
        s["p"] = x["chance"]
    return s


def stacks(x):
    if x is None:
        return []
    if isinstance(x, list):
        return [s for s in (stack(e) for e in x) if s]
    s = stack(x)
    return [s] if s else []


# --------------------------------------------------------------------------- adapters
# Every adapter returns a normalized recipe:
#   {"in": [slot|None], "out": [stack], "lay": "grid"|"process"|"seq"|"rocket",
#    "w", "h" (grid), "meta": {...}, "steps": [...] (seq)}

ADAPTED = set()


def adapter(*types):
    def deco(fn):
        for t in types:
            ADAPTERS[t] = fn
            ADAPTED.add(t)
        return fn
    return deco


ADAPTERS = {}


def shaped(d):
    pattern = d.get("pattern") or []
    key = d.get("key") or {}
    h = len(pattern)
    w = max((len(r) for r in pattern), default=0)
    cells = []
    for row in pattern:
        for c in row.ljust(w):
            cells.append(None if c == " " else slot(key.get(c)))
    return {"lay": "grid", "w": w, "h": h, "in": cells, "out": stacks(d.get("result")),
            "meta": {"mirrored": d.get("acceptMirrored")} if "acceptMirrored" in d else {}}


@adapter("minecraft:crafting_shaped", "create:mechanical_crafting",
         "patchouli:shaped_book_recipe", "smartcrafter:shaped")
def _shaped(d):
    return shaped(d)


@adapter("minecraft:crafting_shapeless", "create:toolbox_dyeing", "smartcrafter:shapeless")
def _shapeless(d):
    ins = [slot(i) for i in d.get("ingredients") or []]
    n = len(ins)
    w = 3 if n > 4 else (2 if n > 1 else 1)
    return {"lay": "grid", "w": w, "h": (n + w - 1) // w, "in": ins, "shapeless": True,
            "out": stacks(d.get("result"))}


@adapter("minecraft:smelting", "minecraft:blasting", "minecraft:smoking",
         "minecraft:campfire_cooking")
def _cooking(d):
    meta = {}
    if "cookingtime" in d:
        meta["time"] = d["cookingtime"]
    if "experience" in d:
        meta["xp"] = d["experience"]
    return {"lay": "process", "in": [slot(d.get("ingredient"))], "out": stacks(d.get("result")),
            "meta": meta}


@adapter("minecraft:stonecutting")
def _stonecutting(d):
    out = stacks(d.get("result"))
    if out and isinstance(d.get("count"), int) and d["count"] != 1:
        out[0]["n"] = d["count"]
    return {"lay": "process", "in": [slot(d.get("ingredient"))], "out": out}


@adapter("minecraft:smithing_transform", "minecraft:smithing_trim")
def _smithing(d):
    return {"lay": "process",
            "in": [slot(d.get("template"), "template"), slot(d.get("base"), "base"),
                   slot(d.get("addition"), "addition")],
            "out": stacks(d.get("result"))}


CREATE_PROCESSING = [
    "create:mixing", "create:compacting", "create:pressing", "create:milling",
    "create:crushing", "create:deploying", "create:filling", "create:emptying",
    "create:item_application", "create:cutting", "create:splashing", "create:haunting",
    "create:sandpaper_polishing", "create:item_copying", "createsifter:sifting",
    "create_new_age:energising",
]


@adapter(*CREATE_PROCESSING)
def _processing(d):
    meta = {}
    for k, label in (("heatRequirement", "heat"), ("processingTime", "time"),
                     ("energy_needed", "energy"), ("waterlogged", "waterlogged"),
                     ("keepHeldItem", "keep held")):
        if k in d:
            meta[label] = d[k]
    ins = [slot(x) for x in d.get("ingredients") or []]
    if d.get("type") == "createsifter:sifting":
        # Create Sifter doesn't use position: the mesh is the first ingredient whose item is a mesh, the block is
        # the first that isn't (SiftingRecipe.getMeshIngredient / getSiftableIngredient). Its own gravel recipes
        # list the mesh first. Show them as [block, mesh] either way.
        def is_mesh(s):
            return bool(s) and any((o.get("i") or "").endswith("_mesh") or "mesh" in (o.get("t") or "") for o in s["o"])
        mesh = next((s for s in ins if is_mesh(s)), None)
        block = next((s for s in ins if s and not is_mesh(s)), None)
        rest = [s for s in ins if s is not mesh and s is not block]
        ins = [block, mesh] + rest
        if block:
            block["r"] = "block"
        if mesh:
            mesh["r"] = "mesh"
    elif d.get("type") in ("create:deploying", "create:item_application"):
        # Create: the 1st item ingredient is the item being worked on, the 2nd is the deployer's held item
        # (ItemApplicationRecipe.getProcessedItem / getRequiredHeldItem). Order matters here.
        for s, role in zip(ins, ("target", "held")):
            if s:
                s["r"] = role
    elif d.get("type") == "create:filling":
        # Create splits fluids from items by their JSON (FluidIngredient.isFluidIngredient), order doesn't matter.
        # Show them as [item, fluid].
        fl = [s for s in ins if s and any("f" in o or "ft" in o for o in s["o"])]
        it = [s for s in ins if s and s not in fl]
        ins = it + fl
        for s in it[:1]:
            s["r"] = "item"
        for s in fl[:1]:
            s["r"] = "fluid"
    return {"lay": "process", "in": ins, "out": stacks(d.get("results") or d.get("result")),
            "meta": meta}


@adapter("create_mechanical_extruder:extruding")
def _extruding(d):
    ins = [slot(d.get("catalyst"), "catalyst")] if d.get("catalyst") else []
    ins += [slot(x) for x in d.get("ingredients") or []]
    meta = {}
    if "requiredBonks" in d:
        meta["bonks"] = d["requiredBonks"]
    return {"lay": "process", "in": ins, "out": stacks(d.get("result")), "meta": meta}


@adapter("create:sequenced_assembly")
def _sequenced(d):
    trans = stack(d.get("transitionalItem"))
    trans_id = trans.get("i") if trans else None
    steps = []
    extra = []
    for st in d.get("sequence") or []:
        t = st.get("type", "?")
        adds = []
        for x in st.get("ingredients") or []:
            s = slot(x)
            if s and not any(o.get("i") == trans_id for o in s["o"]):
                adds.append(s)
        steps.append({"type": t, "in": adds})
        extra += adds
    loops = d.get("loops", 1)
    base = slot(d.get("ingredient"), "base")
    return {"lay": "seq", "in": [base] + extra, "steps": steps,
            "out": stacks(d.get("results")), "meta": {"loops": loops},
            "trans": trans_id}


@adapter("ad_astra:alloying", "ad_astra:compressing", "ad_astra:cryo_freezing",
         "ad_astra:oxygen_loading", "ad_astra:refining")
def _ad_astra(d):
    meta = {}
    for k, label in (("cookingtime", "time"), ("energy", "energy")):
        if k in d:
            meta[label] = d[k]
    ins = []
    if "ingredients" in d:
        ins = [slot(x) for x in d["ingredients"]]
    elif "ingredient" in d:
        ins = [slot(d["ingredient"])]
    elif "input" in d:  # fluid input: {"ingredient": {tag}, "millibuckets": n}; tag is a fluid tag
        inp = d["input"]
        s = slot(inp)
        if s:
            s["o"] = [{"ft": o["t"]} if "t" in o else ({"f": o["i"]} if "i" in o else o)
                      for o in s["o"]]
        ins = [s]
    return {"lay": "process", "in": ins, "out": stacks(d.get("result")), "meta": meta}


@adapter("ad_astra:nasa_workbench")
def _nasa(d):
    return {"lay": "rocket", "in": [slot(x) for x in d.get("ingredients") or []],
            "out": stacks(d.get("result"))}


@adapter("ad_astra:space_station_recipe")
def _station(d):
    ins = [slot(x) for x in d.get("ingredients") or []]
    return {"lay": "process", "in": ins, "out": [],
            "meta": {"station": d.get("dimension"), "structure": d.get("structure")}}


@adapter("cataclysm:weapon_fusion")
def _fusion(d):
    return {"lay": "process", "in": [slot(d.get("base"), "base"), slot(d.get("addition"), "addition")],
            "out": stacks(d.get("result"))}


@adapter("cataclysm:amethyst_bless")
def _bless(d):
    meta = {"time": d["time"]} if "time" in d else {}
    return {"lay": "process", "in": [slot(d.get("ingredients"))], "out": stacks(d.get("result")),
            "meta": meta}


@adapter("create_mob_spawners:spawning")
def _spawning(d):
    meta = {k: d[k] for k in ("spawn_ticks_at_max_speed", "additional_spawn_attempts") if k in d}
    return {"lay": "process", "in": [slot(d.get("input"))], "out": [], "meta": meta}


def _cards(d):
    # The Cards mod (MCreator) hard-codes its machines in Java; these recipe types never match (matches() always
    # returns false) and only feed JEI. Editing them changes JEI, not the game.
    return {"lay": "process", "in": [slot(x) for x in d.get("ingredients") or []],
            "out": stacks(d.get("output")), "meta": {"random": True, "jei only": True}}


# smithing-style keys first, in smithing-table order (template, base, addition)
IN_KEYS = ("template", "base", "addition", "ingredient", "ingredients", "input", "inputs",
           "catalyst", "mesh")
OUT_KEYS = ("result", "results", "output", "outputs")


def generic(d):
    ins, outs = [], []
    for k in IN_KEYS:
        if k in d:
            v = d[k]
            if isinstance(v, list):
                ins += [slot(x) for x in v]
            else:
                ins.append(slot(v, k if k not in ("ingredient", "input") else None))
    for k in OUT_KEYS:
        if k in d:
            outs += stacks(d[k])
    meta = {k: v for k, v in d.items()
            if k not in IN_KEYS + OUT_KEYS + ("type",) and isinstance(v, (int, float, str, bool))}
    return {"lay": "process", "in": ins, "out": outs, "meta": meta}


def normalize(d):
    t = d.get("type", "?")
    fn = ADAPTERS.get(t)
    if fn is None and t.startswith("cards:"):
        fn = _cards
    if fn is None and "pattern" in d and "key" in d:
        fn = shaped
    is_generic = fn is None
    r = (fn or generic)(d)
    keep_gaps = r.get("lay") in ("grid", "rocket") or t == "createsifter:sifting"
    r["in"] = list(r["in"]) if keep_gaps else [s for s in r["in"] if s]
    r.setdefault("meta", {})
    r["type"] = t
    if is_generic:
        if not r["in"] and not r["out"]:
            r["special"] = True  # code-defined (firework stars, map cloning…): nothing to read or edit
        else:
            r["generic"] = True
    return r


# --------------------------------------------------------------------------- conditions

class Conditions:
    def __init__(self, mods):
        self.mods = mods
        self.unknown = {}

    def ok(self, conds):
        if not conds:
            return True
        if isinstance(conds, dict):
            conds = [conds]
        return all(self.one(c) for c in conds)

    def one(self, c):
        if not isinstance(c, dict):
            return True
        t = c.get("type", "")
        if t == "forge:mod_loaded":
            return c.get("modid") in self.mods
        if t == "forge:not":
            return not self.one(c.get("value"))
        if t == "forge:and":
            return all(self.one(v) for v in c.get("values", []))
        if t == "forge:or":
            return any(self.one(v) for v in c.get("values", []))
        if t == "forge:true":
            return True
        if t == "forge:false":
            return False
        if t == "forge:item_exists":
            return str(c.get("item", "")).split(":")[0] in self.mods
        if t == "forge:tag_empty":
            return True
        self.unknown[t] = self.unknown.get(t, 0) + 1
        return True


def conds_of(d):
    return d.get("conditions") or d.get("forge:conditions")


# --------------------------------------------------------------------------- crafttweaker

class CTParser:
    """Parses the CraftTweaker patterns the pack uses. Anything else is reported."""

    MANAGERS = {
        "craftingTable": ["minecraft:crafting_shaped", "minecraft:crafting_shapeless"],
        "furnace": ["minecraft:smelting"],
        "blastFurnace": ["minecraft:blasting"],
        "smoker": ["minecraft:smoking"],
        "campfire": ["minecraft:campfire_cooking"],
        "stoneCutter": ["minecraft:stonecutting"],
        "smithing": ["minecraft:smithing_transform"],
    }

    def __init__(self, scripts_dir):
        self.dir = Path(scripts_dir)
        self.ops = []        # in load order
        self.unparsed = []   # {"file","line","text"}
        self.files = []

    def run(self):
        if not self.dir.exists():
            return self
        files = sorted(p for p in self.dir.rglob("*.zs"))
        for p in files:
            rel = p.relative_to(self.dir).as_posix()
            self.files.append(rel)
            text = p.read_text(encoding="utf-8-sig", errors="replace")
            for stmt, line in self.statements(text):
                try:
                    op = self.parse_stmt(stmt)
                except Exception as e:
                    op = None
                if op is None:
                    if stmt.strip() and not stmt.strip().startswith("import "):
                        self.unparsed.append({"file": rel, "line": line, "text": stmt.strip()[:400]})
                    continue
                op["file"] = rel
                op["line"] = line
                self.ops.append(op)
        return self

    @staticmethod
    def statements(text):
        text = re.sub(r"/\*.*?\*/", lambda m: "\n" * m.group(0).count("\n"), text, flags=re.S)
        text = re.sub(r"(?m)//[^\n]*|#[^\n]*$", "", text)
        buf, start, line, depth, instr = [], 1, 1, 0, False
        for ch in text:
            if ch == '"':
                instr = not instr
            if not instr:
                if ch in "([{":
                    depth += 1
                elif ch in ")]}":
                    depth -= 1
            if ch == ";" and not instr and depth <= 0:
                s = "".join(buf)
                if s.strip():
                    yield s, start
                buf = []
                start = line
                continue
            if ch == "\n":
                line += 1
                if not "".join(buf).strip():
                    start = line
            buf.append(ch)
        s = "".join(buf)
        if s.strip():
            yield s, start

    # --- tiny expression parser
    def tokens(self, s):
        i, n = 0, len(s)
        toks = []
        while i < n:
            c = s[i]
            if c.isspace():
                i += 1
            elif c == "<":
                j = s.index(">", i)
                toks.append(("bh", s[i + 1:j]))
                i = j + 1
            elif c == '"':
                j = s.index('"', i + 1)
                toks.append(("str", s[i + 1:j]))
                i = j + 1
            elif c.isdigit() or (c == "." and i + 1 < n and s[i + 1].isdigit()):
                j = i
                while j < n and (s[j].isdigit() or s[j] in ".eE"):
                    j += 1
                toks.append(("num", float(s[i:j])))
                i = j
            elif c.isalpha() or c == "_":
                j = i
                while j < n and (s[j].isalnum() or s[j] in "_."):
                    j += 1
                toks.append(("id", s[i:j]))
                i = j
            else:
                toks.append(("op", c))
                i += 1
        return toks

    def parse_value(self, toks, i):
        t, v = toks[i]
        if t == "op" and v == "[":
            items = []
            i += 1
            while toks[i] != ("op", "]"):
                val, i = self.parse_value(toks, i)
                items.append(val)
                if toks[i] == ("op", ","):
                    i += 1
            return ("list", items), i + 1
        if t == "bh":
            val = self.bracket(v)
            i += 1
        elif t == "str":
            val = ("str", v)
            i += 1
        elif t == "num":
            val = ("num", v)
            i += 1
        elif t == "id":
            # IIngredientEmpty.getInstance() and similar: treat as empty
            i += 1
            if i < len(toks) and toks[i] == ("op", "("):
                depth = 0
                while True:
                    if toks[i] == ("op", "("):
                        depth += 1
                    elif toks[i] == ("op", ")"):
                        depth -= 1
                        if depth == 0:
                            i += 1
                            break
                    i += 1
            val = ("empty",) if "Empty" in v else ("id", v)
        else:
            raise ValueError(f"unexpected {v}")
        # postfix: * n, | alt, .method(...)
        while i < len(toks):
            if toks[i] == ("op", "*") and toks[i + 1][0] == "num":
                val = ("mul", val, int(toks[i + 1][1]))
                i += 2
            elif toks[i] == ("op", "|"):
                other, i = self.parse_value(toks, i + 1)
                val = ("or", val, other)
            elif toks[i][0] == "id" and toks[i][1].startswith("."):
                i += 1
                if toks[i] == ("op", "("):
                    depth = 0
                    while True:
                        if toks[i] == ("op", "("):
                            depth += 1
                        elif toks[i] == ("op", ")"):
                            depth -= 1
                            if depth == 0:
                                i += 1
                                break
                        i += 1
            else:
                break
        return val, i

    @staticmethod
    def bracket(v):
        parts = v.split(":")
        kind = parts[0]
        if kind == "item":
            rid = ":".join(parts[1:])
            return ("empty",) if rid == "minecraft:air" else ("item", rid)
        if kind == "tag":
            # <tag:items:forge:ingots/iron>
            return ("tag", parts[1], ":".join(parts[2:]))
        if kind == "fluid":
            return ("fluid", ":".join(parts[1:]))
        if kind == "recipetype":
            return ("rtype", ":".join(parts[1:]))
        return ("other", v)

    def to_slot(self, val):
        n = None
        if val[0] == "mul":
            val, n = val[1], val[2]
        opts = []

        def walk(x):
            if x[0] == "or":
                walk(x[1])
                walk(x[2])
            elif x[0] == "item":
                opts.append({"i": x[1]})
            elif x[0] == "tag":
                opts.append({"ft": x[2]} if x[1] == "fluid" else {"t": x[2]})
            elif x[0] == "fluid":
                opts.append({"f": x[1]})
            elif x[0] == "mul":
                walk(x[1])
        walk(val)
        if not opts:
            return None
        s = {"o": opts}
        if n and n != 1:
            if "f" in opts[0] or "ft" in opts[0]:
                s["a"] = n
            else:
                s["n"] = n
        return s

    def to_stack(self, val):
        s = self.to_slot(val)
        if not s:
            return None
        o = s["o"][0]
        out = {"i": o["i"]} if "i" in o else ({"f": o["f"]} if "f" in o else None)
        if out is None:
            return None
        if "n" in s:
            out["n"] = s["n"]
        if "a" in s:
            out["a"] = s["a"]
        return out

    def parse_stmt(self, stmt):
        s = " ".join(stmt.split())
        m = re.match(r"^(<recipetype:[^>]+>|[A-Za-z_]+)\.([A-Za-z]+)\((.*)\)$", s)
        if not m:
            return None
        mgr, method, args = m.groups()
        types = self.MANAGERS.get(mgr)
        if mgr.startswith("<recipetype:"):
            types = [mgr[len("<recipetype:"):-1]]
        if mgr == "recipes":
            types = None  # all types
        elif types is None:
            return None
        toks = self.tokens(args)
        vals, i = [], 0
        while i < len(toks):
            v, i = self.parse_value(toks, i)
            vals.append(v)
            if i < len(toks) and toks[i] == ("op", ","):
                i += 1
        if method == "remove":
            target = self.to_stack(vals[0]) if vals else None
            if not target:
                return None
            return {"op": "remove_output", "types": types, "item": target.get("i") or target.get("f")}
        if method == "removeByName":
            return {"op": "remove_id", "types": types, "ids": [v[1] for v in vals if v[0] == "str"]}
        if method in ("removeByModid", "removeByModId"):
            return {"op": "remove_mod", "types": types, "mod": vals[0][1]}
        if method in ("addShaped", "addShapedMirrored") and types:
            if method == "addShapedMirrored" and vals[1][0] == "id":  # MirrorAxis.X argument
                vals = [vals[0]] + vals[2:]
            name, out, grid = vals[0][1], self.to_stack(vals[1]), vals[2]
            rows = [r[1] for r in grid[1]]
            h = len(rows)
            w = max((len(r) for r in rows), default=0)
            cells = []
            for r in rows:
                for k in range(w):
                    cells.append(self.to_slot(r[k]) if k < len(r) else None)
            rec = {"lay": "grid", "w": w, "h": h, "in": cells, "out": [out] if out else [],
                   "type": "minecraft:crafting_shaped", "meta": {}}
            return {"op": "add", "id": f"crafttweaker:{name}", "recipe": rec}
        if method == "addShapeless" and types:
            name, out, lst = vals[0][1], self.to_stack(vals[1]), vals[2]
            ins = [self.to_slot(v) for v in lst[1]]
            n = len(ins)
            w = 3 if n > 4 else (2 if n > 1 else 1)
            rec = {"lay": "grid", "w": w, "h": (n + w - 1) // w, "in": ins, "shapeless": True,
                   "out": [out] if out else [], "type": "minecraft:crafting_shapeless", "meta": {}}
            return {"op": "add", "id": f"crafttweaker:{name}", "recipe": rec}
        if method == "addRecipe" and types and types[0] in (
                "minecraft:smelting", "minecraft:blasting", "minecraft:smoking",
                "minecraft:campfire_cooking"):
            name, out, inp = vals[0][1], self.to_stack(vals[1]), self.to_slot(vals[2])
            meta = {}
            if len(vals) > 3 and vals[3][0] == "num":
                meta["xp"] = vals[3][1]
            if len(vals) > 4 and vals[4][0] == "num":
                meta["time"] = int(vals[4][1])
            rec = {"lay": "process", "in": [inp] if inp else [], "out": [out] if out else [],
                   "type": types[0], "meta": meta}
            return {"op": "add", "id": f"crafttweaker:{name}", "recipe": rec}
        if method == "addRecipe" and types and types[0] == "minecraft:stonecutting":
            name, out, inp = vals[0][1], self.to_stack(vals[1]), self.to_slot(vals[2])
            rec = {"lay": "process", "in": [inp] if inp else [], "out": [out] if out else [],
                   "type": types[0], "meta": {}}
            return {"op": "add", "id": f"crafttweaker:{name}", "recipe": rec}
        return None


# --------------------------------------------------------------------------- loot

def num_avg(v, default=1.0):
    """Average of a loot number provider: 3, {"min","max"}, uniform, binomial {"n","p"}, constant {"value"}."""
    if isinstance(v, (int, float)):
        return float(v)
    if isinstance(v, dict):
        try:
            if "min" in v and "max" in v:
                return (num_avg(v["min"]) + num_avg(v["max"])) / 2
            if "n" in v:
                return num_avg(v["n"]) * num_avg(v.get("p", 1))
            if "value" in v:
                return num_avg(v["value"])
        except (TypeError, ValueError):
            pass
    return default


def num_range(v):
    if isinstance(v, (int, float)):
        return [v, v]
    if isinstance(v, dict):
        if "min" in v and "max" in v:
            lo, hi = v["min"], v["max"]
            if isinstance(lo, (int, float)) and isinstance(hi, (int, float)):
                return [lo, hi]
        if "n" in v and isinstance(v["n"], (int, float)):
            return [0, v["n"]]
        if "value" in v and isinstance(v["value"], (int, float)):
            return [v["value"], v["value"]]
    return None


def chance_of(conditions):
    """Product of random_chance / random_chance_with_looting (without looting) in a condition list; 1 otherwise.
    Other conditions (killed_by_player, match_tool…) are taken as met; `other` says whether there were any."""
    c, other = 1.0, False
    for x in conditions or []:
        if not isinstance(x, dict):
            continue
        t = str(x.get("condition", "")).replace("minecraft:", "")
        if t in ("random_chance", "random_chance_with_looting"):
            try:
                c *= float(x.get("chance", 1))
            except (TypeError, ValueError):
                pass
        else:
            other = True
    return c, other


def loot_entries(entries, out, conditional=False, chance=1.0):
    for e in entries or []:
        if not isinstance(e, dict):
            continue
        t = e.get("type", "minecraft:item").replace("minecraft:", "")
        ch, other = chance_of(e.get("conditions"))
        cond = conditional or bool(e.get("conditions"))
        if t in ("alternatives", "group", "sequence"):
            loot_entries(e.get("children"), out, cond, chance * ch)
            continue
        count, avg = None, 1.0
        for f in e.get("functions") or []:
            if str(f.get("function", "")).endswith("set_count"):
                count = num_range(f.get("count"))
                a = num_avg(f.get("count"))
                avg = avg + a if f.get("add") else a
        out.append({"k": t, "id": e.get("name"), "w": e.get("weight", 1), "q": e.get("quality", 0),
                    "c": count, "ca": avg, "ch": chance * ch, "cond": cond})


def rolls_avg(r):
    return num_avg(r, 1.0)


def summarize_loot(d):
    """Per pool: rolls, chance the pool applies; per entry: share of a roll (p) and expected amount per open (ec).
    Conditions other than random chance are taken as met (killed by player, tool…), marked with cond."""
    pools = []
    for p in d.get("pools") or []:
        ents = []
        loot_entries(p.get("entries"), ents)
        total = sum(max(0, e["w"]) for e in ents) if ents else 0
        rolls = rolls_avg(p.get("rolls", 1))
        pc, other = chance_of(p.get("conditions"))
        for e in ents:
            e["p"] = (max(0, e["w"]) / total) if total else 0
            e["ec"] = 0 if e["k"] == "empty" else pc * rolls * e["p"] * e["ch"] * e["ca"]
        pools.append({"rolls": rolls, "rollsRaw": p.get("rolls", 1), "bonus": p.get("bonus_rolls", 0), "e": ents,
                      "pc": pc, "cond": bool(p.get("conditions")), "otherCond": other})
    return {"type": d.get("type"), "pools": pools}


# --------------------------------------------------------------------------- models / icons

class Models:
    def __init__(self, models, textures):
        self.models = models     # "ns:item/x" -> text (top overlay)
        self.textures = textures  # "ns:path" -> source index
        self.cache = {}

    def load(self, ref):
        if ref.startswith("#"):
            return None
        ns, _, p = ref.partition(":") if ":" in ref else ("minecraft", "", ref)
        key = f"{ns}:{p}"
        if key in self.cache:
            return self.cache[key]
        txt = self.models.get(key)
        d = None
        if txt is not None:
            try:
                d = loads_lenient(txt)
            except Exception:
                d = None
        self.cache[key] = d
        return d

    @staticmethod
    def norm(ref):
        return ref if ":" in ref else f"minecraft:{ref}"

    def chain(self, ref):
        """Merged textures + list of parent refs."""
        tex, parents, elements, seen = {}, [], False, set()
        cur = self.norm(ref)
        while cur and cur not in seen and len(seen) < 25:
            seen.add(cur)
            parents.append(cur)
            d = self.load(cur)
            if not d:
                break
            for k, v in (d.get("textures") or {}).items():
                tex.setdefault(k, v)
            if d.get("elements"):
                elements = True
            if d.get("loader"):
                parents.append("loader:" + str(d.get("loader")))
            par = d.get("parent")
            cur = self.norm(par) if par else None
        return tex, parents, elements

    @staticmethod
    def resolve(tex, key, depth=0):
        v = tex.get(key)
        while isinstance(v, str) and v.startswith("#") and depth < 10:
            v = tex.get(v[1:])
            depth += 1
        if isinstance(v, str):
            return Models.norm(v)
        return None

    def has(self, t):
        return t is not None and t in self.textures

    def icon(self, item_id):
        ns, _, p = item_id.partition(":")
        tex, parents, elements = self.chain(f"{ns}:item/{p}")
        if len(parents) == 1 and self.load(parents[0]) is None:
            # no item model: try a block model of the same name
            tex, parents, elements = self.chain(f"{ns}:block/{p}")
            if self.load(parents[0]) is None:
                return {"k": "none"}
        flat = any(x.endswith("item/generated") or x.endswith("item/handheld")
                   or x.endswith("builtin/generated") for x in parents)
        if flat or ("layer0" in tex and not elements):
            layers = []
            for k in range(8):
                t = self.resolve(tex, f"layer{k}")
                if t is None:
                    break
                if self.has(t):
                    layers.append(t)
            if layers:
                return {"k": "flat", "t": layers}
        def pick(*keys):
            for k in keys:
                t = self.resolve(tex, k)
                if self.has(t):
                    return t
            return None
        top = pick("top", "end", "up", "all", "texture", "wool", "pattern", "cross", "plant",
                   "particle")
        side = pick("side", "all", "north", "front", "texture", "wool", "particle")
        front = pick("front", "north", "side", "all", "texture", "particle")
        cross = any(x.endswith("block/cross") or x.endswith("tinted_cross") for x in parents)
        if cross:
            t = pick("cross", "plant", "texture", "particle")
            if t:
                return {"k": "flat", "t": [t]}
        if top or side:
            # models with many custom texture keys (Create machines): take the first real ones
            if not (top and side):
                vals = [self.resolve(tex, k) for k in tex]
                vals = [v for v in vals if self.has(v)]
                top = top or (vals[0] if vals else side)
                side = side or (vals[0] if vals else top)
            cube = [top or side, front or side, side or top]
            if elements and not any(x.startswith("loader:") for x in parents):
                return {"k": "model", "t": cube}
            return {"k": "cube", "t": cube}
        anyt = [self.resolve(tex, k) for k in tex]
        anyt = [v for v in anyt if self.has(v)]
        if anyt:
            return {"k": "flat", "t": [anyt[0]]}
        return {"k": "none"}


    FACES = ("north", "south", "east", "west", "up", "down")

    def model(self, item_id):
        """Resolved block-style model for the browser renderer: elements with texture ids, gui transform."""
        ns, _, p = item_id.partition(":")
        start = f"{ns}:item/{p}"
        if self.load(start) is None:
            start = f"{ns}:block/{p}"
        return self.model_from(start)

    def model_from(self, start):
        """The same for a model id (ns:block/name). None when it has no cuboids (OBJ and other loaders)."""
        p = start.partition(":")[2].rpartition("/")[2]
        tex, elements, gui, seen, cur = {}, None, None, set(), self.norm(start)
        while cur and cur not in seen and len(seen) < 25:
            seen.add(cur)
            d = self.load(cur)
            if not d:
                break
            if d.get("loader"):
                return None
            for k, v in (d.get("textures") or {}).items():
                tex.setdefault(k, v)
            if elements is None and d.get("elements"):
                elements = d["elements"]
            if gui is None and isinstance(d.get("display"), dict) and d["display"].get("gui"):
                gui = d["display"]["gui"]
            par = d.get("parent")
            cur = self.norm(par) if par else None
        if not elements:
            return None
        out = []
        for e in elements:
            faces = {}
            for fn, f in (e.get("faces") or {}).items():
                if fn not in self.FACES or not isinstance(f, dict):
                    continue
                t = f.get("texture", "")
                tid = self.resolve(tex, t[1:]) if t.startswith("#") else (self.norm(t) if t else None)
                if not self.has(tid):
                    continue
                face = {"t": tid}
                for k in ("uv", "rotation", "tintindex"):
                    if k in f:
                        face[k] = f[k]
                faces[fn] = face
            if not faces:
                continue
            el = {"from": e.get("from", [0, 0, 0]), "to": e.get("to", [16, 16, 16]), "faces": faces}
            if e.get("rotation"):
                el["rotation"] = e["rotation"]
            if e.get("shade") is False:
                el["shade"] = False
            out.append(el)
        if not out:
            return None
        return {"elements": out, "gui": gui or {"rotation": [30, 225, 0], "scale": [0.625, 0.625, 0.625]},
                "tint": bool(re.search(r"grass|leaves|vine|fern|lily_pad|moss_carpet", p) and "dead" not in p)}


# --------------------------------------------------------------------------- index

def title_case(path):
    return " ".join(w.capitalize() for w in re.split(r"[_/]", path) if w)


class Index:
    def __init__(self, cfg, extra_res=None, use_ct=True):
        self.cfg = cfg
        self.extra_res = extra_res   # extra resources folder overlaid after Quicreate (migration preview)
        self.use_ct = use_ct
        self.ct_detail = []          # [(op, [hit recipe ids])] from the last build
        self.recipes = {}            # effective recipes from the last build
        self.lock = threading.Lock()
        self.payload_gz = None
        self.raw = {}           # recipe id -> (source name, path, text)
        self.loot_raw = {}      # loot id -> (source name, path, text)
        self.sources = []
        self.tex_src = {}       # texture id -> source index
        self.icon_dir = Path(cfg["instance"]) / "quicreate_icons"
        self.report = {}
        self.models = None
        self.jar_paths = set()     # data/<ns>/recipes/... paths that some jar provides

    # --- source list in overlay order (later wins)
    def make_sources(self):
        cfg = self.cfg
        srcs, warn = [], []
        cj = Path(cfg["client_jar"])
        if cj.exists():
            srcs.append(JarSource(cj))
        else:
            warn.append(f"vanilla client jar not found: {cj}")
        fj = self.forge_jar()
        if fj and fj.exists():
            srcs.append(JarSource(fj))  # forge:* tags (ingots/iron, rods/wooden, glass…)
        else:
            warn.append(f"Forge universal jar not found ({fj}); forge:* tags will be incomplete")
        mods_dir = Path(cfg["instance"]) / "mods"
        if mods_dir.exists():
            for p in sorted(mods_dir.glob("*.jar"), key=lambda p: p.name.lower()):
                if any(p.name.lower().startswith(s.lower()) for s in cfg.get("skip_jars", [])):
                    continue
                srcs.append(JarSource(p))
        else:
            warn.append(f"mods folder not found: {mods_dir}")
        res = Path(cfg["repo"]) / "src" / "main" / "resources"
        if res.exists():
            srcs.append(DirSource(res, "Quicreate (source)"))
        else:
            warn.append(f"Quicreate resources not found: {res}")
        if self.extra_res and Path(self.extra_res).exists():
            srcs.append(DirSource(self.extra_res, "Migration preview"))
        return srcs, warn

    def forge_jar(self):
        if self.cfg.get("forge_jar"):
            return Path(self.cfg["forge_jar"])
        # version from the Prism instance's mmc-pack.json; libraries folder next to the client jar's
        try:
            pack = json.loads((Path(self.cfg["instance"]).parent / "mmc-pack.json").read_text(encoding="utf-8-sig"))
            comp = {c.get("uid"): c.get("version") for c in pack.get("components", [])}
            mc, fv = comp.get("net.minecraft"), comp.get("net.minecraftforge")
            libs = Path(self.cfg["client_jar"]).parents[4]  # …/libraries/com/mojang/minecraft/<v>/x.jar
            if mc and fv:
                return libs / "net" / "minecraftforge" / "forge" / f"{mc}-{fv}" / f"forge-{mc}-{fv}-universal.jar"
        except Exception:
            pass
        return None

    def build(self):
        t0 = time.time()
        srcs, warnings = self.make_sources()
        extracted = []
        errors = []
        for s in srcs:
            try:
                extracted.append(cached_extract(s))
            except Exception as e:
                errors.append(f"{s.name}: {e}")
                extracted.append({"mods": [], "data": {}, "lang": {}, "models": {},
                                  "textures": [], "anim": [], "errors": []})
        mods = {"minecraft", "forge"}
        mod_src = {}
        self.jar_paths = {p for s, x in zip(srcs, extracted) if isinstance(s, JarSource)
                          for p in x["data"] if "/recipes/" in p or "/recipe/" in p or "/loot_tables/" in p}
        for s, x in zip(srcs, extracted):
            for m in x["mods"]:
                mods.add(m)
                mod_src[m] = s.name
            errors += [f"{s.name}: {e}" for e in x["errors"]]
        mods.add("quicreate")
        mod_src.setdefault("quicreate", "Quicreate (source)")
        conds = Conditions(mods)

        # ---- overlay
        data = {}   # path -> (src index, text)
        shadowed = {}  # path -> (src index, text) of the version a later source replaced
        tags_raw = {}  # path -> list of (src index, text) in order
        lang, models, textures, anim = {}, {}, {}, set()
        ns_sources = {}   # namespace -> source indexes that have its models / lang
        for si, x in enumerate(extracted):
            for path, text in x["data"].items():
                if "/tags/" in path:
                    tags_raw.setdefault(path, []).append((si, text))
                else:
                    if path in data:
                        shadowed[path] = data[path]
                    data[path] = (si, text)
            lang.update(x["lang"])
            models.update(x["models"])
            for k in list(x["models"]) + [kk.split(".")[1] for kk in x["lang"] if kk.count(".") >= 2]:
                ns_sources.setdefault(k.split(":")[0], set()).add(si)
            for t in x["textures"]:
                textures[t] = si
            anim.update(x["anim"])
        self.sources = srcs
        self.tex_src = textures

        # ---- tags (items + fluids + blocks), merged with replace
        tag_defs = {"items": {}, "fluids": {}, "blocks": {}}
        for path, lst in tags_raw.items():
            m = re.match(r"^data/([^/]+)/tags/(items|fluids|blocks)/(.+)\.json$", path)
            if not m:
                continue
            tid = f"{m.group(1)}:{m.group(3)}"
            acc = tag_defs[m.group(2)].setdefault(tid, [])
            for si, text in lst:
                try:
                    d = loads_lenient(text)
                except Exception as e:
                    errors.append(f"{srcs[si].name}: {path}: {e}")
                    continue
                if d.get("replace"):
                    acc.clear()
                for v in d.get("values") or []:
                    if isinstance(v, dict):
                        acc.append((v.get("id"), bool(v.get("required", True))))
                    else:
                        acc.append((v, True))

        def resolve_tags(defs):
            memo = {}

            def res(tid, stack=()):
                if tid in memo:
                    return memo[tid]
                if tid in stack:
                    return []
                out = []
                for v, _req in defs.get(tid, []):
                    if not isinstance(v, str):
                        continue
                    if v.startswith("#"):
                        out += res(v[1:], stack + (tid,))
                    else:
                        out.append(v)
                seen, uniq = set(), []
                for v in out:
                    if v not in seen and v.split(":")[0] in mods:
                        seen.add(v)
                        uniq.append(v)
                memo[tid] = uniq
                return uniq
            return {t: res(t) for t in defs}

        item_tags = resolve_tags(tag_defs["items"])
        fluid_tags = resolve_tags(tag_defs["fluids"])

        # ---- recipes
        recipes = {}
        removed = []
        parse_errors = []
        key_issues = []  # shaped recipes whose key and pattern disagree (the game won't load them)
        raw = {}
        for path, (si, text) in data.items():
            m = re.match(r"^data/([^/]+)/recipes?/(.+)\.json$", path)
            if not m:
                continue
            rid = f"{m.group(1)}:{m.group(2)}"
            src_name = srcs[si].name
            raw[rid] = (si, path, text)
            try:
                d = loads_lenient(text) if text.strip() else {}
            except Exception as e:
                parse_errors.append({"id": rid, "src": src_name, "err": str(e)})
                continue
            if not isinstance(d, dict) or not d:
                removed.append({"id": rid, "src": src_name, "why": "empty file"})
                continue
            if not conds.ok(conds_of(d)):
                entry = {"id": rid, "src": src_name, "why": "conditions false", "type": d.get("type")}
                sh = shadowed.get(path)
                if sh and isinstance(srcs[si], DirSource):
                    # Quicreate disables another mod's recipe: keep that recipe so it can be shown and restored
                    try:
                        od = loads_lenient(sh[1])
                        if od.get("type") == "forge:conditional":
                            od = next((a.get("recipe") for a in od.get("recipes") or [] if conds.ok(a.get("conditions"))), None) or {}
                        if od and conds.ok(conds_of(od)):
                            orr = normalize(od)
                            orr.update({"id": rid, "src": srcs[sh[0]].name, "origin": "jar"})
                            entry["r"] = orr
                            entry["why"] = "disabled by Quicreate (forge:false)"
                    except Exception:
                        pass
                removed.append(entry)
                continue
            if d.get("type") == "forge:conditional":
                chosen = None
                for alt in d.get("recipes") or []:
                    if conds.ok(alt.get("conditions")):
                        chosen = alt.get("recipe")
                        break
                if not chosen:
                    removed.append({"id": rid, "src": src_name, "why": "no conditional branch"})
                    continue
                d = chosen
            ki = grid_key_issue(d)
            if ki:
                ki.update({"id": rid, "src": src_name, "origin": "quicreate" if isinstance(srcs[si], DirSource) else "jar"})
                key_issues.append(ki)
            try:
                r = normalize(d)
            except Exception as e:
                parse_errors.append({"id": rid, "src": src_name, "err": f"adapter: {e}"})
                continue
            if ki:
                r["keyIssue"] = {"unused": ki["unused"], "missing": ki["missing"]}
            r["id"] = rid
            r["src"] = src_name
            r["origin"] = "quicreate" if isinstance(srcs[si], DirSource) else "jar"
            recipes[rid] = r
        self.raw = {k: (srcs[v[0]], v[1], v[2]) for k, v in raw.items()}

        # ---- CraftTweaker
        ct = CTParser(Path(self.cfg["instance"]) / "scripts")
        if self.use_ct:
            ct.run()
        ct_removed = 0
        self.ct_detail = []
        for op in ct.ops:
            where = f"{op['file']}:{op['line']}"
            if op["op"] == "add":
                r = op["recipe"]
                r["id"] = op["id"]
                r["src"] = f"scripts/{op['file']}"
                r["origin"] = "ct"
                r["ctline"] = op["line"]
                recipes[op["id"]] = r
                self.ct_detail.append((op, []))
                continue
            hits = []
            for rid, r in recipes.items():
                if op.get("types") and r["type"] not in op["types"]:
                    continue
                if op["op"] == "remove_id" and rid in op["ids"]:
                    hits.append(rid)
                elif op["op"] == "remove_mod" and rid.split(":")[0] == op["mod"]:
                    hits.append(rid)
                elif op["op"] == "remove_output" and any(
                        (o.get("i") or o.get("f")) == op["item"] for o in r["out"]):
                    hits.append(rid)
            self.ct_detail.append((op, list(hits)))
            for rid in hits:
                r = recipes.pop(rid)
                removed.append({"id": rid, "src": r["src"], "why": f"CraftTweaker {where}",
                                "type": r["type"], "r": r})
                ct_removed += 1
            if not hits:
                ct.unparsed.append({"file": op["file"], "line": op["line"],
                                    "text": f"(removes nothing) {op['op']} "
                                            f"{op.get('item') or op.get('ids') or op.get('mod')}",
                                    "noop": True})

        self.recipes = recipes
        worldgen = self.planet_worldgen(data, loads_lenient)

        # ---- loot
        loot = {}
        loot_raw = {}
        modifiers = []
        for path, (si, text) in data.items():
            m = re.match(r"^data/([^/]+)/loot_tables/(.+)\.json$", path)
            if m:
                lid = f"{m.group(1)}:{m.group(2)}"
                loot_raw[lid] = (si, path, text)
                try:
                    d = loads_lenient(text)
                    s = summarize_loot(d)
                    s["src"] = srcs[si].name
                    s["origin"] = "quicreate" if isinstance(srcs[si], DirSource) else "jar"
                    sh = shadowed.get(path)
                    if sh and isinstance(srcs[si], DirSource) and isinstance(srcs[sh[0]], JarSource):
                        # Quicreate overrides another mod's table; an override with no pools turns it off
                        s["over"] = srcs[sh[0]].name
                        if not d.get("pools"):
                            s["disabled"] = True
                            try:
                                s["orig"] = summarize_loot(loads_lenient(sh[1]))
                            except Exception:
                                pass
                    loot[lid] = s
                except Exception as e:
                    parse_errors.append({"id": lid, "src": srcs[si].name, "err": str(e)})
                continue
            m = re.match(r"^data/([^/]+)/loot_modifiers/(.+)\.json$", path)
            if m and not path.endswith("global_loot_modifiers.json"):
                try:
                    d = loads_lenient(text)
                except Exception:
                    continue
                items = set()

                def walk(x):
                    if isinstance(x, dict):
                        for k, v in x.items():
                            if k in ("item", "name", "id") and isinstance(v, str) and ":" in v:
                                items.add(v)
                            walk(v)
                    elif isinstance(x, list):
                        for v in x:
                            walk(v)
                walk({k: v for k, v in d.items() if k != "conditions"})
                targets = set()
                walk2 = d.get("conditions") or []
                for c in walk2:
                    if isinstance(c, dict) and "loot_table_id" in c:
                        targets.add(c["loot_table_id"])
                modifiers.append({"id": f"{m.group(1)}:{m.group(2)}", "type": d.get("type"),
                                  "items": sorted(items), "targets": sorted(targets),
                                  "src": srcs[si].name})
        self.loot_raw = {k: (srcs[v[0]], v[1], v[2]) for k, v in loot_raw.items()}

        # ---- items + fluids
        item_ids = set()
        for k in lang:
            m = re.match(r"^item\.([a-z0-9_-]+)\.([a-z0-9_]+)$", k)
            if m and m.group(1) in mods:
                item_ids.add(f"{m.group(1)}:{m.group(2)}")
        for k in models:
            ns, _, p = k.partition(":")
            if p.startswith("item/") and ns in mods:
                item_ids.add(f"{ns}:{p[5:]}")
        fluid_ids = set()

        def note_slot(s):
            if not s:
                return
            for o in s["o"]:
                if "i" in o:
                    item_ids.add(o["i"])
                elif "f" in o:
                    fluid_ids.add(o["f"])

        referenced = set()
        for r in recipes.values():
            for s in r["in"]:
                note_slot(s)
                if s:
                    for o in s["o"]:
                        if "i" in o:
                            referenced.add(o["i"])
            for st in r.get("steps") or []:
                for s in st["in"]:
                    note_slot(s)
            for o in r["out"]:
                if "i" in o:
                    item_ids.add(o["i"])
                    referenced.add(o["i"])
                elif "f" in o:
                    fluid_ids.add(o["f"])
        for st_ in (r.get("steps") or [] for r in recipes.values()):
            for st in st_:
                for s in st["in"]:
                    for o in (s or {}).get("o", []):
                        if "i" in o:
                            referenced.add(o["i"])
        for s in loot.values():
            for p in s["pools"]:
                for e in p["e"]:
                    if e["k"] == "item" and e["id"]:
                        item_ids.add(e["id"])
                        referenced.add(e["id"])
        for lst in item_tags.values():
            item_ids.update(lst)
            referenced.update(lst)
        for lst in fluid_tags.values():
            fluid_ids.update(lst)
        item_ids.discard("minecraft:air")

        # exported icons (stage 2: /quicreate exporticons)
        export = {}
        ei = self.icon_dir / "index.json"
        if ei.exists():
            try:
                export = json.loads(ei.read_text(encoding="utf-8-sig"))
                if isinstance(export, dict) and "items" in export:
                    export = export["items"]
            except Exception as e:
                warnings.append(f"quicreate_icons/index.json unreadable: {e}")
                export = {}
        exported_files = set()
        if self.icon_dir.exists():
            for p in self.icon_dir.rglob("*.png"):
                rel = p.relative_to(self.icon_dir).as_posix()[:-4]
                ns, _, rest = rel.partition("/")
                exported_files.add(f"{ns}:{rest}")
        item_ids.update(i for i in export if i.split(":")[0] in mods)

        # ---- model files that aren't items (2026-11-29). Every models/item/* file used to count as an item, which
        # listed compass/clock frames, armour+trim combos, spears mid-throw, shields blocking… Those are looks an
        # item's model switches to ("overrides"), not registered items. An id is dropped when no recipe, loot table
        # or tag uses it and either:
        #   * with a /qicons export (the game's item registry): it isn't in it, unless it has a display name, isn't
        #     an override look, and its mod changed after the export (an item added since the last /qicons);
        #   * without an export: it's an override look of another item model and has no display name.
        override_looks = set()
        for k, txt in models.items():
            if not k.split(":", 1)[1].startswith("item/") or '"overrides"' not in txt:
                continue
            try:
                md = loads_lenient(txt)
            except Exception:
                continue
            for o in md.get("overrides") or []:
                m_ = o.get("model") if isinstance(o, dict) else None
                if isinstance(m_, str):
                    ns2, _, p2 = m_.partition(":") if ":" in m_ else ("minecraft", "", m_)
                    if p2.startswith("item/"):
                        override_looks.add(f"{ns2}:{p2[5:]}")
        export_mtime = ei.stat().st_mtime if export and ei.exists() else None

        def newer_than_export(ns):
            for si_ in ns_sources.get(ns, ()):
                src = srcs[si_]
                if isinstance(src, DirSource):
                    return True
                try:
                    if src.path.stat().st_mtime > export_mtime:
                        return True
                except (OSError, AttributeError):
                    return True
            return False

        def named(iid):
            ns, _, p = iid.partition(":")
            return f"item.{ns}.{p.replace('/', '.')}" in lang or f"block.{ns}.{p.replace('/', '.')}" in lang

        hidden = []
        for iid in sorted(item_ids):
            if iid in referenced:
                continue
            if export:
                drop = iid not in export and (iid in override_looks or not named(iid)
                                              or not newer_than_export(iid.split(":")[0]))
            else:
                drop = iid in override_looks and not named(iid)
            if drop:
                hidden.append(iid)
        item_ids.difference_update(hidden)
        self.hidden_looks = hidden

        mdl = Models(models, textures)
        self.models = mdl
        known_items = set()
        for k in models:
            ns, _, p = k.partition(":")
            if p.startswith("item/"):
                known_items.add(f"{ns}:{p[5:]}")
        items_out = {}
        for iid in sorted(item_ids):
            ns, _, p = iid.partition(":")
            name = (lang.get(f"item.{ns}.{p.replace('/', '.')}")
                    or lang.get(f"block.{ns}.{p.replace('/', '.')}")
                    or (export.get(iid, {}).get("name") if isinstance(export.get(iid), dict) else None)
                    or title_case(p))
            if iid in exported_files:
                icon = {"k": "img"}
            else:
                try:
                    icon = mdl.icon(iid)
                except Exception:
                    icon = {"k": "none"}
            entry = {"n": name, "ic": icon}
            if ns not in mods:
                entry["x"] = 1  # namespace not loaded
            elif export and iid not in export:
                entry["u"] = 1  # not in the game's item registry (from /qicons)
            elif not export and iid not in known_items:
                entry["u"] = 1  # no item model found
            items_out[iid] = entry
        fluids_out = {}
        for fid in sorted(fluid_ids):
            ns, _, p = fid.partition(":")
            name = (lang.get(f"fluid.{ns}.{p}") or lang.get(f"fluid_type.{ns}.{p}")
                    or lang.get(f"block.{ns}.{p}") or title_case(p))
            bucket = f"{ns}:{p}_bucket"
            fluids_out[fid] = {"n": name, "b": bucket if bucket in items_out else None}

        # ---- for the Book tab: what it can offer and check against
        self.items = items_out
        self.item_tags = item_tags
        self.entities = {k[7:].replace(".", ":", 1): v for k, v in lang.items()
                         if k.startswith("entity.") and k.count(".") == 2 and isinstance(v, str)}
        self.dimensions = sorted({"minecraft:overworld", "minecraft:the_nether", "minecraft:the_end"}
                                 | {f"{m.group(1)}:{m.group(3)}" for m in map(DATA_RE.match, data)
                                    if m and m.group(2) == "dimension"})

        # ---- census
        census = {}
        for r in recipes.values():
            c = census.setdefault(r["type"], {"n": 0, "generic": bool(r.get("generic")),
                                              "special": bool(r.get("special")), "mods": {}})
            c["n"] += 1
            src = r["id"].split(":")[0]
            c["mods"][src] = c["mods"].get(src, 0) + 1

        quicreate_deps = sorted(self.quicreate_deps())
        payload = {
            "built": time.strftime("%Y-%m-%d %H:%M:%S"),
            "secs": 0,
            "sources": [{"name": s.name, "kind": s.kind} for s in srcs],
            "mods": sorted(mods),
            "modSrc": mod_src,
            "quicreateDeps": quicreate_deps,
            "items": items_out,
            "fluids": fluids_out,
            "anim": sorted(anim),
            "tags": item_tags,
            "fluidTags": fluid_tags,
            "recipes": list(recipes.values()),
            "removed": removed,
            "loot": loot,
            "modifiers": modifiers,
            "census": census,
            "worldgen": worldgen,
            "createCfg": self.create_cfg(),
            "problems": {
                "warnings": warnings,
                "errors": errors[:500],
                "parse": parse_errors[:500],
                "keys": key_issues,
                "ctUnparsed": ct.unparsed,
                "ctFiles": len(ct.files),
                "ctOps": len(ct.ops),
                "ctRemoved": ct_removed,
                "unknownConditions": conds.unknown,
            },
        }
        payload["secs"] = round(time.time() - t0, 1)
        blob = json.dumps(payload, separators=(",", ":")).encode()
        with self.lock:
            self.payload_gz = gzip.compress(blob, 6)
        self.report = {
            "secs": payload["secs"], "sources": len(srcs), "mods": len(mods),
            "items": len(items_out), "fluids": len(fluids_out), "recipes": len(recipes),
            "removed": len(removed), "loot": len(loot), "types": len(census),
            "generic_types": sorted(t for t, c in census.items() if c["generic"]),
            "ct_files": len(ct.files), "ct_ops": len(ct.ops), "ct_removed": ct_removed,
            "ct_unparsed": len(ct.unparsed),
            "ct_unparsed_lines": [f"{u['file']}:{u['line']} {u['text'][:120]}" for u in ct.unparsed[:20]], "parse_errors": len(parse_errors),
            "errors": len(errors), "warnings": warnings,
            "hidden_looks": len(self.hidden_looks),
            "icons": {k: sum(1 for v in items_out.values() if v["ic"]["k"] == k)
                      for k in ("img", "model", "flat", "cube", "none")},
            "unknown_conditions": conds.unknown, "payload_mb": round(len(blob) / 1e6, 1),
        }
        return self.report

    @staticmethod
    def planet_worldgen(data, parse):
        """Per Ad Astra planet: ore/resource blocks its biomes place, their drops, and the default stone."""
        def get(kind, rid):
            if not isinstance(rid, str) or ":" not in rid:
                return None
            ns, _, p = rid.partition(":")
            hit = data.get(f"data/{ns}/{kind}/{p}.json")
            if not hit:
                return None
            try:
                return parse(hit[1])
            except Exception:
                return None

        def walk(x, key, out):
            if isinstance(x, dict):
                for k, v in x.items():
                    if k == key and isinstance(v, str):
                        out.append(v)
                    else:
                        walk(v, key, out)
            elif isinstance(x, list):
                for v in x:
                    walk(v, key, out)
            return out

        def drops(block):
            ns, _, p = block.partition(":")
            hit = data.get(f"data/{ns}/loot_tables/blocks/{p}.json")
            items = []
            if hit:
                try:
                    d = parse(hit[1])
                    for pool in d.get("pools") or []:
                        ents = []
                        loot_entries(pool.get("entries"), ents)
                        items += [e["id"] for e in ents if e["k"] == "item" and e["id"]]
                except Exception:
                    pass
            return items

        out = {}
        for planet in PLANETS:
            dim = get("dimension", f"ad_astra:{planet}")
            if not dim:
                continue
            biomes = sorted(set(walk(dim, "biome", [])))
            settings = (dim.get("generator") or {}).get("settings")
            stone = []
            ns_d = get("worldgen/noise_settings", settings) if isinstance(settings, str) else (
                settings if isinstance(settings, dict) else None)
            if ns_d:
                for k in ("default_block", "default_fluid"):
                    nm = (ns_d.get(k) or {}).get("Name")
                    if nm:
                        stone.append(nm)
            blocks = set()
            for b in biomes:
                bd = get("worldgen/biome", b)
                if not bd:
                    continue
                for step in bd.get("features") or []:
                    for pf in step if isinstance(step, list) else [step]:
                        pd = get("worldgen/placed_feature", pf) if isinstance(pf, str) else pf
                        if not isinstance(pd, dict):
                            continue
                        feat = pd.get("feature")
                        cd = get("worldgen/configured_feature", feat) if isinstance(feat, str) else feat
                        if not isinstance(cd, dict):
                            continue
                        is_ore = "ore" in str(cd.get("type", ""))
                        for nm in walk(cd.get("config"), "Name", []):
                            if is_ore or "ore" in nm.split(":")[-1]:
                                blocks.add(nm)
            drop_items = set()
            for b in blocks:
                drop_items.update(drops(b))
            out[planet] = {"biomes": biomes, "blocks": sorted(blocks), "drops": sorted(drop_items),
                           "stone": stone}
        return out

    def create_cfg(self):
        """Create's recipe switches that decide which crafting recipes its basin machines also run.
        defaultconfigs/create-server.toml (copied into new worlds); a world's own serverconfig wins in that world."""
        out = {"allowShapelessInMixer": True, "allowShapedSquareInPress": True, "from": "default"}
        f = Path(self.cfg["instance"]) / "defaultconfigs" / "create-server.toml"
        try:
            text = f.read_text(encoding="utf-8", errors="replace")
            for k in ("allowShapelessInMixer", "allowShapedSquareInPress"):
                m = re.search(r"^\s*" + k + r"\s*=\s*(true|false)", text, re.M)
                if m:
                    out[k] = m.group(1) == "true"
            out["from"] = "defaultconfigs/create-server.toml"
        except OSError:
            pass
        return out

    def quicreate_deps(self):
        p = Path(self.cfg["repo"]) / "src" / "main" / "resources" / "META-INF" / "mods.toml"
        deps = {"minecraft", "forge", "quicreate"}
        if p.exists():
            text = p.read_text(encoding="utf-8-sig", errors="replace")
            for block in re.split(r"\[\[\s*dependencies\.[^\]]+\]\]", text)[1:]:
                m = re.search(r'^\s*modId\s*=\s*"([^"]+)"', block, re.M)
                if m:
                    deps.add(m.group(1))
        return deps

    # --- lookups for the server
    def texture(self, tid):
        si = self.tex_src.get(tid)
        if si is None:
            return None
        ns, _, p = tid.partition(":")
        return self.sources[si].read(f"assets/{ns}/textures/{p}.png")

    def blockstate_json(self, bid):
        """The block's blockstates file from the latest source that has it, or None."""
        ns, _, path = (bid or "").partition(":")
        if not ns or not path:
            return None
        for src in reversed(getattr(self, "sources", [])):
            raw = src.read(f"assets/{ns}/blockstates/{path}.json")
            if raw is not None:
                try:
                    return loads_lenient(decode(raw))
                except Exception:
                    return None
        return None

    def state_model(self, state):
        """What a block state looks like, for the build preview: {"parts": [{"elements", "x", "y", "tint"}], "props"}.
        "props" is the state used: properties left out get the usual default (facing north, axis y, false...), since
        the blockstates file doesn't say what the block's real default is. No parts = nothing the studio can draw."""
        m = re.match(r"^([^\[]+)(?:\[(.*)\])?$", (state or "").strip())
        if not m or not self.models:
            return None
        bid = m.group(1).strip()
        if ":" not in bid:
            bid = "minecraft:" + bid
        given = dict(x.split("=", 1) for x in (m.group(2) or "").replace(" ", "").split(",") if "=" in x)
        if bid in ("minecraft:water", "minecraft:lava"):
            t = f"minecraft:block/{bid.partition(':')[2]}_still"
            faces = {f: {"t": t, "tintindex": 0} for f in Models.FACES}
            return {"parts": [{"elements": [{"from": [0, 0, 0], "to": [16, 14, 16], "faces": faces}], "x": 0, "y": 0,
                               "tint": "#3f76e4" if bid.endswith("water") else None}], "props": given}
        info, d = self.blockstate(bid), self.blockstate_json(bid)
        if not info or not d:
            return None
        usual = {"facing": "north", "axis": "y", "half": "lower", "type": "bottom", "face": "floor", "shape": "straight"}
        props = {}
        for k, vals in info["props"].items():
            u = usual.get(k)
            props[k] = u if u in vals else "bottom" if "bottom" in vals else "false" if "false" in vals else "none" \
                if "none" in vals else vals[0]
        props.update(given)

        def first(a):
            return a[0] if isinstance(a, list) and a else a

        def ok(w):
            if "OR" in w:
                return any(ok(x) for x in w["OR"])
            if "AND" in w:
                return all(ok(x) for x in w["AND"])
            return all(props.get(k) in str(v).lower().split("|") if isinstance(v, bool)
                       else props.get(k) in str(v).split("|") for k, v in w.items())

        picks = []
        for key, a in (d.get("variants") or {}).items():
            if all(props.get(x.split("=", 1)[0].strip()) == x.split("=", 1)[1].strip() for x in key.split(",") if "=" in x):
                picks = [first(a)]
                break
        for part in d.get("multipart") or []:
            if ok(part.get("when") or {}):
                picks.append(first(part.get("apply")))
        parts = []
        for a in picks:
            mid = a.get("model") if isinstance(a, dict) else None
            mod = self.models.model_from(Models.norm(mid)) if mid else None
            if mod:
                parts.append({"elements": mod["elements"], "x": a.get("x", 0), "y": a.get("y", 0),
                              "tint": "#7fb238" if mod["tint"] else None})
        return {"parts": parts, "props": props}

    def blockstate(self, bid):
        """A block's state properties and their values, read from its blockstates JSON (variants keys and multipart
        "when" conditions) in the latest source that has it. {} for a block without properties."""
        ns, _, path = (bid or "").partition(":")
        if not ns or not path:
            return None
        name = f"assets/{ns}/blockstates/{path}.json"
        for src in reversed(getattr(self, "sources", [])):
            raw = src.read(name)
            if raw is None:
                continue
            try:
                d = loads_lenient(decode(raw))
            except Exception:
                return None
            props = {}

            def add(k, v):
                vals = props.setdefault(k, [])
                for x in str(v).split("|"):
                    if x not in vals:
                        vals.append(x)

            for key in (d.get("variants") or {}):
                for part in key.split(","):
                    if "=" in part:
                        k, v = part.split("=", 1)
                        add(k.strip(), v.strip())

            def when(w):
                if isinstance(w, dict):
                    for k, v in w.items():
                        if k in ("OR", "AND"):
                            for x in v:
                                when(x)
                        else:
                            add(k, v)

            for part in d.get("multipart") or []:
                when(part.get("when"))
            for k, vals in props.items():   # nicer order: booleans false/true, numbers ascending
                if set(vals) <= {"true", "false"}:
                    props[k] = ["false", "true"]
                elif all(v.isdigit() for v in vals):
                    props[k] = sorted(vals, key=int)
            return {"id": bid, "props": props, "from": src.name}
        return None

    def jar_sources(self):
        """Jars, last loaded first (a later jar wins over an earlier one at the same path)."""
        return [s for s in reversed(getattr(self, "sources", [])) if isinstance(s, JarSource)]

    def raw_of(self, table, key):
        hit = table.get(key)
        if not hit:
            return None
        src, path, text = hit
        full = src.file_path(path) if isinstance(src, DirSource) else f"{src.path}!/{path}"
        return {"src": src.name, "path": path, "file": full, "text": text}


# --------------------------------------------------------------------------- server

# ---------------------------------------------------------------- code version (restart reminder)
def code_stamp():
    out = {}
    for f in ("studio.py", "editor.py", "book.py"):
        try:
            out[f] = (HERE / f).stat().st_mtime_ns
        except OSError:
            out[f] = None
    return out


SERVER_CODE = code_stamp()
SERVER_STARTED = time.strftime("%Y-%m-%d %H:%M:%S")

# ---------------------------------------------------------------- diagnostics log
# The page posts a reading every 2 minutes (memory, page size, slow tasks, worksheet size); one JSON line each in
# .studio-cache/diag.log with the server's own memory, so a slowdown after hours open can be traced afterwards.
DIAG = CACHE / "diag.log"
DIAG_MAX = 2_000_000
_started = time.time()


def server_rss_mb():
    try:
        if os.name == "nt":
            import ctypes
            from ctypes import wintypes

            class PMC(ctypes.Structure):
                _fields_ = [("cb", wintypes.DWORD), ("PageFaultCount", wintypes.DWORD)] + [
                    (n, ctypes.c_size_t) for n in ("PeakWorkingSetSize", "WorkingSetSize", "QuotaPeakPagedPoolUsage",
                                                   "QuotaPagedPoolUsage", "QuotaPeakNonPagedPoolUsage",
                                                   "QuotaNonPagedPoolUsage", "PagefileUsage", "PeakPagefileUsage")]
            pmc = PMC(); pmc.cb = ctypes.sizeof(PMC)
            # K32GetProcessMemoryInfo with argtypes: without them ctypes overflows on the process pseudo-handle
            # (the psapi call returned nothing on Jake's PC; checked 2026-11-28)
            k32 = ctypes.WinDLL("kernel32")
            k32.GetCurrentProcess.restype = wintypes.HANDLE
            f = k32.K32GetProcessMemoryInfo
            f.argtypes = [wintypes.HANDLE, ctypes.POINTER(PMC), wintypes.DWORD]
            f.restype = wintypes.BOOL
            if f(k32.GetCurrentProcess(), ctypes.byref(pmc), pmc.cb):
                return round(pmc.WorkingSetSize / 1e6, 1)
        else:
            for line in open("/proc/self/status"):
                if line.startswith("VmRSS:"):
                    return round(int(line.split()[1]) / 1e3, 1)
    except Exception:
        pass
    return None


def diag_log(d):
    rec = {"at": time.strftime("%Y-%m-%d %H:%M:%S"), "serverUpMin": round((time.time() - _started) / 60),
           "serverMB": server_rss_mb(), "threads": threading.active_count()}
    rec.update({k: v for k, v in d.items() if isinstance(v, (int, float, str, bool)) or v is None})
    CACHE.mkdir(exist_ok=True)
    if DIAG.exists() and DIAG.stat().st_size > DIAG_MAX:       # keep the newer half
        lines = DIAG.read_text(encoding="utf-8").splitlines()
        DIAG.write_text("\n".join(lines[len(lines) // 2:]) + "\n", encoding="utf-8")
    with open(DIAG, "a", encoding="utf-8") as f:
        f.write(json.dumps(rec) + "\n")


SHEETS = HERE / "worksheets"


def sheet_path(name):
    safe = re.sub(r"[^A-Za-z0-9 _.-]", "_", (name or "").strip())[:60].strip(" .")
    if not safe:
        raise ValueError("bad sheet name")
    return SHEETS / f"{safe}.json"


def list_sheets():
    if not SHEETS.exists():
        return []
    return sorted(({"name": p.stem, "mtime": int(p.stat().st_mtime)} for p in SHEETS.glob("*.json")),
                  key=lambda x: x["name"].lower())


MIME = {".html": "text/html; charset=utf-8", ".js": "text/javascript; charset=utf-8",
        ".css": "text/css; charset=utf-8", ".png": "image/png", ".json": "application/json",
        ".svg": "image/svg+xml"}


def make_handler(index):
    web = HERE / "web"
    sys.path.insert(0, str(HERE))
    import editor as editor_mod
    ed = editor_mod.Editor(index, CACHE, normalize)
    import book as book_mod
    bk = book_mod.Book(index, CACHE)

    class H(BaseHTTPRequestHandler):
        def log_message(self, fmt, *args):
            pass

        def send(self, code, body, ctype="application/json", gz=False, cache=False):
            self.send_response(code)
            self.send_header("Content-Type", ctype)
            if gz:
                self.send_header("Content-Encoding", "gzip")
            self.send_header("Cache-Control", "max-age=3600" if cache else "no-store")
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)

        def jsend(self, obj, code=200):
            self.send(code, json.dumps(obj).encode())

        def do_GET(self):
            u = urlparse(self.path)
            path = unquote(u.path)
            q = parse_qs(u.query)
            try:
                if path in ("/", "/index.html"):
                    return self.static(web / "index.html")
                if path.startswith("/web/"):
                    return self.static(web / path[5:])
                if path == "/api/index":
                    with index.lock:
                        body = index.payload_gz
                    if body is None:
                        return self.jsend({"error": "indexing"}, 503)
                    return self.send(200, body, gz=True)
                if path == "/api/version":
                    # the page warns when the server runs older code than what's on disk (installed while it ran)
                    return self.jsend({"started": SERVER_STARTED, "stale": code_stamp() != SERVER_CODE})
                if path == "/api/report":
                    return self.jsend(index.report)
                if path == "/api/edit/info":
                    return self.jsend(ed.info(q.get("id", [""])[0], q.get("kind", ["recipe"])[0]))
                if path == "/api/edit/changes":
                    return self.jsend(ed.list())
                if path == "/api/book":
                    ver = q.get("version", [""])[0]
                    with bk.lock:
                        return self.jsend(bk.read(bk.backup_root(ver) if ver else None))
                if path == "/api/book/history":
                    return self.jsend(bk.history())
                if path == "/api/blockstate":
                    r = index.blockstate(q.get("id", [""])[0])
                    return self.jsend(r or {"error": "no blockstate file for that block"}, 200 if r else 404)
                if path == "/api/worlds":
                    return self.jsend(ed.worlds())
                if path == "/api/ages":
                    f = HERE / "ages.json"
                    return self.send(200, f.read_bytes() if f.exists() else b"{}")
                if path == "/api/sheets":
                    return self.jsend(list_sheets())
                if path == "/api/sheet":
                    f = sheet_path(q.get("name", [""])[0])
                    if not f.exists():
                        return self.jsend({"error": "no such sheet"}, 404)
                    return self.send(200, f.read_bytes())
                if path == "/api/recipe":
                    r = index.raw_of(index.raw, q.get("id", [""])[0])
                    return self.jsend(r or {"error": "not a datapack recipe"}, 200 if r else 404)
                if path == "/api/loot":
                    r = index.raw_of(index.loot_raw, q.get("id", [""])[0])
                    return self.jsend(r or {"error": "not found"}, 200 if r else 404)
                if path.startswith("/tex/"):
                    tid = path[5:]
                    if tid.endswith(".png"):
                        tid = tid[:-4]
                    ns, _, p = tid.partition("/")
                    b = index.texture(f"{ns}:{p}")
                    if b is None:
                        return self.send(404, b"", "text/plain")
                    return self.send(200, b, "image/png", cache=True)
                if path.startswith("/icon/"):
                    rel = path[6:]
                    f = (index.icon_dir / rel).resolve()
                    if index.icon_dir.resolve() in f.parents and f.exists():
                        return self.send(200, f.read_bytes(), "image/png", cache=True)
                    return self.send(404, b"", "text/plain")
                return self.send(404, b"not found", "text/plain")
            except (BrokenPipeError, ConnectionResetError):
                pass
            except Exception as e:
                traceback.print_exc()
                self.jsend({"error": str(e)}, 500)

        def body(self):
            n = int(self.headers.get("Content-Length") or 0)
            return self.rfile.read(n) if n else b""

        def do_POST(self):
            u = urlparse(self.path)
            q = parse_qs(u.query)
            if u.path == "/api/loot/normalize":
                try:
                    d = json.loads(self.body() or b"{}")
                    return self.jsend({"table": summarize_loot(d)})
                except Exception as e:
                    return self.jsend({"error": str(e)}, 400)
            if u.path == "/api/normalize":
                try:
                    d = json.loads(self.body() or b"{}")
                    if d.get("type") == "forge:conditional":
                        d = (d.get("recipes") or [{}])[0].get("recipe") or {}
                    r = normalize(d)
                    return self.jsend({"recipe": r})
                except Exception as e:
                    return self.jsend({"error": str(e)}, 400)
            if u.path.startswith("/api/edit/") or u.path.startswith("/api/world/"):
                try:
                    b = json.loads(self.body() or b"{}")
                    act = u.path.rsplit("/", 1)[1]
                    if u.path.startswith("/api/world/"):
                        res = ed.sync_world(b["world"]) if act == "sync" else ed.unsync_world(b["world"])
                        return self.jsend(res)
                    if act == "save":
                        res = ed.save(b)
                    elif act == "remove":
                        res = ed.remove(b["id"], b.get("mtime"), b.get("kind") or "recipe")
                    elif act == "restore":
                        res = ed.restore(b["id"], b.get("mtime"), b.get("kind") or "recipe")
                    elif act == "revert":
                        res = ed.revert(int(b["n"]))
                    else:
                        return self.jsend({"error": "unknown action"}, 404)
                    res["report"] = index.build()
                    return self.jsend(res)
                except editor_mod.Conflict as e:
                    return self.jsend({"error": str(e), "conflict": True, "current": e.current}, 409)
                except Exception as e:
                    traceback.print_exc()
                    return self.jsend({"error": str(e)}, 400)
            if u.path == "/api/book/op":
                try:
                    return self.jsend(bk.op(json.loads(self.body() or b"{}")))
                except book_mod.Conflict as e:
                    return self.jsend({"error": str(e), "conflict": True}, 409)
                except book_mod.BookError as e:
                    return self.jsend({"error": str(e)}, 400)
                except Exception as e:
                    traceback.print_exc()
                    return self.jsend({"error": str(e)}, 500)
            if u.path == "/api/blockmodels":
                try:
                    ids = json.loads(self.body() or b"[]")[:200]
                    return self.jsend({i: index.state_model(i) for i in ids if isinstance(i, str)})
                except Exception as e:
                    traceback.print_exc()
                    return self.jsend({"error": str(e)}, 500)
            if u.path == "/api/models":
                try:
                    ids = json.loads(self.body() or b"[]")[:400]
                    m = index.models
                    return self.jsend({i: (m.model(i) if m else None) for i in ids})
                except Exception as e:
                    traceback.print_exc()
                    return self.jsend({"error": str(e)}, 500)
            if u.path == "/api/ages":
                try:
                    data = json.loads(self.body() or b"{}")
                    f = HERE / "ages.json"
                    tmp = f.with_suffix(".tmp")
                    tmp.write_text(json.dumps(data, indent=2), encoding="utf-8")
                    os.replace(tmp, f)
                    return self.jsend({"ok": True})
                except Exception as e:
                    return self.jsend({"error": str(e)}, 400)
            if u.path in ("/api/sheet", "/api/sheet/delete", "/api/sheet/rename"):
                try:
                    f = sheet_path(q.get("name", [""])[0])
                    SHEETS.mkdir(parents=True, exist_ok=True)
                    if u.path == "/api/sheet":
                        data = json.loads(self.body() or b"{}")
                        tmp = f.with_suffix(".tmp")
                        tmp.write_text(json.dumps(data, separators=(",", ":")), encoding="utf-8")
                        os.replace(tmp, f)
                    elif u.path == "/api/sheet/delete":
                        if f.exists():
                            f.unlink()
                    else:
                        to = sheet_path(q.get("to", [""])[0])
                        if to.exists():
                            return self.jsend({"error": "a sheet with that name exists"}, 409)
                        os.replace(f, to)
                    return self.jsend({"ok": True, "sheets": list_sheets()})
                except Exception as e:
                    return self.jsend({"error": str(e)}, 400)
            if u.path == "/api/diag":
                try:
                    d = json.loads(self.body() or b"{}")
                    diag_log(d)
                    return self.jsend({"ok": True})
                except Exception as e:
                    return self.jsend({"error": str(e)}, 400)
            if u.path == "/api/reindex":
                try:
                    rep = index.build()
                    return self.jsend(rep)
                except Exception as e:
                    traceback.print_exc()
                    return self.jsend({"error": str(e)}, 500)
            self.send(404, b"not found", "text/plain")

        def static(self, f):
            f = f.resolve()
            if web.resolve() not in f.parents and f != (web / "index.html").resolve():
                return self.send(403, b"", "text/plain")
            if not f.exists():
                return self.send(404, b"not found", "text/plain")
            self.send(200, f.read_bytes(), MIME.get(f.suffix, "application/octet-stream"))

    return H


def main():
    try:
        sys.stdout.reconfigure(encoding="utf-8", errors="replace")
    except Exception:
        pass
    cfg = load_config()
    index = Index(cfg)
    if "--migrate-ct" in sys.argv:
        sys.path.insert(0, str(HERE))
        import ct_migrate
        ct_migrate.main(cfg, index_cls=Index, dir_source_cls=DirSource, cache_dir=CACHE,
                        write_zip="--zip" in sys.argv)
        return
    check = "--check" in sys.argv
    print("[studio] indexing...")
    rep = index.build()
    print("[studio] " + json.dumps(rep, indent=1))
    if check:
        return
    port = int(cfg.get("port", 8765))
    srv = ThreadingHTTPServer(("127.0.0.1", port), make_handler(index))
    url = f"http://localhost:{port}/"
    print(f"[studio] serving {url}  (Ctrl+C to stop)")
    if "--no-browser" not in sys.argv:
        threading.Timer(0.5, lambda: webbrowser.open(url)).start()
    try:
        srv.serve_forever()
    except KeyboardInterrupt:
        pass


if __name__ == "__main__":
    main()
