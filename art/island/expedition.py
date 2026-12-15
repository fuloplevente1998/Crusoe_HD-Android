"""Dedicated models for the gameplay-expansion items (IDs 120-143).

Handmade, worn island style: lashed wood, rope bindings, patched canvas,
visible stitching. Blender Z is up, -Y faces the player. Sizes follow the
camp kit (structures ~2 m footprint, small finds ~0.6-0.9 m).
"""

from math import sin, cos, pi, tau
from mesh import Shape, UP, tint
from flora import radial
from props import WOOD, DARK, ROPE, CREAM, STEEL, DECK, BRASS

EXPEDITION = (
    "herb resin coir charcoal driedFish herbTea rainwater smokedFish "
    "preservedFruit collector dryingRack bigChest hammock fishTrap lantern "
    "repairKit waterskin shelter sailRaft navKit signalPart expeditionPack "
    "lens treasureChest"
)
LINEN = "EED6A5"
HEMP = "C8A15C"
IRON = "5A4A44"
WATER = "3FA8C9"
LEAF = "4E8F3A"


def bind(m, x, y, z, r, color=ROPE):
    for k in range(3):
        m.tube([(x, y, z + 0.035 * k), (x, y, z + 0.035 * k + 0.03)], r, color, 10)


def ring(m, x, y, z, r, color, tube=0.03, n=14):
    pts = [(x + r * cos(tau * i / n), y + r * sin(tau * i / n), z) for i in range(n + 1)]
    m.tube(pts, tube, color, 5)


def pouch(m, x, y, z, r, paint):
    m.loft(
        [
            (x, y, z, r * 0.55, r * 0.49),
            (x, y, z + r * 0.56, r, r * 0.79),
            (x, y, z + r * 1.52, r * 0.77, r * 0.62),
            (x, y, z + r * 1.82, r * 0.38, r * 0.33),
            (x, y, z + r * 2.03, r * 0.51, r * 0.42),
        ],
        paint,
        10,
        0.12,
    )
    for sign in (-1, 1):
        m.tube(
            [
                (x + sign * u * r, y - 0.14 * r, z + h * r)
                for u, h in ((0.36, 0.04), (0.89, 0.37), (1, 0.59), (0.774, 1.51), (0.372, 1.82))
            ],
            r * 0.052,
            DARK,
            5,
        )
        for k in range(9):
            h = 0.58 + 0.106 * k
            u = 0.981 - 0.236 * (h - 0.58)
            m.tube(
                [
                    (x + sign * r * (u - 0.065), y - 0.259 * r, z + h * r),
                    (x + sign * r * u, y - 0.119 * r, z + (h + 0.054) * r),
                ],
                r * 0.024,
                LINEN,
                4,
            )
    bind(m, x, y, z + 1.79 * r, r * 0.46)
    m.tube(
        [(x, y - r * 0.61, z + r * 1.4), (x + r * 0.98, y, z + r * 2.14),
         (x + r * 1.12, y, z + r), (x + r * 0.75, y, z + r * 0.44)],
        0.023,
        HEMP,
        5,
    )


def herb(m):
    # Medicinal plant: leafy rosette with pale flowers on a soil mound.
    m.ball((0, 0, 0.05), (0.42, 0.42, 0.14), "5C4028", 10, 5, wobble=0.08)
    for i in range(9):
        a = tau * i / 9
        tip = radial(a) * 0.44 + UP * (0.34 + 0.1 * sin(i * 2.3))
        m.tube([(0, 0, 0.1), radial(a) * 0.2 + UP * 0.3, tip], [0.035, 0.028, 0.012],
               tint(LEAF, 0.85 + 0.05 * i), 6)
        m.ball(tip, (0.13, 0.07, 0.045), tint(LEAF, 1.05), 7, 4, tilt=0.5)
    for i in range(5):
        a = tau * i / 5 + 0.4
        top = radial(a) * 0.16 + UP * 0.62
        m.tube([(0, 0, 0.12), top], 0.02, LEAF, 5)
        for j in range(5):
            m.ball(top + radial(tau * j / 5) * 0.055, 0.045, "FFF3D6", 6, 4)
        m.ball(top + UP * 0.03, 0.035, "F2B544", 6, 4)


def resin(m):
    # Amber resin lumps gathered on a bark slab.
    m.box((0, 0, 0.06), (0.85, 0.6, 0.12), "6B4429", 0.05, 0.2)
    for i, (x, y, r) in enumerate([(-0.2, 0.05, 0.2), (0.12, -0.1, 0.16), (0.22, 0.14, 0.13),
                                   (-0.05, 0.18, 0.11), (0.02, -0.2, 0.1)]):
        m.ball((x, y, 0.12 + r * 0.55), (r, r * 0.85, r * 0.75),
               tint("D9822B", 0.9 + 0.08 * i), 9, 6, wobble=0.1)
        m.ball((x - r * 0.3, y - r * 0.3, 0.12 + r * 1.1), r * 0.32, "F4B95C", 7, 4)


def coir(m):
    # Coconut-fibre bundle: twisted strands tied in the middle.
    for i in range(14):
        a = tau * i / 14
        x, y = 0.16 * cos(a), 0.16 * sin(a)
        m.tube([(x * 1.7, y * 1.7, 0.02), (x * 0.55, y * 0.55, 0.34),
                (x * 1.25, y * 1.25, 0.62), (x * 1.9, y * 1.9, 0.8)],
               [0.035, 0.04, 0.035, 0.014], tint("A87B45", 0.85 + 0.03 * i), 5)
    bind(m, 0, 0, 0.3, 0.17, DARK)
    m.tube([(0.1, -0.1, 0.36), (0.34, -0.3, 0.2), (0.42, -0.36, 0.04)], 0.025, ROPE, 5)


def charcoal(m):
    # Charred logs and lumps in a shallow pit.
    m.tube([(0, 0, 0.01), (0, 0, 0.09)], 0.5, "3A3A3A", 14)
    for i in range(8):
        a = tau * i / 8
        m.ball(radial(a) * 0.52 + UP * 0.1, (0.16, 0.14, 0.11), "8A7A68", 7, 4, wobble=0.09)
    for i in range(5):
        a = i * 1.25
        m.tube([radial(a) * 0.34 + UP * 0.12, radial(a + 2.4) * 0.3 + UP * 0.2],
               [0.075, 0.06], "242424", 7)
    for i in range(7):
        a = tau * i / 7
        m.ball(radial(a) * 0.2 + UP * 0.16, 0.09, tint("333333", 0.9 + 0.06 * i), 7, 5, wobble=0.12)


def hanging_fish(m, color, dark):
    # Split fish hanging from a peg by the tail, scored flesh.
    m.ball((0, 0, 0.42), (0.34, 0.09, 0.3), color, 11, 7)
    m.patch([(-0.28, 0, 0.62), (-0.52, 0, 0.86), (-0.44, 0, 0.58)], dark)
    m.patch([(-0.28, 0, 0.62), (-0.52, 0, 0.4), (-0.44, 0, 0.58)], dark)
    m.tube([(-0.44, 0, 0.6), (-0.44, 0, 0.95)], 0.02, ROPE, 5)
    for s in (-1, 1):
        m.ball((0.2, s * 0.075, 0.52), 0.04, "1F2434", 6, 4)
        for k in range(4):
            x = -0.12 + 0.11 * k
            m.tube([(x, s * 0.085, 0.28), (x + 0.05, s * 0.085, 0.56)], 0.014, dark, 4)


