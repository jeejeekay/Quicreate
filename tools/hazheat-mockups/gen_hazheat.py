"""Draw ten Quicreate Hazheat alternatives, including orthographic fitting sheets.

Python 3.10+ and Pillow. Run with -B. All inputs are read-only. Nothing is
installed by this script. Opaque pixels in the art are hand-indexed below.
"""
from __future__ import annotations

import argparse
from functools import lru_cache
from io import BytesIO
from math import ceil, cos, floor, pi, radians, sin
from pathlib import Path
from zipfile import ZipFile

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
TEXTURES = HERE.parents[1] / "src/main/resources/assets/quicreate/textures"
MODS = (Path.home() / "AppData/Roaming/PrismLauncher/instances" /
        "Quicreate SortaSkyblock - Full Release/minecraft/mods")
PARTS = ("helmet", "suit", "pants", "boots")
NAMES = ("Plated hazmat", "Sealed netherite", "Heat worker", "Rescue rig",
         "Tank harness", "Pressure belt", "Forge mantle", "Spine seal", "Blast jacket", "Flank guards")
ROUND_TWO = (0, 1, 4, 5, 6, 7, 8, 9)
AD_JAR = "ad_astra-forge-1.20.1-1.15.21.jar"
AC_JAR = "alexscaves-2.0.2.jar"


def references(mods, textures):
    def read_jar(name, mod, paths):
        with ZipFile(mods / name, "r") as jar:
            return [Image.open(BytesIO(jar.read(f"assets/{mod}/textures/{p}.png"))).convert("RGBA")
                    for p in paths]

    ad = read_jar(AD_JAR, "ad_astra", ["item/netherite_space_" + p for p in PARTS]
                  + ["entity/armor/netherite_space_suit", "item/advanced_visor"])
    ac = read_jar(AC_JAR, "alexscaves", ["item/hazmat_" + p for p in
                  ("mask", "chestplate", "leggings", "boots")] + ["armor/hazmat_suit_0", "armor/hazmat_suit_1"])
    qc = None
    if textures is not None:
        names = ["item/hazheat_space_" + p for p in PARTS] + ["entity/armor/hazheat_space_suit"]
        qc = [Image.open(textures / (p + ".png")).convert("RGBA") for p in names]
    return ad, ac, qc


# The two material ramps, taken from the two mods. The pale edge of
# polished metal, the canvas midtones and some lens tints extend the ramps.
def ramp(keys, colors):
    return {k: (*bytes.fromhex(v), 255) for k, v in zip(keys, colors.split(), strict=True)}


P = {
    ".": (0, 0, 0, 0),
    **ramp("01234567", "171111 241f20 34282c 42313d 51444e 5d565d 766a76 9f929f"),
    **ramp("rpst", "5f4553 775360 925e64 bf7a82"),
    **ramp("kxgh", "131004 212121 343434 4d4d4d"),
    **ramp("bcdefiyY", "42380a 68580f a0871a aba01d adb422 c2ca29 d6e01d fff000"),
    **ramp("aoml", "805725 ba912b d6b143 f0cf61"),
    **ramp("AGHWw", "d68d4d e9ba5d ffe398 d4e5f7 ffffff"),
    **ramp("TC", "61adbe b3f4f3"),
}


# Design indices are zero-based. Icons and worn glass share ink keys.
# Edge, clear pane, glint. The face beneath them belongs only to the preview.
GLASS = {
    5: ((181, 88, 17, 139), (255, 182, 60, 100), (255, 252, 199, 140)),
    7: ((79, 115, 33, 132), (201, 237, 125, 94), (255, 255, 223, 140)),
    9: ((47, 68, 95, 136), (98, 149, 179, 104), (224, 250, 255, 140)),
}


def glazing(index):
    return {**P, **dict(zip(":~*", GLASS[index], strict=True))}


def pixels(rows, size=None, palette=P):
    lines = rows.split() if isinstance(rows, str) else rows
    w, h = size or (len(lines[0]), len(lines))
    if len(lines) != h or any(len(r) != w for r in lines):
        raise ValueError(f"Expected {w}x{h}, got {[(r, len(r)) for r in lines]}")
    im = Image.new("RGBA", (w, h))
    im.putdata([palette[c] for r in lines for c in r])
    return im


