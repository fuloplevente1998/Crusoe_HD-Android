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
    else:
        raise ValueError(kind)
    return m
