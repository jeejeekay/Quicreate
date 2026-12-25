"""Circuit Fabricator texture studies. Run with Python 3 and Pillow.

Each string is a row of texels, left to right. Spaces are only for grouping.
Front, side, top, inner and fixture describe the *used* part of each UV map.
We pad the unused margins with local trim and shadow colours. Only the lamp
strip has alpha. All paths are relative to this file, independent of cwd.
"""
import argparse
import json
import math
from pathlib import Path

from PIL import Image, ImageColor, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
ASSETS = HERE.parents[1] / "src/main/resources/assets/quicreate"
MODEL = ASSETS / "models/block/circuit_fabricator.json"
META = ASSETS / "textures/block/circuit_fabricator/lights.png.mcmeta"
FACES = ("front", "side", "top", "fixture", "inner", "press", "bottom")
TITLES = ("Brass Frame", "Obsidian Logic", "Precision Drive", "Emerald Dynamo",
          "Brass Rim", "Obsidian Chip", "Brass Trim", "Sturdy Plate")
NEAREST = Image.Resampling.NEAREST


def rgb(hexcode):
    return ImageColor.getrgb("#" + hexcode)


def ramp(keys, values):
    return dict(zip(keys, map(rgb, values.split())))


# Sampled swatches, kept here so regeneration doesn't require a Create jar.
# a..f = brass sheet outline, casing rim & rail, h = polished sheet glint.
# 0..5 = sturdy sheet, A..F = andesite casing / press metal.
# t..y = emerald circuit (s is the deep green behind the traces).
INK = {
    **ramp("abcdefh", "602f24 724731 9e6947 cea05a f7cb6c ffeb8c fff9c7"),
    **ramp(".012345", "10111b 191b24 2a2a37 434251 525161 706e82 8e8da1"),
    **ramp("ABCDEF", "353b39 505351 707570 8f9691 a8b3ab d0d0d0"),
    **ramp("stuvwxy", "15382d 245636 2f6c45 449661 58be7c 67dc91 97f0b3"),
    # Quicreate 1.7 names block.create.railway_casing "Sturdy Casing".
    # Create 6.0.8, assets/create/textures/block/railway_casing{,_side}.png.
    # o = plate, n/p = scuffs, q/r = worn edges. V7's b..f are also
    # exact swatches from assets/create/textures/block/brass_casing.png.
    **ramp("ijklmnopqr", "17191c 1e2126 23262b 272b30 2a2e33 2c3135 303639 353b3e 3a4043 444b4c"),
}

# Each entry is a glass colour and four brightness levels. Zero means the
# unlit glass in front.png shows through. Equal letters form one lens.
GLASS = {
    "green":  "226c49 21bf68 4cff8c b2ffcb",
    "aqua":   "246783 1aaec2 4de6ff c2ffff",
    "amber":  "af571e e78a23 ffc337 fff194",
}
GLASS = {k: list(map(rgb, v.split())) for k, v in GLASS.items()}
CATCHLIGHT = {"green": INK["v"], "aqua": rgb("46869a"), "amber": INK["d"]}

# Head on rows 0..4, open throat 5..10 (unused), shelf lip 11..12,
# cabinet 13..15. Lens letters are the only source of overlay pixels.
V1 = dict(
    lamps={"J": ("green", "3100"), "K": ("green", "2310"),
           "L": ("green", "0231"), "M": ("green", "1023"),
           "G": ("green", "3333"), "O": ("amber", "3030")},
    front="""
    bcefhffedfefcb
    ce2010011002eb
    df5J.K..L.M4db
    ce2112032112db
    bcdeeeddcecdba
    10000000000001
    10000000000001
    10000000000001
    10000000000001
    10000000000001
    10000000000001
    1ef34333334ed1
    1bc11101111cb1
    cfefc4434cefec
    ed.O.20302.GGc
    bcdcbb212bbdba
    """,
    side="""
    bcefhffedfefcb
    ce1343434321db
    ef5.0.0.0.04dc
    ce2121212122dc
    bcdedddeddcdba
    ce1111111111db
    ce1422332224db
    df2100000001db
    ce2332332232db
    ce2222233221db
    cd2100000001cb
    ce1422223224db
    cd1111111111cb
    cfefeeefdffeec
    dd1412222214dc
    bcdbbbbbbbbcaa
    """,
    top="""
    bcccccccccccba
    cdeffhfffefedc
    ce0111111110dc
    cf1543333345ec
    cf2301000012ec
    ce231efedb12dc
    cf231hywdb12dc
    cf231evucb13ec
    ce221cbbab12dc
    ce3300000012ec
    cd1422222224dc
    cdeefeededdedb
    bccbbccbbbbbaa
    """,
    fixture="""
    efeddddddeed
    c4011111104c
    d1e1w00w1e1d
    d1u0b00b0u1c
    c040edce040c
    d01vd01dv10d
    d040eded040c
    c1u0b00b0u1c
    c3e1v00v1e3c
    ef34333334ed
    bc11101111cb
    """,
    inner="""
    bcd10000001dcb
    ce1344444431db
    cd1401111014db
    ce2200dd0022db
    cd2100ce0012cb
    cd1401uv1014cb
    bc1110tu0111ba
    ab1000000001aa
    """,
    die="""
    fehed
    42313
    e102c
    d242c
    cbbba
    """,
    shaft=("cEDEdc", "bDCBcb"),
    hub="""
    11333311
    14cddc41
    3c1001c2
    3d0..0d2
    3d0..0c2
    2c1001b2
    12bccb21
    11222211
    """,
)