# Each block is the occupied rows of one icon, with full 16-pixel width.
# The empty top and bottom rows are added in icons(). No reference pixels
# are pasted into the new designs.
ART = [
    (  # v1 / bright hood, steel breastplate and articulated knee cups
        """
        .....ccccbb.....
        ....cYYyyidb....
        ...cYyyyyyidb...
        ...cyx55gggxb...
        ...cyxWwwwWxb...
        ...cixgggggxb...
        ...bYyxxxxidb...
        ...bidx55xdib...
        ..0550xggx0440..
        ..0410x55x0140..
        ..010.0xx0.010..
        ......0000......
        """,
        """
        ....01111110....
        .3344c0000c4433.
        367654c11c455653
        3655436776544543
        3443166666651331
        1Yyi155555541yi1
        byydc4555543iydb
        byidiy3443iyiidb
        bidbcYyyyyydcidb
        1651byyyyidb1541
        14411iyyyid11431
        1431031165110131
        .00001334410000.
        .....000000.....
        """,
        """
        ....01111110....
        ...1541661431...
        ...1331551331...
        ...bYyyyyiidb...
        ...cYyidciydb...
        ...cyyi01yidb...
        ...biyd01yidb...
        ...3654016543...
        ...3554015433...
        ...1433014431...
        ...byid01yidb...
        ...bbb0..0bbb...
        """,
        """
        ...11......11...
        ...1yd1..1yi1...
        ...1Yy1..1yi1...
        ...1id1..1id1...
        ...1541..1541...
        ..14531..13441..
        .156541..145541.
        .176431..146641.
        .133110..013331.
        .00000....00000.
        """,
    ),
    (  # v2 / two interlocking breast panels, compression gaskets
        """
        .....333311.....
        ....36554431....
        ...3654333331...
        ...1iyyyyiii1...
        ...1y0WwwW0d1...
        ...13iyyyyd31...
        ...1431001341...
        ...1yi0550id1...
        ..0Yyi0330yid0..
        ..0ib105501db0..
        ..010.0110.010..
        ......0000......
        """,
        """
        ....01333310....
        .3334iyyyyd4333.
        3tsr611001165sp3
        3spr36533563rpr3
        3rr1355335531331
        1331354334531331
        0yi0134114310yd0
        3spr10355301prr3
        3pr3165115613pr3
        1441155335511441
        1441134114311441
        1551033yy3301441
        .000014dd410000.
        .....000000.....
        """,
        """
        ....01111110....
        ...1653yy3541...
        ...1433dd3331...
        ...3654334541...
        ...3553113551...
        ...3443013441...
        ...1333013331...
        ...3sp301sp31...
        ...3sr301pr31...
        ...1pr301rr31...
        ...1yi101yd11...
        ...0000..0000...
        """,
        """
        ...11......11...
        ...1sp1..1p31...
        ...1pr1..1r31...
        ...1631..1531...
        ...1531..1431...
        ..1yd11..1yd11..
        .165541..145541.
        .154331..134531.
        .133110..013331.
        .00000....00000.
        """,
    ),
    (  # v3 / glass for furnace glare and a long leather-faced heat bib
        """
        .....aaaaab.....
        ....almmmoab....
        ...almmoooaab...
        ...axhhhhhxxb...
        ...axGHHHGAxb...
        ...axggggggxb...
        ...aoxxhgxxab...
        ...baxghhgxab...
        ..x66hxggxx6hx..
        ..xggxxhhxxggx..
        ..xxx.xggx.xxx..
        ......xxxx......
        """,
        """
        ....xbbbbbbx....
        .aaaxmxxxxoxaaa.
        almmxolmmmaxmmob
        ammohoomooahooob
        amoa36555563oaob
        aooa35444443aaab
        boaax544444xaaab
        b44bx544444xb33b
        x55xx544444xx44x
        x43xx544443xx33x
        x43xx444433xx33x
        x33xx333333xx33x
        .xxxx555554xxxx.
        .....xxxxxx.....
        """,
        """
        ....x555554x....
        ...x54444443x...
        ...x54444443x...
        ...x54444443x...
        ...x54444433x...
        ...x333xx333x...
        ...boobxxomab...
        ...ammaxxmoab...
        ...amoaxxooab...
        ...aooaxxooab...
        ...boabxxoaab...
        ...bbbb..bbbb...
        """,
        """
        ...xx......xx...
        ...x65x..x54x...
        ...x43x..x43x...
        ...x33x..x33x...
        ...xgxx..xggx...
        ..xhhgx..xghgx..
        .x654gx..xg654x.
        .x443gx..xg443x.
        .xgggxk..kxgggx.
        .kkkkk....kkkkk.
        """,
    ),
    (  # v4 / high visibility shoulder cape and a single rescue sling
        """
        .....ccccbb.....
        ....cYYyyydb....
        ...cYyyyyyydc...
        ...cyyYYYYydb...
        ...0000000000...
        ...0TCwwwCCT0...
        ...0000000000...
        ...cyy0550ydb...
        ..055501105540..
        ..051501105140..
        ..010.0000.010..
        ......0000......
        """,
        """
        ....0cccccc0....
        .cccdy0000dyccc.
        cYyy11YyyYdYyyyc
        cyyd133yyydyyydc
        cydcy133ydyycydc
        3sp33y133yy33pp3
        3pr33p1651pp3rr3
        3pr33pp451rp3rr3
        3rr33ppp133r3rr3
        3rr13pppp1311333
        13311rrrrr111331
        1551011111101551
        .00001333310000.
        .....000000.....
        """,
        """
        ....01111110....
        ...1551331551...
        ...1333pp3331...
        ...3sspppppr3...
        ...3prr11rpr3...
        ...cYyc01yydc...
        ...ciic01iicc...
        ...cyyc01yydc...
        ...3rr301rrr3...
        ...3543015433...
        ...3433014333...
        ...0000..0000...
        """,
        """
        ...11......11...
        ...1651..1541...
        ...1441..1441...
        ...1s31..1p31...
        ...1r31..1r31...
        ..15531..13541..
        .1spp41..14ppp1.
        .1prr31..13rpr1.
        .133110..013331.
        .00000....00000.
        """,
    ),
    (  # v5 / buckled tank straps over a flexible yellow chest
        """
        .....ccccbb.....
        ....cYYyyyib....
        ...cYyyyyyydb...
        ...3655555441...
        ...0WWwwwwW10...
        ...0133333110...
        ...cyy1001ydb...
        ...bid0550idb...
        ..065403304540..
        ..041005501140..
        ..010.0110.010..
        ......0000......
        """,
        """
        ....0bbbbbb0....
        .33441y00y14433.
        3676511ii1145653
        byi3144yy4413idb
        byyi165yy561iydb
        byyd133yy331iydb
        byid144yy441iydb
        byidi44yy44iyidb
        byidc34yy43cyidb
        byidc33yy33ciidb
        1551144114411541
        1331033553301331
        .00001diid10000.
        .....0bbbb0.....
        """,
        """
        ....01111110....
        ...1551661551...
        ...1333443331...
        ...3Yyyyyyyd3...
        ...365ydci543...
        ...354y01i443...
        ...343y01i331...
        ...13iy01yidb...
        ...cyyy01yidb...
        ...ciiy01iidi...
        ...byid01yidb...
        ...bbb0..0bbb...
        """,
        """
        ...bb......bb...
        ...cYyb..byyb...
        ...cyyb..byib...
        ...byib..byib...
        ...cyyb..bydb...
        ..cyyi1..1yidb..
        .1555i1..1id541.
        .176541..145651.
        .144310..013441.
        .00000....00000.
        """,
    ),
    (  # v6 / amber bubble, low wraparound pressure plate and dial
        """
        .....ciiiic.....
        ....c:~~~~:b....
        ...c:~**~~~:b...
        ...y~*~~~~~~i...
        ...y~*~~~~~~i...
        ...i~~~~~~~~d...
        ...d~~~~~~~~c...
        ..05:~~~~~~:50..
        ..064:~~~~:460..
        ..031yyyyyi130..
        ....14555431....
        .....011110.....
        """,
        """
        ....01111110....
        .cccd155551dccc.
        cYYyyi1331iyyiyb
        cyyydyYYYYyyiydb
        cyydiyyyyyyyiydb
        byidiyyyyyyyiydb
        byidcyyyiyydiydb
        3653cy3443yd3553
        3543156115413443
        3443151CC1433331
        byi1141TT1431idb
        bid1033113301idb
        .00001diid10000.
        .....0bbbb0.....
        """,
        """
        ....01111110....
        ...1654554541...
        ...1443333441...
        ...byyyyyyidb...
        ...cYyidciyib...
        ...cyyy01yidb...
        ...cyyi01yidb...
        ...ciyi01yidb...
        ...byyd01yidb...
        ...3654015543...
        ...1443014431...
        ...0110..0110...
        """,
        """
        ...11......11...
        ...1651..1551...
        ...1441..1431...
        ...cYy1..1yib...
        ...cyy1..1yib...
        ..cyi31..13yib..
        .cYyd41..14yydb.
        .cyid31..13iidb.
        .133310..013331.
        .00000....00000.
        """,
    ),
    (  # v7 / one-piece mantle with a stepped compression gasket
        """
        .....333311.....
        ....3spppr31....
        ...3pprrrr331...
        ...3311111131...
        ...10HH11HH01...
        ...13GG11GG31...
        ...1331001331...
        ...1340550431...
        ..054103301450..
        ..0yy105501yy0..
        ..010.0110.010..
        ......0000......
        """,
        """
        ....01333310....
        .3334r1001r4333.
        3tssp563365pssp3
        3spppsssssppppr3
        3pprpppppppprrr3
        3rr13rrrrrr31331
        1yi11iyrryd11yd1
        143113iyyi311331
        3553143333413443
        3443144444413433
        3431133333311331
        1331011551101331
        .00001333310000.
        .....000000.....
        """,
        """
        ....01111110....
        ...1544554441...
        ...1333443331...
        ...3654334543...
        ...3543113443...
        ...3433013433...
        ...1331013331...
        ...1554015441...
        ...3443014433...
        ...3rr301rr33...
        ...3sp301pr31...
        ...0330..0330...
        """,
        """
        ...33......33...
        ...3sp1..3pr3...
        ...3pr1..3rr3...
        ...1yi1..1yd1...
        ...1531..1431...
        ..15431..13441..
        .3spr31..13rpp3.
        .3prr31..13rrr3.
        .133110..013331.
        .00000....00000.
        """,
    ),
    (  # v8 / lime visor, straight-through yellow zip and matching piping
        """
        .....145541.....
        ....4:~~~~:3....
        ...5:~~**~~:3...
        ...4~~*~~~~~3...
        ...4~~~~~~~~3...
        ...3~~~~~~~~1...
        ...3~~~~~~~~1...
        ..01:~~~~~~:10..
        ..0yi:~~~~:iy0..
        ..0d13344331d0..
        ....143yy341....
        .....011110.....
        """,
        """
        ....01344310....
        .33465100156433.
        3676654yy4556653
        3553453yy3543443
        3441543yi3441331
        1331443yi3431331
        3sp1433yi3333pr3
        3pr1333id3333rr3
        3rr1144554411331
        1551144334411441
        1yy1133id3311yd1
        1431013ii3101331
        .000013dd310000.
        .....000000.....
        """,
        """
        ....01111110....
        ...1544yy4441...
        ...1333id3331...
        ...3654334543...
        ...3y541145d3...
        ...3y430134d3...
        ...3y330133d3...
        ...3i530134d3...
        ...3i430133d3...
        ...1433013331...
        ...1554015441...
        ...0110..0110...
        """,
        """
        ...11......11...
        ...1551..1541...
        ...1y31..13i1...
        ...1y31..13i1...
        ...1i31..13i1...
        ..1i331..133d1..
        .165541..145541.
        .154431..134431.
        .133110..011331.
        .00000....00000.
        """,
    ),
    (  # v9 / dark blast jacket and a single high-visibility sling
        """
        .....333311.....
        ....36666541....
        ...3655555441...
        ...cyyyyyyyib...
        ...c0TCCCCT0b...
        ...c01111110b...
        ...cyy1001yib...
        ...1yi0550id1...
        ..0Yy104401yi0..
        ..0id103301dd0..
        ..010.0110.010..
        ......0000......
        """,
        """
        ....01333310....
        .333451001dy333.
        366655644dy15653
        35534554Yy134443
        3441344Yy1341331
        3pr133Yy13443pr3
        3rr13Yy134443rr3
        1331iy1344431331
        1441d13444311441
        cYy1133443311yib
        cyy1144554411yib
        byi1033333301idb
        .bbb0iyyyid0bbb.
        .....0bbbb0.....
        """,
        """
        ....01111110....
        ...1544554441...
        ...1333443331...
        ...cYYyyyyyib...
        ...cyyidciydb...
        ...cyyi01yidb...
        ...cyyi01yidb...
        ...ciyd01yidb...
        ...byyy01yidb...
        ...ciid01iidb...
        ...byyi01yidb...
        ...bbb0..0bbb...
        """,
        """
        ...bb......bb...
        ...cYyb..byib...
        ...ciib..bidb...
        ...cyyb..byib...
        ...cyyb..byib...
        ..cyyi1..1yyib..
        .cYyyi1..1iyyib.
        .ciiid1..1diidb.
        .134431..134431.
        .00000....00000.
        """,
    ),
    (  # v10 / smoked shield and bright side panels around a heavy core
        """
        .....355543.....
        ....i:~~~~:d....
        ...y:~**~~~:i...
        ...y~*~~~~~~i...
        ...y~*~~~~~~i...
        ...i~~~~~~~~d...
        ...i~~~~~~~~d...
        ..13:~~~~~~:31..
        ..154:~~~~:451..
        ..131id33di131..
        ....13rppp31....
        .....011110.....
        """,
        """
        ....01333310....
        .cccyr1001ryccc.
        cYYyissssppiyyib
        cyydipppppriyidb
        cyydipprrpriyidb
        cyyidr3443rdyydb
        byyid355553diydb
        byidc354443ciydb
        byidc344443ciydb
        3sp1i333333i3pr3
        3pr1144554413rr3
        1331033443301331
        .00001333310000.
        .....000000.....
        """,
        """
        ....01111110....
        ...1544554441...
        ...1333443331...
        ...cYy4334yib...
        ...cyy3113yib...
        ...cyy3013yib...
        ...cyy3013yib...
        ...cyy4014yib...
        ...cii3013idb...
        ...cyy3013yib...
        ...cii3013idb...
        ...b110..011b...
        """,
        """
        ...11......11...
        ...cyy1..1yib...
        ...cyy1..1yib...
        ...cii1..1idb...
        ...1p31..13r1...
        ..1pp31..13rp1..
        .3spr31..13rpp3.
        .3prr31..13rrr3.
        .133110..011331.
        .00000....00000.
        """,
    ),
]


