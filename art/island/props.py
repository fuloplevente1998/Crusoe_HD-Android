"""Maritime landmarks, tools and the small finds on the beach."""

from math import tau, cos, sin
from mesh import Shape, UP, tint
from flora import leaf, radial

WOOD = '93522F'
DECK = 'CE864A'
DARK = '4C302C'
BRASS = 'FBB542'
STEEL = 'A9D0D0'
CREAM = 'FFEEBB'
ROPE = 'DCAA67'


def pennant(m, x, height):
    m.tube([(x, 0, 0), (x, 0, height)], [0.078, 0.045], WOOD)
    m.ball((x, 0, height), 0.088, BRASS)
    for i in range(6):

        def edge(j, lower):
            return (
                x + j * 0.22,
                0.104 * sin(j * 1.35),
                height - 0.077 - 0.085 * sin(j * 0.81) - lower * (0.76 - 0.104 * j),
            )

        m.patch([edge(i, 0), edge(i, 1), edge(i + 1, 1), edge(i + 1, 0)], 'EB4027')


def nautical(kind):
    m = Shape()
    if kind == 'bridge':
        for j in range(8):
            m.box((j * 0.32 - 1.12, 0, 0.048), (0.297, 1.98, 0.17), tint(DECK, 0.92 + j % 3 * 0.08), 0.025)
        for s in (-1, 1):
            m.tube([(0, s * 0.947, -0.63), (0, s * 0.947, 1.01)], 0.087, DARK)
            m.tube([(-1.28, s * 0.947, 0.657), (0, s * 0.947, 0.834), (1.28, s * 0.947, 0.657)], 0.033, ROPE)
            for i in range(3):
                m.tube([(0, s * 0.947, 0.75 + 0.055 * i), (0, s * 0.947, 0.792 + 0.055 * i)], 0.099, ROPE)
    if kind == 'flag':
        pennant(m, 0, 3.54)
        for i in range(6):
            m.ball(radial(i) * 0.27, (0.243, 0.244, 0.25), '63707A', 6, 4)
    if kind == 'wreck':
        for i in range(11):
            a = (i - 5) / 5
            width = 1.52 - 0.93 * a * a
            x = a * 3.1
            floor = 0.16 + 0.56 * a * a
            m.box((x, 0, floor), (0.621, width * 2, 0.24), DECK)
            for s in (-1, 1):
                m.tube(
                    [(x, s * width, floor - 0.46), (x, s * width * 1.13, floor + 0.78)], [0.139, 0.098], DARK, 5
                )
                for j in range(4 if i < 4 or i > 7 else 2):
                    m.box(
                        (x, s * (width + 0.04 * j), floor - 0.39 + 0.245 * j),
                        (0.7, 0.19, 0.219),
                        tint(WOOD, 1 + 0.11 * j),
                        0.025,
                    )
        # A keel and a splintered, stepped bow tie the ribs to the sand.
        m.tube(
            [(-3.55, 0, 0.32), (-2.51, 0, 0.095), (2.47, 0, 0.089), (3.48, 0, 0.86)],
            [0.202, 0.26, 0.23, 0.145],
            DARK,
            7,
        )
        for s in (-1, 1):
            for j in range(3):
                path = []
                for i in range(11):
                    a = (i - 5) / 5
                    path.append(
                        (
                            3.1 * a,
                            s * (1.46 - 0.93 * a * a) * (0.71 + j * 0.114),
                            -0.31 + 0.46 * a * a + j * 0.204,
                        )
                    )
                m.tube(path, 0.189, tint(WOOD, 0.72 + 0.09 * j), 6)
            m.tube(
                [(-3.38, s * 0.37, 0.6), (-3.44, s * 0.23, 1.51), (-3.71, 0, 1.93)], [0.13, 0.087, 0.07], DARK
            )
            m.tube([(-3.24, s * 0.54, 1.37), (-2.4, s * 1.07, 1.15), (-1.28, s * 1.49, 0.919)], 0.077, DECK)
            m.tube([(0.847, 0, 4.292), (2.65, s * 0.827, 1.21)], 0.025, ROPE, 6)
            for x in (-2.47, -1.89, 1.96, 2.52):
                m.ball(
                    (x, s * (1.715 - 0.93 * (x / 3.1) ** 2), 0.55 + 0.53 * (x / 3.1) ** 2), 0.069, BRASS, 7, 5
                )
        pennant(m, 0.814, 5.75)
        m.tube([(0.814, 0, 3.717), (0.814, 0, 4.07)], [0.33, 0.474], DARK, 12)
        m.tube([(0.814, 0, 4.04), (0.814, 0, 4.11)], 0.484, DECK, 12)
        m.tube([(-1.71, 0, 0.135), (-2.229, 0, 2.97)], [0.121, 0.072], WOOD)
        m.tube([(-2.209, 0, 2.926), (0.814, 0, 5.51)], 0.022, ROPE, 5)
        for j in range(6):
            x = -1.882 + j * 0.428
            z = 3.19 + j * 0.366
            m.patch(
                [(x, 0, z), (x + 0.34, 0, z + 0.289), (x + 0.222, -0.096, z - 0.272)], ['CF3929', CREAM][j % 2]
            )
        m.tube([(-1.41, 0, 4.839), (2.901, 0, 4.839)], 0.096, DARK)
        for i in range(12):
            x = -1.019 + i * 0.293
            h = 2.45 + m.rng.uniform(-0.524, 0.316)
            for j in range(3):
                if j == 2 and i in (0, 3, 7, 8):
                    continue
                v = j / 3
                u = (j + 1) / 3
                m.patch(
                    [
                        (x, -0.614 * sin(v * 3), 4.798 - v * h),
                        (x, -0.614 * sin(u * 3), 4.798 - u * h),
                        (x + 0.302, -0.614 * sin(u * 3), 4.798 - u * h),
                        (x + 0.302, -0.614 * sin(v * 3), 4.798 - v * h),
                    ],
                    tint('AE4936' if i in (1, 10) else CREAM, 1 - i % 3 * 0.042),
                )
        m.tube([(-2.87, 0, 0.874), (0.81, 0, 5.56), (3.04, 0, 1.126)], 0.021, ROPE)
    if kind == 'raft':
        for i in range(6):
            x = (i - 2.5) * 0.381
            m.tube(
                [(x, -1.23, 0.193), (x, 1.51 - 0.191 * (i % 3), 0.193)], 0.184, tint(WOOD, 1 + i % 3 * 0.143)
            )
        for y in (-0.81, 0.91):
            m.tube([(-1.21, y, 0.421), (1.21, y, 0.421)], 0.094, DECK)
            for i in range(6):
                x = (i - 2.5) * 0.381
                m.tube(
                    [(x - 0.086, y - 0.163, 0.372), (x, y, 0.536), (x + 0.086, y + 0.163, 0.33)], 0.042, ROPE
                )
        m.tube([(0, 0.53, 0.27), (0.351, 0.53, 1.404)], [0.087, 0.072], DARK)
    return m


