"""Silhouette, plumage and markings for the island wildlife."""

from math import cos, sin, tau
from mesh import Shape, Vector, UP, tint
from flora import radial

INK = '242336'
CREAM = 'FFF0BC'
GOLD = 'FFAB25'
CORAL = 'ED4627'


def eyes(m, x, y, z, r):
    for side in (-1, 1):
        m.ball((x * side, y, z), r, INK, 7, 5)
        m.ball((x * side, y - r * 0.87, z + r * 0.32), r * 0.27, 'FFFFFF', 6, 4)


def bird(kind):
    m = Shape()
    color, wing, chest, bill = {
        'parrot': ('2FBC65', '167D91', 'DFED53', CORAL),
        'toucan': (INK, '223750', CREAM, GOLD),
        'ibis': ('FB5240', 'D42335', 'FF8663', INK),
        'gull': ('F6F5E9', '75879A', 'F9F5DC', GOLD),
        'pelican': ('F7E5D6', '798894', 'FFF3DF', 'FF8C36'),
    }[kind]
    tall = kind in ('ibis', 'pelican')
    h = 0.46 if tall else 0.29
    for s in (-1, 1):
        m.tube([(0.071 * s, 0, 0.02), (0.082 * s, 0, h)], 0.021, 'DB8034', 6)
        for i in (-1, 1):
            m.tube([(0.071 * s, 0, 0.026), (0.071 * s + 0.046 * i, -0.118, 0.015)], [0.026, 0.009], GOLD, 5)
        m.tube([(s * 0.067, 0.08, h), (s * 0.047, 0.53, h - 0.09)], [0.083, 0.011], wing, 6)
    m.ball((0, 0, h), (0.195, 0.285, 0.23), color, 10)
    m.ball((0, -0.139, h), (0.156, 0.151, 0.18), chest)
    for s in (-1, 1):
        m.ball((s * 0.154, 0.05, h + 0.017), (0.086, 0.22, 0.141), wing, 9)
        for j in range(3):
            m.tube(
                [
                    (s * 0.194, 0.04 + j * 0.037, h + 0.07 - j * 0.04),
                    (s * 0.17, 0.32 + j * 0.034, h - 0.05 - j * 0.028),
                ],
                [0.049, 0.004],
                tint(wing, 0.8 + j * 0.13),
                6,
            )
    z = h + (0.46 if tall else 0.237)
    m.tube([(0, -0.14, h), (0, -0.235, z)], [0.126, 0.099], color)
    m.ball((0, -0.214, z), (0.181, 0.166, 0.178), color, 10, 7)
    if kind in ('toucan', 'parrot'):
        m.ball((0, -0.296, z - 0.024), (0.16, 0.102, 0.136), chest)
    eyes(m, 0.103, -0.356, z + 0.034, 0.031)
    length = {'ibis': 0.41, 'toucan': 0.37, 'pelican': 0.49}.get(kind, 0.147)
    width = 0.108 if kind in ('toucan', 'pelican') else 0.066
    m.tube(
        [(0, -0.359, z), (0, -0.357 - length * 0.68, z + 0.007), (0, -0.37 - length, z - 0.079)],
        [width, width * 0.74, 0.008],
        [bill, INK if kind == 'toucan' else bill],
    )
    if kind == 'pelican':
        m.ball((0, -0.56, z - 0.07), (0.09, 0.2, 0.073), GOLD)
    return m


def mammal(kind):
    m = Shape()
    coat = {'goat': 'D7A668', 'jaguar': 'EE9E34', 'peccary': '684137', 'porcupine': '51403D'}[kind]
    cat, goat = kind == 'jaguar', kind == 'goat'
    h = 0.725 if goat else 0.562
    m.ball((0, 0, h), (0.28, 0.612, 0.282), coat, 12, 7)
    m.ball((0, -0.28, h - 0.085), (0.23, 0.322, 0.205), tint(coat, 1.26))
    for s in (-1, 1):
        for j in (-1, 1):
            p = Vector((s * 0.151, j * 0.329, 0))
            m.tube([p + UP * h, p + Vector((0, 0.042 * j, 0.254)), p + UP * 0.079], [0.127, 0.075, 0.05], coat)
            m.ball(p + Vector((0, -0.05, 0.074)), (0.087, 0.132, 0.071), coat if cat else INK)
        z = h + (0.433 if goat else 0.151)
        m.tube([(0, -0.35, h), (0, -0.63, z)], [0.227, 0.17], coat)
        m.ball((0, -0.654, z), (0.236, 0.259, 0.228), coat, 11)
        m.ball((s * 0.108, -0.822, z - 0.073), (0.108, 0.116, 0.093), CREAM if cat else tint(coat, 0.85))
        m.tube([(s * 0.129, -0.621, z + 0.10), (s * 0.256, -0.602, z + 0.253)], [0.1, 0.023], tint(coat, 0.72))
        if goat:
            m.tube(
                [
                    (s * 0.11, -0.65, z + 0.13),
                    (s * 0.147, -0.525, z + 0.37),
                    (s * 0.161, -0.32, z + 0.417),
                    (s * 0.17, -0.248, z + 0.319),
                ],
                [0.074, 0.042, 0.026, 0.004],
                INK,
            )
            m.tube([(0, -0.819, z - 0.099), (0, -0.81, z - 0.34)], [0.095, 0.008], CREAM)
    m.ball((0, -0.91, z - 0.053), (0.088, 0.064, 0.053), INK)
    eyes(m, 0.129, -0.847, z + 0.032, 0.031)
    if cat:
        m.tube(
            [(0, 0.463, h), (0.14, 0.784, h - 0.19), (0.326, 1.021, h - 0.26), (0.439, 1.18, h)],
            [0.064, 0.054, 0.04, 0.031],
            [coat, coat, INK],
        )
        for i in range(56):
            a = i * 2.4
            y = m.rng.uniform(-0.476, 0.494)
            f = (1 - (y / 0.612) ** 2) ** 0.5
            m.ball((0.271 * f * cos(a), y, h + 0.277 * f * sin(a)), m.rng.uniform(0.028, 0.052), INK, 6, 4)
        for s in (-1, 1):
            for i in range(5):
                m.ball((s * (0.026 + 0.036 * i), -0.811 + i * 0.016, z + 0.144), 0.026, INK, 6, 4)
    if kind == 'porcupine':
        for i in range(80):
            x = m.rng.uniform(-0.21, 0.21)
            y = m.rng.uniform(-0.3, 0.5)
            m.tube(
                [(x, y, h + 0.12), (x * 1.52, y + 0.33, h + m.rng.uniform(0.3, 0.584))],
                [0.042, 0.002],
                CREAM if i % 2 else INK,
                5,
            )
    return m