def icons(index):
    result = []
    for top, art in zip((2, 1, 2, 3), ART[index], strict=True):
        lines = art.split()
        blank = "." * 16
        palette = glazing(index) if index in GLASS and not result else P
        rows = [blank] * top + lines + [blank] * (16 - top - len(lines))
        result.append(pixels(rows, (16, 16), palette))
    return result


# (u, v), (w, h, d), uninflated minimum (including pivots), inflation.
# For the left limbs reflect X *after* both arm pivots are applied.
BOXES = {
    "visor": ((32, 0), (8, 8, 8), (-4, -9, -4), 1.0),
    "head":  ((0, 0), (8, 8, 8), (-4, -9, -4), .6),
    "body":  ((24, 16), (8, 12, 4), (-4, -.5, -2), .6),
    "belt":  ((0, 16), (8, 12, 4), (-4, -.5, -2), .5),
    "pack":  ((32, 46), (10, 14, 4), (-5, -2.5, 3), .5),
    "shell": ((16, 32), (4, 12, 4), (-8.5, -1, -2), 1.0),
    "arm":   ((16, 48), (4, 12, 4), (-8.5, -1, -2), .6),
    "leg":   ((0, 32), (4, 12, 4), (-3.9, 12, -2), .7),
    "boot":  ((0, 48), (4, 12, 4), (-3.9, 12, -2), 1.0),
}
LIMBS = ("arm", "shell", "leg", "boot")


def layout(name):
    (u, v), (w, h, d), _, _ = BOXES[name]
    return {
        "top": (u+d, v, w, d), "bottom": (u+d+w, v, w, d),
        "right": (u, v+d, d, h), "front": (u+d, v+d, w, h),
        "left": (u+d+w, v+d, d, h), "back": (u+d+w+d, v+d, w, h),
    }


# Orthographic rasterizer. Coordinates run right, down, towards the back.
# Each face is described by its UV origin in space and two directed edges.
# X reflection reverses the normals on the sides as well as the texture.
def surfaces(corner, size, pad, reflect):
    x0, y0, z0 = (p - pad for p in corner)
    dx, dy, dz = (s + 2*pad for s in size)
    if reflect:
        x0, dx = -x0, -dx
    x1, y1, z1 = x0+dx, y0+dy, z0+dz
    sign = -1 if reflect else 1
    east, down, north = (dx, 0, 0), (0, dy, 0), (0, 0, -dz)
    return {
        "top": ((x0, y0, z1), east, north, (0, -1, 0)),
        "bottom": ((x0, y1, z1), east, north, (0, 1, 0)),
        "right": ((x0, y0, z1), north, down, (-sign, 0, 0)),
        "front": ((x0, y0, z0), east, down, (0, 0, -1)),
        "left": ((x1, y0, z0), (0, 0, dz), down, (sign, 0, 0)),
        "back": ((x1, y0, z1), (-dx, 0, 0), down, (0, 0, 1)),
    }


def dot(a, b):
    return sum(i*j for i, j in zip(a, b))


@lru_cache(None)
def lit(color, gain):
    return tuple(min(255, round(c*gain)) for c in color[:3]) + (color[3],)


SKIN = (220, 163, 123, 255)
# The fitting dummy follows the supplied pivots. Use the same uninflated
# boxes as the underlying skin, without the external equipment.
MANNEQUIN = ("head", "body", "arm", "leg")


# A small preview skin on the uninflated player head only. No hair, skin
# or eyes are baked into the suit. Coordinates use the same head UV layout.
def player_head():
    skin = {
        "h": (60, 36, 30, 255), "b": (90, 53, 34, 255), "s": SKIN,
        "l": (244, 188, 143, 255), "d": (181, 114, 83, 255),
        "m": (116, 60, 49, 255), "w": P["w"], "e": (27, 32, 44, 255),
    }
    head = Image.new("RGBA", (32, 16), skin["h"])
    head.paste(pixels("""
        hhhbbhhh hbbhhbbh hbssllsh hssllsss
        swessews sssddsss dssmmssd dddssddd
        """, (8, 8), skin), (8, 8))
    side = "hhhhhhhh hhhbbhhh hhhhhhbb hhhhhhhh hhhhhdsh hhhhdsss hhhddsss hhdddddd".split()
    head.paste(pixels(side, (8, 8), skin), (0, 8))
    head.paste(pixels([row[::-1] for row in side], (8, 8), skin), (16, 8))
    return head


def render(atlas, back=False, angle=31, elevation=12, scale=8.6, show_face=False):
    yaw = radians(angle)
    if back:
        yaw = pi - yaw
    pitch = radians(elevation)
    ca, sa, cp, sp = cos(yaw), sin(yaw), cos(pitch), sin(pitch)
    camera = (-sa*cp, -sp, -ca*cp)
    right, down = (ca, 0, -sa), (-sa*sp, cp, -ca*sp)

    def project(v):
        return dot(v, right)*scale, dot(v, down)*scale, dot(v, camera)

    side = ceil(scale * 42)
    zbuf = [-1e9] * (side*side)
    translucent = []
    rgba = Image.new("RGBA", (side, side))
    dst, src = rgba.load(), atlas.load()

    def draw(box, uv=None, texture=src):
        for face, (origin, ex, ey, normal) in box.items():
            if dot(normal, camera) < .00001:
                continue
            if uv:
                u, v, width, height = uv[face]
            light = 1.12 if normal[1] < 0 else (.79 if normal[0] else .99)
            ox, oy, oz = project(origin)
            ox += side/2
            oy += side/2 - 7.5*scale*cp
            ax, ay, az = project(ex)
            bx, by, bz = project(ey)
            det = ax*by - ay*bx
            xx = ox, ox+ax, ox+bx, ox+ax+bx
            yy = oy, oy+ay, oy+by, oy+ay+by
            for y in range(max(0, floor(min(yy))), min(side, ceil(max(yy)))):
                ry = y + .5 - oy
                for x in range(max(0, floor(min(xx))), min(side, ceil(max(xx)))):
                    rx = x + .5 - ox
                    s = (rx*by - ry*bx)/det
                    t = (ry*ax - rx*ay)/det
                    if not (0 <= s < 1 and 0 <= t < 1):
                        continue
                    z = oz + s*az + t*bz
                    idx = y*side + x
                    if z <= zbuf[idx] + 1e-7:
                        continue
                    color = texture[u+int(s*width), v+int(t*height)] if uv else SKIN
                    if not color[3]:
                        continue
                    shaded = lit(color, light)
                    if color[3] == 255:
                        zbuf[idx] = z
                        dst[x, y] = shaded
                    else:
                        translucent.append((z, x, y, shaded))

    for part in MANNEQUIN:
        _, dims, corner, _ = BOXES[part]
        for mirror in ((False, True) if part in LIMBS else (False,)):
            box = surfaces(corner, dims, 0, mirror)
            if show_face and part == "head":
                draw(box, layout(part), player_head().load())
            else:
                draw(box)
    for part, (_, dims, corner, pad) in BOXES.items():
        for mirror in ((False, True) if part in LIMBS else (False,)):
            draw(surfaces(corner, dims, pad, mirror), layout(part))

    # Glass may cover a player, another plate, or empty space. Blend in
    # depth order only after the opaque depth buffer has been completed.
    for z, x, y, color in sorted(translucent):
        if z > zbuf[y*side + x]:
            under, a = dst[x, y], color[3]
            b = under[3] * (255-a)/255
            dst[x, y] = tuple(round((color[i]*a + under[i]*b)/(a+b))
                              for i in range(3)) + (round(a+b),)
    return rgba.crop(rgba.getbbox())


# UV drawing helpers. Each row in a wrap runs around a single horizontal
# slice of the box, in the order right side, front, left side, back.
def face(atlas, part, which, rows):
    u, v, w, h = layout(part)[which]
    atlas.paste(pixels(rows, (w, h)), (u, v))


def wrap(atlas, part, rows):
    u, v, _, h = layout(part)["right"]
    w, _, d = BOXES[part][1]
    atlas.paste(pixels(rows, (2*(w+d), h)), (u, v))


