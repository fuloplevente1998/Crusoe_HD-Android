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
    return m


def shell(kind):
    m = Shape()
    if kind == 'scallop':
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
        for i in range(27):

            def turn(j):
                r = 0.018 + j * 0.009
                return (r * cos(0.5 * j), -0.174, 0.246 + r * 0.75 * sin(0.5 * j))

            m.tube([turn(i), turn(i + 1)], 0.014 + 0.0019 * i, tint(paint, 0.76 + 0.18 * sin(i)), 5)
    return m


def clothes(kind):
    m = Shape()
    i = int(kind[-1])
    paint = ['A16A43', 'C6B58B', '7D3841', 'DDD3B6'][i]
    if kind.startswith('top'):
        m.box((0, 0, 0.081), (0.53, 0.69, 0.152), paint, 0.047)
        for s in (-1, 1):
            m.tube([(s * 0.176, 0.246, 0.089), (s * 0.393, -0.071, 0.081)], [0.122, 0.086], paint)
        m.ball((0, 0.291, 0.147), (0.109, 0.087, 0.031), '39342C')
        m.box((0, -0.06, 0.166), (0.022, 0.543, 0.018), ROPE)
        if i:
            for j in range(4):
                m.ball((0.054, 0.102 - j * 0.115, 0.17), 0.018, STEEL, 6, 3)
    elif kind.startswith('pants'):
        m.box((0, 0.216, 0.077), (0.54, 0.24, 0.14), paint, 0.05)
        for s in (-1, 1):
            m.box((s * 0.149, -0.139, 0.07), (0.237, 0.528, 0.135), paint, 0.045)
        m.box((0, 0.24, 0.151), (0.54, 0.044, 0.023), WOOD)
    elif kind.startswith('shoes'):
        for s in (-1, 1):
            x = s * 0.175
            m.box((x, 0, 0.047), (0.288, 0.59, 0.09), WOOD, 0.042)
            m.ball((x, -0.09, 0.14), (0.142, 0.201, 0.106), paint)
            m.tube([(x, 0.119, 0.078), (x, 0.119, 0.331)], 0.133, paint)
            m.tube([(x, 0.119, 0.33), (x, 0.119, 0.338)], 0.092, DARK)
    else:
        m.tube([(0, 0, 0.02), (0, 0, 0.073)], 0.452, paint, 16)
        m.tube([(0, 0, 0.07), (0, 0, 0.12), (0, 0, 0.34)], [0.27, 0.272, 0.215], [WOOD, paint], 14)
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
    elif kind in ('sail', 'fabric'):
        paint = 'F8E2AC'
        for i in range(3):
            m.box((0, 0, 0.064 + 0.109 * i), (0.88, 0.636, 0.12), tint(paint, 1 - 0.092 * (i % 2)), 0.051)
        for y in (-0.196, 0.196):
            m.box((0, y, 0.346), (0.87, 0.026, 0.021), ROPE)
    elif kind == 'hide':
        for j in range(16):

            def hidePoint(k):
                return radial(k * tau / 16) * (0.48 if k % 2 else 0.35) + UP * 0.043

            m.patch([(0, 0, 0.117), hidePoint(j), hidePoint(j + 1)], 'BD8555')
    elif kind == 'planks':
        for i in range(2):
            m.box((0, 0, 0.073 + i * 0.145), (1.2, 0.41, 0.136), [WOOD, DECK][i], 0.014, 0.11 * i)
    elif kind in ('stick', 'hatchet', 'pole'):
        m.tube([(-0.62, 0, 0.074), (0.6, 0, 0.084)], [0.067, 0.041], WOOD, 8)
        if kind == 'hatchet':
            m.ball((0.432, -0.059, 0.103), (0.185, 0.218, 0.103), '778080', 7, 4)
            for x in (0.334, 0.38, 0.426, 0.472):
                m.tube([(x, -0.151, 0.04), (x + 0.037, 0, 0.232), (x, 0.136, 0.04)], 0.022, ROPE, 5)
        if kind == 'pole':
            m.tube([(0.6, 0, 0.084), (0.41, -0.49, 0.051), (0.31, -0.479, 0.064)], 0.016, STEEL, 5)
    elif kind == 'bow':
        m.tube(
            [(0.42 * cos(i * pi / 12), 0.69 * sin(i * pi / 12) - 0.29, 0.061) for i in range(13)], 0.042, WOOD
        )
        m.tube([(-0.42, -0.29, 0.061), (0.42, -0.29, 0.061)], 0.011, CREAM, 4)
    elif kind == 'quiver':
        for x in (-0.14, 0, 0.14):
            m.tube([(x, -0.4, 0.051), (x, 0.47, 0.051)], 0.026, WOOD, 5)
            m.patch([(x - 0.064, 0.32, 0.052), (x + 0.064, 0.32, 0.052), (x, 0.499, 0.052)], STEEL)
            m.box((x, -0.33, 0.051), (0.102, 0.121, 0.046), CREAM)
    elif kind == 'net':
        m.tube([(0, -0.783, 0.107), (0, -0.172, 0.22)], 0.047, WOOD)
        m.tube([radial(tau * i / 18) * 0.362 + UP * 0.216 for i in range(19)], 0.032, DECK, 6)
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
    elif kind in ('cottonYarn', 'woolYarn', 'wool'):
        paint = {'cottonYarn': 'F4E4C1', 'woolYarn': 'C6A48B', 'wool': 'DBB78F'}[kind]
        m.ball((0, 0, 0.243), (0.296, 0.32, 0.239), paint)
        if kind == 'wool':
            for i in range(9):
                m.ball(radial(i * tau / 9) * 0.209 + UP * 0.19, 0.16, tint(paint, 0.98 + 0.08 * sin(i)), 7, 4)
            return m
        for i in range(7):
            y = (i - 3) * 0.07
            m.tube(
                [(-0.207, y + 0.05, 0.361), (0, y, 0.493 - y * y), (0.207, y - 0.043, 0.361)],
                0.022,
                tint(paint, 0.84),
                5,
            )
    elif kind == 'pebbles':
        for x, y, r in [(0, 0.12, 0.246), (-0.223, -0.135, 0.145), (0.197, -0.129, 0.134)]:
            m.ball((x, y, r * 0.76), (r, r, r * 0.81), 'BBC0BC', 8, 5, wobble=0.115)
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
    else:
        raise ValueError(kind)
    return m
