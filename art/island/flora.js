import * as T from 'three';

// Load-time growth for the exported plants (flora.py), in Three's axes.
// Extra leaves join the existing geometry, so the instanced draw calls stay the
// same and prepareFoliage/crownNormals treat them like the exported blades.

let seed = 91;
const random = () => (seed = Math.imul(1664525, seed) + 1013904223 >>> 0) / 4294967296;
const between = (a, b) => a + (b - a) * random();

export function collector() {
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
            const span = width * Math.sin(Math.PI * Math.min(1, t * 1.08)) ** .8 * (1 - ragged * random());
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

// Bamboo culms arch outward near the top like a real clump, and each top
// carries drooping fans of narrow leaves instead of a bare pole.
function bendBamboo(p) {
    const r = Math.hypot(p.x, p.z);
    if (r < 1e-4) return p;
    const t = T.MathUtils.smoothstep(p.y, 1.05, 2.6);
    p.x += p.x / r * .34 * t * t;
    p.z += p.z / r * .34 * t * t;
    p.y -= .1 * t * t;
    return p;
}

function bamboo(geometry) {
    const { position } = geometry.attributes;
    const p = new T.Vector3();
    for (let i = 0; i < position.count; i++) {
        bendBamboo(p.fromBufferAttribute(position, i));
        position.setXYZ(i, p.x, p.y, p.z);
    }
    const out = collector();
    const greens = [0x6fae3a, 0x83c043, 0x5a9a33, 0x9ccc4c];
    for (let i = 0; i < 5; i++) {
        const a = i * 2.4;
        const foot = new T.Vector3(Math.cos(a) * .26, 0, -Math.sin(a) * .26);
        const axis = new T.Vector3(foot.x * .62, 1, foot.z * .62);
        for (let k = 0; k < 3; k++) {
            const q = bendBamboo(foot.clone().addScaledVector(axis, 1.62 + k * .33));
            const twig = new T.Vector3(Math.cos(a + 1.7 * k + between(-.5, .5)), between(.1, .45), -Math.sin(a + 1.7 * k + between(-.5, .5)));
            const end = q.clone().addScaledVector(twig, .14);
            const leaves = 5;
            for (let j = 0; j < leaves; j++) {
                const fan = (j / (leaves - 1) - .5) * 2.1;
                const d = twig.clone().applyAxisAngle(T.Object3D.DEFAULT_UP, fan);
                d.y = between(-.05, .3);
                out.blade(end, d, between(.3, .42), between(.042, .056), between(.45, .8),
                    greens[(i + j + k) % 4], { tone: between(.85, 1.12), twist: between(-.4, .4) });
            }
        }
    }
    return merge(geometry, out);
}

// Small leaf clusters over each broadleaf crown break its large folded
// planes into a finer, leafy edge. Crown centres follow flora.py shade_tree.
function canopy(geometry) {
    const out = collector();
    const palettes = [[0x228143, 0x519c34], [0x459735, 0x7cbc2f], [0x6dad2a, 0x98c537]];
    const centre = new T.Vector3(), normal = new T.Vector3(), base = new T.Vector3();
    for (let i = 0; i < 9; i++) {
        const a = i * 2.4;
        const layer = i < 5 ? 0 : i < 8 ? 1 : 2;
        const distance = [1.13, .94, .23][layer];
        centre.set(Math.cos(a) * distance, 2.89 + .59 * layer + .26 * Math.sin(a), -Math.sin(a) * distance);
        const size = .95;
        for (let j = 0; j < 26; j++) {
            // Golden-angle points over the upper two thirds of the crown.
            const h = 1 - 1.3 * (j + .5) / 26;
            const ring = Math.sqrt(Math.max(0, 1 - h * h));
            const b = j * 2.39996 + i;
            normal.set(ring * Math.cos(b), h, ring * Math.sin(b));
            base.set(centre.x + normal.x * size * .74, centre.y + normal.y * size * .66 + .1, centre.z + normal.z * size * .74);
            const d = normal.clone().setY(normal.y * .5 - .35);
            const palette = palettes[layer];
            out.blade(base, d, between(.32, .46) * size, between(.1, .14), between(.2, .5),
                palette[j % 2], { tone: between(.82, 1.15) * (.88 + .2 * Math.max(0, h)), twist: between(-.6, .6) });
        }
    }
    return merge(geometry, out);
}

// A skirt of dry fronds hangs below the coastal palm's crown.
function palm(geometry) {
    const out = collector();
    const top = new T.Vector3(1.48, 5.12, .166);
    const browns = [0x9a7444, 0x8a6236, 0xb08a52, 0x7a5530];
    for (let i = 0; i < 9; i++) {
        const a = i * 2.4 + .4;
        const d = new T.Vector3(Math.cos(a) * .62, -1, -Math.sin(a) * .62);
        out.blade(top.clone().addScaledVector(d, .1), d, between(1.35, 1.9), between(.19, .27), between(-.1, .12),
            browns[i % 4], { segments: 4, fold: .45, twist: between(-.8, .8), ragged: .45 });
    }
    return merge(geometry, out);
}

export function growFlora(kit) {
    for (const [name, grow] of [['bamboo', bamboo], ['canopy', canopy], ['southPalm', palm]]) {
        const mesh = kit.getObjectByName(name);
        if (!mesh?.geometry) continue;
        const old = mesh.geometry;
        mesh.geometry = grow(old);
        mesh.geometry.computeBoundingSphere();
        old.dispose();
    }
}
