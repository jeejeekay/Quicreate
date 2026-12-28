"""The loose pieces of the later bosses, and of everything they throw and plant ("things"). make_models.py builds them.

A piece is modelled with its length along -z, its back toward -y and x to its left; the body's own maths puts it into the world.
Few and large: a creature here is about as many boxes as a warden or a sniffer has, and its shape has to be plain from its
outline alone. What was here before (and six more creatures) is in bag/shared/bestiary.py."""
import math
import numpy as np
from modelkit import Model, RAMPS
SIDES = ((1, 'l'), (-1, 'r'))


def outward(k, lean):
    """How to turn something that points along -z so that it leans away from the middle, this way round and that far. About x and y."""
    a = math.asin(math.cos(k) * math.sin(lean))
    return a, math.asin(-math.sin(k) * math.sin(lean) / math.cos(a))


def things():
    m = Model('things', (256, 256)); r = m.root
    # ---- thrown
    r.part('cannonball').box(-5, -5, -5, 10, 10, 10, 'iron')
    r.part('anchor').box(-2, -2, -14, 4, 4, 26, 'iron').box(-10, -2, -16, 20, 4, 4, 'iron').box(-6, -2, 8, 12, 4, 3, 'iron')
    r.part('harpoon').box(-1, -1, -16, 2, 2, 34, 'plank').box(-3, -1, -20, 6, 2, 6, 'iron')
    r.part('claw').box(-4, -3, -9, 8, 7, 18, 'oldwine')
    r.part('froth').box(-6, -6, -6, 12, 12, 12, 'frost').part('fr_a', rot=(38, 24, 20)).box(-6, -6, -6, 12, 12, 12, 'frost').box(2, -9, 0, 7, 7, 7, 'frost').box(-9, 1, -3, 7, 7, 7, 'frost')
    q = r.part('reef'); q.box(-11, -9, -11, 22, 18, 22, 'shellrock').part('rf_a', rot=(30, 40, 12)).box(-10, -10, -10, 20, 20, 20, 'shellrock'); q.box(-6, -13, -6, 9, 5, 9, 'turtle').box(7, -3, -13, 6, 8, 7, 'turtle')
    r.part('mote').box(-4, -4, -4, 8, 8, 8, 'moonlit')
    r.part('earth').box(-8, -6, -8, 16, 12, 16, 'soil').part('er_turn', (1, -1, 1), (24, 38, 16)).box(-7, -7, -7, 14, 14, 14, 'soil').box(4, -9, -4, 6, 6, 7, 'mars')
    r.part('acid').box(-4, -4, -4, 8, 8, 8, 'toxic')
    q = r.part('shade')                                          # swims out of the dark: mostly mouth, and its tail is smoke
    q.box(-5, -3, -4, 10, 8, 11, 'dark').box(-3.5, -2, 7, 7, 6, 6, 'dark').box(-2, -1, 13, 4, 4, 5, 'dark')
    u = q.part('sh_up', (0, 2, -3), (-16, 0, 0)); u.box(-5.5, -1, -9, 11, 5, 10, 'dark').box(-4.5, -1.6, -8.4, 9, 1, 8, 'gullet')
    l = q.part('sh_lo', (0, -1, -3), (24, 0, 0)); l.box(-5, -2.6, -9, 10, 3, 10, 'dark').box(-4, .2, -8.4, 8, 1, 8, 'gullet')
    for i in range(4): u.box(-4.6 + i * 2.7, -4, -9, 1.2, 3.2, 1.2, 'ivory'); l.box(-3.6 + i * 2.1, 0, -8.8, 1.1, 3, 1.1, 'ivory')
    for s, n in SIDES: u.box(s * 5 - 1.2, .4, -5.4, 2.4, 2.4, 3, 'evileye'); q.part(f'sh_f{n}', (s * 4, 0, 1), (0, s * -38, s * 14)).box(0 if s > 0 else -9, -.6, -2, 9, 1.2, 6, 'dark').box(5 if s > 0 else -11, -.6, 2, 6, 1.2, 5, 'dark')
    q.part('sh_top', (0, 4, 2), (30, 0, 0)).box(-.6, 0, -3, 1.2, 6, 7, 'dark')
    q = r.part('moonorb')
    for i, a in enumerate(((0, 0, 0), (45, 20, 0), (20, 45, 30))): q.part(f'mo_{i}', rot=a).box(-7, -7, -7, 14, 14, 14, 'moonlit' if i else 'spot')
    q = r.part('slice')                                          # a crescent of light, lying flat, its back to the way it flies
    for i in range(-4, 5): a = i * 13; q.part(f'sl_{i + 4}', (math.sin(math.radians(a)) * 52, 0, 40 - math.cos(math.radians(a)) * 52), (0, -a, 0)).box(-6.5, -1, -(5 - abs(i)) * .9, 13, 2, max(2, (5 - abs(i)) * 1.8), 'spot')
    r.part('crystal').box(-3, -3, -9, 6, 6, 18, 'star').part('ct_b', (2, 1, 0), (0, 14, 20)).box(-2, -2, -6, 5, 5, 11, 'geode')
    q = r.part('glaive')                                         # two crescents grown back to back, spinning flat
    for h in (0, 180):
        for i in range(4): a = h + 18 + i * 34; q.part(f'gl_{h}{i}', (math.sin(math.radians(a)) * 13, 0, math.cos(math.radians(a)) * 13), (0, a, 0)).box(-4.6, -1.2, -(1.6 + i * .9), 9.2, 2.4, 3.2 + i * 1.8, 'spot' if i else 'diamond')
    q.box(-3, -2, -3, 6, 4, 6, 'diamond')
    q = r.part('star')                                           # one of its own
    for i in range(4): a = i * 45; q.part(f'st_{i}', rot=(0, 0, a)).box(-1.4 if i % 2 else -1.8, -(6 if i % 2 else 10), -1.4, 2.8 if i % 2 else 3.6, 12 if i % 2 else 20, 2.8, 'spot' if i % 2 == 0 else 'starlight')
    r.part('filing').box(-1.5, -1.5, -12, 3, 3, 24, 'iron')
    # ---- water: so much of the crest of a wave, on its way toward -z; foam on top, and where it breaks over
    r.part('swell').box(-10, -5, -6, 20, 5, 15, 'brine').box(-10, -9, -6, 20, 4.5, 10, 'brine').box(-10, -12, -9, 20, 3.5, 9, 'brine').box(-10, -13.6, -9.6, 20, 2, 6, 'spume').box(-10, -11, -11, 20, 2.6, 2.6, 'spume').box(-10, -1.6, -9, 20, 1.6, 3, 'spume')
    # ---- planted: these point up, so their height is along -z
    r.part('egg').box(-7, -6, -16, 14, 12, 16, 'eggshell').box(-5, -4, -18, 10, 8, 2, 'eggshell')
    q = r.part('prism'); A = 'amethyst'                          # a cluster of amethyst as it grows in a geode: one long shard, and others leaning away from it, no two alike
    q.part('pr_m', (0, 0, 0), (3, 2, 12)).box(-3, -3, -21, 6, 6, 21, A).part('pr_mt', (0, 0, -21), (0, 0, 45)).box(-2, -2, -4, 4, 4, 4, A).box(-1, -1, -7, 2, 2, 3, A)
    for i, (a, lean, L, w) in enumerate(((8, 24, 15, 5), (82, 38, 9, 4), (150, 27, 13, 4), (222, 42, 8, 4), (292, 30, 12, 5))):
        k = math.radians(a); s = q.part(f'pr_{i}', (math.sin(k) * 2.4, math.cos(k) * 2.4, 0), tuple(math.degrees(v) for v in outward(k, math.radians(lean))) + (0,)); s.box(-w / 2, -w / 2, -L, w, w, L, A)
        s.part(f'pr_{i}t', (0, 0, -L), (0, 0, 45)).box(-(w - 2) / 2, -(w - 2) / 2, -3, w - 2, w - 2, 3, A)
    q = r.part('fallen')                                         # the same, stuck in the ground
    for i in range(4): a = i * 45; q.part(f'fs_{i}', (0, 0, -9), (0, a, 0)).box(-1.4 if i % 2 else -1.8, -1.4, -(6 if i % 2 else 10), 2.8 if i % 2 else 3.6, 2.8, 12 if i % 2 else 20, 'spot' if i % 2 == 0 else 'starlight')
    # ---- small fry
    q = r.part('crablet'); q.box(-5, -7, -4, 10, 5, 8, 'chitin').box(-3, -9, -4, 2, 3, 2, 'dark').box(1, -9, -4, 2, 3, 2, 'dark').box(-8, -6, -8, 4, 4, 5, 'chitin').box(4, -6, -8, 4, 4, 5, 'chitin'); r.part('crablet_limb').box(-.5, -.5, -5, 1, 1, 6, 'chitin')
    for n in ('crablet', 'crablet_limb'): next(k for k in r.kids if k.name == n).old = True
    # young salamanders: all head and tail
    r.part('newt').box(-4, -5, -4, 8, 4, 10, 'slime').box(-3, -6, -3, 6, 1, 8, 'slime').box(-1, -6.6, -4, 2, 1, 10, 'toxic').box(-3, -1.4, -3, 6, 1, 8, 'gill')
    q = r.part('newt_head'); q.box(-5, -4, -8, 10, 4, 9, 'slime').box(-4, -5, -6, 8, 1, 6, 'slime').box(-4, -.2, -7.6, 8, 1, 1, 'ivory')
    for s, n in SIDES:
        q.box(4.2 if s > 0 else -6.2, -6, -5, 2, 3, 3, 'dark').box(4.6 if s > 0 else -5.6, -6.6, -5.4, 1, 2, 2, 'toxic')
        for k in range(3): q.part(f'ng_{n}{k}', (s*5, -3 + k, 0), (0, s*-28, s*(-34 + k*30))).box(0 if s > 0 else -6, -.5, -.5, 6, 1, 2, 'gill')
    r.part('newt_jaw').box(-4.4, 0, -7.4, 9, 1.6, 8, 'slime').box(-3.4, -.6, -6.6, 7, 1, 6, 'gill')
    r.part('newt_tail').box(-2, -2, -5, 4, 4, 6, 'slime').box(-.5, -4, -5, 1, 3, 6, 'toxic')
    r.part('newt_limb').box(-1, -1, -4, 2, 2, 5, 'slime').box(-2, -1.5, -5.4, 4, 1, 2, 'slime')
    return m


