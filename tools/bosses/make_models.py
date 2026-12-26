"""Every model of the mod. Run: python3 tools/bosses/make_models.py  (previews go to tools/bosses/preview)"""
import os, sys
from PIL import Image
sys.path.insert(0, os.path.dirname(__file__))
from modelkit import Model
import bestiary
ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../..')
TEX = os.path.join(ROOT, 'src/main/resources/assets/quicreate/textures/entity/boss')
JAVA = os.path.join(ROOT, 'src/main/java/IGoByJake/quicreate/boss/client/model')
SIDES = ((1, 'l'), (-1, 'r'))


def octa(part, name, r, z, d, mat, sq=1.0):
    w = round(r * 1.53); h = round(w * sq)
    part.box(-w/2, -h/2, z, w, h, d, mat).part(name, rot=(0, 0, 45)).box(-w/2, -w/2, z + .15, w, w, d, mat)


def dredge_head():
    """Built round 0,0,0, facing -z. Three drill petals close to a point and open on a furnace."""
    m = Model('dredge_head', (256, 256)); h = m.root.part('head')
    octa(h, 'skull', 13, -8, 20, 'gunmetal'); octa(h, 'collar', 15, 8, 5, 'bronzed'); octa(h, 'brow', 14.5, -11, 4, 'bronzed')
    h.box(-6, -6, -13, 12, 12, 4, 'ember').part('throat', rot=(0, 0, 45)).box(-6, -6, -12.6, 12, 12, 4, 'ember')
    for i in range(3):
        q = h.part(f'arm{i}', rot=(0, 0, i*120)).part(f'petal{i}', (0, -9, -11), (17, 0, 0))
        q.box(-8, -3, -10, 16, 6, 11, 'gunmetal')
        q.part(f'blade{i}', (0, .5, -10), (0, 45, 0)).box(-6, -3, -6, 12, 5, 12, 'gunmetal')
        q.part(f'point{i}', (0, 4, -18), (24, 45, 0)).box(-4, -2, -4, 8, 4, 8, 'harbor')
        q.box(-1.5, -5, -13, 3, 3, 13, 'bronzed').box(-5, 3, -8, 10, 1, 7, 'ember')
    for s, n in SIDES:
        for i in range(3): h.box(s*10.6 - .5, -6 + i*4, -6 + i*3, 1, 2, 6, 'ember')
        f = h.part(f'fin_{n}', (s*8, -9, 4), (28, s*22, s*38)); f.box(-1.5, -16, -1, 3, 18, 8, 'bronzed').part(f'fin_tip_{n}', (0, -15, 3), (45, 0, 0)).box(-1, -5, -5, 2, 10, 10, 'gunmetal')
    return m


def dredge_segment():
    m = Model('dredge_segment', (128, 128)); b = m.root.part('segment')
    octa(b, 'barrel', 10, -10, 20, 'gunmetal'); octa(b, 'band', 11.5, -3, 6, 'bronzed')
    octa(b, 'seam', 8.5, -12, 3, 'ember')
    p = b.part('stack', (0, -9, 2), (-26, 0, 0)); p.box(-2, -9, -3, 4, 10, 7, 'harbor').box(-1, -9.6, -2, 2, 1, 5, 'ember')
    for s, n in SIDES: b.part(f'vane_{n}', (s*8.5, 3, 1), (0, s*24, s*20)).box(0 if s > 0 else -7, -1, -4, 7, 2, 9, 'bronzed')
    return m


def dredge_tail():
    m = Model('dredge_tail', (128, 128)); b = m.root.part('tail')
    octa(b, 'barrel', 8, -10, 10, 'gunmetal'); octa(b, 'mid', 6, 0, 9, 'bronzed'); octa(b, 'seam', 6.5, -12, 3, 'ember')
    for i in range(3):
        q = b.part(f'hook_arm{i}', rot=(0, 0, i*120)).part(f'hook{i}', (0, -3, 7), (-34, 0, 0)); q.box(-2, -2, 0, 4, 4, 13, 'gunmetal')
        q.part(f'hook_tip{i}', (0, 0, 12), (-62, 0, 0)).box(-1.5, -1.5, 0, 3, 3, 9, 'harbor')
    return m


