import * as T from 'three';

// Rods, lines, strings and ropes: thin round sticks between two points, set anew
// in every frame. All of them are one draw call.
const MOST = 170;
const up = new T.Vector3(0, 1, 0), way = new T.Vector3(), turn = new T.Quaternion(), size = new T.Vector3(), matrix = new T.Matrix4();

export function strands() {
    const mesh = new T.InstancedMesh(new T.CylinderGeometry(1, 1, 1, 6, 1).translate(0, .5, 0), new T.MeshLambertMaterial({ name: 'strand' }), MOST);
    const colour = new T.Color(), a = new T.Vector3(), b = new T.Vector3();
    mesh.frustumCulled = false;
    mesh.instanceColor = new T.InstancedBufferAttribute(new Float32Array(MOST * 3), 3);
    let used = 0;
    const strand = {
        mesh,
        add(from, to, radius, hex) {
            const length = way.subVectors(to, from).length();
            if (used === MOST || length < 1e-4) return;
            turn.setFromUnitVectors(up, way.divideScalar(length));
            mesh.setMatrixAt(used, matrix.compose(from, turn, size.set(radius, length, radius)));
            mesh.setColorAt(used++, colour.set(hex));
        },
        // Through the points that `path` gives for t from 0 to 1.
        curve(path, steps, radius, hex) {
            path(0, a);
            for (let i = 1; i <= steps; i++) {
                path(i / steps, b);
                strand.add(a, b, typeof radius === 'function' ? radius((i - .5) / steps) : radius, hex);
                a.copy(b);
            }
        },
        flush() {
            mesh.count = used;
            mesh.visible = used > 0;
            if (used) mesh.instanceMatrix.needsUpdate = mesh.instanceColor.needsUpdate = true;
            used = 0;
        },
    };
    return strand;
}

// A point of the bow from a over the control point k to b.
export function bend(a, k, b, t, out) {
    const u = 1 - t;
    return out.set(
        u * u * a.x + 2 * u * t * k.x + t * t * b.x,
        u * u * a.y + 2 * u * t * k.y + t * t * b.y,
        u * u * a.z + 2 * u * t * k.z + t * t * b.z);
}