def reptile(kind):
    m = Shape()
    turtle = kind == 'turtle'
    color = '8EB647' if kind in ('iguana', 'turtle') else '57713B'
    m.ball((0, 0, 0.224), (0.36, 0.472, 0.163), color)
    for s in (-1, 1):
        for j in (-1, 1):
            m.tube(
                [(s * 0.215, j * 0.191, 0.222), (s * 0.38, j * 0.277, 0.127), (s * 0.47, j * 0.254, 0.044)],
                [0.11, 0.082, 0.043],
                color,
                7,
            )
    m.ball((0, -0.461, 0.27), (0.177, 0.199, 0.158), color)
    eyes(m, 0.11, -0.594, 0.311, 0.036)
    if turtle:
        m.ball((0, 0, 0.265), (0.411, 0.495, 0.267), 'B98536', 12, 7)
        for i in range(7):
            p = radial(i * tau / 6) * (0.25 if i else 0)
            m.ball((p.x, p.y * 1.22, 0.416 if i else 0.497), (0.149, 0.175, 0.064), '755438', 6, 4)
    else:
        m.tube(
            [(0, 0.17, 0.247), (0, 0.732, 0.107), (0.234, 1.12, 0.074), (0.413, 1.45, 0.042)],
            [0.228, 0.131, 0.062, 0.007],
            color,
        )
        for j in range(10):
            y = 0.098 * j - 0.246
            z = 0.315 - 0.21 * max(y, 0)
            m.tube([(0, y, z), (0, y + 0.056, z + 0.184)], [0.077, 0.002], '8DA63C', 5)
        if kind == 'gator':
            m.box((0, -0.755, 0.199), (0.328, 0.566, 0.109), 'E0BD68', 0.046)
            m.box((0, -0.747, 0.278), (0.321, 0.587, 0.094), color, 0.04)
            for i in range(6):
                for s in (-1, 1):
                    m.tube(
                        [(s * 0.147, -0.676 - i * 0.053, 0.255), (s * 0.151, -0.676 - i * 0.053, 0.184)],
                        [0.024, 0.001],
                        CREAM,
                        5,
                    )
    return m


def snake(boa):
    m = Shape()
    color = '995C31' if boa else '6FC233'
    points = [radial(i * 0.42) * (0.37 - i * 0.007) + UP * (0.077 + i * 0.008) for i in range(34)]
    points += [Vector((0, 0.029, 0.497)), Vector((0, -0.186, 0.614))]
    m.tube(
        points,
        [0.014] + [0.088 if boa else 0.058] * (len(points) - 1),
        [color if i % 4 else '32482B' for i in range(len(points))],
        7,
    )
    m.ball((0, -0.23, 0.624), (0.112, 0.147, 0.089), color)
    eyes(m, 0.075, -0.316, 0.65, 0.023)
    return m


def crab():
    m = Shape()
    m.ball((0, 0, 0.214), (0.279, 0.212, 0.149), CORAL, 10)
    for s in (-1, 1):
        for j in range(3):
            m.tube(
                [
                    (s * 0.148, j * 0.098 - 0.099, 0.19),
                    (s * 0.354, j * 0.147 - 0.124, 0.154),
                    (s * 0.399, j * 0.165 - 0.146, 0.014),
                ],
                [0.04, 0.032, 0.009],
                CORAL,
                6,
            )
        m.tube([(s * 0.207, -0.05, 0.214), (s * 0.341, -0.18, 0.34)], [0.052, 0.044], CORAL)
        m.ball((s * 0.351, -0.21, 0.389), (0.124, 0.083, 0.086), CORAL)
        for i in (-1, 1):
            m.tube(
                [(s * 0.338 + i * 0.057, -0.225, 0.432), (s * 0.346 + i * 0.041, -0.242, 0.527)],
                [0.048, 0.005],
                'FF873D',
            )
        m.tube([(s * 0.093, -0.126, 0.277), (s * 0.098, -0.144, 0.399)], 0.024, CORAL)
    eyes(m, 0.097, -0.15, 0.403, 0.043)
    return m


def shark():
    m = Shape()
    m.ball((0, 0, 0.02), (0.32, 1.075, 0.392), '487484', 12, 7)
    m.ball((0, -0.233, -0.115), (0.295, 0.68, 0.26), 'D7EACF')
    m.tube([(0, 0.074, 0.285), (0, 0.367, 0.831)], [0.19, 0.007], '355468', 5)
    for side in [-1, 1]:
        m.tube([(0, 0, 0), (side * 0.774, 0.31, -0.047)], [0.178, 0.004], '355468', 5)
        m.tube([(0, 0.743, 0), (0, 1.351, side * 0.403)], [0.185, 0.011], '355468', 5)
    return m
