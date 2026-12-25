/* Recipe Studio worksheet: a pan/zoom page for piecing tech trees together.
   Drop items, recipes and tags from anywhere in the studio; draw with the pen; erase whole strokes;
   add text. Nodes that feed each other are linked automatically. Saved to tools/recipe-studio/worksheets/. */
"use strict";

const Sheet = (() => {
  const W = {
    name: null, sheets: [],
    view: { x: 40, y: 40, z: 1 },
    nodes: [], strokes: [],
    tool: "select", color: "#d8a94a", width: 3, links: true,
    sel: new Set(),
    undo: [], redo: [],
    dirty: false, saveTimer: null, loaded: false,
  };
  let seq = 1;
  const nid = () => "n" + Date.now().toString(36) + (seq++).toString(36);
  let vp, world, linkSvg, inkSvg, nodeLayer, toolbar, sheetSel, savedLbl;
  const els = new Map(); // node id -> element

  // ---------------------------------------------------------------- persistence
  function snapshot() {
    return JSON.stringify({ v: 1, view: W.view, nodes: W.nodes, strokes: W.strokes, links: W.links });
  }
  function commit() {           // call after every finished change
    W.undo.push(W.lastSnap);
    if (W.undo.length > 80) W.undo.shift();
    W.redo = [];
    W.lastSnap = snapshot();
    scheduleSave();
  }
  function restore(snap) {
    const d = JSON.parse(snap);
    W.view = d.view || W.view; W.nodes = d.nodes || []; W.strokes = d.strokes || [];
    if (d.links != null) W.links = d.links;
    W.sel.clear();
    renderAll();
  }
  function undo() { if (!W.undo.length) return; W.redo.push(W.lastSnap); W.lastSnap = W.undo.pop(); restore(W.lastSnap); scheduleSave(); }
  function redo() { if (!W.redo.length) return; W.undo.push(W.lastSnap); W.lastSnap = W.redo.pop(); restore(W.lastSnap); scheduleSave(); }
  function scheduleSave(viewOnly) {
    W.dirty = true; savedLbl.textContent = "…";
    clearTimeout(W.saveTimer);
    W.saveTimer = setTimeout(save, viewOnly ? 1500 : 600);
  }
  async function save() {
    if (!W.name) return;
    const res = await fetch("/api/sheet?name=" + encodeURIComponent(W.name), { method: "POST", body: snapshot() })
      .then(r => r.json()).catch(e => ({ error: String(e) }));
    if (res.error) { savedLbl.textContent = "save failed"; savedLbl.title = res.error; return; }
    W.dirty = false; savedLbl.textContent = "saved"; savedLbl.title = "";
  }
  async function listSheets() {
    W.sheets = await fetch("/api/sheets").then(r => r.json()).catch(() => []);
    sheetSel.innerHTML = "";
    for (const s of W.sheets) sheetSel.append(h("option", { value: s.name }, s.name));
    if (W.name) sheetSel.value = W.name;
  }
  async function open(name) {
    if (W.dirty) await save();
    W.name = name;
    try { localStorage.setItem("studio.sheet", name); } catch (e) { /* ignore */ }
    const res = await fetch("/api/sheet?name=" + encodeURIComponent(name));
    if (res.ok) restore(await res.text());
    else { W.nodes = []; W.strokes = []; W.sel.clear(); W.view = { x: 40, y: 40, z: 1 }; renderAll(); }
    W.undo = []; W.redo = []; W.lastSnap = snapshot();
    sheetSel.value = name;
    savedLbl.textContent = "saved";
  }
  async function newSheet() {
    const name = prompt("New worksheet name:", "tree " + (W.sheets.length + 1));
    if (!name) return;
    if (W.dirty) await save();
    W.name = name; W.nodes = []; W.strokes = []; W.sel.clear(); W.view = { x: 40, y: 40, z: 1 };
    renderAll(); W.undo = []; W.redo = []; W.lastSnap = snapshot();
    await save(); await listSheets();
  }
  async function renameSheet() {
    const to = prompt("Rename worksheet to:", W.name);
    if (!to || to === W.name) return;
    if (W.dirty) await save();
    const r = await fetch(`/api/sheet/rename?name=${encodeURIComponent(W.name)}&to=${encodeURIComponent(to)}`, { method: "POST" }).then(x => x.json());
    if (r.error) { alert(r.error); return; }
    W.name = to; await listSheets();
    try { localStorage.setItem("studio.sheet", to); } catch (e) { /* ignore */ }
  }
  async function deleteSheet() {
    if (!confirm(`Delete worksheet "${W.name}"? This can't be undone.`)) return;
    await fetch("/api/sheet/delete?name=" + encodeURIComponent(W.name), { method: "POST" });
    W.dirty = false;
    await listSheets();
    await open(W.sheets.length ? W.sheets[0].name : "main");
    if (!W.sheets.length) { await save(); await listSheets(); }
  }

  // ---------------------------------------------------------------- geometry
  const toWorld = (cx, cy) => {
    const r = vp.getBoundingClientRect();
    return [(cx - r.left - W.view.x) / W.view.z, (cy - r.top - W.view.y) / W.view.z];
  };
  function applyView() {
    world.style.transform = `translate(${W.view.x}px,${W.view.y}px) scale(${W.view.z})`;
    vp.style.backgroundSize = `${24 * W.view.z}px ${24 * W.view.z}px`;
    vp.style.backgroundPosition = `${W.view.x}px ${W.view.y}px`;
    zoomLbl.textContent = Math.round(W.view.z * 100) + "%";
  }
  let zoomLbl;
  function zoomAt(cx, cy, factor) {
    const r = vp.getBoundingClientRect();
    const px = cx - r.left, py = cy - r.top;
    const z = Math.min(4, Math.max(0.12, W.view.z * factor));
    const k = z / W.view.z;
    W.view.x = px - (px - W.view.x) * k;
    W.view.y = py - (py - W.view.y) * k;
    W.view.z = z;
    applyView();
    scheduleSave(true);
  }
  function fit() {
    const boxes = [];
    for (const n of W.nodes) { const el = els.get(n.id); boxes.push([n.x, n.y, n.x + (el ? el.offsetWidth : 60), n.y + (el ? el.offsetHeight : 40)]); }
    for (const s of W.strokes) for (const [x, y] of s.pts) boxes.push([x, y, x, y]);
    if (!boxes.length) { W.view = { x: 40, y: 40, z: 1 }; applyView(); return; }
    const x0 = Math.min(...boxes.map(b => b[0])), y0 = Math.min(...boxes.map(b => b[1]));
    const x1 = Math.max(...boxes.map(b => b[2])), y1 = Math.max(...boxes.map(b => b[3]));
    const r = vp.getBoundingClientRect();
    const z = Math.min(2, Math.max(0.12, Math.min((r.width - 60) / Math.max(1, x1 - x0), (r.height - 60) / Math.max(1, y1 - y0))));
    W.view = { z, x: (r.width - (x1 - x0) * z) / 2 - x0 * z, y: (r.height - (y1 - y0) * z) / 2 - y0 * z };
    applyView(); scheduleSave(true);
  }

  // ---------------------------------------------------------------- nodes
  function recipeOf(n) { return (S.rById && S.rById.get(n.rid)) || n.r || null; }
  function condensed(r) {
    // inputs merged by identical ingredient; sequenced extras multiplied by loops
    const ins = new Map();
    const loops = r.lay === "seq" ? (r.meta && r.meta.loops) || 1 : 1;
    r.in.forEach((s, i) => {
      if (!s) return;
      const k = JSON.stringify(s.o);
      const mult = r.lay === "seq" && i > 0 ? loops : 1;
      const prev = ins.get(k);
      const n = (s.n || 1) * mult, a = (s.a || 0) * mult;
      if (prev) { prev.n += n; prev.a += a; } else ins.set(k, { o: s.o, n, a, t: s.o.some(o => o.t || o.ft) });
    });
    return { ins: [...ins.values()], outs: r.out };
  }
  function miniIcon(key, badge, opts = {}) {
    const box = h("div", { class: "wmini" + (opts.tag ? " tag" : ""), "data-k": key || "" }, key ? iconEl(key) : h("div", { class: "ic none" }, "?"));
    if (badge) box.append(h("span", { class: opts.fluid ? "wamt" : opts.pct ? "wpct" : "wcnt" }, badge));
    if (opts.tag) box.append(h("span", { class: "wtag" }, "#"));
    if (key) {
      box.addEventListener("mouseover", e => showTip(e, key, opts.tagLabel || null));
      box.addEventListener("mousemove", moveTip);
      box.addEventListener("mouseleave", hideTip);
    }
    return box;
  }
  function buildNode(n) {
    let el;
    if (n.kind === "item") {
      el = h("div", { class: "wn witem" }, miniIcon(n.key), h("div", { class: "wname" }, nameOf(n.key)));
    } else if (n.kind === "tag") {
      const list = S.d.tags[n.tag] || [];
      el = h("div", { class: "wn wtagnode" }, miniIcon(list[0], null, { tag: true, tagLabel: "#" + n.tag }),
        h("div", { class: "wname" }, "#" + n.tag, h("span", { class: "wsub" }, ` ${list.length} items`)));
    } else if (n.kind === "recipe") {
      const r = recipeOf(n);
      if (!r) {
        el = h("div", { class: "wn wrecipe missing" }, h("div", { class: "whead" }, "missing recipe"), h("div", { class: "wsub" }, n.rid));
      } else {
        const c = condensed(r);
        const m = typeMachine(r.type);
        const live = S.rById && S.rById.get(n.rid);
        el = h("div", { class: "wn wrecipe" + (live ? "" : " gone") },
          h("div", { class: "whead" }, m ? h("span", { class: "wmach" }, iconEl(m)) : null, typeLabel(r.type),
            live ? null : h("span", { class: "wsub" }, " (removed)")),
          h("div", { class: "wrow" },
            h("div", { class: "wins" }, c.ins.map(s => {
              const keys = slotKeys(s);
              const fluid = s.o.some(o => o.f || o.ft);
              const label = s.o.filter(o => o.t || o.ft).map(o => "#" + (o.t || o.ft)).join(" | ");
              return miniIcon(keys[0], fluid ? (s.a ? s.a + "mb" : null) : (s.n > 1 ? s.n : null), { tag: s.t, fluid, tagLabel: label || null });
            })),
            h("div", { class: "warr" }, "➜"),
            h("div", { class: "wouts" }, c.outs.map(o => {
              const key = o.i || "fluid:" + o.f;
              const badge = o.f ? (o.a ? o.a + "mb" : null) : o.p != null && o.p < 1 ? Math.round(o.p * 100) + "%" : (o.n > 1 ? o.n : null);
              return miniIcon(key, badge, { fluid: !!o.f, pct: o.p != null && o.p < 1 });
            }))));
      }
    } else if (n.kind === "text") {
      el = h("div", { class: "wn wtext", style: `color:${n.color || "#ece4d6"}` });
      el.textContent = n.text || "";
    }
    el.dataset.id = n.id;
    el.style.left = n.x + "px"; el.style.top = n.y + "px";
    if (W.sel.has(n.id)) el.classList.add("sel");
    el.append(h("button", { class: "wdel", title: "Remove (Del)", onpointerdown: e => { e.stopPropagation(); }, onclick: e => { e.stopPropagation(); removeNodes([n.id]); } }, "×"));
    el.addEventListener("dblclick", e => {
      e.stopPropagation();
      if (n.kind === "text") { editText(n, el); return; }
      const mini = e.target.closest(".wmini");
      if (mini && mini.dataset.k) { openKey(mini.dataset.k); return; }
      if (n.kind === "item") openKey(n.key);
      else if (n.kind === "tag") go("tag", n.tag);
      else if (n.kind === "recipe") { const r = recipeOf(n); if (r && r.out[0]) openKey(r.out[0].i || "fluid:" + r.out[0].f); }
    });
    return el;
  }
  function openKey(k) { hideTip(); go("item", k); }
  function renderNodes() {
    nodeLayer.innerHTML = ""; els.clear();
    for (const n of W.nodes) { const el = buildNode(n); els.set(n.id, el); nodeLayer.append(el); }
  }
  function addNode(n) {
    n.id = nid(); W.nodes.push(n);
    const el = buildNode(n); els.set(n.id, el); nodeLayer.append(el);
    requestAnimationFrame(drawLinks);
    commit();
    return n;
  }
  function removeNodes(ids) {
    const set = new Set(ids);
    W.nodes = W.nodes.filter(n => !set.has(n.id));
    for (const id of ids) { const el = els.get(id); if (el) el.remove(); els.delete(id); W.sel.delete(id); }
    drawLinks(); commit();
  }
  function editText(n, el) {
    el.querySelector(".wdel") && el.querySelector(".wdel").remove();
    el.contentEditable = "true"; el.classList.add("editing"); el.focus();
    const range = document.createRange(); range.selectNodeContents(el);
    const s = getSelection(); s.removeAllRanges(); s.addRange(range);
    const done = () => {
      el.contentEditable = "false"; el.classList.remove("editing");
      const t = el.innerText.trim();
      el.removeEventListener("blur", done);
      if (!t) { removeNodes([n.id]); return; }
      if (t !== n.text) { n.text = t; commit(); }
      const fresh = buildNode(n); el.replaceWith(fresh); els.set(n.id, fresh);
      drawLinks();
    };
    el.addEventListener("blur", done);
    el.addEventListener("keydown", e => { if (e.key === "Escape" || (e.key === "Enter" && !e.shiftKey)) { e.preventDefault(); el.blur(); } e.stopPropagation(); });
  }
  function setSel(ids) {
    W.sel = new Set(ids);
    for (const [id, el] of els) el.classList.toggle("sel", W.sel.has(id));
  }

  // ---------------------------------------------------------------- links
  function ioOf(n) {
    if (n.kind === "item") return { p: new Set([n.key]), c: new Set([n.key]) };
    if (n.kind === "tag") { const s = new Set(S.d.tags[n.tag] || []); return { p: s, c: s }; }
    if (n.kind === "recipe") {
      const r = recipeOf(n); if (!r) return { p: new Set(), c: new Set() };
      const c = new Set(); for (const s of r.in) for (const k of slotKeys(s)) c.add(k);
      return { p: new Set(r.out.map(o => o.i || "fluid:" + o.f)), c };
    }
    return { p: new Set(), c: new Set() };
  }
  let pairs = [];
  function computePairs() {
    pairs = [];
    if (!W.links) return;
    const io = W.nodes.map(n => [n, ioOf(n)]);
    for (const [a, ia] of io) for (const [b, ib] of io) {
      if (a === b || a.kind === "text" || b.kind === "text") continue;
      if (a.kind !== "recipe" && b.kind !== "recipe") continue; // item↔item / tag↔item: no link
      for (const k of ia.p) if (ib.c.has(k)) { pairs.push([a.id, b.id]); break; }
    }
  }
  // Links are rebuilt (pairs + node sizes measured once) when nodes are added/removed/rendered. While dragging,
  // only the paths touching the moved nodes get a new "d", from cached sizes: no list lookups, no forced layout.
  let linkEls = [];                 // [{a, b, el}]
  const linkSize = new Map();       // node id -> [width, height]
  let linkNodes = new Map();        // node id -> node
  function linkD(a, b) {
    const na = linkNodes.get(a), nb = linkNodes.get(b), sa = linkSize.get(a), sb = linkSize.get(b);
    const x1 = na.x + sa[0], y1 = na.y + sa[1] / 2;
    const x2 = nb.x, y2 = nb.y + sb[1] / 2;
    const dx = Math.max(40, Math.abs(x2 - x1) / 2);
    return `M${x1} ${y1} C${x1 + dx} ${y1} ${x2 - dx} ${y2} ${x2} ${y2}`;
  }
  function drawLinks(recompute = true, moved = null) {
    if (recompute === false) {      // positions changed only (rAF passes a timestamp, which means "full")
      for (const l of linkEls) if (!moved || moved.has(l.a) || moved.has(l.b)) l.el.setAttribute("d", linkD(l.a, l.b));
      return;
    }
    computePairs();
    linkNodes = new Map(W.nodes.map(n => [n.id, n]));
    linkSize.clear();
    const frag = [], keep = [];
    for (const [a, b] of pairs) {
      const ea = els.get(a), eb = els.get(b);
      if (!ea || !eb) continue;
      for (const [id, e] of [[a, ea], [b, eb]]) if (!linkSize.has(id)) linkSize.set(id, [e.offsetWidth, e.offsetHeight]);
      keep.push([a, b]);
      frag.push(`<path d="${linkD(a, b)}" marker-end="url(#warr)"/>`);
    }
    linkSvg.innerHTML = `<defs><marker id="warr" viewBox="0 0 10 10" refX="9" refY="5" markerWidth="7" markerHeight="7" orient="auto-start-reverse"><path d="M0 0L10 5L0 10z" fill="#d8a94a"/></marker></defs><g class="wlinks">${frag.join("")}</g>`;
    const paths = linkSvg.querySelectorAll(".wlinks path");
    linkEls = keep.map(([a, b], i) => ({ a, b, el: paths[i] }));
  }

  // ---------------------------------------------------------------- ink
  const pathD = pts => pts.length === 1 ? `M${pts[0][0]} ${pts[0][1]} l0.01 0` : "M" + pts.map(p => p[0].toFixed(1) + " " + p[1].toFixed(1)).join(" L");
  function renderInk() {
    inkSvg.innerHTML = W.strokes.map(s => `<path d="${pathD(s.pts)}" stroke="${s.c}" stroke-width="${s.w}"/>`).join("");
  }
  function distSeg(px, py, a, b) {
    const dx = b[0] - a[0], dy = b[1] - a[1];
    const l2 = dx * dx + dy * dy;
    let t = l2 ? ((px - a[0]) * dx + (py - a[1]) * dy) / l2 : 0;
    t = Math.max(0, Math.min(1, t));
    const x = a[0] + t * dx, y = a[1] + t * dy;
    return Math.hypot(px - x, py - y);
  }
  function eraseAt(wx, wy) {
    const r = 8 / W.view.z;
    const before = W.strokes.length;
    W.strokes = W.strokes.filter(s => {
      const pts = s.pts;
      if (pts.length === 1) return Math.hypot(wx - pts[0][0], wy - pts[0][1]) > r + s.w / 2;
      for (let i = 1; i < pts.length; i++) if (distSeg(wx, wy, pts[i - 1], pts[i]) <= r + s.w / 2) return false;
      return true;
    });
    if (W.strokes.length !== before) { renderInk(); return true; }
    return false;
  }

  function renderAll() { applyView(); renderNodes(); renderInk(); requestAnimationFrame(() => drawLinks()); }

  // ---------------------------------------------------------------- pointer
  let mode = null, start = null, live = null, erased = false, spaceDown = false;
  function onDown(e) {
    if (e.target.closest(".wtoolbar")) return;
    const nodeEl = e.target.closest(".wn");
    if (nodeEl && nodeEl.classList.contains("editing")) return;
    const [wx, wy] = toWorld(e.clientX, e.clientY);
    if (e.button === 1 || e.button === 2 || spaceDown) {
      mode = "pan"; start = { cx: e.clientX, cy: e.clientY, x: W.view.x, y: W.view.y }; e.preventDefault(); return;
    }
    if (W.tool === "pen") {
      mode = "pen"; live = { c: W.color, w: W.width, pts: [[wx, wy]] };
      W.strokes.push(live); renderInk(); return;
    }
    if (W.tool === "eraser") { mode = "erase"; erased = eraseAt(wx, wy); return; }
    if (W.tool === "text" && !nodeEl) {
      e.preventDefault(); // keep focus off the sheet so the new text box keeps it
      const n = addNode({ kind: "text", x: wx, y: wy - 10, text: "", color: W.color });
      editText(n, els.get(n.id));
      return;
    }
    if (W.tool === "text" && nodeEl && nodeEl.classList.contains("wtext")) {
      e.preventDefault();
      const n = W.nodes.find(x => x.id === nodeEl.dataset.id);
      setTimeout(() => editText(n, nodeEl), 0);
      return;
    }
    if (nodeEl) {
      const id = nodeEl.dataset.id;
      if (e.shiftKey) { const s = new Set(W.sel); s.has(id) ? s.delete(id) : s.add(id); setSel(s); }
      else if (!W.sel.has(id)) setSel([id]);
      mode = "move";
      const byId = new Map(W.nodes.map(n => [n.id, n]));
      start = { wx, wy, moved: false, orig: [...W.sel].map(i => byId.get(i)).filter(Boolean).map(n => [n, n.x, n.y]) };
      return;
    }
    setSel([]);
    mode = "pan"; start = { cx: e.clientX, cy: e.clientY, x: W.view.x, y: W.view.y };
  }
  function onMove(e) {
    if (!mode) return;
    const [wx, wy] = toWorld(e.clientX, e.clientY);
    if (mode === "pan") {
      W.view.x = start.x + e.clientX - start.cx; W.view.y = start.y + e.clientY - start.cy; applyView();
    } else if (mode === "pen") {
      const last = live.pts[live.pts.length - 1];
      if (Math.hypot(wx - last[0], wy - last[1]) * W.view.z >= 1.5) {
        live.pts.push([wx, wy]);
        const p = inkSvg.lastElementChild; if (p) p.setAttribute("d", pathD(live.pts));
      }
    } else if (mode === "erase") {
      if (eraseAt(wx, wy)) erased = true;
    } else if (mode === "move") {
      const dx = wx - start.wx, dy = wy - start.wy;
      if (Math.abs(dx) + Math.abs(dy) > 0.5) start.moved = true;
      for (const [n, x, y] of start.orig) {
        n.x = Math.round(x + dx); n.y = Math.round(y + dy);
        const el = els.get(n.id); el.style.left = n.x + "px"; el.style.top = n.y + "px";
      }
      drawLinks(false, start.ids || (start.ids = new Set(start.orig.map(o => o[0].id))));
    }
  }
  function onUp() {
    if (!mode) return;
    if (mode === "pen") { live.pts = live.pts.map(p => [Math.round(p[0] * 10) / 10, Math.round(p[1] * 10) / 10]); commit(); }
    else if (mode === "erase" && erased) commit();
    else if (mode === "move" && start.moved) commit();
    else if (mode === "pan") scheduleSave(true);
    mode = null; live = null;
  }

  // ---------------------------------------------------------------- toolbar
  function setTool(t) {
    W.tool = t;
    toolbar.querySelectorAll("[data-tool]").forEach(b => b.classList.toggle("on", b.dataset.tool === t));
    vp.dataset.tool = t;
  }
  function buildToolbar() {
    const tb = (tool, label, key) => h("button", { class: "wbtn", "data-tool": tool, title: `${label} (${key})`, onclick: () => setTool(tool) }, label);
    const colors = ["#d8a94a", "#ece4d6", "#e06a5a", "#8fd18b", "#7fb0e0", "#c58be0"];
    const swatches = h("div", { class: "wswatches" }, colors.map(c => {
      const b = h("button", { class: "wsw" + (c === W.color ? " on" : ""), style: `background:${c}`, title: "Pen colour", onclick: () => {
        W.color = c; swatches.querySelectorAll(".wsw").forEach(x => x.classList.toggle("on", x === b));
        if (W.tool === "select" || W.tool === "eraser") setTool("pen");
      } });
      return b;
    }));
    const widthBtn = h("button", { class: "wbtn", title: "Pen width", onclick: () => {
      W.width = W.width === 3 ? 6 : W.width === 6 ? 1.5 : 3; widthBtn.textContent = "w" + W.width;
    } }, "w3");
    const linksBtn = h("button", { class: "wbtn on", title: "Draw arrows between nodes that feed each other", onclick: () => {
      W.links = !W.links; linksBtn.classList.toggle("on", W.links); drawLinks(); scheduleSave();
    } }, "Links");
    sheetSel = h("select", { class: "wselect", onchange: () => open(sheetSel.value) });
    savedLbl = h("span", { class: "wsaved" }, "");
    zoomLbl = h("span", { class: "wzoom", title: "Click to reset zoom", onclick: () => { W.view.z = 1; applyView(); scheduleSave(true); } }, "100%");
    toolbar = h("div", { class: "wtoolbar" },
      tb("select", "Move", "V"), tb("pen", "Pen", "P"), tb("eraser", "Eraser", "E"), tb("text", "Text", "T"),
      swatches, widthBtn, h("span", { class: "wsep" }),
      linksBtn, h("button", { class: "wbtn", title: "Fit everything (F)", onclick: fit }, "Fit"), zoomLbl,
      h("button", { class: "wbtn", title: "Undo (Ctrl+Z)", onclick: undo }, "↶"),
      h("button", { class: "wbtn", title: "Redo (Ctrl+Y)", onclick: redo }, "↷"),
      h("button", { class: "wbtn", title: "Remove all pen strokes", onclick: () => { if (W.strokes.length && confirm("Remove all pen strokes on this sheet?")) { W.strokes = []; renderInk(); commit(); } } }, "Clear ink"),
      h("span", { class: "wsep" }),
      sheetSel,
      h("button", { class: "wbtn", title: "New worksheet", onclick: newSheet }, "New"),
      h("button", { class: "wbtn", title: "Rename worksheet", onclick: renameSheet }, "Rename"),
      h("button", { class: "wbtn", title: "Delete worksheet", onclick: deleteSheet }, "Delete"),
      savedLbl);
    return toolbar;
  }
  W.links = true;

  // ---------------------------------------------------------------- setup
  function init() {
    const root = $("#sheet");
    vp = h("div", { class: "wview", tabindex: "0" });
    world = h("div", { class: "wworld" });
    linkSvg = document.createElementNS("http://www.w3.org/2000/svg", "svg"); linkSvg.setAttribute("class", "wsvg wlinksvg");
    inkSvg = document.createElementNS("http://www.w3.org/2000/svg", "svg"); inkSvg.setAttribute("class", "wsvg winksvg");
    nodeLayer = h("div", { class: "wnodes" });
    world.append(linkSvg, nodeLayer, inkSvg);
    vp.append(world, h("div", { class: "whint" }, "Drag items, recipe cards and #tags here · wheel to zoom · drag empty space or right-drag to pan · double-click to open"));
    root.append(buildToolbar(), vp);
    setTool("select");

    vp.addEventListener("pointerdown", onDown);
    window.addEventListener("pointermove", onMove);
    window.addEventListener("pointerup", onUp);
    window.addEventListener("pointercancel", onUp);
    vp.addEventListener("contextmenu", e => e.preventDefault());
    vp.addEventListener("wheel", e => { e.preventDefault(); zoomAt(e.clientX, e.clientY, Math.exp(-e.deltaY * 0.0015)); }, { passive: false });
    vp.addEventListener("dragover", e => { if (e.dataTransfer.types.includes("text/x-studio")) { e.preventDefault(); e.dataTransfer.dropEffect = "copy"; vp.classList.add("drop"); } });
    vp.addEventListener("dragleave", () => vp.classList.remove("drop"));
    vp.addEventListener("drop", e => {
      vp.classList.remove("drop");
      const raw = e.dataTransfer.getData("text/x-studio");
      if (!raw) return;
      e.preventDefault();
      const d = JSON.parse(raw);
      const [wx, wy] = toWorld(e.clientX, e.clientY);
      let n;
      if (d.kind === "item") n = { kind: "item", key: d.key };
      else if (d.kind === "tag") n = { kind: "tag", tag: d.tag };
      else if (d.kind === "recipe") n = { kind: "recipe", rid: d.id, r: d.r };
      if (!n) return;
      n.x = Math.round(wx - 20); n.y = Math.round(wy - 16);
      addNode(n);
      setSel([n.id]);
    });
    document.addEventListener("keydown", e => {
      const ae = document.activeElement;
      if (ae && (ae.tagName === "INPUT" || ae.tagName === "SELECT" || ae.isContentEditable)) return;
      if (e.code === "Space" && !spaceDown && vp.matches(":hover")) { spaceDown = true; vp.classList.add("panning"); e.preventDefault(); return; }
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "z") { e.preventDefault(); e.shiftKey ? redo() : undo(); return; }
      if ((e.ctrlKey || e.metaKey) && e.key.toLowerCase() === "y") { e.preventDefault(); redo(); return; }
      if (!vp.matches(":hover") && !vp.contains(ae)) return;
      if ((e.key === "Delete" || e.key === "Backspace") && W.sel.size) { e.preventDefault(); removeNodes([...W.sel]); return; }
      const k = e.key.toLowerCase();
      if (k === "v") setTool("select"); else if (k === "p") setTool("pen"); else if (k === "e") setTool("eraser");
      else if (k === "t") setTool("text"); else if (k === "f") fit();
    });
    document.addEventListener("keyup", e => { if (e.code === "Space") { spaceDown = false; vp.classList.remove("panning"); } });
    window.addEventListener("beforeunload", () => { if (W.dirty) navigator.sendBeacon("/api/sheet?name=" + encodeURIComponent(W.name), snapshot()); });

    // splitter + show/hide
    const split = $("#split");
    split.addEventListener("pointerdown", e => {
      split.setPointerCapture(e.pointerId);
      const move = ev => {
        const w = Math.max(320, Math.min(innerWidth - 700, innerWidth - ev.clientX));
        document.documentElement.style.setProperty("--sheetw", w + "px");
      };
      const up = () => {
        split.removeEventListener("pointermove", move); split.removeEventListener("pointerup", up);
        try { localStorage.setItem("studio.sheetw", getComputedStyle(document.documentElement).getPropertyValue("--sheetw")); } catch (er) { /* ignore */ }
        drawLinks(false);
      };
      split.addEventListener("pointermove", move); split.addEventListener("pointerup", up);
    });
    try {
      const w = localStorage.getItem("studio.sheetw"); if (w) document.documentElement.style.setProperty("--sheetw", w);
      if (localStorage.getItem("studio.nosheet") === "1") document.body.classList.add("nosheet");
    } catch (e) { /* ignore */ }
    $("#toggleSheet").addEventListener("click", () => {
      document.body.classList.toggle("nosheet");
      try { localStorage.setItem("studio.nosheet", document.body.classList.contains("nosheet") ? "1" : "0"); } catch (e) { /* ignore */ }
      if (!document.body.classList.contains("nosheet")) renderAll();
    });
  }

  async function onData() {
    if (!vp) init();
    if (!W.loaded) {
      W.loaded = true;
      await listSheets();
      let want = null;
      try { want = localStorage.getItem("studio.sheet"); } catch (e) { /* ignore */ }
      if (!want || !W.sheets.some(s => s.name === want)) want = W.sheets.length ? W.sheets[0].name : "main";
      await open(want);
      if (!W.sheets.length) { await save(); await listSheets(); }
    } else {
      renderAll(); // after a reindex: refresh names, icons and recipes
    }
  }

  function addMany(list) {
    // place a batch (e.g. a tech tree) to the right of whatever is already on the sheet
    let x0 = 0;
    for (const n of W.nodes) { const el = els.get(n.id); x0 = Math.max(x0, n.x + (el ? el.offsetWidth : 200) + 80); }
    const ids = [];
    for (const n of list) {
      const node = { ...n, x: Math.round(n.x + x0), y: Math.round(n.y), id: nid() };
      W.nodes.push(node); ids.push(node.id);
      const el = buildNode(node); els.set(node.id, el); nodeLayer.append(el);
    }
    setSel(ids);
    commit();
    requestAnimationFrame(() => { drawLinks(); fit(); });
  }

  return { onData, fit, addMany, state: W };
})();
window.Sheet = Sheet;
