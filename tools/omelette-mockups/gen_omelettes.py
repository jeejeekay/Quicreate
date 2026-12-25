"""Rebuild the Quicreate omelette mockups. Run with Python 3 and Pillow."""

import argparse
import os
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile

from PIL import Image, ImageDraw, ImageFont

HERE = Path(__file__).resolve().parent
CURRENT = HERE.parents[1] / "src/main/resources/assets/quicreate/textures/item"
DEFAULT_MODS = (
    Path(os.environ.get("APPDATA", Path.home() / "AppData/Roaming"))
    / "PrismLauncher/instances/Quicreate SortaSkyblock - Full Release/minecraft/mods"
)
NEOPIAN = "neopianomelettes-forge-mc1.20-1.20.1-1.3.0.jar"
CATACLYSM = "L_Enders_Cataclysm-3.31.jar"
AD_ASTRA = "ad_astra-forge-1.20.1-1.15.21.jar"
ITEMS = ("amethyst_crab", "moon_cheese")
REFERENCES = ("plain", "chorus", "glow", "sweet", "meat_feast")
SIZE = (16, 16)
NEAREST = Image.Resampling.NEAREST

# One fixed 16x16 layer per topping. A dot leaves the entire plain pixel intact.
#       Crab meat           Moon cheese
#       p pink  l lilac     h highlight  a amber
#       v violet  d deep    o orange     r rind
LAYERS = {
    "v1": ("Shreds", "Slices", """
        ................    ................
        ................    ................
        ................    ................
        ................    ................
        .........pp.....    ................
        ........vl......    ........hh......
        ..........lpv...    .......oa..hh...
        .....pp.........    ............o...
        ....dl..........    .....hh..a......
        ........pld.....    ....oa..........
        ................    ................
        ........p.......    .......hha......
        .......vl.......    ........o.......
        ................    ................
        ................    ................
        ................    ................
    """),
    "v2": ("Knuckles", "Curds", """
        ................    ................
        ................    ................
        ................    ................
        ................    ................
        ................    ................
        .......pl.......    .......h..hh....
        .......v...p....    .......o..ar....
        ..........pl....    ................
        .....pp....d....    .....hh..ha.....
        .....vd..l......    .....ro..oh.....
        ........p.......    ................
        .......pl.......    .......h........
        ........d.......    .......oa.......
        ................    ................
        ................    ................
        ................    ................
    """),
    "v3": ("Flakes", "Crumbs", """
        ................    ................
        ................    ................
        ................    ................
        ................    ................
        .........pv.....    .........h......
        ................    .........a......
        .......vp..p....    .......rh..hh...
        .....v.....v....    .....a.....o....
        ........pl......    ........ho......
        ....dp....v.....    ....oh..........
        ......l.........    ......h.........
        ........p.......    ........hr......
        .......dl.......    ................
        ................    ................
        ................    ................
        ................    ................
    """),
    "v4": ("Split claw", "Wedges", """
        ................    ................
        ................    ................
        ................    ................
        ................    ................
        .........pv.....    ........ha......
        ................    ................
        .......p...pl...    .........h.hh...
        ......pp...v....    ........hh..o...
        ......v.lp......    ....h...r.......
        ....p..dv.......    ....o.hh........
        ....v...........    ......oa........
        ................    ................
        ........vl......    ........oh......
        ................    ................
        ................    ................
        ................    ................
    """),
}


def names(item):
    return [f"{item}_omelette{suffix}.png" for suffix in ("", "_2", "_3")]


def sprite(source):
    with Image.open(source) as image:
        if image.size != SIZE:
            raise ValueError(f"Expected 16x16, got {image.size}")
        return image.convert("RGBA")


def from_jar(jar, namespace, filename):
    return sprite(BytesIO(jar.read(f"assets/{namespace}/textures/item/{filename}")))


