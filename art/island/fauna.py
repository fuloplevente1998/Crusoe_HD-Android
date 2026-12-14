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
    for j in range(4):
        m.tube([(-0.09, -0.24, h - 0.08 + j * 0.07), (0, -0.285, h - 0.11 + j * 0.07), (0.09, -0.24, h - 0.08 + j * 0.07)], 0.012, tint(chest, 0.82), 4)
    for j in range(5):
        a = (j - 2) * 0.22
        m.tube([(0, 0.24, h), (a * 0.5, 0.62, h - 0.12)], [0.055, 0.012], tint(wing, 0.9 + j * 0.04), 5)
    if kind == 'parrot':
        m.tube([(0, -0.2, z + 0.16), (0, -0.08, z + 0.34)], [0.05, 0.01], CORAL, 5)
    if kind in ('toucan', 'ibis'):  # scalloped back feathers and leg scales
        for j in range(5):
            m.ball((0, -0.02 + j * 0.09, h + 0.19 - j * 0.02), (0.13, 0.07, 0.045),
                   tint(color, 1.18 - j * 0.05), 7, 4)
        for s in (-1, 1):
            for j in range(4):
                m.tube([(s * 0.075, 0, 0.06 + j * h / 5), (s * 0.075, 0, 0.09 + j * h / 5)],
                       0.028, tint('DB8034', 0.8), 6)
        if kind == 'toucan':  # orange blaze on the great bill
            m.ball((0, -0.62, z + 0.02), (0.055, 0.16, 0.075), CORAL, 7, 4)
    if kind in ('parrot', 'gull', 'pelican'):  # round 2: layered plumage, face, feet
        for j in range(6):  # scalloped back feathers in three tones
            for s in (-1, 1):
                m.ball((s * (0.05 + 0.035 * (j % 2)), -0.02 + j * 0.075, h + 0.2 - j * 0.018),
                       (0.085, 0.06, 0.035), tint(color, 1.22 - j * 0.07), 7, 4)
        for s in (-1, 1):  # wing covert rows + primary tips
            for j in range(4):
                m.tube([(s * 0.21, 0.02 + j * 0.05, h + 0.1 - j * 0.045),
                        (s * 0.16, 0.3 + j * 0.045, h - 0.06 - j * 0.03)],
                       [0.035, 0.004], tint(wing, 1.15 - j * 0.1), 5)
            for j in range(3):  # toes with claws
                m.tube([(s * 0.071, -0.05, 0.02), (s * (0.05 + 0.04 * j), -0.17, 0.008)],
                       [0.018, 0.004], tint('DB8034', 0.85), 5)
            m.ball((s * 0.13, -0.32, z + 0.05), (0.045, 0.03, 0.05),
                   'F2E3C9' if kind != 'parrot' else 'F6E8B0', 7, 4)  # eye ring patch
        if kind == 'parrot':  # hooked beak shading, cheek blaze, long tail feathers
            m.ball((0, -0.47, z - 0.03), (0.055, 0.07, 0.06), tint(CORAL, 0.8), 7, 5)
            for s in (-1, 1):
                m.ball((s * 0.14, -0.3, z - 0.05), (0.05, 0.05, 0.07), 'F2C230', 7, 4)
            for j in range(3):
                m.tube([((j - 1) * 0.05, 0.3, h - 0.05), ((j - 1) * 0.09, 0.78, h - 0.22)],
                       [0.035, 0.006], ['167D91', '2FBC65', 'E8B62A'][j], 5)
        if kind == 'gull':  # grey mantle, black wingtips, red bill spot
            m.ball((0, 0.08, h + 0.16), (0.15, 0.2, 0.09), '9FB2BE', 9, 5)
            for s in (-1, 1):
                m.ball((s * 0.17, 0.42, h - 0.08), (0.05, 0.09, 0.04), INK, 6, 4)
            m.ball((0, -0.5, z - 0.045), 0.022, CORAL, 6, 4)
        if kind == 'pelican':  # pouch folds, crest, webbed feet
            for j in range(3):
                m.tube([(-0.06, -0.48 - j * 0.09, z - 0.1 - j * 0.01),
                        (0.06, -0.48 - j * 0.09, z - 0.1 - j * 0.01)], 0.014, tint(GOLD, 0.85), 4)
            for j in range(4):
                m.tube([(0, -0.16, z + 0.14), ((j - 1.5) * 0.04, -0.02, z + 0.3)],
                       [0.03, 0.005], 'FFF3DF', 5)
            for s in (-1, 1):
                m.patch([(s * 0.04, -0.02, 0.015), (s * 0.16, -0.02, 0.015),
                         (s * 0.1, -0.2, 0.01)], 'E88A3A')
    return m

    if kind in ('toucan', 'ibis'):
        for s in (-1, 1):  # layered flight feathers, toes and bill ridges
            for j in range(6):
                m.tube([(s * (0.16 + 0.012 * j), 0.1 + j * 0.045, h + 0.1 - j * 0.035),
                        (s * (0.1 + 0.008 * j), 0.42 + j * 0.03, h - 0.1 - j * 0.02)],
                       [0.042, 0.005], tint(wing, 0.72 + j * 0.09), 5)
            for t in (-1, 0, 1):
                m.tube([(0.071 * s, -0.02, 0.025), (0.071 * s + 0.055 * t, -0.17, 0.012)], [0.02, 0.004], tint('DB8034', 0.85), 4)
            m.tube([(0.071 * s, 0.02, 0.025), (0.071 * s + 0.03 * s, 0.13, 0.012)], [0.018, 0.004], tint('DB8034', 0.85), 4)
        for j in range(5):  # crest / nape feathers
            m.tube([(0, -0.16 + j * 0.03, z + 0.14), ((j - 2) * 0.035, -0.02 + j * 0.04, z + 0.3)], [0.032, 0.005], tint(color, 1.12), 5)
        for j in range(4):
            y = -0.46 - j * (0.09 if kind == 'toucan' else 0.08)
            m.tube([(-width * (0.72 - j * 0.12), y, z + 0.045 - j * 0.018), (width * (0.72 - j * 0.12), y, z + 0.045 - j * 0.018)], 0.014, tint(bill, 0.72), 4)
        for j in range(6):  # breast scallops
            m.ball(((j % 3 - 1) * 0.08, -0.27, h + 0.1 - (j // 3) * 0.13), (0.055, 0.035, 0.05), tint(chest, 0.9), 6, 4)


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
    if kind == 'peccary':
        for i in range(42):
            x = m.rng.uniform(-0.2, 0.2); y = m.rng.uniform(-0.35, 0.45)
            m.tube([(x, y, h + 0.16), (x * 1.3, y + 0.12, h + 0.38)], [0.03, 0.004], tint(coat, 1.35), 4)
        for s in (-1, 1):
            m.tube([(s * 0.09, -0.88, z - 0.12), (s * 0.13, -0.96, z + 0.02)], [0.028, 0.004], CREAM, 5)
        m.ball((0, -0.93, z - 0.04), (0.11, 0.06, 0.09), '8A5A4A', 8, 5)
    if goat:
        for s in (-1, 1):
            m.ball((s * 0.24, 0.1, h + 0.05), (0.07, 0.3, 0.18), tint(coat, 0.82), 7, 5)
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
    # round 2: fur layers, face, legs
    for i in range(18):  # guard-hair tufts over back and flanks
        y = m.rng.uniform(-0.45, 0.5); x = m.rng.uniform(-0.2, 0.2)
        zz = h + 0.24 * (1 - (x / 0.28) ** 2) ** 0.5
        m.tube([(x, y, zz), (x * 1.15, y + 0.07, zz + 0.09)], [0.028, 0.004],
               tint(coat, 1.3 if i % 3 else 0.78), 4)
    for s in (-1, 1):
        m.ball((s * 0.17, -0.72, z - 0.02), (0.09, 0.13, 0.13), tint(coat, 1.18), 8, 5)  # cheeks
        m.tube([(s * 0.1, -0.86, z + 0.1), (s * 0.16, -0.8, z + 0.16)], 0.018, tint(coat, 0.7), 4)  # brow
        for j in (-1, 1):  # knee tufts + claws/hoof split
            m.ball((s * 0.17, j * 0.34, 0.3), (0.07, 0.09, 0.12), tint(coat, 0.9), 7, 4)
            m.tube([(s * 0.15, j * 0.33 - 0.14, 0.05), (s * 0.15, j * 0.33 - 0.2, 0.02)],
                   [0.02, 0.004], INK if not cat else CREAM, 4)
    m.tube([(0, -0.9, z - 0.12), (0, -0.88, z - 0.2)], 0.016, tint(coat, 0.65), 4)  # mouth line
    if cat:  # rosette rings, whiskers, ear backs, tail rings
        for i in range(14):
            a = i * 2.4; y = m.rng.uniform(-0.42, 0.45)
            f = (1 - (y / 0.612) ** 2) ** 0.5
            m.ball((0.275 * f * cos(a), y, h + 0.28 * f * sin(a)), 0.045, 'B96A1E', 6, 4)
        for s in (-1, 1):
            for j in range(3):
                m.tube([(s * 0.09, -0.88, z - 0.05 + j * 0.03),
                        (s * 0.34, -0.98 + j * 0.04, z - 0.03 + j * 0.03)], 0.006, CREAM, 4)
            m.ball((s * 0.2, -0.6, z + 0.2), (0.055, 0.03, 0.07), INK, 6, 4)
    if goat:  # horn ridges, shaggy chest, tail
        for s in (-1, 1):
            for j in range(4):
                m.tube([(s * (0.12 + j * 0.012), -0.6 + j * 0.09, z + 0.22 + j * 0.05),
                        (s * (0.17 + j * 0.012), -0.58 + j * 0.09, z + 0.24 + j * 0.05)],
                       0.02, tint(INK, 1.6), 5)
        for i in range(12):
            m.tube([(m.rng.uniform(-0.12, 0.12), -0.42, h - 0.05),
                    (m.rng.uniform(-0.16, 0.16), -0.5, h - 0.34)], [0.03, 0.005], CREAM, 4)
        m.tube([(0, 0.55, h + 0.1), (0.05, 0.78, h + 0.34)], [0.06, 0.02], tint(coat, 0.85), 6)
    if kind == 'peccary':  # pale collar, snout disc, ear fringe
        for j in range(9):
            a = -0.9 + j * 0.22
            m.ball((0.24 * sin(a), -0.32, h + 0.2 * cos(a)), (0.06, 0.07, 0.09), 'C9B18C', 6, 4)
        m.ball((0, -0.97, z - 0.04), (0.085, 0.03, 0.07), '5E4038', 8, 5)
    if kind == 'porcupine':  # quill bands + face mask
        for i in range(24):
            x = m.rng.uniform(-0.18, 0.18); y = m.rng.uniform(-0.25, 0.45)
            m.tube([(x, y, h + 0.3), (x * 1.4, y + 0.26, h + 0.55)], [0.02, 0.003],
                   CREAM if i % 2 else '8A6F52', 4)
        m.ball((0, -0.8, z), (0.15, 0.1, 0.14), '3A2E2A', 8, 5)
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
        for i in range(12):
            a = tau * i / 12
            m.ball((0.36 * cos(a), 0.44 * sin(a), 0.34), (0.09, 0.11, 0.05), '8A6238', 6, 4)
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
        if kind == 'iguana':  # banded tail, dewlap, claws and flank stripes
            for j in range(6):
                y = 0.35 + j * 0.17
                m.tube([(0.03 * j, y, 0.2 - j * 0.02), (0.03 * j, y + 0.05, 0.2 - j * 0.02)],
                       0.16 - j * 0.018, '4E7A34', 8)
            m.patch([(0, -0.52, 0.24), (0, -0.34, 0.3), (0, -0.42, 0.02)], 'D98E4A')
            for s in (-1, 1):
                for j in range(4):
                    m.ball((s * 0.3, -0.25 + j * 0.18, 0.3), (0.05, 0.09, 0.1), '5E8F3E', 6, 4)
                    m.tube([(s * 0.47, -0.28 + j * 0.03, 0.04), (s * 0.54, -0.34 + j * 0.03, 0.015)],
                           [0.02, 0.003], CREAM, 4)
        if kind == 'gator':
            m.box((0, -0.755, 0.199), (0.328, 0.566, 0.109), 'E0BD68', 0.046)
            m.box((0, -0.747, 0.278), (0.321, 0.587, 0.094), color, 0.04)
            for j in range(5):
                for s in (-1, 1):
                    m.ball((s * 0.09, -0.95 + j * 0.13, 0.34), (0.06, 0.07, 0.035), tint(color, 0.8), 6, 4)
            for s in (-1, 1):
                m.ball((s * 0.12, -0.52, 0.42), 0.055, color, 7, 5)
            for i in range(6):
                for s in (-1, 1):
                    m.tube(
                        [(s * 0.147, -0.676 - i * 0.053, 0.255), (s * 0.151, -0.676 - i * 0.053, 0.184)],
                        [0.024, 0.001],
                        CREAM,
                        5,
                    )
    if turtle:  # round 2: scute seams, head/leg scales, pale plastron edge
        for j in range(5):
            m.tube([(-0.3 + j * 0.03, -0.42 + j * 0.2, 0.47 - abs(j - 2) * 0.03),
                    (0.3 - j * 0.03, -0.42 + j * 0.2, 0.47 - abs(j - 2) * 0.03)], 0.016, '5E4426', 4)
        for i in range(14):
            a = tau * i / 14
            m.ball((0.4 * cos(a), 0.48 * sin(a), 0.3), (0.07, 0.08, 0.05), 'D9B380', 6, 4)
        for s in (-1, 1):
            for j in range(3):
                m.tube([(s * 0.44, -0.3 + j * 0.05, 0.06), (s * 0.52, -0.36 + j * 0.05, 0.03)],
                       [0.02, 0.004], CREAM, 4)
            m.ball((s * 0.09, -0.58, 0.36), (0.05, 0.06, 0.04), tint(color, 1.25), 6, 4)
    if kind == 'gator':  # round 2: osteoderm rows, jaw teeth row, tail bands, nostrils
        for j in range(9):
            y = -0.2 + j * 0.16
            for s in (-1, 1):
                m.ball((s * 0.13, y, 0.4 - j * 0.018), (0.07, 0.08, 0.045), tint(color, 0.78), 6, 4)
            m.ball((0, y + 0.07, 0.42 - j * 0.018), (0.06, 0.07, 0.04), tint(color, 1.15), 6, 4)
        for j in range(7):
            for s in (-1, 1):
                m.tube([(s * 0.15, -0.98 + j * 0.09, 0.2), (s * 0.15, -0.98 + j * 0.09, 0.3)],
                       [0.018, 0.003], CREAM, 4)
        for s in (-1, 1):
            m.ball((s * 0.06, -1.02, 0.34), 0.028, tint(color, 0.7), 6, 4)
            for j in range(4):
                m.tube([(s * 0.46, -0.3 + j * 0.04, 0.05), (s * 0.55, -0.37 + j * 0.04, 0.02)],
                       [0.022, 0.004], CREAM, 4)
    return m

    if kind == 'iguana':
        for j in range(12):  # taller dorsal crest and scale rows
            y = -0.34 + j * 0.11
            m.tube([(0, y, 0.36 - 0.1 * max(y, 0)), (0, y + 0.035, 0.56 - 0.16 * max(y, 0))], [0.045, 0.003], 'D98E4A', 5)
            for s in (-1, 1):
                m.ball((s * (0.2 + 0.05 * sin(j)), y, 0.33 - 0.08 * max(y, 0)), (0.055, 0.07, 0.04), tint(color, 0.82 + 0.07 * (j % 3)), 6, 4)
        for s in (-1, 1):  # toes with claws on all feet, cheek spikes
            for fy in (-0.28, 0.28):
                for t in range(4):
                    m.tube([(s * 0.47, fy + (t - 1.5) * 0.055, 0.045), (s * 0.58, fy + (t - 1.5) * 0.085, 0.018)], [0.018, 0.003], CREAM, 4)
            for j in range(4):
                m.tube([(s * 0.15, -0.5 + j * 0.07, 0.34), (s * 0.24, -0.46 + j * 0.07, 0.42)], [0.028, 0.003], 'D98E4A', 4)
        for j in range(5):  # dewlap folds
            m.tube([(0, -0.5 + j * 0.035, 0.26 - j * 0.045), (0, -0.4 + j * 0.03, 0.08 + j * 0.02)], 0.016, tint('D98E4A', 0.85), 4)
        m.tube([(-0.12, -0.62, 0.26), (0, -0.66, 0.24), (0.12, -0.62, 0.26)], 0.014, '3E5A2A', 4)  # mouth line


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
    for s in (-1, 1):
        m.tube([(0, -0.36, 0.6), (s * 0.05, -0.48, 0.58)], [0.012, 0.004], CORAL, 4)
    eyes(m, 0.075, -0.316, 0.65, 0.023)
    # round 2: scale sheen bands, belly plates, head plates
    for i in range(4, 34, 3):
        p = points[i]
        m.ball((p.x, p.y, p.z + 0.045), (0.055 if boa else 0.04, 0.05, 0.03),
               tint(color, 1.35 if i % 2 else 0.8), 6, 4)
    for s in (-1, 1):
        m.ball((s * 0.06, -0.26, 0.68), (0.045, 0.06, 0.03), tint(color, 1.3), 6, 4)
    m.ball((0, -0.3, 0.58), (0.07, 0.08, 0.035), tint(color, 0.75), 7, 4)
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
    for j in range(4):
        m.tube([(-0.2, -0.12 + j * 0.08, 0.34), (0, -0.16 + j * 0.08, 0.37), (0.2, -0.12 + j * 0.08, 0.34)], 0.014, tint(CORAL, 0.72), 4)
    eyes(m, 0.097, -0.15, 0.403, 0.043)
    # round 2: carapace bumps, claw teeth, leg joints, mouthparts
    for i in range(18):
        a = i * 2.4
        m.ball((0.2 * cos(a), 0.15 * sin(a), 0.35), 0.028, tint(CORAL, 1.25 if i % 2 else 0.8), 5, 3)
    for s in (-1, 1):
        for j in range(4):
            m.tube([(s * (0.3 + j * 0.015), -0.24, 0.44 + j * 0.02),
                    (s * (0.34 + j * 0.015), -0.3, 0.48 + j * 0.02)], [0.016, 0.003], CREAM, 4)
        for j in range(3):
            m.ball((s * 0.36, j * 0.15 - 0.13, 0.16), 0.045, tint(CORAL, 0.82), 6, 4)
        m.tube([(s * 0.05, -0.2, 0.16), (s * 0.09, -0.3, 0.1)], [0.025, 0.008], tint(CORAL, 0.9), 5)
    return m


def shark():
    """Scarred reef shark: gill slits, teeth, notched fins, countershading."""
    m = Shape(55)
    m.ball((0, 0, 0.02), (0.32, 1.075, 0.392), '487484', 14, 8)
    m.ball((0, -0.233, -0.115), (0.295, 0.68, 0.26), 'D7EACF', 12, 7)
    # Snout taper and jaw
    m.ball((0, -0.92, -0.02), (0.2, 0.3, 0.24), '527F8F', 10, 6)
    m.ball((0, -0.88, -0.2), (0.17, 0.26, 0.1), 'D7EACF', 9, 5)
    # Mouth line with triangular teeth
    for side in (-1, 1):
        m.tube([(side * 0.02, -1.08, -0.14), (side * 0.17, -0.88, -0.16),
                (side * 0.21, -0.68, -0.13)], 0.014, '2C3E46', 5)
        for k in range(6):
            t = k / 5
            x, y = side * (0.05 + 0.13 * t), -1.02 + 0.3 * t
            m.patch([(x - 0.018, y, -0.15), (x + 0.018, y, -0.15), (x, y + 0.03, -0.21)], 'F2EAD2')
        # Gill slits
        for k in range(4):
            y = -0.52 + k * 0.09
            m.tube([(side * 0.29, y, 0.16), (side * 0.315, y + 0.03, -0.05),
                    (side * 0.27, y, -0.22)], 0.012, '355468', 4)
        # Pectoral fin with pale trailing edge
        m.tube([(0, 0, 0), (side * 0.774, 0.31, -0.047)], [0.178, 0.004], '355468', 5)
        m.tube([(side * 0.3, 0.12, -0.03), (side * 0.74, 0.3, -0.045)], [0.05, 0.006], '7FA3AD', 4)
        # Tail fin lobes
        m.tube([(0, 0.743, 0), (0, 1.351, side * 0.403)], [0.185, 0.011], '355468', 5)
    # Dorsal fin, scarred notch, small second dorsal and anal fin
    m.tube([(0, 0.074, 0.285), (0, 0.367, 0.831)], [0.19, 0.007], '355468', 5)
    m.tube([(0, 0.3, 0.68), (0, 0.42, 0.6)], [0.03, 0.01], 'D7EACF', 4)
    m.tube([(0, 0.62, 0.24), (0, 0.78, 0.44)], [0.09, 0.006], '355468', 5)
    m.tube([(0, 0.66, -0.22), (0, 0.8, -0.4)], [0.08, 0.006], '527F8F', 5)
    # Lateral line and old bite scars
    for side in (-1, 1):
        m.tube([(side * 0.31, -0.45, 0.05), (side * 0.32, 0.1, 0.06),
                (side * 0.2, 0.65, 0.04)], 0.009, '7FA3AD', 4)
    for k in range(3):
        y = -0.1 + k * 0.09
        m.tube([(0.3, y, 0.18 - k * 0.05), (0.315, y + 0.14, 0.1 - k * 0.05)], 0.01, 'C9D8C8', 4)
    # Countershading bands, nostrils, ampullae pores, fin trailing edges,
    # tail keel, denticle speckle and a lower tooth row.
    for side in (-1, 1):
        for k in range(3):
            z = 0.14 - k * 0.13
            m.tube([(side * 0.3, -0.6, z), (side * 0.325, 0.0, z + 0.02),
                    (side * 0.22, 0.6, z)], 0.016, ['5E8B9A', '8FB4BC', 'C4DCD2'][k], 4)
        m.ball((side * 0.09, -1.12, -0.06), 0.022, '2C3E46', 6, 4)
        for k in range(6):
            a = k * 1.05
            m.ball((side * (0.13 + 0.05 * sin(a)), -1.02 + 0.07 * cos(a), -0.1 + 0.05 * sin(a * 2)),
                   0.011, '355468', 5, 3)
        m.tube([(side * 0.2, 0.16, -0.05), (side * 0.76, 0.32, -0.05)], [0.035, 0.004], 'D7EACF', 4)
        m.tube([(side * 0.28, 0.55, 0.0), (side * 0.16, 0.95, 0.0)], [0.03, 0.01], '7FA3AD', 4)
        for k in range(8):
            y = -0.35 + k * 0.13
            m.ball((side * (0.315 - 0.012 * k), y, 0.12 - 0.02 * (k % 3)), 0.02,
                   '5E8B9A' if k % 2 else '8FB4BC', 5, 3)
    for k in range(5):
        x = (k - 2) * 0.06
        m.tube([(x, -0.98, -0.24), (x, -1.0, -0.15)], [0.02, 0.003], CREAM, 4)
    m.tube([(0, 0.1, 0.42), (0, 0.34, 0.78)], [0.05, 0.008], '7FA3AD', 4)
    eyes(m, 0.19, -0.82, 0.06, 0.04)
    for j in range(4):
        for s in (-1, 1):
            m.tube([(s * 0.3, -0.55 + j * 0.09, -0.12), (s * 0.32, -0.5 + j * 0.09, 0.18)], 0.014, '2E4A56', 4)
    for j in range(7):
        x = (j - 3) * 0.07
        m.tube([(x, -1.02, -0.08), (x, -1.06, -0.2)], [0.026, 0.003], CREAM, 4)
        # round 2: skin denticle sheen, nostrils, fin ray lines
    for i in range(16):
        y = -0.7 + i * 0.09
        for s in (-1, 1):
            m.ball((s * (0.3 - abs(y) * 0.08), y, 0.16 - abs(y) * 0.05), 0.032,
                   tint('487484', 1.3 if i % 2 else 0.85), 5, 3)
    for s in (-1, 1):
        m.ball((s * 0.08, -1.12, -0.04), 0.026, '2C3E46', 6, 4)
        for j in range(4):
            m.tube([(s * 0.12, 0.05 + j * 0.05, -0.02), (s * (0.55 + j * 0.05), 0.24 + j * 0.03, -0.045)],
                   0.008, '527F8F', 4)
    return m
