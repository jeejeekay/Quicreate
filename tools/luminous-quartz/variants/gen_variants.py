"""Build review textures and previews without changing the installed items.

Run python tools/luminous-quartz/variants/gen_variants.py [path/to/create.jar]
with Pillow installed. Save base and polished options alongside this script
and their comparison in tools/luminous-quartz/preview_variants.png.
"""

import argparse
import sys
from pathlib import Path
from statistics import mean, pstdev
from zipfile import ZipFile

from PIL import Image, ImageDraw, ImageFont

OUT = Path(__file__).resolve().parent
HERE = OUT.parent
sys.dont_write_bytecode = True  # Don't create __pycache__ next to the original.
sys.path.insert(0, str(HERE))
import gen_luminous_quartz as original


ITEMS = ("luminous_quartz", "polished_luminous_quartz")
NEAR_WHITE = 235


def measure(sprite):
    values = [original.luma(p[:3]) for count, p in sprite.getcolors() if p[3] for _ in range(count)]
    return mean(values), sum(y >= NEAR_WHITE for y in values) / len(values), pstdev(values)


# y of the top ridge for x = 3..12. This traces Create's stepped white line,
# continuing it through the three pale pixels on the far right.
RIDGE = (5, 6, 7, 7, 7, 6, 6, 5, 5, 5)
CORNERS = {(9, 3), (3, 5), (6, 7), (12, 5), (3, 10), (6, 12), (12, 10)}

# Rim (3), top (2), left face (2), right face (4). A and B share the same
# face colors so the difference between lines and corners is easy to compare.
SOFT = original.palette("683d13 905414 a96a1d   ffba29 ffe157   d8c7a7 faf0d5 "
                        "935d2e aa8459 c8af8a ebd4a8")
DEEP = original.palette("693b11 884f10 a66918   ffc233 fff6af   e7d8bb fff8df "
                        "804c21 976836 b48a56 ddb57b")
# Corner, top edge, vertical edge, glint.
EDGES = {
    "A": original.palette("ffcb0b fff68e fff57c fffed9"),
    "B": original.palette("ffbc00 fffffc fffff6 ffffff"),
    "C": original.palette("fff684 ffb712 ffd237 ffc233"),
}


def polished_color(version, x, y, role, rim):
    colors = DEEP if version == "C" else SOFT
    if rim:
        return colors[role]
    corner, top, front, glint = EDGES[version]
    if (x, y) in CORNERS:
        if version == "C" and (x, y) in ((9, 3), (3, 10), (12, 10)):
            return front
        return corner
    ridge_y = RIDGE[x - 3]
    if y == ridge_y:
        return glint if x in (4, 8, 9) else top
    if y < ridge_y:
        if role == 6 and version != "C" and x + y <= 11:
            return (255, 242, 151)  # Light across the rear of the top plane.
        return colors[3 + (role == 6)]
    if x == 6:
        return glint if y == 11 else front
    if x < 6:
        return colors[5 + (role == 4)]
    # Keep the recessed four-pixel shadow next to the front edge.
    return colors[7 + role - 1]


def font(size, bold=False):
    try:
        return ImageFont.truetype("seguisb.ttf" if bold else "segoeui.ttf", size)
    except OSError:
        return original.label_font(size)


DARK, PAPER = original.DARK, original.LIGHT
INK, MUTED, GOLD = "#f6f5ed", "#c4c7d3", "#ffda62"
HEADER = "#171922"


def comparison(groups):
    width = 1500
    sheet = Image.new("RGB", (width, 80 + 2 * 610), DARK)
    draw = ImageDraw.Draw(sheet)
    draw.rectangle((0, 0, width, 79), fill=HEADER)
    draw.text((36, 38), "Luminous Quartz", font=font(32, True), fill=GOLD, anchor="lm")
    draw.text((width - 36, 38),
              f"16× nearest neighbour     /     Opaque pixels     /     Near-white ≥ {NEAR_WHITE} luma     /     σ = contrast",
              font=font(19), fill=INK, anchor="rm")
    for row, group in enumerate(groups):
        top = 80 + row * 610
        draw.rectangle((0, top + 354, width, top + 609), fill=PAPER)
        reference = measure(group[0][1])[0]
        for i, (name, sprite) in enumerate(group):
            x = width * (2 * i + 1) // (2 * len(group))
            avg, share, stddev = measure(sprite)
            print(f"{name:26s}   luma {avg:6.2f}   near-white {share:5.1%}   std dev {stddev:5.2f}")
            draw.text((x, top + 26), name, font=font(23, True),
                      fill=GOLD if i >= 2 else INK, anchor="mm")
            draw.text((x, top + 57), f"Luma {avg:.2f}   /   Rose {reference:.2f}",
                      font=font(19), fill=INK, anchor="mm")
            draw.text((x, top + 82), f"{share:.1%} near-white    ·    σ {stddev:.1f}",
                      font=font(17), fill=MUTED, anchor="mm")
            large = original.enlarge(sprite, 16)
            for y in (top + 98, top + 354):
                sheet.paste(large, (x - large.width // 2, y), large)
    sheet.save(HERE / "preview_variants.png")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("jar", type=Path, nargs="?", default=original.DEFAULT_JAR)
    args = parser.parse_args()
    with ZipFile(args.jar, "r") as jar:
        sources = [original.read_sprite(jar, name) for name in ("rose_quartz", "polished_rose_quartz")]
    installed = [original.read_item(name) for name in ITEMS]
    rough = {v: original.recolor(sources[0], v, original.rough_color) for v in original.ROUGH}
    polished = {v: original.recolor(sources[1], v, polished_color) for v in EDGES}
    for item, versions in (("base", rough), ("polished", polished)):
        for version, image in versions.items():
            image.save(OUT / f"{item}_{version}.png")
    comparison([
        [("Rose Quartz", sources[0]), ("Installed base", installed[0]),
         *((f"Base {v}", image) for v, image in rough.items())],
        [("Polished Rose Quartz", sources[1]), ("Installed polished", installed[1]),
         *((f"Polished {v}", image) for v, image in polished.items())],
    ])


if __name__ == "__main__":
    main()