def herb_tea(m):
    # Clay cup of tea with herb leaves, on a woven mat.
    m.tube([(0, 0, 0.01), (0, 0, 0.05)], 0.42, HEMP, 14)
    ring(m, 0, 0, 0.055, 0.34, DARK, 0.016)
    m.loft([(0, 0, z, r, r) for z, r in [(0.05, 0.2), (0.16, 0.3), (0.42, 0.34), (0.5, 0.32)]],
           "B8693C", 14)
    m.tube([(0, 0, 0.47), (0, 0, 0.5)], 0.29, "7A5A2E", 14)
    m.tube([(0.3, 0, 0.42), (0.52, 0, 0.36), (0.3, 0, 0.2)], 0.045, "9C552F", 7)
    for i in range(4):
        a = tau * i / 4 + 0.5
        m.ball(radial(a) * 0.15 + UP * 0.52, (0.09, 0.045, 0.025), LEAF, 7, 4, tilt=0.4)
    for i in range(3):
        x = -0.1 + 0.1 * i
        m.tube([(x, 0, 0.55), (x + 0.06, 0, 0.78), (x - 0.04, 0, 0.98)], 0.016, "E8E2D2", 5)


def rainwater(m):
    # Gourd bowl of collected rainwater with a leaf spout.
    m.loft([(0, 0, z, r, r) for z, r in [(0.02, 0.24), (0.14, 0.4), (0.4, 0.44), (0.48, 0.4)]],
           "8A6B35", 14, 0.06)
    m.tube([(0, 0, 0.45), (0, 0, 0.48)], 0.37, WATER, 14)
    ring(m, 0, 0, 0.485, 0.2, "ACEEEB", 0.012)
    ring(m, 0, 0, 0.485, 0.1, "ACEEEB", 0.01)
    m.patch([(-0.1, -0.36, 0.5), (0.1, -0.36, 0.5), (0.16, -0.72, 0.78), (-0.16, -0.72, 0.78)], LEAF)
    m.tube([(0, -0.36, 0.51), (0, -0.72, 0.79)], 0.02, tint(LEAF, 0.8), 5)


def preserved_fruit(m):
    # Dried fruit slices strung on a cord over a leaf plate.
    m.ball((0, 0, 0.04), (0.5, 0.42, 0.08), tint(LEAF, 0.85), 11, 5)
    m.tube([(-0.55, 0, 0.06), (-0.55, 0, 0.72)], 0.04, WOOD, 7)
    m.tube([(0.55, 0, 0.06), (0.55, 0, 0.72)], 0.04, WOOD, 7)
    m.tube([(-0.55, 0, 0.72), (0, 0, 0.62), (0.55, 0, 0.72)], 0.018, ROPE, 5)
    for i in range(6):
        x = -0.42 + 0.17 * i
        z = 0.68 - 0.1 * (1 - (x / 0.55) ** 2)
        m.tube([(x, -0.03, z - 0.24), (x, 0.03, z - 0.24)], 0.11,
               ["E8A13C", "C95F2E", "EBC25A"][i % 3], 10)
        m.tube([(x, -0.045, z - 0.24), (x, -0.035, z - 0.24)], 0.07, "F7DC9A", 10)


def collector(m):
    # Rain collector: canvas funnel on lashed poles over a stave barrel.
    for s in (-1, 1):
        for t in (-1, 1):
            x, y = s * 0.68, t * 0.477
            m.tube([(x * 1.14, y * 1.27, 0), (x, y, 1.652)], [0.067, 0.048], WOOD)
            bind(m, x, y, 1.42, 0.075)
    for s in (-1, 1):
        m.tube([(-0.79, s * 0.477, 1.51), (0.79, s * 0.477, 1.51)], 0.055, DECK)
    m.loft([(0, 0, z, r, r) for z, r in [(0, 0.42), (0.46, 0.518), (0.913, 0.455)]], DECK, 14, 0.18)
    for j in range(14):
        a = tau * j / 14
        m.tube([(r * cos(a), r * sin(a), h) for r, h in ((0.42, 0), (0.518, 0.46), (0.455, 0.913))],
               0.012, DARK, 4)
    for z, r in [(0.129, 0.465), (0.684, 0.494), (0.899, 0.464)]:
        ring(m, 0, 0, z, r, IRON, 0.039)
    m.ball((0, 0, 0.917), (0.43, 0.43, 0.018), WATER, 14, 4)
    ring(m, 0, 0, 0.936, 0.159, "ACEEEB", 0.008)
    for s in (-1, 1):
        m.patch([(-0.68, s * 0.477, 1.53), (0.68, s * 0.477, 1.53),
                 (0.068, s * 0.06, 1.122), (-0.068, s * 0.06, 1.122)], LINEN)
        m.patch([(s * 0.68, -0.477, 1.53), (s * 0.68, 0.477, 1.53),
                 (s * 0.068, 0.06, 1.122), (s * 0.068, -0.06, 1.122)], tint(LINEN, 0.94))
    ring(m, 0, 0, 1.13, 0.09, ROPE, 0.025, 10)


def drying_rack(m):
    # A-frame rack with fish and fruit drying on cords.
    for s in (-1, 1):
        for t in (-1, 1):
            m.tube([(s * 0.85, t * 0.55, 0), (s * 0.85, t * 0.12, 1.35)], [0.06, 0.045], WOOD)
        bind(m, s * 0.85, 0, 1.28, 0.08)
        m.tube([(s * 0.85, -0.42, 0.55), (s * 0.85, 0.42, 0.55)], 0.035, DECK)
    for z in (1.32, 0.95):
        m.tube([(-0.95, 0, z), (0.95, 0, z)], 0.04, DECK)
    for i in range(4):
        x = -0.66 + 0.44 * i
        m.tube([(x, 0, 1.32), (x, 0, 1.18)], 0.016, ROPE, 5)
        m.ball((x, 0, 0.92), (0.17, 0.05, 0.26), ["C98A4B", "A96A38"][i % 2], 10, 7)
        m.patch([(x - 0.1, 0, 1.12), (x + 0.1, 0, 1.12), (x, 0, 1.3)], "8A5A30")
    for i in range(5):
        x = -0.7 + 0.35 * i
        m.tube([(x, -0.025, 0.78), (x, 0.025, 0.78)], 0.1, ["E8A13C", "C95F2E"][i % 2], 10)
        m.tube([(x, 0, 0.95), (x, 0, 0.88)], 0.014, ROPE, 4)


