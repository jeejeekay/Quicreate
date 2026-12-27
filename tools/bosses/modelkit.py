"""Small model tool: one description of a model gives its UV layout, texture, Java geometry and a preview picture.

Units are Minecraft model pixels: y points DOWN, the ground is y = 24, the front is -z. Rotations are degrees.
"""
import math, random, zlib
import numpy as np
from PIL import Image

RAMPS = {  # dark -> light, hue shifted (shadows cooler, lights toward cream)
    'catalyst': ['#51635c', '#83917f', '#b3b89c', '#d6d4b6', '#eae6cb', '#f7f4e2', '#ffffff'],      # the pale crust of a sculk catalyst
    'bone':  ['#2b2230', '#4a3b44', '#6f5a58', '#96806f', '#b9a689', '#d6c8a6', '#ece3c6'],
    'mask':  ['#33262f', '#574347', '#806a5f', '#a99379', '#cdbb97', '#e6dab6', '#f8f1d8'],
    'old':   ['#1f1a26', '#362c38', '#51434a', '#6e5d5b', '#8b7970', '#a69584', '#bfb09a'],
    'fbone': ['#2e1b18', '#584139', '#7a6359', '#988978', '#b5ae92', '#cbc3a3', '#e0d7b9'],   # a desert beast's bones, stained and grey
    'fold':  ['#1f1311', '#3f2f29', '#5b443c', '#77615a', '#928374', '#a9a189', '#c2ba9d'],
    'fmask': ['#43322b', '#77625a', '#968877', '#b6ae93', '#d2c7a1', '#e4d9b3', '#f4eccc'],
    'gilt':  ['#38170f', '#642c1f', '#925a30', '#b7883b', '#dab668', '#f0d183', '#ffe89e'],   # old gold, red in the cracks
    'inlay': ['#12122a', '#1e1d37', '#2c2b50', '#3d3b64', '#55527f', '#7672a4', '#a29fc8'],   # blue glass set in it
    'sard':  ['#3e1204', '#762f0a', '#a8430f', '#d4670c', '#e88a12', '#f8ad48', '#ffe0a0'],   # and the stone
    'brass': ['#3a2016', '#643a1c', '#8f5a24', '#b87e31', '#d9a648', '#f0cc6d', '#fdebaa'],
    'iron':  ['#1d1b24', '#312f3a', '#484753', '#62626e', '#7f808a', '#9fa1a6', '#c3c4c4'],
    'wood':  ['#24150f', '#3b2318', '#553422', '#6f472d', '#8a5d3b', '#a3754c', '#ba8e62'],
    'dark':  ['#0b0810', '#120d18', '#181120', '#1e1628', '#251b30', '#2c2138', '#342841'],
    'glow':  ['#8a2f12', '#b84a15', '#e0701d', '#f79a35', '#ffbf5a', '#ffdc8c', '#fff4cf'],
    'blued': ['#0d1018', '#171d2b', '#232d40', '#334057', '#475870', '#64778c', '#8fa1ae'],
    'verd':  ['#12302e', '#1d4a44', '#2c675c', '#438676', '#63a490', '#8dc2aa', '#bfdfc8'],
    'hot':   ['#b03a10', '#dc5f16', '#f88c2c', '#ffb655', '#ffd98a', '#fff0c4', '#fffdf2'],
    'moon':  ['#1c1b28', '#302f3f', '#4a495a', '#696877', '#8b8a95', '#aeadb3', '#d3d1cf'],
    'dusk':  ['#0f0c1b', '#19142d', '#261e40', '#372b59', '#4c3d74', '#665491', '#8874b2'],
    'star':  ['#33217e', '#5239b8', '#7a5fe6', '#a18fff', '#c3c4ff', '#e0ecff', '#ffffff'],
    'rose':  ['#6e1a52', '#a82a74', '#d94c97', '#ff7fb8', '#ffb0d2', '#ffd8e9', '#fff5fa'],
    'gunmetal': ['#0a0c0e', '#13171a', '#1d2327', '#2a333a', '#3a4650', '#50606d', '#71838f'],
    'bronzed':  ['#12161a', '#1d242a', '#2e3942', '#44535f', '#5d6f7d', '#7f929f', '#a9bac3'],   # the same steel, a step lighter
    'ember':    ['#4a0a18', '#7e1226', '#ae1c30', '#e03230', '#f2641e', '#ff9c40', '#ffe2ac'],
    'harbor':   ['#2c363e', '#4a5a66', '#6e808c', '#8ea0aa', '#b0bfc7', '#cfdade', '#f0f5f6'],   # its pale edges
    'wither':   ['#0d0c0f', '#18161a', '#262329', '#37333a', '#4d474c', '#6a6161', '#93877e'],
    'ash':      ['#231f24', '#3b353a', '#585056', '#7a7071', '#9d918c', '#bfb3a7', '#ddd2c2'],
    'fur':      ['#0b0a0f', '#14131a', '#1f1d26', '#2c2934', '#3b3745', '#4e4958', '#676170'],
    'cairn':    ['#262a29', '#393f3c', '#505753', '#69716b', '#858d84', '#a3aa9f', '#c3c9bc'],
    'echo':     ['#033a48', '#05626f', '#0a8f9b', '#13bcc6', '#29dfeb', '#8ff6f7', '#e4ffff'],
    'sculk':    ['#04070c', '#07111a', '#0a1c28', '#0d2a37', '#113b49', '#17515e', '#1f6d78'],
    'pelt':     ['#0f0d12', '#1b181e', '#29242b', '#393239', '#4b4348', '#61575a', '#7c7170'],
    'skin':     ['#2f1f29', '#4b3039', '#6b454b', '#8c6060', '#ab7f79', '#c79f94', '#dfc2b2'],
    'amber':    ['#7a2c0a', '#a8480f', '#d9701a', '#f79a35', '#ffbf5a', '#ffdf96', '#fff6da'],
    'soul':     ['#0c4650', '#127079', '#1da2a2', '#41cec3', '#86ead9', '#c6f8eb', '#f2fffb'],
    'strata':   ['#3a1a18', '#5e2a20', '#86402a', '#ad5a35', '#cb7645', '#e2975f', '#f3bd88'],   # canyon rock, red
    'cream':    ['#4a3026', '#745040', '#a07a5c', '#c69f78', '#dfc096', '#f0dab4', '#fbeed3'],   # its pale bands
    'quill':    ['#14161f', '#252a38', '#3b4356', '#566178', '#76829a', '#9ba6ba', '#c6cdd8'],   # a heron's slate
    'chalk':    ['#3a3a4c', '#5d5e74', '#85879c', '#adb0c0', '#ced1da', '#e6e8ec', '#fafbfa'],   # pale down
    'dustwing': ['#232338', '#3a3a5a', '#59597f', '#7d7da3', '#a3a4c4', '#c8cae0', '#eceef8'],
    'night':    ['#070919', '#0c1029', '#141b40', '#1e2a5a', '#2c3d78', '#46609f', '#7c98cc'],   # the sky a while after dark
    'nighteye': ['#04050d', '#090c1e', '#111734', '#1f2a56', '#3c5290', '#8fb0ee', '#f4f9ff'],
    'lune':     ['#2f4c55', '#4a737a', '#6f9d9e', '#9ac5bd', '#c3e2d4', '#e1f4e8', '#fafffb'],   # the green of a luna moth, nearly white
    'maria':    ['#5c6a94', '#8593b8', '#aab6d2', '#cad3e6', '#e2e8f4', '#f3f6fc', '#ffffff'],   # the moon, with its seas
    'moonlit':  ['#4356a0', '#6078c8', '#83a0ea', '#abc6fb', '#d0e2ff', '#eaf3ff', '#ffffff'],
    'foil':     ['#3b2408', '#6b4310', '#a06a1a', '#d2962e', '#f0bd4e', '#fbdd86', '#fff4cc'],   # gold foil
    'hull':     ['#15171d', '#272b34', '#3e444f', '#5b626e', '#7f8791', '#a9b0b7', '#d6dadd'],   # white-grey spacecraft skin
    'cell':     ['#050a24', '#0a1440', '#10205e', '#183080', '#2446a6', '#3c66cc', '#86a8f0'],   # solar cells
    'signal':   ['#0a2a7a', '#1848b8', '#2f70f0', '#5e9cff', '#96c2ff', '#cbe2ff', '#ffffff'],
    'straw':    ['#33200f', '#573a1b', '#825a2a', '#ad8240', '#cfa65e', '#e6c786', '#f7e4b6'],
    'storm':    ['#7a3a10', '#b0601c', '#e08c34', '#f6b45c', '#ffd48c', '#ffeabf', '#fffaf0'],
    'velvet':   ['#1a1116', '#2f1f29', '#4a313d', '#694953', '#886066', '#a87f7e', '#c9a59c'],
    'membrane': ['#1c0b14', '#36121f', '#571e2e', '#7c2f3f', '#a14a54', '#c26e70', '#de9b94'],
    'blood':    ['#4a0a1c', '#7e1230', '#b8264a', '#e4506c', '#f98a98', '#ffc0c4', '#fff0ee'],
    'moss':     ['#141c10', '#24331a', '#3a4f25', '#557035', '#75924a', '#9cb56a', '#c8d89a'],
    'cap':      ['#4a1410', '#7a2416', '#ae3c1e', '#da5c2c', '#f28444', '#fdb273', '#ffdfb4'],
    'gill':     ['#8a3c0c', '#c4600f', '#f08a20', '#ffb03a', '#ffcf6e', '#ffe7a8', '#fffbe6'],
    'hide':     ['#1e1612', '#34261e', '#50392b', '#70513b', '#92704f', '#b4936c', '#d6ba92'],
    'hornwood': ['#1a100c', '#2e1c14', '#472d1e', '#64422b', '#83593a', '#a5764e', '#c89a6c'],   # antler and hoof
    'slime':    ['#0a100d', '#14201a', '#21332a', '#32493a', '#48624c', '#658062', '#8fa87e'],
    'moss':     ['#1c3a22', '#2c5a2e', '#45803a', '#68a84a', '#93cc66', '#c0e898', '#c0e898'],
    'toxic':    ['#2c7a08', '#4ea80e', '#7ad61c', '#9cff3a', '#c2ff78', '#e2ffb4', '#fbfff0'],
    'obsidian': ['#07060b', '#100e18', '#1c1927', '#2a2738', '#3d394d', '#5a5568', '#8a8596'],   # black glass
    'plating':  ['#1a1c26', '#333744', '#565c6a', '#828998', '#b0b7c2', '#d8dde4', '#fafcff'],   # mirror platinum
    'sun':      ['#a85a08', '#dc8a14', '#ffb830', '#ffd860', '#ffec9a', '#fff8d0', '#ffffff'],
    'ferro':    ['#1c080c', '#360f16', '#58191f', '#80262a', '#a63a3a', '#c86258', '#e6a08f'],
    'filing':   ['#16171d', '#272a33', '#3a3e4a', '#525765', '#6e7482', '#9096a2', '#bbc0c8'],   # a fleece of iron filings
    'azur':     ['#080e26', '#0f1c42', '#183066', '#24488c', '#3c68b0', '#6694d0', '#a4c6ec'],
    'poleN':    ['#8a1010', '#c42020', '#f83c34', '#ff6c58', '#ff9c88', '#ffcfc2', '#fff4f0'],
    'poleS':    ['#0c3aa0', '#1a5ad8', '#3484ff', '#66a8ff', '#9ccaff', '#cde4ff', '#f4faff'],
    'basalt':   ['#0c0b0f', '#19181e', '#2a282f', '#3d3a42', '#545058', '#706b71', '#948d90'],
    'slug':     ['#2a1210', '#4a201a', '#703428', '#985040', '#bb7460', '#d69e88', '#eecab6'],
    'forge':    ['#8a1e04', '#c43c08', '#f46a14', '#ff9634', '#ffc060', '#ffe29c', '#fffbe8'],
    'shellrock':['#1c211c', '#323a30', '#4d5746', '#6c7760', '#8e987c', '#b2b99c', '#d8dcc0'],
    'turtle':   ['#101f1a', '#1c362c', '#2d5342', '#44755a', '#669876', '#92ba96', '#c4dcc0'],
    'snapper':  ['#313639', '#464c4f', '#5f6669', '#7b8383', '#9ca5a0', '#bcc5bb', '#e1ead8'],   # an old grey turtle
    'tarn':     ['#3e4934', '#4e5a41', '#62724f', '#7b8b60', '#96a775', '#b3c491', '#d1e0b0'],   # what grows on it
    'beakhorn': ['#544f40', '#6f6a5a', '#938d78', '#b5ae95', '#d0c9b0', '#e4dec8', '#f3efdf'],
    'sand':     ['#5a4630', '#806644', '#a68a5e', '#c6ab7a', '#dfc898', '#efdfb8', '#fbf4dc'],
    'grass':    ['#16290f', '#264418', '#3a6422', '#54862f', '#74a843', '#9cc864', '#cbe594'],
    'oldwine':  ['#1a0b10', '#33131c', '#54202a', '#77343a', '#9a5450', '#bd8474', '#e2bda4'],   # an old shell, rubbed pale at every edge
    'shieldsteel': ['#0e131d', '#1b2536', '#2d3c54', '#455875', '#657a96', '#92a5ba', '#cfdae4'],   # blued
    'flesh':    ['#2a1630', '#4c2a50', '#74456f', '#9c658b', '#c08ca6', '#dcb8c4', '#f6e4e6'],
    'greystone': ['#1c1a19', '#33302e', '#4e4a46', '#6d6862', '#8e8981', '#b1aca3', '#d9d5cc'],
    'chitin':   ['#2c0d0c', '#521a14', '#80301e', '#ad4c2a', '#d06f3e', '#e89c66', '#f8cda0'],
    'plank':    ['#1a120e', '#2e2019', '#473226', '#634836', '#806149', '#9f7f62', '#c0a284'],
    'sail':     ['#4a4238', '#6e6454', '#938873', '#b6ab93', '#d3c9b0', '#e8e0ca', '#f9f4e4'],
    'lantern':  ['#0e5a48', '#1a8a6a', '#30b88c', '#58e0b0', '#96f4d0', '#ccfce8', '#f6fffb'],
    'wool':     ['#1c100e', '#321e18', '#4c3024', '#6a4632', '#8a6044', '#a9805e', '#c9a582'],
    'ivory':    ['#4c3f34', '#776653', '#a28f74', '#c6b495', '#dfd1b2', '#f0e6cd', '#fcf8ea'],
    'brine':    ['#17586e', '#1f7186', '#2b8a9f', '#3da3b6', '#56bccb', '#78d2dc', '#a4e6ea'],
    'spume':    ['#a9dbe4', '#c4eaef', '#d9f4f6', '#e9fafb', '#f4fdfe', '#fbffff', '#ffffff'],
    'ice':      ['#2a5a80', '#4480a8', '#68a6c8', '#92c8e0', '#bae2f0', '#dcf3fa', '#fafeff'],
    'frost':    ['#5a9cc8', '#80bce0', '#a6d6f0', '#c8e9f9', '#e0f5fd', '#f2fbff', '#ffffff'],
    'eggshell': ['#3a3350', '#5a4f74', '#7d6f98', '#a596b8', '#cdbfd4', '#e6dce6', '#faf4f6'],
    'diamond':  ['#0e5a5c', '#1a8f92', '#35c0c0', '#62e0da', '#9bf2ea', '#cffbf6', '#ffffff'],
    'amethyst': ['#38235c', '#523487', '#7349b0', '#9a6ad8', '#bd8ff2', '#dcb6fb', '#ffe2f6'],   # the colours of the game's own
    'scarlet':  ['#4a0a10', '#7a141a', '#ac2426', '#d43c34', '#ee6452', '#fb9a84', '#ffd4c6'],
    'azure':    ['#0c1a56', '#14307e', '#2050ae', '#3474d8', '#5c9cf0', '#94c4fb', '#d4eaff'],
    'geode':    ['#0e0b16', '#1a1528', '#29213f', '#3c305a', '#524478', '#6d5d98', '#9384bc'],   # rock gone violet round a crystal
    'mole':     ['#070607', '#0e0c0d', '#171415', '#221d1e', '#302929', '#423837', '#5c4e4b'],   # black as the robes of those who pray to it
    'paw':      ['#3a1420', '#5e2432', '#873c48', '#ae5a60', '#cc7d7c', '#e2a49c', '#f3cbbd'],   # bare skin
    'tentacle': ['#4a1526', '#7a2a3c', '#a84a56', '#cf7274', '#e89c94', '#f6c2b6', '#ffe6da'],
    'pawpad':   ['#4a1c2a', '#743240', '#9e5058', '#c47676', '#e0a09a', '#f2c6bc', '#fbe4da'],
    'spade':    ['#2c2630', '#4a424c', '#6c636c', '#91888c', '#b6adab', '#d8d0c8', '#f5f0e6'],   # horn, worn bright at the edge
    'hem':      ['#3e0604', '#6c0a06', '#9c1108', '#cc1a0a', '#ec3a1e', '#ff7a56', '#ffc4aa'],
    'evileye':  ['#7a0606', '#b80c08', '#e81c0c', '#ff4a26', '#ff8a5c', '#ffd0b0', '#fff6ea'],
    'goldtooth': ['#3c260e', '#64441a', '#8e682c', '#b48c44', '#d2ae66', '#e8cd92', '#f8ebc6'],
    'soil':     ['#241812', '#38271d', '#50392a', '#6a4d39', '#85644c', '#a07e63', '#bd9c80'],
    'mars':     ['#2c1712', '#48271d', '#683b2b', '#87523d', '#a56e54', '#c09075', '#dab69c'],
    'blindeye': ['#8a8fa0', '#a9aebc', '#c6cad4', '#dde0e6', '#eef0f3', '#f8f9fa', '#ffffff'],
    'feeler':   ['#a83a54', '#d05c6c', '#ee8088', '#ffa6a4', '#ffc8c0', '#ffe2da', '#fff6f2'],
    'guano':    ['#2a2018', '#44352a', '#625040', '#837059', '#a59175', '#c5b394', '#e2d5b8'],   # crusted droppings
    'nose':     ['#6a1c34', '#9c3048', '#cc4e62', '#ee7c84', '#ffa8a4', '#ffcfc6', '#fff0ea'],
    'moonlitrock': ['#1f1412', '#38221d', '#57362c', '#7a4f3f', '#9c6c55', '#bd8d72', '#ddb69a'],
    'pearl':    ['#6b6580', '#8f8aa6', '#b0adc6', '#cccbde', '#e2e2ee', '#f2f3f9', '#ffffff'],   # all but white: the game gives it its colours
    'lunar':    ['#50505e', '#74747f', '#9696a2', '#b7b7c2', '#d4d4dc', '#eaeaf0', '#ffffff'],   # the face of the moon, without a colour: the game says whether it is day or night on it
    'blade':    ['#0b0a12', '#15131f', '#221f30', '#343046', '#4d4862', '#726c88', '#a9a3bb'],
    'clear':    ['#5b6b96', '#7d90bb', '#a3b5d8', '#c4d2ea', '#dde7f6', '#f0f6fd', '#ffffff'],
    'gullet':   ['#2a0c1c', '#4e1830', '#7c2a48', '#ac4664', '#d26e84', '#eaa0a8', '#fbd8d6'],
    'spot':     ['#a9b8d8', '#c8d4ec', '#e2eafa', '#f2f6ff', '#fbfdff', '#ffffff', '#ffffff'],
    'starry':   ['#05060f', '#0a0c1e', '#111431', '#1e1f4a', '#3a3472', '#a9b8f0', '#ffffff'],   # the sky at night
    'starlight': ['#7fa8ff', '#9cc0ff', '#b9d5ff', '#d3e6ff', '#e8f3ff', '#f7fbff', '#ffffff'],
    'crust':    ['#1b1e26', '#2b303b', '#414855', '#5c6572', '#7c8691', '#a0a8ae', '#c8ccce'],   # a star crawler's back
    'soft':     ['#0a3550', '#115f80', '#1c93b0', '#3cc4d4', '#76e8e6', '#b8f8f0', '#f2fffc'],   # and its belly
    'eye':   ['#3c1f63', '#57308c', '#7746b5', '#9a66d6', '#bb8cef', '#d9b8ff', '#f3e6ff'],
}
RAMPS = {k: np.array([[int(c[i:i+2], 16) for i in (1, 3, 5)] for c in v], float) for k, v in RAMPS.items()}
EMISSIVE = {'starry', 'starlight', 'soft', 'pearl', 'spot', 'maria', 'evileye', 'diamond', 'amethyst', 'moonlit', 'signal', 'storm', 'blood', 'gill', 'toxic', 'sun', 'poleN', 'poleS', 'forge', 'lantern', 'frost', 'glow', 'eye', 'hot', 'star', 'rose', 'ember', 'soul', 'echo', 'amber', 'sard'}
SHINE = {'amethyst': .3, 'soft': .5, 'pearl': .55, 'maria': .42, 'diamond': .4, 'frost': .35, 'moonlit': .7, 'star': .42, 'rose': .8}      # how much of a glowing material's colour the glow layer adds (the rest: all of it)


