/* Quicreate Recipe Studio: Book tab. Edits the Patchouli guide book through /api/book (see book.py).
   A section is one book entry; a step is a run of pages starting at a page with an "anchor". */
"use strict";

const Book = (() => {
  const B = {
    d: null,          // book from the server
    ver: "",          // "" = the live book, else a backup id (read-only)
    tab: null, sid: null,
    draft: null,      // section being edited (deep copy)
    tasks: {},        // task drafts of the draft's steps, by advancement id
    dirty: false,
    openStep: null,   // step id, "@intro" or "@outro"
    pageIdx: 0,       // selected page inside the open group
    view: "new",      // preview: "new" player or "done"
    pv: 0,            // first page shown in the preview
    msg: null,
  };
  const NSP = "quicreate:";
  const GOAL = "$(l)Goal:$()";
  const clone = x => JSON.parse(JSON.stringify(x));
  const ptype = p => { const t = p.type || "patchouli:text"; return t.includes(":") ? t : "patchouli:" + t; };
  const short = t => ptype({ type: t }).split(":")[1];
  const STEP_PAGE = "quicreate:milestone";   // one page: title, item, a line of text and the tick (book.py STEP_PAGE)
  const hasItem = p => ["spotlight", "milestone"].includes(short(p.type));
  const hasTick = p => ["quest", "milestone"].includes(short(p.type));
  const PAGE_TYPES = [
    ["milestone", "Milestone (item + done mark)"], ["text", "Text"], ["spotlight", "Item"], ["quest", "Goal + done mark"], ["crafting", "Crafting recipe"],
    ["smelting", "Smelting recipe"], ["blasting", "Blasting recipe"], ["smoking", "Smoking recipe"],
    ["campfire", "Campfire recipe"], ["stonecutting", "Stonecutting recipe"], ["smithing", "Smithing recipe"],
    ["entity", "Creature"], ["image", "Picture"], ["multiblock", "Build preview"], ["relations", "Related sections"],
    ["link", "Web link"], ["empty", "Blank page"]];
  const RECIPE_KINDS = { crafting: ["crafting_shaped", "crafting_shapeless"], smelting: ["minecraft:smelting"],
    blasting: ["minecraft:blasting"], smoking: ["minecraft:smoking"], campfire: ["minecraft:campfire_cooking"],
    stonecutting: ["minecraft:stonecutting"], smithing: ["minecraft:smithing"] };
  // lines of text a page type has room for (116 x 156 px pages, 9 px lines; from Patchouli's page classes)
  const CAP = { milestone: [10, 10], text: [17, 14], quest: [11, 11], spotlight: [12, 12], entity: [4, 4], image: [4, 4], multiblock: [4, 4],
    relations: [3, 3], link: [13, 11], crafting: [5, 5], smelting: [8, 8], blasting: [8, 8], smoking: [8, 8],
    campfire: [8, 8], stonecutting: [8, 8], smithing: [8, 8], empty: [0, 0] };

  // ------------------------------------------------------------------ server
  async function fetchBook(ver) {
    const r = await fetch("/api/book" + (ver ? "?version=" + encodeURIComponent(ver) : ""));
    return r.json();
  }
  async function op(body, quiet) {
    let res;
    try {
      const r = await fetch("/api/book/op", { method: "POST", body: JSON.stringify(body) });
      res = await r.json();
    } catch (e) { res = { error: "The studio's server didn't answer. Is its window still open?" }; }
    if (res.error) { flash(res.error, true); return null; }
    B.d = res.book; indexBook();
    if (!quiet) flash("Saved. Undo (or History) can take it back.");
    refreshBadge();
    return res;
  }
  function flash(text, bad) { B.msg = { text, bad }; const el = $("#bkmsg"); if (el) { el.textContent = text; el.className = "bkmsg" + (bad ? " bad" : ""); } }

  // ------------------------------------------------------------------ lookups
  let secById = new Map(), probBy = new Map();
  function indexBook() {
    secById = new Map(B.d.sections.map(s => [s.id, s]));
    probBy = new Map();
    for (const p of B.d.problems || []) { if (!probBy.has(p.sec)) probBy.set(p.sec, []); probBy.get(p.sec).push(p); }
    for (const id of ["ladvs", "lsecs", "lents", "ldims"]) { const o = document.getElementById(id); if (o) o.remove(); }
    const advs = h("datalist", { id: "ladvs" }), secs = h("datalist", { id: "lsecs" });
    for (const a of Object.keys(B.d.advs || {})) advs.append(h("option", { value: a }, advLabel(a)));
    for (const s of B.d.sections) secs.append(h("option", { value: s.id }, s.name));
    const ents = h("datalist", { id: "lents" }), dims = h("datalist", { id: "ldims" });
    for (const [k, v] of Object.entries((B.d.names || {}).entities || {})) ents.append(h("option", { value: k }, v));
    for (const k of (B.d.names || {}).dimensions || []) dims.append(h("option", { value: k }));
    document.body.append(advs, secs, ents, dims);
  }
  const tabOf = id => B.d.tabs.find(t => t.id === id);
  function stepName(st) {
    const p = (st.pages || [])[0];
    const raw = p && (p.title || p.name);
    return raw ? String(raw).replace(/\$\([^)]*\)/g, "") : st.id;
  }
  function advLabel(a) {
    const x = (B.d.advs || {})[a];
    if (!x) return a.split("/").pop() + " (missing)";
    if (x.sec) {
      const s = secById.get(x.sec), st = s && s.steps.find(q => q.id === x.step);
      const t = s && tabOf(s.tab);
      const sn = st ? stepName(st) : x.step;
      return (t ? t.name + " › " : "") + (s && s.name !== sn ? s.name + " › " : "") + sn;
    }
    return x.label || a;
  }
  const itemName = k => (S.d.items[k] ? S.d.items[k].n : k.split(":").pop().replace(/_/g, " "));
  const firstItem = s => (typeof s === "string" && s && !s.startsWith("tag:") && !s.endsWith(".png") ? s.split(",")[0].trim().split(/[{#]/)[0] : null);
  function stepItem(st) {
    const p = (st.pages || [])[0];
    if (p && hasItem(p)) { const i = firstItem(p.item); if (i) return i; }
    const t = st.task && B.tasks[st.task];
    const r = t && (t.rows || []).find(x => x.kind === "item");
    return r ? r.item : null;
  }
  function goalText(rows) {
    const parts = (rows || []).map(r =>
      r.kind === "item" ? `$(l)${r.count || 1}$() $(item)${itemName(r.item)}$()`
        : r.kind === "tag" ? `$(l)${r.count || 1}$() any #${r.tag}`
          : r.kind === "kill" ? `Defeat $(l)${(((B.d.names || {}).entities || {})[r.entity]) || r.entity}$()`
            : r.kind === "dim" ? `Travel to $(l)${r.to.split(":").pop().replace(/_/g, " ")}$()`
              : r.kind === "structure" ? `Find $(l)${r.structure.split(":").pop().replace(/_/g, " ")}$()` : "(custom task)");
    if (!parts.length) return "";
    return parts.length === 1 ? `${GOAL} ${parts[0]}` : GOAL + parts.map(p => "$(li)" + p).join("");
  }

  // ------------------------------------------------------------------ text layout (Minecraft font metrics)
  const WID = { " ": 4, "!": 2, '"': 4, "'": 2, "(": 4, ")": 4, "*": 4, ",": 2, ".": 2, ":": 2, ";": 2, "<": 5, ">": 5, "@": 7,
    I: 4, "[": 4, "]": 4, "`": 3, f: 5, i: 2, k: 5, l: 3, t: 4, "{": 4, "|": 2, "}": 4, "~": 7 };
  const COLORS = { 0: "#000", 1: "#00a", 2: "#0a0", 3: "#0aa", 4: "#a00", 5: "#a0a", 6: "#fa0", 7: "#aaa", 8: "#555",
    9: "#55f", a: "#5f5", b: "#5ff", c: "#f55", d: "#f5f", e: "#ff5", f: "#fff" };
  const cw = (ch, bold) => (WID[ch] || 6) + (bold ? 1 : 0);
  /** Patchouli text -> lines of spans, wrapped the way the game wraps it. */
  function layout(text, width) {
    const lines = [[]];
    let x = 0, indent = 0, st = { b: false, i: false, c: null, link: false, u: false };
    const nl = (n = 1) => { for (let k = 0; k < n; k++) lines.push([]); x = indent; };
    const put = (word) => {
      let w = 0; for (const ch of word) w += cw(ch, st.b);
      if (word !== " " && x + w > width && x > indent) nl();
      if (word === " " && x === indent) return;
      lines[lines.length - 1].push({ t: word, x, w, ...st });
      x += w;
    };
    const re = /\$\(([^)]*)\)/g;
    let pos = 0, m;
    const words = s => { for (const w of s.split(/( )/)) if (w) put(w); };
    while ((m = re.exec(text || ""))) {
      if (m.index > pos) words(text.slice(pos, m.index));
      pos = re.lastIndex;
      const c = m[1];
      if (c === "br") { indent = 0; nl(); }
      else if (c === "br2" || c === "2br" || c === "p") { indent = 0; nl(2); }
      else if (/^li\d?$/.test(c)) { const lvl = +(c[2] || 1); indent = 0; if (x || lines[lines.length - 1].length) nl(); x = 4 + (lvl - 1) * 8; put(lvl > 1 ? "◦" : "•"); x += 3; indent = x; }
      else if (c === "" || c === "reset" || c === "clear") st = { b: false, i: false, c: null, link: st.link, u: false };
      else if (c === "l" || c === "bold") st = { ...st, b: true };
      else if (c === "o" || c === "italic" || c === "italics") st = { ...st, i: true };
      else if (c === "n" || c === "underline") st = { ...st, u: true };
      else if (c === "nocolor") st = { ...st, c: null };
      else if (c[0] === "#") st = { ...st, c: c.length === 4 ? "#" + c[1] + c[1] + c[2] + c[2] + c[3] + c[3] : c };
      else if (/^[0-9a-f]$/.test(c)) st = { ...st, c: COLORS[c] };
      else if (c === "item") st = { ...st, c: "#b0b" };
      else if (c === "thing") st = { ...st, c: "#490" };
      else if (c.startsWith("l:")) st = { ...st, link: true };
      else if (c === "/l") st = { ...st, link: false };
      else if (c.startsWith("k:")) words("[" + c.slice(2).split(".").pop() + "]");
      else if (c === "playername") words("Player");
      // tooltips, commands and unknown codes draw nothing themselves
    }
    if (pos < (text || "").length) words(text.slice(pos));
    while (lines.length > 1 && !lines[lines.length - 1].length) lines.pop();
    return lines;
  }
  const lineCount = text => (text ? layout(text, 116).length : 0);
  function capOf(p) { const c = CAP[short(p.type)] || [14, 14]; return p.title || short(p.type) !== "text" ? c[1] : c[0]; }

  // ------------------------------------------------------------------ page preview
  let fontImg = null;
  loadImg("/tex/minecraft/font/ascii.png").then(i => { fontImg = i; });
  const tinted = new Map();
  function fontIn(color) {
    if (!tinted.has(color)) {
      const c = document.createElement("canvas"); c.width = fontImg.width; c.height = fontImg.height;
      const g = c.getContext("2d"); g.drawImage(fontImg, 0, 0); g.globalCompositeOperation = "source-in";
      g.fillStyle = color; g.fillRect(0, 0, c.width, c.height); tinted.set(color, c);
    }
    return tinted.get(color);
  }
  function drawText(g, lines, x0, y0, base) {
    let y = y0;
    for (const line of lines) {
      for (const sp of line) {
        const col = sp.link ? "#0000ee" : sp.c || base || "#000";
        let x = x0 + sp.x;
        if (!fontImg) {   // no font texture found: plain text squeezed into the width the game would use
          g.fillStyle = col; g.font = (sp.b ? "bold " : "") + (sp.i ? "italic " : "") + "8px Verdana, sans-serif";
          g.textBaseline = "top"; g.fillText(sp.t, x, y, sp.w);
        } else for (const ch of sp.t) {
          const code = ch.charCodeAt(0);
          if (code < 128) {
            const gs = fontImg.width / 16;
            for (let pass = 0; pass < (sp.b ? 2 : 1); pass++)
              g.drawImage(fontIn(col), (code & 15) * gs, (code >> 4) * gs, gs, gs, x + pass, y, 8, 8);
          } else {
            g.fillStyle = col; g.font = "8px Verdana, sans-serif"; g.textBaseline = "top"; g.fillText(ch, x, y, 6);
          }
          x += cw(ch, sp.b);
        }
        if (sp.u || sp.link) { g.fillStyle = col; g.fillRect(x0 + sp.x, y + 8, sp.w, 1); }
      }
      y += 9;
    }
  }
  function centered(g, text, y, color) {
    const ls = layout(text, 400)[0] || []; const w = ls.reduce((a, s) => a + s.w, 0);
    drawText(g, [ls], Math.round(58 - w / 2), y, color || "#333");
  }
  function sep(g, y) { g.fillStyle = "#00000055"; g.fillRect(8, y, 100, 1); }
  /** One book page as a 116x156 element (scaled up with CSS). */
  function pageEl(p, done) {
    const SC = 3;
    const box = h("div", { class: "bkpage" });
    const wrap = h("div", { class: "bkpw" }, box);
    const cv = h("canvas", { width: 116 * SC, height: 156 * SC });
    const g = cv.getContext("2d"); g.scale(SC, SC); g.imageSmoothingEnabled = false;
    box.append(cv);
    const t = short(p.type);
    const title = (s, dflt) => { if (s || dflt) { centered(g, String(s || dflt), 0, "#333"); sep(g, 12); } };
    const body = (y, txt) => drawText(g, layout(txt || "", 116), 0, y, "#000");
    const slotAt = (key, x, y) => { const s = h("div", { class: "bkslot", style: `left:${x}px;top:${y}px` }, key ? iconEl(key) : null); if (key) s.title = itemName(key); box.append(s); };
    if (t === "text") { title(p.title); body(p.title ? 22 : -4, p.text); }
    else if (t === "spotlight") {
      const k = firstItem(p.item);
      title(p.title, k ? itemName(k) : "");
      g.fillStyle = "#0000001a"; g.fillRect(42, 14, 32, 22);
      slotAt(k, 50, 17); body(40, p.text);
    } else if (t === "milestone") {
      const k = firstItem(p.item);
      centered(g, String(p.title || (k ? itemName(k) : "")), 0, "#333");
      g.fillStyle = "#0000001a"; g.fillRect(45, 10, 26, 26);
      slotAt(k, 50, 15); body(40, p.text); sep(g, 131);
      const ok = !!p.trigger && done(p.trigger);
      centered(g, ok ? "Complete!" : "Incomplete", 139, ok ? "#008b1a" : "#8b1a1a");
    } else if (t === "quest") {
      title(p.title, "Objective"); body(22, p.text); sep(g, 131);
      const ok = !p.trigger || done(p.trigger);
      centered(g, p.trigger ? (ok ? "Complete!" : "Incomplete") : "(Mark Complete)", 139, ok && p.trigger ? "#008b1a" : "#333");
    } else if (RECIPE_KINDS[t]) {
      let y = 4;
      for (const key of ["recipe", "recipe2"]) {
        const rid = p[key]; if (!rid) continue;
        const r = S.d.recipes.find(x => x.id === rid);
        const out = r && r.out && r.out[0] && r.out[0].i;
        centered(g, key === "recipe" && p.title ? p.title : out ? itemName(out) : rid.split(":").pop(), y, r ? "#333" : "#b00");
        if (r && t === "crafting") {
          const w = r.w || 3;
          (r.in || []).slice(0, 9).forEach((s, i) => { const k = s && s.o && s.o[0] && s.o[0].i; slotAt(k || (s && s.o && s.o[0] && s.o[0].t && (S.d.tags[s.o[0].t] || [])[0]) || null, 9 + (i % w) * 19, y + 14 + Math.floor(i / w) * 19); });
          g.fillStyle = "#555"; g.fillRect(70, y + 40, 12, 2); slotAt(out, 88, y + 33);
        } else if (r) {
          const s = (r.in || [])[0]; slotAt(s && s.o && s.o[0] && (s.o[0].i || (S.d.tags[s.o[0].t] || [])[0]) || null, 22, y + 14);
          g.fillStyle = "#555"; g.fillRect(48, y + 22, 14, 2); slotAt(out, 74, y + 14);
        } else centered(g, "(recipe not found)", y + 20, "#b00");
        y += t === "crafting" ? 78 : 40;
      }
      body(y + 4, p.text);
    } else if (t === "entity") {
      title(p.name, (p.entity || "").split(":").pop());
      g.strokeStyle = "#00000044"; g.strokeRect(13.5, 18.5, 89, 89); centered(g, "(shown in game)", 58, "#777");
      body(115, p.text);
    } else if (t === "image") {
      title(p.title);
      const src = (p.images || [])[0];
      if (src) box.append(h("div", { class: "bkimg" }, h("img", { src: "/tex/" + src.replace(":", "/").replace(/^([^/]+)\/textures\//, "$1/").replace(/\.png$/, "") + ".png" + (typeof texV === "function" ? texV() : ""), alt: "" })));
      body(120, p.text);
    } else if (t === "multiblock") {
      title(p.name); g.strokeStyle = "#00000044"; g.strokeRect(8.5, 18.5, 99, 89); body(115, p.text);
      const cv = h("canvas", { width: 200, height: 180, class: "bkbuild" }); box.append(cv);
      preparedBuild(p.multiblock).then(sc => Build3D.draw(cv, sc, 0)).catch(() => {});
    } else if (t === "relations") {
      title(p.title, "Related Chapters");
      (p.entries || []).slice(0, 12).forEach((e, i) => {
        const s = secById.get(e.split(":").pop());
        drawText(g, layout((s ? s.name : e + " (missing)"), 100), 12, 20 + i * 11, s ? "#000" : "#b00");
      });
      body(22 + Math.min(12, (p.entries || []).length) * 11, p.text);
    } else if (t === "link") { title(p.title); body(p.title ? 22 : -4, p.text); centered(g, "[" + (p.link_text || "link") + "]", 135, "#0000ee"); }
    const used = lineCount(p.text), cap = capOf(p);
    if (used > cap) wrap.append(h("div", { class: "bkover", title: "The game shrinks the text to fit" }, `${used} lines, room for ${cap}`));
    return wrap;
  }

  // ------------------------------------------------------------------ model helpers
  function allPages(sec) {
    const out = [];
    sec.intro.forEach((p, i) => out.push({ p, grp: "@intro", i }));
    for (const st of sec.steps) st.pages.forEach((p, i) => out.push({ p, grp: st.id, i }));
    sec.outro.forEach((p, i) => out.push({ p, grp: "@outro", i }));
    return out;
  }
  const groupPages = (sec, grp) => grp === "@intro" ? sec.intro : grp === "@outro" ? sec.outro : (sec.steps.find(s => s.id === grp) || {}).pages;
  function touch() { B.dirty = true; const b = $("#bksave"); if (b) b.disabled = false; const d = $("#bkdirty"); if (d) d.textContent = "Unsaved changes"; drawPreview(); }
  function slugify(s) { return (s || "").toLowerCase().replace(/[^a-z0-9_]+/g, "_").replace(/^_+|_+$/g, "") || "step"; }
  function select(sid) {
    if (B.dirty && B.sid !== sid && !confirm("Leave this section without saving your changes?")) return false;
    B.sid = sid; B.dirty = false; B.pv = 0;
    const s = sid && secById.get(sid);
    B.draft = s ? clone(s) : null;
    B.tasks = {};
    if (s) for (const st of s.steps) if (st.task && B.d.tasks[st.task]) B.tasks[st.task] = clone(B.d.tasks[st.task]);
    B.openStep = s ? (s.steps.length === 1 ? s.steps[0].id : s.steps.length ? null : "@intro") : null;
    B.pageIdx = 0;
    return true;
  }
  const readOnly = () => !!B.ver;

  // ------------------------------------------------------------------ small widgets
  function field(label, el, hint) { return h("label", { class: "bkf" }, h("span", null, label), el, hint ? h("small", null, hint) : null); }
  function input(val, on, attrs = {}) {
    const el = h("input", { class: "tsel bkin", value: val == null ? "" : val, ...attrs });
    el.addEventListener("input", () => on(el.value));
    return el;
  }
  function selectEl(val, opts, on, attrs = {}) {
    const el = h("select", { class: "tsel", ...attrs }, opts.map(([v, t]) => h("option", { value: v, selected: v === val }, t)));
    el.addEventListener("change", () => on(el.value));
    return el;
  }
  function dropTarget(el, on) {
    el.addEventListener("dragover", e => { if (e.dataTransfer.types.includes("text/x-studio")) { e.preventDefault(); e.stopPropagation(); el.classList.add("drop"); } });
    el.addEventListener("dragleave", () => el.classList.remove("drop"));
    el.addEventListener("drop", e => {
      el.classList.remove("drop");
      let d = null; try { d = JSON.parse(e.dataTransfer.getData("text/x-studio")); } catch (x) { /* not ours */ }
      if (d && (d.kind === "item" || d.kind === "tag")) { e.preventDefault(); e.stopPropagation(); on(d); }
    });
  }
  /** An item slot you can drop an item on or click to type an id. */
  function itemSlot(key, on, title) {
    const el = h("div", { class: "slot bkpick", title: (title || "Item") + ": drop an item from the left, or click to type its id" }, key && !key.endsWith(".png") && S.d.items[key] ? iconEl(key) : h("div", { class: "ic none" }, key ? key.split(":").pop().slice(0, 9) : "+"));
    dropTarget(el, d => { if (d.kind === "item" && !isFluid(d.key)) on(d.key); });
    el.addEventListener("click", () => { const v = prompt((title || "Item") + " id (for example minecraft:charcoal)", key || ""); if (v != null && v.trim()) on(v.trim()); });
    return el;
  }
  function chipsEl(ids, label, onRemove, onAdd, list, placeholder) {
    const box = h("div", { class: "chips bkchips" });
    ids.forEach((id, i) => box.append(h("span", { class: "chip", title: id }, label(id), h("span", { class: "x", onclick: () => onRemove(i) }, "✕"))));
    const inp = h("input", { class: "tsel", list, placeholder, style: "width:170px" });
    const add = () => { const v = inp.value.trim(); if (v) { onAdd(v); } };
    inp.addEventListener("change", add);
    box.append(inp);
    return box;
  }

  // ------------------------------------------------------------------ columns
  function render() {
    const page = $("#page");
    page.innerHTML = "";
    page.classList.add("bookpage");
    if (!B.d) { page.append(h("div", { class: "empty" }, "Loading the book…")); return; }
    if (!B.d.exists) { page.append(h("div", { class: "empty" }, "No Patchouli book found in the Quicreate source (assets/quicreate/patchouli_books/skyblock).")); return; }
    if (B.d.format === "lang") {
      page.append(h("div", { class: "empty" }, "The book still keeps its text in the lang file (the old layout). If quicreate-update.zip is waiting in the Quicreate folder, run update-and-build.ps1 and press Reindex. Otherwise run ", h("b", null, "py -3 book_migrate.py"), " in tools/recipe-studio once."));
      return;
    }
    if (!B.tab || !tabOf(B.tab)) B.tab = (B.d.tabs.find(t => !t.parent) || B.d.tabs[0] || {}).id;
    page.append(barEl(), B.histOpen ? historyEl() : "", h("div", { class: "bkcols" + (readOnly() ? " ro" : "") }, tabsCol(), secsCol(), detailCol(), previewCol()));
    drawPreview();
  }
  function barEl() {
    const backs = B.d.backups || [], live = !B.ver;
    const verBtn = (id, label, title) => h("button", { class: "btn sm" + (B.ver === id ? " on" : ""), title, onclick: async () => {
      if (B.dirty && !confirm("Leave this section without saving your changes?")) return;
      B.ver = id; B.dirty = false; B.d = await fetchBook(id); indexBook(); select(secById.has(B.sid) ? B.sid : null); render();
    } }, label);
    const worlds = h("select", { class: "tsel", id: "bkworld", title: "Test world that gets the tasks and locks" }, h("option", { value: "" }, "pages only"));
    fetch("/api/worlds").then(r => r.json()).then(ws => { for (const w of ws) worlds.append(h("option", { value: w }, w)); if (ws[0]) worlds.value = localStorage["studio.bookWorld"] || ws[0]; });
    const nb = (B.d.problems || []).filter(p => p.sev === "bad").length, nw = (B.d.problems || []).length - nb;
    return h("div", { class: "bkbar" },
      h("button", { class: "btn sm", title: "Show or hide the item list on the left (drag items from it onto steps, tasks and pages)", onclick: () => { document.body.classList.toggle("noitems"); } }, "Items"),
      h("b", null, "Guide book"),
      h("span", { class: "muted" }, `${B.d.tabs.length} tabs · ${B.d.sections.length} sections · ${B.d.sections.reduce((a, s) => a + s.steps.length, 0)} steps`),
      nb + nw ? h("a", { href: "#problems", class: nb ? "bad" : "muted" }, nb ? `${nb} problems` : `${nw} warnings`) : h("span", { class: "ok" }, "No problems"),
      h("span", { id: "bkmsg", class: "bkmsg" + (B.msg && B.msg.bad ? " bad" : "") }, B.msg ? B.msg.text : ""),
      h("span", { style: "flex:1" }),
      live ? h("button", { class: "btn sm", disabled: !backs.length, title: backs.length ? "Undo: " + (backs[0].note || "the last change") : "Nothing to undo", onclick: () => undoTo(0) }, "↶ Undo") : null,
      live ? h("button", { class: "btn sm", disabled: !(B.d.redo || []).length, title: (B.d.redo || []).length ? "Redo: " + (B.d.redo[0].note || "a change") : "Nothing to redo", onclick: redo }, "↷ Redo") : null,
      h("button", { class: "btn sm" + (B.histOpen ? " on" : ""), title: "Every saved change, what it did, and undo back to any of them", onclick: () => { B.histOpen = !B.histOpen; render(); } }, `History (${backs.length})`),
      !live ? h("span", { class: "muted" }, "Looking at an older version") : null,
      !live ? verBtn("", "Back to current", "The book as it is on disk") : null,
      !live ? h("button", { class: "btn sm primary", onclick: async () => { if (confirm("Put this version back? Undo can take you back to where you are now.")) { const id = B.ver; B.ver = ""; if (await op({ op: "restore", id })) { select(secById.has(B.sid) ? B.sid : null); render(); } } } }, "Restore this version") : null,
      live ? h("span", { class: "bksend" }, worlds, h("button", { class: "btn sm", title: "Copy the book into the instance so you can see it in game without building the mod", onclick: sendToGame }, "Send to game")) : null);
  }
  // ------------------------------------------------------------------ undo, redo and the change log (book.py history)
  const when = id => String(id || "").replace(/^(\d{4})(\d\d)(\d\d)-(\d\d)(\d\d)(\d\d).*/, "$1-$2-$3 $4:$5:$6");
  async function history() {
    try { return await (await fetch("/api/book/history")).json(); } catch (e) { flash("The studio's server didn't answer.", true); return null; }
  }
  const listOf = (rows, cap = 12) => rows.length ? rows.slice(0, cap).map(x => "  • " + x).join("\n") + (rows.length > cap ? `\n  • …and ${rows.length - cap} more` : "") : "  • (no file changes)";
  async function undoTo(k) {
    // undo the newest k+1 changes, after showing exactly what goes
    const hst = await history(); if (!hst) return;
    const items = hst.undo.slice(0, k + 1);
    if (!items.length) { flash("Nothing to undo.", true); return; }
    let msg = items.length === 1 ? `Undo "${items[0].note || "the last change"}"?\n\nThis will undo:\n` : `Undo the last ${items.length} changes?\n\n`;
    msg += items.map((it, i) => (items.length > 1 ? `${i + 1}. ${it.note || "a change"} (${when(it.when)})\n` : "") + listOf(it.changes)).join("\n");
    if (B.dirty) msg += "\n\nYour unsaved edits in the open section are thrown away.";
    msg += "\n\nRedo can bring it back.";
    if (!confirm(msg)) return;
    B.dirty = false;
    for (const it of items) if (!(await op({ op: "undo", id: it.id }, true))) break;
    flash(items.length === 1 ? `Undone: ${items[0].note || "the last change"}` : `Undone: the last ${items.length} changes`);
    select(secById.has(B.sid) ? B.sid : null); render();
  }
  async function redo() {
    const hst = await history(); if (!hst || !hst.redo.length) { flash("Nothing to redo.", true); return; }
    const it = hst.redo[0];
    let msg = `Redo "${it.note || "a change"}"?\n\nThis will apply again:\n` + listOf(it.changes);
    if (B.dirty) msg += "\n\nYour unsaved edits in the open section are thrown away.";
    if (!confirm(msg)) return;
    B.dirty = false;
    if (await op({ op: "redo" }, true)) { flash(`Redone: ${it.note || "a change"}`); select(secById.has(B.sid) ? B.sid : null); render(); }
  }
  function historyEl() {
    const box = h("div", { class: "bkbox", style: "margin:6px 8px;max-height:340px;overflow:auto" }, h("div", { class: "muted" }, "Loading the change log…"));
    history().then(hst => {
      box.innerHTML = "";
      if (!hst) return;
      box.append(h("div", { class: "bkrowf" }, h("b", null, "Change log"), h("span", { class: "muted" }, ` newest first · the last ${30} changes are kept`), h("span", { style: "flex:1" }),
        hst.undo.length ? h("button", { class: "btn sm", onclick: async () => { if (confirm("Forget the change log? The book itself is not touched, but Undo can't go back past this point.")) { await op({ op: "clear_backups" }, true); render(); } } }, "Clear history") : null,
        h("button", { class: "btn sm", onclick: () => { B.histOpen = false; render(); } }, "Close")));
      if (hst.redo.length) box.append(h("div", { style: "margin:6px 0;opacity:.75" }, h("b", null, `Can be redone (${hst.redo_count}): `), hst.redo[0].note || "a change",
        h("ul", { style: "margin:2px 0 0 18px" }, hst.redo[0].changes.slice(0, 20).map(x => h("li", null, x)))));
      if (!hst.undo.length) { box.append(h("div", { class: "muted" }, "No saved changes yet.")); return; }
      hst.undo.forEach((it, k) => box.append(h("div", { style: "margin:6px 0;padding-top:6px;border-top:1px solid #ffffff14" },
        h("div", { class: "bkrowf" }, h("b", null, it.note || "a change"), h("span", { class: "muted" }, " " + when(it.when)), h("span", { style: "flex:1" }),
          h("button", { class: "btn sm", title: "See the book as it was before this change", onclick: async () => { if (B.dirty && !confirm("Leave this section without saving your changes?")) return; B.ver = it.id; B.dirty = false; B.d = await fetchBook(it.id); indexBook(); select(secById.has(B.sid) ? B.sid : null); render(); } }, "Look before"),
          h("button", { class: "btn sm", title: k ? `Undo this and the ${k} newer change${k > 1 ? "s" : ""}` : "Undo this change", onclick: () => undoTo(k) }, k ? `Undo back to here (${k + 1})` : "Undo")),
        it.changes.length ? h("ul", { style: "margin:2px 0 0 18px" }, it.changes.slice(0, 20).map(x => h("li", null, x)), it.changes.length > 20 ? h("li", { class: "muted" }, `…and ${it.changes.length - 20} more`) : null)
          : h("div", { class: "muted" }, "(no file changes)"))));
    });
    return box;
  }
  async function sendToGame() {
    if (B.dirty) { flash("Save the section first.", true); return; }
    const world = $("#bkworld").value; localStorage["studio.bookWorld"] = world;
    const r = await op({ op: "send", world }, true);
    if (!r) return;
    alert("Sent to the game.\n\n" +
      "First time only:\n  1. Options → Resource Packs → move \"quicreate-studio-book\" to the right (on top).\n" +
      (world ? `  2. In the world "${world}": /datapack enable "file/quicreate-studio-book"\n\n` : "\n") +
      "After each send:\n  • pages and text: press F3+T (or shift-click the pencil on the book's first page)\n" +
      (world ? "  • tasks and locks: /reload\n" : "") +
      "\nChanges to the book's own settings (book.json) still need the mod rebuilt.");
    flash("Sent to the game.");
  }

  let dragInfo = null;   // {kind: "sec"|"tab"|"step"|"page", id, ...}
  // The book's first page (book.json): title, subtitle, landing text. Patchouli reads it only when the game starts.
  const LANDING_CAP = 14;
  function frontPreview(fr) {
    const SC = 3, cv = h("canvas", { width: 116 * SC, height: 156 * SC });
    const g = cv.getContext("2d"); g.scale(SC, SC); g.imageSmoothingEnabled = false;
    centered(g, fr.name || "", 2, "#333");
    if (fr.subtitle) centered(g, fr.subtitle, 13, "#777");
    sep(g, 22);
    drawText(g, layout(fr.landing_text || "", 116), 0, 25, "#000");
    cv.style.cssText = "width:100%;height:auto;display:block;image-rendering:pixelated";
    return h("div", { style: "background:#e8dcc0;padding:6px;border-radius:3px;max-width:240px;margin:6px 0" }, cv);
  }
  function frontBox() {
    const b0 = B.d.front || B.d.book || {};
    const fr = { name: b0.name || "", subtitle: b0.subtitle || "", landing_text: b0.landing_text || "" };
    const box = h("details", { class: "bkbox bkfront", open: B.frontOpen ? "" : null, ontoggle: e => { B.frontOpen = e.target.open; } },
      h("summary", null, h("b", null, "Front page")));
    const prev = h("div", { class: "bkfrontprev" });
    const count = h("small", null);
    const save = h("button", { class: "btn sm primary", disabled: true, onclick: async () => {
      const first = !(B.d.front && B.d.front.keyed);
      if (await op({ op: "save_front", front: fr, note: "front page" })) {
        flash(first ? "Front page saved. This first time only, rebuild the mod (update-and-build.ps1): the book now reads its front page from the lang file. After that, Send to game + F3+T shows changes."
          : "Front page saved. Send to game, then F3+T and reopen the book to see it.");
        render();
      }
    } }, "Save front page");
    const redraw = () => {
      prev.innerHTML = ""; prev.append(frontPreview(fr));
      const n = lineCount(fr.landing_text);
      count.textContent = `${n} of ${LANDING_CAP} lines`; count.className = n > LANDING_CAP ? "bad" : "muted";
    };
    const ch = () => { if (!readOnly()) save.disabled = false; redraw(); };
    const ta = h("textarea", { class: "tsel bkta", rows: 7 }, fr.landing_text);
    ta.addEventListener("input", () => { fr.landing_text = ta.value; ch(); });
    box.append(
      field("Title (also the book item's name)", input(fr.name, v => { fr.name = v; ch(); })),
      field("Subtitle (small line under the title)", input(fr.subtitle, v => { fr.subtitle = v; ch(); }, { placeholder: "none" })),
      h("label", { class: "bkf" }, h("span", null, "Text on the first page"), ta, count,
        h("small", null, "$(br) new line · $(br2) blank line · $(l)bold$() · $(o)italic$() · $(#d4a017)colour$() · $(l:sky/sifting)link$(/l)")),
      prev, h("div", { class: "bkrowf" }, save),
      B.d.front && !B.d.front.keyed ? h("small", { class: "muted" }, "Saving moves these texts into a lang file (assets/quicreate_guide/lang), so later changes show with Send to game + F3+T. The first save needs one mod rebuild.") : null);
    redraw();
    return box;
  }
  function tabsCol() {
    const col = h("div", { class: "bkcol bktabs" }, frontBox(), h("h3", null, "Tabs"));
    const tops = B.d.tabs.filter(t => !t.parent), list = h("div", { class: "bklist" });
    const row = (t, sub) => {
      const n = B.d.sections.filter(s => s.tab === t.id).length;
      const el = h("div", { class: "bkrow" + (sub ? " sub" : "") + (t.id === B.tab ? " on" : ""), draggable: readOnly() ? null : "true", onclick: () => { if (select(null) !== false) { B.tab = t.id; render(); } } },
        h("span", { class: "grip" }, "⋮⋮"), h("span", { class: "nm" }, t.name), h("span", { class: "muted" }, n),
        (probBy.get(t.id) || []).length ? h("span", { class: "dot bad", title: probBy.get(t.id).map(p => p.msg).join("\n") }) : null);
      el.addEventListener("dragstart", e => { dragInfo = { kind: "tab", id: t.id, parent: t.parent || "" }; e.dataTransfer.setData("text/x-book", t.id); e.dataTransfer.effectAllowed = "move"; });
      el.addEventListener("dragover", e => {
        if (!dragInfo) return;
        if (dragInfo.kind === "sec" || (dragInfo.kind === "tab" && dragInfo.id !== t.id && dragInfo.parent === (t.parent || ""))) { e.preventDefault(); el.classList.add(dragInfo.kind === "sec" ? "into" : "before"); }
      });
      el.addEventListener("dragleave", () => el.classList.remove("into", "before"));
      el.addEventListener("drop", async e => {
        e.preventDefault(); el.classList.remove("into", "before");
        const d = dragInfo; dragInfo = null; if (!d) return;
        if (d.kind === "sec") {
          if (secById.get(d.id).tab === t.id) return;
          if (!confirm(`Move "${secById.get(d.id).name}" to ${t.name}? Links to it are updated.`)) return;
          const r = await op({ op: "move_section", id: d.id, tab: t.id, note: "move a section" });
          if (r) { B.tab = t.id; B.dirty = false; select(r.id); render(); }
        } else if (d.kind === "tab") {
          const ids = B.d.tabs.map(x => x.id).filter(x => x !== d.id); ids.splice(ids.indexOf(t.id), 0, d.id);
          if (await op({ op: "order_tabs", ids, note: "reorder tabs" })) render();
        }
      });
      return el;
    };
    for (const t of tops) { list.append(row(t)); for (const c of B.d.tabs.filter(x => x.parent === t.id)) list.append(row(c, true)); }
    col.append(list);
    if (!readOnly()) col.append(h("button", { class: "btn sm", onclick: async () => {
      const name = prompt("Name of the new tab"); if (!name) return;
      const r = await op({ op: "new_tab", name, note: "new tab" }); if (r) { B.tab = r.tab; select(r.id); render(); }
    } }, "+ New tab"));
    const t = tabOf(B.tab);
    if (t) col.append(tabSettings(t));
    return col;
  }
  function tabSettings(t0) {
    const t = clone(t0);
    const box = h("div", { class: "bkbox" }, h("h3", null, "This tab"));
    const save = h("button", { class: "btn sm primary", disabled: true, onclick: async () => { if (await op({ op: "save_tab", tab: t, note: "tab settings" })) render(); } }, "Save tab");
    const ch = () => { save.disabled = false; };
    const icon = h("span");
    const drawIcon = () => { icon.innerHTML = ""; icon.append(itemSlot(t.icon, v => { t.icon = v; ch(); drawIcon(); }, "Tab icon")); };
    drawIcon();
    const gateIn = input(t.gate, v => { t.gate = v.trim(); ch(); }, { list: "ladvs", placeholder: "from the start", style: "width:100%" });
    box.append(h("div", { class: "bkrowf" }, icon, field("Name", input(t.name, v => { t.name = v; ch(); }))),
      field("Description", input(t.description, v => { t.description = v; ch(); })),
      field("Under", selectEl(t.parent || "", [["", "(top level)"]].concat(B.d.tabs.filter(x => !x.parent && x.id !== t.id).map(x => [x.id, x.name])), v => { t.parent = v; ch(); })),
      field("Opens after", gateIn, t.gate ? advLabel(t.gate) : "Every section without its own lock waits for this step."),
      h("div", { class: "bkrowf" }, save, h("button", { class: "btn sm", onclick: async () => { if (confirm(`Delete the tab "${t.name}"? It must be empty.`)) { if (await op({ op: "delete_tab", id: t.id, note: "delete a tab" })) { B.tab = null; select(null); render(); } } } }, "Delete tab")));
    return box;
  }

  function secsCol() {
    const t = tabOf(B.tab);
    const col = h("div", { class: "bkcol bksecs" }, h("h3", null, t ? t.name : "Sections"),
      h("div", { class: "muted bkhint" }, "In the order players see them. Drag to reorder. Drop one on another to fold it in as a step, or on a tab to move it."));
    const secs = B.d.sections.filter(s => s.tab === B.tab);
    const list = h("div", { class: "bklist" });
    for (const s of secs) {
      const probs = probBy.get(s.id) || [];
      const sub = s.steps.length > 1 ? s.steps.map(stepName).join(" · ") : s.steps.length === 1 ? "1 step" : "Reading only";
      const ic = firstItem(s.icon);
      const el = h("div", { class: "bkrow sec" + (s.id === B.sid ? " on" : ""), draggable: readOnly() ? null : "true", onclick: () => { if (select(s.id)) render(); } },
        h("span", { class: "grip" }, "⋮⋮"), h("div", { class: "slot" }, ic && S.d.items[ic] ? iconEl(ic) : h("div", { class: "ic none" }, "")),
        h("div", { class: "nm" }, h("div", null, s.name), h("div", { class: "muted sub" }, sub)),
        probs.length ? h("span", { class: "dot " + (probs.some(p => p.sev === "bad") ? "bad" : "warn"), title: probs.map(p => p.msg).join("\n") }) : null,
        h("span", { class: "chip vis " + s.vis }, s.vis === "open" ? "Open" : s.vis === "locked" ? "Locked" : "Hidden"));
      el.addEventListener("dragstart", e => { dragInfo = { kind: "sec", id: s.id }; e.dataTransfer.setData("text/x-book", s.id); e.dataTransfer.effectAllowed = "move"; });
      const zone = e => { const r = el.getBoundingClientRect(), y = (e.clientY - r.top) / r.height; return y < 0.28 ? "before" : y > 0.72 ? "after" : "into"; };
      el.addEventListener("dragover", e => { if (!dragInfo || dragInfo.kind !== "sec" || dragInfo.id === s.id) return; e.preventDefault(); el.classList.remove("before", "after", "into"); el.classList.add(zone(e)); });
      el.addEventListener("dragleave", () => el.classList.remove("before", "after", "into"));
      el.addEventListener("drop", async e => {
        e.preventDefault(); const z = zone(e); el.classList.remove("before", "after", "into");
        const d = dragInfo; dragInfo = null; if (!d || d.kind !== "sec" || d.id === s.id) return;
        if (B.dirty) { flash("Save or discard your changes first.", true); return; }
        const src = secById.get(d.id);
        if (z === "into") {
          if (!confirm(`Fold "${src.name}" into "${s.name}" as ${src.steps.length > 1 ? src.steps.length + " steps" : "a step"}? Links to it are updated.`)) return;
          const r = await op({ op: "fold", from: d.id, into: s.id, note: "fold a section in" }); if (r) { select(r.id); render(); }
        } else {
          const ids = secs.map(x => x.id).filter(x => x !== d.id); ids.splice(ids.indexOf(s.id) + (z === "after" ? 1 : 0), 0, d.id);
          if (src.tab !== B.tab) return;
          if (await op({ op: "order", tab: B.tab, ids, note: "reorder sections" }, true)) { select(B.sid); render(); }
        }
      });
      list.append(el);
    }
    col.append(list);
    if (!readOnly()) col.append(h("button", { class: "btn sm", onclick: async () => {
      const name = prompt("Name of the new section"); if (!name) return;
      if (B.dirty && !confirm("Leave the open section without saving?")) return;
      const r = await op({ op: "new_section", tab: B.tab, name, note: "new section" }); if (r) { B.dirty = false; select(r.id); render(); }
    } }, "+ New section"));
    return col;
  }

  // ------------------------------------------------------------------ section details
  function detailCol() {
    const col = h("div", { class: "bkcol bkdetail" });
    const s = B.draft;
    if (!s) { col.append(h("div", { class: "empty" }, "Pick a section, or drag sections to reorder and group them.")); return col; }
    if (s.error) { col.append(h("div", { class: "bad" }, "This section's file can't be read: " + s.error)); return col; }
    const redraw = () => { const sc = col.scrollTop; col.replaceWith(detailCol()); $(".bkdetail").scrollTop = sc; drawPreview(); };
    col.append(h("div", { class: "bkhead" }, h("h3", null, "Section: " + s.name),
      h("span", { id: "bkdirty", class: "muted" }, B.dirty ? "Unsaved changes" : ""),
      h("span", { style: "flex:1" }),
      h("button", { class: "btn sm", onclick: () => { B.dirty = false; select(B.sid); render(); } }, "Discard"),
      h("button", { class: "btn primary", id: "bksave", disabled: !B.dirty, onclick: saveSection }, "Save section")));
    const probs = probBy.get(s.id) || [];
    if (probs.length) col.append(h("div", { class: "bkprobs" }, probs.map(p => h("div", { class: p.sev === "bad" ? "bad" : "warnc" }, (p.step ? p.step + ": " : "") + p.msg))));
    const icon = h("span");
    const drawIcon = () => { icon.innerHTML = ""; icon.append(itemSlot(s.icon, v => { s.icon = v; touch(); drawIcon(); }, "Section icon")); };
    drawIcon();
    const hasTasks = s.steps.some(st => st.task);
    const tab = tabOf(s.tab) || {};
    col.append(h("div", { class: "bkrowf bkgrid" },
      h("div", { class: "bkf" }, h("span", null, "Icon"), icon),
      field("Name", input(s.name, v => { s.name = v; touch(); })),
      field("Players see it", selectEl(s.vis, [["open", tab.gate ? "Open (when the tab opens)" : "Open (always)"], ["locked", "Locked until…"], ["hidden", "Hidden until…"]], v => { s.vis = v; touch(); redraw(); })),
      hasTasks ? field("Counts as done when", selectEl(s.done === "custom" ? "custom" : s.done, [["last", "its last step is done"], ["all", "all its steps are done"], ["none", "never (no mark)"]].concat(s.done === "custom" ? [["custom", "custom: " + s.turnin]] : []), v => { s.done = v; touch(); })) : null,
      field("Name colour", h("span", { class: "bkrowf" }, h("input", { type: "color", value: "#" + (s.color || "000000").replace("#", "").padStart(6, "0").slice(-6), oninput: e => { s.color = e.target.value.slice(1); touch(); } }), h("button", { class: "btn sm", onclick: () => { s.color = ""; touch(); redraw(); } }, s.color ? "clear" : "default"))),
      h("label", { class: "bkf chk" }, h("input", { type: "checkbox", checked: s.priority, onchange: e => { s.priority = e.target.checked; touch(); } }), " Pinned to the top of the list")));
    if (s.vis !== "open") {
      const a = s.after;
      if (s.vis === "locked") col.append(h("div", { class: "muted bkhint" }, (B.d.locked || {})[s.id] ? `Greyed in the book's list as "${B.d.locked[s.id]}".` : "Greyed in the book's list. Once saved it says what it requires (the names of the steps below)."));
      col.append(h("div", { class: "bkbox" }, h("div", { class: "bkrowf" }, h("b", null, s.vis === "hidden" ? "Appears after" : "Unlocks after"),
        (a.advs || []).length > 1 ? selectEl(a.mode, [["all", "all of these"], ["any", "any one of these"]], v => { a.mode = v; touch(); }) : null),
      a.custom ? h("div", { class: "muted" }, "A custom combined lock (", a.custom, "). Remove it to use chips. ", h("button", { class: "btn sm", onclick: () => { a.custom = null; touch(); redraw(); } }, "remove"))
        : chipsEl(a.advs || [], advLabel, i => { a.advs.splice(i, 1); touch(); redraw(); }, v => { if (!(B.d.advs || {})[v]) { flash("Pick a step from the list.", true); return; } if (!a.advs.includes(v)) a.advs.push(v); touch(); redraw(); }, "ladvs", "add a step…")));
    }
    // pages before the steps
    if (s.intro.some(p => p.auto !== "overview") || !s.steps.length) col.append(groupCard(s, "@intro", s.steps.length ? "Pages before the steps" : "Pages", redraw));
    if (s.steps.length) {
      col.append(h("h3", { class: "bksub" }, `Steps (${s.steps.length})`, h("span", { class: "muted" }, s.steps.length > 1 ? " · the Milestones page lists them for the player" : "")));
      s.steps.forEach((st, i) => col.append(stepCard(s, st, i, redraw)));
    }
    const addBox = h("div", { class: "bkadd" }, h("button", { class: "btn sm", onclick: () => { const name = prompt("Name of the new step"); if (name) { addStep(s, name, null); redraw(); } } }, "+ New step"),
      h("span", { class: "muted" }, "or drop an item here to start a step for it"));
    dropTarget(addBox, d => { if (d.kind === "item" && !isFluid(d.key)) { addStep(s, itemName(d.key), d.key); redraw(); } });
    if (!readOnly()) col.append(addBox);
    if (s.steps.length) col.append(groupCard(s, "@outro", "Last page: related sections", redraw));
    if (!readOnly()) col.append(h("div", { class: "bkfoot" }, h("button", { class: "btn sm", onclick: async () => {
      if (!confirm(`Delete the section "${s.name}" and its ${s.steps.length} step(s)? Tasks nothing else uses are deleted too.`)) return;
      if (await op({ op: "delete_section", id: s.id, note: "delete a section" })) { B.dirty = false; select(null); render(); }
    } }, "Delete section"), h("span", { class: "muted mono" }, s.id)));
    return col;
  }
  function addStep(s, name, item) {
    let id = slugify(item ? item.split(":").pop() : name), n = 1;
    const base = id; while (s.steps.some(x => x.id === id)) id = base + "_" + (++n);
    const st = { id, task: item ? "new" : null, pages: [] };
    if (item) {
      const key = "new:" + id;
      st.task = key; B.tasks[key] = { adv: key, isNew: true, rows: [{ kind: "item", item, count: 1 }], mode: "all", reward: null };
      st.pages.push({ type: STEP_PAGE, title: name, item, text: "" });
    } else st.pages.push({ type: "patchouli:text", title: name, text: "" });
    if (!s.steps.length && s.done === "none" && item) s.done = "last";
    s.steps.push(st); B.openStep = id; B.pageIdx = 0; touch();
  }
  function stepCard(s, st, i, redraw) {
    const open = B.openStep === st.id;
    const t = st.task ? B.tasks[st.task] : null;
    const it = stepItem(st);
    const sum = t ? (t.rows || []).map(r => r.kind === "item" ? `${r.count} × ${itemName(r.item)}` : r.kind === "tag" ? `${r.count} × #${r.tag}` : r.kind === "kill" ? "defeat " + r.entity.split(":").pop() : r.kind === "dim" ? "travel to " + r.to.split(":").pop() : r.kind === "structure" ? "find " + r.structure.split(":").pop() : "custom").join(", ") : "reading only";
    const card = h("div", { class: "bkstep" + (open ? " open" : "") });
    const head = h("div", { class: "bkstephead", draggable: readOnly() ? null : "true" },
      h("span", { class: "grip" }, "⋮⋮"), h("div", { class: "slot" }, it && S.d.items[it] ? iconEl(it) : h("div", { class: "ic none" }, "")),
      h("b", { class: "nm" }, stepName(st)), h("span", { class: "muted" }, `${sum} · ${st.pages.length} page${st.pages.length === 1 ? "" : "s"}`),
      h("span", { style: "flex:1" }),
      s.steps.length > 1 ? roleSel(st, redraw) : null,
      s.steps.length > 1 && !readOnly() ? h("button", { class: "btn sm", title: "Make this step a section of its own", onclick: async e => {
        e.stopPropagation();
        if (B.dirty) { flash("Save the section first, then pull the step out.", true); return; }
        const r = await op({ op: "split", id: s.id, step: st.id, note: "pull a step out" }); if (r) { select(r.id); render(); }
      } }, "Pull out") : null,
      !readOnly() ? h("button", { class: "btn sm", title: "Delete this step", onclick: e => { e.stopPropagation(); if (confirm(`Delete the step "${stepName(st)}"?`)) { s.steps.splice(i, 1); if (B.openStep === st.id) B.openStep = null; touch(); redraw(); } } }, "✕") : null);
    head.addEventListener("click", () => { B.openStep = open ? null : st.id; B.pageIdx = 0; const idx = allPages(s).findIndex(x => x.grp === st.id); if (idx >= 0) B.pv = idx - (idx % 2); redraw(); });
    head.addEventListener("dragstart", e => { dragInfo = { kind: "step", id: st.id }; e.dataTransfer.setData("text/x-book", st.id); e.dataTransfer.effectAllowed = "move"; });
    head.addEventListener("dragover", e => { if (dragInfo && dragInfo.kind === "step" && dragInfo.id !== st.id) { e.preventDefault(); card.classList.add("before"); } });
    head.addEventListener("dragleave", () => card.classList.remove("before"));
    head.addEventListener("drop", e => {
      e.preventDefault(); card.classList.remove("before"); const d = dragInfo; dragInfo = null;
      if (!d || d.kind !== "step") return;
      const from = s.steps.findIndex(x => x.id === d.id); const [mv] = s.steps.splice(from, 1);
      s.steps.splice(s.steps.findIndex(x => x.id === st.id), 0, mv); touch(); redraw();
    });
    card.append(head);
    if (open) { card.append(taskEl(s, st, redraw), pagesEl(s, st.id, redraw)); }
    return card;
  }
  function roleSel(st, redraw) {
    const el = h("select", { class: "tsel bkrole" + (roleOf(st) ? " " + roleOf(st) : ""), disabled: readOnly() ? "" : null,
      title: "A sub-milestone is listed indented under the milestone above it (the resource a mesh gives, for example)" },
      [["", "Milestone"], ["sub", "Sub-milestone"]].map(([v, t]) => h("option", { value: v, selected: v === (roleOf(st) || "") }, t)));
    el.addEventListener("click", e => e.stopPropagation());
    el.addEventListener("change", () => { st.role = el.value || null; touch(); redraw(); });
    return el;
  }
  function groupCard(s, grp, label, redraw) {
    const open = B.openStep === grp, pages = groupPages(s, grp).filter(p => p.auto !== "overview");
    const card = h("div", { class: "bkstep plain" + (open ? " open" : "") });
    const head = h("div", { class: "bkstephead" }, h("b", { class: "nm" }, label), h("span", { class: "muted" }, pages.length ? `${pages.length} page${pages.length === 1 ? "" : "s"}` : "none"));
    head.addEventListener("click", () => { B.openStep = open ? null : grp; B.pageIdx = 0; redraw(); });
    card.append(head);
    if (open) card.append(pagesEl(s, grp, redraw));
    return card;
  }

  // ------------------------------------------------------------------ task editor
  function syncGoal(st, before) {
    const t = B.tasks[st.task]; if (!t) return;
    const q = st.pages.find(p => hasTick(p) && typeof p.text === "string" && before && p.text.startsWith(before)) || st.pages.find(hasTick); if (!q) return;
    const now = goalText(t.rows);
    if (before && typeof q.text === "string" && q.text.startsWith(before)) q.text = now + q.text.slice(before.length);
  }
  function taskEl(s, st, redraw) {
    const box = h("div", { class: "bkbox bktask" });
    const t = st.task ? B.tasks[st.task] : null;
    if (!t) {
      box.append(h("div", { class: "bkrowf" }, h("b", null, "Task"), h("span", { class: "muted" }, st.task ? `The advancement ${st.task} is missing.` : "Reading only: nothing to finish."),
        h("button", { class: "btn sm", onclick: () => {
          const key = "new:" + st.id; st.task = key;
          const it = stepItem(st);
          B.tasks[key] = { adv: key, isNew: true, rows: it ? [{ kind: "item", item: it, count: 1 }] : [], mode: "all", reward: null };
          if (st.pages[0] && short(st.pages[0].type) === "spotlight") { st.pages[0].type = STEP_PAGE; delete st.pages[0].link_recipe; }
          else if (!st.pages.some(hasTick)) st.pages.splice(1, 0, { type: "patchouli:quest", text: goalText(B.tasks[key].rows) });
          if (s.done === "none") s.done = "last";
          touch(); redraw();
        } }, "Give it a task")));
      return box;
    }
    const change = fn => { const before = goalText(t.rows); fn(); syncGoal(st, before); touch(); redraw(); };
    box.append(h("div", { class: "bkrowf" }, h("b", null, "Task"), (t.rows || []).length > 1 ? selectEl(t.mode === "custom" ? "all" : t.mode, [["all", "all of these"], ["any", "any one of these"]], v => { t.mode = v; touch(); }) : null,
      h("span", { style: "flex:1" }), h("span", { class: "muted mono", title: "The hidden advancement that tracks it" }, t.isNew ? "new task" : st.task.replace(NSP, "")),
      h("button", { class: "btn sm", title: "Make this step reading only", onclick: () => {
        delete B.tasks[st.task]; st.task = null;
        st.pages.forEach(p => { if (short(p.type) === "quest") { p.type = "patchouli:text"; delete p.trigger; } });
        touch(); redraw();
      } }, "No task")));
    (t.rows || []).forEach((r, i) => {
      const row = h("div", { class: "bktrow" });
      if (r.kind === "raw") row.append(h("span", { class: "muted" }, "Custom condition (" + (r.label || "advancement trigger") + "), kept as it is"));
      else {
        row.append(selectEl(r.kind, [["item", "Have item"], ["tag", "Have any of tag"], ["kill", "Defeat"], ["dim", "Travel to"], ["structure", "Find structure"]], v => change(() => {
          const n = { kind: v, key: r.key };
          if (v === "item") { n.item = stepItem(st) || "minecraft:stone"; n.count = 1; } else if (v === "tag") { n.tag = "minecraft:logs"; n.count = 1; } else if (v === "kill") n.entity = "minecraft:zombie"; else if (v === "dim") n.to = "minecraft:the_nether"; else n.structure = "minecraft:stronghold";
          t.rows[i] = n;
        })));
        if (r.kind === "item") row.append(input(r.count, v => { const before = goalText(t.rows); r.count = Math.max(1, parseInt(v) || 1); syncGoal(st, before); touch(); }, { type: "number", min: 1, class: "tsel num" }), h("span", null, "×"), itemSlot(r.item, v => change(() => { r.item = v; }), "Item"), h("span", { class: "muted" }, itemName(r.item)));
        else if (r.kind === "tag") row.append(input(r.count, v => { const before = goalText(t.rows); r.count = Math.max(1, parseInt(v) || 1); syncGoal(st, before); touch(); }, { type: "number", min: 1, class: "tsel num" }), h("span", null, "× #"), (() => { const el = input(r.tag, v => { const before = goalText(t.rows); r.tag = v.trim().replace(/^#/, ""); syncGoal(st, before); touch(); }, { style: "width:200px" }); dropTarget(el, d => { if (d.kind === "tag") change(() => { r.tag = d.tag; }); }); return el; })());
        else if (r.kind === "kill") row.append(input(r.entity, v => { const before = goalText(t.rows); r.entity = v.trim(); syncGoal(st, before); touch(); }, { list: "lents", style: "width:230px" }));
        else if (r.kind === "dim") row.append(input(r.to, v => { const before = goalText(t.rows); r.to = v.trim(); syncGoal(st, before); touch(); }, { list: "ldims", style: "width:230px" }));
        else row.append(input(r.structure, v => { const before = goalText(t.rows); r.structure = v.trim(); syncGoal(st, before); touch(); }, { style: "width:230px", placeholder: "mod:structure" }));
      }
      row.append(h("span", { style: "flex:1" }), h("button", { class: "btn sm", onclick: () => change(() => { t.rows.splice(i, 1); }) }, "✕"));
      box.append(row);
    });
    const addRow = h("div", { class: "bktrow" }, h("button", { class: "btn sm", onclick: () => change(() => { t.rows.push({ kind: "item", item: stepItem(st) || "minecraft:stone", count: 1 }); }) }, "+ Another thing to do"),
      h("span", { class: "muted" }, "or drop an item"));
    dropTarget(box, d => { if (d.kind === "item" && !isFluid(d.key)) change(() => { t.rows.push({ kind: "item", item: d.key, count: 1 }); }); else if (d.kind === "tag") change(() => { t.rows.push({ kind: "tag", tag: d.tag, count: 1 }); }); });
    box.append(addRow);
    const rew = h("textarea", { class: "tsel bkta", rows: 2, placeholder: "Commands run for the player when it's done, one per line. For example: give @s minecraft:diamond 2" }, t.reward || "");
    rew.addEventListener("input", () => { t.reward = rew.value; touch(); });
    box.append(h("details", { open: !!(t.reward && t.reward.trim()) }, h("summary", null, "Reward", t.reward && t.reward.trim() ? "" : " (none)"), rew));
    return box;
  }

  // ------------------------------------------------------------------ page editor
  function newPage(kind, st) {
    const it = st ? stepItem(st) : null;
    const p = { type: kind === "milestone" ? STEP_PAGE : "patchouli:" + kind };
    if (kind === "milestone") { p.title = it ? itemName(it) : ""; p.item = it || "minecraft:stone"; p.text = ""; }
    else if (kind === "text") { p.title = ""; p.text = ""; }
    else if (kind === "spotlight") { p.item = it || "minecraft:stone"; p.link_recipe = true; p.text = ""; }
    else if (kind === "quest") p.text = st && st.task && B.tasks[st.task] ? goalText(B.tasks[st.task].rows) : "";
    else if (RECIPE_KINDS[kind]) { const r = recipesFor(it, kind)[0]; p.recipe = r ? r.id : ""; p.text = ""; }
    else if (kind === "entity") { p.entity = "minecraft:zombie"; p.name = ""; p.text = ""; }
    else if (kind === "image") { p.images = []; p.border = true; p.text = ""; }
    else if (kind === "multiblock") { p.name = ""; p.multiblock = { pattern: [["0"]], mapping: { 0: "minecraft:stone" } }; p.text = ""; }
    else if (kind === "relations") { p.title = "Leads to"; p.entries = []; }
    else if (kind === "link") { p.url = "https://"; p.link_text = "Open"; p.text = ""; }
    return p;
  }
  const recipesFor = (item, kind) => !item ? [] : (S.byOut.get(item) || []).map(i => S.d.recipes[i]).filter(r => RECIPE_KINDS[kind].some(w => r.type.includes(w)));
  function pagesEl(s, grp, redraw) {
    const pages = groupPages(s, grp);
    const st = s.steps.find(x => x.id === grp) || null;
    const vis = pages.map((p, i) => ({ p, i })).filter(x => x.p.auto !== "overview");
    if (B.pageIdx >= pages.length) B.pageIdx = 0;
    if (pages[B.pageIdx] && pages[B.pageIdx].auto === "overview" && vis[0]) B.pageIdx = vis[0].i;
    const box = h("div", { class: "bkpages" });
    const strip = h("div", { class: "bkstrip" });
    for (const { p, i } of vis) {
      const lbl = (PAGE_TYPES.find(x => x[0] === short(p.type)) || [0, short(p.type)])[1];
      const over = lineCount(p.text) > capOf(p);
      const chip = h("span", { class: "chip pg" + (i === B.pageIdx ? " on" : "") + (over ? " over" : ""), draggable: readOnly() ? null : "true", title: over ? "More text than fits; the game shrinks it" : "" }, "⋮⋮ " + lbl + (p.title ? ": " + String(p.title).slice(0, 18) : ""));
      chip.addEventListener("click", () => { B.pageIdx = i; const gi = allPages(s).findIndex(x => x.grp === grp && x.i === i); if (gi >= 0) B.pv = gi - (gi % 2); redraw(); });
      chip.addEventListener("dragstart", e => { dragInfo = { kind: "page", grp, i }; e.dataTransfer.setData("text/x-book", "page"); e.stopPropagation(); });
      chip.addEventListener("dragover", e => { if (dragInfo && dragInfo.kind === "page" && dragInfo.grp === grp && dragInfo.i !== i) { e.preventDefault(); chip.classList.add("before"); } });
      chip.addEventListener("dragleave", () => chip.classList.remove("before"));
      chip.addEventListener("drop", e => { e.preventDefault(); const d = dragInfo; dragInfo = null; if (!d || d.kind !== "page") return; const [mv] = pages.splice(d.i, 1); pages.splice(i > d.i ? i - 1 : i, 0, mv); B.pageIdx = pages.indexOf(mv); touch(); redraw(); });
      strip.append(chip);
    }
    if (!readOnly()) {
      const types = grp === "@outro" ? PAGE_TYPES.filter(x => x[0] === "relations" || x[0] === "text") : PAGE_TYPES;
      const add = h("select", { class: "tsel" }, h("option", { value: "" }, "+ Page…"), types.map(([v, t]) => h("option", { value: v }, t)));
      add.addEventListener("change", () => { if (!add.value) return; pages.push(newPage(add.value, st)); B.pageIdx = pages.length - 1; touch(); redraw(); });
      strip.append(add);
    }
    box.append(strip);
    const p = pages[B.pageIdx];
    if (p && p.auto !== "overview") box.append(pageForm(s, st, pages, p, redraw));
    else if (!vis.length) box.append(h("div", { class: "muted" }, grp === "@outro" ? "No \"related sections\" page. Add one to point players at what comes next." : "No pages yet."));
    return box;
  }
  function textArea(p, key, st) {
    const ta = h("textarea", { class: "tsel bkta", rows: 6, spellcheck: "true" }, p[key] || "");
    const fit = h("span", { class: "bkfit" });
    const upd = () => { const n = lineCount(p[key]), c = capOf(p); fit.textContent = n ? `${n} of ${c} lines` : ""; fit.className = "bkfit " + (n > c ? "bad" : "ok"); };
    ta.addEventListener("input", () => { p[key] = ta.value; upd(); touch(); });
    const wrap = (a, b) => { const s0 = ta.selectionStart, e0 = ta.selectionEnd, v = ta.value; ta.value = v.slice(0, s0) + a + v.slice(s0, e0) + b + v.slice(e0); ta.focus(); ta.selectionStart = s0 + a.length; ta.selectionEnd = e0 + a.length; p[key] = ta.value; upd(); touch(); };
    const colour = h("input", { type: "color", value: "#1e6b2a", title: "Text colour" });
    const bar = h("div", { class: "bktools" },
      h("button", { class: "btn sm", style: "font-weight:700", title: "Bold", onclick: () => wrap("$(l)", "$()") }, "B"),
      h("button", { class: "btn sm", style: "font-style:italic", title: "Italic", onclick: () => wrap("$(o)", "$()") }, "I"),
      colour, h("button", { class: "btn sm", title: "Colour the selected text", onclick: () => wrap(`$(${colour.value})`, "$()") }, "Colour"),
      h("button", { class: "btn sm", title: "Item name style", onclick: () => wrap("$(item)", "$()") }, "Item"),
      h("button", { class: "btn sm", title: "Link the selected text to a section", onclick: () => { const v = prompt("Link to which section? (tab/section, or tab/section#step)", ""); if (v) wrap(`$(l:${v.trim()})`, "$(/l)"); } }, "Link"),
      h("button", { class: "btn sm", title: "Bullet", onclick: () => wrap("$(li)", "") }, "• List"),
      h("button", { class: "btn sm", title: "New line", onclick: () => wrap("$(br)", "") }, "↵"),
      h("button", { class: "btn sm", title: "New paragraph", onclick: () => wrap("$(br2)", "") }, "¶"),
      h("button", { class: "btn sm", title: "Words shown when the player hovers the text", onclick: () => { const v = prompt("Tooltip text"); if (v) wrap(`$(t:${v})`, "$(/t)"); } }, "Tip"),
      h("span", { style: "flex:1" }), fit);
    dropTarget(ta, d => { if (d.kind === "item") wrap("$(item)" + itemName(d.key) + "$()", ""); });
    upd();
    return h("div", null, bar, ta);
  }
  // ------------------------------------------------------------------ block states in a build preview
  // A mapping value is "ns:block" or "ns:block[prop=value,...]"; an unset property matches any value, and the preview
  // shows the block's default for it.
  const BSTATE = new Map();   // block id -> Promise<{props} | null>
  function blockStateOf(id) {
    if (!BSTATE.has(id)) BSTATE.set(id, fetch("/api/blockstate?id=" + encodeURIComponent(id)).then(r => r.ok ? r.json() : null).catch(() => null));
    return BSTATE.get(id);
  }
  function parseState(v) {
    const m = /^([^\[]+)(?:\[(.*)\])?$/.exec(String(v || "").trim());
    if (!m) return { id: String(v || ""), props: {} };
    const props = {};
    for (const part of (m[2] || "").split(",")) { const i = part.indexOf("="); if (i > 0) props[part.slice(0, i).trim()] = part.slice(i + 1).trim(); }
    return { id: m[1].trim(), props };
  }
  const stateString = (id, props) => { const ks = Object.keys(props).filter(k => props[k] !== ""); return ks.length ? `${id}[${ks.map(k => k + "=" + props[k]).join(",")}]` : id; };
  function mbStatesEl(p, changed) {
    const box = h("div");
    const map = (p.multiblock && p.multiblock.mapping) || {};
    const keys = Object.keys(map);
    if (!keys.length) { box.append(h("small", { class: "muted" }, "Map a character to a block first.")); return box; }
    box.append(h("small", { class: "muted" }, "\"any\" matches every state; the preview then shows the block's default. Pick a value to fix it, e.g. a sail's facing. Only properties that change the look are listed (not waterlogged)."));
    for (const ch of keys) {
      const st = parseState(map[ch]);
      const row = h("div", { class: "bkstate", style: "margin:4px 0;display:flex;flex-wrap:wrap;gap:4px;align-items:center" }, h("code", null, JSON.stringify(ch)), " ", h("span", { class: "mono" }, st.id), " ");
      box.append(row);
      if (st.id.startsWith("#")) { row.append(h("small", { class: "muted" }, "(a tag: no states)")); continue; }
      const slot = h("span", { class: "muted" }, "…"); row.append(slot);
      blockStateOf(st.id).then(bs => {
        slot.remove();
        // The list comes from the block's blockstate file, which only names the properties that pick a model. Real
        // properties such as waterlogged, or ones a mod handles in code, can be missing from it, so they are kept as
        // typed and only noted, never called wrong.
        if (!bs) { row.append(h("small", { class: "muted" }, "no blockstate file to list its states from: type them in the mapping if needed (the item id is checked separately)")); return; }
        const names = Object.keys(bs.props);
        const extra = Object.keys(st.props).filter(k => !names.includes(k) && k !== "waterlogged");
        if (extra.length) row.append(h("small", { class: "muted" }, ` kept as typed: ${extra.map(k => k + "=" + st.props[k]).join(", ")} (not in the blockstate file, which only lists what changes the model)`));
        if (!names.length) { row.append(h("small", { class: "muted" }, "no properties in its blockstate file")); return; }
        for (const k of names) {
          const vals = bs.props[k].slice(); if (st.props[k] && !vals.includes(st.props[k])) vals.push(st.props[k]);   // a typed value the file doesn't list stays selectable
          const sel = h("select", { class: "tsel", title: k }, h("option", { value: "" }, k + ": any"), vals.map(v => h("option", { value: v }, `${k}=${v}`)));
          sel.value = st.props[k] || "";
          sel.addEventListener("change", () => {
            const cur = parseState(p.multiblock.mapping[ch]);
            cur.props[k] = sel.value;
            p.multiblock.mapping[ch] = stateString(cur.id, cur.props);
            changed();
          });
          row.append(" ", sel);
        }
      });
    }
    return box;
  }

  // The last few builds read for drawing, so typing in another field doesn't read them again.
  const BUILDS = new Map();
  function preparedBuild(mb) {
    const k = JSON.stringify(mb || null);
    if (!BUILDS.has(k)) { if (BUILDS.size > 12) BUILDS.clear(); BUILDS.set(k, Build3D.prepare(clone(mb || {}))); }
    return BUILDS.get(k);
  }
  /** The 3D view in a build preview's form. changed() is called after the turn button rewrote p.multiblock. */
  function buildViewEl(p, changed) {
    const cv = h("canvas", { width: 340, height: 340, class: "bk3d", title: "Drag to look around" });
    const notes = h("small", { class: "bknote warn", style: "white-space:pre-line" });
    let spin = 0, sc = null, playing = false, last = 0, seq = 0;
    const paint = () => Build3D.draw(cv, sc, spin, { compass: true });
    const tick = now => {
      if (!playing || !cv.isConnected) { playing = false; play.classList.remove("on"); return; }
      spin += (now - last) / 100; last = now; paint(); requestAnimationFrame(tick);   // 10 degrees a second, like the book
    };
    const play = h("button", { class: "btn sm", type: "button", title: "Turn at the book's speed", onclick: () => {
      playing = !playing; play.classList.toggle("on", playing); if (playing) { last = performance.now(); requestAnimationFrame(tick); }
    } }, "Spin");
    cv.addEventListener("pointerdown", e => {
      e.preventDefault(); playing = false; play.classList.remove("on"); cv.setPointerCapture(e.pointerId);
      const x0 = e.clientX, s0 = spin, mv = ev => { spin = s0 - (ev.clientX - x0) * .6; paint(); };
      cv.addEventListener("pointermove", mv);
      cv.addEventListener("pointerup", () => cv.removeEventListener("pointermove", mv), { once: true });
    });
    const refresh = async () => {
      const n = ++seq, mb = clone(p.multiblock || {});
      const [a, b] = await Promise.all([preparedBuild(mb), Build3D.notes(mb)]).catch(() => [null, []]);
      if (n !== seq) return;
      sc = a; notes.textContent = b.map(x => "• " + x).join("\n"); paint();
    };
    const el = h("div", { class: "bkbuildbox" }, cv, h("div", { class: "bkbuildside" },
      h("div", null, h("button", { class: "btn sm", type: "button", onclick: () => { playing = false; play.classList.remove("on"); spin = 0; paint(); } }, "As it opens"), " ", play),
      h("button", { class: "btn sm", type: "button", title: "Turns the whole build a quarter turn clockwise (seen from above), block states included", onclick: () => {
        if (mbProblems(p.multiblock).some(x => /pattern|same length|no blocks/.test(x))) { flash("Fix the pattern first.", true); return; }
        p.multiblock = Build3D.turn(p.multiblock); changed();
      } }, "Turn build 90°"),
      h("small", { class: "muted" }, "The page opens on the east and north sides, so put the front on the east. In the pattern: layers top to bottom, each row one step east, each letter one step south."), notes));
    return { el, refresh };
  }

  // Must match book.py multiblock_problems (Patchouli 1.20.1-85 DenseMultiblock rules).
  function mbProblems(mb) {
    if (!mb || typeof mb !== "object") return ["The build preview has no blocks"];
    const pat = mb.pattern, map = mb.mapping || {};
    if (!Array.isArray(pat) || !pat.length || !pat.every(l => Array.isArray(l) && l.length)) return ["The pattern must be a list of layers, each a list of rows"];
    const out = [], rows = [...new Set(pat.map(l => l.length))], strs = pat.flat().filter(r => typeof r === "string");
    const widths = [...new Set(strs.map(r => r.length))];
    if (rows.length > 1) out.push(`Every layer needs the same number of rows (found ${rows.sort((a, b) => a - b).join(", ")})`);
    if (widths.length > 1) out.push(`Every row needs the same length (found ${widths.sort((a, b) => a - b).join(", ")})`);
    const zeros = strs.reduce((a, r) => a + r.split("0").length - 1, 0);
    if (!zeros) out.push('No centre: put exactly one "0" where the structure is anchored');
    else if (zeros > 1) out.push(`"0" is the centre mark and may appear only once (found ${zeros}). Use another letter for the other blocks of that kind, e.g. "C", and map it too`);
    const un = [...new Set(strs.join(""))].filter(c => !(c in map) && !"_ 0".includes(c)).sort();
    if (un.length) out.push("Not mapped to a block: " + un.map(c => `"${c}"`).join(" "));
    const badK = Object.keys(map).filter(k => k.length !== 1);
    if (badK.length) out.push("Mapping keys must be one character: " + badK.join(", "));
    return out;
  }
  function pageForm(s, st, pages, p, redraw) {
    const t = short(p.type), f = h("div", { class: "bkform" });
    const set = (k, v) => { if (v === "" || v == null) delete p[k]; else p[k] = v; touch(); };
    const row = h("div", { class: "bkrowf" });
    row.append(field("Page type", selectEl(t, PAGE_TYPES.some(x => x[0] === t) ? PAGE_TYPES : PAGE_TYPES.concat([[t, t]]), v => {
      const keep = { text: p.text, title: p.title }; const n = newPage(v, st);
      for (const k of Object.keys(p)) delete p[k]; Object.assign(p, n); if (keep.text && "text" in n && !n.text) p.text = keep.text; if (keep.title && v !== "spotlight") p.title = keep.title;
      touch(); redraw();
    })));
    if (t !== "empty" && t !== "relations" && t !== "entity" && t !== "multiblock") row.append(field(t === "quest" ? "Heading (blank = \"Objective\")" : "Heading", input(p.title, v => { set("title", v); })));
    if (t === "entity" || t === "multiblock") row.append(field("Heading", input(p.name, v => { set("name", v); })));
    row.append(h("span", { style: "flex:1" }), !readOnly() ? h("button", { class: "btn sm", style: "align-self:flex-end", onclick: () => { if (st && pages.length === 1) { flash("A step needs at least one page. Delete the step instead.", true); return; } pages.splice(pages.indexOf(p), 1); B.pageIdx = 0; touch(); redraw(); } }, "Delete page") : null);
    f.append(row);
    if (t === "milestone" && !(st && st.task)) f.append(h("div", { class: "bknote warn" }, "This step has no task, so there is nothing to tick: it is saved as a plain item page. Give the step a task to get the done mark."));
    if (t === "spotlight" || t === "milestone") {
      const sl = h("span"); const draw = () => { sl.innerHTML = ""; sl.append(itemSlot(firstItem(p.item), v => { p.item = v; touch(); draw(); redraw(); }, "Item shown")); }; draw();
      f.append(h("div", { class: "bkrowf" }, h("div", { class: "bkf" }, h("span", null, "Item shown"), sl), field("Item id", input(p.item, v => { p.item = v.trim(); touch(); }, { list: "litems", style: "width:240px" }), S.d.items[firstItem(p.item)] ? "" : "Not an item in the pack: the whole book goes blank in game."),
        t === "spotlight" ? h("label", { class: "bkf chk" }, h("input", { type: "checkbox", checked: p.link_recipe !== false, onchange: e => { p.link_recipe = e.target.checked; touch(); } }), " Other pages' recipes link here") : null));
    }
    if ((t === "quest" || t === "milestone") && st && st.task && B.tasks[st.task]) {
      const gen = goalText(B.tasks[st.task].rows), auto = gen && (p.text || "").startsWith(gen);
      f.append(h("div", { class: "bkrowf" }, h("label", { class: "chk" }, h("input", { type: "checkbox", checked: !!auto, onchange: e => {
        if (e.target.checked) { const old = (p.text || "").replace(/^\$\(l\)Goal:\$\(\)[\s\S]*?(\$\(br2\)|$)/, ""); p.text = gen + (old ? "$(br2)" + old : ""); }
        touch(); redraw();
      } }), " Write the goal line from the task"), auto ? h("span", { class: "muted" }, "It starts the text below and follows the task when you change it.") : h("span", { class: "muted" }, "The text below is all yours.")));
    }
    if (RECIPE_KINDS[t]) {
      const it = st ? stepItem(st) : null;
      const opts = recipesFor(it, t);
      for (const k of ["recipe", "recipe2"]) {
        const r = p[k] && S.d.recipes.find(x => x.id === p[k]);
        const okType = r && RECIPE_KINDS[t].some(w => r.type.includes(w));
        f.append(field(k === "recipe" ? "Recipe" : "Second recipe (optional)", input(p[k], v => { set(k, v.trim()); }, { style: "width:100%", placeholder: "mod:recipe/id" }),
          !p[k] ? "" : !r ? "This recipe doesn't exist (removed or renamed)." : !okType ? `This is a ${r.type} recipe; the page can't draw it.` : ""));
      }
      if (opts.length) f.append(h("div", { class: "chips" }, h("span", { class: "muted" }, "Recipes for " + itemName(it) + ":"), opts.slice(0, 8).map(r => h("span", { class: "chip", onclick: () => { if (!p.recipe || p.recipe === r.id) p.recipe = r.id; else p.recipe2 = r.id; touch(); redraw(); } }, r.id))));
      else if (it) f.append(h("div", { class: "muted" }, `No ${t} recipe makes ${itemName(it)}. Create's machine recipes can't be drawn in the book; use an item page and JEI.`));
    }
    if (t === "entity") f.append(h("div", { class: "bkrowf" }, field("Creature id", input(p.entity, v => { set("entity", v.trim()); }, { list: "lents", style: "width:240px" })), field("Size", input(p.scale, v => { set("scale", parseFloat(v) || null); }, { type: "number", step: "0.1", class: "tsel num" }))));
    if (t === "image") f.append(field("Pictures (texture ids, comma separated)", input((p.images || []).join(", "), v => { p.images = v.split(",").map(x => x.trim()).filter(Boolean); touch(); }, { style: "width:100%", placeholder: "quicreate:textures/gui/book/planet/moon.png" })),
      h("label", { class: "bkf chk" }, h("input", { type: "checkbox", checked: !!p.border, onchange: e => { p.border = e.target.checked; touch(); } }), " Frame around it"));
    if (t === "multiblock") {
      const ta = h("textarea", { class: "tsel bkta mono", rows: 6 }, JSON.stringify(p.multiblock || {}, null, 1));
      const err = h("small", { class: "bad", style: "white-space:pre-line" });
      const view = buildViewEl(p, () => { ta.value = JSON.stringify(p.multiblock || {}, null, 1); showMb(); touch(); drawStates(); });
      const showMb = () => { const m = mbProblems(p.multiblock); err.textContent = m.length ? m.map(x => "• " + x).join("\n") : ""; view.refresh(); };
      ta.addEventListener("input", () => { try { p.multiblock = JSON.parse(ta.value); showMb(); touch(); } catch (e) { err.textContent = "Not valid JSON yet"; } });
      showMb();
      const states = h("div", { class: "bkstates" });
      const drawStates = () => { states.innerHTML = ""; states.append(mbStatesEl(p, () => { ta.value = JSON.stringify(p.multiblock || {}, null, 1); showMb(); touch(); })); };
      ta.addEventListener("change", drawStates);
      drawStates();
      f.append(view.el, field("Blocks (Patchouli multiblock: pattern + mapping)", ta), err,
        h("details", { open: B.statesOpen ? "" : null, ontoggle: e => { B.statesOpen = e.target.open; } }, h("summary", null, "Block states (facing, lit, half…)"), states),
        h("label", { class: "bkf chk" }, h("input", { type: "checkbox", checked: p.enable_visualize !== false, onchange: e => { p.enable_visualize = e.target.checked; touch(); } }), " Show the Visualize button"));
    }
    if (t === "relations") {
      f.append(field("Heading", input(p.title, v => { set("title", v); })), h("div", { class: "bkf" }, h("span", null, "Sections listed"),
        chipsEl(p.entries || [], e => { const x = secById.get(e.split(":").pop()); return x ? x.name : e + " (missing)"; }, i => { p.entries.splice(i, 1); touch(); redraw(); },
          v => { v = v.replace(NSP, ""); if (!secById.has(v)) { flash("Pick a section from the list.", true); return; } p.entries = p.entries || []; if (!p.entries.includes(NSP + v)) p.entries.push(NSP + v); touch(); redraw(); }, "lsecs", "add a section…")));
    }
    if (t === "link") f.append(h("div", { class: "bkrowf" }, field("Web address", input(p.url, v => { set("url", v.trim()); }, { style: "width:260px" })), field("Button text", input(p.link_text, v => { set("link_text", v); }))));
    if (t !== "empty" && t !== "relations") f.append(h("div", { class: "bkf" }, h("span", null, t === "text" || t === "quest" ? "Text" : "Text under it"), textArea(p, "text", st)));
    f.append(h("details", null, h("summary", null, "Only show this page after…", p.advancement ? " " + advLabel(p.advancement) : ""),
      input(p.advancement, v => { set("advancement", v.trim()); }, { list: "ladvs", placeholder: "always shown", style: "width:100%" })));
    return f;
  }

  // ------------------------------------------------------------------ preview column
  function previewCol() {
    return h("div", { class: "bkcol bkprev" }, h("div", { class: "bkhead" }, h("h3", null, "In the book"), h("span", { style: "flex:1" }),
      h("span", { class: "muted" }, "View as"),
      h("button", { class: "btn sm" + (B.view === "new" ? " on" : ""), onclick: () => { B.view = "new"; render(); } }, "New player"),
      h("button", { class: "btn sm" + (B.view === "done" ? " on" : ""), onclick: () => { B.view = "done"; render(); } }, "All done")),
    h("div", { id: "bkspread" }), h("div", { id: "bklistprev" }));
  }
  // Must match book.py (overview_blurb, overview_lists): the list page of a section with 2+ steps.
  const roleOf = st => st.role === "sub" ? "sub" : null;
  function overviewBlurb(text) {
    const cuts = ["$(li", "$(l)Steps$()"].map(m => text.indexOf(m)).filter(i => i >= 0);
    return text.slice(0, cuts.length ? Math.min(...cuts) : text.length).replace(/(\$\(br2?\))+$/, "");
  }
  const overviewLists = s => s.steps.map(st => `$(${roleOf(st) ? "li2" : "li"})$(l:${s.id}#${st.id})${stepName(st)}$(/l)`).join("");
  function previewSection() {
    // what the server will write: the overview page first when there are 2+ steps
    const s = clone(B.draft);
    s.intro = s.intro.filter(p => p.auto !== "overview");
    if (s.steps.length >= 2) {
      const old = B.draft.intro.find(p => p.auto === "overview");
      const blurb = old && typeof old.text === "string" ? overviewBlurb(old.text) : "";
      // context on the left page, the list on the right
      s.intro.splice(s.intro.length ? 1 : 0, 0, { type: "patchouli:text", title: s.intro.length ? "Milestones" : s.name, auto: "overview", text: (blurb ? blurb + "$(br2)" : "") + overviewLists(s) });
    }
    return s;
  }
  function drawPreview() {
    const box = $("#bkspread"); if (!box) return;
    box.innerHTML = "";
    const lp = $("#bklistprev"); lp.innerHTML = "";
    const done = a => B.view === "done";
    if (B.draft && !B.draft.error) {
      const s = previewSection();
      const pages = allPages(s).filter(x => !x.p.advancement || done(x.p.advancement));
      if (B.pv >= pages.length) B.pv = Math.max(0, pages.length - 2 + (pages.length % 2));
      B.pv -= B.pv % 2;
      const spread = h("div", { class: "bkspread" });
      for (const k of [0, 1]) { const x = pages[B.pv + k]; spread.append(x ? pageEl(x.p, done) : h("div", { class: "bkpw" }, h("div", { class: "bkpage blank" }))); }
      box.append(h("div", { class: "bkbook" }, h("div", { class: "bkbooktitle" }, s.name), spread),
        h("div", { class: "bknav" }, h("button", { class: "btn sm", disabled: B.pv <= 0, onclick: () => { B.pv -= 2; drawPreview(); } }, "‹"),
          h("span", { class: "muted" }, pages.length ? `Pages ${B.pv + 1}–${Math.min(pages.length, B.pv + 2)} of ${pages.length}` : "No pages"),
          h("button", { class: "btn sm", disabled: B.pv + 2 >= pages.length, onclick: () => { B.pv += 2; drawPreview(); } }, "›")));
    }
    // the tab's list as the player sees it
    const t = tabOf(B.tab); if (!t) return;
    const secs = B.d.sections.filter(s => s.tab === B.tab).map(s => (B.draft && s.id === B.draft.id ? B.draft : s));
    const state = s => {
      const locked = B.view === "new" && (s.vis !== "open" || t.gate);
      if (locked) return s.vis === "hidden" ? null : { o: 9, mark: "", name: (B.d.locked || {})[s.id] || "(Locked)", cls: "lk" };
      const hasDone = s.done !== "none" && s.steps.some(st => st.task);
      if (!hasDone) return { o: 2, mark: "", name: s.name };
      return B.view === "done" ? { o: 3, mark: "✔ ", name: s.name, cls: "dn" } : { o: 1, mark: "? ", name: s.name, cls: "pd" };
    };
    // Quicreate keeps its chapters in this order in game (GuideEntryOrderMixin): pinned first, then the order here.
    const rows = secs.map((s, i) => ({ s, i, st: state(s) })).filter(x => x.st).sort((a, b) => (b.s.priority ? 1 : 0) - (a.s.priority ? 1 : 0) || a.i - b.i);
    lp.append(h("h3", null, "The tab's list in game"), h("div", { class: "muted bkhint" }, "Chapters stay in this order in game; locked ones say what they need."),
      h("div", { class: "bklistbox" }, rows.slice(0, 40).map(x => h("div", { class: x.st.cls || "" }, x.st.mark + x.st.name))));
  }

  // ------------------------------------------------------------------ save
  async function saveSection() {
    const s = B.draft; if (!s || !B.dirty) return;
    const tasks = {}; const sec = clone(s);
    for (const st of sec.steps) {
      if (st.task && String(st.task).startsWith("new:")) { st.newTask = clone(B.tasks[st.task]); st.newTask.isNew = undefined; st.task = "new"; }
      else if (st.task && B.tasks[st.task]) tasks[st.task] = B.tasks[st.task];
    }
    const r = await op({ op: "save_section", section: sec, tasks, mtime: s.mtime, note: "edit " + s.name });
    if (!r) return;
    B.dirty = false; const keep = { step: B.openStep, pg: B.pageIdx, pv: B.pv };
    select(r.id); if (B.draft && (keep.step === "@intro" || keep.step === "@outro" || B.draft.steps.some(x => x.id === keep.step))) { B.openStep = keep.step; B.pageIdx = keep.pg; } B.pv = keep.pv;
    render();
  }
  window.addEventListener("beforeunload", e => { if (B.dirty) { e.preventDefault(); e.returnValue = ""; } });
  document.addEventListener("keydown", e => { if ((e.ctrlKey || e.metaKey) && e.key === "s" && document.body.classList.contains("bookmode")) { e.preventDefault(); saveSection(); } });
  document.addEventListener("dragend", () => { dragInfo = null; });

  // ------------------------------------------------------------------ studio hooks
  function refreshBadge() {
    const el = $("#probCount"); if (!el || !S.d) return;
    el.textContent = ((S.baseProb || 0) + badCount()) || "";
  }
  async function onData() {
    try { B.d = await fetchBook(""); indexBook(); if (B.sid && !B.dirty) select(secById.has(B.sid) ? B.sid : null); } catch (e) { B.d = null; }
  }
  async function page(val) {
    if (!B.d || B.ver) { B.ver = ""; B.d = await fetchBook(""); indexBook(); }
    if (val) {
      const [tab, sec] = val.split("/");
      if (tabOf(tab)) B.tab = tab;
      if (sec && secById.has(val) && B.sid !== val) select(val);
    }
    render();
  }
  /** Problems page section. */
  function problemsEl() {
    const w = h("div");
    const ps = (B.d && B.d.problems) || [];
    w.append(h("h2", null, `Guide book (${ps.length})`));
    if (!ps.length) { w.append(h("div", { class: "ok" }, "None.")); return w; }
    w.append(h("table", { class: "t" }, ps.map(p => h("tr", null, h("td", { class: p.sev === "bad" ? "bad" : "muted" }, p.sev === "bad" ? "problem" : "warning"),
      h("td", null, h("a", { href: "#book=" + p.sec }, (secById.get(p.sec) || {}).name || p.sec), p.step ? " › " + p.step : ""), h("td", { class: "wrap" }, p.msg)))));
    return w;
  }
  /** Item page line: where the book mentions this item. */
  function itemRefs(k) {
    if (!B.d || !B.d.sections) return null;
    const hits = [];
    for (const s of B.d.sections) {
      let hit = firstItem(s.icon) === k;
      for (const st of s.steps) {
        const t = st.task && B.d.tasks[st.task];
        if (t && (t.rows || []).some(r => r.item === k)) hit = true;
      }
      for (const x of allPages(s)) if (hasItem(x.p) && String(x.p.item || "").split(",").some(i => i.trim().split(/[{#]/)[0] === k)) hit = true;
      if (hit) hits.push(s);
    }
    if (!hits.length) return null;
    return h("div", { class: "chips" }, h("span", { class: "muted" }, "In the book:"), hits.slice(0, 12).map(s => h("a", { class: "chip", href: "#book=" + s.id }, ((tabOf(s.tab) || {}).name || s.tab) + " › " + s.name)));
  }
  const badCount = () => ((B.d && B.d.problems) || []).filter(p => p.sev === "bad").length;

  return { page, onData, problemsEl, itemRefs, badCount, _test: { B, layout, lineCount, goalText, select, saveSection, op, render } };
})();
window.Book = Book;
