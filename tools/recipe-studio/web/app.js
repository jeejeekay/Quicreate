/* Quicreate Recipe Studio, stage 1: read-only browser. */
"use strict";

const S = {
  d: null,            // payload from /api/index
  byOut: new Map(),   // key -> [recipe index]
  byIn: new Map(),    // key -> [recipe index]
  lootOut: new Map(), // item -> [{table, pool, entry}]
  lootSelf: new Map(),// item -> table (block drops itself)
  modOut: new Map(),  // item -> [modifier]
  removedBy: new Map(), // item -> [removed entry with r]
  tagsOf: new Map(),  // item -> [tag]
  keys: [],           // all item + fluid keys for the grid
  anim: new Set(),
  sel: null,
  tick: 0,
};

// ------------------------------------------------------------------ helpers
const $ = (s, el = document) => el.querySelector(s);
function h(tag, attrs, ...kids) {
  const el = document.createElement(tag);
  if (attrs) for (const [k, v] of Object.entries(attrs)) {
    if (v == null || v === false) continue;
    if (k === "class") el.className = v;
    else if (k === "style") el.style.cssText = v;
    else if (k.startsWith("on")) el.addEventListener(k.slice(2), v);
    else if (k === "html") el.innerHTML = v;
    else el.setAttribute(k, v === true ? "" : v);
  }
  for (const k of kids.flat(Infinity)) {
    if (k == null || k === false) continue;
    el.append(k instanceof Node ? k : document.createTextNode(String(k)));
  }
  return el;
}
function setDrag(e, obj) {
  e.dataTransfer.setData("text/x-studio", JSON.stringify(obj));
  e.dataTransfer.setData("text/plain", obj.key || obj.id || obj.tag || "");
  e.dataTransfer.effectAllowed = "copy";
  hideTip();
}
function push(map, k, v) { let a = map.get(k); if (!a) map.set(k, a = []); a.push(v); }
const isFluid = k => k.startsWith("fluid:");
const fid = f => "fluid:" + f;
function nameOf(k) {
  if (isFluid(k)) { const f = S.d.fluids[k.slice(6)]; return f ? f.n + " (fluid)" : k.slice(6); }
  const it = S.d.items[k]; return it ? it.n : k;
}
const modOf = k => (isFluid(k) ? k.slice(6) : k).split(":")[0];
const pct = p => p >= 0.995 ? Math.round(p * 100) + "%" : p >= 0.1 ? (p * 100).toFixed(0) + "%"
  : p >= 0.01 ? (p * 100).toFixed(1) + "%" : (p * 100).toFixed(2) + "%";
const ticks = t => t >= 20 ? (t / 20).toFixed(t % 20 ? 1 : 0) + "s" : t + "t";

// ------------------------------------------------------------------ type info
const TYPES = {
  "minecraft:crafting_shaped": ["Crafting", "minecraft:crafting_table"],
  "minecraft:crafting_shapeless": ["Crafting (shapeless)", "minecraft:crafting_table"],
  "minecraft:smelting": ["Smelting", "minecraft:furnace"],
  "minecraft:blasting": ["Blasting", "minecraft:blast_furnace"],
  "minecraft:smoking": ["Smoking", "minecraft:smoker"],
  "minecraft:campfire_cooking": ["Campfire", "minecraft:campfire"],
  "minecraft:stonecutting": ["Stonecutting", "minecraft:stonecutter"],
  "minecraft:smithing_transform": ["Smithing", "minecraft:smithing_table"],
  "minecraft:smithing_trim": ["Smithing trim", "minecraft:smithing_table"],
  "create:mixing": ["Mixing", "create:mechanical_mixer"],
  "create:compacting": ["Compacting", "create:mechanical_press"],
  "create:pressing": ["Pressing", "create:mechanical_press"],
  "create:milling": ["Milling", "create:millstone"],
  "create:crushing": ["Crushing", "create:crushing_wheel"],
  "create:deploying": ["Deploying", "create:deployer"],
  "create:filling": ["Filling", "create:spout"],
  "create:emptying": ["Draining", "create:item_drain"],
  "create:item_application": ["Item application", "create:deployer"],
  "create:mechanical_crafting": ["Mechanical crafting", "create:mechanical_crafter"],
  "create:sequenced_assembly": ["Sequenced assembly", "create:mechanical_press"],
  "create:cutting": ["Sawing", "create:mechanical_saw"],
  "create:splashing": ["Bulk washing", "create:encased_fan"],
  "create:haunting": ["Bulk haunting", "create:encased_fan"],
  "create:sandpaper_polishing": ["Sandpaper polishing", "create:sand_paper"],
  "createsifter:sifting": ["Sifting", "createsifter:sifter"],
  "create_new_age:energising": ["Energising", "create_new_age:basic_energiser"],
  "create_mechanical_extruder:extruding": ["Extruding", "create_mechanical_extruder:mechanical_extruder"],
  "ad_astra:alloying": ["Alloying", "ad_astra:etrionic_blast_furnace"],
  "ad_astra:compressing": ["Compressing", "ad_astra:compressor"],
  "ad_astra:nasa_workbench": ["NASA workbench", "ad_astra:nasa_workbench"],
  "ad_astra:space_station_recipe": ["Space station", null],
  "ad_astra:cryo_freezing": ["Cryo freezing", "ad_astra:cryo_freezer"],
  "ad_astra:oxygen_loading": ["Oxygen loading", "ad_astra:oxygen_loader"],
  "ad_astra:refining": ["Fuel refining", "ad_astra:fuel_refinery"],
  "cataclysm:weapon_fusion": ["Weapon fusion", "cataclysm:mechanical_fusion_anvil"],
  "cataclysm:amethyst_bless": ["Amethyst blessing", "cataclysm:altar_of_amethyst"],
  "create_mob_spawners:spawning": ["Mob spawning", "create_mob_spawners:mechanical_spawner"],
};
function typeLabel(t) {
  if (TYPES[t]) return TYPES[t][0];
  const [ns, p] = t.split(":");
  return (p || t).replace(/[_/]/g, " ").replace(/\b\w/g, c => c.toUpperCase()) + (ns ? ` (${ns})` : "");
}
function typeMachine(t) {
  const m = TYPES[t] && TYPES[t][1];
  return m && S.d.items[m] ? m : null;
}