def chest():
    m = Shape()
    for i in range(4):
        m.box((0, 0, 0.094 + 0.138 * i), (1.34, 0.819, 0.13), tint(WOOD, 1 + i * 0.083), 0.018)
    m.tube([(-0.683, 0, 0.561), (0.683, 0, 0.561)], 0.409, DECK, 12)
    for s in (-1, 1):
        for x in (-0.475, 0.475):
            m.box((x, 0.414 * s, 0.341), (0.104, 0.04, 0.65), DARK)
            for z in (0.129, 0.507):
                m.ball((x, 0.443 * s, z), 0.023, BRASS, 6, 4)
        m.box((0, s * 0.415, 0.557), (1.376, 0.048, 0.077), BRASS)
        m.tube([(s * 0.416, 0, 0.561), (s * 0.528, 0, 0.561)], 0.429, DARK, 12)
    m.box((0, -0.453, 0.543), (0.214, 0.061, 0.236), BRASS)
    m.ball((0, -0.498, 0.539), (0.035, 0.013, 0.055), DARK)
    return m


def gear(kind):
    m = Shape()
    if kind in ('hammer', 'saw', 'knife', 'machete', 'plane', 'needle', 'nails', 'shears'):
        m.box((0, -0.32, 0.095), (0.13, 0.41, 0.13), WOOD, 0.035)
        m.box((0, -0.123, 0.103), (0.198, 0.057, 0.171), BRASS)
        if kind == 'hammer':
            m.box((0, 0.153, 0.104), (0.127, 0.569, 0.127), WOOD)
            m.box((0, 0.441, 0.16), (0.61, 0.211, 0.281), '476173')
        elif kind == 'plane':
            m.box((0, 0, 0.097), (0.291, 0.86, 0.162), DECK)
            m.box((0, 0.062, 0.197), (0.196, 0.118, 0.218), STEEL)
        elif kind == 'saw':
            m.box((0, 0.254, 0.068), (0.24, 0.764, 0.06), STEEL)
            for i in range(10):
                m.patch(
                    [
                        (0.11, i * 0.071 - 0.108, 0.064),
                        (0.184, i * 0.071 - 0.088, 0.064),
                        (0.11, i * 0.071 - 0.047, 0.064),
                    ],
                    STEEL,
                )
        elif kind == 'shears':
            for s in (-1, 1):
                m.tube([(s * 0.11, -0.167, 0.094), (-s * 0.17, 0.49, 0.089)], [0.067, 0.006], STEEL)
                m.ball((s * 0.115, -0.25, 0.126), 0.105, BRASS)
        elif kind in ('nails', 'needle'):
            m = Shape()
            for i in range(3 if kind == 'nails' else 1):
                m.tube([(i * 0.11, -0.214, 0.04), (i * 0.11, 0.295, 0.052)], [0.031, 0.003], STEEL)
                m.ball((i * 0.11, -0.214, 0.049), 0.057, STEEL)
        else:
            width = 0.088 if kind == 'knife' else 0.142
            m.tube(
                [(0, -0.121, 0.097), (0, 0.31, 0.097), (width * 0.63, 0.563, 0.097)],
                [width, width, 0.002],
                STEEL,
                5,
            )
    elif kind == 'anchor':
        m.tube([(0, 0, 0.036), (0, 0, 1.231)], 0.071, '354151')
        m.tube(
            [(-0.49, 0, 0.464), (-0.352, 0, 0.148), (0, 0, 0.039), (0.352, 0, 0.148), (0.49, 0, 0.464)],
            [0.015, 0.071, 0.089, 0.071, 0.015],
            '354151',
        )
        m.tube([(-0.385, 0, 0.942), (0.385, 0, 0.942)], 0.044, WOOD)
        m.tube(
            [(0.154 * cos(i * tau / 12), 0, 1.253 + 0.155 * sin(i * tau / 12)) for i in range(13)], 0.041, BRASS
        )
    elif kind in ('compass', 'sextant'):
        m.tube([(0, 0, 0.023), (0, 0, 0.13)], 0.269, BRASS, 14)
        m.tube([(0, 0, 0.131), (0, 0, 0.156)], 0.229, CREAM, 14)
        m.patch([(-0.067, 0, 0.158), (0.043, 0, 0.158), (0.133, 0.171, 0.158)], 'D94623')
        m.patch([(0.043, 0, 0.158), (-0.067, 0, 0.158), (-0.133, -0.171, 0.158)], DARK)
        if kind == 'sextant':
            m.tube([(-0.239, 0, 0.123), (0, 0, 0.544), (0.235, 0, 0.123)], 0.046, BRASS)
    elif kind in ('map', 'canvas'):
        m.box((0, 0, 0.078), (0.816, 0.598, 0.068), CREAM)
        for x in (-0.39, 0.39):
            m.tube([(x, -0.318, 0.126), (x, 0.318, 0.126)], 0.082, ROPE)
        if kind == 'map':
            for s in (-1, 1):
                m.tube([(-0.101, -0.104 * s, 0.119), (0.101, 0.104 * s, 0.119)], 0.021, 'B03E24')
    else:
        m.tube(
            [(0, 0, 0), (0, 0, 0.082), (0, 0, 0.412), (0, 0, 0.501)],
            [0.207, 0.25, 0.25, 0.207],
            [DARK, WOOD, DARK],
            10,
        )
    return m


