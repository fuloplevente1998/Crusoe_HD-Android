"""An original stylised castaway. Rigid skin segments meet under the cuffs."""

from math import sin, cos, tau, radians
import bpy
from mesh import Shape, tint

SKIN = 'C97643'
HAIR = '442435'
DARK = '251D2C'
RUST = 'BA3022'
RED = 'EB4930'
LINEN = 'FFF2C8'
LEATHER = '83412B'
BOOT = '502D2A'
BRASS = 'F5B640'
CLOTH = '315577'


def portrait():
    m = Shape()
    m.bone = 'Head'
    m.ball((0, -0.02, 1.99), (0.311, 0.276, 0.356), SKIN, 18, 12)
    m.ball((0, -0.048, 1.849), (0.287, 0.261, 0.24), HAIR, 16, 10)
    for s in (-1, 1):
        m.ball((s * 0.19, -0.19, 1.94), (0.093, 0.063, 0.078), SKIN, 12)
        m.ball((s * 0.3, -0.012, 1.978), (0.061, 0.054, 0.093), SKIN)
        m.ball((s * 0.32, -0.05, 1.98), (0.029, 0.018, 0.048), '9F4731')
        m.ball((s * 0.113, -0.272, 2.013), (0.066, 0.023, 0.052), 'FFECCC', 12, 8)
        m.ball((s * 0.109, -0.292, 2.009), (0.032, 0.013, 0.046), DARK, 12, 8)
        m.ball((s * 0.109 - 0.009, -0.304, 2.024), 0.009, 'FFFFFF', 7, 4)
        m.tube(
            [(s * 0.042, -0.279, 2.073), (s * 0.129, -0.267, 2.099), (s * 0.207, -0.222, 2.089)],
            [0.017, 0.025, 0.006],
            HAIR,
        )
        m.tube(
            [(s * 0.261, -0.13, 2.16), (s * 0.273, -0.13, 2.014), (s * 0.233, -0.169, 1.899)],
            [0.066, 0.049, 0.048],
            HAIR,
        )
        m.ball((s * 0.063, -0.308, 1.873), (0.108, 0.04, 0.043), '542933', 10, 6, s * 0.24)
        for i in range(3):
            m.ball(
                (s * (0.048 + i * 0.064), -0.21 + i * 0.023, 1.706 + i * 0.047),
                (0.066, 0.064, 0.077),
                tint(HAIR, 1 + i * 0.09),
                8,
                5,
                s * 0.25,
            )
    m.ball((0, -0.299, 1.94), (0.059, 0.062, 0.047), 'DE8353', 10, 6)
    m.tube(
        [(-0.076, -0.304, 1.835), (0.007, -0.311, 1.82), (0.072, -0.304, 1.841)],
        [0.004, 0.013, 0.004],
        'FFF1CE',
    )
    m.ball((0, 0.027, 2.208), (0.345, 0.317, 0.259), HAIR, 16, 9)
    m.ball((0, 0.148, 2.029), (0.309, 0.237, 0.282), HAIR, 14, 9)
    for i in range(9):
        a = i * 0.363 + 0.13
        m.ball(
            (0.262 * cos(a), 0.298 * sin(a), 1.94 + 0.06 * cos(3 * a)),
            (0.086, 0.08, 0.134),
            tint(HAIR, 1.14 + 0.09 * cos(i)),
            8,
            5,
        )
    for i in range(13):
        a = i * tau / 13
        m.ball(
            (0.25 * cos(a), 0.22 * sin(a), 2.331 + 0.022 * sin(5 * a)),
            (0.109, 0.116, 0.127),
            tint(HAIR, 1.06 + 0.18 * cos(3 * a)),
            9,
            6,
            0.25 * cos(a),
        )
    for x, z in [(-0.185, 2.431), (-0.035, 2.484), (0.105, 2.453)]:
        m.ball((x, -0.082, z), (0.12, 0.143, 0.097), '563039', 9, 5, -0.43)
    return m


