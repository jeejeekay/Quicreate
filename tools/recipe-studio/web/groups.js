// Item grid families + hide toggles (2026-11-29).
//
// Families are worked out from item ids, per mod, first rule that gives a big enough family:
//   spawn eggs     ns:*_spawn_egg                    (2+)
//   colour         one dye colour word -> *          (4+)   e.g. create:*_seat, minecraft:*_wool
//   wood           one wood word -> *                 (4+)   e.g. minecraft:*_planks
//   same ending    ns:*_<last word>                   (6+)   e.g. create:*_slab, cards:*_card
// A family shows as one cell (its first item + a "+N" badge); clicking it opens the family in place. Grouping is
// off while searching or using the age / material / circuit filters, so matches always show one by one.
// Hide toggles drop whole categories from the grid (they never affect recipes, ages or anything else).
// Settings are remembered in localStorage (per browser).
const Groups = (() => {
  const COLORS = ["light_blue", "light_gray", "white", "orange", "magenta", "yellow", "lime", "pink", "gray", "cyan",
    "purple", "blue", "brown", "green", "red", "black"];
  const WOODS = ["dark_oak", "oak", "spruce", "birch", "jungle", "acacia", "mangrove", "cherry", "bamboo", "crimson", "warped"];
  const MIN = { egg: 2, colour: 4, wood: 4, end: 6 };
  const HIDE = {
    eggs: { label: "spawn eggs", test: k => /_spawn_egg$/.test(k) },
    cards: { label: "cards", test: k => k.startsWith("cards:") },
    discs: { label: "music discs", test: k => /(^|:|_)music_disc/.test(k) },
    sherds: { label: "pottery sherds", test: k => /_pottery_sherd$/.test(k) },
  };
  const KEY = "studio.grid";
  const st = { on: true, hide: {}, open: new Set() };
  try { Object.assign(st, JSON.parse(localStorage.getItem(KEY) || "{}")); st.open = new Set(); } catch (e) { /* storage off */ }
  const save = () => { try { localStorage.setItem(KEY, JSON.stringify({ on: st.on, hide: st.hide })); } catch (e) { /* storage off */ } };

  let famOf = new Map(), builtFor = null;
  const wordRe = w => new RegExp("(^|_)" + w + "(_|$)");
  function candidates(k) {
    const [ns, p] = [k.slice(0, k.indexOf(":")), k.slice(k.indexOf(":") + 1)];
    if (p.includes("/")) return [];
    const out = [];
    if (/_spawn_egg$/.test(p)) out.push(["egg", ns + ":*_spawn_egg"]);
    for (const c of COLORS) if (wordRe(c).test(p)) { out.push(["colour", ns + ":" + p.replace(wordRe(c), "$1*$2")]); break; }
    for (const w of WOODS) if (wordRe(w).test(p)) { out.push(["wood", ns + ":" + p.replace(wordRe(w), "$1*$2")]); break; }
    if (p.includes("_")) out.push(["end", ns + ":*_" + p.slice(p.lastIndexOf("_") + 1)]);
    return out;
  }
  function build() {
    if (builtFor === S.keys) return;
    builtFor = S.keys;
    const items = S.keys.filter(k => !isFluid(k));
    const cand = new Map(items.map(k => [k, candidates(k)]));
    const count = new Map();
    for (const cs of cand.values()) for (const [, f] of cs) count.set(f, (count.get(f) || 0) + 1);
    famOf = new Map();
    for (const [k, cs] of cand) {
      const hit = cs.find(([rule, f]) => count.get(f) >= MIN[rule]);
      if (hit) famOf.set(k, hit[1]);
    }
  }
  const label = f => {
    const [ns, pat] = [f.slice(0, f.indexOf(":")), f.slice(f.indexOf(":") + 1)];
    return pat.replace(/\*/g, "…").replace(/_/g, " ") + " · " + ns;
  };
  const hidden = k => Object.keys(HIDE).some(h => st.hide[h] && HIDE[h].test(k));
  const grouping = q => st.on && !q.length && !(window.Tech && Tech.active());

  // the cells for the grid: [{k}] single items, [{k, g, n, open}] family heads, [{k, member: g}] open members
  function layout(keys, q) {
    if (!grouping(q)) return keys.map(k => ({ k }));
    build();
    const members = new Map();
    for (const k of keys) { const f = famOf.get(k); if (f) (members.get(f) || members.set(f, []).get(f)).push(k); }
    const done = new Set(), out = [];
    for (const k of keys) {
      const f = famOf.get(k);
      const m = f && members.get(f);
      if (!m || m.length < 2) { out.push({ k }); continue; }
      if (done.has(f)) continue;
      done.add(f);
      if (st.open.has(f)) { out.push({ k: m[0], g: f, n: m.length, open: true }); for (const x of m.slice(1)) out.push({ k: x, member: f }); }
      else out.push({ k: m[0], g: f, n: m.length });
    }
    return out;
  }
  function decorate(cell, c) {
    if (c.g) {
      cell.classList.add("grp"); if (c.open) cell.classList.add("open");
      cell.dataset.g = c.g;
      cell.append(h("span", { class: "gbadge" }, c.open ? "−" : "+" + (c.n - 1)));
      cell.title = "";
    } else if (c.member) { cell.classList.add("gm"); cell.dataset.gm = c.member; }
  }
  function toggle(f) { if (st.open.has(f)) st.open.delete(f); else st.open.add(f); renderGrid(); }

  // filter-area controls
  function controls() {
    const box = $("#gridOpts"); if (!box) return;
    box.innerHTML = "";
    const on = h("input", { type: "checkbox" }); on.checked = st.on;
    on.onchange = () => { st.on = on.checked; st.open.clear(); save(); renderGrid(); };
    const all = h("button", { class: "btn sm", title: "open every family" }, "open all");
    all.onclick = () => { build(); for (const f of new Set(famOf.values())) st.open.add(f); renderGrid(); };
    const none = h("button", { class: "btn sm", title: "close every family" }, "close all");
    none.onclick = () => { st.open.clear(); renderGrid(); };
    box.append(h("label", { class: "chk", title: "Collapse families (stairs, slabs, colours, woods, spawn eggs…) into one cell; click a cell with a + badge to open it" }, on, " group families"), all, none,
      h("span", { class: "muted", style: "margin-left:4px" }, "hide:"),
      ...Object.entries(HIDE).map(([id, d]) => {
        const cb = h("input", { type: "checkbox" }); cb.checked = !!st.hide[id];
        cb.onchange = () => { st.hide[id] = cb.checked; save(); renderGrid(); };
        return h("label", { class: "chk" }, cb, " " + d.label);
      }));
  }
  return { layout, decorate, toggle, hidden, controls, familyOf: k => (build(), famOf.get(k)), label, state: st };
})();
window.Groups = Groups;