def chest(m, treasure=False):
    # Iron-bound plank chest; treasure variant open with gold inside.
    w, d, h = (1.25, 0.8, 0.72) if treasure else (1.45, 0.9, 0.85)
    for i in range(4):
        z = h * (i + 0.5) / 4
        m.box((0, 0, z), (w, d, h / 4 - 0.015), tint(DECK, 0.92 + 0.05 * i), 0.03)
    if treasure:
        m.ball((0, 0, h + 0.02), (w * 0.42, d * 0.4, 0.16), "E8B93C", 12, 6, wobble=0.06)
        for i in range(9):
            a = tau * i / 9
            m.tube([(0.34 * cos(a), 0.2 * sin(a), h + 0.13), (0.34 * cos(a), 0.2 * sin(a), h + 0.17)],
                   0.07, BRASS, 9)
        m.ball((0.15, -0.1, h + 0.2), 0.07, "C23B4E", 8, 5)
        m.ball((-0.2, 0.12, h + 0.18), 0.06, "3FA8C9", 8, 5)
        # Open lid leaning back.
        m.box((0, d * 0.62, h + 0.34), (w, 0.09, 0.72), DECK, 0.03)
        m.box((0, d * 0.56, h + 0.34), (w * 0.96, 0.04, 0.64), WOOD, 0.02)
    else:
        m.box((0, 0, h + 0.09), (w + 0.06, d + 0.06, 0.18), WOOD, 0.07)
        m.box((0, 0, h + 0.2), (w * 0.8, d * 0.8, 0.08), tint(DECK, 1.05), 0.04)
    for x in (-w * 0.36, w * 0.36):
        m.box((x, -d / 2 - 0.012, h / 2), (0.11, 0.03, h), IRON, 0.01)
        m.box((x, d / 2 + 0.012, h / 2), (0.11, 0.03, h), IRON, 0.01)
        if not treasure:
            m.box((x, 0, h + 0.19), (0.11, d + 0.08, 0.04), IRON, 0.01)
        for z in (0.14, h - 0.14):
            m.ball((x, -d / 2 - 0.035, z), 0.032, BRASS, 7, 5)
    m.box((0, -d / 2 - 0.03, h * 0.78), (0.2, 0.05, 0.26), IRON, 0.02)
    m.ball((0, -d / 2 - 0.07, h * 0.72), 0.055, BRASS, 8, 5)
    for s in (-1, 1):
        m.tube([(s * (w / 2 + 0.02), -0.16, h * 0.55), (s * (w / 2 + 0.16), 0, h * 0.42),
                (s * (w / 2 + 0.02), 0.16, h * 0.55)], 0.035, IRON, 7)


def hammock(m):
    for s in (-1, 1):
        m.tube([(s, 0, 0), (s * 1.1, 0, 1.42)], [0.105, 0.068], WOOD)
        bind(m, s * 1.078, 0, 1.22, 0.093)
        for k in range(4):
            bind(m, s * 1.08, 0, 1.16 + 0.041 * k, 0.105 - 0.006 * (k % 2))
    for j in range(13):
        v = (j - 6) / 6
        path = []
        for k in range(-6, 7):
            t = k / 6
            path.append((1.08 * t, 0.45 * v * (1 - t * t),
                         0.423 + 0.80 * t * t + 0.227 * v * v * (1 - t * t)))
        m.tube(path, 0.038, [HEMP, LINEN, "BD7A43", LINEN][j % 4], 5)
    for k in range(-5, 6):
        t = k / 6
        m.tube([(1.08 * t, 0.45 * v * (1 - t * t), 0.462 + 0.8 * t * t + 0.227 * v * v * (1 - t * t))
                for v in [j / 6 for j in range(-6, 7)]], 0.013, DARK, 4)
        for s in (-1, 1):
            y = s * 0.45 * (1 - t * t)
            z = 0.65 + 0.573 * t * t
            m.tube([(1.08 * t, y, z), (1.08 * t + 0.052, y * 1.08, z - 0.118),
                    (1.08 * t + 0.121, y * 0.984, z + 0.052 * t)], 0.016, HEMP, 4)


def fish_trap(m):
    # Woven funnel trap lying on its side, rope and float attached.
    rings = [(-0.75, 0.16), (-0.45, 0.34), (0.0, 0.46), (0.45, 0.42), (0.75, 0.3)]
    for i in range(12):
        a = tau * i / 12
        m.tube([(x, r * cos(a), 0.48 + r * sin(a)) for x, r in rings], 0.028,
               tint(HEMP, 0.88 + 0.04 * (i % 3)), 5)
    for x, r in rings:
        pts = [(x, r * cos(tau * i / 14), 0.48 + r * sin(tau * i / 14)) for i in range(15)]
        m.tube(pts, 0.024, DARK, 5)
    # Inner funnel cone.
    for i in range(8):
        a = tau * i / 8
        m.tube([(0.75, 0.3 * cos(a), 0.48 + 0.3 * sin(a)),
                (0.35, 0.12 * cos(a), 0.48 + 0.12 * sin(a))], 0.02, ROPE, 4)
    m.ball((-0.2, 0, 0.4), (0.24, 0.08, 0.11), "7A9BA8", 10, 6)
    m.tube([(-0.75, 0, 0.55), (-1.05, -0.3, 0.35), (-1.2, -0.45, 0.12)], 0.022, ROPE, 5)
    m.ball((-1.22, -0.47, 0.14), 0.13, "C95F2E", 9, 6)


def lantern(m):
    # Storm lantern: iron frame, warm glass, rope-wrapped handle.
    m.tube([(0, 0, 0.02), (0, 0, 0.14)], 0.34, IRON, 14)
    m.loft([(0, 0, z, r, r) for z, r in [(0.14, 0.26), (0.3, 0.3), (0.72, 0.28), (0.86, 0.22)]],
           "FFD98A", 14, 0.05)
    m.ball((0, 0, 0.5), (0.11, 0.11, 0.2), "FF9A3C", 9, 6)
    for i in range(4):
        a = tau * i / 4 + pi / 4
        m.tube([(0.32 * cos(a), 0.32 * sin(a), 0.1), (0.3 * cos(a), 0.3 * sin(a), 0.92)],
               0.035, IRON, 6)
    ring(m, 0, 0, 0.16, 0.33, IRON, 0.03)
    ring(m, 0, 0, 0.88, 0.3, IRON, 0.03)
    m.loft([(0, 0, z, r, r) for z, r in [(0.88, 0.34), (1.02, 0.26), (1.12, 0.12)]], "74412B", 14)
    m.tube([(-0.3, 0, 0.95), (-0.34, 0, 1.3), (0, 0, 1.44), (0.34, 0, 1.3), (0.3, 0, 0.95)],
           0.032, IRON, 7)
    for k in range(5):
        x = -0.12 + 0.06 * k
        m.tube([(x, 0, 1.415), (x + 0.03, 0, 1.435)], 0.042, ROPE, 6)


def repair_kit(m):
    # Tool roll: canvas wrap, iron tools, rope tie.
    for i in range(4):
        m.box((0, (i - 1.5) * 0.161, 0.057), (0.876, 0.159, 0.112),
              tint(WOOD, 1 + 0.1 * sin(i)), 0.03)
        m.box((-0.239 + i * 0.147, -0.028, 0.137), (0.079, 0.484, 0.038), IRON, 0.009)
        m.ball((-0.291 + i * 0.147, 0.19, 0.172), 0.053, DECK, 6, 3)
    for y in (-0.22, 0.19):
        m.tube([(0.363, y, 0.166), (0.363, y + 0.039, 0.166)], 0.146, DARK, 9)
    for s in (-1, 1):
        m.tube([(-0.46, s * 0.3, 0.122), (0.279, s * 0.3, 0.122)], 0.025, LINEN, 5)
    m.tube([(0.363, -0.377, 0.166), (0.363, 0.369, 0.166)], 0.13, HEMP, 10)
    m.tube([(0.363, -0.2, 0.3), (0.55, -0.42, 0.12), (0.62, -0.5, 0.03)], 0.022, ROPE, 5)


