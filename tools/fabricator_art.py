"""Draws the Circuit Fabricator: textures/block/circuit_fabricator/machine.png (one sheet, a place for every face), press.png, and
the block model with the matching UVs. Every texel gets its colour from where it sits on the machine, so what goes round a corner fits.
Run from the repository root (needs Pillow). lights.png is made for the lamp places here (LAMPS)."""
import json
import math
from PIL import Image

OUT = "src/main/resources/assets/quicreate/"
# i..r: sturdy casing, dark to worn edge. b..f: copper to brass glint. g, h: the lamps, off.
INK = {k: tuple(int(v[i:i + 2], 16) for i in (0, 2, 4)) + (255,) for k, v in dict(
    k="23262b", j="1e2126", l="272b30", n="2c3135", o="303639", p="353b3e", q="3a4043", r="444b4c",
    b="724731", c="9e6947", d="cea05a", e="f7cb6c", f="ffeb8c", g="226c49", h="449661").items()}
PARTS = {
    "cabinet": ((1, 0, 1), (15, 3, 15), "north south east west up down"),
    "shelf": ((2, 3, 2), (14, 5, 13), "north south east west up"),
    "back column": ((1, 3, 13), (15, 11, 15), "north south east west"),
    "head": ((1, 11, 2), (15, 16, 15), "north south east west up down"),
    "guide rod left": ((4, 5, 6), (5, 11, 7), "north south east west"),
    "guide rod right": ((11, 5, 6), (12, 11, 7), "north south east west"),
}
LAMPS = {("head", "north"): {(6, 2): "h", (7, 2): "h", (6, 3): "g", (7, 3): "g", (5, 2): "k", (4, 2): "k", (8, 2): "k", (9, 2): "k", (5, 3): "k", (8, 3): "k"},
         ("cabinet", "north"): {(8, 1): "g"}}


def size(a, b, face):
    x, y, z = (q - p for p, q in zip(a, b))
    return (x, y) if face in ("north", "south") else (z, y) if face in ("east", "west") else (x, z)


def place(a, b, face, u, v):
    """The middle of texel u, v of a face, seen from outside."""
    u, v = u + 0.5, v + 0.5
    return {"north": (b[0] - u, b[1] - v, a[2]), "south": (a[0] + u, b[1] - v, b[2]), "west": (a[0], b[1] - v, a[2] + u),
            "east": (b[0], b[1] - v, b[2] - u), "up": (a[0] + u, b[1], a[2] + v), "down": (a[0] + u, a[1], b[2] - v)}[face]


def wear(p, salt=0):
    v = math.sin(p[0] * 12.9898 + p[1] * 78.233 + p[2] * 37.719 + salt * 4.1) * 43758.5453
    return v - math.floor(v)


def plate(p):
    v = wear(p)
    return "n" if v < 0.08 else "o" if v < 0.7 else "p" if v < 0.93 else "q"


def paint(part, face, u, v, w, h, p):
    eu, ev = min(u, w - 1 - u), min(v, h - 1 - v)                     # texels in from the nearer edge
    if part.startswith("guide rod"):
        return "c" if ev == 0 else {"north": "r", "west": "p", "east": "q"}.get(face, "o")
    if part == "back column":
        if face == "north":
            return "j" if ev == 0 else "k" if eu < 1 else "l" if eu < 2 or v == 1 else plate(p) if wear(p, 3) < 0.5 else "n"
        if face == "south":
            return "l" if eu == 0 else "k" if ev == 0 else "q" if v == 1 and wear(p) < 0.7 else plate(p)
        return "l" if (u == 0) == (face == "east") or ev == 0 else "o"
    if part == "shelf":
        corner = eu == 0 and p[2] < 3
        if face == "up":
            return "d" if corner and v == 0 else "q" if v == 0 else "p" if eu == 0 else "k" if v == h - 1 else plate(p)
        front = eu == 0 and (face == "north" or face != "south" and p[2] < 3)
        return "d" if front and v == 0 else "c" if front else "q" if v == 0 else "l"
    head = part == "head"
    if face == "up":
        m = min(eu, ev)
        return "c" if eu + ev == 0 else "d" if m == 0 else "k" if head and m == 1 else plate(p)
    if face == "down":
        return "b" if eu + ev == 0 else "k" if min(eu, ev) == 0 else "n"
    if eu == 0:
        return "b" if v == h - 1 else "c"
    if v == 0:
        return "f" if head and face == "north" and u == w // 2 - 1 else "e"
    if v == h - 1:
        return "d" if head else "k"
    return "k" if head and eu == 1 else plate(p)


def main():
    side = 64
    sheet = Image.new("RGBA", (side, side))
    for y in range(side):
        for x in range(side):
            sheet.putpixel((x, y), INK[plate((x, y, 3))])             # breaking particles may come from anywhere on it
    faces = sorted(((name, f) + size(a, b, f) for name, (a, b, fs) in PARTS.items() for f in fs.split()), key=lambda t: (-t[3], -t[2]))
    x = y = row = 0
    where = {}
    for name, f, w, h in faces:
        if x + w + 2 > side:
            x, y, row = 0, y + row, 0
        assert y + h + 2 <= side
        a, b, _ = PARTS[name]
        art = [[LAMPS.get((name, f), {}).get((u, v)) or paint(name, f, u, v, w, h, place(a, b, f, u, v)) for u in range(w)] for v in range(h)]
        for v in range(-1, h + 1):                                    # one more texel all round, so nothing else shines through from afar
            for u in range(-1, w + 1):
                sheet.putpixel((x + 1 + u, y + 1 + v), INK[art[max(0, min(h - 1, v))][max(0, min(w - 1, u))]])
        where[name, f] = [n * 16 / side for n in (x + 1, y + 1, x + 1 + w, y + 1 + h)]
        x, row = x + w + 2, max(row, h + 2)
    sheet.save(OUT + "textures/block/circuit_fabricator/machine.png")

    # The moving press, drawn by CircuitFabricatorRenderer: sides at 0,0 (5x2), top at 0,2 (5x5), bottom at 5,2 (5x5), its rod at 10,0.
    press = Image.new("RGBA", (16, 16), INK["o"])
    for u in range(5):
        for v in range(2):
            press.putpixel((u, v), INK["de"[0 < u < 4] if v == 0 else "oq"[0 < u < 4]])
        for v in range(5):
            rim = u in (0, 4) or v in (0, 4)
            press.putpixel((u, 2 + v), INK["d" if rim else "p"])
            press.putpixel((5 + u, 2 + v), INK["c" if rim else "n"])
    for v in range(8):
        press.putpixel((10, v), INK["q"])
    press.save(OUT + "textures/block/circuit_fabricator/press.png")

    model = {"parent": "block/block", "ambientocclusion": False,
             "textures": {"particle": "quicreate:block/circuit_fabricator/machine", "machine": "quicreate:block/circuit_fabricator/machine"},
             "elements": [{"name": n, "from": list(a), "to": list(b), "faces": {
                 f: dict(uv=where[n, f], texture="#machine", **({"cullface": "down"} if (n, f) == ("cabinet", "down") else {})) for f in fs.split()}}
                 for n, (a, b, fs) in PARTS.items()]}
    text = json.dumps(model, indent=2)
    import re
    text = re.sub(r"\[\s+([-\d., \n]+?)\s+\]", lambda m: "[" + re.sub(r"\s+", " ", m[1]) + "]", text)
    with open(OUT + "models/block/circuit_fabricator.json", "w", newline="\n") as out:
        out.write(text + "\n")


if __name__ == "__main__":
    main()