def cap(atlas, part, which, color, rim=None):
    u, v, w, d = layout(part)[which]
    atlas.paste(P[color], (u, v, u+w, v+d))
    if rim:
        draw = ImageDraw.Draw(atlas)
        draw.rectangle((u, v, u+w-1, v+d-1), outline=P[rim])


# Hood front, right temple (rear to front), nape, crown, visor relief.
# The breathing seal continues beneath the cartridges and across the chin.
HOODS = [
    (
        "iyYYYYyi yyyyyyyi yxggggxi ixh55hxi iyxxxxyi ddx55xdd 34xggx43 11x11x11",
        "diiyyyyi iyyyyyyy iyyyyyyg xxxxxxxg iyyyyydi diiiyy54 cdddii43 cccddd11",
        "diyyyyid iyyyyyyi iyyyyyyi xxxxxxxx iyyyyyyi iiyyyyii diiiiiid cddddddc",
        "y", "i",
        "........ ........ .ghhhhg. .WwwwwW. ........ 65....56 51....15 311hh113",
    ),
    (
        "35666653 55333355 3iyyyyi3 3y4554y3 3iyyyyi3 33066033 dd0330dd 11011011",
        "34555553 34444445 34433333 23333333 23333333 2333311i 1222111d 11221111",
        "35555553 34444443 34433443 33333333 33333333 23333332 12222221 11111111",
        "4", "5",
        "........ ........ ..yyyy.. ..WwwW.. ........ Yy....yY yb....by d115511d",
    ),
    (
        "ommmmmmo mmmmmmmm oxxhhxxo oxaaaaxo oxxxxxxo axx66xxa gxggggxg xxxxxxxx",
        "aommmmmo ommmmmmm ommmmmoa ommmmmoa ommmmmox aoommooh aooooaxg baaaabxx",
        "oommmmoo ommmmmmo ommmmmmo ommmmmmo ooommooo aooooooa aooooooa baaaaaab",
        "m", "o",
        "........ ........ .ghhhhg. .AGHHGA. ........ 65....56 hx....xh xxxhhxxx",
    ),
    (
        "iyYYYYyi yyyyyyyy 00000000 0TTTTTT0 00000000 yi0550iy 35033053 11011011",
        "diyyyyyi iyyyyyyy 11111000 44441000 11111000 iyiyyyid iiyyyd55 cddiic11",
        "diyyyyid iyyyyyyi 11111111 44455444 11111111 iyyyyyyi iiyyyyii cddddddc",
        "y", "i",
        "........ ........ .000000. .CwwwwC. .000000. ........ 65....56 41144114",
    ),
    (  # v5 / steel brow with a wide, cool lens
        "iyYYYYyi yyyyyyyi 45555554 0WwwwwW0 13333331 yi0550iy dd0330dd 11011011",
        "diyyyyyi iyyyyyyy 33345666 11111111 diiyyyd1 diiyyy54 cdddii43 cccddd11",
        "diyyyyid iyyyyyyi 34444443 11111111 iyyyyyyi iiyyyyii diiiiiid cddddddc",
        "y", "i",
        "........ ........ .566665. .WwwwwW. ........ 65....56 41....14 31155113",
    ),
    None,  # v6 / open front
    (  # v7 / amber goggles under a plum brow
        "3pssssp3 rppppppr 31111113 1HH11HH1 1GG11GG1 33055033 33033033 11011011",
        "3rpppppr 3rpppppp 3rrrrrr3 11111111 34333331 33333334 2333333i 11111111",
        "3rppppr3 rppppppr 3rrrrrr3 11111111 34444443 33444433 23333332 11111111",
        "r", "p",
        "........ ........ ........ .HH..HH. .GG..GG. 54....45 iy....yi 31144113",
    ),
    None,  # v8 / open front
    (  # v9 / metal skull cap and a rubber skirt
        "35666653 45555554 iyyyyyyi y0TCCT0y i011110i yi0550iy id0440di 11011011",
        "34555554 34444445 iyyyyyyi iyyyyyy0 iyyyyyy0 iyyyyyyi diiiiiid 11111111",
        "35555553 34444443 iyyyyyyi iyyyyyyi iyyyyyyi iyyyyyyi diiiiiid 11111111",
        "5", "4",
        "........ ........ .yyyyyy. .TCCCCT. ........ Yy....yY id....di 31144113",
    ),
    None,  # v10 / open front
]


# Open helmets share the Ad Astra face cutout and rear shell. The larger
# visor box carries the tinted pane, raised rim and paired side filters.
# No part of that frame intrudes on the eight-by-eight front window.
BUBBLES = {
    5: (  # v6 / yellow collar, steel filters
        "iyyyyyyi iyyyyyyi iyyyyyyi iyyyyyyi iyyyyyyi diiiiiid 34444443 11111111",
        "iyyyyyyi", "iyyi", "i", "y", "y", "65", "41", "31",
    ),
    7: (  # v8 / forged ring, yellow filters
        "35555553 34444443 33333333 33333333 33333333 33333333 333yy333 111dd111",
        "35555553", "3443", "3", "4", "5", "44", "yi", "d1",
    ),
    9: (  # v10 / striped crown, plum collar
        "iy4554yi yy3443yy yy3443yy yy3443yy yy3333yy ii3333ii 3rppppr3 13333331",
        "iy4554yi", "iyy3", "i", "y", "4", "65", "41", "31",
    ),
}


def bubble(atlas, index):
    rear, stripe, side, edge, trim, brow, grille, vent, foot = BUBBLES[index]
    face(atlas, "head", "back", rear)
    face(atlas, "head", "top", [stripe]*3 + ["........"]*5)
    face(atlas, "head", "bottom", ["13333331"]*7 + [".133331."])
    temple = [side[:3] + "....."]*6 + [side + "....", "133333.."]
    face(atlas, "head", "right", temple)
    face(atlas, "head", "left", [row[::-1] for row in temple])

    def pane(which, rows):
        u, v, w, h = layout("visor")[which]
        atlas.paste(pixels(rows, (w, h), glazing(index)), (u, v))

    # Close the joints between the concentric shells at the crown and
    # temples. Turn the filters onto the sides so the chin stays clear.
    pane("top", [stripe]*2 + [edge + "::::::" + edge] +
         [trim + "~~~~~~" + trim]*4 + [brow*8])
    pane("front", [":::~~:::", ":~**~~~:", ":*~~~~~:", "~*~~~~~~",
                   "~~~~~~~~", ":~~~~~~:", ":~~~~~~:", "::::::::"])
    cheek = [side[:2] + edge + "::::" + trim] + [side[:2] + edge + "~~~~" + trim]*4
    cheek += [side[:2] + edge + "~1" + grille[0] + grille,
              side + "1" + vent + "1", "13331" + foot + "1"]
    pane("right", cheek)
    pane("left", [row[::-1] for row in cheek])
    pane("back", rear.split())
    pane("bottom", ["...11..."]*4 + ["........"]*2 + ["1......1", rear.split()[-2]])


def hood(atlas, index):
    if index in GLASS:
        bubble(atlas, index)
        return
    front, temple, back, crown, edge, glass = HOODS[index]
    face(atlas, "head", "front", front)
    face(atlas, "head", "right", temple)
    face(atlas, "head", "left", [row[::-1] for row in temple.split()])
    face(atlas, "head", "back", back)
    cap(atlas, "head", "top", crown, edge)
    cap(atlas, "head", "bottom", "1", "x")
    face(atlas, "visor", "front", glass)
    # Turn the cartridges around the two corners. The bottom lip
    # of the respirator closes the space beneath the central outlet.
    side = ("541", "id1", "hgx", ".51", "541", None, "4i1", None, "yd1")[index]
    for j, ink in enumerate(side):
        for u in (39, 48):
            atlas.putpixel((u, 13+j), P[ink])
    if index >= 4:
        return
    # A lightly tinted pane over an opaque, dark internal mask. Only
    # the glass is translucent, never the head UV underneath it.
    for y, row in enumerate(glass.split()):
        for x, ch in enumerate(row):
            if ch in "WwCAGH":
                atlas.putpixel((40+x, 8+y), P[ch][:3] + (244,))