def timber(giant):
    """Split bark ridges along a bowed trunk, with recessed end grain at both cuts."""
    m = Shape(seed=93 if giant else 11)
    n = 20
    radius = .32 if giant else .27
    bark = ['613820', '9F6039', '815035', 'AC7748', '844426',
            '673C23', '945831', 'AD6536', '81472D', '9F5D32']
    rings = []
    for row, (x, girth, bend) in enumerate([
        (-.69, 1.12, .02), (-.57, 1.03, .002), (-.21, 1, -.02),
        (.13, .94, -.025), (.52, .95, .015), (.69, .93, .018)
    ]):
        points = []
        for i in range(n):
            angle = tau * i / n + .07 * sin(1.7 * row + i * .4)
            r = radius * girth * (.93 if i % 5 == 0 else 1) * (1 + .044 * sin(i * 4 + row))
            cut = .025 if row in (0, 5) else .063
            points.append((x + cut * sin(i * 2.3), bend + r * cos(angle), radius + r * sin(angle)))
        rings.append(m.points(points))
    for j, (left, right) in enumerate(zip(rings, rings[1:])):
        for i in range(n):
            color = bark[i % len(bark)] if i % 5 == 0 or j % 3 else bark[(i + 2) % len(bark)]
            if giant and i in (4, 5, 6) and j in (1, 2):
                color = ['61742B', '93A43E', '738930'][i - 4]
            m.face([left[i - 1], left[i], right[i], right[i - 1]], color, .16)

    for sign, rim, girth in [(-1, rings[0][::-1], 1.12), (1, rings[-1], .93)]:
        previous = rim
        for scale, color in [(.83, '794124'), (.66, 'FFD88C'), (.60, 'C67B39'),
                             (.37, 'F4B661'), (.31, 'B86730'), (.12, 'EFA955')]:
            ring = []
            for i in range(n):
                a = tau * i / n
                r = radius * girth * scale * (1 + .034 * sin(3 * a))
                ring.append((sign * .69, .02 + r * cos(a), radius + r * sin(a) + .022 * (1 - scale)))
            inner = m.points(ring[::sign])
            m.skin([previous, inner], color, caps=False)
            previous = inner
        m.face(previous, '934524')

    def knot(x, side, r):
        base = (x, side * .11, radius * 1.42)
        joint = (x + .046, side * .214, radius * 1.73)
        tip = (x + .103, side * .32, radius * 2.13)
        m.tube([base, joint, tip], [r * 1.42, r, r * .78], [WOOD, 'AD6331'], 9, .18)
        m.tube([tip, (tip[0] + .006, tip[1] + side * .009, tip[2] + .012)], r * .64, 'FFD485', 9)

    knot(-.24, -1, .104)
    if giant:
        knot(.29, 1, .127)
    return m


