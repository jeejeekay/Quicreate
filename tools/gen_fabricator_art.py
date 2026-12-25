"""Circuit Fabricator art: block textures, animated lamp overlay and the screen panel.

Run from the repo root:  python tools/gen_fabricator_art.py
Writes src/main/resources/assets/quicreate/textures/block/circuit_fabricator/*.png (+ lights.png.mcmeta)
and textures/gui/circuit_fabricator.png (styled after Create Utilities' Void Chest screen). Re-running overwrites hand edits.

The look follows an ICT bed-of-nails tester: cream cabinet, blue-framed sheets on the head, a dark fixture
plate with blue pins, coloured buttons on the base. Front texture layout matches the block model's north
faces (u = 16 - x, v = 16 - y): rows 0-4 head front (y 11-16), rows 11-12 shelf edge (y 3-5),
rows 13-15 cabinet front (y 0-3). lights.png has the same layout, lamps only.
"""
import json
import os
from PIL import Image

ROOT = os.path.join('src', 'main', 'resources', 'assets', 'quicreate', 'textures')
BLOCK = os.path.join(ROOT, 'block', 'circuit_fabricator')
GUI = os.path.join(ROOT, 'gui')

CREAM = (233, 228, 212, 255)
CREAM_HI = (246, 243, 233, 255)
CREAM_LO = (205, 198, 180, 255)
EDGE = (150, 144, 130, 255)
BLUE = (43, 79, 158, 255)
BLUE_HI = (74, 111, 192, 255)
PAPER = (240, 242, 247, 255)
INKLINE = (165, 176, 198, 255)
SLATE = (57, 65, 79, 255)
SLATE_HI = (78, 88, 104, 255)
PIN = (70, 130, 220, 255)
PIN_HI = (150, 195, 255, 255)
METAL = (170, 174, 180, 255)
METAL_HI = (210, 214, 220, 255)
METAL_LO = (120, 124, 132, 255)
CLEAR = (0, 0, 0, 0)

# Lamps: (x, row) -> (unlit colour, lit colour). Buttons on the cabinet (row 14), status lamps on the head (row 4).
LAMPS = {
    (3, 14): ((140, 110, 30, 255), (255, 214, 64, 255)),   # yellow
    (5, 14): ((40, 60, 120, 255), (90, 160, 255, 255)),    # blue
    (9, 14): ((110, 30, 30, 255), (255, 70, 60, 255)),     # red
    (11, 14): ((110, 30, 30, 255), (255, 70, 60, 255)),    # red
    (13, 14): ((30, 90, 50, 255), (80, 255, 130, 255)),    # green
    (3, 4): ((30, 90, 50, 255), (80, 255, 130, 255)),      # head: green
    (5, 4): ((140, 110, 30, 255), (255, 214, 64, 255)),    # head: amber
    (11, 4): ((40, 60, 120, 255), (90, 160, 255, 255)),    # head: blue
    (12, 4): ((40, 60, 120, 255), (90, 160, 255, 255)),
}
# Which lamps are on in each frame of the blink (index into LAMPS order).
FRAMES = [
    [0, 4, 5, 7],
    [1, 4, 6, 8],
    [2, 3, 5, 7, 8],
    [1, 4, 6],
]


def img(w=16, h=16, fill=CREAM):
    return Image.new('RGBA', (w, h), fill)


def rect(im, x0, y0, x1, y1, c):
    """Fill x0..x1-1, y0..y1-1."""
    for x in range(x0, x1):
        for y in range(y0, y1):
            im.putpixel((x, y), c)


def front():
    im = img()
    # Head front, rows 0-4: trim, two blue-framed sheets, lamp strip.
    rect(im, 0, 0, 16, 1, CREAM_HI)
    for x0 in (1, 8):
        rect(im, x0, 1, x0 + 7, 4, BLUE)
        rect(im, x0 + 1, 1, x0 + 6, 4, PAPER)
        for x in range(x0 + 1, x0 + 6, 2):
            im.putpixel((x, 2), INKLINE)
        im.putpixel((x0 + 2, 3), INKLINE)
        im.putpixel((x0 + 4, 3), INKLINE)
    rect(im, 0, 4, 16, 5, CREAM_LO)
    # Rows 5-10 are behind the shelf opening (not on any front face): plain.
    rect(im, 0, 5, 16, 11, CREAM)
    # Shelf edge, rows 11-12: dark plate, blue pin heads.
    rect(im, 0, 11, 16, 13, SLATE)
    for x in range(2, 15, 2):
        im.putpixel((x, 11), PIN)
    # Cabinet front, rows 13-15: trim, button row, shadow.
    rect(im, 0, 13, 16, 14, CREAM_HI)
    rect(im, 0, 14, 16, 15, CREAM)
    rect(im, 0, 15, 16, 16, CREAM_LO)
    im.putpixel((7, 14), METAL_LO)   # key switch
    im.putpixel((7, 13), METAL)
    for (x, row), (off, _on) in LAMPS.items():
        im.putpixel((x, row), off)
    return im


