"""Void Heat Pump: paints its band (cold, warm, hot, full) and writes its four models. Casing, slots and the pipe's socket are
Create Utilities' and New Age's own pictures, used by name only."""
import json, os
from PIL import Image
RES = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets', 'quicreate')
ZINC = ['5f6651', '7c8a76', '93a48c', 'a9b79f', 'b6d6bd']
CORE = [['3a1a12', '4a2016', '5c281a', '743626', '8a4630'], ['6a2818', '8c3a22', 'ac4c2c', 'c86238', 'dc7c4c'],
        ['a84022', 'd0502c', 'ec6a40', 'ff8a5c', 'ffb488'], ['d85a28', 'f07a38', 'ffa050', 'ffc878', 'fff0b8']]
rgb = lambda c: tuple(int(c[i:i + 2], 16) for i in (0, 2, 4)) + (255,)


def panel(im, x, y, w, h, p):
    """lit from above, dark below, nothing in between"""
    for j in range(h):
        for i in range(w): im.putpixel((x + i, y + j), rgb(p[4] if j == 0 else p[0] if j == h - 1 else p[3] if i == 0 else p[1] if i == w - 1 else p[2]))


def box(a, b, tex, uv, side, glow=0):
    """a band of 11 by 5 (or its core): long way along z on every side it is on"""
    f = {}
    for d in ('north', 'east', 'south', 'west', 'up', 'down'):
        thin = d in ('north', 'south') or (side in 'xX' and d in ('up', 'down')) or (side in 'yY' and d in ('east', 'west'))
        f[d] = {'uv': [uv[0], uv[1], uv[0] + 1, uv[1] + 1] if thin else uv, 'texture': tex}
        if d in ('up', 'down') and not thin: f[d]['rotation'] = 90
        if glow: f[d]['forge_data'] = {'block_light': glow, 'sky_light': glow}
    return {'from': a, 'to': b, 'faces': f}


def main():
    for k in range(4):
        im = Image.new('RGBA', (16, 16)); panel(im, 0, 0, 11, 5, ZINC); panel(im, 0, 8, 9, 3, CORE[k])
        im.save(os.path.join(RES, 'textures', 'block', 'void_heat_pump_%d.png' % k))
        face = lambda t: {'uv': [0, 0, 16, 16], 'texture': t}
        e = [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {**{d: {**face('#casing'), 'cullface': d} for d in ('north', 'east', 'west', 'up', 'down')}, 'south': {**face('#back'), 'cullface': 'south'}}},
             {'from': [4, 4, -0.5], 'to': [12, 12, 0], 'faces': {'north': {'uv': [8, 0, 16, 8], 'texture': '#socket'}, **{d: {'uv': [8, 0, 16, 1], 'texture': '#socket'} for d in ('east', 'west', 'up', 'down')}}}]
        glow = (0, 7, 12, 15)[k]
        for side, a, b in (('x', [-.4, 5.5, 2.5], [0, 10.5, 13.5]), ('X', [16, 5.5, 2.5], [16.4, 10.5, 13.5]), ('y', [5.5, -.4, 2.5], [10.5, 0, 13.5]), ('Y', [5.5, 16, 2.5], [10.5, 16.4, 13.5])):
            e.append(box(a, b, '#band', [0, 0, 11, 5], side))
            i = 'xy'.index(side.lower()); j = 1 - i; c, d = a[:], b[:]
            if side.isupper(): d[i] += .3
            else: c[i] -= .3
            c[j] += 1; d[j] -= 1; c[2] += 1; d[2] -= 1
            e.append(box(c, d, '#band', [0, 8, 9, 11], side, glow))
        for n, x, y, u in (('freq1', 3.5, 8.5, 4), ('freq2', 8.5, 8.5, 4), ('owner', 6, 3.5, 0)):             # as on the Void Battery
            e.append({'name': n, 'from': [x, y, 15.5], 'to': [x + 4, y + 4, 16.5], 'faces': {'south': {'uv': [u, 0, u + 4, 4], 'texture': '#slots'}, **{d: {'uv': [u, 4, u + 4, 5], 'texture': '#slots'} for d in ('east', 'west', 'up', 'down')}}})
        json.dump({'parent': 'block/block', 'textures': {'casing': 'createutilities:block/void_tank/void_tank_top', 'back': 'createutilities:block/void_casing', 'slots': 'createutilities:block/void_slots',
            'socket': 'create_new_age:block/heat_pipe', 'band': 'quicreate:block/void_heat_pump_%d' % k, 'particle': 'createutilities:block/void_casing'}, 'elements': e},
            open(os.path.join(RES, 'models', 'block', 'void_heat_pump_%d.json' % k), 'w', newline='\n'), indent=1)


if __name__ == '__main__': main()
