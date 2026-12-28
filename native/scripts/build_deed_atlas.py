#!/usr/bin/env python3
"""Cuts the eight working poses of the 2D figure out of the two generated sheets.

    build_deed_atlas.py poses.png dressed.png

Both sheets are 4 x 2 cells on flat green: the figure as he is, and the same poses in blue vest,
magenta trousers, cyan shoes and yellow cap. Out come `robinson-deeds.png` (one row of poses) and
`robinson-deeds-clothing.png` (grey masks to be coloured: headwear, top, footwear, trousers, wrap),
drawn by PlayerArt.java. Prints where the hands are, for DeedView.java.
"""
import sys
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ART = Path(__file__).resolve().parents[1] / 'app/src/main/assets/art'
CELL, MASK, BIG = 176, 88, 512
# As tall as the standing figure of robinson.png, his soles on the same line.
STANDS, SOLE = 154.5 / 176, 167.5 / 176
# In shares of a cell of the sheets: the hand that holds, and the lower edge of the cap from left to right.
HANDS = [(.67, .86), (.75, .40), (.57, .30), (.34, .15), (.71, .12), (.73, .72), (.37, .32), (.43, .82)]
CAPS = [((.71, .30), (.854, .356)), ((.58, .19), (.726, .20)), ((.436, .136), (.588, .144)), ((.444, .104), (.576, .176)),
        ((.428, .18), (.568, .15)), ((.656, .33), (.79, .38)), ((.568, .38), (.71, .394)), ((.49, .39), (.63, .42))]
MIRRORED = {3}  # He drinks turned to the left.


