"""Camp furniture in ItemArt proportions. Blender Z is up, -Y faces the player."""

from math import sin, cos, pi, tau
from mesh import Shape, UP, tint
from flora import radial
from props import WOOD, DARK, ROPE, CREAM, STEEL, DECK

CAMP = "tent cabin bed hearth weavingFrame barrel rug spit doubleBed clayPot wheel loom"
LINEN = 'EED6A5'


def tent(m, coastal=False):
    # A sagging ridge and scalloped cloth panels, with a folded open entrance.
    m.box((0, 0, 0.057), (1.84, 1.87, 0.096), '80502B')
    m.box((0, -0.09, 0.12), (1.32, 1.62, 0.05), 'BC823B')
    m.ball((0, 0.51, 0.21), (0.56, 0.26, 0.12), 'CEB589')
    m.patch([(-1, 0.95, 0.09), (0, 0.95, 1.76), (1, 0.95, 0.09)], '392114')
    # Cool interior behind the sunlit flaps, plus a bedroll at the threshold.
    m.patch([(-0.81, -0.39, 0.142), (0, -0.39, 1.62), (0.81, -0.39, 0.142)], '39221B')
    m.tube([(-0.44, -0.56, 0.258), (0.44, -0.56, 0.258)], 0.114, '985536')
    for x in (-0.28, 0.28):
        m.tube([(x - 0.026, -0.56, 0.258), (x + 0.026, -0.56, 0.258)], 0.124, ROPE)
    m.box((0.62, -0.72, 0.92), (0.34, 0.03, 0.3), 'C9A86B', 0.01)
    for j in range(5):
        m.tube([(0.48 + j * 0.07, -0.745, 0.8), (0.5 + j * 0.07, -0.745, 0.86)], 0.01, ROPE, 4)
    m.tube([(0, -1.18, 1.84), (0, 1.18, 1.84)], 0.059, WOOD)
    for s in (-1, 1):
        for end in (-1, 1):
            y = end * 1.026
            m.tube([(s * 1.03, y, 0.039), (-s * 0.16, y + s * 0.054, 2.084)], [0.066, 0.047], WOOD, 8, 0.14)
            if not coastal:
                m.tube([(s * 1.15, y, 0.016), (s * 1.222, y, 0.28)], 0.046, DARK, 6)
            m.tube([(s * 0.62, y, 0.79), (s * 1.192, y, 0.19)], 0.019, ROPE, 5)
            m.ball((s * 1.065, 0.79 * y, 0.108), (0.173, 0.15, 0.12), '908169', 7, 4)
        for k in range(3):
            y = (k - 1) * 0.35
            m.tube([(s * 1.063, y, 0.065), (s * 1.207, y, 0.29)], 0.046, WOOD, 6)
            m.tube([(s * 0.81, y, 0.48), (s * 1.14, y, 0.189)], 0.017, ROPE, 5)
        for k in range(12):

            def seam(j, t):
                y = j / 6 - 1
                sag = (1 - y * y) * 0.071
                if coastal:
                    sag *= 1.65 + s * 0.44
                    sag += 0.039 * t * sin(j * 1.6 + s)
                    # The anchored hem sits above the sand even at the lowest fold.
                    sag = min(sag, .084 + .12 * (1 - t))
                x = 1.077 * t - (0.07 + 0.041 * cos(j * pi)) * sin(pi * t)
                return (s * (x + 0.016), y, 1.817 - 1.674 * t - sag + 0.036 * t * sin(j * 2))

            for a, b in ((0, 0.31), (0.31, 0.75), (0.75, 1)):
                fabric = tint('FFE8B7', (0.98 if k % 2 else 0.91) - 0.055 * b)
                if coastal:
                    fabric = tint(
                        ['FFF1CB', 'F5DDAE', 'D4B481'][int(a > 0) + int(a > 0.5)], 0.94 + 0.072 * sin(k * 2.7)
                    )
                m.patch(
                    [seam(k, a), seam(k + 1, a), seam(k + 1, b), seam(k, b)],
                    fabric,
                )
            if k % 4 == 0:
                m.tube([seam(k, t) for t in (0, 0.31, 0.75, 1)], 0.016, 'BC8A51', 5)
            m.tube([seam(k, 1), seam(k + 1, 1)], 0.018, '995E33', 5)
        ridge, tie, edge = (0, -1.018, 1.79), (s * 0.59, -1.09, 0.61), (s * 0.98, -1.02, 0.087)
        m.patch([ridge, (s * 0.05, -1.051, 1.35), tie, edge], 'D4AA71')
        m.patch([tie, (s * 0.435, -1.07, 0.116), edge], 'FCE3A7')
        m.tube([ridge, tie, edge], 0.026, CREAM)
        m.tube([(s * 0.52, -1.11, 0.61), (s * 0.73, -1.11, 0.61)], 0.043, WOOD)
        for i in range(3):
            m.tube([(-0.093, s * 1.057, 1.73 + i * 0.044), (0.093, s * 1.057, 1.73 + i * 0.044)], 0.032, ROPE)
        for i in range(6):
            m.tube(
                [(s * 0.43, -0.77, 0.145), (s * (0.33 + 0.053 * i), -1.18 + 0.04 * sin(i), 0.03)],
                0.021,
                'D6AA54',
                5,
            )


