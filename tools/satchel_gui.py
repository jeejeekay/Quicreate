"""Draws textures/gui/hide_satchel.png: the inside of the Hide Satchel, in the colours of the hide it is made from.
Run from the repository root (needs Pillow). Slot places must match HideSatchelMenu."""
import math
import random
from PIL import Image

W, H = 220, 269
COLS, ROWS = 11, 9
BAG_X, BAG_Y = 11, 17            # left top of the first slot's cell
INV_X, INV_Y, BAR_Y = 29, 186, 244
C = {k: tuple(int(v[i:i + 2], 16) for i in (0, 2, 4)) + (255,) for k, v in dict(
    ink="1f0a05", dark="32120a", deep="4a190c", brown="5e200e", red="6b1c14", hide="792a10", warm="8f3510", light="a8430f", ridge="c3601a", stitch="c48a3a", bright="f0c870").items()}


def noise(seed, cell):
    r = random.Random(seed)
    grid = {}

    def at(i, j):
        return grid.setdefault((i, j), r.random())

    for j in range(H // cell + 3):
        for i in range(W // cell + 3):
            at(i, j)

    def get(x, y):
        x, y = x / cell, y / cell
        i, j = int(x), int(y)
        fx, fy = x - i, y - j
        fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
        return (at(i, j) * (1 - fx) + at(i + 1, j) * fx) * (1 - fy) + (at(i, j + 1) * (1 - fx) + at(i + 1, j + 1) * fx) * fy
    return get


def main(out):
    big, mid, patch = noise(3, 26), noise(8, 9), noise(21, 17)
    im = Image.new("RGBA", (256, 288))
    p = im.load()

    # the hide's uneven outline: how far in the edge is, in steps of a few pixels
    r = random.Random(5)

    def edge(n):
        steps, out_, v = [], [], 1
        while len(out_) < n:
            v = max(0, min(2, v + r.choice((-1, 0, 1))))
            out_ += [v] * r.randint(7, 19)
        return out_[:n]
    top, bottom, left, right = edge(W), edge(W), edge(H), edge(H)

    def inside(x, y):
        if not (left[max(0, min(H - 1, y))] <= x < W - right[max(0, min(H - 1, y))] and top[max(0, min(W - 1, x))] <= y < H - bottom[max(0, min(W - 1, x))]):
            return False
        cx, cy = min(x, W - 1 - x), min(y, H - 1 - y)
        return cx + cy >= 5

    def depth(x, y):
        for d in range(1, 6):
            if not (inside(x - d, y) and inside(x + d, y) and inside(x, y - d) and inside(x, y + d)):
                return d
        return 6

    for y in range(H):
        for x in range(W):
            if not inside(x, y):
                continue
            n = 0.6 * big(x, y) + 0.4 * mid(x, y)
            d = depth(x, y)
            if d == 1:
                c = "ink"
            elif d == 2:
                c = "ridge" if (y < H // 2 and x < W * 0.9) else "warm"
            elif d == 3:
                c = "light" if n > 0.42 else "warm"
            else:
                c = "warm" if n > 0.6 else "hide" if n > 0.4 else "brown"
                if patch(x, y) > 0.72:
                    c = "red" if patch(x, y) < 0.8 else "deep"
            p[x, y] = C[c]
    # creases
    for _ in range(46):
        x, y, a = r.uniform(4, W - 4), r.uniform(4, H - 4), r.uniform(-0.5, 0.5) + r.choice((0, math.pi / 2))
        for _ in range(r.randint(4, 11)):
            i, j = int(x), int(y)
            if inside(i, j) and depth(i, j) > 3:
                p[i, j] = C["deep"]
                if inside(i, j + 1) and depth(i, j + 1) > 3:
                    p[i, j + 1] = C["warm"]
            a += r.uniform(-0.35, 0.35)
            x, y = x + math.cos(a), y + math.sin(a)

    def pocket(x0, y0, w, h):
        """A sewn-in pocket: a seam round it and its stitches."""
        for x in range(x0 - 2, x0 + w + 2):
            for y in (y0 - 2, y0 + h + 1):
                p[x, y] = C["ink"]
        for y in range(y0 - 2, y0 + h + 2):
            for x in (x0 - 2, x0 + w + 1):
                p[x, y] = C["ink"]
        for x in range(x0 - 1, x0 + w + 1):
            p[x, y0 - 1], p[x, y0 + h] = C["dark"], C["ridge"]
        for y in range(y0 - 1, y0 + h + 1):
            p[x0 - 1, y], p[x0 + w, y] = C["dark"], C["ridge"]

    def slot(x0, y0):
        for y in range(18):
            for x in range(18):
                X, Y = x0 + x, y0 + y
                n = 0.5 * big(X * 1.0, Y * 1.0) + 0.5 * mid(X, Y)
                if x == 0 or y == 0:
                    c = "ink" if x + y < 17 + 17 and not (x == 17 or y == 17) else "deep"
                elif x == 17 or y == 17:
                    c = "warm"
                else:
                    c = "brown" if n > 0.5 else "deep"
                p[X, Y] = C[c]

    pocket(BAG_X, BAG_Y, COLS * 18, ROWS * 18)
    for j in range(ROWS):
        for i in range(COLS):
            slot(BAG_X + i * 18, BAG_Y + j * 18)
    pocket(INV_X, INV_Y, 162, 54)
    pocket(INV_X, BAR_Y, 162, 18)
    for i in range(9):
        for j in range(3):
            slot(INV_X + i * 18, INV_Y + j * 18)
        slot(INV_X + i * 18, BAR_Y)

    # stitches down the sides
    def stitch(x, y, dx, dy):
        for k in range(3):
            p[x + dx * k, y + dy * k] = C["stitch"] if k else C["bright"]
            a, b = x + dx * k + dy, y + dy * k + dx
            p[a, b] = C["ink"]
    for y in range(22, H - 10, 6):
        stitch(5, y, 0, 1)
        stitch(W - 7, y, 0, 1)
    im.save(out)


if __name__ == "__main__":
    main("src/main/resources/assets/quicreate/textures/gui/hide_satchel.png")