class Part:
    def __init__(self, name, parent=None, at=(0, 0, 0), rot=(0, 0, 0)):
        self.name, self.parent, self.at, self.rot, self.cubes, self.kids = name, parent, at, rot, [], []
        if parent: parent.kids.append(self)

    def box(self, x, y, z, w, h, d, mat='bone', style=None):
        self.cubes.append(dict(o=(x, y, z), s=(int(w), int(h), int(d)), mat=mat, style=style))
        return self

    def part(self, name, at=(0, 0, 0), rot=(0, 0, 0)):
        return Part(name, self, at, rot)

    old = False
    def first(self):
        """Painted the way the first ones were (oldpaint)?"""
        return self.old or bool(self.parent and self.parent.first())

    def walk(self):
        yield self
        for k in self.kids: yield from k.walk()


class Model:
    seed = None   # draw it as if it had this name

    def __init__(self, name, size):
        self.name, self.size, self.root = name, size, Part('root')

    def cubes(self):
        for p in self.root.walk():
            for c in p.cubes: yield p, c

    def pack(self):
        W, H = self.size; self.settle()
        items = sorted((c for _, c in self.cubes()), key=lambda c: (-(c['s'][1] + c['s'][2]), -(c['s'][0] + c['s'][2])))
        shelves, y = [], 0
        for c in items:
            w, h, d = c['s']; bw, bh = 2 * (w + d), h + d
            for s in shelves:
                if s[1] >= bh and s[2] + bw <= W:
                    c['uv'] = (s[2], s[0]); s[2] += bw; break
            else:
                while y + bh > H: H *= 2
                shelves.append([y, bh, bw]); c['uv'] = (0, y); y += bh
        self.used = y
        while H > 32 and y <= H // 2: H //= 2
        self.size = (W, H)

    def settle(self):
        """No two faces of a piece may lie in the same plane and look the same way: they would flicker. The later one is made a hair larger."""
        boxes = []
        def rec(p, M, top):
            T = np.eye(4); T[:3, 3] = p.at; r = [math.radians(a) for a in p.rot]; T[:3, :3] = rz(r[2]) @ ry(r[1]) @ rx(r[0]); M = M @ T
            for c in p.cubes: c['grow'] = 0.0; boxes.append((top, M, c))
            for k in p.kids: rec(k, M, top)
        for k in self.root.kids: rec(k, np.eye(4), k.name)
        def planes(M, c):
            o, z, g = np.array(c['o'], float) - c['grow'], np.array(c['s'], float) + 2 * c['grow'], c['grow']; out = []
            for ax in range(3):
                for s in (0, 1):
                    q = []
                    for u in (0, 1):
                        for v in (0, 1): k = [0, 0, 0]; k[ax] = s; k[(ax+1) % 3] = u; k[(ax+2) % 3] = v; q.append((M @ np.append(o + z * k, 1))[:3])
                    n = M[:3, ax] * (1 if s else -1); out.append((n, float(n @ q[0]), np.array(q), M[:3, (ax+1) % 3], M[:3, (ax+2) % 3]))
            return out
        done = {}
        for top, M, c in boxes:
            before = done.setdefault(top, [])
            for _ in range(14):
                mine = planes(M, c); clash = False
                for other in before:
                    for n, d, q, u, v in mine:
                        for n2, d2, q2, u2, v2 in other:
                            if n @ n2 > .9995 and abs(d - d2) < .045 and all(min((q @ a).max(), (q2 @ a).max()) - max((q @ a).min(), (q2 @ a).min()) > .05 for a in (u, v)): clash = True; break
                        if clash: break
                    if clash: break
                if not clash: break
                c['grow'] += .06
            before.append(planes(M, c))

    def faces(self, c):
        w, h, d = c['s']; u, v = c['uv']
        return {'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'minx': (u, v + d, d, h),
                'front': (u + d, v + d, w, h), 'maxx': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}

    # ---- texture
    def paint(self, cracks=0):
        W, H = self.size
        img, glow = np.zeros((H, W, 4), np.uint8), np.zeros((H, W, 4), np.uint8)
        for n, (p, c) in enumerate(self.cubes()):
            for face, (x, y, w, h) in self.faces(c).items():
                if w == 0 or h == 0: continue
                seed = zlib.crc32(f'{self.seed or self.name}/{p.name}/{n}/{face}'.encode())
                if c['style'] in GLASS: img[y:y+h, x:x+w] = GLASS[c['style']](*texels(c, face, w, h), face, zlib.crc32(p.name.encode()) % 97, c); edge = (img[y:y+h, x:x+w, :3] == RAMPS['moss'][4]).all(2) & (c['style'] in ('finleaf', 'streamer')); glow[y:y+h, x:x+w][edge] = (*(RAMPS['moss'][4] * .45).astype(int), 255); continue
                if p.first(): import oldpaint; tone = oldpaint.paint_face(w, h, c['mat'], c['style'], face, seed, cracks); rgb = oldpaint.shade(c['mat'], tone)
                else: tone = paint_face(w, h, c['mat'], c['style'], face, seed, cracks); rgb = shade(c['mat'], tone)
                if c['style'] and c['style'].startswith('cult'): rgb, lit = cult(rgb, w, h, seed, c['style'][5:].split('_'), face); glow[y:y+h, x:x+w][lit] = np.concatenate([rgb[lit], np.full((lit.sum(), 1), 255)], 1)
                if c['style'] == 'patched' and min(w, h) >= 4: rgb, lit = patches(rgb, w, h, seed); glow[y:y+h, x:x+w][lit] = np.concatenate([rgb[lit] * .55, np.full((lit.sum(), 1), 255)], 1)
                if c['style'] == 'stars' and min(w, h) >= 4:
                    rng = np.random.default_rng(seed + 3); lit = np.zeros((h, w), bool); rgb = rgb.copy()
                    for k in range(max(2, w * h // 46)):
                        px, py = int(rng.integers(1, w - 1)), int(rng.integers(1, h - 1)); q = rng.random(); rgb[py, px] = (255, 255, 255) if q < .4 else (170, 198, 255) if q < .85 else (255, 226, 170); lit[py, px] = True
                        if q < .1:
                            for a, b in ((0, 1), (1, 0), (0, -1), (-1, 0)): rgb[py + b, px + a] = (120, 150, 224); lit[py + b, px + a] = True
                    glow[y:y+h, x:x+w][lit] = np.concatenate([rgb[lit], np.full((lit.sum(), 1), 255)], 1)
                img[y:y+h, x:x+w, :3] = rgb; img[y:y+h, x:x+w, 3] = 255
                if c['mat'] in EMISSIVE:
                    glow[y:y+h, x:x+w, :3] = rgb * SHINE.get(c['mat'], 1); glow[y:y+h, x:x+w, 3] = 255
                elif cracks and c['mat'] in ('mask', 'fmask'):
                    hot = tone < -50
                    img[y:y+h, x:x+w][hot] = (247, 154, 53, 255); glow[y:y+h, x:x+w][hot] = (184, 84, 24, 255)
        return Image.fromarray(img), Image.fromarray(glow)

    # ---- java
    def java(self, pkg, cls):
        out = [f'package {pkg};', '', 'import net.minecraft.client.model.geom.PartPose;',
               'import net.minecraft.client.model.geom.builders.*;', '',
               f'/** Written by tools/make_models.py; change the model there, not here. */',
               f'public final class {cls} {{', f'    private {cls}() {{}}', '',
               '    public static LayerDefinition create() {', '        MeshDefinition mesh = new MeshDefinition();',
               '        PartDefinition root = mesh.getRoot();']
        for p in self.root.walk():
            if p.parent is None: continue
            par = 'root' if p.parent.parent is None else 'p_' + p.parent.name
            f = lambda v: f'{v:.4g}F' if '.' in f'{v:.4g}' or 'e' in f'{v:.4g}' else f'{v:.4g}.0F'
            b = 'CubeListBuilder.create()'
            for c in p.cubes:
                b += f"\n                .texOffs({c['uv'][0]}, {c['uv'][1]}).addBox({', '.join(f(v) for v in c['o'] + c['s'])}{f", new CubeDeformation({c['grow']:.2f}F)" if c['grow'] else ''})"
            r = ', '.join(f(math.radians(a)) for a in p.rot); a = ', '.join(f(v) for v in p.at)
            pose = f'PartPose.offsetAndRotation({a}, {r})' if any(p.rot) else f'PartPose.offset({a})'
            lhs = f'PartDefinition p_{p.name} = ' if p.kids else ''
            out.append(f'        {lhs}{par}.addOrReplaceChild("{p.name}", {b}, {pose});')
        out += [f'        return LayerDefinition.create(mesh, {self.size[0]}, {self.size[1]});', '    }', '}', '']
        return '\n'.join(out)

    # ---- preview
    def render(self, tex, yaw=30, pitch=15, scale=4, size=(700, 600), pose=None, hide=(), center=(0, -20, 0), bg=(38, 34, 44)):
        tex = np.asarray(tex.convert('RGBA')); W, H = size
        img = np.empty((H, W, 3), np.uint8); img[:] = bg; zb = np.full((H, W), 1e9)
        cam = rx(math.radians(pitch)) @ ry(math.radians(yaw)); pose = pose or {}; quads = []

        def rec(p, M):
            if p.name in hide: return
            r = [math.radians(a + b) for a, b in zip(p.rot, pose.get(p.name, (0, 0, 0)))]
            T = np.eye(4); T[:3, 3] = p.at; T[:3, :3] = rz(r[2]) @ ry(r[1]) @ rx(r[0]) @ np.diag(getattr(p, 'scale', (1, 1, 1))); M = M @ T
            for c in p.cubes:
                x0, y0, z0 = c['o']; w, h, d = c['s']; x1, y1, z1 = x0 + w, y0 + h, z0 + d; F = self.faces(c)
                V = lambda *a: (M @ np.array([*a, 1.0]))[:3]
                q = {'top': ((x0, y0, z1), (x1, y0, z1), (x0, y0, z0)), 'bottom': ((x0, y1, z0), (x1, y1, z0), (x0, y1, z1)),
                     'minx': ((x0, y0, z1), (x0, y0, z0), (x0, y1, z1)), 'front': ((x0, y0, z0), (x1, y0, z0), (x0, y1, z0)),
                     'maxx': ((x1, y0, z0), (x1, y0, z1), (x1, y1, z0)), 'back': ((x1, y0, z1), (x0, y0, z1), (x1, y1, z1))}
                for k, (a, b, e) in q.items():
                    if F[k][2] and F[k][3]: quads.append((V(*a), V(*b), V(*e), F[k]))
            for k in p.kids: rec(k, M)
        rec(self.root, np.eye(4))
        light = np.array([-0.4, -0.8, -0.55]); light /= np.linalg.norm(light)
        for a, b, e, (fu, fv, fw, fh) in quads:
            n = np.cross(b - a, e - a); ln = np.linalg.norm(n)
            if ln < 1e-6: continue
            n = n / ln; br = 0.62 + 0.38 * abs(n @ light)
            A, B, E = (cam @ (q - np.array(center)) for q in (a, b, e))
            P = lambda q: (W / 2 + q[0] * scale, H / 2 + q[1] * scale)
            (ax, ay), (bx, by), (ex, ey) = P(A), P(B), P(E)
            ux, uy, vx, vy = bx - ax, by - ay, ex - ax, ey - ay; det = ux * vy - uy * vx
            if abs(det) < 1e-6: continue
            xs, ys = [ax, bx, ex, bx + vx], [ay, by, ey, by + vy]
            X0, X1, Y0, Y1 = max(0, int(min(xs))), min(W, int(max(xs)) + 2), max(0, int(min(ys))), min(H, int(max(ys)) + 2)
            if X0 >= X1 or Y0 >= Y1: continue
            gy, gx = np.mgrid[Y0:Y1, X0:X1] + 0.5; gx = gx - ax; gy = gy - ay
            s, t = (gx * vy - gy * vx) / det, (ux * gy - uy * gx) / det
            z = A[2] + s * (B[2] - A[2]) + t * (E[2] - A[2]); m = (s >= 0) & (s < 1) & (t >= 0) & (t < 1) & (z < zb[Y0:Y1, X0:X1])
            if not m.any(): continue
            tx = tex[fv + (t[m] * fh).astype(int), fu + (s[m] * fw).astype(int)]
            ok = tx[:, 3] > 0; yy, xx = np.nonzero(m); yy, xx = yy[ok] + Y0, xx[ok] + X0
            img[yy, xx] = np.clip(tx[ok, :3] * br, 0, 255); zb[yy, xx] = z[m][ok]
        return Image.fromarray(img)


def rx(a): c, s = math.cos(a), math.sin(a); return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
def ry(a): c, s = math.cos(a), math.sin(a); return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
def rz(a): c, s = math.cos(a), math.sin(a); return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])