def shelter(m):
    # Improved shelter: lashed frame, thatch roof, canvas side, bedroll.
    for s in (-1, 1):
        for t in (-1, 1):
            m.tube([(s * 0.95, t * 0.8, 0), (s * 0.88, t * 0.74, 1.15)], [0.07, 0.055], WOOD)
            bind(m, s * 0.89, t * 0.75, 1.02, 0.075)
    m.tube([(0, -0.85, 1.85), (0, 0.85, 1.85)], 0.06, WOOD)
    for s in (-1, 1):
        for j in range(7):
            y = -0.84 + 0.28 * j
            m.tube([(0, y, 1.87), (s * 1.15, y, 1.05)], [0.045, 0.035], DECK, 6)
        for k in range(4):
            t = k / 3
            m.box((s * (0.25 + 0.72 * t), 0, 1.78 - 0.62 * t), (0.42, 1.85, 0.07),
                  tint("C9A24B", 0.9 + 0.07 * k), 0.03)
        m.patch([(s * 0.92, 0.78, 0.05), (s * 0.92, -0.2, 0.05),
                 (s * 0.9, -0.2, 1.1), (s * 0.9, 0.78, 1.1)], tint(LINEN, 0.95))
    m.patch([(-0.9, 0.8, 0.05), (0.9, 0.8, 0.05), (0, 0.8, 1.8)], "8A6B35")
    m.box((0, 0.1, 0.09), (1.5, 1.3, 0.1), "7A5A38", 0.04)
    m.tube([(-0.45, -0.35, 0.24), (0.45, -0.35, 0.24)], 0.13, "985536", 10)
    for x in (-0.28, 0.28):
        m.tube([(x - 0.03, -0.35, 0.24), (x + 0.03, -0.35, 0.24)], 0.14, ROPE, 10)


def sail_raft(m):
    # Log raft with mast, patched square sail and steering oar.
    for i in range(7):
        x = -0.96 + 0.32 * i
        m.tube([(x, -1.05, 0.14), (x, 1.05, 0.14)], [0.15, 0.14],
               tint(WOOD, 0.9 + 0.05 * (i % 3)), 9)
    for y in (-0.8, 0.8):
        m.tube([(-1.1, y, 0.3), (1.1, y, 0.3)], 0.06, DECK, 7)
        for x in (-0.8, 0, 0.8):
            bind(m, x, y, 0.26, 0.09)
    m.tube([(0, 0.64, 0.321), (0, 0.64, 3.04)], [0.08, 0.047], WOOD)
    for h in (1.238, 2.896):
        m.tube([(-1.04, 0.64, h), (1.04, 0.64, h)], 0.047, DARK)
        bind(m, 0, 0.64, h - 0.05, 0.091)
    strips = []
    for j in range(9):
        t = j / 8
        strips.append(m.points(
            [(0.957 * i, 0.64 + 0.457 * sin(pi * t) * (1 - 0.28 * i * i),
              1.24 + 1.65 * t + 0.073 * i * i) for i in (-1, -0.5, 0, 0.5, 1)]))
    for j in range(8):
        for k in range(4):
            m.face([strips[j][k], strips[j][k + 1], strips[j + 1][k + 1], strips[j + 1][k]],
                   "B88351" if j == 3 and k == 1 else LINEN, 0.06)
    for j in range(1, 8):
        t = j / 8
        for sign in (-1, 1):
            m.tube([(sign * 0.952, 0.64 + 0.319 * sin(pi * u), 1.313 + 1.65 * u)
                    for u in (t, t + 0.066)], 0.019, HEMP, 4)
    for s in (-1, 1):
        m.tube([(s, 0.63, 1.25), (s * 1.05, -0.85, 0.35)], 0.02, ROPE, 5)
    m.tube([(0.85, -0.7, 0.9), (1.15, -1.25, 0.1)], [0.045, 0.035], WOOD, 7)
    m.box((1.18, -1.32, 0.12), (0.16, 0.34, 0.04), DECK, 0.02)


def nav_kit(m):
    # Chart, compass and brass spyglass on a canvas sheet.
    m.box((0, 0, 0.041), (0.901, 0.59, 0.071), LINEN, 0.015)
    for i in (-1, 1):
        m.tube([(i * 0.423, -0.34, 0.097), (i * 0.357, 0.344, 0.097)], 0.067, CREAM)
    for j in range(6):
        m.ball((0.165 * sin(j), 0.197 * cos(j * 2), 0.083), (0.053, 0.039, 0.013), "887443", 6, 3)
    m.tube([(-0.185, -0.133, 0.08), (-0.185, -0.133, 0.173)], 0.182, BRASS, 14)
    ring(m, -0.185, -0.133, 0.174, 0.148, DARK)
    m.box((-0.185, -0.133, 0.191), (0.044, 0.276, 0.022), "9C2E19", 0.004)
    m.tube([(0.16, 0.16, 0.12), (0.42, -0.05, 0.12)], [0.055, 0.04], BRASS, 10)
    m.tube([(0.42, -0.05, 0.12), (0.5, -0.11, 0.12)], 0.045, DARK, 10)
    m.ball((0.51, -0.12, 0.12), 0.032, "ACEEEB", 8, 5)


def signal_part(m):
    # Signal-light part: iron frame, mirror dish and oil reservoir.
    for s in (-1, 1):
        m.tube([(s * 0.42, 0, 0), (s * 0.3, 0, 0.85)], [0.055, 0.045], WOOD, 7)
        bind(m, s * 0.32, 0, 0.72, 0.065)
    m.tube([(-0.5, 0, 0.18), (0.5, 0, 0.18)], 0.04, DECK, 7)
    m.loft([(0, 0.05, z, r, r * 0.8) for z, r in [(0.55, 0.3), (0.75, 0.38), (0.95, 0.3)]],
           STEEL, 14, 0.08)
    m.ball((0, -0.12, 0.78), (0.24, 0.1, 0.24), "FFE9A8", 12, 7)
    ring(m, 0, -0.14, 0.78, 0.26, BRASS, 0.025)
    m.loft([(0, 0.28, z, r, r) for z, r in [(0.18, 0.14), (0.34, 0.19), (0.48, 0.13)]],
           "74412B", 12)
    m.tube([(0, 0.28, 0.48), (0, 0.1, 0.66)], 0.03, IRON, 6)
    m.ball((0, -0.05, 0.7), 0.07, "FF9A3C", 8, 5)


def expedition_pack(m):
    # Framed pack with bedroll, side pouches and front pocket.
    m.box((0, -0.224, 0.29), (0.34, 0.159, 0.315), HEMP, 0.036)
    m.box((0, -0.286, 0.406), (0.373, 0.092, 0.146), "74412B", 0.032)
    m.box((0, -0.342, 0.359), (0.069, 0.029, 0.152), DARK)
    m.ball((0, -0.366, 0.31), 0.027, BRASS, 6, 3)
    for j in range(10):
        x = -0.146 + j * 0.032
        m.tube([(x, -0.338, 0.386), (x + 0.014, -0.338, 0.371)], 0.006, LINEN, 4)
    for s in (-1, 1):
        m.tube([(s * 0.501, 0.004 * j * cos(j * 0.57), 0.759 + 0.004 * j * sin(j * 0.57))
                for j in range(28)], 0.012, HEMP, 4)
        m.tube([(s * 0.239, 0.163, 0.632), (s * 0.261, 0.34, 0.414), (s * 0.225, 0.188, 0.186)],
               0.039, DARK, 6)
    m.box((0, 0, 0.377), (0.729, 0.39, 0.752), WOOD, 0.077)
    m.tube([(-0.495, 0, 0.759), (0.495, 0, 0.759)], 0.13, LINEN, 10)
    for s in (-1, 1):
        pouch(m, s * 0.395, -0.047, 0.053, 0.155, HEMP)
        m.box((s * 0.216, -0.207, 0.442), (0.083, 0.032, 0.771), DARK)
        m.box((s * 0.216, -0.233, 0.35), (0.119, 0.038, 0.102), BRASS)
        m.tube([(s * 0.214, 0, 0.751), (s * 0.28, 0, 0.751)], 0.139, DARK)