V2 = dict(
    lamps={"G": ("green", "3232"), "I": ("aqua", "3003"),
           "J": ("green", "3100"), "K": ("green", "0310"),
           "L": ("green", "0031"), "M": ("green", "1003")},
    front="""
    de443ceec334ed
    f50ew0dd0we04c
    c1vwv.GG.vwv1b
    32ewt.GG.tve23
    11121cddc12110
    10000000000001
    10000000000001
    10000000000001
    10000000000001
    10000000000001
    10000000000001
    04dc0u00u0cd30
    01bb022220bb10
    de4543333434ed
    d4.I.J.K.L.M4c
    b110011111101a
    """,
    side="""
    de4433333334ed
    f5c11101012c4c
    c120444333021b
    32c0......0c23
    11122333322110
    dc1000000001db
    35133433443143
    320e011110d022
    320uc4333cu022
    32vu10..01uv22
    32u0c3222c0u22
    240d000000d032
    bc1122222211ba
    de4543333434ed
    d4b10101010b4c
    b110222222011a
    """,
    top="""
    bccc122221cccb
    defd344443deec
    ce50etwste04ec
    341vwsvtuvw143
    32vssefedsst13
    3eut0...00tvc2
    3svwe.wu0dwvs2
    3svvd.vt0cvus2
    3cvt0...00tuc2
    32svscddcsus12
    ce40euwwue04dc
    dec23322332cdc
    abbc111111cbba
    """,
    fixture="""
    3444cddc4442
    35.224422.42
    d1e.w00w.e1d
    c1u0w33w0u1c
    31uwdeedwu12
    4de01..10ed3
    31uvcddcvu12
    c1v0v22v0v1b
    d4e.u00u.e4c
    4dc0u00u0cd3
    1bb022220bb1
    """,
    inner="""
    2331cb..bc1332
    3421es00ud1242
    3200dsvvuc0021
    3cwvvt11tvvwc2
    3411uu00uv1142
    3200dsvvuc0021
    24b1cs00sc1b41
    1100b1001b0010
    """,
    die="""
    ef34d
    32v21
    4e0d3
    31112
    cb22b
    """,
    shaft=("d43D4c", "c32C3b"),
    hub="""
    2b1111b2
    b450043c
    151cc131
    10c..b01
    10c..b01
    141bb121
    c231032b
    1b0000b1
    """,
)

V3 = dict(
    lamps={"G": ("green", "3310"), "P": ("green", "3013"),
           "J": ("green", "3101"),
           "K": ("green", "0131"), "O": ("amber", "3030"),
           "I": ("aqua", "0303")},
    front="""
    bccEDceecDEccb
    efhCBehffBCffe
    d..ADeefdDA..e
    dGGAEcddcDAPPd
    bbcCBcbbcBCcba
    10000000000001
    10000000000001
    10000000000001
    10000000000001
    10000000000001
    10000000000001
    1CCedd33ddecC1
    1ABccc00cccBA1
    cefhheCDceffec
    ed.JK.BA.OI.dc
    bcdccbbacdccba
    """,
    side="""
    bcccdBEEBdcccb
    effedA33Adehfe
    dedecDFEDcdeed
    ddcdbBCDBbcdcd
    bcbbbA33Abbbba
    ed141C00C141ed
    df12BE33EB21ed
    ed10ED21CD01dd
    fe2AD0000DA2ec
    ed1AC2332CA1dc
    ed10BD44DB01ec
    dd141BAAB141dc
    dc1000cc0001cb
    ceffdeEDdeffec
    ddBCCD33DCCBdc
    bcbccBAABccbba
    """,
    top="""
    bcccccbbcccccb
    cefffhCChffedc
    cfeecBDEBbdeec
    cfecA2443Abeec
    cdcB5cefd4Bbdc
    cdB4cd11ec3Bdc
    DED3d0..0d3CDD
    DC43d0..0c2BCD
    ceB3bd00dc2Bec
    cedB4bcdc3Bdec
    cfeebB33Bbeedc
    cdeefeCCdededb
    bccbbbAAbbbcba
    """,
    fixture="""
    cefhdfhededc
    eED3B11D3DDc
    dC1w0dd0w1Bd
    dB0v1331v0Bc
    BDEeeCCdeDDD
    232A0vv0B222
    CDEedCCdeCEC
    eC.v1331u.Ac
    dD1w0cc0w1Cc
    CCedd33ddecC
    ABccc00cccBA
    """,
    inner="""
    dcbC1bccb1Cbad
    df1D0deec0C1ec
    de1E0chec0D1dc
    ce1D0ceec0D1db
    ce1C1cddc1C1eb
    cd2EAcbbdBD2db
    cd1D.uvvu.D1db
    bc1B.0110.A1ca
    """,
    die="""
    EfhfD
    B323B
    D1d1C
    CA1BC
    BcdcA
    """,
    shaft=("cFDEDd", "bDCDCc"),
    hub="""
    1c1CC1c1
    ceC44Cec
    1C4ee42B
    D3d..d2C
    D3d..c2C
    1B3cc2B1
    bdC22Bdb
    1b1BB1b1
    """,
)

