"""Maritime landmarks, tools and the small finds on the beach."""

from math import tau, cos, sin, pi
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


def nautical(kind, coastal=False):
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
    if kind == 'flag':  # round 2: cairn stones, guy ropes, weathered pole bands
        for i in range(10):
            a = i * 2.4
            m.ball(radial(a) * (0.34 - 0.02 * (i % 3)) + UP * (0.1 + 0.09 * (i % 3)),
                   (0.16, 0.15, 0.12), ['7A8288', '98A0A4', '5E6A70'][i % 3], 7, 5, wobble=0.18)
        for j in range(4):
            z = 0.7 + j * 0.75
            m.tube([(0, 0, z), (0, 0, z + 0.07)], 0.085, ROPE, 8)
        for s in (-1, 1):
            m.tube([(0, 0, 3.1), (s * 0.85, 0.45 * s, 0.05)], 0.02, ROPE, 5)
            m.ball((s * 0.85, 0.45 * s, 0.08), (0.14, 0.13, 0.1), '7A8288', 6, 4, wobble=0.15)
        for j in range(5):  # frayed pennant streamers
            x = 0.25 + j * 0.22
            m.tube([(x, 0.05 * sin(j), 3.05 - j * 0.06), (x + 0.16, 0.09 * sin(j + 1), 2.82 - j * 0.05)],
                   [0.028, 0.004], tint('EB4027', 0.85 + j * 0.05), 4)
    if kind in ('wreck', 'ship'):
        intact = kind == 'ship'
        for i in range(11):
            a = (i - 5) / 5
            width = 1.52 - 0.93 * a * a
            x = a * 3.1
            floor = 0.16 + 0.56 * a * a
            m.box((x, 0, floor), (0.621, width * 2, 0.24), DECK)
            for s in (-1, 1):
                m.tube(
                    [(x, s * width, floor - 0.46), (x, s * width * 1.13, floor + 0.78)],
                    [0.139, 0.098],
                    DARK,
                    5,
                )
                for j in range(4 if intact or i < 4 or i > 7 else 2):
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
        if intact:
            m.tube([(-1.71, 0, 0.135), (-1.71, 0, 4.65)], [0.121, 0.072], WOOD)
            for x, z, width in [(-1.71, 4.36, 2.1), (-1.71, 3.15, 2.3), (0.814, 5.46, 2.18)]:
                m.tube([(x - width / 2, 0, z), (x + width / 2, 0, z)], 0.052, DARK)
                for j in range(4):

                    def corner(k, s):
                        return (x + s * width * (0.43 + 0.012 * k), -0.28 * sin(k * 0.785), z - k * 0.256)

                    m.patch([corner(j, -1), corner(j + 1, -1), corner(j + 1, 1), corner(j, 1)], CREAM)
        else:
            m.tube([(-1.71, 0, 0.135), (-2.229, 0, 2.97)], [0.121, 0.072], WOOD)
        m.tube([(-2.209, 0, 2.926), (0.814, 0, 5.51)], 0.022, ROPE, 5)
        for j in range(6):
            x = -1.882 + j * 0.428
            z = 3.19 + j * 0.366
            m.patch(
                [(x, 0, z), (x + 0.34, 0, z + 0.289), (x + 0.222, -0.096, z - 0.272)],
                ['CF3929', CREAM][j % 2],
            )
        m.tube([(-1.41, 0, 4.839), (2.901, 0, 4.839)], 0.096, DARK)
        for i in range(12):
            x = -1.019 + i * 0.293
            h = 2.45 if intact else 2.45 + m.rng.uniform(-0.524, 0.316)
            for j in range(3):
                if not intact and j == 2 and i in (0, 3, 7, 8):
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
                    tint('AE4936' if not intact and i in (1, 10) else CREAM, 1 - i % 3 * 0.042),
                )
        m.tube([(-2.87, 0, 0.874), (0.81, 0, 5.56), (3.04, 0, 1.126)], 0.021, ROPE)
    if kind in ('wreck', 'ship'):  # round 2: planking, rigging, deck detail
        for i in range(11):  # deck plank seams + treenails
            a = (i - 5) / 5; x = a * 3.1; floor = 0.16 + 0.56 * a * a
            for s in (-1, 1):
                m.tube([(x - 0.28, s * (1.0 - 0.5 * a * a), floor + 0.14),
                        (x + 0.28, s * (1.0 - 0.5 * a * a), floor + 0.14)], 0.016, DARK, 4)
                m.ball((x, s * 0.55, floor + 0.15), 0.035, tint(WOOD, 0.7), 6, 4)
            if i % 2 == 0:  # hull strake lines
                for s in (-1, 1):
                    for j in range(3):
                        m.tube([(x - 0.3, s * (1.52 - 0.93 * a * a + 0.1), -0.1 + j * 0.3 + 0.4 * a * a),
                                (x + 0.3, s * (1.52 - 0.93 * a * a + 0.1), -0.1 + j * 0.3 + 0.4 * a * a)],
                               0.02, tint(WOOD, 0.75 + j * 0.12), 4)
        # stern cabin block, hatch, capstan, barrels and crates on deck
        m.box((2.35, 0, 1.05), (1.15, 1.7, 0.85), tint(WOOD, 1.05), 0.04)
        m.box((2.35, 0, 1.52), (1.3, 1.85, 0.14), DARK, 0.03)
        for s in (-1, 1):
            m.box((2.35, s * 0.87, 1.1), (0.55, 0.04, 0.42), 'FFE8B7')
            m.box((2.35, s * 0.89, 1.1), (0.06, 0.03, 0.42), DARK)
        m.box((-0.4, 0, 0.42), (1.0, 1.1, 0.3), DARK, 0.03)  # hatch grating
        for j in range(5):
            m.tube([(-0.85 + j * 0.22, -0.5, 0.59), (-0.85 + j * 0.22, 0.5, 0.59)], 0.025, DECK, 5)
        m.tube([(0.9, -0.7, 0.35), (0.9, -0.7, 0.95)], [0.3, 0.22], WOOD, 10)  # capstan
        for j in range(4):
            a = j * tau / 4
            m.tube([(0.9, -0.7, 0.85), (0.9 + 0.62 * cos(a), -0.7 + 0.62 * sin(a), 0.8)], 0.035, DECK, 5)
        for x, y in ((-1.9, 0.75), (-2.25, 0.35), (1.55, 0.85)):
            m.tube([(x, y, 0.45), (x, y, 1.05)], [0.26, 0.3, 0.26], WOOD, 10)
            m.tube([(x, y, 0.72), (x, y, 0.8)], 0.315, DARK, 10)
        m.box((1.5, -0.85, 0.62), (0.62, 0.62, 0.55), DECK, 0.03)
        for s in (-1, 1):  # shrouds with ratlines, stays
            for k in range(3):
                m.tube([(0.814, 0, 5.3), (0.2 + k * 0.55, s * 1.45, 1.0)], 0.016, ROPE, 4)
            for j in range(6):
                t = j / 6
                m.tube([(0.35 + 0.45 * t, s * (1.42 - 0.3 * t), 1.3 + 3.4 * t),
                        (1.25 - 0.35 * t, s * (1.42 - 0.3 * t), 1.3 + 3.4 * t)], 0.011, tint(ROPE, 0.85), 4)
        # sail seams, patches, reef points on the big sail
        for j in range(6):
            x = -0.85 + j * 0.36
            m.tube([(x, -0.3, 4.72), (x, -0.42, 2.75)], 0.014, tint(CREAM, 0.78), 4)
        m.patch([(0.15, -0.5, 3.9), (0.75, -0.45, 3.85), (0.72, -0.35, 3.3), (0.18, -0.42, 3.35)], 'B88351')
        for j in range(7):
            x = -0.8 + j * 0.3
            m.tube([(x, -0.45, 3.05), (x + 0.05, -0.5, 2.82)], 0.011, ROPE, 4)
        if not intact:  # wreck: splintered ribs, torn sail strips, barnacles, sand drift
            for j in range(7):
                x = -2.4 + j * 0.75
                m.tube([(x, 1.25, 0.7), (x + 0.18 * sin(j * 2), 1.55, 1.55 + 0.3 * sin(j))],
                       [0.09, 0.012], tint(WOOD, 0.9 + j * 0.03), 6)
            for j in range(5):
                x = -0.7 + j * 0.42
                m.patch([(x, -0.4, 2.7), (x + 0.3, -0.35, 2.65),
                         (x + 0.18, -0.3, 2.05 - 0.12 * (j % 3))], tint(CREAM, 0.82))
            for i in range(16):
                a = i * 2.4
                m.ball((2.6 * cos(a), 1.5 * sin(a), 0.12), 0.07, 'E8E0CC', 6, 4)
            m.ball((-1.6, 1.55, 0.05), (1.3, 0.55, 0.22), 'E3C98F', 9, 5, wobble=0.12)
            m.ball((1.9, -1.5, 0.05), (1.1, 0.5, 0.2), 'E3C98F', 9, 5, wobble=0.12)
    if kind in ('raft', 'brokenRaft'):
        broken = kind == 'brokenRaft'
        for i in range(6):
            x = (i - 2.5) * 0.381
            tip = 1.51 - 0.191 * (i % 3)
            if broken and i in (1, 4, 5):
                tip -= 0.89
            radius = .176 + .014*sin(i*1.8) if coastal else .184
            m.tube([(x, -1.23, 0.193), (x, tip, 0.193)], radius, tint(WOOD, 1 + i % 3 * 0.143))
            m.tube([(x, -1.24, 0.193), (x, -1.25, 0.193)], 0.14, ROPE)
            # Worn end grain and salt-darkened checks on every log.
            for r, paint in ((0.105, 'E8B978'), (0.062, 'B97A45'), (0.026, '7A4A2A')):
                m.tube([(x, -1.253, 0.193), (x, -1.258, 0.193)], r, paint, 10)
            m.tube([(x - 0.07, -0.55, 0.365), (x + 0.05, 0.25, 0.372)], 0.012, DARK, 4)
        for y in (-0.81, 0.91):
            m.tube([(-1.21, y, 0.421), (1.21, y, 0.421)], 0.094, DECK)
            for i in range(6):
                if broken and y > 0 and i in (1, 4, 5):
                    continue
                x = (i - 2.5) * 0.381
                m.tube(
                    [(x - 0.086, y - 0.163, 0.372), (x, y, 0.536), (x + 0.086, y + 0.163, 0.33)], 0.042, ROPE
                )
        if broken:
            m.tube([(0, 0.53, 0.27), (0.351, 0.53, 1.15)], [0.087, 0.072], DARK)
            m.tube([(-0.96, -1, 0.51), (0.46, 0.79, 0.64)], 0.076, DECK)
        else:
            # Keep the mast to one side so Robinson can still see ahead.
            pennant(m, -0.78, 3.11)
            m.tube([(-0.78, 0, 1.21), (1.04, 0, 1.21)], 0.044, WOOD)
            for i in range(8):

                def sail(j, side):
                    t = j / 8
                    return (-0.71 + side * (0.026 + 1.66 * t), 0.31 * sin(pi * t), 2.51 - 1.26 * t)

                m.patch(
                    [sail(i, 0), sail(i + 1, 0), sail(i + 1, 1), sail(i, 1)], tint(CREAM, 1 - 0.055 * (i % 2))
                )
            # Salvaged patch, rope hem and hand stitches on the sail.
            m.patch([(-0.05, 0.205, 2.06), (0.48, 0.255, 1.83), (0.55, 0.19, 1.48), (0.02, 0.14, 1.68)], 'B88351')
            for j in range(7):
                x = -0.02 + j * 0.085
                m.tube([(x, 0.27, 1.98 - j * 0.035), (x + 0.045, 0.285, 1.93 - j * 0.035)], 0.009, DARK, 4)
            m.tube([sail(j, 1) for j in range(9)], 0.018, ROPE, 5)
    return m

    if kind in ('raft', 'brokenRaft'):
        # Second pass: grain, extra lashings, cargo and weather damage.
        for i in range(6):
            x = (i - 2.5) * 0.381
            for y in (-0.95, -0.25, 0.45):
                m.tube([(x - 0.09, y, 0.372), (x + 0.06, y + 0.34, 0.378)], 0.01, tint(WOOD, 0.62), 4)
            m.ball((x + 0.05, -0.62 + 0.28 * (i % 3), 0.385), (0.045, 0.07, 0.018), '5E3A22', 6, 3)
        for y in (-0.81, 0.91):
            for i in range(6):
                x = (i - 2.5) * 0.381
                m.tube([(x - 0.13, y - 0.05, 0.47), (x + 0.13, y + 0.05, 0.47)], 0.026, tint(ROPE, 0.82), 5)
        if broken:
            for i, (x, y, z) in enumerate([(-0.76, 0.62, 0.42), (0.19, 0.66, 0.4), (0.95, 0.58, 0.38)]):
                m.tube([(x, y, z), (x + 0.16 - 0.07 * i, y + 0.42, z + 0.2)], [0.055, 0.004], 'E8B978', 5)
            m.patch([(-0.7, -0.85, 0.44), (-0.15, -0.72, 0.52), (-0.32, -0.25, 0.43), (-0.82, -0.38, 0.4)], tint(CREAM, 0.82))
            for j in range(6):
                m.tube([(-0.68 + j * 0.09, -0.8 + j * 0.07, 0.53), (-0.63 + j * 0.09, -0.74 + j * 0.07, 0.53)], 0.009, DARK, 4)
            m.tube([(0.62, -0.9, 0.42), (0.95, -0.45, 0.36), (1.08, -0.9, 0.3)], 0.03, ROPE, 5)
        else:
            # Lashed crate, water gourd and a steering oar as deck cargo.
            m.box((0.62, -0.72, 0.56), (0.52, 0.46, 0.34), DECK, 0.02)
            for x in (0.42, 0.82):
                m.box((x, -0.72, 0.57), (0.055, 0.48, 0.36), DARK)
            m.tube([(0.38, -0.72, 0.74), (0.86, -0.72, 0.74)], 0.028, ROPE, 5)
            m.ball((-0.45, -0.78, 0.52), (0.19, 0.19, 0.24), 'B97A45', 9, 6, wobble=0.06)
            m.tube([(-0.45, -0.78, 0.74), (-0.45, -0.78, 0.86)], [0.07, 0.045], DARK, 8)
            m.tube([(0.95, 0.75, 0.48), (1.45, 1.25, 0.3)], [0.04, 0.03], WOOD, 6)
            m.ball((1.52, 1.32, 0.28), (0.09, 0.22, 0.035), DECK, 7, 4)
            m.tube([(-0.78, 0.05, 2.95), (0.9, -0.7, 0.55)], 0.016, ROPE, 4)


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
            for x in (-0.24, 0.24):
                m.box((x, 0.441, 0.16), (0.055, 0.225, 0.295), DARK)
            m.ball((0, 0.441, 0.31), (0.055, 0.075, 0.018), DECK, 6, 3)  # wooden wedge
        elif kind == 'plane':
            m.box((0, 0, 0.097), (0.291, 0.86, 0.162), DECK)
            m.box((0, 0.062, 0.197), (0.196, 0.118, 0.218), STEEL)
            m.ball((0, 0.31, 0.22), (0.085, 0.085, 0.1), WOOD, 8, 5)  # front knob
            m.tube([(0, -0.28, 0.17), (0, -0.2, 0.34), (0, -0.34, 0.36)], [0.045, 0.04, 0.035], WOOD, 7)
            for x in (-0.09, 0, 0.09):
                m.tube([(x, -0.4, 0.183), (x + 0.02, 0.38, 0.183)], 0.008, DARK, 4)
        elif kind == 'saw':
            m.box((0, 0.254, 0.068), (0.24, 0.764, 0.06), STEEL)
            m.box((-0.105, 0.254, 0.075), (0.035, 0.76, 0.075), '476173')  # stiffening spine
            for y in (-0.42, -0.3):
                m.ball((0, y, 0.175), 0.028, BRASS, 6, 3)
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
                ring = [(s * 0.13 + 0.085 * cos(tau * j / 12), -0.36 + 0.11 * sin(tau * j / 12), 0.11) for j in range(13)]
                m.tube(ring, 0.024, DARK, 5)
            m.ball((0, -0.02, 0.14), 0.04, BRASS, 7, 4)  # pivot screw
        elif kind in ('nails', 'needle'):
            m = Shape()
            for i in range(3 if kind == 'nails' else 1):
                m.tube([(i * 0.11, -0.214, 0.04), (i * 0.11, 0.295, 0.052)], [0.031, 0.003], STEEL)
                m.ball((i * 0.11, -0.214, 0.049), 0.057, STEEL)
                m.tube([(i * 0.11, -0.1, 0.055), (i * 0.11, 0.05, 0.06)], 0.036, '8A5A3A', 6)
            if kind == 'needle':
                m.ball((0, -0.19, 0.055), (0.018, 0.045, 0.012), DARK, 6, 3)  # thread eye
                m.tube(
                    [
                        (0, -0.214, 0.049),
                        (-0.21, -0.19, 0.041),
                        (-0.16, 0.19, 0.041),
                        (-0.066, 0.36, 0.04),
                        (0.13, 0.25, 0.04),
                        (0.21, -0.12, 0.041),
                    ],
                    0.012,
                    CREAM,
                    5,
                )
        else:
            width = 0.088 if kind == 'knife' else 0.142
            # Cord-wrapped grip, brass rivets and a shallow fuller.
            for j in range(5):
                y = -0.48 + j * 0.075
                m.tube([(-0.075, y, 0.16), (0.075, y + 0.035, 0.16)], 0.018, ROPE, 5)
            for y in (-0.42, -0.25):
                m.ball((0, y, 0.168), 0.024, BRASS, 6, 3)
            m.tube([(0, -0.05, 0.19), (width * 0.25, 0.38, 0.19)], 0.012, '476173', 4)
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
            [(0.154 * cos(i * tau / 12), 0, 1.253 + 0.155 * sin(i * tau / 12)) for i in range(13)],
            0.041,
            BRASS,
        )
        for s in (-1, 1):  # flukes, rust freckles and a rope wrap
            m.patch([(s * 0.49, 0, 0.464), (s * 0.34, 0, 0.34), (s * 0.56, 0, 0.24)], '354151')
            m.ball((s * 0.2, 0.055, 0.72), 0.035, '8A4B2A', 6, 3)
        for j in range(4):
            m.tube([(-0.085, 0, 0.78 + j * 0.055), (0.085, 0, 0.81 + j * 0.055)], 0.02, ROPE, 5)
    elif kind in ('compass', 'sextant'):
        m.tube([(0, 0, 0.023), (0, 0, 0.13)], 0.269, BRASS, 14)
        m.tube([(0, 0, 0.131), (0, 0, 0.156)], 0.229, CREAM, 14)
        m.patch([(-0.067, 0, 0.158), (0.043, 0, 0.158), (0.133, 0.171, 0.158)], 'D94623')
        m.patch([(0.043, 0, 0.158), (-0.067, 0, 0.158), (-0.133, -0.171, 0.158)], DARK)
        if kind == 'sextant':
            m.tube([(-0.239, 0, 0.123), (0, 0, 0.544), (0.235, 0, 0.123)], 0.046, BRASS)
            m.tube([(-0.18, 0, 0.444), (0.262, 0, 0.444)], [0.046, 0.072], DECK)
            for j in range(7):
                a = -0.9 + j * 0.3
                m.tube([(0.24 * sin(a), 0, 0.16 + 0.24 * cos(a)), (0.27 * sin(a), 0, 0.16 + 0.27 * cos(a))], 0.012, DARK, 4)
            m.ball((0, 0, 0.56), 0.045, BRASS, 7, 5)
        else:
            for i in range(12):
                axis = radial(i * tau / 12)
                m.tube([axis * 0.174 + UP * 0.162, axis * 0.224 + UP * 0.162], 0.01, DARK, 4)
            m.tube(
                [(0.079 * cos(tau * i / 12), 0.331 + 0.083 * sin(tau * i / 12), 0.075) for i in range(13)],
                0.014,
                BRASS,
                5,
            )
            for a in (0, pi / 2, pi, 3 * pi / 2):  # cardinal points
                p = radial(a)
                m.patch([p * 0.15 + UP * 0.164, p * 0.21 + UP * 0.164,
                         radial(a + 0.18) * 0.16 + UP * 0.164], BRASS)
            m.ball((0, 0, 0.175), 0.032, DARK, 7, 4)
    elif kind in ('map', 'canvas'):
        m.box((0, 0, 0.078), (0.816, 0.598, 0.068), CREAM)
        for x in (-0.39, 0.39):
            m.tube([(x, -0.318, 0.126), (x, 0.318, 0.126)], 0.082, ROPE)
        if kind == 'map':
            for x, y in [(-0.166, 0.126), (0.173, -0.092), (-0.185, -0.176)]:
                m.ball((x, y, 0.11), (0.094, 0.068, 0.011), '6B9E57', 7, 4)
            for s in (-1, 1):
                m.tube([(-0.101, -0.104 * s, 0.119), (0.101, 0.104 * s, 0.119)], 0.021, 'B03E24')
            m.tube([(-0.3, 0.18, 0.115), (-0.05, 0.05, 0.115), (0.22, -0.16, 0.115)], 0.012, '7A5A34', 4)
            for x, y in [(-0.3, -0.2), (0.28, 0.2)]:
                m.ball((x, y, 0.115), 0.03, 'B03E24', 6, 4)
        else:
            for i in range(2):
                m.box((0, 0, 0.17 + 0.093 * i), (0.66, 0.568, 0.099), tint(CREAM, 0.83 + 0.14 * i), 0.045)
            m.tube([(-0.294, -0.216, 0.3), (-0.294, -0.216, 0.33)], 0.042, BRASS)
    else:  # powder keg: iron hoops, stave seams, lid and warning band
        m.tube(
            [(0, 0, 0), (0, 0, 0.082), (0, 0, 0.412), (0, 0, 0.501)],
            [0.207, 0.25, 0.25, 0.207],
            [DARK, WOOD, DARK],
            12,
        )
        for z in (0.09, 0.25, 0.41):
            m.tube([(0, 0, z - 0.025), (0, 0, z + 0.025)], 0.258, '354151', 14)
        for i in range(10):
            a = tau * i / 10
            m.tube([(0.252 * cos(a), 0.252 * sin(a), 0.05), (0.252 * cos(a), 0.252 * sin(a), 0.45)], 0.008, DARK, 4)
        m.tube([(0, 0, 0.5), (0, 0, 0.53)], 0.19, DECK, 12)
        m.box((0, -0.252, 0.25), (0.2, 0.015, 0.09), 'B03E24')
    return m

    # Second pass detail for the section-4 tools and instruments.
    if kind == 'hammer':
        m.tube([(-0.31, 0.441, 0.16), (-0.38, 0.56, 0.2)], [0.09, 0.012], '476173', 6)  # claw
        m.tube([(0.29, 0.441, 0.16), (0.36, 0.441, 0.16)], 0.125, STEEL, 10)
        for y in (-0.42, -0.28, 0.02, 0.28):
            m.tube([(-0.07, y, 0.17), (0.07, y + 0.04, 0.17)], 0.014, ROPE, 4)
    elif kind == 'plane':
        m.box((0, 0.02, 0.31), (0.13, 0.05, 0.16), '476173')  # blade cap
        m.ball((0, 0.31, 0.33), (0.055, 0.055, 0.045), tint(WOOD, 1.25), 7, 4)
        for j in range(5):  # curled shavings
            m.tube([(0.08, 0.18 - j * 0.05, 0.2), (0.2, 0.12 - j * 0.05, 0.26), (0.16, 0.02 - j * 0.05, 0.2)], 0.014, 'E8C88F', 4)
        for s in (-1, 1):
            m.box((s * 0.15, 0, 0.08), (0.025, 0.82, 0.1), tint(DECK, 0.78))
    elif kind == 'saw':
        for i in range(10):
            m.patch([(0.11, i * 0.071 - 0.07, 0.064), (0.17, i * 0.071 - 0.055, 0.064), (0.11, i * 0.071 - 0.035, 0.064)], tint(STEEL, 0.82))
        for x, y in [(-0.04, 0.05), (0.05, 0.32), (-0.02, 0.52)]:
            m.ball((x, y, 0.1), (0.035, 0.06, 0.012), '8A5A3A', 6, 3)  # rust freckles
        m.tube([(-0.06, -0.48, 0.16), (0.06, -0.2, 0.16)], 0.016, ROPE, 4)
    elif kind == 'shears':
        for s in (-1, 1):
            m.tube([(s * 0.08, -0.05, 0.13), (-s * 0.13, 0.42, 0.12)], 0.014, tint(STEEL, 1.18), 4)
            for j in range(4):
                a = tau * j / 4
                m.ball((s * 0.13 + 0.085 * cos(a), -0.36 + 0.11 * sin(a), 0.145), 0.026, ROPE, 5, 3)
    elif kind == 'needle':
        m.ball((-0.3, 0.28, 0.09), (0.11, 0.11, 0.09), 'C9B18C', 8, 5)  # thread ball
        for j in range(5):
            m.tube([(-0.4, 0.22 + j * 0.03, 0.16), (-0.2, 0.34 - j * 0.02, 0.16)], 0.011, tint(CREAM, 0.88), 4)
    elif kind in ('knife', 'machete'):
        w2 = 0.088 if kind == 'knife' else 0.142
        m.tube([(w2 * 0.72, -0.08, 0.15), (w2 * 0.78, 0.34, 0.15), (w2 * 0.5, 0.54, 0.13)], 0.013, tint(STEEL, 1.22), 4)
        m.box((0, -0.1, 0.13), (0.24 if kind == 'machete' else 0.18, 0.045, 0.09), BRASS)  # guard
        for y in (-0.46, -0.34, -0.22):
            m.tube([(-0.08, y, 0.17), (0.08, y + 0.025, 0.17)], 0.012, DARK, 4)
        if kind == 'machete':
            m.tube([(0.1, 0.05, 0.16), (0.13, 0.3, 0.16)], 0.01, '8A5A3A', 4)  # worn notch line
    elif kind == 'anchor':
        for j in range(5):  # chain links above the ring
            m.tube([(0.07 * cos(tau * i / 10), 0.02 * sin(j), 1.48 + j * 0.13 + 0.07 * sin(tau * i / 10)) for i in range(11)], 0.02, '354151', 5)
        for x, z in [(-0.3, 0.22), (0.24, 0.3), (-0.12, 0.62), (0.14, 0.88)]:
            m.ball((x, 0.07, z), (0.055, 0.035, 0.045), 'D9CDB8', 6, 4, wobble=0.2)  # barnacles
        for s in (-1, 1):
            m.tube([(s * 0.385, -0.05, 0.942), (s * 0.385, 0.05, 0.942)], 0.055, DARK, 7)
    elif kind == 'compass':
        m.tube([(0, 0, 0.16), (0, 0, 0.185)], 0.245, tint(STEEL, 1.1), 16)  # glass rim
        for i in range(24):
            a = tau * i / 24
            m.ball((0.255 * cos(a), 0.255 * sin(a), 0.1), 0.016, tint(BRASS, 0.8), 5, 3)
        m.box((0, 0.29, 0.08), (0.12, 0.07, 0.08), BRASS)  # hinge
        m.tube([(0.1, 0.34, 0.06), (0.3, 0.48, 0.04), (0.46, 0.4, 0.03)], 0.014, BRASS, 4)
    elif kind == 'powder':
        for i in range(10):
            a = tau * (i + 0.5) / 10
            m.tube([(0.245 * cos(a), 0.245 * sin(a), 0.07), (0.245 * cos(a), 0.245 * sin(a), 0.43)], 0.011, tint(WOOD, 1.28), 4)
        for z in (0.09, 0.25, 0.41):
            for i in range(8):
                a = tau * i / 8
                m.ball((0.262 * cos(a), 0.262 * sin(a), z), 0.018, STEEL, 5, 3)
        m.box((0, -0.258, 0.25), (0.045, 0.014, 0.16), CREAM)  # warning cross
        m.tube([(0.08, 0.05, 0.53), (0.16, 0.1, 0.62), (0.12, 0.16, 0.68)], [0.016, 0.012, 0.006], ROPE, 4)  # fuse
        for x, y in [(-0.18, -0.18), (0.2, -0.14), (0.05, -0.26)]:
            m.ball((x, y, 0.025), 0.035, '2E2A26', 6, 3)  # spilled powder


