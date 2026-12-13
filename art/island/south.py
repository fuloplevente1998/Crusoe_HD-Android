"""Blender variants for the south beach pilot. See ASSET_CREDITS.md."""

from math import cos, sin, tau
from pathlib import Path
from camp import tent
from flora import radial
from mesh import Shape, UP, tint
from props import nautical, WOOD, DARK, DECK, ROPE

IRON = '454143'
HEMP = 'CBA264'


def part(m, source, transform, palette):
    """Geometry-only subset produced by cc0/extract.py, converted into the kit's coordinates."""
    indices = []
    for line in (Path(__file__).parent / 'cc0' / (source + '.obj')).read_text().splitlines():
        token, *values = line.split()
        if token == 'v':
            indices.extend(m.points([transform(*map(float, values))]))
        elif token == 'g':
            color = palette[values[0]]
        elif token == 'f':
            m.face([indices[int(index) - 1] for index in values], color, 0.092)


def coastal_tent():
    m = Shape(37)
    tent(m, coastal=True)
    part(m, 'Tent', lambda x, y, z: (0.166 * x, 0.168 * z, 0.52 * (y + 0.18)), {'DarkWood': '775038'})
    for s in (-1, 1):
        for end in (-1, 1):
            y = end * 1.03
            for z in (0.143, 0.18):
                m.tube([(s * 1.186, y, z), (s * 1.186, y, z + 0.031)], 0.054, HEMP, 6)
            m.tube(
                [(s * 0.79, y, 0.42), (s * 0.9, y + 0.09, 0.48), (s * 0.94, y + 0.094, 0.54)],
                [0.032, 0.023, 0.008],
                WOOD,
            )
        # Border binding, hand stitches and a small cross-sewn canvas repair.
        m.tube([(s * 0.036, -1, 1.81), (s * 0.036, 0, 1.69), (s * 0.036, 1, 1.81)], 0.028, 'B98648', 6)
        for k in range(8):
            x = 0.15 + 0.091 * k
            m.tube(
                [(s * x, -1.06, 1.81 - 1.6 * x), (s * (x + 0.021), -1.064, 1.748 - 1.6 * x)], 0.012, ROPE, 4
            )
        patch = [
            (s * 0.335, 0.32, 1.123),
            (s * 0.588, 0.31, 0.723),
            (s * 0.606, 0.68, 0.728),
            (s * 0.354, 0.72, 1.15),
        ]
        m.patch(patch, 'B48F59')
        for k in range(4):
            m.tube([patch[k], patch[(k + 1) % 4]], 0.014, 'EDD29B', 4)
        for i in range(5):
            m.ball(
                (s * (0.994 + 0.092 * sin(i)), -0.94 + 0.47 * i, 0.076),
                (0.122, 0.144, 0.084),
                ['756A54', '947E62', '63594D'][i % 3],
                6,
                4,
                wobble=0.17,
            )
    return m


def stone_tool():
    m = Shape(40)

    def bend(x, y, z):
        t = (y + 0.8) / 3.26
        return (1.29 * t - 0.644, 0.49 * x + 0.102 * sin(t * 3.1), 0.097 + 0.91 * z)

    part(m, 'Axe', bend, {'DarkWood': '935333', 'LightGrey': 'A7A89C', 'Red': '626666'})
    for i in range(5):
        x = 0.303 + 0.047 * i
        m.tube(
            [(x, -0.127, 0.074), (x - 0.016, -0.05, 0.191), (x, 0.111, 0.199), (x + 0.018, 0.161, 0.101)],
            0.023,
            ['65632D', 'B69248', '897338'][i % 3],
            6,
        )
    return m


