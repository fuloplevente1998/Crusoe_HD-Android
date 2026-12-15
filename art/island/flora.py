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
                if feather:
                    # Individual pinnae sweep forward and droop beyond the central rib.
                    spread = (last[1] + span) * m.rng.uniform(0.46, 0.61)
                    sweep = side * s + axis * (0.49 + 0.65 * u)
                    tip = p + (sweep - UP * m.rng.uniform(0.68, 1.12)) * spread
                    heel = last[0] + (sweep - UP * 0.38) * spread * 0.65
                    c, d = m.points([heel, tip])
                else:
                    f = side * s - UP * 0.25
                    c, d = m.points([last[0] + f * last[1], p + f * span])
                col = tint(paint, (0.76 + 0.34 * u) * m.rng.uniform(0.92, 1.12))
                m.face([a, b, d, c] if s > 0 else [c, d, b, a], col)
        last = (p, span)


def palm(coastal=False):
    m = Shape(19)
    path, radii, colors = [], [], []
    for i in range(12):
        t = i / 11
        bend = 1.48*t*t - .28*sin(t*pi) if coastal else .98*t*t
        path.append(Vector((bend, 0.22 * sin(t * 4), 5.25 * t)))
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
        paint = ['277542', '388C36', '52A734', '79B82B', 'A3C935'][min(4, i // 4)]
        if coastal:
            paint = ['164838', '286124', '537D21', '729126', '8FA839'][min(4, i // 4)]
            # Narrow, individually cut pinnae with a few missing tips.
            side = radial(a + pi / 2)
            for j in range(15):
                u = j / 15
                p = path[-1] + radial(a) * reach * u + UP * (rise * u + 0.92 * sin(pi * u))
                v = (j + 1.12) / 15
                q = path[-1] + radial(a) * reach * v + UP * (rise * v + 0.92 * sin(pi * v))
                for s in (-1, 1):
                    w = (0.09 + 0.41 * sin(pi * u) ** 0.7) * m.rng.uniform(0.73, 1.14)
                    tip = q + (s * side + radial(a) * (0.6 + u) - UP * (0.8 + 0.41 * u)) * w
                    m.patch(
                        [p, q, tip, p + (tip - p) * 0.71 + UP * 0.066],
                        tint(paint, m.rng.uniform(0.74, 1.25) + 0.12 * u),
                    )
        else:
            leaf(m, path[-1], a, reach, rise, 0.92, 0.46, paint, True)
        curve = [
            path[-1] + radial(a) * reach * u + UP * (rise * u + 0.92 * sin(pi * u))
            for u in (0, 0.2, 0.4, 0.6, 0.8, 1)
        ]
        m.tube(curve, [0.049, 0.044, 0.032, 0.025, 0.013, 0.002], '8AB844', 5)
    return m


def crown(m, center, size, angle, palette):
    # A dark inner volume keeps the crown full from below. Two staggered
    # layers of folded leaves break its silhouette without alpha textures.
    m.ball(center, (size * 0.83, size * 0.81, size * 0.6), palette[0], 7, 4, wobble=0.15)
    for row, count in enumerate((13, 9)):
        for j in range(count):
            a = angle + j * 2 * pi / count + row * 0.87 + m.rng.uniform(-0.09, 0.09)
            axis = radial(a) * size
            side = radial(a + pi / 2) * size
            base = center + UP * size * (0.35 + row * 0.31)
            mid = base + axis * (0.73 - row * 0.24) - UP * size * m.rng.uniform(-0.06, 0.13)
            tip = base + axis * (m.rng.uniform(1, 1.28) - row * 0.33)
            tip += size * UP * (row * 0.14 - m.rng.uniform(0.29, 0.74)) + side * 0.13
            wing = side * m.rng.uniform(0.18, 0.32)
            fold = UP * size * 0.15
            color = tint(palette[row + 1], m.rng.uniform(0.81, 1.14))
            m.patch([base, mid - wing - fold, tip, mid], color)
            m.patch([base, mid, tip, mid + wing - fold], tint(color, 0.79))


def shade_tree(m):
    bark = ['533123', '84482B', '693822']
    m.tube([(0, 0, -0.16), (-0.08, 0, 0.56), (0.14, 0.06, 1.8), (-0.09, 0, 3.75)],
           [0.45, 0.31, 0.22, 0.09], bark, 9, 0.14)
    for i in range(5):
        foot = radial(i * 2.4) * m.rng.uniform(0.55, 0.81)
        m.tube([foot - UP * 0.09, foot * 0.46 + UP * 0.27, UP * 0.93],
               [0.065, 0.16, 0.14], bark[1], 5, 0.14)
    shades = [('155537', '228143', '519C34'), ('226635', '459735', '7CBC2F'),
              ('347835', '6DAD2A', '98C537')]
    for i in range(9):
        a = i * 2.4
        layer = 0 if i < 5 else 1 if i < 8 else 2
        distance = (1.13, 0.94, 0.23)[layer]
        center = radial(a) * distance + UP * (2.89 + 0.59 * layer + 0.26 * sin(a))
        fork = radial(a) * distance * 0.75 + UP * (2.19 + layer * 0.62)
        m.tube([(0.1, 0, 1.32 + layer * 0.59), fork, center],
               [0.15, 0.092, 0.043], bark[2], 5, 0.12)
        crown(m, center, m.rng.uniform(0.85, 1.05), a, shades[layer])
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
        return shade_tree(m)
    if kind == 'bamboo':
        for i in range(5):
            p = radial(i * 2.4) * 0.26
            axis = UP + p * 0.62
            m.tube([p, p + axis * 2.49], [0.071, 0.048], '98BC3E', 7)
            for k in range(1, 5):
                q = p + axis * k * 0.51
                m.tube([q, q + UP * 0.039], 0.076, '5D762F', 7)
                leaf(m, q, i + 0.51 * k, 0.61, 0.12, 0.15, 0.082, '60A431')
        for i in range(5):  # round 2: culm sheen bands, node rings, leaf clusters
            p = radial(i * 2.4) * 0.26
            axis = UP + p * 0.62
            for k in range(1, 6):
                q = p + axis * k * 0.42
                m.tube([q, q + UP * 0.05], 0.078, tint('98BC3E', 1.18), 7)
                leaf(m, q + UP * 0.1, i * 1.3 + k * 0.9, 0.45, 0.18, 0.12, 0.06, '74B83E')
            m.tube([p + axis * 0.3, p + axis * 2.3], 0.018, tint('98BC3E', 1.3), 4)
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
        # round 2: fractured facets, lichen, moss in cracks, scree
    for i in range(16):
        a = i * 2.4
        p = radial(a) * (0.55 + 0.25 * sin(i * 3))
        m.ball((p.x, p.y, 0.45 + 0.3 * abs(sin(i * 1.7))), (0.16, 0.13, 0.1),
               ['948E82', '756F66', 'A39C8E'][i % 3], 6, 4, wobble=0.22)
        if i % 3 == 0:
            m.ball((p.x * 0.8, p.y * 0.8, 0.72), (0.11, 0.09, 0.035), '7A9A4A', 6, 4, wobble=0.18)
        if i % 4 == 1:
            m.ball((p.x * 1.25, p.y * 1.25, 0.06), (0.13, 0.11, 0.07), '837D75', 6, 4, wobble=0.2)
    for j in range(5):  # crack lines down the main boulder
        a = j * 1.25
        m.tube([(0.7 * cos(a), 0.6 * sin(a), 0.95), (0.85 * cos(a + 0.2), 0.72 * sin(a + 0.2), 0.4),
                (0.8 * cos(a + 0.35), 0.68 * sin(a + 0.35), 0.08)], 0.018, '4E4A44', 4)
    return m
