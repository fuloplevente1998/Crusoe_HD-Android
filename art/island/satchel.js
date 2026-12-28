import * as T from 'three';
import { Sculpt, mix } from './sculpt.js';

// Sailcloth with patches of hide, a flap with a bound edge and a braided strap, after
// art/reference/crusoe-1.1/tarisznya-*.webp. It lies on his back: flat, filled and bulging.
const CANVAS = 0xb39a72, FLAP = 0xbfa780, HIDE = 0x6d4628, CORD = 0xbd9d6c, DARK = 0x4a2e1a;
const DEPTH = [.085, .16, .255];
const { abs, cos, sin, sign, max, min, PI } = Math, { lerp, smoothstep } = T.MathUtils;
const square = n => sign(n) * abs(n) ** .55;
const along = (rows, y, k) => {
    const i = max(1, rows.findIndex(row => row[0] >= y)), a = rows[i - 1], b = rows[i] ?? rows.at(-1);
    return a === b ? a[k] : lerp(a[k], b[k], min(1, max(0, (y - a[0]) / (b[0] - a[0]))));
};
// How far out his back is at each height, and he is broader in a coat.
const BACK = [[1, .180], [1.10, .172], [1.20, .180], [1.30, .197], [1.40, .200], [1.50, .186]];
// Height, half the width, and from where to where it goes in shares of its depth.
const BAG = [[1.012, 0, .5, .5], [1.016, .165, .15, .84], [1.045, .206, 0, 1], [1.13, .218, 0, 1.07], [1.26, .214, 0, .93],
    [1.38, .203, 0, .70], [1.452, .194, 0, .52], [1.474, .170, .05, .42], [1.479, 0, .22, .22]];
const FLAP_END = 1.215;