def wing(q, s, back, long, mat, style=None, y=0):
    """A flat piece of wing: from its bone to its trailing edge (the way it trails is +x on the left wing, -x on the right)."""
    q.box(0 if s > 0 else -back, y, -long, back, 1, long, mat, style)


HANDS = 'D'         # which of the mock-ups below it wears


def mole_hand(q, kind):
    """Its hand, built round the wrist: -z is where it digs, -y is the back of it, x to the outside."""
    P, H = 'paw', 'spade'
    if kind == 'A':                                              # a scoop: one broad curved blade with a worn, stepped edge, and a thumb hooked over the back of it
        q.box(-9, -6, -9, 18, 11, 13, P).box(-7, -8, -6, 14, 3, 9, 'mole')
        for i, (x, a) in enumerate(((-8.5, 20), (0, 0), (8.5, -20))): q.part(f'hn_p{i}', (x, -1, -8), (-6, 0, a)).box(-5.5, -2, -22, 11, 4, 23, H).part(f'hn_e{i}', (0, 0, -21), (14, 0, 0)).box(-5, -1.5, -8 - (i == 1)*3, 10, 3, 9 + (i == 1)*3, H)
        q.part('hn_th', (-10, -3, -5), (24, 34, 0)).box(-2.5, -2.5, -13, 5, 5, 14, H)
    elif kind == 'B':                                            # three great claws side by side like the blades of a digger, thick at the root, each ending in a point of its own
        q.box(-11, -6, -9, 22, 12, 13, P).box(-9, -8.5, -6, 18, 4, 10, 'mole')
        for i, (x, L, a) in enumerate(((-8, 15, 8), (0, 19, 0), (8, 15, -8))):
            f = q.part(f'hn_f{i}', (x, 0, -8), (-10, a, 0)); f.box(-4, -4.5, -5, 8, 9, 7, P); g = f.part(f'hn_g{i}', (0, -1, -4), (6, 0, 0)); g.box(-3.5, -3.5, -L, 7, 7, L, H).part(f'hn_r{i}', (0, -3, -L*.5), (0, 0, 45)).box(-1.8, -1.8, -L*.45, 4, 4, int(L*.9), H)
            g.part(f'hn_t{i}', (0, 0, -L), (16, 45, 0)).box(-2.5, -3, -2.5, 5, 6, 5, H); g.part(f'hn_u{i}', (0, 1, -L), (20, 0, 0)).box(-1.5, -2, -9, 3, 4, 10, H)
    elif kind == 'C':                                            # what a mole really has: a huge bare palm turned out, wider than long, and five flat broad claws fanned right round it, edge to edge like one ragged shovel
        q.box(-11, -5, -11, 22, 10, 15, P).part('hn_m', (0, .5, -6), (0, 45, 0)).box(-9, -4.5, -9, 18, 9, 18, P); q.box(-8, -7, -4, 16, 3, 8, 'mole').box(-7, 4.5, -10, 14, 2, 10, 'pawpad')
        for i, a in enumerate((66, 33, 0, -33, -66)):
            f = q.part(f'hn_f{i}', (-math.sin(math.radians(a))*10, 0, -6 - math.cos(math.radians(a))*7), (0, a, 0)); f.box(-4, -4, -5, 8, 8, 7, P); L = (11, 14, 16, 14, 11)[i]
            g = f.part(f'hn_c{i}', (0, -1, -4), (10, 0, 0)); g.box(-4, -2.5, -L, 8, 5, L, H).part(f'hn_e{i}', (0, 0, -L), (10, 45, 0)).box(-2.8, -2, -2.8, 6, 4, 6, H)
    elif kind == 'D':                                            # hooks: four long picks that curl down and in, for pulling the ground apart
        q.box(-10, -6, -8, 20, 11, 12, P).box(-8, -8, -5, 16, 3, 9, 'mole')                 # the hooks themselves are pieces of their own, so that they can move (mole_finger)