def triceratops():
    """The Captive Fossil, in loose pieces, each built round its own joint: -z runs along it, -y is its back. 107 boxes."""
    m = Model('captive_fossil', (512, 256)); m.seed = 'forlorn_fossil'; r = m.root
    q = r.part('chest'); q.box(-5, -13, -18, 10, 10, 40, 'fold').box(-4, 15, -14, 8, 5, 26, 'fold')
    for i in range(3): q.part(f'ch_fin{i}', (0, -12, -11 + i*12), (-22, 0, 0)).box(-1.5, -11 + abs(i-1)*2, -3, 3, 12, 6, 'fold')
    for s, n in SIDES:
        for i, (up, lo) in enumerate(((17, 15), (20, 19), (20, 19), (17, 15))):
            u = q.part(f'rib_{n}{i}', (s*4, -11, -13 + i*10.5), (0, 0, s*-56)).box(-2, 0, -2.5, 4, up, 5, 'fbone'); u.part(f'rib_low_{n}{i}', (0, up-1, 0), (0, 0, s*60)).box(-1.5, 0, -2, 3, lo, 4, 'fbone')
        q.part(f'blade_{n}', (s*13, -9, -12), (22, 0, s*-14)).box(-2, -6, -6, 4, 24, 12, 'fold')
    q = r.part('vertebra'); q.box(-4.5, -4.5, -8, 9, 9, 16, 'fold').part('vt_fin', (0, -4, 0), (-20, 0, 0)).box(-1.5, -9, -3, 3, 10, 6, 'fold')
    for s, n in SIDES: q.part(f'vt_rib_{n}', (s*4, -2, 0), (0, 0, s*-62)).box(-1.5, 0, -2, 3, 14, 4, 'fbone')
    q = r.part('hips'); q.box(-6, -9, -14, 12, 12, 28, 'fold')
    for i in range(2): q.part(f'hp_fin{i}', (0, -8, -6 + i*11), (-20, 0, 0)).box(-1.5, -10, -3, 3, 11, 7, 'fold')
    for s, n in SIDES: q.part(f'hp_{n}', (s*7, -6, 0), (0, s*8, s*-24)).box(-2, -6, -17, 5, 17, 32, 'fbone')
    q = r.part('neck'); q.box(-6, -6, -17, 12, 12, 19, 'fold').part('nk_fin', (0, -5, -7), (-24, 0, 0)).box(-1.5, -8, -3, 3, 9, 6, 'fold')
    q = r.part('skull'); q.box(-10, -10, -16, 20, 15, 20, 'fbone').part('sk_snout', (0, -2, -17), (0, 45, 0)).box(-8, -5, -8, 16, 10, 16, 'fbone')
    q.part('sk_beak', (0, -1, -26), (0, 45, 0)).box(-5, -4, -5, 10, 12, 10, 'fold'); q.part('sk_crest', (0, -9, 1), (-38, 0, 0)).box(-13, -17, -2, 26, 18, 4, 'fold').box(-8, -21, -1.5, 16, 5, 3, 'fbone')
    for s, n in SIDES:
        q.box(8 if s > 0 else -11, -7, -13, 3, 7, 8, 'dark').box(9.6 if s > 0 else -11.6, -5, -11, 2, 3, 4, 'amber'); q.part(f'sk_stump_{n}', (s*7, -9, -9), (-46, s*-10, 0)).box(-3, -10, -3, 6, 11, 6, 'fold')
        for i in range(2): q.part(f'sk_tooth_{n}{i}', (s*(7.6 - i*1.6), 4.5, -6 - i*6), (0, 45, 0)).box(-1.5, 0, -1.5, 3, 4, 3, 'fmask')
    q = r.part('jaw'); q.box(-8, 0, -3, 16, 5, 5, 'fold').box(-8, 0, -20, 4, 5, 18, 'fold').box(4, 0, -20, 4, 5, 18, 'fold')
    for s, n in SIDES: q.part(f'jw_hook_{n}', (s*6, 0, -18), (18, s*20, 0)).box(-1.5, -5, -1.5, 3, 7, 3, 'fmask')
    # what it wears: a broad collar of gold and blue glass, and the stone. While it has its face the stone is down its gullet, in no more than its setting
    q = r.part('collar')
    for i in range(8): q.part(f'cl_{i}', rot=(0, 0, i*45)).box(-5, -14, -3, 10, 5, 6, 'gilt' if i % 2 else 'inlay').box(-3.5, -16.5, -2, 7, 3, 4, 'inlay' if i % 2 else 'gilt')
    q = r.part('gem'); ankh(q, 'gm', 0.62)
    q = r.part('gorget'); ankh(q, 'gg', 1.2)
    for s, n in SIDES: q.part(f'gg_chain_{n}', (s*4, -10, 0), (-14, 0, s*32)).box(-1.5, -15, -1.5, 3, 16, 3, 'gilt').box(-2, -8, -2, 4, 3, 4, 'inlay')
    r.part('humerus').box(-4.5, -5, -23, 9, 10, 24, 'fbone').box(-6, -7, -6, 12, 13, 10, 'fbone'); r.part('ulna').box(-4, -4.5, -22, 8, 9, 23, 'fbone').part('ul_spur', (0, 3, 0), (-30, 0, 0)).box(-2.5, -2, -2, 5, 8, 5, 'fold')
    r.part('thigh').box(-5, -6, -24, 10, 12, 26, 'fbone').box(-6.5, -7.5, -5, 13, 14, 9, 'fbone'); r.part('shin').box(-4.5, -5, -21, 9, 10, 22, 'fbone'); r.part('hock').box(-4.5, -4.5, -10, 9, 9, 12, 'fold')
    q = r.part('foot'); q.box(-7, -7, -6, 14, 7, 13, 'fold')
    for i in (-1, 0, 1): q.part(f'ft_toe{i+1}', (i*4.7, -2, -6), (0, i*-14, 0)).box(-2, -2.6, -5, 4, 5, 7, 'fmask')
    q = r.part('tailbone'); q.box(-4.5, -4.5, -14, 9, 9, 15, 'fold').part('tb_fin', (0, -4, -6), (-24, 0, 0)).box(-1.5, -6, -2.5, 3, 7, 6, 'fold')
    q = r.part('tailtip'); q.box(-3, -3, -12, 6, 6, 13, 'fold')
    for i, (z, a) in enumerate(((-6, 34), (-11, 30))):
        for s, n in SIDES: q.part(f'tt_spike_{n}{i}', (s*2, -1, z), (0, s*-24, s*(90 - a))).box(-1.5, -12, -1.5, 3, 13, 3, 'fmask')
    # its face: turned plates that narrow to a beak, under two brow horns and a frill of three with a worn plate on each
    k = r.part('face').part('fmask', (0, -15, -20), (-10, 0, 0))
    k.part('plate_main', (0, 0, 0), (0, 0, 45)).box(-19, -19, -4, 38, 38, 8, 'fmask'); k.part('plate_brow', (0, -14, -1), (10, 0, 0)).box(-25, -8, -4, 50, 15, 9, 'fmask')
    k.part('plate_chin', (0, 17, -4), (-20, 0, 45)).box(-7, -7, -5, 14, 14, 9, 'fold')
    k.part('ridge', (0, -2, -3), (0, 45, 0)).box(-5, -17, -5, 10, 34, 10, 'fmask'); k.part('nose_horn', (0, 5, -8), (28, 45, 0)).box(-3, -12, -3, 6, 13, 6, 'fold').part('nose_horn2', (0, -11, 0), (8, 0, 0)).box(-2, -8, -2, 4, 8, 4, 'fmask')
    for s, n in SIDES:
        c = k.part(f'cheek_{n}', (s*21, -1, 3), (0, s*-26, 0)); c.part(f'cheek_plate_{n}', rot=(0, 0, 45)).box(-10, -10, -3, 20, 20, 6, 'fmask'); c.part(f'cheek_spur_{n}', (s*13, 5, 1), (0, 0, s*-38)).box(-3, 0, -2, 6, 13, 5, 'fold')
        k.box(11 if s > 0 else -21, -10.4, -5.6, 10, 6, 2, 'dark').box(13 if s > 0 else -19, -9.4, -6.4, 6, 4, 2, 'amber')
        hb = k.part(f'horn_{n}', (s*17, -20, -2), (-46, s*-14, 0)).box(-4.5, -12, -4.5, 9, 15, 9, 'fold').part(f'horn_b_{n}', (0, -11, 0), (16, 0, s*8)).box(-3.5, -13, -3.5, 7, 14, 7, 'fbone'); hb.part(f'horn_c_{n}', (0, -12, 0), (12, 0, s*8)).box(-2, -11, -2, 4, 12, 4, 'fmask')
    fr = k.part('frill', (0, -10, 8), (-24, 0, 0))
    for i, a in enumerate((-66, -33, 0, 33, 66)): L = (27, 30, 32, 30, 27)[i]; q = fr.part(f'frill{i}', rot=(0, 0, a)).box(-10, -L, -2, 20, L, 4, 'fbone'); q.part(f'scute{i}', (0, -L + 1, 0), (0, 0, 45)).box(-5.5, -5.5, -3, 11, 11, 6, 'fmask')
    return m


