"""Small 3D counterparts to the native ItemArt atlas and equipment drawings."""

from math import sin, cos, tau, pi
from mesh import Shape, UP, tint
from flora import radial, leaf
from props import WOOD, DARK, ROPE, CREAM, STEEL, DECK

FISH = dict(
    silverFish="A9BBC0",
    brownFish="B56231",
    blueFish="256BE8",
    yellowFish="F9BE19",
    puffer="CC9858",
    goldfish="F0591B",
)
SHELLS = "spiral whelk oyster clam conch seaShell mussel scallop"
SUPPLIES = "hatchet pole hide stick planks quiver sail fur bow net rope woolYarn cottonYarn fabric wool pebbles dryGrass"
CLOTHES = [f'{part}{i}' for part in ('top', 'pants', 'shoes', 'hat') for i in range(4)]


def fish(kind):
    m = Shape()
    color = FISH[kind]
    r = 0.28 if kind == 'puffer' else 0.215 if kind in ('blueFish', 'yellowFish') else 0.157
    fin = 'FFBB25' if kind in ('yellowFish', 'blueFish', 'goldfish') else tint(color, 0.78)
    m.ball((0.053, 0, r), (0.314, r * 0.67, r), color, 12, 7)
    m.patch([(-0.16, 0, r * 1.6), (-0.045, 0, r * 2.35), (0.132, 0, r * 1.77)], fin)
    for s in (-1, 1):
        m.patch([(-0.18, 0, r), (-0.49, 0, r + s * r * 0.82), (-0.424, 0, r)], fin)
        m.patch(
            [(0.063, s * r * 0.65, r), (-0.083, s * r * 0.9, r * 0.55), (-0.033, s * r * 0.65, r * 1.12)], fin
        )
        m.ball((0.232, s * r * 0.523, r * 1.18), 0.039, CREAM, 7, 4)
        m.ball((0.239, s * (r * 0.523 + 0.022), r * 1.18), 0.023, '1F2434', 6, 4)
        if kind == 'puffer':
            for j in range(9):
                a = tau * j / 9
                p = (0.18 * cos(a), s * 0.153, r + 0.145 * sin(a))
                m.tube([p, (p[0], s * 0.233, p[2])], [0.025, 0.004], CREAM, 5)
    for j in range(5):
        x = 0.12 - j * 0.07
        for s in (-1, 1):
            m.tube([(x, s * r * 0.62, r * 0.62), (x - 0.035, s * r * 0.68, r), (x, s * r * 0.62, r * 1.38)], 0.008, tint(color, 0.72), 4)
    for s in (-1, 1):
        m.tube([(0.16, s * r * 0.6, r * 0.55), (0.2, s * r * 0.66, r), (0.16, s * r * 0.6, r * 1.45)], 0.011, tint(color, 0.6), 4)
    m.tube([(0.36, -r * 0.2, r * 0.92), (0.385, 0, r * 0.88), (0.36, r * 0.2, r * 0.92)], 0.01, tint(color, 0.55), 4)
    if kind in ('blueFish', 'yellowFish', 'goldfish'):
        for j in range(3):
            x = 0.02 - j * 0.09
            for s in (-1, 1):
                m.tube([(x, s * r * 0.64, r * 0.45), (x - 0.02, s * r * 0.68, r * 1.55)], 0.016, 'FFF3D6' if kind != 'yellowFish' else '256BE8', 4)
    # round 2: scale rows, fin rays, belly gradient, species marks
    for s in (-1, 1):
        for j in range(4):
            for k in range(2):
                x = 0.18 - j * 0.11
                m.ball((x, s * r * 0.63, r * (0.62 + k * 0.36)), (0.042, 0.018, 0.05),
                       tint(color, 1.22 - k * 0.14 - j * 0.02), 6, 4)
        m.ball((0.02, s * r * 0.55, r * 0.42), (0.24, 0.06, 0.09),
               tint(color, 1.45), 8, 5)  # pale belly sheen
        for j in range(4):  # tail fin rays
            m.tube([(-0.2, s * 0.012, r), (-0.47, s * 0.012, r + (j - 1.5) * r * 0.42)],
                   0.008, tint(fin, 0.78), 4)
        for j in range(3):  # dorsal rays
            m.tube([(-0.08 + j * 0.07, s * 0.012, r * 1.7), (-0.04 + j * 0.05, s * 0.012, r * 2.25)],
                   0.007, tint(fin, 0.82), 4)
    if kind == 'puffer':  # denser spines + belly spots
        for j in range(16):
            a = tau * j / 16
            p = (0.05 + 0.24 * cos(a), 0, r + 0.22 * sin(a))
            m.tube([p, (p[0] + 0.05 * cos(a), 0, p[2] + 0.07 * sin(a))], [0.022, 0.003], CREAM, 5)
        for j in range(8):
            m.ball((-0.15 + j * 0.06, 0.14 if j % 2 else -0.14, r * 0.5), 0.03, '8A5A2A', 5, 3)
    if kind == 'goldfish':  # flowing double tail + wen cap
        for s in (-1, 1):
            m.patch([(-0.18, s * 0.03, r), (-0.55, s * 0.16, r + 0.16), (-0.5, s * 0.05, r - 0.1)],
                    tint(fin, 1.1))
        m.ball((0.24, 0, r * 1.45), (0.11, 0.1, 0.09), tint(color, 1.25), 8, 5, wobble=0.15)
    if kind in ('blueFish', 'yellowFish'):  # lateral stripe + fin edge
        for s in (-1, 1):
            m.tube([(0.3, s * r * 0.62, r * 1.05), (-0.15, s * r * 0.6, r * 1.05)],
                   0.02, 'FFF3D6' if kind == 'blueFish' else '256BE8', 4)
    return m


