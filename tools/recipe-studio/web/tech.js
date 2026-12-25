/* Recipe Studio stage 3: materials, tech ages, filters, tech tree, ages editor.
   Everything is computed in the browser from the index + ages.json, so edits re-run instantly. */
"use strict";

const Tech = (() => {
  const T = {
    cfg: null,                // ages.json
    mats: [],                 // [{name, items:Set, auto, bit}]
    matOf: new Map(),         // item -> BigInt mask of material groups
    age: new Map(),           // item -> age index (Infinity = can't be made)
    why: new Map(),           // item -> {kind, ...}
    needs: new Map(),         // item -> BigInt (required materials)
    canuse: new Map(),        // item -> BigInt (materials some route uses)
    jumps: new Set(),
    filter: { mode: "any", age: 0, jumps: false, mats: new Map(), anyOf: false, colour: true, cmode: "any", ctier: 0 },
    circ: [],                 // ordered circuit tiers [{id, name, color, items:Set, bit}]
    saveTimer: null,
  };
  const SKC = new WeakMap();
  const sk = s => { let v = SKC.get(s); if (!v) { v = slotKeys(s); SKC.set(s, v); } return v; };
  const KINDS = ["ingots", "nuggets", "storage_blocks", "raw_materials", "ores", "plates", "dusts", "gems", "rods",
    "gears", "wires", "sheets"];
  const DEFAULT = {
    v: 1,
    ages: [
      { id: "andesite", name: "Andesite", color: "#a4a7a2", materials: [] },
      { id: "iron_copper", name: "Iron + Copper", color: "#d77a52", materials: ["iron", "copper"] },
      { id: "zinc", name: "Zinc", color: "#8fc9b0", materials: ["zinc"] },
      { id: "gold", name: "Gold", color: "#e8c33a", materials: ["gold"] },
      { id: "moon", name: "Moon", planet: "moon", color: "#c9cbe0", materials: ["desh"] },
      { id: "mars", name: "Mars", planet: "mars", color: "#e0704a", materials: ["ostrum"] },
      { id: "venus", name: "Venus", planet: "venus", color: "#e0b84a", materials: ["calorite"] },
      { id: "mercury", name: "Mercury", planet: "mercury", color: "#b48be0", materials: [] },
      { id: "glacio", name: "Glacio", planet: "glacio", color: "#7fd0e8", materials: [] },
    ],
    pins: {},
    materials: {},     // custom: name -> [item ids] (added to the auto group of the same name)
  };

  // ------------------------------------------------------------------ config
  async function loadCfg() {
    let c = {};
    try { c = await fetch("/api/ages").then(r => r.json()); } catch (e) { /* default */ }
    if (!c || !c.ages) c = JSON.parse(JSON.stringify(DEFAULT));
    c.pins = c.pins || {}; c.materials = c.materials || {};
    T.cfg = c;
  }
  function save() {
    clearTimeout(T.saveTimer);
    T.saveTimer = setTimeout(() => fetch("/api/ages", { method: "POST", body: JSON.stringify(T.cfg, null, 2) }), 400);
  }
  function changed() { save(); compute(); renderGrid(); route(); }
  const ages = () => T.cfg.ages;
  const ageName = i => i === Infinity || i == null ? "Can't be made" : (ages()[i] ? ages()[i].name : "?");
  const ageColor = i => i === Infinity || i == null ? "#6b5f55" : (ages()[i] ? ages()[i].color : "#888");

  // ------------------------------------------------------------------ materials
  function buildMaterials() {
    const groups = new Map();
    const add = (name, k) => { if (!groups.has(name)) groups.set(name, new Set()); groups.get(name).add(k); };
    for (const [tag, list] of Object.entries(S.d.tags)) {
      const m = tag.match(/^[^:]+:([a-z_]+)\/([a-z0-9_]+)$/);
      if (!m || !KINDS.includes(m[1])) continue;
      const name = m[2].replace(/^raw_/, "");
      for (const k of list) add(name, k);
    }
    for (const k of Object.keys(S.d.items)) {
      const m = k.match(/:crushed_raw_([a-z0-9_]+)$/);
      if (m) add(m[1], k);
    }
    for (const [name, list] of Object.entries(T.cfg.materials)) for (const k of list) add(name, k);
    for (const a of ages()) for (const m of a.materials) if (!groups.has(m)) groups.set(m, new Set());
    // keep groups with at least 2 items, or ones an age or custom entry names
    const named = new Set([...ages().flatMap(a => a.materials), ...Object.keys(T.cfg.materials)]);
    T.mats = [...groups.entries()].filter(([n, s]) => s.size >= 2 || named.has(n))
      .sort((a, b) => a[0] < b[0] ? -1 : 1)
      .map(([name, items], i) => ({ name, items, bit: 1n << BigInt(i), auto: !T.cfg.materials[name] }));
    T.matOf = new Map();
    for (const m of T.mats) for (const k of m.items) T.matOf.set(k, (T.matOf.get(k) || 0n) | m.bit);
  }
  const matByName = n => T.mats.find(m => m.name === n);
  function maskNames(mask) {
    const out = [];
    for (const m of T.mats) if (mask & m.bit) out.push(m.name);
    return out;
  }

  // ------------------------------------------------------------------ compute
  function usesOwn(k, ri) {
    // a recipe that makes a material item from the same material (block -> ingots, nuggets -> ingot)
    const own = T.matOf.get(k) || 0n;
    if (!own) return false;
    for (const s of S.d.recipes[ri].in) if (s) for (const o of sk(s)) if ((T.matOf.get(o) || 0n) & own) return true;
    return false;
  }
  function recipesFor(k) { return S.byOut.get(k) || []; }
  function compute() {
    if (!S.d || !T.cfg) return;
    buildMaterials();
    const A = ages();
    // floors: material ages and pins
    const matAge = new Map();
    A.forEach((a, i) => { for (const m of a.materials) { const g = matByName(m); if (g && !matAge.has(g.name)) matAge.set(g.name, i); } });
    const pinAge = new Map();
    for (const [k, id] of Object.entries(T.cfg.pins)) { const i = A.findIndex(a => a.id === id); if (i >= 0) pinAge.set(k, i); }
    // planet sources (worldgen + planet chest loot)
    const src = new Map();
    const setSrc = (k, i, what) => { if (!src.has(k) || src.get(k).i > i) src.set(k, { i, what }); };
    A.forEach((a, i) => {
      if (!a.planet) return;
      const w = (S.d.worldgen || {})[a.planet];
      if (w) for (const k of [...w.drops, ...w.blocks, ...w.stone]) if (S.d.items[k]) setSrc(k, i, `found on ${a.name}`);
      for (const [tid, t] of Object.entries(S.d.loot)) {
        if (!new RegExp(`[/_:]${a.planet}([/_]|$)`).test(tid)) continue;
        for (const p of t.pools) for (const e of p.e) if (e.k === "item" && e.id) setSrc(e.id, i, `loot ${tid}`);
      }
    });
    const keys = Object.keys(S.d.items).concat(Object.keys(S.d.fluids).map(f => "fluid:" + f));
    const floor = new Map(), floorWhy = new Map();
    for (const k of keys) {
      let f = 0, why = null;
      const mask = T.matOf.get(k) || 0n;
      if (mask) for (const n of maskNames(mask)) { const i = matAge.get(n); if (i != null && i > f) { f = i; why = { kind: "material", mat: n }; } }
      if (pinAge.has(k) && pinAge.get(k) >= f) { f = pinAge.get(k); why = { kind: "pin" }; }
      floor.set(k, f); if (why) floorWhy.set(k, why);
    }
    // age = max(floor, min(source, best route)); routes = max over slots of min over options
    // items in a material group locked to an age are available from that age (raw copper, desh ore…)
    const lockedMask = T.mats.filter(m => matAge.has(m.name)).reduce((a, m) => a | m.bit, 0n);
    const locked = k => !!((T.matOf.get(k) || 0n) & lockedMask);
    T.locked = locked;
    const age = new Map(), why = new Map(), recs = new Map();
    for (const k of keys) {
      const rs = recipesFor(k); recs.set(k, rs);
      const s = src.get(k);
      let base = s ? s.i : locked(k) ? floor.get(k) : (rs.length ? Infinity : 0);
      let w = s ? { kind: "source", what: s.what } : locked(k) ? null : rs.length ? null : { kind: "base" };
      // a pin also says "players get this item in that age" (boss drops, code-placed ores…)
      if (pinAge.has(k) && pinAge.get(k) < base) { base = pinAge.get(k); w = { kind: "pin" }; }
      age.set(k, Math.max(floor.get(k), base));
      why.set(k, w);
    }
    const slotAge = s => { let best = Infinity, bk = null; for (const o of sk(s)) { const a = age.get(o) ?? 0; if (a < best) { best = a; bk = o; } } return [best, bk]; };
    for (let pass = 0; pass < 80; pass++) {
      let changedAny = false;
      for (const k of keys) {
        for (const ri of recs.get(k)) {
          const r = S.d.recipes[ri];
          let worst = 0, wk = null;
          for (const s of r.in) { if (!s) continue; const [a, ok] = slotAge(s); if (a > worst) { worst = a; wk = ok; } if (worst === Infinity) break; }
          const cand = Math.max(floor.get(k), worst);
          if (cand < age.get(k)) { age.set(k, cand); why.set(k, { kind: "route", r: ri, via: wk }); changedAny = true; }
        }
      }
      if (!changedAny) break;
    }
    for (const k of keys) {
      const fw = floorWhy.get(k);
      if (fw && age.get(k) === floor.get(k) && age.get(k) > 0) why.set(k, { ...fw, then: why.get(k) });
    }
    T.age = age; T.why = why;
    // jumps: pinned items whose own route lands in a different age than the pin
    T.jumps = new Set();
    for (const [k, p] of pinAge) {
      const w = why.get(k); let natural = 0;
      const nw = w && w.then ? w.then : w;
      if (nw && nw.kind === "route") {
        const r = S.d.recipes[nw.r]; natural = 0;
        for (const s of r.in) if (s) natural = Math.max(natural, slotAge(s)[0]);
      } else if (nw && nw.kind === "source") natural = src.get(k).i;
      if (natural !== p) T.jumps.add(k);
    }
    // circuit tiers: each kind is a group of its own, ordered; added before requires/can-use so they flow down
    ensureCircuits(age);
    let nextBit = BigInt(T.mats.length);
    T.circ = T.cfg.circuits.map(c => {
      const g = { name: "circuit:" + c.id, items: new Set(c.items.filter(k => S.d.items[k])), bit: 1n << nextBit++, circuit: true, auto: false };
      T.mats.push(g);
      for (const k of g.items) T.matOf.set(k, (T.matOf.get(k) || 0n) | g.bit);
      return { ...c, bit: g.bit };
    });

    // requires / can use (bitmasks)
    // needs(X): materials every route uses (null = no route completes yet); can(X): materials some route uses
    const needs = new Map(), can = new Map();
    for (const k of keys) {
      const own = T.matOf.get(k) || 0n;
      can.set(k, own);
      needs.set(k, src.has(k) || locked(k) || pinAge.has(k) || !recs.get(k).length ? own : null);
    }
    const nOf = o => needs.has(o) ? needs.get(o) : (T.matOf.get(o) || 0n);
    for (let pass = 0; pass < 60; pass++) {
      let ch = false;
      for (const k of keys) {
        const rs = recs.get(k);
        if (!rs.length) continue;
        const own = T.matOf.get(k) || 0n;
        let acc = src.has(k) || locked(k) || pinAge.has(k) ? 0n : null, cAcc = own;
        for (const ri of rs) {
          // "can use" only follows recipes where k is the main, guaranteed output (not a byproduct)
          const o0 = S.d.recipes[ri].out[0];
          const own2 = usesOwn(k, ri) || !o0 || (o0.i || "fluid:" + o0.f) !== k || (o0.p != null && o0.p < 1);
          let rn = 0n, ready = true;
          for (const s of S.d.recipes[ri].in) {
            if (!s) continue;
            let sn = null;
            for (const o of sk(s)) {
              if (!own && !own2) cAcc |= can.get(o) || T.matOf.get(o) || 0n;
              const on = nOf(o);
              if (on !== null) sn = sn === null ? on : (sn & on);
            }
            if (sn === null) ready = false; else rn |= sn;
          }
          if (ready) acc = acc === null ? rn : (acc & rn);
        }
        const nv = acc === null ? null : (own | acc);
        if (nv !== needs.get(k)) { needs.set(k, nv); ch = true; }
        if (cAcc !== can.get(k)) { can.set(k, cAcc); ch = true; }
      }
      if (!ch) break;
    }
    T.needs = needs; T.canuse = can; T.recs = recs; T.src = src; T.floor = floor;
    if (T.cfg.circuitsAutoOrder) {
      // default order: a circuit built from another circuit comes after it; then by age; then tag order
      const deps = c => { const m = c.items.reduce((a, k) => a | (needs.get(k) || 0n), 0n); return T.circ.filter(o => o !== c && (m & o.bit)).length; };
      const ageOfC = c => Math.min(...c.items.map(k => { const a = age.get(k); return a == null || a === Infinity ? 999 : a; }));
      const idx = new Map(T.circ.map((c, i) => [c.id, i]));
      T.circ.sort((a, b) => deps(a) - deps(b) || ageOfC(a) - ageOfC(b) || idx.get(a.id) - idx.get(b.id));
      const byId = new Map(T.cfg.circuits.map(c => [c.id, c]));
      T.cfg.circuits = T.circ.map(c => byId.get(c.id));
      delete T.cfg.circuitsAutoOrder;
      save();
    }
  }

  // ------------------------------------------------------------------ circuit tiers
  const CIRC_COLORS = ["#c98a5a", "#4fc28a", "#a77de0", "#d6b35a", "#6ab0e0", "#e06a8a", "#9ad04a"];
  function ensureCircuits(age) {
    if (Array.isArray(T.cfg.circuits)) return;
    const tag = (S.d.tags["quicreate:circuits"] || []).slice();
    const order = new Map(tag.map((k, i) => [k, i]));
    const ageOf = k => { const a = age.get(k); return a == null || a === Infinity ? 999 : a; };
    tag.sort((a, b) => ageOf(a) - ageOf(b) || order.get(a) - order.get(b));
    T.cfg.circuits = tag.map((k, i) => ({ id: k.split(":")[1], name: nameOf(k), color: CIRC_COLORS[i % CIRC_COLORS.length], items: [k] }));
    T.cfg.circuitsAutoOrder = true; // ordered by dependencies once requires/can-use are known (see compute)
    save();
  }
  function circTier(mask) {
    let t = -1;
    if (mask) T.circ.forEach((c, i) => { if (mask & c.bit) t = i; });
    return t;
  }
  const needTier = k => circTier(T.needs.get(k) || 0n);
  const canTier = k => circTier(T.canuse.get(k) || 0n);
  function circBadge(i, prefix) {
    if (i < 0) return h("span", { class: "muted" }, "no circuit");
    const c = T.circ[i];
    return h("span", { class: "circbadge", style: `border-color:${c.color};color:${c.color}` }, (prefix || "") + c.name);
  }

  // ------------------------------------------------------------------ grid filters
  function pass(k) {
    const f = T.filter;
    const a = T.age.get(k);
    if (f.mode === "only" && a !== f.age) return false;
    if (f.mode === "upto" && !(a <= f.age)) return false;
    if (f.mode === "never" && a !== Infinity) return false;
    if (f.jumps && !T.jumps.has(k)) return false;
    if (f.cmode !== "any") {
      const t = needTier(k);
      if (f.cmode === "none" && t !== -1) return false;
      if (f.cmode === "only" && t !== f.ctier) return false;
      if (f.cmode === "upto" && t > f.ctier) return false;
      if (f.cmode === "some" && t === -1) return false;
    }
    if (f.mats.size) {
      const need = T.needs.get(k) || 0n, can = T.canuse.get(k) || 0n;
      const reqs = [];
      for (const [name, st] of f.mats) {
        const m = matByName(name); if (!m) continue;
        if (st === "req") reqs.push(!!(need & m.bit));
        else if (st === "can" && !(can & m.bit)) return false;
        else if (st === "not" && (can & m.bit)) return false;
      }
      if (reqs.length && !(f.anyOf ? reqs.some(Boolean) : reqs.every(Boolean))) return false;
    }
    return true;
  }
  function active() { const f = T.filter; return f.mode !== "any" || f.jumps || f.mats.size > 0 || f.cmode !== "any"; }
  function decorateCell(cell, k) {
    if (!T.filter.colour || !T.age.has(k)) return;
    cell.style.boxShadow = `inset 0 -3px 0 ${ageColor(T.age.get(k))}`;
  }
  function filterBar() {
    const bar = $("#techFilters"); bar.innerHTML = "";
    const f = T.filter;
    const mode = h("select", { class: "tsel", onchange: () => { f.mode = mode.value; ageSel.disabled = !["only", "upto"].includes(f.mode); renderGrid(); } },
      h("option", { value: "any" }, "Any age"), h("option", { value: "only" }, "Only age"), h("option", { value: "upto" }, "Up to age"),
      h("option", { value: "never" }, "Can't be made"));
    mode.value = f.mode;
    const ageSel = h("select", { class: "tsel", onchange: () => { f.age = +ageSel.value; renderGrid(); } },
      ages().map((a, i) => h("option", { value: i }, a.name)));
    ageSel.value = f.age; ageSel.disabled = !["only", "upto"].includes(f.mode);
    const jumps = h("label", { class: "chk", title: "Pinned items whose recipe lands in a different age" },
      h("input", { type: "checkbox", checked: f.jumps || null, onchange: e => { f.jumps = e.target.checked; renderGrid(); } }), " jumps");
    const colour = h("label", { class: "chk", title: "Colour strip under each item by its age" },
      h("input", { type: "checkbox", checked: f.colour || null, onchange: e => { f.colour = e.target.checked; renderGrid(); } }), " age colours");
    const toggle = h("button", { class: "btn sm", onclick: () => { chips.classList.toggle("open"); } }, "Materials ▾");
    const anyOf = h("label", { class: "chk", title: "Requires ANY of the green materials instead of ALL" },
      h("input", { type: "checkbox", checked: f.anyOf || null, onchange: e => { f.anyOf = e.target.checked; renderGrid(); } }), " any of");
    const clear = h("button", { class: "btn sm", onclick: () => { f.mats.clear(); f.mode = "any"; f.jumps = false; f.cmode = "any"; filterBar(); renderGrid(); } }, "Clear");
    const chips = h("div", { class: "tchips" + (f.mats.size ? " open" : "") },
      h("div", { class: "muted", style: "font-size:11px;width:100%" }, "Click: requires (every route) → can use (some route) → not used → off"),
      T.mats.filter(m => !m.circuit).map(m => {
        const st = f.mats.get(m.name);
        const c = h("span", { class: "tchip " + (st || ""), title: `${m.items.size} items` }, m.name);
        c.onclick = () => {
          const next = { undefined: "req", req: "can", can: "not", not: undefined }[st];
          if (next) f.mats.set(m.name, next); else f.mats.delete(m.name);
          filterBar(); renderGrid();
        };
        return c;
      }));
    const cmode = h("select", { class: "tsel", title: "Circuit tier every route to the item needs", onchange: () => { f.cmode = cmode.value; ctier.disabled = !["only", "upto"].includes(f.cmode); renderGrid(); } },
      h("option", { value: "any" }, "Any circuit"), h("option", { value: "none" }, "Needs no circuit"), h("option", { value: "some" }, "Needs a circuit"),
      h("option", { value: "only" }, "Needs circuit tier"), h("option", { value: "upto" }, "Circuit tier up to"));
    cmode.value = f.cmode;
    const ctier = h("select", { class: "tsel", onchange: () => { f.ctier = +ctier.value; renderGrid(); } }, T.circ.map((c, i) => h("option", { value: i }, c.name)));
    ctier.value = f.ctier; ctier.disabled = !["only", "upto"].includes(f.cmode);
    bar.append(h("div", { class: "trow" }, mode, ageSel, jumps, colour), h("div", { class: "trow" }, cmode, ctier),
      h("div", { class: "trow" }, toggle, anyOf, clear), chips);
  }

  // ------------------------------------------------------------------ item page panel
  function whyText(k, depth = 0) {
    const w = T.why.get(k);
    const a = T.age.get(k);
    if (!w) {
      if (a !== Infinity) return "";
      const drops = (S.lootOut.get(k) || []).map(x => x.table);
      return "no recipe can be completed" + (drops.length ? `; dropped by ${[...new Set(drops)].slice(0, 3).join(", ")}${drops.length > 3 ? "…" : ""}` : "")
        + ". Pin it to the age where players get it.";
    }
    if (w.kind === "material") return `it's ${w.mat}, which is locked until ${ageName(T.floor.get(k))}`;
    if (w.kind === "pin") return "pinned by you";
    if (w.kind === "source") return w.what;
    if (w.kind === "base") return "no recipe: found in the world / starting resources";
    if (w.kind === "route") {
      const r = S.d.recipes[w.r];
      return `${typeLabel(r.type)} from ${w.via ? nameOf(w.via) : "base items"} (${ageName(T.age.get(w.via))})`;
    }
    return "";
  }
  function ageBadge(i) { return h("span", { class: "agebadge", style: `background:${ageColor(i)}` }, ageName(i)); }
  function itemPanel(k) {
    if (!T.cfg) return null;
    const a = T.age.get(k);
    const pin = T.cfg.pins[k];
    const pinSel = h("select", { class: "tsel", title: "Pin this item to an age (gate items)", onchange: () => {
      if (pinSel.value) T.cfg.pins[k] = pinSel.value; else delete T.cfg.pins[k];
      changed();
    } }, h("option", { value: "" }, "Pin to age…"), ages().map(x => h("option", { value: x.id }, x.name)));
    pinSel.value = pin || "";
    const need = maskNames(T.needs.get(k) || 0n).filter(n => !n.startsWith("circuit:")),
      can = maskNames(T.canuse.get(k) || 0n).filter(n => !need.includes(n) && !n.startsWith("circuit:"));
    const nt = needTier(k), ct = canTier(k);
    const chip = (n, cls) => h("span", { class: "tchip " + cls, onclick: () => go("mat", n) }, n);
    return h("div", { class: "agepanel" },
      h("div", { class: "agerow" }, ageBadge(a), h("span", { class: "muted" }, whyText(k)),
        T.jumps.has(k) ? h("span", { class: "bad" }, " · jumps its pin") : null,
        h("span", { style: "flex:1" }), pinSel,
        h("button", { class: "btn sm", onclick: () => go("tree", k) }, "Tech tree")),
      T.circ.length ? h("div", { class: "agerow" }, h("span", { class: "muted" }, "Circuit tier"), circBadge(nt),
        ct > nt ? [h("span", { class: "muted" }, " · some routes use"), circBadge(ct)] : null) : null,
      need.length || can.length ? h("div", { class: "agerow" },
        need.length ? [h("span", { class: "muted" }, "Requires"), need.map(n => chip(n, "req"))] : null,
        can.length ? [h("span", { class: "muted" }, " Can use"), can.map(n => chip(n, "can"))] : null) : null);
  }

  // ------------------------------------------------------------------ tech tree
  const choice = new Map(); // path -> recipe index
  let expandMats = false;
  function routesOf(k) {
    const rs = (T.recs.get(k) || []).slice();
    const score = ri => { let w = 0; for (const s of S.d.recipes[ri].in) if (s) { let b = Infinity; for (const o of sk(s)) b = Math.min(b, T.age.get(o) ?? 0); w = Math.max(w, b); } return w; };
    return rs.map(ri => [ri, score(ri) + (usesOwn(k, ri) ? 0.5 : 0)]).sort((a, b) => a[1] - b[1]).map(x => x[0]);
  }
  function outCount(r, k) {
    let n = 0;
    for (const o of r.out) if ((o.i || "fluid:" + o.f) === k) n += (o.f ? (o.a || 1000) : (o.n || 1)) * (o.p != null ? o.p : 1);
    return n || 1;
  }
  function slotQty(r, s, idx) {
    if (s.o.some(o => o.f || o.ft)) return s.a || 1000;
    let q = s.n || 1;
    if (r.lay === "seq" && idx > 0) q *= (r.meta && r.meta.loops) || 1;
    return q;
  }
  function bestOpt(s) {
    let best = null, ba = Infinity;
    for (const o of sk(s)) { const a = T.age.get(o) ?? 0; if (a < ba) { ba = a; best = o; } }
    return best;
  }
  function buildTree(k, qty, path, anc, depth, totals) {
    const node = { k, qty, path, kids: [], r: null, routes: [], leaf: null };
    const isMat = !!(T.matOf.get(k));
    if (anc.has(k)) { node.leaf = "cycle"; }
    else if (depth > 14) node.leaf = "deep";
    else if (isMat && !expandMats && depth > 0) node.leaf = "material";
    else {
      node.routes = routesOf(k);
      if (!node.routes.length) node.leaf = T.src.has(k) ? "source" : "raw";
    }
    if (node.leaf) {
      const t = totals.get(k) || 0; totals.set(k, t + qty);
      return node;
    }
    const pick = choice.has(path) && node.routes.includes(choice.get(path)) ? choice.get(path) : node.routes[0];
    node.r = pick;
    const r = S.d.recipes[pick];
    const crafts = qty / outCount(r, k);
    node.crafts = crafts;
    const a2 = new Set(anc); a2.add(k);
    r.in.forEach((s, i) => {
      if (!s) return;
      const o = bestOpt(s);
      if (!o) return;
      node.kids.push(buildTree(o, slotQty(r, s, i) * crafts, path + "/" + i + ":" + o, a2, depth + 1, totals));
    });
    // merge identical children (same item) for readability
    const merged = new Map();
    for (const c of node.kids) { if (merged.has(c.k) && !c.kids.length && !merged.get(c.k).kids.length) merged.get(c.k).qty += c.qty; else merged.set(c.k + (merged.has(c.k) ? Math.random() : ""), c); }
    node.kids = [...merged.values()];
    return node;
  }
  const fmtQ = (q, k) => {
    const s = q >= 100 || Math.abs(q - Math.round(q)) < 0.01 ? String(Math.round(q)) : q.toFixed(q < 1 ? 2 : 1);
    return isFluid(k) ? s + " mb" : "×" + s;
  };
  function treeNodeEl(n, rerender) {
    const a = T.age.get(n.k);
    const r = n.r != null ? S.d.recipes[n.r] : null;
    const icon = iconEl(n.k);
    const box = h("div", { class: "tbox", style: `border-left:4px solid ${ageColor(a)}`, draggable: "true", title: "Double-click to open · drag onto the worksheet" },
      icon,
      h("div", { class: "tbody" },
        h("div", { class: "tname" }, nameOf(n.k), " ", h("span", { class: "tq" }, fmtQ(n.qty, n.k))),
        h("div", { class: "tsub" },
          r ? [typeMachine(r.type) ? h("span", { class: "tmach" }, iconEl(typeMachine(r.type))) : null, typeLabel(r.type)]
            : h("span", { class: "muted" }, { cycle: "loops back", deep: "too deep", material: "material", source: "found: " + ((T.src.get(n.k) || {}).what || ""), raw: "no recipe" }[n.leaf] || ""),
          " · ", h("span", { style: `color:${ageColor(a)}` }, ageName(a)),
          needTier(n.k) >= 0 ? [" · ", h("span", { style: `color:${T.circ[needTier(n.k)].color}` }, "⚡" + T.circ[needTier(n.k)].name)] : null)));
    if (n.routes.length > 1) {
      const idx = n.routes.indexOf(n.r);
      const sw = h("div", { class: "talt" },
        h("button", { class: "btn sm", title: "Previous recipe", onclick: e => { e.stopPropagation(); choice.set(n.path, n.routes[(idx - 1 + n.routes.length) % n.routes.length]); rerender(); } }, "◀"),
        h("span", { class: "muted" }, `${idx + 1}/${n.routes.length}`),
        h("button", { class: "btn sm", title: "Next recipe", onclick: e => { e.stopPropagation(); choice.set(n.path, n.routes[(idx + 1) % n.routes.length]); rerender(); } }, "▶"));
      box.append(sw);
    }
    box.addEventListener("dblclick", () => go("item", n.k));
    box.addEventListener("dragstart", e => setDrag(e, r ? { kind: "recipe", id: r.id, r } : { kind: "item", key: n.k }));
    icon.addEventListener("mouseover", e => showTip(e, n.k));
    icon.addEventListener("mousemove", moveTip);
    icon.addEventListener("mouseleave", hideTip);
    const wrap = h("div", { class: "tnode" }, box);
    if (n.kids.length) wrap.append(h("div", { class: "tkids" }, n.kids.map(c => treeNodeEl(c, rerender))));
    return wrap;
  }
  function treePage(k) {
    const page = $("#page"); page.innerHTML = "";
    const totals = new Map();
    const root = buildTree(k, 1, "", new Set(), 0, totals);
    const rerender = () => { const y = page.scrollTop; treePage(k); page.scrollTop = y; };
    const byAge = new Map();
    for (const [key, q] of totals) push(byAge, T.age.get(key), [key, q]);
    const totalsEl = h("div", { class: "ttotals" }, h("h2", null, "Raw totals"),
      [...byAge.entries()].sort((a, b) => a[0] - b[0]).map(([a, list]) => h("div", { class: "trow2" },
        ageBadge(a), list.sort((x, y) => y[1] - x[1]).map(([key, q]) => {
          const c = h("span", { class: "titem", title: nameOf(key), onclick: () => go("item", key) }, iconEl(key), h("span", null, fmtQ(Math.ceil(q * 100) / 100, key)));
          return c;
        }))));
    page.append(
      h("div", { class: "ihead" }, iconEl(k, true), h("div", null, h("h1", null, "Tech tree: " + nameOf(k)),
        h("div", { class: "agerow" }, ageBadge(T.age.get(k)), h("span", { class: "muted" }, whyText(k))))),
      h("div", { class: "agerow" },
        h("label", { class: "chk" }, h("input", { type: "checkbox", checked: expandMats || null, onchange: e => { expandMats = e.target.checked; rerender(); } }), " expand material items (ingots, plates…)"),
        h("button", { class: "btn sm", onclick: () => { for (const p of [...choice.keys()]) choice.delete(p); rerender(); } }, "Reset recipe choices"),
        h("button", { class: "btn sm", title: "Add every recipe in this tree to the current worksheet", onclick: () => toSheet(root) }, "Send to worksheet"),
        h("button", { class: "btn sm", onclick: () => go("item", k) }, "Item page")),
      totalsEl,
      h("div", { class: "ttree" }, treeNodeEl(root, rerender)));
  }
  function toSheet(root) {
    if (!window.Sheet) return;
    const cols = [];
    const seen = new Set();
    const walk = (n, d) => {
      if (n.r == null) return;
      const id = S.d.recipes[n.r].id;
      if (seen.has(id)) return; seen.add(id);
      (cols[d] = cols[d] || []).push(n);
      for (const c of n.kids) walk(c, d + 1);
    };
    walk(root, 0);
    const nodes = [];
    const D = cols.length;
    cols.forEach((list, d) => list.forEach((n, j) => {
      const r = S.d.recipes[n.r];
      nodes.push({ kind: "recipe", rid: r.id, r, x: (D - 1 - d) * 300, y: j * 110 });
    }));
    nodes.push({ kind: "item", key: root.k, x: D * 300, y: 0 });
    Sheet.addMany(nodes);
    if (document.body.classList.contains("nosheet")) $("#toggleSheet").click();
  }

  // ------------------------------------------------------------------ material page
  function matPage(name) {
    const page = $("#page"); page.innerHTML = "";
    const m = matByName(name);
    if (!m) { page.append(h("div", { class: "empty" }, "Unknown material " + name)); return; }
    const req = [], can = [];
    for (const [k, mask] of T.needs) if (mask && (mask & m.bit) && !m.items.has(k)) req.push(k);
    for (const [k, mask] of T.canuse) if ((mask & m.bit) && !m.items.has(k) && !req.includes(k)) can.push(k);
    const grid = list => {
      const byAge = new Map(); for (const k of list) push(byAge, T.age.get(k), k);
      return [...byAge.entries()].sort((a, b) => a[0] - b[0]).map(([a, ks]) => h("div", { class: "trow2" }, ageBadge(a), h("span", { class: "muted" }, ks.length),
        h("div", { class: "tgrid" }, ks.map(k => { const c = h("div", { class: "cell", title: nameOf(k), onclick: () => go("item", k), draggable: "true" }, iconEl(k)); c.addEventListener("dragstart", e => setDrag(e, { kind: "item", key: k })); return c; }))));
    };
    const ageOf = ages().findIndex(a => a.materials.includes(name));
    page.append(h("h2", null, "Material: " + name), h("div", { class: "agerow" }, ageOf >= 0 ? ageBadge(ageOf) : h("span", { class: "muted" }, "not assigned to an age"),
      h("a", { href: "#ages" }, "edit ages & materials")),
      h("div", { class: "tgrid", style: "margin:8px 0 14px" }, [...m.items].map(k => h("div", { class: "cell", title: nameOf(k), onclick: () => go("item", k) }, iconEl(k)))),
      h("h2", null, `Requires ${name} (every route) · ${req.length}`), ...grid(req),
      h("h2", null, `Can use ${name} (some route) · ${can.length}`), ...grid(can));
  }

  // ------------------------------------------------------------------ ages editor
  function agesPage() {
    const page = $("#page"); page.innerHTML = "";
    const A = ages();
    const counts = new Map(); for (const [, a] of T.age) counts.set(a, (counts.get(a) || 0) + 1);
    const matOptions = () => [h("option", { value: "" }, "+ material"), ...T.mats.map(m => h("option", { value: m.name }, `${m.name} (${m.items.size})`))];
    const rows = A.map((a, i) => {
      const add = h("select", { class: "tsel", onchange: () => { if (add.value && !a.materials.includes(add.value)) { a.materials.push(add.value); changed(); } } }, matOptions());
      const w = a.planet && S.d.worldgen ? S.d.worldgen[a.planet] : null;
      return h("tr", null,
        h("td", null, h("input", { type: "color", value: a.color, onchange: e => { a.color = e.target.value; changed(); } })),
        h("td", null, h("input", { class: "tin", value: a.name, onchange: e => { a.name = e.target.value; changed(); } }),
          a.planet ? h("div", { class: "muted", style: "font-size:11px" }, "planet: " + a.planet) : null),
        h("td", null, h("div", { class: "chips", style: "margin:0" }, a.materials.map(m => h("span", { class: "tchip req" }, m,
          h("b", { style: "margin-left:4px;cursor:pointer", title: "Remove", onclick: () => { a.materials = a.materials.filter(x => x !== m); changed(); } }, "×"))), add),
          w ? h("div", { class: "muted", style: "font-size:11px;margin-top:4px;white-space:normal" },
            `worldgen: ${w.blocks.length} ore/resource blocks → ${w.drops.length} drops; stone ${w.stone.filter(x => !x.endsWith(":air")).join(", ")}`) : null),
        h("td", { class: "mono" }, counts.get(i) || 0),
        h("td", null,
          h("button", { class: "btn sm", disabled: i === 0 || null, onclick: () => { A.splice(i - 1, 0, A.splice(i, 1)[0]); changed(); } }, "↑"),
          h("button", { class: "btn sm", disabled: i === A.length - 1 || null, onclick: () => { A.splice(i + 1, 0, A.splice(i, 1)[0]); changed(); } }, "↓"),
          h("button", { class: "btn sm", onclick: () => { if (confirm(`Remove the ${a.name} age?`)) { A.splice(i, 1); changed(); } } }, "×")));
    });
    const newAge = h("button", { class: "btn", onclick: () => { const n = prompt("New age name:"); if (!n) return; A.push({ id: n.toLowerCase().replace(/[^a-z0-9]+/g, "_"), name: n, color: "#888888", materials: [] }); changed(); } }, "Add age");
    const pins = Object.entries(T.cfg.pins).sort();
    const pinRows = pins.map(([k, id]) => h("tr", null, h("td", null, iconEl(k)), h("td", null, h("a", { href: "#item=" + k }, nameOf(k))),
      h("td", null, ageBadge(A.findIndex(a => a.id === id))), h("td", null, T.jumps.has(k) ? h("span", { class: "bad" }, "jumps: natural route is " + ageName(naturalAge(k))) : ""),
      h("td", null, h("button", { class: "btn sm", onclick: () => { delete T.cfg.pins[k]; changed(); } }, "Unpin"))));
    const custom = Object.entries(T.cfg.materials);
    const newMat = h("button", { class: "btn", onclick: () => { const n = prompt("New material group name (e.g. circuits):"); if (!n) return; T.cfg.materials[n] = T.cfg.materials[n] || []; changed(); } }, "New material group");
    const customRows = custom.map(([name, list]) => {
      const drop = h("div", { class: "tdrop", title: "Drop items here" }, list.map(k => h("span", { class: "titem" }, iconEl(k),
        h("b", { style: "cursor:pointer", onclick: () => { T.cfg.materials[name] = list.filter(x => x !== k); changed(); } }, "×"))), list.length ? null : h("span", { class: "muted" }, "drag items here"));
      drop.addEventListener("dragover", e => { e.preventDefault(); drop.classList.add("over"); });
      drop.addEventListener("dragleave", () => drop.classList.remove("over"));
      drop.addEventListener("drop", e => {
        e.preventDefault(); drop.classList.remove("over");
        const d = JSON.parse(e.dataTransfer.getData("text/x-studio") || "{}");
        const add = d.kind === "item" ? [d.key] : d.kind === "tag" ? (S.d.tags[d.tag] || []) : d.kind === "recipe" ? d.r.out.filter(o => o.i).map(o => o.i) : [];
        T.cfg.materials[name] = [...new Set([...list, ...add])]; changed();
      });
      return h("tr", null, h("td", null, h("a", { href: "#mat=" + name }, name)), h("td", null, drop),
        h("td", null, h("button", { class: "btn sm", onclick: () => { if (confirm(`Delete group ${name}?`)) { delete T.cfg.materials[name]; changed(); } } }, "Delete")));
    });
    page.append(
      h("h2", null, "Tech ages"),
      h("div", { class: "muted", style: "margin-bottom:8px;max-width:900px" }, "Earliest first. An item's age is the earliest age it can be made in: every material it needs (all the way down) and every pinned gate item it uses must be unlocked. Materials listed on an age are locked until that age. Planet ages also count what generates on that planet and its chest loot as a source."),
      h("table", { class: "t" }, h("tr", null, h("th", null, ""), h("th", null, "Age"), h("th", null, "Locked materials"), h("th", null, "Items"), h("th", null, "")), rows,
        h("tr", null, h("td"), h("td", null, h("span", { class: "muted" }, "Can't be made")), h("td"), h("td", { class: "mono" }, counts.get(Infinity) || 0), h("td"))),
      h("div", { style: "margin:8px 0" }, newAge),
      h("h2", null, `Pinned gate items (${pins.length})`),
      pins.length ? h("table", { class: "t" }, pinRows) : h("div", { class: "muted" }, "Pin items from their item page (Pin to age…)."),
      h("h2", null, "Custom material groups"),
      h("div", { class: "muted", style: "margin-bottom:8px" }, "Add items to a group by dragging them in (items, recipe cards or #tags). A custom group with the same name as an automatic one adds to it."),
      customRows.length ? h("table", { class: "t" }, customRows) : "", h("div", { style: "margin:8px 0" }, newMat),
      circuitSection(),
      h("h2", null, `Automatic material groups (${T.mats.filter(m => !m.circuit).length})`),
      h("div", { class: "chips" }, T.mats.filter(m => !m.circuit).map(m => h("span", { class: "tchip", onclick: () => go("mat", m.name), title: `${m.items.size} items` }, m.name, h("span", { class: "muted" }, " " + m.items.size)))));
  }
  function circuitSection() {
    const C = T.cfg.circuits || [];
    const counts = new Map();
    for (const k of T.needs.keys()) { const t = needTier(k); counts.set(t, (counts.get(t) || 0) + 1); }
    const rows = C.map((c, i) => {
      const drop = h("div", { class: "tdrop", title: "Drop circuit items here" }, c.items.map(k => h("span", { class: "titem", title: nameOf(k), onclick: () => go("item", k) }, iconEl(k),
        h("b", { style: "cursor:pointer", onclick: e => { e.stopPropagation(); c.items = c.items.filter(x => x !== k); changed(); } }, "×"))));
      drop.addEventListener("dragover", e => { e.preventDefault(); drop.classList.add("over"); });
      drop.addEventListener("dragleave", () => drop.classList.remove("over"));
      drop.addEventListener("drop", e => {
        e.preventDefault(); drop.classList.remove("over");
        const d = JSON.parse(e.dataTransfer.getData("text/x-studio") || "{}");
        const add = d.kind === "item" ? [d.key] : d.kind === "recipe" ? d.r.out.filter(o => o.i).map(o => o.i) : d.kind === "tag" ? (S.d.tags[d.tag] || []) : [];
        c.items = [...new Set([...c.items, ...add])]; changed();
      });
      return h("tr", null,
        h("td", null, h("input", { type: "color", value: c.color, onchange: e => { c.color = e.target.value; changed(); } })),
        h("td", null, h("input", { class: "tin", value: c.name, onchange: e => { c.name = e.target.value; changed(); } })),
        h("td", null, drop),
        h("td", { class: "mono" }, counts.get(i) || 0),
        h("td", null,
          h("button", { class: "btn sm", disabled: i === 0 || null, onclick: () => { C.splice(i - 1, 0, C.splice(i, 1)[0]); changed(); } }, "↑"),
          h("button", { class: "btn sm", disabled: i === C.length - 1 || null, onclick: () => { C.splice(i + 1, 0, C.splice(i, 1)[0]); changed(); } }, "↓"),
          h("button", { class: "btn sm", onclick: () => { if (confirm(`Remove the ${c.name} tier?`)) { C.splice(i, 1); changed(); } } }, "×")));
    });
    return h("div", null,
      h("h2", null, "Circuit tiers"),
      h("div", { class: "muted", style: "margin-bottom:8px;max-width:900px" }, "Lowest first. An item's circuit tier is the highest tier that every route to it uses, all the way down (a machine built from emerald-circuit parts is Emerald tier even if the circuit is three steps away). Drop items into a tier to add them (e.g. a wafer or a second circuit of the same kind)."),
      h("table", { class: "t" }, h("tr", null, h("th", null, ""), h("th", null, "Tier"), h("th", null, "Circuit items"), h("th", null, "Items needing it"), h("th", null, "")), rows,
        h("tr", null, h("td"), h("td", null, h("span", { class: "muted" }, "No circuit")), h("td"), h("td", { class: "mono" }, counts.get(-1) || 0), h("td"))),
      h("div", { style: "margin:8px 0;display:flex;gap:6px" },
        h("button", { class: "btn", onclick: () => { const n = prompt("New circuit tier name:"); if (!n) return; C.push({ id: n.toLowerCase().replace(/[^a-z0-9]+/g, "_"), name: n, color: CIRC_COLORS[C.length % CIRC_COLORS.length], items: [] }); T.cfg.circuits = C; changed(); } }, "Add tier"),
        h("button", { class: "btn", title: "Rebuild the tiers from the #quicreate:circuits tag, ordered by age", onclick: () => { if (confirm("Rebuild circuit tiers from #quicreate:circuits? Your edits to the tiers are replaced.")) { delete T.cfg.circuits; changed(); } } }, "Reset from tag")));
  }
  function naturalAge(k) {
    const w = T.why.get(k); const nw = w && w.then ? w.then : w;
    if (nw && nw.kind === "route") { let n = 0; for (const s of S.d.recipes[nw.r].in) if (s) { let b = Infinity; for (const o of sk(s)) b = Math.min(b, T.age.get(o) ?? 0); n = Math.max(n, b); } return n; }
    if (nw && nw.kind === "source") return T.src.get(k).i;
    return 0;
  }

  async function onData() {
    if (!T.cfg) await loadCfg();
    compute();
    filterBar();
  }
  return { onData, compute, pass, active, decorateCell, itemPanel, treePage, matPage, agesPage, state: T, ageColor, ageName, circTier };
})();
window.Tech = Tech;