// ------------------------------------------------------------------ icons
// After Reindex, texture and icon addresses get a new ?v= so the browser fetches the changed pictures (they are
// cached for an hour otherwise).
let TEXV = 0;
const texV = () => (TEXV ? "?v=" + TEXV : "");
const texUrl = t => "/tex/" + t.replace(":", "/") + ".png" + texV();
const imgCache = new Map();
function loadImg(src) {
  if (!imgCache.has(src)) imgCache.set(src, new Promise(res => {
    const i = new Image(); i.onload = () => res(i); i.onerror = () => res(null); i.src = src;
  }));
  return imgCache.get(src);
}
const cubeCache = new Map();
function cubeUrl(key, t) {
  if (!cubeCache.has(key)) cubeCache.set(key, (async () => {
    const [top, left, right] = await Promise.all(t.map(x => loadImg(texUrl(x))));
    const c = document.createElement("canvas"); c.width = c.height = 64;
    const g = c.getContext("2d"); g.imageSmoothingEnabled = false;
    const face = (img, m, shade) => {
      if (!img) return;
      const w = img.width, sz = Math.min(img.width, img.height);
      g.setTransform(m[0] / sz, m[1] / sz, m[2] / sz, m[3] / sz, m[4], m[5]);
      g.drawImage(img, 0, 0, w, sz, 0, 0, sz, sz);
      if (shade) { g.fillStyle = `rgba(0,0,0,${shade})`; g.fillRect(0, 0, sz, sz); }
    };
    face(top, [28, 14, -28, 14, 32, 4], 0);
    face(left, [28, 14, 0, 28, 4, 18], 0.22);
    face(right, [28, -14, 0, 28, 32, 32], 0.40);
    g.setTransform(1, 0, 0, 1, 0, 0);
    return c.toDataURL();
  })());
  return cubeCache.get(key);
}
const FLUID_COLORS = { water: "#3f76e4", lava: "#e8641e", milk: "#f4f4f4", oxygen: "#bfe6ff",
  hydrogen: "#ffe7ff", fuel: "#e8c33a", oil: "#2b2b2b", cryo_fuel: "#7ad7ff", honey: "#e89b1e",
  chocolate: "#6b3b1f", tea: "#a0632b", potion: "#c34ed8" };
function iconEl(key, big) {
  const cls = "ic" + (big ? " big" : "");
  if (isFluid(key)) {
    const f = S.d.fluids[key.slice(6)];
    if (f && f.b) { const el = iconEl(f.b, big); return el; }
    const p = key.slice(6).split(":")[1] || "";
    const col = FLUID_COLORS[p] || "#7a9ab8";
    return h("div", { class: cls + " fluid", style: `background:${col}` });
  }
  const it = S.d.items[key];
  const ic = it ? it.ic : { k: "none" };
  if (ic.k === "img") {
    return h("div", { class: cls + " img", style: `background-image:url('/icon/${key.replace(":", "/")}.png${texV()}')` });
  }
  if (ic.k === "flat") {
    const bg = ic.t.slice().reverse().map(t => `url('${texUrl(t)}')`).join(",");
    return h("div", { class: cls, style: `background-image:${bg}` });
  }
  if (ic.k === "model" && window.ModelIcons) {
    const el = h("div", { class: cls + " cube" });
    ModelIcons.request(key).then(u => {
      if (u) el.style.backgroundImage = `url('${u}')`;
      else if (ic.t) cubeUrl(key, ic.t).then(c => { el.style.backgroundImage = `url('${c}')`; });
    });
    return el;
  }
  if (ic.k === "cube" || ic.k === "model") {
    const el = h("div", { class: cls + " cube" });
    cubeUrl(key, ic.t).then(u => { el.style.backgroundImage = `url('${u}')`; });
    return el;
  }
  const short = key.split(":")[1] || key;
  return h("div", { class: cls + " none" }, short.slice(0, 10));
}

// lazy icons for the big grid
const io = new IntersectionObserver(ents => {
  for (const e of ents) if (e.isIntersecting) {
    const cell = e.target; io.unobserve(cell);
    cell.append(iconEl(cell.dataset.k));
  }
}, { root: null, rootMargin: "200px" });

// ------------------------------------------------------------------ tooltip
const tip = () => $("#tip");
function showTip(ev, key, extra) {
  const t = tip(); t.innerHTML = "";
  t.append(h("div", null, nameOf(key)));
  if (extra) t.append(h("div", { class: "ttag" }, extra));
  t.append(h("div", { class: "tid" }, isFluid(key) ? key.slice(6) : key));
  t.append(h("div", { class: "tmod" }, modOf(key)));
  t.style.display = "block"; moveTip(ev);
}
function moveTip(ev) {
  const t = tip();
  const x = Math.min(ev.clientX + 14, innerWidth - t.offsetWidth - 6);
  const y = Math.min(ev.clientY + 14, innerHeight - t.offsetHeight - 6);
  t.style.left = x + "px"; t.style.top = y + "px";
}
const hideTip = () => { tip().style.display = "none"; };