def headscarf():
    m = Shape()
    m.bone = 'Head'
    m.loft(
        [
            (0, 0, 2.128, 0.33, 0.303),
            (0, 0, 2.166, 0.35, 0.317),
            (0, 0.005, 2.241, 0.347, 0.315),
            (0, 0.008, 2.265, 0.331, 0.312),
        ],
        [RUST, RED, 'F36B38'],
        20,
    )
    m.ball((-0.34, 0.028, 2.176), (0.087, 0.09, 0.067), RUST)
    for i in range(2):
        m.tube(
            [
                (-0.356, 0.03, 2.18),
                (-0.45, 0.095, 2.125 + i * 0.069),
                (-0.54, 0.088, 1.967 + i * 0.165),
                (-0.543 - i * 0.161, 0.123, 1.835 + i * 0.268),
            ],
            [0.042, 0.051, 0.041, 0.002],
            [RED, RUST][i],
            5,
        )
    m.ball((0.32, -0.047, 1.907), (0.025, 0.025, 0.043), BRASS)
    return m


def shirt():
    m = Shape()
    m.bone = 'Chest'
    m.loft(
        [
            (0, 0, 0.922, 0.251, 0.169),
            (0, 0, 1.024, 0.22, 0.165),
            (0, 0, 1.148, 0.244, 0.178),
            (0, 0, 1.412, 0.327, 0.211),
            (0, 0, 1.554, 0.305, 0.178),
            (0, 0, 1.606, 0.156, 0.143),
        ],
        ['D6BB8B', LINEN, 'F9E6B9', LINEN, LINEN],
    )
    m.tube([(0, 0, 1.54), (0, 0, 1.8)], [0.132, 0.119], SKIN)
    m.patch([(-0.124, -0.18, 1.56), (0, -0.213, 1.352), (0.117, -0.18, 1.56)], SKIN)
    for s, suffix in [(-1, '.L'), (1, '.R')]:
        m.tube(
            [(s * 0.099, -0.145, 1.599), (s * 0.162, -0.188, 1.539), (s * 0.096, -0.202, 1.428)],
            [0.061, 0.053, 0.005],
            'FFF3D1',
            5,
        )
        m.tube(
            [
                (s * 0.224, 0.09, 1.408),
                (s * 0.233, 0.016, 1.562),
                (s * 0.223, -0.127, 1.545),
                (s * 0.194, -0.19, 1.37),
                (s * 0.164, -0.145, 1.058),
            ],
            0.035,
            LEATHER,
            6,
        )
        m.box((s * 0.194, -0.213, 1.356), (0.075, 0.029, 0.085), BRASS)
        m.box((s * 0.194, -0.231, 1.356), (0.047, 0.01, 0.054), BOOT)
        m.bone = 'Arm' + suffix
        m.ball((s * 0.314, 0.008, 1.451), (0.139, 0.15, 0.142), LINEN)
        m.tube(
            [(s * 0.329, 0, 1.47), (s * 0.381, 0, 1.322), (s * 0.417, -0.028, 1.219)],
            [0.133, 0.123, 0.119],
            LINEN,
            10,
        )
        m.tube(
            [(s * 0.397, -0.018, 1.274), (s * 0.421, -0.024, 1.209), (s * 0.421, -0.029, 1.18)],
            [0.138, 0.129, 0.117],
            ['DBBC89', 'FFF4D8'],
            10,
        )
        m.bone = 'Chest'
    m.tube([(0, -0.196, 1.427), (0, -0.211, 1.267)], 0.009, LEATHER)
    m.ball((0, -0.222, 1.281), (0.042, 0.014, 0.049), BRASS)
    m.ball((0, -0.237, 1.281), (0.027, 0.01, 0.031), '159F9C')
    return m


