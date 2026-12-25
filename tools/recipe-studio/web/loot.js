// Loot tables: page, visual editor, new tables, compare (stage 5).
//
// The editor works on the table's own JSON (a deep copy): the visual tab edits the fields it knows in place and
// leaves everything else alone (unknown functions/conditions, alternatives, NBT, random_sequence…), so a table that
// isn't touched writes back exactly as it was. The JSON tab edits the same object as text.
// Saves go through /api/edit/* with kind "loot" (same rules as recipes: Quicreate file in place, another mod's table
// -> override at the same path, new -> data/quicreate/loot_tables/<folder>/<name>.json, removing a mod's table ->
// an override with no pools). Odds use the same maths as studio.py summarize_loot.
const Loot = (() => {
  const TYPES = ["minecraft:chest", "minecraft:entity", "minecraft:block", "minecraft:fishing", "minecraft:gift",
    "minecraft:barter", "minecraft:archaeology", "minecraft:generic", "minecraft:advancement_reward",
    "minecraft:shearing", "minecraft:piglin_bartering"];
  const KNOWN_FN = ["minecraft:set_count", "minecraft:looting_enchant", "minecraft:enchant_with_levels",
    "minecraft:furnace_smelt", "minecraft:explosion_decay"];
  const ON_FIRE = { condition: "minecraft:entity_properties", entity: "this", predicate: { flags: { is_on_fire: true } } };
  const L = { id: null, info: null, json: null, group: "chests", name: "", tab: "visual", jsonErr: null, odds: [] };
  const mc = s => (s && !String(s).includes(":") ? "minecraft:" + s : s);
  const same = (a, b) => mc(a) === mc(b);
  const clone = o => JSON.parse(JSON.stringify(o));
  const fmtP = p => p >= 0.995 ? Math.round(p * 100) + "%" : p >= 0.1 ? (p * 100).toFixed(1) + "%" : p > 0 ? (p * 100).toFixed(2) + "%" : "0%";
  const fmtN = n => n === 0 ? "0" : n >= 10 ? n.toFixed(1) : n >= 0.1 ? n.toFixed(2) : n.toFixed(3);

  // ------------------------------------------------------------------ odds (same maths as studio.py)
  function numAvg(v, d = 1) {
    if (typeof v === "number") return v;
    if (v && typeof v === "object") {
      if (v.min != null && v.max != null) return (numAvg(v.min) + numAvg(v.max)) / 2;
      if (v.n != null) return numAvg(v.n) * numAvg(v.p == null ? 1 : v.p);
      if (v.value != null) return numAvg(v.value);
    }
    return d;
  }
  function chanceOf(conds) {
    let c = 1, other = false;
    for (const x of conds || []) {
      const t = mc(x && x.condition);
      if (t === "minecraft:random_chance" || t === "minecraft:random_chance_with_looting") c *= Number(x.chance ?? 1);
      else other = true;
    }
    return { c, other };
  }
  function flatten(entries, out, top, chance) {
    (entries || []).forEach((e, i) => {
      if (!e || typeof e !== "object") return;
      const t = mc(e.type || "minecraft:item");
      const ti = top == null ? i : top;
      const ch = chance * chanceOf(e.conditions).c;
      if (["minecraft:alternatives", "minecraft:group", "minecraft:sequence"].includes(t)) { flatten(e.children, out, ti, ch); return; }
      let avg = 1;
      for (const f of e.functions || []) if (same(f.function, "set_count")) avg = f.add ? avg + numAvg(f.count) : numAvg(f.count);
      out.push({ top: ti, k: t, id: e.name, w: Math.max(0, Number(e.weight ?? 1)), ch, ca: avg });
    });
  }
  // per pool: {rolls, pc, total, per open, e:[per top-level entry {p, ec}]}
  function odds(tbl) {
    return (tbl.pools || []).map(p => {
      const flat = []; flatten(p.entries, flat, null, 1);
      const total = flat.reduce((a, e) => a + e.w, 0);
      const rolls = numAvg(p.rolls, 1), pc = chanceOf(p.conditions).c;
      const tops = (p.entries || []).map(() => ({ p: 0, ec: 0 }));
      for (const e of flat) {
        const share = total ? e.w / total : 0;
        if (!tops[e.top]) continue;
        tops[e.top].p += share;
        if (e.k !== "minecraft:empty") tops[e.top].ec += pc * rolls * share * e.ch * e.ca;
      }
      return { rolls, pc, total, open: tops.reduce((a, t) => a + t.ec, 0), e: tops };
    });
  }

  // ------------------------------------------------------------------ table page (read-only view)
  function usedBy(id) {
    const out = [];
    for (const [tid, t] of Object.entries(S.d.loot)) for (const p of t.pools) if (p.e.some(e => e.k === "loot_table" && same(e.id, id))) { out.push(tid); break; }
    return out;
  }
  const modifiersFor = id => (S.d.modifiers || []).filter(m => (m.targets || []).some(t => same(t, id)));
  function poolHead(p, i, odd) {
    const bits = [`Pool ${i + 1}: ${rollsText(p.rollsRaw)}`];
    if (p.bonus) bits.push(`+${typeof p.bonus === "number" ? p.bonus : JSON.stringify(p.bonus)} per luck`);
    if (p.pc < 1) bits.push(`${fmtP(p.pc)} chance`);
    if (p.otherCond) bits.push("other conditions");
    if (odd != null) bits.push(`≈ ${fmtN(odd)} items per open`);
    return bits.join(" · ");
  }
  function poolsView(t, faded) {
    const box = h("div", { class: "loottable" + (faded ? " faded" : "") },
      h("div", { class: "lrow lhead" }, h("div", { class: "slot blank", style: "visibility:hidden" }), h("div", { class: "nm" }, "Entry"),
        h("div", { class: "pc" }, "per roll"), h("div", { class: "pc" }, "per open"), h("div", null, "")));
    if (!t.pools.length) box.append(h("div", { class: "muted" }, "No pools: this table drops nothing."));
    t.pools.forEach((p, i) => {
      const open = p.e.reduce((a, e) => a + (e.ec || 0), 0);
      const pool = h("div", { class: "pool" }, h("div", { class: "ph" }, poolHead(p, i, open)));
      for (const e of p.e.slice().sort((a, b) => b.p - a.p)) {
        const key = e.k === "item" ? e.id : null;
        const cnt = e.c ? (e.c[0] === e.c[1] ? `×${e.c[0]}` : `×${e.c[0]}–${e.c[1]}`) : "";
        const label = key ? nameOf(key) : e.k === "tag" ? "#" + e.id : e.k === "loot_table" ? "table " + e.id : e.k === "empty" ? "nothing" : `${e.k}${e.id ? " " + e.id : ""}`;
        pool.append(h("div", { class: "lrow" },
          key ? slotEl({ o: [{ i: key }] }) : e.k === "tag" ? slotEl({ o: [{ t: e.id }] }) : h("div", { class: "slot blank" }),
          h("div", { class: "nm" }, e.k === "loot_table" ? h("a", { href: "#loot=" + e.id }, label) : label, " ", h("span", { class: "muted mono" }, cnt)),
          h("div", { class: "pc" }, fmtP(e.p)),
          h("div", { class: "pc" }, e.k === "empty" ? "" : fmtN(e.ec || 0)),
          h("div", { class: "bar", style: `width:${Math.max(2, e.p * 260)}px` }),
          h("span", { class: "muted mono" }, `w${e.w}`), e.cond ? h("span", { class: "muted" }, e.ch < 1 ? `${fmtP(e.ch)} chance` : "conditional") : null));
      }
      box.append(pool);
    });
    return box;
  }
  async function page(id) {
    const pg = $("#page"); pg.innerHTML = "";
    const t = S.d.loot[id];
    if (!t) { pg.append(h("div", { class: "empty" }, "Unknown loot table " + id)); return; }
    const where = t.origin === "quicreate" ? (t.over ? `Quicreate override of ${t.over}` : "Quicreate") : t.src;
    pg.append(h("div", null, h("a", { href: "#loot" }, "← all loot tables")),
      h("div", { class: "agerow" }, h("h2", { style: "margin:6px 0" }, id),
        h("button", { class: "btn primary", onclick: () => go("lootedit", id) }, "Edit"),
        h("button", { class: "btn", onclick: () => go("lootnew", id) }, "Copy as new"),
        h("button", { class: "btn", onclick: () => go("lootcmp", id) }, "Compare…"),
        t.over ? h("button", { class: "btn", onclick: () => restore(id) }, "Restore mod's table") : null,
        !t.disabled ? h("button", { class: "btn", onclick: () => remove(id) }, t.origin === "quicreate" && !t.over ? "Delete" : "Turn off") : null),
      h("div", { class: "muted" }, (t.type || "no type") + "  ·  " + where));
    if (t.disabled) {
      pg.append(h("div", { class: "lnote bad" }, `Turned off by Quicreate: an override with no pools. The mod's table (${t.over}) is shown faded below; Restore brings it back.`));
      if (t.orig) pg.append(poolsView(t.orig, true));
    } else pg.append(poolsView(t));
    const ub = usedBy(id), mods = modifiersFor(id);
    pg.append(h("h3", null, `Used by (${ub.length})`),
      ub.length ? h("div", { class: "lootlist" }, ub.map(u => h("a", { href: "#loot=" + u }, u)))
        : h("div", { class: "muted" }, "No other loot table pulls this one in (chests, mobs and blocks point at tables from code or structures, which the studio can't see)."));
    if (mods.length) pg.append(h("h3", null, `Loot modifiers adding to it (${mods.length})`),
      h("div", { class: "muted", style: "margin-bottom:4px" }, "Global loot modifiers run after the table. They're mod code with their own JSON, so they're shown here but edited by hand."),
      h("table", { class: "t" }, mods.map(m => h("tr", null, h("td", { class: "mono" }, m.id), h("td", { class: "muted" }, m.type),
        h("td", null, (m.items || []).slice(0, 8).map(k => S.d.items[k] ? slotEl({ o: [{ i: k }] }) : h("span", { class: "mono muted" }, k + " "))), h("td", { class: "muted" }, m.src)))));
    const btn = h("button", { class: "btn", style: "margin-top:10px" }, "Show JSON");
    btn.onclick = async () => {
      const res = await fetch("/api/loot?id=" + encodeURIComponent(id)).then(x => x.json());
      btn.replaceWith(h("div", null, h("div", { class: "muted mono" }, res.file || ""), h("pre", { class: "json" }, res.text || res.error)));
    };
    pg.append(btn);
  }

  // ------------------------------------------------------------------ list page
  function list() {
    const pg = $("#page"); pg.innerHTML = "";
    const all = Object.keys(S.d.loot).sort();
    const q = h("input", { type: "search", class: "lsearch", placeholder: "Filter tables (e.g. quicreate:chests, mars, blocks/ to include block drops)" });
    const onlyQ = h("input", { type: "checkbox" });
    const box = h("div", { class: "lootlist" });
    const draw = () => {
      box.innerHTML = "";
      const f = q.value.trim().toLowerCase();
      let shown = 0;
      for (const id of all) {
        const t = S.d.loot[id];
        if (onlyQ.checked && t.origin !== "quicreate") continue;
        if (!f && !onlyQ.checked && id.split(":")[1].startsWith("blocks/")) continue;
        if (f && !id.includes(f)) continue;
        const tag = t.origin === "quicreate" ? (t.disabled ? "Quicreate: turned off" : t.over ? "Quicreate override" : "Quicreate") : t.src.replace(/\.jar$/, "");
        box.append(h("div", null, h("a", { href: "#loot=" + id }, id), " ", h("span", { class: "src " + t.origin, style: "font-size:10px" }, tag)));
        if (++shown >= 800) break;
      }
    };
    q.addEventListener("input", draw); onlyQ.addEventListener("change", draw);
    pg.append(h("div", { class: "agerow" }, h("h2", { style: "margin:6px 0" }, `Loot tables (${all.length})`),
      h("button", { class: "btn primary", onclick: () => go("lootnew") }, "+ New loot table"),
      h("button", { class: "btn", onclick: () => go("lootcmp") }, "Compare tables")),
      h("div", { class: "muted", style: "margin-bottom:8px" }, "Block drop tables are hidden unless you search for them. Click a table to view, edit, copy or compare it."),
      h("div", { class: "agerow" }, q, h("label", null, onlyQ, " only Quicreate's")), h("div", { style: "height:6px" }), box);
    draw();
  }

  // ------------------------------------------------------------------ editor
  async function openEdit(id) {
    const info = await fetch(`/api/edit/info?kind=loot&id=${encodeURIComponent(id)}`).then(r => r.json());
    if (!info.text) { $("#page").innerHTML = ""; $("#page").append(h("div", { class: "empty" }, "Unknown loot table " + id)); return; }
    let json;
    try { json = JSON.parse(info.text); } catch (e) { json = null; }
    Object.assign(L, { id, info, json: json || { pools: [] }, tab: json ? "visual" : "json", jsonErr: json ? null : "This file isn't valid JSON: fix it in the JSON tab.", rawText: info.text });
    render();
  }
  function openNew(from) {
    Object.assign(L, { id: null, info: null, tab: "visual", jsonErr: null, rawText: null,
      json: { type: "minecraft:chest", pools: [{ rolls: 1, entries: [] }] }, group: "chests", name: "" });
    if (from) {
      fetch(`/api/edit/info?kind=loot&id=${encodeURIComponent(from)}`).then(r => r.json()).then(info => {
        try { L.json = JSON.parse(info.text); } catch (e) { /* keep blank */ }
        const p = from.split(":")[1] || "";
        L.group = p.includes("/") ? p.slice(0, p.lastIndexOf("/")) : "misc";
        L.name = p.split("/").pop() + "_copy";
        L.copiedFrom = from;
        render();
      });
    } else L.copiedFrom = null;
    render();
  }
  const newId = () => `quicreate:${L.group.replace(/^\/+|\/+$/g, "")}/${L.name}`;

  function render() {
    const pg = $("#page"); pg.innerHTML = "";
    const title = L.id ? `Edit loot table ${L.id}` : "New loot table" + (L.copiedFrom ? ` (copy of ${L.copiedFrom})` : "");
    const target = L.id ? L.info.target + " · " + L.info.rel : `new Quicreate file · data/quicreate/loot_tables/${L.group}/${L.name || "…"}.json`;
    const head = h("div", null,
      h("div", null, h("a", { href: L.id ? "#loot=" + L.id : "#loot" }, L.id ? "← back to the table" : "← all loot tables")),
      h("div", { class: "agerow" }, h("h2", { style: "margin:6px 0" }, title)),
      h("div", { class: "muted" }, "Saves to: ", h("span", { class: "mono" }, target)));
    pg.append(head);
    if (!L.id) {
      const grp = h("input", { class: "tsel", value: L.group, style: "width:180px" });
      const nm = h("input", { class: "tsel", value: L.name, placeholder: "name", style: "width:220px" });
      grp.oninput = () => { L.group = grp.value.toLowerCase().replace(/[^a-z0-9_/]/g, "_"); refresh(); };
      nm.oninput = () => { L.name = nm.value.toLowerCase().replace(/[^a-z0-9_]/g, "_"); refresh(); };
      pg.append(h("div", { class: "agerow" }, h("b", null, "Id:"), h("span", { class: "mono" }, "quicreate:"), grp, h("span", { class: "mono" }, "/"), nm));
    }
    const tabs = h("div", { class: "subtabs" },
      ["visual", "json"].map(t => h("button", { class: L.tab === t ? "on" : "", onclick: () => { if (t === "visual" && L.jsonErr) return toast("Fix the JSON first", true); L.tab = t; render(); } }, t === "visual" ? "Visual" : "JSON")));
    const body = h("div", { class: "lbody" });
    pg.append(tabs, body, h("div", { class: "eissues", id: "lissues" }),
      h("div", { class: "agerow", style: "margin-top:10px" },
        h("button", { class: "btn primary", onclick: save }, "Save"),
        h("button", { class: "btn", onclick: () => history.back() }, "Cancel"),
        L.id && (L.info.inSrc || L.info.inJar) ? h("button", { class: "btn", onclick: () => remove(L.id, L.info) }, L.info.inJar ? "Turn off this table" : "Delete this table") : null));
    if (L.tab === "json") {
      const ta = h("textarea", { class: "ljson", spellcheck: "false" });
      ta.value = L.jsonErr && L.rawText != null ? L.rawText : JSON.stringify(L.json, null, 2);
      ta.oninput = () => {
        L.rawText = ta.value;
        try { L.json = JSON.parse(ta.value); L.jsonErr = null; } catch (e) { L.jsonErr = "JSON: " + e.message; }
        refresh();
      };
      body.append(ta);
    } else body.append(visual());
    refresh();
  }

  // the table, pools and entries
  function visual() {
    const t = L.json;
    const pools = Array.isArray(t.pools) ? t.pools : [];   // a table without "pools" stays without it until a pool is added
    const box = h("div");
    const typeSel = h("select", { class: "tsel" }, h("option", { value: "" }, "(no type)"),
      [...new Set([...TYPES, ...(t.type ? [mc(t.type)] : [])])].map(x => h("option", { value: x }, x.replace("minecraft:", ""))));
    typeSel.value = t.type ? mc(t.type) : "";
    typeSel.onchange = () => { if (typeSel.value) t.type = typeSel.value; else delete t.type; refresh(); };
    box.append(h("div", { class: "agerow" }, h("b", null, "Type"), typeSel,
      t.random_sequence ? h("span", { class: "muted mono" }, "random_sequence: " + t.random_sequence) : null,
      h("span", { class: "muted" }, "Other top-level fields are kept as they are.")));
    pools.forEach((p, i) => box.append(poolEl(p, i)));
    box.append(h("button", { class: "btn", onclick: () => { if (!Array.isArray(t.pools)) t.pools = []; t.pools.push({ rolls: 1, entries: [] }); render(); } }, "+ Pool"));
    return box;
  }

  // number provider -> [min, max] when it's a plain number or min/max range; null otherwise (edit in JSON)
  function rangeOf(v) {
    if (v == null) return [1, 1];
    if (typeof v === "number") return [v, v];
    if (typeof v === "object" && (v.type == null || same(v.type, "uniform")) && typeof v.min === "number" && typeof v.max === "number") return [v.min, v.max];
    return null;
  }
  const makeRange = (lo, hi, keepType) => lo === hi ? lo : { ...(keepType ? { type: "minecraft:uniform" } : {}), min: lo, max: hi };
  function rangeInputs(get, set, opts = {}) {
    const r = rangeOf(get());
    if (!r) return h("span", { class: "mono muted", title: "Edit this in the JSON tab" }, JSON.stringify(get()));
    const a = h("input", { type: "number", class: "tsel num", value: r[0], step: opts.step || "1", min: "0" });
    const b = h("input", { type: "number", class: "tsel num", value: r[1], step: opts.step || "1", min: "0" });
    const upd = () => {
      let lo = Number(a.value), hi = Number(b.value === "" ? a.value : b.value);
      if (!isFinite(lo)) lo = 0; if (!isFinite(hi)) hi = lo;
      if (hi < lo) hi = lo;
      const cur = get();
      set(makeRange(lo, hi, cur && typeof cur === "object" ? cur.type != null : true));
      refresh();
    };
    a.oninput = upd; b.oninput = upd;
    return h("span", { class: "rng" }, a, "–", b);
  }

  function condChip(c, onRemove) {
    const t = mc(c.condition || "?").replace("minecraft:", "");
    const label = t === "random_chance" ? `${fmtP(Number(c.chance))} chance`
      : t === "random_chance_with_looting" ? `${fmtP(Number(c.chance))} +${fmtP(Number(c.looting_multiplier || 0))}/looting`
        : t === "killed_by_player" ? "killed by player" : t === "survives_explosion" ? "survives explosion" : t.replace(/_/g, " ");
    return h("span", { class: "chip", title: JSON.stringify(c, null, 1) }, label, onRemove ? h("b", { class: "x", onclick: onRemove, title: "remove" }, "×") : null);
  }

  function poolEl(p, i) {
    const t = L.json;
    const entries = Array.isArray(p.entries) ? p.entries : [];
    const ents = () => (Array.isArray(p.entries) ? p.entries : (p.entries = []));
    const hadConds = Array.isArray(p.conditions);
    const conds = () => (p.conditions = p.conditions || []);   // created when needed; removed again only if we created it
    const findC = name => conds().findIndex(c => same(c.condition, name));
    const tidy = () => { if (!hadConds && p.conditions && !p.conditions.length) delete p.conditions; };
    const chanceIdx = findC("random_chance");
    const chance = h("input", { type: "number", class: "tsel num", step: "1", min: "0", max: "100",
      value: chanceIdx >= 0 ? +(Number(conds()[chanceIdx].chance) * 100).toFixed(4) : 100, title: "Chance this pool runs at all (random_chance)" });
    chance.oninput = () => {
      const v = Math.max(0, Math.min(100, Number(chance.value)));
      const k = findC("random_chance");
      if (v >= 100) { if (k >= 0) conds().splice(k, 1); }
      else if (k >= 0) conds()[k].chance = +(v / 100).toFixed(6);
      else conds().push({ condition: "minecraft:random_chance", chance: +(v / 100).toFixed(6) });
      tidy(); refresh();
    };
    const kbp = h("input", { type: "checkbox" }); kbp.checked = findC("killed_by_player") >= 0;
    kbp.onchange = () => {
      const k = findC("killed_by_player");
      if (kbp.checked && k < 0) conds().push({ condition: "minecraft:killed_by_player" });
      if (!kbp.checked && k >= 0) conds().splice(k, 1);
      tidy(); refresh();
    };
    const others = conds().filter(c => !same(c.condition, "random_chance") && !same(c.condition, "killed_by_player"));
    const bonus = h("input", { type: "number", class: "tsel num", step: "0.5", min: "0", value: typeof p.bonus_rolls === "number" ? p.bonus_rolls : 0, title: "Extra rolls per point of luck" });
    bonus.oninput = () => { const v = Number(bonus.value); if (v) p.bonus_rolls = v; else delete p.bonus_rolls; refresh(); };
    const move = d => { const j = i + d; if (j < 0 || j >= t.pools.length) return; [t.pools[i], t.pools[j]] = [t.pools[j], t.pools[i]]; render(); };
    tidy();
    const head = h("div", { class: "lph" },
      h("b", null, `Pool ${i + 1}`),
      h("span", null, "rolls ", rangeInputs(() => p.rolls, v => { p.rolls = v; })),
      h("span", { title: "bonus_rolls" }, "per luck ", typeof p.bonus_rolls === "object" ? h("span", { class: "mono muted" }, JSON.stringify(p.bonus_rolls)) : bonus),
      h("span", null, chance, "% chance"),
      h("label", null, kbp, " killed by player"),
      others.map(c => condChip(c, () => { conds().splice(conds().indexOf(c), 1); tidy(); render(); })),
      h("span", { class: "lodd", "data-pool": i }),
      h("span", { style: "flex:1" }),
      h("button", { class: "btn sm", title: "move up", onclick: () => move(-1) }, "↑"),
      h("button", { class: "btn sm", title: "move down", onclick: () => move(1) }, "↓"),
      h("button", { class: "btn sm", title: "remove pool", onclick: () => { if (entries.length && !confirm(`Remove pool ${i + 1} and its ${entries.length} entries?`)) return; t.pools.splice(i, 1); render(); } }, "✕"));
    const rows = h("div", { class: "lents" },
      h("div", { class: "lent lhead" }, h("div"), h("div", null, "Entry"), h("div", null, "weight"), h("div", null, "count"), h("div", { class: "r" }, "per roll"), h("div", { class: "r" }, "per open"), h("div")));
    entries.forEach((e, j) => rows.append(entryEl(p, e, i, j)));
    rows.append(addRow(ents));
    return h("div", { class: "lpool" }, head, rows);
  }

  function entryEl(p, e, pi, ei) {
    const t = mc(e.type || "minecraft:item");
    const comp = ["minecraft:alternatives", "minecraft:group", "minecraft:sequence"].includes(t);
    const hadFns = Array.isArray(e.functions);
    const fns = () => (e.functions = e.functions || []);     // created when needed; removed again only if we created it
    const tidy = () => { if (!hadFns && e.functions && !e.functions.length) delete e.functions; };
    const idxOf = name => fns().findIndex(f => same(f.function, name) && !f.conditions);
    let icon, label;
    if (t === "minecraft:item") { icon = slotEl({ o: [{ i: e.name }] }); label = nameOf(e.name); }
    else if (t === "minecraft:tag") { icon = slotEl({ o: [{ t: e.name }] }); label = "#" + e.name + (e.expand ? " (one of)" : " (all)"); }
    else if (t === "minecraft:loot_table") { icon = h("div", { class: "slot blank lt" }, "T"); label = h("a", { href: "#loot=" + e.name }, "table " + e.name); }
    else if (t === "minecraft:empty") { icon = h("div", { class: "slot blank" }); label = h("i", null, "nothing (empty roll)"); }
    else if (comp) { icon = h("div", { class: "slot blank lt" }, "⋯"); label = `${t.replace("minecraft:", "")} of ${(e.children || []).length} (edit in JSON)`; }
    else { icon = h("div", { class: "slot blank" }); label = t + (e.name ? " " + e.name : ""); }
    const idTxt = t === "minecraft:item" || t === "minecraft:tag" ? h("div", { class: "mono muted small" }, e.name) : null;

    const w = h("input", { type: "number", class: "tsel num", min: "0", step: "1", value: e.weight ?? 1 });
    w.oninput = () => { const v = Number(w.value); if (v === 1) delete e.weight; else e.weight = Math.max(0, v); refresh(); };

    // count = the entry's own set_count (unconditional, not "add")
    let count = h("span", { class: "muted" }, "—");
    if (!comp && t !== "minecraft:empty" && t !== "minecraft:loot_table") {
      const k = fns().findIndex(f => same(f.function, "set_count") && !f.conditions && !f.add);
      count = rangeInputs(() => (k >= 0 ? fns()[k].count : 1), v => {
        const kk = fns().findIndex(f => same(f.function, "set_count") && !f.conditions && !f.add);
        if (v === 1 && kk >= 0 && Object.keys(fns()[kk]).length <= 2) fns().splice(kk, 1);
        else if (kk >= 0) fns()[kk].count = v;
        else if (v !== 1) fns().unshift({ function: "minecraft:set_count", count: v });
        tidy();
      });
    }
    // extras: toggles for common functions
    const toggle = (label, name, make, title, extra) => {
      const on = idxOf(name) >= 0;
      const cb = h("input", { type: "checkbox" }); cb.checked = on;
      cb.onchange = () => {
        const k = idxOf(name);
        if (cb.checked && k < 0) fns().push(make()); else if (!cb.checked && k >= 0) fns().splice(k, 1);
        tidy(); render();
      };
      return h("label", { class: "tg", title }, cb, label, on && extra ? extra(fns()[idxOf(name)]) : null);
    };
    const extras = comp || t === "minecraft:empty" || t === "minecraft:loot_table" ? [] : [
      toggle("looting", "looting_enchant", () => ({ function: "minecraft:looting_enchant", count: { type: "minecraft:uniform", min: 0, max: 1 } }),
        "Looting adds this many per level (looting_enchant)", f => h("span", null, " +", rangeInputs(() => f.count, v => { f.count = typeof v === "number" ? v : { type: "minecraft:uniform", ...v }; }))),
      toggle("enchant", "enchant_with_levels", () => ({ function: "minecraft:enchant_with_levels", levels: 30, treasure: false }),
        "Enchant as if at an enchanting table with this many levels", f => {
          if (typeof f.levels !== "number") return h("span", { class: "mono muted" }, " " + JSON.stringify(f.levels));
          const lv = h("input", { type: "number", class: "tsel num", min: "1", value: f.levels });
          lv.oninput = () => { f.levels = Math.max(1, Number(lv.value) || 1); refresh(); };
          const tr = h("input", { type: "checkbox" }); tr.checked = !!f.treasure;
          tr.onchange = () => { f.treasure = tr.checked; refresh(); };
          return h("span", null, " lvl ", lv, h("label", { title: "allow treasure enchantments" }, tr, "treasure"));
        }),
      toggle("smelt", "furnace_smelt", () => ({ function: "minecraft:furnace_smelt", conditions: [clone(ON_FIRE)] }),
        "Drops cooked when the mob was on fire (furnace_smelt)"),
      toggle("decay", "explosion_decay", () => ({ function: "minecraft:explosion_decay" }), "Fewer survive an explosion (explosion_decay)"),
    ];
    // the vanilla smelt is conditional, so look for it with conditions too
    if (!comp) {
      const smeltIdx = fns().findIndex(f => same(f.function, "furnace_smelt"));
      if (smeltIdx >= 0 && extras[2]) extras[2].querySelector("input").checked = true;
      if (extras[2]) extras[2].querySelector("input").onchange = ev => {
        const k = fns().findIndex(f => same(f.function, "furnace_smelt"));
        if (ev.target.checked && k < 0) fns().push({ function: "minecraft:furnace_smelt", conditions: [clone(ON_FIRE)] });
        if (!ev.target.checked && k >= 0) fns().splice(k, 1);
        tidy(); render();
      };
    }
    const known = f => KNOWN_FN.some(n => same(f.function, n)) && !(same(f.function, "set_count") && (f.conditions || f.add)) && !(same(f.function, "looting_enchant") && f.conditions) && !(same(f.function, "enchant_with_levels") && f.conditions);
    const otherFns = fns().filter(f => !known(f));
    const chips = [
      ...otherFns.map(f => h("span", { class: "chip fn", title: JSON.stringify(f, null, 1) }, String(f.function || "?").replace("minecraft:", "").replace(/_/g, " "),
        h("b", { class: "x", title: "remove", onclick: () => { fns().splice(fns().indexOf(f), 1); tidy(); render(); } }, "×"))),
      ...(e.conditions || []).map(c => condChip(c, () => { e.conditions.splice(e.conditions.indexOf(c), 1); if (!e.conditions.length) delete e.conditions; render(); })),
    ];
    tidy();
    const odd = h("div", { class: "r lodd-e", "data-pool": pi, "data-ent": ei }), oddOpen = h("div", { class: "r lodd-o", "data-pool": pi, "data-ent": ei });
    // line 1: icon, name, weight, count, odds, remove; line 2 (under the name): extras and other functions/conditions
    const row = h("div", { class: "lent" + (comp ? " comp" : "") },
      icon, h("div", { class: "lnm" }, h("div", null, label), idTxt),
      t === "minecraft:empty" || !comp ? w : h("span", { class: "muted" }, "—"),
      count, odd, oddOpen,
      h("button", { class: "btn sm", title: "remove entry", onclick: () => { p.entries.splice(ei, 1); render(); } }, "✕"),
      extras.length || chips.length ? h("div", { class: "lex lex2" }, extras, chips) : null);
    return row;
  }

  function entryFromDrop(d) {
    if (!d) return null;
    if (d.kind === "item") { if (isFluid(d.key)) { toast("Loot tables drop items, not fluids", true); return null; } return { type: "minecraft:item", name: d.key }; }
    if (d.kind === "tag") return { type: "minecraft:tag", name: d.tag, expand: true };
    if (d.kind === "recipe" && d.r && d.r.out[0] && d.r.out[0].i) return { type: "minecraft:item", name: d.r.out[0].i };
    return null;
  }
  function entryFromText(s) {
    s = s.trim();
    if (!s) return null;
    if (s.startsWith("#")) return { type: "minecraft:tag", name: s.slice(1), expand: true };
    if (/^(table|loot):/.test(s)) return { type: "minecraft:loot_table", name: s.replace(/^(table|loot):/, "") };
    if (S.d.loot[s] && !S.d.items[s]) return { type: "minecraft:loot_table", name: s };
    if (!s.includes(":")) s = "minecraft:" + s;
    return { type: "minecraft:item", name: s };
  }
  function addRow(ents) {
    const inp = h("input", { class: "tsel", placeholder: "item id, #tag or table:ns:path", style: "width:220px;max-width:100%", list: "litems" });
    const add = () => { const e = entryFromText(inp.value); if (!e) return; ents().push(e); render(); };
    inp.addEventListener("keydown", ev => { if (ev.key === "Enter") add(); });
    const zone = h("div", { class: "lent ladd" }, h("div", { class: "slot blank" }, "+"),
      h("div", { class: "lex", style: "grid-column: 2 / -1" }, h("span", { class: "muted" }, "Drop items or #tags here, or type:"), inp,
        h("button", { class: "btn sm", onclick: add }, "Add"),
        h("button", { class: "btn sm", title: "an empty entry: weight for rolling nothing", onclick: () => { ents().push({ type: "minecraft:empty", weight: 1 }); render(); } }, "+ nothing")));
    zone.addEventListener("dragover", ev => { ev.preventDefault(); zone.classList.add("over"); });
    zone.addEventListener("dragleave", () => zone.classList.remove("over"));
    zone.addEventListener("drop", ev => {
      ev.preventDefault(); zone.classList.remove("over");
      let d = null; try { d = JSON.parse(ev.dataTransfer.getData("text/x-studio")); } catch (e) { /* not ours */ }
      const e = entryFromDrop(d); if (e) { ents().push(e); render(); }
    });
    return zone;
  }

  // live odds + checks, without rebuilding the inputs (keeps focus while typing)
  function refresh() {
    if (!L.json) return;
    let od = [];
    try { od = odds(L.json); } catch (e) { od = []; }
    document.querySelectorAll(".lodd").forEach(el => {
      const o = od[+el.dataset.pool]; if (!o) return;
      el.textContent = `≈ ${fmtN(o.open)} items per open` + (o.total === 0 && ((L.json.pools || [])[+el.dataset.pool] || {}).entries?.length ? " · total weight 0" : "");
    });
    document.querySelectorAll(".lodd-e").forEach(el => { const o = od[+el.dataset.pool]; const e = o && o.e[+el.dataset.ent]; el.textContent = e ? fmtP(e.p) : ""; });
    document.querySelectorAll(".lodd-o").forEach(el => { const o = od[+el.dataset.pool]; const e = o && o.e[+el.dataset.ent]; el.textContent = e ? fmtN(e.ec) : ""; });
    const box = $("#lissues"); if (!box) return;
    const iss = validate(L.json);
    box.innerHTML = "";
    box.append(...(iss.length ? iss.map(([k, m]) => h("div", { class: k }, (k === "bad" ? "✖ " : k === "warn" ? "⚠ " : "ℹ ") + m)) : [h("div", { class: "ok" }, "No problems found.")]));
  }

  function validate(t) {
    const out = [];
    if (L.jsonErr) { out.push(["bad", L.jsonErr]); return out; }
    if (!L.id && !L.name) out.push(["bad", "A new table needs a name."]);
    if (!L.id && L.name && S.d.loot[newId()]) out.push(["bad", `${newId()} already exists: pick another name.`]);
    if (!t || typeof t !== "object" || Array.isArray(t)) { out.push(["bad", "A loot table is a JSON object."]); return out; }
    if (t.pools != null && !Array.isArray(t.pools)) { out.push(["bad", "\"pools\" must be a list."]); return out; }
    if (!(t.pools || []).length) out.push(["warn", "No pools: this table drops nothing."]);
    const tableNs = (L.id || "quicreate:x").split(":")[0];
    const deps = new Set(S.d.quicreateDeps || []);
    const unknownItems = new Set(), outsideMods = new Set(), badTags = new Set(), badTables = new Set();
    const walk = es => (es || []).forEach(e => {
      const ty = mc(e.type || "minecraft:item");
      if (ty === "minecraft:item" && e.name) {
        if (!S.d.items[mc(e.name)] && mc(e.name) !== "minecraft:air") unknownItems.add(e.name);   // air = "nothing", valid
        const ns = mc(e.name).split(":")[0];
        if (!["minecraft", "forge", "quicreate", tableNs].includes(ns) && !deps.has(ns)) outsideMods.add(ns);
      }
      if (ty === "minecraft:tag" && e.name && !(S.d.tags[e.name] || []).length) badTags.add(e.name);
      if (ty === "minecraft:loot_table" && e.name && !S.d.loot[mc(e.name)]) badTables.add(e.name);
      walk(e.children);
    });
    (t.pools || []).forEach((p, i) => {
      if (!(p.entries || []).length) out.push(["warn", `Pool ${i + 1} has no entries.`]);
      else {
        const flat = []; flatten(p.entries, flat, null, 1);
        if (flat.length && !flat.some(e => e.w > 0)) out.push(["warn", `Pool ${i + 1}: every weight is 0, so it never drops anything.`]);
      }
      if (numAvg(p.rolls, 1) === 0) out.push(["warn", `Pool ${i + 1} rolls 0 times.`]);
      walk(p.entries);
    });
    if (unknownItems.size) out.push(["bad", `Unknown item${unknownItems.size > 1 ? "s" : ""}: ${[...unknownItems].join(", ")}. Minecraft refuses the whole table when one item doesn't exist (it drops nothing).`]);
    if (outsideMods.size) out.push(["warn", `Uses items from ${[...outsideMods].join(", ")}, which Quicreate doesn't depend on. If that mod is missing, the whole table fails to load.`]);
    if (badTags.size) out.push(["bad", `Empty or unknown tag${badTags.size > 1 ? "s" : ""}: ${[...badTags].map(x => "#" + x).join(", ")}.`]);
    if (badTables.size) out.push(["warn", `Pulls in table${badTables.size > 1 ? "s" : ""} the studio doesn't know: ${[...badTables].join(", ")}.`]);
    if (!L.id) out.push(["info", "A new table does nothing until something points at it: pull it into another table (Add → table:" + newId() + "), give it to a chest in a structure, or use it from code."]);
    return out;
  }

  // ------------------------------------------------------------------ save / remove / restore
  async function post(url, body) {
    const r = await fetch(url, { method: "POST", body: JSON.stringify(body) });
    return { status: r.status, ...(await r.json()) };
  }
  async function reload() { const keep = location.hash; await load(); if (location.hash !== keep) location.hash = keep; }
  async function save() {
    const bad = validate(L.json).filter(x => x[0] === "bad");
    if (L.jsonErr) { toast(L.jsonErr, true); return; }
    if (bad.length && !confirm("There are problems:\n\n" + bad.map(x => "• " + x[1]).join("\n") + "\n\nSave anyway?")) return;
    const body = { kind: "loot", json: L.json };
    if (L.id) { body.id = L.id; body.mtime = L.info.mtime; } else { body.group = L.group; body.name = L.name; }
    let res = await post("/api/edit/save", body);
    if (res.status === 409) {
      if (!L.id) { toast(res.error, true); return; }
      if (!confirm(res.error + (res.current ? "\n\nIts current content:\n" + res.current.slice(0, 800) : "") + "\n\nOverwrite it with your version?")) return;
      const info = await fetch(`/api/edit/info?kind=loot&id=${encodeURIComponent(L.id)}`).then(r => r.json());
      body.mtime = info.mtime; res = await post("/api/edit/save", body);
    }
    if (res.error) { toast("Save failed: " + res.error, true); return; }
    toast("Saved " + res.rel);
    const id = L.id || newId();
    await reload();
    go("loot", id);
  }
  async function remove(id, info) {
    info = info || await fetch(`/api/edit/info?kind=loot&id=${encodeURIComponent(id)}`).then(r => r.json());
    const how = info.inJar ? `This writes an override with no pools at ${info.rel}, so the table drops nothing.` : `This deletes ${info.rel} from Quicreate.`;
    if (!confirm(`${info.inJar ? "Turn off" : "Delete"} ${id}?\n\n${how}\nA backup is kept and you can revert it on the Changes page.`)) return;
    const res = await post("/api/edit/remove", { kind: "loot", id, mtime: info.mtime });
    if (res.error) { toast("Failed: " + res.error, true); return; }
    toast(`${id}: ${res.how}`);
    await reload();
    go("loot", info.inJar ? id : null);
  }
  async function restore(id) {
    const info = await fetch(`/api/edit/info?kind=loot&id=${encodeURIComponent(id)}`).then(r => r.json());
    if (!confirm(`Restore ${id}?\n\nThis deletes Quicreate's override ${info.rel} so the mod's own table loads again.`)) return;
    const res = await post("/api/edit/restore", { kind: "loot", id, mtime: info.mtime });
    if (res.error) { toast("Restore failed: " + res.error, true); return; }
    toast("Restored " + id);
    await reload(); go("loot", id);
  }
  const toast = (m, bad) => Edit.toast(m, bad);

  // ------------------------------------------------------------------ compare
  function compare(arg) {
    const pg = $("#page"); pg.innerHTML = "";
    const ids = (arg || "").split("|").filter(Boolean).slice(0, 4);
    const ins = [0, 1, 2, 3].map(k => {
      const inp = h("input", { class: "tsel", list: "ltables", value: ids[k] || "", placeholder: `table ${k + 1}`, style: "width:330px;max-width:100%" });
      inp.addEventListener("change", () => go("lootcmp", [...ins].map(x => x.value.trim()).filter(x => S.d.loot[x]).join("|")));
      return inp;
    });
    pg.append(h("div", null, h("a", { href: "#loot" }, "← all loot tables")),
      h("h2", null, "Compare loot tables"),
      h("div", { class: "muted", style: "margin-bottom:8px;max-width:900px" }, "Expected amount of each item per open (chest), kill or block break, using the same odds as the table pages. Conditions other than random chance are taken as met. Items only one table drops are highlighted."),
      h("div", { class: "agerow" }, ins));
    const tabs = ids.filter(x => S.d.loot[x]);
    if (!tabs.length) { pg.append(h("div", { class: "muted" }, "Pick up to four tables (type to search).")); return; }
    const rows = new Map();   // key -> {label, kind, id, per: [ec…], pr: [chance any…]}
    tabs.forEach((tid, ti) => {
      for (const p of S.d.loot[tid].pools) for (const e of p.e) {
        if (e.k === "empty") continue;
        const key = e.k + ":" + e.id;
        let r = rows.get(key);
        if (!r) rows.set(key, r = { k: e.k, id: e.id, per: tabs.map(() => 0) });
        r.per[ti] += e.ec || 0;
      }
    });
    const list = [...rows.values()].sort((a, b) => Math.max(...b.per) - Math.max(...a.per));
    const totals = tabs.map((_, ti) => list.reduce((a, r) => a + r.per[ti], 0));
    const tbl = h("table", { class: "t lcmp" },
      h("tr", null, h("th", null, ""), h("th", null, "Item"), tabs.map(tid => h("th", { class: "r lch", title: tid }, h("a", { href: "#loot=" + tid }, tid.replace(/^[^:]+:/, "").replace(/\//g, "/\u200b")), h("div", { class: "muted small" }, tid.split(":")[0])))),
      list.map(r => {
        const only = r.per.filter(x => x > 0).length === 1 && tabs.length > 1;
        const max = Math.max(...r.per);
        return h("tr", { class: only ? "only" : "" },
          h("td", null, r.k === "item" ? slotEl({ o: [{ i: r.id }] }) : r.k === "tag" ? slotEl({ o: [{ t: r.id }] }) : ""),
          h("td", { title: r.id || "" }, r.k === "item" ? nameOf(r.id) : r.k === "tag" ? "#" + r.id : r.k === "loot_table" ? h("a", { href: "#loot=" + r.id }, "table " + r.id) : r.k + " " + (r.id || "")),
          r.per.map(v => h("td", { class: "r mono" + (v && v === max && tabs.length > 1 ? " best" : "") }, v ? fmtN(v) : "·")));
      }),
      h("tr", { class: "tot" }, h("td"), h("td", null, h("b", null, "Items per open")), totals.map(v => h("td", { class: "r mono" }, h("b", null, fmtN(v))))),
      h("tr", { class: "tot" }, h("td"), h("td", null, "Different entries"), tabs.map((_, ti) => h("td", { class: "r mono" }, String(list.filter(r => r.per[ti] > 0).length)))));
    pg.append(h("div", { class: "lcmpwrap" }, tbl));
  }

  // datalists for the id inputs (built once per index load)
  function datalists() {
    for (const id of ["litems", "ltables"]) { const old = document.getElementById(id); if (old) old.remove(); }
    const items = h("datalist", { id: "litems" });
    for (const k of Object.keys(S.d.items)) if (!isFluid(k)) items.append(h("option", { value: k }));
    const tables = h("datalist", { id: "ltables" });
    for (const k of Object.keys(S.d.loot)) tables.append(h("option", { value: k }));
    document.body.append(items, tables);
  }

  return { page, list, openEdit, openNew, compare, datalists, odds, _test: { odds, validate, L } };
})();
window.Loot = Loot;
