#!/usr/bin/env python3
"""Build the camp item atlas (sheet 6) from the approved painted mockups.

Usage: build_camp_atlas.py <mockup-dir> [output.png]
Mockups are painted sprites on a plain sandy background; the background is
removed by flood fill from the edges so sandy cloth inside a sprite survives.
Cells (4x4, matching the other item atlases):
  0 spit(82) 1 hut(10) 2 bed(15) 3 double bed(85)
  4 weaving frame(34) 5 loom chair(117) 6 pottery wheel(88) 7 barrel(50)
  8 pot(87) 9 carpet(60)
"""
import sys, os, glob
from collections import deque
from PIL import Image, ImageFilter

SOURCES = ["mockup-00.png", "mockup-01.png", "mockup-02.png", "*double-bed*.png",
           "mockup-03.png", "*loom-chair*.png", "mockup-04.png", "mockup-05.png",
           "mockup-06.png", "mockup-07.png"]
SIZE, CELL, PAD = 1254, 1254 // 4, 10


def cutout(path):
    im = Image.open(path).convert("RGB")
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
        for nx, ny in ((x+1, y), (x-1, y), (x, y+1), (x, y-1)):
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
    return out.crop(alpha.getbbox())


def main():
    src = sys.argv[1]
    dst = sys.argv[2] if len(sys.argv) > 2 else "app/src/main/assets/art/camp.png.b64"
    atlas = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    for cell, name in enumerate(SOURCES):
        hits = sorted(glob.glob(os.path.join(src, name)))
        if not hits:
            raise SystemExit(f"missing mockup {name} in {src}")
        sprite = cutout(hits[-1])
        sprite.thumbnail((CELL - 2 * PAD, CELL - 2 * PAD), Image.LANCZOS)
        x = cell % 4 * SIZE // 4 + (CELL - sprite.width) // 2
        y = cell // 4 * SIZE // 4 + CELL - PAD - sprite.height  # feet on cell floor
        atlas.alpha_composite(sprite, (x, y))
        print(cell, os.path.basename(hits[-1]), sprite.size)
    if dst.endswith(".b64"):  # snapshot push carries UTF-8 text only
        import base64, io
        buf = io.BytesIO()
        atlas.save(buf, "PNG", optimize=True)
        with open(dst, "wb") as f:
            f.write(base64.encodebytes(buf.getvalue()))
    else:
        atlas.save(dst, optimize=True)
    print(dst, os.path.getsize(dst))


if __name__ == "__main__":
    main()