def lens(m):
    # Lighthouse lens: brass rings and glass prisms on a stone base.
    m.tube([(0, 0, 0.02), (0, 0, 0.16)], 0.46, "8A7A68", 14)
    ring(m, 0, 0, 0.2, 0.4, BRASS, 0.045)
    ring(m, 0, 0, 0.92, 0.4, BRASS, 0.045)
    for i in range(8):
        a = tau * i / 8
        x, y = 0.4 * cos(a), 0.4 * sin(a)
        m.tube([(x, y, 0.2), (x, y, 0.92)], 0.035, BRASS, 6)
        a2 = a + tau / 16
        m.patch([(0.38 * cos(a), 0.38 * sin(a), 0.26), (0.38 * cos(a2), 0.38 * sin(a2), 0.26),
                 (0.38 * cos(a2), 0.38 * sin(a2), 0.86), (0.38 * cos(a), 0.38 * sin(a), 0.86)],
                "BFE6F2")
    for z in (0.42, 0.62):
        ring(m, 0, 0, z, 0.4, BRASS, 0.022)
    m.ball((0, 0, 0.56), (0.16, 0.16, 0.24), "FFD98A", 10, 7)
    m.loft([(0, 0, z, r, r) for z, r in [(0.96, 0.42), (1.08, 0.28), (1.16, 0.1)]], "74412B", 14)


