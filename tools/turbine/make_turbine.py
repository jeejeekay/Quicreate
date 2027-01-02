"""Rocket Turbine: draws the model (obj) and its textures. Run it from anywhere; it writes into src/main/resources.

Pixels: x and y from -8 to 8, z from 0 (front, the shaft) to 48 (back, the heat pipe's plate). Every face gets its own painted
piece of the picture, as big as it is on the block, with a light upper and a dark lower edge. Nothing is tiled, so there are no stray bands.
The pipe's mouth, the heat pipe's socket and the shaft are Create's and New Age's own pictures, used by name only.
"""
import math, os, sys
import numpy as np
from PIL import Image

RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets', 'quicreate')
RED = ['411818', '5b2525', '733030', '8f3e3e', 'b55151', 'd06060']         # from the calorite machine casing
STEEL = ['2b2a2e', '4a494b', '6b686a', '7d7a7c', '949193', 'b0adae']
DARK = ['1f1e22', '29282c', '323135', '3a393d', '454448', '504f53']
BRASS = ['7a5a28', '9a7234', 'b98a3c', 'cfa246', 'e0b957', 'f2d274']
COPPER = ['7a382b', '8f4534', 'b0543b', 'c56549', 'd97a5c', 'e98a6e']
ZINC = ['3f4a40', '5f6651', '7c8a76', '93a48c', 'a9b79f', 'b6d6bd']
STURDY = ['17191c', '23262b', '2c3135', '353b3e', '4c5456', '606a6b']     # Create's train casing, "Sturdy Casing" here
MAT = dict(red=RED, steel=STEEL, dark=DARK, brass=BRASS, copper=COPPER, zinc=ZINC, sturdy=STURDY)
BELL = ['6b686a', '8a5a3a', 'a1704a', '9a6f62', '7d6580', '5f6690', '56708f']     # steel that has been hot
OFF = ['3a393d', '36353a', '323135', '2f2e32', '2b2a2e', '27262a']
FUEL = ['fff0a0', 'ffd45a', 'ffae3a', 'f07a30', 'd0502a', '8a3424']
CRYO = ['f4fdff', 'bdeaff', '7cc8ff', '4a98f0', '3a62b0', '2c3c70']
rgb = lambda c: [int(c[i:i + 2], 16) for i in (0, 2, 4)]


def panel(w, h, mat):
    """one face: plain, lit from above, dark below; narrow ones keep a single colour"""
    p = [rgb(c) for c in MAT[mat]]
    a = np.zeros((h, w, 3)); a[:] = p[3]
    if h >= 2: a[0] = p[4]; a[-1] = p[2]
    if h >= 4 and w >= 4:
        a[:, 0] = p[4]; a[:, -1] = p[2]; a[0] = p[4]; a[-1] = p[1]; a[0, -1] = p[3]; a[-1, 0] = p[2]
    elif w >= 2 and h < 2: a[:, 0] = p[4]
    return a


def grade(w, h, cols):
    a = np.zeros((h, w, 3))
    for y in range(h): a[y] = rgb(cols[min(len(cols) - 1, int((y + .5) / h * len(cols)))])
    return a


