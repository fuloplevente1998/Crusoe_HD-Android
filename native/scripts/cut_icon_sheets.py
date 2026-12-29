#!/usr/bin/env python3
"""Cuts the button icons out of their flat dark ground, so that they can sit on the cream buttons.

usage: cut_icon_sheets.py SHEET.webp CELLS_ACROSS [SHEET.webp CELLS_ACROSS ...]
Rewrites each sheet in place; a sheet that already has a see-through ground is left alone.
"""
import os
import sys
from collections import deque
from PIL import Image

SAME, SOLID, LOOSE = 12, 60, 26  # distance from the ground: surely ground, surely the icon, joined to the edge
# Cells with a lighter teal painted in their gaps (the chair): there every dark teal pixel is ground.
GAPS = {('deeds.webp', 3)}


def cut(cell, gaps):
    size = cell.size[0]
    px = cell.load()
    edge = [(i, j) for i in range(size) for j in (0, size - 1)] + [(j, i) for i in range(size) for j in (0, size - 1)]
    ground = tuple(sorted(px[p][k] for p in edge)[len(edge) // 2] for k in range(3))
    far = [[sum((px[x, y][k] - ground[k]) ** 2 for k in range(3)) ** .5 for y in range(size)] for x in range(size)]
    # The ground around the icon, and the same colour shut in by it (between the legs of the chair).
    out = {(x, y) for x in range(size) for y in range(size) if far[x][y] < SAME}
    if gaps:
        for x in range(size):
            for y in range(size):
                r, g, b = px[x, y]
                if r < 48 and g - r > 16 and b - r > 8 and g < 100:
                    out.add((x, y))
                    far[x][y] = 0
    todo = deque(p for p in edge if far[p[0]][p[1]] < LOOSE)
    seen = set(todo)
    while todo:
        x, y = todo.popleft()
        out.add((x, y))
        for n in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if 0 <= n[0] < size and 0 <= n[1] < size and n not in seen and far[n[0]][n[1]] < LOOSE:
                seen.add(n)
                todo.append(n)
    band = {(x + i, y + j) for x, y in out for i in (-2, -1, 0, 1, 2) for j in (-2, -1, 0, 1, 2)
            if 0 <= x + i < size and 0 <= y + j < size}
    result = cell.convert('RGBA')
    to = result.load()
    for x, y in band:
        a = min(1.0, max(0.0, (far[x][y] - SAME) / (SOLID - SAME)))
        if a == 0:
            to[x, y] = (ground[0], ground[1], ground[2], 0)
        else:  # take the dark ground out of the mixed colour of the edge
            colour = tuple(min(255, max(0, round(ground[k] + (px[x, y][k] - ground[k]) / a))) for k in range(3))
            to[x, y] = colour + (round(255 * a),)
    return result


def main(args):
    for path, across in zip(args[::2], map(int, args[1::2])):
        sheet = Image.open(path)
        if sheet.mode == 'RGBA' and sheet.getpixel((0, 0))[3] == 0:
            continue
        sheet = sheet.convert('RGB')
        side = sheet.width // across
        done = Image.new('RGBA', sheet.size, (0, 0, 0, 0))
        for i in range(across):
            for j in range(across):
                box = (i * side, j * side, (i + 1) * side, (j + 1) * side)
                done.paste(cut(sheet.crop(box), (os.path.basename(path), j * across + i) in GAPS), box[:2])
        done.save(path, 'WEBP', quality=92, method=6, exact=True)


if __name__ == '__main__':
    main(sys.argv[1:])
