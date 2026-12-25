"""
CraftTweaker -> Quicreate JSON migration (Recipe Studio).

    py studio.py --migrate-ct          preview only: writes .studio-cache/migration/ + REPORT.md
    py studio.py --migrate-ct --zip    also writes quicreate-update.zip in the repo root
                                       (apply it with update-and-build.ps1)

What it writes (all under src/main/resources):
  * CT add that replaces exactly one removed recipe of the same kind for the same item
      -> written AT the removed recipe's path, so it overwrites it (no separate removal needed).
  * every other CT add
      -> data/quicreate/recipes/<group>/<name>.json, a clearly named new file
         (<group> = spawn_eggs, or the output item's mod).
  * every other recipe a CT remove hits
      -> a forge:false override at that recipe's exact path.
  Items from mods outside Quicreate's mods.toml dependencies get forge:mod_loaded conditions.

Verification: the pack is re-indexed with the preview overlaid and CraftTweaker switched off;
the effective recipe set must match the current one (ignoring recipe ids).
"""
import json
import re
import shutil
import zipfile
from collections import Counter, defaultdict
from pathlib import Path

CRAFTING = {"minecraft:crafting_shaped", "minecraft:crafting_shapeless"}
COOKING = {"minecraft:smelting", "minecraft:blasting", "minecraft:smoking", "minecraft:campfire_cooking"}
BASE_NS = {"minecraft", "forge", "quicreate"}


def family(t):
    if t in CRAFTING:
        return "crafting"
    return t


# ----------------------------------------------------------------------------- JSON emission

def ing_json(slot):
    opts = []
    for o in slot["o"]:
        if "i" in o:
            opts.append({"item": o["i"]})
        elif "t" in o:
            opts.append({"tag": o["t"]})
    return opts[0] if len(opts) == 1 else opts


def result_json(st):
    d = {"item": st["i"]}
    if st.get("n", 1) != 1:
        d["count"] = st["n"]
    return d


def trim_grid(r):
    w, h = r["w"], r["h"]
    cells = [r["in"][y * w:(y + 1) * w] for y in range(h)]
    rows = [i for i in range(h) if any(cells[i])]
    cols = [j for j in range(w) if any(cells[i][j] for i in range(h))]
    if not rows:
        return [], 0, 0
    y0, y1, x0, x1 = rows[0], rows[-1], cols[0], cols[-1]
    out = [cells[y][x0:x1 + 1] for y in range(y0, y1 + 1)]
    return out, x1 - x0 + 1, y1 - y0 + 1


def recipe_json(r):
    t = r["type"]
    if not r["out"] or "i" not in r["out"][0]:
        raise ValueError("output not understood")
    if not any(r["in"]):
        raise ValueError("inputs not understood")
    if t == "minecraft:crafting_shaped":
        grid, w, h = trim_grid(r)
        keys, pattern = {}, []
        sig2key = {}
        letters = iter("ABCDEFGHIJKLMNOPQRSTUVWXYZ")
        for row in grid:
            line = ""
            for s in row:
                if not s:
                    line += " "
                    continue
                sig = json.dumps(s["o"], sort_keys=True)
                if sig not in sig2key:
                    k = next(letters)
                    sig2key[sig] = k
                    keys[k] = ing_json(s)
                line += sig2key[sig]
            pattern.append(line)
        return {"type": t, "category": "misc", "pattern": pattern, "key": keys,
                "result": result_json(r["out"][0])}
    if t == "minecraft:crafting_shapeless":
        return {"type": t, "category": "misc", "ingredients": [ing_json(s) for s in r["in"] if s],
                "result": result_json(r["out"][0])}
    if t in COOKING:
        out = r["out"][0]
        d = {"type": t, "category": "misc", "ingredient": ing_json(r["in"][0]),
             "result": out["i"] if out.get("n", 1) == 1 else result_json(out)}
        if "xp" in r["meta"]:
            d["experience"] = r["meta"]["xp"]
        if "time" in r["meta"]:
            d["cookingtime"] = r["meta"]["time"]
        return d
    if t == "minecraft:stonecutting":
        out = r["out"][0]
        d = {"type": t, "ingredient": ing_json(r["in"][0]), "result": out["i"]}
        if out.get("n", 1) != 1:
            d["count"] = out["n"]
        return d
    raise ValueError(f"no JSON writer for {t}")