def smooth_noise(rng, w, h, cell):
    g = rng.random((h // cell + 3, w // cell + 3)); y, x = np.mgrid[0:h, 0:w] / cell
    yi, xi = y.astype(int), x.astype(int); fy, fx = y - yi, x - xi
    return (g[yi, xi] * (1 - fx) + g[yi, xi + 1] * fx) * (1 - fy) + (g[yi + 1, xi] * (1 - fx) + g[yi + 1, xi + 1] * fx) * fy


def shade(mat, tone):
    """A ramp has seven colours; halfway steps between them keep neighbouring patches close."""
    r = RAMPS[mat]; k = np.clip(np.round(tone * 2) / 2, 0, len(r) - 1); a = np.floor(k).astype(int); b = np.minimum(a + 1, len(r) - 1); f = (k - a)[..., None]
    return (r[a] * (1 - f) + r[b] * f).astype(np.uint8)


PELT = ('mole',)
FUR = ('fur', 'pelt', 'chalk', 'velvet', 'wool', 'hide', 'filing', 'dustwing', 'lune')
SKIN = ('tentacle', 'skin', 'paw', 'pawpad', 'nose', 'slug', 'slime', 'membrane', 'hornwood')
METAL = ('gilt', 'inlay', 'harbor', 'brass', 'iron', 'blued', 'verd', 'gunmetal', 'bronzed', 'foil', 'hull', 'plating', 'ferro', 'azur', 'wither')
ROCK = ('crust', 'moon', 'dusk', 'geode', 'soil', 'mars', 'guano', 'moonlitrock', 'basalt', 'shellrock', 'cairn', 'obsidian', 'strata', 'cream')
GEM = ('star', 'diamond', 'amethyst', 'ice', 'frost')
BONE = ('fbone', 'fold', 'fmask', 'goldtooth', 'bone', 'old', 'mask', 'ash', 'ivory')


def cells(rng, w, h, size):
    """Every pixel's nearest of a loose grid of points: which one it is, and how near it is to the border with the next."""
    pts = [(gx + rng.random() * .8 + .1, gy + rng.random() * .8 + .1) for gy in range(-1, int(h / size) + 2) for gx in range(-1, int(w / size) + 2)]
    y, x = np.mgrid[0:h, 0:w] + .5; d = np.stack([np.hypot(x / size - a, y / size - b) for a, b in pts]); o = np.sort(d, 0)
    return d.argmin(0), (o[1] - o[0]) * size, np.array(pts) * size


def paint_old(w, h, mat, face, seed):
    """The hermit crab: a shell with its growth in bands, plates of steel, and flesh in wet folds."""
    rng = np.random.default_rng(seed); y, x = np.mgrid[0:h, 0:w].astype(float); N = smooth_noise; big = min(w, h) >= 8
    lit = .5 if face == 'top' else -.9 if face == 'bottom' else .7 - 1.5 * y / max(1, h - 1); e = np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, h - 1 - y))
    if mat == 'oldwine':
        t = np.full((h, w), 2.9) + lit + (N(rng, w, h, 8) - .5) * 1.5; q = ((y if h >= w else x) + N(rng, w, h, 9) * 5) % 7; t[q < 1.2] -= 1.0; t[(q >= 1.2) & (q < 2.4)] += .55
        if min(w, h) >= 4: t[e == 0] += .9; t[-1, :] -= 1.2
        if min(w, h) >= 13 and seed % 3:                    # barnacles
            for _ in range(max(1, w * h // 420)):
                cx, cy = 3 + rng.random() * (w - 6), 3 + rng.random() * (h - 6); d = np.hypot(x + .5 - cx, y + .5 - cy); t[(d >= 2.3) & (d < 3.1)] = 1.0; t[d < 2.3] = 5.7; t[d < 1.0] = .5
        return t
    if mat == 'shieldsteel':                                # riveted, and scraped by everything it has ever stopped
        t = np.full((h, w), 3.1) + lit * 1.15 + (N(rng, w, h, 9) - .5) * .9
        if big:
            s = w // 2 if w > 14 else -9
            if s > 0: t[:, s] = 1.0; t[:, min(w - 1, s + 1)] += .9
            for cx in sorted({2, w - 3} | ({s - 3, s + 4} if s > 0 else set())):
                for cy in (2, h - 3):
                    if 0 < cx < w - 1 and 0 < cy < h - 1: t[cy, cx] = 5.6; t[cy + 1, cx] = 1.4; t[cy, cx + 1] = 4.4
            for _ in range(max(1, w * h // 150)):
                px, py, l = rng.integers(0, w), rng.integers(0, h), rng.integers(3, 8)
                for j in range(l):
                    if px + j < w and py + j // 2 < h: t[py + j // 2, px + j] = max(t[py + j // 2, px + j], 5.0)
        if min(w, h) >= 4: t[e == 0] += 1.1; t[-1, :] -= 1.6
        return t
    if mat == 'flesh':
        f = ((y if h >= w else x) + N(rng, w, h, 7) * 3) % 6 / 6; t = 2.6 + 1.7 * np.sin(np.pi * f) + lit * .8 + (N(rng, w, h, 8) - .5) * .6; t[f < .12] = 1.1; t[(f > .42) & (f < .56)] += .8
        return t
    t = np.full((h, w), 2.8) + lit + (N(rng, w, h, 5) - .5) * 1.8; t[e == 0] += .5; return t


def paint_face(w, h, mat, style, face, seed, cracks):
    if mat == 'starry':                                                        # black, a band of haze across it, and stars: a few large, more of them small
        rng = np.random.default_rng(seed); y, x = np.mgrid[0:h, 0:w].astype(float)
        band = np.exp(-((y - h * .5 + (x - w * .5) * .45 + (smooth_noise(rng, w, h, 6) - .5) * 6) / max(2.2, h * .16)) ** 2)
        t = .5 + band * (1.6 + smooth_noise(rng, w, h, 4) * 1.6)
        for _ in range(w * h // 26): t[rng.integers(0, h), rng.integers(0, w)] = 4.4 + rng.random()
        for _ in range(w * h // 150):
            py, px = rng.integers(0, h), rng.integers(0, w); t[py, px] = 6
            for dy, dx in ((0, 1), (0, -1), (1, 0), (-1, 0)):
                if 0 <= py + dy < h and 0 <= px + dx < w: t[py + dy, px + dx] = max(t[py + dy, px + dx], 4)
        return t
    if mat == 'soft':                                                          # suckers in two rows, a groove between them
        rng = np.random.default_rng(seed); y, x = np.mgrid[0:h, 0:w].astype(float); t = np.full((h, w), 2.6) + (smooth_noise(rng, w, h, 5) - .5) * 1.4
        if min(w, h) >= 6:
            a, b, n = (x, y, w) if h >= w else (y, x, h); c = (n - 1) / 2; t[np.abs(a - c) < .8] -= 1
            for s in (-1, 1): d = np.hypot(a - (c + s * n * .25), b % 6 - 2.5); t[d < 1.6] = 4.4; t[d < .8] = 5.8; t[(d >= 1.6) & (d < 2.3)] -= .7
        t[np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, h - 1 - y)) == 0] -= .6
        return t
    if mat in ('pearl', 'blade', 'clear', 'gullet', 'lunar', 'brine', 'spume'):                 # smooth: light runs down it from above, one long wet streak along the back
        rng = np.random.default_rng(seed); y, x = np.mgrid[0:h, 0:w].astype(float); up = face in ('top', 'bottom')
        t = np.full((h, w), 3.1) + (1.0 if face == 'top' else -1.1 if face == 'bottom' else .7 - 1.7 * y / max(1, h - 1)) + (smooth_noise(rng, w, h, 9) - .5) * .9
        if face == 'top' and mat == 'pearl' and w > 8: t += 1.5 * np.exp(-((x - w * .36) / max(1.5, w * .1)) ** 2)
        if mat == 'blade' and w * h > 60: t += np.where(((y if up else x) + smooth_noise(rng, w, h, 8) * 4) % 7 < 1, -.7, 0)
        if mat == 'lunar':                                          # seas, and a crater or two with a lit far rim
            t += np.where(smooth_noise(rng, w, h, 7) > .58, -1.3, .35)
            for _ in range(max(0, w * h // 130)):
                cx, cy, r = rng.random() * w, rng.random() * h, 1.3 + rng.random() * 1.5; d = np.hypot(x + .5 - cx, y + .5 - cy); t[d < r] -= 1.0; t[(d >= r) & (d < r + .9) & (y > cy)] += .9
        t[np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, h - 1 - y)) == 0] -= .45
        return t
    """Between noisy and flat: every face has a broad light and shadow on it, soft patches, and the marks its material is
    known by, drawn as shapes. No pixel is speckled on its own. Tones may lie between two colours of a ramp (shade)."""
    if mat in ('oldwine', 'shieldsteel', 'flesh', 'greystone'): return paint_old(w, h, mat, face, seed)
    rng = np.random.default_rng(seed); y, x = np.mgrid[0:h, 0:w]; side = face not in ('top', 'bottom'); big = min(w, h) >= 6
    base = {'top': 4.5, 'front': 4.0, 'back': 3.4, 'minx': 3.6, 'maxx': 3.6, 'bottom': 2.3}[face]
    t = np.full((h, w), base) + (smooth_noise(rng, w, h, 6) - .5) * 1.5
    if side and h >= 3: t += .55 - 1.35 * y / (h - 1)
    edge = np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, h - 1 - y)); lip = (y == 0) if side else (edge == 0)
    def dash(n, dw, dh, by):
        for px, py in zip(rng.integers(0, max(1, w - dw + 1), n), rng.integers(1 if h > 3 else 0, max(2, h - dh), n)): t[py:py+dh, px:px+dw] += by
    if mat == 'maria':                                           # the moon's own face: bright, with its dark seas, and a crater or two with a lit rim
        n = smooth_noise(rng, w, h, 5); t = np.full((h, w), 5.3) + (smooth_noise(rng, w, h, 3) - .5) * .8 - np.where(n > .58, 2.0, 0) - np.where(n > .7, .8, 0)
        for _ in range(max(1, w * h // 120) if min(w, h) >= 7 else 0): cr = .9 + rng.random() * 1.6; cx, cy = rng.random() * w, rng.random() * h; d = np.hypot(x + .5 - cx, y + .5 - cy); t[d <= cr] -= 1.5; t[(d > cr) & (d <= cr + 1)] += .8
    elif mat == 'nighteye':                                      # a black glass bead with the moon in it
        t = 1.0 + (1 - y / max(1, h - 1)) * 1.2 + (smooth_noise(rng, w, h, 3) - .5) * .6
        if min(w, h) >= 5 and side: t[1:3, w // 2:w // 2 + 2] = 6; t[h - 2, 1:w - 1] = 3.6
    elif mat == 'night':                                         # deep, and lighter toward one side, with a few broad bands of haze
        t = 2.1 + (smooth_noise(rng, w, h, 9) - .5) * 2.2 + (smooth_noise(rng, w, h, 4) - .5) * .7
        if big and not side: a = seed % 628 / 100; q = np.sin((x * math.cos(a) + y * math.sin(a)) * .16 + smooth_noise(rng, w, h, 7) * 4); t += np.clip(q, 0, 1) * 1.1
        if min(w, h) >= 3: t[edge == 0] += .7
    elif mat in EMISSIVE and mat not in GEM:
        cx, cy = (w - 1) / 2, (h - 1) / 2; r = np.maximum(abs(x - cx) / max(cx, 1), abs(y - cy) / max(cy, 1)) if max(w, h) > 1 else np.zeros((h, w))
        t = 5.6 - 3.4 * r ** 1.6 + (smooth_noise(rng, w, h, 3) - .5) * 1.4
    elif mat in FUR:                                             # locks of hair, two pixels wide, each its own length and shade, dark where one ends over the next
        if min(w, h) >= 4:
            along = side or h >= w; q, k = (y, x // 2) if along else (x, y // 2); n = k.max() + 1; off = rng.integers(0, 7, n)[k]; L = 6 + rng.integers(0, 3, n)[k]
            at = (q + off) % L; lock = (q + off) // L; t += (rng.random(4096)[(lock * 131 + k * 17) % 4096] - .5) * 1.5
            tip = (x if along else y) % 2; t += np.where(at == L - 1, -1.0, 0) + np.where((at == L - 2) & (tip == 1), -.6, 0) + np.where(at == 0, .45, 0)
    elif mat in PELT:                                            # a deep soft pelt: rows of tufts that lie one over the next, each a point with a lit edge and a shadow under it, never in line
        lv = side or h >= w; a, q, n = (x, y, h) if lv else (y, x, w); s = smooth_noise(rng, max(w, h) + 4, max(w, h) + 4, 5); t = t * .8 + .55
        if min(w, h) >= 5:
            W, L = 7, 9; col = (a + (q // L % 2) * 4 + seed % 7) // W; at = (a + (q // L % 2) * 4 + seed % 7) % W; shift = rng.integers(0, 5, 64)[col % 64]; row, r = (q + shift) // L, (q + shift) % L
            t += (rng.random(4096)[(row * 61 + col * 17) % 4096] - .5) * .6; point = L - 1 - abs(at - W // 2)            # where the tuft ends, in this column
            t += np.where(r == point, .5, 0) + np.where(r == point + 1, -.75, 0) + np.where(r > point + 1, -.35, 0)
        if big:
            m = abs((x + .5) / w - .5) * 2; t += .8 * (1 - m ** 2) - .5
            if side: hem = (rng.random(w // 2 + 1) * 4).astype(int); t[(h - 1 - y) < hem[x // 2]] -= .8
        t += (s[np.minimum(q, len(s) - 1), np.minimum(a, len(s) - 1)] - .5) * 1.0
    elif mat == 'spade':                                         # horn: dark at the root, brighter toward the point, one worn bright edge, a groove down the middle
        lv = h >= w; n = h if lv else w; q = (y if lv else x) / max(1, n - 1); front = 1 - q if lv else q
        t = 2.0 + 2.6 * (1 - q if face in ('top', 'bottom') else .6) + (smooth_noise(rng, w, h, 5) - .5) * .8
        if min(w, h) >= 3: t[(x == 0) if lv else (y == 0)] += 1.0; t[(x == w - 1) if lv else (y == h - 1)] -= .8
        if min(w, h) >= 7 and face in ('top', 'bottom'): t[:, w // 2] -= .9; t[:, w // 2 - 1] += .4
    elif mat == 'turtle':                                        # rounded scales
        if min(w, h) >= 4: i, d, _ = cells(rng, w, h, 4.2 if big else 3); t += (rng.random(4096)[i] - .5) * .9; t[d < .75] -= 1.15; t[(d >= .75) & (d < 1.5)] += .25
    elif mat in SKIN:                                            # wet hide: soft blotches, a few folds, a gloss along the top
        t += (smooth_noise(rng, w, h, 4) - .5) * 1.5
        if big and side: 
            for k in range(4, h - 1, 6): j = np.clip(k + np.round(np.sin(np.arange(w) * .5 + seed % 7) * .8).astype(int), 0, h - 1); t[j, np.arange(w)] -= .8
        if mat == 'slime' and big: dash(max(1, w * h // 90), 3, 2, 1.1)
        if mat == 'membrane': t += ((x if w >= h else y) % 7 == 0) * 1.1
    elif mat in METAL:                                           # plate: bevelled, one seam, rivets, a brushed sheen
        t += (rng.random(max(w, h))[(x if w >= h else y)] - .5) * .5
        if min(w, h) >= 3: t[(edge == 0)] += .8; t[(y == h - 1) | (x == w - 1)] -= 1.5
        if min(w, h) >= 9:
            if max(w, h) >= 14: 
                k = max(w, h) // 2 + int(rng.integers(-2, 3)); q = (x if w >= h else y); t[q == k] -= 1.3; t[q == k + 1] += .6
            for cx, cy in ((2, 2), (w - 3, 2), (2, h - 3), (w - 3, h - 3)): t[cy, cx] += 1.6; t[min(cy + 1, h - 1), cx] -= .9
    elif mat in ('moon', 'dusk', 'geode'):                                # moon rock: a few round craters, lit on the far rim
        t += (smooth_noise(rng, w, h, 4) - .5) * 1.0
        for _ in range(max(1, w * h // 150) if min(w, h) >= 5 else 0):
            cr = 1.1 + rng.random() * min(2.4, min(w, h) / 5); cx, cy = rng.random() * w, rng.random() * h; d = np.hypot(x + .5 - cx, y + .5 - cy); t[d <= cr] -= 1.2; t[(d > cr) & (d <= cr + 1) & (y + .5 > cy)] += .9
        if min(w, h) >= 4: t[edge == 0] -= .5; t[lip] += .9
    elif mat in ('strata', 'cream'):                             # laid down in bands
        b = (y if h >= w else x) if side else y; t += (rng.random(80)[(b // 3) % 80] - .5) * 1.8
    elif mat in ROCK:                                            # broken stone: a few large facets, each its own tone, lit where they meet
        if min(w, h) >= 4:
            i, d, c = cells(rng, w, h, 6); t += (rng.random(4096)[i] - .5) * 1.7; t[d < .7] -= .9
            t[(d >= .7) & (d < 1.6) & (y + .5 < c[i][..., 1])] += .7; t[lip] += .7
    elif mat in GEM:                                             # cut: broad slanting facets, bright edges, one glint
        a = (x + y * .8 + seed % 7) / max(3.2, min(w, h) / 2); f = np.floor(a); t = 2.7 + rng.random(64)[f.astype(int) % 64] * 1.8 + (1 - y / max(h - 1, 1)) * .8; t[(a - f) < 1 / max(3.2, min(w, h) / 2)] += .9
        if mat == 'star': t -= 1.3                               # amethyst is a deep colour
        if mat == 'amethyst':                                    # long flat faces that catch the light one by one, deep at the root and pale at the tip
            lv = side is False; a, n, q, m = (x, w, y, h) if lv else (y, h, x, w); up = q / max(1, m - 1); up = up if face in ('minx', 'top') else 1 - up
            t = (1.5 + 2.7 * up if m > 5 else 4.2 + up) + (rng.random(16)[(a // 2) % 16] - .4) * 1.5; t[(a == n - 1) & (n > 2)] -= .9; t[a == 0] += 1.1; g = q + a; t[g % 11 == seed % 11] += .8
        elif min(w, h) >= 3: t[edge == 0] += .8
    elif mat in BONE:                                            # grain along its length, a crack or two, stained toward the ends
        lv = h >= w; n = w if lv else h; g = np.repeat(rng.random(n // 2 + 2), 2)[:n] - .5; t += (g[None, :] if lv else g[:, None]) * 1.1
        q = (y if lv else x) / max(1, (h if lv else w) - 1); t -= .9 * np.clip(abs(q - .5) * 2 - .55, 0, 1) * 1.6
        for _ in range(max(1, w * h // 200) if big else 0):
            px, py = int(rng.integers(1, w - 1)), int(rng.integers(1, h - 1))
            for i in range(int(rng.integers(3, 7))):
                if 0 <= px < w and 0 <= py < h: t[py, px] -= 1.3
                if lv: py += 1; px += int(rng.integers(-1, 2)) * (i % 2)
                else: px += 1; py += int(rng.integers(-1, 2)) * (i % 2)
        if min(w, h) >= 4: t[edge == 0] -= .35; t[lip] += .7
        if mat in ('mask', 'fmask') and min(w, h) >= 12 and face == 'front':   # a carved line that follows the plate's edge
            t[edge == 3] -= 1.4; t[edge == 4] += .6
            if min(w, h) >= 24: t[edge == 8] -= 1.1; t[edge == 9] += .5
        for _ in range(cracks * max(1, w * h // 260) if mat in ('mask', 'fmask') and min(w, h) >= 8 else 0):     # broken plate: glowing cracks
            px, py = rng.integers(0, w), rng.integers(0, h); a = rng.random() * 6.28
            for _ in range(int(max(w, h) * .7)):
                if 0 <= int(px) < w and 0 <= int(py) < h: t[int(py), int(px)] = -100
                a += (rng.random() - .5) * .9; px += math.cos(a); py += math.sin(a)
    elif mat in ('wood', 'plank', 'sail'):
        k = y if w >= h else x; t += (rng.random(64)[(k // 4) % 64] - .5) * .9; t[k % 4 == 3] -= 1.1; t[k % 4 == 0] += .35
    elif mat == 'eggshell':                                      # like a sniffer's: broad patches of moss on a pale shell
        t += .7; dash(w * h // 60, 4, 3, -1.8)
    elif mat == 'chitin':                                        # shell: a bright ridge, a dark seam under it, a few warts, a dark rim
        t += (smooth_noise(rng, w, h, 5) - .5) * 1.0
        if min(w, h) >= 4: t[edge == 0] -= .9; t[(edge == 1) & (y <= 1)] += 1.3
        if big:
            q, n = (y, h) if side or h < w else (x, w); t[q == n * 2 // 3] -= 1.0; t[q == n * 2 // 3 + 1] += .7
            for _ in range(w * h // 110): px, py = int(rng.integers(1, w - 1)), int(rng.integers(1, h - 1)); t[py, px] += 1.4; t[min(h - 1, py + 1), px] -= .9
    elif mat == 'sculk':
        t = 2.3 + (smooth_noise(rng, w, h, 4) - .5) * 2.2
        for px, py in zip(rng.integers(0, max(1, w - 1), max(1, w * h // 70)), rng.integers(0, h, max(1, w * h // 70))): t[py:py+1, px:px+2] = 6
    if style in STYLES and not side and min(w, h) >= 4: t = STYLES[style](t, w, h, x, y)
    return t


def patches(rgb, w, h, seed, mat='toxic'):
    """A fire salamander's coat: ragged bright patches on a dark skin, each with a dark line round it."""
    rng = np.random.default_rng(seed + 1); n = smooth_noise(rng, w, h, 5) + (smooth_noise(rng, w, h, 2) - .5) * .25; on, rim = n > .62, (n > .54) & (n <= .62)
    out = rgb.copy(); out[rim] = out[rim] * .55; out[on] = shade(mat, 1.2 + (n - .62) * 9)[on]; return out, on


EYES = 0        # how many of the eyes in its fur are open: none, some, all


def cult(rgb, w, h, seed, what, face):
    """What its worshippers would know it by, painted on a piece that stands on its end (its length runs up): 'hem' = a red
    border round the low edge, 'hood' = the same round the front, 'sign' = their eye on its breast, 'eyes' = eyes in the fur of its back and sides."""
    rng = np.random.default_rng(seed + 7); y, x = np.mgrid[0:h, 0:w]; out = rgb.copy(); lit = np.zeros((h, w), bool); red = RAMPS['hem']
    off = next((int(k[3:]) for k in what if k.startswith('hem') and k[3:]), 0); what = ['hem' if k.startswith('hem') else k for k in what]      # hem7: that far up, where the tier under it begins
    low = {'top': y - off, 'bottom': h - 1 - y - off, 'minx': x - off, 'maxx': w - 1 - x - off}.get(face); high = {'top': h - 1 - y, 'bottom': y, 'minx': w - 1 - x, 'maxx': x}.get(face)
    for k, d in (('hem', low), ('hood', high)):
        if k in what and d is not None: n = smooth_noise(rng, w, h, 3); out[d == 0] = red[3]; out[d == 1] = red[2]; out[(d == 0) & (n > .62)] = red[4]; out[d == 2] = out[d == 2] * .6
    if 'hood' in what and face == 'front':                       # the rim of the hood, seen from before it
        e = np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, h - 1 - y)); out[e == 0] = red[3]; out[e == 1] = red[2]
    if 'sign' in what and face == 'bottom':
        cx, cy = (w - 1) / 2, h * .46; u, v = (x - cx) / (w * .30), (y - cy) / (h * .24); lens = abs(v) - (1 - u * u); r = np.hypot((x - cx), (y - cy)) / (h * .13)
        m = (abs(lens) < .3) & (abs(u) < 1.12) | (abs(r - 1) < .34) & (abs(u) < 1) | (r < .3)
        for i in range(5): a = (i - 2) * .5; m |= (abs((x - cx) - np.tan(a) * (y - cy)) < .8) & (y < cy - h * .3) & (y > cy - h * .43)       # rays over it
        out[m] = red[2]; out[m & ((x + y) % 5 == 0)] = red[1]
    if 'eyes' in what and face != 'bottom' and face not in ('front', 'back'):
        for i in range(max(1, w * h // 210)):
            ew = int(rng.integers(5, 8)); px, py = int(rng.integers(2, max(3, w - ew - 2))), int(rng.integers(4, max(5, h - 6))); tilt = rng.random() < .5; q = rng.random()
            shut = q > (0, .5, 1)[EYES]
            for dx in range(ew):
                for dy in range(-1, 2):
                    if abs(dy) > (1 if 0 < dx < ew - 1 else 0) or not (0 <= py + dy < h and px + dx < w): continue
                    if shut: 
                        if dy == 0: out[py, px + dx] = red[0]
                    else: pupil = dx == ew // 2; out[py + dy, px + dx] = (12, 4, 6) if pupil else RAMPS['evileye'][3 if dy == 0 else 2]; lit[py + dy, px + dx] = not pupil
    return out, lit


def eyespot(t, w, h, x, y):
    """A moth's wing: a pale rim, one big eye."""
    t = np.full((h, w), 3.0); e = np.minimum(np.minimum(x, w - 1 - x), np.minimum(y, h - 1 - y)); t[e < 2] = 5
    r = np.hypot(x - (w - 1) / 2, y - (h - 1) / 2); m = min(w, h)
    for lim, tone in ((.40, 5), (.32, 1), (.22, 6), (.11, 0)): t[r < m * lim] = tone
    return t


def spars(t, w, h, x, y):
    """Skin between long fingers: a bone every so often, darker toward the trailing edge."""
    k, n = (y, h) if h >= w else (x, w); t = np.full((h, w), 3.0); t[k % 9 == 0] = 5; t[k % 9 == 1] = 2; return t


def bands(t, w, h, x, y): t = t.copy(); t[y % 8 < 2] -= 1; return t


def texels(c, face, w, h):
    """Where on its piece every texel of a face lies."""
    v, u = np.mgrid[0:h, 0:w] + .5; (x, y, z), (W, H, D) = c['o'], c['s']; k = lambda a: np.full((h, w), float(a))
    return {'top': (x + u, k(y), z + D - v), 'bottom': (x + u, k(y + H), z + v), 'minx': (k(x), y + v, z + D - u), 'front': (x + u, y + v, k(z)), 'maxx': (k(x + W), y + v, z + u), 'back': (x + W - u, y + v, k(z + D))}[face]


def noise3(x, y, z, k):
    x, y, z = x / k, y / k, z / k; a, b, c = np.floor(x), np.floor(y), np.floor(z); f, g, h = (q * q * (3 - 2 * q) for q in (x - a, y - b, z - c)); r = lambda i, j, l: (np.sin((a + i) * 127.1 + (b + j) * 311.7 + (c + l) * 74.7) * 43758.5453) % 1; m = lambda p, q, t: p + (q - p) * t
    return m(m(m(r(0, 0, 0), r(1, 0, 0), f), m(r(0, 1, 0), r(1, 1, 0), f), g), m(m(r(0, 0, 1), r(1, 0, 1), f), m(r(0, 1, 1), r(1, 1, 1), f), g), h)


def mossy(tone, alpha): return np.concatenate([RAMPS['moss'][np.clip(np.round(tone), 0, 6).astype(int)], np.broadcast_to(np.asarray(alpha, float), tone.shape)[..., None]], 2).clip(0, 255).astype(np.uint8)


def hide_of(low, ends=True):
    """A mossy hide above that thins out down the sides, until one looks right into it from below. low = how much further down it goes."""
    def f(x, y, z, face, off, c):
        if ends and face in ('front', 'back'): return np.zeros((*x.shape, 4), np.uint8)              # they lie inside, where two pieces meet
        z = z + off; up = low - y; q = up + (noise3(x, y, z, 3) - .5) * 7; n = lambda k, a: (noise3(x + 9, y + 3, z, k) - .5) * a
        back = np.where(noise3(x + 40, y + 9, z + 3, 2.2) > .76, 4, 1.3 + (up - 2).clip(-3, 4) * .28 + n(2.4, 2.4)); out = mossy(4 + n(3, 1), 72)
        mid = mossy(2.6 + n(2, 1), 184); solid = mossy(back, 255); out[q > -.2] = mid[q > -.2]; out[q > 1.6] = solid[q > 1.6]; return out
    return f


def hide_solid(x, y, z, face, off, c): z = z + off; return mossy(np.where(noise3(x + 40, y + 9, z + 3, 2.2) > .74, 3, .9 + (noise3(x, y, z, 2) - .5) * 2), 255)


def finleaf(x, y, z, face, off, c):
    t = mossy(1.7 + (noise3(x, y, z + off, 2) - .5) * 3, 255); (_, y0, _), (_, H, _) = c['o'], c['s']; up = y0 < -4; e = y < y0 + 1 if up else y > y0 + H - 1
    t[e] = mossy(np.full(x.shape, 4.0), 255)[e]; t[e & (np.floor(z) % 3 == 0)] = 0; return t


def streamer(x, y, z, face, off, c):
    j = {'rib0': .1, 'rib1': .36, 'rib2': .62, 'rib3': .88}[c['of']]; t = mossy(1.4 + j * 2 + (noise3(x, y, z + off, 2) - .5) * 2, 255); y0, H = c['o'][1], c['s'][1]
    e = y < y0 + 1; t[e] = mossy(np.full(x.shape, 4.0), 255)[e]
    if H > 2: t[(y > y0 + H - 1) & (np.floor(z) % 3 == 0)] = 0
    return t


def toned(ramp, t): return np.concatenate([RAMPS[ramp][np.clip(np.round(t), 0, 6).astype(int)], np.full((*t.shape, 1), 255.)], 2).astype(np.uint8)


def snapper(base, light=1.4):
    """Grey hide in blocks of a few texels, now and then a paler scale; darker underneath."""
    def f(x, y, z, face, off, c):
        z = z + off; (_, y0, _), (_, H, _) = c['o'], c['s']; low = (y - y0) / max(H, 1)
        return toned('snapper', base + (noise3(x + 90, y + 90, z + 90, 4) - .5) * 3 + np.where(noise3(x + 30, y * 1.6 + 40, z + 9, 6.5) > .72, light, 0) - np.where(low > .72, .9, 0) + (face == 'top') * .35)
    return f


def snapshell(x, y, z, face, off, c):
    z = z + off * 3; t = 2.7 + (noise3(x + 11, y + 60, z, 5) - .5) * 3 + (face == 'top') * .5 - (face == 'bottom') * 1; (x0, y0, z0), (W, H, D) = c['o'], c['s']
    out = toned('snapper', t); q = noise3(x + 7, y * .5 + 3, z + 70, 13) + (noise3(x, y, z, 3) - .5) * .2
    if face not in ('bottom', 'front'): g = q > .6; out[g] = toned('tarn', 1.6 + (noise3(x + 5, y + 5, z + 5, 3) - .5) * 3.4 + (face == 'top') * .6)[g]
    return out


def beakhorn(x, y, z, face, off, c):
    z = z + off; (_, y0, _), (_, H, _) = c['o'], c['s']
    return toned('beakhorn', 3 + (noise3(x + 50, y * .7 + 9, z * .6 + 21, 4) - .5) * 3 + (face == 'top') * .6 - (face == 'bottom') * 1)


GLASS = {'snap': snapper(2.7), 'snapbrow': snapper(3.4, 1), 'snapshell': snapshell, 'beakhorn': beakhorn, 'hide': hide_of(-1), 'hidetop': hide_of(3), 'hidehead': hide_of(2, False), 'hidejaw': hide_of(-6, False), 'hidetail': hide_of(1, False), 'hidesolid': hide_solid, 'finleaf': finleaf, 'streamer': streamer}


STYLES = {'eyespot': eyespot, 'spars': spars, 'bands': bands}


def lowest(model):
    """The largest y (lowest point) of the model as it stands."""
    low = [-1e9]
    def rec(p, M):
        T = np.eye(4); r = [math.radians(a) for a in p.rot]; T[:3, 3] = p.at; T[:3, :3] = rz(r[2]) @ ry(r[1]) @ rx(r[0]); M = M @ T
        for c in p.cubes:
            for i in range(8):
                v = [c['o'][k] + (c['s'][k] if i >> k & 1 else 0) for k in range(3)]; low[0] = max(low[0], (M @ np.array([*v, 1]))[1])
        for k in p.kids: rec(k, M)
    rec(model.root, np.eye(4)); return low[0]
