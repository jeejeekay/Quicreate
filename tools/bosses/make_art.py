"""Block and item textures. Run: python3 tools/make_art.py"""
import os, math
import numpy as np
from PIL import Image
from modelkit import RAMPS, smooth_noise
A = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/quicreate/textures')
STONE = np.array([[int(c[i:i+2], 16) for i in (1, 3, 5)] for c in ('#1c1720', '#2b2329', '#3b3034', '#4b3e3f', '#5c4d49', '#6f5e55', '#857264')], float)
DUST = np.array([[int(c[i:i+2], 16) for i in (1, 3, 5)] for c in ('#6b5a58', '#83706a', '#9a867a', '#b09c8a', '#c4b29c', '#d7c8b0', '#e8dcc6')], float)
R = dict(RAMPS, stone=STONE, dust=DUST)
Y, X = np.mgrid[0:16, 0:16]


def wrap_noise(seed, cell):   # tiles
    g = np.random.default_rng(seed).random((16 // cell, 16 // cell)); n = 16 // cell
    yi, xi, fy, fx = Y // cell, X // cell, (Y % cell) / cell, (X % cell) / cell
    a = g[yi, xi] * (1 - fx) + g[yi, (xi + 1) % n] * fx; b = g[(yi + 1) % n, xi] * (1 - fx) + g[(yi + 1) % n, (xi + 1) % n] * fx
    return a * (1 - fy) + b * fy


def save(kind, name, ramp, tone, alpha=None):
    r = R[ramp] if isinstance(ramp, str) else ramp
    rgb = r[np.clip(np.round(tone), 0, len(r) - 1).astype(int)].astype(np.uint8)
    a = np.full((*tone.shape, 1), 255, np.uint8) if alpha is None else (alpha[..., None] * 255).astype(np.uint8)
    os.makedirs(f'{A}/{kind}', exist_ok=True); Image.fromarray(np.concatenate([rgb, a], 2)).save(f'{A}/{kind}/{name}.png')


def rock(seed): return 2.2 + (wrap_noise(seed, 4) - .5) * 3 + (wrap_noise(seed + 9, 8) - .5) * 1.6 + (np.random.default_rng(seed).random((16, 16)) - .5) * .9


def bricks(seed):
    t = rock(seed) + .8; row = Y // 8; off = (X + row * 8) % 16
    t[(Y % 8 == 7) | (off == 15)] = .2; t[(Y % 8 == 0) & (off != 15)] += 1.3; t[(Y % 8 == 6) & (off != 15)] -= .8
    return t


def blocks():
    # bone gate: bars
    g = 4 + (np.random.default_rng(9).random((16, 16)) - .5) * 1.2; m = ((X % 5 >= 1) & (X % 5 <= 3)) | (Y % 8 == 3) | (Y % 8 == 4); m &= X < 15
    g[(X % 5 == 3)] -= 2; g[(X % 5 == 1)] += 1.4; g[(Y % 8 == 4)] -= 1.6; save('block', 'bone_gate', 'bone', g, m)


def particle_art():
    # streak particle: a chunk of light with a short tail in two flat steps, tinted in code
    os.makedirs(f'{A}/particle', exist_ok=True)
    rows = ['........', '....####', '..++####', '--++####', '--++####', '..++####', '....####', '........']
    Image.fromarray(np.array([[(0, 0, 0, 0) if c == '.' else (*[{'-': 120, '+': 190, '#': 255}[c]] * 3, 255) for c in r] for r in rows], np.uint8)).save(f'{A}/particle/streak.png')
    looks(); white()
    # dizzy: the star that goes round a stunned head
    dizzy()
    # mote: a plain square
    Image.fromarray(np.full((8, 8, 4), 255, np.uint8)).save(f'{A}/particle/mote.png')


LOOKS = {
    'ember': '..##....|.#oo#...|.#oo##..|##oooo#.|#oowwo#.|#oowwo#.|.#oooo#.|..####..',
    'flame': '...#....|...##...|..#o#...|..#oo#..|.#owo##.|.#owwo#.|.#owwo#.|..####..',
    'puff': '..###...|.#ooo##.|#ooooo##|#oowoo##|##ooooo#|.##oooo#|..#####.|........',
    'drop': '...#....|...##...|..#o#...|..#oo#..|.#woo#..|.#wooo#.|.#oooo#.|..####..',
    'grain': '........|..##....|.#oo##..|.#ooo##.|.##ooo#.|..#####.|........|........',
    'shard': '....##..|...#o#..|..#wo#..|..#wo#..|.#woo#..|.#woo#..|.#oo#...|..##....',
    'star': '...oo...|...oo...|..owwo..|oowwwwoo|oowwwwoo|..owwo..|...oo...|...oo...',
    'wisp': '..###...|.#...##.|.....#o#|...##oo#|..#ooo#.|.#ooo#..|.#oo#...|..##....',
    'bolt': '....ooo.|...ow#..|..ow#...|.owwwo..|..#ow#..|...ow#..|..oo....|.oo.....'}


def looks():
    """Mote.look: eight by eight, three flat shades, tinted in code."""
    for n, d in LOOKS.items():
        Image.fromarray(np.array([[(0, 0, 0, 0) if c == '.' else (*[{'#': 118, 'o': 196, 'w': 255}[c]] * 3, 255) for c in r] for r in d.split('|')], np.uint8)).save(f'{A}/particle/{n}.png')


def white():
    Image.new('RGBA', (8, 8), (255, 255, 255, 255)).save(f'{A}/entity/white.png')


def dizzy(kind='chubby'):
    from PIL import ImageDraw
    pts = lambda k, R0, r0, cx=8, cy=8.3: [(cx + math.cos(math.radians(-90 + i*180/k))*(r0 if i % 2 else R0), cy + math.sin(math.radians(-90 + i*180/k))*(r0 if i % 2 else R0)) for i in range(k*2)]
    im = Image.new('L', (128, 128)); ImageDraw.Draw(im).polygon([(x*8, y*8) for x, y in pts(*{'classic': (5, 6.9, 3.0), 'chubby': (5, 7.2, 4.1), 'sparkle': (4, 7.4, 2.0)}[kind])], fill=255)
    m = np.asarray(im.resize((16, 16), Image.BOX)) > 127; o = m.copy(); o[1:] |= m[:-1]; o[:-1] |= m[1:]; o[:, 1:] |= m[:, :-1]; o[:, :-1] |= m[:, 1:]
    rgb = np.zeros((16, 16, 3), np.uint8); rgb[:] = (58, 28, 8); d = (X + Y*1.3) / 2.3; rgb[m] = (255, 198, 46); rgb[m & (d > 9.3)] = (224, 138, 20); rgb[m & (d < 6.4)] = (255, 231, 119); rgb[5:7, (5 if kind == 'chubby' else 6):8] = (255, 251, 224)
    if kind == 'chubby': rgb[7, 5] = (255, 251, 224)
    Image.fromarray(np.dstack([rgb, (o*255).astype(np.uint8)])).save(f'{A}/particle/dizzy.png')


def warren_art():
    # a rat's nest: straw every which way, sculk growing through it; with an echo inside it lights up between the straws
    rng = np.random.default_rng(71); t = 1.6 + (wrap_noise(72, 4) - .5) * 1.6; straw = np.zeros((16, 16))
    for k in range(26):
        x, y, a = rng.random() * 16, rng.random() * 16, rng.choice([.3, -.5, 1.1, 2.6]) + rng.random() * .3; c = 3 + rng.random() * 2.6
        for i in range(rng.integers(4, 9)): straw[int(y) % 16, int(x) % 16] = c - (i % 3 == 2) * .8; x += math.cos(a); y += math.sin(a)
    sculk = wrap_noise(74, 4) + wrap_noise(75, 8) * .6 > 1.02
    for name, lit in (('rat_hoard', False), ('rat_hoard_echo', True)):
        base = RAMPS['echo'][np.clip(np.round(2.2 + wrap_noise(76, 4) * 4), 0, 6).astype(int)] if lit else RAMPS['sculk'][np.clip(np.round(t), 0, 6).astype(int)]
        rgb = np.where((straw > 0)[..., None], RAMPS['wood'][np.clip(np.round(straw), 0, 6).astype(int)] * [1.1, 1.06, .9], base)
        rgb = np.where((sculk & (straw < 4.4))[..., None], RAMPS['sculk'][np.clip(np.round(t + .6), 0, 6).astype(int)], rgb)
        Image.fromarray(np.clip(rgb, 0, 255).astype(np.uint8)).save(f'{A}/block/{name}.png')
    S = {str(i): ('mask', i) for i in range(7)}; E = {c: ('echo', i) for i, c in enumerate('abcdefg')}; P = {c: ('sculk', i) for i, c in enumerate('hijklmn')}
    item('echo_tooth', ['.............66.', '............6541', '...........65431', '..........65431.', '.........65421..', '........654310..', '.......65431....', '......6e4321....', '..j..6d431......', '..ki.5431.......', '...kjhl1.......',
        '...hkeli........', '..ijhkji........', '.hij...ki.......', '.ih......i......', '..h.............'], {**S, **E, **P})


def later_art():
    r = np.hypot(X - 7.5, Y - 7.5); n = wrap_noise(91, 4)
    t = 2.6 + (wrap_noise(92, 4) - .5) * 2.2 + (np.random.default_rng(93).random((16, 16)) - .5) * .8; ring = np.abs((r * 1.1) % 3 - 1.5) < .4; t[ring] -= 1.2
    # trophies and the bottle: a piece of the boss itself, seen small
    import bestiary as B
    from modelkit import Model, Part
    for name, model in (('toxolotl_gland', 'toxolotl'), ('twin_poles', 'ferrox_azur'), ('tide_shell', 'driftback'), ('deck_gun', 'wreckhermit'), ('moon_pearl', 'moonshear'), ('crescent', 'crescent_ray')):
        piece = 'charm'; yaw, pitch, zoom, c, turn = B.CHARMS[model]
        m = getattr(B, model)(); m.pack(); tex, _ = m.paint(); keep = [p for p in m.root.kids if p.name == piece]; m.root.kids = keep; keep[0].rot = (0, turn, 0) if pitch > 60 else keep[0].rot
        k = (255, 0, 255); im = np.asarray(m.render(tex, yaw, pitch, zoom, (16, 16), center=c, bg=k)).astype(int); a = ~((im == k).all(2))
        rgb = np.where(a[..., None], np.clip(im * 1.08, 0, 255), 0); edge = a & ~(np.roll(a, 1, 0) & np.roll(a, -1, 0) & np.roll(a, 1, 1) & np.roll(a, -1, 1)); rgb[edge] = rgb[edge] * .62
        Image.fromarray(np.dstack([rgb, a * 255]).astype(np.uint8)).save(f'{A}/item/{name}.png')
    D = {str(i): ('dustwing', i) for i in range(7)}; N = {c: ('moonlit', i) for i, c in enumerate('abcdefg')}; V = {c: ('ivory', i) for i, c in enumerate('hijklmn')}; W = {c: ('straw', i) for i, c in enumerate('opqrstu')}; U = {c: ('sun', i) for i, c in enumerate('ABCDEFG')}; I = {c: ('ice', i) for i, c in enumerate('HIJKLMN')}; O = {c: ('storm', i) for i, c in enumerate('PQRSTUV')}
    G = {'g': ('ice', 5), 'h': ('ice', 3), 'i': ('ice', 6), 'w': ('wood', 4), 'v': ('wood', 2)}; S = {str(i): ('storm', i) for i in range(7)}
    E = {c: ('velvet', i) for i, c in enumerate('abcdefg')}; M = {str(i): ('membrane', i) for i in range(7)}
    N = {str(i): ('feeler', i) for i in range(7)}; O = {c: ('nose', i + 1) for i, c in enumerate('abcdef')}; O['B'] = ('dark', 0)
    item('star_nose', ['................', '......66.6......', '...5..45.5.65...', '..565.34.4.54...', '...454.3344.....', '.....3cddc34.65.', '.6543cdeedc3454.', '..543dBeeBdc3...', '....3dBeeBdc3456', '.5543cdeedc33443', '56443.cddc334...', '.....43333.454..', '....54.4.43..6..', '...654.5..54....', '....6..65..65...', '................'], {**N, **O})
    F = {c: ('foil', i) for i, c in enumerate('abcdefg')}; H = {c: ('hull', i) for i, c in enumerate('hijklmn')}; C = {str(i): ('signal', i) for i in range(7)}


def horn_art():
    # one brow horn, hollowed, bound with a string of amber
    S = {str(i): ('mask', i) for i in range(7)}; G = {c: ('amber', i) for i, c in enumerate('abcdefg')}; B = {c: ('bone', i) for i, c in enumerate('hijklmn')}; K = {'z': ('dark', 0), 'y': ('dark', 1)}
    item('herd_horn', ['................', '.1..............', '.42.............', '.542............', '..643...........', '..6542..........', '...6543.........', '...65432........', '....eg432.......', '....cegd21..nn..', '.....bcdfd.nyzm.', '......4bcennyzzm',
        '......23454nzzzl', '.......1233mzzyk', '.........11lmyk.', '...........kjj..'], {**S, **G, **B, **K})


def item(name, rows, pal):
    im = np.zeros((16, 16, 4), np.uint8)
    for y, row in enumerate(rows):
        for x, ch in enumerate(row.ljust(16)[:16]):
            if ch != ' ' and ch != '.':
                ramp, i = pal[ch]; im[y, x] = (*R[ramp][i].astype(int), 255)
    os.makedirs(f'{A}/item', exist_ok=True); Image.fromarray(im).save(f'{A}/item/{name}.png')


if __name__ == '__main__':
    blocks(); particle_art(); warren_art(); horn_art(); later_art()
    import glob
    fs = sorted(glob.glob(f'{A}/block/*.png')) + sorted(glob.glob(f'{A}/item/*.png'))
    s = Image.new('RGB', (8 * 136, ((len(fs) + 7) // 8) * 136), (70, 70, 80))
    for i, f in enumerate(fs):
        t = Image.open(f).convert('RGBA').resize((128, 128), 0); s.paste(t, (i % 8 * 136 + 4, i // 8 * 136 + 4), t)
    s.save(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'preview/blocks_items.png'))