def mole_finger(f):
    """One hook, from its root: it runs out along -z and curls down."""
    P, H = 'paw', 'spade'; L = 16
    f.box(-2.5, -3.5, -9, 5, 7, 11, P); g = f.part('fg_g', (0, -1, -8), (24, 0, 0)); g.box(-2.2, -3, -L, 4, 6, L, H); h = g.part('fg_h', (0, 0, -L), (34, 0, 0)); h.box(-1.7, -2.5, -11, 3, 5, 12, H).part('fg_i', (0, 0, -10), (24, 0, 0)).box(-1, -1.5, -7, 2, 3, 8, H)


def dire_mole():
    """What the underzealots pray to. A black trunk standing out of the ground in three tiers like a robe, red at every hem; a
    hood, and in the hood nothing but a mouth and a wreath of arms round one eye; and hands to move mountains with. About as many
    boxes as a warden has twice over: enough for round shoulders and a ruff, few enough that its outline does the work. What it
    is painted with is modelkit.cult. Tiers stand on their end: -z is up, -y is its back."""
    m = Model('dire_mole', (512, 512)); r = m.root; F = 'mole'
    q = r.part('base'); q.box(-26, -23, -30, 52, 46, 33, F, 'cult_eyes')
    q = r.part('belly'); q.box(-24, -21, -23, 48, 41, 27, F, 'cult_hem7_sign_eyes')
    q = r.part('chest'); q.box(-21, -17, -16, 42, 32, 21, F, 'cult_hem8_eyes').part('ch_hump', (0, -8, -12), (-22, 0, 0)).box(-18, -9, -10, 36, 22, 20, F, 'cult_eyes')
    for s, n in SIDES:
        q.part(f'ch_s{n}', (s*19, -2, -11), (0, s*24, s*10)).box(-7, -11, -8, 14, 22, 17, F, 'cult_hem')                      # shoulders
        for i in range(2): q.part(f'ch_r{n}{i}', (s*(8 + i*8), 11 - i*5, -15 - i), (-28 + i*10, s*(8 + i*16), 0)).box(-4, -3, -9, 8, 6, 11, F)      # the ruff: tufts that stand up round its neck
    q.part('ch_rb', (0, -12, -21), (24, 0, 0)).box(-10, -3, -9, 20, 6, 11, F)
    q = r.part('head'); q.box(-14, -9, -10, 28, 17, 20, F).box(-17, -12, -5, 34, 20, 17, F, 'cult_hood'); q.part('hd_br', (0, -9, -8), (18, 0, 0)).box(-13, -4, -5, 26, 7, 12, F)
    q.part('hd_pk', (0, -11, 8), (-26, 0, 0)).box(-9, -6, -5, 18, 10, 14, F)
    for s, n in SIDES:
        q.part(f'hd_c{n}', (s*14, 2, -4), (0, s*-18, s*8)).box(-4, -7, -6, 8, 13, 14, F)
    q.box(-11, 5, -10.8, 22, 3, 2, F)                                                                  # a lip, and behind it short teeth (Jake's pick, T1)
    for x, w, l in ((-9, 3, 3), (-5, 3, 4), (2, 3, 4), (6, 3, 3)): q.box(x, 8, -9.6, w, l, 2, 'goldtooth')
    q = r.part('jaw'); q.box(-11, 1, -9, 22, 5, 13, F).box(-9, -.5, -8.2, 18, 2, 10, 'tentacle')
    for x in (-7, 4): q.box(x, -2.5, -8.6, 3, 3, 2, 'goldtooth')
    r.part('nose').box(-5, -5, -2, 10, 10, 5, 'tentacle').part('ns_t', rot=(0, 0, 45)).box(-4.5, -4.5, -2.6, 9, 9, 4, 'tentacle')
    r.part('eye').box(-3.5, -3.5, -2, 7, 7, 3, 'evileye').box(-1, -3, -2.6, 2, 6, 2, 'dark')
    r.part('feeler').box(-2, -2, -11, 4, 4, 12, 'tentacle').box(-1.4, 1.4, -9, 3, 1, 8, 'membrane'); r.part('feeler_tip').box(-1.5, -1.5, -7, 3, 3, 8, 'tentacle').box(-1, -1, -12, 2, 2, 6, 'tentacle')
    r.part('upper').box(-8, -8, -21, 16, 16, 25, F).part('up_t', (0, 0, -6), (0, 0, 45)).box(-7, -7, -9, 14, 14, 18, F)
    q = r.part('fore'); q.box(-7, -7, -18, 14, 14, 21, F).box(-9, -8.5, -10, 18, 17, 11, F, 'cult_hood')                       # a sleeve, and out of it the arm
    mole_hand(r.part('hand'), HANDS); mole_finger(r.part('finger'))
    return m


