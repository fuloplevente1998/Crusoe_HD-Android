#!/usr/bin/env python3
"""Repack the objects/shore/gear/supplies atlases with a cell margin.

Audit (2026-12-15): every one of the 144 items already has a painted
sprite, but on these four sheets many sprites touch their 4x4 cell
borders (palm, vine, wreck, ship, flag, log, campfire, shells, fruit,
machete, gunpowder, planks, hide...), so a plain grid cut can clip
edges or pull in a neighbour's paint (the campfire even had a manual
crop hack in ItemArt). Each cell's painted content is scaled into its
own cell with a transparent margin, aspect preserved, cell order
unchanged. Sheets ship base64-encoded like fauna/camp/expansion/worn
because the snapshot push carries UTF-8 text only; the old .png files
stay in the repo unused until a binary-capable push removes them.
"""
from pathlib import Path
import base64
import io
from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
ART = ROOT / "native/app/src/main/assets/art"
SIZE = 1254
CELL = SIZE // 4
MARGIN = 10
SHEETS = ["objects", "shore", "gear", "supplies"]


def load(name):
    b64 = ART / f"{name}.png.b64"
    if b64.exists():
        return Image.open(io.BytesIO(base64.b64decode(b64.read_bytes()))).convert("RGBA")
    return Image.open(ART / f"{name}.png").convert("RGBA")


def clean_specks(sprite):
    """Drop tiny alpha components (a neighbour's paint flecks)."""
    import numpy as np
    from scipy import ndimage
    arr = np.asarray(sprite).copy()
    labels, count = ndimage.label(arr[:, :, 3] > 40)
    if count <= 1:
        return sprite
    sizes = ndimage.sum(labels > 0, labels, range(1, count + 1))
    keep = sizes >= max(400, sizes.max() * 0.02)
    arr[~np.isin(labels, np.flatnonzero(keep) + 1)] = 0
    return Image.fromarray(arr)


def repack(source):
    out = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
    cw, ch = source.width // 4, source.height // 4
    for cell in range(16):
        x, y = cell % 4 * cw, cell // 4 * ch
        sprite = source.crop((x, y, x + cw, y + ch))
        sprite = clean_specks(sprite)
        box = sprite.split()[3].getbbox()
        if box is None:
            continue
        sprite = sprite.crop(box)
        scale = min((CELL - 2 * MARGIN) / sprite.width,
                    (CELL - 2 * MARGIN) / sprite.height)
        sprite = sprite.resize((max(1, round(sprite.width * scale)),
                                max(1, round(sprite.height * scale))),
                               Image.LANCZOS)
        ox = cell % 4 * CELL + (CELL - sprite.width) // 2
        oy = cell // 4 * CELL + CELL - MARGIN - sprite.height
        out.alpha_composite(sprite, (ox, oy))
    return out


def main():
    for name in SHEETS:
        atlas = repack(load(name))
        buf = io.BytesIO()
        atlas.save(buf, "PNG", optimize=True)
        (ART / f"{name}.png.b64").write_bytes(base64.encodebytes(buf.getvalue()))
        print(name, len(buf.getvalue()))


if __name__ == "__main__":
    main()