def ankh(q, n, k):
    """The ankh it wears: a loop round a glowing stone, two arms that widen, a stone where they meet, a foot. In the middle of the piece is the loop's stone."""
    def b(x, y, z, w, h, d, c, to=q): return to.box(x*k, y*k, z*k, w*k, h*k, d*k, c)
    b(-4, -4, -3.2, 8, 8, 5, 'sard'); b(-6, -9, -2, 12, 3.4, 4, 'gilt'); b(-9, -6, -2, 3.4, 12, 4, 'gilt'); b(5.6, -6, -2, 3.4, 12, 4, 'gilt'); b(-6, 5.4, -2, 12, 3, 4, 'gilt')
    b(-3, 8, -2.6, 6, 6, 5, 'sard'); b(-12, 8.6, -2, 9, 5, 4, 'gilt'); b(3, 8.6, -2, 9, 5, 4, 'gilt'); b(-15, 7.2, -2.4, 4, 7.8, 5, 'gilt'); b(11, 7.2, -2.4, 4, 7.8, 5, 'gilt')
    b(-2.5, 14, -2, 5, 9, 4, 'gilt'); b(-4.5, 22, -2.4, 9, 4, 5, 'gilt')
    return q


def face_pieces():
    """What it breaks into: five shards that fly, tumble and go to dust. The ground is y = 24."""
    m = Model('face_pieces', (256, 64)); r = m.root
    for s, i in ((1, 0), (-1, 1)):
        r.part(f'piece{i}', (0, 24, 0)).part(f'fp_horn{i}', (0, 2, 0), (-10, 0, s*14)).box(-5, -26, -5, 10, 28, 10, 'fmask')
        r.part(f'piece{i+2}', (0, 24, 0)).part(f'fp_frill{i}', (0, 2, 0), (-8, 0, s*-10)).box(-14, -26, -3, 28, 28, 6, 'fmask')
    r.part('piece4', (0, 24, 0)).part('fp_beak', (0, 0, 0), (-14, 0, 0)).box(-11, -22, -4, 22, 24, 8, 'fmask')
    return m