def limb(r, name, long, w1, w2, mat, over=1):
    """A bone, with one block of muscle at the top if it has any."""
    n = round(long*16); q = r.part(name); q.box(-w2/2, -w2/2, -n - over, w2, w2, n + over*2, mat)
    if w1 > w2 + 2: k = round(n*.6); q.box(-w1/2, -w1/2, -k, w1, w1, k + 2, mat)
    return q


def toxolotl():
    """The Toxolotl: a long salamander with moss on its back and a belly like glass: its bones and its glowing stomach show. Six streamers for gills."""
    m = Model('toxolotl', (512, 256)); r = m.root; S, T, G = 'slime', 'toxic', 'moss'
    r.part('chest').box(-8, -7, -12, 16, 13, 25, G, 'hide').box(-6, -8.4, -11, 12, 3, 23, G, 'hidetop')
    r.part('hips').box(-7.5, -6.6, -13, 15, 12, 25, G, 'hide').box(-5, -8, -12, 10, 3, 23, G, 'hidetop').box(-.5, -13, -10, 1, 6, 22, G, 'finleaf')
    r.part('spine').box(-8, -6.8, -5, 16, 13, 10, G, 'hide').box(-5.5, -8.2, -5, 11, 3, 10, G, 'hidetop')
    r.part('neck').box(-6.5, -5.5, -11, 13, 11, 13, G, 'hide')
    q = r.part('head'); q.box(-9.5, -5, -11, 19, 7, 18, G, 'hidehead').box(-8, -4, -17, 16, 6, 7, G, 'hidehead').box(-6, -6.6, -9, 12, 3, 13, G, 'hidehead')
    for s, n in SIDES: q.part(f'hd_e{n}', (s*8.6, -4.6, -7), (0, s*-10, s*10)).box(-1.5, -2.5, -2, 3, 4, 4, 'dark').box(s*1 - .5, -2.8, -2.4, 1, 2, 2, 'ivory')
    q = r.part('jaw'); q.box(-9, -1, -15, 18, 4, 17, G, 'hidejaw').box(-7, -1, -20, 14, 3, 6, G, 'hidejaw').box(-7, -2, -17, 14, 1, 16, 'membrane')
    for s, n in SIDES:
        for i in range(3): q.box(s*(6.4 - i*1.8) - .5, -3, -18.5 + (0 if i else 5), 1, 2, 1, 'ivory')
    r.part('vert').box(-1.5, -1.5, -2, 3, 3, 4, 'ivory').box(-.5, -3, -1, 1, 2, 2, 'ivory')
    q = r.part('ribs')
    for s, n in SIDES: q.box(s*3 - 2.5, -3.2, -.5, 5, 1, 1, 'ivory').box(s*5.6 - .5, -3, -.5, 1, 7, 1, 'ivory')
    r.part('skull').box(-5.5, -3.8, -11, 11, 3, 14, 'ivory').box(-3, -2.6, -15, 6, 2, 5, 'ivory')
    r.part('gut').box(-3, -3, -3, 6, 6, 6, T); r.part('lamp').box(-1, -1, -1, 2, 2, 2, T)
    for i, h in enumerate((5, 4, 3, 2)): q = r.part(f'rib{i}'); q.box(-.5, -h/2, -6, 1, h, 6, G, 'streamer'); q.cubes[-1]['of'] = f'rib{i}'
    r.part('tongue').box(-1.5, -1, -16, 3, 2, 17, 'cap'); r.part('tongue_tip').box(-1.5, -1, -16, 3, 2, 17, 'cap').box(-3.5, -2, -19, 7, 4, 6, 'cap')
    for nm, a, b, c in (('arm', .75, 7, 5), ('forearm', .72, 5, 5), ('thigh', .8, 8, 6), ('shin', .75, 5, 5)):
        for k in limb(r, nm, a, b, c, G).cubes: k['style'] = 'hidesolid'
    for nm in ('hoof', 'hind_hoof'):
        q = r.part(nm); q.box(-3, -3, -4, 6, 3, 7, G, 'hidesolid')
        for i in range(4): q.part(f'{nm}_t{i}', ((i - 1.5)*2, -1, -3), (0, (i - 1.5)*-24, 0)).box(-1, -.8, -8, 2, 2, 9, G, 'hidesolid')
    r.part('tail').box(-4, -5, -9, 8, 10, 10, G, 'hidetail').box(-.5, -10, -9, 1, 6, 10, G, 'finleaf').box(-.5, 4, -9, 1, 5, 10, G, 'finleaf')
    r.part('tail_tip').box(-2.5, -5, -14, 5, 9, 15, G, 'hidetail').box(-.5, -9, -20, 1, 6, 19, G, 'finleaf').box(-.5, 3, -18, 1, 5, 17, G, 'finleaf')
    r.part('charm').box(-4, -6, -4, 8, 12, 8, T).box(-7, 4, -6, 14, 4, 12, S)
    return m