def lights():
    order = list(LAMPS.items())
    sheet = Image.new('RGBA', (16, 16 * len(FRAMES)), CLEAR)
    for f, on in enumerate(FRAMES):
        for i in on:
            (x, row), (_off, lit) = order[i]
            sheet.putpixel((x, 16 * f + row), lit)
            # a soft halo on the cabinet buttons
            if row == 14:
                for dx in (-1, 1):
                    r, g, b, _ = lit
                    sheet.putpixel((x + dx, 16 * f + row), (r, g, b, 90))
    return sheet


def side():
    im = img()
    rect(im, 0, 0, 16, 1, CREAM_HI)
    rect(im, 0, 5, 16, 6, CREAM_LO)      # head underside line (y 11)
    rect(im, 0, 6, 16, 11, (224, 219, 202, 255))
    rect(im, 0, 12, 16, 13, CREAM_LO)    # cabinet top line (y 3)
    rect(im, 0, 15, 16, 16, CREAM_LO)
    for y in range(16):
        im.putpixel((0, y), EDGE)
        im.putpixel((15, y), EDGE)
    # vent slots on the head side
    for x in range(4, 12, 2):
        rect(im, x, 2, x + 1, 4, CREAM_LO)
    return im


def top():
    im = img()
    for x in range(16):
        im.putpixel((x, 0), EDGE)
        im.putpixel((x, 15), EDGE)
    for y in range(16):
        im.putpixel((0, y), EDGE)
        im.putpixel((15, y), EDGE)
    for y in (4, 6, 8, 10):
        rect(im, 4, y, 12, y + 1, CREAM_LO)
    return im


def fixture():
    im = img(fill=SLATE)
    for x in range(16):
        im.putpixel((x, 0), SLATE_HI)
    for y in range(2, 15, 3):
        for x in range(2, 15, 3):
            im.putpixel((x, y), PIN)
            if x + 1 < 16:
                im.putpixel((x, y - 1 if y > 0 else y), PIN_HI)
    return im


def inner():
    im = img(fill=(218, 214, 200, 255))
    rect(im, 0, 0, 16, 1, CREAM_LO)
    # pressure gauge
    for x, y in [(7, 6), (8, 6), (6, 7), (9, 7), (6, 8), (9, 8), (7, 9), (8, 9)]:
        im.putpixel((x, y), METAL_LO)
    rect(im, 7, 7, 9, 9, (245, 245, 245, 255))
    im.putpixel((8, 7), (200, 40, 40, 255))
    # cable
    for y in range(10, 16):
        im.putpixel((12, y), (40, 40, 44, 255))
    return im


def press():
    im = img(fill=METAL)
    for i in range(16):
        im.putpixel((i, 0), METAL_HI)
        im.putpixel((0, i), METAL_HI)
        im.putpixel((i, 15), METAL_LO)
        im.putpixel((15, i), METAL_LO)
    return im


def bottom():
    return img(fill=CREAM_LO)


# ------------------------------------------------------------------ GUI
# Styled after Create Utilities' Void Chest screen: a dark navy machine panel with a teal rim and dark slots,
# over a plain grey inventory panel (vanilla bevels) with a notched top.

GW, GH = 176, 190
RIM_OUT = (12, 55, 48, 255)
TEAL = (44, 205, 177, 255)
NAVY = (40, 37, 56, 255)
NAVY_HI = (58, 54, 78, 255)
NAVY_LO = (67, 61, 80, 255)
DSLOT_EDGE = (0, 0, 10, 255)
DSLOT_FILL = (16, 15, 36, 255)
GREY = (199, 199, 199, 255)
GREY_LO = (85, 85, 85, 255)
BLACK = (0, 0, 0, 255)
WHITE = (255, 255, 255, 255)
SLOT_DARK = (55, 55, 55, 255)
SLOT_FILL = (139, 139, 139, 255)
GAUGE = (10, 9, 22, 255)
#: where the grey panel starts: y at the left, y at the right, and the slope between
PANEL_L, PANEL_R, NOTCH_X0, NOTCH_X1 = 91, 95, 62, 66


def dark_slot(im, x, y, size=18):
    rect(im, x, y, x + size, y + size, DSLOT_EDGE)
    rect(im, x + 1, y + 1, x + size - 1, y + size - 1, DSLOT_FILL)


