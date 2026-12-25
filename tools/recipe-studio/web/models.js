/* Recipe Studio: renders block-style item models (every element/cuboid, element rotation, per-face uv and
   rotation, directional shading) the way the inventory shows them, into 64x64 icons. Used until /qicons
   has exported exact icons. */
"use strict";

const ModelIcons = (() => {
  const SIZE = 64;
  const pending = new Map();   // item -> [resolve]
  const cache = new Map();     // item -> Promise<dataURL|null>
  let timer = null;

  function request(item) {
    if (cache.has(item)) return cache.get(item);
    const p = new Promise(res => {
      if (!pending.has(item)) pending.set(item, []);
      pending.get(item).push(res);
      clearTimeout(timer);
      timer = setTimeout(flush, 25);
    }).then(m => (m ? render(m) : null)).catch(() => null);
    cache.set(item, p);
    return p;
  }
  async function flush() {
    const batch = [...pending.entries()].slice(0, 300);
    for (const [k] of batch) pending.delete(k);
    if (pending.size) timer = setTimeout(flush, 25);
    let res = {};
    try {
      res = await fetch("/api/models", { method: "POST", body: JSON.stringify(batch.map(b => b[0])) }).then(r => r.json());
    } catch (e) { /* render nothing */ }
    for (const [k, resolvers] of batch) for (const r of resolvers) r(res[k] || null);
  }

  // ---------------------------------------------------------------- math
  const rad = d => d * Math.PI / 180;
  const rotX = (v, a) => { const c = Math.cos(a), s = Math.sin(a); return [v[0], v[1] * c - v[2] * s, v[1] * s + v[2] * c]; };
  const rotY = (v, a) => { const c = Math.cos(a), s = Math.sin(a); return [v[0] * c + v[2] * s, v[1], -v[0] * s + v[2] * c]; };
  const rotZ = (v, a) => { const c = Math.cos(a), s = Math.sin(a); return [v[0] * c - v[1] * s, v[0] * s + v[1] * c, v[2]]; };

  function corners(face, f, t) {
    // TL, TR, BR, BL as seen from outside the face (matches vanilla uv orientation)
    const [x0, y0, z0] = f, [x1, y1, z1] = t;
    switch (face) {
      case "north": return [[x1, y1, z0], [x0, y1, z0], [x0, y0, z0], [x1, y0, z0]];
      case "south": return [[x0, y1, z1], [x1, y1, z1], [x1, y0, z1], [x0, y0, z1]];
      case "west": return [[x0, y1, z0], [x0, y1, z1], [x0, y0, z1], [x0, y0, z0]];
      case "east": return [[x1, y1, z1], [x1, y1, z0], [x1, y0, z0], [x1, y0, z1]];
      case "up": return [[x0, y1, z0], [x1, y1, z0], [x1, y1, z1], [x0, y1, z1]];
      case "down": return [[x0, y0, z1], [x1, y0, z1], [x1, y0, z0], [x0, y0, z0]];
    }
  }
  function defaultUV(face, f, t) {
    const [x0, y0, z0] = f, [x1, y1, z1] = t;
    switch (face) {
      case "north": return [16 - x1, 16 - y1, 16 - x0, 16 - y0];
      case "south": return [x0, 16 - y1, x1, 16 - y0];
      case "west": return [z0, 16 - y1, z1, 16 - y0];
      case "east": return [16 - z1, 16 - y1, 16 - z0, 16 - y0];
      case "up": return [x0, z0, x1, z1];
      case "down": return [x0, 16 - z1, x1, 16 - z0];
    }
  }
  const NORMALS = { north: [0, 0, -1], south: [0, 0, 1], west: [-1, 0, 0], east: [1, 0, 0], up: [0, 1, 0], down: [0, -1, 0] };
  const SHADE = { up: 1.0, down: 0.5, north: 0.8, south: 0.8, west: 0.6, east: 0.6 };

  function elementRot(e) {
    const r = e.rotation;
    if (!r || !r.angle) return v => v;
    const o = r.origin || [8, 8, 8];
    const a = rad(r.angle);
    const fn = r.axis === "x" ? rotX : r.axis === "y" ? rotY : rotZ;
    let sx = 1, sy = 1, sz = 1;
    if (r.rescale) {
      const k = 1 / Math.cos(Math.abs(a)) ;
      if (r.axis === "x") { sy = k; sz = k; } else if (r.axis === "y") { sx = k; sz = k; } else { sx = k; sy = k; }
    }
    return v => {
      const p = fn([v[0] - o[0], v[1] - o[1], v[2] - o[2]], a);
      return [p[0] * sx + o[0], p[1] * sy + o[1], p[2] * sz + o[2]];
    };
  }
  function guiTransform(gui) {
    const [rx, ry, rz] = gui.rotation || [0, 0, 0];
    const [tx, ty, tz] = gui.translation || [0, 0, 0];
    const [sx, sy, sz] = gui.scale || [1, 1, 1];
    // Inventory view: the block's north face on the left, top tilted towards the viewer.
    return v => {
      let p = [(v[0] - 8) * sx, (v[1] - 8) * sy, (v[2] - 8) * sz];
      p = rotZ(p, rad(rz)); p = rotY(p, rad(-ry)); p = rotX(p, rad(rx));
      return [p[0] + tx, p[1] + ty, p[2] + tz];
    };
  }
  const dirTransform = gui => {
    const [rx, ry, rz] = gui.rotation || [0, 0, 0];
    return n => rotX(rotY(rotZ(n, rad(rz)), rad(-ry)), rad(rx));
  };

  // ---------------------------------------------------------------- drawing
  function texImage(id) {
    return loadImg(texUrl(id));
  }
  function drawTri(g, img, sz, s0, s1, s2, t0, t1, t2) {
    // map texture triangle (t*) onto screen triangle (s*) with an affine transform
    const [u0, v0] = t0, [u1, v1] = t1, [u2, v2] = t2;
    const det = (u1 - u0) * (v2 - v0) - (u2 - u0) * (v1 - v0);
    if (Math.abs(det) < 1e-6) return;
    const a = ((s1[0] - s0[0]) * (v2 - v0) - (s2[0] - s0[0]) * (v1 - v0)) / det;
    const b = ((s1[1] - s0[1]) * (v2 - v0) - (s2[1] - s0[1]) * (v1 - v0)) / det;
    const c = ((s2[0] - s0[0]) * (u1 - u0) - (s1[0] - s0[0]) * (u2 - u0)) / det;
    const d = ((s2[1] - s0[1]) * (u1 - u0) - (s1[1] - s0[1]) * (u2 - u0)) / det;
    const e = s0[0] - a * u0 - c * v0, f = s0[1] - b * u0 - d * v0;
    // grow the clip triangle a little to hide seams
    const cx = (s0[0] + s1[0] + s2[0]) / 3, cy = (s0[1] + s1[1] + s2[1]) / 3;
    const grow = p => { const dx = p[0] - cx, dy = p[1] - cy, l = Math.hypot(dx, dy) || 1; return [p[0] + dx / l * 0.35, p[1] + dy / l * 0.35]; };
    const [g0, g1, g2] = [grow(s0), grow(s1), grow(s2)];
    g.save();
    g.beginPath(); g.moveTo(g0[0], g0[1]); g.lineTo(g1[0], g1[1]); g.lineTo(g2[0], g2[1]); g.closePath(); g.clip();
    g.setTransform(a, b, c, d, e, f);
    g.drawImage(img, 0, 0, sz, sz, 0, 0, sz, sz);
    g.restore();
  }

  async function render(m) {
    const T = guiTransform(m.gui), N = dirTransform(m.gui);
    const k = SIZE / 16;
    const quads = [];
    const texIds = new Set();
    for (const e of m.elements) {
      const R = elementRot(e);
      for (const [face, f] of Object.entries(e.faces)) {
        const n = N(rotNormal(e, NORMALS[face]));
        if (n[2] <= 0.001) continue; // facing away
        const cs = corners(face, e.from, e.to).map(R).map(T);
        const scr = cs.map(p => [SIZE / 2 + p[0] * k, SIZE / 2 - p[1] * k, p[2]]);
        const depth = scr.reduce((a, p) => a + p[2], 0) / 4;
        texIds.add(f.t);
        quads.push({ scr, depth, face, f, e });
      }
    }
    if (!quads.length) return null;
    const imgs = new Map();
    await Promise.all([...texIds].map(async id => imgs.set(id, await texImage(id))));
    const c = document.createElement("canvas"); c.width = c.height = SIZE;
    const g = c.getContext("2d"); g.imageSmoothingEnabled = false;
    quads.sort((a, b) => a.depth - b.depth);
    for (const q of quads) {
      const img = imgs.get(q.f.t); if (!img) continue;
      const sz = Math.min(img.width, img.height);
      const uv = q.f.uv || defaultUV(q.face, q.e.from, q.e.to);
      const s = sz / 16;
      let tc = [[uv[0] * s, uv[1] * s], [uv[2] * s, uv[1] * s], [uv[2] * s, uv[3] * s], [uv[0] * s, uv[3] * s]];
      const rot = ((q.f.rotation || 0) / 90) & 3;
      for (let i = 0; i < rot; i++) tc = [tc[3], tc[0], tc[1], tc[2]];
      const p = q.scr;
      drawTri(g, img, sz, p[0], p[1], p[2], tc[0], tc[1], tc[2]);
      drawTri(g, img, sz, p[0], p[2], p[3], tc[0], tc[2], tc[3]);
      // shading (and grass/leaf tint) on top, clipped to the face
      const shade = q.e.shade === false ? 1 : SHADE[q.face];
      g.save();
      g.beginPath(); g.moveTo(p[0][0], p[0][1]); for (let i = 1; i < 4; i++) g.lineTo(p[i][0], p[i][1]); g.closePath(); g.clip();
      if (m.tint && q.f.tintindex != null) { g.globalCompositeOperation = "multiply"; g.fillStyle = "#7fb238"; g.fillRect(0, 0, SIZE, SIZE); }
      if (shade < 1) { g.globalCompositeOperation = "source-atop"; g.fillStyle = `rgba(0,0,0,${1 - shade})`; g.fillRect(0, 0, SIZE, SIZE); }
      g.restore();
    }
    return c.toDataURL();
  }
  function rotNormal(e, n) {
    const r = e.rotation;
    if (!r || !r.angle) return n;
    const a = rad(r.angle);
    return r.axis === "x" ? rotX(n, a) : r.axis === "y" ? rotY(n, a) : rotZ(n, a);
  }

  return { request, clear: () => { cache.clear(); } };
})();
window.ModelIcons = ModelIcons;