V4 = dict(
    lamps={"J": ("green", "3211"), "K": ("green", "1321"),
           "L": ("green", "0132"), "M": ("green", "1013"),
           "G": ("green", "3333"), "O": ("amber", "3300")},
    front="""
    cddedbffbdeddc
    ef000chef000ee
    dMLKJ1ed1JKLMd
    cstuv0dc0vutsc
    bcccba21abccba
    10000000000001
    10000000000001
    10000000000001
    10000000000001
    10000000000001
    10000000000001
    1dc432ed234cd1
    1ab11bccb11ba1
    cf434cfed434ec
    ee.O.bGGb.O.de
    bc111cbbc111cb
    """,
    side="""
    cddedbffbdeddc
    ef531deed134ed
    dc0wucddcuv0dc
    c321vucbuu123b
    bcccbb21bbccba
    15110cddc01141
    33e1vw00wv1d23
    32d0u0ef0u0d22
    ccwu0hfde0vwcc
    ccvu0eedc0uvcc
    32d0u0cd0u0d22
    32d1vu00uv1d22
    14110cddc01131
    cf434cfed434ec
    ed1..ceec..1de
    bc111cbbc111cb
    """,
    top="""
    bccccdeedccccb
    cefec11001defc
    de50ceffec04ed
    c40dhsxxsfd03c
    c1cfsxywxtdc1c
    b1esxyyxwvse1b
    eeetwyxwvutdee
    dddsvwwvutsddd
    b1dtsvvuutsd1b
    c2cdtsttsudc1c
    de40cdeedc03dd
    cdedc10001cedc
    bbbbcddddcbbba
    """,
    fixture="""
    dc431de134cd
    e50w0ce0w04d
    31e0w00w0e13
    32v0edce0v12
    c1suv44vut1c
    dew0e11c0wed
    c1suv33vut1c
    32v0cddc0v12
    34e0u00u0e43
    dc432ed234cd
    ab11bccb11ba
    """,
    inner="""
    11cc100001cc11
    3ceh1cddc1hec2
    31cd1vwwv1dc12
    3efc10uv01cfe2
    31cd1wxxw1dc12
    3efc10uu01cfe2
    31cd1cddc1dc12
    11bb011110bb11
    """,
    die="""
    fedfe
    32v12
    e1x1d
    c2u2c
    bc1cb
    """,
    shaft=("deFEdc", "cdDCcb"),
    hub="""
    111dd111
    14edce41
    1ed11cd1
    dd1..1cd
    dc1..1bd
    1dc11bc1
    13cbbc31
    111cc111
    """,
)

# Calm studies. Keep the front and side at the original UVs. The first
# row of each 14x14 lid is the exposed front edge of the cabinet below it.
V5 = dict(
    lamps={"J": ("green", "3100"), "K": ("green", "1310"),
           "L": ("green", "0031")},
    front="""
    cdeeeffeeeeedc
    de1111111111dc
    de221J11K122dc
    cd2222222222dc
    bcddddddddddcb
    11111111111111
    11111111111111
    11111111111111
    11111111111111
    11111111111111
    11111111111111
    1d3333333333d1
    1c1111111111c1
    cdeeeeeeeeeedc
    de22222221L1dc
    bcddddddddddcb
    """,
    side="""
    cdeeeffeeeeedc
    de1111111111dc
    de2222222222dc
    cd2222222222dc
    bcddddddddddcb
    cd1111111111dc
    cd2333333332dc
    cd2322222222dc
    cd2222222222dc
    cd2222222222dc
    cd2222222222dc
    cd2222222222dc
    cd2222222222dc
    cdeeeeeeeeeedc
    de2222222222dc
    bcddddddddddcb
    """,
    top="""
    cdeeeeeeeeeedc
    bccccccccccccb
    ceeeefffeeeedc
    ce1111111111dc
    ce1222222222dc
    cf1222222222dc
    cf1222222222dc
    ce1222222222dc
    ce1222222222dc
    ce1222222222dc
    ce1222222222dc
    cd1222222222dc
    cdeeeddddddddc
    bccccccccccccb
    """,
    fixture="""
    d3333333333d
    322222222222
    322222222222
    322222222222
    322222222222
    322222222222
    322222222222
    322222222222
    322222222222
    d3333333333d
    c1111111111c
    """,
    die="""
    deeed
    33333
    32222
    32222
    22222
    """,
    shaft=("d4444c", "c3333b"),
    trim="c",
)

V6 = dict(
    lamps={"G": ("green", "2101"), "J": ("green", "3100"),
           "K": ("green", "0031")},
    front="""
    dee33333333eed
    ed2222112222dc
    d2222dGGd2222c
    222222GG222222
    11111111111111
    11111111111111
    11111111111111
    11111111111111
    11111111111111
    11111111111111
    11111111111111
    13333333333331
    11111111111111
    33333333333333
    d2221J11K1222d
    cdd11111111ddc
    """,
    side="""
    dee33333333eed
    ed2222222222dc
    d222222222222c
    22222222222222
    11111111111111
    22222222222222
    23222222222212
    23222222222212
    23222222222212
    23222222222212
    23222222222212
    23222222222212
    22222222222222
    33333333333333
    d222222222222d
    cdd11111111ddc
    """,
    top="""
    33333333333333
    dee33333333eed
    ed3222222222dc
    e322222222222d
    33222222222211
    32222222222211
    32222222222211
    32222222222211
    32222222222211
    32222222222211
    32222222222211
    d222222222222c
    dd1111111111dc
    cdd11111111ddc
    """,
    fixture="""
    333333333333
    322222222221
    322222222221
    322222222221
    322222222221
    322222222221
    322222222221
    322222222221
    322222222221
    333333333333
    111111111111
    """,
    die="""
    33333
    ddddd
    32221
    32221
    11111
    """,
    shaft=("c4444c", "b3333b"),
    trim="1",
)