def timber(giant):
    """Split bark ridges along a bowed trunk, with recessed end grain at both cuts."""
    m = Shape(seed=93 if giant else 11)
    n = 20
    radius = 0.32 if giant else 0.27
    bark = [
        '613820',
        '9F6039',
        '815035',
        'AC7748',
        '844426',
        '673C23',
        '945831',
        'AD6536',
        '81472D',
        '9F5D32',
    ]
    rings = []
    for row, (x, girth, bend) in enumerate(
        [
            (-0.69, 1.12, 0.02),
            (-0.57, 1.03, 0.002),
            (-0.21, 1, -0.02),
            (0.13, 0.94, -0.025),
            (0.52, 0.95, 0.015),
            (0.69, 0.93, 0.018),
        ]
    ):
        points = []
        for i in range(n):
            angle = tau * i / n + 0.07 * sin(1.7 * row + i * 0.4)
            r = radius * girth * (0.93 if i % 5 == 0 else 1) * (1 + 0.044 * sin(i * 4 + row))
            cut = 0.025 if row in (0, 5) else 0.063
            points.append((x + cut * sin(i * 2.3), bend + r * cos(angle), radius + r * sin(angle)))
        rings.append(m.points(points))
    for j, (left, right) in enumerate(zip(rings, rings[1:])):
        for i in range(n):
            color = bark[i % len(bark)] if i % 5 == 0 or j % 3 else bark[(i + 2) % len(bark)]
            if giant and i in (4, 5, 6) and j in (1, 2):
                color = ['61742B', '93A43E', '738930'][i - 4]
            m.face([left[i - 1], left[i], right[i], right[i - 1]], color, 0.16)

    for sign, rim, girth in [(-1, rings[0][::-1], 1.12), (1, rings[-1], 0.93)]:
        previous = rim
        for scale, color in [
            (0.83, '794124'),
            (0.66, 'FFD88C'),
            (0.60, 'C67B39'),
            (0.37, 'F4B661'),
            (0.31, 'B86730'),
            (0.12, 'EFA955'),
        ]:
            ring = []
            for i in range(n):
                a = tau * i / n
                r = radius * girth * scale * (1 + 0.034 * sin(3 * a))
                ring.append((sign * 0.69, 0.02 + r * cos(a), radius + r * sin(a) + 0.022 * (1 - scale)))
            inner = m.points(ring[::sign])
            m.skin([previous, inner], color, caps=False)
            previous = inner
        m.face(previous, '934524')

    def knot(x, side, r):
        base = (x, side * 0.11, radius * 1.42)
        joint = (x + 0.046, side * 0.214, radius * 1.73)
        tip = (x + 0.103, side * 0.32, radius * 2.13)
        m.tube([base, joint, tip], [r * 1.42, r, r * 0.78], [WOOD, 'AD6331'], 9, 0.18)
        m.tube([tip, (tip[0] + 0.006, tip[1] + side * 0.009, tip[2] + 0.012)], r * 0.64, 'FFD485', 9)

    knot(-0.24, -1, 0.104)
    if giant:
        knot(0.29, 1, 0.127)
        for i in range(9):  # moss pads and bracket fungi
            x = -0.55 + i * 0.13
            m.ball((x, 0.18 * sin(i * 2), radius * 1.72), (0.09, 0.07, 0.035), '61742B', 7, 4, wobble=0.2)
            if i % 3 == 0:
                m.ball((x, -radius * 0.92, radius * 1.05), (0.11, 0.035, 0.06), 'D9B380', 7, 4)
    if not giant:  # round 2: bark plates, cracks, moss, splinters, fungi
        for i in range(14):
            x = -0.6 + (i % 11) * 0.12
            a = i * 2.4
            m.ball((x, 0.27 * cos(a), radius + 0.27 * sin(a)), (0.09, 0.05, 0.035),
                   ['613820', '9F6039', '815035'][i % 3], 6, 4, wobble=0.2)
        for j in range(5):
            m.tube([(-0.55 + j * 0.24, -0.2, radius * 1.55), (-0.35 + j * 0.24, -0.24, radius * 1.35)],
                   0.014, '3E2415', 4)
        for i in range(7):
            x = -0.5 + i * 0.16
            m.ball((x, 0.16 * sin(i * 2), radius * 1.8), (0.08, 0.06, 0.03), '61742B', 7, 4, wobble=0.2)
            if i % 3 == 0:
                m.ball((x, -radius * 0.95, radius * 1.1), (0.1, 0.03, 0.055), 'D9B380', 7, 4)
        for j in range(4):  # splintered cut fibres
            m.tube([(0.69, -0.12 + j * 0.08, radius + 0.08), (0.86, -0.14 + j * 0.08, radius + 0.12)],
                   [0.025, 0.004], 'E8B978', 5)
    return m

    if giant:
        for i in range(7):  # deep checks, lichen and a leaning broken branch
            x = -0.55 + i * 0.18
            m.tube([(x, -radius * 0.86, radius * 1.25), (x + 0.08, -radius * 0.8, radius * 1.62)], 0.014, '3E2818', 4)
            m.ball((x + 0.05, radius * 0.72, radius * 1.55), (0.07, 0.05, 0.028), 'A8B56B', 6, 3, wobble=0.25)
        m.tube([(0.42, 0.1, radius * 1.5), (0.78, 0.42, radius * 2.15)], [0.07, 0.018], WOOD, 7, 0.15)
        for j in range(5):
            m.ball((-0.62 + j * 0.3, -radius * 0.95, 0.09), (0.09, 0.06, 0.07), '6E7A52', 6, 4, wobble=0.2)