def ferrox_azur():
    """A ram that is held together by nothing but its magnet: a core that shines, and round it plates and blocks of iron that keep
    their places in the air. No piece touches the next. Each is built round its own middle."""
    m = Model('ferrox_azur', (512, 256)); r = m.root; H, W, G, P = 'ferro', 'filing', 'gunmetal', 'poleN'
    q = r.part('core'); q.box(-5, -5, -5, 10, 10, 10, P).part('co_t', rot=(45, 0, 45)).box(-4.5, -4.5, -4.5, 9, 9, 9, P)
    q = r.part('chest'); q.box(-11, -5, -11, 22, 8, 21, G).box(-8, -8, -8, 16, 4, 16, H).part('ch_f', (0, 6, -12), (12, 0, 0)).box(-9, -8, -3, 18, 17, 6, H).box(-4, -5, -4, 8, 8, 2, P)
    q = r.part('plate'); q.box(-3, -10, -9, 5, 20, 18, G).box(1, -7, -6, 2, 14, 12, H).box(2.4, -2, -4, 1, 4, 8, P)
    q = r.part('hips'); q.box(-10, -6, -9, 20, 12, 18, G).box(-7, -9, -7, 14, 4, 13, H).box(-3, -1, 8, 6, 6, 2, P)
    r.part('spine').box(-5, -3, -3.5, 10, 6, 7, H).box(-2, -6, -2, 4, 4, 4, G)
    r.part('neck').box(-6, -6, -5, 12, 12, 9, W).box(-7, -3, -3, 14, 6, 5, G)
    q = r.part('head'); q.box(-7, -7, -7, 14, 13, 14, G).box(-8, -9, -8, 16, 5, 11, H).box(-5, -3, -16, 10, 8, 9, H).box(-4, -5, -14, 8, 3, 8, G)
    for s_, n in SIDES: q.box(5.4 if s_ > 0 else -8.4, -3.6, -6, 3, 3, 4, P).box(1.4 if s_ > 0 else -3.4, -1.2, -16.6, 2, 2, 1, 'dark')
    r.part('jaw').box(-4, -1.5, -11, 8, 4, 12, G)
    for i, (w, L) in enumerate(((9, 12), (9, 12), (8, 11), (7, 10), (5, 11))):       # a horn in five lengths, the last of them bare pole
        q = r.part(f'horn{i}'); q.box(-w/2, -w/2, -L/2, w, w, L, P if i == 4 else G)
        if i < 4: q.box(-w/2 - 1, -w/2 - 1, -1.5, w + 2, w + 2, 3, H)
    r.part('thigh').box(-5.5, -5.5, -7, 11, 11, 14, G).box(-6.5, -4, -4, 13, 8, 7, H)
    r.part('shin').box(-4, -4, -6, 8, 8, 12, G).box(-2, -5, -4, 4, 2, 8, P)
    r.part('hoof').box(-6, -6, -7, 5, 6, 12, G).box(1, -6, -7, 5, 6, 12, G).box(-5, -9, -5, 10, 4, 9, H)
    r.part('tail').box(-3, -3, -3.5, 6, 6, 7, H)
    q = r.part('charm'); q.box(-8, -2, -2, 16, 5, 5, G).box(-8, -9, -2, 5, 7, 5, 'poleN').box(3, -9, -2, 5, 7, 5, 'poleS')
    return m


def eight(part, name, r, z, d, mat, sq=1.0):
    """An eight-sided barrel lying along z."""
    w = round(r * 1.53); h = round(w * sq)
    part.box(-w/2, -h/2, z, w, h, d, mat).part(name, rot=(0, 0, 45)).box(-w/2, -w/2, z + .15, w, w, d, mat)


def driftback():
    """The ends of a grey snapping turtle the size of an island (mock-up A2). Drawn larger than it is made; and the whole of one, for when it is only passing.
    The numbers are those of the mock-up: x to its left, y up, z the way it looks, from the middle of the piece; 'f' makes model pixels of them."""
    m = Model('driftback', (1024, 512)); r = m.root; K, B, S, I = 'snap', 'snapbrow', 'snapshell', 'beakhorn'
    def lay(q, pre, f, boxes):
        for i, (w, h, d, (x, y, z), style, *turn) in enumerate(boxes):
            W, H, D = (max(1, round(v * f)) for v in (w, h, d)); mat = style if style in RAMPS and style != I else 'turtle'; st = None if mat != 'turtle' else style
            if turn: q.part(f'{pre}{i}', (x*f, -y*f, -z*f), (math.degrees(turn[0]), -math.degrees(turn[1]) if len(turn) > 1 else 0, 0)).box(-W/2, -H/2, -D/2, W, H, D, mat, st)
            else: q.box(x*f - W/2, -y*f - H/2, -z*f - D/2, W, H, D, mat, st)
    two = lambda g: [g(1), g(-1)]
    # the head of the oldest there is, in this one's hide: long and wedged, brows, cheeks, and a beak of horn
    f = 1.35 * 1.22
    lay(r.part('head'), 'hd', f, [(23, 18, 21, (0, 3, 0), K), (17, 8, 18, (0, 13.4, -6), B, .32), (18, 16, 13, (0, 3, 15), K), (13, 17, 10, (0, 1, 25), K), (9, 15, 7, (0, -5, 31), I, .35), (5, 8, 5, (0, -13, 30), I, .6), (6, 3.6, 24, (0, 11.6, 16), B, .2)]
        + two(lambda s: (6, 13, 17, (s*11.6, -2, -1), B, 0, s*.08)) + two(lambda s: (6, 4, 16, (s*9.6, 9.4, 7), B, .16, s*-.2)) + two(lambda s: (6, 6, 15, (s*9, 11, -13), B, .42, s*.35)) + two(lambda s: (1.7, 1.4, 2.4, (s*3.4, 6.8, 29.4), 'dark'))
        + two(lambda s: (1.6, 4.4, 5.4, (s*11.2, 5, 6.6), 'sun')) + two(lambda s: (2.2, 4.6, 1.5, (s*11.2, 5, 6.6), 'dark')))
    lay(r.part('jaw'), 'jw', f, [(19, 6, 22, (0, -9, 6), K), (14, 7, 12, (0, -9, 20), K), (8, 5, 6, (0, -7.4, 27), I, -.3), (12, 2, 22, (0, -5.4, 9), 'gullet')] + two(lambda s: (4, 5, 14, (s*9.6, -9, 2), B)))
    r.part('worm').box(-2.5, -2.5, -4, 5, 5, 8, 'nose')                 # on its tongue. It is not a worm
    f = 1.35
    lay(r.part('neck'), 'nk', f, [(27, 21, 12.4, (0, 0, 4.8), K), (19.4, 25.6, 11, (0, 0, 4.8), K)]); q = r.part('neck_scute'); lay(q, 'ns', f, [(12, 6, 10, (0, 14, 5), S), (6, 6, 6, (0, 18, 4), S, -.4), (3.4, 5, 3.4, (0, 21.6, 2.6), I, -.4)])
    # arms: five pieces each, that bend one after the other. Broad and heavy at the shoulder, flat and broad like a paddle, five blunt claws at the end
    lay(r.part('arm_0'), 'a0', 1., [(23, 20, 41, (0, 0, 17), K), (17, 24, 36, (0, 0, 17), K), (15, 4, 25, (0, 12, 16), S)])
    lay(r.part('arm_1'), 'a1', 1., [(28, 17, 28, (0, 0, 10.8), K), (20, 20, 25, (0, 0, 10.8), K), (18, 4, 17, (0, 10.4, 11), S), (8, 3, 11, (0, 13, 11), S)])
    lay(r.part('arm_2'), 'a2', 1., [(33, 13, 25, (0, 0, 9.6), K), (24, 16, 22, (0, 0, 9.6), K), (20, 3.4, 15, (0, 8.6, 10), S), (9, 3, 9, (0, 11, 10), S)])
    lay(r.part('arm_3'), 'a3', 1., [(34, 10, 22, (0, 0, 8.4), K), (26, 12.6, 20, (0, 0, 8.4), K), (18, 3, 12, (0, 7, 8.4), S)])
    lay(r.part('arm_4'), 'a4', 1., [(30, 8, 14, (0, 0, 5), K), (24, 10, 13, (0, .4, 5), K), (13, 2.6, 8, (0, 5.8, 5), S)] + [(4.4, 4.6, 11 - abs(i - 2) * 1.2, ((i - 2)*6, -.8, 15 - abs(i - 2)*1.8), I, .1, (i - 2)*.13) for i in range(5)])
    for k, (w, d, y) in enumerate(((21, 18, 12.6), (24, 16, 10.4), (22, 13, 8.7)), 1): lay(r.part(f'soft_{k}'), f'so{k}', 1., [(w, 1.4, d, (0, y - 2.4, 21.6*.5 if k == 1 else 9.6 if k == 2 else 8.4), 'lantern')])      # where it is soft: shown while it lies there
    f = 1.35
    lay(r.part('tail'), 'tl', f, [(16, 13, 11.4, (0, 0, 4), K), (11.4, 15, 10.4, (0, 0, 4), K), (11, 4, 9, (0, 8, 4), S), (4, 8, 6, (0, 12.4, 3), S, -.35), (2.4, 4, 3.4, (0, 17, 1.4), I, -.35)])
    lay(r.part('tail_tip'), 'tt', f, [(13, 11, 15, (0, 0, 6), K), (9, 8, 13, (0, 0, 18), K), (9, 4, 12, (0, 6.4, 7), S), (3.4, 7, 5, (0, 9.6, 4), I, -.4), (3, 6, 4.4, (0, 7.4, 15), I, -.4), (5, 5, 9, (0, 0, 27), I)])
    # the rim: a plate, a blunt spike on it, every other one longer
    # in blocks, z = how far out from the middle of the deck. The ground under them: 0 to 10.2, -1 to 12.4, -2 to 13.8, then the sea
    f = 16 / 1.48
    for n, g in (('', 1.), ('_horn', 1.5)):
        lay(r.part('scute' + n), 'r3' + n[1:2], f, [(3.9, .9, 2.5, (0, -1.17, 11.45), S), (2.5, .16, 1.5, (0, -.66, 11.3), S)])
        lay(r.part('scute_low' + n), 'ro' + n[1:2], f, [(4.6, .9, 2.4, (0, -2.17, 13.45), S), (3., .16, 1.4, (0, -1.66, 13.3), S), (2.4, .9, 1.7*g, (0, -2.3, 15), S, -.12), (1.2, .7, 1.2*g, (0, -2.1, 15.5 + g*.5), I, -.12)])
    q = r.part('charm'); q.box(-9, -9, -4, 18, 18, 5, 'turtle', S).box(-6, -6, -7, 12, 12, 4, 'turtle', B).box(-3, -3, -9, 6, 6, 3, 'lantern')
    for i in range(6): q.part(f'cm_{i}', rot=(0, 0, i*60)).box(-4, -13, -2, 8, 6, 3, 'turtle', I)
    return m