def sources(mods):
    with ZipFile(mods / NEOPIAN) as jar:
        refs = {
            item: [from_jar(jar, "neopianomelettes", name) for name in names(item)]
            for item in REFERENCES
        }
    with ZipFile(mods / CATACLYSM) as jar:
        crab = from_jar(jar, "cataclysm", "amethyst_crab_meat.png")
    with ZipFile(mods / AD_ASTRA) as jar:
        cheese = from_jar(jar, "ad_astra", "cheese.png")
    current = [[sprite(CURRENT / name) for name in names(item)] for item in ITEMS]
    return refs, current, (crab, cheese)


def palettes(crab, cheese):
    # Use the exposed meat at the top of the item, avoiding the wrapper.
    pinks = {
        "p": crab.getpixel((6, 1)),
        "l": crab.getpixel((4, 3)),
        "v": crab.getpixel((11, 0)),
        "d": crab.getpixel((5, 1)),
    }
    golds = {
        "h": cheese.getpixel((3, 5)),
        "a": cheese.getpixel((6, 5)),
        "o": cheese.getpixel((2, 4)),
        "r": cheese.getpixel((11, 4)),
    }
    # Lift the cheese's lemon glint toward cream to separate it from the egg.
    golds["h"] = tuple(round(c + (255 - c) * 0.63) for c in golds["h"])
    return pinks, golds


def surface(pixel):
    # In all three plain sprites the rim's red channel ends at 183.
    # The light egg starts at 228. New cut edges are rim too.
    return pixel[3] == 255 and pixel[0] >= 200


def render(plain, grid, palette):
    if len(grid) != 16 or any(len(row) != 16 for row in grid):
        raise ValueError("Expected a 16x16 topping")
    layer = Image.new("RGBA", SIZE)
    points = []
    for y, row in enumerate(grid):
        for x, symbol in enumerate(row):
            if symbol != ".":
                xy = x, y
                if not surface(plain[0].getpixel(xy)):
                    raise ValueError(f"Topping outside the whole egg at {xy}")
                layer.putpixel(xy, palette[symbol])
                points.append(xy)

    stages = []
    for base in plain:
        # Copy even the hidden RGB of transparent pixels, then clip the layer.
        result = base.copy()
        for xy in points:
            if surface(base.getpixel(xy)):
                result.putpixel(xy, layer.getpixel(xy))
        stages.append(result)
    check(plain, layer, stages)
    return stages


def check(plain, layer, stages):
    previous = {}
    for i, (base, result) in enumerate(zip(plain, stages), 1):
        changed = {}
        for y in range(16):
            for x in range(16):
                xy = x, y
                before = base.getpixel(xy)
                after = result.getpixel(xy)
                ink = layer.getpixel(xy)
                expected = ink if ink[3] and surface(before) else before
                if after != expected or after[3] != before[3]:
                    raise ValueError(f"Unexpected RGBA at stage {i}, {xy}")
                if before != after:
                    if i > 1 and previous.get(xy) != after:
                        raise ValueError(f"Topping moved or changed at stage {i}, {xy}")
                    changed[xy] = after
        previous = changed


def generate(plain, colors):
    variants = {}
    for version, (_, _, art) in LAYERS.items():
        rows = [row.split() for row in art.strip().splitlines()]
        if any(len(row) != 2 for row in rows):
            raise ValueError(f"Expected two layers for {version}")
        crab, cheese = zip(*rows)
        variants[version] = (
            render(plain, crab, colors[0]),
            render(plain, cheese, colors[1]),
        )
    return variants