def rib_spike():
    """A bone breaking out of the ground: three blocks, each smaller. The ground is y = 24."""
    m = Model('rib_spike', (64, 64)); m.root.part('rib', (0, 25, 0)).box(-4, -11, -4, 8, 12, 8, 'fmask').box(-3, -20, -3, 6, 9, 6, 'fmask').box(-1.5, -28, -1.5, 3, 8, 3, 'fbone')
    return m


def rat_king():
    """Loose pieces like the fossil's. A fat old rat gone over to the sculk: it grows through the pelt and stands up as a crown."""
    m = Model('rat_king', (256, 256)); r = m.root
    q = r.part('chest'); q.box(-11, -8, -13, 22, 17, 25, 'pelt').part('ch_round', (0, 1, -1), (0, 0, 45)).box(-10, -10, -11, 20, 20, 21, 'pelt'); q.box(-8, 8, -10, 16, 5, 20, 'skin')
    q.part('ch_moss', (0, -8, 0), (0, 0, 0)).box(-6, -2, -10, 12, 4, 20, 'sculk'); q.box(-4, -1, -15, 8, 7, 4, 'echo')
    for i in range(3): q.part(f'ch_spine{i}', (0, -9, -7 + i*8), (-28, 0, 0)).box(-1.5, -8 + i, -1.5, 3, 9, 3, 'ash')
    q = r.part('vertebra'); q.box(-12, -7, -5, 24, 18, 11, 'pelt').part('vt_round', (0, 2, 0), (0, 0, 45)).box(-11, -11, -4.6, 22, 22, 10, 'pelt'); q.box(-9, 10, -5, 18, 6, 11, 'skin'); q.box(-4, -9, -3, 8, 3, 6, 'sculk').part('vt_spine', (0, -8, 0), (-24, 0, 0)).box(-1, -6, -1, 2, 7, 2, 'ash')
    q = r.part('hips'); q.box(-13, -9, -11, 26, 20, 24, 'pelt').part('hp_round', (0, 0, 1), (0, 0, 45)).box(-11.5, -11.5, -9, 23, 23, 20, 'pelt'); q.box(-9, 9, -10, 18, 5, 19, 'skin'); q.box(-6, -12, -8, 12, 4, 15, 'sculk')
    for s, n in SIDES: q.part(f'hp_bloom_{n}', (s*11, -8, 3), (0, 0, s*38)).box(-3, -2, -4, 6, 3, 8, 'sculk').box(-2, -3, -2, 4, 2, 4, 'echo')
    q = r.part('neck'); q.box(-5.5, -5.5, -13, 11, 11, 15, 'pelt')
    q = r.part('ruff'); q.part('rf', rot=(0, 0, 45)).box(-7, -7, -7, 14, 14, 8, 'pelt'); q.part('rf_b').box(-7.5, -7.5, -5, 15, 15, 6, 'pelt')
    # long wedge of a head; the snout is turned boxes so it runs to a point
    q = r.part('head'); q.box(-7, -7, -10, 14, 12, 13, 'pelt').box(-9, -2, -9, 18, 8, 10, 'pelt').box(-5, -4, -19, 10, 8, 10, 'pelt').part('hd_snout', (0, 0, -19), (0, 45, 0)).box(-4.5, -3.5, -4.5, 9, 7, 9, 'pelt').part('hd_nose', (-4.5, -1, -4.5)).box(-1.5, -1.5, -1.5, 4, 4, 4, 'skin')
    q.box(-5, -8.5, -8, 10, 2, 10, 'sculk')
    for s, n in SIDES:
        q.box(4 if s > 0 else -7.6, -4, -11, 4, 3, 3, 'dark').box(5 if s > 0 else -7.9, -3.4, -11.6, 3, 2, 2, 'echo')
        e = q.part(f'hd_ear_{n}', (s*6, -6, 0), (-14, s*-24, s*34)); e.box(-4, -9, -1, 8, 10, 2, 'pelt').box(-3, -8, -1.5, 6, 8, 1, 'skin')
        for i in range(3): q.part(f'hd_whisk_{n}{i}', (s*3.5, 1 + i*.8, -20), (0, s*(16 + i*14), s*(-12 + i*12))).box(0 if s > 0 else -11, 0, 0, 11, 1, 1, 'ash')
    q = r.part('jaw'); q.box(-3.5, -1, -17, 7, 3, 18, 'pelt').box(-3, -6, -18.4, 2.6, 7, 2.4, 'catalyst').box(.4, -6, -18.4, 2.6, 7, 2.4, 'catalyst')
    q = r.part('incisor'); q.box(-2.3, -1.7, -14, 4.6, 3.4, 15, 'catalyst').part('in_edge', (0, 0, -14), (0, 45, 0)).box(-1.6, -1.2, -1.6, 3.2, 2.4, 3.2, 'catalyst')
    # the crown: ribs of a shrieker, with an echo shard burning between them
    q = r.part('crown')
    for i in range(7): q.part(f'cr_{i}', rot=(0, i*360/7, 0)).part(f'cr_rib{i}', (0, 0, -6), (18, 0, 0)).box(-1.5, -9 - (i % 2)*3, -1, 3, 10 + (i % 2)*3, 2, 'ash')
    q.box(-5, -2, -5, 10, 3, 10, 'sculk').part('cr_shard', (0, -8, 0), (0, 45, 20)).box(-1.5, -5, -1.5, 3, 10, 3, 'echo')
    q = r.part('humerus'); q.box(-3, -4, -15, 6, 8, 16, 'pelt').box(-4, -5, -5, 8, 10, 8, 'pelt')
    q = r.part('ulna'); q.box(-2.5, -2.5, -15, 5, 5, 16, 'pelt')
    q = r.part('thigh'); q.box(-4, -6, -16, 8, 12, 17, 'pelt'); q = r.part('shin'); q.box(-2.5, -3, -16, 5, 6, 17, 'pelt'); q = r.part('hock'); q.box(-2, -2, -11, 4, 4, 13, 'skin')
    for nm, w, d in (('hand', 5, 6), ('foot', 6, 12)):
        q = r.part(nm); q.box(-w/2, -3, -d/2, w, 3, d, 'skin')
        for i in range(4): q.part(f'{nm}_toe{i}', ((i - 1.5)*1.7, -1, -d/2), (0, (i - 1.5)*-13, 0)).box(-.7, -1, -5, 1, 2, 5, 'skin').box(-1, -1.4, -9, 2, 2.2, 5, 'catalyst').box(-.6, -.6, -11, 1.2, 1.2, 3, 'catalyst')
    r.part('tailbone').box(-2, -2, -7, 4, 4, 8, 'skin'); r.part('tailmoss').box(-2, -2, -7, 4, 4, 8, 'skin').box(-2.5, -3, -6, 5, 2, 5, 'sculk')
    r.part('tailtip').box(-1, -1, -7, 2, 2, 8, 'skin')
    return m


