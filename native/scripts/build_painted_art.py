#!/usr/bin/env python3
"""Cuts the generated picture sheets of art/items/painted into the single pictures of the 2D view.

The sheets have a flat magenta background. Run from anywhere: python3 native/scripts/build_painted_art.py
Needs Pillow, numpy and scipy. Writes native/app/src/main/assets/art/painted/*.webp.
"""
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
import numpy as np
from PIL import Image
from scipy import ndimage

ROOT = Path(__file__).resolve().parents[2]
FROM, TO = ROOT / "art/items/painted", ROOT / "native/app/src/main/assets/art/painted"
# "-" is a cell the game does not use.
SHEETS = {
    "01_barlang_kincsek_tabor": "cave cairn cairn-open planks hole friday-hut hearth - perch mat gift bottle nest nest-open paddle -",
    "02_allatok_karam_vetemenyes": "parrot parrot-up parrot-down parrot-preen fence gate trough hay soil soil-wet seedlings potato pineapple cotton herb mug",
    "03_kunyho_es_sator": "- - - lantern trophy rug - - - - - - line fruit-table jugs -",
    "04_pentek_kecskek_tuzek": "friday friday-wave friday-sit - - - - - "
                               "goat goat-graze goat-light goat-kid pyre-fire hearth-fire pyre-ash -",
    "05_kenu_es_tengeri_allatok": "wreck-e wreck-se wreck-s wreck-ne canoe-e canoe-se canoe-s canoe-ne "
                                  "turtle-e turtle-se turtle-s turtle-ne hatchling dolphin - fin",
    "06_ermek": " ".join(f"medal-{i}" for i in range(20)),
}
SCENES = {
    "07_pentek_jelenetek_1": "tracks hearth meeting building",
    "08_pentek_jelenetek_2": "supper bonfire friends cave",
    "09_tengeri_jelenetek_1": "bottle turtle paddle wreck",
    "10_tengeri_jelenetek_2": "repair outing hut treasure",
}


def key(image):
    """What of a dot is magenta is background: it goes out of its colour and out of its solidity."""
    a = np.asarray(image.convert("RGB")).astype(float)
    pink = np.clip(np.minimum(a[..., 0], a[..., 2]) - a[..., 1], 0, 255)
    pink[pink < 5] = 0
    alpha = 1 - pink / 255
    alpha[alpha < .09] = 0
    solid = np.maximum(alpha, .05)[..., None]
    colour = (a - pink[..., None] * np.array([1, 0, 1])) / solid
    # The sheets glow a little into the edge: its brightness stays, its colour comes from within.
    inside = ndimage.binary_erosion(alpha > .97, iterations=2)
    far, nearest = ndimage.distance_transform_edt(~inside, return_indices=True)
    within = colour[nearest[0], nearest[1]]
    bright = lambda c: (c * np.array([.3, .59, .11])).sum(-1)
    kept = within * np.clip(bright(colour) / np.maximum(bright(within), 12), .35, 1.5)[..., None]
    edge = ndimage.distance_transform_edt(alpha > .5)
    # What was as red as it was not green stood out against the background: that is the glow.
    glow = np.clip((colour[..., 0] - colour[..., 1] - (within[..., 0] - within[..., 1])) / 30, .25, 1)
    k = (np.clip((5 - edge) / 3, 0, 1) * glow)[..., None]
    colour = colour * (1 - k) + kept * k
    return np.dstack([colour, alpha * 255]).clip(0, 255).astype("uint8")


def trim(image):
    return image.crop(image.getchannel("A").point(lambda v: 255 if v > 24 else 0).getbbox())


