"""Draws the sprites of what the bosses leave behind to wear and to fight with. Run it from anywhere; it writes into the mod's textures."""
import math, os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, '../../src/main/resources/assets/quicreate/textures/item')


def rgb(h, a=255):
    return (h >> 16 & 255, h >> 8 & 255, h & 255, a)


def grid(rows, key):
    im = Image.new('RGBA', (len(rows[0]), len(rows)), (0, 0, 0, 0))
    for y, r in enumerate(rows):
        for x, c in enumerate(r):
            if c in key:
                im.putpixel((x, y), rgb(key[c]))
    return im


def outline(im, colour):
    """A dark line round everything, in the shade it is given."""
    w, h = im.size
    out = im.copy()
    for x in range(w):
        for y in range(h):
            if im.getpixel((x, y))[3]:
                continue
            if any(0 <= x + a < w and 0 <= y + b < h and im.getpixel((x + a, y + b))[3] for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                out.putpixel((x, y), rgb(colour))
    return out


def save(im, name):
    im.save(os.path.join(OUT, name + '.png'))


# ---------------------------------------------------------------- the Crescent Ray: wings of night

NIGHT = {'o': 0x10132A, 'a': 0x1C2348, 'b': 0x2B3568, 'c': 0x41508F, 'd': 0x6A7FC4, 'e': 0xAFC3F5, 'f': 0xE9F0FF, 's': 0xFFFFFF, 'v': 0x5A3C86}
save(grid([
    '................',
    '.oo..........oo.',
    'oeo..........oeo',
    'odeo........oedo',
    'ocdo........odco',
    'obceo......oecbo',
    'obcdo......odcbo',
    'oabceoo..ooecbao',
    'oabscdeooedcbbao',
    '.oabccdffdccsbo.',
    '.oavbbcccccbbao.',
    '..oabbsbbbbbao..',
    '...oavbbbsbao...',
    '....ooaaaaoo....',
    '......oooo......',
    '................'], NIGHT), 'crescent_fin')


def wing(chord=13):
    """One flat sheet of it, 32 by 32: the thick middle to the left, the horn out to the right. Front edge night, back edge light."""
    im = Image.new('RGBA', (32, 32), (0, 0, 0, 0))
    ox, oy, r1, r2 = -1.0, 3.0, 28.0, 26.5                         # a big disc, and a smaller one cut out of its upper side
    ix, iy = ox, oy + r1 - chord - r2
    for x in range(32):
        for y in range(32):
            d1, d2 = math.hypot(x - ox, y - oy), math.hypot(x - ix, y - iy)
            if d1 > r1 or d2 < r2:
                continue
            rim, back = d2 - r2, r1 - d1
            c = 'f' if rim < 1.1 else 'e' if rim < 2.3 else 'd' if rim < 3.7 else 'o' if back < 1 else 'a' if back < 3 else 'c' if rim < 6 else 'b'
            if c in 'bc' and (x * 7 + y * 13) % 23 == 3:
                c = 'v'
            im.putpixel((x, y), rgb(NIGHT[c]))
    for x in range(21, 32):                                        # no crumbs at the point
        for y in range(32):
            if im.getpixel((x, y))[3] and sum(1 for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1)) if 0 <= x + a < 32 and 0 <= y + b < 32 and im.getpixel((x + a, y + b))[3]) < 2:
                im.putpixel((x, y), (0, 0, 0, 0))
    for x, y in [(5, 24), (12, 25), (9, 28), (17, 22), (21, 18), (3, 27), (24, 13), (14, 20), (7, 20)]:
        if im.getpixel((x, y)) in (rgb(NIGHT['a']), rgb(NIGHT['b']), rgb(NIGHT['c']), rgb(NIGHT['v'])):
            im.putpixel((x, y), rgb(NIGHT['s']))
    return im


wing().save(os.path.join(OUT, '../entity/crescent_fin.png'))

# ---------------------------------------------------------------- the Dire Mole: a star of a nose

NOSE = {'o': 0x3A1420, 'a': 0x8E3A48, 'b': 0xC4606C, 'c': 0xE88A90, 'd': 0xFFB9B4, 'k': 0x1A1016, 'g': 0xFFB52E, 'h': 0xFFE9A0, 'r': 0xE0561E}
save(grid([
    '......oo..oo....',
    '..oo..ocoodo.oo.',
    '.ocdo.obcoco.odo',
    '..obco.obcbooco.',
    '...oobcoabaobco.',
    '.oooooabcbaabo..',
    'oddcbaakkkkabooo',
    '.ooobakrggrkaboo',
    'ooobbakghhgkbbco',
    'odcbaakrggrkaado',
    '.oooabakkkkaaoo.',
    '...obcaabbaabco.',
    '..obcooacboobcdo',
    '.odcoo.obco.oocd',
    '.odo...ocdo...oo',
    '..o.....oo......'], NOSE), 'star_nose')

# ---------------------------------------------------------------- the Cratershear: an edge of its jaws, and what is made of two

SHEAR = {'o': 0x2B2740, 'a': 0x6E6A8C, 'b': 0xA9A5C4, 'c': 0xD9D6EC, 'd': 0xF7F5FF, 'p': 0xE7B8E0, 'x': 0x2E8FA0, 'y': 0x57D6DE, 'z': 0xB8FBFF, 'w': 0xFFFFFF, 'h': 0x17616E}
save(grid([
    '...........oooo.',
    '.........oozzwwo',
    '.......oozyyzwo.',
    '......ozyxccdo..',
    '.....hzyxcbdo...',
    '....hzyxcbdo....',
    '...hzyoxbcdo....',
    '...hyxocbcpo....',
    '..hzyoobbcdo....',
    '..hyxo.obbcdo...',
    '..hzo..oabcpdo..',
    '...hh...oabbcdo.',
    '.........oaabcdo',
    '..........ooabao',
    '............ooo.',
    '................'], SHEAR), 'shear_edge')


