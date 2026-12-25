"""Regenerate Luminous Quartz (base B) and the static quartz comparison.

Run from any directory. Optionally pass a Create 6.0.8 JAR as the only argument.
The installed polished texture is hand-drawn and is only read for the preview.
"""

import argparse
from io import BytesIO
from pathlib import Path
from zipfile import ZipFile

from PIL import Image, ImageDraw, ImageFont


HERE = Path(__file__).resolve().parent
ITEMS = HERE.parents[1] / "src/main/resources/assets/quicreate/textures/item"
DEFAULT_JAR = (
    Path.home() / "AppData/Roaming/PrismLauncher/instances"
    / "Quicreate SortaSkyblock - Full Release/minecraft/mods/create-1.20.1-6.0.8.jar"
)
SIZE = 16
SCALE = 16
NEIGHBORS = ((-1, 0), (1, 0), (0, -1), (0, 1))
DARK, LIGHT = "#22242e", "#f0efe9"


def read_sprite(jar, name):
    data = jar.read(f"assets/create/textures/item/{name}.png")
    with Image.open(BytesIO(data)) as sprite:
        return sprite.convert("RGBA")


def read_item(name):
    with Image.open(ITEMS / f"{name}.png") as sprite:
        return sprite.convert("RGBA")


def luma(rgb):
    r, g, b = rgb
    return 0.2126 * r + 0.7152 * g + 0.0722 * b


def palette(hexes):
    return [tuple(bytes.fromhex(h)) for h in hexes.split()]


# The first eight colors follow Create's roles from dark contour to white glint.
# The last four replace roles 5 and 6 across the two tips and their base.
ROUGH = {
    "A": palette("673f12 905b19 bf8c42 d6b782 e5dabe f9eed8 fffff6 ffffff "
                 "ffb921 ffe469 ffe469 fff2ab"),
    "B": palette("70430d 995e10 ce963e e5c177 f0e3c1 fff6dd fffff9 ffffff "
                 "ffc62e fff09b ffea68 fff7bd"),
}


def rough_color(version, x, y, role, rim):
    colors = ROUGH[version]
    if role in (5, 6) and y <= 6:
        if y == 6:
            return colors[11]
        if role == 5:
            return colors[8]
        # The wide left tip catches more light than the narrow rear tip.
        return colors[9 if x < 9 else 10]
    return colors[role]


def color_roles(source):
    colors = sorted({p[:3] for _, p in source.getcolors() if p[3]}, key=luma)
    if source.size != (SIZE, SIZE) or len(colors) != 8:
        raise ValueError("Expected a 16x16, eight-color Create quartz sprite")
    return {color: i for i, color in enumerate(colors)}


def recolor(source, version, color_for):
    roles = color_roles(source)
    sprite = source.copy()
    for y in range(SIZE):
        for x in range(SIZE):
            r, g, b, alpha = source.getpixel((x, y))
            if not alpha:
                continue
            rim = any(
                not (0 <= x + dx < SIZE and 0 <= y + dy < SIZE)
                or not source.getpixel((x + dx, y + dy))[3]
                for dx, dy in NEIGHBORS
            )
            color = color_for(version, x, y, roles[r, g, b], rim)
            sprite.putpixel((x, y), (*color, alpha))
    return sprite


def enlarge(sprite, scale=SCALE):
    return sprite.resize((sprite.width * scale, sprite.height * scale), Image.Resampling.NEAREST)


def label_font(size):
    try:
        return ImageFont.truetype("segoeui.ttf", size)
    except OSError:
        return ImageFont.load_default(size=size)


def save_comparison(path, entries):
    tile = SIZE * SCALE
    column, header, row = tile + 44, 60, tile + 24
    sheet = Image.new("RGB", (column * len(entries), header + 2 * row), DARK)
    draw = ImageDraw.Draw(sheet)
    draw.rectangle((0, 0, sheet.width, header - 1), fill="#171922")
    draw.rectangle((0, header + row, sheet.width, sheet.height), fill=LIGHT)
    font = label_font(22)
    for i, (label, sprite) in enumerate(entries):
        center = column * i + column // 2
        draw.text((center, header // 2), label, font=font, fill=LIGHT, anchor="mm")
        large = enlarge(sprite)
        for top in (header, header + row):
            sheet.paste(large, (center - tile // 2, top + (row - tile) // 2), large)
    sheet.save(path)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jar", type=Path, nargs="?", default=DEFAULT_JAR)
    with ZipFile(parser.parse_args().jar, "r") as jar:
        rose = read_sprite(jar, "rose_quartz")
        polished_rose = read_sprite(jar, "polished_rose_quartz")

    base = recolor(rose, "B", rough_color)
    base.save(ITEMS / "luminous_quartz.png")
    save_comparison(HERE / "preview.png", [
        ("Rose Quartz", rose),
        ("Luminous Quartz", base),
        ("Polished Rose Quartz", polished_rose),
        ("Polished Luminous Quartz", read_item("polished_luminous_quartz")),
    ])


if __name__ == "__main__":
    main()
