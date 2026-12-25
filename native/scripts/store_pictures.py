"""The finished Play Store pictures: the 3D ground, the game's own controls, a caption.

  CRUSOE_STORE_SHOTS=1 ./gradlew testDebugUnitTest --tests '*StoreShotsTest'      (native/, writes artifacts/store/hu and en)
  node android.mjs build/android                                                  (art/island/)
  NODE_PATH=$(npm root -g) node tools/shoot_store.cjs build/android/island ../../native/artifacts/store/hu ../../native/artifacts/store/3d
  python3 scripts/store_pictures.py --font NotoSerif-Bold.ttf                      (native/, needs Pillow)

The feature graphic has its own ground, from the same state: shoot_store.cjs … ultra 1-sziget-allo kiemelt
"""
import argparse
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
SHOTS = ROOT / 'artifacts/store'
OUT = ROOT / 'docs/play-console'
CAPTIONS = {
    '1-sziget': ('Egy vad sziget. Egyetlen túlélő.', 'A wild island. A lone survivor.'),
    '2-ejszaka': ('Vészeld át az éjszakát', 'Make it through the night'),
    '3-tutaj': ('Építs tutajt, és hajózz ki', 'Build a raft and set sail'),
    '4-horgaszat': ('Horgássz a sziget vizén', 'Fish the island’s own waters'),
    '5-harc': ('Védd meg magad', 'Stand your ground'),
    '6-tabor': ('Klasszikus 2D nézetben is', 'Play in classic 2D, too'),
    '7-keszites': ('Több mint 60 recept', 'More than 60 recipes'),
    '8-kokusz': ('Szedd le a kókuszt a pálmáról', 'Knock down the coconuts'),
}
GOLD, IVORY = (229, 188, 116), (246, 236, 212)


def screen(language, name, shape):
    """The game exactly as the phone shows it."""
    flat = SHOTS / language / f'{name}-{shape}.png'
    if flat.exists():
        return Image.open(flat).convert('RGB')
    picture = Image.open(SHOTS / '3d' / f'{name}-{shape}.png').convert('RGBA')
    picture.alpha_composite(Image.open(SHOTS / language / f'{name}-{shape}-hud.png').convert('RGBA'))
    return picture.convert('RGB')


def ground(size):
    column = Image.new('RGB', (1, size[1]))
    for y in range(size[1]):
        t = y / size[1]
        column.putpixel((0, y), tuple(round(a + (b - a) * t) for a, b in zip((25, 74, 68), (9, 30, 33))))
    return column.resize(size)


def rounded(size, radius):
    big = Image.new('L', (size[0] * 2, size[1] * 2))
    ImageDraw.Draw(big).rounded_rectangle((0, 0, size[0] * 2 - 1, size[1] * 2 - 1), radius * 2, fill=255)
    return big.resize(size, Image.LANCZOS)


def framed(shot, caption, font_file):
    width, height = shot.size
    wide = width > height
    room = 142 if wide else 226
    scale = (height - room - (34 if wide else 52)) / height
    size = (round(width * scale), round(height * scale))
    left, radius = (width - size[0]) // 2, 34 if wide else 46
    picture = ground(shot.size)
    mask = rounded(size, radius)
    shade = Image.new('L', shot.size)
    shade.paste(mask, (left, room + 12))
    picture.paste((3, 12, 14), (0, 0), shade.filter(ImageFilter.GaussianBlur(22)).point(lambda v: v * 7 // 10))
    edge = 5
    picture.paste(GOLD, (left - edge, room - edge), rounded((size[0] + 2 * edge, size[1] + 2 * edge), radius + edge))
    picture.paste(shot.resize(size, Image.LANCZOS), (left, room), mask)
    points = 66 if wide else 70
    while ImageFont.truetype(font_file, points).getlength(caption) > width - (300 if wide else 110):
        points -= 1
    ImageDraw.Draw(picture).text((width / 2, room / 2 + 2), caption, IVORY, ImageFont.truetype(font_file, points), 'mm')
    return picture


def graphic(font_file):
    """1024 x 500, the same in both languages. Robinson stands right of the title."""
    ground_picture = Image.open(SHOTS / '3d/kiemelt.png').convert('RGB')
    tall = ground_picture.height
    left = round(tall * .225)
    picture = ground_picture.crop((left, 0, left + round(tall * 2.048), tall)).resize((1024, 500), Image.LANCZOS)
    veil = Image.new('L', (1024, 1))
    for x in range(1024):
        veil.putpixel((x, 0), round(205 * max(0, 1 - x / 610) ** .8))
    picture.paste((6, 32, 38), (0, 0), veil.resize((1024, 500)))
    pen, title, second = ImageDraw.Draw(picture), ImageFont.truetype(font_file, 78), ImageFont.truetype(font_file, 31)
    pen.text((58, 196), 'Robinson', IVORY, title, 'ls')
    pen.text((58, 284), 'Crusoe', IVORY, title, 'ls')
    pen.line((61, 316, 190, 316), GOLD, 3)
    x = 60
    for letter in 'NEW ADVENTURE':
        pen.text((x, 364), letter, GOLD, second, 'ls')
        x += second.getlength(letter) + 2.5
    picture.save(OUT / 'kiemelt-grafika.png', optimize=True)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument('--font', required=True)
    options = parser.parse_args()
    if (SHOTS / '3d/kiemelt.png').exists():
        graphic(options.font)
    for index, (language, folder) in enumerate((('hu', 'hu-HU'), ('en', 'en-US'))):
        for name, captions in CAPTIONS.items():
            for shape, place in (('allo', 'telefon-allo'), ('fekvo', 'telefon-fekvo')):
                target = OUT / folder / place / f'{name}.jpg'
                target.parent.mkdir(parents=True, exist_ok=True)
                framed(screen(language, name, shape), captions[index], options.font).save(target, quality=88, optimize=True)
                print(target.relative_to(OUT), target.stat().st_size // 1024, 'KB')