def body():
    m = Shape()
    m.bone = 'Hips'
    m.ball((0, 0, 0.913), (0.237, 0.164, 0.18), CLOTH, 12)
    m.loft([(0, 0, 0.915, 0.255, 0.181), (0, 0, 1.0, 0.253, 0.188), (0, 0, 1.05, 0.25, 0.184)], [RUST, RED], 14)
    m.loft([(0, 0, 0.945, 0.263, 0.194), (0, 0, 1.013, 0.259, 0.198)], BOOT, 14)
    m.box((0, -0.196, 0.983), (0.133, 0.025, 0.098), BRASS)
    m.box((0, -0.212, 0.983), (0.093, 0.01, 0.059), LEATHER)
    m.box((0.238, -0.104, 0.914), (0.132, 0.12, 0.17), LEATHER, 0.023)
    m.box((0.239, -0.165, 0.952), (0.143, 0.029, 0.091), 'AD5B37')
    m.ball((0.239, -0.183, 0.933), 0.018, BRASS)
    m.tube(
        [(-0.2, -0.12, 0.97), (-0.243, -0.141, 0.829), (-0.24, -0.17, 0.693), (-0.3, -0.17, 0.611)],
        [0.068, 0.057, 0.058, 0.002],
        RED,
        5,
    )
    for s, suffix in [(-1, '.L'), (1, '.R')]:
        m.bone = 'Thigh' + suffix
        m.tube(
            [(s * 0.112, 0, 0.918), (s * 0.141, 0, 0.718), (s * 0.17, -0.017, 0.537)],
            [0.125, 0.143, 0.111],
            CLOTH,
            10,
        )
        m.ball((s * 0.167, -0.016, 0.543), (0.115, 0.108, 0.107), CLOTH)
        m.bone = 'Shin' + suffix
        m.tube(
            [(s * 0.17, -0.017, 0.548), (s * 0.187, 0, 0.443), (s * 0.19, 0, 0.401)],
            [0.112, 0.119, 0.099],
            ['294A65', '4F7894'],
            10,
        )
        m.bone = 'Arm' + suffix
        m.tube([(s * 0.41, -0.016, 1.244), (s * 0.438, -0.04, 1.133)], [0.097, 0.084], SKIN)
        m.bone = 'Forearm' + suffix
        m.ball((s * 0.438, -0.04, 1.133), 0.087, SKIN)
        m.tube(
            [(s * 0.438, -0.04, 1.133), (s * 0.456, -0.066, 1.049), (s * 0.45, -0.099, 0.915)],
            [0.084, 0.087, 0.063],
            SKIN,
        )
        m.tube([(s * 0.453, -0.086, 0.99), (s * 0.449, -0.103, 0.923)], [0.082, 0.074], BOOT)
        m.tube([(s * 0.453, -0.086, 0.988), (s * 0.45, -0.089, 0.976)], 0.084, BRASS)
        m.ball((s * 0.451, -0.129, 0.842), (0.078, 0.088, 0.111), SKIN)
        m.ball((s * 0.402, -0.189, 0.872), (0.042, 0.046, 0.069), SKIN)
    return m


def beach():
    m = Shape()
    m.bone = 'Chest'
    m.loft(
        [
            (0, 0, 0.977, 0.212, 0.154),
            (0, 0, 1.101, 0.216, 0.151),
            (0, 0, 1.344, 0.283, 0.177),
            (0, 0.013, 1.51, 0.324, 0.194),
            (0, 0, 1.562, 0.236, 0.153),
            (0, 0, 1.63, 0.127, 0.106),
        ],
        SKIN,
        14,
    )
    m.tube([(0, 0, 1.534), (0, 0, 1.768)], [0.124, 0.126], SKIN)
    for s, suffix in [(-1, '.L'), (1, '.R')]:
        m.bone = 'Chest'
        m.ball((s * 0.139, -0.132, 1.418), (0.155, 0.081, 0.123), tint(SKIN, 1.025), 12, 8)
        m.tube([(s * 0.126, -0.094, 1.576), (s * 0.039, -0.211, 1.4), (0, -0.214, 1.353)], 0.009, BOOT, 5)
        m.bone = 'Arm' + suffix
        m.ball((s * 0.316, 0, 1.449), (0.148, 0.157, 0.148), SKIN, 12, 8)
        m.tube(
            [(s * 0.328, 0, 1.443), (s * 0.387, -0.013, 1.306), (s * 0.438, -0.04, 1.134)],
            [0.117, 0.124, 0.084],
            SKIN,
            12,
        )
        m.tube([(s * 0.39, -0.012, 1.303), (s * 0.402, -0.014, 1.274)], 0.126, LEATHER, 12)
        m.bone = 'Shin' + suffix
        x = s * 0.19
        m.tube([(x, 0, 0.443), (x, 0, 0.325), (x, 0, 0.116)], [0.089, 0.099, 0.063], SKIN, 11)
        for j in range(8):
            a = tau * j / 8

            def hem(theta, z):
                return (x + 0.118 * cos(theta), 0.117 * sin(theta), z)

            m.patch([hem(a, 0.465), hem(a + 0.39, 0.355 + 0.028 * sin(3 * j)), hem(a + 0.79, 0.465)], CLOTH)
        m.bone = 'Foot' + suffix
        m.ball((x, -0.029, 0.095), (0.094, 0.146, 0.086), SKIN, 11, 7)
        m.ball((x, -0.119, 0.064), (0.107, 0.112, 0.053), SKIN, 11, 6)
        for i in range(5):
            m.ball(
                (x + s * (i - 2) * 0.039, -0.212 + 0.009 * i, 0.047),
                (0.026, 0.05 - i * 0.004, 0.032),
                SKIN,
                7,
                5,
            )
    m.bone = 'Chest'
    m.ball((0, -0.218, 1.337), (0.036, 0.015, 0.045), BRASS)
    m.ball((0, -0.233, 1.337), (0.023, 0.011, 0.029), '16A7A4')
    return m