def wreckhermit():
    """A crab, broad and heavy even where it is not a shipwreck. What it wears is not here: those are real blocks, put together in earth/Wrecks."""
    m = Model('wreckhermit', (512, 256)); r = m.root; C, I, A = 'oldwine', 'ivory', 'shieldsteel'
    q = r.part('carapace'); q.box(-23, -9, -24, 46, 15, 40, C).box(-18, -13, -20, 36, 6, 30, C).box(-19, 5, -22, 38, 6, 36, I)
    q.part('cp_f', (0, -2, -21), (0, 45, 0)).box(-14, -6, -14, 28, 12, 28, C); q.box(-16, -8, 14, 32, 18, 12, C)
    for i, (x, z) in enumerate(((-18, -17), (-7, -29), (7, -29), (18, -17))): q.part(f'cp_s{i}', (x, -8, z), (-30, x*1.6, 0)).box(-3, -8, -3, 6, 10, 6, C).box(-1.5, -12, -1.5, 3, 5, 3, I)
    for s, n in SIDES:
        q.part(f'cp_w{n}', (s*22, -4, -4), (0, 0, s*24)).box(-5, -5, -16, 10, 9, 32, C)
        for i in range(3): q.part(f'cp_t{n}{i}', (s*27, -3, -14 + i*10), (0, 0, s*70)).box(-2, -7, -2.5, 4, 8, 5, I)
    for i, (x, y, z) in enumerate(((-14, -14.6, -8), (9, -15, -12), (2, -14.4, 2))): q.box(x, y, z, 6, 3, 6, 'greystone')
    q = r.part('coil'); eight(q, 'cl', 12, -13, 15, 'flesh'); q.box(-9, -11, -9, 18, 3, 7, 'flesh'); q = r.part('coil_tip'); eight(q, 'ct', 9, -9, 11, 'flesh'); q.part('ct_h', (0, 0, -8), (0, 45, 0)).box(-5, -5, -5, 10, 10, 10, 'flesh')
    q = r.part('face'); q.box(-10, -7, -8, 20, 13, 12, C).part('fc_p', (0, -6, -7), (20, 0, 0)).box(-7, -3, -9, 14, 5, 12, C); q.box(-7, 2, -11, 14, 5, 5, I)
    r.part('stalk').box(-2, -2, -13, 4, 4, 14, C).box(-4, -4, -19, 8, 8, 7, 'sun').box(-4.4, -4.6, -17, 9, 4, 6, C); r.part('feeler').box(-.5, -.5, -30, 1, 1, 31, C); r.part('palp').box(-2, -2, -10, 4, 5, 11, C).box(-1.5, -1, -14, 3, 3, 5, I)
    limb(r, 'femur', 2.1, 10, 8, C).part('fe_s', (0, -4, -16), (-34, 0, 0)).box(-2, -6, -2, 4, 8, 4, I)
    q = r.part('tibia'); q.box(-3.5, -4, -20, 7, 8, 22, C).box(-2.5, -3, -32, 5, 6, 13, C).box(-1.5, -1.5, -42, 3, 3, 11, I)
    for i in range(2): q.part(f'tb_s{i}', (0, -3, -8 - i*10), (-40, 0, 0)).box(-1.5, -5, -1.5, 3, 6, 3, I)
    limb(r, 'arm', 1.7, 11, 9, C); limb(r, 'wrist', 1.5, 13, 10, C).part('wr_s', (0, -6, -12), (-24, 0, 0)).box(-3, -7, -3, 6, 8, 6, C)
    # the crusher: short, and as wide as a door. It is what it hides behind
    q = r.part('claw_l'); q.box(-17, -14, -24, 34, 28, 28, A).part('cw_o', (0, 0, -8), (0, 0, 45)).box(-15, -15, -12, 30, 30, 22, A); q.box(-13, -17, -20, 26, 4, 20, A)
    q.box(2, -11, -42, 15, 22, 20, A).box(0, -8, -40, 4, 16, 17, I)
    for i, (x, z) in enumerate(((-10, -18), (0, -20), (10, -18), (-6, -7), (6, -7))): q.box(x - 3, -20, z, 6, 5, 6, I)
    for i in range(3): q.part(f'cw_k{i}', (17, -7 + i*7, -28 + i*2), (0, 0, 90)).box(-2, -5, -2.5, 4, 7, 5, I)
    q = r.part('finger_l'); q.box(-9, -9, -23, 13, 18, 26, A).box(2, -7, -21, 4, 14, 17, I).box(-7, -12, -18, 9, 4, 16, A)
    # the cutter: long, thin, and toothed on the inside like a trap
    q = r.part('claw_r'); q.box(-7, -6, -22, 14, 12, 26, C).box(-5, -9, -17, 10, 4, 18, C)
    q.part('cr_a', (-5, 0, -20), (0, 5, 0)).box(-3, -5, -24, 6, 10, 26, C).part('cr_b', (0, 0, -23), (0, -9, 0)).box(-2.5, -4, -20, 5, 8, 22, C).part('cr_c', (0, 0, -19), (0, -14, 0)).box(-1.5, -2.5, -13, 3, 5, 15, I)
    for i in range(5): q.part(f'cr_t{i}', (-2.6 + (i > 2)*.6, 0, -25 - i*8), (0, 45, 0)).box(-1.5, -2, -5.5 if i % 2 else -4.5, 3, 4, 6, I)
    q = r.part('finger_r'); q.box(-3, -4, -22, 6, 8, 25, C).part('fr_b', (0, 0, -21), (0, 8, 0)).box(-2.5, -3, -20, 5, 6, 22, C).part('fr_c', (0, 0, -19), (0, 14, 0)).box(-1.5, -2, -12, 3, 4, 14, I)
    for i in range(4): q.part(f'fr_t{i}', (-2.4, 0, -10 - i*8), (0, -45, 0)).box(-1.5, -1.5, -5, 3, 3, 6, I)
    r.part('link').box(-1.5, -.5, -7, 3, 1, 8, 'iron')
    r.part('anchor').box(-2, -2, -16, 4, 4, 30, 'iron').box(-11, -2, -18, 22, 4, 5, 'iron').box(-9, -2, 8, 18, 4, 3, 'wood')
    r.part('charm').box(-4, -4, -14, 8, 8, 20, 'iron').box(-6, 0, -6, 12, 6, 10, 'wood')
    return m