// ------------------------------------------------------------------ data indexing
function optKeys(o) {
  if (o.i) return [o.i];
  if (o.f) return [fid(o.f)];
  if (o.t) return S.d.tags[o.t] || [];
  if (o.ft) return (S.d.fluidTags[o.ft] || []).map(fid);
  return [];
}
function slotKeys(s) {
  if (!s) return [];
  const out = [];
  for (const o of s.o) out.push(...optKeys(o));
  return [...new Set(out)];
}
function allInSlots(r) {
  const a = r.in.filter(Boolean);
  return a;
}
function buildIndexes() {
  const d = S.d;
  S.byOut.clear(); S.byIn.clear(); S.lootOut.clear(); S.lootSelf.clear(); S.modOut.clear();
  S.removedBy.clear(); S.tagsOf.clear();
  S.anim = new Set(d.anim);
  S.rById = new Map(d.recipes.map(r => [r.id, r]));
  d.recipes.forEach((r, i) => {
    for (const o of r.out) push(S.byOut, o.i || fid(o.f), i);
    const seen = new Set();
    for (const s of allInSlots(r)) for (const k of slotKeys(s)) if (!seen.has(k)) { seen.add(k); push(S.byIn, k, i); }
  });
  for (const x of d.removed) if (x.r) for (const o of x.r.out) push(S.removedBy, o.i || fid(o.f), x);
  for (const [tid, t] of Object.entries(d.loot)) {
    const [ns, path] = tid.split(":");
    t.pools.forEach((p, pi) => p.e.forEach(e => {
      let ks = [];
      if (e.k === "item" && e.id) ks = [e.id];
      else if (e.k === "tag" && e.id) ks = d.tags[e.id] || [];
      for (const k of ks) {
        if (path.startsWith("blocks/") && k === ns + ":" + path.slice(7)) { S.lootSelf.set(k, tid); continue; }
        push(S.lootOut, k, { table: tid, pool: p, pi, e });
      }
    }));
  }
  for (const m of d.modifiers) for (const it of m.items) push(S.modOut, it, m);
  for (const [tid, list] of Object.entries(d.tags)) for (const k of list) push(S.tagsOf, k, tid);
  const keys = Object.keys(d.items).filter(k => !d.items[k].x);
  for (const f of Object.keys(d.fluids)) keys.push(fid(f));
  S.keys = keys.sort((a, b) => {
    const ma = modOf(a), mb = modOf(b);
    if (ma !== mb) return ma === "minecraft" ? -1 : mb === "minecraft" ? 1 : ma < mb ? -1 : 1;
    return a < b ? -1 : 1;
  });
}

// ------------------------------------------------------------------ grid / search
function matches(k, q) {
  if (!q.length) return true;
  for (const tok of q) {
    if (tok.startsWith("@")) { if (!modOf(k).includes(tok.slice(1))) return false; }
    else if (tok.startsWith("#")) {
      const t = tok.slice(1); const tags = S.tagsOf.get(k) || [];
      if (!tags.some(x => x.includes(t))) return false;
    } else {
      const n = nameOf(k).toLowerCase();
      if (!n.includes(tok) && !k.includes(tok)) return false;
    }
  }
  return true;
}
let gridTimer = null;
function renderGrid() {
  const qraw = $("#search").value.trim().toLowerCase();
  const q = qraw ? qraw.split(/\s+/) : [];
  const only = $("#onlyRecipes").checked;
  const grid = $("#grid"); grid.innerHTML = "";
  const visible = [];
  let nHidden = 0;
  for (const k of S.keys) {
    if (only && !S.byOut.has(k)) continue;
    if (!matches(k, q)) continue;
    if (window.Tech && Tech.active() && !Tech.pass(k)) continue;
    if (window.Groups && Groups.hidden(k)) { nHidden++; continue; }
    visible.push(k);
  }
  // families collapse into one cell each (groups.js); flat while searching or filtering by age/material
  const cells = window.Groups ? Groups.layout(visible, q) : visible.map(k => ({ k }));
  const frag = document.createDocumentFragment();
  for (const c of cells) {
    const cell = h("div", { class: "cell" + (c.k === S.sel ? " sel" : ""), "data-k": c.k, draggable: "true" });
    if (window.Tech) Tech.decorateCell(cell, c.k);
    if (window.Groups) Groups.decorate(cell, c);
    frag.append(cell);
    io.observe(cell);
  }
  grid.append(frag);
  const n = visible.length;
  $("#gridInfo").textContent = `${n.toLocaleString()} of ${S.keys.length.toLocaleString()} items and fluids`
    + (cells.length < n ? ` · ${cells.length.toLocaleString()} cells` : "") + (nHidden ? ` · ${nHidden.toLocaleString()} hidden` : "");
}
function wireGrid() {
  const grid = $("#grid");
  grid.addEventListener("click", e => {
    const c = e.target.closest(".cell"); if (!c) return;
    // a closed family opens; an open family closes from its "−" badge; anything else opens the item page
    if (c.dataset.g && (!c.classList.contains("open") || e.target.closest(".gbadge"))) { Groups.toggle(c.dataset.g); return; }
    go("item", c.dataset.k);
  });
  grid.addEventListener("mouseover", e => {
    const c = e.target.closest(".cell"); if (!c) return;
    const g = c.dataset.g || c.dataset.gm;
    const extra = c.dataset.g && !c.classList.contains("open") ? `family: ${Groups.label(c.dataset.g)} · ${c.querySelector(".gbadge").textContent.slice(1)} more · click to open`
      : g ? `family: ${Groups.label(g)}` : null;
    showTip(e, c.dataset.k, extra);
  });
  grid.addEventListener("mousemove", e => { if (e.target.closest(".cell")) moveTip(e); });
  grid.addEventListener("mouseleave", hideTip);
  grid.addEventListener("dragstart", e => { const c = e.target.closest(".cell"); if (c) setDrag(e, { kind: "item", key: c.dataset.k }); });
  $("#search").addEventListener("input", () => { clearTimeout(gridTimer); gridTimer = setTimeout(renderGrid, 120); });
  $("#onlyRecipes").addEventListener("change", renderGrid);
  if (window.Groups) Groups.controls();
}

