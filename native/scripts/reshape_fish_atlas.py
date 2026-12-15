#!/usr/bin/env python3
"""Make the ordinary fish in the fauna atlas read as fish, not sharks.

Levi's feedback on the painted sprites: at the enlarged world size the
grey fish (id 2) looked like a shark next to the character. The painted
grey/brown/blue fish are long-bodied (aspect ~2.0/1.8/1.5), which is the
shark-like part; this reshapes those three cells to shorter, deeper
fish bodies (aspect ~1.65/1.50/1.38) while keeping the painted detail,
then GameView draws them at 66-68 world units instead of 86 and the
shark (id 55, worn2 atlas, untouched here) at 94 instead of 122.

Idempotent: a cell already at its target aspect is left alone. Every
reshaped sprite keeps a transparent margin, so no cell border is
touched (verified before writing).
"""
from pathlib import Path

import base64
import io

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
ATLAS = ROOT / "native/app/src/main/assets/art/fauna.png.b64"
SIZE = 1254         # square sheet, 4x4 grid; ItemArt cuts at
EDGES = [i * SIZE // 4 for i in range(5)]  # 0, 313, 627, 940, 1254
MARGIN = 12         # transparent border kept around every animal

# cell -> (item id, target width/height aspect, height scale)
FISH = {
    0: (40, 1.50, 1.02),   # brown fish
    1: (56, 1.38, 1.00),   # blue fish
    4: (2, 1.65, 1.04),    # grey fish
}


def main():
    image = Image.open(io.BytesIO(base64.b64decode(
        ATLAS.read_bytes()))).convert("RGBA")
    if image.size != (SIZE, SIZE):
        raise SystemExit(f"unexpected fauna size {image.size}")
    for cell, (item, aspect, height_scale) in sorted(FISH.items()):
        left, top = EDGES[cell % 4], EDGES[cell // 4]
        cell_w = EDGES[cell % 4 + 1] - left
        cell_h = EDGES[cell // 4 + 1] - top
        sprite = image.crop((left, top, left + cell_w, top + cell_h))
        bbox = sprite.getchannel("A").getbbox()
        if bbox is None:
            raise SystemExit(f"cell {cell} (id {item}) is empty")
        fish = sprite.crop(bbox)
        if abs(fish.width / fish.height - aspect) < 0.02:
            print(f"cell {cell} id {item}: already aspect "
                  f"{fish.width / fish.height:.2f}, unchanged")
            continue
        height = round(fish.height * height_scale)
        width = round(height * aspect)
        if width > cell_w - 2 * MARGIN or height > cell_h - 2 * MARGIN:
            raise SystemExit(f"cell {cell} id {item}: {width}x{height} "
                             "would touch the cell border")
        fish = fish.resize((width, height), Image.LANCZOS)
        image.paste((0, 0, 0, 0), (left, top, left + cell_w, top + cell_h))
        # Centred horizontally, bottom-aligned like the other animals.
        image.alpha_composite(
            fish, (left + (cell_w - width) // 2,
                   top + cell_h - MARGIN - height))
        print(f"cell {cell} id {item}: {bbox[2]-bbox[0]}x{bbox[3]-bbox[1]}"
              f" -> {width}x{height} (aspect {aspect})")
    # No sprite may touch a cell border, or the neighbour cell bleeds in.
    alpha = image.getchannel("A")
    for cell in range(16):
        left, top = EDGES[cell % 4], EDGES[cell // 4]
        right, bottom = EDGES[cell % 4 + 1], EDGES[cell // 4 + 1]
        border = [alpha.crop((left, top, right, top + 1)),
                  alpha.crop((left, bottom - 1, right, bottom)),
                  alpha.crop((left, top, left + 1, bottom)),
                  alpha.crop((right - 1, top, right, bottom))]
        if any(band.getextrema()[1] > 0 for band in border):
            raise SystemExit(f"cell {cell}: alpha on the cell border")
    buffer = io.BytesIO()
    image.save(buffer, "PNG", optimize=True)
    ATLAS.write_bytes(base64.encodebytes(buffer.getvalue()))
    print(f"wrote {ATLAS} {image.size} {ATLAS.stat().st_size} bytes, "
          "0 alpha pixels on every cell border")


if __name__ == "__main__":
    main()