def shell(kind):
    m = Shape()
    if kind == 'scallop':
        m.ball((0, -0.24, 0.09), (0.09, 0.07, 0.05), 'C65A3A', 7, 4)  # hinge ears
        for j in range(13):
            m.tube(
                [(0, -0.24, 0.05), radial(0.58 + j * 0.164) * 0.348 + UP * 0.078],
                [0.018, 0.067],
                tint('FF793F', 1 - j % 2 * 0.25),
                6,
            )
    elif kind in ('oyster', 'clam', 'mussel'):
        black = kind == 'mussel'
        w = 0.168 if black else 0.325
        paint = '23314B' if black else 'EAC091'
        for i in range(6):
            t = 1 - i * 0.11
            m.ball(
                (0, 0.027 * i, 0.06 + 0.019 * i),
                (w * t, 0.35 * t, 0.071),
                tint(paint, 1.18 - i % 2 * 0.27),
                10,
                4,
            )
        for i in range(5):  # growth ridges across the shell
            m.tube([(-w * (0.75 - i * 0.08), -0.28 + i * 0.13, 0.16),
                    (w * (0.75 - i * 0.08), -0.28 + i * 0.13, 0.16)], 0.016,
                   tint(paint, 0.72), 5)
        if kind == 'oyster':
            m.ball((0, 0, 0.172), (0.275, 0.283, 0.046), 'AF94A2')
            m.ball((0, -0.074, 0.243), 0.109, 'FFF8E3')
            for i in range(9):
                a = -1.24 + 0.31 * i
                m.tube(
                    [(0, 0.197, 0.16), (0.328 * sin(a), 0.24 + 0.237 * cos(a), 0.24 + 0.374 * cos(a))],
                    [0.032, 0.086],
                    tint('F9D8AF', 1 - i % 2 * 0.22),
                    6,
                )
    elif kind in ('whelk', 'conch'):
        paint = 'FDA27C' if kind == 'conch' else 'D98548'
        for i in range(7):
            r = 0.246 - i * 0.035
            m.tube(
                [(0, -0.195 + i * 0.088, 0.245), (0, -0.087 + i * 0.088, 0.245)],
                [r, r * 0.73],
                tint(paint, 1 - i % 2 * 0.19),
                12,
            )
        m.ball((0, -0.202, 0.245), (0.17, 0.015, 0.183), '8B4232')
        m.ball((0, -0.215, 0.245), (0.11, 0.012, 0.12), 'F2C4A0', 9, 5)  # glossy lip
        if kind == 'conch':
            for i in range(7):
                m.tube(
                    [(0, -0.14, 0.239), (0.384 * cos(0.52 * i), -0.14, 0.24 + 0.357 * sin(0.52 * i))],
                    [0.126, 0.006],
                    paint,
                    6,
                )
    else:
        paint = 'F9D2A6' if kind == 'spiral' else 'A49166'
        m.ball((0, 0.03, 0.225), (0.283, 0.211, 0.23), paint)
        for j in range(4):  # banded whorls
            m.tube([(-0.24 + j * 0.05, -0.16, 0.12 + j * 0.09),
                    (0.24 - j * 0.05, -0.16, 0.12 + j * 0.09)], 0.02, tint(paint, 0.68), 5)
        for i in range(27):

            def turn(j):
                r = 0.018 + j * 0.009
                return (r * cos(0.5 * j), -0.174, 0.246 + r * 0.75 * sin(0.5 * j))

            m.tube([turn(i), turn(i + 1)], 0.014 + 0.0019 * i, tint(paint, 0.76 + 0.18 * sin(i)), 5)
    return m

    # Second pass: layered shell texture, contents and asymmetry.
    if kind == 'scallop':
        for j in range(13):
            a = 0.58 + j * 0.164
            for r in (0.16, 0.24, 0.32):
                m.ball(radial(a) * r + UP * 0.11, 0.022, tint('FF793F', 1.18 - 0.1 * (j % 3)), 5, 3)
        m.ball((0, -0.05, 0.13), (0.13, 0.16, 0.045), 'F2C4A0', 8, 4)
    elif kind in ('oyster', 'clam', 'mussel'):
        for i in range(7):
            a = -1.1 + i * 0.36
            m.tube([(0.3 * sin(a), -0.3 + 0.08 * i, 0.17), (0.36 * sin(a), -0.18 + 0.08 * i, 0.15)], 0.014, tint(paint, 0.58), 4)
        if kind == 'clam':
            m.ball((0.08, 0.02, 0.2), 0.075, 'FFF8E3', 8, 5)  # pearl
            m.ball((-0.14, -0.12, 0.18), (0.1, 0.13, 0.035), 'F2D8C0', 7, 4)
        if kind == 'mussel':
            for j in range(5):
                m.tube([(-0.1 + j * 0.05, -0.3, 0.15), (-0.06 + j * 0.05, 0.3, 0.13)], 0.011, '4A6A8A', 4)
            m.ball((0, -0.34, 0.1), (0.07, 0.1, 0.05), '8A7A5A', 6, 4)  # byssus tuft
    elif kind in ('whelk', 'conch'):
        for i in range(8):
            y = -0.16 + i * 0.075
            r = 0.25 - i * 0.024
            m.tube([(0, y, 0.245), (0, y + 0.018, 0.245)], r + 0.012, tint(paint, 0.72), 12)
            m.ball((r * 0.82, y, 0.245 + r * 0.55), 0.028, tint(paint, 1.15), 5, 3)
        m.ball((0.05, -0.23, 0.245), (0.09, 0.02, 0.1), '6E3428', 8, 5)
    else:  # spiral / sea snail
        for i in range(16):
            a = i * 0.75
            r = 0.05 + i * 0.013
            m.ball((r * cos(a), -0.2, 0.246 + r * 0.75 * sin(a)), 0.02 + i * 0.0012, tint(paint, 1.22), 5, 3)
        for j in range(6):
            m.tube([(-0.26 + j * 0.04, 0.05, 0.1 + j * 0.07), (0.26 - j * 0.04, 0.05, 0.1 + j * 0.07)], 0.013, tint(paint, 0.6), 4)
        m.ball((0.18, -0.12, 0.16), (0.09, 0.07, 0.09), tint(paint, 0.85), 7, 4, wobble=0.15)


FLAX = 'D8C49A'
EDGE = ['6B4226', '8A5A2B', '9C8465', '52301E']


def _stitches(m, x0, y0, x1, y1, z, count, color=FLAX):
    """Short contrasting whipstitches along a seam, slightly irregular."""
    for k in range(count):
        t = k / max(1, count - 1)
        x, y = x0 + (x1 - x0) * t, y0 + (y1 - y0) * t
        w = 0.016 + 0.004 * sin(k * 2.7)
        m.tube([(x - w, y - w * 0.6, z), (x + w, y + w * 0.6, z + 0.004)], 0.006, color, 4)


def _patch(m, x, y, z, w, h, color, angle=0.12):
    m.box((x, y, z), (w, h, 0.016), color, 0.008, angle)
    _stitches(m, x - w / 2, y - h / 2, x + w / 2, y - h / 2, z + 0.012, 4)
    _stitches(m, x - w / 2, y + h / 2, x + w / 2, y + h / 2, z + 0.012, 4)


def _fringe(m, x0, x1, y, z, count, color):
    for k in range(count):
        x = x0 + (x1 - x0) * k / max(1, count - 1)
        drop = 0.035 + 0.02 * abs(sin(k * 1.9))
        m.tube([(x, y, z), (x + 0.008 * sin(k * 3.1), y - drop, z - 0.01)], [0.007, 0.003], color, 4)


def _fluff(m, cx, cy, z, rx, ry, color, count=14):
    for k in range(count):
        a = k * 2.39996
        r = 0.35 + 0.6 * ((k * 37) % 10) / 10
        m.ball((cx + rx * r * cos(a), cy + ry * r * sin(a), z + 0.012 * sin(k * 5)),
               0.045 + 0.014 * sin(k * 3.3), tint(color, 1 + 0.13 * sin(k * 7)), 6, 3)


def _wrinkles(m, cx, cy, z, w, h, color, count=5, vertical=True):
    """Wavy cloth folds: raised, irregular, catching the light unevenly."""
    for k in range(count):
        t = k / max(1, count - 1) - 0.5
        pts = []
        for j in range(5):
            u = j / 4 - 0.5
            wave = 0.014 * sin(k * 2.3 + j * 1.7)
            if vertical:
                pts.append((cx + t * w + wave, cy + u * h, z + 0.006 * sin(j * 2.1 + k)))
            else:
                pts.append((cx + u * w, cy + t * h + wave, z + 0.006 * sin(j * 2.1 + k)))
        m.tube(pts, 0.009 + 0.003 * abs(sin(k * 3.7)), tint(color, 0.82 + 0.14 * (k % 3) / 2), 4)


def _wear(m, spots, z):
    """Salt/sun/mud wear: flat irregular stains slightly above the surface."""
    for x, y, r, color in spots:
        m.ball((x, y, z), (r, r * (0.65 + 0.2 * abs(sin(x * 31))), 0.008), color, 7, 3)


def _double_stitch(m, x0, y0, x1, y1, z, count, color=FLAX):
    dx, dy = x1 - x0, y1 - y0
    length = max(0.001, (dx * dx + dy * dy) ** 0.5)
    nx, ny = -dy / length * 0.018, dx / length * 0.018
    _stitches(m, x0 + nx, y0 + ny, x1 + nx, y1 + ny, z, count, color)
    _stitches(m, x0 - nx, y0 - ny, x1 - nx, y1 - ny, z, count, color)