# Torso plates, aprons and straps. The larger chest box completely
# encloses the leggings' belt when both are equipped.
CHESTS = [
    """
    dyyi iyc11cyi iydi iyyddyyi
    iyyi y567765y iyyi yyyyyyyy
    iyyi 56666665 iyyi yyyyyyyy
    iyy5 66555566 5yyi yyyyyyyy
    iyi4 65555556 4iyi yyyyyyyy
    iyyi i455554i iyyi yyyyyyyy
    iyyi i344443i iyyi yyyyyyyy
    iyyi yiyyyyiy iyyi yyyyyyyy
    iyid iyyyyyyi diyi iyyyyyyi
    1441 14466541 1441 14444441
    1331 13355331 1331 13333331
    cddc diiiiiid cddc diiiiiid
    """,
    """
    2332 3idyydi3 2332 3idyydi3
    3343 65311356 3433 44433444
    3334 56633665 4333 44433444
    3344 56533565 4433 33333333
    3333 45511554 3333 33333333
    2333 34433443 3332 23333332
    1222 11122111 2221 12222221
    2333 45533554 3332 23333332
    2333 34433443 3332 23333332
    1221 13311331 1221 12222221
    1431 143yy341 1341 13333331
    1111 111dd111 1111 11111111
    """,
    """
    aoom m3oaao3m mooa m3oaao3m
    ooom m3ommo3m mooo m3ommo3m
    ooom m6mmmm6m mooo m3ommo3m
    ooom 36555563 mooo m3ommo3m
    ooo3 65444445 3ooo m3ommo3m
    ooo3 54444443 3ooo m3ommo3m
    ooo3 54444444 3ooo m3ommo3m
    ooo3 54444444 3ooo m3ommo3m
    3333 54444444 3333 33333333
    3333 54444443 3333 33333333
    aoo3 54444433 3ooa oooooooo
    aoo3 44444444 3ooa aooooooa
    """,
    """
    iyy1 11yccyyi iyyi iyyccy11
    iyy1 141yyyyy yyyi yyyyy141
    iyyy y141yyyy yyyi yyyy141y
    iyyy yy141yyy yyyi yyy141yy
    dyi3 3yy141y3 3iyd 3yy141y3
    rpp3 3rp761p3 3ppr 3p166pr3
    rppr rpp661pr rppr rp155ppr
    rppr rppp141r rppr r141pppr
    rpp3 rpppp141 3ppr 141ppppr
    1111 14333311 1111 11333341
    1331 15333331 1331 13333351
    3333 3rrrrrr3 3333 3rrrrrr3
    """,
    """
    iyyi y431134y iyyi y431134y
    iyyi y35yy53y iyyi y35yy53y
    iyyi y35yy53y iyyi y35yy53y
    iyyi y16yy61y iyyi y34yy43y
    iyyi y17yy71y iyyi y34yy43y
    iyyi y34yy43y iyyi y34yy43y
    iyyi y34yy43y iyyi y34yy43y
    iyyi y34yy43y iyyi y34yy43y
    iyyi i33yy33i iyyi i33yy33i
    1441 14466441 1441 14444441
    1331 13355331 1331 13333331
    diid diiiiiid diid diiiiiid
    """,
    """
    diid i335533i diid i335533i
    iyyi yi3443iy iyyi yi3443iy
    iyyi iyYYYYyi iyyi yyyyyyyy
    iyyi iyyyyyyi iyyi yyyyyyyy
    iyyi iyyyyyyi iyyi yyyyyyyy
    iyyi iyy55yyi iyyi iyyyyyyi
    iyyi iy6116yi iyyi iyyyyyyi
    3443 351WC153 3443 34555543
    3443 341TT143 3443 34444443
    3333 33411433 3333 33333333
    1111 11333311 1111 11111111
    diid diiiiiid diid diiiiiid
    """,
    """
    3rr3 rp3113pr 3rr3 rp3113pr
    rppp ps5665sp pppr pssssssp
    rppp pssssssp pppr pppppppp
    rppp pppppppp pppr pppppppp
    3rrr rppppppr rrr3 rppppppr
    1ddi yyrrrryy idd1 yyrrrryy
    1331 33yyyy33 1331 33yyyy33
    3443 44333344 3443 44333344
    3443 44444444 3443 44444444
    3333 33333333 3333 33333333
    1221 13355331 1221 13333331
    1221 12233221 1221 12222221
    """,
    """
    2332 344yy443 2332 34433443
    3443 565yy565 3443 44555544
    3443 554yy455 3443 44444444
    3333 544yy445 3333 44444444
    3333 443yy344 3333 33333333
    3333 433yi334 3333 33333333
    2332 333yi333 2332 33333333
    2332 333ii333 2332 23333332
    1441 14566541 1441 14444441
    1331 13344331 1331 13333331
    2332 333ii333 2332 33333333
    1221 122dd221 1221 12222221
    """,
    """
    2332 355115yi i332 iy511553
    3443 556665yi i443 iy566655
    3443 55555Yy1 1443 1yY55555
    3443 4444Yy13 3443 31yY4444
    3443 444Yy134 3443 431yY444
    3443 44Yy1344 3443 4431yY44
    3443 4Yy13444 3443 44431yY4
    3333 iy134443 3333 344431yi
    333d d1333333 3333 3333331d
    1441 14466541 1441 14444441
    1331 13344331 1331 13333331
    diid iyyyyyyi diid iyyyyyyi
    """,
    """
    iyyi yr3113ry iyyi yr3113ry
    iyyi ypsssspy iyyi ypsssspy
    iyyi ysppppsy iyyi yppppppy
    iyyi yppppppy iyyi yppppppy
    iyyi ipprrppi iyyi ipprrppi
    iyyi ir3443ri iyyi ir3443ri
    iyyi i566665i iyyi i555555i
    iyyi i554455i iyyi i444444i
    iyyi i444444i iyyi i444444i
    iyyi i333333i iyyi i333333i
    1441 14455441 1441 14444441
    1331 13344331 1331 13333331
    """,
]


def rows_of(block, widths):
    lines = [line.split() for line in block.strip().splitlines()]
    for row in lines:
        if [len(piece) for piece in row] != widths:
            raise ValueError(f"Expected sections of width {widths}, got {row}")
    return ["".join(row) for row in lines]


def torso(atlas, index):
    lines = rows_of(CHESTS[index], [4, 8, 4, 8])
    wrap(atlas, "body", lines)
    rim = ("i", "d", "o", "i", "i", "i", "3", "3", "i", "y")[index]
    cap(atlas, "body", "top", "1", rim)
    cap(atlas, "body", "bottom", "1")
    # Same belt cutouts as Ad Astra. Tabs on each hip rise by one pixel.
    belt = ["."*24] * 7 + [lines[8][:6] + "...." + lines[8][10:18] + "...." + lines[8][22:]]
    belt += lines[8:]
    if index == 2:
        belt[-2] = "3333" + "55555554" + "3333" + "33333333"
        belt[-1] = "2222" + "33333333" + "2222" + "22222222"
    wrap(atlas, "belt", belt)