// ------------------------------------------------------------------ slots + cards
function slotEl(s, opts = {}) {
  if (!s) return h("div", { class: "slot blank" });
  const keys = opts.keys || slotKeys(s);
  const isTag = s.o.some(o => o.t || o.ft);
  const el = h("div", { class: "slot" + (opts.hit && keys.includes(opts.hit) ? " hit" : "") });
  const draw = () => {
    el.querySelectorAll(".ic").forEach(x => x.remove());
    if (!keys.length) {
      const label = s.o.map(o => o.t ? "#" + o.t : o.ft ? "#" + o.ft : o.i || o.f).join(" | ");
      el.prepend(h("div", { class: "ic none", title: label }, "∅"));
      return;
    }
    let k = keys[S.tick % keys.length];
    if (opts.hit && keys.includes(opts.hit)) k = opts.hit;
    el.dataset.k = k;
    el.prepend(iconEl(k));
  };
  draw();
  if (keys.length > 1 && !(opts.hit && keys.includes(opts.hit))) { el._draw = draw; el.classList.add("cyc"); }
  if (isTag) el.append(h("span", { class: "tagmark" }, "#"));
  if (s.n && s.n !== 1) el.append(h("span", { class: "cnt" }, s.n));
  if (s.a) el.append(h("span", { class: "amt" }, s.a + "mb"));
  if (s.p != null && s.p < 1) el.append(h("span", { class: "pct" }, pct(s.p)));
  if (s.r) el.append(h("span", { class: "role" }, s.r));
  const tagLabel = s.o.filter(o => o.t || o.ft).map(o => "#" + (o.t || o.ft)).join(" | ");
  el.addEventListener("mouseover", e => { if (el.dataset.k) showTip(e, el.dataset.k, tagLabel || null); });
  el.addEventListener("mousemove", moveTip);
  el.addEventListener("mouseleave", hideTip);
  if (keys.length && !opts.edit) {
    el.draggable = true;
    el.addEventListener("dragstart", e => { e.stopPropagation(); setDrag(e, { kind: "item", key: el.dataset.k }); });
  }
  if (!opts.edit) el.addEventListener("click", e => {
    hideTip();
    const tag = s.o.find(o => o.t);
    if (e.shiftKey && tag) { go("tag", tag.t); return; }
    if (el.dataset.k) go("item", el.dataset.k);
  });
  return el;
}
function stackSlot(o) {
  return { o: [o.i ? { i: o.i } : { f: o.f }], n: o.n, a: o.a, p: o.p };
}
function metaBits(r) {
  const m = r.meta || {}, out = [];
  if (m.heat && m.heat !== "none") out.push(h("span", { class: "heat " + m.heat }, m.heat));
  if (m.time != null) out.push(ticks(m.time));
  if (m.energy != null) out.push(m.energy + (r.type.startsWith("ad_astra") ? " FE/t" : " FE"));
  if (m.xp) out.push(m.xp + " xp");
  if (m.loops) out.push("×" + m.loops + " loops");
  if (m.waterlogged) out.push("waterlogged");
  if (m.bonks) out.push(m.bonks + " bonks");
  if (m.random) out.push("random");
  if (m["jei only"]) out.push(h("span", { class: "bad", title: "The Cards mod hard-codes this machine in Java. This recipe file only feeds JEI: editing it doesn't change the game." }, "JEI display only"));
  if (m.station) out.push(m.station);
  for (const [k, v] of Object.entries(m)) {
    if (["heat", "time", "energy", "xp", "loops", "waterlogged", "bonks", "random", "station", "structure", "mirrored", "keep held", "jei only"].includes(k)) continue;
    if (r.generic) out.push(`${k}: ${v}`);
  }
  const bits = [];
  out.forEach((x, i) => { if (i) bits.push(" · "); bits.push(x); });
  return bits;
}
function arrowEl(r, showMachine) {
  const m = typeMachine(r.type);
  return h("div", { class: "arrow" },
    showMachine && m ? h("div", { class: "machine" }, iconEl(m)) : null,
    h("div", { class: "glyph" }, "➜"),
    h("div", { class: "meta" }, ...metaBits(r)));
}
function outsEl(r, hit) {
  if (!r.out.length) return h("div", { class: "outs muted" }, r.meta && r.meta.station ? "station" : "—");
  return h("div", { class: "outs" }, r.out.map(o => slotEl(stackSlot(o), { hit })));
}
// Shaped grids: Minecraft won't load a recipe whose key and pattern disagree.
const KEY_FIX = "Minecraft refuses to load a shaped recipe whose key has letters the pattern never uses (or the pattern uses letters the key lacks). Open it in the editor and save: unused key letters are removed automatically.";
function keyIssueText(k) {
  const parts = [];
  if (k.unused.length) parts.push(`key ${k.unused.map(x => `"${x}"`).join(", ")} not used in the pattern`);
  if (k.missing.length) parts.push(`pattern ${k.missing.map(x => `"${x}"`).join(", ")} not in the key`);
  return parts.join("; ");
}
function cardEl(r, opts = {}) {
  const hit = opts.hit;
  let body;
  if (r.lay === "grid") {
    const g = h("div", { class: "grid", style: `grid-template-columns:repeat(${r.w},36px)` },
      r.in.map(s => slotEl(s, { hit })));
    body = h("div", { class: "body" }, g, arrowEl(r, false), outsEl(r, hit));
  } else if (r.lay === "rocket") {
    // Ad Astra NasaWorkbenchMenu: ingredient N goes in slot N. [column, row] in half-slot columns (8 wide), so
    // the nose cone (0) and the bottom middle (12) sit centred like in game.
    const pos = [[4, 1], [3, 2], [5, 2], [3, 3], [5, 3], [3, 4], [5, 4], [1, 5], [3, 5], [5, 5], [7, 5], [1, 6], [4, 6], [7, 6]];
    const g = h("div", { class: "rocket" }, pos.map(([c, row], p) => {
      const e = slotEl(r.in[p], { hit }); e.style.gridColumn = `${c} / span 2`; e.style.gridRow = String(row); return e; }));
    body = h("div", { class: "body" }, g, arrowEl(r, true), outsEl(r, hit));
  } else if (r.lay === "seq") {
    const base = r.in[0];
    const steps = h("div", { class: "seqsteps" }, (r.steps || []).map(st =>
      h("div", { class: "seqstep" }, h("span", { class: "lbl" }, typeLabel(st.type)),
        st.in.length ? st.in.map(s => slotEl(s, { hit })) : h("span", { class: "muted" }, "—"))));
    body = h("div", { class: "body" }, slotEl(base, { hit }), h("div", { class: "glyph", style: "color:#666" }, "➜"),
      steps, arrowEl(r, false), outsEl(r, hit));
  } else {
    body = h("div", { class: "body" }, h("div", { class: "ins" }, r.in.map(s => slotEl(s, { hit }))),
      arrowEl(r, true), outsEl(r, hit));
  }
  const src = h("span", { class: "src " + r.origin, title: r.src }, r.origin === "quicreate" ? "Quicreate" : r.origin === "ct" ? "CT" : r.src.replace(/\.jar$/, ""));
  const foot = h("div", { class: "foot" }, src, h("span", { class: "rid", title: r.id }, r.id),
    r.shapeless ? h("span", { class: "shapeless" }, "shapeless") : null,
    opts.why ? h("span", { class: "why" }, "removed: " + opts.why) : null);
  if (r.keyIssue) foot.append(h("a", { class: "why", href: "#problems", title: KEY_FIX }, "⚠ broken: " + keyIssueText(r.keyIssue)));
  if (!opts.why && window.Conflicts && S.d) {
    const c = Conflicts.forRecipe(r.id);
    for (const x of c.loses) foot.append(h("a", { class: "why conflict", href: "#problems", title: Conflicts.describe(x) + "\n" + Conflicts.FIX },
      x.tie ? `⚠ ties with ${x.winner.id} in the ${x.machine}` : `⚠ skipped in the ${x.machine}: ${x.winner.id} runs instead`));
    for (const x of c.beats) if (!x.tie) foot.append(h("a", { class: "why conflict", href: "#problems", title: Conflicts.describe(x) + "\n" + Conflicts.FIX },
      `⚠ runs instead of ${x.loser.id} in the ${x.machine}`));
  }
  const card = h("div", { class: "card" + (opts.why ? " removed" : ""), draggable: "true", title: "Drag onto the worksheet" }, body, foot);
  card.addEventListener("dragstart", e => setDrag(e, { kind: "recipe", id: r.id, r }));
  if (r.origin !== "ct") {
    const btn = h("button", { class: "btn sm", onclick: () => toggleJson(card, r) }, "JSON");
    foot.append(btn);
    if (!opts.preview && window.Edit) {
      if (!opts.why) {
        foot.append(h("button", { class: "btn sm", title: "Edit this recipe (saves into Quicreate)", onclick: () => go("edit", r.id) }, "Edit"),
          h("button", { class: "btn sm", title: "Remove this recipe", onclick: () => Edit.removeRecipe(r.id) }, "✕"));
      } else if (opts.whySrc && opts.whySrc.startsWith("Quicreate") && /disabled by Quicreate/.test(opts.why)) {
        foot.append(h("button", { class: "btn sm", title: "Delete Quicreate's override so the mod's recipe loads again", onclick: () => Edit.restoreRecipe(r.id) }, "Restore"));
      }
    }
  } else {
    foot.append(h("span", { class: "muted" }, `${r.src}:${r.ctline}`));
  }
  return card;
}
async function toggleJson(card, r) {
  const ex = card.querySelector(".jsonwrap");
  if (ex) { ex.remove(); return; }
  const wrap = h("div", { class: "jsonwrap" }, h("div", { class: "muted" }, "loading…"));
  card.append(wrap);
  const res = await fetch("/api/recipe?id=" + encodeURIComponent(r.id)).then(x => x.json());
  wrap.innerHTML = "";
  if (res.error) { wrap.append(h("div", { class: "bad" }, res.error)); return; }
  wrap.append(h("div", { class: "muted mono" }, res.file), h("pre", { class: "json" }, res.text));
}

