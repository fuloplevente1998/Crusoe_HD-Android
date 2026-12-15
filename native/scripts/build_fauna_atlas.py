#!/usr/bin/env python3
"""Repack the fauna atlas so every animal fits inside its own 4x4 cell.

The painted source sheet (1448x1086) was cut on a plain 4x4 grid, but
several animals cross the grid lines: the jaguar's head reaches into the
peccary cell, the iguana's tail into the parrot cell, the alligator and
turtle heads are clipped, and so on. In game that showed as cut tails and
foreign body parts inside neighbouring sprites.

This script extracts each animal as one connected alpha component, scales
it to fit its cell with a margin (aspect preserved) and writes a square
1254x1254 atlas like the other sheets, so the square world/backpack
target no longer stretches the animals vertically either. Cell order is
unchanged, so ItemArtMap needs no remapping. Running it on its own output
is a no-op in practice (components already sit inside their cells).
"""
from pathlib import Path

import base64
import io

import numpy as np
from PIL import Image
from scipy import ndimage

ROOT = Path(__file__).resolve().parents[2]
ART = ROOT / "native/app/src/main/assets/art"
# Ships base64-encoded like the camp/expansion/worn sheets: the snapshot
# push that delivers branches carries UTF-8 text only, no binary files.
ATLAS = ART / "fauna.png.b64"
SOURCE_PNG = ART / "fauna.png"
SIZE = 1254          # square, matching objects/shore/gear/supplies
CELL = SIZE // 4     # 313, ItemArt cuts cell%4 / cell/4 of width/height
MARGIN = 12          # transparent border kept around every animal


def components(image):
    alpha = np.asarray(image)[:, :, 3] > 40
    labels, _ = ndimage.label(alpha)
    found = {}
    for index, sl in enumerate(ndimage.find_objects(labels), start=1):
        mask = labels[sl] == index
        if mask.sum() < 3000:
            continue  # paint specks between animals, not a sprite
        y, x = sl
        cx, cy = (x.start + x.stop) // 2, (y.start + y.stop) // 2
        cell = min(3, cy * 4 // image.height) * 4 + min(3, cx * 4 // image.width)
        if cell in found:
            raise SystemExit(f"two large components claim cell {cell}")
        found[cell] = (sl, mask)
    if len(found) != 16:
        raise SystemExit(f"expected 16 animals, found {len(found)}: {sorted(found)}")
    return found


def main():
    if SOURCE_PNG.exists():
        source = Image.open(SOURCE_PNG).convert("RGBA")
    else:
        source = Image.open(io.BytesIO(base64.b64decode(
            ATLAS.read_bytes()))).convert("RGBA")
    pixels = np.asarray(source).copy()
    out = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    for cell, (sl, mask) in sorted(components(source).items()):
        y, x = sl
        # Keep only this animal: neighbours crossing into its bounding box
        # (jaguar head over the peccary, iguana tail over the parrot) and
        # loose specks are dropped. Dilate slightly so the antialiased
        # edge of the painting survives.
        keep = ndimage.binary_dilation(mask, iterations=2)
        crop = pixels[sl].copy()
        crop[~keep] = 0
        sprite = Image.fromarray(crop, "RGBA")
        scale = min((CELL - 2 * MARGIN) / sprite.width,
                    (CELL - 2 * MARGIN) / sprite.height)
        sprite = sprite.resize(
            (max(1, round(sprite.width * scale)),
             max(1, round(sprite.height * scale))),
            Image.LANCZOS)
        left = (cell % 4) * CELL + (CELL - sprite.width) // 2
        # Bottom-aligned so feet/bellies sit on the tile like before.
        top = (cell // 4) * CELL + CELL - MARGIN - sprite.height
        out.alpha_composite(sprite, (left, top))
        print(f"cell {cell:2d}: {x.stop-x.start}x{y.stop-y.start} -> "
              f"{sprite.width}x{sprite.height} at {left},{top}")
    buffer = io.BytesIO()
    out.save(buffer, "PNG", optimize=True)
    ATLAS.write_bytes(base64.encodebytes(buffer.getvalue()))
    SOURCE_PNG.unlink(missing_ok=True)
    print(f"wrote {ATLAS} {out.size} {ATLAS.stat().st_size} bytes")


if __name__ == "__main__":
    main()
