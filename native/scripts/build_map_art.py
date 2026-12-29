#!/usr/bin/env python3
"""Builds the painted maps of the four areas and the little map's ring from the originals.

usage: build_map_art.py ORIGINALS_DIR MAP_OUT_DIR HUD_OUT_DIR
The originals are the square paintings stilus-*-3d.png; each covers its area's tiles edge to edge,
so a coast stands where the game's own tiles put it. The ring is cut from the little map's painting.
"""
import os
import sys
from PIL import Image, ImageDraw

MAPS = {'island': 'a-sziget', 'cove': 'uszadek-obol', 'reef': 'csendes-zatony', 'fog': 'kodsziget'}
# The leather and brass ring of the 1024 px painting: its centre, and its inner and outer edge.
CENTRE, INNER, OUTER, RING = (511.5, 513.5), 431, 503, 384


def main(src, maps, hud):
    os.makedirs(maps, exist_ok=True)
    at = lambda name: Image.open(os.path.join(src, 'stilus-%s-3d.png' % name)).convert('RGB')
    for name, original in MAPS.items():
        at(original).save(os.path.join(maps, name + '.webp'), 'WEBP', quality=86, method=6)
    x, y = CENTRE
    big = at('miniterkep').convert('RGBA').crop(
        (round(x - OUTER), round(y - OUTER), round(x + OUTER), round(y + OUTER)))
    mask = Image.new('L', (big.width * 4, big.height * 4), 0)
    draw = ImageDraw.Draw(mask)
    draw.ellipse((0, 0, mask.width - 1, mask.height - 1), fill=255)
    hole = (OUTER - INNER) * 4
    draw.ellipse((hole, hole, mask.width - 1 - hole, mask.height - 1 - hole), fill=0)
    big.putalpha(mask.resize(big.size, Image.LANCZOS))
    big.resize((RING, RING), Image.LANCZOS).save(os.path.join(hud, 'ring.webp'), 'WEBP', quality=90, method=6)


if __name__ == '__main__':
    main(*sys.argv[1:4])
