"""The first painter of these textures, kept for the creatures that look best in it (the Driftback and its crabs)."""
import math
import numpy as np
from modelkit import RAMPS, EMISSIVE, smooth_noise


def shade(mat, tone):
    r = RAMPS[mat]; return r[np.clip(np.round(tone), 0, len(r) - 1).astype(int)].astype(np.uint8)


def paint_face(w, h, mat, style, face, seed, cracks):
    rng = np.random.default_rng(seed); y, x = np.mgrid[0:h, 0:w]
    base = {'top': 4.6, 'front': 4.1, 'back': 3.5, 'minx': 3.7, 'maxx': 3.7, 'bottom': 2.4}[face]
    t = np.full((h, w), base) + (smooth_noise(rng, w, h, 5) - .5) * 1.9 + (rng.random((h, w)) - .5) * .45
    if face not in ('top', 'bottom'): t += .7 - 1.5 * y / max(h - 1, 1)
    edge = np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, h - 1 - y))
    if mat in ('moon', 'dusk'):                                  # pocked moon rock: craters with a lit far rim
        t += (smooth_noise(rng, w, h, 3) - .5) * 1.3
        for _ in range(max(1, w * h // 120) if min(w, h) >= 5 else 0):
            cx, cy, cr = rng.integers(1, w - 1), rng.integers(1, h - 1), .6 + rng.random() * min(2.0, min(w, h) / 6)
            d = np.hypot(x - cx, y - cy); t[d <= cr] -= 1.5; t[(d > cr) & (d <= cr + 1) & (y >= cy)] += .9
        if min(w, h) >= 5: t[edge == 0] -= .9; t[(edge == 1) & (y <= 1)] += 1.1
    elif mat in ('strata', 'cream', 'shellrock', 'basalt'):          # laid down in bands along its length
        b = (y if h >= w else x) if face not in ('front', 'back') else y; g = rng.random(80)
        t = base - .2 + (g[(b // 2) % 80] - .5) * 2.6 + (rng.random((h, w)) - .5) * .9 + (smooth_noise(rng, w, h, 4) - .5) * 1.2
        if min(w, h) >= 4: t[edge == 0] -= .8; t[(edge == 1) & (y <= 1)] += .9
    elif mat in ('quill', 'dustwing', 'chalk', 'straw', 'wool'):       # barbs off a shaft, or combed strands
        a, b = (x, y) if h >= w else (y, x); mid = (w if h >= w else h) // 2
        t = base - .5 + (rng.random(97)[(b + abs(a - mid) + seed) % 97] - .5) * 2.4 + (rng.random((h, w)) - .5) * .7
        if min(w, h) >= 5 and mat != 'wool': t[a == mid] += 1.3
        t += ((b % 9) < 2) * -.8
    elif mat in ('foil', 'hull', 'plating', 'cell', 'ferro', 'azur'):    # panels: bright edges, seams, a few rivets
        t = base + .1 + (smooth_noise(rng, w, h, 3) - .5) * (2.4 if mat == 'foil' else .9)
        if min(w, h) >= 3: t[edge == 0] += 1.1; t[(y == h - 1)] -= 1.6
        if mat == 'cell': t = 2.4 + (rng.random((h, w)) - .5) * .8; t[(x % 4 == 0) | (y % 4 == 0)] = 4.6; t[edge == 0] = 5.6
        elif min(w, h) >= 7: k = rng.integers(3, min(w, h) - 2); t[y == k] -= 1.5; t[(y == min(k + 1, h - 1))] += .8
        if mat == 'plating': t += np.where((x + y * .6) % 11 < 2.2, 1.5, 0)
    elif mat in ('chitin', 'slug', 'slime', 'turtle', 'cap', 'membrane', 'velvet', 'hide'):   # skin: blotches, paler above
        t = base - .2 + (smooth_noise(rng, w, h, 4) - .5) * 2.8 + (rng.random((h, w)) - .5) * .6
        if mat in ('cap', 'slime', 'turtle') and min(w, h) >= 6:
            for _ in range(max(1, w * h // 60)):
                px, py, pr = rng.integers(0, w), rng.integers(0, h), .7 + rng.random() * 1.2; t[np.hypot(x - px, y - py) <= pr] += 2.1 if mat != 'turtle' else -1.4
        if mat == 'membrane': t += ((x if w >= h else y) % 6 == 0) * 1.6
        if mat == 'chitin' and min(w, h) >= 4: t[edge == 0] -= .8; t[(edge == 1) & (y <= 1)] += 1.6
    elif mat in ('ice', 'ivory'):
        t = base + (smooth_noise(rng, w, h, 4) - .5) * 2.0; a = rng.random() * 3
        if mat == 'ice': t += np.where(np.abs(np.sin((x * math.cos(a) + y * math.sin(a)) * .7)) < .16, 1.7, 0)
        if min(w, h) >= 4: t[edge == 0] += .9 if mat == 'ice' else -.7
    elif mat in ('plank', 'sail'):
        t += (((y if w >= h else x) % 4) == 0) * -1.7 + (rng.random((h, w)) - .5) * .7
    elif mat == 'star':                                           # cut crystal: slanting facets, bright edges
        a = rng.random() * 1.2 + .4; band = np.floor((x * math.cos(a) + y * math.sin(a)) / max(2.0, min(w, h) / 2.2)).astype(int)
        t = 2.6 + (rng.random(64)[band % 64] - .5) * 2.6 + (1 - y / max(h - 1, 1)) * 1.1
        if min(w, h) >= 3: t[edge == 0] += 1.5
    elif mat in ('fur', 'pelt', 'filing'):                                          # rough coat: broken strands, darker at the roots
        a = x if h >= w else y; b = y if h >= w else x
        t = base - 1.0 + (rng.random((max(w, h) + 1, 7))[a, (b // 3) % 7] - .5) * 3.0 + (rng.random((h, w)) - .5) * .8 - (b % 3 == 2) * .7
    elif mat in ('cairn', 'obsidian'):                                          # knapped stone: flat scars with a bright lip
        cell = rng.integers(0, 5, (h // 4 + 2, w // 4 + 2)); sk = (x + (y // 3)) // 4, (y + (x // 5)) // 4
        t = base - .4 + (cell[sk[1] % cell.shape[0], sk[0] % cell.shape[1]] - 2) * .75 + (rng.random((h, w)) - .5) * .6
        t[((x + y // 3) % 4 == 0)] += .55
        if min(w, h) >= 4: t[edge == 0] += .9; t[(y == h - 1)] -= 1.6
    elif mat == 'sculk':                                          # dark mat with a scatter of lit specks
        t = 2.2 + (smooth_noise(rng, w, h, 4) - .5) * 2.4 + (rng.random((h, w)) - .5) * 1.2
        t[rng.random((h, w)) > .965] = 6
    elif mat == 'skin':                                           # naked hide: rings across it, paler on top
        t = base - .3 + (rng.random((h, w)) - .5) * .7 - ((y if h >= w else x) % 3 == 2) * 1.2
    elif mat in ('bone', 'old', 'mask', 'wither', 'ash'):
        long_v = h >= w
        streak = rng.random(w if long_v else h) - .5
        t += (streak[None, :] if long_v else streak[:, None]) * 1.1
        for _ in range(max(1, w * h // 170)):                     # pits
            px, py = rng.integers(0, w), rng.integers(0, h); t[py, px] -= 2.2
            if py + 1 < h: t[py + 1, px] += .8
        if min(w, h) >= 6: t[edge == 0] -= 1.0; t[(edge == 1) & (y <= 1)] += .8
        elif min(w, h) >= 3: t[edge == 0] -= .5
        if mat == 'mask' and min(w, h) >= 12 and face == 'front':   # worn, carved bands following the plate's edge
            t[(edge == 4)] -= 1.7; t[(edge == 5)] += .7
            if min(w, h) >= 24: t[(edge == 9)] -= 1.4; t[(edge == 10)] += .6
        n = cracks * max(1, w * h // 260) if mat == 'mask' and min(w, h) >= 8 else 0
        for _ in range(n):                                       # broken plate: glowing cracks
            px, py = rng.integers(0, w), rng.integers(0, h); a = rng.random() * 6.28
            for _ in range(int(max(w, h) * .7)):
                if 0 <= int(px) < w and 0 <= int(py) < h: t[int(py), int(px)] = -100
                a += (rng.random() - .5) * 1.3; px += math.cos(a); py += math.sin(a)
    elif mat in ('brass', 'iron', 'blued', 'verd', 'gunmetal', 'bronzed'):
        if min(w, h) >= 3: t[edge == 0] += .9; t[(y == h - 1) | (x == w - 1)] -= 1.7
        t += ((x + y) % 7 == 0) * .5
        if min(w, h) >= 8:
            for cx, cy in ((2, 2), (w - 3, 2), (2, h - 3), (w - 3, h - 3)): t[cy, cx] = 6; t[min(cy + 1, h - 1), cx] = 1.2
    elif mat == 'wood':
        t += (((x if w >= h else y) % 5) == 0) * -1.8 + (rng.random(h if w >= h else w)[(y if w >= h else x)] - .5) * 1.2
    elif mat in EMISSIVE:
        cx, cy = (w - 1) / 2, (h - 1) / 2; r = np.hypot((x - cx) / max(cx, 1), (y - cy) / max(cy, 1))
        t = (6.4 - 4.2 * r if max(w, h) > 1 else 3.2 + 0 * r) + (rng.random((h, w)) - .5) * .8
    return t
