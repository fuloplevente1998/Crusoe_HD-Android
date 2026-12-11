#!/usr/bin/env python3
"""Build shaded, tintable clothing layers aligned with the native character atlas."""
import argparse
from collections import deque
from pathlib import Path

from PIL import Image, ImageChops, ImageDraw, ImageOps

CELL = 176
COLUMNS = 9
WALK_ROWS = 5
LAYERS = 5
HAT, TOP, SHOES, TROUSERS, LOINCLOTH = range(LAYERS)


def belt_anchor(frame):
    # The red sash separates the torso from the shorts in every pose.
    pixels = frame.load()
    rows = []
    for y in range(75, 110):
        xs = [
            x for x in range(50, 124)
            if (p := pixels[x, y])[3] > 170
            and p[0] > 75 and p[0] > 1.75 * p[1] and p[2] < p[0] * .55
        ]
        rows.append((len(xs), y, xs))
    _, y, xs = max(rows, key=lambda row: row[0])
    return ((xs[0] + xs[-1]) // 2, y) if xs else (88, 91)


def lower_limbs(alpha):
    mask = alpha.load()
    remaining = {
        (x, y) for y in range(127, 170) for x in range(28, 149)
        if mask[x, y] > 135
    }
    while remaining:
        pixel = remaining.pop()
        cluster = [pixel]
        pending = deque(cluster)
        while pending:
            x, y = pending.popleft()
            for neighbor in ((x - 1, y), (x + 1, y), (x, y - 1), (x, y + 1)):
                if neighbor in remaining:
                    remaining.remove(neighbor)
                    cluster.append(neighbor)
                    pending.append(neighbor)
        if len(cluster) > 60:
            yield cluster


def footwear(alpha):
    stencil = Image.new("L", (CELL, CELL))
    draw = ImageDraw.Draw(stencil)
    for cluster in lower_limbs(alpha):
        ground = max(p[1] for p in cluster)
        left = min(p[0] for p in cluster)
        right = max(p[0] for p in cluster)
        for x in range(left, right + 1):
            # Each foot keeps its own ground level, including the raised foot.
            bottom = max((y for xx, y in cluster if abs(x - xx) <= 5), default=0)
            if bottom > 139:
                draw.line((x, max(ground - 33, bottom - 13), x, bottom + 1), fill=255)
    return stencil


def garment(frame, kind, profile):
    alpha = frame.getchannel("A")
    belt_x, belt_y = belt_anchor(frame)
    if kind == HAT:
        pixels = alpha.load()
        head = [(x, y) for y in range(10, 40) for x in range(47, 126) if pixels[x, y] > 180]
        top = min(y for _, y in head) if head else 16
        forehead = [x for x, y in head if top + 8 <= y <= top + 21]
        cx = (min(forehead) + max(forehead)) // 2 if forehead else belt_x
        y = top + 12
        hat = Image.new("RGBA", (CELL, CELL))
        paint = ImageDraw.Draw(hat)
        paint.ellipse((cx-29, y-2, cx+30, y+10), fill=(101, 101, 101, 255))
        paint.ellipse((cx-27, y-5, cx+29, y+7), fill=(181, 181, 181, 255))
        paint.rounded_rectangle((cx-17, y-16, cx+17, y+3), radius=7, fill=(194, 194, 194, 255))
        paint.ellipse((cx-15, y-16, cx+15, y-6), fill=(228, 228, 228, 255))
        paint.rounded_rectangle((cx-17, y-2, cx+17, y+4), radius=2, fill=(94, 94, 94, 255))
        return hat

    stencil = Image.new("L", (CELL, CELL))
    draw = ImageDraw.Draw(stencil)
    if kind == TOP:
        offset = 8 if profile else 0
        chest = belt_x + offset
        shoulder = belt_y - 36
        draw.polygon([
            (chest-28, shoulder+1), (chest-12, shoulder-6), (chest-6, shoulder+6),
            (chest+7, shoulder+6), (chest+12, shoulder-6), (chest+27, shoulder+4),
            (chest+31, shoulder+23), (chest+18, shoulder+27), (belt_x+18, belt_y-3),
            (belt_x-17, belt_y-3), (chest-17, shoulder+26), (chest-34, shoulder+23)
        ], fill=255)
        # Keep the original dark hair and facial hair in front of the garment.
        rgb = frame.load()
        area = stencil.load()
        for y in range(max(0, shoulder-6), min(CELL, shoulder+18)):
            for x in range(CELL):
                red, green, blue, _ = rgb[x, y]
                if red < 72 and green < 52 and blue < 34:
                    area[x, y] = 0
    elif kind == SHOES:
        stencil = footwear(alpha)
    else:
        draw.rectangle((38, belt_y+4, 139, 158 if kind == TROUSERS else 134), fill=255)
        # Leave wrists outside the trousers and keep the red sash above the cloth.
        skin = frame.load()
        area = stencil.load()
        for y in range(belt_y+4, belt_y+16 if kind == TROUSERS else 135):
            for x in range(38, 140):
                red, green, blue, _ = skin[x, y]
                if red > blue*1.35:
                    area[x, y] = 0
        if kind == TROUSERS:
            stencil = ImageChops.subtract(stencil, footwear(alpha))
    shading = ImageOps.grayscale(frame).point(lambda value: min(255, 75 + int(value * .9)))
    layer = Image.merge("RGBA", (shading, shading, shading, ImageChops.multiply(alpha, stencil)))
    return layer


def build(atlas_path, output_path):
    atlas = Image.open(atlas_path).convert("RGBA")
    if atlas.size != (COLUMNS * CELL, (WALK_ROWS + 1) * CELL):
        raise ValueError(f"Unexpected player atlas dimensions: {atlas.size}")
    frames = atlas.height // CELL
    half = CELL // 2
    overlay = Image.new("RGBA", (2 * COLUMNS * half, frames * ((LAYERS + 1) // 2) * half))
    for row in range(frames):
        for column in range(COLUMNS if row < WALK_ROWS else 2):
            x, y = column * CELL, row * CELL
            frame = atlas.crop((x, y, x + CELL, y + CELL))
            for kind in range(LAYERS):
                layer = garment(frame, kind, profile=row in (1, 2, 3, 5))
                layer = layer.resize((half, half), Image.Resampling.LANCZOS)
                overlay.alpha_composite(layer, (
                    (kind % 2 * COLUMNS + column) * half,
                    (kind // 2 * frames + row) * half,
                ))
    overlay.save(output_path, optimize=True)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("atlas", type=Path)
    parser.add_argument("overlay", type=Path)
    args = parser.parse_args()
    build(args.atlas, args.overlay)