def cut(name):
    """Every connected piece belongs to the cell of its centre, so nothing is cut off at a border."""
    names = SHEETS[name].split()
    cols, rows = (5, 4) if len(names) == 20 else (4, 4)
    k = key(Image.open(FROM / (name + ".webp")))
    for bird in TWIGS:
        if bird in names:
            without_twig(k, bird)
    alpha = k[..., 3]
    h, w = alpha.shape
    # The medals nearly touch, the other things have loose crumbs beside them.
    label, n = ndimage.label(alpha > 200 if cols == 5 else ndimage.binary_dilation(alpha > 40, iterations=3))
    if cols == 5:
        label = ndimage.grey_dilation(label, size=3)
    index = range(1, n + 1)
    size, centre = ndimage.sum(alpha > 40, label, index), ndimage.center_of_mass(alpha > 40, label, index)
    own = np.full(n + 1, -1)
    for i in range(n):
        if size[i] > 24:
            y, x = centre[i]
            own[i + 1] = min(rows - 1, int(y * rows / h)) * cols + min(cols - 1, int(x * cols / w))
    where = own[label]
    out = {}
    for i, cell in enumerate(names):
        if cell != "-":
            piece = k.copy()
            piece[..., 3] = np.where(where == i, alpha, 0)
            out[cell] = trim(Image.fromarray(piece, "RGBA"))
    return out


def save(name, image, quality=90):
    image.save(TO / (name + ".webp"), quality=quality, method=6, alpha_quality=95)


def recoloured(image, change):
    a = np.asarray(image).astype(float)
    a[..., :3] = change(a[..., 0], a[..., 1], a[..., 2])
    return Image.fromarray(a.clip(0, 255).astype("uint8"), "RGBA")


def light(r, g, b):
    """The coat of the brown goat as that of the light one."""
    y = .3 * r + .59 * g + .11 * b
    y = 255 * (y / 255) ** .62
    return np.dstack([y * 1.06, y * .95, y * .82])


def young(r, g, b):
    """Leaves only: what is no leaf yet takes their green; the earth stays."""
    y = .3 * r + .59 * g + .11 * b
    leaf = np.dstack([y * .42, y * .7, y * .2])
    same = np.dstack([r, g, b])
    earth = (r > g) & (y < 95)
    green = g >= np.maximum(r, b)
    return np.where((earth | green)[..., None], same, leaf)


# The parrot sits on a shoulder too: the twig of the sheet goes, the claws stay. In dots of the sheet.
TWIGS = {
    "parrot": ([(100, 312), (115, 278), (138, 251), (157, 238), (173, 233), (200, 230), (233, 230), (260, 213), (284, 213), (284, 312)],
               [[(157, 251), (158, 246), (173, 233), (187, 233), (204, 253), (202, 267), (197, 265), (192, 255), (180, 248), (167, 248)],
                [(193, 235), (203, 229), (220, 231), (230, 242), (228, 250), (223, 261), (218, 247), (210, 238)]]),
    "parrot-preen": ([(977, 233), (1050, 233), (1057, 227), (1102, 235), (1107, 247), (1115, 267), (1127, 283), (1127, 293), (977, 293)],
                     [[(1052, 247), (1053, 232), (1064, 227), (1084, 227), (1102, 238), (1104, 252), (1098, 252), (1092, 239), (1075, 235),
                       (1066, 242), (1068, 256), (1062, 255)]]),
}


def without_twig(k, name):
    from PIL import ImageDraw
    twig, claws = TWIGS[name]
    gone = Image.new("L", (k.shape[1], k.shape[0]), 0)
    draw = ImageDraw.Draw(gone)
    draw.polygon(twig, fill=255)
    for claw in claws:
        draw.polygon(claw, fill=0)
    k[..., 3] = np.where(np.asarray(gone) > 0, 0, k[..., 3])


