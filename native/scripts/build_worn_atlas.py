#!/usr/bin/env python3
"""Build worn handmade atlases (sheets 9 and 10) from painted grid sheets.

Usage: build_worn_atlas.py <sheet9-grid> <sheet10-grid> [out-dir]
Sheet 9 is a 4x4 grid for clothing ids 99-114, sheet 10 a 4x2 grid for
115,116,118,119,14,45,55 (+1 empty) (placed in the first two rows of a 4x4 atlas). Sprites sit on a
plain sandy background; the background is removed by flood fill from the
cell edges so sandy cloth inside a sprite survives, like the camp atlas.
Output is base64 PNG text (worn1.png.b64 / worn2.png.b64)
because the snapshot push carries UTF-8 text only.
"""
import sys, os, base64, io
from collections import deque
from PIL import Image, ImageFilter

SIZE, CELL, PAD = 1254, 1254 // 4, 10


def cutout(im):
    im = im.convert("RGB")
    w, h = im.size
    px = im.load()
    bg = px[2, 2]
    seen = bytearray(w * h)
    q = deque()
    for x in range(w):
        q += [(x, 0), (x, h - 1)]
    for y in range(h):
        q += [(0, y), (w - 1, y)]
    while q:
        x, y = q.popleft()
        if seen[y * w + x]:
            continue
        r, g, b = px[x, y]
        if abs(r - bg[0]) + abs(g - bg[1]) + abs(b - bg[2]) > 60:
            continue
        seen[y * w + x] = 1
        for nx, ny in ((x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)):
            if 0 <= nx < w and 0 <= ny < h and not seen[ny * w + nx]:
                q.append((nx, ny))
    alpha = Image.new("L", (w, h), 255)
    ap = alpha.load()
    for y in range(h):
        for x in range(w):
            if seen[y * w + x]:
                ap[x, y] = 0
    alpha = alpha.filter(ImageFilter.GaussianBlur(1.2))
    out = im.convert("RGBA")
    out.putalpha(alpha)
    box = alpha.getbbox()
    return out.crop(box) if box else None


def build(grid_path, cols, rows, first_id, dst):
    grid = Image.open(grid_path).convert("RGB")
    gw, gh = grid.size
    atlas = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    for cell in range(cols * rows):
        cx, cy = cell % cols, cell // cols
        piece = grid.crop((cx * gw // cols, cy * gh // rows,
                           (cx + 1) * gw // cols, (cy + 1) * gh // rows))
        sprite = cutout(piece)
        if sprite is None:
            print(first_id + cell, "cell", cell, "empty")
            continue
        sprite.thumbnail((CELL - 2 * PAD, CELL - 2 * PAD), Image.LANCZOS)
        x = cx * SIZE // 4 + (CELL - sprite.width) // 2
        y = cy * SIZE // 4 + CELL - PAD - sprite.height  # feet on cell floor
        atlas.alpha_composite(sprite, (x, y))
        print(first_id + cell, "cell", cell, sprite.size)
    buf = io.BytesIO()
    atlas.quantize(256, method=Image.FASTOCTREE).save(buf, "PNG", optimize=True)
    with open(dst, "wb") as f:
        f.write(base64.encodebytes(buf.getvalue()))
    print(dst, os.path.getsize(dst), "png", len(buf.getvalue()))


def main():
    out = sys.argv[3] if len(sys.argv) > 3 else "app/src/main/assets/art"
    build(sys.argv[1], 4, 4, 99, os.path.join(out, "worn1.png.b64"))
    build(sys.argv[2], 4, 2, 115, os.path.join(out, "worn2.png.b64"))


if __name__ == "__main__":
    main()