class Mesh:
    def __init__(s): s.q = []                                                 # corners, w, h, what it is painted with, which part

    def face(s, v, mat, part='body', size=None):
        v = np.array(v, float)
        w = size[0] if size else max(np.linalg.norm(v[1] - v[0]), np.linalg.norm(v[2] - v[3])); h = size[1] if size else np.linalg.norm((v[3] + v[2] - v[0] - v[1]) / 2)
        s.q.append((v, max(1, round(w)), max(1, round(h)), mat, part))

    def box(s, a, b, mat, part='body', rot=0, skip='', ends=None):
        """corners are given top left, top right, bottom right, bottom left"""
        c, n = math.cos(math.radians(rot)), math.sin(math.radians(rot)); (x0, y0, z0), (x1, y1, z1) = a, b
        f = lambda *p: (p[0] * c - p[1] * n, p[0] * n + p[1] * c, p[2])
        F = {'w': [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)], 'e': [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)],
             'u': [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)], 'd': [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)],
             's': [(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)], 'n': [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)]}
        for k, p in F.items():
            if k not in skip: s.face([f(*i) for i in p], (ends or mat) if k in 'sn' else mat, part)

    def tube(s, z0, r0, z1, r1, mat, n=8, part='body', at=(0, 0), inner=False, gaps=()):
        k = 1 / math.cos(math.pi / n)
        for i in range(n):
            if i in gaps: continue
            a, b = [2 * math.pi * (i + .5 + j) / n for j in (0, 1)]
            P = lambda r, w, z: (at[0] + r * k * math.cos(w), at[1] + r * k * math.sin(w), z)
            p = [P(r0, b, z0), P(r0, a, z0), P(r1, a, z1), P(r1, b, z1)]
            s.face([p[1], p[0], p[3], p[2]] if inner else p, mat, part)

    def disc(s, z, r0, r1, mat, n=8, part='body', at=(0, 0), back=False):
        k = 1 / math.cos(math.pi / n)
        for i in range(n):
            a, b = [2 * math.pi * (i + .5 + j) / n for j in (0, 1)]
            P = lambda r, w: (at[0] + r * k * math.cos(w), at[1] + r * k * math.sin(w), z)
            p = [P(r1, b), P(r1, a), P(r0, a), P(r0, b)]
            s.face([p[1], p[0], p[3], p[2]] if back else p, mat, part)

    def ring(s, z0, z1, r0, r1, mat, n=8, part='body', at=(0, 0)):
        s.tube(z0, r1, z1, r1, mat, n, part, at); s.tube(z0, r0, z1, r0, mat, n, part, at, inner=True)
        s.disc(z0, r0, r1, mat, n, part, at, back=True); s.disc(z1, r0, r1, mat, n, part, at)

    def blades(s, z, r0, r1, n, mat, part, wide=3, pitch=40):
        p = math.radians(pitch)
        for i in range(n):
            a = 2 * math.pi * i / n; r = np.array([math.cos(a), math.sin(a), 0]); u = np.array([-math.sin(a), math.cos(a), 0])
            d = u * math.sin(p) + np.array([0, 0, 1]) * math.cos(p); w = lambda q, k: np.array([0, 0, z]) + r * q + d * k * wide / 2
            v = [w(r1, -1), w(r1, 1), w(r0, .8), w(r0, -.8)]
            s.face(v, mat, part); s.face([v[1], v[0], v[3], v[2]], mat, part)


def frame(m, z, mat, o=7.75, i=5.75, w=1.25):
    """one frame of the cage: two whole pixels wide"""
    m.box((-o, i, z), (o, o, z + w), mat); m.box((-o, -o, z), (o, -i, z + w), mat)
    m.box((-o, -i, z), (-i, i, z + w), mat, skip='ud'); m.box((i, -i, z), (o, i, z + w), mat, skip='ud')