def broken(paddle):
    """The shaft in two, with splinters where it broke."""
    a = np.asarray(paddle)
    label, n = ndimage.label(a[..., 3] > 60)
    big = label == 1 + np.argmax(ndimage.sum(a[..., 3] > 60, label, range(1, n + 1)))
    big = ndimage.binary_dilation(big, iterations=2)
    y, x = np.mgrid[0:a.shape[0], 0:a.shape[1]]
    along, aside = x * .76 - y * .65, x * .65 + y * .76
    splinter = 7 * np.abs((aside / 5) % 2 - 1) + 4 * np.sin(aside * 1.7)
    upper = big & (along > 72 + splinter) & (y < 105)
    out = Image.new("RGBA", (a.shape[1] + 50, a.shape[0] + 50))
    for part, at in ((~upper, (10, 40)), (upper, (34, 34))):
        b = a.copy()
        b[..., 3] = np.where(part, b[..., 3], 0)
        piece = Image.fromarray(b, "RGBA")
        out.alpha_composite(piece, at)
    return trim(out)


def scenes(name):
    sheet = Image.open(FROM / (name + ".webp")).convert("RGB")
    a = np.asarray(sheet).astype(int)
    pink = (np.minimum(a[..., 0], a[..., 2]) - a[..., 1]) > 60
    w, h = sheet.size

    def bounds(share, middle):
        """The dividing line, wherever exactly it was painted."""
        lines = [i for i in range(len(share)) if share[i] > .5]
        near = [i for i in lines if abs(i - middle) < 30] or [middle]
        first = max([i + 1 for i in lines if i < 20] or [0])
        last = min([i for i in lines if i > len(share) - 20] or [len(share)])
        return (first + 2, min(near) - 2), (max(near) + 3, last - 2)

    across, down = bounds(pink.mean(0), w // 2), bounds(pink.mean(1), h // 2)
    for i, scene in enumerate(SCENES[name].split()):
        if scene == "-":
            continue
        x, y = across[i % 2], down[i // 2]
        sheet.crop((x[0], y[0], x[1], y[1])).save(TO / f"scene-{scene}.webp", quality=88, method=6)


def furnished(pieces):
    """The rug and the trophy, which the painting of the hut does not have."""
    path = TO / "scene-hut.webp"
    hut = Image.open(path).convert("RGBA")
    corners = [(268, 372), (505, 372), (560, 446), (222, 446)]
    rug = pieces["rug"]
    w, h = rug.size
    rows, right = [], []
    for (x, y), (u, v) in zip(corners, [(0, 0), (w, 0), (w, h), (0, h)]):
        rows += [[x, y, 1, 0, 0, 0, -u * x, -u * y], [0, 0, 0, x, y, 1, -v * x, -v * y]]
        right += [u, v]
    laid = rug.transform(hut.size, Image.PERSPECTIVE, np.linalg.solve(np.array(rows, float), right), Image.BICUBIC)
    dim = lambda f: lambda r, g, b: np.dstack([r * f, g * f * .92, b * f * .8])
    shadow = Image.new("RGBA", hut.size, (20, 10, 4, 0))
    shadow.putalpha(laid.getchannel("A").point(lambda v: v * 5 // 10))
    hut.alpha_composite(shadow, (0, 3))
    hut.alpha_composite(recoloured(laid, dim(.72)))
    horns = recoloured(pieces["trophy"].resize((62, 67), Image.LANCZOS), dim(.82))
    hut.alpha_composite(horns, (316, 162))
    hut.convert("RGB").save(path, quality=88, method=6)


def main():
    TO.mkdir(parents=True, exist_ok=True)
    for old in TO.glob("*.webp"):
        old.unlink()
    with ProcessPoolExecutor(4) as pool:
        done = [pool.submit(scenes, name) for name in SCENES]
        pieces = {}
        for part in pool.map(cut, SHEETS):
            pieces.update(part)
        pieces["goat-light-graze"] = recoloured(pieces["goat-graze"], light)
        for crop in ("potato", "pineapple", "cotton", "herb"):
            pieces[crop + "-young"] = recoloured(pieces[crop], young)
        pieces["soil-wet"] = recoloured(pieces["soil-wet"], lambda r, g, b: np.dstack([r, g, b]) * .8)
        pieces["paddle"] = broken(pieces["paddle"])
        done += [pool.submit(save, *piece) for piece in pieces.items()]
        for job in done:
            job.result()
        furnished(pieces)


if __name__ == "__main__":
    main()