def slot(im, x, y, size=18):
    """A vanilla slot frame whose item area starts at (x+1, y+1)."""
    rect(im, x, y, x + size, y + size, SLOT_FILL)
    rect(im, x, y, x + size - 1, y + 1, SLOT_DARK)
    rect(im, x, y, x + 1, y + size - 1, SLOT_DARK)
    rect(im, x + 1, y + size - 1, x + size, y + size, WHITE)
    rect(im, x + size - 1, y + 1, x + size, y + size, WHITE)


def arrow(im, x, y, c):
    """A right arrow 18x14 at x, y."""
    for yy in range(4, 10):
        for xx in range(0, 11):
            im.putpixel((x + xx, y + yy), c)
    for i in range(7):
        for yy in range(i, 14 - i):
            im.putpixel((x + 11 + i, y + yy), c)


def panel_top(x):
    """First row of the grey panel at column x (the notch slopes down between NOTCH_X0 and NOTCH_X1)."""
    if x < NOTCH_X0:
        return PANEL_L
    if x >= NOTCH_X1:
        return PANEL_R
    return PANEL_L + (x - NOTCH_X0) * (PANEL_R - PANEL_L) // (NOTCH_X1 - NOTCH_X0)


def gui():
    im = Image.new('RGBA', (256, 256), (0, 0, 0, 0))
    # machine panel: dark outline, 2 px teal rim, navy fill
    bottom = PANEL_R + 4
    rect(im, 1, 0, GW - 1, bottom, RIM_OUT)
    rect(im, 0, 1, GW, bottom - 1, RIM_OUT)
    rect(im, 2, 2, GW - 2, bottom - 2, TEAL)
    rect(im, 4, 4, GW - 4, bottom - 4, NAVY)
    rect(im, 4, bottom - 6, GW - 4, bottom - 4, NAVY_LO)
    # title strip
    rect(im, 4, 18, GW - 4, 19, NAVY_HI)
    # FE gauge (fill area 9..15 x 24..86)
    rect(im, 8, 23, 16, 87, DSLOT_EDGE)
    rect(im, 9, 24, 15, 86, GAUGE)
    for y in range(28, 86, 8):
        im.putpixel((16, y), TEAL)
    # example circuit: teal-ringed dark slot
    rect(im, 23, 44, 45, 66, TEAL)
    dark_slot(im, 25, 46)
    # materials: a slightly raised bed of dark slots
    rect(im, 61, 20, 121, 70, NAVY_HI)
    for i in range(6):
        dark_slot(im, 65 + (i % 3) * 18, 31 + (i // 3) * 18)
    # progress arrow outline (fill sprite at 176,0)
    arrow(im, 123, 48, NAVY_LO)
    arrow(im, 176, 0, TEAL)
    # output: teal frame, dark slot
    rect(im, 140, 42, 166, 68, TEAL)
    rect(im, 142, 44, 164, 66, NAVY)
    dark_slot(im, 144, 46)
    # grey inventory panel with a notched top, vanilla bevels
    for x in range(GW):
        top = panel_top(x)
        for y in range(top, GH):
            im.putpixel((x, y), GREY)
        im.putpixel((x, top), BLACK)
        if 0 < x < GW - 1:
            im.putpixel((x, top + 1), WHITE)
            im.putpixel((x, top + 2), WHITE)
    rect(im, 0, PANEL_L, 1, GH - 1, BLACK)
    rect(im, GW - 1, PANEL_R, GW, GH - 1, BLACK)
    rect(im, 1, GH - 1, GW - 1, GH, BLACK)
    rect(im, 1, PANEL_L + 1, 3, GH - 2, WHITE)
    rect(im, 3, GH - 3, GW - 1, GH - 1, GREY_LO)
    rect(im, GW - 3, PANEL_R + 3, GW - 1, GH - 1, GREY_LO)
    im.putpixel((0, GH - 1), (0, 0, 0, 0))
    im.putpixel((GW - 1, GH - 1), (0, 0, 0, 0))
    # player inventory
    for r in range(3):
        for c in range(9):
            slot(im, 7 + c * 18, 107 + r * 18)
    for c in range(9):
        slot(im, 7 + c * 18, 165)
    return im


def main():
    os.makedirs(BLOCK, exist_ok=True)
    os.makedirs(GUI, exist_ok=True)
    for name, fn in [('front', front), ('side', side), ('top', top), ('fixture', fixture), ('inner', inner),
                     ('press', press), ('bottom', bottom), ('lights', lights)]:
        fn().save(os.path.join(BLOCK, name + '.png'))
    with open(os.path.join(BLOCK, 'lights.png.mcmeta'), 'w') as f:
        json.dump({'animation': {'frametime': 8}}, f, indent=2)
    gui().save(os.path.join(GUI, 'circuit_fabricator.png'))


if __name__ == '__main__':
    main()