def turbine(cage=('sturdy',) * 4):
    m = Mesh()
    for z in (6, 30):                                                         # feet
        m.box((-7, -8, z - 1.5), (7, -6, z + 1.5), 'dark')
        for x in (-5, 4): m.box((x, -6, z - 1), (x + 1, -4.5, z + 1), 'dark', skip='ud')
    # front: intake, compressor
    m.ring(1.5, 5, 6.6, 7.8, 'brass')
    for a in (45, 135, 225, 315): m.box((-.5, 2.4, 5.2), (.5, 7, 6), 'dark', rot=a, skip='ud')
    m.tube(5, 7.5, 17, 5.6, 'red', gaps=(1,)); m.tube(5, 7.2, 17, 5.3, 'dark', inner=True)
    m.ring(16.5, 18.5, 3, 6.6, 'brass')
    m.box((-2, -2, 0), (2, 2, 30), 'shaft', 'rotor', ends='shaft_end')
    m.blades(3.9, 1.8, 6.4, 10, 'blade', 'rotor', 3.4, 48)
    for z, r in ((7.6, 6.7), (10.8, 6.2), (14, 5.7)): m.tube(z - 1, 2.9, z + 1, 2.9, 'dark', part='rotor'); m.blades(z, 2.6, r, 10, 'blade', 'rotor', 2.1, 38)
    # burners behind the calorite, a gap over the hot middle of each
    for i in range(8):
        a = math.radians(45 * i); at = (4.6 * math.cos(a), 4.6 * math.sin(a))
        m.tube(18.5, 1.3, 21.5, 1.8, 'steel', 6, at=at); m.tube(21.5, 1.55, 25.5, 1.55, 'glow', 6, 'glow', at=at); m.tube(25.5, 1.8, 28.5, 1.3, 'bell', 6, at=at)
    w = 6.9 * math.tan(math.pi / 8)
    for i in range(8):
        a = 45 * (i + 1); open_ = i not in (1, 5)
        for p, q in ([(18.5, 21), (26, 28.5)] if open_ else [(18.5, 28.5)]): m.box((6, -w, p), (6.9, w, q), 'red', rot=a)
    for z in (18.5, 27.3): m.ring(z, z + 1.2, 5.9, 7.3, 'brass')
    # the fuel's way in: Create's pipe docks on top
    m.box((-6, 6, 18), (6, 7, 30), 'red')
    m.box((-5, 7, 19), (5, 8, 29), 'copper', skip='ud'); m.face([(-5, 8, 19), (5, 8, 19), (5, 8, 29), (-5, 8, 29)], 'mouth')
    for x in (-5.8, 4.8):
        for z in (18.2, 28.8): m.box((x, 7, z), (x + 1, 7.7, z + 1), 'brass', skip='d')
    # turbine
    m.ring(28.5, 29.7, 2.6, 7, 'red'); m.ring(32.3, 33.5, 4, 7, 'red')
    for i in range(8): m.box((-.5, 6, 29.7), (.5, 6.9, 32.3), 'red', rot=45 * i, skip='d')
    m.blades(31, 2.4, 5.9, 10, 'wheel', 'wheel', 3.6, -45); m.tube(29.2, 2.6, 32.8, 2.6, 'wheel', part='wheel'); m.disc(32.8, 0.1, 2.6, 'wheel', part='wheel')
    # nozzle
    m.tube(33.5, 5.8, 35, 3.4, 'bell'); m.tube(35, 3.4, 37.6, 4.9, 'bell'); m.tube(35, 3.1, 37.6, 4.6, 'glow', part='glow', inner=True); m.disc(37.6, 4.6, 4.9, 'dark')
    # the cage, its rods, the heat pipe's plate
    for k in range(4): frame(m, 33.25 + 2.5 * k, cage[k])
    for a in (-6.75, 6.75):
        for b in (-6.75, 6.75): m.box((a - .6, b - .6, 32.6), (a + .6, b + .6, 45), 'brass')
    m.box((-8, -8, 45), (8, 8, 48), 'zinc', skip='s'); m.face([(-8, 8, 48), (8, 8, 48), (8, -8, 48), (-8, -8, 48)], 'socket')
    return m


# what is not ours: picture, and the corner and size in it (of its width)
FOREIGN = {'mouth': ('create:block/pipes', 22 / 32, 22 / 32, 10 / 32, 10 / 32), 'socket': ('create_new_age:block/encased_heat_pipe_top', 0, 0, 1, 1),
           'shaft': ('create:block/axis', 6 / 16, 0, 4 / 16, 1), 'shaft_end': ('create:block/axis_top', 6 / 16, 6 / 16, 4 / 16, 4 / 16)}
GLOWS = ('glow', 'wheel')


