import * as T from 'three';

// What is sometimes seen in the sky (SkySigns.java): a rainbow after the rain. Made when it is first
// told of, and out of the picture altogether while there is none. A mesh of coloured points without a texture or a
// shader of its own ('flat', which the native engine draws too, native.js), far behind everything of the island.
const { sin, cos, PI, max } = Math, { smoothstep } = T.MathUtils;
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

export function skySigns() {
    let bow;
    return {
        /** After the camera has been placed. `state` as from SkySigns.write. */
        update({ rainbow = 0, room, cave }, camera, scene) {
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