def cabin(m):
    for i in range(7):
        z = 0.1 + 0.19 * i
        for s in (-1, 1):
            m.tube([(s * 0.96, -1, z), (s * 0.96, 1, z)], 0.108, WOOD, 8)
            m.tube([(-1.04, 0.89, z), (1.04, 0.89, z)], 0.106, DECK, 8)
            m.tube([(s * (0.32 if i < 5 else 0), -0.9, z), (s * 1.04, -0.9, z)], 0.104, DECK, 8)
    m.box((0, -0.8, 0.47), (0.67, 0.043, 0.94), '482D22')
    for s in (-1, 1):
        m.patch([(-1, s * 0.93, 1.3), (1, s * 0.93, 1.3), (0, s * 0.93, 2.1)], WOOD)
        m.tube([(0, s * 1.084, 2.14), (s * 1.23, s * 1.084, 1.21)], 0.044, ROPE)
        for j in range(6):
            x = (j + 0.5) / 6
            m.box(
                (s * x * 1.235, 0, 2.12 - 0.91 * x), (0.248, 2.2, 0.085), tint('78472A', 1 + 0.04 * j), 0.02
            )
    for s in (-1, 1):
        for j in range(9):
            y = -1 + j * 0.25
            m.tube([(s * 0.15, y, 2.02), (s * 1.2, y, 1.28)], 0.028, tint('8A5A34', 0.9 + j * 0.02), 5)
    m.box((0.55, -0.92, 1.05), (0.34, 0.04, 0.34), 'FFE8B7')
    m.box((0.55, -0.95, 1.05), (0.05, 0.03, 0.34), WOOD)
    m.box((0.55, -0.95, 1.05), (0.34, 0.03, 0.05), WOOD)
    m.tube([(0, -1.15, 2.14), (0, 1.15, 2.14)], 0.078, DARK)


def bed(m, double):
    w = 1.82 if double else 1.11
    for s in (-1, 1):
        for end in (-1, 1):
            x, y = s * w * 0.47, end * 0.89
            m.tube([(x, y, 0), (x, y, 0.85 if end > 0 else 0.6)], 0.078, WOOD)
            m.ball((x, y, 0.85 if end > 0 else 0.6), 0.084, DECK, 6, 4)
        m.box((s * w * 0.47, 0, 0.43), (0.09, 1.84, 0.22), WOOD)
        m.box((0, s * 0.89, 0.44), (w, 0.12, 0.19), DECK)
    m.box((0, 0.885, 0.675), (w, 0.09, 0.26), WOOD)
    m.box((0, 0, 0.55), (w - 0.06, 1.68, 0.23), LINEN, 0.104)
    for x in (-0.43, 0.43) if double else (0,):
        m.box((x, 0.54, 0.717), (0.7, 0.44, 0.155), STEEL, 0.067)
    m.box((0, -0.36, 0.661), (w, 0.93, 0.079), CREAM, 0.035)
    for y in (-0.72, -0.66):
        m.box((0, y, 0.703), (w - 0.055, 0.035, 0.01), 'C79B62')
    # Woven blanket stripes, pillow seams and lashed post joints.
    for i, paint in enumerate(('AC5037', '458F81', 'C79B62', 'AC5037')):
        m.box((0, -0.62 + i * 0.18, 0.705), (w - 0.08, 0.07, 0.012), paint)
    for s in (-1, 1):
        for end in (-1, 1):
            x, y = s * w * 0.47, end * 0.89
            for j in range(3):
                m.tube([(x, y, 0.36 + j * 0.05), (x, y, 0.39 + j * 0.05)], 0.09, ROPE, 8)