def paint(mat, w, h, heat):
    if mat in MAT: return panel(w, h, mat)
    if mat == 'bell': return grade(w, h, BELL[1:] if h > 2 else BELL[1:4])
    if mat == 'blade': return grade(w, h, ['b0adae', '949193', '7d7a7c', '5b595b'])
    return grade(w, h, heat if h > 2 else heat[1:4])


def atlas(m, glowing, heat=None, size=128):
    """packs the painted faces; returns the picture and where each (w, h, mat) lies"""
    want = {(h, w, mat) for _, w, h, mat, _ in m.q if mat not in FOREIGN and (mat in GLOWS) == glowing}
    if not glowing: want |= {(h, w, 'dark') for _, w, h, mat, _ in m.q if mat in GLOWS}                       # the same parts cold, for the item
    want = sorted(want, reverse=True)
    img = np.zeros((size, size, 4), 'uint8'); at = {}; x = y = row = 0
    for h, w, mat in want:
        if x + w > size: x, y, row = 0, y + row, 0
        assert y + h <= size, 'atlas full'
        img[y:y + h, x:x + w, :3] = paint(mat, w, h, heat); img[y:y + h, x:x + w, 3] = 255; at[(w, h, mat)] = (x, y); x += w; row = max(row, h)
    return img, at


def uvs(q, at, size):
    """texture corners of a face, top left first, in parts of the whole picture"""
    _, w, h, mat, _ = q
    if mat in FOREIGN: _, x, y, a, b = FOREIGN[mat]
    else: (px, py) = at[(w, h, mat)]; x, y, a, b = px / size, py / size, w / size, h / size
    e = .02 / size
    return [(x + e, y + e), (x + a - e, y + e), (x + a - e, y + b - e), (x + e, y + b - e)]


def obj(quads, at, size, shift=0):
    out = ['mtllib rocket_turbine.mtl']; n = 0; last = None
    for q in sorted(quads, key=lambda q: q[3] if q[3] in FOREIGN else ''):
        v, mat = q[0], q[3] if q[3] in FOREIGN else 'main'
        nrm = np.cross(v[1] - v[0], v[3] - v[0]); l = np.linalg.norm(nrm)
        if l < 1e-6: nrm = np.cross(v[2] - v[1], v[3] - v[1]); l = np.linalg.norm(nrm)
        nrm = -nrm / l
        if mat != last: out.append('usemtl ' + mat); last = mat
        for p, (a, b) in zip(v, uvs(q, at, size)): out.append('v %.5f %.5f %.5f\nvt %.6f %.6f' % ((p[0] + 8) / 16, (p[1] + 8) / 16, (p[2] - shift) / 16, a, 1 - b))
        out.append('vn %.4f %.4f %.4f' % tuple(nrm)); k = n * 4; n += 1
        out.append('f ' + ' '.join('%d/%d/%d' % (i, i, n) for i in (k + 4, k + 3, k + 2, k + 1)))
    return '\n'.join(out) + '\n'


# ---------------------------------------------------------------------------------------- the flame: sixteen pictures of it, for both fuels
def flame(cols, frame):
    """32 round, 32 along; ragged towards its end"""
    C = [rgb(c) for c in cols]; n = np.random.RandomState(7).rand(32, 48)
    n = (n + np.roll(n, 1, 1) + np.roll(n, -1, 1) * .8 + np.roll(n, 1, 0) * .4) / 3.2; a = np.zeros((32, 32, 4), 'uint8')
    for v in range(32):
        for u in range(32):
            k = n[u, (v - frame * 3) % 48]; h = v / 31
            a[v, u, :3] = C[int(min(6, max(0, h * 6.2 + (k - .5) * 3.4)))]; a[v, u, 3] = 0 if h > .5 and k < (h - .5) * 1.05 + .12 else 255
    return a