def find(kind):
    if kind in ('log', 'giantLog'):
        return timber(kind == 'giantLog')
    m = Shape()
    if kind == 'branch':
        for i in (-1, 0, 1):
            axis = radial(0.38 * i)
            p = UP * (0.156 - 0.051 * abs(i)) + radial(1.57) * i * 0.12
            m.tube(
                [p - axis * 0.57, p - axis * 0.17, p + axis * 0.22 + UP * 0.031, p + axis * 0.57],
                [0.043, 0.071, 0.061, 0.039],
                tint(WOOD, 1 + 0.17 * i),
                7,
                0.14,
            )
            m.tube([p, p + axis * 0.081 + radial(1.47 + i) * 0.238 + UP * 0.089], [0.049, 0.021], DARK, 6)
            m.ball(p + axis * 0.57, 0.034, ROPE, 6, 3)
            leaf(m, p + axis * 0.3 + UP * 0.06, 0.38 * i + 0.7, 0.22, 0.1, 0.08, 0.07, '6E9A3A')
    elif kind == 'root':
        m.tube(
            [(-0.39, 0.31, 0.351), (-0.21, 0.23, 0.195), (0, 0, 0.131), (0.41, -0.196, 0.08)],
            [0.076, 0.141, 0.152, 0.04],
            WOOD,
            8,
            0.16,
        )
        for i in range(6):
            d = radial(tau * i / 6)
            m.tube(
                [UP * 0.14, d * 0.31 + UP * 0.081, d * 0.43 + radial(i + 1.6) * 0.14 + UP * 0.03],
                [0.086, 0.046, 0.006],
                tint(WOOD, 0.75 + 0.08 * i),
                6,
            )
    elif kind == 'vine':
        m.tube(
            [(0.27 * cos(i * 0.49), 0.271 * sin(i * 0.49), 0.051 + i * 0.006) for i in range(34)],
            0.042,
            '568334',
        )
        for i in range(6):
            a = tau * i / 6
            leaf(m, radial(a) * 0.24 + UP * 0.133, a, 0.25, -0.04, 0.098, 0.091, '779834')
        for j in range(8):
            a = j * 0.9
            m.ball(radial(a) * 0.27 + UP * (0.09 + j * 0.012), 0.028, tint('568334', 1.25), 6, 4)
    elif kind == 'star':
        for i in range(5):
            m.tube([(0, 0, 0.094), radial(i * tau / 5) * 0.326 + UP * 0.04], [0.103, 0.008], 'F66628', 6)
            for j in range(4):
                m.ball(radial(i * tau / 5) * (0.07 + j * 0.07) + UP * (0.16 - j * 0.025), 0.026, 'FFD166', 6, 3)
    elif kind == 'urchin':
        m.ball((0, 0, 0.129), 0.15, '47254F')
        for i in range(34):
            m.tube(
                [(0, 0, 0.129), radial(i * 2.4) * (0.2 + 0.07 * sin(i * 3)) + UP * m.rng.uniform(0.069, 0.425)],
                [0.024, 0.001],
                '5B3566' if i % 3 else '2E1B38',
                5,
            )
    elif kind.startswith('cap'):
        paint = kind[3:]
        m.tube([(0, 0, 0.014), (0.03, 0, 0.089), (0, 0, 0.274)], [0.068, 0.094, 0.049], CREAM)
        m.ball((0, 0, 0.245), (0.19, 0.185, 0.03), 'E8D9B8', 10, 4)
        for j in range(8):
            a = tau * j / 8
            m.tube([radial(a) * 0.05 + UP * 0.26, radial(a) * 0.17 + UP * 0.255], 0.008, 'C9B48A', 4)
        if paint == 'F88736':
            m.loft(
                [
                    (0, 0, 0.12, 0.046, 0.046),
                    (0, 0, 0.28, 0.234, 0.207),
                    (0, 0, 0.34, 0.254, 0.215),
                    (0, 0, 0.317, 0.082, 0.08),
                ],
                paint,
                11,
                0.17,
            )
        else:
            m.ball((0, 0, 0.26), (0.235, 0.228, 0.045), 'F8D79A')
            m.loft(
                [
                    (0, 0, 0.25, 0.239, 0.23),
                    (0, 0, 0.323, 0.196, 0.181),
                    (0, 0, 0.401, 0.12, 0.11),
                    (0, 0, 0.423, 0.04, 0.04),
                ],
                paint,
                12,
            )
            if paint == 'E04228':
                for i in range(12):
                    m.ball(
                        radial(i * 2.4) * (0.187 if i % 2 else 0.114) + UP * (0.324 if i % 2 else 0.396),
                        0.024,
                        CREAM,
                        6,
                        3,
                    )
    elif kind == 'worm':
        m.tube([(i * 0.042, 0.071 * sin(i), 0.04) for i in range(10)], 0.041, 'CA6B56')
        for i in range(9):  # segment rings
            m.tube([(i * 0.042, 0.071 * sin(i), 0.005), (i * 0.042, 0.071 * sin(i), 0.078)], 0.043, 'A34A3E', 7)
    elif kind == 'banana':
        for j in range(4):
            x = (j - 1.5) * 0.123
            m.tube(
                [
                    (x * 1.35, -0.277, 0.177),
                    (x, -0.111, 0.087),
                    (x * 0.74, 0.128, 0.077),
                    (x * 0.14, 0.27, 0.218),
                ],
                [0.026, 0.069, 0.061, 0.022],
                tint('FFC73F', 0.94 + j * 0.04),
                7,
            )
            m.tube([(x * 1.2, -0.2, 0.2), (x * 0.85, 0.05, 0.15), (x * 0.3, 0.24, 0.24)], 0.012, 'D99A26', 4)
        m.tube([(0, 0.27, 0.22), (0, 0.34, 0.32)], [0.045, 0.03], '6E7A2E', 6)
    elif kind == 'coconut':
        m.ball((-0.124, 0.062, 0.243), (0.258, 0.242, 0.252), '804123', 11, 7, wobble=0.068)
        for j in range(14):
            a = j * 2.4
            m.tube([(-0.124 + 0.2 * cos(a), 0.062 + 0.19 * sin(a), 0.16), (-0.124 + 0.24 * cos(a + 0.4), 0.062 + 0.23 * sin(a + 0.4), 0.34)], 0.011, tint('804123', 1.3), 4)
        for dx, dy in [(-0.05, 0), (0.05, 0.03), (0, -0.06)]:
            m.ball((-0.124 + dx, 0.062 + dy, 0.48), 0.028, '3E2415', 6, 4)
        m.loft(
            [
                (0.193, -0.134, 0.014, 0.075, 0.075),
                (0.193, -0.134, 0.09, 0.16, 0.16),
                (0.193, -0.134, 0.216, 0.2, 0.2),
            ],
            '874224',
            12,
        )
        m.tube([(0.193, -0.134, 0.216), (0.193, -0.134, 0.225)], 0.168, 'FFF7E4', 14)
        m.tube([(0.193, -0.134, 0.225), (0.193, -0.134, 0.229)], 0.092, 'C79B71', 12)
    elif kind == 'papaya':
        m.ball((0, 0, 0.136), (0.224, 0.367, 0.136), 'FAA319', 12, 6)
        m.ball((0, 0, 0.211), (0.215, 0.344, 0.084), 'FF8124', 12, 6)
        for i in range(22):
            m.ball((0.077 * cos(i * 2.4), 0.183 * sin(i * 2.4), 0.296), 0.029, '422423', 5, 3)
        m.tube([(0, -0.34, 0.2), (0, -0.42, 0.3)], [0.04, 0.025], '6E7A2E', 6)
    elif kind == 'pineapple':
        m.ball((0, 0, 0.284), (0.228, 0.228, 0.29), 'D67816', 10, 7)
        for i in range(5):
            for j in range(9):
                radius = 0.214 - 0.014 * (i - 2) ** 2
                p = radial(tau * (j + i * 0.5) / 9) * radius + UP * (0.105 + i * 0.089)
                m.ball(p, (0.055, 0.055, 0.062), 'F7B328', 5, 3)
        for i in range(9):
            leaf(m, (0, 0, 0.5), i * 2.4, 0.202, 0.045 + 0.034 * i, 0.051, 0.059, '548738')
        for j in range(12):
            a = j * 2.4
            m.ball((0.2 * cos(a), 0.2 * sin(a), 0.18 + 0.04 * (j % 4)), 0.03, '8A4E12', 5, 3)
    elif kind == 'moss':
        for i in range(14):
            m.ball(
                radial(i * 2.4) * (i * 0.022) + UP * 0.091,
                (0.133, 0.134, 0.116),
                ['55852E', '819536', 'A2AF36'][i % 3],
                6,
                4,
                wobble=0.23,
            )
    elif kind == 'egg':
        m.loft(
            [
                (0, 0, z, r, r)
                for z, r in [(0.008, 0.08), (0.092, 0.161), (0.211, 0.183), (0.346, 0.134), (0.432, 0.043)]
            ],
            'FFF7DC',
            12,
        )
        for i in range(14):  # speckled shell
            a = i * 2.4
            m.ball((0.14 * cos(a), 0.14 * sin(a), 0.16 + 0.16 * abs(sin(i))), 0.018, 'C9A86A', 5, 3)
    else:
        colors = {
            'mango': 'FFA92C',
            'clay': 'BD683B',
            'berry': 'EB2932',
            'potato': 'D7974A',
            'cotton': 'FFFFE1',
        }
        bunch = kind in ('berry', 'cotton')
        r = 0.114 if bunch else 0.226
        for i in range(4 if bunch else 1):
            p = radial(2 * i) * r if bunch else UP * 0
            m.ball(p + UP * r, (r, r * 0.92, r * 1.2), colors[kind], 11, 7, wobble=0.05 if kind in ('potato', 'clay') else 0.02)
        if kind == 'mango':
            m.ball((0.1, -0.12, 0.34), (0.13, 0.12, 0.1), 'F07D2E', 9, 6)
            m.tube([(0, 0, 0.48), (0.03, 0.05, 0.6)], [0.035, 0.02], '6E7A2E', 6)
        if kind == 'potato':
            for x, y, z in [(-0.12, -0.15, 0.32), (0.14, -0.1, 0.4), (0.02, 0.18, 0.36), (-0.16, 0.08, 0.22)]:
                m.ball((x, y, z), 0.032, 'A96F35', 6, 4)
        if kind == 'clay':
            for j in range(6):
                a = j * 2.4
                m.ball(radial(a) * 0.19 + UP * 0.18, 0.09, tint(colors[kind], 0.9 + j * 0.03), 7, 5, wobble=0.12)
        if kind == 'berry':
            m.tube([(0, 0, 0.22), (0, 0, 0.42)], [0.03, 0.018], '4E6E2E', 6)
            for i in range(4):
                p = radial(2 * i) * r
                m.ball((p.x * 0.7, p.y * 0.7, 0.26), 0.035, 'FF7A6B', 6, 4)
        if kind == 'cotton':  # open bolls with dark seeds
            for i in range(4):
                p = radial(2 * i) * r + UP * (r * 1.55)
                m.ball(p, 0.075, 'FFFFFF', 7, 4, wobble=0.18)
                m.ball(p + UP * 0.045, 0.028, '4C302C', 5, 3)
        if kind in ('berry', 'mango', 'cotton'):
            for i in range(5):
                leaf(
                    m,
                    (0, 0, r * 2.11),
                    i * 1.256,
                    0.156,
                    0.06,
                    0.072,
                    0.054,
                    '548738',
                )
        # round 2: surface detail per find kind (IDs 0-59 only)
    if kind == 'branch':
        for i in range(10):
            x = -0.45 + i * 0.1
            m.ball((x, 0.05 * sin(i * 2), 0.17), (0.05, 0.04, 0.03), tint(WOOD, 0.8 + i % 3 * 0.12), 6, 4)
        for j in range(4):
            leaf(m, (0.3 - j * 0.18, 0.12, 0.22), 0.8 + j * 0.7, 0.2, 0.09, 0.07, 0.06, '7FA83E')
    elif kind == 'root':
        for i in range(12):
            a = i * 2.4
            m.ball(radial(a) * 0.24 + UP * 0.13, (0.06, 0.05, 0.04), tint(WOOD, 0.75 + i % 3 * 0.14), 6, 4)
            m.tube([radial(a) * 0.4 + UP * 0.04, radial(a + 0.4) * 0.52 + UP * 0.02],
                   [0.025, 0.005], tint(WOOD, 0.85), 5)
    elif kind == 'vine':
        for i in range(14):
            a = i * 0.85
            leaf(m, radial(a) * 0.27 + UP * (0.12 + i * 0.008), a + 0.5, 0.18, 0.03, 0.06, 0.06,
                 '86B83E' if i % 2 else '5E8F2E')
            m.ball(radial(a + 0.3) * 0.28 + UP * 0.11, 0.032, 'A8C65A', 6, 4)
    elif kind.startswith('cap'):
        paint = kind[3:]
        for i in range(10):  # cap speckle + rim scallops
            a = i * 2.4
            m.ball(radial(a) * (0.1 + 0.09 * (i % 3) / 2) + UP * (0.4 - 0.03 * (i % 3)),
                   0.026, tint(paint, 1.3 if i % 2 else 0.75), 5, 3)
            m.ball(radial(tau * i / 16) * 0.225 + UP * 0.27, (0.045, 0.045, 0.03),
                   tint(paint, 0.88), 5, 3)
        for j in range(6):  # stem fibre streaks + base mycelium
            a = tau * j / 6
            m.tube([radial(a) * 0.07 + UP * 0.03, radial(a) * 0.055 + UP * 0.24], 0.011, 'C9B48A', 4)
            m.ball(radial(a) * 0.14 + UP * 0.03, (0.07, 0.06, 0.03), 'EFE3C4', 6, 4, wobble=0.15)
    elif kind == 'banana':
        for j in range(4):
            x = (j - 1.5) * 0.123
            for k in range(4):  # ridge lines + brown spots
                m.ball((x * (1.1 - k * 0.18), -0.2 + k * 0.14, 0.16 - k * 0.01), 0.02,
                       '8A5A2A' if k == 3 else tint('FFC73F', 1.12), 5, 3)
            m.ball((x * 1.35, -0.29, 0.18), 0.028, '5E4A1E', 6, 4)
    elif kind == 'coconut':
        for j in range(12):  # husk fibre strands
            a = j * 2.4
            m.tube([(-0.124 + 0.22 * cos(a), 0.062 + 0.21 * sin(a), 0.12),
                    (-0.124 + 0.25 * cos(a + 0.5), 0.062 + 0.24 * sin(a + 0.5), 0.36)],
                   0.009, tint('804123', 1.45 if j % 2 else 0.8), 4)
        for j in range(8):  # cracked half rim chips
            a = tau * j / 8
            m.ball((0.193 + 0.19 * cos(a), -0.134 + 0.19 * sin(a), 0.22), 0.03, '6E3A1E', 5, 3)
    elif kind == 'papaya':
        for i in range(12):  # skin freckles + seed cavity shading
            a = i * 2.4
            m.ball((0.19 * cos(a), 0.3 * sin(a), 0.22), 0.024, tint('FAA319', 0.82), 5, 3)
        m.ball((0, 0, 0.285), (0.13, 0.24, 0.045), 'E86A1E', 9, 5)
    elif kind == 'pineapple':
        for i in range(12):  # scale centre dots + crown inner leaves
            a = i * 2.4
            m.ball((0.21 * cos(a), 0.21 * sin(a), 0.14 + 0.035 * (i % 6)), 0.026, '7A4A12', 5, 3)
        for i in range(6):
            leaf(m, (0, 0, 0.54), i * 1.05 + 0.4, 0.15, 0.16, 0.04, 0.045, '6FA843')
    elif kind == 'moss':
        for i in range(14):  # spore stalks + pale tips
            a = i * 2.4
            p = radial(a) * (0.05 + i * 0.014)
            m.tube([p + UP * 0.16, p + UP * 0.3], 0.008, '8A6F3E', 4)
            m.ball(p + UP * 0.32, 0.026, 'C9D66B', 5, 3)
            m.ball(p + UP * 0.14, (0.07, 0.07, 0.05), ['6E9A36', '93B83E'][i % 2], 6, 4, wobble=0.2)
    elif kind == 'mango':
        for i in range(12):  # blush gradient patches + lenticel dots
            a = i * 2.4
            m.ball((0.19 * cos(a), 0.17 * sin(a), 0.3 + 0.08 * sin(i)), (0.07, 0.06, 0.05),
                   ['F07D2E', 'FFC73F', 'E86A3A'][i % 3], 6, 4)
    elif kind == 'potato':
        for i in range(10):
            a = i * 2.4
            m.ball((0.19 * cos(a), 0.17 * sin(a), 0.28 + 0.1 * sin(i * 2)), (0.05, 0.045, 0.04),
                   tint('D7974A', 0.85 + i % 3 * 0.1), 6, 4, wobble=0.15)
    elif kind == 'clay':
        for i in range(10):  # wet sheen lumps + grit stones
            a = i * 2.4
            m.ball(radial(a) * 0.17 + UP * (0.16 + 0.05 * (i % 3)), 0.07,
                   tint('BD683B', 1.12 if i % 2 else 0.88), 7, 5, wobble=0.14)
            m.ball(radial(a + 0.5) * 0.24 + UP * 0.06, 0.035, '9AA39B', 5, 3)
    elif kind == 'berry':
        for i in range(4):  # glossy highlight + calyx per berry
            p = radial(2 * i) * 0.114
            m.ball((p.x - 0.04, p.y - 0.05, 0.24), 0.032, 'FFB0A0', 6, 4)
            for j in range(5):
                leaf(m, (p.x, p.y, 0.27), j * 1.256 + i, 0.09, 0.02, 0.03, 0.035, '4E7A34')

    # Second pass: contents, nests and surface texture for section-4 finds.
    if kind == 'star':
        for i in range(5):
            for j in range(5):
                p = radial(i * tau / 5) * (0.06 + j * 0.06) + UP * (0.175 - j * 0.026)
                m.ball(p, 0.02, 'FFE3A3', 5, 3)
        m.ball((0, 0, 0.21), 0.055, 'D94F26', 7, 4)
    elif kind == 'urchin':
        for i in range(18):
            m.tube([(0, 0, 0.14), radial(i * 2.7 + 0.4) * (0.24 + 0.05 * sin(i * 2)) + UP * (0.1 + 0.3 * abs(sin(i * 1.3)))], [0.016, 0.001], '7A4A86' if i % 3 else '24142E', 4)
        m.ball((0, 0, 0.3), 0.07, '5B3566', 8, 5)
    elif kind == 'worm':
        m.tube([(i * 0.04 - 0.05, -0.22 + 0.06 * cos(i * 0.9), 0.035) for i in range(9)], 0.034, 'B85A48')
        for i in range(8):
            m.ball((-0.15 + i * 0.07, -0.08 + 0.16 * sin(i * 2.1), 0.025), (0.055, 0.045, 0.03), '5E4630', 6, 4, wobble=0.2)
    elif kind == 'egg':
        for i in range(12):  # twig nest under the egg
            a = tau * i / 12
            m.tube([radial(a) * 0.3 + UP * 0.03, radial(a + 0.55) * 0.34 + UP * 0.07], [0.028, 0.018], tint(WOOD, 0.85 + 0.1 * (i % 3)), 5)
        for i in range(8):
            a = i * 2.4 + 0.7
            m.ball((0.16 * cos(a), 0.16 * sin(a), 0.13 + 0.2 * abs(cos(i))), 0.014, 'B98F58', 5, 3)
    elif kind == 'cotton':
        m.tube([(0, 0, 0.05), (0.04, 0.02, 0.52)], [0.035, 0.02], '6E5A38', 6)
        for i in range(5):
            a = tau * i / 5 + 0.3
            p = radial(a) * 0.27 + UP * (0.34 + 0.07 * (i % 2))
            m.tube([(0.02, 0.01, 0.34), p], [0.018, 0.01], '6E5A38', 5)
            m.ball(p, 0.085, 'FFFFFF', 7, 4, wobble=0.22)
            m.ball(p + UP * -0.055, (0.055, 0.055, 0.04), '7A5A34', 6, 4)
    return m