def workshop(m, kind):
    loom = kind == 'loom'
    wheel = kind == 'wheel'
    w, h = (1.58, 1.62) if loom else (1.22, 1.31)
    for s in (-1, 1):
        x = s * w / 2
        m.box((x, 0, h / 2), (0.13, 0.14, h), WOOD)
        m.box((x, 0, 0.066), (0.16, 0.76, 0.13), WOOD)
    for z in (0.19, h - 0.08):
        m.tube([(-w * 0.5 - 0.16, 0, z), (w * 0.5 + 0.16, 0, z)], 0.086, ROPE)
    if wheel:
        m.tube([(0, -0.19, 0), (0, -0.19, 0.7)], 0.118, WOOD)
        m.tube([(0, -0.19, 0.65), (0, -0.19, 0.735)], 0.486, STEEL, 16)
        m.loft(
            [(0, -0.19, z, r, r) for z, r in [(0.74, 0.12), (0.85, 0.21), (0.96, 0.14), (1, 0.16)]], 'B6693A'
        )
        m.tube([(0, -0.19, 1), (0, -0.19, 1.01)], 0.12, DARK)
        for i in range(8):  # wheel spokes and wet clay throwing rings
            a = tau * i / 8
            m.tube([(0, -0.19, 0.69), (0.42 * cos(a), -0.19 + 0.42 * sin(a), 0.69)], 0.022, WOOD, 5)
        for z, r in ((0.8, 0.185), (0.9, 0.2), (0.97, 0.155)):
            m.tube([(0, -0.19, z), (0, -0.19, z + 0.012)], r, 'D08A55', 12)
    else:
        for i in range(11):
            x = (i - 5) * (w - 0.29) / 10
            m.tube([(x, 0, 0.2), (x, 0, h - 0.08)], 0.019, LINEN, 5)
        for i in range(7 if loom else 3):
            z = h * 0.39 + i * 0.095
            m.box((0, -0.018, z), (w - 0.12, 0.056, 0.075), '609D81' if loom else 'B9684C')
        m.tube([(-0.3, -0.12, h * 0.55), (0.3, -0.12, h * 0.55)], [0.02, 0.05, 0.02], DECK, 6)
        if loom:
            m.box((0, -0.53, 0.39), (1.2, 0.31, 0.11), DECK)
            for x in (-0.48, 0.48):
                m.box((x, -0.53, 0.19), (0.11, 0.23, 0.38), WOOD)


def vessel(m, barrel):
    if barrel:
        heights = [(0, 0.42), (0.18, 0.48), (0.56, 0.51), (0.94, 0.48), (1.12, 0.42)]
        m.loft([(0, 0, z, r, r) for z, r in heights], WOOD, 16, 0.14)
        for i in range(16):
            m.tube([radial(tau * i / 16) * r + UP * z for z, r in heights], 0.009, DARK, 4)
        for z in (0.2, 0.91):
            m.tube([(0, 0, z - 0.045), (0, 0, z + 0.045)], 0.498, STEEL, 16)
        m.tube([(0, 0, 1.12), (0, 0, 1.14)], 0.4, ROPE, 16)
        m.tube([(0.18, 0, 1.13), (0.18, 0, 1.2)], 0.07, DARK, 10)
        for j in range(8):
            a = tau * j / 8
            m.ball(radial(a) * 0.5 + UP * 0.56, 0.022, STEEL, 6, 4)
    else:
        heights = [(0, 0.28), (0.11, 0.42), (0.38, 0.47), (0.64, 0.39), (0.71, 0.445), (0.76, 0.44)]
        m.loft([(0, 0, z, r, r) for z, r in heights], 'B8693C', 16)
        m.tube([(0, 0, 0.76), (0, 0, 0.767)], 0.38, '533222', 16)
        for s in (-1, 1):
            m.tube([(s * 0.39, -0.11, 0.56), (s * 0.59, 0, 0.49), (s * 0.39, 0.11, 0.56)], 0.048, WOOD)
        # Incised bands, soot foot and a repaired crack laced with cord.
        for z, r in ((0.24, 0.465), (0.52, 0.435), (0.7, 0.45)):
            m.tube([(0, 0, z), (0, 0, z + 0.018)], r, '8A4B2A', 16)
        m.tube([(0, 0, 0.01), (0, 0, 0.09)], 0.36, '3A2A24', 14)
        for j in range(4):
            z = 0.28 + j * 0.1
            m.tube([(-0.07, -0.455, z), (0.07, -0.455, z + 0.05)], 0.014, ROPE, 4)


