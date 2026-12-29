import * as T from 'three';

// What is sometimes seen in the sky (SkySigns.java): a rainbow after the rain and a shooting star. Made when it is first
// told of, and out of the picture altogether while there is none. A mesh of coloured points without a texture or a
// shader of its own ('flat', which the native engine draws too, native.js), far behind everything of the island.
const { sin, cos, PI, max, min } = Math, { smoothstep } = T.MathUtils;
// The sun of the island is never north of him (daylight.js), so there the rainbow stands: the distance, the
// radius, and how far its middle lies under the horizon. Its top is low enough for an upright phone.
const FAR = 330, RADIUS = 158, UNDER = 76;
const BANDS = [[.880, 0xb98cff, 0], [.905, 0x9c6cff, .62], [.925, 0x3f86ff, .80], [.944, 0x38d8a0, .84], [.960, 0xd6f04a, .88], [.976, 0xffb52c, .92], [.990, 0xff6450, .82], [1.004, 0xff8474, 0]];

const flat = () => new T.MeshBasicMaterial({ name: 'flat', vertexColors: true, transparent: true, opacity: 0, depthWrite: false, side: T.DoubleSide, fog: false, toneMapped: false });
function painted(position, color, index, name) {
    const geometry = new T.BufferGeometry().setIndex(index);
    geometry.setAttribute('position', new T.Float32BufferAttribute(position, 3));
    geometry.setAttribute('color', new T.Float32BufferAttribute(color, 4));
    const mesh = new T.Mesh(geometry, flat());
    mesh.name = name;
    mesh.visible = false;
    // After the sea and what lies on it.
    mesh.renderOrder = 50;
    return mesh;
}

export function rainbowShape(steps = 40) {
    const position = [], color = [], index = [], tint = new T.Color(), n = BANDS.length, from = Math.asin(UNDER / RADIUS);
    for (let i = 0; i <= steps; i++) {
        const a = from + (PI - 2 * from) * i / steps;
        BANDS.forEach(([r, hex, alpha]) => {
            const y = RADIUS * r * sin(a) - UNDER;
            position.push(RADIUS * r * cos(a), y, 0);
            tint.set(hex);
            // It fades where it comes down to the sea.
            color.push(tint.r, tint.g, tint.b, alpha * smoothstep(y, 1, 38));
        });
        if (i) for (let k = 1; k < n; k++) { const d = i * n + k; index.push(d - n - 1, d - n, d, d - n - 1, d, d - 1); }
    }
    return painted(position, color, index, 'rainbow');
}

// The star falls along x: its head at 0, its tail thinner and fainter up to 1.
const TRAIL = [[-.03, 0, 0], [0, 1, 1], [.10, .74, .80], [.38, .42, .34], [1, .10, 0]], AWAY = 320, LONG = 46, WIDE = 1.15;
export function starShape() {
    const position = [], color = [], index = [], head = new T.Color(0xffffff), tail = new T.Color(0x9cc8ff), tint = new T.Color();
    TRAIL.forEach(([x, wide, alpha], i) => {
        for (const side of [-1, 0, 1]) {
            tint.copy(head).lerp(tail, max(0, x) ** .5);
            position.push(x * LONG, side * wide * WIDE, 0);
            color.push(tint.r, tint.g, tint.b, side ? 0 : alpha);
        }
        if (i) for (const k of [0, 1]) { const d = 3 * i + k; index.push(d - 3, d - 2, d + 1, d - 3, d + 1, d); }
    });
    const mesh = painted(position, color, index, 'shooting star');
    mesh.matrixAutoUpdate = false;
    return mesh;
}

export function skySigns() {
    let bow, star, far = 2;
    const from = new T.Vector3(), to = new T.Vector3(), at = new T.Vector3(), x = new T.Vector3(), y = new T.Vector3(), z = new T.Vector3(), grown = new T.Vector3();
    // The way it takes is laid over what she sees when it begins, and stays where it is when she turns.
    const toward = (out, u, v, camera) => { out.set(u, v, .5).unproject(camera).sub(camera.position).normalize(); out.y = max(out.y, .13); return out.normalize(); };
    function fall([t, side], camera, scene) {
        if (!star) scene.add(star = starShape());
        if (t < far) { toward(from, side * .62, .86, camera); toward(to, -Math.sign(side) * .40, .52, camera); }
        far = t;
        at.copy(from).lerp(to, t).normalize();
        z.copy(at).negate();
        x.subVectors(from, to);
        x.addScaledVector(z, -z.dot(x)).normalize();
        y.crossVectors(z, x);
        star.matrix.makeBasis(x, y, z).setPosition(at.multiplyScalar(AWAY).add(camera.position));
        star.matrix.scale(grown.set(min(1, .15 + 2.6 * t), 1, 1));
        star.matrixWorldNeedsUpdate = true;
        star.material.opacity = min(1, 8 * t, 3 * (1 - t));
    }
    return {
        /** After the camera has been placed. `state` as from SkySigns.write. */
        update({ rainbow = 0, star: falls, room, cave }, camera, scene) {
            const now = !room && !cave && falls;
            if (now) fall(falls, camera, scene); else far = 2;
            if (star) star.visible = !!now;
            const shown = room || cave ? 0 : rainbow;
            if (shown > 0 && !bow) scene.add(bow = rainbowShape());
            if (!bow) return;
            bow.visible = shown > 0;
            if (!shown) return;
            bow.material.opacity = .62 * shown;
            bow.position.set(camera.position.x, max(0, camera.position.y - 2), camera.position.z - FAR);
        },
    };
}