setInterval(() => {
  S.tick++;
  document.querySelectorAll(".slot.cyc").forEach(el => el._draw && el._draw());
}, 1300);

// ------------------------------------------------------------------ grouped recipe lists
function groupedCards(idxs, hit, extra = []) {
  const groups = new Map();
  for (const i of idxs) push(groups, S.d.recipes[i].type, { r: S.d.recipes[i] });
  for (const x of extra) push(groups, x.r.type, { r: x.r, why: x.why, whySrc: x.whySrc });
  const wrap = h("div");
  const sorted = [...groups.entries()].sort((a, b) => b[1].length - a[1].length);
  for (const [t, list] of sorted) {
    const cards = h("div", { class: "cards" });
    const limit = 24;
    const add = (from, to) => list.slice(from, to).forEach(x => cards.append(cardEl(x.r, { hit, why: x.why, whySrc: x.whySrc })));
    add(0, limit);
    const m = typeMachine(t);
    const head = h("div", { class: "ghead" }, m ? iconEl(m) : null, typeLabel(t), h("span", { class: "n" }, `${list.length}`),
      h("span", { class: "n mono" }, t));
    const g = h("div", { class: "group" }, head, cards);
    if (list.length > limit) {
      const more = h("button", { class: "btn more", onclick: () => { more.remove(); add(limit, list.length); } }, `Show all ${list.length}`);
      g.append(more);
    }
    head.addEventListener("click", () => { cards.style.display = cards.style.display === "none" ? "" : "none"; });
    wrap.append(g);
  }
  return wrap;
}