def namespaces(r):
    ns = set()
    for s in r["in"]:
        if s:
            for o in s["o"]:
                if "i" in o:
                    ns.add(o["i"].split(":")[0])
    for o in r["out"]:
        if "i" in o:
            ns.add(o["i"].split(":")[0])
    return ns


def with_conditions(d, r, deps):
    need = sorted(n for n in namespaces(r) if n not in BASE_NS and n not in deps)
    if need:
        conds = [{"type": "forge:mod_loaded", "modid": n} for n in need]
        d = {"conditions": conds, **d}
    return d, need


# ----------------------------------------------------------------------------- signatures

def canon_slot(s):
    if not s:
        return None
    return (tuple(sorted(json.dumps(o, sort_keys=True) for o in s["o"])), s.get("n", 1), s.get("a"))


def signature(r):
    t = r["type"]
    if r.get("lay") == "grid" and not r.get("shapeless"):
        grid, w, h = trim_grid(r)
        ins = tuple(tuple(canon_slot(s) for s in row) for row in grid)
    elif r.get("lay") == "grid":
        ins = tuple(sorted(json.dumps(canon_slot(s)) for s in r["in"] if s))
    else:
        ins = tuple(json.dumps(canon_slot(s)) for s in r["in"] if s)
    outs = tuple(json.dumps({k: v for k, v in sorted(o.items())}) for o in r["out"])
    meta = tuple(sorted((k, v) for k, v in (r.get("meta") or {}).items() if k in ("time", "xp")))
    return (t, ins, outs, meta)


# ----------------------------------------------------------------------------- naming

def clear_name(op_id, out_id, taken):
    ct_name = op_id.split(":", 1)[1]
    ons, opath = out_id.split(":", 1)
    opath_flat = opath.replace("/", "_")
    group = "spawn_eggs" if opath.endswith("_spawn_egg") else ons
    if opath_flat in ct_name:
        name = ct_name
    elif "_from_" in ct_name:
        name = f"{opath_flat}_from_{ct_name.split('_from_', 1)[1]}"
    else:
        name = opath_flat
    name = re.sub(r"[^a-z0-9_]", "_", name.lower())
    path = f"data/quicreate/recipes/{group}/{name}.json"
    n = 2
    while path in taken:
        path = f"data/quicreate/recipes/{group}/{name}_{n}.json"
        n += 1
    return path


# ----------------------------------------------------------------------------- main

