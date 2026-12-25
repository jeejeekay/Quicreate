"""
Recipe Studio save-back: writes recipe and loot table JSON into the Quicreate source (src/main/resources).

Where a save goes:
  * a recipe Quicreate already defines (its own or an override)  -> that same file
  * another mod's recipe                                          -> an override at the same path in Quicreate
  * a new recipe                                                  -> data/quicreate/recipes/<group>/<name>.json
Removing:
  * a recipe only Quicreate defines                               -> the file is deleted
  * another mod's recipe (or Quicreate's override of it)          -> {"type": …, "conditions": [{"type": "forge:false"}]}
Loot tables (kind "loot") follow the same rules, except:
  * a new table                                                   -> data/quicreate/loot_tables/<folder>/<name>.json
  * removing another mod's table                                  -> {"type": …, "pools": []} (loot tables can't
                                                                     use forge:false conditions in 1.20.1)
Every overwrite/delete is backed up to .studio-cache/backups/<time>/; the file's mtime is checked first so an
edit made outside the studio is never overwritten silently. Line endings of existing files are kept. Never runs git.
"""
import json
import os
import re
import shutil
import time
from pathlib import Path

REL_RE = re.compile(r"^data/[a-z0-9_.-]+/recipes/[a-z0-9_./-]+\.json$")
LOOT_RE = re.compile(r"^data/[a-z0-9_.-]+/loot_tables/[a-z0-9_./-]+\.json$")
FOLDER = {"recipe": "recipes", "loot": "loot_tables"}


def kind_of(rel):
    return "loot" if "/loot_tables/" in rel else "recipe"
BASE_NS = {"minecraft", "forge", "quicreate"}


class Conflict(Exception):
    def __init__(self, msg, current=None):
        super().__init__(msg)
        self.current = current


