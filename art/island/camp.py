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

    if double:
        for i in range(7):  # headboard slats and a folded second blanket
            x = -0.72 + i * 0.24
            m.tube([(x, 0.9, 0.55), (x, 0.9, 1.02)], 0.035, tint(WOOD, 0.9 + 0.06 * (i % 3)), 6)
        m.tube([(-0.85, 0.9, 1.04), (0.85, 0.9, 1.04)], 0.045, DECK, 7)
        m.box((0.34, -0.05, 0.735), (0.95, 0.62, 0.055), '458F81', 0.03)
        for j in range(6):
            m.tube([(-0.08 + j * 0.16, -0.34, 0.77), (-0.04 + j * 0.16, 0.22, 0.77)], 0.011, LINEN, 4)
        for x in (-0.43, 0.43):  # pillow piping
            m.tube([(x - 0.34, 0.34, 0.79), (x + 0.34, 0.34, 0.79)], 0.018, 'C79B62', 5)
        m.box((-0.55, -0.78, 0.72), (0.42, 0.3, 0.04), 'AC5037', 0.02)  # worn patch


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

    if wheel:
        m.tube([(0, -0.19, 0.12), (0.34, -0.52, 0.08)], [0.035, 0.028], WOOD, 6)  # treadle arm
        m.box((0.42, -0.58, 0.07), (0.34, 0.2, 0.045), DECK, 0.015)  # pedal
        m.tube([(0, -0.19, 0.7), (0, -0.19, 0.76)], 0.5, tint(STEEL, 0.78), 18)
        for i in range(12):
            a = tau * i / 12
            m.ball((0.47 * cos(a), -0.19 + 0.47 * sin(a), 0.73), 0.024, DARK, 5, 3)
        m.ball((0.48, -0.45, 0.16), (0.17, 0.17, 0.15), 'B6693A', 8, 5, wobble=0.12)  # clay lump
        m.tube([(0.48, -0.45, 0.3), (0.48, -0.45, 0.36)], 0.11, '8A5A3A', 10)
        for j in range(4):  # trimming tools on the frame
            m.tube([(-0.5 + j * 0.09, -0.3, 0.32), (-0.46 + j * 0.09, -0.18, 0.42)], 0.014, WOOD, 4)
        for z, r in ((0.83, 0.2), (0.93, 0.17)):
            m.tube([(0, -0.19, z), (0, -0.19, z + 0.014)], r, 'E0A878', 14)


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

    if not barrel:
        m.tube([(0, 0, 0.745), (0, 0, 0.8)], 0.365, 'C97A45', 16)  # stew surface
        for x, y, r in [(-0.15, 0.08, 0.07), (0.12, -0.1, 0.055), (0.05, 0.18, 0.045), (-0.05, -0.2, 0.05)]:
            m.ball((x, y, 0.81), r, 'E8B978', 7, 4)  # bubbles / dumplings
        for i in range(10):
            a = tau * i / 10
            m.ball((0.42 * cos(a), 0.42 * sin(a), 0.78), 0.028, tint('B8693C', 0.8 + 0.08 * (i % 3)), 5, 3)  # rim chips
        m.tube([(0.18, 0.12, 0.78), (0.52, 0.34, 1.08)], [0.028, 0.022], WOOD, 6)  # ladle
        m.ball((0.56, 0.37, 1.1), (0.09, 0.09, 0.045), DECK, 8, 5)
        for s in (-1, 1):
            for j in range(3):
                m.tube([(s * (0.5 + j * 0.035), -0.07, 0.52), (s * (0.5 + j * 0.035), 0.07, 0.52)], 0.016, ROPE, 4)
        for i in range(14):  # incised zigzag band
            a = tau * i / 14
            m.tube([(0.455 * cos(a), 0.455 * sin(a), 0.36), (0.455 * cos(a + 0.22), 0.455 * sin(a + 0.22), 0.44)], 0.011, '6E3E24', 4)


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
    # round 2 detail (IDs 9,10,15,16,34,50)
    if kind == 'tent':
        for s in (-1, 1):
            for j in range(7):  # cloth fold shading + hem weights
                y = -0.85 + j * 0.28
                m.tube([(s * 0.25, y, 1.62), (s * 1.02, y, 0.22)], 0.014,
                       tint('FFE8B7', 0.82 + j % 2 * 0.1), 4)
                m.ball((s * 1.08, y, 0.1), 0.045, '908169', 6, 4, wobble=0.15)
            for j in range(5):  # entrance flap stitches
                m.tube([(s * (0.15 + j * 0.14), -1.06, 1.25 - j * 0.2),
                        (s * (0.22 + j * 0.14), -1.06, 1.18 - j * 0.2)], 0.011, ROPE, 4)
        m.tube([(-0.5, -0.75, 0.14), (0.5, -0.75, 0.14)], 0.05, '6E8F5A', 8)  # ground mat roll
    elif kind == 'cabin':
        for s in (-1, 1):
            for j in range(10):  # thatch strand rows
                y = -1.05 + j * 0.22
                m.tube([(s * 0.12, y, 2.08), (s * 1.24, y, 1.24)], 0.016,
                       tint('8A5A34', 0.85 + j % 3 * 0.12), 4)
            for j in range(6):  # log end rings on side walls
                z = 0.2 + j * 0.19
                m.tube([(s * 0.97, -1.02, z), (s * 0.97, -1.06, z)], 0.07, 'E8B978', 9)
                m.tube([(s * 0.97, -1.06, z), (s * 0.97, -1.08, z)], 0.04, 'B97A45', 8)
        for j in range(5):  # door planks + handle + step stones
            x = -0.26 + j * 0.13
            m.tube([(x, -0.93, 0.06), (x, -0.93, 0.88)], 0.012, DARK, 4)
        m.ball((0.24, -0.96, 0.5), 0.04, STEEL, 7, 5)
        for j in range(3):
            m.ball((-0.3 + j * 0.3, -1.25, 0.05), (0.17, 0.14, 0.06), '908169', 7, 4, wobble=0.14)
    elif kind == 'bed':
        for j in range(6):  # mattress tufting + blanket fringe
            x = -0.4 + j * 0.16
            m.ball((x, 0.25, 0.675), 0.028, tint(LINEN, 0.85), 5, 3)
            m.tube([(x, -0.84, 0.66), (x + 0.03, -0.98, 0.58)], 0.012, 'C79B62', 4)
        for j in range(4):  # pillow seam stitches
            m.tube([(-0.3 + j * 0.2, 0.34, 0.8), (-0.24 + j * 0.2, 0.4, 0.8)], 0.01, ROPE, 4)
    elif kind == 'hearth':
        for i in range(12):  # ash bed, ember glow spots, charred log ends
            a = i * 2.4
            m.ball(radial(a) * 0.3 + UP * 0.13, (0.09, 0.08, 0.04),
                   ['8A7A6A', 'F45018', 'FFB03A'][i % 3], 6, 4, wobble=0.15)
            m.ball(radial(a) * 0.58 + UP * 0.2, (0.08, 0.07, 0.06), '5E5248', 6, 4, wobble=0.16)
        for j in range(5):
            a = tau * j / 5
            m.tube([radial(a) * 0.42 + UP * 0.16, radial(a) * 0.1 + UP * 0.5], 0.02, '2E211C', 5)
    elif kind == 'weavingFrame':
        for j in range(8):  # warp threads + woven rows + hanging yarn
            x = -0.55 + j * 0.157
            m.tube([(x, -0.03, 0.22), (x, -0.03, 1.2)], 0.009, tint(LINEN, 0.9), 4)
            m.ball((x, -0.06, 0.62 + 0.05 * (j % 3)), 0.035, ['B9684C', '609D81', 'C79B62'][j % 3], 6, 4)
        m.tube([(0.55, -0.1, 1.1), (0.72, -0.16, 0.7), (0.66, -0.2, 0.4)], 0.014, 'B9684C', 4)
    elif kind == 'barrel':
        for i in range(12):  # stave grain + hoop rivets + lid planks
            a = tau * i / 12
            m.tube([radial(a) * 0.5 + UP * 0.15, radial(a) * 0.515 + UP * 0.6,
                    radial(a) * 0.49 + UP * 1.0], 0.01, tint(WOOD, 0.78 + i % 3 * 0.1), 4)
            m.ball(radial(a) * 0.51 + UP * (0.2 if i % 2 else 0.91), 0.026, STEEL, 5, 3)
        for j in range(4):
            x = -0.3 + j * 0.2
            m.tube([(x, -0.34, 1.145), (x, 0.34, 1.145)], 0.012, DARK, 4)

    if kind == 'rug':
        for i in range(9):  # woven border diamonds, worn patch, curled corner
            x = -0.8 + i * 0.2
            for y in (-0.58, 0.58):
                m.patch([(x, y - 0.07, 0.082), (x + 0.08, y, 0.082), (x, y + 0.07, 0.082), (x - 0.08, y, 0.082)], '458F81' if i % 2 else 'C79B62')
        m.box((0.52, 0.28, 0.085), (0.34, 0.26, 0.018), '8A6F52', 0.01)
        for j in range(5):
            m.tube([(0.38 + j * 0.07, 0.16, 0.1), (0.41 + j * 0.07, 0.22, 0.1)], 0.009, LINEN, 4)
        m.patch([(0.78, -0.62, 0.06), (0.98, -0.62, 0.16), (0.98, -0.42, 0.06)], 'AC5037')
        for j in range(17):
            x = -0.88 + j * 0.11
            m.tube([(x, -0.66, 0.045), (x + 0.02, -0.78, 0.03)], 0.012, LINEN, 4)
            m.tube([(x, 0.66, 0.045), (x - 0.02, 0.78, 0.03)], 0.012, LINEN, 4)
    elif kind == 'spit':
        for i in range(9):  # fire stones, embers and ash under the roast
            a = tau * i / 9
            m.ball((0.55 * cos(a), 0.34 * sin(a), 0.09), (0.11, 0.09, 0.08), ['756559', '918778'][i % 2], 6, 4, wobble=0.15)
        for x, y in [(-0.25, 0.05), (0, -0.08), (0.28, 0.06), (0.1, 0.14)]:
            m.ball((x, y, 0.13), 0.075, 'F45018', 6, 4)
            m.ball((x, y, 0.2), 0.04, 'FFB03A', 6, 3)
        m.ball((0, 0, 0.06), (0.48, 0.3, 0.05), '6B5A4E', 9, 4, wobble=0.18)
        for s in (-1, 1):  # brace legs and herb sprigs on the meat
            m.tube([(s * 0.74, 0, 0.55), (s * 0.98, -0.34, 0.02)], 0.04, WOOD, 6)
            m.tube([(s * 0.74, 0, 0.55), (s * 0.98, 0.34, 0.02)], 0.04, WOOD, 6)
        for j in range(7):
            x = -0.3 + j * 0.1
            m.ball((x, -0.14 + 0.05 * sin(j * 2), 1.08), (0.045, 0.03, 0.025), '5E7A34', 5, 3)
        m.tube([(0.15, 0, 0.72), (0.17, 0, 0.42)], 0.012, 'E8B978', 4)  # dripping fat
    elif kind not in CAMP.split():
        raise ValueError(kind)
    return m