def main(cfg, index_cls, dir_source_cls, cache_dir, write_zip=False):
    DirSource, CACHE = dir_source_cls, cache_dir

    repo = Path(cfg["repo"])
    res = repo / "src" / "main" / "resources"
    print("[migrate] indexing the pack as it is now...")
    before = index_cls(cfg)
    before.build()
    deps = before.quicreate_deps()
    existing = set()
    if res.exists():
        for p in res.rglob("*.json"):
            existing.add(p.relative_to(res).as_posix())

    adds = [op for op, _ in before.ct_detail if op["op"] == "add"]
    removes = [(op, hits) for op, hits in before.ct_detail if op["op"] != "add"]

    # recipe ids removed by CT (in order), with their raw source
    removed = {}
    for op, hits in removes:
        for rid in hits:
            src, path, _text = before.raw[rid]
            removed[rid] = {"op": op, "path": path, "quicreate": isinstance(src, DirSource),
                            "src": src.name}
    # the removed recipe objects (from the payload of removed entries)
    removed_r = {}
    # the removed recipes as they were before CraftTweaker ran
    noct = index_cls(cfg, use_ct=False)
    noct.build()
    for rid in removed:
        removed_r[rid] = noct.recipes.get(rid)

    # pair: one add + one removed recipe of the same family for the same single output
    by_out_adds = defaultdict(list)
    for op in adds:
        r = op["recipe"]
        if len(r["out"]) == 1 and "i" in r["out"][0]:
            by_out_adds[(r["out"][0]["i"], family(r["type"]))].append(op)
    by_out_removed = defaultdict(list)
    for rid, info in removed.items():
        r = removed_r.get(rid)
        if not r or info["quicreate"]:
            continue
        for o in r["out"]:
            if "i" in o:
                by_out_removed[(o["i"], family(r["type"]))].append(rid)
    paired = {}  # add id -> removed rid
    for key, ops in by_out_adds.items():
        rids = by_out_removed.get(key, [])
        if len(ops) == 1 and len(rids) == 1 and rids[0] not in paired.values():
            paired[ops[0]["id"]] = rids[0]

    files = {}           # resources-relative path -> json
    ref_files = {}       # resources-relative path -> bytes (existing files with updated recipe ids)
    report = {"overwrite": [], "new": [], "remove": [], "conflict": [], "noop": [], "conditional": [],
              "skipped": []}
    taken = set(existing)
    idmap = {}           # crafttweaker:<name> -> new recipe id
    for op in adds:
        r = op["recipe"]
        try:
            d = recipe_json(r)
        except ValueError as e:
            report["skipped"].append((op, str(e)))
            continue
        d, need = with_conditions(d, r, deps)
        if op["id"] in paired:
            rid = paired[op["id"]]
            path = removed[rid]["path"]
            files[path] = d
            report["overwrite"].append((op, rid, path))
            idmap[op["id"]] = rid
        else:
            path = clear_name(op["id"], r["out"][0]["i"], taken)
            taken.add(path)
            files[path] = d
            report["new"].append((op, path))
            idmap[op["id"]] = "quicreate:" + path[len("data/quicreate/recipes/"):-len(".json")]
        if need:
            report["conditional"].append((path, need))
    for rid, info in removed.items():
        if rid in paired.values():
            continue
        if info["quicreate"]:
            report["conflict"].append((rid, info))
            continue
        r = removed_r.get(rid)
        typ = r["type"] if r else "minecraft:crafting_shaped"
        files[info["path"]] = {"type": typ, "conditions": [{"type": "forge:false"}]}
        report["remove"].append((rid, info))
    for op, hits in removes:
        if not hits:
            report["noop"].append(op)

    # other Quicreate files that name a crafttweaker:<id> (guide book pages, advancements...)
    report["refs"] = []
    if idmap and res.exists():
        pat = re.compile(r"crafttweaker:[a-z0-9_./-]+")
        for p in res.rglob("*"):
            if not p.is_file() or p.suffix not in (".json", ".md", ".txt", ".mcfunction", ".snbt"):
                continue
            rel = p.relative_to(res).as_posix()
            raw = p.read_bytes()
            text = raw.decode("utf-8", "replace")
            if "crafttweaker:" not in text:
                continue
            found = sorted(set(pat.findall(text)))
            unknown = [x for x in found if x not in idmap]
            new = pat.sub(lambda m: idmap.get(m.group(0), m.group(0)), text)
            if new != text:
                ref_files[rel] = new.encode("utf-8")
            report["refs"].append((rel, [f"{x} → {idmap[x]}" for x in found if x in idmap], unknown))

    # write preview
    out = CACHE / "migration"
    if out.exists():
        shutil.rmtree(out)
    pres = out / "src" / "main" / "resources"
    for rel, d in files.items():
        f = pres / rel
        f.parent.mkdir(parents=True, exist_ok=True)
        f.write_text(json.dumps(d, indent=2) + "\n", encoding="utf-8")
    for rel, b in ref_files.items():
        f = pres / rel
        f.parent.mkdir(parents=True, exist_ok=True)
        f.write_bytes(b)

    # verify: preview overlaid, CraftTweaker off
    print("[migrate] re-indexing with the preview and without CraftTweaker...")
    after = index_cls(cfg, extra_res=str(pres), use_ct=False)
    after.build()
    sb = Counter(signature(r) for r in before.recipes.values())
    sa = Counter(signature(r) for r in after.recipes.values())
    only_before = sb - sa
    only_after = sa - sb
    ok = not only_before and not only_after

    def show_sig(sig):
        t, ins, outs, _ = sig
        return f"{t}: {', '.join(outs)}"

    lines = ["# CraftTweaker → Quicreate migration preview", ""]
    lines.append(f"**Verification: {'PASS' if ok else 'FAIL'}**: effective recipes before {sum(sb.values())}, "
                 f"after {sum(sa.values())}; only before {sum(only_before.values())}, only after {sum(only_after.values())}.")
    lines.append("")
    lines.append(f"- CT statements: {len(before.ct_detail)} ({len(adds)} adds, {len(removes)} removes)")
    lines.append(f"- Adds written over the recipe they replace: {len(report['overwrite'])}")
    lines.append(f"- Adds written as new, clearly named files: {len(report['new'])}")
    lines.append(f"- forge:false removal overrides: {len(report['remove'])}")
    lines.append(f"- Removes that already did nothing (dropped): {len(report['noop'])}")
    lines.append(f"- Conflicts (CT removes a recipe Quicreate itself defines; left alone): {len(report['conflict'])}")
    lines.append(f"- Skipped adds: {len(report['skipped'])}")
    lines.append(f"- Files with forge:mod_loaded conditions: {len(report['conditional'])}")
    lines.append(f"- Existing files naming crafttweaker: recipe ids (rewritten): {len(ref_files)}")
    if not ok:
        lines += ["", "## Differences", ""]
        for sig, n in only_before.items():
            lines.append(f"- only BEFORE ×{n}: {show_sig(sig)}")
        for sig, n in only_after.items():
            lines.append(f"- only AFTER ×{n}: {show_sig(sig)}")
    lines += ["", "## Overwrites (add replaces the removed recipe at its path)", ""]
    for op, rid, path in report["overwrite"]:
        lines.append(f"- `{path}` ← {op['file']} (replaces `{rid}`)")
    lines += ["", "## New files", ""]
    for op, path in report["new"]:
        lines.append(f"- `{path}` ← {op['file']}")
    lines += ["", "## Removal overrides (forge:false)", ""]
    for rid, info in report["remove"]:
        lines.append(f"- `{info['path']}` ← {info['op']['file']} ({info['src']})")
    if report["noop"]:
        lines += ["", "## Removes that did nothing (not migrated)", ""]
        for op in report["noop"]:
            lines.append(f"- {op['file']}: {op['op']} {op.get('item') or op.get('ids') or op.get('mod')}")
    if report["conflict"]:
        lines += ["", "## Conflicts (need Jake)", ""]
        for rid, info in report["conflict"]:
            lines.append(f"- `{rid}` is defined by Quicreate at `{info['path']}` and removed by {info['op']['file']}")
    if report["skipped"]:
        lines += ["", "## Skipped", ""]
        for op, why in report["skipped"]:
            lines.append(f"- {op['file']}:{op['line']}: {why}")
    if report["refs"]:
        lines += ["", "## Files that named CraftTweaker recipe ids (updated copies included)", ""]
        for rel, changed, unknown in report["refs"]:
            lines.append(f"- `{rel}`: {'; '.join(changed) or 'no known ids'}"
                         + (f"; UNKNOWN (not in scripts): {', '.join(unknown)}" if unknown else ""))
    if report["conditional"]:
        lines += ["", "## Conditional files (mods outside Quicreate's deps)", ""]
        for path, need in report["conditional"]:
            lines.append(f"- `{path}`: {', '.join(need)}")
    # mods that hard-require CraftTweaker
    need_ct = []
    mods_dir = Path(cfg["instance"]) / "mods"
    for j in sorted(mods_dir.glob("*.jar")):
        try:
            with zipfile.ZipFile(j) as z:
                t = z.read("META-INF/mods.toml").decode("utf-8", "replace")
        except Exception:
            continue
        for block in re.split(r"\[\[\s*dependencies\.", t)[1:]:
            if re.search(r'modId\s*=\s*"crafttweaker"', block) and re.search(r"mandatory\s*=\s*true", block):
                need_ct.append(j.name)
    lines += ["", f"Mods that require CraftTweaker: {', '.join(need_ct) if need_ct else 'none'}"]
    (out / "REPORT.md").write_text("\n".join(lines) + "\n", encoding="utf-8")
    print("\n".join(lines[:14]))
    print(f"[migrate] preview + REPORT.md in {out}")

    if write_zip:
        if not ok:
            print("[migrate] verification failed: no zip written")
            return
        zp = repo / "quicreate-update.zip"
        if zp.exists():
            print(f"[migrate] {zp} already exists (an update is pending): not overwritten")
            return
        with zipfile.ZipFile(zp, "w", zipfile.ZIP_DEFLATED) as z:
            for rel in sorted(set(files) | set(ref_files)):
                z.write(pres / rel, f"src/main/resources/{rel}")
        print(f"[migrate] wrote {zp} ({len(files)} recipe files, {len(ref_files)} updated references)")