def cells(name):
    sheet = Image.open(name).convert('RGB').resize((4 * BIG, 2 * BIG), Image.LANCZOS)
    return [np.asarray(sheet.crop((i % 4 * BIG, i // 4 * BIG, i % 4 * BIG + BIG, i // 4 * BIG + BIG))).astype(float) / 255 for i in range(8)]


def cut(rgb):
    """Colour without the green, and what is left of the figure at every point."""
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    over = g - np.maximum(r, b)
    alpha = 1 - np.clip((over - .06) / .42, 0, 1)
    out = rgb.copy()
    out[..., 1] = np.minimum(g, np.maximum(r, b) + .0)
    return out, alpha


def garments(rgb):
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    return {
        'hat': (r > .5) & (g > .66 * r) & (b < .42 * r) & (g < 1.02 * r),
        'top': (b > .38) & (b > 1.35 * g) & (b > 1.7 * r),
        'shoes': (b > .45) & (g > .62 * b) & (g < 1.02 * b) & (r < .62 * g),
        'legs': (r > .32) & (b > .55 * r) & (g < .38 * r),
    }


def clean(mask):
    im = Image.fromarray((mask * 255).astype('uint8'))
    return np.asarray(im.filter(ImageFilter.MedianFilter(5)).filter(ImageFilter.MaxFilter(3)).filter(ImageFilter.GaussianBlur(.8))).astype(float) / 255


def grey(rgb, mask, mean):
    light = rgb.max(-1)
    middle = np.average(light, weights=mask + 1e-9)
    return np.clip(mean / 255 * (light / middle) ** 1.25, 0, 1)


def main(poses, dressed):
    plain, worn = cells(poses), cells(dressed)
    stands = None
    figures = []
    for i in range(8):
        if i >= 4:  # The soles of the upper row.
            plain[i][:12] = worn[i][:12] = (0, .8, .22)
        colour, alpha = cut(plain[i])
        ys, xs = np.where(alpha > .5)
        figures.append((colour, alpha, ys.min(), ys.max(), xs))
    stands = figures[2][3] - figures[2][2]
    size = CELL * STANDS / stands * BIG  # One cell of the sheet in pixels of ours.
    atlas = Image.new('RGBA', (8 * CELL, CELL))
    layers = {name: Image.new('RGBA', (8 * MASK, MASK)) for name in ('hat', 'top', 'shoes', 'legs', 'wrap')}
    hands = []
    for i, (colour, alpha, top, sole, _) in enumerate(figures):
        low = alpha[int(top + (sole - top) * .55):sole + 1]
        middle = np.average(np.arange(BIG), weights=low.sum(0)) / BIG
        flip = i in MIRRORED
        left, up = CELL / 2 - (1 - middle if flip else middle) * size, CELL * SOLE - sole / BIG * size

        def place(rgb, a, side):
            f = side / CELL
            im = Image.fromarray((np.dstack([rgb * a[..., None], a]) * 255).round().astype('uint8'), 'RGBA')
            if flip:
                im = im.transpose(Image.FLIP_LEFT_RIGHT)
            n = size * f
            box = (-left * f * BIG / n, -up * f * BIG / n, (side - left * f) * BIG / n, (side - up * f) * BIG / n)
            # Premultiplied while it is made smaller, so that no edge takes on the ground colour.
            big = im.transform((side * 4, side * 4), Image.EXTENT, box, Image.BICUBIC).resize((side, side), Image.BOX)
            p = np.asarray(big).astype(float)
            p[..., :3] = np.where(p[..., 3:] > 0, np.minimum(255, p[..., :3] * 255 / np.maximum(p[..., 3:], 1)), 0)
            return Image.fromarray(p.round().astype('uint8'), 'RGBA')

        atlas.paste(place(colour, alpha, CELL), (i * CELL, 0))
        found = garments(worn[i])
        r, g, b = plain[i][..., 0], plain[i][..., 1], plain[i][..., 2]
        shorts = (b > 1.08 * r) & (b > .95 * g) & (b < .62) & (alpha > .5)
        sash = (r > .45) & (g < .28 * r) & (b < .3 * r)
        # Lights on the skin are yellow too: the cap is at its place, the shoes are at the ground.
        (x0, y0), (x1, y1) = CAPS[i]
        across, down = np.meshgrid(np.arange(BIG) / BIG, np.arange(BIG) / BIG)
        found['hat'] &= np.hypot(across - (x0 + x1) / 2, down - (y0 + y1) / 2) < .62 * np.hypot(x1 - x0, y1 - y0)
        found['shoes'] &= down > (sole - .2 * (sole - top)) / BIG
        solid = {name: clean(mask) for name, mask in found.items()}
        solid['wrap'] = clean(shorts)
        trousers = solid['legs']
        # Bare legs are painted with the trousers too, over the whole of the old shorts.
        solid['legs'] = np.maximum(trousers, solid['wrap'])
        # A brim round the cap, and a band.
        wide, tilt = np.hypot(x1 - x0, y1 - y0) * BIG, -np.degrees(np.arctan2(y1 - y0, x1 - x0))
        brim = Image.new('LA', (int(wide * 1.75), int(wide * 1.75)))
        pen, n = ImageDraw.Draw(brim), wide * 1.75
        pen.ellipse((2, n / 2 - wide * .20, n - 2, n / 2 + wide * .26), fill=(118, 255))
        pen.ellipse((6, n / 2 - wide * .20, n - 6, n / 2 + wide * .20), fill=(196, 255))
        band = Image.new('LA', brim.size)
        ImageDraw.Draw(band).chord((n / 2 - wide * .5, n / 2 - wide * .30, n / 2 + wide * .5, n / 2 + wide * .11), 0, 180, fill=(84, 255))
        shade, cover = grey(worn[i], solid['hat'], 205), solid['hat']
        for part, first in ((brim, True), (band, False)):
            turned = part.rotate(tilt, Image.BICUBIC)
            whole = Image.new('LA', (BIG, BIG))
            whole.paste(turned, (int((x0 + x1) / 2 * BIG - n / 2), int((y0 + y1) / 2 * BIG - n / 2)))
            v, a = np.asarray(whole).astype(float).transpose(2, 0, 1) / 255
            if first:  # Behind the crown of the hat.
                shade, cover = np.where(cover > .5, shade, v), np.maximum(cover, a)
            else:
                shade, cover = shade * (1 - a) + v * a, np.maximum(cover, a)
        for name, layer in layers.items():
            mask = cover if name == 'hat' else solid[name]
            light = shade if name == 'hat' else grey(plain[i] if name == 'wrap' else worn[i], mask, {'top': 189, 'shoes': 198, 'legs': 176, 'wrap': 126}[name])
            if name == 'legs':
                light = np.where(trousers > .4, grey(worn[i], trousers, 176), .55)
            layer.paste(place(np.dstack([light] * 3), mask, MASK), (i * MASK, 0))
        x, y = HANDS[i]
        hands.append((round(float((1 - x if flip else x) * size + left) / CELL, 3), round(float(y * size + up) / CELL, 3)))
    atlas.save(ART / 'robinson-deeds.png', optimize=True)
    clothes = Image.new('RGBA', (8 * MASK, 5 * MASK))
    for k, layer in enumerate(layers.values()):
        clothes.paste(layer, (0, k * MASK))
    clothes.save(ART / 'robinson-deeds-clothing.png', optimize=True)
    print('hands', hands)


if __name__ == '__main__':
    main(*sys.argv[1:3])