def camp(kind):
    m = Shape(37)
    if kind == 'tent':
        tent(m)
    elif kind == 'cabin':
        cabin(m)
    elif kind in ('bed', 'doubleBed'):
        bed(m, kind == 'doubleBed')
    elif kind in ('weavingFrame', 'loom', 'wheel'):
        workshop(m, kind)
    elif kind in ('barrel', 'clayPot'):
        vessel(m, kind == 'barrel')
    elif kind == 'rug':
        for i, (w, d, color) in enumerate([(1.91, 1.34, 'AC5037'), (1.62, 1, LINEN), (1.46, 0.34, '458F81')]):
            m.box((0, 0, 0.022 + 0.021 * i), (w, d, 0.026), color)
        for s in (-1, 1):
            for j in range(13):
                m.tube([(s * 0.94, 0.1 * (j - 6), 0.022), (s * 1.074, 0.1 * (j - 6), 0.021)], 0.02, LINEN, 4)
                m.ball((s * 0.96, 0.1 * (j - 6), 0.03), 0.028, 'AC5037', 5, 3)
        # Hand-woven diamond medallion and border stripes.
        for i in range(5):
            x = -0.6 + i * 0.3
            m.patch([(x, -0.22, 0.075), (x + 0.14, 0, 0.075), (x, 0.22, 0.075), (x - 0.14, 0, 0.075)],
                    'AC5037' if i % 2 else '458F81')
        for y in (-0.52, 0.52):
            m.box((0, y, 0.07), (1.55, 0.05, 0.012), 'C79B62')
    elif kind == 'hearth':
        m.tube([(0, 0, 0.01), (0, 0, 0.1)], 0.52, DARK)
        for i in range(11):
            m.ball(
                radial(i * tau / 11) * 0.605 + UP * 0.136,
                (0.184, 0.174, 0.144),
                ['756559', 'AB8B6C', '918778'][i % 3],
                7,
                4,
                wobble=0.073,
            )
        for i in range(6):
            axis = radial(i * tau / 6)
            m.tube([axis * 0.47 + UP * 0.12, axis * 0.044 + UP * 0.64], [0.08, 0.054], WOOD, 7)
            m.ball(axis * 0.28 + UP * 0.14, 0.077, 'F45018', 6, 4)
            m.ball(axis * 0.16 + UP * 0.12, 0.05, 'FFB03A', 6, 4)
        m.ball((0, 0, 0.11), (0.34, 0.34, 0.05), '6B5A4E', 10, 5, wobble=0.15)
    elif kind == 'spit':
        for s in (-1, 1):
            x = s * 0.74
            m.tube([(x, 0, 0), (x, 0, 1.11)], 0.065, WOOD)
            m.tube([(x, 0, 0.78), (x, 0.16, 1.08)], 0.057, WOOD)
        m.tube([(-0.96, 0, 0.979), (0.96, 0, 0.979)], 0.033, STEEL)
        m.ball((0, 0, 0.9), (0.4, 0.226, 0.223), 'AC5830')
        for s in (-1, 1):  # lashed forks, crank handle, scored roast
            for j in range(3):
                m.tube([(s * 0.74, 0, 0.72 + j * 0.05), (s * 0.74, 0, 0.75 + j * 0.05)], 0.075, ROPE, 7)
        m.tube([(0.96, 0, 0.979), (1.08, 0, 0.86), (1.08, 0.14, 0.86)], 0.028, WOOD, 6)
        for j in range(5):
            x = -0.28 + j * 0.14
            m.tube([(x, -0.2, 1.02), (x + 0.05, 0.2, 1.02)], 0.014, '6E3520', 4)
    else:
        raise ValueError(kind)
    return m