def preview(refs, current, ingredients, colors, variants):
    half, row = 672, 160
    width = 2 * half
    paper, ink, slate = "#c6c6c6", "#34323b", "#484650"
    sheet = Image.new("RGB", (width, 1440), paper)
    draw = ImageDraw.Draw(sheet)
    # Pillow's built-in bitmap font also works without any local font files.
    font = getattr(ImageFont, "load_default_imagefont", ImageFont.load_default)()

    def label(x, y, text, fill=ink, scale=2, align="center"):
        mask = Image.new("L", (6 * len(text) + 2, 14))
        ImageDraw.Draw(mask).text((1, 0), text, fill=255, font=font)
        mask = mask.crop(mask.getbbox())
        w, h = mask.width * scale, mask.height * scale
        x -= {"left": 0, "center": w // 2, "right": w}[align]
        y -= h // 2
        sheet.paste(fill, (x, y, x + w, y + h), mask.resize((w, h), NEAREST))

    def icon(x, y, image, scale=10):
        size = scale * 16
        zoom = image.resize((size, size), NEAREST)
        sheet.paste(zoom, (x - size // 2, y - size // 2), zoom)

    def triplet(x, y, name, stages, version=""):
        cx = x + 96
        if version:
            label(cx, y - 46, version, "#56525b")
        label(cx, y - 19 if version else y - 30, name)
        # The 32px miniature sits in a recessed inventory slot.
        cy = y + 24 if version else y + 15
        draw.rectangle((cx-20, cy-20, cx+19, cy+19), "#eeeeee")
        draw.rectangle((cx-20, cy-20, cx+17, cy+17), "#424242")
        draw.rectangle((cx-18, cy-18, cx+17, cy+17), "#8b8b8b")
        icon(cx, cy, stages[0], 2)
        for i, image in enumerate(stages):
            icon(x + 272 + row * i, y, image)

    draw.rectangle((0, 0, width-1, 63), ink)
    label(24, 32, "Quicreate  /  Omelette toppings", "#ffffff", 3, "left")
    label(width-24, 32, "16 x 16 px    Stages 10x    Slot 2x", paper, 2, "right")

    draw.rectangle((0, 64, width-1, 111), slate)
    label(14, 88, "NEOPIAN OMELETTES", "#ffffff", align="left")
    for i, s in enumerate(("Whole", "Bitten", "Chunks")):
        label(272 + row * i, 88, s, "#eeeeee")
    label(half + 24, 88, "SOURCE ITEMS", "#ffffff", align="left")
    label(width-24, 88, "Topping palettes", "#eeeeee", align="right")
    for i, (item, mod) in enumerate((("Crab meat", "Cataclysm"), ("Cheese", "Ad Astra"))):
        x = half + i * half // 2
        icon(x + 80, 197, ingredients[i])
        label(x + 242, 158, item)
        label(x + 242, 190, mod, "#55535d")
        for j, color in enumerate(colors[i].values()):
            left = x + 191 + j * 26
            draw.rectangle((left, 215, left+23, 238), color[:3])

    triplet(0, 192, "Plain", refs["plain"])
    triplet(0, 352, "Chorus", refs["chorus"])
    triplet(half, 352, "Glow", refs["glow"])
    triplet(0, 512, "Sweet", refs["sweet"])
    triplet(half, 512, "Meat feast", refs["meat_feast"])

    draw.rectangle((0, 592, width-1, 639), ink)
    for side, title in enumerate(("AMETHYST CRAB", "MOON CHEESE")):
        x = side * half
        label(x + 96, 616, title, ("#f3c8ff", "#ffe789")[side])
        for i, s in enumerate(("Whole", "Bitten", "Chunks")):
            label(x + 272 + row * i, 616, s, "#ffffff")
        triplet(x, 720, "Current", current[side], "Quicreate")
        for j, (version, pair) in enumerate(variants.items()):
            triplet(x, 880 + j * row, LAYERS[version][side], pair[side], version)

    for y in (272, 432, 800, 960, 1120, 1280):
        draw.line((0, y, width-1, y), "#9d9d9d" if y != 800 else "#77757c", 2)
    for top, bottom in ((112, 591), (640, 1439)):
        draw.line((half, top, half, bottom), "#999999", 2)
    return sheet


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--mods", type=Path, default=DEFAULT_MODS, help="PrismLauncher mods folder")
    args = parser.parse_args()

    refs, current, ingredients = sources(args.mods)
    colors = palettes(*ingredients)
    variants = generate(refs["plain"], colors)
    sheet = preview(refs, current, ingredients, colors, variants)
    for version, pair in variants.items():
        folder = HERE / version
        folder.mkdir(exist_ok=True)
        for item, stages in zip(ITEMS, pair):
            for filename, image in zip(names(item), stages):
                image.save(folder / filename)
    sheet.save(HERE / "preview.png")


if __name__ == "__main__":
    main()
