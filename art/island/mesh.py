"""Small faceted mesh primitives. Coordinates are metres, Z up, characters face -Y."""

from math import cos, sin, tau, pi
from random import Random

import bpy
from mathutils import Vector, Matrix

UP = Vector((0, 0, 1))
X = Vector((1, 0, 0))
Y = Vector((0, 1, 0))


def rgb(color):
    if isinstance(color, str):
        return tuple(v / 255 for v in bytes.fromhex(color))
    return color


def tint(color, factor):
    return tuple(min(1, v * factor) for v in rgb(color))


def material():
    name = "Pigment"
    if name in bpy.data.materials:
        return bpy.data.materials[name]
    mat = bpy.data.materials.new(name)
    mat.use_nodes = True
    nodes = mat.node_tree.nodes
    shader = nodes.get("Principled BSDF")
    shader.inputs["Roughness"].default_value = 0.83
    shader.inputs["Specular IOR Level"].default_value = 0.16
    paint = nodes.new("ShaderNodeVertexColor")
    paint.layer_name = "Pigment"
    paint.location = (-460, 270)
    mat.node_tree.links.new(paint.outputs["Color"], shader.inputs["Base Color"])
    return mat


class Shape:
    def __init__(self, seed=3):
        self.vertices = []
        self.faces = []
        self.colors = []
        self.rng = Random(seed)
        self.weights = {}
        self.bone = None

    def points(self, points):
        first = len(self.vertices)
        self.vertices.extend(points)
        indices = list(range(first, len(self.vertices)))
        if self.bone:
            self.weights.setdefault(self.bone, []).extend(indices)
        return indices

    def face(self, indices, color, variation=0):
        self.faces.append(indices)
        self.colors.append(tint(color, self.rng.uniform(1 - variation, 1 + variation)))

    def patch(self, points, color):
        self.face(self.points(points), color)

    def skin(self, rings, color, variation=0.035, caps=True):
        if caps:
            self.face(rings[0][::-1], color[0] if isinstance(color, list) else color)
        for row, (lower, upper) in enumerate(zip(rings, rings[1:])):
            paint = color[row] if isinstance(color, list) else color
            for i in range(len(lower)):
                self.face([lower[i - 1], lower[i], upper[i], upper[i - 1]], paint, variation)
        if caps:
            self.face(rings[-1], color[-1] if isinstance(color, list) else color)

    def loft(self, sections, color, n=12, variation=0.03):
        n = min(n, 10)  # size budget: cap radial segments
        """Elliptical cross sections, ordered from bottom to top."""
        rings = [
            self.points((x + w * cos(tau * i / n), y + d * sin(tau * i / n), z) for i in range(n))
            for x, y, z, w, d in sections
        ]
        self.skin(rings, color, variation)

    def ball(self, center, size, color, n=9, layers=6, tilt=0, wobble=0):
        n, layers = min(n, 8), min(layers, 4)  # size budget
        if isinstance(size, (int, float)):
            size = (size, size, size)
        rot = Matrix.Rotation(tilt, 3, 'Y')
        rings = []
        for j in range(1, layers):
            phi = pi * (j / layers - 0.5)
            ring = []
            for i in range(n):
                theta = tau * (i + 0.5 * (j % 2)) / n
                point = Vector(
                    (size[0] * cos(phi) * cos(theta), size[1] * cos(phi) * sin(theta), size[2] * sin(phi))
                )
                ring.append(Vector(center) + rot @ point * (1 + self.rng.uniform(-wobble, wobble)))
            rings.append(self.points(ring))
        self.skin(rings, color, 0.055, caps=False)
        for end, ring in [(-1, rings[0][::-1]), (1, rings[-1])]:
            tip = self.points([Vector(center) + rot @ Vector((0, 0, end * size[2]))])[0]
            for i in range(n):
                self.face([ring[i - 1], ring[i], tip], color, 0.04)

    def tube(self, path, radii, color, n=8, variation=0.025):
        n = min(n, 6)  # size budget
        path = list(map(Vector, path))
        rings = []
        basis = None
        for j, p in enumerate(path):
            direction = (path[min(len(path) - 1, j + 1)] - path[max(0, j - 1)]).normalized()
            if basis is None or abs(basis.dot(direction)) > 0.99:
                basis = UP if abs(direction.z) < 0.95 else X
            side = direction.cross(basis).normalized()
            basis = side.cross(direction)
            r = radii[j] if isinstance(radii, (list, tuple)) else radii
            rings.append(
                self.points(p + r * (cos(tau * i / n) * basis + sin(tau * i / n) * side) for i in range(n))
            )
        self.skin(rings, color, variation)

    def box(self, center, dimensions, color, bevel=0.01, angle=0):
        x, y, z = center
        w, d, h = [v / 2 for v in dimensions]
        b = min(bevel, w * 0.8, d * 0.8, h * 0.8)
        rings = []
        for dz, inset in ((-h, b * 0.65), (-h + b, 0), (h - b, 0), (h, b * 0.65)):
            u, v = w - inset, d - inset
            a = b - inset
            outline = [
                (-u + a, -v),
                (u - a, -v),
                (u, -v + a),
                (u, v - a),
                (u - a, v),
                (-u + a, v),
                (-u, v - a),
                (-u, -v + a),
            ]
            rings.append(
                self.points(
                    (x + px * cos(angle) - py * sin(angle), y + py * cos(angle) + px * sin(angle), z + dz)
                    for px, py in outline
                )
            )
        self.skin(rings, color)

    def object(self, name, collection):
        mesh = bpy.data.meshes.new(name)
        mesh.from_pydata(self.vertices, [], self.faces)
        mesh.materials.append(material())
        paint = mesh.color_attributes.new(name="Pigment", type='BYTE_COLOR', domain='CORNER')
        for face, color in zip(mesh.polygons, self.colors):
            for i in face.loop_indices:
                paint.data[i].color_srgb = (*color, 1)
        for face in mesh.polygons:
            face.use_smooth = True
        mesh.set_sharp_from_angle(angle=.87)
        mesh.update()
        obj = bpy.data.objects.new(name, mesh)
        collection.objects.link(obj)
        for name, vertices in self.weights.items():
            obj.vertex_groups.new(name=name).add(vertices, 1, 'REPLACE')
        return obj