# Layers on the right arm only. The same artwork is mirrored at runtime.
# Outer sleeve rows stop at the elbow, leaving the glove on the inner box.
ARMS = [
    ("""
    5665 5665 4554 5665
    6776 6665 3443 5666
    6666 5554 3333 4555
    4554 443i diid i344
    1331 31iy iyyi yi13
    iyyi iyyi i..i iyyi
    """, """
    iyyi iyyi diid iyyi
    iyyi iyyi diid iyyi
    iyyi iyyi diid iyyi
    iyyi iyyi diid iyyi
    iyyi iyyi diid iyyi
    iyyi iyyi diid iyyi
    iddi yyyi diid iyyi
    iyyi yyyi diid iyyi
    diid iyyi diid iyyi
    1551 1651 1441 1551
    3443 4432 2332 2344
    2332 3331 1221 1333
    """, "6", "5"),
    ("""
    3psp sp55 4444 55ps
    pstp sp44 3333 44ps
    pspr pr43 2332 34rp
    rpr3 r343 2332 343r
    3331 3431 1221 1343
    1111 1111 1..1 1111
    """, """
    3333 3333 2332 3333
    3333 3333 2332 3333
    3333 3333 2332 3333
    3333 3333 2332 3333
    1111 1111 1111 1111
    dyyi iyyi diid iyyi
    1yy1 iyyi diid iyyi
    3spr sp43 2332 34ps
    3ppr pr43 2332 34rp
    1441 1441 1331 1441
    1331 1331 1111 1331
    3443 5443 1331 3445
    """, "p", "r"),
    ("""
    ommo mlmm oooo mmmo
    mllm lmmm oooo mmmm
    mmmm mmmo oooo ommm
    ommm mmmo oooo ommm
    ommo mmoo aooa oomm
    oooo oooo a..a oooo
    """, """
    mmmm mmmm oooo mmmm
    mmmm mmmm oooo mmmm
    mmmm mmmm oooo mmmm
    mmmm mmmm oooo mmmm
    ommo mmmo aooa ommm
    oooo oooo aooa oooo
    oaao oooo aaaa oooo
    x55x 5555 4444 5555
    4444 5432 3333 2344
    3443 4433 2332 3344
    3333 4332 2222 2333
    xxxx gggx xxxx xggg
    """, "m", "o"),
    ("""
    iYYy Yyyi iyyi iyyY
    yYYY Yyyy iyyi yyyY
    yyyy yyyi iyyi iyyy
    iyyy yyyi diid iyyy
    diid iyd3 3333 3dyi
    3rr3 3rr3 3..3 3rr3
    """, """
    iyyi iyyi diid iyyi
    iyyi iyyi diid iyyi
    iyyi iyyi diid iyyi
    iyyi iyyi diid iyyi
    iyyi iyyi diid iyyi
    rppp sppr 3rr3 rppp
    rppr pprr 3rr3 rrpp
    rrrr rrr3 3333 3rrr
    3rr3 rrr3 3333 3rrr
    rrr3 rrr3 3333 3rrr
    1551 1551 1331 1551
    3443 4431 1331 1344
    """, "y", "i"),
    ("""
    4565 5654 3443 4565
    5665 6654 3443 4566
    diid iyyi diid iyyi
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    iyyi yyyi i..i iyyy
    """, """
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    diid iyyi diid iyyi
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    diid iyyi diid iyyi
    1551 1551 1441 1551
    2332 3331 1221 1333
    """, "6", "5"),
    ("""
    iYYy Yyyi iyyi iyyY
    yYYy Yyyi iyyi iyyY
    yyyy yyyi diid iyyy
    iyyy yyyi diid iyyy
    iyyi yyyi diid iyyy
    diid iyyi d..d iyyi
    """, """
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    diid iyyi diid iyyi
    iyyi yyyi diid iyyy
    4554 6554 3443 4554
    4554 5543 2332 3445
    3443 4433 2332 3344
    iyyi yyyi diid iyyy
    diid iyyi diid iyyi
    """, "y", "i"),
    ("""
    rpss sspp rrrr ppss
    psst tssp rrrr psss
    pssp sspp rrrr ppss
    rppp pppp 3rr3 pppp
    3rrr rrrr 3333 rrrr
    diyi yyid d..d diyy
    """, """
    3333 3333 2332 3333
    3333 3333 2332 3333
    3333 3333 2332 3333
    3333 3333 2332 3333
    3333 3333 2332 3333
    1111 1111 1111 1111
    3333 3433 2332 3343
    3443 5543 2332 3445
    3443 5443 2332 3444
    3343 4433 2332 3344
    2332 3331 1221 1333
    2332 3331 1221 1333
    """, "p", "r"),
    ("""
    4566 6654 3443 4566
    5676 6654 3443 4566
    4555 5543 2332 3455
    3444 4433 2332 3344
    1333 3331 1221 1333
    3rr3 rrr3 3..3 3rrr
    """, """
    3333 3333 2332 3333
    3333 3333 2332 3333
    3333 3333 2332 3333
    3333 3333 2332 3333
    3333 3333 2332 3333
    rppr ppr3 3rr3 3rpp
    rppp ppr3 3rr3 3rpp
    rppp ppr3 3rr3 3rpp
    3rr3 rr33 3333 33rr
    1441 1551 1331 1441
    iyyi iyyd diid dyyi
    2332 3331 1221 1333
    """, "5", "4"),
    ("""
    4565 5665 3443 4565
    5665 6654 3443 4566
    4554 5544 3443 4455
    3443 4433 2332 3344
    3rpr ppr3 3rr3 3rpp
    3rpr pr33 3..3 33rp
    """, """
    3333 3333 2332 3333
    3333 3333 2332 3333
    3333 3333 2332 3333
    3333 3333 2332 3333
    3333 3333 2332 3333
    3rr3 rr33 3333 33rr
    3333 3333 2332 3333
    3443 4443 2332 3444
    1331 1331 1111 1331
    iYYy Yyyi iyyi iyyY
    iyyi yyyi diid iyyy
    diid iyyi diid iyyi
    """, "5", "4"),
    ("""
    iYYy Yyyi iyyi iyyY
    yYYy Yyyi iyyi iyyY
    yyyy yyyi diid iyyy
    iyyy yyyi diid iyyy
    iyyi yyyi diid iyyy
    diid iyyi i..i iyyi
    """, """
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    diid iyyi diid iyyi
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    rpsp spp3 3rr3 3pps
    3rpp ppr3 3rr3 3rpp
    1331 3331 1221 1333
    """, "y", "i"),
]

# Thigh, knee and lower leg. Side rows 9-11 are open inside the boot.
LEGS = [
    """
    diid iyii diid iyid
    iyyi yyyi diid iyyi
    iyyi yyyi diid iyyi
    iyyi yyyi diid iyyi
    iy45 6763 4iid iyyi
    id55 6553 4ddd dddi
    iy34 5543 3iid iiyd
    iyi1 3331 diid iyyi
    diid iyyi diid iyyi
    """,
    """
    2332 3443 2332 3443
    3443 5654 2332 4554
    3443 5543 2332 4443
    3343 4433 2332 3333
    33rp ssp3 3332 3333
    11pr spp3 3111 1111
    33rr pp31 3332 3333
    3333 3rr3 3333 3333
    3333 3333 3333 3333
    """,
    """
    aoo3 4444 4ooa oooo
    aoo3 5444 4ooa ommo
    aoo3 5443 3ooa ommo
    aoo3 3333 3ooa oooo
    ooom mmmo oooa oomm
    oooo ommo aaaa aaaa
    ooom mmmo aooa oooo
    ooom mmoo aooa oooo
    oooo oooo aaaa oooo
    """,
    """
    3rr3 rppr 3rr3 rppr
    rppp sppr 3rr3 rppp
    cyYy Yycr 3rr3 rpp3
    ciii yicr 3rr3 rpp3
    cyyy yicr 3rr3 rpr3
    3rr3 3rr3 3333 3333
    3345 5543 3333 3rr3
    3344 4433 3333 3rr3
    3333 3333 3333 3333
    """,
    """
    diid iyyi diid iyyi
    iy45 5yyi diid iyyi
    i566 65yi diid iyyi
    i455 54yi diid iyyi
    i344 43yi diid iyyi
    di33 3yyi diid iyyi
    iyyi yyyi diid iyyy
    iyyi yyyi diid iyyy
    diid iyyi diid iyyi
    """,
    """
    diid iyii diid iyid
    iyyi yyyi diid iyyi
    iyyi yyyi diid iyyi
    iyyi yyyi diid iyyi
    iyyi yyyi diid iyyi
    iy45 6554 4iid iyyi
    di34 5443 3iid iyyi
    iy13 3331 diid iyyi
    diid iyyi diid iyyi
    """,
    """
    2332 3443 2332 3443
    3443 5654 2332 4554
    3443 5543 2332 4443
    3343 4433 2332 3333
    2332 3333 2332 3333
    3345 5543 3332 3333
    3344 4433 3332 3333
    3333 3333 3333 3333
    3rr3 3rr3 3333 3333
    """,
    """
    2332 3443 2332 3443
    3443 5654 2332 4554
    334d y553 2332 3443
    334d y443 2332 3443
    334d y433 2332 3333
    333d y543 3332 3333
    333d i443 3332 3333
    333d i333 3332 3333
    3333 3333 3333 3333
    """,
    """
    diid iyyi diid iyyi
    iyyi Yyyi diid iyyi
    iyyi yyyi diid iyyi
    iyyi yyyi diid iyyi
    iyyi yyyi diid iyyi
    diid iyyi diid diid
    iyyi yyyi diid iyyi
    iyyi yyyi diid iyyi
    diid iyyi diid iyyi
    """,
    """
    diid ii33 2332 33ii
    iyyi yY54 2332 35yy
    iyyi yy54 2332 34yy
    iyyi yy43 2332 34yy
    iyyi yy43 2332 34yy
    iyyi yy53 2332 33yy
    iyyi yy43 2332 33yy
    iyyi yy33 2332 33yy
    diid ii33 2332 33ii
    """,
]

# Five exposed boot rows, starting directly below the knee.
BOOTS = [
    """
    diid iyyi diid iyyi
    1551 1551 1441 1551
    3445 6764 5433 3443
    3444 5543 4433 3443
    1111 1111 1111 1111
    """,
    """
    3rp3 5543 3333 3443
    dyyi iyyd diid iyyi
    3445 6553 4333 3443
    3334 5432 3333 3333
    1111 1111 1111 1111
    """,
    """
    4554 5654 4444 4554
    3443 4433 3333 3443
    xggh 6553 hggx xggx
    xggg 4432 gggx xggx
    xxxx xxxx xxxx xxxx
    """,
    """
    1441 1451 1331 1441
    3pp3 ppr3 3333 3pp3
    344p spp3 r333 3443
    333r prr2 3333 3333
    1111 1111 1111 1111
    """,
    """
    diid iyyd diid iyyi
    iyyi yyyi diid iyyi
    iyyi yyyi diid iyyi
    iy45 6764 54id iyyi
    1111 1111 1111 1111
    """,
    """
    1441 1441 1331 1331
    34iy Yyyi ii43 3443
    34iy yyyi ii43 3443
    33di iyyi id33 3333
    1111 1111 1111 1111
    """,
    """
    3rpp spr3 3333 3rr3
    iyyi iyyd diid iyyi
    3rpp spp3 3333 3rr3
    33rr prr3 3333 3333
    1111 1111 1111 1111
    """,
    """
    1441 1551 1331 1441
    334d y433 2332 3443
    334d i543 2332 3443
    3445 6654 4333 3333
    1111 1111 1111 1111
    """,
    """
    diid iyyi diid iyyi
    iyyi yyyi diid iyyi
    iyyi Yyyi diid iyyi
    3443 4454 3333 3443
    1111 1111 1111 1111
    """,
    """
    iyyi yy43 2332 34yy
    iyyi yy33 2332 33yy
    3rpp spp3 3333 3rr3
    33rr prr3 3333 3333
    1111 1111 1111 1111
    """,
]


