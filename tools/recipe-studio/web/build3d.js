/* Recipe Studio: draws a Patchouli build preview (multiblock) the way the book's 3D page does, so its orientation
   can be checked without starting the game. Also turns a build and finds pipe ends that meet nothing.

   Patchouli's axes (1.20.1-85, DenseMultiblock.build): layers top to bottom; inside a layer each ROW is one step
   east (x) and each LETTER is one step south (z). Block states always use real world directions.
   Its camera: 30 degrees down, opens on the east (left) and north (right) sides, then turns 10 degrees a second. */
"use strict";

const Build3D = (() => {
  const cache = new Map();                       // state -> Promise<{parts, props} | null>
  let queue = new Map(), timer = null;
  function stateModel(st) {
    if (!cache.has(st)) cache.set(st, new Promise(res => { queue.set(st, res); clearTimeout(timer); timer = setTimeout(flush, 15); }));
    return cache.get(st);
  }
  async function flush() {
    const q = queue; queue = new Map();
    let r = {};
    try { r = await fetch("/api/blockmodels", { method: "POST", body: JSON.stringify([...q.keys()]) }).then(x => x.json()); } catch (e) { /* draws placeholders */ }
    for (const [k, res] of q) res(r[k] || null);
  }

  // Drawn only by Create's animations (checked in the mods' classes), which the book's page doesn't run.
  const ANIMATED = new Set(["create:crushing_wheel", "create:flywheel", "create:water_wheel", "create:large_water_wheel", "create:hand_crank",
    "create:turntable", "create:belt", "create:gantry_shaft", "create_new_age:generator_coil"]);

  // ---------------------------------------------------------------- the pattern
  const D4 = ["north", "east", "south", "west"];
  const DV = { north: [0, 0, -1], south: [0, 0, 1], east: [1, 0, 0], west: [-1, 0, 0], up: [0, 1, 0], down: [0, -1, 0] };
  const OPP = { north: "south", south: "north", east: "west", west: "east", up: "down", down: "up" };
  function parse(v) {
    const m = /^([^\[]+)(?:\[(.*)\])?$/.exec(String(v || "").trim()), props = {};
    if (!m) return { id: "", props };
    for (const s of (m[2] || "").split(",")) { const i = s.indexOf("="); if (i > 0) props[s.slice(0, i).trim()] = s.slice(i + 1).trim(); }
    return { id: m[1].trim(), props };
  }
  function cellsOf(mb) {
    const pat = mb && mb.pattern, map = (mb && mb.mapping) || {}, cells = [];
    if (!Array.isArray(pat) || !pat.length || !pat.every(l => Array.isArray(l) && l.length && l.every(r => typeof r === "string"))) return null;
    const sy = pat.length, sx = Math.max(...pat.map(l => l.length)), sz = Math.max(...pat.flat().map(r => r.length));
    if (!sz) return null;
    pat.forEach((l, i) => l.forEach((r, x) => [...r].forEach((c, z) => {
      if (typeof map[c] === "string") cells.push({ x, y: sy - 1 - i, z, c, st: map[c] });
    })));
    return { cells, sx, sy, sz };
  }

  /** One quarter turn clockwise seen from above (north -> east), blocks and states together. */
  function turn(mb) {
    const w = Math.max(...mb.pattern.flat().map(r => r.length));
    const pat = mb.pattern.map(l => Array.from({ length: w }, (_, nx) => l.map(r => r.padEnd(w, " ")[w - 1 - nx]).join("")));
    const map = {};
    for (const [k, v] of Object.entries(mb.mapping || {})) map[k] = typeof v === "string" ? turnState(v) : v;
    return Object.assign({}, mb, { pattern: pat, mapping: map });
  }
  function turnState(v) {
    const { id, props } = parse(v); if (!Object.keys(props).length) return v;
    const t = d => D4.includes(d) ? D4[(D4.indexOf(d) + 1) % 4] : d, out = {};
    for (const [k, x] of Object.entries(props)) {
      let nk = t(k), nx = x;
      if (/facing$/.test(k)) nx = t(x);
      else if (/axis$/.test(k)) nx = x === "x" ? "z" : x === "z" ? "x" : x;
      else if (k === "axis_along_first") nx = x === "true" ? "false" : "true";
      else if (k === "rotation" && /^\d+$/.test(x)) nx = String((+x + 4) % 16);
      else if (k === "shape" && /north|south/.test(x + "") ) nx = x === "north_south" ? "east_west" : x.startsWith("ascending_") ? "ascending_" + t(x.slice(10)) : railCorner(x, t);
      else if (k === "shape" && /east|west/.test(x)) nx = x === "east_west" ? "north_south" : "ascending_" + t(x.slice(10));
      else if (k === "x" && "z" in props) nk = "z";
      else if (k === "z" && "x" in props) nk = "x";
      out[nk] = nx;
    }
    return id + "[" + Object.keys(props).map(k => k in out ? k : t(k)).concat(Object.keys(out)).filter((k, i, a) => k in out && a.indexOf(k) === i).map(k => k + "=" + out[k]).join(",") + "]";
  }
  function railCorner(x, t) { const p = x.split("_").map(t); return p.length === 2 ? (/north|south/.test(p[0]) ? p.join("_") : p[1] + "_" + p[0]) : x; }

  /** Things to check, in plain words: open pipe sides that meet nothing, blocks the book can't draw. */
  async function notes(mb) {
    const b = cellsOf(mb); if (!b) return [];
    const at = new Map(b.cells.map(c => [c.x + "," + c.y + "," + c.z, c])), out = [], mods = {};
    await Promise.all([...new Set(b.cells.map(c => c.st))].map(async s => { mods[s] = await stateModel(s); }));
    const loose = {};
    for (const c of b.cells) {
      const { id, props } = parse(c.st);
      if (/_wall$|mushroom_block$|mushroom_stem$/.test(id)) continue;   // there "true" doesn't mean joined to a neighbour
      for (const d of Object.keys(DV)) {
        if (props[d] !== "true") continue;
        const n = at.get((c.x + DV[d][0]) + "," + (c.y + DV[d][1]) + "," + (c.z + DV[d][2]));
        if (n && parse(n.st).props[OPP[d]] !== "false") continue;
        const k = `"${c.c}" ${id.split(":").pop().replace(/_/g, " ")}`; (loose[k] = loose[k] || new Set()).add(d);
      }
    }
    for (const [k, ds] of Object.entries(loose)) out.push(`${k}: open on the ${[...ds].join(" and ")}, but joins nothing there`);
    for (const id of new Set(b.cells.map(c => parse(c.st).id))) {
      const nm = id.split(":").pop().replace(/_/g, " ");
      if (ANIMATED.has(id)) out.push(`${nm}: the book can't draw it (it only exists as an animation). Shown here as a see-through box`);
      else if (b.cells.some(c => parse(c.st).id === id && !(mods[c.st] && mods[c.st].parts.length))) out.push(`${nm}: no model the studio can draw, shown as a see-through box. The game may still draw it`);
    }
    return out;
  }

  // ---------------------------------------------------------------- drawing (software z-buffer)
  const rad = d => d * Math.PI / 180;
  const rot = (v, ax, a) => { const c = Math.cos(a), s = Math.sin(a); return ax === "x" ? [v[0], v[1] * c - v[2] * s, v[1] * s + v[2] * c] : ax === "y" ? [v[0] * c + v[2] * s, v[1], -v[0] * s + v[2] * c] : [v[0] * c - v[1] * s, v[0] * s + v[1] * c, v[2]]; };
  const FC = { up: [[0, 1, 0], [1, 1, 0], [1, 1, 1], [0, 1, 1]], down: [[0, 0, 1], [1, 0, 1], [1, 0, 0], [0, 0, 0]], north: [[1, 1, 0], [0, 1, 0], [0, 0, 0], [1, 0, 0]],
    south: [[0, 1, 1], [1, 1, 1], [1, 0, 1], [0, 0, 1]], west: [[0, 1, 0], [0, 1, 1], [0, 0, 1], [0, 0, 0]], east: [[1, 1, 1], [1, 1, 0], [1, 0, 0], [1, 0, 1]] };
  const duv = (f, a, b) => ({ up: [a[0], a[2], b[0], b[2]], down: [a[0], 16 - b[2], b[0], 16 - a[2]], north: [16 - b[0], 16 - b[1], 16 - a[0], 16 - a[1]],
    south: [a[0], 16 - b[1], b[0], 16 - a[1]], west: [a[2], 16 - b[1], b[2], 16 - a[1]], east: [16 - b[2], 16 - b[1], 16 - a[2], 16 - a[1]] })[f];
  const GHOST = { parts: [{ ghost: true, x: 0, y: 0, elements: [{ from: [1, 1, 1], to: [15, 15, 15], faces: { up: {}, down: {}, north: {}, south: {}, east: {}, west: {} } }] }] };

  const pix = new Map();                         // texture id -> Promise<{w, h, d}>
  function pixels(t) {
    if (!pix.has(t)) pix.set(t, loadImg(texUrl(t)).then(i => {
      if (!i) return null;
      const w = i.width, hh = i.height % w === 0 ? w : i.height, c = document.createElement("canvas"); c.width = w; c.height = hh;
      const g = c.getContext("2d", { willReadFrequently: true }); g.drawImage(i, 0, 0, w, hh, 0, 0, w, hh);
      return { w, h: hh, d: g.getImageData(0, 0, w, hh).data };
    }));
    return pix.get(t);
  }

  /** Reads everything a build needs; the result can be drawn at any angle. null when the pattern isn't usable yet. */
  async function prepare(mb) {
    const b = cellsOf(mb); if (!b || !b.cells.length) return null;
    const quads = [], ctr = [b.sx / 2, b.sy / 2, b.sz / 2], texs = new Map();
    const mods = {};
    await Promise.all([...new Set(b.cells.map(c => c.st))].map(async s => { mods[s] = await stateModel(s); }));
    for (const c of b.cells) {
      const own = mods[c.st], m = own && own.parts.length && !ANIMATED.has(parse(c.st).id) ? own : GHOST;
      for (const p of m.parts) for (const e of p.elements) {
        for (const [f, fa] of Object.entries(e.faces)) {
          let P = FC[f].map(k => k.map((v, i) => v ? e.to[i] : e.from[i]));
          const r = e.rotation;
          if (r && r.angle) {
            const o = r.origin || [8, 8, 8], k = r.rescale ? 1 / Math.cos(rad(Math.abs(r.angle))) : 1;
            P = P.map(v => rot(v.map((q, i) => q - o[i]), r.axis, rad(r.angle)).map((q, i) => q * ("xyz"[i] === r.axis ? 1 : k) + o[i]));
          }
          P = P.map(v => rot(rot(v.map(q => q - 8), "x", -rad(p.x || 0)), "y", -rad(p.y || 0)).map((q, i) => (q + 8) / 16 + [c.x, c.y, c.z][i] - ctr[i]));
          const u = [P[1][0] - P[0][0], P[1][1] - P[0][1], P[1][2] - P[0][2]], w = [P[3][0] - P[0][0], P[3][1] - P[0][1], P[3][2] - P[0][2]];
          const N = [u[1] * w[2] - u[2] * w[1], u[2] * w[0] - u[0] * w[2], u[0] * w[1] - u[1] * w[0]], L = Math.hypot(...N) || 1;
          const ny = -N[1] / L, sh = e.shade === false ? 1 : ny > .7 ? 1 : ny < -.7 ? .5 : Math.abs(N[2] / L) > .7 ? .8 : .6;
          const uv = fa.uv || duv(f, e.from, e.to);
          let q = [[uv[0], uv[1]], [uv[2], uv[1]], [uv[2], uv[3]], [uv[0], uv[3]]];
          for (let i = ((fa.rotation || 0) / 90) & 3; i > 0; i--) q = [q[3], q[0], q[1], q[2]];
          if (fa.t) texs.set(fa.t, null);
          quads.push({ P, q, t: fa.t, sh, ghost: !!p.ghost, tint: p.tint && fa.tintindex != null ? [1, 3, 5].map(i => parseInt(p.tint.substr(i, 2), 16) / 255) : null });
        }
      }
    }
    await Promise.all([...texs.keys()].map(async t => texs.set(t, await pixels(t))));
    for (const q of quads) q.tex = q.t ? texs.get(q.t) : null;
    return { quads, sx: b.sx, sy: b.sy, sz: b.sz };
  }

  /** Draws a prepared build. spin = degrees turned since the page opened. */
  function draw(cv, sc, spin, opts) {
    const W = cv.width, H = cv.height, g = cv.getContext("2d"); g.clearRect(0, 0, W, H);
    if (!sc) return;
    // Patchouli: 90 px of a 106 px frame over the larger of the diagonal and the height
    const K = Math.min(W, H) * (90 / 106) * ((opts && opts.zoom) || 1) / Math.max(Math.hypot(sc.sx, sc.sz), sc.sy), ya = rad(45 + spin), cy = Math.cos(ya), sy = Math.sin(ya), cx = Math.cos(rad(-30)), sx = Math.sin(rad(-30));
    const proj = v => { const x = v[0] * cy + v[2] * sy, z = -v[0] * sy + v[2] * cy, y = v[1] * cx - z * sx; return [W / 2 - x * K, H / 2 - y * K, v[1] * sx + z * cx]; };
    const im = g.createImageData(W, H), D = im.data, Z = new Float32Array(W * H).fill(1e9);
    for (const ghost of [false, true]) for (const q of sc.quads) {
      if (q.ghost !== ghost || (!ghost && !q.tex)) continue;
      const S = q.P.map(proj), [a, b2, , d] = S;
      const ax = b2[0] - a[0], ay = b2[1] - a[1], bx = d[0] - a[0], by = d[1] - a[1], area = ax * by - bx * ay;
      if (area <= 1e-3) continue;                // facing away
      const x0 = Math.max(0, Math.floor(Math.min(S[0][0], S[1][0], S[2][0], S[3][0]))), x1 = Math.min(W - 1, Math.ceil(Math.max(S[0][0], S[1][0], S[2][0], S[3][0])));
      const y0 = Math.max(0, Math.floor(Math.min(S[0][1], S[1][1], S[2][1], S[3][1]))), y1 = Math.min(H - 1, Math.ceil(Math.max(S[0][1], S[1][1], S[2][1], S[3][1])));
      const [q0, q1, , q3] = q.q, T = q.tex, dzu = b2[2] - a[2], dzv = d[2] - a[2];
      for (let y = y0; y <= y1; y++) for (let x = x0; x <= x1; x++) {
        const px = x + .5 - a[0], py = y + .5 - a[1], u = (px * by - py * bx) / area, v = (py * ax - px * ay) / area;
        if (u < 0 || u > 1 || v < 0 || v > 1) continue;
        const i = y * W + x, z = a[2] + u * dzu + v * dzv; if (z >= Z[i] - 1e-6) continue;
        const o = i * 4;
        if (ghost) {
          const edge = u < .05 || u > .95 || v < .05 || v > .95, k = edge ? .75 : .18, A = D[o + 3] / 255, na = k + A * (1 - k);
          [200, 90, 90].forEach((c, j) => { D[o + j] = (c * k + D[o + j] * A * (1 - k)) / na; }); D[o + 3] = na * 255;
          continue;
        }
        const tx = Math.min(T.w - 1, Math.max(0, ((q0[0] + u * (q1[0] - q0[0]) + v * (q3[0] - q0[0])) * T.w / 16) | 0)), ty = Math.min(T.h - 1, Math.max(0, ((q0[1] + u * (q1[1] - q0[1]) + v * (q3[1] - q0[1])) * T.h / 16) | 0));
        const s = (ty * T.w + tx) * 4; if (T.d[s + 3] < 40) continue;
        Z[i] = z;
        for (let j = 0; j < 3; j++) D[o + j] = T.d[s + j] * q.sh * (q.tint ? q.tint[j] : 1);
        D[o + 3] = 255;
      }
    }
    g.putImageData(im, 0, 0);
    if (opts && opts.compass) {
      const r = Math.hypot(sc.sx, sc.sz) / 2, y = -sc.sy / 2;
      g.font = "bold 15px 'Segoe UI', system-ui, sans-serif"; g.textAlign = "center"; g.textBaseline = "middle";
      for (const [n, v] of [["N", [0, y, -r]], ["E", [r, y, 0]], ["S", [0, y, r]], ["W", [-r, y, 0]]]) {
        const [X, Y, far] = proj(v), px = Math.max(12, Math.min(W - 12, X)), py = Math.max(12, Math.min(H - 12, Y));
        g.globalAlpha = far > proj([0, y, 0])[2] + .01 ? .4 : 1;   // the sides facing away are faded
        g.fillStyle = "rgba(20,20,20,.72)"; g.beginPath(); g.arc(px, py, 11, 0, 7); g.fill();
        g.fillStyle = n === "N" ? "#ff8f7a" : "#fff"; g.fillText(n, px, py + 1);
      }
      g.globalAlpha = 1;
    }
  }
  return { prepare, draw, turn, notes, clear: () => { cache.clear(); pix.clear(); }, _test: { turnState, cellsOf } };
})();
window.Build3D = Build3D;