V7 = dict(
    lamps={"G": ("green", "3201"), "J": ("green", "1023")},
    front="""
    cdeeeffeeeeedc
    de3333333333dc
    cd2211GG1122dc
    c222222222222c
    11111111111111
    11111111111111
    11111111111111
    11111111111111
    11111111111111
    11111111111111
    11111111111111
    1d3333333333d1
    1c1111111111c1
    de3333333333ed
    ed22222221J1dc
    cdd11111111ddc
    """,
    side="""
    cdeeeffeeeeedc
    de3333333333dc
    cd2222222222dc
    c222222222222c
    11111111111111
    12222222222221
    12333333333321
    12222222222221
    12222222222221
    12222222222221
    12222222222221
    12222222222221
    12222222222221
    de3333333333ed
    ed2222222222dc
    cdd11111111ddc
    """,
    top="""
    de3333333333ed
    cdeeeffeeeeedc
    de1111111111dc
    e122222222221d
    e122222222221d
    e122222222221d
    e122222222221d
    e122222222221d
    e122222222221d
    d122222222221d
    d122222222221d
    d122222222221d
    cd1111111111dc
    cddddddddddddc
    """,
    fixture=V5["fixture"],
    die="""
    deeed
    22222
    23332
    23332
    22222
    """,
    shaft=("d4444c", "c3333b"),
    trim="1",
)

# Keep the V7 trim. G covers the V6 head lens and J takes the right-hand
# cabinet position. Only these two letters ever contribute to the overlay.
V8 = dict(
    lamps={"G": ("green", "2101"), "J": ("green", "3100")},
    front="""
    cdeeeffeeeeedc
    deqrqqppqqpqdc
    cdpoljGGjlopdc
    copoonGGooonoc
    jkkllkkkllkkkj
    kkkkkkkkkkkkkk
    kkkkkkkkkkkkkk
    kkkkkkkkkkkkkk
    kkkkkkkkkkkkkk
    kkkkkkkkkkkkkk
    kkkkkkkkkkkkkk
    kdqrqqppqqqpdk
    kckkllkkkklkck
    deqqpqqqqprqed
    edopooolJkoodc
    cddkklklkkjddc
    """,
    side="""
    cdeeeffeeeeedc
    deqqpqrrqqppdc
    cdoopoooonoodc
    cooonoooooppoc
    jkkklllkkklkkj
    jkkllkkklklkkj
    lqrrqqqppqqqpl
    kqopoooooooonk
    lpoooooooopook
    loooonoopooook
    kooooooooooonl
    kpopooooonoomk
    jnnooonoooonnk
    deqpqqqqppqred
    edoopooooonodc
    cddjkkklkklddc
    """,
    top="""
    deqqpqqqqprqed
    cdeeeffeeeeedc
    dejkllkkklkjdc
    ekqrqppoooopld
    elqooooooonokd
    ekpooopoooookd
    ekooooooooopld
    elooonooopookd
    ekoonopoooookd
    dlpoopooooonld
    dkooooooopookd
    dknnooonooonkd
    cdjkklkkllkjdc
    cddddddddddddc
    """,
    fixture="""
    dqqrqpqqqqpd
    rpooooooonoo
    qooopooooooo
    qooooooooopo
    pooooonooooo
    qoooooooooon
    qopooooooooo
    pooooooopooo
    qoonoooooonn
    dqrqqppqqqpd
    ckkllkkkklkc
    """,
    inner="""
    jkkkkkllllkkkj
    kkjjkkkkkkjjkk
    kpoopooooooonk
    lpoooooooopool
    kooooonooooook
    loopoooooooonk
    knoooonooopnnk
    jkkkllkkklkkkj
    """,
    bottom="""
    jkkllkkkllkkkj
    kqqqppooopoook
    lpoooooooooonk
    kooooopooooook
    koonoooooopool
    looooooooooook
    looooooonooonk
    kooopooooooook
    koooooooopoool
    koooonoooooook
    lpooooooooonok
    koooopoooooook
    knnoooonooonnk
    jklkkkllkkklkj
    """,
    die="""
    deeed
    opoon
    oqqpo
    oppqn
    nooon
    """,
    shaft=("drrqrc", "cqppqb"),
    shadow="k", metal="o",
)

VARIANTS = (V1, V2, V3, V4, V5, V6, V7, V8)


def pixel_rows(art):
    return [line.replace(" ", "") for line in art.strip().splitlines()]


def pattern(image, art, x0, y0, width, height, lenses=None):
    rows = pixel_rows(art)
    assert len(rows) == height, art
    for y, row in enumerate(rows, y0):
        assert len(row) == width, (row, width)
        for x, ch in enumerate(row, x0):
            if lenses is not None and ch in lenses:
                lenses[ch].append((x, y))
            else:
                image.putpixel((x, y), INK[ch])