def boots():
    m = Shape()
    for s, suffix in [(-1, '.L'), (1, '.R')]:
        m.bone = 'Shin' + suffix
        x = s * 0.19
        m.loft(
            [
                (x, 0, 0.118, 0.098, 0.101),
                (x, 0, 0.181, 0.094, 0.1),
                (x, 0, 0.37, 0.118, 0.123),
                (x, 0, 0.421, 0.123, 0.123),
            ],
            LEATHER,
        )
        m.tube([(x, 0, 0.357), (x, 0, 0.431)], [0.143, 0.127], BOOT, 10)
        m.tube([(x, 0, 0.178), (x, 0, 0.214)], 0.114, BOOT, 10)
        m.box((x, -0.116, 0.201), (0.064, 0.013, 0.041), BRASS)
        m.bone = 'Foot' + suffix
        m.box((x, -0.05, 0.041), (0.232, 0.349, 0.08), DARK, 0.032)
        m.box((x, -0.056, 0.099), (0.229, 0.34, 0.125), LEATHER, 0.052)
        m.ball((x, -0.069, 0.14), (0.106, 0.133, 0.071), LEATHER)
    return m


def luggage():
    m = Shape()
    m.bone = 'Chest'
    m.box((0, 0.236, 1.308), (0.47, 0.256, 0.532), BOOT, 0.06)
    m.box((0, 0.328, 1.32), (0.435, 0.131, 0.47), 'B46133', 0.049)
    m.box((0, 0.391, 1.435), (0.462, 0.079, 0.218), 'CD813D', 0.035)
    m.tube([(-0.316, 0.256, 1.59), (0.316, 0.256, 1.59)], 0.094, '768948', 12)
    for s in (-1, 1):
        m.tube([(s * 0.145, 0.256, 1.59), (s * 0.184, 0.256, 1.59)], 0.101, BOOT, 12)
        m.box((s * 0.15, 0.433, 1.351), (0.044, 0.025, 0.311), BOOT)
        m.box((s * 0.15, 0.45, 1.352), (0.069, 0.018, 0.078), BRASS)
        m.box((s * 0.15, 0.465, 1.35), (0.042, 0.008, 0.046), LEATHER)
    m.ball((0.239, 0.29, 1.231), (0.083, 0.068, 0.123), '2A8D8B')
    m.tube([(0.239, 0.29, 1.324), (0.239, 0.29, 1.386)], 0.043, BRASS)
    return m


