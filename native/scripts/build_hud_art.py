#!/usr/bin/env python3
"""Builds the parchment and leather pictures of the windows and buttons from the painted originals.

usage: build_hud_art.py ORIGINALS_DIR OUT_DIR
The originals are pergamen.png, bor.png, keret.png, gomb.png and gombostu.png; the last three
stand on a flat magenta ground.
"""
import os
import sys
from PIL import Image

# The stitched frame, scaled: its corner pieces and the width of its border, as Paper.Frame slices it.
FRAME_SCALE, FRAME_BORDER = .45, 76


def cut(path):
    """Without the magenta ground, cropped to what is left."""
    source = Image.open(path).convert('RGB')
    out = []
    for r, g, b in source.getdata():
        magenta = max(0, min(255, min(r, b) - g - 8))
        a = 1 - magenta / 247
        if a <= .04:
            out.append((0, 0, 0, 0))
            continue
        back = 1 - a
        out.append((max(0, min(255, round((r - back * 255) / a))), max(0, min(255, round(g / a))),
                    max(0, min(255, round((b - back * 255) / a))), round(a * 255)))
    done = Image.new('RGBA', source.size)
    done.putdata(out)
    return done.crop(done.getchannel('A').point(lambda v: 255 if v > 128 else 0).getbbox())


def save(image, path):
    image.save(path, 'WEBP', quality=88, method=6)


def main(src, out):
    os.makedirs(out, exist_ok=True)
    at = lambda name: os.path.join(src, name)
    to = lambda name: os.path.join(out, name)
    save(Image.open(at('pergamen.png')).convert('RGB').resize((384, 384), Image.LANCZOS), to('parchment.webp'))
    save(Image.open(at('bor.png')).convert('RGB').resize((256, 256), Image.LANCZOS), to('leather.webp'))
    frame = cut(at('keret.png'))
    w, h = frame.size
    frame.paste((0, 0, 0, 0), (FRAME_BORDER, FRAME_BORDER - 1, w - FRAME_BORDER, h - FRAME_BORDER + 1))
    save(frame.resize((round(w * FRAME_SCALE), round(h * FRAME_SCALE)), Image.LANCZOS), to('frame.webp'))
    button = cut(at('gomb.png'))
    save(button.resize((192, 192), Image.LANCZOS), to('button.webp'))
    pin = cut(at('gombostu.png'))
    side = max(pin.size)
    square = Image.new('RGBA', (side, side))
    square.paste(pin, ((side - pin.width) // 2, (side - pin.height) // 2))
    save(square.resize((96, 96), Image.LANCZOS), to('pin.webp'))


if __name__ == '__main__':
    main(sys.argv[1], sys.argv[2])
