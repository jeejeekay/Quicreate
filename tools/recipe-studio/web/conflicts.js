// Basin machine conflicts (Create 6.0.8, checked with javap).
//
// A mixer or a press over a basin collects EVERY recipe that matches what's in the basin and runs the one with the
// most item ingredients (BasinOperatingBlockEntity.getMatchingRecipes sorts by getIngredients().size(), largest
// first, then takes the first; fluids don't count). So a cheaper recipe for the same thing loses whenever the basin
// holds enough for a bigger one, e.g. 3 redstone + quartz mixing vs Create's 8 redstone + quartz shapeless.
//
// What each machine runs besides its own type:
//   mixer: shapeless crafting with 2+ ingredients that isn't "4 or 9 of one ingredient" (allowShapelessInMixer)
//   press: any crafting recipe that is 4 or 9 of one ingredient (allowShapedSquareInPress)
// Skipped by both: recipe ids ending in "_manual_only" (AllRecipeTypes.CAN_BE_AUTOMATED) and serializers in
// #create:automation_ignore.
// Heat: an unheated recipe matches at any heat; heated needs heated or superheated; superheated needs superheated.
//
// Fix for a conflict: make the crafting recipe hand-only. Disable the original (forge:false override at the same
// path) and add the same recipe back under an id ending in _manual_only.
const Conflicts = (() => {
  const HEAT = { none: 0, heated: 1, superheated: 2 };
  let built = null, builtFor = null;

  const path = id => id.split(":").slice(1).join(":");
  const manualOnly = r => /_manual_only$/.test(path(r.id));
  const isFluidSlot = s => s.o.some(o => o.f || o.ft);
  const heatOf = r => HEAT[String((r.meta && r.meta.heat) || "none").toLowerCase()] ?? 0;
  const isCrafting = r => r.lay === "grid" && r.type !== "create:mechanical_crafting";
  const slotSig = s => JSON.stringify(s.o);

  // the size Create sorts by: crafting = its ingredient list (shaped includes blanks), processing = item ingredients
  function size(r) {
    if (isCrafting(r)) return r.shapeless ? r.in.filter(Boolean).length : (r.w || 3) * (r.h || 3);
    return r.in.filter(s => s && !isFluidSlot(s)).reduce((a, s) => a + (s.n || 1), 0);
  }
  function canCompress(r) {           // MechanicalPressBlockEntity.canCompress
    const n = size(r);
    if (n !== 4 && n !== 9) return false;
    const slots = r.shapeless ? r.in.filter(Boolean) : r.in;
    if (slots.length !== n || slots.some(s => !s)) return false;
    return slots.every(s => slotSig(s) === slotSig(slots[0]));
  }
  // which basin machine runs this recipe (null = none)
  function machineOf(r) {
    const cfg = (S.d && S.d.createCfg) || {};
    if (r.removed || manualOnly(r)) return null;
    if (r.type === "create:mixing") return "mixer";
    if (r.type === "create:compacting") return "press";
    if (!isCrafting(r)) return null;
    if (canCompress(r)) return cfg.allowShapedSquareInPress === false ? null : "press";
    if (r.shapeless && size(r) > 1) return cfg.allowShapelessInMixer === false ? null : "mixer";
    return null;
  }
  function keysOf(r) {
    const items = [], fluids = [];
    for (const s of r.in) {
      if (!s) continue;
      const k = new Set(slotKeys(s));
      (isFluidSlot(s) ? fluids : items).push(k);
    }
    return { items, fluids };
  }
  const meets = (need, have) => need.every(k => have.some(h => [...k].some(x => h.has(x))));

  // b can run from a basin stocked only with a's ingredients, at a's heat
  function canRunFrom(b, kb, a, ka) {
    if (heatOf(b) > heatOf(a)) return false;
    return meets(kb.items, ka.items) && meets(kb.fluids, ka.fluids);
  }

  function entries() {
    if (built && builtFor === S.d) return built;
    const list = [];
    for (const r of S.d.recipes) {
      const m = machineOf(r);
      if (m) list.push({ r, m, size: size(r), k: keysOf(r) });
    }
    built = { list, conflicts: null }; builtFor = S.d;
    return built;
  }

  // every recipe in the same machine that would run instead of (or tie with) recipe a
  function against(a, aEntry) {
    const ea = aEntry || { r: a, m: machineOf(a), size: size(a), k: keysOf(a) };
    if (!ea.m) return [];
    const out = [];
    for (const eb of entries().list) {
      if (eb.r === a || eb.r.id === a.id || eb.m !== ea.m || eb.size < ea.size) continue;
      if (!canRunFrom(eb.r, eb.k, a, ea.k)) continue;
      out.push({ machine: ea.m, loser: a, winner: eb.r, tie: eb.size === ea.size, sizes: [ea.size, eb.size],
        sameOutput: (a.out[0] || {}).i === (eb.r.out[0] || {}).i && (a.out[0] || {}).f === (eb.r.out[0] || {}).f });
    }
    return out;
  }

  // the other direction, for a draft: machine recipes this recipe would take over from
  function beats(b) {
    const m = machineOf(b);
    if (!m) return [];
    const kb = keysOf(b), sb = size(b), out = [];
    for (const ea of entries().list) {
      const a = ea.r;
      if (a.id === b.id || ea.m !== m || sb < ea.size) continue;
      if (a.type !== "create:mixing" && a.type !== "create:compacting") continue;
      if (!canRunFrom(b, kb, a, ea.k)) continue;
      out.push({ machine: m, loser: a, winner: b, tie: sb === ea.size, sizes: [ea.size, sb],
        sameOutput: (a.out[0] || {}).i === (b.out[0] || {}).i });
    }
    return out;
  }

  function all() {
    const b = entries();
    if (b.conflicts) return b.conflicts;
    const res = [];
    for (const e of b.list) if (e.r.type === "create:mixing" || e.r.type === "create:compacting") res.push(...against(e.r, e));
    // a tie shows up from both sides: keep one
    const seen = new Set();
    b.conflicts = res.filter(c => {
      if (!c.tie) return true;
      const key = [c.loser.id, c.winner.id].sort().join("|");
      if (seen.has(key)) return false;
      seen.add(key); return true;
    });
    b.byLoser = new Map(); b.byWinner = new Map();
    for (const c of b.conflicts) { push(b.byLoser, c.loser.id, c); push(b.byWinner, c.winner.id, c); }
    return b.conflicts;
  }
  function forRecipe(id) {
    all();
    return { loses: built.byLoser.get(id) || [], beats: built.byWinner.get(id) || [] };
  }
  const machineName = m => m === "mixer" ? "mixer" : "press + basin";
  function describe(c) {
    return c.tie
      ? `Tie in the ${machineName(c.machine)}: both use ${c.sizes[0]} item${c.sizes[0] === 1 ? "" : "s"}, so which one runs isn't predictable.`
      : `In the ${machineName(c.machine)}, ${c.winner.id} (${c.sizes[1]} item${c.sizes[1] === 1 ? "" : "s"}) runs instead whenever the basin holds enough for it.`;
  }
  const FIX = "Fix: make the crafting recipe hand-only (forge:false on the original + the same recipe under an id ending in _manual_only), or remove it.";
  return { all, forRecipe, against, beats, machineOf, size, describe, FIX };
})();
window.Conflicts = Conflicts;