def _clothes_detail(m, kind, i, paint, edge):
    """Second refinement pass: folds, layers, thickness, wear, asymmetry."""
    if kind.startswith('top'):
        # Layered collar standing proud of the neck, uneven on purpose.
        for s in (-1, 1):
            m.tube([(s * 0.02, 0.34, 0.16), (s * 0.13, 0.3, 0.185), (s * 0.17, 0.18, 0.17)],
                   [0.028, 0.034, 0.02], tint(paint, 0.88), 5)
            # Shoulder seam + sleeve fold rings + elbow patch.
            _double_stitch(m, s * 0.13, 0.3, s * 0.26, 0.22, 0.168, 5)
            for k in range(4):
                t = 0.25 + 0.16 * k
                cx, cy = s * (0.176 + 0.217 * t), 0.246 - 0.317 * t
                m.tube([(cx - s * 0.07, cy + 0.05, 0.155), (cx, cy, 0.175), (cx + s * 0.07, cy - 0.05, 0.155)],
                       0.011, tint(paint, 0.8 + 0.08 * k), 4)
            _patch(m, s * 0.31, 0.02, 0.15, 0.1, 0.09, tint(paint, 1.18), s * 0.3)
            # Side vent slit with bartack stitches.
            m.tube([(s * 0.255, -0.36, 0.14), (s * 0.255, -0.24, 0.15)], 0.012, '2E2620', 4)
            _stitches(m, s * 0.235, -0.25, s * 0.275, -0.25, 0.16, 3)
        # Back yoke line, torso folds, double hem layer (material thickness).
        _double_stitch(m, -0.24, 0.2, 0.24, 0.23, 0.166, 11)
        _wrinkles(m, 0, -0.08, 0.162, 0.4, 0.5, paint, 6)
        m.box((0.008, -0.375, 0.1), (0.52, 0.07, 0.13), tint(paint, 0.9), 0.03, 0.015)
        _wear(m, [(-0.17, 0.12, 0.07, 'E4D6B8'), (0.19, -0.3, 0.055, '8A7355'),
                  (0.05, -0.16, 0.045, 'E4D6B8')], 0.163)
        if i == 1:  # pirate: epaulettes, cuff flaps, sash knot, extra braid
            for s in (-1, 1):
                m.box((s * 0.24, 0.27, 0.17), (0.16, 0.09, 0.03), 'CB8A38', 0.012, s * -0.35)
                for k in range(5):
                    m.tube([(s * (0.18 + 0.03 * k), 0.24, 0.17), (s * (0.19 + 0.03 * k), 0.17, 0.16)],
                           [0.008, 0.003], 'E3BC6F', 4)
                m.box((s * 0.4, -0.06, 0.14), (0.13, 0.16, 0.1), tint(paint, 1.12), 0.03, s * 0.5)
            m.ball((-0.2, -0.34, 0.16), 0.045, '7D3841', 7, 4)
            m.tube([(-0.2, -0.34, 0.15), (-0.26, -0.52, 0.12)], [0.03, 0.018], '7D3841', 5)
        elif i == 2:  # wool: denser locks on sleeves/hem, darned elbow
            _fluff(m, 0, -0.34, 0.15, 0.24, 0.05, 'C6A982', 12)
            for s in (-1, 1):
                _fluff(m, s * 0.38, -0.04, 0.14, 0.07, 0.09, 'B79B74', 8)
        elif i == 3:  # hide: raw-edge neckline, scar lines, sinew knots
            for k in range(9):
                a = -0.9 + k * 0.22
                m.tube([(0.13 * sin(a), 0.3 + 0.05 * cos(a), 0.17),
                        (0.16 * sin(a), 0.34 + 0.06 * cos(a), 0.15)], [0.012, 0.004], edge, 4)
            _wear(m, [(0.12, 0.18, 0.06, '5E3A22'), (-0.08, -0.28, 0.05, 'A9744A')], 0.163)
    elif kind.startswith('pants'):
        leg = 0.3 if i == 1 else 0.528
        for s in (-1, 1):
            # Pocket flap with stitching, knee folds + patch, rolled cuff layer.
            m.box((s * 0.17, 0.14, 0.15), (0.15, 0.1, 0.025), tint(paint, 0.92), 0.01, s * 0.06)
            _stitches(m, s * 0.11, 0.1, s * 0.23, 0.1, 0.168, 4)
            if i != 1:
                _wrinkles(m, s * 0.149, -0.08, 0.142, 0.16, 0.14, paint, 4, vertical=False)
                _patch(m, s * 0.15, -0.16, 0.142, 0.13, 0.12, tint(paint, 1.16), s * 0.12)
                m.box((s * 0.149, 0.2 - leg + 0.035, 0.075), (0.25, 0.075, 0.15),
                      tint(paint, 0.88), 0.035, s * 0.02)
                _double_stitch(m, s * 0.06, 0.2 - leg + 0.08, s * 0.24, 0.2 - leg + 0.08, 0.15, 5)
            # Crease line down each leg, slightly wandering.
            m.tube([(s * 0.149, 0.18, 0.145), (s * 0.14, -0.05, 0.148),
                    (s * 0.155, 0.22 - leg, 0.145)], 0.008, tint(paint, 0.78), 4)
        # Fly placket double stitch + belt loops over the rope waistband.
        _double_stitch(m, 0, 0.28, 0, 0.08, 0.152, 6)
        for x in (-0.2, -0.07, 0.16, 0.24):
            m.box((x, 0.3, 0.155), (0.045, 0.11, 0.03), tint(paint, 0.9), 0.01)
        _wear(m, [(-0.18, -0.26, 0.06, '7A6248'), (0.2, 0.05, 0.05, 'E4D6B8')], 0.146)
        if i == 1:  # loincloth: second flap layer, shell beads on the cord
            m.box((0.03, -0.06, 0.165), (0.18, 0.26, 0.02), 'A98F66', 0.015, -0.09)
            for k in range(5):
                m.ball((-0.16 + k * 0.08, 0.26, 0.175), 0.02, 'F2E4C8', 6, 4)
        elif i == 2:
            for s in (-1, 1):
                _fluff(m, s * 0.149, 0.24, 0.14, 0.11, 0.06, '9C6B45', 9)
        elif i == 3:
            _wrinkles(m, 0, -0.05, 0.148, 0.44, 0.42, paint, 7)
    elif kind.startswith('shoes'):
        for s in (-1, 1):
            x = s * 0.175
            # Layered sole with visible stitching + heel block (thickness).
            m.box((x, 0.01, 0.018), (0.3, 0.61, 0.035), tint(WOOD, 0.75), 0.03)
            _stitches(m, x - 0.12, -0.26, x - 0.12, 0.24, 0.075, 7, FLAX)
            _stitches(m, x + 0.12, -0.26, x + 0.12, 0.24, 0.075, 7, FLAX)
            m.box((x, 0.24, 0.05), (0.24, 0.13, 0.1), tint(WOOD, 0.85), 0.025)
            # Toe-cap seam arc + mud/salt wear on the toe.
            m.tube([(x - 0.12, -0.18, 0.17), (x, -0.23, 0.21), (x + 0.12, -0.18, 0.17)],
                   0.01, edge, 4)
            _wear(m, [(x - 0.05, -0.24, 0.055, '6B5138'), (x + 0.07, -0.12, 0.04, 'D8C49A')], 0.2)
            if i != 2:
                # Padded ankle collar roll + pull loop at the back.
                m.tube([(x - 0.12, 0.12, 0.33), (x, 0.02, 0.36), (x + 0.12, 0.12, 0.33),
                        (x, 0.22, 0.36), (x - 0.12, 0.12, 0.33)], 0.028, tint(paint, 1.12), 5)
                m.tube([(x, 0.25, 0.3), (x, 0.32, 0.4), (x, 0.25, 0.36)], 0.013, edge, 4)
                _wrinkles(m, x, 0.05, 0.24, 0.18, 0.2, paint, 4, vertical=False)
            else:  # straw: denser second weave layer + toe guard strands
                for k in range(6):
                    y = -0.22 + k * 0.085
                    m.tube([(x - 0.12, y + 0.03, 0.185), (x + 0.12, y - 0.01, 0.185)],
                           0.011, tint(paint, 0.78 + 0.09 * (k % 3)), 4)
                for k in range(5):
                    m.tube([(x - 0.09 + 0.045 * k, -0.28, 0.12), (x - 0.07 + 0.04 * k, -0.16, 0.19)],
                           0.012, tint(paint, 1.05), 4)
    else:
        # Brim underside layer + crown fold dents + band knot with tails.
        m.tube([(0, 0, 0.012), (0, 0, 0.03)], 0.44, tint(paint, 0.72), 16)
        for k in range(5):
            a = k * tau / 5 + 0.4
            m.tube([(0.2 * cos(a), 0.2 * sin(a), 0.16), (0.1 * cos(a + 0.3), 0.1 * sin(a + 0.3), 0.3)],
                   0.012, tint(paint, 0.8), 4)
        m.ball((0.27, -0.08, 0.15), 0.04, edge, 7, 4)
        m.tube([(0.27, -0.08, 0.14), (0.36, -0.2, 0.05)], [0.018, 0.008], edge, 4)
        m.tube([(0.27, -0.08, 0.14), (0.3, -0.24, 0.04)], [0.016, 0.007], edge, 4)
        _wear(m, [(0.3, 0.18, 0.09, tint(paint, 1.25)), (-0.34, -0.1, 0.07, tint(paint, 0.7))], 0.085)
        if i == 0:
            _double_stitch(m, -0.4, 0.12, 0.4, 0.12, 0.08, 12)
        elif i == 1:  # leaf: second smaller leaf layer + vine lashing
            for k in range(9):
                a = k * tau / 9 + 0.35
                leaf(m, radial(a) * 0.13 + UP * 0.16, a, 0.26, 0.13, 0.09, 0.04,
                     ['93AC58', '7A9A4A', '5E7F38'][k % 3])
            for k in range(8):
                a = k * tau / 8
                m.tube([radial(a) * 0.3 + UP * 0.1, radial(a + 0.4) * 0.28 + UP * 0.2], 0.01, ROPE, 4)
        elif i == 2:  # straw: crown weave rings + radial spokes
            for k in range(3):
                r = 0.25 - k * 0.045
                m.tube([radial(tau * j / 18) * r + UP * (0.18 + 0.055 * k) for j in range(19)],
                       0.011, tint(paint, 0.82 + 0.1 * k), 4)
            for k in range(12):
                a = k * tau / 12
                m.tube([radial(a) * 0.27 + UP * 0.13, radial(a) * 0.12 + UP * 0.32],
                       0.008, tint(paint, 0.9), 4)
        else:
            _fluff(m, 0, 0, 0.2, 0.24, 0.24, 'B79B74', 14)