def detail2(m, kind):
    """Second refinement pass: contents, lashings, wear, asymmetry."""
    if kind == "herb":
        for i in range(7):
            a = tau * i / 7 + 0.3
            m.tube([radial(a) * 0.1 + UP * 0.08, radial(a) * 0.38 + UP * 0.03], 0.018, "7A5A38", 5)
            m.ball(radial(a) * 0.34 + UP * 0.3, (0.1, 0.055, 0.035), tint(LEAF, 0.75), 7, 4, tilt=0.7)
            m.ball(radial(a) * 0.3 + UP * 0.42, 0.022, "DFF3FF", 6, 4)
        for x, y in ((-0.38, 0.2), (0.4, -0.14), (0.18, 0.38)):
            m.ball((x, y, 0.07), (0.13, 0.1, 0.07), "8A7A68", 7, 4, wobble=0.1)
        for i in range(4):
            a = tau * i / 4 + 0.9
            top = radial(a) * 0.24 + UP * 0.5
            m.tube([(0, 0, 0.12), top], 0.016, LEAF, 5)
            m.ball(top, 0.045, "E8A8C8", 7, 5)
    elif kind == "resin":
        for i in range(6):
            y = -0.22 + 0.09 * i
            m.tube([(-0.4, y, 0.13), (0.38, y + 0.03 * sin(i * 2), 0.13)], 0.014, "4E3018", 4)
        for x, y in ((-0.28, -0.18), (0.3, 0.2), (0.05, 0.02)):
            m.tube([(x, y, 0.3), (x + 0.03, y - 0.04, 0.14)], [0.035, 0.018], "E8A13C", 6)
            m.ball((x + 0.04, y - 0.05, 0.13), 0.04, "F4B95C", 7, 4)
        for i in range(5):
            a = tau * i / 5
            m.ball(radial(a) * 0.42 + UP * 0.1, (0.11, 0.05, 0.03), tint(LEAF, 0.8), 7, 4, tilt=0.4)
    elif kind == "coir":
        for i in range(10):
            a = tau * i / 10 + 0.2
            x, y = 0.1 * cos(a), 0.1 * sin(a)
            m.tube([(x, y, 0.05), (x * 2.2, y * 2.2, 0.42), (x * 1.4, y * 1.4, 0.86)],
                   [0.028, 0.032, 0.01], tint("8A5F30", 0.9 + 0.03 * i), 5)
        for s in (-1, 1):
            m.ball((s * 0.34, 0.18 * s, 0.1), (0.2, 0.14, 0.09), "6B4429", 8, 5, wobble=0.08)
            m.tube([(s * 0.2, -0.25, 0.34), (s * 0.48, -0.42, 0.16), (s * 0.55, -0.5, 0.03)],
                   0.018, HEMP, 4)
        bind(m, 0, 0, 0.42, 0.15, ROPE)
    elif kind == "charcoal":
        for i in range(9):
            a = tau * i / 9 + 0.2
            m.ball(radial(a) * (0.12 + 0.05 * (i % 3)) + UP * 0.2, 0.045,
                   ["FF7A2E", "FFB03C", "C94E1E"][i % 3], 7, 5)
        for i in range(6):
            a = tau * i / 6
            m.ball(radial(a) * 0.42 + UP * 0.06, (0.16, 0.12, 0.04), "B8AEA0", 8, 4, wobble=0.1)
            m.tube([radial(a) * 0.3 + UP * 0.24, radial(a + 0.7) * 0.22 + UP * 0.27],
                   0.012, "555555", 4)
    elif kind in ("driedFish", "smokedFish"):
        dark = "5C3A22" if kind == "smokedFish" else "8A5A30"
        for s in (-1, 1):
            for k in range(5):
                x = -0.16 + 0.1 * k
                m.tube([(x, s * 0.095, 0.34), (x + 0.04, s * 0.095, 0.46), (x, s * 0.095, 0.58)],
                       0.01, tint(dark, 1.25), 4)
            m.patch([(0.05, s * 0.06, 0.66), (0.24, s * 0.06, 0.62), (0.14, s * 0.06, 0.78)], dark)
            for k in range(6):
                m.ball((-0.2 + 0.08 * k, s * 0.1, 0.4 + 0.04 * (k % 2)), 0.016, "FFF6E0", 5, 3)
        m.ball((-0.44, 0, 0.98), 0.035, DARK, 6, 4)
        m.tube([(-0.44, 0, 0.95), (-0.3, 0.12, 1.08)], 0.014, ROPE, 4)
    elif kind == "herbTea":
        for z, r in ((0.18, 0.315), (0.34, 0.345), (0.46, 0.335)):
            ring(m, 0, 0, z, r, "8A4E2A", 0.018)
        for i in range(8):
            a = tau * i / 8
            m.ball(radial(a) * 0.33 + UP * 0.27, 0.028, "E8C88A", 6, 4)
        m.tube([(0.42, -0.3, 0.06), (0.62, -0.48, 0.06)], 0.025, WOOD, 6)
        m.ball((0.66, -0.52, 0.06), (0.09, 0.06, 0.025), DECK, 8, 4)
        for i in range(5):
            a = tau * i / 5
            m.ball(radial(a) * 0.36 + UP * 0.07, (0.08, 0.04, 0.02), LEAF, 7, 4, tilt=0.3)
    elif kind == "rainwater":
        for z, r in ((0.16, 0.42), (0.34, 0.455)):
            ring(m, 0, 0, z, r, "6B4E22", 0.02)
        for i in range(7):
            a = tau * i / 7
            m.tube([radial(a) * 0.3 + UP * 0.08, radial(a) * 0.45 + UP * 0.42], 0.012, "75582A", 4)
            m.ball(radial(a) * 0.2 + UP * 0.5, 0.02, "DFF3FF", 6, 4)
        for k in range(3):
            x = -0.08 + 0.08 * k
            m.tube([(x, -0.38, 0.52), (x * 1.6, -0.7, 0.79)], 0.01, tint(LEAF, 0.7), 4)
        m.tube([(0, -0.68, 0.76), (0, -0.6, 0.55), (0, -0.42, 0.5)], 0.014, WATER, 5)
    elif kind == "preservedFruit":
        for i in range(6):
            x = -0.42 + 0.17 * i
            z = 0.68 - 0.1 * (1 - (x / 0.55) ** 2)
            ring_pts = [(x + 0.11 * cos(tau * j / 10), -0.035, z - 0.24 + 0.11 * sin(tau * j / 10))
                        for j in range(11)]
            m.tube(ring_pts, 0.014, "A85A28", 4)
            for j in range(4):
                a = tau * j / 4 + i
                m.ball((x + 0.045 * cos(a), -0.05, z - 0.24 + 0.045 * sin(a)), 0.016, "7A4E22", 5, 3)
        for i in range(4):
            m.tube([(-0.3 + 0.18 * i, -0.28, 0.1), (-0.3 + 0.18 * i, -0.22, 0.1)], 0.09,
                   ["E8A13C", "C95F2E"][i % 2], 10)
        for s in (-1, 1):
            bind(m, s * 0.55, 0, 0.6, 0.055)
    elif kind == "collector":
        for s in (-1, 1):
            for k in range(5):
                x = -0.52 + 0.26 * k
                m.tube([(x, s * 0.46, 1.5), (x * 0.25, s * 0.12, 1.16)], 0.012, HEMP, 4)
            m.patch([(s * 0.3, -0.3, 1.38), (s * 0.55, -0.42, 1.46),
                     (s * 0.42, -0.18, 1.28), (s * 0.2, -0.14, 1.26)], "B88351")
        m.tube([(0, 0, 1.1), (0, 0, 0.96)], 0.018, WATER, 6)
        ring(m, 0, 0, 0.94, 0.26, "ACEEEB", 0.01)
        m.tube([(0, -0.5, 0.32), (0, -0.68, 0.3), (0, -0.68, 0.18)], 0.035, BRASS, 7)
        m.ball((0, -0.68, 0.36), 0.045, WOOD, 7, 5)
        for i in range(4):
            a = tau * i / 4 + 0.5
            m.ball(radial(a) * 0.3 + UP * 1.3, (0.1, 0.05, 0.025), LEAF, 7, 4, tilt=0.5)
        m.ball((0.55, -0.55, 0.03), (0.34, 0.26, 0.03), WATER, 10, 4)
    elif kind == "dryingRack":
        for s in (-1, 1):
            m.tube([(s * 0.85, -0.5, 0.08), (s * 0.85, 0.1, 1.2)], 0.03, DECK, 6)
            m.tube([(s * 0.85, 0.5, 0.08), (s * 0.85, -0.1, 1.2)], 0.03, DECK, 6)
        for i in range(4):
            x = -0.66 + 0.44 * i
            for s in (-1, 1):
                m.ball((x + 0.07, s * 0.055, 1.0), 0.028, "1F2434", 6, 4)
                for k in range(3):
                    m.tube([(x - 0.08 + 0.07 * k, s * 0.055, 0.8),
                            (x - 0.04 + 0.07 * k, s * 0.055, 1.02)], 0.01, "7A4E22", 4)
            m.tube([(x, 0, 1.18), (x + 0.08, 0.1, 1.3)], 0.012, ROPE, 4)
        for i in range(3):
            x = -0.45 + 0.45 * i
            m.ball((x, 0.3, 0.12), (0.16, 0.12, 0.1), ["E8A13C", "C95F2E", "EBC25A"][i], 9, 6)
    elif kind in ("bigChest", "treasureChest"):
        tr = kind == "treasureChest"
        w, d, h = (1.25, 0.8, 0.72) if tr else (1.45, 0.9, 0.85)
        for i in range(4):
            z = h * (i + 0.5) / 4
            for k in range(3):
                y = -d / 2 - 0.005
                m.tube([(-w * 0.42, y, z - 0.05 + 0.05 * k),
                        (w * 0.42, y, z - 0.04 + 0.05 * k)], 0.008, "7A5A38", 4)
        for sx in (-1, 1):
            for sz in (0.08, h - 0.08):
                m.box((sx * (w / 2 - 0.02), -d / 2 - 0.015, sz), (0.16, 0.03, 0.16), IRON, 0.01)
                m.ball((sx * (w / 2 - 0.02), -d / 2 - 0.04, sz), 0.03, BRASS, 7, 5)
        m.tube([(0, -d / 2 - 0.085, h * 0.74), (0, -d / 2 - 0.085, h * 0.64)], 0.018, DARK, 6)
        if tr:
            for i in range(14):
                a = tau * i / 14
                m.tube([(0.42 * cos(a), 0.26 * sin(a), h + 0.1),
                        (0.42 * cos(a), 0.26 * sin(a), h + 0.14)], 0.055, BRASS, 8)
            m.tube([(0.32, 0.18, h + 0.16), (0.38, 0.22, h + 0.34)], 0.035, BRASS, 8)
            m.ball((0.4, 0.24, h + 0.42), (0.09, 0.09, 0.11), "E8B93C", 9, 6)
            for i, c in enumerate(("C23B4E", "3FA8C9", "4E8F3A", "8A5AC9")):
                m.ball((-0.35 + 0.2 * i, -0.22 + 0.1 * (i % 2), h + 0.18), 0.045, c, 7, 5)
            for x in (-0.4, 0.4):
                m.box((x, d * 0.58, h + 0.34), (0.1, 0.03, 0.66), IRON, 0.01)
        else:
            for k in range(4):
                x = -0.45 + 0.3 * k
                m.tube([(x, -d * 0.42, h + 0.25), (x, d * 0.42, h + 0.25)], 0.01, "7A5A38", 4)
            m.patch([(0.28, -d / 2 - 0.01, 0.3), (0.52, -d / 2 - 0.01, 0.3),
                     (0.52, -d / 2 - 0.01, 0.52), (0.28, -d / 2 - 0.01, 0.52)], "B88351")
    elif kind == "hammock":
        m.ball((-0.55, 0, 0.78), (0.34, 0.3, 0.13), "C95F2E", 10, 6, tilt=0.25)
        for k in range(3):
            m.tube([(-0.72 + 0.16 * k, -0.24, 0.86), (-0.68 + 0.16 * k, 0.24, 0.84)],
                   0.018, LINEN, 4)
        for j in range(9):
            x = -0.64 + 0.16 * j
            z = 0.55 + 0.55 * (x / 1.08) ** 2
            m.patch([(x, -0.4, z), (x + 0.12, -0.4, z + 0.03),
                     (x + 0.12, 0.05, z - 0.08), (x, 0.05, z - 0.1)],
                    ["BD7A43", "8A9A5B", LINEN][j % 3])
        for s in (-1, 1):
            for k in range(5):
                y = -0.24 + 0.12 * k
                m.tube([(s * 1.02, y * 0.4, 1.28), (s * 1.18, y, 1.02)], 0.014, HEMP, 4)
            m.ball((s * 1.05, 0.3, 0.06), (0.18, 0.14, 0.08), "8A7A68", 7, 4, wobble=0.08)
    elif kind == "fishTrap":
        for i in range(16):
            a = tau * i / 16 + 0.15
            m.tube([(-0.6, 0.28 * cos(a), 0.48 + 0.28 * sin(a)),
                    (0.1, 0.47 * cos(a), 0.48 + 0.47 * sin(a)),
                    (0.7, 0.32 * cos(a), 0.48 + 0.32 * sin(a))], 0.014,
                   tint("8A9A5B", 0.85 + 0.03 * (i % 4)), 4)
        m.ball((-0.2, 0, 0.4), (0.2, 0.07, 0.09), "A8C4CE", 10, 6)
        m.ball((-0.05, 0.06, 0.44), 0.03, "1F2434", 6, 4)
        m.patch([(-0.42, 0, 0.4), (-0.58, 0, 0.52), (-0.58, 0, 0.28)], "5F7F8A")
        for i in range(5):
            m.ball((0.25 + 0.08 * i, -0.15 + 0.07 * i, 0.3), 0.045, "E8C88A", 7, 5)
        for x, y in ((-0.8, 0.45), (0.85, -0.4), (0.2, 0.55)):
            m.ball((x, y, 0.07), (0.17, 0.13, 0.09), "8A7A68", 7, 4, wobble=0.09)
        ring(m, -1.22, -0.47, 0.14, 0.13, DARK, 0.018, 12)
    elif kind == "lantern":
        for i in range(8):
            a = tau * i / 8
            m.tube([(0.3 * cos(a), 0.3 * sin(a), 0.2), (0.28 * cos(a), 0.28 * sin(a), 0.82)],
                   0.014, "C98A4B", 4)
        m.ball((0, 0, 0.42), (0.07, 0.07, 0.13), "FFF0B8", 8, 6)
        m.tube([(0.34, 0, 0.2), (0.46, 0, 0.2)], 0.035, BRASS, 8)
        m.ball((0.5, 0, 0.2), 0.055, WOOD, 8, 5)
        m.tube([(-0.2, -0.26, 0.14), (-0.28, -0.4, 0.05)], 0.025, IRON, 6)
        for k in range(4):
            ring(m, -0.3 - 0.02 * k, -0.44, 0.05 + 0.01 * k, 0.055, IRON, 0.012, 10)
        for i in range(6):
            a = tau * i / 6
            m.ball(radial(a) * 0.3 + UP * 0.95, 0.025, "3A3A3A", 6, 4)
    elif kind == "repairKit":
        m.ball((-0.55, -0.35, 0.12), 0.13, HEMP, 9, 6, wobble=0.06)
        for k in range(4):
            ring(m, -0.55, -0.35, 0.08 + 0.035 * k, 0.12, tint(HEMP, 0.85), 0.012, 12)
        m.tube([(-0.45, -0.3, 0.16), (-0.15, -0.42, 0.1), (0.2, -0.35, 0.14)], 0.012, LINEN, 4)
        m.tube([(0.25, 0.42, 0.1), (0.55, 0.55, 0.08)], [0.02, 0.006], STEEL, 6)
        m.ball((0.22, 0.4, 0.1), 0.035, BRASS, 7, 5)
        for i, c in enumerate(("B88351", "8A9A5B", "C95F2E")):
            x = -0.35 + 0.3 * i
            m.patch([(x, -0.48, 0.06), (x + 0.2, -0.48, 0.06),
                     (x + 0.2, -0.3, 0.09), (x, -0.3, 0.09)], c)
        for k in range(6):
            m.tube([(-0.4 + 0.13 * k, 0.34, 0.14), (-0.36 + 0.13 * k, 0.44, 0.14)],
                   0.01, LINEN, 4)
    elif kind == "waterskin":
        m.tube([(0, 0, 0.74), (0.05, -0.1, 0.86)], 0.045, "6B4429", 8)
        m.ball((0.06, -0.11, 0.88), 0.055, WOOD, 8, 5)
        for k in range(4):
            ring(m, 0.14 + 0.05 * k, -0.16 - 0.03 * k, 0.8 - 0.09 * k, 0.04, BRASS, 0.01, 10)
        m.patch([(-0.2, -0.27, 0.22), (0.05, -0.3, 0.22), (0.05, -0.28, 0.45),
                 (-0.2, -0.25, 0.45)], "B88351")
        for k in range(5):
            m.tube([(-0.18 + 0.05 * k, -0.31, 0.25), (-0.16 + 0.05 * k, -0.31, 0.42)],
                   0.01, LINEN, 4)
        m.tube([(-0.3, 0.1, 0.55), (-0.55, -0.2, 0.3), (-0.4, -0.45, 0.05)], 0.028, DARK, 6)
        for i in range(5):
            a = tau * i / 5
            m.ball(radial(a) * 0.3 + UP * 0.12, 0.025, "DFF3FF", 6, 4)
    elif kind == "shelter":
        for s in (-1, 1):
            for j in range(12):
                y = -0.88 + 0.16 * j
                m.tube([(s * 0.15, y, 1.82), (s * 1.18, y + 0.03 * sin(j), 1.0)],
                       0.016, tint("A87F35", 0.85 + 0.03 * (j % 4)), 4)
            for k in range(6):
                z = 0.2 + 0.16 * k
                m.tube([(s * 0.93, -0.18, z), (s * 0.93, 0.74, z)], 0.012, HEMP, 4)
        m.patch([(-0.55, -0.82, 0.05), (-0.05, -0.82, 0.05),
                 (-0.12, -0.84, 1.05), (-0.5, -0.84, 1.15)], tint(LINEN, 0.9))
        for k in range(5):
            m.tube([(-0.5 + 0.1 * k, -0.85, 0.15), (-0.48 + 0.1 * k, -0.85, 1.0)],
                   0.01, HEMP, 4)
        m.box((0.62, 0.45, 0.22), (0.42, 0.42, 0.42), DECK, 0.03)
        m.box((0.62, 0.45, 0.45), (0.46, 0.46, 0.06), WOOD, 0.02)
        m.tube([(-0.7, -0.55, 0.3), (-0.7, -0.55, 0.62)], 0.03, IRON, 6)
        m.ball((-0.7, -0.55, 0.72), (0.09, 0.09, 0.13), "FFD98A", 8, 6)
        for k in range(5):
            m.tube([(-0.65 + 0.3 * k, -0.55, 0.15), (-0.65 + 0.3 * k, 0.65, 0.15)],
                   0.02, ["BD7A43", "8A9A5B"][k % 2], 4)
    elif kind == "sailRaft":
        for i in range(7):
            x = -0.96 + 0.32 * i
            for y in (-1.06, 1.06):
                ring_pts = [(x + 0.14 * cos(tau * j / 10), y, 0.14 + 0.14 * sin(tau * j / 10))
                            for j in range(11)]
                m.tube(ring_pts, 0.014, "C8A15C", 4)
            m.tube([(x - 0.1, -0.9, 0.29), (x + 0.08, 0.9, 0.29)], 0.01, "5C4028", 4)
        m.box((-0.62, -0.62, 0.48), (0.44, 0.44, 0.44), DECK, 0.03)
        m.loft([(-0.05, -0.72, z, r, r) for z, r in [(0.3, 0.2), (0.55, 0.26), (0.78, 0.21)]],
               WOOD, 12, 0.1)
        for z, r in ((0.38, 0.23), (0.7, 0.24)):
            ring(m, -0.05, -0.72, z, r, IRON, 0.025, 12)
        m.patch([(0, 0.64, 3.02), (0.42, 0.64, 2.9), (0, 0.64, 2.76)], "C23B4E")
        for k in range(6):
            x = -0.7 + 0.28 * k
            m.tube([(x, 0.98, 1.45), (x + 0.1, 1.0, 1.7)], 0.012, HEMP, 4)
        m.patch([(-0.75, 0.92, 2.2), (-0.35, 1.0, 2.25), (-0.38, 0.98, 2.55),
                 (-0.72, 0.9, 2.5)], "B88351")
        for s in (-1, 1):
            m.tube([(0, 0.64, 2.95), (s * 1.0, -0.95, 0.35)], 0.016, ROPE, 5)
            m.tube([(s * 1.04, 0.64, 1.3), (s * 1.05, -0.85, 0.35)], 0.016, ROPE, 5)
        for i in range(8):
            a = tau * i / 8
            m.ball(radial(a) * 1.05 + UP * 0.05, (0.16, 0.1, 0.04), "5F8A4E", 7, 4, wobble=0.08)
    elif kind == "navKit":
        pts = [(-0.35, -0.18, 0.09), (-0.15, 0.05, 0.09), (0.05, -0.02, 0.09),
               (0.28, 0.16, 0.09), (0.4, 0.05, 0.09)]
        m.tube(pts, 0.014, "8A5A30", 5)
        for x, y, _z in pts[::2]:
            m.ball((x, y, 0.1), 0.03, "C23B4E", 7, 5)
        for i in range(8):
            a = tau * i / 8
            m.tube([(-0.185 + 0.1 * cos(a), -0.133 + 0.1 * sin(a), 0.195),
                    (-0.185 + 0.15 * cos(a), -0.133 + 0.15 * sin(a), 0.195)], 0.01, DARK, 4)
        m.tube([(0.05, -0.28, 0.1), (0.22, -0.42, 0.1)], 0.018, BRASS, 6)
        m.tube([(0.05, -0.28, 0.1), (-0.08, -0.44, 0.1)], 0.018, BRASS, 6)
        ring(m, 0.38, 0.28, 0.1, 0.11, BRASS, 0.02, 14)
        m.ball((0.38, 0.28, 0.1), (0.1, 0.1, 0.015), "DFF3FF", 12, 4)
        m.tube([(0.46, 0.36, 0.1), (0.6, 0.48, 0.1)], 0.025, WOOD, 6)
        for i in range(4):
            m.tube([(-0.42 + 0.06 * i, 0.3, 0.1), (-0.42 + 0.06 * i, 0.3, 0.13)], 0.028, BRASS, 8)
    elif kind == "signalPart":
        for i in range(10):
            a = tau * i / 10
            m.tube([(0.3 * cos(a), -0.16, 0.78 + 0.3 * sin(a)),
                    (0.12 * cos(a), -0.2, 0.78 + 0.12 * sin(a))], 0.014, BRASS, 4)
            m.ball((0.3 * cos(a), -0.18, 0.78 + 0.3 * sin(a)), 0.028, IRON, 6, 4)
        m.tube([(0.45, 0.1, 0.35), (0.62, 0.1, 0.35), (0.62, 0.1, 0.55)], 0.03, IRON, 7)
        m.ball((0.62, 0.1, 0.6), 0.05, WOOD, 8, 5)
        ring(m, 0.45, 0.1, 0.35, 0.11, BRASS, 0.025, 12)
        for k in range(8):
            a = tau * k / 8
            m.box((0.45 + 0.13 * cos(a), 0.1, 0.35 + 0.13 * sin(a)), (0.05, 0.04, 0.05), BRASS, 0.01)
        m.loft([( -0.5, 0.25, z, r, r) for z, r in [(0.02, 0.12), (0.2, 0.16), (0.34, 0.1)]],
               "74412B", 12)
        m.tube([(-0.5, 0.25, 0.34), (-0.42, 0.18, 0.46)], 0.025, BRASS, 6)
        for s in (-1, 1):
            m.tube([(s * 0.42, 0, 0.02), (s * 0.62, -0.3, 0.02)], 0.04, WOOD, 6)
    elif kind == "expeditionPack":
        for s in (-1, 1):
            m.tube([(s * 0.34, 0.24, 0.05), (s * 0.34, 0.24, 0.95)], 0.04, WOOD, 7)
            m.ball((s * 0.34, 0.24, 0.98), 0.05, DARK, 7, 5)
        m.tube([(0.48, 0.15, 0.25), (0.48, 0.15, 0.85)], 0.09, LINEN, 10)
        for z in (0.35, 0.75):
            ring(m, 0.48, 0.15, z, 0.095, DARK, 0.02, 12)
        m.tube([(-0.48, 0.1, 0.55), (-0.56, 0.1, 0.55)], 0.07, BRASS, 9)
        m.ball((-0.58, 0.1, 0.55), 0.045, "ACEEEB", 8, 5)
        for k in range(3):
            ring(m, 0, -0.3, 0.62 + 0.05 * k, 0.16 - 0.02 * k, ROPE, 0.022, 14)
        m.patch([(-0.3, -0.21, 0.12), (-0.05, -0.21, 0.12), (-0.05, -0.21, 0.32),
                 (-0.3, -0.21, 0.32)], "8A9A5B")
        for k in range(5):
            m.tube([(-0.28 + 0.05 * k, -0.22, 0.15), (-0.26 + 0.05 * k, -0.22, 0.29)],
                   0.01, LINEN, 4)
        m.tube([(0.25, -0.25, 0.85), (0.45, -0.4, 0.6), (0.4, -0.5, 0.35)], 0.02, ROPE, 5)
    elif kind == "lens":
        for z in (0.32, 0.52, 0.72):
            ring(m, 0, 0, z, 0.405, tint(BRASS, 0.9), 0.016, 18)
        for i in range(16):
            a = tau * i / 16
            x, y = 0.4 * cos(a), 0.4 * sin(a)
            m.tube([(x, y, 0.24), (x, y, 0.88)], 0.016, BRASS, 5)
            if i % 2 == 0:
                m.ball((x, y, 0.2), 0.032, IRON, 6, 4)
                m.ball((x, y, 0.92), 0.032, IRON, 6, 4)
        for i in range(6):
            a = tau * i / 6 + 0.3
            m.ball(radial(a) * 0.52 + UP * 0.07, (0.16, 0.12, 0.09), "8A7A68", 7, 4, wobble=0.09)
        m.tube([(-0.42, 0, 1.0), (-0.5, 0, 1.24), (0, 0, 1.36), (0.5, 0, 1.24), (0.42, 0, 1.0)],
               0.03, IRON, 7)
        m.ball((0, 0, 0.56), (0.1, 0.1, 0.16), "FFF0B8", 9, 6)


