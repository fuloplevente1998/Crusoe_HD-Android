#!/usr/bin/env python3
"""The satchel on Crusoe's back for the 2D map, cut out of Muse's sheet of eight views.

    python3 native/scripts/build_satchel_atlas.py

In: art/reference/crusoe-1.1/tarisznya-4-tarisznya-2d-nyolc-irany.webp (on magenta).
Out: satchel.png, one row of three cells: seen from behind, from behind and aside, from the side
(its flap to the left, away from him). The handles stay out: the strap across his chest is drawn
by SatchelArt.java, and so is how full it is.
"""
from pathlib import Path
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

ROOT = Path(__file__).resolve().parents[2]
SHEET = ROOT / 'art/reference/crusoe-1.1/tarisznya-4-tarisznya-2d-nyolc-irany.webp'
OUT = ROOT / 'native/app/src/main/assets/art/satchel.png'
WIDE, HIGH = 96, 120
TOP = 153  # what the outlines below leave out above
VIEWS = [
    ([(56, 122), (62, 110), (290, 110), (299, 122), (300, 250), (308, 380), (298, 402), (58, 402), (42, 385), (48, 255)], 0, False),
    ([(948, 150), (956, 124), (985, 112), (1118, 56), (1146, 56), (1160, 68), (1212, 164), (1206, 192), (1243, 292), (1236, 310), (1086, 408),
      (1062, 408), (1008, 388), (988, 306), (966, 210)], -15, True),
    ([(768, 122), (784, 100), (806, 93), (832, 97), (846, 120), (862, 222), (858, 250), (862, 330), (850, 406), (750, 406), (734, 330), (734, 292), (712, 292), (712, 246),
      (742, 246), (750, 180)], 0, False),
]


def cut(sheet, outline, turn, mirrored):
    mask = Image.new('L', sheet.size, 0)
    ImageDraw.Draw(mask).polygon([(x, y + TOP) for x, y in outline], fill=255)
    rgb = np.asarray(sheet).astype(float)
    red, green, blue = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    # The ground is magenta: much blue without green. Its shine on the edge goes too.
    ground = np.clip((np.minimum(red, blue) - green - 30) / 60, 0, 1)
    rgb[..., 2] = np.minimum(blue, green * .95)
    alpha = Image.fromarray(((1 - ground) * np.asarray(mask)).astype('uint8')).filter(ImageFilter.MinFilter(3))
    piece = Image.fromarray(rgb.clip(0, 255).astype('uint8')).convert('RGBA')
    piece.putalpha(alpha)
    piece = piece.rotate(turn, Image.BICUBIC, expand=True)
    piece = piece.crop(piece.getchannel('A').point(lambda a: 255 * (a > 40)).getbbox())
    return piece.transpose(Image.FLIP_LEFT_RIGHT) if mirrored else piece


def main():
    sheet = Image.open(SHEET).convert('RGB')
    atlas = Image.new('RGBA', (WIDE * len(VIEWS), HIGH))
    for i, view in enumerate(VIEWS):
        piece = cut(sheet, *view)
        scale = min((WIDE - 4) / piece.width, (HIGH - 4) / piece.height)
        piece = piece.convert('RGBa').resize((round(piece.width * scale), round(piece.height * scale)), Image.LANCZOS).convert('RGBA')
        # Standing in the middle of the cell's lower edge.
        atlas.alpha_composite(piece, (i * WIDE + (WIDE - piece.width) // 2, HIGH - 2 - piece.height))
        print(i, piece.size)
    atlas.save(OUT, optimize=True)


if __name__ == '__main__':
    main()