def limbs(atlas, index):
    def four(block):
        return rows_of(block, [4]*4)

    outer, inner, color, edge = ARMS[index]
    wrap(atlas, "shell", four(outer) + ["."*16]*6)
    cap(atlas, "shell", "top", color, edge)
    wrap(atlas, "arm", four(inner))
    cap(atlas, "arm", "top", color)
    cap(atlas, "arm", "bottom", "1", "2")
    wrap(atlas, "leg", four(LEGS[index]) + ["."*16]*3)
    face(atlas, "leg", "top", [four(LEGS[index])[0][4:8]] * 4)
    wrap(atlas, "boot", ["."*16]*7 + four(BOOTS[index]))
    cap(atlas, "boot", "bottom", "x", "1")


# The tank faces are on the pack's BACK, at (50, 50). The short edges
# and end caps carry the cylinder rims, cradle and support bands around.
PACKS = [
    ("""
    3463 3555335553
    4564 5665445665
    4564 6776556776
    3453 5565335565
    3453 5565335565
    3453 5565335565
    1221 2222222222
    1331 1333333331
    3453 5565335565
    3453 5565335565
    3453 5565335565
    3443 4554334554
    2332 3333223333
    1221 1221111221
    """, "5", "3"),
    ("""
    3443 3555555553
    4554 5666556665
    3443 4565555654
    3343 4561111654
    3333 3551WH1553
    3333 3451YY1543
    3333 3451yy1543
    3333 3451id1543
    3333 3451111543
    3333 3444444443
    2332 3344444433
    2332 2334444332
    1221 2233333322
    1111 1112222111
    """, "4", "3"),
    ("""
    3343 3455555543
    3443 54mllllm45
    34oa 4mmmmmmmo4
    34oa 4mmmmmmoo4
    34oa 4oooooooa4
    34aa 4ooaaaaaa4
    3343 3111111113
    3343 3455555543
    3343 3411111143
    3343 3455555543
    3343 3411111143
    3343 3455555543
    3343 3444444443
    2332 2333333332
    """, "o", "3"),
    ("""
    2332 2334554332
    3443 3456666543
    3453 45iyYYyi54
    34id 4iyYYYYyi4
    34id 4iyyYYyyi4
    34id 4iyyYYyyi4
    1111 1111111111
    1331 1333663331
    34id 4iyyYYyyi4
    34id 4iyyYYyyi4
    34id 4iyyyyyyi4
    34id 45diiiid54
    3443 3455555543
    2332 2334444332
    """, "5", "3"),
    ("""
    3443 3344444433
    4554 4666666664
    iyyi y67777776y
    iyyi y55555555y
    diid i44444444i
    2332 2333333332
    1111 1111111111
    3443 3444444443
    4554 4666666664
    iyyi y67777776y
    iyyi y55555555y
    diid i44444444i
    2332 2333333332
    1111 1111111111
    """, "5", "3"),
    ("""
    diid ii335533ii
    iyyi ii566665ii
    iyyi yy556654yy
    iyyi yy576654yy
    iyyi yy576654yy
    iyyi yy576654yy
    iyyi yy576654yy
    iyyi yy576654yy
    iyyi yy576654yy
    iyyi yy576654yy
    3443 3334444333
    3333 1113333111
    diid ii344443ii
    cddc dd133331dd
    """, "5", "i"),
    ("""
    3rr3 3rrr33rrr3
    rppr rssprrpssr
    rppr pspprrppsp
    rppr pppprrpppp
    3rr3 rrrr33rrrr
    iddi yyrrrrrryy
    2332 33yyyyyy33
    3443 4554334554
    3443 4554334554
    3443 4554334554
    3443 4554334554
    3333 3443333443
    2332 2333223332
    1111 1111111111
    """, "p", "r"),
    ("""
    3443 3333444443
    4554 4444566665
    3443 3333rpsppr
    3443 3113rpsppr
    3333 3WH3rpsppr
    3333 3yy3rpsppr
    3333 3yy3rpsppr
    3333 3yy3rpsppr
    3333 3id3rpsppr
    3333 3113rpsppr
    3333 3333rppprr
    3443 3443455554
    2332 2333344443
    1111 1111111111
    """, "5", "3"),
    ("""
    3443 3444455543
    4554 4555566654
    3443 4566666654
    3443 4555555554
    3443 4555555554
    3443 4555555554
    3333 3444444443
    1111 1111111111
    diid diiiiiiiid
    iyyi iyYYYYYYyi
    iyyi iyyyyyyyyi
    iyyi iyyyyyyyyi
    diid diiiiiiiid
    1331 1333333331
    """, "5", "3"),
    ("""
    3443 3444334443
    4554 4555335554
    diid iyyi33iyyi
    iyyi yYYy33yYYy
    iyyi yYYy33yYYy
    iyyi yYYy33yYYy
    iyyi yYYy33yYYy
    iyyi yYYy33yYYy
    iyyi yYYy33yYYy
    iyyi yYYy33yYYy
    diid iyyi33iyyi
    3rr3 3rrr33rrr3
    3pp3 rppprrpppr
    1111 1111111111
    """, "4", "3"),
]


def air_pack(atlas, index):
    block, color, rim = PACKS[index]
    rows = []
    for line in block.strip().splitlines():
        edge, back = line.split()
        rows.append(edge[::-1] + "2333333332" + edge + back)
    wrap(atlas, "pack", rows)
    cap(atlas, "pack", "top", color, rim)
    cap(atlas, "pack", "bottom", "2", "1")


def worn(index):
    atlas = Image.new("RGBA", (64, 64))
    hood(atlas, index)
    torso(atlas, index)
    limbs(atlas, index)
    air_pack(atlas, index)
    return atlas


# Preview sheets. Type uses system fonts only, with a Pillow fallback.
GRAPHITE = "#232528"
PALE = "#f4f3ee"
STUDY = "#e3e824"
SOFT = "#bac0c2"
GREY = "#999b9c"


@lru_cache(None)
def typeface(size, bold=True):
    names = (("segoeuib.ttf", "DejaVuSans-Bold.ttf", "Arial Bold.ttf") if bold else
             ("segoeui.ttf", "DejaVuSans.ttf", "Arial.ttf"))
    for path in names:
        try:
            return ImageFont.truetype(path, size)
        except OSError:
            pass
    return ImageFont.load_default(size=size)


def label(draw, xy, string, size, color=PALE, bold=True, align="lm"):
    draw.text(xy, string, font=typeface(size, bold), fill=color, anchor=align)


def title(draw, width, section, detail):
    label(draw, (32, 39), "HAZHEAT", 32, STUDY)
    x = 32 + round(typeface(32).getlength("HAZHEAT")) + 22
    draw.line((x, 24, x, 58), fill="#626568", width=2)
    label(draw, (x+22, 40), section, 27)
    label(draw, (width-32, 41), detail, 18, SOFT, False, "rm")


def item_sheet(ad, ac, qc, designs, round_two=False):
    rows = [] if round_two else [
        ("AD ASTRA", "Netherite", ad), ("ALEX'S CAVES", "Hazmat", ac),
        ("QUICREATE", "Current Hazheat", qc)]
    refs = len(rows)
    order = ROUND_TWO if round_two else range(4)
    rows.extend((f"V{i+1}", NAMES[i], designs[i]) for i in order)
    width, top, left, step = 1048, 130, 302, 180
    out = Image.new("RGB", (width, top + len(rows)*step + 24), GRAPHITE)
    draw = ImageDraw.Draw(out)
    title(draw, width, "Item icons", "16 x 16 px    /    10x")
    for i, part in enumerate(("Helmet", "Suit", "Pants", "Boots")):
        label(draw, (left + step*i + 90, 103), part, 21, PALE, True, "mm")

    for j, (tag, name, art) in enumerate(rows):
        y = top + step*j
        draw.rectangle((24, y, width-25, y+step-1), fill="#c3c4c5")
        draw.rectangle((24, y, left-1, y+step-1), fill="#303337" if j < refs else "#383b3f")
        if j:
            draw.line((24, y, left-1, y), fill="#515357", width=2)
        label(draw, (46, y+65), tag, 17, SOFT if j < refs else STUDY)
        label(draw, (46, y+100), name, 26)
        for i, im in enumerate(art[:4]):
            x = left + i*step
            draw.rectangle((x+4, y+4, x+175, y+175), fill="#ececed")
            draw.polygon([(x+4, y+4), (x+175, y+4), (x+170, y+9),
                          (x+9, y+170), (x+4, y+175)], fill="#626568")
            draw.rectangle((x+10, y+10, x+169, y+169), fill=GREY)
            icon = im.resize((160, 160), Image.Resampling.NEAREST)
            out.paste(icon, (x+10, y+10), icon)
    return out