def clothes(kind):
    """Handmade island clothing: laced hide, salvaged canvas, woven straw, fur.

    Variants: top 0 canvas shirt, 1 pirate coat, 2 wool jacket, 3 hide jacket;
    pants 0 cotton, 1 loincloth, 2 fur, 3 wool; shoes 0 hide, 1 cotton wrap,
    2 straw weave, 3 fur; hat 0 hide cap, 1 leaf hat, 2 straw hat, 3 fur cap.
    """
    m = Shape(11 + int(kind[-1]))
    i = int(kind[-1])
    paint = ['C9B18C', '5E3A2E', '8A6F52', '7A4A2A'][i]
    edge = EDGE[i]
    if kind.startswith('top'):
        if i == 1:  # pirate coat: longer, salvaged from the wreck
            paint = '5E3A2E'
        m.box((0, -0.02, 0.081), (0.53, 0.73, 0.152), paint, 0.047)
        for s in (-1, 1):
            m.tube([(s * 0.176, 0.246, 0.089), (s * 0.393, -0.071, 0.081)], [0.122, 0.086], paint)
            # Worn lapel / front edge with rolled seam
            m.tube([(s * 0.03, 0.3, 0.165), (s * 0.02, -0.05, 0.175), (s * 0.055, -0.36, 0.15)],
                   0.016, edge, 5)
            # Cuff binding rings
            for k in range(3):
                t = 0.82 + 0.07 * k
                cx, cy = s * (0.176 + 0.217 * t), 0.246 - 0.317 * t
                m.tube([(cx - s * 0.02, cy + 0.055, 0.15), (cx + s * 0.045, cy - 0.04, 0.15)],
                       0.014, edge if k != 1 else FLAX, 5)
            _stitches(m, s * 0.24, 0.32, s * 0.24, -0.34, 0.163, 9)
        m.ball((0, 0.3, 0.147), (0.109, 0.087, 0.031), '39342C')
        _fringe(m, -0.24, 0.24, -0.385, 0.12, 11, tint(paint, 0.85))
        if i == 0:  # canvas shirt: patches, rope lacing at the neck
            _patch(m, -0.14, -0.18, 0.165, 0.15, 0.13, 'A98F66', 0.1)
            _patch(m, 0.15, 0.08, 0.165, 0.11, 0.1, 'B7A37E', -0.15)
            for k in range(4):
                y = 0.26 - k * 0.07
                m.tube([(-0.045, y, 0.175), (0.045, y - 0.035, 0.175)], 0.008, ROPE, 4)
                m.tube([(0.045, y, 0.175), (-0.045, y - 0.035, 0.175)], 0.008, ROPE, 4)
        elif i == 1:  # pirate coat: gold trim, brass buttons, torn lining
            for s in (-1, 1):
                m.tube([(s * 0.1, 0.32, 0.17), (s * 0.26, 0.26, 0.165), (s * 0.32, 0.16, 0.155)],
                       0.02, 'CB8A38', 5)
                for k in range(4):
                    m.ball((s * 0.085, 0.14 - k * 0.13, 0.175), 0.024, 'E3BC6F', 7, 4)
            _patch(m, 0.16, -0.26, 0.16, 0.14, 0.12, '7D3841', 0.2)
        elif i == 2:  # wool jacket: fluffy hand-woven surface
            _fluff(m, 0, -0.02, 0.165, 0.22, 0.32, 'C6A982', 22)
            for s in (-1, 1):
                _fluff(m, s * 0.3, 0.08, 0.15, 0.09, 0.14, 'C6A982', 7)
            for k in range(3):  # wooden toggles
                y = 0.16 - k * 0.16
                m.tube([(-0.05, y, 0.185), (0.05, y, 0.185)], 0.016, WOOD, 5)
        else:  # hide jacket: laced seams, raw edges
            for s in (-1, 1):
                for k in range(7):
                    y = 0.28 - k * 0.1
                    m.tube([(s * 0.03, y, 0.175), (s * 0.1, y - 0.045, 0.175)], 0.009, FLAX, 4)
            _patch(m, -0.15, -0.22, 0.16, 0.16, 0.14, '96613A', -0.08)
            m.tube([(-0.26, -0.3, 0.14), (0, -0.38, 0.13), (0.26, -0.3, 0.14)], 0.02, edge, 5)
    elif kind.startswith('pants'):
        paint = ['C9B18C', 'B7A37E', '6E4A30', '8A6F52'][i]
        leg = 0.3 if i == 1 else 0.528  # loincloth is short
        m.box((0, 0.216, 0.077), (0.54, 0.24, 0.14), paint, 0.05)
        for s in (-1, 1):
            m.box((s * 0.149, 0.216 - 0.12 - leg / 2 + 0.12, 0.07), (0.237, leg, 0.135), paint, 0.045)
            _stitches(m, s * 0.245, 0.2, s * 0.245, 0.2 - leg + 0.06, 0.145, 8)
            _fringe(m, s * 0.149 - 0.1, s * 0.149 + 0.1, 0.2 - leg, 0.11, 6, tint(paint, 0.85))
        # Rope waistband with knot and hanging ends
        m.tube([(-0.28, 0.3, 0.15), (0, 0.33, 0.16), (0.28, 0.3, 0.15)], 0.022, ROPE, 6)
        m.ball((0.05, 0.3, 0.17), 0.035, ROPE, 7, 4)
        m.tube([(0.05, 0.3, 0.16), (0.09, 0.12, 0.15)], [0.014, 0.008], ROPE, 5)
        m.tube([(0.05, 0.3, 0.16), (0.0, 0.14, 0.15)], [0.014, 0.008], ROPE, 5)
        if i == 0:
            _patch(m, -0.15, -0.12, 0.145, 0.14, 0.15, 'A98F66', 0.08)
            _patch(m, 0.16, 0.02, 0.145, 0.11, 0.11, 'B7A37E', -0.12)
        elif i == 1:  # front flap of salvaged canvas
            m.box((0, -0.02, 0.15), (0.24, 0.34, 0.03), 'C9B18C', 0.02, 0.05)
            _stitches(m, -0.1, 0.12, 0.1, 0.12, 0.17, 5)
            _fringe(m, -0.1, 0.1, -0.19, 0.15, 7, 'A98F66')
        elif i == 2:
            for s in (-1, 1):
                _fluff(m, s * 0.149, -0.1, 0.145, 0.1, 0.24, '9C6B45', 16)
        else:  # wool: woven bands
            for k in range(6):
                y = 0.12 - k * 0.085
                m.tube([(-0.26, y, 0.145), (0.26, y + 0.012 * sin(k * 2), 0.145)],
                       0.012, tint(paint, 0.8 if k % 2 else 1.15), 5)
    elif kind.startswith('shoes'):
        paint = ['7A4A2A', 'C9B18C', 'C2A15C', '6E4A30'][i]
        for s in (-1, 1):
            x = s * 0.175
            m.box((x, 0, 0.047), (0.288, 0.59, 0.09), WOOD if i != 2 else 'A98F66', 0.042)
            m.ball((x, -0.09, 0.14), (0.142, 0.201, 0.106), paint)
            if i != 2:
                m.tube([(x, 0.119, 0.078), (x, 0.119, 0.331)], 0.133, paint)
                m.tube([(x, 0.119, 0.33), (x, 0.119, 0.338)], 0.092, DARK)
            if i == 0:  # hide: criss-cross lacing up the front
                for k in range(5):
                    y, z = -0.2 + k * 0.09, 0.2 + k * 0.028
                    m.tube([(x - 0.09, y, z), (x + 0.09, y + 0.05, z)], 0.01, FLAX, 4)
                    m.tube([(x + 0.09, y, z), (x - 0.09, y + 0.05, z)], 0.01, FLAX, 4)
                m.tube([(x - 0.14, 0.3, 0.3), (x + 0.14, 0.3, 0.3)], 0.016, edge, 5)
            elif i == 1:  # cotton wrap bands
                for k in range(4):
                    z = 0.14 + k * 0.055
                    m.tube([(x - 0.13, 0.05 + k * 0.03, z), (x + 0.13, 0.1 + k * 0.03, z)],
                           0.02, tint(paint, 0.88 if k % 2 else 1.08), 5)
                _stitches(m, x - 0.08, -0.24, x + 0.08, -0.24, 0.2, 4)
            elif i == 2:  # straw weave: crossed grass strands, no boot shaft
                for k in range(7):
                    y = -0.24 + k * 0.08
                    m.tube([(x - 0.13, y, 0.16 + 0.03 * sin(k)), (x + 0.13, y + 0.04, 0.16)],
                           0.016, tint(paint, 0.85 + 0.1 * (k % 3)), 5)
                    m.tube([(x - 0.1 + 0.03 * k, -0.26, 0.15), (x - 0.06 + 0.03 * k, 0.22, 0.17)],
                           0.011, tint(paint, 1.1 - 0.07 * (k % 3)), 4)
                m.tube([(x - 0.12, 0.24, 0.14), (x, 0.3, 0.2), (x + 0.12, 0.24, 0.14)], 0.018, ROPE, 5)
            else:  # fur: fluffy cuff and toe
                _fluff(m, x, 0.12, 0.32, 0.11, 0.11, 'C6A982', 10)
                _fluff(m, x, -0.16, 0.2, 0.1, 0.1, '9C6B45', 7)
                m.tube([(x - 0.14, 0.02, 0.24), (x + 0.14, 0.02, 0.24)], 0.015, ROPE, 5)
    else:
        paint = ['7A4A2A', '7A9A4A', 'C2A15C', '6E4A30'][i]
        m.tube([(0, 0, 0.02), (0, 0, 0.073)], 0.452, paint, 16)
        m.tube([(0, 0, 0.07), (0, 0, 0.12), (0, 0, 0.34)], [0.27, 0.272, 0.215], [WOOD, paint], 14)
        if i == 0:  # hide cap: stitched panels, bone button
            for k in range(6):
                a = k * tau / 6
                m.tube([(0.26 * cos(a), 0.26 * sin(a), 0.1), (0.05 * cos(a), 0.05 * sin(a), 0.35)],
                       0.01, FLAX, 4)
            m.ball((0, 0, 0.36), 0.04, 'E8DCC0', 7, 4)
            m.tube([(-0.45, 0, 0.06), (0.45, 0, 0.06)], 0.014, edge, 5)
        elif i == 1:  # leaf hat: overlapping leaves on the brim
            for k in range(12):
                a = k * tau / 12
                leaf(m, radial(a) * 0.2 + UP * 0.09, a, 0.34, 0.16, 0.1, 0.03,
                     ['7A9A4A', '5E7F38', '93AC58'][k % 3])
            m.tube([(0, 0, 0.13), (0, 0, 0.16)], 0.285, ROPE, 14)
        elif i == 2:  # straw hat: woven rings, frayed brim
            for k in range(4):
                r = 0.44 - k * 0.055
                m.tube([radial(tau * j / 20) * r + UP * (0.075 + 0.012 * k) for j in range(21)],
                       0.013, tint(paint, 0.85 + 0.1 * k), 5)
            for k in range(16):
                a = k * tau / 16
                p0 = radial(a) * 0.44 + UP * 0.07
                p1 = radial(a + 0.05 * sin(k * 3)) * (0.5 + 0.03 * sin(k * 7)) + UP * 0.055
                m.tube([p0, p1], [0.009, 0.003], tint(paint, 0.9), 4)
            m.tube([(0, 0, 0.14), (0, 0, 0.18)], 0.28, '8A5A2B', 14)
        else:  # fur cap: ear flaps, fluffy crown, bone toggle
            _fluff(m, 0, 0, 0.3, 0.18, 0.18, 'C6A982', 16)
            for s in (-1, 1):
                m.box((s * 0.3, 0, 0.12), (0.16, 0.3, 0.24), paint, 0.05)
                _fluff(m, s * 0.32, 0, 0.16, 0.07, 0.13, '9C6B45', 7)
                m.tube([(s * 0.3, -0.16, 0.05), (s * 0.34, -0.24, -0.02)], [0.012, 0.006], ROPE, 4)
            m.ball((0, -0.27, 0.18), 0.035, 'E8DCC0', 7, 4)
    _clothes_detail(m, kind, i, paint, edge)
    return m