// ------------------------------------------------------------------ views
function itemPage(k) {
  S.sel = k;
  document.querySelectorAll(".cell.sel").forEach(c => c.classList.remove("sel"));
  const cell = document.querySelector(`.cell[data-k="${CSS.escape(k)}"]`);
  if (cell) cell.classList.add("sel");
  const page = $("#page"); page.innerHTML = "";
  const it = S.d.items[k];
  const made = S.byOut.get(k) || [];
  const used = S.byIn.get(k) || [];
  const loot = S.lootOut.get(k) || [];
  const mods = S.modOut.get(k) || [];
  const removed = S.removedBy.get(k) || [];
  const src = S.d.modSrc[modOf(k)];
  const bigIcon = h("div", { draggable: "true", title: "Drag onto the worksheet", style: "cursor:grab" }, iconEl(k, true));
  bigIcon.addEventListener("dragstart", e => setDrag(e, { kind: "item", key: k }));
  page.append(h("div", { class: "ihead" }, bigIcon,
    h("div", null, h("h1", null, nameOf(k)),
      h("div", { class: "id" }, isFluid(k) ? k.slice(6) + " (fluid)" : k, src ? "  ·  " + src : ""))));
  if (it && it.u) page.append(h("div", { class: "warnline" }, "No item model found: may not be a real item (check the id)."));
  if (it && it.x) page.append(h("div", { class: "warnline" }, "Mod not loaded in this pack."));
  const tags = S.tagsOf.get(k) || [];
  if (tags.length) page.append(h("div", { class: "chips" }, tags.sort().map(t => {
    const c = h("span", { class: "chip", draggable: "true", onclick: () => go("tag", t) }, "#" + t);
    c.addEventListener("dragstart", e => setDrag(e, { kind: "tag", tag: t }));
    return c;
  })));
  if (window.Tech) { const tp = Tech.itemPanel(k); if (tp) page.append(tp); }
  if (window.Book) { const br = Book.itemRefs(k); if (br) page.append(br); }
  const tabs = h("div", { class: "subtabs" });
  const body = h("div");
  const mk = (label, n, fn) => {
    const b = h("button", { onclick: () => { tabs.querySelectorAll("button").forEach(x => x.classList.remove("on")); b.classList.add("on"); body.innerHTML = ""; body.append(fn()); } }, `${label} (${n})`);
    tabs.append(b); return b;
  };
  const bMade = mk("Made by", made.length + loot.length + mods.length, () => {
    const w = h("div");
    if (made.length) w.append(groupedCards(made, k));
    if (loot.length || mods.length) w.append(lootSourcesEl(k, loot, mods));
    if (S.lootSelf.has(k)) w.append(h("div", { class: "muted", style: "margin-top:8px" }, "Also drops itself when mined (" + S.lootSelf.get(k) + ")."));
    if (removed.length) {
      w.append(h("h2", null, `Removed recipes (${removed.length})`));
      w.append(groupedCards([], k, removed.map(x => ({ r: x.r, why: x.why, whySrc: x.src }))));
    }
    if (!made.length && !loot.length && !mods.length) w.prepend(h("div", { class: "empty" }, "No recipe or loot source. This item comes from somewhere else (world, mob, trade, worldgen) or can't be obtained."));
    return w;
  });
  tabs.append(h("span", { style: "flex:1" }), h("button", { class: "btn sm", style: "align-self:center", title: "Make a new recipe for this item", onclick: () => go("new", k) }, "+ New recipe"));
  const bUsed = mk("Used in", used.length, () => used.length ? groupedCards(used, k) : h("div", { class: "empty" }, "Not used in any recipe."));
  page.append(tabs, body);
  (made.length || loot.length || !used.length ? bMade : bUsed).click();
}
function lootSourcesEl(k, loot, mods) {
  const w = h("div", { class: "group" }, h("div", { class: "ghead" }, "Loot tables", h("span", { class: "n" }, loot.length + mods.length)));
  const rows = loot.slice().sort((a, b) => b.e.p - a.e.p).map(x => {
    const per = x.e.p;
    const chance = 1 - Math.pow(1 - per, x.pool.rolls);
    const cnt = x.e.c ? (x.e.c[0] === x.e.c[1] ? `×${x.e.c[0]}` : `×${x.e.c[0]}–${x.e.c[1]}`) : "";
    return h("tr", null,
      h("td", null, h("a", { href: "#loot=" + x.table }, x.table)),
      h("td", { class: "mono" }, pct(per), h("span", { class: "muted" }, " per roll")),
      h("td", { class: "mono" }, rollsText(x.pool.rollsRaw)),
      h("td", { class: "mono" }, "≈" + pct(chance)),
      h("td", { class: "mono" }, cnt),
      h("td", { class: "muted" }, x.e.cond || x.pool.cond ? "conditional" : ""));
  });
  const t = h("table", { class: "t" }, h("tr", null, h("th", null, "Table"), h("th", null, "Entry"), h("th", null, "Rolls"),
    h("th", null, "Per chest/drop"), h("th", null, "Count"), h("th", null, "")), rows);
  w.append(t);
  for (const m of mods) w.append(h("div", { class: "muted", style: "margin-top:6px" },
    `Loot modifier ${m.id} (${m.type})` + (m.targets.length ? " → " + m.targets.join(", ") : "")));
  return w;
}
function rollsText(r) {
  if (typeof r === "number") return r + (r === 1 ? " roll" : " rolls");
  if (r && r.min != null) return `${r.min}–${r.max} rolls`;
  return JSON.stringify(r);
}

function tagPage(t) {
  const page = $("#page"); page.innerHTML = "";
  const list = S.d.tags[t] || [];
  page.append(h("h2", null, "#" + t), h("div", { class: "muted" }, `${list.length} items`));
  const g = h("div", { class: "itemgrid", style: "max-width:900px;overflow:visible;padding:8px 0" });
  for (const k of list) {
    const c = h("div", { class: "cell", title: nameOf(k), onclick: () => go("item", k) }, iconEl(k));
    g.append(c);
  }
  page.append(g);
  const users = S.d.recipes.map((r, i) => r.in.some(s => s && s.o.some(o => o.t === t)) ? i : -1).filter(i => i >= 0);
  page.append(h("h2", null, `Recipes using #${t} (${users.length})`), groupedCards(users, null));
}

function typesPage() {
  const page = $("#page"); page.innerHTML = "";
  const c = S.d.census;
  const rows = Object.entries(c).sort((a, b) => b[1].n - a[1].n);
  const generic = rows.filter(([, v]) => v.generic);
  const special = rows.filter(([, v]) => v.special);
  page.append(h("h2", null, `Recipe types (${rows.length})`),
    h("div", { class: "muted", style: "margin-bottom:10px" },
      (generic.length ? `${generic.length} type(s) use the generic reader and need an adapter: ${generic.map(x => x[0]).join(", ")}.` : "Every data recipe type in the pack has an adapter.") +
      (special.length ? ` ${special.length} code-defined type(s) (firework stars, map cloning…) have no ingredients in their JSON and are shown as "code".` : "")));
  page.append(h("table", { class: "t" },
    h("tr", null, h("th", null, ""), h("th", null, "Type"), h("th", null, "Id"), h("th", null, "Recipes"), h("th", null, "Adapter"), h("th", null, "Namespaces")),
    rows.map(([t, v]) => {
      const m = typeMachine(t);
      return h("tr", null, h("td", null, m ? iconEl(m) : ""),
        h("td", null, h("a", { href: "#type=" + t }, typeLabel(t))),
        h("td", { class: "mono muted" }, t), h("td", { class: "mono" }, v.n),
        h("td", null, v.special ? h("span", { class: "muted" }, "code") : v.generic ? h("span", { class: "bad" }, "generic") : h("span", { class: "ok" }, "yes")),
        h("td", { class: "muted" }, Object.entries(v.mods).sort((a, b) => b[1] - a[1]).map(([m, n]) => `${m} ${n}`).join(", ")));
    })));
}
function typePage(t) {
  const page = $("#page"); page.innerHTML = "";
  const idxs = S.d.recipes.map((r, i) => r.type === t ? i : -1).filter(i => i >= 0);
  page.append(h("div", null, h("a", { href: "#types" }, "← all types")), groupedCards(idxs, null));
}