def worn_sheet(ad, qc, designs, round_two=False):
    cells = [] if round_two else [
        ("AD ASTRA", "Netherite", ad[4]), ("QUICREATE", "Current Hazheat", qc[4])]
    refs = len(cells)
    order = ROUND_TWO if round_two else range(4)
    cells.extend((f"V{i+1}", NAMES[i], designs[i][4]) for i in order)
    width, cw, ch = 1056, 496, 414
    out = Image.new("RGB", (width, 88 + (len(cells)//2)*ch + 10), GRAPHITE)
    draw = ImageDraw.Draw(out)
    title(draw, width, "Worn armour", "Front and back    /    64 x 64 px")
    for j, (tag, name, atlas) in enumerate(cells):
        x, y = 24 + 512*(j % 2), 88 + ch*(j // 2)
        draw.rectangle((x, y, x+cw-1, y+397), fill="#aaacae")
        draw.rectangle((x, y, x+cw-1, y+48), fill="#383b3f")
        label(draw, (x+18, y+23), name, 23)
        label(draw, (x+cw-18, y+24), tag, 17, SOFT if j < refs else STUDY, True, "rm")
        for back in (False, True):
            glass = j >= refs and order[j-refs] in GLASS
            figure = render(atlas, back, show_face=glass)
            if j >= refs:
                palette = {c for count, c in figure.getcolors(1024)}
                if any(lit(SKIN, gain) in palette for gain in (1.12, .79, .99)):
                    raise ValueError(f"Visible skin in {name}")
            cx, floor_y = x + (370 if back else 126), y + 377
            for rx, ry, fill in [(78, 10, "#a1a3a5"), (65, 8, "#95979a"), (49, 6, "#878a8e")]:
                draw.ellipse((cx-rx, floor_y-ry-5, cx+rx, floor_y+ry-5), fill)
            out.paste(figure, (cx - figure.width//2, floor_y - figure.height), figure)
    return out


README = """# Hazheat space suit mockups

- **v1 · Plated hazmat** pairs a yellow rubber shell with a short netherite breastplate, joint guards and twin tanks.
- **v2 · Sealed netherite** uses split plum armour, yellow compression seals, matching mask cartridges and a recessed tank gauge.
- **v3 · Heat worker** combines ochre canvas, a long heat apron, heavy gauntlets and amber furnace glass.
- **v4 · Rescue rig** pairs a high-visibility hood and yoke with a diagonal lifting harness and a single yellow air cylinder.
- **v5 · Tank harness** uses a closed mask and twin buckled straps to carry two horizontal tanks over a yellow rubber suit.
- **v6 · Pressure belt** pairs amber glass and a single upright tank with a blue gauge set into the waist plate.
- **v7 · Forge mantle** has a closed mask with amber goggles and a yellow seal under a broad plum shoulder plate.
- **v8 · Spine seal** combines pale yellow-green glass, a vertical yellow chest seal and a gauge beside the offset tank.
- **v9 · Blast jacket** pairs a closed mask and dark jacket with a yellow sling, rubber trousers and matching boots.
- **v10 · Flank guards** frames a dark breastplate with yellow sleeves, outer leg panels and twin tanks under a smoky blue visor.

[Compare the icons](preview_items.png) at 10× or [compare the worn suits](preview_worn.png) from the front and back. The fitting preview uses the supplied box pivots for the plain player and the inflated armour. It is an offline rendering.

Round two shows v1, v2 and v5–v10 as [item icons](preview_items_round2.png) and [worn suits](preview_worn_round2.png). The face under each glass visor appears only in the preview.

## Install one set

Use all five files from the chosen version. Paths on the right are relative to `src/main/resources/assets/quicreate/textures/`.

| Mockup | Install as |
| --- | --- |
| `hazheat_space_helmet.png` | `item/hazheat_space_helmet.png` |
| `hazheat_space_suit.png` | `item/hazheat_space_suit.png` |
| `hazheat_space_pants.png` | `item/hazheat_space_pants.png` |
| `hazheat_space_boots.png` | `item/hazheat_space_boots.png` |
| `hazheat_space_suit_worn.png` | `entity/armor/hazheat_space_suit.png` |

## Regenerate

Run `python -B tools/hazheat-mockups/gen_hazheat.py` from the repository root with Python 3.10+ and Pillow 10.1+. The generator reads the current Quicreate PNGs and the original Ad Astra 1.15.21 and Alex's Caves 2.0.2 jars. Pass `--mods PATH` to use another PrismLauncher mods directory. Use `--round2` to generate only v5–v10, the round two previews and this README without reading `src/`. The generator checks the icon silhouettes, including the combined Ad Astra visor and frame plus the small filters. It also checks the closed hoods, glass opacity and layer openings. Only changed files in this mockup folder are written. Use `--check` to compare all outputs in memory without writing.
"""


def check_art(index, art, ad, ac):
    """Check silhouettes, glass placement, coverage and layer openings."""
    glass = index in GLASS
    mask = ac[0]
    visor = ad[5].getchannel("A").tobytes() if glass else None
    if glass:
        # The two Ad Astra icon layers are disjoint. Only the two
        # three-pixel cartridge edges extend beyond their combined outline.
        mask = Image.alpha_composite(ad[5], ad[0])
        for x in (2, 13):
            for y in (9, 10, 11):
                mask.putpixel((x, y), P["1"])

    for icon, ref, name in zip(art[:4], (mask, *ad[1:4]), PARTS, strict=True):
        if icon.mode != "RGBA" or icon.size != (16, 16):
            raise ValueError(f"Invalid {name} format")
        if not 8 <= len(icon.getcolors())-1 <= 14:
            raise ValueError(f"Invalid {name} colour count")
        target = ref.getchannel("A").tobytes()
        for n, a in enumerate(icon.getchannel("A").tobytes()):
            if visor and name == "helmet" and visor[n]:
                if not 90 <= a <= 140:
                    raise ValueError("Missing or opaque icon glass")
            elif a != target[n]:
                raise ValueError(f"Changed {name} silhouette at {n%16}, {n//16}")

    atlas = art[4]
    if atlas.mode != "RGBA" or atlas.size != (64, 64):
        raise ValueError("Invalid worn texture format")
    alpha = atlas.getchannel("A")
    original = ad[4].getchannel("A")
    if glass:
        box = (0, 0, 32, 16)
        if alpha.crop(box).tobytes() != original.crop(box).tobytes():
            raise ValueError("Changed helmet opening or rear coverage")
        lo, hi = alpha.crop((40, 8, 48, 16)).getextrema()
        if lo < 90 or hi > 140:
            raise ValueError("Front pane must be clear across the entire face")
    else:
        for u, v, w, h in layout("head").values():
            if alpha.crop((u, v, u+w, v+h)).getextrema() != (255, 255):
                raise ValueError("The hood must be opaque on every face")

    # Round one's closed lenses keep their original 244-alpha highlights.
    if index >= 4:
        for y in range(16):
            for x in range(64):
                a = alpha.getpixel((x, y))
                if a not in (0, 255) and not (glass and 90 <= a <= 140 and
                                              0 < original.getpixel((x, y)) < 255):
                    raise ValueError(f"Unexpected glass at {x}, {y}")
    for y in range(16, 64):
        for x in range(64):
            old = original.getpixel((x, y))
            if alpha.getpixel((x, y)) != (255 if old == 255 else 0):
                raise ValueError(f"Unexpected layer coverage at {x}, {y}")
    print(f"v{index+1}  {NAMES[index]}  OK")


def png(im):
    buf = BytesIO()
    im.save(buf, format="PNG", compress_level=9)
    return buf.getvalue()


def generate(mods=MODS, round_two_only=False):
    ad, ac, qc = references(mods, None if round_two_only else TEXTURES)
    designs = [icons(i) + [worn(i)] for i in range(len(NAMES))]
    files = {}
    for i, art in enumerate(designs):
        check_art(i, art, ad, ac)
        if round_two_only and i < 4:
            continue
        for name, im in zip((*PARTS, "suit_worn"), art, strict=True):
            files[f"v{i+1}/hazheat_space_{name}.png"] = png(im)
    if not round_two_only:
        files["preview_items.png"] = png(item_sheet(ad, ac, qc, designs))
        files["preview_worn.png"] = png(worn_sheet(ad, qc, designs))
    files["preview_items_round2.png"] = png(item_sheet(ad, ac, qc, designs, round_two=True))
    files["preview_worn_round2.png"] = png(worn_sheet(ad, qc, designs, round_two=True))
    files["README.md"] = README.encode("utf-8")
    return files


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mods", type=Path, default=MODS, help="PrismLauncher mods directory")
    parser.add_argument("--check", action="store_true", help="Verify generated files without writing")
    parser.add_argument("--round2", action="store_true",
                        help="Only output v5-v10, round two previews and README, without reading src")
    args = parser.parse_args()
    # Finish drawing, validating and encoding everything before any writes.
    files = generate(args.mods, args.round2)
    changed = []
    for rel, data in files.items():
        path = HERE / rel
        if not path.resolve().is_relative_to(HERE):
            raise ValueError(f"Refusing to write outside {HERE}")
        if path.is_file() and path.read_bytes() == data:
            continue
        changed.append(rel)
        if not args.check:
            if not path.parent.exists():
                path.parent.mkdir()
            path.write_bytes(data)
    if args.check and changed:
        raise SystemExit("Missing or different files: " + ", ".join(changed))
    print(f"Checked {len(files)} outputs, wrote {len(changed)}.")


if __name__ == "__main__":
    main()