BLADES = ((15, 12, 4.4, ((.75, 4.5),)), (15, 14, 4, ((.25, 6), (.75, 6))), (14, 11, 3.6, ((.25, 5.5), (.75, 5))), (11, 7, 3, ((.45, 4),)))      # long, wide, thick, teeth: how far along, how long
def cratershear():
    """An antlion as long as a dune worm, with something of the bobbit worm. Everything called 'pearl' is nearly white and gets its colour in the game (moon/ShearBody)."""
    m = Model('cratershear', (512, 256)); r = m.root; P = 'pearl'
    r.part('seg').box(-11, -9, -28, 22, 18, 30, P); r.part('seg_back').box(-7, -11, -27, 14, 4, 27, P); r.part('spot').box(-3.8, -3.2, -2.6, 7.6, 6.4, 4, 'spot').box(-2.6, -2, -3.8, 5.2, 4, 2, 'spot')
    r.part('head').box(-18, -6, -12, 36, 12, 24, P)
    q = r.part('head_back'); q.box(-16, -9, -10, 32, 5, 20, P).part('hb_b', (0, -7, -10), (16, 0, 0)).box(-12, -1, -9, 24, 4, 11, P)
    q = r.part('mouth'); q.box(-9, -3, -13, 18, 8, 3, 'dark').box(-6.5, -1.5, -13.6, 13, 6, 2, 'gullet')
    q = r.part('lipup'); q.box(-12, -3, -6, 24, 4, 8, 'pearl').box(-8, -2.6, -10, 16, 4, 5, 'pearl').box(-4, -2.2, -13, 8, 4, 4, 'pearl')
    for s, n in SIDES:                                         # below, two that open to the sides; the hinge is on the outside
        q = r.part(f'flap_{n}'); q.box(-10 if s > 0 else -.5, -1.5, -9, 10, 5, 11, 'pearl').box(-9 if s > 0 else 0, -1.9, -7.6, 9, 2, 9, 'gullet')
        q.part(f'fl_n{n}', (-s*4.6, .8, -8.6), (0, s*16, 0)).box(-4.4, -2, -4, 8.8, 4, 5, 'pearl')
        for i in range(3): q.part(f'ft_{n}{i}', (-s*9.3, -.6, -7.5 + i*3.4), (0, 0, -s*16)).box(-1.6 if s > 0 else -.6, -1, -1, 2.2, 2, 2, 'ivory')
    r.part('palp_a').box(-1.6, -1.6, -9, 3.2, 3.2, 10, 'clear'); r.part('palp_b').box(-1.2, -1.2, -7, 2.4, 2.4, 8, 'clear'); r.part('palp_c').box(-.8, -.8, -4, 1.6, 1.6, 5, 'ivory')
    r.part('feeler_a').box(-1.2, -1.2, -7, 2.4, 2.4, 8, P); r.part('feeler_b').box(-1, -1, -7, 2, 2, 8, 'clear'); r.part('feeler_c').box(-.7, -.7, -7, 1.4, 1.4, 8, 'clear')
    for s, n in SIDES:                                         # two saws, one lies over the other
        for j, (L, w, t, teeth) in enumerate(BLADES):
            q = r.part(f'blade{j}_{n}'); q.box(-w / 2, -t * .55, -L, w, t * .7, L + 1.5, 'crust').box(-w * .4, t * .15, -L + .6, w * .8, t * .4, L, 'soft')      # an arm of a star crawler: crust above, suckers below
            if j == 0: q.box(-w * .62, -t * .8, -4, w * 1.24, t * 1.2, 8, 'crust')
            e = r.part(f'edge{j}_{n}'); e.part(f'dg{n}{j}', (-s * w * .5, -t * .15, 0), (0, 0, 45)).box(-1.9, -1.9, -L + .4, 3.8, 3.8, L, 'diamond')       # and ground to a diamond edge
            for z, l in teeth: e.part(f'bt{n}{j}{int(z * 100)}', (-s * w * .5, -t * .15, -L * z), (0, s * 62, 0)).part(f'bu{n}{j}{int(z * 100)}', rot=(0, 0, 45)).box(-l * .2, -l * .2, -l, l * .4, l * .4, l + 1, 'diamond')
        q = r.part(f'point_{n}'); q.part(f'pu_{n}', rot=(0, 0, 45)).box(-2.1, -2.1, -6, 4.2, 4.2, 7, 'diamond'); q.part(f'pt_{n}', (0, 0, -5.5), (0, s * 14, 45)).box(-1.2, -1.2, -7, 2.4, 2.4, 8, 'diamond')
    q = r.part('charm'); q.box(-7, -7, -7, 14, 14, 14, P).part('ch_a', rot=(45, 20, 0)).box(-7, -7, -7, 14, 14, 14, 'spot')
    return m


