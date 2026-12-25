/* Recipe Studio stage 4: recipe editor + save-back.
   Visual editors for crafting grids, cooking, stonecutting and machine (processing) recipes; every recipe also
   has a JSON tab. Saves go through the server (studio.py / editor.py) into the Quicreate source. */
"use strict";

const Edit = (() => {
  // ------------------------------------------------------------------ type table
  const CREATE_PROC = {
    "create:mixing": { ins: 9, outs: 4, fluidIn: true, fluidOut: true, heat: true },
    "create:compacting": { ins: 9, outs: 2, fluidIn: true, fluidOut: true, heat: true },
    "create:pressing": { ins: 1, outs: 2 },
    "create:milling": { ins: 1, outs: 4, chance: true, time: true },
    "create:crushing": { ins: 1, outs: 6, chance: true, time: true },
    "create:cutting": { ins: 1, outs: 2, time: true },
    // deploying/item application: order matters (1st item = worked on, 2nd = held), one of each, no counts
    "create:deploying": { ins: 2, outs: 2, keep: true, oneEach: true, labels: ["target", "held"] },
    "create:item_application": { ins: 2, outs: 2, keep: true, oneEach: true, labels: ["target", "held"] },
    // filling: Create tells fluid from item by the JSON, not the order
    "create:filling": { ins: 2, outs: 1, fluidIn: true, oneEach: true, labels: ["item", "fluid"] },
    "create:emptying": { ins: 1, outs: 2, fluidOut: true },
    "create:splashing": { ins: 1, outs: 4, chance: true },
    "create:haunting": { ins: 1, outs: 3, chance: true },
    "create:sandpaper_polishing": { ins: 1, outs: 1 },
    "createsifter:sifting": { ins: 2, outs: 12, chance: true, time: true, waterlogged: true, labels: ["block", "mesh"] },
    "create_new_age:energising": { ins: 1, outs: 1, energy: "energy_needed" },
  };
  const OTHER = {
    // alloying: each ingredient (up to 4) is looked for in any of the 4 input slots
    "ad_astra:alloying": { ins: 4, outs: 1, astra: true, time: "cookingtime", energy: "energy" },
    "ad_astra:compressing": { ins: 1, outs: 1, astra: true, single: true, time: "cookingtime", energy: "energy" },
    "cataclysm:weapon_fusion": { ins: 2, outs: 1, fusion: true, labels: ["base", "addition"] },
  };
  // Sequenced assembly: each step is a recipe of its own whose first ingredient is the transitional item. These are
  // the step types Create accepts (recipes that implement IAssemblyRecipe, checked in the jars): Create's four and
  // New Age's energising. Step types seen in the pack's own sequenced recipes are added at run time (seqStepTypes).
  const SEQ = "create:sequenced_assembly";
  const SEQ_STEPS = {
    "create:deploying": { label: "Deploy (held item)", held: true },
    "create:pressing": { label: "Press" },
    "create:cutting": { label: "Cut (saw)", time: true },
    "create:filling": { label: "Fill (fluid)", fluid: true },
    "create_new_age:energising": { label: "Energise", energy: true },
  };
  const seqCfg = t => SEQ_STEPS[t] || {};
  function seqStepTypes(cur) {
    const set = new Set(Object.keys(SEQ_STEPS).filter(t => !t.startsWith("create_new_age:") || Object.keys(S.d.items).some(k => k.startsWith("create_new_age:"))));
    for (const r of S.d.recipes) if (r.type === SEQ) for (const st of r.steps || []) set.add(st.type);
    if (cur) set.add(cur);
    return [...set];
  }
  const COOK = ["minecraft:smelting", "minecraft:blasting", "minecraft:smoking", "minecraft:campfire_cooking"];
  const GRID = ["minecraft:crafting_shaped", "create:mechanical_crafting"];
  const NEW_TYPES = ["minecraft:crafting_shaped", "minecraft:crafting_shapeless", ...COOK, "minecraft:stonecutting",
    ...Object.keys(CREATE_PROC), ...Object.keys(OTHER), "create:mechanical_crafting", SEQ];
  const family = t => GRID.includes(t) ? "grid" : t === "minecraft:crafting_shapeless" ? "shapeless" : COOK.includes(t) ? "cook"
    : t === "minecraft:stonecutting" ? "stonecut" : CREATE_PROC[t] ? "proc" : OTHER[t] ? "proc" : t === SEQ ? "seq" : null;
  const procCfg = t => CREATE_PROC[t] || OTHER[t] || {};

  const TEMPLATE = t => {
    const f = family(t);
    if (f === "grid") return { type: t, ...(t === "minecraft:crafting_shaped" ? { category: "misc" } : {}), pattern: [" "], key: {}, result: { item: "minecraft:air" } };
    if (f === "shapeless") return { type: t, category: "misc", ingredients: [], result: { item: "minecraft:air" } };
    if (f === "cook") return { type: t, category: "misc", ingredient: {}, result: "minecraft:air", experience: 0.1, cookingtime: t === "minecraft:smelting" ? 200 : 100 };
    if (f === "stonecut") return { type: t, ingredient: {}, result: "minecraft:air", count: 1 };
    if (OTHER[t] && OTHER[t].astra) return { type: t, cookingtime: 100, energy: 20, result: { count: 1, id: "minecraft:air" } };
    if (OTHER[t] && OTHER[t].fusion) return { type: t, base: {}, addition: {}, result: { item: "minecraft:air" } };
    if (t === SEQ) return { type: t, ingredient: {}, transitionalItem: { item: "minecraft:air" }, sequence: [], results: [], loops: 1 };
    return { type: t, ingredients: [], results: [] };
  };

  // ------------------------------------------------------------------ state
  let E = null; // {id, type, base, info, st, json, nameTouched}
  const clone = o => JSON.parse(JSON.stringify(o));

  function stateFrom(r) {
    // normalized recipe (from the server) -> editable state
    const st = { ins: r.in.map(s => s ? clone(s) : null), outs: clone(r.out || []), meta: clone(r.meta || {}), w: r.w || 3, h: r.h || 3,
      steps: r.steps ? clone(r.steps) : null };
    if (family(r.type) === "grid") {
      // pad to a full grid for editing
      const W = Math.max(st.w, r.type === "create:mechanical_crafting" ? 3 : 3), H = Math.max(st.h, 3);
      const cells = new Array(W * H).fill(null);
      for (let y = 0; y < r.h; y++) for (let x = 0; x < r.w; x++) cells[y * W + x] = r.in[y * r.w + x] || null;
      st.ins = cells; st.w = W; st.h = H;
    }
    if (r.type === SEQ) st.seq = seqFrom(r, E && E.json);
    return st;
  }
  // Sequenced assembly state, from the normalized recipe (slots) and the JSON itself (weights, energy, time...).
  function seqFrom(r, j) {
    j = j && j.type === SEQ ? j : {};
    const seqJ = Array.isArray(j.sequence) ? j.sequence : [];
    const steps = (r.steps || []).map((s, i) => {
      const sj = seqJ[i] || {};
      const c = seqCfg(s.type);
      const add = s.in[0] ? clone(s.in[0]) : null;
      return { type: s.type, held: c.held ? add : (!c.fluid && add && !isFluidSlot(add) ? add : null), fluid: c.fluid || (add && isFluidSlot(add)) ? add : null,
        energy: sj.energy_needed ?? null, time: sj.processingTime ?? null, keep: !!sj.keepHeldItem };
    });
    const results = (Array.isArray(j.results) ? j.results : []).map(o => ({ i: o.item || o.id || "", n: o.count || 1, w: o.chance ?? 1 }));
    const t = j.transitionalItem || {};
    const base = r.in[0] ? clone(r.in[0]) : null;
    if (base) delete base.r;   // the editor labels the slot itself
    return { base, trans: t.item || t.id || r.trans || "", loops: j.loops ?? (r.meta && r.meta.loops) ?? 1, steps, results };
  }
  const emptySeq = out => ({ base: null, trans: "", loops: 1, steps: [{ type: "create:deploying", held: null, fluid: null, energy: null, time: null, keep: false }],
    results: out ? [{ i: out.i || "", n: out.n || 1, w: 1 }] : [] });
  function seqSync(st) {
    // keep the generic fields in step, for the name, age and "first input" helpers
    st.ins = [st.seq.base];
    st.outs = st.seq.results.filter(o => o.i).map(o => ({ i: o.i, n: o.n }));
  }
  function writeSeq(d, q) {
    const tr = q.trans ? { item: q.trans } : { item: "minecraft:air" };
    const old = Array.isArray(d.sequence) ? d.sequence : [];
    d.ingredient = q.base ? ingJSON(q.base) : {};
    d.transitionalItem = tr;
    d.sequence = q.steps.map((st, i) => {
      const prev = old[i] && old[i].type === st.type ? old[i] : {};
      const c = seqCfg(st.type);
      const o = { ...clone(prev), type: st.type };
      const ings = [{ ...tr }];
      // keep extra keys the file had on the same ingredient (an empty "nbt" on a fluid, say)
      const keepOld = n => { const was = (prev.ingredients || [])[1]; return was && !Array.isArray(was) && !Array.isArray(n) && ["item", "tag", "fluid", "fluidTag"].some(k => n[k] && was[k] === n[k]) ? { ...was, ...n } : n; };
      if (c.held || (!c.fluid && st.held)) { if (st.held) ings.push(keepOld(ingJSON(st.held))); }
      if (c.fluid && st.fluid) ings.push(keepOld(ingJSON(st.fluid)));
      o.ingredients = ings;
      o.results = [{ ...tr }];
      if (c.energy) o.energy_needed = +(st.energy || 1000); else delete o.energy_needed;
      if (c.time && st.time) o.processingTime = +st.time; else delete o.processingTime;
      if (c.held && st.keep) o.keepHeldItem = true; else delete o.keepHeldItem;
      return o;
    });
    const oldRes = Array.isArray(d.results) ? d.results : [];
    d.results = q.results.filter(o => o.i).map((o, i) => {
      const was = oldRes[i] && oldRes[i].item === o.i ? oldRes[i] : {};   // keep an explicit "count": 1 or "chance": 1
      return { item: o.i, ...(o.n > 1 || "count" in was ? { count: o.n } : {}), ...((o.w != null && +o.w !== 1) || "chance" in was ? { chance: +o.w } : {}) };
    });
    d.loops = Math.max(1, q.loops | 0);
  }

  // ------------------------------------------------------------------ writers (state -> JSON in the type's own format)
  function ingJSON(s) {
    if (!s) return null;
    const one = o => o.i ? { item: o.i } : o.t ? { tag: o.t } : o.f ? { fluid: o.f, amount: s.a || 1000 } : o.ft ? { fluidTag: o.ft, amount: s.a || 1000 } : null;
    const opts = s.o.map(one).filter(Boolean);
    return opts.length === 1 ? opts[0] : opts;
  }
  const isFluidSlot = s => s && s.o.some(o => o.f || o.ft);
  const MESH_TAG = "createsifter:meshes";
  const isMeshKey = k => (S.d.tags[MESH_TAG] || []).includes(k) || /_mesh$/.test(k);
  const isMesh = s => !!s && s.o.some(o => (o.i && isMeshKey(o.i)) || (o.t && /mesh/.test(o.t)));
  function resultCreate(o) {
    if (o.f) return { fluid: o.f, amount: o.a || 1000 };
    const d = { item: o.i };
    if (o.n && o.n !== 1) d.count = o.n;
    if (o.p != null && o.p < 1) d.chance = o.p;
    return d;
  }
  function trim(cells, W, H) {
    const rows = [], cols = [];
    for (let y = 0; y < H; y++) if (cells.slice(y * W, y * W + W).some(Boolean)) rows.push(y);
    for (let x = 0; x < W; x++) { for (let y = 0; y < H; y++) if (cells[y * W + x]) { cols.push(x); break; } }
    if (!rows.length) return { grid: [], w: 0, h: 0 };
    const y0 = rows[0], y1 = rows[rows.length - 1], x0 = Math.min(...cols), x1 = Math.max(...cols);
    const grid = [];
    for (let y = y0; y <= y1; y++) grid.push(cells.slice(y * W + x0, y * W + x1 + 1));
    return { grid, w: x1 - x0 + 1, h: y1 - y0 + 1 };
  }
  function write(t, st, base) {
    const d = clone(base || TEMPLATE(t));
    d.type = t;
    const f = family(t);
    const out0 = st.outs[0];
    if (f === "seq") { writeSeq(d, st.seq); return d; }
    if (f === "grid") {
      const { grid } = trim(st.ins, st.w, st.h);
      const keys = {}, sig = new Map(); const letters = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"; let li = 0;
      d.pattern = grid.map(row => row.map(s => {
        if (!s) return " ";
        const k = JSON.stringify(s.o);
        if (!sig.has(k)) { const L = letters[li++]; sig.set(k, L); keys[L] = ingJSON(s); }
        return sig.get(k);
      }).join(""));
      d.key = keys;
      d.result = out0 ? { item: out0.i, ...(out0.n > 1 ? { count: out0.n } : {}) } : { item: "minecraft:air" };
    } else if (f === "shapeless") {
      d.ingredients = st.ins.filter(Boolean).map(ingJSON);
      d.result = out0 ? { item: out0.i, ...(out0.n > 1 ? { count: out0.n } : {}) } : { item: "minecraft:air" };
    } else if (f === "cook") {
      d.ingredient = st.ins[0] ? ingJSON(st.ins[0]) : {};
      d.result = !out0 ? "minecraft:air" : (out0.n > 1 ? { item: out0.i, count: out0.n } : out0.i);
      if (st.meta.xp != null) d.experience = +st.meta.xp;
      if (st.meta.time != null) d.cookingtime = +st.meta.time;
    } else if (f === "stonecut") {
      d.ingredient = st.ins[0] ? ingJSON(st.ins[0]) : {};
      d.result = out0 ? out0.i : "minecraft:air";
      d.count = out0 && out0.n ? out0.n : 1;
    } else if (f === "proc") {
      const c = procCfg(t);
      if (c.astra) {
        const ins = st.ins.filter(Boolean).map(ingJSON);
        if (c.single) { d.ingredient = ins[0] || {}; delete d.ingredients; } else { d.ingredients = ins; delete d.ingredient; }
        d.result = out0 ? { count: out0.n || 1, id: out0.i } : { count: 1, id: "minecraft:air" };
        if (st.meta.time != null) d.cookingtime = +st.meta.time;
        if (st.meta.energy != null) d.energy = +st.meta.energy;
      } else if (c.fusion) {
        d.base = st.ins[0] ? ingJSON(st.ins[0]) : {};
        d.addition = st.ins[1] ? ingJSON(st.ins[1]) : {};
        d.result = out0 ? { item: out0.i, ...(out0.n > 1 ? { count: out0.n } : {}) } : { item: "minecraft:air" };
      } else {
        const ins = [];
        let order = st.ins;
        if (t === "createsifter:sifting") {
          // the mod finds the mesh by item type, not position; write block first, mesh second
          const mesh = order.find(s => s && isMesh(s)), block = order.find(s => s && !isMesh(s));
          order = [block, mesh, ...order.filter(s => s && s !== mesh && s !== block)];
        } else if (t === "create:filling") {
          order = [...order.filter(s => s && !isFluidSlot(s)), ...order.filter(s => s && isFluidSlot(s))];
        }
        for (const s of order) {
          if (!s) continue;
          if (isFluidSlot(s)) ins.push(ingJSON(s));
          else for (let i = 0; i < (procCfg(t).oneEach ? 1 : s.n || 1); i++) ins.push(ingJSON(s));
        }
        d.ingredients = ins;
        d.results = st.outs.filter(Boolean).map(resultCreate);
        delete d.result;
        const m = st.meta;
        if (c.heat) { if (m.heat && m.heat !== "none") d.heatRequirement = m.heat; else delete d.heatRequirement; }
        if (c.time) { if (m.time) d.processingTime = +m.time; else delete d.processingTime; }
        if (c.waterlogged) { if (m.waterlogged) d.waterlogged = true; else delete d.waterlogged; }
        if (c.keep) { if (m["keep held"]) d.keepHeldItem = true; else delete d.keepHeldItem; }
        if (c.energy) { d[c.energy] = +(m.energy || 1000); }
      }
    }
    return d;
  }

  // ------------------------------------------------------------------ slot editing
  let popover = null;
  function closePop() { if (popover) { popover.remove(); popover = null; } }
  document.addEventListener("mousedown", e => { if (popover && !popover.contains(e.target) && !e.target.closest(".eslot")) closePop(); });

  function fromDrop(e) {
    const raw = e.dataTransfer.getData("text/x-studio");
    if (!raw) return null;
    const d = JSON.parse(raw);
    if (d.kind === "item") return isFluid(d.key) ? { o: [{ f: d.key.slice(6) }], a: 1000 } : { o: [{ i: d.key }] };
    if (d.kind === "tag") return { o: [{ t: d.tag }] };
    if (d.kind === "recipe" && d.r && d.r.out[0]) { const o = d.r.out[0]; return o.f ? { o: [{ f: o.f }], a: 1000 } : { o: [{ i: o.i }] }; }
    return null;
  }
  function eslot(get, set, opts = {}) {
    // get(): slot|stack ; set(v): store (null clears). opts: {output, fluid, chance, count, label}
    const s = get();
    const asSlot = opts.output ? (s ? { o: [s.i ? { i: s.i } : { f: s.f }], n: s.n, a: s.a, p: s.p } : null) : s;
    const fresh = asSlot ? slotEl(asSlot, { edit: true }) : h("div", { class: "slot blank" });
    fresh.classList.add("eslot");
    fresh.title = (opts.label ? opts.label + " · " : "") + "Drop an item or #tag here · click to edit · right-click to clear";
    if (opts.label) fresh.append(h("span", { class: "role" }, opts.label));
    fresh.addEventListener("dragover", ev => { ev.preventDefault(); fresh.classList.add("over"); });
    fresh.addEventListener("dragleave", () => fresh.classList.remove("over"));
    fresh.addEventListener("drop", ev => {
      ev.preventDefault(); fresh.classList.remove("over");
      const v = fromDrop(ev); if (!v) return;
      if (opts.output) {
        if (v.o[0].t) { toast("An output must be an item or fluid, not a tag"); return; }
        const prev = get() || {};
        set(v.o[0].i ? { i: v.o[0].i, n: prev.n || 1, ...(prev.p != null ? { p: prev.p } : {}) } : { f: v.o[0].f, a: prev.a || 1000 });
      } else if (opts.route && opts.route(v) >= 0 && opts.route(v) !== opts.idx) {
        // types that sort ingredients by what they are (sifter mesh/block, filling item/fluid): send it to its slot
        opts.routeSet(opts.route(v), v);
      } else if (ev.altKey && get()) { const cur = get(); cur.o.push(...v.o); set(cur); }
      else { const prev = get(); if (prev && prev.n) v.n = prev.n; set(v); }
    });
    fresh.addEventListener("contextmenu", ev => { ev.preventDefault(); set(null); });
    fresh.addEventListener("click", () => openPop(fresh, get, set, opts));
    return fresh;
  }
  function openPop(anchor, get, set, opts) {
    closePop(); hideTip();
    const cur = get();
    const p = h("div", { class: "epop" });
    const r = anchor.getBoundingClientRect();
    p.style.left = Math.min(r.left, innerWidth - 340) + "px"; p.style.top = (r.bottom + 6) + "px";
    const redraw = () => { closePop(); openPop(anchor, get, set, opts); };
    if (opts.output) {
      const s = cur;
      p.append(h("div", { class: "epop-h" }, s ? nameOf(s.i || "fluid:" + s.f) : "Empty output"),
        s ? h("div", { class: "muted mono" }, s.i || s.f) : null);
      if (s && s.i) p.append(numRow("Count", s.n || 1, v => { s.n = Math.max(1, v | 0); set(s); }));
      if (s && s.f) p.append(numRow("Amount (mb)", s.a || 1000, v => { s.a = Math.max(1, v | 0); set(s); }));
      if (s && s.i && opts.chance) p.append(numRow("Chance %", s.p != null ? Math.round(s.p * 1000) / 10 : 100, v => { const c = Math.min(100, Math.max(0.01, +v)); if (c >= 100) delete s.p; else s.p = c / 100; set(s); }));
    } else {
      const s = cur;
      p.append(h("div", { class: "epop-h" }, s ? "Accepts any of:" : "Empty slot"));
      if (s) for (const [i, o] of s.o.entries()) {
        const key = o.i || (o.f ? "fluid:" + o.f : null);
        p.append(h("div", { class: "epop-opt" }, key ? iconEl(key) : h("span", { class: "tagmark2" }, "#"),
          h("span", null, o.i ? nameOf(o.i) : o.t ? "#" + o.t + ` (${(S.d.tags[o.t] || []).length})` : o.f ? nameOf("fluid:" + o.f) : "#" + o.ft),
          h("button", { class: "btn sm", title: "Remove this option", onclick: () => { s.o.splice(i, 1); set(s.o.length ? s : null); redraw(); } }, "×")));
      }
      if (s && s.o[0] && s.o[0].i) {
        const tags = (S.tagsOf.get(s.o[0].i) || []).slice().sort();
        if (tags.length) {
          const sel = h("select", { class: "tsel", onchange: () => { if (sel.value) { set({ ...s, o: [{ t: sel.value }] }); redraw(); } } },
            h("option", { value: "" }, "Use a tag instead…"), tags.map(t => h("option", { value: t }, `#${t} (${(S.d.tags[t] || []).length})`)));
          p.append(sel);
        }
      }
      if (s && !isFluidSlot(s) && opts.count) p.append(numRow("Count", s.n || 1, v => { s.n = Math.max(1, v | 0); set(s); }));
      if (s && isFluidSlot(s)) p.append(numRow("Amount (mb)", s.a || 1000, v => { s.a = Math.max(1, v | 0); set(s); }));
      p.append(h("div", { class: "muted", style: "font-size:11px" }, "Tip: Alt+drop adds an alternative instead of replacing."));
    }
    // search to set / add
    const res = h("div", { class: "epop-res" });
    const q = h("input", { type: "search", class: "tin", placeholder: opts.output ? "Search an item to set…" : "Search an item to add…" });
    q.addEventListener("input", () => {
      res.innerHTML = "";
      const toks = q.value.trim().toLowerCase().split(/\s+/).filter(Boolean);
      if (!toks.length) return;
      let n = 0;
      for (const k of S.keys) {
        if (!matches(k, toks)) continue;
        if (opts.output || !opts.fluid) { if (isFluid(k) && !opts.fluid) continue; }
        const c = h("div", { class: "cell", title: nameOf(k) }, iconEl(k));
        c.onclick = () => {
          if (opts.output) { const prev = get() || {}; set(isFluid(k) ? { f: k.slice(6), a: prev.a || 1000 } : { i: k, n: prev.n || 1 }); }
          else { const cur2 = get(); const o = isFluid(k) ? { f: k.slice(6) } : { i: k }; if (cur2) { cur2.o.push(o); set(cur2); } else set({ o: [o], ...(o.f ? { a: 1000 } : {}) }); }
          redraw();
        };
        res.append(c);
        if (++n >= 40) break;
      }
    });
    p.append(q, res, h("div", { style: "display:flex;gap:6px;margin-top:6px" },
      h("button", { class: "btn sm", onclick: () => { set(null); closePop(); } }, "Clear slot"),
      h("button", { class: "btn sm", onclick: closePop }, "Done")));
    document.body.append(p); popover = p;
    setTimeout(() => q.focus(), 0);
  }
  function numRow(label, val, onset) {
    const i = h("input", { type: "number", class: "tin", value: val, style: "width:90px" });
    i.addEventListener("change", () => onset(i.value));
    return h("div", { class: "epop-row" }, h("span", null, label), i);
  }

  // ------------------------------------------------------------------ page
  async function openEdit(id) {
    const info = await fetch("/api/edit/info?id=" + encodeURIComponent(id)).then(r => r.json());
    if (!info.text) { $("#page").innerHTML = ""; $("#page").append(h("div", { class: "empty" }, "No JSON file for " + id)); return; }
    let base;
    try { base = JSON.parse(info.text); } catch (e) { base = null; }
    E = { id, info, base, json: base, type: base ? base.type : "?", st: null, mode: "visual", nameTouched: true };
    if (base && base.type === "forge:conditional") { E.mode = "json"; }
    await syncFromJson();
    render();
  }
  function openNew(key) {
    const t = "minecraft:crafting_shaped";
    const base = TEMPLATE(t);
    E = { id: null, info: null, base, json: null, type: t, mode: "visual", nameTouched: false, group: "", name: "" };
    E.st = { ins: new Array(9).fill(null), outs: key ? [isFluid(key) ? { f: key.slice(6), a: 1000 } : { i: key, n: 1 }] : [], meta: {}, w: 3, h: 3 };
    E.json = write(t, E.st, base);
    autoName();
    render();
  }
  function autoName() {
    if (E.id || E.nameTouched) return;
    const o = E.st.outs[0];
    const out = o ? (o.i || o.f || "") : "";
    const [ns, p] = out.split(":");
    const firstIn = E.st.ins.find(Boolean);
    const inId = firstIn && firstIn.o[0] ? (firstIn.o[0].i || firstIn.o[0].t || firstIn.o[0].f || "") : "";
    E.group = p && p.endsWith("_spawn_egg") ? "spawn_eggs" : (ns || "misc");
    E.name = p ? (p.replace(/\//g, "_") + (inId ? "_from_" + inId.split(":").pop().replace(/\//g, "_") : "")) : "";
    if (COOK.includes(E.type) || E.type === "minecraft:stonecutting" || family(E.type) === "proc" || E.type === SEQ) E.name += E.name ? "_" + E.type.split(":")[1].replace(/_cooking$/, "") : "";
  }
  async function syncFromJson() {
    // JSON -> normalized -> state (for the visual editor)
    if (!E.json) return;
    const res = await fetch("/api/normalize", { method: "POST", body: JSON.stringify(E.json) }).then(r => r.json()).catch(() => ({}));
    if (res.recipe) { E.type = E.json.type; E.st = stateFrom(res.recipe); E.preview = { ...res.recipe, id: E.id || (E.name ? `quicreate:${E.group}/${E.name}` : "(new)"), src: "preview", origin: "quicreate" }; }
  }
  function changed() {
    // visual edit: rewrite JSON, refresh preview
    E.json = write(E.type, E.st, E.base || TEMPLATE(E.type));
    if (!E.id) autoName();
    render();
  }

  function render() {
    closePop();
    const page = $("#page"); const y = page.scrollTop; page.innerHTML = "";
    const fam = family(E.type);
    const title = E.id ? "Edit recipe" : "New recipe";
    const typeSel = h("select", { class: "tsel", disabled: E.id ? true : null, onchange: () => {
      const t = typeSel.value; const outs = E.st ? E.st.outs : [];
      E.type = t; E.base = TEMPLATE(t);
      E.st = { ins: new Array(family(t) === "grid" ? 9 : (procCfg(t).ins || 1)).fill(null), outs: outs.slice(0, 1), meta: {}, w: 3, h: 3 };
      if (t === SEQ) { E.st.seq = emptySeq(outs[0]); seqSync(E.st); }
      changed();
    } }, (E.id ? [E.type] : NEW_TYPES).map(t => h("option", { value: t }, typeLabel(t) + "  ·  " + t)));
    typeSel.value = E.type;
    const where = E.id
      ? h("div", { class: "muted" }, "Saves to ", h("span", { class: "mono" }, E.info.rel), " · ", E.info.target)
      : h("div", { class: "agerow" }, h("span", { class: "muted" }, "Saves to data/quicreate/recipes/"),
        h("input", { class: "tin", value: E.group, style: "width:130px", onchange: e => { E.group = e.target.value; E.nameTouched = true; } }),
        h("span", { class: "muted" }, "/"),
        h("input", { class: "tin", value: E.name, style: "width:320px", onchange: e => { E.name = e.target.value; E.nameTouched = true; } }),
        h("span", { class: "muted" }, ".json"));
    const tabs = h("div", { class: "subtabs" },
      h("button", { class: E.mode === "visual" ? "on" : "", disabled: fam ? null : true, onclick: () => { E.mode = "visual"; render(); } }, fam ? "Visual" : "Visual (not for this type)"),
      h("button", { class: E.mode === "json" ? "on" : "", onclick: () => { E.mode = "json"; render(); } }, "JSON"));
    const body = h("div", { class: "ebody" });
    if (E.mode === "visual" && fam && E.st) body.append(visual(fam));
    else body.append(jsonEditor());
    const actions = h("div", { class: "agerow", style: "margin-top:14px" },
      h("button", { class: "btn primary", onclick: save }, E.id ? "Save" : "Create recipe"),
      E.id ? h("button", { class: "btn", onclick: () => removeRecipe(E.id, E.info) }, E.info.inJar ? "Disable recipe" : "Delete recipe") : null,
      h("button", { class: "btn", onclick: () => history.back() }, "Cancel"));
    page.append(h("div", null, h("a", { href: "#changes" }, "Changes"), " · ", h("a", { href: "javascript:history.back()" }, "← back")),
      h("h2", null, title + (E.id ? ": " + E.id : "")), h("div", { class: "agerow" }, typeSel), where, tabs, body,
      h("h2", null, "Preview"), previewBox(), actions);
    page.scrollTop = y;
    refreshPreview();
  }

  function visual(fam) {
    const st = E.st;
    if (fam === "seq") return seqVisual(st);
    const box = h("div", { class: "evis" });
    const setIn = i => v => { st.ins[i] = v; changed(); };
    const getIn = i => () => st.ins[i];
    const outEl = i => eslot(() => st.outs[i], v => { if (v) st.outs[i] = v; else st.outs.splice(i, 1); changed(); },
      { output: true, chance: !!procCfg(E.type).chance });
    if (fam === "grid" || fam === "shapeless") {
      const W = fam === "grid" ? st.w : 3, H = fam === "grid" ? st.h : 3;
      if (fam === "shapeless") { while (st.ins.length < 9) st.ins.push(null); }
      const g = h("div", { class: "grid", style: `grid-template-columns:repeat(${W},36px)` });
      for (let i = 0; i < W * H; i++) g.append(eslot(getIn(i), setIn(i)));
      const size = fam === "grid" ? h("div", { class: "agerow" },
        h("span", { class: "muted" }, "Grid"),
        sizeSel(W, E.type === "create:mechanical_crafting" ? 9 : 3, v => resize(v, H)), h("span", { class: "muted" }, "×"),
        sizeSel(H, E.type === "create:mechanical_crafting" ? 9 : 3, v => resize(W, v))) : h("div", { class: "muted" }, "Shapeless: order doesn't matter");
      box.append(size, h("div", { class: "body", style: "display:flex;gap:14px;align-items:center" }, g, h("div", { class: "glyph", style: "font-size:24px" }, "➜"), outEl(0)));
    } else if (fam === "cook" || fam === "stonecut") {
      box.append(h("div", { class: "body", style: "display:flex;gap:14px;align-items:center" }, eslot(getIn(0), setIn(0)), h("div", { class: "glyph", style: "font-size:24px" }, "➜"), outEl(0)));
      if (fam === "cook") box.append(h("div", { class: "agerow" },
        field("Cooking time (ticks)", st.meta.time ?? 200, v => { st.meta.time = +v; changed(); }),
        field("XP", st.meta.xp ?? 0.1, v => { st.meta.xp = +v; changed(); })));
    } else {
      const c = procCfg(E.type);
      const nIn = Math.max(c.ins || 1, 1), nOut = Math.max(c.outs || 1, 1);
      while (st.ins.length < Math.min(nIn, (st.ins.filter(Boolean).length || 0) + 1)) st.ins.push(null);
      const insRow = h("div", { class: "ins" });
      const count = Math.min(nIn, Math.max(st.ins.length, (c.labels || []).length || 1));
      const route = E.type === "createsifter:sifting" ? v => (isMesh(v) ? 1 : 0)
        : E.type === "create:filling" ? v => (isFluidSlot(v) ? 1 : 0) : null;
      const routeSet = (idx, v) => { st.ins[idx] = v; changed(); };
      for (let i = 0; i < count; i++) insRow.append(eslot(getIn(i), v => { st.ins[i] = v; if (!v && i >= (c.labels || []).length) st.ins.splice(i, 1); changed(); },
        { fluid: c.fluidIn, count: !c.astra && !c.fusion && !route && !c.oneEach, label: (c.labels || [])[i], route, routeSet, idx: i }));
      if (count < nIn && !(c.labels && c.labels.length >= nIn)) insRow.append(h("button", { class: "btn sm", title: "Add an ingredient slot", onclick: () => { st.ins.push(null); render(); } }, "+"));
      const outsRow = h("div", { class: "outs" });
      const oc = Math.min(nOut, Math.max(1, st.outs.length));
      for (let i = 0; i < oc; i++) outsRow.append(outEl(i));
      if (st.outs.length && st.outs.length < nOut) outsRow.append(h("button", { class: "btn sm", title: "Add an output", onclick: () => { outsRow.lastChild.before(eslot(() => null, v => { if (v) { st.outs.push(v); changed(); } }, { output: true, chance: !!c.chance })); } }, "+"));
      const m = typeMachine(E.type);
      box.append(h("div", { class: "body", style: "display:flex;gap:14px;align-items:center" }, insRow,
        h("div", { class: "arrow" }, m ? iconEl(m) : null, h("div", { class: "glyph" }, "➜")), outsRow));
      const fields = h("div", { class: "agerow" });
      if (c.heat) {
        const sel = h("select", { class: "tsel", onchange: () => { st.meta.heat = sel.value; changed(); } },
          ["none", "heated", "superheated"].map(v => h("option", { value: v }, v)));
        sel.value = st.meta.heat || "none";
        fields.append(h("label", { class: "chk" }, "Heat ", sel));
      }
      if (c.time) fields.append(field(c.astra ? "Time (ticks)" : "Processing time", st.meta.time ?? "", v => { st.meta.time = v === "" ? undefined : +v; changed(); }));
      if (c.energy) fields.append(field("Energy", st.meta.energy ?? (c.astra ? 20 : 1000), v => { st.meta.energy = +v; changed(); }));
      if (c.waterlogged) fields.append(h("label", { class: "chk" }, h("input", { type: "checkbox", checked: st.meta.waterlogged || null, onchange: e => { st.meta.waterlogged = e.target.checked; changed(); } }), " waterlogged"));
      if (c.keep) fields.append(h("label", { class: "chk" }, h("input", { type: "checkbox", checked: st.meta["keep held"] || null, onchange: e => { st.meta["keep held"] = e.target.checked; changed(); } }), " keep held item"));
      box.append(fields);
    }
    box.append(h("div", { class: "muted", style: "font-size:11px;margin-top:6px" }, "Drag items, #tags or recipe cards from anywhere onto a slot. Click a slot for options (count, chance, tag, alternatives). Right-click clears."));
    return box;
  }
  // ------------------------------------------------------------------ sequenced assembly editor
  function seqVisual(st) {
    const q = st.seq || (st.seq = emptySeq(st.outs[0]));
    const box = h("div", { class: "evis seqed" });
    const ch = () => { seqSync(st); changed(); };
    const itemOnly = (get, set, label) => eslot(() => (get() ? { i: get(), n: 1 } : null), v => {
      if (v && !v.i) { toast("This needs an item, not a fluid"); return; }
      set(v ? v.i : ""); ch();
    }, { output: true, label });
    // start: base -> transitional item, loops
    box.append(h("div", { class: "body", style: "display:flex;gap:14px;align-items:center;flex-wrap:wrap" },
      eslot(() => q.base, v => { q.base = v; ch(); }, { label: "starts as" }),
      h("div", { class: "glyph" }, "➜"),
      itemOnly(() => q.trans, v => { q.trans = v; }, "while in progress"),
      field("Loops", q.loops, v => { q.loops = Math.max(1, v | 0); ch(); }),
      h("span", { class: "muted", style: "font-size:11px" }, "The steps run in order, and the whole list repeats this many times.")));
    // steps
    const list = h("div", { class: "seqsteps" });
    const types = seqStepTypes();
    q.steps.forEach((stp, i) => {
      const c = seqCfg(stp.type);
      const sel = h("select", { class: "tsel", title: "What this step does" },
        seqStepTypes(stp.type).map(t => h("option", { value: t }, (seqCfg(t).label || typeLabel(t)) + "  ·  " + t)));
      sel.value = stp.type;
      sel.addEventListener("change", () => {
        const n = seqCfg(sel.value);
        stp.type = sel.value;
        if (!n.held) { stp.held = null; stp.keep = false; }
        if (!n.fluid) stp.fluid = null;
        if (!n.energy) stp.energy = null; else if (stp.energy == null) stp.energy = 1000;
        if (!n.time) stp.time = null;
        ch();
      });
      const row = h("div", { class: "seqstep" }, h("b", { class: "seqn" }, i + 1), sel);
      if (c.held) row.append(eslot(() => stp.held, v => { if (v && isFluidSlot(v)) { toast("Deployers hold items, not fluids"); return; } stp.held = v; ch(); }, { label: "held item" }),
        h("label", { class: "chk" }, h("input", { type: "checkbox", checked: stp.keep || null, onchange: e => { stp.keep = e.target.checked; ch(); } }), " keep held item"));
      if (c.fluid) row.append(eslot(() => stp.fluid, v => { if (v && !isFluidSlot(v)) { toast("Drop a fluid (or its bucket's fluid) here"); return; } stp.fluid = v; ch(); }, { label: "fluid", fluid: true }));
      if (c.energy) row.append(field("Energy", stp.energy ?? 1000, v => { stp.energy = +v || 1000; ch(); }));
      if (c.time) row.append(field("Time (ticks)", stp.time ?? "", v => { stp.time = v === "" ? null : +v; ch(); }));
      if (!SEQ_STEPS[stp.type]) row.append(h("span", { class: "muted", style: "font-size:11px" }, "edit this step's own fields in the JSON tab"));
      row.append(h("span", { style: "flex:1" }),
        h("button", { class: "btn sm", title: "Move up", disabled: i ? null : true, onclick: () => { q.steps.splice(i - 1, 0, q.steps.splice(i, 1)[0]); ch(); } }, "↑"),
        h("button", { class: "btn sm", title: "Move down", disabled: i < q.steps.length - 1 ? null : true, onclick: () => { q.steps.splice(i + 1, 0, q.steps.splice(i, 1)[0]); ch(); } }, "↓"),
        h("button", { class: "btn sm", title: "Copy this step", onclick: () => { q.steps.splice(i + 1, 0, clone(stp)); ch(); } }, "⧉"),
        h("button", { class: "btn sm", title: "Remove this step", onclick: () => { q.steps.splice(i, 1); ch(); } }, "×"));
      list.append(row);
    });
    const addSel = h("select", { class: "tsel" }, h("option", { value: "" }, "+ Add a step…"), types.map(t => h("option", { value: t }, seqCfg(t).label || typeLabel(t))));
    addSel.addEventListener("change", () => {
      if (!addSel.value) return;
      q.steps.push({ type: addSel.value, held: null, fluid: null, energy: seqCfg(addSel.value).energy ? 1000 : null, time: null, keep: false });
      ch();
    });
    box.append(h("h3", null, "Steps"), list, addSel);
    // results: weighted, one is picked per finished item
    const total = q.results.reduce((a, o) => a + (o.i ? +o.w || 0 : 0), 0) || 1;
    const res = h("div", { class: "seqres" });
    q.results.forEach((o, i) => {
      res.append(h("div", { class: "seqstep" },
        eslot(() => (o.i ? { i: o.i, n: o.n } : null), v => { if (v && !v.i) { toast("Results must be items"); return; } if (v) { o.i = v.i; o.n = v.n || 1; } else q.results.splice(i, 1); ch(); }, { output: true }),
        field("Weight", o.w, v => { o.w = Math.max(0, +v || 0); ch(); }),
        h("span", { class: "muted" }, o.i ? `${Math.round((+o.w || 0) / total * 1000) / 10}% of finished items` : ""),
        h("span", { style: "flex:1" }),
        h("button", { class: "btn sm", title: "Remove this result", onclick: () => { q.results.splice(i, 1); ch(); } }, "×")));
    });
    res.append(h("button", { class: "btn sm", onclick: () => { q.results.push({ i: "", n: 1, w: 1 }); render(); } }, "+ Add a result"));
    box.append(h("h3", null, "Results"), h("div", { class: "muted", style: "font-size:11px" }, "Each finished item becomes one of these, picked by weight. Extra results with small weights are the scrap Create gives sometimes."), res);
    box.append(h("div", { class: "muted", style: "font-size:11px;margin-top:6px" }, "Drag items, #tags or recipe cards onto a slot. Click a slot for options. Right-click clears. Every step works on the in-progress item; the studio writes it into each step for you."));
    return box;
  }
  function seqIssues(j) {
    const out = [];
    if (!j || j.type !== SEQ) return out;
    if (!j.ingredient || !Object.keys(j.ingredient).length) out.push(["bad", "Sequenced assembly needs a starting item."]);
    const t = (j.transitionalItem || {}).item;
    if (!t || t === "minecraft:air") out.push(["bad", "Pick the in-progress (transitional) item."]);
    else if (S.d.items[t] && (S.d.items[t].x || S.d.items[t].u)) out.push(["bad", `Unknown or unloaded transitional item: ${t}`]);
    const seq = j.sequence || [];
    if (!seq.length) out.push(["bad", "Add at least one step."]);
    seq.forEach((s, i) => {
      const c = seqCfg(s.type), n = (s.ingredients || []).length;
      if (c.held && n < 2) out.push(["bad", `Step ${i + 1} (deploy) needs a held item.`]);
      if (c.fluid && n < 2) out.push(["bad", `Step ${i + 1} (fill) needs a fluid.`]);
      if (!SEQ_STEPS[s.type]) out.push(["warn", `Step ${i + 1} uses ${s.type}: not one of the step types this studio knows Create accepts. Check it in game.`]);
    });
    if (!(j.results || []).length) out.push(["bad", "Add at least one result."]);
    if ((j.loops || 1) < 1) out.push(["bad", "Loops must be 1 or more."]);
    return out;
  }
  function sizeSel(v, max, on) {
    const s = h("select", { class: "tsel", onchange: () => on(+s.value) }, Array.from({ length: max }, (_, i) => h("option", { value: i + 1 }, i + 1)));
    s.value = v; return s;
  }
  function resize(W, H) {
    const st = E.st, cells = new Array(W * H).fill(null);
    for (let y = 0; y < Math.min(H, st.h); y++) for (let x = 0; x < Math.min(W, st.w); x++) cells[y * W + x] = st.ins[y * st.w + x];
    st.ins = cells; st.w = W; st.h = H; changed();
  }
  function field(label, val, on) {
    const i = h("input", { class: "tin", value: val, style: "width:90px" });
    i.addEventListener("change", () => on(i.value));
    return h("label", { class: "chk" }, label + " ", i);
  }
  function jsonEditor() {
    const ta = h("textarea", { class: "json ejson", spellcheck: "false" });
    ta.value = JSON.stringify(E.json, null, 2);
    const err = h("div", { class: "bad", style: "min-height:16px;font-size:12px" });
    let t = null;
    ta.addEventListener("input", () => {
      clearTimeout(t);
      t = setTimeout(async () => {
        try { E.json = JSON.parse(ta.value); err.textContent = ""; } catch (e) { err.textContent = e.message; return; }
        await syncFromJson();
        refreshPreview();
      }, 350);
    });
    return h("div", null, ta, err);
  }

  // ------------------------------------------------------------------ preview + validation
  let pv = null;
  function previewBox() { pv = h("div", { class: "epreview" }, h("div", { class: "muted" }, "…")); return pv; }
  let pvTimer = null;
  function refreshPreview() {
    clearTimeout(pvTimer);
    pvTimer = setTimeout(async () => {
      if (!pv || !E.json) return;
      const res = await fetch("/api/normalize", { method: "POST", body: JSON.stringify(E.json) }).then(r => r.json()).catch(e => ({ error: String(e) }));
      pv.innerHTML = "";
      if (res.error) { pv.append(h("div", { class: "bad" }, res.error)); return; }
      const r = { ...res.recipe, id: E.id || (E.name ? `quicreate:${E.group}/${E.name}` : "(new)"), src: "preview", origin: "quicreate" };
      E.preview = r;
      pv.append(cardEl(r, { preview: true }));
      const issues = validate(r);
      pv.append(h("div", { class: "eissues" }, issues.length ? issues.map(x => h("div", { class: x[0] }, x[1])) : h("div", { class: "ok" }, "No problems found.")));
      const a = agePreview(r); if (a) pv.append(a);
    }, 150);
  }
  // Shaped grids: the game rejects a key letter the pattern never uses, and a pattern letter the key lacks.
  function gridBodies(j) {
    if (!j || typeof j !== "object") return [];
    if (j.type === "forge:conditional") return (j.recipes || []).map(a => a && a.recipe).filter(Boolean);
    return [j];
  }
  function keyCheck(j) {
    const unused = new Set(), missing = new Set();
    for (const d of gridBodies(j)) {
      if (!Array.isArray(d.pattern) || !d.key || typeof d.key !== "object") continue;
      const used = new Set(d.pattern.join("").replace(/ /g, ""));
      for (const k of Object.keys(d.key)) if (!used.has(k)) unused.add(k);
      for (const c of used) if (!(c in d.key)) missing.add(c);
    }
    return { unused: [...unused].sort(), missing: [...missing].sort() };
  }
  function cleanKeys(j) {
    // drop key letters the pattern never uses; returns the letters removed
    const gone = new Set();
    for (const d of gridBodies(j)) {
      if (!Array.isArray(d.pattern) || !d.key || typeof d.key !== "object") continue;
      const used = new Set(d.pattern.join(""));
      for (const k of Object.keys(d.key)) if (!used.has(k)) { delete d.key[k]; gone.add(k); }
    }
    return [...gone].sort();
  }
  function validate(r) {
    const out = [];
    out.push(...seqIssues(E && E.json));
    const kc = keyCheck(E && E.json);
    if (kc.unused.length) out.push(["bad", `Key letter${kc.unused.length > 1 ? "s" : ""} ${kc.unused.map(x => `"${x}"`).join(", ")} not used in the pattern: the game won't load this recipe. Removed when you save.`]);
    if (kc.missing.length) out.push(["bad", `Pattern letter${kc.missing.length > 1 ? "s" : ""} ${kc.missing.map(x => `"${x}"`).join(", ")} missing from the key: the game won't load this recipe.`]);
    const known = k => S.d.items[k] && !S.d.items[k].x && !S.d.items[k].u;
    const slots = [...r.in.filter(Boolean), ...((r.steps || []).flatMap(s => s.in))];
    if (!slots.length) out.push(["bad", "No ingredients."]);
    if (!r.out.length && !r.meta.station && r.type !== SEQ) out.push(["bad", "No output."]);
    for (const s of slots) for (const o of s.o) {
      if (o.i && !known(o.i)) out.push(["bad", `Unknown or unloaded item: ${o.i}`]);
      if (o.t && !(S.d.tags[o.t] || []).length) out.push(["bad", `Empty or unknown tag: #${o.t}`]);
      if (o.f && !S.d.fluids[o.f]) out.push(["warn", `Fluid not seen elsewhere in the pack: ${o.f}`]);
    }
    for (const o of r.out) {
      if (o.i === "minecraft:air") out.push(["bad", "Output is empty."]);
      else if (o.i && !known(o.i)) out.push(["bad", `Unknown or unloaded output: ${o.i}`]);
    }
    if (r.generic) out.push(["warn", "This type uses the generic reader: check the JSON carefully."]);
    if (window.Conflicts) {
      for (const c of Conflicts.against(r)) out.push(["warn", (c.tie ? `Ties with ${c.winner.id} in the ${c.machine} (${c.sizes[0]} items each).` : `In the ${c.machine}, ${c.winner.id} (${c.sizes[1]} items) runs instead of this (${c.sizes[0]}) whenever the basin holds enough for it.`) + " " + Conflicts.FIX]);
      for (const c of Conflicts.beats(r)) if (!c.tie) out.push(["warn", `This would run instead of ${c.loser.id} in the ${c.machine} (${c.sizes[1]} vs ${c.sizes[0]} items). Name it …_manual_only to keep it out of machines.`]);
    }
    if (r.type.startsWith("cards:")) out.push(["bad", "JEI display only: the Cards mod hard-codes this machine in Java, so this file changes what JEI shows, not the game."]);
    if (r.type === "create:filling") {
      const [item, fluid] = r.in;
      if (!item || isFluidSlot(item)) out.push(["bad", "Filling needs an item to fill."]);
      if (!fluid || !isFluidSlot(fluid)) out.push(["bad", "Filling needs a fluid."]);
    }
    if (r.type === "create:deploying" || r.type === "create:item_application") {
      if (r.in.filter(Boolean).length !== 2) out.push(["bad", "Needs exactly two items: the one worked on, then the held item."]);
      if (r.in.some(s => s && isFluidSlot(s))) out.push(["bad", "Deployers can't use fluids."]);
    }
    if (r.type === "ad_astra:alloying" && r.in.filter(Boolean).length > 4) out.push(["bad", "The alloying blender only has 4 input slots."]);
    if (r.type === "createsifter:sifting") {
      const [block, mesh] = r.in;
      if (!mesh || !isMesh(mesh)) out.push(["bad", "Sifting needs a mesh (an item from #createsifter:meshes) in the mesh slot."]);
      if (!block) out.push(["bad", "Sifting needs a block to sift."]);
      else if (isMesh(block)) out.push(["bad", "The block slot holds a mesh: the sifter would treat it as the mesh."]);
      if (r.in.filter(Boolean).length > 2) out.push(["warn", "The sifter only uses one block and one mesh; extra ingredients are ignored."]);
    }
    // duplicate of an existing recipe?
    const sig = JSON.stringify([r.type, r.in.map(s => s && s.o), r.out]);
    for (const x of S.d.recipes) if (x.id !== E.id && JSON.stringify([x.type, x.in.map(s => s && s.o), x.out]) === sig) { out.push(["warn", `Same as existing recipe ${x.id}`]); break; }
    const deps = new Set(S.d.quicreateDeps);
    const ns = new Set([...slots.flatMap(s => s.o.filter(o => o.i).map(o => o.i.split(":")[0])), ...r.out.filter(o => o.i).map(o => o.i.split(":")[0])]);
    const need = [...ns].filter(n => !["minecraft", "forge", "quicreate"].includes(n) && !deps.has(n));
    if (need.length) out.push(["muted", `Will get forge:mod_loaded conditions for: ${need.join(", ")}`]);
    return out;
  }
  function agePreview(r) {
    if (!window.Tech || !Tech.state.age.size || !r.out[0]) return null;
    const T = Tech.state;
    let worst = 0, via = null;
    for (const s of r.in) {
      if (!s) continue;
      let best = Infinity, bk = null;
      for (const k of slotKeys(s)) { const a = T.age.get(k) ?? 0; if (a < best) { best = a; bk = k; } }
      if (best > worst) { worst = best; via = bk; }
    }
    const k = r.out[0].i || "fluid:" + r.out[0].f;
    const floor = T.floor ? (T.floor.get(k) || 0) : 0;
    const thisAge = Math.max(worst, floor), cur = T.age.get(k);
    let mask = 0n;
    for (const s of r.in) { if (!s) continue; let m = null; for (const o of slotKeys(s)) { const n = T.needs.get(o); if (n == null) continue; m = m === null ? n : (m & n); } if (m) mask |= m; }
    const tier = Tech.circTier(mask);
    return h("div", { class: "agerow" }, h("span", { class: "muted" }, "With this recipe:"), h("span", { class: "agebadge", style: `background:${Tech.ageColor(thisAge)}` }, Tech.ageName(thisAge)),
      via ? h("span", { class: "muted" }, "(set by " + nameOf(via) + ")") : null,
      h("span", { class: "muted" }, " · item is currently"), h("span", { class: "agebadge", style: `background:${Tech.ageColor(cur)}` }, Tech.ageName(cur)),
      tier >= 0 ? [h("span", { class: "muted" }, " · circuit tier"), h("span", { class: "circbadge", style: `color:${T.circ[tier].color};border-color:${T.circ[tier].color}` }, T.circ[tier].name)] : null);
  }

  // ------------------------------------------------------------------ actions
  async function post(url, body) {
    const r = await fetch(url, { method: "POST", body: JSON.stringify(body) });
    return { status: r.status, ...(await r.json()) };
  }
  async function save() {
    const gone = cleanKeys(E.json);
    if (gone.length) { toast(`Removed unused key letter${gone.length > 1 ? "s" : ""} ${gone.join(", ")}`); await syncFromJson(); }
    const issues = E.preview ? validate(E.preview).filter(x => x[0] === "bad") : [];
    if (issues.length && !confirm("There are problems:\n\n" + issues.map(x => "• " + x[1]).join("\n") + "\n\nSave anyway?")) return;
    const body = { json: E.json };
    if (E.id) { body.id = E.id; body.mtime = E.info.mtime; } else { body.group = E.group; body.name = E.name; }
    let res = await post("/api/edit/save", body);
    if (res.status === 409) {
      if (!confirm(res.error + (res.current ? "\n\nIts current content:\n" + res.current.slice(0, 800) : "") + "\n\nOverwrite it with your version?")) return;
      if (E.id) { const info = await fetch("/api/edit/info?id=" + encodeURIComponent(E.id)).then(r => r.json()); body.mtime = info.mtime; res = await post("/api/edit/save", body); }
      else { toast("Pick another name."); return; }
    }
    if (res.error) { toast("Save failed: " + res.error, true); return; }
    toast(`Saved ${res.rel}` + (res.conditionsAdded && res.conditionsAdded.length ? ` (added mod_loaded: ${res.conditionsAdded.join(", ")})` : ""));
    const out = E.preview && E.preview.out[0];
    await reload();
    go("item", out ? (out.i || "fluid:" + out.f) : "");
  }
  async function removeRecipe(id, info) {
    info = info || await fetch("/api/edit/info?id=" + encodeURIComponent(id)).then(r => r.json());
    const how = info.inJar ? `This writes a forge:false override at ${info.rel} so the recipe no longer loads.` : `This deletes ${info.rel} from Quicreate.`;
    if (!confirm(`Remove ${id}?\n\n${how}\nA backup is kept and you can revert it on the Changes page.`)) return;
    const res = await post("/api/edit/remove", { id, mtime: info.mtime });
    if (res.error) { toast("Remove failed: " + res.error, true); return; }
    toast(`Removed ${id} (${res.how})`);
    await reload();
    route();
  }
  async function restoreRecipe(id) {
    const info = await fetch("/api/edit/info?id=" + encodeURIComponent(id)).then(r => r.json());
    if (!confirm(`Restore ${id}?\n\nThis deletes Quicreate's override ${info.rel} so the mod's own recipe loads again.`)) return;
    const res = await post("/api/edit/restore", { id, mtime: info.mtime });
    if (res.error) { toast("Restore failed: " + res.error, true); return; }
    toast(`Restored ${id}`);
    await reload(); route();
  }
  async function reload() {
    const keep = location.hash;
    await load();
    if (location.hash !== keep) location.hash = keep;
  }

  // ------------------------------------------------------------------ changes page
  async function changesPage() {
    const page = $("#page"); page.innerHTML = "";
    const [list, worlds] = await Promise.all([fetch("/api/edit/changes").then(r => r.json()), fetch("/api/worlds").then(r => r.json())]);
    const live = list.filter(c => !c.reverted);
    const ws = h("select", { class: "tsel" }, worlds.map(w => h("option", { value: w }, w)));
    page.append(h("h2", null, `Changes (${live.length} active, ${list.length - live.length} reverted)`),
      h("div", { class: "muted", style: "max-width:900px;margin-bottom:10px" }, "Every recipe and loot table the studio wrote into the Quicreate source. Nothing is committed: review with git, then build with update-and-build.ps1. Revert puts the file back exactly as it was (from the backup)."),
      h("div", { class: "agerow" }, h("b", null, "Test without building:"), worlds.length ? ws : h("span", { class: "muted" }, "no worlds found in the instance"),
        worlds.length ? h("button", { class: "btn", onclick: async () => { const r = await post("/api/world/sync", { world: ws.value }); toast(r.error ? "Sync failed: " + r.error : `Copied ${r.files} file(s) into ${ws.value}/datapacks/quicreate-studio. In game: /reload`, !!r.error); } }, "Sync changes to test world") : null,
        worlds.length ? h("button", { class: "btn", onclick: async () => { const r = await post("/api/world/unsync", { world: ws.value }); toast(r.error ? r.error : "Removed the test datapack (run /reload)"); } }, "Remove test datapack") : null),
      h("table", { class: "t" }, h("tr", null, h("th", null, "When"), h("th", null, "What"), h("th", null, "File"), h("th", null, "Recipe / table"), h("th", null, "")),
        list.slice().reverse().map(c => h("tr", { style: c.reverted ? "opacity:.5" : "" },
          h("td", { class: "mono" }, c.time), h("td", null, (c.rel.includes("/loot_tables/")
            ? { create: "created table", modify: "edited table", disable: "turned off table (no pools)", delete: "deleted table", restore: "restored mod table" }
            : { create: "created", modify: "edited", disable: "disabled (forge:false)", delete: "deleted", restore: "restored mod recipe" })[c.action] || c.action),
          h("td", { class: "mono" }, c.rel), h("td", null, c.id ? h("a", { href: (c.rel.includes("/loot_tables/") ? "#loot=" : "#edit=") + c.id }, c.id) : ""),
          h("td", null, c.reverted ? h("span", { class: "muted" }, "reverted " + c.reverted) : h("button", { class: "btn sm", onclick: async () => {
            if (!confirm(`Revert this change to ${c.rel}?`)) return;
            const r = await post("/api/edit/revert", { n: c.n });
            if (r.error) { toast("Revert failed: " + r.error, true); return; }
            toast("Reverted " + c.rel); await reload(); changesPage();
          } }, "Revert"))))));
  }

  function toast(msg, bad) {
    const t = h("div", { class: "toast" + (bad ? " bad" : "") }, msg);
    document.body.append(t);
    setTimeout(() => t.remove(), bad ? 9000 : 5000);
  }

  return { openEdit, openNew, removeRecipe, restoreRecipe, changesPage, toast, _test: { stateFrom, write, family, validate, seqFrom } };
})();
window.Edit = Edit;
