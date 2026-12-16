#!/usr/bin/env python3
"""Remove foreign neighbour strips and leftover backdrop from atlas cells.

Levi's phone screenshot (2026-12-16) showed a grass strip floating above
the fireplace in 2D and a beige rectangle inside the spit frame. Audit
found the same neighbour-strip defect in objects cells 9/10/15 (top) and
shore cells 8/11 (bottom): a disconnected slice of the neighbouring
sprite survived the repack at the cell edge. The spit cell (camp 0) kept
its painted beige backdrop inside the frame.

Fix: drop disconnected components that sit in the top/bottom margin band
of the affected cells, and flood-clear the light beige backdrop inside
the spit frame. Cell order, mapping, save and version are unchanged.
"""
import base64
import io
from collections import deque
from pathlib import Path

from PIL import Image

ART = Path(__file__).resolve().parent.parent / "app/src/main/assets/art"
STRIP_CELLS = {"objects": [9, 10, 15], "shore": [8, 11]}


def load(name):
    raw = base64.b64decode((ART / f"{name}.png.b64").read_bytes())
    return Image.open(io.BytesIO(raw)).convert("RGBA")


def save(name, im):
    buf = io.BytesIO()
    im.save(buf, "PNG", optimize=True)
    encoded = base64.b64encode(buf.getvalue()).decode()
    wrapped = "\n".join(encoded[i:i + 76] for i in range(0, len(encoded), 76))
    (ART / f"{name}.png.b64").write_text(wrapped + "\n")


def cell_box(im, idx):
    return (idx % 4 * im.width // 4, idx // 4 * im.height // 4,
            (idx % 4 + 1) * im.width // 4, (idx // 4 + 1) * im.height // 4)


def components(alpha):
    w, h = alpha.size
    px = alpha.load()
    seen = [[False] * w for _ in range(h)]
    comps = []
    for y in range(h):
        for x in range(w):
            if px[x, y] > 30 and not seen[y][x]:
                q = deque([(x, y)])
                seen[y][x] = True
                pts = []
                minx = maxx = x
                miny = maxy = y
                while q:
                    cx, cy = q.popleft()
                    pts.append((cx, cy))
                    minx, maxx = min(minx, cx), max(maxx, cx)
                    miny, maxy = min(miny, cy), max(maxy, cy)
                    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                        nx, ny = cx + dx, cy + dy
                        if 0 <= nx < w and 0 <= ny < h and not seen[ny][nx] and px[nx, ny] > 30:
                            seen[ny][nx] = True
                            q.append((nx, ny))
                comps.append((pts, (minx, miny, maxx, maxy)))
    return comps


def strip_clean(name, idx):
    im = load(name)
    box = cell_box(im, idx)
    cell = im.crop(box)
    comps = components(cell.getchannel("A"))
    main = max(comps, key=lambda c: len(c[0]))
    px = cell.load()
    removed = 0
    for pts, (minx, miny, maxx, maxy) in comps:
        if pts is main[0]:
            continue
        # Foreign strip: separated slice above or below the main sprite.
        if maxy < main[1][1] - 5 or miny > main[1][3] + 5:
            for x, y in pts:
                px[x, y] = (0, 0, 0, 0)
                removed += 1
    im.paste(cell, box[:2])
    save(name, im)
    print(f"{name} cell {idx}: removed {removed} strip pixels")
    return removed


def spit_backdrop():
    im = load("camp")
    box = cell_box(im, 0)
    cell = im.crop(box)
    px = cell.load()
    w, h = cell.size

    def is_beige(x, y):
        r, g, b, a = px[x, y]
        return a > 30 and r > 205 and g > 180 and b > 130 and r - b < 95 and g - b < 70

    # Flood from seeds inside the frame, only through light beige.
    seen = [[False] * w for _ in range(h)]
    q = deque()
    for seed in [(156, 150), (120, 180), (195, 180), (156, 205)]:
        if is_beige(*seed):
            q.append(seed)
            seen[seed[1]][seed[0]] = True
    removed = 0
    while q:
        x, y = q.popleft()
        px[x, y] = (0, 0, 0, 0)
        removed += 1
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            nx, ny = x + dx, y + dy
            if 0 <= nx < w and 0 <= ny < h and not seen[ny][nx] and is_beige(nx, ny):
                seen[ny][nx] = True
                q.append((nx, ny))
    im.paste(cell, box[:2])
    save("camp", im)
    print(f"camp cell 0 (spit): removed {removed} backdrop pixels")
    return removed


if __name__ == "__main__":
    for name, cells in STRIP_CELLS.items():
        for idx in cells:
            strip_clean(name, idx)
    spit_backdrop()