def expedition(kind):
    m = Shape(41)
    if kind == "herb":
        herb(m)
    elif kind == "resin":
        resin(m)
    elif kind == "coir":
        coir(m)
    elif kind == "charcoal":
        charcoal(m)
    elif kind == "driedFish":
        hanging_fish(m, "C98A4B", "8A5A30")
    elif kind == "smokedFish":
        hanging_fish(m, "8A5A38", "5C3A22")
    elif kind == "herbTea":
        herb_tea(m)
    elif kind == "rainwater":
        rainwater(m)
    elif kind == "preservedFruit":
        preserved_fruit(m)
    elif kind == "collector":
        collector(m)
    elif kind == "dryingRack":
        drying_rack(m)
    elif kind == "bigChest":
        chest(m)
    elif kind == "treasureChest":
        chest(m, treasure=True)
    elif kind == "hammock":
        hammock(m)
    elif kind == "fishTrap":
        fish_trap(m)
    elif kind == "lantern":
        lantern(m)
    elif kind == "repairKit":
        repair_kit(m)
    elif kind == "waterskin":
        pouch(m, 0, 0, 0, 0.333, "995832")
        m.tube([(0, 0, 0.608), (0, 0, 0.758)], 0.085, WOOD)
    elif kind == "shelter":
        shelter(m)
    elif kind == "sailRaft":
        sail_raft(m)
    elif kind == "navKit":
        nav_kit(m)
    elif kind == "signalPart":
        signal_part(m)
    elif kind == "expeditionPack":
        expedition_pack(m)
    elif kind == "lens":
        lens(m)
    else:
        raise ValueError(kind)
    detail2(m, kind)
    return m