def sculk_rat():
    m = Model('sculk_rat', (128, 64)); b = m.root.part('body', (0, 16, 1)); b.box(-3.5, -4, -6, 7, 7, 13, 'pelt').box(-4.5, -4.5, -1, 9, 8, 8, 'pelt').box(-3, -5.5, -3, 6, 2, 9, 'sculk')
    b.part('back', (0, -1, 2), (0, 0, 45)).box(-3, -3, -6, 6, 6, 11, 'pelt'); b.part('bloom', (1, -5, 3), (0, 20, 12)).box(-1.5, -2, -1.5, 3, 2, 3, 'echo')
    h = b.part('head', (0, -2, -7)).box(-3, -3, -5, 6, 6, 6, 'pelt').box(-2, -1, -9, 4, 3, 4, 'pelt'); h.part('nose', (0, .4, -9), (0, 45, 0)).box(-1, -1, -1, 2, 2, 2, 'skin')
    for s, n in SIDES:
        h.box(1.5 if s > 0 else -3.5, -1.5, -5.4, 2, 1, 1, 'echo'); h.part(f'ear_{n}', (s*2.4, -2.2, -1), (-10, s*-20, s*22)).box(-2, -4, -.5, 4, 4, 1, 'skin')
        for f, z in (('f', -4), ('h', 5)):
            l = b.part(f'leg_{f}{n}', (s*3, 1, z)); l.box(-1.5, 0, -1.5, 3, 4, 3, 'pelt').part(f'low_{f}{n}', (0, 3.5, 0)).box(-1, 0, -1, 2, 3, 2, 'skin').box(-1, 2.5, -3, 2, 1, 4, 'skin')
    h.part('jaw', (0, 2, -4), (8, 0, 0)).box(-1.5, 0, -4, 3, 1, 5, 'pelt'); h.box(-1, 1.5, -8.8, 2, 3, 1, 'ash')
    b.part('tail', (0, 0, 7), (-8, 0, 0)).box(-1, -1, 0, 2, 2, 8, 'skin').part('tail2', (0, 0, 8), (14, 0, 0)).box(-.5, -.5, 0, 1, 1, 9, 'skin')
    return m