OIL = ['fffbe0', 'fff0a0', 'ffd45a', 'ffae3a', 'ff8030', 'e8502a', 'a83a24']
ICE = ['ffffff', 'd8f6ff', 'a0e4ff', '6cc4ff', '4a98f0', '3f74d8', '33509a']


def flames():
    s = np.zeros((128, 256, 4), 'uint8')
    for k, c in enumerate((OIL, ICE)):
        for i in range(16): s[k * 64 + i // 8 * 32:k * 64 + i // 8 * 32 + 32, i % 8 * 32:i % 8 * 32 + 32] = flame(c, i)
    return s


def main():
    import json
    m = turbine(); T = os.path.join(RES, 'textures', 'block'); M = os.path.join(RES, 'models', 'block', 'rocket_turbine')
    os.makedirs(M, exist_ok=True); os.makedirs(os.path.join(RES, 'textures', 'entity'), exist_ok=True)
    img, at = atlas(m, False); Image.fromarray(img).save(os.path.join(T, 'rocket_turbine.png'))
    for name, heat in (('off', OFF), ('fuel', FUEL), ('cryo', CRYO)):
        g, gat = atlas(m, True, heat, 32); Image.fromarray(g).save(os.path.join(T, 'rocket_turbine_%s.png' % name))
    Image.fromarray(flames()).save(os.path.join(RES, 'textures', 'entity', 'turbine_flame.png'))
    w = lambda n, t: open(os.path.join(M, n), 'w', newline='\n').write(t)
    w('rocket_turbine.mtl', ''.join('newmtl %s\nmap_Kd #%s\n' % (k, k) for k in ['main'] + list(FOREIGN)))
    body = [q for q in m.q if q[4] == 'body']
    tex = {'main': 'quicreate:block/rocket_turbine', 'particle': 'quicreate:block/rocket_turbine', **{k: v[0] for k, v in FOREIGN.items()}}
    def model(name, o, t=tex, **more): w(name + '.json', json.dumps({'parent': 'block/block', 'ambientocclusion': False, 'loader': 'forge:obj', 'flip_v': True, 'model': 'quicreate:models/block/rocket_turbine/%s.obj' % o, 'textures': t, **more}, indent=2) + '\n')
    for k, p in enumerate(('front', 'middle', 'back')):
        w(p + '.obj', obj([q for q in body if min(2, int(q[0][:, 2].mean() // 16)) == k], at, 128, 16 * k)); model(p, p)
    w('rotor.obj', obj([q for q in m.q if q[4] == 'rotor'], at, 128)); model('rotor', 'rotor')
    for part in GLOWS:
        w(part + '.obj', obj([q for q in m.q if q[4] == part], gat, 32))
        for h in ('off', 'fuel', 'cryo'): model(part + '_' + h, part, {'main': 'quicreate:block/rocket_turbine_' + h, 'particle': 'quicreate:block/rocket_turbine'})
    # in the hand: all of it in one, cold
    whole = [q for q in m.q if q[3] not in GLOWS]; cold = [(q[0], q[1], q[2], 'dark', q[4]) for q in m.q if q[3] in GLOWS]
    w('item.obj', obj(whole + cold, at, 128, 16))
    d = lambda r, t, s: {'rotation': r, 'translation': t, 'scale': [s] * 3}
    model('item', 'item', display={'gui': d([30, 225, 0], [0, 0, 0], .35), 'ground': d([0, 0, 0], [0, 3, 0], .2), 'fixed': d([0, 90, 0], [0, 0, 0], .33),
        'thirdperson_righthand': d([75, 45, 0], [0, 2.5, 0], .22), 'thirdperson_lefthand': d([75, 45, 0], [0, 2.5, 0], .22),
        'firstperson_righthand': d([0, 45, 0], [0, 0, 0], .2), 'firstperson_lefthand': d([0, 225, 0], [0, 0, 0], .2)})
    print('faces:', len(m.q))


if __name__ == '__main__': main()