function cut(level, dressed) {
    const s = new Sculpt(13), depth = DEPTH[level], room = dressed ? .018 : .003;
    const place = (x, y, out) => [x, y, .85 * x * x - along(BACK, y, 1) - room - out];
    // A point of the bag, `a` the way round it from the middle of the outer face, `lift` above it.
    const face = (a, y, lift = 0) => {
        const wide = along(BAG, y, 1), near = along(BAG, y, 2), far = along(BAG, y, 3), half = (far - near) / 2;
        return place((wide + lift) * square(sin(a)), y, depth * (near + half) + (depth * half + lift) * square(cos(a)));
    };
    s.sheet((u, v) => face((u % 1) * 2 * PI, BAG[Math.round(v * (BAG.length - 1))][0]), 18, BAG.length - 1,
        (x, y, z, u) => mix(mix(CANVAS, HIDE, .82 * (1 - smoothstep(y, 1.03, 1.055))), DARK, .10 + .08 * cos(u * 54 + y * 31)), 'cloth');

    // The flap comes over the top and lies on the outer face, a little round its sides.
    const over = [[1.468, 0], [1.489, .3], [1.488, .8]], rows = 8, turn = .43 * PI;
    const flap = (u, v, lift = .010) => {
        const k = v * rows, a = (2 * u - 1) * turn, i = Math.round(k);
        if (i < over.length) {
            const [y, share] = over[i], [x] = face(a, 1.45, lift);
            return place(x * (i ? 1 : .97), y - .5 * x * x, share * depth * .52 + (i > 1 ? lift : 0));
        }
        const low = FLAP_END + .045 * abs(2 * u - 1) ** 3;
        return face(a, lerp(1.455, low, (k - over.length) / (rows - over.length)), lift);
    };
    s.sheet(flap, 10, rows, (x, y, z, u, v) => mix(FLAP, DARK, .06 + .10 * abs(2 * u - 1) ** 3 + .05 * cos(v * 18 + u * 11)), 'cloth', { flip: true });
    const down = [4, 5.5, 7].map(k => k / rows), edge = [...down.map(v => flap(0, v, .006)), ...[0, .12, .3, .5, .7, .88, 1].map(u => flap(u, 1, .006)), ...down.reverse().map(v => flap(1, v, .006))];
    s.tube(edge, .0105, HIDE, 'leather', { sides: 5, steps: 18 });

    // Patches where it wore through, sewn on.
    const patch = (x0, x1, y0, y1, lift, on) => s.sheet((u, v) => {
        const y = lerp(y0, y1, v) + .006 * sin(u * 9), a = lerp(x0, x1, u) + .05 * sin(v * 7);
        return face(a, y, lift - .004 * (abs(2 * u - 1) > .9 || abs(2 * v - 1) > .9));
    }, 4, 3, (x, y, z, u, v) => mix(on, DARK, .30 * (abs(2 * u - 1) > .9 || abs(2 * v - 1) > .9)), 'leather');
    patch(.10 * PI, .36 * PI, 1.335, 1.43, .0155, HIDE);
    patch(-.42 * PI, -.17 * PI, 1.05, 1.155, .006, HIDE);
    patch(.20 * PI, .36 * PI, 1.085, 1.165, .006, mix(CANVAS, HIDE, .35));

    // A loop and a short driftwood toggle close the flap.
    const [x, y, z] = face(0, FLAP_END + .012, .024);
    s.tube([[x, y + .052, z + .013], [x + .022, y + .012, z + .004], [x, y - .050, z + .012], [x - .022, y + .012, z + .004]], .0075, CORD, 'straw',
        { sides: 5, steps: 9, closed: true });
    s.tube([[x - .045, y - .010, z - .012], [x + .045, y - .002, z - .012]], [.014, .012], mix(HIDE, 0x9a6a3c, .4), 'wood', { sides: 6, steps: 2 });

    // Filled to the brim, his mat is tied on below.
    if (level === 2) {
        const r = .050, at = u => place(u, 1.0, depth * .42);
        s.tube([-.225, -.08, .08, .225].map(at), t => r * (1 - .10 * (abs(2 * t - 1) > .95)), t => mix(0xa98f63, DARK, .10 + .12 * (abs(2 * t - 1) > .9)), 'straw', { sides: 9, steps: 5 });
        for (const u of [-.12, .12]) {
            const [a, b, c] = at(u), ring = [0, 1, 2, 3, 4, 5].map(i => [a, b + (r + .004) * cos(i * PI / 3), c + (r + .004) * sin(i * PI / 3)]);
            s.tube(ring, .0075, HIDE, 'leather', { sides: 4, steps: 9, closed: true });
        }
    }

    // The strap goes from the right shoulder across the chest and round the other side.
    const wider = dressed ? .041 : 0, ends = [face(.62 * PI, 1.40, -.004), face(-.56 * PI, 1.13, -.004)];
    const route = new T.CatmullRomCurve3([
        ends[0], [.188, 1.505, -.165 - wider * .6], [.205, 1.575 + wider * .8, -.080 - wider * .6],
        [.221, 1.594 + wider, .015], [.180 + wider * .74, 1.504 + wider * .50, .154 + wider * 1.35],
        [.125 + wider * .37, 1.409, .209 + wider * 1.20], [.033, 1.292, .217 + wider],
        [-.092, 1.176, .190 + wider], [-.196, 1.10, .131 + wider],
        [-.224 - wider, 1.080, .018], [-.208 - wider, 1.095, -.075], ends[1],
    ].map(p => new T.Vector3(...p)));
    s.sheet((u, v) => {
        const p = route.getPoint(v), tangent = route.getTangent(v);
        const outward = new T.Vector3(p.x, max(0, p.y - 1.48) * 2.8, p.z).normalize();
        const width = new T.Vector3().crossVectors(tangent, outward).normalize();
        const a = u % 1 * 2 * PI;
        return p.addScaledVector(width, .033 * cos(a)).addScaledVector(outward, .010 * sin(a)).toArray();
    }, 6, 27, (x, y, z, u, v) => mix(HIDE, CORD, v < .03 || v > .965 ? .1 : .55 + .30 * cos(v * 176 + sin(u * 18) * 2)), 'straw',
    { flip: true, grain: (u, v) => [v, .2 * u, 0] });
    return s.geometry();
}

/** One skinned piece, also picked up by native.js when its geometry changes. */
export function satchel(hero) {
    const beach = hero.getObjectByName('Beach'), pieces = new Map();
    const mesh = new T.SkinnedMesh(new T.BufferGeometry(), beach.material);
    const chest = beach.skeleton.bones.findIndex(bone => bone.name === 'Chest');
    mesh.name = 'Satchel';
    mesh.castShadow = mesh.receiveShadow = true;
    mesh.frustumCulled = false;
    beach.parent.add(mesh);
    mesh.bind(beach.skeleton, beach.bindMatrix);
    return (fullness, dressed = false) => {
        const level = DEPTH[fullness] === undefined ? 0 : fullness;
        const key = level + (dressed ? DEPTH.length : 0);
        if (!pieces.has(key)) {
            const shape = cut(level, dressed), count = shape.attributes.position.count;
            const joints = new Uint16Array(count * 4), weights = new Float32Array(count * 4);
            for (let i = 0; i < count; i++) {
                joints[i * 4] = chest;
                weights[i * 4] = 1;
            }
            shape.setAttribute('skinIndex', new T.BufferAttribute(joints, 4));
            shape.setAttribute('skinWeight', new T.BufferAttribute(weights, 4));
            shape.setAttribute('finish', new T.Float32BufferAttribute(new Float32Array(count * 2), 2));
            pieces.set(key, shape);
        }
        mesh.geometry = pieces.get(key);
    };
}