def sculk_spur():
    """What its bite drags up. The ground is y = 24."""
    m = Model('sculk_spur', (64, 64)); b = m.root.part('blade', (0, 24, 0), (-14, 0, 0)); b.box(-3, -11, -3, 6, 13, 6, 'sculk').part('sp_mid', (0, -10, 0), (8, 45, 0)).box(-2, -9, -2, 4, 10, 4, 'sculk').part('sp_tip', (0, -8, 0), (6, 0, 0)).box(-1.5, -6, -1.5, 3, 7, 3, 'echo')
    for i, (x, a, h) in enumerate(((-4, -26, 9), (4, 30, 7))): b.part(f'sp_side{i}', (x, 0, 1), (8, 0, a)).box(-1.5, -h, -1.5, 3, h + 2, 3, 'ash')
    return m


if __name__ == '__main__':
    prev = os.path.join(ROOT, 'tools/bosses/preview')
    for d in (TEX, JAVA, prev): os.makedirs(d, exist_ok=True)
    for fn, cls in ((triceratops, 'FossilGeometry'), (face_pieces, 'FacePieceGeometry'), (rib_spike, 'RibSpikeGeometry'),
                    (dredge_head, 'DredgeHeadGeometry'), (dredge_segment, 'DredgeSegmentGeometry'), (dredge_tail, 'DredgeTailGeometry'),
                    (rat_king, 'RatKingGeometry'), (sculk_rat, 'SculkRatGeometry'), (sculk_spur, 'SculkSpurGeometry'),
                    ) + tuple(bestiary.ALL.items()):
        m = fn(); m.pack(); tex, glow = m.paint()
        tex.save(f'{TEX}/{m.name}.png')
        if m.name not in ('face_pieces', 'rib_spike'): glow.save(f'{TEX}/{m.name}_glow.png')
        for end, swap in bestiary.SKINS.get(fn, {}).items():
            n = fn()
            for _, c in n.cubes(): c['mat'] = swap.get(c['mat'], c['mat'])
            n.pack(); a, g = n.paint(); a.save(f'{TEX}/{m.name}{end}.png'); g.save(f'{TEX}/{m.name}{end}_glow.png')
        if fn is bestiary.dire_mole:
            import modelkit
            for k in (1, 2):
                modelkit.EYES = k; a, g = m.paint(); a.save(f'{TEX}/{m.name}_{k}.png'); g.save(f'{TEX}/{m.name}_{k}_glow.png')
            modelkit.EYES = 0
        if fn is triceratops:
            for c in (1, 2):
                a, g = m.paint(c); a.save(f'{TEX}/{m.name}_cracked{c}.png'); g.save(f'{TEX}/{m.name}_cracked{c}_glow.png')
        open(f'{JAVA}/{cls}.java', 'w').write(m.java('IGoByJake.quicreate.boss.client.model', cls))
        print(m.name, 'texture rows used', m.used, 'of', m.size[1], 'cubes', sum(1 for _ in m.cubes()))
        if fn in (rat_king, triceratops) or fn in bestiary.ALL: continue                # loose pieces: the game puts them together
        sc, ce = {'dredge_head': (9, (0, 0, -4)), 'dredge_segment': (11, (0, 0, 0)), 'dredge_tail': (10, (0, 0, 6)),
                  'sculk_rat': (17, (0, 17, 1)), 'sculk_spur': (15, (0, 12, 0)), 'rib_spike': (13, (0, 10, 0)), 'face_pieces': (8, (0, 10, 0))}[m.name]
        if fn is face_pieces: v = [m.render(tex, 30, 12, sc, (340, 560), center=ce, hide=[f'piece{k}' for k in range(5) if k != q]) for q in range(5)]
        else: v = [m.render(tex, a, p, sc, (560, 560), center=ce) for a, p in ((35, 20), (0, 5), (90, 5))]
        s = Image.new('RGB', (sum(i.width for i in v), 560)); x = 0
        for i in v: s.paste(i, (x, 0)); x += i.width
        s.save(f'{prev}/{m.name}.png')