SPANS = ((14, 13, 13, 7), (14, 11, 12, 6), (14, 9, 10, 5), (13, 6, 8, 4), (11, 4, 5, 3))      # long, chord ahead, chord behind, thick
def crescent_ray():
    """A phantom that has grown up: a ray, dark above and the night sky below, with the moon's light along its edge. 'lunar' has no colour of its own; that comes from the game (moon/RayBody)."""
    m = Model('crescent_ray', (512, 256)); r = m.root; L = 'lunar'
    r.part('torso').box(-9, -8, -12, 18, 14, 26, L).box(-7, -10, -8, 14, 4, 20, L).box(-5, -11, 2, 10, 4, 12, L); r.part('belly').box(-7, 5, -10, 14, 3, 22, 'starry')
    r.part('head').box(-6, -5, -8, 12, 7, 9, L).box(-4.6, -6.4, -6, 9, 3, 7, L); r.part('jaw').box(-5, 0, -8, 10, 2, 8, L).box(-4, -.8, -7.4, 8, 1, 6, 'gullet')
    r.part('eye').box(-1, -1.3, -2.4, 2, 2.6, 4.8, 'spot'); r.part('dot').box(-1, -1, -1, 2, 2, 2, 'spot')
    for s, n in SIDES:
        q = r.part(f'lobe_{n}'); q.box(-1.6, -3, -9, 3.2, 6, 10, L).part(f'lb_{n}', (0, 0, -8.4), (0, s * 22, 0)).box(-1.2, -2.2, -8, 2.4, 4.4, 9, L)
        for i, (l, a, c, t) in enumerate(SPANS):
            x = 0 if s > 0 else -l
            r.part(f'wing{i}_{n}').box(x - 1, -t / 2, -a, l + 2, t, a + c, L).box(x, -t / 2 - 1.2, -a + 1, l, t * .6 + 1, int((a + c) * .5), L)
            r.part(f'rim{i}_{n}').box(x, -t / 2 + .4, -a - 2.4, l, max(2, t - 2), 3, 'spot')
            r.part(f'night{i}_{n}').box(x - .5, t / 2 - .4, -a + .6, l + 1, 1.4, a + c - 1.2, 'starry')      # its belly side is the sky
            q = r.part(f'stars{i}_{n}'); rng = np.random.default_rng(i * 2 + (s > 0) + 3)
            for k in range(2): q.box(x + 2 + rng.random() * (l - 5), t / 2 + .7, -a * .7 + (k + rng.random()) * (a + c) * .4, 2 - k, .8, 2 - k, 'spot')
    r.part('tail').box(-2, -2, -14, 4, 4, 15, L)
    q = r.part('tail_blade')
    for i in range(-2, 3): a = i * 26; q.part(f'tb_{i + 2}', (math.sin(math.radians(a)) * 12, 0, -14 + math.cos(math.radians(a)) * 12), (0, a, 0)).box(-3.4, -.8, -(3 - abs(i)) * 1.3, 6.8, 1.6, (3 - abs(i)) * 2.6, 'spot')
    q = r.part('charm')
    for i in range(-3, 4): a = i * 24; q.part(f'ch_{i + 3}', (math.sin(math.radians(a)) * 9, -math.cos(math.radians(a)) * 9 + 3, 0), (0, 0, a)).box(-2.4, -(4 - abs(i)) * .9, -1.5, 5, (4 - abs(i)) * 1.8, 3, 'spot')
    return m


ALL = {things: 'ThingsGeometry', dire_mole: 'DireMoleGeometry', toxolotl: 'ToxolotlGeometry', ferrox_azur: 'FerroxAzurGeometry', driftback: 'DriftbackGeometry', wreckhermit: 'WreckhermitGeometry', cratershear: 'CratershearGeometry', crescent_ray: 'CrescentRayGeometry'}
SKINS = {ferrox_azur: {'_azur': {'ferro': 'azur', 'poleN': 'poleS'}}}      # and these in other materials

# the piece of each that makes its trophy's picture: which piece, how it is turned, how large, its middle, and a turn in the picture
CHARMS = {'crescent_ray': (0, 0, .75, (0, 0, 0), 0), 'cratershear': (24, 20, .8, (0, 0, 0), 0), 'wreckhermit': (58, 22, .58, (0, 1, -3), 0), 'driftback': (24, -62, .62, (0, 0, -4), 0), 'ferrox_azur': (0, 4, .66, (0, -2, 0), 0), 'toxolotl': (35, 24, .82, (0, 0, 0), 0)}