def panel(art, left, top, width, height, lenses=None):
    im = Image.new("RGBA", (16, 16))
    pattern(im, art, left, top, width, height, lenses)
    # Use the outermost texels as edge bleed. Give deeper margins a
    # shadowed rim. The cabinet top includes row 1, the head starts at 2.
    for x in range(16):
        for y in range(16):
            u = min(max(x, left), left + width - 1)
            v = min(max(y, top), top + height - 1)
            if (x, y) == (u, v):
                continue
            edge = im.getpixel((u, v))
            if top == 2 and width == 14 and y == 1:
                im.putpixel((x, y), INK["cddeffefeeedddcc"[x]])
            elif max(abs(x - u), abs(y - v)) > 1:
                im.putpixel((x, y), INK["1"])
            elif width == 14 and height == 16:
                im.putpixel((x, y), edge)
            else:
                im.putpixel((x, y), tuple(c * 2 // 3 for c in edge[:3]))
    return im


def fascia(spec):
    lenses = {key: [] for key in spec["lamps"]}
    front = panel(spec["front"], 1, 0, 14, 16, lenses)
    strip = Image.new("RGBA", (16, 64))
    for letter, points in lenses.items():
        hue, cycle = spec["lamps"][letter]
        assert points and len(cycle) == 4 and cycle != "0000"
        for x, y in points:
            assert 1 <= x < 15 and (y < 5 or y >= 13)
            # A catchlight on the left pane of a multi-pixel lens.
            leading = (x + 1, y) in points and (x, y - 1) not in points
            front.putpixel((x, y), CATCHLIGHT[hue] if leading else GLASS[hue][0])
            for frame, level in enumerate(map(int, cycle)):
                if level:
                    level = max(1, level - ((x - 1, y) in points))
                    strip.putpixel((x, 16 * frame + y), GLASS[hue][level])
    return front, strip


def press(spec):
    # Die sides are [0,5) x [0,2), caps [0,5) x [0,5). The central
    # moving rod also samples column zero. Guide rods use columns
    # 4 and 11 north/south, 6 west, 9 east, all on rows 5..10.
    im = Image.new("RGBA", (16, 16), INK["1"])
    pattern(im, spec["die"], 0, 0, 5, 5)
    pattern(im, """
        bccccdccbba
        cfheefefedc
        d140110413b
        e230000321b
        ccbccccbcba
    """, 5, 0, 11, 5)
    pattern(im, """
        bce3131441312ecb
        ce400004400003db
        de501003300004ed
        ce400004400003dc
        cd21000dd00012dc
        bc31111cc11113cb
    """, 0, 5, 16, 6)
    for x in (4, 6, 9, 11):
        colors = spec["shaft"][int(x in (6, 9))]
        for y, ch in enumerate(colors, 5):
            im.putpixel((x, y), INK[ch])
    pattern(im, """
        abcdfffeededccba
        10cf4ddeddd3ed01
        10bcbbbbbbbbcb01
        1145332333324311
        0011111111111100
    """, 0, 11, 16, 5)
    for x in range(5, 11):
        # Carry the die's finish into the larger face of the ram.
        im.putpixel((x, 12), im.getpixel(((x - 5) * 5 // 6, 0)))
    return im


def underneath(spec):
    # Common mounting bolt pattern around the shaft opening.
    base = panel("""
        bccccccccccccb
        c331111111133c
        c451222222154c
        c112111111211c
        c121111111121c
        c121111111121c
        c121111111121c
        c121111111121c
        c121111111121c
        c121111111121c
        c112111111211c
        c341222222143c
        b221111111122b
        abbbbbbbbbbbba
    """, 1, 1, 14, 14)
    pattern(base, spec["hub"], 4, 4, 8, 8)
    return base


def textures(spec):
    front, lights = fascia(spec)
    if "trim" in spec or "bottom" in spec:
        return dict(front=front, lights=lights,
                    side=panel(spec["side"], 1, 0, 14, 16),
                    **calm_parts(spec))
    return dict(front=front, lights=lights,
                side=panel(spec["side"], 1, 0, 14, 16),
                top=panel(spec["top"], 1, 2, 14, 13),
                fixture=panel(spec["fixture"], 2, 2, 12, 11),
                inner=panel(spec["inner"], 1, 5, 14, 8),
                press=press(spec), bottom=underneath(spec))


def calm_parts(spec):
    # Use flat padding instead of extending the old brass detail into
    # the margins. The guide rods read four narrow strips below the die.
    def plate(art, x, y, width, height, fill=spec.get("shadow", "1")):
        image = Image.new("RGBA", (16, 16), INK[fill])
        pattern(image, art, x, y, width, height)
        return image

    ram = plate(spec["die"], 0, 0, 5, 5, spec.get("metal", "2"))
    for x in (4, 6, 9, 11):
        for y, ch in enumerate(spec["shaft"][int(x in (6, 9))], 5):
            ram.putpixel((x, y), INK[ch])

    # The FE-powered fabricator has a solid base with no shaft opening.
    if "bottom" in spec:
        inner = plate(spec["inner"], 1, 5, 14, 8)
        bottom = plate(spec["bottom"], 1, 1, 14, 14)
    else:
        edge = spec["trim"]
        inner = Image.new("RGBA", (16, 16), INK["1"])
        back = ImageDraw.Draw(inner)
        back.rectangle((1, 5, 14, 12), outline=INK[edge])
        back.rectangle((2, 6, 13, 11), fill=INK["2"])
        back.line((2, 6, 13, 6), fill=INK["1"])
        bottom = Image.new("RGBA", (16, 16), INK["1"])
        ImageDraw.Draw(bottom).rectangle((1, 1, 14, 14), fill=INK["2"], outline=INK[edge])

    return dict(top=plate(spec["top"], 1, 1, 14, 14),
                fixture=plate(spec["fixture"], 2, 2, 12, 11),
                inner=inner, bottom=bottom, press=ram)


# Orthographic preview. For a north-facing machine the visible right wall
# is west (-X). Static faces *do not* stretch a whole texture over each box.
# Vertex order for each quad is UV origin, +U corner, +V corner.
def standalone_model():
    # Visible faces from quicreate-1.7.jar, assets/quicreate/models/block/
    # circuit_fabricator.json. Keep --v8-only independent of the source tree.
    boxes = (
        ("cabinet", (1, 0, 1), (15, 3, 15), "front", "side", "top"),
        ("shelf", (2, 3, 2), (14, 5, 13), "front", "fixture", "fixture"),
        ("back column", (1, 3, 13), (15, 11, 15), "inner", "side"),
        ("head", (1, 11, 2), (15, 16, 15), "front", "side", "top"),
        ("guide rod left", (4, 5, 6), (5, 11, 7), "press", "press"),
        ("guide rod right", (11, 5, 6), (12, 11, 7), "press", "press"),
    )
    elements = []
    for name, low, high, *keys in boxes:
        faces = {face: {"texture": "#" + key}
                 for face, key in zip(("north", "west", "up"), keys)}
        elements.append({"name": name, "from": low, "to": high, "faces": faces})
    return {"elements": elements}


def visible_faces(model, running):
    for elem in model["elements"]:
        x, y, z = elem["from"]
        X, Y, Z = elem["to"]
        coords = {
            "north": ((X, Y, z), (x, Y, z), (X, y, z), 16-X, 16-Y, X-x, Y-y),
            "west":  ((x, Y, z), (x, Y, Z), (x, y, z), z, 16-Y, Z-z, Y-y),
            "up":    ((x, Y, z), (X, Y, z), (x, Y, Z), x, z, X-x, Z-z),
        }
        for face, corners in coords.items():
            if face in elem["faces"]:
                tex = elem["faces"][face]["texture"].lstrip("#")
                yield elem["name"], face, tex, corners

    # CircuitFabricatorRenderer.box instead starts UVs at (0, 0).
    # Idle is raised. Catch the running machine partway through a stroke.
    base = 6.52 if running else 8.5
    for x, y, z, X, Y, Z in [(5.5, base, 5, 10.5, base + 2, 10),
                             (7.5, base + 2, 7, 8.5, 11, 8)]:
        yield "die", "north", "press", ((X, Y, z), (x, Y, z), (X, y, z), 0, 0, X-x, Y-y)
        yield "die", "west", "press", ((x, Y, z), (x, Y, Z), (x, y, z), 0, 0, Z-z, Y-y)
        yield "die", "up", "press", ((x, Y, z), (X, Y, z), (x, Y, Z), 0, 0, X-x, Z-z)


def render(model, images, lit, yaw=32, elevation=18):
    # Rasterize at final resolution. Invert each projected parallelogram
    # and depth-test at pixel centres for crisp texels and correct occlusion.
    size = 300
    canvas = Image.new("RGBA", (size, size))
    pixels = canvas.load()
    depth = [-math.inf] * (size * size)
    sa, ca = math.sin(math.radians(yaw)), math.cos(math.radians(yaw))
    se, ce = math.sin(math.radians(elevation)), math.cos(math.radians(elevation))
    scale = 260 / (14 * (sa + ca))

    def project(point):
        x, y, z = (n - 8 for n in point)
        back = sa * x + ca * z
        return (size / 2 + scale * (sa * z - ca * x),
                size / 2 - scale * (se * back + ce * y),
                se * y - ce * back)

    for name, face, key, quad in visible_faces(model, lit):
        origin, right, bottom, u0, v0, du, dv = quad
        x, y, d = project(origin)
        ux, uy, ud = (b - a for a, b in zip(project(origin), project(right)))
        vx, vy, vd = (b - a for a, b in zip(project(origin), project(bottom)))
        det = ux * vy - uy * vx
        corners_x = (x, x + ux, x + vx, x + ux + vx)
        corners_y = (y, y + uy, y + vy, y + uy + vy)
        texture = images[key].load()
        glow = images["lights"].load() if lit and key == "front" and name in ("cabinet", "head") else None
        light = {"north": 0.93, "west": 0.73, "up": 1.0}[face]
        if name == "back column" and face == "north":
            light *= 0.68
        if name == "shelf" and face == "up":
            light *= 0.87
        for j in range(max(0, int(min(corners_y))), min(size, math.ceil(max(corners_y)))):
            for i in range(max(0, int(min(corners_x))), min(size, math.ceil(max(corners_x)))):
                dx, dy = i + 0.5 - x, j + 0.5 - y
                fu, fv = (dx * vy - dy * vx) / det, (dy * ux - dx * uy) / det
                if not (0 <= fu < 1 and 0 <= fv < 1):
                    continue
                dist = d + fu * ud + fv * vd
                index = j * size + i
                if dist <= depth[index]:
                    continue
                depth[index] = dist
                u, v = int(u0 + du * fu), int(v0 + dv * fv)
                if glow and glow[u, v][3]:
                    pixels[i, j] = glow[u, v]  # full bright, frame zero
                else:
                    pixels[i, j] = tuple(round(c * light) for c in texture[u, v][:3])
    return canvas


# Comparison sheets. The fonts are for labels only.
PAPER, CARD, LINE = "#171a21", "#343944", "#4e5663"
TEXT, MUTED, GOLD, MINT = "#f7f5ed", "#bcc6d2", "#f7cb6c", "#78efad"


def font(size, bold=False, mono=False):
    if mono:
        files = ["consolab.ttf" if bold else "consola.ttf", "DejaVuSansMono.ttf"]
    elif bold:
        files = ["segoeuib.ttf", "DejaVuSans-Bold.ttf", "Arial Bold.ttf"]
    else:
        files = ["segoeui.ttf", "DejaVuSans.ttf", "Arial.ttf"]
    for name in files:
        try:
            return ImageFont.truetype(name, size)
        except OSError:
            pass
    return ImageFont.load_default(size=size)


def header(sheet, caption):
    d = ImageDraw.Draw(sheet)
    # Use the fourth design's hand-cut emerald as the collection mark.
    mark = textures(V4)["top"].crop((2, 2, 14, 14))
    sheet.paste(mark.resize((48, 48), NEAREST), (32, 23))
    d.text((98, 24), "QUICREATE   /   BRASS TIER", font=font(16, True, True), fill=GOLD, anchor="lt")
    d.text((96, 44), "Circuit Fabricator", font=font(34, True), fill=TEXT, anchor="lt")
    d.text((sheet.width - 32, 52), caption, font=font(18, True, True), fill=MUTED, anchor="rm")


def lamp_detail(sheet, x, y, w, h, number, images, frametime):
    # Show the overlay on the actual head and cabinet UVs, including the
    # unlit glass that shows through fully transparent animation frames.
    d = ImageDraw.Draw(sheet)
    d.rectangle((x, y, x + w - 1, y + h - 1), CARD)
    d.text((x + 22, y + 26), f"V{number}", font=font(22, True, True), fill=GOLD, anchor="lm")
    d.text((x + 70, y + 25), "Lamp cycle", font=font(24, True), fill=TEXT, anchor="lm")
    d.text((x + w - 22, y + 26), f"{frametime} TICKS PER FRAME", font=font(17, True, True),
           fill=MUTED, anchor="rm")
    d.line((x + 22, y + 51, x + w - 23, y + 51), LINE)
    for label, dy in (("HEAD   /   2 x 2", 97), ("CABINET   /   1 x 1", 231)):
        d.text((x + 23, y + dy), label, font=font(17, True, True), fill=MUTED, anchor="lm")
    for i in range(4):
        left = x + 23 + i * 152
        frame = images["lights"].crop((0, 16 * i, 16, 16 * (i + 1)))
        lit = Image.alpha_composite(images["front"], frame)
        for start, end, dy in ((0, 5, 122), (13, 16, 256)):
            band = lit.crop((1, start, 15, end))
            sheet.paste(band.resize((140, (end - start) * 10), NEAREST), (left, y + dy))
        d.text((left + 70, y + 341), f"FRAME {i}", font=font(17, True, True),
               fill=MINT, anchor="mm")


def block_preview(sets, model, suffix="", lamp_cycle=None):
    w, h, gap = 642, 402, 16
    sheet = Image.new("RGB", (64 + w * 2 + gap, 94 + h * 2 + gap + 32), PAPER)
    header(sheet, "IDLE   /   RUNNING WITH LIGHTS FRAME 0")
    d = ImageDraw.Draw(sheet)
    for index, (number, images) in enumerate(sets.items()):
        title = TITLES[number - 1]
        x, y = 32 + index % 2 * (w + gap), 94 + index // 2 * (h + gap)
        d.rectangle((x, y, x + w - 1, y + h - 1), CARD)
        d.text((x + 22, y + 26), f"V{number}", font=font(22, True, True), fill=GOLD, anchor="lm")
        d.text((x + 70, y + 25), title, font=font(24, True), fill=TEXT, anchor="lm")
        d.line((x + 22, y + 51, x + w - 23, y + 51), LINE)
        for running in (False, True):
            cx = x + w // 4 + int(running) * (w // 2)
            cy = y + 209
            # Hard-edged contact shadow under the cabinet.
            d.polygon([(cx - 133, cy + 120), (cx + 30, cy + 149),
                       (cx + 136, cy + 102), (cx - 30, cy + 68)], "#242933")
            tile = render(model, images, running)
            sheet.paste(tile, (cx - 150, cy - 150), tile)
            state, color = ("RUNNING", MINT) if running else ("IDLE", MUTED)
            shift = 44 if running else 31
            d.rectangle((cx - shift, y + 371, cx - shift + 8, y + 379),
                        fill=MINT if running else None, outline=color, width=2)
            d.text((cx - shift + 18, y + 375), state, font=font(17, True, True), fill=color, anchor="lm")
    if lamp_cycle is not None:
        number, frametime = lamp_cycle
        lamp_detail(sheet, 32 + w + gap, 94 + h + gap, w, h, number, sets[number], frametime)
    sheet.save(HERE / f"preview_block{suffix}.png")


def texture_preview(sets, metadata, suffix=""):
    # All 7 opaque PNGs + 4 frames of lights.png, 12x without smoothing.
    # The ninth file is JSON. Show its actual contents in the last column.
    side, pitch, start = 16 * 12, 204, 246
    sheet = Image.new("RGB", (start + pitch * 12 + 20, 150 + len(sets) * 216 + 10), PAPER)
    header(sheet, "TEXTURES   /   12x NEAREST NEIGHBOUR   /   16 x 16 PER FRAME")
    d = ImageDraw.Draw(sheet)
    headings = [key + ".png" for key in FACES]
    headings += [f"lights.png  /  {i}" for i in range(4)] + ["lights.png.mcmeta"]
    for i, name in enumerate(headings):
        d.text((start + i * pitch, 119), name, fill=MINT if 7 <= i <= 10 else MUTED,
               font=font(18, True, True), anchor="lm")
    checks = Image.new("RGB", (16, 16))
    for x in range(16):
        for y in range(16):
            checks.putpixel((x, y), rgb(("303641", "272d37")[(x + y) % 2]))
    for index, (number, images) in enumerate(sets.items()):
        title = TITLES[number - 1]
        top = 148 + index * 216
        d.line((32, top - 12, sheet.width - 32, top - 12), LINE)
        d.text((32, top + 69), f"V{number}", font=font(23, True, True), fill=GOLD, anchor="lm")
        for line, word in enumerate(title.split()):
            d.text((32, top + 100 + 30 * line), word, font=font(26, True), fill=TEXT, anchor="lm")
        tiles = [images[key] for key in FACES]
        for i in range(4):
            frame = images["lights"].crop((0, i * 16, 16, i * 16 + 16))
            cell = checks.copy()
            cell.paste(frame, mask=frame)
            tiles.append(cell)
        for i, tile in enumerate(tiles):
            sheet.paste(tile.resize((side, side), NEAREST), (start + pitch * i, top))
        left = start + pitch * 11
        d.rectangle((left, top, left + side - 1, top + side - 1), "#242933")
        d.multiline_text((left + 9, top + 38), json.dumps(metadata, indent=2),
                         font=font(16, mono=True), spacing=9, fill=TEXT)
    sheet.save(HERE / f"preview_sheet{suffix}.png")


def validate(images, spec):
    for key in FACES:
        im = images[key]
        assert im.size == (16, 16) and im.getchannel("A").getextrema() == (255, 255)
    strip = images["lights"]
    assert strip.size == (16, 64)
    frames = [strip.crop((0, y, 16, y + 16)) for y in range(0, 64, 16)]
    assert len({frame.tobytes() for frame in frames}) == 4
    # Read the finished front independently of the drawing coordinates.
    colors = {shades[0] for shades in GLASS.values()} | set(CATCHLIGHT.values())
    seen = set()
    for i, frame in enumerate(frames):
        actual = set()
        for y in range(16):
            for x in range(16):
                p = frame.getpixel((x, y))
                if p[3]:
                    assert p[3] == 255 and 1 <= x < 15 and (y < 5 or y >= 13)
                    assert images["front"].getpixel((x, y))[:3] in colors
                    actual.add((x, y))
        expected = {(x, y) for y, row in enumerate(pixel_rows(spec["front"]))
                    for x, ch in enumerate(row, 1)
                    if ch in spec["lamps"] and spec["lamps"][ch][1][i] != "0"}
        assert actual == expected
        seen.update(actual)
    assert any(y < 5 for x, y in seen) and any(y >= 13 for x, y in seen)
    if spec is V8:
        sockets = {(x, y) for x in (7, 8) for y in (2, 3)} | {(9, 14)}
        emerald = {GLASS["green"][0], CATCHLIGHT["green"]}
        glass = {(x, y) for x in range(16) for y in range(16)
                 if images["front"].getpixel((x, y))[:3] in emerald}
        assert seen == glass == sockets


def write_variant(number, spec, meta_bytes):
    images = textures(spec)
    validate(images, spec)
    out = HERE / f"v{number}"
    out.mkdir(exist_ok=True)
    for key, image in images.items():
        image.save(out / f"{key}.png")
    (out / META.name).write_bytes(meta_bytes)
    return images


def compare_v8(sets, model, metadata):
    comparison = {n: sets[n] for n in (7, 8, 6)}
    texture_preview(comparison, metadata, "_v8")
    block_preview(comparison, model, "_v8", lamp_cycle=(8, metadata["animation"]["frametime"]))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    group = parser.add_mutually_exclusive_group()
    group.add_argument("--calm-only", action="store_true",
                       help="Write only v5-v7 and the two calm previews.")
    group.add_argument("--v8-only", action="store_true",
                       help="Write only v8 and the two v8 comparison previews.")
    args = parser.parse_args()
    if args.v8_only:
        model = standalone_model()
        meta_bytes = (HERE / "v7" / META.name).read_bytes()
    else:
        model = json.loads(MODEL.read_text(encoding="utf-8"))
        meta_bytes = META.read_bytes()
    metadata = json.loads(meta_bytes)
    assert metadata["animation"]["frametime"] == 8

    if args.v8_only:
        sets = {7: textures(V7), 6: textures(V6)}
        sets[8] = write_variant(8, V8, meta_bytes)
        compare_v8(sets, model, metadata)
        return

    sets = {}
    for index, spec in enumerate(VARIANTS, 1):
        if args.calm_only and index not in (5, 6, 7):
            continue
        sets[index] = write_variant(index, spec, meta_bytes)
    if not args.calm_only:
        originals = {n: sets[n] for n in (1, 2, 3, 4)}
        texture_preview(originals, metadata)
        block_preview(originals, model)
    else:
        sets[1] = textures(V1)
    calm = {n: sets[n] for n in (1, 5, 6, 7)}
    texture_preview(calm, metadata, "_calm")
    block_preview(calm, model, "_calm")
    if not args.calm_only:
        compare_v8(sets, model, metadata)


if __name__ == "__main__":
    main()