const plural = (n, w) => `${n} ${w}${n === 1 ? "" : "s"}`;
function problemsPage() {
  const page = $("#page"); page.innerHTML = "";
  const p = S.d.problems;
  const sec = (title, rows, render) => {
    page.append(h("h2", null, `${title} (${rows.length})`));
    if (!rows.length) { page.append(h("div", { class: "ok" }, "None.")); return; }
    page.append(h("table", { class: "t" }, rows.slice(0, 400).map(render)));
  };
  if (window.Conflicts) {
    const cf = Conflicts.all(), cfg = S.d.createCfg || {};
    page.append(h("h2", null, `Basin machine conflicts (${cf.length})`),
      h("div", { class: "muted" }, "A mixer or a press over a basin runs the matching recipe with the most item ingredients. These recipes get skipped (or tie) whenever the basin holds enough for the other one. " + Conflicts.FIX +
        ` Config (${cfg.from || "default"}): shapeless in mixer ${cfg.allowShapelessInMixer === false ? "off" : "on"}, 2x2/3x3 in press ${cfg.allowShapedSquareInPress === false ? "off" : "on"}.`));
    if (!cf.length) page.append(h("div", { class: "ok" }, "None."));
    else page.append(h("table", { class: "t" }, cf.map(c => h("tr", null,
      h("td", null, c.machine),
      h("td", { class: "wrap" }, h("a", { href: "#edit=" + encodeURIComponent(c.loser.id) }, c.loser.id), h("div", { class: "muted" }, plural(c.sizes[0], "item"))),
      h("td", { class: c.tie ? "" : "bad" }, c.tie ? "ties with" : "loses to"),
      h("td", { class: "wrap" }, h("a", { href: "#edit=" + encodeURIComponent(c.winner.id) }, c.winner.id), h("div", { class: "muted" }, `${plural(c.sizes[1], "item")} · ${c.winner.src}`)),
      h("td", { class: "muted" }, c.sameOutput ? "same output" : "different output")))));
  }
  if (window.Book) page.append(Book.problemsEl());
  page.append(h("h2", null, `Shaped recipes the game won't load (${(p.keys || []).length})`),
    h("div", { class: "muted" }, KEY_FIX));
  if (!(p.keys || []).length) page.append(h("div", { class: "ok" }, "None."));
  else page.append(h("table", { class: "t" }, p.keys.map(k => h("tr", null,
    h("td", { class: "wrap" }, h("a", { href: "#edit=" + encodeURIComponent(k.id) }, k.id)),
    h("td", { class: "muted" }, k.origin === "quicreate" ? "Quicreate" : k.src),
    h("td", { class: "bad" }, keyIssueText(k))))));
  sec("Setup warnings", p.warnings, w => h("tr", null, h("td", { class: "bad" }, w)));
  sec("CraftTweaker lines not understood", p.ctUnparsed, u => h("tr", null,
    h("td", { class: "mono" }, `${u.file}:${u.line}`), h("td", { class: "mono" + (u.noop ? " muted" : "") }, u.text)));
  page.append(h("div", { class: "muted" }, `${p.ctFiles} script files, ${p.ctOps} statements read, ${p.ctRemoved} recipes removed by scripts.`));
  sec("JSON / adapter errors", p.parse, e => h("tr", null, h("td", { class: "mono" }, e.id), h("td", { class: "muted" }, e.src), h("td", { class: "bad mono" }, e.err)));
  const unk = Object.keys(S.d.items).filter(k => S.d.items[k].u && (S.byOut.has(k) || S.byIn.has(k) || S.lootOut.has(k)));
  sec("Ids used in recipes/loot that may not exist (no model, or not in the /qicons registry)", unk, k => h("tr", null, h("td", null, h("a", { href: "#item=" + k }, k)), h("td", { class: "muted" },
    `${(S.byOut.get(k) || []).length} made · ${(S.byIn.get(k) || []).length} used · ${(S.lootOut.get(k) || []).length} loot`)));
  const notLoaded = Object.keys(S.d.items).filter(k => S.d.items[k].x && (S.byOut.has(k) || S.byIn.has(k)));
  sec("Items from mods that aren't loaded", notLoaded, k => h("tr", null, h("td", { class: "mono" }, k)));
  sec("Condition types assumed true", Object.entries(p.unknownConditions), ([t, n]) => h("tr", null, h("td", { class: "mono" }, t), h("td", null, n)));
  sec("Read errors", p.errors, e => h("tr", null, h("td", { class: "mono bad" }, e)));
}

// ------------------------------------------------------------------ routing
function go(kind, val) { location.hash = val != null ? `${kind}=${encodeURIComponent(val)}` : kind; }
function route() {
  if (!S.d) return;
  const hsh = decodeURIComponent(location.hash.slice(1));
  const [kind, ...rest] = hsh.split("=");
  const val = rest.join("=");
  const view = kind === "type" ? "types" : ["tag", "item", "tree", "edit", "new"].includes(kind) || !kind ? "items" : kind.startsWith("loot") ? "loot" : kind === "mat" ? "ages" : kind;
  document.querySelectorAll("#tabs a").forEach(a => a.classList.toggle("on", a.dataset.view === view));
  document.body.classList.toggle("bookmode", view === "book");
  $("#page").classList.remove("bookpage");
  $("#page").scrollTop = 0;
  if (kind === "item" && val) itemPage(val);
  else if (kind === "tag" && val) tagPage(val);
  else if (kind === "types") typesPage();
  else if (kind === "type" && val) typePage(val);
  else if (kind === "loot" && val) Loot.page(val);
  else if (kind === "loot") Loot.list();
  else if (kind === "lootedit" && val) Loot.openEdit(val);
  else if (kind === "lootnew") Loot.openNew(val);
  else if (kind === "lootcmp") Loot.compare(val);
  else if (kind === "problems") problemsPage();
  else if (kind === "tree" && val) Tech.treePage(val);
  else if (kind === "mat" && val) Tech.matPage(val);
  else if (kind === "ages") Tech.agesPage();
  else if (kind === "edit" && val) Edit.openEdit(val);
  else if (kind === "new") Edit.openNew(val);
  else if (kind === "changes") Edit.changesPage();
  else if (kind === "book") Book.page(val);
  else if (S.sel) itemPage(S.sel);
  else $("#page").innerHTML = '<div class="empty">Pick an item on the left. Search by name, <b>@mod</b> or <b>#tag</b>.</div>';
}
window.addEventListener("hashchange", route);