def find(kind):
    if kind in ('log', 'giantLog'):
        return timber(kind == 'giantLog')
    m = Shape()
    if kind in ('branch', 'root'):
        r = {'branch': 0.071, 'root': 0.117}[kind]
        m.tube([(-0.651, 0, r), (0.687, 0, r)], r, WOOD)
        m.tube([(0.68, 0, r), (0.7, 0, r)], r * 0.86, ROPE)
        m.tube([(0.035, 0, r), (0.224, 0.349, r * 1.6)], [r * 0.71, r * 0.41], DARK)
    elif kind == 'vine':
        m.tube(
            [(0.27 * cos(i * 0.49), 0.271 * sin(i * 0.49), 0.051 + i * 0.006) for i in range(34)],
            0.042,
            '568334',
        )
    elif kind == 'star':
        for i in range(5):
            m.tube([(0, 0, 0.094), radial(i * tau / 5) * 0.326 + UP * 0.04], [0.103, 0.008], 'F66628', 6)
    elif kind == 'urchin':
        m.ball((0, 0, 0.129), 0.15, '47254F')
        for i in range(22):
            m.tube(
                [(0, 0, 0.129), radial(i * 2.4) * 0.246 + UP * m.rng.uniform(0.069, 0.425)],
                [0.027, 0.001],
                '47254F',
                5,
            )
    elif kind.startswith('cap'):
        for i in range(3):
            p = radial(i * 2.09) * 0.181
            h = 0.146 + i * 0.076
            m.tube([p, p + UP * h], [0.065, 0.047], CREAM)
            m.ball(p + UP * h, (0.16, 0.16, 0.096), kind[3:])
    elif kind == 'shell':
        for j in range(7):
            m.tube(
                [(0, 0, 0.04), radial(j * 0.375 + 0.41) * 0.38 + UP * 0.054],
                [0.023, 0.081],
                tint('F1BD9A', 1 - j % 2 * 0.16),
            )
    elif kind == 'worm':
        m.tube([(i * 0.042, 0.071 * sin(i), 0.04) for i in range(10)], 0.041, 'CA6B56')
    elif kind == 'banana':
        for j in range(4):
            x = j * 0.094
            m.tube(
                [(x, -0.187, 0.236), (x, -0.111, 0.087), (x, 0.128, 0.077), (x, 0.228, 0.11)],
                [0.026, 0.069, 0.061, 0.022],
                'FFC73F',
                7,
            )
    else:
        colors = {
            'mango': 'FFA92C',
            'coconut': '965431',
            'clay': 'BD683B',
            'berry': 'EB2932',
            'potato': 'D7974A',
            'egg': 'FFF2CE',
            'cotton': 'FFFFE1',
            'papaya': 'E99027',
            'pineapple': 'EDAB25',
            'moss': '70942A',
        }
        for i in range(4 if kind in ('berry', 'egg', 'cotton', 'potato') else 1):
            r = 0.114 if i or kind in ('berry', 'egg', 'cotton', 'potato') else 0.226
            m.ball((r * cos(2 * i), r * sin(2 * i), r), (r, r, r * 1.2), colors[kind])
        if kind in ('pineapple', 'berry', 'mango', 'papaya', 'cotton'):
            for i in range(5):
                leaf(
                    m,
                    (r, 0, r * 1.74),
                    i * 1.256,
                    0.156,
                    0.224 if kind == 'pineapple' else 0.06,
                    0.072,
                    0.054,
                    '548738',
                )
    return m
