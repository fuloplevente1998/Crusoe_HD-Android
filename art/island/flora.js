import * as T from 'three';

// Folded blades and vertices that structures.js adds to the exported props at
// load time. The plants themselves are built in plant-shapes.js.

let seed = 91;
const random = () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296;
const between = (a, b) => a + (b - a) * random();

export function collector(rng = random) {
    const position = [], normal = [], color = [], index = [];
    const shade = new T.Color();
    const n = new T.Vector3();
    function vertex(p, up, hex, tone) {
        position.push(p.x, p.y, p.z);
        n.copy(up).normalize();
        normal.push(n.x, n.y, n.z);
        shade.setHex(hex).multiplyScalar(tone);
        color.push(shade.r, shade.g, shade.b);
        return position.length / 3 - 1;
    }
    // A folded blade: a drooping midrib with the two halves dipping below it.
    // Two segments make four triangles; more segments add a rounder curve.
    function blade(base, direction, length, width, droop, hex, { segments = 2, fold = .3, twist = 0, tone = 1, ragged = 0 } = {}) {
        const along = direction.clone().normalize();
        const side = new T.Vector3(-along.z, 0, along.x);
        if (side.lengthSq() < 1e-6) side.set(1, 0, 0);
        side.normalize().applyAxisAngle(along, twist);
        const up = new T.Vector3().crossVectors(side, along).normalize();
        if (up.y < 0) up.negate();
        let previous;
        for (let i = 0; i <= segments; i++) {
            const t = i / segments;
            const rib = base.clone().addScaledVector(along, length * t).addScaledVector(T.Object3D.DEFAULT_UP, -droop * length * t * t);
            const span = width * Math.sin(Math.PI * Math.min(1, t * 1.08)) ** .8 * (1 - ragged * rng());
            const dip = up.clone().multiplyScalar(-fold * span);
            const light = tone * (.8 + .3 * t);
            const r = vertex(rib, up, hex, light);
            const l = span > 1e-4 ? vertex(rib.clone().addScaledVector(side, -span).add(dip), up, hex, light * .9) : r;
            const e = span > 1e-4 ? vertex(rib.clone().addScaledVector(side, span).add(dip), up, hex, light * 1.04) : r;
            if (previous) {
                const [pr, pl, pe] = previous;
                if (pl !== pr) index.push(pr, pl, r);
                if (l !== r) index.push(pl, l, r);
                if (pe !== pr) index.push(pr, r, pe);
                if (e !== r) index.push(pe, r, e);
            }
            previous = [r, l, e];
        }
    }
    return { blade, vertex, position, normal, color, index };
}

export function merge(geometry, extra) {
    const count = geometry.attributes.position.count;
    const result = new T.BufferGeometry();
    for (const name of ['position', 'normal', 'color']) {
        const source = geometry.attributes[name];
        const array = new Float32Array((count + extra.position.length / 3) * 3);
        for (let i = 0; i < count; i++) {
            array[3 * i] = source.getX(i);
            array[3 * i + 1] = source.getY(i);
            array[3 * i + 2] = source.getZ(i);
        }
        array.set(extra[name], 3 * count);
        result.setAttribute(name, new T.BufferAttribute(array, 3));
    }
    const old = geometry.index ? Array.from(geometry.index.array) : Array.from({ length: count }, (_, i) => i);
    result.setIndex([...old, ...extra.index.map(i => i + count)]);
    return result;
}