def supplies(kind):
    m = Shape(7)
    if kind == 'fur':
        for i in range(2):
            m.box((0, 0, 0.079 + i * 0.147), (0.87, 0.64, 0.149), ['603F2F', '915C39'][i], 0.061)
        m.tube([(-0.421, 0.19, 0.32), (0.421, 0.19, 0.32)], 0.143, 'AE7950', 12)
        for i in range(16):
            x = -0.397 + i * 0.052
            m.tube(
                [(x, -0.21, 0.29), (x, -0.36, 0.25 + 0.031 * sin(i))],
                [0.053, 0.009],
                tint('C89262', 1 + 0.16 * sin(i)),
                5,
            )
        # Stitched patch and pale guard hairs on the folded pelt.
        m.box((-0.18, 0.02, 0.375), (0.34, 0.3, 0.025), '7A4A2E', 0.03)
        for j in range(6):
            x = -0.32 + j * 0.055
            m.tube([(x, -0.14, 0.395), (x + 0.03, -0.08, 0.395)], 0.009, CREAM, 4)
            m.tube([(x, 0.14, 0.395), (x + 0.03, 0.08, 0.395)], 0.009, CREAM, 4)
    elif kind in ('sail', 'fabric'):
        paint = 'F8E2AC' if kind == 'sail' else 'D9C49A'
        for i in range(3):
            m.box((0.012 * sin(i * 2.1), 0.01 * i, 0.064 + 0.109 * i),
                  (0.88, 0.636, 0.12), tint(paint, 1 - 0.092 * (i % 2)), 0.051, 0.02 * (i - 1))
        for y in (-0.196, 0.196):
            m.box((0, y, 0.346), (0.87, 0.026, 0.021), ROPE)
        if kind == 'fabric':  # hand-woven: weft bands, stitched hem, loose threads
            for k in range(7):
                y = -0.27 + k * 0.09
                m.tube([(-0.42, y, 0.352), (0.42, y + 0.01 * sin(k * 2), 0.352)],
                       0.011, tint(paint, 0.82 if k % 2 else 1.12), 5)
            _stitches(m, -0.4, 0.28, 0.4, 0.28, 0.356, 12, '8A6F52')
            _patch(m, 0.24, -0.14, 0.35, 0.18, 0.15, 'B7A37E', 0.14)
            _fringe(m, -0.42, -0.2, -0.32, 0.33, 6, 'C9B18C')
            for k in range(9):  # warp threads over the weft, fold ridge, stains
                x = -0.38 + k * 0.095
                m.tube([(x, -0.3, 0.354), (x + 0.012 * sin(k * 2), 0.3, 0.354)],
                       0.007, tint(paint, 0.9 if k % 2 else 1.06), 4)
            m.tube([(-0.42, 0.02, 0.36), (0, 0.05, 0.375), (0.42, 0.0, 0.36)], 0.02, tint(paint, 0.94), 5)
            _wear(m, [(-0.28, 0.18, 0.08, 'C4A878'), (0.32, 0.22, 0.06, 'EFE0BC')], 0.358)
            _fringe(m, 0.18, 0.42, -0.32, 0.33, 7, 'B7A37E')
        m.box((-0.22, 0.05, 0.36), (0.24, 0.2, 0.018), tint(paint, 0.82), 0.01)
        for j in range(6):
            x = -0.32 + j * 0.04
            m.tube([(x, -0.06, 0.375), (x + 0.02, -0.03, 0.375)], 0.008, ROPE, 4)
            m.tube([(x, 0.16, 0.375), (x + 0.02, 0.13, 0.375)], 0.008, ROPE, 4)
    elif kind == 'hide':
        for j in range(16):

            def hidePoint(k):
                return radial(k * tau / 16) * (0.48 if k % 2 else 0.35) + UP * 0.043

            m.patch([(0, 0, 0.117), hidePoint(j), hidePoint(j + 1)], tint('BD8555', 0.92 + 0.05 * (j % 3)))
        for x, y, r in [(-0.16, 0.1, 0.11), (0.18, -0.08, 0.09), (0.02, 0.22, 0.07)]:
            m.ball((x, y, 0.125), (r, r * 0.8, 0.018), '9A6A42', 7, 4)
        for j in range(12):
            a = tau * j / 12
            m.tube([radial(a) * 0.3 + UP * 0.13, radial(a + 0.18) * 0.34 + UP * 0.13], 0.012, CREAM, 4)
    elif kind == 'planks':
        for i in range(2):
            m.box((0, 0, 0.073 + i * 0.145), (1.2, 0.41, 0.136), [WOOD, DECK][i], 0.014, 0.11 * i)
            for y in (-0.12, 0, 0.12):
                m.tube([(-0.55, y, 0.145 + i * 0.145), (0.55, y + 0.02, 0.145 + i * 0.145)], 0.009, tint(WOOD, 0.7), 4)
            for x in (-0.5, 0.5):
                m.ball((x, 0.14, 0.15 + i * 0.145), 0.02, STEEL, 6, 3)
    elif kind in ('stick', 'hatchet', 'pole'):
        m.tube([(-0.62, 0, 0.074), (-0.2, 0.02, 0.08), (0.25, -0.015, 0.082), (0.6, 0, 0.084)], [0.067, 0.058, 0.05, 0.041], WOOD, 8, 0.12)
        for x in (-0.42, -0.05, 0.34):
            m.ball((x, 0.045, 0.11), 0.032, tint(WOOD, 0.72), 6, 4)
        m.tube([(-0.1, 0, 0.09), (-0.02, 0.16, 0.14)], [0.03, 0.012], WOOD, 6)
        if kind == 'hatchet':
            m.ball((0.432, -0.059, 0.103), (0.185, 0.218, 0.103), '778080', 7, 4)
            m.tube([(0.56, -0.24, 0.1), (0.62, -0.05, 0.1), (0.56, 0.14, 0.1)], [0.035, 0.02, 0.035], STEEL, 5)
            for x in (0.334, 0.38, 0.426, 0.472):
                m.tube([(x, -0.151, 0.04), (x + 0.037, 0, 0.232), (x, 0.136, 0.04)], 0.022, ROPE, 5)
        if kind == 'pole':  # fishing rod: wrapped grip, guides, reel, line, bone hook
            for k in range(5):
                x = -0.58 + k * 0.055
                m.tube([(x, -0.055, 0.075), (x + 0.03, 0.055, 0.09)], 0.016, ROPE, 5)
            for x in (-0.25, 0.05, 0.32, 0.52):
                m.tube([(x, 0, 0.1), (x + 0.02, 0, 0.19)], 0.009, STEEL, 4)
                m.tube([(x + 0.02, -0.035, 0.19), (x + 0.02, 0.035, 0.19)], 0.008, STEEL, 4)
            m.ball((-0.38, -0.09, 0.1), (0.07, 0.05, 0.07), WOOD, 8, 5)
            m.tube([(-0.38, -0.14, 0.1), (-0.3, -0.2, 0.08)], 0.012, DARK, 4)
            m.ball((-0.29, -0.21, 0.08), 0.025, WOOD, 6, 4)
            m.tube([(-0.38, -0.05, 0.17), (-0.23, 0, 0.19), (0.07, 0, 0.19),
                    (0.34, 0, 0.19), (0.54, 0, 0.19), (0.62, -0.3, 0.1), (0.5, -0.52, 0.05)],
                   0.006, CREAM, 4)
            m.tube([(0.5, -0.52, 0.05), (0.44, -0.6, 0.04), (0.38, -0.55, 0.05)], 0.011, 'E8DCC0', 4)
            m.ball((0.52, -0.46, 0.06), 0.028, 'C0392B', 6, 4)
            for x in (-0.45, -0.12, 0.18, 0.42):  # bark rings + worn grip shine
                m.tube([(x, -0.05, 0.045), (x + 0.02, 0, 0.13), (x, 0.05, 0.045)], 0.012, tint(WOOD, 0.7), 4)
            for k in range(3):  # feather lure beside the hook
                m.patch([(0.46, -0.5, 0.05), (0.56, -0.56 - 0.03 * k, 0.07), (0.44, -0.58 - 0.02 * k, 0.05)],
                        ['E8DCC0', 'C0392B', '7A9A4A'][k])
            m.tube([(0.54, 0, 0.19), (0.66, -0.18, 0.14), (0.62, -0.3, 0.1)], 0.005, CREAM, 4)
    elif kind == 'bow':
        m.tube(
            [(0.42 * cos(i * pi / 12), 0.69 * sin(i * pi / 12) - 0.29, 0.061) for i in range(13)], 0.042, WOOD
        )
        m.tube([(-0.42, -0.29, 0.061), (0.42, -0.29, 0.061)], 0.011, CREAM, 4)
        for s in (-1, 1):  # horn tips and a cord-wrapped grip
            m.ball((s * 0.42, -0.29, 0.061), 0.055, 'E8D9B0', 7, 4)
        for j in range(5):
            y = 0.3 + j * 0.045
            m.tube([(-0.055, y, 0.105), (0.055, y + 0.02, 0.105)], 0.016, ROPE, 5)
    elif kind == 'quiver':  # arrows: stone heads, sinew binding, feather fletching
        for n, x in enumerate((-0.14, 0, 0.14)):
            lean = 0.02 * (n - 1)
            m.tube([(x, -0.42, 0.051), (x + lean, 0.47, 0.051)], [0.028, 0.02], WOOD, 6)
            m.patch([(x + lean - 0.06, 0.34, 0.052), (x + lean + 0.06, 0.34, 0.052),
                     (x + lean, 0.52, 0.052)], '778080')
            for k in range(3):  # binding wraps below the head
                y = 0.26 + k * 0.035
                m.tube([(x + lean - 0.035, y, 0.06), (x + lean + 0.035, y + 0.02, 0.06)], 0.01, ROPE, 4)
            for sgn in (-1, 1):  # split feather vanes
                for k in range(4):
                    y = -0.4 + k * 0.055
                    m.patch([(x, y, 0.052), (x + sgn * 0.085, y + 0.05, 0.07), (x, y + 0.11, 0.052)],
                            ['E8DCC0', 'B7A37E', '8A6F52'][k % 3])
            m.tube([(x - 0.03, -0.2, 0.06), (x + 0.03, -0.17, 0.06)], 0.009, '7D3841', 4)
            m.tube([(x - 0.012, -0.38, 0.075), (x + lean - 0.012, 0.3, 0.075)], 0.006, tint(WOOD, 0.68), 4)
            m.tube([(x + lean - 0.055, 0.35, 0.06), (x + lean, 0.51, 0.06), (x + lean + 0.055, 0.35, 0.06)],
                   0.008, 'A8B0B0', 4)
            for sgn in (-1, 1):
                for k in range(5):
                    y = -0.38 + k * 0.045
                    m.tube([(x, y, 0.065), (x + sgn * 0.07, y + 0.055, 0.075)], 0.005, '6E5A44', 4)
    elif kind == 'net':
        m.tube([(0, -0.783, 0.107), (0, -0.172, 0.22)], 0.047, WOOD)
        m.tube([radial(tau * i / 18) * 0.362 + UP * 0.216 for i in range(19)], 0.032, DECK, 6)
        for i in range(9):  # cork floats and knotted rim
            a = tau * i / 9
            m.ball(radial(a) * 0.362 + UP * 0.24, 0.045, 'D9B380', 6, 4)
        for j in range(-4, 5):
            x = j * 0.071
            y = (0.36**2 - x * x) ** 0.5
            for a in (0, pi / 2):
                p = radial(a) * x
                v = radial(a + pi / 2) * y
                m.tube(
                    [p - v + UP * 0.21, p + UP * (0.024 + abs(x) * 0.5), p + v + UP * 0.21], 0.011, ROPE, 4
                )
    elif kind == 'rope':
        m.tube(
            [radial(i * 0.42) * (0.3 + 0.021 * sin(i)) + UP * (0.045 + 0.0043 * i) for i in range(64)],
            0.046,
            DECK,
            6,
            0.18,
        )
        # Twisted strand ridges and a whipped loose end.
        m.tube(
            [radial(i * 0.42 + 0.5) * (0.335 + 0.021 * sin(i)) + UP * (0.075 + 0.0043 * i) for i in range(64)],
            0.016,
            tint(DECK, 0.72),
            5,
        )
        m.tube([(0.3, 0.1, 0.34), (0.52, 0.28, 0.16), (0.62, 0.2, 0.05)], [0.042, 0.038, 0.02], DECK, 6)
        for j in range(3):
            m.tube([(0.55 + j * 0.03, 0.24 - j * 0.015, 0.12), (0.58 + j * 0.03, 0.2 - j * 0.015, 0.08)], 0.05, DARK, 6)
    elif kind in ('cottonYarn', 'woolYarn', 'wool'):
        paint = {'cottonYarn': 'F4E4C1', 'woolYarn': 'C6A48B', 'wool': 'DBB78F'}[kind]
        m.ball((0, 0, 0.243), (0.296, 0.32, 0.239), paint)
        if kind == 'wool':  # raw fleece: dense uneven locks, dirty tips
            for i in range(26):
                a = i * 2.39996
                r = 0.1 + 0.16 * ((i * 37) % 10) / 10
                m.ball((r * cos(a), r * sin(a), 0.3 + 0.14 * sin(i * 1.7)),
                       0.11 + 0.035 * sin(i * 3.1), tint(paint, 0.92 + 0.12 * sin(i * 7)), 7, 4)
            for i in range(10):
                a = i * tau / 10
                p0 = radial(a) * 0.26 + UP * 0.22
                m.tube([p0, radial(a + 0.15) * 0.34 + UP * 0.1], [0.03, 0.012], tint(paint, 0.85), 5)
            for i in range(18):  # second lock layer, dirty tips, caught straw
                a = i * 2.39996 + 1.1
                r = 0.06 + 0.2 * ((i * 53) % 10) / 10
                m.ball((r * cos(a), r * sin(a), 0.36 + 0.12 * cos(i * 1.3)),
                       0.085 + 0.03 * cos(i * 2.7), tint(paint, 0.86 + 0.16 * cos(i * 5)), 7, 4)
            for i in range(7):
                a = i * tau / 7 + 0.5
                p0 = radial(a) * 0.18 + UP * 0.42
                m.tube([p0, radial(a + 0.3) * 0.3 + UP * 0.3], [0.008, 0.003], 'C1862F', 4)
            return m
        # Wound ball: crossing strands in three directions + loose end
        for i in range(9):
            y = (i - 4) * 0.06
            m.tube([(-0.22, y + 0.05, 0.35), (0, y, 0.5 - y * y), (0.22, y - 0.043, 0.35)],
                   0.02, tint(paint, 0.84 + 0.05 * (i % 2)), 5)
        for i in range(7):
            x = (i - 3) * 0.07
            m.tube([(x - 0.04, -0.24, 0.35), (x, 0, 0.5 - x * x), (x + 0.04, 0.24, 0.35)],
                   0.017, tint(paint, 0.92), 5)
        for i in range(6):
            a = i * tau / 6 + 0.4
            m.tube([radial(a) * 0.27 + UP * 0.18, radial(a + 1.2) * 0.2 + UP * 0.42,
                    radial(a + 2.4) * 0.27 + UP * 0.18], 0.015, tint(paint, 0.78), 5)
        m.tube([(0.2, -0.15, 0.3), (0.42, -0.3, 0.12), (0.55, -0.22, 0.04), (0.48, -0.05, 0.03)],
               [0.016, 0.013, 0.01, 0.006], tint(paint, 0.9), 5)
        for i in range(8):  # diagonal winding + fuzzy halo strands
            a = i * tau / 8 + 0.25
            m.tube([radial(a) * 0.29 + UP * 0.14, radial(a + 0.9) * 0.24 + UP * 0.4,
                    radial(a + 1.8) * 0.29 + UP * 0.14], 0.012, tint(paint, 0.86 + 0.06 * (i % 2)), 4)
            m.tube([radial(a + 0.4) * 0.3 + UP * 0.3, radial(a + 0.55) * 0.36 + UP * 0.36],
                   [0.007, 0.002], tint(paint, 1.08), 4)
        m.ball((0.48, -0.05, 0.04), 0.03, tint(paint, 0.95), 6, 4)
    elif kind == 'pebbles':
        for x, y, r in [(0, 0.12, 0.246), (-0.223, -0.135, 0.145), (0.197, -0.129, 0.134)]:
            m.ball((x, y, r * 0.76), (r, r * 0.9, r * 0.81), ['BBC0BC', '9AA39B', 'C9BFA8'][(int(r * 100) % 3)], 8, 5, wobble=0.16)
    elif kind == 'dryGrass':
        for i in range(36):
            a = i * 2.4
            leaf(
                m,
                radial(a) * 0.09,
                a,
                m.rng.uniform(0.18, 0.37),
                m.rng.uniform(0.08, 0.423),
                0.152,
                0.022,
                ['C1862F', 'DEB64F', 'F4CB71'][i % 3],
            )
            if i % 4 == 0:
                m.ball(radial(a) * 0.22 + UP * 0.42, (0.035, 0.035, 0.09), 'E8C86B', 6, 4)

    if kind == 'fur':
        for i in range(22):  # guard-hair rows over the whole pelt
            x = -0.38 + (i % 11) * 0.076
            y = -0.18 + (i // 11) * 0.34
            m.tube([(x, y, 0.39), (x + 0.03 * sin(i), y - 0.13, 0.35)], [0.032, 0.006], tint('C89262', 1 + 0.14 * sin(i * 2)), 4)
        m.tube([(0.42, 0.24, 0.3), (0.62, 0.4, 0.22), (0.72, 0.34, 0.14)], [0.075, 0.055, 0.02], '7A4A2E', 7)  # tail
        for x in (-0.34, 0.34):
            m.ball((x, -0.36, 0.3), (0.09, 0.11, 0.06), '603F2F', 7, 4)  # paw ends
            for j in range(3):
                m.tube([(x - 0.04 + j * 0.04, -0.45, 0.3), (x - 0.05 + j * 0.04, -0.54, 0.26)], [0.014, 0.003], CREAM, 4)
        _stitches(m, -0.4, -0.28, 0.4, -0.28, 0.395, 11, 'E8DCC0')
    elif kind == 'bow':
        for i in range(12):  # laminated limb bands and served string centre
            a = i * pi / 12
            x, y = 0.42 * cos(a), 0.69 * sin(a) - 0.29
            m.ball((x, y, 0.085), 0.032, tint(WOOD, 0.78 + 0.1 * (i % 3)), 5, 3)
        for j in range(7):
            x = -0.09 + j * 0.03
            m.tube([(x, -0.315, 0.075), (x, -0.265, 0.075)], 0.017, '7D3841', 5)
        m.tube([(0.02, 0.36, 0.09), (0.16, 0.42, 0.09)], 0.016, 'E8D9B0', 4)  # arrow rest
        for s in (-1, 1):
            m.tube([(s * 0.42, -0.29, 0.061), (s * 0.47, -0.2, 0.07)], [0.03, 0.008], 'E8D9B0', 5)
    elif kind == 'net':
        for j in range(-4, 5):  # knots at mesh crossings and lead sinkers
            for k in range(-4, 5):
                x, y = j * 0.071, k * 0.071
                if x * x + y * y < 0.11:
                    m.ball((x, y, 0.1 + 0.35 * (x * x + y * y)), 0.018, tint(ROPE, 0.8), 5, 3)
        for i in range(9):
            a = tau * i / 9 + 0.35
            m.ball(radial(a) * 0.362 + UP * 0.17, 0.032, '5A6068', 6, 4)
        m.ball((0.08, 0.05, 0.16), (0.16, 0.07, 0.06), '7A9AB0', 8, 5)  # caught fish
        m.patch([(0.22, 0.05, 0.16), (0.32, 0.12, 0.18), (0.32, -0.02, 0.18)], '5A7A94')
        m.ball((0.0, 0.05, 0.2), 0.022, DARK, 5, 3)
        for j in range(4):
            m.tube([(-0.05, -0.62 + j * 0.07, 0.16), (0.05, -0.58 + j * 0.07, 0.18)], 0.018, ROPE, 4)
    elif kind == 'rope':
        m.tube([radial(i * 0.42 + 1.05) * (0.328 + 0.021 * sin(i)) + UP * (0.06 + 0.0043 * i) for i in range(64)], 0.014, tint(DECK, 1.18), 5)
        m.ball((0.34, -0.18, 0.3), 0.075, tint(DECK, 0.88), 7, 5)  # knot
        for j in range(6):  # frayed fibres at the loose end
            m.tube([(0.62, 0.2, 0.05), (0.72 + 0.03 * sin(j * 2), 0.14 + j * 0.025, 0.03)], [0.012, 0.003], tint(DECK, 1.15), 4)
        for j in range(8):
            a = tau * j / 8
            m.ball(radial(a) * 0.34 + UP * (0.12 + 0.03 * j), 0.024, tint(DECK, 0.7), 5, 3)
    elif kind not in SUPPLIES.split():
        raise ValueError(kind)
        # round 2 detail for IDs 0-59 supplies
    if kind == 'hide':
        for i in range(14):  # fur tufts + scar lines on the pelt
            a = i * 2.4
            m.tube([radial(a) * 0.26 + UP * 0.13, radial(a + 0.25) * 0.36 + UP * 0.16],
                   [0.035, 0.006], tint('BD8555', 1.25 if i % 2 else 0.82), 4)
        for j in range(3):
            m.tube([(-0.2 + j * 0.14, -0.12, 0.135), (-0.08 + j * 0.14, 0.14, 0.135)], 0.011, '7A4A2A', 4)
    elif kind == 'sail':
        for j in range(6):  # weave bands, salt stains, rope grommets
            y = -0.25 + j * 0.1
            m.tube([(-0.42, y, 0.352), (0.42, y + 0.012 * sin(j * 2), 0.352)], 0.01,
                   tint('F8E2AC', 0.86 if j % 2 else 1.08), 4)
            m.ball((-0.3 + j * 0.12, 0.18 - j * 0.05, 0.35), (0.07, 0.05, 0.012), 'D9C49A', 6, 4)
        for x in (-0.38, 0.38):
            for y in (-0.26, 0.26):
                m.tube([(x, y, 0.35), (x, y, 0.365)], 0.035, '8A6F52', 8)
    elif kind == 'planks':
        for i in range(2):
            for j in range(6):  # grain streaks, knots, splintered ends
                y = -0.16 + j * 0.065
                m.tube([(-0.52, y, 0.15 + i * 0.145), (0.52, y + 0.015 * sin(j), 0.15 + i * 0.145)],
                       0.007, tint(WOOD, 0.78 + j % 3 * 0.12), 4)
            m.ball((-0.3 + i * 0.5, 0.08, 0.155 + i * 0.145), (0.045, 0.04, 0.015), '6E3F22', 6, 4)
            m.tube([(0.6, -0.1 + i * 0.15, 0.1 + i * 0.145), (0.74, -0.12 + i * 0.15, 0.12 + i * 0.145)],
                   [0.03, 0.004], DECK, 5)
    elif kind in ('stick', 'hatchet', 'pole'):
        for j in range(9):  # bark ridges along the shaft
            x = -0.55 + j * 0.14
            m.tube([(x, -0.045, 0.1), (x + 0.09, 0.045, 0.115)], 0.011, tint(WOOD, 0.75 + j % 3 * 0.14), 4)
        if kind == 'hatchet':  # chipped stone edge + lashing rows
            for j in range(5):
                m.ball((0.58, -0.18 + j * 0.09, 0.1), 0.026, tint(STEEL, 0.85 + j % 2 * 0.2), 5, 3)
            for j in range(3):
                m.tube([(0.3, -0.09, 0.05 + j * 0.07), (0.52, 0.09, 0.05 + j * 0.07)], 0.016, ROPE, 4)
        if kind == 'pole':  # cork grip bands + spare hooks
            for j in range(4):
                x = -0.6 + j * 0.07
                m.tube([(x, -0.06, 0.08), (x + 0.035, 0.06, 0.095)], 0.02, 'C9A86B', 4)
            for j in range(2):
                m.tube([(0.42 + j * 0.08, -0.44, 0.05), (0.38 + j * 0.08, -0.52, 0.04)], 0.009, 'E8DCC0', 4)
    elif kind == 'quiver':
        for n, x in enumerate((-0.14, 0, 0.14)):  # shaft grain + painted bands
            m.tube([(x - 0.015, -0.35, 0.065), (x - 0.015, 0.3, 0.065)], 0.007, tint(WOOD, 0.72), 4)
            m.tube([(x - 0.032, 0.05, 0.062), (x + 0.032, 0.08, 0.062)], 0.012,
                   ['B03E24', 'E8B62A', '458F81'][n], 4)
    elif kind == 'pebbles':
        for i in range(12):  # grit, quartz veins, wet sheen spots
            a = i * 2.4
            m.ball(radial(a) * 0.3 + UP * 0.08, (0.07, 0.06, 0.05),
                   ['BBC0BC', '9AA39B', 'C9BFA8', '8A94A0'][i % 4], 6, 4, wobble=0.18)
            m.tube([radial(a) * 0.12 + UP * 0.3, radial(a + 0.6) * 0.2 + UP * 0.24], 0.01, 'EFE8D8', 4)
    elif kind == 'dryGrass':
        for i in range(18):  # seed heads + curled dry blades
            a = i * 2.4
            p = radial(a) * 0.2
            m.tube([p + UP * 0.3, p + radial(a) * 0.14 + UP * 0.48], [0.016, 0.004],
                   ['DEB64F', 'C1862F'][i % 2], 4)
            m.ball(p + radial(a) * 0.15 + UP * 0.5, (0.03, 0.03, 0.07), 'E8C86B', 5, 3)
    return m