def sea_chest():
    m = Shape(73)
    for i in range(5):
        z = 0.075 + 0.119 * i
        m.box((0, 0, z), (1.344, 0.81, 0.115), ['805037', 'A0633B', '955B3C', 'AC7244', '9D6538'][i], 0.014)
    for i in range(6):
        x = (i - 2.5) * 0.216
        m.box((x, 0, 0.634), (0.209, 0.82, 0.123), tint('C48C58', 1 + 0.09 * sin(i * 3.7)), 0.016)
    for s in (-1, 1):
        for x in (-0.58, 0.58):
            m.box((x, s * 0.419, 0.35), (0.122, 0.04, 0.68), IRON)
            for z in (0.111, 0.54, 0.633):
                m.ball((x, s * 0.449, z), 0.029, HEMP, 6, 3)
        m.box((s * 0.58, 0, 0.704), (0.118, 0.876, 0.041), IRON)
        m.box((0, s * 0.422, 0.575), (1.356, 0.042, 0.044), DARK)
        m.box((0, s * 0.453, 0.547), (0.169, 0.047, 0.236), '8F826B')
        m.ball((0, s * 0.482, 0.517), (0.04, 0.023, 0.048), IRON, 7, 4)
        m.tube(
            [
                (s * 0.694, -0.22, 0.413),
                (s * 0.71, -0.141, 0.267),
                (s * 0.71, 0.141, 0.267),
                (s * 0.694, 0.22, 0.413),
            ],
            0.027,
            IRON,
        )
        for x in (-0.34, 0.31):
            m.ball((x, s * 0.412, 0.22), (0.077, 0.013, 0.028), DARK, 7, 4)
    return m


def lash_raft():
    m = nautical('raft', coastal=True)
    for i in range(6):
        x = (i - 2.5) * 0.381
        m.tube([(x, -1.252, 0.193), (x, -1.257, 0.193)], 0.099, WOOD, 10)
        m.tube([(x, -1.258, 0.193), (x, -1.262, 0.193)], 0.057, DECK, 8)
        for y in (-0.81, 0.91):
            for s in (-1, 1):
                m.tube(
                    [
                        (x + s * 0.1, y - 0.18, 0.272),
                        (x - s * 0.06, y, 0.534),
                        (x - s * 0.101, y + 0.176, 0.286),
                    ],
                    0.027,
                    '95843E',
                    5,
                )
    part(
        m,
        'Raft_Paddle',
        lambda x, y, z: (0.85 + 0.187 * x, 0.144 * z - 0.231, 0.59 + 0.173 * y),
        {'BrightYellow': 'BC7941', 'Blue': '69412B'},
    )
    for y in (-0.63, 0.65):
        m.tube([(0.758, y, 0.54), (0.85, y, 0.639), (0.942, y, 0.54)], 0.022, HEMP, 6)
    m.tube([(-0.78, 0, 2.52), (-1.04, -0.83, 0.474)], 0.017, HEMP, 5)
    m.tube([(-0.78, 0, 2.52), (1.018, 0, 1.21)], 0.018, HEMP, 5)
    return m


def beach_grass():
    # One small, instanced tuft. Keep the centre of each playable tile clear.
    m = Shape(28)
    for i in range(27):
        a = i * 2.4
        d = radial(a)
        side = radial(a + 1.57) * m.rng.uniform(0.012, 0.036)
        base = d * m.rng.uniform(0, 0.176) - UP * 0.036
        length = m.rng.uniform(0.132, 0.454)
        mid = base + d * 0.068 + UP * length * 0.72
        tip = base + d * (0.068 + length * 0.53) + UP * length
        col = m.rng.choice(['6B9636', '9BA442', '547B28', '8DA337', 'BCAD54'])
        m.patch([base - side, base + side, mid + side * 0.64, mid - side * 0.64], tint(col, 0.72))
        m.patch([mid - side * 0.64, mid + side * 0.64, tip], tint(col, 1.18))
    for i in range(5):
        p = radial(tau * i / 5) * 0.214 + UP * 0.193
        m.tube([p, p + UP * 0.075], [0.028, 0.002], ['FFC445', 'FFF4A1'][i % 2], 4)
    return m
