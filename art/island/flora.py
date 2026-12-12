"""Wind-swept palms, coastal understory, sculpted basalt and canopy."""

from math import cos, sin, pi
from mesh import Shape, Vector, UP, tint

CANOPY = ['147451', '258844', '50A93B', '70B938', '32924C']


def radial(angle):
    return Vector((cos(angle), sin(angle), 0))


def leaf(m, start, angle, reach, rise, arch, width, paint, feather=False):
    axis, side = radial(angle), radial(angle + pi / 2)
    steps = 14 if feather else 6
    last = None
    for i in range(steps + 1):
        u = i / steps
        p = Vector(start) + axis * (reach * u) + UP * (rise * u + arch * sin(pi * u))
        span = width * (0.02 + sin(pi * u) ** 0.7)
        if last:
            a, b = m.points([last[0], p])
            for s in (-1, 1):
                gap = m.rng.uniform(0.098, 0.17) * reach if feather else 0
                f = side * s - UP * (m.rng.uniform(0.5, 0.91) if feather else 0.25)
                c, d = m.points([last[0] + f * last[1] + axis * gap, p + f * span + axis * gap * 0.63])
                col = tint(paint, (0.83 + 0.22 * u) * m.rng.uniform(0.95, 1.08))
                m.face([a, b, d, c] if s > 0 else [c, d, b, a], col)
        last = (p, span)


def palm():
    m = Shape(19)
    path, radii, colors = [], [], []
    for i in range(12):
        t = i / 11
        path.append(Vector((0.98 * t * t, 0.22 * sin(t * 4), 5.25 * t)))
        radii.append(0.125 + 0.11 * (1 - t) ** 2)
        colors.append(['885339', '9F6140', 'AF6C43'][i % 3])
    m.tube(path, radii, colors, 9, 0.09)
    for i in range(1, len(path)):
        p = path[i]
        m.tube([p - UP * 0.073, p], [radii[i] + 0.032, radii[i] + 0.008], '69412E', 9)
    for i in range(7):
        m.tube([(0, 0, 0.63), radial(i * 0.9) * 0.39 - UP * 0.08], [0.127, 0.074], '76503A', 6)
        m.ball(
            path[-1] + radial(i * 0.9) * 0.246 - UP * (0.21 + i % 2 * 0.18),
            (0.152, 0.163, 0.196),
            ['9DA836', 'C2912B', '8B4F27'][i % 3],
            7,
            5,
        )
    for i in range(19):
        a = i * 2.4
        reach = m.rng.uniform(2.28, 3.2) if i < 11 else 1.65
        rise = -1.68 + i * 0.182
        leaf(m, path[-1], a, reach, rise, 0.92, 0.49, CANOPY[(i // 3 + i) % 5], True)
        curve = [
            path[-1] + radial(a) * reach * u + UP * (rise * u + 0.92 * sin(pi * u))
            for u in (0, 0.2, 0.4, 0.6, 0.8, 1)
        ]
        m.tube(curve, [0.049, 0.044, 0.032, 0.025, 0.013, 0.002], '8AB844', 5)
    return m


def bush(kind):
    m = Shape(12)
    if kind == 'fronds':
        for i in range(9):
            a = i * 2.4
            leaf(m, (0, 0, 0.03), a, 0.87 + 0.27 * sin(a), 0.28 + i * 0.084, 0.45, 0.17, CANOPY[i % 5], True)
        return m
    if kind == 'groundcover':
        for i in range(34):
            a = i * 2.4
            p = radial(a) * m.rng.uniform(0.12, 0.67)
            h = m.rng.uniform(0.125, 0.37)
            side = radial(a + 0.92) * 0.056
            end = p + radial(a) * 0.23 + UP * h
            col = m.rng.choice(['508C2A', '458535', '85BB31', 'C9CF3D', '659F26'])
            m.patch([p - side - UP * 0.05, p + side - UP * 0.05, end], col)
            if i % 7 == 3:
                m.ball(end, 0.041, m.rng.choice(['FFD634', 'FFDA3B', 'FFE28E']), 5, 3)
        return m
    if kind == 'canopy':
        m.tube([(0, 0, -0.2), (0.07, 0, 1.75), (0.2, 0, 3.8)], [0.44, 0.21, 0.08], '63362A')
        for i in range(7):
            a = i * 2.4
            p = radial(a) * (0.97 if i < 6 else 0) + UP * (3.25 + 0.29 * (i % 3) + 0.89 * (i == 6))
            m.tube([(0, 0, 1.45), p], [0.14, 0.055], '684235', 6)
            m.ball(p, (1.18, 1.03, 1.04), CANOPY[i % 5], 8, 5, wobble=0.17)
        return m
    if kind == 'bamboo':
        for i in range(5):
            p = radial(i * 2.4) * 0.26
            axis = UP + p * 0.62
            m.tube([p, p + axis * 2.49], [0.071, 0.048], '98BC3E', 7)
            for k in range(1, 5):
                q = p + axis * k * 0.51
                m.tube([q, q + UP * 0.039], 0.076, '5D762F', 7)
                leaf(m, q, i + 0.51 * k, 0.61, 0.12, 0.15, 0.082, '60A431')
        return m
    if kind == 'tuft':
        for i in range(11):
            a = i * 2.4
            tip = radial(a) * m.rng.uniform(0.09, 0.44) + UP * m.rng.uniform(0.2, 0.72)
            m.patch(
                [radial(a - 0.6) * 0.103, radial(a + 0.6) * 0.103, tip],
                m.rng.choice(['AAC953', '659F36', '92BF3A']),
            )
        return m
    for i in range(15):
        a = 2.4 * i
        leaf(
            m,
            (0, 0, 0),
            a,
            m.rng.uniform(0.42, 1.2),
            0.12 + i * 0.07,
            0.23,
            m.rng.uniform(0.13, 0.25),
            m.rng.choice(['146650', '139864', '42AB50', '6CC136', '157459']),
        )
    if kind == 'flower':
        for i in range(5):
            a = i * 2.4
            p = radial(a) * 0.37 + UP * (0.67 + 0.55 * m.rng.random())
            m.tube([(0, 0, 0), p], 0.013, '426A35', 5)
            for j in range(5):
                q = p + UP * 0.069 * j
                m.tube(
                    [
                        q,
                        q + radial(a + j * pi) * 0.102 + UP * 0.041,
                        q + radial(a + j * pi) * 0.19 + UP * 0.165,
                    ],
                    [0.04, 0.064, 0.002],
                    ['EB4323', 'FF7D16', 'FFC72C'][j // 2],
                    5,
                )
    return m


def rock():
    m = Shape()
    for x, y, z, r in [(0, 0, 0.27, 0.87), (0.58, 0.16, 0.149, 0.48), (-0.57, -0.25, 0.1, 0.32)]:
        m.ball((x, y, z), (r, 0.82 * r, r * 0.88), '837D75', 8, 6, 0.21, 0.21)
        for i in range(7):
            a = i * 0.9
            p = Vector((x, y, z)) + radial(a) * r * 0.93
            m.ball(
                (p.x, p.y, 0.073), (0.157 * r, 0.212 * r, r * 0.175), tint('8C887E', 1 + 0.09 * sin(i)), 6, 4
            )
    return m