def character(collection):
    skeleton = bpy.data.armatures.new("Castaway")
    rig = bpy.data.objects.new("Robinson", skeleton)
    collection.objects.link(rig)
    bpy.context.view_layer.objects.active = rig
    rig.select_set(True)
    bpy.ops.object.mode_set(mode='EDIT')

    def joint(name, a, b, parent=None):
        bone = skeleton.edit_bones.new(name)
        bone.head, bone.tail = a, b
        if parent:
            bone.parent = skeleton.edit_bones[parent]
        bone.align_roll((0, 1, 0))

    joint('Hips', (0, 0, 0.886), (0, 0, 1.027))
    joint('Chest', (0, 0, 1.027), (0, 0, 1.627), 'Hips')
    joint('Head', (0, 0, 1.627), (0, 0, 2.37), 'Chest')
    for s, suffix in [(-1, '.L'), (1, '.R')]:
        joint('Thigh' + suffix, (s * 0.117, 0, 0.9), (s * 0.17, -0.017, 0.538), 'Hips')
        joint('Shin' + suffix, (s * 0.17, -0.017, 0.538), (s * 0.19, 0, 0.132), 'Thigh' + suffix)
        joint('Foot' + suffix, (s * 0.19, 0, 0.132), (s * 0.19, -0.2, 0.085), 'Shin' + suffix)
        joint('Arm' + suffix, (s * 0.296, 0, 1.477), (s * 0.438, -0.04, 1.133), 'Chest')
        joint('Forearm' + suffix, (s * 0.438, -0.04, 1.133), (s * 0.454, -0.125, 0.82), 'Arm' + suffix)
    bpy.ops.object.mode_set(mode='OBJECT')
    for name, build in [
        ('Face', portrait),
        ('Bandana', headscarf),
        ('Beach', beach),
        ('Linen', shirt),
        ('Trousers and limbs', body),
        ('Boots', boots),
        ('Rucksack', luggage),
    ]:
        model = build()
        if name in ('Face', 'Bandana'):
            model.vertices = [(x * 0.85, y * 0.85, 1.623 + (z - 1.623) * 0.85) for x, y, z in model.vertices]
        part = model.object(name, collection)
        part.hide_render = name in ('Linen', 'Boots', 'Rucksack')
        part.parent = rig
        part.modifiers.new('Skin', 'ARMATURE').object = rig
    rig.animation_data_create()
    for clip, length in [('Idle', 72), ('Walk', 24)]:
        action = bpy.data.actions.new(clip)
        rig.animation_data.action = action
        for i in range(17):
            phase = i * tau / 16
            frame = 1 + length * i / 16
            stride = sin(phase) if clip == 'Walk' else 0
            lift = 0.04 * stride**2 if clip == 'Walk' else 0.008 * sin(phase)
            for bone in rig.pose.bones:
                bone.rotation_mode = 'XYZ'
                bone.rotation_euler = (0, 0, 0)
                if bone.name == 'Hips':
                    bone.location.y = lift
                    bone.keyframe_insert('location', frame=frame)
                    bone.rotation_euler.y = radians(6 * stride)
                if bone.name == 'Chest':
                    bone.rotation_euler.y = radians(-12 * stride)
                    bone.rotation_euler.x = radians(1.5 * sin(phase))
                if bone.name == 'Head':
                    bone.rotation_euler.y = radians(6 * stride + 5 * cos(phase))
                sign = 1 if bone.name.endswith('.L') else -1
                if bone.name.startswith('Thigh'):
                    bone.rotation_euler.x = radians(29 * stride * sign)
                if bone.name.startswith('Shin'):
                    bone.rotation_euler.x = radians(-32 * max(0, -sign * cos(phase))) if clip == 'Walk' else 0
                if bone.name.startswith('Foot'):
                    bone.rotation_euler.x = -bone.parent.rotation_euler.x * 0.6
                if bone.name.startswith('Arm'):
                    bone.rotation_euler.x = radians(-26 * stride * sign + 3)
                if bone.name.startswith('Forearm'):
                    bone.rotation_euler.x = radians(10 + 9 * abs(stride))
                bone.keyframe_insert('rotation_euler', frame=frame)
        for curve in action.fcurves:
            curve.modifiers.new('CYCLES')
        track = rig.animation_data.nla_tracks.new()
        track.name = clip
        track.strips.new(clip, 1, action)
        track.mute = clip == 'Walk'
        rig.animation_data.action = None
    return rig