class Editor:
    def __init__(self, index, cache_dir, normalize):
        self.index = index
        self.cache = Path(cache_dir)
        self.normalize = normalize
        self.log_file = self.cache / "changes.json"
        try:
            self.changes = json.loads(self.log_file.read_text(encoding="utf-8"))
        except Exception:
            self.changes = []

    # ------------------------------------------------------------------ paths
    @property
    def res(self):
        return Path(self.index.cfg["repo"]) / "src" / "main" / "resources"

    def file(self, rel):
        if not (REL_RE.match(rel) or LOOT_RE.match(rel)) or ".." in rel:
            raise ValueError(f"not a recipe or loot table path: {rel}")
        return self.res / rel

    @staticmethod
    def rel_of(rid, kind="recipe"):
        ns, _, p = rid.partition(":")
        return f"data/{ns}/{FOLDER[kind]}/{p}.json"

    def raw(self, kind):
        return self.index.loot_raw if kind == "loot" else self.index.raw

    @staticmethod
    def mtime(f):
        try:
            return str(f.stat().st_mtime_ns)
        except OSError:
            return None

    def info(self, rid, kind="recipe"):
        """Where this recipe / loot table lives now and where an edit would be saved."""
        hit = self.raw(kind).get(rid)
        rel = self.rel_of(rid, kind)
        f = self.file(rel)
        in_src = f.exists()
        in_jar = rel in self.index.jar_paths
        what = "table" if kind == "loot" else "recipe"
        out = {"id": rid, "kind": kind, "rel": rel, "file": str(f), "inSrc": in_src, "inJar": in_jar,
               "mtime": self.mtime(f) if in_src else None}
        if hit:
            out["text"] = hit[2]
            out["src"] = hit[0].name
        if in_src:
            out["target"] = "Quicreate override (existing file)" if in_jar else "Quicreate file"
        elif in_jar:
            out["target"] = "new override in Quicreate (replaces " + (hit[0].name if hit else "the mod's") + f" {what})"
            if kind == "loot":
                out["jarText"] = self.jar_text(rel)
        else:
            out["target"] = "new Quicreate file"
        return out

    # ------------------------------------------------------------------ helpers
    def _backup(self, f, stamp):
        if not f.exists():
            return None
        dst = self.cache / "backups" / stamp / f.relative_to(self.res)
        dst.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(f, dst)
        return str(dst)

    def _write(self, f, obj, newline=None):
        if newline is None:
            newline = "\n"
            if f.exists():
                if b"\r\n" in f.read_bytes():
                    newline = "\r\n"
        text = json.dumps(obj, indent=2, ensure_ascii=False) + "\n"
        f.parent.mkdir(parents=True, exist_ok=True)
        tmp = f.with_suffix(".studio-tmp")
        with open(tmp, "w", encoding="utf-8", newline=newline) as fh:
            fh.write(text)
        os.replace(tmp, f)

    def _check(self, f, expected):
        if f.exists() and expected is not None and self.mtime(f) != str(expected):
            raise Conflict(f"{f.name} was changed outside the studio since you opened it",
                           f.read_text(encoding="utf-8", errors="replace"))
        if f.exists() and expected is None:
            raise Conflict(f"{f.name} already exists", f.read_text(encoding="utf-8", errors="replace"))

    def _log(self, entry):
        entry["time"] = time.strftime("%Y-%m-%d %H:%M:%S")
        self.changes.append(entry)
        self.cache.mkdir(parents=True, exist_ok=True)
        self.log_file.write_text(json.dumps(self.changes, indent=1), encoding="utf-8")

    def add_conditions(self, obj):
        """forge:mod_loaded for every item namespace outside Quicreate's mods.toml dependencies."""
        try:
            r = self.normalize(obj)
        except Exception:
            return obj, []
        ns = set()
        for s in r.get("in") or []:
            for o in (s or {}).get("o", []):
                if "i" in o:
                    ns.add(o["i"].split(":")[0])
        for st in r.get("steps") or []:
            for s in st.get("in") or []:
                for o in (s or {}).get("o", []):
                    if "i" in o:
                        ns.add(o["i"].split(":")[0])
        for o in r.get("out") or []:
            if "i" in o:
                ns.add(o["i"].split(":")[0])
        deps = self.index.quicreate_deps()
        need = sorted(n for n in ns if n not in BASE_NS and n not in deps)
        conds = [c for c in (obj.get("conditions") or []) if isinstance(c, dict)]
        have = {c.get("modid") for c in conds if c.get("type") == "forge:mod_loaded"}
        added = [n for n in need if n not in have]
        if added:
            conds = conds + [{"type": "forge:mod_loaded", "modid": n} for n in added]
            obj = {"conditions": conds, **{k: v for k, v in obj.items() if k != "conditions"}}
        return obj, added

    def jar_text(self, rel):
        """The text a jar gives for this path (what Quicreate's file overrides), if any."""
        for src in self.index.jar_sources():
            t = src.read_text(rel)
            if t is not None:
                return t
        return None

    # ------------------------------------------------------------------ actions
    def save(self, body):
        kind = body.get("kind") or "recipe"
        what = "loot table" if kind == "loot" else "recipe"
        obj = body["json"]
        if kind == "loot":
            if not isinstance(obj, dict) or not isinstance(obj.get("pools", []), list):
                raise ValueError("a loot table is a JSON object with a pools list")
        elif not isinstance(obj, dict) or not obj.get("type"):
            raise ValueError("recipe JSON needs a type")
        rid = body.get("id")
        if rid:
            rel = self.rel_of(rid, kind)
        else:
            group = re.sub(r"[^a-z0-9_/]", "_", (body.get("group") or "misc").lower()).strip("/") or "misc"
            group = re.sub(r"/+", "/", group)
            name = re.sub(r"[^a-z0-9_]", "_", (body.get("name") or "").lower()).strip("_")
            if not name:
                raise ValueError(f"a new {what} needs a name")
            rel = f"data/quicreate/{FOLDER[kind]}/{group}/{name}.json"
        f = self.file(rel)
        if rid:
            self._check(f, body.get("mtime"))
        elif f.exists():
            raise Conflict(f"a {what} named {rel} already exists; pick another name")
        added = []
        if kind == "recipe":
            obj, added = self.add_conditions(obj)
        stamp = time.strftime("%Y%m%d-%H%M%S")
        backup = self._backup(f, stamp)
        existed = f.exists()
        self._write(f, obj)
        prefix = f"data/quicreate/{FOLDER[kind]}/"
        self._log({"action": "modify" if existed else "create", "kind": kind, "rel": rel,
                   "id": rid or "quicreate:" + rel[len(prefix):-5], "backup": backup, "mtime": self.mtime(f)})
        return {"ok": True, "rel": rel, "file": str(f), "conditionsAdded": added}

    def remove(self, rid, expected, kind="recipe"):
        rel = self.rel_of(rid, kind)
        f = self.file(rel)
        if f.exists():
            self._check(f, expected)
        stamp = time.strftime("%Y%m%d-%H%M%S")
        backup = self._backup(f, stamp)
        if kind == "loot" and rel in self.index.jar_paths:
            typ = None
            try:
                typ = json.loads(self.jar_text(rel) or "{}").get("type")
            except Exception:
                pass
            self._write(f, {**({"type": typ} if typ else {}), "pools": []})
            self._log({"action": "disable", "kind": kind, "rel": rel, "id": rid, "backup": backup, "mtime": self.mtime(f)})
            return {"ok": True, "rel": rel, "how": "empty override (no pools)"}
        if rel in self.index.jar_paths:
            typ = "minecraft:crafting_shaped"
            try:
                hit = self.index.raw.get(rid)
                typ = json.loads(hit[2]).get("type", typ) if hit else typ
            except Exception:
                pass
            if typ == "forge:conditional":
                typ = "minecraft:crafting_shaped"
            self._write(f, {"type": typ, "conditions": [{"type": "forge:false"}]})
            self._log({"action": "disable", "kind": kind, "rel": rel, "id": rid, "backup": backup, "mtime": self.mtime(f)})
            return {"ok": True, "rel": rel, "how": "forge:false override"}
        if not f.exists():
            raise ValueError(f"{rid} is not in Quicreate or any jar")
        f.unlink()
        self._log({"action": "delete", "kind": kind, "rel": rel, "id": rid, "backup": backup})
        return {"ok": True, "rel": rel, "how": "deleted the Quicreate file"}

    def restore(self, rid, expected, kind="recipe"):
        """Delete Quicreate's override so the mod's own recipe / loot table loads again."""
        what = "loot table" if kind == "loot" else "recipe"
        rel = self.rel_of(rid, kind)
        f = self.file(rel)
        if not f.exists():
            raise ValueError(f"Quicreate has no file for this {what}")
        if rel not in self.index.jar_paths:
            raise ValueError(f"this {what} only exists in Quicreate; restoring would leave nothing")
        self._check(f, expected)
        stamp = time.strftime("%Y%m%d-%H%M%S")
        backup = self._backup(f, stamp)
        f.unlink()
        self._log({"action": "restore", "kind": kind, "rel": rel, "id": rid, "backup": backup})
        return {"ok": True, "rel": rel}

    def revert(self, n):
        c = self.changes[n]
        if c.get("reverted"):
            raise ValueError("already reverted")
        f = self.file(c["rel"])
        if c.get("mtime") and f.exists() and self.mtime(f) != c["mtime"]:
            raise Conflict(f"{f.name} changed after this save; revert the later change first or edit it by hand")
        if c.get("backup"):
            f.parent.mkdir(parents=True, exist_ok=True)
            shutil.copy2(c["backup"], f)
        elif f.exists():
            f.unlink()
        c["reverted"] = time.strftime("%Y-%m-%d %H:%M:%S")
        self.log_file.write_text(json.dumps(self.changes, indent=1), encoding="utf-8")
        return {"ok": True, "rel": c["rel"]}

    def list(self):
        out = []
        for i, c in enumerate(self.changes):
            f = self.file(c["rel"])
            out.append({**c, "n": i, "exists": f.exists()})
        return out

    # ------------------------------------------------------------------ test world
    def worlds(self):
        saves = Path(self.index.cfg["instance"]) / "saves"
        if not saves.exists():
            return []
        ws = [p for p in saves.iterdir() if (p / "level.dat").exists()]
        ws.sort(key=lambda p: p.stat().st_mtime, reverse=True)
        return [p.name for p in ws]

    def sync_world(self, world):
        saves = Path(self.index.cfg["instance"]) / "saves"
        w = (saves / world).resolve()
        if saves.resolve() not in w.parents or not (w / "level.dat").exists():
            raise ValueError("unknown world")
        dp = w / "datapacks" / "quicreate-studio"
        if dp.exists():
            shutil.rmtree(dp)
        (dp / "data").mkdir(parents=True)
        (dp / "pack.mcmeta").write_text(json.dumps({"pack": {"pack_format": 15,
                                                             "description": "Quicreate Recipe Studio: unbuilt recipe and loot changes"}}),
                                        encoding="utf-8")
        latest = {}
        for c in self.changes:
            if not c.get("reverted"):
                latest[c["rel"]] = c
        n = 0
        for rel in latest:
            f = self.file(rel)
            dst = dp / rel
            dst.parent.mkdir(parents=True, exist_ok=True)
            if f.exists():
                shutil.copy2(f, dst)
            elif latest[rel]["action"] == "restore":
                # the installed Quicreate jar still overrides it: put the mod's own version back on top
                text = self.jar_text(rel)
                if text is not None:
                    dst.write_text(text, encoding="utf-8")
                else:
                    dst.unlink(missing_ok=True)
                    continue
            elif kind_of(rel) == "loot":  # deleted from Quicreate: the installed jar still has it until the next build
                dst.write_text(json.dumps({"pools": []}), encoding="utf-8")
            else:
                dst.write_text(json.dumps({"type": "minecraft:crafting_shaped",
                                           "conditions": [{"type": "forge:false"}]}), encoding="utf-8")
            n += 1
        return {"ok": True, "files": n, "path": str(dp)}

    def unsync_world(self, world):
        saves = Path(self.index.cfg["instance"]) / "saves"
        dp = (saves / world / "datapacks" / "quicreate-studio")
        if dp.exists():
            shutil.rmtree(dp)
        return {"ok": True}