def ring(n, orb, blades=2):
    """Edges bent round into a ring, each running out into a hooked point, and the little moon in the middle."""
    im = Image.new('RGBA', (n, n), (0, 0, 0, 0))
    m, k = (n - 1) / 2, n / 16.0
    for x in range(n):
        for y in range(n):
            dx, dy = x - m, y - m
            d, a = math.hypot(dx, dy) / k, math.atan2(dy, dx)
            t = ((a + 0.75) % (2 * math.pi / blades)) / (2 * math.pi / blades)   # along each edge, from its root to its point
            out = 5.35 + 2.2 * t ** 1.7
            inn = 4.0 + 1.5 * max(0, t - 0.55) / 0.45
            if d > out or d < inn:
                continue
            e, lit = (d - inn) / (out - inn), math.cos(a + 2.3)      # light from the upper left
            steel = 'd' if lit > 0.35 else 'c' if lit > -0.25 else 'b' if lit > -0.75 else 'a'
            c = steel if e < 0.42 else 'x' if e < 0.55 else 'y' if e < 0.8 and t < 0.93 else 'z' if t < 0.93 else 'w'
            im.putpixel((x, y), rgb(SHEAR[c]))
    if orb:
        moon, q = {0: 0xFFFFFF, 1: 0xDDEBFF, 2: 0xB7CDF5, 3: 0x7F96D2}, 2.75 * k
        for x in range(n):
            for y in range(n):
                dx, dy = x - m, y - m
                if math.hypot(dx, dy) > q:
                    continue
                s = (dx + dy) / q / 1.41
                im.putpixel((x, y), rgb(moon[0 if s < -0.35 else 1 if s < 0.2 else 2 if s < 0.6 else 3]))
    return outline(im, SHEAR['o'])


def ghost(im):
    """Where it was: only the line round it."""
    w, h = im.size
    out = Image.new('RGBA', (w, h), (0, 0, 0, 0))
    for x in range(w):
        for y in range(h):
            if im.getpixel((x, y)) == rgb(SHEAR['o']) and math.hypot(x - (w - 1) / 2, y - (h - 1) / 2) > w * 0.3:
                out.putpixel((x, y), rgb(0x8FB8D8 if (x + y) % 2 else 0x5C7FA8))
    return out


save(ring(16, True), 'moon_chakram')
save(ghost(ring(16, False)), 'moon_chakram_out')
save(ring(16, False), 'moon_chakram_held')
save(ring(24, False), 'moon_chakram_ring')

# ---------------------------------------------------------------- the Toxolotl: one of its streamers

GILL = {'o': 0x14301C, 'a': 0x2C5E34, 'b': 0x4F9448, 'c': 0x86C96A, 'd': 0xC8F5A0, 'g': 0x9CFF3A, 'h': 0xE8FFB8, 'm': 0x3E5A2A}
save(grid([
    '............oo..',
    '..........oohho.',
    '....oo...ocghgo.',
    '...ohgo.obcggo..',
    '...ogcoobbco....',
    '....ocbabcooo...',
    '.oo.oobabbcghoo.',
    'ohgoobaabcoogho.',
    'ogccbbaabo..oo..',
    '.oocbaabbcoo....',
    '...obaaobccgo...',
    '..obaaooocghho..',
    '..oamo...oogo...',
    '.ommao.....o....',
    '.omao...........',
    '..oo............'], GILL), 'streamer_gill')

# ---------------------------------------------------------------- the Dredge: the lens its beam came through

LENS = {'o': 0x17171F, 'a': 0x353A46, 'b': 0x5A6474, 'c': 0x8FA0B4, 'd': 0xC9D6E4, 'r': 0x7A0E12, 's': 0xC8201C, 't': 0xFF5A24, 'u': 0xFFA040, 'v': 0xFFE2A0, 'w': 0xFFFFFF}
save(grid([
    '.....oooooo.....',
    '...oodccccboo...',
    '..odcbbaabbcbo..',
    '.odcaorrrroabao.',
    '.ocaorssssroabo.',
    'odboruusssttoabo',
    'ocbrsuwvsstusrao',
    'ocarsuvvtttusrao',
    'ocarsstttuuusrao',
    'obarsstuuvvusrao',
    'obborttuuvusobao',
    '.obaorssuusoabo.',
    '.oabaorrrroabao.',
    '..oabbaaaabbao..',
    '...ooabbbbaoo...',
    '.....oooooo.....'], LENS), 'ore_laser_lens')

# ---------------------------------------------------------------- the rams: a ring with a pole on either side

POLE = {'o': 0x1C1420, 'r': 0x7E1A22, 's': 0xC0343A, 't': 0xEE7A6E, 'l': 0x1C2E72, 'm': 0x3355BE, 'n': 0x7FA4F0, 'i': 0x8A93A6, 'j': 0xC9D2E2, 'k': 0xF6FAFF, 'g': 0x565E72}
save(grid([
    '................',
    '....oo....oo....',
    '...otso..omno...',
    '...ossooooomlo..',
    '...orsojkjolmo..',
    '....oogjjigoo...',
    '....osogigomo...',
    '...osso.oo.ommo.',
    '..otso......omno',
    '..osro......olmo',
    '..osro......olmo',
    '..orso......omlo',
    '...orso....omlo.',
    '....orroooollo..',
    '.....oorrlloo...',
    '.......oooo.....'], POLE), 'pole_ring')