// ------------------------------------------------------------------ boot
// After an update the pages reload but the server keeps running its old code until restarted: say so.
async function checkServerVersion() {
  let stale = false;
  try {
    const r = await fetch("/api/version");
    stale = !r.ok || (await r.json()).stale;
  } catch (e) { stale = true; }
  const old = document.getElementById("restartBanner");
  if (!stale) { if (old) old.remove(); return; }
  if (old) return;
  document.body.prepend(h("div", { id: "restartBanner", class: "restart" },
    "The studio was updated, but its server is still running the old code, so some things won't work. ",
    h("b", null, "Close the studio's window and run recipe-studio.bat again"), ", then reload this page."));
}
async function load() {
  $("#status").textContent = "Loading index…";
  let res;
  for (let tries = 0; tries < 60; tries++) {
    res = await fetch("/api/index");
    if (res.status !== 503) break;
    await new Promise(r => setTimeout(r, 1000));
  }
  S.d = await res.json();
  checkServerVersion();
  buildIndexes();
  if (window.Loot) Loot.datalists();
  if (window.Tech) await Tech.onData();
  if (window.Book) await Book.onData();
  const d = S.d;
  const nprob = d.problems.warnings.length + d.problems.ctUnparsed.filter(x => !x.noop).length + d.problems.parse.length + (d.problems.keys || []).length
    + (window.Conflicts ? Conflicts.all().length : 0);
  S.baseProb = nprob;
  $("#probCount").textContent = (nprob + (window.Book ? Book.badCount() : 0)) || "";
  $("#status").textContent = `${d.recipes.length.toLocaleString()} recipes · ${Object.keys(d.items).length.toLocaleString()} items · ${d.sources.length} sources · indexed ${d.built} (${d.secs}s)`;
  renderGrid();
  route();
  if (window.Sheet) Sheet.onData();
}
$("#reindex").addEventListener("click", async () => {
  $("#status").textContent = "Reindexing…";
  const r = await fetch("/api/reindex", { method: "POST" }).then(x => x.json());
  if (r.error) { $("#status").textContent = "Reindex failed: " + r.error; return; }
  cubeCache.clear(); imgCache.clear();
  TEXV = Date.now();
  if (window.ModelIcons && ModelIcons.clear) ModelIcons.clear();
  if (window.Build3D) Build3D.clear();
  await load();
});
wireGrid();
load();

// ------------------------------------------------------------------ diagnostics
// Every 2 minutes: memory, page size, how long the page froze since the last reading, worksheet size. The server
// appends it to .studio-cache/diag.log (with its own memory) so a slowdown after hours open can be traced.
const DIAG = { start: Date.now(), longN: 0, longMs: 0, worst: 0, worstAt: "", lagN: 0, lagMs: 0, lagWorst: 0, lagAt: "" };
// Lag that works in every browser (Firefox has no longtask timings or memory numbers): a timer that should fire
// every 250 ms; while the tab is visible, how late it fires is how long the page was frozen (within 250 ms).
{
  let last = performance.now();
  setInterval(() => {
    const now = performance.now(), late = now - last - 250;
    last = now;
    if (document.visibilityState !== "visible" || late < 50) return;
    DIAG.lagN++; DIAG.lagMs += late;
    if (late > DIAG.lagWorst) { DIAG.lagWorst = late; DIAG.lagAt = location.hash.slice(0, 80); }
  }, 250);
}
try {
  new PerformanceObserver(list => {
    for (const e of list.getEntries()) {
      DIAG.longN++; DIAG.longMs += e.duration;
      if (e.duration > DIAG.worst) { DIAG.worst = e.duration; DIAG.worstAt = location.hash.slice(0, 80); }
    }
  }).observe({ type: "longtask", buffered: false });
} catch (e) { /* longtask not supported (Firefox): the rest still logs */ }
function diagReading(reset = true) {
  const m = performance.memory, W = window.Sheet && Sheet.state;
  const r = {
    pageUpMin: Math.round((Date.now() - DIAG.start) / 60000),
    route: location.hash.slice(0, 80),
    visible: document.visibilityState === "visible",
    heapMB: m ? Math.round(m.usedJSHeapSize / 1e5) / 10 : null,
    heapLimitMB: m ? Math.round(m.jsHeapSizeLimit / 1e6) : null,
    domNodes: document.getElementsByTagName("*").length,
    cycling: document.querySelectorAll(".slot.cyc").length,
    sheetNodes: W ? W.nodes.length : null,
    sheetStrokes: W ? W.strokes.length : null,
    sheetPoints: W ? W.strokes.reduce((a, s) => a + s.pts.length, 0) : null,
    undo: W ? W.undo.length : null,
    longTasks: DIAG.longN, longTaskMs: Math.round(DIAG.longMs), worstMs: Math.round(DIAG.worst), worstAt: DIAG.worstAt,
    lags: DIAG.lagN, lagMs: Math.round(DIAG.lagMs), lagWorstMs: Math.round(DIAG.lagWorst), lagAt: DIAG.lagAt,
    ua: navigator.userAgent.replace(/^.*?\) /, "").slice(0, 60),
  };
  if (reset) { DIAG.longN = 0; DIAG.longMs = 0; DIAG.worst = 0; DIAG.worstAt = ""; DIAG.lagN = 0; DIAG.lagMs = 0; DIAG.lagWorst = 0; DIAG.lagAt = ""; }
  return r;
}
window.studioDiag = () => diagReading(false);   // run studioDiag() in the console to see a reading now
setInterval(() => {
  fetch("/api/diag", { method: "POST", body: JSON.stringify(diagReading()) }).catch(() => {});
}, 120000);
